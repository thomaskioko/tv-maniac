package com.thomaskioko.tvmaniac.seasons.testing

import com.thomaskioko.tvmaniac.db.GetSeasonByShowAndNumber
import com.thomaskioko.tvmaniac.db.LatestSeasonPerFollowedShow
import com.thomaskioko.tvmaniac.db.Season
import com.thomaskioko.tvmaniac.db.SeasonById
import com.thomaskioko.tvmaniac.db.ShowSeasons
import com.thomaskioko.tvmaniac.seasons.api.SeasonsDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

public class FakeSeasonsDao : SeasonsDao {

    private val state = MutableStateFlow<Map<Long, Season>>(emptyMap())
    private val showSeasons = MutableStateFlow<List<ShowSeasons>>(emptyList())
    private val seasonById = MutableStateFlow<SeasonById?>(null)
    private var seasonByShowAndNumberResult: Result<GetSeasonByShowAndNumber?> = Result.success(null)
    private var latestSeasonsResult: Result<List<LatestSeasonPerFollowedShow>> = Result.success(emptyList())

    public fun entries(): List<Season> = state.value.values.toList()

    public fun setShowSeasons(seasons: List<ShowSeasons>) {
        showSeasons.value = seasons
    }

    public fun setSeasonById(season: SeasonById?) {
        seasonById.value = season
    }

    public fun setSeasonByShowAndNumberResult(result: Result<GetSeasonByShowAndNumber?>) {
        seasonByShowAndNumberResult = result
    }

    public fun setLatestSeasonPerFollowedShowResult(result: Result<List<LatestSeasonPerFollowedShow>>) {
        latestSeasonsResult = result
    }

    override fun upsert(season: Season) {
        state.update { it + (season.id.id to season) }
    }

    override fun upsert(entityList: List<Season>) {
        state.update { it + entityList.associateBy { season -> season.id.id } }
    }

    override fun fetchShowSeasons(showId: Long, includeSpecials: Boolean): List<ShowSeasons> = showSeasons.value

    override fun observeSeasonsByShowId(showId: Long, includeSpecials: Boolean): Flow<List<ShowSeasons>> =
        showSeasons.asStateFlow()

    override suspend fun getSeasonByShowAndNumber(showId: Long, seasonNumber: Long): GetSeasonByShowAndNumber? =
        seasonByShowAndNumberResult.getOrThrow()

    override fun observeSeasonById(seasonId: Long): Flow<SeasonById?> = seasonById.asStateFlow()

    override suspend fun getLatestSeasonPerFollowedShow(): List<LatestSeasonPerFollowedShow> =
        latestSeasonsResult.getOrThrow()

    override fun updateImageUrl(seasonId: Long, imageUrl: String) {
    }

    override fun delete(showId: Long) {
    }

    override fun deleteAll() {
        state.value = emptyMap()
    }
}
