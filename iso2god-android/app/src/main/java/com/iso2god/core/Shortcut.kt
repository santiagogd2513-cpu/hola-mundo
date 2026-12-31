package com.iso2god.core

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

/**
 * Acceso directo: un GOD pequeñito que solo sabe a dónde apunta. Adentro van un programita (carpeta «acceso» del proyecto) y una
 * nota, acceso.txt, con el disco y la ruta del ejecutable de verdad. Al abrirlo, el programita arranca ese ejecutable en su propia
 * carpeta; si ya no está ahí, lo busca por nombre, Title ID y peso.
 */
object Shortcut {
    const val NOTE = "acceso.txt"
    /** «QD»: así los accesos quedan juntos y no se cruzan con los juegos. */
    private const val PREFIX = 0x51440000L

    /** A qué apunta. [path] va desde la raíz del disco, con «/». */
    class Target(val disk: String, val path: String, val titleId: Long, val mediaId: Long, val size: Long) {
        val shown: String get() = "$disk\\" + path.replace('/', '\\')
        fun same(o: Target) = disk.equals(o.disk, true) && path.equals(o.path, true)
    }

    class Package(val titleIdHex: String, val fileName: String, val header: ByteArray, val data: ByteArray)

    /** Cómo llama cada FTP de Xbox a los discos, y el nombre que entiende el programita. */
    fun diskOf(ftpName: String): String? = when (ftpName.trim(':', '/', '\\', ' ').lowercase()) {
        "hdd1", "hdd", "hdd0" -> "Hdd1"
        "usb0", "usb" -> "Usb0"
        "usb1" -> "Usb1"
        "usb2" -> "Usb2"
        "usbmu0", "usbmu" -> "UsbMu0"
        "usbmu1" -> "UsbMu1"
        "usbmu2" -> "UsbMu2"
        "mu0", "mu", "memunit0" -> "Mu0"
        "mu1", "memunit1" -> "Mu1"
        "intusb", "usbonboard", "builtinmuusb" -> "IntUsb"
        "intmmc", "builtinmummc" -> "IntMmc"
        "intsfc", "onboardmu", "builtinmusfc" -> "IntSfc"
        else -> null
    }

    /** «/Hdd1/Apps/DL/default.xex» → a qué apunta. */
    fun target(ftpPath: String, xex: Xex.Info?, size: Long): Target {
        val parts = ftpPath.split('/').filter { it.isNotEmpty() }
        if (parts.size < 2) throw IOException("Ese ejecutable no está dentro de ningún disco")
        val disk = diskOf(parts[0])
            ?: throw IOException("«${parts[0]}» no es un disco al que se pueda apuntar. Entra por Hdd1 o por la USB (Usb0, Usb1…).")
        return Target(disk, parts.drop(1).joinToString("/"), xex?.titleId ?: 0, xex?.mediaId ?: 0, size)
    }

    /** El nombre que se propone: el de la carpeta, o el del ejecutable si no se llama default.xex. */
    fun suggestName(t: Target): String {
        val file = t.path.substringAfterLast('/')
        val folder = t.path.substringBeforeLast('/', "").substringAfterLast('/')
        return if (file.equals("default.xex", true) && folder.isNotEmpty()) folder else file.dropLast(4)
    }

    /** Siempre el mismo para la misma ruta: así, al volver a crear un acceso, se reemplaza el que había. [attempt]: si ya lo usa otro. */
    fun titleId(t: Target, attempt: Int = 0): Long {
        val h = sha1((t.disk + "/" + t.path).lowercase().toByteArray())
        return PREFIX or ((((h[0].toInt() and 0xFF) shl 8 or (h[1].toInt() and 0xFF)) + attempt) and 0xFFFF).toLong()
    }

    fun note(name: String, t: Target): ByteArray {
        val clean = name.replace(Regex("[\\r\\n]"), " ")
        return ("ACCESO1\nnombre=$clean\ndisco=${t.disk}\nruta=${t.path}\ntitulo=%08X\nmedia=%08X\npeso=${t.size}\n"
            .format(t.titleId, t.mediaId)).toByteArray(Charsets.ISO_8859_1)
    }

