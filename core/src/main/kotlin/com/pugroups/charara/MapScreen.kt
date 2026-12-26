package com.pugroups.charara

import java.util.Calendar
import com.pugroups.charara.logic.DaySky
import com.pugroups.charara.logic.Heritage
import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.CoinRules
import com.pugroups.charara.logic.Rng
import com.pugroups.charara.logic.Season
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The map: one picture for each country (Andalusia, Algeria, Egypt, the Levant and twenty others), each with its own road of levels, its famous
 * buildings, a river, boats and clouds. Swipe sideways, or use the arrows at the bottom, to go from one country to the
 * next; swipe up and down to walk along the road. What never changes in a picture is kept in textures (`MapCache`), so the
 * scrolling is smooth. Touching a small cloud or a boat makes a sound and, rarely, drops a star.
 */
class MapScreen(private val app: CharaApp) : Screen {
    /** One country as shown on the map: its layout, its moving things, its scroll and the player's progress. */
    private inner class CView(val idx: Int) {
        val country = app.data.countries[idx]
        val first = app.data.levelsOf(idx).first
        val n = app.data.levelsOf(idx).count()
        val L: CountryLayout = app.mapCaches.layout(Themes.of(country.theme), n)
        val sky = Sky(L)
        val sc = Scroller()
        var placed = false
        val st: MapState

        init {
            val d = app.data
            val store = app.store
            val curG = app.campaign.current(store)
            st = MapState(
                Array(n) { d.levels[first + it].type },
                IntArray(n) { store.stars(d.levels[first + it].id) },
                BooleanArray(n) { store.done(d.levels[first + it].id) },
                if (curG >= first && curG < first + n) curG - first else -1
            )
        }
    }

    private class FlyStar(val x0: Float, val y0: Float) { var t = 0f }

    private val views = HashMap<Int, CView>()
    private lateinit var view: CView
    private var from: CView? = null
    private var slideT = 1f
    private var slideDir = 1
    /** What the finger that is down is doing: 0 not decided, 1 scrolling up and down, 2 swiping sideways. */
    private var gesture = 0
    private var goal = -1f
    private var painter: UiPainter? = null
    private val rng = Rng((System.nanoTime() and 0x3fffffffL).toInt())
    private val flying = ArrayList<FlyStar>()
    /** Stars found in the sky that are still on their way to the counter (the counter shows the balance without them). */
    private var pending = 0
    private var bump = 0f
    private var demoCountry = -1
    private var demoFrac = 0f
    private var demoSky = false

    override fun show() {
        val d = app.data
        val nC = d.countries.size
        val cur = app.campaign.current(app.store)
        val curCountry = if (cur >= 0) d.levels[cur].ch else nC - 1
        val c = (if (app.mapCountry in 0 until nC) app.mapCountry else curCountry).coerceIn(0, nC - 1)
        app.mapCountry = c
        view = viewOf(c)
        if (!app.welcomed && app.store.lv.isEmpty()) { app.welcomed = true; app.openModal(WelcomeModal()) }
        else if (!app.scripted && app.modal == null && app.store.dailyReady(localDay())) app.openModal(DailyModal())
        if (app.mapNewCountry) {
            app.mapNewCountry = false
            app.toast("فُتحت دولة جديدة: «" + view.country.name + "»!", 3.2f)
        }
    }

    override fun back(): Boolean = false

    private fun viewOf(c: Int): CView = views.getOrPut(c) { CView(c) }

    private fun maxOffset(v: CView, ui: Ui) = max(0f, v.L.h - ui.h)

    private fun focusOn(v: CView, i: Int, ui: Ui) = (v.L.nodes[i][1] - ui.h * 0.58f).coerceIn(0f, maxOffset(v, ui))

