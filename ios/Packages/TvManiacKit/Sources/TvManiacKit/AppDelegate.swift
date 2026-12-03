import Components
import CoreKit
import DesignSystem
import SwiftUI
import TvManiac
import UIKit
import UserNotifications

public class AppDelegate: NSObject, UIApplicationDelegate, ObservableObject {
    public lazy var appGraph: IosApplicationGraph = IosApplicationGraphCompanion.shared.create(
        isDebug: Self.isDebugBuild,
        remoteConfigBridge: Self.makeRemoteConfigBridge(),
        widgetManager: IosWidgetManager(),
        crashlyticsConfiguration: FirebaseCrashlyticsConfiguration(isConfigured: Self.hasFirebaseConfiguration),
        sentryCocoaBridge: SentryCocoaClient()
    )

    public lazy var logger = appGraph.logger

    public private(set) var notificationDelegate: NotificationDelegate?

    public var isDebug: Bool {
        appGraph.debugConfig.isDebug
    }

    private static var isDebugBuild: Bool {
        #if DEBUG
            true
        #else
            false
        #endif
    }

    private static var hasFirebaseConfiguration: Bool {
        Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil
    }

    private static func makeRemoteConfigBridge() -> RemoteConfigBridge {
        guard hasFirebaseConfiguration else {
            return NoOpRemoteConfigBridge()
        }
        return FirebaseRemoteConfigBridge()
    }

    override public init() {
        super.init()
        if Self.hasFirebaseConfiguration {
            FirebaseSetup.configure()
        }
        ImageCacheManager.configure()
        // Force IosTaskScheduler construction so BGTask handlers are registered
        // synchronously during app launch — Apple silently discards late registrations.
        _ = appGraph.backgroundTaskScheduler
        appGraph.initializers.initialize()
        setupNotifications()
        setupNotificationDelegate()

        let logBridge = KmpLoggerBridge(appGraph.logger)
        MemoryMonitor.shared.setLogger(logBridge)
        DefaultDiagnosticLogger.shared.setLogger(logBridge)
        MemoryMonitor.shared.setDiagnosticLogger(DefaultDiagnosticLogger.shared)
        MemoryMonitor.shared.setDebugEnabled(appGraph.debugConfig.isDebug)
        MemoryMonitor.shared.logMemoryState(event: "AppDelegate.init")
    }

    private func setupNotificationDelegate() {
        notificationDelegate = NotificationDelegate()
        UNUserNotificationCenter.current().delegate = notificationDelegate
    }

    public func configureNotificationDelegate(rootPresenter: RootPresenter) {
        notificationDelegate?.setRootPresenter(rootPresenter)
    }

    private func setupNotifications() {
        NotificationCenter.default.addObserver(
            self,
            selector: #selector(handleMemoryWarning),
            name: UIApplication.didReceiveMemoryWarningNotification,
            object: nil
        )

        NotificationCenter.default.addObserver(
            self,
            selector: #selector(applicationDidEnterBackground),
            name: UIApplication.didEnterBackgroundNotification,
            object: nil
        )

        NotificationCenter.default.addObserver(
            self,
            selector: #selector(applicationWillEnterForeground),
            name: UIApplication.willEnterForegroundNotification,
            object: nil
        )
    }

    @objc private func handleMemoryWarning() {
        let level = MemoryMonitor.shared.recordMemoryWarning()
        logger.debug(
            message: "[Memory] Warning #\(level) — \(SystemMemory.memoryUsageDescription)"
        )
        ImageCacheManager.handleMemoryWarning(escalationLevel: level)
    }

    @objc private func applicationDidEnterBackground() {
        MemoryMonitor.shared.logMemoryState(event: "didEnterBackground")
        ImageCacheManager.clearMemoryCache()
        MemoryMonitor.shared.stop()
        DefaultDiagnosticLogger.shared.logBreadcrumb(
            category: "lifecycle",
            message: "App entered background — caches cleared"
        )
        logger.debug(message: "[Memory] Background — cleared memory caches")

        appGraph.backgroundTaskScheduler.rescheduleBackgroundTask()
    }

    @objc private func applicationWillEnterForeground() {
        MemoryMonitor.shared.resetWarningEscalation()
        MemoryMonitor.shared.start()
        MemoryMonitor.shared.logMemoryState(event: "willEnterForeground")
        DefaultDiagnosticLogger.shared.logBreadcrumb(
            category: "lifecycle",
            message: "App entering foreground"
        )
    }

    deinit {
        NotificationCenter.default.removeObserver(self)
    }
}
