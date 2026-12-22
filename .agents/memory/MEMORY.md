# ComposeNews project memory

Shared memory for every AI harness (Claude Code, Antigravity, OpenCode, DSH, Cursor, Codex). One line per topic. Personal or machine-only notes go in `.agents/memory/local/` (git-ignored).

- [composenews-* skills are adapted](composenews-skills-are-adapted.md) — rewritten copies for this repo; edit them, never replace them with the upstream `kmp-*`/`android-*` skills
- [AGENTS.md stays lean](agents-md-stays-lean.md) — a line stays only if every task needs it, it isn't derivable, and no skill or rule says it; move the rest, fact-check what stays
- [No new symlinks](no-new-symlinks.md) — `.claude/skills` is the only one; they break on Windows clones, so use an import or a config line
