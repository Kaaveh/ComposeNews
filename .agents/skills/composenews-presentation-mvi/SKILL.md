---
name: composenews-presentation-mvi
description: |
  MVI presentation layer in ComposeNews: Contract interfaces (State, Event) on UnidirectionalViewModel, BaseViewModel and DispatcherProvider (core:base), shared KMP ViewModels in feature:*:presentation, MarketModel UI model, the Route/Screen split with use() on Android, and ScreenModel on iOS. Use whenever creating or reviewing a ViewModel, contract, screen state, event, or the glue between a ViewModel and Compose or SwiftUI. Trigger on "add a ViewModel", "new screen", "MVI", "state", "event", "contract", "Route", "ScreenModel", "process death".
---

# ComposeNews Presentation (MVI)

> Root `AGENTS.md` overrides this skill.

ViewModels are shared: they live in `feature:*:presentation` `commonMain` (no Compose, no `android.*`) and both apps use the same instance type. Android renders their state with Compose, iOS with SwiftUI.

## Contract

One interface per screen, `<Screen>Contract`, extending `UnidirectionalViewModel<Event, State>` (`core:base`) and nesting the screen's types:

```kotlin
interface FavoriteListContract :
    UnidirectionalViewModel<FavoriteListContract.Event, FavoriteListContract.State> {
    data class State(
        val favoriteList: LoadableData<PersistentList<MarketModel>> = LoadableData.Initial,
        val sort: Sort = Sort.Name,
    ) {
        /** For the `5 saved` subtitle. */
        val count: Int
            get() = favoriteList.data?.size ?: 0
    }

    enum class Sort { Name, Price, Change24h }

    sealed class Event {
        data object OnGetFavoriteList : Event()
        data class OnSortSelect(val sort: Sort) : Event()
        data class OnFavoriteClick(val market: MarketModel) : Event()
    }
}
```

- **State:** one immutable `data class` with defaults for everything. Loading parts are `LoadableData<T>` (see **composenews-error-handling**). Lists are `PersistentList` (kotlinx.collections.immutable) so Compose treats them as stable. Values derived from state are getters on `State` (`header`, `rangeChange`, `count`), which both platforms read.
- **Event:** a `sealed class` of user intents, named `On…` (`OnRefresh`, `OnFilterSelect`, `OnChartRangeSelect`). The existing ones also include load triggers (`OnGetMarketList`, `SetMarket`, `GetMarketChart`).
- **No one-off effect channel.** Navigation is a callback the UI handles itself. Something the UI must show once is state that the UI clears with an event: `MarketListContract.State.syncError` plus `Event.OnSyncErrorShown`.

## ViewModel

```kotlin
class FavoriteListViewModel(
    private val getFavoriteMarketListUseCase: GetFavoriteMarketListUseCase,
    private val toggleFavoriteMarketListUseCase: ToggleFavoriteMarketListUseCase,
    dispatcherProvider: DispatcherProvider,
) : BaseViewModel(dispatcherProvider), FavoriteListContract {

    private val mutableState = MutableStateFlow(FavoriteListContract.State())
    override val state: StateFlow<FavoriteListContract.State> = mutableState.asStateFlow()

    override fun event(event: FavoriteListContract.Event) = when (event) {
        is FavoriteListContract.Event.OnGetFavoriteList -> getFavoriteList()
        is FavoriteListContract.Event.OnSortSelect -> { mutableState.update { it.copy(sort = event.sort) }; publish() }
        is FavoriteListContract.Event.OnFavoriteClick -> onFavoriteClick(event.market)
    }

    private fun onFavoriteClick(market: MarketModel) {
        viewModelScope.launch { onIO { toggleFavoriteMarketListUseCase(market.toMarket()) } }
    }
}
```

