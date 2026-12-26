@testable import Components
import XCTest

final class CarouselOffsetTest: XCTestCase {
    func test_NearestPage_IsThePageThatFillsMostOfTheCarousel() {
        XCTAssertEqual(offset(x: 199).nearestPage(of: 5), 0)
        XCTAssertEqual(offset(x: 201).nearestPage(of: 5), 1)
        XCTAssertEqual(offset(x: 1600).nearestPage(of: 5), 4)
    }

    func test_NearestPage_StaysInsideTheListWhenTheCarouselBounces() {
        XCTAssertEqual(offset(x: -250).nearestPage(of: 5), 0)
        XCTAssertEqual(offset(x: 1900).nearestPage(of: 5), 4)
    }

    func test_Rests_OnlyOnTheEdgeOfThePage() {
        XCTAssertTrue(offset(x: 400).rests(on: 1))
        XCTAssertFalse(offset(x: 401).rests(on: 1))
        XCTAssertFalse(offset(x: 567.5).rests(on: 1))
    }

    func test_TitleOpacity_FadesTowardsTheMiddleOfTwoPages() {
        XCTAssertEqual(offset(x: 400).titleOpacity, 1, accuracy: 0.001)
        XCTAssertEqual(offset(x: 500).titleOpacity, 0.5, accuracy: 0.001)
        XCTAssertEqual(offset(x: 600).titleOpacity, 0, accuracy: 0.001)
    }

    func test_TitleOpacity_IsFullBeforeTheFirstLayout() {
        XCTAssertEqual(CarouselOffset(x: 0, pageWidth: 0, contentWidth: 0).titleOpacity, 1)
    }

    private func offset(x: CGFloat) -> CarouselOffset {
        CarouselOffset(x: x, pageWidth: 400, contentWidth: 2000)
    }
}
