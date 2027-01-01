# Third-party notices

CrystalGUI itself is licensed **LGPL-3.0-or-later**: [`COPYING.LESSER`](COPYING.LESSER), with the GPL-3.0 it builds on in [`COPYING`](COPYING). Both ship in every jar under `META-INF/`.

Everything in this repository that was written by somebody else, what it is licensed under, and what that
obliges us to do. **This file is an obligation, not documentation** — MIT requires its copyright notice to
travel with the distribution, and Apache 2.0 requires the licence, any `NOTICE`, and a statement of
modifications. A javadoc comment naming the source is good practice and is not the same thing.

Per-directory detail lives beside the assets it covers; this is the index.

## The notice that ships is not this file

This file describes the **repository**. What an obligation actually asks for is a notice in the hands of
whoever receives the **binary**, and since J8 there are two binaries carrying different libraries:

| Jar | What it carries | Notice, checked in | Notice, shipped |
|---|---|---|---|
| `crystalgui-<version>.jar` | the engine and the workbench: Taffy, the IntelliJ diff port, the icon sets, the fonts | [`notices/crystalgui.md`](notices/crystalgui.md) | `META-INF/NOTICE.md` |
| `crystalgui-language-<version>.jar` | the scripting stack: tree-sitter and its grammars, ECJ, Rhino, CFR, ASM | [`notices/crystalgui-language.md`](notices/crystalgui-language.md) | `META-INF/NOTICE.md` |

Each jar's `check<Name>Jar` lists `META-INF/NOTICE.md` among its required entries, so a jar that lost
its notice is not shippable and is deleted rather than left on disk. **Moving a library between the two
jars means moving its row between the two files in the same commit** — that is the whole failure mode
this split introduces, and nothing else detects it.

