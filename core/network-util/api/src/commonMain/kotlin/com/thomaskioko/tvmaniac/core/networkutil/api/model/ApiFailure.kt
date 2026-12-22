package com.thomaskioko.tvmaniac.core.networkutil.api.model

public data class ApiFailure(
    public val service: ApiService,
    public val method: String,
    public val endpointTemplate: String,
    public val status: Int?,
    public val kind: ApiFailureKind,
)

public enum class ApiFailureKind {
    Expected,
    Unexpected,
}

public fun ApiFailure.toLogMessage(): String =
    describe(outcome = status?.toString() ?: "failed")

internal fun ApiFailure.describe(outcome: String): String =
    "${service.displayName} $method $endpointTemplate $outcome"

internal fun httpStatusToKind(status: Int): ApiFailureKind = when (status) {
    401, 404, 408, 420, 429 -> ApiFailureKind.Expected
    else -> ApiFailureKind.Unexpected
}

internal fun String.toEndpointTemplate(): String {
    val segments = substringBefore('?').split('/').dropWhile(String::isNumber)
    return segments
        .mapIndexed { index, segment ->
            when {
                index > 0 && segments[index - 1] == USERS_SEGMENT && segment.isNotEmpty() -> USER_PLACEHOLDER
                segment.isNumber() -> "{id}"
                else -> segment
            }
        }
        .joinToString("/")
}

private fun String.isNumber(): Boolean = isNotEmpty() && all(Char::isDigit)

private const val USERS_SEGMENT = "users"
private const val USER_PLACEHOLDER = "{user}"
