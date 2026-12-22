# Icon attribution

Two sets ship here, under two licences. Most files are **verbatim**; the ones that are not are named
below, per directory, under a **Modified** heading. Apache 2.0 § 4(b) requires modifications to be
declared, so the split is the point of this file rather than a detail of it.

> This paragraph used to say every file was verbatim. That stopped being true the first time a
> hard-coded grey was swapped for `currentColor`, and the Modified lists below had already grown around
> it — a summary line contradicting the detail it summarises, which is the one thing a notice file must
> not do.

## `filetypes/`, `toolwindows/` and `general/` — IntelliJ Platform icons

**Copyright © 2000–2023 JetBrains s.r.o. and contributors — Apache License 2.0.**

The **2023 "New UI" set**, taken from the official browsable index at
<https://intellij-icons.jetbrains.design/>. Every file carries the licence header in its own source.

Full licence text: <https://www.apache.org/licenses/LICENSE-2.0>

Each file type ships a light and a dark drawing, as `name.svg` and `name_dark.svg`. The set is **not
enumerated here on purpose** — it grows as icons are pulled from the index, and a list in a notice file is
a second copy of a fact that `ls filetypes/` already states, which is the copy that goes stale. The licence
below covers everything in that directory.

**Unmodified.** Only the directory they sit in has changed.

`toolwindows/` holds the same set's tool-window marks — `notifications.svg` and `problems.svg`, each with a
`_dark` companion, drawn by the rail buttons for the Notifications and Problems panels. Same copyright, same
licence, same "unmodified" statement, and reached through the same `FileIconTheme.withVariant` suffix
convention as the file types; it is a separate directory only because a tool-window mark is not a file type
and `default.json` should not have to say so.

`general/action/` holds the same set's action marks — the `pin` family (`pin`, `pinHovered`,
`pinSelected`, each with a `_dark` companion), which W14's always-on-top affordance draws. Same copyright,
same licence, same "unmodified" statement, and the same `_dark` suffix convention. A separate directory
because JetBrains' own index groups them that way and keeping their paths makes the next pull a copy
rather than a decision.

**`toolwindows/run.svg` is not one of them.** It is ours, drawn to Feather's geometry and stroke
conventions the same way the severity three below are, because the set above had no run mark to take and
reproducing one from memory would be a worse kind of copying than none. It uses `currentColor` rather than
a fixed grey, so unlike its neighbours it needs no `_dark` companion — `withVariant` falls back to the base
file and the colour arrives from the cascade.

`nodes/java/` holds the same set's **node icons** — the badges a completion list and a structure view draw
beside a symbol: `method`, `field`, `class`, `interface`, `enum`, `record`, `annotation`, `parameter`,
`variable`, `constructor`, `lambda`, `exception`, and the abstract/anonymous variants of several. Same
copyright, same licence, same "unmodified" statement, same `_dark` suffix convention.

`staticMark` and `finalMark` are **overlays** rather than icons: each is drawn on its own 16x16 canvas with
its glyph already placed in a corner — static bottom-left, final top-left — so they compose by being stacked
over a base icon at the same size, and both can appear at once. That is JetBrains' own composition model,
and it is why they are layered rather than scaled into a small corner box.

> An earlier revision of this file described a 2021 set of 47 icons pulled from `platform/icons/src/` in
> the `intellij-community` repository. That set was **replaced wholesale**, not extended: the 2023 icons
> are a different drawing language — outlined and warm where the old ones were flat polygons in blue and
> grey — so the two cannot appear in one file tree without looking like a mistake. The old set also carried
> a long tail nothing here will ever open (`jsp`, `jspx`, `jupyter`, `microsoftWindows`, `uiForm`,
> `diagram`, `aspectj`, `idl`, `hprof`, `jfr`, `wsdl`), which is why the replacement is smaller as well as
> newer.

### Light and dark

Every icon here ships as both `name.svg` and `name_dark.svg`, and **both are wired up**: `default.json`
names only the stem, and `FileIconTheme.withVariant` appends the suffix for the active
`FileIconTheme.Variant`, falling back to the stem when an icon has no dark drawing. An icon that reads on
either background is therefore free to ship once, and a theme never has to say so.

