---
title: Tooltips
description: How long a tooltip waits before it shows, and how to style one with CSS.
sidebar_position: 13
kind: reference
---

# Tooltips

<!-- remake: python tools/studio/studio.py take css/reference/motion/tooltips -->

A tooltip is a small label that shows beside an element while a player points at it. It usually says what the element
does:

<p><img src="../../../../images/css/reference/motion/tooltips/tooltip.webp" alt="A clip of a button called Map. The mouse glides onto it, and a dark label saying Open the map fades in below it. The mouse leaves, and the label goes" width="450"></p>

You give an element its tooltip in Java:

```java
Button map = new Button("Map");
Tooltip.attach(map, "Open the map");
```

CSS then decides how it looks, with the type `tooltip`, and how long it waits before it shows, with
[tooltip-delay](#tooltip-delay).

**A tooltip isn't inside the element that it describes.** CrystalGUI adds it to your app's document, so that nothing
around the element can cut it off. That changes how you choose it:

- A selector such as `button tooltip` or `.toolbar tooltip` chooses nothing.
- To style one tooltip differently, give it a class in Java, then choose `tooltip.warning`:

  ```java
  Tooltip warning = Tooltip.attach(deleteButton, "This can't be undone");
  warning.addClass("warning");
  ```

- It doesn't inherit [color](../text/effects.md#color) or [font-family](../text/fonts.md#font-family) from the element.
  It does use the element's theme.

---

## The parts of a tooltip

A tooltip makes its own text, so choose each piece with [::part()](../../core/07-style-element-parts-with-part.md):

<p><img src="../../../../images/css/reference/motion/tooltips/parts.webp" alt="A tooltip with the words Open the map, then M, and a line under them saying Shows the places you've found. Each part has its own coloured outline. heading goes around the first row, which holds label and shortcut, and description goes around the line below" width="560"></p>

| Part | What it is | Java that fills it |
|---|---|---|
| `label` | the main words | `Tooltip.attach(map, "Open the map")` |
| `shortcut` | a key to press, beside the label | `tooltip.setShortcut("M")` |
| `heading` | the row that holds the label and the shortcut | |
| `description` | a longer line under them | `tooltip.setDescription("Shows the places you've found")` |
| `arrow` | a small point aimed at the element. There isn't one unless you ask | `tooltip.setArrow(true)` |

A tooltip's own [background](../images/backgrounds.md#background), [outline](../borders/outlines.md#outline),
[border-radius](../borders/borders-and-corners.md#border-radius) and [padding](../layout/spacing.md#padding) go in a
rule for `tooltip`. Its text's [color](../text/effects.md#color) and [font-size](../text/fonts.md#font-size) go in a
rule for a part, because CrystalGUI's default CSS rules already set them there.

<p><img src="../../../../images/css/reference/motion/tooltips/looks.webp" alt="Six tooltips saying Open the map. The first is dark grey, as CrystalGUI draws it. Then Minecraft's own: black with a thin purple frame, notched corners and pixel letters, a black one with a glowing blue frame, a purple to pink one with round corners, a gold pill, and a red one with gold lettering that has a dark outline" width="630"></p>

<details>
<summary>The CSS for these tooltips</summary>

The first one has none of this: it's CrystalGUI's own look. Every label has `font-size: 20px`, except the last one's.

```css
/* Minecraft's own tooltip. 2px here is one of the game's pixels */
tooltip.minecraft {
    background: #100010f0;
    border: 2px solid #5000ff50;
    border-image: linear-gradient(#5000ff50, #28007f50) 2;     /* the purple frame, darker towards the bottom */
    box-shadow: 0 -2px 0 #100010f0, 0 2px 0 #100010f0,         /* one more pixel on each side, */
                -2px 0 0 #100010f0, 2px 0 0 #100010f0;         /* which leaves the corners notched */
    outline: none;
    border-radius: 0px;
    padding: 0px 4px;
}
tooltip.minecraft::part(label) {
    font-family: "Minecraft";
    font-size: 20px;                                           /* 2px for each of the font's pixels */
    color: #ffffff;
    text-shadow: 2px 2px 0 #3f3f3f;
}

tooltip.neon { background: #0d0f1a; outline: 2px solid #5ad7ff; box-shadow: 0 0 18px #5ad7ff; }
tooltip.neon::part(label) { color: #cfefff; }

tooltip.dusk { background: linear-gradient(135deg, #4b2a8e, #c2447a); outline: none; border-radius: 16px; }

tooltip.pill { background: #d9a93f; outline: none; border-radius: 100px; padding-left: 22px; padding-right: 22px; }
tooltip.pill::part(label) { color: #2b1d0c; }

tooltip.gilded { background: #8c2f3a; outline: 2px solid #d9a93f; }
tooltip.gilded::part(label) {
    font-size: 24px;
    fill-image: linear-gradient(#fff3a0, #d9822b);
    stroke: #240a08;
    stroke-width: 1.5px;
    stroke-align: outset;
}
```

</details>

---

## tooltip-delay

Sets how long a player has to point at an element before its tooltip shows.

<img src="../../../../images/css/reference/motion/tooltips/tooltip-delay.webp" alt="A clip of three buttons. The mouse glides onto each at the same moment. With a delay of 0s, the tooltip shows at once. With 0.5s, it shows after half a second. With 1.5s, after a second and a half. The mouse then glides away, and every tooltip goes" width="720">

```css
tooltip {
    tooltip-delay: 0.5s;
}
```

Every tooltip now waits half a second. A player who moves across a row of buttons no longer sees a tooltip for each one.

**Values**

A time, `0s` or more, in seconds (`s`) or milliseconds (`ms`). **Always include the unit,** even for `0s`: CrystalGUI
skips a plain number.

| Value | What it does | Try |
|---|---|---|
| `0s` | the tooltip shows as soon as the player points at the element | `tooltip-delay: 0s` |
| A longer time | the tooltip shows after that long | `tooltip-delay: 500ms` |

**How it combines:**

- **Write it in a rule that chooses the tooltip,** not the element it describes. On the element, it does nothing.
- **`tooltip.setDelay(1)` in Java wins over your CSS rules,** unless a rule uses `!important`.
- **The wait starts when the pointer arrives.** Moving around on the element doesn't start it again, but leaving the
  element cancels it.
- **There's no wait before a tooltip goes.** It goes as soon as the pointer leaves.
- **Pressing the element hides its tooltip** until the pointer leaves and comes back. No tooltip shows while a player
  is dragging.

**Default:** `0s` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## interest-delay

How long the pointer waits before a tooltip shows, and how long the tooltip stays after it leaves. Unlike
[tooltip-delay](#tooltip-delay), you set it on the element that has the tooltip:

```css
button.help {
    interest-delay: 0s 400ms;
}
```

The tooltip shows as soon as the pointer reaches the button, and stays for 400 milliseconds after it leaves. Moving
back before then keeps it up.

| Value | What it does | Try |
|---|---|---|
| two times | the wait before it shows, then how long it stays | `interest-delay: 0s 400ms` |
| one time | both | `interest-delay: 200ms` |
| `normal` | the tooltip's own delay, and gone at once | `interest-delay: normal` |

`interest-delay-start` and `interest-delay-end` set one end each.

- **Pressing the element still hides the tooltip at once.**

**Default:** `normal` · **Inherited:** no · **Animates:** no

---

## Place a box beside another

CSS can put one element beside another without knowing where that one is. This is called **anchor positioning**. You
give the element to follow, the **anchor**, a name starting with two hyphens, and tell the other element which side of
it to go. If the anchor moves, or scrolls, the other element goes with it.

```java
UIElement map = new UIElement().addClass("map");
UIElement tip = new UIElement().addClass("tip");
board.append(map);
board.append(tip);
```

```css
.map {
    anchor-name: --map;
}
.tip {
    position: absolute;
    position-anchor: --map;
    position-area: top;
}
```

The tip is above the button, centred on it.

- **The element that moves needs `position: absolute`,** unless it's a popup that's already above everything else.
- **It keeps the size it would have had.** Only where it goes changes.
- **A margin is the gap** between it and its anchor.

### position-area

Which part of the space around the anchor the element goes in. The anchor's edges split that space into three columns
and three rows:

<p><img src="../../../../images/css/reference/motion/tooltips/position-area.webp" alt="Nine pictures of a brown button called Map, with a small gold tip in a different place around it in each: the corners, the sides, and over its middle" width="724"></p>

Two words choose a column and a row, in either order. One word, such as `top`, takes the whole of the other direction,
so the element is centred.

A word that starts with `span-` covers the middle and one side, which lines up one edge with the anchor's:

<p><img src="../../../../images/css/reference/motion/tooltips/position-area-span.webp" alt="Four pictures of the tip: below the button with their left edges lined up; below with right edges lined up; right of it with top edges lined up; and left of it with bottom edges lined up" width="480"></p>

### position-try-fallbacks

Other places to try when the element would go off the screen. They're tried in order, and the first that fits is used:

```css
.tip {
    position-area: top;
    position-try-fallbacks: flip-block, right, left;
}
```

| Value | What it tries | Try |
|---|---|---|
| `flip-block` | the same place on the other side, up for down. Its margin flips too | `position-try-fallbacks: flip-block` |
| `flip-inline` | the other side, left for right | `position-try-fallbacks: flip-inline` |
| `flip-start` | swaps the directions, so below becomes right of | `position-try-fallbacks: flip-start` |
| a `position-area` | that place | `position-try-fallbacks: right, left` |
| the name of a `@position-try` rule | that rule's place and margin, and flipped too if you add a flip | `position-try-fallbacks: --under-with-room` |

`position-try-order: most-height` takes the one with the most room instead of the first (`most-width` for across).
`position-try` writes the order and the fallbacks together, such as `position-try: most-height flip-block`.

A `@position-try` rule is a fallback you name yourself. This one puts the tip underneath, with `8px` of space:

```css
@position-try --under-with-room {
    position-area: bottom;
    margin-top: 8px;
}

.tip {
    position-area: top;
    position-try-fallbacks: --under-with-room, left;
}
```

It takes `position-area`, [margin](../layout/spacing.md#margin) and the four margin sides, in pixels. What it leaves out stays as the element has
it. It can't change the element's size.

### position-visibility

| Value | When the element isn't shown |
|---|---|
| `anchors-visible` | while its anchor is scrolled out of sight. This is the default |
| `no-overflow` | while it doesn't fit anywhere it may go |
| `anchor-valid` | while [position-anchor](#place-a-box-beside-another) names an anchor that isn't there |
| `always` | never |

You can list more than one, such as `anchors-visible no-overflow`.

### anchor-scope

Two cards with the same anchor name inside would each find the last one. `anchor-scope: --map` on each card keeps its
anchor to its own card, and `anchor-scope: all` does that for every name inside.

**Default:** `position-area: none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

