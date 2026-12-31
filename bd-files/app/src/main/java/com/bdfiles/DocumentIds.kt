package com.bdfiles

import java.io.File

/** La parte pura (sin Android) de los identificadores: se prueba en la JVM. */
object DocumentIds {
    const val PRIMARY = "primary"

    fun join(root: String, relative: String) = "$root:$relative"

    fun split(documentId: String): Pair<String, String>? {
        val colon = documentId.indexOf(':')
        if (colon <= 0) return null
        return documentId.substring(0, colon) to documentId.substring(colon + 1).trim('/')
    }

    fun child(parentId: String, name: String): String {
        val (root, relative) = split(parentId) ?: return parentId
        return join(root, if (relative.isEmpty()) name else "$relative/$name")
    }

    fun parent(documentId: String): String? {
        val (root, relative) = split(documentId) ?: return null
        if (relative.isEmpty()) return null
        return join(root, relative.substringBeforeLast('/', ""))
    }

    fun isChild(parentId: String, documentId: String): Boolean {
        val (parentRoot, parentPath) = split(parentId) ?: return false
        val (root, path) = split(documentId) ?: return false
        if (parentRoot != root || hasDotDot(path)) return false
        return parentPath.isEmpty() || path == parentPath || path.startsWith("$parentPath/")
    }

    private fun hasDotDot(relative: String) = relative.split('/').any { it == ".." || it == "." }

    /** El archivo de [relative] dentro de [base], o null si intenta salir de ella. */
    fun resolve(base: File, relative: String): File? {
        if (hasDotDot(relative)) return null
        val file = if (relative.isEmpty()) base else File(base, relative)
        val canonicalBase = base.canonicalFile
        val canonical = file.canonicalFile
        return if (canonical == canonicalBase || canonical.path.startsWith(canonicalBase.path + File.separator)) file else null
    }

    fun relative(base: File, file: File): String? {
        val b = base.absoluteFile.path.trimEnd('/')
        val f = file.absoluteFile.path
        if (f == b) return ""
        return if (f.startsWith("$b/")) f.substring(b.length + 1) else null
    }

    /** Sin barras ni nombres vacíos: el nombre que manda otra app no puede escaparse de la carpeta. */
    fun safeName(name: String): String {
        val clean = name.replace('/', '_').replace('\u0000', '_').trim()
        return if (clean.isEmpty() || clean == "." || clean == "..") "sin nombre" else clean
    }

    fun uniqueChild(parent: File, name: String, directory: Boolean): File {
        var candidate = File(parent, name)
        if (!candidate.exists()) return candidate
        val dot = if (directory) -1 else name.lastIndexOf('.')
        val stem = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var n = 1
        while (candidate.exists()) candidate = File(parent, "$stem ($n)$ext").also { n++ }
        return candidate
    }

    fun mimeFor(name: String, lookup: (String) -> String?): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return (if (ext.isEmpty()) null else lookup(ext)) ?: "application/octet-stream"
    }
}
