import Components
import DesignSystem
import Models
@testable import SettingsUI
import SnapshotTestingLib
import SwiftUI
import XCTest

extension SettingsScreenTest {
    private var previewDescription: String {
        "Preview of the chosen episode card"
    }

    @MainActor
    func test_shouldReadThePreviewAsOneImageGivenEachStyle() throws {
        for style in SwiftEpisodeCardStyle.allCases {
            try withNodes(of: page(episodeCardStyleItem(style: style))) { nodes in
                let previews = nodes.filter { $0.accessibilityLabel == previewDescription }
                XCTAssertEqual(previews.count, 1, "\(style)")
                XCTAssertEqual(previews.first?.accessibilityTraits.contains(.image), true, "\(style)")
                let buttons = nodes.filter { $0.accessibilityTraits.contains(.button) }.compactMap(\.accessibilityLabel)
                XCTAssertEqual(buttons, ["Detailed", "Compact", "Poster"], "\(style)")
                XCTAssertFalse(
                    nodes.contains { $0.accessibilityLabel?.contains("A New Beginning") == true },
                    "The card of the \(style) preview is read on its own."
                )
            }
        }
    }

    @MainActor
    func test_shouldMarkTheChipOfTheChosenStyleAsSelected() throws {
        try withNodes(of: page(episodeCardStyleItem(style: .compact))) { nodes in
            let selected = nodes.filter { $0.accessibilityTraits.contains(.selected) }.compactMap(\.accessibilityLabel)
            XCTAssertEqual(selected, ["Compact"])
        }
    }

    @MainActor
    func test_shouldSelectTheStyleGivenItsChipIsTapped() throws {
        var chosen: [String] = []
        let item = episodeCardStyleItem(onSelect: { chosen.append($0) })

        try withNodes(of: page(item)) { nodes in
            let chip = try XCTUnwrap(nodes.first { $0.accessibilityLabel == "Poster" })
            XCTAssertTrue(chip.accessibilityActivate())
        }

        XCTAssertEqual(chosen, ["Poster"])
    }

    @MainActor
    func test_shouldKeepThePreviewSharpGivenSpoilersAreHidden() throws {
        for style in [SwiftEpisodeCardStyle.compact, .poster] {
            let images = try [false, true].map { hidesSpoilers in
                let page = page(episodeCardStyleItem(style: style)).frame(width: 390).blurImage(hidesSpoilers)
                return try XCTUnwrap(ImageRenderer(content: page).uiImage?.pngData())
            }

            XCTAssertEqual(images[0], images[1], "\(style)")
        }
    }

    @MainActor
    func test_shouldShowTheNewCardAtOnceGivenReduceMotionIsOn() throws {
        try assertOldCardStays(false, reducesMotion: true)
    }

    @MainActor
    func test_shouldAnimateTheChangeGivenReduceMotionIsOff() throws {
        try assertOldCardStays(true, reducesMotion: false)
    }

    @MainActor
    private func assertOldCardStays(_ stays: Bool, reducesMotion: Bool) throws {
        let model = EpisodeCardStyleModel(item: episodeCardStyleItem(style: .detailed))
        let view = EpisodeCardStyleModelHost(model: model)
            .environment(\._accessibilityReduceMotion, reducesMotion)

        try withNodes(of: view) { nodes in
            let preview = try XCTUnwrap(nodes.first { $0.accessibilityLabel == previewDescription })
            XCTAssertGreaterThanOrEqual(preview.accessibilityFrame.height, 340)

            model.item = episodeCardStyleItem(style: .compact)
            RunLoop.main.run(until: Date(timeIntervalSinceNow: 0.1))

            let height = preview.accessibilityFrame.height
            XCTAssertEqual(height > 121, stays, "The preview is \(height) high just after the change.")
        }
    }

    @MainActor
    private func page(_ item: SettingsEpisodeCardStyleItem) -> some View {
        EpisodeCardStyleModelHost(model: EpisodeCardStyleModel(item: item))
    }
}

@MainActor
private final class EpisodeCardStyleModel: ObservableObject {
    @Published var item: SettingsEpisodeCardStyleItem

    init(item: SettingsEpisodeCardStyleItem) {
        self.item = item
    }
}

private struct EpisodeCardStyleModelHost: View {
    @ObservedObject var model: EpisodeCardStyleModel

    var body: some View {
        EpisodeCardStylePageView(item: model.item)
            .fixedSize(horizontal: false, vertical: true)
            .appPreview()
    }
}
