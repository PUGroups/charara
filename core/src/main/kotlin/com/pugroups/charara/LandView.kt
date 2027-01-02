package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Land
import com.pugroups.charara.logic.LandGame
import com.pugroups.charara.logic.Trail
import kotlin.math.abs
import kotlin.math.sin

/** Where the game of a country is drawn: units of its own, x to the right and y up, with (0, 0) in the upper left corner of a board of W by H. */
internal class Stage(val ui: Ui, val s: Solid, val x0: Float, val u: Float, val base: Matrix4) {
    fun at(x: Float, y: Float, z: Float = 0f): Matrix4 = Matrix4(base).translate(x, -y, z)
    /** Where a point of the board is on the screen. */
    fun on(x: Float, y: Float, z: Float = 0f) = s.project(x0 + x * u, y * u, z * u)
    fun label(text: String, x: Float, y: Float, z: Float, size: Float, c: Color = Pal.WHITE, dark: Color? = Pal.hex("#1c1410")) { val q = on(x, y, z); if (dark != null) ui.text(text, q.x + 1.5f, q.y + 2f, size * u, dark, Al.C, Fonts.BOLD, 0.6f); ui.text(text, q.x, q.y, size * u, c, Al.C, Fonts.BOLD) }
}

/** What all the games of single countries share: moves, hints, the end, the bar below. A game draws itself in [scene] and says what a touch means. */
internal abstract class LandView(protected val api: GameApi, protected val land: Land) : GameView() {
    protected var game = LandGame(land)
    private val trail = Trail()
    protected var t = 0f
    private var hints = 0
    protected var over = false
    private var finishAt = -1f
    protected var wonAt = -1f
    /** The state before the last move, when that was made, and which it was. */
    protected var prev: IntArray = game.s
    protected var movedAt = -9f
    protected var last = -1
    protected var badAt = -9f
    protected var badMove = -1
    protected var hint = -1
    private var hintAt = -9f
    protected val bits = Bits()
    protected var sel = -1
    protected val s get() = game.s

    abstract val W: Float
    abstract val H: Float
    open val tilt = 20f
    open val high = 0.5f
    open val pickZ = 0f
    /** Room above the board, for what is written there. */
    open val head = 0f
    open val sky = "#3a5068" to "#141c28"
    /** How long a move takes to be seen. */
    open val pace = 0.3f
    abstract val tip: String
    abstract fun state(): String
    abstract val done: String
    abstract fun scene(g: Stage, dt: Float)
    open fun tap(x: Float, y: Float) {}
    open fun press(x: Float, y: Float) {}
    open fun drag(x: Float, y: Float) {}
    /** The values that can be chosen below the board. */
    open fun choices(): List<Int> = emptyList()
    open fun choice(ui: Ui, v: Int, x: Float, y: Float, size: Float) { ui.text("$v", x, y, size * 0.62f, Pal.WHITE, Al.C, Fonts.BOLD) }
    open fun chosen(v: Int) { sel = if (sel == v) -1 else v; api.sfx.tick() }
    /** A hint for a puzzle of thinking is given at once, the others show the next move. */
    private val sets get() = land.strikes

    init { api.title(api.level.name); api.enableHint(true) }

