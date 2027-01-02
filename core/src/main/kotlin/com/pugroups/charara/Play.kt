package com.pugroups.charara

import com.pugroups.charara.logic.Trail
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.BandCfg
import com.pugroups.charara.logic.BusCfg
import com.pugroups.charara.logic.CanalCfg
import com.pugroups.charara.logic.CogCfg
import com.pugroups.charara.logic.FloorCfg
import com.pugroups.charara.logic.PortCfg
import com.pugroups.charara.logic.HeapCfg
import com.pugroups.charara.logic.TiltCfg
import com.pugroups.charara.logic.BridgeCfg
import com.pugroups.charara.logic.ShadeCfg
import com.pugroups.charara.logic.PotCfg
import com.pugroups.charara.logic.SandCfg
import com.pugroups.charara.logic.TowerCfg
import com.pugroups.charara.logic.LockCfg
import com.pugroups.charara.logic.LoomCfg
import com.pugroups.charara.logic.GoodsCfg
import com.pugroups.charara.logic.LightCfg
import com.pugroups.charara.logic.CubeCfg
import com.pugroups.charara.logic.CoinRules
import com.pugroups.charara.logic.GameData
import com.pugroups.charara.logic.Level
import com.pugroups.charara.logic.LevelType
import com.pugroups.charara.logic.PathCfg
import com.pugroups.charara.logic.RopeCfg
import com.pugroups.charara.logic.TileCfg
import com.pugroups.charara.logic.WoolCfg
import com.pugroups.charara.logic.PlankCfg
import com.pugroups.charara.logic.RingCfg

/** A number of coins as it is said: "عملة واحدة", "عملتان", "10 عملات", "12 عملة". */
internal fun coinsAr(n: Int): String = when {
    n == 1 -> "عملة واحدة"
    n == 2 -> "عملتان"
    n in 3..10 -> "$n عملات"
    else -> "$n عملة"
}

/** Where a game runs: the campaign's play screen, the heart challenge, or a race of the friends challenge. */
interface GameHost {
    val level: Level
    val alive: Boolean
    fun onWin(stars: Int, note: String?)
    fun onLose(note: String?)
    fun changeTitle(t: String)
    fun changePill(t: String)
    fun changeHint(on: Boolean)
    /** What one hint costs here, in coins (0: they are free). */
    val hintPrice: Int
    /** What one more place costs here (0: a race, where nothing is bought). */
    val placePrice: Int get() = 0
    /** A hint has just been paid for. */
    fun spentCoins(n: Int) {}
    /** A hint was given, or something was bought: for the statistics. */
    fun count(hint: Boolean) {}
}

/** What a game may ask of the screen that hosts it. */
class GameApi(val app: CharaApp, private val host: GameHost) {
    val ui get() = app.ui
    val sfx get() = app.sfx
    val data get() = app.data
    val level get() = host.level

    fun win(stars: Int, note: String?) { if (host.alive) host.onWin(stars, note) }
    fun lose(note: String?) { if (host.alive) host.onLose(note) }
    fun toast(msg: String, sec: Float = 2.6f) { if (host.alive) app.toast(msg, sec) }
    fun title(t: String) { host.changeTitle(t) }
    fun pill(t: String) { host.changePill(t) }
    fun enableHint(on: Boolean) { host.changeHint(on) }

    /**
     * Gives a hint for coins. `give` makes the hint and says whether it did; hints that have nothing to show cost nothing. With
     * fewer coins than the price nothing is given, and the player is told what a hint costs and how to get coins.
     */
    /** Pays `price` coins for something the game gives (a power): nothing is taken when `give` says no or the coins are short. */
    fun payFor(price: Int, what: String, give: () -> Boolean): Boolean {
        if (!host.alive) return false
        val st = app.store
        if (st.coins < price) {
            app.toast(what + " يكلّف " + coinsAr(price) + " وعندك " + st.coins + ". اكسب عملات بالفوز في المراحل.", 3.2f)
            app.sfx.miss()
            return false
        }
        if (!give()) return false
        if (st.payCoins(price)) { host.count(false); app.save(); host.spentCoins(price) }
        return true
    }

