package com.thomaskioko.tvmaniac.benchmark.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thomaskioko.tvmaniac.benchmark.FOLLOWED_SHOW_COUNT
import com.thomaskioko.tvmaniac.benchmark.SEARCH_QUERY
import com.thomaskioko.tvmaniac.benchmark.TARGET_PACKAGE
import com.thomaskioko.tvmaniac.benchmark.followShows
import com.thomaskioko.tvmaniac.benchmark.goBackToDiscoverFromMyShows
import com.thomaskioko.tvmaniac.benchmark.goBackToDiscoverFromProfile
import com.thomaskioko.tvmaniac.benchmark.goBackToDiscoverFromSearch
import com.thomaskioko.tvmaniac.benchmark.goBackToDiscoverFromShowDetails
import com.thomaskioko.tvmaniac.benchmark.goBackToDiscoverFromUpNext
import com.thomaskioko.tvmaniac.benchmark.markFirstEpisodesWatched
import com.thomaskioko.tvmaniac.benchmark.openFirstShow
import com.thomaskioko.tvmaniac.benchmark.openMyShows
import com.thomaskioko.tvmaniac.benchmark.openProfile
import com.thomaskioko.tvmaniac.benchmark.openUpNext
import com.thomaskioko.tvmaniac.benchmark.scrollDiscover
import com.thomaskioko.tvmaniac.benchmark.scrollMyShows
import com.thomaskioko.tvmaniac.benchmark.scrollSearchResults
import com.thomaskioko.tvmaniac.benchmark.scrollShowDetails
import com.thomaskioko.tvmaniac.benchmark.scrollUpNext
import com.thomaskioko.tvmaniac.benchmark.searchFor
import com.thomaskioko.tvmaniac.benchmark.startAndWaitForDiscover
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val PROFILE_MARKED_SHOW_COUNT: Int = 3
private const val MAX_PROFILE_PASSES: Int = 5

@RunWith(AndroidJUnit4::class)
internal class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generateStartupProfile() = rule.collect(
        packageName = TARGET_PACKAGE,
        includeInStartupProfile = true,
        maxIterations = MAX_PROFILE_PASSES,
        profileBlock = {
            startAndWaitForDiscover()
        },
    )

    @Test
    fun generateBaselineProfile() = rule.collect(
        packageName = TARGET_PACKAGE,
        includeInStartupProfile = false,
        maxIterations = MAX_PROFILE_PASSES,
        profileBlock = {
            startAndWaitForDiscover()
            scrollDiscover()
            openFirstShow()
            scrollShowDetails()
            goBackToDiscoverFromShowDetails()
            searchFor(SEARCH_QUERY)
            scrollSearchResults()
            goBackToDiscoverFromSearch()
            followShows(query = SEARCH_QUERY, count = FOLLOWED_SHOW_COUNT)
            openMyShows()
            scrollMyShows()
            goBackToDiscoverFromMyShows()
            markFirstEpisodesWatched(query = SEARCH_QUERY, count = PROFILE_MARKED_SHOW_COUNT)
            openUpNext()
            scrollUpNext()
            goBackToDiscoverFromUpNext()
            openProfile()
            goBackToDiscoverFromProfile()
        },
    )
}
