import Components
import DesignSystem
import Models
import SwiftUI

public struct DiscoverFeaturedContent: View {
    @Environment(\.appTheme) private var appTheme

    private let shows: [SwiftShow]
    @Binding private var currentIndex: Int
    private let pagerTag: String?
    private let onShowClicked: (Int64) -> Void
    private let onIndexChanged: (Int) -> Void

    public init(
        shows: [SwiftShow],
        currentIndex: Binding<Int>,
        pagerTag: String? = nil,
        onShowClicked: @escaping (Int64) -> Void,
        onIndexChanged: @escaping (Int) -> Void
    ) {
        self.shows = shows
        _currentIndex = currentIndex
        self.pagerTag = pagerTag
        self.onShowClicked = onShowClicked
        self.onIndexChanged = onIndexChanged
    }

    public var body: some View {
        GeometryReader { proxy in
            let scrollY = proxy.frame(in: .named("discoverScroll")).minY

            headerContent(safeArea: proxy.safeAreaInsets)
                .frame(width: proxy.size.width, height: CarouselConstants.headerHeight + max(scrollY, 0))
                .overlay(alignment: .bottom) {
                    pageIndicator
                }
                .offset(y: -max(scrollY, 0))
                .preference(key: DiscoverScrollOffsetKey.self, value: scrollY)
        }
        .frame(height: CarouselConstants.headerHeight)
    }

    @ViewBuilder
    private func headerContent(safeArea: EdgeInsets) -> some View {
        if shows.isEmpty {
            ProgressView()
                .progressViewStyle(CircularProgressViewStyle())
                .scaleEffect(1.5)
                .tint(appTheme.colors.accent)
        } else {
            CarouselView(
                items: shows,
                currentIndex: $currentIndex,
                onItemScrolled: { _ in
                    onIndexChanged(currentIndex)
                },
                poster: { index in
                    carouselItemView(item: shows[index])
                },
                info: { index, fade in
                    FeaturedInfoOverlay(show: shows[index], fade: fade, safeArea: safeArea)
                }
            )
            .testTag(pagerTag)
        }
    }

    private var pageIndicator: some View {
        CircularIndicator(
            totalItems: shows.count,
            currentIndex: currentIndex,
            isDragging: false
        )
        .frame(height: CarouselConstants.indicatorHeight)
        .padding(.bottom, appTheme.spacing.medium)
        .allowsHitTesting(false)
        .transaction { transaction in
            transaction.animation = nil
        }
    }

    private func carouselItemView(item: SwiftShow) -> some View {
        GeometryReader { geometry in
            GlassHeaderView(imageUrl: item.headerImageUrl, height: CarouselConstants.headerHeight)
                .onTapGesture {
                    onShowClicked(item.showId)
                }
                .accessibilityElement()
                .accessibilityLabel(item.title)
                .accessibilityAddTraits(.isImage)
                .scaleEffect(geometry.size.height / CarouselConstants.headerHeight, anchor: .top)
        }
    }

    enum CarouselConstants {
        static let headerHeight: CGFloat = 580
        static let indicatorHeight: CGFloat = 10
    }
}

public struct DiscoverScrollOffsetKey: PreferenceKey {
    public static let defaultValue: CGFloat = 0

    public static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = nextValue()
    }
}

struct FeaturedInfoOverlay: View {
    @Environment(\.appTheme) private var appTheme

    let show: SwiftShow
    let fade: CarouselInfoFade
    let safeArea: EdgeInsets

    var body: some View {
        VStack(spacing: 0) {
            ShowLogoView(title: show.title, logoUrl: show.logoUrl)
                .frame(maxWidth: DiscoverFeaturedContent.CarouselConstants.headerHeight)

            VStack {
                if let overview = show.overview {
                    Text(overview)
                        .textStyle(appTheme.typography.bodyLarge)
                        .foregroundStyle(.appOnSurface.opacity(0.9))
                        .multilineTextAlignment(.leading)
                        .lineLimit(4)
                }
            }
            .padding(.horizontal, appTheme.spacing.medium)
            .padding(.top, appTheme.spacing.xSmall)
            .padding(.bottom, appTheme.spacing.medium + DiscoverFeaturedContent.CarouselConstants.indicatorHeight + appTheme.spacing.xSmall)
            .frame(
                maxWidth: .infinity,
                minHeight: DiscoverFeaturedContent.CarouselConstants.headerHeight * (1 - GlassHeaderDefaults.logoBottom),
                alignment: .top
            )
        }
        .modifier(fade)
        .padding(.leading, safeArea.leading)
        .padding(.trailing, safeArea.trailing)
        .allowsHitTesting(false)
    }
}

#Preview("Featured - Empty") {
    ScrollView {
        DiscoverFeaturedContent(
            shows: [],
            currentIndex: .constant(0),
            onShowClicked: { _ in },
            onIndexChanged: { _ in }
        )
    }
    .appPreview()
}

#Preview("Featured - Content") {
    let sampleShows: [SwiftShow] = [
        SwiftShow(
            showId: 1,
            title: "Breaking Bad",
            posterUrl: nil,
            backdropUrl: nil,
            inLibrary: false,
            overview: "A chemistry teacher diagnosed with cancer turns to manufacturing methamphetamine."
        ),
        SwiftShow(
            showId: 2,
            title: "Game of Thrones",
            posterUrl: nil,
            backdropUrl: nil,
            inLibrary: true,
            overview: "Nine noble families fight for control of the lands of Westeros."
        ),
    ]
    ScrollView {
        DiscoverFeaturedContent(
            shows: sampleShows,
            currentIndex: .constant(0),
            onShowClicked: { _ in },
            onIndexChanged: { _ in }
        )
    }
    .appPreview()
}

#Preview("Featured - Logo") {
    featuredPreview(logoUrl: "https://image.tmdb.org/t/p/w500/wheCC4cPW4dQ1fNZzBsZ5BBbsUJ.png")
}

#Preview("Featured - Title") {
    featuredPreview(logoUrl: nil)
}

private func featuredPreview(logoUrl: String?) -> some View {
    ScrollView {
        DiscoverFeaturedContent(
            shows: [
                SwiftShow(
                    showId: 1,
                    title: "Arcane",
                    posterUrl: nil,
                    inLibrary: false,
                    overview: "Two sisters fight on rival sides of a war between the cities of Piltover and Zaun.",
                    logoUrl: logoUrl,
                    headerImageUrl: "https://image.tmdb.org/t/p/w780/fqldf2t8ztc9aiwn3k6mlX3tvRT.jpg"
                ),
            ],
            currentIndex: .constant(0),
            onShowClicked: { _ in },
            onIndexChanged: { _ in }
        )
    }
    .appPreview()
}
