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

        let trendingCard = app.element(DiscoverTestTags.shared.showCard(
            rowKey: DiscoverRow.trending.key,
            traktId: FixtureData.breakingBadId
        ))
        XCTAssertTrue(trendingCard.waitToAppear(timeout: UITestTimeouts.screen), "The trending row never showed Breaking Bad.")
        XCTAssertEqual(trendingCard.label, "Breaking Bad, Score 9.3")

        let comingSoonCard = app.element(DiscoverTestTags.shared.showCard(
            rowKey: DiscoverRow.upcoming.key,
            traktId: FixtureData.betterCallSaulId
        ))
        XCTAssertTrue(comingSoonCard.waitToAppear(timeout: UITestTimeouts.screen), "The Coming Soon row never showed Better Call Saul.")
        XCTAssertTrue(app.staticTexts["Coming Soon"].exists, "The row has no title.")
        XCTAssertNotNil(
            comingSoonCard.label.wholeMatch(of: #/Better Call Saul, Starts [A-Z][a-z]{2} \d{1,2}(, .*)?/#),
            "The card reads \(comingSoonCard.label) and not a start date."
        )
    }

    func test_Discover_OpensTheEpisodeScreenFromAnUpNextCard() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        app.tapAfterScrolling(awaitUpNextCard(in: app))

        app.assertEpisodeScreen(title: FixtureData.secondEpisodeTitle)
    }

    func test_Discover_OpensTheEpisodeSheetAndNoMenuGivenAnUpNextCardIsHeld() {
        assertTheSheetOpensGivenACardIsHeld(cardStyle: .detailed)
    }

    func test_Discover_OpensTheEpisodeSheetGivenACompactUpNextCardIsHeld() {
        assertTheSheetOpensGivenACardIsHeld(cardStyle: .compact)
    }

    func test_Discover_OpensTheEpisodeSheetGivenAPosterUpNextCardIsHeld() {
        assertTheSheetOpensGivenACardIsHeld(cardStyle: .poster)
    }

    func test_Discover_ScrollsTheUpNextRowGivenASidewaysSwipeStartsOnADetailedCard() {
        assertTheRowScrollsGivenASwipeStartsOnACard(cardStyle: .detailed)
    }

    func test_Discover_ScrollsTheUpNextRowGivenASidewaysSwipeStartsOnACompactCard() {
        assertTheRowScrollsGivenASwipeStartsOnACard(cardStyle: .compact)
    }

    func test_Discover_ScrollsTheUpNextRowGivenASidewaysSwipeStartsOnAPosterCard() {
        assertTheRowScrollsGivenASwipeStartsOnACard(cardStyle: .poster)
    }

    func test_Discover_ShowsTheNextEpisodeInTheSamePlaceGivenAnEpisodeIsMarked() {
        assertTheNextEpisodeTakesThePlaceGivenAMark(cardStyle: .detailed)
    }

    func test_Discover_ShowsTheNextEpisodeInTheSamePlaceGivenAnEpisodeIsMarkedOnACompactCard() {
        assertTheNextEpisodeTakesThePlaceGivenAMark(cardStyle: .compact)
    }

    private func assertTheNextEpisodeTakesThePlaceGivenAMark(cardStyle: EpisodeCardStyleChoice) {
        let app = XCUIApplication.launchTvManiac(
            scenario: StubScenario.authenticatedTrakt,
            environment: ["TVMANIAC_DISABLE_ANIMATIONS": "0"]
        )
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        let card = awaitUpNextCard(in: app, cardStyle: cardStyle)
        let checkButton = app.element(DiscoverTestTags.shared.upNextCheckButton(episodeId: FixtureData.breakingBadSecondEpisodeId))
        app.scrollUntilHittable(checkButton)
        XCTAssertTrue(card.waitToStopMoving(timeout: UITestTimeouts.screen), "The up next card never stopped.")
        let place = card.frame.minX

        checkButton.tap()

        let watched = app.element(EpisodeActionsTestTags.shared.watchedRow(episodeId: FixtureData.breakingBadSecondEpisodeId))
        XCTAssertTrue(watched.pollForExistence(timeout: UITestTimeouts.screen), "The marked card never turned green.")
        let nextButton = app.element(DiscoverTestTags.shared.upNextCheckButton(episodeId: FixtureData.breakingBadThirdEpisodeId))
        XCTAssertTrue(nextButton.waitToAppear(timeout: UITestTimeouts.screen), "The next episode never took the card.")
        XCTAssertTrue(card.waitToStopMoving(timeout: UITestTimeouts.screen), "The row never stopped.")
        XCTAssertEqual(card.frame.minX, place, accuracy: 1, "The row moved after the mark.")
    }

    func test_Discover_OpensTheEpisodeSheetFromTheMoreButtonOfAnUpNextCard() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        app.tapAfterScrolling(app.element(DiscoverTestTags.shared.upNextMenuButton(episodeId: FixtureData.breakingBadSecondEpisodeId)))

        app.awaitScreen(EpisodeSheetTestTags.shared.SHEET_TEST_TAG)
        XCTAssertFalse(
            app.element(EpisodeDetailsTestTags.shared.SCREEN_TEST_TAG).exists,
            "The More button also opened the episode screen."
        )
    }

    func test_Discover_OpensTheDateSheetGivenTheCheckButtonOfAnUpNextCardIsHeld() {
        assertTheDateSheetOpensGivenTheCheckButtonIsHeld(cardStyle: .detailed)
    }

    func test_Discover_OpensTheDateSheetGivenTheCheckButtonOfACompactUpNextCardIsHeld() {
        assertTheDateSheetOpensGivenTheCheckButtonIsHeld(cardStyle: .compact)
    }

    private func assertTheDateSheetOpensGivenTheCheckButtonIsHeld(cardStyle: EpisodeCardStyleChoice) {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        _ = awaitUpNextCard(in: app, cardStyle: cardStyle)
        let checkButton = app.element(DiscoverTestTags.shared.upNextCheckButton(episodeId: FixtureData.breakingBadSecondEpisodeId))
        app.scrollUntilHittable(checkButton)

        checkButton.press(forDuration: 1.2)

        XCTAssertTrue(
            app.element(WatchDateSelectionTestTags.shared.JUST_NOW).waitToAppear(timeout: UITestTimeouts.screen),
            "Holding the check button opened no date sheet."
        )
        XCTAssertFalse(app.element(EpisodeSheetTestTags.shared.SHEET_TEST_TAG).exists, "The hold also opened the episode sheet.")
    }

    func test_Discover_ShowsTheChosenCardStyleOnShowDetails() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        let card = awaitUpNextCard(in: app)
        XCTAssertGreaterThanOrEqual(card.frame.height, 340)

        app.chooseEpisodeCardStyle(.compact)
        app.scrollUntilHittable(card)

        XCTAssertTrue(card.waitToStopMoving(timeout: UITestTimeouts.screen), "The up next card never stopped.")
        XCTAssertEqual(card.frame.height, 120, accuracy: 1)

        app.tapAfterScrolling(app.element(DiscoverTestTags.shared.showCard(
            rowKey: DiscoverRow.trending.key,
            traktId: FixtureData.breakingBadId
        )))
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
        let trackingCard = app.element(ShowDetailsTestTags.shared.continueTrackingCard(
            episodeId: FixtureData.breakingBadSecondEpisodeId
        ))
        XCTAssertTrue(trackingCard.waitToStopMoving(timeout: UITestTimeouts.screen), "Show details has no compact card.")
        XCTAssertEqual(trackingCard.frame.height, 120, accuracy: 1)
    }

    private func assertTheSheetOpensGivenACardIsHeld(
        cardStyle: EpisodeCardStyleChoice,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        let card = awaitUpNextCard(in: app, cardStyle: cardStyle)

        card.press(forDuration: 1)

        let sheet = app.awaitScreen(EpisodeSheetTestTags.shared.SHEET_TEST_TAG, file: file, line: line)
        XCTAssertFalse(app.buttons["Mark season watched"].exists, "The hold opened the context menu.", file: file, line: line)

        app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.1))
            .press(forDuration: 0, thenDragTo: app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.95)))

        XCTAssertTrue(sheet.waitToDisappear(timeout: UITestTimeouts.screen), "The sheet never closed.", file: file, line: line)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        XCTAssertFalse(
            app.element(EpisodeDetailsTestTags.shared.SCREEN_TEST_TAG).exists,
            "The hold also opened the episode screen.",
            file: file,
            line: line
        )
    }

    private func assertTheRowScrollsGivenASwipeStartsOnACard(
        cardStyle: EpisodeCardStyleChoice,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        let card = awaitUpNextCard(in: app, cardStyle: cardStyle)
        let left = card.frame.minX
        let start = card.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5))

        start.press(forDuration: 0, thenDragTo: start.withOffset(CGVector(dx: -150, dy: 0)))

        XCTAssertTrue(card.waitToStopMoving(timeout: UITestTimeouts.screen), "The row never stopped.", file: file, line: line)
        XCTAssertLessThan(
            card.frame.minX,
            left,
            "A sideways swipe that started on a card did not move the row.",
            file: file,
            line: line
        )
        XCTAssertFalse(
            app.element(EpisodeSheetTestTags.shared.SHEET_TEST_TAG).waitToAppear(timeout: UITestTimeouts.shortProbe),
            "The swipe opened the episode sheet.",
            file: file,
            line: line
        )
        XCTAssertFalse(
            app.element(EpisodeDetailsTestTags.shared.SCREEN_TEST_TAG).exists,
            "The swipe opened the episode screen.",
            file: file,
            line: line
        )
    }

    private func awaitUpNextCard(in app: XCUIApplication, cardStyle: EpisodeCardStyleChoice = .detailed) -> XCUIElement {
        let card = app.element(DiscoverTestTags.shared.upNextCard(showId: FixtureData.breakingBadId))
        XCTAssertTrue(card.waitToAppear(timeout: UITestTimeouts.launch), "Discover never listed the next episode.")
        if cardStyle != .detailed {
            app.chooseEpisodeCardStyle(cardStyle)
        }
        app.scrollUntilHittable(card)
        XCTAssertTrue(card.waitToStopMoving(timeout: UITestTimeouts.screen), "The up next card never stopped.")
        switch cardStyle {
        case .detailed: XCTAssertGreaterThanOrEqual(card.frame.height, 340)
        case .compact: XCTAssertEqual(card.frame.height, 120, accuracy: 1)
        case .poster: XCTAssertEqual(card.frame.height, 160, accuracy: 1)
        }
        return card
    }

    func test_Discover_FeaturedCarouselOpensOnThePageOfItsTitle() throws {
        let app = XCUIApplication.launchTvManiac(environment: ["TVMANIAC_DISABLE_ANIMATIONS": "0"])
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        try awaitSettledPage(in: app, expecting: "the page of its title")
    }

    func test_Discover_OpensShowDetailsGivenATapOnTheLogoOfTheHero() throws {
        let app = XCUIApplication.launchTvManiac(environment: ["TVMANIAC_DISABLE_ANIMATIONS": "0"])
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        let title = try awaitSettledPage(in: app, expecting: "the first page")

        featuredPager(in: app).staticTexts[title].firstMatch.tap()

        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
    }

    func test_Discover_FeaturedCarouselOpensOnTheLastPageAfterARelaunch() throws {
        let app = XCUIApplication.launchTvManiac(environment: ["TVMANIAC_DISABLE_ANIMATIONS": "0"])
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        let pager = featuredPager(in: app)
        let firstTitle = try awaitSettledPage(in: app, expecting: "the first page")
        pager.swipeLeft()
        let lastTitle = try awaitSettledPage(in: app, expecting: "another page") { $0 != firstTitle }

        app.terminate()
        app.launchEnvironment.removeValue(forKey: "TVMANIAC_CLEAR_STATE")
        app.launch()
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        try awaitSettledPage(in: app, expecting: "\(lastTitle) after the relaunch") { $0 == lastTitle }
    }

    func test_Discover_FeaturedCarouselStopsOnAPageEdgeAfterASwipe() throws {
        let app = XCUIApplication.launchTvManiac(environment: ["TVMANIAC_DISABLE_ANIMATIONS": "0"])
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        let pager = featuredPager(in: app)
        let titleBeforeSwipe = try awaitSettledPage(in: app, expecting: "the first page")

        pager.swipeLeft()

        try awaitSettledPage(in: app, expecting: "another show than \(titleBeforeSwipe)") { $0 != titleBeforeSwipe }
    }

    func test_Discover_FeaturedCarouselKeepsItsPageOnAPageEdgeAfterARotation() throws {
        let app = XCUIApplication.launchTvManiac(environment: ["TVMANIAC_DISABLE_ANIMATIONS": "0"])
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        let pager = featuredPager(in: app)
        pager.swipeLeft()
        let title = try awaitSettledPage(in: app, expecting: "the swiped page")

        XCUIDevice.shared.orientation = .landscapeLeft
        try awaitSettledPage(in: app, expecting: "\(title) in landscape") { $0 == title }

        XCUIDevice.shared.orientation = .portrait
        try awaitSettledPage(in: app, expecting: "\(title) in portrait") { $0 == title }
    }

    func test_Discover_FeaturedCarouselSettlesOnAPageEdgeAfterAnAutoscroll() throws {
        let app = XCUIApplication.launchTvManiac(environment: ["TVMANIAC_CAROUSEL_AUTOSCROLL": "1", "TVMANIAC_DISABLE_ANIMATIONS": "0"])
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        let savedPageTitle = try awaitSettledPage(in: app, expecting: "the saved page")

        let autoscrolledTitle = try awaitAutoscroll(in: app, from: savedPageTitle)

        try awaitAutoscroll(in: app, from: autoscrolledTitle)
    }

    func test_Discover_FeaturedCarouselShowsTheShowBeforeGivenASwipeBackAfterAnAutoscroll() throws {
        let app = XCUIApplication.launchTvManiac(environment: ["TVMANIAC_CAROUSEL_AUTOSCROLL": "1", "TVMANIAC_DISABLE_ANIMATIONS": "0"])
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        let pager = featuredPager(in: app)
        let firstTitle = try awaitSettledPage(in: app, expecting: "the saved page")
        let secondTitle = try awaitAutoscroll(in: app, from: firstTitle)

        pager.swipeRight()

        let shownTitle = try awaitSettledPage(
            in: app,
            expecting: "a page after the swipe back",
            timeout: Self.lessThanTheNextAutoscroll
        ) { $0 == firstTitle || $0 == secondTitle }
        if shownTitle == secondTitle {
            pager.swipeRight()
            try awaitSettledPage(
                in: app,
                expecting: "\(firstTitle) after a second swipe back",
                timeout: Self.lessThanTheNextAutoscroll
            ) { $0 == firstTitle }
        }
    }

    func test_Discover_FeaturedCarouselRestsOnAPageEdgeAfterTheAppLeavesDuringAnAutoscroll() throws {
        let app = XCUIApplication.launchTvManiac(environment: ["TVMANIAC_CAROUSEL_AUTOSCROLL": "1", "TVMANIAC_DISABLE_ANIMATIONS": "0"])
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        try awaitSettledPage(in: app, expecting: "the saved page")

        for _ in 1 ... 3 {
            let title = try XCTUnwrap(featuredCarousel(in: app)?.pageTitle)
            try awaitSettledPage(in: app, expecting: "a page after \(title)", timeout: Self.oneAutoscrollPeriod) { $0 != title }
            XCUIDevice.shared.press(.home)
            XCTAssertTrue(app.wait(for: .runningBackground, timeout: UITestTimeouts.screen), "The app never left the screen.")
            Thread.sleep(forTimeInterval: Self.pauseInTheBackground)
            app.activate()
            try awaitSettledPage(
                in: app,
                expecting: "a page on its edge after the return",
                timeout: Self.lessThanTheNextAutoscroll
            )
        }
    }

    func test_Discover_FeaturedCarouselOpensOnTheLastPageWhileItScrollsOnItsOwn() throws {
        let app = XCUIApplication.launchTvManiac(environment: ["TVMANIAC_DISABLE_ANIMATIONS": "0"])
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        let lastTitle = FixtureData.lastFeaturedTitle
        var title = try awaitSettledPage(in: app, expecting: "the first page")
        while title != lastTitle {
            let previousTitle = title
            featuredPager(in: app).swipeLeft()
            title = try awaitSettledPage(in: app, expecting: "the page after \(previousTitle)") { $0 != previousTitle }
        }

        app.terminate()
        app.launchEnvironment.removeValue(forKey: "TVMANIAC_CLEAR_STATE")
        app.launchEnvironment["TVMANIAC_CAROUSEL_AUTOSCROLL"] = "1"
        app.launch()
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        try awaitSettledPage(
            in: app,
            expecting: "\(lastTitle) after the relaunch",
            timeout: Self.lessThanTheNextAutoscroll
        ) { $0 == lastTitle }
        try awaitSettledPage(
            in: app,
            expecting: "an autoscroll away from \(lastTitle)",
            timeout: Self.oneAutoscrollPeriod
        ) { $0 != lastTitle }
    }

    @discardableResult
    private func awaitAutoscroll(in app: XCUIApplication, from previousTitle: String) throws -> String {
        let incomingTitle = try awaitSettledPage(
            in: app,
            expecting: "an autoscroll away from \(previousTitle)",
            timeout: Self.oneAutoscrollPeriod,
            onItsEdge: false
        ) { $0 != previousTitle }
        return try awaitSettledPage(
            in: app,
            expecting: "\(incomingTitle) on its edge before the next autoscroll",
            timeout: Self.lessThanTheNextAutoscroll
        ) { $0 == incomingTitle }
    }

    private static let oneAutoscrollPeriod: TimeInterval = 8
    private static let lessThanTheNextAutoscroll: TimeInterval = 3
    private static let pauseInTheBackground: TimeInterval = 1.5

    private func featuredPager(in app: XCUIApplication) -> XCUIElement {
        let pager = app.awaitScreen(DiscoverTestTags.shared.FEATURED_PAGER_TEST_TAG)
        XCTAssertEqual(pager.elementType, .scrollView, "The featured pager tag did not resolve to the scroll view.")
        return pager
    }

    @discardableResult
    private func awaitSettledPage(
        in app: XCUIApplication,
        expecting expectation: String,
        timeout: TimeInterval = UITestTimeouts.screen,
        onItsEdge: Bool = true,
        where accepts: (String) -> Bool = { _ in true }
    ) throws -> String {
        let deadline = Date().addingTimeInterval(timeout)
        var observed = "no featured carousel"
        var settledTitle: String?
        repeat {
            let carousel = featuredCarousel(in: app)
            observed = carousel?.description ?? observed
            if let title = onItsEdge ? carousel?.settledTitle : carousel?.pageTitle, accepts(title) {
                settledTitle = title
            } else {
                Thread.sleep(forTimeInterval: UITestTimeouts.shortProbe / 4)
            }
        } while settledTitle == nil && Date() < deadline
        return try XCTUnwrap(
            settledTitle,
            "The featured carousel did not settle on \(expectation). Last seen: \(observed)."
        )
    }

    private func featuredCarousel(in app: XCUIApplication) -> FeaturedCarousel? {
        let pagerTag = DiscoverTestTags.shared.FEATURED_PAGER_TEST_TAG
        guard let root = try? app.snapshot(),
              let pager = root.flattened.first(where: { $0.identifier == pagerTag })
        else { return nil }
        let page = pager.flattened
            .filter { $0.elementType == .image && !$0.label.isEmpty }
            .max { $0.visibleWidth(in: pager) < $1.visibleWidth(in: pager) }
        let titles = pager.flattened
            .filter { $0.elementType == .staticText && pager.frame.contains($0.frame) }
            .map(\.label)
        return FeaturedCarousel(pagerMinX: pager.frame.minX, pageMinX: page?.frame.minX, pageTitle: page?.label, titles: titles)
    }
}

private struct FeaturedCarousel: CustomStringConvertible {
    let pagerMinX: CGFloat
    let pageMinX: CGFloat?
    let pageTitle: String?
    let titles: [String]

    var settledTitle: String? {
        guard let pageMinX, let pageTitle, abs(pageMinX - pagerMinX) < 0.5, titles.contains(pageTitle) else { return nil }
        return pageTitle
    }

    var description: String {
        "page \(pageTitle ?? "none") with its left edge at x=\(pageMinX.map { "\($0)" } ?? "none") " +
            "(carousel left edge x=\(pagerMinX)), titles over the carousel: \(titles)"
    }
}

private extension XCUIElementSnapshot {
    var flattened: [XCUIElementSnapshot] {
        children.flatMap { [$0] + $0.flattened }
    }

    func visibleWidth(in pager: XCUIElementSnapshot) -> CGFloat {
        frame.intersection(pager.frame).width
    }
}
