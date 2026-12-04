package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
class CanalDefaultsTest {
    private fun shape(fdi: Int) =
        CanalDefaults.rootsFor(fdi).map { r -> r.rootName to r.canals.map { it.name } }
    @Test
    fun upperMolarHasThreeRoots() {
        val e = listOf("Mesiobuccal" to listOf("MB"), "Distobuccal" to listOf("DB"), "Palatal" to listOf("P"))
        assertEquals(e, shape(16))
    }
    @Test
    fun lowerMolarHasTwoRoots() {
        val e = listOf("Mesial" to listOf("M-B", "M-L"), "Distal" to listOf("D"))
        assertEquals(e, shape(36))
    }
    @Test
    fun premolarsAndFrontTeeth() {
        assertEquals(listOf("Buccal" to listOf("B"), "Palatal" to listOf("P")), shape(14))
        val one = listOf("Root" to listOf("Main"))
        assertEquals(one, shape(15))
        assertEquals(one, shape(11))
    }
    @Test
    fun babyTeethAndBadNumbersHaveNoRoots() {
        assertEquals(0, shape(55).size)
        assertEquals(0, shape(10).size)
    }
    @Test
    fun everyRootCanTakeAnExtraCanal() {
        val r = CanalDefaults.rootsFor(16)[0].addCanal("MB2")
        assertEquals(listOf("MB", "MB2"), r.canals.map { it.name })
        assertEquals(1, RootCanals("Root").addCanal("Main").canals.size)
    }
}
