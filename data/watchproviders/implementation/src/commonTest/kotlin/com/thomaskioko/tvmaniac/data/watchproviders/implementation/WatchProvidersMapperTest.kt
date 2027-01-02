package com.thomaskioko.tvmaniac.data.watchproviders.implementation

import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.Watch_providers
import com.thomaskioko.tvmaniac.tmdb.api.model.CountryWatchProviders
import com.thomaskioko.tvmaniac.tmdb.api.model.WatchProviderEntry
import com.thomaskioko.tvmaniac.tmdb.api.model.WatchProvidersResult
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.Json
import kotlin.test.Test

internal class WatchProvidersMapperTest {

    private val mapper = WatchProvidersMapper(formatterUtil = PassThroughFormatterUtil())

    @Test
    fun `should collapse duplicate brands with distinct provider ids`() {
        val us = CountryWatchProviders(
            flatrate = listOf(
                WatchProviderEntry(providerId = 1, providerName = "MGM+", logoPath = "/mgm.png"),
                WatchProviderEntry(providerId = 2, providerName = "MGM+", logoPath = "/mgm-2.png"),
                WatchProviderEntry(providerId = 3, providerName = "MGM+", logoPath = "/mgm-3.png"),
            ),
        )

        val rows = mapToRows(us)

        rows.map { it.name } shouldContainExactly listOf("MGM+")
        rows.single().id.id shouldBe 1L
    }

    @Test
    fun `should treat whitespace and case differences as the same brand`() {
        val us = CountryWatchProviders(
            flatrate = listOf(
                WatchProviderEntry(providerId = 1, providerName = "MGM+", logoPath = "/a.png"),
                WatchProviderEntry(providerId = 2, providerName = "mgm+ ", logoPath = "/b.png"),
                WatchProviderEntry(providerId = 3, providerName = " MGM+", logoPath = "/c.png"),
            ),
        )

        val rows = mapToRows(us)

        rows shouldHaveSize 1
        rows.single().id.id shouldBe 1L
    }

    @Test
    fun `should treat plus suffix and Plus word as the same brand`() {
        val us = CountryWatchProviders(
            flatrate = listOf(
                WatchProviderEntry(providerId = 1, providerName = "MGM+", logoPath = "/a.png"),
                WatchProviderEntry(providerId = 2, providerName = "MGM Plus", logoPath = "/b.png"),
            ),
        )

        val rows = mapToRows(us)

        rows shouldHaveSize 1
        rows.single().name shouldBe "MGM+"
    }

    @Test
    fun `should collapse MGM channel and tier variants under canonical MGM Plus`() {
        val us = CountryWatchProviders(
            flatrate = listOf(
                WatchProviderEntry(providerId = 257, providerName = "fuboTV", logoPath = "/fubo.png"),
                WatchProviderEntry(providerId = 583, providerName = "MGM+ Amazon Channel", logoPath = "/mgm-amazon.png"),
                WatchProviderEntry(providerId = 636, providerName = "MGM Plus Roku Premium Channel", logoPath = "/mgm-roku.png"),
                WatchProviderEntry(providerId = 34, providerName = "MGM Plus", logoPath = "/mgm.png"),
                WatchProviderEntry(providerId = 2383, providerName = "Philo", logoPath = "/philo.png"),
                WatchProviderEntry(providerId = 486, providerName = "Spectrum On Demand", logoPath = "/spectrum.png"),
            ),
        )

        val rows = mapToRows(us)

        rows.map { it.name } shouldContainExactly listOf(
            "fuboTV",
            "MGM Plus",
            "Philo",
            "Spectrum On Demand",
        )
        rows.single { it.name == "MGM Plus" }.id.id shouldBe 34L
    }

    @Test
    fun `should collapse Amazon Prime Video tier variant under canonical brand`() {
        val us = CountryWatchProviders(
            flatrate = listOf(
                WatchProviderEntry(
                    providerId = 9,
                    providerName = "Amazon Prime Video",
                    logoPath = "/pvske1MyAoymrs5bguRfVqYiM9a.jpg",
                ),
                WatchProviderEntry(
                    providerId = 2100,
                    providerName = "Amazon Prime Video with Ads",
                    logoPath = "/8aBqoNeGGr0oSA85iopgNZUOTOc.jpg",
                ),
            ),
        )

        val rows = mapToRows(us)

        rows shouldHaveSize 1
        rows.single().name shouldBe "Amazon Prime Video"
        rows.single().id.id shouldBe 9L
    }

    @Test
    fun `should collapse any with-suffix tier variant under canonical brand`() {
        val us = CountryWatchProviders(
            flatrate = listOf(
                WatchProviderEntry(providerId = 15, providerName = "Hulu", logoPath = "/hulu.png"),
                WatchProviderEntry(providerId = 453, providerName = "Hulu with Live TV", logoPath = "/hulu-live.png"),
                WatchProviderEntry(providerId = 531, providerName = "Paramount Plus", logoPath = "/paramount.png"),
                WatchProviderEntry(
                    providerId = 1853,
                    providerName = "Paramount Plus with Showtime",
                    logoPath = "/paramount-showtime.png",
                ),
            ),
        )

        val rows = mapToRows(us)

        rows.map { it.name } shouldContainExactly listOf("Hulu", "Paramount Plus")
    }

