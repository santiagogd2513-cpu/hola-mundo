package com.bdfiles.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bdfiles.core.DecodedText
import com.bdfiles.core.FileItem
import com.bdfiles.core.Languages
import com.bdfiles.core.SyntaxHighlighter
import com.bdfiles.core.TextFiles
import com.bdfiles.core.Tok
import com.bdfiles.core.formatSize
import com.bdfiles.ui.theme.BD
import java.io.File
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val HIGHLIGHT_MAX = 400_000
private const val MAX_MATCHES = 5000

/** Estado de una sesión de edición: el texto, deshacer/rehacer y si hay cambios sin guardar. */
private class EditorSession(val decoded: DecodedText) {
    var value by mutableStateOf(TextFieldValue(decoded.text))
    var saved = decoded.text
    var modified by mutableStateOf(false)
    var undoCount by mutableIntStateOf(0)
    var redoCount by mutableIntStateOf(0)
    private val undo = ArrayDeque<TextFieldValue>()
    private val redo = ArrayDeque<TextFieldValue>()
    private var lastPush = 0L
    private val maxSnapshots get() = if (decoded.text.length > 200_000) 15 else 120

    private fun pushUndo(v: TextFieldValue, force: Boolean) {
        val now = System.currentTimeMillis()
        if (force || undo.isEmpty() || now - lastPush > 700) {
            undo.addLast(v)
            while (undo.size > maxSnapshots) undo.removeFirst()
        }
        lastPush = now
        undoCount = undo.size
    }

    fun onChange(new: TextFieldValue, forceSnapshot: Boolean = false) {
        if (new.text == value.text) { value = new; return }
        val v = autoIndent(value, new)
        pushUndo(value, forceSnapshot)
        redo.clear(); redoCount = 0
        value = v
        modified = v.text != saved
    }

    fun undo() {
        if (undo.isEmpty()) return
        redo.addLast(value); redoCount = redo.size
        value = undo.removeLast(); undoCount = undo.size
        lastPush = 0L
        modified = value.text != saved
    }

    fun redo() {
        if (redo.isEmpty()) return
        undo.addLast(value); undoCount = undo.size
        value = redo.removeLast(); redoCount = redo.size
        lastPush = 0L
        modified = value.text != saved
    }

    fun insert(s: String) {
        val sel = value.selection
        val text = value.text.replaceRange(sel.min, sel.max, s)
        onChange(TextFieldValue(text, TextRange(sel.min + s.length)), forceSnapshot = true)
    }

    fun markSaved() { saved = value.text; modified = false }

    /** Al pulsar Intro, la línea nueva empieza con la misma sangría (y más tras una llave). */
    private fun autoIndent(old: TextFieldValue, new: TextFieldValue): TextFieldValue {
        if (new.text.length != old.text.length + 1 || !new.selection.collapsed) return new
        val p = new.selection.start
        if (p < 1 || new.text[p - 1] != '\n') return new
        val lineStart = new.text.lastIndexOf('\n', p - 2).let { if (it < 0) 0 else it + 1 }
        val prev = new.text.substring(lineStart, p - 1)
        var indent = prev.takeWhile { it == ' ' || it == '\t' }
        val last = prev.trimEnd().lastOrNull()
        if (last == '{' || last == '(' || last == '[' || last == ':') indent += "    "
        if (indent.isEmpty()) return new
        val text = new.text.substring(0, p) + indent + new.text.substring(p)
        return TextFieldValue(text, TextRange(p + indent.length))
    }
}

private fun tokenStyle(t: Tok): SpanStyle = when (t) {
    Tok.KEYWORD -> SpanStyle(color = BD.Pink)
    Tok.TYPE -> SpanStyle(color = BD.CyanSoft)
    Tok.STRING -> SpanStyle(color = BD.Success)
    Tok.COMMENT -> SpanStyle(color = BD.TextLow, fontStyle = FontStyle.Italic)
    Tok.NUMBER -> SpanStyle(color = BD.Warning)
    Tok.ANNOTATION -> SpanStyle(color = BD.Violet)
    Tok.TAG -> SpanStyle(color = BD.Pink)
    Tok.ATTR -> SpanStyle(color = BD.Cyan)
}

