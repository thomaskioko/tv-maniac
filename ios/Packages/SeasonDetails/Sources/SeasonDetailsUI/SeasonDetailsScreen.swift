import Components
import DesignSystem
import Models
import SwiftUI

public struct SeasonDetailsScreen: View {
    public struct State {
        public let seasonName: String
        public let imageUrl: String?
        public let seasonOverview: String
        public let episodeCount: Int64
        public let watchProgress: Float
        public let expandEpisodeItems: Bool
        public let isSeasonWatched: Bool
        public let showError: Bool
        public let showEpisodesError: Bool
        public let showUnaired: Bool
        public let seasonImages: [ShowPosterImage]
        public let episodes: [SwiftEpisode]
        public let casts: [SwiftCast]
        public let userRating: Int?
        public let errorTitle: String
        public let errorRetryText: String
        public let overviewTitle: String
        public let showMoreLabel: String
        public let showLessLabel: String
        public let episodesTitle: String
        public let castTitle: String
        public let tbdLabel: String
        public let rateLabel: String
        public let rateButtonTestTag: String
        public let unairedMessage: String
        public let unairedMessageTestTag: String

        public init(
            seasonName: String,
            imageUrl: String?,
            seasonOverview: String,
            episodeCount: Int64,
            watchProgress: Float,
            expandEpisodeItems: Bool,
            isSeasonWatched: Bool,
            showError: Bool,
            showEpisodesError: Bool = false,
            showUnaired: Bool = false,
            seasonImages: [ShowPosterImage],
            episodes: [SwiftEpisode],
            casts: [SwiftCast],
            userRating: Int? = nil,
            errorTitle: String,
            errorRetryText: String,
            overviewTitle: String,
            showMoreLabel: String,
            showLessLabel: String,
            episodesTitle: String,
            castTitle: String,
            tbdLabel: String,
            rateLabel: String = "Rate",
            rateButtonTestTag: String = "season_details_rate_button",
            unairedMessage: String = "",
            unairedMessageTestTag: String = "season_details_unaired_message"
        ) {
            self.seasonName = seasonName
            self.imageUrl = imageUrl
            self.seasonOverview = seasonOverview
            self.episodeCount = episodeCount
            self.watchProgress = watchProgress
            self.expandEpisodeItems = expandEpisodeItems
            self.isSeasonWatched = isSeasonWatched
            self.showError = showError
            self.showEpisodesError = showEpisodesError
            self.showUnaired = showUnaired
            self.seasonImages = seasonImages
            self.episodes = episodes
            self.casts = casts
            self.userRating = userRating
            self.errorTitle = errorTitle
            self.errorRetryText = errorRetryText
            self.overviewTitle = overviewTitle
            self.showMoreLabel = showMoreLabel
            self.showLessLabel = showLessLabel
            self.episodesTitle = episodesTitle
            self.castTitle = castTitle
            self.tbdLabel = tbdLabel
            self.rateLabel = rateLabel
            self.rateButtonTestTag = rateButtonTestTag
            self.unairedMessage = unairedMessage
            self.unairedMessageTestTag = unairedMessageTestTag
        }
    }

    @Environment(\.appTheme) private var appTheme

    private let state: State
    private let seasonImagesCountFormat: (Int) -> String
    private let dayLabelFormat: (Int) -> String
    @Binding private var toast: Toast?
    private let onBack: () -> Void
    private let onRetry: () -> Void
    private let onGalleryTap: () -> Void
    private let onEpisodeHeaderClicked: () -> Void
    private let onWatchedStateClicked: () -> Void
    private let onRateClicked: () -> Void
    private let onEpisodeWatchToggle: (SwiftEpisode) -> Void
    private let onEpisodeWatchLongPress: ((SwiftEpisode) -> Void)?
    private let onEpisodeTapped: (SwiftEpisode) -> Void
    private let onCastClicked: (Int64) -> Void
    private let episodeMenuItems: (Int64) -> [EpisodeRowMenuItem]

