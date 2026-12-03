import Foundation
@_spi(Private) import Sentry
import TvManiac

public final class SentryCocoaClient: SentryCocoaBridge {
    private let eventFilter = SentryEventFilter { event in
        let envelope = SentryEnvelope(id: event.eventId, singleItem: SentryEnvelopeItem(event: event))
        SentrySDK.internal.envelope.store(envelope)
    }

    public init() {}

    public func start(dsn: String, environment: String) {
        SentrySDK.start { options in
            options.dsn = dsn
            options.environment = environment
            options.sendDefaultPii = false
            options.attachScreenshot = false
            options.attachViewHierarchy = false
            options.enableCaptureFailedRequests = false
            options.enableNetworkBreadcrumbs = false
            options.tracePropagationTargets = []
            options.sessionReplay.sessionSampleRate = 0
            options.sessionReplay.onErrorSampleRate = 0
            options.beforeBreadcrumb = { breadcrumb in
                breadcrumb.category == "http" ? nil : breadcrumb
            }
            options.beforeSend = { [eventFilter = self.eventFilter] event in
                eventFilter.beforeSend(event)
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
        let event = SentryEvents.makeEvent(
            type: type,
            message: message,
            stackAddresses: stackAddresses.map(\.int64Value),
            tags: tags,
            isCrash: isCrash
        )
        guard isCrash else {
            SentrySDK.capture(event: event)
            return
        }

        eventFilter.expectCrash(event)
        SentrySDK.capture(event: event)
        if eventFilter.takeStoredCrash() {
            SentrySDK.configureScope { $0.setTag(value: "true", key: SentryEvents.kotlinCrashTag) }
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
}
