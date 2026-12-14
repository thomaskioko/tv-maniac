package com.thomaskioko.tvmaniac.app.profile

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.thomaskioko.tvmaniac.db.AndroidDatabaseDriverBuilder
import com.thomaskioko.tvmaniac.db.DatabaseFactory
import com.thomaskioko.tvmaniac.db.EpisodeId
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.SeasonId
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.db.TvManiacDatabase

/** Invoked by the shell before collection, so fixture writes are outside the recorded journey. */
public class SeedProfileLibrary : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val driver = AndroidDatabaseDriverBuilder(context.applicationContext as Application).build()
        try {
            val database = DatabaseFactory(driver).createDatabase()
            database.transaction {
                profileShows.forEach { database.seedShow(it) }
            }
            setResult(Activity.RESULT_OK, "library-ready", null)
        } finally {
            driver.close()
        }
    }
}

private fun TvManiacDatabase.seedShow(show: ProfileShow) {
    val tmdbId = Id<TmdbId>(show.tmdbId)
    val artwork = "https://image.tmdb.org/t/p/w500/profile-${show.number}.jpg"
    val followedAt = 1_700_000_000_000L - show.number
    tvShowQueries.upsert(
        tmdb_id = tmdbId,
        name = show.title,
        overview = "A fixture for the weekly profile.",
        language = "en",
        year = "2008",
        ratings = 8.0,
        vote_count = 100,
        genres = listOf("Drama"),
        status = "Ended",
        episode_numbers = "2",
        season_numbers = "1",
        poster_path = artwork,
        backdrop_path = artwork,
    )
    val showId = tvShowQueries.getShowIdByTmdbId(tmdbId).executeAsOne()
    followedShowsQueries.upsert(showId, tmdbId, followedAt, "NOTHING")
    val seasonId = Id<SeasonId>(show.tmdbId * 10)
    seasonsQueries.upsert(
        id = seasonId,
        show_id = showId,
        season_number = 1,
        episode_count = 2,
        title = "Season 1",
        overview = null,
        image_url = artwork,
    )
    for (number in 1L..2L) {
        val episodeId = Id<EpisodeId>(show.tmdbId * 10 + number)
        episodesQueries.upsert(
            id = episodeId, season_id = seasonId, show_id = showId, episode_number = number,
            title = "Episode $number", overview = "", runtime = 45, vote_count = 100,
            ratings = 8.0, image_url = artwork, first_aired = 1_200_000_000_000L,
        )
        if (show.started && number == 1L) {
            watchedEpisodesQueries.upsert(showId, episodeId, 1, number, followedAt, "NOTHING")
            continueWatchingQueries.upsertMembershipForLocalMark(showId, tmdbId, followedAt)
        }
    }
}
