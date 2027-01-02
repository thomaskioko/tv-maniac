import DesignSystem
import SwiftUI
import UIKit

struct SamplePicture: View {
    let width: CGFloat

    var body: some View {
        Image(uiImage: .samplePoster)
            .resizable()
            .frame(width: width, height: width / ImageDimens.posterAspect)
    }
}

extension UIImage {
    static let samplePoster = UIImage(named: "sample_poster", in: .module, with: nil) ?? UIImage()
}
