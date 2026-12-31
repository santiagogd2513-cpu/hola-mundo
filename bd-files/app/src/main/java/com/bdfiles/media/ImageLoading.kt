package com.bdfiles.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import com.caverock.androidsvg.SVG
import java.io.File
import kotlin.math.max

/** Carga una imagen del disco lista para mostrar (fija o animada), reducida si es enorme. */
object ImageLoading {
    class Failed(val reason: String) : Exception(reason)

    fun load(file: File, maxSide: Int): Drawable {
        val ext = file.extension.lowercase()
        try {
            if (ext == "svg") return loadSvg(file, maxSide)
            if (Build.VERSION.SDK_INT >= 28) {
                val source = ImageDecoder.createSource(file)
                return ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                    val big = max(info.size.width, info.size.height)
                    if (big > maxSide) {
                        val f = maxSide.toFloat() / big
                        decoder.setTargetSize((info.size.width * f).toInt().coerceAtLeast(1), (info.size.height * f).toInt().coerceAtLeast(1))
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
            val bmp = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
                ?: throw Failed("Android no sabe leer esta imagen")
            return BitmapDrawable(null as android.content.res.Resources?, bmp)
        } catch (e: Failed) {
            throw e
        } catch (e: OutOfMemoryError) {
            throw Failed("La imagen es demasiado grande para la memoria del móvil")
        } catch (e: Exception) {
            throw Failed(e.message ?: "No se pudo leer la imagen")
        }
    }

    private fun loadSvg(file: File, maxSide: Int): Drawable {
        val svg = file.inputStream().use { SVG.getFromInputStream(it) }
        var w = svg.documentWidth
        var h = svg.documentHeight
        if (w <= 0f || h <= 0f) { w = svg.documentViewBox?.width() ?: 512f; h = svg.documentViewBox?.height() ?: 512f }
        val scale = maxSide.toFloat() / max(w, h)
        val bmp = Bitmap.createBitmap((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        svg.renderToCanvas(Canvas(bmp), android.graphics.RectF(0f, 0f, bmp.width.toFloat(), bmp.height.toFloat()))
        return BitmapDrawable(null as android.content.res.Resources?, bmp)
    }
}
