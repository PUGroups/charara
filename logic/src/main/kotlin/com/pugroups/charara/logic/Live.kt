package com.pugroups.charara.logic

import kotlin.math.abs

/** A game of a country that is played against the clock: three lives and a goal. It is stepped by [tick], so it runs alike on every phone; `bot` plays it well. */
abstract class Live(val k: Int, seed: Int) {
    protected val rng = Rng(seed)
    var lives = 3
        protected set
    var score = 0
        protected set
    abstract val goal: Int
    /** When a life was lost last. */
    var hurtAt = -9f
        protected set
    var time = 0f
        private set
    val won get() = score >= goal
    val lost get() = !won && lives <= 0
    fun tick(dt: Float) { if (won || lost) return; time += dt; step(dt) }
    protected abstract fun step(dt: Float)
    protected fun hurt() { lives--; hurtAt = time }
    protected val safe get() = time - hurtAt < 1.3f
    abstract fun bot()

    companion object {
        fun make(t: LevelType, k: Int, seed: Int): Live = when (t) {
            LevelType.HELIX -> HelixLive(k, seed)
            LevelType.NILES -> NilesLive(k, seed)
            LevelType.DHOWS -> DhowsLive(k, seed)
            LevelType.SKY -> SkyLive(k, seed)
            LevelType.BALLOONS -> BalloonsLive(k, seed)
            LevelType.KITES -> KitesLive(k, seed)
            LevelType.DRUMS -> DrumsLive(k, seed)
            else -> error("$t")
        }
        fun has(t: LevelType) = t.ordinal >= LevelType.HELIX.ordinal
    }
}

/** Iraq. A ball leaps down a winding tower: the player turns the tower so that it falls through the gaps, and never lands on a glowing part. Angles in degrees, the ball is at 0. */
class HelixLive(k: Int, seed: Int) : Live(k, seed) {
    override val goal = intArrayOf(16, 24, 34)[k]
    val wide = intArrayOf(74, 62, 54)[k].toFloat()
    val gap = FloatArray(goal + 1) { rng.int(360).toFloat() }
    /** The glowing parts: middle and width. */
    val hot = Array(goal + 1) { i -> if (i == 0) emptyList() else (0 until minOf(3, k + (if (i > 4) 1 else 0) + rng.int(2))).map { gap[i] + 70f + it * 85f + rng.int(30) to 34f + 6f * k }
        // where the ball comes down from the floor above it must be safe
        .filter { h -> var d = abs(h.first - gap[i - 1]) % 360f; if (d > 180f) d = 360f - d; d > h.second / 2f + wide / 2f + 6f } }
    var turn = gap[0] * -1f + 120f
    /** How high the ball is above the floor of its level. */
    var y = 0.6f
        private set
    var v = 0f
        private set
    fun off(a: Float): Float { var d = (a + turn) % 360f; if (d > 180f) d -= 360f; if (d < -180f) d += 360f; return d }
    var bounced = -9f
        private set
    override fun step(dt: Float) { v -= 11f * dt; y += v * dt; if (y > 0f || v > 0f) return
        if (abs(off(gap[score])) < wide / 2f - 5f) { score++; y += 1.25f; return }
        if (!safe && hot[score].any { abs(off(it.first)) < it.second / 2f + 2f }) hurt()
        y = 0f; v = 3.6f; bounced = time }
    override fun bot() { val go = -off(gap[score]).coerceIn(-5f, 5f); fun bad(q: Float) = hot[score].any { abs(off(it.first) + q) < it.second / 2f + 8f }
        if (bad(go) && !bad(0f) && !(v > 1.2f)) return; turn += go }
}

/** Sudan. Boats of the Blue and the White Nile come down; gates in the river send each to its harbour. Gate j leads to harbour j or on to the next gate. */
class NilesLive(k: Int, seed: Int) : Live(k, seed) {
    class Boat(val color: Int) { var at = 0f; var gate = 0; var goes = -1; var side = 0f }
    override val goal = intArrayOf(10, 14, 20)[k]
    val harbours = 2 + k
    val open = BooleanArray(harbours - 1)
    val boats = ArrayList<Boat>()
    private var next = 0.5f
    private val speed = intArrayOf(20, 22, 25)[k] / 20f
    var right = -1
        private set
    var rightAt = -9f
        private set
    /** Gate j lies at [GATE] + j * [GAP] on the way down. */
    override fun step(dt: Float) { next -= dt; if (next <= 0f) { boats.add(Boat(rng.int(harbours))); next = floatArrayOf(2.7f, 2.3f, 1.9f)[k] * (0.85f + rng.next().toFloat() * 0.3f) }
        val done = ArrayList<Boat>()
        for (b in boats) { b.at += dt * speed; if (b.goes < 0) { val g = b.gate; if (b.at >= GATE + g * GAP) { if (!open[g]) b.goes = g else if (g == harbours - 2) b.goes = harbours - 1 else b.gate++ } }
            if (b.at >= end) done.add(b) }
        for (b in done) { boats.remove(b); if (b.goes == b.color) { score++; right = b.color; rightAt = time } else hurt() } }
    val end get() = GATE + (harbours - 2) * GAP + 2.6f
    fun tap(j: Int) { if (j in open.indices) open[j] = !open[j] }
    override fun bot() { for (j in open.indices) { val b = boats.filter { it.goes < 0 && it.gate <= j && it.at < GATE + j * GAP }.filter { it.color >= j }.maxByOrNull { it.at } ?: continue; open[j] = b.color > j } }
    companion object { const val GATE = 1.6f; const val GAP = 1.7f }
}