    val placePrice get() = host.placePrice

    /** A closed place was tapped: asks before the coins are spent. `what` is "مكان", "وتد" or "ثقب". */
    fun offerPlace(what: String, open: () -> Unit) {
        if (!host.alive || placePrice <= 0) return
        app.sfx.tick()
        app.openModal(OfferModal("$what إضافي", "يبقى مفتوحًا حتى نهاية هذه المحاولة. يمكنك الفوز بدونه.", "افتح $what" + "ًا", "place", placePrice, "لا، شكرًا",
            { payFor(placePrice, "$what إضافي") { open(); app.sfx.chime(); true } }, {}))
    }

    /**
     * The places have run out. `more` is how many more would save the level (0: none would). When the player can pay for them they are
     * offered and `open` is called for each; otherwise, or when they are refused, the level is lost.
     */
    fun ranOut(more: Int, what: String, two: String, note: String, open: () -> Unit) {
        if (!host.alive) return
        val price = more * placePrice
        if (price <= 0) { lose(note); return }
        if (app.store.coins < price) { lose(note + " كان " + (if (more == 1) "$what إضافي" else "$two إضافيان") + " بـ" + coinsAr(price) + " سينقذك."); return }
        app.sfx.jam()
        app.openModal(OfferModal("ضاقت عليك!", note + " " + (if (more == 1) "افتح $what" + "ًا إضافيًا وأكمل من حيث أنت." else "افتح " + two.dropLast(2) + "ين إضافيين وأكمل من حيث أنت."),
            "افتح وأكمل", "place", price, "أنهِ المحاولة", { payFor(price, "الإنقاذ") { repeat(more) { open() }; app.sfx.chime(); true } }, { lose(note) }))
    }

    fun payHint(give: () -> Boolean): Boolean {
        if (!host.alive) return false
        val price = host.hintPrice
        val st = app.store
        if (price > 0 && st.coins < price) {
            app.toast("التلميح يكلّف " + coinsAr(price) + " وعندك " + st.coins + ". اكسب عملات بالفوز في المراحل.", 3.2f)
            app.sfx.miss()
            return false
        }
        if (!give()) return false
        host.count(true)
        if (price > 0 && st.payCoins(price)) {
            app.save()
            host.spentCoins(price)
        }
        return true
    }
    fun exit() = app.goMap()
}

