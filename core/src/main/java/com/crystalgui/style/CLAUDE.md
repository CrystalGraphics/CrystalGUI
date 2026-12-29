# `style` — the cascade

> Loads itself: Claude Code reads this file the first time an agent reads any file in this folder or below. Moved verbatim from [`AGENTS.md`](../../../../../../../AGENTS.md), which keeps the rules every session needs.

## Stack 2: Style — the cascade

> **Full reference: `dev-docs/CGUI_STYLE_RENDER_PIPELINE.md`.** This is the map, not the territory.
> It's the largest stack in the engine.

### Origins

`StyleOrigin` is priority-ordered: `DEFAULT(0) < USER_AGENT(1) < STYLESHEET(2) < INLINE(3) <
IMPORTANT(4) < ANIMATION(5)`. Two are easy to get backwards and both are deliberate:

- **`USER_AGENT`** is the built-in sheet, `ui/styles/crystal.css` and what it imports, sitting *below* author sheets so a theme always wins at any
  specificity — exactly how a browser's UA sheet behaves.
- **`ANIMATION`** sits *above* `IMPORTANT` because a transition must be able to override an
  `!important` value mid-flight. An animation doesn't, as CSS Cascade L4/5 has it: `AnimationEngine` skips a
  property `ElementStyle.declaredImportant` names (a widget's own `importantPipeline` write is no declaration).

### `ElementStyle` — two winner maps, not one

```
candidates: Map<StyleProperty, List<StyleSlot>>   // every value ever set, at any origin
    ↓ computeCandidateSlot  (origin → context → specificity → scope proximity → source order)
computedSlots  — the DISPLAYED winner, INCLUDING any ANIMATION candidate  → getComputed()
realSlots      — the REAL winner, IGNORING ANIMATION  → what we're settling toward
```

**Why two.** An `ANIMATION` candidate always wins the priority comparison. If the per-pass diff
compared against the *displayed* value, an in-flight transition would always look unchanged (it'd see
its own last tick), silently defeating both mid-flight retargeting and cleanup. So the diff runs
against `realSlots`.

`StyleSlot<T>` is `record(property, origin, context, specificity, proximity, sourceOrder, value, unset)` with full
CSS-cascade `compareTo`. **`context` is the tree a rule came from**, before specificity: 0 for the element's own tree
and everything Java sets, above it for a tree further out (`::part()`), below it for a slot's tree and the element's
own shadow tree (`::slotted()`, `:host`). The higher wins; it's negated for `!important`, so there the inner wins. **An `unset` slot can win**, and then the property takes its inherited or initial value: what a `var()` that
comes to nothing makes. Never read a null value as *no candidate*. `replaceOrPutCandidate` **no-ops when the pushed
value is unchanged** — which is what makes widget-driven geometry feedback loops settle instead of oscillating.

### What the style pass must not do

- **Never call `computed()` inside it** (a listener, `computedChanged`, a check after resolving): it builds the
  element's whole `ComputedStyle`, for every element. Read the one property with `getComputed`.
- **A longhand that a shorthand resets on nearly every element is `elideReset()`** (the `background-*` seven): the
  cascade stores its initial only where something else sets it.
- **Nothing per rule tried may allocate**, as `::part()`'s name check once did with a `split`.

Measure with `plan/crystalgui/css-selectors/tools/StyleBench.java`.

### Writing styles — the origin pipelines

`StyleGroup` is the fluent write surface, and every write carries an origin. The static pipelines are
the idiom widgets use:

```java
StyleGroup.importantPipeline(getStyle().getLayoutGroup(), l -> l.height(measured));
StyleGroup.inlinePipeline(group, g -> ...);
StyleGroup.defaultPipeline(group, g -> ...);
StyleGroup.pipeline(origin, group, g -> ...);
```

Two concrete groups:
- **`GeneralGroup`** — visual: `background`, `overlay` (+`-fit`/`-origin`/`-position`), `outline`
  (+per-edge offsets), `opacity`, `color`, `backgroundColor`, `fontSize`, `fontFamily`, `lineHeight`,
  `caretWidth`, `textOffsetX/Y`, `transform`, `transformOriginX/Y`, `zIndex`,
  `overflow`, `scrollBehavior`, `scrollDuration`, `mask`.
- **`LayoutGroup`** — ~150-method fluent CSS box-model/flex/grid API, feeding Taffy.

### `StyleProperty<T>`

Carries `name`, `type`, `initialValue`, a `ValueParser`, plus three configuration flags that decide
its cascade behaviour:

| Flag | Meaning |
|---|---|
| `inheritable` | No candidate at any origin → fall back to the **parent's computed value** instead of `initialValue` (e.g. `color`). Anything box-model/layout leaves this false. |
| `allowTransition` | Whether `transition:` may animate it |
| `interpolator` | `IValueInterpolator<T>`; defaults to `BINARY` (snap) |

Properties also carry change listeners — this is how `LayoutProperties.init()` wires every layout
property straight through to `TaffyBridge`.

**Registered CSS properties** (`StylePropertyRegistry`) — the full set, alphabetically, so a missing
entry is visible rather than merely absent: `anchor-name`, `anchor-scope`, `border-collapse`, `border-spacing`, `caption-side`, `empty-cells`, `table-display`, `table-layout`, `break-{before,after,inside}`, `column-count`, `column-fill`, `{column,row}-rule-{width,style,color,break,visibility-items,inset-{cap,junction}-{start,end}}`, `rule-overlap`, `column-span`, `column-width`, `backface-visibility`, `perspective`, `perspective-origin`, `transform-box`, `transform-style`, `transform-origin-z`, `offset-{path,distance,rotate,anchor,position}`, `reading-flow`, `reading-order`, `interactivity`, `field-sizing`, `caret-animation`, `animation-{name,duration,timing-function,delay,delay-end,iteration-count,direction,fill-mode,play-state,composition,timeline,range-start,range-end}`, `scroll-timeline-{name,axis}`, `view-timeline-{name,axis,inset}`, `timeline-scope`, `animation-trigger`, `timeline-trigger-{name,source,activation-range-*,active-range-*}`, `trigger-scope`, `view-transition-class`, `view-transition-group`, `view-transition-name`, `view-transition-scope`, `position-anchor`, `position-area`, `position-try-fallbacks`, `position-try-order`, `position-visibility`, `backdrop-filter`, `background-blend-mode`, `bevel`, `background-color`, `background-image`, `background-tint`,
`background-attachment`, `background-clip`, `background-origin`, `background-position-x`, `background-position-y`, `background-repeat`, `background-size`,
`border-image-{source,slice,width,outset,repeat}`, `border-shape`, `border-{top,right,bottom,left}-color`, `border-{top,right,bottom,left}-style`, `box-shadow`, `caret-color`, `caret-shape`, `caret-width`, `clip-path`, `color`,
`container-name`, `container-type`, `content`, `counter-{increment,reset,set}`, `corner-{top-left,top-right,bottom-right,bottom-left}-shape`, `cursor`, `cursor-image`, `cycle-period`, `fill-blend-mode`, `fill-break`, `fill-color`, `fill-image`, `fill-opacity`, `filter`,
`font-family`, `font-feature-settings`, `font-kerning`, `font-language-override`, `font-optical-sizing`, `font-palette`, `font-size`, `font-size-adjust`, `font-style`, `font-synthesis-{weight,style,small-caps,position}`, `font-variant-{alternates,caps,east-asian,emoji,ligatures,numeric,position}`, `font-variation-settings`, `font-weight`, `font-width`, `text-box-edge`, `text-box-trim`, `vertical-align`, `image-rendering`, `interest-delay-{start,end}`, `isolation`, `letter-spacing`, `light-altitude`, `light-angle`, `line-clamp`, `line-height`, `mask-border-{source,slice,width,outset,repeat,mode}`, `mask-clip`, `mask-composite`, `mask-image`, `mask-mode`, `mask-repeat`, `mask-size`,
`mask-offset`, `mask-origin`, `mask-position`, `mix-blend-mode`, `object-fit`, `object-position`, `opacity`, `order`, `pointer-events`, `outline-color`, `outline-image-{source,slice,width,repeat}`, `outline-style`,
`outline-offset-{top,right,bottom,left}`, `outline-width`, `overflow-clip-margin`, `overflow-wrap`, `overflow-x`, `overflow-y`, `overlay`, `overlay-size`,
`overlay-origin`, `overlay-position`, `overlay-tint`, `overscroll-behavior-{x,y}`, `paint-order`, `picture-shadow`, `pixel-snap`, `quotes`, `resize`, `rotate`, `ruby-align`, `ruby-overhang`, `ruby-position`, `satin`, `scale`, `scroll-behavior`, `scroll-duration`, `overflow-anchor`, `position-scheme`, `scroll-axis-lock`, `scroll-initial-target`, `scroll-margin-{top,right,bottom,left}`, `scroll-marker-group`, `scroll-padding-{top,right,bottom,left}`, `scroll-snap-align`, `scroll-snap-stop`, `scroll-snap-type`, `scroll-target-group`, `scrollbar-gutter`, `scrollbar-color`, `scrollbar-width`,
`size`, `stroke-align`, `stroke-blend-mode`, `stroke-break`, `stroke-color`, `stroke-image`,
`stroke-linejoin`, `stroke-opacity`, `stroke-width`, `text-align`, `text-decoration-color`, `text-decoration-line`, `text-decoration-style`, `text-decoration-thickness`, `text-underline-offset`,
`hanging-punctuation`, `hyphenate-character`, `hyphenate-limit-chars`, `hyphens`, `line-break`, `max-lines`, `tab-size`, `text-align-last`, `text-autospace`, `text-decoration-inset`, `text-decoration-skip-ink`, `text-emphasis-{color,position,style}`, `text-indent`, `text-justify`, `text-spacing-trim`, `text-underline-position`, `text-offset-x`, `text-offset-y`, `text-overflow`, `text-raster`, `text-shadow`, `text-transform`, `text-wrap-style`, `tooltip-delay`,
`user-select`, `transform`, `translate`, `transform-origin-x`, `transform-origin-y`, `transition`, `transition-{property,duration,timing-function,delay,behavior}`, `interpolate-size`, `visibility`, `white-space`, `will-change`, `word-break`, `word-spacing`, `z-index`, `zoom` — plus the
whole layout set from `LayoutProperties`.

> **Shorthands are NOT in that list**, because they are not registered: each is a `Shorthand` in `Shorthands`, which
> `DeclarationParser` asks before the registry and the `AnimationEngine` asks for `transition: <shorthand>`. A new one is
> a line in `Shorthands.ALL`; it sets every longhand it names, an omitted part at its initial value, as CSS does.
> `mask` sets `mask-image`, `-composite`, `-position`, `-size`, `-repeat` and `-origin`. `cursor: [url() [x y],]* <keyword>` sets `cursor` and `cursor-image`, the
> pictures (128 px at most; an animated one plays); `GeneralGroup.cursor` sets both. `list-style-image` is no property:
> there are no lists.
>
> **Some longhands are not written by name**: `cursor-image`, `text-offset-x`/`-y`, `transform-origin-x`/`-y`, the eight
> `border-*-radius-x`/`-y` and `outline-offset-<edge>` are this engine's, not CSS's, so `setAuthoredThrough` sends a
> sheet to the shorthand while `byName` keeps resolving them, which `InlineStyleCodec` requires.
>
> **Values are the web's alone.** A keyword is hyphenated (`flex_start` is nothing), and what CSS refuses is refused:
> `StyleProperty.refusing(CssRefusals...)` where the value type could hold it, `parsing(...)` where CSS spells a value
> differently from the Java constant (`nowrap`, `normal`, `row dense`). `WebFormsTest` holds the list.
> **`text-decoration-*` is not inherited**: `UIText` draws its ancestors' decorations, and a change repaints below.
>
> **A colour whose CSS initial is `currentcolor`** (border sides, outline, caret, text decoration, stroke, fill) is a
> `StyleColorProperty` holding a `StyleColor`; read the ARGB to paint with `ComputedStyle.argb(property)`.

> **`WebCompat` holds the web's properties that are read and kept and draw nothing** (`contain`, `writing-mode`,
> `list-style`, `touch-action`, `accent-color`...), each with Chromium's grammar and initial value, as text; its class javadoc says which
> have no counterpart here and which could be given an effect. Give one an effect by moving it out into its own typed
> property, never by reading the string.

