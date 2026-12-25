package com.thomaskioko.tvmaniac.data.people.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.storeBuilder
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.usingDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.getOrThrow
import com.thomaskioko.tvmaniac.data.people.api.PersonDao
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.Person
import com.thomaskioko.tvmaniac.db.Person_show_credits
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestManagerRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestTypeConfig.PERSON_DETAILS
import com.thomaskioko.tvmaniac.shows.api.ShowToPersist
import com.thomaskioko.tvmaniac.shows.api.TvShowsDao
import com.thomaskioko.tvmaniac.tmdb.api.TmdbPersonNetworkDataSource
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbPersonCreditResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbPersonResponse
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.withContext
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store
import org.mobilenativefoundation.store.store5.Validator

@Inject
public class PersonStore(
    private val tmdbNetworkDataSource: TmdbPersonNetworkDataSource,
    private val personDao: PersonDao,
    private val tvShowsDao: TvShowsDao,
    private val formatterUtil: FormatterUtil,
    private val dateTimeProvider: DateTimeProvider,
    private val requestManagerRepository: RequestManagerRepository,
    private val databaseTransactionRunner: DatabaseTransactionRunner,
    private val dispatchers: AppCoroutineDispatchers,
) : Store<Long, Person> by storeBuilder(
    fetcher = Fetcher.of { personId: Long -> tmdbNetworkDataSource.getPerson(personId).getOrThrow() },
    sourceOfTruth = SourceOfTruth.of<Long, TmdbPersonResponse, Person>(
        reader = { personId: Long -> personDao.observePerson(personId) },
        writer = { personId, response ->
            databaseTransactionRunner {
                personDao.upsert(
                    Person(
                        id = Id(personId),
                        name = response.name.orEmpty(),
                        biography = response.biography,
                        birthday = response.birthday,
                        deathday = response.deathday,
                        place_of_birth = response.placeOfBirth,
                        profile_path = response.profilePath?.let { formatterUtil.formatTmdbPosterPath(it) },
                        known_for_department = response.knownForDepartment,
                    ),
                )

                val castByShow = response.tvCredits?.cast.orEmpty()
                    .onePerShow()
                    .mapValues { (_, credit) -> credit to credit.character }
                val crewByShow = response.tvCredits?.crew.orEmpty()
                    .onePerShow()
                    .mapValues { (_, credit) -> credit to credit.job }

                personDao.deleteShowCredits(Id(personId))
                (crewByShow + castByShow).forEach { (showTmdbId, creditWithRole) ->
                    val (credit, role) = creditWithRole
                    tvShowsDao.upsertMerging(credit.toShowToPersist(showTmdbId, formatterUtil, dateTimeProvider))
                    personDao.upsertShowCredit(
                        Person_show_credits(
                            person_id = Id(personId),
                            show_tmdb_id = showTmdbId,
                            title = credit.name.orEmpty(),
                            poster_path = credit.posterPath?.let { formatterUtil.formatTmdbPosterPath(it) },
                            role = role,
                            episode_count = credit.episodeCount?.toLong(),
                            first_air_year = credit.firstAirDate?.let { dateTimeProvider.extractYear(it).toLongOrNull() },
                        ),
                    )
                }

                requestManagerRepository.upsert(
                    entityId = personId,
                    requestType = PERSON_DETAILS.name,
                )
            }
        },
    )
        .usingDispatchers(
            readDispatcher = dispatchers.databaseRead,
            writeDispatcher = dispatchers.databaseWrite,
        ),
).validator(
    Validator.by { person ->
        withContext(dispatchers.io) {
            !requestManagerRepository.isRequestExpired(
                entityId = person.id.id,
                requestType = PERSON_DETAILS.name,
                threshold = PERSON_DETAILS.duration,
            )
        }
    },
).build()

private fun TmdbPersonCreditResponse.toShowToPersist(
    showTmdbId: Long,
    formatterUtil: FormatterUtil,
    dateTimeProvider: DateTimeProvider,
): ShowToPersist =
    ShowToPersist(
        showId = null,
        tmdbId = Id(showTmdbId),
        name = name.orEmpty(),
        overview = overview.orEmpty(),
        ratings = voteAverage ?: 0.0,
        voteCount = voteCount ?: 0L,
        language = originalLanguage,
        year = firstAirDate?.let { dateTimeProvider.extractYear(it) },
        posterPath = posterPath?.let { formatterUtil.formatTmdbPosterPath(it) },
        backdropPath = backdropPath?.let { formatterUtil.formatTmdbPosterPath(it) },
    )

private fun List<TmdbPersonCreditResponse>.onePerShow(): Map<Long, TmdbPersonCreditResponse> =
    filterNot { it.posterPath.isNullOrBlank() }
        .sortedByDescending { it.episodeCount ?: 0 }
        .distinctBy { it.id }
        .mapNotNull { credit -> credit.id?.let { it to credit } }
        .toMap()
