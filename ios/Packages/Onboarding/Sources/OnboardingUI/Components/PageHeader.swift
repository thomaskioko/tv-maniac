import DesignSystem
import SwiftUI

struct PageHeader: View {
    @Environment(\.appTheme) private var theme

    private let icon: String?
    private let title: String
    private let description: String

    init(icon: String? = nil, title: String, description: String) {
        self.icon = icon
        self.title = title
        self.description = description
    }

    var body: some View {
        VStack(alignment: .leading, spacing: theme.spacing.small) {
            if let icon {
                Image(systemName: icon)
                    .resizable()
                    .scaledToFit()
                    .frame(width: 48, height: 48)
                    .foregroundStyle(.appSecondary)
                    .accessibilityHidden(true)
            }
            Text(title)
                .textStyle(theme.typography.headlineSmall)
                .foregroundStyle(.appOnSurface)
                .accessibilityAddTraits(.isHeader)
            Text(description)
                .textStyle(theme.typography.bodyLarge)
                .foregroundStyle(.appOnSurfaceVariant)
        }
        .fixedSize(horizontal: false, vertical: true)
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

#if DEBUG
    #Preview {
        PageHeader(
            icon: "bell",
            title: OnboardingPreviewSamples.labels.notificationsTitle,
            description: OnboardingPreviewSamples.labels.notificationsDescription
        )
        .appPreview()
    }
#endif
