package com.pugroups.charara

import com.pugroups.charara.logic.Notch
import com.pugroups.charara.logic.Heritage
import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Preferences
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.pugroups.charara.logic.Campaign
import com.pugroups.charara.logic.CoinRules
import com.pugroups.charara.logic.GameData
import com.pugroups.charara.logic.HeartRules
import com.pugroups.charara.logic.Level
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Json
import com.pugroups.charara.logic.LevelType
import com.pugroups.charara.logic.PartyBank
import com.pugroups.charara.logic.PartyRules
import com.pugroups.charara.logic.PartyStamp
import com.pugroups.charara.logic.RaceCatalog
import com.pugroups.charara.logic.Season
import com.pugroups.charara.logic.Store

/** A full-screen page of the game. */
interface Screen {
    fun show() {}
    fun hide() {}
    fun draw(ui: Ui, dt: Float)
    /** The system back button; true when handled. */
    fun back(): Boolean = false
}

/** The game: owns the data, the save, the sounds and the current screen. Kotlin twin of the web version's AL.App. */
class CharaApp(private val shots: ShotPlan? = null, val platform: Platform = Platform()) : ApplicationAdapter() {
    lateinit var ui: Ui
    lateinit var sfx: Sfx
    lateinit var data: GameData
    lateinit var campaign: Campaign
    lateinit var store: Store
    private lateinit var prefs: Preferences

    private var logoTex: Texture? = null
    private var logoTried = false

    /** The app's logo (the same picture as the launcher icon), loaded when first wanted. */
    val logo: Texture?
        get() {
            if (!logoTried) {
                logoTried = true
                logoTex = try {
                    Texture(Gdx.files.internal("art/logo.png"), Pixmap.Format.RGBA8888, true).also {
                        it.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
                    }
                } catch (e: Exception) { null }
            }
            return logoTex
        }

    var screen: Screen? = null
        private set
    var modal: Modal? = null
        private set
    private var toastText = ""
    private var toastLeft = 0f
    private var shotRunner: ShotRunner? = null
    /** True in the screenshot runs, where nothing may pop up by itself. */
    internal val scripted: Boolean get() = shots != null

    /** The pictures of the maps (kept in textures while they are in use). */
    internal val mapCaches = MapCaches()
    /** The country whose map was shown last (-1 before the first time), and whether a new country has just opened. */
    var mapCountry = -1
    var mapNewCountry = false

    /** The clock of the friends challenge: the real time, or in the screenshot runs a quick clock that counts frames. */
    private var shotMs = 1_000_000L
    fun nowMs(): Long = if (shots != null) shotMs else System.currentTimeMillis()

    // ---------- the friends challenge: who I am, the rules I used last, the questions ----------
    private var bank: PartyBank? = null

    fun partyBank(): PartyBank {
        var b = bank
        if (b == null) {
            b = try { PartyBank.parse(Gdx.files.internal("data/party.json").readString("UTF-8")) } catch (e: Exception) { PartyBank.EMPTY }
            bank = b
        }
        return b
    }

    fun partyStamp(): String = PartyStamp.of(partyBank(), RaceCatalog.of(data))

    fun partyName(): String {
        val n = prefs.getString("pname", "")
        if (n.isNotEmpty()) return n
        val d = PartyNames.PRESETS[(System.nanoTime() % PartyNames.PRESETS.size).toInt().let { if (it < 0) -it else it }]
        return d
    }

    fun setPartyName(n: String) {
        prefs.putString("pname", n.trim().take(14))
        prefs.flush()
    }

    fun partyRules(): PartyRules {
        val t = prefs.getString("prules", "")
        if (t.isNotEmpty()) try { return PartyRules.fromJ(J(Json.parse(t))) } catch (e: Exception) { }
        return PartyRules()
    }

    fun savePartyRules(r: PartyRules) {
        prefs.putString("prules", Json.write(r.toMap()))
        prefs.flush()
    }

    fun goParty() = go(PartyMenuScreen(this))

    override fun create() {
        ui = Ui()
        ui.create()
        ui.onBack = { back() }
        sfx = Sfx()
        sfx.preload()
        data = GameData.load { Gdx.files.internal("data/$it.json").readString("UTF-8") }
        campaign = Campaign(data.levels)
        prefs = Gdx.app.getPreferences("qasr.v1")
        store = restored(prefs.getString("store", null))
        notch = Notch.valid(prefs.getInteger("notch", Notch.AUTO))
        sfx.muted = store.mute
        if (Heritage.refundPalaces(store)) save()
        platform.heartReminder(0L)
        goMap()
        if (shots != null) shotRunner = ShotRunner(this, shots)
    }

