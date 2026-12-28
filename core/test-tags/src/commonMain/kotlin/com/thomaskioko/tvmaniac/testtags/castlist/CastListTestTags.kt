package com.thomaskioko.tvmaniac.testtags.castlist

public object CastListTestTags {
    public const val SHEET_TEST_TAG: String = "cast_list_sheet"
    public const val CLOSE_BUTTON_TEST_TAG: String = "cast_list_close_button"
    public const val CAST_TAB_CHIP_TEST_TAG: String = "cast_list_cast_tab_chip"
    public const val CREW_TAB_CHIP_TEST_TAG: String = "cast_list_crew_tab_chip"
    public const val SEARCH_FIELD_TEST_TAG: String = "cast_list_search_field"
    public const val LIST_TEST_TAG: String = "cast_list_rows"
    public const val EMPTY_LABEL_TEST_TAG: String = "cast_list_empty_label"
    public const val ROW_TAG_PREFIX: String = "cast_list_row_"
    public fun row(personId: Long): String = "$ROW_TAG_PREFIX$personId"
}
