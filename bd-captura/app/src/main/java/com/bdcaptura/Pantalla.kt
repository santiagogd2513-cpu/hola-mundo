package com.bdcaptura

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

/** Los colores de BD Files */
object BD {
    val Rosa = Color(0xFFFF5FC8)
    val Violeta = Color(0xFFB06BFF)
    val Azul = Color(0xFF3D7BFF)
    val Cian = Color(0xFF00EAFF)
    val Noche = Color(0xFF080A16)
    val Tarjeta = Color(0xFF191933)
    val Borde = Color(0xFF34356B)
    val Texto = Color(0xFFF2EAFC)
    val Suave = Color(0xFFA6A6D0)
    val Rojo = Color(0xFFFF3B5C)
    val degradado = Brush.horizontalGradient(listOf(Rosa, Violeta, Azul, Cian))
}

private val colores = darkColorScheme(primary = BD.Violeta, onPrimary = Color(0xFF1A0B2E), secondary = BD.Rosa, background = BD.Noche, surface = BD.Tarjeta, onSurface = BD.Texto, onBackground = BD.Texto)

@Composable
fun Pantalla(m: Motor, permisos: () -> Unit, informe: () -> Unit) = MaterialTheme(colores) {
    var controles by remember { mutableStateOf(true) }
    var ajustes by remember { mutableStateOf(false) }
    var toque by remember { mutableIntStateOf(0) }
    val viendo = m.paso == Paso.VIENDO
    LaunchedEffect(viendo, toque, ajustes, controles) { if (viendo && controles && !ajustes) { delay(4000); controles = false } }
    LaunchedEffect(viendo) { if (!viendo) controles = true }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView({ x ->
            SurfaceView(x).apply {
                holder.addCallback(object : SurfaceHolder.Callback {
                    override fun surfaceCreated(h: SurfaceHolder) = Unit
                    override fun surfaceChanged(h: SurfaceHolder, f: Int, an: Int, al: Int) = m.superficie(h.surface)
                    override fun surfaceDestroyed(h: SurfaceHolder) = m.superficie(null)
                })
            }
        }, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().semantics { contentDescription = "Imagen de la consola" }
            .clickable(remember { MutableInteractionSource() }, null) { if (ajustes) ajustes = false else { controles = !controles; ++toque } })

        if (!viendo) Espera(m, permisos) { ajustes = true }

        // grabando: se ve siempre, chiquito
        if (m.grabando && !controles) Reloj(m.tiempo, Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(12.dp))

        AnimatedVisibility(controles && viendo && !ajustes, Modifier.align(Alignment.BottomCenter), enter = fadeIn(), exit = fadeOut()) { Barra(m, { ++toque }) { ajustes = true } }
        AnimatedVisibility(controles && viendo && !ajustes, Modifier.align(Alignment.TopStart), enter = fadeIn(), exit = fadeOut()) { Ficha(m) }

        m.aviso?.let {
            Text(it, Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(top = 14.dp).widthIn(max = 520.dp).clip(RoundedCornerShape(18.dp)).background(BD.Tarjeta).border(1.dp, BD.Violeta, RoundedCornerShape(18.dp)).padding(18.dp, 10.dp),
                color = BD.Texto, fontSize = 16.sp, textAlign = TextAlign.Center)
        }
        AnimatedVisibility(ajustes, Modifier.align(Alignment.CenterEnd), enter = slideInHorizontally { it }, exit = slideOutHorizontally { it }) { Ajustes(m, informe) { ajustes = false } }
    }
}

private fun reloj(s: Long) = if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)

@Composable
private fun Reloj(s: Long, d: Modifier = Modifier) = Row(d.clip(CircleShape).background(Color(0xB0000000)).padding(12.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(10.dp).background(BD.Rojo, CircleShape))
    Spacer(Modifier.width(8.dp))
    Text(reloj(s), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun Ficha(m: Motor) = Column(Modifier.safeDrawingPadding().padding(14.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xB0080A16)).padding(14.dp, 8.dp)) {
    val q = m.puesto
    if (q != null) Text("${q.ancho} × ${q.alto}  ·  ${m.fps} por segundo", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    if (!m.suena) Text("Sin sonido todavía", color = BD.Suave, fontSize = 13.sp)
    if (m.hayRotos) Text("El cable está perdiendo datos: prueba otro cable u otra calidad", color = Color(0xFFFFC24B), fontSize = 13.sp)
}

@Composable
private fun Barra(m: Motor, toco: () -> Unit, ajustes: () -> Unit) = Box(
    Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD0000000)))).safeDrawingPadding().padding(bottom = 10.dp, top = 30.dp),
    contentAlignment = Alignment.Center,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.Bottom) {
        Boton(if (m.llena) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen, if (m.llena) "Completa" else "Llenar") { toco(); m.ponLlena(!m.llena) }
        Boton(Icons.Rounded.PhotoCamera, "Foto") { toco(); m.foto() }
        Boton(if (m.grabando) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord, if (m.guardando) "Guardando" else if (m.grabando) reloj(m.tiempo) else "Grabar", BD.Rojo, 68) { toco(); m.graba() }
        Boton(if (m.volumen == 0) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp, if (m.volumen == 0) "Callada" else "Sonido") { toco(); m.ponVolumen(if (m.volumen == 0) 100 else 0) }
        Boton(Icons.Rounded.Tune, "Ajustes", accion = ajustes)
    }
}

