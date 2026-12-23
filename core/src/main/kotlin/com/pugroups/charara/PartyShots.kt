package com.pugroups.charara

import com.pugroups.charara.logic.CPhase
import com.pugroups.charara.logic.FoundRoom
import com.pugroups.charara.logic.PartyClient
import com.pugroups.charara.logic.PartyRoom
import com.pugroups.charara.logic.PartyRules
import com.pugroups.charara.logic.RoundKind

/**
 * The screenshot script of the friends challenge: the menus, then a whole game of five rounds between four phones (the owner's,
 * a friend that is joined in memory, a friend that is joined over a real socket on this machine, and a computer player in the
 * lobby). The seed is chosen so that the five rounds are a question, a word, a race, a riddle and a question again. Nothing here
 * runs in the normal game.
 */
internal class PartyShots(private val app: CharaApp) {
    private var host: PartySession? = null
    private var guest: PartySession? = null
    private var friend: PartyClient? = null
    private var hostScreen: PartyScreen? = null
    private var guestScreen: PartyScreen? = null
    private val later = ArrayList<IntArray>()
    private val laterActs = ArrayList<() -> Unit>()

    private fun hc(): PartyClient = host!!.client
    private fun gc(): PartyClient = guest!!.client
    private fun room(): PartyRoom = host!!.room!!

    private fun inLater(frames: Int, act: () -> Unit) { later.add(intArrayOf(frames)); laterActs.add(act) }

    private fun runLater() {
        var i = 0
        while (i < later.size) {
            later[i][0]--
            if (later[i][0] <= 0) {
                val a = laterActs[i]
                later.removeAt(i); laterActs.removeAt(i)
                a()
            } else i++
        }
    }

    private fun showGuest() {
        val g = guest ?: return
        val scr = guestScreen ?: PartyScreen(app, g).also { it.keep = true; guestScreen = it }
        app.go(scr)
    }

    private fun showHost() { hostScreen?.let { app.go(it) } }

    private fun openRoom() {
        val rules = PartyRules().apply { maxPlayers = 6; target = 0; rounds = 5; timeSec = 15; raceSec = 90 }.normalize()
        val s = PartySession.host(app, rules, 1205) ?: PartySession.solo(app, rules, 0, 1205)
        host = s
        val scr = PartyScreen(app, s)
        scr.keep = true
        hostScreen = scr
        app.go(scr)
    }

    /** One phone's answer to the round that is open: right or wrong, whatever kind of round it is. */
    private fun answer(c: PartyClient, right: Boolean) {
        val s = host?.room?.spec ?: return
        when (s.kind) {
            RoundKind.QUIZ, RoundKind.RIDDLE -> c.answerChoice(if (right) s.answer else (s.answer + 1) % s.opts.size)
            RoundKind.SCRAMBLE -> if (right) c.answerWord(s.word) else { c.answerWord(""); inLater(4) { c.answerWord("") } }
            RoundKind.RACE -> if (c === host?.client) hostScreen?.raceFinished(right) else c.finishRace(right)
        }
    }

    private fun intro(no: Int) = hc().phase == CPhase.INTRO && hc().introNo == no
    private fun active() = hc().phase == CPhase.ACTIVE
    private fun reveal() = hc().phase == CPhase.REVEAL

