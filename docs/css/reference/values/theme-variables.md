---
title: "Theme variables: the colours, sizes and motion every theme sets"
description: The 54 general variables your CSS can use from any theme, what CrystalGUI uses each one for, the variables that decide how its UI moves, and the lines at the top of a theme file.
sidebar_position: 8
kind: reference
---

# Theme variables: the colours, sizes and motion every theme sets

<!-- remake: python tools/studio/studio.py take css/reference/values/theme-variables -->

A player who likes a light theme opens your shop, and it's the only dark window on the screen. If its colours had come from
the theme, it would have changed with everything else.

**A theme is a set of CSS variables that are already filled in**, such as `--accent` for its main colour. Use them with
`var()`, and your page follows whichever theme it's in:

```css
.panel {
    background: var(--surface-raised);
    color: var(--fg);
}
```

<p><img src="../../../../images/css/core/15-themes/make.webp" alt="One small shop in four themes. Its stylesheet is the same each time, and only the theme's variables change" width="880"></p>

CrystalGUI's two themes, *Crystal Dark* and *Crystal Light*, set the **general variables** on this page. A theme
of your own gets all of them too, so it only sets the ones it changes. Every theme also has the [motion variables](#motion), which decide
how long elements take to move and fade. [Lesson 15](../../core/15-themes.md) makes two themes from nothing,
and lets players switch between them.

Here's a window with some of CrystalGUI's own elements in *Crystal Dark*. Each number marks a colour, and the list
beside the picture names the general variable it comes from. A page has no built-in background, so this one comes from
its own rule, `background: var(--surface-panel);`:

<img src="../../../../images/css/reference/values/theme-variables/general-map.webp" alt="A window in Crystal Dark with a text box, a button and a progress bar, with six numbered outlines naming the general variable behind each colour" width="880">

You can use a general variable in your own rules, or change it in your theme. Here's how to do both with a colour and a
size:

```css
/* in your stylesheet: use the theme's value */
.panel {
    background: var(--surface-raised);
    border-radius: var(--radius-control);
}
```

```css
/* in your theme file: change its value for every element in this theme */
theme {
    --surface-raised: #3d2e20;
    --radius-control: 4px;
}
```

---

## Backgrounds

You can use each one in `background`, as in `background: var(--surface-base);`:

| Variable | What CrystalGUI uses it for |
|---|---|
| `--surface-base` | menus, a dialog's title bar, and text boxes that can't be used |
| `--surface-panel` | dialogs, and windows if their glass can't be drawn |
| `--surface-raised` | buttons, checkbox squares, switches, and the empty part of a slider's line |
| `--surface-recessed` | text boxes |
| `--surface-editor` | the main area in some of its editor apps |
| `--surface-overlay` | pop-up panels in its editor apps, and the taskbar if its glass can't be drawn |
| `--surface-borrowed` | editor tabs for files that come from a library |

---

## Text and borders

Use the first five in `color`, as in `color: var(--fg-secondary);`. Use the rest in borders and
lines, as in `border: 1px solid var(--border-base);`:

| Variable | What CrystalGUI uses it for |
|---|---|
| `--fg` | ordinary text in its own elements, such as buttons, menus and window titles |
| `--fg-secondary` | quieter text, such as a tooltip's description |
| `--fg-hint` | the hint in an empty text box, and the keyboard shortcuts in menus |
| `--fg-disabled` | text on buttons, menu items and other elements that can't be used |
| `--fg-on-accent` | light text and icons on a strong colour, such as a window's close button when players point at it |
| `--border-base` | the edges of menus, and the lines between groups of menu items |
| `--border-strong` | edges that should stand out, and the line between two panels while players point at it |
| `--border-field` | the borders of search boxes in its editor apps |
| `--divider` | the line between two panels that players can resize |

---

## The main colour, and what players are doing

Use the main colours wherever something should stand out, as in
`background: var(--accent);`. Use the other background colours for states, as in
`.row:hover { background: var(--hover-bg); }`:

| Variable | What CrystalGUI uses it for |
|---|---|
| `--accent` | the theme's main colour, such as the filled part of a progress bar |
| `--accent-hover` | a different shade of it, for when players point at something in its editor apps |
| `--accent-soft` | a quieter version, such as the selected item in its editor apps' file lists |
| `--hover-bg` | a menu item that's highlighted, and a checkbox's square when players point at it |
| `--pressed-bg` | a button while players point at it or press it |
| `--selection-bg` | the selected row in its editor apps' lists |
| `--selection-inactive-bg` | the same row, when players are using something else |
| `--focus-ring` | the outline around what players reach with the keyboard. Use it like this: `outline: 2px solid var(--focus-ring);` |

---

## Messages

Use the first six for text and lines, as in `color: var(--error);`. The four with `-icon` are brighter, so
they're better for small icons, as in `color: var(--error-icon);`:

| Variable | What CrystalGUI uses it for |
|---|---|
| `--error` | text in a text box that isn't allowed, and a window's close button when players point at it |
| `--warning` | warnings in its editor apps |
| `--info` | information in its editor apps |
| `--success` | a ticked checkbox's square, a switch that's on, and the filled part of a slider's line |
| `--modified` | words that match a search, in its editor apps. Its name means *changed*, so use it for anything that players have changed |
| `--link` | links in formatted text |
| `--error-icon`, `--warning-icon`, `--info-icon` | icons beside errors, warnings and information in its editor apps |
| `--success-icon` | code that's running, in its editor apps |

---

## Corners, lines and text

A theme changes more than colours. Here's one window in six themes, and each theme only sets the lines above its picture.
The window's own CSS is the same in all six:

<img src="../../../../images/css/reference/values/theme-variables/shapes.webp" alt="A window with a text box, a checkbox and a button, in six themes. With no changes, its corners are slightly round. With both radius variables at 0, every corner is square. With 20px and 12px, the text box and the button have round ends and the checkbox is a circle. With --font-ui set to JetBrains Mono, every letter is equally wide, in the title bar too. With --font-size-body at 26px, the page's text and its button are bigger. With --border-width at 5px, the text box has a thick border" width="880">

<details>
<summary>The window's CSS, and one of the themes</summary>

```css
/* The window's stylesheet. A text box has no border of its own, so this gives it one */
.page {
    background: var(--surface-panel);
    color: var(--fg);
}

.line {
    flex-direction: row;
    align-items: center;
    gap: 10px;
}

textfield {
    border: var(--border-width) solid var(--border-base);
}
```

```css
/*
 * @theme  Shapes
 * @id     mymod:shapes
 * @kind   dark
 */
theme {
    --radius-control: 0;
    --radius-small: 0;
}
```

</details>

---

### Corners

Use these in `border-radius`, as in `border-radius: var(--radius-control);`:

| Variable | What CrystalGUI uses it for | In both its themes |
|---|---|---|
| `--radius-small` | the corners of a checkbox's square and of the items in a menu | `4px` |
| `--radius-control` | the corners of buttons, text boxes, menus and tooltips | `8px` |
| `--radius-card` | the corners of the number on a taskbar button | `12px` |
| `--radius-panel` | the corners of the panels that open from the taskbar, such as the launcher | `16px` |
| `--radius-pill` | ends that are completely round, such as a switch's | `999px` |

---

### Lines and space

Use the first one in `border` and `outline`, as in `border: var(--border-width) solid var(--border-base);`, and the second
one in `gap`, as in `gap: var(--panel-gap);`:

| Variable | What CrystalGUI uses it for | In both its themes |
|---|---|---|
| `--border-width` | how thick the lines are around menus, tooltips and the element with focus | `2px` |
| `--panel-gap` | the space between panels in its editor apps | `6px` |

---

### Fonts

Use these in `font-family`, as in `font-family: var(--font-mono);`:

| Variable | What CrystalGUI uses it for | In both its themes |
|---|---|---|
| `--font-ui` | all text, until a rule chooses another font | `"IBM Plex Sans", "Twemoji"` |
| `--font-mono` | code, whose letters are all equally wide so that lines of it match up | `"JetBrains Mono", "IBM Plex Sans"` |

- **The second name is a fallback**, for letters the first font doesn't have. *Twemoji* draws the emoji, so keep it at the
  end of your own `--font-ui`: `--font-ui: "Minecraft", "Twemoji";`.
- **`--font-ui` changes a whole app.** If you give a theme to one panel instead, the panel's text still inherits the font
  around it. Ask for the theme's font in your own rule: `.panel { font-family: var(--font-ui); }`.

---

### Text sizes

Use these in `font-size`, as in `font-size: var(--font-size-heading);`:

| Variable | What CrystalGUI uses it for | In both its themes |
|---|---|---|
| `--font-size-caption` | the keyboard shortcuts in menus | `14px` |
| `--font-size-small` | a window's title, and a tooltip's description | `16px` |
| `--font-size-label` | smaller text beside a title, such as the word that marks a running app in the launcher | `18px` |
| `--font-size-body` | all text, until a rule chooses another size | `20px` |
| `--font-size-title` | the names of apps in the launcher | `22px` |
| `--font-size-heading` | the biggest headings in its editor apps | `28px` |

---

## Glass and shadows

**`--glass` is the frosted glass behind CrystalGUI's taskbar, its windows' title bars and the panels that open from the
taskbar.** It holds a whole `backdrop-filter`, so you can use any [filters](../images/filters.md) in it, or `none` for no
glass. `--shadow-popup` is the shadow under menus and dialogs.

Here's one window in four themes. Its page has the rule `.page { backdrop-filter: var(--glass); }`, so the glass covers the
whole window, not only its title bar. With `blur(4px)`, you can still make out the garden behind it. With `none`, there's
no glass at all, so the window is solid. The last theme swaps the menu's soft shadow for a hard edge under it:

<img src="../../../../images/css/reference/values/theme-variables/glass.webp" alt="A window with an open menu in front of a garden, in four themes. With no changes, the garden is a soft blur behind the whole window. With --glass at blur(4px) saturate(2), the garden is clearer and its colours are stronger. With --glass at none, the window is solid dark grey. With --shadow-popup at 0 8px 0 #000000A0, the menu has a hard dark edge under it instead of a soft shadow" width="880">

This is the second and the last one in a single theme:

```css
theme {
    --glass: blur(4px) saturate(2);
    --shadow-popup: 0 8px 0 #000000A0;
}
```

| Variable | What CrystalGUI uses it for | In *Crystal Dark* |
|---|---|---|
| `--glass` | that glass. Use it as `backdrop-filter: var(--glass);` | `blur(16px) saturate(1.25) luminosity(0.3) tint(var(--glass-tint)) noise(0.02)` |
| `--glass-tint` | the colour that the glass adds | `#20202013` |
| `--shadow-popup` | the shadow under menus and dialogs. Use it as `box-shadow: var(--shadow-popup);` | `0 15px 30px #0000003D` |

- **Give a panel of your own a colour for themes with no glass**, or players see straight through it there. Add
  [fallback()](../images/filters.md#the-fallback-colour) after the variable, as in
  `backdrop-filter: var(--glass) fallback(#191a1c);`.
- **The taskbar uses the player's theme**, so your app's theme only changes the glass in its own windows.

---

## Motion

**A motion variable holds a time and an easing together**, such as `300ms ease-out`. The time is how long a change takes,
and the easing is how its speed changes on the way. Put the variable in a [transition](../motion/transitions.md#transition)
where those two would go:

```css
.drawer {
    transform: translateX(10px);
    transition: transform var(--motion-move);
}

.shelf:hover .drawer {
    transform: translateX(90px);
}
```

Now the theme decides how your drawer slides. Here's that CSS three times, with a different `--motion-move` each time:

<img src="../../../../images/css/reference/values/theme-variables/motion-move.webp" alt="A clip of three drawers. The mouse moves onto them, and they slide to the right. With 300ms and cubic-bezier(0, 0, 0, 1), the drawer sets off fast and stops gently. With 700ms and spring(0.5), it goes past its place and swings back. With 1s and ease-in-out, it starts and stops slowly" width="600">

The first drawer uses CrystalGUI's own value: it sets off fast and stops gently. The second goes past its place, then
swings back. The third takes a whole second, and starts and stops slowly.

**The ones with `fade` are for colours and `opacity`, and the ones with `move` are for an element's position and size.**
Every theme starts with these values:

| Variable | What CrystalGUI uses it for | Every theme's value |
|---|---|---|
| `--motion-fade-fast` | the colours of taskbar buttons when players point at them, tooltips, and menus as they close | `150ms ease-out` |
| `--motion-fade` | dialogs as they appear, and menus as they open | `250ms ease-out` |
| `--motion-fade-slow` | a taskbar button's colour going back to normal after it asked for attention | `450ms ease-out` |
| `--motion-move-fast` | a switch's round knob, and a taskbar button sliding to its new position | `150ms ease-out` |
| `--motion-move` | the small pictures of windows above the taskbar | `300ms cubic-bezier(0, 0, 0, 1)` |
| `--motion-move-slow` | windows as they open | `350ms cubic-bezier(0, 0, 0, 1)` |
| `--motion-leave` | windows as they close | `200ms cubic-bezier(0.333333, 0.666667, 0.666667, 1)` |

To change one, set it in your theme file. If your app uses this theme, its windows grow slightly past
their full size as they open, then settle:

```css
theme {
    --motion-move-slow: 500ms spring(0.4);
}
```

- **Only use [spring()](../motion/transitions.md#transition) in the ones with `move`.** A fade can't go past its final
  colour, so a spring makes it flicker.
- **To wait before the change starts, add a second time after the variable**, as in
  `transition: transform var(--motion-move) 150ms;`. That waits 150 milliseconds.
- **You can set one on an element too**, as in `.shelf { --motion-move: 700ms spring(0.5); }`. It changes that element and
  everything inside it.
- **In Java, use `EffectTiming.of(drawer, "--motion-move", "300ms ease-out")`** as the timing of an
  [animation you start yourself](../motion/web-animations-api.md#animate). It gives you the variable's value on `drawer`, or
  `300ms ease-out` if nothing sets it.
- **CrystalGUI has a variable for each of its windows' motions too**, such as `--window-open-motion`. They're in
  [base.css](../../../../core/src/main/resources/assets/crystalgui/ui/themes/base.css), with a comment that says what uses
  each one. Your app's theme changes how its own windows move, but the taskbar always uses the **player's** theme.

---

## The taskbar

`--attention` and `--attention-mark` colour a taskbar button whose app needs the player: its background, and the
line under it. The taskbar always uses the **player's** theme, so your app's theme can't change it. You can
still use these colours in your own rules, as in `background: var(--attention);`.

---

## Specific variables

CrystalGUI also has hundreds of **specific** variables, such as `--tooltip-bg`. [Lesson 15](../../core/15-themes.md#3-find-the-variable-behind-a-colour) shows how to
find the one you need. They're all in [base.css](../../../../core/src/main/resources/assets/crystalgui/ui/themes/base.css),
in a section for each group of elements. Where dark and light themes need different colours, `base.css` uses
`light-dark()`, so your theme gets the ones for its `@kind`.

---

## Text colour

**Text you make doesn't use `--fg` by itself.** Until you give it a colour, it's white, even in a light theme. To use
the theme's colour for all of your page's text, set it on your page's main container. The text inside inherits it:

```css
.board {
    color: var(--fg);
}
```

---

## The lines at the top of a theme file

Every theme needs `@theme`, `@id` and `@kind`. The other lines are optional. **Put each one on a line of its own**, or
CrystalGUI reads the next `@` line as part of the first one's value:

| Line | What you can write | What it does |
|---|---|---|
| `@theme   Wolf den` | any name | says that this file is a theme, and names it. If two themes have the same name, lists of themes show their ids too |
| `@id      wolfquest:wolf-den` | your mod's id, a colon and a name. Use lowercase letters, numbers, `_`, `.` and `-`. After the colon, you can use `/` too | its unique name. A second theme with the same id replaces the first one |
| `@kind    dark` | `dark`, `light` or `high-contrast` | icons use it to choose their light or dark version, and `light-dark()` uses it to choose a colour. If the player chooses a `high-contrast` theme, it's used everywhere |
| `@extends crystalgui:crystal-dark` | the id of another theme. `crystalgui:crystal-dark` and `crystalgui:crystal-light` are CrystalGUI's own | starts from that theme's variables and rules |
| `@editor-scheme crystalgui:islands-dark` | the id of a colour scheme for code | if you give an app or an element this theme, its code editors use these colours |
| `@author  Luna` | any name | says who made it |

- **Without `@extends`, a theme starts from *Crystal Dark*, or from *Crystal Light* if it's `@kind light`.** So you only
  set the variables you want to change.
- **Use `@kind light` for a light theme.** `@extends crystalgui:crystal-dark` under a light theme would give it dark
  backgrounds.
- **Your plugin can list your themes in any order**, even if one extends another.
