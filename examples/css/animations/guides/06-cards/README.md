# Night Birds: the mod for Cards

A table with cards, where everything can be pressed and pulled, and nothing glides. This is the mod you start from in [Cards](../../../../../docs/css/animations/guides/06-cards.md).
The one with all five animations is [here](../06-cards-finished/).

## Before you run it

**These guides need a newer version of CrystalGUI than 0.0.1**, the latest public one. This project uses 0.0.1, so it
won't compile yet. When a newer version is out, change `0.0.1` to that version in `build.gradle.kts`, and in both places
in `src/main/resources/META-INF/mods.toml`.

The project is for Forge on Minecraft 1.20.1, and needs Java 17 or newer to run Gradle. To start the game, open a
terminal in this folder. On Windows, run `gradlew.bat runClient`. On a Mac or Linux, run `./gradlew runClient`. For
another version or loader, start from its usual mod template, set it up with
[CrystalGUI's setup guide](../../../../../docs/CGUI_SETUP.md#one-version), then copy in `src/main/java`,
`src/main/resources/assets` and `src/main/resources/META-INF/services`.

## What's been tested

- **The Java** compiles against CrystalGUI's current code, and its app has been opened to take the guide's pictures.
- **This folder hasn't been built or run as a project of its own**, so its Gradle and Forge files haven't been tested.
  Other versions and loaders haven't been tested either.
