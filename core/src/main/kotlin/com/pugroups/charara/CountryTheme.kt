package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** A landmark on a map: `t` is how far along the road it stands (0 start, 1 end), `side` the side of the road it likes (-1 left, 1 right). */
internal class LmSpec(val kind: String, val t: Float, val side: Int, val coast: Boolean = false, val scale: Float = 1f)

/** A kind of small thing on the ground and how often it is chosen. */
internal class PropW(val kind: Int, val w: Int)

/** A river across the map, just above level `afterNode` (0-based): the road crosses it on a bridge. */
internal class RiverSpec(val afterNode: Int, val amp: Float, val width: Float, val phase: Float, val stone: Boolean, val valley: Boolean)

/** Everything that makes one country's map look like that country: colours, the river, the landmarks, the trees. */
internal class Theme(
    val id: String,
    val seed: Int,
    /** The phase of the zig-zag of the road. */
    val phase: Float,
    val sky: Color, val skyLow: Color,
    val farRange: Color, val nearRange: Color, val snow: Color?, val rangeH: Float,
    val groundFar: Color, val groundMid: Color, val groundNear: Color, val patch: Color, val patch2: Color,
    val beach: Color, val sea: Color, val seaLow: Color, val seaLight: Color,
    val path: Color, val pathEdge: Color,
    val river: RiverSpec?, val water: Color, val bank: Color,
    val landmarks: List<LmSpec>, val top: String,
    val props: List<PropW>,
    /** The kinds of bird (indices of `Birds.kinds`) that cross this map, one entry per chance. */
    val birds: IntArray,
    /** 0 = caravel with a square sail, 1 = dhow with a lateen sail, 2 = felucca. */
    val boat: Int
)

internal object Themes {
    private fun c(s: String): Color = Pal.hex(s)

