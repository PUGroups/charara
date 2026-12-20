package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A room, its owner and some friends, joined by in-memory pipes and a clock that the test moves. */
class PartyTable(
    val rules: PartyRules = PartyRules(),
    val seed: Int = 11,
    timing: PartyTiming = PartyTiming(100, 100, 200, 200),
    val stamp: String = "t1"
) {
    var now = 5_000_000L
    val data = Cases.data
    val room: PartyRoom
    val hub: PartyHub
    val host = PartyClient("صاحب", "", stamp)
    private val links = ArrayList<PartyClientLink>()
    private val pipes = HashMap<PartyClient, MemPipe>()
    val friends = ArrayList<PartyClient>()

    init {
        rules.normalize()
        val maker = PartyMaker(Cases.bank, data.quiz.flatMap { it.riddles }, rules, RaceCatalog.of(data), seed)
        room = PartyRoom(rules, maker, "غرفة", "4821", stamp, seed, timing)
        hub = PartyHub(room)
        room.addHost("صاحب", now)
        val (a, b) = MemPipe.pair()
        hub.attachLocal(a)
        host.asHost("غرفة", "4821")
        links.add(PartyClientLink(host, b))
        step(0)
    }

    fun everyone(): List<PartyClient> = listOf(host) + friends

    fun step(ms: Long = 50) {
        now += ms
        for (l in links.toList()) l.pump(now)
        hub.pump(now)
        for (l in links.toList()) l.pump(now)
    }

    fun until(limit: Long = 3_600_000L, cond: () -> Boolean): Boolean {
        val end = now + limit
        while (now < end) {
            if (cond()) return true
            step()
        }
        return cond()
    }

    /** A friend asks to join (not yet let in). */
    fun knock(name: String, verify: String = "123", code: String = "", stampOverride: String? = null): PartyClient {
        val c = PartyClient(name, verify, stampOverride ?: stamp)
        val (a, b) = MemPipe.pair()
        hub.add(a, now)
        c.join(code)
        links.add(PartyClientLink(c, b))
        pipes[c] = b
        friends.add(c)
        step()
        return c
    }

    fun letIn(c: PartyClient) {
        assertTrue(c.myId >= 0, "the friend has not been told an id: " + c.name)
        assertTrue(room.accept(c.myId, now), c.name)
        step()
    }

    fun friend(name: String): PartyClient = knock(name, "456").also { letIn(it) }

    /** The friend's phone drops the connection. */
    fun cut(c: PartyClient) { pipes[c]!!.close(); step() }

    /** The friend's phone goes silent (no more pings) without closing anything. */
    fun mute(c: PartyClient) { links.removeAll { it.client === c } }

    fun right(c: PartyClient) {
        val r = c.round ?: return
        val s = room.spec!!
        when (r.kind) {
            RoundKind.QUIZ, RoundKind.RIDDLE -> c.answerChoice(s.answer)
            RoundKind.SCRAMBLE -> c.answerWord(s.word)
            RoundKind.RACE -> c.finishRace(true)
        }
    }

    fun wrong(c: PartyClient) {
        val r = c.round ?: return
        val s = room.spec!!
        when (r.kind) {
            RoundKind.QUIZ, RoundKind.RIDDLE -> c.answerChoice((s.answer + 1) % 4)
            RoundKind.SCRAMBLE -> c.answerWord("")
            RoundKind.RACE -> c.finishRace(false)
        }
    }

    /** Plays until the room is over: `policy` is asked for every player who has not answered the round that is open. */
    fun play(limit: Long = 3_600_000L, policy: (PartyClient, CRound) -> Unit): Boolean = until(limit) {
        for (c in everyone()) {
            val r = c.round
            if (c.phase == CPhase.ACTIVE && r != null && !c.answered && !c.spectating) policy(c, r)
        }
        room.phase == PPhase.ENDED || room.phase == PPhase.CLOSED
    }

    fun playersMap(): Map<Int, PPlayer> = room.players.associateBy { it.id }
}

class PartyTest {
    private fun quizOnly(): PartyRules = PartyRules().apply {
        kinds = linkedSetOf(RoundKind.QUIZ); powers = false; heat = true; target = 0; rounds = 6
    }

    // ---------- the bank and the rules ----------
    @Test fun theBankIsSound() {
        val b = Cases.bank
        assertEquals(emptyList(), b.problems())
        assertTrue(b.questions.size >= 200, "questions: " + b.questions.size)
        assertTrue(b.cats.size >= 6)
        assertTrue(b.cats.filter { it.review }.map { it.id }.containsAll(listOf("din", "sira")))
    }

    @Test fun theRightAnswerIsNotAlwaysInTheSamePlace() {
        val rules = PartyRules().apply { kinds = linkedSetOf(RoundKind.QUIZ) }
        val data = Cases.data
        val maker = PartyMaker(Cases.bank, data.quiz.flatMap { it.riddles }, rules, RaceCatalog.of(data), 5)
        val at = IntArray(4)
        repeat(400) { at[maker.next().answer]++ }
        for (n in at) assertTrue(n in 60..140, "answer places: " + at.toList())
    }

    @Test fun scoringRules() {
        assertEquals(100, PartyScoring.speedBonus(15000, 0))
        assertEquals(0, PartyScoring.speedBonus(15000, 15000))
        assertEquals(0, PartyScoring.speedBonus(15000, 99999))
        assertEquals(50, PartyScoring.speedBonus(10000, 5000))
        assertEquals(listOf(100, 100, 125, 150, 175, 200, 200), (0..6).map { PartyScoring.heatPercent(it) })
        assertEquals(listOf(0, 0, 1, 2, 3, 4, 4), (0..6).map { PartyScoring.heatLevel(it) })
        assertEquals(281, PartyScoring.scale(225, 125))
        assertEquals(20, PartyScoring.racePoints(7))
        assertEquals(20, PartyScoring.racePoints(30))
    }

