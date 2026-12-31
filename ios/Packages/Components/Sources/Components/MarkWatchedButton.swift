import DesignSystem
import SwiftUI

public struct MarkWatchedButton: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.hapticFeedbackEnabled) private var hapticFeedbackEnabled

    private let size: CGFloat
    private let tapTargetSize: CGSize?
    private let checkmarkStyle: TvManiacTextStyle?
    private let checkmarkColor: Color
    private let isWatched: Bool
    private let isUpdating: Bool
    private let testTag: String?
    private let onToggle: () -> Void
    private let onLongPress: (() -> Void)?
    private var isOutlined = false

    public init(
        size: CGFloat,
        tapTargetSize: CGSize? = nil,
        checkmarkStyle: TvManiacTextStyle? = nil,
        checkmarkColor: Color = .white,
        isWatched: Bool = false,
        isUpdating: Bool,
        testTag: String? = nil,
        onToggle: @escaping () -> Void,
        onLongPress: (() -> Void)? = nil
    ) {
        self.size = size
        self.tapTargetSize = tapTargetSize
        self.checkmarkStyle = checkmarkStyle
        self.checkmarkColor = checkmarkColor
        self.isWatched = isWatched
        self.isUpdating = isUpdating
        self.testTag = testTag
        self.onToggle = onToggle
        self.onLongPress = onLongPress
    }

    public var body: some View {
        Button(action: onToggle) {
            if let tapTargetSize {
                circle
                    .frame(width: tapTargetSize.width, height: tapTargetSize.height)
                    .contentShape(Rectangle())
            } else {
                circle
            }
        }
        .buttonStyle(.plain)
        .testTag(testTag)
        .accessibilityAddTraits(isWatched ? .isSelected : [])
        .disabled(isUpdating)
        .onTapGesture {}
        .highPriorityGesture(
            LongPressGesture().onEnded { _ in
                guard let onLongPress else { return }
                Haptics.impact(isEnabled: hapticFeedbackEnabled, style: .medium)
                onLongPress()
            }
        )
    }

    func outlined() -> MarkWatchedButton {
        var button = self
        button.isOutlined = true
        return button
    }

    private var circle: some View {
        ZStack {
            ring
                .frame(width: size, height: size)
            if isUpdating {
                ProgressView()
                    .progressViewStyle(.circular)
                    .tint(isOutlined ? theme.colors.onScrim : theme.colors.onPrimary)
            } else if isWatched || !isOutlined {
                Image(systemName: "checkmark")
                    .textStyle(checkmarkStyle ?? theme.typography.titleSmall)
                    .foregroundStyle(checkmarkColor)
            }
        }
    }

    @ViewBuilder
    private var ring: some View {
        if isOutlined, !isWatched {
            Circle()
                .strokeBorder(.appOnScrim, lineWidth: isUpdating ? 0 : 2)
        } else {
            Circle()
                .fill(isWatched ? .appSuccess : .appGrey)
        }
    }
}

#Preview {
    HStack(spacing: TvManiacSpacingScheme.default.medium) {
        MarkWatchedButton(size: 32, isUpdating: false, onToggle: {})
        MarkWatchedButton(size: 32, isWatched: true, isUpdating: false, onToggle: {})
        MarkWatchedButton(size: 36, isUpdating: true, onToggle: {})
    }
    .padding()
    .appPreview()
}
