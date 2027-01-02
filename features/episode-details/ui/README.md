# `:features:episode-details:ui`

## Module dependency graph

<!--region graph-->
```mermaid
graph TB
  :android-designsystem[android-designsystem]:::android-library
  :design-tokens[design-tokens]:::android-library
  subgraph :core
    direction TB
    :core:base[base]:::multiplatform
    :core:test-tags[test-tags]:::multiplatform
    :core:view[view]:::multiplatform
  end
  subgraph :core:connectivity
    direction TB
    :core:connectivity:api[api]:::multiplatform
  end
  subgraph :core:logger
    direction TB
    :core:logger:api[api]:::multiplatform
  end
  subgraph :core:network-util
    direction TB
    :core:network-util:api[api]:::multiplatform
  end
  subgraph :core:syncstate
    direction TB
    :core:syncstate:api[api]:::multiplatform
  end
  subgraph :core:tasks
    direction TB
    :core:tasks:api[api]:::multiplatform
  end
  subgraph :core:theme
    direction TB
    :core:theme:api[api]:::multiplatform
  end
  subgraph :core:util
    direction TB
    :core:util:api[api]:::multiplatform
  end
  subgraph :data:account-manager
    direction TB
    :data:account-manager:api[api]:::multiplatform
  end
  subgraph :data:cast
    direction TB
    :data:cast:api[api]:::multiplatform
  end
  subgraph :data:database
    direction TB
    :data:database:sqldelight[sqldelight]:::multiplatform
  end
  subgraph :data:datastore
    direction TB
    :data:datastore:api[api]:::multiplatform
  end
  subgraph :data:episode
    direction TB
    :data:episode:api[api]:::multiplatform
  end
  subgraph :data:followedshows
    direction TB
    :data:followedshows:api[api]:::multiplatform
  end
  subgraph :data:library
    direction TB
    :data:library:api[api]:::multiplatform
  end
  subgraph :data:lists
    direction TB
    :data:lists:api[api]:::multiplatform
  end
  subgraph :data:ratings
    direction TB
    :data:ratings:api[api]:::multiplatform
  end
  subgraph :data:rewatch
    direction TB
    :data:rewatch:api[api]:::multiplatform
  end
  subgraph :data:seasondetails
    direction TB
    :data:seasondetails:api[api]:::multiplatform
  end
  subgraph :data:seasons
    direction TB
    :data:seasons:api[api]:::multiplatform
  end
  subgraph :data:showdetails
    direction TB
    :data:showdetails:api[api]:::multiplatform
  end
  subgraph :data:subscription
    direction TB
    :data:subscription:api[api]:::multiplatform
  end
  subgraph :data:upnext
    direction TB
    :data:upnext:api[api]:::multiplatform
  end
  subgraph :data:user
    direction TB
    :data:user:api[api]:::multiplatform
  end
  subgraph :domain
    direction TB
    :domain:episode[episode]:::multiplatform
    :domain:ratings[ratings]:::multiplatform
    :domain:rewatch[rewatch]:::multiplatform
    :domain:seasondetails[seasondetails]:::multiplatform
  end
  subgraph :features:episode-details
    direction TB
    :features:episode-details:nav[nav]:::multiplatform
    :features:episode-details:presenter[presenter]:::multiplatform
    :features:episode-details:ui[ui]:::android-library
  end
  subgraph :features:episode-tracking
    direction TB
    :features:episode-tracking:nav[nav]:::multiplatform
  end
  subgraph :features:person-sheet
    direction TB
    :features:person-sheet:nav[nav]:::multiplatform
  end
  subgraph :features:rating-sheet
    direction TB
    :features:rating-sheet:nav[nav]:::multiplatform
  end
  subgraph :features:season-details
    direction TB
    :features:season-details:nav[nav]:::multiplatform
  end
  subgraph :features:show-details
    direction TB
    :features:show-details:nav[nav]:::multiplatform
  end
  subgraph :features:watchdate-selection
    direction TB
    :features:watchdate-selection:nav[nav]:::multiplatform
  end
  subgraph :i18n
    direction TB
    :i18n:api[api]:::multiplatform
    :i18n:generator[generator]:::multiplatform
  end
  subgraph :navigation
    direction TB
    :navigation:api[api]:::multiplatform
    :navigation:ui[ui]:::android-library
  end

  :android-designsystem -.-> :core:test-tags
  :android-designsystem --> :core:theme:api
  :android-designsystem -.-> :design-tokens
  :android-designsystem -.-> :i18n:generator
  :core:base --> :core:logger:api
  :core:base --> :core:view
  :core:network-util:api --> :core:connectivity:api
  :core:network-util:api --> :core:logger:api
  :core:theme:api --> :i18n:generator
  :core:view --> :core:logger:api
  :core:view -.-> :core:network-util:api
  :data:cast:api --> :data:database:sqldelight
  :data:database:sqldelight --> :core:logger:api
  :data:datastore:api --> :i18n:generator
  :data:episode:api --> :data:account-manager:api
  :data:episode:api --> :data:database:sqldelight
  :data:episode:api --> :data:followedshows:api
  :data:episode:api --> :data:upnext:api
  :data:library:api --> :core:network-util:api
  :data:library:api --> :data:account-manager:api
  :data:library:api --> :data:database:sqldelight
  :data:library:api --> :data:datastore:api
  :data:lists:api --> :data:account-manager:api
  :data:ratings:api --> :core:network-util:api
  :data:ratings:api --> :data:account-manager:api
  :data:ratings:api --> :data:database:sqldelight
  :data:ratings:api --> :data:followedshows:api
  :data:rewatch:api --> :core:network-util:api
  :data:rewatch:api --> :data:account-manager:api
  :data:seasondetails:api --> :data:database:sqldelight
  :data:seasons:api --> :data:database:sqldelight
  :data:showdetails:api --> :data:database:sqldelight
  :data:user:api --> :core:network-util:api
  :data:user:api --> :data:account-manager:api
  :data:user:api --> :data:database:sqldelight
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
  :domain:ratings --> :core:base
  :domain:ratings --> :data:datastore:api
  :domain:ratings --> :data:episode:api
  :domain:ratings --> :data:ratings:api
  :domain:ratings --> :data:seasons:api
  :domain:ratings --> :data:showdetails:api
  :domain:ratings --> :data:subscription:api
  :domain:rewatch --> :core:base
  :domain:rewatch --> :core:util:api
  :domain:rewatch --> :data:account-manager:api
  :domain:rewatch --> :data:rewatch:api
  :domain:seasondetails --> :core:base
  :domain:seasondetails --> :data:cast:api
  :domain:seasondetails --> :data:episode:api
  :domain:seasondetails --> :data:rewatch:api
  :domain:seasondetails --> :data:seasondetails:api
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
  :features:episode-tracking:nav --> :core:view
  :features:episode-tracking:nav --> :navigation:api
  :features:person-sheet:nav --> :navigation:api
  :features:rating-sheet:nav --> :navigation:api
  :features:season-details:nav --> :navigation:api
  :features:show-details:nav --> :navigation:api
  :features:watchdate-selection:nav --> :navigation:api
  :i18n:api --> :i18n:generator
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
