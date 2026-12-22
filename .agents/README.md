# Agent setup

One setup shared by every harness. `AGENTS.md` (`CLAUDE.md` links to it) is the entry point.

| Path | What |
|---|---|
| `.agents/skills/` | Project skills: `composenews-*` (written for this repo), Google's Android skills, `babysit-pr`; `ponytail*` link into `.agents/plugins/ponytail/skills/`. Credits: `.agents/skills/THIRD-PARTY-NOTICES.md` |
| `.claude/rules/` | Always-on rules, real files. `.agents/rules/` and `.agents/plugins/*/rules/AGENTS.md` link to them |
| `.agents/memory/` | Team memory; `local/` is git-ignored |
| `.agents/plugins/` | `ponytail` (rule + skills), `chrome-devtools` (rule + MCP server) |

## Per harness

| Harness | Entry | Skills | Rules | Memory | MCP |
|---|---|---|---|---|---|
| Claude Code | `CLAUDE.md` → `AGENTS.md` | `.claude/skills` → `.agents/skills` | `.claude/rules` auto-loaded | `memory` rule (auto memory off in `.claude/settings.json`) | `.mcp.json` |
| Antigravity | `AGENTS.md` | `.agents/skills` | `trigger: always_on` via `.agents/rules` and `.agents/plugins/*/rules` | `memory` rule | `.agents/plugins/*/mcp_config.json` |
| OpenCode | `AGENTS.md` | `.agents/skills` (native) | `opencode.json` `instructions` | `instructions` lists both `MEMORY.md` | `opencode.json` `mcp` |
| DSH | `AGENTS.md` | `.agents/skills` | not loaded: `AGENTS.md` tells it to read every file in `.claude/rules/` | via the `memory` rule | profile only, see below |
| Cursor (editor) | `AGENTS.md` | `.agents/skills` | not loaded: same as DSH | via the `memory` rule | `.cursor/mcp.json` |
| Codex | `AGENTS.md` | `.agents/skills` | not loaded: same as DSH | via the `memory` rule | `.codex/config.toml`, only after you trust the project |

## Chrome DevTools

Every harness runs `npx -y chrome-devtools-mcp@latest --autoConnect`. It attaches to a running Chrome with remote debugging enabled (`chrome://inspect/#remote-debugging`, see `.claude/rules/chrome-devtools.md`) and never launches its own browser.

## DSH

DSH reads only `AGENTS.md`/`CLAUDE.md` and `.agents/skills`. It ignores `.mcp.json` and `opencode.json`, has no plugin hooks or skill arguments, and its `glob` does not follow symlinked directories (use `read` on the path).

The `chrome-devtools` tools appear only after the server is in your DSH profile (Settings → MCP, or the profile's `cordis.patch.yml`). If the patch already has an `mcp-manager` entry, add the server under its `servers`:

```yaml
- id: mcp-manager
  name: '@deepseek-ai/dsh-mcp-manager'
  config:
    servers:
      chrome-devtools:
        transport: stdio
        command: npx
        args:
          - -y
          - chrome-devtools-mcp@latest
          - --autoConnect
        env:
          PATH: /opt/homebrew/bin:/usr/local/bin:/usr/bin:/bin
          npm_config_cache: /tmp/npm-cache
        startupTimeoutMs: 120000  # the first npx run downloads the server
```

The tools are then `mcp__chrome-devtools__*`. Set `PATH` to wherever `npx` lives on your machine. The `workspace-write` sandbox blocks writes outside the repo (`/tmp` is fine), hence `npm_config_cache`; every `bash` call is a fresh shell.

## Windows

The setup relies on committed symlinks. Without Developer Mode and `git config core.symlinks true` before cloning, they check out as text files: `CLAUDE.md` reads `AGENTS.md`, and the rule and skill links break.
