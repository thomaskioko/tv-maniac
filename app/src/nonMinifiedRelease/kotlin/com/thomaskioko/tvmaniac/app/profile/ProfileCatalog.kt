package com.thomaskioko.tvmaniac.app.profile

import com.thomaskioko.tvmaniac.testing.integration.Endpoints
import com.thomaskioko.tvmaniac.testing.integration.HttpScenarios
import com.thomaskioko.tvmaniac.testing.integration.MockEngineHandler
import com.thomaskioko.tvmaniac.testing.integration.util.FixtureLoader
import io.ktor.client.engine.mock.respond
import org.json.JSONArray
import org.json.JSONObject

internal data class ProfileShow(val number: Int) {
    val tmdbId: Long = 900_000L + number
    val title: String = "Profile Show $number"
    val started: Boolean = number > 18
}

internal val profileShows: List<ProfileShow> = (1..30).map(::ProfileShow)

internal fun profileCatalog(): MockEngineHandler = MockEngineHandler().apply {
    HttpScenarios(this).apply {
        stubBrowseGraph()
        stubTraktUsersMeUnauthorized()
    }
    val search = Endpoints.PublicCatalog.Search
    val template = JSONArray(FixtureLoader.load(search.successFixture)).getJSONObject(0).toString()
    val results = JSONArray()
    for (show in profileShows) {
        val entry = JSONObject(template)
        val details = entry.getJSONObject("show")
        details.put("title", show.title)
        details.put("ids", JSONObject().put("tmdb", show.tmdbId).put("trakt", show.tmdbId).put("slug", "profile-show-${show.number}"))
        results.put(entry)
    }
    val body = results.toString()
    stub(path = search.path, host = search.host) { request ->
        val matches = request.url.parameters["query"].equals("Profile Show", ignoreCase = true)
        respond(if (matches) body else "[]", headers = jsonHeaders)
    }
}
