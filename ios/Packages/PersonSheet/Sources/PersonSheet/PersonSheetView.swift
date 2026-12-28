import Components
import DesignSystem
import PersonSheetUI
import SwiftUI
import TvManiac
import TvManiacKit

public struct PersonSheetView: View {
    private let presenter: PersonSheetPresenter
    @StateValue private var state: PersonSheetState
    @State private var toast: Toast?

    public init(presenter: PersonSheetPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    public var body: some View {
        PersonSheet(
            state: state.toSwift(),
            tags: PersonSheet.Tags(
                sheet: PersonSheetTestTags.shared.SHEET_TEST_TAG,
                closeButton: PersonSheetTestTags.shared.CLOSE_BUTTON_TEST_TAG,
                name: PersonSheetTestTags.shared.NAME_TEST_TAG,
                biography: PersonSheetTestTags.shared.BIOGRAPHY_TEST_TAG,
                otherShows: PersonSheetTestTags.shared.OTHER_SHOWS_LIST_TEST_TAG,
                show: { PersonSheetTestTags.shared.show(showTmdbId: $0) }
            ),
            toast: $toast,
            onDismiss: { presenter.dispatch(action: PersonSheetActionDismissed()) },
            onShowClicked: { presenter.dispatch(action: PersonSheetActionShowClicked(showTmdbId: $0)) }
        )
        .showToast($toast, for: state.message, persistent: state.name.isEmpty) { id in
            presenter.dispatch(action: PersonSheetActionMessageShown(id: id))
        }
        .presentationDetents([.large])
        .presentationDragIndicator(.visible)
        .presentationCornerRadius(16)
        .appTint()
        .appTheme()
    }
}
