package com.thomaskioko.tvmaniac.seasondetails.implementation

import app.cash.sqldelight.db.QueryResult
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.data.cast.api.CastDao
import com.thomaskioko.tvmaniac.data.cast.api.EpisodeCreditDao
import com.thomaskioko.tvmaniac.data.cast.api.model.EpisodeCredit
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Casts
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.EpisodeById
import com.thomaskioko.tvmaniac.db.EpisodeCreditKind
import com.thomaskioko.tvmaniac.db.EpisodeId
import com.thomaskioko.tvmaniac.db.Episode_credit
import com.thomaskioko.tvmaniac.db.EpisodesBySeasonId
import com.thomaskioko.tvmaniac.db.GetEpisodeByShowSeasonEpisodeNumber
import com.thomaskioko.tvmaniac.db.GetSeasonWithShowInfo
import com.thomaskioko.tvmaniac.db.GetShowMetadataSyncInfo
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.LatestSeasonForShow
import com.thomaskioko.tvmaniac.db.NextEpisodeForShow
import com.thomaskioko.tvmaniac.db.SeasonCast
import com.thomaskioko.tvmaniac.db.SeasonDetails
import com.thomaskioko.tvmaniac.db.SeasonId
import com.thomaskioko.tvmaniac.db.SeasonImages
import com.thomaskioko.tvmaniac.db.ShowCast
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import com.thomaskioko.tvmaniac.db.UpcomingEpisodesFromFollowedShows
import com.thomaskioko.tvmaniac.episodes.api.EpisodesDao
import com.thomaskioko.tvmaniac.episodes.api.model.TrackedShowEpisode
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsDao
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsParam
import com.thomaskioko.tvmaniac.seasons.testing.FakeSeasonsDao
import com.thomaskioko.tvmaniac.tmdb.api.TmdbSeasonDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.tmdb.api.model.EpisodesResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.ImagesResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbAggregateCastResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbAggregateCreditsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbEpisodeCrewResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbGuestStarResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbRoleResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbSeasonDetailsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.VideosResponse
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.mobilenativefoundation.store.store5.impl.extensions.fresh
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.time.Duration
import com.thomaskioko.tvmaniac.db.Episode as EpisodeCache

private const val SEASON_ID = 50L

