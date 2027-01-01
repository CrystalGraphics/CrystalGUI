# CrystalGUI Widgets

> Reference for `widget/`, in three tiers a build checks (`LayeringTest`): `control`, `display`, `text` and `scroll`
> name nothing above them; `overlay`, `layout` and `dnd` name only those and each other; everything else
> (`collection`, `composite`, `config`, `canvas`, `scene`, `surface`, `graph`, `texteditor`) may name any widget. **A widget's
> tier is what it composes**, not what it is: `Dropdown` holds a `Menu`, so it cannot be in `control`.
>
> Companions: `CGUI_STYLE_RENDER_PIPELINE.md` (the cascade and painting), `CGUI_SERVER_AND_SERIALIZATION.md` (how
> state travels).

## 0. Conventions — read this before writing a widget

### A widget declares that its structure is fixed

`refusePublicChildren()`, in the constructor every other one chains through. It is a promise, not derived from slots:
an unslotted light child is legal.

| Accepts children | How you put content in it |
|---|---|
| `UINode` | `append` |
| `ScrollerView` | `append`: it is the viewport, through its slot |
| `SplitView` | `first()` / `second()`, or `first(content)` / `second(content)` |
| `TabView` | never directly: `addTab(label).content()` |

Give a new widget a named accessor for its content rather than opening its tree.

### Structure is a shadow tree; a caller's content needs a slot

`attachShadow()` plus `appendStructural`, each part named for `::part(name)` (`mark`, `thumb`, …).

- **A widget that takes content gives its slot a home**: a light child of a shadow host with no default slot has no
  box and no paint, and nothing reports it.
- **The slot must be told to fill**: `align-items: stretch` on the host reaches the slot and stops there.

### A widget hosts a shadow tree only if nothing reaches through its structure

`::part()` cannot name a part under a part, a tag under a part, or a nested widget's part. A subclass cannot un-shadow
its parent (`Dropdown extends Button`), so decide the base class first. What a shadow tree buys is the slot: a
caller's content cannot land among the widget's parts.

### A pseudo-class after `::part()` describes the part, not the host

`dropdown::part(menu):open` asks whether the menu is open.

### A subclass inherits its parent's `Name` unless given its own

A widget meant to be extended takes a **protected `(Name, ...)` constructor**. Decide: pass the supertype's `NAME`
and add a class to share its look, or declare your own.

### A widget that paints its own content must be `Measurable`

`TextField` draws its glyphs and has no children, so without a measure it lays out zero-high under a theme that does
not size it.

### A widget states how small it can get

A window is never resized below its content's needs (Windows' `WM_GETMINMAXINFO`). `WindowFrame.minimumSize` is its
caption and borders plus `LayoutMinimum.of(content)`, never under the sheet's `min-width`/`min-height`; a drag, the
keyboard's Size mode, `resizeTo`, a snap and a restore all stop there. A smaller work area wins, and the content
scrolls.

```css
.my-app-root { min-width: 400px; min-height: 270px; }   /* the common case: stated in the sheet */
```

```java
class Board extends UIElement implements MinimumSize {  // a floor that depends on what is open inside
    public float minimumSize(boolean vertical) { return SplitView.minimumOf(inner, vertical); }
}
```

`LayoutMinimum` folds content that states neither: a flex container's children summed along its main axis with gaps,
the largest across it, inside padding and border; a child that neither grows nor shrinks at its laid-out size; text at
its line height and as wide as its longest word (its whole line under `white-space: nowrap`, nothing with
`text-overflow: ellipsis`). A box that scrolls or clips forces nothing.

A window's content fills its width as a page does (`ScrollerView.setFitsCrossAxis`), wrapping what may wrap. Overflow
under half a pixel is none (`Box.maxScrollLeft`).

### A listener on a shadow host can never see its own parts

`event.getTarget()` is retargeted to the host. Attach inside the shadow tree and `stopPropagation()` there.

### A widget's CSS identity is its tag, not its Java supertype

`Dropdown`, `MenuItem` and `Tab` extend `Button`, and `button { … }` matches none of them. When you subclass, extend
the selector list or give it its own block; doing neither gives an unstyled control.

### No sizes, no timings, no colours in Java

Widgets write structure and state; the user-agent sheet gives geometry, a theme gives appearance. `Switch`'s knob is a
`transition` in CSS, not a Java tween. Widget baseline styling goes in at `DEFAULT` origin:

```java
StyleGroup.defaultPipeline(getStyle().getLayoutGroup(), l -> l.flexDirection(FlexDirection.ROW));
StyleGroup.importantPipeline(getStyle().getGeneralGroup(), g -> g.display(NONE));  // the rare opposite
```

`importantPipeline` is for state no sheet may override (`Tab` hides a deselected pane so).

### Pseudo-classes come from getters

| Selector | Method |
|---|---|
| `:enabled` / `:disabled` | `isEnabled()` |
| `:checked` | `isChecked()` |
| `:blank` | `isBlank()` |
| `:occluded` | `isOccluded()`: behind something in a 3D view (`SceneMarker`) |
| `:invalid` | `isInvalid()` |
| `:hover` | `isHovered()` |
| `:active` | `isPressed()` |
| `:focus` | `isFocused()` |
| `:focus-visible` | `isFocusVisible()` |
| `:focus-within` | `isFocusWithin()` |
| `:read-write` / `:read-only` | `isReadWrite()`: `TextField` while enabled, `TextEditor` while enabled and not read-only. Every other element is `:read-only` |
| `:placeholder-shown` | `isPlaceholderShown()`: an empty `TextField` with a hint, with or without focus |
| `:indeterminate` | `isIndeterminate()`: a `ProgressBar` with no known progress |
| `:valid` | `checksInput() && !isInvalid()`: only `TextField` and `TextControl` check what's entered |
| `:open` | `matchesOpen()`, which is `isOpen()` unless the element shows its open look later, as a `Popover` does |
| `:popover-open` | `isPopoverOpen()`: a `Popover`, menu or dropdown menu, from its first frame with a box |
| `:modal` | `isModal()`: a `Dialog` opened with `showModal()` |
| `:root` | `isRoot()`: the top of a tree |
| `:state(name)` | `setState(name, on)`: a state of the widget's own, or of a piece it made, such as `:state(loading)` |

Override the getter to get the pseudo-class (`Tab.isChecked()` is all of `tab:checked`). `:focus-visible` is true for
keyboard and programmatic focus, false after a click, except on text inputs (`consumesTextInput()`). Names resolve
through `PseudoClasses.lookup`.

**When the answer changes, say so once**: `invalidateStateMatch(PseudoClasses.X)` re-matches what a rule reaches through
that state, and nothing else. Call it when the value flips, never on every update: a `ProgressBar` re-matched on every
change of progress until it signalled only entering and leaving `:indeterminate`. **Never `forceState` for a look the
widget needs**, which is the player's, for a devtools panel: a `Popover` that forced `:open` lost its preview look
whenever a player cleared it. Give the widget its own state, as `Popover.matchesOpen()` does.

### A surface that owns a caret says so — `setRetainsFocus`

A press finding no click-focusable ancestor clears focus (Blink's `HandleMouseFocus`). For a widget built around one
field that leaves the window with no focus owner:

```java
popup.setRetainsFocus(true);   // a press on scenery in here leaves the caret where it is
```

Subtree-wide, deferring to anything click-focusable inside (a `ListView` row still takes its press). Focus is
assigned before dispatch, so `preventDefault()` cannot do this. Hand focus back with `requestPointerFocus`, never
`requestFocus`, which scrolls its target into view.

### Listeners, hooks, tags

- **`onMouseDown.connect(press -> …)`** hears an event on the element and on anything inside it. Reach for it first: it
  answers a `Connection`.
- **`attachListener(l, capture, bubble)` always subscribes the target phase**; the booleans are additive.
- **Per-frame work is a `FrameScheduler` hook owned by the node** (`document.scheduler()`), stopping when it leaves the
  tree (`Scroller`'s press-and-hold, `ScrollerView`, `TextField`'s caret blink).
- **Anything reading geometry uses `afterLayout`**: an ordinary hook runs before this frame's layout.
- **Declare the tag** as a `NAME` constant and register it from a `NodeKinds` service (`UIElementRegistry.bootstrap()`
  runs them). Without it the widget has no `tagName()`, no type selector, and cannot be serialized.
- **Say what a tree calls it and draws for it** with a `KindInfo` at registration:

  ```java
  UIElementRegistry.register(MachineGauge.NAME, MachineGauge::new, CONTRACT,
          KindInfo.named("Machine Gauge").glyph(GlyphRole.CONTROL));   // ships mymod:elements/machinegauge.svg

  KindInfo.named("Heat Field").glyphOf(Slider.NAME);                   // draws the slider's glyph and role
  KindInfo.named("Reactor").glyph("mymod:machines/reactor", GlyphRole.COLLECTION);   // a file named otherwise
  ```

  | Your kind declares | The row draws |
  |---|---|
  | a glyph | it: a 16-unit SVG in `currentColor`, tinted by the role's `--kind-glyph-*` token |
  | nothing, and extends a kind that has one | that kind's glyph, under your class name split at capitals |
  | nothing, and lays out children | its layout from computed style (column, row, wrap, grid), or a frame while empty |
  | nothing else | a diamond tinted as an addon, saying *Your Name · yourmod* |

  Declaring a glyph without shipping its file draws nothing.
- **Say where the builder's Library files it, what its card shows and what placing inserts**, in the same `KindInfo`.
  A kind declaring nothing is listed under its namespace, its card drawing what the factory builds:

  ```java
  KindInfo.named("Machine Gauge").inCategory("Machines/Gauges")      // a path nests; mymod's folder otherwise
          .synonyms("dial", "meter").describedAs("A needle over a scale.")
          .starter(() -> new MachineGauge().setValue(40))             // what a drop or double-click inserts
          .preview(Preview.sample(() -> new MachineGauge().setValue(70)).width(80));   // what its card draws

  KindInfo.named("Reactor").preview(Preview.picture("icon(\"mymod:reactor\")"));   // cannot be shown live
  KindInfo.hidden();                                                  // a part, never listed
  ```

  A category is a `/`-separated path, as is a user's Library group (`Mine/Buttons`; **New Group Inside…**; renaming
  or deleting carries subgroups). The shipped categories follow Unity's UI Builder (`Forms` into Numeric, Text,
  Choice, Composite, Value and Structure; `Controls`; `Layout`; `Starters/<folder>`).

  | Supplier | Used by | Defaults to |
  |---|---|---|
  | the factory | a decode, and everything below when nothing else is declared | — |
  | `starter` | placing the kind: the Library, the Hierarchy's New ▸ | the factory |
  | `Preview.sample` | the card only, never placed | the starter |

  A sample's `width` is its logical layout width before the card scales it (a row-filling control needs one);
  `whole()` shrinks it whole; `atCardWidth()` lays it out at the card's width. A look needing a state nothing is in
  uses `presentInline()` (popovers, menus, dialogs, tooltips) or `presentFocused()` (a text field). The shipped
  samples are `widget.WidgetSamples`, styled by `apps/samples.css`.
- **State a server sends or a client reports is declared on a `WidgetContract`**
  (`CGUI_BUILDING_UIS.md` § 7, `CGUI_SERVER_AND_SERIALIZATION.md` § 2).

### Binding a slot — one contract for every widget

A widget's value is a **slot** it declares, a `State` constant (`Button.TEXT`, `Checkbox.CHECKED`, `Slider.VALUE`,
`TextField.VALUE`, `UIText.TEXT`, `ItemView.ITEMS`), and any of them binds to a `Property` the same way:

```java
label.bind(UIText.TEXT, player.name);                                   // follows the property
volume.bindBidirectional(Slider.VALUE, settings.volume.editedIn(history)); // and writes what the user does
name.bindBidirectional(TextField.VALUE,
        Property.of("").refusedBy(v -> v.isBlank() ? "A name is required" : null));
```

- One-way follows while the element is in a document: an announced change at once, a polled property after layout.
- Two-way offers what the widget reports (`notifyStateChanged`, or the slot's own property for a `backedBy` slot).
  A press to its release is one step of the property's history: a slider drag undoes in one.
- A value the property refuses keeps the property as it was; the control is `:invalid` (`Attribute.INVALID` holds
  the reason, shown as its tooltip) until an accepted edit.
- A slot its contract does not declare throws. A config control binds its typed value with `ValueControl.bind`
  (or `ConfigControls.bound`), which keeps a field holding an edit from being overwritten.
- A new widget gets binding by declaring its state as a `State` in its contract and calling `notifyStateChanged()`
  whenever it changes; a widget whose value already is a property names it with `.backedBy(w -> w.value)`.

## 1. `Button`

```java
Button b = new Button("Click me");
b.attachListener(() -> count++);        // or: b.onPressed
b.setText("Now this");
b.setPreIcon(icon);  b.setPostIcon(null);   // null clears
b.setEnabled(false);                        // inherited from UINode
```

Activates on press-then-release over the same element (dragging off cancels), and on Space/Enter when focused. Plays
`button_click` through `CgSounds.play2D`, silent where the host has none. A click on what is appended to it, such as a
picture, presses it too, unless that can take focus itself: `button.append(new SvgElement("…"))`.

- Tag `button` · parts `pre-icon`, `post-icon` · pseudo `:hover :active :focus :focus-visible :disabled`
- Scene: `cgui-gallery` (Button page)

A button that opens a menu wears IntelliJ's dropdown gutter, drawn by the user-agent sheet, unhittable; the press is
still yours:

```java
eye.setDropdownMark(true);    // button::part(dropdown-gutter), and :state(dropdown-mark) on the button
```

### `ActionButton` — a command or a menu, as an icon (`widget.composite`)

IntelliJ's `ActionButton`: a `Button` by tag with `:state(action)`, not a focus stop.

```java
ActionButton.command(TreeViewCommands.COLLAPSE_ALL)          // runs a command
        .icon("crystalgui:actions/collapse-all")
        .context(tree);                                       // what it resolves against

ActionButton.menu("New File or Directory…", MenuId.EXPLORER_NEW)   // drops a menu down, gutter and all
        .icon("crystalgui:actions/add")
        .context(tree);

expand.hint(TreeViewCommands.EXPAND_ALL, "Press {} to expand all nodes");   // second tooltip line

ActionButton.command(TOGGLE_ROWS).icon("crystalgui:actions/view-rows")   // "Show as Rows"
        .whenToggled("crystalgui:actions/view-cards", "Show as Cards");  // while the command is toggled
```

- The tooltip is IntelliJ's help tooltip: the command's label, its live chord (`Tooltip.setShortcut`) and the
  description or hint (`Tooltip.setDescription`), after the `tooltip.delayed` delay. `tooltip()` is the observable.
- A command button greys while its command is disabled, re-asked four times a second in a tree.
- A menu button's second press closes its menu.
- `whenToggled` shows what a press switches to, flipping on the press.
- Name the `context` whenever the button sits away from what it acts on; `context(Supplier)` for content replaced
  under it.
- Consumers: every tool window's title line (`TitleActionsContributor`) and its ⋮.

### Drawn as a picture — for a Library card or a style guide

A widget whose look needs a state nothing is in draws it without entering it: nothing is promoted, focused or made
modal, so never `show` one presented this way. Samples are per kind in `widget.WidgetSamples`, styled by
`apps/samples.css`.

```java
new TextField().setPlaceholder("Type here").presentFocused();   // caret, placeholder and :focus, no focus
menu.presentInline();                                           // Popover, Menu, Dialog, Tooltip: open, in flow
```

### A search box over a tree — `SearchTree` (`widget.composite`)

A box that filters while the caret stays in it, a categorised tree for a blank query and a ranked flat list
otherwise, arrows and Enter driving the list. `CreateMenu` wraps one; the builder's Library embeds one.

```java
SearchTree<Row, Kind> search = new SearchTree<>();
search.setRows(rows);                       // roots(query), children, label, isCategory, payload
search.onChosen.connect(kind -> place(kind));
```

A row draws an icon when `Rows.icon(node)` names one, wearing `Rows.iconClass(node)` (`.search-entry-icon`); a category
row never does.

### A searchable popover — `CreateMenu` (`widget.composite`)

`SearchTree` under a draggable title, over a footer. Every one looks alike (Insert, Insert Node, Add property): the
look is keyed on `:state(create-menu)`, which its constructor sets.

```java
final class ThingMenu extends CreateMenu<Row, Thing> {
    ThingMenu() {
        super(NAME, "Add Thing");
        setRows(rows);
        setHints("↑↓ to choose · Enter to add · Esc to close");   // the footer's resting line
        treeView().onSelectionChanged.connect(i -> setFooterText(describeHighlighted()));
    }
}
```

`setFooterText(null)` restores the hints. Rows are 40 px, set from Java: a virtualised row's height is the view's, and
a sheet `height` on `.search-entry` breaks the tree.

### A surface's Add menu — `InsertMenu` (`widget.surface.insert`)

Every registered `InsertSource`'s offers, searchable, opened at a world point (Blender's Shift+A). Browsing groups by
`path()`; a query ranks label, synonyms and path and skips `browsingOnly()` offers. The footer describes the
highlighted offer.

