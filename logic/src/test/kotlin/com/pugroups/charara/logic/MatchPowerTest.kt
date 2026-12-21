package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The powers of the gem game: bought with coins, never cost a move, never leave a board without a move. */
class MatchPowerTest {
    private fun states(): List<MatchState> = Cases.data.match.take(12).map { Match.create(it) }

    @Test fun thePricesAreTenTwentyThirty() = assertEquals(listOf(10, 20, 30), CoinRules.POWERS.toList())

    @Test fun aPowerCostsNoMoveAndLeavesAPlayableBoard() {
        for (s0 in states()) for (kind in 0..2) {
            val s = s0
            val moves = s.moves
            val r = Match.power(s, kind)
            assertTrue(r.ok, "power $kind")
            assertEquals(moves, s.moves)
            if (s.over == null) {
                assertTrue(Match.moves(s).isNotEmpty(), "power $kind left no move")
                for (row in 0 until s.h) for (c in 0 until s.w) if (s.m[row][c] == 1) assertTrue(s.g[row][c] != null, "hole after power $kind")
            }
        }
    }

    @Test fun theBigBombClearsTheWholeBoardAndScores() {
        val s = states().first()
        val before = s.score
        val r = Match.power(s, 2)
        val first = r.events.filterIsInstance<MatchEvent.Wave>().first()
        assertTrue(first.clear.size >= s.m.sumOf { it.sum() } - 4)
        assertTrue(s.score > before)
    }

    @Test fun aPowerAfterTheEndDoesNothing() {
        val s = states().first()
        s.over = "lose"
        assertTrue(!Match.power(s, 1).ok)
    }
}
