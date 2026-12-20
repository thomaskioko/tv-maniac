package com.thomaskioko.tvmaniac.core.networkutil.api.extensions

import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiService
import com.thomaskioko.tvmaniac.core.networkutil.api.model.AuthenticationException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.HttpExceptions
import com.thomaskioko.tvmaniac.core.networkutil.api.model.NoInternetException
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.request
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import io.ktor.serialization.ContentConvertException
import io.ktor.util.AttributeKey
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlin.coroutines.cancellation.CancellationException

public val RequiresAuth: AttributeKey<Boolean> = AttributeKey("RequiresAuth")
public val IsAuthenticated: AttributeKey<() -> Boolean> = AttributeKey("IsAuthenticated")
public val Service: AttributeKey<ApiService> = AttributeKey("Service")

public suspend inline fun <reified T> HttpClient.safeRequest(
    block: HttpRequestBuilder.() -> Unit,
): ApiResponse<T> {
    val service = attributes.getOrNull(Service)
    return try {
        val response = request { block() }
        if (response.status.isSuccess()) {
            ApiResponse.Success(
                body = response.body(),
                pageCount = response.headers["X-Pagination-Page-Count"]?.toIntOrNull(),
            )
        } else {
            ApiResponse.Error.HttpError(
                code = response.status.value,
                errorBody = response.bodyAsText(),
                errorMessage = "HTTP ${response.status.value}",
                service = service,
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: NoInternetException) {
        ApiResponse.Error.OfflineError(errorMessage = e.message ?: "No internet connection", service = service)
    } catch (_: AuthenticationException) {
        ApiResponse.Unauthenticated
    } catch (exception: ClientRequestException) {
        val errorBody: String = exception.response.bodyAsText()
        ApiResponse.Error.HttpError(
            code = exception.response.status.value,
            errorBody = errorBody,
            errorMessage = "HTTP ${exception.response.status.value}",
            service = service,
        )
    } catch (exception: HttpExceptions) {
        ApiResponse.Error.HttpError(
            code = exception.response.status.value,
            errorBody = exception.response.bodyAsText(),
            errorMessage = exception.message,
            service = service,
        )
    } catch (e: ContentConvertException) {
        ApiResponse.Error.SerializationError(
            message = e.message,
            errorMessage = "Something went wrong",
            service = service,
        )
    } catch (e: SerializationException) {
        ApiResponse.Error.SerializationError(
            message = e.message,
            errorMessage = "Something went wrong",
            service = service,
        )
    } catch (e: Throwable) {
        ApiResponse.Error.NetworkFailure(
            kind = e.toNetworkFailureKind(),
            cause = e,
            service = service,
        )
    }
}

public fun Throwable.toNetworkFailureKind(): ApiResponse.Error.NetworkFailure.Kind = when (this) {
    is HttpRequestTimeoutException,
    is ConnectTimeoutException,
    is SocketTimeoutException,
    -> ApiResponse.Error.NetworkFailure.Kind.Timeout
    is IOException -> ApiResponse.Error.NetworkFailure.Kind.Connectivity
    else -> ApiResponse.Error.NetworkFailure.Kind.Unknown
}

public suspend inline fun <reified T> HttpClient.authSafeRequest(
    block: HttpRequestBuilder.() -> Unit,
): ApiResponse<T> {
    val isAuthenticated = attributes.getOrNull(IsAuthenticated)
        ?: return ApiResponse.Unauthenticated
    if (!isAuthenticated()) return ApiResponse.Unauthenticated
    return safeRequest {
        attributes.put(RequiresAuth, true)
        block()
    }
}
