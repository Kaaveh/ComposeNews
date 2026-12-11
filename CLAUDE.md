# ComposeNews — Claude Code Guide

## Project Overview

ComposeNews is a production-ready Android crypto application demonstrating modern Android development best practices. It follows **MVI + Clean Architecture** with a multi-module structure organized by feature and layer. The project is actively migrating toward **Kotlin Multiplatform (KMP)**.

- **Min SDK**: 24 (Android 7.0; Material3 1.5 needs it) | **Target SDK**: 36 (Android 15)
- **Language**: Kotlin 2.x | **UI**: Jetpack Compose
- **Java toolchain**: 17+

## Module Structure

| Module | Purpose |
|--------|---------|
| `app` | Main Android application entry point |
| `app-watch` | Wear OS companion app |
| `app-tv` | Android TV app |
| `feature:marketlist:presentation` | Markets and Favorites ViewModels, contracts, Koin module (KMP, no Compose) |
| `feature:marketlist:ui` | Markets and Favorites list screens (Compose) |
| `feature:marketdetail:presentation` | Market detail ViewModel, contract, Koin module (KMP, no Compose) |
| `feature:marketdetail:ui` | Market detail screen (Compose, Coil) |
| `domain:market` | Business logic and use cases |
| `data:market-repository` | Repository implementations (Koin DI) |
| `data:market-remote` | Remote data source (Ktor) |
| `data:market-local` | Local data source (Room KMP) |
| `core:base` | Base ViewModels, `LoadableData`, dispatchers (KMP) |
| `core:sync` | Data sync: common `SyncScheduler`, WorkManager on Android (KMP) |
| `core:network:ktor` | Ktor HTTP client configuration |
| `core:uimarket` | `MarketModel` UI model and its mappers (KMP) |
| `core:ui` | Android Compose helpers: `use()`, `LoadableComponent`, `MarketModelSaver`, preview data |
| `core:extensions` | Kotlin extension functions |
| `core:testing` | Shared test fixtures and Kotest (KMP) |
| `library:designsystem` | Material 3 Expressive design system: `ComposeNewsTheme`, tokens, Roboto Flex, icons, shared components (`MarketRow`, `PriceChart`, `ConnectedButtonGroup`, `StatePane`) |
| `library:navigation` | Navigation utilities |
| `konsist` | Architecture consistency (Konsist) tests |
| `shared` | iOS umbrella framework `Shared` (iOS targets only, SKIE): `initKoin()`, ViewModel factories, `ViewModelOwner` |
| `iosApp/` | SwiftUI app (iOS 26+, `iosApp.xcodeproj`; a build phase runs `:shared:embedAndSignAppleFrameworkForXcode`; signing team and `JAVA_HOME` go in the gitignored `iosApp/Configuration/Local.xcconfig`): Markets/Favorites `TabView`, list/detail `NavigationSplitView`, `MarketListView`/`FavoriteListView`/`MarketDetailView` (Swift Charts), and `ScreenModel`, the `@Observable` owner of a screen's ViewModel. UI strings live in `Localizable.xcstrings`; Xcode's editor syncs it on build, `xcodebuild` doesn't (`xcrun xcstringstool sync` with the build's `.stringsdata`) |

