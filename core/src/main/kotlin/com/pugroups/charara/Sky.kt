package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.Rng
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** What a tap found in the sky or on the water: a small cloud (0) or a boat (1), and where it is on the map. */
internal class SkyHit(val kind: Int, val index: Int, val x: Float, val y: Float)

/**
 * The things that move over one country's map: small clouds and boats (they can be tapped), birds crossing from side to
 * side, and the little effects of a tap. Everything lives in map coordinates, so it scrolls with the map.
 */
internal class Sky(private val L: CountryLayout) {
    private class Fly(val kind: Int, var x: Float, val y: Float, val dir: Float, val speed: Float, val s: Float, var phase: Float, val bob: Float)
    private class Fx(val kind: Int, val x: Float, val y: Float, var age: Float, val life: Float, val seed: Float)

    private val rng = Rng(L.th.seed + 77)
    private val birds = ArrayList<Fly>()
    private val fx = ArrayList<Fx>()
    private val cloudPop = FloatArray(L.clouds.size)
    private val boats: List<BoatAt> = L.seaBoats + L.riverBoats
    private val boatPop = FloatArray(boats.size)
    var time = 0f
        private set
    private var nextBird = 0.5f

    // ---------- where things are now ----------
    private fun cloudX(i: Int): Float {
        val c = L.clouds[i]
        val span = W + 280f
        var x = (c.x + 140f + c.speed * time) % span
        if (x < 0f) x += span
        return x - 140f
    }

    private fun boatX(i: Int): Float {
        val b = boats[i]
        return if (b.river) (b.x + sin(time * 0.2f + b.phase) * 70f).coerceIn(40f, W - 40f) else b.x + sin(time * 0.25f + b.phase) * 34f
    }

    private fun boatY(i: Int): Float {
        val b = boats[i]
        return if (b.river) L.riverY(boatX(i)) + sin(time * 1.1f + b.phase) * 1.5f else b.y + sin(time * 1.3f + b.phase) * 3f
    }

    /** The cloud or boat under a tap at (mx, my) on the map, the nearest one, or null. */
    fun hit(mx: Float, my: Float): SkyHit? {
        var best: SkyHit? = null
        var bd = 1e9f
        for (i in L.clouds.indices) {
            val c = L.clouds[i]
            val x = cloudX(i)
            val r = max(46f, 64f * c.s)
            val d = hypot(mx - x, my - c.y)
            if (d < r && d < bd) { bd = d; best = SkyHit(0, i, x, c.y) }
        }
        for (i in boats.indices) {
            val b = boats[i]
            val x = boatX(i); val y = boatY(i) - 18f * b.s
            val r = max(50f, 58f * b.s)
            val d = hypot(mx - x, my - y)
            if (d < r && d < bd) { bd = d; best = SkyHit(1, i, x, y) }
        }
        return best
    }

    /** The tap was on this: squash the cloud or rock the boat and add the effect. */
    fun touched(h: SkyHit) {
        if (h.kind == 0) { cloudPop[h.index] = 0.5f; fx.add(Fx(0, h.x, h.y, 0f, 0.6f, rng.next().toFloat() * 6f)) }
        else { boatPop[h.index] = 0.7f; fx.add(Fx(1, h.x, h.y + 18f * boats[h.index].s, 0f, 1.0f, rng.next().toFloat() * 6f)) }
    }

    /** Any cloud that is well inside the screen now (the screenshot run uses it). */
    fun anyCloud(viewTop: Float, viewH: Float): SkyHit? {
        for (i in L.clouds.indices) {
            val c = L.clouds[i]
            val x = cloudX(i)
            if (c.y > viewTop + 200f && c.y < viewTop + viewH - 240f && x > 90f && x < 630f) return SkyHit(0, i, x, c.y)
        }
        return null
    }

    /** A burst of golden sparks where a star appeared. */
    fun sparkle(x: Float, y: Float) { fx.add(Fx(2, x, y, 0f, 0.8f, rng.next().toFloat() * 6f)) }

    // ---------- time ----------
    fun update(dt: Float, viewTop: Float, viewH: Float) {
        time += dt
        for (i in cloudPop.indices) if (cloudPop[i] > 0f) cloudPop[i] = max(0f, cloudPop[i] - dt)
        for (i in boatPop.indices) if (boatPop[i] > 0f) boatPop[i] = max(0f, boatPop[i] - dt)
        var i = fx.size - 1
        while (i >= 0) { fx[i].age += dt; if (fx[i].age >= fx[i].life) fx.removeAt(i); i-- }
        i = birds.size - 1
        while (i >= 0) {
            val b = birds[i]
            val k = Birds.kinds[b.kind]
            b.x += b.dir * b.speed * dt
            b.phase += k.flap * 2f * PI.toFloat() * dt
            if ((b.dir > 0f && b.x > W + 160f) || (b.dir < 0f && b.x < -160f)) birds.removeAt(i)
            i--
        }
        nextBird -= dt
        if (nextBird <= 0f && birds.size < 8) { spawn(viewTop, viewH, -1f); nextBird = 4f + rng.next().toFloat() * 5f }
    }

