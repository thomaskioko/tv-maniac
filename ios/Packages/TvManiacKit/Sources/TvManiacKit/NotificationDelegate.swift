import TvManiac
import UserNotifications

public class NotificationDelegate: NSObject, UNUserNotificationCenterDelegate {
    private var open: ((DeepLink?) -> Void)?
    private var pendingTap: [AnyHashable: Any]?

    override public init() {
        super.init()
    }

    public func setRootPresenter(_ presenter: RootPresenter) {
        setOpener { [weak presenter] destination in
            if let destination {
                presenter?.onDeepLink(destination: destination)
            } else {
                presenter?.homeTabs.onMyShowsClicked()
            }
        }
    }

    func setOpener(_ opener: @escaping (DeepLink?) -> Void) {
        open = opener
        if let userInfo = pendingTap {
            pendingTap = nil
            handleNotificationTap(userInfo: userInfo)
        }
    }

    public func userNotificationCenter(
        _: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        receiveTap(userInfo: response.notification.request.content.userInfo, completionHandler: completionHandler)
    }

    public func userNotificationCenter(
        _: UNUserNotificationCenter,
        willPresent _: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .sound, .list])
    }

    func receiveTap(userInfo: [AnyHashable: Any], completionHandler: @escaping () -> Void) {
        DispatchQueue.main.async {
            self.handleNotificationTap(userInfo: userInfo)
            completionHandler()
        }
    }

    func handleNotificationTap(userInfo: [AnyHashable: Any]) {
        guard let open else {
            pendingTap = userInfo
            return
        }

        open(destination(for: userInfo))
    }

    private func destination(for userInfo: [AnyHashable: Any]) -> DeepLink? {
        func number(_ key: String) -> Int64? {
            (userInfo[key] as? NSNumber)?.int64Value
        }

        guard let showId = number("show_id") else { return nil }

        guard let seasonNumber = number("season_number"), let episodeNumber = number("episode_number") else {
            return DeepLink.ShowDetails(showId: showId, forceRefresh: false)
        }

        return DeepLink.Episode(showId: showId, seasonNumber: seasonNumber, episodeNumber: episodeNumber)
    }
}
