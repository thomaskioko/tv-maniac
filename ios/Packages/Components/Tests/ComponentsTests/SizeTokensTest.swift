import DesignSystem
import SwiftUI
import XCTest

final class SizeTokensTest: XCTestCase {
    func test_shouldKeepTheTextStylesGivenTheDefaultFontScale() {
        TvManiacTypographyScheme.configureForTesting()
        let type = TvManiacTypographyScheme.shared

        assertStyle(type.displayLarge, size: 57, lineHeight: 64, tracking: -0.25)
        assertStyle(type.displayMedium, size: 45, lineHeight: 52, tracking: 0)
        assertStyle(type.displaySmall, size: 36, lineHeight: 44, tracking: 0)
        assertStyle(type.headlineLarge, size: 32, lineHeight: 40, tracking: 0)
        assertStyle(type.headlineMedium, size: 28, lineHeight: 36, tracking: 0)
        assertStyle(type.headlineSmall, size: 24, lineHeight: 32, tracking: 0)
        assertStyle(type.titleLarge, size: 22, lineHeight: 28, tracking: 0)
        assertStyle(type.titleMedium, size: 16, lineHeight: 24, tracking: 0.15)
        assertStyle(type.titleSmall, size: 14, lineHeight: 20, tracking: 0.1)
        assertStyle(type.bodyLarge, size: 16, lineHeight: 24, tracking: 0.15)
        assertStyle(type.bodyMedium, size: 14, lineHeight: 20, tracking: 0.25)
        assertStyle(type.bodySmall, size: 12, lineHeight: 16, tracking: 0.4)
        assertStyle(type.labelLarge, size: 14, lineHeight: 20, tracking: 0.1)
        assertStyle(type.labelMedium, size: 12, lineHeight: 16, tracking: 0.5)
        assertStyle(type.labelSmall, size: 11, lineHeight: 16, tracking: 0.5)
    }

    func test_shouldKeepTheWeightGivenEachKindOfTextStyle() {
        TvManiacTypographyScheme.configureForTesting()
        let type = TvManiacTypographyScheme.shared

        XCTAssertEqual(type.displayLarge.font, .workSans(.medium, size: 57, relativeTo: .largeTitle))
        XCTAssertEqual(type.displaySmall.font, .workSans(.extrabold, size: 36, relativeTo: .largeTitle))
        XCTAssertEqual(type.titleLarge.font, .workSans(.bold, size: 22, relativeTo: .title2))
        XCTAssertEqual(type.labelLarge.font, .workSans(.semibold, size: 14, relativeTo: .footnote))
    }

    func test_shouldKeepTheLayoutSizesGivenEachWindowWidth() {
        XCTAssertEqual(layoutSizes(.compact), [16, 8, 3, 112, 240, 112, 104])
        XCTAssertEqual(layoutSizes(.medium), [24, 12, 5, 140, 300, 128, 120])
        XCTAssertEqual(layoutSizes(.expanded), [32, 16, 7, 160, 360, 144, 136])
        XCTAssertEqual(ImageDimens.posterAspect, 2.0 / 3.0)
        XCTAssertEqual(ImageDimens.backdropAspect, 16.0 / 9.0)
        XCTAssertEqual(ImageDimens.castAspect, 3.0 / 4.0)
    }

    private func assertStyle(
        _ style: TvManiacTextStyle,
        size: CGFloat,
        lineHeight: CGFloat,
        tracking: CGFloat,
        line: UInt = #line
    ) {
        XCTAssertEqual(style.capHeight, size * 0.66, accuracy: 0.001, line: line)
        XCTAssertEqual(style.lineSpacing, max(0, lineHeight - size * 1.2), accuracy: 0.001, line: line)
        XCTAssertEqual(style.tracking, tracking, line: line)
    }

    private func layoutSizes(_ width: WidthSizeClass) -> [CGFloat] {
        [
            ImageDimens.bodyMargin(width),
            ImageDimens.gutter(width),
            CGFloat(ImageDimens.posterColumns(width)),
            ImageDimens.posterWidthFixed(width),
            ImageDimens.backdropCardWidth(width),
            ImageDimens.castCardWidth(width),
            ImageDimens.compactThumbnailWidth(width),
        ]
    }
}
