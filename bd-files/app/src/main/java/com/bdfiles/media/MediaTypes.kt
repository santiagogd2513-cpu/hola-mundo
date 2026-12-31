package com.bdfiles.media

enum class MediaKind { IMAGE, VIDEO, AUDIO }

/** Qué extensiones abre el gestor por dentro (si alguna no se puede reproducir, el reproductor lo dice y ofrece otra app). */
object MediaTypes {
    val IMAGE = setOf("jpg", "jpeg", "jpe", "png", "gif", "webp", "bmp", "ico", "heic", "heif", "avif", "svg", "wbmp", "dng")
    val VIDEO = setOf("mp4", "m4v", "mkv", "webm", "3gp", "3g2", "mov", "ts", "mts", "m2ts", "flv", "avi", "wmv", "mpg", "mpeg", "ogv")
    val AUDIO = setOf(
        "mp3", "aac", "m4a", "m4b", "flac", "ogg", "oga", "opus", "wav", "amr", "awb", "mka", "weba",
        "ac3", "eac3", "mid", "midi", "wma", "ape", "wv",
    )

    fun kindOf(extension: String): MediaKind? {
        val e = extension.lowercase()
        return when (e) {
            in IMAGE -> MediaKind.IMAGE
            in VIDEO -> MediaKind.VIDEO
            in AUDIO -> MediaKind.AUDIO
            else -> null
        }
    }
}
