import Components
import StatisticsUI
import SwiftUI
import TvManiac
import TvManiacKit

public struct StatisticsView: View {
    @Environment(ToastManager.self) private var toastManager

    private let presenter: StatisticsPresenter
    @StateValue private var uiState: StatisticsState

    public init(presenter: StatisticsPresenter) {
        self.presenter = presenter
        _uiState = .init(presenter.stateValue)
    }

    public var body: some View {
        StatisticsScreen(
            state: uiState.toState(),
            backButtonAccessibilityLabel: String(.cd_back),
            onBack: { presenter.dispatch(action: StatisticsActionBackClicked()) },
            onUpgradeClicked: { presenter.dispatch(action: StatisticsActionUpgradeClicked()) },
            onShowClicked: { showId in presenter.dispatch(action: StatisticsActionShowClicked(showId: showId)) },
            onRefresh: { try? await presenter.refresh() }
        )
        .onChange(of: uiState.message, initial: true) { _, message in
            if let message {
                toastManager.show(
                    type: .error,
                    title: String(.label_error),
                    message: message.message,
                    onDismiss: { presenter.dispatch(action: StatisticsActionMessageShown(id: message.id)) }
                )
            }
        }
        .environment(\.statisticsTags, .kotlin)
        .screenTag(StatisticsTestTags.shared.SCREEN_TEST_TAG)
    }
}
