import DesignSystem
import SwiftUI

public struct WatchDateOptionRowModel: Identifiable, Equatable {
    public enum Kind: Equatable {
        case justNow
        case releaseDate
        case sameAsPrevious
        case unknown
        case picked
    }

    public let kind: Kind
    public let label: String
    public let detail: String?
    public let isEnabled: Bool

    public var id: Kind {
        kind
    }

    public init(kind: Kind, label: String, detail: String? = nil, isEnabled: Bool = true) {
        self.kind = kind
        self.label = label
        self.detail = detail
        self.isEnabled = isEnabled
    }
}

struct WatchDateOptionRow: View {
    @Environment(\.appTheme) private var theme

    let option: WatchDateOptionRowModel
    let isSelected: Bool
    let notSelectedLabel: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: theme.spacing.medium) {
                Image(systemName: isSelected ? "largecircle.fill.circle" : "circle")
                    .textStyle(theme.typography.titleLarge)
                    .foregroundStyle(isSelected ? theme.colors.secondary : theme.colors.onSurfaceVariant)
                    .accessibilityHidden(true)

                VStack(alignment: .leading, spacing: 0) {
                    Text(option.label)
                        .textStyle(theme.typography.bodyLarge)
                        .foregroundStyle(.appOnSurface)

                    if let detail = option.detail {
                        Text(detail)
                            .textStyle(theme.typography.bodySmall)
                            .foregroundStyle(theme.colors.onSurfaceVariant)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .multilineTextAlignment(.leading)
            }
            .padding(.horizontal, theme.spacing.medium)
            .padding(.vertical, theme.spacing.xSmall)
            .frame(minHeight: minimumRowHeight)
            .contentShape(Rectangle())
            .opacity(option.isEnabled ? 1 : disabledOpacity)
        }
        .buttonStyle(.plain)
        .disabled(!option.isEnabled)
        .accessibilityValue(isSelected ? "" : notSelectedLabel)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}

private let minimumRowHeight: CGFloat = 48
private let disabledOpacity = 0.38

#Preview("Watch date option row") {
    VStack(spacing: 0) {
        WatchDateOptionRow(
            option: WatchDateOptionRowModel(kind: .justNow, label: "Just now", detail: "16 Aug 2026, 20:30"),
            isSelected: true,
            notSelectedLabel: "Not selected",
            action: {}
        )
        WatchDateOptionRow(
            option: WatchDateOptionRowModel(kind: .unknown, label: "Very long time ago", detail: "I don't remember"),
            isSelected: false,
            notSelectedLabel: "Not selected",
            action: {}
        )
        WatchDateOptionRow(
            option: WatchDateOptionRowModel(kind: .releaseDate, label: "Air date", isEnabled: false),
            isSelected: false,
            notSelectedLabel: "Not selected",
            action: {}
        )
    }
    .appPreview()
}
