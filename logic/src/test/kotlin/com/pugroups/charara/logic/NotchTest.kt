package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals

class NotchTest {
    @Test fun autoFollowsThePhone() {
        assertEquals(0, Notch.inset(Notch.AUTO, 0, 2400))
        assertEquals(96, Notch.inset(Notch.AUTO, 96, 2400))
        assertEquals(0, Notch.inset(Notch.AUTO, -5, 2400))
        assertEquals(300, Notch.inset(Notch.AUTO, 5000, 2400))
    }

    @Test fun fullLeavesNothingEvenWithACamera() = assertEquals(0, Notch.inset(Notch.FULL, 96, 2400))

    @Test fun byHandGrowsStepByStep() {
        var last = 0
        for (m in 1..Notch.MAX) { val px = Notch.inset(m, 96, 2400); assertEquals(true, px > last); last = px }
        assertEquals(216, last)
    }

    @Test fun stepsStayInRangeAndStartFromTheStripThatIsThere() {
        assertEquals(6, Notch.step(Notch.AUTO, 1, 90, 2400))
        assertEquals(4, Notch.step(Notch.AUTO, -1, 90, 2400))
        assertEquals(1, Notch.step(Notch.AUTO, 1, 0, 2400))
        assertEquals(0, Notch.step(0, -1, 90, 2400))
        assertEquals(Notch.MAX, Notch.step(Notch.MAX, 1, 90, 2400))
        assertEquals(1, Notch.step(Notch.AUTO, 1, 0, 0))
    }

    @Test fun nonsenseIsAuto() { for (m in listOf(-9, 99)) assertEquals(Notch.AUTO, Notch.valid(m)) }
}
