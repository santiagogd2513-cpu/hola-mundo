package com.bdfiles.core

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.InputStream
import java.io.OutputStream

/**
 * Entrar en `Android/data` y `Android/obb` SIN Shizuku, usando permisos de carpeta del sistema (SAF).
 * Solo funciona donde Android todavía deja dar ese permiso (Android 11 y 12, y algunos 13).
 *
 * Traduce las rutas normales (`/storage/emulated/0/Android/data/…`) a las del permiso que haya guardado el usuario.
 */
class AndroidDataSafSource(
    private val context: Context,
    private val internalRoot: String,
    override val id: String = "local",
) : FileSource {
    override val title: String = "Android/data (permiso de carpeta)"
    override val rootPath: String = internalRoot

    private class Grant(val prefix: String, val source: SafSource)

    private val cache = HashMap<String, SafSource>()

    /** Dónde está montado cada almacenamiento: "primary" es el del móvil; las memorias van en /storage/<uuid>. */
    private fun volumeRoot(volumeId: String): String =
        if (volumeId == "primary") internalRoot else "/storage/$volumeId"

    /** Permisos guardados que apuntan a Android, Android/data, Android/obb o algo dentro, de cualquier almacenamiento. */
    private fun grants(): List<Grant> =
        context.contentResolver.persistedUriPermissions
            .filter { it.isReadPermission }
            .mapNotNull { p ->
                if (p.uri.authority != "com.android.externalstorage.documents") return@mapNotNull null
                val doc = runCatching { DocumentsContract.getTreeDocumentId(p.uri) }.getOrNull() ?: return@mapNotNull null
                val volume = doc.substringBefore(':', "")
                if (volume.isEmpty()) return@mapNotNull null
                // El permiso puede venir con el carácter invisible del truco: se quita para comparar rutas.
                val rel = doc.substringAfter(':').replace("\u200B", "").trim('/')
                if (rel != "Android" && !rel.startsWith("Android/")) return@mapNotNull null
                val src = cache.getOrPut(p.uri.toString()) {
                    SafSource(context, p.uri, rel, "saf:" + p.uri).also { ss ->
                        if (rel == "Android") {
                            ss.seedDocId("/data", "$doc/data")
                            ss.seedDocId("/obb", "$doc/obb")
                        }
                    }
                }
                Grant("${volumeRoot(volume)}/$rel", src)
            }

    /** true si hay algún permiso de este tipo. */
    fun hasAnyGrant(): Boolean = grants().isNotEmpty()

    private fun norm(path: String) = path.replace('\\', '/').trimEnd('/')

    private fun match(path: String): Pair<Grant, String>? {
        val p = norm(path)
        val g = grants().filter { p == it.prefix || p.startsWith(it.prefix + "/") }.maxByOrNull { it.prefix.length } ?: return null
        val rel = p.removePrefix(g.prefix)
        return g to (if (rel.isEmpty()) "/" else rel)
    }

    private fun need(path: String): Pair<Grant, String> = match(path)
        ?: throw UserError("BD Files no tiene permiso de carpeta para esta ruta.")

    override fun list(path: String): List<FileItem> {
        val p = norm(path)
        val m = match(p)
        if (m != null) {
            val (g, rel) = m
            val items = g.source.list(rel).map { it.copy(path = g.prefix + (if (it.path == "/") "" else it.path), sourceId = id) }.toMutableList()
            // Dentro de la carpeta Android: se añaden data y obb aunque el selector no las enseñe.
            if (rel == "/" && g.prefix.endsWith("/Android")) {
                for (name in listOf("data", "obb")) {
                    if (items.none { it.name == name }) items.add(FileItem(name, "${g.prefix}/$name", true, sourceId = id))
                }
            }
            return items
        }
        // Carpeta que contiene a otras con permiso: se enseñan solo esas.
        val kids = grants().filter { it.prefix.startsWith("$p/") }
            .map { it.prefix.removePrefix("$p/").substringBefore('/') }.distinct()
        if (kids.isNotEmpty()) return kids.map { FileItem(it, "$p/$it", true, sourceId = id) }
        throw UserError("BD Files no tiene permiso de carpeta para esta ruta.")
    }

    override fun stat(path: String): FileItem? {
        val m = match(path) ?: return null
        val (g, rel) = m
        return g.source.stat(rel)?.let { it.copy(path = g.prefix + (if (it.path == "/") "" else it.path), sourceId = id) }
    }

    override fun openRead(path: String): InputStream { val (g, r) = need(path); return g.source.openRead(r) }
    override fun openWrite(path: String, size: Long): OutputStream { val (g, r) = need(path); return g.source.openWrite(r, size) }
    override fun writeFrom(path: String, input: InputStream, size: Long, onProgress: (Long) -> Unit, checkCancelled: () -> Unit) {
        val (g, r) = need(path); g.source.writeFrom(r, input, size, onProgress, checkCancelled)
    }
    override fun mkdirs(path: String) { val (g, r) = need(path); g.source.mkdirs(r) }
    override fun createFile(path: String) { val (g, r) = need(path); g.source.createFile(r) }
    override fun delete(path: String) { val (g, r) = need(path); g.source.delete(r) }
    override fun rename(path: String, newName: String) { val (g, r) = need(path); g.source.rename(r, newName) }
    override fun moveWithin(from: String, to: String): Boolean {
        val a = match(from) ?: return false
        val b = match(to) ?: return false
        return a.first === b.first && a.first.source.moveWithin(a.second, b.second)
    }
}
