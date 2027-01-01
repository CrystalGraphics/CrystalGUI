# CrystalGUI — the build, and adding a Minecraft version

The one document for how this build is laid out, how to run and verify it, and how to add a Minecraft
version. **CrystalGraphics is the parent and owns the shared mechanism** — read
[`CrystalGraphics/docs/BUILD.md`](../CrystalGraphics/docs/BUILD.md) first for the node tree, the
toolchain table, the pins and stub mode; this file adds what is CrystalGUI's. Code that has to run on
every version: [`CGUI_CROSS_VERSION.md`](CGUI_CROSS_VERSION.md).

---

## What it produces

| Artifact | Task | Notes |
|---|---|---|
| `build/libs/crystalgui-<v>.jar` (~13 MB) | `singleJar` · `checkSingleJar` | the engine, the workbench and every loader host. **Requires `crystalgraphics-<v>.jar` beside it** |
| `build/libs/crystalgui-language-<v>.jar` (~4 MB) | `languageJar` · `checkLanguageJar` | optional second mod (`crystalgui_language`): tree-sitter grammars and natives, `language/`. **No engine band**: a client downloads its own (ECJ, JDT, Rhino, CFR) at load, from `download/locations.json`, and `checkLanguageJar` refuses `assets/crystalgui/engines/`. The host jar never names it |

Both install unchanged on every supported loader and version (the list, and the refused versions with
their reasons, are in § *Supported versions* below).

## Requirements

- Everything CrystalGraphics needs (JDK 25, and JDK 21/17/8 installed; Gradle 9.5.1; config cache off).
- `git clone --recursive` — `taffy/`, `gl-debug-harness/`, `CrystalGraphics/` and `docs/` are submodules. `docs/`
  is optional, so nobody who builds on CrystalGUI downloads it: `git submodule update --init --checkout docs` fetches it. Without it,
  everything builds but the example mods.
- For real clients: PrismLauncher, one instance per target, and `local.properties` (copy
  `local.properties.example`; forward slashes on Windows):

```properties
prismLauncherExe = C:/Users/you/AppData/Local/Programs/PrismLauncher/prismlauncher.exe
prismInstance.1201forge = C:/Users/you/AppData/Roaming/PrismLauncher/instances/Crystal 1201 Forge
prismInstanceJoml = 1710, 1165forge          # every label below Minecraft 1.19.3
```

## Layout

| Path | What |
|---|---|
| `core/`, `language/`, `taffy/` | the abstract modules: Java 25, each with a Java 8 copy for consumers below 25. `core` names no Minecraft, loader or LWJGL type (import guard) |
| `runtime/mc/1710/` | Forge 1.7.10 host (RetroFuturaGradle). A module of its own on purpose |
| `runtime/mc/modern/` | Stonecutter tree — `common`, `forge`, `neoforge`, `fabric` branches; a node per version, each depending on CrystalGraphics' node of the same version |
| `runtime/mc/legacy/` | Forge 1.8.9 / 1.10.2 / 1.12.2 tree |
| `runtime/mc/shared/`, `forge-stubs/` | Java 8 pieces merged once: mixin plugin, the Forge and NeoForge `@Mod` classes |
| `runtime/mc/modern/build-logic/` | convention plugins (`cg-java`, `cg-modern-loader`, `cg-modern-common`, `cg-legacy-loader`, `cg-single-jar`, `cg-descriptors`) and `cgbuildlogic/` (`ProdSmoke`, `uniminedDevRun`, `ShadowUtils`) |
| `gradle/module_integration/` | how CrystalGraphics is wired in: `composite.settings` (substitutions), `integration` (compile deps), `crystalgraphics-run` (ModDevGradle dev runs) |
| `download/locations.json` | every runtime download address — see `download/CLAUDE.md` |
| `samples/fieldnotes/` | **a build of its own**, not in this one: a CrystalGUI app shipped as one jar over three loaders on `singlejar { targets {} }` — the worked example for a platform-abstract project. Its README says how to build and drive it |

**Two source sets per loader module**: `main` → the host jar, `lang` → the language jar. `:language` is
on `langCompileOnly` only, so a host class naming it is a compile error. Where the host needs the other
jar, it publishes a seam it cannot name (`DesktopTest.onFrame`).

