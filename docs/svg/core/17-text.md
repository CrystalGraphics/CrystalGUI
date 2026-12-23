---
title: "Text: put words on a point or round a curve"
description: Put a number in the exact middle of a badge, bend a title round its edge, and squeeze in a name that's far too long.
sidebar_position: 18
kind: lesson
---

# Text: put words on a point or round a curve

<!-- remake: python tools/studio/studio.py take svg/core/17-text -->

On your page, words find their own place. They sit in a panel, wrap when it's narrow, and push the next thing down. That's what you want nearly all the time.

A badge is different. Its number has to be *in the exact middle*. Its title has to *bend*. And its ribbon can't get any wider, whoever's name is on it:

<p><img src="../../../images/svg/core/17-text/finished.webp" alt="A clip of a window called Badges. A round gold and blue badge has level 12 in its middle, the title master baker bent over the top, since 2019 along the bottom, and a red ribbon with the name Mira. The pointer presses Kofi, and it changes to 31, clock doctor. Then Bartholomew: 7, keeper of the keys, and his very long name is squeezed so that it fits the ribbon" width="640"></p>

**Get ready to:**

- put words in the exact middle of anything
- write round a curve, on both sides
- change the words from Java
- fit any name into the same space

---

## Where you'd use it

<p><img src="../../../images/svg/core/17-text/uses.webp" alt="Six small pieces of UI: a bell with the number 3 in a red dot, a chart with numbers down its side and months along its foot, a round coffee shop logo with words all the way round, a map with a river's name that bends along the river, a red stamp that says paid, and a speedometer with a number in the middle" width="866"></p>

---

## Words that hang from a point

In a drawing, words don't have a panel. They have **one point**. You say where the point is, and which part of the words is on it:

<p><img src="../../../images/svg/core/17-text/nine.webp" alt="The word Pay nine times, each with a red dot at the same place in its square. In the first column the word starts at the dot, in the second its middle is on it, and in the third it ends there. In the first row the letters stand on the dot, in the second it's halfway up them, and in the third they hang below it" width="760"></p>

There are two settings for that, one for each direction. If you say nothing, you get the top left one: **the words start at the point, and stand on it.**

They don't wrap, either. A long line just goes on, over the edge of the drawing.

---

## What you need

- **[Round lines](../introduction/06-round-lines.md), from the introduction,** where you met the letter `A`. We'll write along an arc like that.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/17-text/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-badges`, start the game from there, and open *Badges* from the launcher.
- **Three of its files open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui/badge.svg`, the drawing
  - `src/main/resources/assets/wolfquest/ui/styles/badges.css`, the stylesheet
  - `src/main/java/com/example/wolfquest/BadgePage.java`, the page, for the last two steps

### What's in the mod

*Badges* has a badge with a ribbon, and three buttons that do nothing yet:

<p><img src="../../../images/svg/core/17-text/start.webp" alt="The Badges window. A gold and blue badge with a red ribbon under it, and no words on them. Under it are three buttons: Mira, Kofi and Bartholomew" width="560"></p>

The badge is round, and its middle is at `120 120`. That's the only number you need to know.

---

## The number in the middle

### 1. Put a number there

At the end of `badge.svg` there's a comment for the words. Under it, add:

```xml
  <text class="rank" id="rank" x="120" y="120">12</text>
