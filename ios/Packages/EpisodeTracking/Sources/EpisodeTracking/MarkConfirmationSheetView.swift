import Components
import DesignSystem
@_exported import EpisodeTrackingUI
import SwiftUI
import TvManiac
import TvManiacKit

public struct MarkConfirmationSheetView: View {
    private let presenter: MarkConfirmationPresenter
    @StateValue private var state: MarkConfirmationState
    @ObservedObject private var store = SettingsAppStorage.shared
    @State private var toast: Toast?

    public init(presenter: MarkConfirmationPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    public var body: some View {
        MarkConfirmationSheetContent(
            title: state.title,
            message: state.message,
            confirmLabel: state.confirmLabel,
            cancelLabel: state.cancelLabel,
            isLoading: state.isLoading,
            isConfirmEnabled: state.isConfirmEnabled,
            tags: MarkConfirmationSheetTags(
                title: EpisodeActionsTestTags.shared.CONFIRMATION_TITLE,
                message: EpisodeActionsTestTags.shared.CONFIRMATION_MESSAGE,
                confirm: EpisodeActionsTestTags.shared.CONFIRMATION_CONFIRM,
                cancel: EpisodeActionsTestTags.shared.CONFIRMATION_CANCEL,
                loading: EpisodeActionsTestTags.shared.CONFIRMATION_LOADING
            ),
            toast: $toast,
            onConfirm: {
                presenter.dispatch(action: MarkConfirmationActionConfirmed())
            },
            onCancel: {
                presenter.dispatch(action: MarkConfirmationActionDismissed())
            }
        )
        .showToast($toast, for: state.error) { id in
            presenter.dispatch(action: MarkConfirmationActionMessageShown(id: id))
        }
        .screenTag(EpisodeActionsTestTags.shared.CONFIRMATION_SHEET)
        .appTheme()
    }
}
