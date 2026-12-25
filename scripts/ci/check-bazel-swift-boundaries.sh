#!/usr/bin/env bash
# Swift-only targets must not gain a path to the Kotlin framework.
set -euo pipefail
isolated='//ios/Packages/CoreKit:CoreKit + //ios/Packages/WatchDateSelection:WatchDateSelectionUI + //ios/Packages/WatchDateSelection:WatchDateSelectionTests_lib + //ios/Packages/RatingSheet:RatingSheetUI + //ios/Packages/RatingSheet:RatingSheetTests_lib + //ios/Packages/EpisodeDetail:EpisodeDetailUI + //ios/Packages/EpisodeDetail:EpisodeDetailTests_lib + //ios/Packages/Settings:SettingsUI + //ios/Packages/Settings:SettingsTests_lib + //ios/Packages/SeasonDetails:SeasonDetailsUI + //ios/Packages/SeasonDetails:SeasonDetailsTests_lib + //ios/Packages/Calendar:CalendarUI + //ios/Packages/Calendar:CalendarTests_lib + //ios/Packages/Lists:ListsUI + //ios/Packages/Lists:ListsTests_lib + //ios/Packages/Trailers:TrailersUI + //ios/Packages/Trailers:TrailersTests_lib + //ios/Packages/MoreShows:MoreShowsUI + //ios/Packages/MoreShows:MoreShowsTests_lib + //ios/Packages/ShowList:ShowListUI + //ios/Packages/ShowList:ShowListTests_lib + //ios/Packages/Search:SearchUI + //ios/Packages/Search:SearchTests_lib + //ios/Packages/Progress:Progress + //ios/Packages/Progress:ProgressTests_lib + //ios/Packages/Profile:ProfileUI + //ios/Packages/Profile:ProfileTests_lib + //ios/Packages/ShowDetails:ShowDetailsUI + //ios/Packages/ShowDetails:ShowDetailsTests_lib + //ios/Packages/MyShows:MyShowsUI + //ios/Packages/MyShows:MyShowsTests_lib + //ios/Packages/Discover:DiscoverUI + //ios/Packages/Discover:DiscoverTests_lib'
paths=$(bazel query --noshow_progress "somepath(($isolated), //ios:TvManiac)" --output=label)
if [[ -n "$paths" ]]; then
    printf 'Swift-only targets must not depend on TvManiac:\n%s\n' "$paths" >&2
    exit 1
fi
