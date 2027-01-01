# CGUI Theming — Themes, Schemes, and the Token Vocabulary

*How to author a theme and an editor colour scheme, what every token means, and the rules that keep the
system from rotting. The token table (§6) is generated and machine-checked.*

---

## 1. The model in one page

Two independently-selectable axes, IntelliJ's split exactly:

| Axis | File | Governs | Setting |
|---|---|---|---|
| **UI theme** | `assets/{ns}/ui/themes/*.css` | Chrome: panels, buttons, trees, tabs — every surface but the editor's text | `appearance.theme` |
| **Editor colour scheme** | `assets/{ns}/ui/schemes/*.css` | Inside the editor: syntax, caret, selection, gutter, guides | `appearance.editorScheme` |

Three tiers of tokens (Material 3's ref/sys/comp, by their names):

- **System tokens** — what a theme sets: `--surface-panel`, `--fg-secondary`, `--accent`, `--hover-bg`, …
  `crystal-dark.css` is the list, each with a comment that says what uses it. The ones most themes share are at the top
  of `themes/base.css`.
- **Component tokens** (~430) — what engine sheets actually reference: `--button-bg`, `--tab-active-fg`,
  `--editor-caret`. They're only in `themes/base.css` and `schemes/base.css`, worked out from the system tokens, with
  `light-dark(light, dark)` where the two kinds of theme differ.
- **Reference tokens** (optional, per theme) — raw ramps a theme may define for its own
  consistency (`--ref-grey-20`) and point its system tokens at. No shipped sheet references them.

An engine sheet writes `var(--token)`, with no fallback, because **every document has every token**. Later wins:

1. Crystal Dark and Islands Dark, or Crystal Light and Islands Light for a light theme or scheme
2. `themes/base.css` and `schemes/base.css`
3. the theme, after each one it extends
4. the editor scheme
5. the player's own values

So a theme that sets only `--accent` is whole, and a document nobody gave a theme looks like Crystal Dark. The base files
come after Crystal so that another theme gets its main colours, and none of the component tokens it sets for itself.
Fallbacks are for hooks no theme sets, such as `--filetype-*`.

**Every element is in one theme**: the nearest one set on it or above it, else the player's. Two elements in one
document can be in different themes.

- **`ThemeSet`** is one immutable generation: every registered theme, and what the player chose. `UiThemeManager`
  publishes the next one when any of that changes, and each document adopts it at its next frame
  (`StyleEngine.calculateStyle`), so a document is never half one generation.
- **`ResolvedTheme`** is one theme with its editor scheme, its variables worked out. It is built once and shared by every
  document, and a generation that doesn't change it keeps the same instance.
- **A theme switch matches no rule.** It resolves values again, from the elements where the theme starts. Elements only
  match again when the new theme, or its editor scheme, has different rules of its own (depth 2 below). `ThemeSet.THEME`
  and `ThemeSet.SCHEME` are the stack's slots for those rules.
- `StyleSheet.DEFAULT` and every registry sheet hold `var()` as written. `DeferredValue.compute()`, for a caller with no
  element, has only the fallbacks. What an element really has is `element.variable(name)` and `element.theme()`.

## 2. How a theme reaches a widget — three depths

1. **Tokens only (the 99% path).** The theme never names a widget: it redefines system tokens —
   or fine-tunes a component token — and `look` rules in the engine's own sheets follow.
2. **Override rules.** Real CSS at STYLESHEET origin (beats the user-agent sheet at any
   specificity) for what tokens cannot say. Target the types, classes, states and parts
   that each sheet lists at its top ([`CGUI_STYLESHEETS.md`](CGUI_STYLESHEETS.md)).
3. **Full skin.** Rules-only, `asset()` sprites — `ore.css` and the files in `ore/` are the shipped example.

The corollary rule: a theme may never depend on a hook the engine's sheets do not document. If
depth 2 needs a class or a token that does not exist, it is added to the engine first.

## 3. Authoring a theme

A theme is one CSS file:

```css
/* @theme  My Theme
 * @id     mymod:my-theme
 * @kind   dark                          (dark | light | high-contrast)
 * @extends mymod:my-other-theme         (optional -- its tokens and its rules, then yours)
 * @editor-scheme crystalgui:dark-plus   (optional -- the scheme you suggest, never force)
 * @author me */

theme {
    --accent: #E05070;
    --surface-panel: #26262B;
    /* ...any system or component token... */
}

/* optional depth-2 override rules follow */
```

- The first header tag (`@theme` vs `@scheme`) declares which artifact the file is. `@id` and
  `@kind` are required; malformed files are **refused at registration** with a log, never
  half-applied.
- `@extends` gives single-parent inheritance: parent tables merge first, parent override rules
  parse first (so yours win ties by source order). Without it, a theme
  starts from the Crystal of its `@kind`, so set only what differs.
- Put each header tag on its own line: a tag's value is the rest of its line.
- List it in your `CrystalGuiPlugin`: `add.theme("mymod:my-theme")` reads `assets/mymod/ui/themes/my-theme.css`
  on the client, before the first document's first frame (`add.scheme` for `ui/schemes/`). A theme that only exists
  once the game runs, such as one in a resource pack or one a player writes, is registered then with
  `ThemeRegistry.registerTheme("mymod:my-theme")`. Every registered theme is in the Settings dropdown, whenever it
  was registered.

### Which theme is in force

**The player's, from `UserSettings`**, where a theme and a scheme are kept as their ids. Every document a host builds
has it from its first frame (`UiThemeManager.followUserSettings`), with no workbench open.

| | What shows |
|---|---|
| The player chose nothing | Crystal Dark and Islands Dark |
| They chose a theme that is not registered yet | as if they chose nothing, until it is registered |
| They choose a theme | that one: `UserSettings.update(p -> p.with(UserSettings.THEME, id))`, kept |

Only the player changes the theme of the whole game. A mod themes what is its own:

### A theme for an application, a window or an element

| What | How | What it reaches |
|---|---|---|
| An application | `ApplicationKind.define(id).theme("mymod:midnight")` is where it starts; `AppContext.setTheme(id)` changes it, from any thread | its content, frames and title bars, and its menus, dialogs and tooltips |
| One window | `WindowSpec.theme(id)`, or `AppWindow.setTheme(id)` | its frame and content, over the application's |
| An element | `UIElement.setTheme(id)`, or `Attribute.THEME` | it and everything inside it. Saved and sent with the element |

```java
ApplicationKind.define("mymod:quests").theme("mymod:midnight")      // ...then the rest of the builder

board.setTheme("crystalgui:crystal-light");                        // an element, whatever its application has
board.setTheme(null);                                              // back to the theme around it
```

- `null` puts each back to what it would otherwise have: a window follows its application's current theme, and an
  application the player's.
- **An id that isn't registered yet counts as no theme**, until it is. No theme file has to load on a dedicated server.
- **A player who chose a high-contrast theme sees it everywhere**, and the player's own values apply in every theme.
- A CSS variable set above a themed element keeps its value inside, unless the theme has that variable.
- A tooltip has its anchor's theme. An application's loading window has its kind's. The failure window, the taskbar, the
  launcher and notifications are the player's.
- Painting code that chooses by theme reads the element's own, never the player's:
  `FileIconTheme.Variant.in(getStyle().environment().theme())`. `UIElement.onThemeLightChanged()` says when it went from
  light to dark or back.

### Editing one while the game runs

In a dev run, saving a theme, a scheme or either `base.css` shows it at once wherever it is in use, by itself or
through `@extends`. F3+T reads them all again. A file with a mistake is refused, with the reason in the log, and the
version before it stays. Correct it and save: that registers it even if it had never been accepted.

A language's `highlights.scm` works the same: saving it recolours the open files. Its other queries (`folds`, `indents`,
`locals`, `injections`) are read when a file opens.

### How a theme moves

A theme also decides how the UI moves. `base.css` holds the motions, a time and a curve in one variable each, so every
theme has them; a comment over each names what plays it. A theme changes only what it wants different:

```css
theme {
    --motion-move-fast: 350ms spring(0.4);      /* the snap preview, a dialog's nudge, ... */
    --window-open-motion: 500ms spring(0.25);   /* only a window opening */
}
```

- **Fades and moves are apart**: `--motion-fade-*` for colour and opacity, `--motion-move-*` for position and size. Only
  a move may use `spring()`: a colour past its end clamps, which reads as a flicker.
- **In a sheet**, use one as part of an item, with a delay after it: `transition: width var(--motion-move) 150ms`.
- **In Java**, `EffectTiming.of(element, "--motion-move", "300ms ease-out")` answers the element's own.
- **A new rule takes a role.** `StyleGovernanceTest` fails on a time of a sheet's own unless the rule is named in
  `OWN_TIMES`: a sequence timed against itself (the taskbar's entrance, the loading mark), a loop.

## 4. Authoring an editor colour scheme

Same file shape, opening with `@scheme <name>`, living in `ui/schemes/`. A scheme may define
**only** `--editor-*`, `--syntax-*`, `--find-match-*` and `--search-excluded-*` tokens — and a
theme may define none of them. Both directions are build-enforced; the split is what makes
"Crystal Dark + any scheme" a legal pair. `schemes/base.css` says what follows what: the gutter is the page's colour and
a boolean is a keyword's, so a scheme sets its palette, then only what differs. The six general syntax names (`keyword`, `type`,
`function`, `string`, `number`, `comment`) cover every tokenizer — specialised names like
`function.builtin` fall back to their general form.

CSS has colours of its own, `--syntax-selector*`, `--syntax-property-name`, `--syntax-value*` and `--syntax-at-rule*`, as nearly
every word of it is coloured and a palette made for Java shouts there. `schemes/base.css` has GitHub's, light and dark, so a scheme
that sets none of them gets those.

## 5. Process rules (the anti-rot half)

- **A new colour is an existing token until proven otherwise.** The review question for a new
  system token: "which existing surface/fg/accent is this, really?"
- **A component token goes in `base.css`, never in a Crystal file**, or a theme that sets the main colours misses it.
  A colour made from another says so: `rgb(from var(--accent) r g b / 12%)`.
- **An app's own colours stay out of the themes**: they're variables on its root, in its own sheet, with `light-dark()`
  (`apps/gallery.css`).
- **Adding a widget** = its component tokens in base.css + function rules + look rules + this
  doc regenerated, in the same commit. The governance tests fail on a missed step.
- **The vocabulary is a public API.** Append-mostly; renames ship as manager-resolved aliases
  for a full release cycle before the old name dies.
- **No `!important`, no `asset()`, no bare hex** in the built-in styles — a hex may appear
  only in a variable's own value, or as a hook's fallback. A theme's variable has no fallback. `StyleGovernanceTest`
  enforces all of it.
- **Glass is one variable**, `--glass`, a whole `backdrop-filter`. The taskbar, windows, what opens over the desktop and an
  app's screen each have their own (`--taskbar-glass`, `--window-glass`, `--flyout-glass`, `--screen-glass`), which start
  from it, so a theme can change all of them or one. `none` turns it off: set an opaque background with it
  (`--window-glass-tint`). `--desktop-glass` and `--desktop-bg` are for the game behind everything, and Crystal has none.
- **A size used by several components is a variable too**: `--font-size-*`, `--radius-*`, `--border-width`.
- **A window's glass has its own tints**, `--window-glass-tint` and `--window-title-glass-tint`, and the failure window has
  its own (`--failure-*`). A light theme's window tint has to be strong enough for its dark title to read over a black
  backdrop: 4.5:1 for text, 3:1 for icons.
- **The user-agent sheet is one file for each component**, which `ui/styles/crystal.css` imports into the layer of its
  folder. A later layer wins whatever the selector, so a rule belongs in the folder of what it's about.

## 6. Token reference — GENERATED

*Between the markers below the table is generated from `themes/base.css`,
`themes/crystal-dark.css`, `schemes/base.css` and `schemes/islands-dark.css` (first definition wins, sorted by name) and
checked by `StyleGovernanceTest.theDocumentedTokenTableIsCurrent`. Regenerate it with the failing
test's own output rather than editing by hand.*

