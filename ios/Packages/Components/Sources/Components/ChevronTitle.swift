import DesignSystem
import SwiftUI

public struct ChevronTitle: View {
    @Environment(\.appTheme) private var theme

    private let title: String
    private let subtitle: String?
    private let chevronStyle: ChevronStyle
    private let moreTag: String?
    private let action: () -> Void

    public init(
        title: String,
        subtitle: String? = nil,
        chevronStyle: ChevronStyle = .none,
        moreTag: String? = nil,
        action: @escaping () -> Void = {}
    ) {
        self.title = title
        self.subtitle = subtitle
        self.chevronStyle = chevronStyle
        self.moreTag = moreTag
        self.action = action
    }

    public var body: some View {
        HStack(alignment: .firstTextBaseline) {
            titleSubtitleView

            Spacer()

            chevronView
        }
        .padding(.horizontal, theme.spacing.medium)
    }

    private var titleSubtitleView: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(title)
                .textStyle(theme.typography.titleMedium)

            if let subtitle {
                Text(subtitle)
                    .textStyle(theme.typography.labelMedium)
                    .foregroundStyle(theme.colors.onSurfaceVariant)
            }
        }
        .accessibilityElement(children: .combine)
    }

    @ViewBuilder
    private var chevronView: some View {
        if case let .withTitle(title) = chevronStyle {
            chevronButton(title: title)
        }
    }

    private func chevronButton(title: String) -> some View {
        Button(action: action) {
            HStack(spacing: theme.spacing.xxSmall) {
                Text(title)
                    .textStyle(theme.typography.bodyMedium)

                Image(systemName: "chevron.right")
                    .textStyle(theme.typography.bodyMedium)
            }
            .padding(.vertical, theme.spacing.medium)
            .contentShape(Rectangle())
        }
        .padding(.vertical, -theme.spacing.medium)
        .foregroundStyle(theme.colors.onSurfaceVariant)
        .testTag(moreTag)
    }
}

public enum ChevronStyle {
    case none
    case withTitle(String)
}

#Preview {
    VStack {
        ChevronTitle(title: "Coming Soon")
        ChevronTitle(title: "Coming Soon", chevronStyle: .withTitle("See All"))
        ChevronTitle(title: "Coming Soon", subtitle: "From Watchlist")
        ChevronTitle(title: "Coming Soon", subtitle: "From Watchlist", chevronStyle: .withTitle("See All"))
    }
}
