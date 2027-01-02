import DesignSystem
import SwiftUI

public struct IconChip: View {
    @Environment(\.appTheme) private var theme

    private let icon: String
    private let label: String
    private let isSelected: Bool
    private let shape: AnyShape
    private let action: () -> Void

    public init(
        icon: String,
        label: String,
        isSelected: Bool = false,
        shape: any Shape = Capsule(),
        action: @escaping () -> Void = {}
    ) {
        self.icon = icon
        self.label = label
        self.isSelected = isSelected
        self.shape = AnyShape(shape)
        self.action = action
    }

    public var body: some View {
        Button(action: action) {
            HStack(spacing: theme.spacing.xSmall) {
                Image(systemName: icon)
                    .imageScale(.small)
                    .accessibilityHidden(true)

                Text(label)
            }
            .textStyle(theme.typography.bodyMedium)
            .foregroundStyle(isSelected ? theme.colors.onPill ?? theme.colors.onSecondary : theme.colors.onSurface)
            .padding(.horizontal, theme.spacing.small)
            .padding(.vertical, theme.spacing.xSmall)
            .background(isSelected ? theme.colors.pill ?? theme.colors.secondary : theme.colors.surfaceVariant.opacity(TvManiacOpacity.half))
            .overlay(shape.stroke(isSelected ? theme.colors.onPill ?? .clear : theme.colors.onSurface.opacity(0.2), lineWidth: TvManiacBorder.thick))
            .clipShape(shape)
            .frame(minHeight: theme.spacing.xxLarge)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}

#Preview {
    HStack {
        IconChip(icon: "person.2.fill", label: "Cast", isSelected: true)
        IconChip(icon: "video.fill", label: "Crew")
        IconChip(icon: "video.fill", label: "Crew", shape: RoundedRectangle(cornerRadius: 4))
    }
    .appPreview()
}