A row from a `base.css` is what a theme or a scheme gets unless it says otherwise. The rest are Crystal Dark's and
Islands Dark's own colours.

<!-- TOKENS:BEGIN -->
| Token | Value | Defined in |
|---|---|---|
| `--accent` | `#3574F0` | base.css |
| `--accent-hover` | `#4A82F2` | crystal-dark.css |
| `--accent-soft` | `#2E436E` | crystal-dark.css |
| `--activity-bar-badge-fg` | `var(--fg-on-accent)` | base.css |
| `--activity-bar-bg` | `transparent` | base.css |
| `--activity-bar-dot-fg` | `var(--accent)` | base.css |
| `--activity-bar-glass` | `none` | base.css |
| `--activity-bar-item-checked-bg` | `rgb(from var(--fg) r g b / 14%)` | base.css |
| `--activity-bar-item-fg` | `var(--fg)` | base.css |
| `--activity-bar-item-focused-bg` | `var(--accent)` | base.css |
| `--activity-bar-item-focused-fg` | `var(--fg-on-accent)` | base.css |
| `--activity-bar-item-hover-bg` | `rgb(from var(--fg) r g b / 14%)` | base.css |
| `--activity-bar-item-radius` | `var(--radius-small)` | base.css |
| `--activity-bar-named-width` | `88px` | base.css |
| `--activity-bar-separator` | `var(--border-strong)` | base.css |
| `--activity-bar-width` | `40px` | base.css |
| `--attention` | `#C4621A` | base.css |
| `--attention-mark` | `#F7A04A` | base.css |
| `--balloon-bg` | `var(--surface-base)` | base.css |
| `--balloon-border` | `var(--border-base)` | base.css |
| `--balloon-glass` | `none` | base.css |
| `--balloon-hover-bg` | `var(--hover-bg)` | base.css |
| `--balloon-radius` | `var(--radius-control)` | base.css |
| `--balloon-shadow` | `none` | base.css |
| `--banner-border` | `var(--divider)` | base.css |
| `--banner-error-bg` | `light-dark(#FAE4E4, #4A2D2D)` | base.css |
| `--banner-error-fg` | `light-dark(#7A1F1F, #E5B4B4)` | base.css |
| `--banner-info-bg` | `light-dark(#DCE8F5, #2D3A4A)` | base.css |
| `--banner-info-fg` | `light-dark(#1B4568, #C8D6E5)` | base.css |
| `--banner-warning-bg` | `light-dark(#F7EEDA, #4A3F2D)` | base.css |
| `--banner-warning-fg` | `light-dark(#5C4708, #E5D6A8)` | base.css |
| `--blackboard-arrow-fg` | `var(--fg-hint)` | base.css |
| `--blackboard-arrow-hover-fg` | `var(--fg)` | base.css |
| `--blackboard-drop-line` | `var(--graph-selection-ring)` | base.css |
| `--blackboard-subtitle-fg` | `var(--fg-hint)` | base.css |
| `--blackboard-type-fg` | `var(--fg-hint)` | base.css |
| `--border-base` | `#393B40` | crystal-dark.css |
| `--border-field` | `#393B40` | crystal-dark.css |
| `--border-strong` | `#5A5D63` | crystal-dark.css |
| `--border-width` | `2px` | base.css |
| `--breadcrumb-current-fg` | `var(--fg)` | base.css |
| `--breadcrumb-hover-bg` | `rgb(from var(--fg) r g b / 16%)` | base.css |
| `--breadcrumb-link-fg` | `var(--link)` | base.css |
| `--breadcrumb-sep-fg` | `var(--fg-hint)` | base.css |
| `--browse-current-bg` | `rgb(from var(--fg) r g b / 13%)` | base.css |
| `--browse-hover-bg` | `rgb(from var(--fg) r g b / 8%)` | base.css |
| `--browse-pressed-bg` | `rgb(from var(--fg) r g b / 5%)` | base.css |
| `--browse-radius` | `var(--radius-control)` | base.css |
| `--browse-running` | `var(--accent)` | base.css |
| `--browse-swap-easing` | `cubic-bezier(0.45, 0, 0.15, 1)` | base.css |
| `--browse-swap-time` | `320ms` | base.css |
| `--builder-guide` | `var(--error)` | base.css |
| `--builder-handle-bg` | `var(--fg-on-accent)` | base.css |
| `--builder-hover` | `var(--accent-hover)` | base.css |
| `--builder-page-bg` | `var(--surface-editor)` | base.css |
| `--builder-page-edge` | `var(--border-base)` | base.css |
| `--builder-pivot` | `#FFFFFF` | base.css |
| `--builder-pivot-halo` | `#0D0F14C0` | base.css |
| `--builder-selected` | `var(--accent)` | base.css |
| `--builder-selected-parent` | `var(--border-strong)` | base.css |
| `--builder-surface-bg` | `var(--surface-recessed)` | base.css |
| `--builder-tag-fg` | `var(--fg-on-accent)` | base.css |
| `--button-bg` | `var(--surface-raised)` | base.css |
| `--button-border` | `var(--border-base)` | base.css |
| `--button-disabled-bg` | `var(--surface-raised)` | base.css |
| `--button-disabled-fg` | `var(--fg-disabled)` | base.css |
| `--button-fg` | `var(--fg)` | base.css |
| `--button-hover-bg` | `var(--pressed-bg)` | base.css |
| `--button-pressed-bg` | `var(--pressed-bg)` | base.css |
| `--checkbox-checked-bg` | `var(--success-icon)` | base.css |
| `--checkbox-checked-fg` | `var(--fg-on-accent)` | base.css |
| `--checkbox-disabled-bg` | `var(--surface-raised)` | base.css |
| `--checkbox-mark-bg` | `var(--surface-raised)` | base.css |
| `--checkbox-mark-hover-bg` | `var(--hover-bg)` | base.css |
| `--checkbox-tick-motion` | `380ms cubic-bezier(0.45, 0, 0.2, 1)` | base.css |
| `--cinema-row-stagger` | `40ms` | base.css |
| `--cinema-screen-bg` | `#000000` | base.css |
| `--cinema-title-size` | `24px` | base.css |
| `--color-picker-bg` | `rgb(from var(--surface-panel) r g b / 90%)` | base.css |
| `--color-picker-channel-fg` | `var(--fg-secondary)` | base.css |
| `--color-picker-field` | `rgb(from var(--fg) r g b / 8%)` | base.css |
| `--color-picker-field-hover` | `rgb(from var(--fg) r g b / 13%)` | base.css |
| `--color-picker-glass` | `var(--new-project-glass)` | base.css |
| `--color-picker-handle-ring` | `var(--fg-on-accent)` | base.css |
| `--color-picker-handle-shadow` | `light-dark(#00000040, #00000080)` | base.css |
| `--color-picker-mode-on` | `light-dark(#FFFFFF, rgb(from var(--fg) r g b / 18%))` | base.css |
| `--completion-deprecated` | `var(--fg-hint)` | base.css |
| `--completion-detail` | `var(--fg-hint)` | base.css |
| `--completion-hint` | `var(--fg-hint)` | base.css |
| `--completion-hover-bg` | `var(--glass-hover-bg)` | base.css |
| `--completion-label` | `var(--fg)` | base.css |
| `--completion-match` | `var(--link)` | base.css |
| `--completion-options-hover-bg` | `var(--hover-bg)` | base.css |
| `--completion-params` | `var(--fg-hint)` | base.css |
| `--completion-selected-bg` | `var(--glass-selected-bg)` | base.css |
| `--config-alpha-bg` | `light-dark(#3A3A32, #14140F)` | base.css |
| `--config-alpha-fill` | `var(--fg-on-accent)` | base.css |
| `--config-band-bg` | `var(--surface-raised)` | base.css |
| `--config-check-hover-bg` | `var(--hover-bg)` | base.css |
| `--config-dropdown-hover-bg` | `var(--hover-bg)` | base.css |
| `--config-dropdown-pressed-bg` | `var(--pressed-bg)` | base.css |
| `--config-field-bg` | `var(--surface-recessed)` | base.css |
| `--config-field-border` | `var(--border-field)` | base.css |
| `--config-field-border-bottom` | `var(--border-base)` | base.css |
| `--config-field-border-top` | `var(--border-field)` | base.css |
| `--config-label-fg` | `var(--fg)` | base.css |
| `--config-list-body-bg` | `var(--surface-panel)` | base.css |
| `--config-list-head-bg` | `var(--surface-raised)` | base.css |
| `--config-panel-bg` | `var(--surface-panel)` | base.css |
| `--config-slider-fill` | `var(--success)` | base.css |
| `--config-swatch-border` | `var(--border-base)` | base.css |
| `--config-value-fg` | `var(--fg)` | base.css |
| `--confirmation-bg` | `var(--menu-bg)` | base.css |
| `--confirmation-border` | `rgb(from var(--fg) r g b / 25%)` | base.css |
| `--confirmation-button-bg` | `rgb(from var(--fg) r g b / 9%)` | base.css |
| `--confirmation-button-border` | `rgb(from var(--fg) r g b / 28%)` | base.css |
| `--confirmation-button-hover-bg` | `rgb(from var(--fg) r g b / 15%)` | base.css |
| `--confirmation-button-hover-border` | `rgb(from var(--fg) r g b / 55%)` | base.css |
| `--confirmation-check-hover-bg` | `rgb(from var(--fg) r g b / 26%)` | base.css |
| `--confirmation-delete-bg` | `color-mix(in srgb, var(--error) 80%, #4A4A4A)` | base.css |
| `--confirmation-delete-hover-bg` | `var(--error)` | base.css |
| `--confirmation-detail-fg` | `rgb(from var(--fg) r g b / 82%)` | base.css |
| `--confirmation-fg` | `var(--fg)` | base.css |
| `--confirmation-field-bg` | `transparent` | base.css |
| `--confirmation-field-fg` | `light-dark(#000000, #FFFFFF)` | base.css |
| `--confirmation-field-focus-border` | `var(--accent)` | base.css |
| `--confirmation-field-focus-width` | `2px` | base.css |
| `--confirmation-field-glass` | `blur(4px) saturate(1.4) tint(var(--confirmation-field-glass-tint)) through()` | base.css |
| `--confirmation-field-glass-tint` | `light-dark(color-mix(in srgb, rgb(from var(--surface-base) r g b / 80%) 92%, rgb(0 0 0 / 80%)), color-mix(in srgb, rgb(from var(--surface-base) r g b / 80%) 45%, rgb(0 0 0 / 80%)))` | base.css |
| `--confirmation-field-placeholder` | `rgb(from var(--confirmation-field-fg) r g b / 50%)` | base.css |
| `--confirmation-focus-ring` | `rgb(from var(--fg) r g b / 60%)` | base.css |
| `--confirmation-glass` | `var(--confirmation-glass-filter) fallback(var(--surface-base))` | base.css |
| `--confirmation-glass-filter` | `blur(15px) saturate(1.8) tint(var(--confirmation-glass-tint))` | base.css |
| `--confirmation-glass-tint` | `rgb(from var(--surface-base) r g b / 78%)` | base.css |
| `--confirmation-location-fg` | `rgb(from var(--fg) r g b / 60%)` | base.css |
| `--confirmation-shadow` | `var(--window-shadow)` | base.css |
| `--confirmation-wide-glass` | `blur(30px) saturate(1.6) tint(var(--confirmation-wide-glass-tint)) fallback(var(--surface-base))` | base.css |
| `--confirmation-wide-glass-tint` | `rgb(from var(--surface-base) r g b / 82%)` | base.css |
| `--decoration-added` | `#81B88B` | base.css |
| `--decoration-conflict` | `#E4676B` | base.css |
| `--decoration-deleted` | `#C74E39` | base.css |
| `--decoration-dirty` | `var(--modified)` | base.css |
| `--decoration-error` | `var(--error)` | base.css |
| `--decoration-ignored` | `var(--fg-disabled)` | base.css |
| `--decoration-info` | `var(--info)` | base.css |
| `--decoration-modified` | `var(--modified)` | base.css |
| `--decoration-outside-bg` | `#C9A2272E` | base.css |
| `--decoration-readonly` | `var(--fg-hint)` | base.css |
| `--decoration-renamed` | `#73C991` | base.css |
| `--decoration-untracked` | `#73C991` | base.css |
| `--decoration-warning` | `var(--warning)` | base.css |
| `--desktop-bg` | `none` | base.css |
| `--desktop-glass` | `none` | base.css |
| `--dialog-backdrop` | `light-dark(#00000040, #00000080)` | base.css |
| `--dialog-bg` | `var(--surface-panel)` | base.css |
| `--dialog-blocked-sound` | `system-alert` | base.css |
| `--dialog-border` | `var(--border-base)` | base.css |
| `--dialog-close-fg` | `var(--fg-secondary)` | base.css |
| `--dialog-close-hover-bg` | `var(--error)` | base.css |
| `--dialog-close-hover-fg` | `var(--fg-on-accent)` | base.css |
| `--dialog-edge` | `var(--surface-base)` | base.css |
| `--dialog-fg` | `var(--fg)` | base.css |
| `--dialog-glass` | `none` | base.css |
| `--dialog-pulse-border` | `var(--accent)` | base.css |
| `--dialog-pulse-glow` | `rgb(from var(--dialog-pulse-border) r g b / 65%)` | base.css |
| `--dialog-radius` | `var(--window-radius)` | base.css |
| `--dialog-shadow` | `var(--window-shadow)` | base.css |
| `--dialog-title-bg` | `var(--surface-base)` | base.css |
| `--dialog-title-fg` | `var(--fg)` | base.css |
| `--diff-added-bg` | `light-dark(#2DA44E26, #2EA04326)` | base.css |
| `--diff-added-fg` | `rgb(from var(--diff-added-bg) r g b / 35%)` | base.css |
| `--diff-changed-bg` | `light-dark(#0969DA1F, #58A6FF1F)` | base.css |
| `--diff-changed-fg` | `rgb(from var(--diff-changed-bg) r g b / 30%)` | base.css |
| `--diff-removed-bg` | `light-dark(#CF222E26, #F8514926)` | base.css |
| `--diff-removed-fg` | `rgb(from var(--diff-removed-bg) r g b / 35%)` | base.css |
| `--divider` | `#2B2D30` | crystal-dark.css |
| `--doc-bg` | `var(--surface-panel)` | base.css |
| `--doc-body-fg` | `rgb(from var(--fg) r g b / 88%)` | base.css |
| `--doc-border` | `var(--border-base)` | base.css |
| `--doc-footer-fg` | `var(--fg-hint)` | base.css |
| `--doc-owner-fg` | `var(--fg-hint)` | base.css |
| `--doc-owner-note-fg` | `var(--fg-disabled)` | base.css |
| `--doc-problem-bg` | `var(--surface-base)` | base.css |
| `--dock-active-outline` | `none` | base.css |
| `--dock-bg` | `var(--surface-panel)` | base.css |
| `--dock-drop-overlay` | `light-dark(rgb(from var(--accent) r g b / 20%), rgb(from var(--accent) r g b / 40%))` | base.css |
| `--dock-empty-bg` | `var(--surface-panel)` | base.css |
| `--dock-glass` | `none` | base.css |
| `--dock-insertion-bg` | `light-dark(rgb(from var(--accent) r g b / 16%), rgb(from var(--accent) r g b / 19%))` | base.css |
| `--dock-insertion-border` | `var(--accent)` | base.css |
| `--dock-missing-bg` | `var(--surface-raised)` | base.css |
| `--dropdown-arrow` | `var(--fg-secondary)` | base.css |
| `--dropdown-bg` | `var(--surface-base)` | base.css |
| `--dropdown-border` | `var(--border-field)` | base.css |
| `--dropdown-fg` | `var(--fg)` | base.css |
| `--dropdown-focus-border` | `var(--accent)` | base.css |
| `--dropdown-heading-fg` | `var(--fg-hint)` | base.css |
| `--dropdown-hover-bg` | `var(--glass-hover-bg)` | base.css |
| `--dropdown-radius` | `var(--radius-small)` | base.css |
| `--dropdown-selected-bg` | `var(--glass-selected-bg)` | base.css |
| `--editor-area` | `light-dark(#F4F7F9, #3C3D3D)` | schemes/base.css |
| `--editor-bg` | `#191A1C` | islands-dark.css |
| `--editor-caret` | `#CED0D6` | islands-dark.css |
| `--editor-current-line` | `#1F2024` | islands-dark.css |
| `--editor-fg` | `#BCBEC4` | islands-dark.css |
| `--editor-fold` | `#6F737A` | islands-dark.css |
| `--editor-fold-active` | `var(--editor-fg)` | schemes/base.css |
| `--editor-fold-placeholder-bg` | `#2B2D30` | islands-dark.css |
| `--editor-fold-placeholder-fg` | `#8A8E96` | islands-dark.css |
| `--editor-fold-placeholder-hover-bg` | `#393B40` | islands-dark.css |
| `--editor-fold-placeholder-hover-fg` | `#DFE1E5` | islands-dark.css |
| `--editor-gutter-bg` | `var(--editor-bg)` | schemes/base.css |
| `--editor-gutter-edge` | `var(--editor-indent-guide)` | schemes/base.css |
| `--editor-indent-guide` | `#323438` | islands-dark.css |
| `--editor-indent-guide-active` | `#6F737A` | islands-dark.css |
| `--editor-line-number` | `#4B5059` | islands-dark.css |
| `--editor-occurrence-bg` | `#2F3A44` | islands-dark.css |
| `--editor-peer-0` | `#CE443C` | schemes/base.css |
| `--editor-peer-1` | `#E27237` | schemes/base.css |
| `--editor-peer-2` | `#3BA55C` | schemes/base.css |
| `--editor-peer-3` | `#2DBCAD` | schemes/base.css |
| `--editor-peer-4` | `#3895E1` | schemes/base.css |
| `--editor-peer-5` | `#4A6FD8` | schemes/base.css |
| `--editor-peer-6` | `#7854AD` | schemes/base.css |
| `--editor-peer-7` | `#C24B7A` | schemes/base.css |
| `--editor-peer-fg` | `#FFFFFF` | schemes/base.css |
| `--editor-ruler` | `var(--editor-indent-guide)` | schemes/base.css |
| `--editor-selection-bg` | `#214283` | islands-dark.css |
| `--editor-selection-occurrence-bg` | `#26303A` | islands-dark.css |
| `--editor-watermark-fg` | `var(--fg)` | base.css |
| `--editor-whitespace` | `#6F737A` | islands-dark.css |
| `--editor-window-glow-blue` | `light-dark(#2E62FF2E, #2E62FF57), light-dark(#2E62FF27, #2E62FF49) 20%, light-dark(#2E62FF17, #2E62FF2C) 40%, light-dark(#2E62FF0A, #2E62FF12) 60%, light-dark(#2E62FF02, #2E62FF05) 80%, #2E62FF00` | base.css |
| `--editor-window-glow-cyan` | `light-dark(#22D3F52E, #22D3F533), light-dark(#22D3F527, #22D3F52B) 20%, light-dark(#22D3F517, #22D3F51A) 40%, light-dark(#22D3F50A, #22D3F50B) 60%, light-dark(#22D3F502, #22D3F503) 80%, #22D3F500` | base.css |
| `--editor-window-glow-pink` | `light-dark(#E0409F21, #E0409F42), light-dark(#E0409F1C, #E0409F38) 20%, light-dark(#E0409F11, #E0409F21) 40%, light-dark(#E0409F07, #E0409F0E) 60%, light-dark(#E0409F02, #E0409F04) 80%, #E0409F00` | base.css |
| `--editor-zoom-bg` | `var(--editor-fold-placeholder-bg)` | schemes/base.css |
| `--editor-zoom-fg` | `var(--editor-fold-active)` | schemes/base.css |
| `--editor-zoom-link` | `#548AF7` | islands-dark.css |
| `--editor-zoom-link-pressed` | `#3B6FD4` | islands-dark.css |
| `--editor-zoom-shadow` | `0 2px 10px light-dark(#0000001A, #00000040)` | base.css |
| `--empty-state-chord-fg` | `var(--fg-hint)` | base.css |
| `--empty-state-fg` | `var(--fg-hint)` | base.css |
| `--error` | `#F14C4C` | crystal-dark.css |
| `--error-icon` | `#E55765` | crystal-dark.css |
| `--failure-bg` | `#16171A66` | base.css |
| `--failure-button-active-bg` | `#FFFFFF44` | base.css |
| `--failure-button-hover-bg` | `#FFFFFF33` | base.css |
| `--failure-icon-bg` | `#E8483F` | base.css |
| `--failure-icon-rim` | `#B3261E` | base.css |
| `--failure-title-bg` | `#FFFFFF1C` | base.css |
| `--fg` | `#DFE1E5` | crystal-dark.css |
| `--fg-disabled` | `#5A5D63` | crystal-dark.css |
| `--fg-hint` | `#7A7A7A` | crystal-dark.css |
| `--fg-on-accent` | `#FFFFFF` | base.css |
| `--fg-secondary` | `#9DA0A8` | crystal-dark.css |
| `--field-bg` | `var(--surface-recessed)` | base.css |
| `--field-conflict-border` | `var(--error)` | base.css |
| `--field-disabled-bg` | `var(--surface-base)` | base.css |
| `--field-disabled-fg` | `var(--fg-disabled)` | base.css |
| `--field-fg` | `var(--fg)` | base.css |
| `--field-focus-border` | `var(--accent)` | base.css |
| `--field-focus-width` | `1px` | base.css |
| `--field-invalid-bg` | `light-dark(#FBE9E9, #4A2A2A)` | base.css |
| `--field-invalid-fg` | `var(--error)` | base.css |
| `--field-placeholder` | `var(--fg-hint)` | base.css |
| `--find-bar-action-bg` | `transparent` | base.css |
| `--find-bar-action-border` | `var(--border-base)` | base.css |
| `--find-bar-action-disabled-bg` | `transparent` | base.css |
| `--find-bar-action-disabled-fg` | `var(--fg-disabled)` | base.css |
| `--find-bar-action-fg` | `var(--fg)` | base.css |
| `--find-bar-action-focus-border` | `var(--accent)` | base.css |
| `--find-bar-arrow-fg` | `var(--fg-secondary)` | base.css |
| `--find-bar-bg` | `var(--surface-panel)` | base.css |
| `--find-bar-border` | `var(--divider)` | base.css |
| `--find-bar-button-fg` | `var(--fg-secondary)` | base.css |
| `--find-bar-button-hover-bg` | `var(--hover-bg)` | base.css |
| `--find-bar-button-hover-fg` | `var(--fg)` | base.css |
| `--find-bar-close-hover-bg` | `var(--hover-bg)` | base.css |
| `--find-bar-count-fg` | `var(--fg-hint)` | base.css |
| `--find-bar-editor-bg` | `var(--surface-editor)` | base.css |
| `--find-bar-editor-border` | `var(--surface-base)` | base.css |
| `--find-bar-error-fg` | `var(--error)` | base.css |
| `--find-bar-fg` | `var(--fg)` | base.css |
| `--find-bar-icon` | `var(--fg-secondary)` | base.css |
| `--find-bar-icon-hover` | `var(--fg)` | base.css |
| `--find-bar-icon-off` | `var(--fg-disabled)` | base.css |
| `--find-bar-toggle-fg` | `var(--fg-secondary)` | base.css |
| `--find-bar-toggle-hover-fg` | `var(--fg)` | base.css |
| `--find-bar-toggle-on-bg` | `var(--accent)` | base.css |
| `--find-bar-toggle-on-fg` | `var(--fg-on-accent)` | base.css |
| `--find-bg` | `var(--problems-bg)` | base.css |
| `--find-match-bg` | `#C87D2E` | islands-dark.css |
| `--find-match-fg` | `#1E1F22` | islands-dark.css |
| `--find-muted-fg` | `var(--fg-hint)` | base.css |
| `--flyout-bg` | `var(--taskbar-bg)` | base.css |
| `--flyout-border` | `light-dark(#00000033, #00000040)` | base.css |
| `--flyout-glass` | `var(--glass)` | base.css |
| `--flyout-radius` | `var(--radius-panel)` | base.css |
| `--focus-ring` | `#0060DF` | base.css |
| `--font-mono` | `"JetBrains Mono", "Roboto"` | base.css |
| `--font-size-body` | `20px` | base.css |
| `--font-size-caption` | `14px` | base.css |
| `--font-size-heading` | `28px` | base.css |
| `--font-size-label` | `18px` | base.css |
| `--font-size-small` | `16px` | base.css |
| `--font-size-title` | `22px` | base.css |
| `--font-ui` | `"Roboto", "Twemoji"` | base.css |
| `--frame-stats-bad` | `#E86A5C` | base.css |
| `--frame-stats-bg` | `#0C0C0C96` | base.css |
| `--frame-stats-fg` | `#C3CCD4` | base.css |
| `--frame-stats-good` | `#7FD08C` | base.css |
| `--frame-stats-head-fg` | `#F0F4F8` | base.css |
| `--frame-stats-warn` | `#E8C061` | base.css |
| `--gallery-brand-end` | `#1C6FBF` | base.css |
| `--gallery-brand-start` | `#2FB36F` | base.css |
| `--gallery-cell-pair-bg` | `light-dark(rgb(from var(--accent) r g b / 8%), rgb(from var(--accent) r g b / 10%))` | base.css |
| `--gallery-chip-bg` | `light-dark(rgb(from var(--fg) r g b / 6%), rgb(from var(--fg) r g b / 8%))` | base.css |
| `--gallery-chip-code-bg` | `light-dark(rgb(from var(--accent) r g b / 14%), rgb(from var(--accent) r g b / 18%))` | base.css |
| `--gallery-chip-soon-bg` | `light-dark(rgb(from var(--fg) r g b / 4%), rgb(from var(--fg) r g b / 5%))` | base.css |
| `--gallery-code-fg` | `light-dark(#2D5BC4, #B8C9F5)` | base.css |
| `--gallery-fail-bg` | `light-dark(#E5576526, #F14C4C26)` | base.css |
| `--gallery-hero-end` | `light-dark(#F7F8FA, #1E1F22)` | base.css |
| `--gallery-hero-start` | `light-dark(#DCE6FA, #2A3A5E)` | base.css |
| `--gallery-not-run-bg` | `light-dark(rgb(from var(--fg) r g b / 4%), rgb(from var(--fg) r g b / 6%))` | base.css |
| `--gallery-pass-bg` | `light-dark(#3C852726, #5FAD6526)` | base.css |
| `--gallery-slot-edge` | `light-dark(#D3D5DB, #2F3237)` | base.css |
| `--gallery-stage-top` | `light-dark(#F2F3F5, #1A1C20)` | base.css |
| `--gallery-summary-bg` | `light-dark(rgb(from var(--fg) r g b / 6%), #00000040)` | base.css |
| `--ghost-bg` | `light-dark(rgb(from var(--accent-soft) r g b / 82%), rgb(from var(--accent) r g b / 60%))` | base.css |
| `--ghost-label-bg` | `light-dark(#55565BF0, #3C3F41F0)` | base.css |
| `--ghost-label-fg` | `var(--fg-on-accent)` | base.css |
| `--ghost-row-bg` | `rgb(from var(--surface-panel) r g b / 62.7%)` | base.css |
| `--glass` | `blur(16px) saturate(1.25) luminosity(0.3) tint(var(--glass-tint)) noise(0.02)` | base.css |
| `--glass-hover-bg` | `rgb(from var(--fg) r g b / 8%)` | base.css |
| `--glass-mark-fg` | `#FFFFFF` | base.css |
| `--glass-selected-bg` | `rgb(from var(--accent) r g b / 32%)` | base.css |
| `--glass-tint` | `light-dark(#F3F3F300, #20202013)` | base.css |
| `--graph-canvas` | `var(--surface-editor)` | base.css |
| `--graph-collapse-fg` | `var(--fg-secondary)` | base.css |
| `--graph-collapse-hover-fg` | `var(--fg)` | base.css |
| `--graph-control-fg` | `var(--fg-secondary)` | base.css |
| `--graph-control-row-bg` | `var(--graph-title-bg)` | base.css |
| `--graph-dot-bg` | `var(--surface-base)` | base.css |
| `--graph-edge` | `var(--border-base)` | base.css |
| `--graph-editor-dot-ring-bg` | `var(--surface-panel)` | base.css |
| `--graph-exposed-dot` | `light-dark(#4E9E2B, #7BD64B)` | base.css |
| `--graph-exposed-ring` | `var(--graph-exposed-dot)` | base.css |
| `--graph-field` | `var(--surface-recessed)` | base.css |
| `--graph-hairline` | `var(--divider)` | base.css |
| `--graph-header` | `var(--surface-raised)` | base.css |
| `--graph-inline-editor-bg` | `var(--graph-title-bg)` | base.css |
| `--graph-inputs-bg` | `light-dark(rgb(from var(--divider) r g b / 46%), rgb(from var(--border-strong) r g b / 46%))` | base.css |
| `--graph-marquee-bg` | `light-dark(rgb(from var(--accent) r g b / 16%), rgb(from var(--accent) r g b / 20%))` | base.css |
| `--graph-marquee-border` | `var(--graph-selection-ring)` | base.css |
| `--graph-node-hover-ring` | `light-dark(#8FB4D8, #327090)` | base.css |
| `--graph-outputs-bg` | `light-dark(rgb(from var(--border-field) r g b / 46%), rgb(from var(--border-base) r g b / 46%))` | base.css |
| `--graph-port-bool` | `#9C4FFF` | base.css |
| `--graph-port-dynamic` | `#B4B4B4` | base.css |
| `--graph-port-label-hover-fg` | `var(--fg)` | base.css |
| `--graph-port-matrix` | `#8FC1DF` | base.css |
| `--graph-port-sampler` | `#C1C1C1` | base.css |
| `--graph-port-texture` | `#FF8B8B` | base.css |
| `--graph-port-vec1` | `#84E4E7` | base.css |
| `--graph-port-vec2` | `#9AEF92` | base.css |
| `--graph-port-vec3` | `#F6FF9A` | base.css |
| `--graph-port-vec4` | `#FBCBF4` | base.css |
| `--graph-ports-bg` | `light-dark(rgb(from var(--surface-raised) r g b / 46%), rgb(from var(--surface-base) r g b / 46%))` | base.css |
| `--graph-preview-bg` | `var(--surface-raised)` | base.css |
| `--graph-property-node-bg` | `var(--surface-raised)` | base.css |
| `--graph-selection-ring` | `light-dark(#3574F0, #44C0FF)` | base.css |
| `--graph-text` | `var(--fg-secondary)` | base.css |
| `--graph-text-bright` | `var(--fg)` | base.css |
| `--graph-title-bg` | `light-dark(rgb(from var(--border-base) r g b / 46%), rgb(from var(--border-strong) r g b / 46%))` | base.css |
| `--hidden-veil` | `rgb(from var(--surface-panel) r g b / 60%)` | base.css |
| `--hidden-veil-recessed` | `rgb(from var(--surface-recessed) r g b / 60%)` | base.css |
| `--hover-bg` | `#2E3033` | crystal-dark.css |
| `--image-picker-drop-bg` | `rgb(from var(--accent) r g b / 18%)` | base.css |
| `--image-picker-frame` | `#FFFFFF` | base.css |
| `--image-picker-key-bg` | `rgb(from var(--fg) r g b / 12%)` | base.css |
| `--image-picker-refusal-fg` | `light-dark(#C62828, #FF8A80)` | base.css |
| `--image-picker-scrim` | `#000000A6` | base.css |
| `--image-picker-stage-bg` | `#00000080` | base.css |
| `--image-picker-well-bg` | `light-dark(#FFFFFF80, #00000040)` | base.css |
| `--image-picker-well-edge` | `rgb(from var(--fg) r g b / 22%)` | base.css |
| `--info` | `#3794FF` | crystal-dark.css |
| `--info-icon` | `#548AF7` | crystal-dark.css |
| `--insert-menu-band-bg` | `var(--surface-base)` | base.css |
| `--insert-menu-bg` | `var(--surface-panel)` | base.css |
| `--insert-menu-border` | `var(--border-strong)` | base.css |
| `--insert-menu-count-fg` | `var(--fg-hint)` | base.css |
| `--insert-menu-divider` | `var(--border-base)` | base.css |
| `--insert-menu-field-bg` | `var(--surface-recessed)` | base.css |
| `--insert-menu-field-border` | `var(--border-field)` | base.css |
| `--insert-menu-field-focus-border` | `var(--accent)` | base.css |
| `--insert-menu-hint-fg` | `var(--fg-hint)` | base.css |
| `--insert-menu-hover-bg` | `var(--hover-bg)` | base.css |
| `--insert-menu-icon-fg` | `var(--fg-secondary)` | base.css |
| `--insert-menu-key-bg` | `var(--surface-raised)` | base.css |
| `--insert-menu-key-border` | `var(--border-strong)` | base.css |
| `--insert-menu-key-fg` | `var(--fg-secondary)` | base.css |
| `--insert-menu-relation-fg` | `var(--fg-secondary)` | base.css |
| `--insert-menu-selected-bg` | `var(--selection-bg)` | base.css |
| `--insert-menu-target-fg` | `var(--fg)` | base.css |
| `--insert-menu-title-fg` | `var(--fg-secondary)` | base.css |
| `--inspection-arrow-fg` | `var(--fg-secondary)` | base.css |
| `--inspection-arrow-hover-bg` | `var(--border-base)` | base.css |
| `--inspection-arrow-hover-fg` | `var(--fg)` | base.css |
| `--inspection-clean-fg` | `var(--success)` | base.css |
| `--inspection-error-fg` | `var(--error)` | base.css |
| `--inspection-info-fg` | `var(--info)` | base.css |
| `--inspection-warning-fg` | `var(--warning)` | base.css |
| `--jump-list-disabled-fg` | `rgb(from var(--fg) r g b / 36%)` | base.css |
| `--kind-glyph-addon` | `light-dark(#4FA27D, #7AC0A0)` | base.css |
| `--kind-glyph-addon-selected` | `light-dark(#357F5E, #9EF2CB)` | base.css |
| `--kind-glyph-collection` | `light-dark(#9A6FCB, #B38FD8)` | base.css |
| `--kind-glyph-collection-selected` | `light-dark(#7B51AE, #E9BAFF)` | base.css |
| `--kind-glyph-control` | `light-dark(#4E93DE, #75B1ED)` | base.css |
| `--kind-glyph-control-selected` | `light-dark(#2F6FC0, #92E8FF)` | base.css |
| `--kind-glyph-layout` | `light-dark(#8C8780, #AEA79C)` | base.css |
| `--kind-glyph-layout-selected` | `light-dark(#6F6A63, #E2D9CB)` | base.css |
| `--kind-glyph-overlay` | `light-dark(#3AA39C, #68C4BE)` | base.css |
| `--kind-glyph-overlay-selected` | `light-dark(#237F79, #8CEFE8)` | base.css |
| `--kind-glyph-text` | `#CAA875` | base.css |
| `--kind-glyph-text-selected` | `light-dark(#946C28, #FFDA98)` | base.css |
| `--label-fg` | `var(--fg)` | base.css |
| `--launcher-bg` | `light-dark(var(--surface-base), var(--surface-overlay))` | base.css |
| `--launcher-border` | `light-dark(#0000001F, rgb(from var(--fg) r g b / 14%))` | base.css |
| `--launcher-dragged-shadow` | `0 8px 12px #00000059` | base.css |
| `--launcher-fg` | `var(--fg)` | base.css |
| `--launcher-folder-bg` | `rgb(from var(--fg) r g b / 8%)` | base.css |
| `--launcher-folder-hover-bg` | `rgb(from var(--fg) r g b / 13%)` | base.css |
| `--launcher-glass` | `blur(40px) saturate(1.25) luminosity(0.3) tint(var(--launcher-glass-tint)) noise(0.02)` | base.css |
| `--launcher-glass-tint` | `rgb(from var(--launcher-bg) r g b / 50%)` | base.css |
| `--launcher-group-bg` | `rgb(from var(--fg) r g b / 20%)` | base.css |
| `--launcher-group-joining-bg` | `rgb(from var(--accent) r g b / 45%)` | base.css |
| `--launcher-group-panel-bg` | `light-dark(var(--surface-panel), var(--surface-base))` | base.css |
| `--launcher-group-panel-border` | `var(--border-base)` | base.css |
| `--launcher-group-panel-glass` | `blur(48px) saturate(1.25) luminosity(0.3) tint(var(--launcher-group-panel-tint)) noise(0.02)` | base.css |
| `--launcher-group-panel-shadow` | `0 16px 40px light-dark(#0000002E, #00000073)` | base.css |
| `--launcher-group-panel-tint` | `rgb(from var(--launcher-group-panel-bg) r g b / 60%)` | base.css |
| `--launcher-heading-fg` | `var(--fg)` | base.css |
| `--launcher-hint-fg` | `var(--fg-secondary)` | base.css |
| `--launcher-radius` | `var(--window-radius)` | base.css |
| `--launcher-search-focus-line` | `var(--accent)` | base.css |
| `--launcher-well-bg` | `light-dark(#FFFFFFB3, #00000059)` | base.css |
| `--link` | `#4A88C7` | crystal-dark.css |
| `--link-card-bg` | `rgb(from var(--fg) r g b / 6%)` | base.css |
| `--link-card-glow` | `blur(44px) brightness(0.48) saturate(1.5)` | base.css |
| `--link-card-play-bg` | `rgb(0 0 0 / 60%)` | base.css |
| `--link-card-play-hover` | `rgb(0 0 0 / 80%)` | base.css |
| `--link-card-shadow` | `0 3px 12px #00000038` | base.css |
| `--link-card-spin` | `1s` | base.css |
| `--link-card-title` | `#9cc9ff` | base.css |
| `--list-hover-bg` | `var(--hover-bg)` | base.css |
| `--list-selected-bg` | `var(--selection-bg)` | base.css |
| `--list-selected-inactive-bg` | `var(--selection-inactive-bg)` | base.css |
| `--loading-bg` | `var(--surface-panel)` | base.css |
| `--loading-button-bg` | `rgb(from var(--fg) r g b / 12%)` | base.css |
| `--loading-button-hover-bg` | `rgb(from var(--fg) r g b / 20%)` | base.css |
| `--loading-fg` | `var(--fg)` | base.css |
| `--loading-light` | `var(--fg)` | base.css |
| `--loading-look-blur` | `8px` | base.css |
| `--loading-look-opacity` | `80%` | base.css |
| `--loading-look-sharp-opacity` | `35%` | base.css |
| `--loading-secondary-fg` | `var(--fg-secondary)` | base.css |
| `--loading-track` | `rgb(from var(--fg) r g b / 20%)` | base.css |
| `--loading-wash` | `rgb(from var(--surface-panel) r g b / 60%)` | base.css |
| `--markup-bullet-fg` | `var(--fg-hint)` | base.css |
| `--markup-code-bg` | `var(--hover-bg)` | base.css |
| `--markup-code-fg` | `var(--fg)` | base.css |
| `--markup-heading-fg` | `var(--fg)` | base.css |
| `--markup-link-fg` | `var(--link)` | base.css |
| `--markup-pre-bg` | `var(--surface-raised)` | base.css |
| `--markup-pre-border` | `var(--border-base)` | base.css |
| `--markup-pre-fg` | `var(--fg)` | base.css |
| `--markup-quote-rule` | `var(--divider)` | base.css |
| `--markup-table-rule` | `var(--border-base)` | base.css |
| `--markup-term-fg` | `var(--fg-secondary)` | base.css |
| `--mc-aqua` | `#55FFFF` | base.css |
| `--mc-black` | `#000000` | base.css |
| `--mc-blue` | `#5555FF` | base.css |
| `--mc-dark-aqua` | `#00AAAA` | base.css |
| `--mc-dark-blue` | `#0000AA` | base.css |
| `--mc-dark-gray` | `#555555` | base.css |
| `--mc-dark-green` | `#00AA00` | base.css |
| `--mc-dark-purple` | `#AA00AA` | base.css |
| `--mc-dark-red` | `#AA0000` | base.css |
| `--mc-gold` | `#FFAA00` | base.css |
| `--mc-gray` | `#AAAAAA` | base.css |
| `--mc-green` | `#55FF55` | base.css |
| `--mc-label-fg` | `#404040` | base.css |
| `--mc-light-purple` | `#FF55FF` | base.css |
| `--mc-nametag-bg` | `#00000040` | base.css |
| `--mc-red` | `#FF5555` | base.css |
| `--mc-slot-drag` | `#FFFFFF80` | base.css |
| `--mc-slot-fill` | `#8B8B8B` | base.css |
| `--mc-slot-highlight` | `#FFFFFF80` | base.css |
| `--mc-slot-light` | `#FFFFFF` | base.css |
| `--mc-slot-shade` | `#373737` | base.css |
| `--mc-white` | `#FFFFFF` | base.css |
| `--mc-yellow` | `#FFFF55` | base.css |
| `--media-caption-bg` | `rgb(0 0 0 / 75%)` | base.css |
| `--media-caption-fg` | `#FFFFFF` | base.css |
| `--media-controls-fg` | `light-dark(var(--fg), #FFFFFF)` | base.css |
| `--media-letterbox` | `#000000` | base.css |
| `--media-letterbox-fg` | `#FFFFFF` | base.css |
| `--media-progress` | `#FF2A6D` | base.css |
| `--media-progress-tip` | `#E02AC8` | base.css |
| `--media-start-bg` | `rgb(0 0 0 / 60%)` | base.css |
| `--media-start-hold` | `300ms` | base.css |
| `--menu-accelerator` | `rgb(from var(--fg) r g b / 75%)` | base.css |
| `--menu-arrow` | `rgb(from var(--fg) r g b / 75%)` | base.css |
| `--menu-bar-bg` | `var(--surface-base)` | base.css |
| `--menu-bar-burger-fg` | `var(--menu-bar-fg)` | base.css |
| `--menu-bar-burger-hover-fg` | `var(--fg)` | base.css |
| `--menu-bar-disabled-fg` | `var(--fg-disabled)` | base.css |
| `--menu-bar-fg` | `var(--fg)` | base.css |
| `--menu-bar-glass` | `none` | base.css |
| `--menu-bar-height` | `44px` | base.css |
| `--menu-bar-hover-bg` | `rgb(from var(--fg) r g b / 8%)` | base.css |
| `--menu-bar-open-fg` | `var(--fg)` | base.css |
| `--menu-bg` | `transparent` | base.css |
| `--menu-border` | `rgb(from var(--fg) r g b / 25%)` | base.css |
| `--menu-fg` | `var(--fg)` | base.css |
| `--menu-glass` | `var(--menu-glass-blur) tint(var(--menu-glass-tint)) fallback(var(--surface-base))` | base.css |
| `--menu-glass-blur` | `blur(8px) saturate(1.5)` | base.css |
| `--menu-glass-tint` | `rgb(from var(--surface-panel) r g b / 40%)` | base.css |
| `--menu-item-disabled-fg` | `rgb(from var(--fg) r g b / 45%)` | base.css |
| `--menu-item-focus-bg` | `rgb(from var(--fg) r g b / 14%)` | base.css |
| `--menu-mark` | `var(--fg)` | base.css |
| `--menu-radius` | `var(--radius-control)` | base.css |
| `--menu-separator` | `rgb(from var(--fg) r g b / 20%)` | base.css |
| `--menu-shadow` | `var(--shadow-popup)` | base.css |
| `--modified` | `#E2C08D` | crystal-dark.css |
| `--motion-alert` | `1200ms cubic-bezier(0.22, 0.61, 0.36, 1)` | base.css |
| `--motion-fade` | `250ms ease-out` | base.css |
| `--motion-fade-fast` | `150ms ease-out` | base.css |
| `--motion-fade-slow` | `450ms ease-out` | base.css |
| `--motion-flash` | `1s cubic-bezier(0.05, 0, 0, 1)` | base.css |
| `--motion-glide` | `320ms cubic-bezier(0.45, 0, 0.15, 1)` | base.css |
| `--motion-leave` | `200ms cubic-bezier(0.333333, 0.666667, 0.666667, 1)` | base.css |
| `--motion-morph` | `250ms cubic-bezier(0.4, 0, 0.2, 1)` | base.css |
| `--motion-move` | `300ms cubic-bezier(0, 0, 0, 1)` | base.css |
| `--motion-move-fast` | `150ms ease-out` | base.css |
| `--motion-move-slow` | `350ms cubic-bezier(0, 0, 0, 1)` | base.css |
| `--nav-arrow-fg` | `var(--fg-secondary)` | base.css |
| `--nav-bg` | `var(--surface-panel)` | base.css |
| `--nav-divider` | `var(--surface-base)` | base.css |
| `--nav-fg` | `color-mix(in srgb, var(--fg) 93%, var(--surface-panel))` | base.css |
| `--nav-link-fg` | `color-mix(in srgb, var(--accent-hover) 78%, var(--fg))` | base.css |
| `--nav-selected-bg` | `var(--accent-soft)` | base.css |
| `--new-project-card-bg` | `light-dark(#FFFFFF8C, rgb(from var(--fg) r g b / 6%))` | base.css |
| `--new-project-card-hover-bg` | `light-dark(#FFFFFFD9, rgb(from var(--fg) r g b / 11%))` | base.css |
| `--new-project-card-on-bg` | `rgb(from var(--accent) r g b / 18%)` | base.css |
| `--new-project-glass` | `blur(40px) saturate(1.25) luminosity(0.3) tint(rgb(from var(--launcher-bg) r g b / 72%)) noise(0.02)` | base.css |
| `--new-project-line` | `rgb(from var(--fg) r g b / 9%)` | base.css |
| `--notification-bg` | `var(--surface-base)` | base.css |
| `--notification-close-fg` | `var(--fg-hint)` | base.css |
| `--notification-close-hover-bg` | `var(--hover-bg)` | base.css |
| `--notification-close-hover-fg` | `var(--fg)` | base.css |
| `--notification-detail-fg` | `var(--fg)` | base.css |
| `--notification-error-fg` | `var(--error-icon)` | base.css |
| `--notification-hover-bg` | `var(--hover-bg)` | base.css |
| `--notification-info-fg` | `var(--info-icon)` | base.css |
| `--notification-secondary-fg` | `var(--fg-secondary)` | base.css |
| `--notification-secondary-hover-fg` | `var(--fg)` | base.css |
| `--notification-source-fg` | `var(--fg-secondary)` | base.css |
| `--notification-time-fg` | `var(--fg-hint)` | base.css |
| `--notification-title-fg` | `var(--fg)` | base.css |
| `--notification-warning-fg` | `var(--warning-icon)` | base.css |
| `--notifications-bg` | `transparent` | base.css |
| `--notifications-empty-fg` | `var(--fg)` | base.css |
| `--notifications-link-fg` | `var(--link)` | base.css |
| `--notifications-link-hover-fg` | `var(--accent-hover)` | base.css |
| `--notifications-title-fg` | `var(--fg-secondary)` | base.css |
| `--page-stack-empty-fg` | `var(--fg-hint)` | base.css |
| `--palette-bg` | `transparent` | base.css |
| `--palette-border` | `var(--menu-border)` | base.css |
| `--palette-category-fg` | `var(--fg-secondary)` | base.css |
| `--palette-close-motion` | `180ms cubic-bezier(0.4, 0, 1, 1)` | base.css |
| `--palette-crumb-fg` | `rgb(from var(--fg) r g b / 78%)` | base.css |
| `--palette-field-bg` | `var(--surface-recessed)` | base.css |
| `--palette-field-border` | `var(--border-field)` | base.css |
| `--palette-field-focus-border` | `var(--accent)` | base.css |
| `--palette-glass` | `var(--menu-glass)` | base.css |
| `--palette-hover-bg` | `var(--glass-hover-bg)` | base.css |
| `--palette-icon-fg` | `var(--fg-secondary)` | base.css |
| `--palette-key-bg` | `var(--surface-raised)` | base.css |
| `--palette-key-border` | `var(--border-base)` | base.css |
| `--palette-key-fg` | `var(--fg-secondary)` | base.css |
| `--palette-key-hover-border` | `var(--border-strong)` | base.css |
| `--palette-key-hover-fg` | `var(--fg-on-accent)` | base.css |
| `--palette-key-sep-fg` | `var(--fg-hint)` | base.css |
| `--palette-label-fg` | `var(--fg)` | base.css |
| `--palette-light` | `var(--accent)` | base.css |
| `--palette-light-end` | `light-dark(#7A4DFF, #B9A2FF)` | base.css |
| `--palette-light-motion` | `900ms ease-in-out` | base.css |
| `--palette-match-fg` | `var(--accent)` | base.css |
| `--palette-open-motion` | `450ms spring(0.35)` | base.css |
| `--palette-radius` | `var(--radius-control)` | base.css |
| `--palette-selected-bg` | `var(--glass-selected-bg)` | base.css |
| `--palette-shadow` | `var(--shadow-popup)` | base.css |
| `--palette-unfold-motion` | `350ms cubic-bezier(0.2, 0.8, 0.2, 1)` | base.css |
| `--panel-bg` | `var(--surface-panel)` | base.css |
| `--panel-gap` | `6px` | base.css |
| `--panel-glass` | `none` | base.css |
| `--panel-header-fg` | `var(--fg)` | base.css |
| `--panel-header-height` | `44px` | base.css |
| `--panel-header-icon` | `var(--fg-secondary)` | base.css |
| `--panel-header-icon-hover` | `var(--fg)` | base.css |
| `--panel-header-icon-hover-bg` | `var(--border-base)` | base.css |
| `--panel-header-icon-selected-bg` | `var(--pressed-bg)` | base.css |
| `--panel-header-sep` | `var(--surface-base)` | base.css |
| `--panel-min-height` | `120px` | base.css |
| `--peek-accent` | `var(--accent)` | base.css |
| `--peek-dim` | `#00000073` | base.css |
| `--peek-fade` | `150ms ease-out` | base.css |
| `--peek-outline` | `#FFFFFF59` | base.css |
| `--peek-outline-bg` | `#FFFFFF0D` | base.css |
| `--picture-square-a` | `light-dark(#E6E6E6, #2B2D30)` | base.css |
| `--picture-square-b` | `light-dark(#FFFFFF, #393B40)` | base.css |
| `--pressed-bg` | `#35373B` | crystal-dark.css |
| `--preview-close-hover-bg` | `var(--error)` | base.css |
| `--preview-close-hover-fg` | `var(--fg-on-accent)` | base.css |
| `--preview-fg` | `var(--fg)` | base.css |
| `--preview-open` | `220ms ease-out` | base.css |
| `--preview-surface-bg` | `var(--surface-editor)` | base.css |
| `--preview-thumbnail-bg` | `var(--surface-base)` | base.css |
| `--problems-bg` | `transparent` | base.css |
| `--problems-count-fg` | `var(--fg-hint)` | base.css |
| `--problems-empty-fg` | `var(--fg)` | base.css |
| `--problems-error-fg` | `var(--error-icon)` | base.css |
| `--problems-info-fg` | `var(--info-icon)` | base.css |
| `--problems-line-fg` | `var(--fg-hint)` | base.css |
| `--problems-message-fg` | `var(--fg)` | base.css |
| `--problems-options-fg` | `var(--fg-secondary)` | base.css |
| `--problems-options-hover-fg` | `var(--fg)` | base.css |
| `--problems-tab-active-count-fg` | `var(--fg-secondary)` | base.css |
| `--problems-tab-count-fg` | `var(--fg-hint)` | base.css |
| `--problems-warning-fg` | `var(--warning-icon)` | base.css |
| `--profiler-badge-bg` | `var(--surface-raised)` | base.css |
| `--profiler-bar-bad` | `var(--error-icon)` | base.css |
| `--profiler-bar-good` | `var(--fg-disabled)` | base.css |
| `--profiler-bar-warn` | `var(--warning-icon)` | base.css |
| `--profiler-better-fg` | `var(--success)` | base.css |
| `--profiler-caption-fg` | `var(--fg-hint)` | base.css |
| `--profiler-heading-fg` | `var(--fg-secondary)` | base.css |
| `--profiler-hint-code-fg` | `var(--warning-icon)` | base.css |
| `--profiler-live-bg` | `var(--accent-soft)` | base.css |
| `--profiler-live-fg` | `var(--fg)` | base.css |
| `--profiler-metric-fg` | `var(--fg)` | base.css |
| `--profiler-panel-bg` | `var(--surface-panel)` | base.css |
| `--profiler-pending` | `var(--fg-hint)` | base.css |
| `--profiler-playhead` | `var(--accent)` | base.css |
| `--profiler-recording-fg` | `var(--error-icon)` | base.css |
| `--profiler-row-hover-bg` | `var(--hover-bg)` | base.css |
| `--profiler-row-selected-bg` | `var(--selection-bg)` | base.css |
| `--profiler-scroll-thumb` | `var(--fg-disabled)` | base.css |
| `--profiler-strip-bg` | `var(--surface-recessed)` | base.css |
| `--profiler-tabs-bg` | `var(--surface-panel)` | base.css |
| `--profiler-timeline-bg` | `var(--surface-base)` | base.css |
| `--profiler-untracked-fg` | `var(--warning-icon)` | base.css |
| `--profiler-worse-fg` | `var(--error)` | base.css |
| `--profiler-zone-ring` | `var(--fg)` | base.css |
| `--profiler-zone-text` | `var(--fg-on-accent)` | base.css |
| `--progress-cancel-hover-bg` | `var(--hover-bg)` | base.css |
| `--progress-cancel-hover-fg` | `var(--fg)` | base.css |
| `--progress-cancelling-fg` | `var(--fg-disabled)` | base.css |
| `--progress-fill-bg` | `var(--accent)` | base.css |
| `--progress-hide-fg` | `var(--link)` | base.css |
| `--progress-hide-hover-fg` | `var(--accent-hover)` | base.css |
| `--progress-track-bg` | `var(--border-base)` | base.css |
| `--projects-swap-delay` | `100ms` | base.css |
| `--prompt-caption-fg` | `var(--fg)` | base.css |
| `--prompt-field-bg` | `var(--surface-recessed)` | base.css |
| `--prompt-field-fg` | `var(--fg)` | base.css |
| `--prompt-problem-fg` | `var(--error)` | base.css |
| `--radar-fill` | `#FFFFFF6D` | base.css |
| `--radar-web` | `var(--border-base)` | base.css |
| `--radius-card` | `12px` | base.css |
| `--radius-control` | `8px` | base.css |
| `--radius-panel` | `16px` | base.css |
| `--radius-pill` | `999px` | base.css |
| `--radius-small` | `4px` | base.css |
| `--region-drop-bg` | `light-dark(rgb(from var(--accent) r g b / 20%), rgb(from var(--accent) r g b / 33%))` | base.css |
| `--region-drop-border` | `var(--accent)` | base.css |
| `--run-action-disabled-fg` | `var(--fg-disabled)` | base.css |
| `--run-action-fg` | `var(--fg-secondary)` | base.css |
| `--run-action-hover-bg` | `var(--hover-bg)` | base.css |
| `--run-action-hover-fg` | `var(--fg)` | base.css |
| `--run-boundary-fg` | `var(--accent)` | base.css |
| `--run-gutter-fg` | `light-dark(#208A3C, #57965C)` | base.css |
| `--run-input-fg` | `var(--success)` | base.css |
| `--run-link-fg` | `var(--link)` | base.css |
| `--run-live-fg` | `var(--success-icon)` | base.css |
| `--run-notice-fg` | `var(--fg-hint)` | base.css |
| `--run-rail-bg` | `var(--surface-panel)` | base.css |
| `--run-rail-border` | `var(--divider)` | base.css |
| `--run-rail-failed` | `var(--error-icon)` | base.css |
| `--run-rail-fg` | `var(--fg)` | base.css |
| `--run-rail-hover-bg` | `var(--hover-bg)` | base.css |
| `--run-rail-idle` | `var(--fg-disabled)` | base.css |
| `--run-rail-selected-bg` | `var(--selection-bg)` | base.css |
| `--run-rail-stopped` | `var(--warning-icon)` | base.css |
| `--run-rail-time-fg` | `var(--fg-hint)` | base.css |
| `--sample-block-bg` | `var(--surface-editor)` | base.css |
| `--sample-block-border` | `var(--border-strong)` | base.css |
| `--sample-line-fg` | `var(--fg-hint)` | base.css |
| `--scene-hover` | `#00000066` | base.css |
| `--scene-marker` | `#FFFFFF` | base.css |
| `--scene-marker-hover` | `#FFAA00` | base.css |
| `--scene-marquee-bg` | `#FFFFFF26` | base.css |
| `--scene-marquee-border` | `#FFFFFF` | base.css |
| `--scene-preview` | `#FFFFFFCC` | base.css |
| `--scene-removal` | `#FF4040` | base.css |
| `--scene-selection` | `#FFAA00` | base.css |
| `--screen-glass` | `var(--glass)` | base.css |
| `--screen-scrim` | `#0000008C` | base.css |
| `--screen-scrim-blur` | `#00000059` | base.css |
| `--scrollbar-corner` | `transparent` | base.css |
| `--scrollbar-tail` | `transparent` | base.css |
| `--scrollbar-tail-hover` | `rgb(from var(--scrollbar-thumb) r g b / 20%)` | base.css |
| `--scrollbar-thumb` | `rgb(from var(--fg-secondary) r g b / 33%)` | base.css |
| `--scrollbar-thumb-hover` | `rgb(from var(--scrollbar-thumb) r g b / 60%)` | base.css |
| `--scrollbar-thumb-pressed` | `rgb(from var(--scrollbar-thumb) r g b / 80%)` | base.css |
| `--scrollbar-track` | `transparent` | base.css |
| `--search-excluded-fg` | `#6F737A` | islands-dark.css |
| `--search-field-bg` | `var(--surface-recessed)` | base.css |
| `--search-field-border` | `var(--border-field)` | base.css |
| `--search-field-caret` | `var(--fg)` | base.css |
| `--search-field-clear-fg` | `var(--fg-disabled)` | base.css |
| `--search-field-clear-hover-bg` | `var(--hover-bg)` | base.css |
| `--search-field-clear-hover-fg` | `var(--fg)` | base.css |
| `--search-field-error-fg` | `var(--error)` | base.css |
| `--search-field-fg` | `var(--fg)` | base.css |
| `--search-field-focus-border` | `var(--accent)` | base.css |
| `--search-field-icon-fg` | `var(--fg-secondary)` | base.css |
| `--search-field-option-fg` | `var(--fg-secondary)` | base.css |
| `--search-field-option-hover-bg` | `var(--hover-bg)` | base.css |
| `--search-field-option-hover-fg` | `var(--fg)` | base.css |
| `--search-field-option-on-bg` | `var(--accent)` | base.css |
| `--search-field-option-on-fg` | `var(--fg-on-accent)` | base.css |
| `--search-field-option-on-hover-bg` | `var(--accent-hover)` | base.css |
| `--search-match-fg` | `var(--modified)` | base.css |
| `--search-pill-border` | `rgb(from var(--fg) r g b / 20%)` | base.css |
| `--search-pill-hint-fg` | `var(--fg-secondary)` | base.css |
| `--search-pill-radius` | `var(--radius-pill)` | base.css |
| `--selection-bg` | `#04395E` | crystal-dark.css |
| `--selection-inactive-bg` | `#46484B` | crystal-dark.css |
| `--shadow-popup` | `0 15px 30px #0000003D` | base.css |
| `--slider-disabled-fill` | `var(--fg-disabled)` | base.css |
| `--slider-disabled-thumb` | `var(--fg-disabled)` | base.css |
| `--slider-fill` | `var(--success)` | base.css |
| `--slider-thumb` | `var(--fg)` | base.css |
| `--slider-thumb-hover` | `var(--fg)` | base.css |
| `--slider-thumb-ring` | `var(--fg-on-accent)` | base.css |
| `--slider-track` | `var(--surface-raised)` | base.css |
| `--snap-preview-bg` | `light-dark(#5A5F6640, #9AA0A640)` | base.css |
| `--snap-preview-border` | `light-dark(#3C4046AA, #C8CDD2AA)` | base.css |
| `--splitter-bg` | `var(--divider)` | base.css |
| `--splitter-hover-bg` | `var(--border-strong)` | base.css |
| `--splitter-pressed-bg` | `var(--fg)` | base.css |
| `--squiggle-error` | `var(--error)` | base.css |
| `--squiggle-info` | `var(--info)` | base.css |
| `--squiggle-warning` | `var(--warning)` | base.css |
| `--status-bar-bg` | `var(--surface-base)` | base.css |
| `--status-bar-crumb-fg` | `var(--fg-hint)` | base.css |
| `--status-bar-error-fg` | `var(--error)` | base.css |
| `--status-bar-fg` | `var(--fg-secondary)` | base.css |
| `--status-bar-glass` | `none` | base.css |
| `--status-bar-height` | `44px` | base.css |
| `--status-bar-hover-fg` | `var(--fg)` | base.css |
| `--status-bar-item-dim-fg` | `var(--fg-hint)` | base.css |
| `--status-bar-item-fg` | `var(--fg-secondary)` | base.css |
| `--status-bar-sep` | `var(--border-base)` | base.css |
| `--status-bar-warning-fg` | `var(--warning)` | base.css |
| `--stripe-error` | `var(--error)` | base.css |
| `--stripe-info` | `var(--info)` | base.css |
| `--stripe-warning` | `var(--warning)` | base.css |
| `--style-lab-ghost` | `#7A7A7A` | base.css |
| `--style-lab-ground-dark` | `#000000` | base.css |
| `--style-lab-ground-light` | `#FFFFFF` | base.css |
| `--style-lab-mark` | `#DFE1E5` | base.css |
| `--style-lab-mark-on-light` | `#1E1F22` | base.css |
| `--style-lab-shape-1` | `#E0398A` | base.css |
| `--style-lab-shape-2` | `#F08A24` | base.css |
| `--style-lab-shape-3` | `#2BC7A8` | base.css |
| `--style-lab-shape-4` | `#3C5BF0` | base.css |
| `--style-lab-shape-5` | `#8B3CF0` | base.css |
| `--style-lab-specimen-bg` | `light-dark(#00000012, #FFFFFF14)` | base.css |
| `--style-lab-specimen-on-light` | `#00000014` | base.css |
| `--success` | `#3C8527` | crystal-dark.css |
| `--success-icon` | `#5FAD65` | crystal-dark.css |
| `--surface-base` | `#26282B` | crystal-dark.css |
| `--surface-borrowed` | `#281F1C` | crystal-dark.css |
| `--surface-editor` | `#191A1C` | crystal-dark.css |
| `--surface-overlay` | `#2B2D30` | crystal-dark.css |
| `--surface-panel` | `#191A1C` | crystal-dark.css |
| `--surface-raised` | `#2B2B2B` | crystal-dark.css |
| `--surface-recessed` | `#131416` | crystal-dark.css |
| `--switch-bg` | `var(--surface-raised)` | base.css |
| `--switch-checked-bg` | `var(--success)` | base.css |
| `--switch-disabled-knob` | `var(--fg-disabled)` | base.css |
| `--switch-knob` | `var(--fg)` | base.css |
| `--switcher-close-hover-bg` | `var(--error)` | base.css |
| `--switcher-close-hover-fg` | `var(--fg-on-accent)` | base.css |
| `--switcher-fg` | `var(--fg)` | base.css |
| `--switcher-selected-ring` | `var(--fg)` | base.css |
| `--syntax-at-rule` | `light-dark(#CF222E, #FF7B72)` | schemes/base.css |
| `--syntax-at-rule-operator` | `var(--syntax-property-name)` | schemes/base.css |
| `--syntax-attribute` | `#B3AE60` | islands-dark.css |
| `--syntax-attribute-style` | `normal` | schemes/base.css |
| `--syntax-attribute-value` | `var(--syntax-value-color)` | schemes/base.css |
| `--syntax-boolean` | `var(--syntax-keyword)` | schemes/base.css |
| `--syntax-bracket` | `#6AAB73` | islands-dark.css |
| `--syntax-bracket-weight` | `normal` | schemes/base.css |
| `--syntax-captured-underline` | `#9E6294` | islands-dark.css |
| `--syntax-comment` | `#7A7E85` | islands-dark.css |
| `--syntax-comment-doc` | `var(--syntax-comment)` | schemes/base.css |
| `--syntax-comment-style` | `normal` | schemes/base.css |
| `--syntax-constant` | `#C77DBB` | islands-dark.css |
| `--syntax-constant-builtin` | `var(--syntax-keyword)` | schemes/base.css |
| `--syntax-constant-style` | `normal` | schemes/base.css |
| `--syntax-constant-weight` | `normal` | schemes/base.css |
| `--syntax-constructor` | `var(--syntax-type)` | schemes/base.css |
| `--syntax-deprecated` | `#6F737A` | islands-dark.css |
| `--syntax-doc-markup` | `var(--syntax-doc-tag)` | schemes/base.css |
| `--syntax-doc-tag` | `var(--syntax-keyword)` | schemes/base.css |
| `--syntax-doc-tag-style` | `normal` | schemes/base.css |
| `--syntax-doc-tag-weight` | `normal` | schemes/base.css |
| `--syntax-doc-value` | `var(--syntax-variable)` | schemes/base.css |
| `--syntax-doc-value-style` | `normal` | schemes/base.css |
| `--syntax-embedded` | `var(--editor-fg)` | schemes/base.css |
| `--syntax-error` | `#F75464` | islands-dark.css |
| `--syntax-function` | `#BCBEC4` | islands-dark.css |
| `--syntax-function-builtin` | `var(--syntax-function)` | schemes/base.css |
| `--syntax-function-call` | `var(--syntax-function)` | schemes/base.css |
| `--syntax-function-method` | `var(--syntax-function)` | schemes/base.css |
| `--syntax-function-special` | `var(--syntax-function-method)` | schemes/base.css |
| `--syntax-function-static` | `var(--syntax-function)` | schemes/base.css |
| `--syntax-function-static-style` | `normal` | schemes/base.css |
| `--syntax-keyword` | `#CF8E6D` | islands-dark.css |
| `--syntax-keyword-control` | `var(--syntax-keyword)` | schemes/base.css |
| `--syntax-keyword-operator` | `var(--syntax-keyword)` | schemes/base.css |
| `--syntax-keyword-weight` | `normal` | schemes/base.css |
| `--syntax-label` | `var(--syntax-keyword-control)` | schemes/base.css |
| `--syntax-markdown-address` | `var(--syntax-function-static)` | schemes/base.css |
| `--syntax-markdown-caution` | `light-dark(#CE0505, #F0524F)` | schemes/base.css |
| `--syntax-markdown-caution-bg` | `light-dark(#FCA4A7, #772E2C)` | schemes/base.css |
| `--syntax-markdown-code` | `var(--editor-fg)` | schemes/base.css |
| `--syntax-markdown-heading` | `var(--syntax-constant)` | schemes/base.css |
| `--syntax-markdown-important` | `light-dark(#B309B3, #A771BF)` | schemes/base.css |
| `--syntax-markdown-important-bg` | `light-dark(#F3D2F3, #5C4069)` | schemes/base.css |
| `--syntax-markdown-label` | `var(--syntax-keyword)` | schemes/base.css |
| `--syntax-markdown-language` | `var(--syntax-constant)` | schemes/base.css |
| `--syntax-markdown-link` | `light-dark(#006DCC, #548AF7)` | schemes/base.css |
| `--syntax-markdown-link-mark` | `var(--syntax-string)` | schemes/base.css |
| `--syntax-markdown-list-marker` | `var(--syntax-comment)` | schemes/base.css |
| `--syntax-markdown-marker` | `var(--syntax-keyword)` | schemes/base.css |
| `--syntax-markdown-note` | `light-dark(#063FDB, #3993D4)` | schemes/base.css |
| `--syntax-markdown-note-bg` | `light-dark(#C4DBFA, #245980)` | schemes/base.css |
| `--syntax-markdown-quote-marker` | `var(--syntax-comment)` | schemes/base.css |
| `--syntax-markdown-tip` | `light-dark(#067D17, #5C962C)` | schemes/base.css |
| `--syntax-markdown-tip-bg` | `light-dark(#B5E7BE, #39511F)` | schemes/base.css |
| `--syntax-markdown-title` | `var(--syntax-string)` | schemes/base.css |
| `--syntax-markdown-warning` | `light-dark(#B28C00, #A68A0D)` | schemes/base.css |
| `--syntax-markdown-warning-bg` | `light-dark(#F7E79F, #5C4F17)` | schemes/base.css |
| `--syntax-markup` | `var(--syntax-tag-mark)` | schemes/base.css |
| `--syntax-module` | `var(--editor-fg)` | schemes/base.css |
| `--syntax-number` | `#2AACB8` | islands-dark.css |
| `--syntax-operator` | `var(--editor-fg)` | schemes/base.css |
| `--syntax-parameter-reassigned-underline` | `var(--syntax-reassigned-underline)` | schemes/base.css |
| `--syntax-property` | `var(--syntax-variable)` | schemes/base.css |
| `--syntax-property-name` | `var(--syntax-selector)` | schemes/base.css |
| `--syntax-punctuation` | `#BCBEC4` | islands-dark.css |
| `--syntax-punctuation-bracket` | `var(--syntax-punctuation)` | schemes/base.css |
| `--syntax-punctuation-delimiter` | `var(--syntax-punctuation)` | schemes/base.css |
| `--syntax-reassigned-underline` | `#84868C` | islands-dark.css |
| `--syntax-selector` | `light-dark(#0550AE, #79C0FF)` | schemes/base.css |
| `--syntax-selector-mark` | `light-dark(#1F2328, #F0F6FC)` | schemes/base.css |
| `--syntax-selector-part` | `var(--syntax-selector-tag)` | schemes/base.css |
| `--syntax-selector-pseudo` | `var(--syntax-selector)` | schemes/base.css |
| `--syntax-selector-tag` | `light-dark(#0550AE, #7EE787)` | schemes/base.css |
| `--syntax-string` | `#6AAB73` | islands-dark.css |
| `--syntax-string-escape` | `#CF8E6D` | islands-dark.css |
| `--syntax-string-special` | `var(--syntax-string-escape)` | schemes/base.css |
| `--syntax-tag` | `var(--syntax-selector-tag)` | schemes/base.css |
| `--syntax-tag-attribute` | `var(--syntax-property-name)` | schemes/base.css |
| `--syntax-tag-declaration` | `var(--syntax-at-rule)` | schemes/base.css |
| `--syntax-tag-entity` | `var(--syntax-property-name)` | schemes/base.css |
| `--syntax-tag-mark` | `var(--syntax-selector-mark)` | schemes/base.css |
| `--syntax-type` | `#BCBEC4` | islands-dark.css |
| `--syntax-type-builtin` | `var(--syntax-keyword)` | schemes/base.css |
| `--syntax-type-enum` | `var(--syntax-type)` | schemes/base.css |
| `--syntax-type-enum-style` | `normal` | schemes/base.css |
| `--syntax-type-interface` | `var(--syntax-type)` | schemes/base.css |
| `--syntax-type-parameter` | `var(--syntax-type)` | schemes/base.css |
| `--syntax-type-qualifier` | `var(--syntax-keyword)` | schemes/base.css |
| `--syntax-unnecessary` | `#5E6269` | islands-dark.css |
| `--syntax-unresolved` | `var(--syntax-error)` | schemes/base.css |
| `--syntax-value` | `var(--syntax-selector-mark)` | schemes/base.css |
| `--syntax-value-color` | `light-dark(#0A3069, #A5D6FF)` | schemes/base.css |
| `--syntax-value-escape` | `var(--syntax-value-string)` | schemes/base.css |
| `--syntax-value-function` | `light-dark(#6639BA, #D2A8FF)` | schemes/base.css |
| `--syntax-value-important` | `var(--syntax-at-rule)` | schemes/base.css |
| `--syntax-value-number` | `var(--syntax-property-name)` | schemes/base.css |
| `--syntax-value-string` | `var(--syntax-value-color)` | schemes/base.css |
| `--syntax-value-unit` | `var(--syntax-value)` | schemes/base.css |
| `--syntax-value-variable` | `var(--syntax-value)` | schemes/base.css |
| `--syntax-variable` | `#BCBEC4` | islands-dark.css |
| `--syntax-variable-builtin` | `var(--syntax-keyword)` | schemes/base.css |
| `--syntax-variable-captured` | `var(--syntax-variable-member)` | schemes/base.css |
| `--syntax-variable-member` | `var(--syntax-property)` | schemes/base.css |
| `--syntax-variable-parameter` | `var(--syntax-variable)` | schemes/base.css |
| `--tab-active-bg` | `var(--surface-raised)` | base.css |
| `--tab-active-border` | `var(--border-base)` | base.css |
| `--tab-active-fg` | `var(--fg)` | base.css |
| `--tab-bg` | `transparent` | base.css |
| `--tab-close-fg` | `var(--fg-secondary)` | base.css |
| `--tab-close-hover-fg` | `var(--fg)` | base.css |
| `--tab-disabled-bg` | `var(--surface-raised)` | base.css |
| `--tab-disabled-fg` | `var(--fg-disabled)` | base.css |
| `--tab-fg` | `var(--fg-secondary)` | base.css |
| `--tab-focused-bg` | `var(--accent-soft)` | base.css |
| `--tab-focused-border` | `var(--accent)` | base.css |
| `--tab-focused-fg` | `var(--fg)` | base.css |
| `--tab-hover-bg` | `var(--hover-bg)` | base.css |
| `--tab-library-bg` | `var(--surface-borrowed)` | base.css |
| `--tab-pane-bg` | `transparent` | base.css |
| `--tab-strip-bg` | `transparent` | base.css |
| `--taskbar-bg` | `var(--surface-overlay)` | base.css |
| `--taskbar-edge-end` | `rgb(from var(--fg) r g b / 4%)` | base.css |
| `--taskbar-edge-mid` | `light-dark(rgb(from var(--fg) r g b / 14%), rgb(from var(--fg) r g b / 45%))` | base.css |
| `--taskbar-entry-active-bg` | `light-dark(rgb(from var(--fg) r g b / 7%), rgb(from var(--fg) r g b / 20%))` | base.css |
| `--taskbar-entry-active-fg` | `var(--fg)` | base.css |
| `--taskbar-entry-active-hover-bg` | `light-dark(rgb(from var(--fg) r g b / 10%), rgb(from var(--fg) r g b / 30%))` | base.css |
| `--taskbar-entry-attention-bg` | `var(--attention)` | base.css |
| `--taskbar-entry-attention-fg` | `var(--fg-on-accent)` | base.css |
| `--taskbar-entry-attention-held-bg` | `rgb(from var(--attention) r g b / 80%)` | base.css |
| `--taskbar-entry-attention-off-bg` | `rgb(from var(--attention) r g b / 0%)` | base.css |
| `--taskbar-entry-badge-bg` | `var(--error)` | base.css |
| `--taskbar-entry-badge-fg` | `var(--fg-on-accent)` | base.css |
| `--taskbar-entry-close-motion` | `280ms cubic-bezier(0.333333, 1, 0.666667, 1)` | base.css |
| `--taskbar-entry-fg` | `var(--fg)` | base.css |
| `--taskbar-entry-hidden-fg` | `var(--fg)` | base.css |
| `--taskbar-entry-hover-bg` | `light-dark(rgb(from var(--fg) r g b / 4%), rgb(from var(--fg) r g b / 10%))` | base.css |
| `--taskbar-entry-hover-fg` | `var(--fg)` | base.css |
| `--taskbar-entry-open-motion` | `400ms cubic-bezier(0.333333, 1, 0.666667, 1)` | base.css |
| `--taskbar-entry-progress` | `var(--accent-soft)` | base.css |
| `--taskbar-entry-radius` | `var(--radius-control)` | base.css |
| `--taskbar-focus-ring` | `var(--fg)` | base.css |
| `--taskbar-glass` | `var(--glass)` | base.css |
| `--taskbar-height` | `68px` | base.css |
| `--taskbar-indicator` | `var(--fg-secondary)` | base.css |
| `--taskbar-indicator-active` | `var(--accent)` | base.css |
| `--taskbar-indicator-attention` | `var(--attention-mark)` | base.css |
| `--taskbar-indicator-hidden` | `var(--fg-disabled)` | base.css |
| `--taskbar-start-hover-tint` | `#D4E2FF` | base.css |
| `--taskbar-start-pressed-tint` | `#B7CDF7` | base.css |
| `--text-selection-bg` | `light-dark(var(--selection-bg), #0041C6CC)` | base.css |
| `--tooltip-bg` | `transparent` | base.css |
| `--tooltip-border` | `var(--menu-border)` | base.css |
| `--tooltip-fg` | `var(--fg)` | base.css |
| `--tooltip-glass` | `var(--menu-glass)` | base.css |
| `--tooltip-shadow` | `none` | base.css |
| `--tooltip-solid-bg` | `light-dark(rgb(from var(--surface-overlay) r g b / 96%), var(--surface-overlay))` | base.css |
| `--tree-bg` | `transparent` | base.css |
| `--tree-dimmed-fg` | `var(--fg-hint)` | base.css |
| `--tree-drop-bg` | `var(--accent-soft)` | base.css |
| `--tree-drop-border` | `var(--accent)` | base.css |
| `--tree-editor-bg` | `var(--surface-recessed)` | base.css |
| `--tree-editor-border` | `var(--accent)` | base.css |
| `--tree-fg` | `var(--fg)` | base.css |
| `--tree-font-size` | `16px` | base.css |
| `--tree-match-fg` | `var(--fg)` | base.css |
| `--tree-selected-bg` | `var(--accent-soft)` | base.css |
| `--tree-selected-fg` | `var(--fg-on-accent)` | base.css |
| `--tree-selected-inactive-bg` | `var(--selection-inactive-bg)` | base.css |
| `--tree-selected-inactive-fg` | `var(--fg)` | base.css |
| `--tree-twisty-fg` | `var(--fg-secondary)` | base.css |
| `--tree-twisty-hover-fg` | `var(--fg)` | base.css |
| `--warning` | `#CCA700` | crystal-dark.css |
| `--warning-icon` | `#FFAF0F` | base.css |
| `--welcome-line` | `rgb(from var(--fg) r g b / 10%)` | base.css |
| `--window-bg` | `var(--surface-panel)` | base.css |
| `--window-close-hover-bg` | `#E81123` | base.css |
| `--window-close-hover-fg` | `var(--fg-on-accent)` | base.css |
| `--window-close-motion` | `var(--motion-leave)` | base.css |
| `--window-control-hover-bg` | `rgb(from var(--fg) r g b / 14%)` | base.css |
| `--window-control-hover-fg` | `var(--fg)` | base.css |
| `--window-control-width` | `46px` | base.css |
| `--window-edge` | `light-dark(#0000002E, #FFFFFF1F)` | base.css |
| `--window-fg` | `var(--fg)` | base.css |
| `--window-glass` | `var(--glass)` | base.css |
| `--window-glass-tint` | `light-dark(rgb(from var(--surface-base) r g b / 65%), rgb(from var(--surface-panel) r g b / 40%))` | base.css |
| `--window-icon-glyph` | `var(--fg-on-accent)` | base.css |
| `--window-icon-mono-fg` | `var(--fg-on-accent)` | base.css |
| `--window-icon-monogram-shadow` | `#000000C0` | base.css |
| `--window-icon-radius` | `25%` | base.css |
| `--window-icon-tile-1` | `linear-gradient(135deg, light-dark(#3568C8, #4A7CE0), light-dark(#3D2EAC, #3E26DA))` | base.css |
| `--window-icon-tile-2` | `linear-gradient(135deg, light-dark(#2E8C58, #3FA36B), light-dark(#287871, #368C84))` | base.css |
| `--window-icon-tile-3` | `linear-gradient(135deg, light-dark(#C2762A, #D98A3A), light-dark(#A73624, #C63C26))` | base.css |
| `--window-icon-tile-4` | `linear-gradient(135deg, light-dark(#7550C4, #8B63D9), light-dark(#983CB2, #B43FD0))` | base.css |
| `--window-icon-tile-5` | `linear-gradient(135deg, light-dark(#2490A0, #2FA7B8), light-dark(#1F4A8A, #28599E))` | base.css |
| `--window-icon-tile-6` | `linear-gradient(135deg, light-dark(#C24A68, #D85A7A), light-dark(#AC3A81, #D03796))` | base.css |
| `--window-icon-tile-mono` | `linear-gradient(135deg, #DE2A4D, #C51E7C)` | base.css |
| `--window-maximise-easing` | `cubic-bezier(0.25, 0.46, 0.45, 0.94)` | base.css |
| `--window-maximise-time` | `250ms` | base.css |
| `--window-minimise-motion` | `220ms cubic-bezier(0.333333, 0.666667, 0.666667, 1)` | base.css |
| `--window-open-motion` | `var(--motion-move-slow)` | base.css |
| `--window-outline` | `none` | base.css |
| `--window-pin-sound` | `system-pin, "crystalgui:sounds/ui/pin.ogg"` | base.css |
| `--window-radius` | `var(--radius-card)` | base.css |
| `--window-restore-motion` | `450ms cubic-bezier(0.3, 0, 0.15, 1)` | base.css |
| `--window-shadow` | `0 0 0 1px transparent, 0 2px 14px light-dark(#00000033, #00000086), 0 8px 28px 2px light-dark(#0000005C, #000000C0)` | base.css |
| `--window-shadow-inactive` | `0 0 0 1px var(--window-edge), 0 1px 8px light-dark(#0000001F, #00000045), 0 11px 26px light-dark(#00000037, #00000064)` | base.css |
| `--window-shadow-pinned` | `0 0 0 1px light-dark(#00000055, #FFFFFF00), 0 0 36px light-dark(#FFFFFFE6, #FFFFFF66), 0 0 64px light-dark(#FFFFFFB3, #FFFFFF59), 0 0 110px 4px light-dark(#FFFFFF66, #FFFFFF33)` | base.css |
| `--window-shadow-pinned-inactive` | `0 0 0 1px light-dark(#0000003D, #FFFFFF00), 0 0 30px light-dark(#FFFFFFB3, #FFFFFF42), 0 0 52px light-dark(#FFFFFF73, #FFFFFF38), 0 0 90px 4px light-dark(#FFFFFF40, #FFFFFF1F)` | base.css |
| `--window-title-active-fg` | `var(--fg)` | base.css |
| `--window-title-bg` | `var(--surface-base)` | base.css |
| `--window-title-glass-tint` | `light-dark(#FFFFFF1C, rgb(from var(--fg) r g b / 11%))` | base.css |
| `--window-title-height` | `40px` | base.css |
| `--window-unpin-sound` | `system-unpin, "crystalgui:sounds/ui/unpin.ogg"` | base.css |
| `--workbench-bg` | `var(--surface-base)` | base.css |
| `--workbench-control-hover-bg` | `var(--hover-bg)` | base.css |
| `--workbench-control-pressed-bg` | `var(--pressed-bg)` | base.css |
| `--zoom-indicator-bg` | `var(--surface-overlay)` | base.css |
| `--zoom-indicator-border` | `var(--border-base)` | base.css |
| `--zoom-indicator-fg` | `var(--fg)` | base.css |
| `--zoom-indicator-hover-bg` | `var(--hover-bg)` | base.css |
| `--zoom-indicator-reset-fg` | `var(--link)` | base.css |
<!-- TOKENS:END -->
