# The picture studio

The studio takes the pictures in the docs. It opens one real game, shows whatever a **shot list** asks for, checks each
shot and saves the finished pictures beside their page. One game takes every picture on a page, because changing a
stylesheet doesn't need a restart.

## Every page has its own folder

**Everything that makes and tests a page's pictures is in its own folder, `pages/<page>/`.** It's saved in Git, so you can
always take the same pictures again, or go back to an older version:

```text
pages/css/styling/frosted-glass/
    pictures.toml         what each picture shows, and how it's taken
    pictures.lock.json    what each saved picture was made from
    proof.py              what the page says, tested in the game
```

| Page | Its folder |
|---|---|
| CSS, the home page | [`pages/css/README/`](pages/css/README/) |
| Introduction to CSS, the first of nine pages | [`pages/css/introduction/01-introduction-to-css/`](pages/css/introduction/01-introduction-to-css/) |
| Put the quest panel on the screen | [`pages/css/introduction/02-put-the-quest-panel-on-the-screen/`](pages/css/introduction/02-put-the-quest-panel-on-the-screen/) |
| Write your first rules | [`pages/css/introduction/03-write-your-first-rules/`](pages/css/introduction/03-write-your-first-rules/) |
| Choose colours and sizes | [`pages/css/introduction/04-choose-colours-and-sizes/`](pages/css/introduction/04-choose-colours-and-sizes/) |
| Make room around elements | [`pages/css/introduction/05-make-room-around-elements/`](pages/css/introduction/05-make-room-around-elements/) |
| Arrange elements in rows and columns | [`pages/css/introduction/06-arrange-elements-in-rows-and-columns/`](pages/css/introduction/06-arrange-elements-in-rows-and-columns/) |
| Make your rules work together | [`pages/css/introduction/07-make-your-rules-work-together/`](pages/css/introduction/07-make-your-rules-work-together/) |
| Bring the quest panel to life | [`pages/css/introduction/08-bring-the-quest-panel-to-life/`](pages/css/introduction/08-bring-the-quest-panel-to-life/) |
| Finish the quest panel, then make it yours | [`pages/css/introduction/09-finish-the-quest-panel/`](pages/css/introduction/09-finish-the-quest-panel/) |
| Make frosted glass | [`pages/css/styling/frosted-glass/`](pages/css/styling/frosted-glass/) |
| Borders, corners and outlines | [`pages/css/reference/borders-corners-and-outlines/`](pages/css/reference/borders-corners-and-outlines/) |
| Backgrounds and images | [`pages/css/reference/backgrounds-and-images/`](pages/css/reference/backgrounds-and-images/) |
| Overlays, masks and clipping | [`pages/css/reference/overlays-masks-and-clipping/`](pages/css/reference/overlays-masks-and-clipping/) |
| Filters and effects | [`pages/css/reference/filters-and-effects/`](pages/css/reference/filters-and-effects/) |
| Transforms | [`pages/css/reference/motion/transforms/`](pages/css/reference/motion/transforms/) |
| Transitions | [`pages/css/reference/motion/transitions/`](pages/css/reference/motion/transitions/) |
| Tooltips | [`pages/css/reference/motion/tooltips/`](pages/css/reference/motion/tooltips/) |
| Blend modes | [`pages/css/reference/images/blend-modes/`](pages/css/reference/images/blend-modes/) |
| CrystalGUI's icons | [`pages/css/reference/images/icons/`](pages/css/reference/images/icons/) |
| Gradients | [`pages/css/reference/images/gradients/`](pages/css/reference/images/gradients/) |
| Text gradients | [`pages/css/reference/text/gradients/`](pages/css/reference/text/gradients/) |
| Vertical text | [`pages/css/reference/text/vertical-text/`](pages/css/reference/text/vertical-text/) |

Add each new page to this table. `studio.py list` shows every page that has a folder.

**Each picture belongs to one page, but other pages can show it.** For example, a lesson's first *before* picture is the
last lesson's result. The Introduction has a folder of pictures for each page.

**Each run is for one page, in a game with only that page's examples.** Another page's examples would change its pictures.
For example, their apps would be in its launcher. If the studio is already open for another page, the run stops, and
leaves that game alone. Each page has its own contact sheet too, `build/studio/<harness or minecraft>/sheets/<page>.png`.

## Run it

**Give `take` every page you need in one command. Never loop it or call it once per page:** that restarts the game each
time. One take gets through thousands of shots in 20 minutes or less.

**The studio refuses a second take that would restart the game you've just opened.** It prints the one command to run instead.
If the first pages are finished and this really is new work, say why with `--again "..."`. Another session's take still waits
its turn, and a game whose code has changed opens again as before. Pages with no example mods share an open game, so those never
restart it.

```bash
python tools/studio/studio.py take css/styling/frosted-glass     # every picture on that page
python tools/studio/studio.py take css/styling/frosted-glass --only blur   # only some of them, from one page or several
python tools/studio/studio.py take css/core                      # every page in a folder, in one game
python tools/studio/studio.py check                              # what's missing, out of date or damaged; opens no game
python tools/studio/studio.py prove css/styling/frosted-glass    # checks what a page says, in the game
python tools/studio/studio.py preview css/styling/frosted-glass  # the page as a reader sees it; opens no game
python tools/studio/studio.py scene rotunda                      # takes a scene's own pictures again
python tools/studio/studio.py stop                               # closes one that was left open
```