**Both jars' mod descriptors are generated, never checked in.** `mods.toml`, `neoforge.mods.toml`,
`fabric.mod.json` and `mcmod.info` come from `cgDescriptor` and `cgLangDescriptor` in
`cg-descriptors.gradle.kts`, written to `build/descriptors/merged/` and `build/descriptors/language/` and merged into each jar. The language
jar is a mod through these and its `@Mod` classes, and starts from a CrystalGraphics lifecycle listener:
[`CGUI_LANGUAGE_STACK.md`](CGUI_LANGUAGE_STACK.md) § 1a.

**Java levels are CrystalGraphics'** (its `docs/BUILD.md` § *Layout*). Never lower an abstract module's Java
to suit a consumer — and javac does not check the API: a Java 9+ call fails on a Java 8 instance unless
jvmdg stubs it.

**Included by another build** (`gradle.parent != null`): only the loader and common node of ONE target —
the node claiming what a consumer's `com.crystalgui.settings` names in the `singlejar.checkout.target`
system property, else `forge` 1.20.1 — with no 1.7.10, no legacy tree, no `consumer-plugin`, and no harness
unless `-Dcrystalgui.harness=true`. Its `singleJar` then carries that target's variant alone; the 1.7.10
entries in the pipeline are conditional on `has1710` for exactly this. CrystalGraphics' `targets {}`
resolves the same property, so both builds pick the same node.

## Commands

```bash
python -I CrystalGraphics/tools/devbuild/tests.py <Class or "pattern">...     # TESTS, every module's; Gradle's test tasks only if this fails
./gradlew :core:compileJava                                 # enforces the Minecraft/Forge/LWJGL import guard
./gradlew :runtime:mc:1710:compileJava                      # not in :core:check -- what a deletion from core/ breaks silently
./gradlew checkAllTargets                                   # every node compiles -- once Minecraft host work is done, never otherwise
./gradlew singleJar languageJar checkSingleJar checkLanguageJar
./gradlew deploySingleJars                                  # both, plus CrystalGraphics', into every Prism instance
python -I CrystalGraphics/tools/devbuild/tests.py DevicePipelinesTest         # every shader CrystalGraphics ships, on a real GL and Vulkan device
./gradlew :runtime:mc:modern:<branch>:<version>:serverSmoke -PcgAcceptEula   # nodes with a dev run
./gradlew :runtime:mc:1710:serverSmoke
python runtime/mc/legacy/server_smoke.py --java <java8> 1.12.2 1.10.2 1.8.9  # legacy: no serverSmoke task; jars first (§ Legacy Forge servers)
./gradlew prodSmoke                                         # THE SWEEP: 30 clients, one per major -- the wide check
./gradlew prodSmoke -PcgTargets=<label>,<label>             # just these; deploys both jars first
./gradlew prodSmoke -PcgNoDeploy                            # installed jars only; 4 clients at a time (-PcgBatch=<n>;
                                                            # 8 at once crashed a workstation)
./gradlew prodSmoke -PcgTargets=all                         # every instance (104): not a routine check
./gradlew checkFootprint                                    # build outputs under the budget (700 MB)
```

| Flag | Effect |
|---|---|
| `-PcgAcceptEula` | writes `eula=true` into a smoke run's directory (the build never accepts it silently) |
| `-PcgNoLanguage` | leave the language mod out of a dev run or deploy — the degraded path |
| `-PcgExample=<name>[,<name>]` | which example mods Forge 1.20.1's dev run loads beside CrystalGUI, by name or by path under `examples/` (`bank`, `css/core/starter`): the bank by default, `none` for none. A mod's id is its folder's name, or the one in its own `mods.toml`. The bank is in the launcher, and B opens it in a world |
| `-PcgStudioMods=<folder>` | the picture studio's renamed copies of example mods, each a project `:examples:studio:<its folder>`, which `-PcgExample=studio/<its folder>` runs. `tools/studio/studio.py` sets both, so several pages' mods share one game |
| `-PcgGameDir=<name>` | the folder Forge's dev client runs in, `runs/<name>` instead of `runs/client`: its own worlds, settings and saved windows. The docs' pictures use `studio` ([`tools/studio/README.md`](../tools/studio/README.md)) |
| `-PcgDownloadEngines` | a dev run without the staged engine bands: it downloads its band at load as a shipped jar does. Empty `<game>/crystalgui/cache/engines` first to see a first launch; the log then says `[cgui-lang] engine band <band> downloaded: Java open, JavaScript open` |
| `-PcgRealNodes=`, `-PcgStubs=false` | real toolchains (CrystalGraphics' doc) |
| `-PcgSmokePort=` | when 25599 is taken |
| `-PcgJoin=host:port`, `-PcgProbe`, `-PcgProbeRole=watcher` | two-process runs and the connection probe; on a modern `runClient`, `-PcgJoin` joins that server |
| `-PcgLiveServer` | `runServer` as a server dev clients can join: no console window, offline mode, port `-PcgSmokePort`. On 1.7.10 the port only: `run/server` is already offline and its `eula.txt` is written by hand |
| `-PcgUser=<name>`, `-PcgClientDir=<dir>` | a `runClient`'s player name, and its own game directory for a second client (copy the first client's `options.txt` in, or a modern first-launch screen stops it joining) |
| `-PcgExtraMods=<jar>,…` | deploy another mod beside ours — into the `-PcgTargets` instances only, and removed by the next deploy |

