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
            VStack(spacing: theme.spacing.xSmall) {
                HStack(spacing: theme.spacing.small) {
                    EpisodeIconTile(systemName: "clock", fill: theme.colors.accent.opacity(EpisodeLook.accentTint))

                    EpisodeSectionTitle(title: labels.watchHistory)
                }

                ForEach(watchHistory) { watch in
                    row(watch)
                }

                if canWatchAgain {
                    watchAgainRow
                }
            }
            .padding(theme.spacing.medium)
            .episodeCard()
            .padding(.horizontal, theme.spacing.medium)
        }
    }

    private func row(_ watch: EpisodeWatch) -> some View {
        HStack(spacing: theme.spacing.xSmall) {
            VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
                Text(watch.label)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(.appOnSurface)

                Text(watch.date)
                    .textStyle(theme.typography.bodySmall)
                    .foregroundStyle(EpisodeLook.mutedText(for: theme))
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            Menu {
                if watch.canChangeDate {
                    Button(labels.changeDate) { onAction(.changeDate) }
                        .testTag(tags.changeDate)
                }
                Button(labels.removeFromHistory, role: .destructive) { onAction(.removeWatch) }
                    .testTag(tags.removeWatch)
            } label: {
                Image(systemName: "ellipsis")
                    .foregroundStyle(.appOnSurface)
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .accessibilityLabel(labels.more)
            .testTag(tags.watchMenuButton(watch.id))
        }
        .padding(.vertical, theme.spacing.xSmall)
        .padding(.leading, theme.spacing.small)
        .padding(.trailing, theme.spacing.xxSmall)
        .overlay(
            RoundedRectangle(cornerRadius: theme.shapes.medium)
                .strokeBorder(theme.colors.onSurface.opacity(EpisodeLook.faintBorder), lineWidth: 1)
        )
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
            .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
            .padding(.horizontal, theme.spacing.small)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .testTag(tags.watchAgain)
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
