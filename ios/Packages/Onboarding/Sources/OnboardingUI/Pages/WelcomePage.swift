import Components
import DesignSystem
import SwiftUI

struct WelcomePage<Theme: ThemeItem>: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.onboardingTags) private var tags

    let labels: OnboardingLabels
    let onAction: (OnboardingScreen<Theme>.Action) -> Void

    var body: some View {
        PageLayout(isContentAboveButtons: true) {
            PageHeader(title: labels.headline, description: labels.description) {
                Text(labels.appName)
                    .textStyle(theme.typography.displayMedium)
                    .fontWeight(.heavy)
                    .foregroundStyle(.appSecondary)
                    .lineLimit(1)
                    .minimumScaleFactor(0.5)
            }
        } mainButton: {
            MainButton(title: labels.getStarted) { onAction(.getStartedClicked) }
                .testTag(tags.getStartedButton)
        }
    }
}

#if DEBUG
    #Preview {
        WelcomePage<OnboardingPreviewTheme>(labels: OnboardingPreviewSamples.labels, onAction: { _ in })
            .appPreview()
    }
#endif
