---
title: "animate and set: a drawing that moves by itself"
description: Make a loading spinner in one small file that moves anywhere, even as a background, with no stylesheet and no Java.
sidebar_position: 19
kind: lesson
---

# animate and set: a drawing that moves by itself

<!-- remake: python tools/studio/studio.py take svg/core/18-animate-and-set -->

Everything that has moved so far was moved from outside, by your stylesheet or your Java. So it only works in *your* app, on *your* page.

A drawing can also bring its movement along. Then it's all in one small file, and it moves wherever anybody puts it:

<p><img src="../../../images/svg/core/18-animate-and-set/finished.webp" alt="A clip of a window called Sync. A ring of eight dots lights up in turn, over the words: fetching your photos. In a small row under it, a file name has the same ring beside it, only 22 pixels wide, and it moves too. After a while, both rings turn orange" width="560"></p>

Those two spinners are the same file, and the small one is only a **background**. No stylesheet can reach into a background. This file doesn't need one.

**Get ready to:**

- make one dot fade, again and again
- have eight of them take turns
- hide it when things are fast, and change its colour when they're slow
- end it from Java

---

## Where you'd use it

<p><img src="../../../images/svg/core/18-animate-and-set/uses.webp" alt="A clip of six small drawings that move: three dots that bounce in a chat bubble, a red recording dot that blinks beside a time, a sound wave, a cloud with falling rain, a candle whose flame flickers, and a red dot with rings going out from it that says live" width="866"></p>

Every one of them is a file with no stylesheet.

---

## A shape with instructions in it

Until now, a shape was one tag that ends in `/>`. But a shape can also have something *inside* it, as a `g` does. If that's an **`animate`**, it changes the shape. You can read it like a sentence:

<p><img src="../../../images/svg/core/18-animate-and-set/sentence.webp" alt="The parts of an animate tag, each with its meaning under it. attributeName opacity: change how solid it is. values 1 and 0.15: from all of it to nearly nothing. dur 0.8 s: in 0.8 seconds. repeatCount indefinite: again and again, for ever" width="866"></p>

This way of animating is called **SMIL**, said like *smile*. You'll see that name when you look for help.

---

## What you need

- **[Introduction to SVG](../introduction/01-introduction-to-svg.md), finished.** Its last page moved a potion with CSS. This lesson is the other way to do it.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/18-animate-and-set/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-sync`, start the game from there, and open *Sync* from the launcher.
- **Two of its files open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui/spinner.svg`, the drawing
  - `src/main/java/com/example/wolfquest/SyncPage.java`, the page, for the last step

You won't touch the stylesheet at all.

### What's in the mod

*Sync* is fetching some photos, or so it says. Nothing moves:

<p><img src="../../../images/svg/core/18-animate-and-set/start.webp" alt="The Sync window. A ring of eight blue dots stands still over the words: fetching your photos. Under it is a row with a tiny ring and a file name, and a button that says it's done" width="520"></p>

The big ring is an `SvgElement`. The one in the row is a background, from the same file. And this is the file, with a dot at the top, then one after another round the clock:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 60 60">
  <g id="dots" fill="#7db4ff">
    <circle cx="30" cy="8" r="5"/>
    <circle cx="46" cy="14" r="5"/>
    <circle cx="52" cy="30" r="5"/>
    <circle cx="46" cy="46" r="5"/>
    <circle cx="30" cy="52" r="5"/>
    <circle cx="14" cy="46" r="5"/>
    <circle cx="8" cy="30" r="5"/>
    <circle cx="14" cy="14" r="5"/>
  </g>
</svg>
```

---

## Take turns

### 1. Make one dot fade

Open up the first dot. Take the `/` off its end, put an `animate` inside, and close it with `</circle>`:

```xml
    <circle cx="30" cy="8" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" repeatCount="indefinite"/>
    </circle>
```

**You should see:** the dot at the top fades away, comes back at once, and fades again. **It happens in both rings.**

<p><img src="../../../images/svg/core/18-animate-and-set/step-1.webp" alt="A clip of the two rings, large and small. In both of them, the dot at the top fades out, again and again" width="520"></p>

**If you don't:** if the drawing has disappeared, there's a `</circle>` missing. The log says so.

And there it is: a background that moves. Whoever uses this file gets the movement too, without knowing about it.

---

### 2. Start the next one later

If all of them faded together, it'd be a blinking ring. Each has to start a bit after the one before. Do the same to the second dot, with one more attribute:

```xml
    <circle cx="46" cy="14" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" begin="0.1s" repeatCount="indefinite"/>
    </circle>
