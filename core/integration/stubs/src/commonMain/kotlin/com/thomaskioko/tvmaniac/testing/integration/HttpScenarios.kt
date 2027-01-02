package com.thomaskioko.tvmaniac.testing.integration

import com.thomaskioko.tvmaniac.testing.integration.util.FixtureLoader
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

public const val TEST_PROFILE_SLUG: String = "integration-test-user"
public const val TEST_TODAY: String = "2026-04-19"
public const val TEST_NEXT_WEEK: String = "2026-04-26"

/** Trakt id of the list returned by `trakt/users/lists/create/success.json`. */
public const val TEST_CREATED_LIST_TRAKT_ID: Long = 99887766L

public const val TEST_CREATED_LIST_NAME: String = "Watch Later"

private const val BETTER_CALL_SAUL_START_DATE = "2015-02-08"

public class HttpScenarios(private val mockHandler: MockEngineHandler) {

    public fun stubBrowseGraph() {
        mockHandler.stubEndpoint(Endpoints.PublicCatalog.ShowsFavoritedWeekly)
        mockHandler.stubEndpoint(Endpoints.PublicCatalog.ShowsWatchedWeekly)
        mockHandler.stubEndpoint(Endpoints.PublicCatalog.GenresShows)
        mockHandler.stubEndpoint(Endpoints.PublicCatalog.ShowsTrending)
        mockHandler.stubEndpoint(Endpoints.PublicCatalog.ShowsPopular)
        stubUpcomingShows()
        mockHandler.stubEndpoint(Endpoints.PublicCatalog.SearchByTmdb)
        mockHandler.stubFixture(
            path = "/search/tmdb/60059",
            fixturePath = "trakt/search/better_call_saul.json",
            host = Endpoints.PublicCatalog.SearchByTmdb.host,
        )

        // Per-show public-catalog endpoints — single canonical fixture for any trakt id.
        mockHandler.stubEndpoint(Endpoints.PublicCatalog.ShowDetails)
        mockHandler.stubEndpoint(Endpoints.PublicCatalog.ShowSeasons)
        // Per-season episodes: catch-all returns empty so unstubbed seasons don't re-write
        // episode rows. The per-season stubs registered after win under last-registered-first-match
        // ordering. (Catalog has no entry for the catch-all because the empty-array fixture is
        // shared across endpoints and isn't tied to one resource folder.)
        mockHandler.stubPatternFixture(pathRegex = "/shows/\\d+/seasons/\\d+", fixturePath = "empty_array.json")
        mockHandler.stubEndpoint(Endpoints.PublicCatalog.ShowSeasonEpisodesS1)
        mockHandler.stubEndpoint(Endpoints.PublicCatalog.ShowSeasonEpisodesS2)
        mockHandler.stubEndpoint(Endpoints.PublicCatalog.ShowPeople)
        mockHandler.stubEndpoint(Endpoints.PublicCatalog.ShowRelated)
        mockHandler.stubEndpoint(Endpoints.PublicCatalog.ShowVideos)

        mockHandler.stubEndpoint(Endpoints.Tmdb.Person)

        // Per-show TMDB endpoints — single canonical fixture for any tmdb id.
        mockHandler.stubTmdbShowDetailsPattern()
        mockHandler.stubTmdbCreditsPattern()
        mockHandler.stubEndpoint(Endpoints.Tmdb.SeasonDetails)
        mockHandler.stubEndpoint(Endpoints.Tmdb.SeasonDetailsS1)
        mockHandler.stubEndpoint(Endpoints.Tmdb.SeasonDetailsS2)
        mockHandler.stubEndpoint(Endpoints.Tmdb.WatchProviders)
        mockHandler.stubEndpoint(Endpoints.Tmdb.RecommendedShows)
    }

    private fun stubUpcomingShows() {
        val discover = Endpoints.Tmdb.DiscoverTv
        mockHandler.stub(path = discover.path, host = discover.host) { request ->
            val fixture = FixtureLoader.load(discover.successFixture)
            val startDate = request.url.parameters["first_air_date.gte"]
            respond(
                content = startDate?.let { fixture.replace(BETTER_CALL_SAUL_START_DATE, it) } ?: fixture,
                headers = mockHandler.jsonHeaders,
            )
        }
    }

