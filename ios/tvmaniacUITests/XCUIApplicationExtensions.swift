import TvManiacTestTags
import XCTest

extension XCUIApplication {
    static func launchTvManiac(
        scenario: String = StubScenario.unauthenticated,
        environment: [String: String] = [:],
        arguments: [String] = [],
        url: URL? = nil
    ) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments += arguments
        app.launchEnvironment["TVMANIAC_STUB_SCENARIO"] = scenario
        app.launchEnvironment["TVMANIAC_FIXTURE_DIR"] = fixtureDirectory(
            sourceFile: "\(#filePath)",
            environment: ProcessInfo.processInfo.environment
        )
        app.launchEnvironment["TVMANIAC_CLEAR_STATE"] = "1"
        app.launchEnvironment["TVMANIAC_DISABLE_ANIMATIONS"] = "1"
        app.launchEnvironment.merge(environment) { _, new in new }
        if let url {
            app.open(url)
        } else {
            app.launch()
        }
        app.dismissSystemAlertIfPresent()
        app.skipOnboarding()
        return app
    }

    static func launchShowDetails(
        scenario: String = StubScenario.search,
        environment: [String: String] = [:],
        arguments: [String] = [],
        file: StaticString = #filePath,
        line: UInt = #line
    ) -> XCUIApplication {
        let app = launchTvManiac(
            scenario: scenario,
            environment: environment,
            arguments: arguments,
            url: FixtureData.breakingBadLink
        )
        app.awaitScreen(
            ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG,
            timeout: UITestTimeouts.launch,
            file: file,
            line: line
        )
        XCTAssertTrue(
            app.element(ShowDetailsTestTags.shared.seasonChip(seasonNumber: 1)).waitToAppear(timeout: UITestTimeouts.screen),
            "The link opened show details without the show.",
            file: file,
            line: line
        )
        return app
    }

    static func fixtureDirectory(sourceFile: String, environment: [String: String]) -> String {
        let runfiles = environment["TEST_SRCDIR"]
            .map { URL(fileURLWithPath: $0).appendingPathComponent("_main", isDirectory: true) }
        return URL(fileURLWithPath: sourceFile, relativeTo: runfiles).absoluteURL
            .deletingLastPathComponent()
            .deletingLastPathComponent()
            .deletingLastPathComponent()
            .appendingPathComponent("core/integration/stubs/src/commonMain/resources")
            .path
    }

    var tabBar: XCUIElement {
        tabBars.firstMatch
    }

    func element(_ identifier: String) -> XCUIElement {
        descendants(matching: .any).matching(identifier: identifier).firstMatch
    }

    @discardableResult
    func awaitScreen(
        _ identifier: String,
        timeout: TimeInterval = UITestTimeouts.screen,
        file: StaticString = #filePath,
        line: UInt = #line
    ) -> XCUIElement {
        let screen = element(identifier)
        XCTAssertTrue(
            screen.waitToAppear(timeout: timeout),
            "Screen \"\(identifier)\" never appeared within \(timeout)s.",
            file: file,
            line: line
        )
        return screen
    }

    func openTab(
        _ tab: TabIndex,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        XCTAssertTrue(
            tabBar.waitToAppear(timeout: UITestTimeouts.launch),
            "The tab bar never appeared.",
            file: file,
            line: line
        )
        tabBar.buttons.element(boundBy: tab.rawValue).tap()
        awaitScreen(tab.screenTag, file: file, line: line)
    }

    func openSettingsPage(
        _ rowTag: String,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        let row = element(rowTag)
        XCTAssertTrue(
            row.waitToAppear(timeout: UITestTimeouts.screen),
            "Settings never showed the \"\(rowTag)\" row.",
            file: file,
            line: line
        )
        row.tap()
    }

    func leaveSettingsPage() {
        buttons[SettingsTestTags.shared.BACK_BUTTON_TEST_TAG].tap()
    }

    func chooseEpisodeCardStyle(
        _ style: EpisodeCardStyleChoice,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        openTab(.profile)
        let settingsButton = buttons[ProfileTestTags.shared.SETTINGS_BUTTON_TEST_TAG]
        XCTAssertTrue(
            settingsButton.waitToAppear(timeout: UITestTimeouts.screen),
            "Profile never showed its settings button.",
            file: file,
            line: line
        )
        settingsButton.tap()
        awaitScreen(SettingsTestTags.shared.SCREEN_TEST_TAG, file: file, line: line)
        openSettingsPage(SettingsTestTags.shared.GENERAL_LAYOUT_ROW_TEST_TAG, file: file, line: line)
        openSettingsPage(SettingsTestTags.shared.EPISODE_CARD_STYLE_ROW_TEST_TAG, file: file, line: line)
        let chip = buttons[SettingsTestTags.shared.episodeCardStyleChip(name: style.rawValue)]
        XCTAssertTrue(
            chip.waitToAppear(timeout: UITestTimeouts.screen),
            "The row opened no episode cards page.",
            file: file,
            line: line
        )
        chip.tap()
        XCTAssertTrue(
            buttons.matching(identifier: chip.identifier)
                .matching(NSPredicate(format: "selected == true"))
                .firstMatch
                .waitToAppear(timeout: UITestTimeouts.screen),
            "The \(style.rawValue) chip was not selected.",
            file: file,
            line: line
        )
        leaveSettingsPage()
        leaveSettingsPage()
        leaveSettingsPage()
        openTab(.discover)
    }

    func searchField() -> XCUIElement {
        searchFields.firstMatch
    }

    func openSearch(
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        let searchButton = buttons[DiscoverTestTags.shared.SEARCH_BUTTON_TEST_TAG]
        XCTAssertTrue(
            searchButton.waitUntilHittable(timeout: UITestTimeouts.screen),
            "Discover never showed its search button.",
            file: file,
            line: line
        )
        searchButton.tap()
        awaitScreen(SearchTestTags.shared.SCREEN_TEST_TAG)
    }

    func openShowDetailsFromSearch(
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        openSearch(file: file, line: line)

        let field = searchField()
        XCTAssertTrue(
            field.waitToAppear(timeout: UITestTimeouts.screen),
            "The search field never appeared.",
            file: file,
            line: line
        )
        field.tap()
        field.typeText(FixtureData.searchQuery)

        let result = element(SearchTestTags.shared.resultItem(traktId: FixtureData.breakingBadId))
        XCTAssertTrue(
            result.waitToAppear(timeout: UITestTimeouts.screen),
            "Searching for \(FixtureData.searchQuery) never showed a result to tap.",
            file: file,
            line: line
        )
        result.tap()
    }

    func assertEpisodeScreen(
        title: String,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        awaitScreen(EpisodeDetailsTestTags.shared.SCREEN_TEST_TAG, file: file, line: line)
        let heading = element(EpisodeDetailsTestTags.shared.TITLE_TEST_TAG)
        let match = XCTNSPredicateExpectation(predicate: NSPredicate(format: "label == %@", title), object: heading)
        XCTAssertEqual(
            XCTWaiter().wait(for: [match], timeout: UITestTimeouts.screen),
            .completed,
            "The episode screen never showed \(title). It shows \(heading.exists ? heading.label : "no title").",
            file: file,
            line: line
        )
    }

    func button(labelContaining text: String) -> XCUIElement {
        buttons.matching(NSPredicate(format: "label CONTAINS %@", text)).firstMatch
    }

    func tapAfterScrolling(
        _ element: XCUIElement,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        scrollUntilHittable(element, file: file, line: line)
        element.tap()
    }

    func scrollUntilHittable(
        _ element: XCUIElement,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        var found = element.exists || element.waitToAppear(timeout: UITestTimeouts.shortProbe)
        var swipes = 0
        while !found || !element.isHittable {
            guard swipes < 10 else {
                XCTFail("\(element) never came on screen.", file: file, line: line)
                return
            }
            swipeUp()
            swipes += 1
            found = element.exists
        }
    }

    func dismissSystemAlertIfPresent() {
        let springboard = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        let alert = springboard.alerts.firstMatch
        guard alert.exists else { return }

        for label in ["Allow", "Allow While Using App", "OK", "Don’t Allow"] {
            let button = alert.buttons[label]
            if button.exists {
                button.tap()
                return
            }
        }
        alert.buttons.firstMatch.tap()
    }

    func pullToRefresh(
        in screen: XCUIElement,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        XCTAssertTrue(screen.exists, "There was no screen to pull down.", file: file, line: line)
        let start = screen.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.3))
        let end = screen.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.9))
        start.press(forDuration: 0.1, thenDragTo: end)
    }

    func skipOnboarding(
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        let skip = element(OnboardingTestTags.shared.SKIP_ONBOARDING_LINK_TEST_TAG)
        XCTAssertTrue(
            skip.waitToAppear(timeout: UITestTimeouts.launch),
            "A new install never showed onboarding.",
            file: file,
            line: line
        )
        skip.tap()
        XCTAssertTrue(
            skip.waitToDisappear(timeout: UITestTimeouts.screen),
            "Onboarding stayed open after Skip.",
            file: file,
            line: line
        )
    }
}

