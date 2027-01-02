package com.thomaskioko.tvmaniac.sectionbrowse.presenter

public sealed interface SectionBrowseAction

public data class VisibleRowsChanged(val ids: List<String>) : SectionBrowseAction

public data class RowRetryClicked(val id: String) : SectionBrowseAction

public data class RowSeeAllClicked(val id: String) : SectionBrowseAction

public data class SectionShowClicked(val showId: Long) : SectionBrowseAction

public data object SectionBackClicked : SectionBrowseAction

public data object RefreshSection : SectionBrowseAction

public data object RetrySection : SectionBrowseAction

public data class SectionMessageShown(val id: Long) : SectionBrowseAction
