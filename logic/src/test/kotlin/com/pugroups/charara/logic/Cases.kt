package com.pugroups.charara.logic

import java.io.File
import kotlin.math.abs

/**
 * Differential tests: the old web version ran its rules on scripted playthroughs and writes what they did to
 * the JSON files in src/test/resources/fixtures. Each function here replays the same inputs on the Kotlin rules and returns the differences
 * (an empty list means identical). The long results are compared as canonical text, so a failure prints both texts.
 */
object Cases {
    // ---------- finding the files ----------
    private fun up(rel: String): File {
        var d: File? = File("").absoluteFile
        while (d != null) {
            val f = File(d, rel)
            if (f.exists()) return f
            d = d.parentFile
        }
        throw IllegalStateException("cannot find $rel from " + File("").absolutePath)
    }

    fun fixture(name: String): J = J(Json.parse(up("logic/src/test/resources/fixtures/$name.json").readText()))

    val data: GameData by lazy {
        val dir = up("assets/data")
        GameData.load { File(dir, "$it.json").readText() }
    }

    /** The question bank of the friends challenge. */
    val bank: PartyBank by lazy { PartyBank.parse(File(up("assets/data"), "party.json").readText()) }

    // ---------- comparing ----------
    class Diffs {
        val list = ArrayList<String>()
        fun eq(what: String, got: Any?, want: Any?) {
            if (got != want && list.size < 40) list.add("$what\n   kotlin: $got\n   web:    $want")
        }
        fun near(what: String, got: Double, want: Double, tol: Double = 1e-9) {
            if (abs(got - want) > tol && list.size < 40) list.add("$what\n   kotlin: $got\n   web:    $want")
        }
        fun failed() = list.isNotEmpty()
        fun note(msg: String) { if (list.size < 40) list.add(msg) }
    }

    fun fnv(s: String): String {
        var h = 0x811c9dc5.toInt()
        for (ch in s) { h = h xor ch.code; h *= 0x01000193 }
        return Integer.toHexString(h).padStart(8, '0')
    }

    /** A double as exact text (its IEEE bits), the same way the saved fixtures write it. */
    fun bits(x: Double): String {
        val b = java.lang.Double.doubleToRawLongBits(x)
        return java.lang.Long.toHexString(b ushr 32) + "." + java.lang.Long.toHexString(b and 0xFFFFFFFFL)
    }

    private fun bools(a: BooleanArray) = a.joinToString("") { if (it) "1" else "0" }

    /** JSON with sorted keys, for comparing stores. */
    fun sorted(v: Any?): String = when (v) {
        is Map<*, *> -> v.keys.map { it as String }.sorted().joinToString(",", "{", "}") { "\"$it\":" + sorted(v[it]) }
        is List<*> -> v.joinToString(",", "[", "]") { sorted(it) }
        is Double -> Json.write(v)
        is String -> Json.write(v)
        else -> v.toString()
    }

    /** The keys that only this version saves (hearts, wheel, sky, bought areas, bonus stars, daily challenge and puzzle). */
    private val newKeys = setOf("areas", "bonus", "co", "hp", "hts", "wl", "wts", "cts", "sts", "sd", "st", "pal", "oa", "dd", "ds", "pd")

    /** A saved store as the web game would have written it: the new keys dropped and the version put back to 1. */
    fun legacy(v: Any?): Any? {
        val m = (v as? Map<*, *>) ?: return v
        val out = LinkedHashMap<String, Any?>()
        for ((k, x) in m) if (k !in newKeys) out[k as String] = if (k == "v") 1 else x
        return out
    }

