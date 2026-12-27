import DesignSystem
@testable import EpisodeDetailUI
import SwiftUI
import XCTest

final class EpisodeImageRowTest: AccessibilityHostTestCase {
    private let model = ScreenModel()

    func test_shouldSelectTheNextAndThePreviousEpisodeGivenAScreenReaderAdjustsTheRow() throws {
        var selected: [Int64] = []
        host(
            EpisodeImageRow(
                pages: EpisodeDetailsScreen.State.preview.episodes,
                selectedEpisodeId: 2,
                isSelectedWatched: false,
                label: "S02E02, Watch It All Burn",
                testTag: nil,
                onSelected: { selected.append($0) }
            )
        )

        let row = try node("S02E02, Watch It All Burn")
        XCTAssertTrue(row.accessibilityTraits.contains(.adjustable))
        row.accessibilityIncrement()
        row.accessibilityDecrement()

        XCTAssertEqual(selected, [3, 1])
    }

    func test_shouldShowTheSelectedEpisodeGivenTheFirstFrame() throws {
        model.state = .preview()

        host(ModelList(model: model, onAction: { _ in }), settling: 0)

        XCTAssertEqual(try centredPage(), 2)
    }

    func test_shouldBlurEveryImageGivenHideSpoilersAndTheSelectedEpisodeIsNotWatched() {
        showList(.preview(), hidingSpoilers: true)

        XCTAssertEqual(blurredImageCentres(), [-129, 201, 531])
    }

    func test_shouldShowTheSelectedImageGivenHideSpoilersAndItsEpisodeIsWatched() {
        showList(.preview(episode: .preview(isWatched: true)), hidingSpoilers: true)

        XCTAssertEqual(blurredImageCentres(), [-129, 531])
    }

    func test_shouldMoveToTheEpisodeGivenItIsSelectedFromOutside() throws {
        showList(.preview())

        model.state = .preview(selectedEpisodeId: 3)
        settle()

        XCTAssertEqual(try centredPage(), 3)
    }

    func test_shouldShowTheSelectedEpisodeGivenAnotherSeason() throws {
        showList(.preview(selectedEpisodeId: 3))

        model.state = .preview(selectedEpisodeId: 4, episodes: [4, 5, 6].map { EpisodePage(id: $0, imageUrl: nil) })
        settle()

        XCTAssertEqual(try centredPage(), 4)
    }

    func test_shouldKeepTheEpisodeInTheCentreGivenARotation() throws {
        showList(.preview())

        resize(width: 874)
        XCTAssertEqual(try centredPage(), 2)

        resize(width: 402)
        XCTAssertEqual(try centredPage(), 2)
    }

    private func showList(_ state: EpisodeDetailsScreen.State, hidingSpoilers: Bool = false) {
        model.state = state
        host(ModelList(model: model, onAction: { _ in }).blurImage(hidingSpoilers))
    }

    private func centredPage() throws -> Int64 {
        let row = try XCTUnwrap(
            scrollViews().min { $0.convert($0.bounds, to: nil).minY < $1.convert($1.bounds, to: nil).minY }
        )
        let pages = model.state.episodes
        let spacing: CGFloat = 8
        let stride = (row.contentSize.width + spacing) / CGFloat(pages.count)
        let index = Int(((row.contentOffset.x + row.adjustedContentInset.left) / stride).rounded())
        return try XCTUnwrap(pages.indices.contains(index) ? pages[index].id : nil, "No page at index \(index).")
    }
}
