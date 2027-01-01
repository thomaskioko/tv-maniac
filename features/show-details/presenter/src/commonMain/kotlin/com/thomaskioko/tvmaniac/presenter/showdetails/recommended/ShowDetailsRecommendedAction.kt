package com.thomaskioko.tvmaniac.presenter.showdetails.recommended

public sealed interface ShowDetailsRecommendedAction

public data class ShowDetailsRecommendedShowClicked(val showId: Long) : ShowDetailsRecommendedAction
