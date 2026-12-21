package com.iso2god.ui

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.IOException

/** Lectura rápida de carpetas elegidas con el selector de Android (sin DocumentFile, que es lento con muchos archivos). */
object Saf {
    class Item(val uri: Uri, val docId: String, val name: String, val isDir: Boolean, val size: Long)

    fun rootId(tree: Uri): String = DocumentsContract.getTreeDocumentId(tree)

    fun children(ctx: Context, tree: Uri, parentId: String): List<Item> {
        val q = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
        val cols = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
        )
        val out = ArrayList<Item>()
        ctx.contentResolver.query(q, cols, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val name = c.getString(1) ?: continue
                val dir = c.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR
                val size = if (c.isNull(3)) 0L else c.getLong(3)
                out.add(Item(DocumentsContract.buildDocumentUriUsingTree(tree, id), id, name, dir, size))
            }
        } ?: throw IOException("Android no deja leer esa carpeta")
        return out
    }

    fun name(ctx: Context, tree: Uri, docId: String): String? = try {
        ctx.contentResolver.query(
            DocumentsContract.buildDocumentUriUsingTree(tree, docId),
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null,
        )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (e: Exception) { null }
}