internal class SeasonDetailsStoreTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val tmdbSource = FakeTmdbSeasonSource()
    private val castDao by lazy { DatabaseCastDao(database) }
    private val episodeCreditDao by lazy { DatabaseEpisodeCreditDao(database) }
    private val formatterUtil = FakeFormatterUtil()
    private val store by lazy {
        SeasonDetailsStore(
            tmdbRemoteDataSource = tmdbSource,
            castDao = castDao,
            episodeCreditDao = episodeCreditDao,
            episodesDao = DatabaseEpisodesDao(database),
            seasonsDao = FakeSeasonsDao(),
            seasonDetailsDao = EmptySeasonDetailsDao(),
            showIdResolver = showIdResolver,
            tmdbSeasonMapper = TmdbSeasonMapper(formatterUtil, FakeDateTimeProvider()),
            formatterUtil = formatterUtil,
            requestManagerRepository = FakeRequestManagerRepository(initialRequestValid = false),
            databaseTransactionRunner = ImmediateTransactionRunner,
            dispatchers = dispatchers,
        )
    }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should remove a person from the season cast given the next reply leaves them out`() = runTest(testDispatcher) {
        addShowWithSeasons()
        insertCast(personId = SHOW_LEVEL_PERSON_ID, seasonId = null)
        insertCast(personId = OTHER_SEASON_PERSON_ID, seasonId = OTHER_SEASON_ID)
        tmdbSource.setCast(member(FIRST_PERSON_ID), member(SECOND_PERSON_ID))
        store.fresh(SEASON_PARAM)

        tmdbSource.setCast(member(SECOND_PERSON_ID))
        store.fresh(SEASON_PARAM)

        seasonCast(SEASON_ID).map { it.cast_id.id } shouldBe listOf(SECOND_PERSON_ID)
        seasonCast(OTHER_SEASON_ID).map { it.cast_id.id } shouldBe listOf(OTHER_SEASON_PERSON_ID)
        castDao.getShowCast(SHOW_TMDB_ID).map { it.cast_id.id } shouldBe listOf(SHOW_LEVEL_PERSON_ID)
    }

    @Test
    fun `should save the episode count and place of each person given the season reply lists two people`() = runTest(testDispatcher) {
        addShowWithSeasons()
        tmdbSource.setCast(member(SECOND_PERSON_ID, totalEpisodeCount = 10), member(FIRST_PERSON_ID, totalEpisodeCount = 3))

        store.fresh(SEASON_PARAM)

        seasonCast(SEASON_ID).map { it.cast_id.id to it.episode_count } shouldBe
            listOf(SECOND_PERSON_ID to 10L, FIRST_PERSON_ID to 3L)
        displayOrders() shouldBe listOf(FIRST_PERSON_ID to 1L, SECOND_PERSON_ID to 0L)
    }

    @Test
    fun `should save the first character given a person has two roles in the season`() = runTest(testDispatcher) {
        addShowWithSeasons()
        tmdbSource.setCast(
            member(FIRST_PERSON_ID).copy(roles = listOf(TmdbRoleResponse(character = "Hero"), TmdbRoleResponse(character = "Twin"))),
        )

        store.fresh(SEASON_PARAM)

        seasonCast(SEASON_ID).single().character_name shouldBe "Hero"
    }

    @Test
    fun `should save guest stars in the TMDB order given the season reply lists three`() = runTest(testDispatcher) {
        addShowWithSeasons()
        tmdbSource.setEpisodes(
            episode(
                FIRST_EPISODE_ID,
                guestStars = listOf(guest(FIRST_PERSON_ID, order = 2), guest(SECOND_PERSON_ID, order = 0), guest(3, order = 1)),
            ),
        )

        store.fresh(SEASON_PARAM)

        credits(FIRST_EPISODE_ID).map { it.personId } shouldBe listOf(SECOND_PERSON_ID, 3L, FIRST_PERSON_ID)
    }

    @Test
    fun `should save a guest star last with an empty role given the reply has no order and no character`() = runTest(testDispatcher) {
        addShowWithSeasons()
        tmdbSource.setEpisodes(
            episode(
                FIRST_EPISODE_ID,
                guestStars = listOf(guest(FIRST_PERSON_ID).copy(order = null, character = null), guest(SECOND_PERSON_ID, order = 0)),
            ),
        )

        store.fresh(SEASON_PARAM)

        credits(FIRST_EPISODE_ID).map { it.personId to it.role } shouldBe
            listOf(SECOND_PERSON_ID to "Character 2", FIRST_PERSON_ID to "")
    }

    @Test
    fun `should save only the director and the writers of the crew given the season reply lists other jobs`() = runTest(testDispatcher) {
        addShowWithSeasons()
        val jobs = listOf("Director", "Producer", "Writer", "Teleplay", "Editor", "Screenplay", "Story")
        tmdbSource.setEpisodes(
            episode(FIRST_EPISODE_ID, crew = jobs.mapIndexed { index, job -> crewMember(id = (jobs.size - index).toLong(), job = job) }),
        )

        store.fresh(SEASON_PARAM)

        credits(FIRST_EPISODE_ID).map { it.role } shouldBe listOf("Director", "Writer", "Teleplay", "Screenplay", "Story")
    }

    @Test
    fun `should save both jobs given one person directs and writes an episode`() = runTest(testDispatcher) {
        addShowWithSeasons()
        tmdbSource.setEpisodes(
            episode(
                FIRST_EPISODE_ID,
                crew = listOf(crewMember(FIRST_PERSON_ID, job = "Director"), crewMember(FIRST_PERSON_ID, job = "Writer")),
            ),
        )

        store.fresh(SEASON_PARAM)

        credits(FIRST_EPISODE_ID).map { it.personId to it.role } shouldBe
            listOf(FIRST_PERSON_ID to "Director", FIRST_PERSON_ID to "Writer")
    }

    @Test
    fun `should save the name role kind and formatted photo given a guest star and a director`() = runTest(testDispatcher) {
        addShowWithSeasons()
        formatterUtil.setFormattedPosterPath("formatted")
        tmdbSource.setEpisodes(
            episode(
                FIRST_EPISODE_ID,
                guestStars = listOf(guest(FIRST_PERSON_ID, profilePath = "/guest.jpg")),
                crew = listOf(crewMember(SECOND_PERSON_ID, job = "Director")),
            ),
        )

        store.fresh(SEASON_PARAM)

        credits(FIRST_EPISODE_ID) shouldBe listOf(
            EpisodeCredit(
                personId = SECOND_PERSON_ID,
                name = "Person 2",
                role = "Director",
                kind = EpisodeCreditKind.Crew,
                profilePath = null,
            ),
            EpisodeCredit(
                personId = FIRST_PERSON_ID,
                name = "Person 1",
                role = "Character 1",
                kind = EpisodeCreditKind.GuestStar,
                profilePath = "formatted",
            ),
        )
    }

    @Test
    fun `should remove a guest star given the next reply leaves them out`() = runTest(testDispatcher) {
        addShowWithSeasons()
        tmdbSource.setEpisodes(
            episode(FIRST_EPISODE_ID, guestStars = listOf(guest(FIRST_PERSON_ID), guest(SECOND_PERSON_ID))),
            episode(SECOND_EPISODE_ID, guestStars = listOf(guest(FIRST_PERSON_ID))),
        )
        store.fresh(SEASON_PARAM)

        tmdbSource.setEpisodes(
            episode(FIRST_EPISODE_ID, guestStars = listOf(guest(SECOND_PERSON_ID))),
            episode(SECOND_EPISODE_ID),
        )
        store.fresh(SEASON_PARAM)

        credits(FIRST_EPISODE_ID).map { it.personId } shouldBe listOf(SECOND_PERSON_ID)
        credits(SECOND_EPISODE_ID) shouldBe emptyList()
    }

    @Test
    fun `should save the first credit given the reply lists a guest star twice with one role`() = runTest(testDispatcher) {
        addShowWithSeasons()
        tmdbSource.setEpisodes(
            episode(FIRST_EPISODE_ID, guestStars = listOf(guest(FIRST_PERSON_ID), guest(FIRST_PERSON_ID).copy(name = "Second entry"))),
        )

        store.fresh(SEASON_PARAM)

        credits(FIRST_EPISODE_ID).map { it.name } shouldBe listOf("Person 1")
    }

    @Test
    fun `should save the other credits given a credit has no id or no name`() = runTest(testDispatcher) {
        addShowWithSeasons()
        tmdbSource.setEpisodes(
            episode(
                FIRST_EPISODE_ID,
                guestStars = listOf(guest(FIRST_PERSON_ID).copy(id = null), guest(SECOND_PERSON_ID)),
                crew = listOf(crewMember(3, job = "Director").copy(name = null)),
            ),
        )

        store.fresh(SEASON_PARAM)

        credits(FIRST_EPISODE_ID).map { it.personId } shouldBe listOf(SECOND_PERSON_ID)
    }

    @Test
    fun `should save every guest star given a season of 24 episodes with 30 guest stars each`() = runTest(testDispatcher) {
        addShowWithSeasons()
        val episodeIds = (1L..24L).map { FIRST_EPISODE_ID + it }
        val guestStars = (1L..30L).map { guest(it, order = it.toInt()) }
        tmdbSource.setEpisodes(*episodeIds.map { episode(it, guestStars = guestStars) }.toTypedArray())

        store.fresh(SEASON_PARAM)

        episodeIds.map { credits(it).size } shouldBe List(24) { 30 }
    }

    private suspend fun credits(episodeId: Long): List<EpisodeCredit> = episodeCreditDao.observeEpisodeCredits(episodeId).first()

    private fun episode(
        id: Long,
        guestStars: List<TmdbGuestStarResponse> = emptyList(),
        crew: List<TmdbEpisodeCrewResponse> = emptyList(),
    ) = EpisodesResponse(
        id = id.toInt(),
        episodeNumber = 1,
        seasonNumber = 1,
        showId = SHOW_TMDB_ID.toInt(),
        name = "Episode $id",
        overview = "",
        voteAverage = 0.0,
        voteCount = 0,
        guestStars = guestStars,
        crew = crew,
    )

    private fun guest(id: Long, order: Int = 0, profilePath: String? = null) = TmdbGuestStarResponse(
        id = id,
        name = "Person $id",
        character = "Character $id",
        order = order,
        profilePath = profilePath,
    )

    private fun crewMember(id: Long, job: String) = TmdbEpisodeCrewResponse(id = id, name = "Person $id", job = job)

    private suspend fun seasonCast(seasonId: Long): List<SeasonCast> = castDao.observeSeasonCast(seasonId).first()

    private fun member(id: Long, totalEpisodeCount: Int = 1) =
        TmdbAggregateCastResponse(id = id, name = "Actor $id", totalEpisodeCount = totalEpisodeCount)

    private fun displayOrders(): List<Pair<Long, Long>> = sqlDriver.executeQuery(
        identifier = null,
        sql = "SELECT id, display_order FROM casts ORDER BY id",
        parameters = 0,
        binders = null,
        mapper = { cursor ->
            val rows = mutableListOf<Pair<Long, Long>>()
            while (cursor.next().value) {
                rows.add(cursor.getLong(0)!! to cursor.getLong(1)!!)
            }
            QueryResult.Value(rows.toList())
        },
    ).value

    private fun addShowWithSeasons() {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(SHOW_TMDB_ID),
            name = "Test Show",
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
        listOf(SEASON_ID, OTHER_SEASON_ID).forEachIndexed { index, seasonId ->
            database.seasonsQueries.upsert(
                id = Id(seasonId),
                show_id = internalShowId(),
                season_number = index + 1L,
                episode_count = 1,
                title = "Season ${index + 1}",
                overview = null,
                image_url = null,
            )
        }
    }

    private fun insertCast(personId: Long, seasonId: Long?) {
        castDao.upsert(
            Casts(
                id = Id(personId),
                trakt_id = null,
                show_id = internalShowId(),
                season_id = seasonId?.let { Id(it) },
                name = "Actor $personId",
                character_name = "",
                profile_path = null,
                popularity = null,
                episode_count = null,
                display_order = 0,
            ),
        )
    }

    private fun internalShowId(): Id<ShowId> = checkNotNull(showIdResolver.showIdForTmdbId(SHOW_TMDB_ID))

    private companion object {
        private const val SHOW_TMDB_ID = 4000L
        private const val OTHER_SEASON_ID = 51L
        private const val FIRST_PERSON_ID = 1L
        private const val SECOND_PERSON_ID = 2L
        private const val SHOW_LEVEL_PERSON_ID = 3L
        private const val OTHER_SEASON_PERSON_ID = 4L
        private const val FIRST_EPISODE_ID = 100L
        private const val SECOND_EPISODE_ID = 101L
        private val SEASON_PARAM = SeasonDetailsParam(showId = SHOW_TMDB_ID, seasonId = SEASON_ID, seasonNumber = 1)
    }
}

internal object ImmediateTransactionRunner : DatabaseTransactionRunner {
    override fun <T> invoke(block: () -> T): T = block()
}

internal class FakeTmdbSeasonSource : TmdbSeasonDetailsNetworkDataSource {
    private var cast: List<TmdbAggregateCastResponse> = emptyList()
    private var episodes: List<EpisodesResponse> = emptyList()
    private val answers = mutableMapOf<Long, suspend () -> ApiResponse<TmdbSeasonDetailsResponse>>()

    fun setCast(vararg members: TmdbAggregateCastResponse) {
        cast = members.toList()
    }

    fun setEpisodes(vararg seasonEpisodes: EpisodesResponse) {
        episodes = seasonEpisodes.toList()
    }

    fun setAnswer(seasonNumber: Long, answer: suspend () -> ApiResponse<TmdbSeasonDetailsResponse>) {
        answers[seasonNumber] = answer
    }

    override suspend fun getSeasonDetails(id: Long, seasonNumber: Long): ApiResponse<TmdbSeasonDetailsResponse> {
        answers[seasonNumber]?.let { answer -> return answer() }
        return ApiResponse.Success(
            TmdbSeasonDetailsResponse(
                episodes = ArrayList(episodes),
                name = "Season $seasonNumber",
                overview = "",
                id = SEASON_ID.toInt(),
                seasonNumber = seasonNumber.toInt(),
                voteAverage = 0.0,
                videos = VideosResponse(arrayListOf()),
                images = ImagesResponse(arrayListOf()),
                aggregateCredits = TmdbAggregateCreditsResponse(cast = cast),
            ),
        )
    }
}

internal class DatabaseCastDao(private val database: TvManiacDatabase) : CastDao {
    override fun upsert(entity: Casts) {
        database.castQueries.upsert(
            id = entity.id,
            trakt_id = entity.trakt_id,
            show_id = entity.show_id,
            season_id = entity.season_id,
            name = entity.name,
            character_name = entity.character_name,
            profile_path = entity.profile_path,
            popularity = entity.popularity,
            episode_count = entity.episode_count,
            display_order = entity.display_order,
        )
    }

    override fun deleteShowCast(showId: Id<ShowId>) {
        database.castQueries.deleteShowCast(showId)
    }

    override fun deleteSeasonCast(seasonId: Id<SeasonId>) {
        database.castQueries.deleteSeasonCast(seasonId)
    }

    override suspend fun getShowCast(showId: Long): List<ShowCast> =
        database.castQueries.showCast(Id(showId)).executeAsList()

    override fun observeShowCast(showId: Long): Flow<List<ShowCast>> = error("not configured")

    override fun observeSeasonCast(seasonId: Long): Flow<List<SeasonCast>> =
        flowOf(database.castQueries.seasonCast(Id(seasonId)).executeAsList())
}

internal class DatabaseEpisodeCreditDao(private val database: TvManiacDatabase) : EpisodeCreditDao {
    override fun insert(entity: Episode_credit) {
        database.episodeCreditQueries.insert(
            episode_id = entity.episode_id,
            person_id = entity.person_id,
            kind = entity.kind,
            name = entity.name,
            role = entity.role,
            profile_path = entity.profile_path,
            display_order = entity.display_order,
        )
    }

    override fun deleteEpisodeCredits(episodeId: Id<EpisodeId>) {
        database.episodeCreditQueries.deleteEpisodeCredits(episodeId)
    }

    override fun observeEpisodeCredits(episodeId: Long): Flow<List<EpisodeCredit>> = flowOf(
        database.episodeCreditQueries.episodeCredits(Id(episodeId)) { personId, kind, name, role, profilePath ->
            EpisodeCredit(personId = personId.id, name = name, role = role, kind = kind, profilePath = profilePath)
        }.executeAsList(),
    )
}

internal class DatabaseEpisodesDao(private val database: TvManiacDatabase) : EpisodesDao by IgnoringEpisodesDao() {
    override fun insert(list: List<EpisodeCache>) {
        list.forEach { entity ->
            database.episodesQueries.upsert(
                id = entity.id,
                season_id = entity.season_id,
                show_id = entity.show_id,
                title = entity.title,
                overview = entity.overview,
                runtime = entity.runtime,
                vote_count = entity.vote_count,
                ratings = entity.ratings,
                episode_number = entity.episode_number,
                image_url = entity.image_url,
                first_aired = entity.first_aired,
            )
        }
    }
}

private class EmptySeasonDetailsDao : SeasonDetailsDao {
    override fun observeSeasonDetails(showId: Long, seasonNumber: Long): Flow<List<SeasonDetails>> = flowOf(emptyList())
    override fun observeSeasonWithShowInfo(showId: Long, seasonNumber: Long): Flow<GetSeasonWithShowInfo?> = error("not configured")
    override fun observeEpisodesBySeasonId(seasonId: Long): Flow<List<EpisodesBySeasonId>> = error("not configured")
    override fun delete(showId: Long) {
        error("not configured")
    }
    override fun deleteAll() {
        error("not configured")
    }
    override fun upsertSeasonImage(seasonId: Long, imageUrl: String) {
        error("not configured")
    }
    override fun fetchSeasonImages(id: Long): List<SeasonImages> = error("not configured")
    override fun observeSeasonImages(id: Long): Flow<List<SeasonImages>> = error("not configured")
}

internal class IgnoringEpisodesDao : EpisodesDao {
    override fun insert(entity: EpisodeCache) {
        error("not configured")
    }
    override fun insert(list: List<EpisodeCache>) {
    }
    override fun delete(id: Long) {
        error("not configured")
    }
    override fun deleteAll() {
        error("not configured")
    }
    override fun observeEpisodeById(episodeId: Long): Flow<EpisodeById?> = error("not configured")
    override suspend fun getEpisodeByShowSeasonEpisodeNumber(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
    ): GetEpisodeByShowSeasonEpisodeNumber? = error("not configured")
    override suspend fun updateFirstAired(showId: Long, seasonNumber: Long, episodeNumber: Long, firstAired: Long) {
        error("not configured")
    }
    override fun observeUpcomingEpisodesFromFollowedShows(limit: Duration): Flow<List<UpcomingEpisodesFromFollowedShows>> =
        error("not configured")
    override suspend fun getUpcomingEpisodesFromFollowedShows(limit: Duration): List<UpcomingEpisodesFromFollowedShows> =
        error("not configured")
    override fun observeUpcomingEpisodesOfTrackedShows(): Flow<List<TrackedShowEpisode>> = error("not configured")
    override fun observeNextEpisodeForShow(showId: Long, includeSpecials: Boolean): Flow<NextEpisodeForShow?> =
        error("not configured")
    override suspend fun getNextEpisodeForShow(showId: Long, includeSpecials: Boolean): NextEpisodeForShow? =
        error("not configured")
    override fun observeLatestSeasonForShow(showId: Long, includeSpecials: Boolean): Flow<LatestSeasonForShow?> =
        error("not configured")
    override suspend fun getShowMetadataSyncInfo(showId: Long): GetShowMetadataSyncInfo? = error("not configured")
}
