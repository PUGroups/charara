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
        listOf(LmSpec("sham.arwad", 0f, -1, true), LmSpec("sham.krak", 0.24f, 1), LmSpec("sham.palmyra", 0.40f, -1), LmSpec("sham.aleppo", 0.68f, 1)),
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


    val iraq = Theme(
        "iraq", 7707, 0.9f,
        c("#7ac4ec"), c("#f6efd8"),
        c("#d6c5a2"), c("#bfa97e"), null, 70f,
        c("#e8d49a"), c("#c9c47a"), c("#8fc55c"), c("#b7b866"), c("#dccb86"),
        c("#f4e2b0"), c("#2a94c1"), c("#37b6cf"), c("#98e3e6"),
        c("#fdf0cb"), c("#cdaa6a"),
        RiverSpec(4, 14f, 54f, 1.6f, false, true), c("#4fb6d8"), c("#a7cf72"),
        listOf(LmSpec("iraq.ukhaidir", 0.14f, -1), LmSpec("iraq.mustansiriya", 0.38f, 1), LmSpec("iraq.malwiya", 0.62f, -1)),
        "iraq.roundCity",
        listOf(PropW(Props.PALM, 30), PropW(Props.ROUND, 6), PropW(Props.BUSH, 8), PropW(Props.REEDS, 10), PropW(Props.MUD, 8),
            PropW(Props.ROCK, 4), PropW(Props.FLOWERS, 3), PropW(Props.HOUSES, 6), PropW(Props.OLIVE, 3)),
        intArrayOf(2, 4, 5, 3, 6, 7, 2), 1
    )

    val yemen = Theme(
        "yemen", 7808, 2.7f,
        c("#78bde8"), c("#f6edd6"),
        c("#b7a58e"), c("#8f9a6c"), null, 190f,
        c("#d9c690"), c("#b5c46a"), c("#7dbd52"), c("#9fb85c"), c("#cdbf7a"),
        c("#f2dcae"), c("#2a98c4"), c("#38b9d0"), c("#9ae4e8"),
        c("#fdf0cb"), c("#c9a566"),
        null, c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("yemen.marib", 0.16f, -1), LmSpec("yemen.sanaa", 0.42f, 1), LmSpec("yemen.shibam", 0.66f, -1)),
        "yemen.darAlHajar",
        listOf(PropW(Props.AGAVE, 10), PropW(Props.ROCK, 12), PropW(Props.BUSH, 10), PropW(Props.ROUND, 8), PropW(Props.PALM, 10),
            PropW(Props.HOUSES, 8), PropW(Props.MUD, 8), PropW(Props.FLOWERS, 3), PropW(Props.COLUMN, 3)),
        intArrayOf(7, 6, 1, 3, 3, 4, 0), 1
    )

    val morocco = Theme(
        "morocco", 7909, 3.6f,
        c("#6dbdea"), c("#e8f3f3"),
        c("#a3b3c9"), c("#8fa48b"), c("#ffffff"), 190f,
        c("#d9b88a"), c("#a9c25f"), c("#7bba51"), c("#8da958"), c("#d6b27c"),
        c("#f3e0ae"), c("#2386b8"), c("#33a6cc"), c("#94e0e6"),
        c("#fdf0cb"), c("#c9a566"),
        RiverSpec(3, 12f, 40f, 2.4f, true, false), c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("morocco.aitBenhaddou", 0.12f, -1), LmSpec("morocco.qarawiyyin", 0.3f, 1), LmSpec("morocco.koutoubia", 0.5f, -1), LmSpec("morocco.hassanTower", 0.7f, 1)),
        "morocco.hassanII",
        listOf(PropW(Props.ORANGE, 14), PropW(Props.OLIVE, 14), PropW(Props.PALM, 10), PropW(Props.AGAVE, 6), PropW(Props.ROCK, 8),
            PropW(Props.BUSH, 8), PropW(Props.FLOWERS, 5), PropW(Props.MUD, 8), PropW(Props.HOUSES, 6), PropW(Props.CEDAR, 6), PropW(Props.ROUND, 4)),
        intArrayOf(2, 2, 1, 7, 0, 3, 6), 0
    )

    val tunisia = Theme(
        "tunisia", 8010, 4.6f,
        c("#6fc1ec"), c("#f4f0dc"),
        c("#c7b69a"), c("#a99a74"), null, 90f,
        c("#e6d3a0"), c("#bfc86c"), c("#84c05a"), c("#a7b85a"), c("#dcc582"),
        c("#f5e3b2"), c("#2994c6"), c("#37b6cf"), c("#98e3e6"),
        c("#fdf0cb"), c("#c9a566"),
        null, c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("tunisia.ribat", 0f, -1, true), LmSpec("tunisia.sidiBouSaid", 0.26f, 1), LmSpec("tunisia.zaytuna", 0.5f, -1)),
        "tunisia.kairouan",
        listOf(PropW(Props.OLIVE, 26), PropW(Props.PALM, 12), PropW(Props.AGAVE, 8), PropW(Props.ROCK, 6), PropW(Props.BUSH, 8),
            PropW(Props.FLOWERS, 8), PropW(Props.HOUSES, 8), PropW(Props.ROUND, 4), PropW(Props.ORANGE, 5), PropW(Props.CYPRESS, 5)),
        intArrayOf(4, 0, 4, 2, 1, 3, 7), 1
    )

    val saudi = Theme(
        "saudi", 8111, 5.9f,
        c("#78c6ee"), c("#f8efd6"),
        c("#c9a17a"), c("#a98760"), null, 120f,
        c("#f0dca0"), c("#e6cc8a"), c("#a8c65e"), c("#dcc27a"), c("#efd9a0"),
        c("#f6e5b6"), c("#2c9bc5"), c("#3bbdd1"), c("#9fe5e8"),
        c("#fff3d4"), c("#c79a58"),
        null, c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("saudi.jeddah", 0f, -1, true), LmSpec("saudi.hegra", 0.3f, 1), LmSpec("saudi.diriyah", 0.58f, -1)),
        "saudi.kaaba",
        listOf(PropW(Props.PALM, 26), PropW(Props.ROCK, 12), PropW(Props.BUSH, 8), PropW(Props.AGAVE, 4), PropW(Props.MUD, 8),
            PropW(Props.HOUSES, 4), PropW(Props.FLOWERS, 2), PropW(Props.ROUND, 6)),
        intArrayOf(3, 6, 3, 7, 6, 0, 1), 1
    )

    val libya = Theme(
        "libya", 9011, 1.7f,
        c("#74c2ec"), c("#f6eed6"),
        c("#d8c49a"), c("#c0a672"), null, 90f,
        c("#ecd59c"), c("#d9c27e"), c("#a3c462"), c("#cdb46c"), c("#f0dca8"),
        c("#f6e5b6"), c("#2590c0"), c("#36b2cc"), c("#9ae4e8"),
        c("#fdf0cb"), c("#c9a062"),
        null, c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("libya.tripoli", 0f, -1, true), LmSpec("libya.ghadames", 0.44f, 1)),
        "libya.leptis",
        listOf(PropW(Props.PALM, 24), PropW(Props.OLIVE, 14), PropW(Props.AGAVE, 8), PropW(Props.ROCK, 10), PropW(Props.BUSH, 8), PropW(Props.HOUSES, 6), PropW(Props.COLUMN, 6), PropW(Props.FLOWERS, 3), PropW(Props.MUD, 5)),
        intArrayOf(4, 0, 7, 3, 1, 6, 4), 1
    )

    val sudan = Theme(
        "sudan", 9022, 4.9f,
        c("#7cc6e8"), c("#f8ecd0"),
        c("#dcbf90"), c("#c39a66"), null, 80f,
        c("#ecd096"), c("#dcc27c"), c("#8fc55c"), c("#cdb068"), c("#e8cf94"),
        c("#f4dfae"), c("#2a94c0"), c("#38b6cf"), c("#98e3e6"),
        c("#fdeec6"), c("#c4955a"),
        RiverSpec(5, 13f, 56f, 1.1f, false, true), c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("sudan.suakin", 0f, -1, true), LmSpec("sudan.barkal", 0.44f, 1)),
        "sudan.meroe",
        listOf(PropW(Props.PALM, 22), PropW(Props.ROUND, 10), PropW(Props.BUSH, 8), PropW(Props.MUD, 10), PropW(Props.ROCK, 8), PropW(Props.REEDS, 4), PropW(Props.AGAVE, 5), PropW(Props.FLOWERS, 3)),
        intArrayOf(5, 5, 4, 7, 3, 2, 6), 2
    )

    val mauritania = Theme(
        "mauritania", 9033, 0.2f,
        c("#80c8ea"), c("#faecd0"),
        c("#e2c08c"), c("#cfa368"), null, 70f,
        c("#f0d49a"), c("#e6c886"), c("#c2bf6c"), c("#dcb878"), c("#f4ddac"),
        c("#f8e6ba"), c("#238ab8"), c("#33aac8"), c("#98e3e6"),
        c("#fff1d0"), c("#c99a5c"),
        null, c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("mauritania.pirogues", 0f, -1, true), LmSpec("mauritania.ouadane", 0.44f, 1)),
        "mauritania.chinguetti",
        listOf(PropW(Props.PALM, 22), PropW(Props.ROCK, 14), PropW(Props.AGAVE, 10), PropW(Props.BUSH, 6), PropW(Props.MUD, 10), PropW(Props.ROUND, 3), PropW(Props.FLOWERS, 2)),
        intArrayOf(0, 0, 4, 7, 5, 3, 0), 1
    )

    val lebanon = Theme(
        "lebanon", 9044, 2.1f,
        c("#6cbcee"), c("#e6f3f6"),
        c("#a2b6cc"), c("#7f9f86"), c("#ffffff"), 200f,
        c("#b9cf7c"), c("#98c860"), c("#7cbc52"), c("#72aa4c"), c("#a8d068"),
        c("#f2dfae"), c("#2590c4"), c("#36b4d0"), c("#9ae5ea"),
        c("#fdf0cb"), c("#d1b176"),
        RiverSpec(4, 12f, 40f, 0.6f, true, false), c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("lebanon.raouche", 0f, -1, true), LmSpec("lebanon.beiteddine", 0.44f, 1)),
        "lebanon.baalbek",
        listOf(PropW(Props.CEDAR, 26), PropW(Props.PINE, 12), PropW(Props.OLIVE, 12), PropW(Props.ROUND, 8), PropW(Props.FLOWERS, 8), PropW(Props.HOUSES, 8), PropW(Props.CYPRESS, 6), PropW(Props.ROCK, 6), PropW(Props.BUSH, 6), PropW(Props.ORANGE, 4)),
        intArrayOf(2, 6, 3, 1, 0, 7, 3), 0
    )

    val jordan = Theme(
        "jordan", 9055, 5.4f,
        c("#7ac2ec"), c("#f8ead6"),
        c("#cf9a7c"), c("#b27a5a"), null, 150f,
        c("#e6c390"), c("#cdbb74"), c("#94bf5e"), c("#c9a066"), c("#ddb884"),
        c("#f4dfae"), c("#2a94c0"), c("#38b6cf"), c("#98e3e6"),
        c("#fdeed0"), c("#c4925e"),
        RiverSpec(3, 11f, 38f, 3.1f, true, false), c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("jordan.jerash", 0.2f, 1), LmSpec("jordan.wadiRum", 0.5f, -1)),
        "jordan.petra",
        listOf(PropW(Props.OLIVE, 16), PropW(Props.ROCK, 16), PropW(Props.BUSH, 10), PropW(Props.AGAVE, 8), PropW(Props.COLUMN, 6), PropW(Props.PALM, 8), PropW(Props.HOUSES, 6), PropW(Props.FLOWERS, 6), PropW(Props.MUD, 4), PropW(Props.CYPRESS, 4)),
        intArrayOf(7, 6, 3, 1, 6, 2, 7), 1
    )

    val kuwait = Theme(
        "kuwait", 9066, 3.3f,
        c("#7ccaf0"), c("#f6f0dc"),
        c("#dccba4"), c("#c9b484"), null, 50f,
        c("#efdcaa"), c("#e2cd8e"), c("#b0c76a"), c("#d8c280"), c("#f3e3b6"),
        c("#f8e9c0"), c("#1f93c4"), c("#34b4d2"), c("#a0e8ec"),
        c("#fff4d8"), c("#cba768"),
        null, c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("kuwait.boom", 0f, -1, true), LmSpec("kuwait.redFort", 0.44f, 1)),
        "kuwait.kuwaitTowers",
        listOf(PropW(Props.PALM, 28), PropW(Props.BUSH, 12), PropW(Props.AGAVE, 8), PropW(Props.ROCK, 6), PropW(Props.HOUSES, 8), PropW(Props.FLOWERS, 8), PropW(Props.MUD, 4), PropW(Props.ROUND, 4)),
        intArrayOf(0, 4, 3, 5, 0, 7, 4), 1
    )

    val bahrain = Theme(
        "bahrain", 9077, 1.0f,
        c("#76c8f0"), c("#f2f2e2"),
        c("#d6c8a4"), c("#c2b086"), null, 45f,
        c("#ecd8a4"), c("#d2ca82"), c("#8fc760"), c("#c4bc74"), c("#eedfae"),
        c("#f8e9c2"), c("#18a0c4"), c("#34c0d2"), c("#a6ecec"),
        c("#fff4d8"), c("#cba768"),
        null, c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("bahrain.pearlBoat", 0f, -1, true), LmSpec("bahrain.fateh", 0.44f, 1)),
        "bahrain.qalatBahrain",
        listOf(PropW(Props.PALM, 34), PropW(Props.BUSH, 10), PropW(Props.FLOWERS, 8), PropW(Props.HOUSES, 8), PropW(Props.AGAVE, 5), PropW(Props.ROCK, 4), PropW(Props.ROUND, 6), PropW(Props.MUD, 4)),
        intArrayOf(0, 5, 4, 3, 0, 1, 4), 1
    )

    val qatar = Theme(
        "qatar", 9088, 2.9f,
        c("#7cc8ee"), c("#f8f0da"),
        c("#dfc9a0"), c("#ccb07c"), null, 50f,
        c("#f0dba6"), c("#e8d192"), c("#b4c66a"), c("#e0c684"), c("#f6e4b8"),
        c("#f8e8bc"), c("#1c98c4"), c("#36b8d2"), c("#a2eaec"),
        c("#fff4d8"), c("#cda464"),
        null, c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("qatar.corniche", 0f, -1, true), LmSpec("qatar.zubarah", 0.44f, 1)),
        "qatar.museum",
        listOf(PropW(Props.PALM, 26), PropW(Props.BUSH, 10), PropW(Props.ROCK, 8), PropW(Props.AGAVE, 8), PropW(Props.HOUSES, 7), PropW(Props.FLOWERS, 6), PropW(Props.MUD, 4), PropW(Props.REEDS, 3)),
        intArrayOf(4, 0, 3, 5, 7, 4, 0), 1
    )

    val uae = Theme(
        "uae", 9099, 4.4f,
        c("#74c4ee"), c("#faeeda"),
        c("#d8a884"), c("#bd8a62"), null, 110f,
        c("#f0cf9a"), c("#e2bf82"), c("#a2c464"), c("#d8b276"), c("#f3d8a8"),
        c("#f8e6ba"), c("#1f9ac8"), c("#38b8d6"), c("#a4eaee"),
        c("#fff2d6"), c("#cc9c60"),
        null, c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("uae.fahidi", 0f, -1, true), LmSpec("uae.zayedMosque", 0.44f, 1)),
        "uae.burjKhalifa",
        listOf(PropW(Props.PALM, 28), PropW(Props.BUSH, 10), PropW(Props.ROCK, 8), PropW(Props.AGAVE, 6), PropW(Props.HOUSES, 8), PropW(Props.FLOWERS, 8), PropW(Props.ROUND, 6), PropW(Props.MUD, 3)),
        intArrayOf(3, 3, 0, 4, 5, 7, 0), 1
    )

    val oman = Theme(
        "oman", 9110, 0.6f,
        c("#74c0ea"), c("#f4eedc"),
        c("#b49a84"), c("#94806a"), null, 200f,
        c("#e2cc98"), c("#bcc472"), c("#82bd58"), c("#aeb464"), c("#d6c084"),
        c("#f4e2b2"), c("#218fc0"), c("#34b0ce"), c("#9ce6ea"),
        c("#fdf0cb"), c("#c69e64"),
        RiverSpec(4, 12f, 36f, 2.2f, true, false), c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("oman.sur", 0f, -1, true), LmSpec("oman.nizwa", 0.44f, 1)),
        "oman.qaboos",
        listOf(PropW(Props.PALM, 26), PropW(Props.ROCK, 16), PropW(Props.BUSH, 8), PropW(Props.AGAVE, 8), PropW(Props.ROUND, 6), PropW(Props.HOUSES, 6), PropW(Props.MUD, 6), PropW(Props.FLOWERS, 5)),
        intArrayOf(6, 3, 4, 0, 1, 7, 6), 1
    )

    val somalia = Theme(
        "somalia", 9121, 3.8f,
        c("#70c4f0"), c("#f2f0dc"),
        c("#cdb290"), c("#ae926a"), null, 100f,
        c("#e6cb90"), c("#c8c274"), c("#8cc25a"), c("#bcae62"), c("#dcc486"),
        c("#f6e4b6"), c("#1c9cca"), c("#36bcd6"), c("#a4ecee"),
        c("#fdf0cb"), c("#c79a5c"),
        RiverSpec(5, 12f, 44f, 5.0f, false, true), c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("somalia.lighthouse", 0f, -1, true), LmSpec("somalia.laasGeel", 0.44f, 1)),
        "somalia.fakrAdDin",
        listOf(PropW(Props.ROUND, 14), PropW(Props.PALM, 18), PropW(Props.AGAVE, 12), PropW(Props.BUSH, 12), PropW(Props.ROCK, 8), PropW(Props.HOUSES, 6), PropW(Props.FLOWERS, 4), PropW(Props.MUD, 6)),
        intArrayOf(5, 4, 0, 7, 1, 3, 5), 1
    )

    val djibouti = Theme(
        "djibouti", 9132, 5.7f,
        c("#78c4ec"), c("#f6ecd8"),
        c("#8a7a70"), c("#6f6058"), null, 140f,
        c("#dcc094"), c("#c9b27a"), c("#9fb862"), c("#b8a068"), c("#d0b084"),
        c("#f6e8c6"), c("#1a98be"), c("#34bcc8"), c("#a2ecea"),
        c("#fdf0d2"), c("#bf966a"),
        null, c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("djibouti.assal", 0.2f, 1), LmSpec("djibouti.chimneys", 0.5f, -1)),
        "djibouti.hamoudi",
        listOf(PropW(Props.ROCK, 22), PropW(Props.AGAVE, 14), PropW(Props.BUSH, 10), PropW(Props.PALM, 12), PropW(Props.MUD, 6), PropW(Props.HOUSES, 6), PropW(Props.REEDS, 4), PropW(Props.FLOWERS, 3)),
        intArrayOf(4, 5, 0, 7, 3, 4, 1), 1
    )

    val comoros = Theme(
        "comoros", 9143, 2.5f,
        c("#6ac2f0"), c("#e6f6f2"),
        c("#7fa08c"), c("#5f8a66"), null, 170f,
        c("#a8cf74"), c("#84c45a"), c("#62b04a"), c("#5aa244"), c("#98cc66"),
        c("#f8ecc8"), c("#12a0c8"), c("#30c2d4"), c("#a6f0ee"),
        c("#fdf0cb"), c("#cbac70"),
        null, c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("comoros.moroni", 0f, -1, true), LmSpec("comoros.mutsamudu", 0.44f, 1)),
        "comoros.karthala",
        listOf(PropW(Props.PALM, 34), PropW(Props.ROUND, 16), PropW(Props.FLOWERS, 14), PropW(Props.BUSH, 12), PropW(Props.ORANGE, 5), PropW(Props.ROCK, 6), PropW(Props.HOUSES, 6), PropW(Props.AGAVE, 3)),
        intArrayOf(4, 0, 3, 1, 2, 4, 0), 0
    )

    val turkey = Theme(
        "turkey", 9201, 3.1f,
        c("#70c0ec"), c("#eef4ee"),
        c("#a9b8c4"), c("#8da07e"), c("#ffffff"), 170f,
        c("#c9d47a"), c("#9fca5e"), c("#7cba52"), c("#8fb856"), c("#d8cf86"),
        c("#f5e6ba"), c("#2590c4"), c("#37b4d2"), c("#9ce4ea"),
        c("#fdf0cb"), c("#cfae70"),
        RiverSpec(4, 12f, 40f, 1.6f, true, false), c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("turkey.galata", 0f, -1, true), LmSpec("turkey.cappadocia", 0.44f, 1)),
        "turkey.blueMosque",
        listOf(PropW(Props.CYPRESS, 14), PropW(Props.ROUND, 12), PropW(Props.OLIVE, 10), PropW(Props.PINE, 8), PropW(Props.BUSH, 10), PropW(Props.FLOWERS, 14), PropW(Props.HOUSES, 10), PropW(Props.ROCK, 5)),
        intArrayOf(3, 3, 0, 1, 2, 4, 6), 0
    )

    val uzbekistan = Theme(
        "uzbekistan", 9212, 1.2f,
        c("#78c6ee"), c("#f6eed8"),
        c("#c9b49a"), c("#a98f6c"), c("#ffffff"), 160f,
        c("#ecd9a0"), c("#cfcf7c"), c("#a2c562"), c("#c9b76e"), c("#e6d294"),
        c("#f3e4b4"), c("#3a9cc4"), c("#52bcd2"), c("#a8e6ea"),
        c("#fdf0cb"), c("#c9a262"),
        RiverSpec(5, 11f, 38f, 3.4f, true, false), c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("uzbekistan.kalyan", 0f, -1, true), LmSpec("uzbekistan.khiva", 0.44f, 1)),
        "uzbekistan.registan",
        listOf(PropW(Props.ROUND, 18), PropW(Props.BUSH, 12), PropW(Props.FLOWERS, 12), PropW(Props.MUD, 12), PropW(Props.ROCK, 8), PropW(Props.AGAVE, 3), PropW(Props.ORANGE, 10), PropW(Props.REEDS, 5)),
        intArrayOf(7, 7, 3, 0, 1, 6, 2), 1
    )

    val pakistan = Theme(
        "pakistan", 9223, 5.0f,
        c("#74c0ea"), c("#eef2ea"),
        c("#b4bdc8"), c("#8b9c84"), c("#ffffff"), 250f,
        c("#dbd48c"), c("#b0cc66"), c("#86be54"), c("#a4b860"), c("#dccb88"),
        c("#f4e4b6"), c("#1f94c0"), c("#36b6cc"), c("#9ee6e6"),
        c("#fdf0cb"), c("#c8a064"),
        RiverSpec(3, 14f, 54f, 0.9f, false, true), c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("pakistan.mohenjo", 0f, -1, true), LmSpec("pakistan.minar", 0.44f, 1)),
        "pakistan.faisal",
        listOf(PropW(Props.ROUND, 16), PropW(Props.PALM, 10), PropW(Props.BUSH, 12), PropW(Props.FLOWERS, 12), PropW(Props.ROCK, 10), PropW(Props.MUD, 8), PropW(Props.ORANGE, 10), PropW(Props.CYPRESS, 5)),
        intArrayOf(7, 6, 0, 3, 5, 1, 2), 1
    )

    val indonesia = Theme(
        "indonesia", 9234, 1.2f,
        c("#68c0ee"), c("#e8f6f0"),
        c("#86a894"), c("#5f8f68"), null, 190f,
        c("#a6d070"), c("#80c256"), c("#5cae48"), c("#58a244"), c("#94cc64"),
        c("#f8ecc6"), c("#1098c4"), c("#2cbcd2"), c("#a2eeec"),
        c("#fdf0cb"), c("#c9a868"),
        RiverSpec(4, 13f, 44f, 2.7f, false, true), c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("indonesia.rumahGadang", 0f, -1, true, 0.78f), LmSpec("indonesia.terraces", 0.44f, 1)),
        "indonesia.baiturrahman",
        listOf(PropW(Props.PALM, 30), PropW(Props.ROUND, 16), PropW(Props.FLOWERS, 14), PropW(Props.BUSH, 12), PropW(Props.REEDS, 8), PropW(Props.HOUSES, 6), PropW(Props.ORANGE, 4), PropW(Props.ROCK, 4)),
        intArrayOf(4, 0, 3, 1, 2, 5, 0), 1
    )

    val malaysia = Theme(
        "malaysia", 9245, 4.7f,
        c("#6ac0ee"), c("#e6f5f4"),
        c("#8ab0a4"), c("#64966e"), null, 150f,
        c("#a2ce6c"), c("#7cc054"), c("#58ac48"), c("#54a046"), c("#90c862"),
        c("#f8ecc6"), c("#149cc6"), c("#30bed4"), c("#a4eeee"),
        c("#fdf0cb"), c("#c8a666"),
        RiverSpec(5, 12f, 40f, 4.0f, true, false), c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("malaysia.putra", 0f, -1, true), LmSpec("malaysia.melaka", 0.44f, 1)),
        "malaysia.petronas",
        listOf(PropW(Props.PALM, 26), PropW(Props.ROUND, 22), PropW(Props.FLOWERS, 16), PropW(Props.BUSH, 12), PropW(Props.HOUSES, 8), PropW(Props.ORANGE, 5), PropW(Props.REEDS, 5), PropW(Props.ROCK, 3)),
        intArrayOf(4, 3, 0, 2, 1, 0, 5), 1
    )

    val mali = Theme(
        "mali", 9256, 2.0f,
        c("#7cc4ea"), c("#faeccc"),
        c("#dcb88a"), c("#c29a68"), null, 80f,
        c("#f0d498"), c("#e6c884"), c("#b6c466"), c("#dcb46e"), c("#f4dca6"),
        c("#f6e2ae"), c("#3a94b8"), c("#4cb0c8"), c("#a4dfe4"),
        c("#fff0cc"), c("#c8985a"),
        RiverSpec(4, 13f, 56f, 5.2f, false, true), c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("mali.askia", 0f, -1, true), LmSpec("mali.sankore", 0.44f, 1)),
        "mali.djenne",
        listOf(PropW(Props.MUD, 22), PropW(Props.ROUND, 14), PropW(Props.AGAVE, 12), PropW(Props.BUSH, 12), PropW(Props.ROCK, 8), PropW(Props.PALM, 10), PropW(Props.REEDS, 6), PropW(Props.FLOWERS, 3)),
        intArrayOf(5, 5, 7, 0, 1, 3, 5), 2
    )

    val senegal = Theme(
        "senegal", 9267, 4.7f,
        c("#70c2ee"), c("#f6f0d8"),
        c("#c9b890"), c("#a4a068"), null, 70f,
        c("#ead494"), c("#cfcc76"), c("#96c45c"), c("#c6b468"), c("#e6d08a"),
        c("#f8e8ba"), c("#168fc2"), c("#30b4d0"), c("#9ee8ea"),
        c("#fdf0cb"), c("#cc9f5c"),
        RiverSpec(3, 12f, 42f, 1.1f, true, false), c("#4fb8de"), c("#cfe6a0"),
        listOf(LmSpec("senegal.goree", 0f, -1, true, 0.84f), LmSpec("senegal.circles", 0.44f, 1)),
        "senegal.touba",
        listOf(PropW(Props.ROUND, 20), PropW(Props.PALM, 20), PropW(Props.BUSH, 14), PropW(Props.MUD, 8), PropW(Props.AGAVE, 8), PropW(Props.FLOWERS, 10), PropW(Props.HOUSES, 6), PropW(Props.REEDS, 8)),
        intArrayOf(5, 4, 0, 3, 7, 5, 1), 2
    )

    /** In the order of the journey. Saudi Arabia (the Kaaba) and Palestine (al-Aqsa) are always the two last. */
    val all = listOf(andalus, algeria, egypt, sham, gaza, iraq, yemen, morocco, tunisia, libya, sudan, mauritania, lebanon, jordan, kuwait, bahrain, qatar, uae, oman,
        somalia, djibouti, comoros, turkey, uzbekistan, pakistan, indonesia, malaysia, mali, senegal, palestine, saudi)

    fun of(id: String): Theme = all.firstOrNull { it.id == id } ?: all[0]
}
