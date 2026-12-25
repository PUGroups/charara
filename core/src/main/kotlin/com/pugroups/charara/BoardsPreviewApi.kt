package com.pugroups.charara

import com.pugroups.charara.logic.ArrowGen
import com.pugroups.charara.logic.BlocksGame
import com.pugroups.charara.logic.PicsBoard
import com.pugroups.charara.logic.ProverbBoard
import com.pugroups.charara.logic.Puzzles
import com.pugroups.charara.logic.Box
import com.pugroups.charara.logic.BoxCheck
import com.pugroups.charara.logic.ShikakuGen
import com.pugroups.charara.logic.StackGen

/** What the desktop tool tools/mappreview needs from the puzzle boards, to look at them without building the game. */
object BoardsPreviewApi {
    fun names(): List<String> = listOf("water", "nuts", "rects", "arrows", "blocks", "pics", "icons", "proverb", "wheel")

    /** Draws one sample screen (720 x 1280 design units) of a board. `variant` picks another puzzle or another moment. */
    fun render(p: Painter, name: String, variant: Int) {
        p.rect(0f, 0f, 720f, 1280f, Pal.BG)
        p.rect(0f, 0f, 720f, 96f, Pal.PANEL)
        p.text(name, 700f, 48f, 38f, Pal.GOLD, Al.R, Fonts.BOLD)
        when (name) {
            "water" -> stack(p, false, variant)
            "nuts" -> stack(p, true, variant)
            "rects" -> rects(p, variant)
            "arrows" -> arrows(p, variant)
            "blocks" -> blocks(p, variant)
            "pics" -> pics(p, variant)
            "icons" -> icons(p, variant)
            "proverb" -> proverb(p, variant)
            "wheel" -> { WheelArt.draw(p, 360f, 460f, 270f, WheelArt.restAt(2, 0f, 0), 2, 0.4f); WheelArt.draw(p, 360f, 1000f, 150f, 0.9f, -1, 0.4f) }
        }
    }

    private fun stack(p: Painter, single: Boolean, variant: Int) {
        val colors = intArrayOf(4, 6, 8, 10)[variant % 4]
        val st = StackGen.make(colors, 4, 2, single, 1000 + variant)
        val lay = StackArt.Layout(st.count, 4, single, 174f, 1280f - 174f - 136f)
        val sel = 1
        for (i in 0 until st.count) {
            val lift = if (i == sel) 1f else 0f
            if (!single) {
                val layers = ArrayList<Layer>()
                val cells = st.cells(i)
                var k = 0
                while (k < cells.size) { var j = k; while (j < cells.size && cells[j] == cells[k]) j++; layers.add(Layer(cells[k], (j - k).toFloat())); k = j }
                StackArt.tube(p, lay.x(i), lay.y(i) - lift * lay.unit * 0.55f, lay.itemW, lay.itemH, lay.unit, layers, st.isDone(i), if (i == 3) Pal.GOLD else null, 0.4f)
            } else {
                val baseY = lay.y(i) + lay.itemH
                StackArt.bolt(p, lay.cx(i), baseY, lay.itemH - 10f, lay.itemW, if (i == 3) Pal.GOLD else null, 0.4f)
                val cells = st.cells(i)
                for (j in cells.indices) {
                    var cy = baseY - 18f - (j + 0.5f) * lay.unit
                    if (j == cells.size - 1 && lift > 0f) cy -= lay.unit * 1.25f
                    StackArt.nut(p, lay.cx(i), cy, lay.itemW * 0.84f, lay.unit * 0.96f, cells[j])
                }
            }
        }
    }

