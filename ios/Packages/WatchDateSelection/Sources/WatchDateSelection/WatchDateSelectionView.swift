import Components
import DesignSystem
import SwiftUI
import TvManiac
import TvManiacKit
@_exported import WatchDateSelectionUI

public struct WatchDateSelectionView: View {
    private let presenter: WatchDateSelectionPresenter
    @StateValue private var state: WatchDateSelectionState
    @ObservedObject private var store = SettingsAppStorage.shared
    @State private var sheetHeight: CGFloat = 480
    @State private var toast: Toast?

    public init(presenter: WatchDateSelectionPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    public var body: some View {
        WatchDateSelectionContent(
            title: state.title,
            subtitle: state.subtitle,
            posterUrl: state.posterUrl,
            currentWatchedAtLabel: state.currentWatchedAtLabel,
            options: Array(state.options).map { model in
                WatchDateOptionRowModel(
                    kind: model.option.rowKind,
                    label: model.label,
                    detail: model.detail,
                    isEnabled: model.isEnabled
                )
            },
            selected: state.selected.rowKind,
            confirmLabel: state.confirmLabel,
            dismissLabel: String(.cd_dismiss),
            notSelectedLabel: String(.label_watched_date_not_selected),
            pickerConfirmLabel: String(.label_ok),
            pickerCancelLabel: String(.label_cancel),
            toast: $toast,
            onOptionSelected: { kind in
                guard let model = Array(state.options).first(where: { $0.option.rowKind == kind }) else { return }
                presenter.dispatch(action: WatchDateSelectionActionOptionSelected(option: model.option))
            },
            onDatePicked: { date in
                presenter.dispatch(action: datePickedAction(for: date))
            },
            onConfirm: {
                presenter.dispatch(action: WatchDateSelectionActionConfirmed())
            },
            onDismiss: {
                presenter.dispatch(action: WatchDateSelectionActionDismissed())
            }
        )
        .showToast($toast, for: state.error) { id in
            presenter.dispatch(action: WatchDateSelectionActionMessageShown(id: id))
        }
        .screenTag(WatchDateSelectionTestTags.shared.SHEET_TEST_TAG)
        .environment(\.watchDateSelectionTags, .kotlin)
        .onPreferenceChange(WatchDateSheetHeightKey.self) { sheetHeight = $0 }
        .presentationDetents([.height(sheetHeight)])
        .presentationDragIndicator(.hidden)
        .presentationCornerRadius(16)
        .appTheme()
    }

    private func datePickedAction(for date: Date) -> WatchDateSelectionActionDatePicked {
        let parts = Calendar(identifier: .gregorian).dateComponents([.year, .month, .day, .hour, .minute], from: date)
        return WatchDateSelectionActionDatePicked(
            date: Kotlinx_datetimeLocalDate(
                year: Int32(parts.year ?? 0),
                month: Int32(parts.month ?? 1),
                day: Int32(parts.day ?? 1)
            ),
            time: Kotlinx_datetimeLocalTime(
                hour: Int32(parts.hour ?? 0),
                minute: Int32(parts.minute ?? 0),
                second: 0,
                nanosecond: 0
            )
        )
    }
}

private extension WatchDateOption {
    var rowKind: WatchDateOptionRowModel.Kind {
        switch self {
        case .justnow: .justNow
        case .releasedate: .releaseDate
        case .sameasprevious: .sameAsPrevious
        case .unknown: .unknown
        default: .picked
        }
    }
}