    public fun stubTrendingGenreError(genreSlug: String) {
        val trending = Endpoints.PublicCatalog.ShowsTrending
        mockHandler.stub(path = trending.path, host = trending.host) { request ->
            val isFailing = request.url.parameters["genres"] == genreSlug
            respond(
                content = FixtureLoader.load(if (isFailing) trending.errorFixture else trending.successFixture),
                status = if (isFailing) HttpStatusCode.Forbidden else HttpStatusCode.OK,
                headers = mockHandler.jsonHeaders,
            )
        }
    }

    public fun stubPersonName(personId: Long, name: String) {
        mockHandler.stub(
            path = "/3/person/$personId",
            body = FixtureLoader.load(Endpoints.Tmdb.Person.successFixture).replace("\"Jared Harris\"", "\"$name\""),
            host = Endpoints.Tmdb.Person.host,
        )
    }

    public fun stubShowDetailsTitle(tmdbId: Long, title: String) {
        mockHandler.stub(
            path = "/3/tv/$tmdbId",
            body = FixtureLoader.load(Endpoints.Tmdb.ShowDetails.successFixture).replace("\"Breaking Bad\"", "\"$title\""),
            host = Endpoints.Tmdb.ShowDetails.host,
        )
    }

    public fun stubSecondSeasonEpisodeDate(tmdbId: Long, isoDate: String) {
        val season = Endpoints.Tmdb.SeasonDetailsS2
        mockHandler.stub(
            path = "/3/tv/$tmdbId/season/2",
            body = FixtureLoader.load(season.successFixture).replace("\"2009-03-16\"", "\"$isoDate\""),
            host = season.host,
        )
    }

    public fun stubUnairedSecondSeason() {
        mockHandler.stubTmdbShowDetailsPattern(unairedSeasonNumber = 2)
        mockHandler.stubEndpoint(Endpoints.Tmdb.SeasonDetailsS2, HttpStatusCode.NotFound)
        mockHandler.stubPatternFixture(
            pathRegex = Endpoints.PublicCatalog.ShowSeasonEpisodesS2.pathRegex,
            fixturePath = EMPTY_ARRAY_FIXTURE,
        )
    }

    public fun stubRemovedSecondSeason() {
        mockHandler.stubTmdbShowDetailsPattern(removedSeasonNumber = 2)
    }

    public fun stubSearch(query: String) {
        mockHandler.stubSearchByQuery(query)
    }

    public fun stubEmptySearch() {
        mockHandler.stubFixture(path = Endpoints.PublicCatalog.Search.path, fixturePath = EMPTY_ARRAY_FIXTURE)
    }

    public fun stubSearchError(query: String) {
        mockHandler.stubSearchByQuery(query, HttpStatusCode.Forbidden)
    }

    public fun stubTraktSyncHistoryPost() {
        mockHandler.stubEndpoint(Endpoints.Trakt.SyncHistory, method = HttpMethod.Post)
    }

    public fun stubSimklSyncHistoryPost() {
        mockHandler.stubEndpoint(Endpoints.Simkl.SyncHistory, method = HttpMethod.Post)
    }

    public fun stubTraktCalendarWeek(weekStart: String = TEST_TODAY, days: Int = 7) {
        traktCalendarWeeks(weekStart, days).forEach { mockHandler.stubEndpoint(it) }
    }

    public fun stubTraktCalendarWeekEmpty(weekStart: String = TEST_TODAY, days: Int = 7) {
        traktCalendarWeeks(weekStart, days).forEach { calendar ->
            mockHandler.stubFixture(path = calendar.path, fixturePath = EMPTY_ARRAY_FIXTURE, host = calendar.host)
        }
    }

    public fun stubTraktCalendarWeekError(
        weekStart: String = TEST_TODAY,
        days: Int = 7,
        status: HttpStatusCode = HttpStatusCode.NotFound,
    ) {
        traktCalendarWeeks(weekStart, days).forEach { mockHandler.stubEndpoint(it, status) }
    }

    private fun traktCalendarWeeks(weekStart: String, days: Int): List<Endpoint.Exact> {
        val dayBefore = (Instant.parse("${weekStart}T00:00:00Z") - 1.days).toString().substringBefore('T')
        return listOf(
            Endpoints.Trakt.calendar(weekStart, days),
            Endpoints.Trakt.calendar(weekStart, days + 1),
            Endpoints.Trakt.calendar(dayBefore, days + 1),
        )
    }

