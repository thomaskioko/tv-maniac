import Components
import DesignSystem
import SwiftUI

struct NotificationsPage<Theme: ThemeItem>: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.onboardingTags) private var tags

    let isRequestingPermission: Bool
    let labels: OnboardingLabels
    let onAction: (OnboardingScreen<Theme>.Action) -> Void

    var body: some View {
        PageLayout {
            VStack(spacing: theme.spacing.large) {
                PageHeader(
                    icon: "bell.fill",
                    title: labels.notificationsTitle,
                    description: labels.notificationsDescription
                )
                VStack(spacing: theme.spacing.xSmall) {
                    ForEach(labels.sampleNotifications, id: \.self) { SampleNotification(notification: $0) }
                }
            }
        } aboveBottomBar: {
            VStack(spacing: theme.spacing.none) {
                MainButton(title: labels.enableNotifications) { onAction(.enableNotificationsClicked) }
                    .testTag(tags.enableNotificationsButton)
                LinkButton(title: labels.skipNotifications) { onAction(.skipNotificationsClicked) }
                    .testTag(tags.skipNotificationsButton)
                ButtonFooter(text: labels.notificationsFooter)
            }
        } bottomBar: {
            NextBar(label: labels.next, tag: tags.notificationsNextButton) {
                onAction(.skipNotificationsClicked)
            } leading: {
                BackButton(label: labels.back) { onAction(.backClicked) }
            }
        }
        .disabled(isRequestingPermission)
    }
}

private struct SampleNotification: View {
    @Environment(\.appTheme) private var theme

    let notification: OnboardingSampleNotification

    var body: some View {
        HStack(spacing: theme.spacing.medium) {
            AppLogoTile(size: 40)
            VStack(alignment: .leading, spacing: theme.spacing.xxxSmall) {
                Text(notification.show)
                    .textStyle(theme.typography.titleMedium)
                    .foregroundStyle(.appOnSurface)
                Text(notification.message)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(.appOnSurfaceVariant)
            }
            .fixedSize(horizontal: false, vertical: true)
            Spacer(minLength: theme.spacing.none)
        }
        .padding(.horizontal, theme.spacing.medium)
        .padding(.vertical, theme.spacing.small)
        .background(.appSurface, in: RoundedRectangle(cornerRadius: theme.shapes.large))
        .accessibilityElement(children: .combine)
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
