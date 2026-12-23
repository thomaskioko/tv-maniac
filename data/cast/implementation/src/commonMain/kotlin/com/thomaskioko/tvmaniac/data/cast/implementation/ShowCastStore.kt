package com.thomaskioko.tvmaniac.data.cast.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.storeBuilder
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.usingDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.getOrNull
import com.thomaskioko.tvmaniac.core.networkutil.api.model.getOrThrow
import com.thomaskioko.tvmaniac.data.cast.api.CastDao
import com.thomaskioko.tvmaniac.db.Casts
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowCast
import com.thomaskioko.tvmaniac.db.ShowIdResolver
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestManagerRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestTypeConfig.SHOW_CAST
import com.thomaskioko.tvmaniac.shows.api.TvShowsDao
import com.thomaskioko.tvmaniac.tmdb.api.TmdbShowsNetworkDataSource
import com.thomaskioko.tvmaniac.trakt.api.TraktShowsRemoteDataSource
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store
import org.mobilenativefoundation.store.store5.Validator

@Inject
public class ShowCastStore(
    private val traktRemoteDataSource: TraktShowsRemoteDataSource,
    private val tmdbNetworkDataSource: TmdbShowsNetworkDataSource,
    private val tvShowsDao: TvShowsDao,
    private val castDao: CastDao,
    private val showIdResolver: ShowIdResolver,
    private val formatterUtil: FormatterUtil,
    private val requestManagerRepository: RequestManagerRepository,
    private val databaseTransactionRunner: DatabaseTransactionRunner,
    private val dispatchers: AppCoroutineDispatchers,
) : Store<Long, List<ShowCast>> by storeBuilder(
    fetcher = Fetcher.of { tmdbShowId: Long ->
        coroutineScope {
            val traktId = tvShowsDao.getTraktIdByTmdbId(tmdbShowId)

            val result = if (traktId != null) {
                val traktDeferred = async {
                    traktRemoteDataSource.getShowPeople(traktId).getOrThrow()
                }
                val tmdbCreditsDeferred = async {
                    tmdbNetworkDataSource.getShowCredits(tmdbShowId).getOrNull()
                }
                ShowCastResult(
                    showId = tmdbShowId,
                    traktPeople = traktDeferred.await(),
                    tmdbCredits = tmdbCreditsDeferred.await(),
                )
            } else {
                ShowCastResult(
                    showId = tmdbShowId,
                    traktPeople = null,
                    tmdbCredits = tmdbNetworkDataSource.getShowCredits(tmdbShowId).getOrNull(),
                )
            }

            requestManagerRepository.upsert(
                entityId = tmdbShowId,
                requestType = SHOW_CAST.name,
            )

            result
        }
    },
    sourceOfTruth = SourceOfTruth.of<Long, ShowCastResult, List<ShowCast>>(
        reader = { showId: Long ->
            castDao.observeShowCast(showId)
        },
        writer = { showId, result ->
            val storedProfilePaths = if (result.tmdbCredits == null) {
                castDao.getShowCast(showId).associate { it.cast_id.id to it.profile_path }
            } else {
                emptyMap()
            }

            databaseTransactionRunner {
                val internalShowId = showIdResolver.showIdForTmdbId(showId)
                    ?: return@databaseTransactionRunner

                val traktPeople = result.traktPeople
                if (traktPeople == null && result.tmdbCredits == null) return@databaseTransactionRunner

                castDao.deleteShowCast(internalShowId)

                if (traktPeople != null && traktPeople.cast.isNotEmpty()) {
                    val tmdbCastMap = result.tmdbCredits?.cast
                        ?.associateBy { it.id.toLong() }
                        ?: emptyMap()

                    traktPeople.cast.forEach { castMember ->
                        val person = castMember.person
                        val tmdbId = person.ids.tmdb

                        if (tmdbId != null) {
                            val tmdbCast = tmdbCastMap[tmdbId]
                            castDao.upsert(
                                Casts(
                                    id = Id(tmdbId),
                                    trakt_id = Id(person.ids.trakt),
                                    show_id = internalShowId,
                                    season_id = null,
                                    name = person.name,
                                    character_name = castMember.characters.firstOrNull() ?: "",
                                    profile_path = tmdbCast?.profilePath?.let { formatterUtil.formatTmdbPosterPath(it) }
                                        ?: storedProfilePaths[tmdbId],
                                    popularity = tmdbCast?.popularity,
                                ),
                            )
                        }
                    }
                } else {
                    result.tmdbCredits?.cast?.forEach { tmdbCast ->
                        castDao.upsert(
                            Casts(
                                id = Id(tmdbCast.id.toLong()),
                                trakt_id = null,
                                show_id = internalShowId,
                                season_id = null,
                                name = tmdbCast.name,
                                character_name = tmdbCast.character,
                                profile_path = tmdbCast.profilePath?.let { formatterUtil.formatTmdbPosterPath(it) },
                                popularity = tmdbCast.popularity,
                            ),
                        )
                    }
                }
            }
        },
    )
        .usingDispatchers(
            readDispatcher = dispatchers.databaseRead,
            writeDispatcher = dispatchers.databaseWrite,
        ),
).validator(
    Validator.by { result ->
        withContext(dispatchers.io) {
            val showId = result.firstOrNull()?.show_id?.id ?: return@withContext false
            !requestManagerRepository.isRequestExpired(
                entityId = showId,
                requestType = SHOW_CAST.name,
                threshold = SHOW_CAST.duration,
            )
        }
    },
).build()
