---
title: "Draw a progress ring"
description: Make a ring that fills up as something gets done, such as a potion brewing, a skill recharging or a level going up.
sidebar_position: 1
kind: task
---

# Draw a progress ring

<!-- remake: python tools/studio/studio.py take css/svg/guides/draw-a-progress-ring -->

<p><img src="../../../../images/css/svg/guides/draw-a-progress-ring/brew.webp" alt="A dark window with a potion bottle inside a gold ring. The pointer presses Add an ingredient, and the ring grows from a quarter to a half, then three quarters. At the last press it closes, turns green, and the words change to Ready to drink" width="520"></p>

A **progress ring** is a progress bar bent into a circle. It starts empty, and a coloured line grows round it until the two
ends meet. That leaves its middle free for a picture of what's getting done.

Use one when a bar would be too wide, or when the picture matters more than the number: a potion that's brewing, a skill
that's recharging, or the experience left until the next level. If players have to read the exact number, or compare
several, a bar is easier to read.

In CrystalGUI, the ring is a circle in an SVG, and **your CSS decides how much of its line to draw**. Your Java only has to
say how far along it is, as a number from `0` to `100`.

---

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../../CGUI_SETUP.md#one-version) if you haven't yet.
  You only need the *One version* section.
- **Circles in an SVG.** You'll use `cx`, `cy`, `r` and `stroke`. If those are new,
  [Introduction to SVG](../introduction/01-introduction-to-svg.md) explains them.
- **A CSS variable.** [Variables](../../core/13-variables.md) shows what `--brewed` and `var()` do.

---

## The whole example

This makes a small *Brewing* window. Each press of its button adds an ingredient, and a quarter to the ring.

Put the styles in `src/main/resources/assets/brew/ui/styles/brew.css`:

<!-- sets --brewed: 25px -->
```css
.brew-page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 16px;
    color: #f4e9d8;
    background: #1d1626;
}

.picture {
    width: 200px;
    height: 200px;
}

.track {
    fill: none;
    stroke: #3a2d4a;
    stroke-width: 8px;
}

.ring {
    fill: none;
    stroke: #ffd257;
    stroke-width: 8px;
    stroke-linecap: round;                                /* round ends */
    path-length: 100;                                     /* count the ring as 100 long */
    stroke-dasharray: 100px;                              /* one dash that goes all the way round */
    stroke-dashoffset: calc(100px - var(--brewed));       /* slide it back, so only some of it shows */
    transition: stroke-dashoffset 0.6s, stroke 0.6s, stroke-width 0.2s;
}

.potion {
    fill: #b04fd6;
}

.bottle {
    fill: none;
    stroke: #f4e9d8;
    stroke-width: 3px;
    stroke-linecap: round;
    stroke-linejoin: round;
}

.picture:hover .ring {
    stroke-width: 12px;
}

.brew-page.ready .ring {
    stroke: #7ee08a;
}
```

Put the page in `src/main/java/com/example/brew/BrewPage.java`:

```java
package com.example.brew;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class BrewPage extends UIElement {

    private final UIText label = new UIText("");
    private int brewed;                                        // how much of the potion is done, from 0 to 100

    public BrewPage() {
        addClass("brew-page");

        SvgShape track = SvgShape.circle(60, 60, 50);          // the dark ring, which never changes
        track.addClass("track");

        SvgShape ring = SvgShape.circle(60, 60, 50);           // the gold ring in front of it, which fills up
        ring.addClass("ring");

        SvgShape potion = SvgShape.path("M48 62 L41 76 Q38 82 45 82 H75 Q82 82 79 76 L72 62 Z");
        potion.addClass("potion");

        SvgShape bottle = SvgShape.path("M50 36 H70 M53 36 V54 L41 76 Q38 82 45 82 H75 Q82 82 79 76 L67 54 V36");
        bottle.addClass("bottle");

        SvgElement picture = new SvgElement().viewBox(0, 0, 120, 120);
        picture.addClass("picture");
        picture.append(track).append(ring).append(potion).append(bottle);

        Button add = new Button("Add an ingredient");
        add.onPressed.connect(() -> show(brewed == 100 ? 0 : brewed + 25));

        append(picture, label, add);
        show(25);
    }

    private void show(int percent) {
        brewed = percent;
        setVariable("--brewed", percent + "px");               // the ring's CSS uses this
        toggleClass("ready", percent == 100);
        label.setText(percent == 100 ? "Ready to drink!" : percent + "% brewed");
    }
}
```

