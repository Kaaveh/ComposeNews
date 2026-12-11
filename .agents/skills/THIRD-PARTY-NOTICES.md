# Third-party notices

Skills in this directory that were copied from other projects, unchanged. Not a skill itself. The `composenews-*` skills are this repo's own (adapted from Philipp Lackner's `kmp-*`/`android-*` skills and rewritten against this code).

## Android skills (Google)

`adaptive`, `agp-9-upgrade`, `android-cli`, `android-intent-security`, `android-profiler`, `appfunctions`, `camera1-to-camerax`, `camerax`, `display-glasses-with-jetpack-compose-glimmer`, `edge-to-edge`, `engage-sdk-integration`, `jetpack-compose-m3`, `leanback-to-compose-tv-migration`, `media3-cast-integration`, `migrate-xml-views-to-jetpack-compose`, `navigation-3`, `perfetto-sql`, `perfetto-trace-analysis`, `play-billing-library-version-upgrade`, `play-policy-insights`, `r8-analyzer`, `restore-credentials`, `styles`, `testing-setup`, `verified-email`, `wear-compose-m3` (26 skills, `author: Google LLC` in each `SKILL.md`).

Source: Google's Android skills, installed by the Android CLI (`android skills add`; skills bundle version 1.0.15498356) and copied from the developer's `~/.claude/skills/`. Docs: https://developer.android.com/tools/agents/android-skills. Licence: Apache License 2.0, full text in each skill's `LICENSE.txt`.

## Ponytail

`ponytail`, `ponytail-audit`, `ponytail-debt`, `ponytail-gain`, `ponytail-help`, `ponytail-review` (symlinks into `.agents/plugins/ponytail/skills/`; the rule is `.claude/rules/ponytail.md`). Source: https://github.com/dietrichgebert/ponytail (`.agents/plugins/ponytail/plugin.json`), copied from the Footballi repo's plugin. Licence: MIT, as declared in `ponytail/SKILL.md`.

## babysit-pr

`.agents/skills/babysit-pr/`, by Sebastiano Poggi. Source: https://github.com/rock3r/babysit-pr-skill, version 2.5.0 (tag and commit pinned in its `VERSION`), copied from the XO repo. Licence: MIT.
