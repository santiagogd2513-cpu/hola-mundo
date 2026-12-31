package com.bdfiles.covers

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import com.bdfiles.media.ImageLoading
import java.io.File

/** Una imagen del celular, con su nombre. */
class PickedPicture(val name: String, val picture: Picture)

object PictureFile {
    /** Lee la imagen que dio el selector de Android. */
    fun read(ctx: Context, uri: Uri): PickedPicture {
        val name = runCatching {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "imagen"
        val ext = name.substringAfterLast('.', "").lowercase().filter { it.isLetterOrDigit() }.take(5)
        val tmp = File.createTempFile("imagen", ".$ext", ctx.cacheDir)
        try {
            (ctx.contentResolver.openInputStream(uri) ?: throw java.io.IOException("Android no la dejó leer")).use { i -> tmp.outputStream().use { i.copyTo(it) } }
            val d = ImageLoading.load(tmp, 2048)
            val w = d.intrinsicWidth.coerceAtLeast(1); val h = d.intrinsicHeight.coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            d.setBounds(0, 0, w, h)
            d.draw(android.graphics.Canvas(bmp))
            val px = IntArray(w * h)
            bmp.getPixels(px, 0, w, 0, 0, w, h)
            bmp.recycle()
            return PickedPicture(name, Picture(w, h, px))
        } finally {
            tmp.delete()
        }
    }

    fun toBitmap(p: Picture): Bitmap = Bitmap.createBitmap(p.argb, p.width, p.height, Bitmap.Config.ARGB_8888)
}
