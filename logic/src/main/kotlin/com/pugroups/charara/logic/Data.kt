package com.pugroups.charara.logic

/** The kinds of level; `key` is the name used in the data files. */
enum class LevelType(val key: String) {
    MATCH3("match3"), WORDS("words"), RIDDLE("riddle"), HIDDEN("hidden"), ATTIC("attic"),
    WATER("water"), NUTS("nuts"), RECTS("rects"), ARROWS("arrows"), BLOCKS("blocks"), PICS("pics"), PROVERB("proverb"),
    TRIVIA("trivia"), BUS("bus"), RINGS("rings"), PLANKS("planks"), PATH("path"), ROPES("ropes"),
    BANDS("bands"), CUBES("cubes"), WOOL("wool"), TILES("tiles"),
    GOODS("goods"), LIGHT("light"), CANAL("canal"),
    LOOM("loom"), LOCK("lock"), COGS("cogs"), FLOOR("floor"),
    POT("pot"), TOWER("tower"), SAND("sand"), PORT("port"),
    HEAP("heap"), TILT("tilt"), BRIDGE("bridge"), SHADE("shade"),
    // one for each country alone
    CARVE("carve"), GORGE("gorge"), PYRAMID("pyramid"), NORIA("noria"), NETS("nets"), SHIBAM("shibam"),
    VATS("vats"), DOMES("domes"), LANES("lanes"), TRAIN("train"), COLUMNS("columns"), PETRA("petra"), SPHERES("spheres"),
    PEARLS("pearls"), FALAJ("falaj"), INCENSE("incense"), SALT("salt"), PERFUME("perfume"), MOSAIC("mosaic"), TRUCKS("trucks"), TERRACES("terraces"), FERRY("ferry"), MILL("mill"), OASIS("oasis"),
    // played against the clock
    HELIX("helix"), NILES("niles"), DHOWS("dhows"), SKY("sky"), BALLOONS("balloons"), KITES("kites"), DRUMS("drums");

    companion object {
        fun of(key: String): LevelType = values().first { it.key == key }
    }
}

/** One step of the campaign. `ref` indexes the data list of its type (the attic has only one game). */
class Level(val id: String, val ch: Int, val type: LevelType, val ref: Int, val name: String)

/**
 * A country of the journey: its levels (`Level.ch` is the index of the country), its own map, and the room of the palace that
 * opens with it. `theme` picks the look of the map (see core/CountryArt).
 */
class Country(val id: String, val name: String, val sub: String, val theme: String, val room: Int)

// ---------- match-3 ----------
class Goal(val t: String, val k: Int = 0, val n: Int = 0)

class MatchCfg(
    val name: String, val w: Int, val h: Int, val kinds: Int, val moves: Int, val seed: Int,
    val mask: List<String>, val jelly: List<String>, val goals: List<Goal>
) {
    fun withSeed(seed: Int) = MatchCfg(name, w, h, kinds, moves, seed, mask, jelly, goals)
}

// ---------- word wheel ----------
class PlacedWord(val w: String, val r: Int, val c: Int, val d: Char)

class WordsLevel(
    val name: String, val letters: List<String>, val w: Int, val h: Int,
    val words: List<PlacedWord>, val accept: List<String>,
    /** Real words that are not asked for (normalised): forming one is no mistake. */
    val known: Set<String> = emptySet()
)

// ---------- riddles ----------
class Riddle(val q: String, val a: String, val note: String)

class QuizLevel(val name: String, val riddles: List<Riddle>)

// ---------- lost things ----------
class Thing(val id: String, val name: String, val base: Double, val r: Double)
class HRow(val y: Double, val x0: Double, val x1: Double)
class HTarget(val id: String, val row: Int, val x: Double, val s: Double, val rot: Double)

class HiddenScene(
    val name: String, val theme: String, val seed: Int, val w: Int, val h: Int, val cover: Double,
    val rows: List<HRow>, val targets: List<HTarget>
)

/** A target with its final position in the scene (y puts the lowest point of the thing on its row). */
class Placed(val id: String, val name: String, val x: Double, val y: Double, val rot: Double, val s: Double, val r: Double)

// ---------- the attic ----------
class AtticItem(
    val id: String, val name: String, val kind: String, val letter: String?, val r: Int,
    val x: Double, val y: Double, val rot: Double, val s: Double
)

class Rect(val x: Double, val y: Double, val w: Double, val h: Double) {
    fun contains(px: Double, py: Double) = px >= x && px <= x + w && py >= y && py <= y + h
}

class Disc(val x: Double, val y: Double, val r: Double)
class Peg(val x: Double, val y: Double)

class GearBoard(
    val w: Double, val h: Double, val src: Disc, val dst: Disc, val pegs: List<Peg>,
    val radii: List<Int>, val solution: List<Int>
)

class AtticData(
    val sceneW: Double, val sceneH: Double, val items: List<AtticItem>, val machine: Rect, val door: Rect,
    val board: GearBoard, val riddles: List<Riddle>
)