## Why `runHarness` starts faster than the other tasks

**Agents launch with `CrystalGraphics/tools/devbuild/harness.py`, never `runHarness`** (its `CLAUDE.md`). What follows
is about a person's Gradle run, from an IDE or a terminal.

A build creates every Minecraft node (about 100 projects) before any task runs, and that is a third of a harness
run's time. `./gradlew :gl-debug-harness:runHarness …` as the only task creates none: a warm run takes about 9 s
instead of 13, a new Gradle process about 25 s instead of 45. Any other task, or one mixed with it, gets every node.
`-PcgNodes=none` does the same for another engine-only task, such as `:core:compileJava`. A harness run also loads no
example mod but those `-PcgExample` names.

**A task of one node loads only that node**: `:runtime:mc:modern:forge:1.20.1:runClient` configures that node, its
common node and the engines, and skips the 1.7.10 host and every other version. A warm launch of 1.20.1 reaches the
game's JVM in about 10–13 s instead of 16–25 s. A node of another version also loads the 1.20.1 forge node, which
Stonecutter keeps active. `-PcgAllNodes` restores every node; any other task, or a mix of nodes, loads them all.

**`runClient` and `runHarness` use the configuration cache**: Gradle keeps the set-up it did and skips it on the next
run, taking a warm harness run from about 7 s to 4 s and a warm Forge 1.20.1 `runClient` to its game's JVM from about
9 s to 5 s. `gradle.properties` turns it on and `CrystalGraphics/gradle/client-run-cache.gradle.kts` opts every task of
any other build out, so those run without it. It works on every Fabric, NeoForge and Forge 1.17+ node that has a
`runClient`; Forge 1.8 to 1.16 (Unimined) and 1.7.10 (RetroFuturaGradle) build without it and print problems they did
not act on.

- **A modern node's `runClient` reads the build folders, not a copy** (the copy's folder is named when the build is set
  up, which a cache hit would reuse): do not rebuild under an open game, or run it with `--no-configuration-cache`.
- **Never read a folder a run writes to while the build is set up** (`listFiles`, `walkTopDown` over the checkout,
  `harness-output/`, `crystalgraphics/`, `runs/`): Gradle records each file it saw, and one that changed throws the
  set-up away, about 40 s a run. `Calculating task graph as configuration cache cannot be reused because …` names it.
- **The harness's `-D` flags are read as it starts**, so a changed flag reaches it and keeps the set-up. A changed
  `--args` or `-P` is another set-up.
- The scripts (`output-locks`, `run-copies`, `cpu-ceiling`) keep their actions in classes holding no script reference,
  which is what the cache can store; the lock service is called through a JDK type, since the cache can restore it from
  another load of the same script.

## Building while something else builds or runs

- **Builds may run at once, any number of sessions of them**: never wait for another's, or ask one to hold off. A task
  locks the `build/` folders it writes or reads while it runs (CrystalGraphics'
  [`docs/BUILD.md`](../CrystalGraphics/docs/BUILD.md) § *Building while something else builds or runs*).
  `-PcgNoOutputLocks` turns it off.
- **Together they stay on half the machine's threads**; games get all of them. `-PcgCpus=<n>` changes it, `0` lifts it.
- **A dev run reads its own copy** of what the build wrote: its classpath, its mod folders and CrystalGUI's engines
  (`gradle/run-copies.gradle.kts`, under `build/run-copies/`). So rebuilding under an open harness or `runClient`,
  on any loader, does not touch it. Hot reload still reads the sources. `-PcgNoRunCopies` turns it off.
- **Still read from the build folders**, so rebuilding under one can end in a `NoClassDefFoundError` for a class that
  exists: Fabric below 1.17, and a game an IDE starts itself rather than through the Gradle run task.