/** Qatar. A dhow races down three lanes of water past rocks and buoys. */
class DhowsLive(k: Int, seed: Int) : Live(k, seed) {
    override val goal = intArrayOf(30, 42, 56)[k]
    /** What stands in each row: for each lane 0 nothing, 1 a rock, 2 a flag that is worth a coin of wind. */
    val rows = ArrayList<IntArray>().also { var free = 1; for (i in 0 until goal) { val r = IntArray(3); free = (free + rng.int(3) - 1).coerceIn(0, 2); val n = if (i < 3) 1 else 1 + (if (rng.int(10) < 4 + 2 * k) 1 else 0); for (l in rng.shuffle(mutableListOf(0, 1, 2)).filter { it != free }.take(n)) r[l] = 1; if (rng.int(3) == 0) r[free] = 2; it.add(r) } }
    var lane = 1
    var x = 1f
        private set
    var way = 0f
        private set
    /** Wind that was caught drives the boat faster for a while. */
    var wind = 0f
        private set
    val speed get() = floatArrayOf(4.2f, 5f, 5.8f)[k] + (if (wind > 0f) 1.4f else 0f)
    var flags = 0
        private set
    fun steer(d: Int) { lane = (lane + d).coerceIn(0, 2) }
    override fun step(dt: Float) { x += (lane - x) * minOf(1f, dt * 11f); wind = maxOf(0f, wind - dt); val was = way; way += speed * dt
        while (score < goal && way >= (score + 1) * ROW + 2f) { val r = rows[score]; val l = Math.round(x); val near = abs(x - l) < 0.42f
            if (r[l] == 1 && near && !safe) hurt() else if (r[l] == 2 && near) { wind = 1.6f; flags++ }; score++ }
        if (was > way) way = was }
    override fun bot() { val r = rows.getOrNull(score) ?: return; val free = (0..2).filter { r[it] != 1 }.minByOrNull { abs(it - lane) * 2 - r[it] } ?: return; if (free != lane) steer(if (free > lane) 1 else -1) }
    companion object { const val ROW = 3.4f }
}

/** The Emirates. Floors swing over a tower and are set down with a touch; what juts out breaks off. Floors swing along x and y in turn. */
class SkyLive(k: Int, seed: Int) : Live(k, seed) {
    class Floor(val x: Float, val y: Float, val w: Float, val d: Float)
    class Scrap(val x: Float, val y: Float, val w: Float, val d: Float, val level: Int, val at: Float, val side: Float, val along: Boolean)
    override val goal = intArrayOf(12, 18, 26)[k]
    val floors = arrayListOf(Floor(0f, 0f, 2f, 2f))
    val scraps = ArrayList<Scrap>()
    private var phase = rng.next().toFloat() * 3f
    val along get() = floors.size % 2 == 1
    var perfect = -9f
        private set
    val speed get() = 1.5f + k * 0.35f + score * 0.035f
    /** Where the swinging floor is on its line. */
    val swing get() = 2.1f * kotlin.math.sin(phase)
    override fun step(dt: Float) { phase += dt * speed }
    fun drop() { if (won || lost) return; val t = floors.last(); val p = swing; val c = if (along) t.x else t.y; val s = if (along) t.w else t.d; val off = p - c
        if (abs(off) >= s - 0.05f) { scraps.add(Scrap(if (along) p else t.x, if (along) t.y else p, t.w, t.d, floors.size, time, if (off > 0) 1f else -1f, along)); hurt(); phase = -1.57f
            // after a miss the tower gets a broad roof again
            if (lives > 0) floors[floors.size - 1] = Floor(t.x, t.y, maxOf(t.w, 1.3f), maxOf(t.d, 1.3f)); return }
        if (abs(off) < 0.09f) { perfect = time; floors.add(if (along) Floor(t.x, t.y, minOf(2f, t.w + 0.1f), t.d) else Floor(t.x, t.y, t.w, minOf(2f, t.d + 0.1f))) }
        else { val keep = s - abs(off); val m = c + off / 2f; val cut = abs(off); val e = m + (if (off > 0) 1f else -1f) * (keep + cut) / 2f; floors.add(if (along) Floor(m, t.y, keep, t.d) else Floor(t.x, m, t.w, keep)); scraps.add(if (along) Scrap(e, t.y, cut, t.d, floors.size - 1, time, if (off > 0) 1f else -1f, true) else Scrap(t.x, e, t.w, cut, floors.size - 1, time, if (off > 0) 1f else -1f, false)) }
        score++; phase = if (rng.int(2) == 0) -1.57f else 1.57f }
    override fun bot() { val t = floors.last(); if (abs(swing - (if (along) t.x else t.y)) < 0.07f) drop() }
}