/** Everything the game reads from its data files. */
class GameData(
    val levels: List<Level>, val countries: List<Country>, val typeLabels: Map<LevelType, String>,
    val match: List<MatchCfg>, val words: List<WordsLevel>, val quiz: List<QuizLevel>,
    val things: Map<String, Thing>, val hidden: List<HiddenScene>, val attic: AtticData,
    val puzzles: Puzzles, val trivia: List<TriviaLevel>
) {
    val chapters: Int get() = maxOf(countries.size, (levels.maxOfOrNull { it.ch } ?: -1) + 1)

    /** The levels of one country, as indexes into [levels] (they are stored one country after the other). */
    fun levelsOf(country: Int): IntRange {
        val a = levels.indexOfFirst { it.ch == country }
        if (a < 0) return IntRange.EMPTY
        return a..levels.indexOfLast { it.ch == country }
    }

    companion object {
        fun parseMatchCfg(m: J) = MatchCfg(
            m["name"].str(""), m["w"].int, m["h"].int, m["kinds"].int, m["moves"].int, m["seed"].int(0),
            m["mask"].list.map { it.str }, m["jelly"].list.map { it.str },
            m["goals"].list.map { g -> Goal(g["t"].str, g["k"].int(0), g["n"].int(0)) }
        )

        /** `read("levels")` must return the text of data/levels.json, and so on for match, words, quiz, trivia, hidden, attic and puzzles. */
        fun load(read: (String) -> String): GameData {
            val lv = J(Json.parse(read("levels")))
            val labels = LinkedHashMap<LevelType, String>()
            lv["types"].list.forEach { labels[LevelType.of(it["key"].str)] = it["label"].str }
            val levels = lv["levels"].list.map {
                Level(it["id"].str, it["ch"].int, LevelType.of(it["type"].str), it["ref"].int, it["name"].str)
            }

            val countries = lv["countries"].list.map { Country(it["id"].str, it["name"].str, it["sub"].str(""), it["theme"].str(it["id"].str), it["room"].int(0)) }

            val match = J(Json.parse(read("match"))).list.map { parseMatchCfg(it) }

            val known = J(Json.parse(read("known-words"))).strings().toHashSet()
            val words = J(Json.parse(read("words"))).list.map { l ->
                WordsLevel(
                    l["name"].str, l["letters"].strings(), l["w"].int, l["h"].int,
                    l["words"].list.map { x -> PlacedWord(x["w"].str, x["r"].int, x["c"].int, x["d"].str[0]) },
                    l["accept"].strings(), known
                )
            }

            val quiz = J(Json.parse(read("quiz"))).list.map { l ->
                QuizLevel(l["name"].str, l["riddles"].list.map { r -> Riddle(r["q"].str, r["a"].str, r["note"].str) })
            }

            val hj = J(Json.parse(read("hidden")))
            val things = LinkedHashMap<String, Thing>()
            hj["things"].keys.forEach { id ->
                val t = hj["things"][id]
                things[id] = Thing(id, t["name"].str, t["base"].dbl, t["r"].dbl)
            }
            val hidden = hj["scenes"].list.map { s ->
                HiddenScene(
                    s["name"].str, s["theme"].str, s["seed"].int, s["w"].int, s["h"].int, s["cover"].dbl,
                    s["rows"].list.map { r -> HRow(r["y"].dbl, r["x0"].dbl, r["x1"].dbl) },
                    s["targets"].list.map { t -> HTarget(t["id"].str, t["row"].int, t["x"].dbl, t["s"].dbl, t["rot"].dbl(0.0)) }
                )
            }

            val aj = J(Json.parse(read("attic")))
            val bj = aj["board"]
            fun disc(d: J) = Disc(d["x"].dbl, d["y"].dbl, d["r"].dbl)
            fun rect(d: J) = Rect(d["x"].dbl, d["y"].dbl, d["w"].dbl, d["h"].dbl)
            val attic = AtticData(
                aj["scene"]["w"].dbl, aj["scene"]["h"].dbl,
                aj["items"].list.map { i ->
                    AtticItem(
                        i["id"].str, i["name"].str, i["kind"].str, if (i.has("letter")) i["letter"].str else null, i["r"].int(0),
                        i["x"].dbl, i["y"].dbl, i["rot"].dbl(0.0), i["s"].dbl(1.0)
                    )
                },
                rect(aj["hot"]["machine"]), rect(aj["hot"]["door"]),
                GearBoard(
                    bj["w"].dbl, bj["h"].dbl, disc(bj["src"]), disc(bj["dst"]),
                    bj["pegs"].list.map { Peg(it["x"].dbl, it["y"].dbl) }, bj["radii"].ints(), bj["solution"].ints()
                ),
                aj["riddles"].list.map { r -> Riddle(r["q"].str, r["a"].str, r["note"].str) }
            )

            val puzzles = Puzzles.parse(read("puzzles"))
            val trivia = J(Json.parse(read("trivia"))).list.map { l ->
                TriviaLevel(l["name"].str, l["topic"].str, l["qs"].list.map { q -> TriviaQ(q["q"].str, q["o"].strings(), q["n"].str) })
            }
            return GameData(levels, countries, labels, match, words, quiz, things, hidden, attic, puzzles, trivia)
        }
    }
}
