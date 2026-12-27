import DesignSystem
import SwiftUI

struct EpisodeLinksSection: View {
    @Environment(\.appTheme) private var theme

    let seasonLink: String
    let adjacentSeason: String?
    let onAction: (EpisodeDetailsScreenAction) -> Void

    var body: some View {
        VStack(spacing: theme.spacing.xSmall) {
            if !seasonLink.isEmpty {
                row(seasonLink, icon: "list.bullet", action: .seasonTapped)
            }

            if let adjacentSeason {
                row(adjacentSeason, icon: nil, action: .adjacentSeasonTapped)
                    .padding(.horizontal, theme.spacing.medium)
                    .background(theme.colors.surfaceVariant, in: RoundedRectangle(cornerRadius: theme.shapes.medium))
            }
        }
        .padding(.horizontal, theme.spacing.medium)
    }

    private func row(_ label: String, icon: String?, action: EpisodeDetailsScreenAction) -> some View {
        Button(action: { onAction(action) }) {
            HStack(spacing: theme.spacing.small) {
                if let icon {
                    Image(systemName: icon)
                        .foregroundStyle(theme.colors.secondary)
                        .accessibilityHidden(true)
                }

                Text(label)
                    .textStyle(theme.typography.bodyLarge)
                    .foregroundStyle(.appOnSurface)
                    .multilineTextAlignment(.leading)
                    .frame(maxWidth: .infinity, alignment: .leading)

                Image(systemName: "chevron.right")
                    .foregroundStyle(.appOnSurfaceVariant)
                    .accessibilityHidden(true)
            }
            .frame(minHeight: theme.spacing.xxLarge)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

#Preview {
    EpisodeLinksSection(seasonLink: "Season 2 episodes", adjacentSeason: "Next season", onAction: { _ in })
}
