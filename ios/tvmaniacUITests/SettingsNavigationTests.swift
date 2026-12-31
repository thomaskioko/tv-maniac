import TvManiacTestTags
import XCTest

final class SettingsNavigationTests: XCTestCase {
    override func setUp() {
        super.setUp()
        continueAfterFailure = false
    }

    func test_Settings_WalksItsPagesAndOpensAgainAfterReturningToProfile() {
        let app = XCUIApplication.launchTvManiac(environment: ["TVMANIAC_WHATS_NEW": ""])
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
            app.element(SettingsTestTags.shared.INFO_WHATS_NEW_ROW_TEST_TAG).exists,
            "The about page showed What's New for a build without highlights."
        )
        app.leaveSettingsPage()

        app.buttons[SettingsTestTags.shared.BACK_BUTTON_TEST_TAG].tap()
        app.awaitScreen(ProfileTestTags.shared.SCREEN_TEST_TAG)

        settingsButton.tap()
        app.awaitScreen(SettingsTestTags.shared.SCREEN_TEST_TAG)
    }

    func test_Settings_OpensWhatsNewFromTheInfoPageAndClosesItBothWays() {
        let title = "Meet the cast"
        let sentence = "Tap a person to see their other shows."
        let lines = ["\(title) | \(sentence)"] + (2 ... 12).map { "Highlight \($0) | \(sentence)" }
        let app = XCUIApplication.launchTvManiac(
            environment: ["TVMANIAC_WHATS_NEW": lines.joined(separator: "\n")]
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

        app.openSettingsPage(SettingsTestTags.shared.INFO_WHATS_NEW_ROW_TEST_TAG)
        let screen = app.awaitScreen(WhatsNewTestTags.shared.SCREEN_TEST_TAG)
        XCTAssertTrue(
            screen.waitToStopMoving(timeout: UITestTimeouts.screen),
            "What's New never stopped moving."
        )
        XCTAssertEqual(screen.frame, app.windows.firstMatch.frame, "What's New does not cover the whole screen.")
        let highlight = app.element(WhatsNewTestTags.shared.highlight(index: 0))
        XCTAssertTrue(
            highlight.waitToAppear(timeout: UITestTimeouts.screen),
            "What's New never showed the highlight \"\(title)\"."
        )
        XCTAssertEqual(highlight.label, "\(title), \(sentence)")
        XCTAssertTrue(
            app.staticTexts["You can turn this off in Settings > Behavior."].exists,
            "What's New never said where to turn it off."
        )

        let continueButton = app.buttons[WhatsNewTestTags.shared.CONTINUE_BUTTON_TEST_TAG]
        let continueFrame = continueButton.frame
        let lastHighlight = app.element(WhatsNewTestTags.shared.highlight(index: Int32(lines.count - 1)))
        XCTAssertFalse(lastHighlight.isHittable, "Every highlight fits on the screen, so nothing is left to scroll to.")
        app.scrollUntilHittable(lastHighlight)
        XCTAssertTrue(continueButton.isHittable, "Continue left the screen when the highlights scrolled.")
        XCTAssertEqual(continueButton.frame, continueFrame, "Continue moved when the highlights scrolled.")

        continueButton.tap()
        XCTAssertTrue(
            screen.waitToDisappear(timeout: UITestTimeouts.screen),
            "Continue did not close What's New."
        )

        app.openSettingsPage(SettingsTestTags.shared.INFO_WHATS_NEW_ROW_TEST_TAG)
        app.awaitScreen(WhatsNewTestTags.shared.SCREEN_TEST_TAG)
        let closeButton = app.buttons[WhatsNewTestTags.shared.CLOSE_BUTTON_TEST_TAG]
        XCTAssertGreaterThanOrEqual(closeButton.frame.width, 44, "The close icon is too narrow to tap with ease.")
        XCTAssertGreaterThanOrEqual(closeButton.frame.height, 44, "The close icon is too low to tap with ease.")
        closeButton.tap()
        XCTAssertTrue(
            screen.waitToDisappear(timeout: UITestTimeouts.screen),
            "The close icon did not close What's New."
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
