---
trigger: always_on
---

# No large downloads or installs

Never download or install anything large without the user asking for it: SDK packages, emulator or system images, iOS simulator runtimes or platforms (`xcodebuild -downloadPlatform`), toolchains, Docker images, model weights or large datasets. This holds even when a spec, a skill or a build step says to use one, and even when it would only be used to verify your work. Don't offer the download as the fix either.

- When a check needs a runtime, device or tool that isn't installed, verify as far as the installed toolchain allows (for example `swiftc -typecheck` against the built `Shared` framework instead of a simulator run), then report what is left unverified.
- If the user wants the download, say what it costs (download size and disk) before starting it.
- Small project dependencies that a normal Gradle build or `npx` fetches are fine.