    override fun resize(width: Int, height: Int) {
        if (width > 0 && height > 0) ui.resize(width, height, notchPx())
    }

    // ---------- the camera strip ----------
    /** See [Notch]. */
    var notch = Notch.AUTO
        private set

    fun setNotch(mode: Int) {
        notch = Notch.valid(mode)
        prefs.putInteger("notch", notch)
        prefs.flush()
        fitNotch()
    }

    fun stepNotch(by: Int) = setNotch(Notch.step(notch, by, Gdx.graphics.safeInsetTop, Gdx.graphics.height))

    private fun notchPx(): Int = Notch.inset(notch, Gdx.graphics.safeInsetTop, Gdx.graphics.height)

    /** Some phones tell where the camera is only after the first frames, so this is asked on every frame. */
    private fun fitNotch() {
        val px = notchPx()
        if (px != ui.inset && Gdx.graphics.width > 0 && Gdx.graphics.height > 0) ui.resize(Gdx.graphics.width, Gdx.graphics.height, px)
    }

    override fun render() {
        fitNotch()
        val dt = if (shots != null) 1f / 30f else minOf(Gdx.graphics.deltaTime, 0.05f)
        if (shots != null) shotMs += 132L
        if (::sfx.isInitialized) sfx.pump()
        ui.begin(dt)
        try {
            drawFrame(dt)
            later?.let { later = null; it() }
        } catch (e: Exception) {
            frameFailed(e)
        }
        ui.end()
        shotRunner?.frame()
    }

    /** Done when the frame is drawn: a game tells that it is won while it is being drawn, and must not be thrown away before it is through. */
    private var later: (() -> Unit)? = null

    private fun drawFrame(dt: Float) {
        val m = modal
        ui.enabled = m == null
        // a level does not go on behind its lesson
        screen?.draw(ui, if (m is HowModal) 0f else dt)
        if (m != null) {
            ui.enabled = true
            ui.scrim()
            m.draw(this, ui, dt)
        }
        drawToast(dt)
    }

    private var failRun = 0
    private var failMs = 0L

    /**
     * A mistake while drawing one frame must not close the game on a phone: it is written down, shown, and the player is taken
     * one page back. If the page we land on fails as well, right away and again, the error is let through, since going on would
     * only freeze the game. The screenshot runs let every error through so that the build sees it.
     */
    private fun frameFailed(e: Exception) {
        if (shots != null) throw e
        val now = System.currentTimeMillis()
        failRun = if (now - failMs < 2000L) failRun + 1 else 1
        failMs = now
        try { Gdx.app.error("charara", "a frame failed", e) } catch (x: Exception) { }
        try { Gdx.files.local("crash.txt").writeString(e.stackTraceToString().take(4000), false) } catch (x: Exception) { }
        if (failRun >= 3) throw e
        val note = e.javaClass.simpleName + (e.message?.let { ": " + it.take(70) } ?: "")
        if (modal != null) closeModal()
        else if (screen !is MapScreen) goMap()
        toast("حدث عطل: $note", 6f)
    }

    // ---------- saving ----------
    /** The attic level keeps its own saved game (found things, gears, lock), apart from the campaign store. */
    fun loadAttic(): String? = prefs.getString("attic", null)
    fun saveAttic(json: String?) {
        if (json == null) prefs.remove("attic") else prefs.putString("attic", json)
        prefs.flush()
    }

    fun restartLevel(i: Int) {
        if (data.levels.getOrNull(i)?.type == LevelType.ATTIC) saveAttic(null)
        (screen as? PlayScreen)?.forget()
        store.keep(data.levels[i].id, emptyMap())
        save()
        startLevel(i)
    }

    fun save() {
        store.mute = sfx.muted
        prefs.putString("store", store.toJson())
        prefs.flush()
    }

    override fun pause() {
        if (!::store.isInitialized) return
        (screen as? PlayScreen)?.keep()
        save()
        if (!scripted) platform.heartReminder(store.nextHeartMs(System.currentTimeMillis()))
    }

