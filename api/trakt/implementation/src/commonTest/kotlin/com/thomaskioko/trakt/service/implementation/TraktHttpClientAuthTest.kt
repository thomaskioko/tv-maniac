package com.thomaskioko.trakt.service.implementation

import com.thomaskioko.trakt.service.implementation.api.DefaultTraktEpisodeRemoteDataSource
import com.thomaskioko.trakt.service.implementation.api.DefaultTraktListRemoteDataSource
import com.thomaskioko.trakt.service.implementation.sync.TraktEpisodeWatchesDataSource
import com.thomaskioko.tvmaniac.accountmanager.api.AccountAuthState
import com.thomaskioko.tvmaniac.accountmanager.api.AuthState
import com.thomaskioko.tvmaniac.accountmanager.api.TokenRefreshResult
import com.thomaskioko.tvmaniac.core.connectivity.testing.FakeInternetConnectionChecker
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.safeRequest
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeEntry
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsDao
import com.thomaskioko.tvmaniac.trakt.testing.FakeTraktSyncRemoteDataSource
import com.thomaskioko.tvmaniac.traktauth.testing.FakeTraktAuthRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.auth.authProvider
import io.ktor.client.plugins.auth.providers.BearerAuthProvider
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.http.path
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.time.Instant

class TraktHttpClientAuthTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun client(
        repository: FakeTraktAuthRepository,
        statuses: MutableList<HttpStatusCode>,
        authorizationHeaders: MutableList<String?> = mutableListOf(),
    ): HttpClient {
        val engine = MockEngine { request ->
            authorizationHeaders += request.headers[HttpHeaders.Authorization]
            respond(
                content = "{}",
                status = statuses.removeFirst(),
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        return traktHttpClient(
            traktClientId = "test-client-id",
            json = json,
            httpClientEngine = engine,
            kermitLogger = FakeLogger(),
            oAuthRepository = repository,
            internetConnectionChecker = FakeInternetConnectionChecker(),
        )
    }

    private fun authState(accessToken: String, refreshToken: String) = AuthState(
        accessToken = accessToken,
        refreshToken = refreshToken,
        isAuthorized = true,
    )

    @Test
    fun `should refresh tokens and retry given the first request is unauthorized`() = runTest {
        val repository = FakeTraktAuthRepository()
        repository.setAuthState(authState("stale-access", "stale-refresh"))
        repository.setRefreshOutcome(
            TokenRefreshResult.Success(authState("fresh-access", "fresh-refresh")),
        )
        val sentAuthorization = mutableListOf<String?>()
        val client = client(
            repository = repository,
            statuses = mutableListOf(HttpStatusCode.Unauthorized, HttpStatusCode.OK),
            authorizationHeaders = sentAuthorization,
        )

        val response = client.get("https://api.trakt.tv/users/me")

        response.status shouldBe HttpStatusCode.OK
        repository.refreshTokenCallCount() shouldBe 1
        sentAuthorization.first() shouldBe "Bearer stale-access"
        sentAuthorization.last() shouldBe "Bearer fresh-access"
    }

    @Test
    fun `should reuse the stored tokens given another caller already refreshed them`() = runTest {
        val repository = FakeTraktAuthRepository()
        repository.setAuthState(authState("stale-access", "stale-refresh"))
        repository.setRefreshOutcome(
            TokenRefreshResult.Success(authState("unused-access", "unused-refresh")),
        )
        val sentAuthorization = mutableListOf<String?>()
        val statuses = mutableListOf(HttpStatusCode.Unauthorized, HttpStatusCode.OK)
        val engine = MockEngine { request ->
            sentAuthorization += request.headers[HttpHeaders.Authorization]
            val status = statuses.removeFirst()
            if (status == HttpStatusCode.Unauthorized) {
                repository.setAuthState(authState("other-caller-access", "other-caller-refresh"))
            }
            respond(
                content = "{}",
                status = status,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = traktHttpClient(
            traktClientId = "test-client-id",
            json = json,
            httpClientEngine = engine,
            kermitLogger = FakeLogger(),
            oAuthRepository = repository,
            internetConnectionChecker = FakeInternetConnectionChecker(),
        )

        val response = client.get("https://api.trakt.tv/users/me")

        response.status shouldBe HttpStatusCode.OK
        repository.refreshTokenCallCount() shouldBe 0
        sentAuthorization.first() shouldBe "Bearer stale-access"
        sentAuthorization.last() shouldBe "Bearer other-caller-access"
    }

    @Test
    fun `should not retry given the refresh fails`() = runTest {
        val repository = FakeTraktAuthRepository()
        repository.setAuthState(authState("stale-access", "stale-refresh"))
        repository.setRefreshOutcome(TokenRefreshResult.NotLoggedIn)
        val client = client(
            repository = repository,
            statuses = mutableListOf(HttpStatusCode.Unauthorized),
        )

        val response = client.get("https://api.trakt.tv/users/me")

        response.status shouldBe HttpStatusCode.Unauthorized
        repository.refreshTokenCallCount() shouldBe 1
    }

    @Test
    fun `should return an error for the 401 given the refresh fails when a list is renamed`() = runTest {
        val repository = FakeTraktAuthRepository()
        repository.setState(AccountAuthState.LOGGED_IN)
        repository.setAuthState(authState("stale-access", "stale-refresh"))
        repository.setRefreshOutcome(TokenRefreshResult.NotLoggedIn)
        val dataSource = DefaultTraktListRemoteDataSource(
            httpClient = client(repository = repository, statuses = mutableListOf(HttpStatusCode.Unauthorized)),
        )

        val response = dataSource.updateList(userSlug = "me", listId = 7L, name = "Favourites")

        val error = response.shouldBeInstanceOf<ApiResponse.Error.HttpError<Unit>>()
        error.code shouldBe 401
        repository.refreshTokenCallCount() shouldBe 1
    }

    @Test
    fun `should throw an error that maps to a sign in failure given the refresh fails when episodes are uploaded`() = runTest {
        val repository = FakeTraktAuthRepository()
        repository.setState(AccountAuthState.LOGGED_IN)
        repository.setAuthState(authState("stale-access", "stale-refresh"))
        repository.setRefreshOutcome(TokenRefreshResult.NotLoggedIn)
        val followedShowsDao = FakeFollowedShowsDao()
        followedShowsDao.upsert(
            FollowedShowEntry(showId = 1396L, tmdbId = 1396L, traktId = 1388L, followedAt = Instant.parse("2026-04-01T00:00:00Z")),
        )
        val dataSource = TraktEpisodeWatchesDataSource(
            remoteDataSource = DefaultTraktEpisodeRemoteDataSource(
                httpClient = client(repository = repository, statuses = mutableListOf(HttpStatusCode.Unauthorized)),
            ),
            syncRemoteDataSource = FakeTraktSyncRemoteDataSource(),
            followedShowsDao = followedShowsDao,
        )
        val entry = WatchedEpisodeEntry(
            showId = 1396L,
            episodeId = null,
            seasonNumber = 1L,
            episodeNumber = 1L,
            watchedAt = Instant.parse("2026-04-25T20:00:00Z"),
            pendingAction = PendingAction.UPLOAD,
        )

        val failure = shouldThrow<Exception> { dataSource.addEpisodeEntries(listOf(entry)) }

        failure.toSyncError().shouldBeInstanceOf<SyncError.Permanent.AuthenticationFailed>()
    }

    @Test
    fun `should send the new access token given a different account signed in`() = runTest {
        val repository = FakeTraktAuthRepository()
        repository.setAuthState(authState("token-a", "refresh-a"))
        val sentAuthorization = mutableListOf<String?>()
        val client = client(
            repository = repository,
            statuses = mutableListOf(HttpStatusCode.OK, HttpStatusCode.OK),
            authorizationHeaders = sentAuthorization,
        )

        client.get("https://api.trakt.tv/users/me")
        repository.setAuthState(authState("token-b", "refresh-b"))
        client.get("https://api.trakt.tv/users/me")

        sentAuthorization shouldBe listOf("Bearer token-a", "Bearer token-b")
    }

    @Test
    fun `should send the request again with the new access token given a different account signed in during the request`() = runTest {
        val repository = FakeTraktAuthRepository()
        repository.setAuthState(authState("token-a", "refresh-a"))
        repository.setRefreshOutcome(
            TokenRefreshResult.Success(authState("unused-access", "unused-refresh")),
        )
        val sentAuthorization = mutableListOf<String?>()
        val engine = MockEngine { request ->
            val authorization = request.headers[HttpHeaders.Authorization]
            sentAuthorization += authorization
            if (authorization == "Bearer token-a") {
                repository.setAuthState(authState("token-b", "refresh-b"))
                respond(content = "{}", status = HttpStatusCode.Unauthorized)
            } else {
                respond(
                    content = "{}",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        }
        val client = traktHttpClient(
            traktClientId = "test-client-id",
            json = json,
            httpClientEngine = engine,
            kermitLogger = FakeLogger(),
            oAuthRepository = repository,
            internetConnectionChecker = FakeInternetConnectionChecker(),
        )

        val response = client.get("https://api.trakt.tv/users/me")

        response.status shouldBe HttpStatusCode.OK
        sentAuthorization shouldBe listOf("Bearer token-a", "Bearer token-b")
        repository.getAuthState()?.accessToken shouldBe "token-b"
    }

    @Test
    fun `should not send a POST request again given another account signed in during the request`() = runTest {
        val repository = FakeTraktAuthRepository()
        repository.setAuthState(authState("token-a", "refresh-a"))
        repository.setRefreshOutcome(
            TokenRefreshResult.Success(authState("unused-access", "unused-refresh")),
        )
        val sentAuthorization = mutableListOf<String?>()
        val engine = MockEngine { request ->
            sentAuthorization += request.headers[HttpHeaders.Authorization]
            repository.setAuthState(authState("token-b", "refresh-b"))
            respond(content = "{}", status = HttpStatusCode.Unauthorized)
        }
        val client = traktHttpClient(
            traktClientId = "test-client-id",
            json = json,
            httpClientEngine = engine,
            kermitLogger = FakeLogger(),
            oAuthRepository = repository,
            internetConnectionChecker = FakeInternetConnectionChecker(),
        )

        val response = client.post("https://api.trakt.tv/sync/history")

        response.status shouldBe HttpStatusCode.Unauthorized
        sentAuthorization shouldBe listOf("Bearer token-a")
        repository.getAuthState()?.accessToken shouldBe "token-b"
        repository.authError.first() shouldBe null
    }

    @Test
    fun `should give a POST request no tokens given another account signed in before its 401`() = runTest {
        val repository = FakeTraktAuthRepository()
        repository.setAuthState(authState("token-a", "refresh-a"))
        repository.setRefreshOutcome(
            TokenRefreshResult.Success(authState("unused-access", "unused-refresh")),
        )
        val engine = MockEngine {
            repository.setAuthState(authState("token-b", "refresh-b"))
            respond(content = "{}", status = HttpStatusCode.Unauthorized)
        }
        val client = traktHttpClient(
            traktClientId = "test-client-id",
            json = json,
            httpClientEngine = engine,
            kermitLogger = FakeLogger(),
            oAuthRepository = repository,
            internetConnectionChecker = FakeInternetConnectionChecker(),
        )

        val response = client.post("https://api.trakt.tv/sync/history")
        val refreshed = requireNotNull(client.authProvider<BearerAuthProvider>()).refreshToken(response)

        refreshed shouldBe false
        repository.getAuthState()?.accessToken shouldBe "token-b"
    }

    @Test
    fun `should not send a POST request again given a GET request was sent again with a new token before its 401`() = runTest {
        val repository = FakeTraktAuthRepository()
        repository.setAuthState(authState("token-a", "refresh-a"))
        repository.setRefreshOutcome(
            TokenRefreshResult.Success(authState("unused-access", "unused-refresh")),
        )
        val postAuthorizations = mutableListOf<String?>()
        val getAuthorizations = mutableListOf<String?>()
        val postSent = CompletableDeferred<Unit>()
        val getFinished = CompletableDeferred<Unit>()
        val engine = MockEngine { request ->
            val authorization = request.headers[HttpHeaders.Authorization]
            if (request.method == HttpMethod.Post) {
                postAuthorizations += authorization
                postSent.complete(Unit)
                getFinished.await()
                respond(content = "{}", status = HttpStatusCode.Unauthorized)
            } else {
                getAuthorizations += authorization
                if (authorization == "Bearer token-a") {
                    postSent.await()
                    repository.setAuthState(authState("token-b", "refresh-b"))
                    respond(content = "{}", status = HttpStatusCode.Unauthorized)
                } else {
                    respond(
                        content = "{}",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            }
        }
        val client = traktHttpClient(
            traktClientId = "test-client-id",
            json = json,
            httpClientEngine = engine,
            kermitLogger = FakeLogger(),
            oAuthRepository = repository,
            internetConnectionChecker = FakeInternetConnectionChecker(),
        )

        val write = async { client.post("https://api.trakt.tv/sync/history") }
        val read = async { client.get("https://api.trakt.tv/users/me") }
        read.await().status shouldBe HttpStatusCode.OK
        getFinished.complete(Unit)
        val writeResponse = write.await()

        writeResponse.status shouldBe HttpStatusCode.Unauthorized
        postAuthorizations shouldBe listOf("Bearer token-a")
        getAuthorizations shouldBe listOf("Bearer token-a", "Bearer token-b")
        repository.getAuthState()?.accessToken shouldBe "token-b"
        repository.authError.first() shouldBe null
    }

    @Test
    fun `should send a POST request again with the refreshed token given its token is still the signed in one`() = runTest {
        val repository = FakeTraktAuthRepository()
        repository.setAuthState(authState("token-a", "refresh-a"))
        repository.setRefreshOutcome(
            TokenRefreshResult.Success(authState("token-c", "refresh-c")),
        )
        val sentAuthorization = mutableListOf<String?>()
        val client = client(
            repository = repository,
            statuses = mutableListOf(HttpStatusCode.Unauthorized, HttpStatusCode.OK),
            authorizationHeaders = sentAuthorization,
        )

        val response = client.post("https://api.trakt.tv/sync/history")

        response.status shouldBe HttpStatusCode.OK
        sentAuthorization shouldBe listOf("Bearer token-a", "Bearer token-c")
        repository.getAuthState()?.accessToken shouldBe "token-c"
    }

    @Test
    fun `should give an error message without the username given a not found answer`() = runTest {
        val repository = FakeTraktAuthRepository()
        repository.setAuthState(authState("token-a", "refresh-a"))
        val client = client(
            repository = repository,
            statuses = mutableListOf(HttpStatusCode.NotFound),
        )

        val response: ApiResponse<String> = client.safeRequest {
            url {
                host = "api.trakt.tv"
                path("users", "jane-doe", "watched", "shows")
            }
            method = HttpMethod.Get
        }

        val message = response.shouldBeInstanceOf<ApiResponse.Error.HttpError<String>>().errorMessage.orEmpty()
        message shouldBe "Status: 404 Not Found Failure: Endpoint not found."
        message shouldNotContain "jane-doe"
        message shouldNotContain "api.trakt.tv"
    }
}
