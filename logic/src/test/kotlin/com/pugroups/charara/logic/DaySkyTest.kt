package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DaySkyTest {
    @Test fun noonIsDayAndMidnightIsNight() {
        assertEquals(1f, DaySky.at(12 * 60).day)
        assertTrue(DaySky.at(12 * 60).sun)
        assertEquals(0f, DaySky.at(0).day)
        assertFalse(DaySky.at(23 * 60).sun)
    }

    @Test fun theSkyChangesSmoothlyThroughTheWholeDay() {
        for (m in 0 until 1440) {
            val a = DaySky.at(m)
            assertTrue(a.day in 0f..1f && a.arc in 0f..1f)
            assertTrue(kotlin.math.abs(DaySky.at(m + 1).day - a.day) < 0.02f)
        }
    }
}
