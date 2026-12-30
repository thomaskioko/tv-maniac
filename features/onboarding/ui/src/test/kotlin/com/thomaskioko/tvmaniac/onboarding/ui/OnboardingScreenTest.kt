package com.thomaskioko.tvmaniac.onboarding.ui

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalAutoAdvanceEnabled
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingAction
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingBackClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingCrashReportsToggled
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingEnableNotificationsClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingGetStartedClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingMessageShown
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingPage
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingPrivacyContinueClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingProviderClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingSkipClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingSkipNotificationsClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingSkipSignInClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingState
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingSyncProvider
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingThemeContinueClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingThemeSelected
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingUsageSharingToggled
import com.thomaskioko.tvmaniac.testtags.onboarding.OnboardingTestTags
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h914dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class OnboardingScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<OnboardingAction>()
    private var state by mutableStateOf(welcomeState)

    @Test
    fun `should report each choice given the buttons are tapped`() {
        showScreen()

        tap(OnboardingTestTags.SKIP_ONBOARDING_LINK_TEST_TAG)
        tap(OnboardingTestTags.GET_STARTED_BUTTON_TEST_TAG)
        state = themeState
        tap(OnboardingTestTags.themeOption(Theme.LIGHT_THEME.name))
        tap(OnboardingTestTags.THEME_CONTINUE_BUTTON_TEST_TAG)
        state = notificationsState
        tap(OnboardingTestTags.ENABLE_NOTIFICATIONS_BUTTON_TEST_TAG)
        tap(OnboardingTestTags.SKIP_NOTIFICATIONS_BUTTON_TEST_TAG)
        tap(OnboardingTestTags.NOTIFICATIONS_NEXT_BUTTON_TEST_TAG)
        state = privacyState
        tap(OnboardingTestTags.PRIVACY_CONTINUE_BUTTON_TEST_TAG)
        state = signInState
        tap(OnboardingTestTags.providerButton("TRAKT"))
        tap(OnboardingTestTags.providerButton("SIMKL"))
        tap(OnboardingTestTags.SKIP_SIGN_IN_LINK_TEST_TAG)
        tap(OnboardingTestTags.SIGN_IN_NEXT_BUTTON_TEST_TAG)

        actions.shouldContainExactly(
            OnboardingSkipClicked,
            OnboardingGetStartedClicked,
            OnboardingThemeSelected(Theme.LIGHT_THEME),
            OnboardingThemeContinueClicked,
            OnboardingEnableNotificationsClicked,
            OnboardingSkipNotificationsClicked,
            OnboardingSkipNotificationsClicked,
            OnboardingPrivacyContinueClicked,
            OnboardingProviderClicked(OnboardingSyncProvider.TRAKT),
            OnboardingProviderClicked(OnboardingSyncProvider.SIMKL),
            OnboardingSkipSignInClicked,
            OnboardingSkipSignInClicked,
        )
    }

    @Test
    fun `should report no choice given a tap on a page that slides away`() {
        state = privacyState
        showScreen()
        val switchCenter = centerOf(OnboardingTestTags.CRASH_REPORTS_SWITCH_TEST_TAG)

        startTransitionTo(signInState)
        screen().performTouchInput { click(switchCenter) }
        composeTestRule.mainClock.advanceTimeByFrame()

        actions.shouldBeEmpty()
    }

    @Test
    fun `should report no choice given a press that ends after the page starts to slide away`() {
        state = privacyState
        showScreen()
        val switchCenter = centerOf(OnboardingTestTags.CRASH_REPORTS_SWITCH_TEST_TAG)

        screen().performTouchInput { down(switchCenter) }
        startTransitionTo(signInState)
        screen().performTouchInput { up() }
        composeTestRule.mainClock.advanceTimeByFrame()

        actions.shouldBeEmpty()
    }

    @Test
    fun `should report no choice given a second tap on a page that slides in`() {
        state = themeState
        showScreen()
        val buttonCenter = centerOf(OnboardingTestTags.THEME_CONTINUE_BUTTON_TEST_TAG)

        startTransitionTo(privacyState)
        composeTestRule.mainClock.advanceTimeBy(150)
        screen().performTouchInput { click(buttonCenter) }
        composeTestRule.mainClock.advanceTimeByFrame()
        actions.shouldBeEmpty()

        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()
        screen().performTouchInput { click(buttonCenter) }
        actions shouldBe listOf(OnboardingPrivacyContinueClicked)
    }

    @Test
    fun `should remove the message at once given the sign-in page closes`() {
        val message = UiMessage(message = "Sign-in failed", id = 1)
        state = signInState.copy(message = message)
        showScreen()
        composeTestRule.onNodeWithText("Sign-in failed").assertIsDisplayed()

        startTransitionTo(privacyState.copy(message = message))

        composeTestRule.onNodeWithText("Sign-in failed").assertDoesNotExist()
    }

    @Test
    fun `should hide a page from a screen reader given it slides away`() {
        state = privacyState
        showScreen()

        startTransitionTo(signInState)

        composeTestRule.onNodeWithTag(OnboardingTestTags.CRASH_REPORTS_SWITCH_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should slide in from the end given the next page opens`() {
        state = themeState
        showScreen()

        startTransitionTo(notificationsState)

        leftOf(OnboardingTestTags.NOTIFICATIONS_PAGE_TEST_TAG) shouldBeGreaterThan HALF_SCREEN_WIDTH
    }

    @Test
    fun `should slide in from the start given the previous page opens`() {
        state = notificationsState
        showScreen()

        startTransitionTo(themeState)

        leftOf(OnboardingTestTags.THEME_PAGE_TEST_TAG) shouldBeLessThan -HALF_SCREEN_WIDTH
    }

    @Test
    fun `should not move the page given reduced motion is on`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        state = themeState
        showScreen()

        startTransitionTo(notificationsState)

        leftOf(OnboardingTestTags.NOTIFICATIONS_PAGE_TEST_TAG) shouldBe 0f
    }

    @Test
    fun `should keep the next button in one place given each page`() {
        showScreen()

        val bottoms = nextButtons.map { (pageState, tag) ->
            state = pageState
            composeTestRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.bottom
        }

        bottoms.distinct() shouldHaveSize 1
    }

    @Test
    fun `should keep the next button in one place given a page that is taller than the screen`() {
        showScreen(height = 640.dp)

        val bottoms = nextButtons.map { (pageState, tag) ->
            state = pageState
            composeTestRule.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().boundsInRoot.bottom
        }

        bottoms.distinct() shouldHaveSize 1
    }

    @Test
    fun `should keep the title in place and add nothing for a screen reader given posters`() {
        showScreen()
        val title = composeTestRule.onNode(isHeading()).fetchSemanticsNode().boundsInRoot
        val nodeCount = composeTestRule.onAllNodes(hasAnyLabel).fetchSemanticsNodes().size

        state = welcomeWithPostersState

        composeTestRule.onNode(isHeading()).fetchSemanticsNode().boundsInRoot shouldBe title
        composeTestRule.onAllNodes(hasAnyLabel).fetchSemanticsNodes() shouldHaveSize nodeCount
    }

    @Test
    fun `should center the title given each page`() {
        showScreen()

        nextButtons.forEach { (pageState, _) ->
            state = pageState
            title().center.x shouldBe (screen().fetchSemanticsNode().boundsInRoot.center.x plusOrMinus 1f)
        }
    }

    @Test
    fun `should keep the title at one height given the pages between Welcome and Sign in`() {
        showScreen()

        val tops = listOf(themeState, notificationsState, privacyState).map { pageState ->
            state = pageState
            title().top
        }

        tops.distinct() shouldHaveSize 1
    }

    @Test
    fun `should leave the top half to the posters given the first and the last page`() {
        showScreen()

        listOf(welcomeWithPostersState, signInWithPostersState).forEach { pageState ->
            state = pageState
            (title().top > screen().fetchSemanticsNode().boundsInRoot.center.y) shouldBe true
        }
    }

    @Test
    fun `should reach the main button and the page title given a small screen and large text`() {
        showScreen(fontScale = 2f, height = 360.dp)

        nextButtons.forEach { (pageState, tag) ->
            state = pageState
            composeTestRule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
            composeTestRule.onNode(isHeading()).performScrollTo().assertIsDisplayed()
        }
        composeTestRule.onNodeWithTag(OnboardingTestTags.SKIP_SIGN_IN_LINK_TEST_TAG).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `should mark one title as a heading given each page`() {
        showScreen()

        nextButtons.forEach { (pageState, _) ->
            state = pageState
            composeTestRule.onAllNodes(isHeading()).fetchSemanticsNodes() shouldHaveSize 1
        }
    }

    @Test
    fun `should announce the step given each page after the first`() {
        showScreen()
        stepDots().assertDoesNotExist()

        state = themeState
        stepDots().assertContentDescriptionEquals("Step 1 of 4")

        state = signInState
        stepDots().assertContentDescriptionEquals("Step 4 of 4")

        state = privacyState.copy(pages = (OnboardingPage.entries - OnboardingPage.SIGN_IN).toImmutableList())
        stepDots().assertContentDescriptionEquals("Step 3 of 3")
    }

    @Test
    fun `should show the page with no step dots given the pages are not decided after a rotation`() {
        state = privacyState.copy(pages = persistentListOf(OnboardingPage.WELCOME))
        showScreen()

        composeTestRule.onNodeWithTag(OnboardingTestTags.PRIVACY_PAGE_TEST_TAG).assertIsDisplayed()
        stepDots().assertDoesNotExist()

        state = privacyState

        stepDots().assertContentDescriptionEquals("Step 3 of 4")
    }

    @Test
    fun `should offer the themes as one radio group given the theme page`() {
        state = themeState
        showScreen()

        val option = isSelectable() and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton) and
            hasAnyAncestor(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup))
        composeTestRule.onAllNodes(option).fetchSemanticsNodes() shouldHaveSize 6
        themeOption(Theme.DARK_THEME).assertIsSelected()
        themeOption(Theme.SYSTEM_THEME).assertIsNotSelected()

        state = lockedThemeState

        composeTestRule.onAllNodes(option).fetchSemanticsNodes() shouldHaveSize 3
        themeOption(Theme.SYSTEM_THEME).assertIsSelected()
    }

    @Test
    fun `should go back given the back button on each page after Welcome`() {
        showScreen()
        composeTestRule.onNodeWithTag(OnboardingTestTags.BACK_BUTTON_TEST_TAG).assertDoesNotExist()

        nextButtons.drop(1).forEach { (pageState, _) ->
            state = pageState
            tap(OnboardingTestTags.BACK_BUTTON_TEST_TAG)
        }

        actions shouldBe List(4) { OnboardingBackClicked }
    }

    @Test
    fun `should show the note and the privacy policy above the next button given the crash reports page`() {
        state = privacyState
        showScreen()

        val note = composeTestRule.onNodeWithText("The same switch is in Settings, under Privacy.").fetchSemanticsNode().boundsInRoot
        val link = composeTestRule.onNodeWithTag(OnboardingTestTags.PRIVACY_POLICY_LINK_TEST_TAG).fetchSemanticsNode().boundsInRoot
        val button = composeTestRule.onNodeWithTag(OnboardingTestTags.PRIVACY_CONTINUE_BUTTON_TEST_TAG).fetchSemanticsNode().boundsInRoot

        note.bottom shouldBeLessThan link.top
        link.bottom shouldBeLessThan button.top
    }

    @Test
    fun `should show both buttons above the note given the notifications page`() {
        state = notificationsState
        showScreen()

        val enable = composeTestRule.onNodeWithTag(OnboardingTestTags.ENABLE_NOTIFICATIONS_BUTTON_TEST_TAG).fetchSemanticsNode().boundsInRoot
        val skip = composeTestRule.onNodeWithTag(OnboardingTestTags.SKIP_NOTIFICATIONS_BUTTON_TEST_TAG).fetchSemanticsNode().boundsInRoot
        val note = composeTestRule.onNodeWithText("You can change this at any time in Settings.").fetchSemanticsNode().boundsInRoot

        enable.bottom shouldBeLessThan skip.top
        (skip.bottom <= note.top) shouldBe true
    }

    @Test
    fun `should disable the buttons given the permission request runs`() {
        state = requestingPermissionState
        showScreen()

        composeTestRule.onNodeWithTag(OnboardingTestTags.ENABLE_NOTIFICATIONS_BUTTON_TEST_TAG).assertIsNotEnabled()
        composeTestRule.onNodeWithTag(OnboardingTestTags.SKIP_NOTIFICATIONS_BUTTON_TEST_TAG).assertIsNotEnabled()
        composeTestRule.onNodeWithTag(OnboardingTestTags.NOTIFICATIONS_NEXT_BUTTON_TEST_TAG).assertIsNotEnabled()
        composeTestRule.onNodeWithTag(OnboardingTestTags.BACK_BUTTON_TEST_TAG).assertIsNotEnabled()

        state = notificationsState

        composeTestRule.onNodeWithTag(OnboardingTestTags.ENABLE_NOTIFICATIONS_BUTTON_TEST_TAG).assertIsEnabled()
        composeTestRule.onNodeWithTag(OnboardingTestTags.SKIP_NOTIFICATIONS_BUTTON_TEST_TAG).assertIsEnabled()
    }

    @Test
    fun `should show one spinner and disable every button given a sign-in runs`() {
        state = signInState
        showScreen()
        composeTestRule.onNode(spinner).assertDoesNotExist()

        state = signingInState

        composeTestRule.onNode(spinner).assertIsDisplayed()
        composeTestRule.onNodeWithTag(OnboardingTestTags.providerButton("TRAKT")).assertIsNotEnabled()
        composeTestRule.onNodeWithTag(OnboardingTestTags.providerButton("SIMKL")).assertIsNotEnabled()
        composeTestRule.onNodeWithTag(OnboardingTestTags.SKIP_SIGN_IN_LINK_TEST_TAG).assertIsNotEnabled()
        composeTestRule.onNodeWithTag(OnboardingTestTags.SIGN_IN_NEXT_BUTTON_TEST_TAG).assertIsNotEnabled()
        composeTestRule.onNodeWithTag(OnboardingTestTags.BACK_BUTTON_TEST_TAG).assertIsNotEnabled()
    }

    @Test
    fun `should show no Simkl button given only Trakt is offered`() {
        state = traktOnlyState
        showScreen()

        composeTestRule.onNodeWithTag(OnboardingTestTags.providerButton("TRAKT")).assertIsDisplayed()
        composeTestRule.onNodeWithTag(OnboardingTestTags.providerButton("SIMKL")).assertDoesNotExist()
    }

    @Test
    fun `should toggle crash reports given a tap on the row text`() {
        state = privacyState
        showScreen()
        val row = composeTestRule.onNodeWithTag(OnboardingTestTags.CRASH_REPORTS_SWITCH_TEST_TAG)

        row.assertIsOn()
        composeTestRule.onNodeWithText("Crash reports", useUnmergedTree = true).performClick()
        actions.shouldContainExactly(OnboardingCrashReportsToggled(enabled = false))

        state = privacyState.copy(crashReportsEnabled = false)
        row.assertIsOff()
    }

    @Test
    fun `should show app usage only given the state asks for it`() {
        state = privacyState
        showScreen()
        val row = composeTestRule.onNodeWithTag(OnboardingTestTags.USAGE_SHARING_SWITCH_TEST_TAG)
        row.assertDoesNotExist()

        state = privacyState.copy(showUsageSharing = true)
        row.performClick()

        actions.shouldContainExactly(OnboardingUsageSharingToggled(enabled = true))
    }

    @Test
    fun `should open the privacy policy given the link is tapped`() {
        state = privacyState.copy(privacyPolicyUrl = POLICY_URL)
        showScreen()

        tap(OnboardingTestTags.PRIVACY_POLICY_LINK_TEST_TAG)

        shadowOf(composeTestRule.activity).nextStartedActivity.dataString shouldBe POLICY_URL
    }

    @Test
    fun `should show the message only given the sign-in page`() {
        val message = UiMessage("Sign-in failed")
        state = privacyState.copy(message = message)
        showScreen()
        composeTestRule.onNodeWithText("Sign-in failed").assertDoesNotExist()

        state = signInState.copy(message = message)
        composeTestRule.onNodeWithText("Sign-in failed").assertIsDisplayed()

        composeTestRule.onNode(hasContentDescription("Dismiss"), useUnmergedTree = true).performClick()
        actions.shouldContainExactly(OnboardingMessageShown(message.id))
    }

    private val nextButtons = listOf(
        welcomeState to OnboardingTestTags.GET_STARTED_BUTTON_TEST_TAG,
        themeState to OnboardingTestTags.THEME_CONTINUE_BUTTON_TEST_TAG,
        notificationsState to OnboardingTestTags.NOTIFICATIONS_NEXT_BUTTON_TEST_TAG,
        privacyState to OnboardingTestTags.PRIVACY_CONTINUE_BUTTON_TEST_TAG,
        signInState to OnboardingTestTags.SIGN_IN_NEXT_BUTTON_TEST_TAG,
    )

    private val hasAnyLabel = SemanticsMatcher("has a text or a description") { node ->
        SemanticsProperties.Text in node.config || SemanticsProperties.ContentDescription in node.config
    }

    private val spinner = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)

    private fun showScreen(fontScale: Float = 1f, height: Dp = Dp.Unspecified) {
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale),
                LocalAutoAdvanceEnabled provides false,
            ) {
                TvManiacTheme {
                    TvManiacBackground(modifier = Modifier.height(height)) {
                        OnboardingScreen(state = state, onAction = actions::add)
                    }
                }
            }
        }
    }

    private fun startTransitionTo(next: OnboardingState) {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.autoAdvance = false
        state = next
        repeat(4) {
            composeTestRule.waitForIdle()
            composeTestRule.mainClock.advanceTimeByFrame()
        }
        composeTestRule.waitForIdle()
    }

    private fun tap(tag: String) {
        composeTestRule.onNodeWithTag(tag).performClick()
    }

    private fun screen() = composeTestRule.onNodeWithTag(OnboardingTestTags.SCREEN_TEST_TAG)

    private fun title() = composeTestRule.onNode(isHeading()).fetchSemanticsNode().boundsInRoot

    private fun stepDots() = composeTestRule.onNodeWithTag(OnboardingTestTags.STEP_DOTS_TEST_TAG)

    private fun themeOption(theme: Theme) =
        composeTestRule.onNodeWithTag(OnboardingTestTags.themeOption(theme.name))

    private fun centerOf(tag: String): Offset =
        composeTestRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center

    private fun leftOf(tag: String): Float =
        composeTestRule.onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.x

    private companion object {
        private const val HALF_SCREEN_WIDTH = 205f
        private const val POLICY_URL = "https://example.com/privacy"
    }
}
