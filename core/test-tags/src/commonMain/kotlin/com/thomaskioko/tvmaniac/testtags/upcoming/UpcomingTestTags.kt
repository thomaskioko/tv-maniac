package com.thomaskioko.tvmaniac.testtags.upcoming

public object UpcomingTestTags {
    public const val SCREEN_TEST_TAG: String = "upcoming_screen"
    public const val LIST_TEST_TAG: String = "upcoming_list"
    public const val EMPTY_STATE_TEST_TAG: String = "upcoming_empty_state"
    public fun groupTitle(title: String): String = "upcoming_group_$title"
    public fun showRow(showId: Long): String = "upcoming_show_row_$showId"
}
