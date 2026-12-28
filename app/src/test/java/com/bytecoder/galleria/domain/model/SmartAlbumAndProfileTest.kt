package com.bytecoder.galleria.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartAlbumAndProfileTest {

    @Test
    fun labelMapperDetectsScreenshotsAndPets() {
        val screenshotTags = SmartAlbumLabelMapper.map(
            labels = emptyList(),
            displayName = "Screenshot_20261227_1200.png",
            collectionName = "Screenshots",
        )
        assertTrue(SmartAlbumCategory.SCREENSHOTS in screenshotTags)

        val petTags = SmartAlbumLabelMapper.map(
            labels = listOf("Dog" to 0.92f, "Grass" to 0.78f),
            displayName = "IMG_001.jpg",
            collectionName = "Camera",
        )
        assertTrue(SmartAlbumCategory.PETS in petTags)
        assertTrue(SmartAlbumCategory.NATURE in petTags)
    }

    @Test
    fun labelMapperIgnoresLowConfidenceLabels() {
        val tags = SmartAlbumLabelMapper.map(
            labels = listOf("Food" to 0.31f, "Car" to 0.42f),
            displayName = "IMG_999.jpg",
            collectionName = "Camera",
        )
        assertTrue(tags.isEmpty())
    }

    @Test
    fun localProfileActivePhotoSwitchesBetweenLocalAndGoogle() {
        val profile = LocalProfile(
            name = "Alex",
            photoPath = "/data/profile.jpg",
            photoSource = LocalProfile.PHOTO_SOURCE_GOOGLE,
            googlePhotoUrl = "https://lh3.googleusercontent.com/avatar",
        )
        assertEquals("https://lh3.googleusercontent.com/avatar", profile.activePhotoModel)

        val local = profile.copy(photoSource = LocalProfile.PHOTO_SOURCE_LOCAL)
        assertEquals("/data/profile.jpg", local.activePhotoModel)

        val fallback = profile.copy(googlePhotoUrl = null)
        assertEquals("/data/profile.jpg", fallback.activePhotoModel)
    }
}
