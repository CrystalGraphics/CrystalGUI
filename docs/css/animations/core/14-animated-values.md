---
title: "Animated values: move what CSS can't reach"
description: Make a chart bend from one shape into the next, while its total and its scale count along, with numbers that know how to travel.
sidebar_position: 14
kind: lesson
---

# Animated values: move what CSS can't reach

<!-- remake: python tools/studio/studio.py take css/animations/core/14-animated-values -->

You look at your steps for this week. You press **Month**, and there's a completely different line. Is it higher? Lower? You can't tell. The old one's gone, and you've nothing to compare it with.

Now let the old line *become* the new one:

<p><img src="../../../../images/css/animations/core/14-animated-values/opening.webp" alt="A clip of a dark chart with a green line. The pointer presses Month and then Year, quickly, one after another. The line bends into each new shape without stopping, the total runs from 8,214 to 9,106 and 7,630, and the numbers on the scale beside the line count with it" width="560"></p>

CSS has never heard of steps in a week. The line is drawn by Java, from numbers. So we'll move the **numbers**.

**Get ready to:**

- send a number somewhere, and get every number on the way
- turn it round while it's still travelling
- bend a whole line at once
- run your Java on every frame, for what never stands still

---

## Where you'd use it

<p><img src="../../../../images/css/animations/core/14-animated-values/uses.webp" alt="A clip of six small UIs that move by numbers: the bars of a frame-time graph, a camera gliding across a floor plan to a room, the levels of a mixer, a six-cornered skill chart that changes its shape, a heart rate that runs along, and a loudspeaker's volume fading out" width="866"></p>

---

## A number that travels

Set a number, and it's there at once: `8214`, and then `9106`. An **`AnimatedValue`** doesn't do that. You tell it where to *go*. It sets off, and it calls you on every frame: *I'm at 8,391 now. At 8,702. At 8,980.*

<p><img src="../../../../images/css/animations/core/14-animated-values/travel.webp" alt="A curve that rises from 8,214 to 9,106. Five dots on it have their numbers beside them. An arrow at each dot shows how fast it's going: long in the middle, and short near the end" width="866"></p>

You decide what to do with each number. Write it down, draw a line, turn a camera. It isn't tied to CSS at all.

It remembers one more thing: **how fast it's going.** If you send it somewhere else on the way, it doesn't stop and start again. It turns.

