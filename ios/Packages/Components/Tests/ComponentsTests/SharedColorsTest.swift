import Components
import DesignSystem
import SwiftUI
import XCTest

final class SharedColorsTest: XCTestCase {
    func test_shouldHaveTheAndroidColorsGivenABannerStyle() {
        XCTAssertEqual(rgb(BannerStyle.warning.backgroundColor(theme: LightTheme())), 0xFB8C00)
        XCTAssertEqual(rgb(BannerStyle.info.backgroundColor(theme: LightTheme())), 0x1E88E5)
        XCTAssertEqual(rgb(BannerStyle.success.backgroundColor(theme: LightTheme())), 0x43A047)
    }

    func test_shouldKeepTheFixedColorsGivenAnyTheme() {
        for colors in [TvManiacColorScheme.light, .dark] {
            XCTAssertEqual(rgb(colors.success), 0x00B300)
            XCTAssertEqual(rgb(colors.onSuccess), 0xFFFFFF)
            XCTAssertEqual(rgb(colors.syncing), 0xCC5500)
            XCTAssertEqual(rgb(colors.grey), 0x808080)
            XCTAssertEqual(rgb(colors.scrim), 0x000000)
            XCTAssertEqual(rgb(colors.onScrim), 0xFFFFFF)
            XCTAssertEqual(rgb(colors.shadow), 0x000000)
            XCTAssertEqual(rgb(colors.pageIndicator), 0x888888)
        }
    }

    private func rgb(_ color: Color) -> Int {
        var red: CGFloat = 0, green: CGFloat = 0, blue: CGFloat = 0
        UIColor(color).getRed(&red, green: &green, blue: &blue, alpha: nil)
        return [red, green, blue].reduce(0) { $0 << 8 | Int(($1 * 255).rounded()) }
    }
}