    // ---------- canonical text of the match-3 state and events ----------
    fun canonEvents(events: List<MatchEvent>): String = events.joinToString("\n") { e ->
        when (e) {
            is MatchEvent.Bad -> "bad(${e.a.r},${e.a.c};${e.b.r},${e.b.c})"
            is MatchEvent.Swap -> "swap(${e.a.r},${e.a.c};${e.b.r},${e.b.c})"
            is MatchEvent.Wave ->
                "wave#${e.chain} score=${e.score}" +
                    " clear[" + e.clear.joinToString(";") { "${it.id}:${it.r},${it.c},${it.k},${it.sp.code}" } + "]" +
                    " make[" + e.make.joinToString(";") { "${it.id}:${it.r},${it.c},${it.k},${it.sp.code}" } + "]" +
                    " drop[" + e.drop.joinToString(";") { "${it.id}:${it.r},${it.c}" } + "]" +
                    " fall[" + e.fall.joinToString(";") { "${it.id}:${it.r0},${it.c0}>${it.r1},${it.c1}" } + "]" +
                    " spawn[" + e.spawn.joinToString(";") { "${it.id}:${it.k}:${it.r0},${it.c0}>${it.r1},${it.c1}" } + "]"
            is MatchEvent.Shuffle -> "shuffle[" + e.pos.joinToString(";") { "${it.id}:${it.r},${it.c}" } + "]"
            is MatchEvent.End -> "end:${e.result}"
        }
    }

    fun canonMatch(s: MatchState): String {
        val sb = StringBuilder()
        sb.append("m=${s.moves};sc=${s.score};ov=${s.over ?: ""};rng=${s.rng};id=${s.nextId};sp=${s.spawned};col=${s.col.joinToString(",")};je=${s.jelly};dr=${s.drop}\n")
        for (r in 0 until s.h) {
            sb.append((0 until s.w).joinToString(" ") { c ->
                if (s.m[r][c] == 0) "#" else {
                    val t = s.g[r][c]
                    (if (t == null) "_" else "${t.k}.${t.sp.code}.${t.id}") + ":" + s.jl[r][c]
                }
            })
            sb.append("\n")
        }
        return sb.toString()
    }

    private fun pos(m: Pair<Pos, Pos>?): List<Int>? = m?.let { listOf(it.first.r, it.first.c, it.second.r, it.second.c) }
    private fun fixPos(j: J): List<Int>? = if (j.isNull) null else j.list.map { it.int }

    // ---------- the suites ----------
    fun rng(): List<String> {
        val d = Diffs()
        for (c in fixture("rng")["cases"].list) {
            val seed = c["seed"].int
            val a = Rng(seed)
            val b = Rng(seed)
            val s = Rng(seed)
            val want = c["next"].doubles()
            for (i in want.indices) d.eq("rng seed $seed next #$i", a.next(), want[i])
            val ints = c["ints"].ints()
            for (i in ints.indices) d.eq("rng seed $seed int #$i", b.int(1 + (i % 9)), ints[i])
            d.eq("rng seed $seed shuffle", s.shuffle((0..9).toMutableList()), c["shuffle"].ints())
            d.eq("rng seed $seed state", a.s, c["after"].int)
        }
        return d.list
    }

    fun text(): List<String> {
        val d = Diffs()
        for (c in fixture("text")["cases"].list) d.eq("norm(${c[0].str})", Text.norm(c[0].str), c[1].str)
        return d.list
    }

    /**
     * Joining against arabic_reshaper (exact) and ordering against python-bidi (brackets compared without their mirroring, which
     * python-bidi leaves to the font), plus a few hand-checked lines.
     */
    fun arabic(): List<String> {
        val d = Diffs()
        fun plain(x: String) = x.map { if (it in "()[]{}<>\u00AB\u00BB") '?' else it }.joinToString("")
        for (c in fixture("arabic")["cases"].list) {
            val src = c[0].str
            val tag = "arabic " + src.replace('\n', ' ')
            d.eq("$tag: joined forms", Arabic.shape(src), c[1].str)
            d.eq("$tag: order", plain(Arabic.visual(src)), plain(c[2].str))
        }
        d.eq("mirroring", Arabic.visual("(\u0628)"), "(\u0628)")
        d.eq("mirroring with text", Arabic.visual("\u00AB\u0628\u00BB 1"), "1 \u00AB\u0628\u00BB")
        d.eq("marks are dropped", Arabic.visual("\u0642\u064E\u0644\u064E\u0645"), Arabic.visual("\u0642\u0644\u0645"))
        d.eq("a number before a word", Arabic.visual("5 \u0646\u062C\u0648\u0645"), "\u0645\uFEEE\uFEA0\uFEE7 5")
        d.eq("plain Latin stays in order", Arabic.visual("abc"), "abc")
        d.eq("empty", Arabic.visual(""), "")
        return d.list
    }

