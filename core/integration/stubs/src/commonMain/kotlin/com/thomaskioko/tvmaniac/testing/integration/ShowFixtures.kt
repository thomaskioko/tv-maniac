package com.thomaskioko.tvmaniac.testing.integration

import com.thomaskioko.tvmaniac.testing.integration.util.FixtureLoader
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

public data class ShowFixture(
    val traktId: Long,
    val tmdbId: Long,
    val slug: String,
    val imdb: String,
    val title: String,
    val year: Int,
)

/**
 * Parses a Trakt watchlist response body (array of `{ "show": { "ids": ..., "title": ..., "year": ... } }`)
 * into a list of [ShowFixture]. The returned ids/metadata are the source of truth for any
 * per-show stub registered via [stubShow].
 */
public fun showFixtures(json: String): List<ShowFixture> {
    return Json.parseToJsonElement(json).jsonArray.map { entry ->
        val show = entry.jsonObject.getValue("show").jsonObject
        val ids = show.getValue("ids").jsonObject
        ShowFixture(
            traktId = ids.getValue("trakt").jsonPrimitive.long,
            tmdbId = ids.getValue("tmdb").jsonPrimitive.long,
            slug = ids.getValue("slug").jsonPrimitive.content,
            imdb = ids.getValue("imdb").jsonPrimitive.content,
            title = show.getValue("title").jsonPrimitive.content,
            year = show.getValue("year").jsonPrimitive.int,
        )
    }
}

/**
 * Trakt id of the show whose canonical fixtures (details, seasons, episodes) are the source of
 * truth for the test data. Other followed shows reuse this canonical body via per-show stubs that
 * rewrite ids; their season-episode endpoints are stubbed empty to keep `episode.id` collisions out
 * of the database.
 */
public const val CANONICAL_SHOW_TRAKT_ID: Long = 1388L

public const val CANONICAL_SHOW_TMDB_ID: Long = 1396L

private const val MAX_STUBBED_SEASON_NUMBER = 5

private const val MAX_SHOW_ID_IN_STUBBED_EPISODE_ID = 200_000L

/**
 * Registers per-show exact-path stubs for [show] on this [MockEngineHandler]:
 * - Trakt `/shows/{traktId}` returns the canonical `Endpoints.PublicCatalog.ShowDetails` body with ids,
 *   title, year, and `first_aired` rewritten to match [show].
 * - Trakt `/shows/{traktId}/seasons` returns the canonical `Endpoints.PublicCatalog.ShowSeasons` body
 *   with each season's `ids.trakt` rewritten to a per-show value so seasons don't collide on the
 *   shared PRIMARY KEY when multiple shows are synced from the same fixture.
 * - TMDB `/3/tv/{tmdbId}` returns the canonical `Endpoints.Tmdb.ShowDetails` body with the root
 *   `id` and `name` rewritten. The `seasons` array is kept so each show's metadata sync fetches
 *   its own season-episode bodies.
 * - TMDB `/3/tv/{tmdbId}/season/{1,2}` (non-canonical shows only) returns the canonical season
 *   bodies with the season `id` and every `episodes[].id` rewritten to per-show values, so seasons
 *   and episodes don't collide on the shared PRIMARY KEY when multiple shows sync from the same
 *   fixture. Without unique ids, `INSERT OR REPLACE INTO episode (id, ...)` would leave only the
 *   last-synced show owning the episode rows. The canonical show keeps the original ids and is
 *   served by the `Endpoints.Tmdb.SeasonDetailsS{1,2}` pattern stubs.
 * - TMDB `/3/tv/{tmdbId}/watch/providers` returns the canonical
 *   `Endpoints.Tmdb.WatchProviders` body with the root `id` rewritten.
 *
 * For non-canonical shows, also registers `/shows/{traktId}/seasons/{0..MAX}` stubs that return
 * empty arrays. Without these, the `Endpoints.Trakt.ShowSeasonEpisodesS{1,2}` patterns serve the
 * canonical Breaking Bad episodes for every show, and `INSERT OR REPLACE INTO episode (id, ...)`
 * leaves only the last-synced show owning the episode rows.
 *
 * Pattern fallbacks (`Endpoints.PublicCatalog.ShowDetails`, etc.) registered earlier are overridden by
 * these exact-path stubs because `MockEngineHandler.handle()` iterates `stubs.asReversed()`.
 */
