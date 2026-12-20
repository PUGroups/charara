package com.pugroups.charara.logic

enum class CPhase { JOINING, WAITING, LOBBY, INTRO, ACTIVE, REVEAL, ENDED, CLOSED }

/** A player as a phone shows them. */
class PInfo(val id: Int, val name: String, val color: Int, val bot: Boolean, var online: Boolean) {
    var score = 0
    var streak = 0
    var heat = 0
    /** Has answered the round that is running. */
    var got = false
}

/** The round that is running, as a phone shows it (with no answer in it). */
class CRound(
    val no: Int, val kind: RoundKind, val title: String, val cat: String, val text: String, val opts: List<String>, val sec: Int,
    val len: Int, val sudden: Boolean, val race: RaceSpec?
)

class CRow(
    val id: Int, val ok: Boolean, val ms: Int, val delta: Int, val total: Int, val streak: Int, val heat: Int, val choice: Int,
    val cards: List<PartyCard>, val spectator: Boolean, val online: Boolean
)

/** A thing that happened in a round besides the points: a steal, a lost bet, a saved streak, a new card. */
class CFx(val kind: String, val a: Int, val b: Int, val n: Int, val card: PartyCard?)

class CResult(
    val round: Int, val kind: RoundKind, val answer: Int, val word: String, val note: String, val first: Int, val last: Boolean,
    val tie: Boolean, val rows: List<CRow>, val fx: List<CFx>
) {
    fun row(id: Int): CRow? = rows.firstOrNull { it.id == id }
}

class CEndRow(val id: Int, val score: Int, val place: Int, val correct: Int, val answered: Int, val bestStreak: Int, val avgMs: Int)

class CAward(val key: String, val id: Int, val n: Int)

class CEnd(val why: String, val rows: List<CEndRow>, val awards: List<CAward>)

/** A reaction floating over a player for a moment. */
class CReaction(val id: Int, val k: Int, val at: Long)

/** A short line for the news strip («سامي استخدم الرهان»). */
class CFeed(val text: String, val at: Long)

/**
 * One phone's view of a room: it keeps what the owner's phone has told it and makes the lines to send back. The owner's own phone
 * uses one of these too, joined to its room through a local pipe, so every player goes through the same code.
 */
class PartyClient(val name: String, val verify: String, val stamp: String) {
    var phase = CPhase.JOINING
        private set
    var myId = -1
        private set
    var room = ""
        private set
    var code = ""
        private set
    var rules = PartyRules()
        private set
    var locked = false
        private set
    /** Why the room refused us or closed ("rejected", "full", "locked", "version", "started", "code", "kicked", "closed"). */
    var closedWhy = ""
        private set
    var players: List<PInfo> = emptyList()
        private set
    var round: CRound? = null
        private set
    var introKind: RoundKind? = null
        private set
    var introTitle = ""
        private set
    var introCat = ""
        private set
    var introNo = 0
        private set
    var introRace: String? = null
        private set
    var sudden: List<Int> = emptyList()
        private set
    /** When (the phone's clock) the round opened. */
    var startedAt = 0L
        private set
    var answered = false
        private set
    var choice = -1
        private set
    var triesLeft = 2
        private set
    var hidden: Set<Int> = emptySet()
        private set
    var hintLetter = ""
        private set
    var cards: List<PartyCard> = emptyList()
        private set
    var shield = false
        private set
    var result: CResult? = null
        private set
    var end: CEnd? = null
        private set
    var again = false
    val feed = ArrayList<CFeed>()
    val reactions = ArrayList<CReaction>()

    private val outLines = ArrayList<String>()
    private var lastPing = 0L

    fun me(): PInfo? = players.firstOrNull { it.id == myId }

    /** In a tie-breaking round only the tied players answer; everybody else watches. */
    val spectating: Boolean get() = round?.sudden == true && myId !in sudden
    fun info(id: Int): PInfo? = players.firstOrNull { it.id == id }
    fun standings(): List<PInfo> = players.sortedWith(compareByDescending<PInfo> { it.score }.thenBy { it.id })

    /** The lines to send to the owner's phone since the last call. */
    fun takeOut(): List<String> {
        if (outLines.isEmpty()) return emptyList()
        val r = ArrayList(outLines)
        outLines.clear()
        return r
    }

    private fun put(m: Map<String, Any?>) { outLines.add(Json.write(m)) }

    /** The owner's own phone is in its room from the start. */
    fun asHost(room: String, code: String) {
        myId = 0
        this.room = room
        this.code = code
        phase = CPhase.LOBBY
    }

