# What CrystalGUI can draw, and what catches people out

**This isn't a list of things to use.** Pick what the subject asks for: one of these used well beats four of them. Each
link has the CSS and pictures of it, so open the page before writing any. Paths are from `docs/css/reference/`.

**Everything Chromium's CSS can do is here too**, so this page only has what's extra and what's different.

## Things a web page can't do

| You could | With | Good for | Don't |
|---|---|---|---|
| show the real thing | `ItemView`, `ItemSlot`, `BlockView`, `EntityView`, `FluidView`: `element-types.md` | nearly always better than an icon of it | squash them, or show ten turning mobs |
| put a 3D scene in the page | `SceneView`: `dev-docs/CGUI_WIDGETS.md` | a machine, a map, a room to choose | make it a background nobody looks at |
| see the game through a panel | `backdrop-filter`: `images/filters.md`, `docs/css/styling/frosted-glass.md` | one surface over the world | stack glass on glass, or forget `fallback()` |
| make a surface alive | a `material()`, which is a small shader: `images/image-values.md` | the one memorable thing: water, fire, energy | run a heavy one behind text |
| set letters on fire | `fill-image`, `stroke`, `text-shadow`: `text/effects.md` | a title, a hit, a rare name | use on anything the player has to read twice |
| make a picture glow by its shape | `stroke`, `picture-shadow`: `images/effects.md` | rarity, *this one is chosen* | give every item one |
| build it from pixel art | `sprite()`, `asset()`, `border-image`: `images/image-values.md`, `borders/border-images.md` | frames that stretch properly | mix pixel sizes, or stretch the corners |
| look like Minecraft | `.sheet("crystalgui:ore", …)`: `docs/css/core/01-stylesheets.md` | a screen that belongs beside vanilla's | half of it. Take all of it, or only its sprites |

## Shape, colour and space

- **Shape says a lot for very little:** `corner-shape` for tickets, tags and carved stone (`borders/corner-shapes.md`),
  `clip-path` and `mask` for torn or cut edges (`images/masks-and-clipping.md`).
- **Colour:** `light-dark()`, `color-mix()` and `rgb(from …)` work one colour out from another (`values/colours.md`).
- **Blend modes** make light look like light: `screen` or `plus-lighter` on a glow (`images/blend-modes.md`).
- **Fonts that ship:** IBM Plex Sans (`--font-ui`), JetBrains Mono (`--font-mono`) and `"Minecraft"`. A mod can bring its own
  with `@font-face` (`docs/css/core/19-fonts.md`). Check its licence first.
- **The theme's sizes, corners, colours and movement** are in `values/theme-variables.md`.

## Movement

- **Answering the player:** a `transition` (`motion/transitions.md`) with a theme's `--motion-*` variable, so it feels like the
  rest. In a UI with a look of its own, `spring()` is worth trying on position and size, never on a colour.
- **On its own:** an `animation` (`motion/animations.md`), for one thing at a time.
- **Between two layouts:** a view transition (`motion/view-transitions.md`) moves a chosen card into its details.
- **From Java**, for something with a start and an end, such as a reward: `motion/web-animations-api.md`.
- **Move `transform` and `opacity`**, so nothing round it is laid out again. Move a picture or a shape and not words:
  letters that keep growing look rough.
- **Nothing tells you that a player wants less movement.** `prefers-reduced-motion` always answers *no preference*. So never
  flash, and don't keep anything big moving behind text.

## What catches people out

| What happens | Why | Do |
|---|---|---|
| **buttons vanish on a card** | a button's own background is `--surface-raised`, the obvious colour for the card too | give the card `--surface-panel` or a border, or give the button a colour |
| the page is see-through, or black | a page has no background of its own | give the root one, such as `var(--surface-panel)` |
| things stack downwards | the default direction is `column`, not a browser's `row` | `flex-direction: row` |
| long contents push out of the side | `flex-shrink` is `0` here, and a browser's is `1` | on what should fill: `width: 0; flex-grow: 1;` |
| `width` is smaller than you expected | sizes include padding and borders (`border-box`) | count them in |
| white text on white in Crystal Light | a colour written into the sheet | a variable, or `light-dark()` |
| text over the world comes and goes | there's a cloud behind it | a backing, or `text-shadow` or a `stroke` round the letters |
| a glow is cut off | an element round it clips, such as a scroller | make room with padding inside it |
| a heavy or condensed font looks regular | `@font-face` doesn't say which weights and widths the file has | add `font-weight: 100 1000; font-stretch: 25% 151%;` with the file's own ranges |
| it looks blurry | pixel art scaled by 1.5 | whole multiples, and `image-rendering: pixelated` |
| one line of web CSS does nothing | it's one of the few that are missing, or it's about phones, printers or browsers | read the log, then `web-compatibility.md`. If you needed it, tell the user |

`docs/css/core/02-find-and-fix-mistakes.md` is for anything that isn't here.
