package com.thomaskioko.tvmaniac.data.showdetails.implementation.testing

import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import com.thomaskioko.tvmaniac.shows.api.ShowToPersist
import com.thomaskioko.tvmaniac.shows.api.TvShowsDao
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.tmdb.api.TmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.tmdb.api.model.CreditsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.GenreResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.NetworksResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.SeasonsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.ShowImagesResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowDetailsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowResult
import com.thomaskioko.tvmaniac.tmdb.api.model.VideosResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.WatchProvidersResult
import com.thomaskioko.tvmaniac.trakt.api.TimePeriod
import com.thomaskioko.tvmaniac.trakt.api.TraktShowsRemoteDataSource
import com.thomaskioko.tvmaniac.trakt.api.model.TraktGenreResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktSearchResult
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowPeopleResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktVideosResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktWatchedProgressResponse
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil

internal object ImmediateTransactionRunner : DatabaseTransactionRunner {
    override fun <T> invoke(block: () -> T): T = block()
}

internal class PathKeepingFormatterUtil : FormatterUtil by FakeFormatterUtil() {
    override fun formatTmdbPosterPath(imageUrl: String): String = "https://image.tmdb.org$imageUrl"
}

internal class DatabaseTvShowsDao(
    private val database: TvManiacDatabase,
    private val fakeDao: FakeTvShowsDao,
) : TvShowsDao by fakeDao {

    override fun upsert(show: ShowToPersist) {
        database.tvShowQueries.upsert(
            tmdb_id = show.tmdbId,
            name = show.name,
            overview = show.overview,
            language = show.language,
            year = show.year,
            ratings = show.ratings,
            vote_count = show.voteCount,
            genres = show.genres,
            status = show.status,
            episode_numbers = show.episodeNumbers,
            season_numbers = show.seasonNumbers,
            poster_path = show.posterPath,
            backdrop_path = show.backdropPath,
        )
    }

    override fun upsert(list: List<ShowToPersist>) {
        list.forEach(::upsert)
    }

    override fun updateArtwork(tmdbId: Long, logoPath: String?, textlessPosterPath: String?) {
        database.tvShowQueries.updateArtwork(
            logoPath = logoPath,
            textlessPosterPath = textlessPosterPath,
            tmdbId = Id(tmdbId),
        )
    }
}

internal class FakeTraktShowsSource : TraktShowsRemoteDataSource {
    private var showDetailsResponse: ApiResponse<TraktShowResponse>? = null

    fun setShowDetails(response: ApiResponse<TraktShowResponse>) {
        showDetailsResponse = response
    }

    override suspend fun getShowDetails(showId: Long): ApiResponse<TraktShowResponse> =
        showDetailsResponse ?: error("FakeTraktShowsSource: getShowDetails not configured")
    override suspend fun getTrendingShows(page: Int, limit: Int, genres: String?): ApiResponse<List<TraktShowsResponse>> = error("not configured")
    override suspend fun getGenres(): ApiResponse<List<TraktGenreResponse>> = error("not configured")
    override suspend fun getPopularShows(page: Int, limit: Int, genres: String?): ApiResponse<List<TraktShowResponse>> = error("not configured")
    override suspend fun getFavoritedShows(page: Int, limit: Int, period: TimePeriod, genres: String?): ApiResponse<List<TraktShowsResponse>> = error("not configured")
    override suspend fun getMostWatchedShows(page: Int, limit: Int, period: TimePeriod, genres: String?): ApiResponse<List<TraktShowsResponse>> = error("not configured")
    override suspend fun getRelatedShows(showId: Long, page: Int, limit: Int): ApiResponse<List<TraktShowResponse>> = error("not configured")
    override suspend fun getShowByTmdbId(tmdbId: Long): ApiResponse<List<TraktSearchResult>> = error("not configured")
    override suspend fun searchShows(query: String, page: Int, limit: Int): ApiResponse<List<TraktSearchResult>> = error("not configured")
    override suspend fun getShowPeople(showId: Long): ApiResponse<TraktShowPeopleResponse> = error("not configured")
    override suspend fun getShowVideos(showId: Long): ApiResponse<List<TraktVideosResponse>> = error("not configured")
    override suspend fun getWatchedProgress(showId: Long): ApiResponse<TraktWatchedProgressResponse> = error("not configured")
}

internal class FakeTmdbShowDetailsSource : TmdbShowDetailsNetworkDataSource {
    private var showDetailsResponse: ApiResponse<TmdbShowDetailsResponse>? = null

    fun setShowDetails(response: ApiResponse<TmdbShowDetailsResponse>) {
        showDetailsResponse = response
    }

    override suspend fun getShowDetails(id: Long): ApiResponse<TmdbShowDetailsResponse> = error("not configured")
    override suspend fun getShowDetailsWithImages(id: Long): ApiResponse<TmdbShowDetailsResponse> =
        showDetailsResponse ?: error("FakeTmdbShowDetailsSource: getShowDetailsWithImages not configured")
    override suspend fun getSimilarShows(id: Long, page: Long): ApiResponse<TmdbShowResult> = error("not configured")
    override suspend fun getRecommendedShows(id: Long, page: Long): ApiResponse<TmdbShowResult> = error("not configured")
    override suspend fun getShowWatchProviders(id: Long): ApiResponse<WatchProvidersResult> = error("not configured")
}

internal fun buildTmdbShowDetailsResponse(
    id: Int,
    name: String,
    seasons: ArrayList<SeasonsResponse> = arrayListOf(),
    images: ShowImagesResponse? = null,
): TmdbShowDetailsResponse = TmdbShowDetailsResponse(
    adult = false,
    backdropPath = "/backdrop.jpg",
    episodeRunTime = arrayListOf(45),
    firstAirDate = "2020-03-01",
    genres = arrayListOf(GenreResponse(id = 1, name = "Drama")),
    id = id,
    lastAirDate = null,
    lastEpisodeToAir = null,
    name = name,
    networks = arrayListOf(NetworksResponse(id = 1, name = "Netflix")),
    numberOfEpisodes = seasons.sumOf { it.episodeCount },
    numberOfSeasons = seasons.size,
    overview = "A TMDB overview",
    popularity = 100.0,
    posterPath = "/poster.jpg",
    seasons = seasons,
    status = "Ended",
    voteAverage = 8.5,
    voteCount = 1200,
    videos = VideosResponse(results = arrayListOf()),
    credits = CreditsResponse(cast = arrayListOf()),
    originalLanguage = "en",
    images = images,
)

internal fun buildSeasonsResponse(
    id: Int,
    seasonNumber: Int,
    episodeCount: Int,
): SeasonsResponse = SeasonsResponse(
    id = id,
    seasonNumber = seasonNumber,
    episodeCount = episodeCount,
    name = "Season $seasonNumber",
    overview = null,
    posterPath = null,
    voteAverage = 8.0,
)
