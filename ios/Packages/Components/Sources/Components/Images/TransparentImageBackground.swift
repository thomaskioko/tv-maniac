import CoreImage
import Nuke
import SwiftUI
import UIKit

public struct TransparentImageBackground: View {
    private struct Shown {
        let url: URL
        let image: UIImage
    }

    private let url: URL?
    private let cover: Color
    private let animation: Animation?

    @State private var shown: Shown?

    public init(imageUrl: String?, cover: Color, animation: Animation?) {
        url = ImageConfiguration.transformURL(imageUrl ?? "", imageType: .backdrop)
        self.cover = cover
        self.animation = animation
    }

    public var body: some View {
        GeometryReader { proxy in
            ZStack {
                if let shown {
                    Image(uiImage: shown.image)
                        .resizable()
                        .scaledToFill()
                        .frame(width: proxy.size.width, height: proxy.size.height)
                        .clipped()
                        .id(shown.url)
                        .transition(.opacity)
                }
            }
            .frame(width: proxy.size.width, height: proxy.size.height)
            .overlay(cover.opacity(shown == nil ? 0 : 1))
        }
        .task(id: url) { await load() }
        .accessibilityHidden(true)
    }

    private func load() async {
        var next: Shown?
        if let url {
            let request = ImageRequest(url: url, processors: [.resize(width: 64, unit: .pixels), Self.blur])
            next = try? await Shown(url: url, image: ImagePipeline.shared.image(for: request))
        }
        guard !Task.isCancelled else { return }
        withAnimation(animation) { shown = next }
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
        imageUrl: "https://image.tmdb.org/t/p/w780/fqldf2t8ztc9aiwn3k6mlX3tvRT.jpg",
        cover: .black.opacity(0.7),
        animation: nil
    )
}
