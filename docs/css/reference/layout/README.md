---
title: "Layout: put things where you want them"
description: What layout is, which page to open for what you're making, and the fixes for the usual problems.
sidebar_position: 1
kind: reference
---

# Layout: put things where you want them

<!-- remake: python tools/studio/studio.py take css/reference/layout/README -->

You've made a bag screen in Java: a title, a close button and six items. You run it, and everything is piled up in one
column in the top corner. Nothing is wrong. **You just haven't said where anything goes yet, and saying that is layout.**

Here's that screen getting fixed, one idea at a time:

<p><img src="../../../../images/css/reference/layout/README/build-up.webp" alt="One bag screen in four steps. First a title, a close button and six items piled in a column. Then flexbox puts the title and close button at two ends of a row. Then grid puts the items in three columns of slots. Then position pins a green 3 on the corner of the potion" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

The last one, which has everything the other three have:

```css
.bag {
    width: 236px;
    padding: 10px;
    border-radius: 18px; background: #1d2431;
}
.title { font-size: 18px; font-weight: bold; }
.x { border-radius: 9px; background: #e05252; }
.x text { font-size: 13px; }
.s text { font-size: 17px; }
.head {
    flex-direction: row; align-items: center; justify-content: space-between;
    margin-bottom: 10px;
}
.x {
    width: 30px; height: 30px;
    align-items: center; justify-content: center;
}
.s text { font-size: 15px; }
.slots {
    display: grid; grid-template-columns: 1fr 1fr 1fr; grid-auto-rows: 66px; gap: 8px;
}
.s {
    align-items: center; justify-content: center;
    border-radius: 13px; background: #3b475c;
}
.s text { font-size: 37px; }
.pot {
    position: relative;
    border: 3px solid #d9a93f; background: #4a3f22;
}
.n {
    position: absolute; right: -9px; top: -10px;
    width: 28px; height: 28px;
    align-items: center; justify-content: center;
    border-radius: 50%; background-color: #3f8f5f; color: #ffffff;
}
.n text { font-size: 16px; font-weight: bold; }
```

</details>

That's nearly all of layout, and it's the same three questions for every screen you'll ever make:

1. **Is it a line of things?** The title and its close button are. That's [flexbox](basics/flexbox.md).
2. **Is it rows *and* columns?** The slots are. That's a [grid](basics/grid.md).
3. **Is it stuck on top of something else?** The little 3 is. That's [position](positioning/position.md).

Do it from the outside in: lay out the screen, then each panel on it, then what's in each panel.

---

## What are you trying to make?

