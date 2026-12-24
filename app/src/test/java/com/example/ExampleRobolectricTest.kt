package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.HindiStrings
import com.example.core.i18n.LocalAppStrings
import com.example.presentation.auth.WelcomeScreen
import com.example.presentation.safety.SafetyCenterScreen
import com.example.ui.theme.ConnectoPlusTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app resources and bundled media exist`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Connecto Plus", context.getString(R.string.app_name))
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
        assertTrue(context.resources.openRawResource(R.raw.video_festive_connect).use { it.available() > 0 })
    }

    @Test
    fun `welcome screen renders Hindi default and allows language switch`() {
        var selectedLang = AppLanguage.HINDI
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides HindiStrings) {
                ConnectoPlusTheme {
                    WelcomeScreen(
                        currentLanguage = AppLanguage.HINDI,
                        onSelectLanguage = { selectedLang = it },
                        onGetStarted = {},
                        onSignIn = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText(HindiStrings.welcomeTitle).assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_lang_en").performClick()
        assertEquals(AppLanguage.ENGLISH, selectedLang)
    }

    @Test
    fun `safety center renders English safety pillars and report CTA`() {
        var reportClicked = false
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides EnglishStrings) {
                ConnectoPlusTheme {
                    SafetyCenterScreen(
                        language = AppLanguage.ENGLISH,
                        onBack = {},
                        onOpenPrivacy = {},
                        onOpenReport = { reportClicked = true }
                    )
                }
            }
        }

        composeRule.onNodeWithText("No Stranger Matching or Live Location").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("safety_open_report_btn"))
        composeRule.onNodeWithTag("safety_open_report_btn").performClick()
        assertTrue(reportClicked)
    }
}