public fun MockEngineHandler.stubShow(show: ShowFixture) {
    val traktDetailsTemplate = FixtureLoader.load(Endpoints.PublicCatalog.ShowDetails.successFixture)
    val traktSeasonsTemplate = FixtureLoader.load(Endpoints.PublicCatalog.ShowSeasons.successFixture)
    val tmdbDetailsTemplate = FixtureLoader.load(Endpoints.Tmdb.ShowDetails.successFixture)
    val tmdbProvidersTemplate = FixtureLoader.load(Endpoints.Tmdb.WatchProviders.successFixture)
    val tmdbSeason1Template = FixtureLoader.load(Endpoints.Tmdb.SeasonDetailsS1.successFixture)
    val tmdbSeason2Template = FixtureLoader.load(Endpoints.Tmdb.SeasonDetailsS2.successFixture)

    stub(
        path = "/shows/${show.traktId}",
        body = rewriteTraktShowIds(traktDetailsTemplate, show),
    )
    stub(
        path = "/shows/${show.traktId}/seasons",
        body = if (show.traktId == CANONICAL_SHOW_TRAKT_ID) {
            traktSeasonsTemplate
        } else {
            rewriteTraktSeasonIds(traktSeasonsTemplate, show)
        },
    )
    stub(
        path = "/3/tv/${show.tmdbId}",
        body = if (show.traktId == CANONICAL_SHOW_TRAKT_ID) {
            rewriteRootId(tmdbDetailsTemplate, show.tmdbId)
        } else {
            rewriteTmdbShowDetails(tmdbDetailsTemplate, show)
        },
    )
    stub(
        path = "/3/tv/${show.tmdbId}/watch/providers",
        body = rewriteRootId(tmdbProvidersTemplate, show.tmdbId),
    )

    if (show.traktId != CANONICAL_SHOW_TRAKT_ID) {
        stub(
            path = "/3/tv/${show.tmdbId}/season/1",
            body = rewriteTmdbSeasonDetailIds(tmdbSeason1Template, show),
        )
        stub(
            path = "/3/tv/${show.tmdbId}/season/2",
            body = rewriteTmdbSeasonDetailIds(tmdbSeason2Template, show),
        )

        for (seasonNumber in 0..MAX_STUBBED_SEASON_NUMBER) {
            stub(
                path = "/shows/${show.traktId}/seasons/$seasonNumber",
                body = "[]",
            )
        }
    }
}

private fun rewriteTraktShowIds(template: String, show: ShowFixture): String {
    val obj = Json.parseToJsonElement(template).jsonObject
    val updatedIds = JsonObject(
        obj.getValue("ids").jsonObject.toMutableMap().apply {
            this["trakt"] = JsonPrimitive(show.traktId)
            this["tmdb"] = JsonPrimitive(show.tmdbId)
            this["slug"] = JsonPrimitive(show.slug)
            this["imdb"] = JsonPrimitive(show.imdb)
        },
    )
    val updated = JsonObject(
        obj.toMutableMap().apply {
            this["ids"] = updatedIds
            this["title"] = JsonPrimitive(show.title)
            this["year"] = JsonPrimitive(show.year)
            this["first_aired"] = JsonPrimitive("${show.year}-01-01T00:00:00.000Z")
        },
    )
    return Json.encodeToString(JsonObject.serializer(), updated)
}

/**
 * Registers the TMDB show-details catch-all so an unregistered show gets its own season ids.
 *
 * The raw fixture carries the canonical show's season ids. Served unchanged for an arbitrary id,
 * any pipeline that fetches details for a show [stubShow] never registered upserts season rows
 * under the canonical show's season ids and takes ownership of them. The canonical show is then
 * left with no seasons, its watched episodes stop counting, and it drops out of every
 * `watched_count > 0` query. The per-show ids here match what [stubShow] writes, so both paths
 * agree. The canonical show keeps its own season ids.
 *
 * The season [unairedSeasonNumber] has no episodes and no overview in each reply, and no reply lists
 * the season [removedSeasonNumber].
 */
public fun MockEngineHandler.stubTmdbShowDetailsPattern(
    unairedSeasonNumber: Int? = null,
    removedSeasonNumber: Int? = null,
) {
    val fixture = FixtureLoader.load(Endpoints.Tmdb.ShowDetails.successFixture)
    val template = rewriteSeasons(fixture, unairedSeasonNumber, removedSeasonNumber)
    stubPattern(
        pathRegex = Endpoints.Tmdb.ShowDetails.pathRegex,
        host = Endpoints.Tmdb.ShowDetails.host,
    ) { request ->
        val tmdbId = request.url.encodedPath.substringAfterLast('/').toLongOrNull()
        respond(
            content = if (tmdbId == null || tmdbId == CANONICAL_SHOW_TMDB_ID) {
                template
            } else {
                rewriteTmdbSeasonIdsFor(template, tmdbId)
            },
            status = HttpStatusCode.OK,
            headers = jsonHeaders,
        )
    }
}

/**
 * Registers the TMDB aggregate credits with the cast of the Trakt people fixture.
 *
 * The app reads the cast from Trakt when it knows the Trakt id of the show, and from TMDB when it
 * does not. A show opened from a link can take either way, so both replies list the same cast.
 */
public fun MockEngineHandler.stubTmdbCreditsPattern() {
    val credits = Json.parseToJsonElement(FixtureLoader.load(Endpoints.Tmdb.Credits.successFixture)).jsonObject
    val people = Json.parseToJsonElement(FixtureLoader.load(Endpoints.PublicCatalog.ShowPeople.successFixture)).jsonObject
    val cast = people.getValue("cast").jsonArray.map { tmdbCastMember(it.jsonObject) }
    stubPattern(
        pathRegex = Endpoints.Tmdb.Credits.pathRegex,
        body = Json.encodeToString(JsonObject.serializer(), JsonObject(credits + ("cast" to JsonArray(cast)))),
        host = Endpoints.Tmdb.Credits.host,
    )
}

