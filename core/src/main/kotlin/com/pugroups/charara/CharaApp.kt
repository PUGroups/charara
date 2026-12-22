package com.pugroups.charara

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
        store = Store.restore(prefs.getString("store", null))
        sfx.muted = store.mute
        platform.heartReminder(0L)
        goHub()
        if (shots != null) shotRunner = ShotRunner(this, shots)
    }

    override fun resize(width: Int, height: Int) {
        if (width > 0 && height > 0) ui.resize(width, height)
    }

    override fun render() {
        val dt = if (shots != null) 1f / 30f else minOf(Gdx.graphics.deltaTime, 0.05f)
        if (shots != null) shotMs += 132L
        if (::sfx.isInitialized) sfx.pump()
        ui.begin(dt)
        try {
            drawFrame(dt)
        } catch (e: Exception) {
            frameFailed(e)
        }
        ui.end()
        shotRunner?.frame()
    }

    private fun drawFrame(dt: Float) {
        val m = modal
        ui.enabled = m == null
        screen?.draw(ui, dt)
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
        else if (screen is MapScreen) goHub()
        else if (screen !is HubScreen) goMap()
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
        startLevel(i)
    }

    fun save() {
        store.mute = sfx.muted
        prefs.putString("store", store.toJson())
        prefs.flush()
    }

    override fun pause() {
        if (!::store.isInitialized) return
        save()
        if (!scripted) platform.heartReminder(store.nextHeartMs(System.currentTimeMillis()))
    }

    /** The graphics may have been lost while the game was away: the map pictures are drawn again when they are next needed. */
    override fun resume() { platform.heartReminder(0L); mapCaches.invalidate(); if (::sfx.isInitialized) sfx.reload() }

    /** Replaces the progress with a saved copy (checked by the caller). */
    fun restoreBackup(text: String) {
        store = Store.restore(text)
        sfx.muted = store.mute
        save()
        goHub()
    }

    fun setMuted(m: Boolean) { sfx.muted = m; save() }

    // ---------- navigation ----------
    fun go(s: Screen) {
        screen?.hide()
        modal = null
        toastLeft = 0f
        screen = s
        s.show()
    }

    fun goHub(bump: Boolean = false) = go(HubScreen(this, bump))
    fun goMap() = go(MapScreen(this))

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
        save()
        go(PlayScreen(this, -1, Challenges.make(this, seed)))
    }

    /** True while the running challenge is the daily puzzle (coins, no hearts, as many tries as needed). */
    private var dailyRun = false

    fun startDailyPuzzle() {
        val day = localDay()
        if (store.puzzleSolved(day)) return
        dailyRun = true
        go(PlayScreen(this, -1, Challenges.make(this, day * 31 + 7)))
    }

    fun challengeWon(note: String?) {
        if (dailyRun) {
            val n = store.solvePuzzle(localDay())
            save()
            sfx.win()
            goMap()
            toast("حللتَ لغز اليوم! ربحتَ " + n + " من العملات.", 4f)
            return
        }
        store.gainHearts(HeartRules.CHALLENGE_REWARD, System.currentTimeMillis())
        save()
        sfx.win()
        sfx.heart()
        openModal(ChallengeModal(true, note ?: ""))
    }

    fun challengeLost(note: String?) {
        sfx.lose()
        if (dailyRun) {
            goMap()
            toast("لم تنجح هذه المرة، حاول مجددًا من المكافأة اليومية.", 4f)
            return
        }
        openModal(ChallengeModal(false, note ?: ""))
    }

    fun challengeMenu() {
        openModal(MenuModal("العودة إلى الخريطة", { goMap() }, if (dailyRun) "إعادة لغز اليوم" else "تحدٍّ جديد", { if (dailyRun) startDailyPuzzle() else startChallenge() }, false))
    }

    fun back() {
        val m = modal
        if (m != null) { m.back(this); return }
        val s = screen
        if (s != null && s.back()) return
        if (s !is HubScreen) goHub()
    }

    // ---------- modal and toast ----------
    fun openModal(m: Modal) { modal = m }
    fun closeModal() { modal = null }

    fun toast(text: String, sec: Float = 2.6f) { toastText = text; toastLeft = sec }

    /** True while a toast is on screen. */
    val toasting: Boolean get() = toastLeft > 0f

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
    /** Is there something in a palace the player can buy now: a piece for an open room, or an area for sale? */
    fun affordable(): Boolean {
        val bal = store.balance()
        for (p in data.palaces) {
            val ch = data.chapterOf(p)
            if (!campaign.roomOpen(store, ch)) continue
            for (r in p.rooms) {
                val bought = store.ownsArea(p.areaKey(r))
                if (r.area && !bought) { if (r.price <= bal) return true; continue }
                if (campaign.roomOpen(store, ch, r, bought) && r.slots.any { !store.owns(it.id) && it.cost <= bal }) return true
            }
        }
        return false
    }

    /** The story rooms that are open now, as keys ("palace.room"): the difference between two calls says what a level opened. */
    fun openStoryRooms(): Set<String> {
        val out = LinkedHashSet<String>()
        for (p in data.palaces) {
            val ch = data.chapterOf(p)
            for (r in p.rooms) if (!r.area && campaign.roomOpen(store, ch, r, false)) out.add(p.areaKey(r))
        }
        return out
    }

    /** «المكتبة» في قصر الأندلس: a room named by its key. */
    fun describeRoom(key: String): String {
        for (p in data.palaces) for (r in p.rooms) if (p.areaKey(r) == key) return "«" + r.name + "» في " + p.name
        return "غرفة جديدة"
    }

    fun finish(i: Int, stars: Int, note: String?) {
        val lv = data.levels[i]
        val best0 = store.stars(lv.id)
        val before = openStoryRooms()
        val r = store.record(lv.id, stars)
        val coinGain = CoinRules.reward(stars)
        store.gainCoins(coinGain)
        save()
        val next = if (i + 1 < data.levels.size) i + 1 else -1
        val last = next < 0
        val newRoom = !last && data.levels[next].ch != lv.ch
        if (newRoom) { mapCountry = data.levels[next].ch; mapNewCountry = true }
        val fresh = openStoryRooms().firstOrNull { it !in before }
        val extra = when {
            newRoom && fresh != null -> "فُتح قصر جديد! وفيه " + describeRoom(fresh) + "."
            fresh != null -> "فُتحت " + describeRoom(fresh) + "."
            r.gain > 0 && affordable() -> "رصيدك " + store.balance() + " ★ يكفي لتجهيز شيء جديد في القصر."
            last -> "أنهيتَ كل المراحل. يمكنك إعادة أي مرحلة لتكسب نجومًا أكثر."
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
        openModal(FailModal(i, note ?: "حاول مرة أخرى، ستنجح."))
    }

    /** The menu of a level in progress. When `givesUp`, leaving or restarting costs a heart, and the menu says so. */
    fun pauseMenu(i: Int, givesUp: Boolean = false) {
        fun leave(then: () -> Unit) {
            if (givesUp) {
                store.loseHeart(System.currentTimeMillis())
                save()
                sfx.heartLose()
            }
            then()
            if (givesUp) toast("خسرتَ قلبًا لأنك تركتَ المرحلة قبل أن تنتهي.", 2.6f)
        }
        val hearts = store.heartCount(System.currentTimeMillis())
        val warn = if (givesUp) "إن تركتَ هذه المرحلة الآن تخسر قلبًا (عندك $hearts)." else null
        openModal(MenuModal("العودة إلى الخريطة", { leave { goMap() } }, "إعادة المرحلة من البداية", { leave { restartLevel(i) } }, warn = warn, confirmExit = givesUp))
    }

    fun homeMenu() {
        openModal(MenuModal(null, null, "مسح كل التقدّم والبدء من جديد", {
            store = Store()
            sfx.muted = false
            save()
            goHub()
        }, true, listOf<Pair<String, () -> Unit>>(
            "تحدّي الأصدقاء" to { goParty() },
            "المكافأة اليومية" to { openModal(DailyModal()) },
            "عجلة الحظ" to { openModal(WheelModal()) },
            "النسخ الاحتياطي" to { openModal(BackupModal()) },
            "القلوب وتحدّي القلب" to { openModal(HeartsModal("قلوبك")) },
            (if (store.openAll) "إيقاف فتح كل المراحل" else "فتح كل المراحل للتجربة") to {
                store.openAll = !store.openAll
                save()
                goHub()
            }
        )))
    }

    fun typeLabel(t: LevelType): String = data.typeLabels[t] ?: ""

    fun levelLabel(lv: Level): String = typeLabel(lv.type)

    override fun dispose() {
        if (::store.isInitialized) save()
        screen?.hide()
        mapCaches.dispose()
        logoTex?.dispose()
        ui.dispose()
        sfx.dispose()
    }
}