    /** Puts a country's map where the player will want to see it the first time it is shown. */
    private fun ensurePlaced(v: CView, ui: Ui) {
        if (v.placed) return
        v.placed = true
        val cur = app.campaign.current(app.store)
        val local = if (cur >= 0) cur - v.first else -1
        v.sc.offset = when {
            local in 0 until v.n -> focusOn(v, local, ui)
            cur < 0 || local >= v.n -> focusOn(v, v.n - 1, ui)   // all done here: the trophy and the great building
            else -> maxOffset(v, ui)                              // not reached yet: the start, by the sea
        }
    }

    private fun switchTo(idx: Int, instant: Boolean = false) {
        val d = app.data
        if (idx !in 0 until d.countries.size || idx == view.idx) return
        val old = view
        view = viewOf(idx)
        app.mapCountry = idx
        goal = -1f
        if (instant) { from = null; slideT = 1f }
        else { from = old; slideDir = if (idx > old.idx) 1 else -1; slideT = 0f; app.sfx.tick() }
        if (!app.campaign.unlocked(app.store, view.first)) {
            app.toast("هذه الدولة تُفتح بعد أن تُنهي «" + d.countries[idx - 1].name + "».")
        }
    }

    /** Screenshot runs only: shows country `c`, scrolled `frac` of the way down (0 the top of the map, 1 the bottom). */
    fun demoShow(c: Int, frac: Float) { demoCountry = c; demoFrac = frac }

    /** Screenshot runs only: touches a cloud and lets a star fall. */
    fun demoSky() { demoSky = true }

