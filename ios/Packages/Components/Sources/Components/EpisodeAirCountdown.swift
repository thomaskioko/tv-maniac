import DesignSystem
import SwiftUI

struct EpisodeAirCountdown: View {
    @Environment(\.appTheme) private var theme

    let daysUntilAir: Int?
    let dayLabelFormat: (_ count: Int) -> String
    let tbdLabel: String
    let color: AppColorStyle

    var body: some View {
        if let daysUntilAir, daysUntilAir > 0 {
            VStack(spacing: 0) {
                Text("\(daysUntilAir)")
                    .textStyle(theme.typography.titleLarge)
                Text(dayLabelFormat(daysUntilAir))
                    .textStyle(theme.typography.labelSmall)
            }
            .foregroundStyle(color)
        } else {
            CappedWidth(maxWidth: DimensionConstants.tbdMaxWidth) {
                Text(tbdLabel)
                    .textStyle(theme.typography.titleSmall)
                    .foregroundStyle(color)
                    .multilineTextAlignment(.center)
            }
        }
    }
}

private struct CappedWidth: Layout {
    let maxWidth: CGFloat

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache _: inout ()) -> CGSize {
        subviews.first?.sizeThatFits(capped(proposal)) ?? .zero
    }

    func placeSubviews(in bounds: CGRect, proposal _: ProposedViewSize, subviews: Subviews, cache _: inout ()) {
        subviews.first?.place(at: bounds.origin, proposal: ProposedViewSize(bounds.size))
    }

    private func capped(_ proposal: ProposedViewSize) -> ProposedViewSize {
        ProposedViewSize(width: min(proposal.width ?? maxWidth, maxWidth), height: proposal.height)
    }
}

private enum DimensionConstants {
    static let tbdMaxWidth: CGFloat = 88
}
