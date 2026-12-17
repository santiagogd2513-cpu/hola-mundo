package com.bdfiles.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import java.util.concurrent.ConcurrentHashMap

/**
 * Reconoce las carpetas que se llaman como una app (com.mojang.minecraftpe…)
 * y busca su nombre y su icono, para enseñarlos en Android/data, Android/obb y
 * cualquier otra carpeta donde aparezcan.
 */
object AppInfos {
    class Info(val label: String, val icon: Bitmap?)

    private val packageName = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$")
    private val labels = ConcurrentHashMap<String, String>()
    private val icons = ConcurrentHashMap<String, Bitmap>()
    private val missing: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** true si el nombre tiene pinta de paquete de Android. */
    fun looksLikePackage(name: String): Boolean = packageName.matches(name)

    /** Nombre de la app ya conocido, sin consultar nada (para ordenar rápido). */
    fun cachedLabel(pkg: String): String? = labels[pkg]

    fun cachedIcon(pkg: String): Bitmap? = icons[pkg]

    fun isKnownApp(pkg: String): Boolean = labels.containsKey(pkg)

    /** Busca el nombre de la app (lento la primera vez; llamar fuera del hilo principal). */
    fun label(context: Context, pkg: String): String? {
        labels[pkg]?.let { return it }
        if (pkg in missing || !looksLikePackage(pkg)) return null
        return runCatching {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(info).toString().also { labels[pkg] = it }
        }.getOrElse {
            missing.add(pkg)
            null
        }
    }

    /** Icono de la app, ya reducido para listas. */
    fun icon(context: Context, pkg: String): Bitmap? {
        icons[pkg]?.let { return it }
        if (label(context, pkg) == null) return null
        return runCatching {
            val d = context.packageManager.getApplicationIcon(pkg)
            toBitmap(d, 96).also { icons[pkg] = it }
        }.getOrNull()
    }

    /** Pide el nombre de todas las carpetas que parezcan apps. */
    fun preload(context: Context, items: List<FileItem>) {
        for (i in items) if (i.isDir) label(context, i.name)
    }

    private fun toBitmap(d: Drawable, size: Int): Bitmap {
        if (d is BitmapDrawable && d.bitmap != null && d.bitmap.width <= size * 2) return d.bitmap
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        d.setBounds(0, 0, size, size)
        d.draw(c)
        return bmp
    }
}
