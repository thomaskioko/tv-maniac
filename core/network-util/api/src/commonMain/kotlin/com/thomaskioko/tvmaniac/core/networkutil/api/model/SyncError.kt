package com.thomaskioko.tvmaniac.core.networkutil.api.model

import kotlinx.coroutines.TimeoutCancellationException

public sealed class SyncError {

    public abstract val message: String
    public abstract val service: ApiService?

    public sealed class Retryable : SyncError() {
        public data class RateLimited(
            override val message: String = "Too many requests. Please try again later.",
            override val service: ApiService? = null,
        ) : Retryable()

        public data class ServerError(
            val statusCode: Int,
            override val message: String = "Server error. Please try again later.",
            override val service: ApiService? = null,
        ) : Retryable()

        public data class NetworkError(
            override val message: String = "Network error. Please check your connection.",
            override val service: ApiService? = null,
        ) : Retryable()

        public data class Offline(
            override val message: String = "No internet connection",
            override val service: ApiService? = null,
        ) : Retryable()

        public data class Timeout(
            override val message: String = "Request timed out. Please try again.",
            override val service: ApiService? = null,
        ) : Retryable()
    }

    public sealed class Permanent : SyncError() {
        public data class AuthenticationFailed(
            override val message: String = "Authentication failed. Please sign in again.",
            override val service: ApiService? = null,
        ) : Permanent()

        public data class NotFound(
            override val message: String = "Endpoint not found (HTTP 404).",
            override val service: ApiService? = null,
        ) : Permanent()

        public data class InvalidData(
            override val message: String = "Failed to process data. Please try again.",
            override val service: ApiService? = null,
        ) : Permanent()

        public data class Forbidden(
            override val message: String = "Access forbidden.",
            override val service: ApiService? = null,
        ) : Permanent()

        public data class AccountLimitExceeded(
            override val message: String = "Trakt account limit reached. Upgrade your Trakt account to sync more shows.",
            override val service: ApiService? = null,
        ) : Permanent()
    }

    public data class Unknown(
        override val message: String = "Something went wrong. Please try again.",
        override val service: ApiService? = null,
    ) : SyncError()
}

public val SyncError.isRetryable: Boolean
    get() = this is SyncError.Retryable

public val SyncError.isPermanent: Boolean
    get() = this is SyncError.Permanent

public fun <T> ApiResponse.Error<T>.toSyncError(): SyncError {
    return when (this) {
        is ApiResponse.Error.HttpError -> classifyHttpError(code, errorMessage, service)
        is ApiResponse.Error.SerializationError -> SyncError.Permanent.InvalidData(
            message = message ?: "Failed to process data. Please try again.",
            service = service,
        )
        is ApiResponse.Error.NetworkFailure -> kind.toSyncError(service)
        is ApiResponse.Error.OfflineError -> SyncError.Retryable.Offline(errorMessage, service)
    }
}

public fun Throwable.toSyncError(): SyncError? = when (this) {
    is SyncException -> syncError
    is ApiHttpException -> classifyHttpError(code, message, service)
    is ApiSerializationException -> SyncError.Permanent.InvalidData(message, service)
    is ApiNetworkException -> kind.toSyncError(service)
    is AuthenticationException -> SyncError.Permanent.AuthenticationFailed(message)
    is NoInternetException -> SyncError.Retryable.Offline()
    is TimeoutCancellationException -> SyncError.Retryable.Timeout()
    else -> (cause as? SyncException)?.syncError
}

public fun classifyHttpError(code: Int, errorMessage: String?, service: ApiService? = null): SyncError {
    val message = errorMessage ?: "HTTP Error $code"
    return when (code) {
        401 -> SyncError.Permanent.AuthenticationFailed(message, service)
        403 -> SyncError.Permanent.Forbidden(message, service)
        404 -> SyncError.Permanent.NotFound(message, service)
        408 -> SyncError.Retryable.Timeout(message, service)
        420 -> SyncError.Permanent.AccountLimitExceeded(message, service)
        429 -> SyncError.Retryable.RateLimited(message, service)
        in 500..599 -> SyncError.Retryable.ServerError(statusCode = code, message = message, service = service)
        else -> SyncError.Unknown(message, service)
    }
}

private fun ApiResponse.Error.NetworkFailure.Kind.toSyncError(service: ApiService?): SyncError = when (this) {
    ApiResponse.Error.NetworkFailure.Kind.Timeout -> SyncError.Retryable.Timeout(service = service)
    ApiResponse.Error.NetworkFailure.Kind.Connectivity -> SyncError.Retryable.NetworkError(service = service)
    ApiResponse.Error.NetworkFailure.Kind.Unknown -> SyncError.Unknown(service = service)
}
