package com.libertyv.core.model

/**
 * Lector de modelos (.xdr = "drawable") de GTA V para Xbox 360.
 * Los datos son big-endian; los punteros 0x5xxxxxxx apuntan a la página "system" y
 * los 0x6xxxxxxx a la "graphics" (donde están vértices e índices).
 */
class Mesh(
    /** x,y,z por vértice. */
    val positions: FloatArray,
    /** x,y,z por vértice (puede ser de longitud 0 si el modelo no trae normales). */
    val normals: FloatArray,
    /** u,v por vértice (puede ser de longitud 0). */
    val uvs: FloatArray,
    /** Triángulos: 3 índices cada uno. */
    val indices: IntArray,
    /** Número de material (shader) del dibujable al que pertenece esta malla. */
    val shaderIndex: Int,
) {
    val vertexCount: Int get() = positions.size / 3
    val triangleCount: Int get() = indices.size / 3
}

class DrawableModel(
    val meshes: List<Mesh>,
    val boundsMin: FloatArray,
    val boundsMax: FloatArray,
    /** Nombre de la textura difusa de cada material (en minúsculas), o null si no tiene. */
    val shaderTextures: List<String?> = emptyList(),
) {
    val triangleCount: Int get() = meshes.sumOf { it.triangleCount }
    val vertexCount: Int get() = meshes.sumOf { it.vertexCount }
}

object XdrReader {
    /** Junta varios dibujables (por ejemplo, todas las piezas de un diccionario) en uno solo. */
    fun combine(models: List<DrawableModel>): DrawableModel {
        if (models.size == 1) return models[0]
        val meshes = ArrayList<Mesh>()
        val names = ArrayList<String?>()
        for (m in models) {
            val offset = names.size
            for (mesh in m.meshes) meshes.add(Mesh(mesh.positions, mesh.normals, mesh.uvs, mesh.indices, mesh.shaderIndex + offset))
            // Cada modelo aporta tantas entradas como materiales (al menos las que usan sus mallas).
            val n = maxOf(m.shaderTextures.size, (m.meshes.maxOfOrNull { it.shaderIndex } ?: -1) + 1)
            for (i in 0 until n) names.add(m.shaderTextures.getOrNull(i))
        }
        val bmin = FloatArray(3) { a -> models.minOf { it.boundsMin[a] } }
        val bmax = FloatArray(3) { a -> models.maxOf { it.boundsMax[a] } }
        return DrawableModel(meshes, bmin, bmax, names)
    }

    private class Mem(val sys: ByteArray, val gfx: ByteArray) {
        fun u32(o: Int): Int = ((sys[o].toInt() and 0xFF) shl 24) or ((sys[o + 1].toInt() and 0xFF) shl 16) or
            ((sys[o + 2].toInt() and 0xFF) shl 8) or (sys[o + 3].toInt() and 0xFF)
        fun u16(o: Int): Int = ((sys[o].toInt() and 0xFF) shl 8) or (sys[o + 1].toInt() and 0xFF)
        fun f32(o: Int): Float = Float.fromBits(u32(o))
        /** Puntero a la página system, o -1 si no lo es / está vacío. */
        fun sysPtr(o: Int): Int {
            val v = u32(o)
            return if ((v ushr 28) == 5 && (v and 0x0FFFFFFF) < sys.size) v and 0x0FFFFFFF else -1
        }
        fun gfxPtr(o: Int): Int {
            val v = u32(o)
            return if ((v ushr 28) == 6) v and 0x0FFFFFFF else -1
        }
        fun g16(o: Int): Int = ((gfx[o].toInt() and 0xFF) shl 8) or (gfx[o + 1].toInt() and 0xFF)
        fun g32(o: Int): Int = ((gfx[o].toInt() and 0xFF) shl 24) or ((gfx[o + 1].toInt() and 0xFF) shl 16) or
            ((gfx[o + 2].toInt() and 0xFF) shl 8) or (gfx[o + 3].toInt() and 0xFF)
    }

    /** Recurso completo con cabecera RSC7. */
    fun parseRsc7(data: ByteArray): DrawableModel = parse(data, 16, be(data, 8), be(data, 12))

