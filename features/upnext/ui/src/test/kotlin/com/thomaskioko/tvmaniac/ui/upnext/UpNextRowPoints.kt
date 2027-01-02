package com.thomaskioko.tvmaniac.ui.upnext

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.unit.dp

internal val POSTER_X = 40.dp
internal val POSTER_Y = 53.dp
internal val TITLE_X = 100.dp
internal val TITLE_Y = 24.dp

internal fun TouchInjectionScope.posterPoint() = Offset(POSTER_X.toPx(), POSTER_Y.toPx())

internal fun TouchInjectionScope.titlePoint() = Offset(TITLE_X.toPx(), TITLE_Y.toPx())