    override fun draw(ui: Ui, dt: Float) {
        val store = app.store
        val p = ui.ptr
        if (demoCountry >= 0) {
            switchTo(demoCountry, true)
            ensurePlaced(view, ui)
            view.sc.stop()
            view.sc.offset = demoFrac * maxOffset(view, ui)
            demoCountry = -1
        }
        ensurePlaced(view, ui)
        from?.let { ensurePlaced(it, ui) }
        val v = view
        val nC = app.data.countries.size

        // sideways or up and down: decided once the finger has moved a little
        if (ui.enabled && p.down && gesture == 0 && p.travel > 14f && slideT >= 1f) {
            gesture = if (abs(p.x - p.downX) > 1.3f * abs(p.y - p.downY)) 2 else 1
        }
        if (p.released && gesture == 2 && ui.enabled) {
            val dx = p.x - p.downX
            if (abs(dx) > 70f) switchTo(v.idx + (if (dx < 0f) 1 else -1))
        }
        if (!p.down) gesture = 0
        if (slideT < 1f) {
            slideT = min(1f, slideT + dt / 0.36f)
            if (slideT >= 1f) from = null
        }
        val steady = slideT >= 1f
        if (goal >= 0f && steady) {
            if (v.sc.isDragging) goal = -1f
            else {
                v.sc.stop()
                v.sc.offset += (goal - v.sc.offset) * min(1f, dt * 6f)
                if (abs(goal - v.sc.offset) < 1.5f) { v.sc.offset = goal; goal = -1f }
            }
        }
        v.sc.update(ui, dt, v.L.h, ui.h, gesture != 2 && steady)

        // where the buttons are; a tap on one is looked at first, so that a button over the map does not also touch a level under it
        val gearBox = floatArrayOf(14f, 14f, 78f, 78f)
        // the bar runs from edge to edge (on a tablet it stops growing at some point); the button that goes to the level to play is over it
        val barW = min(ui.w - 28f, 960f)
        val pill = floatArrayOf((Ui.DW - barW) / 2f, ui.h - BAR_H - 16f, barW, BAR_H)
        val locBox = floatArrayOf(Ui.DW - 14f - 82f, pill[1] - 14f - 82f, 82f, 82f)
        val prevBox = floatArrayOf(pill[0], pill[1] - 6f, 110f, BAR_H + 12f)
        val nextBox = floatArrayOf(pill[0] + pill[2] - 110f, pill[1] - 6f, 110f, BAR_H + 12f)
        val curG = app.campaign.current(store)
        val curC = if (curG >= 0) app.data.levels[curG].ch else -1
        val curLocal = if (curC == v.idx) curG - v.first else -1
        val curY = if (curLocal >= 0) v.L.nodes[curLocal][1] - v.sc.offset else -1000f
        val curOff = curLocal >= 0 && (curY < 120f || curY > pill[1] - 30f)
        val showLoc = steady && curG >= 0 && (curC != v.idx || curOff)
        val tapGear = steady && ui.tapped(gearBox[0], gearBox[1], gearBox[2], gearBox[3])
        val tapLoc = showLoc && ui.tapped(locBox[0], locBox[1], locBox[2], locBox[3])
        val tapPrev = steady && v.idx > 0 && ui.tapped(prevBox[0], prevBox[1], prevBox[2], prevBox[3])
        val tapNext = steady && v.idx < nC - 1 && ui.tapped(nextBox[0], nextBox[1], nextBox[2], nextBox[3])
        val tapPill = steady && ui.tapped(pill[0], pill[1], pill[2], pill[3])
        val heartBox = RewardsHud.heartsBox(app, HEART_X, HEART_Y)
        val wheelBox = RewardsHud.wheelBox(WHEEL_CX, WHEEL_CY)
        val tapHeart = steady && ui.tapped(heartBox[0], heartBox[1], heartBox[2], heartBox[3])
        val coinBox = RewardsHud.coinsBox(app, ui, HEART_X + heartBox[2] + 10f, HEART_Y)
        val tapCoins = steady && ui.tapped(coinBox[0], coinBox[1], coinBox[2], coinBox[3])
        val tapWheel = steady && ui.tapped(wheelBox[0], wheelBox[1], wheelBox[2], wheelBox[3])
        val tapFriends = steady && ui.tapped(FRIEND_CX - 46f, FRIEND_CY - 46f, 92f, 130f)
        val season = app.season
        val tapAlbum = steady && ui.tapped(ALBUM_CX - 46f, WHEEL_CY - 46f, 92f, 124f)
        val tapSeason = steady && season != null && ui.tapped(ALBUM_CX - 46f, FRIEND_CY - 46f, 92f, 124f)
        val hudTap = tapAlbum || tapSeason || tapGear || tapLoc || tapPrev || tapNext || tapPill || tapHeart || tapCoins || tapWheel || tapFriends

        // the levels first, then the sky
        if (steady && !hudTap && ui.enabled && p.tap) {
            var used = false
            for (i in 0 until v.n) {
                val y = v.L.nodes[i][1] - v.sc.offset
                if (y < -60f || y > ui.h + 60f) continue
                val x = v.L.nodes[i][0]
                if (ui.tapped(x - 46f, y - 46f, 92f, 92f)) {
                    val gi = v.first + i
                    if (!app.campaign.unlocked(store, gi)) { app.sfx.miss(); app.toast("أكمل المرحلة السابقة أولًا.") }
                    else { app.sfx.tick(); app.startLevel(gi) }
                    used = true
                    break
                }
            }
            if (!used) {
                val site = siteTapped(ui, v)
                if (site != null) { app.sfx.tick(); app.openModal(HeritageModal(site)) } else skyTap(v)
            }
        }
        if (demoSky) {
            val h = v.sky.anyCloud(v.sc.offset, ui.h)
            if (h != null) {
                demoSky = false
                v.sky.touched(h)
                store.bonus += 1
                reward(v, h)
            }
        }

        // the world
        val f = from
        if (f != null) {
            val e = slideT * slideT * (3f - 2f * slideT)
            drawView(ui, dt, f, -slideDir * e * CountryLayout.W)
            drawView(ui, dt, v, slideDir * (1f - e) * CountryLayout.W)
        } else drawView(ui, dt, v, 0f)

        hud(ui, dt, v, gearBox, locBox, pill, prevBox, nextBox, showLoc, curOff, curY, curC, curG, store.balance())
        if (tapGear) { app.sfx.tick(); app.homeMenu() }
        if (tapHeart) { app.sfx.tick(); app.openModal(HeartsModal("قلوبك")) }
        if (tapCoins) {
            app.sfx.tick()
            app.toast("العملات تُكسب بالفوز في المراحل (من عملة إلى 3)، والتلميح الواحد يكلّف " + coinsAr(CoinRules.HINT) + ".", 3.6f)
        }
        if (tapWheel) { app.sfx.tick(); app.openModal(WheelModal()) }
        if (tapAlbum) { app.sfx.tick(); app.goAlbum() }
        if (tapSeason) { app.sfx.tick(); app.openModal(SeasonModal(season)) }
        if (tapFriends) { app.sfx.tick(); app.goParty() }
        if (tapLoc) {
            app.sfx.tick()
            if (curC != v.idx) {
                switchTo(curC)
                val t = view
                ensurePlaced(t, ui)
                t.sc.stop()
                t.sc.offset = focusOn(t, curG - t.first, ui)
            } else goal = focusOn(v, curLocal, ui)
        }
        if (tapPrev) switchTo(v.idx - 1)
        if (tapNext) switchTo(v.idx + 1)
    }

