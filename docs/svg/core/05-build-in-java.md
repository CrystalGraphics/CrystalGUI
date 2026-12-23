---
title: "Build a drawing in Java: as many shapes as you have numbers"
description: Turn a list of numbers into a bar chart, with your Java drawing a bar for each one and working out where it goes.
sidebar_position: 6
kind: lesson
---

# Build a drawing in Java: as many shapes as you have numbers

<!-- remake: python tools/studio/studio.py take svg/core/05-build-in-java -->

Every shape so far, you typed yourself. That's fine for a bell. But say you've been learning the guitar, and you've written down how many minutes you practised each day:

<p><img src="../../../images/svg/core/05-build-in-java/opening.webp" alt="On the left, seven days and their minutes: Monday 40, Tuesday 70, Wednesday 25, Thursday 55, Friday 80, Saturday 35, Sunday 60. On the right, a bar chart of the same week, with a blue bar for each day. Friday's is the tallest, and it's gold" width="880"></p>

You could draw seven rectangles for that. Next week you'd have to draw them all again. **So let your Java draw them.** It can count, it never gets bored, and it doesn't mind doing it every time the window opens.

**Get ready to:**

- make a shape in Java, and put it in a drawing
- work out why a tall bar has to start higher up
- draw the whole week with one loop
- pick out the best day by itself

---

## Where you'd use it

Whenever the number of shapes depends on something you can't know while you're drawing:

<p><img src="../../../images/svg/core/05-build-in-java/uses.webp" alt="Six small pieces of UI: a fight's damage as a jagged red line, sound levels as thin bars, votes for three answers, frame times with one tall red spike, a phone's battery through the day, and four players' health bars" width="866"></p>

---

## A shape is an element

You've made buttons in Java, and appended them to a page:

```text
page.append(new Button("Accept"));
```

A drawing works in the same way. It holds shapes instead of buttons, and a shape is made by naming it:

```text
chart.append(SvgShape.rect(6, 60, 12, 40));
```

**Those four numbers are the ones you'd write in the file,** in the same order: `x`, `y`, `width` and `height`. So this line is `<rect x="6" y="60" width="12" height="40"/>`, said in Java.

<p><img src="../../../images/svg/core/05-build-in-java/numbers.webp" alt="A bar on squared paper. Its left edge is 6 across from the paper's edge, its top is 60 down, it's 12 wide and 40 high, and it stands on a line that's 100 down" width="620"></p>

---

## What you need

- **[Introduction to SVG](../introduction/01-introduction-to-svg.md), finished,** and a little Java: a variable, a method and a `for` loop.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/05-build-in-java/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-practice`, start the game
  from there, and open *Practice* from the launcher.
- **Two of its files open in your editor:**
  - `src/main/java/com/example/wolfquest/ChartPage.java`, the page
  - `src/main/resources/assets/wolfquest/ui/styles/practice.css`, the stylesheet

### What's in the mod

*Practice* has a title and an empty sheet of squared paper:

<p><img src="../../../images/svg/core/05-build-in-java/start.webp" alt="The Practice window. Under the title, Guitar practice, is an empty numbered grid" width="400"></p>

This is the page. There's no `.svg` file for the chart, because your Java is going to make all of it:

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class ChartPage extends UIElement {

    private final SvgElement chart = new SvgElement().viewBox(0, 0, 120, 120);

    public ChartPage() {
        addClass("page");
        chart.addClass("chart");

        UIText title = new UIText("Guitar practice");
        title.addClass("title");
        append(title, chart);
    }
}
```

- **`new SvgElement()`** with nothing in the brackets is an empty drawing. The potion you showed on your quest panel had a file's name there.
- **`.viewBox(0, 0, 120, 120)`** gives it its paper. The four numbers are the ones from a drawing's first line.
- **`chart` is a field,** above the constructor, so every method in this class can draw on it.

> **When does this run?** `public ChartPage()` is the page's **constructor**, and Java runs it once each time the window opens. Java isn't read again when you save, as CSS is. **So after each
> step that changes the Java, close the game and start it again.**

---

## Draw a bar

### 1. Put one on the paper

Monday was 40 minutes. Let's make one minute one unit high, and stand the bars on the line that's 100 down. At the end of the constructor, under `append(title, chart);`, add:

```java
        SvgShape bar = SvgShape.rect(6, 60, 12, 40);
        chart.append(bar);
```

- **`SvgShape.rect(…)`** makes the shape. Nobody can see it yet.
- **`chart.append(bar)`** puts it on the paper.

`SvgShape` comes from another package, so it needs a line with the other `import`s at the top:

```java
import com.crystalgraphics.svg.element.SvgShape;
```

Start the game, and open *Practice*.

**You should see:** a black bar near the left, from 60 down to 100.

