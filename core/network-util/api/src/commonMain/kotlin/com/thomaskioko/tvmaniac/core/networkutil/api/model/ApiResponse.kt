package com.thomaskioko.tvmaniac.core.networkutil.api.model

public sealed class ApiResponse<out T> {
    public data class Success<T>(val body: T, val pageCount: Int? = null) : ApiResponse<T>()
    public data object Unauthenticated : ApiResponse<Nothing>()

    public sealed class Error<E> : ApiResponse<E>() {
        public data class HttpError<E>(
            val code: Int,
            val errorBody: String?,
            val errorMessage: String?,
            val service: ApiService? = null,
        ) : Error<E>()

        public data class SerializationError(
            val message: String?,
            val errorMessage: String?,
            val service: ApiService? = null,
        ) : Error<Nothing>()

        public data class NetworkFailure(
            val kind: Kind,
            val cause: Throwable? = null,
            val service: ApiService? = null,
        ) : Error<Nothing>() {
            public enum class Kind { Timeout, Connectivity, Unknown }
        }

        public data class OfflineError(
            val errorMessage: String = "No internet connection",
            val service: ApiService? = null,
        ) : Error<Nothing>()
    }
}

public fun <T> ApiResponse<T>.getOrThrow(): T = when (this) {
    is ApiResponse.Success -> body
    is ApiResponse.Unauthenticated -> throw AuthenticationException("Not authenticated", isReported = true)
    is ApiResponse.Error -> throw toException()
}

public fun ApiResponse.Error<*>.toException(): Exception = when (this) {
    is ApiResponse.Error.HttpError -> ApiHttpException(code, service.prefix(httpMessage()), service)
    is ApiResponse.Error.SerializationError -> ApiSerializationException(service.prefix("Serialization error: $message"), service)
    is ApiResponse.Error.NetworkFailure -> ApiNetworkException(
        kind = kind,
        message = service.prefix(networkMessage()),
        service = service,
    )
    is ApiResponse.Error.OfflineError -> NoInternetException
}

private fun ApiResponse.Error.HttpError<*>.httpMessage(): String {
    val status = "HTTP $code"
    return if (errorMessage == null || errorMessage == status) status else "$status: $errorMessage"
}

private fun ApiResponse.Error.NetworkFailure.networkMessage(): String {
    val causeName = cause?.let { " (${it::class.simpleName})" }.orEmpty()
    return "Network failure: $kind$causeName"
}

private fun ApiService?.prefix(message: String): String = if (this == null) message else "$displayName $message"

public fun <T> ApiResponse<T>.getOrNull(): T? = when (this) {
    is ApiResponse.Success -> body
    is ApiResponse.Unauthenticated -> null
    is ApiResponse.Error -> null
}

/**
 * Transforms [ApiResponse.Success] body with [transform], leaving every non-success variant
 * unchanged. Lets adapters map a remote model onto a provider-neutral one without re-handling the
 * error and unauthenticated cases.
 */
public inline fun <T, R> ApiResponse<T>.map(transform: (T) -> R): ApiResponse<R> = when (this) {
    is ApiResponse.Success -> ApiResponse.Success(transform(body), pageCount)
    is ApiResponse.Unauthenticated -> this
    is ApiResponse.Error.HttpError -> ApiResponse.Error.HttpError(
        code = code,
        errorBody = errorBody,
        errorMessage = errorMessage,
        service = service,
    )
    is ApiResponse.Error.SerializationError -> this
    is ApiResponse.Error.NetworkFailure -> this
    is ApiResponse.Error.OfflineError -> this
}

public inline fun <T, R> ApiResponse<T>.flatMap(transform: (T) -> ApiResponse<R>): ApiResponse<R> = when (this) {
    is ApiResponse.Success -> transform(body)
    is ApiResponse.Unauthenticated -> this
    is ApiResponse.Error.HttpError -> ApiResponse.Error.HttpError(
        code = code,
        errorBody = errorBody,
        errorMessage = errorMessage,
        service = service,
    )
    is ApiResponse.Error.SerializationError -> this
    is ApiResponse.Error.NetworkFailure -> this
    is ApiResponse.Error.OfflineError -> this
}