Which variant is active is currently one static on `FileIconTheme` — provisional, and documented there as
such: there is no editor-theme concept for it to be a property of yet.

### What is deliberately missing

Several languages have **no icon in the Platform set** — theirs live in per-language plugin modules, and a
few are specific to a paid product. GLSL has no JetBrains icon at all; its IntelliJ support is third-party.
Those extensions resolve to the plain text document until an icon is pulled in for them.

Which ones are still outstanding is stated where it is actionable — in `default.json`, as the entries whose
value is `filetypes/text`. It is not restated here, for the same reason the shipped set is not listed above.

They are still listed individually in `default.json` rather than left to fall through, because listing them
is what gives each one its own `.filetype-*` class — so a stylesheet can tell a Kotlin file from a Rust one
today, on the label, even while they share a glyph. Filling one in later is a one-line change to the value.

Closing the gap means either hunting the plugin paths on the index above or filling in from
[Material Icon Theme](https://github.com/PKief/vscode-material-icon-theme) (MIT), which is licence-compatible
but a visibly different drawing style: 32px and saturated against IntelliJ's 16px and muted. Mixing them in
one file tree is the cost.

## The rest of this directory — Feather

**Copyright © 2013–2023 Cole Bemis — MIT License.**

<https://github.com/feathericons/feather>

`folder.svg`, `file-text.svg`, `image.svg`, `code.svg`, `package.svg`, `x.svg`, `more-vertical.svg`,
`activity.svg` (the frame profiler's mark),
`search.svg` (the emoji picker's search box, its `<line>` as a path),
`rotate-ccw.svg`, `repeat.svg`, `copy.svg`, `crosshair.svg` (the VFX Lab's toolbar),
`general/action/link-2.svg` (the Free Transform bar's W/H chain, filed with the actions it sits among —
Feather's geometry, with its relative commands written out absolute and its `<line>` as a path, as
`x.svg`'s are),
and the three severity
marks the notification cards draw — `info.svg`, `alert-triangle.svg`, `alert-circle.svg`. Stroked, 24×24,
authored as `stroke="currentColor"` — which is what makes them theme from the cascade for free, and why
they are kept around as chrome marks even though the file tree now uses the IntelliJ set.

The severity three are drawn to Feather's own geometry and stroke conventions rather than copied byte for
byte, which changes nothing about the obligation: the notice travels with the distribution either way, and
guessing at where the line falls is a worse bet than naming the source.

`play.svg` and `pause.svg` (the VFX Lab's transport) are ours too, filled as `stop.svg` is, on Feather's
geometry.

**The three `window-*.svg` marks are ours**, on the same footing as `stop.svg` and `toolwindows/run.svg`:
drawn to Feather's geometry and stroke conventions because the set has no window-control marks to take.
`window-minimize` is a single centred rule, `window-maximize` an outlined square, `window-restore` two
offset squares — what every window manager since Windows 95 has drawn for the three. `x.svg` beside them,
which Feather does have, serves as the close mark.

> Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
> associated documentation files (the "Software"), to deal in the Software without restriction, including
> without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
> copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the
> following conditions:
>
> The above copyright notice and this permission notice shall be included in all copies or substantial
> portions of the Software.
>
> THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT
> LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO
> EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER
> IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR
> THE USE OR OTHER DEALINGS IN THE SOFTWARE.

## `nodes/ui/` — this project's own

The Hierarchy's element glyphs are **drawn for CrystalGUI** and carry no third-party notice: one file per
kind, named after the kind's tag (`button.svg`, `tabview.svg`), plus the layout marks `column`, `row`,
`wrap`, `grid`, `frame`, `absolute` and the addon `component`. 16-unit view box, single-tone in
`currentColor`, so none has a `_dark` twin — the tint is a theme's `--kind-glyph-*` token.

`toolwindows/library.svg`, `general/action/viewRows.svg` and `general/action/viewCards.svg` are ours too,
drawn the same way for the Library's stripe button and the two faces of its view toggle.

`general/action/freeTransform.svg` is ours as well — the Platform set has no free-transform mark. It is
the bounding box with its four corner handles, which is what Photoshop, Illustrator and Figma have all
drawn for this since the 1990s, and what the builder's own selection draws on the canvas. Single-tone
`currentColor`, so it needs no `_dark` companion. The handles are deliberately chunky at 3 units on a
16 box: `menu:state(has-icons)` renders a mark at **10px**, so everything here is seen at 0.625 scale and a
2-unit detail would come through at a pixel and a quarter.

`general/action/rename.svg` and `duplicate.svg` are ours too; the set has no mark for either. Rename is a
text field with its caret breaking the right edge. Duplicate takes `copy`'s two-sheet silhouette and puts a
plus on the front sheet. Single-tone `currentColor`, no `_dark` companion.

`general/action/copySelector.svg` is **modified from the Platform's `copy.svg`** (Apache 2.0 § 4(b), stated
in the file's header too): the three text lines on the front sheet are replaced by a selector's `#`, drawn
with the same 1-unit rounded bars, so it sits beside Copy in a menu as the same icon saying something more
specific. Single-tone, like the `copy` it comes from, so no `_dark` companion.

`general/action/copyAttributes.svg` and `pasteAttributes.svg` are **modified from the Platform's
`copy.svg` and `paste.svg`** the same way (Apache 2.0 § 4(b), stated in each file's header): the text
lines are replaced by two sliders, so a style being moved reads as Copy and Paste of something that is
not content. Same 1-unit bars, single-tone, no `_dark` companion.

`nodes/mesh/*.svg` — sphere, capsule, cylinder, cube, quad and customMesh — are ours; the Platform set has
no primitive shapes. Line drawings with one or two seams each (an equator, a rim, a cube's three faces) so a
shape reads as a solid rather than as its outline, and the custom mesh is a faceted gem. Single-tone
`currentColor`, round caps and joins, no `_dark` companion.

## `emoji/` — this project's own

The emoji picker's category marks (one per category) and its heading chevrons, drawn for CrystalGUI: 24-unit view box,
single-tone in `currentColor`.

## Trademarks

Neither licence grants trademark rights — Apache 2.0 § 6 says so outright. The file-type icons above are
JetBrains' own drawings of documents, not marks. The **IntelliJ IDEA logo is** a mark, which is why it lives
in `core/src/test/resources/` and not here: it is the SVG renderer's torture test, not a shipped asset.

## `general/action/` — IntelliJ Platform (Apache 2.0)

`intentionBulb`, `add`, `addDirectory`, `addFile`, `collapseAll`, `copy`, `cut`, `delete`, `edit`,
`expandAll`, `locate`, `paste`, `pin`, `pinHovered`, `pinSelected`, `redo`, `reformatCode`, `refresh`,
`reset`, `run`, `rerun`, `save`, `scrollDown`, `settings`, `softWrap`, `stop`, `undo` — action icons
from the IntelliJ
Platform, © 2000-2023 JetBrains s.r.o. and contributors, used under the Apache License 2.0.

**`link-2.svg` is not one of them.** It is Feather's, under the MIT notice above, filed here beside the
actions it sits among in a toolbar.

The line this directory is split along is **whether the colour carries meaning**, and it is the same line
`general/search/` sits on the far side of.

**Unmodified**, shipped with their `*_dark.svg` variants: `intentionBulb`, `addDirectory`, `addFile`,
`pin`, `pinSelected`, `reformatCode`, `run`, `rerun`, `stop`. These carry
meaning in their colour — the bulb's amber glass says "there is something to do here", the blue `+` on
`addFile`/`addDirectory` is what makes them *new* rather than *open*, Stop's red says the button is
live — and recolouring them from CSS would throw away what they are. The three a menu row names are
listed in `ActionIcons.COLOURED`, which is what exempts them from the cascade check in
`CommandIconsResolveTest`. `icon()` resolves the
light/dark pair through `CgUiSvg.ofIcon`.

**Modified**, which Apache 2.0 § 4(b) requires stating:

- `undo`, `redo`, `reset`, `settings`, `cut`, `copy`, `paste`, `save`, `refresh`, `edit` — every hard-coded
  `fill`/`stroke="#6C707E"` replaced with `currentColor`. These are the **menu** marks (`Command.icon`),
  and a menu row's glyph has to do what its label does: dim with `menuitem:disabled`, and take the
  theme's foreground rather than a grey chosen for JetBrains' own background. `Undo` greyed out with a
  black arrow beside it is the case that makes the point.

  **Both halves of each pair are converted**, and the twin is not the redundant one: `CgUiSvg.ofIcon`
  resolves a name through `FileIconTheme.withVariant`, whose default is `Variant.DARK`, so
  `general/action/undo` loads `undo_dark.svg`. Converting only the light file changes nothing a menu
  can see — which is what the four above avoid by dropping their twins, since `withVariant` falls back
  to the base name when no dark drawing exists. These keep theirs, so both files carry `currentColor`
  and either resolution draws the same mark.

- `delete`, `scrollDown`, `softWrap` — every hard-coded `fill` replaced with `currentColor`, **in both
  the light file and its `_dark` twin**. They are chrome marks in a console's control stripe, not
  coloured symbols, so they have to follow the theme and dim when their action is unavailable. Same
  change and same reason as `general/search/`.

  For a long time only the light file was converted, which achieved nothing: `withVariant` defaults to
  `Variant.DARK`, so the twin is the file that loads and all three went on painting a fixed `#CED0D6`.
  `CommandIconsResolveTest` is what surfaced it, the first time a command named `delete`.
- `add`, `collapseAll`, `expandAll`, `locate` — every `fill`/`stroke="#6C707E"` replaced with `currentColor`,
  and their `_dark` twins dropped: they are a tool window's title actions, drawn in the header's icon colour
  and dimmed while their command is unavailable.
- `pinHovered` — one fill retuned per variant: the pin head's `#EBECF0` → `#B4B8BF` (light) and
  `#43454A` → `#5A5D64` (dark). Geometry, outline and the second tone are untouched, and the file is
  still multi-tone — this is emphatically NOT the `currentColor` treatment two sections down, which
  works only because those icons are single-tone chrome marks and would flatten this one into a
  silhouette.

  **Upstream's two values are IntelliJ's own hover BACKGROUND colours**, which is the whole reason the
  change was needed: the variant exists to keep the pin's head opaque against the cell it sits on, so
  it is a compositing correction rather than a state cue, and it is invisible in both themes wherever
  the host's hover colour differs from JetBrains'. Ours is `#35373B`, eight units from `#43454A`, so
  hovering the caption pin looked identical to not hovering it — reported, reasonably, as the hovered
  icon never being drawn. It was being drawn the whole time; `WindowFrame`'s three overlay rules and
  the `_dark` resolution were all correct. The retuned value is a third tone sitting between our cell
  and the icon's outline, so the head reads as filled. Retune it there if the caption is ever
  restyled — it is one hex value per file, and `--window-control-hover-bg` is what it answers to.

- `rerunDisabled`, `stopDisabled` — **new files**, the geometry of `rerun` and `stop` recoloured to
  `currentColor`, with the play triangle's pale interior dropped so the glyph reads as one flat tone.
  They exist because the enabled pair's colour is baked in: `currentColor` is bound at draw time and a
  hard `#DB3B4B` is not, so a CSS `color` rule dimmed every glyph in the Run panel except the two that
  most needed it. Swapping the drawable on `:disabled` is what a hard-coded palette costs, and it is
  JetBrains' own model — the Platform ships state variants rather than tinting one file.

## `general/search/` — IntelliJ Platform (Apache 2.0)

`search`, `matchCase`, `exactWords`, `regex`, `newLine`, `filter`, `up`, `down` — the Find toolbar icons
from the IntelliJ Platform, © 2000-2023 JetBrains s.r.o. and contributors, used under the Apache License
2.0.

**Modified**, which Apache 2.0 § 4(b) requires stating: every hard-coded `fill="#6C707E"` was replaced with
`fill="currentColor"`. The engine leaves `currentColor` unresolved in its cached draw ops and binds it at
draw time (see `CgUiSvg`), so one file is themed from CSS and reacts to `:hover` and the on/off state. The
upstream `*_dark.svg` variants exist precisely because the fills are hard-coded upstream; with the colour
bound at draw time they are duplicates, and they were removed rather than shipped unused.
