import Components
import Models
import SectionBrowseUI
import SwiftUI
import TvManiac
import TvManiacKit

public struct SectionBrowseView: View {
    private let presenter: SectionBrowsePresenter
    @StateValue private var uiState: SectionBrowseState
    @State private var toast: Toast?

    public init(presenter: SectionBrowsePresenter) {
        self.presenter = presenter
        _uiState = .init(presenter.stateValue)
    }

    public var body: some View {
        SectionBrowseScreen(state: uiState.toState(), toast: $toast, tags: .shared) { action in
            switch action {
            case .back: presenter.dispatch(action: SectionBackClicked())
            case .retryPage: presenter.dispatch(action: RetrySection())
            case let .visibleRows(ids): presenter.dispatch(action: VisibleRowsChanged(ids: ids))
            case let .show(showId): presenter.dispatch(action: SectionShowClicked(showId: showId))
            case let .seeAll(id): presenter.dispatch(action: RowSeeAllClicked(id: id))
            case let .retryRow(id): presenter.dispatch(action: RowRetryClicked(id: id))
            }
        }
        .refreshable {
            try? await presenter.refresh()
        }
        .showToast($toast, for: uiState.message) { id in
            presenter.dispatch(action: SectionMessageShown(id: id))
        }
        .screenTag(SectionBrowseTestTags.shared.SCREEN_TEST_TAG)
    }
}

private extension SectionBrowseState {
    func toState() -> SectionBrowseScreen.State {
        .init(
            title: title,
            subtitle: subtitle,
            systemImage: icon.systemImage,
            headerImageUrl: headerImageUrl,
            rows: rows.map { $0.toRow() },
            isLoadingRows: isLoadingRows,
            loadError: loadError,
            seeAllLabel: labels.seeAll,
            retryLabel: labels.retry,
            backLabel: labels.back,
            emptyText: String(.generic_empty_content),
            captionLabels: .init(
                scoreFormat: { String(.cd_show_score, parameter: $0) },
                dateFormat: { String(.cd_show_starts, parameter: $0) },
                inLibrary: String(.cd_in_library)
            )
        )
    }
}

private extension SectionIcon {
    var systemImage: String {
        switch self {
        case .genre: "theatermasks"
        case .month: "calendar"
        default: "square.grid.2x2"
        }
    }
}

private extension SectionRowModel {
    func toRow() -> SectionBrowseScreen.Row {
        .init(
            id: id,
            title: title,
            shows: shows.map { show in
                SwiftShow(
                    showId: show.showId,
                    title: show.title,
                    posterUrl: show.posterUrl,
                    inLibrary: show.inLibrary,
                    score: show.score?.doubleValue,
                    date: show.date
                )
            },
            isLoading: isLoading,
            error: error
        )
    }
}

private extension SectionBrowseScreen.Tags {
    static var shared: Self {
        let tags = SectionBrowseTestTags.shared
        return .init(
            back: tags.BACK_BUTTON_TEST_TAG,
            chips: tags.CHIPS_TEST_TAG,
            pageRetry: tags.PAGE_RETRY_TEST_TAG,
            chip: { tags.chip(rowId: $0) },
            row: { tags.row(rowId: $0) },
            rowRetry: { tags.rowRetry(rowId: $0) },
            seeAll: { tags.seeAll(rowId: $0) },
            showCard: { tags.showCard(rowId: $0, showId: $1) }
        )
    }
}
