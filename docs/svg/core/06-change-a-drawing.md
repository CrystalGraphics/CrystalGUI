---
title: "Change a drawing while it's on the screen"
description: Give a dragon a health bar that drops when it's hit, turns red when it's low, cracks, and makes its eyes burn.
sidebar_position: 7
kind: lesson
---

# Change a drawing while it's on the screen

<!-- remake: python tools/studio/studio.py take svg/core/06-change-a-drawing -->

A drawing is right at the moment you make it. But health drops, downloads fill up and batteries run out. A drawing has to keep up with them, while somebody's watching.

Here's a dragon having a bad day:

<p><img src="../../../images/svg/core/06-change-a-drawing/finished.webp" alt="A clip of a dragon's head above a long gold health bar. A button called Hit it is pressed again and again. Each time, the gold drops at once, a white piece is left behind and then drains away, and a crack stays in the bar. As the health gets lower, the dragon's eyes and a glow behind it burn brighter. At the end, the bar turns red" width="600"></p>

Look at what happens on each hit. The bar gets shorter. A **white piece** shows what the hit took, and then drains away. There's a new crack, and the dragon gets a little angrier. **All of that comes from one number.**

**Get ready to:**

- run your own code when a button is pressed
- find a shape in a drawing, and change it
- let CSS make the change look good
- add shapes, and take them away again

---

## Where you'd use it

Health bars are only the start. Anything that goes up and down can be drawn like this:

<p><img src="../../../images/svg/core/06-change-a-drawing/uses.webp" alt="Six small pieces of UI: a phone's battery at 18 percent in red, a disk that's nearly full, a password's strength in three pieces, a runner's stamina as a ring, a download at 64 percent, and a glass of water that's half full" width="866"></p>

---

## One number, and everything that follows it

Think of a puppet. There's one hand above it, and when the hand moves, the arms, the legs and the head all move. Nobody moves the arm by itself.

<p><img src="../../../images/svg/core/06-change-a-drawing/one-number.webp" alt="In the middle is health = 80. Four arrows go from it to four small pictures: a bar that's 80 wide, a bar that's turned red, a pair of glowing eyes, and a bar with a crack in it" width="860"></p>

**Your number is the hand.** When it changes, one method looks at it, and makes the whole drawing match. You'll never write *"make the bar a bit shorter"* in one place and *"make the eyes a bit brighter"* in another,
so they can't disagree.

---

## What you need

- **[Lesson 5, Build a drawing in Java: as many shapes as you have numbers](05-build-in-java.md)** helps, because it shows where the Java goes. You don't need its code.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/06-change-a-drawing/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-boss`, start the game from there,
  and open *Boss fight* from the launcher.
- **Two of its files open in your editor:**
  - `src/main/java/com/example/wolfquest/BossPage.java`, the page
  - `src/main/resources/assets/wolfquest/ui/styles/boss.css`, the stylesheet

### What's in the mod

*Boss fight* shows a sleepy dragon with a full health bar. There's nothing you can do to it yet:

<p><img src="../../../images/svg/core/06-change-a-drawing/start.webp" alt="The Boss fight window. A grey dragon's head with dull eyes, under the name Vael of the Ashen Peak, above a full gold bar" width="560"></p>

The bar is three rectangles in `boss.svg`, one on top of another:

```xml
  <rect class="empty" x="20" y="138" width="200" height="12" fill="#2a2530"/>
  <rect id="lost" class="lost" x="20" y="138" width="200" height="12" fill="white"/>
  <rect id="health" class="health" x="20" y="138" width="200" height="12" fill="#e0a83a"/>
```

At the back is the empty part, which never changes. In front of it is a white one called `lost`, and in front of that is the gold one, called `health`. They're all `200` wide, so you can only see the gold.

**Two of them have an `id`.** That's the name your Java will use to find them.

This is the page. It keeps the drawing in a **field** called `boss`, so every method in the class can reach it:

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class BossPage extends UIElement {

    private final SvgElement boss = new SvgElement("wolfquest:textures/gui/boss.svg");

    public BossPage() {
        addClass("page");
        boss.addClass("boss");

        UIText name = new UIText("Vael of the Ashen Peak");
        name.addClass("name");

        UIElement buttons = new UIElement();
        buttons.addClass("buttons");

        append(name, boss, buttons);
    }
}
```

---

## Hit it

### 1. Run some code when a button is pressed

First you need something to press. At the end of the constructor, under `append(name, boss, buttons);`, add:

```java
        Button hit = new Button("Hit it");
        hit.onPressed.connect(() -> boss.shape("health").width(170));
        buttons.append(hit);