    fun script(
        step: (String, Int, () -> Unit) -> Unit,
        until: (String, Int, Int, () -> Boolean, () -> Unit) -> Unit,
        tickers: MutableList<() -> Unit>
    ) {
        tickers.add { host?.pump(); guest?.pump(); runLater() }

        // ---- the menus ----
        step("party_menu", 40) { app.closeModal(); app.setPartyName("أمين"); app.goParty() }
        step("party_how", 20) { app.openModal(PartyHowModal()) }
        step("party_name", 20) { app.closeModal(); app.openModal(PartyNameModal()) }
        step("party_setup", 30) { app.closeModal(); app.go(PartySetupScreen(app, false)) }
        step("party_setup_bottom", 10) { (app.screen as? PartySetupScreen)?.scroll?.offset = 5000f }
        step("party_join", 30) {
            app.go(PartyJoinScreen(app))
            (app.screen as? PartyJoinScreen)?.demo(
                listOf(
                    FoundRoom("غرفة سامي", "192.168.1.23", 47813, 3, 6, false, 0L),
                    FoundRoom("غرفة ليلى", "192.168.1.40", 47813, 6, 6, true, 0L)
                )
            )
        }
        step("party_address", 20) { app.openModal(PartyAddressModal { _, _, _ -> }) }

        // ---- the room: two friends ask to come in (one over a real socket on this machine) ----
        step("party_room", 30) { app.closeModal(); openRoom() }
        until("party_requests", 200, 6, { (host?.room?.pending()?.size ?: 0) >= 2 }) {
            val h = host!!
            friend = h.addDemoFriend("سامي", "482")
            app.setPartyName("ليلى")
            guest = PartySession.guest(app, "127.0.0.1", h.port, h.client.code)
            app.setPartyName("أمين")
        }
        until("party_guest_wait", 100, 4, { guest?.client?.phase == CPhase.WAITING }) { showGuest() }
        until("party_lobby", 120, 8, { (host?.client?.players?.size ?: 0) >= 4 }) {
            showHost()
            val r = room()
            for (p in r.pending().toList()) r.accept(p.id, app.nowMs())
            r.addBot(app.nowMs())
        }
        until("party_guest_lobby", 80, 6, { guest?.client?.phase == CPhase.LOBBY }) { showGuest() }

        // ---- round 1: a question ----
        step("party_start", 4) {
            showHost()
            val r = room()
            r.players.firstOrNull { it.bot }?.let { r.removeBot(it.id) }
            r.start(app.nowMs())
        }
        until("party_intro", 60, 4, { intro(1) }) { }
        until("party_question", 80, 2, { active() }) { }
        step("party_q_friend", 5) { answer(friend!!, true) }
        step("party_answered", 8) { answer(hc(), true) }
        until("party_reveal", 120, 8, { reveal() }) { answer(gc(), false) }

        // ---- round 2: a word to put together; the phone of the player in last place has won a card ----
        until("party_r2_intro", 80, 4, { intro(2) }) { room().skip() }
        until("party_r2_question", 80, 2, { active() }) { }
        step("party_r2_pick", 6) { hostScreen!!.demoPick(3) }
        step("party_guest_cards", 6) { showGuest() }
        step("party_guest_card_used", 8) { gc().cards.firstOrNull()?.let { gc().useCard(it) } }
        step("party_r2_full", 8) { showHost(); hostScreen!!.demoPick(99); answer(friend!!, false) }
        until("party_r2_reveal", 120, 8, { reveal() }) { answer(gc(), true); answer(hc(), true) }

        // ---- round 3: a race on a level of the game ----
        until("party_r3_intro", 80, 4, { intro(3) }) { room().skip() }
        until("party_race", 120, 10, { active() }) { }
        step("party_race_move", 30) { hostScreen!!.race?.demo(1) }
        step("party_race_wait", 8) { answer(hc(), true) }
        until("party_r3_reveal", 120, 8, { reveal() }) { answer(friend!!, true); answer(gc(), false) }

        // ---- round 4: a riddle, with a phrase sent by a friend ----
        until("party_r4_intro", 80, 4, { intro(4) }) { room().skip() }
        until("party_r4_question", 80, 2, { active() }) { }
        step("party_r4_react", 8) { answer(friend!!, true); friend!!.react(2) }
        until("party_r4_reveal", 120, 8, { reveal() }) { answer(hc(), false); answer(gc(), true) }

        // ---- round 5: the last one, then the podium ----
        until("party_r5_intro", 80, 3, { intro(5) }) { room().skip() }
        until("party_r5_question", 80, 2, { active() }) { }
        until("party_r5_reveal", 120, 8, { reveal() }) { answer(hc(), true); answer(friend!!, true); answer(gc(), false) }
        until("party_end", 160, 8, { hc().phase == CPhase.ENDED }) { }
        step("party_end_bottom", 10) { hostScreen!!.scroll.offset = 5000f }
        step("party_guest_end", 8) { showGuest() }
        until("party_guest_closed", 80, 6, { guest?.client?.phase == CPhase.CLOSED }) { host!!.close() }
        step("party_done", 4) { guest?.close(); host?.close(); app.goMap() }
    }
}
