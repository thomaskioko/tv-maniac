package com.thomaskioko.tvmaniac.testing.integration

public data class Scenario(
    val name: String,
    val register: HttpScenarios.() -> Unit,
)

public object Scenarios {

    public const val UNAUTHENTICATED: String = "unauthenticated"
    public const val AUTHENTICATED_TRAKT: String = "authenticatedTrakt"

    public const val SEARCH: String = "search"
    public const val UNAIRED_SEASON: String = "unairedSeason"
    public const val UPCOMING_EPISODE: String = "upcomingEpisode"

    public const val SEARCH_QUERY: String = "Breaking Bad"

    private val all: List<Scenario> = listOf(
        Scenario(name = UNAUTHENTICATED) {
            stubBrowseGraph()
            stubTraktUsersMeUnauthorized()
        },
        Scenario(name = SEARCH) {
            stubBrowseGraph()
            stubTraktUsersMeUnauthorized()
            stubSearch(SEARCH_QUERY)
            stubPersonName(personId = 84497L, name = "Aaron Paul")
            stubPersonName(personId = 1177777L, name = "Alex Graves")
            stubShowDetailsTitle(tmdbId = 1104L, title = "Mad Men")
        },
        Scenario(name = UNAIRED_SEASON) {
            stubBrowseGraph()
            stubTraktUsersMeUnauthorized()
            stubSearch(SEARCH_QUERY)
            stubUnairedSecondSeason()
        },
        Scenario(name = UPCOMING_EPISODE) {
            stubBrowseGraph()
            stubTraktUsersMeUnauthorized()
            stubSecondSeasonEpisodeDate(tmdbId = 1396L, isoDate = "2126-04-21")
        },
        Scenario(name = AUTHENTICATED_TRAKT) {
            stubBrowseGraph()
            stubTraktAuthenticatedEndpoints()
            stubTraktLastActivitiesFailingAfterFirstRequest()
        },
    )

    public fun find(name: String): Scenario? = all.firstOrNull { it.name == name }

    public fun names(): List<String> = all.map { it.name }

    public fun apply(handler: MockEngineHandler, name: String) {
        val scenario = checkNotNull(find(name)) {
            "Unknown stub scenario \"$name\". Available: ${names().joinToString()}"
        }
        HttpScenarios(handler).apply(scenario.register)
    }
}
