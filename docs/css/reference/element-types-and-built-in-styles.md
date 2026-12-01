---
title: Element types and built-in styles
description: The type of every element you can use, CrystalGUI's default CSS rules, its optional stylesheets such as Ore, and the class names to avoid.
sidebar_position: 16
kind: reference
---

# Element types and built-in styles

Add a button to your app, and it already looks like a button, even if you haven't written any CSS. It has a background
and round corners, and it changes colour while players press it. That's because CrystalGUI comes with **default CSS
rules**, called **built-in styles**. They decide how elements look unless your own rules change them.

Built-in styles choose most elements by their **type**. That's the name CSS uses for a kind of element, such as `button`
for a button. You can use the same types in your own rules.

This page also covers CrystalGUI's [optional stylesheets](#optional-stylesheets). One of them is **Ore**, which uses
pictures for buttons and other controls, and a Minecraft font for all text. It isn't one of the built-in styles, so you
choose whether to add it.

## What a type is

You make elements with Java classes, such as `Button`. CSS doesn't use the names of Java classes. Instead, each kind of
element has a **type**, which is its name in CSS:

| In Java | Its type | A rule that changes it |
|---|---|---|
| `new Button("Accept")` | `button` | `button { color: gold; }` |
| `new Slider()` | `slider` | `slider { width: 200px; }` |

