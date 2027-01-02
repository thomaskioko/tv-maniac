package com.thomaskioko.tvmaniac.sectionbrowse.presenter

internal sealed interface SectionRowLoad {
    data object Loading : SectionRowLoad

    data object Loaded : SectionRowLoad

    data class Failed(val message: String) : SectionRowLoad
}
