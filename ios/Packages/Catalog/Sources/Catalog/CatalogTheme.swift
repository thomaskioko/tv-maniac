import DesignSystem
import SwiftUI

enum CatalogTheme: String, CaseIterable, Identifiable {
    case light = "Light"
    case dark = "Dark"
    case terminal = "Terminal"
    case autumn = "Autumn"
    case aqua = "Aqua"
    case amber = "Amber"
    case snow = "Snow"
    case crimson = "Crimson"

    var id: Self {
        self
    }

    var theme: TvManiacTheme {
        switch self {
        case .light: LightTheme()
        case .dark: DarkTheme()
        case .terminal: TerminalTheme()
        case .autumn: AutumnTheme()
        case .aqua: AquaTheme()
        case .amber: AmberTheme()
        case .snow: SnowTheme()
        case .crimson: CrimsonTheme()
        }
    }

    var colorScheme: ColorScheme {
        switch self {
        case .light, .autumn: .light
        case .dark, .terminal, .aqua, .amber, .snow, .crimson: .dark
        }
    }
}
