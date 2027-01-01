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
                previousLabel: "Previous episode",
                nextLabel: "Next episode",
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

    func test_shouldNameTheActionsForTheNextAndThePreviousEpisodeGivenAMiddleEpisode() throws {
        var sent: [EpisodeDetailsScreenAction] = []
        model.state = .preview()
        host(ModelList(model: model, onAction: { sent.append($0) }))

        let actions = try XCTUnwrap(node("S02E02, Watch It All Burn").accessibilityCustomActions)
        XCTAssertEqual(actions.map(\.name), ["Next episode", "Previous episode"])
        for action in actions {
            XCTAssertTrue(action.actionHandler?(action) ?? false)
        }

        XCTAssertEqual(sent, [.episodeSelected(3), .episodeSelected(1)])
    }

    func test_shouldNameOnlyThePreviousEpisodeGivenTheLastEpisode() throws {
        model.state = .preview(selectedEpisodeId: 3)
        host(ModelList(model: model, onAction: { _ in }))

        let actions = try XCTUnwrap(node("S02E02, Watch It All Burn").accessibilityCustomActions)

        XCTAssertEqual(actions.map(\.name), ["Previous episode"])
    }

    func test_shouldShowTheSelectedEpisodeGivenTheFirstFrame() throws {
        model.state = .preview()

        host(ModelList(model: model, onAction: { _ in }), settling: 0)

        XCTAssertEqual(try centredPage(), 2)
    }

    func test_shouldBlurEveryImageGivenHideSpoilersAndTheSelectedEpisodeIsNotWatched() {
        showList(.preview(), hidingSpoilers: true)

        XCTAssertEqual(blurredImageCentres(), [-140, 201, 542])
    }

    func test_shouldShowTheSelectedImageGivenHideSpoilersAndItsEpisodeIsWatched() {
        showList(.preview(episode: .preview(isWatched: true)), hidingSpoilers: true)

        XCTAssertEqual(blurredImageCentres(), [-140, 542])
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

    func test_shouldKeepTheFifthOfSevenEpisodesCentredGivenARotationAndBack() throws {
        showList(season(selected: 5))

        for width in [874, 402, 874, 402] as [CGFloat] {
            resize(width: width)
            try assertCentred(5)
        }
    }

    func test_shouldKeepTheLastOfSevenEpisodesCentredGivenARotationAndBack() throws {
        showList(season(selected: 7))

        for width in [874, 402, 874, 402] as [CGFloat] {
            resize(width: width)
            try assertCentred(7)
        }
    }

    func test_shouldMoveToTheLastEpisodeGivenItIsSelectedFromOutsideOnTheFirstOne() throws {
        showList(season(selected: 1))

        model.state = season(selected: 7)
        settle()

        try assertCentred(7)
    }

    func test_shouldShowTheEpisodeAndSendNothingGivenAFarJumpFromThePicker() throws {
        var sent: [EpisodeDetailsScreenAction] = []
        model.state = long(selected: 2)
        host(ModelList(model: model) { sent.append($0) })

        for id in [140, 3, 150, 1] as [Int64] {
            model.state = long(selected: id)
            settle(1)

            try assertCentred(id)
        }
        XCTAssertEqual(sent, [])
    }

    func test_shouldShowTheEpisodeAndSendNothingGivenTheSeasonChangesToAFarOne() throws {
        var sent: [EpisodeDetailsScreenAction] = []
        model.state = long(selected: 2)
        host(ModelList(model: model) { sent.append($0) })

        model.state = .preview(selectedEpisodeId: 1100, episodes: (1001 ... 1150).map { EpisodePage(id: $0, imageUrl: nil) })
        settle(1)

        try assertCentred(1100)
        XCTAssertEqual(sent, [])
    }

    private func long(selected: Int64) -> EpisodeDetailsScreen.State {
        .preview(selectedEpisodeId: selected, episodes: (1 ... 150).map { EpisodePage(id: $0, imageUrl: nil) })
    }

    private func season(selected: Int64) -> EpisodeDetailsScreen.State {
        .preview(selectedEpisodeId: selected, episodes: (1 ... 7).map { EpisodePage(id: $0, imageUrl: nil) })
    }

    private func assertCentred(_ id: Int64, file: StaticString = #filePath, line: UInt = #line) throws {
        let row = try imageRow()
        let pages = model.state.episodes
        let stride = row.bounds.width - row.adjustedContentInset.left - row.adjustedContentInset.right + 8
        let index = try XCTUnwrap(pages.firstIndex { $0.id == id }, file: file, line: line)

        XCTAssertEqual(
            row.contentOffset.x + row.adjustedContentInset.left,
            CGFloat(index) * stride,
            accuracy: 1,
            "Episode \(id) is not centred at width \(row.bounds.width).",
            file: file,
            line: line
        )
    }

    private func imageRow() throws -> UIScrollView {
        try XCTUnwrap(scrollViews().min { $0.convert($0.bounds, to: nil).minY < $1.convert($1.bounds, to: nil).minY })
    }

    private func showList(_ state: EpisodeDetailsScreen.State, hidingSpoilers: Bool = false) {
        model.state = state
        host(ModelList(model: model, onAction: { _ in }).blurImage(hidingSpoilers))
    }

    private func centredPage() throws -> Int64 {
        let row = try imageRow()
        let pages = model.state.episodes
        let spacing: CGFloat = 8
        let stride = (row.contentSize.width + spacing) / CGFloat(pages.count)
        let index = Int(((row.contentOffset.x + row.adjustedContentInset.left) / stride).rounded())
        return try XCTUnwrap(pages.indices.contains(index) ? pages[index].id : nil, "No page at index \(index).")
    }
}
