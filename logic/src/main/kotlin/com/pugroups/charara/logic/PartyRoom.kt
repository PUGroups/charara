package com.pugroups.charara.logic

object PartyProto {
    /** Changes when the messages change: a phone with another version cannot join. */
    const val VERSION = 1
    const val PORT = 47813
    const val BEACON_PORT = 47814
}

enum class PPhase { LOBBY, INTRO, ACTIVE, REVEAL, ENDED, CLOSED }
enum class PState { PENDING, IN }

/** A player as the room keeps them: the owner (id 0), a friend who joined, or a computer player. */
class PPlayer(val id: Int, var name: String, var conn: Int, val verify: String, val bot: Boolean) {
    var state = PState.PENDING
    var online = true
    var color = 0
    var score = 0
    var streak = 0
    var bestStreak = 0
    var shield = false
    val cards = ArrayList<PartyCard>()

    // this round
    var final = false
    var ok = false
    var ms = 0
    var choice = -1
    var tries = 0
    var spectator = false
    var doubled = false
    var stealing = false

    // for the awards
    var answered = 0
    var correct = 0
    var timeCorrect = 0L
    var cardsUsed = 0
    var worstRank = 1

    var lastSeen = 0L
    var lastReact = 0L

    // a computer player
    var botAcc = 0.7
    var botAt = 0L
    var botRight = false

    val joined: Boolean get() = state == PState.IN
    val avgMs: Int get() = if (correct == 0) Int.MAX_VALUE else (timeCorrect / correct).toInt()

    fun resetGame() {
        score = 0; streak = 0; bestStreak = 0; shield = false; cards.clear()
        final = false; ok = false; ms = 0; choice = -1; tries = 0; spectator = false; doubled = false; stealing = false
        answered = 0; correct = 0; timeCorrect = 0L; cardsUsed = 0; worstRank = 1
    }
}

/** How long the pauses of a game last (milliseconds); the tests use short ones. */
class PartyTiming(val intro: Long = 2600L, val introRace: Long = 4200L, val reveal: Long = 5600L, val revealRace: Long = 7000L)

/** A line to send to connection `conn` (and close the connection afterwards when `close`). An empty line only closes. */
class Out(val conn: Int, val line: String, val close: Boolean = false)

/** An award at the end of a game. `n` depends on the award: a time in ms, a percentage, a streak, a count. */
class PartyAward(val key: String, val id: Int, val n: Int)

object PartyAwards {
    val TITLES = mapOf(
        "fast" to "الأسرع", "sharp" to "الأدقّ", "streak" to "ملك السلسلة", "bold" to "الجريء", "comeback" to "صاحب العودة"
    )

    /** Each award goes to someone who has not won another one, where it can. */
    fun compute(players: List<PPlayer>, finalRank: Map<Int, Int>): List<PartyAward> {
        val out = ArrayList<PartyAward>()
        val taken = HashSet<Int>()
        fun give(key: String, cands: List<PPlayer>, n: (PPlayer) -> Int) {
            val c = cands.firstOrNull { it.id !in taken } ?: return
            taken.add(c.id)
            out.add(PartyAward(key, c.id, n(c)))
        }
        give("fast", players.filter { it.correct >= 3 }.sortedBy { it.avgMs }) { it.avgMs }
        give("sharp", players.filter { it.answered >= 4 && it.correct * 2 >= it.answered }
            .sortedWith(compareByDescending<PPlayer> { it.correct * 1000 / it.answered }.thenByDescending { it.answered })) { it.correct * 100 / it.answered }
        give("streak", players.filter { it.bestStreak >= 3 }.sortedByDescending { it.bestStreak }) { it.bestStreak }
        give("bold", players.filter { it.cardsUsed >= 2 }.sortedByDescending { it.cardsUsed }) { it.cardsUsed }
        give("comeback", players.filter { it.worstRank - (finalRank[it.id] ?: it.worstRank) >= 2 }
            .sortedByDescending { it.worstRank - (finalRank[it.id] ?: it.worstRank) }) { it.worstRank - (finalRank[it.id] ?: it.worstRank) }
        return out
    }
}

