# `:app`

## Module dependency graph

<!--region graph-->
```mermaid
graph TB
  :android-designsystem[android-designsystem]:::android-library
  :app[app]:::application
  :design-tokens[design-tokens]:::android-library
  subgraph :api:simkl
    direction TB
    :api:simkl:api[api]:::multiplatform
    :api:simkl:implementation[implementation]:::multiplatform
  end
  subgraph :api:tmdb
    direction TB
    :api:tmdb:api[api]:::multiplatform
    :api:tmdb:implementation[implementation]:::multiplatform
  end
  subgraph :api:trakt
    direction TB
    :api:trakt:api[api]:::multiplatform
    :api:trakt:implementation[implementation]:::multiplatform
  end
  subgraph :core
    direction TB
    :core:base[base]:::multiplatform
    :core:paging[paging]:::multiplatform
    :core:test-tags[test-tags]:::multiplatform
    :core:view[view]:::multiplatform
  end
  subgraph :core:appconfig
    direction TB
    :core:appconfig:api[api]:::multiplatform
    :core:appconfig:implementation[implementation]:::multiplatform
  end
  subgraph :core:connectivity
    direction TB
    :core:connectivity:api[api]:::multiplatform
    :core:connectivity:implementation[implementation]:::multiplatform
  end
  subgraph :core:deeplink
    direction TB
    :core:deeplink:api[api]:::multiplatform
    :core:deeplink:implementation[implementation]:::multiplatform
  end
  subgraph :core:feature-flags
    direction TB
    :core:feature-flags:api[api]:::multiplatform
    :core:feature-flags:implementation[implementation]:::multiplatform
  end
  subgraph :core:files
    direction TB
    :core:files:api[api]:::multiplatform
  end
  subgraph :core:imageloading
    direction TB
    :core:imageloading:api[api]:::multiplatform
    :core:imageloading:implementation[implementation]:::android-library
  end
  subgraph :core:launch-arguments
    direction TB
    :core:launch-arguments:api[api]:::multiplatform
    :core:launch-arguments:implementation[implementation]:::multiplatform
  end
  subgraph :core:locale
    direction TB
    :core:locale:api[api]:::multiplatform
    :core:locale:implementation[implementation]:::multiplatform
  end
  subgraph :core:logger
    direction TB
    :core:logger:api[api]:::multiplatform
    :core:logger:implementation[implementation]:::multiplatform
  end
  subgraph :core:network-util
    direction TB
    :core:network-util:api[api]:::multiplatform
    :core:network-util:implementation[implementation]:::multiplatform
  end
  subgraph :core:notifications
    direction TB
    :core:notifications:api[api]:::multiplatform
    :core:notifications:implementation[implementation]:::multiplatform
  end
  subgraph :core:syncstate
    direction TB
    :core:syncstate:api[api]:::multiplatform
    :core:syncstate:implementation[implementation]:::multiplatform
  end
  subgraph :core:tasks
    direction TB
    :core:tasks:api[api]:::multiplatform
    :core:tasks:implementation[implementation]:::multiplatform
  end
  subgraph :core:theme
    direction TB
    :core:theme:api[api]:::multiplatform
  end
  subgraph :core:util
    direction TB
    :core:util:api[api]:::multiplatform
    :core:util:implementation[implementation]:::multiplatform
  end
  subgraph :data:account-manager
    direction TB
    :data:account-manager:api[api]:::multiplatform
    :data:account-manager:implementation[implementation]:::multiplatform
  end
  subgraph :data:backup
    direction TB
    :data:backup:api[api]:::multiplatform
    :data:backup:implementation[implementation]:::multiplatform
  end
  subgraph :data:calendar
    direction TB
    :data:calendar:api[api]:::multiplatform
    :data:calendar:implementation[implementation]:::multiplatform
  end
  subgraph :data:cast
    direction TB
    :data:cast:api[api]:::multiplatform
    :data:cast:implementation[implementation]:::multiplatform
  end
  subgraph :data:continue-watching
    direction TB
    :data:continue-watching:api[api]:::multiplatform
    :data:continue-watching:implementation[implementation]:::multiplatform
  end
  subgraph :data:database
    direction TB
    :data:database:sqldelight[sqldelight]:::multiplatform
  end
  subgraph :data:datastore
    direction TB
    :data:datastore:api[api]:::multiplatform
    :data:datastore:implementation[implementation]:::multiplatform
  end
  subgraph :data:episode
    direction TB
    :data:episode:api[api]:::multiplatform
    :data:episode:implementation[implementation]:::multiplatform
  end
  subgraph :data:favorites
    direction TB
    :data:favorites:api[api]:::multiplatform
    :data:favorites:implementation[implementation]:::multiplatform
  end
  subgraph :data:featuredshows
    direction TB
    :data:featuredshows:api[api]:::multiplatform
    :data:featuredshows:implementation[implementation]:::multiplatform
  end
  subgraph :data:followedshows
    direction TB
    :data:followedshows:api[api]:::multiplatform
    :data:followedshows:implementation[implementation]:::multiplatform
  end
  subgraph :data:genre
    direction TB
    :data:genre:api[api]:::multiplatform
    :data:genre:implementation[implementation]:::multiplatform
  end
  subgraph :data:library
    direction TB
    :data:library:api[api]:::multiplatform
    :data:library:implementation[implementation]:::multiplatform
  end
  subgraph :data:lists
    direction TB
    :data:lists:api[api]:::multiplatform
    :data:lists:implementation[implementation]:::multiplatform
  end
  subgraph :data:logout
    direction TB
    :data:logout:api[api]:::multiplatform
    :data:logout:implementation[implementation]:::multiplatform
  end
  subgraph :data:oauth
    direction TB
    :data:oauth:api[api]:::multiplatform
    :data:oauth:implementation[implementation]:::multiplatform
  end
  subgraph :data:people
    direction TB
    :data:people:api[api]:::multiplatform
    :data:people:implementation[implementation]:::multiplatform
  end
  subgraph :data:popularshows
    direction TB
    :data:popularshows:api[api]:::multiplatform
    :data:popularshows:implementation[implementation]:::multiplatform
  end
  subgraph :data:ratings
    direction TB
    :data:ratings:api[api]:::multiplatform
    :data:ratings:implementation[implementation]:::multiplatform
  end
  subgraph :data:recommendedshows
    direction TB
    :data:recommendedshows:api[api]:::multiplatform
    :data:recommendedshows:implementation[implementation]:::multiplatform
  end
  subgraph :data:request-manager
    direction TB
    :data:request-manager:api[api]:::multiplatform
    :data:request-manager:implementation[implementation]:::multiplatform
  end
  subgraph :data:rewatch
    direction TB
    :data:rewatch:api[api]:::multiplatform
    :data:rewatch:implementation[implementation]:::multiplatform
  end
  subgraph :data:search
    direction TB
    :data:search:api[api]:::multiplatform
    :data:search:implementation[implementation]:::multiplatform
  end
  subgraph :data:seasondetails
    direction TB
    :data:seasondetails:api[api]:::multiplatform
    :data:seasondetails:implementation[implementation]:::multiplatform
  end
  subgraph :data:seasons
    direction TB
    :data:seasons:api[api]:::multiplatform
    :data:seasons:implementation[implementation]:::multiplatform
  end
  subgraph :data:show-model
    direction TB
    :data:show-model:api[api]:::multiplatform
  end
  subgraph :data:showdetails
    direction TB
    :data:showdetails:api[api]:::multiplatform
    :data:showdetails:implementation[implementation]:::multiplatform
  end
  subgraph :data:shows
    direction TB
    :data:shows:api[api]:::multiplatform
    :data:shows:implementation[implementation]:::multiplatform
  end
  subgraph :data:similar
    direction TB
    :data:similar:api[api]:::multiplatform
    :data:similar:implementation[implementation]:::multiplatform
  end
  subgraph :data:simklauth
    direction TB
    :data:simklauth:implementation[implementation]:::multiplatform
  end
  subgraph :data:start-watching
    direction TB
    :data:start-watching:api[api]:::multiplatform
    :data:start-watching:implementation[implementation]:::multiplatform
  end
  subgraph :data:subscription
    direction TB
    :data:subscription:api[api]:::multiplatform
    :data:subscription:implementation[implementation]:::multiplatform
  end
  subgraph :data:sync-activity
    direction TB
    :data:sync-activity:api[api]:::multiplatform
    :data:sync-activity:implementation[implementation]:::multiplatform
  end
  subgraph :data:topratedshows
    direction TB
    :data:topratedshows:api[api]:::multiplatform
    :data:topratedshows:implementation[implementation]:::multiplatform
  end
  subgraph :data:trailers
    direction TB
    :data:trailers:api[api]:::multiplatform
    :data:trailers:implementation[implementation]:::multiplatform
  end
  subgraph :data:traktauth
    direction TB
    :data:traktauth:implementation[implementation]:::multiplatform
  end
  subgraph :data:trendingshows
    direction TB
    :data:trendingshows:api[api]:::multiplatform
    :data:trendingshows:implementation[implementation]:::multiplatform
  end
  subgraph :data:upcomingshows
    direction TB
    :data:upcomingshows:api[api]:::multiplatform
    :data:upcomingshows:implementation[implementation]:::multiplatform
  end
  subgraph :data:upnext
    direction TB
    :data:upnext:api[api]:::multiplatform
    :data:upnext:implementation[implementation]:::multiplatform
  end
  subgraph :data:user
    direction TB
    :data:user:api[api]:::multiplatform
    :data:user:implementation[implementation]:::multiplatform
  end
  subgraph :data:watch-status
    direction TB
    :data:watch-status:api[api]:::multiplatform
    :data:watch-status:implementation[implementation]:::multiplatform
  end
  subgraph :data:watchlist-prefs
    direction TB
    :data:watchlist-prefs:api[api]:::multiplatform
    :data:watchlist-prefs:implementation[implementation]:::multiplatform
  end
  subgraph :data:watchproviders
    direction TB
    :data:watchproviders:api[api]:::multiplatform
    :data:watchproviders:implementation[implementation]:::multiplatform
  end
  subgraph :domain
    direction TB
    :domain:account-switcher[account-switcher]:::multiplatform
    :domain:backup[backup]:::multiplatform
    :domain:calendar[calendar]:::multiplatform
    :domain:continue-watching[continue-watching]:::multiplatform
    :domain:discover[discover]:::multiplatform
    :domain:episode[episode]:::multiplatform
    :domain:favorites[favorites]:::multiplatform
    :domain:feature-flags[feature-flags]:::multiplatform
    :domain:followedshows[followedshows]:::multiplatform
    :domain:genre[genre]:::multiplatform
    :domain:library[library]:::multiplatform
    :domain:lists[lists]:::multiplatform
    :domain:logout[logout]:::multiplatform
    :domain:notifications[notifications]:::multiplatform
    :domain:people[people]:::multiplatform
    :domain:ratings[ratings]:::multiplatform
    :domain:recently-watched[recently-watched]:::multiplatform
    :domain:rewatch[rewatch]:::multiplatform
    :domain:seasondetails[seasondetails]:::multiplatform
    :domain:settings[settings]:::multiplatform
    :domain:showdetails[showdetails]:::multiplatform
    :domain:similarshows[similarshows]:::multiplatform
    :domain:start-watching[start-watching]:::multiplatform
    :domain:statistics[statistics]:::multiplatform
    :domain:sync-activity[sync-activity]:::multiplatform
    :domain:telemetry[telemetry]:::multiplatform
    :domain:upcoming-episodes[upcoming-episodes]:::multiplatform
    :domain:user[user]:::multiplatform
    :domain:whats-new[whats-new]:::multiplatform
    :domain:widget[widget]:::multiplatform
  end
  subgraph :features:calendar
    direction TB
    :features:calendar:presenter[presenter]:::multiplatform
    :features:calendar:ui[ui]:::android-library
  end
  subgraph :features:cast-list
    direction TB
    :features:cast-list:nav[nav]:::multiplatform
    :features:cast-list:presenter[presenter]:::multiplatform
    :features:cast-list:ui[ui]:::android-library
  end
  subgraph :features:change-log
    direction TB
    :features:change-log:nav[nav]:::multiplatform
    :features:change-log:presenter[presenter]:::multiplatform
    :features:change-log:ui[ui]:::android-library
  end
  subgraph :features:continue-watching
    direction TB
    :features:continue-watching:presenter[presenter]:::multiplatform
    :features:continue-watching:ui[ui]:::android-library
  end
  subgraph :features:debug
    direction TB
    :features:debug:nav[nav]:::multiplatform
    :features:debug:presenter[presenter]:::multiplatform
    :features:debug:ui[ui]:::android-library
  end
  subgraph :features:discover
    direction TB
    :features:discover:nav[nav]:::multiplatform
    :features:discover:presenter[presenter]:::multiplatform
    :features:discover:ui[ui]:::android-library
  end
  subgraph :features:episode-details
    direction TB
    :features:episode-details:nav[nav]:::multiplatform
    :features:episode-details:presenter[presenter]:::multiplatform
    :features:episode-details:ui[ui]:::android-library
  end
  subgraph :features:episode-sheet
    direction TB
    :features:episode-sheet:nav[nav]:::multiplatform
    :features:episode-sheet:presenter[presenter]:::multiplatform
    :features:episode-sheet:ui[ui]:::android-library
  end
  subgraph :features:episode-tracking
    direction TB
    :features:episode-tracking:nav[nav]:::multiplatform
    :features:episode-tracking:presenter[presenter]:::multiplatform
    :features:episode-tracking:ui[ui]:::android-library
  end
  subgraph :features:feature-flags
    direction TB
    :features:feature-flags:nav[nav]:::multiplatform
    :features:feature-flags:presenter[presenter]:::multiplatform
    :features:feature-flags:ui[ui]:::android-library
  end
  subgraph :features:genre-shows
    direction TB
    :features:genre-shows:nav[nav]:::multiplatform
    :features:genre-shows:presenter[presenter]:::multiplatform
    :features:genre-shows:ui[ui]:::android-library
  end
  subgraph :features:home
    direction TB
    :features:home:nav[nav]:::multiplatform
    :features:home:presenter[presenter]:::multiplatform
    :features:home:ui[ui]:::android-library
  end
  subgraph :features:lists
    direction TB
    :features:lists:nav[nav]:::multiplatform
    :features:lists:presenter[presenter]:::multiplatform
    :features:lists:ui[ui]:::android-library
  end
  subgraph :features:more-shows
    direction TB
    :features:more-shows:nav[nav]:::multiplatform
    :features:more-shows:presenter[presenter]:::multiplatform
    :features:more-shows:ui[ui]:::android-library
  end
  subgraph :features:my-shows
    direction TB
    :features:my-shows:nav[nav]:::multiplatform
    :features:my-shows:presenter[presenter]:::multiplatform
    :features:my-shows:ui[ui]:::android-library
  end
  subgraph :features:onboarding
    direction TB
    :features:onboarding:nav[nav]:::multiplatform
    :features:onboarding:presenter[presenter]:::multiplatform
    :features:onboarding:ui[ui]:::android-library
  end
  subgraph :features:person-sheet
    direction TB
    :features:person-sheet:nav[nav]:::multiplatform
    :features:person-sheet:presenter[presenter]:::multiplatform
    :features:person-sheet:ui[ui]:::android-library
  end
  subgraph :features:profile
    direction TB
    :features:profile:nav[nav]:::multiplatform
    :features:profile:presenter[presenter]:::multiplatform
    :features:profile:ui[ui]:::android-library
  end
  subgraph :features:progress
    direction TB
    :features:progress:nav[nav]:::multiplatform
    :features:progress:presenter[presenter]:::multiplatform
    :features:progress:ui[ui]:::android-library
  end
  subgraph :features:rating-sheet
    direction TB
    :features:rating-sheet:nav[nav]:::multiplatform
    :features:rating-sheet:presenter[presenter]:::multiplatform
    :features:rating-sheet:ui[ui]:::android-library
  end
  subgraph :features:root
    direction TB
    :features:root:nav[nav]:::multiplatform
    :features:root:presenter[presenter]:::multiplatform
    :features:root:ui[ui]:::android-library
  end
  subgraph :features:search
    direction TB
    :features:search:nav[nav]:::multiplatform
    :features:search:presenter[presenter]:::multiplatform
    :features:search:ui[ui]:::android-library
  end
  subgraph :features:season-details
    direction TB
    :features:season-details:nav[nav]:::multiplatform
    :features:season-details:presenter[presenter]:::multiplatform
    :features:season-details:ui[ui]:::android-library
  end
  subgraph :features:section-browse
    direction TB
    :features:section-browse:nav[nav]:::multiplatform
    :features:section-browse:presenter[presenter]:::multiplatform
    :features:section-browse:ui[ui]:::android-library
  end
  subgraph :features:settings
    direction TB
    :features:settings:nav[nav]:::multiplatform
    :features:settings:presenter[presenter]:::multiplatform
    :features:settings:ui[ui]:::android-library
  end
  subgraph :features:show-details
    direction TB
    :features:show-details:nav[nav]:::multiplatform
    :features:show-details:presenter[presenter]:::multiplatform
    :features:show-details:ui[ui]:::android-library
  end
  subgraph :features:show-list
    direction TB
    :features:show-list:nav[nav]:::multiplatform
    :features:show-list:presenter[presenter]:::multiplatform
    :features:show-list:ui[ui]:::android-library
  end
  subgraph :features:start-watching
    direction TB
    :features:start-watching:presenter[presenter]:::multiplatform
    :features:start-watching:ui[ui]:::android-library
  end
  subgraph :features:statistics
    direction TB
    :features:statistics:nav[nav]:::multiplatform
    :features:statistics:presenter[presenter]:::multiplatform
    :features:statistics:ui[ui]:::android-library
  end
  subgraph :features:trailers
    direction TB
    :features:trailers:nav[nav]:::multiplatform
    :features:trailers:presenter[presenter]:::multiplatform
    :features:trailers:ui[ui]:::android-library
  end
  subgraph :features:upcoming
    direction TB
    :features:upcoming:presenter[presenter]:::multiplatform
    :features:upcoming:ui[ui]:::android-library
  end
  subgraph :features:upnext
    direction TB
    :features:upnext:presenter[presenter]:::multiplatform
    :features:upnext:ui[ui]:::android-library
  end
  subgraph :features:watchdate-selection
    direction TB
    :features:watchdate-selection:nav[nav]:::multiplatform
    :features:watchdate-selection:presenter[presenter]:::multiplatform
    :features:watchdate-selection:ui[ui]:::android-library
  end
  subgraph :features:whats-new
    direction TB
    :features:whats-new:nav[nav]:::multiplatform
    :features:whats-new:presenter[presenter]:::multiplatform
    :features:whats-new:ui[ui]:::android-library
  end
  subgraph :features:widget
    direction TB
    :features:widget:implementation[implementation]:::android-library
  end
  subgraph :i18n
    direction TB
    :i18n:api[api]:::multiplatform
    :i18n:generator[generator]:::multiplatform
    :i18n:implementation[implementation]:::multiplatform
  end
  subgraph :navigation
    direction TB
    :navigation:api[api]:::multiplatform
    :navigation:implementation[implementation]:::multiplatform
    :navigation:ui[ui]:::android-library
  end

  :android-designsystem -.-> :core:test-tags
  :android-designsystem --> :core:theme:api
  :android-designsystem -.-> :design-tokens
  :android-designsystem -.-> :i18n:generator
  :api:simkl:api --> :core:network-util:api
  :api:simkl:implementation --> :api:simkl:api
  :api:simkl:implementation --> :core:appconfig:api
  :api:simkl:implementation -.-> :core:base
  :api:simkl:implementation --> :core:connectivity:api
  :api:simkl:implementation --> :core:logger:api
  :api:simkl:implementation --> :core:network-util:api
  :api:simkl:implementation --> :data:account-manager:api
  :api:simkl:implementation --> :data:calendar:api
  :api:simkl:implementation --> :data:episode:api
  :api:simkl:implementation --> :data:followedshows:api
  :api:simkl:implementation --> :data:library:api
  :api:simkl:implementation --> :data:oauth:api
  :api:simkl:implementation --> :data:ratings:api
  :api:simkl:implementation --> :data:rewatch:api
  :api:simkl:implementation --> :data:search:api
  :api:simkl:implementation --> :data:start-watching:api
  :api:simkl:implementation --> :data:sync-activity:api
  :api:simkl:implementation --> :data:user:api
  :api:tmdb:api --> :core:network-util:api
  :api:tmdb:implementation --> :api:tmdb:api
  :api:tmdb:implementation --> :core:appconfig:api
  :api:tmdb:implementation -.-> :core:base
  :api:tmdb:implementation --> :core:connectivity:api
  :api:tmdb:implementation --> :core:logger:api
  :api:tmdb:implementation --> :core:network-util:api
  :api:trakt:api --> :core:network-util:api
  :api:trakt:implementation --> :api:trakt:api
  :api:trakt:implementation --> :core:appconfig:api
  :api:trakt:implementation -.-> :core:base
  :api:trakt:implementation --> :core:connectivity:api
  :api:trakt:implementation --> :core:logger:api
  :api:trakt:implementation --> :core:network-util:api
  :api:trakt:implementation --> :data:account-manager:api
  :api:trakt:implementation --> :data:calendar:api
  :api:trakt:implementation --> :data:episode:api
  :api:trakt:implementation --> :data:followedshows:api
  :api:trakt:implementation --> :data:library:api
  :api:trakt:implementation --> :data:oauth:api
  :api:trakt:implementation --> :data:ratings:api
  :api:trakt:implementation --> :data:rewatch:api
  :api:trakt:implementation --> :data:search:api
  :api:trakt:implementation --> :data:start-watching:api
  :api:trakt:implementation --> :data:sync-activity:api
  :api:trakt:implementation --> :data:user:api
  :app -.-> :android-designsystem
  :app -.-> :api:simkl:implementation
  :app -.-> :api:tmdb:implementation
  :app -.-> :api:trakt:implementation
  :app -.-> :core:appconfig:api
  :app -.-> :core:appconfig:implementation
  :app -.-> :core:base
  :app -.-> :core:connectivity:implementation
  :app -.-> :core:deeplink:api
  :app -.-> :core:deeplink:implementation
  :app -.-> :core:feature-flags:api
  :app -.-> :core:feature-flags:implementation
  :app -.-> :core:imageloading:implementation
  :app -.-> :core:launch-arguments:api
  :app -.-> :core:launch-arguments:implementation
  :app -.-> :core:locale:implementation
  :app -.-> :core:logger:api
  :app -.-> :core:logger:implementation
  :app -.-> :core:network-util:implementation
  :app -.-> :core:notifications:api
  :app -.-> :core:notifications:implementation
  :app -.-> :core:syncstate:api
  :app -.-> :core:syncstate:implementation
  :app -.-> :core:tasks:api
  :app -.-> :core:tasks:implementation
  :app -.-> :core:theme:api
  :app -.-> :core:util:api
  :app -.-> :core:util:implementation
  :app -.-> :core:view
  :app -.-> :data:account-manager:api
  :app -.-> :data:account-manager:implementation
  :app -.-> :data:backup:api
  :app -.-> :data:backup:implementation
  :app -.-> :data:calendar:api
  :app -.-> :data:calendar:implementation
  :app -.-> :data:cast:api
  :app -.-> :data:cast:implementation
  :app -.-> :data:continue-watching:implementation
  :app -.-> :data:database:sqldelight
  :app -.-> :data:datastore:api
  :app -.-> :data:datastore:implementation
  :app -.-> :data:episode:api
  :app -.-> :data:episode:implementation
  :app -.-> :data:favorites:api
  :app -.-> :data:favorites:implementation
  :app -.-> :data:featuredshows:api
  :app -.-> :data:featuredshows:implementation
  :app -.-> :data:followedshows:api
  :app -.-> :data:followedshows:implementation
  :app -.-> :data:genre:api
  :app -.-> :data:genre:implementation
  :app -.-> :data:library:api
  :app -.-> :data:library:implementation
  :app -.-> :data:lists:api
  :app -.-> :data:lists:implementation
  :app -.-> :data:logout:api
  :app -.-> :data:logout:implementation
  :app -.-> :data:oauth:implementation
  :app -.-> :data:people:implementation
  :app -.-> :data:popularshows:api
  :app -.-> :data:popularshows:implementation
  :app -.-> :data:ratings:api
  :app -.-> :data:ratings:implementation
  :app -.-> :data:recommendedshows:implementation
  :app -.-> :data:request-manager:implementation
  :app -.-> :data:rewatch:api
  :app -.-> :data:rewatch:implementation
  :app -.-> :data:search:api
  :app -.-> :data:search:implementation
  :app -.-> :data:seasondetails:api
  :app -.-> :data:seasondetails:implementation
  :app -.-> :data:seasons:implementation
  :app -.-> :data:showdetails:api
  :app -.-> :data:showdetails:implementation
  :app -.-> :data:shows:implementation
  :app -.-> :data:similar:implementation
  :app -.-> :data:simklauth:implementation
  :app -.-> :data:start-watching:api
  :app -.-> :data:start-watching:implementation
  :app -.-> :data:subscription:api
  :app -.-> :data:subscription:implementation
  :app -.-> :data:sync-activity:api
  :app -.-> :data:sync-activity:implementation
  :app -.-> :data:topratedshows:api
  :app -.-> :data:topratedshows:implementation
  :app -.-> :data:trailers:api
  :app -.-> :data:trailers:implementation
  :app -.-> :data:traktauth:implementation
  :app -.-> :data:trendingshows:api
  :app -.-> :data:trendingshows:implementation
  :app -.-> :data:upcomingshows:api
  :app -.-> :data:upcomingshows:implementation
  :app -.-> :data:upnext:api
  :app -.-> :data:upnext:implementation
  :app -.-> :data:user:api
  :app -.-> :data:user:implementation
  :app -.-> :data:watch-status:api
  :app -.-> :data:watch-status:implementation
  :app -.-> :data:watchlist-prefs:api
  :app -.-> :data:watchlist-prefs:implementation
  :app -.-> :data:watchproviders:implementation
  :app -.-> :domain:account-switcher
  :app -.-> :domain:backup
  :app -.-> :domain:calendar
  :app -.-> :domain:continue-watching
  :app -.-> :domain:discover
  :app -.-> :domain:episode
  :app -.-> :domain:favorites
  :app -.-> :domain:feature-flags
  :app -.-> :domain:followedshows
  :app -.-> :domain:genre
  :app -.-> :domain:library
  :app -.-> :domain:lists
  :app -.-> :domain:logout
  :app -.-> :domain:notifications
  :app -.-> :domain:people
  :app -.-> :domain:ratings
  :app -.-> :domain:recently-watched
  :app -.-> :domain:rewatch
  :app -.-> :domain:seasondetails
  :app -.-> :domain:settings
  :app -.-> :domain:showdetails
  :app -.-> :domain:similarshows
  :app -.-> :domain:start-watching
  :app -.-> :domain:statistics
  :app -.-> :domain:sync-activity
  :app -.-> :domain:telemetry
  :app -.-> :domain:upcoming-episodes
  :app -.-> :domain:user
  :app -.-> :domain:whats-new
  :app -.-> :domain:widget
  :app -.-> :features:calendar:presenter
  :app -.-> :features:calendar:ui
  :app -.-> :features:cast-list:nav
  :app -.-> :features:cast-list:presenter
  :app -.-> :features:cast-list:ui
  :app -.-> :features:change-log:nav
  :app -.-> :features:change-log:presenter
  :app -.-> :features:change-log:ui
  :app -.-> :features:continue-watching:presenter
  :app -.-> :features:continue-watching:ui
  :app -.-> :features:debug:nav
  :app -.-> :features:debug:presenter
  :app -.-> :features:debug:ui
  :app -.-> :features:discover:nav
  :app -.-> :features:discover:presenter
  :app -.-> :features:discover:ui
  :app -.-> :features:episode-details:nav
  :app -.-> :features:episode-details:presenter
  :app -.-> :features:episode-details:ui
  :app -.-> :features:episode-sheet:nav
  :app -.-> :features:episode-sheet:presenter
  :app -.-> :features:episode-sheet:ui
  :app -.-> :features:episode-tracking:nav
  :app -.-> :features:episode-tracking:presenter
  :app -.-> :features:episode-tracking:ui
  :app -.-> :features:feature-flags:nav
  :app -.-> :features:feature-flags:presenter
  :app -.-> :features:feature-flags:ui
  :app -.-> :features:genre-shows:nav
  :app -.-> :features:genre-shows:presenter
  :app -.-> :features:genre-shows:ui
  :app -.-> :features:home:nav
  :app -.-> :features:home:presenter
  :app -.-> :features:home:ui
  :app -.-> :features:lists:nav
  :app -.-> :features:lists:presenter
  :app -.-> :features:lists:ui
  :app -.-> :features:more-shows:nav
  :app -.-> :features:more-shows:presenter
  :app -.-> :features:more-shows:ui
  :app -.-> :features:my-shows:nav
  :app -.-> :features:my-shows:presenter
  :app -.-> :features:my-shows:ui
  :app -.-> :features:onboarding:nav
  :app -.-> :features:onboarding:presenter
  :app -.-> :features:onboarding:ui
  :app -.-> :features:person-sheet:nav
  :app -.-> :features:person-sheet:presenter
  :app -.-> :features:person-sheet:ui
  :app -.-> :features:profile:nav
  :app -.-> :features:profile:presenter
  :app -.-> :features:profile:ui
  :app -.-> :features:progress:nav
  :app -.-> :features:progress:presenter
  :app -.-> :features:progress:ui
  :app -.-> :features:rating-sheet:nav
  :app -.-> :features:rating-sheet:presenter
  :app -.-> :features:rating-sheet:ui
  :app -.-> :features:root:nav
  :app -.-> :features:root:presenter
  :app -.-> :features:root:ui
  :app -.-> :features:search:nav
  :app -.-> :features:search:presenter
  :app -.-> :features:search:ui
  :app -.-> :features:season-details:nav
  :app -.-> :features:season-details:presenter
  :app -.-> :features:season-details:ui
  :app -.-> :features:section-browse:nav
  :app -.-> :features:section-browse:presenter
  :app -.-> :features:section-browse:ui
  :app -.-> :features:settings:nav
  :app -.-> :features:settings:presenter
  :app -.-> :features:settings:ui
  :app -.-> :features:show-details:nav
  :app -.-> :features:show-details:presenter
  :app -.-> :features:show-details:ui
  :app -.-> :features:show-list:nav
  :app -.-> :features:show-list:presenter
  :app -.-> :features:show-list:ui
  :app -.-> :features:start-watching:presenter
  :app -.-> :features:start-watching:ui
  :app -.-> :features:statistics:nav
  :app -.-> :features:statistics:presenter
  :app -.-> :features:statistics:ui
  :app -.-> :features:trailers:nav
  :app -.-> :features:trailers:presenter
  :app -.-> :features:trailers:ui
  :app -.-> :features:upcoming:presenter
  :app -.-> :features:upcoming:ui
  :app -.-> :features:upnext:presenter
  :app -.-> :features:upnext:ui
  :app -.-> :features:watchdate-selection:nav
  :app -.-> :features:watchdate-selection:presenter
  :app -.-> :features:watchdate-selection:ui
  :app -.-> :features:whats-new:nav
  :app -.-> :features:whats-new:presenter
  :app -.-> :features:whats-new:ui
  :app -.-> :features:widget:implementation
  :app -.-> :i18n:api
  :app -.-> :i18n:generator
  :app -.-> :i18n:implementation
  :app -.-> :navigation:api
  :app -.-> :navigation:implementation
  :app -.-> :navigation:ui
  :core:appconfig:implementation --> :api:tmdb:api
  :core:appconfig:implementation --> :api:trakt:api
  :core:appconfig:implementation --> :core:appconfig:api
  :core:appconfig:implementation -.-> :core:base
  :core:base --> :core:logger:api
  :core:base --> :core:view
  :core:connectivity:implementation -.-> :core:base
  :core:connectivity:implementation --> :core:connectivity:api
  :core:deeplink:implementation --> :core:deeplink:api
  :core:feature-flags:implementation --> :core:appconfig:api
  :core:feature-flags:implementation --> :core:base
  :core:feature-flags:implementation --> :core:feature-flags:api
  :core:feature-flags:implementation --> :core:logger:api
  :core:imageloading:api --> :core:theme:api
  :core:imageloading:implementation --> :core:base
  :core:imageloading:implementation --> :core:imageloading:api
  :core:imageloading:implementation --> :core:theme:api
  :core:launch-arguments:implementation --> :core:appconfig:api
  :core:launch-arguments:implementation --> :core:base
  :core:launch-arguments:implementation --> :core:feature-flags:api
  :core:launch-arguments:implementation --> :core:launch-arguments:api
  :core:launch-arguments:implementation --> :core:logger:api
  :core:locale:implementation -.-> :core:base
  :core:locale:implementation --> :core:locale:api
  :core:logger:implementation --> :core:appconfig:api
  :core:logger:implementation --> :core:base
  :core:logger:implementation --> :core:feature-flags:api
  :core:logger:implementation --> :core:logger:api
  :core:network-util:api --> :core:connectivity:api
  :core:network-util:api --> :core:logger:api
  :core:network-util:implementation --> :core:network-util:api
  :core:notifications:implementation -.-> :core:base
  :core:notifications:implementation --> :core:logger:api
  :core:notifications:implementation --> :core:notifications:api
  :core:notifications:implementation --> :core:util:api
  :core:paging --> :core:logger:api
  :core:paging -.-> :data:shows:api
  :core:syncstate:implementation --> :core:logger:api
  :core:syncstate:implementation --> :core:syncstate:api
  :core:tasks:implementation --> :core:logger:api
  :core:tasks:implementation --> :core:tasks:api
  :core:theme:api --> :i18n:generator
  :core:util:implementation --> :core:util:api
  :core:view --> :core:logger:api
  :core:view -.-> :core:network-util:api
  :data:account-manager:implementation --> :core:base
  :data:account-manager:implementation --> :data:account-manager:api
  :data:account-manager:implementation --> :data:oauth:api
  :data:backup:implementation --> :core:appconfig:api
  :data:backup:implementation --> :core:base
  :data:backup:implementation --> :core:logger:api
  :data:backup:implementation --> :core:syncstate:api
  :data:backup:implementation --> :core:util:api
  :data:backup:implementation --> :data:backup:api
  :data:backup:implementation --> :data:database:sqldelight
  :data:backup:implementation --> :data:datastore:api
  :data:backup:implementation --> :data:episode:api
  :data:calendar:api --> :core:network-util:api
  :data:calendar:api --> :data:account-manager:api
  :data:calendar:implementation --> :core:base
  :data:calendar:implementation -.-> :core:network-util:api
  :data:calendar:implementation --> :core:syncstate:api
  :data:calendar:implementation --> :core:util:api
  :data:calendar:implementation --> :data:account-manager:api
  :data:calendar:implementation --> :data:calendar:api
  :data:calendar:implementation --> :data:database:sqldelight
  :data:calendar:implementation --> :data:followedshows:api
  :data:calendar:implementation --> :data:request-manager:api
  :data:calendar:implementation --> :data:shows:api
  :data:cast:api --> :data:database:sqldelight
  :data:cast:implementation --> :api:tmdb:api
  :data:cast:implementation --> :api:trakt:api
  :data:cast:implementation --> :core:base
  :data:cast:implementation -.-> :core:network-util:api
  :data:cast:implementation --> :core:util:api
  :data:cast:implementation --> :data:cast:api
  :data:cast:implementation --> :data:database:sqldelight
  :data:cast:implementation --> :data:request-manager:api
  :data:cast:implementation --> :data:shows:api
  :data:continue-watching:implementation --> :api:trakt:api
  :data:continue-watching:implementation --> :core:base
  :data:continue-watching:implementation --> :core:logger:api
  :data:continue-watching:implementation -.-> :core:network-util:api
  :data:continue-watching:implementation --> :core:util:api
  :data:continue-watching:implementation --> :data:continue-watching:api
  :data:continue-watching:implementation --> :data:database:sqldelight
  :data:continue-watching:implementation --> :data:datastore:api
  :data:continue-watching:implementation --> :data:request-manager:api
  :data:continue-watching:implementation --> :data:shows:api
  :data:continue-watching:implementation --> :data:sync-activity:api
  :data:database:sqldelight --> :core:logger:api
  :data:datastore:api --> :i18n:generator
  :data:datastore:implementation -.-> :core:base
  :data:datastore:implementation --> :core:imageloading:api
  :data:datastore:implementation --> :core:locale:api
  :data:datastore:implementation --> :core:logger:api
  :data:datastore:implementation --> :data:datastore:api
  :data:episode:api --> :data:account-manager:api
  :data:episode:api --> :data:database:sqldelight
  :data:episode:api --> :data:followedshows:api
  :data:episode:api --> :data:upnext:api
  :data:episode:implementation --> :core:base
  :data:episode:implementation --> :core:logger:api
  :data:episode:implementation -.-> :core:network-util:api
  :data:episode:implementation --> :core:notifications:api
  :data:episode:implementation --> :core:syncstate:api
  :data:episode:implementation --> :core:util:api
  :data:episode:implementation --> :data:account-manager:api
  :data:episode:implementation --> :data:calendar:api
  :data:episode:implementation --> :data:database:sqldelight
  :data:episode:implementation --> :data:datastore:api
  :data:episode:implementation --> :data:episode:api
  :data:episode:implementation --> :data:followedshows:api
  :data:episode:implementation --> :data:request-manager:api
  :data:episode:implementation --> :data:shows:api
  :data:episode:implementation --> :data:sync-activity:api
  :data:episode:implementation --> :data:upnext:api
  :data:episode:implementation --> :data:watch-status:api
  :data:favorites:implementation --> :api:tmdb:api
  :data:favorites:implementation --> :api:trakt:api
  :data:favorites:implementation --> :core:base
  :data:favorites:implementation -.-> :core:network-util:api
  :data:favorites:implementation --> :core:util:api
  :data:favorites:implementation --> :data:account-manager:api
  :data:favorites:implementation --> :data:database:sqldelight
  :data:favorites:implementation --> :data:favorites:api
  :data:favorites:implementation --> :data:request-manager:api
  :data:favorites:implementation --> :data:shows:api
  :data:featuredshows:api --> :core:base
  :data:featuredshows:api --> :data:database:sqldelight
  :data:featuredshows:api --> :data:shows:api
  :data:featuredshows:implementation --> :api:tmdb:api
  :data:featuredshows:implementation --> :api:trakt:api
  :data:featuredshows:implementation --> :core:base
  :data:featuredshows:implementation --> :core:util:api
  :data:featuredshows:implementation --> :data:database:sqldelight
  :data:featuredshows:implementation --> :data:featuredshows:api
  :data:featuredshows:implementation --> :data:request-manager:api
  :data:followedshows:implementation --> :core:base
  :data:followedshows:implementation --> :core:logger:api
  :data:followedshows:implementation --> :core:util:api
  :data:followedshows:implementation --> :data:database:sqldelight
  :data:followedshows:implementation --> :data:followedshows:api
  :data:genre:api --> :data:show-model:api
  :data:genre:implementation --> :api:tmdb:api
  :data:genre:implementation --> :api:trakt:api
  :data:genre:implementation --> :core:base
  :data:genre:implementation --> :core:logger:api
  :data:genre:implementation -.-> :core:network-util:api
  :data:genre:implementation --> :core:paging
  :data:genre:implementation --> :core:util:api
  :data:genre:implementation --> :data:database:sqldelight
  :data:genre:implementation --> :data:datastore:api
  :data:genre:implementation --> :data:genre:api
  :data:genre:implementation --> :data:request-manager:api
  :data:genre:implementation --> :data:shows:api
  :data:library:api --> :core:network-util:api
  :data:library:api --> :data:account-manager:api
  :data:library:api --> :data:database:sqldelight
  :data:library:api --> :data:datastore:api
  :data:library:implementation --> :api:tmdb:api
  :data:library:implementation --> :core:base
  :data:library:implementation --> :core:logger:api
  :data:library:implementation --> :core:network-util:api
  :data:library:implementation --> :core:syncstate:api
  :data:library:implementation --> :core:util:api
  :data:library:implementation --> :data:account-manager:api
  :data:library:implementation --> :data:database:sqldelight
  :data:library:implementation --> :data:datastore:api
  :data:library:implementation --> :data:followedshows:api
  :data:library:implementation --> :data:library:api
  :data:library:implementation --> :data:request-manager:api
  :data:library:implementation --> :data:shows:api
  :data:library:implementation --> :data:sync-activity:api
  :data:library:implementation --> :data:watchproviders:api
  :data:lists:api --> :data:account-manager:api
  :data:lists:implementation --> :api:trakt:api
  :data:lists:implementation --> :core:base
  :data:lists:implementation --> :core:logger:api
  :data:lists:implementation -.-> :core:network-util:api
  :data:lists:implementation --> :core:paging
  :data:lists:implementation --> :core:syncstate:api
  :data:lists:implementation --> :core:util:api
  :data:lists:implementation --> :data:account-manager:api
  :data:lists:implementation --> :data:backup:api
  :data:lists:implementation --> :data:database:sqldelight
  :data:lists:implementation -.-> :data:followedshows:api
  :data:lists:implementation --> :data:lists:api
  :data:lists:implementation --> :data:request-manager:api
  :data:lists:implementation --> :data:shows:api
  :data:lists:implementation --> :data:user:api
  :data:logout:implementation --> :core:base
  :data:logout:implementation --> :data:database:sqldelight
  :data:logout:implementation --> :data:logout:api
  :data:logout:implementation --> :data:ratings:api
  :data:logout:implementation --> :data:request-manager:api
  :data:logout:implementation --> :data:rewatch:api
  :data:logout:implementation --> :data:sync-activity:api
  :data:logout:implementation --> :data:user:api
  :data:oauth:api --> :data:account-manager:api
  :data:oauth:implementation --> :core:base
  :data:oauth:implementation --> :core:logger:api
  :data:oauth:implementation --> :core:util:api
  :data:oauth:implementation --> :data:account-manager:api
  :data:oauth:implementation --> :data:datastore:api
  :data:oauth:implementation --> :data:oauth:api
  :data:oauth:implementation --> :data:request-manager:api
  :data:people:api --> :data:database:sqldelight
  :data:people:implementation --> :api:tmdb:api
  :data:people:implementation --> :core:base
  :data:people:implementation -.-> :core:network-util:api
  :data:people:implementation --> :core:util:api
  :data:people:implementation --> :data:database:sqldelight
  :data:people:implementation --> :data:people:api
  :data:people:implementation --> :data:request-manager:api
  :data:people:implementation --> :data:shows:api
  :data:popularshows:api --> :core:base
  :data:popularshows:api --> :data:database:sqldelight
  :data:popularshows:api --> :data:shows:api
  :data:popularshows:implementation --> :api:tmdb:api
  :data:popularshows:implementation --> :api:trakt:api
  :data:popularshows:implementation --> :core:base
  :data:popularshows:implementation --> :core:logger:api
  :data:popularshows:implementation -.-> :core:network-util:api
  :data:popularshows:implementation --> :core:paging
  :data:popularshows:implementation --> :core:util:api
  :data:popularshows:implementation --> :data:database:sqldelight
  :data:popularshows:implementation --> :data:popularshows:api
  :data:popularshows:implementation --> :data:request-manager:api
  :data:popularshows:implementation --> :data:shows:api
  :data:ratings:api --> :core:network-util:api
  :data:ratings:api --> :data:account-manager:api
  :data:ratings:api --> :data:database:sqldelight
  :data:ratings:api --> :data:followedshows:api
  :data:ratings:implementation --> :core:base
  :data:ratings:implementation --> :core:logger:api
  :data:ratings:implementation --> :core:network-util:api
  :data:ratings:implementation --> :core:syncstate:api
  :data:ratings:implementation --> :core:util:api
  :data:ratings:implementation --> :data:account-manager:api
  :data:ratings:implementation --> :data:database:sqldelight
  :data:ratings:implementation --> :data:followedshows:api
  :data:ratings:implementation --> :data:ratings:api
  :data:ratings:implementation --> :data:request-manager:api
  :data:ratings:implementation --> :data:shows:api
  :data:recommendedshows:api --> :data:database:sqldelight
  :data:recommendedshows:implementation --> :api:tmdb:api
  :data:recommendedshows:implementation --> :core:base
  :data:recommendedshows:implementation -.-> :core:network-util:api
  :data:recommendedshows:implementation --> :core:util:api
  :data:recommendedshows:implementation --> :data:recommendedshows:api
  :data:recommendedshows:implementation --> :data:request-manager:api
  :data:recommendedshows:implementation --> :data:shows:api
  :data:request-manager:implementation --> :core:util:api
  :data:request-manager:implementation --> :data:database:sqldelight
  :data:request-manager:implementation --> :data:request-manager:api
  :data:rewatch:api --> :core:network-util:api
  :data:rewatch:api --> :data:account-manager:api
  :data:rewatch:implementation --> :core:base
  :data:rewatch:implementation --> :core:logger:api
  :data:rewatch:implementation --> :core:syncstate:api
  :data:rewatch:implementation --> :core:util:api
  :data:rewatch:implementation --> :data:account-manager:api
  :data:rewatch:implementation --> :data:database:sqldelight
  :data:rewatch:implementation --> :data:rewatch:api
  :data:rewatch:implementation --> :data:shows:api
  :data:search:api --> :core:network-util:api
  :data:search:api --> :data:account-manager:api
  :data:search:api --> :data:shows:api
  :data:search:implementation --> :api:tmdb:api
  :data:search:implementation --> :api:trakt:api
  :data:search:implementation --> :core:base
  :data:search:implementation -.-> :core:network-util:api
  :data:search:implementation --> :core:util:api
  :data:search:implementation --> :data:account-manager:api
  :data:search:implementation --> :data:database:sqldelight
  :data:search:implementation --> :data:request-manager:api
  :data:search:implementation --> :data:search:api
  :data:seasondetails:api --> :data:database:sqldelight
  :data:seasondetails:implementation --> :api:tmdb:api
  :data:seasondetails:implementation --> :core:base
  :data:seasondetails:implementation -.-> :core:network-util:api
  :data:seasondetails:implementation --> :core:util:api
  :data:seasondetails:implementation --> :data:cast:api
  :data:seasondetails:implementation --> :data:database:sqldelight
  :data:seasondetails:implementation --> :data:datastore:api
  :data:seasondetails:implementation --> :data:episode:api
  :data:seasondetails:implementation --> :data:request-manager:api
  :data:seasondetails:implementation --> :data:seasondetails:api
  :data:seasondetails:implementation --> :data:seasons:api
  :data:seasons:api --> :data:database:sqldelight
  :data:seasons:implementation --> :core:base
  :data:seasons:implementation --> :data:database:sqldelight
  :data:seasons:implementation --> :data:datastore:api
  :data:seasons:implementation --> :data:seasons:api
  :data:showdetails:api --> :data:database:sqldelight
  :data:showdetails:implementation --> :api:tmdb:api
  :data:showdetails:implementation --> :api:trakt:api
  :data:showdetails:implementation --> :core:base
  :data:showdetails:implementation -.-> :core:network-util:api
  :data:showdetails:implementation --> :core:util:api
  :data:showdetails:implementation --> :data:database:sqldelight
  :data:showdetails:implementation --> :data:request-manager:api
  :data:showdetails:implementation --> :data:seasons:api
  :data:showdetails:implementation --> :data:showdetails:api
  :data:showdetails:implementation --> :data:shows:api
  :data:shows:api --> :data:account-manager:api
  :data:shows:api --> :data:database:sqldelight
  :data:shows:api --> :data:show-model:api
  :data:shows:implementation --> :api:tmdb:api
  :data:shows:implementation --> :api:trakt:api
  :data:shows:implementation --> :core:base
  :data:shows:implementation --> :core:logger:api
  :data:shows:implementation --> :data:account-manager:api
  :data:shows:implementation --> :data:database:sqldelight
  :data:shows:implementation --> :data:shows:api
  :data:similar:api --> :data:database:sqldelight
  :data:similar:implementation --> :api:tmdb:api
  :data:similar:implementation --> :api:trakt:api
  :data:similar:implementation --> :core:base
  :data:similar:implementation -.-> :core:network-util:api
  :data:similar:implementation --> :core:util:api
  :data:similar:implementation --> :data:request-manager:api
  :data:similar:implementation --> :data:shows:api
  :data:similar:implementation --> :data:similar:api
  :data:simklauth:implementation --> :core:appconfig:api
  :data:simklauth:implementation --> :core:base
  :data:simklauth:implementation --> :data:account-manager:api
  :data:simklauth:implementation --> :data:oauth:api
  :data:start-watching:api --> :core:network-util:api
  :data:start-watching:api --> :data:account-manager:api
  :data:start-watching:implementation --> :api:tmdb:api
  :data:start-watching:implementation --> :core:base
  :data:start-watching:implementation --> :core:network-util:api
  :data:start-watching:implementation --> :core:util:api
  :data:start-watching:implementation --> :data:account-manager:api
  :data:start-watching:implementation --> :data:database:sqldelight
  :data:start-watching:implementation --> :data:followedshows:api
  :data:start-watching:implementation --> :data:request-manager:api
  :data:start-watching:implementation --> :data:shows:api
  :data:start-watching:implementation --> :data:start-watching:api
  :data:subscription:implementation --> :core:appconfig:api
  :data:subscription:implementation --> :core:base
  :data:subscription:implementation --> :core:feature-flags:api
  :data:subscription:implementation --> :data:datastore:api
  :data:subscription:implementation --> :data:subscription:api
  :data:sync-activity:api --> :core:network-util:api
  :data:sync-activity:api --> :data:account-manager:api
  :data:sync-activity:implementation --> :core:base
  :data:sync-activity:implementation --> :core:network-util:api
  :data:sync-activity:implementation --> :core:util:api
  :data:sync-activity:implementation --> :data:account-manager:api
  :data:sync-activity:implementation --> :data:database:sqldelight
  :data:sync-activity:implementation --> :data:request-manager:api
  :data:sync-activity:implementation -.-> :data:shows:api
  :data:sync-activity:implementation --> :data:sync-activity:api
  :data:topratedshows:api --> :core:base
  :data:topratedshows:api --> :data:database:sqldelight
  :data:topratedshows:api --> :data:shows:api
  :data:topratedshows:implementation --> :api:tmdb:api
  :data:topratedshows:implementation --> :api:trakt:api
  :data:topratedshows:implementation --> :core:base
  :data:topratedshows:implementation --> :core:logger:api
  :data:topratedshows:implementation -.-> :core:network-util:api
  :data:topratedshows:implementation --> :core:paging
  :data:topratedshows:implementation --> :core:util:api
  :data:topratedshows:implementation --> :data:database:sqldelight
  :data:topratedshows:implementation --> :data:request-manager:api
  :data:topratedshows:implementation --> :data:shows:api
  :data:topratedshows:implementation --> :data:topratedshows:api
  :data:trailers:api --> :data:database:sqldelight
  :data:trailers:implementation --> :api:tmdb:api
  :data:trailers:implementation --> :api:trakt:api
  :data:trailers:implementation --> :core:base
  :data:trailers:implementation -.-> :core:network-util:api
  :data:trailers:implementation --> :core:util:api
  :data:trailers:implementation --> :data:database:sqldelight
  :data:trailers:implementation --> :data:request-manager:api
  :data:trailers:implementation --> :data:shows:api
  :data:trailers:implementation --> :data:trailers:api
  :data:traktauth:implementation --> :api:trakt:api
  :data:traktauth:implementation --> :core:base
  :data:traktauth:implementation --> :core:logger:api
  :data:traktauth:implementation --> :core:tasks:api
  :data:traktauth:implementation --> :data:account-manager:api
  :data:traktauth:implementation --> :data:oauth:api
  :data:trendingshows:api --> :core:base
  :data:trendingshows:api --> :data:database:sqldelight
  :data:trendingshows:api --> :data:shows:api
  :data:trendingshows:implementation --> :api:tmdb:api
  :data:trendingshows:implementation --> :api:trakt:api
  :data:trendingshows:implementation --> :core:base
  :data:trendingshows:implementation --> :core:logger:api
  :data:trendingshows:implementation -.-> :core:network-util:api
  :data:trendingshows:implementation --> :core:paging
  :data:trendingshows:implementation --> :core:util:api
  :data:trendingshows:implementation --> :data:database:sqldelight
  :data:trendingshows:implementation --> :data:request-manager:api
  :data:trendingshows:implementation --> :data:trendingshows:api
  :data:upcomingshows:api --> :core:base
  :data:upcomingshows:api --> :data:database:sqldelight
  :data:upcomingshows:api --> :data:shows:api
  :data:upcomingshows:implementation --> :api:tmdb:api
  :data:upcomingshows:implementation --> :api:trakt:api
  :data:upcomingshows:implementation --> :core:base
  :data:upcomingshows:implementation --> :core:logger:api
  :data:upcomingshows:implementation --> :core:paging
  :data:upcomingshows:implementation --> :core:util:api
  :data:upcomingshows:implementation --> :data:database:sqldelight
  :data:upcomingshows:implementation --> :data:request-manager:api
  :data:upcomingshows:implementation --> :data:upcomingshows:api
  :data:upnext:implementation -.-> :core:base
  :data:upnext:implementation --> :data:datastore:api
  :data:upnext:implementation --> :data:episode:api
  :data:upnext:implementation --> :data:upnext:api
  :data:user:api --> :core:network-util:api
  :data:user:api --> :data:account-manager:api
  :data:user:api --> :data:database:sqldelight
  :data:user:implementation --> :core:base
  :data:user:implementation -.-> :core:network-util:api
  :data:user:implementation --> :core:util:api
  :data:user:implementation --> :data:account-manager:api
  :data:user:implementation --> :data:database:sqldelight
  :data:user:implementation --> :data:request-manager:api
  :data:user:implementation --> :data:user:api
  :data:watch-status:api --> :data:database:sqldelight
  :data:watch-status:implementation --> :core:base
  :data:watch-status:implementation --> :core:util:api
  :data:watch-status:implementation --> :data:database:sqldelight
  :data:watch-status:implementation --> :data:watch-status:api
  :data:watchlist-prefs:api --> :data:datastore:api
  :data:watchlist-prefs:implementation --> :data:datastore:api
  :data:watchlist-prefs:implementation --> :data:watchlist-prefs:api
  :data:watchproviders:api --> :data:database:sqldelight
  :data:watchproviders:implementation --> :api:tmdb:api
  :data:watchproviders:implementation --> :core:base
  :data:watchproviders:implementation --> :core:locale:api
  :data:watchproviders:implementation --> :core:util:api
  :data:watchproviders:implementation --> :data:database:sqldelight
  :data:watchproviders:implementation --> :data:request-manager:api
  :data:watchproviders:implementation --> :data:watchproviders:api
  :domain:account-switcher --> :core:base
  :domain:account-switcher --> :core:logger:api
  :domain:account-switcher --> :data:account-manager:api
  :domain:account-switcher --> :data:episode:api
  :domain:account-switcher --> :data:library:api
  :domain:account-switcher --> :data:lists:api
  :domain:account-switcher --> :data:logout:api
  :domain:account-switcher --> :data:rewatch:api
  :domain:account-switcher --> :domain:continue-watching
  :domain:account-switcher --> :domain:library
  :domain:account-switcher --> :domain:user
  :domain:backup --> :core:base
  :domain:backup --> :core:connectivity:api
  :domain:backup --> :core:logger:api
  :domain:backup --> :core:network-util:api
  :domain:backup --> :core:tasks:api
  :domain:backup --> :core:view
  :domain:backup --> :data:backup:api
  :domain:backup --> :data:shows:api
  :domain:backup --> :domain:showdetails
  :domain:calendar --> :core:base
  :domain:calendar --> :core:util:api
  :domain:calendar --> :data:calendar:api
  :domain:calendar --> :data:followedshows:api
  :domain:continue-watching --> :core:base
  :domain:continue-watching --> :core:connectivity:api
  :domain:continue-watching --> :core:feature-flags:api
  :domain:continue-watching --> :core:logger:api
  :domain:continue-watching --> :core:network-util:api
  :domain:continue-watching --> :core:tasks:api
  :domain:continue-watching --> :core:util:api
  :domain:continue-watching --> :data:account-manager:api
  :domain:continue-watching --> :data:continue-watching:api
  :domain:continue-watching --> :data:datastore:api
  :domain:continue-watching --> :data:episode:api
  :domain:continue-watching --> :data:request-manager:api
  :domain:continue-watching --> :data:upnext:api
  :domain:continue-watching --> :domain:episode
  :domain:continue-watching --> :domain:showdetails
  :domain:continue-watching --> :domain:sync-activity
  :domain:discover --> :core:base
  :domain:discover --> :core:util:api
  :domain:discover --> :data:featuredshows:api
  :domain:discover --> :data:genre:api
  :domain:discover --> :data:popularshows:api
  :domain:discover --> :data:shows:api
  :domain:discover --> :data:topratedshows:api
  :domain:discover --> :data:trendingshows:api
  :domain:discover --> :data:upcomingshows:api
  :domain:discover -.-> :domain:genre
  :domain:episode --> :core:base
  :domain:episode --> :core:logger:api
  :domain:episode -.-> :core:network-util:api
  :domain:episode --> :core:syncstate:api
  :domain:episode --> :core:tasks:api
  :domain:episode --> :core:util:api
  :domain:episode -.-> :core:view
  :domain:episode --> :data:account-manager:api
  :domain:episode --> :data:cast:api
  :domain:episode --> :data:database:sqldelight
  :domain:episode --> :data:datastore:api
  :domain:episode --> :data:episode:api
  :domain:episode --> :data:library:api
  :domain:episode --> :data:lists:api
  :domain:episode --> :data:ratings:api
  :domain:episode --> :data:rewatch:api
  :domain:episode --> :data:user:api
  :domain:episode --> :domain:rewatch
  :domain:episode --> :i18n:api
  :domain:favorites --> :core:base
  :domain:favorites --> :data:favorites:api
  :domain:feature-flags --> :core:base
  :domain:feature-flags --> :core:feature-flags:api
  :domain:followedshows --> :core:base
  :domain:followedshows --> :data:followedshows:api
  :domain:followedshows --> :data:library:api
  :domain:genre --> :core:base
  :domain:genre --> :data:genre:api
  :domain:library --> :core:base
  :domain:library --> :core:connectivity:api
  :domain:library --> :core:logger:api
  :domain:library --> :core:network-util:api
  :domain:library --> :core:syncstate:api
  :domain:library --> :core:tasks:api
  :domain:library --> :core:util:api
  :domain:library --> :data:account-manager:api
  :domain:library --> :data:datastore:api
  :domain:library --> :data:followedshows:api
  :domain:library --> :data:library:api
  :domain:library -.-> :data:request-manager:api
  :domain:library --> :data:rewatch:api
  :domain:library --> :domain:showdetails
  :domain:library --> :domain:sync-activity
  :domain:lists --> :core:base
  :domain:lists --> :data:account-manager:api
  :domain:lists --> :data:lists:api
  :domain:lists --> :data:showdetails:api
  :domain:lists --> :data:user:api
  :domain:logout --> :core:base
  :domain:logout --> :data:account-manager:api
  :domain:logout --> :data:datastore:api
  :domain:logout --> :data:logout:api
  :domain:logout --> :data:user:api
  :domain:notifications --> :core:base
  :domain:notifications --> :core:logger:api
  :domain:notifications --> :core:network-util:api
  :domain:notifications --> :core:notifications:api
  :domain:notifications --> :core:tasks:api
  :domain:notifications --> :core:util:api
  :domain:notifications --> :data:account-manager:api
  :domain:notifications --> :data:datastore:api
  :domain:notifications --> :data:episode:api
  :domain:notifications --> :data:seasondetails:api
  :domain:notifications --> :data:seasons:api
  :domain:notifications --> :domain:showdetails
  :domain:notifications --> :i18n:api
  :domain:people --> :core:base
  :domain:people --> :data:cast:api
  :domain:people --> :data:people:api
  :domain:ratings --> :core:base
  :domain:ratings --> :data:datastore:api
  :domain:ratings --> :data:episode:api
  :domain:ratings --> :data:ratings:api
  :domain:ratings --> :data:seasons:api
  :domain:ratings --> :data:showdetails:api
  :domain:ratings --> :data:subscription:api
  :domain:recently-watched --> :core:base
  :domain:recently-watched --> :data:episode:api
  :domain:rewatch --> :core:base
  :domain:rewatch --> :core:util:api
  :domain:rewatch --> :data:account-manager:api
  :domain:rewatch --> :data:rewatch:api
  :domain:seasondetails --> :core:base
  :domain:seasondetails --> :data:cast:api
  :domain:seasondetails --> :data:episode:api
  :domain:seasondetails --> :data:rewatch:api
  :domain:seasondetails --> :data:seasondetails:api
  :domain:settings --> :core:base
  :domain:settings --> :core:theme:api
  :domain:settings --> :core:util:api
  :domain:settings --> :data:datastore:api
  :domain:settings --> :data:subscription:api
  :domain:showdetails --> :core:base
  :domain:showdetails --> :core:util:api
  :domain:showdetails --> :data:cast:api
  :domain:showdetails --> :data:episode:api
  :domain:showdetails --> :data:followedshows:api
  :domain:showdetails --> :data:library:api
  :domain:showdetails --> :data:recommendedshows:api
  :domain:showdetails --> :data:seasondetails:api
  :domain:showdetails --> :data:seasons:api
  :domain:showdetails --> :data:showdetails:api
  :domain:showdetails --> :data:similar:api
  :domain:showdetails --> :data:trailers:api
  :domain:showdetails --> :data:watchproviders:api
  :domain:similarshows --> :core:base
  :domain:similarshows --> :data:showdetails:api
  :domain:similarshows --> :data:similar:api
  :domain:start-watching --> :core:base
  :domain:start-watching --> :core:logger:api
  :domain:start-watching --> :core:network-util:api
  :domain:start-watching --> :data:episode:api
  :domain:start-watching --> :data:start-watching:api
  :domain:start-watching --> :domain:showdetails
  :domain:statistics --> :core:base
  :domain:statistics --> :core:util:api
  :domain:statistics --> :data:database:sqldelight
  :domain:statistics --> :data:episode:api
  :domain:statistics --> :data:ratings:api
  :domain:statistics --> :data:rewatch:api
  :domain:statistics --> :data:watch-status:api
  :domain:sync-activity --> :core:base
  :domain:sync-activity --> :data:sync-activity:api
  :domain:telemetry --> :core:base
  :domain:telemetry --> :core:connectivity:api
  :domain:telemetry --> :core:logger:api
  :domain:telemetry --> :data:account-manager:api
  :domain:telemetry --> :data:subscription:api
  :domain:upcoming-episodes --> :core:base
  :domain:upcoming-episodes --> :core:util:api
  :domain:upcoming-episodes --> :data:episode:api
  :domain:user --> :core:base
  :domain:user --> :core:view
  :domain:user --> :data:account-manager:api
  :domain:user --> :data:lists:api
  :domain:user --> :data:user:api
  :domain:user --> :i18n:api
  :domain:whats-new --> :core:appconfig:api
  :domain:whats-new --> :core:base
  :domain:whats-new --> :data:datastore:api
  :domain:widget --> :core:base
  :domain:widget --> :core:files:api
  :domain:widget --> :core:logger:api
  :domain:widget --> :core:tasks:api
  :domain:widget --> :core:util:api
  :domain:widget --> :data:datastore:api
  :domain:widget --> :data:subscription:api
  :domain:widget --> :data:upnext:api
  :features:calendar:presenter --> :core:base
  :features:calendar:presenter --> :core:logger:api
  :features:calendar:presenter --> :core:view
  :features:calendar:presenter --> :data:account-manager:api
  :features:calendar:presenter -.-> :data:calendar:api
  :features:calendar:presenter --> :data:subscription:api
  :features:calendar:presenter --> :domain:calendar
  :features:calendar:presenter -.-> :features:episode-details:nav
  :features:calendar:presenter --> :features:episode-tracking:nav
  :features:calendar:presenter --> :features:progress:nav
  :features:calendar:presenter -.-> :features:show-details:nav
  :features:calendar:presenter --> :i18n:api
  :features:calendar:presenter --> :i18n:generator
  :features:calendar:presenter --> :navigation:api
  :features:calendar:ui -.-> :android-designsystem
  :features:calendar:ui --> :core:base
  :features:calendar:ui -.-> :core:test-tags
  :features:calendar:ui -.-> :core:view
  :features:calendar:ui --> :features:calendar:presenter
  :features:calendar:ui -.-> :features:episode-tracking:nav
  :features:calendar:ui -.-> :features:home:nav
  :features:calendar:ui -.-> :i18n:generator
  :features:calendar:ui --> :navigation:api
  :features:calendar:ui --> :navigation:ui
  :features:cast-list:nav --> :navigation:api
  :features:cast-list:presenter --> :core:base
  :features:cast-list:presenter --> :domain:showdetails
  :features:cast-list:presenter --> :features:cast-list:nav
  :features:cast-list:presenter --> :features:person-sheet:nav
  :features:cast-list:presenter --> :i18n:api
  :features:cast-list:presenter -.-> :i18n:generator
  :features:cast-list:presenter --> :navigation:api
  :features:cast-list:ui -.-> :android-designsystem
  :features:cast-list:ui --> :core:base
  :features:cast-list:ui -.-> :core:test-tags
  :features:cast-list:ui --> :features:cast-list:presenter
  :features:cast-list:ui --> :navigation:api
  :features:cast-list:ui --> :navigation:ui
  :features:change-log:nav --> :navigation:api
  :features:change-log:presenter --> :core:base
  :features:change-log:presenter --> :core:util:api
  :features:change-log:presenter --> :domain:whats-new
  :features:change-log:presenter --> :features:change-log:nav
  :features:change-log:presenter --> :i18n:api
  :features:change-log:presenter -.-> :i18n:generator
  :features:change-log:presenter --> :navigation:api
  :features:change-log:ui -.-> :android-designsystem
  :features:change-log:ui --> :core:base
  :features:change-log:ui -.-> :core:test-tags
  :features:change-log:ui --> :features:change-log:presenter
  :features:change-log:ui --> :navigation:api
  :features:change-log:ui --> :navigation:ui
  :features:continue-watching:presenter --> :core:base
  :features:continue-watching:presenter --> :core:feature-flags:api
  :features:continue-watching:presenter --> :core:logger:api
  :features:continue-watching:presenter --> :core:view
  :features:continue-watching:presenter --> :data:account-manager:api
  :features:continue-watching:presenter --> :data:subscription:api
  :features:continue-watching:presenter --> :data:watchlist-prefs:api
  :features:continue-watching:presenter --> :domain:continue-watching
  :features:continue-watching:presenter --> :domain:episode
  :features:continue-watching:presenter --> :domain:followedshows
  :features:continue-watching:presenter -.-> :features:episode-details:nav
  :features:continue-watching:presenter --> :features:episode-tracking:nav
  :features:continue-watching:presenter --> :features:my-shows:nav
  :features:continue-watching:presenter -.-> :features:season-details:nav
  :features:continue-watching:presenter -.-> :features:show-details:nav
  :features:continue-watching:presenter --> :i18n:api
  :features:continue-watching:presenter --> :navigation:api
  :features:continue-watching:ui -.-> :android-designsystem
  :features:continue-watching:ui --> :core:base
  :features:continue-watching:ui -.-> :core:test-tags
  :features:continue-watching:ui -.-> :core:view
  :features:continue-watching:ui --> :features:continue-watching:presenter
  :features:continue-watching:ui -.-> :features:episode-tracking:nav
  :features:continue-watching:ui -.-> :features:home:nav
  :features:continue-watching:ui -.-> :i18n:generator
  :features:continue-watching:ui --> :navigation:api
  :features:continue-watching:ui --> :navigation:ui
  :features:debug:nav --> :navigation:api
  :features:debug:presenter --> :core:base
  :features:debug:presenter --> :core:logger:api
  :features:debug:presenter --> :core:util:api
  :features:debug:presenter --> :core:view
  :features:debug:presenter --> :data:account-manager:api
  :features:debug:presenter --> :data:datastore:api
  :features:debug:presenter --> :data:subscription:api
  :features:debug:presenter --> :domain:continue-watching
  :features:debug:presenter --> :domain:library
  :features:debug:presenter --> :domain:notifications
  :features:debug:presenter --> :features:debug:nav
  :features:debug:presenter --> :features:feature-flags:nav
  :features:debug:presenter --> :i18n:api
  :features:debug:presenter -.-> :i18n:generator
  :features:debug:presenter --> :navigation:api
  :features:debug:ui -.-> :android-designsystem
  :features:debug:ui --> :core:base
  :features:debug:ui -.-> :core:test-tags
  :features:debug:ui -.-> :core:view
  :features:debug:ui --> :features:debug:presenter
  :features:debug:ui -.-> :i18n:generator
  :features:debug:ui --> :navigation:api
  :features:debug:ui --> :navigation:ui
  :features:discover:nav --> :navigation:api
  :features:discover:presenter --> :core:base
  :features:discover:presenter --> :core:logger:api
  :features:discover:presenter --> :core:util:api
  :features:discover:presenter --> :core:view
  :features:discover:presenter --> :data:account-manager:api
  :features:discover:presenter --> :data:datastore:api
  :features:discover:presenter -.-> :data:start-watching:api
  :features:discover:presenter --> :domain:continue-watching
  :features:discover:presenter --> :domain:discover
  :features:discover:presenter --> :domain:episode
  :features:discover:presenter --> :domain:followedshows
  :features:discover:presenter --> :domain:genre
  :features:discover:presenter --> :domain:start-watching
  :features:discover:presenter --> :features:discover:nav
  :features:discover:presenter -.-> :features:episode-details:nav
  :features:discover:presenter -.-> :features:episode-sheet:nav
  :features:discover:presenter --> :features:episode-tracking:nav
  :features:discover:presenter -.-> :features:home:nav
  :features:discover:presenter -.-> :features:more-shows:nav
  :features:discover:presenter -.-> :features:progress:nav
  :features:discover:presenter -.-> :features:search:nav
  :features:discover:presenter -.-> :features:season-details:nav
  :features:discover:presenter -.-> :features:section-browse:nav
  :features:discover:presenter -.-> :features:show-details:nav
  :features:discover:presenter --> :i18n:api
  :features:discover:presenter --> :navigation:api
  :features:discover:ui -.-> :android-designsystem
  :features:discover:ui --> :core:base
  :features:discover:ui -.-> :core:test-tags
  :features:discover:ui -.-> :core:view
  :features:discover:ui --> :features:discover:presenter
  :features:discover:ui -.-> :features:home:nav
  :features:discover:ui -.-> :i18n:generator
  :features:discover:ui --> :navigation:api
  :features:discover:ui --> :navigation:ui
  :features:episode-details:nav --> :navigation:api
  :features:episode-details:presenter --> :core:base
  :features:episode-details:presenter --> :core:logger:api
  :features:episode-details:presenter --> :core:util:api
  :features:episode-details:presenter --> :core:view
  :features:episode-details:presenter --> :data:cast:api
  :features:episode-details:presenter --> :data:datastore:api
  :features:episode-details:presenter --> :data:episode:api
  :features:episode-details:presenter --> :data:seasondetails:api
  :features:episode-details:presenter --> :data:seasons:api
  :features:episode-details:presenter --> :domain:episode
  :features:episode-details:presenter --> :domain:ratings
  :features:episode-details:presenter --> :domain:seasondetails
  :features:episode-details:presenter --> :features:episode-details:nav
  :features:episode-details:presenter --> :features:episode-tracking:nav
  :features:episode-details:presenter -.-> :features:person-sheet:nav
  :features:episode-details:presenter -.-> :features:rating-sheet:nav
  :features:episode-details:presenter -.-> :features:season-details:nav
  :features:episode-details:presenter -.-> :features:show-details:nav
  :features:episode-details:presenter -.-> :features:watchdate-selection:nav
  :features:episode-details:presenter --> :i18n:api
  :features:episode-details:presenter -.-> :i18n:generator
  :features:episode-details:presenter --> :navigation:api
  :features:episode-details:ui -.-> :android-designsystem
  :features:episode-details:ui --> :core:base
  :features:episode-details:ui -.-> :core:test-tags
  :features:episode-details:ui -.-> :core:view
  :features:episode-details:ui --> :features:episode-details:presenter
  :features:episode-details:ui -.-> :i18n:generator
  :features:episode-details:ui --> :navigation:api
  :features:episode-details:ui --> :navigation:ui
  :features:episode-sheet:nav --> :navigation:api
  :features:episode-sheet:presenter --> :core:base
  :features:episode-sheet:presenter --> :core:logger:api
  :features:episode-sheet:presenter --> :core:view
  :features:episode-sheet:presenter --> :data:datastore:api
  :features:episode-sheet:presenter --> :data:episode:api
  :features:episode-sheet:presenter --> :domain:episode
  :features:episode-sheet:presenter --> :domain:followedshows
  :features:episode-sheet:presenter --> :domain:ratings
  :features:episode-sheet:presenter --> :domain:rewatch
  :features:episode-sheet:presenter --> :features:episode-sheet:nav
  :features:episode-sheet:presenter --> :features:rating-sheet:nav
  :features:episode-sheet:presenter -.-> :features:season-details:nav
  :features:episode-sheet:presenter -.-> :features:show-details:nav
  :features:episode-sheet:presenter --> :features:watchdate-selection:nav
  :features:episode-sheet:presenter --> :i18n:api
  :features:episode-sheet:presenter -.-> :i18n:generator
  :features:episode-sheet:presenter --> :navigation:api
  :features:episode-sheet:ui -.-> :android-designsystem
  :features:episode-sheet:ui --> :core:base
  :features:episode-sheet:ui -.-> :core:test-tags
  :features:episode-sheet:ui -.-> :core:view
  :features:episode-sheet:ui --> :features:episode-sheet:presenter
  :features:episode-sheet:ui -.-> :i18n:generator
  :features:episode-sheet:ui --> :navigation:api
  :features:episode-sheet:ui --> :navigation:ui
  :features:episode-tracking:nav --> :core:view
  :features:episode-tracking:nav --> :navigation:api
  :features:episode-tracking:presenter --> :core:base
  :features:episode-tracking:presenter --> :core:logger:api
  :features:episode-tracking:presenter --> :core:util:api
  :features:episode-tracking:presenter --> :core:view
  :features:episode-tracking:presenter --> :data:episode:api
  :features:episode-tracking:presenter --> :domain:episode
  :features:episode-tracking:presenter --> :domain:followedshows
  :features:episode-tracking:presenter --> :domain:ratings
  :features:episode-tracking:presenter --> :features:episode-tracking:nav
  :features:episode-tracking:presenter -.-> :features:rating-sheet:nav
  :features:episode-tracking:presenter -.-> :features:season-details:nav
  :features:episode-tracking:presenter -.-> :features:show-details:nav
  :features:episode-tracking:presenter -.-> :features:watchdate-selection:nav
  :features:episode-tracking:presenter --> :i18n:api
  :features:episode-tracking:presenter -.-> :i18n:generator
  :features:episode-tracking:presenter --> :navigation:api
  :features:episode-tracking:ui -.-> :android-designsystem
  :features:episode-tracking:ui --> :core:base
  :features:episode-tracking:ui -.-> :core:test-tags
  :features:episode-tracking:ui -.-> :core:view
  :features:episode-tracking:ui --> :features:episode-tracking:presenter
  :features:episode-tracking:ui --> :navigation:api
  :features:episode-tracking:ui --> :navigation:ui
  :features:feature-flags:nav --> :navigation:api
  :features:feature-flags:presenter --> :core:base
  :features:feature-flags:presenter --> :core:feature-flags:api
  :features:feature-flags:presenter --> :core:util:api
  :features:feature-flags:presenter --> :domain:feature-flags
  :features:feature-flags:presenter --> :features:feature-flags:nav
  :features:feature-flags:presenter --> :i18n:api
  :features:feature-flags:presenter -.-> :i18n:generator
  :features:feature-flags:presenter --> :navigation:api
  :features:feature-flags:ui -.-> :android-designsystem
  :features:feature-flags:ui --> :core:base
  :features:feature-flags:ui -.-> :core:feature-flags:api
  :features:feature-flags:ui -.-> :core:test-tags
  :features:feature-flags:ui --> :features:feature-flags:presenter
  :features:feature-flags:ui -.-> :i18n:generator
  :features:feature-flags:ui --> :navigation:api
  :features:feature-flags:ui --> :navigation:ui
  :features:genre-shows:nav --> :navigation:api
  :features:genre-shows:presenter --> :core:base
  :features:genre-shows:presenter --> :core:view
  :features:genre-shows:presenter --> :data:genre:api
  :features:genre-shows:presenter -.-> :data:show-model:api
  :features:genre-shows:presenter --> :features:genre-shows:nav
  :features:genre-shows:presenter -.-> :features:show-details:nav
  :features:genre-shows:presenter --> :navigation:api
  :features:genre-shows:ui -.-> :android-designsystem
  :features:genre-shows:ui --> :core:base
  :features:genre-shows:ui -.-> :core:test-tags
  :features:genre-shows:ui --> :features:genre-shows:presenter
  :features:genre-shows:ui -.-> :i18n:generator
  :features:genre-shows:ui --> :navigation:api
  :features:genre-shows:ui --> :navigation:ui
  :features:home:nav --> :navigation:api
  :features:home:presenter --> :core:base
  :features:home:presenter --> :domain:user
  :features:home:presenter -.-> :features:discover:nav
  :features:home:presenter --> :features:home:nav
  :features:home:presenter -.-> :features:my-shows:nav
  :features:home:presenter -.-> :features:profile:nav
  :features:home:presenter -.-> :features:progress:nav
  :features:home:presenter --> :navigation:api
  :features:home:ui -.-> :android-designsystem
  :features:home:ui --> :core:base
  :features:home:ui -.-> :core:test-tags
  :features:home:ui -.-> :features:discover:nav
  :features:home:ui --> :features:home:presenter
  :features:home:ui -.-> :features:my-shows:nav
  :features:home:ui -.-> :features:profile:nav
  :features:home:ui -.-> :features:progress:nav
  :features:home:ui -.-> :i18n:generator
  :features:home:ui --> :navigation:api
  :features:home:ui --> :navigation:ui
  :features:lists:nav --> :navigation:api
  :features:lists:presenter --> :core:base
  :features:lists:presenter --> :core:logger:api
  :features:lists:presenter --> :core:view
  :features:lists:presenter --> :data:account-manager:api
  :features:lists:presenter --> :data:lists:api
  :features:lists:presenter --> :domain:lists
  :features:lists:presenter --> :features:lists:nav
  :features:lists:presenter -.-> :features:show-details:nav
  :features:lists:presenter --> :i18n:api
  :features:lists:presenter --> :navigation:api
  :features:lists:ui -.-> :android-designsystem
  :features:lists:ui --> :core:base
  :features:lists:ui -.-> :core:test-tags
  :features:lists:ui --> :features:lists:presenter
  :features:lists:ui -.-> :i18n:generator
  :features:lists:ui --> :navigation:api
  :features:lists:ui --> :navigation:ui
  :features:more-shows:nav --> :navigation:api
  :features:more-shows:presenter --> :core:base
  :features:more-shows:presenter --> :core:logger:api
  :features:more-shows:presenter --> :core:util:api
  :features:more-shows:presenter --> :data:popularshows:api
  :features:more-shows:presenter --> :data:start-watching:api
  :features:more-shows:presenter --> :data:topratedshows:api
  :features:more-shows:presenter --> :data:trendingshows:api
  :features:more-shows:presenter --> :data:upcomingshows:api
  :features:more-shows:presenter --> :domain:start-watching
  :features:more-shows:presenter --> :features:more-shows:nav
  :features:more-shows:presenter -.-> :features:show-details:nav
  :features:more-shows:presenter --> :i18n:api
  :features:more-shows:presenter --> :navigation:api
  :features:more-shows:ui -.-> :android-designsystem
  :features:more-shows:ui --> :core:base
  :features:more-shows:ui -.-> :core:test-tags
  :features:more-shows:ui --> :features:more-shows:presenter
  :features:more-shows:ui -.-> :i18n:generator
  :features:more-shows:ui --> :navigation:api
  :features:more-shows:ui --> :navigation:ui
  :features:my-shows:nav --> :navigation:api
  :features:my-shows:presenter --> :core:base
  :features:my-shows:presenter --> :data:subscription:api
  :features:my-shows:presenter --> :data:watchlist-prefs:api
  :features:my-shows:presenter -.-> :features:home:nav
  :features:my-shows:presenter --> :features:my-shows:nav
  :features:my-shows:presenter --> :i18n:api
  :features:my-shows:presenter --> :navigation:api
  :features:my-shows:ui -.-> :android-designsystem
  :features:my-shows:ui --> :core:base
  :features:my-shows:ui -.-> :core:test-tags
  :features:my-shows:ui -.-> :features:home:nav
  :features:my-shows:ui -.-> :features:my-shows:nav
  :features:my-shows:ui --> :features:my-shows:presenter
  :features:my-shows:ui -.-> :i18n:generator
  :features:my-shows:ui --> :navigation:api
  :features:my-shows:ui --> :navigation:ui
  :features:onboarding:nav --> :navigation:api
  :features:onboarding:presenter --> :core:base
  :features:onboarding:presenter --> :core:theme:api
  :features:onboarding:presenter --> :core:view
  :features:onboarding:presenter --> :data:account-manager:api
  :features:onboarding:presenter --> :data:datastore:api
  :features:onboarding:presenter -.-> :data:shows:api
  :features:onboarding:presenter --> :data:subscription:api
  :features:onboarding:presenter --> :domain:discover
  :features:onboarding:presenter -.-> :domain:user
  :features:onboarding:presenter --> :features:onboarding:nav
  :features:onboarding:presenter --> :i18n:api
  :features:onboarding:presenter --> :navigation:api
  :features:onboarding:ui -.-> :android-designsystem
  :features:onboarding:ui --> :core:base
  :features:onboarding:ui -.-> :core:test-tags
  :features:onboarding:ui -.-> :core:theme:api
  :features:onboarding:ui -.-> :core:view
  :features:onboarding:ui --> :features:onboarding:presenter
  :features:onboarding:ui -.-> :i18n:generator
  :features:onboarding:ui --> :navigation:api
  :features:onboarding:ui --> :navigation:ui
  :features:person-sheet:nav --> :navigation:api
  :features:person-sheet:presenter --> :core:base
  :features:person-sheet:presenter --> :core:logger:api
  :features:person-sheet:presenter --> :core:util:api
  :features:person-sheet:presenter --> :core:view
  :features:person-sheet:presenter --> :domain:people
  :features:person-sheet:presenter --> :features:person-sheet:nav
  :features:person-sheet:presenter -.-> :features:show-details:nav
  :features:person-sheet:presenter --> :i18n:api
  :features:person-sheet:presenter -.-> :i18n:generator
  :features:person-sheet:presenter --> :navigation:api
  :features:person-sheet:ui -.-> :android-designsystem
  :features:person-sheet:ui --> :core:base
  :features:person-sheet:ui -.-> :core:test-tags
  :features:person-sheet:ui -.-> :core:view
  :features:person-sheet:ui --> :features:person-sheet:presenter
  :features:person-sheet:ui --> :navigation:api
  :features:person-sheet:ui --> :navigation:ui
  :features:profile:nav --> :navigation:api
  :features:profile:presenter --> :core:base
  :features:profile:presenter --> :core:logger:api
  :features:profile:presenter --> :core:view
  :features:profile:presenter --> :data:account-manager:api
  :features:profile:presenter -.-> :data:user:api
  :features:profile:presenter --> :domain:continue-watching
  :features:profile:presenter --> :domain:favorites
  :features:profile:presenter --> :domain:library
  :features:profile:presenter --> :domain:lists
  :features:profile:presenter --> :domain:recently-watched
  :features:profile:presenter --> :domain:user
  :features:profile:presenter -.-> :features:episode-details:nav
  :features:profile:presenter -.-> :features:home:nav
  :features:profile:presenter -.-> :features:lists:nav
  :features:profile:presenter --> :features:profile:nav
  :features:profile:presenter -.-> :features:settings:nav
  :features:profile:presenter -.-> :features:show-details:nav
  :features:profile:presenter -.-> :features:statistics:nav
  :features:profile:presenter --> :i18n:api
  :features:profile:presenter --> :navigation:api
  :features:profile:ui -.-> :android-designsystem
  :features:profile:ui --> :core:base
  :features:profile:ui -.-> :core:test-tags
  :features:profile:ui -.-> :core:view
  :features:profile:ui -.-> :features:home:nav
  :features:profile:ui --> :features:profile:presenter
  :features:profile:ui -.-> :i18n:generator
  :features:profile:ui --> :navigation:api
  :features:profile:ui --> :navigation:ui
  :features:progress:nav --> :navigation:api
  :features:progress:presenter --> :core:base
  :features:progress:presenter -.-> :features:home:nav
  :features:progress:presenter --> :features:progress:nav
  :features:progress:presenter --> :navigation:api
  :features:progress:ui -.-> :android-designsystem
  :features:progress:ui --> :core:base
  :features:progress:ui -.-> :core:test-tags
  :features:progress:ui -.-> :features:home:nav
  :features:progress:ui -.-> :features:progress:nav
  :features:progress:ui --> :features:progress:presenter
  :features:progress:ui -.-> :i18n:generator
  :features:progress:ui --> :navigation:api
  :features:progress:ui --> :navigation:ui
  :features:rating-sheet:nav --> :navigation:api
  :features:rating-sheet:presenter --> :core:base
  :features:rating-sheet:presenter --> :core:logger:api
  :features:rating-sheet:presenter --> :core:view
  :features:rating-sheet:presenter --> :data:ratings:api
  :features:rating-sheet:presenter --> :domain:ratings
  :features:rating-sheet:presenter --> :features:rating-sheet:nav
  :features:rating-sheet:presenter --> :i18n:api
  :features:rating-sheet:presenter --> :i18n:generator
  :features:rating-sheet:presenter --> :navigation:api
  :features:rating-sheet:ui -.-> :android-designsystem
  :features:rating-sheet:ui --> :core:base
  :features:rating-sheet:ui -.-> :core:test-tags
  :features:rating-sheet:ui --> :features:rating-sheet:presenter
  :features:rating-sheet:ui --> :navigation:api
  :features:rating-sheet:ui --> :navigation:ui
  :features:root:nav --> :core:theme:api
  :features:root:presenter --> :core:appconfig:api
  :features:root:presenter --> :core:base
  :features:root:presenter --> :core:connectivity:api
  :features:root:presenter --> :core:deeplink:api
  :features:root:presenter --> :core:logger:api
  :features:root:presenter -.-> :core:network-util:api
  :features:root:presenter --> :core:syncstate:api
  :features:root:presenter -.-> :core:theme:api
  :features:root:presenter --> :core:view
  :features:root:presenter --> :data:account-manager:api
  :features:root:presenter --> :data:datastore:api
  :features:root:presenter --> :domain:episode
  :features:root:presenter --> :domain:logout
  :features:root:presenter --> :domain:user
  :features:root:presenter --> :domain:whats-new
  :features:root:presenter -.-> :features:debug:nav
  :features:root:presenter -.-> :features:episode-details:nav
  :features:root:presenter --> :features:home:nav
  :features:root:presenter --> :features:onboarding:nav
  :features:root:presenter --> :features:root:nav
  :features:root:presenter -.-> :features:season-details:nav
  :features:root:presenter -.-> :features:show-details:nav
  :features:root:presenter -.-> :features:whats-new:nav
  :features:root:presenter --> :i18n:api
  :features:root:presenter --> :navigation:api
  :features:root:ui -.-> :android-designsystem
  :features:root:ui -.-> :core:base
  :features:root:ui -.-> :core:test-tags
  :features:root:ui -.-> :features:home:nav
  :features:root:ui -.-> :features:onboarding:nav
  :features:root:ui -.-> :features:root:nav
  :features:root:ui --> :features:root:presenter
  :features:root:ui -.-> :i18n:generator
  :features:root:ui -.-> :navigation:api
  :features:root:ui --> :navigation:ui
  :features:search:nav --> :navigation:api
  :features:search:presenter --> :core:base
  :features:search:presenter --> :core:logger:api
  :features:search:presenter --> :core:util:api
  :features:search:presenter --> :core:view
  :features:search:presenter --> :data:genre:api
  :features:search:presenter --> :data:search:api
  :features:search:presenter --> :domain:genre
  :features:search:presenter -.-> :features:genre-shows:nav
  :features:search:presenter --> :features:search:nav
  :features:search:presenter -.-> :features:show-details:nav
  :features:search:presenter --> :i18n:api
  :features:search:presenter --> :navigation:api
  :features:search:ui -.-> :android-designsystem
  :features:search:ui --> :core:base
  :features:search:ui -.-> :core:test-tags
  :features:search:ui -.-> :core:view
  :features:search:ui --> :features:search:presenter
  :features:search:ui -.-> :i18n:generator
  :features:search:ui --> :navigation:api
  :features:search:ui --> :navigation:ui
  :features:season-details:nav --> :navigation:api
  :features:season-details:presenter --> :core:base
  :features:season-details:presenter --> :core:logger:api
  :features:season-details:presenter --> :core:view
  :features:season-details:presenter --> :data:followedshows:api
  :features:season-details:presenter --> :data:seasondetails:api
  :features:season-details:presenter --> :domain:episode
  :features:season-details:presenter --> :domain:ratings
  :features:season-details:presenter --> :domain:seasondetails
  :features:season-details:presenter -.-> :features:episode-details:nav
  :features:season-details:presenter --> :features:episode-tracking:nav
  :features:season-details:presenter -.-> :features:person-sheet:nav
  :features:season-details:presenter --> :features:rating-sheet:nav
  :features:season-details:presenter --> :features:season-details:nav
  :features:season-details:presenter --> :features:watchdate-selection:nav
  :features:season-details:presenter --> :i18n:api
  :features:season-details:presenter --> :navigation:api
  :features:season-details:ui -.-> :android-designsystem
  :features:season-details:ui --> :core:base
  :features:season-details:ui -.-> :core:test-tags
  :features:season-details:ui -.-> :core:view
  :features:season-details:ui -.-> :features:episode-tracking:nav
  :features:season-details:ui --> :features:season-details:presenter
  :features:season-details:ui -.-> :i18n:generator
  :features:season-details:ui --> :navigation:api
  :features:season-details:ui --> :navigation:ui
  :features:section-browse:nav --> :navigation:api
  :features:section-browse:presenter --> :core:base
  :features:section-browse:presenter --> :core:logger:api
  :features:section-browse:presenter --> :core:util:api
  :features:section-browse:presenter --> :core:view
  :features:section-browse:presenter -.-> :data:shows:api
  :features:section-browse:presenter --> :domain:discover
  :features:section-browse:presenter -.-> :domain:episode
  :features:section-browse:presenter --> :domain:genre
  :features:section-browse:presenter -.-> :features:genre-shows:nav
  :features:section-browse:presenter -.-> :features:more-shows:nav
  :features:section-browse:presenter --> :features:section-browse:nav
  :features:section-browse:presenter -.-> :features:show-details:nav
  :features:section-browse:presenter --> :i18n:api
  :features:section-browse:presenter --> :navigation:api
  :features:section-browse:ui -.-> :android-designsystem
  :features:section-browse:ui --> :core:base
  :features:section-browse:ui -.-> :core:test-tags
  :features:section-browse:ui -.-> :core:view
  :features:section-browse:ui --> :features:section-browse:presenter
  :features:section-browse:ui -.-> :i18n:generator
  :features:section-browse:ui --> :navigation:api
  :features:section-browse:ui --> :navigation:ui
  :features:settings:nav --> :navigation:api
  :features:settings:presenter --> :core:appconfig:api
  :features:settings:presenter --> :core:base
  :features:settings:presenter --> :core:feature-flags:api
  :features:settings:presenter --> :core:logger:api
  :features:settings:presenter --> :core:theme:api
  :features:settings:presenter --> :core:view
  :features:settings:presenter --> :data:account-manager:api
  :features:settings:presenter --> :data:backup:api
  :features:settings:presenter --> :data:datastore:api
  :features:settings:presenter --> :data:rewatch:api
  :features:settings:presenter --> :data:subscription:api
  :features:settings:presenter --> :data:user:api
  :features:settings:presenter --> :domain:account-switcher
  :features:settings:presenter --> :domain:backup
  :features:settings:presenter --> :domain:logout
  :features:settings:presenter --> :domain:notifications
  :features:settings:presenter --> :domain:rewatch
  :features:settings:presenter --> :domain:settings
  :features:settings:presenter -.-> :domain:user
  :features:settings:presenter --> :domain:whats-new
  :features:settings:presenter -.-> :features:change-log:nav
  :features:settings:presenter -.-> :features:debug:nav
  :features:settings:presenter --> :features:settings:nav
  :features:settings:presenter --> :i18n:api
  :features:settings:presenter --> :i18n:generator
  :features:settings:presenter --> :navigation:api
  :features:settings:ui -.-> :android-designsystem
  :features:settings:ui --> :core:base
  :features:settings:ui -.-> :core:test-tags
  :features:settings:ui -.-> :core:theme:api
  :features:settings:ui -.-> :core:view
  :features:settings:ui --> :features:settings:presenter
  :features:settings:ui -.-> :i18n:generator
  :features:settings:ui --> :navigation:api
  :features:settings:ui --> :navigation:ui
  :features:show-details:nav --> :navigation:api
  :features:show-details:presenter --> :core:base
  :features:show-details:presenter --> :core:logger:api
  :features:show-details:presenter --> :core:notifications:api
  :features:show-details:presenter --> :core:util:api
  :features:show-details:presenter --> :core:view
  :features:show-details:presenter --> :data:account-manager:api
  :features:show-details:presenter --> :data:datastore:api
  :features:show-details:presenter --> :data:episode:api
  :features:show-details:presenter --> :data:rewatch:api
  :features:show-details:presenter --> :data:seasondetails:api
  :features:show-details:presenter --> :domain:episode
  :features:show-details:presenter --> :domain:followedshows
  :features:show-details:presenter --> :domain:lists
  :features:show-details:presenter --> :domain:notifications
  :features:show-details:presenter --> :domain:ratings
  :features:show-details:presenter --> :domain:rewatch
  :features:show-details:presenter --> :domain:showdetails
  :features:show-details:presenter --> :domain:similarshows
  :features:show-details:presenter -.-> :features:cast-list:nav
  :features:show-details:presenter -.-> :features:episode-details:nav
  :features:show-details:presenter --> :features:episode-tracking:nav
  :features:show-details:presenter -.-> :features:person-sheet:nav
  :features:show-details:presenter --> :features:rating-sheet:nav
  :features:show-details:presenter --> :features:root:nav
  :features:show-details:presenter -.-> :features:season-details:nav
  :features:show-details:presenter --> :features:show-details:nav
  :features:show-details:presenter --> :features:show-list:nav
  :features:show-details:presenter -.-> :features:trailers:nav
  :features:show-details:presenter --> :features:watchdate-selection:nav
  :features:show-details:presenter --> :i18n:api
  :features:show-details:presenter --> :navigation:api
  :features:show-details:ui -.-> :android-designsystem
  :features:show-details:ui --> :core:base
  :features:show-details:ui -.-> :core:test-tags
  :features:show-details:ui -.-> :core:view
  :features:show-details:ui -.-> :features:episode-tracking:nav
  :features:show-details:ui -.-> :features:show-details:nav
  :features:show-details:ui --> :features:show-details:presenter
  :features:show-details:ui -.-> :i18n:generator
  :features:show-details:ui --> :navigation:api
  :features:show-details:ui --> :navigation:ui
  :features:show-list:nav --> :navigation:api
  :features:show-list:presenter --> :core:base
  :features:show-list:presenter --> :core:feature-flags:api
  :features:show-list:presenter --> :core:logger:api
  :features:show-list:presenter --> :core:view
  :features:show-list:presenter --> :data:account-manager:api
  :features:show-list:presenter --> :domain:lists
  :features:show-list:presenter --> :features:show-list:nav
  :features:show-list:presenter --> :i18n:api
  :features:show-list:presenter -.-> :i18n:generator
  :features:show-list:presenter --> :navigation:api
  :features:show-list:ui -.-> :android-designsystem
  :features:show-list:ui --> :core:base
  :features:show-list:ui -.-> :core:test-tags
  :features:show-list:ui -.-> :core:view
  :features:show-list:ui --> :features:show-list:presenter
  :features:show-list:ui --> :navigation:api
  :features:show-list:ui --> :navigation:ui
  :features:start-watching:presenter --> :core:base
  :features:start-watching:presenter --> :core:logger:api
  :features:start-watching:presenter --> :core:syncstate:api
  :features:start-watching:presenter --> :core:view
  :features:start-watching:presenter --> :data:account-manager:api
  :features:start-watching:presenter -.-> :data:start-watching:api
  :features:start-watching:presenter --> :data:watchlist-prefs:api
  :features:start-watching:presenter --> :domain:start-watching
  :features:start-watching:presenter --> :features:my-shows:nav
  :features:start-watching:presenter -.-> :features:show-details:nav
  :features:start-watching:presenter --> :navigation:api
  :features:start-watching:ui -.-> :android-designsystem
  :features:start-watching:ui --> :core:base
  :features:start-watching:ui -.-> :core:test-tags
  :features:start-watching:ui -.-> :core:view
  :features:start-watching:ui -.-> :features:home:nav
  :features:start-watching:ui --> :features:start-watching:presenter
  :features:start-watching:ui -.-> :i18n:generator
  :features:start-watching:ui --> :navigation:api
  :features:start-watching:ui --> :navigation:ui
  :features:statistics:nav --> :navigation:api
  :features:statistics:presenter --> :core:base
  :features:statistics:presenter --> :core:logger:api
  :features:statistics:presenter --> :core:util:api
  :features:statistics:presenter --> :core:view
  :features:statistics:presenter --> :data:account-manager:api
  :features:statistics:presenter --> :data:database:sqldelight
  :features:statistics:presenter --> :data:episode:api
  :features:statistics:presenter --> :data:subscription:api
  :features:statistics:presenter --> :domain:statistics
  :features:statistics:presenter -.-> :features:show-details:nav
  :features:statistics:presenter --> :features:statistics:nav
  :features:statistics:presenter --> :i18n:api
  :features:statistics:presenter --> :i18n:generator
  :features:statistics:presenter --> :navigation:api
  :features:statistics:ui -.-> :android-designsystem
  :features:statistics:ui --> :core:base
  :features:statistics:ui -.-> :core:test-tags
  :features:statistics:ui -.-> :core:view
  :features:statistics:ui --> :features:statistics:presenter
  :features:statistics:ui -.-> :i18n:generator
  :features:statistics:ui --> :navigation:api
  :features:statistics:ui --> :navigation:ui
  :features:trailers:nav --> :navigation:api
  :features:trailers:presenter --> :core:base
  :features:trailers:presenter --> :core:logger:api
  :features:trailers:presenter --> :core:view
  :features:trailers:presenter --> :domain:showdetails
  :features:trailers:presenter --> :features:trailers:nav
  :features:trailers:presenter --> :i18n:api
  :features:trailers:presenter -.-> :i18n:generator
  :features:trailers:presenter --> :navigation:api
  :features:trailers:ui -.-> :android-designsystem
  :features:trailers:ui --> :core:base
  :features:trailers:ui -.-> :core:test-tags
  :features:trailers:ui --> :features:trailers:presenter
  :features:trailers:ui --> :navigation:api
  :features:trailers:ui --> :navigation:ui
  :features:upcoming:presenter --> :core:base
  :features:upcoming:presenter --> :core:util:api
  :features:upcoming:presenter --> :domain:upcoming-episodes
  :features:upcoming:presenter --> :features:progress:nav
  :features:upcoming:presenter -.-> :features:show-details:nav
  :features:upcoming:presenter --> :i18n:api
  :features:upcoming:presenter --> :navigation:api
  :features:upcoming:ui -.-> :android-designsystem
  :features:upcoming:ui --> :core:base
  :features:upcoming:ui -.-> :core:test-tags
  :features:upcoming:ui -.-> :features:home:nav
  :features:upcoming:ui --> :features:upcoming:presenter
  :features:upcoming:ui -.-> :i18n:generator
  :features:upcoming:ui --> :navigation:api
  :features:upcoming:ui --> :navigation:ui
  :features:upnext:presenter --> :core:base
  :features:upnext:presenter --> :core:logger:api
  :features:upnext:presenter --> :core:syncstate:api
  :features:upnext:presenter --> :core:view
  :features:upnext:presenter --> :data:account-manager:api
  :features:upnext:presenter --> :data:upnext:api
  :features:upnext:presenter --> :domain:continue-watching
  :features:upnext:presenter --> :domain:episode
  :features:upnext:presenter --> :domain:followedshows
  :features:upnext:presenter -.-> :features:episode-details:nav
  :features:upnext:presenter --> :features:episode-tracking:nav
  :features:upnext:presenter --> :features:progress:nav
  :features:upnext:presenter -.-> :features:season-details:nav
  :features:upnext:presenter -.-> :features:show-details:nav
  :features:upnext:presenter --> :i18n:api
  :features:upnext:presenter --> :navigation:api
  :features:upnext:ui -.-> :android-designsystem
  :features:upnext:ui --> :core:base
  :features:upnext:ui -.-> :core:test-tags
  :features:upnext:ui -.-> :core:view
  :features:upnext:ui -.-> :features:episode-tracking:nav
  :features:upnext:ui -.-> :features:home:nav
  :features:upnext:ui --> :features:upnext:presenter
  :features:upnext:ui -.-> :i18n:generator
  :features:upnext:ui --> :navigation:api
  :features:upnext:ui --> :navigation:ui
  :features:watchdate-selection:nav --> :navigation:api
  :features:watchdate-selection:presenter --> :core:base
  :features:watchdate-selection:presenter --> :core:logger:api
  :features:watchdate-selection:presenter --> :core:util:api
  :features:watchdate-selection:presenter --> :core:view
  :features:watchdate-selection:presenter --> :data:episode:api
  :features:watchdate-selection:presenter --> :domain:episode
  :features:watchdate-selection:presenter --> :domain:ratings
  :features:watchdate-selection:presenter --> :domain:rewatch
  :features:watchdate-selection:presenter --> :domain:showdetails
  :features:watchdate-selection:presenter --> :features:rating-sheet:nav
  :features:watchdate-selection:presenter --> :features:watchdate-selection:nav
  :features:watchdate-selection:presenter --> :i18n:api
  :features:watchdate-selection:presenter -.-> :i18n:generator
  :features:watchdate-selection:presenter --> :navigation:api
  :features:watchdate-selection:ui -.-> :android-designsystem
  :features:watchdate-selection:ui --> :core:base
  :features:watchdate-selection:ui -.-> :core:test-tags
  :features:watchdate-selection:ui -.-> :core:view
  :features:watchdate-selection:ui --> :features:watchdate-selection:presenter
  :features:watchdate-selection:ui -.-> :i18n:generator
  :features:watchdate-selection:ui --> :navigation:api
  :features:watchdate-selection:ui --> :navigation:ui
  :features:whats-new:nav --> :navigation:api
  :features:whats-new:presenter --> :core:appconfig:api
  :features:whats-new:presenter --> :core:base
  :features:whats-new:presenter --> :domain:whats-new
  :features:whats-new:presenter --> :features:whats-new:nav
  :features:whats-new:presenter --> :i18n:api
  :features:whats-new:presenter -.-> :i18n:generator
  :features:whats-new:presenter --> :navigation:api
  :features:whats-new:ui -.-> :android-designsystem
  :features:whats-new:ui --> :core:base
  :features:whats-new:ui -.-> :core:test-tags
  :features:whats-new:ui --> :features:whats-new:presenter
  :features:whats-new:ui --> :navigation:api
  :features:whats-new:ui --> :navigation:ui
  :features:widget:implementation -.-> :android-designsystem
  :features:widget:implementation --> :core:base
  :features:widget:implementation --> :core:deeplink:api
  :features:widget:implementation --> :core:logger:api
  :features:widget:implementation -.-> :core:test-tags
  :features:widget:implementation -.-> :core:theme:api
  :features:widget:implementation --> :data:datastore:api
  :features:widget:implementation --> :domain:widget
  :features:widget:implementation -.-> :i18n:generator
  :i18n:api --> :i18n:generator
  :i18n:implementation --> :core:base
  :i18n:implementation -.-> :core:network-util:api
  :i18n:implementation -.-> :data:account-manager:api
  :i18n:implementation -.-> :data:backup:api
  :i18n:implementation -.-> :data:lists:api
  :i18n:implementation --> :i18n:api
  :navigation:implementation --> :core:base
  :navigation:implementation -.-> :features:home:nav
  :navigation:implementation --> :navigation:api
  :navigation:ui --> :core:base
  :navigation:ui --> :navigation:api

classDef application fill:#CAFFBF,stroke:#000,stroke-width:2px,color:#000;
classDef multiplatform fill:#FFD6A5,stroke:#000,stroke-width:2px,color:#000;
classDef android-library fill:#9BF6FF,stroke:#000,stroke-width:2px,color:#000;
classDef jvm-library fill:#BDB2FF,stroke:#000,stroke-width:2px,color:#000;
classDef unknown fill:#FFADAD,stroke:#000,stroke-width:2px,color:#000;
```

<details><summary>Graph legend</summary>

```mermaid
graph TB
  application[application]:::application
  multiplatform[multiplatform]:::multiplatform
  android-library[android-library]:::android-library
  jvm-library[jvm-library]:::jvm-library

  api["api dependency"] --> implementation["implementation dependency"]

classDef application fill:#CAFFBF,stroke:#000,stroke-width:2px,color:#000;
classDef multiplatform fill:#FFD6A5,stroke:#000,stroke-width:2px,color:#000;
classDef android-library fill:#9BF6FF,stroke:#000,stroke-width:2px,color:#000;
classDef jvm-library fill:#BDB2FF,stroke:#000,stroke-width:2px,color:#000;
classDef unknown fill:#FFADAD,stroke:#000,stroke-width:2px,color:#000;
```

</details>
<!--endregion-->