- A game holds `CrystalGraphics/build/shader-toolchain`, which it downloads into: `clean` fails on it while one is open.
- A mod that includes this checkout gets the locks for CrystalGUI's tasks, not for its own: its compile and its dev
  runs read the jars here unlocked and uncopied.

## Releasing

**One button: Actions → Release → Run workflow** (`.github/workflows/release.yml`). It runs from `master`
on GitHub, never from a local checkout. From a terminal:

```bash
gh workflow run release.yml -R CrystalGraphics/CrystalGUI --ref master -f bump=patch      # patch | minor | major | as-is
gh workflow run release.yml -R CrystalGraphics/CrystalGUI --ref master -f version=0.0.2   # exactly this
gh run watch -R CrystalGraphics/CrystalGUI                                                 # follow it
```

**Before running it**: if any engine `.shader`, `.glsl` or `.compute` changed since the shipped pipeline list was last
refreshed (`git log -1 -- CrystalGraphics/core/src/main/resources/assets/crystalgraphics/pipelines/recorded.txt`),
refresh it first (`CrystalGraphics/docs/PRECACHE.md` § *The shipped pipeline list*). A stale list builds Vulkan
pipelines at their draws on every player's first launch.

In order:

1. CrystalGraphics moves to its `master`. When that commit is not a released version, it is released first:
   a patch version, published, committed, tagged and pushed, with a GitHub release.
2. CrystalGUI's `modVersion` is set; `apiCheck`, `checkSingleJar` and `checkLanguageJar` run; everything,
   the consumer plugins included, is published to Cloudsmith.
3. Only then: a commit with the version and the submodule pointer, the tag `v<version>`, the push, and the
   GitHub release with both jars.

| Secret | Set on | Holds |
|---|---|---|
| `CLOUDSMITH_USERNAME` | the organization, shared with CrystalGUI and CrystalGraphics | the Cloudsmith service account's **slug**, not its display name |
| `CLOUDSMITH_PASSWORD` | the same | that service account's API key |
| `CRYSTALGRAPHICS_TOKEN` | CrystalGUI | a fine-grained token, Contents: read and write on CrystalGraphics, for step 1. It expires |

Which account owns what, and how to rotate each: `operations/release.md` in CrystalPlans (maintainers).

| A run fails at | What it left | Then |
|---|---|---|
| any step before *Build, check and publish* | nothing | fix on `master`, run again |
| *Build, check and publish*, in the build or a check | nothing | fix on `master`, run again |
| the same step, `401 Unauthorized` on a `PUT` | nothing: the first upload was refused | the two Cloudsmith secrets are wrong — a stray space in either is enough |
| the same step, after some uploads | part of the version on Cloudsmith | delete that version's packages on Cloudsmith, or release the next version |
| *Commit, tag and push* or *GitHub release* | the version published, untagged | tag the release commit `v<version>` by hand and push it |

A version that went out broken is taken back with **Retract** (`.github/workflows/retract.yml`): it deletes
that version's `com.crystalgui` packages on Cloudsmith, its GitHub release and its tag, and leaves the release
commit. Then release the same version again with `-f version=<version>`.

```bash
gh workflow run retract.yml -R CrystalGraphics/CrystalGUI --ref master -f version=0.0.1
```

What a Linux runner needs that a Windows checkout hides:

- `gradlew` committed executable — `git update-index --chmod=+x gradlew`. At `100644` the run dies with
  `./gradlew: Permission denied`.
- Zulu JDKs: RetroFuturaGradle (1.7.10) asks for Azul's by vendor.
- The JDKs handed to Gradle through `org.gradle.java.installations.fromEnv`, since it does not look where
  `setup-java` installs them.

| Command | Publishes to |
|---|---|
| `./gradlew publish` with `CLOUDSMITH_USERNAME`/`CLOUDSMITH_PASSWORD` set | Cloudsmith, `cloudsmith.repository` in `gradle.properties` |
| `./gradlew publish` without them, or `publishToMavenLocal` | Maven local, for a consumer testing an unreleased build |

Consumers read `https://dl.cloudsmith.io/public/crystalgraphics/crystalgraphics/maven/`
([`CGUI_SETUP.md`](CGUI_SETUP.md)). The mechanism is `CrystalGraphics/singlejar-logic/README.md` § *Publishing*.

| Coordinate | What | Consumer |
|---|---|---|
| `com.crystalgui:core` | the engine — jar, `java8` copy, sources, javadoc | compiles against it |
| `com.crystalgui:taffy` | the layout engine (MIT) | comes with `core` |
| `com.crystalgui:crystalgui` | the shipped jar | runs it in a dev client, with `com.crystalgraphics:crystalgraphics` |
| `com.crystalgui:crystalgui-language` | the optional language mod | runs it, if wanted |

