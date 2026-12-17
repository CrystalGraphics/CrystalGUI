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
[border-radius](../borders/borders-and-corners.md#border-radius) and [padding](../layout/basics/spacing.md#padding) go in a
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

tooltip.neon {
    background: #0d0f1a; outline: 2px solid #5ad7ff; box-shadow: 0 0 18px #5ad7ff;
}
tooltip.neon::part(label) { color: #cfefff; }

tooltip.dusk {
    background: linear-gradient(135deg, #4b2a8e, #c2447a); outline: none; border-radius: 16px;
}

tooltip.pill {
    padding-left: 22px; padding-right: 22px;
    background: #d9a93f; outline: none; border-radius: 100px;
}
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

**Values**

| Value | What it does | Try |
|---|---|---|
| two times | the wait before it shows, then how long it stays | `interest-delay: 0s 400ms` |
| one time | both | `interest-delay: 200ms` |
| `normal` | the tooltip's own delay, and gone at once | `interest-delay: normal` |

<a id="interest-delay-start"></a><a id="interest-delay-end"></a>`interest-delay-start` and `interest-delay-end` set one end each.

**How it combines:**

- **It wins over [tooltip-delay](#tooltip-delay)** for this element's tooltip. With `normal`, the tooltip's own
  `tooltip-delay` is used.
- **Pressing the element still hides the tooltip at once.**

**Default:** `normal` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## Place a tooltip of your own beside an element

A tooltip places itself. But sometimes you want one that stays up, such as a *New!* hint over the **Map** button until
the player has opened the map. That's an ordinary element, and CSS can put it beside the button wherever the button is.
This is called **anchor positioning**.

You make both elements in Java:

```java
Button map = new Button("Map");
map.addClass("map");
UIElement hint = new UIElement();
hint.addClass("hint");
hint.append(new UIText("New!"));
board.append(map);
board.append(hint);
```

Then CSS gives the button a name, which starts with two hyphens, and tells the hint to go above the element with that
name:

```css
.map {
    anchor-name: --map;
}

.hint {
    position: absolute;
    position-anchor: --map;
    position-area: top;
    margin-bottom: 6px;
}
```

The hint is above the button, centred on it and `6px` clear of it. If the button moves or scrolls, the hint goes with it.

[position-area](../layout/positioning/anchor-positioning.md#position-area) chooses the side. Here it is with the hint in each place
around the button:

<p><img src="../../../../images/css/reference/motion/tooltips/position-area.webp" alt="Nine pictures of a brown button called Map, with a small gold tip in a different place around it in each: the corners, the sides, and over its middle" width="724"></p>

A word that starts with `span-` lines up one edge of the hint with one edge of the button:

<p><img src="../../../../images/css/reference/motion/tooltips/position-area-span.webp" alt="Four pictures of the tip: below the button with their left edges lined up; below with right edges lined up; right of it with top edges lined up; and left of it with bottom edges lined up" width="480"></p>

[Anchor positioning](../layout/positioning/anchor-positioning.md) has the rest: what to do when the hint would go off the screen,
when to hide it, and every property in full.