A rule for a type changes **every** element of that type in your app. [Elements you can use](#elements-you-can-use)
lists the types, and shows which Java class each one belongs to.

## What built-in styles are

Here's how you could add a button to a page in Java:

```java
append(new Button("Accept"));
```

This adds a button with the word *Accept* on it, but it doesn't say how the button should look. The built-in styles do
that. **They're CrystalGUI's default CSS rules.** They work like the rules you write, but they're already inside
CrystalGUI. Here's part of what they say about buttons:

```css
button {
    min-height: 28px;
    background: var(--button-bg, #9A9A9A);
    border-radius: var(--radius-control, 4px);
}

button:active {
    background: var(--button-pressed-bg, #7A7A7A);
}
```

- **`min-height`** makes every button at least `28px` tall.
- **`background`** gives buttons their colour, and **`border-radius`** gives them round corners. `var(...)` uses a value
  from the player's **theme**, which is a set of colours and other values for CrystalGUI, such as *Crystal Dark* or
  *Crystal Light*. If the theme doesn't have that value, CrystalGUI uses the one after the comma, such as `#9A9A9A`,
  which is grey.
- **`button:active`** changes the background while players press a button. `:active` is a **state**. A rule with a state
  only works at certain moments, such as while a button is pressed.

**Why does CrystalGUI have them?** Without them, you'd have to style most controls yourself before players could use
them. A button would only be its text, with no background or padding. You couldn't see the square that players tick in a
checkbox, because its size and background come from the built-in styles. With them, buttons, checkboxes and other
controls are ready to use. You only need to write rules for what you want to change.

**Every app uses them automatically.** You don't need a `.sheet(...)` line to add them, and you don't need to change
their files. To change how an element looks, [write your own rule](#your-rules-win).

### Are they user agent styles?

**Yes.** If you've made websites, you may know them by that name.

A **user agent** is the program that reads CSS and shows the result. For a website, that's the web browser, such as
Chrome or Firefox. Browsers have default CSS rules too. That's why a button on a website still looks like a button
when the site has no CSS. Those rules are called **user agent styles**, and together they're the browser's **user agent
stylesheet**.

In your app, **CrystalGUI does that job**. It reads the CSS and draws your elements, so CrystalGUI is the user agent,
and its default CSS rules are its user agent styles. That's why [their files](#read-the-built-in-rules) are in a folder
called `ua`, which is short for *user agent*. In these pages, we always call them **built-in styles**.

## Find what you need

| What you want to know | Where to look |
|---|---|
| Which rule wins, yours or a built-in one | [Your rules win](#your-rules-win) |
| What every element starts with | [Every element](#every-element) |
| An element's Java class, its type in CSS, and its starting size | [Elements you can use](#elements-you-can-use) |
| Which class names already have styles | [Classes that already have styles](#classes-that-already-have-styles) |
| How to use Ore, or another optional stylesheet | [Optional stylesheets](#optional-stylesheets) |
| The exact CSS of a built-in rule | [Read the built-in rules](#read-the-built-in-rules) |

## Your rules win

If one of your rules and a built-in rule set the same property on the same element, **yours wins**, even if the built-in
rule has a more specific selector. Built-in rules still set every property that you don't.

```css
button {
    min-height: 40px;
}
```

This makes your buttons at least `40px` tall. They keep their built-in colours, padding and round corners.

- **A rule without a state also beats the built-in rules for states.** For example, `button { background: darkgreen; }`
  stops buttons from changing colour while players point at them, press them or can't use them. To change their colour
  again, add your own `button:hover`, `button:active` and `button:disabled` rules.
- **If neither your rules nor the built-in ones set a property,** the element inherits its value or uses the property's
  **default value**. The property's entry says which. For example, text is white when no rule gives it a colour, and it
  doesn't inherit one.
- **Most built-in colours come from the player's theme,** and players can choose another theme. If you set an element's
  `background`, set its `color` too. Otherwise, its text could be hard to read in another theme. The built-in colours
  for item slots are the same in every theme.

[Use the cascade to fix CSS rules that disagree](../core/3-fix-conflicting-rules-with-the-cascade.md) explains this in
more detail.

## Every element

These built-in styles apply to every element, including containers:

| Style | What it does |
|---|---|
| `font-size: 20px` | makes text `20px`. Every element has its own `font-size`, so **elements don't inherit one from their container** |
| `outline-offset: -2px` | puts an outline inside the element's edges |
| a `2px` outline, during `:focus-visible` | shows which element players have reached with the keyboard. Its colour comes from the theme |

**These types don't have that outline:** `canvasview`, `configuratorpanel`, `dialog`, `graphview`, `listview`,
`menuitem`, `sceneview`, `scrollerview`, `surface`, `tableview`, `texteditor` and `treeview`. `menu` always has a `2px`
outline, and it looks the same during `:focus-visible`.

**Your app's pages:** if your app's Java shows a page with `.routes(...)`, and the app opens in a window, the built-in
styles make the page as tall as the window. Choosing a smaller `height` for the page has no effect. If you choose a
taller one, the page is taller than the window.

## Elements you can use

These tables list each element's Java class and its [type](#what-a-type-is).

**To use one of these Java classes, start with its name.** For example, to use `ColorSelector`:

1. Type `ColorSelector` in your Java, then let your editor import it. In IntelliJ, press **Alt+Enter**, or
   **Option+Enter** on a Mac. Choose the import that starts with `com.crystalgui`, because other classes can have the
   same name.
2. Open the Java class. In IntelliJ, hold **Ctrl** (**⌘** on a Mac) and click `ColorSelector`. Then find the lines that
   start with `public ColorSelector(`. They're its **constructors**, and each one shows what to put between the
   brackets.
3. `ColorSelector` has a constructor with nothing between its brackets, `public ColorSelector()`. So you can write
   `new ColorSelector()`, then append the element to a container:

```java
UIElement panel = new UIElement();
panel.append(new ColorSelector());
```

**Size and layout** shows the main sizes, spacing and layout that the built-in styles set for that type. A dash, –,
means they don't set any. Your own rules can change all of them.

- **A type only chooses elements with exactly that type.** In Java, `Dropdown`, `Tab` and `MenuItem` all extend
  `Button`, but each has its own type. A rule for `button` doesn't choose any of them.
- **Three of these Java classes have no type of their own.** `ActionButton` and `SceneToolButton` use `button`, and
  `ItemTooltip` uses `tooltip`.
- **CrystalGUI makes some elements from smaller ones, called parts,** such as a slider's handle. To change those, see
  [Use ::part() to style the parts of an element, such as a slider's
  handle](../core/6-style-element-parts-with-part.md).
- **These tables leave out elements that CrystalGUI only uses for its desktop, its own apps, or inside other elements.**
  To find their types, see [Use selectors to choose which elements your CSS
  changes](../core/2-choose-elements-with-selectors.md).

### Containers, tabs and scrolling

| Java class | Type | What it's for | Size and layout |
|---|---|---|---|
| `UIElement` | `element` | holding other elements | – |
| `ScrollerView` | `scrollerview` | scrolling contents that are too big to fit | – |
| `SplitView` | `splitview` | showing elements side by side or one above another, with dividers that players can drag | `width: 100%`, `height: 100%`. Its dividers are `8px` thick |
| `TabView` | `tabview` | letting players switch between elements with tabs | `width: 100%`, `height: 100%` |
| `Tab` | `tab` | one tab in a `TabView` | `2px` of padding above and below, and `8px` on the left and right. It also has an invisible `2px` border |
| `PageStack` | `pagestack` | showing one of several elements at a time | – |
| `ContextToolbar` | `contexttoolbar` | a toolbar that changes to suit what the player is doing | `width: 100%`. The theme can set its height. If it doesn't, the height is `44px` |
| `CanvasView` | `canvasview` | a large area that holds other elements. Players can move around it, and zoom in or out | – |

### Text

| Java class | Type | What it's for | Size and layout |
|---|---|---|---|
| `UIText` | `text` | a piece of text | – |
| `MarkupView` | `markupview` | formatted text, such as headings, lists and code | `width: 100%`, with a `12px` gap |
| `TextEditor` | `texteditor` | editing code or several lines of text | `line-height: 1.4`, in the JetBrains Mono font |

### Buttons and other controls

| Java class | Type | What it's for | Size and layout |
|---|---|---|---|
| `Button` | `button` | a button that players can press | at least `28px` tall. It has `4px` of padding, except for `2px` above its contents. Its contents are in the middle |
| `ActionButton` | `button` | a button with an icon that runs a command or opens a menu | the same as `button` |
| `Checkbox` | `checkbox` | a setting that players can turn on or off, with a label | the square that players tick is `24px` wide and tall. There's a `4px` gap between the square and its label, and `2px` of padding around both |
| `Switch` | `switch` | a switch that players can turn on or off | `50px` wide and `24px` tall |
| `Slider` | `slider` | choosing a number by dragging a handle | `300px` wide and `40px` tall. Its handle is `20px` wide and tall |
| `TextField` | `textfield` | typing one line of text | `32px` tall, with `6px` of padding |
| `SearchField` | `searchfield` | typing a search, with a search icon and a clear button | `width: 100%` |
| `SearchTree` | `searchtree` | searching a list that's sorted into folders | fills the width of its container, and the empty space in a column |
| `Dropdown` | `dropdown` | choosing one option from a list | the same as `button`, but with its text on the left and its arrow on the right |
| `ColorSelector` | `colorselector` | choosing a colour | `376px` wide, with `6px` of padding |

### Progress, messages and icons

| Java class | Type | What it's for | Size and layout |
|---|---|---|---|
| `ProgressBar` | `progressbar` | showing how much of something is done | `240px` wide and `8px` tall |
| `RadarChart` | `radarchart` | comparing values that spread out from a centre | `320px` wide and tall |
| `EmptyState` | `emptystate` | showing a message when a container is empty | covers its whole container, with the message in the middle. Its text is `18px` |
| `SymbolIcon` | `symbolicon` | an icon for a part of some code, such as a Java class | – |

### Popups

| Java class | Type | What it's for | Size and layout |
|---|---|---|---|
| `Popover` | `popover` | a popup attached to another element | at least `120px` wide, with `4px` of padding |
| `Menu` | `menu` | a list of actions or options | at least `120px` wide, with `6px` of padding above and below, and `4px` on the left and right |
| `MenuItem` | `menuitem` | one row in a `Menu` | at least `22px` tall. Its text is `14px` |
| `CreateMenu` | `createmenu` | choosing what to add, from a list that players can search | – |
| `Tooltip` | `tooltip` | a note that appears when players point at an element | `16px` text in lines up to `340px` wide, with padding around them |
| `ItemTooltip` | `tooltip` | Minecraft's tooltip for an item | the same as `tooltip`, but with no padding when Minecraft draws it |
| `Dialog` | `dialog` | a popup with a title bar, which opens over the page | at least `160px` wide and `80px` tall. Its contents have `12px` of padding around them |

### Minecraft items, blocks and entities

| Java class | Type | What it's for | Size and layout |
|---|---|---|---|
| `ItemView` | `itemview` | a Minecraft item | `16px` wide and tall |
| `ItemSlot` | `itemslot` | an item in a slot, like one in the inventory | `18px` wide and tall, with a `1px` border |
| `FluidView` | `fluidview` | a tank of fluid | `16px` wide and `48px` tall |
| `BlockView` | `blockview` | a Minecraft block | `32px` wide and tall |
| `EntityView` | `entityview` | a Minecraft player, mob or other entity | `49px` wide and `70px` tall |
| `LabelView` | `labelview` | a line of text in Minecraft's own font | – |
| `PictureView` | `pictureview` | a picture that Minecraft or your mod keeps drawing | `64px` wide and tall |
| `SceneView` | `sceneview` | a 3D view of blocks and other objects | at least `32px` wide and tall |
| `SceneMarker` | `scenemarker` | a note attached to a place in a `SceneView` | `12px` wide and tall |
| `SceneToolButton` | `button` | a button that chooses a tool for a `SceneView` | the same as `button` |

### Lists, trees and tables

| Java class | Type | What it's for | Size and layout |
|---|---|---|---|
| `ListView` | `listview` | a list with rows | – |
| `TreeView` | `treeview` | a list with rows that open to show more rows | – |
| `TableView` | `tableview` | a table with rows, and columns that players can sort | – |
| `InsertionMarker` | `insertionmarker` | showing where a dragged row or tab will go | – |
| `DragGhost` | `dragghost` | the label that follows the mouse while players drag something | – |

### Forms

These are a form's rows, sections, fields and text. No built-in rule sets a size for any of these types. Other built-in
rules style the elements inside them.

| Java class | Type | What it's for |
|---|---|---|
| `Configurator` | `configurator` | one row in a form: a label and its field |
| `ConfiguratorGroup` | `configuratorgroup` | a section that players can open and close |
| `ConfiguratorPanel` | `configuratorpanel` | a form that scrolls |
| `Inspector` | `inspector` | showing the settings of whatever the player has selected |
| `HeaderControl` | `headercontrol` | a heading |
| `NoteControl` | `notecontrol` | a paragraph of help |
| `InfoControl` | `infocontrol` | a value that players can read, but not change |
| `TextControl` | `textcontrol` | text |
| `ClassChips` | `classchips` | a list of names that players can add to |
| `NumberControl` | `numbercontrol` | a number |
| `SliderControl` | `slidercontrol` | a number, with a slider |
| `VectorControl` | `vectorcontrol` | two to four numbers side by side |
| `MatrixControl` | `matrixcontrol` | a grid of numbers |
| `BooleanControl` | `booleancontrol` | a setting that players can turn on or off |
| `SelectControl` | `selectcontrol` | one option from a list |
| `MaskControl` | `maskcontrol` | several options that players can turn on or off separately |
| `AnchorControl` | `anchorcontrol` | one of nine points on a rectangle, such as its middle or a corner |
| `ColorControl` | `colorcontrol` | a colour |
| `AssetControl` | `assetcontrol` | a file, such as an image |
| `ArrayControl` | `arraycontrol` | a list of values that players can add to |

### Graphs, timelines and frame rates

| Java class | Type | What it's for | Size and layout |
|---|---|---|---|
| `SurfaceEditor` | `surface` | an area where players can add, select and move elements | `width: 100%`, `height: 100%` |
| `GraphView` | `graphview` | a graph made of nodes joined by wires | – |
| `GraphNode` | `graphnode` | one node in a `GraphView` | `80px` to `640px` wide, with a `2px` border |
| `NodePort` | `nodeport` | a point on a node where a wire can join it | a row with an `8px` gap and `6px` of padding |
| `TimelineRuler` | `timelineruler` | the times along a timeline | fills the empty space in a row |
| `SpanTrack` | `spantrack` | showing when each task starts and finishes on a timeline | fills the empty space in a row |
| `CounterTrack` | `countertrack` | showing how a number changes from frame to frame | `width: 100%`, and `68px` tall |
| `FrameStripTrack` | `framestrip` | a bar for each frame, showing how long it took | `width: 100%`. It's `144px` tall, but can shrink to `64px` |
| `FrameScrollbar` | `framescrollbar` | scrolling a `FrameStripTrack` | `width: 100%`, and `24px` tall |
| `FrameStatsOverlay` | `framestats` | showing the frame rate | up to `600px` wide |

## Classes that already have styles

Four class names that you might choose for your own elements already have built-in styles:

| Class | Its built-in CSS |
|---|---|
| `row` | `flex-direction: row`, `align-items: center` and `gap: 16px` |
| `column` | `flex-direction: column` and `gap: 16px` |
| `spacer` | `flex-grow: 1` |
| `label` | a `color` that comes from the theme: the colour of its ordinary text |

If you give an element one of these classes, it gets that CSS too, **even if you never write a rule for that class**.
You can use this on purpose:

```java
UIElement buttons = new UIElement();
buttons.addClass("row");        // side by side, with a 16px gap
buttons.append(new Button("Accept"), new Button("Decline"));
```

If you don't want those styles, choose another name, such as `quest-row`. **The built-in styles also use these names**,
so don't choose them either:

- names that start with two underscores, such as `__content__`
- names that start with `app-inspector`, `completion-kind-`, `cue-selector` or `noderole-`
- `decoration-library`, and `decoration-error` on a `Tab`
- `scene-tool` on a button, and `pinned` on a `SceneMarker`. `SceneToolButton` already has the class `scene-tool`

## Optional stylesheets

These stylesheets come with CrystalGUI too, but **your app only uses them if you add them**:

| Stylesheet | What it does |
|---|---|
| [`crystalgui:ore`](#ore) | uses pictures and Minecraft's font to change how buttons, text fields, tabs and other controls look |
| `crystalgui:decorations` | adds colours to [classes for files](#decorations), such as files that have changed |

To add one, put its name in your app's `.sheet(...)`. That's in the Java class with `ApplicationKind.define(...)`, and
[Add a stylesheet and see changes live](../core/1-add-a-stylesheet.md) shows that whole file. **Put the optional
stylesheet before your own.** This adds Ore to that guide's app:

```java
            .sheet("crystalgui:ore", "mymod:welcome")        // your own stylesheet goes last
```

`mymod:welcome` is that guide's stylesheet, so replace it with the name of yours.

**These aren't built-in styles, so your rules don't always win.** CrystalGUI treats their rules like your own: the more
specific selector wins. If both selectors are equally specific, the last stylesheet in the list wins.

`.sheet(...)` works for pages that you show with `.routes(...)`. At the moment, it doesn't work if you use
`.content(...)` to show a page that's a Java class.

### Ore

Ore uses pictures instead of flat colours for buttons, dropdowns, text fields, checkboxes, switches, sliders, tabs,
scrollbars and the dividers in a `SplitView`. It also makes these changes:

- **Every element uses the Minecraft font that comes with CrystalGraphics,** the mod that CrystalGUI uses to draw
  everything. Its `font-size` is `20px`. All text is `2px` lower than usual. Ore gives every element its own
  `font-family`, so elements don't inherit one from their container. To use another font, give it to the text itself.
- **Buttons, dropdowns, text fields, switches, sliders and tabs have square corners,** because any round corners are
  part of their pictures.
- **Some sizes are different:** text fields and switches are `28px` tall, and tabs are `36px` tall.
- **Some parts of a `GraphView` don't follow the rules above.** Node titles are `18px`. Text fields and dropdowns
  beside a port are `22px` tall, with `14px` text and `4px` round corners. They have a flat background instead of a
  picture.
- **The class `panel` has styles too:** a picture for its background, a `gap` of `8px`, and `10px` of padding, except
  for `14px` at the bottom. If your own elements have the class `panel`, they get these styles too, except for any
  properties in your own `.panel` rule.

**Ore has its own rules for states,** such as `button:hover`. They're more specific than a rule for `button` or for one
class, such as `.accept`. If you change an element's `background`, add rules for its states as well, such as
`.accept:hover`. Put your stylesheet after Ore, as in the example above.

### Decorations

In apps with an editor and a list of files, CrystalGUI can give a file or its tab a class, such as when the file has an
error. This stylesheet gives each of these classes a text colour:

`decoration-modified`, `decoration-added`, `decoration-deleted`, `decoration-renamed`, `decoration-untracked`,
`decoration-conflict`, `decoration-ignored`, `decoration-error`, `decoration-warning`, `decoration-info`,
`decoration-dirty`, `decoration-readonly` and `decoration-running`.

It also draws a line through text with the class `decoration-deleted`. **You don't need to add these classes yourself.**
CrystalGUI adds them, and this stylesheet only chooses how they look.

## Read the built-in rules

To see exactly what a built-in rule does, open its stylesheet and search for the type or class:

| Stylesheet | What it styles |
|---|---|
| [`core.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/core.css) | every element, the outline that shows which element players have reached with the keyboard, and your app's pages |
| [`widgets.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/widgets.css) | buttons, checkboxes, switches, sliders, `SplitView`, `ContextToolbar`, tabs and `MarkupView` |
| [`overlays.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/overlays.css) | text fields, popups, `FrameStatsOverlay`, and the classes `row`, `column`, `spacer` and `label` |
| [`editor.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/editor.css) | `TextEditor` and scrollbars |
| [`panels.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/panels.css) | `ProgressBar`, `RadarChart` and `EmptyState` |
| [`config-kit.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/config-kit.css) | forms, search fields, `ColorSelector`, the sizes and layout of graph nodes and ports, and the mouse cursor for buttons and other controls |
| [`graph.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/graph.css) | how a `GraphView` looks, including its nodes and ports. It also styles the panels in the shader graph editor |
| [`game.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/game.css) | Minecraft items, blocks, fluids and entities |
| [`scene.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/scene.css) | `SceneView` and `SceneMarker` |
| [`profiler.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/profiler.css) | timelines and frames |

[What built-in styles are](#what-built-in-styles-are) explains values like `var(--button-bg, #9A9A9A)`. [Use CSS
variables to reuse colours and sizes](../core/5-reuse-colours-and-sizes-with-variables.md) has more about `var()`.
