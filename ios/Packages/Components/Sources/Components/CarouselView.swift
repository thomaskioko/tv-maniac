import Combine
import DesignSystem
import SwiftUI

public struct CarouselView<T, Content: View>: View {
    private let items: [T]
    @Binding private var currentIndex: Int
    private let motion: CarouselMotion
    private let onItemScrolled: (T) -> Void
    private let content: (Int) -> Content

    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var timerCancellable: Cancellable?
    @State private var scrollPosition = ScrollPosition(edge: .leading)

    public init(
        items: [T],
        currentIndex: Binding<Int>,
        motion: CarouselMotion,
        onItemScrolled: @escaping (T) -> Void,
        content: @escaping (Int) -> Content
    ) {
        self.items = items
        _currentIndex = currentIndex
        self.motion = motion
        self.onItemScrolled = onItemScrolled
        self.content = content
    }

    public var body: some View {
        GeometryReader { geometry in
            let pageWidth = geometry.size.width
            let imageLag = reduceMotion ? 0 : CarouselConstants.imageLag

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 0) {
                    ForEach(items.indices, id: \.self) { index in
                        content(index)
                            .visualEffect { image, page in
                                image.offset(x: -page.frame(in: .scrollView(axis: .horizontal)).minX * imageLag)
                            }
                            .frame(width: pageWidth)
                            .clipped()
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

    private func startOnCurrentPage() {
        guard !items.isEmpty else { return }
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
        let itemCount = items.count
        timerCancellable = Timer.publish(every: 5, on: .main, in: .common)
            .autoconnect()
            .sink { _ in
                motion.isMoving = true
                withAnimation(.easeOut(duration: 0.8)) {
                    scrollPosition.scrollTo(x: motion.offset.pageWidth * CGFloat((currentIndex + 1) % itemCount))
                }
            }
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

private enum CarouselConstants {
    static let imageLag: CGFloat = 0.3
}
