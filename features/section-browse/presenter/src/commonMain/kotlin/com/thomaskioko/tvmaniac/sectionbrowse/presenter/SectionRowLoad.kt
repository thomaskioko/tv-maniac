package com.thomaskioko.tvmaniac.sectionbrowse.presenter

internal sealed interface SectionRowLoad {
    data object Loading : SectionRowLoad

    data class Loaded(val isEmpty: Boolean) : SectionRowLoad

    data class Failed(val message: String) : SectionRowLoad
}
