import Components
import DesignSystem
import SwiftUI

public struct EpisodeDetailsScreen: View {
    public struct State: Equatable {
        public let isLoading: Bool
        public let isRefreshing: Bool
        public let loadError: String?
        public let showName: String
        public let selectedEpisodeId: Int64
        public let episodes: [EpisodePage]
        public let episode: EpisodeDetailsEpisode?
        public let watchHistory: [EpisodeWatch]
        public let canWatchAgain: Bool
        public let cast: [EpisodeCredit]
        public let crew: [EpisodeCredit]
        public let seasonLink: String
        public let adjacentSeason: String?
        public let picker: EpisodePicker?
        public let labels: EpisodeDetailsLabels

        public init(
            isLoading: Bool,
            isRefreshing: Bool,
            loadError: String?,
            showName: String,
            selectedEpisodeId: Int64,
            episodes: [EpisodePage],
            episode: EpisodeDetailsEpisode?,
            watchHistory: [EpisodeWatch],
            canWatchAgain: Bool,
            cast: [EpisodeCredit],
            crew: [EpisodeCredit],
            seasonLink: String,
            adjacentSeason: String?,
            picker: EpisodePicker?,
            labels: EpisodeDetailsLabels
        ) {
            self.isLoading = isLoading
            self.isRefreshing = isRefreshing
            self.loadError = loadError
            self.showName = showName
            self.selectedEpisodeId = selectedEpisodeId
            self.episodes = episodes
            self.episode = episode
            self.watchHistory = watchHistory
            self.canWatchAgain = canWatchAgain
            self.cast = cast
            self.crew = crew
            self.seasonLink = seasonLink
            self.adjacentSeason = adjacentSeason
            self.picker = picker
            self.labels = labels
        }
    }

    @Environment(\.appTheme) private var theme
    @Environment(\.blurImage) private var blurImage
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    @SwiftUI.State private var shownPicker: EpisodePicker?

    private let state: State
    private let tags: EpisodeDetailsTags
    @Binding private var toast: Toast?
    private let onAction: (EpisodeDetailsScreenAction) -> Void

    public init(
        state: State,
        tags: EpisodeDetailsTags = EpisodeDetailsTags(),
        toast: Binding<Toast?>,
        onAction: @escaping (EpisodeDetailsScreenAction) -> Void
    ) {
        self.state = state
        self.tags = tags
        _toast = toast
        self.onAction = onAction
    }

    public var body: some View {
        VStack(spacing: 0) {
            topBar
            content
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background { pageBackground }
        .appScreen()
        .toolbar(.hidden, for: .navigationBar)
        .navigationBarBackButtonHidden(true)
        .swipeBackGesture { onAction(.back) }
        .toastView(toast: $toast)
        .onChange(of: state.picker, initial: true) { _, picker in
            if let picker {
                shownPicker = picker
            }
        }
        .sheet(isPresented: isPickerShown) { pickerSheet }
    }

    var isPickerShown: Binding<Bool> {
        Binding(
            get: { state.picker != nil },
            set: { isShown in
                if !isShown, state.picker != nil {
                    onAction(.pickerDismissed)
                }
            }
        )
    }

    @ViewBuilder
    private var pickerSheet: some View {
        if let picker = state.picker ?? shownPicker {
            EpisodePickerSheet(
                picker: picker,
                labels: state.labels,
                tags: tags,
                selectedEpisodeId: state.selectedEpisodeId,
                isSelectedWatched: state.episode?.isWatched == true,
                isWide: horizontalSizeClass == .regular,
                onAction: onAction
            )
            .presentationDetents(dynamicTypeSize.isAccessibilitySize ? [.large] : [.medium, .large])
            .presentationDragIndicator(.visible)
            .presentationBackground(theme.colors.background)
            .environment(\.appTheme, theme)
            .blurImage(blurImage)
        }
    }

    private var pageBackground: some View {
        let page = state.episodes.first { $0.id == state.selectedEpisodeId }

        return TransparentImageBackground(
            imageUrl: page?.imageUrl,
            isPending: page == nil && state.loadError == nil,
            cover: EpisodeLook.pageCover(for: theme),
            animation: episodeTextAnimation(reduceMotion: reduceMotion)
        )
        .ignoresSafeArea()
        .allowsHitTesting(false)
    }

    private var topBar: some View {
        HStack(spacing: theme.spacing.xSmall) {
            CircularButton(iconName: "chevron.left", width: 44, height: 44) { onAction(.back) }
                .accessibilityLabel(state.labels.back)
                .testTag(tags.backButton)

            ZStack { showTitle }
                .frame(maxWidth: .infinity)

            ZStack { refreshingIndicator }
                .frame(width: 44, height: 44)
        }
        .padding(.horizontal, theme.spacing.medium)
        .padding(.vertical, theme.spacing.xSmall)
    }

    @ViewBuilder
    private var refreshingIndicator: some View {
        if state.isRefreshing {
            ProgressView()
                .tint(AppColorStyle.appOnSurface)
                .frame(width: 44, height: 44)
                .background(.appSurface.opacity(0.6), in: Circle())
                .accessibilityLabel(state.labels.refreshing)
                .testTag(tags.refreshing)
        }
    }

    @ViewBuilder
    private var showTitle: some View {
        if !state.showName.isEmpty {
            Button(action: { onAction(.showTapped) }) {
                HStack(spacing: theme.spacing.xxSmall) {
                    Text(state.showName)
                        .textStyle(theme.typography.titleMedium)
                        .foregroundStyle(.appOnSurface)
                        .lineLimit(1)

                    Image(systemName: "chevron.right")
                        .textStyle(theme.typography.labelMedium)
                        .foregroundStyle(.appOnSurfaceVariant)
                        .accessibilityHidden(true)
                }
                .frame(minWidth: 44, minHeight: 44)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .testTag(tags.showTitle)
        }
    }

    @ViewBuilder
    private var content: some View {
        switch episodeDetailsContent(
            hasPages: !state.episodes.isEmpty,
            hasEpisode: state.episode != nil,
            isLoading: state.isLoading,
            loadError: state.loadError
        ) {
        case let .failed(message):
            EmptyStateView(
                systemName: "exclamationmark.triangle",
                title: message,
                buttonText: state.labels.retry,
                minimumButtonHeight: 44,
                buttonTestTag: tags.retryButton,
                action: { onAction(.retry) }
            )
        case .loading:
            CenteredFullScreenView { LoadingIndicatorView().testTag(tags.loading) }
        case .loaded:
            ScrollView {
                EpisodeDetailsList(state: state, tags: tags, onAction: onAction)
            }
        }
    }
}

#if DEBUG
    #Preview {
        EpisodeDetailsScreen(state: .preview, toast: .constant(nil), onAction: { _ in })
    }
#endif
