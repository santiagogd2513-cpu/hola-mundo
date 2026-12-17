package com.bdfiles

import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.os.Build
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileNotFoundException

/**
 * BD Files como «ubicación» dentro del selector de Android (el de «Usar esta carpeta» y el de adjuntar).
 *
 * Android no deja que otra app sustituya a su selector de carpetas, pero sí que añada ubicaciones propias (así
 * salen Drive o Dropbox en su menú lateral). Esta clase enseña el almacenamiento interno (y las memorias con
 * carpeta, en Android 11 o más) a través del permiso de «todos los archivos» de BD Files. Así se pueden elegir
 * carpetas aunque el «Almacenamiento interno» del sistema salga vacío, y también la raíz o Download.
 *
 * Identificadores de documento: «<raíz>:<ruta relativa>», por ejemplo «primary:Music/Radio».
 */
class BdDocumentsProvider : DocumentsProvider() {

    private val rootColumns = arrayOf(
        Root.COLUMN_ROOT_ID, Root.COLUMN_FLAGS, Root.COLUMN_TITLE, Root.COLUMN_SUMMARY,
        Root.COLUMN_DOCUMENT_ID, Root.COLUMN_ICON, Root.COLUMN_AVAILABLE_BYTES,
    )
    private val documentColumns = arrayOf(
        Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE,
        Document.COLUMN_FLAGS, Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED,
    )

    override fun onCreate(): Boolean = true

    private val ctx: Context get() = context ?: throw IllegalStateException("sin contexto")

    private fun hasAccess(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()

    private fun roots(): Map<String, Pair<String, File>> = roots(ctx)

    companion object {
        fun authority(context: Context) = context.packageName + ".documents"

        /** Raíces: el almacenamiento interno y, en Android 11 o más, cada memoria montada con carpeta. */
        fun roots(context: Context): Map<String, Pair<String, File>> {
            val out = LinkedHashMap<String, Pair<String, File>>()
            out[DocumentIds.PRIMARY] = "Almacenamiento interno" to Environment.getExternalStorageDirectory()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val manager = context.getSystemService(StorageManager::class.java)
                manager?.storageVolumes?.forEach { volume ->
                    val dir = volume.directory ?: return@forEach
                    val uuid = volume.uuid ?: return@forEach
                    if (!volume.isPrimary && volume.state == Environment.MEDIA_MOUNTED) {
                        out[uuid] = volume.getDescription(context) to dir
                    }
                }
            }
            return out
        }

        /**
         * La carpeta [dir] como «árbol» de este provider: lo que devuelve el selector de carpetas de Android.
         * La app que lo recibe puede leer, crear y escribir dentro, y guardar el permiso para siempre.
         */
        fun treeUriFor(context: Context, dir: File): android.net.Uri? {
            for ((root, entry) in roots(context)) {
                val relative = DocumentIds.relative(entry.second, dir) ?: continue
                return DocumentsContract.buildTreeDocumentUri(authority(context), DocumentIds.join(root, relative))
            }
            return null
        }

        /** El archivo [file] como documento suelto de este provider (lo que devuelve «Guardar como»). */
        fun documentUriFor(context: Context, file: File): android.net.Uri? {
            for ((root, entry) in roots(context)) {
                val relative = DocumentIds.relative(entry.second, file) ?: continue
                return DocumentsContract.buildDocumentUri(authority(context), DocumentIds.join(root, relative))
            }
            return null
        }
    }

    private fun fileFor(documentId: String): File {
        val (root, relative) = DocumentIds.split(documentId) ?: throw FileNotFoundException(documentId)
        val base = roots()[root]?.second ?: throw FileNotFoundException(documentId)
        return DocumentIds.resolve(base, relative) ?: throw FileNotFoundException(documentId)
    }

    private fun idFor(file: File): String {
        for ((root, entry) in roots()) {
            DocumentIds.relative(entry.second, file)?.let { return DocumentIds.join(root, it) }
        }
        throw FileNotFoundException(file.path)
    }