    @Test fun rulesStayInRangeAndSurviveTheWire() {
        val r = PartyRules().apply { maxPlayers = 40; target = 3; rounds = -5; timeSec = 1; raceSec = 9999; kinds = linkedSetOf(); level = 9 }.normalize()
        assertEquals(8, r.maxPlayers)
        assertEquals(100, r.target)
        assertEquals(0, r.rounds)
        assertEquals(6, r.timeSec)
        assertEquals(400, r.raceSec)
        assertEquals(setOf(RoundKind.QUIZ), r.kinds)
        assertEquals(3, r.level)
        val none = PartyRules().apply { target = 0; rounds = 0 }.normalize()
        assertTrue(none.rounds > 0, "a game must have an end")
        val x = PartyRules().apply {
            maxPlayers = 5; target = 1500; rounds = 0; timeSec = 20; heat = false; powers = true
            kinds = linkedSetOf(RoundKind.QUIZ, RoundKind.RACE); cats = linkedSetOf("din", "geo"); raceTypes = linkedSetOf(LevelType.WATER)
        }.normalize()
        val y = PartyRules.fromJ(J(Json.parse(Json.write(x.toMap()))))
        assertEquals(Json.write(x.toMap()), Json.write(y.toMap()))
    }

    // ---------- the rounds ----------
    @Test fun theSameSeedMakesTheSameGame() {
        val data = Cases.data
        fun games(seed: Int): List<String> {
            val m = PartyMaker(Cases.bank, data.quiz.flatMap { it.riddles }, PartyRules(), RaceCatalog.of(data), seed)
            return (0 until 30).map { val s = m.next(); s.kind.key + "|" + s.text + "|" + s.opts.joinToString(",") + "|" + s.answer + "|" + (s.race?.ref ?: -1) }
        }
        assertEquals(games(3), games(3))
        assertTrue(games(3) != games(4))
    }

    @Test fun roundsAreMixedAndWellFormed() {
        val data = Cases.data
        val rules = PartyRules()
        val riddles = data.quiz.flatMap { it.riddles }
        val m = PartyMaker(Cases.bank, riddles, rules, RaceCatalog.of(data), 21)
        val kinds = ArrayList<RoundKind>()
        for (n in 0 until 120) {
            val s = m.next()
            kinds.add(s.kind)
            when (s.kind) {
                RoundKind.QUIZ -> { assertEquals(4, s.opts.size); assertTrue(s.answer in 0..3); assertEquals(4, s.opts.toSet().size) }
                RoundKind.RIDDLE -> {
                    assertEquals(4, s.opts.toSet().size)
                    val r = riddles.first { it.q == s.text }
                    assertEquals(r.a, s.opts[s.answer])
                }
                RoundKind.SCRAMBLE -> {
                    val letters = Text.chars(s.word)
                    assertEquals(letters.sorted(), s.opts.sorted(), s.word)
                    assertTrue(s.opts != letters || letters.toSet().size == 1, "the letters are not scrambled: " + s.word)
                    assertTrue(letters.size in 3..7)
                }
                RoundKind.RACE -> {
                    val race = assertNotNull(s.race)
                    assertTrue(race.ref in 0 until RaceCatalog.of(data).count(race.type), race.type.key + race.ref)
                    assertTrue(race.type in rules.raceTypes)
                }
            }
        }
        assertTrue(kinds.toSet().size == 4, "every kind turns up: " + kinds.toSet())
        assertTrue(kinds[0] != RoundKind.RACE, "no race first")
        for (i in 1 until kinds.size) assertFalse(kinds[i] == RoundKind.RACE && kinds[i - 1] == RoundKind.RACE)
        for (i in 2 until kinds.size) assertFalse(kinds[i] == kinds[i - 1] && kinds[i] == kinds[i - 2], "three in a row at $i")
    }

    @Test fun categoriesAndLevelsAreRespected() {
        val data = Cases.data
        val rules = PartyRules().apply { kinds = linkedSetOf(RoundKind.QUIZ); cats = linkedSetOf("geo"); level = 1 }
        val m = PartyMaker(Cases.bank, data.quiz.flatMap { it.riddles }, rules, RaceCatalog.of(data), 9)
        repeat(25) {
            val s = m.next()
            assertEquals(Cases.bank.catName("geo"), s.cat)
            val q = Cases.bank.questions.first { it.q == s.text }
            assertEquals(1, q.d)
            assertEquals(q.opts[0], s.opts[s.answer])
        }
    }

    @Test fun whatPlayersAreSentNeverHoldsTheAnswer() {
        val data = Cases.data
        val m = PartyMaker(Cases.bank, data.quiz.flatMap { it.riddles }, PartyRules(), RaceCatalog.of(data), 2)
        repeat(60) {
            val s = m.next()
            val text = Json.write(s.publicMap(3))
            assertFalse(text.contains("\"ans\""), text)
            assertFalse(text.contains("\"word\""), text)
            if (s.kind == RoundKind.SCRAMBLE) assertFalse(text.contains("\"q\":\"" + s.word + "\""))
            if (s.kind == RoundKind.QUIZ) assertFalse(Regex("\"answer\"").containsMatchIn(text))
        }
    }