**The API is checked on every build.** Each library's public declarations are committed as
`api/<artifact>.api`; `apiCheck`, part of `check`, fails when one is gone or changed and the major
version has not moved. The file is the API as last RELEASED, so additions never fail. At a release, or
after a deliberate major break, `./gradlew apiDump` rewrites it — commit the diff with the change.

The consumer plugins `com.crystalgui` and `com.crystalgui.settings` publish with them (`consumer-plugin/`,
an included build, Java so any consumer Gradle loads it). Their use is `CGUI_SETUP.md`.

`core`'s metadata carries CrystalGraphics' `core` and `platform`, `taffy`, JOML 1.10.5, gson 2.2.4,
log4j-api 2.0-beta9 and two annotation packages — each the oldest any target ships. `language` is not
published: nothing outside CrystalGUI compiles against it.

## Running Minecraft

A loader module is the only thing that sees what crosses the loader seam — networking, the workspace
over a wire, platform services, class loading on a server. `headlessTest` reaches no loader and the
harness is a client by design.

**Start a Minecraft dev client or server with `mc.py`, never `runClient`/`runServer`**. Gradle takes minutes to get
there; this compiles what changed and starts the game:

```bash
python -I CrystalGraphics/tools/devbuild/mc.py forge 1.20.1 --build                                   # the client, after editing Java
python -I CrystalGraphics/tools/devbuild/mc.py fabric 1.20.1 server -PcgLiveServer -PcgAcceptEula     # a server; -PcgJoin=localhost:25599 joins it
```

It takes the same `-P` and `-D` flags, so wherever a doc shows `runClient` or `runServer` for a modern node, run this.
**Gradle still does** 1.7.10 and Forge 1.8–1.12.2, `serverSmoke`, `prodSmoke`, `checkAllTargets`, and any node `mc.py`
fails on — say what it did. Flags and what is proven: `CrystalGraphics/tools/devbuild/CLAUDE.md`.

The commands below are Gradle's, for what `mc.py` does not take and for the flags each takes:

```bash
./gradlew :runtime:mc:modern:<branch>:<version>:serverSmoke -PcgAcceptEula   # boot a server, assert, stop
./gradlew :runtime:mc:1710:serverSmoke
./gradlew :runtime:mc:modern:<branch>:<version>:runClient                    # a dev client
./gradlew :runtime:mc:1710:runClient -PcgProbe -PcgJoin=localhost:25565      # the connection probe, two processes
./gradlew :runtime:mc:modern:<branch>:<version>:connectionProbe              # the same, driven to a verdict file
./gradlew :runtime:mc:modern:fabric:26.2:runServer -PcgLiveServer -PcgAcceptEula -PcgNoLanguage     # a server and two
./gradlew :runtime:mc:modern:fabric:26.2:runClient -PcgJoin=localhost:25599 -PcgUser=Alice -PcgNoLanguage   # clients
./gradlew :runtime:mc:modern:fabric:26.2:runClient -PcgJoin=localhost:25599 -PcgUser=Bob -PcgClientDir=runs/client-bob -PcgNoLanguage
./gradlew :runtime:mc:1710:runServer -PcgLiveServer                          # the same on 1.7.10
./gradlew :runtime:mc:1710:runClient -PcgJoin=localhost:25599 -PcgUser=Bob -PcgClientDir=run/client-bob
./gradlew prodSmoke                                                          # THE SWEEP: the shipped jars on 30 real clients
./gradlew prodSmoke -PcgTargets=<label>,<label>                             # just these
```

Every flag, which nodes have a dev run, and how to read a run: § *Commands* above and § *Verification*
below.

### Legacy Forge servers (1.8.9–1.12.2): `server_smoke.py`, not Gradle

**Legacy nodes have no `serverSmoke` task**, but their servers run: a script installs real Forge servers and runs
the **shipped** jars on them, playing `serverSmoke`'s gauntlet tests:

```bash
./gradlew singleJar languageJar :CrystalGraphics:singleJar      # 1. the four jars it copies into mods/ -- every time
python runtime/mc/legacy/server_smoke.py \
    --java "/c/Program Files/Java/jdk1.8.0_311/bin/java.exe" 1.12.2 1.8.9    # 2. one server per version named
```

