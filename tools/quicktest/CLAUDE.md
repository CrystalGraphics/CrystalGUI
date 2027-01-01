# tools/quicktest — running things without Gradle's overhead

> Loads itself: Claude Code reads this file the first time an agent reads any file in this folder.

Run them from CrystalGUI's root, with `python -I`.

| Script | Does |
|---|---|
| `harness.py` | starts the GL debug harness with java directly |
| `fastbuild.py` | compiles what changed for `harness.py --build`, without Gradle |
| `qt.py` | runs JUnit tests (`qt.py ClassName ...`, never the whole suite) |

## `harness.py` — the way to launch the harness

```bash
python -I tools/quicktest/harness.py --build --mode=cgui-desktop --rhi=vulkan --seconds=5   # after editing Java
python -I tools/quicktest/harness.py --mode=cgui-desktop --rhi=vulkan --seconds=5           # what is built already
python -I tools/quicktest/harness.py --check                                                # does it compile?
python -I tools/quicktest/harness.py -Dcrystalgraphics.harness.background=true -Xlog:gc --mode=cgui-gallery --seconds=5
```

| | |
|---|---|
| `--build` | only after a **Java** change: javac compiles what changed, and the users of any class whose public shape did. Without it what was last built runs, and a newer source file is named |
| `--check` | the same build, then exit. **Use it instead of `gradlew compileJava`** for the modules the harness loads: not a test source set or anything under `runtime/mc` |
| Gradle | `--build` runs it only the first time, after a build file changes, for a `-P`, or with `--gradle` |
| Shaders, stylesheets, other assets | **no build**: read from the source `resources` folders and hot reloaded, so save while the window is open |
| Arguments | `-D`, `-X` and agents go to the JVM; `-P` (`cgExample`, `harness.assetRoots`) to Gradle, and builds; the rest to the scene |
| Builds beside it | safe: it runs from its own copy and takes Gradle's output locks while copying |
| VFX kits | mounted only for a scene whose descriptor says `.playsKits()` |
| Still `runHarness` | `-Pharness.downlevel=...` |

An unattended run passes `--seconds=N`. Scenes and their switches: `gl-debug-harness/AGENTS.md`.

`harness.gradle` records, each time Gradle builds, the launch (`build/harness-launch.json`) and how each module compiles
(`build/harness-modules/`). A step `runHarness` takes only as it runs (a `doFirst`) is not recorded: put it in the
harness itself, or in both.

`fastbuild.py` keeps each module's classes in `build/fast/` and never writes Gradle's output. Delete that folder if a run
behaves as its source does not, and say what happened. After changing it, or the compiler in `qt.py`, run
`python -I tools/quicktest/test_fastbuild.py`.
