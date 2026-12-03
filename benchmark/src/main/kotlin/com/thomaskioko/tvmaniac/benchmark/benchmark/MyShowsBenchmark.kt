package com.thomaskioko.tvmaniac.benchmark.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thomaskioko.tvmaniac.benchmark.DEFAULT_ITERATIONS
import com.thomaskioko.tvmaniac.benchmark.FOLLOWED_SHOW_COUNT
import com.thomaskioko.tvmaniac.benchmark.FOLLOW_SETUP_LIMIT
import com.thomaskioko.tvmaniac.benchmark.SEARCH_QUERY
import com.thomaskioko.tvmaniac.benchmark.TARGET_PACKAGE
import com.thomaskioko.tvmaniac.benchmark.followShows
import com.thomaskioko.tvmaniac.benchmark.goBackToDiscoverFromMyShows
import com.thomaskioko.tvmaniac.benchmark.openMyShows
import com.thomaskioko.tvmaniac.benchmark.scrollMyShows
import com.thomaskioko.tvmaniac.benchmark.startAndWaitForDiscover
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
internal class MyShowsBenchmark {
    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    private var followSetupCount = 0

    @Test
    fun shouldMeasureMyShowsJourneyFramesGivenPartialCompilation() = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        iterations = DEFAULT_ITERATIONS,
        compilationMode = CompilationMode.Partial(),
        startupMode = StartupMode.WARM,
        setupBlock = {
            pressHome()
            startAndWaitForDiscover()
            if (followSetupCount < FOLLOW_SETUP_LIMIT) {
                followShows(query = SEARCH_QUERY, count = FOLLOWED_SHOW_COUNT)
                followSetupCount++
            }
        },
    ) {
        openMyShows()
        scrollMyShows()
        goBackToDiscoverFromMyShows()
    }
}