/** Makes the game for a level (a board of the campaign, or the one a race has chosen). Null when the kind has no game. */
internal fun makeGameView(api: GameApi, level: Level, d: GameData): GameView? = when (level.type) {
    LevelType.HIDDEN -> HiddenView(api, d.hidden[level.ref])
    LevelType.MATCH3 -> MatchView(api, d.match[level.ref])
    LevelType.WORDS -> WordsView(api, d.words[level.ref])
    LevelType.RIDDLE -> QuizView(api, d.quiz[level.ref])
    LevelType.ATTIC -> AtticView(api, d.attic)
    LevelType.WATER -> StackView(api, d.puzzles.water[level.ref], false)
    LevelType.NUTS -> StackView(api, d.puzzles.nuts[level.ref], true)
    LevelType.RECTS -> RectsView(api, d.puzzles.rects[level.ref])
    LevelType.ARROWS -> ArrowsView(api, d.puzzles.arrows[level.ref])
    LevelType.BLOCKS -> BlocksView(api, d.puzzles.blocks[level.ref])
    LevelType.PICS -> PicsView(api, d.puzzles.pics[level.ref])
    LevelType.PROVERB -> ProverbView(api, d.puzzles.proverbs[level.ref])
    LevelType.TRIVIA -> TriviaView(api, d.trivia[level.ref])
    LevelType.BUS -> BusView(api, BusCfg.of(level.ref))
    LevelType.RINGS -> RingsView(api, RingCfg.of(level.ref))
    LevelType.PLANKS -> PlanksView(api, PlankCfg.of(level.ref))
    LevelType.PATH -> PathView(api, PathCfg.of(level.ref))
    LevelType.ROPES -> RopesView(api, RopeCfg.of(level.ref))
    LevelType.BANDS -> BandsView(api, BandCfg.of(level.ref))
    LevelType.CUBES -> CubesView(api, CubeCfg.of(level.ref))
    LevelType.WOOL -> WoolView(api, WoolCfg.of(level.ref))
    LevelType.TILES -> TilesView(api, TileCfg.of(level.ref))
    LevelType.GOODS -> GoodsView(api, GoodsCfg.of(level.ref))
    LevelType.LIGHT -> LightView(api, LightCfg.of(level.ref))
    LevelType.CANAL -> CanalView(api, CanalCfg.of(level.ref))
    LevelType.LOOM -> LoomView(api, LoomCfg.of(level.ref))
    LevelType.LOCK -> LockView(api, LockCfg.of(level.ref))
    LevelType.COGS -> CogsView(api, CogCfg.of(level.ref))
    LevelType.FLOOR -> FloorView(api, FloorCfg.of(level.ref))
    LevelType.POT -> PotView(api, PotCfg.of(level.ref))
    LevelType.TOWER -> TowerView(api, TowerCfg.of(level.ref))
    LevelType.SAND -> SandView(api, SandCfg.of(level.ref))
    LevelType.PORT -> PortView(api, PortCfg.of(level.ref))
    LevelType.HEAP -> HeapView(api, HeapCfg.of(level.ref))
    LevelType.TILT -> TiltView(api, TiltCfg.of(level.ref))
    LevelType.BRIDGE -> BridgeView(api, BridgeCfg.of(level.ref))
    LevelType.SHADE -> ShadeView(api, ShadeCfg.of(level.ref))
    else -> LandHow.of(level.type).let { i -> i.live?.invoke(api, level.ref, 100 * (level.ref + 1)) ?: i.view(api, com.pugroups.charara.logic.Lands.of(level.type, level.ref)) }
}

/** One kind of level. Draws itself below the header and handles its own taps. */
abstract class GameView {
    /** Draws and updates; `top` is the y where the header ends. */
    abstract fun draw(ui: Ui, dt: Float, top: Float)
    /** Gives a hint; true when one was given (that is what the player pays for). */
    open fun hint(): Boolean = false
    /** Seconds until the hint button works again (0 when ready). */
    open fun hintLeft(): Int = 0
    /**
     * What to go on from when the level is opened again: empty when nothing was done, null when this kind keeps nothing (few moves,
     * or a clock). With `lost` the level was just lost: the state must be one that can still be won. Bought places are not kept.
     */
    open fun keep(lost: Boolean): Kept? = null
    /** Goes on from what [keep] gave. Throws when it does not fit; the level then starts anew. */
    open fun resume(j: J) {}
    /** For the games with places: a state out of the trail, and how many hints were used. */
    protected fun from(trail: Trail, lost: Boolean, hints: Int, good: (Kept) -> Boolean): Kept {
        val k = if (lost) trail.best(good) else trail.last()
        return if (k.isEmpty() || (k["d"] == 0 && hints == 0)) emptyMap() else k + ("hn" to hints)
    }
    open fun dispose() {}
    /** Back key / back button: return true when the game used it (a sheet was closed, say). */
    open fun onBack(): Boolean = false
    /** Screenshot runs only: makes one scripted move (stage 0, 1, ...) so that the animations and states can be captured. */
    open fun demo(stage: Int) {}
}

/** The header (back, title, hint, sound) and the running game. */
class PlayScreen(private val app: CharaApp, val index: Int, val challenge: Challenge? = null) : Screen, GameHost {
    override val level = challenge?.level ?: app.data.levels[index]
    var title = level.name
    /** The number of this level in its country, and where that is ("المغرب · 12 من 83"). */
    private val number = if (challenge == null) index - app.data.levelsOf(level.ch).first + 1 else 0
    private val place = if (challenge == null) app.data.countries[level.ch].name + " · " + number + " من " + app.data.levelsOf(level.ch).count() else ""
    var pill = ""
    var hintOn = false
    override var alive = true
    private var game: GameView? = null
    private var api: GameApi? = null
    /** Seconds left of the little note that shows the coins after a hint was paid for, and what it cost. */
    private var spentT = 0f
    private var spentN = 0
    /** Seconds since the level opened (for the banner that announces it). */
    private var introT = 0f
    /** The player has touched the level itself (not the header). */
    private var touched = false

