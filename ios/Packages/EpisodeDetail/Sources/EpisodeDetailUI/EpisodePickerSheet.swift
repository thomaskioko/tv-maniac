import Components
import DesignSystem
import SwiftUI

struct EpisodePickerSheet: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    let picker: EpisodePicker
    let labels: EpisodeDetailsLabels
    let tags: EpisodeDetailsTags
    let selectedEpisodeId: Int64
    let isSelectedWatched: Bool
    let isWide: Bool
    let onAction: (EpisodeDetailsScreenAction) -> Void

    var body: some View {
        VStack(spacing: theme.spacing.xSmall) {
            header

            if picker.isChoosingSeason {
                ScrollView {
                    EpisodePickerSeasonRows(seasons: picker.seasons, tags: tags, onAction: onAction)
                }
            } else if dynamicTypeSize.isAccessibilitySize {
                episodes(below: controls)
            } else {
                controls
                episodes(below: EmptyView())
            }
        }
        .padding(.top, theme.spacing.medium)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
    }

    private var header: some View {
        HStack(spacing: theme.spacing.xSmall) {
            if picker.isChoosingSeason {
                CircularButton(iconName: "chevron.backward", width: 44, height: 44) { onAction(.seasonListClosed) }
                    .accessibilityLabel(labels.back)
            }

            Text(picker.isChoosingSeason ? labels.chooseSeason : labels.goToEpisode)
                .textStyle(theme.typography.titleLarge)
                .foregroundStyle(.appOnSurface)
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: .infinity, alignment: .leading)
                .accessibilityAddTraits(.isHeader)

            CircularButton(iconName: "xmark", width: 44, height: 44) { onAction(.pickerDismissed) }
                .accessibilityLabel(labels.close)
                .testTag(tags.pickerClose)
        }
        .padding(.horizontal, theme.spacing.medium)
    }

    private var controls: some View {
        VStack(spacing: theme.spacing.xSmall) {
            seasonButton
            styleSwitch
        }
    }

    @ViewBuilder
    private var seasonButton: some View {
        if let season = picker.seasons.first(where: \.isSelected) {
            Button(action: { onAction(.seasonListOpened) }) {
                HStack(spacing: theme.spacing.xSmall) {
                    Image(systemName: "square.stack.3d.up")
                        .foregroundStyle(theme.colors.accent)
                        .accessibilityHidden(true)

                    EpisodeSeasonLabels(season: season)

                    Image(systemName: "chevron.down")
                        .foregroundStyle(.appOnSurfaceVariant)
                        .accessibilityHidden(true)
                }
                .padding(.horizontal, theme.spacing.small)
                .padding(.vertical, theme.spacing.xSmall)
                .frame(minHeight: theme.spacing.xxLarge)
                .background(theme.colors.surfaceVariant, in: RoundedRectangle(cornerRadius: theme.shapes.medium))
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityHint(labels.chooseSeason)
            .testTag(tags.pickerSeasonButton)
            .padding(.horizontal, theme.spacing.medium)
        }
    }

    private var styleSwitch: some View {
        HStack(spacing: theme.spacing.xxSmall) {
            ForEach(EpisodePickerMode.allCases, id: \.self) { style in
                segment(style)
            }
        }
        .padding(theme.spacing.xxSmall)
        .background(theme.colors.surfaceVariant, in: RoundedRectangle(cornerRadius: theme.shapes.extraLarge))
        .padding(.horizontal, theme.spacing.medium)
    }

    private func segment(_ style: EpisodePickerMode) -> some View {
        let isSelected = style == picker.style
        let label = style == .numbers ? labels.numbers : labels.images
        let icon = Image(systemName: style == .numbers ? "square.grid.2x2" : "photo")

        return Button(action: { onAction(.pickerStyleSelected(style)) }) {
            ViewThatFits(in: .horizontal) {
                HStack(spacing: theme.spacing.xxSmall) {
                    icon.accessibilityHidden(true)
                    Text(label).lineLimit(1)
                }
                Text(label)
                    .lineLimit(1)
                    .minimumScaleFactor(0.5)
            }
            .textStyle(theme.typography.labelLarge)
            .foregroundStyle(isSelected ? theme.colors.onSecondary : theme.colors.onSurface)
            .padding(.horizontal, theme.spacing.xSmall)
            .frame(maxWidth: .infinity, minHeight: 44)
            .background(
                isSelected ? theme.colors.secondary : Color.clear,
                in: RoundedRectangle(cornerRadius: theme.shapes.extraLarge)
            )
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }

    @ViewBuilder
    private func episodes(below header: some View) -> some View {
        if picker.isLoading, picker.error == nil {
            header
            LoadingIndicatorView()
        } else if picker.error != nil || picker.episodes.isEmpty {
            ScrollView {
                header
                EpisodePickerStatus(error: picker.error, labels: labels, onRetry: { onAction(.pickerRetry) })
            }
        } else {
            EpisodePickerGrid(
                episodes: picker.episodes,
                style: picker.style,
                tags: tags,
                selectedEpisodeId: selectedEpisodeId,
                isSelectedWatched: isSelectedWatched,
                isWide: isWide,
                header: header,
                onSelected: { onAction(.episodeSelected($0)) }
            )
        }
    }
}

struct EpisodePickerStatus: View {
    @Environment(\.appTheme) private var theme

    let error: String?
    let labels: EpisodeDetailsLabels
    let onRetry: () -> Void

    var body: some View {
        if let error {
            InlineSectionError(
                message: error,
                retryLabel: labels.retry,
                messageLineLimit: nil,
                minimumRetryHeight: 44,
                onRetry: onRetry
            )
        } else {
            Text(labels.seasonUnaired)
                .textStyle(theme.typography.bodyMedium)
                .foregroundStyle(.appOnSurfaceVariant)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)
                .padding(theme.spacing.large)
        }
    }
}

#if DEBUG
    #Preview {
        EpisodePickerSheet(
            picker: .preview(),
            labels: .preview,
            tags: EpisodeDetailsTags(),
            selectedEpisodeId: 4,
            isSelectedWatched: false,
            isWide: false,
            onAction: { _ in }
        )
    }
#endif
