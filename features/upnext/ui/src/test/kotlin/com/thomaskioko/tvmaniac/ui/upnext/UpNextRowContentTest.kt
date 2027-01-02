package com.thomaskioko.tvmaniac.ui.upnext

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextState
import com.thomaskioko.tvmaniac.presentation.upnext.model.UpNextEpisodeUiModel
import com.thomaskioko.tvmaniac.testtags.upnext.UpNextTestTags
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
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
class UpNextRowContentTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should show every fact of the next episode given all are known`() {
        showScreen(started = episode.copy(isNewSeason = true))

        textsOf(STARTED_ID).shouldContainExactlyInAnyOrder("Show", "Show", "8", "S02E01", "1h", "New Season", "Episode", "2/10 · 6h left")
    }

    @Test
    fun `should leave out each fact that is not known`() {
        showScreen(started = episode.copy(episodeName = null, formattedRuntime = null, timeLeft = null, remainingEpisodes = 0, watchedCount = 10))

        textsOf(STARTED_ID).shouldContainExactlyInAnyOrder("Show", "Show", "S02E01", "10/10")
    }

    @Test
    fun `should leave out the progress given no regular episode has aired`() {
        showScreen(started = episode.copy(watchedCount = 0, totalCount = 0, remainingEpisodes = 0, timeLeft = null))

        textsOf(STARTED_ID).shouldContainExactlyInAnyOrder("Show", "Show", "S02E01", "1h", "Episode")
        progressBarsOf(STARTED_ID).shouldBeEmpty()
    }

    @Test
    fun `should show the progress bar only for a started show given neither has a watched episode`() {
        showScreen(started = episode.copy(watchedCount = 0))

        progressBarsOf(STARTED_ID).shouldHaveSize(1)
        progressBarsOf(UNSTARTED_ID).shouldBeEmpty()
    }

    private fun textsOf(showId: Long) = nodesOf(showId, SemanticsProperties.Text)
        .flatMap { node -> node.config[SemanticsProperties.Text].map { it.text } }

    private fun progressBarsOf(showId: Long) = nodesOf(showId, SemanticsProperties.ProgressBarRangeInfo)

    private fun nodesOf(showId: Long, key: SemanticsPropertyKey<*>) = composeTestRule
        .onAllNodes(SemanticsMatcher.keyIsDefined(key) and hasAnyAncestor(hasTestTag(UpNextTestTags.episodeRow(showId))), useUnmergedTree = true)
        .fetchSemanticsNodes(atLeastOneRootRequired = true)

    private fun showScreen(started: UpNextEpisodeUiModel) {
        composeTestRule.setContent {
            TvManiacTheme {
                UpNextScreen(
                    state = UpNextState(
                        isLoading = false,
                        episodes = persistentListOf(started),
                        startWatching = persistentListOf(episode.copy(showId = UNSTARTED_ID, watchedCount = 0)),
                    ),
                    onAction = {},
                )
            }
        }
    }

    private companion object {
        const val STARTED_ID = 1L
        const val UNSTARTED_ID = 2L
        val episode = UpNextEpisodeUiModel(
            showId = STARTED_ID,
            showName = "Show",
            imageUrl = null,
            showStatus = null,
            showYear = null,
            episodeId = 2L,
            episodeName = "Episode",
            seasonId = 3L,
            seasonNumber = 2,
            episodeNumber = 1,
            runtime = 60,
            overview = null,
            firstAired = null,
            seasonCount = 2,
            episodeCount = 10,
            watchedCount = 2,
            totalCount = 10,
            formattedEpisodeNumber = "S02E01",
            remainingEpisodes = 8,
            formattedRuntime = "1h",
            timeLeft = "6h left",
            contentDescription = "Show",
            menuItems = persistentListOf(),
        )
    }
}
