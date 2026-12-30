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
            VStack(spacing: theme.spacing.large) {
                PageHeader(title: labels.themeTitle, description: labels.themeDescription)
                ThemeSelectorView(
                    themes: themes,
                    selectedTheme: selectedTheme,
                    onThemeSelected: { onAction(.themeSelected($0)) }
                )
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
            themes: OnboardingPreviewTheme.allCases,
            selectedTheme: .dark,
            labels: OnboardingPreviewSamples.labels,
            onAction: { _ in }
        )
        .appPreview()
    }
#endif
