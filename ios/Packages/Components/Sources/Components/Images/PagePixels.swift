import DesignSystem
import Nuke
import UIKit

enum PagePixels {
    private static let width = 48
    private static let height = 72

    static func request(for imageUrl: String) -> ImageRequest? {
        ImageConfiguration.transformURL(imageUrl, imageType: .thumbnail)
            .map { ImageRequest(url: $0, options: [.disableMemoryCacheWrites]) }
    }

    @concurrent
    static func colors(for request: ImageRequest, isDark: Bool, pickColors: PickPageColors) async -> PageColors? {
        guard let image = try? await ImagePipeline.shared.image(for: request),
              let pixels = pixels(of: image)
        else { return nil }
        return pickColors(pixels, isDark)
    }

    private static func pixels(of image: UIImage) -> [Int32]? {
        guard let source = image.cgImage, let space = CGColorSpace(name: CGColorSpace.sRGB) else { return nil }
        var pixels = [UInt32](repeating: 0, count: width * height)
        let isDrawn = pixels.withUnsafeMutableBytes { buffer in
            let context = CGContext(
                data: buffer.baseAddress,
                width: width,
                height: height,
                bitsPerComponent: 8,
                bytesPerRow: width * 4,
                space: space,
                bitmapInfo: CGImageAlphaInfo.premultipliedFirst.rawValue | CGBitmapInfo.byteOrder32Little.rawValue
            )
            context?.draw(source, in: CGRect(x: 0, y: 0, width: width, height: height))
            return context != nil
        }
        return isDrawn ? pixels.map(unpremultiplied) : nil
    }

    private static func unpremultiplied(_ pixel: UInt32) -> Int32 {
        let alpha = pixel >> 24
        guard alpha > 0, alpha < 255 else { return Int32(bitPattern: pixel) }
        let channel = { (shift: UInt32) in
            min((((pixel >> shift) & 0xFF) * 255 + alpha / 2) / alpha, 255) << shift
        }
        return Int32(bitPattern: alpha << 24 | channel(16) | channel(8) | channel(0))
    }
}
