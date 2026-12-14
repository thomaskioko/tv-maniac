package com.thomaskioko.tvmaniac.benchmark.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.thomaskioko.tvmaniac.benchmark.TARGET_PACKAGE
import com.thomaskioko.tvmaniac.benchmark.changeAndRestoreHaptics
import com.thomaskioko.tvmaniac.benchmark.goBackToDiscoverFromMyShows
import com.thomaskioko.tvmaniac.benchmark.goBackToDiscoverFromProfile
import com.thomaskioko.tvmaniac.benchmark.goBackToDiscoverFromSearch
import com.thomaskioko.tvmaniac.benchmark.goBackToDiscoverFromShowDetails
import com.thomaskioko.tvmaniac.benchmark.goBackToDiscoverFromUpNext
import com.thomaskioko.tvmaniac.benchmark.openDiscoverShow
import com.thomaskioko.tvmaniac.benchmark.openMyShows
import com.thomaskioko.tvmaniac.benchmark.openProfile
import com.thomaskioko.tvmaniac.benchmark.openUpNext
import com.thomaskioko.tvmaniac.benchmark.recordEpisodeProgress
import com.thomaskioko.tvmaniac.benchmark.scrollDiscover
import com.thomaskioko.tvmaniac.benchmark.scrollMyShows
import com.thomaskioko.tvmaniac.benchmark.scrollSearchResults
import com.thomaskioko.tvmaniac.benchmark.scrollShowDetails
import com.thomaskioko.tvmaniac.benchmark.scrollUpNext
import com.thomaskioko.tvmaniac.benchmark.searchFor
import com.thomaskioko.tvmaniac.benchmark.startAndWaitForDiscover
import com.thomaskioko.tvmaniac.benchmark.waitForTag
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
import com.thomaskioko.tvmaniac.testtags.search.SearchTestTags
import com.thomaskioko.tvmaniac.testtags.startwatching.StartWatchingTestTags
import com.thomaskioko.tvmaniac.testtags.upnext.UpNextTestTags
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

private const val MAX_PROFILE_PASSES = 5
private const val BREAKING_BAD = 1396L
private const val BREAKING_BAD_PILOT = 73640L
private const val FIRST_UNSTARTED_SHOW = 900_001L
private const val FIRST_STARTED_SHOW = 900_019L

@RunWith(AndroidJUnit4::class)
internal class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Before
    fun seedLibrary() {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val result = device.executeShellCommand(
            "am broadcast --include-stopped-packages -n $TARGET_PACKAGE/$TARGET_PACKAGE.app.profile.SeedProfileLibrary",
        )
        check("library-ready" in result) { "Could not prepare the profile library: $result" }
    }

    @Test
    fun generateStartupProfile() = collect(includeInStartupProfile = true) {
        startAndWaitForDiscover()
    }

    @Test
    fun discover() = collect {
        startAndWaitForDiscover()
        waitForTag(DiscoverTestTags.FEATURED_PAGER_TEST_TAG)
        scrollDiscover()
    }

    @Test
    fun showDetails() = collect {
        startAndWaitForDiscover()
        val card = DiscoverTestTags.showCard(DiscoverTestTags.ROW_KEY_TRENDING, BREAKING_BAD)
        openDiscoverShow(Pattern.compile(Pattern.quote(card)))
        recordEpisodeProgress(season = 1, episodeId = BREAKING_BAD_PILOT)
        scrollShowDetails()
        goBackToDiscoverFromShowDetails()
    }

    @Test
    fun search() = collect {
        startAndWaitForDiscover()
        searchFor("Profile Show")
        waitForTag(SearchTestTags.resultItem(FIRST_UNSTARTED_SHOW))
        scrollSearchResults()
        goBackToDiscoverFromSearch()
    }

    @Test
    fun myShows() = collect {
        startAndWaitForDiscover()
        openMyShows()
        waitForTag(StartWatchingTestTags.showCard(FIRST_UNSTARTED_SHOW))
        scrollMyShows()
        goBackToDiscoverFromMyShows()
    }

    @Test
    fun upNext() = collect {
        startAndWaitForDiscover()
        openUpNext()
        waitForTag(UpNextTestTags.episodeRow(FIRST_STARTED_SHOW))
        scrollUpNext()
        goBackToDiscoverFromUpNext()
    }

    @Test
    fun profile() = collect {
        startAndWaitForDiscover()
        openProfile()
        changeAndRestoreHaptics()
        goBackToDiscoverFromProfile()
    }

    private fun collect(includeInStartupProfile: Boolean = false, journey: MacrobenchmarkScope.() -> Unit) = rule.collect(
        packageName = TARGET_PACKAGE,
        maxIterations = MAX_PROFILE_PASSES,
        includeInStartupProfile = includeInStartupProfile,
        filterPredicate = { rule ->
            "Lcom/thomaskioko/tvmaniac/app/profile/" !in rule &&
                "Lcom/thomaskioko/tvmaniac/testing/integration/" !in rule &&
                "Lio/ktor/client/engine/mock/" !in rule
        },
        profileBlock = journey,
    )
}
