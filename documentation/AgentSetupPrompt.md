# The agent setup prompt

One prompt that builds this repo's agent setup in yours: skills, rules, memory, MCP servers and plugins, in Git, read by every harness your team uses. The result it aims for is described in [`.agents/README.md`](../.agents/README.md).

1. Open your repo in any harness, on a clean working tree.
2. Paste the prompt below. It stops twice: once to ask questions, once for you to approve the plan.
3. When it is done, run the check from step 9 in every harness your team uses.

It covers Claude Code, Antigravity, OpenCode and DSH (DeepSeek harness), the four this repo uses. For any other harness, the prompt tells the agent to check that harness's docs first.

## The prompt

````markdown
You are setting up a harness-agnostic AI agent setup in this repository,
tracked by Git. Every harness the team uses must read the same files:
one real copy of each thing, and an import or a config line where a
harness looks somewhere else.

Work through the steps in order. Do not change any file before I approve
the plan at the end of step 1.

## 1. Discover, then plan

- Read what exists: `AGENTS.md`, `CLAUDE.md`, `GEMINI.md`, `.agents/`,
  `.claude/`, `.cursor/`, `.codex/`, `.mcp.json`, `opencode.json`, `.gitignore`.
- List the skills, rules, memory notes and MCP servers you found, and where.
- Look for the same things about this project in my home folder, such as
  `~/.claude/skills`, `~/.claude/rules` and `~/.claude/projects`. List names
  only, and copy nothing without my yes. Never open credential files.
- Ask me: which harnesses does the team use? Does anyone run Claude Code on
  Windows? Which of the things you found are for the team, and which are personal?
- Then show me the plan: each file you will create, move or delete.
  Wait for my approval. Work on a new branch.

Build adapters only for the harnesses the team uses. If one is not named in
this prompt, read its current docs before you write its files.

## 2. Layout

Build this, leaving out what the team does not need:

```
AGENTS.md                    the entry point, real file
CLAUDE.md                    Claude Code: imports AGENTS.md and the rules
.mcp.json                    Claude Code: MCP servers
opencode.json                OpenCode: rules, memory, MCP servers
.claude/
  settings.json
  skills -> ../.agents/skills  the only symlink
.agents/
  README.md                  how each harness is wired
  rules/*.md                 always-on rules, real files
  skills/<name>/SKILL.md     skills, real files
  memory/MEMORY.md           team memory index
  memory/local/              personal, git-ignored
  plugins/<name>/            Antigravity: MCP servers, see step 7
```

- `AGENTS.md` is short: what the project is, what applies to every change,
  and where the skills, rules and memory are. A line stays only if most tasks
  need it, the code does not already show it, and no skill or rule says it.
- If there is a `CLAUDE.md`, move its content into `AGENTS.md` first, then
  replace it with the imports from step 4. What fails the test above moves to a skill, a
  rule or the docs. Nothing is dropped without telling me.
- `.agents/README.md` has one table: a row per harness, with columns for
  entry, skills, rules, memory and MCP.
- If `.gitignore` hides any of these files, fix it. Add
  `/.agents/memory/local/` and `/.claude/settings.local.json`.
- If the team does not use Claude Code, skip `CLAUDE.md` and `.claude/`.
- Add no symlink except `.claude/skills`. On Windows a symlink checks out as a
  text file unless Developer Mode is on.

## 3. Skills

- Move every project skill to `.agents/skills/<name>/SKILL.md`, with `name`
  and `description` frontmatter. The description says when to use the skill,
  in the words a developer would type.
- Antigravity, OpenCode and DSH read that folder. Claude Code does not, so
  link `.claude/skills` to it, after moving out anything already there.
- Check each skill against the code. If it teaches a library or a pattern
  this repo does not use, show me and propose an edit.
- List every skill copied from someone else in
  `.agents/skills/THIRD-PARTY-NOTICES.md`: source, version, licence.

## 4. Rules

- A rule loads on every task, so keep rules few and short. If it matters for
  one area only, it is a skill. If it fits one developer only, it goes to
  `.agents/memory/local/`.
- One real file per rule in `.agents/rules/`, starting with this frontmatter.
  Antigravity needs it:

```
---
trigger: always_on
---
```

