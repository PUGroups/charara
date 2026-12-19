package com.pugroups.charara.logic

import kotlin.math.abs
import kotlin.math.hypot

/** What the gear board looks like with the gears placed so far: per peg, whether it jams, is powered, and its depth in the chain. */
class GearResult(
    val solved: Boolean, val dstPowered: Boolean, val dstDepth: Int,
    val jam: BooleanArray, val powered: BooleanArray, val depth: IntArray
)

/** The gear puzzle: pure geometry. Units are board pixels; y grows downward (flip it for libGDX). */
object Gears {
    const val TOL = 2.5

    /**
     * placed = the radius on each peg, 0 when empty. Gears that touch (distance within TOL of the sum of radii) mesh;
     * gears that overlap more than that jam. The puzzle is solved when the source reaches the target through meshing gears
     * and nothing jams.
     */
    fun evaluate(board: GearBoard, placed: IntArray): GearResult {
        val n = board.pegs.size
        class Node(val x: Double, val y: Double, val r: Double, val peg: Int)
        val nodes = ArrayList<Node>()
        nodes.add(Node(board.src.x, board.src.y, board.src.r, -1))
        nodes.add(Node(board.dst.x, board.dst.y, board.dst.r, -2))
        for (i in 0 until n) if (placed[i] > 0) nodes.add(Node(board.pegs[i].x, board.pegs[i].y, placed[i].toDouble(), i))
        val m = nodes.size
        val jam = BooleanArray(m)
        val adj = List(m) { ArrayList<Int>() }
        for (i in 0 until m) {
            for (j in i + 1 until m) {
                val d = hypot(nodes[i].x - nodes[j].x, nodes[i].y - nodes[j].y)
                val s = nodes[i].r + nodes[j].r
                if (d < s - TOL) { jam[i] = true; jam[j] = true }
                else if (abs(d - s) <= TOL) { adj[i].add(j); adj[j].add(i) }
            }
        }
        val depth = IntArray(m) { -1 }
        depth[0] = 0
        val queue = ArrayDeque<Int>()
        queue.add(0)
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            for (v in adj[u]) if (depth[v] < 0 && !jam[v]) { depth[v] = depth[u] + 1; queue.add(v) }
        }
        val jamP = BooleanArray(n)
        val powP = BooleanArray(n)
        val depP = IntArray(n) { -1 }
        nodes.forEachIndexed { k, nd ->
            if (nd.peg >= 0) { jamP[nd.peg] = jam[k]; powP[nd.peg] = depth[k] >= 0; depP[nd.peg] = depth[k] }
        }
        return GearResult(depth[1] >= 0 && !jam.any { it }, depth[1] >= 0, depth[1], jamP, powP, depP)
    }
}
