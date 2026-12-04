package com.thomaskioko.tvmaniac.core.networkutil.api.model

import io.ktor.client.plugins.ResponseException
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode

public class HttpExceptions(
    response: HttpResponse,
    failureReason: String?,
    cachedResponseText: String,
) : ResponseException(response, cachedResponseText) {
    override val message: String = "Status: ${HttpStatusCode.fromValue(response.status.value)}" + " Failure: $failureReason"
}
