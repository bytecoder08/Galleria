package com.bytecoder.galleria.core.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectionActionHelpersTest {

    @Test
    fun favoriteLabelShowsUnfavoriteOnlyWhenAllSelectedAreFavorited() {
        assertTrue(isAllSelectedFavorite(setOf(1L, 2L), setOf(1L, 2L, 3L)))
        assertEquals("Unfavorite", favoriteActionLabel(setOf(1L, 2L), setOf(1L, 2L, 3L)))
    }

    @Test
    fun favoriteLabelShowsFavoriteForMixedUnfavoritedOrEmptySelection() {
        assertFalse(isAllSelectedFavorite(setOf(1L, 4L), setOf(1L, 2L)))
        assertEquals("Favorite", favoriteActionLabel(setOf(1L, 4L), setOf(1L, 2L)))

        assertFalse(isAllSelectedFavorite(setOf(4L, 5L), setOf(1L, 2L)))
        assertEquals("Favorite", favoriteActionLabel(setOf(4L, 5L), setOf(1L, 2L)))

        assertFalse(isAllSelectedFavorite(emptySet(), setOf(1L, 2L)))
        assertEquals("Favorite", favoriteActionLabel(emptySet(), setOf(1L, 2L)))
    }

    @Test
    fun archiveLabelSwitchesToUnarchiveOnlyInsideArchived() {
        assertEquals("Archive", archiveActionLabel(isArchived = false))
        assertEquals("Unarchive", archiveActionLabel(isArchived = true))
    }

    @Test
    fun formatFavoriteToastMessageHandlesMixedAndRemoveCases() {
        assertEquals(
            "Added 1 item(s) to Favorites, skipped 1 already in Favorites",
            formatFavoriteToastMessage(setOf(1L, 2L), setOf(1L), targetFavorite = true),
        )
        assertEquals(
            "Removed 2 item(s) from Favorites",
            formatFavoriteToastMessage(setOf(1L, 2L), setOf(1L, 2L), targetFavorite = false),
        )
    }
}