    /** A qué apunta un acceso ya hecho, leyendo su Data0000; null si no es un acceso nuestro. */
    fun readNote(data: ByteArray): Target? {
        val mark = "ACCESO1\n".toByteArray()
        val at = (0..data.size - mark.size).firstOrNull { i -> mark.indices.all { data[i + it] == mark[it] } } ?: return null
        val text = String(data, at, minOf(2048, data.size - at), Charsets.ISO_8859_1).substringBefore('\u0000')
        val v = text.lines().mapNotNull { l -> l.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
        return Target(v["disco"] ?: return null, v["ruta"] ?: return null,
            v["titulo"]?.toLongOrNull(16) ?: 0, v["media"]?.toLongOrNull(16) ?: 0, v["peso"]?.toLongOrNull() ?: -1)
    }

    /** Le pone al programita su propio Title ID y rehace la huella del encabezado, que lo cubre. */
    fun withTitleId(launcher: ByteArray, titleId: Long): ByteArray {
        val b = launcher.copyOf()
        Xex.parse(b) // que sea un XEX sano
        val header = Xex.be32(b, 8).toInt()
        val security = Xex.be32(b, 0x10).toInt()
        val count = Xex.be32(b, 0x14).toInt()
        val at = (0 until count).first { Xex.be32(b, 0x18 + it * 8) == Xex.EXECUTION_INFO }
        put32(b, Xex.be32(b, 0x18 + at * 8 + 4).toInt() + 12, titleId)
        headerDigest(b, header, security).copyInto(b, security + 0x164)
        return b
    }

    internal fun headerDigest(b: ByteArray, header: Int, security: Int): ByteArray = MessageDigest.getInstance("SHA-1").apply {
        update(b, security + 0x17C, header - security - 0x17C)
        update(b, 0, security + 8)
    }.digest()

    fun build(launcher: ByteArray, name: String, t: Target, titleId: Long, icon: ByteArray): Package {
        val xex = withTitleId(launcher, titleId)
        val files = listOf(file("default.xex", xex), file(NOTE, note(name, t)))
        var root = XisoWriter.Node("acceso", true, children = files)
        // La consola lee el GOD por bloques de dos sectores: si el disco termina a la mitad de uno, sale «Vuelve a descargarlo».
        // God.fromIso recorta lo que sobra después del último archivo, así que el relleno tiene que ser un archivo.
        if (XisoWriter.plan(root).totalSectors % 2 != 0L)
            root = XisoWriter.Node("acceso", true, children = files + file("relleno.bin", ByteArray(2048)))
        val iso = ByteArrayOutputStream()
        XisoWriter.write(XisoWriter.plan(root), iso, { _, _, _ -> }, { false })
        val r = ByteArrayReader(iso.toByteArray())
        var data = ByteArray(0)
        val res = God.fromIso(r, Xdvdfs.open(r), Xex.parse(xex), name, { i ->
            if (i != 0) throw IOException("El acceso directo salió demasiado grande")
            object : God.PartWriter {
                override fun write(pos: Long, b: ByteArray, off: Int, len: Int) {
                    val end = pos.toInt() + len
                    if (end > data.size) data = data.copyOf(end)
                    System.arraycopy(b, off, data, pos.toInt(), len)
                }
                override fun close() {}
            }
        }, { _, _ -> }, { false }, icon = icon)
        return Package("%08X".format(titleId), res.fileName, res.header, data)
    }

    private fun file(name: String, b: ByteArray) =
        XisoWriter.Node(name, false, b.size.toLong(), open = { ByteArrayInputStream(b) as InputStream }, openRandom = { ByteArrayReader(b) })

    private fun sha1(b: ByteArray) = MessageDigest.getInstance("SHA-1").digest(b)
    private fun put32(b: ByteArray, o: Int, v: Long) { for (i in 0..3) b[o + i] = (v shr (24 - 8 * i)).toByte() }
}