    @Test
    fun `should keep distinct brands even when they share a leading word`() {
        val us = CountryWatchProviders(
            flatrate = listOf(
                WatchProviderEntry(providerId = 1, providerName = "Paramount Plus", logoPath = "/pp.png"),
                WatchProviderEntry(providerId = 2, providerName = "Paramount Network", logoPath = "/pn.png"),
                WatchProviderEntry(providerId = 3, providerName = "Disney Plus", logoPath = "/dp.png"),
                WatchProviderEntry(providerId = 4, providerName = "Discovery Plus", logoPath = "/disc.png"),
            ),
        )

        val rows = mapToRows(us)

        rows.map { it.name } shouldContainExactly listOf(
            "Paramount Plus",
            "Paramount Network",
            "Disney Plus",
            "Discovery Plus",
        )
    }

    @Test
    fun `should keep canonical even when variants appear before it in payload`() {
        val us = CountryWatchProviders(
            flatrate = listOf(
                WatchProviderEntry(providerId = 583, providerName = "MGM+ Amazon Channel", logoPath = "/v1.png"),
                WatchProviderEntry(providerId = 636, providerName = "MGM Plus Roku Premium Channel", logoPath = "/v2.png"),
                WatchProviderEntry(providerId = 34, providerName = "MGM Plus", logoPath = "/canonical.png"),
            ),
        )

        val rows = mapToRows(us)

        rows shouldHaveSize 1
        rows.single().name shouldBe "MGM Plus"
        rows.single().id.id shouldBe 34L
    }

    @Test
    fun `should keep variant when canonical brand is absent from payload`() {
        val us = CountryWatchProviders(
            flatrate = listOf(
                WatchProviderEntry(providerId = 583, providerName = "MGM+ Amazon Channel", logoPath = "/v1.png"),
                WatchProviderEntry(providerId = 636, providerName = "MGM Plus Roku Premium Channel", logoPath = "/v2.png"),
            ),
        )

        val rows = mapToRows(us)

        rows.map { it.name } shouldContainExactly listOf(
            "MGM+ Amazon Channel",
            "MGM Plus Roku Premium Channel",
        )
    }

    @Test
    fun `should keep distinct brands and dedupe only duplicates`() {
        val us = CountryWatchProviders(
            flatrate = listOf(
                WatchProviderEntry(providerId = 100, providerName = "Netflix", logoPath = "/netflix.png"),
                WatchProviderEntry(providerId = 200, providerName = "MGM+", logoPath = "/mgm.png"),
                WatchProviderEntry(providerId = 201, providerName = "MGM+ Amazon Channel", logoPath = "/mgm-amazon.png"),
                WatchProviderEntry(providerId = 202, providerName = "MGM Plus Roku Premium Channel", logoPath = "/mgm-roku.png"),
                WatchProviderEntry(providerId = 300, providerName = "Disney+", logoPath = "/disney.png"),
                WatchProviderEntry(providerId = 301, providerName = "Disney+", logoPath = "/disney-dup.png"),
            ),
        )

        val rows = mapToRows(us)

        rows.map { it.name } shouldContainExactly listOf("Netflix", "MGM+", "Disney+")
    }

    @Test
    fun `should give no rows given the country has no offers`() {
        val rows = mapToRows(CountryWatchProviders())

        rows.shouldBeEmpty()
    }

    @Test
    fun `should stamp every row with tmdb id and show id`() {
        val us = CountryWatchProviders(
            flatrate = listOf(
                WatchProviderEntry(providerId = 1, providerName = "Netflix", logoPath = "/a.png"),
                WatchProviderEntry(providerId = 2, providerName = "Disney+", logoPath = "/b.png"),
            ),
        )

        val rows = mapToRows(us)

        rows.forEach { row ->
            row.tmdb_id.id shouldBe TMDB_ID
            row.show_id shouldBe SHOW_ID
            row.country shouldBe "US"
        }
    }

    @Test
    fun `should order the services by offer type given stream free and with ads`() {
        val us = CountryWatchProviders(
            ads = listOf(entry(3, "Tubi TV")),
            free = listOf(entry(2, "Pluto TV")),
            flatrate = listOf(entry(1, "Netflix")),
        )

        val rows = mapToRows(us)

        rows.map { Triple(it.name, it.offer_types, it.display_order) } shouldContainExactly listOf(
            Triple("Netflix", "STREAM", 0L),
            Triple("Pluto TV", "FREE", 1L),
            Triple("Tubi TV", "ADS", 2L),
        )
    }

    @Test
    fun `should give one row at the place of free given a service that is free and with ads`() {
        val us = CountryWatchProviders(
            free = listOf(entry(10, "Kanopy"), entry(300, "Pluto TV", logoPath = "/free.png")),
            ads = listOf(entry(300, "Pluto TV", logoPath = "/ads.png"), entry(73, "Tubi TV")),
        )

        val rows = mapToRows(us)

        rows.map { it.name to it.offer_types } shouldContainExactly listOf(
            "Kanopy" to "FREE",
            "Pluto TV" to "FREE,ADS",
            "Tubi TV" to "ADS",
        )
        rows.single { it.name == "Pluto TV" }.logo_path shouldBe "/free.png"
    }

