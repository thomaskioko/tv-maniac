import TvManiacTestTags
import XCTest

final class ProgressTests: XCTestCase {
    override func setUp() {
        super.setUp()
        continueAfterFailure = false
    }

    func test_Progress_ScrollsTheEmptyUpNextStateWhenSignedOut() {
        let app = XCUIApplication.launchTvManiac()
        app.openTab(.progress)

        XCTAssertTrue(
            app.scrollViews[UpNextTestTags.shared.EMPTY_STATE_TEST_TAG].waitToAppear(timeout: UITestTimeouts.screen),
            "The empty Up Next state was not in a scroll view, so pulling it down cannot start a refresh."
        )
    }

    func test_Progress_ShowsEachPageWhenSignedOut() {
        let app = XCUIApplication.launchTvManiac()
        app.openTab(.progress)

        XCTAssertTrue(
            app.element(UpNextTestTags.shared.EMPTY_STATE_TEST_TAG).waitToAppear(timeout: UITestTimeouts.screen),
            "Up Next never showed its empty state for a signed out account."
        )
        XCTAssertEqual(
            app.tabBar.buttons.element(boundBy: TabIndex.progress.rawValue).label,
            "Up Next",
            "The bottom bar does not name the tab Up Next."
        )
        XCTAssertTrue(app.navigationBars.staticTexts["Up Next"].exists, "The title of the screen is not Up Next.")

        app.buttons[ProgressTestTags.shared.UPCOMING_TAB].tap()
        XCTAssertTrue(
            app.element(UpcomingTestTags.shared.EMPTY_STATE_TEST_TAG).waitToAppear(timeout: UITestTimeouts.screen),
            "Upcoming never showed its empty state with no tracked show."
        )

        app.buttons[ProgressTestTags.shared.CALENDAR_TAB].tap()
        app.awaitScreen(CalendarTestTags.shared.SCREEN_TEST_TAG)

        XCTAssertTrue(
            app.element(CalendarTestTags.shared.LOGGED_OUT_STATE_TEST_TAG)
                .waitToAppear(timeout: UITestTimeouts.screen),
            "The calendar never asked a signed out account to log in."
        )
    }

    func test_Progress_ListsTheNextEpisodeOfATrackedShowOnUpcomingAndOpensTheShow() throws {
        let app = XCUIApplication.launchShowDetails(scenario: StubScenario.upcomingEpisode)
        app.buttons["Track"].firstMatch.tap()
        XCTAssertTrue(
            app.buttons["Stop Tracking"].firstMatch.waitToAppear(timeout: UITestTimeouts.screen),
            "Show details never showed that the show is tracked."
        )
        app.element(ShowDetailsTestTags.shared.BACK_BUTTON_TEST_TAG).tap()
        app.openTab(.progress)
        app.buttons[ProgressTestTags.shared.UPCOMING_TAB].tap()

        let row = app.element(UpcomingTestTags.shared.showRow(showId: FixtureData.breakingBadId))
        XCTAssertTrue(row.waitToAppear(timeout: UITestTimeouts.screen), "Upcoming never listed the tracked show.")
        XCTAssertEqual(row.elementType, .button, "VoiceOver does not read the row as one button.")
        let airDay = try XCTUnwrap(Calendar.current.date(from: DateComponents(year: 2126, month: 4, day: 21)))
        let today = Calendar.current.startOfDay(for: Date())
        let daysLeft = try XCTUnwrap(Calendar.current.dateComponents([.day], from: today, to: airDay).day)
        XCTAssertEqual(row.label, "Breaking Bad, S02E02, Sun, Apr 21, \(daysLeft) days")
        for text in ["Breaking Bad", "S02E02 · Sun, Apr 21", "\(daysLeft)", "days"] {
            XCTAssertTrue(row.staticTexts[text].exists, "The row does not show \(text).")
        }
        let title = app.element(UpcomingTestTags.shared.groupTitle(title: "April 2126"))
        XCTAssertTrue(title.exists, "The show is not under its month.")
        XCTAssertTrue(try title.isHeading(), "VoiceOver does not read the month as a heading.")
        XCTAssertLessThan(title.frame.maxY, row.frame.minY, "The month is not above its show.")

        row.tap()

        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
        XCTAssertTrue(app.buttons["Stop Tracking"].firstMatch.waitToAppear(timeout: UITestTimeouts.screen))
    }

