package com.thomaskioko.tvmaniac.settings.presenter

import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.datastore.api.AppTheme
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

public enum class ThemeModel(public val theme: Theme) {
    SYSTEM(Theme.SYSTEM_THEME),
    LIGHT(Theme.LIGHT_THEME),
    DARK(Theme.DARK_THEME),
    TERMINAL(Theme.TERMINAL_THEME),
    AUTUMN(Theme.AUTUMN_THEME),
    AQUA(Theme.AQUA_THEME),
    AMBER(Theme.AMBER_THEME),
    SNOW(Theme.SNOW_THEME),
    CRIMSON(Theme.CRIMSON_THEME),
    ;

    public val displayNameKey: StringResourceKey
        get() = theme.displayNameKey
    public val displayOrder: Int
        get() = theme.displayOrder
    public val isPremium: Boolean
        get() = when (this) {
            SYSTEM, LIGHT, DARK -> false
            else -> true
        }

    public companion object {
        public val sortedByDisplayOrder: List<ThemeModel> = entries.sortedBy { it.displayOrder }
    }
}

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
public fun AppTheme.toTheme(): Theme = Theme.valueOf(name)

internal fun Theme.toAppTheme(): AppTheme = AppTheme.valueOf(name)

internal fun Theme.toThemeModel(): ThemeModel =
    ThemeModel.entries.first { it.theme == this }

internal fun ThemeModel.toTheme(): Theme = theme

internal fun ThemeModel.toAppTheme(): AppTheme = theme.toAppTheme()
