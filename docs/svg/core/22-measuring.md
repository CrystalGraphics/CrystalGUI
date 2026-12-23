---
title: "Measuring: ask a drawing where things are"
description: Drive a delivery along a winding road, with stops at even distances and a label that fits its words, and never work out a curve.
sidebar_position: 23
kind: lesson
---

# Measuring: ask a drawing where things are

<!-- remake: python tools/studio/studio.py take svg/core/22-measuring -->

*Your parcel is five stops away.* You've seen that map. A line winds through the streets, and a little van creeps along it. Somebody knew exactly where to draw that van, on a road full of bends:

<p><img src="../../../images/svg/core/22-measuring/finished.webp" alt="A clip of a window called Trip. A small orange car stands at the start of a winding road with five white dots on it. The pointer presses next stop, and the car drives along the road to the next dot, turning with every bend. A label over it changes from bakery to old bridge, then mill, harbour lights and your door, and gets wider or narrower with its words. The part of the road behind the car turns yellow" width="620"></p>

Nobody worked that out by hand. **The drawing knows its own shapes, and your Java can ask it.** How long is this line? What's a quarter of the way along? How wide are these words?

**Get ready to:**

- ask how long a road is
- put something anywhere on it, facing the right way
- place stops at even distances
- have a label fit its words

---

## Where you'd use it

<p><img src="../../../images/svg/core/22-measuring/uses.webp" alt="Six small pieces of UI: an order with four steps on a curved line, a winding trail of level numbers with a flag, coloured lights that hang evenly on a rope, a story's years along a wavy line, a gauge with a mark on its curve, and a map with a label that's as wide as its words" width="866"></p>

---

## A road and a ruler

Take the road, and pull it straight. Now you can lay a ruler along it. Sixty percent of the way is easy to find: it's at 60 percent of the ruler. Then let the road spring back, and the mark goes with it:

<p><img src="../../../images/svg/core/22-measuring/ruler.webp" alt="Above, a winding road with a red mark on it, a bit after its middle. Below, the same road pulled straight, with a ruler beside it from 0 to 100 percent, and the red mark at 60 percent" width="866"></p>

That's all that measuring is. You say *how far along*, and you get *where*.

---

## What you need

- **[Lesson 19, Movement: turn, grow and follow a path](19-movement.md)**  first. Step 6 uses `animateMotion` and `mpath`, and doesn't explain them again.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/22-measuring/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-trip`, start the game from there, and open *Trip* from the launcher.
- **Three of its files open in your editor:**
  - `src/main/java/com/example/wolfquest/TripPage.java`, the page. Most of the work is here
  - `src/main/resources/assets/wolfquest/textures/gui/trip.svg`, the drawing
  - `src/main/resources/assets/wolfquest/ui/styles/trip.css`, the stylesheet

This lesson is mostly Java, so you'll start the game again after each step.

### What's in the mod

*Trip* has a road, and a car that hasn't found it. It's in the corner, because it's drawn round `0 0`:

<p><img src="../../../images/svg/core/22-measuring/start.webp" alt="The Trip window. A winding grey road on green land. In the top left corner, half of a small orange car sticks out. Under it are the words your bread is on its way, and a button that says next stop" width="560"></p>

The road is one path in the `defs`, with the `id` `road`, and a `use` draws it. The button calls an empty method, `drive`.

---

## Find your place

### 1. How long is the road?

Let's ask. In `TripPage.java`, at the end of the constructor, add:

```java
        float road = trip.lengthOf("road");
        words.setText("The road is " + Math.round(road) + " long");
```

**`trip.lengthOf("road")`** gives you the length of the line with that `id`, in the drawing's own units. `Math.round` leaves out what's after the point.

**You should see:** a number. The drawing is only 320 wide, but the road winds, so it's a good deal longer than that.

<p><img src="../../../images/svg/core/22-measuring/step-1.webp" alt="The Trip window. Under the drawing it says how long the road is" width="560"></p>

