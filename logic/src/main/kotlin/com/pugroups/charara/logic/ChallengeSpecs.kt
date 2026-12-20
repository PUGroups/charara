package com.pugroups.charara.logic

/**
 * The hard puzzles that can win a heart back (the "heart challenge"). Each one is made from a seed, so every challenge is a new
 * puzzle; they are harder than the levels of the campaign, and losing one costs nothing.
 */
object ChallengeSpecs {
    fun arrows(seed: Int) = ArrowsCfg("تحدّي الأسهم", 9, 12, seed, 0.70, 2, 9)
    fun blocks(seed: Int) = BlocksCfg("تحدّي المكعبات", 600, seed, 6, 40)
    fun rects(seed: Int) = RectsCfg("تحدّي المستطيلات", 7, 7, seed, 9)
    fun water(seed: Int) = StackCfg("تحدّي الأنابيب", 9, 4, 2, seed, 9 * 4 * 4)
    fun nuts(seed: Int) = StackCfg("تحدّي البراغي", 8, 4, 2, seed, 8 * 4 * 4)
}
