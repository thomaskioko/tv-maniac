package com.thomaskioko.tvmaniac.core.networkutil.api.model

public class ApiHttpException(
    public val code: Int,
    override val message: String,
    public val service: ApiService? = null,
) : Exception(message)

public class ApiSerializationException(
    override val message: String,
    public val service: ApiService? = null,
) : Exception(message)

public class ApiNetworkException(
    public val kind: ApiResponse.Error.NetworkFailure.Kind,
    override val message: String,
    override val cause: Throwable? = null,
    public val service: ApiService? = null,
) : Exception(message, cause)