    /** A couple of birds already on the way when the map opens. */
    fun warm(viewTop: Float, viewH: Float) {
        spawn(viewTop, viewH, 150f + rng.next().toFloat() * 120f)
        spawn(viewTop, viewH, 430f + rng.next().toFloat() * 120f)
        nextBird = 3f
    }

    private fun spawn(viewTop: Float, viewH: Float, atX: Float) {
        val th = L.th
        val kind = th.birds[rng.int(th.birds.size)]
        val k = Birds.kinds[kind]
        val dir = if (rng.next() < 0.5) 1f else -1f
        val count = 1 + (if (k.flock > 1) rng.int(k.flock) else 0)
        val y = viewTop + 120f + rng.next().toFloat() * max(60f, viewH - 380f)
        val speed = k.speed * (0.85f + 0.3f * rng.next().toFloat())
        val s = 0.9f + 0.3f * rng.next().toFloat()
        for (q in 0 until count) {
            val behind = q * 30f * s
            val dy = (if (q % 2 == 0) -1f else 1f) * ((q + 1) / 2) * 15f * s
            val x0 = if (atX >= 0f) atX - dir * behind else if (dir > 0f) -100f - behind else W + 100f + behind
            birds.add(Fly(kind, x0, y + dy, dir, speed, s, rng.next().toFloat() * 6.28f, rng.next().toFloat() * 6.28f))
        }
    }

    // ---------- drawing ----------
    private fun on(p: Painter, y0: Float, y1: Float) = y1 + p.oy > -100f && y0 + p.oy < p.viewH + 100f

    /** The boats and the shadows of the clouds: under the level discs. */
    fun drawBack(p: Painter) {
        for (i in boats.indices) {
            val b = boats[i]
            val y = boatY(i)
            if (!on(p, y - 90f, y + 30f)) continue
            boat(p, b.kind, boatX(i), y, b.s * (1f + 0.12f * sin(boatPop[i] * 18f) * boatPop[i] / 0.7f), boatPop[i])
        }
        for (i in L.clouds.indices) {
            val c = L.clouds[i]
            if (!on(p, c.y, c.y + 130f)) continue
            p.ellipse(cloudX(i) + 28f, c.y + 96f, 46f * c.s, 11f * c.s, K.BLACK, 0.07f)
        }
    }

    /** The clouds under the level discs, so that a cloud never hides a level. */
    fun drawClouds(p: Painter) {
        for (i in L.clouds.indices) {
            val c = L.clouds[i]
            if (!on(p, c.y - 60f, c.y + 40f)) continue
            val pop = cloudPop[i]
            val sq = if (pop > 0f) 1f + 0.22f * sin(pop / 0.5f * PI.toFloat()) else 1f
            cloud(p, cloudX(i), c.y, c.s * sq, 0.97f)
        }
    }

    /** The birds and the effects: over everything on the map. */
    fun drawFront(p: Painter) {
        for (b in birds) {
            if (!on(p, b.y - 90f, b.y + 90f)) continue
            Birds.draw(p, Birds.kinds[b.kind], b.x, b.y + sin(time * 1.6f + b.bob) * 7f, b.dir, b.s, b.phase)
        }
        for (f in fx) drawFx(p, f)
    }

    private fun cloud(p: Painter, x: Float, y: Float, s: Float, a: Float) {
        p.ellipse(x, y + 10f * s, 57f * s, 17f * s, K.CLOUD_SH, a)
        p.ellipse(x, y + 5f * s, 55f * s, 17f * s, K.CLOUD, a)
        p.circle(x - 26f * s, y - 5f * s, 19f * s, K.CLOUD, a)
        p.circle(x - 2f * s, y - 17f * s, 27f * s, K.CLOUD, a)
        p.circle(x + 28f * s, y - 5f * s, 20f * s, K.CLOUD, a)
        p.circle(x + 46f * s, y + 4f * s, 12f * s, K.CLOUD, a)
        p.ellipse(x - 8f * s, y - 26f * s, 11f * s, 6f * s, K.WHITE, a * 0.8f)
    }

