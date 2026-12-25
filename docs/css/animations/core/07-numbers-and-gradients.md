---
title: "Numbers and gradients: count up and fill a ring"
description: Make a year in review whose number runs up to 212 hours, while a gold ring fills and a light turns behind it.
sidebar_position: 7
kind: lesson
---

# Numbers and gradients: count up and fill a ring

<!-- remake: python tools/studio/studio.py take css/animations/core/07-numbers-and-gradients -->

*You read for 212 hours this year.* It's a nice thing to be told. But watch what happens when it doesn't just say so. When it *gets* there, you'll wait for it, and you'll be a little proud of every hour:

<p><img src="../../../../images/css/animations/core/07-numbers-and-gradients/opening.webp" alt="A clip of a tall card called Mia's year in reading. Its sunset sky turns to night. A number in the middle runs from 0 to 212 hours, while a gold ring round it fills and a soft light turns behind it" width="440"></p>

There's hardly any Java in it. CSS can count, if you tell it that something's a number.

**Get ready to:**

- find out what can glide, and what can't
- make a number count up
- fill a ring from the same number
- hand CSS a real number from your Java

---

## Where you'd use it

<p><img src="../../../../images/css/animations/core/07-numbers-and-gradients/uses.webp" alt="A clip of six small UIs: a battery that charges to 82 percent, money for a playground that climbs to two thirds of its goal, the needle of a speed test, a level bar that fills, a room that warms up to 21 degrees, and a score out of 100 whose ring goes from red to green" width="866"></p>

---

## Text, or a number

You can give a value a name of your own in CSS. That's a **variable**. Its name starts with two hyphens, and a rule sets it like any property: `--hours: 212;`. Wherever you write `var(--hours)`, CSS puts the value there.

Here's one that goes from `0` to `212`, twice:

<p><img src="../../../../images/css/animations/core/07-numbers-and-gradients/moments.webp" alt="Two rows of six moments. In the first, for a variable that's only text, there's a 0, then nothing, then 212 at the end. In the second, for one that's a number, there's 0, 65, 121, 166, 199 and 212" width="866"></p>

**To CSS, a variable's value is only text.** It might be a colour, or a sum, or somebody's name. What's halfway between two texts? Nothing. So it jumps.

If you *tell* CSS that this one holds a number, there's plenty in between. That's what this lesson is about.

---

## What you need

