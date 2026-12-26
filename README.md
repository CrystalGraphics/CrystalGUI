# CrystalGUI

**A complete UI engine for Java, with the power of a browser, a desktop and an IDE in one library.**

What a game engine is to games, CrystalGUI is to user interfaces. It has practically full parity with Chromium's CSS,
animation and SVG, and then goes beyond them. It runs your apps off the render thread, keeps them in sync across a network,
and gives them a whole desktop environment to live in. And you can build it all in an IDE that works inside your running
program.

There's no browser hidden inside. Build an app, a tool or a game's interface in plain Java and real CSS, on Java 8 or
anything newer.

**It draws like a browser, and then goes further:**

- **[Practically full CSS parity with Chromium](#practically-full-css-parity-with-chromium).** Grid, container queries,
  nesting, `:has()` and mixins: you write the same CSS you'd write for Chrome.
- **[Full animation parity, and beyond](#full-animation-parity-with-chromium-and-beyond).** Keyframes, scroll-driven animations
  and view transitions, plus springs and drawers you can throw.
- **[A full SVG engine](#a-full-svg-engine-where-every-shape-is-alive).** With full SMIL parity, every filter effect, and
  shapes you can style, click and drag.
- **[Looks beyond the web](#looks-beyond-the-web-real-glass-photoshop-effects-and-your-own-shaders).** Glass that bends light,
  Photoshop's layer styles and your own shaders, all from CSS.
- **[A browser's typography](#a-browsers-typography-sharp-at-any-size).** Sharp at any size, with any font, right-to-left
  languages and colour emoji.

**It runs your apps like an operating system:**

- **[Truly multithreaded](#truly-multithreaded-every-app-runs-off-the-render-thread).** Every app runs off the render thread.
  If one freezes or crashes, the others carry on.
- **[One app, three ways to show it](#a-full-app-framework-one-app-as-a-window-a-screen-or-an-overlay).** As a window, a full
  screen or an overlay, built from more than 80 ready-made elements.
- **[Live state across a network](#live-state-across-a-network-with-no-packets-to-write).** The server owns the data, every
  window stays in sync, and only what changed is sent. It can even send whole apps to people who don't have their code.
- **[A complete desktop environment](#a-complete-desktop-environment-windows-and-taskbar-included).** Windows that snap, a
  taskbar with live previews, a launcher and notifications.

**And it has everything you need to build them, inside the running program:**

- **[A full IDE](#a-full-ide-inside-the-running-program).** Write Java against the classes that are really loaded, and run it
  on the spot, with no restart. It opens in under a second.
- **[A UI designer, a shader graph and a profiler](#a-ui-designer-a-shader-graph-and-a-profiler-built-in).** Design it, make it
  glow, and see what it costs.

All of it is drawn on the graphics card, through Vulkan or OpenGL.

| How close is it to Chromium? | |
|---|---|
| **837 of 837** | CSS property names in Chromium's source that CrystalGUI accepts |
| **395 of 395** | cases passed from the browsers' own tests for reading animation CSS |
| **100%** | of 74 official SMIL animations match Chrome, or come close |
| **88%** | of 753 official SVG test pictures match Chrome, or come close |
| **198** | pages of [guides to its CSS and SVG](#guides-that-take-you-from-your-first-rule-to-a-boss-fight), with more than 2,400 pictures and clips |

---

## Practically full CSS parity with Chromium

This isn't a small language that looks like CSS. It's the CSS you'd write for Chrome, read and drawn by an engine written in
Java. **CrystalGUI accepts all 837 CSS property names in Chromium's source,** and we check features against the browsers' own
tests.

- **Every kind of layout:** flexbox, grid, subgrid, masonry, tables, columns, floats, sticky elements, and popups that stick
  to another element and flip when they run out of room
- **The whole cascade:** layers, scopes, nesting, `!important`, inheritance and shadow trees, with the same rules for which
  style wins
- **Selectors as powerful as a browser's:** `:has()`, `:is()`, `:where()`, `:not()`, `:nth-child()`, `::before`, `::part()` and
  more than 40 states
- **Styles that adapt:** `@container`, `@media` and `@supports`, with `calc()`, `min()`, `max()` and `clamp()` wherever a
  number goes
- **Mixins, functions and `if()`:** name a set of styles or a calculation once and use it everywhere, with no Sass and no
  build step
- **Variables with types:** `@property` lets a variable of your own animate, such as the angle of a gradient
- **Modern colour:** `oklch()`, `color-mix()`, colours made from other colours, and `light-dark()`
- **The finer things:** scroll snapping, carousels, corner shapes, gradient borders, masks, counters, and lines drawn in the
  gaps of a grid

**Save a stylesheet while you're developing, and the open window changes.** Themes work the same way, and one can restyle a
single panel or everything at once.

About 60 of those 837 names do nothing here, mostly because they're for things such as touch screens and printing, and a few
values are missing. [One page lists every difference](docs/css/reference/web-compatibility.md), and
[the CSS guides](docs/css/README.md) teach the rest from the start.

## Full animation parity with Chromium, and beyond

CrystalGUI passes **all 395 cases** we run from the browsers' own tests for reading animation CSS: 261 for keyframe
animations, 92 for transitions and 42 for view transitions.

- **Transitions,** even for what's normally hard to animate: a panel opening to its natural height, or an element that's
  appearing for the first time
- **Keyframes,** with everything CSS can do with them: several animations at once, animations that add together, and an easing
  for each keyframe
- **Scroll-driven animations,** which follow a scroll bar, or start when something comes into view
- **View transitions,** where one page or card turns into the next, with groups inside groups
- **3D transforms and motion paths,** to flip a card or send something along a curve
- **The Web Animations API, in Java:** play, pause, seek, reverse or speed up anything that's moving, or build an animation as
  your program runs

Then it goes further than a browser does:

- **Springs, straight from CSS.** `spring(0.5)` works wherever an easing does.
- **Nothing jumps when you interrupt it.** A spring that's cut off halfway keeps its speed and heads for the new place.
- **Whole scenes.** Play animations together or one after another, then pause, rewind or skip them as one.
- **Movement you can hold.** Drag a drawer, throw it, and it carries on at the speed you let go.
- **Smooth, even when the app is busy.** Movement, turning and fading can carry on while your code is working, just as they do
  in Chromium.

[The animation guides](docs/css/animations/README.md) build all of this step by step, from a first hover to a full game scene.

## A full SVG engine, where every shape is alive

Most UI libraries can load an SVG as a picture. Here, every shape in it is a real element that you can style, animate and
click. CrystalGUI takes nearly every SVG element that Chromium does, and we compare what it draws with Chrome, using the
browsers' own test pictures. **All 74 SMIL animations** and **88% of 753 still pictures** match or come close.

- **Draw anything:** paths, gradients, patterns, markers, masks, clipping, nested drawings, and shapes you reuse
- **All of SVG's filter effects:** blur, lighting, noise, distortion and the rest, joined together however you like. Any
  element can use them, not only a drawing.
- **Real text:** along a curve, from top to bottom, letter by letter, or stretched to fit a width. People can select it.
- **Full SMIL parity with Chromium.** SMIL is SVG's own animation language, and its timing here is ported from Chromium's
  engine. With `animate`, `animateTransform`, `animateMotion` and `set`, shapes turn into other shapes, follow a path, and wait
  for each other or for a click.

And a drawing can do what a button can:

- **Style it with your stylesheet,** with hover states, variables, transitions and keyframes
- **Click it, drag it, give it a tooltip,** or reach it with the keyboard. Only the shape itself counts, not the rectangle
  around it.
- **Put real widgets inside it,** such as a button on a map
- **Build it or change it in Java** while it's on the screen, and measure any shape or path

The main thing missing is scripts: any inside an SVG file don't run.

[The SVG guides](docs/svg/README.md) start from your first circle.

## Looks beyond the web: real glass, Photoshop effects and your own shaders

Everything here goes further than the web's CSS, and it's still only CSS: put it in a `:hover` rule, and it animates.

**Glass that behaves like glass.** It bends what's behind it at the edges, splits the light into coloured fringes, catches a
highlight and has a fine grain. Mix your own, or copy one of seven recipes, such as frosted, liquid, acrylic and mica.

**Photoshop's layer styles, as CSS.** They follow the real outline of what you can see, not the rectangle around it:

- **Strokes** inside, outside or along the edge, painted with a colour, a gradient, a picture or a shader
- **Glows and shadows** inside or out, as many as you like, with noise and falloff you control
- **Bevel, emboss and satin,** lit from one light that you can move
- They work on **text, icons, photos and animated pictures**, and follow the shape as it moves

**All 27 blend modes, the web's and Photoshop's own.** A blend mode mixes an element's colours with whatever is behind it in
your app, so a title can burn into a photo, or a glow can light up the picture under it. Browsers stop at the web's modes.
CrystalGUI also has Photoshop's, such as linear burn, vivid light and hard mix. Use one on a whole element, on each layer of
a background, or only on a word's fill, outline or shadow. [Every mode has its own
picture](docs/css/reference/images/blend-modes.md#every-mode).

**Your own shaders, wherever a picture goes.** Write a small GLSL function, and `material()` makes it a background, a border, a
shadow, a mask, a filter, the glass itself, or the fill of your letters. Its values can be set and animated from CSS, so
fire can grow when somebody points at it.

[Picture effects](docs/css/reference/images/effects.md), [text effects](docs/css/reference/text/effects.md) and
[frosted glass](docs/css/styling/frosted-glass.md) show what's possible, with a picture of everything.

## A browser's typography, sharp at any size

Blurry, uneven text gives a UI away. CrystalGUI shapes its letters with **HarfBuzz, the same library that Chrome
uses**, and draws them on the graphics card, so a word stays crisp whether it's a tiny label or fills the whole screen.

- **Any font:** the ones installed on the computer, or your own TrueType, OpenType, WOFF or WOFF2 files. If a font doesn't
  have a letter, another one fills in for it.
- **Everything inside a font:** real weights, variable fonts, ligatures, kerning, small capitals, old-style numbers, fractions
  and stylistic sets
- **The world's languages:** Arabic and Hebrew run from right to left, even in the middle of an English sentence. Chinese and
  Japanese get their own line breaking, spacing and emphasis marks.
- **Lines that break well:** balanced headings, automatic hyphens, justified text, and long text cut off after as many lines as
  you choose
- **Emoji in full colour,** the same on every computer. There's a picker, `:name:` typing, and packs of your own that can
  move, like a Discord server's.
- **Text boxes you can restyle completely:** the caret, the selection and the hint are all CSS. They can grow as people type,
  check what's entered and hide passwords.

Any of it can take [the effects above](#looks-beyond-the-web-real-glass-photoshop-effects-and-your-own-shaders) too, so a title
can be gold, glow, or be on fire.

---

## A full app framework: one app, as a window, a screen or an overlay

You don't build screens in CrystalGUI. You build apps. Write one once, and the same code runs in **a window, across the whole
screen, or as an overlay** on top of your program, with a stylesheet that adapts to each.

- **Pages like a browser's:** back, forward and history, with one page turning smoothly into the next
- **What every app ends up needing:** dialogs, menus, tooltips, notifications, settings, shortcuts, and a searchable list of
  every command
- **More than 80 ready-made elements:** tables people can sort, trees they can edit and rearrange, node graphs, timelines,
  3D views, colour and emoji pickers, and whole settings forms
- **Data that stays connected:** tie a slider to a value once, and each follows the other from then on
- **Every element is yours to restyle,** down to a slider's handle, because they're all made with the same CSS you write
- **A theme of its own for each app,** window or panel, or one for everything

## Truly multithreaded: every app runs off the render thread

Most UI libraries do everything on one thread, so one slow panel freezes all the rest. CrystalGUI works the way modern
browsers do: apps do their work side by side, and the render thread only puts finished pictures on the screen.

- **All of an app's work moves off the render thread:** your code, styling, layout, and working out what to draw
- **Apps share your processor's cores,** so a busy one doesn't hold up the next. Forty idle apps don't cost forty threads.
- **Windows stay smooth while their app is busy.** You can still drag one, and movement and fading can carry on.
- **A stuck app is only a stuck app.** Its window dims and says *Not responding*, and you can wait or close it. If one
  crashes, the others carry on.
- **You never write a lock.** Inside your app, everything happens in order, one thing at a time. Long jobs go to the
  background, and their answers come back to you safely.

## Live state across a network, with no packets to write

Three people open the same control panel. One flips a switch, and it flips for all three.

The server owns an ordinary Java object, and everyone's window is a live view of it. You say which fields people may change,
and CrystalGUI does the rest.

- **It feels instant.** A change shows straight away on your side, while the server checks it.
- **The server always decides.** It checks every change against your rules. If it says no, the control shows that it was
  refused.
- **Only what changed is sent.** When nothing changes, nothing is sent, and a hidden window stops getting updates.
- **Huge lists work too.** With thousands of rows, only the ones somebody is looking at are sent.
- **Send whole apps, not only data.** People who have CrystalGUI but not your code get the pages, styles and languages from
  the server.
- **Scripts from the server are kept on a short lead.** They run only if the user allows them, and they can't touch files or
  open a connection.
- **Test it all in one place.** One test runs a server and several clients, with real pages, slow connections and no window.

The server itself needs no screen, no graphics card and no fonts.

## A complete desktop environment, windows and taskbar included

CrystalGUI brings a whole desktop environment with it, drawn over the program it's in. If you've used Windows,
you already know how it works.

- **Real windows:** move, resize, minimise, maximise, and snap them to the edges, all smoothly animated
- **A taskbar with live previews.** Point at an app to see what its window is showing right now.
- **A launcher with search,** a window switcher, and notifications that wait in a list if you miss them
- **Pin a window,** and it stays on top after the desktop closes
- **It remembers.** Your apps and windows come back where you left them.
- **It's all CSS.** The windows, the taskbar and even how they move come from stylesheets, so you can make it look like yours
  with your own theme.

## A full IDE, inside the running program

An ordinary IDE sits outside your program and looks in at its files. This one runs inside it. It sees every class that's
really loaded, and what you write runs right there.

- **Write:** Java and JavaScript with errors as you type, completion, documentation and go to declaration, in an editor
  ported from VS Code, with several cursors, folding, and find and replace
- **Fix:** dozens of quick fixes, which import a class, create a missing method, implement an interface or modernise a loop
- **Compile and run:** Java goes through Eclipse's own compiler, then runs in the live program. There's no restart, and you can
  stop it at any time.
- **Read the output:** each script gets a console, with coloured text, typed input, and stack traces that take you to the line
- **Look inside anything:** if a class has no source, it's decompiled for you to read
- **Manage a project:** a file tree, a list of every problem, side-by-side diffs, and panels you can dock, split or tear out
  into windows
- **Work on a server's files** from your own computer, if you're allowed to, and see who else has one open
- **Extend it:** your own panels, file types, commands and languages plug in the same way ours do

### It won't slow your program down

An IDE inside your program sounds heavy. This one is light, and here's why:

- **It opens in under a second.** You don't sit through indexing: your classes are indexed in the background as the program
  starts, and the whole index takes about 18 MB of memory.
- **It stays off the render thread.** In our benchmark, a program running at 120 frames a second typically kept that pace
  while the IDE opened a 20,000-line Java file.
- **It checks your code in the background.** It waits for a pause in your typing, and drops a check that's out of date.
- **It only draws the lines you can see,** so a huge file costs about as much to show as a small one.
- **It's a small download.** The Java and JavaScript engines are under 20 MB, fetched once, and they're optional.

## A UI designer, a shader graph and a profiler, built in

They open inside your running program too, so you can design a page, write its code, run it and see what it costs without
leaving.

- **UI Builder.** Design pages on a canvas by dragging in elements, with guides that line things up. It shows which CSS rule
  won and why, and has a live workshop each for glass, gradients, shadows, borders and type.
- **Shader graph.** Connect nodes to make a shader, and watch a preview on every one. The code it writes is there to read, and
  it tells you which node wrote each line.
- **Frame Profiler.** See where every millisecond went, on each thread and on the graphics card. It suggests what to look at
  first, compares two recordings, and can slow down or replay your animations.
- **VFX Lab.** Play 3D effects, and change them while they run.
- **Application Inspector.** See what every running app holds, what it asked the server, what was refused, and how much it
  sends each second.

---

## Minecraft: one jar, from 1.7.10 to 26.3

Everything above also works inside Minecraft. **One jar runs on Forge, NeoForge and Fabric,** across more than twelve years of
the game, from Java 8 to Java 25. It has more than 60 builds inside and picks the right one as the game starts, so you write
your UI once and it's the same on all of them.

The engine itself knows nothing about Minecraft. On top of it is a whole layer made for the game.

### The game's own objects, drawn by the game

Minecraft's own code draws them into your UI, so resource packs, enchantment glints and other mods' items look exactly as
they do in the game.

- **Items,** with their counts, durability bars and full tooltips, including what other mods add to them. A recipe can cycle
  through everything that fits.
- **Living entities** that you can pose, turn and scale, down to a baby zombie. A player can follow the mouse, as in the
  inventory.
- **Blocks and fluids,** such as a furnace that's lit, or a tank that's half full of lava
- **Anything else the game can draw,** from a few lines of your own drawing code
- **Sharp at any size, and cheap.** A hundred slots don't draw a hundred items every frame. Each one is drawn once, then only
  again when it changes.
- **One bad item can't break your screen.** If another mod's item fails to draw, that one shows the missing texture
  and the rest carry on.

### Real inventories, and screens you can replace

- **Real slots, not a copy of them.** Sorting mods and recipe viewers such as JEI work with your screen, and the server
  still decides every move.
- **Everything players' hands already know:** dragging to split a stack, shift-clicking, the number keys, and dropping with Q
- **Containers of your own:** name the slots and say what each one accepts, and that's the whole container
- **The same container in a window or a full screen,** without changing its code
- **Replace the game's own screens.** Redesign the furnace in the UI Builder, and players get yours instead.

### 3D structures you can turn, explore and edit

- **Show any structure file** in your UI. Players can turn it, zoom in, look at it layer by layer, and point at a block to
  read its label.
- **Turn the same view into an editor,** with tools to place, break, pick and fill, undo, a gizmo for moving things, and
  Blender's controls
- **Mix in your own 3D:** meshes, lights and mobs stand among the blocks, and your lights light them

### Made for a game that's running

- **The world stays alive behind it.** The desktop opens over the game, glass blurs the real world, and a pinned app stays on
  screen while you play.
- **A slow menu isn't a slow game,** because apps stay off the thread that draws it.
- **Reading the game is safe.** Ask for a player's health or what they're carrying, and CrystalGUI fetches it on the right
  thread, then keeps it up to date.
- **Server-side mods get real UIs.** Players only need CrystalGUI. The server sends the rest, and one command can open any app
  for any player.
- **The IDE understands Minecraft.** It sees every loaded mod, runs your code without a restart, and shows readable names even
  when the running game's are scrambled.
- **Look like Minecraft, or like nothing in it.** An optional stylesheet has the game's own look and font.

### Which versions

| Loader | Minecraft |
|---|---|
| **Forge** | 1.7.10 to 26.3 |
| **NeoForge** | 1.20.2 to 26.3 |
| **Fabric** | 1.14.4 to 26.3 |

When Minecraft 26.2 runs on Vulkan, so does CrystalGUI.

A few versions in between [aren't supported](docs/CGUI_BUILD.md#supported-versions), and some can't do everything:

| Version | What's missing |
|---|---|
| 1.7.10 | blocks, 3D structures, and new containers of your own |
| 1.8.8 to 1.12.2 | new containers of your own |
| 1.13.2 | items, entities, blocks and 3D structures |
| 1.14.2 to 1.14.4 | entities and blocks |
| 26.3 | CrystalGUI turns itself off if Minecraft is set to Vulkan. OpenGL works |

---

## Isn't this just Electron?

[Electron](https://www.electronjs.org/) is a free framework for building desktop apps out of web pages. You write your app in
HTML, CSS and JavaScript, and Electron packs it together with Chromium, the browser that Chrome is built on, and Node.js,
which lets JavaScript reach your files and the rest of your computer. **VS Code, Discord, Slack, Figma and Notion are all
made with it.**

It's best known for two things. It lets small teams make beautiful apps quickly, because the web's tools are so good. And it's
heavy, because **every app brings a whole browser along**.

CrystalGUI keeps the first part and leaves out the second:

| | Electron | CrystalGUI |
|---|---|---|
| **You write** | HTML, CSS and JavaScript | Java and CSS |
| **How it looks** | Chromium's CSS | practically all of Chromium's CSS, and effects that go beyond it |
| **What's underneath** | a full copy of Chromium and Node.js | CSS, layout, animation and SVG engines written in Java, HarfBuzz for shaping text, and Crystal Graphics, our renderer, which draws it all with Vulkan or OpenGL |
| **Ten apps need** | ten copies, [usually 80 to 100 MB each](https://www.electronjs.org/docs/latest/why-electron) when zipped | one library that they all share |
| **Where it runs** | on its own, as a desktop program | inside a Java program |

It's also made to live inside programs that draw every frame, such as games:

- [Every app runs off the render thread](#truly-multithreaded-every-app-runs-off-the-render-thread)
- Moving a window or scrolling reuses what's already drawn
- Shaders are prepared before you need them, to keep new windows from stuttering as they open

The drawing is done by [Crystal Graphics](https://github.com/CrystalGraphics/CrystalGraphics), our rendering engine.
CrystalGUI runs in any Java program that draws with it.

---

## Guides that take you from your first rule to a boss fight

**You don't have to know CSS or SVG to use CrystalGUI, because the guides teach you both, from nothing.** There are 198 pages, with
more than 2,400 pictures and clips, all drawn by CrystalGUI itself. You build something real in every lesson, you see it
work after each step, and nearly every one comes with the finished mod to open and run.

| | [**CSS**](docs/css/README.md): how everything looks and moves | [**SVG**](docs/svg/README.md): pictures you write |
|---|---|---|
| **Start from nothing** | [9 pages](docs/css/introduction/README.md) that turn plain text into a finished quest panel | [9 pages](docs/svg/introduction/01-introduction-to-svg.md) that draw a potion, until it bubbles |
| **Understand each idea** | [19 lessons](docs/css/core/README.md) on CSS, and [15 on animation](docs/css/animations/README.md) | [22 lessons](docs/svg/core/README.md), from icons to holograms |
| **Make one thing you need** | [10 animation guides](docs/css/animations/README.md#make-something-for-your-app), and [6 for looks](docs/css/styling) such as glass | [5 guides](docs/svg/README.md#draw-something-you-need-today) that draw sets of icons |
| **Look something up** | [81 pages](docs/css/README.md#look-something-up), and [a map of all of it](docs/css/MAP.md), with every property from A to Z | [13 pages](docs/svg/README.md#look-something-up), and a [cheat sheet](docs/svg/reference/cheat-sheet.md) |

**Some good ones to open first:**

- **[A game HUD](docs/css/animations/guides/09-game-hud.md):** health bars, a cooldown, a button that catches fire, damage numbers and loot, for a boss fight.
- **[A gacha pull](docs/css/animations/guides/10-gacha-pull.md):** a comet, a shadow, a burst, and ten cards that catch fire.
- **[Buttons](docs/css/animations/guides/01-buttons.md):** keys that go down, arrows that nudge, and one you have to hold.
- **[Loading](docs/css/animations/guides/02-loading.md):** a shimmer, real progress, and a ring that turns into a tick.
- **[Frosted glass](docs/css/styling/frosted-glass.md):** a window that blurs whatever is behind it.
- **[Text effects](docs/css/reference/text/effects.md):** words on fire, in neon or struck by lightning.
- **[Game rewards](docs/svg/guides/03-game-rewards.md):** a coin, a key, a gem, a shield and a chest, all drawn by hand.
- **[Layout](docs/css/reference/layout/README.md):** for anything that won't go where you put it.

---

## Get started: see it running first

You don't need a project, and you don't need Minecraft. All you need is [Git](https://git-scm.com/) and Java 25.

### 1. Open the desktop

```bash
git clone --recursive https://github.com/CrystalGraphics/CrystalGUI.git
cd CrystalGUI
./gradlew :gl-debug-harness:runHarness --args="--mode=cgui-desktop"
```

The first run takes a while, because it downloads what it needs and builds everything. Then CrystalGUI's desktop opens in a
window of its own. Press **Start** on the taskbar and look around: *Crystal Editor* is the IDE.

To try the elements one page at a time, change `cgui-desktop` to `cgui-gallery`.

### 2. Run a finished app in Minecraft

This starts Minecraft 1.20.1 with the quest panel that our first guide builds:

```bash
./gradlew :runtime:mc:modern:forge:1.20.1:runClient -PcgExample=css/introduction/09-finish-the-quest-panel
```

Open a world, press **left Alt** for the desktop, then choose **Wolf quest** from **Start**.

**Nearly every lesson has a finished mod like this one,** more than 120 in all, in [`examples`](examples). To run another,
change the path after `-PcgExample=`.

### 3. Make your own

1. **[Set up your mod](docs/CGUI_SETUP.md).** It's one plugin in your Gradle build, for Forge, NeoForge or Fabric.
2. **[Build your first UI](docs/css/introduction/01-introduction-to-css.md).** Nine short pages take you from an empty
   window to the finished quest panel, one small step at a time. You don't need to know any CSS.

**Not making a mod?** The engine runs in any Java program that draws with Crystal Graphics, as step 1 shows, but there's no
setup guide for that yet.

### 4. Go further

| I want to… | Start here |
|---|---|
| decide how everything looks and moves | [CSS](docs/css/README.md) |
| draw icons, charts and maps | [SVG](docs/svg/README.md) |
| share an app across a server | [Building UIs](docs/CGUI_BUILDING_UIS.md) |
| find the right element | [Widgets](docs/CGUI_WIDGETS.md) |
| add my own panel or language to the IDE | [Workbench extensions](docs/CGUI_WORKBENCH_EXTENSIONS.md) |
| work on CrystalGUI itself | [`AGENTS.md`](AGENTS.md), the map of the code, and [Building](docs/CGUI_BUILD.md) |

## License

CrystalGUI is free and open source, every line of it. You're free to use it in your own mods and applications, commercial or
not, to modify it, and to redistribute it. Modpacks can include it as they like.

It is licensed under the [LGPL-3.0-or-later](COPYING.LESSER), building on the [GPL-3.0](COPYING). Projects that use CrystalGUI
can carry any license of their own, and changes to CrystalGUI itself are shared under the same license. The libraries it
bundles are listed in [`THIRD-PARTY.md`](THIRD-PARTY.md).

Maven artifacts are hosted for free by [Cloudsmith](https://cloudsmith.com).
