---
trigger: always_on
---

# Chrome DevTools MCP

The `chrome-devtools` MCP server (`chrome-devtools-mcp --autoConnect`) drives a running Chrome with remote debugging enabled. It attaches to that browser and never launches its own.

## When to use it

Use it for work that needs a real browser: reading a web page or design artifact that needs JavaScript, checking a GitHub Actions page or a docs site you can't fetch, or inspecting network requests and console output. Don't use it for anything a plain HTTP fetch, `gh` or the repo's own files can answer. It has nothing to do with the Android or iOS apps.

## Enable remote debugging first

In Chrome (136+), open `chrome://inspect/#remote-debugging` and turn on remote debugging. When a tool call first connects, Chrome prompts you to allow the connection. If the server can't connect, ask the user to enable it there; don't start a browser through Playwright, Puppeteer or the MCP itself.

- Don't close the user's tabs or navigate away from a page they have open unless asked.
