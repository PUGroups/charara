package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HeritageTest {
    @Test fun buyingGoesStepByStepAndStops() {
        val s = Store()
        s.bonus = 100
        val torre = Heritage.site("andalus.torre")!!
        repeat(3) { assertTrue(Heritage.buy(s, torre)) }
        assertFalse(Heritage.buy(s, torre))
        assertEquals(88, s.balance())
        assertEquals(3, Heritage.level(Store.restore(s.toJson()), torre))
    }

    @Test fun everyPlaceHasItsOwnStoryAndNoMosqueIsRestored() {
        assertEquals(Heritage.sites.size, Heritage.sites.map { it.id }.toSet().size)
        for (site in Heritage.sites) {
            if (site.name.contains("جامع") || site.name.contains("مسجد")) assertTrue(site.mosque, site.id)
            for (c in site.cards) assertTrue(c.title.isNotEmpty() && c.teaser.isNotEmpty() && c.body.length in 40..420, "${site.id} ${c.title} ${c.body.length}")
        }
        // all of it can be bought with the stars of the journey
        assertTrue(Heritage.sites.sumOf { it.price * it.steps } < Cases.data.levels.size * 2)
    }

    @Test fun nothingIsBoughtWithoutStars() {
        val s = Store()
        assertFalse(Heritage.buy(s, Heritage.sites[0]))
        assertEquals(0, s.spent)
    }

    @Test fun mosquesHaveCardsAndTheStarsOfTheOldPalacesComeBack() {
        for (site in Heritage.sites) assertTrue(if (site.mosque) site.cards.size in 2..3 else site.cards.size == 1, site.id)
        val s = Store()
        s.bonus = 50
        s.own["m.rug"] = "a"
        s.spent = 20
        assertTrue(Heritage.refundPalaces(s))
        assertEquals(50, s.balance())
        assertFalse(Heritage.refundPalaces(s))
    }
}