    val andalus = Theme(
        "andalus", 7101, 0.4f,
        c("#6fbfec"), c("#dcf1f6"),
        c("#a7bdd6"), c("#85a58f"), c("#ffffff"), 150f,
        c("#b3d46f"), c("#92c85d"), c("#7bba51"), c("#6caa49"), c("#a2d066"),
        c("#f3e0ae"), c("#2d9cc8"), c("#3bbad2"), c("#9ae5ea"),
        c("#fdf0cb"), c("#d6b574"),
        RiverSpec(3, 10f, 46f, 0.8f, true, false), c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("andalus.giralda", 0.13f, -1), LmSpec("andalus.torre", 0.32f, 1), LmSpec("andalus.mezquita", 0.62f, 1)),
        "andalus.alhambra",
        listOf(PropW(Props.OLIVE, 30), PropW(Props.ROUND, 8), PropW(Props.BUSH, 10), PropW(Props.FLOWERS, 8), PropW(Props.HOUSES, 6),
            PropW(Props.CYPRESS, 8), PropW(Props.ORANGE, 8), PropW(Props.ROCK, 3), PropW(Props.AGAVE, 6), PropW(Props.PALM, 4)),
        intArrayOf(2, 1, 1, 3, 3, 6, 0), 0
    )

    val algeria = Theme(
        "algeria", 7202, 2.3f,
        c("#6dbdea"), c("#f4edd2"),
        c("#d3bb91"), c("#b48d64"), null, 130f,
        c("#e9d196"), c("#bdc56a"), c("#85c057"), c("#a8b858"), c("#dcc77f"),
        c("#f5e3b2"), c("#2a94c1"), c("#37b6cf"), c("#98e3e6"),
        c("#fdf0cb"), c("#c9a566"),
        null, c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("algeria.mosque", 0f, 1, true), LmSpec("algeria.casbah", 0.14f, -1), LmSpec("algeria.timgad", 0.36f, 1),
            LmSpec("algeria.mansourah", 0.54f, -1), LmSpec("algeria.constantine", 0.72f, 1)),
        "algeria.mzab",
        listOf(PropW(Props.PALM, 16), PropW(Props.AGAVE, 14), PropW(Props.ROCK, 10), PropW(Props.BUSH, 10), PropW(Props.MUD, 6),
            PropW(Props.COLUMN, 5), PropW(Props.ROUND, 6), PropW(Props.FLOWERS, 4), PropW(Props.OLIVE, 8), PropW(Props.HOUSES, 4)),
        intArrayOf(0, 1, 7, 7, 6, 4, 3), 1
    )

    val egypt = Theme(
        "egypt", 7303, 4.1f,
        c("#7ccbe9"), c("#f7f0d6"),
        c("#e2cb9e"), c("#caa977"), null, 100f,
        c("#efdaa6"), c("#e9d397"), c("#97c962"), c("#dcc283"), c("#f3e2b1"),
        c("#f6e5b6"), c("#2c9bc5"), c("#3bbdd1"), c("#9fe5e8"),
        c("#fff3d4"), c("#c79a58"),
        RiverSpec(4, 12f, 56f, 2.0f, false, true), c("#46b3d8"), c("#8fc760"),
        listOf(LmSpec("egypt.qaitbay", 0f, -1, true), LmSpec("egypt.tulun", 0.20f, -1), LmSpec("egypt.azhar", 0.38f, 1), LmSpec("egypt.citadel", 0.72f, -1)),
        "egypt.pyramids",
        listOf(PropW(Props.PALM, 24), PropW(Props.BUSH, 6), PropW(Props.ROCK, 6), PropW(Props.FLOWERS, 3), PropW(Props.MUD, 8),
            PropW(Props.OBELISK, 2), PropW(Props.ROUND, 6), PropW(Props.COLUMN, 2), PropW(Props.AGAVE, 4), PropW(Props.HOUSES, 3)),
        intArrayOf(5, 5, 3, 7, 0, 6, 1), 2
    )

    val sham = Theme(
        "sham", 7404, 1.2f,
        c("#72c0ec"), c("#e8f3f3"),
        c("#9db1c6"), c("#7f9d86"), c("#f4f8fa"), 170f,
        c("#bcc388"), c("#9ec164"), c("#7dbd57"), c("#8da958"), c("#b2c06c"),
        c("#f2deac"), c("#2b98c4"), c("#38b9d0"), c("#9ae4e8"),
        c("#fdf0cb"), c("#d1b176"),
        RiverSpec(4, 14f, 42f, 4.0f, true, false), c("#52b6d6"), c("#cfe2a0"),
        listOf(LmSpec("sham.sidon", 0f, -1, true), LmSpec("sham.krak", 0.24f, 1), LmSpec("sham.palmyra", 0.40f, -1), LmSpec("sham.aleppo", 0.68f, 1)),
        "sham.umayyadTop",
        listOf(PropW(Props.CEDAR, 16), PropW(Props.OLIVE, 14), PropW(Props.PINE, 8), PropW(Props.ROUND, 6), PropW(Props.BUSH, 8),
            PropW(Props.ROCK, 8), PropW(Props.FLOWERS, 6), PropW(Props.CYPRESS, 6), PropW(Props.HOUSES, 6), PropW(Props.AGAVE, 3)),
        intArrayOf(2, 6, 6, 3, 1, 0, 7), 1
    )

    val palestine = Theme(
        "palestine", 7505, 3.1f,
        c("#74c2ee"), c("#eef4ee"),
        c("#b8b2a0"), c("#97a583"), null, 120f,
        c("#d3cb92"), c("#a9c06a"), c("#86b85a"), c("#94ab55"), c("#bdc77a"),
        c("#f1dfb0"), c("#2b98c4"), c("#38b9d0"), c("#9ae4e8"),
        c("#fdf0cb"), c("#d3b57a"),
        null, c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("palestine.acre", 0f, -1, true), LmSpec("palestine.hisham", 0.2f, 1), LmSpec("palestine.ibrahimi", 0.42f, -1), LmSpec("palestine.damascus", 0.66f, 1)),
        "palestine.aqsa",
        listOf(PropW(Props.OLIVE, 34), PropW(Props.CYPRESS, 10), PropW(Props.ROCK, 8), PropW(Props.BUSH, 10), PropW(Props.FLOWERS, 8),
            PropW(Props.HOUSES, 6), PropW(Props.AGAVE, 6), PropW(Props.ROUND, 5), PropW(Props.ORANGE, 5), PropW(Props.PALM, 3)),
        intArrayOf(3, 7, 6, 1, 2, 0, 3), 1
    )

    val gaza = Theme(
        "gaza", 7606, 5.2f,
        c("#78c6ee"), c("#f4efd8"),
        c("#d8c9a0"), c("#bfae82"), null, 70f,
        c("#ecd9a0"), c("#d6cf84"), c("#9fc65c"), c("#c2b86a"), c("#e6d89a"),
        c("#f6e6b8"), c("#2796c8"), c("#35b8d4"), c("#9fe6ea"),
        c("#fff3d4"), c("#cfa968"),
        null, c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("gaza.port", 0f, -1, true), LmSpec("gaza.basha", 0.28f, 1), LmSpec("gaza.hashim", 0.54f, -1)),
        "gaza.omari",
        listOf(PropW(Props.PALM, 22), PropW(Props.ORANGE, 16), PropW(Props.OLIVE, 8), PropW(Props.BUSH, 9), PropW(Props.FLOWERS, 5),
            PropW(Props.HOUSES, 6), PropW(Props.ROUND, 5), PropW(Props.AGAVE, 6), PropW(Props.MUD, 3), PropW(Props.ROCK, 3)),
        intArrayOf(0, 0, 5, 4, 3, 1, 7), 1
    )

    /** In the order of the journey. Saudi Arabia (the Kaaba) and Palestine (al-Aqsa) are always the two last. */
    val all = listOf(andalus, algeria, egypt, sham, gaza, palestine)

    fun of(id: String): Theme = all.firstOrNull { it.id == id } ?: all[0]
}