```

**`begin="0.1s"`** is when it starts: a tenth of a second after the drawing appears.

**You should see:** two dots, and the second is always a bit behind.

<p><img src="../../../images/svg/core/18-animate-and-set/step-2.webp" alt="A clip of the two rings. The dot at the top fades, and the one to its right does the same a moment later" width="520"></p>

**If you don't:** if they fade together, look for the `s` in `0.1s`, and for both quotes.

---

### 3. Do the other six

What's the third dot's `begin`? And the eighth's?

Each is a tenth later than the last, so they go `0.2s`, `0.3s`, and on to `0.7s`. Why does that come out even? There are eight dots, and one fade takes `0.8s`. When the eighth has started, it's the first one's turn again.

Give the other six their `animate`:

```xml
    <circle cx="52" cy="30" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" begin="0.2s" repeatCount="indefinite"/>
    </circle>
    <circle cx="46" cy="46" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" begin="0.3s" repeatCount="indefinite"/>
    </circle>
    <circle cx="30" cy="52" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" begin="0.4s" repeatCount="indefinite"/>
    </circle>
    <circle cx="14" cy="46" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" begin="0.5s" repeatCount="indefinite"/>
    </circle>
    <circle cx="8" cy="30" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" begin="0.6s" repeatCount="indefinite"/>
    </circle>
    <circle cx="14" cy="14" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" begin="0.7s" repeatCount="indefinite"/>
    </circle>
```

**You should see:** a light that runs round and round.

<p><img src="../../../images/svg/core/18-animate-and-set/step-3.webp" alt="A clip of the two rings. A bright dot runs round each of them, with a tail that fades out behind it" width="520"></p>

**If you don't:** if one dot is out of step, its number is wrong. Count round from the top.

**That's a real spinner,** in fewer than 30 lines. You could give the file to a friend, and it'd work.

---

## Fast and slow

### 4. Stay away at first

Lots of things take no time at all. A spinner that flashes up for a moment only makes them look slow. So keep it hidden for half a second, and then fade it in.

The eight dots are in a group. Hide the group, and put an `animate` in *it*, just before the `</g>`:

```xml
  <g id="dots" fill="#7db4ff" opacity="0">
```

```xml
    <animate attributeName="opacity" values="0;1" begin="0.5s" dur="0.3s"/>
```

There's no `repeatCount`, so it runs once. **Something's still wrong with it.** Save it, and watch closely.

**You should see:** nothing, then the spinner fades in, *and then it's gone*.

When an animation is over, it lets go. The group is back to what it says itself, and that's `opacity="0"`. If it should *stay* the way it ended, add:

```xml
    <animate attributeName="opacity" values="0;1" begin="0.5s" dur="0.3s" fill="freeze"/>
```

**You should see:** the spinner fades in after half a second, and stays.

<p><img src="../../../images/svg/core/18-animate-and-set/step-4.webp" alt="A clip of the two rings. For half a second there's nothing over the words, then the ring fades in and goes on turning" width="520"></p>

**If you don't:** if it never comes, look at the group's `opacity`. It should be `0` there, and the `animate` should go from `0` to `1`.

It's a strange word to use twice. On a shape, `fill` is a colour. **On an animation, `fill` is what happens at the end.**

---

### 5. Say when it takes long

After five seconds, people start to wonder. Turning the dots orange tells them that you know. There's nothing in between here: it's blue, and then it's orange. For that, there's **`set`**. Put it in the group as well:

```xml
    <set attributeName="fill" to="#ffb347" begin="5s"/>
```

It gives something a new value at one moment, and leaves it there. The dots have no colour of their own, so all of them take the group's.

**You should see:** after five seconds, an orange spinner.

<p><img src="../../../images/svg/core/18-animate-and-set/step-5.webp" alt="The two rings, blue on the left and orange on the right" width="560"></p>

**If you don't:** if only some are orange, the others have a `fill` of their own.

To see it again, save the file. The drawing is read again, and its clock starts from zero.

---

## End it

### 6. Fade it out from Java

The photos are here. Now the spinner should go, and only your Java knows when. It can add an `animate` too. In `SyncPage.java` there's an empty method, `done`, and the button calls it:

```java
    private void done() {
        spinner.find("dots").append(
                SvgAnimation.animate("opacity").values("1", "0").dur("0.4s").freeze(true));
        words.setText("All 24 photos are here");
    }
```

- **`spinner.find("dots")`** is the group.
- **`SvgAnimation.animate("opacity")`** is an `<animate>`, and each part after it is an attribute that you know. `freeze(true)` is `fill="freeze"`.

It has no `begin`, so it starts when you add it. It needs `import com.crystalgraphics.svg.anim.SvgAnimation;`. Start the game again, wait for the spinner, and press *It's done*.

**You should see:** the big spinner fades out, and the words change.

<p><img src="../../../images/svg/core/18-animate-and-set/step-6.webp" alt="A clip of the Sync window. The pointer presses the button that says it's done. The large ring fades out, and the words change to: all 24 photos are here" width="520"></p>

**If you don't:** if it comes back after it has faded, the `freeze(true)` is missing.

**The small one goes on turning.** It's a background, and Java can't reach in there any more than CSS can. If you'll need to change a drawing later, use an `SvgElement`.

---

## Change the shape itself

You can animate anything that a shape has. Even `d`, the path. Then the shape turns into another one, and that's how you'd draw a flame:

<p><img src="../../../images/svg/core/18-animate-and-set/flame.webp" alt="A clip of a candle. Its flame leans to the right, then stands up again, over and over" width="300"></p>

```xml
<path fill="#ffb347">
  <animate attributeName="d" dur="1.2s" repeatCount="indefinite" values="
      M30 6 C42 24 46 34 30 48 C14 34 18 24 30 6 Z;
      M36 8 C40 24 48 36 30 48 C16 36 22 26 36 8 Z;
      M30 6 C42 24 46 34 30 48 C14 34 18 24 30 6 Z"/>
