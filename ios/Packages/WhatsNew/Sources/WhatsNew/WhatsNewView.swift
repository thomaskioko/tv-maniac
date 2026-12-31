import Components
import DesignSystem
import SwiftUI
import TvManiac
import TvManiacKit
import WhatsNewUI

public struct WhatsNewView: View {
    private let presenter: WhatsNewPresenter
    @StateValue private var state: WhatsNewState

    public init(presenter: WhatsNewPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    public var body: some View {
        WhatsNewScreen(
            state: state.toSwift(),
            tags: WhatsNewScreen.Tags(
                screen: WhatsNewTestTags.shared.SCREEN_TEST_TAG,
                closeButton: WhatsNewTestTags.shared.CLOSE_BUTTON_TEST_TAG,
                continueButton: WhatsNewTestTags.shared.CONTINUE_BUTTON_TEST_TAG,
                highlight: { WhatsNewTestTags.shared.highlight(index: Int32($0)) }
            ),
            onDismiss: { presenter.dispatch(action: WhatsNewActionDismissed()) }
        )
        .appTint()
        .appTheme()
    }
}
