import Observation
import SwiftUI

@Observable
@MainActor
public final class CarouselMotion {
    public private(set) var titleOpacity: Double = 1

    @ObservationIgnored var isMoving = false
    @ObservationIgnored var offset = CarouselOffset(x: 0, pageWidth: 0, contentWidth: 0) {
        didSet {
            let opacity = offset.titleOpacity
            guard opacity != titleOpacity else { return }
            titleOpacity = opacity
        }
    }

    public init() {}
}

struct CarouselOffset: Equatable {
    let x: CGFloat
    let pageWidth: CGFloat
    let contentWidth: CGFloat

    var titleOpacity: Double {
        guard pageWidth > 0 else { return 1 }
        let pages = x / pageWidth
        return 1 - 2 * abs(pages - pages.rounded())
    }

    func nearestPage(of pageCount: Int) -> Int {
        guard pageWidth > 0, pageCount > 0 else { return 0 }
        return min(max(Int((x / pageWidth).rounded()), 0), pageCount - 1)
    }

    func hasNewLayout(since previous: CarouselOffset) -> Bool {
        pageWidth != previous.pageWidth || contentWidth != previous.contentWidth
    }

    func rests(on page: Int) -> Bool {
        abs(x - pageWidth * CGFloat(page)) < 0.5
    }
}
