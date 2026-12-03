@testable import CoreKit
import Sentry
import XCTest

final class SentryEventsTests: XCTestCase {
    private func makeEvent(
        stackAddresses: [Int64] = [],
        tags: [String: String] = [:],
        isCrash: Bool = false
    ) -> Event {
        SentryEvents.makeEvent(
            type: "kotlin.IllegalStateException",
            message: "Boom",
            stackAddresses: stackAddresses,
            tags: tags,
            isCrash: isCrash
        )
    }

    private func frameAddresses(of event: Event) -> [String?] {
        event.exceptions?.first?.stacktrace?.frames.map(\.instructionAddress) ?? []
    }

    func testPutsTheOldestCallFirstInTheStackTrace() {
        let event = makeEvent(stackAddresses: [0x3000, 0x2000, 0x1000])

        XCTAssertEqual(
            frameAddresses(of: event),
            ["0x0000000000001000", "0x0000000000002000", "0x0000000000003000"]
        )
    }

    func testWritesEachAddressAsSixteenHexDigits() {
        let event = makeEvent(stackAddresses: [0xABCD])

        XCTAssertEqual(frameAddresses(of: event), ["0x000000000000abcd"])
    }

    func testWritesAnAddressAboveTheSignedRangeAsUnsigned() {
        let event = makeEvent(stackAddresses: [-1])

        XCTAssertEqual(frameAddresses(of: event), ["0xffffffffffffffff"])
    }

    func testCarriesTheErrorTypeAndMessage() {
        let exception = makeEvent().exceptions?.first

        XCTAssertEqual(exception?.type, "kotlin.IllegalStateException")
        XCTAssertEqual(exception?.value, "Boom")
    }

    func testCarriesTheTags() {
        let event = makeEvent(tags: ["screen": "home"])

        XCTAssertEqual(event.tags, ["screen": "home"])
    }

    func testReportsAHandledErrorAsAnErrorThatTheAppHandled() {
        let event = makeEvent(isCrash: false)

        XCTAssertEqual(event.level, .error)
        XCTAssertEqual(event.exceptions?.first?.mechanism?.handled, NSNumber(value: true))
    }

    func testReportsACrashAsFatalAndNotHandled() {
        let event = makeEvent(isCrash: true)

        XCTAssertEqual(event.level, .fatal)
        XCTAssertEqual(event.exceptions?.first?.mechanism?.handled, NSNumber(value: false))
    }

    func testRecognizesTheNativeReportOfTheTermination() {
        let event = Event(level: .fatal)
        event.tags = [SentryEvents.kotlinCrashTag: "true"]

        XCTAssertTrue(SentryEvents.isKotlinTerminationReport(event))
    }

    func testDoesNotTreatATaggedErrorThatIsNotFatalAsTheTermination() {
        let event = Event(level: .error)
        event.tags = [SentryEvents.kotlinCrashTag: "true"]

        XCTAssertFalse(SentryEvents.isKotlinTerminationReport(event))
    }
}
