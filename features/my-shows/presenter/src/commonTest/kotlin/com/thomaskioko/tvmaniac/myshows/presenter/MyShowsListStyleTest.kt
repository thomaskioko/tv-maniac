package com.thomaskioko.tvmaniac.myshows.presenter

import com.thomaskioko.tvmaniac.datastore.api.ListStyle
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class MyShowsListStyleTest {

    @Test
    fun `should show the grid layout given the grid style is stored`() {
        ListStyle.GRID.toPresenter() shouldBe MyShowsListStyle.Grid
    }

    @Test
    fun `should show the list layout given the list style is stored`() {
        ListStyle.LIST.toPresenter() shouldBe MyShowsListStyle.List
    }

    @Test
    fun `should show the compact layout given the compact style is stored`() {
        ListStyle.COMPACT.toPresenter() shouldBe MyShowsListStyle.Compact
    }

    @Test
    fun `should show the detailed layout given the detailed style is stored`() {
        ListStyle.DETAILED.toPresenter() shouldBe MyShowsListStyle.Detailed
    }

    @Test
    fun `should return every layout once given all stored styles`() {
        ListStyle.entries.map { it.toPresenter() } shouldBe MyShowsListStyle.entries
    }

    @Test
    fun `should store the grid style given the grid layout is chosen`() {
        MyShowsListStyle.Grid.toData() shouldBe ListStyle.GRID
    }

    @Test
    fun `should store the list style given the list layout is chosen`() {
        MyShowsListStyle.List.toData() shouldBe ListStyle.LIST
    }

    @Test
    fun `should store the compact style given the compact layout is chosen`() {
        MyShowsListStyle.Compact.toData() shouldBe ListStyle.COMPACT
    }

    @Test
    fun `should store the detailed style given the detailed layout is chosen`() {
        MyShowsListStyle.Detailed.toData() shouldBe ListStyle.DETAILED
    }

    @Test
    fun `should store every style once given all layouts are chosen`() {
        MyShowsListStyle.entries.map { it.toData() } shouldBe ListStyle.entries
    }

    @Test
    fun `should default to the grid layout given no style is chosen`() {
        MyShowsState().listStyle shouldBe MyShowsListStyle.Grid
    }
}
