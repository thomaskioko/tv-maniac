import Components
import DesignSystem
import SwiftUI

private let previewShows: [PersonSheet.Show] = [
    .init(id: 1104, title: "Mad Men", posterUrl: nil, role: "Lane Pryce"),
    .init(id: 93740, title: "Foundation", posterUrl: nil, role: "Hari Seldon"),
]

private func previewSheet(
    name: String = "Jared Harris",
    isLoading: Bool = false,
    toast: Toast? = nil
) -> some View {
    PersonSheet(
        state: PersonSheet.State(
            name: name,
            roleInShow: "Hari Seldon",
            episodesInShow: "20 Episodes",
            bornLine: "Born Aug 24, 1961 in London, England, UK",
            biography: "Jared Francis Harris is a British actor, known for Mad Men, The Crown and Chernobyl.",
            otherShows: previewShows,
            otherShowsTitle: "Other shows",
            closeLabel: "Dismiss",
            showMoreLabel: "Show more",
            showLessLabel: "Show less",
            isLoading: isLoading
        ),
        toast: .constant(toast)
    )
    .appPreview()
}

#Preview("Content") {
    previewSheet()
}

#Preview("Loading") {
    previewSheet(name: "", isLoading: true)
}

#Preview("Error") {
    previewSheet(name: "", toast: Toast(type: .error, message: "No connection.", persistent: true))
}
