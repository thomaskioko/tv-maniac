import TvManiacTestTags
import XCTest

final class DiscoverTests: XCTestCase {
    override func setUp() {
        super.setUp()
        continueAfterFailure = false
    }

    func test_Discover_ShowsCardsFromTheSavedResponses() {
        let app = XCUIApplication.launchTvManiac()
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        for row in [DiscoverRow.trending, .upcoming] {
            let card = app.element(DiscoverTestTags.shared.showCard(
                rowKey: row.key,
                traktId: FixtureData.breakingBadId
            ))
            XCTAssertTrue(
                card.waitForExistence(timeout: UITestTimeouts.screen),
                "The \(row.key) row never showed the show from the saved responses."
            )
        }
    }

    func test_Discover_FeaturedCarouselStopsOnAPageEdgeAfterASwipe() {
        let app = XCUIApplication.launchTvManiac()
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        let pager = app.awaitScreen(DiscoverTestTags.shared.FEATURED_PAGER_TEST_TAG)

        pager.swipeLeft()

        let carouselEdge = pager.frame.minX
        let settled = XCTNSPredicateExpectation(
            predicate: NSPredicate { _, _ in
                abs(self.shownPage(in: pager).frame.minX - carouselEdge) < 0.5
            },
            object: nil
        )
        XCTAssertEqual(
            XCTWaiter().wait(for: [settled], timeout: UITestTimeouts.shortProbe * 5),
            .completed,
            "The featured carousel stopped with its page at x=\(shownPage(in: pager).frame.minX) instead of x=\(carouselEdge)."
        )
    }

    private func shownPage(in pager: XCUIElement) -> XCUIElement {
        let visibleWidth: (XCUIElement) -> CGFloat = { page in
            page.frame.intersection(pager.frame).width
        }
        return pager.images.allElementsBoundByIndex.max { visibleWidth($0) < visibleWidth($1) } ?? pager
    }
}