- Constructor takes use cases (never the repository) and a `DispatcherProvider`; it extends `BaseViewModel(dispatcherProvider)` for `onIO` / `onBg` / `onUI` and implements the contract. Koin builds it with `viewModel { … }` (see **composenews-di-koin**).
- Update state only with `mutableState.update { it.copy(...) }`.
- **The ViewModel outlives the screen** (tab switches, pane changes), so load events are idempotent: `OnGetMarketList` starts observing once (`if (observeJob != null) return`) and later calls do nothing; `SetMarket` keeps a chart or detail that belongs to the same market and resets them for a new one.
- Keep a `Job` per stream and cancel the old one before starting another (`chartJob`, `detailJob`, `favoriteObserverJob`), so a slow answer for an earlier request can't overwrite a newer one.
- Filtering and sorting happen here, in plain functions next to the ViewModel (`MarketListOrdering.kt`: `filteredAndSorted`, `topMover`, `sortedFor`), so both platforms show the same order. Keep the unfiltered list in a private field and re-publish on every change.
- Heavy mapping runs on `dispatcherProvider.bg` (`flowOn`), writes on `onIO { }`.

## UI model

`MarketModel` (`core:uimarket`, KMP, `@Serializable`) is what state exposes; map with `Market.toMarketModel()` and back with `MarketModel.toMarket()`. Presentation-only values derived from it are properties on it (`isTrendingUp7d`). Number formatting is per platform: `Format.kt` in `library:designsystem` and `Format.swift` in `iosApp`.

## Android: Route and Screen (`feature:*:ui`)

```kotlin
@Composable
fun FavoriteListRoute(
    onNavigateToDetailScreen: (market: MarketModel) -> Unit,
    onBrowseMarkets: () -> Unit,
    selectedMarketId: String? = null,
) {
    val (state, event) = use(viewModel = koinViewModel<FavoriteListViewModel>())
    LaunchedEffect(key1 = Unit) { event.invoke(FavoriteListContract.Event.OnGetFavoriteList) }
    FavoriteMarketListScreen(state = state, /* lambdas that call event.invoke(...) */)
}
```

- `…Route`: gets the ViewModel with `koinViewModel()`, unpacks it with `use()` (`core:ui`, `collectAsStateWithLifecycle` under the hood), sends the load event in a `LaunchedEffect`, and passes navigation callbacks through.
- `…Screen`: stateless; takes `state` and one lambda per action, with defaults where a caller may not care. Tests and previews call it directly with a hand-built `State`; previews take states from a `PreviewParameterProvider` (`MarketListStateProvider`, `MarketDetailStateProvider`).
- Process death: no `SavedStateHandle`. ViewModel state is rebuilt from Room or the network; the selected market survives in `rememberSaveable(stateSaver = MarketModelSaver)` in `ListWithDetailScreen`.

## iOS: ScreenModel (`iosApp`)

`ScreenModel<State, Event>` (`iosApp/iosApp/ScreenModel.swift`) is an `@Observable` owner of one ViewModel: it takes the typed factory from `shared` (`marketListViewModel()`), mirrors `state` from the SKIE `StateFlow`, forwards `send(_:)` to `event(event:)`, and clears the ViewModel through `ViewModelOwner` when it is released. Swift switches over sealed classes with `onEnum(of:)` and sends events like `model.send(MarketListContractEvent.OnSyncErrorShown.shared)`.

## Checklist: a new screen

1. `<Screen>Contract` and `<Screen>ViewModel` in a `feature:*:presentation` `commonMain`; register it in that module's Koin module.
2. Kotest + Turbine spec for the ViewModel in `commonTest` (see **composenews-unit-testing**).
3. Android: `…Route` + `…Screen` in the matching `feature:*:ui` module, a preview provider, and a Robolectric screen test (see **composenews-ui-testing**); hook it into navigation (see **composenews-navigation**).
4. iOS: a typed factory in `shared/src/iosMain/.../Koin.kt`, a `ScreenModel` convenience init and typealias, and the SwiftUI view; add the line to `app`'s `testModule` too.
