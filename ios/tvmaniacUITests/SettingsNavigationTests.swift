import TvManiacTestTags
import XCTest

final class SettingsNavigationTests: XCTestCase {
    override func setUp() {
        super.setUp()
        continueAfterFailure = false
    }

    func test_Settings_WalksItsPagesAndOpensAgainAfterReturningToProfile() {
        let app = XCUIApplication.launchTvManiac()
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
        app.leaveSettingsPage()

        app.openSettingsPage(SettingsTestTags.shared.ABOUT_INFO_ROW_TEST_TAG)
        XCTAssertTrue(
            app.element(SettingsTestTags.shared.INFO_VERSION_TEXT_TEST_TAG)
                .waitToAppear(timeout: UITestTimeouts.screen),
            "The about page never showed the version."
        )
        app.leaveSettingsPage()

        app.buttons[SettingsTestTags.shared.BACK_BUTTON_TEST_TAG].tap()
        app.awaitScreen(ProfileTestTags.shared.SCREEN_TEST_TAG)

        settingsButton.tap()
        app.awaitScreen(SettingsTestTags.shared.SCREEN_TEST_TAG)
    }

    func test_Settings_OpensWhatsNewFromTheInfoPageAndClosesItBothWays() {
        let title = "Meet the cast"
        let app = XCUIApplication.launchTvManiac(
            environment: ["TVMANIAC_WHATS_NEW": "\(title) | Tap a person to see their other shows."]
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
        let highlight = app.element(WhatsNewTestTags.shared.highlight(index: 0))
        XCTAssertTrue(
            highlight.waitToAppear(timeout: UITestTimeouts.screen) && highlight.label.contains(title),
            "What's New never showed the highlight \"\(title)\"."
        )

        app.buttons[WhatsNewTestTags.shared.CONTINUE_BUTTON_TEST_TAG].tap()
        XCTAssertTrue(
            screen.waitToDisappear(timeout: UITestTimeouts.screen),
            "Continue did not close What's New."
        )

        app.openSettingsPage(SettingsTestTags.shared.INFO_WHATS_NEW_ROW_TEST_TAG)
        app.awaitScreen(WhatsNewTestTags.shared.SCREEN_TEST_TAG)
        app.buttons[WhatsNewTestTags.shared.CLOSE_BUTTON_TEST_TAG].tap()
        XCTAssertTrue(
            screen.waitToDisappear(timeout: UITestTimeouts.screen),
            "The close icon did not close What's New."
        )
    }
}
