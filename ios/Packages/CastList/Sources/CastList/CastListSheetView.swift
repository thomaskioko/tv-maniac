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
            state: state.toSwift(clearLabel: String(.cd_clear_text)),
            onDismiss: { presenter.dispatch(action: CastListActionDismissed()) },
            onQueryChanged: { presenter.dispatch(action: CastListActionQueryChanged(text: $0)) },
            onTabSelected: { presenter.dispatch(action: CastListActionTabSelected(tab: $0.toKotlin())) }
        )
        .presentationDetents([.large])
        .presentationDragIndicator(.visible)
        .presentationCornerRadius(16)
        .appTint()
        .appTheme()
    }
}