    private fun drawFx(p: Painter, f: Fx) {
        val t = f.age / f.life
        when (f.kind) {
            0 -> for (q in 0 until 8) {
                val ang = f.seed + q * (PI.toFloat() / 4f)
                val d = 16f + t * 62f
                val r = 12f * (1f - t * 0.7f)
                p.circle(f.x + cos(ang) * d, f.y + sin(ang) * d * 0.8f, r, K.CLOUD, 1f - t)
            }
            1 -> {
                for (q in 0..1) {
                    val tt = ((f.age - q * 0.2f) / f.life).coerceIn(0f, 1f)
                    if (tt > 0f && tt < 1f) p.ring(f.x, f.y, 14f + tt * 70f, K.WHITE, 0.8f * (1f - tt))
                }
                for (q in 0 until 7) {
                    val ang = f.seed + q * 0.9f
                    val up = sin(t * PI.toFloat()) * (22f + (q % 3) * 9f)
                    p.circle(f.x + cos(ang) * (10f + t * 30f), f.y - up + 10f * t, 3.4f * (1f - t * 0.5f), K.WATER_L, 1f - t)
                }
            }
            else -> {
                p.glow(f.x, f.y, 70f * (0.5f + t), K.GOLD_L, 0.7f * (1f - t))
                for (q in 0 until 8) {
                    val ang = f.seed + q * (PI.toFloat() / 4f)
                    val d = 10f + t * 54f
                    p.star(f.x + cos(ang) * d, f.y + sin(ang) * d, 16f * (1f - t * 0.55f), K.GOLD_L, 1f - t)
                }
            }
        }
    }

    // ---------- the boats ----------
    private fun boat(p: Painter, kind: Int, x: Float, y: Float, s: Float, pop: Float) {
        val rock = if (pop > 0f) sin(pop * 22f) * 0.08f * (pop / 0.7f) else 0f
        p.ellipse(x, y + 12f * s, 40f * s, 6f * s, K.WHITE, 0.45f)
        p.ellipse(x + 6f * s, y + 16f * s, 52f * s, 6f * s, K.WATER_SHADOW, 0.10f)
        fun sx(dx: Float, dy: Float) = x + dx * s + (dy * s) * rock
        when (kind) {
            0 -> {
                p.quad(sx(-26f, 0f), y - 4f * s, sx(26f, 0f), y - 4f * s, x + 18f * s, y + 10f * s, x - 18f * s, y + 10f * s, K.WOOD_L, K.WOOD_L, K.WOOD_D, K.WOOD_D)
                p.rect(x - 26f * s, y - 6f * s, 52f * s, 4f * s, K.CREAM)
                p.line(x, y - 5f * s, sx(0f, -58f), y - 58f * s, 3.2f * s, K.WOOD_D)
                p.quad(sx(-22f, -54f), y - 54f * s, sx(22f, -54f), y - 54f * s, sx(22f, -14f), y - 14f * s, sx(-22f, -14f), y - 14f * s, K.WHITE, K.WHITE, K.CLOUD_SH, K.CLOUD_SH)
                p.rect(x - 22f * s + (-40f * s) * rock, y - 36f * s, 44f * s, 3f * s, K.RED_ROOF)
                p.quad(sx(0f, -58f), y - 58f * s, sx(14f, -58f), y - 54f * s, sx(14f, -54f), y - 54f * s, sx(0f, -50f), y - 50f * s, K.RED_ROOF, K.RED_ROOF, K.RED_ROOF, K.RED_ROOF)
            }
            1 -> {
                p.quad(x - 34f * s, y - 7f * s, x + 36f * s, y - 10f * s, x + 22f * s, y + 10f * s, x - 24f * s, y + 10f * s, K.WOOD_L, K.WOOD_L, K.WOOD_D, K.WOOD_D)
                p.rect(x - 34f * s, y - 9f * s, 70f * s, 3.4f * s, K.CREAM)
                p.line(x + 2f * s, y - 8f * s, x + 2f * s, y - 40f * s, 3f * s, K.WOOD_D)
                p.tri(sx(-26f, -14f), y - 14f * s, sx(14f, -62f), y - 62f * s, sx(34f, -12f), y - 12f * s, K.CREAM, K.WHITE, K.CLOUD_SH)
                p.line(sx(-26f, -14f), y - 14f * s, sx(14f, -62f), y - 62f * s, 2.6f * s, K.WOOD_D)
            }
            else -> {
                p.quad(x - 32f * s, y - 5f * s, x + 34f * s, y - 7f * s, x + 20f * s, y + 8f * s, x - 22f * s, y + 8f * s, K.WOOD_L, K.WOOD_L, K.WOOD_D, K.WOOD_D)
                p.rect(x - 32f * s, y - 7f * s, 66f * s, 3f * s, K.CREAM)
                p.tri(sx(-22f, -10f), y - 10f * s, sx(10f, -66f), y - 66f * s, sx(26f, -9f), y - 9f * s, K.WHITE, K.WHITE, K.CLOUD_SH)
                p.line(sx(-22f, -10f), y - 10f * s, sx(10f, -66f), y - 66f * s, 2.4f * s, K.WOOD_D)
                p.tri(sx(22f, -9f), y - 9f * s, sx(30f, -46f), y - 46f * s, sx(46f, -8f), y - 8f * s, K.CREAM, K.WHITE, K.CLOUD_SH)
                p.line(sx(22f, -9f), y - 9f * s, sx(30f, -46f), y - 46f * s, 2.2f * s, K.WOOD_D)
            }
        }
    }

    companion object { const val W = CountryLayout.W }
}
