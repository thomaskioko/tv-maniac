import TvManiacTestTags
import XCTest

final class SettingsNavigationTests: XCTestCase {
    override func setUp() {
        super.setUp()
        continueAfterFailure = false
    }

    func test_Settings_WalksItsPagesAndOpensAgainAfterReturningToProfile() {
        let app = XCUIApplication.launchTvManiac(environment: ["TVMANIAC_CHANGE_LOG": ""])
        app.openTab(.profile)

        let settingsButton = app.buttons[ProfileTestTags.shared.SETTINGS_BUTTON_TEST_TAG]
        XCTAssertTrue(
            settingsButton.waitToAppear(timeout: UITestTimeouts.screen),
            "Profile never showed its settings button."
        )
        settingsButton.tap()
        app.awaitScreen(SettingsTestTags.shared.SCREEN_TEST_TAG)

        app.openSettingsPage(SettingsTestTags.shared.GENERAL_APPEARANCE_ROW_TEST_TAG)
        XCTAssertTrue(
            app.element(SettingsTestTags.shared.imageQualityChip(name: "AUTO"))
                .waitToAppear(timeout: UITestTimeouts.screen),
            "The appearance page never showed the image quality choices."
        )
        app.leaveSettingsPage()

        app.openSettingsPage(SettingsTestTags.shared.GENERAL_BEHAVIOR_ROW_TEST_TAG)
        let quickRateToggle = app.switches[SettingsTestTags.shared.QUICK_RATE_TOGGLE_TEST_TAG]
        XCTAssertTrue(
            quickRateToggle.waitToAppear(timeout: UITestTimeouts.screen),
            "The behavior page never showed the quick rate toggle."
        )
        quickRateToggle.tap()

        let whatsNewToggle = app.switches[SettingsTestTags.shared.WHATS_NEW_TOGGLE_TEST_TAG]
        app.scrollUntilHittable(whatsNewToggle)
        XCTAssertEqual(whatsNewToggle.value as? String, "1", "Show What's New was not on for a new install.")
        whatsNewToggle.tap()
        XCTAssertTrue(
            whatsNewToggle.waitForValue("0", timeout: UITestTimeouts.screen),
            "Show What's New did not turn off."
        )
        app.leaveSettingsPage()

        app.openSettingsPage(SettingsTestTags.shared.GENERAL_BEHAVIOR_ROW_TEST_TAG)
        app.scrollUntilHittable(whatsNewToggle)
        XCTAssertTrue(
            whatsNewToggle.waitForValue("0", timeout: UITestTimeouts.screen),
            "Show What's New was on again after the behavior page opened again."
        )
        whatsNewToggle.tap()
        app.leaveSettingsPage()

        app.openSettingsPage(SettingsTestTags.shared.GENERAL_BEHAVIOR_ROW_TEST_TAG)
        app.scrollUntilHittable(whatsNewToggle)
        XCTAssertTrue(
            whatsNewToggle.waitForValue("1", timeout: UITestTimeouts.screen),
            "Show What's New did not stay on after it was switched on again."
        )
        app.leaveSettingsPage()

        app.openSettingsPage(SettingsTestTags.shared.ABOUT_INFO_ROW_TEST_TAG)
        XCTAssertTrue(
            app.element(SettingsTestTags.shared.INFO_VERSION_TEXT_TEST_TAG)
                .waitToAppear(timeout: UITestTimeouts.screen),
            "The about page never showed the version."
        )
        XCTAssertFalse(
            app.element(SettingsTestTags.shared.INFO_CHANGE_LOG_ROW_TEST_TAG).exists,
            "The about page showed the change log for a build without one."
        )
        app.leaveSettingsPage()

        app.buttons[SettingsTestTags.shared.BACK_BUTTON_TEST_TAG].tap()
        app.awaitScreen(ProfileTestTags.shared.SCREEN_TEST_TAG)

        settingsButton.tap()
        app.awaitScreen(SettingsTestTags.shared.SCREEN_TEST_TAG)
    }

