import DesignSystem
import SwiftUI

struct WatchHistorySection: View {
    @Environment(\.appTheme) private var theme

    let watchHistory: [EpisodeWatch]
    let canWatchAgain: Bool
    let labels: EpisodeDetailsLabels
    let tags: EpisodeDetailsTags
    let onAction: (EpisodeDetailsScreenAction) -> Void

    var body: some View {
        if !watchHistory.isEmpty || canWatchAgain {
            VStack(spacing: 0) {
                EpisodeSectionTitle(title: labels.watchHistory)
                    .padding(.horizontal, theme.spacing.medium)
                    .padding(.vertical, theme.spacing.xxSmall)

                ForEach(watchHistory) { watch in
                    row(watch)
                }

                if canWatchAgain {
                    watchAgainRow
                }
            }
            .padding(.vertical, theme.spacing.xSmall)
            .background(theme.colors.surfaceVariant, in: RoundedRectangle(cornerRadius: theme.shapes.medium))
            .padding(.horizontal, theme.spacing.medium)
        }
    }

    private func row(_ watch: EpisodeWatch) -> some View {
        HStack(spacing: theme.spacing.xSmall) {
            VStack(alignment: .leading, spacing: 0) {
                Text(watch.label)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(.appOnSurface)

                Text(watch.date)
                    .textStyle(theme.typography.bodySmall)
                    .foregroundStyle(.appOnSurfaceVariant)
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            Menu {
                if watch.canChangeDate {
                    Button(labels.changeDate) { onAction(.changeDate) }
                }
                Button(labels.removeFromHistory, role: .destructive) { onAction(.removeWatch) }
            } label: {
                Image(systemName: "ellipsis")
                    .foregroundStyle(.appOnSurface)
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .accessibilityLabel(labels.more)
            .testTag(tags.watchMenuButton(watch.id))
        }
        .frame(minHeight: theme.spacing.xxLarge)
        .padding(.leading, theme.spacing.medium)
        .padding(.trailing, theme.spacing.xxSmall)
    }

    private var watchAgainRow: some View {
        Button(action: { onAction(.watchAgain) }) {
            HStack(spacing: theme.spacing.xSmall) {
                Image(systemName: "arrow.counterclockwise")
                    .accessibilityHidden(true)

                Text(labels.watchAgain)
            }
            .textStyle(theme.typography.labelLarge)
            .foregroundStyle(theme.colors.secondary)
            .frame(maxWidth: .infinity, minHeight: theme.spacing.xxLarge, alignment: .leading)
            .padding(.horizontal, theme.spacing.medium)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

#if DEBUG
    #Preview {
        WatchHistorySection(
            watchHistory: .preview,
            canWatchAgain: true,
            labels: .preview,
            tags: EpisodeDetailsTags(),
            onAction: { _ in }
        )
    }
#endif
