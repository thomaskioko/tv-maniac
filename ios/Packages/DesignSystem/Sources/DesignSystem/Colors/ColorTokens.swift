import SwiftUI

public extension Color {
    init(hex: String) {
        let sanitized = hex.trimmingCharacters(in: CharacterSet(charactersIn: "#"))

        guard sanitized.count == 6,
              let int = UInt64(sanitized, radix: 16)
        else {
            self = .clear
            return
        }

        let r = Double((int >> 16) & 0xFF) / 255.0
        let g = Double((int >> 8) & 0xFF) / 255.0
        let b = Double(int & 0xFF) / 255.0

        self.init(red: r, green: g, blue: b)
    }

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
