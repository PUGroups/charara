package com.pugroups.charara.logic

/**
 * Arabic text for an engine that draws glyphs one after another from left to right (libGDX bitmap fonts do not join letters
 * or reorder right-to-left text by themselves). [visual] turns a logical string into the string to draw:
 *  1. joining: every letter becomes its initial, medial or final form from the Arabic Presentation Forms-B block, and lam+alef
 *     becomes the ligature; a letter that joins nothing keeps its plain code point (fonts such as Tajawal have no isolated forms);
 *  2. reordering: a small version of the Unicode bidirectional algorithm for a right-to-left paragraph: Arabic runs are reversed,
 *     digits and Latin words keep their own order, neutrals (spaces, punctuation) take the direction around them, and brackets
 *     are mirrored.
 * Diacritics are dropped (a bitmap font cannot place them), unless keepMarks is set.
 */
object Arabic {
    // base, isolated, final, initial, medial (0 = the form does not exist); generated from the Unicode character database
    private const val TABLE = """
0621 FE80 0000 0000 0000
0622 FE81 FE82 0000 0000
0623 FE83 FE84 0000 0000
0624 FE85 FE86 0000 0000
0625 FE87 FE88 0000 0000
0626 FE89 FE8A FE8B FE8C
0627 FE8D FE8E 0000 0000
0628 FE8F FE90 FE91 FE92
0629 FE93 FE94 0000 0000
062A FE95 FE96 FE97 FE98
062B FE99 FE9A FE9B FE9C
062C FE9D FE9E FE9F FEA0
062D FEA1 FEA2 FEA3 FEA4
062E FEA5 FEA6 FEA7 FEA8
062F FEA9 FEAA 0000 0000
0630 FEAB FEAC 0000 0000
0631 FEAD FEAE 0000 0000
0632 FEAF FEB0 0000 0000
0633 FEB1 FEB2 FEB3 FEB4
0634 FEB5 FEB6 FEB7 FEB8
0635 FEB9 FEBA FEBB FEBC
0636 FEBD FEBE FEBF FEC0
0637 FEC1 FEC2 FEC3 FEC4
0638 FEC5 FEC6 FEC7 FEC8
0639 FEC9 FECA FECB FECC
063A FECD FECE FECF FED0
0641 FED1 FED2 FED3 FED4
0642 FED5 FED6 FED7 FED8
0643 FED9 FEDA FEDB FEDC
0644 FEDD FEDE FEDF FEE0
0645 FEE1 FEE2 FEE3 FEE4
0646 FEE5 FEE6 FEE7 FEE8
0647 FEE9 FEEA FEEB FEEC
0648 FEED FEEE 0000 0000
0649 FEEF FEF0 0000 0000
064A FEF1 FEF2 FEF3 FEF4
"""

    private val forms: Map<Int, IntArray> = TABLE.trim().lines().associate { line ->
        val p = line.trim().split(" ").map { it.toInt(16) }
        p[0] to intArrayOf(p[1], p[2], p[3], p[4])
    }

    private const val ISO = 0
    private const val FIN = 1
    private const val INI = 2
    private const val MED = 3

    /** Letters that join on both sides. */
    private fun dual(c: Int) = c == 0x0626 || c == 0x0628 || c in 0x062A..0x062E || c in 0x0633..0x063A || c in 0x0641..0x0647 || c == 0x064A || c == 0x0640

    /** Letters that join only to the letter before them. */
    private fun right(c: Int) = c == 0x0622 || c == 0x0623 || c == 0x0624 || c == 0x0625 || c == 0x0627 || c == 0x0629 || c in 0x062F..0x0632 ||
        c == 0x0648 || c == 0x0649 || c == 0x0671

    /** Diacritics and other marks that do not take part in joining. */
    fun isMark(c: Int) = c in 0x064B..0x065F || c == 0x0670 || c in 0x06D6..0x06ED || c == 0x0610 || c in 0x0611..0x061A

    private fun joinsNext(c: Int) = dual(c)
    private fun joinsPrev(c: Int) = dual(c) || right(c)

    private fun lamAlef(alef: Int): Int = when (alef) { 0x0622 -> 0xFEF5; 0x0623 -> 0xFEF7; 0x0625 -> 0xFEF9; 0x0627, 0x0671 -> 0xFEFB; else -> 0 }

    /** Joined forms in logical order (no reordering). */
    fun shape(src: String, keepMarks: Boolean = false): String {
        val cps = ArrayList<Int>(src.length)
        var k = 0
        while (k < src.length) {
            val c = src.codePointAt(k)
            k += Character.charCount(c)
            if (!keepMarks && isMark(c)) continue
            cps.add(c)
        }
        val n = cps.size
        val out = StringBuilder(n)
        var i = 0
        while (i < n) {
            val c = cps[i]
            if (!(dual(c) || right(c))) { out.appendCodePoint(c); i++; continue }
            var p = i - 1
            while (p >= 0 && isMark(cps[p])) p--
            val prevJoins = p >= 0 && joinsNext(cps[p])
            var q = i + 1
            while (q < n && isMark(cps[q])) q++
            if (c == 0x0644 && q < n && lamAlef(cps[q]) != 0) {
                val lig = lamAlef(cps[q])
                out.append((if (prevJoins) lig + 1 else lig).toChar())
                i = q + 1
                continue
            }
            val nextJoins = q < n && joinsPrev(cps[q])
            val f = forms[c]
            if (f == null) { out.appendCodePoint(c); i++; continue }
            val joinNext = dual(c) && nextJoins
            val form = if (prevJoins && joinNext) f[MED] else if (prevJoins) f[FIN] else if (joinNext) f[INI] else 0
            // a missing initial/medial form (letters that never join forward) falls back to the plain letter
            out.appendCodePoint(if (form == 0) c else form)
            i++
        }
        return out.toString()
    }

    // ---------- reordering ----------
    private val mirror: Map<Char, Char> = mapOf(
        '(' to ')', ')' to '(', '[' to ']', ']' to '[', '{' to '}', '}' to '{', '<' to '>', '>' to '<', '\u00AB' to '\u00BB', '\u00BB' to '\u00AB'
    )

    /**
     * The string to draw (left to right) for a logical string, for a right-to-left paragraph. Lines are handled one by one.
     * The ordering is the platform's Unicode bidirectional algorithm (java.text.Bidi, which Android backs with ICU); brackets and
     * guillemets at right-to-left level are mirrored, since a bitmap font draws the glyph it is given.
     */
    fun visual(src: String, keepMarks: Boolean = false): String {
        if (src.indexOf('\n') >= 0) return src.split('\n').joinToString("\n") { visual(it, keepMarks) }
        val s = shape(src, keepMarks)
        val n = s.length
        if (n == 0) return s
        val bidi = java.text.Bidi(s, java.text.Bidi.DIRECTION_RIGHT_TO_LEFT)
        val levels = ByteArray(n) { bidi.getLevelAt(it).toByte() }
        val chars = Array(n) { s[it] }
        val lv = Array(n) { levels[it] }
        java.text.Bidi.reorderVisually(levels, 0, chars, 0, n)
        java.text.Bidi.reorderVisually(levels, 0, lv, 0, n)
        return String(CharArray(n) { i -> val c = chars[i]; if (lv[i].toInt() % 2 == 1) (mirror[c] ?: c) else c })
    }

    /** True when the text has Arabic or Hebrew letters (so it must go through [visual]). */
    fun hasArabic(s: String): Boolean = s.any { Character.getDirectionality(it) == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC || Character.getDirectionality(it) == Character.DIRECTIONALITY_RIGHT_TO_LEFT }
}