    @Test
    fun `should give one row given two offer types name the service with and without a plus sign`() {
        val us = CountryWatchProviders(
            flatrate = listOf(entry(34, "MGM+")),
            ads = listOf(entry(99, "MGM Plus")),
        )

        val row = mapToRows(us).single()

        row.id.id shouldBe 34L
        row.name shouldBe "MGM+"
        row.offer_types shouldBe "STREAM,ADS"
    }

    @Test
    fun `should give one row given two offer types share a provider id`() {
        val us = CountryWatchProviders(
            free = listOf(entry(300, "Pluto TV")),
            ads = listOf(entry(300, "Pluto TV Channels")),
        )

        val row = mapToRows(us).single()

        row.name shouldBe "Pluto TV"
        row.offer_types shouldBe "FREE,ADS"
    }

    @Test
    fun `should give one row given the free offer has the name of one service and the id of another`() {
        val us = CountryWatchProviders(
            flatrate = listOf(entry(34, "MGM+")),
            free = listOf(entry(99, "MGM Plus")),
            ads = listOf(entry(99, "MGM Channel")),
        )

        val row = mapToRows(us).single()

        row.id.id shouldBe 34L
        row.name shouldBe "MGM+"
        row.offer_types shouldBe "STREAM,FREE,ADS"
    }

    @Test
    fun `should keep two rows given Apple TV is free and Apple TV Plus streams`() {
        val us = CountryWatchProviders(
            flatrate = listOf(entry(350, "Apple TV+")),
            free = listOf(entry(2, "Apple TV")),
        )

        val rows = mapToRows(us)

        rows.map { it.name to it.offer_types } shouldContainExactly listOf(
            "Apple TV+" to "STREAM",
            "Apple TV" to "FREE",
        )
    }

    @Test
    fun `should give one row given the MGM Plus variants are free`() {
        val us = CountryWatchProviders(
            free = listOf(entry(583, "MGM Plus Amazon Channel"), entry(34, "MGM Plus")),
        )

        val row = mapToRows(us).single()

        row.id.id shouldBe 34L
        row.offer_types shouldBe "FREE"
    }

    @Test
    fun `should give no rows given the response has no US`() {
        val germany = CountryWatchProviders(flatrate = listOf(entry(1, "Netflix")))

        val rows = mapToRows(results = mapOf("DE" to germany))

        rows.shouldBeEmpty()
    }

    @Test
    fun `should take nothing from rent and buy given a reply that has them`() {
        val reply = Json { ignoreUnknownKeys = true }.decodeFromString<WatchProvidersResult>(REPLY_WITH_RENT_AND_BUY)

        val rows = mapToRows(reply.results)

        rows.map { it.name to it.offer_types } shouldContainExactly listOf("Netflix" to "STREAM")
    }

    private fun entry(providerId: Int, providerName: String, logoPath: String? = null): WatchProviderEntry =
        WatchProviderEntry(providerId = providerId, providerName = providerName, logoPath = logoPath)

    private fun mapToRows(us: CountryWatchProviders): List<Watch_providers> =
        mapToRows(results = mapOf("US" to us))

    private fun mapToRows(results: Map<String, CountryWatchProviders>): List<Watch_providers> =
        mapper.mapToRows(results = results, country = "US", tmdbId = TMDB_ID, showId = SHOW_ID)

    private companion object {
        private const val TMDB_ID = 1396L
        private val SHOW_ID: Id<ShowId> = Id(42L)
        private const val REPLY_WITH_RENT_AND_BUY = """
            {
              "id": 1396,
              "results": {
                "US": {
                  "link": "https://www.themoviedb.org/tv/1396/watch?locale=US",
                  "flatrate": [
                    { "logo_path": "/netflix.jpg", "provider_id": 8, "provider_name": "Netflix", "display_priority": 0 }
                  ],
                  "rent": [
                    { "logo_path": "/store.jpg", "provider_id": 2, "provider_name": "Apple TV Store", "display_priority": 4 }
                  ],
                  "buy": [
                    { "logo_path": "/store.jpg", "provider_id": 2, "provider_name": "Apple TV Store", "display_priority": 4 },
                    { "logo_path": "/netflix.jpg", "provider_id": 8, "provider_name": "Netflix", "display_priority": 0 }
                  ]
                }
              }
            }
        """
    }
}

private class PassThroughFormatterUtil : FormatterUtil {
    override fun formatTmdbPosterPath(imageUrl: String): String = imageUrl
    override fun formatDouble(number: Double?, scale: Int): Double = number ?: 0.0
    override fun formatDuration(number: Int): String = ""
    override fun formatCompactNumber(number: Long): String = ""
    override fun formatDateTime(epochMillis: Long, pattern: String, timeZone: TimeZone): String = ""
    override fun formatLocalizedDate(epochMillis: Long, skeleton: String, languageTag: String): String = ""
}