    override fun queryRoots(projection: Array<out String>?): Cursor {
        val cursor = MatrixCursor(projection ?: rootColumns)
        for ((root, entry) in roots()) {
            val (title, dir) = entry
            cursor.newRow().apply {
                add(Root.COLUMN_ROOT_ID, root)
                add(
                    Root.COLUMN_FLAGS,
                    Root.FLAG_SUPPORTS_CREATE or Root.FLAG_SUPPORTS_IS_CHILD or Root.FLAG_LOCAL_ONLY,
                )
                add(Root.COLUMN_TITLE, "BD Files")
                add(
                    Root.COLUMN_SUMMARY,
                    if (hasAccess()) title else "$title (abre BD Files y dale el permiso de archivos)",
                )
                add(Root.COLUMN_DOCUMENT_ID, DocumentIds.join(root, ""))
                add(Root.COLUMN_ICON, R.drawable.ic_launcher)
                add(Root.COLUMN_AVAILABLE_BYTES, runCatching { dir.usableSpace }.getOrDefault(0L))
            }
        }
        return cursor
    }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        val cursor = MatrixCursor(projection ?: documentColumns)
        addRow(cursor, documentId, fileFor(documentId))
        return cursor
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val cursor = MatrixCursor(projection ?: documentColumns)
        val parent = fileFor(parentDocumentId)
        if (hasAccess()) {
            parent.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))?.forEach {
                addRow(cursor, DocumentIds.child(parentDocumentId, it.name), it)
            }
        }
        cursor.setNotificationUri(
            ctx.contentResolver,
            DocumentsContract.buildChildDocumentsUri(authority, parentDocumentId),
        )
        return cursor
    }

    private fun addRow(cursor: MatrixCursor, documentId: String, file: File) {
        val isRoot = DocumentIds.split(documentId)?.second.isNullOrEmpty()
        val writable = hasAccess() && file.canWrite()
        var flags = 0
        if (file.isDirectory) {
            if (writable) flags = flags or Document.FLAG_DIR_SUPPORTS_CREATE
        } else if (writable) {
            flags = flags or Document.FLAG_SUPPORTS_WRITE
        }
        if (writable && !isRoot) {
            flags = flags or Document.FLAG_SUPPORTS_DELETE or Document.FLAG_SUPPORTS_RENAME
        }
        cursor.newRow().apply {
            add(Document.COLUMN_DOCUMENT_ID, documentId)
            add(Document.COLUMN_DISPLAY_NAME, if (isRoot) "BD Files" else file.name)
            add(Document.COLUMN_MIME_TYPE, mimeOf(file))
            add(Document.COLUMN_FLAGS, flags)
            add(Document.COLUMN_SIZE, if (file.isDirectory) null else file.length())
            add(Document.COLUMN_LAST_MODIFIED, file.lastModified())
        }
    }

    private fun mimeOf(file: File): String =
        if (file.isDirectory) Document.MIME_TYPE_DIR else DocumentIds.mimeFor(file.name) { extension ->
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
        }

    override fun getDocumentType(documentId: String): String = mimeOf(fileFor(documentId))

    override fun isChildDocument(parentDocumentId: String, documentId: String): Boolean =
        DocumentIds.isChild(parentDocumentId, documentId)

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?,
    ): ParcelFileDescriptor {
        val file = fileFor(documentId)
        val result = ParcelFileDescriptor.open(file, ParcelFileDescriptor.parseMode(mode))
        if (mode.contains('w')) notifyParent(documentId)
        return result
    }

    override fun createDocument(parentDocumentId: String, mimeType: String, displayName: String): String {
        val parent = fileFor(parentDocumentId)
        val target = DocumentIds.uniqueChild(parent, DocumentIds.safeName(displayName), mimeType == Document.MIME_TYPE_DIR)
        val ok = if (mimeType == Document.MIME_TYPE_DIR) target.mkdir() else target.createNewFile()
        if (!ok) throw FileNotFoundException("No se pudo crear ${target.path}")
        notifyChildren(parentDocumentId)
        return DocumentIds.child(parentDocumentId, target.name)
    }

    override fun deleteDocument(documentId: String) {
        val file = fileFor(documentId)
        if (DocumentIds.split(documentId)?.second.isNullOrEmpty()) throw FileNotFoundException("No se borra la raíz")
        if (!file.deleteRecursively()) throw FileNotFoundException("No se pudo borrar ${file.path}")
        notifyParent(documentId)
    }

    override fun renameDocument(documentId: String, displayName: String): String {
        val file = fileFor(documentId)
        val target = File(file.parentFile, DocumentIds.safeName(displayName))
        if (target.exists() || !file.renameTo(target)) throw FileNotFoundException("No se pudo renombrar a ${target.name}")
        notifyParent(documentId)
        return idFor(target)
    }

    private fun notifyChildren(parentDocumentId: String) {
        ctx.contentResolver.notifyChange(DocumentsContract.buildChildDocumentsUri(authority, parentDocumentId), null)
    }

    private fun notifyParent(documentId: String) {
        DocumentIds.parent(documentId)?.let { notifyChildren(it) }
    }

    private val authority: String get() = authority(ctx)
}
