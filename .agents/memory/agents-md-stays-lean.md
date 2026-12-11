---
name: agents-md-stays-lean
description: Root AGENTS.md stays lean; a line stays only if it passes the three-part test, everything else moves to a skill, rule or doc, and kept lines are fact-checked against the code
---

Everything in the root `AGENTS.md` costs context in every session of every harness, so it stays lean (decided 2026-12-11, `documentation/AgentSetup.md` Decision 2).

A line stays in `AGENTS.md` only if all three hold:

1. An agent needs it on most tasks in this repo, not only when touching one area.
2. It can't be derived from the code, the build files or a quick search (traps, decisions, things that look wrong but are deliberate).
3. No skill or rule already says it. (A cross-cutting line that a skill elaborates may stay, since skills load only on demand.)

**How to apply:**
- Anything else moves, never vanishes: area detail to the matching `composenews-*` skill, standing behaviour to a `.claude/rules/` rule, human-facing docs (CI, commands) to `README.md` or `documentation/`.
- Fact-check every line you keep or add against the code before writing it.
- Report the before/after size (lines and bytes) when editing `AGENTS.md`.
