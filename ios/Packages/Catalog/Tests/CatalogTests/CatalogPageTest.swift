@testable import Catalog
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

class CatalogPageTest: SnapshotTestCase {
    func test_CatalogPages() {
        for page in CatalogPage.allCases {
            for catalogTheme in page == .colors ? CatalogTheme.allCases : [.light, .dark] {
                page.content
                    .frame(width: 400)
                    .appPreview(catalogTheme.theme)
                    .assertSnapshot(
                        layout: .sizeThatFits,
                        styles: catalogTheme.colorScheme == .dark ? .dark : .light,
                        testName: "\(page.rawValue)_\(catalogTheme.rawValue)"
                    )
            }
        }
    }
}
