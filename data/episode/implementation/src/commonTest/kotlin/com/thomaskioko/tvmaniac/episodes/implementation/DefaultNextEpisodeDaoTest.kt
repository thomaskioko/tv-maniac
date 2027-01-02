package com.thomaskioko.tvmaniac.episodes.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.episodes.api.NextEpisodeDao
import com.thomaskioko.tvmaniac.episodes.implementation.dao.DefaultNextEpisodeDao
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

private fun LocalDate.toEpochMillis(): Long =
    atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultNextEpisodeDaoTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val coroutineDispatcher = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private var watchDate = LocalDate(2024, 1, 1)
        .atStartOfDayIn(TimeZone.UTC).epochSeconds
    private val now = LocalDate(2024, 6, 1).toEpochMillis()
    private val fakeDateTimeProvider = FakeDateTimeProvider()
    private val fakeLogger = FakeLogger()

    private lateinit var nextEpisodeDao: NextEpisodeDao
    private val showIdByTraktId = mutableMapOf<Long, Id<ShowId>>()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeDateTimeProvider.setCurrentTimeMillis(now)
        nextEpisodeDao = DefaultNextEpisodeDao(
            database = database,
            dispatchers = coroutineDispatcher,
            dateTimeProvider = fakeDateTimeProvider,
            logger = fakeLogger,
        )
        insertTestData()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should log the error and emit no episodes given the watchlist query fails`() = runTest {
        sqlDriver.close()

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem() shouldBe emptyList()
            awaitComplete()
        }

        fakeLogger.recordedErrors.size shouldBe 1
    }

    @Test
    fun `should log the error and emit no shows given the completed shows query fails`() = runTest {
        sqlDriver.close()

        nextEpisodeDao.observeCompletedShows().test {
            awaitItem() shouldBe emptyList()
            awaitComplete()
        }

        fakeLogger.recordedErrors.size shouldBe 1
    }

    @Test
    fun `should observe next episodes for watchlist`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        followShow(showId = 2L, followedAt = watchDate + 1000)
        markEpisodeWatched(showId = 1L, episodeId = 101L, seasonNumber = 1L, episodeNumber = 1L)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val watchlistEpisodes = awaitItem()
            watchlistEpisodes.size shouldBe 2

            val show2Episode = watchlistEpisodes[0]
            show2Episode.showId shouldBe 2L
            show2Episode.showName shouldBe "Test Show 2"
            show2Episode.episodeName shouldBe "Show 2 Episode 1"
            show2Episode.seasonNumber shouldBe 1
            show2Episode.episodeNumber shouldBe 1

            val show1Episode = watchlistEpisodes[1]
            show1Episode.showId shouldBe 1L
            show1Episode.showName shouldBe "Test Show 1"
            show1Episode.episodeName shouldBe "Episode 2"
            show1Episode.seasonNumber shouldBe 1
            show1Episode.episodeNumber shouldBe 2
        }
    }

    @Test
    fun `should return a show one time given two episodes have the same number`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        insertEpisode(episodeId = 901L, seasonId = 11L, showId = 1L, episodeNumber = 1L, title = "Episode 1")

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().map { it.showId } shouldBe listOf(1L)
        }
    }

    @Test
    fun `should return first episode given show with no watched episodes`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1

            val nextEpisode = episodes[0]
            nextEpisode.showId shouldBe 1L
            nextEpisode.showName shouldBe "Test Show 1"
            nextEpisode.episodeName shouldBe "Episode 1"
            nextEpisode.seasonNumber shouldBe 1
            nextEpisode.episodeNumber shouldBe 1
        }
    }

    @Test
    fun `should keep a show in place given an older episode is marked watched afterwards`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        followShow(showId = 2L, followedAt = watchDate)
        markEpisodeWatched(showId = 1L, episodeId = 101L, seasonNumber = 1L, episodeNumber = 1L, watchedAt = RECENT_WATCH)
        markEpisodeWatched(showId = 2L, episodeId = 201L, seasonNumber = 1L, episodeNumber = 1L, watchedAt = EARLIER_WATCH)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().map { it.showId } shouldBe listOf(1L, 2L)
        }

        markEpisodeWatched(showId = 1L, episodeId = 102L, seasonNumber = 1L, episodeNumber = 2L, watchedAt = BACKDATED_WATCH)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().map { it.showId } shouldBe listOf(1L, 2L)
        }
    }

    @Test
    fun `should show the first episode given the user tracks a show before watching it`() = runTest {
        followShowOnly(showId = 1L, followedAt = watchDate)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episode = awaitItem().single()
            episode.showId shouldBe 1L
            episode.episodeName shouldBe "Episode 1"
            episode.isStarted shouldBe false
        }
    }

    @Test
    fun `should list a show given the user follows it while the list is open`() = runTest {
        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().size shouldBe 0

            followShowOnly(showId = 1L, followedAt = watchDate)

            awaitItem().map { it.showId } shouldBe listOf(1L)
        }
    }

    @Test
    fun `should leave out a show given the user unfollows it before starting it`() = runTest {
        followShowOnly(showId = 1L, followedAt = watchDate)
        unfollowShow(showId = 1L)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().size shouldBe 0
        }
    }

    @Test
    fun `should return next unwatched episode given some episodes watched`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        markEpisodeWatched(showId = 1L, episodeId = 101L, seasonNumber = 1L, episodeNumber = 1L)
        markEpisodeWatched(showId = 1L, episodeId = 102L, seasonNumber = 1L, episodeNumber = 2L)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1

            val nextEpisode = episodes[0]
            nextEpisode.episodeName shouldBe "Episode 3"
            nextEpisode.seasonNumber shouldBe 1
            nextEpisode.episodeNumber shouldBe 3
        }
    }

    @Test
    fun `should exclude show given all episodes watched`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        followShow(showId = 2L, followedAt = watchDate + 1000)
        markEpisodeWatched(showId = 1L, episodeId = 101L, seasonNumber = 1L, episodeNumber = 1L)
        markEpisodeWatched(showId = 1L, episodeId = 102L, seasonNumber = 1L, episodeNumber = 2L)
        markEpisodeWatched(showId = 1L, episodeId = 103L, seasonNumber = 1L, episodeNumber = 3L)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1
            episodes[0].showId shouldBe 2L
            episodes[0].showName shouldBe "Test Show 2"
        }
    }

    @Test
    fun `should return first episode of next season given all season episodes watched`() = runTest {
        insertShow3WithMultipleSeasons()
        followShow(showId = 3L, followedAt = watchDate)
        markEpisodeWatched(showId = 3L, episodeId = 301L, seasonNumber = 1L, episodeNumber = 1L)
        markEpisodeWatched(showId = 3L, episodeId = 302L, seasonNumber = 1L, episodeNumber = 2L)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1

            val nextEpisode = episodes[0]
            nextEpisode.episodeName shouldBe "S2E1"
            nextEpisode.seasonNumber shouldBe 2
            nextEpisode.episodeNumber shouldBe 1
        }
    }

    @Test
    fun `should skip season 0 episodes given includeSpecials is false`() = runTest {
        insertShow4WithSpecials()
        followShow(showId = 4L, followedAt = watchDate)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1

            val nextEpisode = episodes[0]
            nextEpisode.episodeName shouldBe "Regular Episode 1"
            nextEpisode.seasonNumber shouldBe 1
            nextEpisode.episodeNumber shouldBe 1
        }
    }

    @Test
    fun `should advance to next episode given watched row has pending upload`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        markEpisodeWatchedWithPendingAction(
            showId = 1L,
            episodeId = 101L,
            seasonNumber = 1L,
            episodeNumber = 1L,
            pendingAction = "UPLOAD",
        )

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1
            episodes[0].episodeNumber shouldBe 2L
            episodes[0].watchedCount shouldBe 1
        }
    }

    @Test
    fun `should skip unwatched gap episode given later episode already watched`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        markEpisodeWatched(showId = 1L, episodeId = 102L, seasonNumber = 1L, episodeNumber = 2L)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1
            episodes[0].episodeNumber shouldBe 3L
        }
    }

    @Test
    fun `should return season zero episode given includeSpecials is true and season not titled Specials`() = runTest {
        insertShow(id = 14L, name = "Extras Show")
        insertSeason(seasonId = 141L, showId = 14L, seasonNumber = 0L, title = "Extras", episodeCount = 1L)
        insertEpisode(episodeId = 1401L, seasonId = 141L, showId = 14L, episodeNumber = 1L, title = "Extra 1")
        insertSeason(seasonId = 142L, showId = 14L, seasonNumber = 1L, episodeCount = 1L)
        insertEpisode(episodeId = 1402L, seasonId = 142L, showId = 14L, episodeNumber = 1L, title = "Regular 1")
        followShow(showId = 14L, followedAt = watchDate)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = true).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1
            episodes[0].seasonNumber shouldBe 0L
            episodes[0].episodeName shouldBe "Extra 1"
        }
    }

    @Test
    fun `should skip season zero episode given includeSpecials is false and season not titled Specials`() = runTest {
        insertShow(id = 14L, name = "Extras Show")
        insertSeason(seasonId = 141L, showId = 14L, seasonNumber = 0L, title = "Extras", episodeCount = 1L)
        insertEpisode(episodeId = 1401L, seasonId = 141L, showId = 14L, episodeNumber = 1L, title = "Extra 1")
        insertSeason(seasonId = 142L, showId = 14L, seasonNumber = 1L, episodeCount = 1L)
        insertEpisode(episodeId = 1402L, seasonId = 142L, showId = 14L, episodeNumber = 1L, title = "Regular 1")
        followShow(showId = 14L, followedAt = watchDate)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1
            episodes[0].seasonNumber shouldBe 1L
            episodes[0].episodeName shouldBe "Regular 1"
        }
    }

    @Test
    fun `should skip Specials-titled season zero given includeSpecials is true`() = runTest {
        insertShow4WithSpecials()
        followShow(showId = 4L, followedAt = watchDate)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = true).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1
            episodes[0].seasonNumber shouldBe 1L
            episodes[0].episodeName shouldBe "Regular Episode 1"
        }
    }

    @Test
    fun `should list completed show given all aired episodes watched`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        markEpisodeWatched(showId = 1L, episodeId = 101L, seasonNumber = 1L, episodeNumber = 1L)
        markEpisodeWatched(showId = 1L, episodeId = 102L, seasonNumber = 1L, episodeNumber = 2L)
        markEpisodeWatched(showId = 1L, episodeId = 103L, seasonNumber = 1L, episodeNumber = 3L)

        nextEpisodeDao.observeCompletedShows().test {
            val shows = awaitItem()
            shows.size shouldBe 1
            shows[0].showId shouldBe 1L
            shows[0].watchedCount shouldBe 3L
            shows[0].totalCount shouldBe 3L
        }
    }

    @Test
    fun `should maintain shows in watchlist when tracking sequentially`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes1 = awaitItem()
            episodes1.size shouldBe 1
            episodes1[0].showId shouldBe 1L
            episodes1[0].showName shouldBe "Test Show 1"

            followShow(showId = 2L, followedAt = watchDate + 1000)

            val episodes2 = awaitItem()
            episodes2.size shouldBe 2

            episodes2[0].showId shouldBe 2L
            episodes2[0].showName shouldBe "Test Show 2"

            episodes2[1].showId shouldBe 1L
            episodes2[1].showName shouldBe "Test Show 1"
        }
    }

    @Test
    fun `should handle shows with Specials seasons correctly`() = runTest {
        insertShowWithSpecials(
            showId = 5L,
            showName = "Breaking Bad",
            specialsSeasonId = 50L,
            regularSeasonId = 51L,
            specialEpisodeId = 500L,
            regularEpisodeIds = listOf(501L to "Pilot", 502L to "Cat's in the Bag..."),
        )
        insertShowWithSpecials(
            showId = 6L,
            showName = "Game of Thrones",
            specialsSeasonId = 60L,
            regularSeasonId = 61L,
            specialEpisodeId = 600L,
            regularEpisodeIds = listOf(610L to "Winter Is Coming", 611L to "The Kingsroad"),
        )

        followShow(showId = 5L, followedAt = watchDate)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes1 = awaitItem()
            episodes1.size shouldBe 1
            episodes1[0].showId shouldBe 5L
            episodes1[0].showName shouldBe "Breaking Bad"
            episodes1[0].episodeName shouldBe "Pilot"
            episodes1[0].seasonNumber shouldBe 1
            episodes1[0].episodeNumber shouldBe 1

            followShow(showId = 6L, followedAt = watchDate + 1000)

            val episodes2 = awaitItem()
            episodes2.size shouldBe 2

            episodes2[0].showId shouldBe 6L
            episodes2[0].showName shouldBe "Game of Thrones"
            episodes2[0].episodeName shouldBe "Winter Is Coming"
            episodes2[0].seasonNumber shouldBe 1
            episodes2[0].episodeNumber shouldBe 1

            episodes2[1].showId shouldBe 5L
            episodes2[1].showName shouldBe "Breaking Bad"
            episodes2[1].episodeName shouldBe "Pilot"
            episodes2[1].seasonNumber shouldBe 1
            episodes2[1].episodeNumber shouldBe 1
        }
    }

    @Test
    fun `should return empty list given no shows in watchlist`() = runTest {
        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 0
        }
    }

    @Test
    fun `should return correct watch progress given some episodes watched`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        markEpisodeWatched(showId = 1L, episodeId = 101L, seasonNumber = 1L, episodeNumber = 1L)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1

            val episode = episodes[0]
            episode.watchedCount shouldBe 1
            episode.totalCount shouldBe 3
        }
    }

    @Test
    fun `should return zero watched count given no episodes watched`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1

            val episode = episodes[0]
            episode.watchedCount shouldBe 0
            episode.totalCount shouldBe 3
        }
    }

    @Test
    fun `should update watch progress given episode marked as watched`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val initialEpisodes = awaitItem()
            initialEpisodes[0].watchedCount shouldBe 0
            initialEpisodes[0].totalCount shouldBe 3

            markEpisodeWatched(showId = 1L, episodeId = 101L, seasonNumber = 1L, episodeNumber = 1L)

            val updatedEpisodes = awaitItem()
            updatedEpisodes[0].watchedCount shouldBe 1
            updatedEpisodes[0].totalCount shouldBe 3

            markEpisodeWatched(showId = 1L, episodeId = 102L, seasonNumber = 1L, episodeNumber = 2L)

            val finalEpisodes = awaitItem()
            finalEpisodes[0].watchedCount shouldBe 2
            finalEpisodes[0].totalCount shouldBe 3
        }
    }

    @Test
    fun `should exclude deleted watched episodes from watch count`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        markEpisodeWatched(showId = 1L, episodeId = 101L, seasonNumber = 1L, episodeNumber = 1L)
        markEpisodeWatchedWithPendingAction(
            showId = 1L,
            episodeId = 102L,
            seasonNumber = 1L,
            episodeNumber = 2L,
            pendingAction = "DELETE",
        )

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1

            val episode = episodes[0]
            episode.watchedCount shouldBe 1
            episode.totalCount shouldBe 3
        }
    }

    @Test
    fun `should order by followed_at descending`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        followShow(showId = 2L, followedAt = watchDate + 2000)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 2
            episodes[0].showId shouldBe 2L
            episodes[1].showId shouldBe 1L
        }
    }

    @Test
    fun `should sort an unstarted show by its follow date given a started show between two follows`() = runTest {
        insertShow(id = 7L, name = "Started Show", status = "Returning Series")
        insertSeason(seasonId = 71L, showId = 7L, seasonNumber = 1L, episodeCount = 1L)
        insertEpisode(episodeId = 701L, seasonId = 71L, showId = 7L, episodeNumber = 1L, title = "Aired", firstAired = watchDate)
        followShowOnly(showId = 1L, followedAt = watchDate)
        startShowWithoutFollow(showId = 7L, lastWatchedAt = watchDate + 1_000)
        followShowOnly(showId = 2L, followedAt = watchDate + 2_000)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().map { it.showId to it.lastWatchedAt } shouldBe listOf(
                2L to watchDate + 2_000,
                7L to watchDate + 1_000,
                1L to watchDate,
            )
        }
    }

    @Test
    fun `should hide caught-up show whose next episode has not aired`() = runTest {
        val realNow = kotlin.time.Clock.System.now().toEpochMilliseconds()
        fakeDateTimeProvider.setCurrentTimeMillis(realNow)
        insertShow(id = 7L, name = "Future Show", status = "Returning Series")
        insertSeason(seasonId = 71L, showId = 7L, seasonNumber = 1L, episodeCount = 2L)
        insertEpisode(
            episodeId = 701L,
            seasonId = 71L,
            showId = 7L,
            episodeNumber = 1L,
            title = "Aired",
            firstAired = realNow - 86_400_000L,
        )
        insertEpisode(
            episodeId = 702L,
            seasonId = 71L,
            showId = 7L,
            episodeNumber = 2L,
            title = "Future",
            firstAired = realNow + 7L * 86_400_000L,
        )
        followShow(showId = 7L, followedAt = watchDate)
        markEpisodeWatched(showId = 7L, episodeId = 701L, seasonNumber = 1L, episodeNumber = 1L)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().size shouldBe 0
        }
    }

    @Test
    fun `should show row when next episode airs at exactly current time`() = runTest {
        val realNow = (kotlin.time.Clock.System.now().toEpochMilliseconds() / 1000) * 1000
        fakeDateTimeProvider.setCurrentTimeMillis(realNow)
        insertShow(id = 8L, name = "Boundary Show", status = "Returning Series")
        insertSeason(seasonId = 81L, showId = 8L, seasonNumber = 1L, episodeCount = 2L)
        insertEpisode(
            episodeId = 801L,
            seasonId = 81L,
            showId = 8L,
            episodeNumber = 1L,
            title = "Aired",
            firstAired = realNow - 86_400_000L,
        )
        insertEpisode(
            episodeId = 802L,
            seasonId = 81L,
            showId = 8L,
            episodeNumber = 2L,
            title = "Just Aired",
            firstAired = realNow,
        )
        followShow(showId = 8L, followedAt = watchDate)
        markEpisodeWatched(showId = 8L, episodeId = 801L, seasonNumber = 1L, episodeNumber = 1L)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1
            episodes[0].episodeNumber shouldBe 2L
        }
    }

    @Test
    fun `should show row when not caught up regardless of next episode air state`() = runTest {
        val realNow = kotlin.time.Clock.System.now().toEpochMilliseconds()
        fakeDateTimeProvider.setCurrentTimeMillis(realNow)
        insertShow(id = 9L, name = "Behind Show", status = "Returning Series")
        insertSeason(seasonId = 91L, showId = 9L, seasonNumber = 1L, episodeCount = 2L)
        insertEpisode(
            episodeId = 901L,
            seasonId = 91L,
            showId = 9L,
            episodeNumber = 1L,
            title = "Aired Unwatched",
            firstAired = realNow - 86_400_000L,
        )
        followShow(showId = 9L, followedAt = watchDate)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1
            episodes[0].episodeNumber shouldBe 1L
            episodes[0].watchedCount shouldBe 0
            episodes[0].totalCount shouldBe 1
        }
    }

    @Test
    fun `should hide row when lowest unwatched episode has null first_aired`() = runTest {
        val realNow = kotlin.time.Clock.System.now().toEpochMilliseconds()
        fakeDateTimeProvider.setCurrentTimeMillis(realNow)
        insertShow(id = 10L, name = "TBD Show", status = "Returning Series")
        insertSeason(seasonId = 1010L, showId = 10L, seasonNumber = 1L, episodeCount = 2L)
        insertEpisode(
            episodeId = 1001L,
            seasonId = 1010L,
            showId = 10L,
            episodeNumber = 1L,
            title = "Aired",
            firstAired = realNow - 86_400_000L,
        )
        insertEpisode(
            episodeId = 1002L,
            seasonId = 1010L,
            showId = 10L,
            episodeNumber = 2L,
            title = "TBD",
            firstAired = null,
        )
        followShow(showId = 10L, followedAt = watchDate)
        markEpisodeWatched(showId = 10L, episodeId = 1001L, seasonNumber = 1L, episodeNumber = 1L)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().size shouldBe 0
        }
    }

    @Test
    fun `should hide show given watched markers exist but no aired episodes are synced`() = runTest {
        // A provider-imported show (e.g. Simkl): watched history is synced and the show stays in
        // continue watching, but episode rows were never synced. With no aired next episode there
        // is nothing to watch now, so it must be hidden even though progress looks incomplete.
        insertShow(id = 13L, name = "Imported Show", status = "Returning Series")
        insertSeason(seasonId = 131L, showId = 13L, seasonNumber = 1L, episodeCount = 12L)
        followShow(showId = 13L, followedAt = watchDate)
        database.watchedEpisodesQueries.upsert(
            show_id = showIdByTraktId.getValue(13L),
            episode_id = null,
            season_number = 1L,
            episode_number = 1L,
            watched_at = watchDate,
            pending_action = "NOTHING",
        )

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().size shouldBe 0
        }
    }

    @Test
    fun `should count only aired regular episodes with no watched record as remaining`() = runTest {
        insertShow(id = 14L, name = "Counted Show")
        insertSeason(seasonId = 140L, showId = 14L, seasonNumber = 0L, title = "Specials", episodeCount = 1L)
        insertEpisode(episodeId = 1400L, seasonId = 140L, showId = 14L, episodeNumber = 1L, title = "Special")
        insertSeason(seasonId = 141L, showId = 14L, seasonNumber = 1L, episodeCount = 6L)
        (1L..5L).forEach { number ->
            insertEpisode(
                episodeId = 1400L + number,
                seasonId = 141L,
                showId = 14L,
                episodeNumber = number,
                title = "Episode $number",
                runtime = number * 10,
            )
        }
        insertEpisode(
            episodeId = 1406L,
            seasonId = 141L,
            showId = 14L,
            episodeNumber = 6L,
            title = "Tomorrow",
            firstAired = now + DAY_MILLIS,
        )
        followShow(showId = 14L, followedAt = watchDate)
        markEpisodeWatched(showId = 14L, episodeId = 1400L, seasonNumber = 0L, episodeNumber = 1L)
        markEpisodeWatched(showId = 14L, episodeId = 1401L, seasonNumber = 1L, episodeNumber = 1L)
        addTraktSyncedWatch(showId = 14L, seasonNumber = 1L, episodeNumber = 2L, traktId = 9101L)
        addTraktSyncedWatch(showId = 14L, seasonNumber = 1L, episodeNumber = 99L, traktId = 9102L)
        markEpisodeWatched(showId = 14L, episodeId = 1403L, seasonNumber = 1L, episodeNumber = 3L, pendingAction = "DELETE")

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episode = awaitItem().single { it.showId == 14L }
            episode.totalCount shouldBe 5L
            episode.remainingCount shouldBe 3L
            episode.remainingRuntime shouldBe 120L
        }
    }

    @Test
    fun `should show the episode after the last watched one given the user tracks a started show again`() = runTest {
        followShowOnly(showId = 1L, followedAt = watchDate + 5_000)
        markEpisodeWatched(showId = 1L, episodeId = 101L, seasonNumber = 1L, episodeNumber = 1L, watchedAt = watchDate)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episode = awaitItem().single()
            episode.showId shouldBe 1L
            episode.episodeName shouldBe "Episode 2"
            episode.watchedCount shouldBe 1L
            episode.isStarted shouldBe true
            episode.lastWatchedAt shouldBe watchDate
        }
    }

    @Test
    fun `should show the episode after a synced watch given it has no episode id and an earlier episode is not watched`() = runTest {
        insertShowWithTenAiredEpisodes()
        followShowOnly(showId = 12L, followedAt = watchDate + 5_000)
        addTraktSyncedWatch(showId = 12L, seasonNumber = 1L, episodeNumber = 2L, traktId = 9002L)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episode = awaitItem().single()
            episode.episodeName shouldBe "Episode 3"
            episode.lastWatchedAt shouldBe watchDate
        }
    }

    @Test
    fun `should show the first episode given the number of a synced watch matches no episode`() = runTest {
        insertShowWithTenAiredEpisodes()
        followShowOnly(showId = 12L, followedAt = watchDate)
        addTraktSyncedWatch(showId = 12L, seasonNumber = 1L, episodeNumber = 40L, traktId = 9002L)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().single().episodeName shouldBe "Episode 1"
        }
    }

    @Test
    fun `should include show given followed with watched episodes and still in continue watching`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        markEpisodeWatched(showId = 1L, episodeId = 101L, seasonNumber = 1L, episodeNumber = 1L)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1
            episodes[0].showId shouldBe 1L
            episodes[0].episodeName shouldBe "Episode 2"
        }
    }

    @Test
    fun `should report 8 of 10 watched given user marked first 8 of 10 aired episodes`() = runTest {
        insertShowWithTenAiredEpisodes()
        followShow(showId = 12L, followedAt = watchDate)
        (1L..8L).forEach { episodeNumber ->
            markEpisodeWatched(
                showId = 12L,
                episodeId = 1200L + episodeNumber,
                seasonNumber = 1L,
                episodeNumber = episodeNumber,
            )
        }

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1
            episodes[0].showId shouldBe 12L
            episodes[0].episodeNumber shouldBe 9L
            episodes[0].watchedCount shouldBe 8L
            episodes[0].totalCount shouldBe 10L
        }
    }

    @Test
    fun `should report 8 of 10 watched given Trakt-synced rows with null episode_id`() = runTest {
        insertShowWithTenAiredEpisodes()
        followShow(showId = 12L, followedAt = watchDate)
        (1L..8L).forEach { episodeNumber ->
            addTraktSyncedWatch(
                showId = 12L,
                seasonNumber = 1L,
                episodeNumber = episodeNumber,
                traktId = 9000L + episodeNumber,
            )
        }

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1
            episodes[0].showId shouldBe 12L
            episodes[0].episodeNumber shouldBe 9L
            episodes[0].watchedCount shouldBe 8L
            episodes[0].totalCount shouldBe 10L
        }
    }

    @Test
    fun `should reproduce 6 of 10 with next as 9 given SYNCED_DELETE rows linger from prior unwatch`() = runTest {
        insertShowWithTenAiredEpisodes()
        followShow(showId = 12L, followedAt = watchDate)
        (1L..8L).forEach { episodeNumber ->
            markEpisodeWatched(
                showId = 12L,
                episodeId = 1200L + episodeNumber,
                seasonNumber = 1L,
                episodeNumber = episodeNumber,
            )
        }
        markEpisodeWatchedWithPendingAction(
            showId = 12L,
            episodeId = 1205L,
            seasonNumber = 1L,
            episodeNumber = 5L,
            pendingAction = "SYNCED_DELETE",
        )
        markEpisodeWatchedWithPendingAction(
            showId = 12L,
            episodeId = 1206L,
            seasonNumber = 1L,
            episodeNumber = 6L,
            pendingAction = "SYNCED_DELETE",
        )

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1
            episodes[0].showId shouldBe 12L
            episodes[0].episodeNumber shouldBe 9L
            episodes[0].watchedCount shouldBe 6L
            episodes[0].totalCount shouldBe 10L
        }
    }

    @Test
    fun `should count an episode that airs while the list is open given the database changes`() = runTest {
        insertShowWithAnEpisodeThatAirsTomorrow()
        followShow(showId = 13L, followedAt = watchDate)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().single().totalCount shouldBe 1L

            fakeDateTimeProvider.setCurrentTimeMillis(now + 2 * DAY_MILLIS)
            insertShow(id = 14L, name = "Another Show")

            awaitItem().single().totalCount shouldBe 2L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should list a show again given its next episode airs while the list is open`() = runTest {
        insertShowWithAnEpisodeThatAirsTomorrow()
        followShow(showId = 13L, followedAt = watchDate)
        markEpisodeWatched(showId = 13L, episodeId = 1301L, seasonNumber = 1L, episodeNumber = 1L)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem() shouldBe emptyList()

            fakeDateTimeProvider.setCurrentTimeMillis(now + 2 * DAY_MILLIS)
            insertShow(id = 14L, name = "Another Show")

            awaitItem().single().episodeId shouldBe 1302L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should take a finished show off the list given an episode airs while the list is open`() = runTest {
        insertShowWithAnEpisodeThatAirsTomorrow(status = "Ended")
        followShow(showId = 13L, followedAt = watchDate)
        markEpisodeWatched(showId = 13L, episodeId = 1301L, seasonNumber = 1L, episodeNumber = 1L)

        nextEpisodeDao.observeCompletedShows().test {
            awaitItem().map { it.showId } shouldBe listOf(13L)

            fakeDateTimeProvider.setCurrentTimeMillis(now + 2 * DAY_MILLIS)
            insertShow(id = 14L, name = "Another Show")

            awaitItem().map { it.showId } shouldBe emptyList()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should exclude null-aired and future-aired episodes from total count`() = runTest {
        val realNow = kotlin.time.Clock.System.now().toEpochMilliseconds()
        fakeDateTimeProvider.setCurrentTimeMillis(realNow)
        insertShow(id = 11L, name = "Mixed Show", status = "Returning Series")
        insertSeason(seasonId = 1110L, showId = 11L, seasonNumber = 1L, episodeCount = 3L)
        insertEpisode(
            episodeId = 1101L,
            seasonId = 1110L,
            showId = 11L,
            episodeNumber = 1L,
            title = "Aired",
            firstAired = realNow - 86_400_000L,
        )
        insertEpisode(
            episodeId = 1102L,
            seasonId = 1110L,
            showId = 11L,
            episodeNumber = 2L,
            title = "TBD",
            firstAired = null,
        )
        insertEpisode(
            episodeId = 1103L,
            seasonId = 1110L,
            showId = 11L,
            episodeNumber = 3L,
            title = "Future",
            firstAired = realNow + 7L * 86_400_000L,
        )
        followShow(showId = 11L, followedAt = watchDate)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            val episodes = awaitItem()
            episodes.size shouldBe 1
            episodes[0].episodeNumber shouldBe 1L
            episodes[0].watchedCount shouldBe 0
            episodes[0].totalCount shouldBe 1
        }
    }

    @Test
    fun `should leave out a show given it is dropped with no pending action`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        unfollowShow(showId = 1L)
        dropShow(showId = 1L, pendingAction = "NOTHING")

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().size shouldBe 0
        }
    }

    @Test
    fun `should leave out a show given it is dropped and waits for upload`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        unfollowShow(showId = 1L)
        dropShow(showId = 1L, pendingAction = "UPLOAD")

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().size shouldBe 0
        }
    }

    @Test
    fun `should leave out a show given it is dropped and has no follow`() = runTest {
        startShowWithoutFollow(showId = 1L)
        dropShow(showId = 1L, pendingAction = "UPLOAD")

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().size shouldBe 0
        }
    }

    @Test
    fun `should list a show given its dropped row waits for delete`() = runTest {
        startShowWithoutFollow(showId = 1L)
        dropShow(showId = 1L, pendingAction = "DELETE")

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().map { it.showId } shouldBe listOf(1L)
        }
    }

    @Test
    fun `should list a show given it is dropped and followed again`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        dropShow(showId = 1L, pendingAction = "UPLOAD")

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().map { it.showId } shouldBe listOf(1L)
        }
    }

    @Test
    fun `should list a started show given the user never followed it`() = runTest {
        startShowWithoutFollow(showId = 1L)

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().map { it.showId to it.isStarted } shouldBe listOf(1L to true)
        }
    }

    @Test
    fun `should list a show given the user follows it after it left the list`() = runTest {
        followShow(showId = 1L, followedAt = watchDate)
        unfollowShow(showId = 1L)
        dropShow(showId = 1L, pendingAction = "UPLOAD")

        nextEpisodeDao.observeNextEpisodesForWatchlist(includeSpecials = false).test {
            awaitItem().size shouldBe 0

            database.followedShowsQueries.updatePendingActionForShowId(
                pendingAction = "UPLOAD",
                showId = showIdByTraktId.getValue(1L),
            )

            awaitItem().map { it.showId } shouldBe listOf(1L)
        }
    }

    private fun unfollowShow(showId: Long) {
        database.followedShowsQueries.updatePendingActionForShowId(
            pendingAction = "DELETE",
            showId = showIdByTraktId.getValue(showId),
        )
    }

    private fun dropShow(showId: Long, pendingAction: String) {
        database.droppedShowsQueries.upsert(
            showId = showIdByTraktId.getValue(showId),
            droppedAt = watchDate,
            pendingAction = pendingAction,
        )
    }

    private fun startShowWithoutFollow(showId: Long, lastWatchedAt: Long = watchDate) {
        database.continueWatchingQueries.upsert(
            showId = showIdByTraktId.getValue(showId),
            tmdbId = Id(showId),
            airedEpisodes = 0L,
            completedCount = 1L,
            lastWatchedAt = lastWatchedAt,
            lastUpdatedAt = watchDate,
            title = null,
            year = null,
        )
    }

    private fun followShow(showId: Long, followedAt: Long) {
        val resolvedShowId = showIdByTraktId.getValue(showId)
        database.transaction {
            database.followedShowsQueries.upsert(
                showId = resolvedShowId,
                tmdbId = Id(showId),
                followedAt = followedAt,
                pendingAction = "NOTHING",
            )
            database.continueWatchingQueries.upsert(
                showId = resolvedShowId,
                tmdbId = Id(showId),
                airedEpisodes = 0L,
                completedCount = 1L,
                lastWatchedAt = followedAt,
                lastUpdatedAt = followedAt,
                title = null,
                year = null,
            )
        }
    }

    private fun followShowOnly(showId: Long, followedAt: Long) {
        val resolvedShowId = showIdByTraktId.getValue(showId)
        database.followedShowsQueries.upsert(
            showId = resolvedShowId,
            tmdbId = Id(showId),
            followedAt = followedAt,
            pendingAction = "NOTHING",
        )
    }

    private fun markEpisodeWatched(
        showId: Long,
        episodeId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        watchedAt: Long = watchDate,
        pendingAction: String = "NOTHING",
    ) {
        database.watchedEpisodesQueries.upsert(
            show_id = showIdByTraktId.getValue(showId),
            episode_id = Id(episodeId),
            season_number = seasonNumber,
            episode_number = episodeNumber,
            watched_at = watchedAt,
            pending_action = pendingAction,
        )
    }

    private fun markEpisodeWatchedWithPendingAction(
        showId: Long,
        episodeId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        pendingAction: String,
        watchedAt: Long = watchDate,
    ) {
        database.watchedEpisodesQueries.upsert(
            show_id = showIdByTraktId.getValue(showId),
            episode_id = Id(episodeId),
            season_number = seasonNumber,
            episode_number = episodeNumber,
            watched_at = watchedAt,
            pending_action = pendingAction,
        )
    }

    private fun insertShow(
        id: Long,
        name: String,
        overview: String = "Overview for $name",
        status: String = "Returning Series",
    ) {
        database.tvShowQueries.upsert(
            tmdb_id = Id(id),
            name = name,
            overview = overview,
            language = "en",
            year = "2023-01-01",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Drama", "Action"),
            status = status,
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/$id.jpg",
            backdrop_path = "/$id-back.jpg",
        )
        showIdByTraktId[id] = showIdForTraktId(id)
    }

    private fun insertSeason(
        seasonId: Long,
        showId: Long,
        seasonNumber: Long,
        title: String = "Season $seasonNumber",
        episodeCount: Long = 2L,
    ) {
        database.seasonsQueries.upsert(
            id = Id(seasonId),
            show_id = showIdByTraktId.getValue(showId),
            season_number = seasonNumber,
            title = title,
            overview = "Overview for $title",
            episode_count = episodeCount,
            image_url = "/s$seasonNumber.jpg",
        )
    }

    private fun insertEpisode(
        episodeId: Long,
        seasonId: Long,
        showId: Long,
        episodeNumber: Long,
        title: String,
        firstAired: Long? = LocalDate(2023, 1, 1).toEpochMillis(),
        runtime: Long = 45L,
    ) {
        database.episodesQueries.upsert(
            id = Id(episodeId),
            season_id = Id(seasonId),
            show_id = showIdByTraktId.getValue(showId),
            title = title,
            overview = "Overview for $title",
            episode_number = episodeNumber,
            runtime = runtime,
            image_url = "/ep$episodeId.jpg",
            ratings = 8.0,
            vote_count = 100L,
            first_aired = firstAired,
        )
    }

    private fun insertShowWithSpecials(
        showId: Long,
        showName: String,
        specialsSeasonId: Long,
        regularSeasonId: Long,
        specialEpisodeId: Long,
        regularEpisodeIds: List<Pair<Long, String>>,
    ) {
        insertShow(id = showId, name = showName, status = "Ended")
        insertSeason(
            seasonId = specialsSeasonId,
            showId = showId,
            seasonNumber = 0L,
            title = "Specials",
            episodeCount = 1L,
        )
        insertEpisode(
            episodeId = specialEpisodeId,
            seasonId = specialsSeasonId,
            showId = showId,
            episodeNumber = 1L,
            title = "Special Episode",
        )
        insertSeason(
            seasonId = regularSeasonId,
            showId = showId,
            seasonNumber = 1L,
            episodeCount = regularEpisodeIds.size.toLong(),
        )
        regularEpisodeIds.forEachIndexed { index, (episodeId, title) ->
            insertEpisode(
                episodeId = episodeId,
                seasonId = regularSeasonId,
                showId = showId,
                episodeNumber = (index + 1).toLong(),
                title = title,
            )
        }
    }

    private fun insertTestData() {
        insertShow(id = 1, name = "Test Show 1")
        insertShow(id = 2, name = "Test Show 2", status = "Ended")

        database.showMetadataQueries.upsert(
            show_id = showIdByTraktId.getValue(1L),
            season_count = 1,
            episode_count = 3,
            status = "Returning Series",
        )
        database.showMetadataQueries.upsert(
            show_id = showIdByTraktId.getValue(2L),
            season_count = 1,
            episode_count = 2,
            status = "Ended",
        )

        insertSeason(seasonId = 11L, showId = 1L, seasonNumber = 1L, episodeCount = 3L)
        insertEpisode(episodeId = 101L, seasonId = 11L, showId = 1L, episodeNumber = 1L, title = "Episode 1")
        insertEpisode(episodeId = 102L, seasonId = 11L, showId = 1L, episodeNumber = 2L, title = "Episode 2")
        insertEpisode(episodeId = 103L, seasonId = 11L, showId = 1L, episodeNumber = 3L, title = "Episode 3")

        insertSeason(seasonId = 21L, showId = 2L, seasonNumber = 1L, episodeCount = 2L)
        insertEpisode(episodeId = 201L, seasonId = 21L, showId = 2L, episodeNumber = 1L, title = "Show 2 Episode 1")
        insertEpisode(episodeId = 202L, seasonId = 21L, showId = 2L, episodeNumber = 2L, title = "Show 2 Episode 2")
    }

    private fun insertShow3WithMultipleSeasons() {
        insertShow(id = 3, name = "Multi-Season Show")

        insertSeason(seasonId = 31L, showId = 3L, seasonNumber = 1L)
        insertEpisode(episodeId = 301L, seasonId = 31L, showId = 3L, episodeNumber = 1L, title = "S1E1")
        insertEpisode(episodeId = 302L, seasonId = 31L, showId = 3L, episodeNumber = 2L, title = "S1E2")

        insertSeason(seasonId = 32L, showId = 3L, seasonNumber = 2L)
        insertEpisode(episodeId = 303L, seasonId = 32L, showId = 3L, episodeNumber = 1L, title = "S2E1")
    }

    private fun insertShowWithAnEpisodeThatAirsTomorrow(status: String = "Returning Series") {
        insertShow(id = 13L, name = "Weekly Show", status = status)
        insertSeason(seasonId = 1310L, showId = 13L, seasonNumber = 1L, episodeCount = 2L)
        insertEpisode(episodeId = 1301L, seasonId = 1310L, showId = 13L, episodeNumber = 1L, title = "Aired")
        insertEpisode(
            episodeId = 1302L,
            seasonId = 1310L,
            showId = 13L,
            episodeNumber = 2L,
            title = "Tomorrow",
            firstAired = now + DAY_MILLIS,
        )
    }

    private fun insertShowWithTenAiredEpisodes() {
        insertShow(id = 12L, name = "Severance", status = "Returning Series")
        insertSeason(seasonId = 1210L, showId = 12L, seasonNumber = 1L, episodeCount = 10L)
        (1L..10L).forEach { episodeNumber ->
            insertEpisode(
                episodeId = 1200L + episodeNumber,
                seasonId = 1210L,
                showId = 12L,
                episodeNumber = episodeNumber,
                title = "Episode $episodeNumber",
            )
        }
    }

    private fun addTraktSyncedWatch(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        traktId: Long,
        watchedAt: Long = watchDate,
    ) {
        database.watchedEpisodesQueries.upsertFromTrakt(
            show_id = showIdByTraktId.getValue(showId),
            episode_id = null,
            season_number = seasonNumber,
            episode_number = episodeNumber,
            watched_at = watchedAt,
            trakt_id = traktId,
            synced_at = watchedAt,
            pending_action = "NOTHING",
        )
    }

    private fun insertShow4WithSpecials() {
        insertShow(id = 4, name = "Show with Specials")

        insertSeason(seasonId = 40L, showId = 4L, seasonNumber = 0L, title = "Specials", episodeCount = 1L)
        insertEpisode(episodeId = 400L, seasonId = 40L, showId = 4L, episodeNumber = 1L, title = "Christmas Special")

        insertSeason(seasonId = 41L, showId = 4L, seasonNumber = 1L, episodeCount = 1L)
        insertEpisode(episodeId = 401L, seasonId = 41L, showId = 4L, episodeNumber = 1L, title = "Regular Episode 1")
    }

    private companion object {
        private const val DAY_MILLIS = 86_400_000L
        private val RECENT_WATCH = LocalDate(2024, 5, 1).toEpochMillis()
        private val EARLIER_WATCH = LocalDate(2024, 4, 1).toEpochMillis()
        private val BACKDATED_WATCH = LocalDate(2019, 1, 1).toEpochMillis()
    }
}
