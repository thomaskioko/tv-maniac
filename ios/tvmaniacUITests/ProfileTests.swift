import TvManiacTestTags
import XCTest

final class ProfileTests: XCTestCase {
    override func setUp() {
        super.setUp()
        continueAfterFailure = false
    }

    func test_Profile_OpensTheEpisodeScreenFromARecentlyWatchedCard() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.openTab(.profile)
        let card = app.button(labelContaining: "S1E1")
        XCTAssertTrue(card.waitForExistence(timeout: UITestTimeouts.launch), "Recently Watched never listed the episode.")
        app.tapAfterScrolling(card)

        app.assertEpisodeScreen(title: FixtureData.pilotTitle)
    }
}