    private fun rects(p: Painter, variant: Int) {
        val n = intArrayOf(4, 5, 6, 7)[variant % 4]
        val st = ShikakuGen.make(n, n, 100 + variant, intArrayOf(6, 7, 8, 9)[variant % 4])
        val ref = st.reference
        val placed = when (variant % 4) { 0 -> 0; 1 -> ref.size / 2; 2 -> ref.size / 2; else -> ref.size - 1 }
        for (i in 0 until placed) st.place(ref[i])
        val g = RectsArt.Geo(n, n, 174f, 1280f - 174f - 132f)
        var preview: Box? = null
        var chk: BoxCheck? = null
        var pulse: Box? = null
        when (variant % 4) {
            0 -> { preview = ref[0]; chk = st.check(preview) }
            1 -> {
                val b = ref[placed]
                preview = if (b.r1 + 1 < n) Box(b.r0, b.c0, b.r1 + 1, b.c1) else Box(b.r0, b.c0, b.r1, b.c1 + 1)
                chk = st.check(preview)
            }
            2 -> pulse = ref[placed]
        }
        RectsArt.draw(p, g, st, 0.3f, { 1f }, preview, chk, pulse, 0f)
        p.text("مغطّى " + st.covered() + "/" + n * n, 700f, 130f, 26f, Pal.MUTED, Al.R, Fonts.MED)
    }

    private fun arrows(p: Painter, variant: Int) {
        val v = variant % 4
        val dims = arrayOf(intArrayOf(7, 9), intArrayOf(9, 12), intArrayOf(11, 15), intArrayOf(11, 15))[v]
        val fill = doubleArrayOf(0.66, 0.70, 0.72, 0.72)[v]
        val maxLen = intArrayOf(7, 9, 10, 10)[v]
        val b = ArrowGen.make(dims[0], dims[1], 300 + v, fill, 2, maxLen)
        val g = ArrowsArt.Geo(dims[0], dims[1], 190f, 1280f - 190f - 130f)
        ArrowsArt.board(p, g)
        // a few arrows already out
        val gone = HashSet<Int>()
        if (v >= 1) repeat(v * 2) { val f = b.freeIds().firstOrNull(); if (f != null) { b.exit(f); gone.add(f) } }
        val hint = if (v == 1) b.hint() else -1
        val blocked = if (v == 2) b.arrows.firstOrNull { !b.isGone(it.id) && b.blocker(it.id) >= 0 } else null
        val blocker = if (blocked != null) b.blocker(blocked.id) else -1
        var slide = -1
        if (v == 2) { slide = b.freeIds().firstOrNull() ?: -1; if (slide >= 0) b.exit(slide) }
        for (a in b.arrows) {
            if (b.isGone(a.id) && a.id != slide) continue
            when {
                a.id == slide -> ArrowsArt.draw(p, g, a, g.cs * 2.4f, ArrowsArt.INK, 1f)
                a.id == hint -> ArrowsArt.draw(p, g, a, 0f, ArrowsArt.INK, 1f, 0f, Pal.GOLD, 0.55f)
                blocked != null && a.id == blocked.id -> ArrowsArt.draw(p, g, a, 0f, ArrowsArt.RED, 1f, 5f)
                a.id == blocker -> ArrowsArt.draw(p, g, a, 0f, ArrowsArt.INK, 1f, 0f, ArrowsArt.ORANGE, 0.5f)
                else -> ArrowsArt.draw(p, g, a, 0f, ArrowsArt.INK)
            }
        }
        for (i in 0 until 3) Kit.heart(p, 696f - 24f - i * 58f, 130f, 44f, if (i < 2 || v < 2) Pal.hex("#e8505b") else Pal.hex("#4a3a28"))
        p.text("المتبقي " + b.left, 22f, 130f, 26f, Pal.MUTED, Al.L, Fonts.MED)
    }