    /** Páginas system + graphics seguidas a partir de [start], con los flags del recurso. */
    fun parse(data: ByteArray, start: Int, sysFlag: Int, gfxFlag: Int): DrawableModel {
        val (sys, gfx) = split(data, start, sysFlag, gfxFlag)
        return parse(sys, gfx)
    }

    private fun be(b: ByteArray, o: Int) = ((b[o].toInt() and 0xFF) shl 24) or ((b[o + 1].toInt() and 0xFF) shl 16) or
        ((b[o + 2].toInt() and 0xFF) shl 8) or (b[o + 3].toInt() and 0xFF)

    /** Lee un dibujable que empieza en el desplazamiento 0 (archivo .xdr). */
    fun parse(sys: ByteArray, gfx: ByteArray): DrawableModel = readDrawable(Mem(sys, gfx), 0)

    /** Diccionario de dibujables (.xdd): pares (hash del nombre, modelo). */
    fun parseDictionary(data: ByteArray, start: Int, sysFlag: Int, gfxFlag: Int): List<Pair<Int, DrawableModel>> {
        val (sys, gfx) = split(data, start, sysFlag, gfxFlag)
        val m = Mem(sys, gfx)
        val hashes = m.sysPtr(0x10)
        val hashCount = m.u16(0x14)
        val arr = m.sysPtr(0x18)
        val count = m.u16(0x1C)
        require(arr >= 0 && count in 1..512) { "Diccionario no válido" }
        val list = ArrayList<Pair<Int, DrawableModel>>()
        for (i in 0 until count) {
            val d = m.sysPtr(arr + 4 * i)
            if (d < 0) continue
            val h = if (hashes >= 0 && i < hashCount) m.u32(hashes + 4 * i) else i
            runCatching { readDrawable(m, d) }.getOrNull()?.let { list.add(h to it) }
        }
        require(list.isNotEmpty()) { "No se pudo leer ningún modelo del diccionario" }
        return list
    }

    /** Fragmento (.xft): vehículos, peds y objetos con piezas. Se lee su dibujable principal. */
    fun parseFragment(data: ByteArray, start: Int, sysFlag: Int, gfxFlag: Int): DrawableModel {
        val (sys, gfx) = split(data, start, sysFlag, gfxFlag)
        val m = Mem(sys, gfx)
        var d = m.sysPtr(0x20)
        if (d < 0 || !looksLikeDrawable(m, d)) {
            d = -1
            var o = 0x08
            while (o < minOf(sys.size - 4, 0x200)) {
                val p = m.sysPtr(o)
                if (p >= 0 && p + 0x50 < sys.size && looksLikeDrawable(m, p)) { d = p; break }
                o += 4
            }
        }
        require(d >= 0) { "No se encontró el modelo dentro del fragmento" }
        return readDrawable(m, d)
    }

    private fun looksLikeDrawable(m: Mem, d: Int): Boolean {
        if (d + 0x50 > m.sys.size) return false
        for (off in intArrayOf(0x40, 0x44, 0x48, 0x4C)) {
            val list = m.sysPtr(d + off)
            if (list < 0 || list + 8 > m.sys.size) continue
            val arr = m.sysPtr(list)
            val count = m.u16(list + 4)
            if (arr >= 0 && count in 1..64) return true
        }
        return false
    }

    private fun split(data: ByteArray, start: Int, sysFlag: Int, gfxFlag: Int): Pair<ByteArray, ByteArray> {
        val sysSize = com.libertyv.core.texture.XtdReader.segmentSize(sysFlag, 8192)
        val gfxSize = com.libertyv.core.texture.XtdReader.segmentSize(gfxFlag, 8192)
        require(start + sysSize <= data.size) { "Segmento de sistema fuera del archivo" }
        return data.copyOfRange(start, start + sysSize) to data.copyOfRange(start + sysSize, minOf(data.size, start + sysSize + gfxSize))
    }

