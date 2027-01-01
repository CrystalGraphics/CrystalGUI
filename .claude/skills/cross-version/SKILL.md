---
name: cross-version
description: Add a feature, platform service or Minecraft-facing code (commands, permissions, entities, containers, events, networking, a new service) to CrystalGUI/CrystalGraphics so it builds and runs on EVERY supported Minecraft version and loader (Forge 1.7.10, 1.8.8-26.3, NeoForge 1.20.2-26.3, Fabric 1.14.4-26.3) without breaking any. Use whenever a change touches runtime/mc/**, a loader, a platform seam, or needs Minecraft API.
---

# Cross-version change

One jar, ~80 Minecraft nodes. Work in this order; the expensive mistake is finding a version break at
runtime, and every break is findable up front. Reference: `dev-docs/CGUI_CROSS_VERSION.md` (how, with
examples) and `dev-docs/CGUI_BUILD.md` (build, nodes, smoke tests).

## 1. Contract first, in `core` — no Minecraft

- Write down the behaviour, the side (server / client / both), and the **absent value**: what happens on
  a dedicated server, without the language mod, or on a version that cannot support it.
- Owner: rendering/GL/input/text → **CrystalGraphics** (do every step there first); anything else →
  **CrystalGUI**.
- Logic goes in `core`, names no Minecraft/loader/LWJGL type (import guard), crosses as ids and value
  records, uses the Java 8 API (it runs on Java 8 for 1.7.10, legacy Forge, Forge ≤1.16). Test it:
  `core/src/headlessTest` or `core/src/test`, run with `python -I CrystalGraphics/tools/devbuild/tests.py <Class>`.

## 2. Look before writing — in this order

1. **The nearest existing feature** — copy its shape and its version boundaries:
   network → CrystalGraphics' `CgNetworkChannel` impls (`CrystalGraphicsForge.Network`,
   `CrystalGraphicsNeoForge.Network`, `CrystalGraphicsFabricCommon.Network`, `NetworkChannelLegacy`,
   `NetworkChannel1710`) and their lifecycles (`NetworkModern`, `NetworkLegacy`, `Network1710`); game events →
   `core`'s declared `CgLifecycleListener`s (`CgUiCommonLifecycle`) and `CgEngineLifecycle`'s ticks; permissions →
   CrystalGraphics' `CgPlayers.isOperator`; client input/HUD → CrystalGraphics' `CgInputStage`, `CgRenderStage`,
   `CgScreens`. `grep -n "//? if" <that file>` shows its breaks.
2. **Every node's API, in seconds**:
   ```bash
   python CrystalGraphics/singlejar-logic/mcapi.py <Class> [memberRegex]    # spellings + version runs
   python CrystalGraphics/singlejar-logic/mcapi.py find '<regex>' [--in net/minecraft/...]
   ```
   Modern names are Mojang's; legacy nodes use MCP names (find them with `find`); 1.7.10 is not in it
   (read its host and `runtime/mc/1710/build/rfg/` sources). A `common` node 1.17.1-1.20.1 also sees
   Forge's API — never call loader API from common.
3. **Behaviour**, when signatures are not enough: a real node's `extractMcSources` (`build/mc-src`), or
   `research_repos/mc1201_sources/`.
4. **Whether a hook reaches what is drawn, and when it fires**: `javap -c -p` on the installed client's
   patched classes in Prism's `libraries/` (Forge's `forge-<v>-client.jar`; it answers for vanilla too). An
   event that exists may fire after the frame took its value (Forge 26.1.1-26.2's camera event), or twice
   (26.3's). Read the call order before writing the hook — `dev-docs/CGUI_CROSS_VERSION.md` § *Where to look*.

Never run `generateStubDatabase` to read APIs; it rewrites `stubs.zip`.

## 3. Break table — before any host code

For every touch point (registration, event, query, client hook) run `mcapi.py` and write a table:
touch point → each spelling → the node runs it holds on. **Show it to the user or in your notes before
implementing.** Each spelling is one directive branch, each run boundary its predicate. A node with no
spelling gets an explicit decision: another route, or the absent value, with the reason. Never drop a
version silently.

Add a **behaviour column** wherever timing matters, from §2.4: does the hook run before its consumer reads
the value? Does a polled state outlive the poll (it may not, under a catching-up server)? Does a later
version add an enum constant, or make an attribute positional? One `javap` now saves a sweep later.

## 4. The probe — written with the contract, before the hosts

`dev-docs/CGUI_CROSS_VERSION.md` § 7. Most failed sweeps were the probe's fault, not the hosts':

- Each check cross-checks two independent sources; it measures an invariant (the rotation between two
  views, angle and axis), never a convention (world yaw) one host legitimately differs on.
- Hosts declare what their hook *visibly* delivers; the probe skips the rest with a reason.
- Assume sweep conditions: unfocused clients pause (keep them running), worlds still loading, a server
  catching up in bursts, game time corrected once a second, explosions throwing their targets.
- Events are hooked (packet path, entity join/leave), never only polled.
- A check that can fail two ways logs a line telling them apart. **Never rerun without a new diagnostic.**
- Info lines read `<name> is <value>`: `prodSmoke` takes `<name>: false` for a failure.

## 5. Choose the seam

| Need | Seam |
|---|---|
| core constructs the consumer | an interface passed in (`WorkspaceHost.Host`) |
| optional, read from many places | `CgService.of("crystalgui:x", X.NONE)`; `CgPlatform.provide` / `get` |
| every host answers it | a static owner over a slot, `CgModLoader`'s shape: nested `Host` + `NONE` + `HOST`, provided from each era's install (`PlatformService1710`, `PlatformServiceLegacy`, `PlatformServiceModern`'s `install`/`installClient`), the harness's `PlatformServiceHarness` and the tests' `TestPlatformService` where they need it. The GL bundle `CgPlatformService` takes nothing new |
| "when the game does X" | a `CgLifecycleListener` moment on `core`'s declared listeners; a moment CrystalGraphics does not fire yet is added there, fired by every era's host. CrystalGUI's runtimes hold no code |

Reuse before adding: `CgNetworkChannel` for traffic; for server-driven UI, an application over server state
(`ApplicationKind` with `.state(...)`, opened by the server, read on the client through a `Replica`).

## 6. Implement every era, in one pass, from the table

CrystalGUI's runtimes hold no source: only `runtime/mc/forge-stubs`'s `@Mod` classes. A per-era implementation is
CrystalGraphics':

| Era | Where (CrystalGraphics) |
|---|---|
| Modern shared (Forge+NeoForge+Fabric 1.13.2-26.3) | `runtime/mc/modern/common/src/main/java/com/crystalgraphics/mc/modern/` |
| Modern per loader | `runtime/mc/modern/{forge,neoforge,fabric}/src/...` — one-line forwards |
| Legacy Forge 1.8.9/1.10.2/1.12.2 | `runtime/mc/legacy/forge/src/...` |
| 1.7.10 | `runtime/mc/1710/src/...` |

- Directives only in `<branch>/src`. Sources are at the active node's spelling (1.20.1); other branches
  sit in `/* */` — edit them as carefully. **Never commit a switched active node.**
- Client-only code in a `client` package, unreachable from server paths (method references included).
- Network handlers hop to the main thread first.
- No reflection or strings naming Minecraft members (not remapped). Mixins only without an event, `require = 1`.
- A decision in a loader file is a bug: move it to core.

## 7. Verify — cheapest first, report each result

1. `./gradlew checkAllTargets` (and `-p CrystalGraphics` if touched). Fix by family: one directive
   fixes a whole run. Then `python CrystalGraphics/singlejar-logic/directives.py <tree> <touched paths>`:
   every node falling through a chain is either an import or a decision you wrote down.
2. The core tests.
3. `serverSmoke -PcgAcceptEula` on `forge:1.16.5`, `forge:1.20.1`, `neoforge:1.20.4`, `fabric:1.20.1`,
   `neoforge:1.21.11`, and `:runtime:mc:1710:serverSmoke`. Run in the background; "Done" with no
   `RESULT` line means hung. **Legacy Forge has no `serverSmoke` task but does run**: after step 4's
   jars, `python runtime/mc/legacy/server_smoke.py --java <a JDK 8> 1.12.2 1.8.9` (real Forge servers,
   the shipped jars; `dev-docs/CGUI_BUILD.md` § *Legacy Forge servers*). Forge 1.13.2's dev server
   loads no mods (a known build gap), so its code is proven by compiling only.
4. `./gradlew singleJar languageJar checkSingleJar checkLanguageJar`.
5. One sweep `prodSmoke` (needs `local.properties`; say so if absent): `./gradlew prodSmoke` with no
   `-PcgTargets` — one client per Minecraft major plus the first and last of 1.19/1.20/1.21, those of
   1.20 and 1.21 on all three loaders: twenty-four, four at a time. Never every instance (`-PcgTargets=all`, 104) for a routine check. Open the captures in
   `build/prodSmoke/`, grep each instance's `logs/latest.log` (`fml-client-latest.log` below 1.13) for errors.
6. Anything no smoke exercises: run it on the oldest and newest node of each loader, and say which.

**The order that converges:** dev runs on every node with a new code path (Fabric **twice** — its first run
after a change uses the previous CrystalGraphics jar; a Forge dev run applies CrystalGraphics' mixins through
`--mixin.config`, which `graphicsDevMixinArgs` adds) → a targeted `prodSmoke -PcgTargets=` for nodes with no dev run (legacy,
Forge >=1.20.2, NeoForge 1.20.2/1.20.3) → **one** sweep, every failure read and fixed by family → a
confirm run on just the failing labels. Prism is shared: check for `javaw` and ask other sessions first,
stop a cancelled run's Gradle client by PID, and use `-PcgBatch=3` with IntelliJ open.

**Something crashes or misbehaves on a Prism client?** Do not iterate through `prodSmoke` (~10 min a
cycle). Reproduce it in that node's dev run — `python -I CrystalGraphics/tools/devbuild/mc.py <loader> <version> --build
-Dcrystalgraphics.gauntlet=crystalgraphics:boot,crystalgui:desktop ...` (every `-Dcrystalgui.*` is forwarded;
copy a save into `runs/client/saves/`), or `mc.py … server` / Gradle's `serverSmoke` — fix it there, then confirm with
one `prodSmoke`. `dev-docs/CGUI_BUILD.md` § *A failure on an installed client is fixed in a dev run*.

Report what ran, what passed, what was skipped and why. Never claim a version works that nothing ran on.
A runtime surprise the break table missed goes into the table and, if it is not a spelling, into
`dev-docs/CGUI_INVARIANTS.md`.
