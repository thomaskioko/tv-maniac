import Components
import DesignSystem
import SwiftUI

public struct WhatsNewScreen: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @ScaledMetric(relativeTo: .subheadline) private var titleScalePercent: CGFloat = 100

    private let state: State
    private let tags: Tags
    private let onDismiss: () -> Void

    public init(state: State, tags: Tags = Tags(), onDismiss: @escaping () -> Void = {}) {
        self.state = state
        self.tags = tags
        self.onDismiss = onDismiss
    }

    public var body: some View {
        VStack(spacing: 0) {
            closeButton

            ScrollView {
                VStack(alignment: .leading, spacing: theme.spacing.large) {
                    header
                        .padding(.vertical, theme.spacing.large)

                    ForEach(state.highlights) { highlight in
                        highlightRow(highlight)
                    }

                    if dynamicTypeSize.isAccessibilitySize {
                        settingsHint
                            .frame(maxWidth: .infinity)
                    }
                }
                .padding(.horizontal, theme.spacing.large)
            }

            footer
        }
        .frame(maxWidth: DimensionConstants.maxContentWidth)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(theme.colors.background)
        .screenTag(tags.screen)
    }

    private var closeButton: some View {
        let targetInset = (DimensionConstants.closeTargetSize - DimensionConstants.closeCircleSize) / 2

        return CircularButton(
            iconName: "xmark",
            width: DimensionConstants.closeCircleSize,
            height: DimensionConstants.closeCircleSize,
            containerColor: theme.colors.onSurface.opacity(0.12),
            minTargetSize: DimensionConstants.closeTargetSize,
            action: onDismiss
        )
        .accessibilityLabel(state.closeLabel)
        .testTag(tags.closeButton)
        .frame(maxWidth: .infinity, alignment: .trailing)
        .padding(.horizontal, theme.spacing.large - targetInset)
        .padding(.vertical, theme.spacing.xxSmall)
    }

    private var header: some View {
        VStack(spacing: theme.spacing.xxSmall) {
            Text(state.title)
                .textStyle(theme.typography.headlineMedium)
                .foregroundStyle(theme.colors.onSurface)
                .accessibilityAddTraits(.isHeader)

            Text(state.version)
                .textStyle(theme.typography.bodySmall)
                .foregroundStyle(theme.colors.onSurfaceVariant)
        }
        .multilineTextAlignment(.center)
        .frame(maxWidth: .infinity)
    }

    private func highlightRow(_ highlight: Highlight) -> some View {
        let layout = dynamicTypeSize.isAccessibilitySize
            ? AnyLayout(VStackLayout(alignment: .leading, spacing: theme.spacing.xxSmall))
            : AnyLayout(HStackLayout(alignment: .firstTextBaseline, spacing: theme.spacing.medium))
        let halfCapHeight = theme.typography.titleMedium.capHeight * titleScalePercent / 200

        return layout {
            Image(systemName: "list.bullet")
                .textStyle(theme.typography.titleLarge)
                .foregroundStyle(theme.colors.accent)
                .accessibilityHidden(true)
                .alignmentGuide(.firstTextBaseline) { $0[VerticalAlignment.center] + halfCapHeight }

            VStack(alignment: .leading, spacing: theme.spacing.xxxSmall) {
                Text(highlight.title)
                    .textStyle(theme.typography.titleMedium)
                    .foregroundStyle(theme.colors.onSurface)

                Text(highlight.subtitle)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(theme.colors.onSurfaceVariant)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
        .testTag(tags.highlight(highlight.id))
    }

    private var footer: some View {
        VStack(spacing: theme.spacing.xSmall) {
            Button(action: onDismiss) {
                Text(state.continueLabel)
                    .frame(maxWidth: .infinity, minHeight: theme.spacing.large)
            }
            .buttonStyle(AppPrimaryButtonStyle())
            .testTag(tags.continueButton)

            if !dynamicTypeSize.isAccessibilitySize {
                settingsHint
            }
        }
        .padding(.horizontal, theme.spacing.large)
        .padding(.top, theme.spacing.large)
        .padding(.bottom, theme.spacing.medium)
    }

    @ViewBuilder
    private var settingsHint: some View {
        if !state.settingsHint.isEmpty {
            Text(state.settingsHint)
                .textStyle(theme.typography.bodySmall)
                .foregroundStyle(theme.colors.onSurfaceVariant)
                .multilineTextAlignment(.center)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}

private enum DimensionConstants {
    static let maxContentWidth: CGFloat = 500
    static let closeCircleSize: CGFloat = 40
    static let closeTargetSize: CGFloat = 44
}

public extension WhatsNewScreen {
    struct Highlight: Identifiable, Equatable {
        public let id: Int
        public let title: String
        public let subtitle: String

        public init(id: Int, title: String, subtitle: String) {
            self.id = id
            self.title = title
            self.subtitle = subtitle
        }
    }

    struct State: Equatable {
        public let title: String
        public let version: String
        public let highlights: [Highlight]
        public let continueLabel: String
        public let settingsHint: String
        public let closeLabel: String

        public init(
            title: String,
            version: String,
            highlights: [Highlight],
            continueLabel: String,
            settingsHint: String = "",
            closeLabel: String
        ) {
            self.title = title
            self.version = version
            self.highlights = highlights
            self.continueLabel = continueLabel
            self.settingsHint = settingsHint
            self.closeLabel = closeLabel
        }
    }

    struct Tags {
        public let screen: String?
        public let closeButton: String?
        public let continueButton: String?
        public let highlight: (Int) -> String?

        public init(
            screen: String? = nil,
            closeButton: String? = nil,
            continueButton: String? = nil,
            highlight: @escaping (Int) -> String? = { _ in nil }
        ) {
            self.screen = screen
            self.closeButton = closeButton
            self.continueButton = continueButton
            self.highlight = highlight
        }
    }
}
