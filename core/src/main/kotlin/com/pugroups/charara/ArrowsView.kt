package com.pugroups.charara

import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.ArrowBoard
import com.pugroups.charara.logic.ArrowGen
import com.pugroups.charara.logic.ArrowsCfg
import com.pugroups.charara.logic.ArrowsGame
import com.pugroups.charara.logic.Dirs
import kotlin.math.sin

/**
 * The arrow maze: tap an arrow and it slides out in the direction of its head, if nothing stands in the way. A blocked arrow
 * costs a heart (three in all).
 */
class ArrowsView(private val api: GameApi, private val cfg: ArrowsCfg) : GameView() {
    private var game = fresh()
    private val pp = UiPainter(api.ui)
    private var t = 0f
    private val sliding = HashMap<Int, Float>()      // arrow id -> pixels slid so far
    private val speed = HashMap<Int, Float>()
    private val bumpAt = HashMap<Int, Float>()
    private val blockerAt = HashMap<Int, Float>()
    private var heartLostAt = -10f
    private var hintId = -1
    private var hintAt = -10f
    private var over = false
    private var finishAt = -1f
    private var lost = false

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun fresh(): ArrowsGame = ArrowsGame(ArrowGen.make(cfg.w, cfg.h, cfg.seed, cfg.fill, cfg.minLen, cfg.maxLen))

    private fun restart() {
        game = fresh()
        sliding.clear(); speed.clear(); bumpAt.clear(); blockerAt.clear()
        hintId = -1; over = false; finishAt = -1f; lost = false
        api.sfx.swap()
    }

    private fun nearest(g: ArrowsArt.Geo, x: Float, y: Float): Int {
        var best = -1
        var bd = maxOf(g.cs * 0.56f, 30f)
        for (a in game.board.arrows) {
            if (game.board.isGone(a.id) || sliding.containsKey(a.id)) continue
            for (i in 0 until a.cells.size - 1) {
                val d = Kit.segDist(x, y, g.px(a.cells[i]), g.py(a.cells[i]), g.px(a.cells[i + 1]), g.py(a.cells[i + 1]))
                if (d < bd) { bd = d; best = a.id }
            }
            val hx = g.px(a.head); val hy = g.py(a.head)
            val d = Kit.segDist(x, y, hx, hy, hx + Dirs.DC[a.dir] * g.cs * 0.42f, hy + Dirs.DR[a.dir] * g.cs * 0.42f)
            if (d < bd) { bd = d; best = a.id }
        }
        return best
    }

    private fun tapArrow(id: Int) {
        if (over || id < 0) return
        when (val r = game.tap(id)) {
            is ArrowsGame.Tap.Out -> {
                sliding[r.id] = 0f
                speed[r.id] = 0f
                hintId = -1
                api.sfx.swap()
                if (game.won) { over = true; finishAt = t + 1.1f; api.sfx.win() }
            }
            is ArrowsGame.Tap.Blocked -> {
                bumpAt[r.id] = t
                if (r.by >= 0) blockerAt[r.by] = t
                heartLostAt = t
                api.sfx.jam()
                if (game.lost) { over = true; lost = true; finishAt = t + 1.2f }
            }
            else -> {}
        }
    }

    override fun keep(lost: Boolean): Kept {
        val out = BooleanArray(game.board.arrows.size) { game.board.isGone(it) }
        return if (game.won || (out.none { it } && game.mistakes == 0)) emptyMap()
        else mapOf("g" to Keep.bits(out), "l" to if (lost) game.maxHearts else game.hearts, "w" to game.mistakes)
    }
    override fun resume(j: J) = game.resume(j["g"].str, j["l"].int, j["w"].int)

    override fun hint(): Boolean {
        if (over) return false
        val id = game.board.hint()
        if (id < 0) { api.toast("لا سهم حرّ الآن."); return false }
        hintId = id; hintAt = t
        api.sfx.chime()
        return true
    }

