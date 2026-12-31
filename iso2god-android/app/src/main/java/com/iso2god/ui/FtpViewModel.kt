package com.iso2god.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.iso2god.core.Shortcut
import com.iso2god.net.Console
import com.iso2god.net.FtpEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** La pestaña «Crear rutas desde FTP»: se entra a la consola, se toca un .xex y se le crea el acceso directo. */
@OptIn(ExperimentalCoroutinesApi::class)
class FtpViewModel(app: Application) : AndroidViewModel(app) {
    // Todo se queda en este celular: este archivo no entra en las copias de seguridad de Android (xml/copia.xml).
    private val prefs = app.getSharedPreferences("consola", Context.MODE_PRIVATE)
    var host by mutableStateOf(prefs.getString("ip", "") ?: "")
    var port by mutableStateOf(prefs.getString("puerto", "21") ?: "21")
    var user by mutableStateOf(prefs.getString("usuario", "xbox") ?: "xbox")
    var password by mutableStateOf(prefs.getString("clave", "") ?: "")

    var connected by mutableStateOf(false); private set
    var busy by mutableStateOf<String?>(null); private set   // qué está haciendo
    var error by mutableStateOf<String?>(null); private set
    var result by mutableStateOf<String?>(null); private set
    var path by mutableStateOf("/"); private set
    var entries by mutableStateOf<List<FtpEntry>>(emptyList()); private set
    var others by mutableStateOf(0); private set             // archivos que no son .xex y no se enseñan
    var target by mutableStateOf<Shortcut.Target?>(null); private set
    var title by mutableStateOf("")
    var icon by mutableStateOf<ByteArray?>(null); private set

    private var console: Console? = null
    private val line = Dispatchers.IO.limitedParallelism(1) // la consola atiende una cosa a la vez

    private fun work(what: String, block: suspend () -> Unit) {
        if (busy != null) return
        busy = what; error = null; result = null
        viewModelScope.launch {
            try { block() }
            catch (e: Exception) { error = e.message ?: e.javaClass.simpleName }
            finally { busy = null }
        }
    }

    fun connect() {
        val h = host.trim()
        val p = port.trim().toIntOrNull()
        if (h.isEmpty()) { error = "Falta la IP de la consola"; return }
        if (p == null || p !in 1..65535) { error = "El puerto tiene que ser un número"; return }
        prefs.edit().putString("ip", h).putString("puerto", "$p").putString("usuario", user).putString("clave", password).apply()
        work("Conectando con la consola…") {
            val c = Console(h, p, user, password)
            val top = try { withContext(line) { c.list("/") } } catch (e: Exception) { withContext(line) { c.close() }; throw e }
            console = c; connected = true; target = null
            show("/", top)
        }
    }

    fun disconnect() {
        val c = console
        console = null; connected = false; target = null; entries = emptyList(); path = "/"; error = null; result = null
        if (c != null) viewModelScope.launch(line) { c.close() }
    }

    private fun show(where: String, all: List<FtpEntry>) {
        val seen = all.filter { it.isDir || it.name.endsWith(".xex", true) }
        path = where; entries = seen; others = all.size - seen.size
    }

    private fun go(where: String) {
        val c = console ?: return
        target = null
        work("Abriendo $where…") { show(where, withContext(line) { c.list(where) }) }
    }

    private fun full(name: String) = if (path == "/") "/$name" else "$path/$name"

    /** Atrás: primero se suelta el programa escogido y luego se sube de carpeta. */
    val canGoBack: Boolean get() = connected && (target != null || path != "/")
    fun back() {
        if (busy != null) return
        if (target != null) { target = null; error = null; result = null } else if (path != "/") go(path.substringBeforeLast('/').ifEmpty { "/" })
    }

    fun open(e: FtpEntry) {
        if (e.isDir) { go(full(e.name)); return }
        val c = console ?: return
        val file = full(e.name)
        work("Mirando qué programa es…") {
            val t = withContext(line) { c.inspect(file, e.size) }
            icon = null
            title = Shortcut.suggestName(t).take(63)
            target = t
        }
    }

    fun pickIcon(uri: Uri) = work("Leyendo la imagen…") {
        icon = withContext(Dispatchers.IO) { Icono.fromUri(getApplication(), uri) }
    }

    fun create() {
        val c = console ?: return
        val t = target ?: return
        val name = title.trim().ifEmpty { Shortcut.suggestName(t) }
        val chosen = icon
        work("Creando el acceso directo…") {
            val done = withContext(line) {
                val launcher = getApplication<Application>().assets.open("acceso.xex").use { it.readBytes() }
                c.create(t, name, launcher, chosen ?: Icono.fromTitle(name)) { s -> viewModelScope.launch(Dispatchers.Main) { if (busy != null) busy = "$s…" } }
            }
            result = "Listo: «$name» quedó en la consola, comprobado" + (if (done.replaced) " (reemplazó al que ya había)" else "") +
                ". Búscalo en «Mis juegos»; si no sale, apaga y prende la consola.\nQuedó en ${done.folder}."
        }
    }

    override fun onCleared() {
        val c = console ?: return
        Thread { c.close() }.start()
    }
}
