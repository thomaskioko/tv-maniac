import DesignSystem
import SwiftUI

extension View {
    func pageTinted() -> some View {
        modifier(PageTintedPreview())
    }
}

private struct PageTintedPreview: ViewModifier {
    @Environment(\.appTheme) private var theme
    @Environment(\.colorScheme) private var colorScheme

    func body(content: Content) -> some View {
        content
            .background(.appBackground)
            .appTheme(theme.withPageColors(colorScheme == .dark ? dark : light))
    }

    private let dark = PageColors(
        background: color(0x280B0B),
        surface: color(0x351A1A),
        surfaceVariant: color(0x3E2323),
        pill: color(0x671E1E),
        onPill: color(0xFFFFFF)
    )

    private let light = PageColors(
        background: color(0xF5D6D6),
        surface: color(0xFAEBEB),
        surfaceVariant: color(0xE6C9C9),
        pill: color(0xE79D9D),
        onPill: color(0x000000)
    )
}

private func color(_ rgb: UInt32) -> Color {
    Color(argb: Int32(bitPattern: 0xFF00_0000 | rgb))
}
