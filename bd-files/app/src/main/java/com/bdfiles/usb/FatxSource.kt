package com.bdfiles.usb

import com.bdfiles.core.FileItem
import com.bdfiles.core.FileSource
import com.bdfiles.core.UserError
import com.bdfiles.core.joinPath
import com.bdfiles.core.nameOf
import java.io.InputStream
import java.io.OutputStream

/**
 * El disco duro de una Xbox 360 (FATX) conectado por USB, visto como una carpeta más. Solo lectura: copiar de ahí
 * al móvil sí, cambiar algo dentro no (un fallo escribiendo podría dañar el disco de la consola).
 *
 * En la raíz salen las particiones que tengan FATX: Hdd1 (los datos: Content, juegos, Aurora…) y las de sistema.
 */
class FatxSource(
    private val device: BlockDevice,
    override val title: String,
) : FileSource {

    override val id: String = ID
    override val rootPath: String = "/"
    override val canWrite: Boolean = false

    private val disk = FatxDisk(device)
    private val listings = HashMap<String, List<FatxDisk.Entry>>()

    init {
        if (disk.partitions.isEmpty()) {
            device.close()
            throw UserError("Este disco no tiene particiones de Xbox 360 (FATX)")
        }
    }

    private fun split(path: String): Pair<FatxDisk.Partition, List<String>>? {
        val parts = path.trim('/').split('/').filter { it.isNotEmpty() }
        if (parts.isEmpty()) return null
        val partition = disk.partitions.firstOrNull { it.name.equals(parts[0], ignoreCase = true) }
            ?: throw UserError("No existe la partición “${parts[0]}”")
        return partition to parts.drop(1)
    }

    private fun listing(path: String, partition: FatxDisk.Partition, rest: List<String>): List<FatxDisk.Entry> =
        synchronized(listings) {
            listings.getOrPut(path.trimEnd('/').lowercase()) {
                val cluster = if (rest.isEmpty()) partition.rootCluster else {
                    val e = partition.find(rest)
                    if (e == null || !e.isDir) throw UserError("No existe la carpeta “${nameOf(path)}”")
                    e.firstCluster
                }
                partition.list(cluster)
            }
        }

    private fun item(parent: String, e: FatxDisk.Entry) = FileItem(
        name = e.name,
        path = joinPath(parent, e.name),
        isDir = e.isDir,
        size = if (e.isDir) 0 else e.size,
        lastModified = e.modified,
        isHidden = false,
        readOnly = true,
        sourceId = id,
    )

    override fun list(path: String): List<FileItem> {
        val (partition, rest) = split(path) ?: return disk.partitions.map {
            FileItem(it.name, "/${it.name}", true, readOnly = true, isHidden = false, sourceId = id)
        }
        val clean = "/" + path.trim('/')
        return listing(clean, partition, rest).map { item(clean, it) }
    }

    override fun stat(path: String): FileItem? {
        val (partition, rest) = split(path) ?: return FileItem("/", "/", true, readOnly = true, sourceId = id)
        if (rest.isEmpty()) return FileItem(partition.name, "/${partition.name}", true, readOnly = true, isHidden = false, sourceId = id)
        val parent = "/" + (listOf(partition.name) + rest.dropLast(1)).joinToString("/")
        val e = runCatching { listing(parent, partition, rest.dropLast(1)) }.getOrNull()
            ?.firstOrNull { it.name.equals(rest.last(), ignoreCase = true) } ?: return null
        return item(parent, e)
    }

    override fun openRead(path: String): InputStream {
        val (partition, rest) = split(path) ?: throw UserError("Eso es una carpeta")
        if (rest.isEmpty()) throw UserError("Eso es una carpeta")
        val parent = "/" + (listOf(partition.name) + rest.dropLast(1)).joinToString("/")
        val e = listing(parent, partition, rest.dropLast(1)).firstOrNull { it.name.equals(rest.last(), ignoreCase = true) }
        if (e == null || e.isDir) throw UserError("No existe “${nameOf(path)}”")
        return partition.openRead(e)
    }

    private fun readOnly(): Nothing = throw UserError("El disco de la Xbox 360 se abre solo para leer")

    override fun openWrite(path: String, size: Long): OutputStream = readOnly()
    override fun mkdirs(path: String) = readOnly()
    override fun createFile(path: String) = readOnly()
    override fun delete(path: String) = readOnly()
    override fun rename(path: String, newName: String) = readOnly()

    override fun totalSpace(): Long = device.sizeBytes

    override fun close() {
        runCatching { device.close() }
    }

    companion object {
        const val ID = "fatx"
    }
}
