import Combine
import DesignSystem
import SwiftUI

public struct CarouselView<T, Content: View>: View {
    private let items: [T]
    @Binding private var currentIndex: Int
    private let onItemScrolled: (T) -> Void
    private let onDraggingChanged: ((Bool) -> Void)?
    private let content: (Int) -> Content

    @Environment(\.scenePhase) private var scenePhase
    @State private var timerCancellable: Cancellable?
    @State private var scrollPosition: Int?

    public init(
        items: [T],
        currentIndex: Binding<Int>,
        onItemScrolled: @escaping (T) -> Void,
        onDraggingChanged: ((Bool) -> Void)? = nil,
        content: @escaping (Int) -> Content
    ) {
        self.items = items
        _currentIndex = currentIndex
        self.onItemScrolled = onItemScrolled
        self.onDraggingChanged = onDraggingChanged
        self.content = content
    }

    public var body: some View {
        GeometryReader { geometry in
            let itemWidth = geometry.size.width

            ScrollView(.horizontal, showsIndicators: false) {
                LazyHStack(spacing: 0) {
                    ForEach(items.indices, id: \.self) { index in
                        content(index)
                            .frame(width: itemWidth)
                            .id(index)
                    }
                }
                .scrollTargetLayout()
            }
            .scrollTargetBehavior(.paging)
            .scrollPosition(id: $scrollPosition, anchor: .center)
            .onChange(of: scrollPosition) { _, newValue in
                if let newIndex = newValue {
                    currentIndex = newIndex
                    notifyActiveItem()
                }
                stopAutoScroll()
                setupAutoScroll()
                onDraggingChanged?(false)
            }
            .onChange(of: geometry.size.width) {
                realignToCurrentPage()
            }
            .onAppear {
                snapToCurrentPage()
            }
            .onChange(of: scenePhase) { _, newPhase in
                handleScenePhaseChange(newPhase)
            }
        }
        .onAppear {
            setupAutoScroll()
            notifyActiveItem()
        }
        .onDisappear {
            stopAutoScroll()
        }
    }

    private func handleScenePhaseChange(_ phase: ScenePhase) {
        switch phase {
        case .active:
            setupAutoScroll()
            realignToCurrentPage()
        case .inactive, .background:
            stopAutoScroll()
        @unknown default:
            break
        }
    }

    private var withoutAnimation: Transaction {
        var transaction = Transaction()
        transaction.disablesAnimations = true
        return transaction
    }

    private func snapToCurrentPage() {
        guard items.indices.contains(currentIndex) else { return }
        withTransaction(withoutAnimation) {
            scrollPosition = currentIndex
        }
    }

    private func realignToCurrentPage() {
        withTransaction(withoutAnimation) {
            scrollPosition = nil
        }
        DispatchQueue.main.async {
            snapToCurrentPage()
        }
    }

    private func setupAutoScroll() {
        guard items.count > 1, !holdsStillForUITests else { return }
        stopAutoScroll()
        let itemCount = items.count
        timerCancellable = Timer.publish(every: 5, on: .main, in: .common)
            .autoconnect()
            .sink { _ in
                withAnimation(.easeOut(duration: 0.8)) {
                    scrollPosition = ((scrollPosition ?? currentIndex) + 1) % itemCount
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