> **Aliases are not registered either.** `PropertyAliases` maps Chromium's other spellings (`-webkit-transform`,
> `-webkit-box-shadow`, `word-wrap`...) to the property, and `StylePropertyRegistry.byName` and `Shorthands.byName` fall
> back to it, after the name's own lookup. A new place that reads a property name from text calls one of those, or
> `PropertyAliases.canonical` (a `transition` list does): never `PROPERTIES_BY_NAME` or a raw string compare.
>
> **The `-webkit-` names with no standard twin** are four kinds: an alias with a value word mapped (`PropertyAliases.value`:
> `-webkit-box-pack: justify`, `-webkit-column-break-*: always`); the old box's axis and direction
> (`LegacyBoxProperties`, read by `BoxStyle`, with `display: -webkit-box` expanded in `DeclarationParser`); one axis of a
> pair (`WebkitAxisProperties`, read where the pair is: `TableLayout`, `BoxTree`); and properties that draw nothing here
> (`WebkitInertProperties`: they cascade and inherit, so a sheet loads whole). `-webkit-text-security` is `TextSecurity`,
> read by `UIText.ownContent`.
>
> **`AcceptedProperties`** are Chromium's unprefixed properties that draw nothing here (`speak`, `color-rendering`,
> `app-region`...): registered with Chromium's own keywords so a sheet loads whole and `@supports`
> answers as Chromium does. A property there that comes to draw something moves out of it. `clip` is an alias of
> `clip-path` (`rect()`), `text-spacing` and `page-break-*` are shorthands.

