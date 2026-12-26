package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.pugroups.charara.logic.DailyRules
import com.pugroups.charara.logic.Gift
import com.pugroups.charara.logic.HeartRules
import com.pugroups.charara.logic.Rng
import com.pugroups.charara.logic.SpinResult
import com.pugroups.charara.logic.Store
import com.pugroups.charara.logic.WheelRules
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/** Minutes and seconds as "m:ss" (digits written by hand so that a phone's language cannot change them). */
internal fun clock(ms: Long): String {
    val s = ((ms + 999L) / 1000L).coerceAtLeast(0L)
    val r = s % 60
    return "" + (s / 60) + ":" + (if (r < 10) "0" else "") + r
}

/** The hearts chip and the lucky-wheel button that sit on the map. */
internal object RewardsHud {
    fun now(): Long = System.currentTimeMillis()

    fun heartsW(app: CharaApp): Float = if (app.store.heartCount(now()) < HeartRules.MAX) 178f else 116f

    fun heartsBox(app: CharaApp, x: Float, y: Float) = floatArrayOf(x, y, heartsW(app), 54f)

    fun drawHearts(app: CharaApp, ui: Ui, x: Float, y: Float) {
        val st = app.store
        val t = now()
        val n = st.heartCount(t)
        val w = heartsW(app)
        val down = ui.held(x, y, w, 54f)
        val dy = if (down) 2f else 0f
        ui.rrect(x, y + 3f + dy, w, 54f, 27f, Pal.hex("#2a0b12"), 0.6f)
        ui.rrect(x, y + dy, w, 54f, 27f, Pal.hex("#8f2a3a"))
        ui.rrect(x + 3f, y + 3f + dy, w - 6f, 48f, 24f, Pal.hex("#6b1f2e"))
        Kit.heart(UiPainter(ui), x + w - 36f, y + 25f + dy, 36f, if (n == 0) Pal.hex("#8a7778") else Pal.hex("#ff6b7d"))
        ui.text(n.toString(), x + w - 64f, y + 27f + dy, 32f, Pal.WHITE, Al.R)
        if (n < HeartRules.MAX) ui.text(clock(st.nextHeartMs(t)), x + 20f, y + 27f + dy, 26f, Pal.hex("#ffd0d6"), Al.L, Fonts.MED)
    }

    fun coinsW(app: CharaApp, ui: Ui): Float = maxOf(112f, ui.textW(app.store.coins.toString(), 32f) + 88f)

    fun coinsBox(app: CharaApp, ui: Ui, x: Float, y: Float) = floatArrayOf(x, y, coinsW(app, ui), 54f)

    /** The coins in hand: the money that hints cost. */
    fun drawCoins(app: CharaApp, ui: Ui, x: Float, y: Float) {
        val w = coinsW(app, ui)
        val down = ui.held(x, y, w, 54f)
        val dy = if (down) 2f else 0f
        ui.rrect(x, y + 3f + dy, w, 54f, 27f, Pal.hex("#2d1c05"), 0.6f)
        ui.rrect(x, y + dy, w, 54f, 27f, Pal.hex("#a8710f"))
        ui.rrect(x + 3f, y + 3f + dy, w - 6f, 48f, 24f, Pal.hex("#6f4a0a"))
        Kit.coin(UiPainter(ui), x + w - 36f, y + 27f + dy, 38f)
        ui.text(app.store.coins.toString(), x + w - 64f, y + 27f + dy, 32f, Pal.WHITE, Al.R)
    }

    fun wheelBox(cx: Float, cy: Float) = floatArrayOf(cx - 42f, cy - 46f, 84f, 108f)

