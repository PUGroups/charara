package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Small pieces that fly apart and fall. */
internal class Bits {
    private class Bit(var x: Float, var y: Float, var vx: Float, var vy: Float, var rot: Float, val spin: Float, val size: Float, val c: Color, val life: Float) { var age = 0f }
    private val all = ArrayList<Bit>()

    fun burst(x: Float, y: Float, c: Color, count: Int, speed: Float, size: Float, spreadX: Float = 0f) {
        repeat(count) {
            val a = Random.nextFloat() * 6.283f
            val v = speed * (0.25f + Random.nextFloat())
            val shade = when (it % 3) { 0 -> c; 1 -> mix(c, Pal.WHITE, 0.25f); else -> mix(c, Pal.BLACK, 0.2f) }
            all.add(Bit(x + (Random.nextFloat() - 0.5f) * spreadX, y, cos(a) * v, sin(a) * v - speed * 0.4f, Random.nextFloat() * 6f,
                (Random.nextFloat() - 0.5f) * 14f, size * (0.5f + Random.nextFloat()), shade, 0.6f + Random.nextFloat() * 0.5f))
        }
    }

    fun clear() = all.clear()

    fun draw(ui: Ui, dt: Float) {
        val it = all.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b.age += dt
            if (b.age > b.life) { it.remove(); continue }
            b.vy += 1100f * dt
            b.x += b.vx * dt; b.y += b.vy * dt; b.rot += b.spin * dt
            // a lump with four uneven corners
            val s = b.size
            val c = cos(b.rot) * s; val d = sin(b.rot) * s
            val a = minOf(1f, (b.life - b.age) * 4f)
            ui.quad(b.x + c, b.y + d, b.x - d * 0.7f, b.y + c * 0.7f, b.x - c * 0.8f, b.y - d * 0.8f, b.x + d, b.y - c, b.c, b.c, b.c, b.c, a)
        }
    }
}

/**
 * How a solid is turned towards the viewer, with perspective. x goes right, y up, z towards the viewer; `project`
 * leaves the place on the screen in `sx`, `sy` and the nearness in `sz`.
 */
internal class Spin(yaw: Float, pitch: Float) {
    private var m = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
    var cx = 0f
    var cy = 0f
    var scale = 100f
    /** How far off the eye is. */
    var eye = 8f
    var sx = 0f; var sy = 0f; var sz = 0f

    init { turn(yaw, pitch) }

    /** Turns by angles about the upright and the level line of the screen. */
    fun turn(yaw: Float, pitch: Float) {
        val c = cos(yaw); val s = sin(yaw)
        val d = cos(pitch); val e = sin(pitch)
        // pitch after yaw, both about the screen's own lines
        val r = floatArrayOf(c, 0f, s, e * s, d, -e * c, -d * s, e, d * c)
        val n = FloatArray(9)
        for (i in 0..2) for (j in 0..2) n[i * 3 + j] = r[i * 3] * m[j] + r[i * 3 + 1] * m[3 + j] + r[i * 3 + 2] * m[6 + j]
        // many small turns must not bend the axes
        fun norm(i: Int) { val l = sqrt(n[i] * n[i] + n[i + 1] * n[i + 1] + n[i + 2] * n[i + 2]); n[i] /= l; n[i + 1] /= l; n[i + 2] /= l }
        norm(0)
        val k = n[0] * n[3] + n[1] * n[4] + n[2] * n[5]
        n[3] -= n[0] * k; n[4] -= n[1] * k; n[5] -= n[2] * k
        norm(3)
        n[6] = n[1] * n[5] - n[2] * n[4]; n[7] = n[2] * n[3] - n[0] * n[5]; n[8] = n[0] * n[4] - n[1] * n[3]
        m = n
    }

    /** The turn as a matrix. */
    fun matrix(o: com.badlogic.gdx.math.Matrix4) { o.idt(); for (r in 0..2) for (c in 0..2) o.`val`[c * 4 + r] = m[r * 3 + c] }

    fun x(x: Float, y: Float, z: Float) = m[0] * x + m[1] * y + m[2] * z
    fun y(x: Float, y: Float, z: Float) = m[3] * x + m[4] * y + m[5] * z
    fun z(x: Float, y: Float, z: Float) = m[6] * x + m[7] * y + m[8] * z

