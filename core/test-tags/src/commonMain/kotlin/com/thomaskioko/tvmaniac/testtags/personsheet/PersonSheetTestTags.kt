package com.thomaskioko.tvmaniac.testtags.personsheet

public object PersonSheetTestTags {
    public const val SHEET_TEST_TAG: String = "person_sheet"
    public const val CLOSE_BUTTON_TEST_TAG: String = "person_sheet_close_button"
    public const val PHOTO_TEST_TAG: String = "person_sheet_photo"
    public const val NAME_TEST_TAG: String = "person_sheet_name"
    public const val BIOGRAPHY_TEST_TAG: String = "person_sheet_biography"
    public const val OTHER_SHOWS_LIST_TEST_TAG: String = "person_sheet_other_shows"
    public const val SHOW_TAG_PREFIX: String = "person_sheet_show_"
    public fun show(showTmdbId: Long): String = "$SHOW_TAG_PREFIX$showTmdbId"
}
