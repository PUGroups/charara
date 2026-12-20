package com.pugroups.charara.logic

/**
 * A small JSON reader and writer, so the rules module needs no library.
 * Parsed values are Map<String, Any?>, List<Any?>, String, Double, Boolean or null; wrap them in [J] to read them comfortably.
 */
object Json {
    fun parse(text: String): Any? {
        val p = Parser(text)
        p.skipWs()
        val v = p.value()
        p.skipWs()
        if (p.i != text.length) p.fail("unexpected text after the value")
        return v
    }

    fun write(v: Any?): String {
        val sb = StringBuilder()
        put(sb, v)
        return sb.toString()
    }

    private fun put(sb: StringBuilder, v: Any?) {
        when (v) {
            null -> sb.append("null")
            is Boolean -> sb.append(v)
            is Int, is Long -> sb.append(v.toString())
            is Double -> sb.append(if (v == Math.floor(v) && Math.abs(v) < 1e15) v.toLong().toString() else v.toString())
            is Float -> put(sb, v.toDouble())
            is String -> quote(sb, v)
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                for ((k, x) in v) {
                    if (!first) sb.append(',')
                    first = false
                    quote(sb, k as String)
                    sb.append(':')
                    put(sb, x)
                }
                sb.append('}')
            }
            is Iterable<*> -> {
                sb.append('[')
                var first = true
                for (x in v) {
                    if (!first) sb.append(',')
                    first = false
                    put(sb, x)
                }
                sb.append(']')
            }
            else -> throw IllegalArgumentException("cannot write " + v::class.java.name)
        }
    }

    private fun quote(sb: StringBuilder, s: String) {
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) sb.append(String.format("\\u%04x", ch.code)) else sb.append(ch)
            }
        }
        sb.append('"')
    }

    private class Parser(val s: String) {
        var i = 0

        fun fail(msg: String): Nothing = throw IllegalArgumentException("JSON: $msg at $i")

        fun skipWs() {
            while (i < s.length && (s[i] == ' ' || s[i] == '\n' || s[i] == '\r' || s[i] == '\t')) i++
        }

        fun value(): Any? {
            if (i >= s.length) fail("unexpected end")
            return when (val ch = s[i]) {
                '{' -> obj()
                '[' -> arr()
                '"' -> str()
                't' -> lit("true", true)
                'f' -> lit("false", false)
                'n' -> lit("null", null)
                else -> if (ch == '-' || ch in '0'..'9') num() else fail("unexpected '$ch'")
            }
        }

        fun lit(word: String, v: Any?): Any? {
            if (!s.startsWith(word, i)) fail("expected $word")
            i += word.length
            return v
        }

        fun num(): Double {
            val st = i
            if (s[i] == '-') i++
            while (i < s.length && (s[i] in '0'..'9' || s[i] == '.' || s[i] == 'e' || s[i] == 'E' || s[i] == '+' || s[i] == '-')) i++
            return s.substring(st, i).toDouble()
        }

        fun str(): String {
            i++
            val sb = StringBuilder()
            while (true) {
                if (i >= s.length) fail("unterminated string")
                val ch = s[i++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        val e = s[i++]
                        when (e) {
                            'n' -> sb.append('\n')
                            't' -> sb.append('\t')
                            'r' -> sb.append('\r')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000c')
                            'u' -> { sb.append(s.substring(i, i + 4).toInt(16).toChar()); i += 4 }
                            else -> sb.append(e)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
        }

        fun arr(): List<Any?> {
            i++
            val out = ArrayList<Any?>()
            skipWs()
            if (s[i] == ']') { i++; return out }
            while (true) {
                skipWs()
                out.add(value())
                skipWs()
                when (s[i++]) {
                    ',' -> continue
                    ']' -> return out
                    else -> fail("expected , or ]")
                }
            }
        }

        fun obj(): Map<String, Any?> {
            i++
            val out = LinkedHashMap<String, Any?>()
            skipWs()
            if (s[i] == '}') { i++; return out }
            while (true) {
                skipWs()
                if (s[i] != '"') fail("expected a key")
                val k = str()
                skipWs()
                if (s[i++] != ':') fail("expected :")
                skipWs()
                out[k] = value()
                skipWs()
                when (s[i++]) {
                    ',' -> continue
                    '}' -> return out
                    else -> fail("expected , or }")
                }
            }
        }
    }
}

/** JavaScript's `value | 0`: truncates toward zero and wraps to 32 bits (NaN and infinities give 0). */
fun toInt32(d: Double): Int = if (d.isNaN() || d.isInfinite()) 0 else d.toLong().toInt()

/** A parsed JSON value with forgiving, typed access: `data["levels"][0]["name"].str`. */
class J(val raw: Any?) {
    operator fun get(key: String): J = J((raw as? Map<*, *>)?.get(key))
    operator fun get(i: Int): J = J((raw as? List<*>)?.getOrNull(i))

    val isNull: Boolean get() = raw == null
    val str: String get() = raw as String
    val int: Int get() = toInt32((raw as Number).toDouble())
    val dbl: Double get() = (raw as Number).toDouble()
    val bool: Boolean get() = raw as Boolean

    /** JavaScript truthiness (`!!value`): false for null, false, 0, NaN and the empty string. */
    val truthy: Boolean get() = when (val v = raw) {
        null -> false
        is Boolean -> v
        is Number -> v.toDouble().let { it != 0.0 && !it.isNaN() }
        is String -> v.isNotEmpty()
        else -> true
    }
    val list: List<J> get() = (raw as? List<*>)?.map { J(it) } ?: emptyList()
    val keys: List<String> get() = (raw as? Map<*, *>)?.keys?.map { it as String } ?: emptyList()

    fun str(default: String): String = raw as? String ?: default
    fun int(default: Int): Int = (raw as? Number)?.let { toInt32(it.toDouble()) } ?: default
    fun dbl(default: Double): Double = (raw as? Number)?.toDouble() ?: default
    fun long(default: Long): Long = (raw as? Number)?.toLong() ?: default
    fun bool(default: Boolean): Boolean = raw as? Boolean ?: default
    fun has(key: String): Boolean = (raw as? Map<*, *>)?.get(key) != null
    fun strings(): List<String> = list.map { it.str }
    fun ints(): List<Int> = list.map { it.int }
    fun doubles(): List<Double> = list.map { it.dbl }
}
