---
title: "Follow a drag: let people hold the movement"
description: Build a drawer over a map that people can pull up, let go of halfway or throw shut, with the movement itself in CSS.
sidebar_position: 13
kind: lesson
---

# Follow a drag: let people hold the movement

<!-- remake: python tools/studio/studio.py take css/animations/core/13-follow-a-drag -->

You tap a bakery on a map, and a drawer peeks up from the bottom. You take hold of it and pull. It comes with you, exactly as fast as your hand. You stop, and it stops. You change your mind and flick it down, and it flies shut.

A button would have been enough. But this one feels as if you're *touching* it:

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/opening.webp" alt="A clip of a town map with a white drawer at the bottom that says Harbour Bakery. The pointer takes hold of its top and slowly pulls it up. The map gets darker, a small arrow turns over, and photos of a boat, a bun and a window appear. Let go, it springs open. Then a quick flick downwards throws it shut" width="420"></p>

In all the lessons before this one, a clock decided how far along a movement was, or a scrollbar. Now a hand does.

**Get ready to:**

- hand a movement over to a number
- let a drag set that number
- let go of it, and throw it
- move four things with one hand

---

## Where you'd use it

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/uses.webp" alt="A clip of six small UIs that follow a pointer: a song's bar that's pulled up into a full player, a message swiped away to the side, a line dragged across a photo to compare two versions of it, a slide to answer a call, a card thrown off a pile, and a dial that's turned" width="866"></p>

---

## One number, from 0 to 1

What's a drawer, when it's halfway open? It's halfway up. The map behind it is half as dark as it'll get. The arrow has turned halfway. It looks like a lot to keep track of. But there's only **one** thing to know: *how open is it?*

Call shut `0`, and open `1`. Then everything else follows from that number:

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/three.webp" alt="The map with its drawer three times. At 0 the drawer only peeks up, and the map is bright. At 0.4 it's partly up, and the map is a little darker. At 1 it's open, the map is dark, and the arrow points down" width="866"></p>

You know how to say what something looks like at each point on a way: that's `@keyframes`. All that's new is who does the counting. It's called a **`DrivenTimeline`**: a timeline that Java drives. *(This one's CrystalGUI's own. The web doesn't have it.)*

---

## What you need

