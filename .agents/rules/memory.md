---
trigger: always_on
---

# Project memory

ComposeNews keeps one memory store for every harness (Claude Code, Antigravity, OpenCode, DSH, Cursor, Codex):

- **Team memory (committed):** `.agents/memory/MEMORY.md` (index) and `.agents/memory/<topic>.md`.
- **Personal or machine-only memory (git-ignored):** `.agents/memory/local/MEMORY.md` and `.agents/memory/local/<topic>.md`. One developer's devices, accounts and local setup go here, never in team memory or rules.

Claude Code's auto memory is off for this repo (`.claude/settings.json`), so don't write to `~/.claude/projects/`.

## Reading

At the start of a task, and before adding a module, a skill or a rule, or editing `AGENTS.md`, read `.agents/memory/MEMORY.md` (and `.agents/memory/local/MEMORY.md` if present), then any topic file that bears on the task.

## Writing

- When the user corrects you, states a standing preference, or you find a non-obvious repo trap, save it: one fact per file, `.agents/memory/<topic>.md` (or `local/<topic>.md` if it is personal), with `name` and `description` frontmatter, plus one index line in the matching `MEMORY.md`.
- Update an existing file instead of adding a near-duplicate; delete a memory that turns out wrong.
- Don't save what the code, git history or `AGENTS.md` already records.
- Never store secrets, tokens or credentials.
