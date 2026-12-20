package com.pugroups.charara.logic

/** A category of the question bank of the friends challenge. `review` marks religious content that needs a scholar's review before release. */
class PartyCat(val id: String, val name: String, val review: Boolean)

/** One multiple-choice question: `opts[0]` is the right answer (the room shuffles the options), `d` is 1 easy, 2 medium, 3 hard. */
class PartyQuestion(val cat: String, val d: Int, val q: String, val opts: List<String>, val note: String)

/** The questions of the friends challenge (data/party.json, made by tools/make-party.py). */
class PartyBank(val ver: Int, val cats: List<PartyCat>, val questions: List<PartyQuestion>) {
    fun catName(id: String): String = cats.firstOrNull { it.id == id }?.name ?: id

    /** Problems found in the bank (empty when it is sound). */
    fun problems(): List<String> {
        val out = ArrayList<String>()
        val ids = cats.map { it.id }.toSet()
        val seen = HashSet<String>()
        for ((i, q) in questions.withIndex()) {
            val at = "question ${i + 1} (${q.q.take(24)})"
            if (q.cat !in ids) out.add("$at: unknown category ${q.cat}")
            if (q.d !in 1..3) out.add("$at: difficulty ${q.d}")
            if (q.opts.size != 4) out.add("$at: ${q.opts.size} options")
            if (q.opts.map { Text.norm(it) }.toSet().size != q.opts.size) out.add("$at: repeated options")
            if (q.opts.any { it.isBlank() }) out.add("$at: empty option")
            if (q.q.isBlank() || q.note.isBlank()) out.add("$at: empty text or note")
            if (!seen.add(q.q)) out.add("$at: repeated question")
        }
        for (c in cats) {
            val n = questions.count { it.cat == c.id }
            if (n < 10) out.add("category ${c.id} has only $n questions")
        }
        return out
    }

    companion object {
        fun parse(text: String): PartyBank {
            val j = J(Json.parse(text))
            val cats = j["cats"].list.map { PartyCat(it["id"].str, it["name"].str, it["rev"].bool(false)) }
            val qs = j["q"].list.map { q -> PartyQuestion(q["c"].str, q["d"].int(1), q["q"].str, q["o"].strings(), q["n"].str) }
            return PartyBank(j["ver"].int(1), cats, qs)
        }

        val EMPTY = PartyBank(1, emptyList(), emptyList())
    }
}