Make the app in `src/main/java/com/example/brew/Brew.java`:

```java
package com.example.brew;

import com.crystalgui.application.ApplicationKind;

public final class Brew {

    public static final ApplicationKind APP = ApplicationKind.define("brew:brew")
            .title("Brewing")
            .window(w -> w.size(320, 380))
            .sheet("brew:brew")        // assets/brew/ui/styles/brew.css
            .routes(r -> r.page("main", app -> new BrewPage()))
            .start("main")
            .build();

    private Brew() {
    }
}
```

List the app in `src/main/java/com/example/brew/BrewPlugin.java`:

```java
package com.example.brew;

import com.crystalgui.CrystalGuiPlugin;

public final class BrewPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(Brew.APP);
    }
}
```

Add this line to `src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`, so CrystalGUI can find
`BrewPlugin`. If your mod doesn't have that file yet, make it. If it does, keep the lines that are already in it:

```text
com.example.brew.BrewPlugin
```

Start the game and open a world. Press **left Alt**, press **Start** on CrystalGUI's taskbar, and choose **Brewing**.

**You should see:** a potion bottle inside a dark ring, a quarter of it gold, and *25% brewed* below. Press **Add an
ingredient**, and the gold glides round to a half, then to three quarters. The fourth quarter closes the ring. It turns
green, and the words change to *Ready to drink!* Press once more, and the ring empties, ready for the next potion. The ring
is thicker while you point at the picture.

**If you don't:**

- **Everything is in the top-left corner, and the shapes are black:** CrystalGUI hasn't used your CSS. Look in the game's
  log for `StyleSheetRegistry: no stylesheet found for 'brew:brew'`, and check the CSS file's folders and name.
- **The ring is always full:** check that `--brewed` is spelled the same in `setVariable` and in `var()`, and that the Java
  adds `"px"` to the number.
- **The app isn't in the launcher:** check the file in `META-INF/services`. Its name and the line in it have to match the
  ones above exactly. Then restart the game.

---

## How it works

### There are two rings

You can't see an empty ring, so players wouldn't know how far it has to go. That's why there are two circles, one on top of
the other, with the same middle and the same size. The dark one behind, `track`, is always whole. The gold one in front,
`ring`, is the one that grows. Shapes that are appended later are in front.

Both have `fill: none`, or they'd be discs that hide the bottle.

### One long dash makes the line

CSS has no property for *"draw a quarter of this line"*. It has one for dashed lines, and that's enough.

`stroke-dasharray: 100px` cuts the line into dashes that are `100` long, with gaps of `100` between them. The whole circle is
exactly `100` long, because `path-length: 100` told CrystalGUI to count it that way, whatever its real size is. So the
first dash covers the whole ring, and the gap after it is out of sight.

Then `stroke-dashoffset` slides the dash back along the line. Slide it by `75`, and only its last `25` is still on the ring.
The rest of the ring is the gap:

<p><img src="../../../../images/css/svg/guides/draw-a-progress-ring/offsets.webp" alt="Four rings round the same bottle. With an offset of 100px, the ring is empty. With 75px, a quarter is gold, from the top to the right. With 50px, half is gold. With 0, the whole ring is gold" width="880"></p>

It's like a scarf that's exactly long enough to go round your neck once. Pull it back by three quarters, and only a quarter
is still round you.

`calc(100px - var(--brewed))` works out that offset, so your Java can count up from `0` like everybody else. The line starts
at the top of the circle, and goes clockwise.

### Java sets one number, and CSS does the rest

`setVariable("--brewed", "50px")` sets a CSS variable on the page. The ring is inside the page, so its rule sees the new
number straight away. The `transition` then glides from the old offset to the new one, in `0.6s`.

