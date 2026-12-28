import CastListUI
import SwiftUI
import TvManiac
import TvManiacKit

public struct CastListSheetView: View {
    private let presenter: CastListPresenter
    @StateValue private var state: CastListState

    public init(presenter: CastListPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    public var body: some View {
        CastListSheet(
            state: state.toSwift(),
            tags: CastListSheet.Tags(
                sheet: CastListTestTags.shared.SHEET_TEST_TAG,
                closeButton: CastListTestTags.shared.CLOSE_BUTTON_TEST_TAG,
                searchField: CastListTestTags.shared.SEARCH_FIELD_TEST_TAG,
                list: CastListTestTags.shared.LIST_TEST_TAG,
                emptyLabel: CastListTestTags.shared.EMPTY_LABEL_TEST_TAG,
                tab: {
                    switch $0 {
                    case .cast: CastListTestTags.shared.CAST_TAB_CHIP_TEST_TAG
                    case .crew: CastListTestTags.shared.CREW_TAB_CHIP_TEST_TAG
                    }
                },
                row: { CastListTestTags.shared.row(personId: $0) }
            ),
            onDismiss: { presenter.dispatch(action: CastListActionDismissed()) },
            onQueryChanged: { presenter.dispatch(action: CastListActionQueryChanged(text: $0)) },
            onTabSelected: { presenter.dispatch(action: CastListActionTabSelected(tab: $0.toKotlin())) },
            onPersonClicked: { presenter.dispatch(action: CastListActionPersonClicked(id: $0)) }
        )
        .presentationDetents([.large])
        .presentationDragIndicator(.visible)
        .presentationCornerRadius(16)
        .appTint()
        .appTheme()
    }
}
