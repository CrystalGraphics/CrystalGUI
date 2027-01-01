# Shipped assets — `assets/crystalgui/`

> Read before touching anything in `core/src/main/resources/assets/crystalgui/`: everything under `resources/` ships.
> The build leaves out only a `CLAUDE.md`: `ui/` has one, for the built-in CSS.

## Shipped assets

> **CrystalGUI ships no shader.** Everything the UI draws is a CrystalGraphics canvas material (`CgCanvas`,
> `CgCanvasPrimitives`: element, curve, text, glass), precached by the engine. A surface the canvas cannot draw is a
> canvas feature added to CrystalGraphics, never a shader here (`CrystalGraphics/docs/PRECACHE.md`).

| Path | Notes |
|---|---|
| `ui/styles/crystal.css`, and the folders beside it | **The built-in styles**, `StyleSheet.DEFAULT`: `crystal.css` puts every file in the layer of its folder (`base`, `widgets`, `features` for `editor/`, `graph/` and `game/`, `workbench`, `apps`, `desktop`). A later layer wins whatever the selector; an app's own sheet and a theme win over all of them. A file has one component's rules. Every colour is a theme's variable. |
| `ui/themes/base.css`, `crystal-dark.css`, `crystal-light.css` | What every theme starts from, and the two themes. `ui/schemes/base.css` is the same for schemes. See `CGUI_THEMING.md`. |
| `ui/schemes/*.css` | Editor colour schemes, the second, independent axis. `islands-dark` is the default. |
| `ui/styles/ore.css`, and `ore/` beside it | The Ore look, optional, ported from LDLib2's `ore.lss`. An index and a folder as `crystal.css` is: a file in `ore/` restyles what Crystal's file of the same name does, in the layer `ore.<folder's>`. Sprites in `ui/sprites/ore.json`, atlas `textures/gui/ore_styles.png`. |
| `ui/icons/` | The icon library, by meaning (`dev-docs/CGUI_COMMANDS.md` lists the folders). 16 units with 1-unit lines, mostly IntelliJ's; what follows `color` uses `currentColor`: `icon("crystalgui:actions/delete")` in CSS. |
| `ui/icons/files/*.svg` | What a file is, in the file tree and on tabs: IntelliJ Platform icons (Apache 2.0) and ours, 16 units, with their own colours. |
| `ui/icons/files.json` | The default file-icon theme: extension or name → icon. Colour is not in it. |
| `ui/icons/ATTRIBUTION.md` | **An obligation**: MIT and Apache 2.0 require the notices to travel with the jar. Indexed from `THIRD-PARTY.md`. |
| `sources/**` | Injected into the jar by `tasks.jar`, not in `src/main/resources`: the API's `.java` files, so the documentation popup quotes real declarations (`SourceArchives.ResourceArchive`). `BundledSources` scans the classpath for `assets/<namespace>/sources/`, so any mod makes its API quotable by shipping its sources there. CrystalGraphics' own (`assets/crystalgraphics/sources/`) ship in the language jar, the only jar that reads them. |
| `screens/chest.cgui` | A three-row chest as vanilla draws it: `generic_54` in its two parts, its titles in `labelview`s. The container gauntlet's parity screen. |
| `screens/furnace.cgui` | A furnace screen as the UI Builder writes one: vanilla's texture, each `itemslot` naming its menu slot. `MenuPage` lays it out; the Library lists it as the Furnace Screen starter. Styles inline, so it places as a starter too. |
| `textures/gui/gdp_styles.png`, `Spritesheet_UI_Flat.png` | Referenced by nothing today. |
| `textures/gallery/star.png` | A 128 px anti-aliased star on transparency, drawn for the picture effects scene, and the file picture `UIImage`'s preview and tests use. |
| (Minecraft's font) | **Not here**: CrystalGraphics ships it, `crystalgraphics:ui/fonts/Minecraft.otf` and `Minecraft-Bold.otf` (SIL OFL 1.1). They are Minecraft's own letters and spacing, sharp at multiples of 10 px; `base/fonts.css` declares them as the family `Minecraft`. |
| `ui/fonts/Roboto.ttf`, `Roboto-Italic.ttf`, `Inter.ttf`, `Inter-Italic.ttf`, `JetBrainsMono.ttf`, `JetBrainsMono-Italic.ttf` | The UI face (Roboto), a second for a UI that asks for it (Inter) and the code face, each with its italic, SIL OFL 1.1, each licence beside it. All are variable, so `font-weight` draws real weights on their `wght` axes: 100 to 900, and 100 to 800 for the code face. `base/fonts.css` declares them as the families `Roboto`, `Inter` and `JetBrains Mono`. A glyph none covers comes from the installed fonts (`CgSystemFonts`). |
| (Twemoji) | **Not here**: CrystalGraphics ships it, `crystalgraphics:ui/fonts/emoji/Twemoji.ttf` (CC BY 4.0), Twemoji 17 as a COLR font. `base/fonts.css` declares the family `Twemoji`, and the default `font-family` puts it after Roboto, so every emoji draws in Twemoji's colours on every computer. |
| (boxes, curves, gradients, grids, glass, the blur) | **Not here**: CrystalGraphics' canvas (`CgCanvas`, `crystalgraphics:shaders/ui/`, `UI.md`) and its blur (`CgGpuOps.blurScaled`). Every element antialiases its own edges when rotated or sheared, with no MSAA; `cgui-gallery`'s `edges` page shows each kind. |

## Icons

**A UI names an icon; CrystalGraphics draws it.** An icon is `"namespace:name"`, a file at
`assets/{ns}/ui/icons/{name}.svg`. `CgUiImage.icon(name)` holds the name and picks the file when it draws, so a
light/dark swap reaches every icon with no restyle. Drawing is `SvgPicture` (`CrystalGraphics/docs/UI.md` § 8).

```css
.save { overlay: icon("crystalgui:save"); }                     /* follows `color` (currentColor) */
.warn { overlay: icon("crystalgui:warning", #E0A040); }          /* a fixed tint */
.flat { overlay: icon("crystalgui:files/java", monochrome); } /* every fill forced to the tint */
```

```java
CgUiImage.Icon save = CgUiImage.findIcon("crystalgui:save");     // null when the file will not draw: say so
element.generalStyle(g -> g.overlay(save == null ? CgUiImage.NONE : save));
CgUiImage dark = save.variant(FileIconTheme.Variant.DARK);       // one element pinned to the dark drawing
CgUiImage.Icon fileIcon = FileIconTheme.getDefault().imageFor("Main.java", false, false);
```

- `FileIconTheme` ports VS Code's file-icon-theme JSON: extension and exact name to icon, longest extension first;
  the colour comes from the `.filetype-*` class it returns.
- `overlay-tint` multiplies an icon's own colours.
- `SvgPicture.usesCurrentColor()` tells a chrome mark (drawn in `color`) from artwork (its own palette): `WindowIcon` puts a
  tile under a mark and none under artwork. An application's icon may be an item instead, which Minecraft draws
  (`ApplicationKind.Builder.icon(CgItemStack)`); menus draw SVGs alone.

### The file-type set: IntelliJ Platform

Fifty IntelliJ Platform icons (Apache 2.0): 47 from `platform/icons/src/fileTypes/` plus `folder`, `package` and
`moduleGroup` from `nodes/`, verbatim (`ATTRIBUTION.md`, `THIRD-PARTY.md`).

- Kotlin, Python, TypeScript, Rust, Go, C/C++, Ruby, PHP, shell, SQL, Markdown and GLSL have no icon in the set: they
  show the plain document, and `files.json` still lists each so it keeps its `.filetype-*` class.
- A row has a `.filetype-*` class, for a stylesheet that colours its label. The icon has its own fills: for one colour, write
  `icon("...", monochrome)`.

### The brand mark: `crystalgui:apps/crystal`

`ui/icons/apps/crystal.svg`, original artwork: a crystal cluster of three hexagonal prisms fanning from one base. Its rules:

1. Filled polygons and gradients only, no strokes.
2. No `currentColor`: that is what tells `WindowIcon` it is artwork and needs no tile.
3. One shard placed three times through `<g transform="translate() rotate() scale()">`, composed rightmost first
   (`CgSvgTransformOrderTest`).
4. Judged by the engine's own drawing (`ui-svg`, `cgui-svg-icon`), never a browser's.

### Application icons: `crystalgui:apps/frame-profiler`, `crystalgui:apps/vfx-lab`, `harness:cues`

Declared on each `ApplicationKind` with `.icon(...)`. A window with no icon of its own takes its application's
(`WindowFrame.iconName`), so the taskbar, previews, switcher and caption agree. One recipe for all three: a 64-unit
tile, `rx` 14, a `#33373F` to `#0E1013` gradient with a soft light at the top-left, and a saturated picture of the
tool on it.

| Icon | What it draws |
|---|---|
| `apps/frame-profiler` | Frame times as eleven bars over faint rules and a dashed budget line |
| `apps/vfx-lab` | A white-cyan core in a blue halo, ringed by two tilted ellipses |
| `harness:cues` | A hit spark: a white-hot core, twenty tapered streaks, a faint shock ring. Ships with the harness |

**No `stroke-dasharray` is read**: a dashed line is drawn as separate segments.
