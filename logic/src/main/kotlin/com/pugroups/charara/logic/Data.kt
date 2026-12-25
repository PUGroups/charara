package com.pugroups.charara.logic

/** The kinds of level; `key` is the name used in the data files. */
enum class LevelType(val key: String) {
    MATCH3("match3"), WORDS("words"), RIDDLE("riddle"), HIDDEN("hidden"), ATTIC("attic"),
    WATER("water"), NUTS("nuts"), RECTS("rects"), ARROWS("arrows"), BLOCKS("blocks"), PICS("pics"), PROVERB("proverb"),
    TRIVIA("trivia"), BUS("bus"), RINGS("rings"), PLANKS("planks"), PATH("path"), ROPES("ropes"),
    BANDS("bands"), CUBES("cubes"), WOOL("wool"), TILES("tiles");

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

// ---------- the palace ----------
/**
 * One piece of geometry (metres, y up, +z towards the viewer): a box, a cylinder (r = top, bottom radius) or a sphere.
 * `t` marks a piece of wall that is only drawn while its room is open ("tall") or closed ("low"); `seg` is the number of segments (0 = the default).
 */
class Part(
    val sh: String, val s: FloatArray, val r: FloatArray, val h: Float, val seg: Int,
    val p: FloatArray, val ro: FloatArray?, val c: String, val m: String, val cut: Boolean, val t: String?
)

class Light(val p: FloatArray, val c: String, val i: Float, val d: Float)

/** One look of a place. `fields` keeps the colours the web version used, for swatches. */
class Variant(val id: String, val name: String, val fields: Map<String, Any?>, val parts: List<Part>, val lights: List<Light>) {
    fun colour(vararg keys: String): String? {
        for (k in keys) {
            val v = fields[k]
            if (v is String && v.startsWith("#")) return v
        }
        return null
    }
}

/**
 * A place in a room that can be furnished. `tall` = it hangs on a wall (only drawn while the room is open), `base` = the look it has before
 * anything is bought (walls and windows are part of the room anyway), `mk` = where the gold marker floats, if not above the place itself.
 */
class Slot(
    val id: String, val name: String, val type: String, val x: Double, val z: Double, val rot: Double,
    val y: Double?, val cost: Int, val variants: List<Variant>, val tall: Boolean, val base: Variant?, val mk: FloatArray?
)

class Floor(val a: String, val b: String, val c: String, val pat: String)

/**
 * A room of a palace: it stands at `origin` (x, z) in the garden; `shell` = floor body, plinth and trim.
 * A story room opens when the player has finished `unlock` (a fraction, 0..1) of the levels of the palace's country;
 * an `area` is bought for `price` stars instead.
 */
class Room(
    val id: String, val name: String, val sub: String, val outdoor: Boolean, val wallH: Double?,
    val wall: String, val band: String, val trim: String, val sky: String, val floor: Floor,
    val origin: FloatArray, val shell: List<Part>, val slots: List<Slot>,
    val area: Boolean = false, val price: Int = 0, val unlock: Double = 0.0,
    /** The radius of the rounded corners of the floor; 0 = square. */
    val round: Float = 0f
) {
    /** The place of this kind (walls, floor, shape), if the room has one. */
    fun slotOfType(type: String): Slot? = slots.firstOrNull { it.type == type }
}

/** The garden around a palace: lawn, a rectangular terrace (x -terraceX..terraceX, z terraceZ0..terraceZ1), sky and light. */
class World(
    val lawnY: Float, val lawnR: Float, val lawnA: String, val lawnB: String, val lawnStripe: Float,
    val terraceX: Float, val terraceZ0: Float, val terraceZ1: Float, val terraceY: Float, val terraceH: Float,
    val terraceA: String, val terraceB: String, val terraceC: String, val terracePat: String,
    val skyTop: String, val skyHorizon: String, val lightSky: String, val lightGround: String, val lightSun: String
)

/** What the game knows about a place before the geometry of its palace is loaded. */
class SlotInfo(val id: String, val name: String, val type: String, val cost: Int)

/** A room as listed in the palace index (small, read at start). See [Room] for `area`, `price` and `unlock`. */
class RoomInfo(
    val id: String, val name: String, val sub: String, val outdoor: Boolean, val area: Boolean, val price: Int, val unlock: Double,
    val slots: List<SlotInfo>
)

/** One palace per country: its rooms in the index, its geometry in [Palace]. */
class PalaceInfo(val id: String, val name: String, val sub: String, val country: String, val rooms: List<RoomInfo>) {
    /** The key under which the purchase of an area of this palace is kept in the [Store]. */
    fun areaKey(r: RoomInfo): String = id + "." + r.id
    val slotCount: Int get() = rooms.sumOf { it.slots.size }
}

/** A palace with all its geometry: loaded when the player first looks at it. */
class Palace(val info: PalaceInfo, val world: World, val garden: List<Part>, val rooms: List<Room>)

/** Everything the game reads from its data files. */
class GameData(
    val levels: List<Level>, val countries: List<Country>, val typeLabels: Map<LevelType, String>,
    val match: List<MatchCfg>, val words: List<WordsLevel>, val quiz: List<QuizLevel>,
    val things: Map<String, Thing>, val hidden: List<HiddenScene>, val attic: AtticData, val palaces: List<PalaceInfo>,
    val puzzles: Puzzles, val trivia: List<TriviaLevel>, private val read: (String) -> String
) {
    val chapters: Int get() = maxOf(countries.size, (levels.maxOfOrNull { it.ch } ?: -1) + 1)

    private val loaded = HashMap<String, Palace>()

    /** The palace of a country (by the country's id), or null. */
    fun palaceOf(country: String): PalaceInfo? = palaces.firstOrNull { it.country == country }

    /** The chapter (index of the country) whose levels open the palace. */
    fun chapterOf(p: PalaceInfo): Int = countries.indexOfFirst { it.id == p.country }

    fun palaceInfo(id: String): PalaceInfo? = palaces.firstOrNull { it.id == id }

    /** The palace with its geometry; the first call reads its file, later calls return the same object. */
    fun palace(id: String): Palace {
        loaded[id]?.let { return it }
        val info = palaceInfo(id) ?: throw IllegalArgumentException("no palace " + id)
        return parsePalace(info, read("palaces/" + id)).also { loaded[id] = it }
    }

    /** Lets go of the geometry of every palace but one (the others are read again when needed). */
    fun keepOnly(id: String) { loaded.keys.retainAll(setOf(id)) }

    /** The levels of one country, as indexes into [levels] (they are stored one country after the other). */
    fun levelsOf(country: Int): IntRange {
        val a = levels.indexOfFirst { it.ch == country }
        if (a < 0) return IntRange.EMPTY
        return a..levels.indexOfLast { it.ch == country }
    }

    /** The summary of a place of any palace. */
    fun slotInfo(id: String): SlotInfo? {
        for (p in palaces) for (r in p.rooms) for (s in r.slots) if (s.id == id) return s
        return null
    }

    companion object {
        fun parseMatchCfg(m: J) = MatchCfg(
            m["name"].str(""), m["w"].int, m["h"].int, m["kinds"].int, m["moves"].int, m["seed"].int(0),
            m["mask"].list.map { it.str }, m["jelly"].list.map { it.str },
            m["goals"].list.map { g -> Goal(g["t"].str, g["k"].int(0), g["n"].int(0)) }
        )

        /** `read("levels")` must return the text of data/levels.json, and so on for match, words, quiz, trivia, hidden, attic, puzzles, palaces/index; a palace is read later, as `read("palaces/andalus")`. */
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
            return GameData(levels, countries, labels, match, words, quiz, things, hidden, attic, parseIndex(read("palaces/index")), puzzles, trivia, read)
        }

        /** data/palaces/index.json: the palaces, their rooms and the cost of every place. */
        fun parseIndex(text: String): List<PalaceInfo> = J(Json.parse(text))["palaces"].list.map { p ->
            PalaceInfo(
                p["id"].str, p["name"].str, p["sub"].str(""), p["country"].str,
                p["rooms"].list.map { r ->
                    RoomInfo(
                        r["id"].str, r["name"].str, r["sub"].str(""), r["outdoor"].bool(false), r["area"].bool(false), r["price"].int(0), r["unlock"].dbl(0.0),
                        r["slots"].list.map { s -> SlotInfo(s["id"].str, s["name"].str, s["type"].str, s["cost"].int) }
                    )
                }
            )
        }

        private fun floats(j: J): FloatArray = j.list.map { it.dbl.toFloat() }.toFloatArray()

        private fun part(p: J) = Part(
            p["sh"].str, if (p.has("s")) floats(p["s"]) else FloatArray(0), if (p["r"].raw is Number) floatArrayOf(p["r"].dbl.toFloat()) else if (p.has("r")) floats(p["r"]) else FloatArray(0),
            p["h"].dbl(0.0).toFloat(), p["seg"].int(0),
            floats(p["p"]), if (p.has("ro")) floats(p["ro"]) else null,
            p["c"].str, p["m"].str("matte"), p["cut"].int(0) != 0, if (p.has("t")) p["t"].str else null
        )

        private fun look(v: J): Variant {
            @Suppress("UNCHECKED_CAST")
            val fields = (v["fields"].raw as? Map<String, Any?>) ?: emptyMap()
            return Variant(
                v["id"].str, v["name"].str, fields, v["parts"].list.map { part(it) },
                v["lights"].list.map { l -> Light(floats(l["p"]), l["c"].str, l["i"].dbl.toFloat(), l["d"].dbl.toFloat()) }
            )
        }

        /** data/palaces/<id>.json: the finished geometry of one palace. */
        fun parsePalace(info: PalaceInfo, text: String): Palace {
            val pj = J(Json.parse(text))
            val rooms = pj["rooms"].list.map { r ->
                Room(
                    r["id"].str, r["name"].str, r["sub"].str(""), r["outdoor"].bool(false),
                    if (r.has("wallH")) r["wallH"].dbl else null,
                    r["wall"].str, r["band"].str, r["trim"].str, r["sky"].str,
                    Floor(r["floor"]["a"].str, r["floor"]["b"].str, r["floor"]["c"].str, r["floor"]["pat"].str),
                    floats(r["origin"]), r["shell"].list.map { part(it) },
                    r["slots"].list.map { s ->
                        Slot(
                            s["id"].str, s["name"].str, s["type"].str, s["pos"][0].dbl, s["pos"][1].dbl, s["rot"].dbl(0.0),
                            if (s.has("y")) s["y"].dbl else null, s["cost"].int,
                            s["variants"].list.map { look(it) }, s["tall"].bool(false),
                            if (s.has("base")) look(s["base"]) else null, if (s.has("mk")) floats(s["mk"]) else null
                        )
                    },
                    r["area"].bool(false), r["price"].int(0), r["unlock"].dbl(0.0), r["round"].dbl(0.0).toFloat()
                )
            }
            val wj = pj["world"]
            val tj = wj["terrace"]
            val world = World(
                wj["lawn"]["y"].dbl.toFloat(), wj["lawn"]["r"].dbl.toFloat(), wj["lawn"]["a"].str, wj["lawn"]["b"].str, wj["lawn"]["stripe"].dbl.toFloat(),
                tj["x"].dbl.toFloat(), tj["z0"].dbl.toFloat(), tj["z1"].dbl.toFloat(), tj["y"].dbl.toFloat(), tj["h"].dbl.toFloat(),
                tj["a"].str, tj["b"].str, tj["c"].str, tj["pat"].str("diamond"),
                wj["sky"]["top"].str, wj["sky"]["horizon"].str, wj["light"]["sky"].str, wj["light"]["ground"].str, wj["light"]["sun"].str
            )
            return Palace(info, world, pj["garden"].list.map { part(it) }, rooms)
        }
    }
}
