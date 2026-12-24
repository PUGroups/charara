package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PathMazeTest {
    @Test fun aLineCanBeDrawnThroughEveryMaze() {
        for (ref in 0 until PathCfg.COUNT) {
            val m = PathMaze(PathCfg.of(ref))
            for (i in 1 until m.solution.size) {
                val a = m.solution[i - 1]
                val b = m.solution[i]
                assertTrue(m.clear(m.midX(a), m.midY(a), m.midX(b), m.midY(b), PathMaze.GAP), "level $ref is shut between $a and $b")
            }
            assertTrue(m.solution.size > m.cfg.h, "level $ref is too short")
            assertFalse(m.clear(m.midX(m.start), m.midY(m.start), m.midX(m.start), -0.5, PathMaze.GAP))
        }
    }
}
