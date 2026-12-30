import DesignSystem
import SwiftUI

struct PageLayout<Content: View, MainButton: View, BelowMainButton: View>: View {
    @Environment(\.appTheme) private var theme

    private let isContentAboveButtons: Bool
    private let content: Content
    private let mainButton: MainButton
    private let belowMainButton: BelowMainButton

    init(
        isContentAboveButtons: Bool = false,
        @ViewBuilder content: () -> Content,
        @ViewBuilder mainButton: () -> MainButton,
        @ViewBuilder belowMainButton: () -> BelowMainButton = { EmptyView() }
    ) {
        self.isContentAboveButtons = isContentAboveButtons
        self.content = content()
        self.mainButton = mainButton()
        self.belowMainButton = belowMainButton()
    }

    var body: some View {
        GeometryReader { geometry in
            VStack(spacing: theme.spacing.none) {
                ViewThatFits(in: .vertical) {
                    pageContent(top: contentTop(height: geometry.size.height))
                    ScrollView {
                        pageContent(top: contentTop(height: geometry.size.height))
                    }
                }
                .frame(maxHeight: .infinity, alignment: isContentAboveButtons ? .bottom : .top)
                buttons
            }
        }
    }

    private func contentTop(height: CGFloat) -> CGFloat {
        isContentAboveButtons ? theme.spacing.none : height * 0.17
    }

    private func pageContent(top: CGFloat) -> some View {
        content
            .padding(.top, top)
            .padding(.bottom, isContentAboveButtons ? theme.spacing.large : theme.spacing.small)
            .padding(.horizontal, theme.spacing.large)
    }

    private var buttons: some View {
        VStack(spacing: theme.spacing.none) {
            VStack(spacing: theme.spacing.small) {
                mainButton
            }
            VStack(spacing: theme.spacing.none) {
                belowMainButton
            }
            .frame(maxWidth: .infinity, minHeight: theme.spacing.xxLarge, alignment: .top)
        }
        .padding(.horizontal, theme.spacing.large)
        .fixedSize(horizontal: false, vertical: true)
    }
}

#if DEBUG
    #Preview {
        PageLayout {
            PageHeader(icon: "paintpalette.fill", title: "Title", description: "A short description.")
        } mainButton: {
            MainButton(title: "Continue", action: {})
        } belowMainButton: {
            LinkButton(title: "Not Now", action: {})
        }
        .appPreview()
    }
#endif
