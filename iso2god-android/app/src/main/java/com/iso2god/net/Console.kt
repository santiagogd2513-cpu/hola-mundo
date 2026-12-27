package com.iso2god.net

import com.iso2god.core.God
import com.iso2god.core.Launch
import com.iso2god.core.Shortcut
import com.iso2god.core.Units
import com.iso2god.core.Xex
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.IOException

/** La consola vista por FTP: mirar carpetas, leer de qué programa es un .xex y dejarle el acceso directo. */
class Console(host: String, port: Int, user: String, password: String) : Closeable {
    private val client = FtpClient(host, port, user, password, FtpDeviceType.XBOX360)

    /** El servidor corta si uno se demora mirando: si la conexión se cayó, se repite una vez con una nueva. */
    private fun <T> retry(block: () -> T): T = try {
        block()
    } catch (e: IOException) {
        if (client.isConnected) throw e
        client.connect()
        block()
    }

    fun list(path: String): List<FtpEntry> = retry { client.list(path) }
        .sortedWith(compareBy<FtpEntry> { !it.isDir }.thenBy { it.name.lowercase() })

    /** Lee solo el principio del ejecutable. */
    fun inspect(path: String, size: Long): Shortcut.Target {
        val head = retry { client.openReadStream(path).use { Launch.readHead(it, size) } }
        if (head.size < 24 || String(head, 0, 4, Charsets.US_ASCII) != "XEX2") throw IOException("Eso no es un ejecutable de Xbox 360")
        if (Launch.isPlugin(head)) throw IOException("Ese archivo ${Launch.PLUGIN}. Los plugins los carga Dash Launch.")
        // un programa casero puede no traer esa información: igual sirve
        val info = try { Xex.parse(head) } catch (_: Xex.NotXex) { null }
        return Shortcut.target(path, info, size)
    }

    class Done(val folder: String, val replaced: Boolean)

    /** Arma el acceso, lo sube, lo vuelve a bajar y compara. La cabecera va de última: a medias, el menú no lo muestra. */
    fun create(t: Shortcut.Target, name: String, launcher: ByteArray, icon: ByteArray, step: (String) -> Unit): Done {
        step("Mirando qué hay en la consola")
        val drives = list("/").filter { it.isDir }.map { it.name }
        // El menú de Microsoft mira el disco interno; si no hay, el disco donde está el programa.
        val drive = drives.firstOrNull { Shortcut.diskOf(it) == "Hdd1" } ?: drives.firstOrNull { Shortcut.diskOf(it) == t.disk }
            ?: throw IOException("No encontré el disco duro de la consola en el FTP")
        val shared = "/$drive/Content/0000000000000000"
        val used = try { list(shared).filter { it.isDir }.map { it.name.uppercase() }.toSet() } catch (_: UserError) { emptySet() }

        var attempt = 0
        var replaced = false
        while ("%08X".format(Shortcut.titleId(t, attempt)) in used) {
            val old = pointsTo("$shared/%08X".format(Shortcut.titleId(t, attempt)))
            // una carpeta que quedó vacía o a medias también se puede usar
            if (old == null || old.same(t)) { replaced = old != null; break }
            if (++attempt > 50) throw IOException("No encontré un número libre para este acceso directo")
        }
        val p = Shortcut.build(launcher, name, t, Shortcut.titleId(t, attempt), icon)
        val type = "$shared/${p.titleIdHex}/%08X".format(God.CONTENT_TYPE_GOD)
        for (d in listOf("/$drive/Content", shared, "$shared/${p.titleIdHex}", type, "$type/${p.fileName}.data")) mkdir(d)
        step("Subiendo el acceso (${Units.size(p.data.size.toLong())})")
        put("$type/${p.fileName}.data/Data0000", p.data)
        put("$type/${p.fileName}", p.header)
        return Done("Content/0000000000000000/${p.titleIdHex}", replaced)
    }

    /** A qué apunta el acceso de esa carpeta; null si no hay nada o quedó a medias (sin cabecera). «?» si es de otra cosa. */
    private fun pointsTo(folder: String): Shortcut.Target? {
        val type = list(folder).firstOrNull { it.isDir && it.name == "%08X".format(God.CONTENT_TYPE_GOD) } ?: return null
        val data = list("$folder/${type.name}").firstOrNull { it.isDir && it.name.endsWith(".data", true) } ?: return null
        if (list("$folder/${type.name}").none { !it.isDir && it.size > 0 }) return null
        val part = list("$folder/${type.name}/${data.name}").firstOrNull { it.name.equals("Data0000", true) } ?: return null
        val note = if (part.size > 4L shl 20) null else Shortcut.readNote(get("$folder/${type.name}/${data.name}/${part.name}"))
        return note ?: Shortcut.Target("?", "?", 0, 0, 0)
    }

    private fun mkdir(path: String) = retry {
        try { client.mkdir(path) } catch (e: UserError) {
            // unos servidores contestan error si ya está: vale si se puede entrar
            if (!client.isConnected || !client.exists(path)) throw e
        }
    }

    private fun get(path: String): ByteArray = retry { ByteArrayOutputStream().also { client.download(path, it) }.toByteArray() }

    private fun put(path: String, b: ByteArray) {
        retry { client.upload(path, ByteArrayInputStream(b)) }
        if (!get(path).contentEquals(b)) throw IOException("El archivo ${path.substringAfterLast('/')} no quedó igual en la consola. Vuelve a intentarlo.")
    }

    override fun close() = client.disconnect()
}
