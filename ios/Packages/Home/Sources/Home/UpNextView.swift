import Components
import DesignSystem
import SwiftUI
import TvManiacKit

public struct UpNextView: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.liquidGlassEnabled) private var liquidGlassEnabled

    private let presenter: UpNextPresenter
    @StateValue private var uiState: UpNextState
    @State private var toast: Toast?

    public init(presenter: UpNextPresenter) {
        self.presenter = presenter
        _uiState = .init(presenter.stateValue)
    }

    public var body: some View {
        UpNextPageContent(presenter: presenter, uiState: uiState)
            .padding(.top, toolbarInset)
            .onChange(of: uiState.message) { _, newValue in
                if let message = newValue {
                    toast = Toast(
                        type: .error,
                        title: "Error",
                        message: message.message
                    )
                    presenter.dispatch(action: UpNextMessageShown(id: message.id))
                }
            }
            .navigationBarTitleDisplayMode(.inline)
            .navigationBarBackButtonHidden(true)
            .swipeBackGesture(onSwipe: onBack)
            .liquidGlassVariant(
                liquidGlass: { view in
                    view
                        .appScreen()
                        .navigationTitle(title)
                        .toolbar {
                            ToolbarItem(placement: .topBarLeading) {
                                Button(action: onBack) {
                                    Image(systemName: "chevron.left")
                                }
                                .tint(theme.colors.onSurface)
                                .accessibilityLabel(String(\.cd_back))
                                .testTag(UpNextTestTags.shared.BACK_BUTTON_TEST_TAG)
                            }
                        }
                },
                legacy: { view in
                    view
                        .appScreen()
                        .navigationBarColor(backgroundColor: .clear)
                        .overlay(
                            GlassToolbar(
                                title: title,
                                opacity: 1.0,
                                leadingIcon: {
                                    GlassButton(icon: "chevron.left", action: onBack)
                                        .accessibilityLabel(String(\.cd_back))
                                        .testTag(UpNextTestTags.shared.BACK_BUTTON_TEST_TAG)
                                }
                            ),
                            alignment: .top
                        )
                        .edgesIgnoringSafeArea(.top)
                }
            )
            .toastView(toast: $toast, tag: DesignComponentTestTags.shared.SNACKBAR_TEST_TAG)
            .screenTag(UpNextTestTags.shared.SCREEN_TEST_TAG)
    }

    private var title: String {
        String(\.label_discover_up_next)
    }

    private func onBack() {
        presenter.dispatch(action: UpNextBackClicked())
    }

    private var toolbarInset: CGFloat {
        let safeAreaTop = (UIApplication.shared.connectedScenes.first as? UIWindowScene)?
            .windows.first?.safeAreaInsets.top ?? 0
        return liquidGlassEnabled ? 0 : 44 + safeAreaTop
    }
}
