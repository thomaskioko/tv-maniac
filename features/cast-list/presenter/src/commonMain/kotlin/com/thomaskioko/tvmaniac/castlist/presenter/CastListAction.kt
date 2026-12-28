package com.thomaskioko.tvmaniac.castlist.presenter

import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListTab

public sealed interface CastListAction {
    public data class QueryChanged(val text: String) : CastListAction
    public data class TabSelected(val tab: CastListTab) : CastListAction
    public data class PersonClicked(val id: Long) : CastListAction
    public data object Dismissed : CastListAction
}
