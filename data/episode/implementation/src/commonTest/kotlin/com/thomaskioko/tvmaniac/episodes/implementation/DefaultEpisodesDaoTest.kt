package com.thomaskioko.tvmaniac.episodes.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Episode
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.episodes.api.EpisodesDao
import com.thomaskioko.tvmaniac.episodes.api.model.TrackedShowEpisode
import com.thomaskioko.tvmaniac.episodes.implementation.dao.DefaultEpisodesDao
import com.thomaskioko.tvmaniac.episodes.implementation.dao.DefaultWatchedEpisodeDao
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours

private fun LocalDate.toEpochMillis(): Long =
    atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultEpisodesDaoTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val dateTimeProvider = FakeDateTimeProvider()
    private lateinit var episodesDao: EpisodesDao
    private val showIdByTraktId = mutableMapOf<Long, Id<ShowId>>()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        episodesDao = DefaultEpisodesDao(database, showIdResolver, dispatchers, dateTimeProvider)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should return upcoming episodes given they air within the time window`() = runTest {
        val now = LocalDate(2025, 4, 1).toEpochMillis()
        dateTimeProvider.setCurrentTimeMillis(now)

        val todayAirTime = now + 2.hours.inWholeMilliseconds
        val tomorrowAirTime = now + 25.hours.inWholeMilliseconds

        insertShow(id = 1L, name = "Show A")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 1L)
        insertEpisode(episodeId = 100L, seasonId = 10L, showId = 1L, episodeNumber = 1L, title = "Today Ep", firstAired = todayAirTime)
        insertEpisode(episodeId = 101L, seasonId = 10L, showId = 1L, episodeNumber = 2L, title = "Tomorrow Ep", firstAired = tomorrowAirTime)
        followShow(showId = 1L)

        val result = episodesDao.getUpcomingEpisodesFromFollowedShows(limit = 24.hours)

        result shouldHaveSize 1
        result[0].episode_id.id shouldBe 100L
        result[0].title shouldBe "Today Ep"
    }

    @Test
    fun `should return multiple episodes given they air on the same day`() = runTest {
        val now = LocalDate(2025, 4, 1).toEpochMillis()
        dateTimeProvider.setCurrentTimeMillis(now)

        val ep1AirTime = now + 2.hours.inWholeMilliseconds
        val ep2AirTime = now + 3.hours.inWholeMilliseconds

        insertShow(id = 1L, name = "Binge Show")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 1L)
        insertEpisode(episodeId = 100L, seasonId = 10L, showId = 1L, episodeNumber = 1L, title = "Ep 1", firstAired = ep1AirTime)
        insertEpisode(episodeId = 101L, seasonId = 10L, showId = 1L, episodeNumber = 2L, title = "Ep 2", firstAired = ep2AirTime)
        followShow(showId = 1L)

        val result = episodesDao.getUpcomingEpisodesFromFollowedShows(limit = 24.hours)

        result shouldHaveSize 2
        result[0].episode_id.id shouldBe 100L
        result[1].episode_id.id shouldBe 101L
    }

    @Test
    fun `should exclude episodes given first_aired is null`() = runTest {
        val now = LocalDate(2025, 4, 1).toEpochMillis()
        dateTimeProvider.setCurrentTimeMillis(now)

        val todayAirTime = now + 2.hours.inWholeMilliseconds

        insertShow(id = 1L, name = "Show A")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 1L)
        insertEpisode(episodeId = 100L, seasonId = 10L, showId = 1L, episodeNumber = 1L, title = "Aired Ep", firstAired = todayAirTime)
        insertEpisode(episodeId = 101L, seasonId = 10L, showId = 1L, episodeNumber = 2L, title = "TBA Ep", firstAired = null)
        followShow(showId = 1L)

        val result = episodesDao.getUpcomingEpisodesFromFollowedShows(limit = 24.hours)

        result shouldHaveSize 1
        result[0].episode_id.id shouldBe 100L
    }

    @Test
    fun `should exclude watched episodes from upcoming results`() = runTest {
        val now = LocalDate(2025, 4, 1).toEpochMillis()
        dateTimeProvider.setCurrentTimeMillis(now)

        val ep1AirTime = now + 2.hours.inWholeMilliseconds
        val ep2AirTime = now + 3.hours.inWholeMilliseconds

        insertShow(id = 1L, name = "Show A")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 1L)
        insertEpisode(episodeId = 100L, seasonId = 10L, showId = 1L, episodeNumber = 1L, title = "Watched Ep", firstAired = ep1AirTime)
        insertEpisode(episodeId = 101L, seasonId = 10L, showId = 1L, episodeNumber = 2L, title = "Unwatched Ep", firstAired = ep2AirTime)
        followShow(showId = 1L)
        markEpisodeWatched(showId = 1L, episodeId = 100L, seasonNumber = 1L, episodeNumber = 1L)

        val result = episodesDao.getUpcomingEpisodesFromFollowedShows(limit = 24.hours)

        result shouldHaveSize 1
        result[0].episode_id.id shouldBe 101L
    }

    @Test
    fun `should only return episodes from followed shows`() = runTest {
        val now = LocalDate(2025, 4, 1).toEpochMillis()
        dateTimeProvider.setCurrentTimeMillis(now)

        val airTime = now + 2.hours.inWholeMilliseconds

        insertShow(id = 1L, name = "Followed Show")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 1L)
        insertEpisode(episodeId = 100L, seasonId = 10L, showId = 1L, episodeNumber = 1L, title = "Followed Ep", firstAired = airTime)

        insertShow(id = 2L, name = "Unfollowed Show")
        insertSeason(seasonId = 20L, showId = 2L, seasonNumber = 1L)
        insertEpisode(episodeId = 200L, seasonId = 20L, showId = 2L, episodeNumber = 1L, title = "Unfollowed Ep", firstAired = airTime)

        followShow(showId = 1L)

        val result = episodesDao.getUpcomingEpisodesFromFollowedShows(limit = 24.hours)

        result shouldHaveSize 1
        result[0].show_name shouldBe "Followed Show"
    }

    @Test
    fun `should return no upcoming episodes given the show is unfollowed and waits for removal`() = runTest {
        val now = LocalDate(2025, 4, 1).toEpochMillis()
        dateTimeProvider.setCurrentTimeMillis(now)

        insertShow(id = 1L, name = "Unfollowed Show")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 1L)
        insertEpisode(
            episodeId = 100L,
            seasonId = 10L,
            showId = 1L,
            episodeNumber = 1L,
            title = "Unfollowed Ep",
            firstAired = now + 2.hours.inWholeMilliseconds,
        )
        followShow(showId = 1L, pendingAction = "DELETE")

        episodesDao.getUpcomingEpisodesFromFollowedShows(limit = 24.hours).shouldBeEmpty()
    }

    @Test
    fun `should exclude specials from upcoming episodes`() = runTest {
        val now = LocalDate(2025, 4, 1).toEpochMillis()
        dateTimeProvider.setCurrentTimeMillis(now)

        val airTime = now + 2.hours.inWholeMilliseconds

        insertShow(id = 1L, name = "Show A")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 0L, title = "Specials")
        insertEpisode(episodeId = 100L, seasonId = 10L, showId = 1L, episodeNumber = 1L, title = "Special", firstAired = airTime)
        insertSeason(seasonId = 11L, showId = 1L, seasonNumber = 1L)
        insertEpisode(episodeId = 101L, seasonId = 11L, showId = 1L, episodeNumber = 1L, title = "Regular Ep", firstAired = airTime)
        followShow(showId = 1L)

        val result = episodesDao.getUpcomingEpisodesFromFollowedShows(limit = 24.hours)

        result shouldHaveSize 1
        result[0].title shouldBe "Regular Ep"
    }

    @Test
    fun `should return empty list given no upcoming episodes in window`() = runTest {
        val now = LocalDate(2025, 4, 1).toEpochMillis()
        dateTimeProvider.setCurrentTimeMillis(now)

        val pastAirTime = now - 2.hours.inWholeMilliseconds

        insertShow(id = 1L, name = "Show A")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 1L)
        insertEpisode(episodeId = 100L, seasonId = 10L, showId = 1L, episodeNumber = 1L, title = "Past Ep", firstAired = pastAirTime)
        followShow(showId = 1L)

        val result = episodesDao.getUpcomingEpisodesFromFollowedShows(limit = 24.hours)

        result.shouldBeEmpty()
    }

    @Test
    fun `should update first_aired given updateFirstAired is called`() = runTest {
        val now = LocalDate(2025, 4, 1).toEpochMillis()
        dateTimeProvider.setCurrentTimeMillis(now)

        insertShow(id = 1L, name = "Show A")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 1L)
        insertEpisode(episodeId = 100L, seasonId = 10L, showId = 1L, episodeNumber = 1L, title = "Ep 1", firstAired = null)
        followShow(showId = 1L)

        val beforeUpdate = episodesDao.getUpcomingEpisodesFromFollowedShows(limit = 24.hours)
        beforeUpdate.shouldBeEmpty()

        val newAirTime = now + 2.hours.inWholeMilliseconds
        episodesDao.updateFirstAired(showId = 1L, seasonNumber = 1L, episodeNumber = 1L, firstAired = newAirTime)

        val afterUpdate = episodesDao.getUpcomingEpisodesFromFollowedShows(limit = 24.hours)
        afterUpdate shouldHaveSize 1
        afterUpdate[0].first_aired shouldBe newAirTime
    }

    @Test
    fun `should observe upcoming episodes reactively`() = runTest {
        val now = LocalDate(2025, 4, 1).toEpochMillis()
        dateTimeProvider.setCurrentTimeMillis(now)

        insertShow(id = 1L, name = "Show A")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 1L)
        followShow(showId = 1L)

        episodesDao.observeUpcomingEpisodesFromFollowedShows(limit = 24.hours).test {
            awaitItem().shouldBeEmpty()

            val airTime = now + 2.hours.inWholeMilliseconds
            insertEpisode(episodeId = 100L, seasonId = 10L, showId = 1L, episodeNumber = 1L, title = "New Ep", firstAired = airTime)

            val updated = awaitItem()
            updated shouldHaveSize 1
            updated[0].title shouldBe "New Ep"

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should include an episode that comes within the limit while the list is open given the database changes`() = runTest {
        val now = LocalDate(2025, 4, 1).toEpochMillis()
        dateTimeProvider.setCurrentTimeMillis(now)
        insertShow(id = 1L, name = "Show A")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 1L)
        val airTime = now + 30.hours.inWholeMilliseconds
        insertEpisode(episodeId = 100L, seasonId = 10L, showId = 1L, episodeNumber = 1L, title = "Soon", firstAired = airTime)
        followShow(showId = 1L)

        episodesDao.observeUpcomingEpisodesFromFollowedShows(limit = 24.hours).test {
            awaitItem().shouldBeEmpty()

            dateTimeProvider.setCurrentTimeMillis(now + 10.hours.inWholeMilliseconds)
            insertShow(id = 2L, name = "Show B")

            awaitItem().single().title shouldBe "Soon"
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should return episode given getEpisodeByShowSeasonEpisodeNumber`() = runTest {
        insertShow(id = 1L, name = "Show A")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 1L)
        insertEpisode(episodeId = 100L, seasonId = 10L, showId = 1L, episodeNumber = 3L, title = "Target Ep")

        val result = episodesDao.getEpisodeByShowSeasonEpisodeNumber(
            showId = 1L,
            seasonNumber = 1L,
            episodeNumber = 3L,
        )

        result.shouldNotBeNull()
        result.title shouldBe "Target Ep"
    }

    @Test
    fun `should return null given episode does not exist`() = runTest {
        insertShow(id = 1L, name = "Show A")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 1L)

        val result = episodesDao.getEpisodeByShowSeasonEpisodeNumber(
            showId = 1L,
            seasonNumber = 1L,
            episodeNumber = 99L,
        )

        result.shouldBeNull()
    }

    @Test
    fun `should return status and episode counts given show has metadata and local episodes`() = runTest {
        insertShow(id = 1L, name = "Show A")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 1L)
        insertEpisode(episodeId = 100L, seasonId = 10L, showId = 1L, episodeNumber = 1L, title = "Ep 1")
        insertEpisode(episodeId = 101L, seasonId = 10L, showId = 1L, episodeNumber = 2L, title = "Ep 2")
        database.showMetadataQueries.upsert(
            show_id = showIdByTraktId.getValue(1L),
            season_count = 1L,
            episode_count = 10L,
            status = "ended",
        )

        val result = episodesDao.getShowMetadataSyncInfo(showId = 1L)

        result.shouldNotBeNull()
        result.status shouldBe "Returning Series"
        result.metadata_episode_count shouldBe 10L
        result.local_episode_count shouldBe 2L
    }

    @Test
    fun `should return zero metadata count given show has no metadata row`() = runTest {
        insertShow(id = 1L, name = "Show A")

        val result = episodesDao.getShowMetadataSyncInfo(showId = 1L)

        result.shouldNotBeNull()
        result.metadata_episode_count shouldBe 0L
        result.local_episode_count shouldBe 0L
    }

    @Test
    fun `should return null given show is not in the catalog`() = runTest {
        val result = episodesDao.getShowMetadataSyncInfo(showId = 404L)

        result.shouldBeNull()
    }

    @Test
    fun `should move the watch to the new number given its episode is renumbered`() = runTest {
        insertShowWithTwoSeasons()
        markEpisodeWatched(showId = 1L, episodeId = 200L, seasonNumber = 2L, episodeNumber = 1L)

        episodesDao.insert(episode(id = 200L, seasonId = 10L, number = 1L))

        watchedNumbers() shouldBe mapOf(200L to (1L to 1L))
    }

    @Test
    fun `should keep the first watch given the episode with the old number is marked`() = runTest {
        insertShowWithTwoSeasons()
        markEpisodeWatched(showId = 1L, episodeId = 200L, seasonNumber = 2L, episodeNumber = 1L)
        episodesDao.insert(listOf(episode(id = 200L, seasonId = 10L, number = 1L), episode(id = 201L, seasonId = 20L, number = 1L)))

        watchedEpisodeDao().markAsWatched(
            showId = 1L,
            episodeId = 201L,
            seasonNumber = 2L,
            episodeNumber = 1L,
            includeSpecials = false,
            watchedAt = 5000L,
            useReleaseDate = false,
        )

        watches().associate { it.episode_id?.id to it.watched_at } shouldBe mapOf(200L to 1000L, 201L to 5000L)
    }

    @Test
    fun `should keep each watch with its episode given two episodes swap numbers`() = runTest {
        insertShowWithTwoSeasons()
        markEpisodeWatched(showId = 1L, episodeId = 200L, seasonNumber = 2L, episodeNumber = 1L)
        markEpisodeWatched(showId = 1L, episodeId = 201L, seasonNumber = 2L, episodeNumber = 2L)

        episodesDao.insert(listOf(episode(id = 200L, seasonId = 20L, number = 2L), episode(id = 201L, seasonId = 20L, number = 1L)))

        watchedNumbers() shouldBe mapOf(200L to (2L to 2L), 201L to (2L to 1L))
    }

    @Test
    fun `should keep each watch with its episode given a new first episode shifts the season`() = runTest {
        insertShowWithTwoSeasons()
        markEpisodeWatched(showId = 1L, episodeId = 200L, seasonNumber = 2L, episodeNumber = 1L)
        markEpisodeWatched(showId = 1L, episodeId = 201L, seasonNumber = 2L, episodeNumber = 2L)

        episodesDao.insert(
            listOf(
                episode(id = 202L, seasonId = 20L, number = 1L),
                episode(id = 200L, seasonId = 20L, number = 2L),
                episode(id = 201L, seasonId = 20L, number = 3L),
            ),
        )

        watchedNumbers() shouldBe mapOf(200L to (2L to 2L), 201L to (2L to 3L))
    }

    @Test
    fun `should leave the watches in place given another watch holds the new number`() = runTest {
        insertShowWithTwoSeasons()
        markEpisodeWatched(showId = 1L, episodeId = 200L, seasonNumber = 2L, episodeNumber = 1L)
        markEpisodeWatched(showId = 1L, episodeId = 201L, seasonNumber = 2L, episodeNumber = 2L)
        markEpisodeWatched(showId = 1L, episodeId = null, seasonNumber = 1L, episodeNumber = 1L)

        episodesDao.insert(listOf(episode(id = 200L, seasonId = 10L, number = 1L), episode(id = 201L, seasonId = 20L, number = 1L)))

        watchedNumbers() shouldBe mapOf(200L to (2L to 1L), 201L to (2L to 2L), null to (1L to 1L))
    }

    @Test
    fun `should move the watch of another season given its episode was renumbered before`() = runTest {
        insertShowWithTwoSeasons()
        insertEpisode(episodeId = 100L, seasonId = 10L, showId = 1L, episodeNumber = 3L, title = "In Perpetuity")
        markEpisodeWatched(showId = 1L, episodeId = 100L, seasonNumber = 1L, episodeNumber = 9L)

        episodesDao.insert(episode(id = 201L, seasonId = 20L, number = 2L))

        watchedNumbers() shouldBe mapOf(100L to (1L to 3L))
        watches().single().watched_at shouldBe 1000L
    }

    @Test
    fun `should mark the episode with the old number given its season is marked`() = runTest {
        insertShowWithTwoSeasons()
        markEpisodeWatched(showId = 1L, episodeId = 200L, seasonNumber = 2L, episodeNumber = 1L)
        episodesDao.insert(listOf(episode(id = 200L, seasonId = 10L, number = 1L), episode(id = 201L, seasonId = 20L, number = 1L)))

        watchedEpisodeDao().markSeasonAsWatched(
            showId = 1L,
            seasonNumber = 2L,
            includeSpecials = false,
            watchedAt = 5000L,
            useReleaseDate = false,
        )

        watches().associate { it.episode_id?.id to it.watched_at } shouldBe mapOf(200L to 1000L, 201L to 5000L)
    }

    @Test
    fun `should move the watch given it was never sent`() = runTest {
        insertShowWithTwoSeasons()
        markEpisodeWatched(showId = 1L, episodeId = 200L, seasonNumber = 2L, episodeNumber = 1L, pendingAction = "UPLOAD")

        episodesDao.insert(episode(id = 200L, seasonId = 10L, number = 1L))

        watchedNumbers() shouldBe mapOf(200L to (1L to 1L))
    }

    @Test
    fun `should move the watch after its sync given its upload has started`() = runTest {
        insertShowWithTwoSeasons()
        markEpisodeWatched(showId = 1L, episodeId = 200L, seasonNumber = 2L, episodeNumber = 1L, pendingAction = "UPLOAD")
        val watchId = watchedEpisodeDao().startUploads().single().watched_id
        episodesDao.insert(episode(id = 200L, seasonId = 10L, number = 1L))
        watchedNumbers() shouldBe mapOf(200L to (2L to 1L))

        database.watchedEpisodesQueries.markAsSynced(syncedAt = 2000L, id = watchId, watchedAt = 1000L, sentAction = "UPLOAD")
        episodesDao.insert(episode(id = 201L, seasonId = 20L, number = 2L))

        watchedNumbers() shouldBe mapOf(200L to (1L to 1L))
        watches().single().watched_at shouldBe 1000L
    }

    @Test
    fun `should move only the synced watch given the other waits for its date change`() = runTest {
        insertShowWithTwoSeasons()
        markEpisodeWatched(showId = 1L, episodeId = 200L, seasonNumber = 2L, episodeNumber = 1L, pendingAction = "UPDATE")
        markEpisodeWatched(showId = 1L, episodeId = 201L, seasonNumber = 2L, episodeNumber = 2L)

        episodesDao.insert(listOf(episode(id = 200L, seasonId = 10L, number = 1L), episode(id = 201L, seasonId = 10L, number = 2L)))

        watchedNumbers() shouldBe mapOf(200L to (2L to 1L), 201L to (1L to 2L))
    }

    @Test
    fun `should move both watches given their new numbers are below the lowest number`() = runTest {
        insertShowWithTwoSeasons()
        markEpisodeWatched(showId = 1L, episodeId = 200L, seasonNumber = 2L, episodeNumber = 1L)
        markEpisodeWatched(showId = 1L, episodeId = 201L, seasonNumber = 2L, episodeNumber = 2L)
        markEpisodeWatched(showId = 1L, episodeId = null, seasonNumber = 2L, episodeNumber = -4L)

        episodesDao.insert(listOf(episode(id = 200L, seasonId = 20L, number = -6L), episode(id = 201L, seasonId = 20L, number = -5L)))

        watchedNumbers() shouldBe mapOf(200L to (2L to -6L), 201L to (2L to -5L), null to (2L to -4L))
    }

    @Test
    fun `should keep the numbers of both watches given one waits for its removal and the episodes swap`() = runTest {
        insertShowWithTwoSeasons()
        markEpisodeWatched(showId = 1L, episodeId = 200L, seasonNumber = 2L, episodeNumber = 1L, pendingAction = "DELETE")
        markEpisodeWatched(showId = 1L, episodeId = 201L, seasonNumber = 2L, episodeNumber = 2L)

        episodesDao.insert(listOf(episode(id = 200L, seasonId = 20L, number = 2L), episode(id = 201L, seasonId = 20L, number = 1L)))

        watchedNumbers() shouldBe mapOf(200L to (2L to 1L), 201L to (2L to 2L))
    }

    @Test
    fun `should move the watch given another watch has a negative number`() = runTest {
        insertShowWithTwoSeasons()
        markEpisodeWatched(showId = 1L, episodeId = 200L, seasonNumber = 2L, episodeNumber = 1L)
        markEpisodeWatched(showId = 1L, episodeId = null, seasonNumber = 2L, episodeNumber = -1L)

        episodesDao.insert(episode(id = 200L, seasonId = 20L, number = 5L))

        watchedNumbers() shouldBe mapOf(200L to (2L to 5L), null to (2L to -1L))
    }

    @Test
    fun `should return the episode after the last watched one given its watch has no episode id`() = runTest {
        insertShowWithTwoSeasons()
        insertEpisode(episodeId = 202L, seasonId = 20L, showId = 1L, episodeNumber = 3L, title = "Who Is Alive?")
        markEpisodeWatched(showId = 1L, episodeId = null, seasonNumber = 2L, episodeNumber = 2L)

        episodesDao.getNextEpisodeForShow(showId = 1L, includeSpecials = false)?.episode_id?.id shouldBe 202L
    }

    private fun watchedEpisodeDao() = DefaultWatchedEpisodeDao(
        database = database,
        showIdResolver = showIdResolver,
        dispatchers = dispatchers,
        dateTimeProvider = dateTimeProvider,
    )

    private fun insertShowWithTwoSeasons() {
        insertShow(id = 1L, name = "Severance")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 1L)
        insertSeason(seasonId = 20L, showId = 1L, seasonNumber = 2L)
        insertEpisode(episodeId = 200L, seasonId = 20L, showId = 1L, episodeNumber = 1L, title = "Hello, Ms. Cobel")
        insertEpisode(episodeId = 201L, seasonId = 20L, showId = 1L, episodeNumber = 2L, title = "Goodbye, Mrs. Selvig")
    }

    private fun episode(id: Long, seasonId: Long, number: Long) = Episode(
        id = Id(id),
        season_id = Id(seasonId),
        show_id = showIdByTraktId.getValue(1L),
        episode_number = number,
        title = "Episode $number",
        overview = "",
        runtime = 45L,
        vote_count = 100L,
        ratings = 8.0,
        image_url = null,
        first_aired = null,
    )

    @Test
    fun `should return the future episodes given shows that are followed or started and not dropped`() = runTest {
        val later = LocalDate(2027, 1, 14).toEpochMillis()
        dateTimeProvider.setCurrentTimeMillis(LocalDate(2027, 1, 2).toEpochMillis())
        listOf(1L to "Followed", 2L to "Started", 3L to "Dropped", 4L to "Not tracked").forEach { (id, name) ->
            insertShow(id = id, name = name)
            insertSeason(seasonId = id * 10, showId = id, seasonNumber = 1L)
            insertEpisode(episodeId = id * 100, seasonId = id * 10, showId = id, episodeNumber = 1L, title = "Aired", firstAired = 0L)
            insertEpisode(episodeId = id * 100 + 1, seasonId = id * 10, showId = id, episodeNumber = 2L, title = "Future", firstAired = later)
        }
        insertSeason(seasonId = 19L, showId = 1L, seasonNumber = 0L)
        insertEpisode(episodeId = 190L, seasonId = 19L, showId = 1L, episodeNumber = 1L, title = "Special", firstAired = later)
        followShow(showId = 1L)
        listOf(2L, 3L).forEach { markEpisodeWatched(showId = it, episodeId = it * 100, seasonNumber = 1L, episodeNumber = 1L) }
        database.droppedShowsQueries.upsert(showId = showIdByTraktId.getValue(3L), droppedAt = 1000L, pendingAction = "NOTHING")

        upcomingEpisodes() shouldBe listOf(
            TrackedShowEpisode(
                showId = 1L,
                showName = "Followed",
                showPoster = "/1.jpg",
                seasonNumber = 1L,
                episodeNumber = 2L,
                airDate = later,
                hasAirTime = false,
            ),
            TrackedShowEpisode(
                showId = 2L,
                showName = "Started",
                showPoster = "/2.jpg",
                seasonNumber = 1L,
                episodeNumber = 2L,
                airDate = later,
                hasAirTime = false,
            ),
        )
    }

    @Test
    fun `should leave out the watched episode given its number changed after it was watched`() = runTest {
        val day = LocalDate(2027, 1, 14).toEpochMillis()
        dateTimeProvider.setCurrentTimeMillis(LocalDate(2027, 1, 2).toEpochMillis())
        insertFollowedShowWithEpisodes(episodeCount = 3, firstAired = day)
        markEpisodeWatched(showId = 1L, episodeId = 102L, seasonNumber = 1L, episodeNumber = 1L)
        markEpisodeWatched(showId = 1L, episodeId = null, seasonNumber = 1L, episodeNumber = 3L)

        upcomingEpisodes().map { it.episodeNumber } shouldBe listOf(1L)
    }

    @Test
    fun `should keep the episode of a day given that day is not over everywhere`() = runTest {
        val day = LocalDate(2027, 1, 14).toEpochMillis()
        dateTimeProvider.setCurrentTimeMillis(day + 35.hours.inWholeMilliseconds)
        insertFollowedShowWithEpisodes(episodeCount = 1, firstAired = day)

        upcomingEpisodes().map { it.airDate } shouldBe listOf(day)
    }

    @Test
    fun `should take the day and the time from the calendar given only the calendar knows if the time is exact`() = runTest {
        val day = LocalDate(2027, 1, 14).toEpochMillis()
        val airTime = day + 9.hours.inWholeMilliseconds
        dateTimeProvider.setCurrentTimeMillis(LocalDate(2027, 1, 2).toEpochMillis())
        insertFollowedShowWithEpisodes(episodeCount = 3, firstAired = day + 5.hours.inWholeMilliseconds)
        insertCalendarEntry(showId = 1L, episodeNumber = 1L, airDate = airTime, hasAirTime = true)
        insertCalendarEntry(showId = 1L, episodeNumber = 2L, airDate = day, hasAirTime = false)

        upcomingEpisodes().map { it.airDate to it.hasAirTime } shouldBe listOf(
            airTime to true,
            day to false,
            day + 5.hours.inWholeMilliseconds to false,
        )
    }

    private suspend fun upcomingEpisodes(): List<TrackedShowEpisode> =
        episodesDao.observeUpcomingEpisodesOfTrackedShows().first()

    private fun insertFollowedShowWithEpisodes(episodeCount: Int, firstAired: Long) {
        insertShow(id = 1L, name = "Followed")
        insertSeason(seasonId = 10L, showId = 1L, seasonNumber = 1L)
        (1L..episodeCount).forEach {
            insertEpisode(episodeId = 100L + it, seasonId = 10L, showId = 1L, episodeNumber = it, title = "Ep", firstAired = firstAired)
        }
        followShow(showId = 1L)
    }

    private fun insertCalendarEntry(showId: Long, episodeNumber: Long, airDate: Long, hasAirTime: Boolean) {
        database.calendarQueries.upsert(
            show_id = showIdByTraktId.getValue(showId),
            trakt_id = null,
            season_number = 1L,
            episode_number = episodeNumber,
            episode_title = null,
            air_date = airDate,
            show_title = "Followed",
            show_poster_path = null,
            network = null,
            runtime = null,
            overview = null,
            rating = null,
            votes = null,
            has_air_time = hasAirTime,
        )
    }

    private fun watches() = database.watchedEpisodesQueries.getWatchedEpisodes(showIdByTraktId.getValue(1L)).executeAsList()

    private fun watchedNumbers() = watches().associate { it.episode_id?.id to (it.season_number to it.episode_number) }

    private fun insertShow(id: Long, name: String) {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(id),
            name = name,
            overview = "Overview for $name",
            language = "en",
            year = "2025-01-01",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Drama"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/$id.jpg",
            backdrop_path = null,
        )
        showIdByTraktId[id] = showIdForTraktId(id)
    }

    private fun insertSeason(
        seasonId: Long,
        showId: Long,
        seasonNumber: Long,
        title: String = "Season $seasonNumber",
    ) {
        database.seasonsQueries.upsert(
            id = Id(seasonId),
            show_id = showIdByTraktId.getValue(showId),
            season_number = seasonNumber,
            title = title,
            overview = "Overview",
            episode_count = 10L,
            image_url = null,
        )
    }

    private fun insertEpisode(
        episodeId: Long,
        seasonId: Long,
        showId: Long,
        episodeNumber: Long,
        title: String,
        firstAired: Long? = null,
    ) {
        database.episodesQueries.upsert(
            id = Id(episodeId),
            season_id = Id(seasonId),
            show_id = showIdByTraktId.getValue(showId),
            title = title,
            overview = "Overview for $title",
            episode_number = episodeNumber,
            runtime = 45L,
            image_url = null,
            ratings = 8.0,
            vote_count = 100L,
            first_aired = firstAired,
        )
    }

    private fun followShow(showId: Long, pendingAction: String = "NOTHING") {
        database.followedShowsQueries.upsert(
            showId = showIdByTraktId.getValue(showId),
            tmdbId = Id(showId),
            followedAt = 1000L,
            pendingAction = pendingAction,
        )
    }

    private fun markEpisodeWatched(
        showId: Long,
        episodeId: Long?,
        seasonNumber: Long,
        episodeNumber: Long,
        pendingAction: String = "NOTHING",
    ) {
        database.watchedEpisodesQueries.upsert(
            show_id = showIdByTraktId.getValue(showId),
            episode_id = episodeId?.let { Id(it) },
            season_number = seasonNumber,
            episode_number = episodeNumber,
            watched_at = 1000L,
            pending_action = pendingAction,
        )
    }
}
