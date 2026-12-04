package com.avi.peek

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.avi.peek.data.local.PeekSettings
import com.avi.peek.ui.components.Avatar
import com.avi.peek.ui.components.LocalReduceMotion
import com.avi.peek.ui.screens.OnboardingScreen
import com.avi.peek.ui.theme.PeekTheme
import com.avi.peek.util.LocalPeekHaptics
import com.avi.peek.util.PeekHaptics
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Accessibility checks for the first-use guide and the shared clickable
 * avatar. Runs on a device/emulator (`connectedDebugAndroidTest`).
 */
@RunWith(AndroidJUnit4::class)
class AccessibilitySemanticsTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun onboardingGuideActionsAreLabelledAndMeetTouchTargets() {
        renderOnboarding()

        val activity = composeRule.activity
        val languageDescription = activity.getString(
            R.string.onboarding_language_change,
            activity.getString(R.string.onboarding_language_system),
        )
        val language = composeRule.onNodeWithContentDescription(languageDescription)
        language.assertIsDisplayed().assertHasClickAction()
        language.assertWidthIsAtLeast(48.dp)
        language.assertHeightIsAtLeast(48.dp)

        listOf(
            R.string.onboarding_start_browsing,
            R.string.onboarding_find_profile,
            R.string.onboarding_starter_pack,
        ).forEach { res ->
            val button = composeRule.onNodeWithText(activity.getString(res))
            button.assertIsDisplayed().assertHasClickAction()
            button.assertHeightIsAtLeast(48.dp)
        }
        composeRule.onNodeWithText(activity.getString(R.string.onboarding_guest_recommended)).assertIsDisplayed()
    }

    @Test
    fun onboardingGuideSectionsAreVisible() {
        renderOnboarding()

        val activity = composeRule.activity
        listOf(
            R.string.onboarding_section_what,
            R.string.onboarding_section_follows,
            R.string.onboarding_section_offline,
            R.string.onboarding_section_failures,
            R.string.onboarding_section_access,
            R.string.onboarding_section_downloads,
        ).forEach { res ->
            composeRule.onNodeWithText(activity.getString(res)).assertIsDisplayed()
        }
    }

    @Test
    fun clickableAvatarAnnouncesAProfileButton() {
        val activity = composeRule.activity
        composeRule.setContent {
            PeekTheme(PeekSettings(dynamicColor = false)) {
                // Production avatars are sized by their call sites; use the
                // accessibility minimum here so the touch target is checkable.
                Avatar(url = null, username = "ada", size = 48.dp, onClick = {})
            }
        }
        val avatar = composeRule.onNodeWithContentDescription(
            activity.getString(R.string.avatar_open_profile, "ada"),
        )
        avatar.assertIsDisplayed().assertHasClickAction()
        avatar.assertWidthIsAtLeast(48.dp)
        avatar.assertHeightIsAtLeast(48.dp)
    }

    private fun renderOnboarding() {
        val activity = composeRule.activity
        // The hero animation repeats forever; pause the clock so idle checks
        // never wait on a frame that has no end.
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(
                LocalPeekHaptics provides PeekHaptics(activity, enabled = false),
                LocalReduceMotion provides true,
            ) {
                PeekTheme(PeekSettings(dynamicColor = false)) {
                    OnboardingScreen(onFinish = {})
                }
            }
        }
    }
}