<p><img src="../../../images/svg/core/05-build-in-java/step-1.webp" alt="The grid with one black bar on it, near the left. Its top is at 60 and its foot is at 100" width="360"></p>

**If you don't:** if the game doesn't start, look for the first `error:` that Gradle printed. If it's *cannot find symbol*, the `import` is missing.

It's black for the reason you'd expect: nobody has coloured it.

---

### 2. Give it a class

You could set its colour in Java. **But its looks are the stylesheet's job,** as they were in [Lesson 1, SVG and CSS: who decides what](01-svg-and-css.md). Java gives it a class. Add this line between the two you have:

```java
        bar.addClass("bar");
```

And at the end of `practice.css`:

```css
.bar {
    fill: #4d7cfe;
}
```

**You should see:** a blue bar. From now on, you can change that blue and save, and you don't have to restart for it.

<p><img src="../../../images/svg/core/05-build-in-java/step-2.webp" alt="The same bar, now blue" width="360"></p>

**If you don't:** if it's still black, check that the word in `addClass` is the same as the one after the dot in your CSS.

---

### 3. Draw Tuesday

Each bar is 12 wide, and there should be a gap of 4 before the next one. Monday starts at 6. **Where does Tuesday start?**

<details>
<summary>The answer</summary>

At `22`. That's 6, and 12 for Monday's bar, and 4 for the gap. So each bar starts 16 further along than the last.

</details>

Tuesday was 70 minutes. Change only what you've worked out, and the height, and add this under the first bar:

```java
        SvgShape second = SvgShape.rect(22, 60, 12, 70);
        second.addClass("bar");
        chart.append(second);
```

**Guess before you look:** Monday stands on the line at 100. Will Tuesday?

**You should see:** a second bar that goes *down* past the line, and off the bottom of the paper.

<p><img src="../../../images/svg/core/05-build-in-java/step-3.webp" alt="Two blue bars. The first stands on 100. The second starts at the same height and hangs down past it, off the bottom of the grid" width="360"></p>

That's right for what we wrote, and it isn't what we want. **`y` is where a rectangle's *top* is.** Both bars have their tops at 60, so the taller one has to go further down. The next step puts it right.

**If you don't:** check that you've appended `second`, and not `bar` twice.

---

### 4. Stand it on the floor

Every bar should end at 100. So a taller bar has to *start higher up*. How much higher? As much as it's tall:

<p><img src="../../../images/svg/core/05-build-in-java/floor.webp" alt="Two bars on a floor at 100. Next to Monday's it says 100 take away 40 is 60, and next to Tuesday's, 100 take away 70 is 30" width="620"></p>

**The top is the floor, less the height.** For Monday that's `100 - 40`, which is the 60 you started with. Work out Tuesday's, and put it in place of the `60`:

```java
        SvgShape second = SvgShape.rect(22, 30, 12, 70);
```

**You should see:** two bars standing on the same line.

<p><img src="../../../images/svg/core/05-build-in-java/step-4.webp" alt="Two blue bars, both standing on the line at 100. The second is taller" width="360"></p>

**If you don't:** if Tuesday floats or sinks, its top and its height don't add up to 100.

That sum is the only maths in a bar chart. You've done it twice now, so let Java have it.

---

## Let Java count

### 5. Put it in a method

There were two sums for each bar: where it starts, and where its top is. Write them down once, in a method. Put this under the constructor, above the last `}`:

```java
    // Draws one day's bar. Day 0 is Monday
    private void addBar(int day, int minutes) {
        int left = 6 + 16 * day;
        int top = 100 - minutes;

        SvgShape bar = SvgShape.rect(left, top, 12, minutes);
        bar.addClass("bar");
        chart.append(bar);
    }
```

Read it with Tuesday in mind. `day` is `1`, because we count from 0, and `minutes` is `70`:

| Line | What it works out for Tuesday |
|---|---|
| `int left = 6 + 16 * day;` | 6 and one step of 16, which is 22 |
| `int top = 100 - minutes;` | the floor less 70, which is 30 |
| `SvgShape.rect(left, top, 12, minutes)` | the rectangle you wrote by hand |

Now delete the six lines you added in the constructor, and write these two instead:

```java
        addBar(0, 40);
        addBar(1, 70);
```

**You should see:** the same two bars. Nothing has changed, and that's right: Java has worked out the numbers you worked out yourself.

**If you don't:** if Tuesday is on top of Monday, both lines have the same day.

---

### 6. Draw the whole week

Now the rest is one line for each day. Or it's one loop. First, keep the numbers in a list. Put this above `chart`, with the fields:

```java
    private final int[] week = {40, 70, 25, 55, 80, 35, 60};
```

