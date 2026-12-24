---
title: The core ideas of SVG
description: What each core idea of SVG is for, which one does what you want to make, and where to start.
sidebar_position: 0
kind: overview
---

# The core ideas of SVG

<!-- remake: python tools/studio/studio.py take svg/core/README -->

In the [Introduction](../introduction/01-introduction-to-svg.md), you drew a potion, line by line. Then you want it in a round frame. And how long until it's ready? Could it glow? Each of those is one idea, and each idea has a lesson here.

Here's a potion that meets a few of them:

<p><img src="../../../images/svg/core/README/build-up.webp" alt="One potion in four steps. First the bottle on its own. Then it stands in front of a night sky that's cut to a gold hexagon. Then there's a ring round it that's seventy percent full, with the words moonlight tonic along its curve. In the last, the ring fills up and glows, and bubbles rise in the bottle" width="880"></p>

The last one is a single small file, with no stylesheet and no Java:

<details>
<summary>The last drawing in this picture</summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="-8 -8 216 216">
  <defs>
    <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#1d2b64"/>
      <stop offset="1" stop-color="#8a3f8f"/>
    </linearGradient>
    <linearGradient id="liquid" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ff7ac6"/>
      <stop offset="1" stop-color="#5b1fa8"/>
    </linearGradient>
    <clipPath id="six">
      <path d="M100 38 L154 69 V131 L100 162 L46 131 V69 Z"/>
    </clipPath>
    <path id="round" d="M10 100 A90 90 0 0 1 190 100"/>
    <filter id="light" x="-30%" y="-30%" width="160%" height="160%">
      <feGaussianBlur stdDeviation="5" result="soft"/>
      <feMerge>
        <feMergeNode in="soft"/>
        <feMergeNode in="soft"/>
        <feMergeNode in="SourceGraphic"/>
      </feMerge>
    </filter>
  </defs>

  <!-- the night behind it, cut to a hexagon -->
  <g clip-path="url(#six)">
    <rect x="40" y="30" width="120" height="140" fill="url(#sky)"/>
    <path d="M40 142 L74 104 L96 128 L126 92 L160 134 V170 H40 Z" fill="#141a3c"/>
    <circle cx="70" cy="66" r="1.8" fill="white"/>
    <circle cx="136" cy="72" r="1.8" fill="white"/>
    <circle cx="92" cy="52" r="1.4" fill="white"/>
  </g>
  <path d="M100 38 L154 69 V131 L100 162 L46 131 V69 Z" fill="none" stroke="#d9a93f" stroke-width="4"/>

  <!-- the ring, and the words round it -->
  <circle cx="100" cy="100" r="76" fill="none" stroke="#2c3448" stroke-width="9"/>
  <circle cx="100" cy="100" r="76" fill="none" transform="rotate(-90 100 100)" stroke="#ffb52e" stroke-width="9" stroke-linecap="round"
      pathLength="100" stroke-dasharray="0 100" filter="url(#light)">
    <animate attributeName="stroke-dasharray" values="0 100;100 100;100 100" keyTimes="0;0.8;1" dur="4s" repeatCount="indefinite"/>
  </circle>
  <text font-size="17" font-weight="bold" letter-spacing="2" fill="#f3e6c8" text-anchor="middle">
    <textPath href="#round" startOffset="50%">MOONLIGHT TONIC</textPath>
  </text>

  <!-- the potion -->
  <g transform="translate(58 50) scale(0.7)">
    <path d="M48 24 V42 A36 36 0 1 0 72 42 V24" fill="#cfe8ff" fill-opacity="0.15" stroke="#cfe8ff" stroke-width="5"/>
    <rect x="51" y="5" width="18" height="14" rx="3" fill="#b07a44"/>
    <rect x="42" y="16" width="36" height="9" rx="4" fill="#e8f4ff"/>
    <path d="M30 68 Q45 60 60 68 T90 68 A31 31 0 1 1 30 68" fill="url(#liquid)"/>
    <g fill="#ffd9f3">
      <circle cx="46" cy="92" r="4">
        <animate attributeName="cy" values="92;68" dur="2s" begin="0s" repeatCount="indefinite"/>
      </circle>
      <circle cx="74" cy="95" r="3.5">
        <animate attributeName="cy" values="95;71" dur="2s" begin="0s" repeatCount="indefinite"/>
      </circle>
      <circle cx="61" cy="98" r="3">
        <animate attributeName="cy" values="98;74" dur="2s" begin="0s" repeatCount="indefinite"/>
      </circle>
      <animate attributeName="opacity" values="0;1;1;0" dur="2s" repeatCount="indefinite"/>
    </g>
  </g>
