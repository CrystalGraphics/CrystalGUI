# CrystalGUI Style & Render Pipeline

> Reference for the cascade and the paint path. CrystalGraphics owns the rendering; CrystalGUI records onto its
> canvas. Companions: `CGUI_WIDGETS.md` (widgets and their CSS surface), `CGUI_SERVER_AND_SERIALIZATION.md` (how
> styles travel).

## 1. The Cascade

`style/`. Every element owns one `ElementStyle`: `candidates`, every value set for each property, tagged with where it
came from.

**`StyleOrigin`** (low → high): `DEFAULT(0) < USER_AGENT(1) < STYLESHEET(2) < INLINE(3) < IMPORTANT(4) < ANIMATION(5)`.

- **`ANIMATION` outranks everything**, `IMPORTANT` included: an in-flight transition must win (CSS Cascade 4/5).
- **`USER_AGENT` sits below author sheets**: `StyleSheet.DEFAULT` loads there, so an author rule beats it at any
  specificity.

**`StyleSlot<T>`**: `record(property, origin, specificity, proximity, sourceOrder, value, unset)`, compared by origin,
then specificity, then scope proximity (closer wins), then source order. **An `unset` slot competes like any other, and
when it wins the property takes its inherited or initial value**: what a `var()` that comes to nothing makes.

### Match, inherit, resolve

`StyleEngine` restyles an element in three steps, parents before children (as inheritance has them, through shadow
roots and slots):

| Step | Makes | Depends on | Asked for by |
|---|---|---|---|
| **Match** | `Match`: the rules it matched, kept as written | selectors, and the rules of its theme and scheme | `markDirty`: a class, an id, a state, a sheet, joining the tree |
| **Inherit** | `StyleEnvironment`: its theme and its variables | its parent's environment, its own theme, its match and its inline variables | a parent whose environment moved |
| **Resolve** | `Resolved`: its slots, every `var()` and `em` filled in | its match, its environment and its font size | `markUnresolved`: a theme, an inline variable, a new parent to inherit from. `markFontRelative`: the font size, for an element using `em` |

- **A step only runs when what it depends on moved.** An element whose environment comes out equal keeps its old
  instance, and what inherits from it isn't visited.
- **A theme or a variable never matches again by itself.** An element matches again when it moves to a theme whose rules
  differ (`Match.isFor`).
- Elements no selector can tell apart share one `Match` in a round (`SharingKey`), and share what it resolves to.

### Variables

- **A definition belongs to the elements its rule matches, and is inherited.** Put a sheet's defaults on `:root`, never
  on `*`: `*` defines them again on every element, so nothing above can change them (`StyleGovernanceTest`).
- **A value is worked out where it's defined.** `--a: var(--b)` inherits as `--b`'s value there, and redefining `--b`
  lower down doesn't move it (`VariableResolver`).
- **Every name in a cycle has no value**, whatever its fallback. A name that only refers to one uses its own fallback.
- **A `var()` with no value and no fallback leaves its property unset.** Its declaration still wins, so no weaker rule
  takes over. A value the property can't read does the same.
- **Nearest first:** an inline variable, then a rule that matches the element, then its own theme, then what's above it.
  A rule's `!important` definition beats the inline one. At the top of the document, a theme beats the user-agent
  sheet's `:root` definitions, and any other rule there beats the theme.
- **A shorthand holding a `var()` expands after substitution**, each longhand sharing the expansion (`DeferredValue`).
- **An inline `var()` is kept as text and saved as written** (`InlineStyleCodec`). On a styled element it's resolved at
  once. On one that never was, such as on a server, it's unset.

```java
card.setVariable("--accent", "#9B6CFF");   // inherited by what's inside; no rule is matched
card.variable("--accent");                 // what it is here, after the next style pass
card.theme().isLight();                    // the theme it's in, not the player's
```

`StyleInspection` answers how a value was written, and where each variable it uses was set.

**Resolution** (`ElementStyle.resolveTouched`/`resolveOne`) has two phases:

1. Recompute each touched property's `realSlots` (winner **excluding** `ANIMATION`) and `computedSlots` (including
   it: what is displayed).
2. Diff old against new `realSlots` and notify listeners, or offer the change to the `AnimationEngine` first. Diffing
   `computedSlots` would compare a transition with itself and defeat retargeting.

A reverted property with no candidate left offers `p.initialValue`, not `null`, to the transition engine, so the
revert animates.

**Inheritance** is pulled: `getComputed` walks to the parent when there is no local candidate and the property
`isInheritable()`. An inherited change fires no listener on the child and starts no transition. Inheritable:
`color`, `font-size`, `font-family`, `line-height`, `caret-width`, `selection-color`, `text-shadow`, `text-offset`,
the stroke and fill colours.

`moveInlineAsDefault()` moves every `INLINE` candidate to `DEFAULT` at once: a widget writes its baseline styling
with ordinary calls, then calls this at the end of construction so any sheet overrides it.

## 2. Selectors & Stylesheets

`style/selector/`, `style/sheet/`