private fun tmdbCastMember(traktMember: JsonObject): JsonObject {
    val person = traktMember.getValue("person").jsonObject
    val episodeCount = traktMember.getValue("episode_count")
    val role = JsonObject(mapOf("character" to traktMember.getValue("character"), "episode_count" to episodeCount))
    return JsonObject(
        mapOf(
            "id" to person.getValue("ids").jsonObject.getValue("tmdb"),
            "name" to person.getValue("name"),
            "total_episode_count" to episodeCount,
            "roles" to JsonArray(listOf(role)),
        ),
    )
}

private fun rewriteSeasons(template: String, unairedSeasonNumber: Int?, removedSeasonNumber: Int?): String {
    if (unairedSeasonNumber == null && removedSeasonNumber == null) return template
    val obj = Json.parseToJsonElement(template).jsonObject
    val seasons = obj.getValue("seasons").jsonArray.map { it.jsonObject }
        .filterNot { it.getValue("season_number").jsonPrimitive.int == removedSeasonNumber }
        .map { season ->
            if (season.getValue("season_number").jsonPrimitive.int == unairedSeasonNumber) {
                JsonObject(season + mapOf("episode_count" to JsonPrimitive(0), "overview" to JsonPrimitive("")))
            } else {
                season
            }
        }
    return Json.encodeToString(JsonObject.serializer(), JsonObject(obj + ("seasons" to JsonArray(seasons))))
}

private fun rewriteTmdbSeasonIdsFor(template: String, tmdbId: Long): String {
    val obj = Json.parseToJsonElement(template).jsonObject
    val updated = JsonObject(
        obj.toMutableMap().apply {
            this["id"] = JsonPrimitive(tmdbId)
            this["seasons"] = perShowSeasons(obj, tmdbId)
        },
    )
    return Json.encodeToString(JsonObject.serializer(), updated)
}

private fun perShowSeasons(obj: JsonObject, tmdbId: Long): JsonArray =
    JsonArray(
        obj.getValue("seasons").jsonArray.map { season ->
            val seasonObj = season.jsonObject
            val seasonNumber = seasonObj.getValue("season_number").jsonPrimitive.int
            JsonObject(
                seasonObj.toMutableMap().apply {
                    this["id"] = JsonPrimitive(tmdbId * 100 + seasonNumber)
                },
            )
        },
    )

private fun rewriteRootId(template: String, id: Long): String {
    val obj = Json.parseToJsonElement(template).jsonObject
    val updated = JsonObject(obj.toMutableMap().apply { this["id"] = JsonPrimitive(id) })
    return Json.encodeToString(JsonObject.serializer(), updated)
}

private fun rewriteTmdbShowDetails(template: String, show: ShowFixture): String {
    val obj = Json.parseToJsonElement(rewriteTmdbSeasonIdsFor(template, show.tmdbId)).jsonObject
    val details = mapOf("name" to JsonPrimitive(show.title), "first_air_date" to JsonPrimitive("${show.year}-01-01"))
    return Json.encodeToString(JsonObject.serializer(), JsonObject(obj + details))
}

private fun rewriteTmdbSeasonDetailIds(template: String, show: ShowFixture): String {
    val obj = Json.parseToJsonElement(template).jsonObject
    val seasonNumber = obj.getValue("season_number").jsonPrimitive.int
    val perShowSeasonId = show.tmdbId * 100 + seasonNumber
    val rewrittenEpisodes = obj.getValue("episodes").jsonArray.map { episode ->
        val episodeObj = episode.jsonObject
        val episodeNumber = episodeObj.getValue("episode_number").jsonPrimitive.int
        JsonObject(
            episodeObj.toMutableMap().apply {
                this["id"] = JsonPrimitive((show.tmdbId % MAX_SHOW_ID_IN_STUBBED_EPISODE_ID * 100 + seasonNumber) * 100 + episodeNumber)
                this["show_id"] = JsonPrimitive(show.tmdbId)
            },
        )
    }
    val updated = JsonObject(
        obj.toMutableMap().apply {
            this["id"] = JsonPrimitive(perShowSeasonId)
            this["episodes"] = JsonArray(rewrittenEpisodes)
        },
    )
    return Json.encodeToString(JsonObject.serializer(), updated)
}

private fun rewriteTraktSeasonIds(template: String, show: ShowFixture): String {
    val seasons = Json.parseToJsonElement(template).jsonArray
    val rewritten = JsonArray(
        seasons.map { season ->
            val seasonObj = season.jsonObject
            val seasonNumber = seasonObj.getValue("number").jsonPrimitive.int
            val perShowSeasonId = show.traktId * 100 + seasonNumber
            val updatedIds = JsonObject(
                seasonObj.getValue("ids").jsonObject.toMutableMap().apply {
                    this["trakt"] = JsonPrimitive(perShowSeasonId)
                },
            )
            JsonObject(seasonObj.toMutableMap().apply { this["ids"] = updatedIds })
        },
    )
    return Json.encodeToString(JsonArray.serializer(), rewritten)
}
