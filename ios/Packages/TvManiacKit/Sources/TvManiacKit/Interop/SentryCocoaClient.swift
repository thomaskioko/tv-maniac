import CoreKit
import TvManiac

/// Converts Kotlin-specific types at the framework boundary.
public final class SentryCocoaClient: SentryCocoaBridge {
    private let client = SentryClient()

    public init() {}

    public func start(dsn: String, environment: String) {
        client.start(dsn: dsn, environment: environment)
    }

    public func close() {
        client.close()
    }

    public func captureException(
        type: String,
        message: String?,
        stackAddresses: [KotlinLong],
        tags: [String: String],
        isCrash: Bool
    ) {
        client.captureException(
            type: type,
            message: message,
            stackAddresses: stackAddresses.map(\.int64Value),
            tags: tags,
            isCrash: isCrash
        )
    }

    public func addBreadcrumb(message: String) {
        client.addBreadcrumb(message: message)
    }

    public func setTag(key: String, value: String) {
        client.setTag(key: key, value: value)
    }
}
