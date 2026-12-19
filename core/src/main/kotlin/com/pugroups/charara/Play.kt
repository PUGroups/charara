package com.pugroups.charara

import com.pugroups.charara.logic.LevelType

/** What a game may ask of the screen that hosts it. */
class GameApi(val app: CharaApp, private val play: PlayScreen) {
    val ui get() = app.ui
    val sfx get() = app.sfx
    val data get() = app.data
    val level get() = play.level

    fun win(stars: Int, note: String?) { if (play.alive) app.finish(play.index, stars, note) }
    fun lose(note: String?) { if (play.alive) app.failed(play.index, note) }
    fun toast(msg: String, sec: Float = 2.6f) { if (play.alive) app.toast(msg, sec) }
    fun title(t: String) { play.title = t }
    fun pill(t: String) { play.pill = t }
    fun enableHint(on: Boolean) { play.hintOn = on }
    fun exit() = app.goMap()
}

/** One kind of level. Draws itself below the header and handles its own taps. */
abstract class GameView {
    /** Draws and updates; `top` is the y where the header ends. */
    abstract fun draw(ui: Ui, dt: Float, top: Float)
    open fun hint() {}
    /** Seconds until the hint button works again (0 when ready). */
    open fun hintLeft(): Int = 0
    open fun dispose() {}
    /** Back key / back button: return true when the game used it (a sheet was closed, say). */
    open fun onBack(): Boolean = false
    /** Screenshot runs only: makes one scripted move (stage 0, 1, ...) so that the animations and states can be captured. */
    open fun demo(stage: Int) {}
}

/** The header (back, title, hint, sound) and the running game. */
class PlayScreen(private val app: CharaApp, val index: Int) : Screen {
    val level = app.data.levels[index]
    var title = level.name
    var pill = ""
    var hintOn = false
    var alive = true
    private var game: GameView? = null

    override fun show() {
        val api = GameApi(app, this)
        game = when (level.type) {
            LevelType.HIDDEN -> HiddenView(api, app.data.hidden[level.ref])
            LevelType.MATCH3 -> MatchView(api, app.data.match[level.ref])
            LevelType.WORDS -> WordsView(api, app.data.words[level.ref])
            LevelType.RIDDLE -> QuizView(api, app.data.quiz[level.ref])
            LevelType.ATTIC -> AtticView(api, app.data.attic)
            else -> null
        }
    }

    override fun hide() {
        alive = false
        game?.dispose()
        game = null
    }

    override fun back(): Boolean { if (game?.onBack() != true) app.pauseMenu(index); return true }

    fun demo(stage: Int) { game?.demo(stage) }

    override fun draw(ui: Ui, dt: Float) {
        val g = game
        if (g != null) g.draw(ui, dt, HEADER_H)
        else {
            ui.text("هذه المرحلة غير متاحة بعد.", Ui.DW / 2f, ui.h / 2f, 30f, Pal.MUTED, Al.C)
        }
        drawHeader(ui, g)
    }

    private fun drawHeader(ui: Ui, g: GameView?) {
        ui.rect(-ui.ox, 0f, ui.w, HEADER_H, Pal.PANEL)
        ui.rect(-ui.ox, HEADER_H - 2f, ui.w, 2f, Pal.LINE)
        var x = Ui.DW - 14f - 64f
        if (ui.iconButton("back", x, 16f)) back()
        x -= 18f
        ui.text(title, x, HEADER_H / 2f, 38f, Pal.GOLD, Al.R)
        // left side: sound, hint
        var lx = 14f
        val muted = app.sfx.muted
        if (ui.iconButton(if (muted) "mute" else "sound", lx, 16f)) { app.setMuted(!muted) }
        lx += 64f + 12f
        if (hintOn) {
            val left = g?.hintLeft() ?: 0
            val cool = left > 0
            if (ui.iconButton("hint", lx, 16f, 64f, if (cool) Pal.MUTED else Pal.GOLD)) { if (!cool) g?.hint() else app.sfx.miss() }
            if (cool) {
                ui.circle(lx + 8f, 16f + 56f, 17f, Pal.RED)
                ui.text(left.toString(), lx + 8f, 16f + 56f, 20f, Pal.WHITE, Al.C)
            }
            lx += 64f + 12f
        }
        if (pill.isNotEmpty()) {
            val tw = ui.textW(pill, 24f, Fonts.MED) + 30f
            val px = maxOf(lx, x - ui.textW(title, 38f) - 20f - tw)
            ui.rrect(px, 26f, tw, 44f, 22f, Pal.hex("#3a2a1c"))
            ui.text(pill, px + tw / 2f, 48f, 24f, Pal.INK, Al.C, Fonts.MED)
        }
    }

    companion object { const val HEADER_H = 96f }
}
