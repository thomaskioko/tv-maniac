@testable import EpisodeDetailUI
import SwiftUI
import XCTest

final class EpisodePickerPresentationTest: AccessibilityHostTestCase {
    private var sent: [EpisodeDetailsScreenAction] = []
    private let model = ScreenModel()

    func test_shouldOpenThePickerGivenThePillIsActivated() throws {
        model.state = .preview()
        host(ModelList(model: model) { [unowned self] in sent.append($0) })

        let pill = try node("S02E02, Go to episode")
        XCTAssertTrue(pill.accessibilityTraits.contains(.button))
        XCTAssertGreaterThanOrEqual(pill.accessibilityFrame.height, 43.9)
        XCTAssertTrue(pill.accessibilityActivate())

        XCTAssertEqual(sent, [.pickerOpened])
    }

    func test_shouldPresentTheSheetGivenThePickerIsOpen() {
        model.state = .preview(picker: .preview())

        host(screen(model.state), settling: 1.5)

        XCTAssertTrue(presentedNodes().contains { $0.accessibilityLabel == "Go to episode" })
    }

    func test_shouldOfferOnlyFullHeightGivenTheTextGrowsToAnAccessibilitySize() {
        let text = TextSize()
        host(SizedScreen(text: text, screen: screen(.preview(picker: .preview()))), settling: 1.5)
        XCTAssertEqual(presentedDetentCount(), 2)

        text.size = .accessibility5
        settle(1)

        XCTAssertEqual(presentedDetentCount(), 1)
    }

    func test_shouldPresentNoSheetGivenThePickerIsClosed() {
        host(screen(.preview()), settling: 1.5)

        XCTAssertTrue(presentedNodes().isEmpty)
    }

    func test_shouldSendDismissedOnceGivenTheViewerDismissesTheSheet() {
        screen(.preview(picker: .preview())).isPickerShown.wrappedValue = false

        XCTAssertEqual(sent, [.pickerDismissed])
    }

    func test_shouldSendNothingMoreGivenTheSheetClosesAfterThePickerIsClosed() {
        screen(.preview()).isPickerShown.wrappedValue = false

        XCTAssertEqual(sent, [])
    }

    private func screen(_ state: EpisodeDetailsScreen.State) -> EpisodeDetailsScreen {
        EpisodeDetailsScreen(state: state, toast: .constant(nil), onAction: { [unowned self] in sent.append($0) })
    }
}

private final class TextSize: ObservableObject {
    @Published var size = DynamicTypeSize.large
}

private struct SizedScreen: View {
    @ObservedObject var text: TextSize
    let screen: EpisodeDetailsScreen

    var body: some View {
        screen.environment(\.dynamicTypeSize, text.size)
    }
}
