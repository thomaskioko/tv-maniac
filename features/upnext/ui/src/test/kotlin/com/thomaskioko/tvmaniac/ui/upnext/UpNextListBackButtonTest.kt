package com.thomaskioko.tvmaniac.ui.upnext

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.cd_back
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextState
import com.thomaskioko.tvmaniac.testtags.upnext.UpNextTestTags
import kotlinx.collections.immutable.persistentListOf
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
class UpNextListBackButtonTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should label the back button given the full up next list`() {
        composeTestRule.setContent {
            TvManiacBackground {
                UpNextListScreen(
                    state = UpNextState(isLoading = false, episodes = persistentListOf()),
                    onAction = {},
                )
            }
        }

        composeTestRule.onNodeWithTag(UpNextTestTags.BACK_BUTTON_TEST_TAG)
            .assertContentDescriptionEquals(MR.strings.cd_back.resolve(composeTestRule.activity))
    }
}
