package com.thomaskioko.tvmaniac.episodes.implementation

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiHttpException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiNetworkException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.db.GetEntriesByPendingAction
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.episodes.api.EpisodeWatchesDataSource
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeDao
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeEntry
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeSyncOperation
import com.thomaskioko.tvmaniac.episodes.api.WatchedShowBatch
import com.thomaskioko.tvmaniac.episodes.api.WatchedShowMetadata
import com.thomaskioko.tvmaniac.episodes.api.WatchedShowsPage
import com.thomaskioko.tvmaniac.episodes.implementation.dao.DefaultEpisodesDao
import com.thomaskioko.tvmaniac.episodes.implementation.dao.DefaultWatchedEpisodeDao
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.api.ReconciliationResult
import com.thomaskioko.tvmaniac.shows.api.ShowReconciler
import com.thomaskioko.tvmaniac.shows.api.ShowResolveOutcome
import com.thomaskioko.tvmaniac.syncactivity.api.model.ActivityType
import com.thomaskioko.tvmaniac.syncactivity.testing.FakeActivitySyncRepository
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.watchstatus.testing.FakeShowWatchStatusRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.yield
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultWatchedEpisodeSyncRepositoryTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val fakeDateTimeProvider = FakeDateTimeProvider()
    private val datastoreRepository = FakeDatastoreRepository()
    private val requestManagerRepository = FakeRequestManagerRepository()
    private val recordingDataSource = RecordingEpisodeWatchesDataSource()
    private val fakeShowReconciler = PassthroughShowReconciler()
    private val accountManager = FakeAccountManager().apply {
        setActiveProvider(SyncProviderSource.TRAKT)
    }
    private val syncRepository = FakeActivitySyncRepository()

    private lateinit var dao: DefaultWatchedEpisodeDao
    private lateinit var defaultWatchedEpisodeSyncRepository: DefaultWatchedEpisodeSyncRepository
    private var showId: Id<ShowId> = Id(0L)

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        addShow()
        dao = DefaultWatchedEpisodeDao(database, showIdResolver, dispatchers, fakeDateTimeProvider)
        defaultWatchedEpisodeSyncRepository = createRepository(dao)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should hard-delete pending DELETE row after pushing to Trakt`() = runTest {
        addPendingDelete(seasonNumber = 1L, episodeNumber = 1L, traktId = 999L)

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.removed shouldContainExactly listOf(1L to 1L)
        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldBeNull()
    }

    @Test
    fun `should hard-delete both synced and unsynced rows after pushing deletes`() = runTest {
        addPendingDelete(seasonNumber = 1L, episodeNumber = 1L, traktId = 555L)
        addPendingDelete(seasonNumber = 1L, episodeNumber = 2L, traktId = null)

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.removed shouldContainExactlyInAnyOrder listOf(1L to 1L, 1L to 2L)
        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldBeNull()
        readRow(seasonNumber = 1L, episodeNumber = 2L).shouldBeNull()
    }

    @Test
    fun `should send the removal of a watch with no episode link given its episode is marked unwatched`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addSyncedWatch(seasonNumber = 1L, episodeNumber = 1L, traktId = 999L)

        dao.markAsUnwatched(showId = SHOW_ID, episodeId = 101L, includeSpecials = false)
        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.removed shouldContainExactly listOf(1L to 1L)
        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldBeNull()
    }

    @Test
    fun `should send the removal of a watch given the app sent it before`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L)
        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        dao.markAsUnwatched(showId = SHOW_ID, episodeId = 101L, includeSpecials = false)
        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.removed shouldContainExactly listOf(1L to 1L)
        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldBeNull()
    }

    @Test
    fun `should send the removal of a sent watch given it is marked again before the second unmark`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L)
        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        dao.markAsUnwatched(showId = SHOW_ID, episodeId = 101L, includeSpecials = false)
        dao.markAsWatched(
            showId = SHOW_ID,
            episodeId = 101L,
            seasonNumber = 1L,
            episodeNumber = 1L,
            includeSpecials = false,
        )
        dao.markAsUnwatched(showId = SHOW_ID, episodeId = 101L, includeSpecials = false)
        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.removed shouldContainExactly listOf(1L to 1L)
    }

    @Test
    fun `should send the removal of a watch given it is unmarked while its first upload runs`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L)
        recordingDataSource.setDuringAdd {
            dao.markAsUnwatched(showId = SHOW_ID, episodeId = 101L, includeSpecials = false)
        }

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()
        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.removed shouldContainExactly listOf(1L to 1L)
        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldBeNull()
    }

    @Test
    fun `should send the new date given the date is changed while the first upload runs`() = runTest {
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L)
        recordingDataSource.setDuringAdd {
            recordingDataSource.setDuringAdd {}
            dao.updateWatchedDate(
                showId = SHOW_ID,
                seasonNumber = 1L,
                episodeNumber = 1L,
                includeSpecials = false,
                watchedAt = PAST_MILLIS,
            )
        }

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()
        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.uploaded.last().single().watchedAt shouldBe Instant.fromEpochMilliseconds(PAST_MILLIS)
        readRow(seasonNumber = 1L, episodeNumber = 1L)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.NOTHING.value
    }

    @Test
    fun `should upload the new watch given the episode is marked again while its removal runs`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addPendingDelete(seasonNumber = 1L, episodeNumber = 1L, traktId = null)
        recordingDataSource.setDuringRemove {
            dao.markAsWatched(
                showId = SHOW_ID,
                episodeId = 101L,
                seasonNumber = 1L,
                episodeNumber = 1L,
                includeSpecials = false,
            )
        }

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()
        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.uploaded.size shouldBe 1
        readRow(seasonNumber = 1L, episodeNumber = 1L)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.NOTHING.value
    }

    @Test
    fun `should queue no removal given the provider skipped the upload`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L)
        recordingDataSource.skippedAddShowIds = setOf(SHOW_ID)
        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        dao.markAsUnwatched(showId = SHOW_ID, episodeId = 101L, includeSpecials = false)

        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldBeNull()
    }

    @Test
    fun `should queue no removal given the date is changed while the provider skips the upload`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L)
        recordingDataSource.skippedAddShowIds = setOf(SHOW_ID)
        recordingDataSource.skippedRemoveShowIds = setOf(SHOW_ID)
        recordingDataSource.setDuringAdd {
            recordingDataSource.setDuringAdd {}
            dao.updateWatchedDate(
                showId = SHOW_ID,
                seasonNumber = 1L,
                episodeNumber = 1L,
                includeSpecials = false,
                watchedAt = PAST_MILLIS,
            )
        }
        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        dao.markAsUnwatched(showId = SHOW_ID, episodeId = 101L, includeSpecials = false)

        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldBeNull()
    }

    @Test
    fun `should queue no removal given the episode is unmarked while the provider skips the upload`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L)
        recordingDataSource.skippedAddShowIds = setOf(SHOW_ID)
        recordingDataSource.skippedRemoveShowIds = setOf(SHOW_ID)
        recordingDataSource.setDuringAdd {
            dao.markAsUnwatched(showId = SHOW_ID, episodeId = 101L, includeSpecials = false)
        }

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldBeNull()
    }

    @Test
    fun `should queue a removal given the upload of the watch failed`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L)
        recordingDataSource.addError = IllegalStateException("Trakt: request timed out")
        shouldThrow<IllegalStateException> {
            defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()
        }

        dao.markAsUnwatched(showId = SHOW_ID, episodeId = 101L, includeSpecials = false)

        readRow(seasonNumber = 1L, episodeNumber = 1L)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.DELETE.value
    }

    @Test
    fun `should queue a removal given the provider skips a second upload of a sent watch`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L)
        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()
        dao.markAsWatched(
            showId = SHOW_ID,
            episodeId = 101L,
            seasonNumber = 1L,
            episodeNumber = 1L,
            includeSpecials = false,
        )
        recordingDataSource.skippedAddShowIds = setOf(SHOW_ID)
        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        dao.markAsUnwatched(showId = SHOW_ID, episodeId = 101L, includeSpecials = false)

        readRow(seasonNumber = 1L, episodeNumber = 1L)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.DELETE.value
    }

    @Test
    fun `should send no upload given the episode is unmarked before the upload starts`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L)
        val repository = createRepository(
            dao = object : WatchedEpisodeDao by dao {
                override suspend fun startUploads(): List<GetEntriesByPendingAction> {
                    dao.markAsUnwatched(showId = SHOW_ID, episodeId = 101L, includeSpecials = false)
                    return dao.startUploads()
                }
            },
        )

        repository.syncPendingEpisodes()

        recordingDataSource.uploaded.shouldBeEmpty()
        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldBeNull()
    }

    @Test
    fun `should send no removal given a watch that was never sent is marked again before the uploads start`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addPendingDelete(seasonNumber = 1L, episodeNumber = 1L, traktId = null)
        val repository = createRepository(
            dao = object : WatchedEpisodeDao by dao {
                override suspend fun startUploads(): List<GetEntriesByPendingAction> {
                    dao.markAsWatched(
                        showId = SHOW_ID,
                        episodeId = 101L,
                        seasonNumber = 1L,
                        episodeNumber = 1L,
                        includeSpecials = false,
                    )
                    return dao.startUploads()
                }
            },
        )

        repository.syncAllWatchedEpisodes(forceRefresh = true)

        recordingDataSource.uploaded.size shouldBe 1
        recordingDataSource.removed.shouldBeEmpty()
    }

    @Test
    fun `should record the send time given a pending update is sent`() = runTest {
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = null)

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        database.watchedEpisodesQueries.getWatchedEpisodes(showId)
            .executeAsList()
            .single()
            .synced_at shouldBe fakeDateTimeProvider.nowMillis()
    }

    @Test
    fun `should send a removal then an add and settle the row given a pending update`() = runTest {
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = 555L)

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.operations shouldContainExactly listOf("remove", "add")
        readRow(seasonNumber = 1L, episodeNumber = 1L)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.NOTHING.value
    }

    @Test
    fun `should queue only the rewatches of the episode again given its date change is sent`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 2L, episodeTraktId = null)
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = 555L)
        addSentRewatches(episodeIds = listOf(101L, 102L))

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        unsentRewatches() shouldContainExactly listOf(1L to 1L)
    }

    @Test
    fun `should queue a restored rewatch again given the date change of its episode is sent`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = 555L)
        addSentRewatches(episodeIds = listOf(101L), providerSessionId = -1L)

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        unsentRewatches() shouldContainExactly listOf(1L to 1L)
    }

    @Test
    fun `should queue the rewatches again given the add fails after the removal lands`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = 555L)
        addSentRewatches(episodeIds = listOf(101L))
        recordingDataSource.addError = IllegalStateException("Trakt: failed to add episode history")

        shouldThrow<IllegalStateException> {
            defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()
        }

        unsentRewatches() shouldContainExactly listOf(1L to 1L)
    }

    @Test
    fun `should keep the rewatches sent given the source skips the removal`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = 555L)
        addSentRewatches(episodeIds = listOf(101L))
        recordingDataSource.skippedRemoveShowIds += SHOW_ID

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        unsentRewatches().shouldBeEmpty()
    }

    @Test
    fun `should keep the rewatches sent given the provider holds them in its own session`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = 555L)
        addSentRewatches(episodeIds = listOf(101L), providerSessionId = 42L)

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        unsentRewatches().shouldBeEmpty()
    }

    @Test
    fun `should leave the update outstanding given the add fails after the removal lands`() = runTest {
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = 555L)
        recordingDataSource.addError = IllegalStateException("Simkl: failed to add episode history")

        shouldThrow<IllegalStateException> {
            defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()
        }

        recordingDataSource.operations shouldContainExactly listOf("remove", "add")
        readRow(seasonNumber = 1L, episodeNumber = 1L)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.UPDATE.value
    }

    @Test
    fun `should defer the bulk pull given an update is outstanding`() = runTest {
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = 555L)

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        recordingDataSource.operations shouldContainExactly listOf("remove", "add")
        recordingDataSource.getAllWatchedShowsCalls.shouldBeEmpty()
    }

    @Test
    fun `should upload pending entries exactly once given concurrent pending pushes`() = runTest {
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L)

        launch { defaultWatchedEpisodeSyncRepository.syncPendingEpisodes() }
        launch { defaultWatchedEpisodeSyncRepository.syncPendingEpisodes() }
        advanceUntilIdle()

        recordingDataSource.uploaded.size shouldBe 1
        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldNotBeNull().pending_action shouldBe WatchedEpisodeSyncOperation.NOTHING.value
    }

    @Test
    fun `should upload pending episode with the tmdb id given the show has no trakt id`() = runTest {
        val simklOnlyShowId = addShowWithoutTraktId(tmdbId = SIMKL_SHOW_ID)
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L, forShowId = simklOnlyShowId)

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.uploaded.single().single().showId shouldBe SIMKL_SHOW_ID
        readRow(seasonNumber = 1L, episodeNumber = 1L, forShowId = simklOnlyShowId)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.NOTHING.value
    }

    @Test
    fun `should upload pending episode with the tmdb id given the show has a trakt id`() = runTest {
        val traktShowId = addAnotherShow(tmdbId = THIRD_SHOW_ID, traktId = THIRD_SHOW_TRAKT_ID)
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L, forShowId = traktShowId)

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.uploaded.single().single().showId shouldBe THIRD_SHOW_ID
    }

    @Test
    fun `should keep the upload pending given the source skips the show`() = runTest {
        val skippedShowId = addShowWithoutTraktId(tmdbId = SIMKL_SHOW_ID)
        recordingDataSource.skippedAddShowIds = setOf(SIMKL_SHOW_ID)
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L, forShowId = skippedShowId)
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L)

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        readRow(seasonNumber = 1L, episodeNumber = 1L, forShowId = skippedShowId)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.UPLOAD.value
        readRow(seasonNumber = 1L, episodeNumber = 1L)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.NOTHING.value
    }

    @Test
    fun `should keep the update pending given the source skips the show`() = runTest {
        val skippedShowId = addShowWithoutTraktId(tmdbId = SIMKL_SHOW_ID)
        recordingDataSource.skippedRemoveShowIds = setOf(SIMKL_SHOW_ID)
        recordingDataSource.skippedAddShowIds = setOf(SIMKL_SHOW_ID)
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = null, forShowId = skippedShowId)
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = 555L)

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        readRow(seasonNumber = 1L, episodeNumber = 1L, forShowId = skippedShowId)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.UPDATE.value
        readRow(seasonNumber = 1L, episodeNumber = 1L)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.NOTHING.value
    }

    @Test
    fun `should keep the update pending given the source removes the show but skips the add`() = runTest {
        val skippedShowId = addShowWithoutTraktId(tmdbId = SIMKL_SHOW_ID)
        recordingDataSource.skippedAddShowIds = setOf(SIMKL_SHOW_ID)
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = null, forShowId = skippedShowId)
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = 555L)

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.operations shouldContainExactly listOf("remove", "add")
        readRow(seasonNumber = 1L, episodeNumber = 1L, forShowId = skippedShowId)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.UPDATE.value
        readRow(seasonNumber = 1L, episodeNumber = 1L)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.NOTHING.value
    }

    @Test
    fun `should send no new play for a show given the provider skips the removal of that show`() = runTest {
        val skippedShowId = addShowWithoutTraktId(tmdbId = SIMKL_SHOW_ID)
        recordingDataSource.skippedRemoveShowIds = setOf(SIMKL_SHOW_ID)
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = null, forShowId = skippedShowId)
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = 555L)

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.operations shouldContainExactly listOf("remove", "add")
        recordingDataSource.uploaded.flatten().map { it.showId } shouldContainExactly listOf(SHOW_ID)
        readRow(seasonNumber = 1L, episodeNumber = 1L, forShowId = skippedShowId)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.UPDATE.value
        readRow(seasonNumber = 1L, episodeNumber = 1L)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.NOTHING.value
    }

    @Test
    fun `should keep the delete row given the source skips the show`() = runTest {
        val skippedShowId = addShowWithoutTraktId(tmdbId = SIMKL_SHOW_ID)
        recordingDataSource.skippedRemoveShowIds = setOf(SIMKL_SHOW_ID)
        addPendingDelete(seasonNumber = 1L, episodeNumber = 1L, traktId = null, forShowId = skippedShowId)
        addPendingDelete(seasonNumber = 1L, episodeNumber = 1L, traktId = 555L)

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        readRow(seasonNumber = 1L, episodeNumber = 1L, forShowId = skippedShowId)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.DELETE.value
        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldBeNull()
    }

    @Test
    fun `should not defer the bulk pull given the source skips every outstanding removal`() = runTest {
        val skippedShowId = addShowWithoutTraktId(tmdbId = SIMKL_SHOW_ID)
        recordingDataSource.skippedRemoveShowIds = setOf(SIMKL_SHOW_ID)
        addPendingDelete(seasonNumber = 1L, episodeNumber = 1L, traktId = null, forShowId = skippedShowId)

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        recordingDataSource.getAllWatchedShowsCalls.shouldNotBeEmpty()
    }

    @Test
    fun `should persist watched episodes in db given bulk sync batch carries tmdb boundary id`() = runTest {
        recordingDataSource.batchesToReturn = listOf(
            WatchedShowBatch(
                tmdbId = SHOW_ID,
                imdbId = null,
                title = null,
                providerShowId = null,
                episodes = listOf(
                    WatchedEpisodeEntry(
                        showId = SHOW_ID,
                        episodeId = null,
                        seasonNumber = 1L,
                        episodeNumber = 1L,
                        watchedAt = Instant.fromEpochMilliseconds(fakeDateTimeProvider.nowMillis()),
                        pendingAction = PendingAction.NOTHING,
                    ),
                    WatchedEpisodeEntry(
                        showId = SHOW_ID,
                        episodeId = null,
                        seasonNumber = 1L,
                        episodeNumber = 2L,
                        watchedAt = Instant.fromEpochMilliseconds(fakeDateTimeProvider.nowMillis()),
                        pendingAction = PendingAction.NOTHING,
                    ),
                ),
            ),
        )
        requestManagerRepository.requestValid = false
        syncRepository.setRemoteTimestamp(
            activityType = ActivityType.EPISODES_WATCHED,
            instant = kotlin.time.Clock.System.now(),
        )

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldNotBeNull()
        readRow(seasonNumber = 1L, episodeNumber = 2L).shouldNotBeNull()
    }

    @Test
    fun `should drop bulk sync batch given show has no tmdb id in the boundary`() = runTest {
        recordingDataSource.batchesToReturn = listOf(
            WatchedShowBatch(
                tmdbId = null,
                imdbId = null,
                title = null,
                providerShowId = null,
                episodes = listOf(
                    WatchedEpisodeEntry(
                        showId = 0L,
                        episodeId = null,
                        seasonNumber = 1L,
                        episodeNumber = 1L,
                        watchedAt = Instant.fromEpochMilliseconds(fakeDateTimeProvider.nowMillis()),
                        pendingAction = PendingAction.NOTHING,
                    ),
                ),
            ),
        )
        requestManagerRepository.requestValid = false
        syncRepository.setRemoteTimestamp(
            activityType = ActivityType.EPISODES_WATCHED,
            instant = kotlin.time.Clock.System.now(),
        )

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        database.watchedEpisodesQueries.getWatchedEpisodes(showId).executeAsList().size shouldBe 0
    }

    @Test
    fun `should keep the checkpoint and throw given the TMDB lookup of a show fails`() = runTest {
        val lookupFailure = IllegalStateException("TMDB HTTP 500")
        val failingRepository = DefaultWatchedEpisodeSyncRepository(
            dao = dao,
            episodesDao = DefaultEpisodesDao(
                database = database,
                showIdResolver = showIdResolver,
                dispatchers = dispatchers,
                dateTimeProvider = fakeDateTimeProvider,
            ),
            activeSource = { recordingDataSource },
            accountManager = accountManager,
            datastoreRepository = datastoreRepository,
            lastRequestStore = EpisodeWatchesLastRequestStore(requestManagerRepository),
            syncRepository = syncRepository,
            logger = NoOpLogger,
            watchStatusRepository = FakeShowWatchStatusRepository(),
            showReconciler = FailingShowReconciler(lookupFailure),
        )
        recordingDataSource.batchesToReturn = listOf(watchedBatch(tmdbId = SHOW_ID))
        requestManagerRepository.requestValid = false
        syncRepository.setRemoteTimestamp(
            activityType = ActivityType.EPISODES_WATCHED,
            instant = kotlin.time.Clock.System.now(),
        )

        val thrown = shouldThrow<IllegalStateException> {
            failingRepository.syncAllWatchedEpisodes(forceRefresh = true)
        }

        thrown.cause shouldBe lookupFailure

        database.watchedEpisodesQueries.getWatchedEpisodes(showId).executeAsList().size shouldBe 0
        syncRepository.markSyncedToCalls().size shouldBe 0
    }

    @Test
    fun `should move the checkpoint given the watched show has no ids`() = runTest {
        recordingDataSource.batchesToReturn = listOf(
            watchedBatch(tmdbId = SHOW_ID).copy(tmdbId = null),
        )
        requestManagerRepository.requestValid = false
        syncRepository.setRemoteTimestamp(
            activityType = ActivityType.EPISODES_WATCHED,
            instant = kotlin.time.Clock.System.now(),
        )

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        syncRepository.markSyncedToCalls().size shouldBe 1
    }

    @Test
    fun `should import the shows on the next page given the first page lost a show in the mapping`() = runTest {
        val otherShowId = addAnotherShow(tmdbId = THIRD_SHOW_ID, traktId = THIRD_SHOW_TRAKT_ID)
        recordingDataSource.setWatchedShowsPage(
            page = 1,
            watchedShowsPage = WatchedShowsPage(
                shows = List(99) { watchedBatch(tmdbId = SHOW_ID, episodeNumbers = emptyList()) },
                providerShowCount = 100,
                pageCount = 2,
            ),
        )
        recordingDataSource.setWatchedShowsPage(
            page = 2,
            watchedShowsPage = WatchedShowsPage(shows = listOf(watchedBatch(tmdbId = THIRD_SHOW_ID)), pageCount = 2),
        )
        startImport()

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        readRow(seasonNumber = 1L, episodeNumber = 1L, forShowId = otherShowId).shouldNotBeNull()
    }

    @Test
    fun `should import the shows on the next page given the mapping removed the one show of the first page`() = runTest {
        val otherShowId = addAnotherShow(tmdbId = THIRD_SHOW_ID, traktId = THIRD_SHOW_TRAKT_ID)
        recordingDataSource.setWatchedShowsPage(
            page = 1,
            watchedShowsPage = WatchedShowsPage(shows = emptyList(), providerShowCount = 1, pageCount = 2),
        )
        recordingDataSource.setWatchedShowsPage(
            page = 2,
            watchedShowsPage = WatchedShowsPage(shows = listOf(watchedBatch(tmdbId = THIRD_SHOW_ID)), pageCount = 2),
        )
        startImport()

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        readRow(seasonNumber = 1L, episodeNumber = 1L, forShowId = otherShowId).shouldNotBeNull()
    }

    @Test
    fun `should request the next page given no page count and a full page before the mapping`() = runTest {
        recordingDataSource.setWatchedShowsPage(
            page = 1,
            watchedShowsPage = WatchedShowsPage(
                shows = List(99) { watchedBatch(tmdbId = SHOW_ID, episodeNumbers = emptyList()) },
                providerShowCount = 100,
            ),
        )
        startImport()

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        recordingDataSource.getAllWatchedShowsCalls shouldContainExactly listOf(1, 2)
    }

    @Test
    fun `should not request the next page given no page count and fewer shows than the limit`() = runTest {
        recordingDataSource.setWatchedShowsPage(
            page = 1,
            watchedShowsPage = WatchedShowsPage(
                shows = List(50) { watchedBatch(tmdbId = SHOW_ID, episodeNumbers = emptyList()) },
                providerShowCount = 99,
            ),
        )
        startImport()

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        recordingDataSource.getAllWatchedShowsCalls shouldContainExactly listOf(1)
    }

    @Test
    fun `should not request a page after the last page given a full last page`() = runTest {
        recordingDataSource.setWatchedShowsPage(
            page = 1,
            watchedShowsPage = WatchedShowsPage(
                shows = List(100) { watchedBatch(tmdbId = SHOW_ID, episodeNumbers = emptyList()) },
                pageCount = 1,
            ),
        )
        startImport()

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        recordingDataSource.getAllWatchedShowsCalls shouldContainExactly listOf(1)
    }

    @Test
    fun `should stop at an empty page given Trakt names more pages`() = runTest {
        recordingDataSource.setWatchedShowsPage(
            page = 1,
            watchedShowsPage = WatchedShowsPage(shows = emptyList<WatchedShowBatch>(), pageCount = 5),
        )
        startImport()

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        recordingDataSource.getAllWatchedShowsCalls shouldContainExactly listOf(1)
    }

    @Test
    fun `should skip unchanged show given bulk sync batch carries same last updated timestamp`() = runTest {
        requestManagerRepository.requestValid = false
        syncRepository.setRemoteTimestamp(
            activityType = ActivityType.EPISODES_WATCHED,
            instant = kotlin.time.Clock.System.now(),
        )
        val remoteUpdatedAt = Instant.fromEpochMilliseconds(PAST_MILLIS)
        recordingDataSource.batchesToReturn = listOf(
            watchedBatch(tmdbId = SHOW_ID, episodeNumbers = listOf(1L), lastUpdatedAt = remoteUpdatedAt),
        )
        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        recordingDataSource.batchesToReturn = listOf(
            watchedBatch(tmdbId = SHOW_ID, episodeNumbers = listOf(1L, 2L), lastUpdatedAt = remoteUpdatedAt),
        )
        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldNotBeNull()
        readRow(seasonNumber = 1L, episodeNumber = 2L).shouldBeNull()
    }

    @Test
    fun `should process show given bulk sync batch carries newer last updated timestamp`() = runTest {
        requestManagerRepository.requestValid = false
        syncRepository.setRemoteTimestamp(
            activityType = ActivityType.EPISODES_WATCHED,
            instant = kotlin.time.Clock.System.now(),
        )
        recordingDataSource.batchesToReturn = listOf(
            watchedBatch(
                tmdbId = SHOW_ID,
                episodeNumbers = listOf(1L),
                lastUpdatedAt = Instant.fromEpochMilliseconds(PAST_MILLIS),
            ),
        )
        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        recordingDataSource.batchesToReturn = listOf(
            watchedBatch(
                tmdbId = SHOW_ID,
                episodeNumbers = listOf(1L, 2L),
                lastUpdatedAt = Instant.fromEpochMilliseconds(PAST_MILLIS + 1_000L),
            ),
        )
        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        readRow(seasonNumber = 1L, episodeNumber = 2L).shouldNotBeNull()
    }

    @Test
    fun `should always process show given bulk sync batch carries no last updated timestamp`() = runTest {
        requestManagerRepository.requestValid = false
        syncRepository.setRemoteTimestamp(
            activityType = ActivityType.EPISODES_WATCHED,
            instant = kotlin.time.Clock.System.now(),
        )
        recordingDataSource.batchesToReturn = listOf(
            watchedBatch(tmdbId = SHOW_ID, episodeNumbers = listOf(1L)),
        )
        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        recordingDataSource.batchesToReturn = listOf(
            watchedBatch(tmdbId = SHOW_ID, episodeNumbers = listOf(1L, 2L)),
        )
        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)

        readRow(seasonNumber = 1L, episodeNumber = 2L).shouldNotBeNull()
    }

    @Test
    fun `should keep syncing remaining shows and hold checkpoint given one show fails during bulk sync`() = runTest {
        val thirdShowId = addAnotherShow(tmdbId = THIRD_SHOW_ID, traktId = THIRD_SHOW_TRAKT_ID)
        val throwingRepository = DefaultWatchedEpisodeSyncRepository(
            dao = dao,
            episodesDao = DefaultEpisodesDao(database, showIdResolver, dispatchers, fakeDateTimeProvider),
            activeSource = { recordingDataSource },
            accountManager = accountManager,
            datastoreRepository = datastoreRepository,
            lastRequestStore = EpisodeWatchesLastRequestStore(requestManagerRepository),
            syncRepository = syncRepository,
            logger = NoOpLogger,
            watchStatusRepository = FakeShowWatchStatusRepository(),
            showReconciler = ThrowingShowReconciler(failForTmdbId = POISONED_SHOW_ID),
        )
        recordingDataSource.batchesToReturn = listOf(
            watchedBatch(tmdbId = SHOW_ID),
            watchedBatch(tmdbId = POISONED_SHOW_ID),
            watchedBatch(tmdbId = THIRD_SHOW_ID),
        )
        requestManagerRepository.requestValid = false
        syncRepository.setRemoteTimestamp(
            activityType = ActivityType.EPISODES_WATCHED,
            instant = kotlin.time.Clock.System.now(),
        )

        shouldThrow<IllegalStateException> {
            throwingRepository.syncAllWatchedEpisodes(forceRefresh = true)
        }

        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldNotBeNull()
        readRow(seasonNumber = 1L, episodeNumber = 1L, forShowId = thirdShowId).shouldNotBeNull()
        syncRepository.markSyncedToCalls().size shouldBe 0
    }

    @Test
    fun `should fetch per-show watches on open when bulk ran recently but show was never per-show synced`() = runTest {
        requestManagerRepository.requestValid = true
        requestManagerRepository.requestExpired = true
        recordingDataSource.showWatchesToReturn = listOf(
            WatchedEpisodeEntry(
                showId = SHOW_ID,
                episodeId = null,
                seasonNumber = 1L,
                episodeNumber = 1L,
                watchedAt = Instant.fromEpochMilliseconds(fakeDateTimeProvider.nowMillis()),
                pendingAction = PendingAction.NOTHING,
            ),
        )

        defaultWatchedEpisodeSyncRepository.syncShowEpisodeWatches(showId = SHOW_ID, forceRefresh = false)

        recordingDataSource.getShowEpisodeWatchesCalls shouldContainExactly listOf(SHOW_ID)
        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldNotBeNull()
    }

    @Test
    fun `should throw an error that maps to a network error and not count the show as fresh given its episodes fail to download`() = runTest {
        requestManagerRepository.requestExpired = true
        recordingDataSource.showWatchesError = ApiNetworkException(
            kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity,
            message = "No internet connection",
        )

        val failure = shouldThrow<Exception> {
            defaultWatchedEpisodeSyncRepository.syncShowEpisodeWatches(showId = SHOW_ID, forceRefresh = false)
        }

        failure.toSyncError().shouldBeInstanceOf<SyncError.Retryable.NetworkError>()
        requestManagerRepository.upsertCalled shouldBe false
    }

    @Test
    fun `should keep the upload pending and throw an error for the 401 given the upload is rejected`() = runTest {
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L)
        recordingDataSource.addError = ApiHttpException(code = 401, message = "HTTP 401")

        val failure = shouldThrow<ApiHttpException> { defaultWatchedEpisodeSyncRepository.syncPendingEpisodes() }

        failure.toSyncError().shouldBeInstanceOf<SyncError.Permanent.AuthenticationFailed>()
        readRow(seasonNumber = 1L, episodeNumber = 1L)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.UPLOAD.value
    }

    @Test
    fun `should remove a locally-watched episode the provider no longer reports on per-show sync`() = runTest {
        addEpisode(seasonId = 100L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = 555L)
        addEpisode(seasonId = 100L, seasonNumber = 1L, episodeNumber = 2L, episodeTraktId = 556L)
        addSyncedWatch(seasonNumber = 1L, episodeNumber = 1L, traktId = 555L)
        addSyncedWatch(seasonNumber = 1L, episodeNumber = 2L, traktId = 556L)
        recordingDataSource.showWatchesToReturn = listOf(
            WatchedEpisodeEntry(
                showId = SHOW_ID,
                episodeId = null,
                seasonNumber = 1L,
                episodeNumber = 1L,
                watchedAt = Instant.fromEpochMilliseconds(PAST_MILLIS),
                pendingAction = PendingAction.NOTHING,
            ),
        )

        defaultWatchedEpisodeSyncRepository.syncShowEpisodeWatches(showId = SHOW_ID, forceRefresh = true)

        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldNotBeNull()
        readRow(seasonNumber = 1L, episodeNumber = 2L).shouldBeNull()
    }

    @Test
    fun `should keep an episode unwatched given its removal is sent while the show downloads`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addSyncedWatch(seasonNumber = 1L, episodeNumber = 1L, traktId = 999L)
        dao.markAsUnwatched(showId = SHOW_ID, episodeId = 101L, includeSpecials = false)
        recordingDataSource.showWatchesToReturn = listOf(remoteWatch(episodeNumber = 1L))

        syncPendingDuringShowDownload()

        recordingDataSource.removed shouldContainExactly listOf(1L to 1L)
        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldBeNull()
    }

    @Test
    fun `should keep a new watch given it is uploaded while the show downloads`() = runTest {
        addPendingUpload(seasonNumber = 1L, episodeNumber = 2L)
        recordingDataSource.showWatchesToReturn = listOf(remoteWatch(episodeNumber = 1L))

        syncPendingDuringShowDownload()

        recordingDataSource.uploaded.size shouldBe 1
        readRow(seasonNumber = 1L, episodeNumber = 2L).shouldNotBeNull()
    }

    @Test
    fun `should replace the old play given the episode is marked again before its removal is sent`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addSyncedWatch(seasonNumber = 1L, episodeNumber = 1L, traktId = 999L)
        dao.markAsUnwatched(showId = SHOW_ID, episodeId = 101L, includeSpecials = false)
        dao.markAsWatched(
            showId = SHOW_ID,
            episodeId = 101L,
            seasonNumber = 1L,
            episodeNumber = 1L,
            includeSpecials = false,
        )

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.operations shouldContainExactly listOf("remove", "add")
        recordingDataSource.removed shouldContainExactly listOf(1L to 1L)
        recordingDataSource.uploaded.flatten().map { it.seasonNumber to it.episodeNumber } shouldContainExactly listOf(1L to 1L)
        readRow(seasonNumber = 1L, episodeNumber = 1L)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.NOTHING.value
    }

    @Test
    fun `should replace the old play given the episode is marked two times before its removal is sent`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addSyncedWatch(seasonNumber = 1L, episodeNumber = 1L, traktId = 999L)
        dao.markAsUnwatched(showId = SHOW_ID, episodeId = 101L, includeSpecials = false)
        repeat(2) {
            dao.markAsWatched(
                showId = SHOW_ID,
                episodeId = 101L,
                seasonNumber = 1L,
                episodeNumber = 1L,
                includeSpecials = false,
            )
        }

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.operations shouldContainExactly listOf("remove", "add")
        recordingDataSource.uploaded.flatten().map { it.seasonNumber to it.episodeNumber } shouldContainExactly listOf(1L to 1L)
        readRow(seasonNumber = 1L, episodeNumber = 1L)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.NOTHING.value
    }

    @Test
    fun `should replace the old play given the episode is marked again with the same date while an upload runs`() = runTest {
        addEpisode(seasonId = 1L, seasonNumber = 1L, episodeNumber = 1L, episodeTraktId = null)
        addSyncedWatch(seasonNumber = 1L, episodeNumber = 1L, traktId = 999L)
        val markWithSameDate = suspend {
            dao.markAsWatched(
                showId = SHOW_ID,
                episodeId = 101L,
                seasonNumber = 1L,
                episodeNumber = 1L,
                includeSpecials = false,
                watchedAt = PAST_MILLIS,
            )
        }
        markWithSameDate()
        recordingDataSource.setDuringAdd {
            recordingDataSource.setDuringAdd {}
            dao.markAsUnwatched(showId = SHOW_ID, episodeId = 101L, includeSpecials = false)
            markWithSameDate()
        }

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.operations shouldContainExactly listOf("add", "remove", "add")
        readRow(seasonNumber = 1L, episodeNumber = 1L)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.NOTHING.value
    }

    @Test
    fun `should send no new play given the provider skips the removal of the old play`() = runTest {
        addPendingUpdate(seasonNumber = 1L, episodeNumber = 1L, traktId = 999L)
        recordingDataSource.skippedRemoveShowIds = setOf(SHOW_ID)

        defaultWatchedEpisodeSyncRepository.syncPendingEpisodes()

        recordingDataSource.uploaded.flatten().shouldBeEmpty()
        readRow(seasonNumber = 1L, episodeNumber = 1L)
            .shouldNotBeNull()
            .pending_action shouldBe WatchedEpisodeSyncOperation.UPDATE.value
    }

    @Test
    fun `should open a fresh show without a wait given another sync runs`() = runTest {
        addPendingUpload(seasonNumber = 1L, episodeNumber = 1L)
        val upload = CompletableDeferred<Unit>()
        recordingDataSource.setDuringAdd { upload.await() }
        requestManagerRepository.requestExpired = false
        val sync = launch { defaultWatchedEpisodeSyncRepository.syncPendingEpisodes() }
        advanceUntilIdle()

        val open = launch { defaultWatchedEpisodeSyncRepository.syncShowEpisodeWatches(showId = SHOW_ID, forceRefresh = false) }
        advanceUntilIdle()

        open.isCompleted shouldBe true
        sync.isCompleted shouldBe false
        upload.complete(Unit)
    }

    private fun TestScope.syncPendingDuringShowDownload() {
        val download = CompletableDeferred<Unit>()
        recordingDataSource.setDuringShowDownload { download.await() }
        launch { defaultWatchedEpisodeSyncRepository.syncShowEpisodeWatches(showId = SHOW_ID, forceRefresh = true) }
        advanceUntilIdle()
        launch { defaultWatchedEpisodeSyncRepository.syncPendingEpisodes() }
        advanceUntilIdle()
        fakeDateTimeProvider.setCurrentTimeMillis(fakeDateTimeProvider.nowMillis() + 1)
        download.complete(Unit)
        advanceUntilIdle()
    }

    private fun remoteWatch(episodeNumber: Long): WatchedEpisodeEntry = WatchedEpisodeEntry(
        showId = SHOW_ID,
        episodeId = null,
        seasonNumber = 1L,
        episodeNumber = episodeNumber,
        watchedAt = Instant.fromEpochMilliseconds(PAST_MILLIS),
        pendingAction = PendingAction.NOTHING,
    )

    private fun createRepository(dao: WatchedEpisodeDao): DefaultWatchedEpisodeSyncRepository = DefaultWatchedEpisodeSyncRepository(
        dao = dao,
        episodesDao = DefaultEpisodesDao(database, showIdResolver, dispatchers, fakeDateTimeProvider),
        activeSource = { recordingDataSource },
        accountManager = accountManager,
        datastoreRepository = datastoreRepository,
        lastRequestStore = EpisodeWatchesLastRequestStore(requestManagerRepository),
        syncRepository = syncRepository,
        logger = NoOpLogger,
        watchStatusRepository = FakeShowWatchStatusRepository(),
        showReconciler = fakeShowReconciler,
    )

    private data class WatchedRow(
        val pending_action: String,
        val trakt_id: Long?,
    )

    private fun readRow(seasonNumber: Long, episodeNumber: Long, forShowId: Id<ShowId> = showId): WatchedRow? =
        database.watchedEpisodesQueries.getWatchedEpisodes(forShowId)
            .executeAsList()
            .firstOrNull { it.season_number == seasonNumber && it.episode_number == episodeNumber }
            ?.let { WatchedRow(pending_action = it.pending_action, trakt_id = it.trakt_id) }

    private fun watchedBatch(
        tmdbId: Long,
        episodeNumbers: List<Long> = listOf(1L),
        lastUpdatedAt: Instant? = null,
    ) = WatchedShowBatch(
        tmdbId = tmdbId,
        imdbId = null,
        title = null,
        providerShowId = null,
        episodes = episodeNumbers.map { episodeNumber ->
            WatchedEpisodeEntry(
                showId = tmdbId,
                episodeId = null,
                seasonNumber = 1L,
                episodeNumber = episodeNumber,
                watchedAt = Instant.fromEpochMilliseconds(fakeDateTimeProvider.nowMillis()),
                pendingAction = PendingAction.NOTHING,
            )
        },
        lastUpdatedAt = lastUpdatedAt,
    )

    private fun addPendingUpload(seasonNumber: Long, episodeNumber: Long, forShowId: Id<ShowId> = showId) {
        database.watchedEpisodesQueries.upsertFromTrakt(
            show_id = forShowId,
            episode_id = null,
            season_number = seasonNumber,
            episode_number = episodeNumber,
            watched_at = fakeDateTimeProvider.nowMillis(),
            trakt_id = null,
            synced_at = null,
            pending_action = WatchedEpisodeSyncOperation.UPLOAD.value,
        )
    }

    private fun addPendingDelete(
        seasonNumber: Long,
        episodeNumber: Long,
        traktId: Long?,
        forShowId: Id<ShowId> = showId,
    ) {
        database.watchedEpisodesQueries.upsertFromTrakt(
            show_id = forShowId,
            episode_id = null,
            season_number = seasonNumber,
            episode_number = episodeNumber,
            watched_at = fakeDateTimeProvider.nowMillis(),
            trakt_id = traktId,
            synced_at = traktId?.let { fakeDateTimeProvider.nowMillis() },
            pending_action = WatchedEpisodeSyncOperation.DELETE.value,
        )
    }

    private fun addPendingUpdate(
        seasonNumber: Long,
        episodeNumber: Long,
        traktId: Long?,
        forShowId: Id<ShowId> = showId,
    ) {
        database.watchedEpisodesQueries.upsertFromTrakt(
            show_id = forShowId,
            episode_id = null,
            season_number = seasonNumber,
            episode_number = episodeNumber,
            watched_at = fakeDateTimeProvider.nowMillis(),
            trakt_id = traktId,
            synced_at = traktId?.let { fakeDateTimeProvider.nowMillis() },
            pending_action = WatchedEpisodeSyncOperation.UPDATE.value,
        )
    }

    private fun addSentRewatches(episodeIds: List<Long>, providerSessionId: Long? = null) {
        val queries = database.rewatchQueries
        queries.insertProviderSession(showId = showId, startedAt = 1000L, closedAt = null, providerSessionId = providerSessionId)
        val sessionId = queries.lastInsertRowId().executeAsOne()
        episodeIds.forEach { episodeId ->
            queries.addEpisodeToSession(sessionId = sessionId, episodeId = Id(episodeId), watchedAt = 1000L)
            queries.markEpisodeSynced(syncedAt = 2000L, rowId = queries.lastInsertRowId().executeAsOne())
        }
    }

    private fun unsentRewatches() = database.rewatchQueries.unsentEpisodes().executeAsList()
        .map { it.season_number to it.episode_number }

    private fun addSyncedWatch(seasonNumber: Long, episodeNumber: Long, traktId: Long) {
        database.watchedEpisodesQueries.upsertFromTrakt(
            show_id = showId,
            episode_id = null,
            season_number = seasonNumber,
            episode_number = episodeNumber,
            watched_at = PAST_MILLIS,
            trakt_id = traktId,
            synced_at = PAST_MILLIS,
            pending_action = WatchedEpisodeSyncOperation.NOTHING.value,
        )
    }

    private fun addEpisode(
        seasonId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        episodeTraktId: Long?,
    ) {
        database.seasonsQueries.upsert(
            id = Id(seasonId),
            show_id = showId,
            season_number = seasonNumber,
            episode_count = 12L,
            title = "Season $seasonNumber",
            overview = "",
            image_url = null,
        )
        database.episodesQueries.upsert(
            id = Id(seasonId * 100 + episodeNumber),
            season_id = Id(seasonId),
            show_id = showId,
            title = "Episode $episodeNumber",
            overview = "",
            runtime = null,
            vote_count = 100L,
            ratings = 8.0,
            episode_number = episodeNumber,
            image_url = null,
            first_aired = null,
        )
    }

    private fun addShow() {
        database.tvShowQueries.upsert(
            tmdb_id = Id(SHOW_ID),
            name = "Test Show",
            overview = "",
            language = "en",
            year = "2024",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Drama"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        showId = showIdForTraktId(traktId = SHOW_TRAKT_ID, tmdbId = SHOW_ID)
    }

    private fun addShowWithoutMetadata() {
        database.tvShowQueries.upsert(
            tmdb_id = Id(SHOW_ID),
            name = "Test Show",
            overview = "",
            language = "en",
            year = null,
            ratings = 8.0,
            vote_count = 100,
            genres = null,
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        showId = showIdForTraktId(traktId = SHOW_TRAKT_ID, tmdbId = SHOW_ID)
    }

    private fun addAnotherShow(tmdbId: Long, traktId: Long): Id<ShowId> {
        addShowWithoutTraktId(tmdbId)
        return showIdForTraktId(traktId = traktId, tmdbId = tmdbId)
    }

    private fun addShowWithoutTraktId(tmdbId: Long): Id<ShowId> {
        database.tvShowQueries.upsert(
            tmdb_id = Id(tmdbId),
            name = "Test Show $tmdbId",
            overview = "",
            language = "en",
            year = "2024",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Drama"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        return database.tvShowQueries.getShowIdByTmdbId(Id(tmdbId)).executeAsOne()
    }

    @Test
    fun `should populate watched episodes and tvshow stub given simkl active sync with distinct ids`() = runTest {
        val simklSource = SimklEpisodeWatchesDataSourceStub()
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        val simklReconciler = PassthroughShowReconciler()
        val simklRepository = DefaultWatchedEpisodeSyncRepository(
            dao = dao,
            episodesDao = DefaultEpisodesDao(database, showIdResolver, dispatchers, fakeDateTimeProvider),
            activeSource = { simklSource },
            accountManager = accountManager,
            datastoreRepository = datastoreRepository,
            lastRequestStore = EpisodeWatchesLastRequestStore(requestManagerRepository),
            syncRepository = syncRepository,
            logger = NoOpLogger,
            watchStatusRepository = FakeShowWatchStatusRepository(),
            showReconciler = simklReconciler,
        )

        simklSource.batchesToReturn = listOf(
            WatchedShowBatch(
                tmdbId = SHOW_ID,
                imdbId = null,
                title = "Emerald City",
                providerShowId = SIMKL_SHOW_ID.toString(),
                episodes = listOf(
                    WatchedEpisodeEntry(
                        showId = SHOW_ID,
                        episodeId = null,
                        seasonNumber = 1L,
                        episodeNumber = 1L,
                        watchedAt = Instant.fromEpochMilliseconds(fakeDateTimeProvider.nowMillis()),
                        pendingAction = PendingAction.NOTHING,
                    ),
                ),
            ),
        )
        requestManagerRepository.requestValid = false
        syncRepository.setRemoteTimestamp(
            activityType = ActivityType.EPISODES_WATCHED,
            instant = kotlin.time.Clock.System.now(),
        )

        simklRepository.syncAllWatchedEpisodes(forceRefresh = true)

        readRow(seasonNumber = 1L, episodeNumber = 1L).shouldNotBeNull()

        val tvshow = database.tvShowQueries.tvshowByTmdbId(
            com.thomaskioko.tvmaniac.db.Id<com.thomaskioko.tvmaniac.db.TmdbId>(SHOW_ID),
        ).executeAsOneOrNull()
        tvshow.shouldNotBeNull()
    }

    private companion object {
        private const val SHOW_ID = 1L
        private const val SHOW_TRAKT_ID = 500L
        private const val POISONED_SHOW_ID = 2L
        private const val THIRD_SHOW_ID = 3L
        private const val THIRD_SHOW_TRAKT_ID = 502L
        private const val SIMKL_SHOW_ID = 583436L
        private const val PAST_MILLIS = 1_600_000_000_000L
        private const val OTHER_SHOW_TMDB_ID = 9_999L
    }

    @Test
    fun `should store runtime for watched shows missing it given bulk sync runs`() = runTest(testDispatcher) {
        addShow()
        recordingDataSource.batchesToReturn = listOf(watchedBatch(tmdbId = SHOW_ID))
        recordingDataSource.metadataToReturn = listOf(
            WatchedShowMetadata(tmdbId = SHOW_ID, runtimeMinutes = 47),
        )

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)
        advanceUntilIdle()

        database.tvShowQueries.tvshowByTmdbId(Id(SHOW_ID)).executeAsOne().runtime shouldBe 47L
        recordingDataSource.metadataRequestPages shouldContainExactly listOf(1)
    }

    @Test
    fun `should skip the metadata request given every watched show already has it`() = runTest(testDispatcher) {
        addShow()
        database.tvShowQueries.updateRuntime(runtime = 47, tmdbId = Id(SHOW_ID))
        recordingDataSource.batchesToReturn = listOf(watchedBatch(tmdbId = SHOW_ID))

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)
        advanceUntilIdle()

        recordingDataSource.metadataRequestPages.shouldBeEmpty()
    }

    @Test
    fun `should store the release year and genres given a watched show is missing them`() = runTest(testDispatcher) {
        addShowWithoutMetadata()
        recordingDataSource.batchesToReturn = listOf(watchedBatch(tmdbId = SHOW_ID))
        recordingDataSource.metadataToReturn = listOf(
            WatchedShowMetadata(
                tmdbId = SHOW_ID,
                runtimeMinutes = 47,
                year = "2019",
                genres = listOf("drama", "science-fiction"),
            ),
        )

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)
        advanceUntilIdle()

        val show = database.tvShowQueries.tvshowByTmdbId(Id(SHOW_ID)).executeAsOne()
        show.year shouldBe "2019"
        show.genres shouldContainExactly listOf("Drama", "Science Fiction")
    }

    @Test
    fun `should keep the stored genres given the provider returns none`() = runTest(testDispatcher) {
        addShow()
        recordingDataSource.batchesToReturn = listOf(watchedBatch(tmdbId = SHOW_ID))
        recordingDataSource.metadataToReturn = listOf(
            WatchedShowMetadata(tmdbId = SHOW_ID, runtimeMinutes = 47, year = null, genres = null),
        )

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)
        advanceUntilIdle()

        val show = database.tvShowQueries.tvshowByTmdbId(Id(SHOW_ID)).executeAsOne()
        show.year shouldBe "2024"
        show.genres shouldContainExactly listOf("Drama")
    }

    @Test
    fun `should store the release year given a batch carries one`() = runTest(testDispatcher) {
        addShowWithoutMetadata()
        recordingDataSource.batchesToReturn = listOf(watchedBatch(tmdbId = SHOW_ID).copy(year = "2016"))

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)
        advanceUntilIdle()

        database.tvShowQueries.tvshowByTmdbId(Id(SHOW_ID)).executeAsOne().year shouldBe "2016"
    }

    @Test
    fun `should read the metadata of the next page given the first page lost a show in the mapping`() = runTest(testDispatcher) {
        addShow()
        recordingDataSource.batchesToReturn = listOf(watchedBatch(tmdbId = SHOW_ID))
        recordingDataSource.setMetadataPage(
            page = 1,
            metadataPage = WatchedShowsPage(
                shows = List(99) { WatchedShowMetadata(tmdbId = OTHER_SHOW_TMDB_ID, runtimeMinutes = 30) },
                providerShowCount = 100,
                pageCount = 2,
            ),
        )
        recordingDataSource.setMetadataPage(
            page = 2,
            metadataPage = WatchedShowsPage(
                shows = listOf(WatchedShowMetadata(tmdbId = SHOW_ID, runtimeMinutes = 47)),
                pageCount = 2,
            ),
        )

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)
        advanceUntilIdle()

        recordingDataSource.metadataRequestPages shouldContainExactly listOf(1, 2)
        database.tvShowQueries.tvshowByTmdbId(Id(SHOW_ID)).executeAsOne().runtime shouldBe 47L
    }

    @Test
    fun `should read the metadata of the next page given the mapping removed the one show of the first page`() = runTest(testDispatcher) {
        addShow()
        recordingDataSource.batchesToReturn = listOf(watchedBatch(tmdbId = SHOW_ID))
        recordingDataSource.setMetadataPage(
            page = 1,
            metadataPage = WatchedShowsPage(shows = emptyList(), providerShowCount = 1, pageCount = 2),
        )
        recordingDataSource.setMetadataPage(
            page = 2,
            metadataPage = WatchedShowsPage(
                shows = listOf(WatchedShowMetadata(tmdbId = SHOW_ID, runtimeMinutes = 47)),
                pageCount = 2,
            ),
        )

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)
        advanceUntilIdle()

        database.tvShowQueries.tvshowByTmdbId(Id(SHOW_ID)).executeAsOne().runtime shouldBe 47L
    }

    @Test
    fun `should stop reading metadata at an empty page given Trakt names more pages`() = runTest(testDispatcher) {
        addShow()
        recordingDataSource.batchesToReturn = listOf(watchedBatch(tmdbId = SHOW_ID))
        recordingDataSource.setMetadataPage(
            page = 1,
            metadataPage = WatchedShowsPage(shows = emptyList(), pageCount = 5),
        )

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)
        advanceUntilIdle()

        recordingDataSource.metadataRequestPages shouldContainExactly listOf(1)
    }

    @Test
    fun `should not read metadata after the last page given a full last page`() = runTest(testDispatcher) {
        addShow()
        recordingDataSource.batchesToReturn = listOf(watchedBatch(tmdbId = SHOW_ID))
        recordingDataSource.setMetadataPage(
            page = 1,
            metadataPage = WatchedShowsPage(
                shows = List(100) { WatchedShowMetadata(tmdbId = OTHER_SHOW_TMDB_ID, runtimeMinutes = 30) },
                pageCount = 1,
            ),
        )

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)
        advanceUntilIdle()

        recordingDataSource.metadataRequestPages shouldContainExactly listOf(1)
    }

    @Test
    fun `should read the metadata of the next page given no page count and a full page before the mapping`() = runTest(testDispatcher) {
        addShow()
        recordingDataSource.batchesToReturn = listOf(watchedBatch(tmdbId = SHOW_ID))
        recordingDataSource.setMetadataPage(
            page = 1,
            metadataPage = WatchedShowsPage(
                shows = List(99) { WatchedShowMetadata(tmdbId = OTHER_SHOW_TMDB_ID, runtimeMinutes = 30) },
                providerShowCount = 100,
            ),
        )

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)
        advanceUntilIdle()

        recordingDataSource.metadataRequestPages shouldContainExactly listOf(1, 2)
    }

    @Test
    fun `should not read metadata of the next page given no page count and fewer shows than the limit`() = runTest(testDispatcher) {
        addShow()
        recordingDataSource.batchesToReturn = listOf(watchedBatch(tmdbId = SHOW_ID))
        recordingDataSource.setMetadataPage(
            page = 1,
            metadataPage = WatchedShowsPage(
                shows = List(50) { WatchedShowMetadata(tmdbId = OTHER_SHOW_TMDB_ID, runtimeMinutes = 30) },
                providerShowCount = 99,
            ),
        )

        defaultWatchedEpisodeSyncRepository.syncAllWatchedEpisodes(forceRefresh = true)
        advanceUntilIdle()

        recordingDataSource.metadataRequestPages shouldContainExactly listOf(1)
    }

    private fun startImport() {
        requestManagerRepository.requestValid = false
        syncRepository.setRemoteTimestamp(
            activityType = ActivityType.EPISODES_WATCHED,
            instant = kotlin.time.Clock.System.now(),
        )
    }
}

private class RecordingEpisodeWatchesDataSource : EpisodeWatchesDataSource {
    override val provider: SyncProviderSource = SyncProviderSource.TRAKT
    private val _removed = mutableListOf<Pair<Long, Long>>()
    val removed: List<Pair<Long, Long>> get() = _removed.toList()

    private val _uploaded = mutableListOf<List<WatchedEpisodeEntry>>()
    val uploaded: List<List<WatchedEpisodeEntry>> get() = _uploaded.toList()

    private val _getShowEpisodeWatchesCalls = mutableListOf<Long>()
    val getShowEpisodeWatchesCalls: List<Long> get() = _getShowEpisodeWatchesCalls.toList()

    private val _operations = mutableListOf<String>()
    val operations: List<String> get() = _operations.toList()

    private val _getAllWatchedShowsCalls = mutableListOf<Int>()
    val getAllWatchedShowsCalls: List<Int> get() = _getAllWatchedShowsCalls.toList()

    var addError: Throwable? = null
    private var duringAdd: suspend () -> Unit = {}
    private var duringRemove: suspend () -> Unit = {}
    private var duringShowDownload: suspend () -> Unit = {}
    var showWatchesError: Throwable? = null
    var skippedRemoveShowIds: Set<Long> = emptySet()
    var skippedAddShowIds: Set<Long> = emptySet()
    var showWatchesToReturn: List<WatchedEpisodeEntry> = emptyList()
    var batchesToReturn: List<WatchedShowBatch> = emptyList()
    var metadataToReturn: List<WatchedShowMetadata> = emptyList()
    private val watchedShowsPages = mutableMapOf<Int, WatchedShowsPage<WatchedShowBatch>>()
    private val metadataPages = mutableMapOf<Int, WatchedShowsPage<WatchedShowMetadata>>()

    fun setDuringAdd(block: suspend () -> Unit) {
        duringAdd = block
    }

    fun setDuringRemove(block: suspend () -> Unit) {
        duringRemove = block
    }

    fun setDuringShowDownload(block: suspend () -> Unit) {
        duringShowDownload = block
    }

    fun setWatchedShowsPage(page: Int, watchedShowsPage: WatchedShowsPage<WatchedShowBatch>) {
        watchedShowsPages[page] = watchedShowsPage
    }

    fun setMetadataPage(page: Int, metadataPage: WatchedShowsPage<WatchedShowMetadata>) {
        metadataPages[page] = metadataPage
    }

    private val _metadataRequestPages = mutableListOf<Int>()
    val metadataRequestPages: List<Int> get() = _metadataRequestPages.toList()

    override suspend fun getWatchedShowMetadata(page: Int, limit: Int): WatchedShowsPage<WatchedShowMetadata> {
        _metadataRequestPages += page
        metadataPages[page]?.let { return it }
        val offset = (page - 1) * limit
        return WatchedShowsPage(shows = metadataToReturn.drop(offset).take(limit))
    }

    override suspend fun getShowEpisodeWatches(showId: Long): List<WatchedEpisodeEntry> {
        _getShowEpisodeWatchesCalls += showId
        duringShowDownload()
        showWatchesError?.let { throw it }
        return showWatchesToReturn
    }

    override suspend fun getAllWatchedShows(page: Int, limit: Int): WatchedShowsPage<WatchedShowBatch> {
        _getAllWatchedShowsCalls += page
        watchedShowsPages[page]?.let { return it }
        val offset = (page - 1) * limit
        return WatchedShowsPage(shows = batchesToReturn.drop(offset).take(limit))
    }

    override suspend fun addEpisodeEntries(entries: List<WatchedEpisodeEntry>): List<WatchedEpisodeEntry> {
        yield()
        _operations += "add"
        duringAdd()
        addError?.let { throw it }
        _uploaded += entries
        return entries.filterNot { it.showId in skippedAddShowIds }
    }

    override suspend fun removeEpisodeEntries(entries: List<WatchedEpisodeEntry>): List<WatchedEpisodeEntry> {
        _operations += "remove"
        duringRemove()
        _removed += entries.map { it.seasonNumber to it.episodeNumber }
        return entries.filterNot { it.showId in skippedRemoveShowIds }
    }
}

private object NoOpLogger : Logger {
    override fun error(message: String, throwable: Throwable) {}
    override fun error(tag: String, message: String) {}
}

private class ThrowingShowReconciler(private val failForTmdbId: Long) : ShowReconciler {
    override suspend fun reconcile(
        tmdbId: Long?,
        imdbId: String?,
        title: String?,
        providerShowId: String?,
        provider: SyncProviderSource,
        result: ReconciliationResult,
    ): Pair<ShowResolveOutcome, ReconciliationResult> {
        check(tmdbId != failForTmdbId) { "Reconciliation failed for show $tmdbId" }
        if (tmdbId == null) return ShowResolveOutcome.Skipped to result.copy(tmdbMissing = result.tmdbMissing + 1)
        return ShowResolveOutcome.Resolved(tmdbId) to result.copy(matched = result.matched + 1)
    }
}

private class FailingShowReconciler(private val cause: Throwable) : ShowReconciler {
    override suspend fun reconcile(
        tmdbId: Long?,
        imdbId: String?,
        title: String?,
        providerShowId: String?,
        provider: SyncProviderSource,
        result: ReconciliationResult,
    ): Pair<ShowResolveOutcome, ReconciliationResult> =
        ShowResolveOutcome.Failed(cause) to result.copy(tmdbMissing = result.tmdbMissing + 1)
}

private class PassthroughShowReconciler : ShowReconciler {
    override suspend fun reconcile(
        tmdbId: Long?,
        imdbId: String?,
        title: String?,
        providerShowId: String?,
        provider: SyncProviderSource,
        result: ReconciliationResult,
    ): Pair<ShowResolveOutcome, ReconciliationResult> {
        if (tmdbId == null) return ShowResolveOutcome.Skipped to result.copy(tmdbMissing = result.tmdbMissing + 1)
        return ShowResolveOutcome.Resolved(tmdbId) to result.copy(matched = result.matched + 1)
    }
}

private class SimklEpisodeWatchesDataSourceStub : EpisodeWatchesDataSource {
    override val provider: SyncProviderSource = SyncProviderSource.SIMKL
    var batchesToReturn: List<WatchedShowBatch> = emptyList()

    override suspend fun getShowEpisodeWatches(showId: Long): List<WatchedEpisodeEntry> = emptyList()

    override suspend fun getAllWatchedShows(page: Int, limit: Int): WatchedShowsPage<WatchedShowBatch> {
        val offset = (page - 1) * limit
        return WatchedShowsPage(shows = batchesToReturn.drop(offset).take(limit), pageCount = 1)
    }

    override suspend fun addEpisodeEntries(entries: List<WatchedEpisodeEntry>): List<WatchedEpisodeEntry> = entries
    override suspend fun removeEpisodeEntries(entries: List<WatchedEpisodeEntry>): List<WatchedEpisodeEntry> = entries
}
