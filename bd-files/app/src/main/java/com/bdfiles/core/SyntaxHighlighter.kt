package com.bdfiles.core

/** Qué es cada trozo del código, para pintarlo de un color. */
enum class Tok { KEYWORD, TYPE, STRING, COMMENT, NUMBER, ANNOTATION, TAG, ATTR }

class Span(val start: Int, val end: Int, val tok: Tok)

/** Cómo es un lenguaje, lo justo para colorearlo (no es un analizador completo). */
class LangDef(
    val name: String,
    val keywords: Set<String> = emptySet(),
    val lineComments: List<String> = emptyList(),
    val blockComment: Pair<String, String>? = null,
    val quotes: String = "\"'",
    val tripleQuotes: Boolean = false,
    val annotations: Boolean = false,
    val capitalizedTypes: Boolean = false,
    val ignoreCase: Boolean = false,
    val markup: Boolean = false,
    val jsonKeys: Boolean = false,
)

object Languages {
    private val JAVA = setOf(
        "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class", "const", "continue", "default", "do",
        "double", "else", "enum", "extends", "final", "finally", "float", "for", "goto", "if", "implements", "import", "instanceof",
        "int", "interface", "long", "native", "new", "package", "private", "protected", "public", "return", "short", "static",
        "strictfp", "super", "switch", "synchronized", "this", "throw", "throws", "transient", "try", "void", "volatile", "while",
        "true", "false", "null", "var", "record", "sealed", "permits", "yield",
    )
    private val KOTLIN = setOf(
        "as", "break", "class", "continue", "do", "else", "false", "for", "fun", "if", "in", "interface", "is", "null", "object",
        "package", "return", "super", "this", "throw", "true", "try", "typealias", "val", "var", "when", "while", "by", "catch",
        "constructor", "delegate", "dynamic", "field", "file", "finally", "get", "import", "init", "param", "property", "receiver",
        "set", "setparam", "value", "where", "abstract", "actual", "annotation", "companion", "const", "crossinline", "data",
        "enum", "expect", "external", "final", "infix", "inline", "inner", "internal", "lateinit", "noinline", "open", "operator",
        "out", "override", "private", "protected", "public", "reified", "sealed", "suspend", "tailrec", "vararg",
    )
    private val JS = setOf(
        "async", "await", "break", "case", "catch", "class", "const", "continue", "debugger", "default", "delete", "do", "else",
        "export", "extends", "false", "finally", "for", "from", "function", "if", "import", "in", "instanceof", "let", "new", "null",
        "of", "return", "super", "switch", "this", "throw", "true", "try", "typeof", "undefined", "var", "void", "while", "with",
        "yield", "interface", "type", "enum", "implements", "private", "protected", "public", "readonly", "as", "static", "get", "set",
    )
    private val PY = setOf(
        "and", "as", "assert", "async", "await", "break", "class", "continue", "def", "del", "elif", "else", "except", "False",
        "finally", "for", "from", "global", "if", "import", "in", "is", "lambda", "None", "nonlocal", "not", "or", "pass", "raise",
        "return", "True", "try", "while", "with", "yield", "self", "match", "case",
    )
    private val C = setOf(
        "auto", "break", "case", "char", "const", "continue", "default", "do", "double", "else", "enum", "extern", "float", "for",
        "goto", "if", "inline", "int", "long", "register", "restrict", "return", "short", "signed", "sizeof", "static", "struct",
        "switch", "typedef", "union", "unsigned", "void", "volatile", "while", "bool", "true", "false", "NULL", "nullptr",
        "class", "namespace", "template", "typename", "public", "private", "protected", "virtual", "override", "new", "delete",
        "this", "using", "try", "catch", "throw", "constexpr", "explicit", "operator", "final", "noexcept", "include", "define",
        "ifdef", "ifndef", "endif", "pragma",
    )
    private val CS = setOf(
        "abstract", "as", "base", "bool", "break", "byte", "case", "catch", "char", "checked", "class", "const", "continue", "decimal",
        "default", "delegate", "do", "double", "else", "enum", "event", "explicit", "extern", "false", "finally", "fixed", "float",
        "for", "foreach", "goto", "if", "implicit", "in", "int", "interface", "internal", "is", "lock", "long", "namespace", "new",
        "null", "object", "operator", "out", "override", "params", "private", "protected", "public", "readonly", "ref", "return",
        "sbyte", "sealed", "short", "sizeof", "static", "string", "struct", "switch", "this", "throw", "true", "try", "typeof",
        "uint", "ulong", "unchecked", "unsafe", "ushort", "using", "var", "virtual", "void", "volatile", "while", "async", "await",
    )
    private val GO = setOf(
        "break", "case", "chan", "const", "continue", "default", "defer", "else", "fallthrough", "for", "func", "go", "goto", "if",
        "import", "interface", "map", "package", "range", "return", "select", "struct", "switch", "type", "var", "true", "false", "nil",
    )
    private val RUST = setOf(
        "as", "async", "await", "break", "const", "continue", "crate", "dyn", "else", "enum", "extern", "false", "fn", "for", "if",
        "impl", "in", "let", "loop", "match", "mod", "move", "mut", "pub", "ref", "return", "self", "Self", "static", "struct",
        "super", "trait", "true", "type", "unsafe", "use", "where", "while",
    )
    private val SQL = setOf(
        "select", "from", "where", "insert", "into", "values", "update", "set", "delete", "create", "table", "drop", "alter", "add",
        "join", "left", "right", "inner", "outer", "on", "group", "by", "order", "having", "limit", "and", "or", "not", "null",
        "as", "distinct", "union", "all", "index", "primary", "key", "foreign", "references", "default", "is", "in", "like", "between",
    )
    private val SH = setOf(
        "if", "then", "else", "elif", "fi", "for", "while", "do", "done", "case", "esac", "function", "in", "return", "exit", "export",
        "local", "echo", "set", "unset", "source", "alias", "cd", "true", "false",
    )
    private val BAT = setOf("echo", "set", "if", "else", "goto", "call", "exit", "for", "in", "do", "rem", "pause", "copy", "del", "mkdir", "cd", "start", "not", "exist")
    private val LUA = setOf(
        "and", "break", "do", "else", "elseif", "end", "false", "for", "function", "goto", "if", "in", "local", "nil", "not", "or",
        "repeat", "return", "then", "true", "until", "while",
    )
    private val PHP = setOf(
        "abstract", "and", "array", "as", "break", "case", "catch", "class", "const", "continue", "default", "do", "echo", "else",
        "elseif", "extends", "false", "final", "finally", "for", "foreach", "function", "if", "implements", "include", "interface",
        "namespace", "new", "null", "or", "private", "protected", "public", "require", "return", "static", "switch", "this", "throw",
        "true", "try", "use", "var", "while",
    )
    private val JSONK = setOf("true", "false", "null")
    private val YAML = setOf("true", "false", "null", "yes", "no")

