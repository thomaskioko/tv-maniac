package com.thomaskioko.tvmaniac.core.networkutil.api.extensions

import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiClientErrorException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiFailure
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiFailureKind
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiHttpException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiNetworkException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse.Error.NetworkFailure.Kind
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiSerializationException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiServerErrorException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiService
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiUnknownFailureException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.AuthenticationException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.NoInternetException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.describe
import com.thomaskioko.tvmaniac.core.networkutil.api.model.httpStatusToKind
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toEndpointTemplate
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toLogMessage
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.HttpRequestPipeline
import io.ktor.client.statement.HttpResponseContainer
import io.ktor.client.statement.HttpResponsePipeline
import io.ktor.http.HttpMethod
import io.ktor.http.content.NullBody
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import io.ktor.serialization.ContentConvertException
import io.ktor.util.reflect.instanceOf
import kotlinx.serialization.SerializationException
import kotlin.coroutines.cancellation.CancellationException

public class ApiErrorReportingPluginConfig {
    public lateinit var service: ApiService
    public var onFailure: (failure: ApiFailure, throwable: Throwable) -> Unit = { _, _ -> }
}

public val ApiErrorReportingPlugin: ClientPlugin<ApiErrorReportingPluginConfig> = createClientPlugin(
    "ApiErrorReportingPlugin",
    ::ApiErrorReportingPluginConfig,
) {
    val service = pluginConfig.service
    val onFailure = pluginConfig.onFailure

    client.requestPipeline.intercept(HttpRequestPipeline.Before) {
        try {
            proceed()
        } catch (e: Throwable) {
            if (e.stopsRequest()) {
                onFailure(service.toApiFailure(context.method, context.url.encodedPath, status = null, kind = ApiFailureKind.Expected), e)
            }
            throw e
        }
    }

    on(Send) { request ->
        val call = try {
            proceed(request)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (!e.stopsRequest()) {
                val status = (e as? ResponseException)?.response?.status?.value
                val failure = service.toApiFailure(request.method, request.url.encodedPath, status, e.toApiFailureKind(status))
                onFailure(failure, failure.toReport(e))
            }
            throw e
        }

        val status = call.response.status
        if (!status.isSuccess()) {
            val failure = service.toApiFailure(request.method, request.url.encodedPath, status.value, httpStatusToKind(status.value))
            onFailure(failure, failure.toHttpException(status.value))
        }
        call
    }

    client.responsePipeline.intercept(HttpResponsePipeline.Receive) {
        val alreadyReported = !context.response.status.isSuccess()
        val report: (Throwable) -> Unit = { cause ->
            if (!alreadyReported) {
                val request = context.request
                val kind = cause.toApiFailureKind(status = null)
                val status = context.response.status.value
                val failure = service.toApiFailure(request.method, request.url.encodedPath, status, kind)
                onFailure(failure, failure.toReport(cause))
            }
        }
        val received = try {
            proceed()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            report(e)
            throw e
        }
        if (!received.hasExpectedType()) {
            report(NoTransformationFoundException(context.response, received.response::class, received.expectedType.type))
        }
    }
}

private fun ApiService.toApiFailure(method: HttpMethod, path: String, status: Int?, kind: ApiFailureKind): ApiFailure =
    ApiFailure(
        service = this,
        method = method.value,
        endpointTemplate = path.removePrefix("/").toEndpointTemplate(),
        status = status,
        kind = kind,
    )

private fun Throwable.stopsRequest(): Boolean = this is NoInternetException || this is AuthenticationException

private fun Throwable.toApiFailureKind(status: Int?): ApiFailureKind = when {
    status != null -> httpStatusToKind(status)
    isUnreadableBody() || toNetworkFailureKind() == Kind.Unknown -> ApiFailureKind.Unexpected
    else -> ApiFailureKind.Expected
}

private fun ApiFailure.toReport(cause: Throwable): Throwable {
    val outcome = listOfNotNull(status, cause::class.simpleName).joinToString(separator = " ")
    return when {
        cause is ResponseException && status != null -> toHttpException(status)
        cause.isUnreadableBody() -> ApiSerializationException(describe(outcome))
        else -> when (val kind = cause.toNetworkFailureKind()) {
            Kind.Unknown -> ApiUnknownFailureException(describe(outcome))
            Kind.Timeout, Kind.Connectivity -> ApiNetworkException(kind, describe(outcome))
        }
    }
}

private fun ApiFailure.toHttpException(status: Int): ApiHttpException =
    if (status >= 500) ApiServerErrorException(status, toLogMessage()) else ApiClientErrorException(status, toLogMessage())

private fun Throwable.isUnreadableBody(): Boolean =
    this is ContentConvertException || this is SerializationException || this is NoTransformationFoundException

private fun HttpResponseContainer.hasExpectedType(): Boolean =
    response == NullBody || response.instanceOf(expectedType.type)
