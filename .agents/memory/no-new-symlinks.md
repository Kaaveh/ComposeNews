---
name: no-new-symlinks
description: .claude/skills is the only committed symlink; reach shared files with an import or a config line, because symlinks break on Windows clones
---

`.claude/skills` is the only symlink in the repo. Don't add another one.

**Why:** without Developer Mode, Git on Windows checks a symlink out as a text file. A Windows clone lost `CLAUDE.md` and the six `ponytail*` skills that way (2026-12-22). Claude Code reads skills only from `.claude/skills`, so that one link has no replacement.

**How to apply:** put the real file where most harnesses read it (`.agents/rules/`, `.agents/skills/`). A new rule also needs a line in `CLAUDE.md` (`@.agents/rules/<name>.md`) and in `opencode.json` `instructions`.
