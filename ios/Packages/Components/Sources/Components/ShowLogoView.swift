import DesignSystem
import NukeUI
import SwiftUI

public struct ShowLogoView: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private let title: String
    private let logoUrl: String?
    private let textStyle: TvManiacTextStyle?
    private let color: Color?
    private let lineLimit: Int

    public init(
        title: String,
        logoUrl: String?,
        textStyle: TvManiacTextStyle? = nil,
        color: Color? = nil,
        lineLimit: Int = 2
    ) {
        self.title = title
        self.logoUrl = logoUrl
        self.textStyle = textStyle
        self.color = color
        self.lineLimit = lineLimit
    }

    var logoAddress: URL? {
        ImageConfiguration.transformURL(logoUrl ?? "")
    }

    public var body: some View {
        Color.clear
            .aspectRatio(1 / GlassHeaderDefaults.logoHeightToHeaderWidth, contentMode: .fit)
            .overlay {
                GeometryReader { proxy in
                    logo(width: proxy.size.width * GlassHeaderDefaults.logoWidth, height: proxy.size.height)
                        .frame(maxWidth: .infinity)
                }
            }
            .accessibilityRepresentation {
                if !title.isEmpty {
                    Text(title).accessibilityAddTraits(.isHeader)
                }
            }
    }

    private func logo(width: CGFloat, height: CGFloat) -> some View {
        LazyImage(
            url: logoAddress,
            transaction: Transaction(animation: .easeInOut(duration: GlassHeaderDefaults.logoFadeDuration))
        ) { state in
            if let image = state.image {
                image
                    .resizable()
                    .scaledToFit()
                    .frame(width: width, height: height, alignment: .bottom)
                    .shadow(color: theme.colors.shadow.opacity(GlassHeaderDefaults.shadowOpacity), radius: GlassHeaderDefaults.shadowRadius)
            } else {
                Text(title)
                    .textStyle(textStyle ?? theme.typography.headlineLarge)
                    .foregroundStyle(color ?? theme.colors.onScrim)
                    .multilineTextAlignment(.center)
                    .lineLimit(lineLimit)
                    .fixedSize(horizontal: false, vertical: true)
                    .shadow(color: theme.colors.shadow.opacity(GlassHeaderDefaults.titleShadowOpacity), radius: GlassHeaderDefaults.shadowRadius)
                    .frame(width: width, height: height, alignment: .bottom)
                    .transition(.identity)
            }
        }
        .transaction { transaction in
            if reduceMotion {
                transaction.animation = nil
            }
        }
    }
}

#Preview("Logo") {
    ShowLogoView(title: "Arcane", logoUrl: "https://image.tmdb.org/t/p/w500/wheCC4cPW4dQ1fNZzBsZ5BBbsUJ.png")
        .background(.appOnSurfaceVariant)
}

#Preview("Title") {
    ShowLogoView(title: "Arcane", logoUrl: nil)
        .background(.appOnSurfaceVariant)
}
