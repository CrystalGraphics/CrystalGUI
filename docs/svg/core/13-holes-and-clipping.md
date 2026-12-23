---
title: "Holes and clipping: cut a picture to a shape"
description: Put a portrait in a gold hexagon, cut real buttons to the same shape, and look at the stars through a spyglass.
sidebar_position: 14
kind: lesson
---

# Holes and clipping: cut a picture to a shape

<!-- remake: python tools/studio/studio.py take svg/core/13-holes-and-clipping -->

Every picture file is a rectangle. Every photo, every screenshot, every portrait. And yet the best profile pictures are round, or hexagons, or shields. Nobody made those files that shape. They were **cut**:

<p><img src="../../../images/svg/core/13-holes-and-clipping/finished.webp" alt="A clip of a window called Profile. A portrait of Mira is in a large hexagon with a gold frame, and a badge that says 24 on its lowest corner. Beside it are the name and four small hexagons, each with a friend's portrait. The pointer clicks Kofi, then Juno, and the large portrait, the name and the line under it change" width="660"></p>

There are two ideas in that window. One shape says *how much of a picture you see*. The other is a shape with a hole in it. They're both quick to learn, and you'll use them all the time.

**Get ready to:**

- put a picture in a drawing, and cut it to a hexagon
- make a frame, which is a shape with a hole
- cut ordinary buttons with the very same hexagon
- show somebody else's portrait from Java

---

## Where you'd use it

<p><img src="../../../images/svg/core/13-holes-and-clipping/uses.webp" alt="Six small pieces of UI: round portraits in a chat, a train ticket with a bite out of each side, a photo that shows through the word TOKYO, a speech bubble, a round window of a ship with the sea outside, and a photo cut into three slanted strips" width="866"></p>

---

## A window in a sheet of paper

Lay a sheet of paper over a photo, so that you can't see it. Then cut a hexagon out of the paper. Now you see a hexagon of photo.

**The photo hasn't changed.** It's still a whole rectangle under there. The hole only decides which part of it reaches your eyes.

<p><img src="../../../images/svg/core/13-holes-and-clipping/window.webp" alt="Three pictures. First, a square portrait. Second, a sheet of grey paper with a hexagon cut out of it. Third, the sheet lies on the portrait, faintly see-through, and the portrait shows in the hexagon" width="860"></p>

In a drawing, that hole is called a **clip path**. It's a shape that nobody ever sees. It has no colour and no line. All it does is say *where something else may show*.

---

## What you need

- **[Lesson 7, Clicks and pointing: let people choose a shape](07-clicks-and-pointing.md)** helps for the spyglass at the end. You don't need its code.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/13-holes-and-clipping/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-profile`, start the game from there, and open *Profile*
  from the launcher.
- **Three of its files open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui/profile.svg`, the drawing
  - `src/main/resources/assets/wolfquest/ui/styles/profile.css`, the stylesheet
  - `src/main/java/com/example/wolfquest/ProfilePage.java`, the page, for the last step

### What's in the mod

*Profile* has a name, a line about somebody, and four friends to choose from. Where the portrait should be, there's only a badge with a number:

<p><img src="../../../images/svg/core/13-holes-and-clipping/start.webp" alt="The Profile window. On the left is an empty space, with a small round badge that says 24. On the right it says Mira, Bakes on Thursdays, and there are four square portraits in a row" width="600"></p>

There are four portraits beside the drawing, `mira.svg`, `kofi.svg`, `juno.svg` and `otis.svg`. They're drawings too, but photos would work in just the same way.

The mod has a second app, *Spyglass*. Leave it for the end.

---

## Cut a portrait

### 1. Put a picture in the drawing

A drawing can have pictures in it, from other files. In `profile.svg`, find the comment about the level, and add this above it:

```xml
  <!-- the portrait -->
  <image id="portrait" href="wolfquest:textures/gui/mira.svg" x="10" y="10" width="120" height="120"/>
```

**`image`** draws a file. The `href` is its address, written as you'd write it in CSS. Its `x`, `y`, `width` and `height` say where it goes, as for a rectangle.

**You should see:** a square portrait, with the badge in front.

<p><img src="../../../images/svg/core/13-holes-and-clipping/step-1.webp" alt="The window now has a square portrait of a person with long red hair. The badge overlaps its lower edge" width="600"></p>

**If you don't:** if there's a gap, check the address. It's `wolfquest`, a colon, and then the folders.

---

### 2. Cut it to a hexagon

Now for the paper with the hole. Put this in the `defs`, under the gradient that's there:

```xml
    <clipPath id="hexagon">
      <polygon points="70,10 122,40 122,100 70,130 18,100 18,40"/>
    </clipPath>
