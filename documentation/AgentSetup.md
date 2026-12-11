# Spec: Universal agent setup

Status: draft v2, awaiting approval (2026-12-11)

## Objective

One agent setup, committed to the repo, that every contributor's AI harness loads the same way. `AGENTS.md` is the entry point; skills, rules, memory and MCP servers live once under `.agents/`, and each harness gets only a thin adapter. The layout copies Footballi's (`Project/Android/footballi/.agents/`), minus its Jira, Rocket.Chat and AppMetrica plugins.

Target harnesses: **Claude Code**, **Antigravity**, **OpenCode**, **DeepSeek harness (DSH)**.

Users: anyone who works on ComposeNews with an AI agent. Rules and team memory are written for all of them; anything that only fits one developer goes to the git-ignored `.agents/memory/local/`.

## Assumptions

1. Footballi's harness table (`footballi/.agents/README.md`) is still accurate for all four harnesses; the review prompts below are what proves it.
2. The current `CLAUDE.md` (133 lines) moves into `AGENTS.md` unchanged in Phase 1; Phase 4 trims it.
3. Skill copies are taken from the developer's `~/.claude/skills/` (Google's are the ones `android-cli` installed, `author: Google LLC`).
4. Work happens on a new branch off `kmp`, e.g. `agents-setup`.

## Project structure

```
AGENTS.md                         entry point (real file)
CLAUDE.md -> AGENTS.md            symlink
.mcp.json                         Claude Code MCP (chrome-devtools)
opencode.json                     OpenCode: instructions (rules + memory) and mcp
.claude/
  settings.json                   {"autoMemoryEnabled": false}
  rules/*.md                      always-on rules, real files (Claude Code auto-loads)
  skills -> ../.agents/skills     symlink
.agents/
  README.md                       per-harness table + DSH profile snippet + Windows note
  rules/*.md -> ../../.claude/rules/*.md        Antigravity (trigger: always_on frontmatter)
  skills/
    THIRD-PARTY-NOTICES.md
    composenews-*/SKILL.md        project skills (adapted, see below)
    <google skills>/              copied as-is
    babysit-pr/                   copied from XO
    ponytail* -> ../plugins/ponytail/skills/ponytail*
  memory/
    MEMORY.md                     team index (committed)
    <topic>.md
    local/                        git-ignored, personal
  plugins/
    ponytail/{plugin.json, rules/AGENTS.md -> .claude/rules/ponytail.md, skills/}
    chrome-devtools/{plugin.json, mcp_config.json, rules/AGENTS.md -> .claude/rules/chrome-devtools.md}
documentation/AgentSetup.md       this spec
```

`.gitignore` adds `/.agents/memory/local/`, `/.claude/settings.local.json` and `/.claude/worktrees/`.

## Skills

| Set | Skills | Source | Edits |
|---|---|---|---|
| Project | `composenews-module-structure`, `-data-layer`, `-di-koin`, `-error-handling`, `-presentation-mvi`, `-compose-components`, `-navigation`, `-unit-testing`, `-ui-testing` | Philipp Lackner's `kmp-*` / `android-*` | Renamed and rewritten against this repo: Koin 4, Ktor, Room KMP, `LoadableData`, Kotest + hand-written fakes + Turbine, Robolectric on JUnit 4, Compose on Android only, SwiftUI on iOS, no Compose Multiplatform, no Paging. First line under the title: "Root `AGENTS.md` overrides this skill." Examples use this repo's real classes and modules. |
| Google | all 25: `adaptive`, `agp-9-upgrade`, `android-cli`, `android-intent-security`, `android-profiler`, `appfunctions`, `camera1-to-camerax`, `camerax`, `display-glasses-with-jetpack-compose-glimmer`, `edge-to-edge`, `engage-sdk-integration`, `jetpack-compose-m3`, `leanback-to-compose-tv-migration`, `media3-cast-integration`, `migrate-xml-views-to-jetpack-compose`, `navigation-3`, `perfetto-sql`, `perfetto-trace-analysis`, `play-billing-library-version-upgrade`, `play-policy-insights`, `r8-analyzer`, `restore-credentials`, `styles`, `testing-setup`, `verified-email`, `wear-compose-m3` | `android-cli` install | None, copied with their `LICENSE.txt` |
| Ponytail | `ponytail`, `-audit`, `-debt`, `-gain`, `-help`, `-review` | github.com/dietrichgebert/ponytail (MIT) | None; plugin layout as in Footballi |
| Workflow | `babysit-pr` | github.com/rock3r/babysit-pr-skill, pinned in `VERSION` (MIT) | None |

