---
name: composenews-module-structure
description: |
  Module layout, dependency rules and Gradle convention plugins for ComposeNews (KMP shared code, Android-only Compose UI, SwiftUI iosApp). Use whenever adding or moving a module, deciding where code lives (commonMain vs androidMain vs an Android-only module), editing a module's build.gradle.kts, choosing a convention plugin, or touching settings.gradle.kts, the version catalog or build-logic. Trigger on "add a module", "new feature module", "where does X live", "convention plugin", "build-logic", "commonMain", "version catalog".
---

# ComposeNews Module Structure

> Root `AGENTS.md` overrides this skill.

## Layers and modules

`settings.gradle.kts` is the module list. Dependencies point one way: apps → `feature:*` → `domain` / `data` → `core:*` / `library:*`.

| Layer | Modules | Kind |
|---|---|---|
| Apps | `app` (phone/tablet/desktop), `app-watch` (+ `:app`, `:navigation`, `:ui`), `app-tv` (+ `:app`, `:ui`), `baselineprofile` | Android only |
| iOS | `shared` (umbrella framework `Shared`, SKIE), `iosApp/` (SwiftUI, Xcode project, not a Gradle module) | iOS only |
| Feature presentation | `feature:marketlist:presentation`, `feature:marketdetail:presentation`: ViewModels, contracts, Koin modules | KMP, no Compose |
| Feature UI | `feature:marketlist:ui`, `feature:marketdetail:ui`: Compose screens | Android only |
| Domain | `domain:market`: `Market`, `MarketDetail`, `MarketChart`, `MarketRepository`, use cases | KMP |
| Data | `data:market-remote` (Ktor `MarketsApi`), `data:market-local` (Room `MarketDatabase`), `data:market-repository` (`MarketRepositoryImpl`, mappers) | KMP |
| Core | `core:base` (`BaseViewModel`, `LoadableData`, `DispatcherProvider`), `core:network:ktor` (`ApiResponse`, `Errors`, `Resource`), `core:sync`, `core:uimarket` (`MarketModel`), `core:extensions`, `core:testing` | KMP |
| Core (Android) | `core:ui` (`use()`, `LoadableComponent`, `MarketModelSaver`) | Android only |
| Library | `library:designsystem` (`ComposeNewsTheme`, `MarketRow`, `PriceChart`, `StatePane`, …), `library:navigation` (`Destinations`, `ListWithDetailScreen`) | Android only |
| Checks | `konsist` (architecture tests) | JVM tests |

Notes that look wrong but are deliberate:

- `domain:market` depends on `core:network:ktor` for `Resource` and `Errors`; the repository contract returns them.
- `feature:*:presentation` exposes `core:base` with `api(...)`, so the UI modules and `shared` see `LoadableData` and `UnidirectionalViewModel`.
- `feature:*:ui` exposes its presentation module and `library:designsystem` with `api(...)`.

## Build facts

- SDK levels come from the catalog: min SDK 24 (Android 7.0; Material3 1.5 needs it), target SDK 36 (Android 16), compile SDK 37; Wear's min SDK is 30.
- Build with `./gradlew assemble` (or `assembleRelease`; the release build is signed with the debug key so anyone can run it).
- Kotlin 2.4 with Java 17 as the toolchain; `settings.gradle.kts` fails the build on an older JDK.
- Each app module has its own `Application` and Koin module list: `app` (phone, tablet, desktop; `live` and `fixture` flavors), `app-watch:app` (with `:navigation` and `:ui`), `app-tv:app` (with `:ui`).
- `core:sync`: common `SyncScheduler`; WorkManager on Android, a foreground sync on iOS. `core:extensions`: Kotlin extension functions. `core:testing`: Kotest, fakes and fixtures shared by tests (see **composenews-unit-testing**).

## iOS app (`iosApp/`)

