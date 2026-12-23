package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.Rng
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The picture of one country's map that never changes: sky and mountains, the ground, the river, the sea and the shore, the
 * road, the pier, the trees and the landmarks. It is drawn through `Painter` once (into the cache tiles of the game, or into
 * a Java2D image by tools/mappreview). What moves (levels, clouds, boats, birds) is drawn each frame by `MapNodes` and `Sky`.
 */
internal object CountryArt {
    private const val W = CountryLayout.W

    private fun vis(p: Painter, y0: Float, y1: Float) = y1 + p.oy > -80f && y0 + p.oy < p.viewH + 80f

    fun drawStatic(p: Painter, L: CountryLayout) {
        sky(p, L)
        ground(p, L)
        river(p, L)
        sea(p, L)
        road(p, L)
        pier(p, L)
        objects(p, L)
    }

    // ---------- sky and the mountains behind ----------
    private fun ridge(x: Float, seed: Float): Float {
        val v = 0.5f + 0.27f * sin(x * 0.0125f + seed) + 0.17f * sin(x * 0.031f + seed * 2.3f) + 0.08f * sin(x * 0.083f + seed * 4.1f)
        return v.coerceIn(0.06f, 1f)
    }

    private fun sky(p: Painter, L: CountryLayout) {
        val th = L.th
        val hz = CountryLayout.HORIZON
        if (!vis(p, 0f, hz + 30f)) return
        p.gradV(0f, 0f, W, hz + 14f, th.sky, th.skyLow)
        p.glow(570f, 150f, 200f, Color(1f, 0.96f, 0.78f, 1f), 0.5f)
        p.circle(570f, 150f, 30f, Color(1f, 0.97f, 0.8f, 1f), 0.9f)
        val rh = th.rangeH
        val seed0 = (th.seed % 17) * 0.7f
        val farTop = mix(th.farRange, Color.WHITE, 0.24f)
        var x = 0f
        while (x < W) {
            val a = rh * ridge(x, seed0); val b = rh * ridge(x + 10f, seed0)
            p.quad(x, hz - a, x + 10f, hz - b, x + 10f, hz + 14f, x, hz + 14f, farTop, farTop, th.farRange, th.farRange)
            val sn = th.snow
            if (sn != null) {
                val lim = rh * 0.58f
                if (a > lim || b > lim) {
                    val ca = max(0f, a - lim) * (1.0f + 0.25f * sin(x * 0.45f)) + 3f
                    val cb = max(0f, b - lim) * (1.0f + 0.25f * sin((x + 10f) * 0.45f)) + 3f
                    p.quad(x, hz - a, x + 10f, hz - b, x + 10f, hz - b + cb, x, hz - a + ca, sn, sn, sn, sn, 0.95f)
                }
            }
            x += 10f
        }
        val nearTop = mix(th.nearRange, Color.WHITE, 0.12f)
        x = 0f
        while (x < W) {
            val a = rh * 0.52f * ridge(x, seed0 + 2.7f); val b = rh * 0.52f * ridge(x + 10f, seed0 + 2.7f)
            p.quad(x, hz - a + 6f, x + 10f, hz - b + 6f, x + 10f, hz + 14f, x, hz + 14f, nearTop, nearTop, th.nearRange, th.nearRange)
            x += 10f
        }
        val haze0 = Color(th.skyLow.r, th.skyLow.g, th.skyLow.b, 0f)
        val haze1 = Color(th.skyLow.r, th.skyLow.g, th.skyLow.b, 0.8f)
        p.gradV(0f, hz - 46f, W, 56f, haze0, haze1)
    }