    private val java = LangDef("Java", JAVA, listOf("//"), "/*" to "*/", "\"'", annotations = true, capitalizedTypes = true)
    private val kotlin = LangDef("Kotlin", KOTLIN, listOf("//"), "/*" to "*/", "\"'", tripleQuotes = true, annotations = true, capitalizedTypes = true)
    private val js = LangDef("JavaScript", JS, listOf("//"), "/*" to "*/", "\"'`", capitalizedTypes = true)
    private val py = LangDef("Python", PY, listOf("#"), null, "\"'", tripleQuotes = true, annotations = true, capitalizedTypes = true)
    private val c = LangDef("C/C++", C, listOf("//"), "/*" to "*/", "\"'", capitalizedTypes = false)
    private val cs = LangDef("C#", CS, listOf("//"), "/*" to "*/", "\"'", capitalizedTypes = true)
    private val go = LangDef("Go", GO, listOf("//"), "/*" to "*/", "\"'`", capitalizedTypes = true)
    private val rust = LangDef("Rust", RUST, listOf("//"), "/*" to "*/", "\"", capitalizedTypes = true)
    private val sql = LangDef("SQL", SQL, listOf("--"), "/*" to "*/", "\"'", ignoreCase = true)
    private val sh = LangDef("Shell", SH, listOf("#"), null, "\"'")
    private val bat = LangDef("Batch", BAT, listOf("::", "rem "), null, "\"", ignoreCase = true)
    private val lua = LangDef("Lua", LUA, listOf("--"), "--[[" to "]]", "\"'")
    private val php = LangDef("PHP", PHP, listOf("//", "#"), "/*" to "*/", "\"'")
    private val json = LangDef("JSON", JSONK, emptyList(), null, "\"", jsonKeys = true)
    private val xml = LangDef("XML/HTML", markup = true)
    private val css = LangDef("CSS", emptySet(), emptyList(), "/*" to "*/", "\"'")
    private val yaml = LangDef("YAML", YAML, listOf("#"), null, "\"'")
    private val ini = LangDef("Configuración", emptySet(), listOf("#", ";"), null, "\"")
    private val md = LangDef("Texto", emptySet(), emptyList(), null, "")

