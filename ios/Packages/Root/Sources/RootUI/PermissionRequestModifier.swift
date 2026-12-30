import SwiftUI

public extension View {
    func requestPermission(
        isRequested: Bool,
        isRationaleShown: Bool,
        onRequest: @escaping () -> Void
    ) -> some View {
        modifier(
            PermissionRequestModifier(
                isRequested: isRequested,
                isRationaleShown: isRationaleShown,
                onRequest: onRequest
            )
        )
    }
}

private struct PermissionRequestModifier: ViewModifier {
    @State private var hasAsked = false

    let isRequested: Bool
    let isRationaleShown: Bool
    let onRequest: () -> Void

    func body(content: Content) -> some View {
        content
            .onChange(of: [isRequested, isRationaleShown], initial: true) { _, _ in requestIfNeeded() }
    }

    private func requestIfNeeded() {
        guard isRequested else {
            hasAsked = false
            return
        }
        guard !isRationaleShown, !hasAsked else { return }
        hasAsked = true
        onRequest()
    }
}
