package com.thomaskioko.tvmaniac.presentation.upnext.model

import com.thomaskioko.tvmaniac.domain.continuewatching.model.UpNextSortOption

public enum class UpNextSortOrder {
    LAST_WATCHED,
    AIR_DATE,
}

internal fun UpNextSortOption.toUpNextSortOrder(): UpNextSortOrder = when (this) {
    UpNextSortOption.LAST_WATCHED -> UpNextSortOrder.LAST_WATCHED
    UpNextSortOption.AIR_DATE -> UpNextSortOrder.AIR_DATE
}

internal fun UpNextSortOrder.toUpNextSortOption(): UpNextSortOption = when (this) {
    UpNextSortOrder.LAST_WATCHED -> UpNextSortOption.LAST_WATCHED
    UpNextSortOrder.AIR_DATE -> UpNextSortOption.AIR_DATE
}
