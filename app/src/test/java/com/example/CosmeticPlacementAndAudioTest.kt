package com.example

import com.example.data.remote.firebase.PublicUserProfileDoc
import com.example.data.remote.firebase.StoreCosmeticDoc
import com.example.data.remote.firebase.bannerAudioFromMap
import com.example.data.remote.firebase.cosmeticPlacementFromMap
import com.example.data.remote.firebase.toFirestoreMap
import com.example.domain.model.BannerAudioConfig
import com.example.domain.model.BannerAudioSourceType
import com.example.domain.model.CosmeticPlacementBounds
import com.example.domain.model.CosmeticPlacementConfig
import com.example.domain.model.MediaSourceType
import com.example.domain.model.ModularEffectConfig
import com.example.domain.model.ProfileEffectType
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.StoreCategory
import com.example.domain.model.StoreCosmeticItem
import com.example.domain.model.StoreItemRarity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CosmeticPlacementAndAudioTest {

    @Test
    fun `placement config clamps extreme values cleanly for both profile and comments`() {
        val raw = CosmeticPlacementConfig(
            profileScale = 2.5f,
            profileOffsetX = -0.9f,
            profileOffsetY = 0.8f,
            bannerAlignX = -2.0f,
            bannerAlignY = 2.0f,
            bannerZoom = 3.0f,
            commentScale = 0.2f,
            commentOffsetX = 0.9f,
            commentOffsetY = -0.9f,
            commentBannerAlignX = 1.8f,
            commentBannerAlignY = -1.7f,
            commentBannerZoom = 0.5f,
        )
        val clamped = raw.clamped()
        assertEquals(CosmeticPlacementBounds.MAX_FRAME_SCALE, clamped.profileScale, 0.001f)
        assertEquals(-CosmeticPlacementBounds.MAX_FRAME_OFFSET, clamped.profileOffsetX, 0.001f)
        assertEquals(CosmeticPlacementBounds.MAX_FRAME_OFFSET, clamped.profileOffsetY, 0.001f)
        assertEquals(-1.0f, clamped.bannerAlignX, 0.001f)
        assertEquals(1.0f, clamped.bannerAlignY, 0.001f)
        assertEquals(CosmeticPlacementBounds.MAX_BANNER_ZOOM, clamped.bannerZoom, 0.001f)
        assertEquals(CosmeticPlacementBounds.MIN_FRAME_SCALE, clamped.commentScale, 0.001f)
        assertEquals(CosmeticPlacementBounds.MAX_FRAME_OFFSET, clamped.commentOffsetX, 0.001f)
        assertEquals(-CosmeticPlacementBounds.MAX_FRAME_OFFSET, clamped.commentOffsetY, 0.001f)
        assertEquals(1.0f, clamped.commentBannerAlignX, 0.001f)
        assertEquals(-1.0f, clamped.commentBannerAlignY, 0.001f)
        assertEquals(CosmeticPlacementBounds.MIN_BANNER_ZOOM, clamped.commentBannerZoom, 0.001f)
    }

    @Test
    fun `banner audio clamps invalid fields and clears none type`() {
        val noneAudio = BannerAudioConfig(
            sourceType = BannerAudioSourceType.NONE,
            audioValue = "https://example.com/sound.mp3",
            title = "Should clear",
            volume = 2.0f,
            loop = false,
        ).clamped()
        assertFalse(noneAudio.hasAudio)
        assertEquals("", noneAudio.audioValue)
        assertEquals(1.0f, noneAudio.volume, 0.001f)

        val validAudio = BannerAudioConfig(
            sourceType = BannerAudioSourceType.DATA_URI,
            audioValue = "data:audio/mpeg;base64,SUQz",
            title = "A".repeat(80),
            volume = -0.3f,
            loop = true,
        ).clamped()
        assertTrue(validAudio.hasAudio)
        assertEquals(60, validAudio.title.length)
        assertEquals(0f, validAudio.volume, 0.001f)
    }

    @Test
    fun `firestore map round-trip preserves placementConfig, bannerAudio, and frame media`() {
        val placement = CosmeticPlacementConfig(
            profileScale = 1.28f,
            profileOffsetX = -0.12f,
            profileOffsetY = -0.18f,
            bannerAlignX = 0.25f,
            bannerAlignY = -0.40f,
            bannerZoom = 1.42f,
            commentScale = 0.92f,
            commentOffsetX = 0.08f,
            commentOffsetY = -0.04f,
            commentBannerAlignX = -0.15f,
            commentBannerAlignY = 0.20f,
            commentBannerZoom = 1.18f,
        )
        val audio = BannerAudioConfig(
            sourceType = BannerAudioSourceType.DATA_URI,
            audioValue = "data:audio/ogg;base64,T2dnUw==",
            title = "Ambient Snow",
            mimeType = "audio/ogg",
            volume = 0.65f,
            loop = true,
        )
        val item = StoreCosmeticItem(
            itemId = "item_custom_01",
            category = StoreCategory.BANNER,
            title = "Banner Glacial",
            description = "Con audio",
            rarity = StoreItemRarity.LIMITED,
            pricePoints = 320,
            mediaType = MediaSourceType.DATA_URI,
            mediaValue = "data:image/jpeg;base64,/9j/4AAQ",
            placementConfig = placement,
            bannerAudio = audio,
        )

        val doc = StoreCosmeticDoc(
            itemId = item.itemId,
            category = item.category.name,
            title = item.title,
            description = item.description,
            rarity = item.rarity.name,
            pricePoints = item.pricePoints.toLong(),
            mediaType = item.mediaType.name,
            mediaValue = item.mediaValue,
            placementConfig = item.placementConfig.toFirestoreMap(),
            bannerAudio = item.bannerAudio.toFirestoreMap(),
        )
        val restored = doc.toDomain()
        assertEquals(placement.profileScale, restored.placementConfig.profileScale, 0.001f)
        assertEquals(placement.commentScale, restored.placementConfig.commentScale, 0.001f)
        assertEquals(placement.commentBannerZoom, restored.placementConfig.commentBannerZoom, 0.001f)
        assertEquals(audio.title, restored.bannerAudio.title)
        assertEquals(audio.volume, restored.bannerAudio.volume, 0.001f)

        val roundProfile = PublicUserProfile(
            userId = "uid_1",
            username = "TestUser",
            frameMediaType = MediaSourceType.DATA_URI,
            frameMediaValue = "data:image/png;base64,iVBOR",
            placementConfig = placement,
            bannerAudio = audio,
        )
        val restoredProfile = PublicUserProfileDoc.fromDomain(roundProfile, "uid_1").toDomain()
        assertEquals(MediaSourceType.DATA_URI, restoredProfile.frameMediaType)
        assertEquals("data:image/png;base64,iVBOR", restoredProfile.frameMediaValue)
        assertEquals(placement.commentOffsetY, restoredProfile.placementConfig.commentOffsetY, 0.001f)
        assertEquals(audio.audioValue, restoredProfile.bannerAudio.audioValue)
        assertEquals(placement, cosmeticPlacementFromMap(placement.toFirestoreMap()))
        assertEquals(audio, bannerAudioFromMap(audio.toFirestoreMap()))
    }

    @Test
    fun `profile effects default to disabled and unknown names fall back to NONE`() {
        assertEquals(ProfileEffectType.NONE, ModularEffectConfig().effectType)
        assertEquals(ProfileEffectType.NONE, ProfileEffectType.fromName(null))
        assertEquals(ProfileEffectType.NONE, ProfileEffectType.fromName(""))
        assertEquals(ProfileEffectType.NONE, ProfileEffectType.fromName("UNKNOWN_EFFECT"))

        val defaultProfile = PublicUserProfile(userId = "uid_default")
        assertFalse(defaultProfile.hasVisibleEffect)

        val withEffect = defaultProfile.copy(
            activeEffect = ModularEffectConfig(effectType = ProfileEffectType.ORBIT_HALO),
        )
        assertTrue(withEffect.hasVisibleEffect)
    }

    @Test
    fun `displayIdentity prefers unique handle and falls back safely for legacy profiles`() {
        val withHandle = PublicUserProfile(
            userId = "u1",
            username = "ST",
            handle = "jimmy_escobar",
            handleLower = "jimmy_escobar",
        )
        assertEquals("@jimmy_escobar", withHandle.displayIdentity)

        val legacyOnlyUsername = PublicUserProfile(
            userId = "u2",
            username = "Akira",
            handle = "",
            handleLower = "",
        )
        assertEquals("Akira", legacyOnlyUsername.displayIdentity)

        val blankProfile = PublicUserProfile(
            userId = "u3",
            username = "   ",
            handle = "",
            handleLower = "",
        )
        assertEquals("Explorador", blankProfile.displayIdentity)
    }
}
