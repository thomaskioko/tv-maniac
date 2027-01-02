import SwiftUI

/// Poster and image sizes from `tokens.json`, for a window width and the poster style of the user. Aspect ratios are expressed as width / height
/// (so `height = width / aspect`, matching `PosterItemView`). Size-class-keyed values mirror the
/// Android `Layout` tokens so both platforms resolve the same dimensions at the same width.
public enum ImageDimens {
    public static let posterAspect: CGFloat = LayoutTokens.imagePosterAspect
    public static let backdropAspect: CGFloat = LayoutTokens.imageBackdropAspect
    public static let castAspect: CGFloat = LayoutTokens.imageCastAspect

    public static let gridItemSpacing: CGFloat = LayoutTokens.imageGridItemSpacing

    public private(set) static var posterWidthScale: CGFloat = 1
    public private(set) static var landscapeWidthScale: CGFloat = 1
    public private(set) static var posterCornerRadius: CGFloat = 0
    public static func updatePosterStyle(posterScale: CGFloat, landscapeScale: CGFloat, cornerRadius: CGFloat) {
        posterWidthScale = posterScale
        landscapeWidthScale = landscapeScale
        posterCornerRadius = cornerRadius
    }

    public static func bodyMargin(_ sizeClass: WidthSizeClass) -> CGFloat {
        switch sizeClass {
        case .compact: LayoutTokens.compactBodyMargin
        case .medium: LayoutTokens.mediumBodyMargin
        case .expanded: LayoutTokens.expandedBodyMargin
        }
    }

    public static func gutter(_ sizeClass: WidthSizeClass) -> CGFloat {
        switch sizeClass {
        case .compact: LayoutTokens.compactGutter
        case .medium: LayoutTokens.mediumGutter
        case .expanded: LayoutTokens.expandedGutter
        }
    }

    public static func posterColumns(_ sizeClass: WidthSizeClass) -> Int {
        let base: CGFloat = switch sizeClass {
        case .compact: LayoutTokens.compactPosterColumns
        case .medium: LayoutTokens.mediumPosterColumns
        case .expanded: LayoutTokens.expandedPosterColumns
        }
        return max(1, Int((base / posterWidthScale).rounded()))
    }

    /// Flexible `LazyVGrid` columns for a poster grid, count derived from the width size class so the
    /// grid matches the Android `Layout.posterColumns` count at the same width.
    public static func posterGridColumns(_ sizeClass: WidthSizeClass, spacing: CGFloat) -> [GridItem] {
        Array(repeating: GridItem(.flexible(), spacing: spacing), count: posterColumns(sizeClass))
    }

    /// Responsive poster width that ignores the user's poster size preference. Used by list-row
    /// thumbnails and other fixed-layout surfaces that should not resize with the preference.
    public static func posterWidthFixed(_ sizeClass: WidthSizeClass) -> CGFloat {
        switch sizeClass {
        case .compact: LayoutTokens.compactPosterWidth
        case .medium: LayoutTokens.mediumPosterWidth
        case .expanded: LayoutTokens.expandedPosterWidth
        }
    }

    public static func posterWidth(_ sizeClass: WidthSizeClass) -> CGFloat {
        posterWidthFixed(sizeClass) * posterWidthScale
    }

    public static func compactThumbnailWidth(_ sizeClass: WidthSizeClass) -> CGFloat {
        switch sizeClass {
        case .compact: LayoutTokens.compactCompactThumbnailWidth
        case .medium: LayoutTokens.mediumCompactThumbnailWidth
        case .expanded: LayoutTokens.expandedCompactThumbnailWidth
        }
    }

    public static func backdropCardWidth(_ sizeClass: WidthSizeClass) -> CGFloat {
        let base: CGFloat = switch sizeClass {
        case .compact: LayoutTokens.compactBackdropCardWidth
        case .medium: LayoutTokens.mediumBackdropCardWidth
        case .expanded: LayoutTokens.expandedBackdropCardWidth
        }
        return base * landscapeWidthScale
    }

    public static func castCardWidth(_ sizeClass: WidthSizeClass) -> CGFloat {
        switch sizeClass {
        case .compact: LayoutTokens.compactCastCardWidth
        case .medium: LayoutTokens.mediumCastCardWidth
        case .expanded: LayoutTokens.expandedCastCardWidth
        }
    }
}
