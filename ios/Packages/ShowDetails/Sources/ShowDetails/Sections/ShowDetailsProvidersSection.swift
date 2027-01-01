import Components
import DesignSystem
import Models
import ShowDetailsUI
import SwiftUI
import TvManiacKit

struct ShowDetailsProvidersSection: View {
    private let presenter: ShowDetailsProvidersPresenter
    @StateValue private var state: ShowDetailsProvidersState

    init(presenter: ShowDetailsProvidersPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    var body: some View {
        ProviderListView(
            title: String(.title_providers),
            credit: String(.title_providers_label),
            items: Array(state.providers).map { $0.toSwift() },
            rowTag: ShowDetailsTestTags.shared.WATCH_PROVIDERS_SECTION_TEST_TAG
        )
    }
}
