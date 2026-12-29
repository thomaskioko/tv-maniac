import CoreImage
import Nuke
import NukeUI
import SwiftUI
import UIKit

public struct TransparentImageBackground: View {
    private let url: URL?

    public init(imageUrl: String?) {
        url = ImageConfiguration.transformURL(imageUrl ?? "", imageType: .backdrop)
    }

    public var body: some View {
        GeometryReader { proxy in
            LazyImage(url: url) { state in
                state.image?
                    .resizable()
                    .scaledToFill()
            }
            .processors([.resize(width: 64, unit: .pixels), Self.blur])
            .frame(width: proxy.size.width, height: proxy.size.height)
            .clipped()
        }
        .accessibilityHidden(true)
    }

    private static let blur = ImageProcessors.Anonymous(id: "tvmaniac.background-blur") { image in
        guard let input = image.cgImage else { return nil }
        let source = CIImage(cgImage: input)
        let blurred = source.clampedToExtent().applyingGaussianBlur(sigma: 4)
        return CIContext().createCGImage(blurred, from: source.extent).map(UIImage.init(cgImage:))
    }
}

#Preview {
    TransparentImageBackground(
        imageUrl: "https://image.tmdb.org/t/p/w780/fqldf2t8ztc9aiwn3k6mlX3tvRT.jpg"
    )
}
