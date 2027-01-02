import SwiftUI

public enum TvManiacBorder {
    public static let thin: CGFloat = BorderTokens.thin
    public static let regular: CGFloat = BorderTokens.regular
    public static let thick: CGFloat = BorderTokens.thick
}

public enum TvManiacIconSize {
    public static let medium: CGFloat = IconTokens.medium
    public static let large: CGFloat = IconTokens.large
}

public enum TvManiacControlSize {
    public static let small: CGFloat = ControlTokens.small
    public static let medium: CGFloat = ControlTokens.medium
    public static let large: CGFloat = ControlTokens.large
}

public enum TvManiacOpacity {
    public static let faint: Double = OpacityTokens.faint
    public static let light: Double = OpacityTokens.light
    public static let half: Double = OpacityTokens.half
    public static let muted: Double = OpacityTokens.muted
    public static let strong: Double = OpacityTokens.strong
    public static let heavy: Double = OpacityTokens.heavy
}

public enum TvManiacMotion {
    public static let medium: TimeInterval = seconds(MotionTokens.medium)
    public static let slow: TimeInterval = seconds(MotionTokens.slow)

    private static func seconds(_ milliseconds: Int) -> TimeInterval {
        TimeInterval(milliseconds) / 1000
    }
}

public enum TvManiacGradient {
    public typealias Stop = (opacity: Double, position: Double)

    public static let imageStops = values(GradientTokens.image)
    public static let collageStops = values(GradientTokens.collage)
    public static let posterWallStops = values(GradientTokens.posterWall)

    public static func image(_ color: Color) -> LinearGradient {
        vertical(GradientTokens.image, color: color)
    }

    public static func collage(_ color: Color) -> LinearGradient {
        vertical(GradientTokens.collage, color: color)
    }

    public static func posterWall(_ color: Color) -> LinearGradient {
        vertical(GradientTokens.posterWall, color: color)
    }

    private static func values(_ stops: [GradientStop]) -> [Stop] {
        stops.map { ($0.opacity, $0.position) }
    }

    private static func vertical(_ stops: [GradientStop], color: Color) -> LinearGradient {
        LinearGradient(
            stops: stops.map { Gradient.Stop(color: color.opacity($0.opacity), location: $0.position) },
            startPoint: .top,
            endPoint: .bottom
        )
    }
}