| I want | Open |
|---|---|
| buttons stacked in a menu | [flexbox](basics/flexbox.md) |
| things side by side | [flex-direction](basics/flexbox.md#flex-direction) |
| something in the dead centre | [justify-content](basics/flexbox.md#justify-content) and [align-items](basics/flexbox.md#align-items) |
| one thing to take all the room that's left | [flex-grow](basics/flexbox.md#flex-grow) |
| room between things | [gap](basics/flexbox.md#gap) |
| room between a panel's edge and its text | [padding](basics/spacing.md#padding) |
| an inventory | [grid](basics/grid.md) |
| a perfect square, or a 16:9 screenshot | [aspect-ratio](basics/size.md#aspect-ratio) |
| a red number on the corner of an icon | [position](positioning/position.md) |
| a tooltip beside whatever it's about | [anchor positioning](positioning/anchor-positioning.md) |
| a popup in front of everything | [stacking](positioning/stacking.md) |
| a chat you can scroll | [scrolling](scrolling/scrolling.md) |
| a skin picker | [scroll snapping](scrolling/scroll-snapping.md) or a [carousel](scrolling/carousels.md) |
| a scoreboard | [tables](flow/tables.md) |
| one red word in a sentence | [inline text](flow/inline-and-floats.md) |
| a portrait with dialogue wrapping round it | [float](flow/inline-and-floats.md) |
| quest objectives with ticks | [lists](flow/lists.md) |
| a book with two pages | [columns](flow/columns.md) |
| a wall of screenshots | [grid lanes](basics/grid-lanes.md) |
| thin lines between rows | [gap rules](basics/gap-rules.md) |
| a menu that's gone until it's opened | [display: none](basics/display-and-visibility.md#display) |

---

## The basics

Read these first, roughly in this order. Size, spacing and flexbox alone will get you through most of a mod's UI.

<table>
<tr>
<td width="50%" valign="top"><b><a href="basics/size.md">Size</a></b><br>How wide and tall something is, and how small or big it's allowed to get.<br><br><a href="basics/size.md"><img src="../../../../images/css/reference/layout/basics/size/make.webp" alt="Examples from the Size page"></a></td>
<td width="50%" valign="top"><b><a href="basics/spacing.md">Spacing</a></b><br>Padding, margin and gap: the room inside an element and around it.<br><br><a href="basics/spacing.md"><img src="../../../../images/css/reference/layout/basics/spacing/make.webp" alt="Examples from the Spacing page"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="basics/display-and-visibility.md">Display and visibility</a></b><br>How an element arranges its contents, and how to hide it.<br><br><a href="basics/display-and-visibility.md"><img src="../../../../images/css/reference/layout/basics/display-and-visibility/make.webp" alt="Examples from the Display and visibility page"></a></td>
<td width="50%" valign="top"><b><a href="basics/flexbox.md">Flexbox</a></b><br>A line of things, across or down. Menus, hotbars, toolbars, rows.<br><br><a href="basics/flexbox.md"><img src="../../../../images/css/reference/layout/basics/flexbox/make.webp" alt="Examples from the Flexbox page"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="basics/grid.md">Grid</a></b><br>Columns and rows at once. Inventories, shops, whole screens.<br><br><a href="basics/grid.md"><img src="../../../../images/css/reference/layout/basics/grid/make.webp" alt="Examples from the Grid page"></a></td>
<td width="50%" valign="top"><b><a href="basics/grid-lanes.md">Grid lanes</a></b><br>Cards of different heights, packed together with no holes.<br><br><a href="basics/grid-lanes.md"><img src="../../../../images/css/reference/layout/basics/grid-lanes/make.webp" alt="Examples from the Grid lanes page"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="basics/gap-rules.md">Gap rules</a></b><br>Divider lines between rows and columns, with no extra elements.<br><br><a href="basics/gap-rules.md"><img src="../../../../images/css/reference/layout/basics/gap-rules/make.webp" alt="Examples from the Gap rules page"></a></td>
</tr>
</table>

---

## Flow

For content that reads: sentences, pages, lists and records.

<table>
<tr>
<td width="50%" valign="top"><b><a href="flow/inline-and-floats.md">Inline and floats</a></b><br>Change colour halfway through a sentence, and wrap text round a picture.<br><br><a href="flow/inline-and-floats.md"><img src="../../../../images/css/reference/layout/flow/inline-and-floats/make.webp" alt="Examples from the Inline and floats page"></a></td>
<td width="50%" valign="top"><b><a href="flow/columns.md">Columns</a></b><br>Text or tiles split into columns, like the pages of a book.<br><br><a href="flow/columns.md"><img src="../../../../images/css/reference/layout/flow/columns/make.webp" alt="Examples from the Columns page"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="flow/lists.md">Lists</a></b><br>Bullets and numbers in front of things, or ticks, or medals.<br><br><a href="flow/lists.md"><img src="../../../../images/css/reference/layout/flow/lists/make.webp" alt="Examples from the Lists page"></a></td>
<td width="50%" valign="top"><b><a href="flow/tables.md">Tables</a></b><br>Rows of records whose columns line up by themselves.<br><br><a href="flow/tables.md"><img src="../../../../images/css/reference/layout/flow/tables/make.webp" alt="Examples from the Tables page"></a></td>
</tr>
</table>

---

## Positioning

For things that don't wait their turn in the line.

<table>
<tr>
<td width="50%" valign="top"><b><a href="positioning/position.md">Position</a></b><br>Take an element out of the line and pin it where you like.<br><br><a href="positioning/position.md"><img src="../../../../images/css/reference/layout/positioning/position/make.webp" alt="Examples from the Position page"></a></td>
<td width="50%" valign="top"><b><a href="positioning/stacking.md">Stacking</a></b><br>Which element is on top, and why z-index sometimes does nothing.<br><br><a href="positioning/stacking.md"><img src="../../../../images/css/reference/layout/positioning/stacking/make.webp" alt="Examples from the Stacking page"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="positioning/anchor-positioning.md">Anchor positioning</a></b><br>Stick an element to another one, wherever that one goes.<br><br><a href="positioning/anchor-positioning.md"><img src="../../../../images/css/reference/layout/positioning/anchor-positioning/overview.webp" alt="Examples from the Anchor positioning page"></a></td>
</tr>
</table>

---

## Scrolling

For when it doesn't all fit.

<table>
<tr>
<td width="50%" valign="top"><b><a href="scrolling/scrolling.md">Scrolling</a></b><br>More content than room: the ScrollerView and its scrollbar.<br><br><a href="scrolling/scrolling.md"><img src="../../../../images/css/reference/layout/scrolling/scrolling/make.webp" alt="Examples from the Scrolling page"></a></td>
<td width="50%" valign="top"><b><a href="scrolling/scroll-snapping.md">Scroll snapping</a></b><br>Make a list always stop on a whole item.<br><br><a href="scrolling/scroll-snapping.md"><img src="../../../../images/css/reference/layout/scrolling/scroll-snapping/make.webp" alt="Examples from the Scroll snapping page"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="scrolling/carousels.md">Carousels</a></b><br>One slide at a time, with dots and arrows CSS makes for you.<br><br><a href="scrolling/carousels.md"><img src="../../../../images/css/reference/layout/scrolling/carousels/make.webp" alt="Examples from the Carousels page"></a></td>
</tr>
</table>

---

## Why is it doing that?

The things that catch nearly everyone, especially if you know CSS from a website.

| What you see | Why | Try |
|---|---|---|
| everything is stacked in a column | a container lays its elements out from top to bottom until you say otherwise | [flex-direction: row](basics/flexbox.md#flex-direction) |
| a row is running off the side | elements don't shrink to fit here, unlike on the web | [flex-shrink: 1](basics/flexbox.md#flex-shrink), or [flex-wrap: wrap](basics/flexbox.md#flex-wrap) |
| an element won't fill the space it's in | being allowed to grow is something you turn on | [flex-grow: 1](basics/flexbox.md#flex-grow) |
| `height: 50%` does nothing | it's half of the container's height, and the container doesn't have one yet | give the container a [height](basics/size.md#height) |
| `z-index: 999` and it's *still* behind | it's inside something that's behind, and it can't get out | [stacking contexts](positioning/stacking.md#stacking-contexts) |
| `overflow: auto` and the wheel does nothing | CSS alone doesn't make an element scroll here | put it in a [ScrollerView](scrolling/scrolling.md) |
| a badge is in the corner of the wrong thing | it's placed against the element it's inside in your Java | append it to the thing it belongs to: [position](positioning/position.md) |
| a button under a decoration won't click | the decoration is taking the click | [pointer-events: none](../player-interaction.md#pointer-events) |

Clicking, resizing and Tab order aren't layout, so they're on [Player interaction](../player-interaction.md).
