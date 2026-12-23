---
title: Element types
description: Where each element's type comes from, and the type, Java class and starting size of every element you can use.
sidebar_position: 16
kind: reference
---

# Element types

<!-- remake: python tools/studio/studio.py take css/reference/element-types -->

Everything players see in your app is made from **elements**, such as pieces of text, buttons and sliders. Each kind of
element has a **type**, which is its name in CSS. A button's type is `button`, for example. You use that name in your
CSS to change how buttons look.

**An element's type comes from `NAME` in its Java class.** This page shows you where to find it, then lists the elements
you can use. For each one, it gives its Java class, its type, what it's for and its starting size.

---

## What a type is

You make elements with Java classes, such as `Button`. CSS doesn't use the names of Java classes. It uses types instead:

| In Java | Its type | A rule that changes it | What the rule does |
|---|---|---|---|
| `new Button("Accept")` | `button` | `button { color: gold; }` | makes the words on every button gold |
| `new Slider()` | `slider` | `slider { width: 200px; }` | makes every slider `200px` wide |

A rule for a type changes **every** element of that type, in every page that uses your stylesheet. [Selectors: choose which elements to style](../core/03-selectors.md) shows how to change only some of
them.

---

## Where a type comes from

In Java, every element is a **`UIElement`**. Its Java class is either `UIElement` itself, or one that extends it, such
as `Slider`. **The type is set in that Java class, by a line called `NAME`.** Here are the lines in `Slider` that give
every slider its type:

```java
public class Slider extends UIElement {

    public static final Name NAME = Name.of("slider");        // the type: slider

    public Slider() {
        super(NAME);                                          // gives this slider that type
        // the rest of the constructor
    }
}
```

- **`Name.of("slider")`** sets the type. It's the word in quotes, so CSS calls this kind of element `slider`.
- **`super(NAME)`** gives that type to each new slider, so `new Slider()` always makes an element with the type
  `slider`. You don't need to add anything to your own Java.

**To find any element's type,** open its Java class and look for `NAME`. In IntelliJ, hold **Ctrl** (**⌘** on a Mac) and
click the name of the Java class, such as `Slider`. The type is the word in quotes on the `NAME` line:

| Java class | Its `NAME` line | Its type |
|---|---|---|
| `UIElement` | `public static final Name NAME = Name.of("element");` | `element` |
| `UIText` | `public static final Name NAME = Name.of("text");` | `text` |
| `FrameStripTrack` | `public static final Name NAME = Name.of("framestrip");` | `framestrip` |
| `Dropdown`, which extends `Button` | `public static final Name NAME = Name.of("dropdown");` | `dropdown` |
| `ActionButton`, which extends `Button` | it doesn't have one, so it uses the one in `Button` | `button` |

- **Always check `NAME`, not the name of the Java class.** They're often the same word, but `UIText` is `text`, and
  `FrameStripTrack` is `framestrip`.
- **If there's no `NAME`,** open the Java class after `extends`, and look there. A Java class with no `NAME` normally
  uses the type of the one it extends.
- **If there is a `NAME`, that's the element's only type.** `Dropdown`, `Tab` and `MenuItem` all extend `Button`, but
  each has its own `NAME`. A rule for `button` doesn't choose any of them. To style buttons and dropdowns, use
  `button, dropdown`.

