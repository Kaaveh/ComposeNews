---
name: composenews-skills-are-adapted
description: The composenews-* skills are rewritten copies of Philipp Lackner's kmp-*/android-* skills; edit them in place, never replace them with upstream
---

The nine `.agents/skills/composenews-*` skills started from Philipp Lackner's `kmp-*` / `android-*` skills and were rewritten against this repo: Koin 4, Ktor, Room KMP, `LoadableData`, Kotest with hand-written fakes and Turbine, Robolectric on JUnit 4, Compose on Android only, SwiftUI on iOS, no Compose Multiplatform, no Paging.

**Why:** the upstream versions teach patterns this repo doesn't use (`Result`/`DataError`, Compose Multiplatform, MockK), so a fresh copy would mislead agents.

**How to apply:** when a skill is out of date, edit the `composenews-*` file and check the change against the code. Don't overwrite it with an upstream release or add the upstream skill next to it. Root `AGENTS.md` overrides every skill.