- SwiftUI, iOS 26+, `iosApp/iosApp.xcodeproj`. A build phase runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode`, so Xcode builds the `Shared` framework itself.
- Machine settings go in the gitignored `iosApp/Configuration/Local.xcconfig`: `DEVELOPMENT_TEAM` to run on a device, `JAVA_HOME` when the JDK is set only in a shell profile, which Xcode doesn't read.
- Screens: Markets/Favorites `TabView`, list/detail `NavigationSplitView`, `MarketListView`, `FavoriteListView`, `MarketDetailView` (Swift Charts), and `ScreenModel`, the `@Observable` owner of a screen's ViewModel.
- UI strings live in `Localizable.xcstrings`. Xcode's editor syncs it on build, `xcodebuild` doesn't: after a command-line build, run `xcrun xcstringstool sync` with the build's `.stringsdata` files.
- Swift Testing tests are in `iosApp/iosAppTests`, a hosted unit-test bundle that links no second copy of `Shared`.

## Where code goes

- Shared behaviour (a filter, a sort, a new field, an error case) goes into `domain`, `data` or `feature:*:presentation` `commonMain` first, so Android and iOS show the same data. The UI layers only render it.
- `commonMain` must not import `androidx.compose.*` or `android.*`: `KonsistKmpTest` fails the build. Android-only code (`Context`, WorkManager, `AndroidSQLiteDriver`) goes in `androidMain`; iOS-only code (`Darwin` engine, `BundledSQLiteDriver`, `NSNotificationCenter`) in `iosMain`.
- No Compose Multiplatform: Android UI is Jetpack Compose in Android-only modules, iOS UI is SwiftUI in `iosApp/`. Don't add Compose to a KMP module.
- `shared` lists what Swift sees: a module whose types Swift uses needs both `api(...)` and `export(...)` in `shared/build.gradle.kts`; one it only wires up (the data modules) needs a plain dependency and its Koin module in `initKoin()`.

## Convention plugins (`build-logic/convention`)

Module scripts apply exactly one, then hold only their namespace and dependencies:

| Plugin id | Use for | Example |
|---|---|---|
| `composenews.android.application` | the Android apps | `app` |
| `composenews.android.library` | Android library without Compose | `konsist` |
| `composenews.android.library.compose` | Android library with Compose | `feature:marketlist:ui`, `library:navigation` |
| `composenews.kmp.library` | KMP: Android + `iosArm64` + `iosSimulatorArm64` | `domain:market`, `feature:marketlist:presentation` |
| `composenews.kmp.ios` | KMP, iOS targets only | `shared` |
| `composenews.kmp.room` | Room KMP: applies `kmp.library` itself, plus KSP and Room (schemas in `schemas/`) | `data:market-local` |

`baselineprofile` (`com.android.test`) is the only module without one. The plugins set SDK levels from the catalog (`projectMinSdkVersion`, `projectCompileSdkVersion`), Java 17, detekt and Kotlinter.

`composenews.kmp.library` also:

- applies KSP and the `io.kotest` plugin only when the module has `src/commonTest` (Kotest registers specs for the iOS test binaries);
- registers a `test` task that runs the Android host tests, since KMP has none;
- adds `kotest-runnerJUnit5` to `androidHostTest`.

A KMP module script looks like `feature/marketlist/presentation/build.gradle.kts`:

```kotlin
plugins {
    alias(libs.plugins.composenews.kmp.library)
}

kotlin {
    android {
        namespace = "ir.composenews.marketlist"
    }
    sourceSets {
        commonMain.dependencies {
            api(projects.core.base)
            projects.apply {
                implementation(domain.market)
                implementation(core.uimarket)
            }
            libs.apply {
                implementation(koin.core)
                implementation(koin.core.viewmodel)
            }
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(libs.turbine)
        }
    }
}
```

## Source sets

| Source set | What |
|---|---|
| `commonMain` / `commonTest` | shared code and Kotest specs (run on the JVM and on the iOS simulator) |
| `androidMain` / `androidHostTest` | Android-only code; JVM tests that need Android (Robolectric) |
| `iosMain` / `iosTest` | iOS-only code and tests |
| `src/main`, `src/test`, `src/androidTest` | Android-only modules (Robolectric tests in `test`, device tests in `androidTest`) |

## Dependencies

- Versions live only in `gradle/libs.versions.toml`; projects use type-safe accessors (`projects.core.base`).
- Prefer KMP libraries (Ktor, Room KMP, Koin, kotlinx.serialization, Kotest). No Hilt, Retrofit, MockK, SQLDelight or Paging.
- Kotlin can't move ahead of SKIE: bump it only once a SKIE release supports it (`documentation/SwiftInterop.md`).

## Checklist: new module

1. Add `include(":…")` to `settings.gradle.kts`.
2. Apply one convention plugin; set `namespace` (`ir.composenews.<name>`).
3. Put shared code in `commonMain`; keep Compose and `android.*` out of it.
4. Add its Koin module to `ComposeNewsApplication` (and the Wear/TV apps if they use it) and to `initKoin()` in `shared` if iOS needs it.
5. Run `./gradlew :konsist:test` and the module's tests.