    // ---------- the ground ----------
    private fun ground(p: Painter, L: CountryLayout) {
        val th = L.th
        val y0 = CountryLayout.HORIZON - 4f
        val y1 = L.shoreY + 50f
        val ym = y0 + (y1 - y0) * 0.5f
        if (!vis(p, y0, y1)) return
        p.gradV(0f, y0, W, ym - y0, th.groundFar, th.groundMid)
        p.gradV(0f, ym, W, y1 - ym, th.groundMid, th.groundNear)
        val r = Rng(th.seed + 5)
        val rv = th.river
        fun nearRiver(x: Float, y: Float) = rv != null && abs(y - L.riverY(x)) < rv.width + 50f
        val lo = CountryLayout.HORIZON + 24f
        val hi = L.shoreY - 70f
        // fields
        for (i in 0 until 24) {
            val w = 90f + r.next().toFloat() * 90f; val hh = 34f + r.next().toFloat() * 36f
            val x = -20f + r.next().toFloat() * (W - w + 40f)
            val y = lo + r.next().toFloat() * (hi - lo - hh)
            if (nearRiver(x + w / 2f, y + hh / 2f) || nearRiver(x, y) || nearRiver(x + w, y + hh)) continue
            if (!vis(p, y, y + hh)) continue
            p.rrect(x, y, w, hh, 9f, th.patch, 0.45f)
            var yy = y + 6f
            while (yy < y + hh - 4f) { p.line(x + 6f, yy, x + w - 6f, yy, 2f, th.patch2, 0.5f); yy += 8f }
        }
        // tufts
        for (i in 0 until 300) {
            val x = r.next().toFloat() * W; val y = lo + r.next().toFloat() * (hi - lo)
            val rx = 5f + r.next().toFloat() * 7f
            if (!vis(p, y - 6f, y + 6f)) continue
            p.ellipse(x, y, rx, 1.8f + r.next().toFloat() * 1.6f, if (i % 2 == 0) th.patch else th.patch2, 0.4f)
        }
        when (th.id) {
            "algeria", "egypt", "gaza", "saudi", "iraq" -> {
                val c1 = Color.valueOf("#f6e2a8"); val c2 = Color.valueOf("#d9b867")
                val top = if (th.id == "egypt") lo else lo
                val bot = if (th.id == "egypt") hi - 300f else lo + 760f
                for (i in 0 until 16) {
                    val x = 30f + r.next().toFloat() * (W - 60f); val y = top + r.next().toFloat() * (bot - top)
                    val w = 50f + r.next().toFloat() * 56f
                    if (!vis(p, y - 30f, y + 30f) || nearRiver(x, y)) continue
                    p.ellipse(x + 4f, y + 6f, w, 17f, c2, 0.5f)
                    p.ellipse(x, y, w, 16f, c1)
                    p.ellipse(x - w * 0.25f, y - 4f, w * 0.5f, 7f, Color.WHITE, 0.28f)
                }
            }
            "sham", "palestine" -> {
                val c1 = Color.valueOf("#bcc096"); val c2 = Color.valueOf("#9a9f78")
                for (i in 0 until 12) {
                    val x = 30f + r.next().toFloat() * (W - 60f); val y = lo + r.next().toFloat() * 420f
                    val w = 44f + r.next().toFloat() * 56f
                    if (!vis(p, y - 40f, y + 40f)) continue
                    p.ellipse(x + 5f, y + 6f, w, 20f, c2, 0.55f)
                    p.ellipse(x, y, w, 19f, c1)
                    p.ellipse(x - w * 0.2f, y - 6f, w * 0.5f, 8f, Color.WHITE, 0.25f)
                }
            }
        }
    }

    // ---------- the river ----------
    private fun river(p: Painter, L: CountryLayout) {
        val th = L.th
        val rv = th.river ?: return
        val reach = rv.width / 2f + 130f + rv.amp
        if (!vis(p, L.riverY0 - reach, L.riverY0 + reach)) return
        val hw = rv.width / 2f
        if (rv.valley) {
            val c0 = mix(th.bank, th.groundMid, 0.55f)
            var x = -30f
            while (x < W + 30f) { p.circle(x, L.riverY(x), hw + 104f, c0); x += 9f }
            x = -30f
            while (x < W + 30f) { p.circle(x, L.riverY(x), hw + 78f, th.bank); x += 9f }
        }
        var x = -30f
        val sand = mix(th.bank, Color.valueOf("#f3e3b0"), 0.5f)
        while (x < W + 30f) { p.circle(x, L.riverY(x), hw + 8f, sand); x += 7f }
        x = -30f
        while (x < W + 30f) { p.circle(x, L.riverY(x), hw, th.water); x += 7f }
        val inner = mix(th.water, Color.WHITE, 0.2f)
        x = -30f
        while (x < W + 30f) { p.circle(x, L.riverY(x) - 3f, hw - 9f, inner, 0.7f); x += 7f }
        val r = Rng(th.seed + 9)
        for (i in 0 until 26) {
            val xx = r.next().toFloat() * W
            val yy = L.riverY(xx) + (r.next().toFloat() - 0.5f) * (hw * 1.2f)
            p.line(xx - 9f, yy, xx + 9f, yy + 1.5f, 2.2f, Color.WHITE, 0.55f)
        }
    }