    fun drawWheel(app: CharaApp, ui: Ui, cx: Float, cy: Float) {
        val st = app.store
        val t = now()
        val spins = st.wheelSpins(t)
        val b = wheelBox(cx, cy)
        val down = ui.held(b[0], b[1], b[2], b[3])
        val y = cy + (if (down) 2f else 0f)
        WheelArt.draw(UiPainter(ui), cx, y, 30f, if (spins > 0) ui.time * 0.6f else 0f, -1, ui.time, false)
        if (spins > 0) {
            ui.circle(cx + 30f, y - 28f, 16f, Pal.hex("#7a1010"))
            ui.circle(cx + 30f, y - 28f, 13f, Pal.RED)
            ui.text(spins.toString(), cx + 30f, y - 28f, 20f, Pal.WHITE, Al.C)
        } else {
            val s = clock(st.wheelWaitMs(t))
            val tw = ui.textW(s, 20f, Fonts.MED) + 22f
            ui.rrect(cx - tw / 2f, y + 44f, tw, 30f, 15f, Pal.BLACK, 0.55f)
            ui.text(s, cx, y + 59f, 20f, Pal.WHITE, Al.C, Fonts.MED)
        }
    }

    /** Five hearts in a row, `n` of them lit. */
    fun heartsRow(ui: Ui, cx: Float, cy: Float, n: Int, size: Float = 58f) {
        val pp = UiPainter(ui)
        val gap = size * 1.12f
        for (i in 0 until HeartRules.MAX) {
            val x = cx + (i - (HeartRules.MAX - 1) / 2f) * gap
            Kit.heart(pp, x, cy, size, if (i < n) Pal.hex("#ee4f64") else Pal.hex("#4a3a38"))
        }
    }
}

/** "Your hearts": how many, when the next one comes, and the ways to get one now. Opens from the chip, and when none are left. */
class HeartsModal(private val title: String, private val startLevel: Int = -1) : Modal() {
    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val st = app.store
        val now = RewardsHud.now()
        val n = st.heartCount(now)
        val spins = st.wheelSpins(now)
        val card = CardLayout(620f)
        card.title(ui, title, 44f)
        card.custom(76f) { u, x, y, w -> RewardsHud.heartsRow(u, x + w / 2f, y + 38f, n) }
        val line = when {
            n >= HeartRules.MAX -> "قلوبك ممتلئة."
            n == 0 -> "يعود قلب بعد " + clock(st.nextHeartMs(now)) + "."
            else -> "القلب التالي بعد " + clock(st.nextHeartMs(now)) + "."
        }
        card.para(ui, line, 28f, Pal.INK, Fonts.BOLD)
        card.para(ui, "تخسر قلبًا إذا فشلتَ في مرحلة، ويعود قلب كل " + (HeartRules.REGEN_MS / 60000L) + " دقيقة. يمكنك أيضًا كسبه الآن بتحدّي القلب: لغز صعب، ولك محاولتان فقط، وتعود كل محاولة بعد " + (HeartRules.CHALLENGE_REGEN_MS / 60000L) + " دقيقة.", 22f, Pal.MUTED)
        val nextPlay = st.nextChallengeMs(now)
        if (nextPlay > 0L) card.para(ui, "محاولة التحدي التالية بعد " + clock(nextPlay), 24f, Pal.INK, Fonts.BOLD)
        card.space(2f)
        if (startLevel >= 0 && n > 0) card.button("ابدأ المرحلة", true, icon = "play") { app.closeModal(); app.startLevel(startLevel) }
        val ch = st.challengesLeft(now)
        val chLabel = "تحدّي القلب (" + ch + " من " + HeartRules.CHALLENGES + ")" + (if (ch == 0) " — بعد " + clock(st.challengeWaitMs(now)) else "")
        card.button(chLabel, startLevel < 0 || n == 0, n < HeartRules.MAX && ch > 0, icon = "heart") { app.closeModal(); app.startChallenge() }
        card.button("عجلة الحظ" + (if (spins > 0) " (" + spins + ")" else " (بعد " + clock(st.wheelWaitMs(now)) + ")"), icon = "wheel") { app.openModal(WheelModal(startLevel)) }
        card.button(if (n == 0) "سأنتظر" else "إغلاق", icon = if (n == 0) "clock" else "close") { app.closeModal() }
        card.draw(ui)
    }
}

/** The lucky wheel: three spins in every half hour; stars and hearts for prizes, and sometimes nothing. */
class WheelModal(private val startLevel: Int = -1) : Modal() {
    private var rot = 0.35f
    private var spinning = false
    private var tt = 0f
    private var from = 0f
    private var to = 0f
    private val dur = 4.6f
    private var res: SpinResult? = null
    private var done = false
    private var lastSlice = -1
    private var t = 0f
    private var doneAt = 0f