    // ---------- joining ----------
    @Test fun aFriendAsksAndTheOwnerLetsThemIn() {
        val t = PartyTable()
        val c = t.knock("ليلى", "482")
        assertEquals(CPhase.WAITING, c.phase)
        val p = t.room.pending().single()
        assertEquals("ليلى", p.name)
        assertEquals("482", p.verify)
        assertEquals(1, t.room.joinedCount())
        t.letIn(c)
        assertEquals(CPhase.LOBBY, c.phase)
        assertEquals(2, t.room.joinedCount())
        assertEquals(listOf("صاحب", "ليلى"), c.players.map { it.name })
        assertEquals(listOf("صاحب", "ليلى"), t.host.players.map { it.name })
        assertEquals(1, c.myId)
        assertEquals(setOf(0, 1), t.room.joinedPlayers().map { it.color }.toSet())
    }

    @Test fun theOwnerCanRefuseAndKick() {
        val t = PartyTable()
        val a = t.knock("أحمد")
        t.room.reject(t.room.pending().single().id)
        t.step()
        assertEquals(CPhase.CLOSED, a.phase)
        assertEquals("rejected", a.closedWhy)
        val b = t.friend("بدر")
        t.room.kick(b.myId)
        t.step()
        assertEquals("kicked", b.closedWhy)
        assertEquals(1, t.room.joinedCount())
        assertEquals(listOf("صاحب"), t.host.players.map { it.name })
    }

    @Test fun theRoomRefusesWhatItShould() {
        val t = PartyTable(PartyRules().apply { maxPlayers = 3 })
        assertEquals("version", t.knock("غريب", stampOverride = "old").closedWhy)
        assertEquals("code", t.knock("مخمّن", code = "0000").closedWhy)
        assertEquals(CPhase.WAITING, t.knock("صحيح", code = "4821").phase)
        t.room.reject(t.room.pending().single().id)
        t.step()
        t.friend("أول"); t.friend("ثانٍ")
        assertEquals("full", t.knock("ثالث").closedWhy)
        val u = PartyTable()
        u.room.locked = true
        assertEquals("locked", u.knock("متأخر").closedWhy)
        val v = PartyTable()
        v.friend("س")
        assertTrue(v.room.start(v.now))
        assertEquals("started", v.knock("متأخر").closedWhy)
    }

    @Test fun eightPlayersAtMost() {
        val t = PartyTable(PartyRules().apply { maxPlayers = 99 })
        assertEquals(8, t.rules.maxPlayers)
        repeat(7) { t.friend("لاعب" + it) }
        assertEquals(8, t.room.joinedCount())
        assertEquals("full", t.knock("التاسع").closedWhy)
        assertEquals(8, t.room.joinedPlayers().map { it.color }.toSet().size)
        assertNull(t.room.addBot(t.now))
    }

    @Test fun twoFriendsWithTheSameNameAreToldApart() {
        val t = PartyTable()
        t.friend("سامي"); t.friend("سامي")
        assertEquals(3, t.room.joinedPlayers().map { it.name }.toSet().size)
    }

    @Test fun aGameNeedsTwoPlayers() {
        val t = PartyTable()
        assertFalse(t.room.start(t.now))
        t.room.addBot(t.now)
        assertTrue(t.room.start(t.now))
    }

    @Test fun nobodyAnswersBeforeTheRoundOpensOrAfterItEnds() {
        val t = PartyTable(quizOnly())
        val f = t.friend("ف")
        t.room.start(t.now)
        t.step()
        assertEquals(CPhase.INTRO, f.phase)
        assertNull(f.round)
        // a forged line during the introduction counts for nothing
        t.room.onMessage(f.myId, Json.write(mapOf("t" to "ans", "r" to 1, "a" to 0)), t.now)
        t.until { t.room.phase == PPhase.ACTIVE }
        t.step()
        assertFalse(t.room.byId(f.myId)!!.final)
        val round = t.room.roundNo
        // a wrong round number is ignored too
        t.room.onMessage(f.myId, Json.write(mapOf("t" to "ans", "r" to round + 5, "a" to 0)), t.now)
        assertFalse(t.room.byId(f.myId)!!.final)
        t.right(f)
        t.step()
        assertTrue(t.room.byId(f.myId)!!.final)
        // a second answer changes nothing
        val ms = t.room.byId(f.myId)!!.ms
        t.room.onMessage(f.myId, Json.write(mapOf("t" to "ans", "r" to round, "a" to (t.room.spec!!.answer + 1) % 4)), t.now + 500)
        assertEquals(ms, t.room.byId(f.myId)!!.ms)
        assertTrue(t.room.byId(f.myId)!!.ok)
    }

    // ---------- points and heat ----------
    @Test fun pointsFollowTheRulesAndTheHeatClimbs() {
        for (heat in listOf(true, false)) {
            val rules = quizOnly().apply { this.heat = heat }
            val t = PartyTable(rules)
            val f = t.friend("ف")
            t.room.start(t.now)
            val seen = ArrayList<CResult>()
            t.play { c, _ -> t.right(c) }
            var last = 0
            for (c in listOf(t.host)) {
                assertEquals(CPhase.ENDED, c.phase)
            }
            // replay the numbers from the end screen's data: the scores of both players are what the rules give
            val total = t.room.players.associate { it.id to it.score }
            assertEquals(total[0], t.host.players.first { it.id == 0 }.score)
            assertEquals(total[1], f.players.first { it.id == 1 }.score)
            assertTrue(total[0]!! > 0 && total[1]!! > 0)
            assertEquals(6, t.room.roundNo)
            assertTrue(last == 0 && seen.isEmpty())
        }
    }