    // ---------- the sea and the shore ----------
    private fun sea(p: Painter, L: CountryLayout) {
        val th = L.th
        val y0 = L.shoreY - 60f
        if (!vis(p, y0, L.h)) return
        p.gradV(0f, y0, W, L.h - y0, th.sea, th.seaLow)
        val t = ((y0 - ((CountryLayout.HORIZON - 4f) + (L.shoreY + 50f - (CountryLayout.HORIZON - 4f)) * 0.5f)) /
            ((L.shoreY + 50f) - ((CountryLayout.HORIZON - 4f) + (L.shoreY + 50f - (CountryLayout.HORIZON - 4f)) * 0.5f))).coerceIn(0f, 1f)
        val land = mix(th.groundMid, th.groundNear, t)
        var x = 0f
        while (x < W) {
            val s0 = L.shore(x + 4f)
            p.rect(x, y0, 8.5f, s0 - 20f - y0, land)
            p.rect(x, s0 - 20f, 8.5f, 21f, th.beach)
            p.rect(x, s0 + 1f, 8.5f, 26f, th.seaLight, 0.9f)
            p.rect(x, s0 + 22f, 8.5f, 5f, Color.WHITE, 0.55f)
            x += 8f
        }
        // little darker sand line where the beach meets the grass
        x = 0f
        while (x < W) { val s0 = L.shore(x + 4f); p.rect(x, s0 - 22f, 8.5f, 3f, mix(th.beach, th.groundNear, 0.5f), 0.7f); x += 8f }
        // waves and sparkles in the open water
        val r = Rng(th.seed + 13)
        for (i in 0 until 34) {
            val xx = 30f + r.next().toFloat() * (W - 60f)
            val yy = L.shoreY + 60f + r.next().toFloat() * (CountryLayout.SEA_H - 70f)
            if (!vis(p, yy - 10f, yy + 10f)) continue
            if (i % 3 == 0) p.ellipse(xx, yy, 3.2f, 1.6f, Color.WHITE, 0.7f)
            else p.arcLine(xx, yy, 11f, 205f, 335f, 2.6f, Color.WHITE, 0.55f, 8)
        }
    }

    // ---------- the road ----------
    private fun road(p: Painter, L: CountryLayout) {
        val th = L.th
        val n = L.trailX.size
        for (pass in 0..1) {
            val rad = if (pass == 0) 15.5f else 11.5f
            val c = if (pass == 0) th.pathEdge else th.path
            val a = if (pass == 0) 0.8f else 0.97f
            for (i in 0 until n) {
                val x = L.trailX[i]; val y = L.trailY[i]
                if (y > L.shore(x) - 4f || L.onBridge[i]) continue
                if (vis(p, y - 20f, y + 20f)) p.circle(x, y, rad, c, a)
            }
        }
        for (b in L.bridges) bridge(p, L, b)
    }