    public init(
        state: State,
        seasonImagesCountFormat: @escaping (Int) -> String,
        dayLabelFormat: @escaping (Int) -> String,
        toast: Binding<Toast?>,
        onBack: @escaping () -> Void,
        onRetry: @escaping () -> Void,
        onGalleryTap: @escaping () -> Void,
        onEpisodeHeaderClicked: @escaping () -> Void,
        onWatchedStateClicked: @escaping () -> Void,
        onRateClicked: @escaping () -> Void = {},
        onEpisodeWatchToggle: @escaping (SwiftEpisode) -> Void,
        onEpisodeWatchLongPress: ((SwiftEpisode) -> Void)? = nil,
        onEpisodeTapped: @escaping (SwiftEpisode) -> Void = { _ in },
        onCastClicked: @escaping (Int64) -> Void = { _ in },
        episodeMenuItems: @escaping (Int64) -> [EpisodeRowMenuItem] = { _ in [] }
    ) {
        self.state = state
        self.seasonImagesCountFormat = seasonImagesCountFormat
        self.dayLabelFormat = dayLabelFormat
        _toast = toast
        self.onBack = onBack
        self.onRetry = onRetry
        self.onGalleryTap = onGalleryTap
        self.onEpisodeHeaderClicked = onEpisodeHeaderClicked
        self.onWatchedStateClicked = onWatchedStateClicked
        self.onRateClicked = onRateClicked
        self.onEpisodeWatchToggle = onEpisodeWatchToggle
        self.onEpisodeWatchLongPress = onEpisodeWatchLongPress
        self.onEpisodeTapped = onEpisodeTapped
        self.onCastClicked = onCastClicked
        self.episodeMenuItems = episodeMenuItems
    }

    @SwiftUI.State private var showGlass: Double = 0
    @SwiftUI.State private var toolbarInset: CGFloat = 0
    @SwiftUI.State private var progressViewOffset: CGFloat = 0

    public var body: some View {
        ZStack {
            if state.showError {
                loadErrorView
            } else {
                seasonDetailsContent
            }
        }
        .appScreen()
        .ignoresSafeArea()
        .navigationBarTitleDisplayMode(.inline)
        .navigationBarBackButtonHidden(true)
        .swipeBackGesture(onSwipe: onBack)
        .navigationTitle(showGlass > 0 ? state.seasonName : "")
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button(action: onBack) {
                    Image(systemName: "chevron.left")
                }
                .tint(nil)
            }
        }
        .overlay(
            ProgressView(value: state.watchProgress, total: 1)
                .progressViewStyle(RoundedRectProgressViewStyle())
                .padding(.top, toolbarInset)
                .offset(y: progressViewOffset)
                .opacity(showGlass),
            alignment: .top
        )
        .animation(.easeInOut(duration: AnimationConstants.defaultDuration), value: showGlass)
        .scrollEdgeEffectHidden(showGlass == 0, for: .top)
        .scrollEdgeEffectHidden(for: .bottom)
        .ignoresSafeArea(edges: .top)
        .onGeometryChange(for: CGFloat.self, of: { $0.safeAreaInsets.top }, action: { toolbarInset = $0 })
        .toastView(toast: $toast)
    }

    private var loadErrorView: some View {
        EmptyStateView(
            systemName: "exclamationmark.triangle",
            title: state.errorTitle,
            buttonText: state.errorRetryText,
            action: onRetry
        )
    }

    private var seasonDetailsContent: some View {
        ParallaxView(
            imageHeight: DimensionConstants.imageHeight,
            collapsedImageHeight: DimensionConstants.collapsedImageHeight,
            header: { proxy in
                headerContent(
                    progress: proxy.getTitleOpacity(
                        geometry: proxy,
                        imageHeight: DimensionConstants.imageHeight,
                        collapsedImageHeight: DimensionConstants.collapsedImageHeight
                    ),
                    headerHeight: proxy.getHeightForHeaderImage(proxy)
                )
            },
            content: {
                if !state.seasonOverview.isEmpty {
                    Text(state.overviewTitle)
                        .textStyle(appTheme.typography.titleLarge)
                        .foregroundStyle(.appOnSurface)
                        .lineLimit(1)
                        .padding(.top, appTheme.spacing.large)
                        .padding(.horizontal)
                        .frame(maxWidth: .infinity, alignment: .leading)

                    OverviewBoxView(
                        overview: state.seasonOverview,
                        showMoreLabel: state.showMoreLabel,
                        showLessLabel: state.showLessLabel
                    )
                    .padding()
                }

                if state.showEpisodesError {
                    loadErrorView
                        .padding(.vertical, appTheme.spacing.large)
                } else if state.showUnaired {
                    Text(state.unairedMessage)
                        .textStyle(appTheme.typography.bodyMedium)
                        .foregroundStyle(.appOnSurfaceVariant)
                        .multilineTextAlignment(.center)
                        .frame(maxWidth: .infinity)
                        .padding(.horizontal, appTheme.spacing.medium)
                        .padding(.vertical, appTheme.spacing.large)
                        .accessibilityIdentifier(state.unairedMessageTestTag)
                } else if !state.episodes.isEmpty {
                    EpisodeListView(
                        title: state.episodesTitle,
                        episodeCount: state.episodeCount,
                        watchProgress: state.watchProgress,
                        expandEpisodeItems: state.expandEpisodeItems,
                        isSeasonWatched: state.isSeasonWatched,
                        items: state.episodes,
                        dayLabelFormat: dayLabelFormat,
                        tbdLabel: state.tbdLabel,
                        onEpisodeHeaderClicked: onEpisodeHeaderClicked,
                        onWatchedStateClicked: onWatchedStateClicked,
                        onEpisodeWatchToggle: onEpisodeWatchToggle,
                        onEpisodeWatchLongPress: onEpisodeWatchLongPress,
                        onEpisodeTapped: onEpisodeTapped,
                        episodeMenuItems: episodeMenuItems
                    )
                }

                Spacer().frame(height: appTheme.spacing.large)

                CastListView(title: state.castTitle, casts: state.casts, itemPadding: \.xxSmall, onCastClicked: onCastClicked)
            },
            onScroll: { offset in
                showGlass = ParallaxConstants.glassOpacity(from: offset)

                let startOffset = CGFloat(245)
                let endOffset = 0
                progressViewOffset = max(CGFloat(endOffset), startOffset + offset)
            }
        )
    }

    private func headerContent(progress: CGFloat, headerHeight: CGFloat) -> some View {
        GlassHeaderView(imageUrl: state.imageUrl, height: headerHeight) {
            VStack {
                Spacer()
                HStack(spacing: appTheme.spacing.medium) {
                    galleryAffordance
                    rateAffordance
                    Spacer()
                }
                .padding(.horizontal, appTheme.spacing.medium)
                .padding(.vertical, appTheme.spacing.xLarge)
            }
            .frame(height: headerHeight)
            .opacity(1 - progress)
        }
    }

    private var galleryAffordance: some View {
        HStack(spacing: appTheme.spacing.xSmall) {
            Image(systemName: "photo.fill.on.rectangle.fill")
                .textStyle(appTheme.typography.bodyMedium)
                .foregroundStyle(.appOnSurface)

            Text(seasonImagesCountFormat(state.seasonImages.count))
                .textStyle(appTheme.typography.bodyMedium)
                .foregroundStyle(.appOnSurface)
                .lineLimit(1)
        }
        .padding(.horizontal, appTheme.spacing.medium)
        .padding(.vertical, appTheme.spacing.xSmall)
        .overlay(
            Capsule()
                .stroke(.appOnSurface, lineWidth: 1)
        )
        .contentShape(Capsule())
        .onTapGesture {
            onGalleryTap()
        }
    }

    private var rateAffordance: some View {
        Button(action: onRateClicked) {
            HStack(spacing: appTheme.spacing.xSmall) {
                Image(systemName: state.userRating != nil ? "star.fill" : "star")
                    .textStyle(appTheme.typography.bodyMedium)
                    .foregroundStyle(.appOnSurface)

                Text(state.rateLabel)
                    .textStyle(appTheme.typography.bodyMedium)
                    .foregroundStyle(.appOnSurface)
            }
            .padding(.horizontal, appTheme.spacing.medium)
            .padding(.vertical, appTheme.spacing.xSmall)
            .overlay(
                Capsule()
                    .stroke(.appOnSurface, lineWidth: 1)
            )
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .testTag(state.rateButtonTestTag)
    }
}