It needs Python 3.11 or newer with Pillow and NumPy, and Windows for now. `preview` also needs markdown-it-py, and Edge,
Chrome or Chromium. It runs Forge 1.20.1.

- **The harness and Minecraft can be open at once.** Each has its own folder (`build/studio/harness`, `build/studio/minecraft`), lock and idle timer, and a take goes to the one its pictures need, so a harness take never closes Minecraft and the other way round. A page open for another page, or changed code, still restarts only that backend's game. `stop` closes both; `--close` closes only the ones that take used.
- **A game is a server for takes.** The first `take` opens it, and every take after that sends its job to it, so no take
  pays for a start. The harness closes itself after 30 minutes without a job, and Minecraft after 30 as well, though it holds far
  more memory. `--close` closes it after a take. Scripts can run `take` at the same time: each waits its turn to send its
  job, and the game plays them in the order they came. A take for another page waits until the jobs already sent are
  done, then opens the game again for its page. While the game waits, it looks frozen, because the studio holds the scene
  still.
- **Minecraft takes its shots on the main menu**, with no world to come to rest, after the loading screen. A job loads
  a world, in the game that is already open and with no restart, only if a picture needs one: it shows an `entityview`
  (the local player has to exist), runs a game command, sits on a scene built from blocks (`studio.py scene`), or says
  `world = true`, on the picture or in the page's defaults. `STUDIO_WORLD=1` forces it. Once a game is in a world it
  stays there, so what is behind a window is the world, not the menu's background. In a world the player is in
  creative mode for a picture with an `entityview`, because a spectator is drawn as a floating head.
- **A clip's frames are cheap**: the clock steps once, the screen is copied, and the clock goes on without waiting for
  the pixels. Only the first frame is held to two reads that match, so what is loading has loaded; the rest trust the
  stepped clock, and a picture with `moving = true` has no still frame to wait for at all.
  A frame that doesn't come in 6 seconds fails its shot, and the rest of that picture's shots are not taken. Measured on
  the harness, with every frame held to two reads, none of 402 reads changed. `STUDIO_EVERY_FRAME=1` brings the old check
  back, with the count of reads that changed logged beside each shot, to see it again.
  A clip costs frames, so give one the length of its loop: `clip.seconds` of a walking player is 1.2 (its cycle is
  1.18 s), not 3.36.
- **A take that dies leaves nothing waiting.** Its job counts only while the script that sent it runs, so the next take goes on
  without it (`test_busy.py`).
- **A game left open is never stale.** Before each `take`, `keepopen.py` compares everything the game was made from with
  what it was made from at the start. A changed Java file, engine file, example or build script opens a new game. A changed
  file in `assets/`, such as a shader or a material, is copied over and read again, and the shots wait until what it
  reaches is built. So is a changed engine `.shader`, `.compute`, `.glsl` or material (under an engine's
  `src/main/resources/assets/`): the new file is put where the game reads the studio's own, ahead of the engine's, and the
  game is told which one changed, by id, so nothing restarts. A `.primitive` is code: the reloader doesn't track it, and
  an open game keeps showing the old one. Every other engine resource is code too. `test_keepopen.py` checks all three.
- **Every take prints where its time went**, and saves it in `build/studio/timeline.txt`: Gradle, loading, each shot (its
  frames, pixel reads and PNG writing), the pictures made afterwards, and the close. The harness skips the engine's own Goku
  kit and the effects' rehearsal (`crystalgraphics.assets.skip`, `crystalgraphics.vfx.rehearse`), which no picture shows.
- **Several pages, or a folder of them, share one game**, so there's no restart between pages. Every example mod is
  `wolfquest`, so they can't load together. Instead, the game runs a copy of each page's mods, in `build/studio/<backend>/mods/`,
  renamed for that page: `wolfquest_core08`, in `com.example.wolfquest_core08`, with its assets and ids, such as
  `wolfquest_core08:quest`, renamed too. The page's shots are renamed the same way, so its pictures don't change. A page
  whose mod is the starter gets its own copy too, because a shot's sheets are saved files that later shots still see. A
  page that changes a stylesheet other pages use, such as `crystalgui:ore`, ends its game, and the next page starts
  another. So does a page in another scene.
- **If you left it open and then changed any Java, run `stop` first**, so the next `take` builds it. Changing CSS or a
  shot list doesn't need that.
- **Other games and Gradle builds can keep running.** The harness and Forge games read their own copy of what the
  build wrote, and builds take turns at what they share, so neither breaks the other.
- **You can use other windows while it works.** Its game ignores your mouse and the movement keys. While the desktop's
  open, it ignores every other key too, including the Alt in Alt-Tab, which would close or open the desktop. If the
  desktop closes anyway, that shot fails, and the next one opens it again.
