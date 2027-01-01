@testable import EpisodeDetailUI
import SwiftUI
import XCTest

final class EpisodeDetailsScreenTest: AccessibilityHostTestCase {
    private var sent: [EpisodeDetailsScreenAction] = []
    private let model = ScreenModel()

    func test_shouldSendBackAndShowGivenTheTopBarIsActivated() throws {
        showScreen(.preview())

        XCTAssertTrue(try node("Navigate back").accessibilityActivate())
        XCTAssertTrue(try node("Arcane").accessibilityActivate())

        XCTAssertEqual(sent, [.back, .showTapped])
    }

    func test_shouldKeepALongShowNameInTheCenterGivenTheEpisodeRefreshes() throws {
        let name = "The Lord of the Rings: The Rings of Power"
        showScreen(.preview(showName: name))
        let before = try node(name).accessibilityFrame
        XCTAssertTrue(nodes(labelled: "Refreshing").isEmpty)

        showScreen(.preview(isRefreshing: true, showName: name))
        let title = try node(name)

        XCTAssertEqual(title.accessibilityFrame, before)
        XCTAssertEqual(title.accessibilityFrame.midX, 201, accuracy: 1)
        XCTAssertFalse(try node("Refreshing").accessibilityTraits.contains(.button))
        XCTAssertTrue(title.accessibilityActivate())
        XCTAssertEqual(sent, [.showTapped])
    }

    func test_shouldRetryGivenTheLoadFailedWithNothingSaved() throws {
        showScreen(.preview(loadError: "Failed", episodes: [], episode: nil))

        XCTAssertTrue(try node("Retry").accessibilityActivate())

        XCTAssertEqual(sent, [.retry])
    }

    func test_shouldGiveTheTopBarAndTheFullErrorTargetsOf44Points() throws {
        showScreen(.preview(loadError: "Failed", episodes: [], episode: nil))

        for label in ["Navigate back", "Arcane", "Retry"] {
            try assertTarget(node(label))
        }
    }

    func test_shouldKeepTheBackButtonAtTheLeadingEdgeGivenThereIsNoShowName() throws {
        showScreen(.preview(loadError: "Failed", showName: "", episodes: [], episode: nil))

        XCTAssertEqual(try node("Navigate back").accessibilityFrame.minX, 16, accuracy: 1)
    }

    func test_shouldFadeTheOldTextGivenTheEpisodeChanges() {
        showList(.preview())

        model.state = .preview(selectedEpisodeId: 3, episode: .preview(code: "S02E03", title: "Finally Got the Name Right"))
        settle(0.05)

        XCTAssertEqual(castRows(), 2)
    }

    func test_shouldDropTheOldTextAtOnceGivenReduceMotion() {
        showList(.preview(), reduceMotion: true)

        model.state = .preview(selectedEpisodeId: 3, episode: .preview(code: "S02E03", title: "Finally Got the Name Right"))
        settle(0.05)

        XCTAssertEqual(castRows(), 1)
        XCTAssertFalse(nodes(labelled: "Finally Got the Name Right").isEmpty)
    }

    func test_shouldStartNoFadeGivenASaveStarts() {
        showList(.preview())

        model.state = .preview(episode: .preview(isUpdating: true))
        settle(0.05)

        XCTAssertEqual(castRows(), 1)
    }

    func test_shouldSendTheActionOfEachControlGivenItIsActivated() throws {
        showList(.preview(canWatchAgain: true, adjacentSeason: "Next season"))

        for label in ["Mark watched", "Rate", "Watch again", "Season 2 episodes", "Next season"] {
            XCTAssertTrue(try node(label).accessibilityActivate(), "\(label) did not activate.")
        }

        XCTAssertEqual(sent, [.checkTapped, .rateTapped, .watchAgain, .seasonTapped, .adjacentSeasonTapped])
    }

    func test_shouldSendAHoldGivenAScreenReaderChoosesTheOtherActionOfTheCheckButton() throws {
        showList(.preview())

        let action = try XCTUnwrap(node("Mark watched").accessibilityCustomActions?.first { $0.name == "More" })
        if let handler = action.actionHandler {
            _ = handler(action)
        } else {
            _ = action.target?.perform(action.selector, with: action)
        }

        XCTAssertEqual(sent, [.checkHeld])
    }

    func test_shouldDisableTheCheckButtonGivenASaveIsRunning() throws {
        showList(.preview(episode: .preview(isUpdating: true)))

        XCTAssertTrue(try node("Mark watched").accessibilityTraits.contains(.notEnabled))
    }

