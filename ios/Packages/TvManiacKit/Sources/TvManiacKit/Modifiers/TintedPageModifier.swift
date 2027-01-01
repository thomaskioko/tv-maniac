import Components
import DesignSystem
import SwiftUI
import TvManiac

public extension View {
    func tintedPage(imageUrl: String?) -> some View {
        tintedPage(imageUrl: imageUrl, pickColors: PageColors.picked)
    }
}

extension PageColors {
    @Sendable
    static func picked(from pixels: [Int32], isDark: Bool) -> PageColors? {
        let array = KotlinIntArray(size: Int32(pixels.count))
        for (index, pixel) in pixels.enumerated() {
            array.set(index: Int32(index), value: pixel)
        }
        return PageTintPicker.shared.pick(pixels: array, isDark: isDark).map { tint in
            PageColors(
                background: Color(argb: tint.background),
                surface: Color(argb: tint.surface),
                surfaceVariant: Color(argb: tint.surfaceVariant),
                pill: Color(argb: tint.pill),
                onPill: Color(argb: tint.onPill)
            )
        }
    }
}
