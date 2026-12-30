import DesignSystem
import SwiftUI

struct SwitchRow: View {
    @Environment(\.appTheme) private var theme

    private let icon: String
    private let title: String
    private let description: String
    private let isOn: Bool
    private let onToggle: (Bool) -> Void

    init(
        icon: String,
        title: String,
        description: String,
        isOn: Bool,
        onToggle: @escaping (Bool) -> Void
    ) {
        self.icon = icon
        self.title = title
        self.description = description
        self.isOn = isOn
        self.onToggle = onToggle
    }

    var body: some View {
        Toggle(isOn: Binding(get: { isOn }, set: onToggle)) {
            HStack(spacing: theme.spacing.small) {
                Image(systemName: icon)
                    .textStyle(theme.typography.titleLarge)
                    .foregroundStyle(.appSecondary)
                    .frame(width: theme.spacing.xLarge)
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: theme.spacing.xxxSmall) {
                    Text(title)
                        .textStyle(theme.typography.bodyLarge)
                        .foregroundStyle(.appOnSurface)
                    Text(description)
                        .textStyle(theme.typography.bodyMedium)
                        .foregroundStyle(.appOnSurfaceVariant)
                }
            }
        }
        .tint(theme.colors.secondary)
        .padding(.horizontal, theme.spacing.medium)
        .padding(.vertical, theme.spacing.small)
    }
}

#if DEBUG
    #Preview {
        SwitchRow(
            icon: "ladybug",
            title: OnboardingPreviewSamples.labels.crashReportsTitle,
            description: OnboardingPreviewSamples.labels.crashReportsDescription,
            isOn: true,
            onToggle: { _ in }
        )
        .appPreview()
    }
#endif
