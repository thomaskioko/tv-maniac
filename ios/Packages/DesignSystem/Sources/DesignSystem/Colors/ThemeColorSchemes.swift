import SwiftUI

public extension TvManiacColorScheme {
    static let light = TvManiacColorScheme(Themes.light)
    static let dark = TvManiacColorScheme(Themes.dark)
    static let terminal = TvManiacColorScheme(Themes.terminal)
    static let autumn = TvManiacColorScheme(Themes.autumn)
    static let aqua = TvManiacColorScheme(Themes.aqua)
    static let amber = TvManiacColorScheme(Themes.amber)
    static let snow = TvManiacColorScheme(Themes.snow)
    static let crimson = TvManiacColorScheme(Themes.crimson)
}

private extension TvManiacColorScheme {
    init(_ theme: ThemeColors) {
        self.init(
            primary: Color(token: theme.primary),
            primaryContainer: Color(token: theme.primaryContainer),
            onPrimary: Color(token: theme.onPrimary),
            secondary: Color(token: theme.secondary),
            onSecondary: Color(token: theme.onSecondary),
            error: Color(token: theme.error),
            onError: Color(token: theme.onError),
            background: Color(token: theme.background),
            onBackground: Color(token: theme.onBackground),
            surface: Color(token: theme.surface),
            onSurface: Color(token: theme.onSurface),
            surfaceVariant: Color(token: theme.surfaceVariant),
            onSurfaceVariant: Color(token: theme.onSurfaceVariant),
            outline: Color(token: theme.outline),
            accent: Color(token: theme.accent),
            onAccent: Color(token: theme.onAccent),
            buttonBackground: Color(token: theme.buttonBackground),
            onButtonBackground: Color(token: theme.onButtonBackground)
        )
    }
}