    private fun readDrawable(m: Mem, d: Int): DrawableModel {
        val sys = m.sys
        // Modelos por nivel de detalle: alto, medio, bajo, muy bajo.
        var list = -1
        for (off in intArrayOf(0x40, 0x44, 0x48, 0x4C)) {
            val l = m.sysPtr(d + off)
            if (l >= 0 && m.sysPtr(l) >= 0) { list = l; break }
        }
        require(list >= 0) { "El dibujable no tiene modelos" }
        val arr = m.sysPtr(list)
        val count = m.u16(list + 4)
        require(arr >= 0 && count in 1..64) { "Lista de modelos no válida" }
        val meshes = ArrayList<Mesh>()
        for (i in 0 until count) {
            val model = m.sysPtr(arr + 4 * i)
            if (model < 0) continue
            val geoArr = m.sysPtr(model + 4)
            val geoCount = m.u16(model + 8)
            if (geoArr < 0) continue
            // Tabla que asigna cada geometría a un material: u16 por geometría.
            val mapPtr = m.sysPtr(model + 0x10)
            for (j in 0 until geoCount) {
                val g = m.sysPtr(geoArr + 4 * j)
                if (g < 0) continue
                val shader = if (mapPtr >= 0 && mapPtr + 2 * j + 2 <= sys.size) m.u16(mapPtr + 2 * j) else j
                readGeometry(m, g, shader)?.let { meshes.add(it) }
            }
        }
        require(meshes.isNotEmpty()) { "No se pudo leer ninguna geometría" }
        val bmin = floatArrayOf(Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE)
        val bmax = floatArrayOf(-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE)
        for (mesh in meshes) for (k in mesh.positions.indices) {
            val a = k % 3
            if (mesh.positions[k] < bmin[a]) bmin[a] = mesh.positions[k]
            if (mesh.positions[k] > bmax[a]) bmax[a] = mesh.positions[k]
        }
        return DrawableModel(meshes, bmin, bmax, readShaderTextures(m, d))
    }

    private const val HASH_DIFFUSE = 0xF1FE2B71.toInt()
    private const val HASH_TEXTURE = 0x2B5170FD

    /** Nombre de la textura difusa de cada material del dibujable. */
    private fun readShaderTextures(m: Mem, d: Int): List<String?> {
        val group = m.sysPtr(d + 0x08)
        if (group < 0) return emptyList()
        val arr = m.sysPtr(group + 0x08)
        val count = m.u16(group + 0x0C)
        if (arr < 0 || count !in 1..64) return emptyList()
        return List(count) { i ->
            runCatching {
                val sh = m.sysPtr(arr + 4 * i)
                if (sh < 0) return@runCatching null
                val params = m.sysPtr(sh)
                val n = m.sys[sh + 8].toInt() and 0xFF
                val total = m.u16(sh + 0x0C)
                if (params < 0 || n == 0 || n > 64) return@runCatching null
                var first: String? = null
                var diffuse: String? = null
                for (k in 0 until n) {
                    val type = m.sys[params + 8 * k].toInt() and 0xFF
                    if (type != 0) continue
                    val ref = m.sysPtr(params + 8 * k + 4)
                    if (ref < 0) continue
                    val namePtr = m.sysPtr(ref + 0x20)
                    if (namePtr < 0) continue
                    var e = namePtr
                    while (e < m.sys.size && m.sys[e].toInt() != 0) e++
                    val name = String(m.sys, namePtr, e - namePtr, Charsets.ISO_8859_1).lowercase()
                    if (first == null) first = name
                    val hashAt = params + total + 4 * k
                    if (total > 0 && hashAt + 4 <= m.sys.size) {
                        val hsh = m.u32(hashAt)
                        if (hsh == HASH_DIFFUSE || hsh == HASH_TEXTURE) diffuse = diffuse ?: name
                    }
                }
                diffuse ?: first
            }.getOrNull()
        }
    }

