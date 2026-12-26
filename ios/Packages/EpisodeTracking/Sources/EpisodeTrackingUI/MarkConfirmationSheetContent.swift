import Components
import DesignSystem
import SwiftUI

public struct MarkConfirmationSheetTags {
    let title: String?
    let message: String?
    let confirm: String?
    let cancel: String?
    let loading: String?

    public init(
        title: String? = nil,
        message: String? = nil,
        confirm: String? = nil,
        cancel: String? = nil,
        loading: String? = nil
    ) {
        self.title = title
        self.message = message
        self.confirm = confirm
        self.cancel = cancel
        self.loading = loading
    }
}

public struct MarkConfirmationSheetContent: View {
    @Environment(\.appTheme) private var theme

    private let title: String
    private let message: String
    private let confirmLabel: String
    private let cancelLabel: String
    private let isLoading: Bool
    private let isConfirmEnabled: Bool
    private let tags: MarkConfirmationSheetTags
    @Binding private var toast: Toast?
    private let onConfirm: () -> Void
    private let onCancel: () -> Void

    @State private var sheetHeight: CGFloat = 240

    public init(
        title: String,
        message: String,
        confirmLabel: String,
        cancelLabel: String,
        isLoading: Bool,
        isConfirmEnabled: Bool,
        tags: MarkConfirmationSheetTags = MarkConfirmationSheetTags(),
        toast: Binding<Toast?> = .constant(nil),
        onConfirm: @escaping () -> Void,
        onCancel: @escaping () -> Void
    ) {
        self.title = title
        self.message = message
        self.confirmLabel = confirmLabel
        self.cancelLabel = cancelLabel
        self.isLoading = isLoading
        self.isConfirmEnabled = isConfirmEnabled
        self.tags = tags
        _toast = toast
        self.onConfirm = onConfirm
        self.onCancel = onCancel
    }

    public var body: some View {
        VStack(spacing: theme.spacing.xSmall) {
            grabber

            VStack(alignment: .leading, spacing: theme.spacing.xSmall) {
                Text(title)
                    .textStyle(theme.typography.titleLarge)
                    .foregroundStyle(.appOnSurface)
                    .accessibilityAddTraits(.isHeader)
                    .testTag(tags.title)

                Text(message)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(theme.colors.onSurfaceVariant)
                    .testTag(tags.message)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.bottom, theme.spacing.xSmall)

            confirmButton

            cancelButton
        }
        .padding(.horizontal, theme.spacing.medium)
        .padding(.bottom, theme.spacing.medium)
        .fixedSize(horizontal: false, vertical: true)
        .background {
            GeometryReader { proxy in
                Color.clear.onChange(of: proxy.size.height, initial: true) { _, height in
                    sheetHeight = height
                }
            }
        }
        .sheetToastView(toast: $toast)
        .presentationDetents([.height(sheetHeight)])
        .presentationDragIndicator(.hidden)
        .presentationCornerRadius(theme.shapes.large)
    }

    private var grabber: some View {
        RoundedRectangle(cornerRadius: 2.5)
            .fill(theme.colors.onSurface.opacity(0.4))
            .frame(width: 36, height: 5)
            .padding(.vertical, theme.spacing.small)
            .accessibilityHidden(true)
    }

    private var confirmButton: some View {
        Button(action: onConfirm) {
            Group {
                if isLoading {
                    ProgressView()
                        .progressViewStyle(.circular)
                        .tint(theme.colors.secondary)
                        .testTag(tags.loading)
                } else {
                    Text(confirmLabel)
                        .textStyle(theme.typography.labelLarge)
                        .foregroundStyle(
                            isConfirmEnabled ? theme.colors.onSecondary : theme.colors.onSurface.opacity(disabledContentOpacity)
                        )
                        .multilineTextAlignment(.center)
                }
            }
            .padding(theme.spacing.small)
            .frame(maxWidth: .infinity, minHeight: buttonHeight)
            .background(
                isConfirmEnabled ? theme.colors.secondary : theme.colors.onSurface.opacity(disabledContainerOpacity),
                in: RoundedRectangle(cornerRadius: theme.shapes.medium)
            )
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(!isConfirmEnabled)
        .testTag(tags.confirm)
    }

    private var cancelButton: some View {
        Button(action: onCancel) {
            Text(cancelLabel)
                .textStyle(theme.typography.labelLarge)
                .foregroundStyle(.appOnSurface)
                .frame(maxWidth: .infinity, minHeight: buttonHeight)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .testTag(tags.cancel)
    }
}

private let buttonHeight: CGFloat = 48
private let disabledContainerOpacity = 0.12
private let disabledContentOpacity = 0.38

private func previewContent(
    message: String = "Mark 4 episodes as watched?",
    confirmLabel: String = "Mark 4",
    isLoading: Bool = false,
    isConfirmEnabled: Bool = true
) -> MarkConfirmationSheetContent {
    MarkConfirmationSheetContent(
        title: "Mark this season watched?",
        message: message,
        confirmLabel: confirmLabel,
        cancelLabel: "Cancel",
        isLoading: isLoading,
        isConfirmEnabled: isConfirmEnabled,
        onConfirm: {},
        onCancel: {}
    )
}

#Preview("With count") {
    previewContent().appPreview()
}

#Preview("Loading") {
    previewContent(message: "", confirmLabel: "Mark watched", isLoading: true, isConfirmEnabled: false)
        .appPreview()
}

#Preview("Nothing to mark") {
    previewContent(message: "There are no episodes to mark.", confirmLabel: "Mark watched", isConfirmEnabled: false)
        .appPreview()
}
