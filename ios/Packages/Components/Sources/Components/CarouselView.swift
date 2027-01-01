import Combine
import DesignSystem
import SwiftUI

public struct CarouselView<T, Poster: View, Info: View>: View {
    private let items: [T]
    @Binding private var currentIndex: Int
    private let onItemScrolled: (T) -> Void
    private let poster: (Int) -> Poster
    private let info: (Int, CarouselInfoFade) -> Info

    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var timerCancellable: Cancellable?
    @State private var scrollPosition = ScrollPosition(edge: .leading)
    @State private var motion: CarouselMotion
    @State private var fadingPage: Int?

    public init(
        items: [T],
        currentIndex: Binding<Int>,
        motion: CarouselMotion = CarouselMotion(),
        onItemScrolled: @escaping (T) -> Void,
        @ViewBuilder poster: @escaping (Int) -> Poster,
        @ViewBuilder info: @escaping (Int, CarouselInfoFade) -> Info
    ) {
        self.items = items
        _currentIndex = currentIndex
        _motion = State(initialValue: motion)
        self.onItemScrolled = onItemScrolled
        self.poster = poster
        self.info = info
    }

    public var body: some View {
        GeometryReader { geometry in
            let pageWidth = geometry.size.width
            let imageLag = reduceMotion ? 0 : CarouselConstants.imageLag

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 0) {
                    ForEach(items.indices, id: \.self) { index in
                        page(index, width: pageWidth, imageLag: imageLag)
                    }
                }
            }
            .scrollTargetBehavior(.paging)
            .scrollPosition($scrollPosition)
            .onScrollGeometryChange(for: CarouselOffset.self) { scroll in
                CarouselOffset(
                    x: scroll.contentOffset.x,
                    pageWidth: scroll.containerSize.width,
                    contentWidth: scroll.contentSize.width
                )
            } action: { previous, offset in
                follow(offset, after: previous)
            }
            .onScrollPhaseChange { _, phase in
                handleScrollPhaseChange(phase)
            }
        }
        .ignoresSafeArea(.container, edges: .horizontal)
        .onChange(of: scenePhase) { _, phase in
            handleScenePhaseChange(phase)
        }
        .onChange(of: items.count) {
            startOnCurrentPage()
        }
        .onAppear {
            startOnCurrentPage()
        }
        .onDisappear {
            stopAutoScroll()
        }
    }

    private func page(_ index: Int, width: CGFloat, imageLag: CGFloat) -> some View {
        let isFading = index == fadingPage
        let coveredPages = isFading ? currentIndex - index : 0

        return poster(index)
            .visualEffect { image, page in
                image.offset(x: -page.frame(in: .scrollView(axis: .horizontal)).minX * imageLag)
            }
            .frame(width: width)
            .overlay(alignment: .bottom) {
                info(index, CarouselInfoFade(isFading: isFading))
            }
            .clipped()
            .compositingGroup()
            .animation(isFading ? CarouselConstants.pageFade : nil) { page in
                page.opacity(isFading ? 0 : 1)
            }
            .allowsHitTesting(!isFading)
            .offset(x: width * CGFloat(coveredPages))
            .zIndex(isFading ? 1 : 0)
    }

    private func startOnCurrentPage() {
        guard !items.isEmpty else { return }
        fadingPage = nil
        currentIndex = min(max(currentIndex, 0), items.count - 1)
        notifyActiveItem()
        guard !motion.isMoving else { return }
        restOnCurrentPage()
        setupAutoScroll()
    }

    private func follow(_ offset: CarouselOffset, after previous: CarouselOffset) {
        motion.offset = offset
        guard motion.isMoving else {
            if offset.hasNewLayout(since: previous) {
                restOnCurrentPage()
            }
            return
        }
        let page = offset.nearestPage(of: items.count)
        guard page != currentIndex else { return }
        currentIndex = page
        notifyActiveItem()
    }

    private func handleScrollPhaseChange(_ phase: ScrollPhase) {
        motion.isMoving = phase != .idle
        if phase == .idle {
            restOnCurrentPage()
            setupAutoScroll()
        } else {
            fadingPage = nil
            stopAutoScroll()
        }
    }

    private func handleScenePhaseChange(_ phase: ScenePhase) {
        switch phase {
        case .active:
            motion.isMoving = false
            restOnCurrentPage()
            setupAutoScroll()
        case .inactive, .background:
            stopAutoScroll()
        @unknown default:
            break
        }
    }

    private func restOnCurrentPage() {
        guard items.indices.contains(currentIndex), !motion.offset.rests(on: currentIndex) else { return }
        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) {
            scrollPosition.scrollTo(x: motion.offset.pageWidth * CGFloat(currentIndex))
        }
    }

    private func setupAutoScroll() {
        stopAutoScroll()
        guard items.count > 1, !holdsStillForUITests else { return }
        timerCancellable = Timer.publish(every: 5, on: .main, in: .common)
            .autoconnect()
            .sink { _ in
                fadeToNextPage()
            }
    }

    private func fadeToNextPage() {
        guard !motion.isMoving else { return }
        fadingPage = currentIndex
        currentIndex = (currentIndex + 1) % items.count
        restOnCurrentPage()
        notifyActiveItem()
    }

    /// Most UI tests cannot assert which item is on screen while the carousel moves on its own. Only
    /// a UI test sets the stub scenario, so it doubles as the signal to hold still, unless the test
    /// asks for autoscroll.
    private var holdsStillForUITests: Bool {
        let environment = ProcessInfo.processInfo.environment
        return environment["TVMANIAC_STUB_SCENARIO"] != nil && environment["TVMANIAC_CAROUSEL_AUTOSCROLL"] == nil
    }

    private func stopAutoScroll() {
        timerCancellable?.cancel()
        timerCancellable = nil
    }

    private func notifyActiveItem() {
        guard !items.isEmpty, items.indices.contains(currentIndex) else { return }
        onItemScrolled(items[currentIndex])
    }
}

public struct CarouselInfoFade: ViewModifier {
    let isFading: Bool

    public func body(content: Content) -> some View {
        content.animation(isFading ? CarouselConstants.infoFade : nil) { info in
            info.opacity(isFading ? 0 : 1)
        }
    }
}

private enum CarouselConstants {
    static let imageLag: CGFloat = 0.3
    static let infoFade = Animation.easeOut(duration: 0.25)
    static let pageFade = Animation.easeInOut(duration: 1.0).delay(0.2)
}
