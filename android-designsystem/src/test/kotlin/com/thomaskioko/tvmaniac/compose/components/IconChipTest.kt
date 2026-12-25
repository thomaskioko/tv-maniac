package com.thomaskioko.tvmaniac.compose.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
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
internal class IconChipTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should move the selection given the other chip is tapped`() {
        var selected by mutableStateOf("Cast")
        composeTestRule.setContent {
            TvManiacTheme {
                Row {
                    IconChip(icon = Icons.Filled.People, text = "Cast", selected = selected == "Cast", onClick = { selected = "Cast" })
                    IconChip(icon = Icons.Filled.Videocam, text = "Crew", selected = selected == "Crew", onClick = { selected = "Crew" })
                }
            }
        }
        composeTestRule.onNodeWithText("Cast").assertIsSelected()

        composeTestRule.onNodeWithText("Crew").performClick()

        composeTestRule.onNodeWithText("Crew").assertIsSelected()
        composeTestRule.onNodeWithText("Cast").assertIsNotSelected()
    }
}
