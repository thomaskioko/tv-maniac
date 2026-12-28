import Components
import DesignSystem
import PersonSheetUI
import SnapshotTestingLib
import SwiftUI
import XCTest

class PersonSheetTest: SnapshotTestCase {
    private let shows: [PersonSheet.Show] = [
        .init(id: 1104, title: "Mad Men", posterUrl: nil, role: "Lane Pryce, Director"),
        .init(id: 93740, title: "Foundation", posterUrl: nil, role: "Hari Seldon"),
        .init(id: 4040, title: "New York Undercover", posterUrl: nil, role: nil),
    ]

    private let biography = """
    Jared Francis Harris is a British actor. He is known for his roles as Lane Pryce in the drama series Mad Men, \
    King George VI in The Crown, Anderson Dawes in The Expanse and Valery Legasov in Chernobyl. He was born in London \
    and is the son of the actor Richard Harris. He studied at Duke University, where he directed student plays, and at \
    the Central School of Speech and Drama. His film work includes roles in Lincoln, Sherlock Holmes and Allied.
    """

    func test_PersonSheet_Loading() {
        sheet(PersonSheet.State(closeLabel: "Dismiss", isLoading: true))
            .assertSnapshot(testName: "PersonSheet_Loading")
    }

    func test_PersonSheet_Content() {
        sheet(content())
            .assertSnapshot(layout: .fixed(width: 390, height: 1200), testName: "PersonSheet_Content")
    }

    func test_PersonSheet_NoBiographyNoOtherShows() {
        sheet(content(biography: nil, otherShows: []))
            .assertSnapshot(testName: "PersonSheet_NoBiographyNoOtherShows")
    }

    func test_PersonSheet_Error() {
        sheet(
            PersonSheet.State(closeLabel: "Dismiss", isLoading: false),
            toast: Toast(type: .error, message: "No connection. Check your network.", persistent: true)
        )
        .assertSnapshot(testName: "PersonSheet_Error")
    }

    func test_PersonSheet_ContentError() {
        sheet(content(), toast: Toast(type: .error, message: "No connection. Check your network."))
            .assertSnapshot(testName: "PersonSheet_ContentError")
    }

    func test_PersonSheet_GermanAccessibilitySize() {
        sheet(
            PersonSheet.State(
                name: "Jared Harris",
                roleInShow: "Hari Seldon",
                episodesInShow: "20 Folgen",
                bornLine: "Geboren: Aug 24, 1961 in London, England, UK",
                biography: biography,
                otherShows: [
                    .init(
                        id: 456,
                        title: "The Simpsons",
                        posterUrl: nil,
                        role: "Homer Simpson / Abe Simpson / Barney Gumble / Krusty (voice)"
                    ),
                    .init(id: 1104, title: "Mad Men", posterUrl: nil, role: "Lane Pryce, Director"),
                    .init(id: 4040, title: "New York Undercover", posterUrl: nil, role: nil),
                ],
                otherShowsTitle: "Weitere Serien",
                closeLabel: "Schließen",
                showMoreLabel: "Mehr anzeigen",
                showLessLabel: "Weniger anzeigen",
                isLoading: false
            )
        )
        .environment(\.dynamicTypeSize, .accessibility5)
        .assertSnapshot(layout: .fixed(width: 390, height: 2600), testName: "PersonSheet_GermanAccessibilitySize")
    }

    private func content(biography: String?, otherShows: [PersonSheet.Show]) -> PersonSheet.State {
        PersonSheet.State(
            name: "Jared Harris",
            roleInShow: "Hari Seldon",
            episodesInShow: "20 Episodes",
            bornLine: "Born Aug 24, 1961 in London, England, UK",
            biography: biography,
            otherShows: otherShows,
            otherShowsTitle: "Other shows",
            closeLabel: "Dismiss",
            showMoreLabel: "Show more",
            showLessLabel: "Show less",
            isLoading: false
        )
    }

    private func content() -> PersonSheet.State {
        content(biography: biography, otherShows: shows)
    }

    private func sheet(_ state: PersonSheet.State, toast: Toast? = nil) -> some View {
        PersonSheet(state: state, toast: .constant(toast))
            .appPreview()
    }
}