</path>
```

There are three paths, with a `;` between them. The last is the first one again, so that it loops. **They all need the same letters in the same order:** `M`, `C`, `C`, `Z`. Only the numbers change. Two animations of different lengths, on two flames, never look the
same twice.

---

## SMIL or CSS?

They can do the same movements. Ask *who should decide*:

| Use | When |
|---|---|
| **CSS** | the drawing is on your page, and your stylesheet should decide. Or it moves because somebody points at it |
| **an animation in the drawing** | it has to move as a background or an icon, or in somebody else's app. Or one part has to wait for another, which is [lesson 21](21-timing.md) |

If both change the same thing, the one in the drawing wins while it runs. [SVG animation](../reference/animation.md) has everything that `animate` can take.

---

## Try it yourself

**Make each dot shrink as it fades.** It should start a bit bigger, too.

A shape can have more than one `animate` in it. Which attribute of a circle is its size?

<details>
<summary>Show the answer</summary>

Its radius, `r`. Give each dot a second line, with the same times as its first. This is the second dot:

```xml
    <circle cx="46" cy="14" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" begin="0.1s" repeatCount="indefinite"/>
      <animate attributeName="r" values="6;2" dur="0.8s" begin="0.1s" repeatCount="indefinite"/>
    </circle>
```

<p><img src="../../../images/svg/core/18-animate-and-set/answer.webp" alt="A clip of the two rings. The dots shrink as they fade, so the light that runs round has a pointed tail" width="520"></p>

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/18-animate-and-set-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/spinner.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 60 60">
  <g id="dots" fill="#7db4ff" opacity="0">
    <circle cx="30" cy="8" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" repeatCount="indefinite"/>
    </circle>
    <circle cx="46" cy="14" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" begin="0.1s" repeatCount="indefinite"/>
    </circle>
    <circle cx="52" cy="30" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" begin="0.2s" repeatCount="indefinite"/>
    </circle>
    <circle cx="46" cy="46" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" begin="0.3s" repeatCount="indefinite"/>
    </circle>
    <circle cx="30" cy="52" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" begin="0.4s" repeatCount="indefinite"/>
    </circle>
    <circle cx="14" cy="46" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" begin="0.5s" repeatCount="indefinite"/>
    </circle>
    <circle cx="8" cy="30" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" begin="0.6s" repeatCount="indefinite"/>
    </circle>
    <circle cx="14" cy="14" r="5">
      <animate attributeName="opacity" values="1;0.15" dur="0.8s" begin="0.7s" repeatCount="indefinite"/>
    </circle>
    <animate attributeName="opacity" values="0;1" begin="0.5s" dur="0.3s" fill="freeze"/>
    <set attributeName="fill" to="#ffb347" begin="5s"/>
  </g>
</svg>
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/SyncPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.svg.anim.SvgAnimation;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class SyncPage extends UIElement {

    private final SvgElement spinner = new SvgElement("wolfquest:textures/gui/spinner.svg");
    private final UIText words = new UIText("Fetching your photos...");

    public SyncPage() {
        addClass("page");
        spinner.addClass("spinner");
        words.addClass("words");

        // A small one in a row. It's only a background
        UIElement icon = new UIElement();
        icon.addClass("icon");
        UIElement row = new UIElement();
        row.addClass("row");
        row.append(icon, new UIText("harbour-at-night.png"));

        Button finish = new Button("It's done");
        finish.onPressed.connect(this::done);

        append(spinner, words, row, finish);
    }

    private void done() {
        spinner.find("dots").append(
                SvgAnimation.animate("opacity").values("1", "0").dur("0.4s").freeze(true));
        words.setText("All 24 photos are here");
    }
}
```

</details>

The stylesheet is just as you got it:

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/sync.css</code></summary>

```css
/* Something's on its way */

.page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 16px;
    background: #171b26;
    color: #dfe5f2;
}

.spinner {
    width: 120px;
    height: 120px;
}

.words {
    font-size: 24px;
}

.row {
    flex-direction: row;
    align-items: center;
    gap: 10px;
    padding: 8px 16px;
    border-radius: 8px;
    background: #242b3b;
    color: #aeb9cf;
}

.icon {
    width: 22px;
    height: 22px;
    background: url("wolfquest:textures/gui/spinner.svg") center / contain no-repeat;
}
```

</details>

---

## You can now

- put a movement inside a drawing, so that it goes wherever the drawing goes
- have shapes take turns
- decide what happens when an animation is over
- choose between CSS and an animation in the drawing

---

## Next

Your dots stay where they are. They only fade. [Lesson 19, Movement: turn, grow and follow a path](19-movement.md) makes a radar, whose beam turns, whose rings grow, and whose ships sail along paths of their own.
