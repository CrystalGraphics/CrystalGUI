<div align="center">

<img src="docs/images/crystalgui-banner.png" alt="Crystal GUI: a web-inspired UI engine for Java" width="100%">

<sub>The music player in the banner, with its frosted glass backdrop and surrounding circles, is a real Crystal GUI interface, built in its UI Builder: open <a href="docs/banner/banner.cgui"><code>banner.cgui</code></a> to see how it's made.</sub>

DOM and shadow roots · A real CSS cascade · Flexbox and grid · Server-driven UI · A code editor and workbench

[![Crystal Graphics](https://img.shields.io/badge/Rendered%20by-Crystal%20Graphics-1E40C8?style=flat-square)](https://github.com/CrystalGraphics/CrystalGraphics)
[![Java](https://img.shields.io/badge/Java-8%2B-E76F00?style=flat-square&logo=openjdk&logoColor=white)](docs/CGUI_BUILD.md)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.7.10%20to%2026.3-3C8527?style=flat-square)](docs/CGUI_SETUP.md)
[![License](https://img.shields.io/badge/License-LGPL--3.0-blue?style=flat-square)](COPYING.LESSER)

</div>

---

CrystalGUI brings the way the web builds interfaces to Java: a node tree with shadow roots, stylesheets with selectors
and transitions, flexbox and grid layout, and a widget set that runs all the way up to a code editor, a node graph and a
windowed desktop. Build a UI for your own application or your Minecraft mod, style it with CSS, and serve it from a
server to every player who opens it.

Under the hood, each frame cascades styles, lays the tree out once and records its painting off the render thread,
drawn through [Crystal Graphics](https://github.com/CrystalGraphics/CrystalGraphics) on Vulkan or OpenGL, which also
renders all of its text and fonts. A server builds and sends UI trees with no graphics and no fonts at all. The core
names no Minecraft, loader or GL type, and it ships for Minecraft as **one jar** for every loader and version, plus an
optional language jar.

## Features

### The engine

- **DOM** — a node tree with shadow roots, events that capture and bubble, focus, and a top layer for menus and popovers.
- **CSS** — a real cascade: tag, class, id and pseudo-class selectors, custom properties, transitions and transforms.
- **Layout** — flexbox and grid through [Taffy](https://github.com/DioxusLabs/taffy), the layout engine behind Dioxus and Bevy.
- **Painting** — rounded boxes and borders, gradients, nine-slice sprites and a full SVG renderer, recorded off the
  render thread.
- **Text** — fonts and text rendered by [Crystal Graphics](https://github.com/CrystalGraphics/CrystalGraphics):
  shaped by HarfBuzz, drawn as MSDF glyphs that stay sharp at any size, generated off-thread, with system font fallback.
- **Themes** — a theme and an editor colour scheme, chosen independently, built from one token vocabulary.

### Widgets

- **Controls** — buttons, checkboxes, switches, sliders, text and search fields, dropdowns and a colour picker.
- **Structure** — tabs, split views, scrollers, dialogs, menus, popovers and tooltips.
- **Collections** — lists, tables and trees that stream large data from a server rather than holding it.
- **Graphs and canvases** — a node graph, a canvas, and drag and drop.

### Server-driven UI

- **State, not packets** — an application shows the server's object through a replica; the engine compares the model
  once a tick and sends only the fields that changed, to whoever has it open.
- **Edits and requests** — a control bound to a field edits it within the server's rules; a command or a call asks the
  server, which decides and may refuse.
- **A UI from the server's files** — a client without your mod opens it from `.cgui` documents the server serves.
- **Server-safe** — a dedicated server opens UI with no GL context and no fonts, and never takes the client's word for
  what it is allowed to do.

### Editor and workbench

- **A text editor** ported from VS Code: cursors, folding, find and replace, completion, diagnostics and diffs.
- **Languages** — in the optional language jar: Java through ECJ (errors, completion, quick fixes and Run),
  JavaScript through Rhino, and tree-sitter grammars for colouring.
- **A workbench** — docking tool windows, a project tree, Problems and an extension API for panels, file types and
  commands.
- **A desktop** — windows that stack, drag, resize and minimise with animation, a taskbar with live previews, and
  Mod+Tab.

### Platform and tooling

- **Every loader** — Forge 1.7.10–26.3, NeoForge 1.20.2–26.3 and Fabric 1.14.4–26.3, from one jar.
- **Frame Profiler** — CPU zones, GPU time and per-frame captures in game, exported to Perfetto.
- **The GL debug harness** — any UI in a window in seconds, with no Minecraft.

## Getting started

Add the repository to your `settings.gradle.kts` and the plugin to your mod's `build.gradle.kts`:

```kotlin
// settings.gradle.kts
pluginManagement {
    repositories {
        maven("https://dl.cloudsmith.io/public/crystalgraphics/crystalgraphics/maven/")
        gradlePluginPortal()
    }
}

// build.gradle.kts
plugins {
    id("com.crystalgui") version "0.0.1"
}
crystalgui {
    minecraft("1.20.1", "forge")   // or ("1.21.1", "neoforge"), ("1.20.1", "fabric")
}
```

Players install CrystalGUI and Crystal Graphics as mods of their own, and yours depends on them. Other toolchains, one
jar for several loaders and building against a checkout are all in [Setup](docs/CGUI_SETUP.md).

## At a glance

A furnace's control panel: a power switch, a burn bar and a purge button. `Furnace` is your own furnace object; the
server owns it, and the panel is a view of it on each player's client.

```java
public final class Furnace {
    public boolean running;
    public float burn;                          // 0..1, the server's to change
    public static final CgObjectCodec<Furnace> CODEC = CgCodecs.fieldsOf(Furnace.class).readOnly("burn").build();

    void purge() { burn = 0f; }
}

public final class FurnaceApp {
    public static final CgNetCommand<Void> PURGE = CgNetCommand.of("purge");
    public static final CgNetType<Furnace> TYPE = CgNetType.define("mymod:furnace", Furnace.CODEC).commands(PURGE).build();
    public static final StateKey<Furnace> STATE = StateKey.of(TYPE);

    public static final ApplicationKind KIND = ApplicationKind.define("mymod:furnace").title("Furnace")
            .state(STATE).content(FurnaceApp::view).build();

    static {
        // The server: what a player may ask of the furnace. It decides.
        TYPE.onCommand(PURGE, (furnace, player, none) -> furnace.purge());
    }

    // The client: a view over its replica of the server's furnace.
    private static UIElement view(AppContext app) {
        Replica<Furnace> furnace = app.state(STATE);

        Switch power = new Switch();
        power.setId("power");
        // Edited where it is shown: the switch sets the server's field, and follows it.
        power.bindBidirectional(Switch.CHECKED, furnace.edited(f -> f.running, (f, on) -> f.running = on));

        ProgressBar burn = new ProgressBar();
        burn.setId("burn");
        burn.bind(ProgressBar.FRACTION, furnace.value(f -> f.burn));     // read only: the server's value

        Button purge = new Button("Purge");
        purge.onPressed.connect(() -> furnace.send(PURGE, null));        // asks; the server acts

        UIElement panel = new UIElement();
        panel.addClass("furnace");
        panel.append(new UIText("Furnace"), power, burn, purge);
        return panel;
    }
}
```

Open it from the server, when a player right-clicks the furnace:

```java
FurnaceApp.KIND.open(player).on(FurnaceApp.STATE, furnace).show();
```

And style it with CSS:

```css
/* Over the shipped Ore theme (crystalgui:ore), which draws the switch and buttons as Minecraft sprites. */
.furnace {
    background: asset("crystalgui:ore", "panel"); /* a sprite from a theme's sheet */
    padding: 8px;
    gap: 6px;
}
.furnace text { color: #3F3F3F; }                 /* Minecraft's GUI label grey */

/* The burn bar: Ore's sunken track, filled in Minecraft's flame colours. */
#burn {
    height: 7px;
    border-radius: 0;
    background: asset("crystalgui:ore", "slider-track");
}
#burn::part(fill) {
    border-radius: 0;
    background: linear-gradient(to bottom, #FFE15A 14%, #FF9A1F 14%, #FF9A1F 86%, #C8360E 86%);   /* hard bands */
}
```

**Every player looking at the furnace stays in sync, automatically.** Say three players have the panel open and one
flips the power switch. The edit reaches the server, which sets the furnace's own field; at the tick's end the engine
sees `running` changed and sends it to all three, so the switch flips on every screen at once. Your code never tracks
who has the panel open or sends anything to anyone: the furnace is the single source of truth, and every open panel is
a live view of it.

Pages, opening from the client, item slots, a UI from files, scripts and testing are in
[Building UIs](docs/CGUI_BUILDING_UIS.md).

<p align="center">
  <img src="docs/furnace/furnace-panel.png" alt="The furnace panel in Minecraft's style: a power switch, a burn bar, and Purge and History buttons" width="450">
  <br>
  <sub>A furnace panel like the one above, built in the UI Builder on the shipped Ore theme with Minecraft's font: <a href="docs/furnace/furnace.cgui"><code>furnace.cgui</code></a> and <a href="docs/furnace/furnace.css"><code>furnace.css</code></a></sub>
</p>

## Documentation

[Setup](docs/CGUI_SETUP.md) · [Building UIs](docs/CGUI_BUILDING_UIS.md) · [Widgets](docs/CGUI_WIDGETS.md) ·
[Styling and painting](docs/CGUI_STYLE_RENDER_PIPELINE.md) · [Theming](docs/CGUI_THEMING.md) ·
[Workbench extensions](docs/CGUI_WORKBENCH_EXTENSIONS.md) · [Server and serialization](docs/CGUI_SERVER_AND_SERIALIZATION.md) ·
[Building](docs/CGUI_BUILD.md)

Want to contribute? Clone with `git clone --recursive` (Crystal Graphics, Taffy and the harness are submodules), run
`./gradlew :gl-debug-harness:runHarness --args="--mode=cgui-gallery"` to see every widget, and read
[`AGENTS.md`](AGENTS.md), the map of the codebase and its rules.

## License

CrystalGUI is free and open source, every line of it. You're free to use it in your own mods and applications,
commercial or not, to modify it, and to redistribute it; modpacks can include it as they like.

It is licensed under the [LGPL-3.0-or-later](COPYING.LESSER), building on the [GPL-3.0](COPYING). Projects that use
CrystalGUI can carry any license of their own; changes to CrystalGUI itself are shared under the same license. The
libraries it bundles are listed in [`THIRD-PARTY.md`](THIRD-PARTY.md).

---

<div align="center">

[![OSS hosting by Cloudsmith](https://img.shields.io/badge/OSS%20hosting%20by-cloudsmith-blue?logo=cloudsmith&style=flat-square)](https://cloudsmith.com)

Maven artifacts are hosted for free by [Cloudsmith](https://cloudsmith.com).

</div>
