package com.thomaskioko.tvmaniac.domain.episode

import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class WatchedLabelTest {

    private val localizer = FakeLocalizer()

    @Test
    fun `should name the episode in the watched label given it has a name`() {
        localizer.watchedLabel(episodeCode = "S01E02", episodeName = "Pilot") shouldBe "Watched S01E02 · Pilot"
    }

    @Test
    fun `should leave the name out of the watched label given the episode has none`() {
        localizer.watchedLabel(episodeCode = "S01E02", episodeName = null) shouldBe "Watched S01E02"
        localizer.watchedLabel(episodeCode = "S01E02", episodeName = " ") shouldBe "Watched S01E02"
    }
}
