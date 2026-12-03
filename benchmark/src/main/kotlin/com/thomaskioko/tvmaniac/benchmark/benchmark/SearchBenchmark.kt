package com.thomaskioko.tvmaniac.benchmark.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thomaskioko.tvmaniac.benchmark.DEFAULT_ITERATIONS
import com.thomaskioko.tvmaniac.benchmark.SEARCH_QUERY
import com.thomaskioko.tvmaniac.benchmark.TARGET_PACKAGE
import com.thomaskioko.tvmaniac.benchmark.goBackToDiscoverFromSearch
import com.thomaskioko.tvmaniac.benchmark.scrollSearchResults
import com.thomaskioko.tvmaniac.benchmark.searchFor
import com.thomaskioko.tvmaniac.benchmark.startAndWaitForDiscover
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
internal class SearchBenchmark {
    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun shouldMeasureSearchJourneyFramesGivenPartialCompilation() = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        iterations = DEFAULT_ITERATIONS,
        compilationMode = CompilationMode.Partial(),
        startupMode = StartupMode.WARM,
        setupBlock = {
            pressHome()
            startAndWaitForDiscover()
        },
    ) {
        searchFor(SEARCH_QUERY)
        scrollSearchResults()
        goBackToDiscoverFromSearch()
    }
}
