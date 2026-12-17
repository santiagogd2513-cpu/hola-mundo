package com.bdfiles.ui

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

/**
 * Icono de «extraer»: una hoja con una flecha hacia arriba que sale de ella.
 * Se dibuja con trazo, así que toma el color que se le ponga al Icon.
 */
val ExtractIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Extraer",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        fun line(d: String) = addPath(
            pathData = PathParser().parsePathString(d).toNodes(),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
        // Hoja con la esquina doblada
        line("M14 3 H7 A2 2 0 0 0 5 5 V19 A2 2 0 0 0 7 21 H17 A2 2 0 0 0 19 19 V8 Z")
        line("M14 3 V8 H19")
        // Flecha hacia arriba saliendo de la hoja
        line("M12 17 V10.5")
        line("M9.2 13 L12 10.2 L14.8 13")
    }.build()
}
