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
        for colors in [TvManiacColorScheme.light, .dark, .terminal, .autumn, .aqua, .amber, .snow, .crimson] {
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

    func test_shouldKeepTheLabelColorsGivenALightOrDarkPage() {
        let light = TvManiacColorScheme.light
        XCTAssertEqual(rgb(light.greenLabel), [0xD7F2DF, 0x0B6B2E])
        XCTAssertEqual(rgb(light.blueLabel), [0xDCE8FF, 0x1747B5])
        XCTAssertEqual(rgb(light.orangeLabel), [0xFFE6D1, 0x8F3D00])
        let dark = TvManiacColorScheme.dark
        XCTAssertEqual(rgb(dark.greenLabel), [0x1E4A2C, 0x8BE3A4])
        XCTAssertEqual(rgb(dark.blueLabel), [0x233F70, 0xA9C7FF])
        XCTAssertEqual(rgb(dark.orangeLabel), [0x5A3413, 0xFFC08A])
    }

    func test_shouldKeepTheScanlineColors() {
        XCTAssertEqual(rgb(ScanlineColors.terminal), 0x20C020)
        XCTAssertEqual(rgb(ScanlineColors.amber), 0xFF8C00)
        XCTAssertEqual(rgb(ScanlineColors.snow), 0xFFFFFF)
        XCTAssertEqual(rgb(ScanlineColors.crimson), 0xFF4D6A)
    }

    private func rgb(_ label: LabelColors) -> [Int] {
        [rgb(label.container), rgb(label.content)]
    }

    private func rgb(_ color: Color) -> Int {
        var red: CGFloat = 0, green: CGFloat = 0, blue: CGFloat = 0
        UIColor(color).getRed(&red, green: &green, blue: &blue, alpha: nil)
        return [red, green, blue].reduce(0) { $0 << 8 | Int(($1 * 255).rounded()) }
    }
}
