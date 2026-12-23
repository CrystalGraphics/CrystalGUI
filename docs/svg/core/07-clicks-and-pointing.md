---
title: "Clicks and pointing: let people choose a shape"
description: Make a map whose lands light up, say what they are, and bring you closer when you click them.
sidebar_position: 8
kind: lesson
---

# Clicks and pointing: let people choose a shape

<!-- remake: python tools/studio/studio.py take svg/core/07-clicks-and-pointing -->

A button is a rectangle. That's fine for *Save*. But what if somebody should choose a country, or a seat in a theatre, or which arm the armour goes on? None of those are rectangles.

Every shape in a drawing can be a button, whatever its outline. Here's your island from [Lesson 4, viewBox: fit a drawing into any space](04-viewbox.md), and now you can go there:

<p><img src="../../../images/svg/core/07-clicks-and-pointing/finished.webp" alt="A clip of a map of an island. The pointer crosses the lands, and each one gets lighter. It clicks the Copper Hills, the map glides in until they fill the window, and the words under it say The Copper Hills. Bring a coat, and a pickaxe. Then Whole map is pressed, and the map glides back out" width="640"></p>

**Get ready to:**

- light up the land that somebody points at
- find out which land they clicked
- keep it lit, and bring the map closer
- let people use it with only a keyboard

---

## Where you'd use it

Wherever people choose from a picture and not from a list:

<p><img src="../../../images/svg/core/07-clicks-and-pointing/uses.webp" alt="Six small pieces of UI: the seats in a theatre with two chosen, a body to choose armour for with its chest lit, a weapon wheel with one slice lit, the floor plan of a flat, a keyboard with W, A, S and D lit, and a calendar with one day chosen" width="866"></p>

---

## What counts as the shape

For a button, it's easy to say where it is. For a drawing, there's one rule: **a shape is where its paint is.**

<p><img src="../../../images/svg/core/07-clicks-and-pointing/paint.webp" alt="Three circles with the places that count tinted red. A filled circle counts everywhere. A ring counts only on its line, and not in its middle. The same ring with pointer-events: fill counts in its middle too" width="860"></p>

Point at a filled circle, and you're on it. Point through the hole in a ring, and you're on whatever's *behind* the ring. Most of the time that's just what you'd want, and when it isn't, you can change it. You'll do that in step 3.

---

## What you need

