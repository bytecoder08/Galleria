package com.bytecoder.galleria.core.ui.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToastStateControllerTest {

    @Test
    fun singleTriggerUsesNormalShortDuration() {
        val now = 1_000L
        val controller = ToastStateController(timeSource = { now })

        val toast = controller.show("Saved")
        assertNotNull(toast)
        assertEquals("Saved", toast!!.message)
        assertEquals(1_000L, toast.firstShownAtMs)
        assertEquals(1_000L, toast.lastTriggeredAtMs)
        assertEquals(2_000L, toast.activeDurationMs)
        assertEquals(3_000L, toast.expiresAtMs)
    }

    @Test
    fun repeatedIdenticalTriggersExtendAndCapCountdownFromLastTrigger() {
        var now = 0L
        val controller = ToastStateController(timeSource = { now })

        val first = controller.show("Added to Favorites")!!
        assertEquals(2_000L, first.activeDurationMs)
        assertEquals(2_000L, first.expiresAtMs)

        // Trigger #2
        val second = controller.show("Added to Favorites")!!
        assertEquals(first.token, second.token)
        assertEquals(first.firstShownAtMs, second.firstShownAtMs)
        assertEquals(2_750L, second.activeDurationMs)
        assertEquals(2_750L, second.expiresAtMs)

        // Trigger #5
        repeat(3) { controller.show("Added to Favorites") }
        val fifth = controller.activeToast.value!!
        assertEquals(first.token, fifth.token)
        assertEquals(5_000L, fifth.activeDurationMs)
        assertEquals(5_000L, fifth.expiresAtMs)

        // Trigger #10, #100, #1,000 -> activeDuration strictly capped at 6_000ms
        repeat(995) { controller.show("Added to Favorites") }
        val thousandth = controller.activeToast.value!!
        assertEquals(first.token, thousandth.token)
        assertEquals(6_000L, thousandth.activeDurationMs)
        assertEquals(6_000L, thousandth.expiresAtMs)
    }

    @Test
    fun continuousTriggersStayVisibleFor20SecondsThenDismissAfter6SecondsOfInactivity() {
        var now = 0L
        val controller = ToastStateController(timeSource = { now })

        val first = controller.show("Saved")!!
        // Repeat every 500ms for 20 seconds
        repeat(40) {
            now += 500L
            val updated = controller.show("Saved")!!
            assertEquals(first.token, updated.token)
            assertFalse(controller.dismissIfExpired(first.token))
        }

        // At t = 20_000ms, toast is still visible with a fresh 6s inactivity countdown
        val afterBurst = controller.activeToast.value!!
        assertEquals(20_000L, afterBurst.lastTriggeredAtMs)
        assertEquals(6_000L, afterBurst.activeDurationMs)
        assertEquals(26_000L, afterBurst.expiresAtMs)

        // User clicks again after 3 seconds of inactivity -> resets countdown to 6s
        now = 23_000L
        val reset = controller.show("Saved")!!
        assertEquals(first.token, reset.token)
        assertEquals(23_000L, reset.lastTriggeredAtMs)
        assertEquals(6_000L, reset.activeDurationMs)
        assertEquals(29_000L, reset.expiresAtMs)

        // Before 6s passes -> must not dismiss
        now = 28_999L
        assertFalse(controller.dismissIfExpired(first.token))
        assertNotNull(controller.activeToast.value)

        // At exactly 6s of inactivity -> dismisses
        now = 29_000L
        assertTrue(controller.dismissIfExpired(first.token))
        assertNull(controller.activeToast.value)
    }

    @Test
    fun differentMessageReplacesActiveToastWithFreshTokenAndDuration() {
        var now = 0L
        val controller = ToastStateController(timeSource = { now })

        val first = controller.show("Archived")!!
        now = 1_000L
        val second = controller.show("Error: Unable to delete")!!

        assertNotEquals(first.token, second.token)
        assertEquals("Error: Unable to delete", second.message)
        assertEquals(1_000L, second.firstShownAtMs)
        assertEquals(2_000L, second.activeDurationMs)
        assertEquals(3_000L, second.expiresAtMs)
    }

    @Test
    fun staleTimerCannotDismissNewerToast() {
        var now = 0L
        val controller = ToastStateController(timeSource = { now })

        val first = controller.show("First")!!
        now = 500L
        val second = controller.show("Second")!!

        now = 5_000L
        assertFalse(controller.dismissIfExpired(first.token))
        assertEquals(second.token, controller.activeToast.value?.token)

        assertTrue(controller.dismissIfExpired(second.token))
        assertNull(controller.activeToast.value)
    }

    @Test
    fun triggersAfterExpiryStartFreshToast() {
        var now = 0L
        val controller = ToastStateController(timeSource = { now })

        val first = controller.show("Copied")!!
        now = 2_000L
        assertTrue(controller.dismissIfExpired(first.token))
        assertNull(controller.activeToast.value)

        now = 2_100L
        val second = controller.show("Copied")!!
        assertNotEquals(first.token, second.token)
        assertEquals(2_100L, second.firstShownAtMs)
        assertEquals(4_100L, second.expiresAtMs)
    }
}
