# Agent setup

One setup shared by every harness. `AGENTS.md` (`CLAUDE.md` imports it) is the entry point.

| Path | What |
|---|---|
| `.agents/skills/` | Project skills: `composenews-*` (written for this repo), Google's Android skills, `babysit-pr`, `ponytail*`. Credits: `.agents/skills/THIRD-PARTY-NOTICES.md` |
| `.agents/rules/` | Always-on rules. A new one also needs a line in `CLAUDE.md` and in `opencode.json` |
| `.agents/memory/` | Team memory; `local/` is git-ignored |
| `.agents/plugins/` | `chrome-devtools`: the MCP server, for Antigravity |

## Per harness

| Harness | Entry | Skills | Rules | Memory | MCP |
|---|---|---|---|---|---|
| Claude Code | `CLAUDE.md` imports `AGENTS.md` | `.claude/skills` → `.agents/skills` (symlink) | `CLAUDE.md` imports each file in `.agents/rules/` | `memory` rule (auto memory off in `.claude/settings.json`) | `.mcp.json` |
| Antigravity | `AGENTS.md` | `.agents/skills` | `.agents/rules` (`trigger: always_on`) | `memory` rule | `.agents/plugins/*/mcp_config.json` |
| OpenCode | `AGENTS.md` | `.agents/skills` (native) | `opencode.json` `instructions` | `instructions` lists both `MEMORY.md` | `opencode.json` `mcp` |
| DSH | `AGENTS.md` | `.agents/skills` | not loaded: `AGENTS.md` tells it to read every file in `.agents/rules/` | via the `memory` rule | profile only, see below |
| Cursor (editor) | `AGENTS.md` | `.agents/skills` | not loaded: same as DSH | via the `memory` rule | `.cursor/mcp.json` |
| Codex | `AGENTS.md` | `.agents/skills` | not loaded: same as DSH | via the `memory` rule | `.codex/config.toml`, only after you trust the project |

## Chrome DevTools

Every harness runs `npx -y chrome-devtools-mcp@latest --autoConnect`. It attaches to a running Chrome with remote debugging enabled (`chrome://inspect/#remote-debugging`, see `.agents/rules/chrome-devtools.md`) and never launches its own browser.

## DSH

DSH reads only `AGENTS.md`/`CLAUDE.md` and `.agents/skills`. It ignores `.mcp.json` and `opencode.json` and has no plugin hooks or skill arguments.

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

A plain clone works for every harness except Claude Code, which loads the rules but not the skills. `.claude/skills` is the repo's only symlink, and without Developer Mode it checks out as a text file. To fix it, either:

- turn on Developer Mode and clone with `git clone -c core.symlinks=true`, or
- replace it with a junction, which needs no admin rights. In `cmd`, from the repo root (not yet tested on Windows):

  ```bat
  git update-index --skip-worktree .claude/skills
  del .claude\skills
  mklink /J .claude\skills .agents\skills
  ```
