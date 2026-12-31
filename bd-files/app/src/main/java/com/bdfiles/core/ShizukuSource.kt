package com.bdfiles.core

import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Acceso a cualquier ruta del sistema (/data, /system, Android/data...) usando Shizuku.
 *
 * Trabaja con órdenes de shell, así que es más lento que el acceso normal, pero
 * llega donde Android no deja. Para listar prueba tres formas distintas, porque
 * no todos los móviles traen el mismo `ls`.
 */
class ShizukuSource(
    override val id: String = "shizuku",
    override val title: String = "Sistema (Shizuku)",
    override val rootPath: String = "/",
) : FileSource {

    private val q = ShizukuBridge::shellQuote

    /** Qué forma de listar funcionó en este móvil, para no volver a probarlas todas. */
    @Volatile private var listMode = 0

    /** Qué nombre de la carpeta del usuario ve el shell, que no siempre es el mismo. */
    @Volatile private var storageAlias: String? = null

    /**
     * El shell no siempre ve la memoria con el mismo nombre que las apps.
     * Devuelve las rutas equivalentes a probar, de la más probable a la menos.
     */
    private fun pathVariants(path: String): List<String> {
        val emulated = "/storage/emulated/0"
        val relative = when {
            path.startsWith(emulated) -> path.removePrefix(emulated)
            path.startsWith("/sdcard") -> path.removePrefix("/sdcard")
            path.startsWith("/data/media/0") -> path.removePrefix("/data/media/0")
            else -> return listOf(path)
        }
        val bases = listOfNotNull(storageAlias, emulated, "/sdcard", "/data/media/0").distinct()
        return bases.map { base -> if (relative.isEmpty()) base else base + relative }
    }

    override fun list(path: String): List<FileItem> {
        val variants = pathVariants(path)
        if (variants.size > 1) {
            var lastProblem: Exception? = null
            for (variant in variants) {
                val result = runCatching { listDirect(variant) }.getOrElse {
                    lastProblem = it as? Exception
                    null
                }
                if (!result.isNullOrEmpty()) {
                    // Se recuerda qué nombre funcionó para no repetir la prueba.
                    storageAlias = variantBase(variant)
                    return result.map { it.copy(path = path.trimEnd('/') + "/" + it.name) }
                }
            }
            // Ninguna dio contenido: puede ser una carpeta de verdad vacía.
            runCatching { return listDirect(variants.first()) }
            lastProblem?.let { throw it }
        }
        return listDirect(path)
    }

    /** Traduce una ruta al nombre que el shell entiende en este móvil. */
    private fun resolve(path: String): String = pathVariants(path).firstOrNull() ?: path

    private fun variantBase(variant: String): String = when {
        variant.startsWith("/storage/emulated/0") -> "/storage/emulated/0"
        variant.startsWith("/sdcard") -> "/sdcard"
        variant.startsWith("/data/media/0") -> "/data/media/0"
        else -> variant
    }

    private fun listDirect(path: String): List<FileItem> {
        val modes = if (listMode == 0) listOf(1, 2, 3) else listOf(listMode, 1, 2, 3).distinct()
        var lastError = ""
        for (mode in modes) {
            val result = runCatching { listWith(mode, path) }.getOrElse {
                lastError = it.message ?: ""
                null
            }
            if (result != null) {
                listMode = mode
                return result
            }
        }
        throw UserError(
            "No se pudo leer “$path” con Shizuku.\n\n" +
                lastError.ifBlank { "El móvil no respondió como se esperaba." },
        )
    }

    private fun listWith(mode: Int, path: String): List<FileItem> = when (mode) {
        1 -> {
            val r = ShizukuBridge.run("ls -lA --full-time ${q(path)} 2>&1")
            checkShellError(r, path)
            parseLs(r.out, path, fullTime = true)
        }
        2 -> {
            val r = ShizukuBridge.run("ls -lA ${q(path)} 2>&1")
            checkShellError(r, path)
            parseLs(r.out, path, fullTime = false)
        }
        else -> {
            // Última opción: nombres y, de cada uno, tipo, tamaño y fecha.
            val cmd = """
                cd ${q(path)} 2>/dev/null || { echo "__CD_FAIL__"; exit 1; }
                for f in .[!.]* ..?* *; do
                  [ -e "${'$'}f" ] || continue
                  if [ -d "${'$'}f" ]; then t=d; s=0; else t=f; s=${'$'}(stat -c %s "${'$'}f" 2>/dev/null || echo 0); fi
                  m=${'$'}(stat -c %Y "${'$'}f" 2>/dev/null || echo 0)
                  echo "${'$'}t|${'$'}s|${'$'}m|${'$'}f"
                done
            """.trimIndent()
            val r = ShizukuBridge.run(cmd, timeoutMs = 60_000)
            if (r.out.contains("__CD_FAIL__")) throw UserError("No se pudo entrar en “$path”")
            parseSimple(r.out, path)
        }
    }

    private fun checkShellError(r: ShizukuBridge.Result, path: String) {
        val text = r.out.lowercase()
        if (text.contains("permission denied")) {
            throw UserError(
                "Shizuku tampoco tiene permiso para “$path”.\n\n" +
                    "Hay carpetas que solo puede abrir el propio sistema o el usuario root.",
            )
        }
        if (text.contains("no such file")) throw UserError("La carpeta “$path” ya no existe")
        if (text.contains("not a directory")) throw UserError("“$path” no es una carpeta")
        if (!r.ok && r.out.isBlank()) throw UserError(r.err.ifBlank { "La orden no funcionó" })
        if (text.contains("unrecognized option") || text.contains("bad option") ||
            text.contains("illegal option") || text.contains("usage: ls")
        ) {
            throw UserError("Esta forma de listar no sirve en este móvil")
        }
    }

    private val fullTimeFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    private val shortTimeFmt = SimpleDateFormat("MMM d HH:mm", Locale.US)
    private val shortYearFmt = SimpleDateFormat("MMM d yyyy", Locale.US)

    private fun parseSimple(text: String, parent: String): List<FileItem> {
        val out = ArrayList<FileItem>()
        for (line in text.lineSequence()) {
            val parts = line.split('|', limit = 4)
            if (parts.size < 4) continue
            val isDir = parts[0] == "d"
            val name = parts[3]
            if (name.isBlank() || name == "." || name == "..") continue
            out.add(
                FileItem(
                    name = name,
                    path = joinPath(parent, name),
                    isDir = isDir,
                    size = if (isDir) 0 else parts[1].toLongOrNull() ?: 0,
                    lastModified = (parts[2].toLongOrNull() ?: 0) * 1000,
                    sourceId = id,
                ),
            )
        }
        return out
    }

    private fun parseLs(text: String, parent: String, fullTime: Boolean): List<FileItem> {
        val out = ArrayList<FileItem>()
        var sawAnyLine = false
        for (raw in text.lineSequence()) {
            val l = raw.trim()
            if (l.isEmpty() || l.startsWith("total ")) continue
            sawAnyLine = true
            val perms = l.substringBefore(' ')
            if (perms.length < 10) continue
            val kind = perms[0]
            if (kind !in "d-lbcps") continue

            // drwxr-xr-x 4 u0_a1 u0_a1 4096 <fecha> nombre con espacios
            val parts = l.split(Regex("\\s+"))
            val minFields = if (fullTime) 9 else 8
            if (parts.size < minFields) continue
            val size = parts.getOrNull(4)?.toLongOrNull() ?: 0L

            // El nombre empieza tras los campos de la fecha.
            val fieldsBeforeName = if (fullTime) 8 else 8
            var idx = 0
            var seen = 0
            while (idx < l.length && seen < fieldsBeforeName) {
                while (idx < l.length && l[idx] == ' ') idx++
                while (idx < l.length && l[idx] != ' ') idx++
                seen++
            }
            while (idx < l.length && l[idx] == ' ') idx++
            if (idx >= l.length) continue
            var name = l.substring(idx)
            val isLink = kind == 'l'
            if (isLink) name = name.substringBefore(" -> ")
            if (name.isBlank() || name == "." || name == "..") continue

            val date = if (fullTime) {
                runCatching {
                    fullTimeFmt.parse("${parts[5]} ${parts[6].substringBefore('.')}")?.time
                }.getOrNull() ?: 0L
            } else {
                parseShortDate(parts.getOrNull(5), parts.getOrNull(6), parts.getOrNull(7))
            }

            val isDir = kind == 'd' || (isLink && isDirectory(joinPath(parent, name)))
            out.add(
                FileItem(
                    name = name,
                    path = joinPath(parent, name),
                    isDir = isDir,
                    size = if (isDir) 0 else size,
                    lastModified = date,
                    sourceId = id,
                ),
            )
        }
        // Si había texto pero no se entendió nada, esta forma no sirve en este móvil.
        if (out.isEmpty() && sawAnyLine) throw UserError("No se entendió el listado")
        return out
    }

    private fun parseShortDate(month: String?, day: String?, timeOrYear: String?): Long {
        if (month == null || day == null || timeOrYear == null) return 0
        return runCatching {
            if (timeOrYear.contains(':')) {
                val year = Calendar.getInstance().get(Calendar.YEAR)
                val d = shortTimeFmt.parse("$month $day $timeOrYear") ?: return 0
                val cal = Calendar.getInstance().apply {
                    time = d
                    set(Calendar.YEAR, year)
                }
                if (cal.timeInMillis > System.currentTimeMillis() + 86_400_000L) {
                    cal.set(Calendar.YEAR, year - 1)
                }
                cal.timeInMillis
            } else {
                shortYearFmt.parse("$month $day $timeOrYear")?.time ?: 0
            }
        }.getOrDefault(0)
    }

    private fun isDirectory(path: String): Boolean =
        runCatching { ShizukuBridge.run("[ -d ${q(path)} ] && echo d", 8000).out.trim() == "d" }
            .getOrDefault(false)

    override fun stat(path: String): FileItem? {
        val r = runCatching {
            ShizukuBridge.run("stat -c '%F|%s|%Y' ${q(resolve(path))} 2>/dev/null", 8000)
        }.getOrNull() ?: return null
        val parts = r.out.trim().split('|')
        if (parts.size < 3) return null
        val isDir = parts[0].contains("directory", true)
        return FileItem(
            name = nameOf(path),
            path = path,
            isDir = isDir,
            size = if (isDir) 0 else parts[1].toLongOrNull() ?: 0,
            lastModified = (parts[2].toLongOrNull() ?: 0) * 1000,
            sourceId = id,
        )
    }

    override fun openRead(path: String): InputStream = ShizukuBridge.openRead("cat ${q(resolve(path))}")

    override fun openWrite(path: String, size: Long): OutputStream =
        ShizukuBridge.openWrite("cat > ${q(resolve(path))}")

    override fun allowsPartial(dir: String): Boolean = true

    override fun mkdirs(path: String) {
        val r = ShizukuBridge.run("mkdir -p ${q(resolve(path))} 2>&1")
        if (!r.ok) throw UserError("No se pudo crear la carpeta:\n${r.text}")
    }

    override fun createFile(path: String) {
        val r = ShizukuBridge.run("touch ${q(resolve(path))} 2>&1")
        if (!r.ok) throw UserError("No se pudo crear el archivo:\n${r.text}")
    }

    override fun delete(path: String) {
        val r = ShizukuBridge.run("rm -rf ${q(resolve(path))} 2>&1", timeoutMs = 120_000)
        if (!r.ok) throw UserError("No se pudo borrar:\n${r.text}")
    }

    override fun rename(path: String, newName: String) {
        val target = joinPath(parentOf(path) ?: "/", newName)
        val r = ShizukuBridge.run("mv ${q(resolve(path))} ${q(resolve(target))} 2>&1")
        if (!r.ok) throw UserError("No se pudo renombrar:\n${r.text}")
    }

    override fun moveWithin(from: String, to: String): Boolean =
        runCatching { ShizukuBridge.run("mv ${q(resolve(from))} ${q(resolve(to))} 2>&1", 120_000).ok }.getOrDefault(false)

    /** Comprueba que Shizuku funciona de verdad y dice qué pudo hacer. */
    fun selfTest(): String = buildString {
        append("Shizuku en marcha: ").append(if (ShizukuBridge.isRunning()) "sí" else "no").append('\n')
        append("Permiso concedido: ").append(if (ShizukuBridge.hasPermission()) "sí" else "no").append('\n')
        if (!ShizukuBridge.isReady) {
            append("\nActiva Shizuku y dale permiso a BD Files para poder usarlo.")
            return@buildString
        }
        val who = runCatching { ShizukuBridge.run("id -un", 8000).out.trim() }
            .getOrElse { "error (${it.message})" }
        append("Funcionando como: ").append(who.ifBlank { "desconocido" }).append('\n')
        val version = runCatching { ShizukuBridge.serverVersion() }.getOrDefault(-1)
        append("Versión del servidor: ").append(if (version > 0) "$version" else "desconocida").append("\n\n")

        for (probe in listOf(
            "/storage/emulated/0/Android/data",
            "/storage/emulated/0/Android/obb",
            "/data/data",
            "/",
        )) {
            val res = runCatching { list(probe).size }
            val ok = res.getOrNull()
            append(if (ok != null) "✅" else "❌").append(' ')
            append(probe)
            append(if (ok != null) "  ($ok elementos)" else "  (no se pudo leer)")
            append('\n')
            res.exceptionOrNull()?.let { e ->
                append("    → ").append((e.message ?: e.javaClass.simpleName).take(200)).append('\n')
            }
        }
        append("\nForma de listar que funciona en este móvil: ")
        append(
            when (listMode) {
                1 -> "ls con fecha completa"
                2 -> "ls normal"
                3 -> "recorrido con stat"
                else -> "todavía sin probar"
            },
        )
    }
}
