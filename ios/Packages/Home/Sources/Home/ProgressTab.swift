import Calendar
import Components
import DesignSystem
import Progress
import SwiftUI
import TvManiacKit

struct ProgressTab: View {
    private let presenter: ProgressPresenter
    private let upNextPresenter: UpNextPresenter?
    private let calendarPresenter: CalendarPresenter?

    init(presenter: ProgressPresenter) {
        self.presenter = presenter
        upNextPresenter = presenter.upNext as? UpNextPresenter
        calendarPresenter = presenter.calendar as? CalendarPresenter
    }

    var body: some View {
        if let upNextPresenter, let calendarPresenter {
            ProgressTabContent(
                presenter: presenter,
                upNextPresenter: upNextPresenter,
                calendarPresenter: calendarPresenter
            )
        }
    }
}

private struct ProgressTabContent: View {
    private let presenter: ProgressPresenter
    private let upNextPresenter: UpNextPresenter
    private let calendarPresenter: CalendarPresenter
    @StateValue private var progressState: ProgressState
    @StateValue private var upNextState: UpNextState
    @StateValue private var calendarState: CalendarState
    @State private var toast: Toast?

    init(
        presenter: ProgressPresenter,
        upNextPresenter: UpNextPresenter,
        calendarPresenter: CalendarPresenter
    ) {
        self.presenter = presenter
        self.upNextPresenter = upNextPresenter
        self.calendarPresenter = calendarPresenter
        _progressState = .init(presenter.stateValue)
        _upNextState = .init(upNextPresenter.stateValue)
        _calendarState = .init(calendarPresenter.stateValue)
    }

    var body: some View {
        ProgressScreen(
            state: progressState.toState(),
            upNextTabTag: ProgressTestTags.shared.UPNEXT_TAB,
            calendarTabTag: ProgressTestTags.shared.CALENDAR_TAB,
            onPageChanged: { page in
                presenter.dispatch(action: ProgressActionSelectPage(index: Int32(page)))
            },
            upNextContent: {
                upNextContent
            },
            calendarContent: {
                calendarContent
            }
        )
        .showToast($toast, for: upNextState.message) { id in
            upNextPresenter.dispatch(action: UpNextMessageShown(id: id))
        }
        .toastView(toast: $toast)
        .screenTag(ProgressTestTags.shared.SCREEN_TEST_TAG)
    }

    private var upNextContent: some View {
        UpNextPageContent(
            presenter: upNextPresenter,
            uiState: upNextState
        )
    }

    private var calendarContent: some View {
        CalendarPageContent(
            state: calendarState.toState(),
            lockedBadgeText: calendarState.lockedBadgeText,
            lockedActionText: calendarState.lockedActionText,
            lockedAccessibilityLabel: calendarState.lockedContentDescription,
            screenTestTag: CalendarTestTags.shared.SCREEN_TEST_TAG,
            loggedOutTestTag: CalendarTestTags.shared.LOGGED_OUT_STATE_TEST_TAG,
            onUpgradeClicked: { calendarPresenter.dispatch(action: CalendarUpgradeClicked()) },
            moreEpisodesFormat: { count in
                String(format: calendarState.moreEpisodesFormat, count)
            },
            onPreviousWeek: {
                calendarPresenter.dispatch(action: NavigateToPreviousWeek())
            },
            onNextWeek: {
                calendarPresenter.dispatch(action: NavigateToNextWeek())
            },
            onEpisodeCardClicked: { showId, episodeId in
                calendarPresenter.dispatch(action: EpisodeCardClicked(
                    showId: showId,
                    episodeId: episodeId.map { KotlinLong(value: $0) }
                ))
            },
            episodeMenuItems: calendarMenuItems
        )
    }

    private func calendarMenuItems(for episodeId: Int64) -> [EpisodeRowMenuItem] {
        let episode = Array(calendarState.dateGroups)
            .flatMap { Array($0.episodes) }
            .first { $0.episodeId?.int64Value == episodeId }
        return (episode?.menuItems ?? []).toRowMenuItems { item in
            calendarPresenter.dispatch(action: CalendarActionEpisodeMenuItemClicked(episodeId: episodeId, item: item))
        }
    }
}

private extension ProgressState {
    func toState<U: View, C: View>() -> ProgressScreen<U, C>.State {
        ProgressScreen<U, C>.State(
            title: String(.label_discover_up_next),
            isLoading: isLoading,
            selectedPage: Int(selectedPage),
            upNextTabTitle: String(.label_discover_up_next),
            calendarTabTitle: String(.title_calendar)
        )
    }
}

private extension CalendarState {
    func toState() -> CalendarPageContent.State {
        CalendarPageContent.State(
            screenState: toScreenState(),
            weekLabel: weekLabel,
            canNavigatePrevious: canNavigatePrevious,
            canNavigateNext: canNavigateNext,
            isRefreshing: isRefreshing
        )
    }

    private func toScreenState() -> CalendarScreenState {
        let underlying = toUnderlyingScreenState()
        return if isLocked {
            .locked(underlying: underlying, title: lockedTitle, message: lockedMessage)
        } else {
            underlying
        }
    }

    private func toUnderlyingScreenState() -> CalendarScreenState {
        if showLoading {
            .loading
        } else if !isLoggedIn {
            .loginRequired(title: loginTitle, message: loginMessage)
        } else if isEmpty {
            .empty(title: emptyTitle, message: emptyMessage)
        } else {
            .content(dateGroups: Array(dateGroups).map { $0.toSwift() })
        }
    }
}
