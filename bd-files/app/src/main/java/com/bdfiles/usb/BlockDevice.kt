package com.bdfiles.usb

import java.io.Closeable
import java.io.RandomAccessFile

/** Un disco al que se lee y escribe por sectores (una memoria USB, o un archivo de pruebas). */
interface BlockDevice : Closeable {
    val sectorSize: Int
    val sectorCount: Long

    val sizeBytes: Long get() = sectorSize.toLong() * sectorCount

    fun read(lba: Long, count: Int, buf: ByteArray, off: Int = 0)
    fun write(lba: Long, count: Int, buf: ByteArray, off: Int = 0)
    fun flush() {}
}

/** Disco de pruebas sobre un archivo normal. */
class FileBlockDevice(private val file: RandomAccessFile, override val sectorSize: Int = 512) : BlockDevice {
    override val sectorCount: Long = file.length() / sectorSize

    override fun read(lba: Long, count: Int, buf: ByteArray, off: Int) {
        file.seek(lba * sectorSize)
        file.readFully(buf, off, count * sectorSize)
    }

    override fun write(lba: Long, count: Int, buf: ByteArray, off: Int) {
        file.seek(lba * sectorSize)
        file.write(buf, off, count * sectorSize)
    }

    override fun flush() { file.fd.sync() }
    override fun close() = file.close()
}
