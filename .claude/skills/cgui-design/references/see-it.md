# Draw your design in the real engine

The docs' picture studio draws any CSS on real CrystalGUI elements. A design gets a shot list of its own, away from the
docs' pictures. **Neither folder goes into Git**, so nothing here can break the docs.

```text
build/design/<name>/
    brief.md       your brief and plan. The studio needs it to be there
    design.css     the whole stylesheet
    *.webp         the pictures, once they're taken
tools/studio/pages/design/<name>/
    pictures.toml  what to draw
```

## 1. Say what to draw

Put the elements in once, then change the window, theme or contents. This is a whole, working `pictures.toml`:

```toml
page = "build/design/potion-stall/brief.md"
images = "build/design/potion-stall"
examples = []

[defaults]
css_file = "build/design/potion-stall/design.css"
crop = "window"
cursor = false

[[picture]]
name = "themes"
window = [40, 40, 620, 320]         # left, top, width, height, in CSS pixels
stage = { class = "stall", children = [
    { kind = "text", class = "title", text = "Potion stall" },
    { class = "offers", children = [
        { class = "offer", children = [{ kind = "text", text = "Healing" }, { kind = "button", text = "Buy" }] },
        { class = "offer", children = [{ kind = "text", text = "Extended Fire Resistance" }, { kind = "button", text = "Buy", attrs = { enabled = false } }] },
    ] },
] }
panel = [
    { label = "Crystal Dark", theme = "crystalgui:crystal-dark" },
    { label = "Crystal Light", theme = "crystalgui:crystal-light" },
]

[[picture]]
name = "narrow"
like = "themes"                     # the same elements and settings, but not its panels
window = [40, 40, 320, 420]

[[picture]]
name = "over-the-world"             # for a HUD or a game screen: what's behind it
like = "themes"
crop = ".stall"                     # without the window's title bar
rules = '.stall { background: image("studio:textures/bridge.png") center / cover; }'

[[picture]]
name = "pointed-at"
like = "themes"
cursor = true
do = [["point", ".offer button"]]
```

- **`kind` is the element's CSS type**, and `element` if you leave it out. `state` sets what a widget holds, such as
  `{ checked = true }`, `{ fraction = 0.6 }` or `{ text = "Rex" }`.
- **A panel can have its own `stage`**, which is how to draw empty, full and broken side by side.
- **`rules` adds to your stylesheet. `css` would replace it.**
- **Behind it:** `bridge`, `cottage`, `fountain`, `moon-gate` and `rotunda` are pictures of gardens in daylight. For a cave, use
  `background: #0b0b0e`, and for snow, `#f4f8fb`. A HUD has to work on all three.
- **Movement:** `clip = { seconds = 3, fps = 30, start = [...], later = [...] }`. The studio's README has the rest of the keys.
- **Real items and mobs need Minecraft**, which is slower to open. The studio does that by itself when it sees
  `{ kind = "itemview", state = { items = "minecraft:diamond_sword" } }`. Leave them out until the layout is right.

## 2. Take them, all at once

```bash
python -X utf8 tools/studio/studio.py take design/<name>
```

The first take opens a game, which needs about a minute and a half. It stays open, so the next takes of the same design are
quick, and it closes itself later. **Change the CSS and take again. Never loop it, and never take one picture at a time.**

If it fails, it says which picture and why. *Reaches past its window's content* is often a real bug in the design: something
doesn't fit.

## 3. Look

Open each `.webp` in `build/design/<name>/` with Read. Don't judge from the contact sheet, which is too small to show a cut-off
letter. Then go back to step 5 of the skill.

**What this can't show you:** how it feels to use, sound, a real server's delay, and your app's own Java. Say so when you
report. If the UI is already an app, the user can open it in `cgui-desktop`.

## 4. Tidy up

When the user has chosen, move the CSS to where it belongs, `assets/<modid>/ui/styles/`, and delete **your own** folder in
`tools/studio/pages/design/`: while it's there, `studio.py check` counts it as a page.