    private fun blocks(p: Painter, variant: Int) {
        val v = variant % 4
        val game = BlocksGame(900, 140 + v, if (v == 0) 6 else 0, 40)
        repeat(intArrayOf(0, 10, 16, 34)[v]) { val h = game.hint(); if (h != null) game.place(h.slot, h.r, h.c) }
        val g = BlocksArt.Geo(190f, 1280f - 190f - 112f)
        val hint = game.hint()
        var mark: Array<BooleanArray>? = null
        if (hint != null && (v == 1 || v == 2)) {
            val pc = game.tray[hint.slot]!!
            val f = Array(8) { y -> BooleanArray(8) { x -> game.board.g[y][x] != 0 } }
            for (cell in pc.cells) f[hint.r + cell[0]][hint.c + cell[1]] = true
            val m = Array(8) { BooleanArray(8) }
            var any = false
            for (y in 0 until 8) if ((0 until 8).all { f[y][it] }) { for (x in 0 until 8) m[y][x] = true; any = true }
            for (x in 0 until 8) if ((0 until 8).all { f[it][x] }) { for (y in 0 until 8) m[y][x] = true; any = true }
            if (any) mark = m
        }
        BlocksArt.board(p, g, game.board.g, { _, _ -> 0f }, mark, 0.3f)
        if (hint != null && (v == 1 || v == 2)) {
            val pc = game.tray[hint.slot]!!
            for (cell in pc.cells) BlocksArt.tile(p, g.x0 + (hint.c + cell[1]) * g.cs, g.y0 + (hint.r + cell[0]) * g.cs, g.cs, pc.color, 0.5f)
        }
        BlocksArt.trayPlates(p, g)
        for (i in 0 until 3) {
            val pc = game.tray[i] ?: continue
            if (hint != null && (v == 1 || v == 2) && i == hint.slot) {
                BlocksArt.piece(p, 360f, 960f, pc.shape, g.cs, 1f, true)
            } else BlocksArt.piece(p, g.slotX(i), g.trayCy, pc.shape, g.ts, 1f)
        }
        p.text("النقاط " + game.score, 696f, 126f, 30f, Pal.GOLD, Al.R, Fonts.BOLD)
        p.text("الهدف 900", 24f, 126f, 24f, Pal.MUTED, Al.L, Fonts.MED)
        p.rrect(24f, 154f, 672f, 18f, 9f, Pal.hex("#2a1b10"))
        p.rrect(24f, 154f, maxOf(18f, 672f * (game.score / 900f).coerceIn(0f, 1f)), 18f, 9f, Pal.GOLD)
        if (v == 2) { p.text("رائع!", 362f + 2f, g.y0 + 4f * g.cs - 7f, 66f, Pal.BLACK, Al.C, Fonts.BOLD, 0.5f); p.text("رائع!", 360f, g.y0 + 4f * g.cs - 10f, 66f, Pal.GOLD, Al.C, Fonts.BOLD) }
    }

    private val puzzles: Puzzles by lazy { Puzzles.parse(java.io.File("/home/claude/charara/assets/data/puzzles.json").readText()) }

    private fun pics(p: Painter, variant: Int) {
        val cfg = puzzles.pics[variant % puzzles.pics.size]
        val board = PicsBoard(cfg)
        val n = board.count
        val ps = minOf(100f, (676f - (n - 1) * 12f) / n)
        val tilesY = 154f
        val g = PicsArt.Geo(board.w, board.h, tilesY + ps + 74f, 1280f - (tilesY + ps + 74f) - 84f)
        val foundCount = intArrayOf(0, 3, n - 1, 2)[variant % 4]
        for (i in 0 until foundCount) board.select(board.spots[i][0], board.spots[i][board.spots[i].size - 1])
        p.text(cfg.title, 696f, 126f, 30f, Pal.GOLD, Al.R, Fonts.BOLD)
        for (i in 0 until n) {
            val x = 720f - 22f - (i + 1) * ps - i * 12f
            PicsArt.tile(p, x, tilesY, ps, cfg.words[i].pic, board.found[i], PicsArt.WORD_COLORS[i % 8], 1f, variant % 4 == 0 && i == 1, 0.3f)
            val cx = x + ps / 2f
            if (board.found[i]) p.text(cfg.words[i].word, cx, tilesY + ps + 28f, 24f, Pal.INK, Al.C, Fonts.BOLD)
            else for (k in 0 until board.spots[i].size) p.circle(cx - board.spots[i].size * 8f + 8f + k * 16f, tilesY + ps + 28f, 5f, Pal.hex("#6b4a2a"))
        }
        val marks = ArrayList<PicsArt.Mark>()
        for (i in 0 until n) if (board.found[i]) marks.add(PicsArt.Mark(board.spots[i][0], board.spots[i][board.spots[i].size - 1], PicsArt.WORD_COLORS[i % 8]))
        var pulse = -1
        if (variant % 4 == 1) { val sp = board.spots[n - 1]; marks.add(PicsArt.Mark(sp[0], sp[sp.size / 2], PicsArt.SEL)) }
        if (variant % 4 == 0) pulse = board.spots[1][0]
        PicsArt.board(p, g, board.letters, marks, pulse, 0.3f)
        p.text("اسحب فوق الحروف في خط مستقيم، حتى قُطريًا، من أي طرف", 360f, 1280f - 44f, 22f, Pal.MUTED, Al.C, Fonts.MED)
    }