private enum DimensionConstants {
    static let imageHeight: CGFloat = 350
    static let collapsedImageHeight: CGFloat = 120.0
}

#Preview("Theme") {
    SeasonDetailsScreenPreview()
        .appPreview()
}

#Preview("Tinted") {
    let tint = TvManiacColorScheme.aqua
    SeasonDetailsScreenPreview()
        .appTheme(DarkTheme().withPageColors(PageColors(
            background: tint.background,
            surface: tint.surface,
            surfaceVariant: tint.surfaceVariant
        )))
}

private struct SeasonDetailsScreenPreview: View {
    var body: some View {
        SeasonDetailsScreen(
            state: SeasonDetailsScreen.State(
                seasonName: "Season 1",
                imageUrl: nil,
                seasonOverview: "Set in Utopian Piltover and the oppressed underground of Zaun, the story follows the origins of two champions.",
                episodeCount: 9,
                watchProgress: 0.3,
                expandEpisodeItems: false,
                isSeasonWatched: false,
                showError: false,
                seasonImages: [],
                episodes: [],
                casts: [],
                userRating: 9,
                errorTitle: "Something went wrong",
                errorRetryText: "Retry",
                overviewTitle: "Season Overview",
                showMoreLabel: "Show more",
                showLessLabel: "Show less",
                episodesTitle: "Episodes",
                castTitle: "Cast",
                tbdLabel: "TBD"
            ),
            seasonImagesCountFormat: { "\($0) Images" },
            dayLabelFormat: { "\($0) days" },
            toast: .constant(nil),
            onBack: {},
            onRetry: {},
            onGalleryTap: {},
            onEpisodeHeaderClicked: {},
            onWatchedStateClicked: {},
            onEpisodeWatchToggle: { _ in }
        )
    }
}
