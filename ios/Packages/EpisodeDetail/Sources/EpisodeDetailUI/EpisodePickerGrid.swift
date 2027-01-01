import Components
import DesignSystem
import SwiftUI

struct EpisodePickerGrid<Header: View>: View {
    @Environment(\.appTheme) private var theme

    let episodes: [PickerEpisode]
    let style: EpisodePickerMode
    let tags: EpisodeDetailsTags
    let selectedEpisodeId: Int64
    let isSelectedWatched: Bool
    let isWide: Bool
    let header: Header
    let onSelected: (Int64) -> Void

    var body: some View {
        GeometryReader { proxy in
            ScrollViewReader { scroller in
                ScrollView {
                    header
                    EpisodePickerCells(
                        episodes: episodes,
                        style: style,
                        columns: pickerColumns(
                            width: proxy.size.width - 2 * theme.spacing.medium,
                            spacing: theme.spacing.xSmall,
                            style: style,
                            isWide: isWide
                        ),
                        tags: tags,
                        selectedEpisodeId: selectedEpisodeId,
                        isSelectedWatched: isSelectedWatched,
                        onSelected: onSelected
                    )
                }
                .onAppear {
                    if let current = episodes.first(where: \.isCurrent) {
                        scroller.scrollTo(current.id, anchor: .center)
                    }
                }
            }
        }
        .id(GridIdentity(style: style, episodeIds: episodes.map(\.id)))
    }
}

private struct GridIdentity: Hashable {
    let style: EpisodePickerMode
    let episodeIds: [Int64]
}

struct EpisodePickerCells: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    let episodes: [PickerEpisode]
    let style: EpisodePickerMode
    let columns: Int
    let tags: EpisodeDetailsTags
    let selectedEpisodeId: Int64
    let isSelectedWatched: Bool
    let onSelected: (Int64) -> Void

    var body: some View {
        LazyVGrid(
            columns: Array(repeating: GridItem(.flexible(), spacing: theme.spacing.xSmall, alignment: .top), count: columns),
            spacing: theme.spacing.xSmall
        ) {
            ForEach(episodes) { episode in
                cell(episode)
            }
        }
        .screenTag(tags.pickerGrid)
        .padding(.horizontal, theme.spacing.medium)
        .padding(.vertical, theme.spacing.xSmall)
    }

    private func cell(_ episode: PickerEpisode) -> some View {
        let description = "\(episode.label), \(episode.title)"

        return Button(action: { onSelected(episode.id) }) {
            switch style {
            case .numbers: numberCell(episode)
            case .images: imageCell(episode)
            }
        }
        .buttonStyle(.plain)
        .accessibilityLabel(description)
        .accessibilityAddTraits(episode.isCurrent ? .isSelected : [])
        .testTag(tags.pickerEpisode(episode.id))
    }

    private func numberCell(_ episode: PickerEpisode) -> some View {
        let shape = RoundedRectangle(cornerRadius: theme.shapes.medium)

        return Text(episode.number.formatted(.number.grouping(.never)))
            .textStyle(theme.typography.labelLarge)
            .foregroundStyle(episode.isCurrent ? theme.colors.accent : theme.colors.onSurface)
            .lineLimit(1)
            .minimumScaleFactor(0.5)
            .padding(theme.spacing.xxSmall)
            .frame(maxWidth: .infinity, minHeight: 44)
            .background(episode.isCurrent ? theme.colors.accent.opacity(EpisodeLook.accentTint) : Color.clear, in: shape)
            .background(theme.colors.onSurface.opacity(EpisodeLook.faintFill), in: shape)
            .overlay {
                if episode.isCurrent {
                    currentOutline(episode)
                } else {
                    shape.strokeBorder(theme.colors.onSurface.opacity(EpisodeLook.faintBorder), lineWidth: 1)
                }
            }
            .contentShape(Rectangle())
    }

    @ViewBuilder
    private func imageCell(_ episode: PickerEpisode) -> some View {
        let image = EpisodeBackdrop(
            imageUrl: episode.imageUrl,
            isShown: showsImage(pageId: episode.id, selectedEpisodeId: selectedEpisodeId, isSelectedWatched: isSelectedWatched)
        )

        if dynamicTypeSize.isAccessibilitySize {
            VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
                image
                    .overlay { currentOutline(episode) }

                imageLabel(episode, color: episode.isCurrent ? theme.colors.accent : theme.colors.onSurface)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .contentShape(Rectangle())
        } else {
            image
                .overlay(alignment: .bottom) {
                    imageLabel(episode, color: theme.colors.onScrim)
                        .padding([.horizontal, .bottom], theme.spacing.xSmall)
                        .padding(.top, theme.spacing.large)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(theme.colors.imageGradient())
                }
                .clipShape(RoundedRectangle(cornerRadius: theme.shapes.medium))
                .overlay { currentOutline(episode) }
                .contentShape(Rectangle())
        }
    }

    private func imageLabel(_ episode: PickerEpisode, color: Color) -> some View {
        Text(episode.label)
            .textStyle(theme.typography.bodySmall)
            .foregroundStyle(color)
            .multilineTextAlignment(.leading)
    }

    @ViewBuilder
    private func currentOutline(_ episode: PickerEpisode) -> some View {
        if episode.isCurrent {
            RoundedRectangle(cornerRadius: theme.shapes.medium)
                .strokeBorder(theme.colors.accent, lineWidth: 2)
        }
    }
}

#if DEBUG
    #Preview {
        EpisodePickerGrid(
            episodes: .preview(),
            style: .images,
            tags: EpisodeDetailsTags(),
            selectedEpisodeId: 4,
            isSelectedWatched: false,
            isWide: false,
            header: EmptyView(),
            onSelected: { _ in }
        )
    }
#endif
