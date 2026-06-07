# Chicken You Too Beautiful

`Chicken You Too Beautiful` is a playful IntelliJ IDEA plugin that adds build/run celebrations, a themed IDE background, a progress-bar mascot, and a basketball mini-game inside a right-side tool window.

## Features

- A right-side basketball tool window with session time and build/run counters.
- A charge-based basketball mini-game with arc preview, scoring, and auto-shoot on successful build/run events.
- Small popup images for build/run success and failure events.
- A themed IDE editor/background image with dark and light theme support.
- A progress-bar mascot animation.
- Compact in-tool-window settings for text notifications and background opacity.

## Requirements

- Java 17+
- IntelliJ IDEA 2024.3+

The current plugin target is `sinceBuild = 243`, which means IntelliJ IDEA 2024.3 or newer. The plugin depends on `com.intellij.modules.java`, so it is intended for IntelliJ IDEA rather than every JetBrains IDE.

## Build

This project is configured for the IntelliJ Platform Gradle Plugin and a local IntelliJ IDEA Community installation:

```powershell
gradle buildPlugin
```

Run a sandbox IDE:

```powershell
gradle runIde
```

The project currently does not include a Gradle Wrapper. You can build from the IDE Gradle panel, or install Gradle locally and add a wrapper later:

```powershell
gradle wrapper --gradle-version 9.0.0
```

## Marketplace

Prepared marketplace materials are in:

```text
docs/marketplace/
```

Before uploading, verify that all bundled visual assets are licensed for public distribution.