    /** The graphics may have been lost while the game was away: the map pictures are drawn again when they are next needed. */
    override fun resume() { platform.heartReminder(0L); mapCaches.invalidate(); if (::sfx.isInitialized) sfx.reload() }

    /** Replaces the progress with a saved copy (checked by the caller). */
    fun restoreBackup(text: String) {
        store = restored(text)
        Heritage.refundPalaces(store)
        sfx.muted = store.mute
        save()
        goMap()
    }

    fun setMuted(m: Boolean) { sfx.muted = m; save() }

    // ---------- navigation ----------
    fun go(s: Screen) {
        if ((screen as? PlayScreen)?.keep() == true) save()
        screen?.hide()
        modal = null
        freeRun = null
        toastLeft = 0f
        screen = s
        s.show()
    }

    /** The welcome card is shown once per run, to a player who has not played yet. */
    var welcomed = false
    fun goMap() {
        go(MapScreen(this))
        // the hall of games opens when the journey is done
        if (campaign.current(store) < 0 && !scripted && store.seen.add("games")) { save(); openModal(GamesOpenModal()) }
    }

    /** Every game at any level: for a player who has finished the journey, and always in a build made for trying the game out. */
    val hallOpen: Boolean get() = trial || campaign.current(store) < 0
    /** The level that is being played from the hall of games; nothing is won or lost there. */
    var freeRun: Pair<LevelType, Int>? = null
        private set
    fun startFree(t: LevelType, k: Int) {
        val l = data.levels.filter { it.type == t }.getOrNull(k) ?: return
        if (!hallOpen) return
        dailyRun = false; seasonRun = null
        go(PlayScreen(this, -1, Challenge(Level("C", l.ch, l.type, l.ref, l.name)) { a -> makeGameView(a, l, data)!! }))
        freeRun = t to k
    }
    fun goAlbum() = go(AlbumScreen(this, maxOf(0, mapCountry)))

    fun playCurrent() {
        val i = campaign.current(store)
        if (i < 0) goMap() else startLevel(i)
    }

    fun startLevel(i: Int) {
        if (data.levels.getOrNull(i) == null || !campaign.unlocked(store, i)) return
        if (store.heartCount(System.currentTimeMillis()) <= 0) { openModal(HeartsModal("نفدت قلوبك", i)); return }
        mapCountry = data.levels[i].ch
        go(PlayScreen(this, i))
    }

    // ---------- the heart challenge ----------
    fun startChallenge(seed: Int = (System.currentTimeMillis() / 1000L).toInt()) {
        if (!store.useChallenge(System.currentTimeMillis())) return   // both plays are used: they come back one by one
        dailyRun = false
        seasonRun = null
        save()
        go(PlayScreen(this, -1, Challenges.make(this, seed)))
    }

    /** True while the running challenge is the daily puzzle (coins, no hearts, as many tries as needed). */
    private var dailyRun = false

    fun startDailyPuzzle() {
        val day = localDay()
        if (store.puzzleSolved(day)) return
        dailyRun = true
        seasonRun = null
        go(PlayScreen(this, -1, Challenges.make(this, day * 31 + 7)))
    }

    // ---------- the seasons ----------
    /** A season to look at outside its days: in trial builds and screenshot runs only. */
    private var peek = -1
    val season: Season? get() = if (peek < 0) (if (scripted) null else Season.at(localDay()))
        else Season.Kind.values()[peek].let { Season(it, 0, localDay() - it.levels + 1, it.levels) }

    fun peekSeason() { if (trial || scripted) { peek = if (peek + 1 >= Season.Kind.values().size) -1 else peek + 1 } }

    private var seasonRun: Pair<Season, Int>? = null

    fun startSeason(s: Season, k: Int) {
        if (k >= s.open(localDay())) return
        dailyRun = false
        seasonRun = s to k
        go(PlayScreen(this, -1, SeasonLevels.make(this, s, k)))
    }

