package com.bdfiles

import com.bdfiles.core.FileItem
import com.bdfiles.core.RangeSelection
import org.junit.Assert.assertEquals
import org.junit.Test

class RangeSelectionTest {
    private val list = (1..8).map { FileItem("f$it.zip", "/d/f$it.zip", isDir = false) }
    private fun names(l: List<FileItem>) = l.map { it.name.removeSuffix(".zip") }

    @Test
    fun haciaArribaMarcaTodoHastaEseArchivo() {
        // seleccionado f6, se sube y se mantiene presionado f2
        val r = RangeSelection.between(list, list[5].key, list[1])
        assertEquals(listOf("f2", "f3", "f4", "f5", "f6"), names(r))
    }

    @Test
    fun haciaAbajoTambien() {
        val r = RangeSelection.between(list, list[2].key, list[6])
        assertEquals(listOf("f3", "f4", "f5", "f6", "f7"), names(r))
    }

    @Test
    fun sinAnclaOAnclaFueraDeLaListaSoloEse() {
        assertEquals(listOf("f4"), names(RangeSelection.between(list, null, list[3])))
        assertEquals(listOf("f4"), names(RangeSelection.between(list, "local|/otra/x.zip", list[3])))
    }

    @Test
    fun unirNoRepiteYConservaElOrden() {
        val cur = listOf(list[0], list[5])
        val add = RangeSelection.between(list, list[5].key, list[3])
        assertEquals(listOf("f1", "f6", "f4", "f5"), names(RangeSelection.merge(cur, add)))
    }
}
