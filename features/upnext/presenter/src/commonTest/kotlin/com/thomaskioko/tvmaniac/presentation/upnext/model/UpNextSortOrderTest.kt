package com.thomaskioko.tvmaniac.presentation.upnext.model

import com.thomaskioko.tvmaniac.domain.continuewatching.model.UpNextSortOption
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextState
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlin.test.Test

internal class UpNextSortOrderTest {

    private val sortOptionToSortOrder = listOf(
        UpNextSortOption.LAST_WATCHED to UpNextSortOrder.LAST_WATCHED,
        UpNextSortOption.AIR_DATE to UpNextSortOrder.AIR_DATE,
    )

    @Test
    fun `should map each sort option to its sort order given every sort option`() {
        sortOptionToSortOrder.map { (sortOption, _) -> sortOption } shouldContainExactlyInAnyOrder UpNextSortOption.entries

        sortOptionToSortOrder.forEach { (sortOption, sortOrder) ->
            sortOption.toUpNextSortOrder() shouldBe sortOrder
        }
    }

    @Test
    fun `should map each sort order to its sort option given every sort order`() {
        sortOptionToSortOrder.map { (_, sortOrder) -> sortOrder } shouldContainExactlyInAnyOrder UpNextSortOrder.entries

        sortOptionToSortOrder.forEach { (sortOption, sortOrder) ->
            sortOrder.toUpNextSortOption() shouldBe sortOption
        }
    }

    @Test
    fun `should default to the sort order of last watched given a new state`() {
        UpNextState().sortOption shouldBe UpNextSortOption.LAST_WATCHED.toUpNextSortOrder()
    }
}
