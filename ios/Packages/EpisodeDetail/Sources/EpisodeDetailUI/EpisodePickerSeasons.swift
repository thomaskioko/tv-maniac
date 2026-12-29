import Components
import DesignSystem
import SwiftUI

struct EpisodePickerSeasonRows: View {
    @Environment(\.appTheme) private var theme

    let seasons: [PickerSeason]
    let tags: EpisodeDetailsTags
    let onAction: (EpisodeDetailsScreenAction) -> Void

    var body: some View {
        VStack(spacing: theme.spacing.xxSmall) {
            ForEach(seasons) { season in
                row(season)
            }
        }
        .padding(.horizontal, theme.spacing.medium)
        .padding(.vertical, theme.spacing.xxSmall)
    }

    private func row(_ season: PickerSeason) -> some View {
        Button(action: { onAction(.pickerSeasonSelected(season.number)) }) {
            HStack(spacing: theme.spacing.xSmall) {
                EpisodeSeasonLabels(season: season)

                if season.isSelected {
                    Image(systemName: "checkmark")
                        .foregroundStyle(theme.colors.accent)
                        .accessibilityHidden(true)
                }
            }
            .padding(.horizontal, theme.spacing.small)
            .padding(.vertical, theme.spacing.xSmall)
            .frame(minHeight: theme.spacing.xxLarge)
            .background(
                season.isSelected ? theme.colors.accent.opacity(0.16) : theme.colors.surfaceVariant,
                in: RoundedRectangle(cornerRadius: theme.shapes.medium)
            )
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(season.isSelected ? .isSelected : [])
        .testTag(tags.pickerSeason(season.number))
    }
}

struct EpisodeSeasonLabels: View {
    @Environment(\.appTheme) private var theme

    let season: PickerSeason

    var body: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: theme.spacing.xSmall) {
                title
                Spacer(minLength: 0)
                count
            }
            VStack(alignment: .leading, spacing: theme.spacing.xxxSmall) {
                title
                count
            }
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private var title: some View {
        Text(season.title)
            .textStyle(theme.typography.titleMedium)
            .foregroundStyle(.appOnSurface)
            .multilineTextAlignment(.leading)
    }

    private var count: some View {
        Text(season.episodeCount)
            .textStyle(theme.typography.bodySmall)
            .foregroundStyle(.appOnSurfaceVariant)
    }
}

#if DEBUG
    #Preview {
        EpisodePickerSeasonRows(seasons: .preview, tags: EpisodeDetailsTags(), onAction: { _ in })
    }
#endif
