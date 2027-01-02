import DesignSystem
import Models
import SwiftUI

public struct NotificationRationaleSheet: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private let title: String
    private let message: String
    private let enableButtonText: String
    private let dismissButtonText: String
    private let onEnable: () -> Void
    private let onDismiss: () -> Void
    private let sheetTestTag: String?
    private let enableButtonTestTag: String?
    private let dismissButtonTestTag: String?

    public init(
        title: String,
        message: String,
        enableButtonText: String,
        dismissButtonText: String,
        onEnable: @escaping () -> Void,
        onDismiss: @escaping () -> Void,
        sheetTestTag: String? = nil,
        enableButtonTestTag: String? = nil,
        dismissButtonTestTag: String? = nil
    ) {
        self.title = title
        self.message = message
        self.enableButtonText = enableButtonText
        self.dismissButtonText = dismissButtonText
        self.onEnable = onEnable
        self.onDismiss = onDismiss
        self.sheetTestTag = sheetTestTag
        self.enableButtonTestTag = enableButtonTestTag
        self.dismissButtonTestTag = dismissButtonTestTag
    }

    public var body: some View {
        Group {
            if dynamicTypeSize > .large {
                ScrollView {
                    content
                }
            } else {
                content
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(.appSurface)
        .tint(theme.colors.buttonBackground)
        .screenTag(sheetTestTag)
    }

    private var content: some View {
        VStack(spacing: theme.spacing.medium) {
            Spacer()
                .frame(height: theme.spacing.medium)

            Image(systemName: "bell.badge.fill")
                .symbolRenderingMode(.monochrome)
                .textStyle(theme.typography.displayMedium)
                .foregroundStyle(.appSecondary)

            Text(title)
                .textStyle(theme.typography.headlineSmall)
                .foregroundStyle(.appOnSurface)
                .multilineTextAlignment(dynamicTypeSize.isAccessibilitySize ? .center : .leading)
                .padding(.horizontal, dynamicTypeSize.isAccessibilitySize ? theme.spacing.medium : 0)

            Text(message)
                .textStyle(theme.typography.bodyMedium)
                .foregroundStyle(.appOnSurfaceVariant)
                .multilineTextAlignment(.center)
                .fixedSize(horizontal: false, vertical: true)
                .padding(.horizontal, theme.spacing.medium)

            episodeDateSection

            Spacer()
                .frame(height: theme.spacing.small)

            Button(action: onEnable) {
                Text(enableButtonText)
                    .textStyle(theme.typography.labelLarge)
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .clipShape(RoundedRectangle(cornerRadius: theme.shapes.small))
            .controlSize(.large)
            .padding(.horizontal, theme.spacing.large)
            .testTag(enableButtonTestTag)

            Button(action: onDismiss) {
                Text(dismissButtonText)
                    .textStyle(theme.typography.labelLarge)
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderless)
            .controlSize(.large)
            .padding(.horizontal, theme.spacing.large)
            .testTag(dismissButtonTestTag)

            Spacer()
                .frame(height: theme.spacing.medium)
        }
    }

    private var episodeDateSection: some View {
        VStack(spacing: theme.spacing.xSmall) {
            gradientDivider

            HStack(spacing: theme.spacing.medium) {
                ForEach([12, 13, 14], id: \.self) { day in
                    Text("\(day)")
                        .textStyle(theme.typography.titleLarge)
                        .foregroundStyle(.appOnSurfaceVariant)
                }

                VStack(spacing: theme.spacing.xxxSmall) {
                    Text("15")
                        .textStyle(theme.typography.titleLarge)
                        .foregroundStyle(.appOnSurface)
                    Text("FEB")
                        .textStyle(theme.typography.labelSmall)
                        .foregroundStyle(.appOnSurface)
                }
                .frame(width: TvManiacControlSize.large, height: TvManiacControlSize.large)
                .overlay(
                    RoundedRectangle(cornerRadius: theme.shapes.medium)
                        .strokeBorder(.appSecondary, lineWidth: TvManiacBorder.thick)
                )

                ForEach([16, 17, 18], id: \.self) { day in
                    Text("\(day)")
                        .textStyle(theme.typography.titleLarge)
                        .foregroundStyle(.appOnSurfaceVariant)
                }
            }

            gradientDivider
        }
        .padding(.vertical, theme.spacing.xSmall)
        .dynamicTypeSize(...DynamicTypeSize.xLarge)
    }

    private var gradientDivider: some View {
        Rectangle()
            .fill(
                LinearGradient(
                    colors: [.clear, theme.colors.onSurfaceVariant.opacity(TvManiacOpacity.light), .clear],
                    startPoint: .leading,
                    endPoint: .trailing
                )
            )
            .frame(height: 1)
            .padding(.horizontal, theme.spacing.large)
    }
}

#Preview {
    NotificationRationaleSheet(
        title: "Never miss new episodes",
        message: "Get notified when episodes from your followed shows are about to air so you never miss a premiere.",
        enableButtonText: "Enable Notifications",
        dismissButtonText: "Not Now",
        onEnable: {},
        onDismiss: {}
    )
}