- **[Lesson 5: Keyframes: draw a movement that plays by itself](05-keyframes.md), read.** [Lesson 8: Scroll animations: move things as people read](08-scroll-animations.md) gives a movement another timeline as well. It helps, but you can do without it.
- **A fresh copy of [this lesson's mod](../../../../examples/css/animations/core/13-follow-a-drag/),** open in the game. Copy the whole folder to a new place, such as
  `my-town`, start the game from there, and open *Town map* from the launcher.
- **Two of its files open in your editor:**
  - `src/main/resources/assets/mymod/ui/styles/town.css`, the looks. A rule that isn't in the file yet goes at its end.
  - `src/main/java/com/example/mymod/TownPage.java`, the page. Start the game again after you've changed it.

### What's in the mod

A map, and a drawer about a bakery. It's open, and it stays open. Whatever you do, you'll never see the rest of the town:

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/start.webp" alt="The Town map window. A white drawer covers most of the map. It says Harbour Bakery, 4.6 stars, open until 22:00, with three small pictures, a sentence about cinnamon buns, and an address" width="420"></p>

At its top there's a wide button with the bakery's name on it. Java calls it the `grip`. That's where people will take hold of it.

---

## Hand it over

### 1. Draw the way

First the movement, as you'd draw it in any lesson. Where is the drawer when it's shut? `320px` further down. Only its top is left:

```css
@keyframes pull {
    from {
        translate: 0 320px;
    }
}
```

There's no `to`. It ends where it is now. In `.drawer`, let it play, for a moment, with an ordinary clock:

```css
    animation: pull 1s linear both;
```

**You should see:** when you save, the drawer slides up from the bottom, once.

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/step-1.webp" alt="A clip of the map. The drawer slides up from the bottom of the window at an even speed, and stops when it's open" width="420"></p>

**If you don't:** it only takes a second, and saving again doesn't play it again. Close the window and open it: it plays each time the window opens.

That's the whole way, from `0` to `1`. Now take the clock out.

---

### 2. Give it a number instead

In the CSS, the timeline gets a name, and the seconds go. Both lines are in `.drawer`:

```css
    animation: pull linear both;
    animation-timeline: --drawer;
```

You choose the name, and it starts with two hyphens. A **timeline** is whatever decides how far along a movement is. Usually it's a clock. Here, it'll be a number in Java. In `TownPage.java`, make one, next to `grip`:

```java
    /** How far the drawer is open, from 0 to 1. */
    private final DrivenTimeline open = new DrivenTimeline(this);
```

And at the end of the constructor, say what it's called, and put it halfway:

```java
        DrivenTimeline.publish(this, "--drawer", open);
        open.follow(0.5f);
```

- **`publish(this, "--drawer", open)`** is *in this page, `--drawer` means this number*. Your stylesheet can use it now.
- **`follow(0.5f)`** is *go to one half*. At once, without any movement.

The import goes at the top:

```java
import com.crystalgui.style.animation.DrivenTimeline;
```

**You should see:** the drawer stands halfway, and doesn't move.

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/step-2.webp" alt="The map with the drawer standing exactly halfway, so that its name, its photos and half of the map can be seen" width="420"></p>

**If you don't:** if it's all the way open, the two names aren't the same. Look at the hyphens. If it's shut, the line with `follow` is missing.

What do you think `0.1f` looks like? Try it. **You're holding the movement in your hand now,** only that your hand is a number in a file.

---

## Take hold of it

### 3. Let a hand set it

Take the line with `follow` out again. In its place:

```java
        open.followDrag(grip, AnimationTimeline.Axis.Y, -320);
```

```java
import com.crystalgui.style.animation.AnimationTimeline;
```

Read it as ***"follow a drag on the grip, up and down. 320 pixels upwards are the whole way."***

- **`Axis.Y`** is up and down. `Axis.X` would be to the sides.
- **`-320`** has a minus, because `y` counts downwards in CSS, and up is less. And why `320`? It's the same number as in your keyframes. That's why the drawer stays under your hand, and isn't faster or slower.

**You should see:** pull at the bakery's name, and the drawer comes with you. Let go, and it springs to whichever end is nearer.

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/step-3.webp" alt="A clip of the map. The pointer pulls the drawer up a little and lets go, and it springs back down. Then the pointer pulls it past the middle and lets go, and it springs open" width="420"></p>

**If you don't:** if it won't move when you pull it up, the minus is missing. Then up is *less*, and it can't go below shut.

Now **throw it**. Take it only a bit of the way, but quickly, and let go while you're still moving:

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/throw.webp" alt="A clip of the map. The pointer flicks the drawer up a short way, very quickly, and lets go. Though it's nowhere near the middle, the drawer flies all the way open" width="420"></p>

It goes on in your direction, though the other end was nearer. That one line knows how fast your hand was when it let go. The spring starts at that speed, so you can't see where your hand stops and the spring begins. [Lesson 3](03-easing-and-springs.md#5-change-your-mind-halfway) has more about springs that keep their speed.

---

### 4. Take the rest of the room along

The drawer moves. The map should get darker behind it, and the arrow should turn over. How much more Java is that? **None.** They're in the page too, so they know the name:

```css
@keyframes dim {
    from {
        background-color: #10182800;
    }
    to {
        background-color: #10182899;
    }
}

@keyframes flip {
    to {
        rotate: 225deg;
    }
}

.shade {
    pointer-events: none;
    animation: dim linear both;
    animation-timeline: --drawer;
}

.arrow {
    position: absolute;
    right: 26px;
    top: 30px;
    width: 12px;
    height: 12px;
    border-left: 3px solid #7a869f;
    border-top: 3px solid #7a869f;
    rotate: 45deg;
    pointer-events: none;
    animation: flip linear both;
    animation-timeline: --drawer;
}
```

Only the last two lines in `.shade` and in `.arrow` are new. The shade is an element that lies over the map and was see-through until now.

**You should see:** pull slowly. The town gets darker, the arrow turns, and both of them stop when you stop.

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/step-4.webp" alt="A clip of the map. As the pointer pulls the drawer up and down, the map behind it gets darker and lighter, and the arrow at the top right turns over and back" width="420"></p>

**If you don't:** if the drawer turns see-through and doesn't move any more, the two lines are in `.drawer`. They took the place of its own `pull`. They belong in `.shade`.

---

### 5. Let a press do it, too

Not everybody can drag, and not everybody thinks of it. So **whatever a drag does, a press has to do as well.** The grip's a button already. At the end of the constructor:

```java
        grip.onPressed.connect(() ->
                open.animateTo(open.at() < 0.5f ? 1 : 0, CgSpringEasing.physics(1, 170, 26, 0)));
```

```java
import com.crystalgraphics.easing.CgSpringEasing;
```

- **`open.at()`** is the number, as it is now.
- **`open.at() < 0.5f ? 1 : 0`** is *if it's less than half open, 1, or else 0*. So it goes to the other end.
- **`animateTo(1, …)`** goes there with a spring, and doesn't jump.

**You should see:** a press opens it, and another one shuts it. You can still drag it. If you press and *move*, it's a drag, and doesn't count as a press.

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/step-5.webp" alt="A clip of the map. The pointer presses the drawer's top, and it springs open. Another press, and it springs shut" width="420"></p>

**If you don't:** try the middle of the bakery's name. It's the button.

---

## A spring of your own

What are those four numbers in `physics(1, 170, 26, 0)`? They're a real spring, with something hanging on it:

| | What it is | More of it |
|---|---|---|
| `1` | how heavy it is | slower, and harder to stop |
| `170` | how stiff the spring is | faster |
| `26` | how much it's held back, as if it moved through honey | less bouncing |
| `0` | the speed it starts with | leave it. The timeline knows how fast it's going |

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/springs.webp" alt="A clip of three small drawers that open at the same moment. With 170 and 26, it glides up and stops. With 170 and 10, it goes too far and swings a few times. With 600 and 40, it snaps open" width="866"></p>

Change one of them at a time, and look. For something that people do all day, choose one that doesn't bounce.

---

## Turn a page

Does it have to be a drawer? Here's lesson 2's card again, as a page in a book, and lesson 2's half turn as its keyframes. Open *A book* from the launcher, and turn it:

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/book.webp" alt="A clip of an open book. The pointer takes the right page and pulls it slowly to the left. The page turns over in depth, stands upright, shows its back with the number 4, and falls flat on the left side when it's let go" width="560"></p>

The Java is what you've written already, sideways:

```java
        turn.followDrag(leaf, AnimationTimeline.Axis.X, -400);
```

---

## If it should stay where you leave it

A drawer is open or shut. A volume knob isn't. It shouldn't spring anywhere. Then you do the part in the middle yourself: listen to the drag, and call `follow`.

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/knob.webp" alt="A clip of a round volume knob with a yellow mark, and the number 30 under it. The pointer takes it and moves upwards. The knob turns to the right, and the number goes up to 80. When it's let go, it stays there" width="300"></p>

```java
        knob.onMouseDown.connect(press -> {
            float from = volume.at();
            Drag.start(knob, press.getPosition().x(), press.getPosition().y(), new Drag.Listener() {
                @Override
                public void onDragUpdate(float x, float y, float startX, float startY, float across, float down) {
                    volume.follow(Math.max(0, Math.min(1, from - down / 200)));
                }
            }).measuredIn(this);
        });
```

- **`from`** is where the knob was when you took it.
- **`Drag.start(…)`** follows the pointer until it's let go, even outside the window. **`down`** is how many pixels it has gone downwards since then.
- **`from - down / 200`** is the new number. `200` pixels are the whole way, and up is more. `Math.max` and `Math.min` keep it between `0` and `1`.
- **`measuredIn(this)`** measures in the page's pixels. The knob's own pixels turn round with it!

It's in the mod as *Volume*. There, the knob, its mark and its number all follow the same `--volume`.

---

## Try it yourself

**Let the photos wait.** They should only fade in during the second half of the way.

It's a new `@keyframes`, on `.photos`, with the same timeline. **`animation-range`** tells a movement which part of the way is its own: `animation-range: 20% 60%` starts at a fifth, and is done before two thirds. The whole way is `100%`.

<details>
<summary>Show the answer</summary>

```css
@keyframes appear {
    from {
        opacity: 0;
        translate: 0 20px;
    }
}

.photos {
    flex-direction: row;
    gap: 12px;
    margin: 10px 0;
    animation: appear linear both;
    animation-timeline: --drawer;
    animation-range: 50% 100%;
}
```

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/answer.webp" alt="A clip of the map. As the drawer is pulled up, there's an empty space where the photos go. Past the middle, the photos fade in and rise into it" width="420"></p>

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in [the finished
mod](../../../../examples/css/animations/core/13-follow-a-drag-finished/).

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/town.css</code></summary>

```css
/* A map, and a drawer that's always open */

.page {
    width: 100%;
    height: 100%;
    overflow: clip;
}

.page * {
    font-size: 16px;
}

.map, .shade {
    position: absolute;
    left: 0;
    top: 0;
    width: 100%;
    height: 100%;
}

.map {
    background: url("mymod:textures/gui/town.svg") center / cover;
}

.shade {
    pointer-events: none;
    animation: dim linear both;
    animation-timeline: --drawer;
}

.drawer {
    position: absolute;
    left: 0;
    bottom: 0;
    width: 100%;
    height: 412px;
    padding: 0 22px;
    gap: 8px;
    border-radius: 22px 22px 0 0;
    background: #ffffff;
    color: #26304a;
    box-shadow: 0 -4px 24px #00000040;
    animation: pull linear both;
    animation-timeline: --drawer;
}

.page .grip {
    align-self: center;
    justify-content: flex-start;
    width: 376px;
    height: 58px;
    padding: 14px 0 0 0;
    border: none;
    background: #00000000;
    color: #26304a;
}

.page .grip::part(label) {
    font-size: 23px;
    font-weight: bold;
}

.grip::before {
    position: absolute;
    left: 164px;
    top: 9px;
    width: 48px;
    height: 5px;
    border-radius: 3px;
    background: #c9d0de;
    content: "";
}

.arrow {
    position: absolute;
    right: 26px;
    top: 30px;
    width: 12px;
    height: 12px;
    border-left: 3px solid #7a869f;
    border-top: 3px solid #7a869f;
    rotate: 45deg;
    pointer-events: none;
    animation: flip linear both;
    animation-timeline: --drawer;
}

.page .small {
    color: #6a7690;
    font-size: 15px;
}

.photos {
    flex-direction: row;
    gap: 12px;
    margin: 10px 0;
}

.photo {
    width: 117px;
    height: 96px;
    border-radius: 12px;
}

.boats {
    background: url("mymod:textures/gui/boats.svg") center / cover;
}

.bun {
    background: url("mymod:textures/gui/bun.svg") center / cover;
}

.window {
    background: url("mymod:textures/gui/window.svg") center / cover;
}

.line {
    height: 1px;
    margin: 8px 0;
    background: #e1e5ee;
}

@keyframes pull {
    from {
        translate: 0 320px;
    }
}

@keyframes dim {
    from {
        background-color: #10182800;
    }
    to {
        background-color: #10182899;
    }
}

@keyframes flip {
    to {
        rotate: 225deg;
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/TownPage.java</code></summary>

```java
package com.example.mymod;

import com.crystalgraphics.easing.CgSpringEasing;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.DrivenTimeline;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** A map with a drawer at the bottom, about a bakery. */
public final class TownPage extends UIElement {

    /** The top of the drawer, which people take hold of. */
    private final Button grip = new Button("Harbour Bakery");
    /** How far the drawer is open, from 0 to 1. */
    private final DrivenTimeline open = new DrivenTimeline(this);

    public TownPage() {
        addClass("page");
        grip.addClass("grip");
        append(box("map"), box("shade"), box("drawer", grip, box("arrow"),
                text("small", "4.6 stars, open until 22:00"),
                box("photos", box("photo boats"), box("photo bun"), box("photo window")),
                text("words", "Cinnamon buns, and a view of the boats. In winter, there's soup."),
                box("line"),
                text("small", "Harbour Road 4"), text("small", "Two minutes from the ferry")));

        DrivenTimeline.publish(this, "--drawer", open);
        open.followDrag(grip, AnimationTimeline.Axis.Y, -320);
        grip.onPressed.connect(() ->
                open.animateTo(open.at() < 0.5f ? 1 : 0, CgSpringEasing.physics(1, 170, 26, 0)));
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }

    /** An element with these classes, with a space between them. */
    private static UIElement box(String names, UIElement... inside) {
        UIElement box = new UIElement();
        for (String name : names.split(" ")) {
            box.addClass(name);
        }
        box.append(inside);
        return box;
    }
}
```

</details>

---

## You can now

- turn any `@keyframes` into something people can hold
- let it follow a hand, and spring on when it's let go
- move as many things as you like from one number
- tune a spring

---

## Next

Everything you've moved so far was CSS: a place, a colour, a turn. But what about something that CSS has never heard of, such as the line in a chart? In [Lesson 14: Animated values: move what CSS can't reach](14-animated-values.md), you'll let Java
draw it, and still have it glide.

**Use it today:** in [the lists guide](../guides/05-lists.md), you swipe rows away and carry them to another place.