| What | Where | Licence | Notes |
|---|---|---|---|
| **IntelliJ diff/merge algorithms** | `core/src/main/java/com/crystalgui/text/diff/` | **Apache 2.0** | © 2000–2024 JetBrains s.r.o. **Ported source, modified** — `DiffRange` (`util/Range`), `DiffIterable` (`comparison/iterables/FairDiffIterable`), `MergeRange` (`util/MergeRange`), `MergeRanges` (`ComparisonMergeUtil.FairMergeBuilder` + `ChangeBuilder`), `ComparisonPolicy` (`comparison/ComparisonPolicy` + the equality half of `ComparisonUtil`). Each class names its upstream file and its modifications in its own javadoc, per § 4(b) |
| IntelliJ Platform icons | `core/src/main/resources/assets/crystalgui/ui/icons/` | Apache 2.0 | © 2000–2026 JetBrains s.r.o. and contributors. Most of the icons, some changed. See [ATTRIBUTION.md](core/src/main/resources/assets/crystalgui/ui/icons/ATTRIBUTION.md) |
| Android's dock and undock sounds | `core/src/main/resources/assets/crystalgui/sounds/ui/` | Apache 2.0 | © The Android Open Source Project. `pin.ogg` and `unpin.ogg` are `data/sounds/effects/ogg/Dock.ogg` and `Undock.ogg` of `platform/frameworks/base`, unmodified |
| Feather icons | `core/src/main/resources/assets/crystalgui/ui/icons/` | MIT | © 2013–2023 Cole Bemis. `actions/center` and `panels/profiler`, scaled to 16 units |
| JetBrains Mono | `core/src/main/resources/assets/crystalgui/ui/fonts/` | **SIL OFL 1.1** | `JetBrainsMono.ttf` and `JetBrainsMono-Italic.ttf`, JetBrains' **variable** JetBrains Mono and its italic (`JetBrainsMono[wght].ttf` and `JetBrainsMono-Italic[wght].ttf` upstream; weights 100 to 800 on their `wght` axes). The **code** face — the editor and anything carrying `.__syntax__`. See [Fonts](#fonts) |
| Roboto | `core/src/main/resources/assets/crystalgui/ui/fonts/` | **SIL OFL 1.1** | `Roboto.ttf` and `Roboto-Italic.ttf`, the **variable** Roboto and its italic as Google Fonts publishes them (weights 100 to 900 on its `wght` axis), © 2011 The Roboto Project Authors. The **UI** face. Its notice, `Roboto-OFL.txt`, ships beside it. See [Fonts](#fonts) |
| Inter | `core/src/main/resources/assets/crystalgui/ui/fonts/` | **SIL OFL 1.1** | `Inter.ttf` and `Inter-Italic.ttf`, the **variable** Inter and its italic as Google Fonts publishes them (weights 100 to 900 on its `wght` axis), © 2020 The Inter Project Authors. For a UI that asks for it by name. Its notice, `Inter-OFL.txt`, ships beside it. See [Fonts](#fonts) |
| IBM Plex Sans | the bank example's own copy, `docs/examples/bank/src/main/resources/assets/bank/ui/fonts/` | **SIL OFL 1.1** | `IBMPlexSans-Regular.ttf`, © 2017 IBM Corp., Reserved Font Name "Plex". CrystalGUI itself no longer ships it |
| **Taffy** (`taffy-java`) | `taffy/` | **MIT** | © 2026 vfyjxf. A pure-Java port of Rust [Taffy](https://github.com/DioxusLabs/taffy). **VENDORED AND MODIFIED** — the sources of `dev.vfyjxf:taffy:1.1.4`, checked in and forked, because its leaf-measure path is wrong under `flex-wrap: wrap` and the defect is one line inside the flexbox algorithm. [`taffy/MODIFICATIONS.md`](taffy/MODIFICATIONS.md) is the statement of changes MIT requires; `taffy/LICENSE` is the notice. Its grid layout (`tree/grid`) is a later port of Rust Taffy's own, © 2018 Visly Inc., © 2026 Taffy Authors, also MIT. The package stays `dev.vfyjxf.taffy` because `runtime/mc/1710` relocates it when shipping. The pre-fork sources remain at `research_repos/taffy/` as the diff baseline |
| ~~fastutil~~ | **no longer used** | Apache 2.0 | © 2002–2023 Sebastiano Vigna. Was Taffy's dependency for seven types, shaded and relocated — **19.65 MB of a 31.20 MB jar**, 12,808 of 15,892 entries. Reimplemented in `dev.vfyjxf.taffy.collection` on 2026-09-10 and the dependency dropped; the jar is 8.44 MB. Row kept because the version that used to sit in `gradle.properties` is the thing somebody will try to add back. See `taffy/MODIFICATIONS.md` §2 |
| LDLib2 | `research_repos/LDLib2/` | — | In-repo checkout, read for pattern prior art. **Not** a dependency and nothing is copied from it |
| Minecraft 1.20.1 sources | `research_repos/mc1201_sources/` | Proprietary | Decompiled reference. Not redistributed, not built |
| tree-sitter binding + six grammars | `lib/tree-sitter/` | MIT | See [lib/tree-sitter/README.md](lib/tree-sitter/README.md) for per-jar provenance |
| tree-sitter query families (`folds.scm`, `indents.scm`, `locals.scm`) | `language/src/main/resources/assets/crystalgui/syntax/*/` | **Apache 2.0** | © nvim-treesitter contributors. Six languages × three families. **Modified**: each file's upstream `; inherits:` chain is resolved at vendoring time by concatenation, since this engine implements no query inheritance; the resolved sources are named in every file's header. One pattern is added at load time (`Queries.captureJavaScriptParameters`) and is marked as ours in the query text. See [Query families](#query-families-folds-indents-and-scopes) |
| Eclipse JDT (`org.eclipse.jdt.core` + the platform closure) | `language/build.gradle.kts`, bands 8/11/17 | **EPL-2.0** | The Java engine. See [Engine bands](#engine-bands-ecj-and-rhino) |
| Rhino | `language/build.gradle.kts`, bands 8/11/17 | **MPL-2.0** | The JavaScript engine. See [Engine bands](#engine-bands-ecj-and-rhino) |
| Minecraft name mappings (MCP `stable_12` for 1.7.10) | **Not in this repository** — fetched at runtime to the user's own config directory | See [Name mappings](#minecraft-name-mappings-fetched-never-redistributed) | `methods.csv` / `fields.csv` / `params.csv`, read from MinecraftForge's FML repository. We do not redistribute them, and that is the whole licensing position |
| ASM (`asm`, `asm-commons`, `asm-tree`) | `language/build.gradle.kts` | **BSD-3-Clause** | © INRIA, France Télécom. The bytecode reader/writer behind the readable↔runtime mapping boundary. 0.24 MB, no transitive dependencies, real classes at class-file major 49 so it runs on every band |
| CFR | `language/build.gradle.kts`, bands 8/11/17 | **MIT** | © Lee Benfield. The decompiler behind the library viewer, for a class that ships no source. Version 0.152, ~2 MB, **no transitive dependencies**, and written in Java 6 — so unlike ECJ and Rhino one artifact serves every band. See [The decompiler](#the-decompiler-cfr) |

## The decompiler (CFR)

The library viewer opens a classpath type in a read-only tab. Where the type has attached source —
`src.zip`, a `-sources.jar`, a bundled `assets/<ns>/sources/` — that is what it shows. Where it has
none, CFR reconstructs the class from its bytecode.

| | |
|---|---|
| Artifact | `org.benf:cfr:0.152` |
| Licence | **MIT** — © Lee Benfield |
| Size | ~2 MB, no transitive dependencies |
| Runs on | Java 6 and up |
| Decompiles | up to roughly Java 17 features — records, sealed classes, `instanceof` patterns, switch expressions |

**The MIT obligation is the copyright notice travelling with the distribution**, which this file is.
Nothing here is modified: it is consumed as a published binary through
`org.benf.cfr.reader.api.CfrDriver`, the stable entry point its author documents as such.

### Why CFR rather than Fernflower or Vineflower

Fernflower is what IntelliJ ships, so its output would match the reference exactly — and recent
Vineflower needs Java 11, which rules out band 8 outright, while Apache 2.0 would add a NOTICE and a
statement-of-modifications obligation on top of the licence text. CFR is Java 6, so **one jar serves
every band**: it is the only artifact in that configuration with no per-band pin, where ECJ and Rhino
each need a version chosen against the band's class-file ceiling.

### The version is old, and that is a measured trade

0.152 is from **December 2021** and is the last published release; the author resumed work in March 2026
with nothing published yet. Its ceiling sits above everything this feature will actually be handed:

- **A mod jar cannot be newer than the JVM that loads it** — up to 1.16 and on 1.7.10 that is Java 8, 1.17–1.20.4 Java 17, from 1.20.5 Java 21.
- **The JDK never reaches the decompiler at all**, because it comes from `src.zip`.

What it does not cover is Java 21's record patterns and anything after, which would only appear if a
modern library were put on a script's classpath. When that happens the failure is contained: the adapter
answers null, the viewer says so for that class alone, and the answer is cached so it is not retried on
every click. The seam is one bridge method (`engine.bridge.Decompiler`), so swapping in Vineflower for
band 11+ later is a jar change rather than a rewrite.

### What a decompiled view is not

It reconstructs, so **there are no comments** and local names survive only where a `LocalVariableTable`
does (Gradle passes `-g`; Minecraft and Forge jars carry debug info). Kotlin and Scala come back as
plausible but ugly Java. The viewer says which of the two forms is on screen rather than leaving a
reader to conclude that somebody's class was written without a single comment.

**On an obfuscated 1.7.10 host the bytes come from `TypeBytes.readable`**, which is the runtime's own —
post-transformer, post-mixin, already remapped — so the view shows `getBlock` rather than
`func_147439_a`, and shows the class as the running game has it. That is a thing a decompiler pointed at
a jar cannot do.

## Engine bands: ECJ and Rhino

Three sets of jars, one per host-JVM band (`plan/lang-stack.md` §6). Declared in
`language/build.gradle.kts` as resolvable configurations that **nothing consumes** — they are loaded
reflectively into an isolated classloader at runtime, never onto a compile classpath.

| Band | Host JVM | `org.eclipse.jdt:org.eclipse.jdt.core` | `org.mozilla:rhino` | Closure |
|---|---|---|---|---|
| 8 | Java 8–10 | 3.26.0 | 1.7.15.1 | 15 jars, ~13 MB |
| 11 | Java 11–16 | 3.33.0 | 1.9.1 | 18 jars, ~12 MB |
| 17 | Java 17+ | 3.46.0 | 1.9.1 | 20 jars, ~16 MB |

The remaining jars in each closure are `org.eclipse.platform:*` (EPL-2.0), pulled in by JDT, plus —
in bands 11 and 17 — `org.eclipse.jdt:ecj` (EPL-2.0) and OSGi's `org.osgi.service.prefs` and
`osgi.annotation` (**Apache-2.0**), and in band 17 only `net.java.dev.jna:jna` and `jna-platform` (dual
**Apache-2.0 / LGPL-2.1**; we take Apache-2.0). Every platform artifact is pinned explicitly
rather than resolved through JDT's open version ranges; the reason is in the build file and it is a
correctness one, not a licensing one.

### What the two licences require

| Licence | Obligation when we distribute a jar containing it |
|---|---|
| **EPL-2.0** (JDT, Eclipse platform, ECJ) | Ship the licence text; state that the code is available under EPL-2.0 and where to get the source (Maven Central, at the exact coordinates above); do not remove existing notices. EPL is file-level copyleft — **modifying** any of these files would oblige us to publish those files under EPL, which is why they are consumed as unmodified binaries |
| **MPL-2.0** (Rhino) | The same shape: licence text, source availability for the covered files, notices intact. Also file-level, so the same "unmodified binary" reasoning applies |

**Neither is viral into our code.** Both are file-level, and CrystalGUI calls them across a
classloader boundary without linking against modified copies — which is a consequence of the
isolation `EngineClassLoader` exists for, not a coincidence.

> **No jar of ours carries an engine.** The `crystalgui-language` jar ships no band, and `checkLanguageJar`
> refuses one. A client **fetches its own band** at load, from the addresses in `download/locations.json` (Maven
> Central first, then this repository's `download-mirror` release), and verifies each jar against a digest taken
> at build time from the artifact Gradle resolved. The jars are used whole and unmodified, which keeps the
> file-level copyleft of EPL-2.0 and MPL-2.0 away from our own code.
>
> **The mirror is the one redistribution**, of the same unmodified jars; see
> [The download-mirror release](#the-download-mirror-release). Each artifact's own notices travel inside it: the
> Eclipse jars carry `about.html` and are signed, and Rhino carries `META-INF/LICENSE.txt` and
> `META-INF/NOTICE.txt`. The "where to get the source" half is discharged by the exact coordinates above.

## Minecraft name mappings (fetched, never redistributed)

Readable Minecraft names (`getUnlocalizedName` rather than `func_149739_a`) come from mapping data a
client fetches, from the addresses in [`download/locations.json`](download/locations.json):

| Minecraft | Data | Publisher |
|---|---|---|
| 1.7.10 | MCP `stable_12`: `methods.csv` and `fields.csv` | MinecraftForge's FML repository, at a pinned commit |
| Forge 1.8–1.14.3 | MCP stable per version (`mcp_stable-<n>-<mc>.zip`), with MCPConfig's SRG from 1.13.2 | MinecraftForge |
| Forge 1.14.4–1.20.4 | Mojang's `client.txt`, joined with MCPConfig's `joined.tsrg` | Mojang; MinecraftForge |
| Fabric 1.14.4+ | Mojang's `client.txt`, joined with intermediary | Mojang; FabricMC |
| Forge 1.20.6+, NeoForge | nothing: they run Mojang's names | — |

**None of it is in this repository and none of it is in any jar we build.** A client fetches what it
needs on first use into its own game directory (`crystalgui/cache/mappings/<mc>/<channel>-<version>`)
and reuses it thereafter. That is not a caching optimisation that happens to have a licensing
side-effect — it is the licensing position, chosen because MCP's terms have historically permitted use
while restricting redistribution, and it is why `plan/lang-stack.md` §22 row 11 asks for the sourcing
decision rather than for a bundled file. Fabric's intermediary is the one exception: it is CC0, and a
copy is kept in the [download-mirror release](#the-download-mirror-release).

Three properties follow from it, and all three are enforced in code rather than remembered:

- **Version-addressed, never discovered.** `MappingCoordinates` pins the channel and version in the mod
  rather than reading them from the running environment, because a published mapping version is
  immutable — `mcp_stable/12` will never change content under that name. A version read from the
  environment is one that can differ between dev and production.
- **Absent is a first-class state.** A clean install has no mappings, an offline first run says so and
  falls back to runtime names rather than failing, and nothing about the editor depends on the fetch
  having happened.
- **The cache is the user's, not ours.** It lives under their game directory; deleting it re-fetches.

**Every file is checked against a digest.** The 1.7.10 CSVs are pinned to git's own blob hash, and every
other version's files to the SHA-1 their publishers serve — Mojang's version JSON for `client.txt`, the
`.sha1` beside each Maven file. `checkDownloadLocations` fails a loader node whose own version is not
pinned, and `verifyScriptingCoverage` every release a node claims.

## OpenJDK sources (fetched, derived on the user's machine, never redistributed)

Hovering `java.util.List.add` in the editor quotes the JDK authors' own declaration and javadoc instead
of a form assembled from the binding. M13 §25.5, and it is a licence question before it is a feature one.

**OpenJDK source is GPLv2 with Classpath Exception.** The exception covers *linking*, not redistributing
a modified extract, and a body-stripped copy is arguably a derivative work. There is no LICENSE file in
this repository at all today, so "GPL-compatible" is not established and nothing derived from OpenJDK may
travel in any jar we build.

**So nothing does, and the chain is built so that it cannot.** Three steps, in order:

1. **The running JVM's own `src.zip`.** Free, already on the machine, nothing fetched.
2. **Any other JDK installed on that machine** — `JAVA_HOME`, `JDK_HOME`, the conventional install roots,
   the Gradle and SDKMAN toolchain caches. This is the step that fires most often in production: a modded
   player launches on a jlink'd JRE, which carries no `src.zip`, while frequently having installed a full
   JDK because a pack's guide told them to.
3. **A fetch, and only when asked.** `Download JDK Sources` in the command palette. The archive is
   downloaded **by the user's own client, over HTTPS, from whoever publishes the JDK** — we are not in the
   distribution chain — and the body-stripping transform then runs **on that machine, for that machine**.
   Producing a derived work for your own use is not distributing it; building the same extract at *our*
   build time and shipping it would have been redistribution of a modified GPL work, which is exactly what
   this arrangement refuses.

The source is Eclipse Adoptium's published `sources` artifact for the running feature version, listed as
`jdk-sources/{java}` in `download/locations.json` — which a pack's own file of locations can extend, see
[Runtime downloads](download/CLAUDE.md). `crystalgui.jdk.sources`
points straight at a `src.zip` for anyone who would rather supply their own and fetch nothing.

> **Never automatic**, and that is a licence decision as much as a bandwidth one. The engine bands and the
> mapping data are fetched on a first launch because without them the feature does not work at all; this
> one only improves a feature that already works, so it waits to be asked. IntelliJ's *Download
> documentation* is the same affordance for the same reason.

> **What is ours here:** `SourceHeaders` (the transform), `TarArchive` (a minimal `.tar.gz` reader, since
> the JDK ships one for zip and not for this) and `JdkSourceExtract`. No OpenJDK code was read to write
> any of them — the tar format is a published specification and the transform is a scanner over Java's
> own grammar.

## The download-mirror release

This repository's [`download-mirror`](https://github.com/CrystalGraphics/CrystalGUI/releases/tag/download-mirror)
release holds unmodified copies of what a client downloads and a licence lets us redistribute, so a
released jar still finds them if their publisher moves them. It is the `mirror` repository in
`download/locations.json`, the last address of each download that names it, and every jar checks the copy
against the digest it shipped with.

| Files | Licence |
|---|---|
| Eclipse JDT, ECJ and the Eclipse platform jars (`org.eclipse.*`, `ecj-*`) | EPL-2.0 |
| Rhino (`rhino-*`) | MPL-2.0 |
| CFR (`cfr-*`) | MIT — © Lee Benfield |
| JNA (`jna-*`, band 17 only) | Apache-2.0, of its dual Apache-2.0 / LGPL-2.1 |
| OSGi `org.osgi.service.prefs` and `osgi.annotation` (bands 11 and 17) | Apache-2.0 |
| Fabric intermediary (`intermediary-*`) | CC0-1.0 |

`mirrorLicences` in the root `build.gradle.kts` is the same table, and `stageDownloadMirror` refuses a
file it does not cover. The release's `NOTICE.md` names each file, its licence and its id; the source of
each EPL and MPL jar is on Maven Central at the coordinates in the engine-band table above. MCP's,
MCPConfig's and Mojang's mapping data, and the JDK sources, are never mirrored.

## GrapesJS — the drag sorter (BSD-3-Clause)

Five classes are a port of GrapesJS's component sorter — `packages/core/src/utils/sorter/` and
`src/utils/AutoScroller.ts` on its `dev` branch — © 2017–current Artur Arseniev, licensed BSD-3-Clause, whose
binary-distribution clause is why its full text is in [`notices/crystalgui.md`](notices/crystalgui.md):

| Ours | Theirs |
|---|---|
| `widget/dnd/SortPlacement` | `SorterUtils.findPosition`, `Dimension.determinePlacement` and `getDropArea` with `CanvasComponentNode`'s ratio and band |
| `app/uibuilder/canvas/DropResolver` | `DropLocationDeterminer.getValidParent` / `handleParentTraversal` / `getDropPosition` |
| `app/uibuilder/document/TreeDropRules` | `dom_components.canMove` |
| `app/uibuilder/document/TreeMoves` | `ComponentSorter.handleNodeAddition` / `moveNode` |
| `widget/surface/EdgePan` | `utils/AutoScroller`, on both axes |

**Modified**: a limit is unset as `NaN` rather than as a falsy zero, which upstream ignores at coordinate 0;
rects are layout boxes in one overlay space rather than DOM offsets; the auto-scroll is scaled by the frame
delta and capped. A web page builder whose one job is dragging a live tree about a canvas, flex-aware, is the
most-solved form of the problem there is — `plan/crystalgui/shell-ui-builder/reorder-drag.md` says what was
taken and what was deliberately not.

## Floating UI — the tooltip arrow (MIT)

`core/src/main/java/com/crystalgui/widget/overlay/TooltipArrow.java` ports Floating UI's `arrow` middleware
(`packages/core/src/middleware/arrow.ts`) for where the arrow goes, and follows its `FloatingArrow` component for
drawing it, © 2021 Floating UI contributors, MIT.

**Modified**: the shape is one vector path with its joins rounded as well as its tip, stroked into the host's border.

## Chromium — the HTML parser (BSD-2-Clause)

`core/src/main/java/com/crystalgui/html/parser/` ports Blink's `third_party/blink/renderer/core/html/parser/`:
`html_tokenizer.cc`, `html_entity_parser.cc`, `html_tree_builder.cc`, `html_construction_site.cc`, `html_element_stack.cc`
and `html_formatting_element_list.cc` — © 2008, 2010–2011, 2014 Apple Inc., © 2009 Torch Mobile, Inc., © 2010 Google, Inc.,
licensed BSD-2-Clause.

**Modified**: rewritten in Java over a whole text and an immutable tree, with source ranges; no scripts, form submission,
shadow roots, sanitizer or incremental parsing.

`assets/crystalgui/html/entities.txt` is the HTML standard's list of character references (© WHATWG, CC BY 4.0). The tests
in `core/src/headlessTest/resources/com/crystalgui/html/html5lib-tests.zip` are html5lib-tests' (MIT) and
web-platform-tests' (BSD-3-Clause), unchanged; they aren't in any jar.

The HTML in `core/src/test/resources/conformance/copy.json` is from web-platform-tests' `innerText` tests
(BSD-3-Clause), beside what Chrome copied from each; it isn't in any jar.

## The HTML Standard — what each tag looks like (BSD-3-Clause)

`assets/crystalgui/html/html.css` and `core/src/main/java/com/crystalgui/html/element/HtmlHints.java` follow the
standard's [Rendering](https://html.spec.whatwg.org/multipage/rendering.html) chapter — Copyright © WHATWG (Apple, Google,
Mozilla, Microsoft), whose text is BSD-3-Clause where it is in source code. **Modified**: long selector lists written with
`:is()`, no quirks mode, and form controls of our own.

**Never port Blink's `html.css` or its `html_*_element.cc`: they are LGPL.** Chrome is only measured against.

## commonmark-java and cmark-gfm — Markdown (BSD-2-Clause)

`core/src/main/java/com/crystalgui/markdown/` is commonmark-java 0.33.0's parser, with its extensions for tables, footnotes,
alerts, strikethrough and task lists — Copyright (c) 2015 Atlassian Pty Ltd, licensed BSD-2-Clause. **Modified**: in packages
of our own, without its renderers, its extension registry, its entity table and the hooks nothing here uses. `MarkdownHtml`
is ours, and makes the HTML its renderers would.

`extension/autolinks/Autolinks.java` ports cmark-gfm's `extensions/autolink.c` — Copyright (c) 2014 John MacFarlane, and
GitHub, Inc., licensed BSD-2-Clause.

The examples in `core/src/headlessTest/resources/com/crystalgui/markdown/spec-examples.zip` are the CommonMark spec's 0.31.2 and
GitHub's, by John MacFarlane, CC BY-SA 4.0; they aren't in any jar.

## IntelliJ's Markdown stylesheet and Octicons — MIT, Apache-2.0

`core/src/main/resources/assets/crystalgui/html/intellij/default.css` is IntelliJ's Markdown plugin's, **unmodified** — Copyright (c)
JetBrains, itself from github-markdown-css, Copyright (c) Sindre Sorhus, MIT. `html/markdown.css` beside it makes the rules of the
plugin's `PreviewLAFThemeStyles.kt` (Apache-2.0) with this theme's variables. The five alert icons in it are GitHub's Octicons —
Copyright (c) GitHub Inc., MIT.
A code block's copy button and its tooltip follow its `copy-button.css` and `copy-button.js`.

## IntelliJ's Markdown colouring — Apache-2.0

`core/src/main/java/com/crystalgui/markdown/syntax/MarkdownSyntax.java` follows its Markdown plugin's `MarkdownHighlightingAnnotator.kt`,
`MarkdownSyntaxHighlighter.kt`, `MarkdownBackgroundHighlightingPassFactory.kt` and `MarkdownFoldingBuilder.kt`, and
`widget/texteditor/part/CodeAreasPart.java` its `MarkdownBackgroundRenderer.kt` — Copyright 2000–2026 JetBrains s.r.o. and
contributors. **Modified**: in Java, over this engine's own Markdown parser and editor. The colours are its schemes'.

## Chromium — the text a selection copies (BSD-3-Clause)

`core/src/main/java/com/crystalgui/ui/dom/TextReader.java` follows the newline, tab and space rules of Blink's
`core/editing/iterators/text_iterator.cc`. Copyright Apple Inc. and The Chromium Authors, licensed BSD-3-Clause.
**Modified**: in Java, over this engine's composed tree and computed style.

`SelectionPaint.wash` (`ui/box`) is Blink's `Color::BlendWithWhite` (`platform/graphics/color.cc`), the wash over a
selected picture. Copyright The Chromium Authors, BSD-3-Clause.

## Turndown — HTML to Markdown (MIT)

`core/src/main/java/com/crystalgui/markdown/HtmlToMarkdown.java` follows the rules of Turndown's `commonmark-rules.js` and
its GFM plugin — Copyright 2017 Dom Christie, MIT. **Modified**: in Java, over this engine's HTML parser, with the styled
spans a word processor writes and cells that span columns.

## Chromium — a link's address (BSD-3-Clause)

`core/src/main/java/com/crystalgui/html/view/LinkBubble.java` and `ui/styles/widgets/link-bubble.css` follow
`chrome/browser/ui/views/status_bubble_views.cc` — Copyright 2012 The Chromium Authors. **Modified**: an element and a stylesheet.

## Chromium — list bullets and shaded border colours (BSD-3-Clause)

`core/src/main/java/com/crystalgui/widget/text/ListSymbol.java` follows Blink's `core/layout/list/list_marker.cc` and
`TextFragmentPainter::PaintSymbol`, and `BoxPainter.shaded` follows `box_border_painter.cc`'s `CalculateInsetOutsetColor` —
Copyright The Chromium Authors, licensed BSD-3-Clause. **Modified**: in Java, over this engine's boxes and canvas.

## Chromium — grid lanes layout (BSD-3-Clause)

`taffy/src/main/java/dev/vfyjxf/taffy/tree/grid/RunningPositions.java` and `Grid`'s grid-lanes sizing and stacking
follow Blink's `core/layout/grid_lanes/grid_lanes_layout_algorithm.cc` and `grid_lanes_running_positions.cc` —
Copyright The Chromium Authors, licensed BSD-3-Clause. **Modified**: in Java, over this fork's grid layout.

## Chromium — CSS shadow values (BSD-3-Clause)

`core/src/main/java/com/crystalgui/style/property/visual/shadow/ShadowParser.java` ports Blink's
`css_parsing_utils::ConsumeShadow` and `ParseSingleShadow`
(`third_party/blink/renderer/core/css/properties/css_parsing_utils.cc`), and `ShadowList.interpolate` ports
`CSSShadowListInterpolationType::MaybeMergeSingles` and `InterpolableShadow`
(`third_party/blink/renderer/core/animation/`) — Copyright The Chromium Authors, licensed BSD-3-Clause.

**Modified**: the grammar switch carries a fourth case, CSS Text Decoration 4's non-negative text spread,
which Blink does not parse; outside `drop-shadow()`, a number with no unit is a pixel length; there is no
`calc()`; and the colour holds its `currentcolor` weight in a record rather than an `InterpolableColor`.
`ShadowData`'s two rules — sigma is half the radius, and the `ceil(3σ)` outset — are Blink's too, but that
file is LGPL and they are implemented from the spec sentence and from Skia instead.

## Chromium — underline position and letter-spaced ligatures (BSD-3-Clause)

`core/src/main/java/com/crystalgui/widget/text/UIText.java`'s `underlineAt` follows Blink's
`TextDecorationOffset` (`third_party/blink/renderer/core/layout/text_decoration_offset.cc`): where `under`,
`from-font` and `text-underline-offset` put an underline. `render/text/ElementFont.java` turns `liga`, `clig` and
`calt` off under `letter-spacing`, as `platform/fonts/shaping/font_features.cc` does. Copyright The Chromium Authors,
licensed BSD-3-Clause.

**Modified**: rewritten over this engine's font metrics, with no vertical writing.

## Chromium — CSS `border-image` (BSD-3-Clause)

`core/src/main/java/com/crystalgui/render/image/BorderImageGrid.java` ports Blink's `NinePieceImageGrid` and the tiling
of `NinePieceImagePainter` (`third_party/blink/renderer/core/paint/nine_piece_image_grid.cc`,
`nine_piece_image_painter.cc`) — Copyright The Chromium Authors, licensed BSD-3-Clause.

**Modified**: each tile is emitted with the source rect it shows, cut tiles included, so nothing is clipped; no
writing modes or zoom; and one piece draws at most 512 tiles.

## Chromium — CSS `filter` (BSD-3-Clause)

In `core/src/main/java/com/crystalgui/style/property/visual/filter/`, `FilterParser` ports Blink's
`css_parsing_utils::ConsumeFilterFunction` (`third_party/blink/renderer/core/css/properties/css_parsing_utils.cc`), and
`FilterList.interpolate` ports `CSSFilterListInterpolationType::MaybeMergeSingles` and `InterpolableFilter`
(`third_party/blink/renderer/core/animation/`) — Copyright The Chromium Authors, licensed BSD-3-Clause.
`FilterWptTest` ports the Web Platform Tests for both — Copyright © web-platform-tests contributors, licensed
BSD-3-Clause.

**Modified**: no `url()` and no `calc()`; amounts are limited where the value is made rather than where it is parsed.

## Chromium — reversing an interrupted transition (BSD-3-Clause)

`AnimationEngine.transition()` (`core/src/main/java/com/crystalgui/style/animation/AnimationEngine.java`) ports the
reversing rule of Blink's `CSSAnimations::CalculateTransitionUpdateForPropertyHandle`
(`third_party/blink/renderer/core/animation/css/css_animations.cc`): a transition sent back to where it started is
shortened by how far it had gone — Copyright 2013 Google Inc., licensed BSD-3-Clause.

## Chromium — fieldsets, and dotted, dashed and wavy lines under text (BSD-3-Clause)

Where a `<legend>` sits on its `<fieldset>`'s border (taffy's `FieldsetComputer`, `BoxPainter`) is ported from
`third_party/blink/renderer/core/layout/forms/fieldset_layout_algorithm.cc` and `core/paint/fieldset_paint_info.cc`. How a
`text-decoration` is spaced (CrystalGraphics' `CgTextLayoutEngine`) is ported from `platform/graphics/styled_stroke_data.cc`
and `core/paint/decoration_line_painter.cc`. Copyright The Chromium Authors, licensed BSD-3-Clause. **Modified**: in Java, over
this engine's layout and canvas.

## Chromium — how a wheel notch scrolls (BSD-3-Clause)

`ScrollState` takes a notch's time, and how it shortens as the scroll falls behind the wheel, from
`cc/animation/scroll_offset_animation_curve.cc` — Copyright The Chromium Authors, licensed BSD-3-Clause.

## Chromium — word movement (BSD-3-Clause, BSD-2-Clause)

`core/src/main/java/com/crystalgui/text/PageWords.java` ports Blink's `position_units_word.cc` and the word side a
double press takes (`core/editing/`): which boundary each key stops at, and Windows' trailing spaces — Copyright
2004-2009 Apple Inc. (BSD-2-Clause) and 2017 The Chromium Authors (BSD-3-Clause).

## Chromium — CSS tokenizer and variables (BSD-3-Clause)

`core/src/main/java/com/crystalgui/style/sheet/syntax/CssTokenizer.java` ports Blink's `CSSTokenizer`
(`third_party/blink/renderer/core/css/parser/css_tokenizer.cc`). In
`core/src/main/java/com/crystalgui/style/variable/`, `VariableResolver` ports `CascadeResolver`'s cycle detection
(`core/css/resolver/cascade_resolver.cc`), and it, `VarText` and `DeferredValue` port how `StyleCascade` resolves custom
properties, `var()` and pending substitutions (`core/css/resolver/style_cascade.cc`) — Copyright The Chromium Authors,
licensed BSD-3-Clause.

**Modified**: tokens are ranges of the source rather than values, so escapes are kept as written; comments are tokens,
and `//` starts one outside strings, `url()` and brackets; a malformed `var()` drops its declaration as it is parsed. A
space, and not an empty comment, keeps substituted text apart from what is beside it. Results are cached by the values
of the variables they name.

`StyleEngine` re-resolves an element whose variables changed without matching it again, as Blink does. **Only the idea is
used**: `computed_style.cc`, where Blink decides this, is LGPL, and none of its code is here.

## Chromium — CSS selector parser (BSD-3-Clause)

`core/src/main/java/com/crystalgui/style/selector/SelectorParser.java` ports Blink's `CSSSelectorParser`
(`third_party/blink/renderer/core/css/parser/css_selector_parser.cc`) — Copyright The Chromium Authors, licensed
BSD-3-Clause.

**Modified**: a class or an id can follow `::part()`, for the part, and nothing after it can have a combinator; a
`::highlight()` name can have dots; escapes, namespaces, attributes and nesting are refused, with a message that says
so.

`core/src/main/java/com/crystalgui/style/selector/HasReach.java` ports Blink's `CheckPseudoHasArgumentContext`
(`third_party/blink/renderer/core/css/check_pseudo_has_argument_context.cc`), which works out how far a `:has()` argument
reaches. **Modified**: its eleven traversal scopes are four fields. The answers `SelectorMatcher` keeps for one pass take
the idea of `check_pseudo_has_cache_scope.h` (BSD-3-Clause), and none of its code.

`core/src/main/java/com/crystalgui/app/uibuilder/document/NodeSelectors.java` ports Chromium DevTools' `cssPathStep`
(`front_end/panels/elements/DOMPath.ts`, in `devtools-frontend`) — Copyright The Chromium Authors, licensed
BSD-3-Clause. **Modified**: engine state classes are left out, a type is written as a sheet spells it, and there is no
`input[type=…]` step.

`InvalidationSets` takes its design from `core/css/invalidation/`, and `SelectorMatcher` keeps the positions it counts as
`core/dom/nth_index_cache.cc` does (both BSD-3-Clause). Neither has any of their code. **Many of
Blink's other selector files are LGPL, such as `css_selector.cc`, `selector_checker.cc`, `rule_set.cc` and
`style_engine.cc`.** No code here comes from them: matching a `:has()` entry from its anchor, recording every element
it matches from, and sending a change up to the containers, are only their ideas.

`SelectorParserTest`, `SelectorMatchingTest`, `InvalidationReachTest`, `ScopeRuleTest`, `ShadowCascadeTest` and
`HasSelectorTest` port cases from the Web Platform Tests — Copyright © web-platform-tests contributors, licensed BSD-3-Clause.

`core/src/headlessTest/resources/com/crystalgui/style/custom-property-animation.tsv` holds the cases of the Web Platform Tests'
`css/css-properties-values-api/animation` — Copyright © web-platform-tests contributors, licensed BSD-3-Clause. **Modified**: each
call of its helpers is one row. It does not ship.

`core/src/test/java/com/crystalgui/conformance/waapi/` ports the Web Platform Tests' `web-animations/` — Copyright ©
web-platform-tests contributors, licensed BSD-3-Clause. **Modified**: each `test()` is rewritten in Java under its own
name, against this engine's API. It does not ship.

## Layout tests recorded from a browser (MIT, BSD-3-Clause)

`core/src/test/resources/conformance/grid.json` and `flexbox.json` hold Rust [Taffy](https://github.com/DioxusLabs/taffy)'s grid and
flexbox test pages — Copyright © 2018 Visly Inc., © 2026 Taffy Authors, licensed MIT. `subgrid.json` holds the Web Platform Tests'
`css/css-grid/subgrid` — Copyright © web-platform-tests contributors, licensed BSD-3-Clause. **Modified**: each page is
kept as its elements, their styles and the boxes Chrome gave them, by `tools/conformance/layout.py`. None of them ships.

## Conformance tests recorded from a browser (BSD-3-Clause)

`core/src/test/resources/conformance/` holds cases of the [Web Platform Tests](https://github.com/web-platform-tests/wpt)'
`css` pages — Copyright © web-platform-tests contributors, licensed BSD-3-Clause. **Modified**: each page is kept as its CSS, its
elements and the calls it makes to the tests' helpers, with what Chrome answered, by `tools/conformance/record.py`. None of it ships.

## jsoup (MIT, tests only)

© 2009–2025 Jonathan Hedley. `org.jsoup:jsoup` reads web-platform-tests' pages in `core`'s conformance tests. A test
dependency: it is in no jar.

## Ahem test fonts (public domain, CC0; tests only)

`core/src/test/resources/assets/cguitest/fonts/` holds `Ahem.ttf` and `ahem-ex-500.otf` from the
[Web Platform Tests](https://github.com/web-platform-tests/wpt), whose glyphs have known measures. Both declare
themselves public domain, with [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) where that isn't
recognised. None of it ships.

## Unicode's test files (Unicode License v3)

`core/src/test/resources/conformance/text-*-failing.txt` holds lines of the Unicode Character Database's break test files —
Copyright © Unicode, Inc., licensed under the [Unicode License v3](https://www.unicode.org/license.txt). **Modified**: only the
cases that fail here, without their comments. The files themselves are downloaded by `tools/conformance/unicode.py`. None of it ships.

## Chromium — `font-style` interpolation and `ObserverListThreadSafe` (BSD-3-Clause)

`core/src/main/java/com/crystalgui/style/property/visual/text/FontStyle.java` (`interpolate`) follows Blink's
`CSSFontStyleInterpolationType` (`third_party/blink/renderer/core/animation/`) — Copyright The Chromium Authors,
licensed BSD-3-Clause: `normal` is 0 degrees, oblique angles change smoothly, and anything with `italic` changes at
the halfway point.

`core/src/main/java/com/crystalgui/core/async/Broadcast.java` takes the semantics of Chromium's
`ObserverListThreadSafe` (`base/observer_list_threadsafe.h`) — each subscriber hears an event on the sequence it
subscribed from — and none of its code.

**Read, not ported:** Chromium's `css_properties.json5`, `css_selector.cc`, `media_feature_names.json5`,
`at_rule_names.json5` and `navigation_query.cc` were read for their lists of names and for what `(preview)` answers
(`NavigationState::IsInPreview`); the explainer for `max-content-sizing` was the spec for `ShrinkToFit`. No line of
them is here.

## Chromium — font-stretch matching (BSD-2-Clause)

`core/src/main/java/com/crystalgui/render/text/FontFamilyCache.java` chooses a declared family's faces by `font-stretch`
as `StretchDistance` does in `platform/fonts/font_selection_algorithm.cc`. Copyright 2017 Apple Inc., licensed BSD-2-Clause.

## Chromium — which characters take an emphasis mark (BSD-3-Clause)

`UIText.takesEmphasis` in `core/src/main/java/com/crystalgui/widget/text/UIText.java` is `CanReceiveTextEmphasis` of
`platform/text/character.cc`. Copyright The Chromium Authors, licensed BSD-3-Clause.

## Fonts

The code face is **JetBrains Mono**, © 2020 The JetBrains Mono Project Authors, under the
**SIL Open Font License 1.1**. <https://github.com/JetBrains/JetBrainsMono>

Three obligations, and the third is the one that catches people:

1. The copyright notice and the licence travel with the distribution — so `OFL.txt` ships **beside the
   font file**, in `ui/fonts/`, not only referenced from here.
2. The font may not be sold on its own. It is not; it is one asset inside a UI engine.
3. **A modified version may not use the reserved font name.** So a subsetted or re-hinted build must be
   renamed. We ship it verbatim, which avoids the question entirely — and that is the reason to keep
   shipping it verbatim rather than trimming it to the glyphs we use.

> **Why monospace, and why only for code.** Anything that lays code out by *counting characters* — the
> Quick Documentation popup's hanging indent under `implements`, indent guides, a column ruler — is exact
> in a monospace face and only approximate in a proportional one, because a space is narrower than an
> average glyph by a ratio that changes with the size. That is not tunable; it is a property of the face.
>
> It was briefly the default for the **whole UI**, and that was an overreach: the argument above is about
> code and says nothing about a menu bar or a tab strip, which read worse in it. Both references split it
> the same way — IntelliJ uses **Inter** for the entire IDE and JetBrains Mono only in the editor, and VS
> Code pairs the system UI font with a mono editor face. So `editor/text-editor.css` names the code surfaces and
> everything else inherits the proportional default.

**Roboto is the UI face**, and also the second entry in the code stack: `font-family` is a
preference list, so it supplies any glyph JetBrains Mono lacks. **Inter** ships beside it for a UI that asks for it
by name. Both are under the SIL OFL 1.1, with `Roboto-OFL.txt` and `Inter-OFL.txt` beside them. CrystalGraphics carried it until 2026-09-11 and now ships no fonts.

## Ports, as opposed to assets

Code in this repository ports algorithms and module boundaries from other editors. The rule is recorded in
`AGENTS.md` § *Licences are load-bearing here*, and repeated because it is the thing most likely to be got
wrong by someone moving fast:

| Source | Licence | What is permitted |
|---|---|---|
| VS Code / Monaco, CodeMirror 6 | **MIT** | **Port the code.** Attribute in the class javadoc, naming the source file |
| **IntelliJ Community** | **Apache 2.0** | **Port the code**, with attribution and the statement of modifications § 4(b) asks for. **Source is now ported, not only behaviour** — the diff/merge algorithms in the table above, each carrying its own § 4(b) statement. *(This row read "behaviour rather than source" until 2026-08-22, which was true when written and stopped being true the moment `com.crystalgui.text.diff` took `FairMergeBuilder`. A licence index that describes an older state of the repository is worse than none, because it is the thing somebody checks instead of looking.)* Behaviour-only ports remain: `JavaDocs` follows `JavaDocInfoGenerator`’s block-tag section order (deprecated → params → return → throws → since → author/version → the API tags → see-also → unrecognised last) and its inline-tag mapping, each named at the rule it decides. The file-type icons in the table above are the same licence arriving as assets |
| **Zed** | **GPL-3.0** | **Read for shape only.** Copying it would impose GPL on this repository. `Rope`/`TextSummary` take `SumTree`'s *design*; not a line of its code |

## Trademarks

No licence here grants trademark rights — Apache 2.0 § 6 says so explicitly, and MIT is silent, which
amounts to the same. Product logos and language marks (the JetBrains and IntelliJ IDEA marks, the Java
coffee cup, the Python, Rust and Docker logos) belong to their owners regardless of the licence on the file
they arrive in.

This matters for what we *ship*, not for what we test against. The IntelliJ Platform file-type icons in
`ui/icons/files/` are JetBrains' own drawings of documents and are not marks. `IntelliJ_IDEA_Icon.svg`
**is** a mark, and lives in `core/src/test/resources/` for that reason — it is the SVG renderer's torture
test (nested groups, four `userSpaceOnUse` gradients, entirely filled polygons) and is deliberately not in
the jar.


## Query families: folds, indents and scopes

`highlights.scm` (but CSS's, below) and `injections.scm` come from **the grammar author's own** `queries/` directory, which
is the rule `lib/tree-sitter/README.md` records and the reason those are not listed separately here: they
travel under their grammar's own licence.

The other three do not exist upstream. `tree-sitter/tree-sitter-java` ships `highlights.scm` and
`tags.scm`; `tree-sitter-grammars/tree-sitter-glsl` ships `highlights.scm` alone. The pattern is general —
a *grammar* repo ships highlights and tags, and the richer families live in editor **runtime** repos — so
for `folds.scm`, `indents.scm` and `locals.scm` there is no author's file to match, and the choice was a
licence one:

| Source | Licence | What it would cost |
|---|---|---|
| **nvim-treesitter** ✅ | Apache-2.0 | Licence, notice, and a statement of modifications — the terms the IntelliJ file icons already ship under |
| Helix runtime | MPL-2.0 | File-level copyleft: each `.scm` stays MPL and carries its own notice |
| Write our own | — | Eighteen files, ours, no notice — and a maintenance line nobody would keep up |

**nvim-treesitter, under Apache-2.0.** Not because the vocabulary is nicer — Helix's indent dialect is
smaller and is the one actually written down as a specification — but because it is the only source of
maintained files for all six of our languages under terms this repository already satisfies.

### The statement of modifications Apache-2.0 § 4(b) asks for

1. **The `; inherits:` chain is resolved by concatenation.** nvim-treesitter's loader reads
   `; inherits: ecma,jsx` at runtime and loads those files ahead of the language's own. This engine has no
   such mechanism, and adding one to read eighteen files would be machinery for a feature nobody asked
   for — so the inherited files are concatenated ahead of the language's own, in inheritance order, at
   vendoring time. Every file's header names exactly which upstream sources it was built from. No pattern
   is edited, removed or reordered.
2. **One pattern is added, at load rather than in the file.** Upstream's ECMAScript `locals.scm` captures
   `var` declarations, imports, functions and methods and **no parameters at all**, so every JavaScript
   argument resolves to nothing and renders as an ordinary local — which is the one distinction that
   family exists to draw. Three patterns are appended by `Queries.captureJavaScriptParameters`, marked in
   the query text as ours. The vendored resource is untouched.
3. **`css/locals.scm` is absent** because upstream ships none.
4. **`css/highlights.scm` is nvim-treesitter's too, and changed.** The grammar author's own calls classes, ids and
   properties one thing and leaves a value's words out. Ours renames what a selector and a value are captured as and
   adds what upstream leaves out, as the file's header lists.

`@indent.align` is the one capture of the dialect that is read and ignored: it needs a *column* rather
than a level, which is not what `IndentationProvider` answers in. `TreeIndents` says so in its own header.

## Chromium — CSS table layout (BSD-3-Clause)

`dev.vfyjxf.taffy.tree.TableComputer`, in the taffy fork, ports Chromium's column constraints, column and row size
distribution and placing from `third_party/blink/renderer/core/layout/table/` (`table_layout_utils.cc`,
`table_layout_algorithm.cc`, `table_layout_algorithm_types.cc`) — Copyright The Chromium Authors, licensed
BSD-3-Clause.