> **Renaming one is a DATA migration, not a rename.** `InlineStyleCodec` refuses a document naming a
> property it does not know — `CgCodecException: Unknown style property 'gap-all'` — rather than skipping
> the declaration, which is right for a wire message and means a saved `.cgui` written before the rename
> will not open at all. Sweep every `.cgui` in the same pass, and remember that a workspace's own
> documents live outside `src/`: the scratch document at `gl-debug-harness/crystalgui/projects/` was
> missed exactly that way.

> **This list goes stale silently.** Registering a property is a one-line addition in a 300-line file and
> nothing links the two, so three of the entries above (`text-align`, `white-space`, `text-overflow`) were
> missing for a full release cycle after 5.2 shipped them, and `text-decoration-line` nearly repeated it.
> If you add a property, add it here in the same edit. `grep -oE 'create\("[a-z-]+"' StylePropertyRegistry.java`
> regenerates the set in one command.

### Adding a CSS property

Every property is a **triple**: a `StyleValue` (parse), a `StyleProperty` (identity + cascade
behaviour), and a registry constant. This is why `style/property/**` is ~60 files of near-identical
`Foo`/`FooValue`/`FooProperty` sets — the shape is formulaic, so copy the closest existing family
rather than inventing a new one.

**1. `StyleValue<T>` — the parser.** One method, `doCompute(String) -> T`. Computed **lazily and
exactly once**, then cached; a thrown exception is caught, logged as a warning, and yields `null`
rather than propagating — a malformed declaration degrades, it never breaks the cascade.

```java
public class FloatValue extends StyleValue<Float> {
    public FloatValue(String rawValue) { super(rawValue); }
    @Override protected Float doCompute(String raw) { return Float.parseFloat(raw.trim()); }
}
```

