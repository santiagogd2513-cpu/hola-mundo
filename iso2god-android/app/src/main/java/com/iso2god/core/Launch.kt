package com.iso2god.core

/**
 * Encuentra el ejecutable en la carpeta que se eligió. La consola solo arranca un «default.xex» que esté en la raíz, pero
 * las aplicaciones caseras llegan metidas en otra carpeta o con el ejecutable llamado como la aplicación.
 * En la imagen, la raíz pasa a ser la carpeta del ejecutable y este se llama default.xex; en el celular no se cambia nada.
 */
object Launch {
    private const val DEFAULT = "default.xex"
    private const val NOT_A_PROGRAM = 0x78L // plugin o biblioteca (0x08) y parches (0x10, 0x20 y 0x40)
    private const val MAX_READ = 60

    /** [folder] es la carpeta donde está [file]; [path] va desde la carpeta elegida («Apps/XenonCast.xex»). */
    class Choice(val path: String, val info: Xex.Info, private val folder: XisoWriter.Node, private val file: XisoWriter.Node) {
        /** Solo se cambia el nombre si hace falta. */
        val renamed: Boolean get() = !file.name.equals(DEFAULT, true)
        /** «Apps», o vacío si el ejecutable está en la carpeta elegida. */
        val folderPath: String get() = path.substringBeforeLast('/', "")

        /** La raíz de la imagen. */
        fun root(): XisoWriter.Node =
            if (!renamed) folder
            else XisoWriter.Node(folder.name, true, children = folder.children.map {
                if (it === file) XisoWriter.Node(DEFAULT, false, it.size, open = it.open, openRandom = it.openRandom) else it
            })
    }

    /**
     * [choices]: de la carpeta de más afuera a la de más adentro. [best]: la que se usa sin preguntar; null si hay que
     * preguntar (o si no hay ninguna). [problem]: por qué no sirvió lo que se encontró.
     */
    class Found(val choices: List<Choice>, val best: Choice?, val problem: String?)

    private class Hit(val depth: Int, val path: String, val folder: XisoWriter.Node, val file: XisoWriter.Node)

    fun find(root: XisoWriter.Node): Found {
        fun defaultOf(d: XisoWriter.Node) = d.children.firstOrNull { !it.isDir && it.name.equals(DEFAULT, true) }

        // Un default.xex en la raíz es el del juego y no se busca más.
        defaultOf(root)?.let { f ->
            return try {
                val c = Choice(f.name, read(f, plugins = true), root, f)
                Found(listOf(c), c, null)
            } catch (e: Exception) {
                Found(emptyList(), null, "No pude leer el default.xex: ${e.message}")
            }
        }

        val hits = ArrayList<Hit>()
        fun walk(d: XisoWriter.Node, path: String, depth: Int) {
            val own = defaultOf(d)
            // al lado de un default.xex, los demás son partes del mismo juego
            val files = if (own != null) listOf(own) else d.children.filter { !it.isDir && it.name.endsWith(".xex", true) }
            for (f in files) hits.add(Hit(depth, path + f.name, d, f))
            for (k in d.children) if (k.isDir) walk(k, path + k.name + "/", depth + 1)
        }
        walk(root, "", 0)
        hits.sortWith(compareBy<Hit> { it.depth }.thenBy { it.path.lowercase() })

        var problem: String? = null
        val choices = ArrayList<Choice>()
        for (h in hits.take(MAX_READ)) {
            try {
                choices.add(Choice(h.path, read(h.file), h.folder, h.file))
            } catch (e: Exception) {
                if (problem == null) problem = "No sirve ${h.path}: ${e.message}"
            }
        }
        // sin preguntar: si hay uno solo, o si los demás están dentro de la carpeta del único default.xex
        val best = choices.singleOrNull()
            ?: choices.filter { !it.renamed }.singleOrNull()
                ?.takeIf { d -> choices.all { it.path.startsWith(d.folderPath + "/") } }
        return Found(choices, best, if (choices.isEmpty()) problem else null)
    }

    private fun read(f: XisoWriter.Node, plugins: Boolean = false): Xex.Info {
        val head = f.open!!().use { readHead(it, f.size) }
        if (!plugins && isPlugin(head)) throw Xex.NotXex(PLUGIN)
        return Xex.parse(head)
    }

    const val PLUGIN = "es un plugin o un parche, no un programa"

    fun isPlugin(head: ByteArray) =
        head.size >= 8 && String(head, 0, 4, Charsets.US_ASCII) == "XEX2" && Xex.be32(head, 4) and NOT_A_PROGRAM != 0L

    /** El encabezado del ejecutable, sin leer lo demás: 64 KB y, si no alcanza, hasta 4 MB. */
    fun readHead(inp: java.io.InputStream, size: Long): ByteArray {
        fun fill(b: ByteArray, from: Int): Int {
            var got = from
            while (got < b.size) { val n = inp.read(b, got, b.size - got); if (n < 0) break; got += n }
            return got
        }
        val first = ByteArray(minOf(size, 64 * 1024L).toInt())
        val got = fill(first, 0)
        val need = Xex.headerSize(first)
        return if (got == first.size && need > first.size && need <= minOf(size, 4L * 1024 * 1024))
            first.copyOf(need.toInt()).also { fill(it, got) }
        else first
    }
}
