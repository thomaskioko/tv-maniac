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
            PosterItemView(
                title: item.title,
                posterUrl: item.posterUrl,
                imageType: .backdrop,
                posterWidth: geometry.size.width,
                posterHeight: geometry.size.height,
                processorHeight: CarouselConstants.fixedImageHeight
            )
            .accessibilityLabel(item.title)
            .onTapGesture {
                onShowClicked(item.showId)
            }
        }
    }

    enum CarouselConstants {
        static let headerHeight: CGFloat = 580
        static let fixedImageHeight: CGFloat = headerHeight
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
        VStack(alignment: .leading) {
            Text(show.title)
                .textStyle(appTheme.typography.headlineLarge)
                .foregroundStyle(.appOnSurface)
                .lineLimit(1)
                .frame(maxWidth: .infinity, alignment: .center)

            if let overview = show.overview {
                Text(overview)
                    .textStyle(appTheme.typography.bodyLarge)
                    .foregroundStyle(.appOnSurface.opacity(0.9))
                    .multilineTextAlignment(.leading)
                    .lineLimit(4)
            }

            Color.clear
                .frame(height: DiscoverFeaturedContent.CarouselConstants.indicatorHeight)
                .padding(.top, appTheme.spacing.xSmall)
        }
        .modifier(fade)
        .padding(.horizontal)
        .padding(.leading, safeArea.leading)
        .padding(.trailing, safeArea.trailing)
        .padding(.bottom, appTheme.spacing.medium)
        .frame(maxWidth: .infinity, alignment: .leading)
        .allowsHitTesting(false)
        .background(
            LinearGradient(
                stops: [
                    .init(color: appTheme.colors.background, location: 0),
                    .init(color: appTheme.colors.background, location: 0.3),
                    .init(color: appTheme.colors.background.opacity(0.9), location: 0.5),
                    .init(color: appTheme.colors.background.opacity(0.7), location: 0.65),
                    .init(color: appTheme.colors.background.opacity(0.4), location: 0.8),
                    .init(color: .clear, location: 1.0),
                ],
                startPoint: .bottom,
                endPoint: .top
            )
            .padding(.top, -120)
            .ignoresSafeArea(.container, edges: .horizontal)
            .allowsHitTesting(false)
        )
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
