# tools/quicktest — running things without Gradle's overhead

> Loads itself: Claude Code reads this file the first time an agent reads any file in this folder.

Run both from CrystalGUI's root, with `python -I`.

| Script | Does |
|---|---|
| `harness.py` | starts the GL debug harness with java directly |
| `qt.py` | runs JUnit tests (`qt.py ClassName ...`, never the whole suite) |

## `harness.py` — the way to launch the harness

```bash
python -I tools/quicktest/harness.py --build --mode=cgui-desktop --rhi=vulkan --seconds=5   # after editing Java
python -I tools/quicktest/harness.py --mode=cgui-desktop --rhi=vulkan --seconds=5           # otherwise: no Gradle
python -I tools/quicktest/harness.py -Dcrystalgraphics.harness.background=true -Xlog:gc --mode=cgui-gallery --seconds=5
```

| | |
|---|---|
| `--build` | only after a **Java** change. Without it the last build of any kind runs, and a newer source file is named |
| Shaders, stylesheets, other assets | **no build**: read from the source `resources` folders and hot reloaded, so save while the window is open |
| Arguments | `-D`, `-X` and agents go to the JVM; `-P` (`cgExample`, `harness.assetRoots`) to Gradle, and builds; the rest to the scene |
| Builds beside it | safe: it runs from its own copy and takes Gradle's output locks while copying |
| VFX kits | mounted only for a scene whose descriptor says `.playsKits()` |
| Still `runHarness` | `-Pharness.downlevel=...` |

An unattended run passes `--seconds=N`. Scenes and their switches: `gl-debug-harness/AGENTS.md`.

`harness.gradle` is how `--build` records the launch (`build/harness-launch.json`). A step `runHarness` takes only as it
runs (a `doFirst`) is not recorded: put it in the harness itself, or in both.
