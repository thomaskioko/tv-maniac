@testable import CoreKit
import Sentry
import XCTest

final class SentryEventFilterTests: XCTestCase {
    private var storedEvents: [Event] = []

    private func makeEventFilter() -> SentryEventFilter {
        SentryEventFilter { [unowned self] event in
            storedEvents.append(event)
        }
    }

    private func makeCrash() -> Event {
        SentryEvents.makeEvent(type: "kotlin.Error", message: nil, stackAddresses: [], tags: [:], isCrash: true)
    }

    func testKeepsAHandledError() {
        let eventFilter = makeEventFilter()
        let event = SentryEvents.makeEvent(type: "kotlin.Error", message: nil, stackAddresses: [], tags: [:], isCrash: false)

        XCTAssertTrue(eventFilter.beforeSend(event) === event)
        XCTAssertTrue(storedEvents.isEmpty)
    }

    func testStoresTheKotlinCrashAndLeavesItOutOfTheNormalSend() {
        let eventFilter = makeEventFilter()
        let crash = makeCrash()
        eventFilter.expectCrash(crash)

        XCTAssertNil(eventFilter.beforeSend(crash))
        XCTAssertTrue(storedEvents.first === crash)
        XCTAssertEqual(storedEvents.count, 1)
    }

    func testReportsTheKotlinCrashAsStoredOnce() {
        let eventFilter = makeEventFilter()
        let crash = makeCrash()
        eventFilter.expectCrash(crash)
        _ = eventFilter.beforeSend(crash)

        XCTAssertTrue(eventFilter.takeStoredCrash())
        XCTAssertFalse(eventFilter.takeStoredCrash())
    }

    func testReportsNothingStoredWhenSentryDroppedTheKotlinCrash() {
        let eventFilter = makeEventFilter()
        eventFilter.expectCrash(makeCrash())

        XCTAssertFalse(eventFilter.takeStoredCrash())
    }

    func testDropsTheNativeReportOfTheTerminationAfterTheKotlinCrash() {
        let eventFilter = makeEventFilter()
        let nativeReport = Event(level: .fatal)
        nativeReport.tags = [SentryEvents.kotlinCrashTag: "true"]

        XCTAssertNil(eventFilter.beforeSend(nativeReport))
        XCTAssertTrue(storedEvents.isEmpty)
    }

    func testKeepsAnUnrelatedNativeCrash() {
        let eventFilter = makeEventFilter()
        let nativeCrash = Event(level: .fatal)
        nativeCrash.tags = ["screen": "home"]

        XCTAssertTrue(eventFilter.beforeSend(nativeCrash) === nativeCrash)
        XCTAssertTrue(storedEvents.isEmpty)
    }
}