    private val byExt = HashMap<String, LangDef>().apply {
        for (e in listOf("java", "gradle", "groovy")) put(e, java)
        for (e in listOf("kt", "kts")) put(e, kotlin)
        for (e in listOf("js", "mjs", "ts", "tsx", "jsx", "dart", "swift", "scala")) put(e, js)
        for (e in listOf("py", "pyw")) put(e, py)
        for (e in listOf("c", "h", "cpp", "hpp", "cc", "cxx", "hh", "ino", "glsl", "cl")) put(e, c)
        put("cs", cs); put("go", go); put("rs", rust); put("sql", sql)
        for (e in listOf("sh", "bash", "zsh")) put(e, sh)
        for (e in listOf("bat", "cmd")) put(e, bat)
        put("lua", lua); put("php", php)
        for (e in listOf("json", "geojson", "mcmeta")) put(e, json)
        for (e in listOf("xml", "html", "htm", "svg", "xaml", "meta", "plist", "xhtml", "fxml", "pmeta", "manifest")) put(e, xml)
        put("css", css)
        for (e in listOf("yml", "yaml", "toml")) put(e, yaml)
        for (e in listOf("ini", "cfg", "conf", "properties", "env", "gitignore", "prop")) put(e, ini)
        for (e in listOf("txt", "md", "log", "csv", "tsv", "nfo", "srt", "readme")) put(e, md)
    }

    /** Extensiones que se abren en el editor de texto. */
    val textExtensions: Set<String> get() = byExt.keys

    fun forExtension(ext: String): LangDef? = byExt[ext.lowercase()]
}

object SyntaxHighlighter {
    /** Colorea [text] según [lang]. Una sola pasada: no se cuelga con archivos grandes. */
    fun highlight(text: String, lang: LangDef): List<Span> =
        if (lang.markup) markup(text) else code(text, lang)

    private fun isIdentStart(c: Char) = c.isLetter() || c == '_' || c == '$'
    private fun isIdentPart(c: Char) = c.isLetterOrDigit() || c == '_' || c == '$'

