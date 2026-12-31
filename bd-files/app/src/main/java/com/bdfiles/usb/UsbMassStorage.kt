package com.bdfiles.usb

import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Memoria USB como disco de sectores, hablando el protocolo "Bulk-Only" con comandos SCSI.
 * Hace falta el permiso de acceso al dispositivo USB. Al abrir se toma el control de la memoria
 * (Android la deja de montar); al cerrar se le devuelve y el sistema la vuelve a montar.
 */
class UsbMassStorage private constructor(
    private val conn: UsbDeviceConnection,
    private val iface: UsbInterface,
    private val epIn: UsbEndpoint,
    private val epOut: UsbEndpoint,
    sectorSize0: Int,
    sectorCount0: Long,
) : BlockDevice {

    override var sectorSize: Int = sectorSize0
        private set
    override var sectorCount: Long = sectorCount0
        private set

    private var tag = 1
    private val maxChunk = if (Build.VERSION.SDK_INT >= 28) 64 * 1024 else 16 * 1024

    companion object {
        private const val CBW_SIG = 0x43425355
        private const val CSW_SIG = 0x53425355
        private const val TIMEOUT = 15_000

        fun isMassStorage(d: UsbDevice): Boolean = findInterface(d) != null

        private fun findInterface(d: UsbDevice): UsbInterface? {
            for (i in 0 until d.interfaceCount) {
                val f = d.getInterface(i)
                // Subclase 6: SCSI (memorias y discos). 2 y 5: lectores de CD/DVD antiguos que hablan lo mismo.
                if (f.interfaceClass == UsbConstants.USB_CLASS_MASS_STORAGE && f.interfaceSubclass in setOf(2, 5, 6) && f.interfaceProtocol == 0x50) return f
            }
            return null
        }

        /** [readyMs]: cuánto esperar a que esté lista (un disco duro tarda unos segundos en arrancar). */
        fun open(usb: UsbManager, device: UsbDevice, readyMs: Long = 3_000): UsbMassStorage {
            val iface = findInterface(device) ?: throw IOException("Este dispositivo USB no es una memoria")
            var inEp: UsbEndpoint? = null
            var outEp: UsbEndpoint? = null
            for (i in 0 until iface.endpointCount) {
                val e = iface.getEndpoint(i)
                if (e.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                    if (e.direction == UsbConstants.USB_DIR_IN) inEp = e else outEp = e
                }
            }
            if (inEp == null || outEp == null) throw IOException("La memoria no tiene los canales esperados")
            val conn = usb.openDevice(device) ?: throw IOException("No se pudo abrir la memoria (¿falta el permiso?)")
            if (!conn.claimInterface(iface, true)) { conn.close(); throw IOException("No se pudo tomar el control de la memoria") }
            // Los adaptadores de disco suelen traer el modo rápido (UAS) y este (Bulk-Only) como ajuste alternativo.
            if (iface.alternateSetting != 0) runCatching { conn.setInterface(iface) }
            val tmp = UsbMassStorage(conn, iface, inEp, outEp, 512, 0)
            try {
                tmp.ready(readyMs)
                val (last, size) = tmp.readCapacity()
                tmp.sectorSize = size
                tmp.sectorCount = last + 1
                return tmp
            } catch (e: Throwable) {
                runCatching { conn.releaseInterface(iface) }
                runCatching { conn.close() }
                throw e
            }
        }
    }

    private fun le(v: Int) = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array()

    /** Un comando SCSI con fase de datos opcional. Devuelve los bytes leídos (si es lectura). */
    private fun command(cdb: ByteArray, dataIn: Boolean, buf: ByteArray?, off: Int, len: Int): Int {
        val t = tag++
        val cbw = ByteArray(31)
        val bb = ByteBuffer.wrap(cbw).order(ByteOrder.LITTLE_ENDIAN)
        bb.putInt(CBW_SIG); bb.putInt(t); bb.putInt(len)
        bb.put(if (dataIn) 0x80.toByte() else 0); bb.put(0); bb.put(cdb.size.toByte())
        cdb.copyInto(cbw, 15)
        if (conn.bulkTransfer(epOut, cbw, cbw.size, TIMEOUT) != cbw.size) { reset(); throw IOException("Fallo al enviar el comando a la memoria") }
        var done = 0
        if (len > 0 && buf != null) {
            while (done < len) {
                val n = minOf(maxChunk, len - done)
                val r = if (dataIn) conn.bulkTransfer(epIn, buf, off + done, n, TIMEOUT) else conn.bulkTransfer(epOut, buf, off + done, n, TIMEOUT)
                if (r < 0) { clearHalt(if (dataIn) epIn else epOut); break }
                done += r
                if (dataIn && r < n) break
            }
        }
        val csw = ByteArray(13)
        var got = conn.bulkTransfer(epIn, csw, 13, TIMEOUT)
        if (got < 0) { clearHalt(epIn); got = conn.bulkTransfer(epIn, csw, 13, TIMEOUT) }
        if (got != 13) { reset(); throw IOException("La memoria no respondió") }
        val cb = ByteBuffer.wrap(csw).order(ByteOrder.LITTLE_ENDIAN)
        if (cb.int != CSW_SIG || cb.int != t) { reset(); throw IOException("Respuesta no válida de la memoria") }
        cb.int
        val status = csw[12].toInt()
        if (status == 2) { reset(); throw IOException("Error de protocolo con la memoria") }
        if (status != 0) throw ScsiFailed()
        if (done < len && !dataIn) throw IOException("La memoria no aceptó todos los datos")
        return done
    }

    private class ScsiFailed : IOException("La memoria devolvió un error")

    private fun clearHalt(ep: UsbEndpoint) {
        conn.controlTransfer(0x02, 0x01, 0, ep.address, null, 0, 1000)
    }

    private fun reset() {
        conn.controlTransfer(0x21, 0xFF, 0, iface.id, null, 0, 1000)
        clearHalt(epIn); clearHalt(epOut)
    }

    private fun ready(waitMs: Long) {
        val tries = maxOf(1L, waitMs / 300).toInt()
        var noMedium = false
        for (i in 0 until tries) {
            try {
                command(ByteArray(6), false, null, 0, 0) // TEST UNIT READY
                return
            } catch (e: ScsiFailed) {
                val sense = ByteArray(18)
                try {
                    command(byteArrayOf(0x03, 0, 0, 0, 18, 0), true, sense, 0, 18)
                    noMedium = (sense[12].toInt() and 0xFF) == 0x3A  // MEDIUM NOT PRESENT
                } catch (_: Throwable) {}
                Thread.sleep(300)
            }
        }
        if (noMedium) throw IOException("No hay ningún disco puesto (o el lector no lo reconoce)")
        throw IOException("La memoria no está lista. Si es un disco duro, puede que no le llegue suficiente corriente para arrancar.")
    }

    private fun readCapacity(): Pair<Long, Int> {
        val d = ByteArray(8)
        command(byteArrayOf(0x25, 0, 0, 0, 0, 0, 0, 0, 0, 0), true, d, 0, 8)
        val bb = ByteBuffer.wrap(d).order(ByteOrder.BIG_ENDIAN)
        val last = bb.int.toLong() and 0xFFFFFFFFL
        val size = bb.int
        if (last == 0xFFFFFFFFL) {
            val d2 = ByteArray(32)
            val cdb = ByteArray(16)
            cdb[0] = 0x9E.toByte(); cdb[1] = 0x10; cdb[13] = 32
            command(cdb, true, d2, 0, 32)
            val b2 = ByteBuffer.wrap(d2).order(ByteOrder.BIG_ENDIAN)
            return b2.long to b2.int
        }
        if (size <= 0) throw IOException("Tamaño de sector no válido")
        return last to size
    }

    /** Datos de la memoria (INQUIRY): fabricante, modelo y versión que dice el propio disco. */
    fun inquiry(): String {
        val d = ByteArray(36)
        command(byteArrayOf(0x12, 0, 0, 0, 36, 0), true, d, 0, 36)
        fun s(from: Int, n: Int) = String(d, from, n, Charsets.ISO_8859_1).trim()
        return "${s(8, 8)} ${s(16, 16)} ${s(32, 4)}".trim()
    }

    private fun rw(write: Boolean, lba: Long, count: Int, buf: ByteArray, off: Int) {
        val big = sectorCount > 0xFFFFFFFFL || lba > 0xFFFFFFFFL
        val cdb: ByteArray
        if (!big) {
            cdb = ByteArray(10)
            cdb[0] = if (write) 0x2A else 0x28
            ByteBuffer.wrap(cdb, 2, 4).order(ByteOrder.BIG_ENDIAN).putInt(lba.toInt())
            ByteBuffer.wrap(cdb, 7, 2).order(ByteOrder.BIG_ENDIAN).putShort(count.toShort())
        } else {
            cdb = ByteArray(16)
            cdb[0] = if (write) 0x8A.toByte() else 0x88.toByte()
            ByteBuffer.wrap(cdb, 2, 8).order(ByteOrder.BIG_ENDIAN).putLong(lba)
            ByteBuffer.wrap(cdb, 10, 4).order(ByteOrder.BIG_ENDIAN).putInt(count)
        }
        var attempts = 0
        while (true) {
            try {
                command(cdb, !write, buf, off, count * sectorSize)
                return
            } catch (e: ScsiFailed) {
                if (++attempts >= 3) throw IOException("Error ${if (write) "escribiendo" else "leyendo"} el sector $lba")
            }
        }
    }

    override fun read(lba: Long, count: Int, buf: ByteArray, off: Int) {
        var done = 0
        val per = maxOf(1, (maxChunk * 2) / sectorSize)
        while (done < count) {
            val n = minOf(per, count - done)
            rw(false, lba + done, n, buf, off + done * sectorSize)
            done += n
        }
    }

    override fun write(lba: Long, count: Int, buf: ByteArray, off: Int) {
        var done = 0
        val per = maxOf(1, (maxChunk * 2) / sectorSize)
        while (done < count) {
            val n = minOf(per, count - done)
            rw(true, lba + done, n, buf, off + done * sectorSize)
            done += n
        }
    }

    override fun flush() {
        try { command(byteArrayOf(0x35, 0, 0, 0, 0, 0, 0, 0, 0, 0), false, null, 0, 0) } catch (_: Throwable) {}
    }

    override fun close() {
        runCatching { conn.releaseInterface(iface) }
        runCatching { conn.close() }
    }
}