    fun challengeWon(note: String?) { later = { challengeWonNow(note) } }
    private fun challengeWonNow(note: String?) {
        freeRun?.let { (t, k) ->
            sfx.win()
            go(GamesScreen(this))
            openModal(GameModal(t, k + 1, "أحسنت!"))
            return
        }
        seasonRun?.let { (s, k) ->
            val stars = store.winSeason(s, k)
            save()
            sfx.win()
            goMap()
            openModal(SeasonModal(s))
            toast(if (stars == 0) "أحسنت! أخذتَ مكافأة هذه المرحلة من قبل." else "أحسنت! ربحت " + (if (stars == 1) "نجمة" else "$stars نجوم") + " و" + coinsAr(Season.COINS) + ".", 3.4f)
            return
        }
        if (dailyRun) {
            val n = store.solvePuzzle(localDay())
            save()
            sfx.win()
            goMap()
            toast("حللتَ لغز اليوم! ربحتَ " + coinsAr(n) + ".", 4f)
            return
        }
        store.gainHearts(HeartRules.CHALLENGE_REWARD, System.currentTimeMillis())
        save()
        sfx.win()
        sfx.heart()
        openModal(ChallengeModal(true, note ?: ""))
    }

    fun challengeLost(note: String?) { later = { challengeLostNow(note) } }
    private fun challengeLostNow(note: String?) {
        sfx.lose()
        freeRun?.let { (t, k) -> go(GamesScreen(this)); openModal(GameModal(t, k, note ?: "حاول مرة أخرى.")); return }
        seasonRun?.let { (s, _) -> goMap(); openModal(SeasonModal(s)); toast("لم تنجح هذه المرة، ولم تخسر قلبًا. حاول مجددًا.", 3.4f); return }
        if (dailyRun) {
            goMap()
            toast("لم تنجح هذه المرة، حاول مجددًا من المكافأة اليومية.", 4f)
            return
        }
        openModal(ChallengeModal(false, note ?: ""))
    }

    private fun lesson(): List<MenuItem> {
        val p = screen as? PlayScreen ?: return emptyList()
        return listOf(MenuItem("كيف ألعب؟", "help", "#2f86d6") { openModal(HowModal(p.level.type)) })
    }

    fun challengeMenu() {
        freeRun?.let { (t, k) -> openModal(MenuModal("صالة الألعاب", { go(GamesScreen(this)) }, "إعادة المرحلة", { startFree(t, k) }, false, lesson())); return }
        val run = seasonRun
        if (run != null) { openModal(MenuModal("العودة إلى الخريطة", { goMap() }, "إعادة المرحلة", { startSeason(run.first, run.second) }, false, lesson())); return }
        openModal(MenuModal("العودة إلى الخريطة", { goMap() }, if (dailyRun) "إعادة لغز اليوم" else "تحدٍّ جديد", { if (dailyRun) startDailyPuzzle() else startChallenge() }, false, lesson()))
    }

    fun back() {
        val m = modal
        if (m != null) { m.back(this); return }
        val s = screen
        if (s != null && s.back()) return
        if (s !is MapScreen) goMap()
    }

    // ---------- modal and toast ----------
    fun openModal(m: Modal) { modal = m }
    fun closeModal() { modal = null }

    fun toast(text: String, sec: Float = 2.6f) { toastText = text; toastLeft = sec }


    private fun drawToast(dt: Float) {
        if (toastLeft <= 0f) return
        toastLeft -= dt
        val a = (toastLeft / 0.3f).coerceIn(0f, 1f)
        val lines = ui.wrap(toastText, 26f, 560f, Fonts.MED)
        val hh = lines.size * 38f + 28f
        var ww = 0f
        for (l in lines) ww = maxOf(ww, ui.textW(l, 26f, Fonts.MED))
        ww += 44f
        val x = (Ui.DW - ww) / 2f
        val y = 124f
        ui.card(x, y, ww, hh, 22f, Pal.hex("#140c07"), Pal.GOLD2, 2f, a)
        for ((i, l) in lines.withIndex()) ui.text(l, Ui.DW / 2f, y + 14f + 19f + i * 38f, 26f, Pal.INK, Al.C, Fonts.MED, a)
    }

