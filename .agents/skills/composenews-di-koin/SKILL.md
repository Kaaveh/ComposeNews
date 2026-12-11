---
name: composenews-di-koin
description: |
  Koin 4 dependency injection in ComposeNews: per-module Koin modules (common plus Android/iOS ones), startKoin in ComposeNewsApplication, initKoin() in shared for iOS, koinViewModel() in Compose, Koin WorkManager, and test modules. Use whenever adding or changing a Koin module, providing a repository, use case or ViewModel, wiring a module into an app, or injecting a dependency. Trigger on "Koin", "inject", "DI module", "koinViewModel", "startKoin", "initKoin", "single/factory/viewModel".
---

# ComposeNews DI (Koin 4)

> Root `AGENTS.md` overrides this skill.

Koin replaced Hilt; there is no Hilt, Dagger or `@Inject` anywhere. Definitions are plain constructor calls with `get()`, no annotations and no `singleOf`/`viewModelOf` reflection-style helpers except `workerOf`.

## One Koin module per Gradle module

Each module exposes a top-level `val …Module = module { }` in its `di` package:

| Koin module | Gradle module | Provides |
|---|---|---|
| `dispatcherModule` | `core:base` | `single<DispatcherProvider> { PlatformDispatcherProvider() }` |
| `remoteDatasourceModule` | `data:market-remote` | `single<HttpClient>`, `factory<MarketsApi>`; needs an `HttpClientEngine` |
| `remoteDatasourceIosModule` | `data:market-remote` (`iosMain`) | `single<HttpClientEngine> { Darwin.create() }` |
| `localDatasourceModule` | `data:market-local` | `factory<MarketDao>`; needs a `MarketDatabase` |
| `localDatasourceAndroidModule` / `localDatasourceIosModule` | `data:market-local` (`androidMain` / `iosMain`) | `single<MarketDatabase>` |
| `dataModule` | `data:market-repository` | `single<MarketRepository> { MarketRepositoryImpl(get(), get()) }` |
| `domainModule` | `domain:market` | one `factory` per use case |
| `syncModule` | `core:sync` (`androidMain` and `iosMain`, same name) | `SyncScheduler`; Android also `workerOf(::SyncWorker)` |
| `marketListModule` | `feature:marketlist:presentation` | `viewModel { MarketListViewModel(...) }`, `viewModel { FavoriteListViewModel(...) }` |
| `marketDetailModule` | `feature:marketdetail:presentation` | `viewModel { MarketDetailViewModel(...) }` |

A common module that needs a platform object (`Context`, an engine, a driver) leaves it out and says so in a KDoc line; the platform module or the app provides it.

## Scopes

- `single`: stateful or shared objects. `MarketRepositoryImpl` must stay `single`, because `syncMarketList()` shares one in-flight request between callers. The `HttpClient` and `MarketDatabase` are `single`.
- `factory`: stateless objects (use cases, `MarketsApi`, `MarketDao`).
- `viewModel { }` (from `koin-core-viewmodel`, usable in `commonMain`) for ViewModels. On Android they live in the screen's `ViewModelStoreOwner`; on iOS `get()` returns a new one and `ViewModelOwner` keeps it alive (see **composenews-presentation-mvi**).

```kotlin
val marketDetailModule =
    module {
        viewModel { MarketDetailViewModel(get(), get(), get(), get(), get()) }
    }
```

## Wiring the apps

**Android phone app** (`ComposeNewsApplication`): `startKoin` with `androidContext`, `workManagerFactory()`, then the module list plus the flavor's `backendModules` (`remoteDatasourceModule` and its `HttpClientEngine`: OkHttp + Chucker in `live`, `FixtureMarketsEngine` in `fixture`). After `startKoin` it calls `getKoin().get<SyncScheduler>().schedule()`.

- WorkManager: the app implements `Configuration.Provider` with Koin's `WorkerFactory`, and the manifest removes the default initializer (`tools:node="remove"`). `SyncWorker` is a `KoinComponent` that injects `SyncMarketListUseCase` with `by inject()`.
- `app-watch` (`ComposeNewsWearApplication`) and `app-tv` (`ComposeNewsTvApplication`) start Koin with the shared modules plus `appWatchModule` / `appTvModule`, which supply a plain OkHttp engine (and Wear's `MainViewModel`). They don't load `syncModule`. Adding a shared module means adding it there too if those apps use it.

**iOS** (`shared/src/iosMain/.../Koin.kt`): `initKoin()` starts Koin with the common modules plus `localDatasourceIosModule` and `remoteDatasourceIosModule`, then schedules the sync. Swift calls it once at launch (Swift sees `doInitKoin()`, wrapped in `iosApp/iosApp/Koin.swift`). ViewModels reach Swift through typed factories, never through `UnidirectionalViewModel` (Swift would see `state` as `Any`):

```kotlin
fun marketListViewModel(): MarketListViewModel = KoinPlatform.getKoin().get()
```

A new screen's ViewModel needs a factory here and a `ScreenModel` convenience init in `iosApp/iosApp/ScreenModel.swift`.

## Compose

Screens get their ViewModel in the `…Route` composable with `koinViewModel()` (`org.koin.compose.viewmodel`):

```kotlin
val (state, event) = use(viewModel = koinViewModel<MarketListViewModel>())
```

The phone app and its feature modules depend on `koin-compose-viewmodel`; `app-watch` and `app-tv` still declare `koin-androidx-compose` as well, but import `koinViewModel` from the same `org.koin.compose.viewmodel` package.

`ListWithDetailScreen` creates one `MarketDetailViewModel` and passes it to both the detail pane and the Market Data pane, so they share state; keep that when touching the panes.

## Tests

- Unit tests don't start Koin: build the ViewModel or repository by hand with fakes (`FakeMarketRepository`, `TestDispatcherProvider`).
- `data:market-remote` has `RemoteDatasourceModuleTest` in `androidHostTest` that resolves the module; add a similar check for a new module with platform holes.
- `app`'s instrumented tests swap the graph: `TestApplication` starts Koin with `testModule` (`app/src/androidTest/.../TestModule.kt`), which binds `FakeMarketRepository` and `TestDispatcherProvider`. A new use case or ViewModel needs a line there too.

## Checklist: a new dependency

1. Constructor-inject it; no service locators except `KoinComponent` in `SyncWorker`.
2. Add the definition to its Gradle module's Koin module, with the right scope.
3. Make sure every app that reaches it loads that Koin module: `ComposeNewsApplication`, `initKoin()`, Wear/TV if used, and `testModule`.
