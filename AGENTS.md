# ComposeNews

Crypto market app (the CoinGecko top 250) for Android (phone, tablet, desktop, Wear OS, TV) and iOS/iPadOS 26+. Shared logic is Kotlin Multiplatform; the UI is native: Jetpack Compose with Material 3 Expressive on Android, SwiftUI with Liquid Glass in `iosApp/`. There is no Compose Multiplatform (#356).

## Every change

- Shared first: a behaviour (data, filtering, sorting, an error case) goes into `domain`, `data` or `feature:*:presentation` `commonMain` before any UI uses it, then into both UIs, so Android and iOS show the same data.
- `commonMain` never imports `androidx.compose.*` or `android.*`; `./gradlew :konsist:test` fails the build if it does.
- Prefer KMP libraries. The stack is Koin 4, Ktor, Room KMP, kotlinx.serialization, and Kotest with hand-written fakes and Turbine. Hilt, Retrofit, SQLDelight and MockK were removed on purpose, and there is no Paging or LiveData: don't bring them back.
- Before finishing a Kotlin change, run `./gradlew lintKotlin detektAll` (`formatKotlin` fixes formatting) and the tests of the modules you touched (`./gradlew :module:test`, or `./gradlew test`). CI runs the same.

## Agents

- This file overrides `.agents/skills/`. The `composenews-*` skills hold the area guides: modules and build, data layer, DI, errors, MVI, Compose, navigation, unit tests, UI tests.
- At task start read `.agents/memory/MEMORY.md` (and `.agents/memory/local/MEMORY.md` if present).
- A harness that doesn't auto-load `.claude/rules/` (DSH, Codex, Cursor) must read every file there first. Per-harness wiring, MCP included: `.agents/README.md`.