    fun match(): List<String> {
        val d = Diffs()
        val fx = fixture("match")
        // the recorded games were played on the boards of the web game; the shipped boards may be tuned without breaking this
        val boards = fixture("match-boards").list.map { GameData.parseMatchCfg(it) }
        fx["validate"].list.forEachIndexed { i, v -> d.eq("validate match level $i", Match.validate(boards[i]), v.strings()) }
        for (rec in fx["levels"].list) {
            val li = rec["level"].int
            val cfg = if (rec.has("cfg")) GameData.parseMatchCfg(rec["cfg"]) else boards[li].withSeed(rec["seed"].int)
            val tag = "match level $li seed ${cfg.seed} ${rec["policy"].str}"
            val s = Match.create(cfg)
            val before = d.list.size
            d.eq("$tag: first board", fnv(canonMatch(s)), rec["init"].str)
            d.eq("$tag: moves at the start", Match.moves(s).size, rec["initMoves"].int)
            d.eq("$tag: hint at the start", pos(Match.hint(s)), fixPos(rec["initHint"]))
            if (d.list.size > before) continue
            var n = 0
            for (st in rec["steps"].list) {
                val a = Pos(st["a"][0].int, st["a"][1].int)
                val b = Pos(st["b"][0].int, st["b"][1].int)
                val res = Match.swap(s, a, b)
                val bad = d.list.size
                d.eq("$tag step $n ok", res.ok, st["ok"].bool)
                d.eq("$tag step $n events", fnv(canonEvents(res.events)), st["ev"].str)
                d.eq("$tag step $n state", fnv(canonMatch(s)), st["st"].str)
                d.eq("$tag step $n moves left", Match.moves(s).size, st["mv"].int)
                if (!s.over.isNullOrEmpty()) { /* no hint after the end */ } else d.eq("$tag step $n hint", pos(Match.hint(s)), fixPos(st["hint"]))
                if (d.list.size > bad) {
                    d.note("   (kotlin events at that step)\n" + canonEvents(res.events).take(1500) + "\n" + canonMatch(s))
                    break
                }
                n++
            }
            d.eq("$tag goals", Match.goals(s).joinToString("|") { "${it.t}:${it.k}:${it.have}/${it.need}" }, rec["goals"].strings().joinToString("|"))
            d.eq("$tag stars", Match.stars(s), rec["stars"].int)
            d.eq("$tag result", s.over ?: "", rec["over"].str)
        }
        return d.list
    }

    private fun wordsText(st: WordsState, level: WordsLevel): String {
        val sh = Words.shown(st, level)
        return "f=" + bools(st.found) + ";b=" + st.bonus.joinToString(",") + ";h=" + st.hints + ";w=" + st.wrong +
            ";hin=" + st.hinted.map { it.toString() }.sorted().joinToString(",") +
            ";sh=" + sh.keys.sorted().joinToString(",") { "$it:${sh[it]}" } + ";st=" + Words.stars(st, level)
    }

    fun words(): List<String> {
        val d = Diffs()
        val fx = fixture("words")
        fx.list.forEachIndexed { li, f ->
            val level = data.words[li]
            d.eq("words level $li validate", Words.validate(level), f["validate"].strings())
            f["scenarios"].list.forEachIndexed { si, sc ->
                val st = Words.create(level)
                var n = 0
                for (step in sc["steps"].list) {
                    val out = if (step["op"].str == "submit") {
                        val r = Words.submit(st, level, step["w"].str)
                        r.r + ":" + r.i + ":" + r.auto.joinToString(",")
                    } else {
                        val h = Words.hint(st, level)
                        if (h == null) "null" else h.r.toString() + "," + h.c + "," + h.ch + ":" + h.auto.joinToString(",")
                    }
                    val before = d.list.size
                    d.eq("words level $li scenario $si step $n (${step["op"].str})", out, step["out"].str)
                    d.eq("words level $li scenario $si step $n state", fnv(wordsText(st, level)), step["st"].str)
                    if (d.list.size > before) break
                    n++
                }
                d.eq("words level $li scenario $si final", wordsText(st, level), sc["final"].str)
                d.eq("words level $li scenario $si stars", Words.stars(st, level), sc["stars"].int)
            }
        }
        return d.list
    }