private fun findAll(text: String, q: String, matchCase: Boolean): List<Int> {
    if (q.isEmpty()) return emptyList()
    val out = ArrayList<Int>()
    var i = text.indexOf(q, 0, ignoreCase = !matchCase)
    while (i >= 0 && out.size < MAX_MATCHES) {
        out.add(i)
        i = text.indexOf(q, i + q.length.coerceAtLeast(1), ignoreCase = !matchCase)
    }
    return out
}

private class Loaded(val decoded: DecodedText?, val error: String?)

/** Editor de texto y código a pantalla completa. */
@Composable
fun TextEditorDialog(
    item: FileItem,
    onClose: () -> Unit,
    onSaved: () -> Unit,
    onOpenWith: () -> Unit,
    onShare: () -> Unit,
) {
    val loaded by produceState<Loaded?>(null, item.path) {
        value = withContext(Dispatchers.IO) {
            try {
                val f = File(item.path)
                if (f.length() > TextFiles.MAX_EDIT_BYTES) Loaded(null, "El archivo pesa ${formatSize(f.length())}: es demasiado para editarlo aquí.")
                else Loaded(TextFiles.decode(f.readBytes()), null)
            } catch (e: Exception) {
                Loaded(null, e.message ?: "No se pudo leer el archivo")
            }
        }
    }
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false),
    ) {
        Box(Modifier.fillMaxSize().background(BD.Night).statusBarsPadding().navigationBarsPadding().imePadding()) {
            val l = loaded
            when {
                l == null -> CircularProgressIndicator(color = BD.Cyan, modifier = Modifier.align(Alignment.Center))
                l.decoded == null -> Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No se puede abrir en el editor", color = BD.TextHigh, style = MaterialTheme.typography.titleMedium)
                    Text(l.error ?: "", color = BD.TextLow, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = onClose) { Text("Cerrar") }
                }
                else -> EditorBody(item, l.decoded, onClose, onSaved, onOpenWith, onShare)
            }
        }
    }
}

