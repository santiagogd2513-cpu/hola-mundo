package com.bdfiles.net

import com.bdfiles.core.InsideProgress
import com.bdfiles.core.InsideResult
import com.bdfiles.core.UserError
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Un juego de usuario y contraseña habitual para un aparato. */
class FtpCredential(val user: String, val password: String, val from: String)

/** Tipo de aparato al otro lado: cambia los valores por defecto y las manías del servidor. */
enum class FtpDeviceType(val label: String, val hint: String) {
    XBOX360(
        "Xbox 360",
        "Se configura para Aurora (usuario y contraseña «xboxftp»). Si usas FSD, XeXMenu o " +
            "DashLaunch, prueba «xbox». Una sola conexión, esperas largas y sin UTF-8: " +
            "los servidores de Xbox no lo entienden.",
    ),
    PC_OTHER(
        "PC u otro",
        "Servidor FTP normal: UTF-8 activado, esperas cortas y varias conexiones a la vez.",
    ),
    PS3(
        "PlayStation 3",
        "Para multiMAN o webMAN: usuario y contraseña «root». Una sola conexión y " +
            "arranca en /dev_hdd0.",
    ),
    ROUTER_NAS(
        "Router o NAS",
        "Equipos que a veces solo admiten modo activo. Si el listado se queda colgado, " +
            "desactiva el modo pasivo.",
    );

    /** Usuarios y contraseñas que se prueban por orden si falla el que has puesto. */
    val knownCredentials: List<FtpCredential>
        get() = when (this) {
            XBOX360 -> listOf(
                FtpCredential("xboxftp", "xboxftp", "Aurora"),
                FtpCredential("xbox", "xbox", "FSD / XeXMenu / DashLaunch"),
                FtpCredential("anonymous", "anonymous", "sin contraseña"),
            )
            PS3 -> listOf(
                FtpCredential("root", "root", "multiMAN / webMAN"),
                FtpCredential("anonymous", "anonymous", "sin contraseña"),
            )
            else -> emptyList()
        }

    val defaultUser: String get() = knownCredentials.firstOrNull()?.user ?: "anonymous"
    val defaultPass: String get() = knownCredentials.firstOrNull()?.password ?: "bdfiles@local"
    val utf8: Boolean get() = this == PC_OTHER
    val timeoutMs: Int get() = if (this == PC_OTHER) 15_000 else 45_000
    val defaultPassive: Boolean get() = this != ROUTER_NAS

    /** Las consolas solo aguantan una conexión a la vez. */
    val defaultConnections: Int get() = if (this == XBOX360 || this == PS3) 1 else 2

    /** true si el número de conexiones no se debe poder cambiar. */
    val connectionsLocked: Boolean get() = this == XBOX360 || this == PS3

    val startPath: String
        get() = when (this) {
            PS3 -> "/dev_hdd0"
            else -> "/"
        }
}

class FtpEntry(
    val name: String,
    val isDir: Boolean,
    val size: Long,
    val modified: Long,
)

/**
 * Cliente FTP escrito desde cero (RFC 959), pensado también para consolas.
 * No usa ninguna librería de FTP: habla el protocolo directamente por sockets.
 *
 * Guarda un registro de todo lo que manda y recibe, para poder enseñárselo
 * al usuario cuando algo falla.
 */