extension XCUIElement {
    func text(containing text: String) -> XCUIElement {
        staticTexts.matching(NSPredicate(format: "label CONTAINS %@", text)).firstMatch
    }

    func waitForLabel(containing text: String, timeout: TimeInterval) -> Bool {
        check(timeout: timeout) { exists && label.contains(text) }
    }

    func isHeading() throws -> Bool {
        let node = try XCTUnwrap(snapshot() as? NSObject)
        let traits = try XCTUnwrap(node.value(forKey: "traits") as? UInt64)
        return traits & UIAccessibilityTraits.header.rawValue != 0
    }

    func pollForExistence(timeout: TimeInterval) -> Bool {
        let deadline = Date(timeIntervalSinceNow: timeout)
        repeat {
            if exists {
                return true
            }
        } while Date() < deadline
        return false
    }

    func waitToAppear(timeout: TimeInterval) -> Bool {
        check(timeout: timeout) { exists }
    }

    func waitToDisappear(timeout: TimeInterval) -> Bool {
        check(timeout: timeout) { !exists }
    }

    func waitUntilHittable(timeout: TimeInterval) -> Bool {
        check(timeout: timeout) { exists && isHittable }
    }

    func waitForValue(_ expected: String, timeout: TimeInterval) -> Bool {
        check(timeout: timeout) { value as? String == expected }
    }