```

A **`clipPath`** holds the shape of the hole. This one's a hexagon with six corners, each written as *across,down*. The portrait goes from 10 to 130, so its middle is at 70. That's why the first corner is `70,10`: in the middle, right at the top. Nothing shows yet, because it's in the `defs`. So lay it on the portrait:

```xml
  <image id="portrait" href="wolfquest:textures/gui/mira.svg" x="10" y="10" width="120" height="120" clip-path="url(#hexagon)"/>
```

**You should see:** a portrait in a hexagon.

<p><img src="../../../images/svg/core/13-holes-and-clipping/step-2.webp" alt="The portrait is a hexagon now, with its corners cut away" width="600"></p>

**If you don't:** if the portrait has gone, there's a `clipPath` with that name, and it's empty. If it's still square, the names don't match: the log says which one it couldn't find.

---

### 3. Move the hole

Here's a question to see if the idea has settled. Move the *hexagon* 30 to the right:

```xml
      <polygon points="70,10 122,40 122,100 70,130 18,100 18,40" transform="translate(30 0)"/>
```

**What will you see?** Does the portrait move along, or does something else happen?

**You should see:** the face stays exactly where it was. You're looking at it through a hole that's further to the right.

<p><img src="../../../images/svg/core/13-holes-and-clipping/step-3.webp" alt="The portrait is cut by a hexagon that's further to the right. The face hasn't moved, so its left half is hidden now" width="600"></p>

**If you don't:** if nothing moved, the `transform` has to be on the `polygon`.

That's worth remembering, because it means that **the hole can move while the picture stands still**. You'll do that with a spyglass, at the end. For now, take the `transform` out again.

---

## A shape with a hole in it

### 4. Frame it

The portrait needs a gold frame. A frame is a hexagon with a smaller hexagon cut out of it. You can draw both with **one path**: go round the outside, then lift the pen, and go round the inside. Add it under the portrait:

```xml
  <!-- the frame -->
  <path d="M70 1 L130 35.5 L130 104.5 L70 139 L10 104.5 L10 35.5 Z
      M70 11 L121 40.5 L121 99.5 L70 129 L19 99.5 L19 40.5 Z" fill="url(#gold)"/>
```

**This isn't right yet.** Save it and see.

**You should see:** a big gold hexagon, and no portrait at all.

<p><img src="../../../images/svg/core/13-holes-and-clipping/step-4-solid.webp" alt="A solid gold hexagon covers the portrait" width="600"></p>

Its numbers are the same hexagon again, twice. The top corner was at `70,10`. Pushed out a little it's `70 1`, and pulled in a little it's `70 11`.

The pen drew two hexagons, and both of them were filled in. We have to say that the inner one is a *hole*. Add one attribute at the end of that tag:

```xml
fill-rule="evenodd"
```

**You should see:** a gold frame, with the portrait in it.

<p><img src="../../../images/svg/core/13-holes-and-clipping/step-4.webp" alt="The portrait has a gold frame round it, and the badge sits on its lowest corner" width="600"></p>

**If you don't:** it's one word, `evenodd`, and it goes before the `/>`.

**Why does that work?** Stand somewhere, and walk straight out of the drawing. Count how many lines you cross. If it's an *odd* number, such as 1 or 3, you were inside, and it's filled. If it's *even*, such as 2, you weren't:

<p><img src="../../../images/svg/core/13-holes-and-clipping/evenodd.webp" alt="A hexagon with a smaller hexagon in it, twice. From a dot in the middle, an arrow goes out and crosses two lines, so it isn't filled. From a dot in the gold band, an arrow crosses one line, so it is" width="760"></p>

You'll meet this one again. When a letter **O** or a ring that you downloaded shows up as a solid blob, this is the cure.

---

## Cut anything on your page

### 5. Use the hexagon on the buttons

Those friends are square, and they'd look better as hexagons too. But they aren't in the drawing. They're ordinary buttons, with a background.

That doesn't matter. **CSS can use the same hole.** In `profile.css`, add a line to the `.friend` rule:

```css
.friend {
    width: 64px;
    height: 64px;
    border-radius: 0;
    clip-path: url(#hexagon);
}
```

**You should see:** something, but not quite hexagons.

<p><img src="../../../images/svg/core/13-holes-and-clipping/step-5.webp" alt="The four friends are cut to odd shapes. Only a slanted corner is missing from the top left of each" width="600"></p>

**If you don't:** the drawing with the `clipPath` in it has to be on the same page. Here it is, because the big portrait uses it.

Our hexagon is 120 tall. A button is 64. It's a hole that's too big for the paper.

---

### 6. Make one hexagon that fits everything

We don't want to say *how big* the hexagon is. We want to say *as big as whatever you're cutting*. So measure it in **parts**: `0` is one edge, `1` is the other, and `0.5` is halfway. Change the `clipPath` to this:

```xml
    <clipPath id="hexagon" clipPathUnits="objectBoundingBox">
      <polygon points="0.5,0 0.933,0.25 0.933,0.75 0.5,1 0.067,0.75 0.067,0.25"/>
    </clipPath>
```

- **`clipPathUnits="objectBoundingBox"`** says that the numbers are parts of whatever it cuts.
- **The first corner is `0.5,0`:** halfway across, and right at the top. The next is `0.933,0.25`: nearly at the right edge, and a quarter of the way down. It was `122`, which is 112 across a portrait that's 120 wide, and 112 ÷ 120 is 0.933.

**You should see:** four small hexagons, and the big one looks as it did.

<p><img src="../../../images/svg/core/13-holes-and-clipping/step-6.webp" alt="The four friends are small hexagons now, and the large portrait still is one" width="600"></p>

**If you don't:** if everything has disappeared, the numbers are still the old ones. A hexagon that starts 70 *widths* to the right is a long way off.

It works on anything: a panel, a text box, a whole page, or a Minecraft character that's walking on the spot. And only the shape itself can be clicked now, so the corners of those buttons are gone for good.

---

## Show somebody else

### 7. Change the picture from Java

The names change already when you press a friend. The portrait doesn't. The `image` in the drawing has an `id`, so Java can find it. In `ProfilePage.java`, add a line at the end of `show`:

```java
        profile.image("portrait").href("wolfquest:textures/gui/" + file + ".svg");
```

It puts the address together from three pieces: the folder, the name of the friend's file, and `.svg`. Then **`href(…)`** has the image show that file. The hexagon and the frame don't notice.

Start the game again, and press the friends.

**You should see:** each of them in the big gold frame.

<p><img src="../../../images/svg/core/13-holes-and-clipping/step-7.webp" alt="The window shows Juno, with short black hair and gold earrings, in the gold frame" width="600"></p>

**If you don't:** if the portrait goes away, look in the log for the address that it couldn't find.

That's a real profile card. Four people, one frame, and one hexagon that cuts all five pictures.

---

## A spyglass

Back in step 3, the hole moved and the picture didn't. Now let the hole follow the pointer:

<p><img src="../../../images/svg/core/13-holes-and-clipping/spyglass.webp" alt="A clip of a black window. A brass ring follows the pointer, and inside it there's a night sky: stars, a constellation, a planet with a ring, and a blue whale. Outside the ring everything is dark" width="640"></p>

The whole sky is always there, in a group that's cut by a circle. All Java does is move the circle. `night` is the drawing:

```java
        night.onMove((x, y) -> {
            night.shape("hole").cx(x).cy(y);
            night.shape("ring").cx(x).cy(y);
        });
```

`onMove` says where the pointer is, each time it moves. The `hole` is the circle in the `clipPath`, and the `ring` is the brass one that you can see. It's in your mod already, as an app of its own: open *Spyglass*
from the launcher, and look for the whale.

---

## Do you need a clip path?

| For | Use |
|---|---|
| **a circle or round corners** | [border-radius](../../css/reference/borders/borders-and-corners.md#border-radius), in CSS. `50%` makes a circle |
| **a simple shape on an ordinary element** | CSS's own [clip-path](../../css/reference/images/masks-and-clipping.md#clip-path), such as `polygon(…)` |
| **something in a drawing, or a shape that you've drawn** | a `clipPath`, as in this lesson |
| **an edge that fades** | a mask, which is the next lesson |

[Clipping and masks](../reference/clipping-and-masks.md) has the rest.

---

## Try it yourself

**Make it a shield.** Give the clip path a new shape, and leave everything else alone: the top is flat, the sides go straight down for a bit, and then it comes to a point at the bottom.

It's still measured in parts, from `0` to `1`. Write its five corners first: top left, top right, right side, the point, left side.

<details>
<summary>Show the answer</summary>

```xml
      <polygon points="0.07,0 0.93,0 0.93,0.6 0.5,1 0.07,0.6"/>
```

<p><img src="../../../images/svg/core/13-holes-and-clipping/answer.webp" alt="The four friends and the large portrait are cut to a shield, flat at the top and pointed at the bottom. The gold frame is still a hexagon" width="600"></p>

All five pictures change at once. The gold frame doesn't, so the large portrait sticks out of it now. The frame is a path of its own. It would need the same five corners, twice.

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/13-holes-and-clipping-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/profile.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 140 156">
  <defs>
    <linearGradient id="gold" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ffe9a8"/>
      <stop offset="1" stop-color="#b5762a"/>
    </linearGradient>
    <clipPath id="hexagon" clipPathUnits="objectBoundingBox">
      <polygon points="0.5,0 0.933,0.25 0.933,0.75 0.5,1 0.067,0.75 0.067,0.25"/>
    </clipPath>
  </defs>

  <!-- the portrait -->
  <image id="portrait" href="wolfquest:textures/gui/mira.svg" x="10" y="10" width="120" height="120" clip-path="url(#hexagon)"/>

  <!-- the frame -->
  <path d="M70 1 L130 35.5 L130 104.5 L70 139 L10 104.5 L10 35.5 Z
      M70 11 L121 40.5 L121 99.5 L70 129 L19 99.5 L19 40.5 Z" fill="url(#gold)" fill-rule="evenodd"/>

  <!-- the level -->
  <circle cx="70" cy="138" r="15" fill="#1b2233" stroke="url(#gold)" stroke-width="3"/>
  <text x="70" y="138" fill="white" font-size="14" font-weight="bold" text-anchor="middle" dominant-baseline="central">24</text>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/profile.css</code></summary>

```css
/* A profile, and some friends */

.page {
    width: 100%;
    height: 100%;
    flex-direction: row;
    align-items: center;
    justify-content: center;
    gap: 32px;
    background: linear-gradient(#26304a, #131826);
    color: #b8c1d6;
}

.profile {
    width: 280px;
    height: 312px;
}

.words {
    gap: 4px;
}

.name {
    color: white;
    font-size: 34px;
    font-weight: bold;
}

.friends {
    flex-direction: row;
    gap: 10px;
    margin-top: 18px;
}

.friend {
    width: 64px;
    height: 64px;
    border-radius: 0;
    clip-path: url(#hexagon);
}

.mira {
    background: url("wolfquest:textures/gui/mira.svg");
}

.kofi {
    background: url("wolfquest:textures/gui/kofi.svg");
}

.juno {
    background: url("wolfquest:textures/gui/juno.svg");
}

.otis {
    background: url("wolfquest:textures/gui/otis.svg");
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/ProfilePage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class ProfilePage extends UIElement {

    private final SvgElement profile = new SvgElement("wolfquest:textures/gui/profile.svg");
    private final UIText name = new UIText("Mira");
    private final UIText about = new UIText("Bakes on Thursdays");

    public ProfilePage() {
        addClass("page");
        profile.addClass("profile");
        name.addClass("name");

        UIElement friends = new UIElement();
        friends.addClass("friends");
        friends.append(
                friend("mira", "Mira", "Bakes on Thursdays"),
                friend("kofi", "Kofi", "Repairs clocks and radios"),
                friend("juno", "Juno", "Plays the cello, loudly"),
                friend("otis", "Otis", "Has a boat, and stories"));

        UIElement words = new UIElement();
        words.addClass("words");
        words.append(name, about, friends);

        append(profile, words);
    }

    // A button with a friend's picture on it
    private Button friend(String file, String who, String line) {
        Button button = new Button("");
        button.addClass("friend");
        button.addClass(file);
        button.onPressed.connect(() -> show(file, who, line));
        return button;
    }

    private void show(String file, String who, String line) {
        name.setText(who);
        about.setText(line);
        profile.image("portrait").href("wolfquest:textures/gui/" + file + ".svg");
    }
}
```

</details>

---

## You can now

- cut a picture to any shape you can draw
- make a frame, or anything else with a hole in it
- use one shape to cut things of every size, in a drawing or out of it
- swap a picture from Java

---

## Next

A clip path is a pair of scissors: something shows, or it doesn't. Sometimes you want it to fade away softly at the edge. [Lesson 14, Masks: fade part of a picture](14-masks.md) covers a map in fog, and clears it as you walk.
