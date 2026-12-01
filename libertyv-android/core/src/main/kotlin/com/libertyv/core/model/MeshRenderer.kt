package com.libertyv.core.model

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Rasterizador por software (con z-buffer) para ver modelos sin depender de OpenGL.
 * Cámara orbital alrededor del centro del modelo; luz fija desde la cámara.
 */
class MeshRenderer(private val model: DrawableModel) {
    private val cx = (model.boundsMin[0] + model.boundsMax[0]) / 2
    private val cy = (model.boundsMin[1] + model.boundsMax[1]) / 2
    private val cz = (model.boundsMin[2] + model.boundsMax[2]) / 2
    private val radius = max(1e-6f, sqrt(
        (model.boundsMax[0] - model.boundsMin[0]).let { it * it } +
            (model.boundsMax[1] - model.boundsMin[1]).let { it * it } +
            (model.boundsMax[2] - model.boundsMin[2]).let { it * it },
    ) / 2)

    /** Textura opcional por número de material (ARGB, ancho, alto). */
    class Tex(val argb: IntArray, val w: Int, val h: Int) {
        /** true si la textura tiene transparencias de verdad (pelo, hojas, calcomanías): se recortan los píxeles casi transparentes. */
        val cutout: Boolean = run {
            var low = 0; var high = 0
            for (p in argb) { val a = p ushr 24; if (a < 128) low++ else high++ }
            low > 0 && high > 0 && low < argb.size * 0.98
        }
    }
    var textures: Map<Int, Tex> = emptyMap()

