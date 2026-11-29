package com.thomaskioko.tvmaniac.lists.api

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource

public class ListShowRejectedException(
    public val showCount: Int,
    public val provider: SyncProviderSource,
) : Exception("$provider did not add $showCount shows to the list")
