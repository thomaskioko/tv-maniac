import Components
import DesignSystem
import Models
import SwiftUI

struct ProviderCardView: View {
    static let secondaryTextOpacity = 0.70

    @Environment(\.appTheme) private var theme

    let provider: SwiftProviders
    let maxWidth: CGFloat

    var body: some View {
        CappedWidthLayout(maxWidth: maxWidth) {
            HStack(spacing: theme.spacing.small) {
                logo

                VStack(alignment: .leading, spacing: theme.spacing.none) {
                    Text(provider.name)
                        .textStyle(theme.typography.titleSmall)
                        .fontWeight(.bold)
                        .foregroundStyle(theme.colors.onSurface)
                        .lineLimit(1)

                    Text(provider.offerLabel)
                        .textStyle(theme.typography.bodySmall)
                        .fontWeight(.regular)
                        .foregroundStyle(theme.colors.onSurface.opacity(Self.secondaryTextOpacity))
                }
            }
            .padding(theme.spacing.small)
            .frame(minWidth: Constants.minWidth, maxWidth: .infinity, minHeight: Constants.minHeight, alignment: .leading)
        }
        .background {
            shape
                .inset(by: Constants.borderWidth)
                .fill(theme.colors.onSurface.opacity(Constants.fillOpacity))
        }
        .overlay {
            shape.strokeBorder(theme.colors.onSurface.opacity(Constants.borderOpacity), lineWidth: Constants.borderWidth)
        }
        .accessibilityElement(children: .combine)
    }

    private var logo: some View {
        LazyResizableImage(
            url: provider.logoUrl,
            size: CGSize(width: Constants.logoSize, height: Constants.logoSize),
            placeholderIcon: "tv"
        )
        .frame(width: Constants.logoSize, height: Constants.logoSize)
        .clipShape(RoundedRectangle(cornerRadius: theme.shapes.medium, style: .continuous))
        .accessibilityHidden(true)
    }

    private var shape: RoundedRectangle {
        RoundedRectangle(cornerRadius: theme.shapes.large, style: .continuous)
    }

    private enum Constants {
        static let minWidth: CGFloat = 200
        static let minHeight: CGFloat = 67
        static let logoSize: CGFloat = 44
        static let borderWidth: CGFloat = 1
        static let fillOpacity = 0.06
        static let borderOpacity = 0.10
    }
}

private struct CappedWidthLayout: Layout {
    let maxWidth: CGFloat

    func sizeThatFits(proposal _: ProposedViewSize, subviews: Subviews, cache _: inout ()) -> CGSize {
        subviews[0].sizeThatFits(capped(subviews[0]))
    }

    func placeSubviews(in bounds: CGRect, proposal _: ProposedViewSize, subviews: Subviews, cache _: inout ()) {
        subviews[0].place(at: bounds.origin, proposal: capped(subviews[0]))
    }

    private func capped(_ subview: LayoutSubview) -> ProposedViewSize {
        ProposedViewSize(width: min(subview.sizeThatFits(.unspecified).width, maxWidth), height: nil)
    }
}