**2. `StyleProperty<T>` — identity and cascade behaviour.** Takes `(name, type, initialValue,
ValueParser<T>)`, where `ValueParser<T>` is just `String -> StyleValue<T>` (so `FloatValue::new`).
Configure with `setInheritable`, `setAllowTransition`, `setInterpolator`, `addListener`.

Prefer an existing **specialized subclass** — it presets those flags correctly:

| Subclass | Adds |
|---|---|
| `FloatProperty` | `min`/`max`/`step`, `setRange`, linear interpolator, `allowTransition` **on** by default |
| `AutoFloatProperty` | as above, plus an `auto` keyword |
| `IntProperty` | integer equivalent |
| `ColorProperty` | ARGB parsing + colour interpolation |
| `EnumProperty` | keyword → enum constant |
| `DimensionProperty`, `LPAProperty`, `LPSizeProperty`, `LPARectProperty` | Taffy-shaped length/percent/auto types. `DimensionValue`/`LPAValue` also accept **`em`** — see `FontRelative` |
| `LengthPercentProperty` | `LengthPercent` (used by offsets, radii, transform origin) |
| `GridProperty`, `GridTemplateProperty`, `GridAutoProperty`, `GridTemplateAreasProperty` | grid types |
| `ImageProperty`, `TransformProperty`, `FilterProperty` | `CgUiImage` / `Transform` / `FilterList` |

**3. Register it** as a `public static final` in `StylePropertyRegistry`, via `create(...)`:

```java
public static final StyleProperty<Float> OPACITY   = create("opacity", 1f).setRange(0f, 1f);
public static final StyleProperty<Integer> COLOR   = create(new ColorProperty("color", -1)).setInheritable(true);
public static final StyleProperty<Overflow> OVERFLOW_X = create("overflow-x", Overflow.class, Overflow.VISIBLE);
```

The string here **is** the CSS property name — registering it is what makes it parseable in a
stylesheet. A property parsed but not yet acted on should still be registered, so sheets can declare
it without a warning.

**4. Expose a fluent accessor** on `GeneralGroup` (visual) or `LayoutGroup` (layout) — a getter
returning `getValueSave(PROP)` and a setter calling `set(PROP, v)`.

**5. Layout properties only:** `LayoutProperties.init()` attaches a `TaffyBridge`-calling
`addListener` so the computed value reaches the live Taffy style. Without that step a layout property
cascades correctly and changes nothing on screen.

### `BoxStyle` — the layout seam

**Nothing announces itself any more.** `LayoutProperties.init()` used to attach a listener to every
layout property that carried its computed value into the live Taffy style — that mechanism was the old
cascade's only route into layout, and it went with the old engine. `BoxStyle` reads the whole
`ComputedStyle` on every sync instead, so a layout property arrives by being READ. `createSetter`
survives as a no-op because its sixty call sites still say which Taffy setter a property belongs to.

The two changes that genuinely need telling go through `UINode.computedChanged`: a `font-size` that
moves an `em` under it, and `resize` growing grab handles.

#### Both engines' defaults, and they diverge from CSS deliberately

`BoxStyle` states the project's defaults for anything a sheet leaves unset. This was tried the other
way at M5 — CSS's initials, on the reasoning that the divergences are a standing source of surprise —
and the bill came due at M6.1: in a 6,200-line user-agent sheet nearly every rule leaves the direction
unstated, so flipping it turned every unstated column into a row, and the failure is silent. A menu
came out 166px tall with its rows in the top 43 and nothing errored.

| Property | CrystalGUI default | Real CSS |
|---|---|---|
| `flex-direction` | `COLUMN` | `row` |
| `flex-shrink` | `0` | `1` |
| `box-sizing` | `BORDER_BOX` | `content-box` |
| `align-content` | `FLEX_START` on a flexbox; a grid's is CSS's | `normal`, which stretches |
| `min-size` | `0` both axes; in a grid, `auto` until it's set | `auto` |

`border-box` is a project choice matching the common UI-framework convention (Bootstrap et al.) where
a declared width already includes padding+border. It happens to match Taffy's own default too, but is
assigned explicitly so it stays self-documented rather than at the mercy of a future Taffy version.