```java
surface.registerInsertSource(() -> offers);          // Insertable: label, path, synonyms, description, icon, insert
InsertMenu menu = surface.openInsertMenu(worldX, worldY);
menu.header().append(placementLine);                 // a consumer's band above the search
menu.showHeader(true);
menu.onCycle.connect(step -> placement.cycle(step)); // Tab / Shift+Tab in the search box
```

- `onCycle` takes Tab only while something is connected; the header is hidden until `showHeader(true)`.
- The UI builder's consumer is `BuilderInsert`: Shift+Space under the selection, right-click on blank page, *Insert…*
  on a node's menu.

### A kind drawn as itself — `PreviewCard` (`app.uibuilder.library`)

A Library card: the kind's sample in a shadow root wearing the window's sheets, fitted into a tile under a square
scissor, its name below. Samples build a few per frame through `PreviewBuilds`; until then a card shows the glyph.

A **starter** is a snippet of several nodes, first under *Starters*; `LibraryStarters` declares each as a
`LibraryCatalog.Entry` over a shipped `.cgui`:

```java
LibraryCatalog.Entry card = LibraryStarters.CARD;   // id "starter:crystalgui:uibuilder/starters/card"
card.kind();                                        // null: a starter is no one kind, so it joins no user group
card.build();                                       // a fresh tree of the snippet each call
```

### Row height and indent — the sheet's

A list places its rows itself, so it reads their height from a variable on the list, not from the row:

```css
.project-tree {
    --list-row-height: 32px;   /* any ListView, TreeView or TableView; 28px unless set */
    --tree-indent: 20px;       /* a TreeView's indent per level; 24px unless set */
}
```

A `height` on the row does nothing. `setItemHeight`, `setSizeStrategy` and `setIndentPerDepth` overrule the sheet, for
rows whose size the program works out; `onRowHeightChanged` is for something sized by its rows, as a popup is.

### Keeping rows realised — `ListView.setOverscan`

A list realises the viewport plus two rows each side. One with few, costly rows keeps them: `tree.setOverscan(64)`.
Off-screen rows are culled from paint.

## 2. `Checkbox` + `CheckboxGroup`

```java
Checkbox c = new Checkbox("Enable thing");
c.setChecked(true);
c.attachListener(checked -> …);         // or: c.onCheckedChanged

CheckboxGroup group = new CheckboxGroup().allowEmpty(false);
c.setGroup(group);                      // normal usage — not group.register(c)
Checkbox current = group.getCurrent();
```

`CheckboxGroup` is a plain object, not a node. `allowEmpty(false)` gives radio semantics. The box is `::part(mark)` and the tick
`::part(tick)`, an `svg` path the sheet draws in and out by its stroke.

- Tag `checkbox` · parts `mark`, `tick`, `label` · pseudo `:checked :hover :active :focus :focus-visible :disabled`
- Scene: `cgui-gallery` (Checkbox page)

## 3. `Switch`

```java
Switch s = new Switch();
s.setChecked(true);
s.attachListener(checked -> …);         // or: s.onCheckedChanged
```

The knob slides by animating an invisible spacer's `flex-grow`; all timing is CSS.

- Tag `switch` · parts `spacer`, `knob` · pseudo `:checked :hover :active :focus :focus-visible :disabled`
- Scene: `cgui-gallery` (Switch page)

## 4. `Slider`

```java
Slider sl = new Slider();
sl.setRange(0, 100).setStep(5).setValue(40);   // step 0 = continuous
sl.attachListener(v -> …);                     // or: sl.onValueChanged
float f = sl.getFraction();                    // 0..1
```

Drag by delta, click to jump, Left/Right, Home/End, the wheel. Focus policy `CLICK`.

- Tag `slider` · parts `fill`, `thumb`, `spacer` · pseudo `:hover :active :focus :focus-visible :disabled`
- Scene: `cgui-gallery` (Slider page)

## 5. `TextField`

```java
TextField t = new TextField();

// 1. raw box contents
t.setText("abc");  t.getText();

// 2. published value — Property<String>, the thing you bind
t.value;  t.getValue();
t.bind(TextField.VALUE, model);  t.bindBidirectional(TextField.VALUE, model);
t.setUpdateMode(UpdateMode.IMMEDIATE);   // default is ON_COMMIT (Enter or blur)
t.onSubmit;                              // fired on Enter
boolean ok = t.commit();                 // clamps + reverts if invalid

// 3. validation, in two tiers
t.setMode(Mode.INTEGER).setRange(-50, 50).setStep(5);   // auto-derives a char filter
t.setCharPattern("[0-9]");               // per-keystroke: rejects outright
t.setCharFilter(ch -> …);
t.setPattern("\\w+");                    // whole-text: marks :invalid, still editable
t.setTextValidator(s -> …);
```

- **A char filter refuses what could never be valid; a text validator flags what is not yet valid** but must be
  typable on the way (`-` before `-5`).
- `Mode` is `STRING | INTEGER | LONG | FLOAT | DOUBLE`; a range narrows the derived filter (`0..100` drops `-`).
- Caret blink (`setCaretBlinkSeconds`, `isCaretVisible`), selection (`selectAll`, `clearSelection`,
  `getSelectedText`, `getSelectionStart/End`), paste from the client thread's clipboard, wheel steps
  (`stepBy(notches)`), Escape reverts.
- Styled by `color`, `font-size`, `font-family`, `line-height` (its height without one of its own; its capitals and digits are centred whatever the font), `caret-width`,
  `::selection`'s `background-color` and `color`. The caret and selection band are `ascender + descender` tall; the selection paints only while
  focused (`CGUI_STYLE_RENDER_PIPELINE.md` §8c).

**Input-method composition** (Japanese, Chinese, Korean): a host reports a run in progress through
`Input.consumeComposition(text, caret)`; the field shows it underlined, replacing it on each update, and the committed
characters arrive as ordinary typing. `textInputArea()` answers the caret's box in surface pixels for the candidate
list. `TextEditor` does the same through `::highlight(ime-composition)`. Only Minecraft 26.3 (SDL3) reports a
composition; elsewhere the OS draws it.

```java
// a host with a composing input method -- Minecraft 26.3's, from CrystalGraphics' screen (ScreensModern)
document.input().consumeComposition(preedit.fullText(), preedit.caretPosition());
float[] caret = document.input().textInputArea();   // {x, y, w, h}, or null
```

**Discord's emoji shortcodes**, on by default (`EmojiShortcodeTyping`, names from `CgEmojiShortcodes`): `:so` lists matching
emoji under the caret, the first chosen, and Enter or Tab takes it; the arrows choose another, Escape closes. A typed
`:sob:` becomes 😭 as its closing colon goes in, and `:thumbsup::skin-tone-3:` a thumbs up in that tone. The picker's
saved skin tone applies to the list and the closing colon too, and a tone typed wins. A shortcode starts
at the text's start or after anything but a letter, digit, `_` or `:`, so `12:30` and `a:hover` open nothing; only typing
converts, never a paste. A field with a suggestion list of its own turns it off, as `TextControl` and `ClassChips` do:

```java
search.setEmojiShortcodes(false);   // where :hover is a query, not an emoji
```

`TextEditor` takes them too: anywhere in plain text, and in a code language only inside a comment, as its grammar
reports one, so `:root` and `a ? b : c` stay code. Its list opens under the shortcode, and
`editor.setEmojiShortcodes(false)` turns them off. Another text widget gets them by handing `EmojiShortcodeTyping` a `Host`.

**The emoji picker** (`EmojiPicker`, in `widget.composite.emoji` beside the shortcodes) browses every emoji in Discord's
categories and order, with a search ranked as the shortcodes are. A press on an emoji, or Enter on a search, types it
at the caret. It opens three ways, wherever emoji may be typed (in the editor, as for shortcodes):

- `Mod+E`, the command `edit.emoji` (`EmojiCommands`), which finds the picker through `UiDataKeys.EMOJI_PICKER`;
- **Emoji…** in the right-click menu the field and the editor now have, after Cut, Copy and Paste;
- a 😀 button inside a field's right edge, off by default, for a chat box:

```java
new TextField().setEmojiButton(true);   // the button toggles the picker; Mod+E and the menu work without it
```

A press back in the field, Escape or a press outside closes it, and focus returns to the field.

It is laid out as Discord's, at a quarter over Discord's sizes, in the theme's colours (`widgets/emoji-picker.css`; the class constants are on
`EmojiPicker`): a search box and skin tone button, a category rail whose mark follows the category in view, a grid whose
headings fold their category and stick to the top, and a footer naming the emoji under the pointer. The rail's marks are
`ui/icons/emoji/`, chosen by `__category-<id>__`.
Its emoji are drawn in its `font-family`, so a rule on `popover:state(emoji-picker)` gives it another emoji font
(`CGUI_STYLE_RENDER_PIPELINE.md` §8c′).
On the rail, a line sets the player's two categories and the packs' off from Discord's.
A pack's icon is rounded, and the footer says which pack a pack emoji is from, its icon at the right.

**What it remembers** (`EmojiMemory`, in `emoji.json` beside the settings): favourites, uses and the skin tone.

- **Favourites** is the first category, in the order added, at most 250.
- **Frequently Used** is next, at most 42, ranked as Discord's: an emoji's total uses times how lately its last ten were
  (100 within 3 days, then 70, 50, 30 and 10 out to 80 days, then 1). A new player is listed Discord's ten starters.
- A use is an emoji picked, taken from the shortcode list, or written by a closing colon. Pasting counts nothing.
- The shortcode list and the picker's search rank by how well a name matches times the weights of the emoji's last ten
  uses over 100 (never under 1), as Discord's. A skin tone's uses count for its emoji.
- Either category is left out while empty, and a pack's emoji while its pack is not loaded.
- A right press on an emoji offers **Favourite Emoji** and **Copy Emoji** (`emoji.favourite`, `emoji.copy`; the menu has
  the class `EmojiPicker.MENU_CLASS`).

```java
EmojiMemory.used("😭");                              // for an app that writes emoji its own way
EmojiMemory.setFavourite("<pakacord:kek>", true);
```