You can give your own Java class a `NAME` too. [Make your own kind of
panel](../core/03-selectors.md#12-make-your-own-kind-of-panel) shows how, and when a class is
better.

**A type from a mod has two names**: the mod's id, then the type's own name. In CSS, put `|` between them:

| Java | Its type in CSS |
|---|---|
| `Name.of("mymod", "gauge")` | `mymod\|gauge`. `gauge` on its own doesn't choose it |
| `Name.of("button")` | `button`. It's in CrystalGUI's own namespace, so `crystalgui\|button` chooses the same elements |

Don't write `mymod:gauge` in CSS. CrystalGUI reads the colon as the start of a state, so it skips the rule.

---

## Elements you can use

These tables list each element's Java class and its type, which comes from [its NAME](#where-a-type-comes-from).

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

**Size and layout** shows the main sizes, spacing and layout that CrystalGUI's default CSS rules set for that type.
They're called [built-in styles](../core/05-built-in-styles.md#what-built-in-styles-are). A dash, –, means
they don't set any for that type. Your own rules can change all of them.

- **Some built-in styles are for every element,** whatever its type. [Every
  element](../core/05-built-in-styles.md#every-element) lists them.
- **Three of these Java classes have no `NAME` of their own.** `ActionButton` and `SceneToolButton` use the one in
  `Button`, and `ItemTooltip` uses the one in `Tooltip`.
- **CrystalGUI makes some elements from smaller ones, called parts,** such as a slider's handle. To change those, see
  [Parts: style the pieces inside an element](../core/11-parts.md).
- **These tables leave out elements that CrystalGUI only uses for its desktop, its own apps, or inside other elements.**
  [Where a type comes from](#where-a-type-comes-from) shows how to find their types.

---

### Containers, tabs and scrolling

The two simplest elements, each labelled with its Java class and its type:

<p><img src="../../../images/css/reference/element-types/basics.webp" alt="Two cards. UIText, type text: the words Feed the wolves. UIElement, type element: a dark rounded panel holding the words a panel, which has a background because our CSS gave it one" width="880"></p>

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

---

### Text

| Java class | Type | What it's for | Size and layout |
|---|---|---|---|
| `UIText` | `text` | a piece of text | – |
| `MarkupView` | `markupview` | formatted text, such as headings, lists and code | `width: 100%`, with a `12px` gap |
| `TextEditor` | `texteditor` | editing code or several lines of text | `line-height: 1.4`, in the JetBrains Mono font |

---

### Buttons and other controls

Here's how each of them looks with only the built-in styles, labelled with its Java class and its type:

<p><img src="../../../images/css/reference/element-types/controls.webp" alt="Nine cards. Button, type button: Accept. Checkbox: a ticked green square and the words Hide accepted quests. Switch: a green switch turned on. Slider: a green line with a round handle about a third of the way along. TextField: a dark box with Rex typed in it. SearchField: a box with a magnifying glass, wolf typed in it and a small x to clear it. Dropdown: Wolf with an arrow. Tab: Quests. ProgressBar: a blue bar about 60 percent full" width="880"></p>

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

---

### Progress, messages and icons

| Java class | Type | What it's for | Size and layout |
|---|---|---|---|
| `ProgressBar` | `progressbar` | showing how much of something is done | `240px` wide and `8px` tall |
| `RadarChart` | `radarchart` | comparing values that spread out from a centre | `320px` wide and tall |
| `EmptyState` | `emptystate` | showing a message when a container is empty | covers its whole container, with the message in the middle. Its text is `18px` |
| `SymbolIcon` | `symbolicon` | an icon for a part of some code, such as a Java class | – |

---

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

---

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

---

### Lists, trees and tables

| Java class | Type | What it's for | Size and layout |
|---|---|---|---|
| `ListView` | `listview` | a list with rows | – |
| `TreeView` | `treeview` | a list with rows that open to show more rows | – |
| `TableView` | `tableview` | a table with rows, and columns that players can sort | – |
| `InsertionMarker` | `insertionmarker` | showing where a dragged row or tab will go | – |
| `DragGhost` | `dragghost` | the label that follows the mouse while players drag something | – |

---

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

---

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

---

## Types you'll meet but rarely make

These turn up in selectors, in the inspector or in other pages. Most are made by CrystalGUI for you.

| Java class | Its type | What it is |
|---|---|---|
| `UIDocument` | `document` | the root element of your app, which every window of it is inside. `:root` chooses it |
| `UIImage` | `image` | a picture on its own, from a file or an address |
| `SvgElement` | `svg` | a drawing made of shapes, whose shapes CSS can style. [SVG](../../svg/README.md) starts from the beginning |
| `SvgForeignObjectElement` | `foreignobject` | [ordinary elements placed inside an svg](../../svg/reference/elements.md#foreignobject) |
| – | `style` | a [style](../../svg/reference/elements.md#style) inside an SVG. It holds CSS and draws nothing |
| `ScriptCanvas` | `canvas` | an area that a script draws on |
| `Scroller` | `scroller` | one scrollbar of an element that scrolls |
| `Resizer` | `resizer` | the handle that [resize](player-interaction.md#resize) puts on an element |
| `UISlot` | `slot` | the position in a shadow tree where the elements from the light tree appear. It isn't an item slot |
| `ShadowRoot` | `shadow-root` | the top of a shadow tree |
| – | `view-transition-old` | the picture of how an element looked, while a [view transition](motion/view-transitions.md) runs |
| – | `view-transition-new` | the picture of how the element looks now, drawn again from it every frame while a [view transition](motion/view-transitions.md) runs |
