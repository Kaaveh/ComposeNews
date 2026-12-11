---
name: composenews-ui-testing
description: |
  Compose UI tests in ComposeNews: Robolectric screen tests on JUnit 4 in feature:*:ui/src/test (run by ./gradlew test through the vintage engine), instrumented tests in src/androidTest with app's TestApplication and Koin testModule, node selection by text and content description, and the baseline profile and startup benchmarks. Use whenever writing or reviewing a Compose screen test, an instrumented test, or deciding between Robolectric and a device. Trigger on "UI test", "Compose test", "Robolectric", "createComposeRule", "androidTest", "instrumented test", "screen test", "benchmark".
---

# ComposeNews UI Testing

> Root `AGENTS.md` overrides this skill.

UI tests cover Android Compose only. SwiftUI views have no UI tests; the iOS glue is unit-tested in `iosApp/iosAppTests` (see **composenews-unit-testing**).

## Which kind

| Kind | Where | Runner | Runs with |
|---|---|---|---|
| **Screen test** (default) | `feature:*:ui/src/test` | Robolectric + JUnit 4 (`@RunWith(RobolectricTestRunner::class)`, `@Config(sdk = [35])`), `createComposeRule()` | `./gradlew :feature:marketlist:ui:test`, part of `./gradlew test` and CI |
| Instrumented screen test | `feature:*:ui/src/androidTest` | `createAndroidComposeRule<ComponentActivity>()` | `connectedAndroidTest` on a device or emulator |
| App flow test | `app/src/androidTest` | `MainActivityTest` with the real `MainActivity` and a fake data layer | `./gradlew :app:connectedLiveDebugAndroidTest` |
| Startup benchmark / baseline profile | `baselineprofile` | Macrobenchmark against `app`'s `fixture` flavor | on a device |

Write a Robolectric screen test first: it runs on the JVM in CI. Robolectric tests stay on JUnit 4 because Kotest has no Robolectric runner here; the module adds `junit-vintage-engine` (`testRuntimeOnly`) so the JUnit Platform runs them. Device tests need an emulator or phone: if none is available, don't download a system image (the `no-large-downloads` rule); say the device run is left open.

## Screen tests

Call the stateless `…Screen` with a hand-built `State` and record callbacks in local variables. No ViewModel, no Koin:

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MarketListScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun givenLoadedMarkets_whenFavoriteIconClicked_thenFavoriteCallbackInvoked() {
        val market = buildMarketModel()
        var clickedMarket: MarketModel? = null
        composeTestRule.setContent {
            MarketListScreen(
                state = MarketListContract.State(marketList = LoadableData.Loaded(persistentListOf(market))),
                onNavigateToDetailScreen = {},
                onFavoriteClick = { clickedMarket = it },
                onRefresh = {},
            )
        }
        composeTestRule.onNodeWithContentDescription("Add Bitcoin to favorites").performClick()
        assertEquals(market, clickedMarket)
    }
}
```

- Fixtures come from `core:testing` (`buildMarketModel(...)`, added with `testImplementation(projects.core.testing)`).
- Cover every `LoadableData` state the screen renders (skeleton, `StatePane` / `SyncErrorPane`, content), each callback, and state-driven variants (`inPane`, `selectedMarketId`, `retryInSeconds`, rate-limited vs plain error).
- Name methods `givenX_whenY_thenZ`.

## Finding nodes

Text first, then content description, then a test tag only when neither exists:

- `onNodeWithText("No favorites yet")`: UI strings are English literals in the composables, so tests use the same literals. Change the test with the text.
- `onNodeWithContentDescription("Add Bitcoin to favorites")`, `"Back to markets"`, `"Down 25.00 %"`: icon buttons and trend chips carry descriptions that say the action or value; testing them also checks accessibility.
- Test tags only for what has no text or description: the chart canvas (`MARKET_DETAIL_CHART_TEST_TAG`, an `internal const` next to the composable) and the instrumented pull-to-refresh test.

## Instrumented tests in `app`

- `InstrumentationTestRunner` (set as `testInstrumentationRunner`) swaps the app for `TestApplication`, which starts Koin with `testModule`: `FakeMarketRepository`, real use cases, `TestDispatcherProvider` and the three ViewModels. A new use case or ViewModel needs a line there.
- `MainActivityTest` grants `POST_NOTIFICATIONS` with `GrantPermissionRule` and clicks through the tabs (`"Favorites"` → `"No favorites yet"`).
- The app has `live` and `fixture` flavors (`backend` dimension): instrumented tasks include the flavor (`connectedLiveDebugAndroidTest`).

## Benchmarks and the baseline profile

`baselineprofile` (its own `fixture` flavor, `targetProjectPath = ":app"`, connected devices) drives `app`'s `fixture` build, whose `FixtureMarketsEngine` serves fixed JSON, so runs are deterministic. `StartupBenchmarks` measures time to full display, which `MarketListScreen` reports through `ReportDrawnWhen`. Keep that call, and keep fixture data in step when the list needs new fields.