    func test_Settings_OpensTheChangeLogFromTheInfoPageAndGoesBack() {
        let lines = [
            "# 0.2.0 | 2026-12-30",
            "New | Meet the cast | Tap a person to see their other shows.",
            "# 0.1.2 | 2026-11-14",
            "Fixed | Account switch | Switching accounts no longer gets stuck.",
        ]
        let app = XCUIApplication.launchTvManiac(
            environment: ["TVMANIAC_CHANGE_LOG": lines.joined(separator: "\n")]
        )
        app.openTab(.profile)

        let settingsButton = app.buttons[ProfileTestTags.shared.SETTINGS_BUTTON_TEST_TAG]
        XCTAssertTrue(
            settingsButton.waitToAppear(timeout: UITestTimeouts.screen),
            "Profile never showed its settings button."
        )
        settingsButton.tap()
        app.awaitScreen(SettingsTestTags.shared.SCREEN_TEST_TAG)
        app.openSettingsPage(SettingsTestTags.shared.ABOUT_INFO_ROW_TEST_TAG)

        app.openSettingsPage(SettingsTestTags.shared.INFO_CHANGE_LOG_ROW_TEST_TAG)
        let screen = app.awaitScreen(ChangeLogTestTags.shared.SCREEN_TEST_TAG)

        let latest = app.element(ChangeLogTestTags.shared.release(index: 0))
        XCTAssertTrue(latest.waitToAppear(timeout: UITestTimeouts.screen), "The change log never showed a version.")
        XCTAssertTrue(latest.label.hasPrefix("0.2.0, Latest, "), "The first version reads \(latest.label).")
        XCTAssertEqual(
            app.element(ChangeLogTestTags.shared.change(releaseIndex: 0, changeIndex: 0)).label,
            "New, Meet the cast, Tap a person to see their other shows."
        )
        let earlier = app.element(ChangeLogTestTags.shared.release(index: 1))
        XCTAssertTrue(earlier.label.hasPrefix("0.1.2, "), "The second version reads \(earlier.label).")
        XCTAssertEqual(
            app.element(ChangeLogTestTags.shared.change(releaseIndex: 1, changeIndex: 0)).label,
            "Fixed, Account switch, Switching accounts no longer gets stuck."
        )

        app.buttons[ChangeLogTestTags.shared.BACK_BUTTON_TEST_TAG].tap()
        XCTAssertTrue(
            screen.waitToDisappear(timeout: UITestTimeouts.screen),
            "Back did not close the change log."
        )
        XCTAssertTrue(
            app.element(SettingsTestTags.shared.INFO_VERSION_TEXT_TEST_TAG)
                .waitToAppear(timeout: UITestTimeouts.screen),
            "Back did not return to the about page."
        )

        app.openSettingsPage(SettingsTestTags.shared.INFO_CHANGE_LOG_ROW_TEST_TAG)
        app.awaitScreen(ChangeLogTestTags.shared.SCREEN_TEST_TAG)
        XCTAssertTrue(latest.waitToStopMoving(timeout: UITestTimeouts.screen), "The change log never stood still.")

        let origin = app.coordinate(withNormalizedOffset: .zero)
        let middle = app.frame.height / 2
        origin.withOffset(CGVector(dx: 1, dy: middle)).press(
            forDuration: 0.05,
            thenDragTo: origin.withOffset(CGVector(dx: app.frame.width * 0.9, dy: middle)),
            withVelocity: .slow,
            thenHoldForDuration: 0.3
        )
        XCTAssertTrue(
            latest.waitToDisappear(timeout: UITestTimeouts.screen),
            "Swiping from the leading edge did not close the change log."
        )
        XCTAssertTrue(
            app.element(SettingsTestTags.shared.INFO_VERSION_TEXT_TEST_TAG)
                .waitToAppear(timeout: UITestTimeouts.screen),
            "Swiping back did not return to the about page."
        )
    }

    func test_Settings_ShowsTheCompactCardsOnShowDetailsGivenCompactIsChosen() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        app.openTab(.profile)
        let settingsButton = app.buttons[ProfileTestTags.shared.SETTINGS_BUTTON_TEST_TAG]
        XCTAssertTrue(
            settingsButton.waitToAppear(timeout: UITestTimeouts.screen),
            "Profile never showed its settings button."
        )
        settingsButton.tap()
        app.awaitScreen(SettingsTestTags.shared.SCREEN_TEST_TAG)
        app.openSettingsPage(SettingsTestTags.shared.GENERAL_LAYOUT_ROW_TEST_TAG)
        app.openSettingsPage(SettingsTestTags.shared.EPISODE_CARD_STYLE_ROW_TEST_TAG)
        let compactChip = app.buttons[SettingsTestTags.shared.episodeCardStyleChip(name: "COMPACT")]
        XCTAssertTrue(
            compactChip.waitToAppear(timeout: UITestTimeouts.screen),
            "The row opened no episode cards page."
        )
        XCTAssertTrue(app.navigationBars["Episode cards"].exists, "The page has no title.")

        compactChip.tap()

        XCTAssertTrue(
            app.buttons.matching(identifier: compactChip.identifier)
                .matching(NSPredicate(format: "selected == true"))
                .firstMatch
                .waitToAppear(timeout: UITestTimeouts.screen),
            "The Compact chip was not selected."
        )
        app.leaveSettingsPage()
        app.leaveSettingsPage()
        app.leaveSettingsPage()
        app.openTab(.discover)
        app.tapAfterScrolling(app.element(DiscoverTestTags.shared.showCard(
            rowKey: DiscoverRow.trending.key,
            traktId: FixtureData.breakingBadId
        )))
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
        let card = app.element(ShowDetailsTestTags.shared.continueTrackingCard(
            episodeId: FixtureData.breakingBadSecondEpisodeId
        ))
        XCTAssertTrue(card.waitToAppear(timeout: UITestTimeouts.screen), "Show details has no continue tracking card.")
        XCTAssertEqual(card.frame.height, 120, accuracy: 1)
    }
}
