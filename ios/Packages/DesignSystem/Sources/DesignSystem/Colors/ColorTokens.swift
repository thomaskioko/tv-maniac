import SwiftUI

public extension Color {
    static let mask = Color(token: ColorTokens.black)

    init(argb: Int32) {
        let bits = UInt32(bitPattern: argb)
        self.init(
            .sRGB,
            red: Double((bits >> 16) & 0xFF) / 255.0,
            green: Double((bits >> 8) & 0xFF) / 255.0,
            blue: Double(bits & 0xFF) / 255.0,
            opacity: Double(bits >> 24) / 255.0
        )
    }
}

extension Color {
    init(token: UInt32) {
        self.init(argb: Int32(bitPattern: token))
    }
}