    /** Used by the screenshot script: a spin whose prize does not depend on the clock. */
    fun demoSpin(app: CharaApp) { spin(app, 7) }

    private fun spin(app: CharaApp, seed: Int = (System.nanoTime() and 0x7fffffffL).toInt()) {
        val now = RewardsHud.now()
        val r = app.store.spin(now, Rng(seed)) ?: return
        app.save()
        res = r
        done = false
        spinning = true
        tt = 0f
        from = rot
        val jit = ((Rng((now and 0xffffL).toInt()).next() - 0.5) * 0.6 * (2.0 * PI / WheelRules.slices.size)).toFloat()
        to = WheelArt.restAt(r.slice, rot, 5) + jit
        lastSlice = WheelArt.sliceAt(rot)
        app.sfx.tick()
    }

    private fun finish(app: CharaApp) {
        done = true
        doneAt = t
        val p = res?.info ?: return
        when (p.kind) {
            'n' -> app.sfx.wheelNone()
            's' -> app.sfx.wheelWin()
            'c' -> app.sfx.wheelWin()
            else -> { app.sfx.wheelWin(); app.sfx.heart() }
        }
    }

    private fun close(app: CharaApp) {
        app.closeModal()
        if (startLevel >= 0 && app.store.heartCount(RewardsHud.now()) > 0) app.startLevel(startLevel)
    }

    override fun back(app: CharaApp) { close(app) }

    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        t += dt
        if (spinning) {
            tt += dt
            val u = (tt / dur).coerceIn(0f, 1f)
            val e = 1f - (1f - u).toDouble().pow(3.4).toFloat()
            rot = from + (to - from) * e
            val sl = WheelArt.sliceAt(rot)
            if (sl != lastSlice) { lastSlice = sl; app.sfx.wheelTick() }
            if (u >= 1f) { spinning = false; finish(app) }
        }
        val now = RewardsHud.now()
        val spins = app.store.wheelSpins(now)
        val card = CardLayout(640f)
        card.title(ui, "عجلة الحظ", 44f)
        val info = when {
            spinning -> "…"
            spins > 0 -> "لديك " + spins + (if (spins == 1) " محاولة" else " محاولات") + " في كل نصف ساعة"
            else -> "تعود المحاولات بعد " + clock(app.store.wheelWaitMs(now))
        }
        card.para(ui, info, 24f, Pal.MUTED)
        card.custom(400f) { u, x, y, w ->
            val glow = if (done) res?.slice ?: -1 else -1
            WheelArt.draw(UiPainter(u), x + w / 2f, y + 232f, 150f, rot, glow, t)
        }
        card.custom(60f) { u, x, y, w ->
            val r = res
            if (done && r != null) {
                val p = r.info
                val pop = Ease.outBack(((t - doneAt) / 0.35f).coerceIn(0f, 1f))
                val msg = when (p.kind) {
                    'n' -> "حظ أوفر هذه المرة"
                    's' -> "ربحتَ " + (if (p.amount == 1) "نجمة" else if (p.amount == 2) "نجمتين" else if (p.amount <= 10) p.amount.toString() + " نجوم" else p.amount.toString() + " نجمة") + "!"
                    'c' -> "ربحتَ " + (if (p.amount == 1) "عملة" else if (p.amount == 2) "عملتين" else "3 عملات") + "!"
                    else -> if (p.amount >= HeartRules.MAX) "ربحتَ كل القلوب!" else if (p.amount == 1) "ربحتَ قلبًا!" else "ربحتَ قلبين!"
                }
                u.text(msg, x + w / 2f, y + 30f, 38f * (0.6f + 0.4f * pop), if (p.kind == 'n') Pal.MUTED else Pal.GOLD, Al.C, Fonts.BOLD)
            }
        }
        card.button("أدِر العجلة", true, !spinning && spins > 0, icon = "wheel") { spin(app) }
        card.button(if (startLevel >= 0 && app.store.heartCount(now) > 0) "ابدأ المرحلة" else "إغلاق", false, !spinning, icon = if (startLevel >= 0 && app.store.heartCount(now) > 0) "play" else "close") { close(app) }
        card.draw(ui)
    }
}

