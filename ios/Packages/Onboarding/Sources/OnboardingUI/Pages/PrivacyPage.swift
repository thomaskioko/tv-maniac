import Components
import DesignSystem
import SwiftUI

struct PrivacyPage<Theme: ThemeItem>: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.onboardingTags) private var tags

    let state: OnboardingScreen<Theme>.State
    let labels: OnboardingLabels
    let onAction: (OnboardingScreen<Theme>.Action) -> Void

    var body: some View {
        PageLayout {
            VStack(spacing: theme.spacing.large) {
                PageHeader(
                    icon: "shield.fill",
                    title: labels.privacyTitle,
                    description: labels.privacyDescription
                )
                switches
            }
        } mainButton: {
            Text(labels.privacyFooter)
                .textStyle(theme.typography.bodySmall)
                .foregroundStyle(.appOnSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
                .multilineTextAlignment(.center)
            MainButton(title: labels.continueButton) { onAction(.privacyContinueClicked) }
                .testTag(tags.privacyContinueButton)
        } belowMainButton: {
            LinkButton(title: labels.privacyPolicy) { onAction(.privacyPolicyClicked) }
                .testTag(tags.privacyPolicyLink)
        }
    }

    private var switches: some View {
        VStack(spacing: theme.spacing.none) {
            SwitchRow(
                icon: "ladybug",
                title: labels.crashReportsTitle,
                description: labels.crashReportsDescription,
                isOn: state.crashReportsEnabled,
                onToggle: { onAction(.crashReportsToggled($0)) }
            )
            .testTag(tags.crashReportsSwitch)
            if state.showUsageSharing {
                Divider()
                    .overlay(theme.colors.onSurface.opacity(0.12))
                SwitchRow(
                    icon: "chart.bar",
                    title: labels.usageSharingTitle,
                    description: labels.usageSharingDescription,
                    isOn: state.usageSharingEnabled,
                    onToggle: { onAction(.usageSharingToggled($0)) }
                )
                .testTag(tags.usageSharingSwitch)
            }
        }
        .background(.appSurface, in: RoundedRectangle(cornerRadius: theme.shapes.large))
    }
}

#if DEBUG
    #Preview {
        PrivacyPage(
            state: OnboardingPreviewSamples.state(.privacy),
            labels: OnboardingPreviewSamples.labels,
            onAction: { _ in }
        )
        .appPreview()
    }

    #Preview("App usage") {
        PrivacyPage(
            state: OnboardingPreviewSamples.state(.privacy, showUsageSharing: true),
            labels: OnboardingPreviewSamples.labels,
            onAction: { _ in }
        )
        .appPreview()
    }
#endif