</svg>
```

</details>

---

## Why you'd want it

Find what's on your mind, and go straight there:

| What you're thinking | Open |
|---|---|
| *My icon stays black, whatever I write* | [1. SVG and CSS](01-svg-and-css.md) |
| *There's nothing there, and no message either* | [2. Mistakes](02-mistakes.md) |
| *I've downloaded an icon, and it doesn't match the others* | [3. Downloaded drawings](03-downloaded-drawings.md) |
| *It's cut off at the edge, or it's tiny* | [4. viewBox](04-viewbox.md) |
| *I have a list of numbers, and I want to see them* | [5. Build a drawing in Java](05-build-in-java.md) |
| *It should go down when somebody gets hit* | [6. Change a drawing](06-change-a-drawing.md) |
| *I want people to click on that part* | [7. Clicks and pointing](07-clicks-and-pointing.md) |
| *I turned it, and it flew off* | [8. Groups and transforms](08-groups-and-transforms.md) |
| *I've copied this shape eleven times* | [9. Reuse](09-reuse.md) |
| *How far is it? Eighty percent?* | [10. Dashes](10-dashes.md) |
| *I need an arrow, and it has to point the right way* | [11. Markers](11-markers.md) |
| *Every piece has the whole rainbow, and I wanted one for all of them* | [12. Gradients and patterns](12-gradients-and-patterns.md) |
| *This photo should be round. Or a star* | [13. Holes and clipping](13-holes-and-clipping.md) |
| *It should fade out at the edge* | [14. Masks](14-masks.md) |
| *I want it to glow, or look like it's from the future* | [15. Filters](15-filters.md) |
| *It looks so flat* | [16. Noise and light](16-noise-and-light.md) |
| *The number's never quite in the middle* | [17. Text](17-text.md) |
| *I need a spinner, now* | [18. animate and set](18-animate-and-set.md) |
| *Something should fly along that line* | [19. Movement](19-movement.md) |
| *It moves, but it feels cheap* | [20. Speed](20-speed.md) |
| *This has to start when that's done* | [21. Timing](21-timing.md) |
| *Where on this curve is halfway?* | [22. Measuring](22-measuring.md) |

---

## Start here

**Finish the [Introduction](../introduction/01-introduction-to-svg.md) first.** These lessons use everything it teaches: shapes, paths, gradients, and a drawing on your page.

Each lesson has a small mod of its own that you copy, and leaves nothing behind that another one needs. So you can open them in any order. A few build on another's *idea*, and those say so under *What you need*.

**If you'd rather be told: 1, 2, 3, 6 and 7.** With those five, you can use anybody's icon, show your own numbers, and have people click on it. Come back for the others when you catch yourself thinking one of the lines above.

**Need a set of icons, and not an idea?** [The five guides](../README.md#draw-something-you-need-today) draw 25 of them, from a pause button to a treasure chest.

Want to try something of your own? [The drawing board](00-get-the-drawing-board.md) is an empty window with one drawing in it, for playing with any of these ideas.

---

## Get started

These four save you the most time. After them, no drawing will puzzle you for long.

<table>
<tr>
<td width="50%" valign="top"><b><a href="01-svg-and-css.md">1. SVG and CSS</a></b><br>Who decides what a drawing looks like. You'll give one icon button four looks.<br><br><a href="01-svg-and-css.md"><img src="../../../images/svg/core/01-svg-and-css/finished.webp" alt="An icon button that lights up as the pointer reaches it"></a></td>
<td width="50%" valign="top"><b><a href="02-mistakes.md">2. Mistakes</a></b><br>Three questions that find out why a drawing is blank. You'll mend a broken bell.<br><br><a href="02-mistakes.md"><img src="../../../images/svg/core/02-mistakes/opening.webp" alt="A drawing that shows nothing, and the bell that it should have been"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="03-downloaded-drawings.md">3. Downloaded drawings</a></b><br>You'll take five icons that don't match, and make a toolbar of them.<br><br><a href="03-downloaded-drawings.md"><img src="../../../images/svg/core/03-downloaded-drawings/opening.webp" alt="Three toolbars: one with five icons that don't match, and two where they do"></a></td>
<td width="50%" valign="top"><b><a href="04-viewbox.md">4. viewBox</a></b><br>Fit a drawing into any space. You'll use one map in three places.<br><br><a href="04-viewbox.md"><img src="../../../images/svg/core/04-viewbox/finished.webp" alt="One map in three places of different shapes"></a></td>
</tr>
</table>

---

## Draw with Java

For everything that depends on your own numbers, and on the people who use it.

<table>
<tr>
<td width="50%" valign="top"><b><a href="05-build-in-java.md">5. Build a drawing in Java</a></b><br>As many shapes as you have numbers. You'll make a bar chart.<br><br><a href="05-build-in-java.md"><img src="../../../images/svg/core/05-build-in-java/finished.webp" alt="A bar chart with a bar for each day"></a></td>
<td width="50%" valign="top"><b><a href="06-change-a-drawing.md">6. Change a drawing</a></b><br>While it's on the screen. You'll give a dragon a health bar.<br><br><a href="06-change-a-drawing.md"><img src="../../../images/svg/core/06-change-a-drawing/finished.webp" alt="A dragon whose health bar drops as it's hit"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="07-clicks-and-pointing.md">7. Clicks and pointing</a></b><br>You'll make a map whose lands light up, and bring you closer.<br><br><a href="07-clicks-and-pointing.md"><img src="../../../images/svg/core/07-clicks-and-pointing/finished.webp" alt="A map whose lands light up under the pointer"></a></td>
</tr>
</table>

---

## Build bigger drawings

When there are more than ten shapes, and you don't want to draw them all.

<table>
<tr>
<td width="50%" valign="top"><b><a href="08-groups-and-transforms.md">8. Groups and transforms</a></b><br>Move, turn and grow shapes together. You'll build a clock that tells the real time.<br><br><a href="08-groups-and-transforms.md"><img src="../../../images/svg/core/08-groups-and-transforms/finished.webp" alt="A night clock whose hands move"></a></td>
<td width="50%" valign="top"><b><a href="09-reuse.md">9. Reuse</a></b><br>Draw it once, use it everywhere. You'll build a skill tree.<br><br><a href="09-reuse.md"><img src="../../../images/svg/core/09-reuse/finished.webp" alt="A skill tree made of eleven copies of one node"></a></td>
</tr>
</table>

---

## Lines and fills

What an outline can do, and what can be inside it.

<table>
<tr>
<td width="50%" valign="top"><b><a href="10-dashes.md">10. Dashes</a></b><br>Show how much of a line is done. You'll make a ring that fills up.<br><br><a href="10-dashes.md"><img src="../../../images/svg/core/10-dashes/glow.webp" alt="A ring that fills up round a potion"></a></td>
<td width="50%" valign="top"><b><a href="11-markers.md">11. Markers</a></b><br>Arrows that always point the right way. You'll build a flow chart.<br><br><a href="11-markers.md"><img src="../../../images/svg/core/11-markers/finished.webp" alt="A chart of an order's way, with arrows between its steps"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="12-gradients-and-patterns.md">12. Gradients and patterns</a></b><br>Fill many shapes from one paint. You'll build an experience bar in ten pieces.<br><br><a href="12-gradients-and-patterns.md"><img src="../../../images/svg/core/12-gradients-and-patterns/finished.webp" alt="A level bar in ten pieces with one sweep of colour over all of them"></a></td>
</tr>
</table>

---

## Cut and fade

For when you want less of a picture.

<table>
<tr>
<td width="50%" valign="top"><b><a href="13-holes-and-clipping.md">13. Holes and clipping</a></b><br>Cut a picture to a shape. You'll put a portrait in a hexagon.<br><br><a href="13-holes-and-clipping.md"><img src="../../../images/svg/core/13-holes-and-clipping/finished.webp" alt="A portrait in a gold hexagon, with buttons of the same shape"></a></td>
<td width="50%" valign="top"><b><a href="14-masks.md">14. Masks</a></b><br>Fade part of a picture. You'll clear the fog off a map.<br><br><a href="14-masks.md"><img src="../../../images/svg/core/14-masks/finished.webp" alt="A map that appears with soft edges where somebody walks"></a></td>
</tr>
</table>

---

## Effects and words

The ones that make people ask how you did it.

<table>
<tr>
<td width="50%" valign="top"><b><a href="15-filters.md">15. Filters</a></b><br>Join small steps into an effect. You'll turn a person into a hologram.<br><br><a href="15-filters.md"><img src="../../../images/svg/core/15-filters/finished.webp" alt="A person on a call, as a flickering blue hologram"></a></td>
<td width="50%" valign="top"><b><a href="16-noise-and-light.md">16. Noise and light</a></b><br>Make a flat drawing look real. You'll make torn paper out of a rectangle.<br><br><a href="16-noise-and-light.md"><img src="../../../images/svg/core/16-noise-and-light/finished.webp" alt="Notes on a sheet of torn, crumpled paper"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="17-text.md">17. Text</a></b><br>Words in the exact middle, or round a curve. You'll make a rank badge.<br><br><a href="17-text.md"><img src="../../../images/svg/core/17-text/finished.webp" alt="A round badge with a number in it and words along its edge"></a></td>
</tr>
</table>

---

## Move by itself

Animation that's part of the drawing, so it goes wherever the file goes.

<table>
<tr>
<td width="50%" valign="top"><b><a href="18-animate-and-set.md">18. animate and set</a></b><br>You'll make a loading spinner in one small file.<br><br><a href="18-animate-and-set.md"><img src="../../../images/svg/core/18-animate-and-set/finished.webp" alt="A loading spinner that goes round until the work is done"></a></td>
<td width="50%" valign="top"><b><a href="19-movement.md">19. Movement</a></b><br>Turn, grow and follow a path. You'll build a radar.<br><br><a href="19-movement.md"><img src="../../../images/svg/core/19-movement/finished.webp" alt="A radar whose beam sweeps round while ships sail over it"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="20-speed.md">20. Speed</a></b><br>Decide how a movement feels. You'll drop a trophy, and it'll feel heavy.<br><br><a href="20-speed.md"><img src="../../../images/svg/core/20-speed/finished.webp" alt="A trophy that lands on a shelf with a shake and a flash"></a></td>
<td width="50%" valign="top"><b><a href="21-timing.md">21. Timing</a></b><br>Make one animation wait for another. You'll build a payment tick.<br><br><a href="21-timing.md"><img src="../../../images/svg/core/21-timing/finished.webp" alt="A pay button, and then a ring, a tick and a burst"></a></td>
</tr>
</table>

---

## Measure

The last one, and the cleverest.

<table>
<tr>
<td width="50%" valign="top"><b><a href="22-measuring.md">22. Measuring</a></b><br>Ask a drawing where things are. You'll drive a delivery along a winding road.<br><br><a href="22-measuring.md"><img src="../../../images/svg/core/22-measuring/finished.webp" alt="A car that drives along a winding road from stop to stop"></a></td>
</tr>
</table>

---

## Learn from real drawings

CrystalGUI draws its own icons with SVG: the bins, the bells, the arrows. There are 185, and each is a small file that you can open and read:

<p><img src="../../../images/css/reference/images/icons/in-use.webp" alt="Six pieces of UI made with CrystalGUI's icons: player controls, a toolbar with a red bin, three messages, a file list, a search box and a row of tabs" width="880"></p>

[CrystalGUI's icons](../../css/reference/images/icons.md) has a picture of every one. Their files are in [this folder](../../../core/src/main/resources/assets/crystalgui/ui/icons/), with the
same names. If a file opens as a picture, look for the button that shows its code, or open it in a text editor.

These seven are good ones to start with, the simplest first:

| Open | What you'll see in it | Where it's taught |
|---|---|---|
| [actions/add](../../../core/src/main/resources/assets/crystalgui/ui/icons/actions/add.svg) | a plus sign, made of two lines with round ends | [Straight lines](../introduction/04-straight-lines.md) |
| [meshes/cube](../../../core/src/main/resources/assets/crystalgui/ui/icons/meshes/cube.svg) | a cube that looks solid, though every line in it is flat | [Straight lines](../introduction/04-straight-lines.md) |
| [status/warning](../../../core/src/main/resources/assets/crystalgui/ui/icons/status/warning.svg) | two colours: the triangle takes your text's colour, and the mark on it is always white | [1. SVG and CSS](01-svg-and-css.md) |
| [actions/delete](../../../core/src/main/resources/assets/crystalgui/ui/icons/actions/delete.svg) | a whole bin from one path, with a line of the file for each part: handle, lid, body and bars | [Round lines](../introduction/06-round-lines.md) |
| [panels/notifications](../../../core/src/main/resources/assets/crystalgui/ui/icons/panels/notifications.svg) | a bell, whose two sides are the same curve, facing opposite ways | [Curves](../introduction/05-curves.md) |
| [apps/launcher](../../../core/src/main/resources/assets/crystalgui/ui/icons/apps/launcher.svg) | a gem cut into six flat pieces, and a shadow made by a filter | [15. Filters](15-filters.md) |
| [apps/vfx-lab](../../../core/src/main/resources/assets/crystalgui/ui/icons/apps/vfx-lab.svg) | a glowing ball made of gradients, with two rings tilted round it | [12. Gradients and patterns](12-gradients-and-patterns.md) |

**Try changing one.** Copy it onto [the drawing board](00-get-the-drawing-board.md), and take a line away to see what it drew. Most of them take the
colour of your text, so give `.drawing` a `color` in `drawing.css`, such as `gold`.

Some of the others, such as [actions/settings](../../../core/src/main/resources/assets/crystalgui/ui/icons/actions/settings.svg), are one very long path full of decimals. A drawing program saved those, so don't
worry if you can't follow the numbers. They aren't meant for people.

**Want to put a changed one in your own app?** Keep the comment with the copyright at the top of its file. [Who drew these icons](../../../core/src/main/resources/assets/crystalgui/ui/icons/ATTRIBUTION.md)
says whose each one is. To use one as it is, you don't need to copy it: write its name, as in `overlay: icon("crystalgui:actions/delete")`.

---

## When you only need to look something up

The lessons teach an idea from the start. To check how something is written, go to the [cheat-sheet](../reference/cheat-sheet.md). It has the same thing in the file, in CSS and in Java, side by side. For every value there is, go to its reference page:
[elements](../reference/elements.md), [shapes](../reference/shapes.md), [fill and stroke](../reference/fill-and-stroke.md), [gradients and patterns](../reference/gradients-and-patterns.md),
[clipping and masks](../reference/clipping-and-masks.md), [filters](../reference/filters.md), [text](../reference/text.md), [animation](../reference/animation.md), [interaction](../reference/interaction.md),
[files](../reference/files.md) and [Java](../reference/java.md). And if your drawings make the game slow, there's a page on [performance](../reference/performance.md).