    func waitToStopMoving(timeout: TimeInterval) -> Bool {
        var lastFrame = CGRect.null
        return check(timeout: timeout) {
            guard exists else { return false }
            defer { lastFrame = frame }
            return frame == lastFrame
        }
    }

    private func check(timeout: TimeInterval, until condition: () -> Bool) -> Bool {
        let deadline = Date(timeIntervalSinceNow: timeout)
        var pause: TimeInterval = 0.2
        while !condition() {
            let remaining = deadline.timeIntervalSinceNow
            guard remaining > 0 else { return false }
            RunLoop.current.run(until: Date(timeIntervalSinceNow: min(pause, remaining)))
            pause = min(pause * 1.5, 1)
        }
        return true
    }
}

enum StubScenario {
    static let unauthenticated = "unauthenticated"
    static let search = "search"
    static let unairedSeason = "unairedSeason"
    static let upcomingEpisode = "upcomingEpisode"
    static let authenticatedTrakt = "authenticatedTrakt"
}

enum UITestTimeouts {
    static let launch: TimeInterval = 90
    static let screen: TimeInterval = 30
    static let refresh: TimeInterval = 5
    static let shortProbe: TimeInterval = 1
}

enum EpisodeCardStyleChoice: String {
    case detailed = "DETAILED"
    case compact = "COMPACT"
    case poster = "POSTER"
}