    private fun quizText(st: QuizState) = "at=${st.at};s=${bools(st.solved)};r=${st.reveal.joinToString(",")};w=${st.wrong};h=${st.hints};p=${Quiz.potential(st)};st=${Quiz.stars(st)}"

    fun quiz(): List<String> {
        val d = Diffs()
        fixture("quiz").list.forEachIndexed { li, f ->
            val level = data.quiz[li]
            d.eq("quiz level $li validate", Quiz.validate(level), f["validate"].strings())
            f["rings"].list.forEachIndexed { i, ring -> d.eq("quiz level $li ring $i", Quiz.ring(level, i), ring.strings()) }
            f["scenarios"].list.forEachIndexed { si, sc ->
                val st = Quiz.create(level)
                var n = 0
                for (step in sc["steps"].list) {
                    val out = when (step["op"].str) {
                        "submit" -> Quiz.submit(st, level, step["w"].str).let { it.r + ":" + it.i }
                        "hint" -> Quiz.hint(st, level)?.let { "${it.i},${it.k},${it.ch}" } ?: "null"
                        else -> Quiz.next(st).toString()
                    }
                    val before = d.list.size
                    d.eq("quiz level $li scenario $si step $n (${step["op"].str})", out, step["out"].str)
                    d.eq("quiz level $li scenario $si step $n state", quizText(st), step["st"].str)
                    if (d.list.size > before) break
                    n++
                }
                d.eq("quiz level $li scenario $si stars", Quiz.stars(st), sc["stars"].int)
            }
        }
        return d.list
    }

    fun hidden(): List<String> {
        val d = Diffs()
        fixture("hidden").list.forEachIndexed { li, f ->
            val level = data.hidden[li]
            val placed = Hidden.place(level, data.things)
            f["placed"].list.forEachIndexed { i, p ->
                val q = placed[i]
                d.eq("hidden $li placed $i id/name", q.id + "/" + q.name, p[0].str + "/" + p[1].str)
                d.eq("hidden $li placed $i x,y,rot,s,r", listOf(q.x, q.y, q.rot, q.s, q.r), listOf(p[2].dbl, p[3].dbl, p[4].dbl, p[5].dbl, p[6].dbl))
            }
            d.eq("hidden $li validate", Hidden.validate(level, data.things), f["validate"].strings())
            val st = Hidden.create(level)
            var n = 0
            for (step in f["steps"].list) {
                val r = Hidden.tap(st, level, data.things, step["x"].dbl, step["y"].dbl)
                var hint: String? = null
                if (n % 5 == 4) {
                    val h = Hidden.hint(st, level, data.things, step["now"].dbl.toLong())
                    hint = h.r + ":" + (if (h.r == "ok") h.i.toString() else "") + ":" + (if (h.r == "ok") bits(h.x) else "") + ":" + (if (h.r == "ok") bits(h.y) else "") + ":" + (if (h.r == "cool") h.left.toString() else "")
                }
                val state = bools(st.found) + ";" + st.misses + ";" + st.hints + ";" + st.lastHint
                val before = d.list.size
                d.eq("hidden $li tap $n", r.r + ":" + r.i, step["out"].str)
                d.eq("hidden $li hint $n", hint, if (step["hint"].isNull) null else step["hint"].str)
                d.eq("hidden $li state $n", state, step["st"].str)
                if (d.list.size > before) break
                n++
            }
            d.eq("hidden $li penalty", Hidden.penalty(st), f["penalty"].int)
            d.eq("hidden $li potential", Hidden.potential(st), f["potential"].int)
            d.eq("hidden $li stars", Hidden.stars(st), f["stars"].int)
        }
        return d.list
    }