    private fun bridge(p: Painter, L: CountryLayout, b: Bridge) {
        if (!vis(p, b.y - b.len, b.y + b.len)) return
        val stone = L.th.river?.stone == true
        val nx = -b.ty; val ny = b.tx
        val planks = (b.len / 8f).toInt()
        val deckA = if (stone) Color.valueOf("#dcd6c6") else K.WOOD
        val deckB = if (stone) Color.valueOf("#cdc6b3") else K.WOOD_L
        val edge = if (stone) Color.valueOf("#9d9786") else K.WOOD_D
        // the shadow on the water, then the deck
        p.line(b.x - b.tx * b.len / 2f + 3f, b.y - b.ty * b.len / 2f + 7f, b.x + b.tx * b.len / 2f + 3f, b.y + b.ty * b.len / 2f + 7f, 46f, K.WATER_SHADOW, 0.18f)
        for (k in 0 until planks) {
            val s = -b.len / 2f + (k + 0.5f) * (b.len / planks)
            val cx = b.x + b.tx * s; val cy = b.y + b.ty * s
            p.line(cx + nx * 21f, cy + ny * 21f + 2.5f, cx - nx * 21f, cy - ny * 21f + 2.5f, 9.5f, edge)
            p.line(cx + nx * 21f, cy + ny * 21f, cx - nx * 21f, cy - ny * 21f, 8.4f, if (k % 2 == 0) deckA else deckB)
        }
        // the rails and their posts
        for (sg in intArrayOf(-1, 1)) {
            val ax = b.x - b.tx * b.len / 2f + nx * 22f * sg; val ay = b.y - b.ty * b.len / 2f + ny * 22f * sg
            val bx = b.x + b.tx * b.len / 2f + nx * 22f * sg; val by = b.y + b.ty * b.len / 2f + ny * 22f * sg
            p.line(ax, ay - 12f, bx, by - 12f, if (stone) 6f else 3.4f, edge)
            if (stone) p.line(ax, ay - 14f, bx, by - 14f, 3f, Color.valueOf("#ebe6d8"))
            var k = 0
            while (k <= planks) {
                val s = -b.len / 2f + k * (b.len / planks)
                val px = b.x + b.tx * s + nx * 22f * sg; val py = b.y + b.ty * s + ny * 22f * sg
                p.line(px, py, px, py - 14f, if (stone) 6f else 4f, edge)
                p.circle(px, py - 15f, if (stone) 4.6f else 4f, if (stone) Color.valueOf("#e3dece") else K.WOOD)
                k += 4
            }
        }
    }

    private fun pier(p: Painter, L: CountryLayout) {
        val x = L.nodes[0][0]; val y = L.nodes[0][1]
        if (!vis(p, y - 40f, y + 260f)) return
        p.ellipse(x, y + 110f, 120f, 34f, K.WATER_SHADOW, 0.12f)
        for (i in 0..8) {
            val yy = y + 30f + i * 20f
            p.rect(x - 46f, yy + 2f, 92f, 17f, K.WOOD_D)
            p.rect(x - 46f, yy, 92f, 16f, if (i % 2 == 0) K.WOOD else K.WOOD_L)
        }
        for (s in intArrayOf(-1, 1)) for (i in 0..3) {
            p.rect(x + s * 50f - 4f, y + 40f + i * 40f - 8f, 8f, 26f, K.WOOD_D)
            p.circle(x + s * 50f, y + 40f + i * 40f - 8f, 5f, K.WOOD)
        }
        p.ellipse(x, y + 214f, 56f, 9f, Color.WHITE, 0.4f)
        // a small boat tied at its side
        val bx = x + 92f; val by = y + 150f
        p.ellipse(bx, by + 9f, 34f, 6f, Color.WHITE, 0.45f)
        p.quad(bx - 26f, by - 4f, bx + 26f, by - 4f, bx + 17f, by + 9f, bx - 17f, by + 9f, K.WOOD_L, K.WOOD_L, K.WOOD_D, K.WOOD_D)
        p.rect(bx - 26f, by - 6f, 52f, 4f, K.CREAM)
        p.line(bx - 20f, by - 3f, x + 50f, y + 144f, 2f, K.WOOD_D, 0.8f)
    }

    // ---------- trees, houses, landmarks: far ones first ----------
    private fun objects(p: Painter, L: CountryLayout) {
        class Item(val y: Float, val draw: () -> Unit)
        val items = ArrayList<Item>()
        for (pr in L.props) {
            if (!vis(p, pr.y - 140f, pr.y + 20f)) continue
            items.add(Item(pr.y) { Props.draw(p, pr.kind, pr.x, pr.y, pr.s, pr.seed) })
        }
        for (lm in L.landmarks + L.topLandmark) {
            if (!vis(p, lm.top - 10f, lm.bottom + 10f)) continue
            val stage = L.ruins[lm.kind]
            items.add(Item(lm.y) {
                if (stage == null) Landmarks.draw(p, lm.kind, lm.x, lm.y, lm.s)
                else {
                    Landmarks.draw(FadedPainter(p, 0.85f - 0.27f * stage), lm.kind, lm.x, lm.y, lm.s)
                    scaffold(p, lm, stage)
                }
            })
        }
        items.sortBy { it.y }
        for (it in items) it.draw()
    }
}
