import TvManiacTestTags
import XCTest

final class WhatsNewTests: XCTestCase {
    private let seen = "Meet the cast | Tap a person to see their other shows."
    private let new = "Episode shortcuts | Hold an episode to see what you can do."

    override func setUp() {
        super.setUp()
        continueAfterFailure = false
    }

    func test_WhatsNew_OpensOnceAfterEachUpdateAndClosesBothWays() {
        let app = XCUIApplication.launchTvManiac(environment: ["TVMANIAC_WHATS_NEW": seen])
        assertWhatsNewStaysClosed(app, "What's New opened for a new install.")

        relaunch(app, highlights: [seen, new])
        let screen = app.awaitScreen(WhatsNewTestTags.shared.SCREEN_TEST_TAG, timeout: UITestTimeouts.launch)
        XCTAssertTrue(
            screen.waitToStopMoving(timeout: UITestTimeouts.screen),
            "What's New never stopped moving."
        )
        XCTAssertEqual(screen.frame, app.windows.firstMatch.frame, "What's New does not cover the whole screen.")
        let highlight = app.element(WhatsNewTestTags.shared.highlight(index: 0))
        XCTAssertTrue(
            highlight.waitToAppear(timeout: UITestTimeouts.screen),
            "What's New never showed the new highlight."
        )
        XCTAssertEqual(highlight.label, "Episode shortcuts, Hold an episode to see what you can do.")
        XCTAssertFalse(
            app.element(WhatsNewTestTags.shared.highlight(index: 1)).exists,
            "What's New showed a highlight that the viewer already had."
        )
        XCTAssertTrue(
            app.staticTexts["You can turn this off in Settings > Behavior."].exists,
            "What's New never said where to turn it off."
        )
        app.buttons[WhatsNewTestTags.shared.CONTINUE_BUTTON_TEST_TAG].tap()
        XCTAssertTrue(
            screen.waitToDisappear(timeout: UITestTimeouts.screen),
            "Continue did not close What's New."
        )
        assertWhatsNewStaysClosed(app, "What's New opened again after Continue.")

        relaunch(app, highlights: [seen, new])
        assertWhatsNewStaysClosed(app, "What's New opened again at the next start.")

        let sentence = String(repeating: "Tap a person to see their other shows. ", count: 10)
        let longLines = (1 ... 4).map { "Highlight \($0) | \(sentence)" }
        relaunch(app, highlights: [seen, new] + longLines)
        app.awaitScreen(WhatsNewTestTags.shared.SCREEN_TEST_TAG, timeout: UITestTimeouts.launch)
        XCTAssertTrue(
            screen.waitToStopMoving(timeout: UITestTimeouts.screen),
            "What's New never stopped moving."
        )
        let continueButton = app.buttons[WhatsNewTestTags.shared.CONTINUE_BUTTON_TEST_TAG]
        let continueFrame = continueButton.frame
        let lastHighlight = app.element(WhatsNewTestTags.shared.highlight(index: Int32(longLines.count - 1)))
        XCTAssertFalse(lastHighlight.isHittable, "Every highlight fits on the screen, so nothing is left to scroll to.")
        app.scrollUntilHittable(lastHighlight)
        XCTAssertTrue(continueButton.isHittable, "Continue left the screen when the highlights scrolled.")
        XCTAssertEqual(continueButton.frame, continueFrame, "Continue moved when the highlights scrolled.")

        let closeButton = app.buttons[WhatsNewTestTags.shared.CLOSE_BUTTON_TEST_TAG]
        XCTAssertGreaterThanOrEqual(closeButton.frame.width, 44, "The close icon is too narrow to tap with ease.")
        XCTAssertGreaterThanOrEqual(closeButton.frame.height, 44, "The close icon is too low to tap with ease.")
        closeButton.tap()
        XCTAssertTrue(
            screen.waitToDisappear(timeout: UITestTimeouts.screen),
            "The close icon did not close What's New."
        )
    }

    private func relaunch(_ app: XCUIApplication, highlights: [String]) {
        app.terminate()
        app.launchEnvironment.removeValue(forKey: "TVMANIAC_CLEAR_STATE")
        app.launchEnvironment["TVMANIAC_WHATS_NEW"] = highlights.joined(separator: "\n")
        app.launch()
    }

    private func assertWhatsNewStaysClosed(
        _ app: XCUIApplication,
        _ message: String,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        XCTAssertTrue(
            app.tabBar.waitToAppear(timeout: UITestTimeouts.launch),
            "The tab bar never appeared.",
            file: file,
            line: line
        )
        XCTAssertFalse(
            app.element(WhatsNewTestTags.shared.SCREEN_TEST_TAG).waitToAppear(timeout: UITestTimeouts.refresh),
            message,
            file: file,
            line: line
        )
    }
}