    /** 0 to 1 while the last move is shown. */
    protected fun going(sec: Float = pace): Float { val k = ((t - movedAt) / sec).coerceIn(0f, 1f); return k * k * (3f - 2f * k) }
    protected fun hinted(m: Int) = hint == m && t - hintAt < 6f
    protected fun pulse() = 0.3f + 0.25f * sin(t * 8f)
    protected fun make(m: Int, sound: () -> Unit = { api.sfx.snap() }): Boolean {
        if (over) return false
        val was = game.s
        when (game.play(m)) {
            1 -> { prev = was; movedAt = t; last = m; hint = -1; sound(); trail.add(game.keep()); end(); return true }
            -1 -> { badAt = t; badMove = m; api.sfx.jam(); trail.add(game.keep()); end() }
            else -> api.sfx.miss()
        }
        return false
    }
    private fun end() { if (game.won) { over = true; wonAt = t + pace; finishAt = t + pace + 2f; api.sfx.win() } else if (game.lost) { over = true; finishAt = t + 1.4f } }
    private fun restart() { game = LandGame(land); prev = game.s; trail.clear(); over = false; finishAt = -1f; wonAt = -1f; movedAt = -9f; hint = -1; sel = -1; fresh(); api.sfx.swap() }
    open fun fresh() {}
    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) { game.resume(j); prev = game.s; hints = j["hn"].int; trail.add(game.keep()); fresh() }
    override fun hint(): Boolean {
        if (over) return false
        val m = game.rest()?.firstOrNull() ?: run { api.toast("لا طريق من هنا. ابدأ من جديد."); return false }
        hints++
        if (sets) { sel = -1; make(m) { api.sfx.chime() } } else { hint = m; hintAt = t; api.sfx.chime() }
        return true
    }
    override fun demo(stage: Int) { if (stage == 0) hint() else { val r = game.rest() ?: return; for (m in if (stage == 1) r.take((r.size + 1) / 2) else r) make(m) } }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (game.won) { val spare = game.left.toFloat() / maxOf(1, land.budget - (if (land.strikes) 0 else land.way.size)); api.win(if (hints == 0 && spare >= (if (land.strikes) 1f else 0.5f)) 3 else if (hints <= 1 && game.left > 0) 2 else 1, done) }
            else api.lose(if (land.strikes) "كثرت الأخطاء." else "انتهت الحركات.")
        }
        api.pill((if (land.strikes) "المحاولات " else "الحركات ") + maxOf(0, game.left))
        val pick = choices()
        val barH = 108f; val pal = if (pick.isEmpty()) 0f else 104f
        val areaH = ui.h - barH - pal - top
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex(sky.first), Pal.hex(sky.second))
        val u = minOf(690f / W, areaH * 0.98f / (H + head))
        val so = ui.solid
        val x0 = Ui.DW / 2f - W * u / 2f
        so.board(-ui.ox, top, ui.w, areaH, x0, -head * u, x0 + W * u, H * u, tilt, high * u)
        val g = Stage(ui, so, x0, u, Matrix4().translate(x0, 0f, 0f).scale(u, u, u))
        val p = ui.ptr
        if (ui.enabled && !over) {
            val f = so.pick(p.x, p.y, pickZ * u); val x = (f.x - x0) / u; val y = f.y / u
            if (p.y > top && p.y < top + areaH) { if (p.pressed) press(x, y); if (p.down) drag(x, y) }
            if (p.tap && p.tapY > top && p.tapY < top + areaH) { val q = so.pick(p.tapX, p.tapY, pickZ * u); tap((q.x - x0) / u, q.y / u) }
        }
        scene(g, dt)
        bits.draw(ui, dt)
        if (wonAt in 0f..t && t - wonAt < 1.5f && (t * 9f).toInt() != ((t - dt) * 9f).toInt()) bits.burst(Ui.DW / 2f + sin(t * 31f) * 250f, top + areaH * (0.4f + 0.2f * sin(t * 17f)), if ((t * 9f).toInt() % 2 == 0) Pal.GOLD else Pal.hex("#39d07a"), 9, 260f, 8f)
        val yy = ui.h - barH
        if (pick.isNotEmpty()) {
            ui.rect(-ui.ox, yy - pal, ui.w, pal, Pal.hex("#1d140e"))
            val w = minOf(104f, 700f / pick.size)
            for ((i, v) in pick.withIndex()) { val x = Ui.DW / 2f + ((pick.size - 1) / 2f - i) * w; val on = sel == v
                ui.rrect(x - w / 2f + 4f, yy - pal + 10f, w - 8f, pal - 20f, 16f, if (on) Pal.GOLD else Pal.hex("#4a3422")); ui.rrect(x - w / 2f + 7f, yy - pal + 13f, w - 14f, pal - 26f, 13f, if (on) Pal.hex("#8a5a1e") else Pal.hex("#33241a"))
                choice(ui, v, x, yy - pal / 2f, minOf(w, pal - 20f) * 0.9f)
                if (!over && ui.tapped(x - w / 2f, yy - pal, w, pal)) chosen(v) }
        }
        ui.rect(-ui.ox, yy, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, yy, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, yy + 14f, 200f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text(state(), 696f, yy + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        val q = minOf(23f, 23f * 450f / maxOf(1f, ui.textW(tip, 23f, Fonts.MED))); ui.text(tip, 696f, yy + 74f, q, Pal.MUTED, Al.R, Fonts.MED)
    }

    // ---------- the shapes ----------
    private val all = ArrayList<Mesh>()
    protected fun Geo.keep(): Mesh = mesh().also { all.add(it) }
    override fun dispose() { for (x in all) x.dispose(); all.clear() }
    protected fun c(s: String): Color = Pal.hex(s)
    protected fun lerp(a: Float, b: Float, k: Float) = a + (b - a) * k
    protected fun near(a: Float, b: Float, r: Float) = abs(a - b) < r
}
