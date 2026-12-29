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

    var body: some View {
        VStack(spacing: theme.spacing.medium) {
            images
            loadError
            episodeText
            EpisodeLinksSection(seasonLink: state.seasonLink, adjacentSeason: state.adjacentSeason, onAction: onAction)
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
                testTag: tags.imageRow,
                onSelected: { onAction(.episodeSelected($0)) }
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
                onRetry: { onAction(.retry) }
            )
        }
    }

    private var episodeText: some View {
        ZStack(alignment: .top) {
            if let episode = state.episode {
                let onShownAction = actionWhileShown(state.selectedEpisodeId)

                VStack(spacing: theme.spacing.medium) {
                    EpisodeSummarySection(episode: episode, labels: state.labels, tags: tags, onAction: onShownAction)

                    WatchHistorySection(
                        watchHistory: state.watchHistory,
                        canWatchAgain: state.canWatchAgain,
                        labels: state.labels,
                        tags: tags,
                        onAction: onShownAction
                    )

                    about(episode.overview)

                    EpisodeCreditsSection(cast: state.cast, crew: state.crew, labels: state.labels, onAction: onShownAction)
                }
                .id(state.selectedEpisodeId)
                .transition(.opacity)
            }
        }
        .frame(maxWidth: .infinity, minHeight: state.episode == nil && state.loadError == nil ? textHeight : nil, alignment: .top)
        .onGeometryChange(for: CGFloat.self, of: \.size.height) { height in
            if state.episode != nil {
                textHeight = height
            }
        }
        .animation(episodeTextAnimation(reduceMotion: reduceMotion), value: state.episode == nil ? nil : state.selectedEpisodeId)
    }

    private func actionWhileShown(_ episodeId: Int64) -> (EpisodeDetailsScreenAction) -> Void {
        { action in
            if liveEpisodeId == episodeId {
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
                    .foregroundStyle(.appOnSurfaceVariant)
                    .multilineTextAlignment(.leading)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            .padding(.horizontal, theme.spacing.medium)
        }
    }
}

#if DEBUG
    #Preview {
        ScrollView {
            EpisodeDetailsList(state: .preview, tags: EpisodeDetailsTags(), onAction: { _ in })
        }
    }
#endif