- **`--java` must be a Java 8**: without it the script runs `java` from `PATH`, a newer one, and neither Forge's
  installer nor a legacy server starts on it. Any JDK 8 works; `jdk1.8.0_311` is this machine's.
- **Build the jars first, every time**: the script copies `build/libs/crystalgui-<v>.jar`, its language jar, and
  CrystalGraphics' two jars, and never builds them. A stale jar tests yesterday's code.
- Each version gets a server under `build/legacy-server/<version>/`, installed once (Forge's recommended build,
  downloaded, with MixinBooter 11.17 and the EULA accepted). Later runs reuse it.
- **The verdict is `build/legacy-server/<version>/gauntlet/report.txt`**, printed per version, and the exit code is 0 only if
  every version passed. `NO REPORT: the smoke never ran` means the server never reached its started event: read
  `build/legacy-server/<version>/logs/latest.log` (and `fml-server-latest.log` on 1.8.9).
- It needs the network on a first run (Forge, MixinBooter) and takes a few minutes a version. Run it in the
  background; never beside another Gradle build in this checkout.
- 1.10.2 works the same way: name it.

It is also the only server check for legacy at all: what a dev run cannot show (relocation, remapping, the merged
descriptors) it sees, because the jars are the ones that ship.

## Verification, and what each check can see

| Check | Sees | Blind to |
|---|---|---|
| `checkAllTargets` | every node compiles against its Minecraft | anything at runtime |
| `headlessTest` | engine logic with no CrystalGraphics core — what a dedicated server has | loaders |
| `DevicePipelinesTest` (CrystalGraphics, needs a GPU) | every shader CrystalGraphics ships, in every keyword variant, built into a pipeline on a real GL and Vulkan device | CrystalGUI's own shaders: only a scene that draws them compiles those |
| `serverSmoke` (dev) | a real server boots, the stack comes up, no client-only class loaded | packaging, remapping, relocation |
| `server_smoke.py` | the same on the SHIPPED jars, legacy Forge | clients |
| `prodSmoke` | the shipped jars on real clients: load a world, open the editor, capture | behaviour past the first screen |

**`serverSmoke` first** for anything that is a runtime property — a client-only class constructed on a
server, a service built eagerly.

**A probe that never ran is not a pass.** The driven tasks delete their verdict file first and require it
after; its first line is the verdict.

