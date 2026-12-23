---
title: "Movement: turn, grow and follow a path"
description: Build a radar whose beam sweeps round, whose rings spread out, and whose ships sail along paths of their own.
sidebar_position: 20
kind: lesson
---

# Movement: turn, grow and follow a path

<!-- remake: python tools/studio/studio.py take svg/core/19-movement -->

An `animate` changes one number. That's enough to fade a dot, but how would you send a ship round an island? Its `x` and its `y` would both have to change, all the time, and it would have to turn as well.

There are two more animations, made just for moving. With them, one small file is a whole radar:

<p><img src="../../../images/svg/core/19-movement/finished.webp" alt="A clip of a window called Radar. A green radar screen with a beam that sweeps round, a ring that spreads from the middle and fades, a white arrow that follows a winding dotted line and pulses, and two yellow arrows that sail round on paths of their own" width="520"></p>

**Get ready to:**

- turn something round a point
- send something along a path, facing the way it goes
- have it do two things at once
- add more ships from Java

---

## Where you'd use it

<p><img src="../../../images/svg/core/19-movement/uses.webp" alt="A clip of six small drawings that move: a phone that's looking for others, a van on a winding road between two houses, a planet that goes round a sun, a plane that crosses a map, a boat that rocks on the waves, and a coin that spins" width="866"></p>

---

## Three ways to move

A shape can be **moved**, **turned**, and made **bigger or smaller**. That's what its `transform` does, once. ([Lesson 8, Groups and transforms: move shapes together](08-groups-and-transforms.md) has more about it, but you can do without.)

**`animateTransform`** does the same over time. And **`animateMotion`** is for a movement that's not a straight line. You draw the way, and the shape follows it.

<p><img src="../../../images/svg/core/19-movement/path.webp" alt="A winding dotted path with an arrow at five places on it. A red dot marks the point of the arrow that's on the path, and the arrow always points along it. Beside it, the arrow large, on squared paper, with the red dot at 0, 0" width="866"></p>

The point that stays on the path is the shape's own `0 0`. So you draw the shape *round* `0 0`, and the path does the rest.

---

## What you need

- **[Lesson 18, animate and set: a drawing that moves by itself](18-animate-and-set.md) first.** This lesson uses `values`, `dur` and `repeatCount`, and doesn't explain them again.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/19-movement/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-radar`, start the game from there, and open *Radar* from the launcher.
- **Three of its files open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui/radar.svg`, the drawing
  - `src/main/resources/assets/wolfquest/ui/styles/radar.css`, the stylesheet
  - `src/main/java/com/example/wolfquest/RadarPage.java`, the page. The last step uses the last two

### What's in the mod

*Radar* has a screen with a beam on it, and nothing happens:

<p><img src="../../../images/svg/core/19-movement/start.webp" alt="The Radar window. A dark green round screen with two circles and a cross on it, and a bright green slice of light at the top right that stands still" width="480"></p>

The screen's middle is at `120 120`, and the beam is one slice, like a slice of cake:

```xml
  <path d="M120 120 L120 20 A100 100 0 0 1 206.6 70 Z" fill="url(#light)"/>
```

---

## The beam and the ping

### 1. Sweep the beam round

Open up the beam's tag, as you did with the dots, and put this inside:

```xml
  <path d="M120 120 L120 20 A100 100 0 0 1 206.6 70 Z" fill="url(#light)">
    <animateTransform attributeName="transform" type="rotate" values="0 120 120;360 120 120" dur="4s" repeatCount="indefinite"/>
  </path>
