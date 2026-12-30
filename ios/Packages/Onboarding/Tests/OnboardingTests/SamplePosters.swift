import UIKit

enum SamplePosters {
    static func urls(count: Int = 12) throws -> [String] {
        let folder = FileManager.default.temporaryDirectory.appendingPathComponent("sample-posters")
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        return try (0 ..< count).map { index in
            let file = folder.appendingPathComponent("\(index)-of-\(count).png")
            try poster(hue: CGFloat(index) / CGFloat(count)).write(to: file)
            return file.absoluteString
        }
    }

    private static func poster(hue: CGFloat) -> Data {
        let size = CGSize(width: 100, height: 150)
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        return UIGraphicsImageRenderer(size: size, format: format).pngData { context in
            for row in 0 ..< Int(size.height) {
                UIColor(hue: hue, saturation: 0.8, brightness: 1 - 0.7 * CGFloat(row) / size.height, alpha: 1).setFill()
                context.fill(CGRect(x: 0, y: CGFloat(row), width: size.width, height: 1))
            }
        }
    }
}
