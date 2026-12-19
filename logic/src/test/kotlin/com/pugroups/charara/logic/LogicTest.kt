package com.pugroups.charara.logic

import kotlin.test.Test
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
}
