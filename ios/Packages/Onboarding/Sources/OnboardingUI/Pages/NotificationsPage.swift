import Components
import DesignSystem
import SwiftUI

struct NotificationsPage<Theme: ThemeItem>: View {
    @Environment(\.onboardingTags) private var tags

    let isRequestingPermission: Bool
    let labels: OnboardingLabels
    let onAction: (OnboardingScreen<Theme>.Action) -> Void

    var body: some View {
        PageLayout {
            PageHeader(
                icon: "bell.fill",
                title: labels.notificationsTitle,
                description: labels.notificationsDescription
            )
        } mainButton: {
            MainButton(title: labels.enableNotifications) { onAction(.enableNotificationsClicked) }
                .testTag(tags.enableNotificationsButton)
        } belowMainButton: {
            LinkButton(title: labels.skipNotifications) { onAction(.skipNotificationsClicked) }
                .testTag(tags.skipNotificationsButton)
        }
        .disabled(isRequestingPermission)
    }
}

#if DEBUG
    #Preview {
        NotificationsPage<OnboardingPreviewTheme>(
            isRequestingPermission: false,
            labels: OnboardingPreviewSamples.labels,
            onAction: { _ in }
        )
        .appPreview()
    }
#endif