    public fun stubSimklSearch() {
        mockHandler.stubEndpoint(Endpoints.Simkl.Search)
    }

    public fun stubSimklSearchEmpty() {
        mockHandler.stubFixture(path = Endpoints.Simkl.Search.path, fixturePath = EMPTY_ARRAY_FIXTURE, host = Endpoints.Simkl.Search.host)
    }

    public fun stubSimklSearchError(status: HttpStatusCode = HttpStatusCode.NotFound) {
        mockHandler.stubEndpoint(Endpoints.Simkl.Search, status)
    }

    public fun stubSimklCalendarFeed() {
        mockHandler.stubEndpoint(Endpoints.Simkl.CalendarTvFeed)
    }

    public fun stubSimklCalendarFeedEmpty() {
        val calendar = Endpoints.Simkl.CalendarTvFeed
        mockHandler.stubFixture(path = calendar.path, fixturePath = "simkl/calendar/empty.json", host = calendar.host)
    }

    public fun stubSimklCalendarFeedError(status: HttpStatusCode = HttpStatusCode.NotFound) {
        mockHandler.stubEndpoint(Endpoints.Simkl.CalendarTvFeed, status)
    }

    public fun stubTraktLibrarySync() {
        mockHandler.stubEndpoint(Endpoints.Trakt.SyncLastActivities)
        mockHandler.stubEndpoint(Endpoints.Trakt.SyncWatchedShows)
        mockHandler.stubEndpoint(Endpoints.Trakt.UsersMeWatchlistShows)
        mockHandler.stubEndpoint(Endpoints.Trakt.UsersHiddenDropped)
        mockHandler.stubEndpoint(Endpoints.PublicCatalog.ShowDetails)
        mockHandler.stubEndpoint(Endpoints.PublicCatalog.ShowSeasons)
        mockHandler.stubTmdbShowDetailsPattern()
        mockHandler.stubEndpoint(Endpoints.Tmdb.WatchProviders)
        mockHandler.stubEndpoint(Endpoints.Tmdb.RecommendedShows)

        stubShowsFrom(Endpoints.Trakt.UsersMeWatchlistShows.successFixture)
        stubShowsFrom(Endpoints.Trakt.SyncWatchedShows.successFixture)
    }

    public fun stubTraktWatchlistSync() {
        mockHandler.stubEndpoint(Endpoints.Trakt.SyncProgressUpNextNitro)
        mockHandler.stubEndpoint(Endpoints.Trakt.SyncPlaybackEpisodes)
        mockHandler.stubEndpoint(Endpoints.Trakt.SyncWatchedShows)
        mockHandler.stubEndpoint(Endpoints.Trakt.ShowProgressWatched)
        mockHandler.stubEndpoint(Endpoints.Trakt.UsersHiddenProgressWatched)

        stubShowsFrom(Endpoints.Trakt.SyncProgressUpNextNitro.successFixture)
    }

    public fun stubTraktProfileSync(slug: String = TEST_PROFILE_SLUG) {
        mockHandler.stubEndpoint(Endpoints.Trakt.UsersMe)
        mockHandler.stubEndpoint(Endpoints.Trakt.userStats(slug))
        mockHandler.stubEndpoint(Endpoints.Trakt.userLists(slug))
        mockHandler.stubEndpoint(Endpoints.Trakt.UserListItems)
    }

    public fun stubTraktAddShowToList(listId: Long, slug: String = TEST_PROFILE_SLUG) {
        mockHandler.stubEndpoint(Endpoints.Trakt.addShowToList(slug, listId), method = HttpMethod.Post)
    }

    public fun stubTraktAddShowToListRejected(listId: Long, slug: String = TEST_PROFILE_SLUG) {
        val endpoint = Endpoints.Trakt.addShowToList(slug, listId)
        mockHandler.stubFixture(
            method = HttpMethod.Post,
            path = endpoint.path,
            fixturePath = "trakt/users/lists/items/add/not_found.json",
            host = endpoint.host,
        )
    }

    public fun stubTraktCreateList(slug: String = TEST_PROFILE_SLUG) {
        mockHandler.stubEndpoint(Endpoints.Trakt.createList(slug), method = HttpMethod.Post)
    }

    public fun stubTraktListItems(listId: Long, slug: String = TEST_PROFILE_SLUG) {
        mockHandler.stubFixture(
            path = "/users/$slug/lists/$listId/items",
            fixturePath = "trakt/users/lists/items/with_show.json",
        )
    }

