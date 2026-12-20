---
title: "Theme variables: the colours and sizes every theme sets"
description: The 42 general variables your CSS can use from any theme, what CrystalGUI uses each one for, and the lines at the top of a theme file.
sidebar_position: 8
kind: reference
---

# Theme variables: the colours and sizes every theme sets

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

CrystalGUI's two themes, *Crystal Dark* and *Crystal Light*, set all 42 of the **general variables** on this page. A theme
of your own gets them all if it starts from either one. [Lesson 15](../../core/15-themes.md) makes two themes from nothing,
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
| `--surface-glass` | its own stylesheets don't use this one. It's a see-through background, so you can use it over glass |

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

## Sizes

Use the first two in `border-radius`, as in `border-radius: var(--radius-panel);`, and the last one in `gap`,
as in `gap: var(--panel-gap);`:

| Variable | What CrystalGUI uses it for | In both its themes |
|---|---|---|
| `--radius-control` | the corners of buttons, text boxes and tooltips | `8px` |
| `--radius-panel` | the corners of bigger panels, such as the launcher | `16px` |
| `--panel-gap` | the space between panels in its editor apps | `6px` |

---

## The taskbar

`--attention`, `--attention-mark`, `--attention-clear` and `--attention-held` colour a taskbar button
whose app needs the player. The taskbar always uses the **player's** theme, so your app's theme can't change it. You can
still use these colours in your own rules, as in `background: var(--attention);`.

---

## Specific variables

CrystalGUI also has hundreds of **specific** variables, such as `--tooltip-bg`. [Lesson 15](../../core/15-themes.md#3-find-the-variable-behind-a-colour) shows how to
find the one you need. Most are in [base.css](../../../../core/src/main/resources/assets/crystalgui/ui/themes/base.css),
and [crystal-dark.css](../../../../core/src/main/resources/assets/crystalgui/ui/themes/crystal-dark.css) and
[crystal-light.css](../../../../core/src/main/resources/assets/crystalgui/ui/themes/crystal-light.css) set the rest.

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

- **Start from *Crystal Dark* or *Crystal Light*.** Without `@extends`, your theme has no general variables except the
  ones you set. Specific variables that are made from the others have no value, so the built-in elements use their
  fallbacks, such as grey buttons.
- **Use `@kind light` and `@extends crystalgui:crystal-light` for a light theme.** Then its other colours start light
  too.
- **Your plugin can list your themes in any order**, even if one extends another.
