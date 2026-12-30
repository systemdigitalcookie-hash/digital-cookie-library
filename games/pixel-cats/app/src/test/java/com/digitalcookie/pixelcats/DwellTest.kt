package com.digitalcookie.pixelcats

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DwellTest {
    @Test fun firesOnceAfterHolding() {
        val dwell = Dwell(900)
        assertFalse(dwell.update("plant", 0))
        assertFalse(dwell.update("plant", 899))
        assertTrue(dwell.update("plant", 900))
        assertFalse(dwell.update("plant", 5000))
    }

    @Test fun movingAwayStartsAgain() {
        val dwell = Dwell(900)
        dwell.update("plant", 0)
        dwell.update(null, 500)
        assertFalse(dwell.update("plant", 1000))
        assertTrue(dwell.update("plant", 1900))
    }
}
