import Foundation

@MainActor
public final class CarouselMotion {
    var isMoving = false
    var offset = CarouselOffset(x: 0, pageWidth: 0, contentWidth: 0)

    public nonisolated init() {}
}

struct CarouselOffset: Equatable {
    let x: CGFloat
    let pageWidth: CGFloat
    let contentWidth: CGFloat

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