    /** The first line: asks to come in. `code` is empty when the friend found the room without a code. */
    fun join(code: String) {
        put(mapOf("t" to "join", "ver" to PartyProto.VERSION, "data" to stamp, "n" to name, "v" to verify, "code" to code))
    }

    fun remainingMs(now: Long): Long {
        val r = round ?: return 0L
        return maxOf(0L, r.sec * 1000L - (now - startedAt))
    }

    // ---------- what the player does ----------
    fun answerChoice(i: Int) {
        val r = round ?: return
        if (phase != CPhase.ACTIVE || answered || (r.kind != RoundKind.QUIZ && r.kind != RoundKind.RIDDLE) || i in hidden) return
        answered = true
        choice = i
        put(mapOf("t" to "ans", "r" to r.no, "a" to i))
    }

    fun answerWord(w: String) {
        val r = round ?: return
        if (phase != CPhase.ACTIVE || answered || r.kind != RoundKind.SCRAMBLE) return
        answered = true
        put(mapOf("t" to "ans", "r" to r.no, "a" to w))
    }

    /** A race is over for this player: finished (ok) or given up. */
    fun finishRace(ok: Boolean) {
        val r = round ?: return
        if (phase != CPhase.ACTIVE || answered || r.kind != RoundKind.RACE) return
        answered = true
        put(mapOf("t" to "done", "r" to r.no, "ok" to (if (ok) 1 else 0)))
    }

    fun useCard(c: PartyCard) {
        val r = round ?: return
        if (phase != CPhase.ACTIVE || answered || c !in cards) return
        put(mapOf("t" to "card", "r" to r.no, "c" to c.key))
    }

    fun react(k: Int) { put(mapOf("t" to "react", "k" to k)) }

    fun leave() { put(mapOf("t" to "leave")); phase = CPhase.CLOSED; closedWhy = "left" }

    /** The connection broke (not a refusal or a goodbye from the room). */
    fun markLost() {
        if (phase != CPhase.CLOSED && phase != CPhase.ENDED) {
            closedWhy = if (phase == CPhase.JOINING) "unreachable" else "lost"
            phase = CPhase.CLOSED
        }
    }

    /** Called often: keeps the connection alive. */
    fun tick(now: Long) {
        if (phase != CPhase.CLOSED && now - lastPing >= 3000L) {
            lastPing = now
            put(mapOf("t" to "ping"))
        }
        reactions.removeAll { now - it.at > 2600L }
        feed.removeAll { now - it.at > 6000L }
    }

    // ---------- what the room says ----------
    fun onMessage(line: String, now: Long) {
        val m = try { Json.parse(line) } catch (e: Exception) { null }
        if (m is Map<*, *>) onMessage(J(m), now)
    }

    private fun readPlayers(j: J): List<PInfo> = j.list.map { PInfo(it["id"].int(0), it["n"].str(""), it["c"].int(0), it["b"].int(0) != 0, it["o"].int(1) != 0) }

    private fun nameOf(id: Int) = info(id)?.name ?: "لاعب"

    private fun news(text: String, now: Long) {
        feed.add(CFeed(text, now))
        while (feed.size > 4) feed.removeAt(0)
    }

