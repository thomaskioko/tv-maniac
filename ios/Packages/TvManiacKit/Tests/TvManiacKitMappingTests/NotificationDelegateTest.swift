import TvManiac
@testable import TvManiacKit
import XCTest

final class NotificationDelegateTest: XCTestCase {
    private let notification: [AnyHashable: Any] = [
        "show_id": NSNumber(value: Int64(1396)),
        "season_number": NSNumber(value: Int64(1)),
        "episode_number": NSNumber(value: Int64(2)),
    ]
    private let episode: DeepLink = .Episode(showId: 1396, seasonNumber: 1, episodeNumber: 2)
    private let show: DeepLink = .ShowDetails(showId: 1396, forceRefresh: false)

    private var delegate = NotificationDelegate()
    private var opened: [DeepLink?] = []

    override func setUp() {
        super.setUp()
        delegate = NotificationDelegate()
        opened = []
    }

    func test_shouldOpenTheEpisodeGivenATapOnItsNotification() {
        becomeReady()

        delegate.handleNotificationTap(userInfo: notification)

        XCTAssertEqual(opened, [episode])
    }

    func test_shouldOpenTheShowGivenANotificationWithNoEpisodeNumber() {
        becomeReady()

        delegate.handleNotificationTap(userInfo: notification.filter { $0.key != AnyHashable("episode_number") })
        delegate.handleNotificationTap(userInfo: notification.filter { $0.key != AnyHashable("season_number") })

        XCTAssertEqual(opened, [show, show])
    }

    func test_shouldOpenNoShowGivenANotificationWithNoShowId() {
        becomeReady()

        delegate.handleNotificationTap(userInfo: [:])

        XCTAssertEqual(opened, [nil])
    }

    func test_shouldOpenTheEpisodeOnceGivenATapThatStartedTheApp() {
        delegate.handleNotificationTap(userInfo: notification)
        XCTAssertEqual(opened, [])

        becomeReady()
        becomeReady()

        XCTAssertEqual(opened, [episode])
    }

    func test_shouldOpenOnTheMainThreadGivenATapThatArrivesOnAnotherThread() {
        let handled = expectation(description: "handled")
        var openedOnMain: [Bool] = []
        delegate.setOpener { _ in openedOnMain.append(Thread.isMainThread) }

        DispatchQueue.global().async { [delegate, notification] in
            delegate.receiveTap(userInfo: notification) { handled.fulfill() }
        }

        wait(for: [handled], timeout: 5)
        XCTAssertEqual(openedOnMain, [true])
    }

    private func becomeReady() {
        delegate.setOpener { [unowned self] in opened.append($0) }
    }
}
