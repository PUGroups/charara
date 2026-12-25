package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** One JUnit test per suite of [Cases]; the failure message lists the differences from the web game. */
class LogicTest {
    private fun check(name: String) {
        val diffs = Cases.all()[name]!!.invoke()
        assertTrue(diffs.isEmpty(), "$name differs from the web game:\n" + diffs.take(10).joinToString("\n"))
    }

    @Test fun rng() = check("rng")
    @Test fun text() = check("text")
    @Test fun arabic() = check("arabic")
    @Test fun data() = check("data")
    @Test fun store() = check("store")
    @Test fun gears() = check("gears")
    @Test fun wheel() = check("wheel")
    @Test fun words() = check("words")
    @Test fun quiz() = check("quiz")
    @Test fun hidden() = check("hidden")
    @Test fun attic() = check("attic")
    @Test fun match() = check("match")

    @Test fun theFifthWrongWordLosesTheWordLevel() {
        val level = Cases.data.words[0]     // the letters س ف ح ر
        val st = Words.create(level)
        for ((i, w) in listOf("حسف", "رحف", "فحس", "سحف").withIndex()) {
            assertEquals("no", Words.submit(st, level, w).r, w)
            Words.submit(st, level, w)      // the same mistake again does not count
            assertEquals(i + 1, st.wrong)
        }
        Words.submit(st, level, "سف")                    // too short
        Words.submit(st, level, level.words[0].w)        // right, then found before
        Words.submit(st, level, level.words[0].w)
        Words.submit(st, level, level.accept[0])         // a bonus word
        for (w in listOf("سفح", "رفس", "فسر")) assertEquals("known", Words.submit(st, level, w).r, w)     // real words are no mistakes
        assertFalse(Words.lost(st))
        Words.submit(st, level, "رفح" + "س")
        assertTrue(Words.lost(st))
    }
}