/** What the heart challenge gave: a heart, or nothing (and no penalty). */
class ChallengeModal(private val won: Boolean, private val note: String) : Modal() {
    private var t = 0f
    override fun back(app: CharaApp) { app.goMap() }
    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        t += dt
        val n = app.store.heartCount(RewardsHud.now())
        val card = CardLayout(600f)
        card.space(30f)
        if (note.isNotEmpty()) card.para(ui, note, 25f, Pal.MUTED)
        if (won) {
            card.custom(80f) { u, x, y, w -> RewardsHud.heartsRow(u, x + w / 2f, y + 40f, n) }
            card.para(ui, if (n >= HeartRules.MAX) "قلوبك ممتلئة الآن." else "ربحتَ قلبًا. لديك الآن " + n + " من " + HeartRules.MAX + ".", 28f, Pal.INK, Fonts.BOLD)
        } else card.para(ui, if (app.store.challengesLeft(RewardsHud.now()) > 0) "لم تخسر قلبًا. بقيت لك محاولة أخرى." else "لم تخسر قلبًا. تعود المحاولة بعد " + clock(app.store.challengeWaitMs(RewardsHud.now())) + ".", 26f, Pal.INK)
        card.space(4f)
        val left = app.store.challengesLeft(RewardsHud.now())
        if (!won || n < HeartRules.MAX) {
            card.button(if (left > 0) "تحدٍّ آخر" else "التحدي بعد " + clock(app.store.challengeWaitMs(RewardsHud.now())), !won, left > 0, icon = "heart") { app.startChallenge() }
            card.button("الخارطة", icon = "map") { app.goMap() }
        } else {
            card.button("الخارطة", true, icon = "map") { app.goMap() }
        }
        card.draw(ui)
        val pop = Ease.outBack((t / 0.35f).coerceIn(0f, 1f))
        if (won) Ribbon.draw(ui, "أحسنت!", Ui.DW / 2f, card.top + 2f, 440f * (0.55f + 0.45f * pop), Pal.hex("#ff8aa0"), Pal.hex("#d93a5a"), Pal.hex("#8f2240"))
        else Ribbon.draw(ui, "لم تنجح هذه المرة", Ui.DW / 2f, card.top + 2f, 500f, Pal.hex("#ff8a75"), Pal.hex("#d94a3a"), Pal.hex("#8f2a22"))
    }
}

/** Today's local day number: the reward changes at midnight on the phone. */
internal fun localDay(now: Long = System.currentTimeMillis()): Int =
    Math.floorDiv(now + java.util.TimeZone.getDefault().getOffset(now), 86_400_000L).toInt()

/** The daily reward: coins that grow with the days played in a row. */
class DailyModal : Modal() {
    private var t = 0f
    private fun words(g: Gift) = when (g.kind) { 'c' -> coinsAr(g.amount); 's' -> if (g.amount == 1) "نجمة" else if (g.amount == 2) "نجمتان" else "${g.amount} نجوم"; else -> if (g.amount >= HeartRules.MAX) "كل القلوب" else "قلب" }

