import com.pugroups.charara.logic.*
import java.io.File

/**
 * Lays the boards of the arrow maze, from a small one to one with about sixty long thin arrows, and writes them to arrow-boards.json, which
 * order.py puts into puzzles.json. Of a dozen seeds it takes the one in which few arrows are free at the start (the first ones: many).
 *
 *     Arrows.kt 112 tools/world/arrow-boards.json
 */
fun main(a: Array<String>) {
    val n = a[0].toInt()
    val out = (0 until n).map { i ->
        val u = i / (n - 1.0)
        val w = 8 + Math.round(10 * Math.pow(u, 0.8)).toInt()
        val h = Math.round(w * 1.6).toInt()
        val max = 6 + Math.round(3 * u).toInt()
        val all = (0 until 14).map { 91000 + i * 53 + it }.map { s -> s to ArrowGen.make(w, h, s, 0.86, 3, max) }.sortedBy { (_, b) -> b.freeIds().size.toDouble() / b.arrows.size }
        val (seed, b) = all[if (i < 10) 9 else if (i < 40) 4 else 0]
        println("$i ${w}x$h arrows ${b.arrows.size} free ${b.freeIds().size} full ${b.filledCells() * 100 / (w * h)}% longest ${b.arrows.maxOf { it.cells.size }}")
        """{"w":$w,"h":$h,"seed":$seed,"fill":0.86,"minLen":3,"maxLen":$max}"""
    }
    File(a[1]).writeText(out.joinToString(",\n", "[\n", "\n]\n"))
}
