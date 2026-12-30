@testable import OnboardingUI
import SwiftUI
import XCTest

@MainActor
final class OnboardingScreenBehaviorTest: XCTestCase {
    func test_probe() {
        let model = ScreenModel(OnboardingPreviewSamples.state(.privacy))
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 390, height: 844))
        window.rootViewController = UIHostingController(rootView: ScreenHost(model: model))
        window.makeKeyAndVisible()
        RunLoop.main.run(until: Date(timeIntervalSinceNow: 0.5))
        dump(window, 0)
        for y in stride(from: 20, to: 844, by: 60) {
            print("HIT", y, window.hitTest(CGPoint(x: 195, y: y), with: nil).map { String(describing: type(of: $0)) } ?? "nil")
        }
        model.state = OnboardingPreviewSamples.state(.signIn)
        for _ in 0 ..< 12 {
            RunLoop.main.run(until: Date(timeIntervalSinceNow: 0.05))
            print("SLIDE", window.hitTest(CGPoint(x: 195, y: 700), with: nil).map { String(describing: type(of: $0)) } ?? "nil")
        }
        dump(window, 0)
    }

    private func dump(_ element: NSObject, _ depth: Int) {
        let pad = String(repeating: " ", count: depth)
        print("AX", pad, type(of: element), element.accessibilityLabel ?? "-", (element as? UIAccessibilityIdentification)?.accessibilityIdentifier ?? "-", element.accessibilityFrame, element.accessibilityElements?.count ?? -1)
        for child in element.accessibilityElements ?? [] {
            if let child = child as? NSObject {
                dump(child, depth + 1)
            }
        }
        if let view = element as? UIView {
            view.subviews.forEach { dump($0, depth + 1) }
        }
    }
}

private final class ScreenModel: ObservableObject {
    @Published var state: OnboardingScreen<OnboardingPreviewTheme>.State
    var actions: [OnboardingScreen<OnboardingPreviewTheme>.Action] = []

    init(_ state: OnboardingScreen<OnboardingPreviewTheme>.State) {
        self.state = state
    }
}

private struct ScreenHost: View {
    @ObservedObject var model: ScreenModel

    var body: some View {
        OnboardingScreen(state: model.state, labels: OnboardingPreviewSamples.labels) { model.actions.append($0) }
    }
}
