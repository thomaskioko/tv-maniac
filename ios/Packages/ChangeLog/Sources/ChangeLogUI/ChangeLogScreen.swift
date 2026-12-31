import Components
import DesignSystem
import SwiftUI

public struct ChangeLogScreen: View {
    @Environment(\.appTheme) private var theme

    private let state: State
    private let tags: Tags
    private let onBack: () -> Void

    public init(state: State, tags: Tags = Tags(), onBack: @escaping () -> Void = {}) {
        self.state = state
        self.tags = tags
        self.onBack = onBack
    }

    public var body: some View {
        ScrollView {
            ChangeLogTimeline(releases: state.releases, tags: tags)
                .padding(theme.spacing.medium)
                .frame(maxWidth: DimensionConstants.maxContentWidth)
                .frame(maxWidth: .infinity)
        }
        .testTag(tags.list)
        .navigationBarTitleDisplayMode(.inline)
        .navigationBarBackButtonHidden(true)
        .swipeBackGesture(onSwipe: onBack)
        .appScreen()
        .navigationTitle(state.title)
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button(action: onBack) {
                    Image(systemName: "chevron.left")
                }
                .tint(theme.colors.onSurface)
                .accessibilityLabel(state.backLabel)
                .testTag(tags.backButton)
            }
        }
        .screenTag(tags.screen)
    }
}

private enum DimensionConstants {
    static let maxContentWidth: CGFloat = 500
}
