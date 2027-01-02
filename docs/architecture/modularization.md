# Modularization

## Table of Contents

- [Dependency Graph](#module-dependency-graph)
- [Layers](#layers)
- [Dependency Rules](#dependency-rules)
- [Module Archetypes](#module-archetypes)
- [Module Type Plugins](#module-type-plugins)
- [Adding a New Feature](#adding-a-new-feature)

The application splits into more than 330 Gradle modules grouped by layer and feature. Each module's own dependency graph is generated into its `README.md` by `./gradlew graphUpdate`; the conceptual diagram below is a hand-maintained overview. Every module depends on API contracts only; the matching implementation is selected at compile time by [Metro](glossary.md#metro). Lint rules reject any consumer that crosses the boundary into another feature's `implementation/`.

## Module Dependency Graph

```mermaid
graph TD
    subgraph Apps["Apps"]
        direction LR
        ANDROID[":app"]
        IOSAPP["iOS App"]
    end

    IOSFW[":ios-framework"]

    subgraph Features["features/{name}"]
        direction LR
        FP["presenter"]
        FU["ui (Android)"]
        FN["nav"]
        FP --> FN
    end

    subgraph Shared["KMP Shared"]
        direction LR
        NAV["navigation"]
        DOM["domain"]
        DATA["data"]
        DOM --> DATA
    end

    ANDROID --> Features
    Features --> Shared
    IOSAPP --> IOSFW
    IOSFW --> Shared

    style ANDROID fill:#2196F3,color:#fff
    style IOSAPP fill:#2196F3,color:#fff
    style FP fill:#9C27B0,color:#fff
    style FU fill:#4CAF50,color:#fff
    style FN fill:#FF9800,color:#fff
    style IOSFW fill:#FF9800,color:#fff
    style NAV fill:#9C27B0,color:#fff
    style DOM fill:#9C27B0,color:#fff
    style DATA fill:#9C27B0,color:#fff
```

## Layers

| Layer | Modules | Responsibility |
|---|---|---|
| Entry points | `:app`, `:ios-framework` | Build the dependency graph and host the binary. Only modules allowed to depend on `implementation/`. |
| Features | `features/{name}/*` | Co-located presenter (Kotlin Multiplatform), Android UI, and navigation contract. |
| Root | `features/root/*` | The [`RootPresenter`](glossary.md#rootpresenter), shared composables, and navigation models. |
| Navigation | `navigation/*` | Cross-cutting navigation contracts and registries. |
| Business logic | `domain/*` | [Interactors](glossary.md#interactor) only. |
| Data contracts | `data/*/api` | Repository interfaces and domain models. |
| Data implementation | `data/*/implementation` | [Stores](glossary.md#store), repositories, Data Access Objects, and mappers. |
| Data infrastructure | `data/database`, `data/datastore`, `data/request-manager` | Persistence and cache validation. |
| Network | `api/*` | Ktor clients and authentication. |
| Localization | `i18n/*` | Resources and the generated [`Localizer`](glossary.md#localizer). |
| Catalog | `:android-catalog` | A separate app that shows the design system. |
| Design system | `:design-tokens`, `:android-designsystem` | The design values, and the Compose themes and components built on them. |
| Core | `core/*` | Utilities and test scaffolding. |

## Dependency Rules

- **API only**: presenters and tests import the `api/` module. Metro resolves the matching `implementation/` at graph processing time.
- **Entry points**: `:app` and `:ios-framework` are the only modules that may depend on any `implementation/` module.
- **Feature navigation**: every route lives in `features/{name}/nav`. Navigator implementations live as `internal` classes in `navigation/implementation`.
- **Fakes**: `testing/` modules provide fake implementations. Unit tests depend on `api/` plus `testing/`, never on `implementation/`.
- **UI modules**: Compose screens render state and dispatch actions. No business logic.

## Module Archetypes

### Feature module

Three sibling Gradle modules under `features/{name}/`.

- `presenter/`: `@Inject` presenter, screen state, and Metro graph extensions.
- `ui/`: Compose screen and previews.
- `nav/`: serializable [`NavRoute`](glossary.md#navroute) types and binding multibindings.

### Data module

Three sibling Gradle modules under `data/{name}/`.

- `api/`: repository interface, domain models, and qualifiers.
- `implementation/`: [`Store`](glossary.md#store) bindings, repositories, and persistence.
- `testing/`: fake implementations of the API.

### Domain module

A single Kotlin Multiplatform module under `domain/{name}/` containing interactors and use cases.

### Design tokens module

`design-tokens` holds the design values of both apps in `tokens.json`: the colors, sizes, text styles, shadows, opacities, durations and gradients, and the colors of the Android splash screen. The [design tokens plugin](https://thomaskioko.github.io/app-gradle-plugins/plugins/design-tokens/) writes the files that use them:

- **Design values**: Kotlin in this module, and Swift in the `Generated` folder of `ios/Packages/DesignSystem`. `android-designsystem` and `DesignSystem` turn the plain values into Compose and SwiftUI types, such as `TvManiacSpacing.medium`, so a feature never reads them directly. A lint rule fails a fixed Compose color, such as `Color(0xFF0049C7)` or `Color.White`, in the main source folders. SwiftLint does the same for a fixed SwiftUI color, such as `Color.white`.
- **Splash screen colors**: Android resources in this module, which the themes of `:app` read.

To change a value, edit `tokens.json`, run the task, and commit the JSON file with the generated files. CI fails when they do not match.

```bash
./gradlew :design-tokens:generateDesignTokens
```

### Catalog apps

Each platform has a small app that shows the design values and the poster card in every theme, with no account and no network. Both apps have the same pages in the same order. They depend on the design system and never on a feature.

- **Android**: the `android-catalog` module. Connect one device or emulator, and run `./gradlew :android-catalog:installDebug`, and open TvManiac Catalog.
- **iOS**: the `ios/Packages/Catalog` package. Open `ios/tv-maniac.xcodeproj` and run the `TvManiacCatalog` scheme.

To add a page, add an entry to `CatalogPage` on both platforms. The screenshot tests read that list, so the new page gets its images when you record them.

### Integration test modules

- `core/integration/infra`: dependency injection overrides and shared fakes.
- `core/integration/ui`: UI scaffolding, DSL, and the Robot pattern.

## Module Type Plugins

Most modules of the same kind need the same setup. Every presenter wants Decompose, codegen, and the navigation API, and every Compose screen wants the design system and Roborazzi. Rather than repeat those lines in each build file, a module applies the type plugin for its kind, and its build file only lists what is specific to that module.

The plugins come from [app-gradle-plugins](https://thomaskioko.github.io/app-gradle-plugins/plugins/module-types/):

| Plugin alias | Applies to | Platform |
|---|---|---|
| `app.nav` | `features/*/nav` | Kotlin Multiplatform |
| `app.presenter` | `features/*/presenter` | Kotlin Multiplatform |
| `app.ui` | `features/*/ui` | Android |
| `app.domain` | `domain/*` | Kotlin Multiplatform |
| `app.api` | `*/api` | Kotlin Multiplatform, without an Android target |
| `app.implementation` | `*/implementation` | Kotlin Multiplatform |
| `app.testing` | `*/testing` | Kotlin Multiplatform, without an Android target |

Each plugin also checks the module path, so applying `app.presenter` to a `nav` module fails the build.

### Default dependencies

The plugins don't add any modules or libraries on their own. The project that applies them decides what each type gets, by type and scope, in two places:

- `gradle.properties` lists project paths under `scaffold.{type}.{scope}`, separated by commas.
- `gradle/libs.versions.toml` lists libraries in the `scaffold-{type}-{scope}` bundle.

`{type}` is the plugin name, such as `presenter`, and `{scope}` decides which configuration the dependency is added to:

| Scope | Kotlin Multiplatform module | Android ui module |
|---|---|---|
| `api` | `commonMainApi` | `api` |
| `implementation` | `commonMainImplementation` | `implementation` |
| `test` | `commonTestImplementation` | `testImplementation` |

Here are the project paths that TvManiac sets today:

```properties
scaffold.nav.api=:navigation:api
scaffold.presenter.api=:core:base,:navigation:api
scaffold.presenter.test=:navigation:testing
scaffold.ui.implementation=:android-designsystem,:core:test-tags
scaffold.ui.test=:core:screenshot-tests
scaffold.domain.api=:core:base
```

So `features/discover/presenter` gets `:core:base` and `:navigation:api` in `commonMainApi`, `:navigation:testing` in `commonTestImplementation`, Decompose and Essenty from the `scaffold-presenter-api` bundle, and the four test libraries from `scaffold-presenter-test`, without declaring any of them.

A few details are worth knowing:

- Each entry starts with `:`. An entry such as `navigation:api` fails the build.
- If you leave a property or bundle out, nothing is added. That's why `api` and `testing` have no `scaffold.*` key.
- A module never depends on itself. If a list names the module that applies the plugin, that one entry is skipped.
- A path that doesn't match any project only fails once Gradle resolves the module's dependencies.

The `app.implementation` and `app.testing` plugins do one more thing: when `../api/build.gradle.kts` exists, they add that `api` module to `commonMainApi`. For `:core:files:implementation`, the plugin finds `core/files/api/build.gradle.kts` and adds `:core:files:api`, the same dependency and scope that an `api(projects.core.files.api)` line in `commonMain` gives.

So an `implementation` or `testing` module doesn't declare the `api` module of its own feature. It still declares the `api` modules of other features that it uses, such as `:core:logger:api`. A module with no `api/` folder next to it, such as `core/base/testing`, gets nothing from the plugin and declares what it needs.

### Add or remove a default

If every module of a type needs a new dependency, add it to the property or the bundle, then delete the same line from each build file of that type. Run `./gradlew buildHealth` afterwards to confirm nothing is left over.

If `buildHealth` reports a default that a module doesn't use, take the default out of the property or the bundle, and let the modules that need it declare it themselves. Don't add an `ignoreUnusedDependencies` entry to hide it. The one exception is `app.ui`, which already hides its `implementation` and `test` defaults from `buildHealth`, because some screens have no previews or no tests.

### Modules on a platform plugin

A few modules stay on `app.kmp` or `app.android`, either because their type plugin can't build them or because it would add a default they don't use:

- An `api` or `testing` module with an `androidMain` source set or `addAndroidTarget()` needs the Android target, so it applies `app.kmp`.
- An Android-only `implementation` module, such as `features/widget/implementation`, applies `app.android`.
- `features/root/nav` doesn't use the navigation API, so it applies `app.kmp` instead of `app.nav`.
- `navigation/ui` and `core/integration/ui` aren't feature screens, so they keep their own plugin.

## Adding a New Feature

The walkthrough below covers a feature named `trending`. Substitute the feature name in every path.

1. **Add the three data modules** under `data/trending/`: `api/`, `implementation/`, `testing/`. Use the `/data-module` skill to scaffold.
2. **Add the domain module** under `domain/trending/` with a [`SubjectInteractor`](glossary.md#interactor) that streams the trending list.
3. **Declare the route** in `features/trending/nav/.../TrendingShowsRoute.kt`:

   ```kotlin
   @Serializable
   public data object TrendingShowsRoute : NavRoute
   ```

4. **Add the presenter** in `features/trending/presenter/.../TrendingShowsPresenter.kt`. Annotate the class so the [code generation processor](navigation-codegen.md) emits the graph extension and the destination binding:

   ```kotlin
   @Inject
   @NavDestination(
       route = TrendingShowsRoute::class,
       parentScope = ActivityScope::class,
       kind = DestinationKind.SCREEN,
   )
   public class TrendingShowsPresenter(/* ... */)
   ```

5. **Add the Compose screen** in `features/trending/ui/.../TrendingShowsScreen.kt`. Annotate the binding with `@ScreenUi`.
6. **Bind the iOS view** by adding a presenter to SwiftUI view mapping in `ios/.../ScreenRegistryBootstrap.swift`.
7. **Register the modules** in `settings.gradle.kts` and add the module dependencies to `:app` and `:ios-framework`. Each new build file applies its [type plugin](#module-type-plugins) and declares only the dependencies that the plugin does not add.

The `/navigation` skill walks through the same flow with a checklist.
