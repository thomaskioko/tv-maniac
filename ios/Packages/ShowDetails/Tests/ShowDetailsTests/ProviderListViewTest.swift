import Components
import DesignSystem
import Models
@testable import ShowDetailsUI
import SnapshotTestingLib
import SwiftUI
import XCTest

@MainActor
class ProviderListViewTest: SnapshotTestCase {
    private let title = "Where to Watch"
    private let credit = "Streaming data powered by JustWatch"
    private let longName = "Paramount+ Amazon Channel with Showtime"

    func test_ProviderListView() throws {
        let logo = try logoUrl()

        row([netflix(logo), plutoTv(logo), paramount(logo)])
            .appPreview()
            .assertSnapshot(layout: .fixed(width: 414, height: 180), settleSystemSearch: true, testName: "ProviderList")
    }

    func test_ProviderListView_OneService() throws {
        try row([netflix(logoUrl())])
            .appPreview()
            .assertSnapshot(layout: .fixed(width: 414, height: 180), settleSystemSearch: true, testName: "ProviderList_OneService")
    }

    func test_ProviderListView_LongName() throws {
        try row([paramount(logoUrl())])
            .appPreview()
            .assertSnapshot(layout: .fixed(width: 320, height: 180), settleSystemSearch: true, testName: "ProviderList_LongName")
    }

    func test_ProviderListView_JoinedLabel() throws {
        try row([plutoTv(logoUrl(), offerLabel: "Stream, Free or With Ads")])
            .appPreview()
            .assertSnapshot(layout: .fixed(width: 414, height: 180), settleSystemSearch: true, testName: "ProviderList_JoinedLabel")
    }

    func test_ProviderListView_MissingLogo() {
        row([netflix(nil), plutoTv(nil)])
            .appPreview()
            .assertSnapshot(layout: .fixed(width: 414, height: 180), settleSystemSearch: true, testName: "ProviderList_MissingLogo")
    }

    func test_ProviderListView_GermanAccessibilityTextSize() throws {
        let logo = try logoUrl()

        ProviderListView(
            title: "Wo zu sehen",
            credit: "Streaming-Daten von JustWatch",
            items: [
                plutoTv(logo, offerLabel: "Kostenlos oder Mit Werbung"),
                paramount(logo, offerLabel: "Streamen"),
            ]
        )
        .appPreview()
        .environment(\.dynamicTypeSize, .accessibility3)
        .assertSnapshot(
            layout: .fixed(width: 414, height: 420),
            settleSystemSearch: true,
            testName: "ProviderList_GermanAccessibilityTextSize"
        )
    }

    func test_shouldDrawNothingGivenNoServices() {
        XCTAssertEqual(height(between: row([])), 36)
        XCTAssertGreaterThan(height(between: row([netflix(nil)])), 36)
    }

    func test_shouldReadTheNameAndTheOffersAsOneElementWithoutAButtonTrait() throws {
        let card = try ProviderCardView(provider: netflix(logoUrl()), maxWidth: 300)

        try withNodes(of: card.appPreview()) { nodes in
            let elements = nodes.filter(\.isAccessibilityElement)

            XCTAssertEqual(elements.compactMap(\.accessibilityLabel), ["Netflix, Stream"])
            XCTAssertEqual(elements.first?.accessibilityTraits.contains(.button), false)
        }
    }

    func test_shouldMarkTheTitleAsAHeading() throws {
        try withNodes(of: row([netflix(nil)]).appPreview()) { nodes in
            let titleNode = try XCTUnwrap(nodes.first { $0.isAccessibilityElement && $0.accessibilityLabel == self.title })

            XCTAssertTrue(titleNode.accessibilityTraits.contains(.header))
        }
    }

    func test_shouldNeverMakeACardWiderThanTheScreenWithoutItsMargins() throws {
        XCTAssertEqual(try rowWidth(of: paramount(nil), screenWidth: 320), 320, accuracy: 1)
        XCTAssertEqual(try rowWidth(of: netflix(nil), screenWidth: 320), 200 + 2 * TvManiacSpacingScheme.default.medium, accuracy: 1)
    }

