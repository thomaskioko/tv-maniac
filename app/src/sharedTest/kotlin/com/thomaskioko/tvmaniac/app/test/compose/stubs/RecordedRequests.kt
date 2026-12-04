package com.thomaskioko.tvmaniac.app.test.compose.stubs

import com.thomaskioko.tvmaniac.testing.integration.Endpoint
import com.thomaskioko.tvmaniac.testing.integration.MockEngineHandler
import com.thomaskioko.tvmaniac.testing.integration.util.FixtureLoader
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode

internal fun MockEngineHandler.stubRecorded(
    endpoint: Endpoint.Exact,
    sentRequests: MutableList<String>,
    fixturePath: String = endpoint.successFixture,
) {
    stub(method = endpoint.method, path = endpoint.path, host = endpoint.host) { request ->
        sentRequests += "${request.method.value} ${request.url.encodedPath}"
        respond(
            content = FixtureLoader.load(fixturePath),
            status = HttpStatusCode.OK,
            headers = jsonHeaders,
        )
    }
}