    private fun sign(ui: Ui, g: Gift, x: Float, y: Float, s: Float) = when (g.kind) {
        'c' -> Kit.coin(UiPainter(ui), x, y, s)
        's' -> ui.icon("star", x, y, s, Pal.hex("#ffd34e"))
        else -> Kit.heart(UiPainter(ui), x, y, s, Pal.hex("#ee4f64"))
    }

    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        t += dt
        val st = app.store
        val day = localDay()
        val ready = st.dailyReady(day)
        val step = DailyRules.step(if (ready) st.nextStreak(day) else st.dailyStreak)
        val card = CardLayout(650f)
        card.title(ui, "المكافأة اليومية", 44f)
        /** One day of the road; the chest of the last day is as wide as the row. */
        fun box(u: Ui, k: Int, x: Float, y: Float, w: Float, h: Float) {
            val got = k < step || (k == step && !ready)
            val now = k == step && ready
            val g = if (now) 3f + 2f * sin(t * 5f) else 0f
            if (now) u.glow(x + w / 2f, y + h / 2f, w * 0.8f, Pal.GOLD, 0.35f)
            u.card(x - g, y - g, w + 2 * g, h + 2 * g, 20f, Pal.hex(if (got) "#24402c" else if (now) "#5a3d12" else "#33241a"), if (now) Pal.GOLD else Pal.hex(if (got) "#3fae70" else "#5a4530"), 3f)
            u.text("اليوم " + (k + 1), x + w / 2f, y + 24f, 21f, if (now) Pal.GOLD else Pal.MUTED, Al.C, Fonts.MED)
            val gifts = DailyRules.WEEK[k]
            for ((i, gift) in gifts.withIndex()) {
                val gx = x + w / 2f + (gifts.size - 1) * 88f - i * 176f
                sign(u, gift, gx, y + 66f, 46f)
                u.text(words(gift), gx, y + 112f, 21f, Pal.INK, Al.C, Fonts.MED)
            }
            if (got) { u.circle(x + 22f, y + 22f, 16f, Pal.hex("#3fae70")); Kit.check(UiPainter(u), x + 22f, y + 22f, 18f, Pal.WHITE) }
        }
        for (r in 0..1) card.custom(136f) { u, x, y, w -> val bw = (w - 24f) / 3f; for (c in 0..2) box(u, r * 3 + c, x + w - (c + 1) * bw - c * 12f, y, bw, 136f) }
        card.custom(136f) { u, x, y, w -> box(u, 6, x, y, w, 136f) }
        card.para(ui, if (ready) "عُد كل يوم حتى تصل إلى الصندوق. إذا فاتك يوم تبدأ من اليوم الأول." else "أخذتَ مكافأة اليوم. عُد غدًا.", 23f, Pal.MUTED)
        card.button("خذ المكافأة", true, ready, icon = "gift") {
            val g = st.claimDaily(day, System.currentTimeMillis())
            if (g.isNotEmpty()) { app.save(); app.sfx.wheelWin(); app.toast("ربحت: " + g.joinToString("، ") { words(it) } + ".", 3f) }
            app.closeModal()
        }
        val solved = st.puzzleSolved(day)
        card.button(if (solved) "لغز اليوم: تم حله" else "لغز اليوم (" + coinsAr(DailyRules.PUZZLE_COINS) + ")", false, !solved, icon = "puzzle") { app.closeModal(); app.startDailyPuzzle() }
        card.button("إغلاق", icon = "close") { app.closeModal() }
        card.draw(ui)
    }
}

/** Moves the progress to another phone as text: copy it here, paste it there. */
class BackupModal : Modal() {
    private var sure = false
    private var note = "انسخ تقدّمك واحفظه في مكان آمن. للاستعادة انسخ النص ثم اضغط «استعادة»."

    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val card = CardLayout(600f)
        card.title(ui, "النسخ الاحتياطي", 44f)
        card.para(ui, note, 24f, Pal.MUTED)
        card.button("نسخ التقدّم", true, icon = "copy") {
            app.save()
            Gdx.app.clipboard.contents = app.store.toJson()
            note = "نُسخ التقدّم. الصقه في ملاحظة أو رسالة لنفسك."
        }
        card.button(if (sure) "اضغط مرة أخرى للتأكيد" else "استعادة من النص المنسوخ", icon = "paste", grave = sure) {
            val text = Gdx.app.clipboard.contents?.trim() ?: ""
            when {
                !Store.isSave(text) -> { sure = false; note = "النص المنسوخ ليس نسخة صالحة." }
                !sure -> { sure = true; note = "سيُستبدل تقدّمك الحالي بالنسخة." }
                else -> {
                    app.restoreBackup(text)
                    app.toast("تمت استعادة التقدّم.")
                }
            }
        }
        card.button("إغلاق", icon = "close") { app.closeModal() }
        card.draw(ui)
    }
}
