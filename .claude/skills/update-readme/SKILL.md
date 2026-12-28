---
name: update-readme
description: Use when a Rollit release is merged into main, when a build.gradle file changes, or when asked to refresh the README or its feature list. Also use when README.md no longer matches what the app does.
---

# Update README

The feature list in `README.md` tells players what the current code of the app can do. It is a full summary, rebuilt from the code each time, not a changelog.

## Steps

1. Read `README.md` and `AGENTS.md`. `AGENTS.md` shows where things live, but it can be out of date: the code decides.
2. Start from what the user can reach: `MainActivity.kt`, then every file in `ui/screens/`, then the components those screens call. Read `DiceType.kt`, `RollViewModel.kt`, `SettingsSheet.kt` and `res/values/strings.xml`. List the `values-*` folders for the supported languages.
3. Keep a feature only if you can name the screen and the control, gesture or automatic behavior through which the user gets it. State fields, unused composables, unused strings, Gradle dependencies and `.agent/plan.md` do not prove a feature.
4. Rewrite the block between the markers in the format below.
5. Edit only `README.md`. If the block is already correct and complete, change nothing.

## Format

```markdown
<!-- features:start -->
- **Short name**: one sentence on what the player can do.
<!-- features:end -->
```

- English, present tense, one line per feature, most important first.
- Merge closely related behaviors into one line, but leave no feature out.
- Describe what the player sees. Class names, libraries and version numbers stay out.
- The block holds features only. The app shows ads, so never call it ad-free. A screen the user opens on purpose to support the app counts as a feature.

Everything outside the markers stays exactly as it is: logo, introduction, preview image and Play Store link.

**If the markers are missing:** put them, with the new list between them, in place of the bullet list under `## Features`. Keep the image and the link that follow the list.

## Check before finishing

- Each line has a screen, control, gesture or behavior in the code behind it.
- Each user-facing control on the main screen and in the settings sheet is covered by a line.
- Each marker appears once, and nothing outside them changed.
