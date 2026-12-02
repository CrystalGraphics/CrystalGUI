# Wolf quest, after *Write your first rules*

This is the whole mod as it should be at the end of [Write your first
rules](../../../../docs/css/introduction/03-write-your-first-rules.md).

The stylesheet has its first three rules: gold text, a dark blue-green panel and a deep yellow button. It starts from
[`02-put-the-quest-panel-on-the-screen`](../02-put-the-quest-panel-on-the-screen/), and only `quest.css` is different.

## Before you run it

**These lessons need a newer version of CrystalGUI than 0.0.1**, the latest public one. This project uses 0.0.1, so it
won't compile yet. When a newer version is out, change `0.0.1` to that version in `build.gradle.kts`, and in both places
in `src/main/resources/META-INF/mods.toml`.

The project is for Forge on Minecraft 1.20.1, and needs Java 17 or newer to run Gradle. To start the game, open a
terminal in this folder. On Windows, run `gradlew.bat runClient`. On a Mac or Linux, run `./gradlew runClient`. For
another version or loader, start from its usual mod template, set it up with
[CrystalGUI's setup guide](../../../../docs/CGUI_SETUP.md#one-version), then copy in `src/main/java`,
`src/main/resources/assets` and `src/main/resources/META-INF/services`.

## What's been tested

- **The Java** is compiled with CrystalGUI's current code, as part of CrystalGUI's own build. The same Java runs in
  Forge 1.20.1 whenever the Introduction's pictures are taken.
- **The stylesheet** is made from the lesson's steps. The lesson's pictures were taken in the game after those steps.
- **This folder hasn't been built or run as a project of its own**, so its Gradle and Forge files haven't been tested.
  Other versions and loaders haven't been tested either.
