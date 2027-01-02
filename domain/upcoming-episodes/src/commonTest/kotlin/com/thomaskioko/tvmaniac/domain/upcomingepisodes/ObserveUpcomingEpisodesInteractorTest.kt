package com.thomaskioko.tvmaniac.domain.upcomingepisodes

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.domain.upcomingepisodes.model.AiringPeriod
import com.thomaskioko.tvmaniac.domain.upcomingepisodes.model.NextAiringGroup
import com.thomaskioko.tvmaniac.episodes.api.model.TrackedShowEpisode
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.time.Instant

class ObserveUpcomingEpisodesInteractorTest {

    private val episodeRepository = FakeEpisodeRepository()
    private val dateTimeProvider = FakeDateTimeProvider(currentTime = Instant.parse("2027-01-02T12:00:00Z"))
    private val interactor = ObserveUpcomingEpisodesInteractor(episodeRepository, dateTimeProvider)

    @Test
    fun `should keep the day given only the day is known and the phone is west of UTC`() = runTest {
        dateTimeProvider.setTimeZone(TimeZone.of("America/Los_Angeles"))
        dateTimeProvider.setCurrentTime(Instant.parse("2027-01-05T04:00:00Z"))

        val show = groupsOf(episode(day = "2027-01-04")).single().shows.single()

        show.date shouldBe LocalDate(2027, 1, 4)
        show.daysLeft shouldBe 0
        show.airTime shouldBe null
    }

    @Test
    fun `should leave out an episode of yesterday given only the day is known and the phone is east of UTC`() = runTest {
        dateTimeProvider.setTimeZone(TimeZone.of("Asia/Tokyo"))
        dateTimeProvider.setCurrentTime(Instant.parse("2027-01-04T20:00:00Z"))

        groupsOf(episode(day = "2027-01-04")).shouldBeEmpty()
    }

    @Test
    fun `should use the day of the phone given the air time is known`() = runTest {
        dateTimeProvider.setTimeZone(TimeZone.of("America/Los_Angeles"))

        val show = groupsOf(episode(time = "2027-01-05T02:00:00Z")).single().shows.single()

        show.date shouldBe LocalDate(2027, 1, 4)
        show.daysLeft shouldBe 2
        show.airTime shouldBe Instant.parse("2027-01-05T02:00:00Z").toEpochMilliseconds()
    }

    @Test
    fun `should show the next episode given one aired earlier today`() = runTest {
        val show = groupsOf(
            episode(time = "2027-01-02T11:59:00Z", episodeNumber = 1),
            episode(time = "2027-01-09T11:59:00Z", episodeNumber = 2),
        ).single().shows.single()

        show.firstEpisodeNumber shouldBe 2
        show.daysLeft shouldBe 7
    }

    @Test
    fun `should join the episodes of the first day given a show has more on later days`() = runTest {
        val show = groupsOf(
            episode(day = "2027-01-14", episodeNumber = 3),
            episode(day = "2027-01-07", episodeNumber = 1),
            episode(day = "2027-01-07", episodeNumber = 2),
        ).single().shows.single()

        show.firstEpisodeNumber shouldBe 1
        show.lastEpisodeNumber shouldBe 2
        show.date shouldBe LocalDate(2027, 1, 7)
    }

    @Test
    fun `should not join the episodes of two seasons given they air on one day`() = runTest {
        val show = groupsOf(
            episode(day = "2027-01-07", seasonNumber = 1, episodeNumber = 10),
            episode(day = "2027-01-07", seasonNumber = 2, episodeNumber = 12),
        ).single().shows.single()

        show.seasonNumber shouldBe 1
        show.lastEpisodeNumber shouldBe 10
    }

    @Test
    fun `should group the shows by week and month given today is a Saturday`() = runTest {
        groupsOf(
            episode(showId = 7, day = "2028-01-03"),
            episode(showId = 6, day = "2027-02-01"),
            episode(showId = 5, day = "2027-01-11"),
            episode(showId = 4, day = "2027-01-10"),
            episode(showId = 3, day = "2027-01-04"),
            episode(showId = 2, day = "2027-01-03"),
            episode(showId = 1, day = "2027-01-02"),
        ).map { group -> group.period to group.shows.map { it.showId to it.daysLeft } } shouldBe listOf(
            AiringPeriod.ThisWeek to listOf(1L to 0, 2L to 1),
            AiringPeriod.NextWeek to listOf(3L to 2, 4L to 8),
            AiringPeriod.Month("2027-01") to listOf(5L to 9),
            AiringPeriod.Month("2027-02") to listOf(6L to 30),
            AiringPeriod.Month("2028-01") to listOf(7L to 366),
        )
    }

    @Test
    fun `should end this week on Sunday given today is a Monday`() = runTest {
        dateTimeProvider.setCurrentTime(Instant.parse("2027-01-04T12:00:00Z"))

        groupsOf(
            episode(showId = 1, day = "2027-01-10"),
            episode(showId = 2, day = "2027-01-11"),
            episode(showId = 3, day = "2027-01-18"),
        ).map { it.period } shouldBe listOf(AiringPeriod.ThisWeek, AiringPeriod.NextWeek, AiringPeriod.Month("2027-01"))
    }

    @Test
    fun `should order the shows of a day by time and then by name`() = runTest {
        groupsOf(
            episode(showId = 1, time = "2027-01-03T21:00:00Z"),
            episode(showId = 4, time = "2027-01-03T09:00:00Z"),
            episode(showId = 3, time = "2027-01-03T09:00:00Z"),
            episode(showId = 5, day = "2027-01-03"),
        ).single().shows.map { it.showId } shouldBe listOf(5L, 3L, 4L, 1L)
    }

    private suspend fun groupsOf(vararg episodes: TrackedShowEpisode): List<NextAiringGroup> {
        episodeRepository.setTrackedShowEpisodes(episodes.toList())
        interactor(Unit)
        lateinit var groups: List<NextAiringGroup>
        interactor.flow.test {
            groups = awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
        return groups
    }

    private fun episode(
        showId: Long = 1,
        seasonNumber: Long = 1,
        episodeNumber: Long = 1,
        day: String? = null,
        time: String? = null,
    ) = TrackedShowEpisode(
        showId = showId,
        showName = "Show $showId",
        showPoster = null,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        airDate = Instant.parse(time ?: "${day}T00:00:00Z").toEpochMilliseconds(),
        hasAirTime = time != null,
    )
}
