---
trigger: always_on
---

# Chrome DevTools MCP

The `chrome-devtools` MCP server (`chrome-devtools-mcp --browser-url=http://127.0.0.1:9222`) drives a Chrome you started yourself. It attaches to that browser and never launches its own.

## When to use it

Use it for work that needs a real browser: reading a web page or design artifact that needs JavaScript, checking a GitHub Actions page or a docs site you can't fetch, or inspecting network requests and console output. Don't use it for anything a plain HTTP fetch, `gh` or the repo's own files can answer. It has nothing to do with the Android or iOS apps.

## Start Chrome first

Chrome only opens a debugging port on a non-default profile. Start a separate instance on port 9222:

- macOS: `open -na "Google Chrome" --args --remote-debugging-port=9222 --user-data-dir="$HOME/.cache/chrome-devtools-mcp"`
- Linux: `google-chrome --remote-debugging-port=9222 --user-data-dir="$HOME/.cache/chrome-devtools-mcp"`
- Windows: `"C:\Program Files\Google\Chrome\Application\chrome.exe" --remote-debugging-port=9222 --user-data-dir=%LOCALAPPDATA%\chrome-devtools-mcp`

Check it with `curl -s http://127.0.0.1:9222/json/version`. If nothing answers, ask the user to start Chrome this way; don't start a browser through Playwright, Puppeteer or the MCP itself.

- Any local program can control a browser on that port: don't sign in to sensitive sites in that profile.
- Don't close the user's tabs or navigate away from a page they have open unless asked.
