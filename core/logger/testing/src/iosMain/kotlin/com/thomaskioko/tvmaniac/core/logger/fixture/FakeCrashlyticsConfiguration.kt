package com.thomaskioko.tvmaniac.core.logger.fixture

import com.thomaskioko.tvmaniac.core.logger.CrashlyticsConfiguration

public class FakeCrashlyticsConfiguration(
    override val isConfigured: Boolean = true,
) : CrashlyticsConfiguration {

    private var collectionEnabled: Boolean? = null
    private var deleted: Boolean = false

    public val enabled: Boolean? get() = collectionEnabled
    public val unsentReportsDeleted: Boolean get() = deleted

    override fun setCollectionEnabled(enabled: Boolean) {
        collectionEnabled = enabled
    }

    override fun deleteUnsentReports() {
        deleted = true
    }
}