    func test_Progress_OpensTheEpisodeScreenFromThePosterOfAnUpNextRow() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.openTab(.progress)

        let row = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
        XCTAssertTrue(row.waitToAppear(timeout: UITestTimeouts.screen), "Up Next never listed the show.")
        XCTAssertTrue(
            app.activityIndicators.firstMatch.waitToDisappear(timeout: UITestTimeouts.launch),
            "The first sync never ended."
        )
        row.coordinate(withNormalizedOffset: CGVector(dx: 0.15, dy: 0.5)).tap()

        app.assertEpisodeScreen(title: FixtureData.secondEpisodeTitle)
    }

    func test_Progress_ReadsTheWholeRowAndOpensTheShowFromItsTitle() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.openTab(.progress)

        let row = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
        XCTAssertTrue(row.waitToAppear(timeout: UITestTimeouts.screen), "Up Next never listed the show.")
        for part in [FixtureData.breakingBadTitle, "S01E02", FixtureData.secondEpisodeTitle, "1 of 9 episodes watched"] {
            XCTAssertTrue(row.label.contains(part), "VoiceOver reads \(row.label), without \(part).")
        }
        XCTAssertEqual(app.element(UpNextTestTags.shared.watchedButton(showId: FixtureData.breakingBadId)).label, "Mark watched")
        XCTAssertTrue(
            app.activityIndicators.firstMatch.waitToDisappear(timeout: UITestTimeouts.launch),
            "The first sync never ended."
        )

        row.coordinate(withNormalizedOffset: CGVector(dx: 0.35, dy: 0.27)).tap()

        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
    }

    func test_Progress_ShowsTheNextEpisodeInTheSamePlaceUntilARefresh() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.openTab(.progress)

        let list = app.element(UpNextTestTags.shared.PAGE_LIST_TEST_TAG)
        XCTAssertTrue(list.waitToAppear(timeout: UITestTimeouts.launch), "Up Next never listed the shows.")
        XCTAssertTrue(
            app.activityIndicators.firstMatch.waitToDisappear(timeout: UITestTimeouts.launch),
            "The first sync never ended."
        )
        let marked = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.unstartedShowId))
        XCTAssertTrue(marked.waitForLabel(containing: "S01E01", timeout: UITestTimeouts.launch), "The show is not at episode 1.")
        let place = marked.frame.minY
        let cover = app.descendants(matching: .any).matching(NSPredicate(format: "label BEGINSWITH %@", "Watched S01E")).firstMatch
        app.element(UpNextTestTags.shared.watchedButton(showId: FixtureData.unstartedShowId)).tap()
        XCTAssertTrue(cover.waitToAppear(timeout: UITestTimeouts.screen), "The marked show never turned green.")

        XCTAssertTrue(
            marked.waitForLabel(containing: "S01E02", timeout: UITestTimeouts.launch),
            "The marked show never showed its next episode."
        )
        XCTAssertEqual(marked.frame.minY, place, accuracy: 1, "The marked show left its place.")

        let first = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
        app.pullToRefresh(in: list)

        let title = app.element(UpNextTestTags.shared.START_WATCHING_TITLE)
        XCTAssertTrue(title.waitToDisappear(timeout: UITestTimeouts.launch), "The refresh did not sort the list again.")
        XCTAssertTrue(marked.waitUntilHittable(timeout: UITestTimeouts.screen), "The marked show is not in the list.")
        XCTAssertLessThan(marked.frame.minY, first.frame.minY, "The marked show is not the first one.")
        XCTAssertTrue(marked.label.contains("S01E02"), "The marked show is at \(marked.label), not at episode 2.")
        XCTAssertFalse(cover.exists, "The marked show kept its old cover.")
    }

    func test_Progress_StaysWhereItIsWhenAnotherShowBecomesTheFirst() {
        let app = XCUIApplication.launchTvManiac(
            scenario: StubScenario.authenticatedTrakt,
            arguments: ["-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXXXL"]
        )
        app.openTab(.progress)
        XCTAssertTrue(
            app.activityIndicators.firstMatch.waitToDisappear(timeout: UITestTimeouts.launch),
            "The first sync never ended."
        )
        let button = app.element(UpNextTestTags.shared.watchedButton(showId: FixtureData.unstartedShowId))
        for _ in 0 ..< 5 where !(button.exists && button.isHittable) {
            app.swipeUp()
        }
        button.tap()
        let marked = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.unstartedShowId))
        XCTAssertTrue(marked.waitForLabel(containing: "S01E02", timeout: UITestTimeouts.launch), "The mark never ended.")

        app.openTab(.myShows)
        app.openTab(.progress)

        XCTAssertFalse(marked.waitUntilHittable(timeout: 3), "The list went to the top.")
        for _ in 0 ..< 5 where !(marked.exists && marked.isHittable) {
            app.swipeDown()
        }
        let second = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
        XCTAssertLessThan(marked.frame.minY, second.frame.minY, "The marked show is not the first one.")
    }

    func test_Progress_ListsAnUnstartedShowBelowStartWatching() throws {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.openTab(.progress)

        let started = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
        XCTAssertTrue(started.waitToAppear(timeout: UITestTimeouts.launch), "Up Next never listed the started show.")
        let unstarted = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.unstartedShowId))
        XCTAssertTrue(unstarted.waitToAppear(timeout: UITestTimeouts.launch), "Up Next never listed the unstarted show.")

        let title = app.element(UpNextTestTags.shared.START_WATCHING_TITLE)
        XCTAssertEqual(title.label, "Start Watching")
        XCTAssertTrue(try title.isHeading(), "The title of the unstarted shows is not a heading.")
        XCTAssertLessThan(started.frame.minY, title.frame.minY, "The started show is not above the title.")
        XCTAssertLessThan(title.frame.minY, unstarted.frame.minY, "The unstarted show is not below the title.")

        unstarted.press(forDuration: 1.2)
        XCTAssertTrue(
            app.buttons["Mark season watched"].waitToAppear(timeout: UITestTimeouts.screen),
            "Holding the unstarted row opened no menu."
        )
    }

    func test_Progress_CoversAMarkedRowInGreenAndThenShowsTheNextEpisode() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.openTab(.progress)

        let row = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
        XCTAssertTrue(row.waitToAppear(timeout: UITestTimeouts.screen), "Up Next never listed the show.")
        XCTAssertTrue(row.label.contains("E02"), "Up Next did not start at episode 2.")
        XCTAssertTrue(
            app.activityIndicators.firstMatch.waitForNonExistence(timeout: UITestTimeouts.launch),
            "The first sync never ended."
        )

        let watchedButton = app.element(UpNextTestTags.shared.watchedButton(showId: FixtureData.breakingBadId))
        XCTAssertTrue(watchedButton.waitUntilHittable(timeout: UITestTimeouts.screen), "The check button was not hittable.")
        watchedButton.doubleTap()

        let watchedRow = app.element(
            EpisodeActionsTestTags.shared.watchedRow(episodeId: FixtureData.breakingBadSecondEpisodeId)
        )
        XCTAssertTrue(watchedRow.pollForExistence(timeout: UITestTimeouts.screen), "The marked row never turned green.")
        XCTAssertTrue(
            row.waitForLabel(containing: "E03", timeout: UITestTimeouts.screen),
            "Two taps on the check button did not end at episode 3."
        )
    }

    func test_Progress_MarksTheSeasonFromTheRowMenuAfterAConfirmationWithTheCount() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.openTab(.progress)

        let row = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
        XCTAssertTrue(row.waitToAppear(timeout: UITestTimeouts.screen), "Up Next never listed the show.")
        row.press(forDuration: 1.2)

        let markSeason = app.buttons["Mark season watched"]
        XCTAssertTrue(markSeason.waitToAppear(timeout: UITestTimeouts.screen), "Holding the row opened no menu.")
        markSeason.tap()

        let message = app.element(EpisodeActionsTestTags.shared.CONFIRMATION_MESSAGE)
        XCTAssertTrue(message.waitToAppear(timeout: UITestTimeouts.screen), "No confirmation asked before the mark.")
        XCTAssertTrue(
            app.staticTexts["Mark 6 episodes as watched?"].waitToAppear(timeout: UITestTimeouts.screen),
            "The confirmation shows \(message.label), not the count of the unwatched episodes of season 1."
        )
    }
}
