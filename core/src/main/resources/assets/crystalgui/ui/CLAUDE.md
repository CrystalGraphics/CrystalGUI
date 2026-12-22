# `ui/`: the built-in CSS

> Loads itself when you read any file here. It never ships: the build leaves `CLAUDE.md` out of the jar.

**These sheets are the example every CrystalGUI user learns CSS from**, so a rule that only works isn't finished. Write
what a careful Chromium or VS Code maintainer would accept: easy to find, easy to read, and changed by a theme.

**Before your first edit, read [`docs/CGUI_STYLESHEETS.md`](../../../../../../../docs/CGUI_STYLESHEETS.md) in full.** It has the reasons and
examples for everything below. Then read the whole file you're changing, not only the rule.

## Before you write

1. **Look for what exists.** Search for the component's name, its variables in `themes/base.css` and its Java class. Change
   the rule that's there. Never add a second one further down to beat it.
2. **Find its home.** A widget's look is in its own file, wherever it's used. A new component gets a new file, and a line
   in `crystal.css`. There is no `misc.css`, and no file for one fix.
3. **A rule that doesn't win has a cause.** Find it: the wrong layer, the wrong file, a name Java doesn't set. Don't add
   an ancestor, repeat a class or move the rule until it wins.

## Always

| | Write | Never |
|---|---|---|
| A piece | `.dialog-title`: the component, then the piece | `.title`, `.row2`, `.__title__` |
| What changes | `setState("collapsed", on)` and `:state(collapsed)`, or CSS's own `:checked`, `:disabled`, `:open` | a class Java adds and removes |
| A colour, shadow, glass, font or motion | a variable in `themes/base.css`, worked out from a main one | a literal in `styles/`, or a fallback in `var()` |
| Corners, text sizes, lines | `--radius-*`, `--font-size-*`, `--border-width` | `border-radius: 7px`. Fine: `0`, `50%`, and pixel art's own sizes |
| Gaps and padding | 2, 4, 6, 8, 12, 16, 20, 24 or 32px | a new in-between number to make one screen line up |
| Order of importance | the layer | `!important`, an id, a longer selector |
| Looks | here | `getStyle()` in Java, except a value Java measures |

- **Every file starts with its header**: what it styles, its pieces as a tree with their states, and the variables a theme
  sets. Change the header in the same edit as the rules.
- **One rule for each piece**, in the header's order, with its states nested in it. Nest a piece inside another piece's rule
  only if it has to beat something.
- **Comments give a reason the CSS can't show**, in a line. No history, no plans, no *"fixed"*, no restating the rule.
- **Remove what you replace**: the old rule, its variables and its class in Java. Nothing stays *just in case*.

## Themes and schemes

- **`crystal-dark.css` and `crystal-light.css` hold only the main colours.** Everything else is in `themes/base.css`, in its
  component's group, with a comment that says what uses it.
- **A new variable has to earn its place.** Use a main one if it already means that. Add one if a theme author would want to
  change this component on its own.
- **Work a value out**, with `rgb(from var(--accent) r g b / 20%)` or `light-dark(a, b)`. A literal is only for a colour that
  means the same in every theme, such as Minecraft's own slot.
- **Code colours belong to schemes**, never to themes.

## A change isn't finished until

1. **The sheet tests pass**: `./gradlew :core:test --tests "com.crystalgui.style.*"`. If one fails, fix the CSS. An allowlist
   entry or a weaker test needs the user's yes.
2. **You know what it changed.** For a rename, a move or a tidy-up, compare two `StyleSnapshotTest` snapshots (the guide's
   §5): only what you meant to change may differ.
3. **It holds in both Crystal themes and in Phosphor**, the harness theme made only of variables. Anything that stays blue,
   round or blurred there is something a theme can't reach.
4. **Everything that names it is changed too**: Java, `ore/`'s file of the same name, tests, `tools/studio/pages/`, and the
   wiki. `git grep` the old name and expect nothing.
5. **The docs are true**: the token table in `docs/CGUI_THEMING.md`, regenerated from its failing test, and
   `docs/css/reference/values/theme-variables.md` for a main variable.

Then read your diff once as someone who has never seen the file. If a rule makes them ask *why is this here?*, move it,
rename it or say why.

**If you find old CSS that breaks this, don't copy it.** Fix it if it's in the component you're changing, and mention it
otherwise.