    func test_shouldKeepTheCreditOutsideTheScrollingRow() throws {
        try withNodes(of: row([netflix(nil), plutoTv(nil)]).appPreview()) { nodes in
            let scrollingRow = try XCTUnwrap(nodes.compactMap { $0 as? UIScrollView }.first)
            let creditText = try XCTUnwrap(nodes.first { $0.accessibilityLabel == self.credit })
            let rowBottom = scrollingRow.convert(scrollingRow.bounds, to: nil).maxY

            XCTAssertEqual(creditText.accessibilityFrame.minY - rowBottom, TvManiacSpacingScheme.default.small, accuracy: 1)
        }
    }

    func test_shouldShowThePageColorThroughTheCard() {
        let theme = DarkTheme()
        let page = UIColor.testPage
        let card = ProviderCardView(provider: netflix(nil), maxWidth: 300)
            .appTheme(theme)
            .frame(width: 300, height: 100, alignment: .topLeading)
            .background(Color.testPage)
        let hosted = HostedView(card, size: CGSize(width: 300, height: 100))
        hosted.settle()

        let onSurface = UIColor(theme.colors.onSurface)
        let fill = hosted.pixel(x: 180, y: 8)
        let border = hosted.pixel(x: 100, y: 0)

        XCTAssertTrue(fill.isClose(to: blend(onSurface, over: page, opacity: 0.06), tolerance: 2), "\(fill)")
        XCTAssertTrue(border.isClose(to: blend(onSurface, over: page, opacity: 0.10), tolerance: 2), "\(border)")
    }

    private func row(_ items: [SwiftProviders]) -> ProviderListView {
        ProviderListView(title: title, credit: credit, items: items)
    }

    private func rowWidth(of provider: SwiftProviders, screenWidth: CGFloat) throws -> CGFloat {
        let hosted = HostedView(row([provider]).appPreview(), size: CGSize(width: screenWidth, height: 400))
        hosted.settle()
        return try hosted.scrollView().contentSize.width
    }

    private func netflix(_ logoUrl: String?) -> SwiftProviders {
        .init(providerId: 8, logoUrl: logoUrl, name: "Netflix", offerLabel: "Stream")
    }

    private func plutoTv(_ logoUrl: String?, offerLabel: String = "Free or With Ads") -> SwiftProviders {
        .init(providerId: 300, logoUrl: logoUrl, name: "Pluto TV", offerLabel: offerLabel)
    }

    private func paramount(_ logoUrl: String?, offerLabel: String = "Stream") -> SwiftProviders {
        .init(providerId: 582, logoUrl: logoUrl, name: longName, offerLabel: offerLabel)
    }

    private func logoUrl() throws -> String {
        try flatImageUrl(.testLogo, size: CGSize(width: 88, height: 88))
    }

    private func height(between section: ProviderListView) -> CGFloat {
        let stack = VStack(spacing: 16) {
            Color.clear.frame(height: 10)
            section
            Color.clear.frame(height: 10)
        }
        return UIHostingController(rootView: stack.appPreview()).sizeThatFits(in: CGSize(width: 414, height: 800)).height
    }

    private func blend(_ top: UIColor, over bottom: UIColor, opacity: CGFloat) -> UIColor {
        var (tr, tg, tb, br, bg, bb, alpha) = (CGFloat(0), CGFloat(0), CGFloat(0), CGFloat(0), CGFloat(0), CGFloat(0), CGFloat(0))
        top.getRed(&tr, green: &tg, blue: &tb, alpha: &alpha)
        bottom.getRed(&br, green: &bg, blue: &bb, alpha: &alpha)
        return UIColor(
            red: br + (tr - br) * opacity,
            green: bg + (tg - bg) * opacity,
            blue: bb + (tb - bb) * opacity,
            alpha: 1
        )
    }
}
