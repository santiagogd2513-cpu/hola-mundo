package com.iso2god.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import com.iso2god.core.God
import java.io.ByteArrayOutputStream
import java.io.IOException

/** El icono de 64×64 que va dentro de la cabecera del GOD. */
object Icono {
    private const val SIDE = 64

    /** De una imagen cualquiera: el cuadrado del centro, reducido. */
    fun fromUri(ctx: Context, uri: Uri): ByteArray {
        val raw = (ctx.contentResolver.openInputStream(uri) ?: throw IOException("No pude abrir esa imagen")).use { it.readBytes() }
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, o)
        val small = minOf(o.outWidth, o.outHeight)
        if (small <= 0) throw IOException("Eso no es una imagen que Android pueda leer")
        var sample = 1
        while (small / (sample * 2) >= SIDE * 4) sample *= 2
        val b = BitmapFactory.decodeByteArray(raw, 0, raw.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: throw IOException("Eso no es una imagen que Android pueda leer")
        return fromBitmap(b)
    }

    fun fromBitmap(b: Bitmap): ByteArray {
        var src = b
        // se achica a la mitad las veces que haga falta, para que no quede dentado
        while (minOf(src.width, src.height) >= SIDE * 2) src = Bitmap.createScaledBitmap(src, src.width / 2, src.height / 2, true)
        val s = minOf(src.width, src.height)
        val x = (src.width - s) / 2
        val y = (src.height - s) / 2
        return draw { c -> c.drawBitmap(src, Rect(x, y, x + s, y + s), Rect(0, 0, SIDE, SIDE), Paint(Paint.FILTER_BITMAP_FLAG)) }
    }

    /** Si no se elige imagen: un cuadro verde con las iniciales del juego. */
    fun initials(title: String): String {
        val words = title.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
        return when (words.size) {
            0 -> "360"
            1 -> words[0].take(3)
            else -> words.take(3).joinToString("") { if (it.length <= 3 && it == it.uppercase() && words.size == 2) it else it.take(1) }.take(4)
        }.uppercase()
    }

    fun fromTitle(title: String): ByteArray = draw { c ->
        c.drawColor(Color.rgb(0x10, 0x7C, 0x10))
        val text = initials(title)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER; textSize = 34f
        }
        val w = p.measureText(text)
        if (w > SIDE - 10) p.textSize = 34f * (SIDE - 10) / w
        c.drawText(text, SIDE / 2f, SIDE / 2f - (p.ascent() + p.descent()) / 2, p)
    }

    private fun draw(paint: (Canvas) -> Unit): ByteArray {
        val out = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
        Canvas(out).apply { drawColor(Color.BLACK); paint(this) }
        out.setHasAlpha(false) // sin transparencia cabe siempre en el hueco
        val png = png(out)
        return if (png.size <= God.MAX_ICON) png else png(out.copy(Bitmap.Config.RGB_565, false))
    }

    private fun png(b: Bitmap): ByteArray = ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
}
