package com.thomaskioko.tvmaniac.tmdb.implementation

import com.thomaskioko.tvmaniac.tmdb.api.model.ShowImageResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.ShowImagesResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.logoFilePath
import com.thomaskioko.tvmaniac.tmdb.api.model.textlessPosterFilePath
import io.kotest.matchers.shouldBe
import kotlin.test.Test

internal class ShowImagesResponseTest {

    @Test
    fun `should pick the highest rated English logo given logos in English and with no language`() {
        val images = ShowImagesResponse(
            logos = listOf(
                image("/no-language.png", language = null, rating = 9.0),
                image("/english-low.png", language = "en", rating = 4.0),
                image("/english-high.png", language = "en", rating = 6.0),
            ),
        )

        images.logoFilePath() shouldBe "/english-high.png"
    }

    @Test
    fun `should pick the highest rated logo with no language given no English logo`() {
        val images = ShowImagesResponse(
            logos = listOf(
                image("/german.png", language = "de", rating = 9.0),
                image("/no-language-low.png", language = null, rating = 2.0),
                image("/no-language-high.png", language = null, rating = 3.0),
            ),
        )

        images.logoFilePath() shouldBe "/no-language-high.png"
    }

    @Test
    fun `should pick the first image given two images with the same rating`() {
        val images = ShowImagesResponse(
            logos = listOf(
                image("/first-logo.png", language = "en", rating = 5.0),
                image("/second-logo.png", language = "en", rating = 5.0),
            ),
            posters = listOf(
                image("/first-poster.jpg", language = null, rating = 5.0),
                image("/second-poster.jpg", language = null, rating = 5.0),
            ),
        )

        images.logoFilePath() shouldBe "/first-logo.png"
        images.textlessPosterFilePath() shouldBe "/first-poster.jpg"
    }

    @Test
    fun `should ask for a PNG given an SVG logo`() {
        val images = ShowImagesResponse(logos = listOf(image("/logo.svg", language = "en")))

        images.logoFilePath() shouldBe "/logo.png"
    }

    @Test
    fun `should pick the highest rated poster with no language given posters with text`() {
        val images = ShowImagesResponse(
            posters = listOf(
                image("/english.jpg", language = "en", rating = 9.0),
                image("/textless-low.jpg", language = null, rating = 4.0),
                image("/textless-high.jpg", language = null, rating = 6.0),
            ),
        )

        images.textlessPosterFilePath() shouldBe "/textless-high.jpg"
    }

    @Test
    fun `should pick no image given no logo and no textless poster`() {
        val images = ShowImagesResponse(
            logos = listOf(image("/german.png", language = "de")),
            posters = listOf(image("/english.jpg", language = "en")),
        )

        images.logoFilePath() shouldBe null
        images.textlessPosterFilePath() shouldBe null
    }

    private fun image(filePath: String, language: String?, rating: Double = 5.0) =
        ShowImageResponse(filePath = filePath, language = language, voteAverage = rating)
}
