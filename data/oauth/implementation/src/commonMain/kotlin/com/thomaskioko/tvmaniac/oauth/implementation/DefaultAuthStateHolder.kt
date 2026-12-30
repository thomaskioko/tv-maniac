package com.thomaskioko.tvmaniac.oauth.implementation

import com.thomaskioko.tvmaniac.accountmanager.api.AccountAuthState
import com.thomaskioko.tvmaniac.accountmanager.api.AuthError
import com.thomaskioko.tvmaniac.accountmanager.api.AuthState
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.api.TokenRefreshResult
import com.thomaskioko.tvmaniac.core.base.coroutines.CoroutineCrashUtil
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.oauth.api.AuthStateHolder
import com.thomaskioko.tvmaniac.oauth.api.AuthStore
import com.thomaskioko.tvmaniac.oauth.api.RefreshTokenResult
import com.thomaskioko.tvmaniac.oauth.api.TokenRefreshAction
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestManagerRepository
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.concurrent.Volatile
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultAuthStateHolder(
    private val dispatchers: AppCoroutineDispatchers,
    private val authStore: AuthStore,
    private val dateTimeProvider: DateTimeProvider,
    private val datastoreRepository: DatastoreRepository,
    private val requestManagerRepository: RequestManagerRepository,
    private val logger: Logger,
) : AuthStateHolder {

    private class CachedLogin(val authState: AuthState, val expiry: Instant)

    private class ProviderState {
        val authState = MutableStateFlow<AuthState?>(null)
        val authError = MutableStateFlow<AuthError?>(null)
        val loginEvents = MutableSharedFlow<Unit>(replay = 1, extraBufferCapacity = 1)

        @Volatile
        var cachedLogin: CachedLogin? = null
        val refreshMutex = Mutex()
        val stateMutex = Mutex()
    }

    private val states: Map<SyncProviderSource, ProviderState> =
        SyncProviderSource.entries.associateWith { ProviderState() }
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io + CoroutineCrashUtil.handler)
    private val storedLoginsRead = CompletableDeferred<Unit>()

    init {
        scope.launch {
            supervisorScope {
                states.keys.forEach { provider ->
                    launch { readStoredLogin(provider) }.join()
                }
            }
            storedLoginsRead.complete(Unit)
        }
    }

    override fun state(provider: SyncProviderSource): Flow<AccountAuthState> =
        entry(provider).authState.map { state ->
            if (state?.isAuthorized == true) {
                AccountAuthState.LOGGED_IN
            } else {
                AccountAuthState.LOGGED_OUT
            }
        }

    override fun authState(provider: SyncProviderSource): Flow<AuthState?> = entry(provider).authState

    override fun authError(provider: SyncProviderSource): Flow<AuthError?> = entry(provider).authError

    override fun loginEvents(provider: SyncProviderSource): SharedFlow<Unit> = entry(provider).loginEvents.asSharedFlow()

    override fun isLoggedIn(provider: SyncProviderSource): Boolean = entry(provider).authState.value?.isAuthorized == true

    override suspend fun awaitStoredLogins() {
        storedLoginsRead.await()
    }

    override suspend fun getAuthState(provider: SyncProviderSource): AuthState? {
        val entry = entry(provider)
        val cached = entry.cachedLogin
        if (cached != null && dateTimeProvider.now() < cached.expiry) {
            return cached.authState
        }
        return entry.stateMutex.withLock {
            withContext(dispatchers.io) {
                authStore.get(provider)
            }?.also { cache(provider, it) }
        }
    }

    override suspend fun saveTokens(
        provider: SyncProviderSource,
        accessToken: String,
        refreshToken: String,
        expiresAtSeconds: Long,
    ) {
        requestManagerRepository.clearSyncRelatedRequests()

        val newAuthState = AuthState(
            accessToken = accessToken,
            refreshToken = refreshToken,
            isAuthorized = true,
            expiresAt = Instant.fromEpochSeconds(expiresAtSeconds),
        )

        updateAuthState(provider, newAuthState)
        entry(provider).authError.value = null

        entry(provider).loginEvents.tryEmit(Unit)
    }

    override suspend fun refreshTokens(provider: SyncProviderSource, action: TokenRefreshAction?): TokenRefreshResult {
        val entry = entry(provider)
        return entry.refreshMutex.withLock {
            val refresh = action ?: return@withLock TokenRefreshResult.NotLoggedIn
            val currentState = getAuthState(provider) ?: return@withLock TokenRefreshResult.NotLoggedIn

            val result = refresh.invoke(currentState)

            applyIfLoginUnchanged(provider = provider, refreshedLogin = currentState) {
                when (result) {
                    is RefreshTokenResult.Success -> {
                        entry.authError.value = null
                        write(provider = provider, authState = result.authState)
                        datastoreRepository.setLastTokenRefreshTimestamp(dateTimeProvider.nowMillis())
                        TokenRefreshResult.Success(result.authState)
                    }
                    is RefreshTokenResult.TokenExpired -> {
                        logger.warning(LOG_TAG, "Token expired/revoked - clearing auth state")
                        entry.authError.value = AuthError.TokenExpired
                        write(provider = provider, authState = AuthState.Empty)
                        TokenRefreshResult.TokenRevoked
                    }
                    is RefreshTokenResult.NetworkError -> {
                        logger.warning(LOG_TAG, "Network error during token refresh: ${result.message}")
                        entry.authError.value = AuthError.NetworkError
                        TokenRefreshResult.NetworkError(result.message)
                    }
                    is RefreshTokenResult.Failed -> {
                        logger.error(LOG_TAG, "Token refresh failed: ${result.message}")
                        entry.authError.value = AuthError.Unknown
                        TokenRefreshResult.Failed(result.message)
                    }
                }
            }
        }
    }

    override suspend fun logout(provider: SyncProviderSource) {
        updateAuthState(provider, AuthState.Empty)
    }

    override suspend fun setAuthError(provider: SyncProviderSource, error: AuthError?) {
        entry(provider).authError.value = error
    }

    private fun entry(provider: SyncProviderSource): ProviderState = states.getValue(provider)

    private suspend fun readStoredLogin(provider: SyncProviderSource) {
        entry(provider).stateMutex.withLock {
            authStore.get(provider)?.also { cache(provider, it) }
        }
    }

    private fun cache(provider: SyncProviderSource, authState: AuthState) {
        val entry = entry(provider)
        entry.cachedLogin = if (authState.isAuthorized) CachedLogin(authState, dateTimeProvider.now() + 1.hours) else null
        entry.authState.update { authState }
    }

    private suspend fun updateAuthState(provider: SyncProviderSource, authState: AuthState) {
        entry(provider).stateMutex.withLock { write(provider, authState) }
    }

    private suspend fun applyIfLoginUnchanged(
        provider: SyncProviderSource,
        refreshedLogin: AuthState,
        apply: suspend () -> TokenRefreshResult,
    ): TokenRefreshResult {
        val entry = entry(provider)
        return entry.stateMutex.withLock {
            val currentLogin = entry.cachedLogin?.authState
            when {
                currentLogin == null -> TokenRefreshResult.NotLoggedIn
                currentLogin.hasSameTokens(refreshedLogin) -> apply()
                else -> TokenRefreshResult.Success(currentLogin)
            }
        }
    }

    private fun AuthState.hasSameTokens(other: AuthState): Boolean =
        accessToken == other.accessToken && refreshToken == other.refreshToken

    private suspend fun write(provider: SyncProviderSource, authState: AuthState) {
        withContext(dispatchers.io) {
            if (authState.isAuthorized) {
                authStore.save(provider, authState)
            } else {
                authStore.clear(provider)
            }
        }
        cache(provider, authState)
    }

    private companion object {
        private const val LOG_TAG = "AuthStateHolder"
    }
}
