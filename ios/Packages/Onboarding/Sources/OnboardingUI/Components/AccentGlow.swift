import DesignSystem
import SwiftUI

struct AccentGlow: View {
    @Environment(\.appTheme) private var theme

    var body: some View {
        GeometryReader { geometry in
            ZStack {
                ForEach(Glow.all) { glow in
                    let color = theme.colors.secondary.shiftingHue(by: glow.hueShift)
                    RadialGradient(
                        colors: [color.opacity(glow.opacity), color.opacity(0)],
                        center: glow.center,
                        startRadius: 0,
                        endRadius: geometry.size.height * glow.radius
                    )
                }
            }
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }
}

private struct Glow: Identifiable {
    let id: Int
    let center: UnitPoint
    let radius: CGFloat
    let opacity: Double
    let hueShift: CGFloat

    static let all = [
        Glow(id: 0, center: UnitPoint(x: 0.55, y: 0), radius: 0.5, opacity: 0.24, hueShift: 0),
        Glow(id: 1, center: UnitPoint(x: 0, y: 0), radius: 0.4, opacity: 0.16, hueShift: 12),
        Glow(id: 2, center: UnitPoint(x: 1, y: 0.2), radius: 0.4, opacity: 0.18, hueShift: -22),
    ]
}

private extension Color {
    func shiftingHue(by degrees: CGFloat) -> Color {
        var hue: CGFloat = 0
        var saturation: CGFloat = 0
        var brightness: CGFloat = 0
        var alpha: CGFloat = 0
        UIColor(self).getHue(&hue, saturation: &saturation, brightness: &brightness, alpha: &alpha)
        let shifted = (hue + degrees / 360 + 1).truncatingRemainder(dividingBy: 1)
        return Color(hue: shifted, saturation: saturation, brightness: brightness, opacity: alpha)
    }
}

#if DEBUG
    #Preview {
        AccentGlow()
            .appPreview()
    }
#endif
