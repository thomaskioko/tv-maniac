package com.thomaskioko.tvmaniac.benchmark.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thomaskioko.tvmaniac.benchmark.SEARCH_QUERY
import com.thomaskioko.tvmaniac.benchmark.TARGET_PACKAGE
import com.thomaskioko.tvmaniac.benchmark.goBackToDiscoverFromSearch
import com.thomaskioko.tvmaniac.benchmark.goBackToDiscoverFromShowDetails
import com.thomaskioko.tvmaniac.benchmark.openFirstShow
import com.thomaskioko.tvmaniac.benchmark.scrollDiscover
import com.thomaskioko.tvmaniac.benchmark.scrollSearchResults
import com.thomaskioko.tvmaniac.benchmark.scrollShowDetails
import com.thomaskioko.tvmaniac.benchmark.searchFor
import com.thomaskioko.tvmaniac.benchmark.startAndWaitForDiscover
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
internal class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generateBaselineProfile() = rule.collect(
        packageName = TARGET_PACKAGE,
        includeInStartupProfile = true,
        profileBlock = {
            startAndWaitForDiscover()
            scrollDiscover()
            openFirstShow()
            scrollShowDetails()
            goBackToDiscoverFromShowDetails()
            searchFor(SEARCH_QUERY)
            scrollSearchResults()
            goBackToDiscoverFromSearch()
        },
    )
}
