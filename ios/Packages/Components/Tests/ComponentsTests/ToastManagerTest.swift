import Components
import XCTest

@MainActor
final class ToastManagerTest: XCTestCase {
    func test_should_run_on_dismiss_once_given_dismiss_closes_the_toast() {
        let toastManager = ToastManager()
        var dismissCount = 0
        toastManager.show(
            type: .error,
            title: "",
            message: "Sync failed",
            duration: 0,
            onDismiss: { dismissCount += 1 }
        )

        toastManager.dismiss()

        XCTAssertEqual(dismissCount, 1)
        XCTAssertNil(toastManager.toast)
    }

    func test_should_run_on_dismiss_once_given_the_timer_closes_the_toast() async {
        let toastManager = ToastManager()
        let dismissed = expectation(description: "on dismiss ran")
        toastManager.show(
            type: .error,
            title: "",
            message: "Sync failed",
            duration: 0.05,
            onDismiss: { dismissed.fulfill() }
        )

        await fulfillment(of: [dismissed], timeout: 2)

        XCTAssertNil(toastManager.toast)
    }

    func test_should_run_on_dismiss_once_given_another_toast_takes_its_place() {
        let toastManager = ToastManager()
        var dismissCount = 0
        toastManager.show(
            type: .error,
            title: "",
            message: "Sync failed",
            duration: 0,
            onDismiss: { dismissCount += 1 }
        )

        toastManager.showError(title: "Profile", message: "Could not load")
        XCTAssertEqual(dismissCount, 1)

        toastManager.dismiss()

        XCTAssertEqual(dismissCount, 1)
        XCTAssertNil(toastManager.toast)
    }
}
