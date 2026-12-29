package com.bytecoder.galleria.feature.cloudbackup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RestoreStatusStateTest {

    @Test
    fun progressFractionNeverReturnsNaNWhenTotalIsZeroOrNegative() {
        val resetState = RestoreStatusState()
        assertFalse(resetState.progressFraction.isNaN())
        assertEquals(0f, resetState.progressFraction, 0f)

        val negativeTotal = RestoreStatusState(isRestoring = true, completed = 3, total = -1)
        assertFalse(negativeTotal.progressFraction.isNaN())
        assertEquals(0f, negativeTotal.progressFraction, 0f)
    }

    @Test
    fun progressFractionClampsValidProgressToUnitRange() {
        assertEquals(0f, RestoreStatusState(isRestoring = true, completed = 0, total = 4).progressFraction, 0f)
        assertEquals(0.5f, RestoreStatusState(isRestoring = true, completed = 2, total = 4).progressFraction, 0.0001f)
        assertEquals(1f, RestoreStatusState(isRestoring = true, completed = 4, total = 4).progressFraction, 0f)
        assertEquals(1f, RestoreStatusState(isRestoring = true, completed = 5, total = 4).progressFraction, 0f)
        assertEquals(0f, RestoreStatusState(isRestoring = true, completed = -2, total = 4).progressFraction, 0f)
    }
}