**A subtree can take a browser's values instead** (`CssDefaults`, set with `Attribute.CSS_DEFAULTS`): the table's right
column, plus `display: block` (text too), `position: static`, `overflow-wrap: normal` and `text-align: start`. **Read a starting value as
`style.startingValue(property)`**, never `initialValue`, and never drop a declaration for equalling it
(`elideReset` only on a property both agree on). A widget's parts take the web's when the widget goes by its
`webDefaultsFor()` name; the widget itself, and what an app puts in it, take the app's; and a popup or tooltip appended elsewhere its
opener's (`defaultsSource()`). There too, `white-space: normal` collapses spaces, `font-variant-emoji: normal` is Unicode's list, and a
`:root` inside an app (`HtmlView`'s `html`) inherits nothing of it but variables and `color-scheme` (`startsPage()`). **A stylesheet
written for a browser is used unedited**: where it looks wrong, the engine is what to fix. **A widget declares that name once its sheet is written for the web's values**: every
rule in the widget's own stylesheet states the display, direction, shrink, minimum size, box sizing and position it
needs.

### Selectors

`style/selector/` — `SelectorParser` reads a `Selector`: `CompoundSelector`s of `SimpleSelector`s, with a `SelectorList`
in the brackets of `:is()`, `:where()` and `:not()`, or after `of`. `SelectorMatcher` matches it and writes nothing. It
keeps the positions it counts, so it is never shared between threads, or used after the tree changes. `Specificity` is
three counts, compared in order. A descendant combinator tries every ancestor that matches: the nearest may not satisfy
a `>` to its left.

**Read a Chromium file's own header before porting from it.** The selector parser and `css/invalidation/` are BSD, but
`css_selector`, `selector_checker`, `rule_set` and `style_engine` are LGPL: their ideas only, never their code.

**What a change re-matches comes from `InvalidationSets`. Anything it misses leaves a stale style.** Adding or
removing a class, or changing hover, press or focus, re-matches that element and only what a rule could reach through
the change, below it and among its siblings (`InvalidationSets`, which each `StyleSheet` has one of). A frozen element's
siblings can be on screen, so they're marked even though it isn't. **A state is marked by itself, so
mark every one a change moves**: focus is also `:focus-within`. A control whose state changes calls
`invalidateStateMatch(state)`, once per change and never per frame, and shows the look a state needs from the state
itself, never with `forceState`, which is the player's (a `Popover`'s `matchesOpen()` holds `:open` until its first frame). Look types up with
`typeKeys()`, never `tagName()`: a sheet's `text` is `crystalgui:text`. A subject with no key, as in `foo:hover *`,
reaches everything, but only below a `foo`. `InvalidationReachTest` compares this with re-matching everything. Test
it with `setHovered`, since `forceState` re-matches the whole subtree.

**Children coming, going or moving go through `UINode.childMoved`.** Change the list any other way, and position and
sibling rules keep old styles. It records the parent, and how many children at each end are as they were, so adding to
the end of a list doesn't re-match its rows for `:nth-child()`.

**Anything a selector reads that isn't an element's own type, id, classes, part or states, or those above it, has to be
in `SharingTests`**, or elements take each other's styles. `StyleSharingTest` compares sharing on, off and on workers.
Once anything is marked in the middle of a round, matches and positions kept before it are dropped (`treeChanged`).

**Matching runs on workers, so keep what it reads on the element.** Never read a bound property there, as that can run
anything: `:empty` reads what `setHasText` kept, and not the text.

**A sheet's rules only choose what is in its own tree**: the one Java installed it on, or the document's. They reach
another tree only through `::part()`, `:host` and `::slotted()`, and `StyleEngine.match` asks each with its own
candidates. `:host` rules are bucketed apart (`hostRules`), and `::slotted()` ones by what is in their brackets. **A
host, seen from its own tree, is above that tree's top and chooses only `:host` and `:scope`**: any other test on it
fails, `:not()` too. `@scope` rules carry a `ScopeRule`; `SelectorMatcher.distance` finds the nearest root, and
`:scope` is a `SelectorMatcher.Root`, so give a matcher its scope before matching anything that names one. **A list
naming `:scope` is never kept for long lists, and `SharingTests` asks it once per possible scope**: one rule can be
tried from several roots.

**`:has()` searches below or after the element, only as far as its entry's combinators reach** (`HasReach`, ported
from Blink's BSD `check_pseudo_has_argument_context.cc`). Each entry starts with an `ANCHOR` compound, the element
asked about. For an entry that starts with a space, one search of a subtree answers every element in it: the anchor
fails everywhere while recording where it was tried, so the backtracking records every element the entry matches
from. **Never read the anchor or those answers across passes, or across a change**: they're the matcher's, as the
positions are. A change inside an argument goes **up** (`UpReaches`): from the element, to each container above it and
the host at its tree's top, and back along siblings if any entry has `+` or `~`. Children coming, going or moving go up
from their parent once a round. **A sheet with no `:has()` has no `UpReaches`, and nothing is walked.**

**Workers never call `assignedSlot()`**, which can assign: `slottedInto()` reads the kept field, and only while the
slot is still in the parent's shadow tree. **A slot outside a shadow tree holds nothing.** Marking a slot marks what is
in it, through nested slots, if a sheet has `::slotted()` (`UISlot.markSlotted`).

**Three pseudo-elements exist, and they are not the same kind of thing.** `::part(name)` and `::slotted(x)` select a
**real element** in another tree and contribute to that element's own cascade;
`::highlight(name)` selects a paint-time overlay on the originating element and is collected into a
side table that never touches any element's cascade. `Selector.selectsShadowPart()` is the
discriminator, and conflating the two is the one way to get this badly wrong — a `::part` rule routed
down the highlight path silently styles nothing, and a `::highlight` rule routed down the part path
paints the whole paragraph. `::part` arrived with spike S2 (`plan/engine-rewrite.md` M0); see
`ui/shadow/`.

**`::highlight(name)`** — the CSS Custom Highlight API, for styling text
ranges without wrapping them in elements. It never matches the originating element (that is what
`matchesOriginating` is for), and `StyleEngine` cascades it into a `HighlightStyle` kept apart from
`ElementStyle`. **`::before` and `::after` are two reserved highlight names that also take `content`** (`GeneratedContent`): a text
element shapes the string around its own text. `counter()` and the quote words are written by `ui.dom.CounterWalk`, a
walk of the whole flat tree after a style pass, made only once a pseudo has used one. A box's own animation of `content`
or of a variable its `counter-*` reads wins over the rules (`UIElement.pseudoContent`, `pseudoCounters`).

