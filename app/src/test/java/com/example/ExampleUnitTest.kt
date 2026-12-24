package com.example

import com.example.core.i18n.AppLanguage
import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.HindiStrings
import com.example.core.i18n.stringsFor
import com.example.core.ui.MediaAssets
import com.example.domain.model.ChatMessage
import com.example.domain.model.Community
import com.example.domain.model.UserProfile
import com.example.domain.model.VoiceParticipant
import com.example.domain.model.VoiceRoom
import com.example.navigation.ConnectoRoutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `default language is Hindi and all bilingual strings are populated`() {
        assertEquals(AppLanguage.HINDI, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.HINDI, AppLanguage.fromCode("hi"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))

        val hi = stringsFor(AppLanguage.HINDI)
        val en = stringsFor(AppLanguage.ENGLISH)

        assertEquals("कनेक्टो प्लस", hi.appName)
        assertEquals("कनेक्ट • संवाद • समुदाय", hi.tagline)
        assertEquals("Connecto Plus", en.appName)
        assertTrue(hi.navHome.isNotBlank() && en.navHome.isNotBlank())
        assertTrue(hi.navCommunities.isNotBlank() && en.navCommunities.isNotBlank())
        assertTrue(hi.navRooms.isNotBlank() && en.navRooms.isNotBlank())
        assertTrue(hi.navNotifications.isNotBlank() && en.navNotifications.isNotBlank())
        assertTrue(hi.navProfile.isNotBlank() && en.navProfile.isNotBlank())
        assertNotEquals(HindiStrings.welcomeTitle, EnglishStrings.welcomeTitle)
    }

    @Test
    fun `media asset resolver maps all supplied photos and falls back safely`() {
        assertEquals(R.drawable.photo_community_culture, MediaAssets.drawableForKey(MediaAssets.AVATAR_CULTURE))
        assertEquals(R.drawable.photo_creator_spotlight, MediaAssets.drawableForKey(MediaAssets.AVATAR_SPOTLIGHT))
        assertEquals(R.drawable.photo_lifestyle_hub, MediaAssets.drawableForKey(MediaAssets.AVATAR_LIFESTYLE))
        assertEquals(R.drawable.photo_city_stories, MediaAssets.drawableForKey(MediaAssets.AVATAR_CITY))
        assertEquals(R.drawable.photo_community_culture, MediaAssets.drawableForKey("nonexistent_key"))
        assertEquals(R.raw.video_festive_connect, MediaAssets.featuredCommunityVideo)
    }

    @Test
    fun `domain model defaults preserve safe initial states`() {
        val profile = UserProfile()
        assertFalse(profile.ageConfirmed)
        assertFalse(profile.profileCompleted)
        assertTrue(profile.bioVisible)

        val community = Community()
        assertEquals("public", community.visibility)
        assertEquals("active", community.status)

        val room = VoiceRoom()
        assertEquals("live", room.status)
        assertFalse(room.locked)

        val participant = VoiceParticipant()
        assertEquals("listener", participant.role)
        assertTrue(participant.muted)
        assertFalse(participant.handRaised)

        val msg = ChatMessage()
        assertEquals("active", msg.status)
    }

    @Test
    fun `navigation route builders generate valid destinations`() {
        assertEquals("community/c123", ConnectoRoutes.communityDetail("c123"))
        assertEquals("chat/c123", ConnectoRoutes.groupChat("c123"))
        assertEquals("voice_room/r456", ConnectoRoutes.voiceRoom("r456"))
        assertEquals("report/message/m789?communityId=c123", ConnectoRoutes.report("message", "m789", "c123"))
    }
}
