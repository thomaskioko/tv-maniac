package com.thomaskioko.tvmaniac.presentation.library

import com.thomaskioko.tvmaniac.datastore.api.ListStyle
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class LibraryListStyleTest {

    @Test
    fun `should show the grid layout given the grid style is stored`() {
        ListStyle.GRID.toPresenter() shouldBe LibraryListStyle.Grid
    }

    @Test
    fun `should show the list layout given the list style is stored`() {
        ListStyle.LIST.toPresenter() shouldBe LibraryListStyle.List
    }

    @Test
    fun `should show the compact layout given the compact style is stored`() {
        ListStyle.COMPACT.toPresenter() shouldBe LibraryListStyle.Compact
    }

    @Test
    fun `should show the detailed layout given the detailed style is stored`() {
        ListStyle.DETAILED.toPresenter() shouldBe LibraryListStyle.Detailed
    }

    @Test
    fun `should return every layout once given all stored styles`() {
        ListStyle.entries.map { it.toPresenter() } shouldBe LibraryListStyle.entries
    }

    @Test
    fun `should store the grid style given the grid layout is chosen`() {
        LibraryListStyle.Grid.toData() shouldBe ListStyle.GRID
    }

    @Test
    fun `should store the list style given the list layout is chosen`() {
        LibraryListStyle.List.toData() shouldBe ListStyle.LIST
    }

    @Test
    fun `should store the compact style given the compact layout is chosen`() {
        LibraryListStyle.Compact.toData() shouldBe ListStyle.COMPACT
    }

    @Test
    fun `should store the detailed style given the detailed layout is chosen`() {
        LibraryListStyle.Detailed.toData() shouldBe ListStyle.DETAILED
    }

    @Test
    fun `should return every stored style once given all layouts`() {
        LibraryListStyle.entries.map { it.toData() } shouldBe ListStyle.entries
    }

    @Test
    fun `should default to the grid layout given no style is chosen`() {
        LibraryState().listStyle shouldBe LibraryListStyle.Grid
    }
}