    // ---------- the attic ----------
    private fun evText(e: AtticEvent): String = when (e) {
        is AtticEvent.Found -> "found:${e.id}:${e.kind}:${e.letter ?: ""}:${e.left}"
        AtticEvent.AllFound -> "allFound"
        is AtticEvent.Hot -> "hot:${e.id}:${e.ok}:${e.why}"
        is AtticEvent.Miss -> "miss:${bits(e.x)}:${bits(e.y)}"
        is AtticEvent.Placed -> "placed:${e.peg}:${e.r}:${e.res.solved}:${e.res.dstPowered}:${e.res.dstDepth}:${e.res.jam.joinToString(",")}:${e.res.powered.joinToString(",")}:${e.res.depth.joinToString(",")}"
        AtticEvent.Machine -> "machine"
        AtticEvent.NoPower -> "nopower"
        is AtticEvent.Word -> "${e.r}:${e.i}"
        AtticEvent.Open -> "open"
        is AtticEvent.Cool -> "cool:${e.ms}"
        is AtticEvent.HintGear -> "hint:gear:${e.peg}:${e.r}:::::"
        is AtticEvent.HintLetter -> "hint:letter:::${e.i}:${e.n}:::"
        is AtticEvent.HintItem -> "hint:item:::::${e.id}:${bits(e.x)}:${bits(e.y)}"
        AtticEvent.HintMachine -> "hint:machine:::::::"
        AtticEvent.HintDoor -> "hint:door:::::::"
        AtticEvent.NoHint -> "nohint"
    }

    private fun atticText(s: AtticState) =
        "found=${s.found.joinToString(",")};placed=${s.placed.joinToString(",")};machine=${s.machine};solved=${bools(s.lock.solved)};reveal=${s.lock.reveal.joinToString(",")}" +
            ";open=${s.open};hintAt=${s.hintAt};hints=${s.hints};misses=${s.misses};t0=${s.t0};t1=${s.t1};seed=${s.seed}"

    fun attic(): List<String> {
        val d = Diffs()
        val fx = fixture("attic")
        val a = data.attic
        for ((si, sc) in fx["scenarios"].list.withIndex()) {
            val st = AtticGame.create(a, sc["seed"].int, 1000)
            var n = 0
            for (step in sc["steps"].list) {
                val it = step["it"]
                val intent = when (it["t"].str) {
                    "tap" -> AtticIntent.Tap(it["x"].dbl, it["y"].dbl, it["k"].dbl(1.0))
                    "place" -> AtticIntent.Place(it["peg"].int, it["r"].int)
                    "word" -> AtticIntent.Word(it["word"].str, it["now"].dbl.toLong())
                    else -> AtticIntent.Hint(it["scope"].str, it["i"].int(-1), it["now"].dbl.toLong())
                }
                val ev = AtticGame.dispatch(a, st, intent)
                val before = d.list.size
                d.eq("attic scenario $si step $n events (${it["t"].str})", ev.joinToString("|") { evText(it) }, step["ev"].str)
                d.eq("attic scenario $si step $n state", atticText(st), step["st"].str)
                if (d.list.size > before) break
                n++
            }
            d.eq("attic scenario $si final", atticText(st), sc["final"].str)
            val stats = AtticGame.stats(st)
            d.eq("attic scenario $si stats", listOf(stats.ms, stats.hints.toLong(), stats.misses.toLong(), stats.stars.toLong()), sc["stats"].list.map { it.dbl.toLong() })
            val obj = AtticGame.objective(a, st)
            d.eq("attic scenario $si objective", obj.t + ":" + (if (obj.t == "find" || obj.t == "lock") obj.left.toString() else ""), sc["objective"].str)
            val back = AtticGame.restore(a, sc["json"].str)
            d.eq("attic scenario $si restored", back?.let { atticText(it) }, if (sc["restored"].isNull) null else sc["restored"].str)
            d.eq("attic scenario $si saved and read again", AtticGame.restore(a, AtticGame.toJson(st))?.let { atticText(it) }, if (sc["restored"].isNull) null else sc["restored"].str)
        }
        for ((i, c) in fx["damaged"].list.withIndex()) {
            val text = Json.write(c["in"].raw)
            d.eq("attic damaged save $i", AtticGame.restore(a, text)?.let { atticText(it) }, if (c["out"].isNull) null else c["out"].str)
        }
        return d.list
    }

