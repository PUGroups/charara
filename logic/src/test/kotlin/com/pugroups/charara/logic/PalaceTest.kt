package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The four palaces: what they contain, when their rooms open, and how an area is bought. */
class PalaceTest {
    private val data get() = Cases.data

    @Test fun everyCountryHasItsPalace() {
        for ((ci, c) in data.countries.withIndex()) {
            val p = data.palaceOf(c.id)
            assertNotNull(p, c.id)
            assertEquals(ci, data.chapterOf(p))
        }
        assertEquals(data.countries.size, data.palaces.size)
    }

    @Test fun eachPalaceHasFourStoryRoomsAndTwoAreas() {
        for (p in data.palaces) {
            assertEquals(6, p.rooms.size, p.id)
            val story = p.rooms.filter { !it.area }
            val areas = p.rooms.filter { it.area }
            assertEquals(listOf(0.0, 0.25, 0.5, 0.75), story.map { it.unlock }, p.id)
            assertEquals(2, areas.size, p.id)
            for (a in areas) assertTrue(a.price in 5..40, p.id + "/" + a.id)
            assertEquals(60, p.slotCount, p.id)
            assertEquals(1, story.count { it.outdoor }, p.id)
        }
    }

    @Test fun placeIdsAreUniqueAndTheOldOnesSurvive() {
        val all = data.palaces.flatMap { p -> p.rooms.flatMap { r -> r.slots.map { it.id } } }
        assertEquals(all.size, all.toSet().size)
        // a player who furnished the first palace before the other palaces came keeps every piece, at the same price
        val old = mapOf(
            "m.rug" to 1, "m.table" to 2, "m.lamp" to 2, "m.curt" to 2, "m.win" to 2, "m.side" to 2, "m.diwan" to 3, "m.walls" to 3,
            "l.rug" to 1, "l.chair" to 1, "l.art" to 2, "l.win" to 2, "l.shelfB" to 2, "l.shelfA" to 3, "l.desk" to 3, "l.walls" to 3,
            "c.pot" to 2, "c.bed" to 2, "c.bench" to 2, "c.post" to 2, "c.perg" to 2, "c.palm" to 2, "c.walls" to 2, "c.fount" to 4,
            "b.rug" to 1, "b.night" to 2, "b.art" to 2, "b.curt" to 2, "b.win" to 2, "b.ward" to 3, "b.bed" to 4, "b.walls" to 2
        )
        val first = data.palaces[0]
        for ((id, cost) in old) assertEquals(cost, first.rooms.flatMap { it.slots }.first { it.id == id }.cost, id)
    }

    @Test fun roomsStandInsideTheirTerrace() {
        for (info in data.palaces) {
            val pal = data.palace(info.id)
            val w = pal.world
            val spots = HashSet<String>()
            for (r in pal.rooms) {
                val x = r.origin[0]; val z = r.origin[1]
                assertTrue(x - 3.5f >= -w.terraceX && x + 3.5f <= w.terraceX, info.id + "/" + r.id + " x")
                assertTrue(z - 3.5f >= w.terraceZ0 && z + 3.5f <= w.terraceZ1, info.id + "/" + r.id + " z")
                assertTrue(spots.add(x.toString() + "," + z), "two rooms in one spot")
            }
            assertTrue(w.terraceZ1 > w.terraceZ0 && w.terraceX > 5f)
        }
    }

    @Test fun storyRoomsOpenWithTheLevelsOfTheirCountry() {
        val c = Campaign(data.levels)
        val s = Store()
        val andalus = data.palaceOf("andalus")!!
        val n = c.chapterSize(0)
        assertTrue(n >= 10)
        val rooms = andalus.rooms
        fun open(r: RoomInfo) = c.roomOpen(s, 0, r, s.ownsArea(andalus.areaKey(r)))
        // the first room is open from the start, the others wait for a quarter, a half and three quarters of the levels
        assertTrue(open(rooms[0])); assertFalse(open(rooms[1])); assertFalse(open(rooms[2])); assertFalse(open(rooms[3]))
        var done = 0
        val thresholds = rooms.take(4).map { c.levelsNeeded(0, it.unlock) }
        assertEquals(0, thresholds[0])
        assertTrue(thresholds[1] in 1 until thresholds[2] && thresholds[2] < thresholds[3] && thresholds[3] <= n)
        for (i in c.chapterStart(0) until c.chapterEnd(0)) {
            s.record(data.levels[i].id, 1); done++
            for (k in 1..3) assertEquals(done >= thresholds[k], open(rooms[k]), "room $k after $done levels")
        }
        assertTrue(open(rooms[3]))
    }