    /** The level is over (or starts anew), so there is nothing more to keep. */
    private var ended = false

    override fun onWin(stars: Int, note: String?) {
        if (challenge != null) { app.challengeWon(note); return }
        app.store.stat(level.id).won++
        forget()
        app.finish(index, stars, note)
    }
    override fun onLose(note: String?) {
        if (challenge != null) { app.challengeLost(note); return }
        app.store.stat(level.id).lost++
        keep(true)
        ended = true
        app.failed(index, note)
    }

    // ---------- how the level went ----------
    private var played = 0f
    override fun count(hint: Boolean) { if (challenge == null) app.store.stat(level.id).let { if (hint) it.hints++ else it.bought++ } }
    private fun clockIn() {
        if (challenge != null || played < 1f) return
        app.store.stat(level.id).secs += played.toInt()
        played -= played.toInt()
    }

    fun forget() { clockIn(); ended = true; if (challenge == null) app.store.keep(level.id, emptyMap()) }

    /** Keeps the progress in this level for the next time it is opened. False when this kind of level keeps none. */
    fun keep(lost: Boolean = false): Boolean {
        if (!ended) clockIn()
        if (challenge != null || ended) return false
        val k = try { game?.keep(lost) } catch (e: Exception) { null } ?: return false
        app.store.keep(level.id, if (k.isEmpty()) k else k + ("mk" to Keep.mark(level, app.data)))
        return true
    }
    override fun changeTitle(t: String) { title = t }
    override fun changePill(t: String) { pill = t }
    override fun changeHint(on: Boolean) { hintOn = on }
    override val hintPrice: Int get() = if (app.freeRun != null) 0 else CoinRules.HINT
    override val placePrice: Int get() = CoinRules.PLACE
    override fun spentCoins(n: Int) { spentT = 2.6f; spentN = n }

    override fun show() {
        makeGame()
        // the lesson comes by itself once for each kind, and not to those who have won such a level
        val t = level.type
        if (app.scripted || t == LevelType.ATTIC || t.key in app.store.seen) return
        app.store.seen.add(t.key)
        if (app.data.levels.none { it.type == t && app.store.done(it.id) }) app.openModal(HowModal(t))
    }

    private fun makeGame() {
        val a = GameApi(app, this)
        api = a
        if (challenge != null) { game = challenge.make(a); return }
        game = makeGameView(a, level, app.data)
        val k = app.store.kept[level.id] ?: return
        val g = game ?: return
        try {
            val j = J(k)
            require(j["mk"].int == Keep.mark(level, app.data)) { "another board" }
            g.resume(j)
            a.toast("أكملتَ من حيث توقفت.", 2.4f)
        } catch (e: Exception) {
            // it was kept on a board that has changed since: the level starts anew
            app.store.keep(level.id, emptyMap())
            g.dispose()
            game = makeGameView(a, level, app.data)
        }
    }

    override fun hide() {
        alive = false
        game?.dispose()
        game = null
    }

    /**
     * Leaving now would be giving the level up: it was touched and has been open for a while. That costs a heart in every kind of
     * level, as in Matchington, so hearts matter also in the levels that cannot be lost. The attic keeps its own saved game and
     * the heart challenge is optional, so neither counts.
     */
    private fun givesUp(): Boolean = challenge == null && level.type != LevelType.ATTIC && touched && introT > GIVE_UP_SEC

    override fun back(): Boolean {
        if (game?.onBack() != true) { if (challenge != null) app.challengeMenu() else app.pauseMenu(index, givesUp(), keep()) }
        return true
    }

    fun demo(stage: Int) { game?.demo(stage) }

    /** Screenshot runs only: what the header's hint button does. */
    fun demoPay() { api?.payHint { game?.hint() == true } }