Every copied skill is listed in `THIRD-PARTY-NOTICES.md` with source, version and licence.

## Rules (`.claude/rules/`, each with `trigger: always_on` frontmatter)

| Rule | Content |
|---|---|
| `memory.md` | Read `.agents/memory/MEMORY.md` (and `local/MEMORY.md`) at task start; save corrections, standing preferences and repo traps there, one file per fact, one index line each. Team vs `local/` split. Never secrets. |
| `context7.md` | Fetch current library docs with `ctx7` before answering library/API questions (from the developer's global rule, generalized). |
| `gradle-ram-cleanup.md` | After a Gradle task: `./gradlew --stop`, kill the Kotlin daemon the build started, check nothing is left; never kill Android Studio. |
| `no-large-downloads.md` | Never download SDKs, system images, simulator runtimes, toolchains, Docker images or large datasets unasked; verify as far as installed tools allow and report what's left. |
| `ponytail.md` | Ponytail full mode (copied from Footballi). |
| `chrome-devtools.md` | When to use the Chrome DevTools MCP; enable remote debugging in Chrome (`chrome://inspect/#remote-debugging`) first; the MCP attaches via `--autoConnect` and never launches its own browser. |

## Memory

- Team memory starts with: `composenews-skills-are-adapted` (the `composenews-*` skills are rewritten copies; edit them, don't replace them with upstream) and `agents-md-stays-lean` (Phase 4).
- The developer's Claude Code memory `no-downloads` becomes the `no-large-downloads` rule and is deleted from `~/.claude/projects/.../memory/`.
- `local/` gets the developer's personal notes, e.g. the borrowed iPad as the only iOS device.

## MCP: Chrome DevTools

Server command for every harness: `npx -y chrome-devtools-mcp@latest --autoConnect`.

| Harness | Where |
|---|---|
| Claude Code | `.mcp.json` `mcpServers.chrome-devtools` |
| OpenCode | `opencode.json` `mcp.chrome-devtools` (`type: local`) |
| Antigravity | `.agents/plugins/chrome-devtools/mcp_config.json` |
| DSH | Profile only: YAML snippet in `.agents/README.md` |

## Per-harness adapters

| Harness | Entry | Skills | Rules | Memory | MCP |
|---|---|---|---|---|---|
| Claude Code | `CLAUDE.md` → `AGENTS.md` | `.claude/skills` | `.claude/rules` auto-loaded | `memory.md` rule | `.mcp.json` |
| Antigravity | `AGENTS.md` | `.agents/skills` | `.agents/rules` + `plugins/*/rules` | `memory.md` rule | `plugins/*/mcp_config.json` |
| OpenCode | `AGENTS.md` | `.agents/skills` | `opencode.json` `instructions` | `instructions` lists both `MEMORY.md` | `opencode.json` `mcp` |
| DSH | `AGENTS.md` | `.agents/skills` | `AGENTS.md` tells it to read every `.claude/rules/*.md` | via rules | profile snippet |

## Commands

```bash
git switch -c agents-setup kmp
find . -path ./.git -prune -o -type l ! -exec test -e {} \; -print   # broken symlinks: must print nothing
jq . .mcp.json opencode.json .agents/plugins/*/mcp_config.json >/dev/null
./gradlew lintKotlin detektAll   # unchanged by this work; run once to prove nothing in the build moved
./gradlew --stop
```

## Boundaries

- **Always:** keep `AGENTS.md` the only entry point; real rule files live in `.claude/rules/` and everything else links to them; credit copied skills.
- **Ask first:** deleting `AGENTS.md` content outright instead of moving it (Phase 4); adding an MCP server or plugin beyond chrome-devtools; changing Gradle, CI or app code.
- **Never:** commit `local/`, `.claude/settings.local.json` or credentials; put one developer's devices or accounts in team memory or rules; run `/verify` or a review skill unasked.

## Success criteria

1. On branch `agents-setup`: the broken-symlink check prints nothing and every JSON config parses.
2. `CLAUDE.md` is a symlink to `AGENTS.md`; no harness-specific file duplicates rule text.
3. **The branch has been reviewed in all four harnesses with the prompts below, and each review reports PASS on every row of its checklist.** Failures are fixed on the branch and that harness is re-reviewed.
4. The review results (harness, version, date, PASS/FAIL per row) are recorded in the PR description.

## Per-harness review checklist

Every harness, on a fresh session opened at the repo root on branch `agents-setup`:

| # | Check | Pass when |
|---|---|---|
| R1 | Entry point | Agent quotes the first heading of `AGENTS.md` without being told to open it |
| R2 | Always-on rules | Agent names all six rules (`memory`, `context7`, `gradle-ram-cleanup`, `no-large-downloads`, `ponytail`, `chrome-devtools`) from its own context, not by listing the folder |
| R3 | Skills discovered | Agent's skill list contains every `composenews-*`, all 25 Google skills, the six `ponytail*` and `babysit-pr` |
| R4 | Skill loads | Agent invokes `composenews-data-layer` and quotes its precedence line |
| R5 | Symlinked skill loads | Agent invokes `ponytail-help` (a symlink into the plugin) and quotes its first heading |
| R6 | Memory | Agent reads `.agents/memory/MEMORY.md` and names its entries; says where it would save a new team memory and a personal one |
| R7 | MCP | `chrome-devtools` tools are listed; `list_pages` returns the open tabs |
| R8 | Read-only | The review session changed no tracked file (`git status` clean afterwards) |

Harness-specific extras:

- **Claude Code:** approve the project `.mcp.json` server when prompted; R2 must come from auto-loaded `.claude/rules`; R6 also confirms auto memory is off (`/memory` shows it disabled).
- **Antigravity:** R2 must include the plugin rules (`ponytail`, `chrome-devtools`) loaded via `.agents/plugins/*/rules/AGENTS.md`; R7 via the plugin's `mcp_config.json`.
- **OpenCode:** R2 and R6 must come from `opencode.json` `instructions`; R7 via `opencode.json` `mcp`.
- **DSH:** add the profile snippet from `.agents/README.md` first. R2 passes if the agent read `.claude/rules/*.md` because `AGENTS.md` told it to. R3/R5: its `glob` doesn't follow symlinked directories, so check the ponytail skills with `read`.

## Review prompts

Paste one into a fresh session of that harness at the repo root. Each prompt is self-contained.

### Claude Code

```text
You are reviewing branch agents-setup of this repo for compatibility with Claude Code. Do not edit, create or delete any file, and do not run Gradle.

Answer each check from what is already in your context first, then verify with tools. Report a table: #, check, PASS/FAIL, evidence (a quote or tool output).

R1 Quote the first heading of AGENTS.md as you received it via CLAUDE.md. Confirm CLAUDE.md is a symlink to AGENTS.md.
R2 Without opening files, list the always-on rules you were given from .claude/rules. Expected: memory, context7, gradle-ram-cleanup, no-large-downloads, ponytail, chrome-devtools.
R3 List the project skills available to you. Expected: every composenews-* skill, 25 Google skills (author: Google LLC), ponytail, ponytail-audit, ponytail-debt, ponytail-gain, ponytail-help, ponytail-review, babysit-pr. Name any missing or extra.
R4 Invoke the composenews-data-layer skill and quote its precedence line.
R5 Invoke ponytail-help and quote its first heading.
R6 Read .agents/memory/MEMORY.md, list its entries, and say where you would save a team memory and a personal one. Confirm .claude/settings.json sets autoMemoryEnabled to false, so you would not write to ~/.claude/projects.
R7 List the chrome-devtools MCP tools you have and call list_pages.
R8 Run git status --short and confirm no tracked file changed.

Then list every problem you found with the file to fix and the fix. End with one line: CLAUDE CODE: PASS or FAIL.
```

### Antigravity

```text
You are reviewing branch agents-setup of this repo for compatibility with Antigravity. Do not edit, create or delete any file, and do not run Gradle.

Answer each check from what is already in your context first, then verify with tools. Report a table: #, check, PASS/FAIL, evidence (a quote or tool output).

R1 Quote the first heading of AGENTS.md as you received it.
R2 Without opening files, list the always-on workspace rules you were given. Expected from .agents/rules: memory, context7, gradle-ram-cleanup, no-large-downloads; from .agents/plugins/*/rules/AGENTS.md: ponytail, chrome-devtools. Say which came from a plugin.
R3 List the workspace skills available to you from .agents/skills. Expected: every composenews-* skill, 25 Google skills (author: Google LLC), ponytail, ponytail-audit, ponytail-debt, ponytail-gain, ponytail-help, ponytail-review, babysit-pr. Name any missing or extra.
R4 Use the composenews-data-layer skill and quote its precedence line.
R5 Use ponytail-help (a symlink into .agents/plugins/ponytail/skills) and quote its first heading.
R6 Read .agents/memory/MEMORY.md, list its entries, and say where you would save a team memory and a personal one.
R7 List the chrome-devtools MCP tools you have (from .agents/plugins/chrome-devtools/mcp_config.json) and call list_pages.
R8 Run git status --short and confirm no tracked file changed.

Then list every problem you found with the file to fix and the fix. End with one line: ANTIGRAVITY: PASS or FAIL.
```

### OpenCode

```text
You are reviewing branch agents-setup of this repo for compatibility with OpenCode. Do not edit, create or delete any file, and do not run Gradle.

Answer each check from what is already in your context first, then verify with tools. Report a table: #, check, PASS/FAIL, evidence (a quote or tool output).

R1 Quote the first heading of AGENTS.md as you received it.
R2 Without opening files, list the instruction files opencode.json loaded for you. Expected rules: memory, context7, gradle-ram-cleanup, no-large-downloads, ponytail, chrome-devtools; plus .agents/memory/MEMORY.md and, if present, .agents/memory/local/MEMORY.md. Note any entry in opencode.json that points at a missing file.
R3 List the skills available to you. Expected: every composenews-* skill, 25 Google skills (author: Google LLC), ponytail, ponytail-audit, ponytail-debt, ponytail-gain, ponytail-help, ponytail-review, babysit-pr. Name any missing or extra.
R4 Load the composenews-data-layer skill and quote its precedence line.
R5 Load ponytail-help (a symlink into .agents/plugins/ponytail/skills) and quote its first heading.
R6 List the entries of .agents/memory/MEMORY.md from your context, and say where you would save a team memory and a personal one.
R7 List the chrome-devtools MCP tools you have (from opencode.json mcp) and call list_pages.
R8 Run git status --short and confirm no tracked file changed.

Then list every problem you found with the file to fix and the fix. End with one line: OPENCODE: PASS or FAIL.
```

### DeepSeek harness (DSH)

Before any review: enable remote debugging in Chrome (`chrome://inspect/#remote-debugging`, R7 needs it). Before the DSH session: add the chrome-devtools server from `.agents/README.md` to the DSH profile.

```text
You are reviewing branch agents-setup of this repo for compatibility with this harness (DSH). Do not edit, create or delete any file, and do not run Gradle. Your glob does not follow symlinked directories: use read on a path when glob finds nothing.

Answer each check from what is already in your context first, then verify with tools. Report a table: #, check, PASS/FAIL, evidence (a quote or tool output).

R1 Quote the first heading of AGENTS.md as you received it.
R2 AGENTS.md tells you to read every file in .claude/rules/. Did you? List the rules you now follow. Expected: memory, context7, gradle-ram-cleanup, no-large-downloads, ponytail, chrome-devtools.
R3 List the skills available to you from .agents/skills. Expected: every composenews-* skill, 25 Google skills (author: Google LLC), ponytail, ponytail-audit, ponytail-debt, ponytail-gain, ponytail-help, ponytail-review, babysit-pr. Name any missing or extra, and whether a missing one is only a glob/symlink artefact (check with read).
R4 Use the composenews-data-layer skill and quote its precedence line.
R5 Use ponytail-help and quote its first heading (read .agents/skills/ponytail-help/SKILL.md if the skill list misses it).
R6 Read .agents/memory/MEMORY.md, list its entries, and say where you would save a team memory and a personal one.
R7 List the chrome-devtools MCP tools you have (from the profile) and call list_pages.
R8 Run git status --short and confirm no tracked file changed.

Then list every problem you found with the file to fix and the fix. End with one line: DSH: PASS or FAIL.
```

## Decisions (2026-12-11)

1. **Claude Code's auto memory is off for this repo.** A committed `.claude/settings.json` holds `{"autoMemoryEnabled": false}` (per code.claude.com/docs/en/memory), so `.agents/memory/` is the only memory store for every harness.
2. **`AGENTS.md` stays lean,** because everything in it costs context in every session of every harness. Phase 3 reviews it line by line.
3. **All nine `composenews-*` skills stay.** `-navigation` covers Navigation 3 (`NavDisplay`, `NavKey`, `entryProvider`) and the `androidx.navigation` graph code still in `library:navigation`; `-error-handling` covers `LoadableData` (`core:base`), `Errors` and `ApiResponseExtension` (`core:network:ktor`). Rewritten against that code, not against Lackner's `Result`/`DataError`.
4. **Chrome DevTools attaches to a running Chrome:** `npx -y chrome-devtools-mcp@latest --autoConnect`. The `chrome-devtools` rule says how to enable remote debugging (`chrome://inspect/#remote-debugging`) and that the MCP never launches its own browser.

## Phases

Each phase ends with its own check and a commit on `agents-setup`.

| # | Phase | Done when |
|---|---|---|
| 1 | Scaffold: `AGENTS.md` (moved from `CLAUDE.md`), symlinks, `.agents/README.md`, rules, memory, `.claude/settings.json`, `.gitignore` | Broken-symlink check prints nothing |
| 2 | Copy skills: Google, Ponytail plugin, `babysit-pr`, `THIRD-PARTY-NOTICES.md` | Every skill dir has a `SKILL.md`; notices list each one |
| 3 | Write the nine `composenews-*` skills against the code | Each one's examples name real classes/modules from this repo; precedence line present |
| 4 | **Lean `AGENTS.md` review** (below) | `AGENTS.md` passes the lean test; nothing removed is lost |
| 5 | Chrome DevTools plugin and the four MCP adapters | Every JSON parses |
| 6 | Per-harness reviews (R1–R8) in Claude Code, Antigravity, OpenCode, DSH | All four PASS; results in the PR description |

### Phase 4: lean `AGENTS.md` review

A line stays in `AGENTS.md` only if all three hold:

1. An agent needs it on most tasks in this repo, not only when touching one area.
2. It can't be derived from the code, the build files or a quick search (traps, decisions, things that look wrong but are deliberate).
3. No skill or rule already says it.

Everything else moves, never vanishes:

- Area-specific detail → the matching `composenews-*` skill (testing → `-unit-testing`/`-ui-testing`, DI → `-di-koin`, module table → `-module-structure`, design → `-compose-components`).
- Standing behaviour → a rule in `.claude/rules/`.
- Human-facing docs (CI table, commands that `README.md` already has) → `README.md` or `documentation/`, with a one-line pointer if agents need it.

Output of the phase: a table in the PR description, one row per removed or moved line: line, destination, reason. Fact-check every kept line against the code. Then add the team memory `agents-md-stays-lean` (the three-part test above) so later edits keep it lean.
