package com.thomaskioko.tvmaniac.core.networkutil.api.model

import com.thomaskioko.tvmaniac.core.logger.ReportedFailure

public class AuthenticationException(
    override val message: String,
    override val isReported: Boolean = false,
) : Exception(message), ReportedFailure
