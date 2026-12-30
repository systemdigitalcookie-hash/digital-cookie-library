package com.digitalcookie.pixelcats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WateringCanTest {
    private val can = WateringCan()
    private fun thirsty(tilt: Float, now: Long) = can.update("p", false, true, tilt, 0.3f, now)
    private fun ripe(height: Float) = can.update("p", true, false, 0f, height, 0)

    @Test fun holdingATiltWatersOnce() {
        assertNull(thirsty(50f, 0))
        assertNull(thirsty(50f, 999))
        assertEquals(WateringCan.Action.WATER, thirsty(50f, 1000))
        assertNull(thirsty(50f, 3000))
    }

    @Test fun eitherDirectionPours() {
        thirsty(-50f, 0)
        assertEquals(WateringCan.Action.WATER, thirsty(-50f, 1000))
    }

    @Test fun straighteningStartsThePourAgain() {
        thirsty(50f, 0)
        thirsty(0f, 500)
        assertNull(thirsty(50f, 1200))
    }

    @Test fun loweringThenLiftingHarvests() {
        assertNull(ripe(0.35f))
        assertNull(ripe(0.20f))
        assertNull(ripe(0.30f))
        assertEquals(WateringCan.Action.HARVEST, ripe(0.33f))
    }

    @Test fun nothingHappensAwayFromAPlant() {
        assertNull(can.update(null, false, false, 90f, 1f, 5000))
    }
}