    private fun icons(p: Painter, variant: Int) {
        val ids = Icons.ids.drop(variant * 24).take(24)
        val bg = Pal.hex("#fbf4e2")
        for ((i, id) in ids.withIndex()) {
            val col = i % 4
            val row = i / 4
            val x = 40f + col * 170f
            val y = 150f + row * 190f
            p.rrect(x, y + 4f, 150f, 150f, 30f, Pal.hex("#c9b385"))
            p.rrect(x, y, 150f, 150f, 30f, bg)
            Icons.draw(p, id, x + 75f, y + 75f, 110f, bg)
            p.text(id, x + 75f, y + 172f, 22f, Pal.MUTED, Al.C, Fonts.MED)
        }
    }

    private fun proverb(p: Painter, variant: Int) {
        val cfg = puzzles.proverbs[intArrayOf(2, 3, 6, 7)[variant % 4] % puzzles.proverbs.size]
        val board = ProverbBoard(cfg)
        val trails = ArrayList<ProverbArt.Trail>()
        val foundCount = intArrayOf(0, 1, 1, board.words.size)[variant % 4]
        var done = 0
        for (i in board.words.indices) {
            if (board.found[i]) continue
            if (done >= foundCount && variant % 4 != 3) break
            val cells = board.swipe(board.spots[i])
            if (cells != null) { trails.add(ProverbArt.Trail(cells, cells.size, PicsArt.WORD_COLORS[i % 8])); done++ }
        }
        val gridTop = ProverbArt.header(p, cfg, board, 96f, 0.3f, { 1f }, if (variant % 4 == 0) board.words.indices.first { !board.found[it] } else -1)
        val g = ProverbArt.Geo(board.w, board.h, gridTop, 1280f - gridTop - 84f)
        var pulse = -1
        if (variant % 4 == 2) {
            val i = board.words.indices.first { !board.found[it] && board.spots[it].isNotEmpty() }
            val sp = board.spots[i]
            val k = maxOf(2, sp.size - 1)
            trails.add(ProverbArt.Trail(sp.copyOf(k), k, ProverbArt.SEL))
            val sb = StringBuilder()
            for (c in sp.copyOf(k)) sb.append(board.letters[c])
            val tw = p.textW(sb.toString(), 36f, Fonts.BOLD) + 44f
            p.rrect(360f - tw / 2f, g.y0 - 70f, tw, 52f, 26f, Pal.PANEL2)
            p.text(sb.toString(), 360f, g.y0 - 44f, 36f, Pal.GOLD, Al.C, Fonts.BOLD)
        }
        if (variant % 4 == 0) pulse = board.words.indices.first { !board.found[it] && board.spots[it].isNotEmpty() }.let { board.spots[it][0] }
        ProverbArt.board(p, g, board.letters, trails, pulse, 0.3f)
        p.text("مرّر على حروف متجاورة (يمينًا ويسارًا وأعلى وأسفل) لتكوين كلمة", 360f, 1280f - 44f, 22f, Pal.MUTED, Al.C, Fonts.MED)
    }
}