@Composable
private fun Boton(i: ImageVector, t: String, color: Color = BD.Texto, lado: Int = 56, accion: () -> Unit) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(Modifier.size(lado.dp).clip(CircleShape).background(Color(0xE0191933)).border(2.dp, BD.degradado, CircleShape).clickable(role = Role.Button, onClickLabel = t, onClick = accion), contentAlignment = Alignment.Center) {
        Icon(i, t, tint = color, modifier = Modifier.size((lado * 0.55f).dp))
    }
    Text(t, color = Color.White, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun Espera(m: Motor, permisos: () -> Unit, ajustes: () -> Unit) {
    val (t, s) = when (m.paso) {
        Paso.PERMISOS -> "Falta un permiso" to "Android trata la capturadora como una cámara con micrófono. Sin ese permiso no deja verla ni oírla. La app no tiene internet."
        Paso.CONECTA -> "Conecta la capturadora" to "Enchúfala al celular y se abre sola."
        Paso.PIDE_USB -> "Dale permiso a la capturadora" to "Cuando Android pregunte, toca Aceptar."
        Paso.ABRIENDO -> "Abriendo la capturadora…" to "Dame unos segundos."
        Paso.SIN_IMAGEN -> "No llega imagen" to "Mira que la consola esté prendida y el cable HDMI bien metido. Sigo intentando solo."
        Paso.OTRA_COSA -> "No reconozco este aparato" to "Está conectado, pero no dice que sea de video. Guarda el informe y mándamelo."
        else -> "No se pudo abrir" to "Desconéctala y conéctala otra vez. Si sigue igual, guarda el informe y mándamelo."
    }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF26173F), BD.Noche))).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp, 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(110.dp), tint = Color.Unspecified)
        Text("BD Captura", style = TextStyle(brush = BD.degradado, fontSize = 20.sp, fontWeight = FontWeight.Bold))
        Spacer(Modifier.height(8.dp))
        Text(t, color = BD.Texto, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(s, Modifier.padding(top = 6.dp).widthIn(max = 520.dp), color = BD.Suave, fontSize = 16.sp, textAlign = TextAlign.Center)
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            when (m.paso) {
                Paso.PERMISOS -> Button(permisos) { Text("Dar permiso", fontSize = 17.sp) }
                Paso.PIDE_USB -> Button({ m.pideUsb() }) { Text("Dar permiso", fontSize = 17.sp) }
                Paso.ABRIENDO -> CircularProgressIndicator()
                else -> Unit
            }
            if (m.paso != Paso.ABRIENDO) OutlinedButton(ajustes) { Text("Ajustes e informe", fontSize = 17.sp) }
        }
    }
}

@Composable
private fun Titulo(t: String) = Text(t, Modifier.padding(top = 18.dp, bottom = 6.dp), style = TextStyle(brush = BD.degradado, fontSize = 17.sp, fontWeight = FontWeight.Bold))

@Composable
private fun Opcion(t: String, d: String?, si: Boolean, que: () -> Unit) = Row(
    Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp)).background(if (si) Color(0xFF3A2466) else BD.Tarjeta)
        .border(1.dp, if (si) BD.Violeta else BD.Borde, RoundedCornerShape(14.dp)).selectable(si, role = Role.RadioButton, onClick = que).padding(14.dp, 10.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        Text(t, color = BD.Texto, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        if (d != null) Text(d, color = BD.Suave, fontSize = 13.sp)
    }
    if (si) Icon(Icons.Rounded.Check, null, tint = BD.Cian)
}

@Composable
private fun Interruptor(t: String, d: String, si: Boolean, que: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).toggleable(si, role = Role.Switch, onValueChange = que).padding(4.dp, 8.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f).padding(end = 10.dp)) { Text(t, color = BD.Texto, fontSize = 16.sp); Text(d, color = BD.Suave, fontSize = 13.sp) }
    Switch(si, null)
}

@Composable
private fun Ajustes(m: Motor, informe: () -> Unit, cierra: () -> Unit) = Column(
    Modifier.fillMaxHeight().width(430.dp).background(Color(0xF2101024)).clickable(remember { MutableInteractionSource() }, null) {}
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical)),
) {
    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Ajustes", Modifier.weight(1f), color = BD.Texto, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        IconButton(cierra) { Icon(Icons.Rounded.Close, "Cerrar ajustes", tint = BD.Texto) }
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        if (m.modos.isNotEmpty() && m.paso != Paso.CONECTA) {
            Titulo("Calidad")
            Opcion("Automática", m.puesto?.takeIf { m.automatico }?.let { "Ahora: ${it.nombre()}" } ?: "Escojo la mejor para jugar", m.automatico) { m.escoge(null) }
            m.modos.forEach { q -> Opcion(q.nombre(), q.detalle(), !m.automatico && m.puesto?.indice == q.indice) { m.escoge(q) } }
        }
        Titulo("Volumen: ${m.volumen} %")
        Slider(m.volumen.toFloat(), { m.ponVolumen((it / 5).toInt() * 5) }, valueRange = 0f..200f, modifier = Modifier.semantics { contentDescription = "Volumen" })
        Titulo("Imagen")
        Interruptor("Llenar la pantalla", "Sin franjas a los lados, pero corta un poquito arriba y abajo", m.llena, m::ponLlena)
        Interruptor("Tal como llega", "No la estira a pantalla ancha. Déjalo apagado para la Xbox", m.comoLlega, m::ponComoLlega)
        Interruptor("Negros más oscuros", "Por si los colores se ven lavados", m.negros, m::ponNegros)
        Titulo("Si algo falla")
        Button(informe, Modifier.fillMaxWidth()) { Text("Guardar informe", fontSize = 17.sp) }
        Text("Guarda un archivo de texto en Descargas. No lleva imágenes, ni sonido, ni datos tuyos.", Modifier.padding(top = 6.dp), color = BD.Suave, fontSize = 13.sp)
        Text("BD Captura ${BuildConfig.VERSION_NAME}  ·  Abre las imágenes con libjpeg-turbo", Modifier.padding(vertical = 18.dp), color = BD.Suave, fontSize = 12.sp)
    }
}