**On a container the two are real elements** (`GeneratedBox`, a `UIText`), in a second shadow root, so no program
walking `children()` sees them and their events are retargeted. `composedChildren()` is `[before, flat, after]`. They
match only their owner's pseudo rules (`matchGenerated`), never share a match, and re-match with their owner
(`markThrough`). An element that draws its own content (`Measurable`) gets none.

**An attribute selector reads `Styleable.attributeText`** (a declared `ui.dom.Attribute`, or `class`: the classes joined in the order added), is in `SharingTests`, and a
change to a name a sheet asks for re-matches the whole tree.

**`@layer` is a rank inside the tree's `context`** (`StyleEngine.layerRanks`), so `!important` reverses it with no
code of its own. **Nesting is expanded by `CssSyntax`**, so nothing after it knows about `&`.

**Math is folded before any parser sees it** (`CssMath.fold`, in `DeclarationParser`, `var()` substitution and after
`em` or viewport units become pixels), so a value type never reads `calc()` itself. A mix of percentages and pixels
stays a `CalcExpression`, which Taffy dimensions and `LengthPercent` take.

**`@media` is asked as rules are matched** (`StyleEngine.viewport`, given by the document before its style pass); a
resize re-matches everything only when an answer moves.

**`@container` is a rule's condition too**, answered against the nearest `container-type` ancestor's last laid-out
size (`containersResized`, one more style and layout where it moved). Any sheet with one turns style sharing off.

`::backdrop` chooses a modal dialog's scrim besides its own rules (`setBackdrop`).

**`::scroll-marker`, `::scroll-marker-group` and `::scroll-button()` are generated elements too** (`ui.dom.ScrollControls`),
but the group and buttons are laid out as their scroll container's siblings, and a marker lives in the group while it
matches the rules of the item it stands for. A state after one (`::scroll-marker:target-current`) is the generated
element's own.

**Not supported:** `:host-context()`.

`PseudoClasses` — every built-in state, from `:hover` to `:popover-open` (`dev-docs/CGUI_WIDGETS.md` has the table) —
each bound to a real `UINode` getter. **A widget gets a pseudo-class for free by overriding the
getter**; `Tab.isChecked()` is the whole implementation of `tab:checked`. **One with a state CSS doesn't have uses
`setState(name, on)`**, which `:state(name)` reads.

### Stylesheets

- `StyleSheet.parse(String)` — inline CSS text.
- **A sheet's relative `url()` is read from the sheet's own file** (`SheetUrls`), at parse, in every declaration,
  custom properties too (CSS resolves a `var()`'s url where it is used; this does not). A sheet is a file when
  parsed by a `namespace:path.css` name, as the registry's are. `/path` is the namespace's root. Themes are not
  resolved, so they name resource ids.
- **`@import` reads another sheet first**, from the classpath, resource packs or the web: `@import "sub/colors.css";`
  or `url()`, relative to the importing file, at the top of the sheet only. Not taken, with a warning: conditions,
  `data:` addresses, a cycle, a chain past 16. `layer(name)` or `layer` after
  the address puts the whole file in a layer. `StyleSheetRegistry.reload` of an imported file reads
  its importers again; `source()` is the sheet's own text, and a theme's variables do not follow imports.
- **A sheet importing one from the web has no rules until it lands** (`WebSheets`), then is read again at its next use, moving
  `revision()`, which `StyleEngine` re-matches on. One that fails is left out and the rest applies. A web sheet's
  relative addresses resolve against its own, and it can never name a local file (`SheetUrls`). A web `@font-face` is
  `FontFamilyCache`'s.
- **A server's files** (a mounted namespace's sheets and `.cgui` inline styles) have every web address marked
  `server+https://…` where it is read (`SheetUrls.isServers`), so it is fetched through that server however it is
  cached or substituted by `var()`, and can name no local file. A new way for a document to name a file must resolve it
  through `SheetUrls`, as `@font-face src` does. A value that cannot be resolved where it is read (a bare string such
  as a `font-family` entry) must name no place at all.
- **`image-set()`**, quoted names relative like `url()`'s, picks by the GUI's scale: the smallest resolution that
  covers it, else the largest.
- `StyleSheetRegistry.of("crystalgui:ore")` — loads `assets/{ns}/ui/styles/{path}.css`, lazily parsed
  and `ConcurrentHashMap`-cached, so repeated calls return the same instance.
- `DeclarationParser` — one declaration. One naming a `var()` is a `DeferredValue`, and is substituted for each
  element, never in the sheet's text.
- `sheet/syntax/` — `CssTokenizer` and `CssSyntax`. Read CSS through them, never with a `split` or a regex: a comment,
  a string or a nested block breaks those. **Rules inside `@scope` are numbered with the rest**, whatever the scope
  says, because the Builder finds a rule by its number. Never find a rule in `@scope` by its selector's text
  (`CssSourceModel.Rule.scoped`).
- `@font-face` — a `FontFaceRule` each, declared into `FontFaces` when the sheet parses; the family is then a
  `font-family` entry in every document. `CGUI_STYLE_RENDER_PIPELINE.md` §8c′.
  `font-stretch` chooses between a family's faces. Its `adjust()` keeps `font-display`, `size-adjust`, the metric
  overrides and the feature and variation settings, checked and not yet drawn with.