KMP modules keep shared code in `commonMain` and Android-only code (`Context`, WorkManager, Room's Android driver) in `androidMain`; tests live in `commonTest`, or `androidHostTest` when they need the JVM. Konsist fails the build if any `commonMain` imports `androidx.compose.*` or `android.*`. `app`, `app-watch`, `app-tv`, the `feature:*:ui` modules, `core:ui` and `library:*` stay Android-only.

## Build System

Dependencies are managed via the **version catalog** at `gradle/libs.versions.toml`.

Module scripts apply a convention plugin from `build-logic/` (SDK levels, Java 17, test options, packaging, detekt, kotlinter), so they only hold their namespace and dependencies:
`composenews.android.application`, `composenews.android.library`, `composenews.android.library.compose`, `composenews.kmp.library` (KMP, Android, `iosArm64` and `iosSimulatorArm64` targets), `composenews.kmp.ios` (KMP, iOS targets only: `shared`), `composenews.kmp.room` (KSP + Room). `baselineprofile` (`com.android.test`) is the one module without one.

```bash
# Build
./gradlew assemble
./gradlew assembleRelease

# Compose compiler metrics (for release optimization analysis)
./gradlew assembleRelease -PenableComposeCompilerMetrics=true -PenableComposeCompilerReports=true
```

## Dependency Injection

**Koin 4.x** (migrated from Dagger-Hilt). Key points:
- Initialized in `ComposeNewsApplication.kt` via `startKoin { }`, which then calls `SyncScheduler.schedule()`
- Shared modules expose a common Koin module, plus an Android one where they need `Context` (`localDatasourceAndroidModule`, `syncModule`). Each app adds the Android modules and its own `HttpClientEngine`
- WorkManager integration uses `koin-workmanager` — the `WorkerFactory` is registered in the manifest with `tools:node="remove"` to opt out of the default factory
- Compose integration via `koin-androidx-compose`
- Prefer `single` for stateless services/repos; prefer `factory` for ViewModels and scoped objects

## Architecture

- **MVI pattern**: UI emits Intents → ViewModel reduces to State via Flows
- **Repository pattern**: data layer abstracts remote + local sources
- **Reactive**: Kotlin Coroutine Flows throughout (no LiveData)
- **Market list**: the top 250 markets, synced in one call and read from Room as a `Flow<List<Market>>`; filter and sort run in the shared ViewModel (no Paging)
- **Database**: Room KMP in `data:market-local`, on the system SQLite (`AndroidSQLiteDriver`) on Android and the bundled SQLite (`BundledSQLiteDriver`) on iOS; Android copies the legacy SQLDelight `MarketDatabase` file into `composenews.db` on first open (#360)
- **HTTP**: Ktor client (KMP-ready, replacing Retrofit)

## Design

The UI follows the #389 redesign. Mockups and tokens are in `documentation/redesign/`.

- **Native UI**: Android uses Material 3 Expressive on the AndroidX Compose BOM, iOS and iPad use Liquid Glass with SwiftUI-native components. There's no Compose Multiplatform (#356)
- **Shared first**: a behavior the design adds goes into `domain`, `data` or `feature:*:presentation` (`commonMain`) before any UI uses it, so both platforms show the same data
- **Fixed brand colors**: `ComposeNewsTheme` defaults `dynamicColor` to `false`, since dynamic color would replace the crimson scheme
- **TV and Wear**: `ComposeNewsTvTheme` (dark only, built from the phone theme) and `ComposeNewsWearTheme`
- **No Lottie**: empty and error states use `StatePane` on Android and `ContentUnavailableView` on iOS

## Testing

- **Framework**: Kotest 6.x (replacing JUnit)
- **Mocking**: hand-written fakes (`FakeMarketRepository` in `core:testing`, others next to their test), since MockK doesn't run on Kotlin/Native (it was removed in #373)
- **Flow testing**: Turbine
- **Android integration**: Robolectric + `includeAndroidResources = true`. Robolectric tests stay on JUnit 4 (run by the vintage engine), since Kotest has no Robolectric runner here

```bash
./gradlew test                  # all unit tests
./gradlew :module:test          # single module
./gradlew :konsist:test         # architecture rules
./gradlew iosSimulatorArm64Test # every commonTest on the iOS simulator (needs a simulator runtime; -PiosSimulatorDevice=<udid> picks one)
```

KMP modules have no `test` task of their own; the KMP convention plugin registers one that runs the Android host tests (`testAndroidHostTest`), so the commands above cover them. In modules with a `src/commonTest` it also applies KSP and the `io.kotest` plugin, which registers the specs for the iOS test binaries. A DAO test that has to run on both platforms keeps its body in `commonTest` (`MarketDaoChecks`), called from the Robolectric `MarketDaoTest` on Android and from `MarketDaoSpec` in `iosTest`. Swift Testing tests for `iosApp` live in `iosApp/iosAppTests` (a hosted unit-test bundle that links no second copy of `Shared`).

## Code Quality

```bash
./gradlew lintKotlin            # Kotlinter formatting check
./gradlew formatKotlin          # auto-format
./gradlew detektAll             # static analysis (runs in parallel)
```

Git hooks enforce formatting and analysis before commits/pushes:

```bash
./gradlew installGitHooks       # one-time setup
```

## CI / GitHub Actions

| Workflow | Trigger | Steps |
|----------|---------|-------|
| `build.yml` | Push to master, PRs, version tags | test → lint → detekt → assemble APK; `ios` job on macOS: `iosSimulatorArm64Test` → `xcodebuild test` |
| `claude.yml` | `@claude` mention in issues/PRs | Claude Code action |
| `claude-code-review.yml` | PR opened/updated | Automated code review |
| `danger_checks.yml` | PRs targeting `kmp` or `android_version` | Danger Kotlin PR checks |

## KMP Migration Status

The following have already been migrated to KMP-compatible libraries:
- Serialization (kotlinx.serialization)
- HTTP (Ktor)
- Database (Room KMP, replacing SQLDelight: Room is multiplatform and stable now, so the earlier Room → SQLDelight move was reversed)
- DI (Koin)
- Testing (Kotest)

When adding new dependencies, prefer KMP-compatible alternatives.
