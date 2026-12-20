package com.thomaskioko.tvmaniac.continuewatching.presenter

import com.thomaskioko.tvmaniac.datastore.api.ListStyle
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ContinueWatchingListStyleTest {

    @Test
    fun `should show the grid layout given the grid style is stored`() {
        ListStyle.GRID.toPresenter() shouldBe ContinueWatchingListStyle.Grid
    }

    @Test
    fun `should show the list layout given the list style is stored`() {
        ListStyle.LIST.toPresenter() shouldBe ContinueWatchingListStyle.List
    }

    @Test
    fun `should show the compact layout given the compact style is stored`() {
        ListStyle.COMPACT.toPresenter() shouldBe ContinueWatchingListStyle.Compact
    }

    @Test
    fun `should show the detailed layout given the detailed style is stored`() {
        ListStyle.DETAILED.toPresenter() shouldBe ContinueWatchingListStyle.Detailed
    }

    @Test
    fun `should return every layout once given all stored styles`() {
        ListStyle.entries.map { it.toPresenter() } shouldBe ContinueWatchingListStyle.entries
    }

    @Test
    fun `should default to the grid layout given no style is chosen`() {
        ContinueWatchingState().listStyle shouldBe ListStyle.GRID.toPresenter()
    }
}