    // ---------- finishing a level ----------
    fun finish(i: Int, stars: Int, note: String?) {
        val lv = data.levels[i]
        val best0 = store.stars(lv.id)
        val r = store.record(lv.id, stars)
        val coinGain = CoinRules.reward(stars)
        store.gainCoins(coinGain)
        save()
        val next = if (i + 1 < data.levels.size) i + 1 else -1
        val last = next < 0
        val newRoom = !last && data.levels[next].ch != lv.ch
        if (newRoom) { mapCountry = data.levels[next].ch; mapNewCountry = true }
        val extra = when {
            last -> "أنهيتَ كل المراحل. يمكنك إعادة أي مرحلة لتكسب نجومًا أكثر."
            r.gain > 0 && Heritage.sites.any { Heritage.canBuy(store, it) } -> "نجومك تكفي لترميم معلم أو كشف قصة على الخرائط."
            else -> ""
        }
        sfx.win()
        openModal(ResultModal(i, next, stars, r.gain, maxOf(best0, stars), note ?: "", extra, coinGain))
    }

    fun failed(i: Int, note: String?) {
        store.loseHeart(System.currentTimeMillis())
        save()
        sfx.lose()
        sfx.heartLose()
        openModal(FailModal(i, note ?: "حاول مرة أخرى، ستنجح.", store.kept.containsKey(data.levels[i].id)))
    }

    /** The menu of a level in progress; `keeps` says that its progress is kept. When `givesUp`, leaving or restarting costs a heart, and the menu says so. */
    fun pauseMenu(i: Int, givesUp: Boolean = false, keeps: Boolean = false) {
        fun leave(then: () -> Unit) {
            if (givesUp) {
                store.loseHeart(System.currentTimeMillis())
                store.stat(data.levels[i].id).left++
                save()
                sfx.heartLose()
            }
            then()
            if (givesUp) toast("خسرتَ قلبًا لأنك تركتَ المرحلة قبل أن تنتهي.", 2.6f)
        }
        val hearts = store.heartCount(System.currentTimeMillis())
        val warn = if (givesUp) "إن تركتَ هذه المرحلة الآن تخسر قلبًا (عندك $hearts)" + (if (keeps) "، ويبقى تقدّمك فيها محفوظًا." else ".") else null
        openModal(MenuModal("العودة إلى الخريطة", { leave { goMap() } }, "إعادة المرحلة من البداية", { leave { restartLevel(i) } }, extras = lesson(), warn = warn, confirmExit = givesUp))
    }

    /** Whether the menu offers to open every level: only in trial builds, never in a release. */
    var trial = platform.trial

    /** A saved game. In a release every level is locked again even if a trial build had opened them all; stars and finished levels stay. */
    private fun restored(text: String?): Store = Store.restore(text).also { if (!trial) it.openAll = false }

    fun homeMenu() {
        openModal(MenuModal(null, null, "مسح كل التقدّم والبدء من جديد", {
            store = Store()
            sfx.muted = false
            save()
            goMap()
        }, true, listOfNotNull(
            MenuItem("تحدّي الأصدقاء", "podium", "#2f86d6") { goParty() },
            MenuItem("المكافأة اليومية", "gift", "#d6586f") { openModal(DailyModal()) },
            MenuItem("عجلة الحظ", "wheel", "#c98a1c") { openModal(WheelModal()) },
            MenuItem("القلوب وتحدّي القلب", "heart", "#d94a5e") { openModal(HeartsModal("قلوبك")) },
            MenuItem("ألبوم المعالم", "book", "#8a6a2a") { goAlbum() },
            if (!hallOpen) null else MenuItem("صالة الألعاب", "play", "#8b4fd0") { go(GamesScreen(this)) },
            MenuItem("الإحصاءات", "podium", "#4f6fc0") { go(StatsScreen(this)) },
            MenuItem("النسخ الاحتياطي", "save", "#3a9d78") { openModal(BackupModal()) },
            MenuItem("نوتش الكاميرا", "notch", "#5a7d8c") { openModal(NotchModal()) },
            if (!trial) null else MenuItem("معاينة المناسبات", "gift", "#c0662a") {
                peekSeason()
                goMap()
                toast(season?.let { "معاينة: " + it.kind.title } ?: "انتهت المعاينة.")
            },
            if (!trial) null else MenuItem(if (store.openAll) "إيقاف فتح كل المراحل" else "فتح كل المراحل للتجربة", "lock", "#7a5bc4") {
                store.openAll = !store.openAll
                save()
                goMap()
            }
        )))
    }

    fun typeLabel(t: LevelType): String = data.typeLabels[t] ?: ""

    override fun dispose() {
        if (::store.isInitialized) save()
        screen?.hide()
        mapCaches.dispose()
        logoTex?.dispose()
        ui.dispose()
        sfx.dispose()
    }
}
