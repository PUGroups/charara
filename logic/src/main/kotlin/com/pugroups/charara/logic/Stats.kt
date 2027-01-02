package com.pugroups.charara.logic

/** How one level went on this phone: what shows whether it is too hard. */
class LevelStat {
    /** Times it was really played (touched), lost, left for a heart, won; hints and other things bought; seconds of play. */
    var tries = 0; var lost = 0; var left = 0; var won = 0; var hints = 0; var bought = 0; var secs = 0

    fun text() = "$tries,$lost,$left,$won,$hints,$bought,$secs"
    /** How hard it was: hearts lost weigh most. */
    val hard: Int get() = (lost + left) * 3 + hints + bought

    fun add(o: LevelStat) { tries += o.tries; lost += o.lost; left += o.left; won += o.won; hints += o.hints; bought += o.bought; secs += o.secs }

    companion object {
        fun parse(t: String): LevelStat? {
            val n = t.split(',').map { it.toIntOrNull() ?: return null }
            if (n.size != 7 || n.any { it < 0 }) return null
            return LevelStat().apply { tries = n[0]; lost = n[1]; left = n[2]; won = n[3]; hints = n[4]; bought = n[5]; secs = n[6] }
        }
    }
}

object Stats {
    fun total(store: Store): LevelStat = LevelStat().also { t -> store.stats.values.forEach { t.add(it) } }

    /** The levels that cost most, hardest first (indexes into the levels). */
    fun hardest(store: Store, d: GameData): List<Int> =
        d.levels.indices.filter { (store.stats[d.levels[it].id]?.hard ?: 0) > 0 }.sortedByDescending { store.stats[d.levels[it].id]!!.hard }

    /** The sum for each kind of game that was played, the ones that lose most hearts for a try first. */
    fun kinds(store: Store, d: GameData): List<Pair<LevelType, LevelStat>> {
        val m = LinkedHashMap<LevelType, LevelStat>()
        for (l in d.levels) store.stats[l.id]?.let { m.getOrPut(l.type) { LevelStat() }.add(it) }
        return m.toList().sortedByDescending { (_, s) -> (s.lost + s.left).toDouble() / maxOf(1, s.tries) }
    }

    /** The letter to the maker: short enough for every mail app. */
    fun letter(store: Store, d: GameData, about: String): String {
        val t = total(store)
        val sb = StringBuilder()
        sb.append("إحصاءات قصر شرارة\nالإصدار: ").append(about).append("\nالمراحل المنتهية: ").append(d.levels.count { store.done(it.id) }).append(" من ").append(d.levels.size)
        fun line(s: LevelStat) = "محاولات ${s.tries}، خسارات ${s.lost}، خروج ${s.left}، فوز ${s.won}، تلميحات ${s.hints}، مشتريات ${s.bought}، دقائق ${s.secs / 60}"
        sb.append("\nالمجموع: ").append(line(t)).append("\n\nحسب اللعبة:\n")
        for ((k, s) in kinds(store, d).sortedByDescending { it.second.tries }.take(36)) sb.append("- ").append(d.typeLabels[k] ?: k.key).append(": ").append(line(s)).append('\n')
        sb.append("\nأصعب المراحل:\n")
        for (i in hardest(store, d).take(40)) { val l = d.levels[i]; sb.append("- ").append(l.id).append(" ").append(d.typeLabels[l.type] ?: "").append(" «").append(l.name).append("»: ").append(line(store.stats[l.id]!!)).append('\n') }
        return sb.toString()
    }
}