```

- **`animateTransform`** animates the `transform`. That's why its `attributeName` is always `transform`.
- **`type="rotate"`** says which kind: a turn.
- **`values`** are what you'd write in the brackets of `rotate(…)`: how many degrees, then the point to turn round. So it goes from `0` to `360`, round the middle of the screen.

**You should see:** the beam goes round every four seconds.

<p><img src="../../../images/svg/core/19-movement/step-1.webp" alt="A clip of the radar. The beam sweeps round the screen like the hand of a clock" width="480"></p>

**If you don't:** if it swings in from the corner of the screen, the second value has lost its `120 120`.

Why is there no jump? Because `360` degrees looks just like `0`.

---

### 2. Send out a ping

A ring starts in the middle, spreads out, and fades on the way. That's two changes to the same circle, so it has two `animate`s. You know everything in it:

```xml
  <circle cx="120" cy="120" r="0" fill="none" stroke="#4df0a8" stroke-width="2">
    <animate attributeName="r" values="0;100" dur="4s" repeatCount="indefinite"/>
    <animate attributeName="opacity" values="1;0" dur="4s" repeatCount="indefinite"/>
  </circle>
```

**You should see:** a ring that spreads out each time the beam comes round.

<p><img src="../../../images/svg/core/19-movement/step-2.webp" alt="A clip of the radar. A thin green ring grows from the middle to the edge, and fades as it goes" width="480"></p>

**If you don't:** if the ring never fades, check that both of them are inside the circle.

They take `4s`, like the beam, so all three begin again together.

---

## Follow a path

### 3. Send a ship on its way

Something's out there. For now, it's a dot. Add it at the end of the drawing:

```xml
  <circle r="4.5" fill="#eafff4">
    <animateMotion path="M62 176 C80 120 150 190 170 130 S160 80 196 56" dur="8s" repeatCount="indefinite"/>
  </circle>
```

- **The circle has no `cx` and no `cy`,** so it's drawn round `0 0`, the corner of the drawing.
- **`animateMotion`** moves it. Its `path` is written like a path's `d`. This one goes from the lower left to the upper right, with two bends.

**You should see:** a white dot that sails across the screen, and starts again.

<p><img src="../../../images/svg/core/19-movement/step-3.webp" alt="A clip of the radar. A white dot goes from the lower left to the upper right on a winding way" width="480"></p>

**If you don't:** if the dot is off to one side of where you'd expect it, it has a `cx` or a `cy`. Those count as well.

---

### 4. Turn it to face the way it's going

A dot could be anything. An arrow is a ship, but it has to point where it sails. Draw one round `0 0`, pointing to the *right*, and add one attribute:

```xml
  <path d="M-6 -5 L8 0 L-6 5 L-3 0 Z" fill="#eafff4">
    <animateMotion path="M62 176 C80 120 150 190 170 130 S160 80 196 56" dur="8s" repeatCount="indefinite" rotate="auto"/>
  </path>
```

**`rotate="auto"`** turns it along the path.

**You should see:** a small ship that steers through every bend.

<p><img src="../../../images/svg/core/19-movement/step-4.webp" alt="A clip of the radar. A white arrow follows the winding way, and turns with it" width="480"></p>

**If you don't:** if it sails sideways, the arrow doesn't point to the right in its own drawing.

---

### 5. Draw the way, too

It'd be good to see where it's going. You could draw the same path again as a dotted line. But then there'd be two, and one day you'd change one and forget the other. Draw it once, give it an `id`, and have the ship use that one:

```xml
  <path id="way" d="M62 176 C80 120 150 190 170 130 S160 80 196 56" fill="none" stroke="#2f7a5c" stroke-width="1.5" stroke-dasharray="3 4"/>
  <path d="M-6 -5 L8 0 L-6 5 L-3 0 Z" fill="#eafff4">
    <animateMotion dur="8s" repeatCount="indefinite" rotate="auto">
      <mpath href="#way"/>
    </animateMotion>
  </path>
```

**`mpath`** means *the motion's path*, and its `href` is a name with a `#`. It replaces the `path` attribute.

**You should see:** a dotted line, with the ship on it.

<p><img src="../../../images/svg/core/19-movement/step-5.webp" alt="A clip of the radar. The arrow follows a thin dotted green line" width="480"></p>

**If you don't:** if the ship stands in the corner, the names don't match. The log says which one it couldn't find.

**This is a good place to stop for today.**

---

## Two things at once

### 6. Pulse while it sails