**Supported**: type (a mod's own as `mymod|gauge`), class, id, universal and pseudo-class selectors, `:is()`, `:where()`, `:not()`, `:has()`,
`:state()`, `:empty`, every position (`:first-child` to `:nth-last-of-type()`, and `of` in `:nth-child()` and
`:nth-last-child()`), all four combinators, selector lists, `!important`. Attribute selectors over a declared
`Attribute` (`[hidden]`, `[rarity=epic]`), CSS nesting with `&`, `@layer`, and `initial`/`inherit`/`unset`/`revert`/`all`. `@media`, `@container` and `@supports`.

- **Specificity is three counts, compared in order** (`Specificity`): ids, then classes and states, then types and
  pseudo-elements. No number of classes beats an id. `:where()` adds nothing; `:is()` and `:not()` add their most
  specific selector, whichever one matches.
- **A selector that can't be read is dropped from `:is()` and `:where()`**, and makes all of a `:not()` invalid.
- **The built-in states are `PseudoClasses`**, each read from a `Styleable` method that a control overrides:
  `:hover`, `:active`, `:focus`, `:focus-visible`, `:focus-within`, `:enabled`, `:disabled`, `:checked`, `:blank`,
  `:invalid`, `:valid`, `:read-write`, `:read-only`, `:placeholder-shown`, `:indeterminate`, `:open`, `:popover-open`,
  `:modal`, `:occluded` and `:root`. `:read-only` is every element that isn't `:read-write`, panels included, and
  `:valid` is only for elements that check what's entered (`checksInput()`), as in the HTML spec. `:required`,
  `:optional`, `:default`, `:user-valid`, `:user-invalid`, `:in-range` and `:out-of-range` are refused, each with why.
- **`:state(name)` is a state its own class, or the element that made it, sets** with `UIElement.setState(name, on)`. It
  is never saved or sent.
- **Positions count light-tree children in order**, hidden and frozen ones too. The engine's own resize handles don't
  count. A virtualised list has only the rows it is showing. What is at the top of a shadow tree are siblings.
- **`:empty` is no children and no text of its own.** A `UIText` or `Button` with words isn't empty, and a shadow tree
  doesn't count. A class that draws text calls `setHasText(...)`.
- **What a change re-matches** below an element, and among its siblings, comes from `InvalidationSets`, which looks
  inside brackets too. When children come, go or move, their parent is recorded (`SiblingChanges`), and its children
  are looked through once, as the next pass starts. Nothing is recorded if no rule reads siblings.

### `::part()` — reaching into a widget

A widget's structure lives in a shadow tree; `::part(name)` selects a real element inside one.

```css
checkbox::part(mark)          { background: #1E1E1E; }
checkbox:checked::part(mark)  { overlay: shape("checkmark"); }
::part(v-scroller)            { width: 6px; }        /* hostless: whoever exposes it */
```

- **A pseudo-class before `::part()` describes the host; after it, the part.** `dropdown::part(menu):open` asks
  whether the menu is open.
- **A `::part` rule is indexed under the host**, and a host's re-match re-matches its exposed parts.
- **A hostless `::part(x)` is legal**: whoever exposes it.

What `::part()` cannot express:

| Wanted | Why it cannot be written |
|---|---|
| `::part(a)::part(b)` | a part is a leaf |
| `dropdown::part(menu) menuitem` | nothing descends from a part |
| `colorselector .color-channel slider::part(thumb)` | a nested widget's part is in its own shadow tree |

A sheet on the composite's shadow root (below) answers these; `exportparts` does not exist. A `::part` rule
that matches nothing fails silently.

### Scopes — a sheet, or some of its rules, that only apply inside one subtree

`StyleEngine.addStylesheet(sheet, root)`: only nodes at or under `root` match, and `StyleSlot.proximity` ranks
between specificity and source order. **Many roots sharing sheets take a `ScopeGroup`**: every install re-matches
the window.

**`@scope (start) to (end) { ... }`** does the same from CSS, for its own rules. Each root is an element `start`
chooses; the scope stops at, and leaves out, anything `end` chooses. A selector in it is read from the root
(`> .title` is its child, `.title` anything inside), and the nearest root wins after specificity. With no `start`,
the root is what Java installed the sheet for. A bad `start` or `end` drops the whole block, with a warning.

```css
@scope (.card) to (.card-content) { .title { color: gold; } }
@scope (.card) { :scope { border-color: gold; } > .title { font-size: 12; } }
```

**`:scope`** is the root inside `@scope`; elsewhere it is what Java installed the sheet for (`:root` with none), the
element a `querySelector` starts from, and nothing in a sheet on a shadow root.

### Shadow trees — `:host`, `::slotted()`, and which tree wins

A sheet on a shadow root (`addStylesheet(sheet, host.shadowRoot())`, as a template's are) chooses only what is in that
tree. **`:host`** and **`:host(.open)`** choose its host, which is above the tree's top: `:host(.open) .menu` works,
and nothing else chooses the host. **`::slotted(.title)`** chooses what the host's children put in a slot,
`slot.wide::slotted(*)` only in that slot. Both take one compound.

**The tree is compared before specificity**, as in browsers: a rule from further out wins, so an app's `::part()`
beats the template's own rules however specific. **For `!important` it is the other way round.** What Java sets is in
the element's own tree, so a widget's `IMPORTANT` styles beat an app's `::part()` rules, `!important` or not.

```java
ScopeGroup cards = new ScopeGroup();
window.styles().addStylesheet(sheet, cards);
cards.add(card.attachShadow());   // before its content is attached
```

`StyleEngine.sheetsRevision()` moves on every install and removal.

**Pseudo-class names resolve through `PseudoClasses.lookup(String)`** (case-folded, `-` to `_`). A selector
with an unknown one is dropped with a warning; the rest of its list and of the sheet still apply.

### `:has()` — chosen by what is below or after it

```css
.board:has(.quest:checked)  { border-color: gold; }   /* a checked quest anywhere inside */
.row:has(> .error)          { background: #401010; }  /* a child with .error */
.title:has(+ .badge)        { margin-right: 4px; }    /* the next sibling is a .badge */
:host:has(.unread)          { outline: 1px solid; }   /* in the host's own shadow tree */
```

- **Each entry is read from the element asked about**, and can start with a space, `>`, `+` or `~`. It counts as its
  most specific entry, as `:is()` does. One bad entry drops the selector. **No `:has()` can be inside another**, and
  it can't follow `::part()` or be in `::slotted()`.
- **It searches only its own tree**, and only as far as its combinators reach: children only for `>`, the next sibling
  for `+`. `:host:has(...)` searches the host's shadow tree; `.card:has(...)` from outside, its light children.
- **A hundred nested containers cost one search**: one search of the outermost answers every container in it.
- **A change inside an argument restyles the containers above it**, and the siblings before them if an entry has `+`
  or `~`. A page with no `:has()` pays nothing for it.

### `:focus` vs `:focus-visible`

| | true when |
|---|---|
| `:focus` | the element holds focus |
| `:focus-visible` | focus arrived by keyboard or programmatically, not a pointer click, unless the element takes text input |

`Input` decides through `ui/input/FocusSource` (`KEYBOARD` / `POINTER` / `PROGRAMMATIC`) and
`UINode.consumesTextInput()`. The user-agent ring hangs off `:focus-visible`; a theme's opt-out uses `:focus`.

### Loading, ordering, shorthands, lengths

- `StyleSheet.parse(String)` for inline text; `StyleSheetRegistry.of("crystalgui:ore")` for
  `assets/{ns}/ui/styles/{path}.css`, cached so the same instance comes back (what makes `removeStylesheet` work). A
  missing file logs, yields an empty sheet, and is not cached, so it is retried after its resource pack loads.
- `StyleSheet.parse(text, name)` reads CSS through `CssSyntax` and `CssTokenizer` (CSS Syntax 3), and says where each
  problem is (`SourcePlace`). Rules are bucketed by id, class, type or universal, and an element asks only its own buckets.
- `DeclarationParser` reads one declaration. **One naming a `var()` stays a `DeferredValue`** until an element's
  environment is known (§1, *Variables*).
- **Sheet order is registration order** (`SHEET_ORDER_STRIDE`): a re-added sheet goes to the top.
- **Shorthands expand at parse time** (`Shorthands`): `margin`, `padding`, `border-width`, `border-style`,
  `border-color`, `margin-inline`/`-block`, `padding-inline`/`-block`, `border`, `border-<side>`, `border-radius`,
  `border-<corner>-radius`, `outline`, `outline-offset`, `background`, `overflow`, `flex`, `transform-origin`,
  `text-offset`. A shorthand sets every longhand it names, omitted parts at their initial value, and a
  later longhand in the same rule outranks it (`DECLARATION_ORDER_MULTIPLIER`). `transition: margin` animates all
  four edges.
- A longhand CSS lacks (`text-offset-x`, `transform-origin-y`, `border-top-left-radius-x`, `outline-offset-top`) is
  `setAuthoredThrough(name)`: only the shorthand may be written.
- **Lengths carry a unit** (`px`, `%`, `em`); only `0` is bare. `gap: 6` is dropped with a warning
  (`ShippedSheetsParseTest`).

## 2b. Functions, mixins, navigation and the rest of the web's at-rules

Where each lives, and what is easy to get wrong. Every one answers to the web's own tests where there are any:
`MixinsWptTest` (185 of 237 of `css-mixins`' template cases, a floor) and `NavigationWptTest` (17 of 17 of `css-navigation`'s
parsing cases) read `research_repos/wpt-css` and skip when it is absent.

- **`@function` (`style/variable/CustomFunction`)**: a body is a block of declarations, not a program. The last
  declaration of each name wins wherever it is written, and a local is worked out when something asks for it, so one may
  be used before it is written (`CustomFunction.Frame`). A name the body does not set is the caller's, up the call stack
  and then the element. `inherit(--x)` asks one frame out. A parameter's type (`<length>`, `type(<length> | auto)`) makes
  the argument its computed value (`TypedValue.compute`: `calc()` folded, `1turn` to `360deg`, `1000ms` to `1s`), and an
  argument that is of another type, or comes to nothing, takes the default. A function in its own cycle, through an
  argument, a default or a local nobody reads, is invalid, and so is a call with too few arguments and no default.
  `@media`, `@supports` and `@container` blocks hold inside a body (`When`); the container is the nearest ancestor of the
  element being styled.
- **`attr(name type(syntax), fallback)`** reads `Styleable.attributeText` of the element being styled. Every attribute any
  text has read is in `Conditions.attributesRead()`, and an element's input key (`InputCache`) includes their values, so
  a change to one re-resolves what read it. A text that names a function is read again when a function is declared or
  dropped (`CustomFunctions.version()`), since the names a call has are its body's.
- **`@mixin` and `@apply`** are expanded by `sheet/syntax/Mixins` before any rule is matched, so nothing after parsing sees
  one.
- **`@location` and `@navigation`**: `Locations` keeps each sheet's names; `@location --offers { pattern:
  url-pattern("/offers/:index") }` (or `pathname:`) names a path pattern. `NavigationQuery` answers `at`, `from`, `to`,
  `between`, `history`, `phase` and `preview` against a `NavigationState` the `Navigator` publishes
  (`Navigator.preview(true)` for a preview). A rule inside one is matched as any rule is, and re-matched when the state
  moves.
- **`@container scroll-state(...)`** (`StyleEngine.scrollStateHolds`) asks `scrollable`, `scrolled`, `stuck` and `snapped`
  of the nearest ancestor with `container-type: scroll-state` (`ContainerType`), and remembers each container's answers
  (`scrollContainers`) so a rule is matched again when they move.
- **`content-visibility: hidden`** removes the contents' boxes (`BoxTree`), so nothing below lays out, paints or is hit
  while the element keeps its own box. **`auto`** does the same to what is far from its scroller's view, unstyled too
  (`ContentVisibility`): asked after each layout, and what comes into view is styled and laid out in the same frame.
- **`contain: size`** and `inline-size` size a box as if it were empty (`TaffyStyle.containedWidth`), and on a page's
  elements `container-type` does. **`contain: style`**, `content-visibility` and the root of a page inside an app count
  their counters alone, so `CounterWalk` walks only those something changed in.
- **`max-content-sizing: shrink-to-fit`** (Chromium's block and flex property, not a lanes one) shrinks a `fit-content` or
  `max-content` wide box to its widest wrapped line, trailing space left out: `ui/box/ShrinkToFit`, a pass beside the
  layout (`ui/box/CLAUDE.md`).
- **`font-display`** (`FontFamilyCache`): `optional` 100 ms and `fallback` 3 s keep the fallback for good once the period
  ends; `block` draws the text invisible, its room kept, for 3 s (`ElementFont.hidesText`), then the fallback, then swaps;
  `auto` swaps at once, deliberately not as `block`. Periods end with a frame's `generation()`, with no timer, and
  `FontFamilyCache.useClock` and `holdWebFonts` are the test seams.
- **`accent-color`** is read and kept (`WebCompat`): the form controls take their checked and fill colours from their own
  rules, which a theme already sets.

---

## 3. Transitions

`style/transition/`. `transition: <prop|all> <duration>[ms|s] [<delay>] [<timing-function>]`, comma-separated;
`TransitionSpec.parse` splits on top-level commas only.

`AnimationEngine.transition(element, property, from, to)` gets first refusal on every eligible cascade change. A
transition is an `Animation` like any other, its effect two keyframes, from and to, as Blink's `CSSTransition`: it
shadows the value with an `ANIMATION` slot at once, is sampled with the element's animations (below them) in
`StyleEngine.calculateStyle`, and is cleared when done.

- **Interrupt and retarget**: a new target starts from where the transition currently is.
- **Null guard**: `transition` declines, and cancels a stale transition, when an endpoint is `null`.
- **An element's first style applies at once** (CSS's before-change style): nothing transitions until the cascade
  has styled the element once (`ElementStyle.cascaded`). After that a property transitions even from its initial
  value, as a `:hover` rule that is the first to set `backdrop-filter` does.
- **`@starting-style` is the one exception.** Its rules are read with the `media` line `CssSyntax.STARTING`, which holds
  only while `StyleEngine.start` matches an element that is new or leaving `display: none`. That match is applied with
  `ElementStyle.starting` set, so nothing transitions to it, and the ordinary rules then transition from it.

## 4. Frame Lifecycle

The frame is `UIDocument.frame(delta, w, h)`: jobs, input begin, animation, style, layout, settle, input end
(`AGENTS.md` § *Frame lifecycle*). Style runs before layout so a style change to a layout property reaches Taffy the
same frame; matching runs only inside `calculateStyle`. `update(w, h)` runs style then layout with no paint, for
headless tests; `layout(w, h)` is the box tree alone.

## 5. Images & Compositing Channels

`render/image/`, `ui/box/BoxPainter.java`. `background`, `overlay`, `mask` and `outline-image-source` hold a **`CgUiImage`**:
CSS's `<image>`, immutable and equal by value: a colour, a gradient, a grid, a picture (`image`/`sprite`), a sheet
entry (`asset`), an icon, a mark (`shape`), a painter (`paint(name)`), a cross-fade, or a stack. **`CgUiImagePainter`
is the one place an image becomes canvas draws** (`render/CLAUDE.md` § *Images*).

### A declaration can hold several images

A value is a comma-separated list of layers, as CSS writes a background:

```css
background: grid(16, #6EDCD024), shape("checkmark"), linear-gradient(to bottom, #3574F0FF, #2E436EFF);
```

- **The first layer is the top one.** The split is paren-aware; one unreadable layer fails the whole declaration.
- **Every layer is clipped to the element's corners, and the border is drawn once over them.** `background-size` and
  `background-position` take a list too, a value for each layer.
- Copy Attributes (`ImageParts`) offers one part per layer, filed under its kind.

**Two compositing channels, kept separate:**

| Channel | Set via | Meaning |
|---|---|---|
| **Tint** | `background-tint`, `overlay-tint`, or `color` for a mark or a `currentColor` icon | multiplies the image's own colours |
| **Layer opacity** | `canvas.save().opacity(a)` or `canvas.layer(...).opacity(a)` | the whole draw's compositing weight |

A cross-fade draws each side under its own opacity, never by scaling the tint's alpha.

**`background` is CSS's shorthand** over `background-image` (`ImageProperty`), `background-color` (initially
transparent, painted **under** the image) and `background-tint` (ours, initially white, multiplying the image's
colours; Ore's pressed buttons are their sprite under `background-tint: #DDDDDD`). `color` is inheritable, and is
what `currentcolor` resolves to.

### Pictures from files, the web and servers

`url()` takes a resource id, a path relative to the sheet's file, a `data:` URL or an `https:` address, and draws a
still picture or an animation (GIF, APNG, WebP), decoded for the size it is drawn at.

```css
.banner { width: 192px; height: 64px; background-image: url("https://example.com/banner.webp"); }
.party  { width: 32px;  height: 32px; background-image: url("images/party.gif"); }
```

- **A web picture draws nothing until it lands, and nothing if it fails**, so give it a size. A widget that wants a
  spinner or a broken mark asks `CgUiImagePainter.loadState(image)`.
- The same addresses work in `border-image`, `mask`, `cursor`, `image-set()`, `@import` and `@font-face`'s `src`.
- **A server's sheets fetch through that server**, and can name no local file (`style/CLAUDE.md` § *Stylesheets*).
- The cache, the limits and the player's settings are CrystalGraphics' (`docs/STORAGE.md` § *The web*).

**`border-image` follows `border-radius`**, where CSS leaves it square: it is laid square and then bent round the
curves (`CgFilter.bend`), so a ring stays whole on a pill and corner art bends with it. The outer curve is the element's
radius (grown by `border-image-outset`), the inner one the radius less the border image's width, and `fill` follows
both. A `material()` source is drawn on the square, so its box is the square one.


A `sprite(...)` with a non-zero border is a 9-slice. Regions stretch by default; CSS `border-image-repeat`'s modes are
a trailing keyword (one value, or two per axis). Corners never tile.

| mode | behaviour |
|---|---|
| `stretch` | one copy across the span (default) |
| `repeat` | whole tiles at natural size; the last is clipped |
| `round` | tile size adjusted so a whole number fits |
| `space` | whole tiles, the leftover split into gaps |

```css
background: sprite("tex.png", "0 0 16 16", "4 4 4 4", "round");        /* both axes */
background: sprite("tex.png", "0 0 16 16", "4 4 4 4", "repeat space"); /* x, then y */
```

- Trailing arguments are type-sniffed and order-independent (the `"refW refH"` size reference and the keyword).
- Sprite-pack JSON adds Unity's `fillCenter` (default `true`) and `borderScale` (Pixels Per Unit Multiplier, default
  `1`).
- One renderer: the picture's `CgBrush` carries a `CgNineSlice` and a `CgTiling`, laid out per pixel by the canvas,
  with or without `border-radius`. `space` with no room for a tile falls back to `stretch`.
- **Textures resolve lazily**, nearest-sampled, the first time a value draws: style values are computed with no GPU.

### The three image layers

All `ImageProperty`, none costing a layout node:

| Layer | Painted | Geometry longhands |
|---|---|---|
| `background` | before children | none (§9) |
| `overlay` | after children | `overlay-origin`, `overlay-size`, `overlay-position`, `overlay-tint` |
| `outline` | last | `outline-offset`, `outline-width`, `outline-color`, `outline-image-*` |

- **`overlay-origin`** (`border-box`\|`padding-box`\|`content-box`): CSS `background-origin`.
- **`overlay-size`** (`fill`\|`contain`\|`cover`\|`none`): CSS `object-fit`. Needs the natural size
  (`CgUiImagePainter.intrinsicWidth/Height`, `-1` for none); every mode degrades to `fill` without one.
- **`overlay-position`** (nine keywords, default `center`): CSS `object-position`.
- **`overlay-tint`**: multiplies an icon's or picture's own colours; transitions as a colour, with no re-raster.

  ```css
  .taskbar-start::part(pre-icon)       { transition: overlay-tint 140ms ease-out; }
  .taskbar-start:hover::part(pre-icon) { overlay-tint: #D4E2FF; }
  ```
- **`outline`**: a ring above everything at the border box grown by `outline-offset`, without touching layout (unlike
  `border-width`). `outline-offset` takes 1–4 values, clockwise from the top: a 9-slice ring's transparent padding
  need not be symmetric (`tab:checked:focus-visible { outline-offset: -2px 0 0 0; }`). Two forms, the image winning:
  1. **Image**: `outline-image: asset("crystalgui:ore", "focus-ring")` (below). Its area grows by `outline-width`
     only where one is set.
  2. **Stroke**: `outline: 2px solid #4488ff`: a canvas box with a transparent fill and a border, following
     `border-radius`. The fill is the outline's rgb at zero alpha, or the inner edge fringes dark.

  `outline` is CSS's shorthand, a style, a width and a colour in any order. It resets what it leaves out, every
  `outline-image-*` longhand included, and never `outline-offset`. **The style's initial is `none`**, so a width or a
  colour alone draws nothing, and the width's is 3px. Radii resolve against the
  element's own box, then grow or shrink with the ring, so an element's radius shapes its focus ring even with no
  background.
- **`outline-image`** (ours): `<source> || <slice> [/ <width>]? || <repeat>`, `border-image`'s shape and painter,
  with no outset. The shorthand resets its four longhands and nothing else of the outline.
  - The **area** is the box moved out by `outline-offset`, then grown by `outline-width` on every side: the ring a
    stroke of that width fills. `outline-width` counts whatever `outline-style` says.
  - **`outline-image-slice: none`**, the initial: the image stretches whole over the area, clipped to its corners.
    `outline: <image>` leaves the width at 0, so the area is the offset edge.
  - **Sliced**: `outline-image-width` goes inwards from the area's edge, a number being that many times
    `outline-width` (so it draws nothing at width 0), a percentage of the area. The ring is bent round the corners as
    `border-image` is, and the stroke is drawn instead where the source cannot be read or a fade's side is `none`.
  - Under `clip-path` it goes round what shows, as the stroke does. `transition: outline` fades the source, each side
    sliced on its own; slice, width and repeat switch at once.

The fit maths is `CgUiImagePainter.fit(...)`.

## 6. `background:` Grammar Reference

Every form is an explicit function; an unrecognised value parses to `null`. `CssParsingUtil.splitTopLevelCommas`
backs every multi-argument form.

| Form | Produces | Notes |
|---|---|---|
| `#RRGGBB` / `#RGB` / `#RRGGBBAA` / `rgb(...)` / `rgba(...)` | `CgUiImage.Color` | 8-digit hex is `#RRGGBBAA`, alpha last; the engine's int is `0xAARRGGBB` |
| `image("path")` | `CgUiImage.Picture`, unsliced | optional trailing args, any order: `"x y w h"` crop, `"refW refH"` size reference, a colour (tint) |
| `sprite("path", "sx sy sw sh", "bl bt br bb")` | `CgUiImage.Picture`, 9-slice | optional `"refW refH"` |
| `asset("ns:path", "element")` | `CgUiImage.Sheet` | a named 9-slice element of `assets/{ns}/ui/sprites/{path}.json`, drawn by CrystalGraphics' `CgSpriteSheet` brush, nearest-sampled. A missing sheet or element is logged and draws nothing. F3+T re-reads |
| `linear-gradient(direction?, stop, …)` | `CgUiImage.Gradient` | an `<angle>`, `to <side>` or `to <corner>`; stops with optional `%` or `px`, missing ones spread evenly; one colour, hints and `in <space>`, written out as extra stops once (`Gradient.ramp`). Premultiplied, dithered, clipped to the corners, under the border. `repeating-` too |
| `radial-gradient(shape? size? (at position)?, stop, …)` | `CgUiImage.Gradient` | `circle` or `ellipse` (default); an extent keyword (default `farthest-corner`) or one or two lengths (a circle's radius is never `%`); a position, centred by default |
| `icon("ns:name", #tint?, monochrome?)` | `CgUiImage.Icon` | light or dark drawing chosen as it draws; untinted, it follows `color` |
| `shape("checkmark")` | `CgUiImage.Mark` | one of `CgUiMark`'s sixteen marks, in `color` |
| `grid(cell, #colour, width?)` | `CgUiImage.Grid` | lines every `cell` px (`cell` or `cellX cellY`) |
| `paint(ns:name)` | `CgUiImage.Painted` | a painter registered with `CgUiPainter.register` (the CSS Paint API's spelling) |
| `cross-fade(a p%, b)` | `CgUiImage.CrossFade` | what a transition between unlike images writes |
| `material(ns:id)` | `CgUiImage.Material` | a `#domain ui` material, its id without the `materials/` folder: `Primitive Element` behind a box, its UVs 0 to 1 and the tint its colour; `Primitive Effect` on text. Loaded at its first draw, the element painting again once it has; one that fails is logged once and draws nothing. The border is drawn over it, unshaded. `mask` refuses it |

**Glass is `backdrop-filter`**: `backdrop-filter: blur(8px) saturate(1.2) tint(#1C1D21CC)` is a `CgBackdropFilter`
painted **under** the element's background (`NONE` when unset; `blur()` and `saturate()` are CSS's, the other twelve
functions ours, `BackdropFilterValue`). **An opaque `background` hides it completely**: clear the background or make it
translucent.

**In an application, only the page that fills its window sees the game.** An application is drawn into a picture its
window shows, so a filter in it has only that picture behind it. The filter of the page on top (a `Navigator`'s, else the
window's content) goes on the window instead, in place of the window's own glass (`ClientRoot.glass`,
`WindowFrame.PAGE_GLASS_STATE`); the title bar keeps its look. **Any other element's filter changes what the application
has drawn behind it.** Where that is nothing, the element is see-through in a window (`Surface.Owner.seeThrough`), so
the window's background or its page's glass shows, unfiltered; in a popup, and in a window's own preview, it is its
flat `fallback`.

Rounding and the border apply to whatever `background:` resolves to (§7); there is no rounded-rectangle background
function.

**Where a background goes** is CSS's: `background-size` (`auto`, `contain`, `cover`, `100% 100%`),
`background-position`, `-repeat`, `-origin` (`padding-box`, the initial), `-clip` (`border-box`) and `-attachment`,
one value per layer (`LayerList`, `em` included); the `background` shorthand resets them. **`background-clip: text` on a
`UIText`** leaves the box unpainted (`BoxPainter`) and puts the background under the glyphs' fill (`CssEffects.fills`). Under `auto` a picture that isn't sliced keeps its own size and tiles;
a gradient, a sprite, a sheet's sprite, an icon and anything generated have none and fill the area. A background that is
one tile exactly over the border box is one primitive with the border (`BoxPainter.coversBox`); any other is the
colour, the tiles inside the clip, then the border. `mask-size`, `-position` and `-repeat` work the same way.

## 7. Universal Border-Radius/Border-Width/Border-Color Layer

CrystalGraphics' `shaders/lib/sdf.glsl` and `shaders/ui/primitives/Element.primitive`; `ui/box/BoxPainter.java`,
`render/image/`, `style/property/visual/border/`.

A side draws only with a `border-style`, whose initial is `none`, and is 3px wide where it has one and no width.
`border-radius`/`border-width`/`border-color` apply to whatever `background:` produces. `BoxPainter` resolves the
corners (kept on the `Box` while they hold) and the four borders and hands both to `CgUiImagePainter`: a fill,
gradient, grid or picture is one canvas box with corners and border; an icon, mark or painter draws and the border
goes over it; a stack draws each layer clipped to the corners, then the border once.

**An absent background is not a colour**: a border with no background draws alone, its middle transparent in the
border's rgb; an element with neither paints nothing.

### Theme anti-bleed

The user-agent sheet paints flat colours so a themeless UI works; anything it sets and a theme does not override stays
under the theme's art. Ore neutralises it per property, in the rule that gives the element its sprite: `border-radius: 0`
beside each one.

- **`border-width` is not just paint**: it feeds Taffy and moves the element onto the rounded-rect path, where the
  border replaces a sprite's outer pixels and drops its tint.
- **Reset element-specific, never `*`**, which also squashes values a consumer set.
- **Generic helper classes are not the theme's** (`.label` is exempt).
- **What should keep its built-in look says `all: revert`**, in a later layer than the type's rule, or `button:hover`
  outranks the class. It takes the theme's colours and states with it, which copying a few values back does not.

**Rounding is applied per widget, never on `*`**: a `*` radius puts every clipping element on the mask path (§8) for
corners nobody sees. Ore resets it only on the widgets it has sprites for.

`border-radius` is elliptical per corner: `border-radius: <h-list> [ / <v-list> ]`, expanded at parse time into eight
longhands (`BorderRadiusProperties`, `BorderRadiusShorthand`); one corner is `border-top-left-radius: h [v]`.
Percentages resolve against the element's own width (rx) and height (ry) at paint and hit-test time. The per-edge
`border-width-*` longhands come from Taffy's resolved `border()`, so paint never disagrees with layout, and each side
draws its own width and colour.

**What the element record cannot hold is drawn as paths.** Solid sides are the record's one instance; any other
`border-style` or `outline-style` is stroked or filled by `ui/box/BorderLines`, and a
`corner-shape` other than `round` and `bevel` draws the background, border and shadows as outlines
(`ui/box/CornerShapes`), as a `bevel` does with a dashed border or a border image. Any other `bevel` is the box's own
corners, cut (`CgCornerRadii.cut`), and costs what a round one does: a path is rasterised in a pass of its own every
time it is drawn. An outlined box's background fills its outline when it is one flat colour, and is not drawn when it has none. A picture
or a gradient is clipped to the outline, which is a layer: passes of its own, painted again every frame.
`border-shape` replaces the box's outline with one or two `clip-path` shapes.

`sdf.glsl` has three `sdf_rounded_box` overloads: uniform radius, per-corner circular (`vec4 radii`), per-corner
elliptical (`vec4 radiiX, vec4 radiiY`), all TL/TR/BR/BL, in Y-down local space. The elliptical one is approximate
(exact when rx == ry). `UINode`'s hit test (`isMouseOverElement`) uses the same technique on the same values.
`sdf_coverage` turns a distance into an antialiased mask through `fwidth`.

> **`sdf_coverage` is guarded out of the vertex and compute stages**, since the compiler hoists the primitive's
> declarations into both: `fwidth` in a vertex shader compiles on NVIDIA and fails on AMD.
> `ShippedShaderStagePurityTest` keeps it so
> (`CrystalGraphics/docs/SHADERS.md` § *Stage defines*).

The element shader fills with `_FillColor` or `_MainTex` (`WITH_TEXTURE_FILL`) and strokes `_BorderColor`
(`WITH_BORDER`) along the outer edge, both masked by one distance field.

**A painter with a shader of its own draws `ctx.quad(material)`** after setting its properties: the quad takes the
values as it is submitted (`CGUI_INVARIANTS.md`).

**Transitions, not morphing**: each radius longhand, border width and border colour animates as an ordinary property.
`background` interpolates through `CgUiImage.interpolate`: two colours mix, two gradients of one shape slide, anything
else cross-fades.

## 8. Visual Layers (Opacity, Filters and Masking)

`opacity < 1` over children that can overlap, a `filter`, and a `mask` paint into a **group layer**: the canvas's
`layer(x, y, w, h)` (CrystalGraphics `api.canvas`, `CrystalGraphics/docs/UI.md`), opened by `BoxPainter`. An ordinary
element skips it, as does a rounded `overflow: hidden`, which is a clip.

```java
try (CgCanvasLayer layer = canvas.layer(box.inkX0(), box.inkY0(), inkW, inkH)) {
    layer.opacity(0.6f);                 // the subtree composited as one picture
    paintChildren(...);
}
```

- **A layer is the size of what goes in it**: the subtree's ink bounds, cut to the clip and grown by a filter's
  reach; a transient texture for the frame.
- **Ink bounds** are Blink's visual overflow: `Box.inkX0..inkY1`, composed in `BoxTree` from each border box grown by
  its outline, by `UIElement.inkOverflow()`, and by its children, truncated where `overflow` clips. **A widget that
  paints outside its box without declaring it is clipped inside a layer.**
- **`filter` draws the box and all it holds as one picture** (`BoxPainter.paintFiltered`), then filters that. Its
  `clip-path` and `opacity` apply to the result, and its own `overflow` before it. Its value is a `FilterList` in CSS
  pixels, and `Box.filter` is the `CgFilter` it draws as. The layer takes it under the box's own transform, so shadows
  turn with the box.
  - **A box's own glass is under its filter, not in it**: with `opacity` as well, an outer layer fades both. Blink's
    Effect node holds the glass and the opacity, and its Filter node is inside.
  - **Glass inside a filtered box sees only what that box holds** (Filter Effects 2's backdrop root), so it does not
    count towards `Box.hasBackdrop`, and the window around it can keep its surface.
  - **Ink has two sizes**: `Box.inkX0..` reaches as far as the filter draws, for culling, surfaces and damage. The
    layer is given `sourceX0..`, the ink before the filter, and adds the filter's reach itself.
- **Two layers are never opened**: a rounded clip over a childless box (`masks-elided`), and an `opacity` over a box
  painting at most one primitive, folded into the draw (`layers-elided`, Skia's rule; refused for a node that
  overrides a paint hook, and for a filtered or masked box).
- **A layer lives one frame; what is kept is a surface**: a box the compositor moves (a window, a pointer follower, a
  compositor animation) keeps a `CgKeptLayer`, repainted only where something changed (`render/CLAUDE.md`). A layer
  inside a surface places its composite every walk (`Box.layerPlacement`). `UIElement.repaint()` is the door for a
  picture that changes without a box moving.
- **`clip-path` clips the box itself** (`BoxPainter.clipPath`), before anything of the box paints: `inset()`, `rect()`,
  `xywh()`, `circle()`, `ellipse()`, `polygon()`, `path()` and `shape()`, in the border box or a named geometry box.
  An empty shape draws nothing, and shapes of one kind ease (`ClipPathProperty`): a flyout slides out of an edge as
  `translate(0, 50%)` with `inset(0 0 50% 0)`, both easing to zero. **What is cut away is not hit either**
  (`Box.hitTest`).
- **A rounded `overflow: hidden` is a clip, not a layer**: children clipped to the padding box with the inner
  corners, whatever the background (alpha masking is `mask`'s job). The canvas's `clip(x, y, w, h, radii)`, exact
  under any transform; clips nest to `CgClipTree.MAX_DEPTH` (4), then a path mask.
- **A subtree wholly outside the clip is not walked** (`CgCanvas.outsideClip`, Blink's cull rect).
  `-Dcrystalgui.paint.cull=false` paints everything.
- **`mask`** covers the whole element, as in CSS (`BoxPainter.paintMasked`): glass, shadows, background, border,
  children, overlay and outline, after its `filter` and before its `opacity`, with or without `overflow`. The image is
  laid on `mask-origin` by `mask-size` and `mask-position` and repeated by `mask-repeat` within `mask-clip`; what no
  copy covers is hidden. `mask-border` slices one picture over the edges.
  - Its alpha is what is kept: a clear colour hides everything; `none`, and a single picture, icon, sheet entry or
    material that cannot be read, mask nothing. One still loading hides.
  - A colour is the layer's opacity; a gradient and a stretched picture or sheet entry are its mask paint. Anything else
    (an `.svg` or `icon()`, a list, `shape()`, `grid()`, `paint()`, `material()`, `cross-fade()`, a sliced or tiled
    picture) is drawn into a second layer composited `CgBlendMode.MASK`.
  - **A list composites by `mask-composite`** (`add`, `subtract`, `intersect`, `exclude`), from the bottom layer up,
    the first being on top; a shorter operator list repeats, and the bottom layer's operator does nothing. In a list,
    `none` and a layer that cannot be read are transparent. Each operator but `add` costs a layer of its own.
  - `mask` is the shorthand over `mask-image` and `mask-composite`:
    `mask: url(hole.png) exclude, linear-gradient(#fff, #fff)` cuts the hole out of the whole.
  - A picture in a mask is smooth under `image-rendering: auto`, enlarged too; `pixelated` and `crisp-edges` hold.
  - Hit testing is not masked.
- **Order**: background → children → overlay → outline, all inside the layer when there is one, so the outline fades
  with the box.

### `box-shadow`

CSS Backgrounds 3's: a list, the first on top, of `inset? && <x> <y> <blur>? <spread>? && <color>?`.

```css
.panel   { box-shadow: 0 12px 36px #0000001F; }
.ring    { box-shadow: 0 0 0 2px gold; }                          /* a spread with no blur */
.well    { box-shadow: inset 0 1px 3px #0008; }
.card    { box-shadow: 0 1px 2px #0004, 0 8px 24px #0003; transition: box-shadow 0.2s; }
```

- **Not a layer**: `BoxPainter` draws the outer shadows before the background and the inset ones after it, as canvas
  boxes (`CgCanvasBox.shadows`), which clips them. `filter: drop-shadow()` is the other: it draws the element into a
  layer and casts from every pixel painted, with no `inset`; its third length is a sigma, and a fourth, ours, grows
  the layer's alpha before the blur (`CgGpuOps.dilate`).
- **Takes no space and is not hit.** The box's ink grows by an outer shadow's offset, spread and 1.5 blur radii, so a
  layer or kept surface round it holds it; an ancestor's `overflow` clips it.
- **A box with one never folds its opacity into its draws**: a faded panel and its shadow composite as one picture.
- Not inherited, initially `none`; omitted colour is `currentcolor`; transitions interpolate the list.

## 8b. `transform` / `transform-origin`

A paint-time affine over an element and its subtree, on top of layout. **Taffy never sees it**, so a transform
reflows nothing: the right tool for a zoomable canvas.

```css
transform: translate(10px, 5px) scale(2) rotate(45deg);
transform-origin: left top;              /* default: 50% 50% */
transition: transform 160ms ease;        /* interpolatable */
```

- Functions: `translate`/`translateX`/`translateY` (lengths or percentages of the element's own box),
  `scale`/`scaleX`/`scaleY`, `rotate`, `skew`/`skewX`/`skewY`, `matrix()`, the 3D forms and `perspective()`, `none`;
  `translate`, `rotate`, `scale` and `offset-path` compose before it.
- **A box seen in perspective is drawn flat into a picture and projected**, and hit through its plane's inverse
  (`Transform2D.flat`). The picture is kept while nothing inside it changes (`CgCanvas.kept` with a placement), so
  turning a plane draws none of it again; one that changes every frame is drawn into `CgCanvas.projectedLayer`. Angles take `deg`/`rad`/`turn`/`grad`; a
  unitless non-zero angle is rejected.
- **The value is an ordered function list** (`Transform`, `List<Op>`): `translate(10px) scale(2)` and
  `scale(2) translate(10px)` differ. `applyTo` walks it in order.
- **`transform-origin`** is a 1–2 value shorthand over `transform-origin-x`/`-y`; keywords resolve to percentages,
  and `top left` is accepted.
- **Hit testing follows**: `Box.localToWorld` and paint use the same `Transform.applyTo`, and the matrices come from
  layout, so a click is right before any paint (`HitTestBeforePaintTest`).
- Not inheritable; it reaches descendants through the matrix chain.
- From Java: `element.setTransform(Transform…)` (INLINE) or `style(s -> s.general(g -> g.transformOrigin(x, y)))`.

## 8b′. Zoom — Blink's model

Zoom is a **layout** input, as in Blink, never a paint-time scale over the document. Each element has an *effective
zoom*: its parent's times its own `zoom` property. The root's is the document's `layoutZoom`, the device part times
the page part (Blink's `LayoutZoomFactor`).

```java
document.styles().setZoom(device, page);        // UiScale.apply: device = screen x desktop scale, page = the app's
float z = element.computedStyle().effectiveZoom();
```

- **Lengths are multiplied at resolution** (`ZoomedLengths`, Blink's `css_length_resolver.cc`): Taffy lays out in
  device pixels, so text, borders and padding are laid out at their final size and nothing is resampled. `calc()`
  zooms its lengths, never its percentages. Border and outline widths snap: a non-zero width under one device pixel
  becomes one, otherwise it is floored (`ZoomedLengths.lineWidth`, Blink's `ClampLineWidth`).
- **`Box` answers CSS pixels** (`x()`, `width()`, `clientWidth()`, `scrollTop()`…), divided by `Box.zoom()`, as an
  element's `offsetWidth` does; its fields and the painter are device pixels. `localToWorld` scales by the box's zoom
  over its host's, so a box's local space is its CSS pixels and world space is device pixels. A `Measurable` is
  asked, and answers, in CSS pixels.
- **The document's chrome keeps the device scale**: an element whose `followsPageZoom()` is false (`Scroller`, the
  scroll corner, the zoom bubble) takes `deviceScale` as its base, as Blink sizes a scrollbar in DIPs.
- **A host frames in device pixels**: `CgUiViewport` and `ClientRoot.setClientSize` pass the
  surface's device size; the document lays out `device / layoutZoom` CSS pixels across.
- **Steps and limits** are Chromium's (`UiScale.ZOOM_STEPS`, 25–500 %). The window caps the device part only; a page
  zoomed past its window scrolls in the client's viewport (`ClientRoot`, the initial containing block).
- **The viewport paints its content's background**, CSS Backgrounds 3 §2.11.2's canvas: colour and image fill the
  whole window, and the content leaves them out (`UIElement.backgroundFrom`), so scrolling never shows a gap.
- **A spill is reported, not scrolled silently**: content that fits its window while something inside reaches past it
  makes the window scroll, which is a region that should have scrolled on its own. `ClientRoot` names it once in the
  log and `AppWindow.overflowing()` answers it; the Game Gallery's `checks.apps-fit` opens every installed
  application at 150 % and 200 % and fails on one.
- **Ctrl + wheel** is a keymap default (`ZoomCommands`); an element binding the strokes itself (a `TextEditor`'s
  font zoom) wins under the pointer.
- **Glyphs at a new size**: a miss is rasterised inline, on whichever thread records, within 2 ms a frame; past
  that it goes to the workers. A picture on show is complete: a document's frame and a kept layer each hold their last
  picture while a new one has a glyph missing, 3 frames at most (CrystalGraphics' `CgPictureHold`) — Chromium's
  pending tree. A lower tier's stand-in is whole, so it shows, and paints again until the real glyph arrives.

## 8c. `line-height: normal`, and why the caret ignores it

`line-height` takes `normal | <number>`, default `normal`: the font's `ascender + descender + lineGap`
(`CgFontFamily.getLayoutMetrics()`).

- `normal` is carried as **`Float.NaN`**, so the property stays a `Float` with a codec; the interpolator snaps into and
  out of it.
- **It becomes pixels only in `TextField.paintDecoration`**: resolving it in the cascade would need fonts on a
  dedicated server.
- **The caret and selection band are `ascender + descender` tall**, without `lineGap`: `TextField` is single-line,
  so the gap would only overhang. `line-height` places the line box vertically.
- **The selection paints only while focused**; blur keeps the range, as browsers do.

## 8c′. Fonts — `font-family`, weights, slants and `@font-face`

A `font-family` entry is a family a sheet declares with `@font-face`, an installed family, or a generic one, never a
file: a path is skipped with a warning. The first that loads draws; the rest supply what it lacks. A file comes in
through `@font-face`, whose `url()` is read like any other (`mymod:ui/fonts/Title.ttf` is
`assets/mymod/ui/fonts/Title.ttf`, a relative one beside the sheet).

```css
@font-face { font-family: "Quest Serif"; src: url("mymod:ui/fonts/QuestSerif-Regular.ttf"); }
@font-face { font-family: "Quest Serif"; src: url("mymod:ui/fonts/QuestSerif-Bold.ttf"); font-weight: bold; }
@font-face { font-family: "Quest Serif"; src: url("mymod:ui/fonts/QuestSerif-Italic.ttf"); font-style: italic; }
.title { font-family: "Quest Serif", "IBM Plex Sans"; font-weight: bold; }
```

- **A family is a set of faces** (`CgFontFamilyGroup`), and each span's `font-weight` and `font-style` choose one by
  CSS's matching (`CgFontSelection`, Blink's algorithm): slant first, then weight, with 400 to 500 looking up to 500
  first, lighter below, heavier above. A variable face gets `wght` and `slnt` set within its range. Bold is
  synthesised only on a face whose heaviest weight is under 600, and italic only on one that cannot lean 14 degrees.
- **An `oblique` angle is exact**, unlike a browser's: it chooses among the faces that are not italic designs
  (`font-style: italic` in `@font-face`, an installed italic), so an upright face leans by exactly that angle and a
  face declared `oblique` draws it. An italic face answers only when the family has nothing else.
- **Declared faces are global**, as installed fonts are, and win over an installed family of the same name
  (`FontFaces`). A sheet parsed again under the same name replaces its faces, and `FontFamilyCache` empties its caches
  when `FontFaces.version()` moves.
- **A variable font needs its range declared** (`font-weight: 100 900`): an `@font-face` with no `font-weight` is
  normal, so its other weights are synthesised, as in Blink.
- **`src`** takes `url(...)` with an optional `format()`/`tech()`, and `local(...)`, an installed family. TrueType,
  OpenType, collections, `WOFF` and `WOFF2` load; another format skips its source; a descriptor this engine does not
  read warns and is ignored.
- **`unicode-range`** splits one face into files, as web font services serve large families. Rules of one family,
  weight and style are one face: a character takes the last declared rule that has it, else the next `font-family`
  entry. A file is loaded, and a web one fetched, only once text needs a character of its range; line height comes
  from the one that has a space.

  ```css
  @font-face { font-family: "Quest CJK"; src: url("mymod:ui/fonts/Cjk-latin.woff2"); unicode-range: U+0-FF; }
  @font-face { font-family: "Quest CJK"; src: url("mymod:ui/fonts/Cjk-kana.woff2");  unicode-range: U+3040-30FF, U+4E??; }
  ```
- **Colour fonts** (`COLR`, `SVG`, `CBDT`, `sbix`) draw in their own colours wherever a font does. `font-palette` picks
  a font's palette, `font-variant-emoji` the presentation of a character with both; both inherit:

  ```css
  @font-palette-values --night { font-family: Twemoji; override-colors: 1089 #7fd0ff; }
  .moon  { font-palette: --night; }          /* or normal, light, dark */
  .plain { font-variant-emoji: text; }       /* or emoji, unicode, normal */
  ```

- **Another emoji font** is a `font-family` entry before `"Twemoji"`, with the text face first so digits stay text. On
  the root it changes every emoji; on `popover:state(emoji-picker)`, the picker's alone. What it lacks is still drawn in Twemoji.

  ```css
  @font-face { font-family: "Quest Emoji"; src: url("mymod:ui/fonts/NotoColorEmoji.ttf"); }
  * { font-family: "IBM Plex Sans", "Quest Emoji", "Twemoji"; }
  ```
- `base/fonts.css` declares the shipped **IBM Plex Sans** and **JetBrains Mono**, each with its variable italic, and
  CrystalGraphics' **Minecraft** with its bold; its italic is synthesised, at the game's own 0.25 slant. It also declares
  CrystalGraphics' **Twemoji**, a COLR font of Twemoji 17, which the default `font-family` puts after IBM Plex Sans, so every
  emoji draws in Twemoji's own colours on every computer. The
  default `font-family` is `"IBM Plex Sans", "Twemoji"`. A stack nothing of which loads (text measured before the
  user-agent sheet is parsed) draws in the platform's sans-serif, else the shipped IBM Plex Sans file.

## 8d. Text outlines — `stroke-*`

**CSS Fill and Stroke 3's list, the first on top, drawn by `CssEffects`:**

```css
stroke-width: 4px, 8px, 12px, 16px;              /* a width per layer, repeated; % and em of the font size */
stroke-color: white, #20D0F0, #2060E0, #5020A0;  /* initially transparent: no stroke until one is given */
stroke-image: material(mymod:sparks);  /* over its layer's colour; lists line up from the end */
stroke-linejoin: miter | round;                  /* initial: miter */
stroke-break: bounding-box | clone | glyph;      /* what a stroke's gradient spans */
stroke-opacity: 0.5;  stroke-blend-mode: plus-lighter;
stroke: gold;                                    /* the shorthand: colour and images, not the width */
```

An element that draws one line (a scene marker) takes the list's first layer: `GeneralGroup.stroke()`,
`strokeWidth()`.

And where they go, all inheritable:

```css
stroke-align: outset | center | inset;   /* initial: center */
paint-order: normal | stroke;  /* initial: normal -- the fill paints over the stroke; outset goes under an opaque fill */
```

- `text-raster: auto | bitmap | msdf` (inherited, `auto`: by size) picks what glyphs are drawn from. `bitmap` suits many
  glyphs at one size, as the emoji picker's; a stroke, a skew or a rotation still takes the distance field.
- **`px` is absolute; `em` and `%` are font-relative and equal** (`FontRelativeLengthValue`). The shared
  `LengthPercent.parse` must never learn `em`: its percentages are of the box.
- **One class builds every effect, one the text style**: `CssEffects` (`render/effect`) turns the paint properties into
  CrystalGraphics' `CgEffect` (the fills, the strokes as stroke steps, each shadow as a shadow or glow step, in
  `paint-order`), for text and for pictures alike; `CssTextStyle`, one per text widget, puts it in a `CgTextStyle` with
  the size and `text-raster`, rebuilding only when an input changes. A shadow with no offset is an outer glow, and `inset`
  makes either inner: `0 0 8px` is an outer glow, `inset 0 0 4px` an inner glow, `2px 2px` a drop shadow.

### Three things that are easy to get wrong

**CSS hands every width to CrystalGraphics as written, and CrystalGraphics decides what draws**
(`CgTextStyle.MAX_FIELD_WIDTH_EM`): a round, outside colour outline under a fill draws at any width, as a shadow's
spread; any other outline is no wider than the glyph's distance field carries, clamped in the shader. That range is
per face:

| band | who gets it | ceiling | at text size 64 | field tier down to |
|---|---|---|---|---|
| `pxRange 12` | a face with a dense script in it | **0.056em** | 3.6px | 15px |
| `pxRange 24` | everything else | **0.131em** | 8.4px | 7px |

Both share the 80px atlas scale, so one atlas holds both and the range travels per placement. Ask
`CgFontRegistry.maxStrokeWidthEm(family)` or `UIText.maxStrokeWidthEm()`; `CgTextStyle.MAX_FIELD_WIDTH_EM` is the
narrow band. The shader keeps a texel of headroom and is told the field's real range (`pxRange` minus one).

**An inward stroke closes the letterform where it is thin**: geometry, not a field defect (`CGUI_INVARIANTS.md`
§ *Rendering, GL and shaders*). `outset` never touches the letterform, which is why it is the initial.

**Bitmap-tier glyphs (below about 8px) take no stroke**; the declaration is inert.

### An outset stroke is under an opaque fill

**An `outset` stroke is drawn under an opaque fill, whatever a one-word `paint-order` says** (`CssEffects`): CrystalGraphics
draws it as the grown glyph and the fill covers its inside, so there is no seam at the letter's edge. Over the fill it
would be a ring, and a wide one would cover the next letter's fill wherever two letters come close (`v` into `l`).
**A fill that can be seen through keeps the ring over it**: under, the grown glyph would show through, and hollow text
(`fill-color: transparent`) would come out solid. A one-word `paint-order` therefore only matters for `center` and
`inset`; a longer one is followed exactly.

### `paint-order` names layers, and shadows take three more words

**`paint-order` takes SVG's keywords, and ours for the rest of text's layers**, bottom first:

```css
paint-order: shadow stroke fill(2) inset-shadow fill(1);  /* Critical!: fill-image's first layer over the inset glow */
text-shadow: 0 0 24px 3px #FF2AA0C0 plus-lighter;         /* adds light, as a neon haze does */
text-shadow: -10px 0 #50A0FF99 fill;                      /* cast from the glyph alone, not from its stroke */
text-shadow: 0 0 12px material(mymod:aura);     /* a material paints it, in place of the colour */
```

- `shadow` is the outer shadows, `inset-shadow` the inset ones. `fill(n)` is the n-th fill layer from the top,
  `fill-image`'s in order and then `fill-color`'s; `stroke(n)` the n-th of the stroke list. `fill` and `stroke` alone
  are whatever of theirs is left.
- **What isn't named keeps its place**: outer shadows at the bottom, inset ones at the top, and any fill or stroke not
  named goes after what is written, fills first.
- A shadow's words stand anywhere in it, each once; `box-shadow` and `drop-shadow()` take none of them. A transition
  between shadows swaps them at halfway.
- On `text-shadow` and `picture-shadow` (ours): `contour(<preset | points> [anti-aliased]?)` reshapes the falloff
  (`CgContour`), `noise(<amount>)` speckles it, and `light(<length>)` stands where x and y do, casting away from the
  inherited `light-angle`. `Shadow.Falloff` holds all three; `CssEffects` works the offset out.
- `bevel` (ours, inherited): `<style> <size>` and in any order a depth %, `smooth|chisel`, `up|down`, `soften()`,
  `gloss()`, `profile()`, `highlight()`, `shadow()`; lit by `light-angle` and `light-altitude`. `CssEffects` adds a
  highlight and a shadow step over everything else.
- `satin` (ours, inherited): `<angle> <distance> <size>` then a colour, opacity %, blend, `contour()`, `invert`.
- `picture-shadow` and `text-shadow` also take `range(<%>)`, `jitter(<%>)`, `precise`, `from-center` (inset) and
  `knockout` (outer). Ours.

### Fills: a colour, then images and materials

**Text's fill is CSS Fill and Stroke 3's**, built by `CssEffects` into `FILL` steps, bottom to top: `fill-color`
unless it is transparent, then each `fill-image` layer with the first on top, as `background-color` and
`background-image` stack on a box. `fill` sets both.

- **A layer, and a shadow of `text-shadow` or `picture-shadow`, is a paint**: any gradient, a `url()` picture (an
  animated one plays), `pattern()` or `material(<id>)`, `PaintImageProperty` refusing the rest at parse. All of them
  become one `CgEffectPaint`, a gradient holding the engine's own `CgGradient`.

  ```css
  .metal { fill-image: reflected-gradient(#fff, #3a4450 45%, #e0e8f0); }      /* ours: Photoshop's Reflected */
  .spark { text-shadow: 0 0 6px diamond-gradient(white, transparent); }       /* ours: Diamond */
  .burst { stroke-image: distance-gradient(red, gold, blue); stroke-width: 4px; }  /* ours: from the edge out */
  .fire  { text-shadow: 0 0 5px 5px distance-gradient(white, gold 25%, #ff4010 60%, transparent); }
  .scale { fill-image: pattern(url(mymod:textures/scales.png), 0.75, 30deg, 4px 2px); }  /* ours: tiled */
  .wall  { fill-image: pattern(url(mymod:textures/weave.png), fixed); }        /* the text moves over it */
  ```

- **`fill-break` picks what a gradient or picture spans**: `bounding-box` the whole text, `clone` each line, `glyph`
  (ours) each letter, `CgEffectPaint.Space`'s `RUN`, `LINE` and `GLYPH`; a `distance-gradient` spans the distance from
  the edge instead. On a picture all three are its box. A gradient is read as over a square: a `circle` follows the
  span's shape, and a corner direction or a size in px is refused.
- **A distance reaches no farther than the shape's distance field**, a few pixels past the edge of small text.
- **`material(<id>)` loads where it draws**: the style holds the id, and `CgEffectPaint.drawnMaterial()` answers it once
  loaded; until then the layer is skipped and the draw is incomplete, so the canvas paints it again. It must be a UI
  material on `Primitive Effect`.
- **`fill-opacity` fades each layer, and `fill-blend-mode` (ours) blends each `fill-image` layer**, with any blend mode
  (*Blend modes*, below), the list repeating.
- **A style with no layer at all gets one transparent fill**: an empty `CgTextStyle` would draw CrystalGraphics' default
  white fill.
- **A transition slides two gradients of one shape; any other change swaps at the halfway point**, as CSS does for
  images it can't interpolate.

### A picture's strokes and shadows

The picture an element shows (its `overlay`: an `image()`, an `asset()` sheet entry, an `icon()`) and the picture a
`pictureview` shows (an `itemview`'s icon, anything Minecraft draws) take the same strokes as text, along their own
silhouette, and shadows of their own:

```css
.icon { overlay: image("mymod:textures/gui/star.png");
        stroke-color: #2A1060; stroke-width: 3px;                        /* round the picture's shape */
        picture-shadow: 0 0 6px 2px #30C0FF plus-lighter,                /* a glow: no offset */
                        inset 2px 2px 2px #00000080; }                   /* inside it, over the picture */
.toolbar { stroke-color: gold; stroke-width: 2px; }                     /* strokes inherit: icons and text inside */
itemview::part(icon) { picture-shadow: 0 0 6px gold; }                  /* an item's glow: set on its picture */
```

- **`stroke-*` apply to pictures and inherit, as SVG's do**; `paint-order` places them, `fill` meaning the picture.
  `fill-color` doesn't apply: a picture's fill is the picture.
- **`picture-shadow` is ours, in `text-shadow`'s grammar** (spread, `inset`, a blend mode, `fill`, `material()`),
  and not inherited, as `box-shadow` isn't. `filter: drop-shadow()` is the web's, over everything the element draws.
- **The silhouette is a distance field**, built on the GPU at the frame's end from the texture the picture is drawn
  from (`CgUiImagePainter.pictureField`, CrystalGraphics' `CgPictureFields.of(texture, x, y, w, h)`); an icon's from its
  document drawn first (`CgPictureFields.of(svg)`), a runtime picture's again whenever its version moves
  (`CgCanvas.pictureEffects(CgPicture, ...)`). Until the first lands the picture draws plain and the element paints
  again.
- **An animated or `data:` picture's field is cut from its frame** (`CgPictureFields.of(CgImage, ...)`): one per
  frame, all asked for at once and built once, at most 256 texels a side; a streamed one has one, built again as it
  moves. Until the showing frame's lands, the last one draws.
- **Only a picture drawn as one stretched quad has a silhouette**: a nine-slice or tiled one stretches or repeats its
  alpha, and takes no effects (logged once). A monochrome icon's widened stroke is not in its silhouette.
- **`CssEffects` builds the effect** (`new CssEffects()`, one per element, kept on the `Box` and in `PictureView`):
  `pictureEffectOrNull` answers null for the picture alone, which is nearly every element, before building anything.
- **Anything that paints text paints them** (above), a stencil material its own edge. **`fill-image` is an overlay on
  a picture**, over it and cut to its shape; it is inherited, so a gradient set on a container for its text also lies
  over the pictures inside.
- **They reach past the box**: the box's ink grows by the effect's reach (`CgEffect.reach()`), so an `opacity` or
  mask layer holds the glow whole.

### Blend modes

```css
.panel  { mix-blend-mode: multiply; }                                /* the element, as one picture */
.card   { background-color: #3050A0; background-image: url(mymod:textures/grain.png);
          background-blend-mode: overlay; }                          /* its background layers among themselves */
.title  { stroke-width: 3px; stroke-color: white; stroke-blend-mode: difference;
          text-shadow: 0 0 8px #FF9040 screen, 4px 4px 3px #8060C0 multiply; }
```

- **The names are Compositing 2's** (`multiply` to `luminosity`, `plus-lighter`), and ours are Photoshop's:
  `linear-burn`, `linear-dodge`, `vivid-light`, `linear-light`, `pin-light`, `hard-mix`, `subtract`, `divide`,
  `darker-color`, `lighter-color` (`PaintBlend`, which maps each to a CrystalGraphics `CgBlendMode`).
- **`mix-blend-mode`** composites the element as a group layer and makes it a stacking context, as on the web.
- **`background-blend-mode`** draws the colour and the image layers in a group of their own, so they never blend with
  what is behind the element.
- **A blend sees what the UI has drawn into the same layer.** Over a see-through part, such as the game behind a
  page, the paint draws as `normal`.
- **Each draw of a mode other than `screen` and `plus-lighter` copies what is behind it first**: about 11 µs of GPU
  each. A handful on a screen costs nothing that shows; hundreds do.
- `box-shadow` takes no blend mode.

### Kept equal to CrystalGraphics' text styles

**CSS compiles to `CgTextStyle` and nothing else draws text effects**, so the engine's own styles are the reference.
The test's `TextDemoStations` writes each of the seventeen styles of CrystalGraphics' text demo in CSS:

- **`TextDemoStationsCssTest`** builds each through `CssTextStyle` and compares its steps with the demo's by value, every
  field but a step's id. It also compares the face CSS gives the word (family, bold, `oblique` at the angle whose
  tangent is the demo's skew).

A change to `CssEffects` that moves a step fails the test by station and field. The demo's letter spacing and case
have no CSS property here yet.

## 8e. Stacking order — what paints over what

Paint and hit order are CSS's (2.1 Appendix E), from Blink: a **stacking context** paints its background, its negative
`z-index` boxes, its normal flow, then its `auto`/`0` and positive boxes; hit testing walks it backwards.
`StackingOrder` holds a context's three lists, read by `BoxPainter` and `Box.hitTest`/`pick`.

| A box is… | when |
|---|---|
| a **stacking context** | the root; hosted by override (a popup, a mirror, the top layer); `z-index` not `auto`; `opacity` < 1; a `transform`; `filter`; `backdrop-filter`; `mask`; `isolation: isolate`; `will-change` naming `transform`, `opacity` or `filter` |
| **positioned** | `position: absolute`: painted with its context's `auto` boxes, after its normal flow |
| **normal flow** | everything else, in tree order |

A z-ordered box is painted by the nearest context above it, not inside its parent, and is still clipped by every box
it rose out of.

- **`z-index` applies to every box** (all are flex or grid items); `auto` is the initial and is not `0`.
- **A negative `z-index` sits under its context's whole normal flow**, the parent's background included unless the
  parent is the context: `isolation: isolate` on the parent.
- **An absolute box without a `z-index` paints over later normal-flow siblings**: a wash meant to sit under them takes
  `z-index: -1` inside a context.
- **The top layer paints after everything.** Boxes numbered against each other (windows raised by `z-index`) need a
  context of their own (`.desktop-windows` isolates).
- **Rounded `overflow: hidden` is not a context.**
- **Deviation**: within one normal flow a box paints whole rather than in CSS's phases; this matters only where
  in-flow boxes overlap.

## 9. Known Gaps vs. the Web

Every web property CrystalGUI lacks or reads differently has a row and a reason in the plan's audit; what follows is
what a widget author is likely to meet.

- **Inline flow is asked for**: `display: inline`, ruby and list items lay out as on the web, but an element starts as
  `flex`, so a label among elements is a box until its rule says otherwise. There is no `::first-line`. In an
  `HtmlView` (`com.crystalgui.html`), everything starts as the web has it.
- **Layout starts differently** (`style/CLAUDE.md` § *`BoxStyle`*): `column`, `flex-shrink: 0`, `border-box`.
- **`filter: url(#id)` names a `filter` of an `svg` in the same document** (`dev-docs/CGUI_WIDGETS.md` § 12k), from any
  element; `backdrop-filter` takes no `url()`. It has its own looser reader:
  an unknown function is skipped rather than dropping the value, an angle needs no unit, and colours are not limited
  between its steps.
- **Only `filter`, a kept window and its other surfaces are backdrop roots**: glass inside a faded, masked or clipped
  box still sees what is behind that box.
- **Text inside a scaled subtree rasterises at its untransformed size**, so it softens when zoomed well past 1×.
  A `transform: scale` is paint-time; `zoom` (§8b′) lays out at the zoomed size and stays sharp.
- **Text boxes and the code editor read few of the line properties**: alignment, `text-overflow`'s marker and error
  squiggles, not indent, hyphenation, justification or CJK spacing.
- **No `outline-image-outset`**: `outline-offset`, per edge, moves the area. The outline ignores the element's own
  radius clip and `overflow`, but an ancestor's clip cuts it, as in CSS.
- **A cross-fade between two pictures is two draws** at crossing opacities.

## 10. File Map

| Concept | Path |
|---|---|
| Cascade / `ElementStyle` | `style/ElementStyle.java` |
| Origins and slots | `style/StyleOrigin.java`, `style/property/StyleSlot.java` |
| Variables | `style/variable/` (`StyleEnvironment`, `VariableTable`, `VariableResolver`, `VarText`, `DeferredValue`) |
| Themes | `style/theme/` (`ThemeSet`, `ResolvedTheme`, `ThemeRegistry`, `UiThemeManager`); `CGUI_THEMING.md` |
| Reading CSS | `style/sheet/syntax/` (`CssTokenizer`, `CssSyntax`) |
| What an inspector reads | `style/StyleInspection.java` |
| Selectors | `style/selector/` (`Selector`, `SelectorMatcher`, `SimpleSelector`, `Specificity`), `style/invalidation/` |
| Pseudo-classes | `style/PseudoClasses.java`, `ui/input/FocusSource.java` |
| Stylesheets | `style/sheet/` (`StyleSheet`, `StyleRule`, `DeclarationParser`, `StyleSheetRegistry`), `style/StyleEngine.java` |
| Shipped stylesheets | `assets/crystalgui/ui/styles/crystal.css` and the files it imports (the user-agent sheet), `ore.css` and the files it imports from `ore/` (optional) |
| Transitions | `style/transition/`; easing is CrystalGraphics' `com.crystalgraphics.easing` |
| Property registry | `style/property/StylePropertyRegistry.java` |
| Shorthands | `style/property/Shorthands.java` |
| Border radius | `style/property/visual/border/` (`BorderRadiusShorthand`, `BorderRadiusProperties`, `LengthPercent`) |
| `line-height` | `style/property/visual/text/` (`LineHeightValue`, `LineHeightProperty`) |
| `transform` | `style/property/visual/transform/` (`Transform`, `TransformValue`, `TransformProperty`, `TransformOriginShorthand`) |
| CSS parsing helpers | `style/CssParsingUtil.java`, `style/CssAngle.java` |
| The frame | `ui/dom/UIDocument.java` |
| Paint context | `render/CgUiPaintContext.java` |
| Painting boxes, layers and masks | `ui/box/BoxPainter.java`, over CrystalGraphics' `CgCanvas.layer` / `CgCanvasLayer` |
| Line styles, corner shapes, clip shapes | `ui/box/BorderLines.java`, `CornerShapes.java`, `ClipGeometry.java`, `HitShape.java` |
| Images and their painter | `render/image/` (`CgUiImage`, `CgUiImagePainter`, `CgUiMark`, `CgUiPainter`) |
| Image parsing | `style/property/visual/image/` (`ImageValue`, `ImageKinds`, `ImageProperty`) |
| SDF shader lib | CrystalGraphics' `shaders/lib/sdf.glsl` |
| Rounded and bordered rects | CrystalGraphics' `CgCanvas.box` |
| Named 9-slice assets | CrystalGraphics' `CgSpriteSheet`, sheets at `assets/{ns}/ui/sprites/` |
| Demo scenes | `harness-scenes/.../scene/`: `CgUiStylingScene`, `CgUiVisualLayersScene`, `CgUiGalleryScene` (`harness-scenes/CLAUDE.md`) |
