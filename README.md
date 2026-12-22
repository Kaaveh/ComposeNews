# ComposeNews

![](asset/header.jpeg)

This repo is a playground about best practices, using updated libraries and solutions in the Android world!

Check the app apk [from here](asset/app_v1.0.0.apk)

## ⚙️ Architecture

ComposeNews is a crypto market app for the CoinGecko top 250. Shared Kotlin Multiplatform code owns data, use cases, and MVI ViewModels. Each app paints that state with a native UI: Jetpack Compose on Android, SwiftUI on iOS. There is no Compose Multiplatform.

The module split is Feature + Layer. Dependencies point inward: apps → `feature:*` → `domain` / `data` → `core:*` / `library:*`. Behavior that both platforms must share lands in `commonMain` first. `konsist` fails the build if `commonMain` imports Compose or the Android SDK.

![ComposeNews system overview](asset/architecture-overview.svg)

Open the interactive overview: [documentation/architecture/overview.html](documentation/architecture/overview.html). A one-page walkthrough is in [documentation/architecture.html](documentation/architecture.html).

### Runtime path

1. Each app starts Koin and creates the shared ViewModels. The phone app and the iOS app also start `SyncScheduler`. Wear OS and TV do not schedule background sync; their list screens still refresh when the list loads.
2. The list UI sends `OnGetMarketList`. `MarketListViewModel` observes stored markets and starts a sync.
3. Room (`composenews.db`) is the source of truth for the market list and favorites. The repository maps DAO rows to domain `Market` values.
4. Sync asks Ktor for the top 250 in USD, ordered by market cap. A non-empty answer writes Room. An empty answer is ignored so ranks are not cleared.
5. Chart and detail skip Room. `fetchChart` and `fetchDetail` call CoinGecko on each request and return a one-shot `Resource`.

![Market list data flow](asset/architecture-dataflow.svg)

Interactive data flow: [documentation/architecture/dataflow.html](documentation/architecture/dataflow.html).

### Failure and rate limits

- A failed refresh keeps stored markets on screen. The error goes to `syncError`. An empty list shows the error instead.
- HTTP 429 becomes `Errors.RateLimited`. The list starts a countdown from `Retry-After`, or 60 seconds when that header is missing.
- Overlapping `syncMarketList()` calls share one in-flight request, because CoinGecko can reject a second call with 429.
- Android WorkManager retries a failed `SyncWorker`. iOS syncs on launch and when the app returns to the foreground.

### Modules

![ComposeNews modules](asset/architecture-modules.svg)

Interactive module tree: [documentation/architecture/modules.html](documentation/architecture/modules.html).

| Layer | Modules | Kind |
|---|---|---|
| Apps | `app` (phone, tablet, desktop), `app-watch`, `app-tv`, `baselineprofile` | Android |
| iOS | `shared` (`Shared` framework, SKIE), `iosApp/` (SwiftUI) | iOS |
| Features | `feature:marketlist` and `feature:marketdetail`, each with `presentation` (KMP ViewModels) and `ui` (Compose) | mixed |
| Domain | `domain:market` | KMP |
| Data | `data:market-remote` (Ktor), `data:market-local` (Room), `data:market-repository` | KMP |
| Core | `core:base`, `core:network:ktor`, `core:sync`, `core:uimarket`, `core:extensions`, `core:testing`, `core:ui` | KMP, except `core:ui` |
| Library | `library:designsystem`, `library:navigation` | Android |
| Checks | `konsist` | JVM tests |

Koin wires the graph. Each app starts its own module list. iOS calls `initKoin()` from `ComposeNewsApp` and reads the shared ViewModels through SKIE.

