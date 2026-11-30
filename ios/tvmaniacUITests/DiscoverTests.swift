import TvManiacTestTags
import XCTest

final class DiscoverTests: XCTestCase {
    override func setUp() {
        super.setUp()
        continueAfterFailure = false
    }

    override func tearDown() {
        XCUIDevice.shared.orientation = .portrait
        super.tearDown()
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

    func test_Discover_FeaturedCarouselStopsOnAPageEdgeAfterASwipe() throws {
        let app = XCUIApplication.launchTvManiac()
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        let pager = featuredPager(in: app)
        let titleBeforeSwipe = try awaitAlignedPage(in: app, pager: pager)

        pager.swipeLeft()

        let titleAfterSwipe = try awaitAlignedPage(in: app, pager: pager)
        XCTAssertNotEqual(titleAfterSwipe, titleBeforeSwipe, "The swipe did not move the featured carousel to another show.")
    }

    func test_Discover_FeaturedCarouselKeepsItsPageOnAPageEdgeAfterARotation() throws {
        let app = XCUIApplication.launchTvManiac()
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        let pager = featuredPager(in: app)
        pager.swipeLeft()
        let title = try awaitAlignedPage(in: app, pager: pager)

        XCUIDevice.shared.orientation = .landscapeLeft
        try awaitAlignedPage(in: app, pager: pager, title: title, timeout: UITestTimeouts.shortProbe * 10)

        XCUIDevice.shared.orientation = .portrait
        try awaitAlignedPage(in: app, pager: pager, title: title, timeout: UITestTimeouts.shortProbe * 10)
    }

    private func featuredPager(in app: XCUIApplication) -> XCUIElement {
        let pager = app.awaitScreen(DiscoverTestTags.shared.FEATURED_PAGER_TEST_TAG)
        XCTAssertEqual(pager.elementType, .scrollView, "The featured pager tag did not resolve to the scroll view.")
        return pager
    }

    @discardableResult
    private func awaitAlignedPage(
        in app: XCUIApplication,
        pager: XCUIElement,
        title expectedTitle: String? = nil,
        timeout: TimeInterval = UITestTimeouts.shortProbe * 5
    ) throws -> String {
        let aligned = XCTNSPredicateExpectation(
            predicate: NSPredicate { _, _ in
                guard let page = self.shownPage(in: pager), let title = self.shownTitle(in: app, pager: pager) else {
                    return false
                }
                return abs(page.frame.minX - pager.frame.minX) < 0.5 && (expectedTitle == nil || title == expectedTitle)
            },
            object: nil
        )
        let pageEdge = shownPage(in: pager).map { "\($0.frame.minX)" } ?? "none"
        XCTAssertEqual(
            XCTWaiter().wait(for: [aligned], timeout: timeout),
            .completed,
            "The featured carousel did not settle on \(expectedTitle ?? "a page") with its left edge at x=\(pager.frame.minX). " +
                "Page edge: \(pageEdge), title: \(shownTitle(in: app, pager: pager) ?? "none")."
        )
        return try XCTUnwrap(shownTitle(in: app, pager: pager), "The featured carousel showed no title.")
    }

    private func shownPage(in pager: XCUIElement) -> XCUIElement? {
        pager.images.allElementsBoundByIndex.max { visibleWidth($0, in: pager) < visibleWidth($1, in: pager) }
    }

    private func visibleWidth(_ page: XCUIElement, in pager: XCUIElement) -> CGFloat {
        page.frame.intersection(pager.frame).width
    }

    private func shownTitle(in app: XCUIApplication, pager: XCUIElement) -> String? {
        app.staticTexts.allElementsBoundByIndex
            .filter { pager.frame.contains($0.frame) && $0.frame.minY > pager.frame.midY }
            .min { $0.frame.minY < $1.frame.minY }?
            .label
    }
}
