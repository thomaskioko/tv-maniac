package com.thomaskioko.tvmaniac.core.networkutil.api.model

import com.thomaskioko.tvmaniac.core.logger.ReportedFailure

public class SyncException(
    public val syncError: SyncError,
) : Exception(syncError.message), ReportedFailure {
    override val isReported: Boolean get() = syncError.service != null
}
