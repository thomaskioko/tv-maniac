import Components
import DesignSystem
import Models
import SnapshotTestingLib
import SwiftUI
import XCTest

class ToastViewTest: SnapshotTestCase {
    func test_ToastView_Info() {
        ToastView(
            type: .info,
            title: "Info",
            message: "Lorem ipsum dolor sit amet, consectetur adipiscing elit.",
            onCancelTapped: {}
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "ToastView_Info")
    }

    func test_ToastView_Success() {
        ToastView(
            type: .success,
            title: "Success",
            message: "Lorem ipsum dolor sit amet, consectetur adipiscing elit.",
            onCancelTapped: {}
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "ToastView_Success")
    }

    func test_ToastView_Warning() {
        ToastView(
            type: .warning,
            title: "Warning",
            message: "Lorem ipsum dolor sit amet, consectetur adipiscing elit.",
            onCancelTapped: {}
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "ToastView_Warning")
    }

    func test_ToastView_Error() {
        ToastView(
            type: .error,
            title: "Error",
            message: "Lorem ipsum dolor sit amet, consectetur adipiscing elit.",
            onCancelTapped: {}
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "ToastView_Error")
    }

    func test_ToastViewKeepsTheWholeMessageAtAccessibilitySizes() {
        let message = "Something went wrong with TMDB. Try again later or update the app."

        XCTAssertGreaterThan(
            toastHeight(message: "\(message) \(message)", dynamicTypeSize: .accessibility5),
            toastHeight(message: message, dynamicTypeSize: .accessibility5)
        )
    }

    private func toastHeight(message: String, dynamicTypeSize: DynamicTypeSize) -> CGFloat {
        let toast = ToastView(type: .error, title: "Error", message: message, onCancelTapped: {})
            .environment(\.dynamicTypeSize, dynamicTypeSize)

        return UIHostingController(rootView: toast)
            .sizeThatFits(in: CGSize(width: 390, height: UIView.layoutFittingExpandedSize.height))
            .height
    }
}
