package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Boards that lost both screws and are caught on their way down. */
class PlankCatchTest {
    private fun p(x: Int, y: Int) = y * 4 + x
    private fun game(vararg b: Plank) = PlankGame(PlankPuzzle(PlankCfg(b.size, 4, 1), b.toList(), emptyList()))

    @Test fun aLevelBoardStaysOnTwoScrewsAndCoversHoles() {
        // the long board can only come level when its screws go one after the other and it leans on what is under it
        val g = game(Plank(p(0, 1), p(3, 1), 0), Plank(p(1, 2), p(1, 3), 1), Plank(p(2, 2), p(2, 3), 2))
        g.tap(p(3, 1), -1)
        assertTrue(g.leans(0))
        g.tap(p(0, 1), -2)
        println("rest: ${g.midX[0]} ${g.midY[0]} ${g.angle[0]} caught ${g.caught(0)}")
        assertTrue(g.caught(0) && g.present(0) && !g.won)
        assertEquals(3, g.left)
        // a screw under it goes: it tips over the other one and falls
        g.tap(p(2, 2), -3)
        assertTrue(!g.present(0))
        assertEquals(2, g.left)
    }

    @Test fun withNothingUnderItABoardFalls() {
        val g = game(Plank(p(0, 0), p(2, 0), 0))
        g.ways = HashMap()
        g.tap(p(0, 0), -1); g.tap(p(2, 0), -2)
        assertTrue(g.won)
        assertTrue(g.ways!![0]!!.size > 30)
    }

    @Test fun aCaughtBoardComesDownWhenALowerBoardGoes() {
        // of one colour: it lies on the other board
        val g = game(Plank(p(0, 1), p(2, 1), 0), Plank(p(0, 2), p(2, 2), 0))
        g.tap(p(2, 1), -1); g.tap(p(0, 1), -2)
        assertTrue(g.caught(0))
        g.tap(p(2, 2), -3); g.tap(p(0, 2), -4)
        assertTrue(g.won)
    }
}