**If you don't:** if it says 0, the name doesn't match. The log says which `id` it couldn't find.

Take the second line out again. It was only for you.

---

### 2. Put the car on it

The car should be 60 percent of the way. How far is that, in the drawing's units?

It's the length, times `0.6`. So ask for the point at that distance, and move the car there:

```java
        SvgPoint spot = trip.pointAt("road", road * 0.6f);
        trip.find("car").moveTo(spot.x(), spot.y());
```

- **`pointAt`** wants a line, and how far along it. It gives you an `SvgPoint`.
- **The point** knows how far across it is, `x()`, and how far down, `y()`.

It needs `import com.crystalgraphics.svg.SvgPoint;`.

**You should see:** the car, on the road. It's a bit crooked.

<p><img src="../../../images/svg/core/22-measuring/step-2.webp" alt="The orange car is in the middle of the road, but the road goes down there, and the car points to the right" width="560"></p>

**If you don't:** if it's still in the corner, both lines have to come *after* the one with `lengthOf`.

Try `0.1f`, and `0.9f`. It's on the road every time, and you've never seen a single number of that curve.

---

### 3. Turn it

The point knows one more thing: which way the road is going there. Add it to the last line:

```java
        trip.find("car").moveTo(spot.x(), spot.y()).turn(spot.angle());
```

**`angle()`** is in degrees, and `0` is to the right. That's why the car is drawn facing right.

**You should see:** the car sits on the road as it should.

<p><img src="../../../images/svg/core/22-measuring/step-3.webp" alt="The car now points along the road" width="560"></p>

**If you don't:** if it drives sideways, the car in the drawing has been turned.

---

### 4. Put stops at even distances

There are five stops, from the bakery to your door. Between five stops, there are *four* pieces of road. So they're at 0, at a quarter, at a half, at three quarters, and at the end.

First, their names. This goes at the top of the class:

```java
    private static final String[] STOPS = {"Bakery", "Old bridge", "Mill", "Harbour lights", "Your door"};
```

Next, a method that says where a stop is. It's what you did with `0.6`, for any stop:

```java
    // Where a stop is on the road
    private SvgPoint place(int number) {
        return trip.pointAt("road", trip.lengthOf("road") * number / (STOPS.length - 1));
    }
```

It needs one more thing from you: `number`, counted from `0`. `STOPS.length` is 5, so number 1 is at a quarter of the length, and number 4 is at the end.

Then have the constructor put a dot at each. This takes the place of everything you've added there so far:

```java
        for (int i = 0; i < STOPS.length; i++) {
            SvgPoint spot = place(i);
            trip.append("stops", SvgShape.circle(spot.x(), spot.y(), 6));
        }
```

`SvgShape.circle` wants how far across, how far down, and a radius. `append` puts each circle in the group with the `id` `stops`. That's an empty one, which the drawing has over the road and under the car. It needs one more `import`: `com.crystalgraphics.svg.element.SvgShape`.

**You should see:** five white dots, evenly along the road. The car's back in its corner for now.

<p><img src="../../../images/svg/core/22-measuring/step-4.webp" alt="Five white dots lie along the winding road, the same distance apart. The car is in the corner again" width="560"></p>

**If you don't:** if there's a dot missing at the end, it's divided by `STOPS.length`, without the `- 1`.

Look at the bends: two dots can be close to each other on the map, and still be a quarter of the road apart. *You* would have put them wrong.

**This is a good place to stop for today.**

---

## Drive

### 5. Go to the next stop

The button calls `drive`. It should go one stop further, until there are none left. Java has to remember where it is, so add a field under the others:

```java
    private int stop;                                  // which one it's at
```

A new number starts at `0`, and that's the bakery. Then fill in `drive`:

```java
    private void drive() {
        if (stop == STOPS.length - 1) return;           // it's here
        stop = stop + 1;
        SvgPoint spot = place(stop);
        trip.find("car").moveTo(spot.x(), spot.y()).turn(spot.angle());
    }
```

**You should see:** the car *jumps* from stop to stop.

<p><img src="../../../images/svg/core/22-measuring/step-5.webp" alt="A clip of the Trip window. The car jumps from one white dot to the next in an instant" width="560"></p>

**If you don't:** if it jumps past the end, the first line is missing.

It knows where to go, but not how to get there.

---

### 6. Drive along the road

You could ask for a hundred points in between, one after another. But you've already met something that follows a path by itself: `animateMotion`. Put one in the car's group, in `trip.svg`:

```xml
    <animateMotion id="drive" dur="1.2s" begin="indefinite" fill="freeze" rotate="auto"
        keyPoints="0;0" keyTimes="0;1" calcMode="linear">
      <mpath href="#road"/>
    </animateMotion>
```

You know nearly all of it. It waits until somebody plays it, takes 1.2 seconds, stays where it ends, and turns with the road. What's new is **`keyPoints`**: *which part of the road* to drive. `0` is its start and `1` is its end, so
`0.25;0.5` is the second quarter. `keyTimes` and `calcMode` have to be there with it.

Which part it is changes with every stop. So Java sets it, and then plays it. Add this method:

```java
    // Drives from one part of the road to another: 0 is its start, and 1 is its end
    private void ride(float from, float to) {
        trip.animation("drive").keyPoints(from, to);
        trip.play("drive");
    }
```

And `drive` says from where to where:

```java
    private void drive() {
        if (stop == STOPS.length - 1) return;           // it's here
        stop = stop + 1;
        float last = STOPS.length - 1;
        ride((stop - 1) / last, stop / last);
    }
```

`last` is a `float` so that Java divides with a point: `1 / 4` would be `0`, and `1 / 4f` is `0.25`.

At the very start, the car should stand at the bakery. That's a ride from `0` to `0`, at the end of the constructor:

```java
        ride(0, 0);
```

**You should see:** the car drives from stop to stop, through every bend.

<p><img src="../../../images/svg/core/22-measuring/step-6.webp" alt="A clip of the Trip window. The car drives along the winding road from dot to dot, and turns with every bend" width="560"></p>

**If you don't:** if the car's far off the road, there's still a `moveTo` somewhere. The two add up.

---

## Tell people where it is

### 7. A label as wide as its words

A small white label should ride along over the car, and say where it's going. *Mill* is short, and *Harbour lights* is long. How wide is the label?

First, the label itself. Put it at the end of the drawing:

```xml
  <!-- the label, over the car -->
  <g id="tag">
    <rect id="back" x="-32" y="-40" width="64" height="22" rx="7" fill="white"/>
    <text id="place" x="0" y="-29" font-size="13" font-weight="bold" fill="#22303c" text-anchor="middle" dominant-baseline="central">Bakery</text>
    <animateMotion id="tagalong" dur="1.2s" begin="drive.begin" fill="freeze"
        keyPoints="0;0" keyTimes="0;1" calcMode="linear">
      <mpath href="#road"/>
    </animateMotion>
  </g>
```

Its own `animateMotion` starts together with the car's. It has no `rotate`, so that you can always read it.

Then, in `ride`, set its part of the road as well:

```java
        trip.animation("tagalong").keyPoints(from, to);
```

And at the end of `drive`, change the words, and make the white rectangle fit them:

```java
        trip.text("place").content(STOPS[stop]);
        float wide = trip.lengthOf("place") + 16;
        trip.shape("back").x(-wide / 2).width(wide);
```

- **`lengthOf("place")`** works for words, too. It's how wide they are.
- **`+ 16`** leaves 8 on each side.
- **The rectangle** has to start half its width to the *left*, so that its middle is over the car.

**You should see:** a label that fits, at every stop.