    override fun demo(stage: Int) {
        if (stage == 0) hint()
        else {
            val b = game.board
            val blocked = b.arrows.firstOrNull { !b.isGone(it.id) && b.blocker(it.id) >= 0 }
            if (blocked != null) tapArrow(blocked.id)
            val free = b.freeIds().firstOrNull()
            if (free != null) tapArrow(free)
        }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (lost) api.lose("نفدت القلوب الثلاثة قبل أن تُخرج كل الأسهم.")
            else api.win(game.stars(), "أخرجتَ كل الأسهم" + (if (game.mistakes > 0) " بعد " + game.mistakes + " محاولة خاطئة." else " دون خطأ."))
        }
        api.pill("المتبقي " + game.board.left)
        val barH = 112f
        val areaTop = top + 84f
        val areaH = ui.h - areaTop - barH - 16f
        val g = ArrowsArt.Geo(cfg.w, cfg.h, areaTop, areaH)

        // status: instruction on the left, hearts on the right
        ui.text("المس سهمًا ليخرج في اتجاه رأسه", 22f, top + 40f, 24f, Pal.MUTED, Al.L, Fonts.MED)
        for (i in 0 until game.maxHearts) {
            val x = 696f - 24f - i * 58f
            val full = i < game.hearts
            Kit.heart(pp, x, top + 40f, 44f, if (full) Pal.hex("#e8505b") else Pal.hex("#4a3a28"))
            if (!full && i == game.hearts) {
                val u = ((t - heartLostAt) / 0.55f).coerceIn(0f, 1f)
                if (u < 1f) Kit.heart(pp, x, top + 40f, 44f * (1f + 0.9f * u), Pal.hex("#e8505b"), 1f - u)
            }
        }

        if (ui.ptr.tap && !over && ui.enabled) tapArrow(nearest(g, ui.ptr.tapX, ui.ptr.tapY))
        if (hintId >= 0 && (t - hintAt > 4f || game.board.isGone(hintId))) hintId = -1

        ArrowsArt.board(pp, g)
        val colorOf = { id: Int ->
            // one that ran against another stays red until it is out: its way is not clear yet
            if (id in bumpAt) ArrowsArt.RED else ArrowsArt.INK
        }
        // arrows lying still (the bumping ones shake)
        for (a in game.board.arrows) {
            if (game.board.isGone(a.id) || sliding.containsKey(a.id)) continue
            val b = bumpAt[a.id]
            val nudge = if (b != null && t - b < 0.45f) sin(minOf(1f, (t - b) / 0.45f) * 9.4248f) * g.cs * 0.3f * (1f - (t - b) / 0.45f) else 0f
            val hk = blockerAt[a.id]
            val halo = if (a.id == hintId) Pal.GOLD else if (hk != null && t - hk < 0.9f) ArrowsArt.ORANGE else null
            val ha = if (a.id == hintId) 0.35f + 0.3f * sin(t * 8f) else if (hk != null) (1f - (t - hk) / 0.9f).coerceIn(0f, 1f) * 0.6f else 0f
            ArrowsArt.draw(pp, g, a, 0f, colorOf(a.id), 1f, nudge, halo, ha)
        }
        // arrows on their way out
        val it = sliding.keys.toList()
        for (id in it) {
            val a = game.board.arrows[id]
            val sp = (speed[id] ?: 0f) + dt * 3400f
            speed[id] = minOf(sp, 1500f)
            val s = (sliding[id] ?: 0f) + speed[id]!! * dt
            sliding[id] = s
            // the way out: the lane in front of the head to the edge, then a body length more
            val laneLen = game.board.lane(a).size * g.cs + g.cs * 0.5f
            val total = laneLen + (a.cells.size) * g.cs + g.cs
            if (s > total) { sliding.remove(id); speed.remove(id); continue }
            val fade = if (s > laneLen) (1f - (s - laneLen) / (total - laneLen)).coerceIn(0f, 1f) else 1f
            ArrowsArt.draw(pp, g, a, s, mix(ArrowsArt.INK, ArrowsArt.BLUE, minOf(1f, s / (g.cs * 1.5f))), fade)
        }

        // bottom bar
        val by = ui.h - barH
        ui.rect(-ui.ox, by - 8f, ui.w, barH + 8f, Pal.PANEL)
        ui.rect(-ui.ox, by - 8f, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("المحاولات الخاطئة " + game.mistakes, 696f, by + 54f, 26f, Pal.MUTED, Al.R, Fonts.MED)
    }
}
