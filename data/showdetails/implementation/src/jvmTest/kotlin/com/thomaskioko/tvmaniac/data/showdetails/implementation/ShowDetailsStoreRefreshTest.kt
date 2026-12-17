package com.thomaskioko.tvmaniac.data.showdetails.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.data.showdetails.implementation.testing.FakeTmdbShowDetailsSource
import com.thomaskioko.tvmaniac.data.showdetails.implementation.testing.FakeTraktShowsSource
import com.thomaskioko.tvmaniac.data.showdetails.implementation.testing.ImmediateTransactionRunner
import com.thomaskioko.tvmaniac.data.showdetails.implementation.testing.buildSeasonsResponse
import com.thomaskioko.tvmaniac.data.showdetails.implementation.testing.buildTmdbShowDetailsResponse
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestManagerRepository
import com.thomaskioko.tvmaniac.seasons.testing.FakeSeasonsDao
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.mobilenativefoundation.store.store5.StoreReadRequest
import org.mobilenativefoundation.store.store5.StoreReadResponse
import org.mobilenativefoundation.store.store5.impl.extensions.fresh
import org.mobilenativefoundation.store.store5.impl.extensions.get
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

internal class ShowDetailsStoreRefreshTest : BaseDatabaseTest() {

    private val dispatchers = AppCoroutineDispatchers(
        io = Dispatchers.IO,
        computation = Dispatchers.Default,
        databaseWrite = Dispatchers.IO.limitedParallelism(1),
        databaseRead = Dispatchers.IO.limitedParallelism(4),
        main = Dispatchers.Default,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @AfterTest
    fun tearDown() {
        scope.cancel()
        closeDb()
    }

    @Test
    fun `should finish the second refresh given the first refresh is cancelled while the second one saves the show`() = runBlocking<Unit> {
        insertShow()
        val heldWrite = HeldTransactionRunner(heldCall = 2)
        val store = buildStore(
            requestManager = FakeRequestManagerRepository(initialRequestValid = false),
            transactionRunner = heldWrite,
        )

        val firstRefreshHasData = CompletableDeferred<Unit>()
        val firstRefresh = scope.launch {
            store.stream(StoreReadRequest.fresh(TMDB_ID)).collect { response ->
                if (response is StoreReadResponse.Data) firstRefreshHasData.complete(Unit)
            }
        }
        withTimeout(5.seconds) { firstRefreshHasData.await() }

        val secondRefresh = scope.async { withTimeoutOrNull(5.seconds) { store.fresh(TMDB_ID) } }
        withContext(Dispatchers.IO) { heldWrite.heldCallStarted.await(5, TimeUnit.SECONDS) } shouldBe true
        firstRefresh.cancelAndJoin()
        heldWrite.release.countDown()

        secondRefresh.await().shouldNotBeNull()
        tvShowsDao.entries().single().name shouldBe SHOW_NAME
        seasonsDao.entries().map { it.season_number } shouldBe listOf(1L, 2L)
    }

    @Test
    fun `should return the show only after its seasons are saved given a refresh has recorded its request`() = runBlocking<Unit> {
        insertShow()
        val heldRecord = HeldRequestRecord(
            requestManager = FakeRequestManagerRepository(initialRequestValid = false),
            onRecorded = {
                copySavedShowToDatabase()
                savedWhenRecorded.set(readSavedShow())
            },
        )
        val store = buildStore(requestManager = heldRecord, transactionRunner = ImmediateTransactionRunner)

        val refresh = scope.launch { store.fresh(TMDB_ID) }
        withContext(Dispatchers.IO) { heldRecord.recorded.await(5, TimeUnit.SECONDS) } shouldBe true

        val shownByGet = scope.async { store.get(TMDB_ID) }
        heldRecord.release.countDown()
        refresh.join()

        savedWhenRecorded.get() shouldBe SavedShow(seasonNumbers = "2", seasonCount = 2)
        shownByGet.await().season_numbers shouldBe "2"
    }

    private val savedWhenRecorded = AtomicReference<SavedShow?>(null)

    private fun savedShow() = tvShowsDao.entries().singleOrNull { it.tmdb_id == Id<TmdbId>(TMDB_ID) }

    private fun readSavedShow(): SavedShow {
        val internalShowId = showIdResolver.showIdForTmdbId(TMDB_ID)
        return SavedShow(
            seasonNumbers = savedShow()?.season_numbers,
            seasonCount = seasonsDao.entries().count { it.show_id == internalShowId },
        )
    }

    private fun copySavedShowToDatabase() {
        val show = savedShow() ?: return
        database.tvShowQueries.upsert(
            tmdb_id = show.tmdb_id,
            name = show.name,
            overview = show.overview,
            language = show.language,
            year = show.year,
            ratings = show.ratings,
            vote_count = show.vote_count,
            genres = show.genres,
            status = show.status,
            episode_numbers = show.episode_numbers,
            season_numbers = show.season_numbers,
            poster_path = show.poster_path,
            backdrop_path = show.backdrop_path,
        )
    }

    private val tvShowsDao = FakeTvShowsDao()
    private val seasonsDao = FakeSeasonsDao()

    private fun insertShow() {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(TMDB_ID),
            name = SHOW_NAME,
            overview = "",
            language = null,
            year = null,
            ratings = 0.0,
            vote_count = 0L,
            genres = null,
            status = null,
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
    }

    private fun buildStore(
        requestManager: RequestManagerRepository,
        transactionRunner: DatabaseTransactionRunner,
    ): ShowDetailsStore {
        val tmdbSource = FakeTmdbShowDetailsSource()
        tmdbSource.setShowDetails(
            ApiResponse.Success(
                buildTmdbShowDetailsResponse(
                    id = TMDB_ID.toInt(),
                    name = SHOW_NAME,
                    seasons = arrayListOf(
                        buildSeasonsResponse(id = 1, seasonNumber = 1, episodeCount = 10),
                        buildSeasonsResponse(id = 2, seasonNumber = 2, episodeCount = 8),
                    ),
                ),
            ),
        )
        return ShowDetailsStore(
            traktRemoteDataSource = FakeTraktShowsSource(),
            tmdbRemoteDataSource = tmdbSource,
            tvShowsDao = tvShowsDao,
            showDetailsDao = DefaultShowDetailsDao(database = database, dispatchers = dispatchers),
            seasonDao = seasonsDao,
            showIdResolver = showIdResolver,
            formatterUtil = FakeFormatterUtil(),
            dateTimeProvider = FakeDateTimeProvider(),
            requestManagerRepository = requestManager,
            databaseTransactionRunner = transactionRunner,
            dispatchers = dispatchers,
        )
    }

    private companion object {
        private const val TMDB_ID = 87917L
        private const val SHOW_NAME = "For All Mankind"
    }
}

private class HeldTransactionRunner(private val heldCall: Int) : DatabaseTransactionRunner {
    private val calls = AtomicInteger()
    val heldCallStarted = CountDownLatch(1)
    val release = CountDownLatch(1)

    override fun <T> invoke(block: () -> T): T {
        if (calls.incrementAndGet() == heldCall) {
            heldCallStarted.countDown()
            release.await(10, TimeUnit.SECONDS)
        }
        return block()
    }
}

private data class SavedShow(val seasonNumbers: String?, val seasonCount: Int)

private class HeldRequestRecord(
    private val requestManager: FakeRequestManagerRepository,
    private val onRecorded: () -> Unit,
) : RequestManagerRepository by requestManager {
    val recorded = CountDownLatch(1)
    val release = CountDownLatch(1)

    override fun upsert(entityId: Long, requestType: String) {
        requestManager.requestExpired = false
        onRecorded()
        recorded.countDown()
        release.await(10, TimeUnit.SECONDS)
    }
}
