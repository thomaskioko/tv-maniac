import Components
import DesignSystem
import SwiftUI

struct EpisodeDetailsList: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    let state: EpisodeDetailsScreen.State
    let tags: EpisodeDetailsTags
    let onAction: (EpisodeDetailsScreenAction) -> Void

    @State private var textHeight: CGFloat = 0
    @State private var liveEpisodeId: Int64 = 0
    @State private var rowScroll = EpisodeRowScroll()

    var body: some View {
        VStack(spacing: theme.spacing.medium) {
            images
            loadError
            episodeText
            EpisodeLinksSection(
                seasonLink: state.seasonLink,
                adjacentSeason: state.adjacentSeason,
                tags: tags,
                onAction: onAction
            )
        }
        .padding(.bottom, theme.spacing.xxLarge)
        .onChange(of: state.selectedEpisodeId, initial: true) { _, id in liveEpisodeId = id }
    }

    @ViewBuilder
    private var images: some View {
        if !state.episodes.isEmpty {
            EpisodeImageRow(
                pages: state.episodes,
                selectedEpisodeId: state.selectedEpisodeId,
                isSelectedWatched: state.episode?.isWatched == true,
                label: state.episode.map { "\($0.code), \($0.title)" } ?? state.seasonLink,
                previousLabel: state.labels.previousEpisode,
                nextLabel: state.labels.nextEpisode,
                testTag: tags.imageRow,
                onSelected: { onAction(.episodeSelected($0)) },
                onPageScrolled: { rowScroll.scrolled(to: $0, selected: state.selectedEpisodeId) }
            )
            .id(state.episodes.map(\.id))
            .padding(.top, theme.spacing.large)
        }
    }

    @ViewBuilder
    private var loadError: some View {
        if let message = state.loadError {
            InlineSectionError(
                message: message,
                retryLabel: state.labels.retry,
                messageLineLimit: nil,
                minimumRetryHeight: 44,
                retryTestTag: tags.retryButton,
                onRetry: { onAction(.retry) }
            )
        }
    }

    private var episodeText: some View {
        ZStack(alignment: .top) {
            ForEach(textColumns, id: \.self) { column($0) }
        }
        .frame(maxWidth: .infinity, minHeight: state.episode == nil && state.loadError == nil ? textHeight : nil, alignment: .top)
        .onGeometryChange(for: CGFloat.self, of: \.size.height) { height in
            if state.episode != nil {
                textHeight = height
            }
        }
        .clipped()
        .animation(episodeTextAnimation(reduceMotion: reduceMotion), value: state.episode == nil ? nil : state.selectedEpisodeId)
    }

    private var selectedIndex: Int? {
        state.episodes.firstIndex { $0.id == state.selectedEpisodeId }
    }

    private var textColumns: [Int64] {
        let isNearCurrent = rowScroll.selectedEpisodeId == state.selectedEpisodeId || selectedIndex.map(rowScroll.near.contains) == true
        let near = isNearCurrent ? rowScroll.near.filter(state.episodes.indices.contains).map { state.episodes[$0].id } : []
        return near.filter { $0 != state.selectedEpisodeId } + [state.selectedEpisodeId]
    }

    @ViewBuilder
    private func column(_ episodeId: Int64) -> some View {
        let index = state.episodes.firstIndex { $0.id == episodeId }
        let info = standIn(at: index)
        let isSelected = episodeId == state.selectedEpisodeId
        let loaded = isSelected ? state.episode : nil

        if let episode = loaded ?? info {
            let isLoaded = loaded != nil
            let onShownAction: (EpisodeDetailsScreenAction) -> Void = isLoaded ? actionWhileShown(episodeId) : { _ in }

            VStack(spacing: theme.spacing.medium) {
                EpisodeSummarySection(
                    episode: episode,
                    labels: state.labels,
                    tags: tags,
                    onAction: onShownAction
                )

                if isLoaded {
                    WatchHistorySection(
                        watchHistory: state.watchHistory,
                        canWatchAgain: state.canWatchAgain,
                        labels: state.labels,
                        tags: tags,
                        onAction: onShownAction
                    )
                }

                if isLoaded || !episode.isWatched {
                    about(episode.overview)
                }

                if isLoaded {
                    EpisodeCreditsSection(
                        cast: state.cast,
                        crew: state.crew,
                        labels: state.labels,
                        tags: tags,
                        onAction: onShownAction
                    )
                }
            }
            .allowsHitTesting(isLoaded)
            .accessibilityHidden(!isSelected)
            .modifier(
                FadeWithImageRow(
                    scroll: rowScroll,
                    page: index,
                    hasPrevious: hasText(at: index.map { $0 - 1 }),
                    hasNext: hasText(at: index.map { $0 + 1 })
                )
            )
            .fixedSize(horizontal: false, vertical: true)
            .frame(height: isSelected || !hasText(at: selectedIndex) ? nil : 0, alignment: .top)
            .transition(.opacity)
        }
    }

    private func standIn(at index: Int?) -> EpisodeDetailsEpisode? {
        guard let index, state.episodes.indices.contains(index) else { return nil }
        let page = state.episodes[index]
        return page.id == state.selectedEpisodeId && state.loadError != nil ? nil : page.info
    }

    private func hasText(at index: Int?) -> Bool {
        guard let index, state.episodes.indices.contains(index) else { return false }
        return standIn(at: index) != nil || (state.episodes[index].id == state.selectedEpisodeId && state.episode != nil)
    }

    private func actionWhileShown(_ episodeId: Int64) -> (EpisodeDetailsScreenAction) -> Void {
        { action in
            if liveEpisodeId == episodeId, rowScroll.isOn(state.episodes.firstIndex { $0.id == episodeId }) {
                onAction(action)
            }
        }
    }

    @ViewBuilder
    private func about(_ overview: String?) -> some View {
        if let overview, !overview.isEmpty {
            VStack(alignment: .leading, spacing: theme.spacing.xSmall) {
                EpisodeSectionTitle(title: state.labels.about)
                Text(overview)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(EpisodeLook.mutedText(for: theme))
                    .multilineTextAlignment(.leading)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            .padding(.horizontal, theme.spacing.medium)
        }
    }
}

@Observable
private final class EpisodeRowScroll {
    var page: CGFloat?
    private(set) var near: [Int] = []
    @ObservationIgnored private(set) var selectedEpisodeId: Int64?

    func scrolled(to page: CGFloat, selected: Int64) {
        self.page = page
        selectedEpisodeId = selected
        let around = [Int((page + 0.01).rounded(.down)), Int((page - 0.01).rounded(.up))]
        let pages = around[0] == around[1] ? [around[0]] : around
        if pages != near {
            near = pages
        }
    }

    func isOn(_ index: Int?) -> Bool {
        guard let page, let index else { return true }
        return pageUnderFinger(page) == index
    }
}

private struct FadeWithImageRow: ViewModifier {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    let scroll: EpisodeRowScroll
    let page: Int?
    let hasPrevious: Bool
    let hasNext: Bool

    func body(content: Content) -> some View {
        let offset = page.flatMap { page in scroll.page.map { $0 - CGFloat(page) } } ?? 0

        content.opacity(
            episodeTextAlpha(offset: offset, hasPartner: offset > 0 ? hasNext : hasPrevious, reduceMotion: reduceMotion)
        )
    }
}

#if DEBUG
    #Preview {
        ScrollView {
            EpisodeDetailsList(state: .preview, tags: EpisodeDetailsTags(), onAction: { _ in })
        }
    }
#endif