    // ---------- the sky ----------
    private fun skyTap(v: CView) {
        val p = app.ui.ptr
        val h = v.sky.hit(p.tapX, p.tapY + v.sc.offset) ?: return
        v.sky.touched(h)
        if (h.kind == 0) app.sfx.cloud() else app.sfx.boat()
        if (app.store.skyTap(System.currentTimeMillis(), rng)) reward(v, h)
    }

    /** A star has dropped out of a cloud or a boat: sparks where it was, and the star flies to the counter. */
    private fun reward(v: CView, h: SkyHit) {
        v.sky.sparkle(h.x, h.y)
        app.sfx.skyStar()
        flying.add(FlyStar(h.x, h.y - v.sc.offset))
        pending++
        app.save()
    }

    // ---------- drawing ----------
    private fun drawView(ui: Ui, dt: Float, v: CView, ox: Float) {
        v.L.ruins = Heritage.sites.filter { !it.mosque }.associate { it.id to Heritage.level(app.store, it) }.filterValues { it < Heritage.STAGES }
        val cache = app.mapCaches.cache(ui, v.L)
        val pp = painter ?: UiPainter(ui).also { painter = it }
        v.sky.update(dt)
        nightTime += dt
        cache.draw(ui, ox, v.sc.offset)
        pp.ox = ox
        pp.oy = -v.sc.offset
        v.sky.drawBack(pp)
        v.sky.drawClouds(pp)
        hourOfDay(ui, v, ox)
        badges(ui, v, ox)
        app.season?.let { s ->
            // on the side of the road that has more room
            for (i in 1 until v.n step 2) {
                val nx = v.L.nodes[i][0]; val y = v.L.nodes[i][1]
                if (y - v.sc.offset in -40f..ui.h + 120f) SeasonArt.roadside(pp, s.kind, if (nx < CountryLayout.W / 2f) nx + 92f else nx - 92f, y + 34f, i, nightTime)
            }
        }
        MapNodes.draw(pp, v.L, v.st)
        v.sky.drawFront(pp)
        pp.ox = 0f
        pp.oy = 0f
    }

    // ---------- day and night, by the phone's clock ----------
    private var clockAt = 0L
    private var hour: DaySky = DaySky.at(12 * 60)
    private val duskTint = Pal.hex("#f08a4b")
    private val nightTint = Pal.hex("#0a1440")
    private val lampColor = Pal.hex("#ffc766")
    private val moonHalo = Pal.hex("#a9bbf0")
    private val moonDisc = Pal.hex("#f3f6ff")
    private val moonDent = Pal.hex("#cfd8ee")
    private val starColor = Pal.hex("#eef3ff")
    private var nightTime = 0f