A blinking ship is easier to notice. It should get bigger and smaller while it sails. That's another `animateTransform`, of the type `scale`. Put it in the ship, under the other one:

```xml
    <animateTransform attributeName="transform" type="scale" values="1;1.5;1" dur="1s" repeatCount="indefinite" additive="sum"/>
```

`1` is its own size, and `1.5` is half as big again. **`additive="sum"`** says *add this to its other transforms, and don't replace them*.

**You should see:** a ship that pulses once a second, and still finds its way.

<p><img src="../../../images/svg/core/19-movement/step-6.webp" alt="A clip of the radar. The arrow grows and shrinks as it follows the dotted line" width="480"></p>

**If you don't:** check the `type`. With `translate`, it'd jump about.

Our ship has no `transform` of its own, so here it'd work without `additive` too. **If yours has one, such as `transform="rotate(45)"`, an animation takes its place** unless you write `additive="sum"`. If something jumps to the corner as soon as
it's animated, that's why.

---

## More ships

### 7. Add what you find

On a real radar, you don't know beforehand what's out there. Your Java finds out, one thing at a time. First, an empty group for them, at the end of the drawing:

```xml
  <g id="found"/>
```

Then a method in `RadarPage.java`. It makes a ship, gives it a movement, and puts it in the group:

```java
    // A ship that sails along a route, again and again
    private void ship(String route, String time) {
        SvgShape ship = SvgShape.path("M-6 -5 L8 0 L-6 5 L-3 0 Z");
        ship.addClass("ship");
        ship.append(SvgAnimation.animateMotion(route)
                .rotate("auto").dur(time).repeatIndefinitely());
        radar.append("found", ship);
    }
```

- **`animateMotion(route)`** is the `<animateMotion>`, and `route` is its `path`.
- **The rest are the attributes** that you wrote in the drawing.
- **`radar.append("found", ship)`** puts the ship in the group with the `id` `found`.

And two calls, at the end of the constructor. Each route is written like the way you drew, with a `Z` at the end, so it's a loop:

```java
        ship("M36 104 C36 60 104 56 100 96 S36 148 36 104 Z", "8s");
        ship("M196 150 C214 196 120 214 118 184 S178 104 196 150 Z", "8s");
```

They need a colour, in `radar.css`:

```css
.ship {
    fill: #ffd257;
}
```

It needs two `import`s, `com.crystalgraphics.svg.anim.SvgAnimation` and `com.crystalgraphics.svg.element.SvgShape`. Start the game again.

**You should see:** two yellow ships, on ways of their own.

<p><img src="../../../images/svg/core/19-movement/finished.webp" alt="The finished radar, with one white ship on its dotted line and two yellow ones" width="480"></p>

**If you don't:** if they're black, the class in the stylesheet doesn't match.

A ship starts its trip when you add it, whenever that is. So with a button or a timer, they'd come in one after another.

---

## Or in CSS

If the drawing is on your page, and your stylesheet should decide, CSS can do all of this:

| Here | In CSS |
|---|---|
| **`animateTransform`** | `rotate`, `scale` and `translate` in a `@keyframes` |
| **`animateMotion`** | [offset-path](../../css/reference/motion/motion-paths.md), with `offset-distance` from `0%` to `100%` |

What it can't do is go along with the file. [SVG animation](../reference/animation.md) has the rest: waiting on the way, sailing backwards, and leaning a shape over.

---

## Try it yourself

**Have the ship turn back.** At the end of its way, it shouldn't start again from the beginning. It should sail back.

You don't need another animation. A path can go there *and back again*: how would you make the second half? And what does `rotate="auto"` do at the turn?

<details>
<summary>Show the answer</summary>

Carry the path on, from its end to its beginning. It doesn't have to be the same way back:

```xml
  <path id="way" d="M62 176 C80 120 150 190 170 130 S160 80 196 56 C232 32 44 232 62 176 Z" fill="none" stroke="#2f7a5c" stroke-width="1.5" stroke-dasharray="3 4"/>
```

