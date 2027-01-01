import DesignSystem
import SwiftUI

public struct EmptyStateView: View {
    @Environment(\.appTheme) private var theme

    private let systemName: String
    private let title: String
    private let message: String?
    private let buttonText: String?
    private let minimumButtonHeight: CGFloat?
    private let buttonTestTag: String?
    private let action: () -> Void

    public init(
        systemName: String = "tray",
        title: String,
        message: String? = nil,
        buttonText: String? = nil,
        minimumButtonHeight: CGFloat? = nil,
        buttonTestTag: String? = nil,
        action: @escaping () -> Void = {}
    ) {
        self.systemName = systemName
        self.title = title
        self.message = message
        self.buttonText = buttonText
        self.minimumButtonHeight = minimumButtonHeight
        self.buttonTestTag = buttonTestTag
        self.action = action
    }

    public var body: some View {
        VStack(spacing: 0) {
            Image(systemName: systemName)
                .resizable()
                .aspectRatio(contentMode: .fit)
                .foregroundStyle(.appOnSurfaceVariant)
                .frame(width: 64, height: 64)

            Spacer().frame(height: theme.spacing.large)

            Text(title)
                .textStyle(theme.typography.titleMedium)
                .foregroundStyle(.appOnSurface)
                .multilineTextAlignment(.center)

            if let message {
                Spacer().frame(height: theme.spacing.xSmall)

                Text(message)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(.appOnSurfaceVariant)
                    .multilineTextAlignment(.center)
            }

            if let buttonText {
                Spacer().frame(height: theme.spacing.large)

                Button(action: action) {
                    Text(buttonText)
                        .textStyle(theme.typography.bodyMedium)
                        .foregroundStyle(.appButtonBackground)
                        .padding(.vertical, theme.spacing.xSmall)
                        .padding(.horizontal, theme.spacing.large)
                        .frame(minHeight: minimumButtonHeight)
                }
                .overlay(
                    RoundedRectangle(cornerRadius: theme.shapes.small)
                        .stroke(.appButtonBackground, lineWidth: 1.5)
                )
                .testTag(buttonTestTag)
            }
        }
        .padding(.horizontal, theme.spacing.medium)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

#Preview {
    EmptyStateView(
        title: "Nothing here yet",
        message: "Shows you follow will appear here."
    )
}

#Preview {
    EmptyStateView(
        systemName: "exclamationmark.triangle",
        title: "Something went wrong",
        message: "We couldn't load the data.",
        buttonText: "Retry"
    )
}