```

And at the top, with the other `import`s:

```java
import com.crystalgui.widget.control.Button;
```

The middle line does all the work. Take it one piece at a time:

| Piece | What it says |
|---|---|
| `hit.onPressed` | when this button is pressed |
| `.connect(() -> …)` | run what comes after the arrow |
| `boss.shape("health")` | find the shape in the drawing with `id="health"` |
| `.width(170)` | and make it 170 wide |

Start the game, and press the button.

**You should see:** the bar gets shorter at its right end, and the white one shows behind it.

<p><img src="../../../images/svg/core/06-change-a-drawing/step-1.webp" alt="The dragon with a Hit it button. The gold bar is a bit shorter, and there's a white piece at its end" width="560"></p>

**If you don't:** if nothing happens, look in the log for `nothing in the drawing has that id`. It names the word you wrote in `shape("…")`.

**Now press it again.** Nothing. The dragon is only ever going to have 170, because that's the number you wrote.

---

### 2. Remember how much is left

Each hit should take 30 *from what's left*. So Java has to remember what's left, and a field is where it does that. Add one under `boss`:

```java
    private int health = 200;
```

It starts at 200, and it's still there the next time somebody presses the button. Now use it. Change the line with `connect` to this:

```java
        hit.onPressed.connect(() -> {
            health = health - 30;
            boss.shape("health").width(health);
        });
```

There are two lines to run now, so they're in curly brackets. The first takes 30 away, and the second draws what's left. **The bar is 200 wide when the health is 200,** so the same number does for both.

**You should see:** the bar get shorter each time you press.

**If you don't:** if it still stops at 170, there's a `170` left in the second line.

Keep pressing, though. After the seventh hit, the health is `-10`, which makes no sense.

---

### 3. Put the drawing in charge of one method

The white bar should follow too. And soon there'll be a colour, the eyes and the cracks. If every button had to remember all of those, one of them would forget. **So let's have one method that makes the whole drawing match the number,** and call it whenever the number changes.

Add these two under the constructor:

```java
    private void hurt(int damage) {
        health = Math.max(0, health - damage);
        show();
    }

    // Makes the drawing match the health
    private void show() {
        boss.shape("health").width(health);
        boss.shape("lost").width(health);
    }
```

- **`hurt(…)`** changes the number. `Math.max(0, …)` picks the bigger of the two, so it can never go below 0.
- **`show()`** changes the drawing. It doesn't know what happened. It only looks at `health`.

Now the button only has to say who gets hurt, and how much:

```java
        hit.onPressed.connect(() -> hurt(30));
```

**You should see:** both bars get shorter together, so there's no white any more. The bar stops when it's empty.

**If you don't:** if the white one stays long, check that `show()` has a line for `"lost"`.

You've lost the white piece for now. The next step brings it back, and it does it properly.

---

## Make it look good

### 4. Let the white piece lag behind

In a good fighting game, a hit takes health *at once*, and the piece it took hangs there for a moment. Your Java has done its part already: it says where both bars should end up. **How they get there is a job for CSS.** Add this at the end of `boss.css`:

```css
.health {
    transition: width 0.15s;
}

.lost {
    transition: width 0.5s 0.4s;
}
```

You know `transition` from your quest panel. The gold one gets there in `0.15s`, which is nearly at once. The white one has **two** times: it takes `0.5s`, after waiting for `0.4s`.

**You should see:** the gold drops, a white piece is left behind, and then it drains away.

<p><img src="../../../images/svg/core/06-change-a-drawing/step-4.webp" alt="A clip of three hits. Each time, the gold drops at once, and a white piece follows it a moment later" width="560"></p>

**If you don't:** if they still move together, check that the second time in `.lost` is there. Without it, there's no wait.

**Try it with `2s 0s`,** then with `0.1s 1s`. Which one feels like a heavy hit?

> **Leave `width` out of these rules.** If your stylesheet says how wide a bar is, it beats the number from Java, and nothing would ever move.

---

### 5. Warn when it's nearly over

When there's a quarter left, the bar should turn red. That's a different *look*, so it's a class. Add a line at the end of `show()`:

```java
        boss.toggleClass("low", health <= 50);
```

It gives the drawing the class `low` while the answer after the comma is *yes*, and takes it away while it's *no*. And in `boss.css`:

```css
.low .health {
    fill: #ff3d3d;
}
```

**You should see:** a red bar after the fifth hit.

<p><img src="../../../images/svg/core/06-change-a-drawing/step-5.webp" alt="The dragon with a short red bar" width="560"></p>

**If you don't:** there's a space between `.low` and `.health`, because the class is on the whole drawing and the bar is inside it.

**Java never says *red*.** If you'd like it to blink instead, or shake, you only change the CSS.

---

### 6. Make it angry

The dragon should get angrier with *every* hit, bit by bit. A class can only be there or not. **For something in between, give CSS a number.** Add this at the end of `show()`:

```java
        boss.setVariable("--rage", "" + (200 - health) / 200f);