    override fun draw(ui: Ui, dt: Float) {
        val g = game
        if (g != null) g.draw(ui, dt, HEADER_H)
        else {
            ui.text("هذه المرحلة غير متاحة بعد.", Ui.DW / 2f, ui.h / 2f, 30f, Pal.MUTED, Al.C)
        }
        drawHeader(ui, g)
        drawSpent(ui, dt)
        if (!touched && ui.enabled && ui.ptr.down && ui.ptr.downY > HEADER_H) {
            touched = true
            if (challenge == null) app.store.stat(level.id).tries++
        }
        if (touched && ui.enabled && !ended) played += dt
        introT += dt
        // the attic opens with its own story card, so the band would only cover it
        if (introT < INTRO_SEC && level.type != LevelType.ATTIC) banner(ui)
    }

    /** The yellow band that slides across the screen when a level opens: its number in a round badge, and what kind of level it is. */
    private fun banner(ui: Ui) {
        val t = introT
        val inT = (t / 0.28f).coerceIn(0f, 1f)
        val outT = ((t - (INTRO_SEC - 0.3f)) / 0.3f).coerceIn(0f, 1f)
        val dx = (1f - Ease.outCubic(inT)) * Ui.DW + Ease.inOutCubic(outT) * -Ui.DW
        val a = 1f - outT * 0.5f
        val h = 132f
        val cy = ui.h * 0.40f
        val y = cy - h / 2f
        ui.rect(-ui.ox + dx, y - 5f, ui.w, h + 10f, Pal.hex("#8a5a0d"), a)
        ui.gradV(-ui.ox + dx, y, ui.w, h, Pal.hex("#ffe27a"), Pal.hex("#f4b520"), a)
        ui.rect(-ui.ox + dx, y + h - 16f, ui.w, 16f, Pal.hex("#e6a010"), 0.45f * a)
        val bx = Ui.DW / 2f + dx
        ui.circle(bx, y + 4f, 52f, Pal.BLACK, 0.22f * a)
        ui.circle(bx, y, 50f, Pal.hex("#8a5a0d"), a)
        ui.circle(bx, y, 45f, Pal.hex("#fff6d6"), a)
        ui.circle(bx, y, 38f, Pal.hex("#f4b520"), a)
        val free = app.freeRun
        if (free != null) ui.text((free.second + 1).toString(), bx, y, 44f, Pal.WHITE, Al.C, Fonts.BOLD, a)
        else if (challenge != null) Kit.heart(UiPainter(ui), bx, y - 2f, 44f, Pal.WHITE, a)
        else ui.text(number.toString(), bx, y, 44f, Pal.WHITE, Al.C, Fonts.BOLD, a)
        ui.text(app.typeLabel(level.type), bx, y + 84f, 46f, Pal.hex("#4a2c0f"), Al.C, Fonts.BOLD, a)
    }