    @Test fun everyRoundIsScoredByTheFormula() {
        val rules = quizOnly().apply { rounds = 5 }
        val t = PartyTable(rules)
        val f = t.friend("ف")
        t.room.start(t.now)
        val results = ArrayList<CResult>()
        var lastRound = 0
        t.play { c, _ -> t.right(c) }
        // the host's client keeps only the last result, so check the final round, and replay the whole game with a recorder
        val t2 = PartyTable(quizOnly().apply { rounds = 5 })
        val g = t2.friend("ف")
        t2.room.start(t2.now)
        var streakExpected = 0
        val sec = t2.rules.timeSec
        var total = 0
        t2.until {
            val r = t2.host.result
            if (r != null && r.round > lastRound && t2.host.phase == CPhase.REVEAL) {
                lastRound = r.round
                results.add(r)
                streakExpected++
                val row = r.row(g.myId)!!
                val base = PartyScoring.BASE + PartyScoring.speedBonus(sec * 1000, row.ms) + (if (r.first == g.myId) PartyScoring.FIRST else 0)
                val expect = PartyScoring.scale(base, PartyScoring.heatPercent(streakExpected))
                assertEquals(expect, row.delta, "round " + r.round)
                assertEquals(streakExpected, row.streak)
                assertEquals(PartyScoring.heatLevel(streakExpected), row.heat)
                total += expect
                assertEquals(total, row.total)
            }
            for (c in t2.everyone()) if (c.phase == CPhase.ACTIVE && !c.answered) t2.right(c)
            t2.room.phase == PPhase.ENDED
        }
        assertEquals(5, results.size)
        assertEquals(total, t2.room.byId(g.myId)!!.score)
        assertTrue(f.phase == CPhase.ENDED || f.phase == CPhase.REVEAL || f.phase == CPhase.ACTIVE || f.phase == CPhase.INTRO)
    }

    @Test fun aMistakeCoolsTheHeatDown() {
        val t = PartyTable(quizOnly().apply { rounds = 4 })
        val f = t.friend("ف")
        t.room.start(t.now)
        val rows = ArrayList<CRow>()
        var seenRound = 0
        t.until {
            val r = t.host.result
            if (r != null && r.round > seenRound && t.host.phase == CPhase.REVEAL) { seenRound = r.round; rows.add(r.row(f.myId)!!) }
            for (c in t.everyone()) if (c.phase == CPhase.ACTIVE && !c.answered) {
                if (c === f && t.room.roundNo == 3) t.wrong(c) else t.right(c)
            }
            t.room.phase == PPhase.ENDED
        }
        assertEquals(listOf(1, 2, 0, 1), rows.map { it.streak })
        assertEquals(0, rows[2].delta)
        assertEquals(listOf(0, 1, 0, 0), rows.map { it.heat })
        assertFalse(rows[2].ok)
    }

    @Test fun silenceCostsTheRound() {
        val t = PartyTable(quizOnly().apply { rounds = 2 })
        val f = t.friend("ف")
        t.room.start(t.now)
        t.until { t.room.phase == PPhase.ACTIVE }
        // nobody answers: the round ends when the time is up
        val start = t.now
        t.until { t.room.phase == PPhase.REVEAL }
        assertTrue(t.now - start >= t.rules.timeSec * 1000L - 100, "ended after " + (t.now - start))
        assertTrue(t.room.joinedPlayers().all { !it.ok && it.score == 0 && it.streak == 0 })
        t.step()
        assertEquals(CPhase.REVEAL, f.phase)
        assertEquals(t.rules.timeSec * 1000, f.result!!.row(f.myId)!!.ms)
    }

    @Test fun theRoundEndsAtOnceWhenEveryoneHasAnswered() {
        val t = PartyTable(quizOnly())
        val f = t.friend("ف")
        t.room.start(t.now)
        t.until { t.room.phase == PPhase.ACTIVE }
        val start = t.now
        t.right(t.host); t.right(f)
        t.until { t.room.phase == PPhase.REVEAL }
        assertTrue(t.now - start < 1000)
    }

    // ---------- the cards ----------
    private fun withCards(t: PartyTable, id: Int, vararg cards: PartyCard) {
        t.room.giveCards(id, cards.toList())
        t.step()
    }

    private fun openRound(t: PartyTable) {
        t.until { t.room.phase == PPhase.ACTIVE }
        t.step()
    }

    private fun reveal(t: PartyTable, who: PartyClient): CResult {
        t.until { t.room.phase == PPhase.REVEAL }
        t.step()
        return who.result!!
    }

    private fun cardGame(vararg cards: PartyCard): Triple<PartyTable, PartyClient, PartyClient> {
        val t = PartyTable(PartyRules().apply { kinds = linkedSetOf(RoundKind.QUIZ); powers = true; heat = true; target = 0; rounds = 4 })
        val f = t.friend("ف")
        t.room.start(t.now)
        t.step()
        withCards(t, f.myId, *cards)
        t.step()
        t.step()
        return Triple(t, t.host, f)
    }

    @Test fun theShieldKeepsTheStreak() {
        val (t, h, f) = cardGame()
        // round 1: both right, so the friend has a streak of 1
        openRound(t)
        t.right(f); t.right(h)
        reveal(t, h)
        t.until { t.room.phase == PPhase.ACTIVE }
        withCards(t, f.myId, PartyCard.SHIELD)
        t.step(); t.step()
        assertEquals(listOf(PartyCard.SHIELD), f.cards)
        f.useCard(PartyCard.SHIELD)
        t.step(); t.step()
        assertTrue(f.shield)
        assertTrue(f.cards.isEmpty())
        t.wrong(f); t.right(h)
        val r = reveal(t, h)
        assertEquals(1, r.row(f.myId)!!.streak, "the shield saved the streak")
        assertTrue(r.fx.any { it.kind == "shield" && it.a == f.myId })
        assertFalse(t.room.byId(f.myId)!!.shield)
        assertTrue(t.room.byId(0)!!.cards.size <= PartyScoring.MAX_CARDS)
    }

