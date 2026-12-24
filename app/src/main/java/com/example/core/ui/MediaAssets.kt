package com.example.core.ui

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import com.example.R

object MediaAssets {
    const val AVATAR_CULTURE = "photo_community_culture"
    const val AVATAR_SPOTLIGHT = "photo_creator_spotlight"
    const val AVATAR_LIFESTYLE = "photo_lifestyle_hub"
    const val AVATAR_CITY = "photo_city_stories"

    val presetAvatarKeys = listOf(
        AVATAR_CULTURE,
        AVATAR_SPOTLIGHT,
        AVATAR_LIFESTYLE,
        AVATAR_CITY
    )

    val communityBannerKeys = listOf(
        AVATAR_SPOTLIGHT,
        AVATAR_CITY,
        AVATAR_CULTURE,
        AVATAR_LIFESTYLE
    )

    @DrawableRes
    fun drawableForKey(key: String): Int = when (key) {
        AVATAR_CULTURE -> R.drawable.photo_community_culture
        AVATAR_SPOTLIGHT -> R.drawable.photo_creator_spotlight
        AVATAR_LIFESTYLE -> R.drawable.photo_lifestyle_hub
        AVATAR_CITY -> R.drawable.photo_city_stories
        "logo" -> R.drawable.img_connecto_logo_clean
        else -> R.drawable.photo_community_culture
    }

    @DrawableRes
    val logoDrawable: Int = R.drawable.img_connecto_logo_clean

    @DrawableRes
    val onboardingCommunity: Int = R.drawable.img_onboarding_community_1798124711782

    @DrawableRes
    val onboardingVoice: Int = R.drawable.img_onboarding_voice_1798124711854

    @DrawableRes
    val onboardingSafety: Int = R.drawable.img_onboarding_safety_1798124713059

    @RawRes
    val featuredCommunityVideo: Int = R.raw.video_festive_connect
}
