package com.thomaskioko.tvmaniac.core.networkutil.api.model

import com.thomaskioko.tvmaniac.core.logger.ReportedFailure

public class AuthenticationException(
    override val message: String,
) : Exception(message), ReportedFailure {
    override val isReported: Boolean get() = true
}