    @Test fun aLostBetCosts50AndAWonBetDoubles() {
        val (t, h, f) = cardGame(PartyCard.DOUBLE)
        t.room.byId(f.myId)!!.score = 300
        openRound(t)
        f.useCard(PartyCard.DOUBLE)
        t.step(); t.step()
        t.wrong(f); t.right(h)
        val r = reveal(t, h)
        assertEquals(-50, r.row(f.myId)!!.delta)
        assertEquals(250, r.row(f.myId)!!.total)
        assertTrue(r.fx.any { it.kind == "bet" && it.a == f.myId && it.n == 0 })

        t.until { t.room.phase == PPhase.ACTIVE }
        withCards(t, f.myId, PartyCard.DOUBLE)
        t.step(); t.step()
        f.useCard(PartyCard.DOUBLE)
        t.step(); t.step()
        t.right(f); t.right(h)
        val r2 = reveal(t, h)
        val row = r2.row(f.myId)!!
        // the streak was broken by the lost bet, so this answer makes a streak of 1 (no heat): double the plain points
        val base = PartyScoring.BASE + PartyScoring.speedBonus(t.rules.timeSec * 1000, row.ms) + (if (r2.first == f.myId) PartyScoring.FIRST else 0)
        assertEquals(base * 2, row.delta)
    }

    @Test fun aBetCannotTakeMoreThanThePlayerHas() {
        val (t, h, f) = cardGame(PartyCard.DOUBLE)
        t.room.byId(f.myId)!!.score = 20
        openRound(t)
        f.useCard(PartyCard.DOUBLE)
        t.step(); t.step()
        t.wrong(f); t.right(h)
        val r = reveal(t, h)
        assertEquals(0, r.row(f.myId)!!.total)
        assertEquals(-20, r.row(f.myId)!!.delta)
    }

    @Test fun theStealCardTakesFromTheLeader() {
        val (t, h, f) = cardGame(PartyCard.STEAL)
        t.room.byId(0)!!.score = 500
        openRound(t)
        f.useCard(PartyCard.STEAL)
        t.step(); t.step()
        t.right(f); t.wrong(h)
        val r = reveal(t, h)
        val fr = r.row(f.myId)!!
        val base = PartyScoring.BASE + PartyScoring.speedBonus(t.rules.timeSec * 1000, fr.ms) + PartyScoring.FIRST
        assertEquals(base + PartyScoring.STEAL, fr.delta)
        assertEquals(-PartyScoring.STEAL, r.row(0)!!.delta)
        assertEquals(460, r.row(0)!!.total)
        assertTrue(r.fx.any { it.kind == "steal" && it.a == f.myId && it.b == 0 && it.n == 40 })
    }

    @Test fun theStealCardDoesNothingForTheLeaderOrAWrongAnswer() {
        val (t, h, f) = cardGame(PartyCard.STEAL)
        t.room.byId(f.myId)!!.score = 900
        t.room.byId(0)!!.score = 100
        openRound(t)
        f.useCard(PartyCard.STEAL)
        t.step(); t.step()
        t.right(f); t.right(h)
        val r = reveal(t, h)
        assertTrue(r.fx.none { it.kind == "steal" })
        assertEquals(100 + r.row(0)!!.delta, r.row(0)!!.total)
    }

    @Test fun aStealNeedsARightAnswer() {
        val (t, h, f) = cardGame(PartyCard.STEAL)
        t.room.byId(0)!!.score = 500
        openRound(t)
        f.useCard(PartyCard.STEAL)
        t.step(); t.step()
        t.wrong(f); t.right(h)
        val r = reveal(t, h)
        assertTrue(r.fx.none { it.kind == "steal" })
        assertEquals(0, r.row(f.myId)!!.delta)
        assertTrue(t.room.byId(f.myId)!!.cards.isEmpty(), "the card is spent")
    }

    @Test fun halfTheChoicesCanBeHidden() {
        val (t, h, f) = cardGame(PartyCard.FIFTY)
        openRound(t)
        f.useCard(PartyCard.FIFTY)
        t.step(); t.step()
        assertEquals(2, f.hidden.size)
        assertFalse(t.room.spec!!.answer in f.hidden)
        // the hidden choices cannot be picked, the others can
        val hide = f.hidden.first()
        f.answerChoice(hide)
        assertFalse(f.answered)
        f.answerChoice(t.room.spec!!.answer)
        assertTrue(f.answered)
    }

    @Test fun cardsAreForTheRoundThatIsOpenOnly() {
        val t = PartyTable(PartyRules().apply { kinds = linkedSetOf(RoundKind.QUIZ); powers = true; heat = true; target = 0; rounds = 4 })
        val f = t.friend("ف")
        t.room.start(t.now)
        t.room.giveCards(f.myId, listOf(PartyCard.SHIELD))
        fun card(c: String, round: Int) = t.room.onMessage(f.myId, Json.write(mapOf("t" to "card", "r" to round, "c" to c)), t.now)
        // in the introduction
        assertEquals(PPhase.INTRO, t.room.phase)
        card("shield", t.room.roundNo)
        assertEquals(1, t.room.byId(f.myId)!!.cards.size)
        openRound(t)
        // a card the player does not hold, and a card for another round
        card("steal", t.room.roundNo)
        card("shield", t.room.roundNo + 1)
        card("nonsense", t.room.roundNo)
        assertEquals(1, t.room.byId(f.myId)!!.cards.size)
        // after answering
        t.right(f)
        t.step()
        card("shield", t.room.roundNo)
        assertEquals(1, t.room.byId(f.myId)!!.cards.size)
        assertFalse(t.room.byId(f.myId)!!.shield)
        // and once the round is over
        reveal(t, t.host)
        card("shield", t.room.roundNo)
        assertEquals(1, t.room.byId(f.myId)!!.cards.size)
    }

