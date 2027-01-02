//
//  ScreenRegistryBootstrap.swift
//  tv-maniac
//
//  Registers every feature presenter->view mapping into the `ScreenRegistry` at app startup.
//  Equivalent to the Android `Set<ScreenContent>` / `Set<SheetContent>` Metro multibindings:
//  adding a new screen means adding one line here. `RootNavigationView` itself does not change.
//

import CastList
import ChangeLog
import Debug
import DesignSystem
import EpisodeDetail
import EpisodeTracking
import FeatureFlags
import GenreShows
import Home
import Lists
import MoreShows
import PersonSheet
import RatingSheet
import Search
import SeasonDetails
import SectionBrowse
import Settings
import ShowDetails
import ShowList
import Statistics
import SwiftUI
import Trailers
import TvManiac
import TvManiacKit
import WatchDateSelection
import WhatsNew

public enum ScreenRegistryBootstrap {
    public static func makeRegistry() -> ScreenRegistry {
        let registry = ScreenRegistry()
        registerScreens(into: registry)
        registerSheets(into: registry)
        return registry
    }

    private static func registerScreens(into registry: ScreenRegistry) {
        registry.registerScreen(for: ShowDetailsPresenter.self) { ShowDetailsView(presenter: $0) }
        registry.registerScreen(for: SeasonDetailsPresenter.self) { SeasonDetailsView(presenter: $0) }
        registry.registerScreen(for: SearchShowsPresenter.self) { SearchTab(presenter: $0) }
        registry.registerScreen(for: SettingsPresenter.self) { SettingsView(presenter: $0) }
        registry.registerScreen(for: DebugPresenter.self) { DebugMenuView(presenter: $0) }
        registry.registerScreen(for: FeatureFlagsPresenter.self) { FeatureFlagsView(presenter: $0) }
        registry.registerScreen(for: MoreShowsPresenter.self) { MoreShowsView(presenter: $0) }
        registry.registerScreen(for: UpcomingMonthPresenter.self) { UpcomingMonthView(presenter: $0) }
        registry.registerScreen(for: SectionBrowsePresenter.self) { SectionBrowseView(presenter: $0) }
        registry.registerScreen(for: GenreShowsPresenter.self) { GenreShowsView(presenter: $0) }
        registry.registerScreen(for: TrailersPresenter.self) { TrailersView(presenter: $0) }
        registry.registerScreen(for: StatisticsPresenter.self) { StatisticsView(presenter: $0) }
        registry.registerScreen(for: ListsPresenter.self) { ListsView(presenter: $0) }
        registry.registerScreen(for: ListDetailPresenter.self) { ListDetailView(presenter: $0) }
        registry.registerScreen(for: UpNextPresenter.self) { UpNextView(presenter: $0) }
        registry.registerScreen(for: EpisodeDetailsPresenter.self) { EpisodeDetailsView(presenter: $0) }
        registry.registerScreen(for: ChangeLogPresenter.self) { ChangeLogView(presenter: $0) }
    }

    private static func registerSheets(into registry: ScreenRegistry) {
        registry.registerSheet(
            for: EpisodeSheetPresenter.self,
            builder: { EpisodeDetailSheetView(presenter: $0) },
            dismiss: { $0.dispatch(action: EpisodeSheetActionDismiss()) }
        )
        registry.registerSheet(
            for: ShowListPresenter.self,
            builder: { ShowListSheetView(presenter: $0) },
            dismiss: { $0.dispatch(action: ShowListActionDismiss()) }
        )
        registry.registerSheet(
            for: CastListPresenter.self,
            builder: { CastListSheetView(presenter: $0) },
            dismiss: { $0.dispatch(action: CastListActionDismissed()) }
        )
        registry.registerSheet(
            for: PersonSheetPresenter.self,
            builder: { PersonSheetView(presenter: $0) },
            dismiss: { $0.dispatch(action: PersonSheetActionDismissed()) }
        )
        registry.registerSheet(
            for: RatingSheetPresenter.self,
            builder: { RatingSheetView(presenter: $0) },
            dismiss: { $0.dispatch(action: RatingSheetActionDismissed()) }
        )
        registry.registerSheet(
            for: MarkConfirmationPresenter.self,
            builder: { MarkConfirmationSheetView(presenter: $0) },
            dismiss: { $0.dispatch(action: MarkConfirmationActionDismissed()) }
        )
        registry.registerSheet(
            for: WatchDateSelectionPresenter.self,
            builder: { WatchDateSelectionView(presenter: $0) },
            dismiss: { $0.dispatch(action: WatchDateSelectionActionDismissed()) }
        )
        registry.registerSheet(
            for: WhatsNewPresenter.self,
            presentation: .fullScreen,
            builder: { WhatsNewView(presenter: $0) },
            dismiss: { $0.dispatch(action: WhatsNewActionDismissed()) }
        )
    }
}
