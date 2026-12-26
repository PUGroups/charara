package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.PixmapIO
import com.badlogic.gdx.utils.BufferUtils
import com.badlogic.gdx.utils.ScreenUtils
import com.pugroups.charara.logic.HeartRules
import com.pugroups.charara.logic.Campaign
import com.pugroups.charara.logic.CoinRules
import com.pugroups.charara.logic.LevelType

/** What the CI screenshot run should capture, and where to write the PNG files. */
class ShotPlan(val dir: String)

/**
 * Drives the game through a fixed script and writes a PNG after each step. CI runs this under a virtual display with
 * software OpenGL; it is how the screens are checked without a phone. Nothing here runs in the normal game.
 */
class ShotRunner(private val app: CharaApp, private val plan: ShotPlan) {
    private class Step(val name: String, val wait: Int, val act: () -> Unit, val until: (() -> Boolean)? = null, val min: Int = 0)

    private val steps = ArrayList<Step>()
    /** Things to do on every frame whatever the screen (the friends challenge pumps its phones with it). */
    private val tickers = ArrayList<() -> Unit>()
    private var n = 0
    private var frames = 0
    private var started = false
    private var shotIndex = 0

    init {
        FileHandle(plan.dir).mkdirs()
        val d = app.data
        fun firstOf(t: LevelType) = d.levels.indexOfFirst { it.type == t }
        fun unlockTo(i: Int) { for (k in 0 until i) app.store.record(d.levels[k].id, 3) }
        fun demo(stage: Int) { (app.screen as? PlayScreen)?.demo(stage) }
        fun mapDemo(c: Int, frac: Float) { (app.screen as? MapScreen)?.demoShow(c, frac) }
        fun mapSky() { (app.screen as? MapScreen)?.demoSky() }
        step("welcome", 60) { }
        step("map_new", 60) { app.closeModal() }
        step("map", 40) { unlockTo(11); app.goMap() }
        step("map_algeria_top", 30) { mapDemo(1, 0f) }
        step("map_andalus_top", 30) { mapDemo(0, 0f) }
        step("map_andalus_bottom", 30) { mapDemo(0, 1f) }
        step("map_egypt_top", 30) { mapDemo(2, 0f) }
        step("map_egypt_bottom", 30) { mapDemo(2, 1f) }
        step("map_sham_top", 30) { mapDemo(3, 0f) }
        step("map_sham_bottom", 30) { mapDemo(3, 1f) }
        step("map_gaza_top", 30) { mapDemo(4, 0f) }
        step("map_gaza_bottom", 30) { mapDemo(4, 1f) }
        step("map_palestine_top", 30) { mapDemo(d.countries.indexOfFirst { it.id == "palestine" }, 0f) }
        step("map_palestine_bottom", 30) { mapDemo(d.countries.indexOfFirst { it.id == "palestine" }, 1f) }
        for ((id, frac) in listOf("libya" to 0f, "sudan" to 1f, "mauritania" to 0f, "lebanon" to 0f, "jordan" to 0f, "kuwait" to 0f, "bahrain" to 0f, "qatar" to 0f, "uae" to 0f,
            "oman" to 0f, "somalia" to 1f, "djibouti" to 0f, "comoros" to 0f, "saudi" to 0f))
            step("map_$id", 25) { mapDemo(d.countries.indexOfFirst { it.id == id }, frac) }
        step("menu_trial", 16) { app.goMap(); app.homeMenu() }
        step("menu_release", 16) { app.goMap(); app.trial = false; app.homeMenu(); app.trial = true }
        // the places that can be bought: closed at first, offered when they have run out, open afterwards
        for (type in listOf(LevelType.BUS, LevelType.BANDS, LevelType.WOOL, LevelType.TILES)) {
            val n = type.name.lowercase()
            step("closed_$n", 130) { app.store.coins = 65; val i = d.levels.indexOfFirst { it.type == type && it.id.startsWith("XSD") }; unlockTo(i); app.startLevel(i) }
            step("ranout_$n", 170) { (app.screen as PlayScreen).demo(2) }
            step("bought_$n", 40) { (app.modal as? OfferModal)?.demoBuy(app) }
        }
        step("closed_planks", 130) { app.closeModal(); val i = d.levels.indexOfFirst { it.type == LevelType.PLANKS && it.id.startsWith("XSD") }; unlockTo(i); app.startLevel(i) }
        step("ranout_planks", 170) { (app.screen as PlayScreen).demo(2) }
        step("bought_planks", 40) { (app.modal as? OfferModal)?.demoBuy(app) }
        step("report", 30) { app.openModal(ReportModal(d.levels[(app.screen as PlayScreen).index], "السودان · 8 من 83")) }
        step("closed_water", 130) { val i = d.levels.indexOfFirst { it.type == LevelType.WATER && it.id.startsWith("XSD") }; unlockTo(i); app.startLevel(i) }
        step("closed_nuts", 130) { val i = d.levels.indexOfFirst { it.type == LevelType.NUTS && it.id.startsWith("XSD") }; unlockTo(i); app.startLevel(i) }
        step("closed_match", 130) { val i = d.levels.indexOfFirst { it.type == LevelType.MATCH3 && it.id.startsWith("XSD") }; unlockTo(i); app.startLevel(i) }
        step("offer_place", 40) { app.openModal(OfferModal("مكان إضافي", "يبقى مفتوحًا حتى نهاية هذه المحاولة. يمكنك الفوز بدونه.", "افتح مكانًا", "place", 10, "لا، شكرًا", {}, {})) }
        step("map_sky", 16) { mapDemo(1, 0.5f); mapSky() }
        step("night_sky_top", 30) { app.closeModal(); app.goMap(); mapDemo(0, 0f) }
        step("card_restore", 20) { app.store.bonus += 60; app.openModal(HeritageModal("andalus.alhambra")) }
        step("card_mosque", 20) { app.openModal(HeritageModal("andalus.mezquita")) }
        step("restored_part", 30) { app.closeModal(); com.pugroups.charara.logic.Heritage.sites.filter { !it.mosque }.forEach { com.pugroups.charara.logic.Heritage.buy(app.store, it) }; mapDemo(0, 0f) }
        step("restored_full", 30) { com.pugroups.charara.logic.Heritage.sites.filter { !it.mosque }.forEach { s -> repeat(3) { com.pugroups.charara.logic.Heritage.buy(app.store, s) } }; mapDemo(0, 0f) }
        step("andalus_mid", 30) { mapDemo(0, 0.5f) }
        step("match", 20) { val i = firstOf(LevelType.MATCH3); unlockTo(i); app.startLevel(i) }
        step("match_move", 9) { demo(0) }
        step("match_after", 80) { }
        step("words", 20) { val i = firstOf(LevelType.WORDS); unlockTo(i); app.startLevel(i) }
        step("words_typing", 6) { demo(0) }
        step("words_found", 70) { demo(1) }
        step("riddle", 20) { val i = firstOf(LevelType.RIDDLE); unlockTo(i); app.startLevel(i) }
        step("riddle_typing", 6) { demo(0) }
        step("riddle_solved", 70) { demo(1) }
        step("attic_intro", 15) { val i = firstOf(LevelType.ATTIC); unlockTo(i); app.restartLevel(i) }
        step("attic", 20) { demo(0) }
        step("attic_found", 14) { demo(1) }
        step("attic_stage", 40) { demo(2) }
        step("attic_gears", 15) { demo(3) }
        step("attic_power", 60) { demo(4) }
        step("attic_lock", 25) { demo(5) }
        step("attic_riddle", 35) { demo(6) }
        step("attic_open", 100) { demo(7) }
        step("hidden", 40) { val i = firstOf(LevelType.HIDDEN); unlockTo(i); app.startLevel(i) }
        step("pause", 10) { app.pauseMenu(firstOf(LevelType.HIDDEN)) }
        step("pause_giveup", 10) { app.closeModal(); app.pauseMenu(firstOf(LevelType.HIDDEN), true) }
        step("result_win", 50) { app.closeModal(); app.finish(firstOf(LevelType.WORDS), 2, "وجدتَ كل الكلمات المطلوبة.") }
        step("result_room", 50) { app.closeModal(); app.finish(7, 3, null) }
        step("result_fail", 40) { app.closeModal(); app.failed(firstOf(LevelType.MATCH3), "انتهت الحركات قبل أن تبلغ الهدف.") }
        // the puzzle kinds that came later: the level opens, a hint is shown, then one scripted move
        val kinds = listOf(
            "water" to LevelType.WATER, "nuts" to LevelType.NUTS, "rects" to LevelType.RECTS, "arrows" to LevelType.ARROWS,
            "blocks" to LevelType.BLOCKS, "pics" to LevelType.PICS, "proverb" to LevelType.PROVERB, "trivia" to LevelType.TRIVIA, "bus" to LevelType.BUS, "rings" to LevelType.RINGS, "planks" to LevelType.PLANKS, "path" to LevelType.PATH, "ropes" to LevelType.ROPES,
            "bands" to LevelType.BANDS, "cubes" to LevelType.CUBES, "wool" to LevelType.WOOL, "tiles" to LevelType.TILES
        )
        for ((name, type) in kinds) {
            step(name, 20) { app.closeModal(); val i = firstOf(type); unlockTo(i); app.startLevel(i) }
            step(name + "_hint", 45) { demo(0) }
            step(name + "_move", if (type == LevelType.ARROWS) 7 else 36) { demo(1) }
            if (type == LevelType.ARROWS || type == LevelType.BLOCKS || type == LevelType.BUS || type == LevelType.RINGS || type in Campaign.LATER) step(name + "_after", 40) { }
            if (type == LevelType.TRIVIA) {
                // the next question, then a hint that crosses two wrong answers out
                step("trivia_next", 45) { demo(2) }
                step("trivia_use_hint", 40) { demo(3) }
            }
            if (type == LevelType.BLOCKS) {
                // a line of blocks completes: the first frames of its pop-ups once closed the app on a phone
                step("blocks_clear", 3) { demo(2) }
                step("blocks_clear2", 14) { }
            }
        }
        // coins: the price on the hint button, the note after paying for one, and the message when there are too few
        step("hint_paid", 20) { app.closeModal(); val i = firstOf(LevelType.WORDS); unlockTo(i); app.startLevel(i) }
        step("hint_paid2", 25) { (app.screen as? PlayScreen)?.demoPay() }
        step("hint_poor", 30) { app.store.coins = 3; (app.screen as? PlayScreen)?.demoPay() }
        step("hint_poor2", 5) { app.store.coins = CoinRules.START }
        // hearts, the lucky wheel and the heart challenge
        fun now() = System.currentTimeMillis()
        step("hearts_map", 50) { app.closeModal(); app.goMap() }
        step("hearts_modal", 30) { app.openModal(HeartsModal("قلوبك")) }
        step("wheel", 30) { app.openModal(WheelModal()) }
        step("wheel_spin", 70) { (app.modal as? WheelModal)?.demoSpin(app) }
        step("wheel_done", 110) { }
        step("no_hearts", 30) { app.closeModal(); for (k in 0 until 5) app.store.loseHeart(now()); app.startLevel(firstOf(LevelType.MATCH3)) }
        step("hearts_back", 30) { app.closeModal(); app.store.gainHearts(5, now()); app.failed(firstOf(LevelType.MATCH3), "انتهت الحركات قبل أن تبلغ الهدف.") }
        // tubes and bolts that take ten pieces (the newer countries)
        step("rings_late", 75) { app.closeModal(); val i = d.levels.indexOfFirst { it.type == LevelType.RINGS && it.ref == 18 }; if (i >= 0) { unlockTo(i); app.startLevel(i) } }
        for ((name, type) in listOf("bands_late" to LevelType.BANDS, "cubes_late" to LevelType.CUBES, "wool_late" to LevelType.WOOL, "tiles_late" to LevelType.TILES))
            step(name, 110) { val i = d.levels.indexOfFirst { it.type == type && it.ref == 15 }; if (i >= 0) { unlockTo(i); app.startLevel(i) } }
        // a saying and a picture search with the new drawings, a contest and a board of a new country
        step("saying_new", 25) { val i = d.levels.indexOfLast { it.type == LevelType.PROVERB && it.id.startsWith("XJO") }; unlockTo(i); app.startLevel(i) }
        step("pics_new", 25) { val i = d.levels.indexOfFirst { it.type == LevelType.PICS && it.id.startsWith("XLY") }; unlockTo(i); app.startLevel(i) }
        step("words_wrong", 40) { val i = d.levels.indexOfFirst { it.type == LevelType.WORDS && it.id.startsWith("XQA") }.let { if (it < 0) firstOf(LevelType.WORDS) else it }; unlockTo(i); app.startLevel(i); (app.screen as PlayScreen).demo(2) }
        step("words_lost", 100) { (app.screen as PlayScreen).demo(3) }
        // the mistakes: warned of (stage 2), then the last one (stage 3)
        for (type in listOf(LevelType.RECTS, LevelType.RINGS, LevelType.CUBES)) {
            val n = type.name.lowercase()
            step("wrong_$n", 150) { val i = d.levels.indexOfFirst { it.type == type && it.id.startsWith("XQA") }; unlockTo(i); app.startLevel(i) }
            step("wrong1_$n", 40) { (app.screen as PlayScreen).demo(2) }
            step("lost_$n", 100) { (app.screen as PlayScreen).demo(3) }
        }
        step("dead_water", 150) { app.store.coins = 65; app.store.hearts = 5; val i = d.levels.indexOfFirst { it.type == LevelType.WATER && it.id.startsWith("XQA") }; unlockTo(i); app.startLevel(i); (app.screen as PlayScreen).demo(2) }
        step("dead_water_bought", 40) { (app.modal as? OfferModal)?.demoBuy(app) }
        step("dead_nuts", 150) { val i = d.levels.indexOfFirst { it.type == LevelType.NUTS && it.id.startsWith("XSD") }; unlockTo(i); app.startLevel(i); (app.screen as PlayScreen).demo(2) }
        step("trivia_lost", 100) { val i = d.levels.indexOfFirst { it.type == LevelType.TRIVIA && it.id.startsWith("XQA") }; unlockTo(i); app.startLevel(i); repeat(2) { (app.screen as PlayScreen).demo(0) } }
        step("trivia_new", 25) { val i = d.levels.indexOfFirst { it.type == LevelType.TRIVIA && it.id.startsWith("XOM") }; unlockTo(i); app.startLevel(i) }
        step("wool_new", 60) { val i = d.levels.indexOfFirst { it.type == LevelType.WOOL && it.id.startsWith("XKW") }; unlockTo(i); app.startLevel(i) }
        step("card_story", 25) { app.goMap(); app.store.bonus += 90; app.openModal(HeritageModal("jordan.petra")) }
        step("card_story2", 25) { val s = com.pugroups.charara.logic.Heritage.site("jordan.petra")!!; repeat(3) { com.pugroups.charara.logic.Heritage.buy(app.store, s) }; app.openModal(HeritageModal("jordan.petra")) }
        step("result_new", 50) { app.closeModal(); app.finish(d.levels.indexOfFirst { it.id == "XAE20" }, 3, null) }
        step("ropes_late", 75) { val i = d.levels.indexOfFirst { it.type == LevelType.ROPES && it.ref == 12 }; if (i >= 0) { unlockTo(i); app.startLevel(i) } }
        step("planks_late", 40) { val i = d.levels.indexOfFirst { it.type == LevelType.PLANKS && it.ref == 18 }; if (i >= 0) { unlockTo(i); app.startLevel(i) } }
        // each kind is played a little, left for the map and opened again: it must look as it was left
        for (type in listOf(LevelType.WORDS, LevelType.RIDDLE, LevelType.TRIVIA, LevelType.HIDDEN, LevelType.WATER, LevelType.NUTS, LevelType.RECTS, LevelType.ARROWS, LevelType.BLOCKS,
            LevelType.PICS, LevelType.PROVERB, LevelType.BUS, LevelType.RINGS, LevelType.PLANKS, LevelType.BANDS, LevelType.CUBES, LevelType.WOOL, LevelType.TILES)) {
            fun at() = d.levels.indexOfFirst { it.type == type && it.id.startsWith("XQA") }.let { if (it < 0) firstOf(type) else it }
            step("kept_${type.key}_1", 200) { app.closeModal(); app.store.hearts = 5; unlockTo(at()); app.restartLevel(at()); (app.screen as PlayScreen).demo(1) }
            step("kept_${type.key}_2", 160) { app.goMap(); app.startLevel(at()) }
        }
        step("kept_lost", 260) { (app.screen as PlayScreen).demo(2) }
        step("kept_lost_on", 160) { app.closeModal(); app.startLevel((app.screen as PlayScreen).index) }
        step("kept_hidden_3", 200) { val i = firstOf(LevelType.HIDDEN); app.restartLevel(i); repeat(3) { (app.screen as PlayScreen).demo(4) } }
        step("kept_hidden_4", 160) { app.goMap(); app.startLevel(firstOf(LevelType.HIDDEN)) }
        step("kept_fail", 60) { (app.screen as PlayScreen).onLose("عشر لمسات خاطئة. ابحث بعينيك أولًا ثم المس.") }
        step("kept_fail_on", 160) { app.closeModal(); app.startLevel(firstOf(LevelType.HIDDEN)) }
        step("kept_menu", 10) { (app.screen as PlayScreen).let { app.pauseMenu(it.index, true, it.keep()) } }
        // the lessons, the daily road, the album, the statistics and the seasons
        for (k in listOf(LevelType.MATCH3, LevelType.PLANKS, LevelType.BUS, LevelType.WORDS)) step("how_" + k.key, 50) { app.closeModal(); app.openModal(HowModal(k)) }
        step("daily_road", 30) { app.closeModal(); app.goMap(); app.store.dailyDay = localDay() - 1; app.store.dailyStreak = 3; app.openModal(DailyModal()) }
        step("daily_taken", 30) { app.store.claimDaily(localDay(), now()) }
        step("album_part", 40) { app.closeModal(); app.store.bonus += 3000; app.mapCountry = 0; val h = com.pugroups.charara.logic.Heritage; h.of("algeria").take(4).forEach { x -> repeat(3) { h.buy(app.store, x) } }; app.mapCountry = 1; app.goAlbum() }
        step("album_full", 40) { val h = com.pugroups.charara.logic.Heritage; h.of("egypt").forEach { x -> repeat(3) { h.buy(app.store, x) } }; app.mapCountry = 2; app.goAlbum() }
        step("album_grey", 40) { app.store.own.keys.removeAll { it.startsWith("h.palestine") }; app.mapCountry = d.countries.indexOfFirst { it.id == "palestine" }; app.goAlbum() }
        step("album_card", 30) { app.openModal(HeritageModal("palestine.acre")) }
        step("stats_hard", 30) {
            app.closeModal()
            for (i in 0 until 60) app.store.stat(d.levels[i * 7].id).apply { tries += 2 + i % 5; lost += i % 4; left += i % 3; hints += i % 6; bought += i % 2; won++; secs += 40 + i * 13 }
            app.go(StatsScreen(app))
        }
        step("stats_kinds", 30) { (app.screen as StatsScreen).demoTab() }
        step("ramadan_map", 40) { app.peekSeason(); app.mapCountry = 2; app.goMap() }
        step("ramadan_levels", 30) { val s = app.season!!; for (k in 0 until 9) app.store.winSeason(s, k); app.openModal(SeasonModal(s)) }
        step("ramadan_play", 90) { app.startSeason(app.season!!, 5) }
        step("ramadan_won", 30) { app.challengeWon("") }
        step("ramadan_menu", 20) { app.startSeason(app.season!!, 2); app.challengeMenu() }
        step("fitr_map", 40) { app.peekSeason(); app.mapCountry = 1; app.goMap() }
        step("fitr_levels", 30) { app.openModal(SeasonModal(app.season!!)) }
        step("season_over", 20) { app.closeModal(); app.peekSeason(); app.peekSeason(); app.goMap() }
        step("menu_full", 20) { app.homeMenu() }
        step("notch", 12) { app.setNotch(5); app.openModal(NotchModal()) }
        step("notch_map", 12) { app.closeModal() }
        step("notch_off", 2) { app.setNotch(com.pugroups.charara.logic.Notch.AUTO) }
        step("tall_tubes", 25) { app.closeModal(); val i = d.levels.indexOfFirst { it.type == LevelType.WATER && app.data.puzzles.water.getOrNull(it.ref)?.cap == 10 }; if (i >= 0) { unlockTo(i); app.startLevel(i) } }
        step("tall_bolts", 25) { val i = d.levels.indexOfFirst { it.type == LevelType.NUTS && app.data.puzzles.nuts.getOrNull(it.ref)?.cap == 10 }; if (i >= 0) { unlockTo(i); app.startLevel(i) } }
        step("challenge_busy", 25) { app.store.chalTs[0] = now() + HeartRules.CHALLENGE_REGEN_MS; app.store.chalTs[1] = now() + HeartRules.CHALLENGE_REGEN_MS; app.openModal(HeartsModal("قلوبك")) }
        step("challenge_ready", 5) { app.closeModal(); app.store.chalTs.fill(0L) }
        step("challenge", 20) { app.closeModal(); app.startChallenge(2468) }
        step("challenge_hint", 45) { demo(0) }
        step("challenge_won", 40) { app.challengeWon("أحسنت، فككتَ اللغز.") }
        step("challenge_lost", 30) { app.closeModal(); app.challengeLost("انتهت محاولاتك.") }
        // the friends challenge: menus, then a whole game between four phones
        PartyShots(app).script(::step, ::stepWhen, tickers)
    }

