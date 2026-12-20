package com.thomaskioko.tvmaniac.myshows.presenter

import com.thomaskioko.tvmaniac.watchlistprefs.api.model.WatchlistSortOption
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class MyShowsSortOptionTest {

    @Test
    fun `should sort by newest added given the stored order is added descending`() {
        WatchlistSortOption.ADDED_DESC.toPresenter() shouldBe MyShowsSortOption.AddedDesc
    }

    @Test
    fun `should sort by oldest added given the stored order is added ascending`() {
        WatchlistSortOption.ADDED_ASC.toPresenter() shouldBe MyShowsSortOption.AddedAsc
    }

    @Test
    fun `should sort by newest release given the stored order is released descending`() {
        WatchlistSortOption.RELEASED_DESC.toPresenter() shouldBe MyShowsSortOption.ReleasedDesc
    }

    @Test
    fun `should sort by oldest release given the stored order is released ascending`() {
        WatchlistSortOption.RELEASED_ASC.toPresenter() shouldBe MyShowsSortOption.ReleasedAsc
    }

    @Test
    fun `should sort by title from A to Z given the stored order is title ascending`() {
        WatchlistSortOption.TITLE_ASC.toPresenter() shouldBe MyShowsSortOption.TitleAsc
    }

    @Test
    fun `should sort by title from Z to A given the stored order is title descending`() {
        WatchlistSortOption.TITLE_DESC.toPresenter() shouldBe MyShowsSortOption.TitleDesc
    }

    @Test
    fun `should return every sort order once given all stored orders`() {
        WatchlistSortOption.entries.map { it.toPresenter() } shouldBe MyShowsSortOption.entries
    }

    @Test
    fun `should store added descending given newest added is chosen`() {
        MyShowsSortOption.AddedDesc.toData() shouldBe WatchlistSortOption.ADDED_DESC
    }

    @Test
    fun `should store added ascending given oldest added is chosen`() {
        MyShowsSortOption.AddedAsc.toData() shouldBe WatchlistSortOption.ADDED_ASC
    }

    @Test
    fun `should store released descending given newest release is chosen`() {
        MyShowsSortOption.ReleasedDesc.toData() shouldBe WatchlistSortOption.RELEASED_DESC
    }

    @Test
    fun `should store released ascending given oldest release is chosen`() {
        MyShowsSortOption.ReleasedAsc.toData() shouldBe WatchlistSortOption.RELEASED_ASC
    }

    @Test
    fun `should store title ascending given title from A to Z is chosen`() {
        MyShowsSortOption.TitleAsc.toData() shouldBe WatchlistSortOption.TITLE_ASC
    }

    @Test
    fun `should store title descending given title from Z to A is chosen`() {
        MyShowsSortOption.TitleDesc.toData() shouldBe WatchlistSortOption.TITLE_DESC
    }

    @Test
    fun `should store every sort order once given all sort orders are chosen`() {
        MyShowsSortOption.entries.map { it.toData() } shouldBe WatchlistSortOption.entries
    }

    @Test
    fun `should default to newest added given no sort order is chosen`() {
        MyShowsState().sortOption shouldBe WatchlistSortOption.ADDED_DESC.toPresenter()
    }
}
