---
title: "Groups and sequences: play a whole scene as one"
description: Bring in the end of a race piece by piece, with movements that wait for each other, and let one press skip it all.
sidebar_position: 12
kind: lesson
---

# Groups and sequences: play a whole scene as one

<!-- remake: python tools/studio/studio.py take css/animations/core/12-groups-and-sequences -->

You cross the line. Second place! *Bam.* Then your numbers run up, side by side. And while they're still running, a stamp comes down: **new record**.

It's five movements, and each has its moment. Play them all at once, and nobody sees any of them:

<p><img src="../../../../images/css/animations/core/12-groups-and-sequences/opening.webp" alt="A clip of the end of a night race, over a road with a red car. 2nd of 8 lands large on the left. Three numbers count up side by side: 214 kilometres an hour, 38 seconds of drifting and 460 points. A yellow stamp, new record, comes down on the right. Then the scene starts again, and a press takes it straight to its end" width="640"></p>

**Get ready to:**

- play movements one after another, without counting any milliseconds
- play some of them side by side
- skip the whole scene with one press
- pack it all away again, backwards

---

## Where you'd use it

<p><img src="../../../../images/css/animations/core/12-groups-and-sequences/uses.webp" alt="A clip of six small UIs that arrive piece by piece: a finished lesson with a tick, a number and a button, a paid order with its receipt, the first page of an app, a player introduced before a match, a right answer in a quiz, and a fitness goal that's been met" width="866"></p>

---

## In a row, or side by side

You could give every movement a delay, and count: the title takes `500`, so the numbers start at `500`, and the stamp at `1400`. Then somebody wants a slower title. Now every number after it is wrong.

Instead, tell them how they belong together. There are only two ways:

<p><img src="../../../../images/css/animations/core/12-groups-and-sequences/bars.webp" alt="Two charts of the scene as bars in time. In the first, the title's bar is followed by a frame marked GroupEffect: side by side, with three number bars that start a moment apart, and then by the stamp's bar. A larger frame round them all is marked SequenceEffect: one after another. In the second chart, the title's bar is twice as long, and everything after it has moved along" width="866"></p>

- **A sequence** plays them **one after another**. Each waits until the last is over.
- **A group** plays them **side by side**.

You can put one inside the other. Our scene is a sequence of three, and the one in the middle is a group.

---

## What you need

