import Components
import DesignSystem
import SwiftUI

struct AppBadge: View {
    static let size: CGFloat = 96

    let icon: String

    var body: some View {
        Image(systemName: icon)
            .resizable()
            .scaledToFit()
            .frame(width: 40, height: 40)
            .foregroundStyle(.appSecondary)
            .frame(width: Self.size, height: Self.size)
            .background(AppColorStyle(\.secondary).opacity(0.24), in: Circle())
            .overlay(alignment: .bottomTrailing) {
                AppLogoTile(size: 32, cornerRadius: 16)
                    .frame(width: 38, height: 38)
                    .background(.appBackground, in: Circle())
                    .offset(x: 8, y: 4)
            }
            .accessibilityHidden(true)
    }
}

struct AppLogoTile: View {
    private let size: CGFloat
    private let cornerRadius: CGFloat

    init(size: CGFloat, cornerRadius: CGFloat? = nil) {
        self.size = size
        self.cornerRadius = cornerRadius ?? size * 0.3125
    }

    var body: some View {
        TvManiacAppIcon.image()
            .resizable()
            .scaledToFill()
            .frame(width: size, height: size)
            .clipShape(RoundedRectangle(cornerRadius: cornerRadius))
            .accessibilityHidden(true)
    }
}

#if DEBUG
    #Preview {
        AppBadge(icon: "bell.fill")
            .padding()
            .appPreview()
    }
#endif