```

`setVariable` makes a **CSS variable**: a name that your stylesheet can look up. This one is how much of its health is gone. At the start that's `0`, halfway it's `0.5`, and at the end it's `1`. (The `f` tells Java to keep the
part after the decimal point, and the `"" +` turns the number into text, which is what a variable holds.)

Two things in the drawing can use it. There's a glow behind the head that you haven't seen yet, because its `opacity` is `0`. And there are the eyes:

<!-- sets --rage: 0.5 -->
```css
.glow {
    opacity: var(--rage);
    transition: opacity 0.5s;
}

.eyes {
    opacity: calc(0.25 + var(--rage));
    transition: opacity 0.5s;
}
```

- **`var(--rage)`** means *whatever number is in `--rage` now*. So the glow goes from invisible to fully lit.
- **`calc(0.25 + var(--rage))`** does a sum. The eyes were never quite out, so they start at `0.25`.

The page has to say so once before the first hit, too. At the end of the constructor, add:

```java
        show();
```

**You should see:** the eyes light up a little more with each hit, and a fire grows behind the dragon's head.

<p><img src="../../../images/svg/core/06-change-a-drawing/step-6.webp" alt="The dragon's head four times, with 200, 140, 80 and 20 health. Its eyes and the fire behind it get brighter each time" width="880"></p>

**If you don't:** if it's at full rage from the start, the variable isn't set. Check that both files say `--rage`, with two hyphens. The log says `which nothing sets` if they don't match.

You changed one number, and two parts of the drawing followed. [Let Java choose a value](../../css/core/13-variables.md#let-java-choose-a-value) has more you can do with that.

---

## Add shapes, and take them away

### 7. Crack the bar

Every hit should leave a mark. That isn't a change to a shape that's there: it's a **new** shape, for as many hits as there are. Java can make one, and put it in the drawing. Add this method:

```java
    // A crack in the bar, where the last hit stopped
    private void addCrack() {
        int x = 20 + health;
        SvgShape crack = SvgShape.path("M" + x + " 138 l-3 4 l4 3 l-3 5");
        crack.addClass("crack");
        boss.append(crack);
    }
```

- **`20 + health`** is where the gold ends, because the bar starts 20 across.
- **`SvgShape.path(…)`** makes a `<path>`, and the words in the brackets are its `d`. It starts there, at the top of the bar, and zigzags down it. The small `l`s count from where the pen is, so the zigzag has the same shape wherever it starts.

It needs `import com.crystalgraphics.svg.element.SvgShape;`, and a look:

```css
.crack {
    fill: none;
    stroke: white;
    stroke-width: 1px;
}
```

Call it in `hurt`, just before `show();`:

```java
        addCrack();
```

**You should see:** a small white crack at the end of the bar after each hit. The old ones stay where they were.

<p><img src="../../../images/svg/core/06-change-a-drawing/step-7.webp" alt="The dragon's bar, close up, with three thin white cracks where the hits stopped" width="620"></p>

**If you don't:** if there's a black shape in place of a crack, it hasn't got its class.

---

### 8. Let it rest

Give the dragon a chance to recover. The number goes back to 200, and `show()` puts everything right by itself. **Everything except the cracks,** because `show()` never made those. To take them away, Java has to know which shapes they are. So keep them in a list, under `health`:

```java
    private final List<SvgShape> cracks = new ArrayList<>();
```

At the end of `addCrack`, put each new one in it:

```java
        cracks.add(crack);
```

Then add a method that empties it:

```java
    private void rest() {
        health = 200;
        for (SvgShape crack : cracks) {
            boss.remove(crack);
        }
        cracks.clear();
        show();
    }
```

**`boss.remove(crack)`** is the opposite of `append`. Last, make a button for it. In the constructor, change `buttons.append(hit);` to:

```java
        Button rest = new Button("Let it rest");
        rest.onPressed.connect(() -> rest());
        buttons.append(hit, rest);
```

The list needs two more `import`s: `java.util.ArrayList` and `java.util.List`.

**You should see:** the bar fills up again, the fire dies down and the cracks are gone.

<p><img src="../../../images/svg/core/06-change-a-drawing/step-8.webp" alt="A clip: after a few hits, Let it rest is pressed. The bar fills, the cracks go, and the glow fades" width="560"></p>

**If you don't:** if the cracks stay, check that `addCrack` puts each one in the list.

That's a boss fight's worth of UI. Look at `hurt` and `rest` once more: they change a number, and call `show()`. That's all any new button will ever have to do.

---

## Which one to reach for

There are four ways to change a drawing, and you've used them all:

| To change | Use | Like |
|---|---|---|
| **a size, a place or some words** | the shape's own method | `boss.shape("health").width(health)` |
| **how something looks**, on or off | a class | `boss.toggleClass("low", …)` |
| **how something looks**, by how much | a CSS variable | `boss.setVariable("--rage", …)` |
| **how many shapes there are** | `append` and `remove` | `boss.append(crack)` |

---

## When you save the drawing

If you change `boss.svg` while the game runs, its shapes are read again, and the bar is back to `200` wide. Java doesn't know that anything happened. Tell it to draw what it knows once more, with one line in the constructor:

```java
        boss.onReload(() -> show());
