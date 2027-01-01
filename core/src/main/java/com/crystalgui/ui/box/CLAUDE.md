# `ui/box` — the box tree

> Loads itself: Claude Code reads this file the first time an agent reads any file in this folder or below. Moved verbatim from [`AGENTS.md`](../../../../../../../../AGENTS.md), which keeps the rules every session needs.

## Stack 3: the box tree — `ui/box`

**Laid out ONCE, with no feedback into it.** The old engine looped `while (isLayoutDirty())` and let a
post-layout callback write style that dirtied it again; that is what made `UIText` settle in two or
three passes and what made a placement write land in the same frame. Here a pass that wants to move
something writes on the NEXT layout, which is why an unplaced popup is laid out off-screen rather than
drawn at its containing block's corner.

| Class | Owns |
|---|---|
| `BoxTree` | one `TaffyTree` per document, synced from the COMPOSED tree only on frames the node tree REPORTED a structure change, restyled by `ComputedStyle` identity, computed once, and composed top-down into world matrices |
| `Box` | geometry, hosting, mirrors, the ONE `localToWorld`, and `hitTest` — which inverts exactly that matrix, so a click lands on what will be drawn with no paint having happened |
| `BoxStyle` | `ComputedStyle` → Taffy, and the only place the project's defaults are stated |
| `Measurable` | `Constraints`/`Size`/`Fit` — the engine ASKS a node for a size instead of being told |
| `BoxPainter` | every box drawn in its OWN space, with the pose set from `localToWorld` |

### Units: CSS pixels out, device pixels in

`Box`'s public answers (`x()`, `width()`, `clientWidth()`, `contentBoxWidth()`, `scrollTop()`, `border()`…) are CSS
pixels at the box's effective zoom; its fields (`box.width`, `box.x`) and everything Taffy and the painter touch are
device pixels. `Box.zoom()` is the ratio. A box's local space (`toLocal`, `localToWorld`'s input) is its CSS pixels,
world space is device pixels, so compare a size against a world position only after dividing by the zoom. A
`Measurable` is asked in CSS pixels; `BoxTree` converts. Lengths reach Taffy already zoomed (`ZoomedLengths` in
`BoxStyle`), percentages untouched.

### Three widths, and they are different questions

`width()` is the border box. `clientWidth()` is the padding box — what scrolls. `contentBoxWidth()` is
the content box, where text goes. And `contentWidth()` is the extent of what is INSIDE, which for a
widget with no child nodes is **zero** — a `TextField` that draws its own glyphs has none, so a scissor
taken from `contentWidth()` clips its text away entirely.

### `Box.x()` is PARENT-RELATIVE

The old runtime cache accumulated through every ancestor, so `a.getX() - b.getX()` was a legitimate way
to ask where `a` is relative to `b` for any pair. Here it is only meaningful when the two share a
parent, and it is silently wrong otherwise — wrong by an amount that depends on how deep in the tree
they are. `Box.centreIn(box, space)` and `Box.originIn(box, space)` are the conversion, through
`worldToLocal`, which also carries the intervening transforms and scrolls that a subtraction never did.

### `position: fixed` splits layout from hosting

A fixed box stays hosted where it sits, so it paints, stacks and inherits opacity there, but the layout engine lays it
out under `Box.fixedIn` (the screen, or the nearest ancestor with a transform or filter) and composing places it from
that box. Its `x()` is relative to `fixedIn`. Anything walking up to ask where a box is or what scrolls it uses
`placedIn()`, and anything asking what clips it skips the boxes between it and `fixedIn`. A stacking context that also
clips still cuts it.

An absolute box whose host is `position: static` is held the same way, by the nearest ancestor that is positioned or
contains fixed boxes, and then scrolls with its holder (`screenFixed` is false). **Its static position is its own
parent's layout's**: a stand-in (`Box.stand`), an absolute leaf of the box's size, is left in the parent's taffy node,
and the box takes its place on each axis with both insets `auto`.
`static` is the starting value.