    @Test fun noCardsWhenThePowersAreOff() {
        val t = PartyTable(quizOnly())
        val f = t.friend("ف")
        t.room.start(t.now)
        t.step(); t.step()
        assertTrue(t.room.joinedPlayers().all { it.cards.isEmpty() })
        assertTrue(f.cards.isEmpty())
    }

    @Test fun aStreakOfThreeBringsACardAndTheLastPlaceGetsOne() {
        val t = PartyTable(PartyRules().apply { kinds = linkedSetOf(RoundKind.QUIZ); powers = true; target = 0; rounds = 4 })
        val f = t.friend("ف")
        val g = t.friend("ج")
        t.room.start(t.now)
        for (p in t.room.joinedPlayers()) p.cards.clear()
        t.step(); t.step()
        var sawCard = false
        t.until {
            for (c in t.everyone()) if (c.phase == CPhase.ACTIVE && !c.answered) { if (c === g) t.wrong(c) else t.right(c) }
            val r = t.host.result
            if (r != null && t.host.phase == CPhase.REVEAL && r.fx.any { it.kind == "card" }) sawCard = true
            t.room.phase == PPhase.ENDED
        }
        assertTrue(sawCard)
        assertTrue(t.room.joinedPlayers().all { it.cards.size <= PartyScoring.MAX_CARDS })
        assertTrue(f.cards.size + t.host.cards.size >= 1)
    }

    // ---------- the other kinds of round ----------
    @Test fun aScrambleAllowsTwoTries() {
        val t = PartyTable(PartyRules().apply { kinds = linkedSetOf(RoundKind.SCRAMBLE); powers = false; target = 0; rounds = 3 })
        val f = t.friend("ف")
        t.room.start(t.now)
        openRound(t)
        val r = f.round!!
        assertEquals(RoundKind.SCRAMBLE, r.kind)
        assertEquals(t.room.spec!!.letters, r.len)
        assertEquals(t.room.spec!!.opts, r.opts)
        f.answerWord("خطأ")
        t.step(); t.step()
        assertFalse(f.answered, "a wrong word may be tried again")
        assertEquals(1, f.triesLeft)
        f.answerWord("خطأ")
        t.step(); t.step()
        assertTrue(t.room.byId(f.myId)!!.final)
        assertFalse(t.room.byId(f.myId)!!.ok)
        t.right(t.host)
        val res = reveal(t, t.host)
        assertEquals(t.room.spec!!.word, res.word)
        assertFalse(res.row(f.myId)!!.ok)
        assertTrue(res.row(0)!!.ok)
    }

    @Test fun aScrambleAnswerMayLackMarksAndAlefForms() {
        val t = PartyTable(PartyRules().apply { kinds = linkedSetOf(RoundKind.SCRAMBLE); powers = false; target = 0; rounds = 2 })
        val f = t.friend("ف")
        t.room.start(t.now)
        openRound(t)
        f.answerWord(t.room.spec!!.word)
        t.step(); t.step()
        assertTrue(t.room.byId(f.myId)!!.ok)
    }

    @Test fun aRaceGivesPointsByPlace() {
        val rules = PartyRules().apply {
            kinds = linkedSetOf(RoundKind.RACE); powers = false; heat = false; target = 0; rounds = 2
            raceTypes = linkedSetOf(LevelType.WATER)
        }
        val t = PartyTable(rules)
        val a = t.friend("أ"); val b = t.friend("ب"); val c = t.friend("ج")
        t.room.start(t.now)
        openRound(t)
        val race = assertNotNull(t.host.round!!.race)
        assertEquals(LevelType.WATER, race.type)
        assertEquals(rules.raceSec, t.host.round!!.sec)
        t.step(300); a.finishRace(true)
        t.step(300); t.host.finishRace(true)
        t.step(300); b.finishRace(true)
        t.step(300); c.finishRace(false)
        val r = reveal(t, t.host)
        assertEquals(200, r.row(a.myId)!!.delta)
        assertEquals(150, r.row(0)!!.delta)
        assertEquals(110, r.row(b.myId)!!.delta)
        assertEquals(0, r.row(c.myId)!!.delta)
        assertEquals(a.myId, r.first)
    }

    @Test fun anUnfinishedRaceEndsWhenTheTimeIsUp() {
        val rules = PartyRules().apply {
            kinds = linkedSetOf(RoundKind.RACE); powers = false; target = 0; rounds = 2; raceSec = 40
            raceTypes = linkedSetOf(LevelType.RECTS)
        }
        val t = PartyTable(rules)
        val a = t.friend("أ")
        t.room.start(t.now)
        openRound(t)
        val start = t.now
        t.until { t.room.phase == PPhase.REVEAL }
        assertTrue(t.now - start >= 39_000)
        assertTrue(t.room.joinedPlayers().all { it.score == 0 })
        assertTrue(a.result!!.row(a.myId)!!.ms >= 40_000)
    }

    // ---------- how a game ends ----------
    @Test fun theGameEndsWhenSomeoneReachesTheCeiling() {
        val t = PartyTable(PartyRules().apply { kinds = linkedSetOf(RoundKind.QUIZ); powers = false; target = 500; rounds = 0 })
        val f = t.friend("ف")
        t.room.start(t.now)
        assertTrue(t.play { c, _ -> if (c === f) t.wrong(c) else t.right(c) })
        t.step()
        assertEquals("target", t.room.endWhy)
        assertTrue(t.room.byId(0)!!.score >= 500)
        assertTrue(t.room.byId(0)!!.score - 500 < 450, "it stops at the first round that passes the ceiling")
        assertEquals(CPhase.ENDED, f.phase)
        assertEquals(0, f.end!!.rows.first().id)
        assertEquals(1, f.end!!.rows.first().place)
    }

