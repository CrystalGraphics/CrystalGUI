---
title: "::part(): the parts of every element"
description: The name of every part CSS can style, such as a slider's handle or a button's word, and every way to write ::part().
sidebar_position: 8
kind: reference
---

# ::part(): the parts of every element

<!-- remake: python tools/studio/studio.py take css/reference/selectors/parts -->

You make a slider with one line of Java, and get a handle and two lines. You didn't make those three: the slider did.
**They're its parts, the smaller elements it's made from**, and an ordinary rule can't choose them. `::part()` can, by name:

```css
slider::part(thumb) {
    background: gold;
}
```

This makes the handle of every slider gold. Before the two colons is the element, and in the brackets is the part's name.

<p><img src="../../../../images/css/core/11-parts/make.webp" alt="Four small game UIs whose controls have had their parts styled: a volume slider, a settings list with ticked boxes, a boss's health bar and an open dropdown" width="880"></p>

[Lesson 11](../../core/11-parts.md) teaches parts from the start, shows why ordinary rules miss them, and gives your own
elements parts too. This page is for looking a name up.

| You want to style | Look in |
|---|---|
| a button, checkbox, switch, slider, dropdown or search field | [Buttons, checkboxes and other controls](#buttons-checkboxes-and-other-controls) |
| a tab, a menu or a tooltip | [Tabs, menus and tooltips](#tabs-menus-and-tooltips) |
| a progress bar, a radar chart or an empty message | [Progress, charts and messages](#progress-charts-and-messages) |
| an item, an entity or a 3D view | [Minecraft items, entities and 3D views](#minecraft-items-entities-and-3d-views) |
| a scrollbar, or what follows the mouse during a drag | [Scrolling and dragging](#scrolling-and-dragging) |

**Not in these tables?** Elements that aren't here have no parts of their own. For an element from another mod, open its
Java class and look for names that end in `_PART`, or for `Attribute.PART`. The word in quotes is the part's name.

**Only write rules for what you want to change.** The built-in styles set all the rest.

---

## Every way to use ::part()

The elements in these examples are on the [quest board](../../core/00-starter-quest-board.md#whats-on-the-board) from the
core lessons, where each `.panel` has a `.bottom` row with an **Accept** button, and `.options` holds a checkbox:

| How you use it | Example | What it chooses | Points |
|---|---|---|---|
| after a type | `button::part(label)` | the word on every button | 2 |
| after a class | `.accept::part(label)` | the part called `label` in every element with the class `accept`. Here, that's the words on both **Accept** buttons | 11 |
| after an id | `#hide::part(mark)` | the part called `mark` in the element with the id `hide`. The checkbox needs `setId("hide")` in Java | 101 |
| after several names | `button.big::part(label)` | the word on every button with the class `big` | 12 |
| on its own, or after `*` | `::part(label)` or `*::part(label)` | the part called `label` in **any** element. Here, that's the words on both buttons and the checkbox | 1 |
| after a container and a space | `.options checkbox::part(mark)` | the square of any checkbox anywhere inside the options | 12 |
| after a container and `>` | `.bottom > button::part(label)` | the word on any button directly inside a bottom row | 12 |
| on its own, after a container and a space | `#quests ::part(label)` | the part called `label` in any element anywhere inside `#quests`. Here, that's the words on both buttons, but not the checkbox's | 101 |
| after a state | `checkbox:checked::part(mark)` | the square of a checkbox, while the **checkbox** is ticked | 12 |
| with a state on a container | `.panel:hover button::part(label)` | the word on a button, while the mouse is anywhere over its **panel** | 22 |
| before a state | `tab::part(close):hover` | a tab's close button, while the mouse is over **that part** | 12 |
| with a state on both sides | `tab:checked::part(close):hover` | the close button of the open tab, while the mouse is over **that part** | 22 |
| in a comma list | `button::part(label), checkbox::part(label)` | the words on every button, and also on every checkbox. Count each selector separately | 2 each |

**These don't work:**

| Selector | Why it doesn't work | What to do instead |
|---|---|---|
| `button ::part(label)` | with a space, it looks for parts of elements **inside** the button, not the button's own parts | delete the space |
| `checkbox:part(mark)` | `::part()` needs two colons. The log has a message with `Dropping the rule for` in it | add the second colon |
| `checkbox::part()` | it needs a name. The log has a message with `Dropping the rule for` in it | put one name in the brackets |
| `button::part(label) text` | after a part, a selector can only have its states, classes and ids, with no space, `>`, `+` or `~`. CrystalGUI skips it, and the log says `nothing can be chosen from a pseudo-element` | choose a part with its own name, if there is one |
| `.bottom > button::part(label):last-child` | a part's order in its tree is private, so nothing that counts the order can follow `::part()`, and neither can [:has()](../selectors/selectors.md#has). The log says `':last-child' can't follow '::part()'` | put the order on the element instead. `.bottom > button:last-child::part(label)` chooses the word on a button that's last in its bottom row |
| `.options::part(mark)` | the container doesn't have that part. The checkbox does | put the element before `::part()`, as in `.options checkbox::part(mark)` |
| `dropdown::part(menu)::part(items)` | a selector can only have one `::part()`. CrystalGUI skips it, and the log says `it can only have one pseudo-element` | see [Parts inside other parts](../../core/11-parts.md#parts-inside-other-parts) |

---

## Buttons, checkboxes and other controls

Here are these controls, with each part outlined and its name beside it. Parts that only appear when your Java asks
for them, such as a button's icons, aren't in the picture. Nor is a switch's spacer, which you can't see:

<img src="../../../../images/css/reference/selectors/parts/parts-controls.webp" alt="A button, a checkbox, a switch, a slider, a dropdown and a search field, with twelve numbered outlines naming each part" width="880">

| Element | Part | What it is | Try | What it does |
|---|---|---|---|---|
| `Button` | `label` | the words | `button::part(label) { text-decoration-line: underline; }` | underlines the words |
| `Button` | `pre-icon` | the icon before the words, if your Java uses `setPreIcon(...)` | `button::part(pre-icon) { width: 16px; height: 16px; }` | makes the icon `16px` wide and tall |
| `Button` | `post-icon` | the icon after the words, if your Java uses `setPostIcon(...)` | `button::part(post-icon) { margin-left: 8px; }` | leaves `8px` between the words and the icon |
| `Button` | `underlay` | an element behind the words, if your Java uses `setUnderlay(...)`. For example, it could show a download's progress | `button::part(underlay) { background: #d9a93f80; }` | makes it a see-through gold |
| `Button` | `dropdown-gutter` | a small mark that shows the button opens a menu, if your Java uses `setDropdownMark(true)` | `button::part(dropdown-gutter) { opacity: 0.5; }` | makes the mark fainter |
| `Checkbox` | `mark` | the square that players tick | `checkbox::part(mark) { border-radius: 50%; }` | makes the square a circle |
| `Checkbox` | `label` | the words beside the square | `checkbox:checked::part(label) { text-decoration-line: line-through; }` | crosses the words out when it's ticked |
| `Switch` | `knob` | the handle that moves from side to side | `switch::part(knob) { border-radius: 4px; }` | makes the round handle almost square |
| `Switch` | `spacer` | the empty space that pushes the handle across. It grows when the switch is turned on | `switch::part(spacer) { transition: flex-grow 0.5s ease-out; }` | makes the handle take half a second to move |
| `Slider` | `fill` | the line to the left of the handle | `slider::part(fill) { background: gold; }` | makes it gold |
| `Slider` | `spacer` | the line to the right of the handle | `slider::part(spacer) { height: 4px; }` | makes it thinner |
| `Slider` | `thumb` | the handle | `slider::part(thumb) { border-radius: 4px; }` | makes the round handle almost square |
| `Dropdown` | `label` | the words on its button | `dropdown::part(label) { color: gold; }` | makes the words gold |
| `Dropdown` | `post-icon` | the arrow | `dropdown::part(post-icon) { color: gold; }` | makes the arrow gold |
| `Dropdown` | `menu` | the list that it opens | `dropdown::part(menu) { background: #2b2118; }` | makes the list dark brown |
| `SearchField` | `icon` | the search icon | `searchfield::part(icon) { opacity: 0.5; }` | makes the icon fainter |
| `SearchField` | `field` | the text box that players type in | `searchfield::part(field) { color: gold; }` | makes what players type gold |
| `SearchField` | `clear` | the button that clears the text | `searchfield::part(clear):hover { opacity: 0.5; }` | makes the button fainter when players point at it |
| `SearchField` | `options` | the container for anything your Java adds with `addOption(...)` | `searchfield::part(options) { margin-left: 8px; }` | leaves `8px` of space before them |

- **To make a slider's handle a different size,** change its margins and the slider's padding too. Each of them has to
  be half of the handle's width, and the margins are negative. Otherwise, the middle of the handle doesn't line up with
  the end of the line. For a `24px` handle:

```css
slider {
    padding-left: 12px;
    padding-right: 12px;
}

slider::part(thumb) {
    width: 24px;
    height: 24px;
    margin-left: -12px;
    margin-right: -12px;
}
```

- **An `ActionButton` has the type `button`.** Its icon isn't a part, because it draws the icon on the button itself.

---

## Tabs, menus and tooltips

Here's a tab, with its part outlined and its name beside it. Menus and tooltips only appear when they open, so their
parts aren't in the picture:

<img src="../../../../images/css/reference/selectors/parts/parts-tabs.webp" alt="A tab named Quests, with its label outlined and numbered" width="840">

| Element | Part | What it is | Try | What it does |
|---|---|---|---|---|
| `Tab` | `label` | its name | `tab:checked::part(label) { color: gold; }` | makes the name of the open tab gold |
| `Tab` | `pre-icon` | the icon before its name, if your Java uses `setPreIcon(...)` | `tab::part(pre-icon) { width: 16px; height: 16px; }` | makes the icon `16px` wide and tall |
| `Tab` | `close` | the button that closes it, if your Java uses `setClosable(true)` | `tab::part(close):hover { color: tomato; }` | makes the cross bright red when players point at it |
| `Menu` | `items` | the container for its options | `menu::part(items) { padding: 8px; }` | leaves `8px` of space around all the options |
| `Menu` | `scroller` | the container that scrolls when a menu is too tall | `menu::part(scroller) { max-height: 200px; }` | makes the menu scroll when its options are taller than `200px` |
| `MenuItem` | `label` | its words | `menuitem::part(label) { font-size: 18px; }` | makes the words `18px` |
| `MenuItem` | `pre-icon` | its icon or tick | `menuitem::part(pre-icon) { opacity: 0.5; }` | makes its icon or tick fainter |
| `MenuItem` | `post-icon` | the arrow or keyboard shortcut after its words, if it has one | `menuitem::part(post-icon) { color: gold; }` | makes it gold |
| `Tooltip` | `label` | its main text | `tooltip::part(label) { color: gold; }` | makes the text gold |
| `Tooltip` | `shortcut` | the keyboard shortcut beside its text, if your Java uses `setShortcut(...)` | `tooltip::part(shortcut) { color: #b8a88f; }` | makes the shortcut light brown |
| `Tooltip` | `heading` | the container for its main text and shortcut | `tooltip::part(heading) { gap: 24px; }` | leaves `24px` between them |
| `Tooltip` | `description` | the extra text below, if your Java uses `setDescription(...)` | `tooltip::part(description) { max-width: 240px; }` | starts a new line when the text is `240px` wide |
| `ItemTooltip` | `picture` | the tooltip that Minecraft draws. **Its type is `tooltip`** | `tooltip::part(picture) { opacity: 0.8; }` | makes it slightly see-through |
| `ItemTooltip` | `lines` | the container for the lines of text that CrystalGUI adds or draws. **Its type is `tooltip`** | `tooltip::part(lines) { gap: 4px; }` | leaves `4px` between the lines |

---

## Progress, charts and messages

Here are a progress bar and a radar chart, with the parts you can see outlined and named. A radar chart's web and fill
are elements you can't see, so they aren't in the picture:

<img src="../../../../images/css/reference/selectors/parts/parts-progress.webp" alt="A progress bar with its fill outlined, and a radar chart with one of its points and one of its names outlined" width="880">

| Element | Part | What it is | Try | What it does |
|---|---|---|---|---|
| `ProgressBar` | `fill` | the coloured bar that shows how much is done | `progressbar::part(fill) { background: gold; }` | makes it gold |
| `RadarChart` | `web` | an element you can't see. **Its height sets how thick the chart's lines are** | `radarchart::part(web) { height: 4px; }` | makes the lines `4px` thick |
| `RadarChart` | `fill` | another element you can't see. **Only how see-through its background is makes a difference.** Your Java chooses the colours | `radarchart::part(fill) { background-color: #ffffff40; }` | makes the coloured area more see-through |
| `RadarChart` | `point` | the dot on each line | `radarchart::part(point) { width: 14px; height: 14px; }` | makes the dots bigger |
| `RadarChart` | `axis-label` | the name at the end of each line | `radarchart::part(axis-label) { color: gold; }` | makes the names gold |
| `EmptyState` | `lines` | the container for the whole message | `emptystate::part(lines) { gap: 12px; }` | leaves `12px` between its lines |
| `EmptyState` | `heading` | the message's first line | `emptystate::part(heading) { font-weight: bold; }` | makes the first line bold |
| `EmptyState` | `line` | each of its other lines | `emptystate::part(line) { color: #b8a88f; }` | makes them light brown |
| `EmptyState` | `chord` | the keyboard shortcut in a line, if it has one | `emptystate::part(chord) { color: gold; }` | makes the shortcut gold |
| `SymbolIcon` | `completion-mark-static`, `completion-mark-final` | the small marks that show a piece of code is `static` or `final` | `symbolicon::part(completion-mark-static) { opacity: 0.5; }` | makes the `static` mark fainter |

---

## Minecraft items, entities and 3D views

Here's an item view, with its parts outlined and their names beside them. The other parts only appear in a game, or
when your Java asks for them:

<img src="../../../../images/css/reference/selectors/parts/parts-items.webp" alt="An item view showing 10 emeralds, with its icon and its overlay outlined" width="880">

| Element | Part | What it is | Try | What it does |
|---|---|---|---|---|
| `ItemView`, `ItemSlot` | `icon` | the item, and the parts in front of it | `itemview::part(icon) { opacity: 0.5; }` | makes the item and its numbers see-through |
| `ItemView`, `ItemSlot` | `overlay` | what Minecraft draws in front of the item: its count, durability bar and cooldown | `itemview::part(overlay) { opacity: 0.5; }` | makes them see-through |
| `ItemView`, `ItemSlot` | `amount` | the number that replaces the count when it's too big for one stack, such as `12.5k` | `itemslot::part(amount) { color: gold; }` | makes that number gold in an item slot |
| `ItemView`, `ItemSlot` | `chance` | the chance of getting the item, such as `25%`, if your Java sets it | `itemview::part(chance) { color: tomato; }` | makes the chance bright red |
| `ItemSlot` | `highlight` | an element in front of the item. You can only see it when players point at the slot | `itemslot:hover::part(highlight) { background: #ffd70080; }` | makes it a see-through gold |
| `ItemSlot` | `empty` | the picture in an empty slot, such as an outline of a helmet, if it has one | `itemslot::part(empty) { opacity: 0.5; }` | makes the picture fainter |
| `EntityView` | `name` | the entity's name, if your Java uses `showName().set(true)` | `entityview::part(name) { color: gold; }` | makes the name gold |
| `LabelView` | `text` | the text. **Players never see this part in Minecraft**, because Minecraft draws the text itself | `labelview::part(text) { color: gold; }` | makes the text gold anywhere else that your app runs |
| `SceneView` | `hover` | an element you can't see. **Its outline is used for whatever players point at**, such as a block | `sceneview::part(hover) { outline: 2px solid gold; }` | makes that outline gold |
| `SceneView` | `selection` | works in the same way, for what players have selected | `sceneview::part(selection) { outline: 3px solid gold; }` | makes that outline gold, and `3px` thick |
| `SceneView` | `preview`, `removal` | work in the same way, but **only for the outline's colour**. `preview` is for what a tool will add, and `removal` is for what it will remove | `sceneview::part(preview) { outline: 2px solid gold; }` | makes the outline of what will be added gold |
| `SceneView` | `marquee` | the rectangle that a tool can show while players drag across the view | `sceneview::part(marquee) { background-color: #ffd70040; }` | fills it with a see-through gold |
| `SceneView` | `camera` | an element you can't see. **Its `transition` sets how the view moves**, such as when your Java moves it to show a whole scene | `sceneview::part(camera) { transition: all 1s ease-out; }` | makes the view take one second to move |
| `SceneView` | `cycle` | an element you can't see. **The time in its `transition`** sets how long each block is shown, when one position shows several blocks in turn | `sceneview::part(cycle) { transition: all 2s linear; }` | shows each block for 2 seconds |

---

## Scrolling and dragging

`ListView`, `TreeView`, `TableView`, `TextEditor` and `ConfiguratorPanel` all extend `ScrollerView`, so they have its
parts too. Use each element's own type, such as `listview::part(corner)`. Each scrollbar is an element of its own,
called a `Scroller`. Its type is `scroller`.

Here's a scroller view with more text than fits, with its scrollbar and the scrollbar's thumb outlined and named:

<img src="../../../../images/css/reference/selectors/parts/parts-scrolling.webp" alt="A scroller view with a list of quests that doesn't fit, with its scrollbar and the scrollbar's thumb outlined" width="880">

| Element | Part | What it is | Try | What it does |
|---|---|---|---|---|
| `ScrollerView` | `v-scroller` | the scrollbar on the right | `scrollerview::part(v-scroller) { width: 8px; }` | makes it `8px` wide |
| `ScrollerView` | `h-scroller` | the scrollbar along the bottom | `scrollerview::part(h-scroller) { height: 8px; }` | makes it `8px` tall |
| `ScrollerView` | `corner` | the square where the two scrollbars meet | `scrollerview::part(corner) { background: #1b140e; }` | makes it very dark brown |
| `Scroller` | `thumb` | the handle that players drag | `scroller::part(thumb) { background: #d9a93f; }` | makes it gold |
| `Scroller` | `track` | the line it moves along | `scroller::part(track) { background: #1b140e; }` | makes the line very dark brown |
| `Scroller` | `head`, `tail` | the buttons at each end. They're hidden until your CSS shows them. `head` scrolls up or left, and `tail` scrolls down or right | `scroller::part(head), scroller::part(tail) { display: flex; }` | shows both buttons |
| `Scroller` in a `TextEditor` | `error-stripe-error`, `error-stripe-warning`, `error-stripe-information` | the marks on its scrollbar that show where each error, warning or note is | `scroller::part(error-stripe-error) { background: tomato; }` | makes the marks for errors bright red |
| `DragGhost` | `label` | the words that follow the mouse while players drag | `dragghost::part(label) { color: gold; }` | makes the words gold |
| `DragGhost` | `pre-icon` | the icon before those words, if it has one | `dragghost::part(pre-icon) { opacity: 0.5; }` | makes the icon fainter |

---

## Parts that can have their own states

Players can point at these parts on their own, so each one can have its own `:hover` and `:active`. **To use a state
like that, put it after the part:**

| Element | Parts | An example |
|---|---|---|
| `Tab` | `close` | `tab::part(close):hover` |
| `SearchField` | `field`, `clear` and `options` | `searchfield::part(clear):active` |
| `RadarChart` | `point` | `radarchart::part(point):hover` |
| `Dropdown` | `menu` | `dropdown::part(menu):hover` |
| `Menu` | `scroller` and `items` | `menu::part(items):hover` |
| `ScrollerView`, and the elements that extend it | `v-scroller`, `h-scroller` and `corner` | `scrollerview::part(v-scroller):hover` |
| `Scroller` | `head`, `track`, `thumb`, `tail`, and a text editor's marks | `scroller::part(thumb):active` |

- **Two of them can have other states.** A search field's `field` is a text box, so it has the same states as one, such
  as `searchfield::part(field):focus`. A dropdown's `menu` has `:open` and `:popover-open` while the list is
  open, so you can use `dropdown::part(menu):open`.
- **Players can't point at the other parts on their own.** To change them when players point at their element or press
  it, put the state before `::part()`, as in `slider:hover::part(thumb)`.
