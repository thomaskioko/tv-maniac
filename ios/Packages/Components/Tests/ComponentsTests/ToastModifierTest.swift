import Components
import SwiftUI
import XCTest

@MainActor
final class ToastModifierTest: XCTestCase {
    func test_shouldCloseTheToastGivenItWasSetBeforeTheViewAppeared() {
        let closed = expectation(description: "The toast closes by itself")
        let holder = ToastHolder(
            toast: Toast(type: .error, message: "Couldn't load shows.", duration: 0.2),
            onClose: { closed.fulfill() }
        )
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 400, height: 800))
        window.rootViewController = UIHostingController(rootView: ToastHost(holder: holder))
        window.makeKeyAndVisible()

        wait(for: [closed], timeout: 3)

        XCTAssertNil(holder.toast)
    }
}

@MainActor
private final class ToastHolder: ObservableObject {
    @Published var toast: Toast? {
        didSet {
            if toast == nil {
                onClose()
            }
        }
    }

    private let onClose: () -> Void

    init(toast: Toast, onClose: @escaping () -> Void) {
        self.toast = toast
        self.onClose = onClose
    }
}

private struct ToastHost: View {
    @ObservedObject var holder: ToastHolder

    var body: some View {
        Color.clear.toastView(toast: $holder.toast)
    }
}
