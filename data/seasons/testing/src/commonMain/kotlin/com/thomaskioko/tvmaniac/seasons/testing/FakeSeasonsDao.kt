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
import kotlinx.coroutines.flow.flowOf

public class FakeSeasonsDao : SeasonsDao {

    private val state = MutableStateFlow<Map<Long, Season>>(emptyMap())
    private val showSeasons = MutableStateFlow<List<ShowSeasons>>(emptyList())
    private var seasonByShowAndNumber: GetSeasonByShowAndNumber? = null
    private var latestSeasons: List<LatestSeasonPerFollowedShow> = emptyList()

    public fun entries(): List<Season> = state.value.values.toList()

    public fun setShowSeasons(seasons: List<ShowSeasons>) {
        showSeasons.value = seasons
    }

    public fun setSeasonByShowAndNumber(season: GetSeasonByShowAndNumber?) {
        seasonByShowAndNumber = season
    }

    public fun setLatestSeasonPerFollowedShow(seasons: List<LatestSeasonPerFollowedShow>) {
        latestSeasons = seasons
    }

    override fun upsert(season: Season) {
        state.value += (season.id.id to season)
    }

    override fun upsert(entityList: List<Season>) {
        state.value += entityList.associateBy { it.id.id }
    }

    override fun fetchShowSeasons(showId: Long, includeSpecials: Boolean): List<ShowSeasons> = showSeasons.value

    override fun observeSeasonsByShowId(showId: Long, includeSpecials: Boolean): Flow<List<ShowSeasons>> =
        showSeasons.asStateFlow()

    override suspend fun getSeasonByShowAndNumber(showId: Long, seasonNumber: Long): GetSeasonByShowAndNumber? =
        seasonByShowAndNumber

    override fun observeSeasonById(seasonId: Long): Flow<SeasonById?> = flowOf(null)

    override suspend fun getLatestSeasonPerFollowedShow(): List<LatestSeasonPerFollowedShow> = latestSeasons

    override fun updateImageUrl(seasonId: Long, imageUrl: String) {
        state.value[seasonId]?.let { state.value += (seasonId to it.copy(image_url = imageUrl)) }
    }

    override fun delete(showId: Long) {
        state.value = state.value.filterValues { it.show_id.id != showId }
    }

    override fun deleteAll() {
        state.value = emptyMap()
    }
}
