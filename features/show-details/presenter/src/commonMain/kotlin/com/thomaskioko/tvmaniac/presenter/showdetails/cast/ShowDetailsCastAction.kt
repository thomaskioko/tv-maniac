package com.thomaskioko.tvmaniac.presenter.showdetails.cast

import com.thomaskioko.tvmaniac.presenter.showdetails.model.CastTab

public sealed interface ShowDetailsCastAction

public data class ShowDetailsCastTabSelected(val tab: CastTab) : ShowDetailsCastAction

public data object ShowDetailsCastListStyleToggled : ShowDetailsCastAction

public data object ShowDetailsCastSeeAllClicked : ShowDetailsCastAction

public data class ShowDetailsCastPersonClicked(val personId: Long) : ShowDetailsCastAction