```

That's also why every line here says `boss.shape("health")` again, and doesn't keep the shape in a field. A kept one would be the *old* shape, which isn't in the drawing any more.

---

## Try it yourself

**Give the dragon a shield.** Add a **Block** button. While the shield is up, a hit takes only 10, and the bar has a blue line round it.

What does Java have to remember? And is the blue line a size, a look or a new shape?

<details>
<summary>Show the answer</summary>

It has to remember whether the shield is up, so that's one more field:

```java
    private boolean blocking = false;
```

The button turns it round, and shows it:

```java
        Button block = new Button("Block");
        block.onPressed.connect(() -> {
            blocking = !blocking;
            show();
        });
        buttons.append(block);
```

`hurt` asks about it, in its first line. Read the brackets as *10 if it's blocking, and all of the damage if it isn't*:

```java
        health = Math.max(0, health - (blocking ? 10 : damage));
```

The blue line is a look that's on or off, so it's a class. In `show()`:

```java
        boss.toggleClass("blocking", blocking);
```

And in `boss.css`:

```css
.blocking .empty {
    stroke: #6cb8ff;
    stroke-width: 4px;
}
```

<p><img src="../../../images/svg/core/06-change-a-drawing/answer.webp" alt="The dragon's bar with a thick blue line round it" width="560"></p>

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/06-change-a-drawing-finished/).

<details>
<summary><code>src/main/java/com/example/wolfquest/BossPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

import java.util.ArrayList;
import java.util.List;

public final class BossPage extends UIElement {

    private final SvgElement boss = new SvgElement("wolfquest:textures/gui/boss.svg");
    private int health = 200;
    private final List<SvgShape> cracks = new ArrayList<>();

    public BossPage() {
        addClass("page");
        boss.addClass("boss");

        UIText name = new UIText("Vael of the Ashen Peak");
        name.addClass("name");

        UIElement buttons = new UIElement();
        buttons.addClass("buttons");

        append(name, boss, buttons);

        Button hit = new Button("Hit it");
        hit.onPressed.connect(() -> hurt(30));
        Button rest = new Button("Let it rest");
        rest.onPressed.connect(() -> rest());
        buttons.append(hit, rest);
        show();
    }

    private void hurt(int damage) {
        health = Math.max(0, health - damage);
        addCrack();
        show();
    }

    // Makes the drawing match the health
    private void show() {
        boss.shape("health").width(health);
        boss.shape("lost").width(health);
        boss.toggleClass("low", health <= 50);
        boss.setVariable("--rage", "" + (200 - health) / 200f);
    }

    // A crack in the bar, where the last hit stopped
    private void addCrack() {
        int x = 20 + health;
        SvgShape crack = SvgShape.path("M" + x + " 138 l-3 4 l4 3 l-3 5");
        crack.addClass("crack");
        boss.append(crack);
        cracks.add(crack);
    }

    private void rest() {
        health = 200;
        for (SvgShape crack : cracks) {
            boss.remove(crack);
        }
        cracks.clear();
        show();
    }
}
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/boss.css</code></summary>

<!-- sets --rage: 0.5 -->
```css
/* The boss fight */

.page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 10px;
    background: linear-gradient(#1c1722, #0d0b11);
    color: #f1ece2;
}

.name {
    font-size: 26px;
}

.boss {
    width: 540px;
    height: 360px;
}

.buttons {
    flex-direction: row;
    gap: 12px;
}

.health {
    transition: width 0.15s;
}

.lost {
    transition: width 0.5s 0.4s;
}

.low .health {
    fill: #ff3d3d;
}

.glow {
    opacity: var(--rage);
    transition: opacity 0.5s;
}

.eyes {
    opacity: calc(0.25 + var(--rage));
    transition: opacity 0.5s;
}

.crack {
    fill: none;
    stroke: white;
    stroke-width: 1px;
}
```

</details>

---

## You can now

- run your own code when somebody presses a button
- find any shape by its `id`, and change it
- keep one number, and make a whole drawing follow it
- choose between a method, a class, a variable and a new shape

---

## Next

The buttons were outside the drawing. What if the drawing itself is what people click? [Lesson 7, Clicks and pointing: let people choose a shape](07-clicks-and-pointing.md) goes back to your island, and lets
them travel.
