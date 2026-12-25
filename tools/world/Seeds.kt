import com.pugroups.charara.logic.*
import java.io.File

/**
 * Finds seeds for the sayings and the picture searches of the long journey: the grid is filled, and however a word is read the rest can
 * still be finished. Reads puzzles.json, writes seeds.json; then make-world.py is run once more.
 *     Seeds.kt puzzles.json seeds.json <sayings kept> <picture searches kept>
 */
private fun readings(b: ProverbBoard, word: Int): List<IntArray> {
    val ws = Text.chars(b.words[word]).map { Text.norm(it) }
    val out = ArrayList<IntArray>()
    val trail = ArrayList<Int>()
    fun go(cell: Int, k: Int) {
        if (Text.norm(b.letters[cell]) != ws[k] || cell in trail) return
        trail.add(cell)
        if (k == ws.size - 1) out.add(trail.toIntArray())
        else for ((dr, dc) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) {
            val r = cell / b.w + dr; val c = cell % b.w + dc
            if (r in 0 until b.h && c in 0 until b.w) go(r * b.w + c, k + 1)
        }
        trail.removeAt(trail.size - 1)
    }
    for (i in b.letters.indices) go(i, 0)
    return out
}

private fun good(cfg: ProverbCfg): Boolean {
    val began = System.nanoTime()
    val b = ProverbBoard(cfg)
    if ((System.nanoTime() - began) / 1000000 > 60) return false      // too slow for a phone
    if (b.letters.any { it.isEmpty() } || b.ambiguity > 2) return false
    for (i in cfg.words.indices) if (i !in cfg.reveal) {
        if (b.spots[i].isEmpty()) return false
        for (p in readings(b, i)) { val c = ProverbBoard(cfg); if (c.swipe(p) == null || !c.completable()) return false }
    }
    return true
}

fun main(a: Array<String>) {
    val p = Puzzles.parse(File(a[0]).readText())
    val say = p.proverbs.drop(a[2].toInt()).mapIndexed { i, c ->
        val s = (0 until 400).map { 9000 + i * 401 + it }.firstOrNull { s -> try { good(ProverbCfg(c.name, c.words, c.icons, c.reveal, c.w, c.h, s, c.note)) } catch (e: Exception) { false } }
        println("${c.name} ${c.w}x${c.h} ${s ?: "NO GRID"}"); System.out.flush()
        "\"$i\":${s ?: 1}"
    }
    val pic = p.pics.drop(a[3].toInt()).mapIndexed { i, c ->
        val s = (0 until 400).map { 9300 + i * 17 + it }.firstOrNull { s -> try { val b = PicsBoard(PicsCfg(c.name, c.title, c.w, c.h, s, c.words)); b.spots.size == c.words.size } catch (e: Exception) { false } }
        if (s == null) println("NO GRID: ${c.name}")
        "\"$i\":${s ?: 1}"
    }
    File(a[1]).writeText("{\"proverbs\":{${say.joinToString(",")}},\"pics\":{${pic.joinToString(",")}}}\n")
    println("${say.size} sayings, ${pic.size} picture searches")
}