/**
 * The room of a friends challenge, run by the owner's phone. It keeps who is in, the rules, the rounds and the scores, and
 * decides every score itself (a friend's phone only sends what the friend chose). It does no networking: the lines that arrive
 * are given to [onMessage], and the lines to send are taken from [drain].
 */
class PartyRoom(
    val rules: PartyRules, private val maker: PartyMaker, val roomName: String, val code: String, val stamp: String, seed: Int,
    private val timing: PartyTiming = PartyTiming()
) {
    private val rng = Rng(seed xor 0x2545F491)
    val players = ArrayList<PPlayer>()
    private var nextId = 0
    private val out = ArrayList<Out>()
    private val unjoined = HashMap<Int, Long>()

    var phase = PPhase.LOBBY
        private set
    var locked = false
    var roundNo = 0
        private set
    var spec: RoundSpec? = null
        private set
    var roundStart = 0L
        private set
    private var deadline = 0L
    private var phaseEnd = 0L
    private var skipAsked = false
    var inSudden = false
        private set
    private var sdIds: List<Int> = emptyList()
    private var sdCount = 0
    var endWhy = ""
        private set

    // ---------- who is in ----------
    fun byId(id: Int): PPlayer? = players.firstOrNull { it.id == id }
    fun joinedPlayers(): List<PPlayer> = players.filter { it.joined }
    fun pending(): List<PPlayer> = players.filter { it.state == PState.PENDING }
    fun joinedCount(): Int = players.count { it.joined }

    private fun cleanName(raw: String, fallback: String): String {
        val s = raw.filter { !it.isISOControl() }.trim().replace(Regex("\\s+"), " ").take(14).trim()
        return if (s.isEmpty()) fallback else s
    }

    private fun uniqueName(name: String): String {
        var n = name
        var k = 2
        while (players.any { it.name == n }) { n = "$name $k"; k++ }
        return n
    }

    private fun freeColor(): Int {
        val used = players.filter { it.joined }.map { it.color }.toSet()
        return (0 until PartyRules.MAX_PLAYERS).firstOrNull { it !in used } ?: 0
    }

    /** The owner takes the first place (id 0, connection 0). */
    fun addHost(name: String, now: Long): PPlayer {
        val p = PPlayer(nextId++, cleanName(name, "صاحب الغرفة"), 0, "", false)
        p.state = PState.IN
        p.color = 0
        p.lastSeen = now
        players.add(p)
        lobbyNow()
        return p
    }

    /** A new connection has been made; a player must introduce themselves within a few seconds. */
    fun connect(conn: Int, now: Long) { unjoined[conn] = now }

    // ---------- output ----------
    fun drain(): List<Out> {
        if (out.isEmpty()) return emptyList()
        val r = ArrayList(out)
        out.clear()
        return r
    }

    private fun send(p: PPlayer, m: Map<String, Any?>) {
        if (!p.bot && p.online && p.conn >= 0) out.add(Out(p.conn, Json.write(m)))
    }

    private fun all(m: Map<String, Any?>) {
        val line = Json.write(m)
        for (p in players) if (p.joined && !p.bot && p.online && p.conn >= 0) out.add(Out(p.conn, line))
    }

    private fun closeConn(conn: Int, m: Map<String, Any?>?) {
        out.add(Out(conn, if (m == null) "" else Json.write(m), true))
    }

    private fun lobbyMap(again: Boolean = false): Map<String, Any?> = mapOf(
        "t" to "lobby", "room" to roomName, "code" to code, "locked" to (if (locked) 1 else 0), "again" to (if (again) 1 else 0),
        "players" to joinedPlayers().map {
            mapOf("id" to it.id, "n" to it.name, "c" to it.color, "b" to (if (it.bot) 1 else 0), "o" to (if (it.online) 1 else 0))
        },
        "rules" to rules.toMap()
    )

    private fun lobbyNow(again: Boolean = false) = all(lobbyMap(again))

    private fun handMap(p: PPlayer) = mapOf("t" to "hand", "c" to p.cards.map { it.key }, "sh" to (if (p.shield) 1 else 0))

    // ---------- joining ----------
    fun onMessage(conn: Int, line: String, now: Long) {
        val m = try { Json.parse(line) } catch (e: Exception) { null }
        @Suppress("UNCHECKED_CAST")
        if (m is Map<*, *>) onMessage(conn, m as Map<String, Any?>, now)
    }

    fun onMessage(conn: Int, m: Map<String, Any?>, now: Long) {
        val j = J(m)
        val t = j["t"].str("")
        val p = players.firstOrNull { it.conn == conn && !it.bot }
        if (p != null) p.lastSeen = now
        when (t) {
            "join" -> if (p == null) onJoin(conn, j, now)
            "ping" -> if (p != null) send(p, mapOf("t" to "pong"))
            "leave" -> if (p != null) { drop(p, now); closeConn(conn, null) }
            else -> if (p != null && p.joined) when (t) {
                "ans" -> onAnswer(p, j, now)
                "done" -> onDone(p, j, now)
                "card" -> onCard(p, j)
                "react" -> onReact(p, j, now)
            }
        }
    }

    private fun onJoin(conn: Int, j: J, now: Long) {
        unjoined.remove(conn)
        fun no(why: String) = closeConn(conn, mapOf("t" to "no", "why" to why))
        if (phase == PPhase.CLOSED) return no("closed")
        if (j["ver"].int(0) != PartyProto.VERSION || j["data"].str("") != stamp) return no("version")
        val given = j["code"].str("")
        if (given.isNotEmpty() && given != code) return no("code")
        if (phase != PPhase.LOBBY) return no("started")
        if (locked) return no("locked")
        if (joinedCount() >= rules.maxPlayers) return no("full")
        if (pending().size >= PartyRules.MAX_PLAYERS) return no("busy")
        val v = j["v"].str("").filter { it.isDigit() }.take(3).padStart(3, '0')
        val p = PPlayer(nextId++, uniqueName(cleanName(j["n"].str(""), "لاعب")), conn, v, false)
        p.lastSeen = now
        players.add(p)
        send(p, mapOf("t" to "wait", "id" to p.id, "room" to roomName, "rules" to rules.toMap()))
    }

    /** The owner lets a requesting friend in. */
    fun accept(pid: Int, now: Long): Boolean {
        val p = byId(pid) ?: return false
        if (p.state != PState.PENDING || phase != PPhase.LOBBY || joinedCount() >= rules.maxPlayers) return false
        p.state = PState.IN
        p.color = freeColor()
        p.lastSeen = now
        send(p, mapOf("t" to "ok", "id" to p.id, "room" to roomName, "code" to code))
        lobbyNow()
        return true
    }

    fun reject(pid: Int) = removeWith(pid, "rejected")

    fun kick(pid: Int) {
        val p = byId(pid) ?: return
        if (p.id == 0) return
        if (phase == PPhase.LOBBY || p.state == PState.PENDING || p.bot) removeWith(pid, "kicked")
        else { p.online = false; if (p.conn > 0) closeConn(p.conn, mapOf("t" to "no", "why" to "kicked")); all(mapOf("t" to "gone", "id" to p.id)) }
    }

    private fun removeWith(pid: Int, why: String) {
        val p = byId(pid) ?: return
        val wasIn = p.joined
        players.remove(p)
        if (!p.bot && p.conn > 0) closeConn(p.conn, mapOf("t" to "no", "why" to why))
        if (wasIn) lobbyNow()
    }

    /** A friend left or their connection broke. */
    private fun drop(p: PPlayer, now: Long) {
        if (p.id == 0) return
        if (phase == PPhase.LOBBY || !p.joined) {
            val wasIn = p.joined
            players.remove(p)
            if (wasIn) lobbyNow()
        } else if (p.online) {
            p.online = false
            all(mapOf("t" to "gone", "id" to p.id))
        }
    }

    fun onDisconnect(conn: Int, now: Long) {
        unjoined.remove(conn)
        players.firstOrNull { it.conn == conn && !it.bot }?.let { drop(it, now) }
    }

    private val botNames = listOf("آلي نبيه", "آلي سريع", "آلي ماهر", "آلي حذر", "آلي فطن", "آلي نشيط", "آلي ذكي")

    /** A computer player, to fill the room or to practise alone. */
    fun addBot(now: Long): PPlayer? {
        if (phase != PPhase.LOBBY || joinedCount() >= rules.maxPlayers) return null
        val name = botNames.firstOrNull { n -> players.none { it.name == n } } ?: uniqueName("آلي")
        val p = PPlayer(nextId++, name, -1, "", true)
        p.state = PState.IN
        p.color = freeColor()
        p.botAcc = listOf(0.5, 0.65, 0.8)[rng.int(3)]
        p.lastSeen = now
        players.add(p)
        lobbyNow()
        return p
    }

    fun removeBot(pid: Int) {
        val p = byId(pid) ?: return
        if (p.bot && phase == PPhase.LOBBY) removeWith(pid, "kicked")
    }

    // ---------- the game ----------
    private fun randomCard(): PartyCard {
        val all = PartyCard.values()
        return all[rng.int(all.size)]
    }

    fun start(now: Long): Boolean {
        if (phase != PPhase.LOBBY || joinedCount() < 2) return false
        for (p in pending()) removeWith(p.id, "started")
        for (p in joinedPlayers()) {
            p.resetGame()
            if (rules.powers) p.cards.add(randomCard())
        }
        roundNo = 0
        inSudden = false
        sdIds = emptyList()
        sdCount = 0
        endWhy = ""
        all(mapOf("t" to "start", "rules" to rules.toMap()))
        for (p in joinedPlayers()) send(p, handMap(p))
        beginRound(now)
        return true
    }

    private fun beginRound(now: Long) {
        roundNo++
        if (inSudden) sdCount++
        val s = maker.next(inSudden)
        spec = s
        phase = PPhase.INTRO
        phaseEnd = now + (if (s.kind == RoundKind.RACE) timing.introRace else timing.intro)
        for (p in players) {
            p.final = false; p.ok = false; p.ms = 0; p.choice = -1; p.tries = 0; p.doubled = false; p.stealing = false
            p.spectator = inSudden && p.id !in sdIds
        }
        all(s.introMap(roundNo, rules.rounds, if (inSudden) sdIds else emptyList()))
    }

    private fun openRound(now: Long) {
        val s = spec ?: return
        phase = PPhase.ACTIVE
        roundStart = now
        deadline = now + s.sec * 1000L
        all(s.publicMap(roundNo))
        for (p in joinedPlayers()) if (p.bot && !p.spectator) planBot(p, s, now)
    }

    private fun planBot(p: PPlayer, s: RoundSpec, now: Long) {
        p.botRight = rng.next() < p.botAcc
        val total = s.sec * 1000.0
        val k = if (s.kind == RoundKind.RACE) 0.3 + 0.55 * rng.next() else 0.15 + 0.65 * rng.next()
        p.botAt = now + (k * total).toLong()
    }

    private fun runBots(now: Long) {
        val s = spec ?: return
        for (p in joinedPlayers()) {
            if (!p.bot || p.final || p.spectator || now < p.botAt) continue
            when (s.kind) {
                RoundKind.QUIZ, RoundKind.RIDDLE -> {
                    var c = s.answer
                    if (!p.botRight) { do { c = rng.int(s.opts.size) } while (c == s.answer) }
                    submitChoice(p, c, p.botAt)
                }
                RoundKind.SCRAMBLE -> {
                    if (p.botRight) submitWord(p, s.word, p.botAt) else { p.tries = 1; submitWord(p, "", p.botAt) }
                }
                RoundKind.RACE -> submitDone(p, p.botRight, p.botAt)
            }
        }
    }

    private fun activeOnes(): List<PPlayer> = joinedPlayers().filter { !it.spectator }

    private fun allFinal(): Boolean = activeOnes().none { it.online && !it.final }

    private fun markFinal(p: PPlayer, ok: Boolean, at: Long) {
        val s = spec ?: return
        p.final = true
        p.ok = ok
        p.ms = (at - roundStart).toInt().coerceIn(0, s.sec * 1000)
        all(mapOf("t" to "got", "id" to p.id))
    }

    private fun submitChoice(p: PPlayer, idx: Int, at: Long) {
        val s = spec ?: return
        if (phase != PPhase.ACTIVE || p.final || p.spectator || (s.kind != RoundKind.QUIZ && s.kind != RoundKind.RIDDLE)) return
        if (idx !in s.opts.indices) return
        p.choice = idx
        markFinal(p, idx == s.answer, at)
    }

    private fun submitWord(p: PPlayer, w: String, at: Long) {
        val s = spec ?: return
        if (phase != PPhase.ACTIVE || p.final || p.spectator || s.kind != RoundKind.SCRAMBLE) return
        if (Text.norm(w) == s.word) { markFinal(p, true, at); return }
        p.tries++
        if (p.tries >= 2) markFinal(p, false, at) else send(p, mapOf("t" to "bad", "r" to roundNo, "left" to 2 - p.tries))
    }

    private fun submitDone(p: PPlayer, ok: Boolean, at: Long) {
        val s = spec ?: return
        if (phase != PPhase.ACTIVE || p.final || p.spectator || s.kind != RoundKind.RACE) return
        markFinal(p, ok, at)
    }

    private fun onAnswer(p: PPlayer, j: J, now: Long) {
        val s = spec ?: return
        if (j["r"].int(-1) != roundNo) return
        when (s.kind) {
            RoundKind.QUIZ, RoundKind.RIDDLE -> submitChoice(p, j["a"].int(-1), now)
            RoundKind.SCRAMBLE -> submitWord(p, j["a"].str(""), now)
            RoundKind.RACE -> {}
        }
    }

    private fun onDone(p: PPlayer, j: J, now: Long) {
        if (j["r"].int(-1) != roundNo) return
        submitDone(p, j["ok"].int(0) != 0, now)
    }

    private fun onCard(p: PPlayer, j: J) {
        val s = spec ?: return
        val c = PartyCard.of(j["c"].str("")) ?: return
        if (!rules.powers || inSudden || phase != PPhase.ACTIVE || p.final || p.spectator || j["r"].int(-1) != roundNo) return
        if (c !in p.cards) return
        if (c == PartyCard.FIFTY && s.kind == RoundKind.RACE) return
        if (c == PartyCard.DOUBLE && p.doubled || c == PartyCard.STEAL && p.stealing) return
        when (c) {
            PartyCard.SHIELD -> if (p.shield) return else p.shield = true
            PartyCard.DOUBLE -> p.doubled = true
            PartyCard.STEAL -> p.stealing = true
            PartyCard.FIFTY -> {
                if (s.kind == RoundKind.SCRAMBLE) {
                    send(p, mapOf("t" to "hint", "r" to roundNo, "ch" to (Text.chars(s.word).firstOrNull() ?: "")))
                } else {
                    val wrong = s.opts.indices.filter { it != s.answer }.toMutableList()
                    rng.shuffle(wrong)
                    send(p, mapOf("t" to "hide", "r" to roundNo, "i" to wrong.take(2)))
                }
            }
        }
        p.cards.remove(c)
        p.cardsUsed++
        send(p, handMap(p))
        all(mapOf("t" to "pwr", "id" to p.id, "c" to c.key))
    }

    private fun onReact(p: PPlayer, j: J, now: Long) {
        val k = j["k"].int(-1)
        if (k !in 0 until REACTIONS || now - p.lastReact < 1200) return
        p.lastReact = now
        all(mapOf("t" to "react", "id" to p.id, "k" to k))
    }

    // ---------- the clock ----------
    fun tick(now: Long) {
        for (p in players.toList()) {
            if (!p.bot && p.conn > 0 && p.online && now - p.lastSeen > TIMEOUT_MS) {
                drop(p, now)
                closeConn(p.conn, null)
            }
        }
        for ((c, at) in unjoined.entries.toList()) if (now - at > JOIN_MS) { unjoined.remove(c); closeConn(c, null) }
        when (phase) {
            PPhase.INTRO -> if (now >= phaseEnd) openRound(now)
            PPhase.ACTIVE -> {
                runBots(now)
                if (allFinal() || now >= deadline) finishRound(now)
            }
            PPhase.REVEAL -> if (now >= phaseEnd || skipAsked) afterReveal(now)
            else -> {}
        }
    }

    /** The owner shuts the room to new requests (or opens it again). */
    fun lock(on: Boolean) { locked = on; if (phase == PPhase.LOBBY) lobbyNow() }

    /** The owner does not want to wait for the end of the pause between two rounds. */
    fun skip() { if (phase == PPhase.REVEAL) skipAsked = true }

    private fun rankOf(ps: List<PPlayer>): Map<Int, Int> {
        val sorted = ps.sortedByDescending { it.score }
        val m = HashMap<Int, Int>()
        var rank = 0
        for ((i, p) in sorted.withIndex()) {
            if (i == 0 || p.score != sorted[i - 1].score) rank = i + 1
            m[p.id] = rank
        }
        return m
    }

    /** Sets a player's hand (at most [PartyScoring.MAX_CARDS] cards) and tells them; the tests use it to stage a round. */
    fun giveCards(pid: Int, cards: List<PartyCard>) {
        val p = byId(pid) ?: return
        p.cards.clear()
        p.cards.addAll(cards.take(PartyScoring.MAX_CARDS))
        send(p, handMap(p))
    }

    private fun giveCard(p: PPlayer, fx: MutableList<Map<String, Any?>>) {
        if (p.cards.size >= PartyScoring.MAX_CARDS) return
        val c = randomCard()
        p.cards.add(c)
        fx.add(mapOf("k" to "card", "id" to p.id, "c" to c.key))
    }

    private fun finishRound(now: Long) {
        val s = spec ?: return
        val fx = ArrayList<Map<String, Any?>>()
        val active = activeOnes()
        for (p in active) if (!p.final) { p.final = true; p.ok = false; p.ms = s.sec * 1000 }
        val before = joinedPlayers().associate { it.id to it.score }

        val base = HashMap<Int, Int>()
        var firstId = -1
        val right = active.filter { it.ok }.sortedWith(compareBy({ it.ms }, { it.id }))
        firstId = right.firstOrNull()?.id ?: -1
        if (s.kind == RoundKind.RACE) {
            for ((place, p) in right.withIndex()) base[p.id] = PartyScoring.racePoints(place)
        } else {
            for (p in right) {
                base[p.id] = PartyScoring.BASE + PartyScoring.speedBonus(s.sec * 1000, p.ms) + (if (p.id == firstId) PartyScoring.FIRST else 0)
            }
        }

        val delta = HashMap<Int, Int>()
        for (p in active) {
            var d = 0
            if (p.ok) {
                p.streak++
                p.bestStreak = maxOf(p.bestStreak, p.streak)
                d = PartyScoring.scale(base[p.id] ?: 0, if (rules.heat) PartyScoring.heatPercent(p.streak) else 100)
                if (p.doubled) { d *= 2; fx.add(mapOf("k" to "bet", "id" to p.id, "w" to 1)) }
                p.correct++
                p.timeCorrect += p.ms
            } else {
                if (p.doubled) {
                    d = -minOf(PartyScoring.BET_LOSS, p.score)
                    fx.add(mapOf("k" to "bet", "id" to p.id, "w" to 0))
                }
                if (p.shield) {
                    p.shield = false
                    fx.add(mapOf("k" to "shield", "id" to p.id))
                } else p.streak = 0
            }
            p.answered++
            p.score += d
            delta[p.id] = d
        }
        // the steal cards: a thief who was right takes from the one who led before the round
        for (p in active.filter { it.ok && it.stealing }) {
            val leader = joinedPlayers().filter { it.id != p.id }.sortedWith(compareBy({ -(before[it.id] ?: 0) }, { it.id })).firstOrNull()
            if (leader != null && (before[leader.id] ?: 0) > (before[p.id] ?: 0)) {
                val n = minOf(PartyScoring.STEAL, leader.score)
                if (n > 0) {
                    leader.score -= n; p.score += n
                    delta[leader.id] = (delta[leader.id] ?: 0) - n
                    delta[p.id] = (delta[p.id] ?: 0) + n
                    fx.add(mapOf("k" to "steal", "a" to p.id, "b" to leader.id, "n" to n))
                }
            }
        }
        if (rules.powers && !inSudden) {
            for (p in active) if (p.ok && p.streak > 0 && p.streak % PartyScoring.CARD_EVERY == 0) giveCard(p, fx)
            if (active.size >= 3) {
                val ranked = active.sortedBy { it.score }
                if (ranked[0].score < ranked[1].score) giveCard(ranked[0], fx)
            }
        }
        val ranks = rankOf(joinedPlayers())
        for (p in joinedPlayers()) p.worstRank = maxOf(p.worstRank, ranks[p.id] ?: 1)

        val ending = endReason()
        val tie = ending != null && (ending == "target" || ending == "rounds") && topIds().size > 1
        val msg = mapOf(
            "t" to "res", "r" to roundNo, "kind" to s.kind.key, "ans" to s.answer, "word" to s.word, "note" to s.note,
            "first" to firstId, "last" to (if (ending != null && !tie) 1 else 0), "tie" to (if (tie) 1 else 0),
            "fx" to fx,
            "rows" to joinedPlayers().map { p ->
                mapOf(
                    "id" to p.id, "ok" to (if (p.ok) 1 else 0), "ms" to p.ms, "d" to (delta[p.id] ?: 0), "t" to p.score, "st" to p.streak,
                    "hl" to PartyScoring.heatLevel(p.streak), "a" to p.choice, "cd" to p.cards.map { it.key }, "sp" to (if (p.spectator) 1 else 0),
                    "ol" to (if (p.online) 1 else 0)
                )
            }
        )
        all(msg)
        for (p in joinedPlayers()) send(p, handMap(p))
        phase = PPhase.REVEAL
        phaseEnd = now + (if (s.kind == RoundKind.RACE) timing.revealRace else timing.reveal)
        skipAsked = false
    }

    private fun topIds(): List<Int> {
        val ps = joinedPlayers().filter { it.online }
        val top = ps.maxOfOrNull { it.score } ?: return emptyList()
        return ps.filter { it.score == top }.map { it.id }
    }

    /** Why the game ends after the round that has just been played (null = it goes on). */
    private fun endReason(): String? {
        if (joinedPlayers().count { it.online } < 2) return "left"
        if (inSudden) {
            val sd = joinedPlayers().filter { it.id in sdIds && it.online }
            val top = sd.maxOfOrNull { it.score } ?: return "left"
            if (sd.count { it.score == top } == 1) return "sudden"
            return if (sdCount >= MAX_SUDDEN) "tie" else null
        }
        val top = joinedPlayers().maxOfOrNull { it.score } ?: return "left"
        if (rules.target > 0 && top >= rules.target) return "target"
        if (rules.rounds > 0 && roundNo >= rules.rounds) return "rounds"
        return null
    }

    private fun afterReveal(now: Long) {
        val why = endReason()
        when {
            why == null -> beginRound(now)
            (why == "target" || why == "rounds") && topIds().size > 1 -> {
                inSudden = true
                sdIds = topIds()
                sdCount = 0
                beginRound(now)
            }
            else -> end(why)
        }
    }

    private fun end(why: String) {
        phase = PPhase.ENDED
        endWhy = why
        val ps = joinedPlayers()
        val ranked = ps.sortedWith(compareByDescending<PPlayer> { it.score }.thenByDescending { it.correct }.thenBy { it.avgMs }.thenBy { it.id })
        val places = rankOf(ps)
        val awards = PartyAwards.compute(ps, places)
        all(
            mapOf(
                "t" to "end", "why" to why,
                "rows" to ranked.map { p ->
                    mapOf(
                        "id" to p.id, "t" to p.score, "pl" to (places[p.id] ?: 1), "co" to p.correct, "an" to p.answered,
                        "bs" to p.bestStreak, "av" to (if (p.correct == 0) 0 else p.avgMs)
                    )
                },
                "awards" to awards.map { mapOf("k" to it.key, "id" to it.id, "n" to it.n) }
            )
        )
    }

    /** The owner starts another game with the same friends. */
    fun rematch(now: Long) {
        if (phase != PPhase.ENDED) return
        for (p in players.toList()) if (!p.joined || !p.online) players.remove(p)
        for (p in players) p.resetGame()
        phase = PPhase.LOBBY
        roundNo = 0
        inSudden = false
        lobbyNow(true)
    }

    /** The owner closes the room: everyone is told. */
    fun close() {
        if (phase == PPhase.CLOSED) return
        all(mapOf("t" to "bye"))
        for (p in players) if (!p.bot && p.conn > 0) closeConn(p.conn, null)
        phase = PPhase.CLOSED
    }

    companion object {
        const val TIMEOUT_MS = 12000L
        const val JOIN_MS = 10000L
        const val MAX_SUDDEN = 5
        const val REACTIONS = 6
    }
}
