import Components
import DesignSystem
import SwiftUI
import TvManiacKit

public struct UpNextView: View {
    @Environment(\.appTheme) private var theme

    private let presenter: UpNextPresenter
    @StateValue private var uiState: UpNextState
    @State private var toast: Toast?

    public init(presenter: UpNextPresenter) {
        self.presenter = presenter
        _uiState = .init(presenter.stateValue)
    }

    public var body: some View {
        UpNextPageContent(presenter: presenter, uiState: uiState)
            .onChange(of: uiState.message) { _, newValue in
                if let message = newValue {
                    toast = Toast(
                        type: .error,
                        title: String(.label_error),
                        message: message.message
                    )
                    presenter.dispatch(action: UpNextMessageShown(id: message.id))
                }
            }
            .navigationBarTitleDisplayMode(.inline)
            .navigationBarBackButtonHidden(true)
            .swipeBackGesture(onSwipe: onBack)
            .appScreen()
            .navigationTitle(title)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button(action: onBack) {
                        Image(systemName: "chevron.left")
                    }
                    .tint(theme.colors.onSurface)
                    .accessibilityLabel(String(.cd_back))
                    .testTag(UpNextTestTags.shared.BACK_BUTTON_TEST_TAG)
                }
            }
            .toastView(toast: $toast, tag: DesignComponentTestTags.shared.SNACKBAR_TEST_TAG)
            .screenTag(UpNextTestTags.shared.SCREEN_TEST_TAG)
    }

    private var title: String {
        String(.label_discover_up_next)
    }

    private func onBack() {
        presenter.dispatch(action: UpNextBackClicked())
    }
}
