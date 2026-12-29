import TvManiacTestTags
import XCTest

final class AppLaunchTests: XCTestCase {
    override func setUp() {
        super.setUp()
        continueAfterFailure = false
    }

    func test_EachTab_ShowsItsScreenAfterColdLaunch() {
        let app = XCUIApplication.launchTvManiac()

        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG, timeout: UITestTimeouts.launch)

        // During the splash transition the tab bar can expose extra buttons.
        let buttons = app.tabBar.buttons
        let expectedCount = TabIndex.allCases.count
        let tabsReady = XCTNSPredicateExpectation(
            predicate: NSPredicate(format: "count == %ld", expectedCount),
            object: buttons
        )
        XCTAssertEqual(
            XCTWaiter().wait(for: [tabsReady], timeout: UITestTimeouts.screen),
            .completed,
            "Expected \(expectedCount) tab buttons after launch, found \(buttons.count)."
        )

        for tab in TabIndex.allCases {
            buttons.element(boundBy: tab.rawValue).tap()
            app.awaitScreen(tab.screenTag)
        }
    }
}

enum TabIndex: Int, CaseIterable {
    case discover
    case progress
    case myShows
    case profile

    var screenTag: String {
        switch self {
        case .discover: DiscoverTestTags.shared.SCREEN_TEST_TAG
        case .progress: ProgressTestTags.shared.SCREEN_TEST_TAG
        case .myShows: MyShowsTestTags.shared.SCREEN_TEST_TAG
        case .profile: ProfileTestTags.shared.SCREEN_TEST_TAG
        }
    }
}
