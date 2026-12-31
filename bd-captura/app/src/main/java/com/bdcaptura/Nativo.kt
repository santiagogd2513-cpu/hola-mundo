package com.bdcaptura

import android.view.Surface
import java.nio.ByteBuffer

/** Lo que hace la parte en C (carpeta nativo/). Va como interfaz para poder probar la app sin celular. */
interface Puente {
    fun abre(fd: Int, descriptores: ByteArray, modo: Int, sonido: Boolean): Long
    fun cierra(h: Long)
    fun pantalla(h: Long, s: Surface?)
    fun graba(h: Long, s: Surface?): Boolean
    fun modo(h: Long, m: Int)
    fun imagen(h: Long, llena: Boolean, comoLlega: Boolean, negros: Boolean)
    fun volumen(h: Long, v: Int)
    fun tamano(h: Long): Int
    fun foto(h: Long): ByteArray?
    fun oye(h: Long, d: ByteBuffer, n: Int, t: LongArray): Int
    fun revive(h: Long)
    fun android(h: Long, aparato: Int): Boolean
    fun estado(h: Long, d: LongArray)
    fun modos(descriptores: ByteArray): IntArray
}

object Nativo : Puente {
    init { System.loadLibrary("captura") }
    external override fun abre(fd: Int, descriptores: ByteArray, modo: Int, sonido: Boolean): Long
    external override fun cierra(h: Long)
    external override fun pantalla(h: Long, s: Surface?)
    external override fun graba(h: Long, s: Surface?): Boolean
    external override fun modo(h: Long, m: Int)
    external override fun imagen(h: Long, llena: Boolean, comoLlega: Boolean, negros: Boolean)
    external override fun volumen(h: Long, v: Int)
    external override fun tamano(h: Long): Int
    external override fun foto(h: Long): ByteArray?
    external override fun oye(h: Long, d: ByteBuffer, n: Int, t: LongArray): Int
    external override fun revive(h: Long)
    external override fun android(h: Long, aparato: Int): Boolean
    external override fun estado(h: Long, d: LongArray)
    external override fun modos(descriptores: ByteArray): IntArray
}

/** En el mismo orden que el enum D_ de captura.h */
class Estado(val d: LongArray = LongArray(CUANTOS)) {
    val estado get() = d[0].toInt()
    val modo get() = d[1].toInt()
    val pintados get() = d[2]
    val buenos get() = d[3]
    val rotos get() = d[4]
    val saltados get() = d[5]
    val demoraUs get() = d[6]
    val fuente get() = d[7].toInt()
    val hz get() = d[8]
    val colchon get() = d[9]
    val vacios get() = d[10]
    val brincos get() = d[11]
    val sonaron get() = d[12]
    val grabados get() = d[13]
    val error get() = d[14]
    val paquete get() = d[15]
    val cabe get() = d[16]
    val cambios get() = d[17]
    val murio get() = d[18] != 0L
    val malos get() = d[19]
    val ancho get() = d[20]
    val alto get() = d[21]

    companion object {
        const val CUANTOS = 22
        const val ABRIENDO = 0
        const val VIENDO = 1
        const val SIN_IMAGEN = 2
        const val SE_FUE = 3
        const val NO_SIRVE = 4
        const val S_NADA = 0
        const val S_DIRECTO = 1
        const val S_ANDROID = 2
    }
}

/** Una calidad que ofrece la capturadora */
data class Modo(val indice: Int, val ancho: Int, val alto: Int, val fps: Int, val formato: Int) {
    val clave get() = "${ancho}x$alto@$fps/$formato"
    val comprimido get() = formato == 0
    fun nombre() = "$ancho × $alto a $fps"
    fun detalle() = when {
        comprimido && fps >= 50 -> "La más fluida, para jugar"
        comprimido && alto >= 1080 -> "Más detalle, menos fluida"
        comprimido -> "Normal"
        fps < 25 -> "Sin comprimir, pero va a saltos"
        else -> "Sin comprimir"
    }

    companion object {
        fun lista(x: IntArray): List<Modo> = (0 until x.size / 6)
            .map { i -> Modo(x[i * 6 + 5], x[i * 6], x[i * 6 + 1], x[i * 6 + 2], x[i * 6 + 3]) }
            .sortedWith(compareByDescending<Modo> { it.alto }.thenByDescending { it.ancho }.thenByDescending { it.fps }.thenBy { it.formato })
    }
}