    fun gears(): List<String> {
        val d = Diffs()
        val fx = fixture("gears")
        for ((i, c) in fx["cases"].list.withIndex()) {
            val r = Gears.evaluate(data.attic.board, c["placed"].ints().toIntArray())
            d.eq("gears case $i", "${r.solved}|${r.dstPowered}|${r.dstDepth}|${r.jam.joinToString(",")}|${r.powered.joinToString(",")}|${r.depth.joinToString(",")}", c["out"].str)
        }
        for (g in fx["gearPoints"].list) {
            val got = Geo.gearPoints(g[0].dbl)
            val want = g[1].doubles()
            d.eq("gear points ${g[0].dbl} count", got.size, want.size)
            if (got.size == want.size) for (k in got.indices) d.near("gear points ${g[0].dbl} #$k", got[k], want[k])
        }
        return d.list
    }

    fun store(): List<String> {
        val d = Diffs()
        val fx = fixture("store")
        for ((i, c) in fx["restores"].list.withIndex()) {
            val text = if (c["in"].isNull) null else Json.write(c["in"].raw)
            d.eq("store restore $i", sorted(legacy(Json.parse(Store.restore(text).toJson()))), sorted(c["out"].raw))
        }
        val st = Store()
        for ((n, step) in fx["steps"].list.withIndex()) {
            val out: String
            if (step["op"].str == "record") {
                val r = st.record(step["id"].str, step["stars"].int)
                out = "${r.gain}:${r.first}"
            } else {
                val slot = data.palace("andalus").rooms.flatMap { it.slots }.first { it.id == step["slot"].str }
                val r = st.buy(slot, step["variant"].str)
                out = "${r.ok}:${if (r.free) 1 else 0}:${r.reason ?: ""}:${r.need}"
            }
            d.eq("store step $n (${step["op"].str}) result", out, step["out"].str)
            d.eq("store step $n balance", st.balance(), step["bal"].int)
            d.eq("store step $n earned", st.earned(), step["earned"].int)
            if (d.failed()) break
        }
        d.eq("store final", sorted(legacy(Json.parse(st.toJson()))), sorted(fx["final"].raw))
        // the fixture comes from the first 32 levels (ids L1..L32); the later puzzle levels (N1..) are checked in PuzzlesTest
        val first = data.levels.filter { it.id.startsWith("L") }
        val camp = Campaign(first)
        for ((i, c) in fx["campaign"].list.withIndex()) {
            val s = Store.restore(Json.write(c["store"].raw))
            val unlocked = first.indices.joinToString("") { if (camp.unlocked(s, it)) "1" else "0" }
            val rooms = (0..4).joinToString("") { if (camp.roomOpen(s, it)) "1" else "0" }
            d.eq("campaign $i", "$unlocked|${camp.current(s)}|$rooms", c["out"].str)
        }
        d.eq("campaign indexOf", first.map { camp.indexOf(it.id) }, fx["indexOf"].ints())
        d.eq("campaign total", camp.totalStars(), fx["total"].int)
        d.eq("campaign chapterStart", (0..4).map { camp.chapterStart(it) }, fx["chapterStart"].ints())
        return d.list
    }

