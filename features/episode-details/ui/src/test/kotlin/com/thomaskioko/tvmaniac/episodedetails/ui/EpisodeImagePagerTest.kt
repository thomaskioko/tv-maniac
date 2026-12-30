package com.thomaskioko.tvmaniac.episodedetails.ui

import io.kotest.matchers.shouldBe
import org.junit.Test

class EpisodeImagePagerTest {

    @Test
    fun `should blur no image given spoilers are not hidden`() {
        isPageBlurred(hideSpoilers = false, pageId = 1, selectedEpisodeId = 2, isSelectedWatched = false) shouldBe false
    }

    @Test
    fun `should show the selected image given it is watched and spoilers are hidden`() {
        isPageBlurred(hideSpoilers = true, pageId = 2, selectedEpisodeId = 2, isSelectedWatched = true) shouldBe false
    }

    @Test
    fun `should blur the selected image given it is not watched and spoilers are hidden`() {
        isPageBlurred(hideSpoilers = true, pageId = 2, selectedEpisodeId = 2, isSelectedWatched = false) shouldBe true
    }

    @Test
    fun `should blur the image beside it given spoilers are hidden`() {
        isPageBlurred(hideSpoilers = true, pageId = 1, selectedEpisodeId = 2, isSelectedWatched = true) shouldBe true
    }
}
