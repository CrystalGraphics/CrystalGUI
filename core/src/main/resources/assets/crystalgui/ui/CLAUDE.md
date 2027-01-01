# `ui/`: the built-in CSS

> Loads itself when you read any file here. It never ships: the build leaves `CLAUDE.md` out of the jar.

**CrystalGUI's users learn CSS by reading these sheets.** So a rule has to be easy to find, easy to read and easy for a
theme to change, not only look right.

**Before your first edit**, read [`dev-docs/CGUI_STYLESHEETS.md`](../../../../../../../dev-docs/CGUI_STYLESHEETS.md), then all of the file you're changing.
For a new file, also read `styles/workbench/breadcrumbs.css`, a small one, and copy its shape.

## What good looks like

This is a link in a notification, before and after these sheets were rewritten:

```css
/* Before */
.__notification__ .__action__ {
    font-size: 14px;
    color: var(--notifications-link-fg, #4A88C7);
    flex-shrink: 0;
    padding-bottom: 4px;
    cursor: pointer;
}

.__notification__ .__action__.__action-secondary__ {
    color: var(--notification-secondary-fg, #8A8D94);
}
```

```css
/* After */
.notification-action {
    flex-shrink: 0;
    /* A text with no size or padding is never measured, so it would have no size */
    padding-bottom: 4px;
    color: var(--notifications-link-fg);
    font-size: var(--font-size-caption);
    cursor: pointer;

    &:state(secondary) {
        color: var(--notification-secondary-fg);
    }
}
```

| What changed | Why |
|---|---|
| `.__notification__ .__action__` → `.notification-action` | the name says whose it is, so it needs no ancestor, and one search finds everything about it |
| `.__action-secondary__` → `:state(secondary)` | it's a condition, not a piece. An app's class can't switch it on by accident |
| `, #4A88C7` is gone | a theme's variable always has a value. The copy was a second colour to keep in step |
| `14px` → `var(--font-size-caption)` | a theme can change it |
| the state is nested | everything about the link is in one place |
| the comment stays | without it, someone deletes `padding-bottom` and the link vanishes |

## Common jobs

**Change how something looks.** Search `styles/` for its name and edit the rule that's there. If it only has to be a
different colour, the answer is often its line in `themes/base.css`, with no rule changed.

**Style something that changes.** Java says what is true, and the sheet says how that looks:

```java
setState("collapsed", collapsed);                     // not addClass, and not getStyle()
```

```css
graphnode:state(collapsed) .node-controls { display: none; }
```

Use CSS's own state if there is one: `:checked`, `:disabled`, `:open`, `:hover`, `:focus-within`.

**Give something a colour.** Three steps, and stop at the first that fits:

1. A variable of the component's own already means this: use it.
2. Add one to the component's group in `themes/base.css`, worked out from a main variable:

   ```css
   --badge-bg: rgb(from var(--accent) r g b / 20%);              /* a see-through main colour */
   --badge-edge: light-dark(#FFFFFF80, var(--border-base));      /* light themes first, then dark */
   ```

3. A literal for every theme, only if the colour means the same in all of them, such as Minecraft's own slot.

Never put it in `crystal-dark.css` alone. Those two files hold only main colours, and light themes would miss it.

**Add a component.** Its file goes in the folder that owns it, with a header, a line in `crystal.css` and a group in
`themes/base.css`. If Ore should draw it with sprites, add a file of the same name in `ore/`.

## When a rule doesn't win

Find out which of these it is. Never answer with `!important`, an id, another ancestor, a repeated class or a second rule
further down: each one makes the next person need a stronger one.

| What you see | Look for | Fix |
|---|---|---|
| nothing happens at all | a name Java doesn't set, or a piece inside a shadow tree | correct the name, or use `slider::part(thumb)` |
| another folder's rule wins | the layers: `base`, `widgets`, `features`, `workbench`, `apps`, `desktop`. A later one always wins | put the rule in the folder that owns the element |
| another rule in the same folder wins | two rules for one piece | merge them |
| it's right in Crystal and wrong in another theme | a literal, or a variable that isn't worked out from a main one | work it out in `base.css` |
| it's right until Java runs | `getStyle()` in the widget | set a state instead. Java only writes what it has to measure, such as where a window flies to |

## Values

| For | Write |
|---|---|
| corners | `--radius-small`, `-control`, `-card`, `-panel` or `-pill`. `0` and `50%` are fine |
| text | `--font-size-caption` to `--font-size-heading`. A number is fine for a letter or emoji drawn as a picture, and for pixel art |
| lines | `var(--border-width)` |
| gaps and padding | 2, 4, 6, 8, 12, 16, 20, 24 or 32px. If only 13px lines up, something else is off by one |
| movement | `transition: opacity var(--motion-fade-fast)`, never a time of your own |

## Icons

`overlay: icon("crystalgui:actions/delete")` draws `icons/actions/delete.svg`.

**Look before you add one.** The folder is the meaning: `actions/` what a button does, `status/` how something is, `files/`,
`symbols/`, `elements/` and `meshes/` what a row stands for, then `panels/`, `window/`, `apps/` and `emoji/`.

**To add one:**

1. Take IntelliJ's own drawing if it has one, from `platform/icons/src/expui/` in `JetBrains/intellij-community`, and keep its
   notice. If not, draw it in a 16-unit box, with 1-unit lines and round ends.
2. Name it for what it means, in lowercase with hyphens: `quick-fix`, not `bulb`. An element's icon is its type: `tabview`.
3. Write `currentColor` for every colour that means nothing, and set `color` where it's used. It gets no `_dark` file.
4. If its colour does mean something, such as a red stop, keep it, and add a `_dark` file only if dark themes need other
   colours.
5. If the file has no JetBrains notice inside, add it to `icons/ATTRIBUTION.md`.
6. Give it a row and a picture in the wiki, `docs/css/reference/images/icons.md`.

`IconLibraryTest` fails for an icon that nothing uses, a name with no file, and most of the rules above.

## Comments

**The header is the file's map**, so change it in the same edit as the rules: what the file styles, its pieces as a tree
with their states, and what a theme sets.

Anywhere else, a comment is one line with a reason the CSS can't show:

```css
/* There while it can't be seen, so choosing a tab changes its colours and nothing's size */     good
/* Set the border */                                                                             says what the line says
/* Fixed: was 2px off since the taskbar change */                                                history, which is git's job
```

## Before you say it's done

1. `python -I CrystalGraphics/tools/devbuild/tests.py "com.crystalgui.style.*"` passes. If a check fails, change the CSS. An exception in the
   test needs the user's yes.
2. **For a rename, a move or a tidy-up**, compare two snapshots (the guide's §5). Only what you meant to change may differ.
3. **For a new look**, check it in Crystal Dark, Crystal Light and Phosphor, the harness's theme of variables alone. Whatever
   stays blue or round in Phosphor is something a theme can't reach.
4. **What you replaced is gone**: the rule, its variables, and the class in Java. `git grep` an old name through `core/`,
   `harness-scenes/`, `tools/studio/pages/`, `docs/` and `dev-docs/`, and find nothing.
5. **A new main variable** is in `docs/css/reference/values/theme-variables.md` too. The table in `dev-docs/CGUI_THEMING.md` is
   regenerated from its failing test.

If you couldn't do one of these, say so in your report. If you see old CSS here that breaks this guide, don't copy it: fix
it in the component you're changing, and mention it anywhere else.
