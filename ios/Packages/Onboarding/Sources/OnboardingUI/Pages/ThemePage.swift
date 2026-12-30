import Components
import DesignSystem
import SwiftUI

struct ThemePage<Theme: ThemeItem>: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.onboardingTags) private var tags

    let themes: [Theme]
    let selectedTheme: Theme
    let labels: OnboardingLabels
    let onAction: (OnboardingScreen<Theme>.Action) -> Void

    var body: some View {
        PageLayout {
            VStack(spacing: theme.spacing.medium) {
                PageHeader(
                    icon: "paintpalette.fill",
                    title: labels.themeTitle,
                    description: labels.themeDescription
                )
                ThemeSelectorView(
                    themes: themes,
                    selectedTheme: selectedTheme,
                    themeTag: tags.themeOption,
                    onThemeSelected: { onAction(.themeSelected($0)) }
                )
                Divider()
                    .overlay(theme.colors.onSurface.opacity(0.12))
                Text(labels.themeFooter)
                    .textStyle(theme.typography.bodySmall)
                    .foregroundStyle(.appOnSurfaceVariant)
                    .multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)
            }
        } mainButton: {
            MainButton(title: labels.continueButton) { onAction(.themeContinueClicked) }
                .testTag(tags.themeContinueButton)
        }
    }
}

#if DEBUG
    #Preview {
        ThemePage(
            themes: OnboardingPreviewSamples.themes,
            selectedTheme: .dark,
            labels: OnboardingPreviewSamples.labels,
            onAction: { _ in }
        )
        .appPreview()
    }
#endif
