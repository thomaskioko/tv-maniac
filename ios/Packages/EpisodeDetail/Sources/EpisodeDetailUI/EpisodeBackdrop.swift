import Components
import DesignSystem
import SwiftUI

struct EpisodeBackdrop: View {
    @Environment(\.appTheme) private var theme

    let imageUrl: String?
    let isShown: Bool

    var body: some View {
        Color.clear
            .aspectRatio(ImageDimens.backdropAspect, contentMode: .fit)
            .overlay {
                GeometryReader { proxy in
                    LazyResizableImage(
                        url: imageUrl,
                        imageType: .backdrop,
                        size: proxy.size,
                        aspectRatio: ImageDimens.backdropAspect,
                        placeholderIcon: "film"
                    )
                    .blurEffect(isWatched: isShown)
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: theme.shapes.medium))
    }
}

#Preview {
    EpisodeBackdrop(imageUrl: nil, isShown: true)
}
