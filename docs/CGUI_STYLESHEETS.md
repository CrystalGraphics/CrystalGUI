# Writing the built-in stylesheets

*How CrystalGUI's own CSS is organised, named and written, and how to add to it. A mod's stylesheet can follow the same
rules. What a theme is and how one reaches an element is [`CGUI_THEMING.md`](CGUI_THEMING.md).*

---

## 1. Where a rule goes

```text
assets/crystalgui/ui/
  styles/
    crystal.css        the index: the order of the layers, then every file. Nothing else
    base/              what every element starts from: reset, fonts, focus
    widgets/           one file for each widget: button, menu, dialog, tabs
    editor/            the text editor, its popups, syntax colours, diffs
    graph/             the graph view and its nodes
    game/              item slots, entities, scenes
    workbench/         the Crystal Editor's bars, panels, tree, notifications
    apps/              each app: the profiler, the UI Builder, the galleries
    desktop/           windows, the taskbar, the launcher
    ore.css, ore/      optional: an index and a folder for each layer, as crystal.css has
    decorations.css    optional
  themes/              base.css, then each theme
  schemes/             base.css, then each editor colour scheme
```

- **A file is named for the component it styles**, and holds everything about it. `dialog.css` has every dialog rule.
- **Each folder is a layer** (`editor/`, `graph/` and `game/` share `features`). A later layer wins, whatever the selectors:

  ```css
  @layer base, widgets, features, workbench, apps, desktop;
  ```

  So the taskbar's rule for its buttons beats the one every button has, with no longer selector and no `!important`.
- **An app's own stylesheet and a theme's rules beat every layer.**

**To add a file**, put it in its folder and add its line to `crystal.css`, in that folder's layer:

```css
@import "widgets/badge.css" layer(widgets);
```

**An optional stylesheet is an index and a folder too**, and an app asks for it by name, such as `crystalgui:ore`. Its
files have the names of the Crystal files they restyle, and its layers are inside one of its own (`ore.widgets`), so they
never mix with an app's. If one small button should keep Crystal's look, write `all: revert` for it in its owner's file. A
new flat icon button needs that in `ore/`, or it gets Ore's stone.

## 2. Names

### Classes

**The component, then the piece**: `.dialog-title`, `.taskbar-entry`, `.problem-icon`. A search for the name finds everything
about it, and no rule needs an ancestor to know which one it means. **A class with one word, such as `.problem`, would also
reach any app's element that has it**, so only `base/layout.css` has those: `row`, `column`, `spacer` and `label`.

| It is | Write | Not |
|---|---|---|
| a widget | its type: `dialog` | `.dialog`, which only repeats the type |
| a piece of a widget | `.dialog-title` | `.title`, which any app may use |
| a piece in a shadow tree | `slider::part(thumb)` | `slider .thumb`, which matches nothing |
| what changes | `:state(collapsed)` | `.collapsed` |
| a state CSS already has | `:checked`, `:disabled`, `:open`, `:focus-within` | `:state(checked)` |

**An element never puts a class on itself for something that changes. It sets a state**, as a custom element does on the web:

```java
public static final String COLLAPSED_STATE = "collapsed";

setState(COLLAPSED_STATE, collapsed);
```

```css
graphnode:state(collapsed) .node-controls {
    display: none;
}
```

An app's class of the same name can't switch it on by accident, and the UI Builder never saves it as the author's.

### Variables

**`--<component>-<piece>-<state>-<property>`**, leaving out what doesn't apply: `--button-bg`, `--button-hover-bg`,
`--taskbar-entry-active-fg`.

| Ending | For |
|---|---|
| `-bg`, `-fg`, `-border` | the background, the text and icons, the line around it |
| `-radius`, `-shadow` | its corners and its shadow |
| `-glass` | its `backdrop-filter` |
| `-height`, `-width` | a size |
| `-motion` | a time and a curve |

## 3. How a file is written

```css
/* Badges: a short word on a coloured pill.
 *
 *   badge                    :state(quiet)
 *     .badge-icon
 *     .badge-label
 *
 * A theme sets --badge-*.
 */

badge {
    height: 24px;
    flex-direction: row;
    align-items: center;
    gap: 6px;
    padding-inline: 8px;
    border-radius: var(--radius-pill);
    background: var(--badge-bg);
    color: var(--badge-fg);
    font-size: var(--font-size-small);
    transition: background-color var(--motion-fade-fast);

    &:hover {
        background: var(--badge-hover-bg);
    }

    /* Beside a title, where a colour would compete with it */
    &:state(quiet) {
        background: transparent;
    }
}

.badge-icon {
    width: 16px;
    height: 16px;
}
```