- **[Lesson 11: Make animations in Java: animate(), for when only Java knows where](11-make-animations.md), read,** with its keyframes and timings. [Lesson 10](10-control-animations.md)'s calls come back, too.
- **A fresh copy of [this lesson's mod](../../../../examples/css/animations/core/12-groups-and-sequences/),** open in the game. Copy the whole folder to a new place, such as
  `my-race`, start the game from there, and open *Night race* from the launcher.
- **`src/main/java/com/example/mymod/FinishPage.java`,** open in your editor. Start the game again after each step.

### What's in the mod

The end of the race, with everything already there:

<p><img src="../../../../images/css/animations/core/12-groups-and-sequences/start.webp" alt="The Night race window, with everything in its place: 2nd of 8, the three numbers 214, 38 and 460 with their labels, the stamp new record, and two buttons, Once more and Continue" width="640"></p>

**That's on purpose.** The stylesheet has the scene as it looks at the *end*. Your movements only lead up to it. If anything ever goes wrong with one, players still see their result.

The numbers count with a CSS variable, `--shown`, as in [Lesson 7](07-numbers-and-gradients.md). `.speed` has `--shown: 214`. If a movement starts it from `0`, the number runs up.

Java has a field for each part: `title`, `speed`, `drift`, `points` and `stamp`. And there are two empty methods. **`play()`** is called when the window opens, and by **Once more**. **`leave()`** is called by **Continue**.

---

## One after another

### 1. Land the title, then count

First, the way you know. Add these imports:

```java
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
```

```java
import java.util.Arrays;
```

And in `play()`, two movements. The second one waits until the first is over:

```java
    private void play() {
        title.animate(Arrays.asList(
                Keyframe.at(0).set("opacity", "0").set("scale", "3")),
                EffectTiming.of(500).easing("ease-in"));
        speed.animate(Arrays.asList(
                Keyframe.at(0).set("opacity", "0").set("--shown", "0")),
                EffectTiming.of(900).easing("ease-out").delay(500).fill(EffectTiming.Fill.BOTH));
    }
```

There's only one keyframe in each: where it starts. It ends the way the stylesheet has it.

**You should see:** the title comes down, and then the first number runs up to `214`.

Now change the title's `500` to `1200`, and leave the rest. **The number doesn't wait any more.** It runs up while the title's still falling:

<p><img src="../../../../images/css/animations/core/12-groups-and-sequences/step-1.webp" alt="Two clips of the scene side by side, as they'd play at the same time. On the left, the title lands in half a second, and then 214 counts up. On the right, the title takes over a second, and the number has nearly finished counting before it lands" width="866"></p>

**If you don't:** if you see `214` before it starts counting, the `fill` is missing.

Two movements, and one number to correct. With five, you'd do it at every change.

---

### 2. Put them in a row

So let's stop counting. For that, a movement has to be something you can put in a list, *before* it plays. That's a **`KeyframeEffect`**: an element, its keyframes and its timing, together. Give each one a method of its own:

```java
    private KeyframeEffect land() {
        return new KeyframeEffect(title, Arrays.asList(
                Keyframe.at(0).set("opacity", "0").set("scale", "3")),
                EffectTiming.of(500).easing("ease-in").fill(EffectTiming.Fill.BOTH));
    }

    private KeyframeEffect count(UIElement stat, int wait) {
        return new KeyframeEffect(stat, Arrays.asList(
                Keyframe.at(0).set("opacity", "0").set("--shown", "0")),
                EffectTiming.of(900).easing("ease-out").delay(wait).fill(EffectTiming.Fill.BOTH));
    }
```

It's what you had, only that nothing plays yet. The two of them go in a row, in a **`SequenceEffect`**:

```java
    private void play() {
        if (scene != null) {
            scene.cancel();
        }
        scene = new Animation(new SequenceEffect(
                Arrays.asList(land(), count(speed, 0)),
                EffectTiming.auto().fill(EffectTiming.Fill.BOTH)));
        scene.play();
    }
```

- **`new SequenceEffect(list, timing)`** is *these, one after another*.
- **`EffectTiming.auto()`** is *as long as they need*. **You count nothing.**
- **`new Animation(…)`** makes one animation out of it, and `play()` starts it.

It goes in a field, because you'll want to hold it later. Put this with the other fields:

```java
    /** The whole scene, once it has been played. */
    private Animation scene;
```

**`scene.cancel()`** takes the last scene off before the next one plays. The first time, there's no last scene. That's what the `if` is for. The new imports:

```java
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.SequenceEffect;
```

**You should see:** the title, and then the number. Make the title `1200` again: the number waits for it now, whatever you write there. Then put the `500` back.

<p><img src="../../../../images/css/animations/core/12-groups-and-sequences/step-2.webp" alt="Two clips of the scene side by side. On the left, the title lands in half a second. On the right, it takes over a second. In both, the number only starts to count once the title has landed" width="866"></p>

**If you don't:** if the number's there already while the title falls, look for the `fill` in `count()`. Everyone in the row shows their first keyframe until it's their turn. That's lesson 6's `both`, and each one needs its own.

---

### 3. Count three at once

Three numbers in a row would take three times as long. They belong side by side. That's a **`GroupEffect`**, and it looks like the sequence:

```java
    private GroupEffect countAll() {
        return new GroupEffect(
                Arrays.asList(count(speed, 0), count(drift, 150), count(points, 300)),
                EffectTiming.auto().fill(EffectTiming.Fill.BOTH));
    }
```

```java
import com.crystalgui.style.animation.GroupEffect;
```

In a group, everybody starts together. A `delay` counts from there. So these start a moment apart, like the rows in lesson 6.

And the group takes the number's place in the row:

```java
                Arrays.asList(land(), countAll()),
```

**You should see:** three numbers that run up side by side, each a moment after the last.

<p><img src="../../../../images/css/animations/core/12-groups-and-sequences/step-3.webp" alt="A clip of the scene. The title lands, and then the three numbers appear one a moment after another, and count up side by side" width="640"></p>

**If you don't:** if they come one after another, it says `SequenceEffect` in `countAll()`. If they're there already while the title falls, the group's `fill` is missing. It isn't enough that each number has one: until it's the group's turn, nobody in it is playing.

---

## The stamp

### 4. Come in a little early

The stamp comes down last. If it waits until the last number stands still, there's a hole, where nothing happens. It should fall into the counting. How do you start *before* the one before you is over? You wait **less than nothing**:

```java
    private KeyframeEffect press() {
        return new KeyframeEffect(stamp, Arrays.asList(
                Keyframe.at(0).set("opacity", "0").set("scale", "4")),
                EffectTiming.of(300).easing("ease-in").delay(-350).fill(EffectTiming.Fill.BOTH));
    }
```

```java
                Arrays.asList(land(), countAll(), press()),
```

In a sequence, `delay(-350)` means *start 350 milliseconds before it's your turn*.

**You should see:** the stamp hits while the points are still running.

<p><img src="../../../../images/css/animations/core/12-groups-and-sequences/step-4.webp" alt="A clip of the scene. While the last number is still counting, the yellow stamp comes down large and hits its place on the right" width="640"></p>

**If you don't:** if it comes at the very start, look at the order in the list.

---

## One handle for all of it

### 5. Let people skip it

The first time, it's lovely. The tenth time, they want to race. So a press anywhere should bring them to the end. What would you have to do, with five movements? Here, there's only one:

```java
        onMouseDown.attachListener((el, press) -> scene.finish(), false, true);
```

That goes at the end of the constructor. **`finish()`** you've seen on the ruler in lesson 10: it moves an animation to its end. This animation is the whole scene.

- **`onMouseDown`** hears a press on the page. `el` is the element that heard it, and `press` is the press itself. You don't need either of them here, but they have to be there.
- **`false, true`** say when to listen. A press on something *inside* the page is passed on from there to everything round it, and `true` hears it as it comes by. So a press on a number counts, too. `false` is the other direction, and you'll seldom want it.

**You should see:** press while it's playing, and everything's in its place at once. No number is half counted.

<p><img src="../../../../images/css/animations/core/12-groups-and-sequences/step-5.webp" alt="A clip of the scene. The title has landed and the numbers have begun to count when the pointer presses. All at once, every number is at its end, and the stamp is there" width="640"></p>

**If you don't:** the line has to be in the constructor, between its brackets, and not in `play()`.

**Every scene that people see more than once needs this.** It costs you one line.

---

### 6. Pack it away

**Continue** should take it all away. You could write five more movements. Or you could play these backwards:

```java
    private void leave() {
        if (scene.playbackRate() > 0) {
            scene.playbackRate(-2);
            scene.play();
        }
    }
```

- **`playbackRate(-2)`** is *backwards, and twice as fast*. `play()` starts from the end, because it's backwards.
- **The `if`** is for people who press twice. Once it runs backwards, its rate is below zero, and there's nothing left to pack away.

**You should see:** the stamp lifts off, the numbers run down to nothing, and the title flies back to where it came from. The road's still there, and you can drive on.

<p><img src="../../../../images/css/animations/core/12-groups-and-sequences/step-6.webp" alt="A clip of the scene. The pointer presses Continue. The stamp lifts off, the numbers count down and fade, and the title grows and fades. The dark road is left. Then Once more brings it all back" width="640"></p>

**If you don't:** if it all comes back at the end, the `fill` in `play()` is missing: the one after `EffectTiming.auto()`. When it's back at its start, the scene should go on showing it.

You never wrote how anything leaves.

---

## With a clock that isn't yours

Some scenes have a clock already, such as a cutscene, or a replay. Then it shouldn't be your `Animation` that decides when things happen, or the two drift apart. A **`SequenceTimeline`** plays your movements by another clock: when that one pauses or jumps, so do they.

<p><img src="../../../../images/css/reference/motion/sequence-hud/sequence-hud.webp" alt="A clip of a dark game screen with a sequence's time in the corner. A banner drops in at the top and two subtitles appear one after the other. At 3.5 seconds the sequence jumps back to 1 second, and the screen goes back with it" width="720"></p>

[Web Animations API](../../reference/motion/web-animations-api.md#sequencetimeline) shows how.

---

## Is it too much?

A scene like this holds people up, even if it's a pretty one. Before you add a sixth part, ask:

- **Would they miss it?** Two seconds is long, when you want to play on.
- **Can they skip it?** From the first moment, and not only at the end.
- **Does it say one thing?** Ours says: *second, and it's a record.*

---

## Try it yourself

**Let the dark shade come first, before the title.** It's what makes the writing readable, and it's there from the start.

It's a `box("shade")` in `append(…)`, and it has no field yet. It has to fade from `opacity: 0`, for `400` milliseconds, and the title shouldn't wait for all of it.

<details>
<summary>Show the answer</summary>

A field, with the others, and `append(shade, title, …)` in place of `append(box("shade"), title, …)`:

```java
    private final UIElement shade = box("shade");
```

A movement of its own:

```java
    private KeyframeEffect darken() {
        return new KeyframeEffect(shade, Arrays.asList(
                Keyframe.at(0).set("opacity", "0")),
                EffectTiming.of(400).fill(EffectTiming.Fill.BOTH));
    }
```

It goes first in the row, and the title comes a bit early:

```java
                Arrays.asList(darken(), land(), countAll(), press()),
```

```java
                EffectTiming.of(500).easing("ease-in").delay(-200).fill(EffectTiming.Fill.BOTH));
```

You put something at the very front, and nothing after it had to be changed. And did you try **Continue**? The shade leaves last.

</details>

---

## The finished files

This is the file you changed. The rest are the same as in the mod you started with. You can also open them all in [the finished
mod](../../../../examples/css/animations/core/12-groups-and-sequences-finished/).

<details>
<summary><code>src/main/java/com/example/mymod/FinishPage.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.GroupEffect;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.SequenceEffect;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

import java.util.Arrays;

/** The end of a race: a place, three numbers and a stamp. */
public final class FinishPage extends UIElement {

    private final UIElement title = box("title", text("place", "2nd"), text("of", "of 8"));
    private final UIElement speed = box("stat speed", text("label", "km/h at your fastest"));
    private final UIElement drift = box("stat drift", text("label", "seconds of drifting"));
    private final UIElement points = box("stat points", text("label", "points"));
    private final UIElement stamp = box("stamp", new UIText("NEW RECORD"));
    /** The whole scene, once it has been played. */
    private Animation scene;

    public FinishPage() {
        addClass("page");
        Button again = new Button("Once more");
        again.onPressed.connect(() -> play());
        Button leave = new Button("Continue");
        leave.addClass("leave");
        leave.onPressed.connect(() -> leave());

        append(box("shade"), title, box("stats", speed, drift, points), stamp, box("buttons", again, leave));
        onMouseDown.attachListener((el, press) -> scene.finish(), false, true);
        play();
    }

    /** Plays the whole scene from its start. */
    private void play() {
        if (scene != null) {
            scene.cancel();
        }
        scene = new Animation(new SequenceEffect(
                Arrays.asList(land(), countAll(), press()),
                EffectTiming.auto().fill(EffectTiming.Fill.BOTH)));
        scene.play();
    }

    private KeyframeEffect land() {
        return new KeyframeEffect(title, Arrays.asList(
                Keyframe.at(0).set("opacity", "0").set("scale", "3")),
                EffectTiming.of(500).easing("ease-in").fill(EffectTiming.Fill.BOTH));
    }

    private KeyframeEffect count(UIElement stat, int wait) {
        return new KeyframeEffect(stat, Arrays.asList(
                Keyframe.at(0).set("opacity", "0").set("--shown", "0")),
                EffectTiming.of(900).easing("ease-out").delay(wait).fill(EffectTiming.Fill.BOTH));
    }

    private GroupEffect countAll() {
        return new GroupEffect(
                Arrays.asList(count(speed, 0), count(drift, 150), count(points, 300)),
                EffectTiming.auto().fill(EffectTiming.Fill.BOTH));
    }

    private KeyframeEffect press() {
        return new KeyframeEffect(stamp, Arrays.asList(
                Keyframe.at(0).set("opacity", "0").set("scale", "4")),
                EffectTiming.of(300).easing("ease-in").delay(-350).fill(EffectTiming.Fill.BOTH));
    }

    /** Packs it all away again. */
    private void leave() {
        if (scene.playbackRate() > 0) {
            scene.playbackRate(-2);
            scene.play();
        }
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

The stylesheet is just as you got it:

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/race.css</code></summary>

```css
/* The end of a race, as it looks when everything has come. Java brings it in */

.page {
    width: 100%;
    height: 100%;
    background: url("mymod:textures/gui/road.svg") center / cover;
}

.page * {
    color: #ffffff;
    font-size: 16px;
}

.shade {
    position: absolute;
    left: 0;
    top: 0;
    width: 100%;
    height: 100%;
    background: linear-gradient(90deg, #120c20e0 20%, #120c2050 75%, #120c2010);
}

.title {
    position: absolute;
    left: 40px;
    top: 34px;
    flex-direction: row;
    align-items: baseline;
    gap: 14px;
    transform-origin: 90px 60px;
}

.page .place {
    font-size: 104px;
    font-weight: bold;
    font-style: italic;
}

.page .of {
    color: #ffd257;
    font-size: 30px;
    font-weight: bold;
    font-style: italic;
}

.stats {
    position: absolute;
    left: 44px;
    top: 196px;
    flex-direction: row;
    gap: 34px;
}

@property --shown {
    syntax: "<integer>";
    inherits: true;
    initial-value: 0;
}

.stat {
    width: 118px;
    padding-top: 10px;
    border-top: 3px solid #ff7a5c;
}

.stat::before {
    font-size: 48px;
    font-weight: bold;
    counter-reset: shown var(--shown);
    content: counter(shown);
}

.speed {
    --shown: 214;
}

.drift {
    --shown: 38;
}

.points {
    --shown: 460;
}

.stamp {
    position: absolute;
    right: 34px;
    top: 52px;
    padding: 8px 16px;
    border: 5px solid #ffd257;
    border-radius: 8px;
    rotate: 12deg;
}

.page .stamp text {
    color: #ffd257;
    font-size: 24px;
    font-weight: bold;
}

.buttons {
    position: absolute;
    left: 44px;
    bottom: 30px;
    flex-direction: row;
    gap: 12px;
}

.buttons button {
    height: 40px;
    padding: 0 22px;
    border: none;
    border-radius: 6px;
    background: #ffffff26;
}

.buttons .leave {
    background: #d6334f;
}
```

</details>

---

## You can now

- play movements in a row, and never count when one starts
- play some of them side by side
- let one come in early
- skip, repeat and rewind a whole scene as if it were one movement

---

## Next

Until now, a clock has decided how far along everything is, or a scrollbar. What if it's somebody's hand? In [Lesson 13: Follow a drag: let people hold the movement](13-follow-a-drag.md), you'll build a drawer that you can pull up, let go of and throw.