For the earlier MVI write-up, see [this article](https://medium.com/@kaaveh/migrate-from-mvvm-to-mvi-f938c27c214f).

## 🎨 Design

Each platform has a native UI, and all of them follow one design ([mockups and tokens](documentation/redesign)):

- **Android** (phone, foldable, tablet, desktop, TV and Wear OS): Material 3 Expressive, built with Jetpack Compose, with a fixed crimson color scheme.
- **iOS and iPad** (iOS 26+): Liquid Glass, built with SwiftUI in `iosApp/`.

Android and iOS render the same state from the shared ViewModels, so they show the same data.

## Wear OS
This project includes a WearOS module for Android-based smartwatches like the Galaxy Watch. The `app-watch` module contains `app`, `designsystem`, `navigation`, and `ui` submodules. You can build the `app-watch:app` to have a wearOS version of the application.

## 🚦 Navigation

For the details of navigation implementations, please read [this article](https://proandroiddev.com/all-about-navigation-in-the-jetpack-compose-based-production-code-base-902706b8466d).

## 📱 Previewing

For the details of handling the  preview of composable functions in this code-base, please read [this article](https://proandroiddev.com/an-introduction-about-preview-in-jetpack-compose-b72a96daac35).

## 🛠 Technologies

- Kotlin Multiplatform
- Jetpack Compose and Material 3 Expressive
- SwiftUI and Liquid Glass
- CLEAN architecture
- MVI architectural pattern
- Coroutine Flow
- Room database (KMP)
- Koin
- Navigation
- Ktor client
- Work manager
- Unit test
- Support large screens
- Support WearOS devices
- Support Android TV
- Monochromatic app icon
- Version catalog & Convention Plugin (For the details, please read [this article](https://proandroiddev.com/mastering-android-dependency-management-b94205595f6b))
- CI
- Git Hooks
- GitHub Actions
- Baseline and Startup Profiles
- Static Analysis(Kotlinter, Detekt) (For the detail, please read [this article](https://blog.kotlin-academy.com/detekt-gradle-configuration-guide-d6d2301b823a))

### We are porting the project to KMP. Here are the steps:
- [x] GSON &rarr; Kotlinx Serialization
- [x] SQLDelight &rarr; Room KMP (Room is multiplatform and stable now)
- [x] Retrofit &rarr; Ktor
- [x] JUnit &rarr; Kotest
- [x] Dagger-Hilt &rarr; Koin
- [x] Native UI on each platform: Jetpack Compose on Android, SwiftUI on iOS (no Compose Multiplatform)

## 📸 Screenshots

These screenshots predate the redesign. The [mockups](documentation/redesign) show the current design.

### Light theme

![](asset/light_mode.jpg)

### Dark theme

![](asset/dark_mode.jpg)

### Large screen support (Foldable, Tablet, and Desktop)

![](asset/large_screen.jpg)


### WearOS devices (Android-based smartwatches)
![Wear OS screenshots](asset/wearos.jpg)

## 🚀 Baseline Profiles and startup benchmarks

The `baselineprofile` module generates Baseline and Startup Profiles for the app and measures their
effect on cold startup. Profile generation and benchmarks use the `fixture` backend flavor, which
returns deterministic market data and avoids depending on the rate-limited production API. The
`live` flavor continues to use the production backend.

Fixture-only implementation classes are excluded from generated profile rules. The resulting
profiles are merged into the main source set and packaged with the production release:

```text
app/src/main/generated/baselineProfiles/baseline-prof.txt
app/src/main/generated/baselineProfiles/startup-prof.txt
```

### Generate the profiles

Start an API 33+ emulator or connect an API 33+ physical device, then run:

```bash
ANDROID_SERIAL=<device-serial> ./gradlew :app:generateBaselineProfile
```

Use `adb devices -l` to find the device serial. Profile generation can run on an emulator, but
performance benchmarks should run on a physical device.

### Measure startup performance

Run the cold-start benchmarks on a physical device:

```bash
ANDROID_SERIAL=<device-serial> \
./gradlew :baselineprofile:connectedFixtureBenchmarkReleaseAndroidTest
```

The benchmark compares startup with no compilation against startup with the generated Baseline
Profile. It records:

- **TTID (Time To Initial Display):** time until the first activity frame is rendered.
- **TTFD (Time To Full Display):** time until market content is loaded and the screen reports that
  it is fully drawn.

Results and Perfetto traces are written under:

```text
baselineprofile/build/outputs/connected_android_test_additional_output/
```

### Reference result

The following result was measured over 20 cold-start iterations on a physical Samsung SM-S731B
running Android 16 (API 36):

| Metric | No profile | Baseline Profile | Improvement |
|---|---:|---:|---:|
| Median TTID | 294.4 ms | 263.6 ms | 10.5% faster |
| Median TTFD | 428.2 ms | 340.8 ms | 20.4% faster |

Benchmark numbers are device-specific and should primarily be used to detect regressions and
compare changes under the same test conditions.

## Additional Resources

- [Git Hooks](documentation/GitHooks.md) - Learn about Git Hooks used in this project for code formatting and analysis.
- [GitHub Actions](documentation/GitHubActions.md) - Explore the GitHub Actions workflows used to validate the code.
- [Static Analysis](documentation/StaticAnalysis.md) - Discover how static analysis tools like Detekt and Ktlint are used in this project for code quality assurance.
- [Swift Interop](documentation/SwiftInterop.md) - Why the iOS app uses SKIE to talk to the shared ViewModels, and what to do if it lags Kotlin.

## Compose compiler metrics

Run the following command to get and analyse compose compiler metrics:

```bash
./gradlew assembleRelease -PenableComposeCompilerMetrics=true -PenableComposeCompilerReports=true
```

## 🤝🏻 Contribute

Any PRs are very welcome! 😍 You can fix a bug, add a feature, optimize performance, and propose a new cool approach in code-base architecture. Feel free to make a PR! 😌

We use static analysis tools like Detekt and Ktlint in this project. Please either set up [Git Hooks](documentation/GitHooks.md) on your project or run [Static Analysis](documentation/StaticAnalysis.md) before creating PR.
