package com.thomaskioko.tvmaniac.core.networkutil.api.model

import com.thomaskioko.tvmaniac.core.logger.ReportedFailure

public object NoInternetException : Exception("No internet connection"), ReportedFailure {
    override val isReported: Boolean get() = true
}