    /** Tints the map (not the level discs, which are drawn after) and hangs the moon and the stars at night. */
    private fun hourOfDay(ui: Ui, v: CView, ox: Float) {
        val now = System.currentTimeMillis()
        if (now - clockAt > 20_000L) {
            clockAt = now
            val c = Calendar.getInstance()
            hour = DaySky.at(c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE))
        }
        if (hour.glow > 0f) ui.rect(ox, 0f, ui.w, ui.h, duskTint, 0.18f * hour.glow)
        val night = 1f - hour.day
        if (night <= 0f) return
        ui.rect(ox, 0f, ui.w, ui.h, nightTint, 0.55f * night)
        // the stars and the moon belong to the map's own sky: they scroll away with it, and the moon stands where the sun was
        val top = -v.sc.offset
        if (top + CountryLayout.HORIZON > 0f) {
            val r = Rng(19)
            val lowest = max(90f, CountryLayout.HORIZON - v.L.th.rangeH * 0.75f)
            for (i in 0 until 40) {
                val x = r.next().toFloat() * CountryLayout.W
                val y = 10f + r.next().toFloat() * (lowest - 10f)
                val tw = 0.55f + 0.45f * sin(nightTime * 1.7f + i * 2.1f)
                ui.circle(ox + x, top + y, 1.4f + r.next().toFloat() * 1.8f, starColor, 0.9f * night * tw)
            }
            val mx = ox + 570f
            val my = top + 150f
            ui.glow(mx, my, 130f, moonHalo, 0.55f * night)
            ui.circle(mx, my, 34f, moonDisc, night)
            ui.circle(mx - 11f, my + 6f, 7f, moonDent, night)
            ui.circle(mx + 9f, my - 9f, 8f, moonDent, night)
            ui.circle(mx + 12f, my + 12f, 4.5f, moonDent, night)
        }
    }

    // ---------- the places that stars can restore or tell about ----------
    private fun badgeY(l: Placed) = max(l.top + 30f, l.y - 150f)

    private fun badges(ui: Ui, v: CView, ox: Float) {
        val night = 1f - hour.day
        for (site in Heritage.sites) {
            val level = Heritage.level(app.store, site)
            var first = true
            for (l in v.L.landmarks + v.L.topLandmark) {
                if (l.kind != site.id) continue
                // a long road passes a place more than once: the badge hangs on the first
                if (!first) continue
                first = false
                val x = ox + l.x
                val y = badgeY(l) - v.sc.offset
                if (y < -80f || y > ui.h + 80f) continue
                // a restored building lights up at night
                if (!site.mosque && level == site.steps && night > 0f) ui.glow(x, l.y - 60f - v.sc.offset, 150f, lampColor, 0.45f * night)
                val done = level == site.steps
                val pulse = if (Heritage.canBuy(app.store, site)) 0.5f + 0.5f * sin(nightTime * 4f) else 0f
                ui.circle(x, y + 3f, 30f + 3f * pulse, Pal.BLACK, 0.25f)
                ui.circle(x, y, 30f + 3f * pulse, Pal.hex("#b9741a"))
                ui.circle(x, y, 26f + 3f * pulse, if (done) Pal.hex("#59b947") else Pal.hex("#ffcf3f"))
                if (done) ui.icon("star", x, y, 32f, Pal.WHITE)
                else {
                    ui.icon("star", x, y - 8f, 22f, Pal.WHITE)
                    ui.text(site.price.toString(), x, y + 11f, 20f, Pal.hex("#4a2a08"), Al.C)
                }
            }
        }
    }

    /** The place under the finger: its badge or the building itself. */
    private fun siteTapped(ui: Ui, v: CView): String? {
        for (l in v.L.landmarks + v.L.topLandmark) {
            if (Heritage.site(l.kind) == null) continue
            val y = -v.sc.offset
            if (ui.tapped(l.x - 34f, badgeY(l) + y - 34f, 68f, 68f) || ui.tapped(l.left, l.top + y, l.right - l.left, l.bottom - l.top)) return l.kind
        }
        return null
    }

    // ---------- the buttons over the map ----------
    private fun hud(
        ui: Ui, dt: Float, v: CView, gear: FloatArray, loc: FloatArray, pill: FloatArray,
        prev: FloatArray, next: FloatArray, showLoc: Boolean, curOff: Boolean, curY: Float, curC: Int, curG: Int, balance: Int
    ) {
        val nC = app.data.countries.size
        // a soft shade at the top and the bottom so that the buttons read on any picture
        ui.gradV(-ui.ox, 0f, ui.w, 150f, SHADE_TOP, SHADE_NONE)
        ui.gradV(-ui.ox, ui.h - 150f, ui.w, 150f, SHADE_NONE, SHADE_TOP)
        app.season?.let { SeasonArt.garland(UiPainter(ui), it.kind, -ui.ox, ui.w, 98f, nightTime) }
        gear(ui, gear[0] + gear[2] / 2f, gear[1] + gear[3] / 2f, 36f, ui.held(gear[0], gear[1], gear[2], gear[3]))

        // the stars to spend (a star still flying is not counted yet)
        val full = balance.toString()
        val cw = ui.textW(full, 32f) + 92f
        val cx = Ui.DW - 16f - cw
        if (bump > 0f) bump = max(0f, bump - dt)
        val pop = if (bump > 0f) sin(bump / 0.4f * PI.toFloat()) * 0.12f else 0f
        val chipY = 30f - 54f * pop / 2f
        ui.rrect(cx - cw * pop / 2f, chipY + 3f, cw * (1f + pop), 54f * (1f + pop), 27f, Pal.hex("#07384d"), 0.55f)
        ui.rrect(cx - cw * pop / 2f, chipY, cw * (1f + pop), 54f * (1f + pop), 27f, Pal.hex("#0d6b8c"))
        ui.rrect(cx + 3f - cw * pop / 2f, chipY + 3f, (cw - 6f) * (1f + pop), 48f * (1f + pop), 24f, Pal.hex("#0a5675"))
        ui.icon("star", cx + 36f, 57f, 36f * (1f + pop * 2f), Pal.hex("#ffd34e"))
        ui.text((balance - pending).coerceAtLeast(0).toString(), cx + cw - 22f, 57f, 32f, Pal.WHITE, Al.R)

        // the hearts to play with, and the lucky wheel
        RewardsHud.drawHearts(app, ui, HEART_X, HEART_Y)
        RewardsHud.drawCoins(app, ui, HEART_X + RewardsHud.heartsW(app) + 10f, HEART_Y)
        RewardsHud.drawWheel(app, ui, WHEEL_CX, WHEEL_CY)
        PartyArt.button(ui, FRIEND_CX, FRIEND_CY, ui.held(FRIEND_CX - 46f, FRIEND_CY - 46f, 92f, 130f))

        val pay = app.data.countries.any { it.theme !in app.store.album && Heritage.complete(app.store, it.theme) }
        mapButton(ui, ALBUM_CX, WHEEL_CY, "الألبوم", "#7d3f2a", ui.held(ALBUM_CX - 46f, WHEEL_CY - 46f, 92f, 124f), pay) { y -> BtnIcons.draw(ui, "book", ALBUM_CX, y, 38f, Pal.hex("#fff0d2"), Pal.hex("#7d3f2a")) }
        app.season?.let { s ->
            val left = s.open(localDay()) > app.store.seasonDone(s).count { it }
            mapButton(ui, ALBUM_CX, FRIEND_CY, if (s.kind == Season.Kind.RAMADAN) "رمضان" else "العيد", "#24407a", ui.held(ALBUM_CX - 46f, FRIEND_CY - 46f, 92f, 124f), left) { y -> SeasonArt.sign(UiPainter(ui), s.kind, ALBUM_CX, y, 0.95f, nightTime) }
        }

        pager(ui, v, pill, prev, next, nC)

        if (showLoc) {
            val down = ui.held(loc[0], loc[1], loc[2], loc[3])
            val cx2 = loc[0] + loc[2] / 2f
            val cy2 = loc[1] + loc[3] / 2f + (if (down) 3f else 0f)
            val bob = sin(ui.time * 5f) * 3f
            ui.circle(cx2, cy2 + 5f, 38f, Pal.BLACK, 0.25f)
            ui.circle(cx2, cy2, 39f, Pal.hex("#b9741a"))
            ui.circle(cx2, cy2, 35f, Pal.hex("#ffcf3f"))
            ui.ellipse(cx2, cy2 - 14f, 24f, 12f, Pal.hex("#fff1a6"), 0.5f)
            val brown = Pal.hex("#6b3f12")
            if (curC != v.idx) {
                // the level to play is in another country: the arrow points that way (west is on the left)
                val d = if (curC < v.idx) -1f else 1f
                val ax = cx2 + bob * d
                ui.quad(ax - 8f * d, cy2 - 15f, ax - 8f * d, cy2 + 15f, ax + 12f * d, cy2, ax + 12f * d, cy2, brown, brown, brown, brown)
            } else {
                val d = if (curY < ui.h / 2f) -1f else 1f
                val ay = cy2 + bob * d
                ui.quad(cx2 - 15f, ay - 8f * d, cx2 + 15f, ay - 8f * d, cx2, ay + 11f * d, cx2, ay + 11f * d, brown, brown, brown, brown)
            }
        }

        // the stars that are flying to the counter
        val ex = cx + 36f
        val ey = 57f
        var i = flying.size - 1
        while (i >= 0) {
            val f = flying[i]
            f.t += dt / 0.95f
            if (f.t >= 1f) {
                flying.removeAt(i)
                pending = max(0, pending - 1)
                bump = 0.4f
                app.sfx.tick()
            } else {
                for (k in 0..2) {
                    val t = (f.t - k * 0.045f).coerceIn(0f, 1f)
                    val e = t * t * (3f - 2f * t)
                    val mx = (f.x0 + ex) / 2f - 70f
                    val my = min(f.y0, ey) - 170f
                    val u = 1f - e
                    val x = u * u * f.x0 + 2f * u * e * mx + e * e * ex
                    val y = u * u * f.y0 + 2f * u * e * my + e * e * ey
                    val size = (30f + 34f * sin(t * PI.toFloat())) * (1f - 0.22f * k)
                    if (k == 0) ui.glow(x, y, 64f, Pal.hex("#fff1a6"), 0.55f)
                    ui.icon("star", x, y, size, Pal.hex("#ffd34e"), 1f - 0.3f * k)
                }
            }
            i--
        }
    }

    private val BAR_H = 92f
    private val HEART_X = 104f
    private val HEART_Y = 30f
    private val WHEEL_CX = Ui.DW - 16f - 42f
    private val WHEEL_CY = 152f
    private val FRIEND_CX = WHEEL_CX
    private val ALBUM_CX = 58f
    private val FRIEND_CY = 292f

    private val SHADE_TOP = Color(0.04f, 0.30f, 0.40f, 0.55f)
    private val SHADE_NONE = Color(0.04f, 0.30f, 0.40f, 0f)

    /** The bar at the bottom: arrows to the next and the previous country, the name of this one and a dot for each. */
    private fun pager(ui: Ui, v: CView, pill: FloatArray, prev: FloatArray, next: FloatArray, nC: Int) {
        val x = pill[0]; val y = pill[1]; val w = pill[2]; val h = pill[3]
        val round = h / 2f
        ui.rrect(x, y + 4f, w, h, round, Pal.hex("#07384d"), 0.55f)
        ui.rrect(x, y, w, h, round, Pal.hex("#0d6b8c"))
        ui.rrect(x + 4f, y + 4f, w - 8f, h - 8f, round - 4f, Pal.hex("#0a5675"))
        val locked = !app.campaign.unlocked(app.store, v.first)
        val mid = x + w / 2f
        val name = v.country.name
        val tw = ui.textW(name, 35f)
        val lockW = if (locked) 42f else 0f
        val ty = y + h * 0.235f
        ui.text(name, mid + lockW / 2f, ty, 35f, Pal.WHITE, Al.C)
        // how far the player has come in this country
        val here = v.st.current
        val done = v.st.done.count { it }
        val far = when {
            here >= 0 -> "المرحلة " + (here + 1) + " من " + v.n
            done >= v.n -> "اكتملت كل المراحل: " + v.n
            done > 0 -> "أنهيت " + done + " من " + v.n + " مرحلة"
            else -> v.n.toString() + " مرحلة"
        }
        ui.text(far, mid, y + h * 0.625f, 23f, Pal.hex("#ffe08a"), Al.C, Fonts.MED)
        if (locked) ui.icon("lock", mid + lockW / 2f - tw / 2f - 26f, ty, 38f, Pal.hex("#ffd34e"))
        val gap = min(38f, (w - 240f) / max(1, nC - 1))
        val x0 = mid - (nC - 1) * gap / 2f
        for (k in 0 until nC) {
            val cur = k == v.idx
            ui.circle(x0 + k * gap, y + h * 0.87f, if (cur) 7.5f else 4.5f, if (cur) Pal.hex("#ffd34e") else Pal.WHITE, if (cur) 1f else 0.45f)
        }
        arrow(ui, prev, -1f, v.idx > 0)
        arrow(ui, next, 1f, v.idx < nC - 1)
    }

    /** A round gold arrow button; `d` is -1 for the one that points left (west). */
    private fun arrow(ui: Ui, b: FloatArray, d: Float, on: Boolean) {
        val cx = b[0] + b[2] / 2f
        val cy = b[1] + b[3] / 2f
        val down = on && ui.held(b[0], b[1], b[2], b[3])
        val y = cy + (if (down) 2f else 0f)
        val a = if (on) 1f else 0.3f
        ui.circle(cx, y + 4f, 36f, Pal.BLACK, 0.25f * a)
        ui.circle(cx, y, 36f, Pal.hex("#b9741a"), a)
        ui.circle(cx, y, 32f, Pal.hex("#ffcf3f"), a)
        ui.ellipse(cx, y - 13f, 21f, 10f, Pal.hex("#fff1a6"), 0.5f * a)
        val brown = Pal.hex("#6b3f12")
        ui.line(cx - 7f * d, y - 15f, cx + 8f * d, y, 8f, brown, a)
        ui.line(cx + 8f * d, y, cx - 7f * d, y + 15f, 8f, brown, a)
    }

    private fun gear(ui: Ui, cx: Float, cy: Float, r: Float, down: Boolean) {
        val y = cy + (if (down) 3f else 0f)
        val gold = Pal.hex("#ffc531"); val dark = Pal.hex("#b9741a"); val light = Pal.hex("#ffe58a")
        ui.circle(cx, y + 5f, r, Pal.BLACK, 0.25f)
        for (k in 0 until 8) {
            val a = k * PI.toFloat() / 4f
            ui.line(cx + cos(a) * r * 0.6f, y + sin(a) * r * 0.6f, cx + cos(a) * r * 1.0f, y + sin(a) * r * 1.0f, r * 0.36f, dark)
        }
        ui.circle(cx, y + 2f, r * 0.82f, dark)
        for (k in 0 until 8) {
            val a = k * PI.toFloat() / 4f
            ui.line(cx + cos(a) * r * 0.6f, y + sin(a) * r * 0.6f, cx + cos(a) * r * 0.94f, y + sin(a) * r * 0.94f, r * 0.28f, gold)
        }
        ui.circle(cx, y, r * 0.8f, gold)
        ui.ellipse(cx - 2f, y - r * 0.32f, r * 0.55f, r * 0.26f, light, 0.55f)
        ui.circle(cx, y, r * 0.40f, dark)
        ui.circle(cx, y, r * 0.32f, Pal.hex("#0d6b8c"))
    }
}
