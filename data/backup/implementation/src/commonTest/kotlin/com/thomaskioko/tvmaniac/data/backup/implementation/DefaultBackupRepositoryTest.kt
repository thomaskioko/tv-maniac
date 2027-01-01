package com.thomaskioko.tvmaniac.data.backup.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.backup.api.BackupFormat
import com.thomaskioko.tvmaniac.data.backup.api.model.BackupFailure
import com.thomaskioko.tvmaniac.data.backup.api.model.BackupResult
import com.thomaskioko.tvmaniac.data.backup.testing.FakeBackupDestination
import com.thomaskioko.tvmaniac.data.backup.testing.FakeRestoredListWriter
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.db.DbTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.db.WatchStatus
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.syncstate.testing.FakeSyncObserver
import com.thomaskioko.tvmaniac.util.testing.FakeAppMetadata
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultBackupRepositoryTest : BaseDatabaseTest() {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private val datastoreRepository = FakeDatastoreRepository()
    private val destination = FakeBackupDestination()
    private val restoredListWriter = FakeRestoredListWriter()
    private lateinit var repository: DefaultBackupRepository
    private var showId: Id<ShowId> = Id(0L)

    @BeforeTest
    fun setUp() {
        repository = DefaultBackupRepository(
            database = database,
            datastoreRepository = datastoreRepository,
            dateTimeProvider = FakeDateTimeProvider(),
            appMetadata = FakeAppMetadata.DEFAULT,
            dispatchers = dispatchers,
            destination = destination,
            syncObserver = FakeSyncObserver(),
            restoredListWriter = restoredListWriter,
            transactionRunner = DbTransactionRunner(database),
        )
        showId = insertShow()
    }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should include the format version given a backup is created`() = runTest(testDispatcher) {
        val backup = repository.createBackup()

        backup.version shouldBe BackupFormat.VERSION
    }

    @Test
    fun `should include a followed show given it is followed`() = runTest(testDispatcher) {
        followShow()

        val backup = repository.createBackup()

        backup.shows shouldHaveSize 1
        backup.shows.first().tmdbId shouldBe BREAKING_BAD_TMDB_ID
        backup.shows.first().title shouldBe SHOW_TITLE
        backup.shows.first().followedAt.shouldNotBeNull()
    }

    @Test
    fun `should nest watched episodes under their show given episodes are watched`() = runTest(testDispatcher) {
        watchEpisode(season = 1, episode = 1)
        watchEpisode(season = 1, episode = 2)

        val backup = repository.createBackup()

        val episodes = backup.shows.single().watchedEpisodes
        episodes shouldHaveSize 2
        episodes.map { it.episode } shouldBe listOf(1L, 2L)
    }

    @Test
    fun `should exclude a show given its only follow is pending removal`() = runTest(testDispatcher) {
        followShow(pendingAction = PendingAction.DELETE)

        val backup = repository.createBackup()

        backup.shows.shouldBeEmpty()
    }

    @Test
    fun `should include when a show was dropped given the show is dropped`() = runTest(testDispatcher) {
        watchEpisode(season = 1, episode = 1)
        dropShow(pendingAction = PendingAction.UPLOAD)

        val backup = repository.createBackup()

        backup.shows.single().droppedAt shouldBe NOW
    }

    @Test
    fun `should include when a show was dropped given the dropped row has no pending action`() = runTest(testDispatcher) {
        watchEpisode(season = 1, episode = 1)
        dropShow(pendingAction = PendingAction.NOTHING)

        val backup = repository.createBackup()

        backup.shows.single().droppedAt shouldBe NOW
    }

    @Test
    fun `should write no drop time given the dropped row waits for delete`() = runTest(testDispatcher) {
        watchEpisode(season = 1, episode = 1)
        dropShow(pendingAction = PendingAction.DELETE)

        val backup = repository.createBackup()

        backup.shows.single().droppedAt.shouldBeNull()
    }

    @Test
    fun `should include a show given its only data is a dropped row waiting for upload`() = runTest(testDispatcher) {
        dropShow(pendingAction = PendingAction.UPLOAD)

        val backup = repository.createBackup()

        backup.shows.single().tmdbId shouldBe BREAKING_BAD_TMDB_ID
        backup.shows.single().droppedAt shouldBe NOW
    }

    @Test
    fun `should include the season and episode of a show given its only data is a dropped row`() = runTest(testDispatcher) {
        dropShow(pendingAction = PendingAction.NOTHING)
        insertSeason(seasonNumber = 1)
        insertEpisode(episodeNumber = 1)

        val backup = repository.createBackup()

        val show = backup.shows.single()
        show.droppedAt shouldBe NOW
        val season = show.seasons.single()
        season.tmdbId shouldBe SEASON_ID
        season.seasonNumber shouldBe 1L
        season.episodes.single().tmdbId shouldBe EPISODE_ID
        season.episodes.single().episodeNumber shouldBe 1L
    }

    @Test
    fun `should exclude a show given its only data is a dropped row waiting for delete`() = runTest(testDispatcher) {
        dropShow(pendingAction = PendingAction.DELETE)

        val backup = repository.createBackup()

        backup.shows.shouldBeEmpty()
    }

    @Test
    fun `should write no drop time given the show is not dropped`() = runTest(testDispatcher) {
        followShow()

        val backup = repository.createBackup()

        backup.shows.single().droppedAt.shouldBeNull()
    }

    @Test
    fun `should include watch status and rating given both are set`() = runTest(testDispatcher) {
        followShow()
        database.showWatchStatusQueries.upsert(
            showId = showId,
            status = WatchStatus.COMPLETED,
            lastWatchedAt = NOW,
            lastSyncedAt = NOW,
        )
        database.ratingsQueries.upsertShowUserRating(showId, 9L, NOW, PendingAction.NOTHING.value)

        val backup = repository.createBackup()

        backup.shows.single().watchStatus shouldBe "COMPLETED"
        backup.shows.single().rating.shouldNotBeNull().value shouldBe 9L
    }

    @Test
    fun `should include a custom list and its members given lists exist`() = runTest(testDispatcher) {
        addShowToList(listId = 42L, listName = "Comfort watches", traktId = TRAKT_ID)

        val backup = repository.createBackup()

        val list = backup.lists.single()
        list.name shouldBe "Comfort watches"
        list.shows.single().tmdbId shouldBe BREAKING_BAD_TMDB_ID
    }

    @Test
    fun `should leave out a member pending removal given a list is exported`() = runTest(testDispatcher) {
        val localListId = addShowToList(listId = 42L, listName = "Comfort watches", traktId = TRAKT_ID)
        database.listShowsQueries.updatePendingAction(PendingAction.DELETE.value, localListId, Id<TmdbId>(BREAKING_BAD_TMDB_ID))

        val backup = repository.createBackup()

        backup.lists.single().shows.shouldBeEmpty()
    }

    @Test
    fun `should write no list id and no trakt id given a list is serialized`() = runTest(testDispatcher) {
        addShowToList(listId = 42L, listName = "Comfort watches", traktId = TRAKT_ID)

        val contents = BackupJson.encode(repository.createBackup())

        contents shouldContain "Comfort watches"
        contents shouldNotContain "\"$TRAKT_ID\""
        contents shouldNotContain "listId"
        contents shouldNotContain "slug"
    }

    @Test
    fun `should write no local row id given a backup is serialized`() = runTest(testDispatcher) {
        followShow()
        watchEpisode(season = 1, episode = 1)
        database.showWatchStatusQueries.upsert(showId, WatchStatus.WATCHING, NOW, NOW)

        val contents = BackupJson.encode(repository.createBackup())

        contents shouldContain "\"tmdbId\":$BREAKING_BAD_TMDB_ID"
        contents shouldNotContain "showId"
        contents shouldNotContain "episodeId"
        contents shouldNotContain "seasonId"
    }

    @Test
    fun `should omit device state and subscription state given preferences are exported`() = runTest(testDispatcher) {
        val contents = BackupJson.encode(repository.createBackup())

        contents shouldNotContain "accountType"
        contents shouldNotContain "lastSyncTimestamp"
        contents shouldNotContain "lastTokenRefresh"
        contents shouldNotContain "notificationPermissionAsked"
        contents shouldNotContain "lastTraktUserId"
        contents shouldNotContain "debugMenuEnabled"
    }

    @Test
    fun `should include the What's New choice given it is switched off`() = runTest(testDispatcher) {
        datastoreRepository.saveWhatsNewEnabled(false)

        repository.createBackup().preferences.whatsNewEnabled shouldBe false
    }

    @Test
    fun `should include the header motion choice given it is switched off`() = runTest(testDispatcher) {
        datastoreRepository.saveHeaderMotionEnabled(false)

        repository.createBackup().preferences.headerMotionEnabled shouldBe false
    }

    @Test
    fun `should omit the seen highlights given the viewer has seen some`() = runTest(testDispatcher) {
        datastoreRepository.setSeenHighlights(setOf("Meet the cast | Tap a person to see their other shows."))

        BackupJson.encode(repository.createBackup()) shouldNotContain "Meet the cast"
    }

    @Test
    fun `should round trip given a backup is encoded and decoded`() = runTest(testDispatcher) {
        followShow()
        watchEpisode(season = 2, episode = 5)

        val backup = repository.createBackup()

        BackupJson.decode(BackupJson.encode(backup)) shouldBe backup
    }

    @Test
    fun `should report counts given the file is written and read back`() = runTest(testDispatcher) {
        followShow()
        watchEpisode(season = 1, episode = 1)

        val result = repository.writeBackup(LOCATION, FILE_NAME)

        result shouldBe BackupResult.Success(showCount = 1, episodeCount = 1)
        destination.contentsAt("$LOCATION/$FILE_NAME").shouldNotBeNull()
    }

    @Test
    fun `should report failure given the destination cannot be written`() = runTest(testDispatcher) {
        destination.setWriteException(IllegalStateException("no permission"))

        val result = repository.writeBackup(LOCATION, FILE_NAME)

        result.shouldBeInstanceOf<BackupResult.Failed>().reason shouldBe BackupFailure.WriteFailed
    }

    @Test
    fun `should report failure given the file reads back as something else`() = runTest(testDispatcher) {
        destination.setReadException(IllegalStateException("truncated"))

        val result = repository.writeBackup(LOCATION, FILE_NAME)

        result.shouldBeInstanceOf<BackupResult.Failed>().reason shouldBe BackupFailure.VerificationFailed
    }

    @Test
    fun `should exclude a rating given it is pending removal`() = runTest(testDispatcher) {
        followShow()
        database.ratingsQueries.upsertShowUserRating(showId, 7L, NOW, PendingAction.DELETE.value)

        val backup = repository.createBackup()

        backup.shows.single().rating.shouldBeNull()
    }

    private fun addShowToList(listId: Long, listName: String, traktId: Long): Long {
        showIdForTraktId(traktId = traktId, tmdbId = BREAKING_BAD_TMDB_ID)
        database.listsQueries.upsertByTraktId(listId, "comfort-watches", listName, null, 1, NOW.toString())
        val localListId = database.listsQueries.lastInsertRowId().executeAsOne()
        database.listShowsQueries.upsert(localListId, Id<TmdbId>(BREAKING_BAD_TMDB_ID), NOW.toString(), PendingAction.NOTHING.value)
        return localListId
    }

    private fun insertShow(): Id<ShowId> {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(BREAKING_BAD_TMDB_ID),
            name = SHOW_TITLE,
            overview = "overview",
            language = "en",
            year = "2008",
            ratings = 9.0,
            vote_count = 100,
            genres = emptyList(),
            status = "Ended",
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        return database.tvShowQueries.getShowIdByTmdbId(Id<TmdbId>(BREAKING_BAD_TMDB_ID)).executeAsOne()
    }

    private fun followShow(pendingAction: PendingAction = PendingAction.NOTHING) {
        database.followedShowsQueries.upsert(
            showId = showId,
            tmdbId = Id<TmdbId>(BREAKING_BAD_TMDB_ID),
            followedAt = NOW,
            pendingAction = pendingAction.value,
        )
    }

    private fun dropShow(pendingAction: PendingAction) {
        database.droppedShowsQueries.upsert(
            showId = showId,
            droppedAt = NOW,
            pendingAction = pendingAction.value,
        )
    }

    private fun insertSeason(seasonNumber: Long) {
        database.seasonsQueries.upsert(
            id = Id(SEASON_ID),
            show_id = showId,
            season_number = seasonNumber,
            episode_count = 1,
            title = "Season $seasonNumber",
            overview = null,
            image_url = null,
        )
    }

    private fun insertEpisode(episodeNumber: Long) {
        database.episodesQueries.upsert(
            id = Id(EPISODE_ID),
            season_id = Id(SEASON_ID),
            show_id = showId,
            title = "Episode $episodeNumber",
            overview = "overview",
            runtime = null,
            vote_count = 100,
            ratings = 8.0,
            episode_number = episodeNumber,
            image_url = null,
            first_aired = null,
        )
    }

    private fun watchEpisode(season: Long, episode: Long) {
        database.watchedEpisodesQueries.upsert(
            showId,
            null,
            season,
            episode,
            NOW,
            PendingAction.NOTHING.value,
        )
    }

    private companion object {
        private const val BREAKING_BAD_TMDB_ID = 1396L
        private const val TRAKT_ID = 1388L
        private const val SEASON_ID = 3572L
        private const val EPISODE_ID = 62085L
        private const val SHOW_TITLE = "Breaking Bad"
        private const val NOW = 1_700_000_000_000L
        private const val FILE_NAME = "tvmaniac-backup.json"
        private const val LOCATION = "content://downloads/backup.json"
    }
}