```

And at the end of `badges.css`:

```css
.rank {
    fill: url(#gold);
    font-size: 60px;
    font-weight: bold;
}
```

A `text` in a drawing is painted like any other shape, so it has a `fill`. Here that's the gold gradient that's in the file already. The size counts in the drawing's own units.

**You should see:** a gold 12. It isn't in the middle.

<p><img src="../../../images/svg/core/17-text/step-1.webp" alt="A large gold 12 on the badge, but it starts in the middle and stands on it, so it's too far right and too high" width="480"></p>

**If you don't:** if there's nothing at all, check `y`. With `y="0"`, the number would stand on top of the drawing, where nobody can see it.

It does just what the picture above says. It *starts* at 120, and it *stands* on 120.

---

### 2. Hang it by its middle

You could try other numbers until it looks right. It would work for `12`, and then `7` would be off again. Say what you mean instead:

```css
.rank {
    fill: url(#gold);
    font-size: 60px;
    font-weight: bold;
    text-anchor: middle;
    dominant-baseline: central;
}
```

- **`text-anchor: middle`** puts the middle of the words at `x`. The other two are `start` and `end`.
- **`dominant-baseline: central`** puts the middle of the letters' height at `y`.

**You should see:** a 12 in the exact middle. Try `7` or `100` in the drawing: it stays there.

<p><img src="../../../images/svg/core/17-text/step-2.webp" alt="The gold 12 is in the exact middle of the badge" width="480"></p>

**If you don't:** if it's in the middle across but too high, check the second one's spelling. It's `central`, and not `center`.

---

### 3. Add a second line

What's the 12 for? A small *LEVEL* above it would say. There's no line break in a drawing, so a second line is a second `text`, with a point of its own. Move the number down a bit to make room, and add one:

```xml
  <text class="rank" id="rank" x="120" y="128">12</text>
  <text class="small" x="120" y="86">LEVEL</text>
```

```css
.small {
    fill: #9fb0e0;
    font-size: 15px;
    font-weight: bold;
    text-anchor: middle;
}
```

Both are at `x="120"`, and both hang by their middles, so they line up whatever they say.

**You should see:** *LEVEL*, small and blue, above the 12.

<p><img src="../../../images/svg/core/17-text/step-3.webp" alt="The word level in small pale blue letters above the gold 12, both in the middle" width="480"></p>

**If you don't:** if *LEVEL* is too far to the right, it hasn't got `text-anchor: middle`. Each `text` needs its own.

---

## Words that bend

### 4. Write along a curve

A title on a badge goes round it. For that, you draw the line that the letters should stand on. It's a path like any other. Put this in the `defs`, since nobody should see it:

```xml
    <path id="over" d="M46 120 A74 74 0 0 1 194 120"/>
```

It's half a circle with a radius of `74`. The badge's middle is at 120, so the path starts 74 to the left of it, at `46`, goes over the top, and ends 74 to the right, at `194`. Then have some words stand on it. Add this under the number:

```xml
  <text class="rim">
    <textPath id="title" href="#over" startOffset="50%">MASTER BAKER</textPath>
  </text>
```

- **`textPath`** goes inside a `text`. Its `href` names the path, with a `#`.
- **`startOffset="50%"`** is halfway along the path. That's the point these words hang from.

```css
.rim {
    fill: white;
    font-size: 17px;
    font-weight: bold;
    text-anchor: middle;
}
```

And with `text-anchor: middle`, the *middle* of the title is at that halfway point. So any title sits at the top, long or short.

**You should see:** the title, bent over the number.

<p><img src="../../../images/svg/core/17-text/step-4.webp" alt="The title master baker goes round the upper half of the badge in white letters" width="480"></p>

**If you don't:** if some letters are missing, the words are longer than the path. Letters that don't fit aren't drawn. Make them smaller.

---

### 5. Write along the bottom

Now something for the lower half. You might carry on round the circle: from the right, under the badge, to the left. Put this in the `defs`, and the words under the title:

```xml
    <path id="under" d="M206 120 A86 86 0 0 1 34 120"/>
```

```xml
  <text class="rim">
    <textPath href="#under" startOffset="50%">SINCE 2019</textPath>
  </text>
```

**This goes wrong, and it's worth seeing.**

**You should see:** *SINCE 2019*, upside down.

<p><img src="../../../images/svg/core/17-text/step-5-wrong.webp" alt="The lower half of the badge has the words since 2019 on it, but they're upside down" width="480"></p>

**Letters always stand on the left side of the path, looking the way it goes.** Walk over the top from left to right, and your left hand points away from the badge. Walk back along the bottom, and it still does. So the letters' heads point down.

The cure is to walk the other way. Draw the lower path from *left to right*, too:

```xml
    <path id="under" d="M34 120 A86 86 0 0 0 206 120"/>
```

The two ends have changed places, and so has the switch before them: `0`, and not `1`. Look at the picture, and it's the lower half all the same.

**You should see:** the words along the bottom, the right way up.

<p><img src="../../../images/svg/core/17-text/step-5.webp" alt="Since 2019 is the right way up now, along the lower half of the badge" width="480"></p>

**If you don't:** if the words went to the top, the last switch is still `1`.

Why is this path a bit bigger, with a radius of `86` and not `74`? The letters on top stand *outside* their line, and these stand *inside* theirs. With a bigger circle, both are in the middle of the blue band.

**This is a good place to stop for today.**

---

## Words from Java

### 6. Show somebody else

Add a name to the ribbon, in the drawing and in the stylesheet:

```xml
  <text class="name" id="name" x="120" y="251">Mira</text>
```

```css
.name {
    fill: white;
    font-size: 23px;
    font-weight: bold;
    text-anchor: middle;
    dominant-baseline: central;
}
```

Now everything that changes has an `id`: `rank`, `title` and `name`. In `BadgePage.java` there's an empty method called `show`. Each button calls it, with what's known about somebody. Fill it in:

```java
    private void show(String level, String title, String name) {
        badge.text("rank").content(level);
        badge.text("title").content(title);
        badge.text("name").content(name);
    }
```

**`badge.text("rank")`** finds the words with that `id`, and **`content(…)`** changes them. It works for a `text`, and for a `textPath`.

Start the game again, and press *Kofi*. Then press *Bartholomew*.

**You should see:** Kofi's badge is perfect. Bartholomew's isn't:

<p><img src="../../../images/svg/core/17-text/step-6.webp" alt="The badge says 7, keeper of the keys. The name Bartholomew Fitzgerald-Jones is far too long. It runs over both ends of the ribbon, and is cut off at the edges of the drawing" width="480"></p>

**If you don't:** if a word doesn't change, look in the log. It says which `id` it couldn't find.

Look at what *did* work, though. `7`, `31` and `12` are all in the exact middle, and a long title and a short one both sit at the top. Nobody had to measure anything.

---

### 7. Fit any name on the ribbon

The ribbon is 180 wide, so a name should be 164 at most, to leave a bit of room on each side. Add one line at the end of the constructor:

```java
        badge.text("name").fitWithin(164);
```

**`fitWithin(164)`** squeezes the letters together if the words would be wider than that, and leaves shorter words alone. It holds for every name that comes later.

**You should see:** Bartholomew fits, and Mira looks as she did.

<p><img src="../../../images/svg/core/17-text/step-7.webp" alt="The long name is squeezed so that it fits the ribbon, with a little room on each side" width="480"></p>

**If you don't:** if his name is still too long, look in the log. It says so if there's no `name` in the drawing.

It's in Java because neither the file nor CSS can say *at most*.

You've made a badge that works for everybody, from a level 1 beginner to somebody with six first names.

---

## Which words go in a drawing?

Most don't. If it's a paragraph, a label or a button, use ordinary elements: they wrap, and the page makes room for them.

| You want | Use |
|---|---|
| **words at a point, on a curve, or that grow with the drawing** | a `text` in the drawing |
| **words that wrap, in the middle of a drawing** | an ordinary `UIText`, in a `foreignObject`. [foreignObject](../reference/elements.md#foreignobject) shows how |
| **one word in another colour** | a [tspan](../reference/text.md#tspan-change-some-of-the-words) round it |
| **a look for all the words in a drawing** | the type `svg\|text`, in your stylesheet. A plain `text` means the ordinary ones |
| **words in a font of your own** | [Fonts: use your own](../../css/core/19-fonts.md). It works in a drawing too |

[Text](../reference/text.md) has the rest: a place for each letter, words that are stretched to a width, small raised numbers, and text that glows.

---

## Try it yourself

**Make the rim turn.** The title and *SINCE 2019* should go slowly round the badge together, like the label on a record.

Both have the class `rim`, so it takes one rule and one `@keyframes`. What do they have to turn round?

<details>
<summary>Show the answer</summary>

```css
.rim {
    fill: white;
    font-size: 17px;
    font-weight: bold;
    text-anchor: middle;
    transform-origin: 120px 120px;
    animation: round 12s linear infinite;
}

@keyframes round {
    to {
        rotate: 360deg;
    }
}
```

<p><img src="../../../images/svg/core/17-text/answer.webp" alt="A clip of the badge. The words on its rim turn slowly round the number, which stays still" width="320"></p>

They turn round the badge's middle, `120 120`. Without a `transform-origin`, they'd turn round the drawing's top left corner, and fly off.

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/17-text-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/badge.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 280">
  <defs>
    <linearGradient id="gold" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ffedb0"/>
      <stop offset="1" stop-color="#d0902c"/>
    </linearGradient>
    <path id="over" d="M46 120 A74 74 0 0 1 194 120"/>
    <path id="under" d="M34 120 A86 86 0 0 0 206 120"/>
  </defs>

  <!-- the badge -->
  <path d="M224.0 120.0 A13.7 13.7 0 0 1 220.5 146.9 A13.7 13.7 0 0 1 210.1 172.0 A13.7 13.7 0 0 1 193.5 193.5 A13.7 13.7 0 0 1 172.0 210.1 A13.7 13.7 0 0 1 146.9 220.5 A13.7 13.7 0 0 1 120.0 224.0 A13.7 13.7 0 0 1 93.1 220.5 A13.7 13.7 0 0 1 68.0 210.1 A13.7 13.7 0 0 1 46.5 193.5 A13.7 13.7 0 0 1 29.9 172.0 A13.7 13.7 0 0 1 19.5 146.9 A13.7 13.7 0 0 1 16.0 120.0 A13.7 13.7 0 0 1 19.5 93.1 A13.7 13.7 0 0 1 29.9 68.0 A13.7 13.7 0 0 1 46.5 46.5 A13.7 13.7 0 0 1 68.0 29.9 A13.7 13.7 0 0 1 93.1 19.5 A13.7 13.7 0 0 1 120.0 16.0 A13.7 13.7 0 0 1 146.9 19.5 A13.7 13.7 0 0 1 172.0 29.9 A13.7 13.7 0 0 1 193.5 46.5 A13.7 13.7 0 0 1 210.1 68.0 A13.7 13.7 0 0 1 220.5 93.1 A13.7 13.7 0 0 1 224.0 120.0 Z" fill="url(#gold)"/>
  <circle cx="120" cy="120" r="98" fill="#1c2b57"/>
  <circle cx="120" cy="120" r="62" fill="#111a38" stroke="url(#gold)" stroke-width="4"/>

  <!-- the ribbon -->
  <path d="M8 240 H50 V276 H8 L20 258 Z M232 240 H190 V276 H232 L220 258 Z" fill="#8f1f3b"/>
  <rect x="30" y="230" width="180" height="40" rx="3" fill="#cf3357"/>

  <!-- the words -->
  <text class="rank" id="rank" x="120" y="128">12</text>
  <text class="small" x="120" y="86">LEVEL</text>
  <text class="rim">
    <textPath id="title" href="#over" startOffset="50%">MASTER BAKER</textPath>
  </text>
  <text class="rim">
    <textPath href="#under" startOffset="50%">SINCE 2019</textPath>
  </text>
  <text class="name" id="name" x="120" y="251">Mira</text>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/badges.css</code></summary>

```css
/* A badge for every member */

.page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 18px;
    background: radial-gradient(#2c3a66, #0c1124);
}

.badge {
    width: 300px;
    height: 350px;
}

.people {
    flex-direction: row;
    gap: 10px;
}

.rank {
    fill: url(#gold);
    font-size: 60px;
    font-weight: bold;
    text-anchor: middle;
    dominant-baseline: central;
}

.small {
    fill: #9fb0e0;
    font-size: 15px;
    font-weight: bold;
    text-anchor: middle;
}

.rim {
    fill: white;
    font-size: 17px;
    font-weight: bold;
    text-anchor: middle;
}

.name {
    fill: white;
    font-size: 23px;
    font-weight: bold;
    text-anchor: middle;
    dominant-baseline: central;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/BadgePage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;

public final class BadgePage extends UIElement {

    private final SvgElement badge = new SvgElement("wolfquest:textures/gui/badge.svg");

    public BadgePage() {
        addClass("page");
        badge.addClass("badge");

        UIElement people = new UIElement();
        people.addClass("people");
        people.append(
                person("12", "MASTER BAKER", "Mira"),
                person("31", "CLOCK DOCTOR", "Kofi"),
                person("7", "KEEPER OF THE KEYS", "Bartholomew Fitzgerald-Jones"));

        append(badge, people);
        badge.text("name").fitWithin(164);
    }

    // A button that shows somebody's badge
    private Button person(String level, String title, String name) {
        Button button = new Button(name.split(" ")[0]);
        button.onPressed.connect(() -> show(level, title, name));
        return button;
    }

    private void show(String level, String title, String name) {
        badge.text("rank").content(level);
        badge.text("title").content(title);
        badge.text("name").content(name);
    }
}
```

</details>

---

## You can now

- put words in the exact middle of anything, whatever they say
- write along any curve, the right way up
- change a drawing's words from Java, and keep them inside their space

---

## Next

Everything that moved so far needed a stylesheet or some Java. But a drawing can move *by itself*, even as a background or in somebody else's app. [Lesson 18, animate and set: a drawing that moves by itself](18-animate-and-set.md) makes a
loading spinner in one small file.
