import DesignSystem
import SwiftUI

struct PageHeader<Art: View>: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private let title: String
    private let description: String
    private let art: Art

    init(title: String, description: String, @ViewBuilder art: () -> Art) {
        self.title = title
        self.description = description
        self.art = art()
    }

    var body: some View {
        VStack(spacing: theme.spacing.small) {
            art
                .frame(maxWidth: .infinity)
                .frame(height: AppBadge.size)
                .padding(.bottom, theme.spacing.xxSmall)
            Text(title)
                .textStyle(theme.typography.headlineMedium)
                .foregroundStyle(.appOnSurface)
                .lineLimit(dynamicTypeSize.isAccessibilitySize ? nil : 1)
                .minimumScaleFactor(dynamicTypeSize.isAccessibilitySize ? 1 : 0.7)
                .accessibilityAddTraits(.isHeader)
            Text(description)
                .textStyle(theme.typography.bodyLarge)
                .foregroundStyle(.appOnSurfaceVariant)
        }
        .multilineTextAlignment(.center)
        .fixedSize(horizontal: false, vertical: true)
        .frame(maxWidth: .infinity)
    }
}

extension PageHeader where Art == AppBadge {
    init(icon: String, title: String, description: String) {
        self.init(title: title, description: description) { AppBadge(icon: icon) }
    }
}

#if DEBUG
    #Preview {
        PageHeader(
            icon: "bell.fill",
            title: OnboardingPreviewSamples.labels.notificationsTitle,
            description: OnboardingPreviewSamples.labels.notificationsDescription
        )
        .appPreview()
    }
#endif