    fun onMessage(j: J, now: Long) {
        when (j["t"].str("")) {
            "wait" -> {
                myId = j["id"].int(-1)
                room = j["room"].str("")
                if (j.has("rules")) rules = PartyRules.fromJ(j["rules"])
                phase = CPhase.WAITING
            }
            "ok" -> {
                myId = j["id"].int(myId)
                room = j["room"].str(room)
                code = j["code"].str(code)
                phase = CPhase.LOBBY
            }
            "no" -> { closedWhy = j["why"].str("closed"); phase = CPhase.CLOSED }
            "bye" -> { if (phase != CPhase.ENDED) closedWhy = "closed"; phase = CPhase.CLOSED }
            "lobby" -> {
                room = j["room"].str(room)
                code = j["code"].str(code)
                locked = j["locked"].int(0) != 0
                rules = PartyRules.fromJ(j["rules"])
                val old = players.associateBy { it.id }
                players = readPlayers(j["players"])
                for (p in players) old[p.id]?.let { p.score = it.score }
                if (j["again"].int(0) != 0) { again = true; for (p in players) { p.score = 0; p.streak = 0; p.heat = 0; p.got = false }; result = null; end = null; round = null }
                if (myId >= 0 && players.any { it.id == myId } && (phase == CPhase.WAITING || phase == CPhase.ENDED)) phase = CPhase.LOBBY
            }
            "start" -> {
                rules = PartyRules.fromJ(j["rules"])
                for (p in players) { p.score = 0; p.streak = 0; p.heat = 0; p.got = false }
                result = null; end = null; round = null; again = false
                cards = emptyList(); shield = false
                phase = CPhase.INTRO
            }
            "hand" -> {
                cards = j["c"].list.mapNotNull { PartyCard.of(it.str("")) }
                shield = j["sh"].int(0) != 0
            }
            "intro" -> {
                introKind = RoundKind.of(j["kind"].str(""))
                introTitle = j["title"].str("")
                introCat = j["cat"].str("")
                introNo = j["r"].int(0)
                introRace = if (j["race"].isNull) null else j["race"]["name"].str("")
                sudden = j["sd"].list.map { it.int }
                for (p in players) p.got = false
                answered = false; choice = -1; hidden = emptySet(); hintLetter = ""; triesLeft = 2
                phase = CPhase.INTRO
            }
            "round" -> {
                val kind = RoundKind.of(j["kind"].str("")) ?: RoundKind.QUIZ
                val race = if (j["race"].isNull) null else {
                    val r = j["race"]
                    LevelType.values().firstOrNull { it.key == r["type"].str("") }?.let { RaceSpec(it, r["ref"].int(0), r["name"].str("")) }
                }
                round = CRound(
                    j["r"].int(0), kind, j["title"].str(""), j["cat"].str(""), j["q"].str(""), j["o"].list.map { it.str("") },
                    j["sec"].int(15), j["len"].int(0), j["sd"].int(0) != 0, race
                )
                startedAt = now
                answered = false; choice = -1; hidden = emptySet(); hintLetter = ""; triesLeft = 2
                for (p in players) p.got = false
                phase = CPhase.ACTIVE
            }
            "got" -> info(j["id"].int(-1))?.got = true
            "bad" -> { triesLeft = j["left"].int(0); answered = false }
            "hide" -> hidden = j["i"].list.map { it.int }.toSet()
            "hint" -> hintLetter = j["ch"].str("")
            "pwr" -> {
                val c = PartyCard.of(j["c"].str(""))
                if (c != null) news(nameOf(j["id"].int(-1)) + " استخدم «" + c.label + "»", now)
            }
            "gone" -> {
                val p = info(j["id"].int(-1))
                if (p != null) { p.online = false; news(p.name + " غادر الغرفة", now) }
            }
            "react" -> reactions.add(CReaction(j["id"].int(-1), j["k"].int(0), now))
            "res" -> onResult(j, now)
            "end" -> {
                end = CEnd(
                    j["why"].str(""),
                    j["rows"].list.map { CEndRow(it["id"].int(0), it["t"].int(0), it["pl"].int(1), it["co"].int(0), it["an"].int(0), it["bs"].int(0), it["av"].int(0)) },
                    j["awards"].list.map { CAward(it["k"].str(""), it["id"].int(0), it["n"].int(0)) }
                )
                phase = CPhase.ENDED
            }
        }
    }

    private fun onResult(j: J, now: Long) {
        val rows = j["rows"].list.map { r ->
            CRow(
                r["id"].int(0), r["ok"].int(0) != 0, r["ms"].int(0), r["d"].int(0), r["t"].int(0), r["st"].int(0), r["hl"].int(0), r["a"].int(-1),
                r["cd"].list.mapNotNull { PartyCard.of(it.str("")) }, r["sp"].int(0) != 0, r["ol"].int(1) != 0
            )
        }
        val fx = j["fx"].list.map { f -> CFx(f["k"].str(""), f["a"].int(f["id"].int(-1)), f["b"].int(-1), f["n"].int(f["w"].int(0)), PartyCard.of(f["c"].str(""))) }
        val kind = RoundKind.of(j["kind"].str("")) ?: RoundKind.QUIZ
        result = CResult(
            j["r"].int(0), kind, j["ans"].int(-1), j["word"].str(""), j["note"].str(""), j["first"].int(-1), j["last"].int(0) != 0,
            j["tie"].int(0) != 0, rows, fx
        )
        for (r in rows) {
            val p = info(r.id) ?: continue
            p.score = r.total
            p.streak = r.streak
            p.heat = r.heat
            p.online = r.online
        }
        for (f in fx) {
            when (f.kind) {
                "steal" -> news(nameOf(f.a) + " سرق " + f.n + " نقطة من " + nameOf(f.b), now)
                "bet" -> news(nameOf(f.a) + (if (f.n == 1) " ربح رهانه" else " خسر رهانه"), now)
                "shield" -> news("درع " + nameOf(f.a) + " حمى سلسلته", now)
            }
        }
        phase = CPhase.REVEAL
    }
}
