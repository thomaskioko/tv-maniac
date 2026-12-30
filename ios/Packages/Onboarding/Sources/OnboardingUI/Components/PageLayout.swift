import DesignSystem
import SwiftUI

struct PageLayout<Content: View, MainButton: View, BelowMainButton: View>: View {
    @Environment(\.appTheme) private var theme

    private let content: Content
    private let mainButton: MainButton
    private let belowMainButton: BelowMainButton

    init(
        @ViewBuilder content: () -> Content,
        @ViewBuilder mainButton: () -> MainButton,
        @ViewBuilder belowMainButton: () -> BelowMainButton = { EmptyView() }
    ) {
        self.content = content()
        self.mainButton = mainButton()
        self.belowMainButton = belowMainButton()
    }

    var body: some View {
        GeometryReader { geometry in
            ScrollView {
                VStack(spacing: theme.spacing.none) {
                    Spacer(minLength: theme.spacing.none)
                    content
                        .padding(.bottom, theme.spacing.large)
                    VStack(spacing: theme.spacing.small) {
                        mainButton
                    }
                    VStack(spacing: theme.spacing.none) {
                        belowMainButton
                    }
                    .frame(maxWidth: .infinity, minHeight: theme.spacing.xxLarge, alignment: .top)
                }
                .padding(.horizontal, theme.spacing.large)
                .padding(.bottom, theme.spacing.medium)
                .frame(minHeight: geometry.size.height)
            }
            .scrollBounceBehavior(.basedOnSize)
        }
    }
}

#if DEBUG
    #Preview {
        PageLayout {
            PageHeader(title: "Title", description: "A short description.")
        } mainButton: {
            MainButton(title: "Continue", action: {})
        } belowMainButton: {
            LinkButton(title: "Not Now", action: {})
        }
        .appPreview()
    }
#endif