    private fun drawHeader(ui: Ui, g: GameView?) {
        ui.rect(-ui.ox, 0f, ui.w, HEADER_H, Pal.PANEL)
        ui.rect(-ui.ox, HEADER_H - 2f, ui.w, 2f, Pal.LINE)
        var x = Ui.DW - 14f - 64f
        if (ui.iconButton("back", x, 16f)) back()
        x -= 18f
        // left side: sound, report a problem, hint
        var lx = 14f
        val muted = app.sfx.muted
        if (ui.iconButton(if (muted) "mute" else "sound", lx, 20f, 56f)) { app.setMuted(!muted) }
        lx += 56f + 8f
        if (ui.iconButton("flag", lx, 20f, 56f, Pal.hex("#ff9a8a"))) { app.sfx.tick(); app.openModal(ReportModal(level, place)) }
        lx += 56f + 10f
        if (hintOn) {
            val left = g?.hintLeft() ?: 0
            val cool = left > 0
            val price = hintPrice
            val poor = price > 0 && app.store.coins < price
            if (ui.iconButton("hint", lx, 16f, 64f, if (cool || poor) Pal.MUTED else Pal.GOLD)) {
                if (cool) app.sfx.miss() else api?.payHint { g?.hint() == true }
            }
            if (cool) {
                ui.circle(lx + 8f, 16f + 56f, 17f, Pal.RED)
                ui.text(left.toString(), lx + 8f, 16f + 56f, 20f, Pal.WHITE, Al.C)
            } else if (price > 0) priceBadge(ui, lx + 40f, 16f + 60f, price, poor)
            lx += 64f + 12f
        }
        // the coins in hand beside the hint, and what the game counts beneath them
        val coins = app.store.coins.toString()
        val cw = ui.textW(coins, 25f) + 56f
        val pw = if (pill.isEmpty()) 0f else ui.textW(pill, 21f, Fonts.MED) + 26f
        val wide = maxOf(cw, pw)
        val cy = if (pill.isEmpty()) HEADER_H / 2f else 29f
        ui.rrect(lx, cy - 19f, wide, 38f, 19f, Pal.hex("#a8710f"))
        ui.rrect(lx + 2f, cy - 17f, wide - 4f, 34f, 17f, Pal.hex("#6f4a0a"))
        Kit.coin(UiPainter(ui), lx + wide - 20f, cy, 29f)
        ui.text(coins, lx + (wide - 38f) / 2f + 2f, cy, 25f, Pal.WHITE, Al.C)
        if (pill.isNotEmpty()) {
            ui.rrect(lx, 54f, wide, 34f, 17f, Pal.hex("#3a2a1c"))
            ui.text(pill, lx + wide / 2f, 71f, 21f, Pal.INK, Al.C, Fonts.MED)
        }
        // a long name is written smaller rather than over the rest
        val room = x - (lx + wide) - 16f
        fun fit(s: String, size: Float, w: Int) = size * minOf(1f, room / ui.textW(s, size, w))
        if (place.isEmpty()) ui.text(title, x, HEADER_H / 2f, fit(title, 38f, Fonts.BOLD), Pal.GOLD, Al.R)
        else {
            ui.text(title, x, HEADER_H * 0.36f, fit(title, 34f, Fonts.BOLD), Pal.GOLD, Al.R)
            ui.text(place, x, HEADER_H * 0.74f, fit(place, 22f, Fonts.MED), Pal.MUTED, Al.R, Fonts.MED)
        }
    }

    /** The price of a hint, in coins, on the corner of the hint button. */
    private fun priceBadge(ui: Ui, cx: Float, cy: Float, price: Int, poor: Boolean) {
        val s = price.toString()
        val w = ui.textW(s, 19f) + 40f
        val x = cx - w / 2f
        ui.rrect(x - 2f, cy - 16f, w + 4f, 32f, 16f, Pal.hex("#8a5a0d"))
        ui.rrect(x, cy - 14f, w, 28f, 14f, Pal.hex("#26180d"))
        Kit.coin(UiPainter(ui), x + 15f, cy, 22f)
        ui.text(s, x + w - 9f, cy, 19f, if (poor) Pal.hex("#ff9a8a") else Pal.WHITE, Al.R)
    }

    /** After a hint was paid for: the coins that are left, and what the hint took. */
    private fun drawSpent(ui: Ui, dt: Float) {
        if (spentT <= 0f) return
        spentT -= dt
        val a = (spentT / 0.35f).coerceIn(0f, 1f)
        val rise = 1f - (spentT / 2.6f).coerceIn(0f, 1f)
        val left = app.store.coins.toString()
        val took = "-$spentN"
        val w = ui.textW(left, 26f) + ui.textW(took, 24f) + 96f
        val x = 14f
        val y = HEADER_H + 12f - 8f * rise
        ui.card(x, y, w, 46f, 23f, Pal.hex("#140c07"), Pal.GOLD2, 2f, a)
        Kit.coin(UiPainter(ui), x + 26f, y + 23f, 30f, a)
        ui.text(left, x + 48f, y + 23f, 26f, Pal.GOLD, Al.L, Fonts.BOLD, a)
        ui.text(took, x + w - 16f, y + 23f, 24f, Pal.hex("#ff9a8a"), Al.R, Fonts.BOLD, a)
    }

    companion object {
        const val HEADER_H = 96f
        /** Seconds in a level, after the first touch, from which leaving it costs a heart. */
        const val GIVE_UP_SEC = 15f
        const val INTRO_SEC = 1.9f
    }
}
