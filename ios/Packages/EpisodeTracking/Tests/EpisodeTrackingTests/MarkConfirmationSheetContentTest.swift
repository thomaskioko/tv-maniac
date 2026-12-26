import Components
import DesignSystem
import EpisodeTrackingUI
import SnapshotTestingLib
import SwiftUI
import XCTest

class MarkConfirmationSheetContentTest: SnapshotTestCase {
    func test_MarkConfirmationSheetContent_Loading() {
        let view = makeSheet(message: "", confirmLabel: "Mark watched", isLoading: true, isConfirmEnabled: false)
        view.assertSnapshot(layout: .defaultDevice, testName: "MarkConfirmationSheetContent_Loading")
    }

    func test_MarkConfirmationSheetContent_WithCount() {
        let view = makeSheet()
        view.assertSnapshot(layout: .defaultDevice, testName: "MarkConfirmationSheetContent_WithCount")
    }

    func test_MarkConfirmationSheetContent_ZeroCount() {
        let view = makeSheet(message: "There are no episodes to mark.", confirmLabel: "Mark watched", isConfirmEnabled: false)
        view.assertSnapshot(layout: .defaultDevice, testName: "MarkConfirmationSheetContent_ZeroCount")
    }

    func test_MarkConfirmationSheetContent_Error() {
        let view = makeSheet(toast: Toast(type: .error, title: "Error", message: "Something went wrong. Please try again."))
        view.assertSnapshot(layout: .defaultDevice, testName: "MarkConfirmationSheetContent_Error")
    }

    func test_MarkConfirmationSheetContent_CountFailed() {
        let view = makeSheet(
            message: "",
            confirmLabel: "Mark watched",
            toast: Toast(type: .error, title: "Error", message: "Something went wrong. Please try again.")
        )
        view.assertSnapshot(layout: .defaultDevice, testName: "MarkConfirmationSheetContent_CountFailed")
    }

    private func makeSheet(
        message: String = "Mark 4 episodes as watched?",
        confirmLabel: String = "Mark 4",
        isLoading: Bool = false,
        isConfirmEnabled: Bool = true,
        toast: Toast? = nil
    ) -> some View {
        MarkConfirmationSheetContent(
            title: "Mark this season watched?",
            message: message,
            confirmLabel: confirmLabel,
            cancelLabel: "Cancel",
            isLoading: isLoading,
            isConfirmEnabled: isConfirmEnabled,
            toast: .constant(toast),
            onConfirm: {},
            onCancel: {}
        )
        .appPreview()
    }
}
