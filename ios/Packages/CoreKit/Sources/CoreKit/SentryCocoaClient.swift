import Foundation
import Sentry
import TvManiac

public final class SentryCocoaClient: SentryCocoaBridge {
    private static let kotlinCrashTag = "kotlin_crash_terminated"
    private static let flushTimeout: TimeInterval = 2

    public init() {}

    public func start(dsn: String, environment: String) {
        SentrySDK.start { options in
            options.dsn = dsn
            options.environment = environment
            options.sendDefaultPii = false
            options.attachScreenshot = false
            options.attachViewHierarchy = false
            options.enableCaptureFailedRequests = false
            options.sessionReplay.sessionSampleRate = 0
            options.sessionReplay.onErrorSampleRate = 0
            options.beforeBreadcrumb = { breadcrumb in
                breadcrumb.category == "http" ? nil : breadcrumb
            }
            options.beforeSend = { event in
                Self.isKotlinTerminationCrash(event) ? nil : event
            }
        }
    }

    public func close() {
        SentrySDK.close()
    }

    public func captureException(
        type: String,
        message: String?,
        stackAddresses: [KotlinLong],
        tags: [String: String],
        isCrash: Bool
    ) {
        let event = Event(level: isCrash ? .fatal : .error)
        event.tags = tags
        event.exceptions = [makeException(type: type, message: message, stackAddresses: stackAddresses, isCrash: isCrash)]
        SentrySDK.capture(event: event)

        if isCrash {
            SentrySDK.flush(timeout: Self.flushTimeout)
            SentrySDK.configureScope { $0.setTag(value: "true", key: Self.kotlinCrashTag) }
        }
    }

    public func addBreadcrumb(message: String) {
        let breadcrumb = Breadcrumb(level: .info, category: "app")
        breadcrumb.message = message
        SentrySDK.addBreadcrumb(breadcrumb)
    }

    public func setTag(key: String, value: String) {
        SentrySDK.configureScope { $0.setTag(value: value, key: key) }
    }

    private func makeException(
        type: String,
        message: String?,
        stackAddresses: [KotlinLong],
        isCrash: Bool
    ) -> Exception {
        let frames = stackAddresses.reversed().map { address -> Frame in
            let frame = Frame()
            frame.instructionAddress = String(format: "0x%016llx", UInt64(bitPattern: address.int64Value))
            return frame
        }
        let exception = Exception(value: message, type: type)
        exception.stacktrace = SentryStacktrace(frames: frames, registers: [:])
        let mechanism = Mechanism(type: "generic")
        mechanism.handled = NSNumber(value: !isCrash)
        exception.mechanism = mechanism
        return exception
    }

    private static func isKotlinTerminationCrash(_ event: Event) -> Bool {
        event.level == .fatal && event.tags?[kotlinCrashTag] != nil
    }
}