@Composable
private fun EditorBody(
    item: FileItem,
    decoded: DecodedText,
    onClose: () -> Unit,
    onSaved: () -> Unit,
    onOpenWith: () -> Unit,
    onShare: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("editor", 0) }
    val session = remember(item.path) { EditorSession(decoded) }
    val scope = rememberCoroutineScope()
    val lang = remember(item.path) { Languages.forExtension(item.extension) }

    var fontSize by remember { mutableIntStateOf(prefs.getInt("font", 14)) }
    var wrap by remember { mutableStateOf(prefs.getBoolean("wrap", false)) }
    var lineNumbers by remember { mutableStateOf(prefs.getBoolean("lines", true)) }
    var colors by remember { mutableStateOf(prefs.getBoolean("colors", true)) }
    var menuOpen by remember { mutableStateOf(false) }
    var menuPage by remember { mutableStateOf("main") }
    var findOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    var matchCase by remember { mutableStateOf(false) }
    var current by remember { mutableIntStateOf(-1) }
    var gotoOpen by remember { mutableStateOf(false) }
    var confirmClose by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var scrollReq by remember { mutableStateOf(Pair(0, 0)) }
    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()

    fun savePref(k: String, v: Int) = prefs.edit().putInt(k, v).apply()
    fun savePref(k: String, v: Boolean) = prefs.edit().putBoolean(k, v).apply()

    suspend fun save(): Boolean = withContext(Dispatchers.IO) {
        try {
            val bytes = TextFiles.encode(session.value.text, decoded)
            val f = File(item.path)
            val tmp = File(f.parentFile, f.name + ".bdtmp")
            tmp.writeBytes(bytes)
            if (!tmp.renameTo(f)) { f.writeBytes(bytes); tmp.delete() }
            true
        } catch (e: Exception) {
            status = "No se pudo guardar: ${e.message}"
            false
        }
    }

    fun doSave(thenClose: Boolean = false) {
        scope.launch {
            if (save()) {
                session.markSaved()
                status = "Guardado ✓"
                onSaved()
                if (thenClose) onClose()
            }
        }
    }
    fun requestClose() { if (session.modified) confirmClose = true else onClose() }

    LaunchedEffect(status) { if (status != null) { delay(2200); status = null } }
    LaunchedEffect(scrollReq) {
        val l = layout ?: return@LaunchedEffect
        val off = scrollReq.first.coerceIn(0, session.value.text.length)
        val y = l.getLineTop(l.getLineForOffset(off)).toInt()
        vScroll.animateScrollTo(max(0, y - 260))
    }

    val matches = remember(session.value.text, query, matchCase) { findAll(session.value.text, query, matchCase) }
    fun goto(i: Int) {
        if (matches.isEmpty()) return
        val idx = ((i % matches.size) + matches.size) % matches.size
        current = idx
        val s = matches[idx]
        session.value = session.value.copy(selection = TextRange(s, s + query.length))
        scrollReq = Pair(s, scrollReq.second + 1)
    }

    val transformation = remember(lang, colors, query, matchCase, current) {
        VisualTransformation { text ->
            val s = text.text
            val b = AnnotatedString.Builder(s)
            if (colors && lang != null && s.length <= HIGHLIGHT_MAX) {
                for (sp in SyntaxHighlighter.highlight(s, lang)) b.addStyle(tokenStyle(sp.tok), sp.start, sp.end)
            }
            if (query.isNotEmpty()) {
                val all = findAll(s, query, matchCase)
                all.forEachIndexed { k, st ->
                    b.addStyle(
                        SpanStyle(background = if (k == current) BD.Cyan.copy(alpha = 0.55f) else BD.Warning.copy(alpha = 0.30f)),
                        st, st + query.length,
                    )
                }
            }
            TransformedText(b.toAnnotatedString(), OffsetMapping.Identity)
        }
    }

    Column(Modifier.fillMaxSize()) {
        // ------- barra superior
        Row(
            Modifier.fillMaxWidth().background(BD.headerGradient()).padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { requestClose() }) { Icon(Icons.Filled.Close, "Cerrar", tint = BD.LightPurple) }
            Column(Modifier.weight(1f)) {
                Text(
                    (if (session.modified) "● " else "") + item.name,
                    style = MaterialTheme.typography.titleMedium, color = BD.TextHigh, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    status ?: ((lang?.name ?: "Texto") + " · " + formatSize(item.size)),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (status != null) BD.Success else BD.TextLow, maxLines = 1,
                )
            }
            IconButton(onClick = { session.undo() }, enabled = session.undoCount > 0) {
                Icon(Icons.AutoMirrored.Filled.Undo, "Deshacer", tint = if (session.undoCount > 0) BD.Cyan else BD.Outline)
            }
            IconButton(onClick = { session.redo() }, enabled = session.redoCount > 0) {
                Icon(Icons.AutoMirrored.Filled.Redo, "Rehacer", tint = if (session.redoCount > 0) BD.Cyan else BD.Outline)
            }
            IconButton(onClick = { doSave() }, enabled = session.modified) {
                Icon(Icons.Filled.Save, "Guardar", tint = if (session.modified) BD.Success else BD.Outline)
            }
            Box {
                IconButton(onClick = { menuOpen = true; menuPage = "main" }) { Icon(Icons.Filled.MoreVert, "Más", tint = BD.LightPurple) }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, modifier = Modifier.background(BD.SurfaceCard)) {
                    if (menuPage == "font") {
                        DropdownMenuItem(text = { Text("← Tamaño de letra", color = BD.Cyan) }, onClick = { menuPage = "main" })
                        for (sz in listOf(10, 12, 14, 16, 18, 22, 26)) {
                            DropdownMenuItem(
                                text = { Text("$sz") },
                                trailingIcon = { if (fontSize == sz) Icon(Icons.Filled.Check, null, tint = BD.Cyan) },
                                onClick = { fontSize = sz; savePref("font", sz); menuOpen = false },
                            )
                        }
                    } else {
                        DropdownMenuItem(
                            text = { Text(decoded.description, color = BD.TextLow, style = MaterialTheme.typography.bodySmall) },
                            enabled = false, onClick = {},
                        )
                        DropdownMenuItem(text = { Text("Buscar y reemplazar") }, onClick = { menuOpen = false; findOpen = true })
                        DropdownMenuItem(text = { Text("Ir a línea…") }, onClick = { menuOpen = false; gotoOpen = true })
                        DropdownMenuItem(text = { Text("Tamaño de letra  ·  $fontSize") }, onClick = { menuPage = "font" })
                        DropdownMenuItem(
                            text = { Text(if (wrap) "Ajuste de línea: sí" else "Ajuste de línea: no") },
                            onClick = { wrap = !wrap; savePref("wrap", wrap); menuOpen = false },
                        )
                        DropdownMenuItem(
                            text = { Text(if (lineNumbers) "Números de línea: sí" else "Números de línea: no") },
                            onClick = { lineNumbers = !lineNumbers; savePref("lines", lineNumbers); menuOpen = false },
                        )
                        if (lang != null) DropdownMenuItem(
                            text = { Text(if (colors) "Colores del código: sí" else "Colores del código: no") },
                            onClick = { colors = !colors; savePref("colors", colors); menuOpen = false },
                        )
                        DropdownMenuItem(text = { Text("Abrir con otra app") }, onClick = { menuOpen = false; onOpenWith() })
                        DropdownMenuItem(text = { Text("Compartir") }, onClick = { menuOpen = false; onShare() })
                    }
                }
            }
        }

        // ------- buscar y reemplazar
        if (findOpen) {
            Column(Modifier.fillMaxWidth().background(BD.Surface).padding(horizontal = 8.dp, vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it; current = -1 },
                        singleLine = true, label = { Text("Buscar") },
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        if (query.isEmpty()) "" else if (matches.isEmpty()) "0" else "${current + 1}/${matches.size}",
                        color = BD.TextLow, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp),
                    )
                    IconButton(onClick = { goto(if (current < 0) 0 else current - 1) }) { Icon(Icons.Filled.KeyboardArrowUp, "Anterior", tint = BD.Cyan) }
                    IconButton(onClick = { goto(current + 1) }) { Icon(Icons.Filled.KeyboardArrowDown, "Siguiente", tint = BD.Cyan) }
                    IconButton(onClick = { findOpen = false; query = ""; current = -1 }) { Icon(Icons.Filled.Close, "Cerrar búsqueda", tint = BD.LightPurple) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = replacement, onValueChange = { replacement = it },
                        singleLine = true, label = { Text("Reemplazar por") },
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { matchCase = !matchCase }) {
                        Text("Aa", color = if (matchCase) BD.Cyan else BD.TextLow, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    }
                    TextButton(
                        enabled = current in matches.indices,
                        onClick = {
                            val st = matches[current]
                            val t = session.value.text
                            session.onChange(TextFieldValue(t.substring(0, st) + replacement + t.substring(st + query.length), TextRange(st + replacement.length)), forceSnapshot = true)
                        },
                    ) { Text("Reemplazar") }
                    TextButton(
                        enabled = matches.isNotEmpty(),
                        onClick = {
                            val n = matches.size
                            val t = session.value.text.replace(query, replacement, ignoreCase = !matchCase)
                            session.onChange(TextFieldValue(t, TextRange(0)), forceSnapshot = true)
                            current = -1
                            status = "$n reemplazos"
                        },
                    ) { Text("Todo") }
                }
            }
        }

        // ------- el texto
        val style = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 1.5f).sp,
            color = BD.TextHigh,
        )
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val minW = maxWidth
            Row(Modifier.fillMaxSize().verticalScroll(vScroll)) {
                if (lineNumbers) {
                    val text = session.value.text
                    val numbers = remember(layout, text.length, wrap) {
                        val l = layout
                        val sb = StringBuilder()
                        if (l == null) {
                            var n = 1; sb.append(n)
                            for (c in text) if (c == '\n') { n++; sb.append('\n').append(n) }
                        } else {
                            var n = 0
                            for (i in 0 until l.lineCount) {
                                if (i > 0) sb.append('\n')
                                val ls = l.getLineStart(i)
                                if (ls == 0 || text.getOrNull(ls - 1) == '\n') { n++; sb.append(n) }
                            }
                        }
                        sb.toString()
                    }
                    Text(
                        numbers,
                        style = style.copy(color = BD.TextLow, textAlign = TextAlign.End),
                        modifier = Modifier.background(BD.Surface).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                            .widthIn(min = (fontSize * (text.count { it == '\n' }.toString().length + 1) * 0.62f).dp),
                    )
                }
                Box(if (wrap) Modifier.weight(1f) else Modifier.weight(1f).horizontalScroll(hScroll)) {
                    BasicTextField(
                        value = session.value,
                        onValueChange = { session.onChange(it) },
                        textStyle = style,
                        cursorBrush = SolidColor(BD.Cyan),
                        visualTransformation = transformation,
                        softWrap = wrap,
                        onTextLayout = { layout = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                            keyboardType = KeyboardType.Text,
                        ),
                        modifier = (if (wrap) Modifier.fillMaxWidth() else Modifier.widthIn(min = minW))
                            .padding(8.dp),
                    )
                }
            }
        }

        // ------- símbolos útiles al programar
        Row(
            Modifier.fillMaxWidth().background(BD.Surface).horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            for (sym in listOf("Tab", "{", "}", "(", ")", "[", "]", "<", ">", ";", "=", "\"", "'", "/", "\\", "#", "*", "&", "|", "!", "_", ":", ".", ",")) {
                Box(
                    Modifier.clip(RoundedCornerShape(8.dp)).background(BD.SurfaceHigh).clickable { session.insert(if (sym == "Tab") "    " else sym) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) { Text(sym, color = BD.TextHigh, fontFamily = FontFamily.Monospace, fontSize = 15.sp) }
            }
        }
    }

    if (gotoOpen) {
        var n by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { gotoOpen = false },
            containerColor = BD.SurfaceCard,
            title = { Text("Ir a línea") },
            text = {
                OutlinedTextField(
                    value = n, onValueChange = { n = it.filter(Char::isDigit).take(7) }, singleLine = true,
                    label = { Text("Número de línea") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = n.toIntOrNull()
                    gotoOpen = false
                    if (target != null && target >= 1) {
                        val t = session.value.text
                        var off = 0; var line = 1
                        while (line < target) { val nx = t.indexOf('\n', off); if (nx < 0) break; off = nx + 1; line++ }
                        session.value = session.value.copy(selection = TextRange(off))
                        scrollReq = Pair(off, scrollReq.second + 1)
                    }
                }) { Text("Ir") }
            },
            dismissButton = { TextButton(onClick = { gotoOpen = false }) { Text("Cancelar") } },
        )
    }
    if (confirmClose) {
        AlertDialog(
            onDismissRequest = { confirmClose = false },
            containerColor = BD.SurfaceCard,
            title = { Text("Cambios sin guardar") },
            text = { Text("Has cambiado “${item.name}” y todavía no lo has guardado.") },
            confirmButton = { TextButton(onClick = { confirmClose = false; doSave(thenClose = true) }) { Text("Guardar y cerrar") } },
            dismissButton = {
                Row {
                    TextButton(onClick = { confirmClose = false }) { Text("Seguir editando") }
                    TextButton(onClick = { confirmClose = false; onClose() }) { Text("Descartar", color = BD.Danger) }
                }
            },
        )
    }
}