- **Look at every picture before it goes on a page.** `take` puts them all on the page's contact sheet. The checks
  can't tell whether a picture explains its page well.

## Shots are taken in batches

A game takes as many shots at once as fit on its screen: each is a **card**, with a window and an application of its
own, on one clock. `planner.py` groups and packs them. The harness draws into a target larger than any window
(4096x4096; `STUDIO_AREA=2560x1440` for another), and Minecraft into its window.

- **Cards that point, click or hover share a batch**: each has its own pointer, sent into its application.
- **One card a batch has the real pointer or the keyboard**: it types, presses keys, or points at its window's frame or
  the desktop. One that types or presses keys never shares with one that presses or clicks, which would take its focus.
- **A shot is a batch of its own** if it is a game screen or a picture of the desktop, uses `wait`, `command` or
  `theme`, changes a theme file or a stylesheet other apps read, expects a warning, or says `solo = true`.
- **A batch with a failure or a warning is taken again one card at a time**, which says which shot it was.
- **A stylesheet every card of a batch wants the same** is saved before they open. One that differs between cards is
  put into each card's document once it is open, so for a moment it shows the mod's own sheet.
- `STUDIO_MOST=1` takes everything alone; use it to see whether a difference comes from sharing the screen.
- `STUDIO_DRY=<folder>` takes and checks everything but saves nothing: the pictures that would change go to that folder.

