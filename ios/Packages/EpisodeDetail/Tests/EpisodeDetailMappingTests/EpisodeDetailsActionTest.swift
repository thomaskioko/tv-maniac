@testable import EpisodeDetail
import EpisodeDetailUI
import TvManiac
import XCTest

final class EpisodeDetailsActionTest: XCTestCase {
    func test_shouldSendTheMatchingSharedActionGivenAScreenAction() {
        let actions: [(EpisodeDetailsScreenAction, EpisodeDetailsAction)] = [
            (.back, EpisodeDetailsActionBackClicked()),
            (.showTapped, EpisodeDetailsActionShowClicked()),
            (.episodeSelected(2), EpisodeDetailsActionEpisodeSelected(id: 2)),
            (.checkTapped, EpisodeDetailsActionCheckClicked()),
            (.checkHeld, EpisodeDetailsActionCheckHeld()),
            (.rateTapped, EpisodeDetailsActionRatingClicked()),
            (.changeDate, EpisodeDetailsActionChangeDateClicked()),
            (.removeWatch, EpisodeDetailsActionRemoveWatchClicked()),
            (.watchAgain, EpisodeDetailsActionWatchAgainClicked()),
            (.personTapped(10), EpisodeDetailsActionPersonClicked(id: 10)),
            (.seasonTapped, EpisodeDetailsActionSeasonClicked()),
            (.adjacentSeasonTapped, EpisodeDetailsActionAdjacentSeasonClicked()),
            (.retry, EpisodeDetailsActionRetryClicked()),
            (.pickerOpened, EpisodeDetailsActionPickerOpened()),
            (.pickerDismissed, EpisodeDetailsActionPickerDismissed()),
            (.seasonListOpened, EpisodeDetailsActionSeasonListOpened()),
            (.seasonListClosed, EpisodeDetailsActionSeasonListClosed()),
            (.pickerSeasonSelected(2), EpisodeDetailsActionPickerSeasonSelected(number: 2)),
            (.pickerStyleSelected(.numbers), EpisodeDetailsActionPickerStyleSelected(style: .numbers)),
            (.pickerStyleSelected(.images), EpisodeDetailsActionPickerStyleSelected(style: .images)),
            (.pickerRetry, EpisodeDetailsActionPickerRetryClicked()),
        ]

        for (screenAction, shared) in actions {
            XCTAssertTrue((screenAction.kotlinAction as AnyObject).isEqual(shared), "\(screenAction) sends \(screenAction.kotlinAction).")
        }
    }
}
