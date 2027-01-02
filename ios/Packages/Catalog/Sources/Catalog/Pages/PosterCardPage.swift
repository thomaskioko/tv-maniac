import Components
import DesignSystem
import Nuke
import NukeUI
import SwiftUI

struct PosterCardPage: View {
    @Environment(\.appTheme) private var theme
    private let title = "Sample Show"
    private let picture = "sample_poster"
    private let width = ImageDimens.posterWidth(.compact)
    private var height: CGFloat {
        width / ImageDimens.posterAspect
    }

    var body: some View {
        PageColumn {
            LazyVGrid(
                columns: Array(repeating: GridItem(.flexible(), spacing: theme.spacing.medium, alignment: .topLeading), count: 2),
                alignment: .leading,
                spacing: theme.spacing.small
            ) {
                card("With a picture") {
                    PosterItemView(title: title, posterUrl: picture, posterWidth: width, posterHeight: height)
                }
                card("Without a picture") {
                    PosterItemView(title: title, posterUrl: nil, posterWidth: width, posterHeight: height)
                }
                card("In the library") {
                    PosterItemView(title: title, posterUrl: picture, isInLibrary: true, posterWidth: width, posterHeight: height)
                }
                card("Another library icon") {
                    PosterItemView(
                        title: title,
                        posterUrl: picture,
                        libraryImageOverlay: "star.fill",
                        isInLibrary: true,
                        posterWidth: width,
                        posterHeight: height
                    )
                }
                card("Another shape") {
                    PosterItemView(
                        title: title,
                        posterUrl: picture,
                        posterWidth: width,
                        posterHeight: height,
                        posterRadius: theme.shapes.large
                    )
                }
                card("Another width") {
                    PosterItemView(
                        title: title,
                        posterUrl: picture,
                        posterWidth: ImageDimens.compactThumbnailWidth(.compact),
                        aspectRatio: ImageDimens.posterAspect
                    )
                }
                card("Another ratio") {
                    PosterItemView(title: title, posterUrl: picture, posterWidth: width, aspectRatio: ImageDimens.castAspect)
                }
                card("Without a title") {
                    PosterItemView(title: nil, posterUrl: nil, posterWidth: width, posterHeight: height)
                }
            }
        }
        .imagePipeline(.sample)
    }

    private func card(_ name: String, @ViewBuilder poster: () -> some View) -> some View {
        VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
            Text(name)
                .textStyle(theme.typography.bodySmall)
                .foregroundStyle(theme.colors.onBackground)
            poster()
        }
    }
}

private extension ImagePipeline {
    static let sample = ImagePipeline { $0.imageCache = SampleImageCache() }
}

private final class SampleImageCache: ImageCaching {
    private let picture = ImageContainer(image: .samplePoster)

    subscript(_: ImageCacheKey) -> ImageContainer? {
        get { picture }
        set { _ = newValue }
    }

    func removeAll() {}
}

#Preview {
    ScrollView {
        PosterCardPage()
    }
    .appPreview()
}