Then replace the two `addBar` lines in the constructor with this:

```java
        for (int day = 0; day < week.length; day++) {
            addBar(day, week[day]);
        }
```

**`for`** runs the line inside it once for each day: with `day` at 0, then 1, and so on up to 6. `week[day]` is that day's minutes.

**You should see:** seven bars.

<p><img src="../../../images/svg/core/05-build-in-java/step-6.webp" alt="Seven blue bars of different heights, all standing on the same line" width="360"></p>

**If you don't:** if the last bar is missing, or the game says `ArrayIndexOutOfBoundsException`, check that the loop says `day < week.length`, and not `<=`.

**Change a number in the list and restart.** Then add an eighth day. You're not drawing any more. You're only writing down what happened.

> In your own app, the list comes from wherever your numbers are: a file, a server, or the game. The drawing doesn't care.

---

## Finish it

### 7. Name the days

A bar without a name could be anything. The names are a list too, so put them at the top of the class, above `week`:

```java
    private static final String[] DAYS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
```

Then, at the end of `addBar`, under `chart.append(bar);`, write each name below its bar:

```java
        SvgText name = SvgText.text(DAYS[day]).at(left + 6, 112);
        name.addClass("day");
        chart.append(name);
```

- **`SvgText.text("Mon")`** is a word in a drawing. In a file it would be `<text>Mon</text>`.
- **`.at(left + 6, 112)`** puts it halfway along the bar, and a little below the floor.

It needs an `import`, like the shape did:

```java
import com.crystalgraphics.svg.element.SvgText;
```

And it needs a look. Add this to `practice.css`:

```css
.day {
    fill: #aab3c2;
    font-size: 7px;
    text-anchor: middle;
}
```

**`text-anchor: middle`** centres the word on the place you gave it. Without it, that place is where the word *starts*.

**You should see:** a small grey name under each bar.

<p><img src="../../../images/svg/core/05-build-in-java/step-7.webp" alt="The seven bars, with Mon, Tue, Wed, Thu, Fri, Sat and Sun written under them" width="360"></p>

**If you don't:** if the words are huge, check that the size is `7px`. It's in the drawing's units, so they grow with it.

---

### 8. Find the best day

Which day was the longest? You can see it in a second, and Java has to look through the list. Add this method under `addBar`:

```java
    // The longest anybody practised on one day
    private int longest() {
        int longest = 0;
        for (int minutes : week) {
            longest = Math.max(longest, minutes);
        }
        return longest;
    }
```

It starts at 0 and looks at each day in turn, and `Math.max` keeps whichever is bigger. Now ask, for each bar, whether it's that one. In `addBar`, just above `chart.append(bar);`, add:

```java
        if (minutes == longest()) {
            bar.addClass("best");
        }
```

**Java decides which bar is special. CSS decides what special looks like.** Add this at the end of `practice.css`:

```css
.best {
    fill: #ffd257;
}
```

**You should see:** the same chart, with Friday in gold.

<p><img src="../../../images/svg/core/05-build-in-java/step-8.webp" alt="The seven bars and their names on the squared paper. Friday's bar is gold" width="360"></p>

**If you don't:** if Friday is blue, check that `.best` comes *after* `.bar` in the stylesheet. The bar has both classes, and the later rule wins.

Now change Friday to `20`, and restart. **Tuesday turns gold, and you didn't tell it to.** That's what you get for letting Java look. Put Friday back.

---

### 9. Put the squared paper away

It has done its job. Take the grid out of the `.chart` rule, and give the bars round corners. Change these two rules, and save:

```css
.chart {
    width: 360px;
    height: 360px;
}
```

```css
.bar {
    fill: #4d7cfe;
    rx: 3px;
}
```

`rx` is the corner's size, as it is on a `rect` in a file.

**You should see:** the finished chart.

<p><img src="../../../images/svg/core/05-build-in-java/finished.webp" alt="The finished Practice window: seven bars with round corners and their days. Friday's is the tallest, and it's gold" width="460"></p>

**If you don't:** if the grid is still there, both of its lines have to go: `background` and `background-size`.

---

## The same list, as a line

A line chart needs one shape instead of seven. A `polyline` goes through as many points as you give it, so the loop makes a list of points:

```java
    private void addLine() {
        float[] points = new float[week.length * 2];        // an x and a y for each day
        for (int day = 0; day < week.length; day++) {
            points[day * 2] = 12 + 16 * day;
            points[day * 2 + 1] = 100 - week[day];
        }
        SvgShape line = SvgShape.polyline(points);
        line.addClass("line");
        chart.append(line);
    }
```

```css
.line {
    fill: none;
    stroke: #ffd257;
    stroke-width: 3px;
    stroke-linejoin: round;
    stroke-linecap: round;
}
```

