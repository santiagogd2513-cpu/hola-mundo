package com.libertyv.core

import com.libertyv.core.io.ByteArraySource
import com.libertyv.core.rpf.NestedSearch
import com.libertyv.core.rpf.DeepHit
import com.libertyv.core.rpf.Rpf7Archive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NestedSearchTest {
    private val key = Random(7).nextBytes(32)
    private val p = ConsolePlatform.XBOX360

    private fun rpf(vararg nodes: TestRpfBuilder.Node) = TestRpfBuilder(p, key).build(TestRpfBuilder.Dir("", nodes.toList()))

    @Test
    fun findsFilesInsideNestedRpfs() {
        val deepest = rpf(TestRpfBuilder.Dir("models", listOf(TestRpfBuilder.File("franklin_skel.xft", "x".toByteArray(), false, false))))
        val middle = rpf(TestRpfBuilder.File("deep.rpf", deepest, false, false), TestRpfBuilder.File("otro.txt", "a".toByteArray(), false, false))
        val top = rpf(TestRpfBuilder.Dir("x360", listOf(TestRpfBuilder.File("middle.rpf", middle, false, false))), TestRpfBuilder.File("franklin.txt", "b".toByteArray(), false, false))
        val a = Rpf7Archive.open(ByteArraySource(top), p, key, "top.rpf")
        val hits = ArrayList<DeepHit>()
        val st = NestedSearch.search(a, "FRANKLIN", { src, name -> Rpf7Archive.open(src, p, key, name) }, onHit = { hits.add(it) })
        assertEquals(3, st.archives)
        assertEquals(2, hits.size)
        val deep = hits.first { it.name == "franklin_skel.xft" }
        assertEquals(listOf("x360/middle.rpf", "deep.rpf"), deep.chain)
        assertEquals("models/franklin_skel.xft", deep.entryPath)
        assertTrue(deep.displayPath, deep.displayPath == "middle.rpf › deep.rpf › models/franklin_skel.xft")
    }

    @Test
    fun respectsDepthLimit() {
        val deepest = rpf(TestRpfBuilder.File("hit.bin", "x".toByteArray(), false, false))
        val top = rpf(TestRpfBuilder.File("n.rpf", deepest, false, false))
        val a = Rpf7Archive.open(ByteArraySource(top), p, key, "top.rpf")
        val hits = ArrayList<DeepHit>()
        val st = NestedSearch.search(a, "hit", { src, name -> Rpf7Archive.open(src, p, key, name) }, maxDepth = 0, onHit = { hits.add(it) })
        assertEquals(0, hits.size)
        assertEquals(1, st.skipped)
    }
}
