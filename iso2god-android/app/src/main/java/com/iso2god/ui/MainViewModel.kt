package com.iso2god.ui

import android.app.Application
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.iso2god.core.IsoJob
import com.iso2god.core.IsoReport
import com.iso2god.core.RandomReader
import com.iso2god.core.Units
import com.iso2god.core.Xdvdfs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.FileInputStream
import java.io.IOException
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

/** Lee la ISO elegida con el selector de Android, en cualquier posición, sin copiarla. */
class UriReader(pfd: ParcelFileDescriptor) : RandomReader, AutoCloseable {
    private val pfd = pfd
    private val ch: FileChannel = FileInputStream(pfd.fileDescriptor).channel
    override val size: Long = ch.size()
    override fun readFully(offset: Long, buf: ByteArray, off: Int, len: Int) {
        val bb = ByteBuffer.wrap(buf, off, len)
        var pos = offset
        while (bb.hasRemaining()) {
            val n = ch.read(bb, pos)
            if (n < 0) throw IOException("Se acabó la ISO antes de tiempo")
            pos += n
        }
    }
    override fun close() { ch.close(); pfd.close() }
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    var isoName by mutableStateOf<String?>(null); private set
    var report by mutableStateOf<IsoReport?>(null); private set
    var error by mutableStateOf<String?>(null); private set
    var busy by mutableStateOf(false); private set
    var working by mutableStateOf(false); private set   // extrayendo
    var done by mutableStateOf(0L); private set
    var total by mutableStateOf(0L); private set
    var current by mutableStateOf(""); private set
    var result by mutableStateOf<String?>(null); private set

    private var isoUri: Uri? = null
    @Volatile private var cancel = false

    private fun open(uri: Uri): UriReader {
        val pfd = getApplication<Application>().contentResolver.openFileDescriptor(uri, "r")
            ?: throw IOException("Android no deja abrir ese archivo")
        return UriReader(pfd)
    }

    fun pickIso(uri: Uri) {
        isoUri = uri
        report = null; error = null; result = null
        isoName = displayName(uri)
        busy = true
        viewModelScope.launch {
            try {
                report = withContext(Dispatchers.IO) { open(uri).use { IsoJob.analyze(it) } }
            } catch (e: Xdvdfs.NotXboxIso) {
                error = e.message
            } catch (e: Exception) {
                error = "No pude leer la ISO: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                busy = false
            }
        }
    }

    fun cancelWork() { cancel = true }

    /** Extrae todo dentro de una carpeta nueva, dentro de la carpeta que eligió el usuario. */
    fun extractTo(tree: Uri) {
        val rep = report ?: return
        val iso = isoUri ?: return
        cancel = false; result = null; error = null
        working = true; done = 0; total = rep.volume.totalBytes; current = ""
        viewModelScope.launch {
            try {
                val count = withContext(Dispatchers.IO) {
                    val ctx = getApplication<Application>()
                    val root = DocumentFile.fromTreeUri(ctx, tree) ?: throw IOException("No pude abrir esa carpeta")
                    val title = rep.xex?.titleIdHex
                    val baseName = (if (title != null) "$title " else "") +
                        (isoName?.substringBeforeLast('.') ?: "juego") + " (extraído)"
                    val base = root.createDirectory(baseName) ?: throw IOException("No pude crear la carpeta $baseName")
                    val dirs = HashMap<String, DocumentFile>().apply { put("", base) }
                    fun parentOf(path: String): DocumentFile {
                        val p = path.substringBeforeLast('/', "")
                        return dirs[p] ?: throw IOException("Falta la carpeta $p")
                    }
                    val sink = object : IsoJob.Sink {
                        override fun mkdir(path: String) {
                            val d = parentOf(path).createDirectory(path.substringAfterLast('/'))
                                ?: throw IOException("No pude crear la carpeta $path")
                            dirs[path] = d
                        }
                        override fun create(path: String, size: Long): OutputStream {
                            val f = parentOf(path).createFile("application/octet-stream", path.substringAfterLast('/'))
                                ?: throw IOException("No pude crear $path")
                            val os = ctx.contentResolver.openOutputStream(f.uri, "w")
                                ?: throw IOException("No pude escribir $path")
                            return BufferedOutputStream(os, 1 shl 20)
                        }
                    }
                    var last = 0L
                    open(iso).use { r ->
                        IsoJob.extract(r, rep.volume, sink, { d, t, name ->
                            val now = System.currentTimeMillis()
                            if (now - last > 150 || d == t) {
                                last = now
                                viewModelScope.launch(Dispatchers.Main) { done = d; total = t; current = name }
                            }
                        }, { cancel })
                    }
                }
                result = "Listo: $count archivos (${Units.size(rep.volume.totalBytes)}) extraídos y comprobados."
            } catch (e: IsoJob.Cancelled) {
                result = "Cancelado. Lo que alcanzó a copiarse quedó en la carpeta (incompleto)."
            } catch (e: Exception) {
                error = "Falló la extracción: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                working = false
            }
        }
    }

    private fun displayName(uri: Uri): String? = try {
        getApplication<Application>().contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (e: Exception) { null }
}
