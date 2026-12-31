import ChangeLogUI
import SwiftUI
import TvManiac
import TvManiacKit

public struct ChangeLogView: View {
    private let presenter: ChangeLogPresenter
    @StateValue private var state: ChangeLogState

    public init(presenter: ChangeLogPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    public var body: some View {
        ChangeLogScreen(
            state: state.toSwift(),
            tags: ChangeLogScreen.Tags(
                screen: ChangeLogTestTags.shared.SCREEN_TEST_TAG,
                backButton: ChangeLogTestTags.shared.BACK_BUTTON_TEST_TAG,
                list: ChangeLogTestTags.shared.LIST_TEST_TAG,
                release: { ChangeLogTestTags.shared.release(index: Int32($0)) },
                change: { ChangeLogTestTags.shared.change(releaseIndex: Int32($0), changeIndex: Int32($1)) }
            ),
            onBack: { presenter.dispatch(action: ChangeLogActionBackClicked()) }
        )
    }
}