class FtpClient(
    private val host: String,
    private val port: Int = 21,
    private val user: String,
    private val password: String,
    private val deviceType: FtpDeviceType = FtpDeviceType.PC_OTHER,
    private val passive: Boolean = deviceType.defaultPassive,
    private val timeoutMs: Int = deviceType.timeoutMs,
) {
    private var control: Socket? = null
    private var reader: BufferedReader? = null
    private var writer: OutputStream? = null
    private val charset: Charset = if (deviceType.utf8) Charsets.UTF_8 else Charsets.ISO_8859_1

    /** Todo lo hablado con el servidor, para enseñarlo si hay problemas. */
    private val logLines = java.util.Collections.synchronizedList(ArrayList<String>())

    /** Usuario y contraseña con los que se logró entrar. */
    var workingCredential: FtpCredential? = null
        private set

    val log: List<String> get() = ArrayList(logLines)

    val logText: String get() = log.joinToString("\n")

    /** Las conexiones abiertas, para poder soltarlas de golpe si se cancela y el aparato no contesta. */
    private val live = java.util.Collections.synchronizedSet(HashSet<Socket>())

    private fun Socket.tracked(): Socket = also { s ->
        synchronized(live) { live.removeAll { it.isClosed }; live.add(s) }
    }

    /** Cierra sin despedirse: lo que haya en camino se tira en vez de esperar a que el aparato lo reciba. */
    private fun slam(s: Socket) {
        runCatching { s.setSoLinger(true, 0) }
        runCatching { s.close() }
    }

    /**
     * Suelta todo ahora mismo, desde otro hilo: lo que estuviera esperando al aparato falla al instante. La próxima orden
     * abre una conexión nueva.
     */
    fun breakNow() {
        note("✗ Cancelado: se cortan las conexiones")
        synchronized(live) { live.toList() }.forEach { slam(it) }
    }

    private fun note(line: String) {
        if (logLines.size > 400) logLines.removeAt(0)
        logLines.add(line)
    }

    /** Última respuesta recibida, útil para mensajes de error. */
    var lastReply: String = ""
        private set

    val isConnected: Boolean get() = control?.isConnected == true && control?.isClosed == false

    // ------------------------------------------------------------ conexión

    @Synchronized
    fun connect() {
        if (isConnected) return
        logLines.clear()
        note("→ Conectando a $host:$port (espera máxima ${timeoutMs / 1000} s)")

        val s = Socket().tracked()
        try {
            s.connect(InetSocketAddress(host, port), timeoutMs)
        } catch (e: Exception) {
            note("✗ No se pudo abrir la conexión: ${e.javaClass.simpleName}: ${e.message}")
            throw UserError(
                "No se pudo conectar a $host:$port.\n\n" +
                    connectionAdvice() +
                    "\n\nDetalle: ${e.message ?: e.javaClass.simpleName}",
            )
        }
        s.soTimeout = timeoutMs
        s.keepAlive = true
        s.tcpNoDelay = true
        control = s
        reader = BufferedReader(InputStreamReader(s.getInputStream(), charset))
        writer = BufferedOutputStream(s.getOutputStream())
        note("✓ Conexión abierta")

        val hello = try {
            readReply()
        } catch (e: Exception) {
            disconnect()
            throw UserError(
                "El aparato aceptó la conexión pero no saludó.\n\n" +
                    "Suele pasar cuando el puerto $port no es de FTP, o cuando el servidor del " +
                    "aparato está colgado. Prueba a reiniciar el FTP en la consola.",
            )
        }
        if (hello.code !in 200..299) {
            disconnect()
            throw UserError("El servidor rechazó la conexión:\n${hello.text}")
        }
        // Solo a FTP 360 se le pregunta por los carriles: los demás servidores siguen exactamente como estaban.
        lanes = if ("FTP 360" in hello.text && passive && !lanesBroken) null else 1

        // Se prueba lo que haya puesto el usuario y, si no, los datos típicos del aparato.
        val attempts = ArrayList<FtpCredential>()
        attempts.add(FtpCredential(user, password, "los que pusiste"))
        for (c in deviceType.knownCredentials) {
            if (attempts.none { it.user == c.user && it.password == c.password }) attempts.add(c)
        }

        var lastError = ""
        for (cred in attempts) {
            if (login(cred)) {
                workingCredential = cred
                note("✓ Dentro con el usuario «${cred.user}» (${cred.from})")
                if (deviceType.utf8) runCatching { command("OPTS UTF8 ON") }
                command("TYPE I")
                return
            }
            lastError = lastReply
            // Algunos servidores cortan tras un fallo: se vuelve a abrir la conexión.
            if (!isConnected && cred !== attempts.last()) {
                note("… el servidor cortó, reabriendo para el siguiente intento")
                reopenControl() ?: break
            }
        }

        disconnect()
        throw UserError(
            "El usuario o la contraseña no son correctos.\n\n" +
                credentialAdvice() +
                "\n\nRespuesta del servidor: ${lastError.ifBlank { "ninguna" }}",
        )
    }

    /** Vuelve a abrir la conexión de control. Devuelve null si no se pudo. */
    private fun reopenControl(): Socket? = runCatching {
        runCatching { control?.close() }
        val s = Socket().tracked()
        s.connect(InetSocketAddress(host, port), timeoutMs)
        s.soTimeout = timeoutMs
        control = s
        reader = BufferedReader(InputStreamReader(s.getInputStream(), charset))
        writer = BufferedOutputStream(s.getOutputStream())
        readReply()
        s
    }.getOrNull()

    private fun login(cred: FtpCredential): Boolean {
        val userReply = runCatching { command("USER ${cred.user}") }.getOrNull() ?: return false
        if (userReply.code in 200..299) return true
        if (userReply.code !in 300..399) return false
        val passReply = runCatching { command("PASS ${cred.password}") }.getOrNull() ?: return false
        return passReply.code in 200..299
    }

    private fun connectionAdvice(): String = when (deviceType) {
        FtpDeviceType.XBOX360 ->
            "Comprueba en la Xbox:\n" +
                "• Que el FTP está encendido (en Aurora: Ajustes → Red → Servidor FTP).\n" +
                "• Que la IP es la que sale en la consola y no ha cambiado.\n" +
                "• Que la Xbox y el móvil están en la misma red wifi.\n" +
                "• Que el móvil no está usando datos móviles en vez del wifi."
        FtpDeviceType.PS3 ->
            "Comprueba en la PS3 que multiMAN o webMAN tiene el FTP encendido y que " +
                "la consola y el móvil están en la misma red."
        else ->
            "Comprueba que el aparato está encendido, que la dirección y el puerto son " +
                "correctos y que los dos están en la misma red."
    }

    private fun credentialAdvice(): String {
        val list = deviceType.knownCredentials
        if (list.isEmpty()) return "Revisa el usuario y la contraseña del servidor."
        return "Probé estos, y ninguno valió:\n" +
            list.joinToString("\n") { "• ${it.user} / ${it.password}  (${it.from})" } +
            "\n\nMira en la consola qué usuario tiene puesto el servidor FTP."
    }

    @Synchronized
    fun disconnect() {
        runCatching { if (isConnected) sendLine("QUIT") }
        runCatching { reader?.close() }
        runCatching { writer?.close() }
        runCatching { control?.close() }
        control = null
        reader = null
        writer = null
    }

    /** Manda un NOOP para que el servidor no corte la conexión por inactividad. */
    fun keepAlive() {
        runCatching { if (isConnected) command("NOOP") }
    }

    // ------------------------------------------------------------ protocolo

    private class Reply(val code: Int, val text: String)

    private fun sendLine(line: String) {
        val w = writer ?: throw UserError("No hay conexión con el servidor FTP")
        val shown = if (line.startsWith("PASS ")) "PASS ******" else line
        note("→ $shown")
        w.write((line + "\r\n").toByteArray(charset))
        w.flush()
    }

    private fun readReply(quietProgress: Boolean = false): Reply {
        val r = reader ?: throw UserError("No hay conexión con el servidor FTP")
        val first = r.readLine() ?: throw UserError("El servidor cerró la conexión")
        if (quietProgress && first.startsWith("110 ")) {
            // Avance de una copia dentro de la consola: uno por segundo, no se anota (llenaría el registro).
            lastReply = first
            return Reply(110, first)
        }
        val sb = StringBuilder(first)
        val code = first.take(3).toIntOrNull() ?: 0
        // Respuesta de varias líneas: "250-texto" ... "250 fin"
        if (first.length > 3 && first[3] == '-') {
            val endPrefix = "${first.take(3)} "
            while (true) {
                val line = r.readLine() ?: break
                sb.append('\n').append(line)
                if (line.startsWith(endPrefix)) break
            }
        }
        lastReply = sb.toString()
        note("← $lastReply")
        return Reply(code, lastReply)
    }

    @Synchronized
    private fun command(cmd: String): Reply {
        try {
            sendLine(cmd)
            return readReply()
        } catch (e: java.io.IOException) {
            dropControl()
            throw e
        }
    }

    /** La conexión se rompió: se suelta para que lo siguiente abra una nueva en vez de seguir con una muerta. */
    private fun dropControl() {
        runCatching { control?.close() }
        control = null
        reader = null
        writer = null
    }

    private fun requireOk(cmd: String, vararg okCodes: IntRange): Reply {
        val r = command(cmd)
        if (okCodes.none { r.code in it }) {
            throw UserError("El servidor respondió a «${cmd.substringBefore(' ')}»:\n${r.text}")
        }
        return r
    }

    /**
     * Abre la conexión de datos. Prueba, por orden: pasivo (PASV), pasivo moderno
     * (EPSV) y, si nada funciona, modo activo.
     */
    private fun openData(transferCommand: String, offset: Long = 0): Pair<Socket, ServerSocket?> {
        val problems = ArrayList<String>()

        if (passive) {
            passiveSocket("PASV", problems)?.let { return startTransfer(it, null, transferCommand, offset) }
            passiveSocket("EPSV", problems)?.let { return startTransfer(it, null, transferCommand, offset) }
        }
        activeSocket(problems)?.let { (sock, server) -> return startTransfer(sock, server, transferCommand, offset) }

        throw UserError(
            "No se pudo abrir la conexión de datos con el servidor.\n\n" +
                problems.joinToString("\n") { "• $it" } +
                "\n\nPrueba a cambiar el modo pasivo en los ajustes del servidor.",
        )
    }

    private fun passiveSocket(mode: String, problems: ArrayList<String>): Socket? {
        val r = runCatching { command(mode) }.getOrElse {
            problems.add("$mode: ${it.message}")
            return null
        }
        val dataPort: Int = when {
            mode == "PASV" && r.code == 227 -> {
                val m = Regex("(\\d+)\\s*,\\s*(\\d+)\\s*,\\s*(\\d+)\\s*,\\s*(\\d+)\\s*,\\s*(\\d+)\\s*,\\s*(\\d+)")
                    .find(r.text)
                if (m == null) {
                    problems.add("PASV: no se entendió la respuesta")
                    return null
                }
                (m.groupValues[5].toInt() shl 8) + m.groupValues[6].toInt()
            }
            mode == "EPSV" && r.code == 229 -> {
                val m = Regex("\\((.)\\1\\1(\\d+)\\1\\)").find(r.text)
                if (m == null) {
                    problems.add("EPSV: no se entendió la respuesta")
                    return null
                }
                m.groupValues[2].toInt()
            }
            else -> {
                problems.add("$mode: ${r.text.take(80)}")
                return null
            }
        }
        // Algunos equipos dan una IP interna que no vale: se usa la que ya tenemos.
        val dataHost = control?.inetAddress?.hostAddress ?: host
        return runCatching {
            val sock = Socket().tracked()
            sock.connect(InetSocketAddress(dataHost, dataPort), timeoutMs)
            sock.soTimeout = timeoutMs
            note("✓ Datos por $mode en $dataHost:$dataPort")
            sock
        }.getOrElse {
            problems.add("$mode: no se pudo conectar al puerto $dataPort (${it.message})")
            null
        }
    }

    private fun activeSocket(problems: ArrayList<String>): Pair<Socket, ServerSocket>? {
        val server = runCatching { ServerSocket(0) }.getOrElse {
            problems.add("Activo: no se pudo abrir un puerto local")
            return null
        }
        server.soTimeout = timeoutMs
        val local = control?.localAddress?.hostAddress
        if (local == null) {
            server.close()
            problems.add("Activo: no se sabe la dirección local")
            return null
        }
        val p = server.localPort
        val r = runCatching { command("PORT ${local.replace('.', ',')},${p shr 8},${p and 0xFF}") }.getOrNull()
        if (r == null || r.code !in 200..299) {
            server.close()
            problems.add("Activo: el servidor rechazó PORT (${r?.text?.take(60) ?: "sin respuesta"})")
            return null
        }
        note("✓ Esperando conexión de datos en modo activo, puerto $p")
        return Socket() to server
    }

    /** Manda la orden de transferencia y deja lista la conexión de datos. */
    private fun startTransfer(
        socket: Socket,
        server: ServerSocket?,
        transferCommand: String,
        offset: Long = 0,
    ): Pair<Socket, ServerSocket?> {
        // REST va pegado a la orden: algunos servidores lo olvidan si en medio llega otra cosa.
        if (offset > 0) {
            val rest = runCatching { command("REST $offset") }.getOrNull()
            if (rest == null || rest.code !in 300..399) {
                runCatching { socket.close() }
                runCatching { server?.close() }
                throw com.bdfiles.core.CannotContinue("El servidor no sabe seguir desde la mitad")
            }
        }
        val reply = runCatching { command(transferCommand) }.getOrElse {
            runCatching { socket.close() }
            runCatching { server?.close() }
            throw UserError("El servidor no respondió a «${transferCommand.substringBefore(' ')}»: ${it.message}")
        }
        if (reply.code !in 100..299) {
            runCatching { socket.close() }
            runCatching { server?.close() }
            throw Refused(reply.text, reply.code)
        }
        // En modo activo, el servidor se conecta a nosotros después de la orden.
        if (server != null) {
            val accepted = runCatching { server.accept() }.getOrElse {
                runCatching { server.close() }
                throw UserError("El servidor no llegó a conectarse (modo activo): ${it.message}")
            }
            accepted.tracked().soTimeout = timeoutMs
            return accepted to server
        }
        return socket to null
    }

    /** La transferencia empezó, pero al final el servidor dijo que no. */
    private class BadEnd(reply: String, val code: Int) : UserError("La transferencia no terminó bien:\n$reply")

    private fun finishTransfer() {
        val r = try {
            readReply()
        } catch (e: java.io.IOException) {
            dropControl()
            throw e
        }
        if (r.code !in 200..299) throw BadEnd(r.text, r.code)
    }

    // ------------------------------------------------------------ operaciones

    fun pwd(): String {
        val r = runCatching { command("PWD") }.getOrNull() ?: return "/"
        return Regex("\"(.*)\"").find(r.text)?.groupValues?.get(1) ?: "/"
    }

    /**
     * Lista una carpeta. Prueba primero entrando en ella (CWD + LIST), que es lo que
     * mejor entienden las consolas, y si no, pasándole la ruta a LIST.
     */
    fun list(path: String): List<FtpEntry> {
        connect()
        val target = normalize(path)
        val cwd = runCatching { command("CWD $target") }.getOrNull()
        val inside = cwd != null && cwd.code in 200..299
        if (!inside) note("… CWD no funcionó, se probará LIST con la ruta")

        val text = runCatching {
            readData(if (inside) "LIST" else "LIST $target")
        }.getOrElse { first ->
            // Último intento: algunos servidores solo responden a LIST -la
            runCatching { readData("LIST -la $target") }.getOrElse { throw first }
        }

        val entries = parseList(text)
        if (entries.isEmpty() && text.isNotBlank()) {
            note("⚠ Llegó texto pero no se entendió el formato del listado:")
            note(text.lines().take(3).joinToString("\n"))
        }
        return entries
    }

    private fun readData(command: String): String {
        val (socket, server) = openData(command)
        val text = try {
            socket.getInputStream().readBytes().toString(charset)
        } finally {
            runCatching { socket.close() }
            runCatching { server?.close() }
        }
        finishTransfer()
        return text
    }

    fun size(path: String): Long {
        connect()
        return sizeOf(path) ?: -1
    }

    fun exists(path: String): Boolean {
        connect()
        if (size(path) >= 0) return true
        val saved = runCatching { pwd() }.getOrNull()
        val ok = runCatching { command("CWD ${normalize(path)}").code in 200..299 }.getOrDefault(false)
        if (saved != null) runCatching { command("CWD $saved") }
        return ok
    }

    /** El servidor contestó que no a una transferencia, pero la conexión sigue bien. */
    private class Refused(val reply: String, val code: Int = 0) : UserError("El servidor rechazó la orden:\n$reply")

    /**
     * Cómo quiere cada orden los archivos: true = entrando antes a la carpeta y por su nombre (así es el FTP de
     * Freestyle); false = con la ruta entera. Se aprende de lo que va funcionando.
     */
    private val byName = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    private fun startsByName(verb: String): Boolean = byName[verb] ?: byName.containsValue(true)

    /** Entra a la carpeta de [full] y devuelve el nombre suelto. */
    private fun enterFolderOf(full: String): String {
        val r = command("CWD ${full.substringBeforeLast('/').ifEmpty { "/" }}")
        if (r.code !in 200..299) throw Refused(r.text, r.code)
        return full.substringAfterLast('/')
    }

    /**
     * Hace [action] con la ruta entera y, si el servidor la rechaza, por su nombre (o al revés, si ya se sabe que
     * esa es la que sirve). Un rechazo no cambia nada en el servidor: por eso se puede pedir otra vez.
     */
    private fun <T> eitherWay(verb: String, path: String, action: (String) -> T): T {
        val full = normalize(path)
        val nameFirst = startsByName(verb)
        fun go(named: Boolean): T = action(if (named) enterFolderOf(full) else full).also {
            if (named && byName[verb] != true) note("✓ $verb: este servidor lo quiere por su nombre")
            byName[verb] = named
        }
        val no = try {
            return go(nameFirst)
        } catch (e: Refused) {
            e
        }
        // Sin espacio, sin permiso para entrar o servicio cerrado: de la otra forma daría lo mismo.
        if (no.code in NOT_ABOUT_PATH) throw no
        try {
            return go(!nameFirst)
        } catch (e: Refused) {
            val (whole, named) = if (nameFirst) e.reply to no.reply else no.reply to e.reply
            throw Refused(if (whole == named) whole else "Con la ruta entera: $whole\nPor su nombre: $named", no.code)
        }
    }

    /** Una orden sobre [path] que tiene que salir bien. */
    private fun change(verb: String, path: String, okCodes: IntRange = 200..299): Reply = eitherWay(verb, path) { target ->
        command("$verb $target").also { if (it.code !in okCodes) throw Refused(it.text, it.code) }
    }

    private fun openFile(path: String, offset: Long = 0): Pair<Socket, ServerSocket?> = try {
        eitherWay("RETR", path) { openData("RETR $it", offset) }
    } catch (e: Refused) {
        throw UserError("El servidor no quiso dar el archivo.\n${e.reply}")
    }

    /** Descarga un archivo. [onProgress] recibe los bytes que lleva. */
    fun download(path: String, out: OutputStream, onProgress: (Long) -> Unit = {}) {
        connect()
        val (socket, server) = openFile(path)
        try {
            val input = BufferedInputStream(socket.getInputStream(), BUFFER)
            val buf = ByteArray(BUFFER)
            var total = 0L
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                total += n
                onProgress(total)
            }
            out.flush()
        } finally {
            runCatching { socket.close() }
            runCatching { server?.close() }
        }
        finishTransfer()
    }

    /** Sube un archivo. */
    fun upload(path: String, input: InputStream, onProgress: (Long) -> Unit = {}) = uploadAt(path, input, 0, onProgress = onProgress)

    /**
     * Sube desde [offset] en adelante (0 = el archivo entero). [onProgress] cuenta desde el principio del archivo.
     * Con [size] (lo que mide el archivo entero) y FTP 360 V2.3 va por varios carriles a la vez.
     */
    fun uploadAt(path: String, input: InputStream, offset: Long, size: Long = -1, onProgress: (Long) -> Unit = {}) {
        connect()
        if (size - offset >= LANES_FROM && sendByLanes("STOR ${normalize(path)}", offset, input, size - offset) { onProgress(offset + it) }) {
            checkSize(path, size)
            return
        }
        val (socket, server) = eitherWay("STOR", path) { openData("STOR $it", offset) }
        var total = offset
        try {
            // Búfer de envío pequeño: así el avance que se ve es lo que de verdad va saliendo hacia el aparato,
            // y no varios MB guardados en el móvil (que hacían que la barra se quedara en el 99 %).
            runCatching { socket.sendBufferSize = 64 * 1024 }
            // Al cerrar, esperar a que salgan los últimos datos en vez de cortar.
            runCatching { socket.setSoLinger(true, 120) }
            val out = BufferedOutputStream(socket.getOutputStream(), BUFFER)
            val buf = ByteArray(BUFFER)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                total += n
                onProgress(total)
            }
            out.flush()
            runCatching { socket.shutdownOutput() }
        } catch (e: Throwable) {
            // Cancelada o cortada: se oye la respuesta que quedó pendiente, o la orden siguiente la tomaría por suya.
            // Sin esperar a que la consola reciba lo que iba en camino: eso podía tardar dos minutos.
            slam(socket)
            reasonOfCut(emptyList())
            throw e
        } finally {
            runCatching { socket.close() }
            runCatching { server?.close() }
        }
        // La consola puede tardar en terminar de escribir en su disco: se le da tiempo de sobra antes de dar error.
        val ctl = control
        val oldTimeout = ctl?.soTimeout ?: timeoutMs
        try {
            runCatching { ctl?.soTimeout = maxOf(timeoutMs, 300_000) }
            finishTransfer()
        } catch (e: BadEnd) {
            // Dijo que sí y al final que no: puede ser por la ruta. Lo enviado ya se gastó, pero la próxima va al revés.
            if (e.code in 550..553 && e.code !in NOT_ABOUT_PATH) byName["STOR"] = byName["STOR"] != true
            throw e
        } finally {
            runCatching { ctl?.soTimeout = oldTimeout }
        }
        checkSize(path, total)
    }

    /** Si el servidor sabe decir el tamaño, tiene que coincidir con lo enviado. */
    private fun checkSize(path: String, total: Long) {
        val remote = sizeOf(path)
        if (remote != null && remote != total) {
            note("✗ Tamaño en el servidor: $remote bytes; enviados: $total")
            throw UserError("La subida quedó incompleta: el servidor tiene $remote bytes de $total. Vuelve a intentarlo.")
        }
    }

    // ------------------------------------------------------------ carriles (FTP 360 V2.3)

    /** Cuántas conexiones de datos se usan por archivo: null = todavía no se sabe si el servidor conoce los carriles. */
    @Volatile private var lanes: Int? = null

    /** Por cuántos carriles fue la última subida grande (1 = como siempre). */
    @Volatile var lastLanes: Int = 1
        private set

    /** Si alguna vez no se dejaron abrir, no se insiste: sigue por una sola conexión. */
    private var lanesBroken = false

    private fun lanesToUse(): Int = lanes ?: (if ("CARRILES" in features()) LANES else 1).also { lanes = it }

    private fun giveUpLanes() {
        lanesBroken = true
        lanes = 1
    }

    /**
     * La subida por carriles no terminó: se cierran de golpe y se oye qué dice la consola (un disco lleno, por ejemplo).
     * Hay que esperar su respuesta: mientras no la da, todavía tiene el archivo abierto y no lo dejaría borrar.
     */
    private fun reasonOfCut(sockets: List<Socket>): String {
        sockets.forEach { slam(it) }
        return try {
            control?.soTimeout = CUT_WAIT
            readReply().text.also { control?.soTimeout = timeoutMs }
        } catch (_: Exception) {
            dropControl()
            ""
        }
    }

    /**
     * Manda [length] bytes de [input] repartidos en varias conexiones. Con una sola, lo que cabe en el búfer se va y hay que
     * esperar el «recibido» de la consola; con varias, mientras una espera las otras siguen. El bloque 0 va por el carril
     * 0, el 1 por el 1... y se da la vuelta; la consola los lee en ese orden, así que en su disco todo queda seguido.
     *
     * Devuelve false, sin haber leído nada de [input], si hay que hacerlo por una sola conexión.
     */
    private fun sendByLanes(transferCommand: String, offset: Long, input: InputStream, length: Long, onProgress: (Long) -> Unit): Boolean {
        lastLanes = 1
        val count = lanesToUse()
        if (count < 2) return false
        if (command("SITE CARRILES $count $LANE_BLOCK $length").code !in 200..299) { lanes = 1; return false }
        val sockets = ArrayList<Socket>()
        try {
            val problems = ArrayList<String>()
            val first = passiveSocket("PASV", problems) ?: passiveSocket("EPSV", problems)
            val opened = first != null && runCatching {
                sockets.add(first)
                while (sockets.size < count) {
                    val s = Socket().tracked()
                    sockets.add(s)
                    s.connect(first.remoteSocketAddress, timeoutMs)
                }
                sockets.forEachIndexed { i, s ->
                    s.soTimeout = timeoutMs
                    s.tcpNoDelay = true
                    s.sendBufferSize = LANE_BUFFER
                    s.setSoLinger(true, 120)
                    s.getOutputStream().write(i)  // lo primero de cada carril es su número
                }
            }.isSuccess
            if (!opened) {
                note("… no se pudieron abrir los $count carriles: va por una sola conexión")
                giveUpLanes()
                command("SITE CARRILES 1 $LANE_BLOCK 0")
                return false
            }
            startTransfer(sockets[0], null, transferCommand, offset)
            note("✓ $count carriles")
            lastLanes = count
            val outs = sockets.map { it.getOutputStream() }
            val buf = ByteArray(LANE_BLOCK)
            var total = 0L
            var turn = 0
            try {
                while (total < length) {
                    val want = minOf(buf.size.toLong(), length - total).toInt()
                    var got = 0
                    while (got < want) {
                        val n = input.read(buf, got, want - got)
                        if (n < 0) throw UserError("El archivo del móvil se acabó antes de tiempo")
                        got += n
                    }
                    outs[turn].write(buf, 0, got)
                    turn = (turn + 1) % count
                    total += got
                    onProgress(total)
                }
            } catch (e: Throwable) {
                val reason = reasonOfCut(sockets)
                if (reason.startsWith("425")) giveUpLanes()
                if (e is IOException && reason.isNotEmpty()) throw UserError("La transferencia no terminó bien:\n$reason")
                throw e
            }
            sockets.forEach { runCatching { it.shutdownOutput() } }
        } finally {
            sockets.forEach { runCatching { it.close() } }
        }
        val ctl = control
        val oldTimeout = ctl?.soTimeout ?: timeoutMs
        try {
            runCatching { ctl?.soTimeout = maxOf(timeoutMs, 300_000) }
            finishTransfer()
        } catch (e: UserError) {
            if (lastReply.startsWith("425")) giveUpLanes()  // si se reintenta, que sea como siempre
            throw e
        } finally {
            runCatching { ctl?.soTimeout = oldTimeout }
        }
        return true
    }

    // ------------------------------------------------------------ solo lo que cambió (FTP 360 V2.0)

    /**
     * Sumas por trozos del archivo del servidor (SITE SUMAS de FTP 360): 8 bytes por trozo, CRC32 y Adler-32.
     * [count] = 0 pide hasta el final. Devuelve null si el servidor no conoce la orden.
     */
    fun pieceSums(path: String, piece: Int, first: Long, count: Long, onBytes: (Long) -> Unit = {}): ByteArray? {
        connect()
        val cmd = "SITE SUMAS $piece $first $count ${normalize(path)}"
        val (socket, server) = try {
            openData(cmd)
        } catch (e: UserError) {
            val code = lastReply.take(3).toIntOrNull() ?: 0
            if (code == 500 || code == 501 || code == 502 || code == 504) {
                note("… este servidor no sabe dar sumas por trozos")
                return null
            }
            throw e
        }
        val out = ByteArrayOutputStream()
        try {
            val input = socket.getInputStream()
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                onBytes(out.size().toLong())
            }
        } catch (e: Throwable) {
            // Si no se oye su respuesta, la orden siguiente la tomaría por suya.
            slam(socket)
            reasonOfCut(emptyList())
            throw e
        } finally {
            runCatching { socket.close() }
            runCatching { server?.close() }
        }
        finishTransfer()
        if (out.size() % 8 != 0) throw UserError("Las sumas de la consola llegaron incompletas")
        return out.toByteArray()
    }

    /** Escribe [length] bytes de [input] en [offset] de un archivo que ya existe, sin recortarlo (SITE ESCRIBIR). */
    fun writeAt(path: String, offset: Long, input: InputStream, length: Long, onProgress: (Long) -> Unit = {}) {
        connect()
        if (length >= LANES_FROM && sendByLanes("SITE ESCRIBIR $offset ${normalize(path)}", 0, input, length, onProgress)) return
        val (socket, server) = openData("SITE ESCRIBIR $offset ${normalize(path)}")
        try {
            runCatching { socket.sendBufferSize = 64 * 1024 }
            runCatching { socket.setSoLinger(true, 120) }
            val out = BufferedOutputStream(socket.getOutputStream(), BUFFER)
            val buf = ByteArray(BUFFER)
            var total = 0L
            while (total < length) {
                val n = input.read(buf, 0, minOf(buf.size.toLong(), length - total).toInt())
                if (n < 0) throw UserError("El archivo del móvil se acabó antes de tiempo")
                out.write(buf, 0, n)
                total += n
                onProgress(total)
            }
            out.flush()
            runCatching { socket.shutdownOutput() }
        } catch (e: Throwable) {
            // Cancelada o cortada: se oye la respuesta que quedó pendiente, o la orden siguiente la tomaría por suya.
            // Sin esperar a que la consola reciba lo que iba en camino: eso podía tardar dos minutos.
            slam(socket)
            reasonOfCut(emptyList())
            throw e
        } finally {
            runCatching { socket.close() }
            runCatching { server?.close() }
        }
        val ctl = control
        val oldTimeout = ctl?.soTimeout ?: timeoutMs
        try {
            runCatching { ctl?.soTimeout = maxOf(timeoutMs, 300_000) }
            finishTransfer()
        } finally {
            runCatching { ctl?.soTimeout = oldTimeout }
        }
    }

    // ------------------------------------------------------------ copiar dentro de la consola (FTP 360 V2.2)

    /** Lo que el servidor dice que sabe hacer (FEAT), o "" si no contesta a eso. */
    fun features(): String = runCatching {
        connect()
        val r = command("FEAT")
        if (r.code in 200..299) r.text else ""
    }.getOrDefault("")

    /**
     * La consola copia o mueve sola de [from] a [to] (SITE DE + SITE COPIA / SITE MUEVE). Mientras tanto llegan
     * avances cada segundo; si [checkCancelled] lanza, se le manda ABOR y se cierra la conexión: la consola borra lo
     * que iba a medias.
     */
    fun copyInside(
        from: String,
        to: String,
        move: Boolean,
        verify: Boolean,
        onProgress: (InsideProgress) -> Unit,
        checkCancelled: () -> Unit,
    ): InsideResult {
        connect()
        requireOk("SITE COMPROBAR ${if (verify) "SI" else "NO"}", 200..299)
        val de = command("SITE DE ${normalize(from)}")
        if (de.code !in 300..399) throw UserError("La consola no encuentra «${from.substringAfterLast('/')}»:\n${de.text}")
        val ctl = control ?: throw UserError("No hay conexión con el servidor FTP")
        val oldTimeout = ctl.soTimeout
        var last = InsideProgress(0, 0, 0, 0, "")
        try {
            // La consola avisa cada segundo: si en 2 minutos no dice nada, algo pasó.
            runCatching { ctl.soTimeout = 120_000 }
            sendLine("SITE ${if (move) "MUEVE" else "COPIA"} ${normalize(to)}")
            var reply = readReply(quietProgress = true)
            while (reply.code in 100..199) {
                if (reply.code == 110) {
                    val parts = reply.text.split(' ', limit = 6)
                    val n = parts.drop(1).take(4).map { it.toLongOrNull() ?: 0L }
                    if (n.size == 4) {
                        last = InsideProgress(n[0], n[1], n[2], n[3], parts.getOrElse(5) { "" })
                        onProgress(last)
                    }
                }
                try {
                    checkCancelled()
                } catch (e: Throwable) {
                    runCatching { sendLine("ABOR") }
                    dropControl()
                    throw e
                }
                reply = readReply(quietProgress = true)
            }
            if (reply.code !in 200..299) throw UserError(reply.text.drop(4).ifBlank { reply.text })
            val files = Regex("(\\d+) archivos?").find(reply.text)?.groupValues?.get(1)?.toLongOrNull() ?: last.totalFiles
            val kept = Regex("(\\d+) originales").find(reply.text)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            return InsideResult(files, maxOf(last.totalBytes, last.doneBytes), kept, "comprobado" in reply.text)
        } catch (e: java.io.IOException) {
            dropControl()
            throw e
        } finally {
            runCatching { control?.soTimeout = oldTimeout }
        }
    }

    /** Fecha de modificación tal como la da el servidor (MDTM), o null. */
    fun mdtm(path: String): String? = runCatching {
        connect()
        val r = command("MDTM ${normalize(path)}")
        if (r.code == 213) r.text.drop(4).trim() else null
    }.getOrNull()

    /** Deja el archivo del servidor con [size] bytes (SITE CORTAR). */
    fun truncate(path: String, size: Long) {
        connect()
        requireOk("SITE CORTAR $size ${normalize(path)}", 200..299)
    }

    /** Tamaño de un archivo según el servidor (orden SIZE), o null si no la entiende. */
    fun sizeOf(path: String): Long? = runCatching {
        val r = if (byName["SIZE"] == false) command("SIZE ${normalize(path)}") else change("SIZE", path, 213..213)
        if (r.code == 213) r.text.trim().substringAfter(' ').trim().toLongOrNull() else null
    }.getOrNull()

    /** Flujo de lectura que mantiene abierta la conexión de datos mientras se lee. */
    fun openReadStream(path: String, offset: Long = 0): InputStream {
        connect()
        val (socket, server) = openFile(path, offset)
        val raw = socket.getInputStream()
        return object : InputStream() {
            private var closed = false
            private var answered = false
            override fun read(): Int = raw.read().also { if (it < 0) confirmEnd() }
            override fun read(b: ByteArray, off: Int, len: Int): Int =
                raw.read(b, off, len).also { if (it < 0) confirmEnd() }

            /**
             * Se acabaron los datos: ¿porque ya está todo, o porque se cortó? Lo dice el servidor (226 o 426). Sin
             * preguntarlo, un archivo cortado pasaba por completo.
             */
            private fun confirmEnd() {
                if (answered) return
                answered = true
                val r = try {
                    readReply()
                } catch (e: java.io.IOException) {
                    dropControl()
                    throw UserError("Se cortó la conexión con el servidor antes de terminar el archivo")
                }
                if (r.code !in 200..299) throw UserError("El servidor cortó el archivo a la mitad:\n${r.text}")
            }

            override fun close() {
                if (closed) return
                closed = true
                if (!answered) slam(socket) else runCatching { socket.close() }
                runCatching { server?.close() }
                // Se dejó a la mitad (se canceló, o solo se quería ver el principio).
                if (!answered) { answered = true; reasonOfCut(emptyList()) }
            }
        }
    }

    fun mkdir(path: String) {
        connect()
        try {
            eitherWay("MKD", path) { target ->
                val r = command("MKD $target")
                if (r.code !in 200..299 && !r.text.contains("exists", true)) throw Refused(r.text, r.code)
            }
        } catch (e: Refused) {
            throw UserError("No se pudo crear la carpeta:\n${e.reply}")
        }
    }

    fun deleteFile(path: String) {
        connect()
        try {
            change("DELE", path)
        } catch (e: Refused) {
            throw UserError("No se pudo borrar el archivo:\n${e.reply}")
        }
    }

    fun deleteDir(path: String) {
        connect()
        try {
            change("RMD", path)
        } catch (e: Refused) {
            throw UserError("No se pudo borrar la carpeta:\n${e.reply}")
        }
    }

    fun rename(from: String, to: String) {
        connect()
        val a = normalize(from)
        val b = normalize(to)
        val sameFolder = a.substringBeforeLast('/') == b.substringBeforeLast('/')
        try {
            eitherWay("RNFR", a) { target ->
                // Por el nombre solo se sabe cambiar dentro de la misma carpeta: a otra, quien llama copia y borra.
                val named = !target.startsWith("/")
                if (named && !sameFolder) throw Refused("este servidor no mueve entre carpetas")
                val r1 = command("RNFR $target")
                if (r1.code !in 300..399) throw Refused(r1.text, r1.code)
                val r2 = command("RNTO ${if (named) b.substringAfterLast('/') else b}")
                if (r2.code !in 200..299) throw Refused(r2.text, r2.code)
            }
        } catch (e: Refused) {
            throw UserError("No se pudo renombrar:\n${e.reply}")
        }
    }

    // ------------------------------------------------------------ utilidades

    private fun normalize(path: String): String {
        var p = path.replace('\\', '/')
        if (!p.startsWith("/")) p = "/$p"
        if (p.length > 1) p = p.trimEnd('/')
        return p.ifEmpty { "/" }
    }

    companion object {
        private const val BUFFER = 64 * 1024

        /** Rechazos que no tienen que ver con cómo se escribió la ruta: servicio cerrado, sin sesión, sin espacio. */
        private val NOT_ABOUT_PATH = setOf(421, 425, 426, 452, 530, 552)

        /** Al cortar algo a la mitad, cuánto se espera a que el aparato conteste; si no, se abre otra conexión. */
        private const val CUT_WAIT = 5_000

        /** Conexiones de datos por archivo con FTP 360 V2.3, lo que va seguido por cada una y su búfer de envío. */
        private const val LANES = 4
        private const val LANE_BLOCK = 32 * 1024
        private const val LANE_BUFFER = 128 * 1024

        /** Por debajo de esto no vale la pena abrir más conexiones. */
        private const val LANES_FROM = 1L shl 20

        private val MONTHS = listOf(
            "jan", "feb", "mar", "apr", "may", "jun",
            "jul", "aug", "sep", "oct", "nov", "dec",
        )

        /** Entiende los dos formatos habituales de LIST: estilo UNIX y estilo MS-DOS. */
        fun parseList(text: String): List<FtpEntry> {
            val out = ArrayList<FtpEntry>()
            for (raw in text.split("\r\n", "\n")) {
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("total ", true)) continue
                val entry = parseUnix(line) ?: parseDos(line) ?: continue
                if (entry.name == "." || entry.name == ".." || entry.name.isEmpty()) continue
                out.add(entry)
            }
            return out
        }

        // drwxr-xr-x   2 user group     4096 Jan  5 10:11 nombre con espacios
        private fun parseUnix(line: String): FtpEntry? {
            if (line.length < 20) return null
            val c = line[0]
            if (c != 'd' && c != '-' && c != 'l') return null
            val parts = line.split(Regex("\\s+"))
            if (parts.size < 8) return null
            val size = parts.getOrNull(4)?.toLongOrNull() ?: 0L
            // La fecha son los campos 5, 6 y 7; el nombre es todo lo que va detrás.
            var idx = 0
            var found = 0
            while (idx < line.length && found < 8) {
                while (idx < line.length && line[idx] == ' ') idx++
                while (idx < line.length && line[idx] != ' ') idx++
                found++
            }
            while (idx < line.length && line[idx] == ' ') idx++
            if (idx >= line.length) return null
            var name = line.substring(idx)
            val isLink = c == 'l'
            if (isLink) name = name.substringBefore(" -> ")
            val time = parseUnixDate(parts.getOrNull(5), parts.getOrNull(6), parts.getOrNull(7))
            // Los enlaces se tratan como carpetas: en consolas casi siempre lo son.
            return FtpEntry(name, c == 'd' || isLink, if (c == 'd') 0 else size, time)
        }

        private fun parseUnixDate(month: String?, day: String?, yearOrTime: String?): Long {
            if (month == null || day == null || yearOrTime == null) return 0
            val m = MONTHS.indexOf(month.lowercase(Locale.US).take(3))
            if (m < 0) return 0
            val d = day.toIntOrNull() ?: return 0
            val cal = Calendar.getInstance()
            val now = cal.get(Calendar.YEAR)
            cal.set(Calendar.MILLISECOND, 0)
            cal.set(Calendar.SECOND, 0)
            if (yearOrTime.contains(':')) {
                val hm = yearOrTime.split(':')
                cal.set(now, m, d, hm[0].toIntOrNull() ?: 0, hm.getOrNull(1)?.toIntOrNull() ?: 0)
                // Si la fecha sale en el futuro, es del año pasado.
                if (cal.timeInMillis > System.currentTimeMillis() + 86_400_000L) {
                    cal.set(Calendar.YEAR, now - 1)
                }
            } else {
                cal.set(yearOrTime.toIntOrNull() ?: now, m, d, 0, 0)
            }
            return cal.timeInMillis
        }

        // 01-05-24  10:11AM       <DIR>          nombre
        private fun parseDos(line: String): FtpEntry? {
            val m = Regex(
                "^(\\d{2}-\\d{2}-\\d{2,4})\\s+(\\d{2}:\\d{2}(?:[AaPp][Mm])?)\\s+(<DIR>|\\d+)\\s+(.+)$",
            ).find(line) ?: return null
            val (date, time, sizeOrDir, name) = m.destructured
            val isDir = sizeOrDir.equals("<DIR>", true)
            val size = if (isDir) 0L else sizeOrDir.toLongOrNull() ?: 0L
            val millis = runCatching {
                val pattern = if (time.length > 5) "MM-dd-yy hh:mma" else "MM-dd-yy HH:mm"
                SimpleDateFormat(pattern, Locale.US).parse("$date $time")?.time ?: 0L
            }.getOrDefault(0L)
            return FtpEntry(name.trim(), isDir, size, millis)
        }
    }
}

/** Error de red con un mensaje claro. */
fun ftpError(e: Throwable): UserError = when (e) {
    is UserError -> e
    is IOException -> UserError("Problema de red: ${e.message ?: "la conexión se cortó"}")
    else -> UserError(e.message ?: e.javaClass.simpleName)
}
