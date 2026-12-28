import DesignSystem
import DiscoverUI
import Models
import SwiftUI
import XCTest

@MainActor
final class DiscoverFeaturedTitleTest: XCTestCase {
    func test_showsTheTitleOfTheNewShowWhenTheListChanges() throws {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 390, height: 844))
        let host = UIHostingController(rootView: content(titles: ["Breaking Bad", "Game of Thrones"]))
        window.rootViewController = host
        window.isHidden = false
        let before = try picture(of: window, named: "before")

        host.rootView = content(titles: ["Game of Thrones", "Breaking Bad"])
        let after = try picture(of: window, named: "after")

        window.rootViewController = UIHostingController(rootView: content(titles: ["Game of Thrones", "Breaking Bad"]))
        let expected = try picture(of: window, named: "expected")

        XCTAssertNotEqual(before, after)
        XCTAssertEqual(after, expected)
    }

    private func content(titles: [String]) -> some View {
        DiscoverFeaturedContent(
            shows: titles.map { title in
                SwiftShow(
                    showId: Int64(title.count),
                    title: title,
                    posterUrl: nil,
                    backdropUrl: nil,
                    inLibrary: false,
                    overview: "The story of \(title)."
                )
            },
            currentIndex: .constant(0),
            onShowClicked: { _ in },
            onIndexChanged: { _ in }
        )
        .appPreview()
    }

    private func picture(of window: UIWindow, named name: String) throws -> Data {
        window.layoutIfNeeded()
        RunLoop.main.run(until: Date().addingTimeInterval(0.5))
        let image = UIGraphicsImageRenderer(bounds: window.bounds).image { context in
            window.layer.render(in: context.cgContext)
        }
        let attachment = XCTAttachment(image: image)
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
        return try XCTUnwrap(image.pngData())
    }
}