- `@counter-style` — a `CounterStyleRule` each (CSS Counter Styles 3's algorithms), declared into `CounterStyles` as
  `@font-face` is; `counter(name, style)` finds the style by name when it writes the number, so a later sheet's rule
  counts. `@page` is read and does nothing: nothing here prints. `@view-transition { navigation: auto; types: ... }` makes a
  `Navigator`'s page changes view transitions (`ViewTransitionRule`, read from a sheet's own text).
- `StyleSheet.DEFAULT` — the user-agent sheet (see the headless trap above). **Not applied
  automatically**: a host calls `UiThemeManager.getInstance().installInto(document.styles())`, which adds it with the
  theme slots. A test that only needs the sheet calls `document.styles().addStylesheet(StyleSheet.DEFAULT)`. One that
  asserts on its behaviour without it silently exercises no CSS and passes for the wrong reason.

### `StyleEngine` — the per-window driver

A flat ordered sheet list (`addStylesheet`/`removeStylesheet`/`getSheets` — there is **no**
`clearStylesheets`), and `calculateStyle(delta)`, which restyles what is marked, parents first, then ticks transitions.

**Each element is restyled in three steps: match, inherit, resolve** (`CGUI_STYLE_RENDER_PIPELINE.md` §1 has the table).
Ask for the cheapest that covers the change:

| What changed | Call |
|---|---|
| a class, an id, a state, a sheet, or it joined the tree | `markDirty`: matches |
| its theme | `onThemeSet`, which `setTheme` calls; below it, only what needs it |
| an inline variable, or what it inherits from | `markUnresolved`: no matching |
| its font size, with `em` in use | `markFontRelative` |

- **`Match` depends only on selectors and the theme's own rules.** Put no value in it that a theme, a variable or a font
  size decides: elements share it, and it's kept when those change.
- **An environment that comes out equal keeps its old instance** (`restyle`). Resolved values are looked up by that
  instance, so a new equal one could resolve them again for nothing.
- **Workers only match, and parse values ahead with the top element's variables** (`prematch`). They write to no element.
  Each element's environment and values are worked out and applied on the document's thread.

> Sheet order is registration order, and re-adding a sheet **appends** it — i.e. at the *highest*
> priority. This matters for any runtime theme switch.

### Values that differ per element

A matched value is shared by every element its rule chooses. These are worked out for each one in
`StyleEngine.resolve`, and the `Resolved` remembers what it was worked out from:

| Value | Worked out from | Marked again by |
|---|---|---|
| `em` (`FontRelative`; `FontRelativeValue` for a value with `em` among its words) | the font size | `markFontRelative` |
| `ex`, `ch`, `lh` (`FontUnits`) | the element's font, `font-size-adjust` and `line-height` | `markFontUnits`, only once a document has used one |
| `bolder`, `lighter` | the inherited weight | `markWeightRelative` |
| `currentcolor` on a plain colour property (`CurrentColorValue`) | the element's `color`, or the inherited one on `color` itself | `markColorRelative` |
| viewport and container units | the screen or container | `remeasure`, `containersResized` |

**A new one needs all three**: deferred in `matched()`, in the `Resolved` and its reuse test, and marked from
`UIElement.computedChanged`. Miss the last and a child keeps the value of a parent that moved. A property whose CSS
initial is `currentcolor` is a `StyleColorProperty` instead and resolves at paint.

**`@property`** is applied over each element's environment (`registeredIn`), and costs nothing in a document with none.

### Variables and themes

`style/variable/` and `style/theme/`. An element's `StyleEnvironment` is its theme's `VariableTable`, shared by everything
in that theme, under the few variables that rules or inline styles defined.

- **Read `environment().theme()` on the element**, never `ThemeSet.current().player()`, for anything it draws.
- A theme starts at `setTheme`, or at the top of the document. `enter` drops the inherited values of names the theme
  defines. `atThemeRoot` works out the theme's own definitions again when a rule there changes a name they use.
- `ThemeSet` generations share their `built` map, so a theme nothing changed is the same `ResolvedTheme`, and `==` says
  whether it moved. Making an equal copy would resolve every document again.
- The fallback of every `var()` in the shipped sheets is the look with no theme at all.

### Transitions

`transition: <prop> <dur> <easing>` on any property with `allowTransition`. **One engine, `AnimationEngine`, runs
transitions and animations**: a transition is an `Animation` whose effect is two keyframes, from and to, sampled in the
web's composite order (transitions, then CSS animations, then Java's; a later one wins a property) and written at
`ANIMATION` origin via `startAnimationSlot`/`tickAnimationSlot`/`endAnimationSlot`. Easings are CrystalGraphics'
shared stack, `com.crystalgraphics.easing`: `CgEasing`, the library `CgEasings` (Penner's families, CSS's keywords,
`cubicBezier`, `linear`, `bake`), `CgCubicBezier`, `CgPiecewiseLinear`, and `CgKeyframes` for eased keyframes.

### Animations

