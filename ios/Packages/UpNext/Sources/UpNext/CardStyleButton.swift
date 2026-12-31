import Components
import DesignSystem
import Models
import SwiftUI

struct CardStyleButton: View {
    @Environment(\.appTheme) private var theme

    let cardStyle: SwiftEpisodeCardStyle
    let label: String
    let testTag: String?
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: nextStyleIcon)
                .dynamicTypeSize(...DynamicTypeSize.xxxLarge)
                .frame(width: DimensionConstants.touchTarget, height: DimensionConstants.touchTarget)
                .contentShape(Rectangle())
        }
        .foregroundStyle(.appOnSurface)
        .accessibilityLabel(label)
        .testTag(testTag)
        .padding(.trailing, theme.spacing.xxSmall)
    }

    private var nextStyleIcon: String {
        switch cardStyle {
        case .detailed: "list.bullet"
        case .compact: "photo"
        case .poster: "rectangle.grid.2x2"
        }
    }
}

private enum DimensionConstants {
    static let touchTarget: CGFloat = 44
}
