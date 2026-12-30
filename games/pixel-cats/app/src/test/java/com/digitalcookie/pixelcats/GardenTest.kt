package com.digitalcookie.pixelcats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GardenTest {
    private fun garden(crop: Crop, coins: Int = 10) = Garden(coins).apply { plant("m", crop, 0f, 0f, 0f) }

    @Test fun wateredPlantGrowsOnlyWhenTheDayChanges() {
        val g = garden(Crop.CARROT)
        g.tend(0, 100)
        assertEquals(0, g.plants[0].growth(100))
        assertEquals(1, g.plants[0].growth(101))
        assertEquals(1, g.plants[0].growth(130)) // no more water, no more growth
    }

    @Test fun wateringTwiceADayAddsNothing() {
        val g = garden(Crop.CARROT)
        g.tend(0, 100)
        g.tend(0, 100)
        assertEquals(1, g.plants[0].growth(101))
    }

    @Test fun sunflowerNeedsThreeWateredDaysThenPays() {
        val g = garden(Crop.SUNFLOWER)
        assertEquals(0, g.coins)
        for (day in 100L..102L) {
            assertFalse(g.plants[0].isRipe(day))
            g.tend(0, day)
        }
        assertTrue(g.plants[0].isRipe(103))
        g.tend(0, 103)
        assertEquals(28, g.coins)
        assertTrue(g.plants.isEmpty())
    }

    @Test fun cannotBuyWithoutCoinsButRadishIsFree() {
        val g = Garden(coins = 0)
        g.plant("m", Crop.CARROT, 0f, 0f, 0f)
        assertTrue(g.plants.isEmpty())
        g.plant("m", Crop.RADISH, 0f, 0f, 0f)
        assertEquals(1, g.plants.size)
    }

    @Test fun stagesGoFromSeedToRipe() {
        var plant = Plant("m", Crop.SUNFLOWER, 0f, 0f, 0f)
        val stages = mutableListOf(plant.stage(0))
        for (day in 0L..2L) {
            plant = plant.copy(grown = plant.growth(day), wateredDay = day)
            stages.add(plant.stage(day + 1))
        }
        assertEquals(listOf(0, 1, 2, 3), stages)
    }

    @Test fun skippedDaysMoveTheCalendar() {
        assertEquals(103, Garden(skippedDays = 3).today(100))
    }
}
