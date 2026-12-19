package com.pugroups.charara.logic

/** Best result of one level: stars 0..3 and how many times it was played. */
class Progress(var s: Int, var n: Int)

/** What recording a finished level did. */
class Recorded(val gain: Int, val first: Boolean)

/** What buying (or changing the look of) a place did. */
class BuyResult(val ok: Boolean, val free: Boolean = false, val reason: String? = null, val need: Int = 0)

/**
 * The star economy: one plain object. Stars are earned only by improving on a level's best, and spent on furniture.
 * Nothing here touches storage or the clock. [toJson] and [restore] move it to and from a saved string.
 */
class Store {
    val lv = LinkedHashMap<String, Progress>()
    var spent = 0
    val own = LinkedHashMap<String, String>()
    var room = 0
    var mute = false

    fun earned(): Int = lv.values.sumOf { it.s }
    fun owns(slotId: String): Boolean = own[slotId]?.isNotEmpty() == true
    fun balance(): Int = earned() - spent
    fun stars(id: String): Int = lv[id]?.s ?: 0
    fun done(id: String): Boolean = stars(id) > 0

    /** Records a finished level. Only an improvement earns stars, so replaying cannot farm them. */
    fun record(id: String, stars: Int): Recorded {
        val st = stars.coerceIn(0, 3)
        val p = lv.getOrPut(id) { Progress(0, 0) }
        val gain = maxOf(0, st - p.s)
        p.n++
        p.s = maxOf(p.s, st)
        return Recorded(gain, p.n == 1)
    }

    /** The first purchase of a place pays; later changes of look are free. */
    fun buy(slot: Slot, variantId: String): BuyResult {
        if (slot.variants.none { it.id == variantId }) return BuyResult(false, reason = "variant")
        if (owns(slot.id)) {
            own[slot.id] = variantId
            return BuyResult(true, free = true)
        }
        val b = balance()
        if (b < slot.cost) return BuyResult(false, reason = "stars", need = slot.cost - b)
        spent += slot.cost
        own[slot.id] = variantId
        return BuyResult(true)
    }

    /** How many places of the room are furnished, and how many there are. */
    fun roomProgress(room: Room): Pair<Int, Int> = Pair(room.slots.count { owns(it.id) }, room.slots.size)

    fun toJson(): String {
        val lvm = LinkedHashMap<String, Any?>()
        for ((k, p) in lv) lvm[k] = linkedMapOf<String, Any?>("s" to p.s, "n" to p.n)
        return Json.write(
            linkedMapOf<String, Any?>("v" to VERSION, "lv" to lvm, "spent" to spent, "own" to own, "room" to room, "mute" to mute)
        )
    }

    companion object {
        const val VERSION = 1

        /** Accepts anything read from storage; returns a clean state and never throws. */
        fun restore(text: String?): Store {
            val s = Store()
            if (text == null) return s
            val o = try { J(Json.parse(text)) } catch (e: Exception) { return s }
            if (o["v"].int(-1) != VERSION || o["lv"].raw !is Map<*, *>) return s
            for (id in o["lv"].keys) {
                val p = o["lv"][id]
                val st = p["s"].int(-1)
                if (st in 0..3) s.lv[id] = Progress(st, maxOf(1, p["n"].int(0)))
            }
            for (k in o["own"].keys) {
                val v = o["own"][k].raw
                if (v is String) s.own[k] = v
            }
            s.spent = maxOf(0, o["spent"].int(0))
            s.room = maxOf(0, o["room"].int(0))
            s.mute = o["mute"].truthy
            if (s.balance() < 0) s.spent = s.earned()   // a damaged save must not leave a negative balance
            return s
        }
    }
}

/** Which level comes next and what is unlocked. A level opens when the one before it has a star; a room opens with its chapter. */
class Campaign(private val levels: List<Level>) {
    fun unlocked(store: Store, i: Int): Boolean = i == 0 || (i > 0 && i < levels.size && store.done(levels[i - 1].id))
    fun indexOf(id: String): Int = levels.indexOfFirst { it.id == id }

    /** The level to play next: the first one not yet finished, -1 when everything is done. */
    fun current(store: Store): Int {
        for (i in levels.indices) if (!store.done(levels[i].id)) return i
        return -1
    }

    fun chapterStart(ch: Int): Int = levels.indexOfFirst { it.ch == ch }
    fun roomOpen(store: Store, room: Int): Boolean {
        val i = chapterStart(room)
        return i >= 0 && unlocked(store, i)
    }

    fun totalStars(): Int = levels.size * 3
}
