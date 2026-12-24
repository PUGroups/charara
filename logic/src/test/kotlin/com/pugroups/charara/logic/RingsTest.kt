package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertTrue

class RingsTest {
    @Test fun everyRingLevelCanBeCleared() {
        for (ref in 0 until RingCfg.COUNT) {
            val p = RingGen.make(RingCfg.of(ref))
            val g = RingGame(p)
            assertTrue(g.left == p.rings.size, "a ring is loose at the start of level $ref")
            for (id in p.solution) assertTrue(g.tap(id) != null, "level $ref: ring $id cannot turn")
            assertTrue(g.won && g.left == 0, "level $ref is not cleared")
        }
    }
}