- **[Lesson 6, Change a drawing while it's on the screen](06-change-a-drawing.md)** helps, because it shows how a button runs your code. This lesson says it again, shortly.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/07-clicks-and-pointing/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-travel`, start the game from there, and open
  *Travel* from the launcher.
- **Three of its files open in your editor:**
  - `src/main/java/com/example/wolfquest/MapPage.java`, the page
  - `src/main/resources/assets/wolfquest/ui/styles/travel.css`, the stylesheet
  - `src/main/resources/assets/wolfquest/textures/gui/map.svg`, the drawing

### What's in the mod

*Travel* is a map, with a strip under it for a few words. Nothing in it can be clicked yet:

<p><img src="../../../images/svg/core/07-clicks-and-pointing/start.webp" alt="The Travel window: the island fills it, and a dark strip under it says Where to? Choose a land." width="560"></p>

The map has seven places in it, and each is one shape. They all have the class `land`, and an `id` of their own:

```xml
  <polygon id="wood" class="land" points="20,62 28,40 …" fill="#5fa463"/>
```

The others are `hills`, `sands`, `marsh`, `fields`, `town`, and a small ring called `stones`. The trees, the mountains and the houses are on top of them, all in one group with the class `details`.

---

## Notice the pointer

### 1. Light up the land

You know this one from your flame. A shape can have `:hover`, like anything else. Add these at the end of `travel.css`:

```css
.land:hover {
    filter: brightness(1.25);
}

.land {
    cursor: pointer;
}
```

- **`filter: brightness(1.25)`** makes the land a quarter brighter, whatever its own colour is. So one rule does for all seven.
- **`cursor: pointer`** turns the arrow into a hand, which is how people know that they can click.

Save it, and move over the map.

**You should see:** each land gets brighter as you reach it. **But go slowly over the wood.** Each time you touch a tree, the light goes out.

<p><img src="../../../images/svg/core/07-clicks-and-pointing/step-1.webp" alt="Two pictures of the wood. With the pointer on the grass, the wood is bright. With the pointer on a tree, it isn't" width="880"></p>

**If you don't:** if nothing lights up, check the dot in `.land`.

---

### 2. Point through the trees

A tree is a shape too, and it's in front. So when you're on a tree, you *aren't* on the land. The trees don't do anything with the pointer, so let it go through them:

```css
.details {
    pointer-events: none;
}
```

**`pointer-events: none`** means *as far as the pointer goes, you aren't here*. It's on the group, and it passes down to everything inside: the trees, the mountains, the road and the coastline.

**You should see:** the wood stays bright all the way across.

**If you don't:** the class is on the group in the drawing, `<g class="details">`. Check that your rule says the same.

You'll need this one often. It's for any label, shadow or decoration that sits on top of something people click.

---

### 3. Make a ring count as a whole

In the fields, there's a small ring of standing stones. It's a circle with a thick, broken line and no fill:

```xml
<circle id="stones" class="land" tabindex="0" cx="88" cy="84" r="9" fill="none" stroke="#8f8ba3" stroke-width="4" stroke-dasharray="3 2.6"><title>The Counting Stones</title></circle>
```

Point at a stone, and it lights up. **Now point at the middle of the ring. What do you expect?**

The *fields* light up. There's no paint in the middle, so the pointer goes through to what's behind. For somebody who's trying to click a tiny ring of stones, that's no fun at all. Add:

```css
#stones {
    pointer-events: fill;
}
```

**`fill`** here means *count the inside, whether it's painted or not*.

**You should see:** the stones light up wherever you point inside the ring.

<p><img src="../../../images/svg/core/07-clicks-and-pointing/step-3.webp" alt="Two pictures of the ring of stones, close up, with the pointer in its middle. In the first, the green field around it is bright. In the second, the stones are" width="880"></p>

**If you don't:** it's `#stones`, with a `#`, because that's its `id`.

---

## Hear a click

### 4. Say which land it was

The map notices the pointer now, but your Java doesn't know about it yet. In `MapPage.java`, at the end of the constructor, add:

```java
        map.onClick("wood", () -> name.setText("The Whispering Wood"));
```

Read it as *when somebody clicks the shape called `wood`, run what's after the arrow*. `name` is the big text under the map.

You changed the Java, so start the game again. Click the wood.

**You should see:** the words under the map change to *The Whispering Wood*.

<p><img src="../../../images/svg/core/07-clicks-and-pointing/step-4.webp" alt="The map with the pointer on the wood, and The Whispering Wood written under the map" width="560"></p>

**If you don't:** if the log says `nothing in the drawing has that id`, the word in `onClick` doesn't match the drawing's.

---

### 5. Do the same for all seven

Each land has a name, and a few words about it. That's seven lines like the last one, and each would have two things to do. So put the work in two methods, under the constructor:

```java
    // Says what happens when somebody clicks one land
    private void land(String id, String title, String words) {
        map.onClick(id, () -> choose(id, title, words));
    }

    private void choose(String id, String title, String words) {
        name.setText(title);
        about.setText(words);
    }
```

- **`land(…)`** listens to one shape, and passes on what to say about it.
- **`choose(…)`** does what should happen. At the moment that's only the two texts, and it's about to be more.

Now replace the line from step 4 with one for each land:

```java
        land("wood", "The Whispering Wood", "Nobody agrees on what it says.");
        land("hills", "The Copper Hills", "Bring a coat, and a pickaxe.");
        land("sands", "The Red Sands", "Somebody buried something here.");
        land("marsh", "The Long Marsh", "It's longer than it looks.");
        land("fields", "The Old Fields", "The scarecrows moved again.");
        land("town", "Harrow", "Soup, beds and bad directions.");
        land("stones", "The Counting Stones", "Count them twice. It's never the same.");
```

**You should see:** a name and a few words for each land you click.

**If you don't:** if one of them does nothing, look at its first word. That's the `id`.

---

### 6. Keep the chosen one lit

Click a land and move away, and the light goes out. It should stay, so that people can see what they chose. That's a class again, and a new rule:

```css
.chosen {
    filter: brightness(1.25);
}
```

It's the same look as pointing at it. Then Java has to give the class to the new land, **and take it from the last one.** So it has to remember which that was. Add a field under `about`:

```java
    private String chosen;                               // the id of the chosen land, or null
```

And change `choose` to this:

```java
    private void choose(String id, String title, String words) {
        name.setText(title);
        about.setText(words);

        if (chosen != null) {
            map.shape(chosen).removeClass("chosen");
        }
        map.shape(id).addClass("chosen");
        chosen = id;
    }
```

The first time, nothing has been chosen, so `chosen` is `null` and there's nothing to take away. After that, the old land loses the class, the new one gets it, and we remember it for next time.

**You should see:** the land you clicked stays bright until you click another.

<p><img src="../../../images/svg/core/07-clicks-and-pointing/step-6.webp" alt="The Red Sands are bright, although the pointer is somewhere else" width="560"></p>

**If you don't:** if two lands are lit, the last line of `choose` is missing.

---

### 7. Go there

This is what makes it feel like a real map. Add one line at the end of `choose`:

```java
        map.zoomTo(id);
```

It moves the `viewBox` for you, smoothly, until that land fills the window. You'll want a way back, so add a button at the end of the constructor:

```java
        Button back = new Button("Whole map");
        back.addClass("back");
        back.onPressed.connect(() -> map.showAll());
        append(back);
```

It needs `import com.crystalgui.widget.control.Button;`, and a place:

```css
.back {
    position: absolute;
    left: 16px;
    top: 16px;
}
```

`position: absolute` lets it lie on top of the map, `16px` from the left and the top.

**You should see:** the map glides in when you click a land, and out again when you press *Whole map*.

<p><img src="../../../images/svg/core/07-clicks-and-pointing/step-7.webp" alt="The Copper Hills fill the window, with their mountains large and sharp, and the button Whole map in the corner" width="560"></p>

**If you don't:** if it zooms and there's no button, check that `append(back)` is there.

**One more line, for free.** People will try to drag a map, because they always do. At the end of the constructor:

```java
        map.playersCanZoom(true);
```

Now the mouse wheel zooms, and dragging moves the map about.

---

## Make it easy for everybody

### 8. Give it a tooltip

Before they click, people want to know what they're pointing at. Six of the lands have the answer already, and the wood doesn't. In `map.svg`, find its line. It ends in `/>`, so there's no room for anything inside it. Open it up, and put a `title` in:

```xml
  <polygon id="wood" class="land" points="20,62 28,40 …" fill="#5fa463"><title>The Whispering Wood</title></polygon>
```

A **`title`** isn't drawn. It's the shape's name, and it comes up beside the pointer when somebody rests on it.

**You should see:** a small label that says *The Whispering Wood*, when you hold the pointer still over it.

<p><img src="../../../images/svg/core/07-clicks-and-pointing/step-8.webp" alt="The pointer is over the wood, and a small label beside it says The Whispering Wood" width="560"></p>

**If you don't:** if the whole map has stopped changing, the tag isn't closed. It needs `</polygon>` at the end.

---

### 9. Let the keyboard reach it

Some people don't use a mouse, and some are on a sofa with a controller. They move from one thing to the next with **Tab**. It skips the wood, because nothing says that anybody can go there. Give it a `tabindex`, as the others have:

```xml
  <polygon id="wood" class="land" tabindex="0" points="20,62 28,40 …" fill="#5fa463"><title>The Whispering Wood</title></polygon>
```

**`tabindex="0"`** means *stop here too, in the usual order*. And **Enter** on a land is a click, so your Java works already.

People have to see where they are. That's a state you've met on buttons, `:focus-visible`:

```css
.land:focus-visible {
    outline: none;
    stroke: white;
    stroke-width: 3px;
}
```

CrystalGUI draws a blue rectangle round whatever the keyboard is on. A land isn't a rectangle, so `outline: none` takes that away, and a line round the land itself does the job better.

**You should see:** press **Tab** a few times, and a white line goes round each land in turn. Press **Enter**, and you travel there.

<p><img src="../../../images/svg/core/07-clicks-and-pointing/step-9.webp" alt="The Whispering Wood has a white line round it" width="560"></p>

**If you don't:** if **Tab** skips the wood, check that the `tabindex` is in its opening tag, before the `>`.

That's a map that anybody can use.

---

## What else a drawing can hear

`onClick` has some friends. They all work in the same way:

| When somebody | Write |
|---|---|
| **reaches a shape, and leaves it** | `map.onHover("wood", () -> …, () -> …)` |
| **clicks, and you need to know where** | `map.onClick("fields", (x, y) -> …)`. The numbers are in the drawing's units |
| **moves over the drawing** | `map.onMove((x, y) -> …)` |
| **drags a shape** | `map.onDrag("gem", (x, y) -> …)` |

<table>
<tr>
<td width="50%" valign="top"><b><a href="../reference/interaction.md#follow-the-pointer">Follow the pointer</a></b><br>A dot slides along a chart, and the words say what it's on.<br><br><a href="../reference/interaction.md#follow-the-pointer"><img src="../../../images/svg/reference/interaction/forecast.webp" alt="A temperature chart with a dot that follows the pointer along the line"></a></td>
<td width="50%" valign="top"><b><a href="../reference/interaction.md#let-players-drag-a-shape">Move a shape</a></b><br>Two handles bend a curve as they're dragged.<br><br><a href="../reference/interaction.md#let-players-drag-a-shape"><img src="../../../images/svg/reference/interaction/curve.webp" alt="A curve that bends as somebody drags its handles"></a></td>
</tr>
</table>

**You can put a real button on a drawing, too,** or a text box, or anything else that isn't a shape. That's what a [foreignObject](../reference/java.md#put-buttons-and-other-elements-in-a-drawing) is for: a rectangle in the drawing
that holds ordinary elements. It moves and grows with everything round it.

---

## Try it yourself

**Say a land's name under the map while somebody points at it,** before they click. When they leave, the words should go back to what they were.

`map.onHover(id, …, …)` takes two things to run: one for when the pointer arrives, and one for when it goes. Where would you put it, so that it works for all seven?

<details>
<summary>Show the answer</summary>

In `land(…)`, because that runs once for each of them. And the page has to remember the chosen land's name, so there's one more field, `chosenName`:

```java
    private String chosenName = "Where to?";

    private void land(String id, String title, String words) {
        map.onClick(id, () -> choose(id, title, words));
        map.onHover(id, () -> name.setText(title), () -> name.setText(chosenName));
    }
```

At the end of `choose`, keep it up to date:

```java
        chosenName = title;
```

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/07-clicks-and-pointing-finished/).

<details>
<summary><code>src/main/java/com/example/wolfquest/MapPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class MapPage extends UIElement {

    private final SvgElement map = new SvgElement("wolfquest:textures/gui/map.svg");
    private final UIText name = new UIText("Where to?");
    private final UIText about = new UIText("Choose a land.");
    private String chosen;                               // the id of the chosen land, or null

    public MapPage() {
        addClass("page");
        map.addClass("map");
        name.addClass("name");

        UIElement card = new UIElement();
        card.addClass("card");
        card.append(name, about);

        append(map, card);

        land("wood", "The Whispering Wood", "Nobody agrees on what it says.");
        land("hills", "The Copper Hills", "Bring a coat, and a pickaxe.");
        land("sands", "The Red Sands", "Somebody buried something here.");
        land("marsh", "The Long Marsh", "It's longer than it looks.");
        land("fields", "The Old Fields", "The scarecrows moved again.");
        land("town", "Harrow", "Soup, beds and bad directions.");
        land("stones", "The Counting Stones", "Count them twice. It's never the same.");

        Button back = new Button("Whole map");
        back.addClass("back");
        back.onPressed.connect(() -> map.showAll());
        append(back);

        map.playersCanZoom(true);
    }

    // Says what happens when somebody clicks one land
    private void land(String id, String title, String words) {
        map.onClick(id, () -> choose(id, title, words));
    }

    private void choose(String id, String title, String words) {
        name.setText(title);
        about.setText(words);

        if (chosen != null) {
            map.shape(chosen).removeClass("chosen");
        }
        map.shape(id).addClass("chosen");
        chosen = id;
        map.zoomTo(id);
    }
}
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/travel.css</code></summary>

```css
/* The map to choose from */

.page {
    width: 100%;
    height: 100%;
}

.map {
    width: 100%;
    height: 320px;
    background: #2f7fa8;
}

.card {
    height: 80px;
    padding: 0 20px;
    justify-content: center;
    background: #10141c;
    color: #d5dae3;
}

.name {
    color: white;
    font-size: 24px;
    font-weight: bold;
}

.land:hover {
    filter: brightness(1.25);
}

.land {
    cursor: pointer;
}

.details {
    pointer-events: none;
}

#stones {
    pointer-events: fill;
}

.chosen {
    filter: brightness(1.25);
}

.back {
    position: absolute;
    left: 16px;
    top: 16px;
}

.land:focus-visible {
    outline: none;
    stroke: white;
    stroke-width: 3px;
}
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/map.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 120">
  <!-- the sea and the beach -->
  <rect width="240" height="120" fill="#2f7fa8"/>
  <polygon points="20,62 28,40 48,20 78,14 104,24 128,12 160,16 192,26 216,48 210,76 188,92 156,104 126,98 98,108 62,102 36,84" fill="none" stroke="#7cc3dc" stroke-width="12" stroke-linejoin="round"/>

  <!-- the lands -->
  <polygon id="wood" class="land" tabindex="0" points="20,62 28,40 48,20 78,14 104,24 96,48 62,58" fill="#5fa463"><title>The Whispering Wood</title></polygon>
  <polygon id="hills" class="land" tabindex="0" points="104,24 128,12 160,16 192,26 172,48 134,42 96,48" fill="#c98b5a"><title>The Copper Hills</title></polygon>
  <polygon id="sands" class="land" tabindex="0" points="192,26 216,48 210,76 188,92 164,72 172,48" fill="#e3a857"><title>The Red Sands</title></polygon>
  <polygon id="marsh" class="land" tabindex="0" points="188,92 156,104 126,98 98,108 110,76 164,72" fill="#7fb0a2"><title>The Long Marsh</title></polygon>
  <polygon id="fields" class="land" tabindex="0" points="98,108 62,102 36,84 20,62 62,58 96,48 110,76" fill="#b7c66b"><title>The Old Fields</title></polygon>
  <polygon id="town" class="land" tabindex="0" points="96,48 134,42 172,48 164,72 110,76" fill="#d9cfc0"><title>Harrow</title></polygon>
  <circle id="stones" class="land" tabindex="0" cx="88" cy="84" r="9" fill="none" stroke="#8f8ba3" stroke-width="4" stroke-dasharray="3 2.6"><title>The Counting Stones</title></circle>

  <!-- what is on them -->
  <g class="details">
    <path d="M40 42 l-4 7 h8 Z M50 32 l-4 7 h8 Z M60 24 l-4 7 h8 Z M54 44 l-4 7 h8 Z M68 36 l-4 7 h8 Z M78 24 l-4 7 h8 Z M80 40 l-4 7 h8 Z M66 48 l-4 7 h8 Z M90 32 l-4 7 h8 Z" fill="#2f6b45"/>
    <path d="M122 34 l9 -14 l9 14 Z M138 36 l11 -17 l11 17 Z M112 38 l6 -9 l6 9 Z" fill="#8f5a38"/>
    <path d="M128 24.7 l3 -4.7 l3 4.7 Z M145.8 24 l3.2 -5 l3.2 5 Z" fill="#fff4e4"/>
    <path d="M178 58 q5 -5 10 0 t10 0 M182 70 q5 -5 10 0 t10 0 M176 80 q4 -4 8 0" fill="none" stroke="#b9772f" stroke-width="1.5"/>
    <path d="M124 88 v-6 M128 90 v-7 M132 88 v-6 M150 90 v-6 M154 92 v-7 M158 90 v-6" stroke="#3f7568" stroke-width="1.5"/>
    <path d="M38 76 l18 -7 M42 83 l18 -7 M50 89 l18 -7 M60 95 l18 -7" stroke="#8a9a45" stroke-width="1.5"/>
    <path d="M112 70 Q136 68 158 62 T196 48" fill="none" stroke="#fff4e4" stroke-width="2" stroke-dasharray="4 3"/>
    <path d="M112 62 v-6 l4 -4 l4 4 v6 Z M122 66 v-7 l5 -5 l5 5 v7 Z M150 60 v-6 l4 -4 l4 4 v6 Z" fill="#a4553f"/>
    <path d="M134 66 V52 h2 v2 h2 v-2 h2 v2 h2 v-2 h2 V66 Z" fill="#6d6a75"/>
    <polygon points="20,62 28,40 48,20 78,14 104,24 128,12 160,16 192,26 216,48 210,76 188,92 156,104 126,98 98,108 62,102 36,84" fill="none" stroke="#fff4e4" stroke-width="2" stroke-linejoin="round"/>
  </g>
</svg>
```

</details>

---

## You can now

- make any shape light up, and let the pointer through what's in front of it
- run your Java when somebody clicks a shape, and know which one it was
- glide in to a part of a drawing, and back
- make a drawing that works from the keyboard

---

## Next

Your map has trees, houses and a tower, and moving a house means changing every number in it. [Lesson 8, Groups and transforms: move shapes together](08-groups-and-transforms.md) moves whole pieces of a drawing at once, and
builds a clock to prove it.
