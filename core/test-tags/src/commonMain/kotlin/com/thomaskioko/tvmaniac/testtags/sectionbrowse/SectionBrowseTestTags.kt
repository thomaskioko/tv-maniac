package com.thomaskioko.tvmaniac.testtags.sectionbrowse

public object SectionBrowseTestTags {
    public const val SCREEN_TEST_TAG: String = "section_browse_screen"
    public const val LIST_TEST_TAG: String = "section_browse_list"
    public const val CHIPS_TEST_TAG: String = "section_browse_chips"
    public const val BACK_BUTTON_TEST_TAG: String = "section_browse_back"
    public const val PAGE_RETRY_TEST_TAG: String = "section_browse_retry"

    public fun chip(rowId: String): String = "section_browse_chip_$rowId"
    public fun row(rowId: String): String = "section_browse_row_$rowId"
    public fun rowRetry(rowId: String): String = "section_browse_row_retry_$rowId"
    public fun seeAll(rowId: String): String = "section_browse_see_all_$rowId"
    public fun showCard(rowId: String, showId: Long): String = "section_browse_show_${rowId}_$showId"
}
