---
name: composenews-navigation
description: |
  Navigation in ComposeNews: Navigation 3 (NavKey, NavDisplay, entryProvider) for the phone app's tabs in library:navigation and app, the list/detail/extra pane scaffold in ListWithDetailScreen, cross-feature callbacks, the androidx.navigation graph of the Wear app (app-watch:navigation), the TV tabs, and iOS TabView/NavigationSplitView. Use whenever adding a destination or tab, opening a screen from another feature, changing back behaviour, or touching panes. Trigger on "navigation", "add a route", "destination", "NavKey", "NavDisplay", "back stack", "navigate to detail", "pane", "nav graph".
---

# ComposeNews Navigation

> Root `AGENTS.md` overrides this skill.

There are four navigation setups, one per app. Feature UI modules never navigate themselves: their `…Route` composables take callbacks (`onNavigateToDetailScreen`, `onOpenFavorites`, `onBrowseMarkets`, `onBack`) and the app or `library:navigation` decides what they do. `library:navigation` depends on the `feature:*:ui` modules, never the other way round.

## Phone app: Navigation 3 for the tabs

Top-level destinations are `NavKey`s in `library:navigation`:

```kotlin
sealed interface Destinations : NavKey {
    @Serializable
    data object MarketListScreen : Destinations

    @Serializable
    data object FavoriteMarketScreen : Destinations
}
```

`ComposeNewsApp` (`app`) owns the back stack and the tab bar:

- `backStack = remember { mutableStateListOf<Destinations>(Destinations.MarketListScreen) }`; switching tabs clears it and adds the new tab, so back never walks through old tabs.
- `NavDisplay(backStack, onBack = { backStack.removeLastOrNull() }, entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()), entryProvider = entryProvider { entry<Destinations.MarketListScreen> { … } … })`.
- Each entry renders `ListWithDetailScreen(navigator, showFavorite, onSwitchTab)`; the tab items are `BottomNavItem`s in a `NavigationSuiteScaffold` (bar on phones, wide rail from 600 dp, expanded rail at 1200–1440 dp).

A new top-level destination: add a `@Serializable` member to `Destinations`, an `entry<…>` in `NavigationContent`, and a `BottomNavItem` if it is a tab.

## Phone app: list, detail and extra panes

Opening a market is **not** a Navigation 3 destination. `ListWithDetailScreen` (`library:navigation/graph`) uses Material 3 adaptive `NavigableListDetailPaneScaffold` with a `ThreePaneScaffoldNavigator<String>` (the market id is the content key):

- The list pane shows `MarketListRoute` or `FavoriteListRoute`; the detail pane shows `MarketDetailRoute` for `selectedMarket`, or `MarketDetailPlaceholder`; the extra pane (desktop widths, from 1344 dp of content) shows `MarketDataCard` and `FavoritesCardRoute`.
- `openDetail(market)` stores `selectedMarket` and calls `navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, market.id)`. Back on a phone is `navigator.navigateBack()`; beside the list (`inPane`) the detail has no back button.
- `selectedMarket` survives process death through `rememberSaveable(stateSaver = MarketModelSaver)`; the navigators are created in `ComposeNewsApp` (one per tab) so they outlive tab switches. A `LaunchedEffect` steps a navigator left on Detail back to the list when the selection is gone.
- `marketPaneDirective(contentWidth)` decides how many panes fit; `isListPaneHidden` hides the navigation bar while a phone shows the detail full screen.
- The detail and Market Data panes share one `MarketDetailViewModel` created here.

## Wear OS: androidx.navigation graph (`app-watch`)

The Wear app still uses the string-route `androidx.navigation` API with Wear's `SwipeDismissableNavHost` (swipe right is back):

- Routes: `Destinations` in `app-watch:navigation/graph` (`"market_list_screen"`, `"market_detail_screen"`). Not the phone's `Destinations`; same name, different package (`ir.composenews.appwatch.navigation.graph`).
- Graph pieces: `NavGraphBuilder.wearMarketList(onMarketSelected)` and `NavGraphBuilder.wearMarketDetail(uiState)` with `androidx.wear.compose.navigation.composable`; `ComposeNewsWearNavHost` (`app-watch:app`) assembles them.
- The selected market is not a route argument: `MainActivity` sends `MainContract.Event.SetMarket(market)` to `MainViewModel` and then navigates; the detail reads it from `MainContract.State`.
- Keep Wear on this API unless asked to migrate it; don't mix Navigation 3 into it.

## Android TV (`app-tv`)

No navigation library: `ComposeNewsTvApp` switches on a `rememberSaveable` `TvTab` (`Markets` / `Favorites`) picked in a tv-material3 `TabRow` (`TvTabs`).

## iOS (`iosApp`)

SwiftUI navigation in `RootView.swift`: a `TabView` with Markets and Favorites tabs, each a `MarketSplitView` around a `NavigationSplitView` (a stack on iPhone, both panes on iPad). The selection is the market id (`selectedID`), not the `MarketModel`, since a sync replaces the model; a market that leaves the list closes its detail. It mirrors the Android behaviour but shares no navigation code; shared state comes from the KMP ViewModels.

## Checklist: a new screen reachable from a list

1. The screen's `…Route` takes callbacks for every way out; no navigation calls inside the feature module.
2. Phone: decide whether it is a tab (`Destinations` + `entry<…>`) or a pane inside `ListWithDetailScreen`.
3. Wear and TV: add it only if the feature belongs there; Wear needs a `NavGraphBuilder` extension and a route.
4. iOS: add the SwiftUI destination in `RootView.swift`.
5. Instrumented check: `app`'s `MainActivityTest` clicks through the tabs; extend it for a new tab.
