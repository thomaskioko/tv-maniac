package com.thomaskioko.tvmaniac.discover.ui.component

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

@Composable
internal fun KeepRowAtStart(rowState: LazyListState, firstCardKey: Any?) {
    DisposableEffect(firstCardKey) {
        if (rowState.firstVisibleItemIndex == 0 && rowState.firstVisibleItemScrollOffset == 0) {
            rowState.requestScrollToItem(0)
        }
        onDispose {}
    }
}
