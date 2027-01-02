import Calendar
import Components
import DesignSystem
import Progress
import SwiftUI
import TvManiacKit
import UpNext

struct ProgressTab: View {
    private let presenter: ProgressPresenter
    private let upNextPresenter: UpNextPresenter?
    private let upcomingPresenter: UpcomingPresenter?
    private let calendarPresenter: CalendarPresenter?

    init(presenter: ProgressPresenter) {
        self.presenter = presenter
        upNextPresenter = presenter.upNext as? UpNextPresenter
        upcomingPresenter = presenter.upcoming as? UpcomingPresenter
        calendarPresenter = presenter.calendar as? CalendarPresenter
    }

    var body: some View {
        if let upNextPresenter, let upcomingPresenter, let calendarPresenter {
            ProgressTabContent(
                presenter: presenter,
                upNextPresenter: upNextPresenter,
                upcomingPresenter: upcomingPresenter,
                calendarPresenter: calendarPresenter
            )
        }
    }
}

private struct ProgressTabContent: View {
    private let presenter: ProgressPresenter
    private let upNextPresenter: UpNextPresenter
    private let upcomingPresenter: UpcomingPresenter
    private let calendarPresenter: CalendarPresenter
    @StateValue private var progressState: ProgressState
    @StateValue private var upNextState: UpNextState
    @StateValue private var upcomingState: UpcomingState
    @StateValue private var calendarState: CalendarState
    @State private var toast: Toast?

    init(
        presenter: ProgressPresenter,
        upNextPresenter: UpNextPresenter,
        upcomingPresenter: UpcomingPresenter,
        calendarPresenter: CalendarPresenter
    ) {
        self.presenter = presenter
        self.upNextPresenter = upNextPresenter
        self.upcomingPresenter = upcomingPresenter
        self.calendarPresenter = calendarPresenter
        _progressState = .init(presenter.stateValue)
        _upNextState = .init(upNextPresenter.stateValue)
        _upcomingState = .init(upcomingPresenter.stateValue)
        _calendarState = .init(calendarPresenter.stateValue)
    }

    var body: some View {
        ProgressScreen(
            state: progressState.toState(),
            upNextTabTag: ProgressTestTags.shared.UPNEXT_TAB,
            upcomingTabTag: ProgressTestTags.shared.UPCOMING_TAB,
            calendarTabTag: ProgressTestTags.shared.CALENDAR_TAB,
            onPageChanged: { page in
                presenter.dispatch(action: ProgressActionSelectPage(index: Int32(page)))
            },
            upNextContent: {
                upNextContent
            },
            upcomingContent: {
                upcomingContent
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

    private var upcomingContent: some View {
        UpcomingPageContent(
            groups: upcomingState.groups.map { $0.toSwift() },
            isLoading: upcomingState.isLoading,
            emptyText: String(.label_upcoming_empty),
            listTag: UpcomingTestTags.shared.LIST_TEST_TAG,
            emptyStateTag: UpcomingTestTags.shared.EMPTY_STATE_TEST_TAG,
            groupTag: { UpcomingTestTags.shared.groupTitle(title: $0) },
            showTag: { UpcomingTestTags.shared.showRow(showId: $0) },
            onShowClick: { upcomingPresenter.dispatch(action: UpcomingShowClicked(showId: $0)) }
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
    func toState<U: View, N: View, C: View>() -> ProgressScreen<U, N, C>.State {
        ProgressScreen<U, N, C>.State(
            title: String(.label_discover_up_next),
            isLoading: isLoading,
            selectedPage: Int(selectedPage),
            upNextTabTitle: String(.label_discover_up_next),
            upcomingTabTitle: String(.title_upcoming),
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

private extension UpcomingGroup {
    func toSwift() -> SwiftUpcomingGroup {
        SwiftUpcomingGroup(
            title: title,
            shows: shows.map {
                SwiftUpcomingShow(
                    showId: $0.showId,
                    showName: $0.showName,
                    posterUrl: $0.posterUrl,
                    episodeText: $0.episodeText,
                    daysNumber: $0.daysNumber,
                    daysText: $0.daysText,
                    contentDescription: $0.contentDescription
                )
            }
        )
    }
}
