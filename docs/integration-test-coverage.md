# Tv Maniac integration test coverage

Use the [feature map](feature-map.md) to look up user flows. This companion lists, for each feature, the Android flow and journey tests and the iOS UI tests that cover it, at `754c21dc0dac`. `None` means you run the flow on a device by hand. Each row describes assertions in the source; run the test for results on a particular build.

## Discovery

| Feature | Android | iOS |
|---|---|---|
| Browse featured shows | [UnauthenticatedUserJourneyTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/journey/UnauthenticatedUserJourneyTest.kt) (carousel swipe) | [DiscoverTests](../ios/tvmaniacUITests/DiscoverTests.swift) (carousel position across swipes, rotation and relaunch)<br>[AppLaunchTests](../ios/tvmaniacUITests/AppLaunchTests.swift) (cold launch and each main tab) |
| Explore a collection | None | None |
| Browse Up Next or Start Watching | None | [DiscoverMoreNavigationTests](../ios/tvmaniacUITests/DiscoverMoreNavigationTests.swift) (both lists and an Up Next refresh error) |
| Search by title | [SearchFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/search/SearchFlowTest.kt) (submit, recent searches and a search error)<br>[SimklSearchJourneyTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/journey/SimklSearchJourneyTest.kt) (through Simkl) | [SearchTests](../ios/tvmaniacUITests/SearchTests.swift) (a query shows its saved result) |
| Browse a genre | [SearchFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/search/SearchFlowTest.kt) | None |
| Find cast, streaming providers and similar shows | [ShowDetailsFeaturesFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/showdetails/ShowDetailsFeaturesFlowTest.kt) (crew tab, See all and its search, the person sheet from a cast card and from See all, an other show from the person sheet)<br>[UnauthenticatedUserJourneyTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/journey/UnauthenticatedUserJourneyTest.kt) (open and close the person sheet) | [ShowDetailsTests](../ios/tvmaniacUITests/ShowDetailsTests.swift) (crew tab, See all and its search, the person sheet from a cast card, a cast row, a crew row and both tabs of See all, its role, birth line and biography, an other show from the person sheet) |
| Watch trailers | None | None |
| Explore a season | [DiscoverToSeasonDetailsFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/discover/DiscoverToSeasonDetailsFlowTest.kt) | [ShowDetailsTests](../ios/tvmaniacUITests/ShowDetailsTests.swift) (seasons are listed, the person sheet from a cast card) |
| Read about an episode | [EpisodeDetailsFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/episodedetails/EpisodeDetailsFlowTest.kt) (swipe, an episode of another season through Go to episode, watch history, a guest star, the season and back) | [EpisodeDetailsTests](../ios/tvmaniacUITests/EpisodeDetailsTests.swift) (swipes of one episode each, the left edge swipe, a rotation, a guest star's person sheet, and watches added and removed, with Change date for one watch only; and Go to episode: an episode of another season, its close button and a swipe down, and a grid that starts at the current episode) |

## Tracking and progress

| Feature | Android | iOS |
|---|---|---|
| Track a show | [DiscoverToShowDetailsFollowFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/discover/DiscoverToShowDetailsFollowFlowTest.kt) (tracking persists in followed shows)<br>[ShowDetailsFeaturesFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/showdetails/ShowDetailsFeaturesFlowTest.kt)<br>[UnauthenticatedUserJourneyTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/journey/UnauthenticatedUserJourneyTest.kt) (Up Next shows the first episode of a tracked show) | None |
| Stop tracking a show | [StopTrackingFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/showdetails/StopTrackingFlowTest.kt) | None |
| Organize My Shows | [MyShowsFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/myshows/MyShowsFlowTest.kt) (filter, layouts, Premium locks and sort)<br>[ContinueWatchingRefreshFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/myshows/ContinueWatchingRefreshFlowTest.kt) (pull to refresh with Trakt) | [MyShowsTests](../ios/tvmaniacUITests/MyShowsTests.swift) (switch pages, sort options and a free layout) |
| Start a planned show | [StartWatchingFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/myshows/StartWatchingFlowTest.kt)<br>[SimklStartWatchingJourneyTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/journey/SimklStartWatchingJourneyTest.kt) (a Simkl plan-to-watch title) | None |
| Advance an episode | [UpNextFlowTests](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/upnext/UpNextFlowTests.kt)<br>[AuthenticatedUserJourneyTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/journey/AuthenticatedUserJourneyTest.kt) (the green watched row, then the next episode) | [ProgressTests](../ios/tvmaniacUITests/ProgressTests.swift) (switch pages, the signed-out empty state, and the green watched row, which ignores a tap and a hold, then the next episode) |
| Sort Up Next | None | None |
| Open episode actions | [EpisodeSheetFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/sheet/EpisodeSheetFlowTest.kt) (from Discover Up Next)<br>[CalendarFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/calendar/CalendarFlowTest.kt) (from a Calendar card) | None |
| Open the episode menu | [EpisodeTrackingFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/episodetracking/EpisodeTrackingFlowTest.kt) (all six places, Mark up to here with its confirmation, and the date sheet on a held check button)<br>[AuthenticatedUserJourneyTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/journey/AuthenticatedUserJourneyTest.kt) (from Up Next) | [ProgressTests](../ios/tvmaniacUITests/ProgressTests.swift) (Mark season watched in Up Next, up to the count in its confirmation) |
| Mark earlier episodes watched | [SeasonFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/seasons/SeasonFlowTest.kt) (season confirmation dialog) | None |
| Unmark an episode or season | None | None |
| Record a watch date | [SeasonFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/seasons/SeasonFlowTest.kt) (from Season Details) | [UpNextWatchDateTests](../ios/tvmaniacUITests/UpNextWatchDateTests.swift) (from Up Next)<br>[EpisodeDetailsTests](../ios/tvmaniacUITests/EpisodeDetailsTests.swift) (a held check button on the episode screen opens the date sheet) |
| Mark a season or an entire show watched | [SeasonFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/seasons/SeasonFlowTest.kt)<br>[ShowDetailsMarkShowWatchedFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/showdetails/ShowDetailsMarkShowWatchedFlowTest.kt) (confirmation opens the date picker) | None |
| Rewatch a show | [ShowDetailsRewatchFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/showdetails/ShowDetailsRewatchFlowTest.kt) (shown or hidden by the multiple plays setting) | None |
| Rate a show, season or episode | [SeasonFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/seasons/SeasonFlowTest.kt) (season)<br>[ShowDetailsFeaturesFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/showdetails/ShowDetailsFeaturesFlowTest.kt) (show)<br>[EpisodeSheetFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/sheet/EpisodeSheetFlowTest.kt) (episode) | None |
| Catch up after going offline | [ReconnectSyncFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/reconnect/ReconnectSyncFlowTest.kt) (a watch reaches Trakt after reconnection)<br>[SettingsOfflineFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/settings/SettingsOfflineFlowTest.kt) (Settings stay open offline) | None |
| See upcoming air dates | [CalendarFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/calendar/CalendarFlowTest.kt) (sign-in prompt, week change, empty and error states)<br>[SimklCalendarJourneyTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/journey/SimklCalendarJourneyTest.kt) (a tracked show on the Simkl calendar) | None |

## Accounts and lists

| Feature | Android | iOS |
|---|---|---|
| Sign in to Trakt or Simkl | [AuthenticatedUserJourneyTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/journey/AuthenticatedUserJourneyTest.kt)<br>[UnauthenticatedUserJourneyTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/journey/UnauthenticatedUserJourneyTest.kt) (from Profile) | None |
| Sign out of an account | [SettingsFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/settings/SettingsFlowTest.kt) (logout confirmation)<br>[AuthenticatedUserJourneyTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/journey/AuthenticatedUserJourneyTest.kt) | None |
| Change sync provider | [SyncProviderSourceSwitchJourneyTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/journey/SyncProviderSourceSwitchJourneyTest.kt) (Trakt to Simkl) | None |
| See your watch totals | [SimklProfileJourneyTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/journey/SimklProfileJourneyTest.kt) (synced Simkl sections) | None |
| Browse your lists | [UserListFlowTests](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/userlists/UserListFlowTests.kt) (open a list from Profile) | None |
| Add a show to a list | [UserListFlowTests](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/userlists/UserListFlowTests.kt) (local and synced lists, rejected additions)<br>[ShowDetailsFeaturesFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/showdetails/ShowDetailsFeaturesFlowTest.kt) (Add To List opens) | None |
| Remove a show from a list | [UserListFlowTests](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/userlists/UserListFlowTests.kt) | None |
| Rename a list | [UserListFlowTests](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/userlists/UserListFlowTests.kt) | None |
| Delete a list | [UserListFlowTests](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/userlists/UserListFlowTests.kt) | None |
| Inspect watch history | None | [StatisticsNavigationTests](../ios/tvmaniacUITests/StatisticsNavigationTests.swift) (open and return to Profile) |

## Settings and system entry points

| Feature | Android | iOS |
|---|---|---|
| Change theme or image quality | [SettingsFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/settings/SettingsFlowTest.kt) (image quality is kept)<br>[UnauthenticatedUserJourneyTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/journey/UnauthenticatedUserJourneyTest.kt) (theme change) | [SettingsNavigationTests](../ios/tvmaniacUITests/SettingsNavigationTests.swift) (opens Appearance) |
| Customize layout and posters | [SettingsFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/settings/SettingsFlowTest.kt) (Layout page opens only) | None |
| Change tracking or trailer preferences | None | [SettingsNavigationTests](../ios/tvmaniacUITests/SettingsNavigationTests.swift) (Behavior page and Quick Rate) |
| Receive episode notifications | [UnauthenticatedUserJourneyTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/journey/UnauthenticatedUserJourneyTest.kt) (the permission prompt) | None |
| Change crash reporting or open the privacy policy | None | None |
| Find the app version and acknowledgements | None | [SettingsNavigationTests](../ios/tvmaniacUITests/SettingsNavigationTests.swift) (Info page) |
| Save a backup | None | None |
| Restore a backup | [SettingsFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/settings/SettingsFlowTest.kt) (import confirmation and the connected-account choice) | None |
| Schedule automatic backups | [SettingsFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/settings/SettingsFlowTest.kt) (schedule and file name are kept) | None |
| See progress on the home screen | [SettingsFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/settings/SettingsFlowTest.kt) (widget theme is kept) | None |
| Go through onboarding | [OnboardingFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/onboarding/OnboardingFlowTest.kt) (all pages, back, the permission request, sign-in, a signed-in user and the next launch) | None |
| Open the app from a link | [DeepLinkToShowDetailsFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/deeplink/DeepLinkToShowDetailsFlowTest.kt) (show link, unknown link)<br>[EpisodeDetailsFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/episodedetails/EpisodeDetailsFlowTest.kt) (episode link) | [EpisodeDetailsTests](../ios/tvmaniacUITests/EpisodeDetailsTests.swift) (show link, episode link) |
| Inspect gated features | [SettingsFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/settings/SettingsFlowTest.kt) (locked state follows the account type)<br>[MyShowsFlowTest](../app/src/sharedTest/kotlin/com/thomaskioko/tvmaniac/app/test/compose/flows/myshows/MyShowsFlowTest.kt) (locked layouts) | None |

For runner setup, see [Android integration testing](architecture/integration-testing.md), [Android journey tests](architecture/journey-tests.md) and [iOS testing](architecture/ios-testing.md).
