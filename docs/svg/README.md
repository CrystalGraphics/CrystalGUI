---
title: "SVG: draw pictures with text"
description: What an SVG is, when to use one instead of a PNG or plain CSS, and which page to open for what you're making.
sidebar_position: 1
kind: overview
---

# SVG: draw pictures with text

<!-- remake: python tools/studio/studio.py take svg/README -->

An **SVG** is a picture that you write instead of paint. It's a list of shapes, such as *"a big gold circle here, a smaller,
darker one on top of it"*, and CrystalGUI draws the picture by following the list. This is a whole one:

<table>
<tr>
<td valign="top">

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <circle cx="60" cy="60" r="50" fill="gold"/>
  <circle cx="60" cy="60" r="40" fill="goldenrod"/>
  <rect x="52" y="34" width="16" height="52" fill="gold"/>
</svg>
```

</td>
<td width="34%"><img src="../../images/svg/README/coin.webp" alt="A gold coin with a darker middle and a gold bar down the centre of it"></td>
</tr>
</table>

Three lines, three shapes: a gold circle, a darker one, and a bar. The numbers say where each one goes and how big it is. You don't
have to understand them yet. The first lesson below takes them one at a time.

Because it's a list of shapes and not a grid of pixels, one drawing can do what would take a whole folder of PNGs:

<p><img src="../../images/svg/README/made.webp" alt="One potion bottle in three cards. Any size: tiny, small and big, all with sharp edges. Any colour: pink, blue and green liquid. Alive: bubbles rise, the liquid rocks, a heart beats, and the bottle glows when the pointer reaches it" width="880"></p>

There's one potion file in that picture, and nobody drew a second version of it. CSS did the rest.

---

## Why you'd want it

| You're making | Use |
|---|---|
| an icon that has to be sharp at every size | an SVG |
| a picture whose colours follow your theme, or change when a player points at it | an SVG |
| a dial, a ring, a chart, a map with places to click | an SVG |
| something small that moves, such as a loading ring | an SVG |
| pixel art, or anything that has to look like Minecraft's own items | a PNG. [Images](../css/reference/images/backgrounds.md) shows how to use one |
| a screenshot, or a detailed painting | a PNG |
| a panel with a border, round corners or a gradient | plain CSS. It does all three without a drawing |

You don't need a drawing program. You can write an SVG by hand, and the lessons below show you how. If you already have
one, such as an icon you've downloaded, it's a text file like any other: put it in your mod's `assets`, and use it wherever
CSS takes a picture.

---

## Start here

**New to SVG?** These nine pages draw the potion in the picture above, one line at a time, from an empty sheet of paper to
a bottle that bubbles. You don't need to know any HTML or XML. They carry on from the quest panel in
[Introduction to CSS](../css/introduction/01-introduction-to-css.md), so do that first. Each one needs the one before it:

<table>
<tr>
<td width="50%" valign="top"><b><a href="introduction/01-introduction-to-svg.md">1. Introduction to SVG</a></b><br>What an SVG is, and how to read one, even if you've never seen anything like it.<br><br><a href="introduction/01-introduction-to-svg.md"><img src="../../images/svg/introduction/01-introduction-to-svg/circle-map.webp" alt="A purple circle on squared paper, with the numbers that say where it is"></a></td>
<td width="50%" valign="top"><b><a href="introduction/02-your-first-circle.md">2. Your first circle</a></b><br>A drawing board in the game, one circle, and what each of its numbers does.<br><br><a href="introduction/02-your-first-circle.md"><img src="../../images/svg/introduction/02-your-first-circle/moved-down.webp" alt="The drawing board with one purple circle on it"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="introduction/03-simple-shapes.md">3. Simple shapes</a></b><br>Bubbles, a neck and a cork, and which shape goes in front.<br><br><a href="introduction/03-simple-shapes.md"><img src="../../images/svg/introduction/03-simple-shapes/shine.webp" alt="A flat bottle made of circles, rectangles and a line"></a></td>
<td width="50%" valign="top"><b><a href="introduction/04-straight-lines.md">4. Straight lines</a></b><br>A pen that goes from corner to corner, and a gold sparkle.<br><br><a href="introduction/04-straight-lines.md"><img src="../../images/svg/introduction/04-straight-lines/sparkle.webp" alt="The bottle with a gold star beside it"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="introduction/05-curves.md">5. Curves</a></b><br>A magnet that bends a line, a wave, and a heart.<br><br><a href="introduction/05-curves.md"><img src="../../images/svg/introduction/05-curves/heart-moved.webp" alt="The bottle with a wave across it and a heart in the middle"></a></td>
<td width="50%" valign="top"><b><a href="introduction/06-round-lines.md">6. Round lines</a></b><br>The glass, drawn with one line, and the potion poured into it.<br><br><a href="introduction/06-round-lines.md"><img src="../../images/svg/introduction/06-round-lines/liquid.webp" alt="A see-through glass bottle with purple liquid and a heart in it"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="introduction/07-colours-and-gradients.md">7. Colours and gradients</a></b><br>Glass you can see through, shaded liquid and a glow.<br><br><a href="introduction/07-colours-and-gradients.md"><img src="../../images/svg/introduction/07-colours-and-gradients/glow.webp" alt="The same bottle with shading and a purple glow"></a></td>
<td width="50%" valign="top"><b><a href="introduction/08-put-it-on-your-page.md">8. Put it on your page</a></b><br>Your stylesheet lights the potion up when a player points at it.<br><br><a href="introduction/08-put-it-on-your-page.md"><img src="../../images/svg/introduction/08-put-it-on-your-page/smooth.webp" alt="The potion lights up as the pointer reaches it"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="introduction/09-animate-it.md">9. Animate it</a></b><br>Bubbles rise, the liquid rocks and the heart beats.<br><br><a href="introduction/09-animate-it.md"><img src="../../images/svg/introduction/09-animate-it/heart-beats.webp" alt="The potion with rising bubbles, rocking liquid and a beating heart"></a></td>
<td></td>
</tr>
</table>

**Only want an icon?** CrystalGUI comes with [185 of them](../css/reference/images/icons.md), and that page has a picture of each. If you have one of
your own, [Files](reference/files.md) says where to put it. [Icons](../css/styling/icons.md) shows how to colour either kind to match your text.

---

## Then learn the rest, one idea at a time

Once you've drawn the potion, these 22 lessons show you everything else. You can open them in any order. Each one builds something you could put
in your own app or game: a toolbar, a bar chart, a map to click, a loading spinner, a hologram.

<p><a href="core/README.md"><img src="../../images/svg/core/README/build-up.webp" alt="One potion in four steps. First the bottle on its own. Then it stands in front of a night sky that's cut to a gold hexagon. Then there's a ring round it that's seventy percent full, with the words moonlight tonic along its curve. In the last, the ring fills up and glows, and bubbles rise in the bottle" width="880"></a></p>

[The core ideas of SVG](core/README.md) has them all, and a list to find the one you need by what's bothering you. A few that people want first:

| You want | Open |
|---|---|
| your own icons, in your own colours | [3. Downloaded drawings](core/03-downloaded-drawings.md) |
| a chart of your numbers | [5. Build a drawing in Java](core/05-build-in-java.md) |
| a bar or a ring that fills up | [6. Change a drawing](core/06-change-a-drawing.md) or [10. Dashes](core/10-dashes.md) |
| a map, or anything else with parts to click | [7. Clicks and pointing](core/07-clicks-and-pointing.md) |
| a spinner while something loads | [18. animate and set](core/18-animate-and-set.md) |

---

## Draw something you need today

Each of these five guides draws one family of icons, and puts them to work in a small app. They go from two rectangles to a download button that waits for real progress, but
you can open them in any order. You only need the [Introduction](introduction/01-introduction-to-svg.md) first:

<table>
<tr>
<td width="50%" valign="top"><b><a href="guides/01-tool-icons.md">1. Tool icons</a></b><br>Play, pause, search, copy and delete, for a toolbar or a list. Then a house, a person and a back arrow.<br><br><a href="guides/01-tool-icons.md"><img src="../../images/svg/guides/01-tool-icons/five.webp" alt="Five thin white icons on squared paper"></a></td>
<td width="50%" valign="top"><b><a href="guides/02-status-icons.md">2. Status icons</a></b><br>A tick, an error, info, a warning, and a bell with a red dot.<br><br><a href="guides/02-status-icons.md"><img src="../../images/svg/guides/02-status-icons/five.webp" alt="Four round and triangular icons in colour, and a bell"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="guides/03-game-rewards.md">3. Game rewards</a></b><br>A coin, a key, a gem, a shield and a chest that look solid.<br><br><a href="guides/03-game-rewards.md"><img src="../../images/svg/guides/03-game-rewards/five.webp" alt="A coin, a key, a gem, a shield and a treasure chest"></a></td>
<td width="50%" valign="top"><b><a href="guides/04-icons-that-change.md">4. Icons that change</a></b><br>A menu, an eye, a speaker, a battery and a sun, each with several states.<br><br><a href="guides/04-icons-that-change.md"><img src="../../images/svg/guides/04-icons-that-change/states.webp" alt="The five icons in all of their states"></a></td>
</tr>
<tr>
<td colspan="2" valign="top"><b><a href="guides/05-animated-icons.md">5. Animated icons</a></b><br>A live dot, music bars, a bell, copy and download.<br><br><a href="guides/05-animated-icons.md"><img src="../../images/svg/guides/05-animated-icons/download.webp" alt="The five stages of a download icon" width="100%"></a><br><br><a href="guides/05-animated-icons.md"><img src="../../images/svg/guides/05-animated-icons/downloading.webp" alt="A clip of the download icon: the arrow drops into its tray, the tray fills with green, and a tick is drawn" width="40%"></a><a href="guides/05-animated-icons.md"><img src="../../images/svg/guides/05-animated-icons/used.webp" alt="A clip of a small radio app where all five move: the dot pulses, the bars bounce, copy turns into a tick, a song downloads, and the bell rings" width="60%"></a></td>
</tr>
</table>

---

## Read real drawings

A good way to get better at SVG is to read drawings that already work. CrystalGUI draws all its own icons with SVG, and you can open every one of them:

<p><img src="../../images/css/reference/images/icons/in-use.webp" alt="Six pieces of UI made with CrystalGUI's icons: player controls, a toolbar with a red bin, three messages, a file list, a search box and a row of tabs" width="880"></p>

- **To see them all,** open [CrystalGUI's icons](../css/reference/images/icons.md). Each has its picture, and the name that uses it in your own app.
- **To read how one is drawn,** open its file in [the icons' folder](../../core/src/main/resources/assets/crystalgui/ui/icons/). `actions/delete` on that page is
  [delete.svg](../../core/src/main/resources/assets/crystalgui/ui/icons/actions/delete.svg) in the folder `actions`.
- **Not sure where to begin?** [Learn from real drawings](core/README.md#learn-from-real-drawings) has seven to start with, and what each one can teach you.

---

## Look something up

**Know what you want, and only forgot how it's written?** The [cheat sheet](reference/cheat-sheet.md) has the same shape, colour, move or
animation in the file, in CSS and in Java, side by side.

Once you know your way round, these pages have every shape, every property and every value:

<table>
<tr>
<td width="50%" valign="top"><b><a href="reference/elements.md">Elements</a></b><br>Groups, copies, moves and turns, and a list of every element there is.<br><br><a href="reference/elements.md"><img src="../../images/svg/reference/elements/made.webp" alt="Examples from the elements page"></a></td>
<td width="50%" valign="top"><b><a href="reference/shapes.md">Shapes</a></b><br>Circles, rectangles, lines and paths, and the CSS that moves and reshapes them.<br><br><a href="reference/shapes.md"><img src="../../images/svg/reference/shapes/kinds.webp" alt="Examples from the shapes page"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="reference/fill-and-stroke.md">Fill and stroke</a></b><br>Colours, holes, dashes, round ends and arrowheads.<br><br><a href="reference/fill-and-stroke.md"><img src="../../images/svg/reference/fill-and-stroke/looks.webp" alt="Examples from the fill and stroke page"></a></td>
<td width="50%" valign="top"><b><a href="reference/gradients-and-patterns.md">Gradients and patterns</a></b><br>Colours that blend, and small drawings that repeat.<br><br><a href="reference/gradients-and-patterns.md"><img src="../../images/svg/reference/gradients-and-patterns/made.webp" alt="Examples from the gradients and patterns page"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="reference/clipping-and-masks.md">Clipping and masks</a></b><br>Cut a drawing to a shape, or fade part of it out. It works on your panels too.<br><br><a href="reference/clipping-and-masks.md"><img src="../../images/svg/reference/clipping-and-masks/made.webp" alt="Examples from the clipping and masks page"></a></td>
<td width="50%" valign="top"><b><a href="reference/filters.md">Filters</a></b><br>Glows, light, smoke, water and metal, made from small steps.<br><br><a href="reference/filters.md"><img src="../../images/svg/reference/filters/made.webp" alt="Examples from the filters page"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="reference/text.md">Text</a></b><br>Words in a drawing, lined up on a point or bent along a curve.<br><br><a href="reference/text.md"><img src="../../images/svg/reference/text/made.webp" alt="Examples from the text page"></a></td>
<td width="50%" valign="top"><b><a href="reference/animation.md">Animation</a></b><br>Everything that can move, and animations that are part of the file.<br><br><a href="reference/animation.md"><img src="../../images/svg/reference/animation/made.webp" alt="Examples from the animation page"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="reference/interaction.md">Interaction</a></b><br>Shapes that players can point at, click, and reach with the keyboard.<br><br><a href="reference/interaction.md"><img src="../../images/svg/reference/interaction/made.webp" alt="Examples from the interaction page"></a></td>
<td width="50%" valign="top"><b><a href="reference/files.md">Files</a></b><br>.svg files: where they go, how they fit, and several pictures in one file.<br><br><a href="reference/files.md"><img src="../../images/svg/reference/files/made.webp" alt="Examples from the files page"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="reference/java.md">Java</a></b><br>Build a drawing from your game's own numbers, such as a chart or a compass.<br><br><a href="reference/java.md"><img src="../../images/svg/reference/java/prices.webp" alt="A chart from the Java page"></a></td>
<td width="50%" valign="top"><b><a href="reference/performance.md">Performance</a></b><br>What makes a drawing slow, measured, and how to keep yours fast.<br><br><a href="reference/performance.md"><img src="../../images/svg/reference/performance/costs.webp" alt="A picture from the performance page"></a></td>
</tr>
</table>
