import Components
import DesignSystem
import SwiftUI

struct AppBadge: View {
    static let size: CGFloat = 96

    let icon: String

    var body: some View {
        AppLogoTile(size: 64)
            .rotationEffect(.degrees(-7))
            .frame(width: Self.size, height: Self.size)
            .background(AppColorStyle(\.secondary).opacity(0.24), in: Circle())
            .overlay(alignment: .bottomTrailing) {
                Image(systemName: icon)
                    .resizable()
                    .scaledToFit()
                    .frame(width: 20, height: 20)
                    .foregroundStyle(.appOnSecondary)
                    .frame(width: 32, height: 32)
                    .background(.appSecondary, in: Circle())
                    .frame(width: 38, height: 38)
                    .background(.appBackground, in: Circle())
                    .offset(x: 4, y: 2)
            }
            .accessibilityHidden(true)
    }
}

struct AppLogoTile: View {
    let size: CGFloat

    var body: some View {
        TvManiacAppIcon.image()
            .resizable()
            .scaledToFill()
            .frame(width: size, height: size)
            .clipShape(RoundedRectangle(cornerRadius: size * 0.3125))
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
