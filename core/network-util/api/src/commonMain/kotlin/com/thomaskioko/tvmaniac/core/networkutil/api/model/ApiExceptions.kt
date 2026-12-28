package com.thomaskioko.tvmaniac.core.networkutil.api.model

import com.thomaskioko.tvmaniac.core.logger.ReportedFailure

public open class ApiHttpException(
    public val code: Int,
    override val message: String,
    public val service: ApiService? = null,
) : Exception(message), ReportedFailure {
    override val isReported: Boolean get() = service != null
}

public class ApiClientErrorException(code: Int, message: String) : ApiHttpException(code, message)

public class ApiServerErrorException(code: Int, message: String) : ApiHttpException(code, message)

public class ApiSerializationException(
    override val message: String,
    public val service: ApiService? = null,
) : Exception(message), ReportedFailure {
    override val isReported: Boolean get() = service != null
}

public open class ApiNetworkException(
    public val kind: ApiResponse.Error.NetworkFailure.Kind,
    override val message: String,
    public val service: ApiService? = null,
) : Exception(message), ReportedFailure {
    override val isReported: Boolean get() = service != null
}

public class ApiUnknownFailureException(message: String) :
    ApiNetworkException(ApiResponse.Error.NetworkFailure.Kind.Unknown, message)
