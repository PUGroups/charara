package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The heart challenge makes a fresh hard puzzle each time: every kind must be quick to make and possible to win. */
class ChallengeGenTest {
    @Test fun arrowChallengesCanBeSolved() {
        for (seed in 1..25) {
            val c = ChallengeSpecs.arrows(seed * 7919)
            val b = ArrowGen.make(c.w, c.h, c.seed, c.fill, c.minLen, c.maxLen)
            var guard = 0
            while (!b.solved && guard++ < 10000) {
                val f = b.freeIds()
                if (f.isEmpty()) break
                b.exit(f.first())
            }
            assertTrue(b.solved, "arrow challenge $seed cannot be solved")
        }
    }

    @Test fun rectangleChallengesAreMadeFromARealCut() {
        for (seed in 1..25) {
            val c = ChallengeSpecs.rects(seed * 7919)
            val s = ShikakuGen.make(c.w, c.h, c.seed, c.maxArea)
            for (b in s.reference) assertNotNull(s.place(b))
            assertTrue(s.solved, "rectangle challenge $seed has no solution")
        }
    }

    @Test fun tubeAndBoltChallengesCanBeSolved() {
        for (seed in 1..15) {
            val w = ChallengeSpecs.water(seed * 7919)
            val n = ChallengeSpecs.nuts(seed * 7919)
            assertNotNull(StackSolver.solve(StackGen.make(w.colors, w.cap, w.empties, false, w.seed, w.scramble), 200000), "tubes $seed")
            assertNotNull(StackSolver.solve(StackGen.make(n.colors, n.cap, n.empties, true, n.seed, n.scramble), 200000), "bolts $seed")
        }
    }

    @Test fun blockChallengesCanBeWon() {
        var won = 0
        for (seed in 1..12) {
            val c = ChallengeSpecs.blocks(seed * 7919)
            val g = BlocksGame(c.target, c.seed, c.prefill, c.par)
            var guard = 0
            while (!g.won && !g.over && guard++ < 900) {
                val h = g.hint() ?: break
                g.place(h.slot, h.r, h.c)
            }
            if (g.won) won++
        }
        assertTrue(won >= 10, "the greedy player won only $won of 12 block challenges")
    }
}
