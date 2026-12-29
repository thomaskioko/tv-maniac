@testable import EpisodeDetailUI
import SnapshotTestingLib
import SwiftUI
import XCTest

class EpisodePickerSnapshotTest: SnapshotTestCase {
    func test_EpisodePicker_Numbers() {
        assert(.preview(), testName: "EpisodePicker_Numbers")
    }

    func test_EpisodePicker_Images() {
        assert(.preview(style: .images), testName: "EpisodePicker_Images")
    }

    func test_EpisodePicker_SeasonList() {
        assert(.preview(isChoosingSeason: true), testName: "EpisodePicker_SeasonList")
    }

    func test_EpisodePicker_Loading() {
        assert(.preview(episodes: [], isLoading: true), testName: "EpisodePicker_Loading")
    }

    func test_EpisodePicker_Error() {
        assert(.preview(episodes: [], error: "Something went wrong. Please try again."), testName: "EpisodePicker_Error")
    }

    func test_EpisodePicker_Unaired() {
        assert(.preview(episodes: []), testName: "EpisodePicker_Unaired")
    }

    func test_EpisodePicker_OtherSeason() {
        assert(.preview(episodes: .preview(current: 0)), testName: "EpisodePicker_OtherSeason")
    }

    func test_EpisodePicker_LargeText() {
        sheet(.preview(style: .images, episodes: .preview(count: 4, current: 2)))
            .environment(\.dynamicTypeSize, .accessibility2)
            .appPreview()
            .assertSnapshot(layout: .fixed(width: 390, height: 844), testName: "EpisodePicker_LargeText")
    }

    func test_EpisodePicker_LargestText() {
        let season = PickerSeason(number: 21, title: "Wano Country Arc", episodeCount: "197 episodes", isSelected: true)

        sheet(.preview(seasons: [season], episodes: .preview(count: 197, current: 4)))
            .environment(\.dynamicTypeSize, .accessibility5)
            .appPreview()
            .assertSnapshot(layout: .fixed(width: 390, height: 844), testName: "EpisodePicker_LargestText")
    }

    func test_EpisodePicker_LargestTextOnASmallPhone() {
        let season = PickerSeason(number: 2, title: "Adventures in the Orange Islands", episodeCount: "36 episodes", isSelected: true)

        sheet(.preview(seasons: [season], episodes: .preview(count: 36, current: 30)))
            .environment(\.dynamicTypeSize, .accessibility5)
            .appPreview()
            .assertSnapshot(layout: .fixed(width: 375, height: 637), testName: "EpisodePicker_LargestTextOnASmallPhone")
    }

    private func sheet(_ picker: EpisodePicker) -> EpisodePickerSheet {
        EpisodePickerSheet(
            picker: picker,
            labels: .preview,
            tags: EpisodeDetailsTags(),
            selectedEpisodeId: 4,
            isSelectedWatched: false,
            isWide: false,
            onAction: { _ in }
        )
    }

    private func assert(_ picker: EpisodePicker, testName: String) {
        sheet(picker)
            .appPreview()
            .assertSnapshot(layout: .fixed(width: 390, height: 500), testName: testName)
    }
}