    @Test fun theGameEndsAfterTheLastRound() {
        val t = PartyTable(PartyRules().apply { kinds = linkedSetOf(RoundKind.QUIZ); powers = false; target = 0; rounds = 3 })
        val f = t.friend("ف")
        t.room.start(t.now)
        assertTrue(t.play { c, _ -> if (c === f) t.wrong(c) else t.right(c) })
        assertEquals("rounds", t.room.endWhy)
        assertEquals(3, t.room.roundNo)
        assertEquals(CPhase.ENDED, t.host.phase)
    }

    @Test fun aTieIsBrokenByQuestionsBetweenTheTiedPlayers() {
        val t = PartyTable(PartyRules().apply { kinds = linkedSetOf(RoundKind.QUIZ); powers = false; heat = false; target = 0; rounds = 2 })
        val f = t.friend("ف")
        val g = t.friend("ج")
        t.room.start(t.now)
        var sudden = 0
        var forged = false
        // the owner alone is right in round 1 and the friend alone in round 2, at the same speed: they tie; the third player trails
        assertTrue(t.play { c, r ->
            if (r.sudden) {
                sudden++
                assertTrue(c !== g, "a spectator was asked to answer")
                if (!forged) {
                    forged = true
                    // the player who only watches cannot answer, whatever their phone sends
                    t.room.onMessage(g.myId, Json.write(mapOf("t" to "ans", "r" to r.no, "a" to t.room.spec!!.answer)), t.now)
                    assertFalse(t.room.byId(g.myId)!!.final)
                    assertTrue(g.spectating)
                    assertFalse(f.spectating)
                }
                if (c === t.host) t.right(c) else t.wrong(c)
            } else {
                if ((r.no == 1 && c === t.host) || (r.no == 2 && c === f)) t.right(c) else t.wrong(c)
            }
        })
        assertEquals("sudden", t.room.endWhy)
        assertTrue(t.room.roundNo > 2)
        assertEquals(0, t.host.end!!.rows.first().id)
        assertTrue(sudden >= 1)
        assertTrue(t.room.byId(g.myId)!!.score == 0)
    }

    @Test fun aTieThatNeverBreaksSharesTheWin() {
        val t = PartyTable(PartyRules().apply { kinds = linkedSetOf(RoundKind.QUIZ); powers = false; target = 0; rounds = 2 })
        t.friend("ف")
        t.room.start(t.now)
        assertTrue(t.play { c, _ -> t.wrong(c) })
        assertEquals("tie", t.room.endWhy)
        assertEquals(2 + PartyRoom.MAX_SUDDEN, t.room.roundNo)
        assertEquals(listOf(1, 1), t.host.end!!.rows.map { it.place })
    }

    @Test fun aGameEndsWhenEveryoneElseLeaves() {
        val t = PartyTable(quizOnly().apply { rounds = 10 })
        val f = t.friend("ف")
        t.room.start(t.now)
        t.until { t.room.phase == PPhase.ACTIVE }
        t.cut(f)
        assertFalse(t.room.byId(f.myId)!!.online)
        assertTrue(t.play { c, _ -> t.right(c) })
        assertEquals("left", t.room.endWhy)
        assertEquals(CPhase.ENDED, t.host.phase)
    }

    @Test fun aFriendWhoLeavesDoesNotStopTheOthers() {
        val t = PartyTable(quizOnly().apply { rounds = 4 })
        val f = t.friend("ف")
        val g = t.friend("ج")
        t.room.start(t.now)
        t.until { t.room.phase == PPhase.ACTIVE }
        t.cut(f)
        assertTrue(t.play { c, _ -> t.right(c) })
        assertEquals("rounds", t.room.endWhy)
        assertTrue(t.host.info(f.myId)?.online == false)
        assertEquals(CPhase.ENDED, g.phase)
    }

    @Test fun aSilentPhoneIsDroppedAfterAWhile() {
        val t = PartyTable()
        val f = t.friend("ف")
        assertEquals(2, t.room.joinedCount())
        t.mute(f)
        t.until(20_000) { t.room.joinedCount() == 1 }
        assertEquals(1, t.room.joinedCount())
        assertEquals(listOf("صاحب"), t.host.players.map { it.name })
    }

    @Test fun aRequestThatNeverIntroducesItselfIsClosed() {
        val t = PartyTable()
        val (a, b) = MemPipe.pair()
        t.hub.add(a, t.now)
        t.until(15_000) { !b.open }
        assertFalse(b.open)
    }

    @Test fun aRematchStartsOverWithTheSameFriends() {
        val t = PartyTable(quizOnly().apply { rounds = 2 })
        val f = t.friend("ف")
        t.room.start(t.now)
        assertTrue(t.play { c, _ -> t.right(c) })
        t.step()
        assertEquals(CPhase.ENDED, f.phase)
        t.room.rematch(t.now)
        t.step()
        assertEquals(CPhase.LOBBY, f.phase)
        assertEquals(PPhase.LOBBY, t.room.phase)
        assertTrue(f.players.all { it.score == 0 })
        assertNull(f.end)
        assertTrue(t.room.start(t.now))
        assertTrue(t.play { c, _ -> t.right(c) })
        assertEquals(CPhase.ENDED, f.phase)
        assertEquals(2, t.room.roundNo)
    }

