@testable import Components
import DesignSystem
import SwiftUI
import XCTest

class EpisodeRowMenuTest: XCTestCase {
    func test_EpisodeRowMenu_StartsASectionAtEachItemThatStartsAGroup() {
        let items = [
            EpisodeRowMenuItem(id: "MarkWatched", label: "Mark watched"),
            EpisodeRowMenuItem(id: "MarkSeason", label: "Mark season watched"),
            EpisodeRowMenuItem(id: "OpenShow", label: "Open show", startsGroup: true),
            EpisodeRowMenuItem(id: "StopTracking", label: "Stop Tracking", startsGroup: true),
        ]

        XCTAssertEqual(items.groups.map { $0.map(\.id) }, [["MarkWatched", "MarkSeason"], ["OpenShow"], ["StopTracking"]])
    }

    func test_EpisodeRowMenu_HasNoSectionWithoutItems() {
        XCTAssertTrue([EpisodeRowMenuItem]().groups.isEmpty)
    }

    @MainActor
    func test_EpisodeRowMenuPreview_BlursTheImageWhenSpoilersAreHidden() {
        var blurred: Bool?
        let preview = EpisodeRowMenuPreview(theme: LightTheme(), blurImage: true, width: nil, content: BlurProbe { blurred = $0 })

        _ = ImageRenderer(content: preview).uiImage

        XCTAssertEqual(blurred, true)
    }

    @MainActor
    func test_EpisodeRowMenuPreview_IsAsWideAsTheRow() {
        let preview = EpisodeRowMenuPreview(theme: LightTheme(), blurImage: false, width: 370, content: Text("Pilot"))

        XCTAssertEqual(ImageRenderer(content: preview).uiImage?.size.width, 370)
    }
}

private struct BlurProbe: View {
    @Environment(\.blurImage) private var blurImage

    let onRead: (Bool) -> Void

    var body: some View {
        onRead(blurImage)
        return Color.clear.frame(width: 1, height: 1)
    }
}
