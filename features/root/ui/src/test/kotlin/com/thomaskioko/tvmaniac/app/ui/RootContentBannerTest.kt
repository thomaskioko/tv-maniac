package com.thomaskioko.tvmaniac.app.ui

import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.arkivanov.decompose.router.slot.ChildSlot
import com.thomaskioko.root.model.NotificationPermissionState
import com.thomaskioko.tvmaniac.presenter.root.model.ConnectivityBannerState
import com.thomaskioko.tvmaniac.presenter.root.model.ToastState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
internal class RootContentBannerTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var connectivityBannerState by mutableStateOf(ConnectivityBannerState.Hidden)
    private var accountLimitBannerVisible by mutableStateOf(false)

    @Test
    fun `should place the content below the banner given the phone is offline`() {
        showRootContent()
        assertEquals(0.dp, contentTop())

        connectivityBannerState = ConnectivityBannerState.Offline
        composeTestRule.waitForIdle()

        assertEquals(bannerBottom(), contentTop())
        assertTrue(contentTop() > 0.dp)
    }

    @Test
    fun `should place the content below the banner given the account limit banner shows`() {
        showRootContent()

        accountLimitBannerVisible = true
        composeTestRule.waitForIdle()

        assertEquals(bannerBottom(), contentTop())
        assertTrue(contentTop() > 0.dp)
    }

    @Test
    fun `should move the content back to the top given the banner is closed`() {
        connectivityBannerState = ConnectivityBannerState.Offline
        showRootContent()

        connectivityBannerState = ConnectivityBannerState.Hidden
        composeTestRule.waitForIdle()

        assertEquals(0.dp, contentTop())
    }

    @Test
    fun `should apply the status bar inset one time given the phone is offline`() {
        connectivityBannerState = ConnectivityBannerState.Offline
        showRootContent(statusBarHeight = 100)

        assertEquals(bannerBottom(), paddedContentTop())
    }

    @Test
    fun `should apply the status bar inset to the content given no banner shows`() {
        showRootContent(statusBarHeight = 100)

        assertEquals(with(composeTestRule.density) { 100.toDp() }, paddedContentTop())
    }

    private fun paddedContentTop() = composeTestRule.onNodeWithTag(PADDED_CONTENT_TAG).getUnclippedBoundsInRoot().top

    private fun contentTop() = composeTestRule.onNodeWithTag(CONTENT_TAG).getUnclippedBoundsInRoot().top

    private fun bannerBottom() = composeTestRule.onNodeWithTag("tvmaniac_banner").getUnclippedBoundsInRoot().bottom

    private fun showRootContent(statusBarHeight: Int = 0) {
        composeTestRule.setContent {
            RootContent(
                screenContents = emptySet(),
                sheetContents = emptySet(),
                toastState = ToastState(),
                syncIndicatorVisible = false,
                notificationPermissionState = NotificationPermissionState(),
                episodeSheetSlot = ChildSlot<Nothing, Nothing>(),
                accountLimitBannerVisible = accountLimitBannerVisible,
                connectivityBannerState = connectivityBannerState,
                onRationaleAccepted = {},
                onRationaleDismissed = {},
                onDismissToast = {},
                onDismissAccountLimitBanner = {},
                onDismissOfflineBanner = {},
            ) {
                Box(modifier = Modifier.fillMaxSize().testTag(CONTENT_TAG)) {
                    Box(modifier = Modifier.statusBarsPadding().fillMaxSize().testTag(PADDED_CONTENT_TAG))
                }
            }
        }
        composeTestRule.runOnIdle {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, statusBarHeight, 0, 0))
                .build()
            val composeView = composeTestRule.activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
            ViewCompat.dispatchApplyWindowInsets(composeView, insets)
        }
        composeTestRule.waitForIdle()
    }

    private companion object {
        private const val CONTENT_TAG = "content"
        private const val PADDED_CONTENT_TAG = "padded_content"
    }
}
