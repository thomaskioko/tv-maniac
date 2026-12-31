import DesignSystem
import SwiftUI

struct ChangeLogTimeline: View {
    @Environment(\.appTheme) private var theme

    let releases: [ChangeLogScreen.Release]
    let tags: ChangeLogScreen.Tags

    var body: some View {
        LazyVStack(alignment: .leading, spacing: 0) {
            ForEach(Array(releases.enumerated()), id: \.element.id) { index, release in
                releaseItem(release, isFirst: index == 0, isLast: index == releases.count - 1)
            }
        }
    }

    private func releaseItem(_ release: ChangeLogScreen.Release, isFirst: Bool, isLast: Bool) -> some View {
        VStack(alignment: .leading, spacing: theme.spacing.medium) {
            releaseHeader(release)

            ForEach(release.changes) { change in
                changeItem(change)
                    .testTag(tags.change(release.id, change.id))
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.leading, DimensionConstants.railWidth + theme.spacing.small)
        .padding(.bottom, isLast ? 0 : theme.spacing.large)
        .backgroundPreferenceValue(VersionCentreKey.self) { anchor in
            GeometryReader { proxy in
                if let anchor {
                    rail(dotCentre: proxy[anchor].y, isFirst: isFirst, isLast: isLast)
                }
            }
            .accessibilityHidden(true)
        }
    }

    private func releaseHeader(_ release: ChangeLogScreen.Release) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            ViewThatFits(in: .horizontal) {
                HStack(spacing: theme.spacing.xSmall) {
                    version(release.version)
                    latestLabel(release.latestLabel)
                }
                VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
                    version(release.version)
                    latestLabel(release.latestLabel)
                }
            }

            Text(release.date)
                .textStyle(theme.typography.bodySmall)
                .foregroundStyle(theme.colors.onSurfaceVariant)
        }
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isHeader)
        .testTag(tags.release(release.id))
    }

    private func version(_ text: String) -> some View {
        Text(text)
            .textStyle(theme.typography.titleLarge)
            .foregroundStyle(theme.colors.onSurface)
            .anchorPreference(key: VersionCentreKey.self, value: .center) { $0 }
    }

    @ViewBuilder
    private func latestLabel(_ text: String?) -> some View {
        if let text {
            label(text, colors: LabelColors(container: theme.colors.onSurface, content: theme.colors.background))
        }
    }

    private func changeItem(_ change: ChangeLogScreen.Change) -> some View {
        VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
            label(change.kindLabel, colors: change.kind.labelColors(in: theme.colors))

            Text(change.title)
                .textStyle(theme.typography.titleMedium)
                .foregroundStyle(theme.colors.onSurface)

            Text(change.subtitle)
                .textStyle(theme.typography.bodyMedium)
                .foregroundStyle(theme.colors.onSurfaceVariant)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
    }

    private func label(_ text: String, colors: LabelColors) -> some View {
        Text(text)
            .textStyle(theme.typography.labelSmall)
            .foregroundStyle(colors.content)
            .padding(.horizontal, theme.spacing.xSmall)
            .padding(.vertical, theme.spacing.xxSmall)
            .background(colors.container, in: RoundedRectangle(cornerRadius: theme.shapes.small))
    }

    private func rail(dotCentre: CGFloat, isFirst: Bool, isLast: Bool) -> some View {
        ZStack(alignment: .top) {
            Rectangle()
                .fill(theme.colors.onSurfaceVariant.opacity(DimensionConstants.lineOpacity))
                .frame(width: DimensionConstants.lineWidth)
                .padding(.top, isFirst ? dotCentre : 0)
                .frame(maxHeight: isLast ? dotCentre : .infinity)

            Circle()
                .fill(isFirst ? theme.colors.accent : theme.colors.background)
                .overlay {
                    if !isFirst {
                        Circle().stroke(theme.colors.onSurfaceVariant, lineWidth: DimensionConstants.lineWidth)
                    }
                }
                .frame(width: DimensionConstants.dotSize, height: DimensionConstants.dotSize)
                .offset(y: dotCentre - DimensionConstants.dotSize / 2)
        }
        .frame(width: DimensionConstants.railWidth)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
    }
}

private enum DimensionConstants {
    static let railWidth: CGFloat = 16
    static let dotSize: CGFloat = 12
    static let lineWidth: CGFloat = 2
    static let lineOpacity = 0.4
}

private struct VersionCentreKey: PreferenceKey {
    static let defaultValue: Anchor<CGPoint>? = nil

    static func reduce(value: inout Anchor<CGPoint>?, nextValue: () -> Anchor<CGPoint>?) {
        value = value ?? nextValue()
    }
}

extension ChangeLogScreen.Kind {
    func labelColors(in colors: TvManiacColorScheme) -> LabelColors {
        switch self {
        case .new: colors.greenLabel
        case .improved: colors.blueLabel
        case .fixed: colors.orangeLabel
        }
    }
}