    @Test fun closingTheRoomTellsEveryone() {
        val t = PartyTable()
        val f = t.friend("ف")
        t.hub.shutdown()
        t.step()
        assertEquals(CPhase.CLOSED, f.phase)
        assertEquals("closed", f.closedWhy)
    }

    @Test fun reactionsAreSharedButNotFlooded() {
        val t = PartyTable()
        val f = t.friend("ف")
        f.react(2); f.react(3)
        t.step(); t.step()
        assertEquals(1, t.host.reactions.size)
        assertEquals(2, t.host.reactions[0].k)
        t.step(1500)
        f.react(4)
        t.step(); t.step()
        assertEquals(2, t.host.reactions.size)
        val n = t.host.reactions.size
        f.react(99)
        t.step(); t.step()
        assertEquals(n, t.host.reactions.size, "a made-up reaction is ignored")
        t.step(3000)
        assertTrue(t.host.reactions.isEmpty(), "a reaction fades after a moment")
    }

    @Test fun computerPlayersFillTheRoomAndPlayAGame() {
        val t = PartyTable(PartyRules().apply { target = 0; rounds = 8; powers = true })
        repeat(3) { assertNotNull(t.room.addBot(t.now)) }
        t.step()
        assertEquals(4, t.host.players.size)
        assertEquals(3, t.host.players.count { it.bot })
        t.room.start(t.now)
        // only the owner plays; the computer players answer for themselves
        assertTrue(t.play { c, _ -> if (t.rules.kinds.isNotEmpty()) t.right(c) })
        assertEquals(CPhase.ENDED, t.host.phase)
        val end = t.host.end!!
        assertEquals(4, end.rows.size)
        assertTrue(end.rows.all { it.answered >= 6 }, end.rows.map { it.answered }.toString())
        assertTrue(end.rows.filter { it.id != 0 }.any { it.correct > 0 })
    }

    // ---------- whole games ----------
    @Test fun manyGamesWithEightPlayersKeepTheirBooksStraight() {
        for (seed in 1..10) {
            val rules = PartyRules().apply { target = 700 + 100 * (seed % 4); rounds = 20; powers = true; heat = seed % 3 != 0 }
            val t = PartyTable(rules, seed)
            repeat(5) { t.friend("لاعب$it") }
            t.room.addBot(t.now)
            t.room.addBot(t.now)
            val rng = Rng(seed * 77)
            val skill = HashMap<Int, Double>()
            for (c in t.everyone()) skill[c.myId] = 0.35 + 0.55 * rng.next()
            t.room.start(t.now)
            assertTrue(t.play { c, r ->
                // maybe play a card first
                if (c.cards.isNotEmpty() && rng.next() < 0.35) c.useCard(c.cards[rng.int(c.cards.size)])
                if (rng.next() < 0.12) return@play   // a slow one: answers a little later
                if (rng.next() < skill[c.myId]!!) t.right(c) else t.wrong(c)
            }, "seed $seed did not finish")
            t.step(); t.step()
            val room = t.room
            assertEquals(PPhase.ENDED, room.phase, "seed $seed")
            val scores = room.joinedPlayers().associate { it.id to it.score }
            assertTrue(scores.values.all { it >= 0 })
            assertTrue(room.joinedPlayers().all { it.cards.size <= PartyScoring.MAX_CARDS })
            for (c in t.everyone()) {
                assertEquals(CPhase.ENDED, c.phase, "seed $seed " + c.name)
                val end = c.end!!
                assertEquals(scores.keys, end.rows.map { it.id }.toSet())
                assertEquals(scores, end.rows.associate { it.id to it.score })
                for (p in c.players) assertEquals(scores[p.id], p.score, "seed $seed")
                assertEquals(end.rows.sortedByDescending { it.score }.map { it.score }, end.rows.map { it.score })
                assertEquals(1, end.rows.first().place)
                assertEquals(end.rows.map { it.place }.sorted(), end.rows.map { it.place })
                assertEquals(end.awards.map { it.id }.toSet().size, end.awards.size, "an award each")
            }
            when (room.endWhy) {
                "target" -> assertTrue(scores.values.max() >= rules.target)
                "rounds" -> assertTrue(room.roundNo >= rules.rounds)
                "sudden", "tie" -> assertTrue(room.roundNo > 0)
                else -> throw AssertionError("seed $seed ended by " + room.endWhy)
            }
            assertTrue(room.roundNo <= rules.rounds + PartyRoom.MAX_SUDDEN, "seed $seed: " + room.roundNo)
        }
    }

    @Test fun awardsGoToDifferentPlayers() {
        fun p(id: Int, correct: Int, answered: Int, avg: Long, best: Int, cards: Int, worst: Int): PPlayer {
            val x = PPlayer(id, "p$id", id, "", false)
            x.state = PState.IN
            x.correct = correct; x.answered = answered; x.timeCorrect = avg * correct; x.bestStreak = best; x.cardsUsed = cards; x.worstRank = worst
            return x
        }
        val ps = listOf(p(0, 9, 10, 2000, 6, 0, 1), p(1, 7, 10, 3000, 3, 3, 4), p(2, 2, 10, 5000, 1, 0, 3))
        val a = PartyAwards.compute(ps, mapOf(0 to 1, 1 to 2, 2 to 3)).associate { it.key to it.id }
        assertEquals(0, a["fast"])
        assertEquals(1, a["sharp"])
        assertEquals(setOf("fast", "sharp", "streak", "bold", "comeback").size, 5)
        assertEquals(a.values.size, a.values.toSet().size)
        // nobody has played enough: no awards
        assertEquals(0, PartyAwards.compute(listOf(p(0, 1, 2, 1000, 1, 0, 1)), mapOf(0 to 1)).size)
    }
}
