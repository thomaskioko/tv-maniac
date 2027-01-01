import DesignSystem
import SwiftUI
@testable import TvManiacKit
import XCTest

final class PageColorsPickerTest: XCTestCase {
    private let redPixels = [Int32](repeating: Int32(bitPattern: 0xFFFF_0000), count: 3456)

    func test_shouldGiveTheDarkColorsOfTheSharedPickerGivenARedImage() {
        XCTAssertEqual(
            PageColors.picked(from: redPixels, isDark: true),
            PageColors(
                background: color(0x280B0B),
                surface: color(0x351A1A),
                surfaceVariant: color(0x3E2323),
                pill: color(0x671E1E),
                onPill: color(0xFFFFFF)
            )
        )
    }

    func test_shouldGiveTheLightColorsOfTheSharedPickerGivenARedImage() {
        XCTAssertEqual(
            PageColors.picked(from: redPixels, isDark: false),
            PageColors(
                background: color(0xF5D6D6),
                surface: color(0xFAEBEB),
                surfaceVariant: color(0xE6C9C9),
                pill: color(0xE79D9D),
                onPill: color(0x000000)
            )
        )
    }

    func test_shouldGiveNoColorsGivenNoPixels() {
        XCTAssertNil(PageColors.picked(from: [], isDark: true))
    }

    private func color(_ rgb: UInt32) -> Color {
        Color(argb: Int32(bitPattern: 0xFF00_0000 | rgb))
    }
}