`style/animation/` — `@keyframes` (kept per sheet, the last sheet's wins) and the `animation-*` longhands.
`AnimationEngine` writes the same `ANIMATION` slot transitions do, after them, so an animation wins a property both
move. It is told of a change by `ElementStyle.resolveTouched`, and `UIElement.onAnimation` says start, iteration and
end. `display: none` on the element or anything it is in cancels its CSS animations (`Animated.hidden`, looked at each tick), and shown
or attached again they are new ones; one whose keyframes move `display` is left to play.

**From Java**: `UIElement.animate(keyframes, timing)` and `getAnimations()` give `Animation` objects (play, pause, seek,
rate, reverse, finish, cancel, `commitStyles`). An `Animation` holds the engine's own state for it (`Running`), so a CSS
animation or transition is controlled the same way, through the same fields. `new Animation(effect, timeline)` is idle
until it plays, which finds the engine of its effect's target; `effect(...)` and `timeline(...)` change a running one
at the time it is at; a `DocumentTimeline` with another time zero keeps the start time, so the time moves. A script animation (`Running.scripted`) survives a re-read of the style; a CSS one you play or pause stays
so (`userPlayState`) until the CSS stops asking for it. Times are milliseconds at the API, nanoseconds inside.
`Timeline`s (`DocumentTimeline`, `ScrollTimeline`, `ViewTimeline`, and `DrivenTimeline`, whose progress Java sets and
`DrivenTimeline.publish` names for `animation-timeline`) and `TimelineTrigger` are the Java forms of
`animation-timeline` and `timeline-trigger`: an `AnimationTimeline` with a `source` element is what the engine reads. A
`KeyframesRule` (`StyleSheet.keyframesRule`) edits `@keyframes` live.

**A registered variable moves too**: `VariableProperty` is a custom property as a `StyleProperty<String>`, blended by its `@property`
syntax (`TypedValue.mix`). It has no slot: what an animation shows is `ElementStyle.animateVariable`, laid over the environment the
cascade settled (`settledEnvironment()`), and `StyleEngine` drains once more after the tick so what uses it has this frame's
value. A transition starts in `StyleEngine.glide`, before the match is applied, from the `transition` the match brings.

**Groups** (`GroupEffect`, `SequenceEffect`: Web Animations Level 2) play several effects as one `Animation`. The engine
keeps a group's root `Running` in its own list (`groups`), settled each tick before anything samples, and a keyframe leaf on
each element whose time is its parent's transformed time (`cur` through `parent`; `UNRESOLVED` where the group clips it). A
leaf is never taken off at its own end, and is promoted only while every group above it maps time linearly
(`linearOffset`). `SequenceTimeline` holds and seeks the animations it follows to a `CgSequencePlayer`'s playhead each
frame. **A finished animation's time holds at its end** (`timeNanos`), unless it was sought there: the web's finished
state.

**One clock, the document's**: `UIDocument.timeline()` (`StyleEngine.getTimeline()`) is the host's time
(`DocumentTimeline.hostNanos()`: `CgFrameClock`, or the wall until a host has advanced it, as in a test) read
once at the start of each frame and style pass, through the document's own pause and playback rate. Both engines, view
transitions and every motion written in Java (`UIDocument.timeOf(element)`, in seconds as `scheduler()` takes) read it, never `System.nanoTime`. A test
gives its document a clock of its own, `document.timeline().virtualClock(() -> now)`; nothing swaps the process's.

**The compositor plays what the engine promotes**, by Chromium's rule: a transform or opacity animation on a box, at a
document rate of 1, where a compositor presents the document (`AnimationEngine.promoted()`). It starts pending, at the
present of the frame carrying it; what started in that frame waits with it. A box inside a kept picture (a moving
window's, `Box.insideKeptSurface`), a motion path, `transform-box: content`, a z origin, or two animations moving one
property keep it on the document; glass is promoted, its backdrop read where it is moved. A promoted box's restyle in its
transform and opacity alone repaints nothing (`BoxTree.restyled`). It is drawn in place under its movable node, its fade an effect
node where its opacity folds (Chromium's layer with no render surface), and keeps a surface of its own only when asked
(`will-change: transform`, following the pointer, a `Surface.Owner`); faded in from 0, it is painted all the same. `-Dcrystalgui.animation.compositor=false` turns
promotion off, for an A/B.

### `transform`

`Transform` is an **ordered list of ops**, not translate/scale/rotate fields — because CSS composes
left-to-right as matrix multiplication, so `translate(10px) scale(2)` ≠ `scale(2) translate(10px)`,
and a field-per-function decomposition cannot represent the difference at all.

- Immutable; build from `IDENTITY` + `then(...)`, or the `translate`/`scale`/`rotate` shorthands.
- `isIdentity()` is the fast path every caller checks first, so an untransformed tree pays nothing.
- **Layout-free by construction** — Taffy never sees it, so transforming an element cannot reflow its
  siblings. That's what makes a zoomable canvas possible (scale one container, not the window).
- Origin is **not** stored here — `transform-origin`'s two axes are separate cascading properties, so they
  theme and transition independently. `applyTo(...)` takes the origin already resolved to pixels.
- `applyTo` is the **single definition** used by both the hit-test transform chain and the render
  `PoseStack`. They must produce an identical matrix or clicks land somewhere other than what the user
  sees.
- **In perspective the canvas cannot draw a box**: `BoxPainter` draws it flat into `CgCanvas.projectedLayer`. A box's
  `worldToLocal` is then its plane's inverse, so divide by `w` (`Transform2D.flat`) wherever a point goes through it.
- Divergences: axis variants (`translateX`) **collapse** into their
  two-argument form at parse time, so they interpolate against each other instead of snapping.