    private fun readGeometry(m: Mem, g: Int, shader: Int): Mesh? {
        val vb = m.sysPtr(g + 0x0C)
        val ib = m.sysPtr(g + 0x1C)
        if (vb < 0 || ib < 0) return null
        val stride = m.u16(vb + 4)
        val data = m.gfxPtr(vb + 8)
        val vcount = m.u32(vb + 0x0C)
        val decl = m.sysPtr(vb + 0x18)
        val icount = m.u32(ib + 4)
        val idata = m.gfxPtr(ib + 8)
        if (stride <= 0 || data < 0 || decl < 0 || idata < 0 || vcount <= 0 || icount < 3) return null
        if (data.toLong() + vcount.toLong() * stride > m.gfx.size || idata.toLong() + icount.toLong() * 2 > m.gfx.size) return null

        val flags = m.u32(decl)
        val typesHi = m.u32(decl + 8).toLong() and 0xFFFFFFFFL
        val typesLo = m.u32(decl + 12).toLong() and 0xFFFFFFFFL
        val types = (typesHi shl 32) or typesLo
        // Posición de cada componente dentro del vértice.
        val offsets = IntArray(16) { -1 }
        val kinds = IntArray(16)
        var off = 0
        for (c in 0 until 16) {
            if ((flags ushr c) and 1 == 0) continue
            val t = ((types ushr (4 * c)) and 0xF).toInt()
            offsets[c] = off
            kinds[c] = t
            off += typeSize(t)
        }
        if (offsets[0] < 0 || off > stride) return null

        val pos = FloatArray(vcount * 3)
        val nrm = if (offsets[3] >= 0) FloatArray(vcount * 3) else FloatArray(0)
        val uv = if (offsets[6] >= 0) FloatArray(vcount * 2) else FloatArray(0)
        for (v in 0 until vcount) {
            val base = data + v * stride
            readVec(m, base + offsets[0], kinds[0], pos, v * 3, 3)
            if (nrm.isNotEmpty()) readVec(m, base + offsets[3], kinds[3], nrm, v * 3, 3)
            if (uv.isNotEmpty()) readVec(m, base + offsets[6], kinds[6], uv, v * 2, 2)
        }
        val idx = IntArray(icount - icount % 3)
        for (i in idx.indices) {
            idx[i] = m.g16(idata + 2 * i)
        }
        // Índices fuera de rango o degenerados: se descartan los triángulos que no valgan.
        val ok = ArrayList<Int>(idx.size)
        var t = 0
        while (t < idx.size) {
            val a = idx[t]; val b = idx[t + 1]; val c = idx[t + 2]
            if (a < vcount && b < vcount && c < vcount && a != b && b != c && a != c) { ok.add(a); ok.add(b); ok.add(c) }
            t += 3
        }
        if (ok.isEmpty()) return null
        return Mesh(pos, nrm, uv, ok.toIntArray(), shader)
    }

    private fun typeSize(t: Int): Int = when (t) {
        1, 2, 4, 8, 9, 10 -> 4
        3, 5 -> 8
        6 -> 12
        7 -> 16
        else -> 4
    }

    /** Lee un componente de [n] valores (2 o 3) y lo guarda en [out]. */
    private fun readVec(m: Mem, o: Int, type: Int, out: FloatArray, at: Int, n: Int) {
        when (type) {
            6, 5, 7 -> for (k in 0 until n) out[at + k] = Float.fromBits(m.g32(o + 4 * k))
            2 -> out[at] = Float.fromBits(m.g32(o))
            1, 3 -> for (k in 0 until n) out[at + k] = half(m.g16(o + 2 * k))
            10 -> {
                val v = m.g32(o)
                out[at] = snorm10(v)
                out[at + 1] = snorm10(v ushr 10)
                if (n > 2) out[at + 2] = snorm10(v ushr 20)
            }
            9, 8 -> for (k in 0 until n) out[at + k] = (m.gfx[o + k].toInt() and 0xFF) / 255f
        }
    }

    private fun snorm10(v: Int): Float {
        val x = (v and 0x3FF).let { if (it >= 512) it - 1024 else it }
        return maxOf(-1f, x / 511f)
    }

    internal fun half(h: Int): Float {
        val s = (h ushr 15) and 1
        val e = (h ushr 10) and 0x1F
        val f = h and 0x3FF
        val v = when (e) {
            0 -> f * (1f / 1024f) * (1f / 16384f)
            31 -> if (f == 0) Float.POSITIVE_INFINITY else Float.NaN
            else -> (1f + f / 1024f) * Math.pow(2.0, (e - 15).toDouble()).toFloat()
        }
        return if (s == 1) -v else v
    }
}