    fun project(x: Float, y: Float, z: Float) {
        sz = z(x, y, z)
        val k = scale * eye / maxOf(0.5f, eye - sz)
        sx = cx + x(x, y, z) * k
        sy = cy - y(x, y, z) * k
    }

    /** How far from the eye a place is. */
    fun far(x: Float, y: Float, z: Float): Float {
        val a = x(x, y, z); val b = y(x, y, z); val c = eye - z(x, y, z)
        return sqrt(a * a + b * b + c * c)
    }
}

internal fun ease(u: Float): Float { val k = u.coerceIn(0f, 1f); return k * k * (3f - 2f * k) }

/** Whether a place lies in a four-cornered shape (x, y of its corners in turn). */
internal fun inQuad(q: FloatArray, x: Float, y: Float): Boolean {
    var plus = false; var minus = false
    for (i in 0 until 4) {
        val j = (i + 1) % 4
        val s = (q[2 * j] - q[2 * i]) * (y - q[2 * i + 1]) - (q[2 * j + 1] - q[2 * i + 1]) * (x - q[2 * i])
        if (s > 0f) plus = true else if (s < 0f) minus = true
    }
    return !(plus && minus)
}

/** A closed place in a tray: a lock and what opening it costs. (x, y) is its middle. */
internal fun closedPlace(ui: Ui, x: Float, y: Float, w: Float, h: Float, round: Float, price: Int, ground: Color) {
    val dy = if (ui.held(x - w / 2f, y - h / 2f, w, h)) 2f else 0f
    val l = x - w / 2f; val u = y - h / 2f + dy
    ui.rrect(l, u, w, h, round, mix(ground, Pal.BLACK, 0.45f))
    ui.rrect(l + 3f, u + 3f, w - 6f, h - 6f, maxOf(0f, round - 3f), mix(ground, Pal.BLACK, 0.25f))
    val k = minOf(w, h)
    BtnIcons.draw(ui, "lock", x, y + dy - k * 0.17f, k * 0.42f, Pal.hex("#fff3d0"))
    val cost = price.toString()
    val s = k * 0.27f
    val cw = ui.textW(cost, s) + s * 1.1f + 14f
    ui.rrect(x - cw / 2f, y + dy + k * 0.09f, cw, s * 1.35f, s * 0.67f, Pal.hex("#2f9560"))
    Kit.coin(UiPainter(ui), x + cw / 2f - s * 0.72f, y + dy + k * 0.09f + s * 0.67f, s * 1.05f)
    ui.text(cost, x - cw / 2f + 7f, y + dy + k * 0.09f + s * 0.69f, s, Pal.WHITE, Al.L)
}

/**
 * The mistakes a player may make in a level: every one is counted and warned of, and the last one loses the level (and a heart).
 * In a race among friends nothing is counted: there a mistake only costs time. `warn` is how many may be left when the warnings start.
 * Starting the level anew does not wipe the count out.
 */
internal class Mistakes(private val api: GameApi, private val max: Int, private val lostNote: String, private val warn: Int = max) {
    var n = 0
        private set
    private var left = -1f
    val counts get() = api.placePrice > 0
    val lost get() = counts && n >= max
    val pill get() = "الأخطاء $n/$max"

    /** One more mistake; `why` says what was wrong ("" when it is plain to see). True when it was the last one. */
    fun add(why: String = ""): Boolean {
        val text = if (why.isEmpty()) "" else "$why "
        if (!counts) { if (why.isNotEmpty()) api.toast(why, 1.8f); return false }
        if (n >= max) return true
        n++
        when (val k = max - n) {
            0 -> { left = 0.9f; return true }
            1 -> api.toast(text + "ركّز! الخطأ التالي " + (if (api.level.id == "C") "ينهي المحاولة." else "يُفقدك قلبًا."), 2.8f)
            2 -> if (warn >= 2) api.toast(text + "ركّز! بقيت لك محاولتان.", 2.4f)
            else -> if (warn >= k) api.toast(text + "ركّز! بقيت لك $k محاولات.", 2.2f)
        }
        return false
    }

    /** Goes on with the mistakes made before; there is always one more to make. */
    fun resume(before: Int) { n = before.coerceIn(0, max - 1) }

    /** Call on every frame: the level is lost a moment after the last mistake, so that it can be seen. */
    fun tick(dt: Float) {
        if (left < 0f) return
        left -= dt
        if (left < 0f) api.lose(lostNote)
    }
}
