# `:features:show-list:ui`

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
  subgraph :core:feature-flags
    direction TB
    :core:feature-flags:api[api]:::multiplatform
  end
  subgraph :core:logger
    direction TB
    :core:logger:api[api]:::multiplatform
  end
  subgraph :core:network-util
    direction TB
    :core:network-util:api[api]:::multiplatform
  end
  subgraph :core:theme
    direction TB
    :core:theme:api[api]:::multiplatform
  end
  subgraph :data:account-manager
    direction TB
    :data:account-manager:api[api]:::multiplatform
  end
  subgraph :data:database
    direction TB
    :data:database:sqldelight[sqldelight]:::multiplatform
  end
  subgraph :data:lists
    direction TB
    :data:lists:api[api]:::multiplatform
  end
  subgraph :data:showdetails
    direction TB
    :data:showdetails:api[api]:::multiplatform
  end
  subgraph :data:user
    direction TB
    :data:user:api[api]:::multiplatform
  end
  subgraph :domain
    direction TB
    :domain:lists[lists]:::multiplatform
  end
  subgraph :features:show-list
    direction TB
    :features:show-list:nav[nav]:::multiplatform
    :features:show-list:presenter[presenter]:::multiplatform
    :features:show-list:ui[ui]:::android-library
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
  :data:database:sqldelight --> :core:logger:api
  :data:lists:api --> :data:account-manager:api
  :data:showdetails:api --> :data:database:sqldelight
  :data:user:api --> :core:network-util:api
  :data:user:api --> :data:account-manager:api
  :data:user:api --> :data:database:sqldelight
  :domain:lists --> :core:base
  :domain:lists --> :data:account-manager:api
  :domain:lists --> :data:lists:api
  :domain:lists --> :data:showdetails:api
  :domain:lists --> :data:user:api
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
