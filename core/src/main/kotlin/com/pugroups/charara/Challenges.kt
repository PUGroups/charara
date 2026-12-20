package com.pugroups.charara

import com.pugroups.charara.logic.ChallengeSpecs
import com.pugroups.charara.logic.Level
import com.pugroups.charara.logic.LevelType
import com.pugroups.charara.logic.Rng

/** A game that is not a level of the campaign: the heart challenge. Winning it gives a heart; losing it costs nothing. */
class Challenge(val level: Level, val make: (GameApi) -> GameView)

/** The hard puzzles that can win a heart back. Every one is made from a fresh seed, so no two are alike. */
object Challenges {
    fun make(app: CharaApp, seed: Int): Challenge {
        val rng = Rng(seed)
        val pz = app.data.puzzles
        val s = (rng.next() * 900000.0).toInt() + 100
        return when (rng.int(7)) {
            0 -> {
                val cfg = ChallengeSpecs.arrows(s)
                Challenge(Level("C", 0, LevelType.ARROWS, 0, cfg.name)) { ArrowsView(it, cfg) }
            }
            1 -> {
                val cfg = ChallengeSpecs.blocks(s)
                Challenge(Level("C", 0, LevelType.BLOCKS, 0, cfg.name)) { BlocksView(it, cfg) }
            }
            2 -> {
                val cfg = ChallengeSpecs.rects(s)
                Challenge(Level("C", 0, LevelType.RECTS, 0, cfg.name)) { RectsView(it, cfg) }
            }
            3 -> {
                val cfg = ChallengeSpecs.water(s)
                Challenge(Level("C", 0, LevelType.WATER, 0, cfg.name)) { StackView(it, cfg, false) }
            }
            4 -> {
                val cfg = ChallengeSpecs.nuts(s)
                Challenge(Level("C", 0, LevelType.NUTS, 0, cfg.name)) { StackView(it, cfg, true) }
            }
            5 -> {
                val cfg = pz.proverbs[pz.proverbs.size / 2 + rng.int(pz.proverbs.size - pz.proverbs.size / 2)]
                Challenge(Level("C", 0, LevelType.PROVERB, 0, "تحدّي الحكمة")) { ProverbView(it, cfg) }
            }
            else -> {
                val cfg = pz.pics[pz.pics.size - 1 - rng.int(minOf(2, pz.pics.size))]
                Challenge(Level("C", 0, LevelType.PICS, 0, "تحدّي الصور")) { PicsView(it, cfg) }
            }
        }
    }
}
