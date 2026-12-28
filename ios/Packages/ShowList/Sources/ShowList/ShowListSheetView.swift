import Components
import ShowListUI
import SwiftUI
import TvManiac
import TvManiacKit

public struct ShowListSheetView: View {
    private let presenter: ShowListPresenter
    @StateValue private var state: ShowListState
    @State private var toast: Toast?

    public init(presenter: ShowListPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    public var body: some View {
        ShowListSheet(
            state: state.toSwift(),
            onDismiss: { presenter.dispatch(action: ShowListActionDismiss()) },
            onShowCreateListField: { presenter.dispatch(action: ShowListActionShowCreateListField()) },
            onToggle: { listId, isCurrentlyInList in
                presenter.dispatch(action: ShowListActionToggleShowInList(
                    listId: listId,
                    isCurrentlyInList: isCurrentlyInList
                ))
            },
            onCreateListNameChanged: { name in
                presenter.dispatch(action: ShowListActionUpdateCreateListName(name: name))
            },
            onCreateListSubmitted: { presenter.dispatch(action: ShowListActionCreateListSubmitted()) }
        )
        .appTint()
        .appTheme()
        .toastView(toast: $toast)
        .showToast($toast, for: state.message) { id in
            presenter.dispatch(action: ShowListActionMessageShown(id: id))
        }
    }
}
