import DesignSystem
import SwiftUI

struct PageLayout<Content: View, AboveBottomBar: View, BottomBar: View>: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private let content: Content
    private let aboveBottomBar: AboveBottomBar
    private let bottomBar: BottomBar

    init(
        @ViewBuilder content: () -> Content,
        @ViewBuilder aboveBottomBar: () -> AboveBottomBar = { EmptyView() },
        @ViewBuilder bottomBar: () -> BottomBar
    ) {
        self.content = content()
        self.aboveBottomBar = aboveBottomBar()
        self.bottomBar = bottomBar()
    }

    var body: some View {
        GeometryReader { geometry in
            VStack(spacing: theme.spacing.none) {
                ViewThatFits(in: .vertical) {
                    pageContent(top: geometry.size.height * 0.09)
                    ScrollView {
                        pageContent(top: geometry.size.height * 0.09)
                    }
                }
                .frame(maxHeight: .infinity, alignment: .top)
                buttons
            }
        }
    }

    private func pageContent(top: CGFloat) -> some View {
        VStack(spacing: theme.spacing.large) {
            content
            if dynamicTypeSize.isAccessibilitySize {
                VStack(spacing: theme.spacing.small) { aboveBottomBar }
            }
        }
        .padding(.top, top)
        .padding(.bottom, theme.spacing.small)
        .padding(.horizontal, theme.spacing.large)
    }

    private var buttons: some View {
        VStack(spacing: theme.spacing.small) {
            if !dynamicTypeSize.isAccessibilitySize {
                aboveBottomBar
            }
            bottomBar
        }
        .padding(.horizontal, theme.spacing.large)
        .padding(.bottom, theme.spacing.small)
        .fixedSize(horizontal: false, vertical: true)
    }
}

#if DEBUG
    #Preview {
        PageLayout {
            PageHeader(icon: "paintpalette.fill", title: "Title", description: "A short description.")
        } bottomBar: {
            NextBar(label: "Next", tag: nil, action: {}) { BackButton(label: "Back", action: {}) }
        }
        .appPreview()
    }
#endif
