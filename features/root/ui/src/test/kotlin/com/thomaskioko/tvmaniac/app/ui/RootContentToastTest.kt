package com.thomaskioko.tvmaniac.app.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.arkivanov.decompose.router.slot.ChildSlot
import com.thomaskioko.root.model.NotificationPermissionState
import com.thomaskioko.tvmaniac.presenter.root.model.ConnectivityBannerState
import com.thomaskioko.tvmaniac.presenter.root.model.ToastState
import org.junit.Assert.assertEquals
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
internal class RootContentToastTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should show each of two equal sync errors and then the next given no empty frame between them`() {
        val queue = ArrayDeque(
            listOf(
                ToastState(message = "Couldn't sync.", id = 1L),
                ToastState(message = "Couldn't sync.", id = 2L),
                ToastState(message = "Your Trakt sign-in has expired.", id = 3L),
            ),
        )
        var toastState by mutableStateOf(queue.first())
        val dismissedIds = mutableListOf<Long>()

        composeTestRule.setContent {
            Surface {
                RootContent(
                    screenContents = emptySet(),
                    sheetContents = emptySet(),
                    toastState = toastState,
                    syncIndicatorVisible = false,
                    notificationPermissionState = NotificationPermissionState(),
                    episodeSheetSlot = ChildSlot<Nothing, Nothing>(),
                    accountLimitBannerVisible = false,
                    connectivityBannerState = ConnectivityBannerState.Hidden,
                    onRationaleAccepted = {},
                    onRationaleDismissed = {},
                    onDismissToast = {
                        dismissedIds += queue.removeFirst().id!!
                        toastState = queue.firstOrNull() ?: ToastState()
                    },
                    onDismissAccountLimitBanner = {},
                    onDismissOfflineBanner = {},
                ) {
                    Box(modifier = Modifier.fillMaxSize())
                }
            }
        }

        composeTestRule.onNodeWithText("Couldn't sync.").assertIsDisplayed()
        composeTestRule.mainClock.advanceTimeBy(10_100L)
        composeTestRule.mainClock.advanceTimeBy(5_000L)

        assertEquals(listOf(1L), dismissedIds)
        composeTestRule.onNodeWithText("Couldn't sync.").assertIsDisplayed()

        composeTestRule.mainClock.advanceTimeBy(5_300L)

        assertEquals(listOf(1L, 2L), dismissedIds)
        composeTestRule.onNodeWithText("Your Trakt sign-in has expired.").assertIsDisplayed()
    }
}
