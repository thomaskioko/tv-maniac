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
    let isRequested: Bool
    let isRationaleShown: Bool
    let onRequest: () -> Void

    func body(content: Content) -> some View {
        content
            .onChange(of: isRequested) { _, _ in requestIfNeeded() }
            .onChange(of: isRationaleShown) { _, _ in requestIfNeeded() }
    }

    private func requestIfNeeded() {
        guard isRequested, !isRationaleShown else { return }
        onRequest()
    }
}
