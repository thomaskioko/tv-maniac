import DesignSystem
import SwiftUI

public struct RefreshButton: View {
    @Environment(\.appTheme) private var appTheme

    private let isRefreshing: Bool
    private let refreshLabel: String
    private let refreshingLabel: String
    private let onRefresh: () -> Void

    public init(
        isRefreshing: Bool,
        refreshLabel: String,
        refreshingLabel: String,
        onRefresh: @escaping () -> Void
    ) {
        self.isRefreshing = isRefreshing
        self.refreshLabel = refreshLabel
        self.refreshingLabel = refreshingLabel
        self.onRefresh = onRefresh
    }

    public var body: some View {
        Button(action: onRefresh) {
            if isRefreshing {
                ProgressView()
            } else {
                Image(systemName: "arrow.clockwise")
            }
        }
        .tint(appTheme.colors.onSurface)
        .disabled(isRefreshing)
        .accessibilityLabel(isRefreshing ? refreshingLabel : refreshLabel)
    }
}

#Preview {
    HStack {
        RefreshButton(isRefreshing: false, refreshLabel: "Refresh", refreshingLabel: "Refreshing", onRefresh: {})
        RefreshButton(isRefreshing: true, refreshLabel: "Refresh", refreshingLabel: "Refreshing", onRefresh: {})
    }
    .appPreview()
}