    fun wheel(): List<String> {
        val d = Diffs()
        for ((ci, c) in fixture("wheel")["cases"].list.withIndex()) {
            val w = Wheel(c["letters"].strings())
            w.max = c["max"].int
            w.shuffle(Rng(c["letters"].list.size))
            d.eq("wheel $ci order", w.order, c["order"].ints())
            for ((n, step) in c["steps"].list.withIndex()) {
                val id = if (step.has("id")) step["id"].int else null
                val out = when (step["op"].str) {
                    "down" -> w.down(id).toString()
                    "move" -> w.move(id).toString()
                    "up" -> w.up().toString()
                    "key" -> w.key(step["ch"].str, if (step["even"].bool(false)) { j: Int -> j % 2 == 0 } else null).toString()
                    else -> { w.backspace(); "" }
                }
                val st = w.sel.joinToString(",") + "|" + w.tap + "|" + w.drag + "|" + w.word()
                val before = d.list.size
                d.eq("wheel $ci step $n (${step["op"].str})", out, step["out"].str)
                d.eq("wheel $ci step $n state", st, step["st"].str)
                if (d.list.size > before) break
            }
            val cs = w.centers(300.0)
            c["centers"].list.forEachIndexed { i, p -> d.near("wheel $ci centre $i x", cs[i].x, p[0].dbl); d.near("wheel $ci centre $i y", cs[i].y, p[1].dbl) }
            d.near("wheel $ci tile size", w.tileSize(300.0), c["tileSize"].dbl)
            c["at"].list.forEachIndexed { i, t -> d.eq("wheel $ci tileAt $i", w.tileAt(cs, 300.0, t[0].dbl, t[1].dbl) ?: -1, t[2].int) }
        }
        return d.list
    }