    /**
     * Dibuja el modelo. [yaw] y [pitch] en radianes, [zoom] 1 = encuadre completo.
     * Devuelve ARGB de [w]×[h].
     */
    fun render(
        w: Int, h: Int, yaw: Float, pitch: Float, zoom: Float, panX: Float = 0f, panY: Float = 0f,
        background: Int = 0xFF202428.toInt(), wireframe: Boolean = false, useTextures: Boolean = true,
    ): IntArray {
        val out = IntArray(w * h) { background }
        val zbuf = FloatArray(w * h) { Float.MAX_VALUE }
        // Rotación: primero alrededor de Z (yaw, "arriba" del juego), luego inclinación sobre X.
        val cyaw = cos(yaw); val syaw = sin(yaw); val cp = cos(pitch); val sp = sin(pitch)
        val scale = min(w, h) / (2.2f * radius) * zoom
        val dist = 4f * radius
        for (mesh in model.meshes) {
            val n = mesh.vertexCount
            val sx = FloatArray(n); val sy = FloatArray(n); val sz = FloatArray(n)
            val nx = FloatArray(n); val ny = FloatArray(n); val nz = FloatArray(n)
            for (i in 0 until n) {
                val x = mesh.positions[3 * i] - cx; val y = mesh.positions[3 * i + 1] - cy; val z = mesh.positions[3 * i + 2] - cz
                // yaw sobre Z
                val x1 = x * cyaw - y * syaw; val y1 = x * syaw + y * cyaw
                // pitch sobre X: y1 es profundidad, z es arriba
                val yd = y1 * cp - z * sp
                val zu = y1 * sp + z * cp
                sx[i] = w / 2f + panX + x1 * scale
                sy[i] = h / 2f + panY - zu * scale
                sz[i] = yd
                if (mesh.normals.isNotEmpty()) {
                    val ax = mesh.normals[3 * i]; val ay = mesh.normals[3 * i + 1]; val az = mesh.normals[3 * i + 2]
                    val bx = ax * cyaw - ay * syaw; val by = ax * syaw + ay * cyaw
                    nx[i] = bx; ny[i] = by * cp - az * sp; nz[i] = by * sp + az * cp
                }
            }
            val tex = if (useTextures) textures[mesh.shaderIndex] else null
            val hasN = mesh.normals.isNotEmpty()
            val hasUv = mesh.uvs.isNotEmpty() && tex != null
            var t = 0
            while (t < mesh.indices.size) {
                val a = mesh.indices[t]; val b = mesh.indices[t + 1]; val c = mesh.indices[t + 2]
                t += 3
                if (wireframe) {
                    line(out, w, h, sx[a], sy[a], sx[b], sy[b])
                    line(out, w, h, sx[b], sy[b], sx[c], sy[c])
                    line(out, w, h, sx[c], sy[c], sx[a], sy[a])
                    continue
                }
                // Normal de la cara en pantalla para sombrear si el modelo no trae normales.
                val ex1 = sx[b] - sx[a]; val ey1 = sy[b] - sy[a]
                val ex2 = sx[c] - sx[a]; val ey2 = sy[c] - sy[a]
                val area = ex1 * ey2 - ex2 * ey1
                if (area == 0f) continue
                val minX = max(0, floorI(min(sx[a], min(sx[b], sx[c]))))
                val maxX = min(w - 1, ceilI(max(sx[a], max(sx[b], sx[c]))))
                val minY = max(0, floorI(min(sy[a], min(sy[b], sy[c]))))
                val maxY = min(h - 1, ceilI(max(sy[a], max(sy[b], sy[c]))))
                if (minX > maxX || minY > maxY) continue
                val inv = 1f / area
                for (py in minY..maxY) for (px in minX..maxX) {
                    val fx = px + 0.5f; val fy = py + 0.5f
                    val w1 = ((fx - sx[a]) * ey2 - (fy - sy[a]) * ex2) * inv
                    val w2 = ((fy - sy[a]) * ex1 - (fx - sx[a]) * ey1) * inv
                    val w0 = 1f - w1 - w2
                    if (w0 < 0f || w1 < 0f || w2 < 0f) continue
                    val z = w0 * sz[a] + w1 * sz[b] + w2 * sz[c]
                    val idx = py * w + px
                    if (z >= zbuf[idx]) continue
                    val prevZ = zbuf[idx]
                    zbuf[idx] = z
                    var shade: Float
                    if (hasN) {
                        val ux = w0 * nx[a] + w1 * nx[b] + w2 * nx[c]
                        val uy = w0 * ny[a] + w1 * ny[b] + w2 * ny[c]
                        val uz = w0 * nz[a] + w1 * nz[b] + w2 * nz[c]
                        val l = sqrt(ux * ux + uy * uy + uz * uz)
                        // La cámara mira hacia +profundidad: la cara visible tiene normal con componente -y.
                        shade = if (l > 1e-6f) abs(uy) / l * 0.75f + 0.25f else 0.6f
                    } else shade = 0.6f
                    var r = 200f; var g = 200f; var bl = 205f
                    if (hasUv) {
                        val u = w0 * mesh.uvs[2 * a] + w1 * mesh.uvs[2 * b] + w2 * mesh.uvs[2 * c]
                        val v = w0 * mesh.uvs[2 * a + 1] + w1 * mesh.uvs[2 * b + 1] + w2 * mesh.uvs[2 * c + 1]
                        val tx = tex!!
                        val fu = (u - Math.floor(u.toDouble()).toFloat()) * tx.w - 0.5f
                        val fv = (v - Math.floor(v.toDouble()).toFloat()) * tx.h - 0.5f
                        val x0 = Math.floor(fu.toDouble()).toInt(); val y0 = Math.floor(fv.toDouble()).toInt()
                        val ax = fu - x0; val ay = fv - y0
                        val p00 = tx.argb[wrap(y0, tx.h) * tx.w + wrap(x0, tx.w)]
                        val p10 = tx.argb[wrap(y0, tx.h) * tx.w + wrap(x0 + 1, tx.w)]
                        val p01 = tx.argb[wrap(y0 + 1, tx.h) * tx.w + wrap(x0, tx.w)]
                        val p11 = tx.argb[wrap(y0 + 1, tx.h) * tx.w + wrap(x0 + 1, tx.w)]
                        fun ch(sh: Int): Float {
                            val a = ((p00 shr sh) and 255) * (1 - ax) + ((p10 shr sh) and 255) * ax
                            val b = ((p01 shr sh) and 255) * (1 - ax) + ((p11 shr sh) and 255) * ax
                            return a * (1 - ay) + b * ay
                        }
                        if (tx.cutout && ch(24) < 128f) { zbuf[idx] = prevZ; continue }
                        r = ch(16); g = ch(8); bl = ch(0)
                    }
                    out[idx] = (0xFF shl 24) or ((r * shade).toInt().coerceIn(0, 255) shl 16) or
                        ((g * shade).toInt().coerceIn(0, 255) shl 8) or (bl * shade).toInt().coerceIn(0, 255)
                }
            }
        }
        return out
    }

    private fun line(out: IntArray, w: Int, h: Int, x0: Float, y0: Float, x1: Float, y1: Float) {
        val dx = x1 - x0; val dy = y1 - y0
        val steps = max(abs(dx), abs(dy)).toInt().coerceAtMost(4000)
        if (steps == 0) return
        for (i in 0..steps) {
            val x = (x0 + dx * i / steps).toInt(); val y = (y0 + dy * i / steps).toInt()
            if (x in 0 until w && y in 0 until h) out[y * w + x] = 0xFF7DF4FF.toInt()
        }
    }

    private fun wrap(i: Int, n: Int): Int = ((i % n) + n) % n

    private fun floorI(f: Float) = Math.floor(f.toDouble()).toInt()
    private fun ceilI(f: Float) = Math.ceil(f.toDouble()).toInt()

    companion object {
        /** Texturas difusas de cada material, buscadas por nombre en un diccionario .xtd. */
        fun texturesFor(model: DrawableModel, xtd: com.libertyv.core.texture.XtdFile?): Map<Int, Tex> {
            if (xtd == null) return emptyMap()
            val byName = xtd.textures.associateBy { it.name.lowercase() }
            val out = HashMap<Int, Tex>()
            for ((i, name) in model.shaderTextures.withIndex()) {
                val t = byName[name ?: continue] ?: continue
                val px = com.libertyv.core.texture.XtdReader.decode(xtd, t) ?: continue
                out[i] = Tex(px, t.width, t.height)
            }
            return out
        }
    }
}
