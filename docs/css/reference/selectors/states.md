---
title: "States: every :hover, :checked and :disabled, and what sets each one"
description: Every state CSS can choose an element by, when an element has it, and how to set it from Java.
sidebar_position: 4
kind: reference
---

# States: every :hover, :checked and :disabled, and what sets each one

<!-- remake: python tools/studio/studio.py take css/reference/selectors/states -->

A light switch is the same switch whether it's on or off, but you'd paint it differently. **A state is something that's
true of an element for now**: the mouse is over it, it's ticked, it's disabled. In a selector, a state is a colon and a
name after whatever you'd normally write, and the rule is used only while the element has that state.

<p><img src="../../../../images/css/reference/selectors/states/overview.webp" alt="One Accept button in four states. At rest it is dark gold. With the mouse over it, :hover, it is bright gold. While it is pressed, :active, it is dark brown with a pale border. Disabled, it is grey and faded" width="724"></p>

```css
button {
    background: #8c6a2f;
}

button:hover {
    background: #b8862b;
}
```

The button is dark gold, and lighter while the mouse is over it. You never add or remove `:hover` yourself: CrystalGUI
does.

[Lesson 8, States: style elements when they're hovered, pressed or disabled](../../core/08-states.md) teaches states from
the start, with something to try on each step. This page is for looking one up. Each table says **what sets the state**,
because that's usually the question.

| You want to react to | Look in |
|---|---|
| the mouse, or a press | [What the player is doing](#what-the-player-is-doing) |
| Tab, or typing | [Focus](#focus) |
| what's in a text box, or whether something is ticked | [What the element holds](#what-the-element-holds) |
| whether players can use it | [Whether it can be used](#whether-it-can-be-used) |
| a dialog or a menu being open | [Open and closed](#open-and-closed) |
| something your own Java knows | [States your Java sets](#states-your-java-sets) |
| the language of the text | [Language and direction](#language-and-direction) |
| where a list is scrolled to | [Scroll markers](#scroll-markers) |

---

## What the player is doing

| State | An element has it while | Set by | Try |
|---|---|---|---|
| `:hover` | the mouse is over it, or over an element inside it | the player | `button:hover { background: #b8862b; }` |
| `:active` | it's being pressed, or something inside it is, with the left mouse button, or with Space or Enter while it has focus | the player | `button:active { background: #70542f; }` |

---

## Focus

| State | An element has it while | Set by | Try |
|---|---|---|---|
| `:focus` | it's the element that gets the player's key presses, however it got there | a click, Tab, or `focus()` in Java | `textfield:focus { border: 1px solid gold; }` |
| `:focus-visible` | it has focus and the player needs to see where: after Tab, and always for a text box | the same, but not a click on a button | `button:focus-visible { outline: 2px solid gold; }` |
| `:focus-within` | it has focus, or an element inside it does | the same | `.options:focus-within { background: #3d2e20; }` |

Here a panel, `.options`, holds a text box and a button, with these three rules:

```css
textfield:focus {
    outline-color: #ffd257;
}

button:focus-visible {
    outline: 3px solid #ffd257;
}

.options:focus-within {
    background: #5c4526;
}
```

<p><img src="../../../../images/css/reference/selectors/states/focus.webp" alt="A slate panel with a text box and an OK button, four times. With nothing focused, nothing is gold. After a click on the text box, its focus ring is gold and the panel turns brown. After Tab to the button, the button has a gold outline and the panel is brown. After a click on the button, the panel is brown but the button has no outline" width="880"></p>

A focused text box already has a focus ring from the built-in styles, so the first rule only changes its colour. The
panel turns brown whenever anything inside it has focus. The button's outline only comes with Tab: a player who
clicked it knows where they are, so a click gives it `:focus` but not `:focus-visible`.

**Which elements can have focus?** Most elements that players use, such as buttons, checkboxes, switches, sliders and text boxes, can have focus. An
`ActionButton` can't, and neither can a plain `UIElement` or a `UIText`. You can change that for any element in Java.
For example, this lets a panel have focus:

```java
panel.setFocusPolicy(FocusPolicy.CLICK);        // import com.crystalgui.ui.input.FocusPolicy
```

Replace `CLICK` with one of these to choose how players can give it focus:

| Value | By clicking it | With **Tab** |
|---|---|---|
| `FocusPolicy.CLICK` | yes | yes |
| `FocusPolicy.FOCUSABLE` | no | yes |
| `FocusPolicy.CLICK_NOT_TABBABLE` | yes | no |
| `FocusPolicy.NONE` | no | no |

Your Java can give focus to an element too, unless its value is `NONE`. For example, once the board is in its window,
`document().focus().requestFocus(name)` gives it to the text box.

---

## What the element holds

| State | An element has it while | Set by | Try |
|---|---|---|---|
| `:checked` | a `Checkbox` is ticked, a `Switch` is on, a `Tab` is the open one, or a `MenuItem` is selected | the player, or the element's own setter in Java | `switch:checked { background: gold; }` |
| `:indeterminate` | a `ProgressBar` doesn't know how much is done | a progress bar with no fraction | `progressbar:indeterminate { opacity: 0.6; }` |
| `:blank` | a `TextField` is empty, or an `ItemSlot` or `ItemView` has no item | what's in it | `itemslot:blank { opacity: 0.5; }` |
| `:placeholder-shown` | a `TextField` is empty and has a hint. The hint itself is only drawn while the text box has focus | what's in it | `textfield:placeholder-shown { color: #b8a88f; }` |
| `:valid` | a `TextField` or a `TextControl` holds something that's allowed. Elements that check nothing never have it | the element's own check | `textfield:valid { color: lightgreen; }` |
| `:invalid` | it holds something that isn't allowed | the element's own check | `textfield:invalid { color: tomato; }` |
| `:required` | it has the `required` attribute | your Java, with that attribute | `textfield:required { border: 1px solid gold; }` |
| `:optional` | players can type in it, and it hasn't got that attribute | the same attribute, left off | `textfield:optional { border: 1px solid gray; }` |
| `:default` | it has the `default` attribute, such as the button that Enter presses | your Java, with that attribute | `button:default { font-weight: bold; }` |

Each card has the element twice, without the state and with it, and one rule with the card's selector gives the
element that has the state a gold outline, such as:

```css
checkbox:checked {
    outline: 3px solid #ffd257;
    outline-offset: 4px;
}
```

<p><img src="../../../../images/css/reference/selectors/states/holds.webp" alt="Five slate cards, each with two of an element. A checkbox unticked, then ticked and outlined. A switch off, then on and outlined. A progress bar at 60 percent, then one with no fraction, outlined. A text box with the word Fang, then an empty one with a hint, outlined: the hint itself only shows while it has focus. A text box with the hint Nickname, then one with the hint Name and the required attribute, outlined" width="880"></p>

**To find out if another element uses one of these,** open its Java class, as you do to find its type. If it has
`isChecked()`, it uses `:checked`. `isBlank()` is for `:blank`, `isInvalid()` is for `:invalid`, `checksInput()` is for
`:valid`, `isPlaceholderShown()` is for `:placeholder-shown`, and `isIndeterminate()` is for `:indeterminate`. If you
can't find the method, look in the class it extends. `UIElement` has all six too, but only its `isInvalid()` can answer
`true`.

---

## Whether it can be used

| State | An element has it while | Set by | Try |
|---|---|---|---|
| `:disabled` | it's switched off | `setEnabled(false)` | `button:disabled { color: #b8a88f; }` |
| `:enabled` | it isn't switched off, which includes elements nobody could press anyway, such as text | `setEnabled(true)`, the usual | `button:enabled { font-weight: bold; }` |
| `:read-write` | players can type in it | a `TextField` or `TextEditor` that isn't disabled or read-only | `texteditor:read-write { background: #1e1a14; }` |
| `:read-only` | players can't type in it. **Every other element has this, panels included,** so write a type with it | the opposite of the one above | `texteditor:read-only { opacity: 0.7; }` |

---

## Open and closed

| State | An element has it while | Set by | Try |
|---|---|---|---|
| `:open` | it's a `Dialog`, `Popover`, `Menu` or a dropdown's list, and it's open | opening it | `dialog:open { border: 1px solid gold; }` |
| `:popover-open` | the same, without dialogs | opening it | `menu:popover-open { border: 1px solid gold; }` |
| `:modal` | it's a dialog that blocks everything behind it | `showModal()` | `dialog:modal { border: 2px solid gold; }` |
| `:has-slotted` | it's a `slot` that has been given contents to show | contents put into the element the slot belongs to. See [Attributes and slots](attributes-and-slots.md) | `slot:has-slotted { padding: 4px; }` |
| `:occluded` | it's a `SceneMarker` in a 3D view, and it's behind a block | where the camera is | `scenemarker:occluded { opacity: 0.2; }` |

---

## States your Java sets

| State | An element has it while | Set by | Try |
|---|---|---|---|
| `:state(name)` | your Java says so. The name is yours | `setState("accepted", true)` on the element. [Lesson 8](../../core/08-states.md#give-your-own-element-a-state) shows how | `.quest:state(accepted) { background: darkolivegreen; }` |
| `:state(exiting)` | your Java has removed it, and it's playing its way out before it goes | CrystalGUI, on an element with `exitOnRemove(true)`. [Let an element finish leaving](../motion/animations.md#let-an-element-finish-leaving) shows how | `.note:state(exiting) { opacity: 0; }` |
| `:link` | it has a link address | `set(Attribute.HREF, "https://...")` | `text:link { color: #7bb3ff; }` |
| `:any-link` | the same. Stylesheets from the web also write it `:-webkit-any-link` | the same | `text:any-link { color: #7bb3ff; }` |
| `:target` | it's the one your app is pointing the player at | `set(Attribute.TARGET, true)` | `.quest:target { outline: 2px solid gold; }` |
| `:root` | it's the root element: your app's document, which everything else is inside | CrystalGUI | `:root { --quest-gold: #d9a93f; }` |
| `:defined` | always. On the web it's false for an element whose code hasn't loaded yet | CrystalGUI | `button:defined { color: white; }` |

Each card has two pieces of text, and only the second has the attribute from the table:

```css
text:link {
    color: #7bb3ff;
}

.quest:target {
    outline: 2px solid #ffd257;
}

text:lang(ja) {
    color: #ffd257;
}
```

<p><img src="../../../../images/css/reference/selectors/states/java.webp" alt="Three slate cards with two pieces of text each. With an href on the second, it's light blue. With is-target on the second quest, it has a gold outline. With lang set to ja on the second, it's gold" width="880"></p>

---

## States of CrystalGUI's windows

CrystalGUI sets these on its own windows, and its theme plays their movements from them. **Only a [theme](../../core/15-themes.md) can use them,** because an app's stylesheet
can't reach the window that the app is in.

| State | A window has it while | Try |
|---|---|---|
| `:state(opening)` | it's appearing | `window:state(opening) { animation: grow 200ms ease-out both; }` |
| `:state(closing)` | it's closing. The window goes when the animation is over | `window:state(closing) { animation: shrink 150ms ease-in both; }` |
| `:state(minimising)` | it's going down to CrystalGUI's taskbar | `window:state(minimising) { animation: sink 250ms ease-in both; }` |
| `:state(restoring)` | it's coming back from there | `window:state(restoring) { animation: rise 300ms ease-out both; }` |
| `:state(leaving)` | CrystalGUI's desktop is being hidden, and the window goes with it | `window:state(leaving) { animation: shrink 150ms ease-in both; }` |
| `:state(maximized)` | it fills the desktop | `window:state(maximized) { border-radius: 0; }` |
| `:state(pinned)` | the player has pinned it, so it stays in front of the other windows | `window:state(pinned) { border-color: gold; }` |
| `:state(active)` | it's the window that gets the player's key presses | `window:state(active) { border-color: gold; }` |

---

## Language and direction

| State | An element has it while | Set by | Try |
|---|---|---|---|
| `:lang(ja)` | its language is Japanese. `:lang()` takes any language tag, or several with commas, and `en` also matches `en-GB` | `set(Attribute.LANG, "ja")` on the element, or on anything it's inside. The nearest one counts | `text:lang(ja) { font-size: 24px; }` |
| `:dir(ltr)` | always, because CrystalGUI lays every element out from left to right | nothing | `text:dir(ltr) { text-align: left; }` |
| `:dir(rtl)` | never, for the same reason. The rule is read and not used | nothing | `text:dir(rtl) { text-align: right; }` |

---

## Scroll markers

These are for the dots under a carousel, which [Carousels and scroll markers](../layout/scrolling/carousels.md) explains.

| State | A marker has it while | Set by | Try |
|---|---|---|---|
| `:target-current` | the list is scrolled to that marker's slide | the scrolling | `.slide::scroll-marker:target-current { background: gold; }` |
| `:target-before` | its slide is before the one scrolled to | the scrolling | `.slide::scroll-marker:target-before { opacity: 0.5; }` |
| `:target-after` | its slide is after the one scrolled to | the scrolling | `.slide::scroll-marker:target-after { opacity: 0.5; }` |

While a [view transition](../motion/view-transitions.md#active-view-transition) is running there's also
`:active-view-transition`, explained on that page.

---

## How states combine

- **Several states in a row all have to be true:** `checkbox:checked:hover` is a ticked checkbox with the mouse over it.
- **`:not()` turns one round:** `button:not(:disabled):hover` is a hovered button that players can actually press.
- **`:is()` takes any of several:** `button:is(:hover, :focus-visible)` is either. CSS from the web sometimes writes it
  `:-webkit-any()`, which is read as `:is()`.
- **A state counts the same as a class** when two rules disagree.
- **Some states from browsers never happen here,** such as `:visited` and `:fullscreen`, and three belong to printing:
  `:first`, `:left` and `:right`. A rule with one loads and is never used.
  [Stylesheets written for a browser](../web-compatibility.md#states-that-never-match) lists them.
- **A name CrystalGUI doesn't know at all is a mistake,** and the game's log says so. The whole rule is skipped, even
  if it lists other selectors with commas. Inside `:is()` or `:where()`, only that one entry is.
