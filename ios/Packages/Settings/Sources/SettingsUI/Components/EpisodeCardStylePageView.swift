import Components
import DesignSystem
import Models
import SwiftUI

struct EpisodeCardStylePageView: View {
    @Environment(\.appTheme) private var appTheme
    @Environment(\.accessibilityReduceMotion) private var reducesMotion
    @Environment(\.settingsTags) private var tags
    private let item: SettingsEpisodeCardStyleItem

    init(item: SettingsEpisodeCardStyleItem) {
        self.item = item
    }

    var body: some View {
        VStack(alignment: .leading, spacing: appTheme.spacing.large) {
            header
            livePreview
            chips
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(appTheme.spacing.medium)
        .animation(reducesMotion ? nil : .easeInOut(duration: DimensionConstants.styleChangeDuration), value: item.style)
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: appTheme.spacing.xxxSmall) {
            Text(item.title)
                .textStyle(appTheme.typography.titleMedium)
                .foregroundStyle(.appOnSurface)
            Text(item.description)
                .textStyle(appTheme.typography.bodyMedium)
                .foregroundStyle(.appOnSurfaceVariant)
            Text(item.sectionsLabel)
                .textStyle(appTheme.typography.bodySmall)
                .foregroundStyle(.appOnSurfaceVariant)
        }
    }

    private var livePreview: some View {
        VStack(alignment: .leading, spacing: appTheme.spacing.small) {
            Text(item.livePreviewLabel)
                .textStyle(appTheme.typography.titleSmall)
                .foregroundStyle(.appOnSurface)

            ZStack {
                sample
            }
            .frame(minWidth: 0, maxWidth: .infinity)
            .blurImage(false)
            .allowsHitTesting(false)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(item.previewDescription)
            .accessibilityAddTraits(.isImage)
        }
    }

    @ViewBuilder
    private var sample: some View {
        switch item.style {
        case .detailed:
            DetailedEpisodeCard(
                imageUrl: nil,
                episodeNumber: item.sampleEpisodeNumber,
                episodeTitle: item.sampleEpisodeTitle,
                overview: item.sampleOverview,
                isWatched: false,
                hasAired: true,
                daysUntilAir: nil,
                dayLabelFormat: { _ in "" },
                tbdLabel: "",
                markWatchedLabel: "",
                markWatchedLongPressLabel: "",
                moreLabel: "",
                runtime: item.sampleRuntime,
                onClick: {},
                onMarkWatched: {}
            )
        case .compact:
            CompactEpisodeCard(
                episodeNumber: item.sampleEpisodeNumber,
                episodeTitle: item.sampleEpisodeTitle,
                imageUrl: nil,
                isWatched: false,
                hasAired: true,
                daysUntilAir: nil,
                watchedLabel: nil,
                dayLabelFormat: { _ in "" },
                tbdLabel: "",
                onClick: {},
                onMarkWatched: {}
            )
        case .poster:
            PosterEpisodeCard(
                title: item.sampleEpisodeTitle,
                episodeNumber: item.sampleEpisodeNumber,
                imageUrl: nil,
                runtime: item.sampleRuntime,
                onClick: {}
            )
        }
    }

    private var chips: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: appTheme.spacing.xSmall) {
                chipButtons
            }
            VStack(alignment: .leading, spacing: appTheme.spacing.xSmall) {
                chipButtons
            }
        }
    }

    private var chipButtons: some View {
        ForEach(item.options) { option in
            SelectionChip(
                label: option.label,
                isSelected: option.id == item.selectedOptionId,
                action: option.onSelect
            )
            .geometryGroup()
            .accessibilityAddTraits(option.id == item.selectedOptionId ? .isSelected : [])
            .testTag(tags.episodeCardStyleChip(option.id))
        }
    }
}

private enum DimensionConstants {
    static let styleChangeDuration = 0.3
}

#if DEBUG
    #Preview {
        EpisodeCardStylePageView(item: SettingsPreviewSamples.episodeCardStyleItem)
            .padding()
            .appPreview()
    }
#endif