- **[Lesson 1: Transitions: glide from one look to another](01-transitions.md) and [Lesson 5: Keyframes: draw a movement that plays by itself](05-keyframes.md), read.**
- **A fresh copy of [this lesson's mod](../../../../examples/css/animations/core/07-numbers-and-gradients/),** open in the game. Copy the whole folder to a new place, such as
  `my-year`, start the game from there, and open *My year in reading* from the launcher.
- **Two of its files open in your editor:**
  - `src/main/resources/assets/mymod/ui/styles/reading.css`, the looks. A rule that isn't in the file yet goes at its end
  - `src/main/java/com/example/mymod/ReadingPage.java`, the page, for the last step

### What's in the mod

A card with a hole where its number should be. **Show my year** gives the card the class `on`, and takes it away again:

<p><img src="../../../../images/css/animations/core/07-numbers-and-gradients/start.webp" alt="The My year in reading window. A tall card with a sunset sky says Mia's year in reading at the top, hours in the middle with no number over it, and books, and a goal of 300 hours at the bottom. Under it is a yellow button, Show my year" width="420"></p>

---

## The number

### 1. Let the sky glide

Press the button. The sunset turns into night, all at once. Its two skies are in two rules, and both are a **`linear-gradient`**: colours that melt into each other, from the top to the bottom. Each has three. Can a *gradient* glide? Add this to `.card`, and find out:

```css
    transition: background 1.2s;
```

**You should see:** it can. The sun goes down.

<p><img src="../../../../images/css/animations/core/07-numbers-and-gradients/step-1.webp" alt="A clip of the card. The pointer presses Show my year, and the orange and pink sky darkens slowly into a deep blue night" width="420"></p>

**If you don't:** the line goes in `.card`, the look that the card always has.

Both skies have three colours, and that helps: the first glides to the first, the second to the second, and so on. If one had two, the whole pictures would fade into each other instead.

So what can glide, and what can't? It comes down to one question: **is there anything in between?**

| Glides | Jumps |
|---|---|
| a colour, a length, an angle, `opacity`, a gradient | a word, such as `flex` or `bold`, and **any variable of yours** |

---

### 2. Write the number with CSS

There's no number on the card yet. Let CSS write it, from a variable. Put the variable in both looks of the card. It's `0` in `.card`:

```css
    --hours: 0;
```

And `212` when it's `on`. With no space, **`.card.on`** is one element with both classes:

```css
.card.on {
    background: linear-gradient(#4a3a86, #2b2360, #17133a);
    --hours: 212;
}
```

Then show it:

```css
.number::before {
    font-size: 72px;
    font-weight: bold;
    counter-reset: hours var(--hours);
    content: counter(hours);
}
```

- **`::before`** is a bit of text that CSS puts at the start of an element. The element itself is empty here.
- **`content`** is what that text says.
- **A counter** is a number that CSS keeps for you. **`counter-reset: hours var(--hours)`** sets the one called `hours` to your variable, and **`counter(hours)`** writes it out.

Why the detour? Because `content` only takes text, and a counter is how CSS turns a number into text.

**You should see:** `0`, and after a press, `212`. At once.

<p><img src="../../../../images/css/animations/core/07-numbers-and-gradients/step-2.webp" alt="A clip of the card. A large 0 stands over the word hours. The pointer presses the button, and it's 212 straight away, while the sky is still turning dark" width="420"></p>

**If you don't:** the word `hours` has to be the same in both lines.

---

### 3. Say that it's a number

Now for the trick. Put this at the end of the file:

```css
@property --hours {
    syntax: "<integer>";
    inherits: true;
    initial-value: 0;
}
```

**`@property`** tells CSS about a variable of yours:

- **`syntax`** is what kind of value it holds. An *integer* is a whole number.
- **`inherits: true`** hands it down to everything inside the card. The number is inside, so it needs that.
- **`initial-value`** is what it is before any rule has set it.

It isn't text any more, so it can glide. And it's a property like any other, so it can go in the card's `transition`:

```css
    transition: background 1.2s, --hours 1.6s ease-out;
```

**You should see:** it counts! Fast at first, and slower and slower as it gets there.

<p><img src="../../../../images/css/animations/core/07-numbers-and-gradients/step-3.webp" alt="A clip of the card. After a press, the number runs up from 0, quickly at first and then slowly, until it stops at 212" width="420"></p>

**If you don't:** all three lines have to be there. If `syntax` or `inherits` is missing, CrystalGUI skips the whole `@property`, and says so in the log.

Press it again, and it counts back down. Press it halfway, and it turns round. You got all of that for free, because it's only a transition.

---

## The ring

### 4. Fill a circle from the same number

She wanted to read for 300 hours. How much of that is 212? You can let CSS work it out, and it'll be right at every moment on the way. The file has a rule for `.glow, .ring` together, which says where they are. Leave that one, and write a new one at the end, for the ring alone:

```css
.ring {
    background: conic-gradient(#ffd257 calc(var(--hours) / 300 * 100%), #ffffff2a 0);
}
```

A **`conic-gradient`** goes round a circle, like the hand of a clock, from the top. This one has two colours: gold up to some point, then see-through white for the rest.

And where's that point? **`calc(…)`** is a sum: the hours, divided by 300, as a percentage. For 212 hours, that's `70.7%` of the way round. The `0` after the white says *start straight after the gold*.

**You should see:** a gold pie that grows while the number counts.

<p><img src="../../../../images/css/animations/core/07-numbers-and-gradients/step-4.webp" alt="A clip of the card. As the number counts up, a gold slice behind it grows clockwise round a pale disc, until it covers a bit more than two thirds" width="420"></p>

**If you don't:** if there's no disc at all, look for the `* 100%`. A place on a circle is a percentage. With a plain number, CSS can't read the gradient, and it leaves the whole line out.

---

### 5. Cut out its middle

The number is hard to read on a pie. What you want is a ring, so cut a hole in it. **`mask`** decides what stays: where it's `transparent`, the element is cut away, and where it's `black`, it stays:

```css
.ring {
    background: conic-gradient(#ffd257 calc(var(--hours) / 300 * 100%), #ffffff2a 0);
    mask: radial-gradient(circle closest-side, transparent 85%, black 86%);
}
```

A **`radial-gradient`** goes from the middle outwards. So up to `85%` of the way out it's cut away, and the last bit stays. **`closest-side`** makes `100%` the edge of the element.

**You should see:** a ring round the number.

<p><img src="../../../../images/css/animations/core/07-numbers-and-gradients/step-5.webp" alt="A clip of the card. As the number counts up to 212, a thin gold ring round it fills clockwise from the top" width="420"></p>

**If you don't:** if it's the middle that's left, `transparent` and `black` have changed places.

Why `85%` and `86%`, and not the same number twice? That one percent is where the edge gets smoothed. Try it with the same number, and look closely.

**This ring works for anything:** a download, a battery, a level. Change the `300`, and it's yours.

---

### 6. Put a light behind it

She's reading by night, so let's have a glow. An element for it is there already: a circle called `glow`, as big as the ring, and behind it. This is a new rule too:

```css
.glow {
    background: conic-gradient(#ff7ab8, #7a6bff, #46d5ff, #ff7ab8);
    filter: blur(26px);
    opacity: 0;
    transition: opacity 1.2s;
}

.card.on .glow {
    opacity: 0.8;
}
```

- **The four colours** go once round the circle: pink, violet, blue, and pink again. It ends as it begins, so there's no seam.
- **`blur(26px)`** makes it so soft that you only see light.
- **The rest you know.** It's see-through until the card is `on`, and `opacity` glides.

**You should see:** with the night comes a soft light. It's lovely, and it doesn't move yet.

<p><img src="../../../../images/css/animations/core/07-numbers-and-gradients/step-6.webp" alt="A clip of the card. As it turns to night, a soft glow comes up behind the gold ring, pink at the top, violet on the right and blue on the left, and stays as it is" width="420"></p>

**If you don't:** if you see a hard coloured disc, the `blur` is missing.

---

### 7. Turn the light

Now let the colours wander round. It's the same trick once more, with a different kind of value. How far something has turned is an **angle**:

```css
@property --turn {
    syntax: "<angle>";
    inherits: false;
    initial-value: 0deg;
}
```

In `.glow`, begin the wheel at that angle, and play an animation that never ends:

```css
.glow {
    background: conic-gradient(from var(--turn), #ff7ab8, #7a6bff, #46d5ff, #ff7ab8);
    filter: blur(26px);
    opacity: 0;
    transition: opacity 1.2s;
    animation: circle 8s linear infinite;
}
```

And the animation only changes the variable:

```css
@keyframes circle {
    to {
        --turn: 360deg;
    }
}
```

- **`from var(--turn)`** is where the first colour starts. Move that, and the whole wheel turns.
- **In `@keyframes`, `--turn` is a property too,** now that CSS knows it's an angle.

**You should see:** the colours go slowly round and round.

<p><img src="../../../../images/css/animations/core/07-numbers-and-gradients/step-7.webp" alt="A clip of the card at night with 212 in its gold ring. Behind the ring is a soft glow of pink, violet and blue, whose colours move slowly round" width="420"></p>

**If you don't:** if the light's there but stands still, look at `--turn` in all three places.

Couldn't you just turn the element, with `rotate`? For this one, yes: it's round. If it had corners, they'd turn as well.

---

## Your own number

### 8. Send it from Java

`212` is written in the stylesheet, and that's a silly place for it. Mia's hours are in her app. In `ReadingPage.java`, there's a method that adds them up, `hoursRead()`. Send its answer to the card when the button's pressed:

```java
        show.onPressed.connect(() -> {
            card.toggleClass("on", !card.hasClass("on"));
            card.setVariable("--hours", card.hasClass("on") ? "" + hoursRead() : "0");
        });
```

- **`setVariable`** sets a CSS variable on one element, and everything inside it.
- **`"" + hoursRead()`** makes text out of the number. CSS reads it, and knows that it's a number.
- **`… ? … : …`** is a question with two answers: if the card is `on`, her hours, and otherwise `0`.

Now the stylesheet doesn't need to know. Take the line out of `.card.on`:

```css
.card.on {
    background: linear-gradient(#4a3a86, #2b2360, #17133a);
}
```

Start the game again.

**You should see:** the same as before. **That's right,** and it's the best part: change one of the four numbers in `hoursRead()`, and the count, the ring and the sum all follow.

**If you don't:** if it stays at `0`, look at the name, with its two hyphens: `"--hours"`.

**Java knows how many. CSS knows how it looks.** That's a good way to share the work in any app.

---

## Which variables need it?

Only the ones that have to **glide**. You need such a variable when what moves has no property of its own: one colour's place in a gradient, a counter, or a number in a sum. You don't need `@property` for a colour that two rules share. And an ordinary property, such as `width` or `opacity`, never needs it: CSS knows
what those are.

One thing a counter can't do is write `8,214`, with its comma. [Lesson 14](14-animated-values.md) has a way.

[Registered variables](../../reference/values/registered-variables.md) lists every kind of value that `syntax` can name.

---

## Four at once

Open *Four seasons* from the launcher. It's one rule for a ring, used four times:

<p><img src="../../../../images/css/animations/core/07-numbers-and-gradients/seasons.webp" alt="A clip of four rings inside each other, blue, green, yellow and orange, with their names beside them: winter 58 hours, spring 31, summer 44 and autumn 79. A press fills them one after another, from the outside in, each to a different length" width="720"></p>

```css
@property --shown {
    syntax: "<percentage>";
    inherits: false;
    initial-value: 0%;
}

.ring {
    background: conic-gradient(var(--colour) var(--shown), #ffffff14 var(--shown));
    mask: radial-gradient(circle closest-side, transparent calc(100% - 25px), black calc(100% - 24px));
    transition: --shown 1.2s ease-out calc((sibling-index() - 1) * 0.2s);
}

.on .ring {
    --shown: var(--part);
}

.winter { --colour: #6db8ff; }
```

Java gives each ring its own `--part`, such as `58%`, and each has a rule for its `--colour`, as winter does. The rings start one after another, with the sum from [lesson 6](06-timing.md#4-give-each-its-own-wait-with-one-rule). The whole
stylesheet is `seasons.css`, beside the other one.

---

## Try it yourself

**Count the books, too.** At the bottom of the card it says *books*, with nothing in front of it. She read 31.

There's an empty element with the class `books`, and it has a `::before` already, just like `number`. How many places do you have to change?

<details>
<summary>Show the answer</summary>

Four: the card, for its variable at `0` and one more glide. The card when it's `on`. The new `::before`. And an `@property`, or it'd jump:

```css
@property --books {
    syntax: "<integer>";
    inherits: true;
    initial-value: 0;
}

.card {
    width: 100%;
    height: 0;
    flex-grow: 1;
    padding: 24px;
    align-items: center;
    justify-content: space-between;
    border-radius: 22px;
    background: linear-gradient(#f29a6b, #d9567c, #7a3f86);
    color: #ffffff;
    transition: background 1.2s, --hours 1.6s ease-out, --books 1.6s ease-out;
    --hours: 0;
    --books: 0;
}

.card.on {
    background: linear-gradient(#4a3a86, #2b2360, #17133a);
    --books: 31;
}

.books::before {
    font-size: 17px;
    font-weight: bold;
    counter-reset: books var(--books);
    content: counter(books);
}
```

<p><img src="../../../../images/css/animations/core/07-numbers-and-gradients/answer.webp" alt="A clip of the card. As the hours count up to 212, the small number at the bottom counts up to 31 books, and both stop together" width="420"></p>

Both take `1.6s`, so they stop together, though one has much further to go.

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in [the finished
mod](../../../../examples/css/animations/core/07-numbers-and-gradients-finished/).

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/reading.css</code></summary>

```css
/* A year in review. The card has two looks, and no number yet */

.page {
    width: 100%;
    height: 100%;
    padding: 20px;
    gap: 16px;
    align-items: center;
    background: #14121f;
}

.card {
    width: 100%;
    height: 0;
    flex-grow: 1;
    padding: 24px;
    align-items: center;
    justify-content: space-between;
    border-radius: 22px;
    background: linear-gradient(#f29a6b, #d9567c, #7a3f86);
    color: #ffffff;
    transition: background 1.2s, --hours 1.6s ease-out;
    --hours: 0;
}

.card.on {
    background: linear-gradient(#4a3a86, #2b2360, #17133a);
}

.title {
    font-size: 24px;
    font-weight: bold;
}

.middle {
    width: 230px;
    height: 230px;
    align-items: center;
    justify-content: center;
}

.glow, .ring {
    position: absolute;
    left: 0;
    top: 0;
    width: 230px;
    height: 230px;
    border-radius: 115px;
}

.words {
    position: relative;
    z-index: 1;
    align-items: center;
}

.number, .books {
    flex-direction: row;
}

.number::before {
    font-size: 72px;
    font-weight: bold;
    counter-reset: hours var(--hours);
    content: counter(hours);
}

.books::before {
    font-size: 17px;
    font-weight: bold;
}

.small {
    font-size: 17px;
}

.line {
    flex-direction: row;
    gap: 6px;
}

.page button {
    height: 38px;
    padding: 0 24px;
    border: none;
    border-radius: 19px;
    background: #ffd257;
    color: #2b2360;
    font-size: 16px;
}

@property --hours {
    syntax: "<integer>";
    inherits: true;
    initial-value: 0;
}

.ring {
    background: conic-gradient(#ffd257 calc(var(--hours) / 300 * 100%), #ffffff2a 0);
    mask: radial-gradient(circle closest-side, transparent 85%, black 86%);
}

.glow {
    background: conic-gradient(from var(--turn), #ff7ab8, #7a6bff, #46d5ff, #ff7ab8);
    filter: blur(26px);
    opacity: 0;
    transition: opacity 1.2s;
    animation: circle 8s linear infinite;
}

.card.on .glow {
    opacity: 0.8;
}

@property --turn {
    syntax: "<angle>";
    inherits: false;
    initial-value: 0deg;
}

@keyframes circle {
    to {
        --turn: 360deg;
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/ReadingPage.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class ReadingPage extends UIElement {

    private final UIElement card = box("card",
            text("title", "Mia's year in reading"),
            box("middle", box("glow"), box("ring"), box("words", box("number"), text("small", "hours"))),
            box("line", box("books"), text("small", "books, and a goal of 300 hours")));

    public ReadingPage() {
        addClass("page");
        Button show = new Button("Show my year");
        show.onPressed.connect(() -> {
            card.toggleClass("on", !card.hasClass("on"));
            card.setVariable("--hours", card.hasClass("on") ? "" + hoursRead() : "0");
        });
        append(card, show);
    }

    /** What Mia really read. A real app would add this up from somewhere. */
    private static int hoursRead() {
        int[] seasons = {58, 31, 44, 79};
        int all = 0;
        for (int hours : seasons) {
            all += hours;
        }
        return all;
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

---

## You can now

- say whether something will glide, or jump
- make a number count, and turn round halfway
- fill a ring, or any gradient, from a number
- let Java say how many, and CSS how it looks

---

## Next

Everything you've made so far moves on a clock. But what if it should move as fast as somebody *reads*? In [Lesson 8: Scroll animations: move things as people read](08-scroll-animations.md), the page itself is the clock.

**Use it today:** [the game HUD guide](../guides/09-game-hud.md) makes a cooldown and a combo ring with it, and [the backgrounds guide](../guides/08-backgrounds.md) a whole day.
