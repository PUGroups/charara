package com.pugroups.charara

import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.ProverbBoard
import com.pugroups.charara.logic.ProverbCfg

/**
 * "Reveal the saying": pictures hint at a saying; its words wait in slots (some are given). The letters of the other words fill
 * the board exactly: swipe over side-by-side letters to spell a word, and it fills its slot.
 */
class ProverbView(private val api: GameApi, private val cfg: ProverbCfg) : GameView() {
    private val board = ProverbBoard(cfg)
    private val pp = UiPainter(api.ui)
    private var t = 0f
    private val path = IntArray(board.w * board.h)
    private var plen = 0
    private var dragging = false
    private val trailOf = arrayOfNulls<IntArray>(cfg.words.size)
    private val foundAt = FloatArray(cfg.words.size) { -10f }
    private var bad: IntArray? = null
    private var badAt = -10f
    private var hintWord = -1
    private var hintAt = -10f
    private var over = false
    private val wrong = Mistakes(api, 5, "خمس محاولات خاطئة. الصور والكلمات الظاهرة تدلّك على الحكمة.")
    private var finishAt = -1f

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun adjacent(a: Int, b: Int): Boolean {
        val dr = Math.abs(a / board.w - b / board.w)
        val dc = Math.abs(a % board.w - b % board.w)
        return dr + dc == 1
    }

    private fun inPath(k: Int): Boolean { for (i in 0 until plen) if (path[i] == k) return true; return false }

    private fun release() {
        dragging = false
        if (plen >= 2) {
            val p = path.copyOf(plen)
            val cells = board.swipe(p)
            if (cells != null) {
                val w = board.lastWord
                trailOf[w] = cells
                foundAt[w] = t
                hintWord = -1
                api.sfx.found()
                if (board.done) { over = true; finishAt = t + 1.4f; api.sfx.win() }
            } else if (plen >= 3) {
                bad = p; badAt = t; api.sfx.wrong()
                if (wrong.add()) over = true
            } else api.sfx.tick()
        }
        plen = 0
    }

    override fun keep(lost: Boolean): Kept =
        if (board.done || (board.found.none { it } && board.wrong == 0 && board.hints == 0)) emptyMap()
        else mapOf("c" to trailOf.map { it?.toList() }, "x" to board.wrong, "hn" to board.hints, "w" to if (lost) 0 else wrong.n)
    override fun resume(j: J) {
        val all = j["c"].list
        require(all.size == trailOf.size)
        for (i in all.indices) if (!all[i].isNull) {
            val cells = Keep.ints(all[i]).toIntArray()
            for (c in cells) { require(board.owner[c] < 0); board.owner[c] = i }
            trailOf[i] = cells
            board.found[i] = true
        }
        require(!board.done)
        board.wrong = j["x"].int; board.hints = j["hn"].int
        wrong.resume(j["w"].int)
    }

    override fun hint(): Boolean {
        if (over) return false
        val i = board.hint()
        if (i == null) { api.toast("لا كلمات أخرى في اللوحة."); return false }
        hintWord = i; hintAt = t
        api.sfx.chime()
        return true
    }

    override fun onBack(): Boolean { if (dragging) { dragging = false; plen = 0; return true }; return false }

    override fun demo(stage: Int) {
        if (stage == 0) hint()
        else {
            val i = board.words.indices.firstOrNull { !board.found[it] && board.spots[it].isNotEmpty() } ?: return
            val sp = board.spots[i]
            for (k in sp.indices) path[k] = sp[k]
            plen = sp.size
            release()
        }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        wrong.tick(dt)
        if (finishAt in 0f..t) {
            finishAt = -1f
            val saying = cfg.words.joinToString(" ")
            api.win(board.stars(), saying + (if (cfg.note.isNotEmpty()) " — " + cfg.note + "." else "."))
        }
        api.pill(wrong.pill)

        val gridTop = ProverbArt.header(pp, cfg, board, top, t, { i -> if (foundAt[i] > 0f) ((t - foundAt[i]) / 0.5f).coerceIn(0f, 1f) else 1f }, if (hintWord >= 0 && t - hintAt < 4f) hintWord else -1)
        val g = ProverbArt.Geo(board.w, board.h, gridTop, ui.h - gridTop - 84f)

        // input
        val ptr = ui.ptr
        if (!ui.enabled) { dragging = false; plen = 0 }
        if (!over && ui.enabled) {
            if (ptr.pressed) {
                val k = g.cellStrict(ptr.x, ptr.y, 1f)
                if (k >= 0 && board.owner[k] < 0) { plen = 1; path[0] = k; dragging = true; api.sfx.tick() } else dragging = false
            }
            if (dragging && ptr.down) {
                val k = g.cellStrict(ptr.x, ptr.y)
                if (k >= 0 && plen > 0 && k != path[plen - 1]) {
                    if (plen >= 2 && k == path[plen - 2]) plen--
                    else if (adjacent(k, path[plen - 1]) && board.owner[k] < 0 && !inPath(k)) { path[plen++] = k; api.sfx.letter() }
                }
            }
            if (dragging && ptr.released) release()
        }
        if (hintWord >= 0 && t - hintAt > 4f) hintWord = -1

        val trails = ArrayList<ProverbArt.Trail>()
        for (i in trailOf.indices) { val c = trailOf[i]; if (c != null && board.found[i]) trails.add(ProverbArt.Trail(c, c.size, PicsArt.WORD_COLORS[i % 8])) }
        val b = bad
        if (b != null && t - badAt < 0.4f) trails.add(ProverbArt.Trail(b, b.size, ProverbArt.BAD))
        if (dragging && plen > 0) trails.add(ProverbArt.Trail(path, plen, ProverbArt.SEL))
        val pulse = if (hintWord >= 0 && board.spots[hintWord].isNotEmpty()) board.spots[hintWord][0] else -1
        ProverbArt.board(pp, g, board.letters, trails, pulse, t)

        // the word being spelled
        if (dragging && plen > 0) {
            val sb = StringBuilder()
            for (i in 0 until plen) sb.append(board.letters[path[i]])
            val s = sb.toString()
            val tw = ui.textW(s, 36f, Fonts.BOLD) + 44f
            ui.rrect(360f - tw / 2f, g.y0 - 70f, tw, 52f, 26f, Pal.PANEL2)
            ui.text(s, 360f, g.y0 - 44f, 36f, Pal.GOLD, Al.C, Fonts.BOLD)
        }
        ui.text("مرّر على حروف متجاورة (يمينًا ويسارًا وأعلى وأسفل) لتكوين كلمة", 360f, ui.h - 44f, 22f, Pal.MUTED, Al.C, Fonts.MED)
    }
}
