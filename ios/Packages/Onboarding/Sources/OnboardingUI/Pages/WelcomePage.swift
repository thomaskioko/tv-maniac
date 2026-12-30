import Components
import DesignSystem
import SwiftUI

struct WelcomePage<Theme: ThemeItem>: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.onboardingTags) private var tags

    let labels: OnboardingLabels
    let onAction: (OnboardingScreen<Theme>.Action) -> Void

    var body: some View {
        PageLayout {
            VStack(alignment: .leading, spacing: theme.spacing.xSmall) {
                Text(labels.appName)
                    .textStyle(theme.typography.displayMedium)
                    .fontWeight(.heavy)
                    .foregroundStyle(.appSecondary)
                PageHeader(title: labels.headline, description: labels.description)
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
