---
name: composenews-compose-components
description: |
  Jetpack Compose UI in ComposeNews (Android only, Material 3 Expressive): ComposeNewsTheme and tokens in library:designsystem, shared components (MarketRow, PriceChart, ConnectedButtonGroup, StatePane, SkeletonBlock, TopMoverCard), formatting helpers, adaptive panes, previews, stability, and the TV/Wear themes. Use whenever building or changing a composable, screen layout, theme token, empty/error/loading state, or preview. Trigger on "composable", "screen UI", "design system", "theme", "color", "MarketRow", "StatePane", "preview", "Material 3", "redesign".
---

# ComposeNews Compose Components

> Root `AGENTS.md` overrides this skill.

Compose is Android only (`app`, `app-watch`, `app-tv`, `feature:*:ui`, `core:ui`, `library:*`). iOS is SwiftUI with Liquid Glass in `iosApp/`; there is no Compose Multiplatform, so never add Compose to a KMP module. The design is the #389 redesign: mockups in `documentation/redesign/index.html`, tokens in `documentation/redesign/tokens.json`.

## Theme and tokens (`library:designsystem/theme`)

- Wrap every screen, preview and test in `ComposeNewsTheme { }`. `dynamicColor` defaults to `false` on purpose: dynamic color would replace the crimson brand scheme.
- Colors: `MaterialTheme.colorScheme` roles from `Color.kt`; roles Material has no slot for come from `MaterialTheme.extendedColors` (`trendUp`, `trendDown`, `trendUpContainer`, `onTrendUpContainer`, `favoriteOn`, `favoriteOff`, `chartLine`). Never hard-code a hex color in a screen.
- Type: `Typography` uses `RobotoFlex` (`res/font/roboto_flex.ttf`). Prices and percentages use `style.tabularNums()` so digits don't jump.
- Shapes: `Shapes`, and `groupedRowShape(index, count)` for the first, middle and last rows of a grouped list.
- TV and Wear have their own themes: `ComposeNewsTvTheme` (dark only, built from the phone theme, `app-tv:ui`) and `ComposeNewsWearTheme` (`app-watch:ui`).

## Shared components (`library:designsystem/component`)

Reuse these before writing a new one:

| Component | Use |
|---|---|
| `MarketRow`, `MarketLogo`, `TrendChange` | a market in a list (logo, symbol, name, `Sparkline`, price, 24h change, favorite toggle, `selected` for the pane beside the detail) |
| `TopMoverCard` | the biggest 24h gainer above the list |
| `PriceChart` | the detail chart with gridlines, labels and a scrub tooltip (`scrubbable = false` on Wear) |
| `ConnectedButtonGroup` | single-choice connected buttons: market filters (48 dp, icons) and chart ranges (40 dp) |
| `SortMenuButton` | the sort menu |
| `StatTile` | one Market Data value |
| `FavoriteFab`, `FavoriteToggleButton` | the detail favorite action (FAB, or a header button inside a pane) |
| `StatePane`, `StatePaneButton`, `SyncErrorPane`, `EmptyFavoritesPane` | empty, error and rate-limited screens; no Lottie anywhere |
| `SkeletonBlock`, `Modifier.shimmerEffect()` | loading placeholders |
| `DismissBackgroundSwipe` | behind a Favorites row swiped to remove |

Formatting lives in `Format.kt`: `formatPrice`, `formatUsdPrice`, `formatPercent`, `formatCompactUsd`, `formatChartTime`, `formatRetry`. iOS has its own `Format.swift` with the same rules; change both together.

## Screens

- Each screen is a `…Route` (ViewModel, effects, navigation callbacks) and a stateless `…Screen(state, callbacks)`; see **composenews-presentation-mvi**.
- Switch on `LoadableData` for the four states: skeleton rows while `Initial`/`Loading`, `SyncErrorPane` or `StatePane` on `Error`, content on `Loaded`. `LoadableComponent` (`core:ui`) does the same `when`.
- `MarketListScreen` calls `ReportDrawnWhen { … }` once the list is `Loaded` or `Error`, which the startup benchmark measures; keep it when restructuring the screen.
- One-off messages come from state, not effects: `state.syncError?.let { LaunchedEffect(it) { snackbarHostState.showSnackbar(errorViewMapper(it)); onSyncErrorShown() } }`.
- Pull to refresh is Material 3 `PullToRefreshBox`; Expressive components come from `material3` 1.5 (`ContainedLoadingIndicator`, button groups), which the catalog pins ahead of the BOM.

## Adaptive layout

The phone app adapts from phone to desktop: `NavigationSuiteScaffold` (bar or wide rail) in `ComposeNewsApp`, and `NavigableListDetailPaneScaffold` with an extra pane in `ListWithDetailScreen` (`library:navigation`). Screens take `inPane` / `selectedMarketId` / `showMarketData` parameters instead of reading window sizes themselves. See **composenews-navigation**.

The coin logo is a shared element between list and detail through `LocalSharedTransitionScope` and `LocalAnimatedVisibilityScope`; pass `shared = false` to `MarketLogo` for a second copy on screen (shared keys must be unique).

## Accessibility

- Icon-only buttons get a `contentDescription` that says the action (`"Expand navigation"`, `Remove {name} from favorites`); decorative icons get `null`.
- `MarketRow` with a swipe action also exposes `onRemove` as a semantics action, so screen readers don't need the swipe.

## Previews and stability

- `@ThemePreviews` (light and dark) for components, `@DevicesPreviews` (phone, foldable, tablet, desktop) for whole screens, both in `designsystem/preview`. Screen previews take states from a `PreviewParameterProvider` (`MarketListStateProvider`).
- KMP modules are built without the Compose compiler, so their types are declared stable in `compose-stability.conf` (`MarketModel`, `LoadableData<_>`, each contract `State`, `MarketChart`, `MarketDetail`). A new state class or model that a composable takes must be added there, and lists in state stay `PersistentList`.

## Strings

UI strings on Android are English literals in the composables today (no `stringResource` calls; the `strings.xml` files hold little more than the app name); iOS strings live in `Localizable.xcstrings`. Tests match these literals (`"No favorites yet"`), so change the test with the text.
