package com.thomaskioko.tvmaniac.data.watchproviders.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.storeBuilder
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.usingDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.getOrThrow
import com.thomaskioko.tvmaniac.data.watchproviders.api.WatchProviderDao
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.ShowIdResolver
import com.thomaskioko.tvmaniac.db.WatchProvidersByShowId
import com.thomaskioko.tvmaniac.locale.api.LocaleProvider
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestManagerRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestTypeConfig.WATCH_PROVIDERS
import com.thomaskioko.tvmaniac.tmdb.api.TmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.tmdb.api.model.WatchProvidersResult
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.withContext
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store
import org.mobilenativefoundation.store.store5.Validator

internal fun LocaleProvider.watchCountry(): String = getCountryCode() ?: "US"

@Inject
public class WatchProvidersStore(
    private val remoteDataSource: TmdbShowDetailsNetworkDataSource,
    private val showIdResolver: ShowIdResolver,
    private val dao: WatchProviderDao,
    private val mapper: WatchProvidersMapper,
    private val localeProvider: LocaleProvider,
    private val requestManagerRepository: RequestManagerRepository,
    private val databaseTransactionRunner: DatabaseTransactionRunner,
    private val dispatchers: AppCoroutineDispatchers,
) : Store<Long, List<WatchProvidersByShowId>> by storeBuilder(
    fetcher = Fetcher.of { tmdbShowId: Long ->
        val country = localeProvider.watchCountry()
        val response = remoteDataSource.getShowWatchProviders(tmdbShowId).getOrThrow()
        requestManagerRepository.upsert(
            entityId = tmdbShowId,
            requestType = WATCH_PROVIDERS.name,
        )
        WatchProvidersFetchResult(tmdbId = tmdbShowId, country = country, response = response)
    },
    sourceOfTruth = SourceOfTruth.of<Long, WatchProvidersFetchResult, List<WatchProvidersByShowId>>(
        reader = { showId ->
            dao.observeWatchProvidersByShowId(showId, localeProvider.watchCountry())
        },
        writer = { showId, result ->
            databaseTransactionRunner {
                dao.deleteByShowId(showId)
                val internalShowId = showIdResolver.showIdForTmdbId(showId)
                if (internalShowId != null) {
                    mapper.mapToRows(
                        results = result.response.results,
                        country = result.country,
                        tmdbId = result.tmdbId,
                        showId = internalShowId,
                    ).forEach(dao::upsert)
                }
            }
        },
        delete = { showId ->
            databaseTransactionRunner {
                dao.deleteByShowId(showId)
            }
        },
        deleteAll = { databaseTransactionRunner(dao::deleteAll) },
    ).usingDispatchers(
        readDispatcher = dispatchers.databaseRead,
        writeDispatcher = dispatchers.databaseWrite,
    ),
).disableCache().validator(
    Validator.by { result ->
        withContext(dispatchers.io) {
            val showId = result.firstOrNull()?.show_id?.id ?: return@withContext false
            !requestManagerRepository.isRequestExpired(
                entityId = showId,
                requestType = WATCH_PROVIDERS.name,
                threshold = WATCH_PROVIDERS.duration,
            )
        }
    },
).build()

private data class WatchProvidersFetchResult(
    val tmdbId: Long,
    val country: String,
    val response: WatchProvidersResult,
)