    @Test fun anotherCountryNeedsItsFirstLevel() {
        val c = Campaign(data.levels)
        val s = Store()
        val dz = data.palaceOf("algeria")!!
        assertFalse(c.roomOpen(s, 1, dz.rooms[0], false))
        for (i in c.chapterStart(0) until c.chapterEnd(0)) s.record(data.levels[i].id, 1)
        assertTrue(c.roomOpen(s, 1, dz.rooms[0], false))
        assertFalse(c.roomOpen(s, 1, dz.rooms[1], false))
    }

    @Test fun anAreaOpensWhenItIsBought() {
        val c = Campaign(data.levels)
        val s = Store()
        val p = data.palaceOf("andalus")!!
        val area = p.rooms.first { it.area }
        assertFalse(c.roomOpen(s, 0, area, s.ownsArea(p.areaKey(area))))
        s.bonus = area.price - 1
        val no = s.buyArea(p.areaKey(area), area.price)
        assertFalse(no.ok); assertEquals(1, no.need)
        s.bonus = area.price
        assertTrue(s.buyArea(p.areaKey(area), area.price).ok)
        assertEquals(0, s.balance())
        assertTrue(c.roomOpen(s, 0, area, s.ownsArea(p.areaKey(area))))
        // buying twice does not charge twice
        s.bonus += 5
        assertTrue(s.buyArea(p.areaKey(area), area.price).free)
        assertEquals(5, s.balance())
        // an area of the palace of a country that has not been reached stays shut, even if its key was somehow kept
        val dz = data.palaceOf("algeria")!!
        val dzArea = dz.rooms.first { it.area }
        s.areas.add(dz.areaKey(dzArea))
        assertFalse(c.roomOpen(s, 1, dzArea, s.ownsArea(dz.areaKey(dzArea))))
    }

    @Test fun theChosenPalaceIsSaved() {
        val s = Store()
        s.palace = "egypt"; s.room = 3
        val back = Store.restore(s.toJson())
        assertEquals("egypt", back.palace)
        assertEquals(3, back.room)
        // a save from before the palaces came opens the first one
        val old = Store.restore("""{"v":2,"lv":{},"spent":0,"bonus":0,"own":{"m.rug":"b"},"areas":[],"room":1,"mute":false}""")
        assertEquals("andalus", old.palace)
        assertEquals("b", old.own["m.rug"])
    }

    @Test fun progressIsCountedPerRoomAndPerPalace() {
        val s = Store()
        val p = data.palaceOf("andalus")!!
        val majlis = p.rooms[0]
        assertEquals(Pair(0, 10), s.roomProgress(majlis))
        s.own[majlis.slots[0].id] = "a"; s.own[majlis.slots[3].id] = "b"
        assertEquals(Pair(2, 10), s.roomProgress(majlis))
        assertEquals(Pair(2, 60), s.palaceProgress(p))
        assertEquals(Pair(0, 60), s.palaceProgress(data.palaceOf("sham")!!))
    }

    @Test fun buyingAFloorOrAShapeWorksLikeAnyOtherPlace() {
        val pal = data.palace("andalus")
        val s = Store()
        s.bonus = 10
        val floor = pal.rooms[0].slotOfType("floor")!!
        val shape = pal.rooms[0].slotOfType("shape")!!
        assertTrue(s.buy(floor, floor.variants[2].id).ok)
        assertEquals(9, s.balance())
        assertTrue(s.buy(floor, floor.variants[3].id).free)
        assertEquals(9, s.balance())
        assertTrue(s.buy(shape, shape.variants[0].id).ok)
        assertEquals(9 - shape.cost, s.balance())
    }

    @Test fun theStarsOfAllLevelsAlmostPayForAllPalaces() {
        // stars are one purse for every palace: all the levels at three stars (plus a little from the wheel and the sky) should come close to everything
        val total = data.levels.size * 3
        val cost = data.palaces.sumOf { p -> p.rooms.sumOf { r -> r.slots.sumOf { it.cost } + (if (r.area) r.price else 0) } }
        assertTrue(cost <= total * 1.6, "the palaces cost " + cost + " stars but the levels give at most " + total)
        assertTrue(cost >= total * 0.5, "the palaces cost only " + cost + " stars; the levels give " + total)
    }
}