<p><img src="../../../images/svg/core/19-movement/answer.webp" alt="A clip of the radar. The dotted line is a loop now, and the white arrow sails round it without a stop" width="480"></p>

At a sharp turn, `rotate="auto"` flips it round in an instant. On a loop like this one, it never has to. Give it a longer `dur`, too, since the way is longer now.

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/19-movement-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/radar.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 240">
  <defs>
    <linearGradient id="light" gradientUnits="userSpaceOnUse" x1="200" y1="60" x2="120" y2="30">
      <stop offset="0" stop-color="#4df0a8" stop-opacity="0.6"/>
      <stop offset="1" stop-color="#4df0a8" stop-opacity="0"/>
    </linearGradient>
  </defs>

  <!-- the screen -->
  <circle cx="120" cy="120" r="112" fill="#0b2a22" stroke="#1f5c47" stroke-width="6"/>
  <path d="M20 120 H220 M120 20 V220" stroke="#1b4d3c"/>
  <circle cx="120" cy="120" r="66" fill="none" stroke="#1b4d3c"/>
  <circle cx="120" cy="120" r="33" fill="none" stroke="#1b4d3c"/>

  <!-- the beam -->
  <path d="M120 120 L120 20 A100 100 0 0 1 206.6 70 Z" fill="url(#light)">
    <animateTransform attributeName="transform" type="rotate" values="0 120 120;360 120 120" dur="4s" repeatCount="indefinite"/>
  </path>

  <!-- the ping -->
  <circle cx="120" cy="120" r="0" fill="none" stroke="#4df0a8" stroke-width="2">
    <animate attributeName="r" values="0;100" dur="4s" repeatCount="indefinite"/>
    <animate attributeName="opacity" values="1;0" dur="4s" repeatCount="indefinite"/>
  </circle>

  <!-- the ship -->
  <path id="way" d="M62 176 C80 120 150 190 170 130 S160 80 196 56" fill="none" stroke="#2f7a5c" stroke-width="1.5" stroke-dasharray="3 4"/>
  <path d="M-6 -5 L8 0 L-6 5 L-3 0 Z" fill="#eafff4">
    <animateMotion dur="8s" repeatCount="indefinite" rotate="auto">
      <mpath href="#way"/>
    </animateMotion>
    <animateTransform attributeName="transform" type="scale" values="1;1.5;1" dur="1s" repeatCount="indefinite" additive="sum"/>
  </path>

  <g id="found"/>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/radar.css</code></summary>

```css
/* Who's out there? */

.page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 14px;
    background: radial-gradient(#12332b, #060f0d);
    color: #a9dcc6;
}

.radar {
    width: 360px;
    height: 360px;
}

.ship {
    fill: #ffd257;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/RadarPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.svg.anim.SvgAnimation;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class RadarPage extends UIElement {

    private final SvgElement radar = new SvgElement("wolfquest:textures/gui/radar.svg");

    public RadarPage() {
        addClass("page");
        radar.addClass("radar");

        append(radar, new UIText("Looking for boats nearby"));

        ship("M36 104 C36 60 104 56 100 96 S36 148 36 104 Z", "8s");
        ship("M196 150 C214 196 120 214 118 184 S178 104 196 150 Z", "8s");
    }

    // A ship that sails along a route, again and again
    private void ship(String route, String time) {
        SvgShape ship = SvgShape.path("M-6 -5 L8 0 L-6 5 L-3 0 Z");
        ship.addClass("ship");
        ship.append(SvgAnimation.animateMotion(route)
                .rotate("auto").dur(time).repeatIndefinitely());
        radar.append("found", ship);
    }
}
```

</details>

---

## You can now

- turn anything round any point, for ever
- send a shape along a path that you've drawn
- give one shape two movements
- add things that move from Java

---

## Next

Your ships all sail at one speed. That's right for a ship. But a door that slams, or a prize that lands, needs *weight*. [Lesson 20, Speed: decide how a movement feels](20-speed.md) shows where that comes from.