    func test_shouldRetryGivenTheLoadFailedOverSavedImages() throws {
        showList(.preview(loadError: "Failed", episode: nil))

        try assertTarget(node("Retry"))
        XCTAssertTrue(try node("Retry").accessibilityActivate())

        XCTAssertEqual(sent, [.retry])
    }

    func test_shouldMarkTheSectionTitlesAsHeaders() throws {
        showList(.preview(watchHistory: .preview))

        for title in ["Watch history", "About this episode", "Cast", "Crew"] {
            XCTAssertTrue(try node(title).accessibilityTraits.contains(.header), "\(title) is no header.")
        }
    }

    func test_shouldListEachWatchAndNoWatchAgainGivenItCannotBeWatchedAgain() {
        showList(.preview(watchHistory: .preview))

        XCTAssertEqual(nodes(labelled: "More").count, 2)
        XCTAssertTrue(nodes(labelled: "Watch again").isEmpty)
    }

    func test_shouldHideTheWatchHistoryGivenItIsEmpty() {
        showList(.preview())

        XCTAssertFalse(nodes(labelled: "About this episode").isEmpty)
        XCTAssertTrue(nodes(labelled: "Watch history").isEmpty)
    }

    func test_shouldDescribeTheGreenCheckGivenTheEpisodeIsWatched() throws {
        showList(.preview(episode: .preview(isWatched: true)))

        _ = try node("Watched S02E02")
    }

    func test_shouldGiveEachControlOfTheContentATargetOf44Points() {
        showList(.preview(watchHistory: .preview, canWatchAgain: true, adjacentSeason: "Next season"))

        let controls = nodes().filter { $0.accessibilityTraits.contains(.button) }
        XCTAssertEqual(
            controls.compactMap(\.accessibilityLabel),
            ["S02E02, Go to episode", "Mark watched", "Rate", "More", "More", "Watch again", "Season 2 episodes", "Next season"]
        )
        controls.forEach { assertTarget($0) }
    }

    func test_shouldKeepThePlaceOfTheTextGivenTheNextEpisodeLoads() throws {
        showList(.preview())
        let before = try seasonLinkTop()

        model.state = .preview(isLoading: true, selectedEpisodeId: 3, episode: nil, cast: [], crew: [])
        settle()

        XCTAssertTrue(nodes(labelled: "Watch It All Burn").isEmpty)
        XCTAssertEqual(try seasonLinkTop(), before, accuracy: 1)
    }

    func test_shouldKeepNoEmptyPlaceGivenTheNextEpisodeFailsToLoad() throws {
        showList(.preview())
        let before = try seasonLinkTop()

        model.state = .preview(loadError: "Failed", selectedEpisodeId: 3, episode: nil, cast: [], crew: [])
        settle()

        XCTAssertLessThan(try seasonLinkTop(), before - 200)
    }

    func test_shouldSendNothingGivenAnOldControlIsActivatedWhileTheTextFades() throws {
        showList(.preview())
        let oldCheck = try node("Mark watched")

        model.state = .preview(selectedEpisodeId: 3, episode: .preview(code: "S02E03", title: "Finally Got the Name Right"))
        settle(0.05)
        _ = oldCheck.accessibilityActivate()

        XCTAssertEqual(sent, [])
    }

    private func castRows() -> Int {
        scrollViews().count - 1
    }

    private func seasonLinkTop() throws -> CGFloat {
        let link = try XCTUnwrap(nodes(labelled: "Season 2 episodes").first { $0.accessibilityTraits.contains(.button) })
        return link.accessibilityFrame.minY
    }

    private func assertTarget(_ control: NSObject, file: StaticString = #filePath, line: UInt = #line) {
        let size = control.accessibilityFrame.size
        XCTAssertTrue(
            size.width >= 43.9 && size.height >= 43.9,
            "\(control.accessibilityLabel ?? "?") is \(size).",
            file: file,
            line: line
        )
    }

    private func showScreen(_ state: EpisodeDetailsScreen.State) {
        host(EpisodeDetailsScreen(state: state, toast: .constant(nil), onAction: { [unowned self] in sent.append($0) }))
    }

    private func showList(_ state: EpisodeDetailsScreen.State, reduceMotion: Bool = false) {
        model.state = state
        host(
            ModelList(model: model) { [unowned self] in sent.append($0) }
                .environment(\._accessibilityReduceMotion, reduceMotion)
        )
    }
}

final class ScreenModel: ObservableObject {
    @Published var state = EpisodeDetailsScreen.State.preview
}

struct ModelList: View {
    @ObservedObject var model: ScreenModel
    let onAction: (EpisodeDetailsScreenAction) -> Void

    var body: some View {
        EpisodeDetailsList(state: model.state, tags: EpisodeDetailsTags(), onAction: onAction)
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxHeight: .infinity, alignment: .top)
    }
}