The Java never touches the ring itself. That's why you can change its colour, its thickness, or [its whole
shape](#make-it-a-gauge) in the stylesheet.

### Connect it to your game

The button is only there to try it out. In your own mod, call `show(...)` whenever the real number changes:

| To show | Pass |
|---|---|
| something that takes a set number of ticks | `100 * ticksDone / ticksNeeded` |
| experience until the next level | `Math.round(100 * player.experienceProgress)`. That's its name in Minecraft 1.20.1 |

Multiply by `100` *before* you divide whole numbers. `ticksDone / ticksNeeded` on its own is `0` until the very end, because
Java throws away the part after the decimal point.

---

## Variations

Each variation only changes `brew.css`. The Java stays the same.

### Make it a gauge

A gauge has a gap at the bottom, like the dial in a car. It uses three quarters of the circle, so both rings need a new
pattern:

<!-- sets --brewed: 25px -->
```css
.track {
    stroke-linecap: round;
    path-length: 100;
    stroke-dasharray: 75px 100px;                         /* three quarters, then a gap */
    rotate: 225deg;                                       /* start at the bottom left */
    transform-box: fill-box;
    transform-origin: center;
}

.ring {
    stroke-dasharray: calc(var(--brewed) * 0.75) 100px;   /* the same three quarters are the whole gauge now */
    stroke-dashoffset: 0;
    rotate: 225deg;
    transform-box: fill-box;
    transform-origin: center;
    transition: stroke-dasharray 0.6s, stroke 0.6s, stroke-width 0.2s;
}
```

<p><img src="../../../../images/css/svg/guides/draw-a-progress-ring/gauge.webp" alt="The bottle inside a dial with a gap at the bottom. As the pointer presses the button, a gold line grows round it from the bottom left, over the top, to the bottom right, where it turns green" width="520"></p>

This time, the dash itself gets longer, from `0` to `75`, and nothing slides. `rotate` turns both circles round their own
middle, so that they start at the bottom left instead of the top.

**At `0%`, a small dot is left at the start.** The dash is `0` long, but it still has its two round ends. If you don't want
the dot, take `stroke-linecap: round` out of `.ring`.

### Empty it instead

A ring that shows how long to wait, such as for a skill to recharge, looks better if it *disappears*. Slide the dash the
other way:

<!-- sets --brewed: 25px -->
```css
.ring {
    stroke-dashoffset: calc(0px - var(--brewed));
}
```

<p><img src="../../../../images/css/svg/guides/draw-a-progress-ring/empties.webp" alt="The ring starts nearly full. Each press takes a quarter away, clockwise from the top, until nothing is left" width="520"></p>

Now the dash moves forwards, off the end of the ring, so the gap follows it round from the top. At `25`, a quarter has gone.
At `100`, it's empty, which means the skill is ready.

### Make it glow when it's ready

The class `ready` is on the page once the ring is full. A
[drop-shadow](../../reference/images/filters.md#the-drop-shadow-function) with no offset is a glow round the line:

```css
.brew-page.ready .ring {
    filter: drop-shadow(0 0 5px #7ee08a);
}

.picture {
    overflow: visible;
}
```

The glow is wider than the space round the ring, and an `svg` cuts off whatever sticks out of it. `overflow: visible` lets
the whole glow show.

<p><img src="../../../../images/css/svg/guides/draw-a-progress-ring/glow.webp" alt="The full green ring round the bottle, with a soft green glow on both sides of its line" width="430"></p>

---

## Related guides

- [Stroke-dasharray and stroke-dashoffset](../reference/fill-and-stroke.md#stroke-dasharray) have every way to dash a line,
  and pictures of what each number does.
- [Animate the drawing](../introduction/06-animate-it.md) makes bubbles rise and a heart beat, which would suit this bottle.
- [SVG in Java](../reference/java.md) builds, changes and measures shapes in code.
- [Transitions](../../reference/motion/transitions.md) explains how to choose a different time or speed for the ring.
