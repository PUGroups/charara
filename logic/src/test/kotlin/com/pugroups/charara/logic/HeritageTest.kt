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

    @Test fun nothingIsBoughtWithoutStars() {
        val s = Store()
        assertFalse(Heritage.buy(s, Heritage.sites[0]))
        assertEquals(0, s.spent)
    }

    @Test fun mosquesHaveCardsAndTheStarsOfTheOldPalacesComeBack() {
        for (site in Heritage.sites) assertTrue(if (site.mosque) site.cards.size == 3 else site.cards.size == 1, site.id)
        val s = Store()
        s.bonus = 50
        s.own["m.rug"] = "a"
        s.spent = 20
        assertTrue(Heritage.refundPalaces(s))
        assertEquals(50, s.balance())
        assertFalse(Heritage.refundPalaces(s))
    }
}