1. **A header** says what the file styles, shows its pieces as a tree with their states, and names the variables a theme sets.
2. **One rule for each piece**, in the order of that tree, with its states and parts nested in it. Nest a piece inside another
   piece's rule only if it has to beat something.
3. **A long file has dividers**: `/* ── The title bar ───── */`.
4. **Declarations go in one order**: position, size, how it lays out its contents, space, look, text, effects, motion.
5. **One declaration on a line.** A rule with a single short one can stay on one line.
6. **Shorthands where they say it all**: `padding: 6px 16px`, `padding-inline: 12px`, `inset: 0`. `0` has no unit.
7. **A comment gives a reason the CSS can't show**: a stacking order, a number Java shares, why something is missing.

**Never write** `!important`, an id, a colour, a time of your own, or a bare class such as `.row`.

### Sizes

| For | Use |
|---|---|
| gaps and padding | 2, 4, 6, 8, 12, 16, 20, 24 or 32px, written as numbers |
| corners | `--radius-small`, `--radius-control`, `--radius-card`, `--radius-panel`, `--radius-pill` |
| text | `--font-size-caption` to `--font-size-heading` |
| lines | `var(--border-width)` |

A size that Java positions by, such as a list's row height, stays a number in both places, and the comment beside each says so.

## 4. Variables for a theme

Every colour, corner, shadow, glass, font and time in these sheets is a variable, so a theme can change it. There are three kinds:

| | Where it's set | Example |
|---|---|---|
| **Main** | `themes/crystal-dark.css` and `crystal-light.css` for colours, the top of `themes/base.css` for the rest | `--accent`, `--radius-control`, `--glass` |
| **A component's** | `themes/base.css`, worked out from the main ones | `--button-bg: var(--surface-raised)` |
| **An app's own** | on the app's element, in its own sheet | `vfxlab { --vfx-lab-track: ... }` |

**When you add a component:**

1. Give it a group in `base.css`, in the order of the folders above.
2. **Work each value out from a main variable**, so it follows every theme. `rgb(from ...)` makes one see-through, and
   `light-dark(a, b)` gives `a` to light themes and `b` to dark ones:

   ```css
   /* Badges */
   --badge-bg: rgb(from var(--accent) r g b / 20%);
   --badge-fg: var(--fg);
   --badge-hover-bg: rgb(from var(--accent) r g b / 35%);
   --badge-glass: none;
   ```

3. Use a literal colour only for one that means the same in every theme, such as Minecraft's own slot.
4. **Write `var(--badge-bg)` with no fallback.** A theme's variable always has a value, and a second copy of it would drift.
5. Regenerate the table in `CGUI_THEMING.md` from the failing test.

**Glass has its fallback at the rule**, where the surface's own colour is known:

```css
backdrop-filter: var(--taskbar-glass) fallback(var(--taskbar-bg));
```

## 5. Checking a change

**`StyleGovernanceTest`** reads the files:

| It fails when | Because |
|---|---|
| a rule starts from a class with one word | it would reach an app's own element |
| a file doesn't start with its header | nobody can see its pieces and states without reading it all |
| anything is `!important` | an app couldn't change it with a plain rule |
| a type, class, state or part is one no Java names | its rule matches nothing and says nothing |
| a file isn't in `crystal.css`, or is in another folder's layer | it styles nothing, or wins where nobody expects |
| a colour isn't a variable, a variable has no value, or a theme's has a fallback | a theme can't change it, or it will drift |
| a transition has a time of its own | the theme decides how things move |
| `CGUI_THEMING.md`'s table is out of date | |

**`StyleSnapshotTest`** writes every element's final values and box, on the built-in apps and widgets, in each theme and state.
Take one before and one after, and compare them:

```bash
CGUI_STYLE_SNAPSHOT=before ./gradlew :core:test --tests "com.crystalgui.style.StyleSnapshotTest" --rerun
CGUI_STYLE_SNAPSHOT=after  ./gradlew :core:test --tests "com.crystalgui.style.StyleSnapshotTest" --rerun
python tools/style/compare.py before after
```

**Phosphor** (`harness-scenes`, `assets/harness/ui/themes/phosphor.css`) is a square green terminal made of variables alone.
Choose it in the desktop scene's Preferences. Anything round, blue or blurred in it is something a theme can't reach yet:

```bash
./gradlew :gl-debug-harness:runHarness --args="--mode=cgui-desktop"
```
