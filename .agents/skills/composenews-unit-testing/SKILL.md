---
name: composenews-unit-testing
description: |
  Unit tests in ComposeNews: Kotest 6 StringSpec in commonTest (run on the JVM and the iOS simulator), hand-written fakes (FakeMarketRepository in core:testing, FakeMarketsApi/FakeMarketDao next to their tests), Turbine for flows, TestDispatcherProvider and MainCoroutineListener, Ktor MockEngine for real responses, shared DAO checks, Konsist rules and Swift Testing in iosApp. Use whenever writing or reviewing a ViewModel, repository, mapper, use case, DAO or formatter test, adding a fake, or deciding where a test goes. Trigger on "unit test", "Kotest", "StringSpec", "fake", "Turbine", "test the ViewModel", "commonTest", "iosSimulatorArm64Test", "Konsist".
---

# ComposeNews Unit Testing

> Root `AGENTS.md` overrides this skill.

Compose screen tests are in **composenews-ui-testing**.

## Stack

- **Kotest 6** (`StringSpec`, matchers like `shouldBe`, `shouldBeInstanceOf`). No JUnit 5 annotations; JUnit 4 only for Robolectric.
- **Hand-written fakes.** No MockK (it doesn't run on Kotlin/Native and was removed in #373) and no Mockito.
- **Turbine** (`flow.test { awaitItem() }`) for flows and state sequences.
- **kotlinx-coroutines-test** through `core:testing`: `TestDispatcherProvider`, `MainCoroutineListener`.

## Where tests go

| What | Source set | Runs with |
|---|---|---|
| Shared code (ViewModels, repository, mappers, use cases, ordering, `MarketModel`) | `src/commonTest` of the KMP module | `./gradlew :module:test` (JVM, Kotest JUnit 5 runner) and `./gradlew iosSimulatorArm64Test` (iOS simulator) |
| Code that needs the Android runtime (Room with `AndroidSQLiteDriver`, Koin with OkHttp) | `src/androidHostTest` | `:module:test` (Robolectric on JUnit 4, or Kotest) |
| iOS-only code | `src/iosTest` | `iosSimulatorArm64Test` |
| Android-only modules (`library:designsystem` formatters and chart maths) | `src/test` | `:module:test` (Kotest on the JUnit Platform) |
| Swift glue (`ScreenModel`, `Format.swift`) | `iosApp/iosAppTests` (Swift Testing, hosted by the app) | `xcodebuild test` / Xcode |

The `kmp.library` convention plugin applies KSP and the `io.kotest` plugin only to modules with `src/commonTest`, and registers `test` to run the host tests, so `./gradlew test` covers every KMP module. `iosSimulatorArm64Test` needs an iOS simulator runtime; if none is installed, don't download one: run the JVM tests and say the iOS run is left to CI's `ios` job.

## Naming

Kotest test names are sentences in Given/When/Then form:

```kotlin
"Given stored markets, When OnGetMarketList fires, Then it syncs and shows them by market cap with the top mover" { … }
```

Robolectric/JUnit 4 methods use `givenX_whenY_thenZ`.

## ViewModel tests

Build the ViewModel by hand with real use cases over `FakeMarketRepository`, and share one scheduler between `Dispatchers.Main` and the injected dispatchers:

```kotlin
class FavoriteListViewModelTest : StringSpec({
    val dispatcherProvider = TestDispatcherProvider()
    lateinit var repository: FakeMarketRepository
    lateinit var viewModel: FavoriteListViewModel

    extensions(MainCoroutineListener(dispatcherProvider.testScheduler))

    beforeEach {
        repository = FakeMarketRepository()
        viewModel = FavoriteListViewModel(
            GetFavoriteMarketListUseCase(repository),
            ToggleFavoriteMarketListUseCase(repository),
            dispatcherProvider,
        )
    }

    "Given a favorite, When OnFavoriteClick fires, Then it is toggled" {
        viewModel.event(FavoriteListContract.Event.OnFavoriteClick(buildMarketModel(isFavorite = true)))

        repository.toggled.single().id shouldBe "btc"
    }
})
```

- `TestDispatcherProvider` uses `UnconfinedTestDispatcher`, so most effects have run by the time `event(...)` returns; read `viewModel.state.value` directly. Use Turbine (`viewModel.state.test { … }`) when the order of intermediate states matters (Loading before Loaded, a countdown).
- Swap a fake's answer per test: `repository.sync = { Resource.Error(Errors.RateLimited(30)) }`, `repository.marketList = { flowOf(markets) }`. Hold an answer back with a `CompletableDeferred` to test the in-between state.
- Assert on what the fake recorded: `syncCalls`, `favoriteListCalls`, `toggled`, `chartCalls`, `detailCalls`.
- Cover the ViewModel's own rules, not just the happy path: idempotent load events, a stale response arriving after a newer request, the 429 countdown, errors with and without stored data.

## Fakes

- `FakeMarketRepository` (`core:testing`, `commonMain`) is shared by the ViewModel tests and `app`'s instrumented `testModule`. Each method is a swappable lambda plus a call record. Extend it when `MarketRepository` grows.
- Fakes used by one module live next to its tests: `FakeMarketsApi` and `FakeMarketDao` in `data/market-repository/src/commonTest/.../Fakes.kt`.
- Fixtures: `buildMarketModel(...)` (`core:testing/fixture`); local helpers in the spec for anything else.
- For code that reads a real `HttpResponse` (status, `Retry-After`), build one with Ktor's `MockEngine`, as `MarketRepositoryImplTest` does, rather than faking `HttpResponse`.

## Database tests

DAO behaviour is written once in `data/market-local/src/commonTest/.../MarketDaoChecks.kt` as `suspend fun MarketDao.check…()` functions with an `expect fun inMemoryMarketDatabase()`. `MarketDaoTest` (Robolectric, `androidHostTest`) and `MarketDaoSpec` (Kotest, `iosTest`) provide the `actual` and run every check. A new DAO rule adds a check there and a line in both runners. Migrations are tested in `MarketDatabaseMigrationTest`; the legacy SQLDelight import in `LegacyImportTest`.

## Architecture tests (`konsist`)

`./gradlew :konsist:test`: `KonsistKmpTest` (no `androidx.compose.*` or `android.*` imports in any `commonMain`) and `KonsistUseCaseTest` (classes in `domain:market`'s `use_case` package end in `UseCase`, are public and have exactly one public `operator fun invoke`). Each rule also asserts its scope isn't empty, so a renamed module can't make it pass vacuously.

## Commands

```bash
./gradlew :feature:marketlist:presentation:test   # one module
./gradlew test                                     # all JVM unit tests
./gradlew :konsist:test                            # architecture rules
./gradlew iosSimulatorArm64Test                    # commonTest + iosTest on the iOS simulator (needs a runtime;
                                                   # -PiosSimulatorDevice=<udid> picks the simulator)
```

Afterwards, stop the Gradle daemons as the `gradle-ram-cleanup` rule says.