**Read every new target's capture.** "drew" has passed over garbled text. `desktop.painted: false` in the
report fails the run; a capture alone proves nothing (a frame can be the previous screen's).

### A failure on an installed client is fixed in a dev run

**When a Prism client crashes or misbehaves, reproduce it in that node's dev run and iterate there** —
never through `prodSmoke`. `prodSmoke` then confirms the fix in the shipped jar once, at the end: it is the
only witness for relocation, remapping, downgrading and the merged descriptors.

```bash
# the same gauntlet run prodSmoke arms, on the dev client; every -Dcrystalgui.* / -Dcrystalgraphics.* is forwarded
# (any other -D never reaches the game, and the run names it). Tests and flags: CrystalGraphics/docs/GAUNTLET.md
./gradlew :runtime:mc:modern:forge:1.17.1:runClient -Dcrystalgraphics.gauntlet=crystalgraphics:boot,crystalgui:desktop
# ...plus the language checks: -Dcrystalgui.desktop.script=Probe.java, -Dcrystalgui.desktop.complete=true
# ...and where the report and captures go: -Dcrystalgraphics.gauntlet.out=build/devSmoke/1171forge
# ...or only the world, for a profile: -Dcrystalgraphics.gauntlet=crystalgraphics:play -Dcrystalgraphics.gauntlet.play.seconds=0
# 26.2+: which API Minecraft renders through, and its Vulkan validation layer over ours too:
#   -PcgGraphics=vulkan -PcgVulkanValidation    (NeoForge: earlyWindowControl = false in the run's config/fml.toml)
# the mods a node's P42 instance carries on the run (JEI: Forge 1.20.1, REI: NeoForge 26.2, EMI: Fabric 1.20.1),
# plus Mouse Tweaks on Forge 1.20.1, for crystalgui:recipe-viewers and crystalgui:author-containers:
#   -PcgDevMods
```

A world comes from `runs/client/saves/` — copy the instance's save there. The shader toolchain a GL-era client
fetches for its device is one folder for every dev client of the checkout, `CrystalGraphics/build/shader-toolchain`,
and one for every prodSmoke instance of a launcher, `<PrismLauncher>/crystalgraphics/shader-toolchain`
(`-Dcrystalgraphics.shaderToolchain.dir` names another). A server-side fault goes to
`runServer` or `serverSmoke`. Forge ≥1.20.2 and NeoForge 1.20.2/1.20.3 have no dev run; there
`prodSmoke -PcgNoDeploy -PcgTargets=<one>` is the loop.

### A wide check is the sweep, not every instance

**Checking across versions means one client per Minecraft major, never all of them.** `./gradlew prodSmoke`
with no `-PcgTargets` runs the sweep, `prodSmokeSweep` in the root build: 1.7.10, 1.8.9, 1.10.2, 1.12.2,
1.13.2, 1.14.4, 1.15.2, 1.16.5, 1.17.1, 1.18.2, and the first and last of each major with many minors —
1.19 and 1.19.4, 1.20.1 and 1.20.6, 1.21.4 and 1.21.11, 26.1 and 26.2 — with every 1.20, 1.21 and 26 one
on all three loaders (NeoForge's first is 1.20.2, and Forge's first 26.x is 26.1.1). Thirty clients, four
at a time, oldest first: about twenty minutes. `-PcgTargets=all` (over a hundred clients) is for the rare
release that needs it.
A new version is checked by its own label (`-PcgTargets=<label>`), and a line that gains a minor keeps
its first and last in the sweep.

---

## Supported versions

A node per (loader, Minecraft version); a node claims the versions it was booted on (`variant.minecraft`
in the pin catalog).

| Loader | Versions | Not supported, and why |
|---|---|---|
| Forge | 1.7.10 · 1.8.8–1.12.2 (legacy tree) · 1.13.2–1.21.11 · 26.1.1–26.3 | 1.8 (no MixinBooter boots it) · 1.21 (Forge 51 has no HUD event) · 26.1 (Forge 62 fails in Minecraft's own bootstrap, before any mod loads) · never published: 1.14, 1.14.1, 1.16, 1.17, 1.20.5, 1.21.2 |
| NeoForge | 1.20.2–1.21.11 · 26.1–26.3 | nothing for 1.20.1; 1.21.2, 1.21.6, 1.21.7, 1.21.9, 26.1, 26.1.1 and 26.3 run its only builds, betas |
| Fabric | 1.14.4–1.21.11 · 26.1–26.3 | 1.14–1.14.3, 1.16, 1.16.1, 1.21.9 — their only Fabric APIs lack a module the hosts use |

- **Java 8** runs Forge 1.13–1.16, legacy Forge and 1.7.10, dev runs included (`uniminedDevRun` swaps in
  the Java 8 copies). Below 1.17 the nodes are built by Loom and Unimined, above by ModDevGradle.
- **26.x is Java 25 and unobfuscated**: every loader runs Mojang's names, so a Fabric node from 26.1 ships
  as compiled, with no intermediary. On 26.2 Blaze3D may run on Vulkan, and CrystalGraphics then draws
  through its own Vulkan device hosted on Minecraft's (`Blaze3dVulkanHost`); a dev client picks the API
  with `-PcgGraphics=vulkan|opengl`. 26.3 under Vulkan still stands down (`CgGraphicsLifecycle.standDown`).
- **26.3 windows through SDL3, and ships no GLFW**: its keys are SDL scancodes and its mouse buttons SDL's.
  A 26.3 node registers CrystalGraphics' `runtime/lwjgl/sdl` services instead of the GLFW ones, a host
  names a key through `HostKeys.key`, and Fabric's input chain is SDL's event filter. Blaze3D's GPU
  layer moved to `com.mojang.renderpearl`, a `replacements.string` in both Stonecutter scripts.
- **Below 1.19.3 Minecraft ships no JOML**, and those instances take CrystalGraphics' `crystalgraphics-joml`
  companion (`prismInstanceJoml` in `local.properties`).
- **Forge 1.13.2 and 1.14.2–1.14.3 compile against Mojang names carried back from 1.14.4**, since Mojang
  published none; their scripts resolve through MCP's.
- The per-loader node lists: `runtime/mc/modern/{forge,neoforge,fabric}/CLAUDE.md`.

## Adding a Minecraft version

**CrystalGraphics first** — its `docs/BUILD.md` § *Adding a Minecraft version*, steps 0–3. Then here:

1. **`targets {}` in `settings.gradle.kts`** — the same ranges as CrystalGraphics', so the new node is here
   too. The pins are the shared catalog's, already written in CrystalGraphics' step 2; nothing per node
   here unless it ships a mixin (`variant.mixinPlugin` in `runtime/mc/modern/<branch>/versions/<version>/gradle.properties`).
2. **`//? if` directives** in `runtime/mc/modern/<branch>/src` (and `src/lang`). `checkAllTargets`.
3. **`stubs.zip`** — regenerate once, after both repos have the node (CrystalGraphics' doc, step 4);
   `checkStubEquivalence` on the new node in both repos; commit it with the CrystalGraphics node.
4. **`serverSmoke -PcgAcceptEula`** if the node has a dev run (toolchain table).
5. **A Prism instance**: named `Crystal <digits> <Loader>` (e.g. `Crystal 12111 NeoForge`), in its
   minor-version group in PrismLauncher's `instgroups.json`; the loader at the pinned version; its
   companions — **Fabric API** of that version (Fabric), **MixinBooter** (Forge 1.8–1.12.2), **UniMixins**
   (1.7.10), a **Java 8** runtime for Forge ≤1.16, legacy and 1.7.10. Add `prismInstance.<label>` to
   `local.properties`, and the label to `prismInstanceJoml` if below 1.19.3.
6. **`prodSmoke -PcgTargets=<new label> -PcgSmokeProps=crystalgui.desktop.complete=true`** — the new
   target only, one run — and open its captures. Its log's `a game receiver — N rows` is the scripting
   check: 0 rows means the version's names never resolved. A running Forge or Fabric fetches its
   mappings by its own version — Mojang's `client.txt` from 1.14.4, MCPConfig's `joined.tsrg`, Fabric's
   intermediary — each PINNED per version in `download/locations.json`, digest from its publisher, which
   is what lets a second host or the mirror serve it. `checkDownloadLocations` (in `check`) fails a node
   whose own version is not pinned, and `verifyScriptingCoverage` (online, run by the Release workflow)
   every release in its range. A version Mojang published nothing for takes MCP's names from the tables
   in `language`'s `ScriptService` (`modernMcp`, `LEGACY_MCP_STABLE`), which both checks read.
7. **Docs**: the range in § *Supported versions* above and its one-line summary in `AGENTS.md` (and a refused version's reason), and the
   node list in that loader branch's `AGENTS.md` — in both repos.

Nothing else is edited: descriptors, variant tables, thin-jar lists and `requiredEntries` follow the tree.
A new **loader** or **entry class** is different: entry-class names are strings in
`cg-descriptors.gradle.kts` and in `checkSingleJar`'s `requiredEntries`, and the two must agree.

---

## Caveats that bite

- **Order is CrystalGraphics → CrystalGUI.** A CrystalGUI node whose CrystalGraphics node is missing
  fails composite substitution.
- **Refuse a version rather than half-support it**: Forge 1.21 (no HUD event), Fabric 1.16/1.16.1/1.21.9
  (no Fabric API with the modules the hosts use) were refused, and say why in `AGENTS.md`.
- **The common node calls CrystalGraphics' common node** (`ResourceIds`), never a copy. The thin jar
  relocates those references to where CrystalGraphics ships its common for the same node.
- **Fabric's dev run gets CrystalGraphics as a mod jar**, read while the build is configured: the first run
  of a new node can lack it (the build warns); run again.
- **ModDevGradle's dev classpath ignores `runtimeClasspath`**: mods come from `MOD_CLASSES`
  (`crystalgraphics-run`), libraries from `additionalRuntimeClasspath` (`runtimeOnly` from 1.21.10). A
  source set added to `mods {}` but not to that script is silently absent.
- **Forge 1.13–1.16 dev runs are Java 8** (`uniminedDevRun`): classes of ours newer than Java 8 are
  swapped for jvmdg copies, each mod lists its resources first (that FML reads `mods.toml` from the first
  root), and a class that names Minecraft must be inside a mod, never a library.
- **ModLauncher 5 (Forge 1.15) lists no resource inside a mod file**: `ServiceLoader` finds nothing;
  discovery goes through `core.provider.Providers`, whose copies that host fills.
- **Logs**: 1.7.10 stamps its log an hour behind the clock (match by file time); 1.8.9 writes
  `logs/fml-client-latest.log`; ModLauncher 9+ clients keep stderr lines out of `latest.log`.
- **Nodes compile from `CrystalGraphics/singlejar-logic/stubs.zip` by default.** Code changes never touch
  it; a node added or re-pinned means regenerating it. A run task makes its node real.
- **Switching the active Stonecutter node rewrites `src/` in place.** Switch back before committing.
- **Never commit the `gl-debug-harness` pointer** unless the harness change is the point.
