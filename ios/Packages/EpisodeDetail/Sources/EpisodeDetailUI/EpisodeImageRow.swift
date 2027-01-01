import Components
import DesignSystem
import SwiftUI

struct EpisodeImageRow: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.layoutDirection) private var layoutDirection

    private let pages: [EpisodePage]
    private let selectedEpisodeId: Int64
    private let isSelectedWatched: Bool
    private let label: String
    private let previousLabel: String
    private let nextLabel: String
    private let testTag: String?
    private let onSelected: (Int64) -> Void
    private let onPageScrolled: (CGFloat) -> Void

    @State private var scrolledId: Int64?
    @State private var position: EpisodeRowPosition

    init(
        pages: [EpisodePage],
        selectedEpisodeId: Int64,
        isSelectedWatched: Bool,
        label: String,
        previousLabel: String,
        nextLabel: String,
        testTag: String?,
        onSelected: @escaping (Int64) -> Void,
        onPageScrolled: @escaping (CGFloat) -> Void = { _ in }
    ) {
        self.pages = pages
        self.selectedEpisodeId = selectedEpisodeId
        self.isSelectedWatched = isSelectedWatched
        self.label = label
        self.previousLabel = previousLabel
        self.nextLabel = nextLabel
        self.testTag = testTag
        self.onSelected = onSelected
        self.onPageScrolled = onPageScrolled
        _scrolledId = State(initialValue: selectedEpisodeId)
        _position = State(initialValue: EpisodeRowPosition(restedId: selectedEpisodeId))
    }

    var body: some View {
        ScrollView(.horizontal) {
            LazyHStack(spacing: theme.spacing.xSmall) {
                ForEach(pages) { page in
                    image(page)
                        .containerRelativeFrame(.horizontal)
                        .visualEffect { [spacing = theme.spacing.xSmall, isMirrored = layoutDirection == .rightToLeft] content, proxy in
                            let distance = proxy.size.width / 2 - (proxy.bounds(of: .scrollView(axis: .horizontal))?.midX ?? 0)
                            let progress = min(abs(distance) / (proxy.size.width + spacing), 1)
                            return content.scaleEffect(
                                1 - (1 - EpisodeLook.sideImageScale) * progress,
                                anchor: (distance > 0) != isMirrored ? .leading : .trailing
                            )
                        }
                }
            }
            .scrollTargetLayout()
        }
        .safeAreaPadding(.horizontal, theme.spacing.large)
        .scrollTargetBehavior(OnePageScrollBehavior(spacing: theme.spacing.xSmall, pageCount: pages.count))
        .scrollPosition(id: $scrolledId, anchor: .center)
        .scrollIndicators(.hidden)
        .scrollClipDisabled()
        .onScrollGeometryChange(for: CGFloat.self) { [spacing = theme.spacing.xSmall, isMirrored = layoutDirection == .rightToLeft] geometry in
            let inset = isMirrored ? -geometry.contentInsets.leading : geometry.contentInsets.leading
            return (geometry.contentOffset.x + inset) / (geometry.containerSize.width + spacing)
        } action: { _, page in
            onPageScrolled(page)
        }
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
        .accessibilityActions {
            if let id = pages.neighbor(of: selectedEpisodeId, offset: -1) {
                Button(previousLabel) { onSelected(id) }
            }
            if let id = pages.neighbor(of: selectedEpisodeId, offset: 1) {
                Button(nextLabel) { onSelected(id) }
            }
        }
        .testTag(testTag)
    }

    private func image(_ page: EpisodePage) -> some View {
        EpisodeBackdrop(
            imageUrl: page.imageUrl,
            isShown: showsImage(pageId: page.id, selectedEpisodeId: selectedEpisodeId, isSelectedWatched: isSelectedWatched)
        )
        .overlay(
            RoundedRectangle(cornerRadius: theme.shapes.medium)
                .strokeBorder(theme.colors.onSurface.opacity(EpisodeLook.faintBorder), lineWidth: 1)
        )
        .appShadow(theme.shadows.large)
    }
}

private struct OnePageScrollBehavior: ScrollTargetBehavior {
    let spacing: CGFloat
    let pageCount: Int

    func updateTarget(_ target: inout ScrollTarget, context: TargetContext) {
        let pageStep = context.containerSize.width + spacing
        let page = pageAfterSwipe(
            from: context.originalTarget.rect.minX,
            to: target.rect.minX,
            velocity: context.velocity.dx,
            pageStep: pageStep,
            pageCount: pageCount
        )
        target.rect.origin.x = CGFloat(page) * pageStep
    }
}

#if DEBUG
    #Preview {
        EpisodeImageRow(
            pages: EpisodeDetailsScreen.State.preview.episodes,
            selectedEpisodeId: 2,
            isSelectedWatched: false,
            label: "S02E02, Watch It All Burn",
            previousLabel: "Previous episode",
            nextLabel: "Next episode",
            testTag: nil,
            onSelected: { _ in }
        )
    }
#endif