A card that has moved can differ from the same shot taken alone. One step in a gradient is let through. Where more
follows the position (glass grain, pixel-art scaling, a picture's effect edges), the shot is named in `alone.txt` with
why, and is taken alone.

**Behind every window is a picture of the scene**, `scenes/<name>.png` (`flat.png` for the default grass and sky), laid
so a card has behind it what its shot's window has. `studio.py scene <name>` takes it again; do that after changing a
scene. No scene needs a world or Minecraft any more: only an entity, a command or `world = true` does, and a game screen,
which is drawn over the game itself.

## Where a shot is taken

**Shot by shot, and Minecraft only where it has to be.** A shot that says it needs the game (a game widget in its stage
or CSS, a command, a game screen, `world = true`, or `app = ""` with steps on the `desktop` itself, such as Start) goes to Minecraft. Every other shot is tried on the harness, which is
far quicker. On a page whose mods use game widgets, a card that turns out to have an item, entity, block or fluid
inside its crop (or fails) is taken again in Minecraft. So a close-up of a checkbox on a page with item rewards stays on
the harness, and a picture's panels can come from both. `STUDIO_GAME=minecraft` takes everything in Minecraft.

## Don't waste runs

Every run starts a game, which takes about a minute, and so does every page switch or Java change. Taking css/core's
pictures once took 70 minutes, mostly in failed takes and retakes. Each mistake below cost runs:

- **Read the page's whole picture list against this README before the first run.** core/07 to core/10 found each
  missing feature by failing a take, then fixing it and running again: a theme for each shot, parts, shadow trees,
  theme files, scoped stylesheets and expected warnings. Add everything a page needs first, then take it once.
- **Fix a failure's cause, not its picture.** "reaches past its window's content" and badges covering small elements
  came back on page after page. The causes were the stage's first size and where a badge goes. Fixing each once
  covered every page.
- **Never retake to make `check` quiet.** A change to how badges are drawn marked every picture out of date, and 26
  pages were retaken for nothing. A lock now depends only on the code that draws its kind of picture (`DRAWS` in
  `studio.py`). If a change still marks pictures it can't alter, fix that rule instead. If no rule can tell, such as
  the labels' font file renamed with the same letters, measure that nothing visible changed, then run
  `relock --why "<the measurement>"`. It only moves pictures whose file is the one they were made as. Never use it for
  a change a reader could see.
- **Before retaking, name the pictures your change can alter**, and take only those, with `--only`.
- **Group what needs a game restart.** Change all of a page's Java first, then run `stop` once.
- **Take a whole series in one run**, such as `take css/core`, rather than a page at a time. Each page's mods get
  their own names in that game, so pages whose mods clash can still share it.

## Make a page's opening cards big enough

**On a reference page, each card in a picture above the first `##` heading is shown at least `340` by `160`.** That's the
size of the cards at the top of `values/colours.md`. `check` fails when one is smaller, and says how big it is.

- **The size is what the reader sees,** so both the card and the page's `width="…"` decide it. A page's column shows a
  picture `880` wide at most.
- **Two columns usually fit.** Three can't: three cards `340` wide don't fit in `880`.
- **`narrow = true`** on a picture leaves it out of this check, for a comparison the user wants three across at the top,
  such as border-images' square, round and pill rows.
- **A picture needs about 1.5 of its own pixels for each pixel the page shows.** The studio takes a picture at scale `2`, so
  a card shown wider than `1.5` times its CSS width (`440` or more for a `220`-wide card) is shown at about one of its own
  pixels for each screen pixel, and its letters' edges look stair-stepped on a high-resolution screen or when zoomed.
  Add `scale = 3` to that picture, as `text/gradients`' overview and `images/gradients`' two-by-two montages have.
- **Give a card the shape of the file it draws.** A square file in a wide card is squashed.

## Add a page's pictures

Make `pages/<page>/pictures.toml`. Each `[[picture]]` becomes `<name>.webp` in the `images` folder:

```toml
page = "docs/css/styling/frosted-glass.md"
images = "docs/images/css/styling/frosted-glass"   # beside examples/, in the same folders as the page
examples = []                   # the mods it shows, by their path under examples/, such as "css/core/starter"

[[picture]]
name = "rounded-panel"
stage = { class = "card", children = [{ kind = "text", text = "Hello" }] }
css = ".card { padding: 20px; border-radius: 12px; background: #2b2118; }"
crop = ".card"
around = 12
```

On the page, give each picture alt text, and say once how to remake them all:

```markdown
<!-- remake: python tools/studio/studio.py take css/styling/frosted-glass -->

![A dark brown panel with rounded corners and the word Hello](../../../images/css/styling/frosted-glass/rounded-panel.webp)
```

## What a picture can show

| Key | What it does |
|---|---|
| `app = "wolfquest:quest"` | opens a real app, from one of the page's `examples`. `app = ""` is the desktop with nothing open, or no app behind a `stage`, which still opens in `window` |
| `sheet = "wolfquest:quest"` | the app's stylesheet, which the picture's CSS replaces while the shot is taken. The example's own files never change |
| `stage = { … }` | the elements for a picture with no app: each one's `kind` (its CSS type, or `element`), `class`, `id`, `style` (its own properties, such as `{ width = "112px" }`, to frame it), `text`, `state`, `attrs` (such as `{ enabled = false }`) and `children`. It can also be the path of a UI document |
| `{ svg = "<svg …>…</svg>" }`, as a stage element | the `svg` that markup describes, as `SvgElement.parse(...)` makes it in Java. Its own `class` and `id` name it, and its shapes can be styled and pointed at like any element. To point at one shape, use a spot in the `svg`: `["point", ".ring", 40, 60]` |
| `stage = false` | no stage, for a picture that opens an `app` on a page whose `[defaults]` have a stage |
| `class = "studio-shadow"`, on a stage element | puts that element's `children` in its shadow tree, not its light tree, so ordinary rules can't reach them and `::part()` can. Give a child `attrs = { part = "title" }` to name it |
| `css = "…"` | the whole stylesheet, for an app or a stage. A stage can use the pictures in `assets/`, such as `image("studio:textures/rotunda.png")`, a smaller copy of part of the `rotunda` scene. `assets/mymod/` has the pictures, icons and sheet that the reference pages' examples name |
| `setup = "card"` | adds that rule from the list's `[setups]`. It's the same in every panel, and readers need it, so **the page has to show it exactly** |
| `section = "Put glass on a panel"` | in a task page, its whole example's stylesheet with that section's CSS put in. `""` is only the whole example |
| `presents = "screen"` | opens the app as a game screen, like Minecraft's inventory. There's no window, so use `crop = "screen"` or a part of the screen. Elements inside it can't be pointed at or measured |
| `step = 8` | in a lesson, the whole stylesheet as it is after step 8, read from the page. `0` is before step 1 |
| `css_file = "examples/…/quest.css"` | a whole stylesheet from the repository, such as another lesson's. For an app with several, give a list, and they're joined in that order |
| `change = [["0.2s", "2s"]]` | changes that text in the picture's stylesheet, such as a value the page asks readers to try. Each one has to be there exactly once. A panel can have its own, such as two orders of the same rules |
| `answer = true` | in a lesson, the finished stylesheet with the rules in *Try it yourself*'s answer. If it has more than one, use part of the right one's `<summary>`, such as `answer = "Frozen"` |
| `window = [120, 80, 480, 360]` | the window's left, top, width and height, in CSS pixels |
| `crop = ".card"` | what's in the picture: an element, `"window"` or `"screen"`. `around` adds that many CSS pixels on every side. `crop = [270, 80, 820, 770]` is a part of the screen: left, top, width and height, like `window` |
| `crop = "slider::part(thumb)"` | a part, found by its host's selector, then its part name. It works anywhere an element's name does, such as a map's labels |
| `scale = 1` | the desktop's scale. It's 2 unless the shot needs another, such as 1 for a small picture in a table, or less than 2 to fit more of the desktop in |
| `before_deleting = true` | with `step`, the stylesheet before the rules that step deletes at its end, such as a test rule the step adds and then removes |
| `theme = "crystalgui:crystal-light"` | the theme the shot's app is in, or a stage's. Without it, the app is in its kind's theme, so a shot never keeps the last one's. It can be a panel's, to show the same thing in two themes |
| `expects = "uses '--quest-done', which nothing sets"` | a warning the page quotes or describes, which the game's log has to have while the shot is taken. Any other warning still fails it |
| `allows = "reaches past its window's content"` | a warning the page quotes or describes that the game says only once for each element and size, or once for each value, so an earlier shot may already have said it: it's let through, but not required |
| `also = { "wolfquest:tip" = { file = "examples/…/tip.css", change = [["a", "b"]] } }` | another stylesheet for the shot, from a `file` or its own `css`, such as one a class brings with it. A panel can have its own |
| `also = { "theme/wolfquest:wolf-den" = { … } }` | a theme file instead of a stylesheet, such as a step's version of it. The id after `theme/` is the theme's. Put the finished themes in `[defaults]`, so every shot puts them back |
| `class = "studio-scoped"`, on a stage element | gives that element's shadow root the sheet `studio:scoped`, as Java gives a widget a scoped stylesheet. Fill it with `also = { "studio:scoped" = { css = "…" } }` |
| `drawings = { ".drawing" = "step-2.svg" }` | gives an app's `SvgElement` another drawing before anything else happens, as saving its file does. The file is beside the shot list. A panel can have its own |
| `do = [["point", "#accept"]]` | what happens before the picture is taken. `["theme", ".panel", "mymod:winter-den"]` gives an element a theme, as `setTheme(...)` does in Java |
| `settle = 5` | how many seconds of animation to skip to the end of. It's 3 unless the shot needs longer. |
| `moment = 1.0` | a still picture, exactly that many seconds after `start`, such as partway through a transition: `start = [["point", "#accept"]]` |
| `moments = [[0, "straight away"], [1, "after 1 second"]]` | several stills from one movement, side by side, each with its label: the clock moves the same way for all of them, from `start` |
| `edges = ".title"` | draws that element's edges as a thin dashed line in every panel, so readers can see where it ends, such as a `UIText` that's narrower than its card |
| `fade = 0.6` | the clip's last 0.6 seconds go to black and then up into its first frame, for one that ends somewhere it can't loop back from |
| `lossy = 85` | saves a clip at that WebP quality, from 0 to 100, instead of the default 95 |
| `quality = 75` | saves an AVIF clip at that quality, from 0 to 100, instead of the default 60 |
| `lossless = true` | saves a clip as a WebP with every pixel exactly the game's, for one where that matters. Lossless clips are three times the size or more |
| `webp = "it shows single pixels"` | keeps a picture as a WebP, and says why. One with `zoom` is a WebP anyway |
| `cursor = false` | leaves out the mouse cursor. It's normally drawn wherever the pointer is, as the arrow or hand that CrystalGUI shows there |
| `zoom = 3` | shows each pixel as a square 3 pixels wide and tall, for a detail that's too small to see |
| `moving = true` | the shot never stops moving, so it's taken without checking that it has |
| `opening = true` | a clip that starts as its app opens: time stands still while the studio opens it, so what an element does as it appears, such as an `@starting-style` fade, plays in the clip. It's a batch of its own |
| `of = "margin"` | takes the same shot as another picture, to label it. It can have its own `crop` and `around` |
| `like = "transform"` | copies an earlier picture's settings, except its name and panels |
| `may_match = true` | it's meant to look exactly the same as another picture. Otherwise, that's an error |
| `identical = true` | its panels are meant to look exactly the same, such as values of a property that does nothing to a picture. The take then fails if two differ (every frame of a clip), and says which and where; otherwise two that match is an error. It is part of the picture's lock |

`[defaults]` holds keys that every picture shares.

**A text box's caret doesn't blink in a shot**, so it's always there, and the shot can hold still. Click a text box to
show its caret where you clicked, or drag across its words (`press`, `point`, `release`, each at a spot) to select them.

**What's behind the windows** is a scene from `scenes.toml`. Name it once, at the top of the list, such as
`scene = "rotunda"`. The default is flat grass. **The others are detailed gardens, for pictures that need something
behind the window, such as glass:** [`scenes/README.md`](scenes/README.md) has a picture of each. Their names are
`cottage`, `fountain`, `bridge`, `moon-gate` and `rotunda`.

A stage covers the whole window, so it can't have a scene behind it. Use the scene's small copy as a background instead,
such as `image("studio:textures/bridge.png")`. It's 360×252, for a stage element that's 180×126 CSS pixels.

**Names:** `#accept` or `.card` is in the app's window, and includes the parts inside widgets. `desktop .taskbar-entry` is
on the desktop. `desktop .launcher-app @ Wolf quest` is the one that shows that text. `window` is the app's whole window.
The launcher lists the page's own app and Crystal Editor. CrystalGUI's other apps come and go, so they aren't in it.

**Actions:** `point`, `click`, `press` and `release` (so a button can be held down), `away`, `scroll` (with how far),
`type`, `key`, `keydown` and `keyup` (so a key can be held down), `wait` (in seconds), `until` (an element appears) and
`emojibutton` (a text box shows its emoji button), `svgtime` (`["svgtime", ".loader", 0]` puts an `svg`'s animation clock at that many seconds, as `setCurrentTime(0)` does in Java, so a clip starts where its loop does), `transition` (toggles a class inside a view transition), `command` (a Minecraft command, without the slash). `point`, `click` and `press` use the element's centre, or an exact
spot: `["click", "window", 20, 300]` is 20 CSS pixels from the window's left edge, and 300 from its top.
Clips can also `glide`, which is explained below.
After a shot presses, clicks or types anything, the next one lets go of it all and opens the app again, so it never
starts with another shot's focus.
After a command, the scene's view, time and weather still have to be right. Undo anything else it changes, because the
next shots use the same world until the game restarts.

**The cursor in a picture** is the one CrystalGUI chose: a `url()` picture or a keyword's own shape
(`engine_cursor.py`). The arrow and the pointing hand are drawn by `cursor.py`, as the computer draws those itself.
`cursor_size = 1.6` on a picture makes the engine's cursor bigger.

## Comparisons, diagrams and clips

**A comparison** shows the same element with different CSS. Each panel's label is its exact CSS, and the panels arrange
themselves to fit the page:

```toml
[[picture]]
name = "border-radius"
stage = { class = "card" }
css = ".card { width: 120px; height: 80px; background: #c9a15a; }"
on = ".card"                    # the element each panel's CSS is for
panel = [{ css = "border-radius: 0;" }, { css = "border-radius: 12px;" }, { css = "border-radius: 40px;" }]
crop = ".card"
around = 12
```

A panel can change any key instead of the CSS, such as `do` or `section`. Then it needs a `label`. `first = "…"` is CSS
from another stylesheet listed before the picture's own, such as a shared one, so its rules lose any tie. `rules = "…"`
is whole rules of the panel's own, at-rules too, such as `@layer kit { * { … } }`, added after the picture's CSS so they
win its ties. They're the panel's label, exactly, unless it has a `label`. A picture can have `rules` too, for all its panels.

**A label that's longer than its card** widens every card's column, which shows the whole picture smaller.
`wrap = true` breaks it over lines as wide as the card instead, one declaration to a line where that's enough.

**A grid of whole windows** is shown much smaller than it was taken, so give it `columns = 2`, crop each panel to what it
compares, such as `crop = ".board"`, and make its labels bigger with `label_size = 30`, in CSS pixels (13 unless you change
it). A panel can also name its own `on`, to compare the same CSS on different selectors; its label is then that selector. For CSS that's too long
for a label, use `quoted = "*Frosted* has"`. When panels differ in both their selector and their CSS, `label_rule = true`
labels each with its whole rule, such as `button { padding: 0; }`: that's the first CSS block on the page after a line that starts with that text.
A finished look, such as a neon title, is labelled with its name instead: `look = "neon"` beside its `css`, with the
look's CSS on the page under the picture. `first = ".scene .card { … }"` changes something else for that panel, such as
the card's colour. A panel's `also` doesn't reach a stage, so use `first` there.

**A labelled diagram** outlines elements where they really are. `four_parts` colours an element's margin, border,
padding and contents:

```toml
outline = [{ element = ".card", text = ".card", note = "the panel", at = "top" }]
four_parts = { element = ".card", notes = { padding = "20px" } }
```

With more than about five labels, the lines start to cross. Add `numbered = true` to use numbered badges and a numbered
list instead, with no lines. `badge` is where an element's number goes, across then down, from 0 to 1. It's `[1, 0]`, the
top-right corner, unless you change it. A list that's taller than the picture can be split into columns with
`list_columns = 2`. If a child has the same edges as its container, the child's outline hides the
container's, so use `outset` to draw the container's outline a few CSS pixels further out:

```toml
numbered = true
outline = [
    { element = ".card", text = ".card", note = "the panel", badge = [0, 0] },
    { element = ".words", text = ".words", note = "a container", badge = [1, 0.5], outset = 3 },
]
```

A picture that uses `of` can have its own `crop` and `around`, to zoom in on what it labels.

**A clip** moves the game's clock exactly one frame at a time, so it's the same every time, and every panel of a
comparison shows the same moment. `ENDING` in `clips.py` says whether clips and stills are saved as AVIF or WebP. It's WebP here until the
docs move to CrystalGUI-Docs, where it's AVIF. An AVIF is about a sixth of the size, and takes about twice as long to save;
`STUDIO_DRAFT=1` saves it much faster and a little worse, for a picture you'll take again. A WebP is saved at quality 95, which looks the same in a
browser as lossless and is about a third of the size; `lossy = <quality>` changes that and `lossless = true` keeps every
pixel. How a clip is saved isn't in a picture's lock (`clips.py` is outside it), so changing the default never marks
pictures out of date. Its time on a 1352 x 464 clip of 84 frames is about 8 s (the slowest WebP method takes ten times as
long for a file 2% smaller). `start` is what starts the movement. Don't use `wait` there, because it lets time run:

```toml
clip = { seconds = 1.0, fps = 30, start = [["point", ".card"]] }
```

`later` is what happens partway through, and when, in seconds. Don't use `wait` there either. **Use `glide` so readers can
follow the mouse:** it moves the pointer there frame by frame, and its last number is how many seconds that takes. The
pointer really moves, so the card reacts when the cursor reaches it. This one starts below the card, glides onto it, then
glides back:

```toml
clip = { seconds = 3.0, fps = 30, start = [["point", ".stage", 240, 250]], later = [
    [0.3, ["glide", ".card", 0.5]],
    [1.8, ["glide", ".stage", 240, 250, 0.5]],
] }
```

Both can have an exact spot too, such as `["glide", ".card", 90, 30, 0.5]`. Use one to keep the cursor off any text.

## How a lesson's CSS works

With a `[lesson]` section, the studio builds the stylesheet after each step from the page's own CSS blocks. The shot list
never has a copy of it. Each block has to show the whole of every rule it changes. New rules go at the end, unless
`place` says which rule they go before. `remove` lists the rules that each step deletes. Steps can be `## 1. …` or
`### 1. …`. **If the steps don't add up to the finished stylesheet exactly, or the example's files don't match the page's
finished files, no pictures are taken.**

```toml
[lesson]
start = "/* My styles */"       # the stylesheet before step 1
sheet = "src/main/resources/assets/mymod/ui/styles/mymod.css"
```

**In a series, each lesson starts from the last one's whole mod, and has a whole mod of its own.** There are no finished
files on the page. Instead, `mod` and `after` say where those two mods are:

```toml
[lesson]
mod = "docs/examples/css/introduction/04-choose-colours-and-sizes"
after = "docs/examples/css/introduction/03-write-your-first-rules"    # the first lesson doesn't have this
answers = "docs/examples/css/introduction/try-it-yourself/04-choose-colours-and-sizes"    # if its answer has CSS
sheet = "src/main/resources/assets/wolfquest/ui/styles/quest.css"
```

**No pictures are taken unless all of these match exactly:**

- **The stylesheet** that `after`'s stylesheet and this lesson's steps make, and the one in `mod`.
- **The answer's stylesheet**, in `answers`, and what the page's answer makes. The answer's rules replace rules that are
  already there, and new ones go at the end. `tried` lists any rules that readers also have to add first. With
  `answers_at_end = true`, every answer's rules go at the end, below a comment with its name, and each answer has its own
  folder, such as `cherry-grove` for *Cherry Grove*.
- **The rest of the example's files**, which is what the game runs, and `mod`'s. With `last = true`, the stylesheets have
  to match too. The first lesson's page also has to show all the example's files whole.

**In a lesson that draws an SVG, each step changes an `.svg` file, not a stylesheet.** The page shows only the lines that
change, so the whole drawing after each step is a file beside the shot list, such as `step-2.svg`:

```toml
[lesson]
mod = "docs/examples/svg/introduction/03-simple-shapes"
after = "docs/examples/svg/introduction/02-your-first-circle"
answers = "docs/examples/svg/introduction/try-it-yourself/03-simple-shapes"
sheet = "src/main/resources/assets/wolfquest/ui/styles/drawing.css"         # the stylesheet that shows the drawing
drawing = "src/main/resources/assets/wolfquest/textures/gui/potion.svg"
steps = "tools/studio/pages/svg/introduction/03-simple-shapes"          # the folder with step-1.svg, step-2.svg...
```

`step` and `answer` then show the drawing as it is after that step, or with the answer. No pictures are taken if a line
on the page isn't in its step's file, if a step adds a line the page doesn't show, or if the last drawing isn't `mod`'s.

## How a task page's CSS works

With a `[guide]` section, the CSS comes from the page's whole example and its variations:

```toml
[guide]
whole = "The whole example"         # the heading its files are under
sheet = "src/main/resources/assets/tips/ui/styles/tips.css"
example = "css/styling/frosted-glass/tips"      # docs/examples/css/styling/frosted-glass/tips has exactly those files
variations = ["css/styling/frosted-glass/tipvariations"]      # the mods with the page's other Java
```

A variation's property replaces that property in the rule with the same selector, or goes at the end of that rule. New
rules go at the end of the stylesheet. **If the example's files don't match the page, or a Java block isn't in any of
the mods, no pictures are taken.** So all the Java on the page really compiles.

## How a reference page's setup works

A comparison's labels show only the CSS that changes. If readers need more for the same result, put it in `[setups]`, and
put the same rule on the page, exactly, in a `css` block:

```toml
[setups]
glass = """
.card {
    width: 140px;
    height: 90px;
}
"""

[[picture]]
name = "blur"
setup = "glass"
on = ".card"
panel = [{ css = "backdrop-filter: blur(0);" }, { css = "backdrop-filter: blur(8px);" }]
```

**If the page doesn't show a setup exactly, no pictures are taken.** CSS that only arranges the picture, such as its
background, goes in `css` instead, and isn't on the page.

## Prove what a page says

A picture shows one moment. **A proof checks the page's words**, such as *"if you let go, the lighter gold comes back"*.
Make `pages/<page>/proof.py`. Its shots are all taken in one game, and it never changes a picture:

```python
def shots(p):
    p.shot("rest", p.css(1), measure=["#accept"])
    p.shot("hover", p.css(1), [["point", "#accept"]], measure=["#accept"])
    p.shot("misspelled", p.swap(p.css(1), "#accept:hover", "#accept:hovr"), [["point", "#accept"]],
           warns="Dropping the rule for '#accept")


def claims(p):
    p.is_colour("hover", "#accept", "#f0c865", "pointing at it makes it lighter")
    p.differs("hover", "rest", "the button changes")
    p.same("misspelled", "rest", "a misspelled state drops only its own rule")
```

- **Read the CSS from the page**, with `p.css`, `p.finished`, `p.answer`, `p.asked` and `p.swap`, so the proof tests
  what readers copy. `p.asked` is a rule from *Try it yourself*, before its answers.
- **A shot has to pass, with no warnings.** With `warns`, it has to fail, and say that text.
- **`measure` lists the elements whose colours and sizes you need.** `p.size` gives a size in CSS pixels, and `p.colour` one
  pixel of an element, or of one frame of a `clip`.
- **`same` and `differs` compare whole pictures.** To compare one element, measure it in both shots, and add
  `inside=".card"`. Differences too small to see count as none, as they do in `take`.
- **Test each mistake the page warns about**, by making it. That's how wrong hints are found.
- **Make sure a new claim can fail**, by making it wrong once.

[*Bring the quest panel to life*](pages/css/introduction/08-bring-the-quest-panel-to-life/proof.py) has a whole example. **`prove studio` tests the studio itself**, with
[`self_test.py`](self_test.py): it
breaks each check on purpose, and each one has to catch it. Run it after changing the studio. Some of its checks wait for
a time limit, so it's slower.

## Try out a look first

Make `pages/draft/pictures.toml`, with `images = "build/studio/draft"`. Give it a different picture for each look, and
run `take draft`. Git ignores the pictures, and they're side by side in `build/studio/sheets/draft.png`. Delete
`pages/draft/` when you've chosen.

## What it checks

A shot that fails any of these doesn't replace its old picture, and `take` says why:

- **The CSS loaded**, and while the shot was taken, the game's log had no warnings or errors from CrystalGUI, and no
  errors from CrystalGraphics. CrystalGraphics' warnings don't fail a shot, because they're mostly about speed.
- **Every element it names exists.** The window is exactly where it should be, and the pointer is over the right
  element, or nothing.
- **CrystalGUI's desktop is open.**
- **Nothing is still loading or moving.** Two pictures in a row, half a second of animation apart, are exactly the same,
  and no transition is running or waiting out its delay. The batch has also been up a moment with nothing left to
  compile (longer for items, entities and scene views): two matching reads can't tell finished from not yet started.
- **The game's window is the right size** (2048×1280). If you resize it, the shots fail until you change it back.
- **The player faces the right way, and the time and weather are right.** These are read from the game, not assumed.
  For the default scene, that's yaw 180, pitch 0, `/time set day` and `/weather clear`.
- **The scenery around the window** is exactly the same as in the page's other pictures of that size.
- **No two pictures on the page are exactly the same**, and neither are two panels next to each other in a comparison.
- **A stage shows its own elements**, not the ones from an earlier shot.
- **The saved file** has exactly the game's pixels, if it's a WebP. (An AVIF is lossy, and so is a clip unless it says `lossless = true`;
  the check doesn't read a clip's frames back.)

`check` uses each page's `pictures.lock.json`, which says what each picture was made from. It finds pictures that
are missing, out of date, changed by hand or not on their page. It also finds pictures without alt text, and pages that
don't say how to remake their pictures. **Only pictures that show the mouse cursor depend on `cursor.py`**, so
changing it doesn't make any others out of date. **It finds any picture that Git would damage, too:** Git changes the line endings
of files it takes for text, so `.gitattributes` has to say that each kind of picture is binary.

## How it works

The game writes each shot's pixels raw (`raws.py`) from a thread of its own, and a `<id>.done` after them, so a picture
is composed while the game takes the rest. A take deletes the raw files once its pictures are saved: they are large.

`studio.py` builds and starts the game with `-Dcrystalgraphics.gauntlet=crystalgui:studio` (see CrystalGraphics'
`docs/GAUNTLET.md`). It puts a job in `build/studio/<backend>/inbox/`, and the gauntlet
(`com.crystalgui.gauntlet.studio.StudioTest`) plays it. The game only knows simple actions, so most new kinds of picture
only need Python.

Every picture is the same each time because:

- **The game has its own folder** (`runs/studio`), and its own settings and world (`game-options.txt` and `world/`).
  `scenes.toml` says where the camera is, and what's behind the windows. The world is a new copy every time the game
  starts. Python works out a garden's blocks from fixed seeds. The game builds them with a data pack, and
  `still-pack/` stops its water moving.
- **Window animations and file watching are off.** The desktop runs at scale 2, unless a shot asks for another.
- **The studio controls the clock.** It skips to the end of animations, then holds time still.
- **Documents run in step with the game** (`crystalgui.ui.sequence`), so each game frame is one frame of every document.

**Two takes can differ by the smallest step a colour can change.** Nobody can see that. If a new picture differs from
the saved one by one step at most, anywhere, `take` keeps the saved file.

`scenes/` builds the gardens, `compose.py` makes the finished pictures, and `cursor.py` draws the mouse cursor.
`lesson.py` reads a lesson's CSS and files, `prove.py` runs the proofs, and `preview.py` draws a whole page.