    private fun step(name: String, wait: Int, act: () -> Unit) { steps.add(Step(name, wait, act)) }

    /** The picture is taken once `until` holds (after at least `min` frames), or after `max` frames at the latest. */
    private fun stepWhen(name: String, max: Int, min: Int, until: () -> Boolean, act: () -> Unit) { steps.add(Step(name, max, act, until, min)) }

    /** Called after every rendered frame. */
    fun frame() {
        for (t in tickers) try { t() } catch (e: Throwable) { Gdx.app.error("shots", "ticker failed", e) }
        if (n >= steps.size) { Gdx.app.exit(); return }
        val s = steps[n]
        if (!started) { started = true; frames = 0; try { if (!s.name.startsWith("kept")) app.store.kept.clear(); s.act() } catch (e: Throwable) { Gdx.app.error("shots", "step ${s.name} failed", e) } ; return }
        frames++
        val until = s.until
        val ready = frames >= s.wait || (until != null && frames >= s.min && (try { until() } catch (e: Throwable) { false }))
        if (ready) {
            capture(s.name)
            n++
            started = false
        }
    }

    private fun capture(name: String) {
        val w = Gdx.graphics.backBufferWidth
        val h = Gdx.graphics.backBufferHeight
        val px = ScreenUtils.getFrameBufferPixels(0, 0, w, h, true)
        var i = 3
        while (i < px.size) { px[i] = -1; i += 4 }
        val pm = Pixmap(w, h, Pixmap.Format.RGBA8888)
        BufferUtils.copy(px, 0, pm.pixels, px.size)
        shotIndex++
        PixmapIO.writePNG(FileHandle(plan.dir + "/" + String.format("%02d", shotIndex) + "_" + name + ".png"), pm)
        pm.dispose()
    }
}
