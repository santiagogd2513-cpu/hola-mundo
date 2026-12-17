package com.bdfiles.core

/** Qué se escribe en la notificación de una operación en segundo plano. */
class NotificationText(val title: String, val text: String, val fraction: Float?)

object BackgroundText {
    fun duration(seconds: Long): String = when {
        seconds < 0 -> ""
        seconds < 60 -> "$seconds s"
        seconds < 3600 -> "${seconds / 60} min"
        else -> "${seconds / 3600} h ${(seconds % 3600) / 60} min"
    }

    fun describe(p: OpProgress): NotificationText {
        val title = if (p.currentName.isBlank()) p.action else "${p.action} · ${p.currentName}"
        val parts = ArrayList<String>()
        val f = p.fraction ?: if (p.totalBytes > 0) (p.doneBytes.toFloat() / p.totalBytes).coerceIn(0f, 1f) else null
        if (f != null && !p.indeterminate) parts.add("${(f * 100).toInt()} %")
        if (p.totalFiles > 1) parts.add("${p.doneFiles} de ${p.totalFiles} archivos")
        if (p.bytesPerSecond > 0) parts.add("${formatSize(p.bytesPerSecond.toLong())}/s")
        if (p.remainingSeconds >= 0 && !p.indeterminate) parts.add("faltan ${duration(p.remainingSeconds)}")
        return NotificationText(title, parts.joinToString(" · ").ifEmpty { "En marcha…" }, if (p.indeterminate) null else f)
    }
}
