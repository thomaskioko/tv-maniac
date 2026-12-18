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
| Core | `core/*` | Utilities, design system base, and test scaffolding. |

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

### Integration test modules

- `core/integration/infra`: dependency injection overrides and shared fakes.
- `core/integration/ui`: UI scaffolding, DSL, and the Robot pattern.

## Module Type Plugins

Each module applies the type plugin that matches its path, so its build file lists only the dependencies that are its own. The plugins come from [app-gradle-plugins](https://thomaskioko.github.io/app-gradle-plugins/plugins/module-types/):

| Plugin alias | Applies to | Platform |
|---|---|---|
| `app.nav` | `features/*/nav` | Kotlin Multiplatform |
| `app.presenter` | `features/*/presenter` | Kotlin Multiplatform |
| `app.ui` | `features/*/ui` | Android |
| `app.domain` | `domain/*` | Kotlin Multiplatform |
| `app.api` | `*/api` | Kotlin Multiplatform, without an Android target |
| `app.implementation` | `*/implementation` | Kotlin Multiplatform |
| `app.testing` | `*/testing` | Kotlin Multiplatform, without an Android target |

A plugin fails the build when the module path does not match its layer. `app.presenter` on a `nav` module is an error.

### Default dependencies

The plugins name no module and no library. This project names them, by type and scope, in two places:

- `gradle.properties` holds project paths in `scaffold.{type}.{scope}`, separated by commas.
- `gradle/libs.versions.toml` holds libraries in the `scaffold-{type}-{scope}` bundle.

`{type}` is the plugin name, such as `presenter`. `{scope}` picks the configuration:

| Scope | Kotlin Multiplatform module | Android ui module |
|---|---|---|
| `api` | `commonMainApi` | `api` |
| `implementation` | `commonMainImplementation` | `implementation` |
| `test` | `commonTestImplementation` | `testImplementation` |

The project paths this project sets:

```properties
scaffold.nav.api=:navigation:api
scaffold.presenter.api=:core:base,:navigation:api
scaffold.presenter.test=:navigation:testing
scaffold.ui.implementation=:android-designsystem,:core:test-tags
scaffold.ui.test=:core:screenshot-tests
scaffold.domain.api=:core:base
```

For example, `features/discover/presenter` gets `:core:base` and `:navigation:api` in `commonMainApi`, `:navigation:testing` in `commonTestImplementation`, Decompose and Essenty from `scaffold-presenter-api`, and the four test libraries from `scaffold-presenter-test`.

The plugins read these values with a few rules:

- Each entry starts with `:`. An entry such as `navigation:api` fails the build.
- A property or bundle that you leave out adds nothing. That's why `api` and `testing` have no `scaffold.*` key.
- A module never depends on itself. When a list names the module that applies the plugin, only that entry is skipped.
- A path that names no project fails later, when Gradle resolves the module's dependencies.

The `app.implementation` and `app.testing` plugins also add the `api` module of the same feature to `commonMainApi`, when `../api/build.gradle.kts` exists. `data/shows/implementation` gets `:data:shows:api` this way, and does not declare it.

### Add or remove a default

To give every module of a type a dependency, add it to the property or the bundle, and delete the same line from each build file of that type. Run `./gradlew buildHealth` afterwards.

When `buildHealth` reports a default that a module does not use, take the default out of the property or the bundle, and let the modules that use it declare it. Do not add an `ignoreUnusedDependencies` entry for a default. The `app.ui` plugin is the exception: it hides its `implementation` and `test` defaults from `buildHealth`, because some screens have no previews or no tests.

### Modules on a platform plugin

A module stays on `app.kmp` or `app.android` when its type plugin cannot build it, or would add a default it does not use:

- An `api` or `testing` module with an `androidMain` source set or `addAndroidTarget()` needs the Android target, so it applies `app.kmp`.
- An Android-only `implementation` module, such as `features/widget/implementation`, applies `app.android`.
- `features/root/nav` uses no navigation API, so it applies `app.kmp` rather than `app.nav`.
- `navigation/ui` and `core/integration/ui` are not feature screens, so they keep their own plugin.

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