### Passes beside the one layout

Each is empty, and costs a check, in a tree that asks for none of it.

| Pass | When | What it may do |
|---|---|---|
| `ColumnLayout`, `TableLayout`, `ShrinkToFit` | after a layout that measured | write widths and heights and lay out again, three passes at most; `ShrinkToFit` (`max-content-sizing`) unpins its widths before the first compute |
| `Scrollbars` | as a box is styled, and after a layout with the passes above | the engine's bars: write the gutter and overflow Taffy sees, and lay out again where an `auto` box started or stopped overflowing. Painted by `BoxPainter`, dragged from `Input` |
| `AnchorLayout.apply` | after a layout, with the passes above | work out `anchor()` and `anchor-size()` against the anchor's box, write the insets, margins and sizes that moved, and lay out again |
| `InlineLayout` | before the compute (boxes in lines), inside it (one anonymous leaf per run), and after each | form runs in `display: block` containers, and write every inline item's geometry, scrolled and clipped by the container |
| `AnchorLayout` | between layout and compose | move and hide a `position-area` box, and move an `anchor()` inset's box as far as its anchor moved since `apply`; never resize, so a scroll needs no layout |
| `Sticky` | while composing | offset a box inside its scroller |
| `ScrollTimelines` | in the style pass | read the last layout and the scroll now |

**An inline item is not the layout engine's child.** Its position is `InlineLayout`'s to write, and reading its node
back (`BoxTree.read`) puts it at the origin: whatever lays one out apart must put it back or place again. Its words are
drawn by the container, so an item's text paints nothing itself (`Box.isInline`).

**A `@position-try` rule takes only what `AnchorLayout` can apply** (`position-area`, margins). Anything that changes a
size would need a layout inside the placement.

### A filtered box keeps its picture

A `filter:` box that drew finished (nothing loading, standing in or live) and did not change since shows a kept picture
(`BoxPainter.keptFiltered`, `filters-kept` in a trace). Its key is `innerRevision`, the computed style and where it sits
within its pixels, so anything painting from state none of those see must paint dynamically
(`UIElement.paintsDynamically`). One that changed after resting a frame is painted straight into its
picture, so what changes slower than the frame rate, as a video does, is painted once; one changing every frame is
painted directly. `-Dcrystalgui.paint.keepFiltered=false` turns it off, to compare.

A childless box whose own drawing opens a layer, as a filtered SVG's does, is kept the same way
(`BoxReplay.layers`, set when its segment is refused for `PASS`).

### Text under a moving transform travels

**Moving text is sized and snapped where it rests, then moved whole** (`CgCanvas.glyphTravel`). A box is moving while
an animation plays on it or its transform changed in the last 150 ms (`Box.transformMoving`), whatever writes it.
`will-change: transform` boxes are left out: they are recorded at rest and moved as a picture.

So **round a place with `CgCanvas.snapX`/`snapY`, never from `canvas.transform`**: rounded where something is passing
through, it lands a pixel off. The gate is the harness's `cgui-text-motion`; run it after touching any of this, text
snapping or `text.glsl`'s bitmap sampling.

### A restyle lays out unless only `DRAWN_ONLY` moved

`BoxTree.refreshStyles` marks a restyled box for layout, unless the two styles differ only in `DRAWN_ONLY` (opacity, the
transforms, the colours): then it recomposes and nothing is laid out. **Reading one of those for a size or a place, here or in a
`Measurable`, takes it off that list.** `DrawnOnlyRestyleTest`.

### The engine writes nothing into the cascade

`BoxStyle` READS `ComputedStyle`. Where the old engine pushed geometry back at `IMPORTANT` origin — 117
sites of it — the new one either asks (`Measurable`) or writes a compositor OVERRIDE on the box
(`setTransform`, `setOpacity`, `setTransformOrigin`), which the box tree reads and which is withdrawn
with a `null`. An animation slot is the cascade's channel and must be ENDED; an override is not and must
not be mixed with one.