*(This one's CrystalGUI's own. On the web, you'd use a library for it.)*

---

## What you need

- **[Lesson 3: Easing and springs: decide how a movement feels](03-easing-and-springs.md), read.** The springs come back.
- **A fresh copy of [this lesson's mod](../../../../examples/css/animations/core/14-animated-values/),** open in the game. Copy the whole folder to a new place, such as
  `my-steps`, start the game from there, and open *Steps* from the launcher.
- **`src/main/java/com/example/mymod/StepsPage.java`,** open in your editor. Start the game again after each step.

### What's in the mod

A total, a scale and a line. Press **Week**, **Month** and **Year**, and everything jumps:

<p><img src="../../../../images/css/animations/core/14-animated-values/start.webp" alt="The Steps window. At the top are three buttons, Week, Month and Year. Under them is 8214 steps a day in large type, and a green line with seven corners, beside a scale from 0 to 15,000" width="560"></p>

You don't have to know how a line's drawn. [Build in Java](../../../svg/core/05-build-in-java.md) teaches that. Here, the drawing's done already, and you only need these:

| In the file | What it does |
|---|---|
| `show(steps, perDay, top)` | shows a week, a month or a year. Each button calls it. **This is what you'll change** |
| `drawLine(heights, top)` | draws the line through 30 heights |
| `drawScale(top)` | writes the numbers at the side |
| `spread(steps)` | makes 30 heights out of 7 days, or of 12 months |
| `all(now)` | all the numbers in an `AnimatedValue`, as a list |

---

## The total

### 1. Send a number on its way

Put this with the other fields, below `total`:

```java
    private final AnimatedValue average = new AnimatedValue(total,
            now -> total.setText("" + Math.round(now.value())), 0);
```

There are three things in the brackets:

- **`total`** is the element it belongs to. If that leaves the screen, the number stops.
- **`now -> …`** is what you do on every frame. `now.value()` is where it is at that moment. `Math.round` makes a whole number of it.
- **`0`** is where it starts.

In `show`, send it off, in place of `total.setText("" + perDay);`:

```java
        average.animateTo(0.6, CgEasings.EASE_OUT, perDay);
```

```java
import com.crystalgraphics.easing.CgEasings;
```

**`animateTo(0.6, …, perDay)`** is *be there in 0.6 seconds*. **Seconds, not milliseconds.** This isn't the web's `animate()`.

**You should see:** the total runs from one number to the next.

<p><img src="../../../../images/css/animations/core/14-animated-values/step-1.webp" alt="A clip of the total. The pointer presses Month, and 8214 runs up to 9106, fast at first and then slower" width="560"></p>

**If you don't:** if it takes minutes, you've written `600`.

---

### 2. Write it like a person

`9106` is hard to read. People write `9,106`. A CSS counter can't do that, but this is Java:

```java
    private final AnimatedValue average = new AnimatedValue(total,
            now -> total.setText(String.format(Locale.US, "%,d", Math.round(now.value()))), 0);
```

**`"%,d"`** is *a whole number, with commas in it*, and **`Locale.US`** says whose commas. In France, it'd be a space. *(The import's there already, because the scale does the same.)*

**You should see:** `9,106`. The comma's there all the way.

<p><img src="../../../../images/css/animations/core/14-animated-values/step-2.webp" alt="The total close up. It reads 9,106 steps a day, with a comma" width="560"></p>

**If you don't:** the comma goes before the `d`.

This is the first reason to do it in Java: **it's your text.** It could just as well say `2 h 31 min`.

---

### 3. Change your mind halfway

Press **Month**, and **Year** straight after, while the number's still going up. It turns round. It doesn't jump, and it doesn't wait.

A number that turns like that feels better on a **spring**. There's no time to choose. Let's make one for the whole page, since you'll need it again. It goes at the top, with the other `private static final` lines:

```java
    private static final CgSpringEasing GLIDE = CgSpringEasing.visual(0, 0.6, 0);
```

```java
        average.animateTo(GLIDE, perDay);
```

```java
import com.crystalgraphics.easing.CgSpringEasing;
```

**`visual(0, 0.6, 0)`** describes a spring by how it looks: no bounce, about `0.6` seconds, and no speed of its own to start with. The import for `CgEasings` can go.

**You should see:** press all three quickly. The total swings from one to the next in one long movement.

<p><img src="../../../../images/css/animations/core/14-animated-values/step-3.webp" alt="A clip of the total. Month, Year and Week are pressed quickly one after another, and the number turns round smoothly each time without stopping" width="560"></p>

**If you don't:** if it swings past the number and back, the first number in `visual` isn't `0`.

---

## The line

### 4. Bend it

What's a line? For the mod, it's 30 heights. So to bend it, 30 numbers have to travel. Do you need 30 `AnimatedValue`s? One will do. It can hold as many as you like, and they travel together. Put this one **below** `chart`, because that's what it draws on:

```java
    private final AnimatedValue shape = new AnimatedValue(chart,
            now -> drawLine(all(now), 15000), new float[POINTS]);
```

**`new float[POINTS]`** is where it starts: 30 zeros. And in `show`, in place of the call to `drawLine`:

```java
        shape.animateTo(GLIDE, spread(steps));
```

Now you see why the mod has a `spread`. A week has 7 days, and a month has 30. But a number can only travel to a number. So every line has 30 of them, whatever it shows.

**You should see:** **Week** and **Month** bend into each other. Then press **Year**. **The line shoots out of the top!** That's right, for now.

<p><img src="../../../../images/css/animations/core/14-animated-values/step-4.webp" alt="A clip of the chart. Month is pressed, and the line bends into a new shape. Then Year is pressed, and the line shoots up and out of the top of the chart, while the scale says 300,000" width="560"></p>

**If you don't:** if Java says `illegal forward reference`, the new field is above `chart`. If the new shape flashes up before the line bends into it, the old call to `drawLine` is still in `show`.

A week and a month have the same scale. A year is counted in steps a *month*: hundreds of thousands. But you're drawing with a top of `15000`, whatever's shown. *(If two lines have as many points as each other and share a scale, CSS can bend one into the other by itself, with `transition: d`. [Shapes](../../../svg/reference/shapes.md#change-one-shape-into-another) shows how. From here on, it couldn't.)*

---

### 5. Let the scale travel, too

The top of the scale is a number as well. So let it travel with the others. **One more number, in the same `AnimatedValue`:**

```java
    private final AnimatedValue shape = new AnimatedValue(chart, now -> {
        drawScale(now.value(POINTS));
        drawLine(all(now), now.value(POINTS));
    }, new float[POINTS + 1]);
```

The heights are numbers `0` to `29`. So number `30`, which is `POINTS`, is the top. Now `show` has to send 31 of them. Replace the lines for the scale and the shape:

```java
        float[] goal = Arrays.copyOf(spread(steps), POINTS + 1);
        goal[POINTS] = top;
        shape.animateTo(GLIDE, goal);
```

**`Arrays.copyOf(…, POINTS + 1)`** is the same list, with room for one more at the end.

**You should see:** the line bends, and the scale counts beside it. Press **Year**: the line stays in its place, and the numbers race up.

<p><img src="../../../../images/css/animations/core/14-animated-values/step-5.webp" alt="A clip of the chart. Year is pressed. The line bends calmly into the shape of the year while the scale counts from 15,000 up to 300,000 beside it" width="560"></p>

**If you don't:** if the numbers beside it say `0`, `goal[POINTS] = top` is missing. Then the line has nothing to measure itself against, and it's gone as well.

Why not a second `AnimatedValue` for the top? They'd set off together. But one might arrive a frame before the other. Then the line and its scale wouldn't agree. **What belongs together travels together.**

---

## When it shouldn't travel

Close the window and open it again. Did you expect the total to run up from `0`? It doesn't, though `show` was called. **An `AnimatedValue` whose element isn't on the screen yet doesn't travel.** Nobody could see it, so it's there at once.

That's how it should be. They've opened this to see how far they walked, and the answer is there. **Movement should answer a question:** *where did it go? What changed?* When a window opens, nobody has asked yet.

There are other moments like that, such as when somebody drags a line and it has to stay under their hand. For those, **`snapTo`** puts a number where you want it, without the way:

```java
average.snapTo(8214);
```

---

## When it never arrives

An `AnimatedValue` always has somewhere to go. A flag in the wind hasn't. It goes on for ever, and it's never the same. For that, run your own Java **on every frame**. Open *Wind* from the launcher:

<p><img src="../../../../images/css/animations/core/14-animated-values/wind.webp" alt="A clip of a dial with a red needle that swings to one place after another without ever stopping, and beside it a red flag that waves" width="460"></p>

The flag has a clock, and draws itself again on each frame:

```java
        document().scheduler().every(this, delta -> {
            seconds += delta;
            wave();
        });
```

- **`every(this, …)`** is *on every frame, as long as this page is on the screen*. You don't have to stop it.
- **`delta`** is how many seconds have gone by since the last frame. On a fast computer it's small, and on a slow one it's bigger. So the flag waves equally fast on both.

The needle shows what you've learned. Every `0.4` seconds there's a new gust, and the needle's sent somewhere new, long before it has arrived:

```java
        document().scheduler().repeat(this, 0.4, () -> {
            float gust = (float) (Math.random() * 180 - 90);
            wind.animateTo(CgSpringEasing.visual(0.3, 0.7, 0), gust);
        });
```

It's never late, and it never jerks. **`after(this, 3, …)`** is the third of these: *once, three seconds from now*. All of this belongs in `connected()`, which CrystalGUI calls when your page comes onto the screen.

---

## Which one?

| Use | When |
|---|---|
| **CSS** | it's a size, a place or a colour, and you know it beforehand |
| **[animate()](11-make-animations.md)** | it's still CSS, but only Java knows the numbers |
| **`AnimatedValue`** | it isn't CSS. It's a number of yours, with somewhere to go |
| **the scheduler** | it has nowhere to go: it's for ever, or for later |

Take the first one that can do it. The first two can go on moving smoothly even when your Java's busy, if they only move, turn, stretch or fade something: [Lesson 15](15-mistakes.md#6-take-the-load-off-the-bar) shows it. The last two never can, because they *are* your Java.

---

## Try it yourself

**Let the line bounce a little,** and the total not. A number that swings past `9,106` and back would look like a mistake. A line may.

You need a second spring. Which of the three numbers in `visual` is the bounce?

<details>
<summary>Show the answer</summary>

```java
    private static final CgSpringEasing BEND = CgSpringEasing.visual(0.35, 0.6, 0);
```

```java
            shape.animateTo(BEND, goal);
```

The scale bounces with it, because it's in the same `AnimatedValue`. Do you like that? If not, take it out of there again. But then they'll disagree for a moment. Now you know what it costs.

</details>

---

## The finished files

This is the file you changed. The rest are the same as in the mod you started with. You can also open them all in [the finished
mod](../../../../examples/css/animations/core/14-animated-values-finished/).

<details>
<summary><code>src/main/java/com/example/mymod/StepsPage.java</code></summary>

```java
package com.example.mymod;

import com.crystalgraphics.easing.CgSpringEasing;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.style.animation.AnimatedValue;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

import java.util.Arrays;
import java.util.Locale;

/** How far somebody walked: a total, a scale and a line. */
public final class StepsPage extends UIElement {

    /** Steps on each day of a week, on each day of a month, and in each month of a year. */
    private static final int[] WEEK = {6200, 9800, 7400, 11300, 8100, 5200, 9500};
    private static final int[] MONTH = {8900, 10600, 10200, 11500, 6000, 6500, 9000, 7500, 12300, 15000,
            8800, 7400, 7700, 6800, 9900, 9800, 10500, 8600, 7800, 8100,
            7400, 10200, 10700, 12400, 8500, 7400, 7100, 7900, 8900, 12780};
    private static final int[] YEAR = {183000, 209000, 199000, 229000, 262000, 273000,
            254000, 253000, 257000, 243000, 230000, 192950};

    /** How many points the line has, whatever it shows. */
    private static final int POINTS = 30;
    private static final CgSpringEasing GLIDE = CgSpringEasing.visual(0, 0.6, 0);

    private final UIText total = text("total", "0");
    private final AnimatedValue average = new AnimatedValue(total,
            now -> total.setText(String.format(Locale.US, "%,d", Math.round(now.value()))), 0);
    private final UIText topLabel = text("label", "0");
    private final UIText middleLabel = text("label", "0");
    private final SvgShape line = SvgShape.polyline();
    private final SvgShape under = SvgShape.polygon();
    private final SvgElement chart = new SvgElement().viewBox(0, 0, 440, 200);
    private final AnimatedValue shape = new AnimatedValue(chart, now -> {
        drawScale(now.value(POINTS));
        drawLine(all(now), now.value(POINTS));
    }, new float[POINTS + 1]);

    public StepsPage() {
        addClass("page");
        line.addClass("line");
        under.addClass("under");
        chart.addClass("chart");
        chart.append(under);
        chart.append(line);

        append(box("ranges", range("Week", WEEK, 8214, 15000), range("Month", MONTH, 9106, 15000),
                        range("Year", YEAR, 7630, 300000)),
                box("sum", total, text("label", "steps a day")),
                box("plot", box("scale", topLabel, middleLabel, text("label", "0")), chart));
        show(WEEK, 8214, 15000);
    }

    /** Shows these steps: so many a day, and a scale that ends at `top`. */
    private void show(int[] steps, int perDay, int top) {
        average.animateTo(GLIDE, perDay);
        float[] goal = Arrays.copyOf(spread(steps), POINTS + 1);
        goal[POINTS] = top;
        shape.animateTo(GLIDE, goal);
    }

    private Button range(String name, int[] steps, int perDay, int top) {
        Button button = new Button(name);
        button.onPressed.connect(() -> show(steps, perDay, top));
        return button;
    }

    private void drawScale(float top) {
        topLabel.setText(hundreds(top));
        middleLabel.setText(hundreds(top / 2));
    }

    private static String hundreds(float steps) {
        return String.format(Locale.US, "%,d", Math.round(steps / 100) * 100);
    }

    /** Draws the line through these heights, from left to right. One that's as high as `top` touches the top. */
    private void drawLine(float[] heights, float top) {
        float[] points = new float[2 * POINTS];
        for (int i = 0; i < POINTS; i++) {
            points[2 * i] = 440f * i / (POINTS - 1);
            points[2 * i + 1] = 200 - 200 * heights[i] / top;
        }
        line.points(points);

        float[] filled = Arrays.copyOf(points, points.length + 4);
        filled[points.length] = 440;
        filled[points.length + 1] = 200;
        filled[points.length + 3] = 200;
        under.points(filled);
    }

    /** Any number of steps as 30 heights, with the ones between two days filled in. */
    private static float[] spread(int[] steps) {
        float[] heights = new float[POINTS];
        for (int i = 0; i < POINTS; i++) {
            float at = (steps.length - 1f) * i / (POINTS - 1);
            int before = (int) at;
            int after = Math.min(before + 1, steps.length - 1);
            heights[i] = steps[before] + (steps[after] - steps[before]) * (at - before);
        }
        return heights;
    }

    /** All the numbers in it, as they are now. */
    private static float[] all(AnimatedValue now) {
        float[] numbers = new float[now.size()];
        for (int i = 0; i < numbers.length; i++) {
            numbers[i] = now.value(i);
        }
        return numbers;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }

    private static UIElement box(String name, UIElement... inside) {
        UIElement box = new UIElement();
        box.addClass(name);
        box.append(inside);
        return box;
    }
}
```

</details>

The stylesheet is just as you got it:

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/steps.css</code></summary>

```css
/* A total, a scale and a line */

.page {
    width: 100%;
    height: 100%;
    padding: 22px 26px;
    gap: 16px;
    background: #10161f;
}

.page * {
    font-size: 16px;
}

.ranges {
    flex-direction: row;
    gap: 6px;
}

.ranges button {
    height: 34px;
    padding: 0 18px;
    border: none;
    border-radius: 17px;
    background: #222c3b;
    color: #ffffff;
}

.sum {
    flex-direction: row;
    align-items: baseline;
    gap: 10px;
}

.page .total {
    color: #ffffff;
    font-size: 52px;
    font-weight: bold;
}

.label {
    color: #8b98ad;
}

.plot {
    flex-direction: row;
    gap: 14px;
}

.scale {
    justify-content: space-between;
    align-items: flex-end;
    width: 56px;
    height: 200px;
}

.scale .label {
    font-size: 14px;
}

.chart {
    width: 438px;
    height: 200px;
    border-bottom: 1px solid #33405480;
}

.line {
    fill: none;
    stroke: #4fdc8b;
    stroke-width: 4px;
    stroke-linejoin: round;
    stroke-linecap: round;
}

.under {
    fill: #4fdc8b22;
}
```

</details>

---

## You can now

- send any number on a journey, and do what you like with it on the way
- change its mind without a jolt
- keep things in step by letting them travel together
- run Java on every frame, or later, or over and over

---

## Next

You've seen every way to make something move. That leaves the days when you've written it all, and *nothing* moves. [Lesson 15: Mistakes: find out why it doesn't move, or stutters](15-mistakes.md) is a page that's broken in six places, and you'll mend it.