<p><img src="../../../images/svg/core/22-measuring/step-7.webp" alt="The car three times, with a label over it: mill, harbour lights and your door. Each label is just as wide as its words" width="866"></p>

**If you don't:** if the width is always one behind, the words have to be changed *before* you measure them.

**Measure when somebody presses, and not in the constructor.** The page isn't on the screen yet then, so nobody knows which font the words will have. That's why the first label, *Bakery*, has its width in the file.

---

### 8. Colour the road behind it

One last thing: which part is done? That's a second road on top of the first, drawn only as far as the car. In the drawing, under the first `use`:

```xml
  <use href="#road" class="done"/>
```

It's one dash, as long as the way so far, and then a gap that's longer than the road. The road has a `pathLength` of `1`, so a quarter of it is `0.25`:

```css
.done {
    fill: none;
    stroke: #ffb300;
    stroke-width: 6px;
    stroke-linecap: round;
    stroke-dasharray: var(--done, 0) 2;
    transition: stroke-dasharray 1.2s linear;
}
```

Java only has to say how far. At the end of `drive`:

```java
        trip.setVariable("--done", String.valueOf(stop / last));
```

[Lesson 10, Dashes: show how much of a line is done](10-dashes.md) has more about the dash, and [Lesson 6, Change a drawing while it's on the screen](06-change-a-drawing.md) about the variable.

**You should see:** a yellow line that follows the car, bend for bend.

<p><img src="../../../images/svg/core/22-measuring/finished.webp" alt="The finished trip: the car drives from stop to stop, with its label and a yellow line behind it" width="560"></p>

**If you don't:** if the line's ahead of the car, or behind it, one of them doesn't take `1.2s`, or isn't `linear`.

And your bread is here.

---

## What else you can ask

| Ask | And you get |
|---|---|
| **`lengthOf("road")`** | how long a line is, or how wide words are |
| **`pointAt("road", 40)`** | where you are after 40, and which way it goes there |
| **`boundsOf("wood")`** | the smallest rectangle round a shape: `left()`, `top()`, `width()`, `middleX()` and more |
| **`isOn("road", x, y)`** | whether a point is on it. For a game, that's *can I build here?* |
| **`shapeAt(x, y)`** | which shape is there, the one in front |

[Measure a shape](../reference/java.md#measure-a-shape) has them all.

---

## Try it yourself

**Say how far it still is.** Under the drawing, it should say *3 stops to go*, then *2*, and *Your bread is here!* at the end.

You have everything you need already. Which two numbers do you subtract?

<details>
<summary>Show the answer</summary>

At the end of `drive`:

```java
        int left = STOPS.length - 1 - stop;
        words.setText(left == 0 ? "Your bread is here!" : left + " stops to go");
```

<p><img src="../../../images/svg/core/22-measuring/answer.webp" alt="The Trip window with the car at the third dot. Under the drawing it says two stops to go" width="560"></p>

With one stop left, it says *1 stops*. If that bothers you, you're a good programmer: give `1` a sentence of its own.

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/22-measuring-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/trip.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 320 200">
  <defs>
    <path id="road" pathLength="1" d="M40 168 C40 96 108 176 122 112 S60 44 136 38 S226 84 212 128 S276 184 274 56"/>
  </defs>

  <!-- the land -->
  <rect width="320" height="200" rx="12" fill="#cfe6b8"/>
  <path d="M0 74 Q60 60 70 0 H12 Q0 0 0 12 Z" fill="#7fc3e8"/>
  <path d="M232 200 Q236 164 270 170 T320 150 V188 Q320 200 308 200 Z" fill="#a8d08d"/>

  <!-- the road -->
  <use href="#road" class="way"/>
  <use href="#road" class="done"/>
  <g id="stops" fill="white" stroke="#4a5568" stroke-width="3"/>

  <!-- the car, drawn round 0 0 -->
  <g id="car">
    <rect x="-14" y="-8" width="28" height="16" rx="4" fill="#ff7043"/>
    <rect x="3" y="-6" width="7" height="12" rx="2" fill="#2b3340"/>
    <rect x="-11" y="-6" width="10" height="12" rx="2" fill="#ffab91"/>
    <animateMotion id="drive" dur="1.2s" begin="indefinite" fill="freeze" rotate="auto"
        keyPoints="0;0" keyTimes="0;1" calcMode="linear">
      <mpath href="#road"/>
    </animateMotion>
  </g>

  <!-- the label, over the car -->
  <g id="tag">
    <rect id="back" x="-32" y="-40" width="64" height="22" rx="7" fill="white"/>
    <text id="place" x="0" y="-29" font-size="13" font-weight="bold" fill="#22303c" text-anchor="middle" dominant-baseline="central">Bakery</text>
    <animateMotion id="tagalong" dur="1.2s" begin="drive.begin" fill="freeze"
        keyPoints="0;0" keyTimes="0;1" calcMode="linear">
      <mpath href="#road"/>
    </animateMotion>
  </g>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/trip.css</code></summary>

```css
/* It's on its way */

.page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 12px;
    background: #22303c;
    color: #e6eef5;
}

.trip {
    width: 480px;
    height: 300px;
}

.words {
    font-size: 20px;
}

.way {
    fill: none;
    stroke: #6b7686;
    stroke-width: 14px;
    stroke-linecap: round;
}

.done {
    fill: none;
    stroke: #ffb300;
    stroke-width: 6px;
    stroke-linecap: round;
    stroke-dasharray: var(--done, 0) 2;
    transition: stroke-dasharray 1.2s linear;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/TripPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.svg.SvgPoint;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class TripPage extends UIElement {

    private static final String[] STOPS = {"Bakery", "Old bridge", "Mill", "Harbour lights", "Your door"};

    private final SvgElement trip = new SvgElement("wolfquest:textures/gui/trip.svg");
    private final UIText words = new UIText("Your bread is on its way");
    private int stop;                                  // which one it's at

    public TripPage() {
        addClass("page");
        trip.addClass("trip");
        words.addClass("words");
        Button next = new Button("Next stop");
        next.onPressed.connect(this::drive);

        append(trip, words, next);

        for (int i = 0; i < STOPS.length; i++) {
            SvgPoint spot = place(i);
            trip.append("stops", SvgShape.circle(spot.x(), spot.y(), 6));
        }
        ride(0, 0);
    }

    // Where a stop is on the road
    private SvgPoint place(int number) {
        return trip.pointAt("road", trip.lengthOf("road") * number / (STOPS.length - 1));
    }

    // Drives from one part of the road to another: 0 is its start, and 1 is its end
    private void ride(float from, float to) {
        trip.animation("drive").keyPoints(from, to);
        trip.animation("tagalong").keyPoints(from, to);
        trip.play("drive");
    }

    private void drive() {
        if (stop == STOPS.length - 1) return;           // it's here
        stop = stop + 1;
        float last = STOPS.length - 1;
        ride((stop - 1) / last, stop / last);

        trip.text("place").content(STOPS[stop]);
        float wide = trip.lengthOf("place") + 16;
        trip.shape("back").x(-wide / 2).width(wide);
        trip.setVariable("--done", String.valueOf(stop / last));
    }
}
```

</details>

---

## You can now

- ask a drawing how long, how wide and where
- place anything on a curve, evenly, and facing along it
- drive a part of a path, from Java
- fit a shape to words that change

---

## Next

**That was the last lesson.** You started with a yellow circle on squared paper. Now you can draw it, cut it, light it, move it, and have it answer when it's asked.

From here on, you don't need an order. [The list of all the lessons](README.md) is there when you want to look one up, the [cheat-sheet](../reference/cheat-sheet.md) when you've forgotten a name, and the [reference](../README.md) for everything else.
And the best thing to do next isn't here at all. It's in your own app.
