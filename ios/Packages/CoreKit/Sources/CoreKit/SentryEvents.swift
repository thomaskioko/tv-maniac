import Foundation
import Sentry

enum SentryEvents {
    static let kotlinCrashTag = "kotlin_crash_terminated"

    static func makeEvent(
        type: String,
        message: String?,
        stackAddresses: [Int64],
        tags: [String: String],
        isCrash: Bool
    ) -> Event {
        let frames = stackAddresses.reversed().map { address -> Frame in
            let frame = Frame()
            frame.instructionAddress = String(format: "0x%016llx", UInt64(bitPattern: address))
            return frame
        }
        let mechanism = Mechanism(type: "generic")
        mechanism.handled = NSNumber(value: !isCrash)
        let exception = Exception(value: message, type: type)
        exception.stacktrace = SentryStacktrace(frames: frames, registers: [:])
        exception.mechanism = mechanism

        let event = Event(level: isCrash ? .fatal : .error)
        event.tags = tags
        event.exceptions = [exception]
        return event
    }

    static func isKotlinTerminationReport(_ event: Event) -> Bool {
        event.level == .fatal && event.tags?[kotlinCrashTag] != nil
    }
}