**Pack emoji** (CrystalGraphics' `CgEmojiPacks`: a mod's `assets/<namespace>/ui/emoji/`, or a zip or folder the player
drops in `<game>/crystalgraphics/emoji/`) are written `<namespace:name>` in a string, draw as their picture in any
`UIText` and `TextField`, and a field treats each as one character: copy takes the written form. The picker has a section
per pack above Discord's; the shortcode list ranks them among Discord's, and a closed `:name:` writes the token (Discord's name
wins over a pack's; a name two packs share is `name~1` for the second). `TextEditor` does the same: pictures draw in
every language and are one character to the caret, its picker lists the packs anywhere, and `:name:` works where its
shortcodes do (plain text, a comment).

A pack's picture is PNG, APNG, JPEG, GIF or WebP within Discord's limits, 128x128 and 256 KiB, and an animated
one plays wherever text draws it (`CgGraphicsSettings.ANIMATE_PICTURES` stills it).

```java
field.setText("gg <pakacord:kek>");            // shows the picture
new UIText(line).setEmojiPictures(false);       // shows it as written
editor.setEmojiPictures(false);                 // the same, for reading and editing the tokens
```

The picker and the shortcode list are one size whatever the application is zoomed to (`Popover.ignoresPageZoom`, §11b).

- Tag `textfield` · pseudo `:blank :invalid :hover :active :focus :focus-visible :disabled`
- Scene: `cgui-gallery` (TextField page)

## 6. `UIText`

```java
UIText t = new UIText("hello");
t.setText("world");
t.bind(UIText.TEXT, someProperty);      // or: t.text  (Property<String>)
```

**It sizes itself at `IMPORTANT` origin**, so CSS cannot give a bare `UIText` a width: wrap it in a fixed-width slot
for aligned columns.

```java
UINode slot = new UINode().layout(l -> l.width(116));
slot.append(new UIText("label"));
```

- Reads `color`, `font-size`, `font-family`, `text-align`, and `text-offset` (a paint-time nudge, after the wrap width
  is read; percentages per axis of its own box). Wraps at the font's own metrics, not a set `line-height`.
- **Draws text outlines**: `stroke-color`, `stroke-width`, `stroke-align`, `paint-order` (`CGUI_STYLE_RENDER_PIPELINE.md` §8d).

  ```css
  text { stroke: #0B5D8F; stroke-width: 2px; }          /* outline outside the letterform */
  text { stroke: #0B5D8F; stroke-align: inset; }        /* 1px, inside it */
  text { stroke: #FFF; fill-color: transparent; }       /* hollow */
  ```

  A round, outside colour stroke under a fill draws at any width; any other caps at **0.131em** for most faces and
  **0.056em** for a dense-script face, clamped silently (`UIText.maxStrokeWidthEm()` says which). CSS Fill and
  Stroke 3's `stroke-*` list draws under it, the first on top (`CGUI_STYLE_RENDER_PIPELINE.md` §8d). A stroked label
  stays on the distance-field tier down to 7 px (wide band)
  or 15 px (narrow), below which the outline is dropped. An `inset` or `center` stroke closes thin joints: geometry.
- **`font-size` on a wrapper does not reach a widget's label**: the user-agent `* { font-size: 10 }` is a candidate on
  every element. Put it on the element that draws, or the `::part()`.

- Tag `text` · no shadow parts
- Scenes: `cgui-text` (wrapping, font fallback, live binding), `cgui-gallery`

### Selecting text across elements (`ui.service.TextSelection`)

One selection per document, over any text `user-select` allows. The built-in CSS turns it off on the whole app
(`:root { user-select: none; }`), so a view that is read says so; a page (`htmlview`) is `contain` already.

```css
.log-line { user-select: text; }
.message  { user-select: contain; }   /* a drag that starts here stays here */
```

```java
document.selection().selectAll(panel);
String copied = document.selection().text();
document.selection().onChanged.connect(this::showQuoteButton);
page.events.getGroup(CopyEvent.class).connect(event -> event.setText(event.text() + "\n\nFrom the wiki"));
```

- `::selection` colours it: `background-color`, `color`, `text-shadow`, `text-decoration`.
- Drag, double and triple click, Shift+click, the arrow keys, Ctrl+A, Ctrl+C and the right-click menu come with it.
- A widget that draws its own text takes part by implementing `SelectableText`.
- A listener on the document sees a shadow host, not the element inside it: hit-test the pointer for the real one.

The highlight is the theme's `--text-selection-bg` behind the text's own colour. An HTML page with no `::selection`
rule of its own is highlighted as a browser does it, blue behind white letters: `--page-selection: on`, set by
`html/html.css` and off again for a Markdown preview.

### Copy and paste (`ui.service.UiClipboard`)

Text, HTML and files cross to other programs; any other type stays in the app unless a `TransferFormat` is registered
for it. A widget's cut, copy and paste go through the clipboard so that listeners and providers get a say:

```java
UiClipboard.process().copy(this, selected());                      // a CopyEvent first
UiClipboard.process().cut(this, selected(), this::deleteSelection); // a CutEvent first
UiClipboard.process().paste(this, this::insert);                   // PasteEvent, providers, then the text

UiClipboard.process().put(TransferData.of(new TransferHtml("<b>Five</b>"), "Five"));
UiClipboard.process().read(TransferFiles.class).then(files -> { if (files != null) add(files.files()); });

TransferProvider.of(TransferFiles.class, "Attach files", files -> attach(files.files())).on(chat);
```

- A provider on an element takes what is pasted on it or inside it, instead of the widget's own paste.
- Never call `CgClipboard` from a widget: the listeners and providers are skipped, and it is the wrong thread.
- How much reaches other programs depends on the host's toolkit; one that only carries text keeps the text form.

### Drops

A provider taken with `on(...)` answers a drag as well as a paste, and marks the element `:state(drop-target)` while
one it would take is over it. For anything else, `DragEvent.Over` accepts with `preventDefault()` and `Drop` takes it:

```java
TransferProvider.of(TransferFiles.class, "Attach files", files -> attach(files.files())).on(chat);   // paste and drop
TransferProvider.of(TransferFiles.class, "Add pictures", files -> add(files.files()))
        .only(files -> allPictures(files.files()))                  // other drops go to what is around it
        .on(gallery);

field.events.getGroup(DragEvent.Drop.class).connect(event -> {
    if (event.isDefaultPrevented()) return;                        // something inside took it
    event.preventDefault();
    UiClipboard.process().drop(field, event.getPayload(), field::insert);   // providers, then the text
});
```

- A drag from another program is an ordinary `DragEvent` whose payload is an `ExternalDrag`; read it with
  `TransferData.find(payload, TransferFiles.class)` as you would any payload.
- It arrives only on a host with a desktop library (`CgDragDrop`); elsewhere nothing is dragged in.
- A `TextEditor` writes what comes from outside; a drag from the app itself needs Shift, and is otherwise left to
  whatever opens it.
- `TextField`, `TextEditor`, the project tree and the config kit's picture and file fields take drops already.

## 6b. `EmptyState` — what a vacant panel says (`widget.display`)

A heading and short lines over the middle of a panel (IntelliJ's `StatusText`). It never wraps: a narrow panel clips
each line evenly at both ends. `setCentred(false)` aligns a list of dashes on one edge. **The copy is a direction**:
"To <do the thing>:" and the steps, naming the kind of document needed with one example.

A workbench panel declares one and says when it is vacant; its `ViewContainer` swaps it in:

```java
private final EmptyState empty = EmptyState.of(this, "To see a document's structure:",
        "— Open one that has a structure, such as a .cgui file");

private void show(@Nullable Thing thing) {
    empty.setVacant(thing == null);
}
```

`of` records the note on the panel (`EmptyState.NOTE`) and starts vacant; a changing line is rewritten in place.
Outside a container, `new EmptyState(...)`, append it and `setDisplayed` it: it fills its parent absolutely and takes
no pointer.

**A line may end in a key chord**, dimmed against the words; pass it separately, and `null` when there is no binding:

```java
KeyChord chord = Keymap.acceleratorFor(this, ExplorerCommands.GO_TO_FILE);
empty.setLine(0, "— Go to File", chord == null ? null : chord.toString());
```

- Tag `emptystate` · parts `lines`, `heading`, `line`, `chord` · tokens `--empty-state-fg`, `--empty-state-chord-fg`
- Declared by `RunPanel`, `HierarchyToolWindow`, `LibraryToolWindow`, `Inspector`, and `DockGroup` for the empty
  editor's watermark, whose copy is set by the dock's composer (`DockArea.setWatermark`) and reads larger
  (`dockgroup emptystate::part(line)`, `--editor-watermark-fg`)
- Scenes: `cgui-desktop` (the Run, Hierarchy or Library panel with no `.cgui` in front; every editor tab closed)

## 6c. `UIImage` — a picture as content (`widget.display`)

CSS's `<img>`: type `image`, sized by its picture, and `stroke-*` and `picture-shadow` follow the picture's shape.

```java
panel.append(new UIImage("mymod:textures/gui/mario.png"));
// .portrait { width: 64px; object-fit: cover; border-radius: 32px; stroke: white; stroke-width: 2px; }
```

- `src` (state, `.cgui` and the wire) is a path, or one CSS image: `icon(...)`, `sprite(...)`, `asset(...)`.
- One side `auto` keeps the picture's shape. `object-fit` is centred; there is no `object-position`.
- `max-width`/`max-height` shrink it in proportion. A fit or `border-radius` that cuts the picture cuts its effects too.
- A server's document has its `src` resolved as its `url()`s are (`SheetUrls.resolvePath`). Inline styles and `src`
  sent over the network are not marked, as before.
- Use it where a picture is the content; `background` and `overlay` are decoration, and only `overlay` takes effects.

## 6d. `ImagePicker` — bringing a square picture (`widget.image`)

A page that fills what it is put in: a well to drop or paste a picture into, then the picture under a frame to move and
zoom, with a preview of the result over a corner.

```java
ImagePicker picker = new ImagePicker(ImageRules.ICON);             // 10 MB, 16 to 1024 pixels a side
picker.onPicked.connect(picked -> save("icon." + picked.extension(), picked.bytes()));
picker.onCancelled.connect(this::closePage);
page.append(picker);
document.focus().requestFocus(picker);                             // so Ctrl+V reaches it
```

- It takes a file, a copied picture or SVG markup. Dropping from another program needs a host that takes it; pasting
  works everywhere. It has no file chooser.
- A still picture is cut and scaled to at most `ImageRules.maxSide` and saved as PNG; one already square and small
  enough is kept byte for byte. A moving picture and an SVG must keep the rules as they are.
- `ImageRules.refusal(name, bytes)` is the same judgement in words, for a server or a tool.

## 6e. `UIAudio` and `UIVideo` — sound and film (`widget.media`)

```java
UIVideo clip = new UIVideo("mymod:video/trailer.webm");   // a resource id, a data: URL or a web address
clip.loop(true).autoplay(true);
page.append(clip);                                        // the sheet gives video 240px; audio 180px

UIAudio take = new UIAudio();
take.source("take.wav", bytes);                           // a file you already hold
take.speed(1.5).seek(12);

clip.addTrack("mymod:video/trailer.en.vtt", "en", "English", true);   // WebVTT, SubRip or ASS, shown at once
```

- Both are `UIMedia`: `play`, `pause`, `seek`, `skip`, `volume`, `mute`, `speed`, `loop`, `controls(false)`.
- A pasted video, audio or subtitle link dropped on a project is saved as its file (`LinkedPicture.fetchFile`); given
  to `src` instead, it streams.
- A sheet tells them by `:state(playing)`, `:state(paused)` and `:state(muted)`, and a video by `:state(fullscreen)`.
- A video is drawn by `object-fit` and `object-position`, `contain` unless a sheet says otherwise.
- `autoplay` with sound waits until somebody has pressed or typed in the document (`UIDocument.userActivated`; an application opened by its user has been). Muted autoplay does not.
- A tab or task bar entry that plays wears a speaker (on a tab it lies over the end of the title, so the tab keeps its width), pressed to mute (`UIMedia.audibleIn`/`hush`, `WindowFrame.sound`). The system's media keys reach the last heard player even in a window that is not framed (`UIMedia.answerSystemControls`).
- A player opens when the element is first shown and is given back when it leaves the tree. Out of sight (a background tab, a hidden window) what can be heard plays on, and what is muted or silent pauses until seen. Paused 15 s, it gives its decoders back and keeps its place. A dock tab that is heard keeps its own `DockPane` (`UIMedia.audibleIn`).
- The volume and mute somebody last chose are every player's, and are kept for next time.
- `writeViewState`/`readViewState` keep one file's place, speed, loop, subtitles (added files included) and audio
  track. Set the source first; it comes back paused. A film or sound open in the editor uses them.
- The keyboard's play key and the system's media card (macOS and Linux untested) act on the player last started with sound, through
  `CgMediaControls`; a `silenced` backdrop never takes them.
- `clip.poster(address)` is shown until it first plays; `silenced(true)` starts with no sound until somebody unmutes;
  `take.waveform(false)` leaves only the bar.
- In a page or in Markdown, `<video>` and `<audio>` are these (`src` or `<source>`, `poster`, `controls`, `loop`,
  `muted`, `autoplay`). The tag is the box a page's CSS sizes; its sheets don't reach the controls.
- Subtitles are the file's own and those added (`<track>` in a page, `default` showing it). The bar's CC
  button turns them on and off (not on a narrow player), and the gear chooses which. Captions draw over the film, above the bar, and so
  do an ASS track's bottom lines while the bar is up (signs a script places stay where they are).
- A subtitle file (ASS, SSA, SubRip, WebVTT) dropped on a video is added and shown, as is one picked with *Add
  Subtitles…*; in Java, `video.addSubtitles(List.of(path))`.
- **A file or stream with several audio tracks** has *Audio Track* behind the gear and in the right-click menu; a
  stream's starts on its default, or the original where none is marked. With subtitles, the bar has a CC button.
- **Many captions from a site** go in with `video.addTrack(() -> download(address), "en", "English")`: listed at once,
  read only when shown.
- **A stream offered in several qualities** (HLS) has *Quality* behind the gear and in the right-click menu: each
  height, the tallest first, and Auto, which follows the connection. Choosing one fetches again from where it is.
- `take.queue(new CgMediaQueue(CgMedia::open).add(..))` plays a list; Previous and Next are in the menu and on
  Shift+P and Shift+N. `loop` repeats the one it is on. The queue is the element's to release.
- `rememberPosition(true)` picks a file up where somebody left it, on that computer.
- `clip.pictureInPicture(true)` puts the picture in a pinned window (also in the menu): closing it pauses the video,
  one video has it at a time, and nothing happens without a desktop.
- *Options* under Subtitles sets delay, size, colour and background, for every player; the classes are
  `.media-captions-size-*`, `-colour-*` and `-background-*`.
- `new UISpectrum(take)` draws what is playing as bars.
- While something plays, the machine is kept awake, and its screen too for a film that is seen.
- The speaker shows the volume in thirds: no wave, one, two; a cross for muted or zero.
- Keys while focused: Space or K, arrows (5 seconds, volume), J and L (10), M, C for subtitles, Home; on a video, `,`
  and `.` for one frame, F and Esc for full screen. A click on the picture plays or pauses, a double click fills the screen.
- Full screen takes the window with it: its title bar and the taskbar go, and come back.
- **Any widget fills the screen the same way**, never by promoting itself or asking the host's window:

  ```java
  document.fullscreen().request(chart);   // chart:state(fullscreen) styles it
  document.fullscreen().exit(chart);      // Escape, and removing the chart, do this too
  ```
- Over the timeline a video shows the picture at that time. Copy Frame puts the frame on the clipboard; Save Frame
  writes it as a PNG into the Pictures folder.
- Pieces and states for a sheet are in `ui/styles/widgets/media.css`; the bar is `media-bar.css`, shared with the
  animated picture's player.
- **A code editor's hover plays one too**: resting on `"intro.mp4"` or `"click.wav"` shows a small player (`PictureHover`). A film plays muted and over; a project file over 32 MB has no card.

## 6f. `UILinkCard` — a web page as a card (`widget.link`)

```java
page.append(new UILinkCard("https://www.youtube.com/watch?v=aqz-KE-bpKQ"));
new UILinkCard("https://example.com/notes").title("Patch 2.1").thumbnail("mymod:textures/gui/banner.png");
```

- Reads the page's Open Graph tags and the oEmbed it advertises (`LinkPreview`), once the card is on screen. What
  `title`, `author` and `thumbnail` say wins over the page.
- **What a link last showed is remembered** (memory, and `crystalgui/cache/linkcards`), so a card shows it at once
  and then asks the page again. Not for a server's links.
- A page that marks itself `twitter:card: summary` gets a small picture in the corner (`:state(compact)`), and any
  page but a video shows its description.
- **An X post** (`x.com`, `twitter.com`) is read from `api.fxtwitter.com`, a third-party service, as X gives a plain
  request nothing. That service is told each post a card shows. A tall picture keeps its shape (`:state(tall)`).
- The title, the picture and the button on it open the link in the player's browser (`WebLink`): `http` and `https` only.
- **A link to a picture file** (`.png`, `.jpg`, `.gif`, `.webp`, `.avif`, `.svg`) shows it whole, and an animated one plays
  (`:state(image)`).
- **Video controls in a page or a card are sized by the video**: 28px buttons on a small one, up to the player's 40px.
- **A link to a picture or video file has no card round it** (`:state(bare)`): the media alone, in its own shape, up to
  360px high. A title or author, or a file that fails, keeps the card.
- **A video plays in the card** where the link gives its file: a link to an `.mp4`, `.webm` or `.m3u8`, a page naming one
  in `og:video`, `twitter:player:stream` or JSON-LD, or an X post (about 720p; a GIF loops silently). `play()` starts it.
  One with no picture is shown by a frame of it (`CgVideoStills`), and gets its player at the press. Never in a server's UI.
- **A YouTube video plays in the card where the player has [yt-dlp](https://github.com/yt-dlp/yt-dlp) installed**
  (`CgYouTube`): as the card comes on screen it is looked up and its start loaded behind the thumbnail
  (`:state(ready)`, at most three at once), so play starts it at once. Pressed sooner, it shows `:state(loading)`.
  It streams every quality up to 1080p, or one 360p file should that fail, with YouTube's dubbed audio and its
  captions (the uploader's and the automatic ones; not machine translations). `-Dcrystalgui.linkcard.prepare=false`
  waits for the press. Without yt-dlp the card says how to install it (`notice`). Nothing is shipped
  or downloaded by CrystalGUI, and never in a server's UI.
- **No site's web player is embedded** (Twitch, Vimeo): it needs a browser engine, so its button opens the browser.
- **In a server's UI** the link and a named thumbnail go through the server (`CgWebRoute`). A picture only the linked
  page names is refused by the route, so such a card needs a `thumbnail`.
- **While a page is read** the card holds the places its picture and icon will take (`:state(reading)`). A YouTube
  video's picture comes from its address and its title from oEmbed, so its page is not read.
- Parts: `backdrop`, `glow`, `provider`, `icon`, `site`, `author`, `description`, `title` (a button), `title-text`, `thumbnail`, `picture`, `play`, `player`, `notice`, `notice-text`,
  `copy`, `browse`. States: `pictured`, `loading`,
  `video`, `compact`, `tall`, `reading`, `site-<name>`. Sheet: `ui/styles/widgets/link-card.css`; variables `--link-card-*`.

**In an HTML or Markdown view** the same card comes three ways:

```html
<linkcard href="https://example.com/raid" title="Raid notes" thumbnail="raid.png"></linkcard>
<iframe src="https://www.youtube.com/embed/aqz-KE-bpKQ"></iframe>     <!-- a pasted embed: the video's own page -->
```

```markdown
https://www.youtube.com/watch?v=aqz-KE-bpKQ
```

- A bare address on a line of its own gets a card under it. `<https://…>` and `[words](https://…)` don't.
  `MarkdownView.linkCards(false)` turns it off, and so does `editor.previewLinkCards` for the workbench's
  preview. Each card loads from its site.
- A `<video>` that is not autoplaying shows a round play button over its middle. The workbench's previews ignore
  `autoplay` (`HtmlHost.autoplay()`).
- Every address a page's card loads is asked of `HtmlHost.picture` first, so a host that refuses the web gets an
  empty card.

## 7. `Scroller` and `ScrollerView`

**Scrolling is an ordinary `UINode` capability**: an element with `overflow: hidden`/`auto` scrolls
programmatically (`setScrollTop`, `setScrollLeft`, `setScroll`, `setScrollImmediate`, `scrollIntoView`,
`getMaxScrollTop/Left`, `getScrollWidth/Height`, `getClientWidth/Height`, `setScrollExempt`) and never listens to the
wheel. **`ScrollerView`** is that viewport plus two bars, and takes the wheel.

```java
ScrollerView view = new ScrollerView();
view.append(content);                 // accepts public children — it IS the viewport
view.setScrollbarsVisible(false);       // scrollable, just no visible bars
view.refreshScrollers();                // cheap + idempotent; auto-called from onLayoutChanged
view.verticalScroller(); view.horizontalScroller(); view.corner();
```

The wheel scrolls 40 px a notch; Shift+wheel scrolls horizontally; a horizontal-only view takes the plain wheel; at
either end the event bubbles (scroll chaining).

**`Scroller`** is the bar alone, usable standalone (as `TabView`'s strip bar):

```java
Scroller bar = new Scroller();
bar.setOrientation(Scroller.Orientation.VERTICAL);
bar.setValue(0.5f);                     // 0..1
bar.setVisibleRatio(0.3f);              // thumb length
bar.setStepFraction(0.1f);
bar.attachListener(v -> …);             // or: onValueChanged
bar.onScrollIntent;                     // relative nudges from the step buttons / track paging
```

Step buttons are `display: none` by default; a theme shows them.

The thumb is at least a tenth of the track. A `min-height` on it (`min-width`, horizontal) makes it longer; for a
vertical bar inside another widget, which no selector reaches, set `--scrollbar-min-thumb: 50px` on that widget.

- Tags `scroller`, `scrollerview`
- Scene: `cgui-gallery` (Scroller page)

## 8. `SplitView`

```java
SplitView sv = new SplitView();
sv.setOrientation(SplitView.Orientation.VERTICAL);   // sets :state(vertical) on the root
sv.first(leftContent).second(rightContent);          // or sv.first().append(…)
sv.setPercentage(35f).setLimits(10f, 90f);           // 0..100, NOT 0..1
sv.attachListener(pct -> …);                         // or: onPercentageChanged
sv.divider();
```

**Percentages are 0..100** (limits default to 5..95): `0.35f` clamps to the minimum and collapses the first pane. The
panes take children; the split does not. Splits nest.

- Tag `splitview` · parts `first`, `divider`, `second`; root gets `:state(vertical)`
- Scene: `cgui-gallery` (SplitView page)

## 9. `TabView` + `Tab`

```java
TabView tv = new TabView();
tv.setTabSide(TabView.TabSide.LEFT);        // TOP | BOTTOM | LEFT | RIGHT
Tab first = tv.addTab("General");           // the FIRST tab added is auto-selected
first.content().append(page);             // content() is the pane — an ordinary element
tv.addTabAt("Inserted", 1);
tv.selectIndex(2);  tv.getSelectedTab();  tv.getTabs();
tv.removeTab(first);  tv.clearTabs();
tv.attachListener(tab -> …);                // or: onTabSelected — emits null when the last tab goes
tv.strip(); tv.rail(); tv.bar(); tv.panes();   // for styling
tv.setTabOverflow(TabView.TabOverflow.WRAP);    // SCROLL (default) | SQUEEZE | WRAP
tv.stripActions().append(menuButton);          // controls at the strip's end, never scrolled under
```

A side strip is a **navigation rail** (WinUI's `NavigationView`, VS Code's sidebar): what is pinned above and below
stays put while the tabs scroll between, so the rail fits its window at any zoom.

```java
tv.setTabSide(TabView.TabSide.LEFT);
tv.header().append(brand);                      // pinned above the tabs
tv.addHeading("World");                         // a label between tabs: scrolls with them, never selected
tv.addTab("Entities").setPreIcon(icon);         // Button's pre/post icon parts
tv.footer().append(runButton);                  // pinned below
```

- `header()` and `footer()` are empty, and take no room, until filled. A side rail's bar lies over the rail's outer
  edge between them; the galleries' shell is the worked example (`app.gallery.GalleryPanel`, the Game Gallery's).

- **When tabs do not fit** (IntelliJ's "Show tabs in"): `SCROLL` pans the rail and fades the overflowing end;
  `SQUEEZE` shares the width equally, capped at natural width, cutting labels; `WRAP` breaks into rows. The mode is a
  state on the view (`:state(squeeze)`, `:state(wrap)`). `stripActions()` sits over the strip's end; a strip that
  fills it reserves the width with `padding-right`.
- Structure: a strip holding a rail (a `ScrollerView` with hidden bars, so it pans on the wheel) and a strip bar (a
  `Scroller`), then the panes. `setTabSide` writes `flex-direction` at `DEFAULT` origin and a side class on the root.
- **Panes are not lazy**: `addTab` builds the tab and pane at once, and a hidden pane is `display: none` at
  `IMPORTANT` origin, so identity, listeners and scroll survive a switch. Populate lazily in `onTabSelected` if needed.
- `Tab extends Button`. `Tab.setSelected` is package-private: go through `TabView.selectTab`.
- Keyboard: Left/Right (Up/Down when vertical) step, Home/End jump, focus follows; bubble phase, so a focused widget in
  a pane sees arrows first.
- **A strip is one Tab stop** (ARIA's roving tabindex): the selected tab is `CLICK`, the rest `CLICK_NOT_TABBABLE`.
  `TabView.updateTabStops()` owns that on every selection and membership change, falling back to the first tab.

- Tags `tabview`, `tab` · `tab:checked` through `isChecked()`
- Scene: `cgui-gallery` (TabView page)
- Gap: tabs and panes do not round-trip through the codec.

## 9b. `ContextToolbar`

One toolbar row whose page follows what is going on (Photoshop's options bar, Blender's tool header).

```java
ContextToolbar bar = new ContextToolbar(documentToolbar);   // the base: shown while nothing claims the row
column.append(bar, canvas);

Disposable claim = bar.claim(transformOptions);             // shown in the toolbar's place
claim.dispose();                                            // and back; disposing twice is harmless
bar.shown();                                                // the page on show
```

A surface wires every tool in one call, each tool's `options()` page coming and going with it:

```java
surface.modes().showOptionsIn(bar);

// on the Tool: build once, return the same element every time
public UIElement options() {
    if (options == null) options = new BrushOptions(ctx);
    return options;
}
```

- **The row's height is the sheet's**, never a page's: it clips, so a swap cannot move what is under it.
- **Claims stack**: the newest live claim shows; releasing it reveals the one under it.
- **A page is added on its first claim and kept**, hidden between claims, so its fields keep their values.
- **What does not fit folds from the end** behind a », opening in a popover; put the least-used items last. Folded
  items are hidden, so Tab cannot land on them.
- **`ContextToolbar.separator()`** is a hairline between groups; the fold never leaves one at the row's end.
- **A field on the row is a stop, not a home**: Enter lands it and Escape drops the typing, either handing the keyboard
  back. A page hidden while holding focus gives focus back to whatever had it before.
- Pages arrive through `claim` and `setBase`; a child appended directly is not a page. Fields come from a
  `ToolbarForm` (§12d).

- Tag `contexttoolbar` · pages carry `toolbar-page`
- Consumer: the UI builder's toolbar row

## 10. `Tooltip`

```java
Tooltip tip = Tooltip.attach(anchor, "explain this");   // shown on hover, hidden on leave
tip.detach();                                            // remove it again
```

**A cut-off text needs no tooltip of its own.** A `UIText` cut short by `text-overflow` or `line-clamp` is shown whole
while the pointer rests on it (`OverflowTips`), unless a tooltip on it or around it has something to say. Browsers
don't do this; desktop toolkits do. `tooltip.overflow-tip` sets its delay.

- **A static factory on the widget**, not `UINode.setTooltip`: the core node names no widget, and one call creates the
  tooltip and its listeners together.
- **It is promoted to the top layer** while shown, so no ancestor's clip cuts it (`UIDocument.promote`). It stays a
  child of the anchor, inheriting `color` and `font-family` from there.
- **Closed is `display: none`**, so a hidden tooltip takes no room in its parent's flow.
- **It never takes the pointer** (`setHitTest(false)`), or appearing under the cursor would hide it again.
- **Placement** is recomputed each frame from the anchor's `localToWorld`: below by default, flipping above when there
  is no room, clamped horizontally.
- The gap is the tooltip's `margin-top` and the wrap width is `max-width` on its label part, both in the sheet.
- **An arrow** (`setArrow(true)`, off by default) points at the anchor from whichever side the tooltip lands on, in the
  tooltip's flat background and border; `tooltip::part(arrow)` sizes it and rounds it:

```java
Tooltip.attach(tab, "Pakacord!").setSide(AnchoredPlacement.Side.RIGHT).setArrow(true).setGap(6f);
```

```css
tooltip::part(arrow) { width: 24px; height: 12px; border-radius: 4px; }   /* base, length, tip and joins */
```

- Tag `tooltip` · parts `label`, `arrow` · Scene: `cgui-gallery` (Tooltip page)

## 11. `Dialog`

A floating, movable panel: the web's `<dialog>`.

```java
Dialog panel = new Dialog("Inspector");
stage.append(panel);          // stage is the containing block: dialogs are position: absolute
panel.moveTo(20, 20).show();
panel.getContent().append(...);
```

- **`show()` is modeless**: ordinary flow and stacking, ordered among others by `z-index`.
- **`showModal()`** joins the top layer, makes everything outside it inert (which is the whole of focus trapping), adds
  a `backdrop` scrim behind it, and closes on Escape through a cancelable `onCancel`. Nesting unwinds in order.
- **Escape does nothing on a modeless dialog**, as in browsers; its close button is the affordance. A live drag takes
  Escape first.
- **A click a modal refuses** pulses it and plays `--dialog-blocked-sound`: `system-alert` (the default), `none`, or a
  sound of yours in quotes.
- **Focus**: the first focusable descendant, else the dialog, on show; restored on `close()`. Clicking the title bar
  focuses the dialog.
- **Moving** drags the title bar and writes `left`/`top` at **`INLINE`** origin, as `resize` writes size, so an author's
  `!important` pins it. The position is a field, never re-read from the box (a reopened dialog's box is still the
  zero-sized hidden one).
- **The title ellipsizes**, the one place this engine truncates by default, because the close button would paint over
  it: `flex: 1 1 0; min-width: 0; white-space: nowrap; overflow: hidden; text-overflow: ellipsis` on the label. Grow
  from zero rather than shrink from intrinsic width, or a title fitting by a fraction loses a character. Override on
  `getTitleLabel()`.

- Tag `dialog` · parts `title-bar`, `content`, `close`, `label`, and `backdrop` when modal · Scenes: `cgui-gallery`
  (Dialog page, modal page)
- Combines with `resize` (§12).

### `Confirmation` — a question before an action (`widget.overlay`)

A `Dialog` with no title bar, classed `confirmation`: a title or a header of your own, a line of what it costs, an
optional checkbox, then Cancel and the answers. `.icon(element)` puts a picture of what is asked about beside the
title, and `.location(shown, whole)` says where it is, on one line under it. It drags from anywhere but its controls.

```java
new Confirmation("Delete 'a.java'?")
        .detail("You can undo this with Ctrl+Z.")
        .delete("Delete", this::deleteFile)        // red, with the delete icon; .primary(...) for the accent
        .open(row);
```

For content of your own, `.body(element)` puts it above the answers and `.styled(class)` lets a sheet size the card.
`.modeless()` leaves the page behind usable, and `.primaryButton()` is the answer to disable until it can be given.
Merge and Paste Attributes are built this way.

Styled by `widgets/confirmation.css`; a theme sets `--confirmation-*`. `InputDialog`'s questions and prompts are these
cards too.

## 11b. `Popover`, `Menu`, `MenuItem`, `Dropdown`

The Popover API, and the two widgets on it. **A dropdown and a context menu are the same class**, `Menu`, anchored to
an element or a point.

```java
Menu menu = new Menu();
parent.append(menu);                    // must be in the tree to be promoted
menu.addItem("Cut").attachListener(...);
menu.showFor(button, button);             // dropdown-style: under an element
menu.showAt(x, y, null);                  // context menu: at the pointer

Dropdown quality = new Dropdown("Quality");
quality.addOptions("Low", "Medium", "High");
quality.attachSelectionListener(index -> ...);
```

**A popover built per opening removes itself** with `removeWhenHidden()`, after the close fade; `hide()` alone keeps
it parented.

```java
Popover palette = new Popover().removeWhenHidden();
window.topLayerNode().append(palette);   // not beside the button, or presses inside bubble back to it
palette.showFor(button, button);
```

- `Popover.Mode.AUTO` gets light dismiss and Escape; `MANUAL` neither. Placement is `setPreferredSide` + `setOffset`
  through `AnchoredPlacement`: **never set `left`/`top` on one**.
- **A list under a text field is a `SuggestionList`** (`widget.overlay`): rows in the popover you hand it, Up and Down
  choosing while the caret stays in the field, Enter (and Tab, where asked) taking the choice. `TextControl`, `ClassChips`
  and the emoji shortcodes share it; a new one wires `claims` and `handle` into its field's keys. `at(point)` opens it at
  a point instead, as the editor's under a word. A wheel over it never scrolls the page.
- **`fitsRoom(true)` keeps a popover off its anchor**: it opens on the side with room, or the roomier one, with its
  `max-height` written as that room, so a list taller than the window shrinks and scrolls rather than covering its field.
  Every `SuggestionList` sets it; its content must be able to shrink (`flex-shrink: 1; min-height: 0`).
- **`matchesAnchorWidth(true)` makes a popover its anchor's width**, as `anchor-size(width)`, within its sheet's
  `min-width` and `max-width`: wider content scrolls sideways, narrower fills it. The emoji list uses it under a text
  field, as Discord's does, never under 320px; under a word in the editor it keeps the sheet's width.
- **`ignoresPageZoom(true)` keeps a popover one size at any application zoom**, as a browser's menus and autofill lists:
  while open it writes a CSS `zoom` of 1 / the page zoom on itself, which cancels the page zoom for its whole subtree.
  The screen's and desktop's scale still apply. Anchored placement and `matchesAnchorWidth` convert between its pixels
  and the document's. The emoji picker and shortcode list use it; every other popover grows with the page.

  ```java
  new Popover().ignoresPageZoom(true);
  ```
- **An application window's popups may reach past the window**, to the edges of the desktop's work area (the whole
  screen for a game screen): placement flips, clamps and fits against `UIDocument.popupBounds()`, which the shell sets and
  is the document itself anywhere else. A `menu` is capped at that height, which a stylesheet's `max-height` overrides.
  Dialogs, and whatever centres in a window, stay inside it.
- **A popover opened at a point keeps its place on screen through a zoom** (`showAt(x, y, …)`, a context menu's). One
  opened at something that moves takes the point as a supplier and follows it, as a caret's picker, `:emoji:` list and
  completion list do; a supplier answering null leaves it where it was.

  ```java
  popover.showAt(() -> host.pointFor(offset), editor);
  ```
- **Pass an invoker only for a toggle**: it is excluded from light dismiss, right for a dropdown button and wrong for a
  context menu's surface. A popover opened during a press is already protected from it.
- **A right-click menu keeps the popover it was opened in open**: `ContextMenu.attach` opens its menu *within* the
  right-clicked element, so opening it closes only popovers that element is not inside. A field in the launcher or
  the emoji picker keeps them open under its menu, while a press on the element still closes the menu.
- **The right-clicked element keeps its focused look** while its menu holds the focus: `:focus`, and `:focus-visible`
  if it had it, stay on it (`UIElement.holdFocusLook`), as a Windows or Qt text box under its menu. Keys still go to the
  menu, and the element is focused for real again when the menu closes. Its ancestors keep `:focus-within` too, so a
  search box's ring stays. Typing a plain character closes the menu and types it into the element (`Menu.typingGoesTo`),
  rather than choosing a row by its letter.
- The fade-in hangs off `:state(shown)` (closed at `opacity: 0`, open at `1` in the sheet), giving the transition
  a from-value out of `display: none`.
- `Menu` takes items only, focuses its first on open, and handles Up/Down (wrapping), Home/End; Enter/Space come from
  `Button`. **One Tab stop**: items are `CLICK_NOT_TABBABLE`.
- **A menu is never taller than the window**: its rows scroll inside `::part(scroller)`, following the keyboard.
- **Menus focus on hover** through `Input.requestPointerFocus` (no ring, no scroll), so one row is highlighted and the
  keyboard continues from the pointer.
- **An icon before a row's label** comes from its command; a menu with any such row reserves the column on all
  (`:state(has-icons)`). A checkable row draws its check there instead.

  ```java
  Command.of("new.button", "Button").icon("crystalgui:elements/button", GlyphRole.CONTROL.cssClass());
  item.setIcon("crystalgui:actions/add", null);   // on a MenuItem built by hand
  ```

- **Submenus go through `Menu.addSubmenu(label, child)`**: the row does not close its parent, the child anchors to the
  row and prefers `Side.RIGHT`, and a `>` arrow is added (`::part(post-icon)`, `:state(has-submenu)`). They open on hover
  after `Menu.DEFAULT_SUBMENU_DELAY` (0.4 s, Windows' `MenuShowDelay`; `setSubmenuDelay`); Right opens at once, Left
  closes back. Closing a parent closes its submenus.
- **Choosing a leaf closes the whole chain** (`Popover.hideChain()`), stopping at a popover that only contains the
  menu; Escape peels one level.
- `Dropdown` is a `Button` owning a `Menu` as a part, its label following the selection; pressing toggles. Its state
  records the index, not the text.

- Tags `popover`, `menu`, `menuitem`, `dropdown` · parts `items`/`scroller` (Menu), `menu` (Dropdown)
- Scene: `cgui-gallery` (menus page: dropdown, context menu, submenu)
- Gap: a decoded `menu` comes back empty, and a `dropdown` without options.

## 12. `resize` — an element capability, not a widget

CSS `resize` (CSS UI 4) is **ambient on any element**, as `overflow` is: setting it adds a `resizer` grab handle.

```java
panel.generalStyle(g -> g.resize(Resize.BOTH));   // or in CSS: resize: both;
```

- The size is written at **`INLINE`** origin, so an author's `!important` wins.
- It clamps to the element's `min-*`/`max-*` and its `MinimumSize` (§0).
- **Handles follow the resizable axes**: eight for `both` on a positioned element. **Leading edges exist only out of
  flow**, since only there does `left`/`top` place the box; an in-flow element gets right, bottom and the corner.
  `Dialog` overrides `applyResizeOrigin` so its own position stays the truth.
- Divergences: applies regardless of `overflow`, and no `block`/`inline` values. A resizable box should normally set
  `overflow` too.

**If the web expresses it as a CSS property, make it ambient on `UINode`; if as an element, make it a widget.**

## 12b. `CanvasView` — the pan/zoom plane

`widget.canvas` · tag `canvasview` · `cgui-gallery` → canvas page

An unbounded plane through a fixed window: wheel-zoom about the cursor, middle- or Space+left-drag to pan,
`fitToContent()`, off-screen culling.

```java
CanvasView canvas = new CanvasView();
canvas.addNode(box, 120f, 80f);              // world coordinates
canvas.zoomAt(2f, event.getPosition().x(), event.getPosition().y());
canvas.fitToContent(30f);
Vector2f world = canvas.screenToWorld(rawX, rawY);
```

```
CanvasView            overflow: hidden — the window, and the element gestures are read on
  └── content         absolutely positioned, carries translate(pan) scale(zoom)
        └── nodes     the caller's elements, positioned in world coordinates
```

- **It refuses public children**: a child outside the transform would stay nailed to the screen. Use `content()` or
  `addNode`.
- **A positive wheel notch means rolled down, so it zooms out** (the sign `ScrollerView` uses for `scrollTop`).
- **Zoom is CSS `transform`**, layout-free, and `Transform.applyTo` serves both the pose and hit testing.
- **`transform-origin` is pinned to `0 0` at `IMPORTANT`**.
- **`pan` is screen-space**, after zoom; `centerOnWorld` for world units.
- **A bare left-drag does not pan** (it is the marquee's). Gestures are read in the capture phase.
- **Three spaces**: world, logical (`Box.x()`, `toLocal`), physical (raw pointer). `screenToWorld` crosses all three;
  `worldToViewport` returns logical.

**Culling skips paint, not layout**: an off-screen node gets `opacity: 0` at `IMPORTANT` origin, keeping its layout so
the decision (made from that layout each frame, one AABB test a node) can reverse. **A node is culled by its box**, so
anything painting outside its box declares its region or is cull-exempt (`setCullExempt`).

## 12c. The node graph — `GraphView`, `GraphNode`, `NodePort`

`widget.graph` · tags `graphview` / `graphnode` / `nodeport` · `cgui-gallery` → graph page

Unity Shader Graph's construction: a title bar, two port columns, controls, a preview slot, and wires coloured by
their ports.

```java
GraphView graph = new GraphView();
GraphNode position = new GraphNode("Position");
NodePort out = position.addOutput(VEC3, "Out");
position.addControl("Space", spaceDropdown());
position.preview();                       // the slot is created on first ask
graph.addNode(position, 20f, 30f);
graph.connect(out, add.addInput(VEC3, "A"));
```

`GraphView extends CanvasView` (pan, zoom, fit, culling) and reports `graphview`, which matches no `canvasview` rule;
the viewport's structural styling is written from Java at `DEFAULT` origin so the subclass has it.

**Ports**

- **`PortType` is an interface**: CrystalGUI ships the registry, a consumer the types. Compatibility is asked of the
  source type and is asymmetric (a float promotes to a vec3, not back).
- **A port has its type's `state()`, its id**, so the palette is the sheet's: `graph/graph-node.css` has GLSL's types, and any
  other is grey until a rule such as `nodeport:state(item) { --port-color: gold; }`. `NodePort.typeColor()` reads the
  dot's computed `border-color` for the wire.
- **One edge per input, many per output**: dropping on an occupied input replaces, through the same `disconnect()`.
- **`nodeport:blank` means unconnected** (hollow dot, inline editor shown).
- **The port's padding is the hit area**; the dot and label are `setHitTest(false)`.

**Nodes**

- **The node paints no background**: each region paints its own and the port band none, so wires show through.
- **Collapse hides unconnected ports** (a rule over `nodeport:blank`).
- **Selection is `:checked`**; `GraphView.selectNode` is the click behaviour.
- **Dragging moves it in place**, rewriting `left`/`top`.
- **Clicking focuses it** through `GraphNode.focusOnPress`, since a press focuses the exact element hit.

**Wires**: one `NodeWireLayer` paints all of them in one `ctx.curve()` batch, at world (0,0), cull-exempt and culling
per wire. Stroke width is clamped against zoom so a wire never vanishes zoomed out.

## 12d. The config kit — `ConfigForm` over `Property`

`widget.config` · tags `configuratorpanel` / `configurator` / `configuratorgroup` and one per control
(`numbercontrol`, `slidercontrol`, `booleancontrol`, `selectcontrol`, `textcontrol`, `colorcontrol`, `vectorcontrol`,
`matrixcontrol`, `maskcontrol`, `assetcontrol`, `picturecontrol`, `arraycontrol`, `anchorcontrol`, `infocontrol`, `notecontrol`,
`headercontrol`) · `cgui-new-gallery` → config kit

A pasted file sets an `assetcontrol`'s path (`takesFiles` to copy it in instead). A `picturecontrol` shows what it
names, and takes a pasted picture once `keepsPictures` says where one is kept.

Blender's `layout.prop`, drawn as Unity's inspector. A `ConfigDescriptor` says what a field is, a `Property` where its
value lives, and a form builds the control and binds it: an inspector tab, a settings page, a tuning window and a
tool's toolbar page alike.

```java
// An inspector section
public void build(ConfigForm form, DataContext ctx) {
    Node node = ctx.get(NODE);
    form.header("Transform");
    form.prop(ConfigDescriptor.number("rotation", "Rotation").unit("°"),
            Property.derived(node::rotation, node::setRotation).editedIn(document.undoStack()));

    ConfigForm about = form.group("About", true);
    about.prop(ConfigDescriptor.info("id", "Id"), Property.derived(node::id));   // read-only
}
```

```java
// A tool's page in a ContextToolbar: a letter per number, the full name on hover
ToolbarForm form = ToolbarForm.into(this);
form.prop(ConfigDescriptor.anchor("pivot", "Pivot"), pivot);
form.separator();
form.prop(ConfigDescriptor.number("w", "Width").shortLabel("W").unit("%"), scaleX)
        .describeWith(Property.derived(() -> "Width: " + Math.round(box.width()) + " px"));
form.prop(ConfigDescriptor.bool("link", "Maintain aspect ratio").toggle(true).shortLabel(""), linked);
```

```java
// A panel of its own
ConfiguratorPanel panel = new ConfiguratorPanel();
PanelForm form = panel.form();
form.note("Rim is the hairline at the boundary; glow is the broad falloff.");
form.prop(ConfigDescriptor.number("blur", "Blur").range(0f, 40f),
        Property.derived(() -> (double) glass.getBlurRadius(), v -> glass.setBlurRadius(v.floatValue())));
```

A value stored in another shape is mapped, never converted in the control:
`stored.map(ShaderColorFieldWidget::parseVec4, ShaderColorFieldWidget::formatVec4)`.

| Kind | Property type |
|---|---|
| `NUMBER` — a slider when it has a `range` | `Double` |
| `TEXT`, `SELECT`, `ASSET`, `INFO`, `NOTE` | `String` |
| `BOOLEAN` | `Boolean` |
| `COLOR` | `Integer` ARGB |
| `VECTOR`, `MATRIX`, `ANCHOR` | `double[]` — an anchor is `[x, y]` as fractions of the box |
| `MASK` | `Set<String>` |
| `ARRAY` | `List<Object>` |

- **A bound field needs nothing wired**: an edit writes the property; a change elsewhere shows at once for a stored or
  `announcedBy` property, after the next layout for a polled one, and only while the field is in a tree. A host reacts
  in the property's writer.
- **A field holding a typed edit is never overwritten** (Dear ImGui, Unity).
- **A scrub or slider drag is one step** of the property's `editedIn` history.
- **`setValue` on a bound control writes the model** and emits nothing; a user edit emits `changed`.
- **The label is the scrub handle**: a pixel is a hundredth of the `range`, or one unit; Shift ×10, Ctrl ÷10;
  `scrubRate` overrides.
- **Prefer `prop` to `row`**: `row` reads a value once and follows nothing.
- **A toolbar cell shows the `shortLabel`**, the full label on hover; `group` in a toolbar starts a cluster behind a
  separator.
- **A kind with no registered control throws.**
- A `PanelForm` group remembers being closed across a refill.
- Geometry is `widgets/config-panel.css`.

#### Refilling — a panel that follows a selection

`refill` keeps what the last fill placed wherever this one places the same thing, so the next node of the same kind
costs its values, not a new subtree. The `Inspector` fills its tabs this way.

```java
panel.refill(form -> {
    form.header("Transform");
    form.prop(ConfigDescriptor.number("x", "X"), node.x());   // last fill's row, bound to this node
    Configurator left = form.prop(ConfigDescriptor.text("left", "Left"), node.left());
    left.addClass(SET_CLASS);                                  // reset for you before the next fill
    left.decorations().add(scrub.attach());                    // taken off by the next fill
});
```

- **A `prop` row is kept when its descriptor has the same shape** (`ConfigDescriptor.sameShape`); its control adopts
  the new descriptor and binds the new property. State the whole descriptor before placing it.
- **A group is kept by its title**, a `separator` by position.
- **A `custom` element or a `control` row's control is kept only when `Refillable`**; otherwise replaced.
- **Use what a placement returns**: it is the element on screen.
- **A kept row forgets what the last fill did to it** (classes, hidden or inert, `editedIn`). A listener, watch or hook
  goes in `row.decorations()`, or it acts on the previous selection.
- **A control reads its descriptor when it asks**, through `descriptor()`; derived state re-derives in
  `descriptorAdopted`.

A descriptor also says how a field reads:

```java
ConfigDescriptor.text("id", "id").placeholder("none").description("Unique in the document.")
ConfigDescriptor.array("sizes", "Sizes").inlineList(true).emptyText("No sizes")
ConfigDescriptor.number("left", "Left").scrubRate(() -> 1d / zoom)   // units per pixel, asked per drag
```

- **`placeholder`** draws in an empty field; `description` is the row's hover text.
- **`inlineList`** lays an `ARRAY` out as rows in the field column; `emptyText` shows when empty. A new row is
  committed only once typed into.
- **`scrubRate`**'s supplier form is asked each step, for a canvas that zooms.

A number's **range, unit and step can follow another value**, asked while shown:

```java
form.prop(ConfigDescriptor.number("stroke", "Stroke")
        .range(() -> new ConfigDescriptor.Range(0f, em() ? 13f : cap * fontSize()))
        .unit(() -> em() ? "%" : "px")
        .step(0.1f), stroke);
```

- **A control built of numbers copies its descriptor with `part(id, label)`**, carrying every attribute and supplier.
- **A row's Ctrl+Z reaches the property's `editedIn` history.**

#### A control of your own

Anything that edits a value is a `ValueControl<T>`:

```java
public final class OffsetPad extends ValueControl<double[]> {
    public OffsetPad(String id) {
        super(Name.of("offsetpad"), ConfigDescriptor.vector(id, "", 2), new double[2]);
        StyleGizmos.drag(this, this::beginInteraction, (dx, dy) -> commit(offsetBy(dx, dy)), this::endInteraction);
    }
    @Override protected void writeToWidgets(double[] at) { /* draw the value; never emit */ }
}

panel.append(new OffsetPad("offset").bind(shadow.map(Shadow::offset, at -> shadow.get().withOffset(at))));
```

- **Draw in `writeToWidgets`, report with `commit`**, and bracket a drag with `beginInteraction` / `endInteraction` for
  one undo step. Keep no copy of the value.
- **A view that is not a control** follows with `PropertyWatch.follow(element, property, show)`, or
  `LiveEdits.follow(element, styleProperty, css)` for a declaration.
- **Children redrawn from the value use `ChildList`** (`ChildList.Keyed` for identities), never `removeAll` and
  append, which destroys the row being pressed.
- **A list of rows in a panel** builds each with `panel.row(descriptor, value)` and hands a removed one to
  `panel.forget(row)`.
- **Parts of a composite value are `Property.map`s** of the whole. Write `v -> whole.get().withX(v)`, never
  `whole.get()::withX`, which reads the whole once.

### Chips for a list of names — `ClassChips`

`widget.config.control` · tag `classchips`

```java
ClassChips chips = new ClassChips(ConfigDescriptor.of("classes", "classes", Kind.ARRAY), List.of("title"));
chips.setSuggestions(() -> sheetClassNames());                    // what the prompt completes from
chips.setFlagged(name -> !sheetClassNames().contains(name));      // drawn as a warning
chips.setAccepts(name -> name.matches("[\\w-]+"));               // never added, typed or suggested
chips.bind(fields.classes(node));
```

Chromium DevTools' `.cls` pane with Unity UI Builder's removal: prefix completion, several space-separated names at
once, Enter or Tab takes the highlighted suggestion or the typed text, a chip's cross removes it, Backspace in an empty
prompt takes the last. A name present is not added twice. Its pieces are classes (`chips`, `chip`,
`chip-label`, `chip-remove`, `chip-prompt`, `chip-suggestions`, `chip-suggestion`, `chip-hint`), with `:state(flagged)`
on a chip and `:state(active)` on a suggestion.

## 12e. Editing a tree — `TreeEditing` over `TreeEditModel`

`widget.collection.tree` · consumers: the Project panel (`ExplorerEditModel`) and the Hierarchy panel
(`HierarchyEditModel`)

A file manager's editing for any `TreeView`: drag to move (a modifier copies), cut, copy, paste, duplicate, F2 rename
and delete, over the selection, from keys, the Edit menu and a right-click. The kit decides what a gesture means; the
model performs it.

```java
editing = new TreeEditing<>(tree, this::itemForRow, tree::refresh);
editing.setModel(new NodeModel());
editing.attachContextMenu(Commands.process(), () -> ContextMenu.of(NODE_MENU));
TreeEditing.contributeMenu(Commands.process(), NODE_MENU);   // once, by the feature; dispose it with the feature

// the renderer
public UIElement createTemplate() { ... editing.installRow(row, field); ... }
public void bind(Node node, TreeRow<Node> row, int i, UIElement template) {
    editing.bindRow(template, label, field, node);
}
```

```java
final class NodeModel implements TreeEditModel<Node> {
    public boolean isOrdered()                   { return true; }   // a document's order: before / into / after
    public Node parentOf(Node node)              { return node.parent(); }
    public int indexOf(Node node)                { return node.parent().children().indexOf(node); }
    public boolean isContainer(Node node)        { return node.takesChildren(); }
    public boolean canEdit(Node node)            { return node.parent() != null; }
    public String nameOf(Node node)              { return node.name(); }
    public void move(List<Node> nodes, Target<Node> to) { document.applyAll("move", moves(nodes, to)); }
    public void copy(List<Node> nodes, Target<Node> to) { document.applyAll("copy", copies(nodes, to)); }
    public void delete(List<Node> nodes)         { document.applyAll("delete", removals(nodes)); }
    public void rename(Node node, String name)   { document.apply(new Rename(node, name)); }
}
```

| | Ordered (`isOrdered() == true`) | Unordered — a sorted listing |
|---|---|---|
| A drop on a row | top quarter before it, bottom quarter after, middle into it when it is a container; a leaf has only halves; after an open container is its first child — VS Code's `listView.ts` | into it when it is a container, else into its parent |
| Paste | after the last selected item, in its parent | into a selected container, else beside the selected leaf |
| Duplicate | offered, just after the last selected item | not offered |
| Row mark | `:state(drop-before)`, `:state(drop-into)`, `:state(drop-after)` | `:state(drop-into)` |

- **Every verb acts on the selection**, outermost items only, in tree order.
- **Cut and Copy go to `UiClipboard`**: trees whose model answers the same `clipboardKind()` paste into each other,
  and the text pastes anywhere. A model adds other forms in `copiedOut`, and takes what was copied elsewhere with
  `takesForeign` and `pasteForeign`; the Project panel does both, for files.
- **Cut is performed at paste**; until then the rows have `:state(cut)`. A copy stays for the next paste; a cut is spent
  by one.
- **Keys are on the tree's own keymap** (Mod+X/C/V, Mod+D, F2, Delete). Every tree also answers `TreeViewCommands`:
  Expand Selected (Mod+=), Expand All (Mod+Shift+=), Collapse All (Mod+-). The Edit menu reaches cut, copy and paste
  through `ClipboardActions`.
- **A right-click inside the selection keeps it**; outside, the clicked row becomes the selection.
- **A drag rests to open and pushes to scroll** (VS Code): 500 ms on a closed branch opens it; within 24 px of an edge
  scrolls, faster the deeper.
- **`canEdit` gates** cut, delete, rename and dragging; **`canDrop`** where a paste or drop may land.
- `copyModifier` is Ctrl by default; a design tool's model answers Alt.
- `labelOf` is what a ghost and the clipboard text say when a name can be empty.
- The commands resolve `TreeEditing.KEY`, answered by the list for its rows. A document-level data provider must not
  answer it, or a palette Delete elsewhere reaches the tree.

## 12f. The frame readout — `FrameStatsOverlay` over `FrameStats`

`widget.display` / `core.trace` · tag `framestats` · `cgui-desktop` (F7 shows, F8 expands)

How fast the last few seconds ran, drawn over what is measured: a harness scene, the editor or a Minecraft screen.

```java
FrameStatsOverlay.toggleOn(document);                         // F7 — find-or-attach, then show/hide
FrameStatsOverlay.expandOn(document);                         // F8 — show, and expand the phases
FrameStatsOverlay hud = FrameStatsOverlay.attach(document);   // top-right, promoted, hit-tests nothing
FrameStatsOverlay.of(document);                               // the one already there, or null
hud.stats().setBudgetMs(1000f / 144f).setWindowSeconds(5f);   // this host's refresh rate
```

Every desktop has it: `desktop.frameStats` (F7) and `desktop.frameStatsDetail` (F8), on keys and in the command
palette, with no menu entry.

```
116 fps   8.3ms wall   8.1ms cpu                 <- the rate, and what it cost to produce
3s: best 5.7  p50 8.1  p95 9.6  worst 35.1       <- the spread behind that average
1% low 29 fps   over 16.7ms: 6/348   GC 4ms      <- the stutter, the misses, the collector
▁▁▂▁▁█▁▂▁▁▁▃▁▁▁▂▁▁▁▁▁▁▂▁▁▁▁▁▁▂▁▁▁▁▁▁▁▂▁▁▁▁▁▁    <- the shape: oldest left, one bar per column
paint:tree 6.31ms  frame:layout 1.01ms           <- where it went; expands to a row each
jobs-busy=0 drawcalls=31 segments-replayed=153
```

Expanded (`toggleDetail`):

```
slowest 13.1ms cpu: phases 12.9ms
  style                 6.20ms  48%
  layout                3.11ms  24%
  paint                 2.40ms  19%
  gl:draw               1.18ms   9%
```

- **Wall is the interval between frame starts**, vsync included; **CPU is the frame's work**, the headroom.
- **A frame's sample is committed at the next frame's start**, its wall time being that interval.
- **Colours judge the typical case**: the rate row the average, the spread row its p95, the miss row the share that
  missed. The worst frame is shown, not judged. A row that only states (the phases) has no colour (`Health.NONE`).
- **A bar's height is its share of the window's worst frame; its colour is `healthOf` against the budget.** A column is
  its bucket's worst frame, never the mean. `FrameStats.spark(columns)` returns both; the overlay colours runs through
  `::highlight(framestats-warn|bad)`.
- **Expanded, the breakdown is the slowest frame's by CPU in the window**, decaying with it; the collapsed hint is the
  live frame's.
- Thresholds are the engine's, colours the sheet's (`:state(good)` / `:state(warn)` / `:state(bad)` in `widgets/frame-stats.css`).
- **Collecting is held, not switched**: `hold()`/`release()` are counted; a hold enables `crystalgui.frame` and
  `crystalgui.flow`, never `crystalgui.blame`. With no holder it costs one mask test a frame.
- **`FrameStats` is a view over `CgTrace`'s frame ring**; phase rows are zones on `UiTrace.FRAME`, cross-frame chains
  spans on `UiTrace.FLOW`. `-Dcrystalgui.frameprofile=true` adds per-slow-frame logging only.
- **A share is of the phases' own total**, not the frame's.
- Monospaced so rewrites do not shift the line; the bars are U+2581–U+2588, which `JetBrainsMono.ttf` carries.

### Reading the counts

The count rows are `CgTrace.add(UiTrace.FRAME, ...)` per frame; `drawcalls` is the sealed frame's draw calls after
batching (`CgFrame.batches()`). The layer counts account for every layer:

| Count | Means |
|---|---|
| `layers-opacity` · `layers-filter` · `layers-mask` | What the layer is **for**; a box both faded and filtered counts in both, usually as one layer. A mask layer is two targets and a composite; an opacity layer is one, and the two are removed by different things. `layers-mask` counts only the masks that could not be a rounded clip |
| `layers-elided` · `masks-elided` | A layer that was **not** opened — an opacity folded into the draw, a rounded box with no children to clip |
| `clips-rounded` | A rounded `overflow: hidden` clipped with no layer at all: a `CgClipTree` entry its children's draws carry |
| `segments-replayed` · `segments-changed` | A box's own paint recorded again from what it kept, against painted anew |
| `segments-dynamic` | Never kept, because the node repaints itself (`backdrop-filter`, or a node overriding a paint hook without `paintsDynamically()` false). A readout with many of these and few replayed usually means this, not a broken cache |
| `surfaces-kept` · `surfaces-painted` | A window composited from its picture, against walked again |
| `surface-miss-revision` · `-region` · `-epoch` · `-degraded` | Why a window was walked: something in it changed, it moved within its node or was resized, the text gamma or a glyph page moved, or its text drew before its glyphs landed |
| `segments-unkept-<reason>` | A painted segment the canvas would not keep, by `CgPaintChunk.Refusal`: `DEGRADED` is text drawn before its glyphs landed, `FRAME_TEXTURE` a draw of a texture that lives one frame |

## 12g. `PictureView` — something Minecraft draws (`widget.game`)

Shows a `CgPicture`: a picture Minecraft's own code draws (CrystalGraphics' `docs/MINECRAFT_OBJECTS.md`), or a kept
layer. It fills its box at the window's scale, so it stays crisp at any size.

```java
static final CgCustomPicture RADAR = CgCustomPicture.of("mymod:radar")
        .refresh(CgPictureRefresh.REALTIME)
        .renderer(ctx -> ((GuiGraphics) ctx.gui()).renderItem(new ItemStack(Items.COMPASS), 0, 0));

panel.append(new PictureView(RADAR));      // 64 x 64 by default
slot.append(new PictureView(CgItemIcons.of(stack)));   // an item's icon from the shared atlas
tip.append(new PictureView(CgTooltipPicture.of(stack)));    // sized by the picture: pictureview.tip { width: auto; height: auto }
view.picture(OTHER);                       // swap it; null shows nothing
strip.zoom(2f);                            // each of its units two of the view's: drawn larger, as crisp
```

```css
.my-radar { width: 128px; height: 128px; }   /* a picture has no size of its own: the sheet gives it one */
```

- A picture shown for the first time appears a frame later: Minecraft draws it at the next draw point.
- It repaints whenever the picture's version moves, so an animated picture animates inside a window that keeps its
  paint, and it tells the picture it is shown every frame it is laid out, so a still one is never given back while
  visible and a hidden one (no box) lets its picture go.
- A renderer that throws shows Minecraft's missing texture there; nothing else on the page is affected.
- `zoom` is for a renderer that draws at fixed units (16-unit items) or a picture sized by itself (a tooltip): the
  view's box holds `1/zoom` as many of its units, and an `auto` view measures `zoom` times the picture's size.

## 12h. `SceneView` — 3D scenes with Minecraft's objects (`widget.scene`)

One widget from a guidebook's multiblock to a structure editor: a scene of yours and its pocket level (CrystalGraphics'
`docs/MINECRAFT_OBJECTS.md` § 9) through a camera the pointer moves. Minecraft draws the level's blocks; your meshes,
lights and entities stand among them. While it holds nothing of yours, Minecraft draws it alone and it draws again only
when something changes.

```java
SceneView tower = new SceneView();                                  // orbit by dragging, the wheel dollies
tower.structure("mymod:tower");                                     // data/mymod/structure/tower.nbt, placed and framed
tower.layers().set(SceneView.Layers.upTo(2));                       // a guidebook's layer by layer
tower.turn().set(0.35f);                                            // a turntable, radians a second
tower.cycle(new CgBlockPos(2, 0, 2), CgBlockState.parse("minecraft:oak_planks"), CgBlockState.parse("minecraft:spruce_planks"));
tower.append(SceneMarker.block(new CgBlockPos(2, 3, 4)).content(new UIText("The window")));   // shown on hover
```

```json
{ "kind": "sceneview", "state": { "structure": "mymod:tower", "layers": 2, "view": "isometric", "turn": 20 },
  "children": [ { "kind": "scenemarker", "state": { "block": "2 3 4" },
                  "children": [ { "kind": "text", "state": { "text": "The window" } } ] } ] }
```

An editor:

```java
SceneView editor = new SceneView();
editor.navigation().set(SceneNavigation.BLENDER);                  // or BLOCKBENCH, FLY, a builder of your own
editor.editedIn(undo);                                              // each tool's edit one undo step
toolbar.append(SceneToolButton.of(editor, new SelectTool(), "select"),
        SceneToolButton.of(editor, new TransformTool(), "move"),         // the gizmo on the selection; G, R, S
        SceneToolButton.of(editor, new BlockPlaceTool(brush), "place"),  // a ghost where it would go
        SceneToolButton.of(editor, new BlockBreakTool(), "break"),
        SceneToolButton.of(editor, new BlockPickTool(brush), "pick"),
        SceneToolButton.of(editor, new BoxFillTool(brush), "fill"));     // drag a box; Enter fills, Escape drops
editor.onPick.connect(hit -> inspector.show(hit));                  // a press no tool took: SceneHit.Block or .Component
CgHostThread.RENDER.run(() -> editor.scene().pointLight().at(1, 3, 1).intensity(4f).spawn());   // lights the blocks
CgNbtCompound saved = editor.level().copy().toNbt();                // vanilla's structure file
```

```css
sceneview::part(hover) { outline: 2px solid #00000066; }        /* vanilla's block outline */
sceneview::part(selection) { outline: 2px solid #FFAA00FF; }
sceneview::part(camera) { transition: all 250ms ease-out; }      /* frame() and view() move over it */
sceneview::part(cycle) { transition: all 1s linear; }            /* each cycled block's time */
scenemarker { stroke: #FFFFFFFF; stroke-width: 1.5px; }          /* its outline, screen pixels at any distance */
scenemarker:occluded { opacity: 0.35; }
```

| Type | Is |
|---|---|
| `SceneView` | the widget: `scene()`, `level()` (made on first ask), `camera()`, `navigation()`, `tool()`, `selection()`, `hovered()`, `onPick`, `layers()`, `turn()`, `cycle`, `editedIn` |
| `SceneCamera` | an orbit camera of `Property`s (target, distance, yaw, pitch, projection, fov, damping); `frame()`, `frame(selection)`, `view(View)`; three.js's `OrbitControls`, ported |
| `SceneNavigation` | which drag orbits, pans, dollies or looks: `ORBIT` (a new view's), `BLENDER`, `BLOCKBENCH`, `FLY`, `builder()`. Every map takes Blender's numpad views, Home and numpad period |
| `SceneMarker` | an element at a block, box, line or point: a hotspot whose children are its label, `:hover`, `:occluded`, `.pinned` |
| `SceneHit` | `Block` (position, face, state, outline, point) or `Component`, with the press's button and modifiers |
| `SceneSelection` | components and blocks; `bounds()` |
| `widget.scene.tool` | `SceneTool` (Unreal's tool shape: begin, hover, press, drag, release, key, end), `SceneToolContext` (edits as undo steps, previews, the ray), `ScenePreview`, `TransformGizmo` (three.js's `TransformControls`), the six tools, `SceneToolButton` |

- **The scene is the render thread's**: spawn and move your components there (`CgHostThread.RENDER.run`); tools change
  the level and scene through `SceneToolContext`, which records each edit's undo.
- **A press is picked on the render thread** and reaches the tool a frame later; its drags and release follow it in order.
  `pick(x, y, answer)` asks the same of any point.
- **Its level is made on first ask**; where pocket levels cannot exist (1.7.10, 1.13.2, a dedicated server) `level()`
  throws with the reason and the view shows its scene alone. `SceneView.showsBlocks()` asks first, `pile.showsBlocks`
  in a document; a structure named by id is left out there. The harness runs it on a stand-in host.
- **Several views of one scene**: `new SceneView(editor.scene())`, each with its own camera. The view that made a scene
  ticks its clock.
- The Game Gallery's Scenes page (`app.gamegallery.ScenesPage`) is the worked example and its checks: a guidebook tower
  from `assets/crystalgui/gallery/tower.cgui` and an editor with every tool.

## 12i. Items — `ItemView`, `ItemSlot`, `ContainerSlots` (`widget.game`)

Minecraft draws every item; these place it, cycle it, decorate it and move it the way the server allows.

```java
new ItemView(CgIngredient.tag("minecraft:planks"));          // a recipe viewer's input: its alternatives in turn
ItemSlot out = new ItemSlot(result);
out.addClass("output");                                       // what a slot is for is the mod's own class
out.amount().set(12_500L);                                    // "12.5k" where the count goes
view.bind(machine.fuel());                                    // follows a Property<CgItemStack>

ContainerSlots slots = ContainerSlots.scoped(machine);       // a container application's page: its menu's slots
machine.append(slots.slot(0), slots.slot(1), slots.playerInventory());
document.append(slots.carried());                             // the stack on the pointer
```

- **A slot never moves an item.** `ContainerSlots` sends every press, drag and key (1-9, F, Q) through the view's one
  `ContainerInteraction`, as vanilla's clicks; what each slot shows comes back from the game.
- **Parts**: `itemview::part(icon)`, `(overlay)`, `(chance)`, `(amount)`; `itemslot::part(highlight)`, the pointer's
  wash, and `(empty)`, what vanilla draws in an empty slot (an armour slot's outline, its slot model's `emptyIcon`
  texture); `.player-inventory::part(row)` and `(hotbar)`. `game/container-screen.css` draws vanilla's slot as a bevel of `--mc-`
  tokens; a vanilla-textured screen sets `background` on its panel and `background: none` on its slots.
- **A drag previews as vanilla's**: each slot it crosses shows its share, washed (`itemslot:state(drag-share)`), a share past the
  limit as a yellow count; the stack on the pointer shows what is left. `countText()` is that count's text, on any view.
- **`cycle-period`** (seconds) sets how long each alternative shows; every view steps off one clock, so they stay in step.
- **`tooltip`**: `MINECRAFT` (default; every tooltip mod shows), `THEMED` (the lines in the theme's tooltip, Minecraft's
  16 colours as `::highlight(mc-gold)` and the rest) or `NONE`. `ItemTooltips.attach(card, stack)` puts one on anything.
- `:blank` when it shows nothing; an `ItemSlot` is `:disabled` where its container slot cannot be taken.
- `ContainerView.of(element)` follows the open menu from any document while `element` is in one: a HUD's fuel gauge.
- **A container is shown by an application.** Its page's slots come from `ContainerSlots.scoped(element)`, one per
  application document, following only its own menu type; an `ItemSlot` naming a slot (`"slot": 0`, `"bind":
  "input:0"`) joins it as it connects, on any page or dialog of that application. The host keeps a container screen of
  its own over the menu (`CgUiScreen.menuOwner()`), its panel the application's (its screen's portal, or its window's
  client box) and its slots ours, so sorting mods, recipe viewers and vanilla's close still work.
- **A vanilla menu's page built in the UI Builder**: `MenuPage.of("mymod:screens/furnace")` is the page, the document's
  root its panel, snapped to whole GUI units as vanilla places its image (a kept layer, `.container-panel`).
  `MenuApplication.of(id, "minecraft:furnace", "mymod:screens/furnace")` is a kind claiming that menu type
  (`ApplicationKind.Builder.menu`), shown as a screen at the game's GUI scale: `.replaceGameScreen()` installs it,
  `restoreGameScreen()` undoes it. For a vanilla menu, `menu-button-N` sends the menu's button N and a `labelview`
  `menu-data-NAME` shows its value. `MenuPage.preview(document, menuType)` is the same page over sample stacks, acting
  on nothing: what the Library's Furnace Screen starter shows. Ship a page's styles inline, so it places as a starter.
- **Its keys are handled where a slot acts on them**: a number, F or Q key over a slot is the page's and never reaches
  the host's screen, which would act on it again.
- **`LabelView`** (`labelview`) is a line in Minecraft's own font, a translation key or plain text: a container title
  that matches vanilla's pixel for pixel. `crystalgui:screens/chest` and `/furnace` title with it.
- **A game screen opens drawn**, as vanilla's does: a page at the game's GUI scale (`screen(s -> s.gameScale())`)
  holds its first frames, the game showing through, until its content is built and every picture it shows can draw
  (half a second at most). Chromium's paint holding; `CgUiViewport.Content.holds` is the hook.
- **It takes the keyboard as it opens**, as vanilla's screen does: a number key over a slot needs no click first.
- The Game Gallery's Containers page (`app.gamegallery.ContainersPage`) is the worked example; `InventoryScreen` is a
  whole vanilla screen on it, an application over the player's own menu: its key shows it as a screen, the launcher in a
  window.

### Containers a mod builds — `ContainerType` (`com.crystalgui.container`)

A mod's own container as a real menu of the game: its slots in named groups, their rules, defined once, held by an
application kind and opened by the server with that application's session. CrystalGUI decides no semantics: what a
slot is for is the mod's; the server decides every move, and every mod that works with menus (sorting, recipe viewers)
works with it. What is not a slot (a progress, a mode, a button) is the application's state and commands, never the
menu's int data or buttons.

```java
public static final ContainerType GRINDER = ContainerType.define("mymod:grinder")
        .group("input", 1).accepts(stack -> Grinding.has(stack))
        .group("output", 1).accepts(ContainerType.NOTHING)       // never a shift-click's target
        .playerInventory()                                      // group "player": main rows, then the hotbar
        .build();                                               // mod construction, both sides

public static final ApplicationKind GRINDER_APP = ApplicationKind.define("mymod:grinder").title("Grinder")
        .container(GRINDER).state(Grinder.STATE)                // its progress a field, its toggle a command
        .presents(Presentation.SCREEN).screen(s -> s.gameScale())
        .content(app -> MenuPage.of("mymod:screens/grinder")).build();

GRINDER_APP.open(serverPlayer).on(Grinder.STATE, grinder)        // server thread
        .container(c -> c.storage("input", grinder.input()).storage("output", grinder.output()))
        .stillValid(() -> grinder.near(serverPlayer))
        .show();
```

- **The menu is the session's**: it opens as the session does, its id in the open; hiding the application (a window
  minimised) closes the menu and keeps the session, showing it reopens it; the menu closing ends the session, and the
  session ending closes the menu. In a desktop window, the host's container screen sits under the desktop.
- **Slots in a document are named** `group:offset`: `{"kind": "itemslot", "state": {"bind": "input:0"}}`, or bound by
  hand with `new ItemSlot().bind("input:0")`. A name that is not a slot is reported once as the menu opens.
- **Storage** is CrystalGraphics' `CgItemStorage`: `create(n)` (a container of the game's), `of(blockEntity)`, or written
  by hand. `CgItemStorage.window(storage, 27)` is a page of a larger one: move its `start` and the game sends the page.
- **The default shift-click** is vanilla's merge (`moveItemStackTo`): from the container to the player's inventory,
  filled from the hotbar's end; from the player to each other group in order. `.quickMove((layout, slot) -> ...)`
  replaces it.
- One group may be sized when it opens (`ContainerType.AT_OPEN`, then `.count("pack", n)`): a backpack.
- **Any element is a slot**: `ContainerSlots.bind(element, index)` with `stack(index)` to show it; `gestures(index,
  false)` leaves its presses to its owner, who sends clicks with `ContainerView.act`.
- `CgScreens.replaceMenus(screen)` chooses a screen for any opening menu by its type, title and slot count.
- Worked examples: `example.container.ContainerExamples` (a grinder, a vanilla-looking vault, the vault in a window, a
  paged archive whose page is a field of its state and whose buttons are commands), opened by `/cgui-example <name>`
  in the runs that play `crystalgui:author-containers` or `crystalgui:container-window`.

## 12j. Fluids, entities, blocks — `FluidView`, `EntityView`, `BlockView` (`widget.game`)

Tanks, mobs and blocks, each drawn by Minecraft's own renderer.

```java
new FluidView(CgFluidStack.parse("lava 4000"), 8000);         // half a tank; fill-from top|bottom|left|right
EntityView me = new EntityView();                              // the player
me.look().set(EntityView.Look.POINTER);                        // follows the pointer, as the inventory's player
EntityView sheep = new EntityView(CgEntityRef.parse("sheep{Color:2b}"));   // /summon data; "profile jeb_" for a friend
sheep.pose().set(CgEntityPose.facing(30, 0).walking(0.3f));    // turned, walking: CgEntityPose
sheep.showName().set(true);                                    // its nametag: entityview::part(name)
EntityView mine = new EntityView(CgEntityPicture.of(myZombie).hook(equip));   // a picture of the author's
new BlockView(CgBlockState.parse("minecraft:furnace[lit=true,facing=south]"));   // its block entity drawn too
```

- **`object-fit: none`** on an `entityview` draws it as this version's inventory draws its player: 30 units a block,
  placed by that version's rule, and following the pointer from where that inventory measures it. Without it the
  entity fills nine tenths of the box. `InventoryScreen`'s player is `object-fit: none`.
- A `FluidView`'s tooltip is the fluid's name and `amount / capacity mB`; it animates as the game's still texture does.
- `pose` is the author's; `look` (`none`, `pointer`, or a point `<x> <y>` of the view's) writes its angles over it
  each frame, keeping its walk and swing. In `.cgui`: `<entityview entity="sheep{Color:2b}" pose="body 30 walk 0.3"
  look="pointer"/>`.
- `entity` is what a document saves; a view showing a picture of a gameplay handle or the game's own object saves none.
- The nametag shows once the game has made the entity, a frame or more after `entity` is set.

## 12k. `SvgElement` — SVG as elements (`widget.svg`)

An `svg` is an element with a box; what is inside it is the engine's `SvgNode`s (CrystalGraphics' `com.crystalgraphics.svg`:
`SvgShape`, `SvgGroup`, `SvgText`, `SvgUse`...), each standing in the document as a twin element (`SvgTwin`, `svg.element(node)`)
the cascade styles. The twins **have no box of their own**: `BoxTree` skips them and CrystalGraphics' `SvgPainter` draws them, in the coordinates of the `svg`'s
`viewBox`, scaled into its box. They are styled by the same cascade as any element.

```java
SvgElement spinner = new SvgElement().viewBox(0, 0, 100, 100).addClass("spinner");
spinner.append(SvgShape.circle(50, 50, 40).addClass("track"));
parent.append(spinner);
// .spinner { width: 48px; height: 48px; }
// .track   { fill-color: transparent; stroke-color: #8cf; stroke-width: 8px; stroke-dasharray: 60 190; }

SvgElement potion = new SvgElement("mymod:textures/gui/potion.svg");   // a file, its shapes in reach of rules and Java
SvgElement icon = SvgElement.parse("<svg viewBox='0 0 24 24'><path d='M3 12 L10 19 L21 5' stroke='gold'/></svg>");
```

- **Presentation attributes are style.** `fill="red"` becomes `fill-color`, `stroke` becomes `stroke-color`, and
  `fill="url(#g)"` is the `fill` shorthand with that picture; every other attribute that is style keeps its name. They and a Java
  setter (`SvgShape.rect(...)`, `.presentation(...)`) are declarations of no specificity written before every rule, so a sheet's
  rule beats them and the built-in styles do not. `style="..."` is an inline declaration.
- **Geometry is style too** (`d`, `x`, `y`, `cx`, `cy`, `r`, `rx`, `ry`, `width`, `height`), so a rule can set it and a
  transition can animate it. `line`'s ends and a poly's points are not style: they are set from Java, or animated by SMIL.
- **`new SvgElement(path)`** reads a file, as `url()` names one; a missing or broken one is an empty `svg` and a warning naming it.
- **`SvgElement.parse(text)`** reads an SVG document into elements, or returns null with a warning. An element it does not
  read is skipped with what is inside it, **named once in a warning**.
- **Size**: its `viewBox`'s, or 300 by 150; with one side set the other follows the `viewBox`'s shape. What spills past the box
  is cut. With no `viewBox` one unit is one pixel.
- **Bare numbers** are pixels in an attribute, in `style=""` and in an `svg`'s own `<style>` (`stroke-width: 4`). A sheet of the
  app's writes units, except on `stroke-width`, `stroke-dasharray` and `stroke-dashoffset`, as on the web (`LengthPercent.parseOrNumber`).

**What draws, by element**

| Kind | Elements |
|---|---|
| Shapes | `path`, `rect`, `circle`, `ellipse`, `line`, `polyline`, `polygon` |
| Structure | `svg` (a nested one is a viewport), `g`, `a`, `switch`, `defs`, `symbol`, `use`, `view`, `foreignObject`, `image`, `title`, `desc`, `metadata`, `style` |
| Paint servers | `linearGradient`, `radialGradient` (with `stop`), `pattern`, on fills and strokes |
| Effects | `clipPath`, `mask`, `marker`, `filter` and every primitive |
| Text | `text`, `tspan`, `textPath` |
| Animation | `animate`, `set`, `animateTransform`, `animateMotion` with `mpath` |

- **Type selectors.** `text`, `tspan` and `image` are in the `svg` namespace (`svg|text`), since the UI has its own; every
  other tag is its lower-case name (`lineargradient`, `clippath`). In a drawing's own `<style>` the three need no prefix.
- **Attribute selectors** (`[cx="50"]`, `[data-kind]`) match what the file wrote, not values set from Java.
- **`clip-path`, `mask`, `filter`, `marker-*`, `fill` and `stroke` name an element by id**: `url(#id)`. An element outside an
  `svg` may name a `clipPath`, `mask` or `filter` inside one in the same document.
- **`use`** draws a copy that is styled on its own, in a shadow tree the document's sheets reach: it inherits from the `use`.
  Eight deep at most. `use` and `filter` also take `file.svg#id` in a picture that was loaded from a file.
- **Masks** take the web's region and units, `mask-type`, and CSS `mask-image` layers (gradients, pictures, `mask-size`,
  `-position`, `-repeat`, `-origin`, `-composite`). `mask-clip` is not read on a shape.
- **Filters** run as one graph on the GPU (`CgFilterGraph`): each primitive in its own `color-interpolation-filters` space
  (**linearRGB by default**, as Chromium's), cut to its subregion. An unknown input name reads the previous result. `feImage`
  takes a file, a `data:` address or `#id`; a web address draws nothing and says so once.
- **`foreignObject`** hosts real elements (a button, text) in the `svg`'s coordinates, scaled with the picture and drawn above its
  shapes. Its markup is not read from text: append to `svg.element(node)` in Java.
- **The stroke and fill properties** are registered with the web's names and values, and `stroke-*` and `fill-*` apply to
  pictures and text too (`CGUI_STYLE_RENDER_PIPELINE.md` § 8d). Of `vector-effect`'s values, only `non-scaling-stroke` draws.
- **Text** is shaped a stretch at a time, so kerning, ligatures and right-to-left runs hold; a character with a place of its own
  (`x y dx dy rotate`) starts a new stretch, and `textLength` sets each character apart. `text-anchor`, `dominant-baseline`,
  `alignment-baseline`, `baseline-shift`, `direction`, `white-space` and fonts by `lang` are read; `textPath` takes a path by id or its
  own `path`, `startOffset` and `side`.
- **Read only as an attribute or in `style=""`**, never from a rule: `writing-mode`, `text-orientation`, and `markers` in `paint-order`.

**Animation**

SMIL has the web's timing model (`SmilTiming`, a port of Blink's): lists of `begin` and `end` with offsets, other animations'
`id.begin`/`id.end`/`id.repeat(n)` and events (`id.click`), `min`, `max`, `restart`, `repeatCount`, `repeatDur`, `fill`;
`values`, `from`/`to`/`by`, `keyTimes`, `keySplines`, `keyPoints`, `calcMode`, `additive`, `accumulate`. `d` morphs between paths of
one shape. It writes through the style's animation slot, above every rule. Of the attributes that are not style, `viewBox`, `points`,
`class` and a `line`'s `x1 y1 x2 y2` animate. The clock is the `svg`'s: `currentTime()`, `setCurrentTime`, `pauseAnimations`, `unpauseAnimations`. From Java,
`svg.play("lid")` and `svg.stop("lid")` start and end one by its id, and `svg.animation("lid")` is the `SvgAnimation`, with
`onBegin`, `onRepeat` and `onEnd`.

**Interaction**

- A pointer over an `svg` is aimed at the shape under it (`SvgHit`: fill and the stroke as drawn, by `pointer-events`, viewports,
  `use`, text by its characters, and `clip-path`), so `:hover` and listeners work on a shape's twin. A `use` is hit as itself, not
  its copy.
- Events on a node with an `id` reach the picture's SMIL as `begin="id.click"` (`mousedown`, `mouseup`, `click`, `mouseover`,
  `mouseout`).
- `svg.onClick("wood", () -> ...)` hears a click on the shape or group with that id, or Enter and Space while it has focus;
  `onClick(node, ...)` takes a node made in Java. A click is the left button let go where it went down, for links and SMIL too.
  `onClick("wood", (x, y) -> ...)` is told where, in the drawing's units.
- `svg.onMove((x, y) -> ...)`, `onHover("wood", in, out)` and `onDrag("gem", (x, y) -> ..., dropped)` are the rest of the pointer.
  A drag is no click, and a press that doesn't move is.
- `svg.playersCanZoom(true)`: the wheel zooms round the pointer, up to 8 times, and a drag moves the drawing, never past its edge.
- `new SvgElement(path)` reads its file again when it is saved, or when a resource reload changes it (`SvgDocument.reload`): the
  file's nodes are replaced, what Java appended or set on the root stays, a file not well formed changes nothing. Any file it named
  (`<?xml-stylesheet?>`) counts. One made with `parse` has no file. `svg.src(path)` shows another file by the same rules, and
  `svg.onReload(() -> ...)` runs after either, for what Java had set on the old shapes.
- `svg.onLink(href -> ...)` receives a click on an `a`; `onLinkNode` gets the `a` itself. Nothing happens without one.
- `tabindex` makes a node focusable (a negative one by click only), set before the node is appended. The focused node gets a ring
  in its `outline-color`.
- A `<title>` is the tooltip of what it is in.
- Text can be selected and copied, unless `user-select: none`: `selectedText()`, `selectSubString`, `deselectAll`.

**From Java, without script**

**A name is looked up each time it is used**, so what takes an id works again after the file is read again. One nothing has
warns, and does nothing: `shape("x")` and its kin then give a node of a drawing nobody sees, never null.

```java
bar.shape("fill").width(health * 2);                 // SvgShape; text("name") is a SvgText, image("face") a SvgImage, animation("lid") an SvgAnimation
map.append("seen", SvgShape.circle(80, 40, 30));     // into the group or mask with that id
map.remove("fog");
hand.turn(90).moveTo(50, 50).resize(1.2f);           // on any node: each keeps the others, after the file's own transform
map.zoom(2).pan(20, 0);                              // at once, round the middle, in the drawing's units
map.zoomTo("wood");                                  // glides; showAll() goes back
map.showView("tower");                               // the file's <view id="tower">
float all = trip.lengthOf("road");
SvgPoint at = trip.pointAt("road", all * 0.6f);      // x, y, angle in degrees
SvgBounds wood = map.boundsOf("wood");               // isOn("road", x, y), shapeAt(x, y)
SvgShape.path(p -> p.move(0, 40).line(20, 30));      // a path from numbers
defs.append(SvgGradient.linear().id("hot").stop(0f, 0xFFFF5A4E).stop(1f, 0xFFFFD257));
```

- **Zooming is a camera** (`SvgCamera`, over `SvgDocument.view`): it looks at a part of the drawing, whose `viewBox` stays. A
  changed `viewBox` or a `showView` changes what the whole drawing is, and the camera then looks at part of that.
- Measuring more: `SvgGeometry` (`isPointInFill`, `isPointInStroke`, `ctm`, a text's characters one by one, `intersectionList`), and
  `svg.screenCTM(node)`. `svgDocument().target(id)` is `:target`.
- Editing: `SvgShape.getPathData`/`setPathData`, typed setters on each node, `inlineStyle`, `removeClass`. A setter of `SvgNode`'s
  gives back the node's own kind (`SvgTypedNode`), so a chain goes on.

**What a drawing gets wrong is logged once, by its file**: a `url(#id)`, `href`, `begin` or `end` that names nothing, a filter's `in`
no step made, `keyTimes`, `keyPoints` or `keySplines` of the wrong length. A paint that names nothing paints nothing, as in a browser. They are
checked as the drawing is painted, so what Java puts in first counts.

**`.svg` files.** The picture an `.svg` draws as a CSS image, a file icon or a window icon is the same engine (CrystalGraphics'
`SvgPicture`). A file that needs more than attributes and simple `<style>` rules (`@media`, `var()`, animation, `foreignObject`...) is
styled by this cascade through `SvgPictureEngine`: only the built-in styles reach it, `@media` asks the size it is drawn at, it
moves, and nothing in it is hovered or clicked. Its `currentColor` is the colour it is drawn in, as a still one's is. `CrystalGraphics/docs/SVG.md` has the limits on files from outside the game.

**Not there**: `script`, and the `on...` attributes; `xml:base`; `:hover` and a click inside a `use`'s copy; `text-rendering` on
`svg` text; `unicode-bidi: isolate` acts as `embed`; `requiredExtensions` always fails, and `systemLanguage` is matched against
`en-US`. Accessible names and roles are kept (`accessibleName()`) and nothing reads them aloud.

Harness: `cgui-svg` shows every kind above; `cgui-svg-icon` every shipped icon; `cgui-svg-cost` prints what a drawing costs a frame.

---

## 13. Harness scenes

```bash
python -I CrystalGraphics/tools/devbuild/harness.py --build --mode=cgui-gallery
```

| Mode | Covers |
|---|---|
| `cgui-gallery` | every widget, a page each, + theme toggle |
| `cgui-new-gallery` | the config kit and newer widgets |
| `cgui-text` | `UIText`: auto-size, wrap, font fallback, live binding |
| `cgui-text-stress` | many text nodes at once: shaping and layout cost, retained-shape reuse |
| `cgui-styling` | selectors, cascade, `!important`, transitions, background cross-fades |
| `cgui-visual-layers` | overflow masking, opacity isolation, scissor vs mask |

Every scene, with its switches: `harness-scenes/CLAUDE.md`. They stay open until the window is closed.
