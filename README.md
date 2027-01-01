# CrystalGUI

**A complete UI platform for Java: a browser-grade UI engine, a desktop environment and a full IDE, all in one library.**

At its heart is the same kind of engine that a browser has. It keeps a tree of your elements, styles them with CSS, works out
where everything goes, and draws it. It has practically full parity with Chromium's CSS, Web Animations API and SVG engines, and then goes
beyond them.

CrystalGUI also runs your apps off the render thread, keeps them in sync across a network, and gives them a whole desktop to
live in. And you can build it all in an IDE that works inside your running program.

There's no browser hidden inside. Build an app, a tool or a game's interface in plain Java and real CSS, on Java 8 or
anything newer.

**It draws like a browser, and then goes further:**

- **[Practically full CSS parity with Chromium](#practically-full-css-parity-with-chromium).** Grid, container queries,
  nesting, `:has()` and mixins: you write the same CSS you'd write for Chrome.
- **[A full DOM and layout engine](#a-full-dom-and-layout-engine-built-like-a-browsers).** A live tree of elements that you
  can search, change and listen to, arranged with flexbox, grid, masonry and more.
- **[A full animation engine](#a-full-animation-engine-where-every-change-flows).** The web's own animation engine, in Java:
  menus that slide, pages that turn into each other, and drawers you can throw.
- **[A full SVG engine](#a-full-svg-engine-where-every-shape-is-alive).** With SMIL animations, every filter effect, and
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

## How close is it to Chrome?

We give CrystalGUI and Chrome the same tests, and compare the answers. **We didn't write any of them.** They come from:

- **The browser makers:** Apple (Safari), Google (Chrome), Microsoft (Edge) and Mozilla (Firefox). Together with the W3C, which sets the
  web's standards, they look after [web-platform-tests](https://github.com/web-platform-tests/wpt), one huge set of tests that they
  all share. It's how browsers themselves are judged, and [their scores are public](https://wpt.fyi).
- **[Unicode](https://www.unicode.org):** the group that decides how text works on every computer. It publishes tests for its own
  rules, and the text library inside Chrome is tested with the same ones.
- **[Taffy](https://github.com/DioxusLabs/taffy):** the layout library in the Zed editor, the Bevy game engine and the Servo browser. It
  has hundreds of small test pages for flexbox and grid. We measure the right answers in Chrome.
- **[Chromium](https://www.chromium.org/Home/):** the browser that Chrome is built on. Its source code lists every CSS property it knows, and
  we ask about each one.

| What&nbsp;we&nbsp;test | Whose tests | Score | What counts as right |
|---|---|---|---|
| **Property&nbsp;names** | [Chromium's own list](tools/conformance/README.md#chromiums-own-list-of-css-properties) | **100%** (764 of 764) | every CSS property in Chromium's source that a stylesheet can use is accepted. [Here's every one of its 836 names](tools/conformance/README.md#what-happens-to-every-css-property) |
| **Text** | [Unicode](tools/conformance/README.md#unicodes-tests-for-text) | **100%** (604,696 of 604,696) | letters run in the right direction, and lines, words and characters end where Unicode says they do |
| **Reading&nbsp;CSS** | [the browser makers](tools/conformance/README.md#web-platform-tests-the-browsers-own-tests) | **100%** (29,342 of 29,342) | a value, a selector or a rule is accepted or refused, as in Chrome |
| **Computed&nbsp;values** | [the browser makers](tools/conformance/README.md#web-platform-tests-the-browsers-own-tests) | **100%** (14,492 of 14,492) | a value is worked out to the same answer as Chrome's, such as `calc(10px - 0.5em)` in `40px` text, which is `-10px` |
| **Web&nbsp;Animations&nbsp;API** | [the browser makers](tools/conformance/README.md#web-platform-tests-the-browsers-own-tests) | **100%** (5,420 of 5,420) | animations made and controlled from code behave as in Chrome. The tests are JavaScript, rewritten in Java |
| **Movement** | [the browser makers](tools/conformance/README.md#web-platform-tests-the-browsers-own-tests) | **100%** (53,980 of 53,980) | partway through an animation or a transition, the value is the same as Chrome's |
| **Flexbox** | [Taffy, and the browser makers](tools/conformance/README.md#taffys-tests-for-layout) | **95%** (1,948 of 2,043) | every element is where Chrome puts it, to within a pixel |
| **Grid** | [Taffy, and the browser makers](tools/conformance/README.md#taffys-tests-for-layout) | **99%** (844 of 845) | the same |
| **SVG&nbsp;pictures** | [the browser makers and the W3C](tools/conformance/README.md#web-platform-tests-the-browsers-own-tests) | **86%** (648 of 753) | our picture is the one the test asks for, and matches Chrome's |
| **SVG&nbsp;animations** | [the W3C, and the browser makers](tools/conformance/README.md#web-platform-tests-the-browsers-own-tests) | **98%** (73 of 74) | the same, partway through the animation |

**What we can't do yet counts against us.**

**You don't have to take our word for it.** With Java 25 and a copy of this repository, you can run the tests yourself:

```bash
./gradlew conformance
```

You'll get the same scores, and a page that shows every test that failed, with Chrome's answer beside ours.

**[What each test is, who made it, and why it matters](tools/conformance/README.md)**

---

## Practically full CSS parity with Chromium

<!-- DRAFT PICTURE, prices dashboard: start -->

<img src="docs/images/readme/dashboard.avif" width="880" alt="A prices app made with CrystalGUI: a table of coffee, wheat, copper and other goods with live prices, beside a photo and a chart of the one that's chosen. The chart bends into each new one, and then night comes down the whole page">

<!-- DRAFT PICTURE, prices dashboard: end -->

This isn't a small language that looks like CSS. It's the CSS you'd write for Chrome, read and drawn by an engine written in
Java. **CrystalGUI accepts all 764 CSS properties in Chromium's source that a stylesheet can use,** and we
[check it against the browsers' own tests](#how-close-is-it-to-chrome).

- **Every kind of layout,** from flexbox and grid to masonry, with
  [an engine of its own](#a-full-dom-and-layout-engine-built-like-a-browsers)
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

52 of those 764 do nothing here. Some are for things such as touch screens and printing, and some are for features we haven't
built yet. A few values are missing too. [One page lists them all](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/reference/web-compatibility.md). A few things also
[start out differently](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/README.md#you-know-css-already) from the web, such as a flexbox, which is a column until you
make it a row. [The CSS guides](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/README.md) teach the rest from the start.

## A full DOM and layout engine, built like a browser's

Every browser has an engine at its heart. It's the part that takes a page's elements and its CSS, and turns them into
something you can see and click. In Chrome, it's called Blink. **CrystalGUI has an engine of the same kind, written in Java,**
and every app and window on this page is built on it. It does the same four jobs, in the same order:

1. **Keep a tree of your elements,** which the web calls the DOM
2. **Style each one,** by working out which CSS rules win
3. **Lay them out,** by working out every size and position
4. **Draw them,** on the graphics card

**A real DOM, in Java.** DOM is short for *Document Object Model*. The *document* is your page, and the *model* is how the engine
keeps it: as one *object* for every element, each inside the one that holds it, like folders inside folders. A window holds a
panel, the panel holds a button, and the button holds its label. It's live, so when you change an object, the screen changes
too. On the web, you'd write those elements in HTML. Here, they're Java objects:

- **Find anything with a CSS selector,** with `querySelector()`, as on a web page
- **Change it while it's on the screen.** Add, move or remove an element, and its styles and layout follow. One that moves
  keeps its text, its listeners and how far it's scrolled.
- **Events that travel as they do on the web.** They go down the tree and back up, so one listener on a list can hear a click
  on any of its rows.
- **Shadow trees and slots.** An element can keep its insides private, so your stylesheet can't break a slider by accident.
  `::part()` is how you restyle them on purpose.
- **Focus done properly.** People can Tab through your UI in a sensible order, and a dialog can keep everything behind it out
  of reach until it's closed.
- **A click lands on what you see,** even when an element is turned, scaled, rounded or half covered

**Screen readers don't work with it yet.** They're programs that read what's on the screen aloud, for people who can't see it.
A browser tells them what each element is, and CrystalGUI doesn't. If the people using your app need one, it isn't ready for
them.

**Layout that does the maths for you.** You say how your elements relate to each other, and the engine works out where each one
goes. When the window, the words or the font change, it works it out again.

- **Rows, columns and both together:** flexbox, grid, and subgrid, which lines up the insides of separate cards
- **And the less usual ones:** masonry, tables, text in columns, and words that wrap around a picture
- **Sizes that fit:** as wide as the words, a share of what's left, a fixed shape, or anything between two limits
- **Popups that hold on.** A menu or a tip stays beside its button wherever that goes, and flips to the other side when it runs
  out of room.
- **Scrolling anywhere,** with headings that stick, lists that stop neatly on each item, and a view that doesn't jump when
  something above it grows

**And it only redoes what it has to.** When a button changes colour, nothing is laid out again, and whatever looks the same as
before is reused instead of being worked out from the start.

**Our layout engine grew out of [Taffy](https://github.com/DioxusLabs/taffy),** an excellent open-source layout library written
in Rust, and [its Java port](https://github.com/vfyjxf/taffy-java). Flexbox and grid come from there. We added subgrid, and
built masonry, tables, columns, floats and anchored popups around it.

[The layout guide](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/reference/layout/README.md) starts from what you're trying to make, and takes you to the right page.

## A full animation engine, where every change flows

<!-- DRAFT PICTURE, music player: start -->

<img src="docs/images/readme/player.avif" width="880" alt="A music player. A cover lifts off a wall of albums and its gold floods the window. A song is dragged up the queue. The cover grows into the page of the song’s words, and the next song turns the gold into dark water with a swan">

<!-- DRAFT PICTURE, music player: end -->

Without animation, a UI jumps from one look to the next: a menu is closed, and then it's open. Here, the menu slides out, a
card flips over, and one page turns into another, so people can see what changed and where it went. We check our
animations against Chrome's with [the tests that browser makers share](https://github.com/web-platform-tests/wpt), at 53,980 moments partway
through a change. **Today, 100% of them come out [exactly right](#how-close-is-it-to-chrome).**

**One engine runs all of it, and it's the web's own Web Animations API, in Java.** A transition, a keyframe animation, one that
follows the scroll bar and one you make in Java are all the same `Animation` object. So you can pause, rewind, speed up or wait
for any of them in the same way, even one that your CSS started, or put a whole app in slow motion. CrystalGUI's own windows
and taskbar move with the same engine.

- **Glide from one look to another,** with transitions. It even works for a panel that opens to fit its contents, or an
  element that's only just appearing.
- **Draw a movement that plays by itself,** with keyframes, such as a loading ring or a badge that bounces in
- **Move things as people scroll,** such as a bar that fills while they read, or cards that arrive as they come into view
- **Turn one view into the next,** with view transitions, such as a photo in a list that grows into its own page
- **Flip it in 3D, or send it along a curve,** with transforms and motion paths
- **Make one while your app runs,** with `animate()`, for when only your Java knows where something should go
- **Keep it smooth while your app is busy.** Moving, turning and fading can carry on while your code is working.

And it goes further than a browser does:

- **Springs that go a little too far, then settle,** as real things do. It's `spring(0.5)`, straight from CSS.
- **Interrupt it, and nothing jumps.** A spring that's cut off halfway keeps its speed and heads for the new place.
- **Hold it in your hand.** Drag a drawer and throw it, and it carries on at the speed you let go.
- **Direct a whole scene.** Play animations together or one after another, then pause, rewind or skip them as one.

[The animation guides](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/animations/README.md) build all of this step by step, from a first hover to a full game scene.

## A full SVG engine, where every shape is alive

<!-- DRAFT PICTURE, transit map: start -->

<img src="docs/images/readme/transit-map.avif" width="880" alt="A map of a city's trains made with CrystalGUI, with white trains sliding along five coloured lines. Pointing at a line in the list brings it forward, and pressing a station zooms in to it and counts its next trains down to now">

<!-- DRAFT PICTURE, transit map: end -->

Most UI libraries can load an SVG as a picture. Here, every shape in it is a real element that you can style, animate and
click. CrystalGUI takes nearly every SVG element that Chromium does. We check what it draws with the browsers' own tests, and
[the scores are in the table](#how-close-is-it-to-chrome).

- **Draw anything:** paths, gradients, patterns, markers, masks, clipping, nested drawings, and shapes you reuse
- **All of SVG's filter effects:** blur, lighting, noise, distortion and the rest, joined together however you like. Any
  element can use them, not only a drawing.
- **Real text:** along a curve, from top to bottom, letter by letter, or stretched to fit a width. People can select it.
- **SMIL animations, timed the way Chromium times them.** SMIL is SVG's own animation language, and our timing is ported from Chromium's
  engine. With `animate`, `animateTransform`, `animateMotion` and `set`, shapes turn into other shapes, follow a path, and wait
  for each other or for a click.

And a drawing can do what a button can:

- **Style it with your stylesheet,** with hover states, variables, transitions and keyframes
- **Click it, drag it, give it a tooltip,** or reach it with the keyboard. Only the shape itself counts, not the rectangle
  around it.
- **Put real widgets inside it,** such as a button on a map
- **Build it or change it in Java** while it's on the screen, and measure any shape or path

The main feature missing is scripts: any inside an SVG file don't run.

[The SVG guides](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/svg/README.md) start from your first circle.

## Looks beyond the web: real glass, Photoshop effects and your own shaders

<!-- DRAFT PICTURE, photo editor: start -->

<img src="docs/images/readme/photo-editor.avif" width="880" alt="A photo editor, with a strip of glass over a photo of a car parked by a wall. Night falls on it. A pink neon sign flickers on, and its light lands on the wall and the car. The headlights come on. Dragging one slider turns the sign and all of its light from pink to teal, and another blend mode makes the wall a deep blue">

<!-- DRAFT PICTURE, photo editor: end -->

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
picture](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/reference/images/blend-modes.md#every-mode).

**Your own shaders, wherever a picture goes.** Write a small GLSL function, and `material()` makes it a background, a border, a
shadow, a mask, a filter, the glass itself, or the fill of your letters. Its values can be set and animated from CSS, so
fire can grow when somebody points at it.

[Picture effects](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/reference/images/effects.md), [text effects](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/reference/text/effects.md) and
[frosted glass](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/styling/frosted-glass.md) show what's possible, with a picture of everything.

## A browser's typography, sharp at any size

<!-- DRAFT PICTURE, book of poems: start -->

<img src="docs/images/readme/poems.avif" width="880" alt="A book of poems made with CrystalGUI. Its pages turn like paper, from Emily Dickinson's verse in giant italics to a Japanese poem that reads down the page, an Arabic one, one that falls like rain, and a Chinese one inside a full moon, which zooms in to a single sharp character">

<!-- DRAFT PICTURE, book of poems: end -->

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

<!-- DRAFT PICTURE, player in a small window: start -->

<img src="docs/images/readme/one-app.avif" width="880" alt="A music player made with CrystalGUI, open in a window over a Minecraft garden. As its corner is dragged in, its wall of album covers fits itself to each size, until only the playing song's cover and its controls are left">

<!-- DRAFT PICTURE, player in a small window: end -->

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

<!-- DRAFT PICTURE, the desktop: start -->

<img src="docs/images/readme/desktop.avif" width="880" alt="CrystalGUI's desktop, over a Minecraft garden. A music player is open. The launcher finds a transit map by name and opens it, the taskbar shows a small live picture of the player behind it, and the two windows are dragged to the edges of the screen to sit side by side">

<!-- DRAFT PICTURE, the desktop: end -->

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

<!-- DRAFT PICTURE, the code editor: start -->

<img src="docs/images/readme/code-editor.avif" width="880" alt="The code editor, open over a Minecraft garden. A line that adds Saturn is typed into a Java file with a suggestion's help, Run Script is picked from the list of commands, and a small solar system opens in a window beside the code">

<!-- DRAFT PICTURE, the code editor: end -->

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

<!-- DRAFT PICTURE, the UI Builder: start -->

<img src="docs/images/readme/ui-builder.avif" width="880" alt="The UI Builder with a card about Saturn. The planet is picked from the tree of elements, and dragging its Left value in the inspector moves it across the card until its ring fits">

<!-- DRAFT PICTURE, the UI Builder: end -->

<!-- DRAFT PICTURE, the shader graph: start -->

<img src="docs/images/readme/shader-graph.avif" width="880" alt="A shader graph that paints a small Earth. Dragging one number changes the shape of its land, and the small picture on every node follows, along with the planet">

<!-- DRAFT PICTURE, the shader graph: end -->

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

## It all runs inside Minecraft too, from 1.7.10 to 26.3

**One mod file, or *jar*, runs on Forge, NeoForge and Fabric,** across more than twelve years of the game and every Java
from 8 to 25. It has more than 60 builds inside, and picks the right one as the game starts. So everything above works in the
game, and you write your UI once for all of those versions.

**It's knitted tightly into the game, too.** CrystalGUI comes with a wide set of support for Minecraft itself, across all of
those versions, so your UI can use the game's own items, inventories, mobs and blocks. Only [a few versions](#which-versions)
can't do all of it.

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

A few versions in between [aren't supported](dev-docs/CGUI_BUILD.md#supported-versions), and some can't do everything:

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
| **What's underneath** | a full copy of Chromium and Node.js | CSS, layout, animation and SVG engines written in Java, with Taffy at the heart of the layout, HarfBuzz for shaping text, and Crystal Graphics, our renderer, which draws it all with Vulkan or OpenGL |
| **Ten apps need** | ten copies, [usually 80 to 100 MB each](https://www.electronjs.org/docs/latest/why-electron) when zipped | one library that they all share |
| **Where it runs** | on its own, as a desktop program | inside a Java program |
| **Screen readers** | work with it | don't work with it yet |

It's also made to live inside programs that draw every frame, such as games:

- [Every app runs off the render thread](#truly-multithreaded-every-app-runs-off-the-render-thread)
- Moving a window or scrolling reuses what's already drawn
- Shaders are prepared before you need them, to keep new windows from stuttering as they open

The drawing is done by [Crystal Graphics](https://github.com/CrystalGraphics/CrystalGraphics), our rendering engine.
CrystalGUI runs in any Java program that draws with it.

---

## Guides that teach you to make your own UI, from nothing

**They're written for people who've never used CSS or drawn an SVG.** Their aim is that you can make a UI of your own at the
end, and not only copy ours. You need to know a little Java, and the guides teach you the rest.

Every lesson is like having a patient friend beside you:

- **You make something real,** such as a quest panel, a potion that glows or a ring that fills up
- **You know why before you know how.** Each step starts with what's missing, then adds one small piece.
- **You see it work straight away.** The steps show you what you should see, and what to check if you don't.
- **You try it on your own at the end,** and the answer is there if you want it

There are around 200 pages, and nearly everything on them has a picture or a clip, drawn by CrystalGUI itself. Start at the top
of this table if it's all new to you, or go straight to the row you need:

| | [**CSS**](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/README.md): how everything looks and moves | [**SVG**](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/svg/README.md): pictures you write |
|---|---|---|
| **Start from nothing** | [Turn plain text into a finished quest panel](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/introduction/README.md) | [Draw a potion, until it bubbles](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/svg/introduction/01-introduction-to-svg.md) |
| **Understand each idea** | [Lessons on CSS](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/core/README.md), and [on animation](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/animations/README.md) | [Lessons](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/svg/core/README.md) that go from icons to holograms |
| **Make one thing you need** | [Things that move](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/animations/README.md#make-something-for-your-app), such as buttons and loading rings, and [looks](https://github.com/CrystalGraphics/CrystalGUI-Docs/tree/main/css/styling), such as glass | [Sets of icons to draw](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/svg/README.md#draw-something-you-need-today) |
| **Look something up** | [Every property, with its pictures](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/README.md#look-something-up), and [a map of all of it](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/MAP.md) | [Every shape and property](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/svg/README.md#look-something-up), and a [cheat sheet](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/svg/reference/cheat-sheet.md) |

**Once you know the basics, these are good ones to make.** The last two are the biggest:

- **[Buttons](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/animations/guides/01-buttons.md):** keys that go down, arrows that nudge, and one you have to hold
- **[Loading](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/animations/guides/02-loading.md):** a shimmer, real progress, and a ring that turns into a tick
- **[Frosted glass](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/styling/frosted-glass.md):** a window that blurs whatever is behind it
- **[Game rewards](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/svg/guides/03-game-rewards.md):** a coin, a key, a gem, a shield and a chest, all drawn by hand
- **[The parts of a game HUD](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/animations/guides/09-game-hud.md):** health bars, a cooldown, a button that fills up and
  catches fire, damage numbers and loot
- **[A gacha pull](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/animations/guides/10-gacha-pull.md):** a comet, a shadow, a burst of light, and ten cards that catch fire

---

## Get started: see it running first

You don't need a project, and you don't need Minecraft. All you need is [Git](https://git-scm.com/) and Java 25.

### 1. Open the desktop

```bash
git clone --recursive https://github.com/CrystalGraphics/CrystalGUI.git
cd CrystalGUI
python -I CrystalGraphics/tools/devbuild/harness.py --build --mode=cgui-desktop
```

The first run takes a while, because it downloads what it needs and builds everything. Then CrystalGUI's desktop opens in a
window of its own. Press **Start** on the taskbar and look around: *Crystal* is the IDE.

To try the elements one page at a time, change `cgui-desktop` to `cgui-gallery`.

### 2. Run a finished app in Minecraft

This starts Minecraft 1.20.1 with the quest panel that our first guide builds:

```bash
./gradlew :runtime:mc:modern:forge:1.20.1:runClient -PcgExample=css/introduction/09-finish-the-quest-panel
```

Open a world, press **left Alt** for the desktop, then choose **Wolf quest** from **Start**.

**Nearly every lesson has a finished mod like this one,** more than 120 in all, in [`examples`](https://github.com/CrystalGraphics/CrystalGUI-Docs/tree/main/examples). To run another,
change the path after `-PcgExample=`.

### 3. Make your own

1. **[Set up your mod](dev-docs/CGUI_SETUP.md).** It's one plugin in your Gradle build, for Forge, NeoForge or Fabric.
2. **[Build your first UI](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/introduction/01-introduction-to-css.md).** Its short pages take you from an empty
   window to the finished quest panel, one small step at a time. You don't need to know any CSS.

**Not making a mod?** The engine runs in any Java program that draws with Crystal Graphics, as step 1 shows, but there's no
setup guide for that yet.

### 4. Go further

| I want to… | Start here |
|---|---|
| decide how everything looks and moves | [CSS](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/README.md) |
| draw icons, charts and maps | [SVG](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/svg/README.md) |
| share an app across a server | [Building UIs](dev-docs/CGUI_BUILDING_UIS.md) |
| find the right element | [Widgets](dev-docs/CGUI_WIDGETS.md) |
| add my own panel or language to the IDE | [Workbench extensions](dev-docs/CGUI_WORKBENCH_EXTENSIONS.md) |
| work on CrystalGUI itself | [`AGENTS.md`](AGENTS.md), the map of the code, and [Building](dev-docs/CGUI_BUILD.md) |

## License

CrystalGUI is free and open source, every line of it. You're free to use it in your own mods and applications, commercial or
not, to modify it, and to redistribute it. Modpacks can include it as they like.

It is licensed under the [LGPL-3.0-or-later](COPYING.LESSER), building on the [GPL-3.0](COPYING). Projects that use CrystalGUI
can carry any license of their own, and changes to CrystalGUI itself are shared under the same license. The libraries it
bundles are listed in [`THIRD-PARTY.md`](THIRD-PARTY.md).

Maven artifacts are hosted for free by [Cloudsmith](https://cloudsmith.com).