- Antigravity loads `.agents/rules/` by itself.
- Claude Code: `CLAUDE.md` holds only imports, one per line: `@AGENTS.md`, then
  `@.agents/rules/<name>.md` for each rule.
- OpenCode: list each rule in `instructions` in `opencode.json`.
- DSH loads no rules. Add this line to `AGENTS.md`: "A harness that doesn't
  auto-load `.agents/rules/` (DSH) must read every file there first."

## 5. Memory

- Turn Claude Code's auto memory off for this repo: `"autoMemoryEnabled": false`
  in `.claude/settings.json`. If another harness keeps its own memory, tell me
  how to turn that off.
- Create `.agents/memory/MEMORY.md`, an index with one line per note. Each
  fact is its own file, `.agents/memory/<topic>.md`, with `name` and
  `description` frontmatter.
- Create `.agents/memory/local/MEMORY.md` the same way, for personal notes.
- Add a `memory` rule: read both indexes at the start of a task; save a note
  when the user corrects you, states a standing preference, or you find a trap
  the code does not show; team facts in `memory/`, one person's devices and
  preferences in `memory/local/`; never secrets.
- Add both indexes to `instructions` in `opencode.json`, and a line in
  `AGENTS.md` that says to read them at task start.

## 6. MCP servers

- Use only the servers the team already has, or the ones I name. Add none of
  your own. If there are none, skip this step.
- Write the same command into each harness's own file:
  - Claude Code: `.mcp.json`, under `mcpServers`, with `command` and `args`
  - Antigravity: `.agents/plugins/<name>/mcp_config.json`, the same shape
  - OpenCode: `opencode.json`, under `mcp`, with `"type": "local"` and
    `command` as one array
  - DSH: the user's profile only. Put a snippet to paste in `.agents/README.md`
- No token goes into a committed file. A server that needs one reads it from
  the environment. Look up the syntax in each harness's docs, and list the
  variables in `.agents/README.md`.
- Give each server a short rule or skill that says when to use it.

## 7. Plugins

- Of these harnesses, only Antigravity reads `.agents/plugins/`. Use a plugin
  only to give Antigravity an MCP server: `.agents/plugins/<name>/` with a
  `plugin.json` (`name`, `description`) and the `mcp_config.json` from step 6.
- If the team does not use Antigravity, or has no MCP server, skip this step.
- Keep a plugin's rule in `.agents/rules/` and its skills in
  `.agents/skills/`, where the other harnesses can reach them too.

## 8. Limits

Write these in `.agents/README.md`, as far as they apply:

- Hooks do not travel between harnesses. If a check must always run, put it in
  the build or CI. List any existing hook that should move there.
- On Windows, Claude Code finds no skills unless `.claude/skills` is a real
  symlink: turn on Developer Mode and clone with
  `git clone -c core.symlinks=true`. The other harnesses need nothing.
- DSH follows the rules only because `AGENTS.md` asks it to.

## 9. Verify

Run these and show me the output:

- `find . -path ./.git -prune -o -type l ! -exec test -e {} \; -print`
  prints nothing (no broken symlinks).
- `git ls-files -s | grep ^120000` lists only `.claude/skills`, once the files
  are staged.
- Every path imported in `CLAUDE.md` and listed in `opencode.json` exists,
  except the git-ignored `local/MEMORY.md`.
- Every JSON file you wrote parses.
- `git status --short` shows only files from the plan, and nothing from
  `.agents/memory/local/`.

You can only test the harness you run in. For the others, give me this check
to paste into a fresh session of each, with the names filled in:

> Do not change any file. From your context, without opening files first:
> quote the first heading of `AGENTS.md`, list the always-on rules, list the
> project skills and list the MCP servers. Then read
> `.agents/memory/MEMORY.md` and name its entries. Expected: <rules>,
> <skills>, <servers>, <memory entries>. Report PASS or FAIL per item, and
> name anything missing or listed twice.

Finish with a short report: what works, what is not tested yet, and what I
still have to do by hand.

## Do not

- commit secrets, tokens or personal notes
- keep a second copy of a rule or a skill; point to the first one
- bloat `AGENTS.md`
- add skills, rules or servers nobody asked for
- say a harness works when you have not seen it work
````
