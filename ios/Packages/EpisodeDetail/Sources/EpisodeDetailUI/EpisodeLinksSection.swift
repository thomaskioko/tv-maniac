import DesignSystem
import SwiftUI

struct EpisodeLinksSection: View {
    @Environment(\.appTheme) private var theme

    let seasonLink: String
    let adjacentSeason: String?
    let tags: EpisodeDetailsTags
    let onAction: (EpisodeDetailsScreenAction) -> Void

    var body: some View {
        VStack(spacing: theme.spacing.xSmall) {
            if !seasonLink.isEmpty {
                seasonRow
            }

            if let adjacentSeason {
                adjacentSeasonCard(adjacentSeason)
            }
        }
        .padding(.horizontal, theme.spacing.medium)
    }

    private var seasonRow: some View {
        row(seasonLink, style: theme.typography.bodyLarge, action: .seasonTapped, testTag: tags.seasonLink) {
            Image(systemName: "list.bullet")
                .foregroundStyle(theme.colors.secondary)
                .accessibilityHidden(true)
        }
    }

    private func adjacentSeasonCard(_ label: String) -> some View {
        row(label, style: theme.typography.labelLarge, action: .adjacentSeasonTapped, testTag: tags.adjacentSeason) {
            EpisodeIconTile(systemName: "rectangle.stack", fill: theme.colors.accent.opacity(EpisodeLook.accentTint))
        }
        .padding(theme.spacing.small)
        .episodeCard()
    }

    private func row(
        _ label: String,
        style: TvManiacTextStyle,
        action: EpisodeDetailsScreenAction,
        testTag: String?,
        @ViewBuilder icon: () -> some View
    ) -> some View {
        Button(action: { onAction(action) }) {
            HStack(spacing: theme.spacing.small) {
                icon()

                Text(label)
                    .textStyle(style)
                    .foregroundStyle(.appOnSurface)
                    .multilineTextAlignment(.leading)
                    .frame(maxWidth: .infinity, alignment: .leading)

                Image(systemName: "chevron.right")
                    .foregroundStyle(.appOnSurfaceVariant)
                    .accessibilityHidden(true)
            }
            .frame(minHeight: 44)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .testTag(testTag)
    }
}

#Preview {
    EpisodeLinksSection(seasonLink: "Season 2 episodes", adjacentSeason: "Next season", tags: EpisodeDetailsTags(), onAction: { _ in })
}
