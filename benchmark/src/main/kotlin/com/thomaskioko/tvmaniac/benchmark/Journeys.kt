package com.thomaskioko.tvmaniac.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
import com.thomaskioko.tvmaniac.testtags.search.SearchTestTags
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import java.util.regex.Pattern

private const val WAIT_TIMEOUT_MS: Long = 30_000
private const val GESTURE_MARGIN_DIVISOR: Int = 5
private const val SCROLL_COUNT: Int = 3

internal fun MacrobenchmarkScope.waitForTag(tag: String, timeoutMs: Long = WAIT_TIMEOUT_MS) {
    check(device.wait(Until.hasObject(By.res(tag)), timeoutMs)) {
        "Tag '$tag' was not found within $timeoutMs ms"
    }
}

private fun MacrobenchmarkScope.waitForTagPrefix(prefix: String): UiObject2 {
    val pattern = Pattern.compile("${Pattern.quote(prefix)}.*")
    return checkNotNull(device.wait(Until.findObject(By.res(pattern)), WAIT_TIMEOUT_MS)) {
        "No tag starting with '$prefix' was found within $WAIT_TIMEOUT_MS ms"
    }
}

private fun MacrobenchmarkScope.waitForGone(tag: String) {
    check(device.wait(Until.gone(By.res(tag)), WAIT_TIMEOUT_MS)) {
        "Tag '$tag' was still shown after $WAIT_TIMEOUT_MS ms"
    }
}

private fun MacrobenchmarkScope.flingTag(tag: String) {
    repeat(SCROLL_COUNT) {
        val list = checkNotNull(device.findObject(By.res(tag))) {
            "Tag '$tag' was not found before scrolling"
        }
        list.setGestureMargin(device.displayWidth / GESTURE_MARGIN_DIVISOR)
        list.fling(Direction.DOWN)
        device.waitForIdle()
    }
}

internal fun MacrobenchmarkScope.startAndWaitForDiscover() {
    startActivityAndWait()
    waitForTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG)
}

internal fun MacrobenchmarkScope.scrollDiscover() {
    flingTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG)
}

internal fun MacrobenchmarkScope.openFirstShow() {
    waitForTagPrefix(DiscoverTestTags.SHOW_CARD_TAG_PREFIX).click()
    waitForTag(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
}

internal fun MacrobenchmarkScope.scrollShowDetails() {
    flingTag(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
}

internal fun MacrobenchmarkScope.goBackToDiscoverFromShowDetails() {
    goBackToDiscover(leavingTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
}

internal fun MacrobenchmarkScope.searchFor(query: String) {
    val searchButton = checkNotNull(
        device.wait(Until.findObject(By.res(DiscoverTestTags.SEARCH_BUTTON_TEST_TAG)), WAIT_TIMEOUT_MS),
    ) {
        "Tag '${DiscoverTestTags.SEARCH_BUTTON_TEST_TAG}' was not found within $WAIT_TIMEOUT_MS ms"
    }
    searchButton.click()
    val searchBar = checkNotNull(
        device.wait(Until.findObject(By.res(SearchTestTags.SEARCH_BAR_TEST_TAG)), WAIT_TIMEOUT_MS),
    ) {
        "Tag '${SearchTestTags.SEARCH_BAR_TEST_TAG}' was not found within $WAIT_TIMEOUT_MS ms"
    }
    searchBar.text = query
    waitForTagPrefix(SearchTestTags.RESULT_ITEM_TAG_PREFIX)
}

internal fun MacrobenchmarkScope.scrollSearchResults() {
    flingTag(SearchTestTags.SCREEN_TEST_TAG)
}

internal fun MacrobenchmarkScope.goBackToDiscoverFromSearch() {
    goBackToDiscover(leavingTag = SearchTestTags.SCREEN_TEST_TAG)
}

private fun MacrobenchmarkScope.goBackToDiscover(leavingTag: String) {
    device.pressBack()
    waitForGone(leavingTag)
    waitForTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG)
}
