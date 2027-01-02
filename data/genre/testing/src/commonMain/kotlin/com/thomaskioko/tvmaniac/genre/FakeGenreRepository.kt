package com.thomaskioko.tvmaniac.genre

import androidx.paging.PagingData
import com.thomaskioko.tvmaniac.genre.model.GenreShowCategory
import com.thomaskioko.tvmaniac.genre.model.GenreWithShowsEntity
import com.thomaskioko.tvmaniac.genre.model.TraktGenreEntity
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

public class FakeGenreRepository : GenreRepository {
    private var entityListResult = MutableStateFlow<List<ShowGenresEntity>>(emptyList())
    private var genreWithShowsResult = MutableStateFlow<List<GenreWithShowsEntity>>(emptyList())
    private var genreShowCategoryFlow = MutableStateFlow(GenreShowCategory.POPULAR)
    private var genreSlugsResult: List<String> = emptyList()
    private val genresResult = MutableStateFlow<List<TraktGenreEntity>>(emptyList())
    private var genresOnFetch: List<TraktGenreEntity>? = null
    private var genresFetchError: Throwable? = null
    private var genresFetchGate: CompletableDeferred<Unit>? = null
    private val genreShowsResult = MutableStateFlow<Map<GenreShowsKey, List<ShowEntity>>>(emptyMap())
    private val genreShowsOnFetch = mutableMapOf<GenreShowsKey, List<ShowEntity>>()
    private val genreShowsFetchErrors = mutableMapOf<String, Throwable>()
    private val genreShowsFetchGates = mutableMapOf<String, CompletableDeferred<Unit>>()
    private val fetchedGenreSlugs = mutableListOf<String>()
    private val refreshedGenreSlugs = mutableListOf<String>()
    private val fetchedGenreShowCategories = mutableListOf<GenreShowCategory>()
    private val refreshedGenreShowsResult = MutableStateFlow<PagingData<ShowEntity>?>(null)
    private var pagedGenreShowsResult = MutableStateFlow<PagingData<ShowEntity>>(PagingData.empty())

    public fun setPagedGenreShows(pagingData: PagingData<ShowEntity>) {
        pagedGenreShowsResult.value = pagingData
    }

    public fun setRefreshedGenreShows(pagingData: PagingData<ShowEntity>) {
        refreshedGenreShowsResult.value = pagingData
    }

    public suspend fun setGenreResult(result: List<ShowGenresEntity>) {
        entityListResult.emit(result)
    }

    public suspend fun setGenreWithShowsResult(result: List<GenreWithShowsEntity>) {
        genreWithShowsResult.emit(result)
    }

    public fun setGenres(genres: List<TraktGenreEntity>) {
        genresResult.value = genres
    }

    public fun setGenresOnFetch(genres: List<TraktGenreEntity>) {
        genresOnFetch = genres
    }

    public fun setGenresFetchError(error: Throwable?) {
        genresFetchError = error
    }

    public fun setGenresFetchGate(gate: CompletableDeferred<Unit>) {
        genresFetchGate = gate
    }

    public fun setGenreShows(slug: String, category: GenreShowCategory, shows: List<ShowEntity>) {
        genreShowsResult.update { it + (GenreShowsKey(slug, category) to shows) }
    }

    public fun setGenreShowsOnFetch(slug: String, category: GenreShowCategory, shows: List<ShowEntity>) {
        genreShowsOnFetch[GenreShowsKey(slug, category)] = shows
    }

    public fun setGenreShowsFetchError(slug: String, error: Throwable?) {
        if (error == null) genreShowsFetchErrors.remove(slug) else genreShowsFetchErrors[slug] = error
    }

    public fun setGenreShowsFetchGate(slug: String, gate: CompletableDeferred<Unit>) {
        genreShowsFetchGates[slug] = gate
    }

    public fun fetchedGenreSlugs(): List<String> = fetchedGenreSlugs.toList()

    public fun refreshedGenreSlugs(): List<String> = refreshedGenreSlugs.toList()

    public fun setGenreSlugs(slugs: List<String>) {
        genreSlugsResult = slugs
    }

    public fun setGenreShowCategory(category: GenreShowCategory) {
        genreShowCategoryFlow.value = category
    }

    public fun fetchedGenreShowCategories(): List<GenreShowCategory> = fetchedGenreShowCategories.toList()

    public fun clearFetchedGenreShowCategories() {
        fetchedGenreShowCategories.clear()
    }

    override suspend fun saveGenreShowCategory(category: GenreShowCategory) {
        genreShowCategoryFlow.value = category
    }

    override suspend fun getGenreShowCategory(): GenreShowCategory = genreShowCategoryFlow.value

    override fun observeGenreShowCategory(): Flow<GenreShowCategory> = genreShowCategoryFlow.asStateFlow()

    override suspend fun fetchGenresWithShows(forceRefresh: Boolean) {
    }

    override suspend fun fetchShowByGenreId(id: String, forceRefresh: Boolean) {
    }

    override fun observeGenresWithShows(): Flow<List<ShowGenresEntity>> = entityListResult.asStateFlow()

    override suspend fun observeGenrePosters() {
    }

    override fun getGenreSlugs(): List<String> = genreSlugsResult

    override fun observeGenres(): Flow<List<TraktGenreEntity>> = genresResult.asStateFlow()

    override fun observeGenreShows(slug: String, category: GenreShowCategory): Flow<List<ShowEntity>> =
        genreShowsResult.map { it[GenreShowsKey(slug, category)].orEmpty() }

    override suspend fun fetchTraktGenres(forceRefresh: Boolean) {
        genresFetchGate?.await()
        genresFetchError?.let { throw it }
        genresOnFetch?.forEach { genre ->
            genresResult.update { it + genre }
            delay(1)
        }
    }

    override suspend fun fetchGenreShows(slug: String, category: GenreShowCategory, forceRefresh: Boolean) {
        fetchedGenreShowCategories.add(category)
        fetchedGenreSlugs.add(slug)
        if (forceRefresh) refreshedGenreSlugs.add(slug)
        genreShowsFetchGates[slug]?.await()
        genreShowsFetchErrors[slug]?.let { throw it }
        genreShowsOnFetch[GenreShowsKey(slug, category)]?.let { setGenreShows(slug, category, it) }
    }

    override fun observeGenresWithShowRows(): Flow<List<GenreWithShowsEntity>> = genreWithShowsResult.asStateFlow()

    override fun getPagedGenreShows(
        slug: String,
        category: GenreShowCategory,
        forceRefresh: Boolean,
    ): Flow<PagingData<ShowEntity>> = when {
        forceRefresh && refreshedGenreShowsResult.value != null -> refreshedGenreShowsResult.filterNotNull()
        else -> pagedGenreShowsResult.asStateFlow()
    }
}

private data class GenreShowsKey(val slug: String, val category: GenreShowCategory)
