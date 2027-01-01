import DesignSystem
import SwiftUI

public struct InlineSectionError: View {
    @Environment(\.appTheme) private var theme

    private let message: String
    private let retryLabel: String?
    private let messageLineLimit: Int?
    private let minimumRetryHeight: CGFloat?
    private let retryTestTag: String?
    private let onRetry: (() -> Void)?

    public init(
        message: String,
        retryLabel: String? = nil,
        messageLineLimit: Int? = 2,
        minimumRetryHeight: CGFloat? = nil,
        retryTestTag: String? = nil,
        onRetry: (() -> Void)? = nil
    ) {
        self.message = message
        self.retryLabel = retryLabel
        self.messageLineLimit = messageLineLimit
        self.minimumRetryHeight = minimumRetryHeight
        self.retryTestTag = retryTestTag
        self.onRetry = onRetry
    }

    public var body: some View {
        VStack(alignment: .center, spacing: theme.spacing.xxSmall) {
            Text(message)
                .textStyle(theme.typography.bodySmall)
                .foregroundStyle(theme.colors.onSurfaceVariant)
                .multilineTextAlignment(.center)
                .lineLimit(messageLineLimit)

            if let retryLabel, let onRetry {
                Button(action: onRetry) {
                    Text(retryLabel)
                        .textStyle(theme.typography.labelLarge)
                        .foregroundStyle(theme.colors.secondary)
                        .padding(.vertical, theme.spacing.xxSmall)
                        .frame(minWidth: minimumRetryHeight, minHeight: minimumRetryHeight)
                        .contentShape(Rectangle())
                }
                .testTag(retryTestTag)
            }
        }
        .frame(maxWidth: .infinity, alignment: .center)
        .padding(.horizontal, theme.spacing.medium)
        .padding(.vertical, theme.spacing.xSmall)
    }
}

#Preview {
    InlineSectionError(message: "Couldn't load your lists.", retryLabel: "Retry", onRetry: {})
}