    public fun stubTraktRemoveShowFromList(listId: Long, slug: String = TEST_PROFILE_SLUG) {
        mockHandler.stubEndpoint(Endpoints.Trakt.removeShowFromList(slug, listId), method = HttpMethod.Post)
    }

    public fun stubTraktUpdateList(listId: Long, slug: String = TEST_PROFILE_SLUG) {
        mockHandler.stub(
            method = HttpMethod.Put,
            path = "/users/$slug/lists/$listId",
            body = "[]",
        )
    }

    public fun stubTraktDeleteList(listId: Long, slug: String = TEST_PROFILE_SLUG) {
        mockHandler.stub(
            method = HttpMethod.Delete,
            path = "/users/$slug/lists/$listId",
            body = "",
            status = HttpStatusCode.NoContent,
        )
    }

    public fun stubTraktUsersMeUnauthorized() {
        mockHandler.stubEndpoint(Endpoints.Trakt.UsersMe, HttpStatusCode.Unauthorized)
    }

    public fun stubSimklProfileEndpoints() {
        mockHandler.stubEndpoint(endpoint = Endpoints.Simkl.UsersSettings, method = HttpMethod.Post)
        mockHandler.stubEndpoint(endpoint = Endpoints.Simkl.UsersStats, method = HttpMethod.Post)
    }

    public fun stubSimklWatchedHistory() {
        mockHandler.stubEndpoint(Endpoints.Simkl.SyncAllItems)
    }

    public fun stubSimklPlanToWatchWatchlist() {
        mockHandler.stubFixture(
            path = Endpoints.Simkl.SyncAllItems.path,
            fixturePath = "simkl/sync/all-items/start_watching.json",
        )
    }

    public fun stubSimklActivities() {
        mockHandler.stubEndpoint(Endpoints.Simkl.SyncActivities)
    }

    public fun stubSimklUserSettingsUnauthorized() {
        mockHandler.stubEndpoint(Endpoints.Simkl.UsersSettings, HttpStatusCode.Unauthorized)
    }

    public fun stubTraktAuthenticatedEndpoints(
        slug: String = TEST_PROFILE_SLUG,
        today: String = TEST_TODAY,
        nextWeek: String = TEST_NEXT_WEEK,
    ) {
        val endpoints = Endpoints.Trakt.authenticatedEndpoints + listOf(
            Endpoints.Trakt.userStats(slug),
            Endpoints.Trakt.userLists(slug),
        ) + traktCalendarWeeks(today, days = 7) + traktCalendarWeeks(nextWeek, days = 7)
        endpoints.forEach { mockHandler.stubEndpoint(it) }

        // Shared empty-array fixture, not tied to one catalog entry, so it isn't a plain Endpoint.
        // Kept as explicit glue, mirroring the seasons catch-all in stubBrowseGraph.
        mockHandler.stubPatternFixture(
            pathRegex = "/users/me/history/shows/\\d+",
            fixturePath = EMPTY_ARRAY_FIXTURE,
        )

        stubShowsFrom(Endpoints.Trakt.UsersMeWatchlistShows.successFixture)
        stubShowsFrom(Endpoints.Trakt.SyncWatchedShows.successFixture)
        stubShowsFrom(Endpoints.Trakt.SyncProgressUpNextNitro.successFixture)
    }

    public fun stubTraktLastActivitiesFailingAfterFirstRequest() {
        val endpoint = Endpoints.Trakt.SyncLastActivities
        var requestCount = 0
        mockHandler.stub(path = endpoint.path, host = endpoint.host) { _ ->
            val status = if (requestCount++ == 0) HttpStatusCode.OK else HttpStatusCode.Forbidden
            val fixture = if (status.isSuccess()) endpoint.successFixture else endpoint.errorFixture
            respond(content = FixtureLoader.load(fixture), status = status, headers = mockHandler.jsonHeaders)
        }
    }

    public fun stubSimklAuthenticatedEndpoints() {
        Endpoints.Simkl.authenticatedEndpoints.forEach { mockHandler.stubEndpoint(it) }
    }

    private fun stubShowsFrom(fixturePath: String) {
        showFixtures(FixtureLoader.load(fixturePath)).forEach { mockHandler.stubShow(it) }
    }
}