<p><img src="../../../images/svg/core/05-build-in-java/line.webp" alt="The same week as a gold line that goes up and down through seven points" width="360"></p>

It's the same sum: the floor, less the minutes.

---

## Every shape, in Java

You know what the numbers mean already. They're in the order you'd write them in the file:

| In the file | In Java |
|---|---|
| `<circle cx="60" cy="60" r="40"/>` | `SvgShape.circle(60, 60, 40)` |
| `<ellipse cx="60" cy="60" rx="50" ry="28"/>` | `SvgShape.ellipse(60, 60, 50, 28)` |
| `<rect x="6" y="60" width="12" height="40"/>` | `SvgShape.rect(6, 60, 12, 40)` |
| `<line x1="20" y1="95" x2="100" y2="25"/>` | `SvgShape.line(20, 95, 100, 25)` |
| `<polyline points="15,90 45,35 75,85"/>` | `SvgShape.polyline(15, 90, 45, 35, 75, 85)` |
| `<polygon points="60,20 105,95 15,95"/>` | `SvgShape.polygon(60, 20, 105, 95, 15, 95)` |
| `<path d="M15 80 Q60 0 105 80"/>` | `SvgShape.path("M15 80 Q60 0 105 80")` |
| `<text x="60" y="70">Hi</text>` | `SvgText.text("Hi").at(60, 70)` |
| `class="bar"` | `.addClass("bar")` |
| `id="monday"` | `.id("monday")` |

**You can start from a file and add to it, too.** `new SvgElement("wolfquest:textures/gui/map.svg")` has everything that's in the file, and `append(…)` puts your shapes in front of it.

[SVG in Java](../reference/java.md) has the rest, such as groups and gradients.

---

## Try it yourself

**Write the best day's minutes above its bar,** so that Friday says `80`. You've got a place in the code that only runs for the best day already.

How far down should the number be? It has to end up a little above the bar's top.

<details>
<summary>Show the answer</summary>

`top` is where the bar starts, so `top - 4` is just above it:

```java
        if (minutes == longest()) {
            bar.addClass("best");

            SvgText number = SvgText.text("" + minutes).at(left + 6, top - 4);
            number.addClass("day");
            chart.append(number);
        }
```

`"" + minutes` turns the number into words, because `text(…)` wants a `String`. The class `day` already centres it and sets its size.

<p><img src="../../../images/svg/core/05-build-in-java/answer.webp" alt="The finished chart, with a small 80 above Friday's gold bar" width="360"></p>

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/05-build-in-java-finished/).

<details>
<summary><code>src/main/java/com/example/wolfquest/ChartPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgraphics.svg.element.SvgText;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class ChartPage extends UIElement {

    private static final String[] DAYS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

    private final int[] week = {40, 70, 25, 55, 80, 35, 60};
    private final SvgElement chart = new SvgElement().viewBox(0, 0, 120, 120);

    public ChartPage() {
        addClass("page");
        chart.addClass("chart");

        UIText title = new UIText("Guitar practice");
        title.addClass("title");
        append(title, chart);

        for (int day = 0; day < week.length; day++) {
            addBar(day, week[day]);
        }
    }

    // Draws one day's bar. Day 0 is Monday
    private void addBar(int day, int minutes) {
        int left = 6 + 16 * day;
        int top = 100 - minutes;

        SvgShape bar = SvgShape.rect(left, top, 12, minutes);
        bar.addClass("bar");
        if (minutes == longest()) {
            bar.addClass("best");
        }
        chart.append(bar);

        SvgText name = SvgText.text(DAYS[day]).at(left + 6, 112);
        name.addClass("day");
        chart.append(name);
    }

    // The longest anybody practised on one day
    private int longest() {
        int longest = 0;
        for (int minutes : week) {
            longest = Math.max(longest, minutes);
        }
        return longest;
    }
}
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/practice.css</code></summary>

```css
/* The practice chart */

.page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 12px;
    background: #171a21;
    color: #f2f4f8;
}

.title {
    font-size: 28px;
    font-weight: bold;
}

.chart {
    width: 360px;
    height: 360px;
}

.bar {
    fill: #4d7cfe;
    rx: 3px;
}

.day {
    fill: #aab3c2;
    font-size: 7px;
    text-anchor: middle;
}

.best {
    fill: #ffd257;
}
```

</details>

---

## You can now

- make any shape in Java, and put it in a drawing
- turn a number into a height, and stand it on a floor
- draw a list of any length with one loop
- let Java choose what's special, and CSS choose how it looks

---

## Next

Your chart is right on the day you open it. But some numbers don't hold still. [Lesson 6, Change a drawing while it's on the screen](06-change-a-drawing.md) has a dragon with a health bar, and a button to hit it with.
