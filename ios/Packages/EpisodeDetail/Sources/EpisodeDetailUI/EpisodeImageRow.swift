import Components
import DesignSystem
import SwiftUI

struct EpisodeImageRow: View {
    @Environment(\.appTheme) private var theme

    private let pages: [EpisodePage]
    private let selectedEpisodeId: Int64
    private let isSelectedWatched: Bool
    private let label: String
    private let testTag: String?
    private let onSelected: (Int64) -> Void

    @State private var scrolledId: Int64?
    @State private var position: EpisodeRowPosition

    init(
        pages: [EpisodePage],
        selectedEpisodeId: Int64,
        isSelectedWatched: Bool,
        label: String,
        testTag: String?,
        onSelected: @escaping (Int64) -> Void
    ) {
        self.pages = pages
        self.selectedEpisodeId = selectedEpisodeId
        self.isSelectedWatched = isSelectedWatched
        self.label = label
        self.testTag = testTag
        self.onSelected = onSelected
        _scrolledId = State(initialValue: selectedEpisodeId)
        _position = State(initialValue: EpisodeRowPosition(restedId: selectedEpisodeId))
    }

    var body: some View {
        ScrollView(.horizontal) {
            LazyHStack(spacing: theme.spacing.xSmall) {
                ForEach(pages) { page in
                    image(page)
                        .containerRelativeFrame(.horizontal)
                }
            }
            .scrollTargetLayout()
        }
        .safeAreaPadding(.horizontal, theme.spacing.xLarge + theme.spacing.xSmall)
        .scrollTargetBehavior(.viewAligned(limitBehavior: .alwaysByOne))
        .scrollPosition(id: $scrolledId, anchor: .center)
        .scrollIndicators(.hidden)
        .onScrollPhaseChange { _, phase in
            if phase == .idle, let id = position.rest(on: scrolledId, selected: selectedEpisodeId) {
                onSelected(id)
            }
        }
        .onChange(of: selectedEpisodeId) { _, id in
            if position.follow(id) {
                scrolledId = id
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
        .accessibilityAdjustableAction { direction in
            if let id = pages.neighbor(of: selectedEpisodeId, offset: direction == .increment ? 1 : -1) {
                onSelected(id)
            }
        }
        .testTag(testTag)
    }

    private func image(_ page: EpisodePage) -> some View {
        Color.clear
            .aspectRatio(ImageDimens.backdropAspect, contentMode: .fit)
            .overlay {
                GeometryReader { proxy in
                    LazyResizableImage(
                        url: page.imageUrl,
                        imageType: .backdrop,
                        size: proxy.size,
                        aspectRatio: ImageDimens.backdropAspect,
                        placeholderIcon: "film"
                    )
                    .blurEffect(
                        isWatched: showsImage(pageId: page.id, selectedEpisodeId: selectedEpisodeId, isSelectedWatched: isSelectedWatched)
                    )
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: theme.shapes.medium))
    }
}

#if DEBUG
    #Preview {
        EpisodeImageRow(
            pages: EpisodeDetailsScreen.State.preview.episodes,
            selectedEpisodeId: 2,
            isSelectedWatched: false,
            label: "S02E02, Watch It All Burn",
            testTag: nil,
            onSelected: { _ in }
        )
    }
#endif