/** Turkey. A balloon rises while the burner is on, and sinks otherwise; it drifts between the chimneys of Cappadocia. */
class BalloonsLive(k: Int, seed: Int) : Live(k, seed) {
    override val goal = intArrayOf(12, 17, 23)[k]
    /** Half the opening between a chimney and the cloud above it. */
    val room = floatArrayOf(1.5f, 1.35f, 1.25f)[k]
    val middle = FloatArray(goal).also { var m = 3.5f; for (i in it.indices) { m = (m + (rng.next().toFloat() - 0.5f) * (2.6f + k * 0.5f)).coerceIn(2.1f, 5f); it[i] = m } }
    var y = 3.5f
        private set
    var v = 0f
        private set
    var x = 0f
        private set
    var fire = false
    override fun step(dt: Float) { v += (if (fire) 5.2f else -4.2f) * dt; v *= 1f - 0.9f * dt; v = v.coerceIn(-2.8f, 2.8f); y += v * dt; if (y < 0.7f) { y = 0.7f; v = maxOf(v, 0f) }; if (y > 6.4f) { y = 6.4f; v = minOf(v, 0f) }; x += dt * floatArrayOf(1.7f, 1.95f, 2.2f)[k]
        val at = place(score); if (!safe && x > at - 0.75f && x < at + 0.75f && abs(y - middle[score]) > room - 0.42f) hurt(); if (x > at + 0.9f) score++ }
    fun place(i: Int) = 5f + i * 3.6f
    override fun bot() { val m = middle[minOf(score, goal - 1)]; fire = y + v * 0.35f < m }
}

/** Malaysia. A wau follows the finger through the sky, though the wind pushes it about, and flies through the rings that come towards it. */
class KitesLive(k: Int, seed: Int) : Live(k, seed) {
    override val goal = intArrayOf(12, 17, 22)[k]
    val size = floatArrayOf(1.05f, 0.9f, 0.78f)[k]
    val rx = FloatArray(goal); val ry = FloatArray(goal)
    init { var a = 0f; var b = 0f; for (i in 0 until goal) { a = (a + (rng.next().toFloat() - 0.5f) * 4.2f).coerceIn(-2.2f, 2.2f); b = (b + (rng.next().toFloat() - 0.5f) * 5f).coerceIn(-3f, 3f); rx[i] = a; ry[i] = b } }
    var x = 0f
        private set
    var y = 0f
        private set
    var tx = 0f; var ty = 0f
    var way = 0f
        private set
    var hitAt = -9f
        private set
    /** Where the wind pushes. */
    val windX get() = kotlin.math.sin(time * 0.7f) * (0.35f + 0.25f * k)
    val windY get() = kotlin.math.sin(time * 0.43f + 1f) * (0.25f + 0.2f * k)
    override fun step(dt: Float) { x += ((tx - x) * 4.2f + windX) * dt; y += ((ty - y) * 4.2f + windY) * dt; way += dt * floatArrayOf(4f, 4.7f, 5.4f)[k]
        if (way >= ring(score)) { if (kotlin.math.hypot(x - rx[score], y - ry[score]) < size) hitAt = time else hurt(); score++ } }
    fun ring(i: Int) = 9f + i * 7f
    override fun bot() { val i = minOf(score, goal - 1); tx = rx[i]; ty = ry[i] }
}

/** Senegal. The drums play a rhythm that grows by one beat each time; it has to be played after them. */
class DrumsLive(k: Int, seed: Int) : Live(k, seed) {
    override val goal = intArrayOf(5, 6, 8)[k]
    val drums = intArrayOf(4, 5, 5)[k]
    val beats = IntArray(goal + 2) { rng.int(drums) }
    /** How many beats there are now. */
    val length get() = score + 2
    var listening = true
        private set
    private var clock = -0.7f
    var heard = 0
        private set
    /** The drum that sounds, and when it was struck. */
    var last = -1
        private set
    var lastAt = -9f
        private set
    var good = true
        private set
    private val pace = floatArrayOf(0.62f, 0.52f, 0.44f)[k]
    private fun sound(d: Int, ok: Boolean) { last = d; lastAt = time; good = ok }
    private fun again() { listening = true; clock = -0.9f; heard = 0 }
    override fun step(dt: Float) { if (!listening) return; clock += dt; val n = (clock / pace).toInt(); if (clock >= 0f && n >= heard) { if (heard < length) { sound(beats[heard], true); heard++ } else { listening = false; heard = 0 } } }
    fun strike(d: Int): Boolean { if (listening || won || lost) return false; if (d != beats[heard]) { sound(d, false); hurt(); again(); return false }; sound(d, true); heard++; if (heard == length) { score++; if (!won) again() }; return true }
    override fun bot() { if (!listening && time - lastAt > 0.25f) strike(beats[heard]) }
}
