@testable import CoreKit
import Sentry
import XCTest

final class SentryEventGateTests: XCTestCase {
    private var storedEvents: [Event] = []

    private func makeGate() -> SentryEventGate {
        SentryEventGate { [unowned self] event in
            storedEvents.append(event)
        }
    }

    private func makeCrash() -> Event {
        SentryEvents.makeEvent(type: "kotlin.Error", message: nil, stackAddresses: [], tags: [:], isCrash: true)
    }

    func testKeepsAHandledError() {
        let gate = makeGate()
        let event = SentryEvents.makeEvent(type: "kotlin.Error", message: nil, stackAddresses: [], tags: [:], isCrash: false)

        XCTAssertTrue(gate.beforeSend(event) === event)
        XCTAssertTrue(storedEvents.isEmpty)
    }

    func testStoresTheKotlinCrashAndLeavesItOutOfTheNormalSend() {
        let gate = makeGate()
        let crash = makeCrash()
        gate.expectCrash(crash)

        XCTAssertNil(gate.beforeSend(crash))
        XCTAssertTrue(storedEvents.first === crash)
        XCTAssertEqual(storedEvents.count, 1)
    }

    func testReportsTheKotlinCrashAsStoredOnce() {
        let gate = makeGate()
        let crash = makeCrash()
        gate.expectCrash(crash)
        _ = gate.beforeSend(crash)

        XCTAssertTrue(gate.takeStoredCrash())
        XCTAssertFalse(gate.takeStoredCrash())
    }

    func testReportsNothingStoredWhenSentryDroppedTheKotlinCrash() {
        let gate = makeGate()
        gate.expectCrash(makeCrash())

        XCTAssertFalse(gate.takeStoredCrash())
    }

    func testDropsTheNativeReportOfTheTerminationAfterTheKotlinCrash() {
        let gate = makeGate()
        let nativeReport = Event(level: .fatal)
        nativeReport.tags = [SentryEvents.kotlinCrashTag: "true"]

        XCTAssertNil(gate.beforeSend(nativeReport))
        XCTAssertTrue(storedEvents.isEmpty)
    }

    func testKeepsAnUnrelatedNativeCrash() {
        let gate = makeGate()
        let nativeCrash = Event(level: .fatal)
        nativeCrash.tags = ["screen": "home"]

        XCTAssertTrue(gate.beforeSend(nativeCrash) === nativeCrash)
        XCTAssertTrue(storedEvents.isEmpty)
    }
}
