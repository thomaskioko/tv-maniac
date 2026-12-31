import SwiftUI

public struct PageColors: Equatable, Sendable {
    public let background: Color
    public let surface: Color
    public let surfaceVariant: Color

    public init(background: Color, surface: Color, surfaceVariant: Color) {
        self.background = background
        self.surface = surface
        self.surfaceVariant = surfaceVariant
    }
}

public extension TvManiacColorScheme {
    func withPageColors(_ page: PageColors) -> TvManiacColorScheme {
        TvManiacColorScheme(
            primary: primary,
            primaryContainer: primaryContainer,
            onPrimary: onPrimary,
            secondary: secondary,
            onSecondary: onSecondary,
            error: error,
            onError: onError,
            background: page.background,
            onBackground: onBackground,
            surface: page.surface,
            onSurface: onSurface,
            surfaceVariant: page.surfaceVariant,
            onSurfaceVariant: onSurfaceVariant,
            outline: outline,
            accent: accent,
            onAccent: onAccent,
            buttonBackground: buttonBackground,
            onButtonBackground: onButtonBackground,
            success: success,
            onSuccess: onSuccess,
            syncing: syncing,
            grey: grey,
            scrim: scrim,
            onScrim: onScrim
        )
    }
}

public extension TvManiacTheme {
    func withPageColors(_ page: PageColors) -> TvManiacTheme {
        PageColorsTheme(base: self, colors: colors.withPageColors(page))
    }
}

private struct PageColorsTheme: TvManiacTheme {
    let base: TvManiacTheme
    let colors: TvManiacColorScheme

    var typography: TvManiacTypographyScheme {
        base.typography
    }

    var spacing: TvManiacSpacingScheme {
        base.spacing
    }

    var shapes: TvManiacShapeScheme {
        base.shapes
    }

    var shadows: TvManiacShadowScheme {
        base.shadows
    }

    var scanlineConfig: ScanlineConfiguration {
        base.scanlineConfig
    }
}