    private fun code(t: String, lang: LangDef): List<Span> {
        val out = ArrayList<Span>()
        var i = 0
        val n = t.length
        val keywords = if (lang.ignoreCase) lang.keywords.map { it.lowercase() }.toSet() else lang.keywords
        while (i < n) {
            val ch = t[i]
            // comentario de bloque
            val bc = lang.blockComment
            if (bc != null && t.startsWith(bc.first, i)) {
                val e = t.indexOf(bc.second, i + bc.first.length)
                val end = if (e < 0) n else e + bc.second.length
                out.add(Span(i, end, Tok.COMMENT)); i = end; continue
            }
            // comentario de línea
            val lc = lang.lineComments.firstOrNull { t.startsWith(it, i, ignoreCase = lang.ignoreCase) }
            if (lc != null) {
                var e = t.indexOf('\n', i)
                if (e < 0) e = n
                out.add(Span(i, e, Tok.COMMENT)); i = e; continue
            }
            // cadenas
            if (ch in lang.quotes) {
                if (lang.tripleQuotes && t.startsWith("$ch$ch$ch", i)) {
                    val e = t.indexOf("$ch$ch$ch", i + 3)
                    val end = if (e < 0) n else e + 3
                    out.add(Span(i, end, Tok.STRING)); i = end; continue
                }
                var j = i + 1
                while (j < n && t[j] != ch && t[j] != '\n') {
                    if (t[j] == '\\' && j + 1 < n) j++
                    j++
                }
                val end = if (j < n && t[j] == ch) j + 1 else j
                val isKey = lang.jsonKeys && run { var k = end; while (k < n && (t[k] == ' ' || t[k] == '\t')) k++; k < n && t[k] == ':' }
                out.add(Span(i, end, if (isKey) Tok.ATTR else Tok.STRING)); i = end; continue
            }
            // números
            if (ch.isDigit() || (ch == '.' && i + 1 < n && t[i + 1].isDigit() && (i == 0 || !isIdentPart(t[i - 1])))) {
                var j = i + 1
                while (j < n && (t[j].isLetterOrDigit() || t[j] == '.' || t[j] == '_')) {
                    if ((t[j] == 'e' || t[j] == 'E') && j + 1 < n && (t[j + 1] == '+' || t[j + 1] == '-')) j++
                    j++
                }
                out.add(Span(i, j, Tok.NUMBER)); i = j; continue
            }
            // anotaciones
            if (lang.annotations && ch == '@' && i + 1 < n && isIdentStart(t[i + 1])) {
                var j = i + 1
                while (j < n && (isIdentPart(t[j]) || t[j] == '.')) j++
                out.add(Span(i, j, Tok.ANNOTATION)); i = j; continue
            }
            // palabras
            if (isIdentStart(ch)) {
                var j = i + 1
                while (j < n && isIdentPart(t[j])) j++
                val w = t.substring(i, j)
                val key = if (lang.ignoreCase) w.lowercase() else w
                when {
                    key in keywords -> out.add(Span(i, j, Tok.KEYWORD))
                    lang.capitalizedTypes && w[0].isUpperCase() && w.any { it.isLowerCase() } -> out.add(Span(i, j, Tok.TYPE))
                }
                i = j; continue
            }
            i++
        }
        return out
    }

    private fun markup(t: String): List<Span> {
        val out = ArrayList<Span>()
        var i = 0
        val n = t.length
        while (i < n) {
            if (t.startsWith("<!--", i)) {
                val e = t.indexOf("-->", i + 4)
                val end = if (e < 0) n else e + 3
                out.add(Span(i, end, Tok.COMMENT)); i = end; continue
            }
            if (t[i] == '<' && i + 1 < n && (t[i + 1].isLetter() || t[i + 1] == '/' || t[i + 1] == '?' || t[i + 1] == '!')) {
                var j = i + 1
                if (t[j] == '/' || t[j] == '?' || t[j] == '!') j++
                while (j < n && (t[j].isLetterOrDigit() || t[j] in "_:-.")) j++
                out.add(Span(i, j, Tok.TAG))
                // atributos hasta el cierre de la etiqueta
                while (j < n && t[j] != '>') {
                    val c = t[j]
                    when {
                        c == '"' || c == '\'' -> {
                            var k = j + 1
                            while (k < n && t[k] != c) k++
                            val end = if (k < n) k + 1 else k
                            out.add(Span(j, end, Tok.STRING)); j = end
                        }
                        c.isLetter() || c == '_' || c == ':' -> {
                            var k = j + 1
                            while (k < n && (t[k].isLetterOrDigit() || t[k] in "_:-.")) k++
                            out.add(Span(j, k, Tok.ATTR)); j = k
                        }
                        else -> j++
                    }
                }
                if (j < n) { out.add(Span(j, j + 1, Tok.TAG)); j++ }
                i = j; continue
            }
            i++
        }
        return out
    }
}
