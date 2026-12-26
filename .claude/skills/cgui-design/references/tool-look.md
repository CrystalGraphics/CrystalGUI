# The look: a professional editor

**For anything somebody works in:** the workbench, Crystal Editor, labs, inspectors, graphs, timelines. It should feel like
software a studio pays for. [`aaa-look.md`](aaa-look.md) is for playing, and this is for making.

## Follow the best tool for the job

People already know these programs, so copy how they work, not only how they look. **Pick by what the person is doing in that
panel.** One window can have several: a scene, its properties and the script on it.

| They're working on | Follow | For |
|---|---|---|
| code: scripts, styles, shaders, data files, search, refactoring, Git, running and debugging | **IntelliJ** and **VS Code** | the editor and its gutter, tabs, project tree, completion, problems, the command palette, search everywhere, the terminal |
| a scene, a model, a material, a UI on a canvas | **Blender** and **Unreal** | the viewport and its overlays, gizmos, the outliner, properties |
| a node graph | **Unreal's Material and Blueprint editors**, **Blender's node editors** | pins coloured by type, dragging a wire out to search for the next node, reroutes, comment boxes |
| time: animation, effects, sequences | **Unreal's Sequencer and Niagara**, **Blender's Dope Sheet and Graph Editor** | tracks and keys, scrubbing, curves, frame snapping |
| lots of assets | **Unreal's Content Browser** | thumbnails you can size, folders beside them, filters, dragging one into the scene |

If two of them disagree, follow the one made for that job. Say in the brief which program and which panel you followed. If
you aren't sure how it behaves, look it up instead of guessing.

## ArtCraft: professional tools whose source you can read

**Open these before designing any tool.** [ArtCraft](https://getartcraft.com/apps) is remaking the best-known creative programs
from scratch in Rust, in the open. Blender and Unreal show you what a good panel does. **These also show you how it's built,
under licences that let us port it.** Each is at `github.com/storytold/<name>`:

| You're making | Open | Its UI code |
|---|---|---|
| a material or shader graph | `materialcraft` | `crates/ui-egui/src/` in `graph/`, `property/`, `view2d/`, `view3d/` |
| painting on a model | `texturecraft` | `crates/ui-egui/src/`, `viewport/`, `bake_mode/` |
| a UI or canvas editor | `figcraft`, `vectorcraft` | `crates/ui-egui/src/`, `canvas/`, `panels/` |
| effects, compositing, a graph editor for keys | `effectcraft` | `crates/ui-egui/src/panels/`, `viewer/`, `effect_controls/` |
| a timeline or a sequence | `filmcraft` | `crates/ui-egui/src/panels/timeline/` |
| 2D animation and frames | `anicraft` | the README, then `docs/` |
| layers, brushes, tools and their options | `photocraft` | `crates/ui-egui/src/tools/`, `panels/`, `dialogs/` |
| **any of them** | **`craft-libs`**, what they all share | `crates/ui-panels`, `ui-patterns`, `ui-canvas`, `ui-widgets`, `theme` |

**Start with these pages of `craft-libs`:** `docs/components-index.md` lists every component with its job, `docs/ui-docking.md` is how the
docking works, and `docs/color-tokens.md` names each colour by where it shows. Compare that one with our theme variables.

**Look before you read.** Most of the apps have pictures of their whole workspace in `docs/images/`. `materialcraft-workspace.png` and
`filmcraft-hero.png` are the standard for how much a tool should fit in one window. Read a file, or save a picture to your own
temporary folder, without cloning anything:

```bash
gh api repos/storytold/craft-libs/contents/docs/components-index.md -H "Accept: application/vnd.github.raw"
gh api repos/storytold/materialcraft/contents/docs/images/materialcraft-workspace.png \
    -H "Accept: application/vnd.github.raw" > "$CLAUDE_JOB_DIR/tmp/materialcraft.png"
```

- **Porting is allowed.** Those nine are MIT or Apache 2.0. Name the source file in the class's javadoc, and add it to `THIRD-PARTY.md`. Check
  the licence of any other repository first. Their logos and brand pictures aren't ours to use.
- **Port how it behaves, not how it draws.** It's Rust on `egui`, which redraws everything each frame. Take the model, the
  hit testing, the snapping and the sizes, then build it from our widgets and CSS.
- **They're young.** The site calls them *early alpha* or *in development*. If one disagrees with Blender or Unreal about how something should
  behave, the older program wins.
- **They're made to be driven by agents**, with an MCP server and a command line (`docs/mcp.md` or `docs/agents.md`). You don't need that to
  read them. Installing or running one is the user's decision, so ask first.

## What they all do

- **The work fills the window.** The viewport, graph, canvas or code gets most of the space, in the middle. Lists go on one side,
  properties on the other, and time or logs along the bottom. The panels round it dock, resize and hide.
- **Properties are rows in two columns:** names on the left, values on the right, with the split at the same place all the way
  down. Group them under headings that fold. This one pattern does more to make a tool look professional than anything
  else.
- **Numbers are for dragging.** Drag across the value to change it, click it to type, and show its unit. Vectors sit on one row, with X
  red, Y green and Z blue.
- **What's changed from its default shows**, with one click to put it back.
- **Dense and even.** Rows are all one height and close together. One text size does nearly all the work, and a heading differs by weight or
  background. If a panel shows eight properties where Unreal shows twenty, it's too big.
- **Greys, and one accent.** Surfaces differ by small steps of grey: fields are darker than their panel, and headers lighter. The
  accent only means *selected* or *focused*. Other colours are for data: axes, pin types, keys, errors.
- **Flat, with small corners.** No shadows inside the window, no gradients, no glass, no cards.
- **Icons on tools, words on properties.** Icons are one size, one line weight and one colour, and each has a tooltip with its
  shortcut.
- **It never gets in the way.** Changes apply live, with undo. Avoid dialogs: use a panel, or a small popover beside the thing.
- **Everything has another way in:** a right-click menu for what's under the pointer, a shortcut, and a command you can search for.
- **Nothing moves for show.** Panels open at once.

## Unreal's greys, to compare with

These are the defaults in Unreal's own editor style. **Don't paste them in.** A tool follows the player's theme, so use its variables.
They're here to show how small the steps are:

| Surface | Colour |
|---|---|
| a field | `#0f0f0f` |
| the window behind the panels | `#151515` |
| a panel | `#242424` |
| a heading | `#2f2f2f` |
| a dropdown or a plain button | `#383838` |
| pointed at | `#575757` |
| text | `#c0c0c0`, and white when pointed at |
| selected and focused | `#0070e0` |

## Slop, in a tool

| Slop | Instead |
|---|---|
| each property in its own card, with its name above and lots of padding | two columns, one row each |
| a dashboard of big numbers and round panels | the thing being edited |
| a welcome message, or a sentence explaining the panel | an empty state with the first action: *"Drop a texture here, or choose one"* |
| a big *Save* or *Apply* under every panel | live changes, undo, and one save for the document |
| a hero title, a picture behind the panels, or huge type | that's `aaa-look.md`, and it doesn't belong here |
| an accent on every button and heading | keep it for what's selected |

## Before you show it

- **Put it beside the same panel in the real program, or in ArtCraft's.** Does it show as much, line up as well, and work the same way?
- **Fill it with a real job:** 60 properties, 300 assets, a name that doesn't fit.
- **Squash the panel to 240px wide.** Names shorten with `…`, and values stay usable.
- **Could somebody who uses that program every day start working without help?**
