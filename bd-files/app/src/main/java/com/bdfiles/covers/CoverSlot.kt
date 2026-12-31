package com.bdfiles.covers

/** Las imágenes que Freestyle enseña de cada juego, con su clase dentro del «.assets» y su tamaño. */
enum class CoverSlot(val type: Int, val width: Int, val height: Int, val label: String, val hint: String) {
    FULL(128, 900, 600, "Carátula completa", "Acostada: la parte de atrás, el lomo y el frente"),
    FRONT(8, 220, 300, "Frente", "Parada: solo la cara de adelante"),
    BANNER(4, 420, 96, "Banner", "Una tira larga y bajita"),
    ICON(1, 64, 64, "Icono", "Un cuadrito"),
    BACKGROUND(2, 1280, 720, "Fondo", "Lo que se ve detrás, como la pantalla del televisor");

    companion object {
        /** Lo que ocupa el frente en la carátula completa, contando desde la derecha. */
        const val FRONT_PART = 0.468

        /** Adivina para qué es una imagen por su nombre y su forma. */
        fun guess(name: String, w: Int, h: Int): CoverSlot {
            val n = name.lowercase()
            val r = w.toDouble() / h
            return when {
                r >= 2.5 -> BANNER
                ("background" in n || "fondo" in n) && r > 1.2 -> BACKGROUND
                ("icon" in n) && r in 0.8..1.25 -> ICON
                r >= 1.64 -> BACKGROUND
                r >= 1.18 -> FULL
                r > 0.85 -> ICON
                else -> FRONT
            }
        }

        /**
         * Lo que se va a guardar: cada imagen a su tamaño y, si falta, el frente sacado de la carátula completa, o la
         * completa armada alrededor del frente (Freestyle enseña una u otra según la vista).
         */
        fun complete(chosen: Map<CoverSlot, Picture>): Map<CoverSlot, Picture> {
            val out = chosen.mapValues { (s, p) -> p.fit(s.width, s.height) }.toMutableMap()
            val full = chosen[FULL]?.fit(FULL.width, FULL.height)
            val front = chosen[FRONT]
            val fw = Math.round(FULL.width * FRONT_PART).toInt()
            if (full != null && front == null) {
                out[FRONT] = full.crop(FULL.width - fw, 0, fw, FULL.height).resize(FRONT.width, FRONT.height)
            } else if (full == null && front != null) {
                out[FULL] = Picture.solid(FULL.width, FULL.height, front.average(0.45)).paste(front.fit(fw, FULL.height), FULL.width - fw, 0)
            }
            return out
        }
    }
}