    // ---------- the data itself ----------
    fun dataFiles(): List<String> {
        val d = Diffs()
        val g = data
        d.eq("levels count", g.levels.size, 352)
        d.eq("chapters", g.chapters, 11)
        d.eq("countries", g.countries.map { it.id }, listOf("andalus", "algeria", "egypt", "sham", "gaza", "iraq", "yemen", "morocco", "tunisia", "palestine", "saudi"))
        // the last summits of the game, whatever is added later: al-Aqsa (Palestine), then the Kaaba (Saudi Arabia)
        run {
            val ids = g.countries.map { it.id }
            d.eq("the last country", ids.last(), "saudi")
            if ("palestine" in ids) d.eq("the one before the last", ids[ids.size - 2], "palestine")
        }
        for ((ci, c) in g.countries.withIndex()) {
            if (g.levelsOf(ci).isEmpty()) d.note("country ${c.id} has no levels")
            if (g.palaceOf(c.id) == null) d.note("country ${c.id} has no palace")
            if (c.name.isEmpty() || c.theme.isEmpty()) d.note("country ${c.id} has no name or theme")
        }
        // the levels of a country are stored together, in order
        var last = -1
        for (l in g.levels) { if (l.ch < last) d.note("level ${l.id} comes after a later country"); last = l.ch }
        g.levels.forEachIndexed { i, l ->
            val ok = when (l.type) {
                LevelType.MATCH3 -> l.ref in g.match.indices
                LevelType.WORDS -> l.ref in g.words.indices
                LevelType.RIDDLE -> l.ref in g.quiz.indices
                LevelType.HIDDEN -> l.ref in g.hidden.indices
                LevelType.ATTIC -> true
                LevelType.WATER -> l.ref in g.puzzles.water.indices
                LevelType.NUTS -> l.ref in g.puzzles.nuts.indices
                LevelType.RECTS -> l.ref in g.puzzles.rects.indices
                LevelType.ARROWS -> l.ref in g.puzzles.arrows.indices
                LevelType.BLOCKS -> l.ref in g.puzzles.blocks.indices
                LevelType.PICS -> l.ref in g.puzzles.pics.indices
                LevelType.PROVERB -> l.ref in g.puzzles.proverbs.indices
                LevelType.TRIVIA -> l.ref in g.trivia.indices
            }
            if (!ok) d.note("level $i (${l.id}) points at missing data ${l.type.key}[${l.ref}]")
        }
        d.eq("match levels", g.match.size, 53)
        d.eq("word wheels", g.words.size, 37)
        d.eq("riddle sets", g.quiz.size, 31)
        d.eq("hidden scenes", g.hidden.size, 22)
        d.eq("contest levels", g.trivia.size, 56)
        d.eq("palaces", g.palaces.map { it.country }, g.countries.map { it.id })
        val patterns = setOf("star", "diamond", "check", "planks", "marble", "mosaic", "zellige", "herring")
        val ids = HashSet<String>()
        for (info in g.palaces) {
            val pal = g.palace(info.id)
            d.eq("${info.id} rooms", pal.rooms.map { it.id }, info.rooms.map { it.id })
            d.eq("${info.id} garden parts", pal.garden.size > 1000, true)
            d.eq("${info.id} lawn below terrace", pal.world.lawnY < pal.world.terraceY, true)
            for ((ri, r) in pal.rooms.withIndex()) {
                val ri2 = info.rooms[ri]
                val tag = "${info.id}/${r.id}"
                d.eq("$tag slots", r.slots.size, 10)
                d.eq("$tag index slots", r.slots.map { it.id to it.cost }, ri2.slots.map { it.id to it.cost })
                d.eq("$tag origin", r.origin.size, 2)
                d.eq("$tag has a shell", r.shell.isNotEmpty(), true)
                d.eq("$tag area/unlock", Triple(r.area, r.price, r.unlock), Triple(ri2.area, ri2.price, ri2.unlock))
                for (type in listOf("walls", "floor", "shape")) d.eq("$tag $type places", r.slots.count { it.type == type }, 1)
                for (s in r.slots) {
                    if (!ids.add(s.id)) d.note("${s.id} is used twice")
                    val max = if (s.type == "floor" || (s.type == "walls" && !r.outdoor)) 6 else 4
                    val min = if (s.type == "floor") 6 else 3
                    if (s.variants.size !in min..max) d.note("${s.id} has ${s.variants.size} looks")
                    if ((s.type == "walls" || s.type == "window" || s.type == "floor" || s.type == "shape") && s.base == null) d.note("${s.id} has no base look")
                    if (s.type != "floor") for (v in s.variants) if (v.parts.isEmpty()) d.note("${s.id}/${v.id} has no parts")
                    if (s.type != "floor" && s.type != "shape") s.base?.let { b -> if (b.parts.isEmpty()) d.note("${s.id}/base has no parts") }
                    if (s.type == "floor") for (v in s.variants + listOfNotNull(s.base)) {
                        val f = v.fields["floor"] as? Map<*, *>
                        if (f == null || f["pat"] !in patterns || (f["a"] as? String)?.startsWith("#") != true) d.note("${s.id}/${v.id} has no floor tiles")
                    }
                }
                val walls = r.slotOfType("walls")!!
                for (v in walls.variants + listOfNotNull(walls.base)) {
                    val tall = v.parts.count { it.t == "tall" }
                    val low = v.parts.count { it.t == "low" }
                    if (r.outdoor) { if (tall + low != 0) d.note("${walls.id}/${v.id}: garden walls must not be tagged") }
                    else if (tall < 8 || low < 6) d.note("${walls.id}/${v.id}: tall $tall low $low")
                }
                val shape = r.slotOfType("shape")!!
                for (v in shape.variants) {
                    val tall = v.parts.count { it.t == "tall" }
                    val low = v.parts.count { it.t == "low" }
                    if (r.outdoor) { if (tall + low != 0) d.note("${shape.id}/${v.id}: garden shapes must not be tagged") }
                    else if (tall == 0 || low == 0) d.note("${shape.id}/${v.id}: tall $tall low $low")
                }
            }
        }
        return d.list
    }

    fun all(): Map<String, () -> List<String>> = linkedMapOf(
        "rng" to ::rng, "text" to ::text, "arabic" to ::arabic, "data" to ::dataFiles, "store" to ::store, "gears" to ::gears, "wheel" to ::wheel,
        "words" to ::words, "quiz" to ::quiz, "hidden" to ::hidden, "attic" to ::attic, "match" to ::match
    )
}
