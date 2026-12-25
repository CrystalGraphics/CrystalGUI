---
title: "Loading: a logo, a running bar, a shimmer, real progress and a tick"
description: Make five things to look at while people wait, choose the right one by what your app knows, and use them in an app that sends files.
sidebar_position: 2
kind: task
---

# Loading: a logo, a running bar, a shimmer, real progress and a tick

<!-- remake: python tools/studio/studio.py take css/animations/guides/02-loading -->

Your app is busy, and nothing on the screen moves. After two seconds, people think that it's broken. You'll make five things that say *I'm on it*, for an app that sends files to a friend:

<p><img src="../../../../images/css/animations/guides/02-loading/opening.webp" alt="A clip of an app called Send files. Four coloured squares turn over one after another. Then it says Finding Priya, with a blue bar that runs along and grey shapes with a light that crosses them. The shapes become three files. The pointer presses Send 3 files, which shrinks to a circle with a turning ring, while a striped bar fills. At the end the circle turns green, with a tick" width="440"></p>

**Which one do you need? That depends on what your app knows.** At first, it knows nothing. Then it knows that something's coming, then what it'll look like, and in the end how much is left. Each time there's a better way to show it:

<p><img src="../../../../images/css/animations/guides/02-loading/kinds.webp" alt="A clip of four rows. Nothing yet: a logo of four squares that turn over. It's coming: a short bar that runs along a line. What it'll look like: grey shapes with a light that crosses them. How much is left: a striped bar that fills up" width="700"></p>

| | What | When you know | Don't use it for |
|---|---|---|---|
| 1 | [A logo that folds](#a-logo-that-folds) | nothing yet: the app's only opening | anything after that |
| 2 | [A running bar](#a-running-bar) | that it's coming, but not when | more than about ten seconds |
| 3 | [A shimmer](#a-shimmer) | what it will look like | less than one second. It only flashes |
| 4 | [Real progress](#real-progress) | how much is done | a number you've made up |
| 5 | [A spinner, then a tick](#a-spinner-then-a-tick) | which button started it | something nobody pressed |

---

## What you need

- **[Lesson 1: Transitions](../core/01-transitions.md), [Lesson 2: Transforms](../core/02-transforms.md) and [Lesson 5: Keyframes](../core/05-keyframes.md).**
- **A fresh copy of [this guide's mod](../../../../examples/css/animations/guides/02-loading/),** open in the game. Copy the whole folder to a new place, start the game from there, and open *Send files* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/send.css`, open in your editor.** Everything on this page goes at its end.

**You won't write any Java.** It's all there, in `SendPage.java`, and it tells one small story again and again: *opening, looking, ready, sending, done*. It says so with a class on the page. So `.looking .track` is *the bar, while we're looking for Priya*. To see a part again, close the window and open it.

---

## A logo that folds

While the app opens, there's nothing to say yet. So let it say its name. This one's logo is four squares, and each of them turns over like a tile. Start with all of them at once:

```css
.fold {
    animation: fold 1.6s ease-in-out infinite;
}

@keyframes fold {
    50%, 100% {
        rotate: y 180deg;
    }
}
```

- **`rotate: y 180deg`** turns it half way round an upright line, like a door.
- **`50%, 100%`** are two stops with the same look. So it turns in the first half, and in the second half it rests. A logo that never rests is tiring.

**You should see:** open the app, and four squares turn over, rest, and turn over.

They get thinner and wider again, but it doesn't look like *turning*. What's missing is depth: the side that comes towards you should look bigger. Say how close your eye is, on the element **around** them:

```css
.logo {
    perspective: 300px;
}
```

Now let them take turns. **`sibling-index()`** is a square's place among the four: `1`, `2`, `3` or `4`.

```css
.fold {
    animation: fold 1.6s ease-in-out infinite;
    animation-delay: calc((sibling-index() - 1) * 0.15s);
}
```

Take one off, so that the first waits `0` times, the second once, and so on.

<p><img src="../../../../images/css/animations/guides/02-loading/fold.webp" alt="Five moments of the logo. All four squares are flat. Then the blue one is turning. Then the yellow one has started as well. Then the green and the red one are turning. Then all four are flat again" width="880"></p>

**You should see:** a wave that goes through the logo, and then a rest.

**If you don't:** if nothing turns, look for the `y` in `rotate: y 180deg`. Without it, a square turns like a wheel, and half a turn of a square looks just like it did.

> **Change it:** let them fold downwards, like a shop's blind. Which letter is a line that lies flat? It's `x`.

---

## A running bar

We're looking for Priya, and nobody knows how long that takes. So don't pretend. Something short runs along the line and never arrives:

```css
.runner {
    width: 100%;
    height: 100%;
    border-radius: 3px;
    background: #2f5bea;
    transform-origin: left center;
    animation: run 1.5s ease-in-out infinite;
}

@keyframes run {
    from {
        translate: -30% 0;
        scale: 0.3 1;
    }

    to {
        translate: 100% 0;
        scale: 0.3 1;
    }
}
```

- The runner is as long as the line. **`scale: 0.3 1`** is its width, then its height: about a third as long, and just as high. `transform-origin: left center` keeps its left end in place while it does.
- **`translate: -30% 0`** starts it just off the left end, and **`100%`** ends it just off the right one. The line cuts off what sticks out. That's how a loop hides its seam.

**You should see:** a blue piece that runs along the line, again and again.

It looks like a train that passes. Give it some life: let it stretch on the way, and catch itself at the end.

```css
@keyframes run {
    from {
        translate: -30% 0;
        scale: 0.3 1;
    }

    50% {
        translate: 20% 0;
        scale: 0.6 1;
    }

    to {
        translate: 100% 0;
        scale: 0.3 1;
    }
}
```

<p><img src="../../../../images/css/animations/guides/02-loading/run.webp" alt="Five moments of the running bar, one under the other. A short piece comes in at the left. It's longer. In the middle it's longest. It's further to the right and shorter. It's leaving at the right" width="700"></p>

**You should see:** it reaches forward, and pulls its tail in behind it.

**If you don't:** if it runs out over the edge of the window, the line has lost its `overflow: hidden`.

> **Change it:** make it run *back* as well, without a third stop. There's one word for *there and back*, and it goes at the end of the `animation`. It's `alternate`. Which one feels more as if something is happening?

---

## A shimmer

The app knows by now that there will be three files, each with a picture and two lines. So it shows their shapes in grey, and nothing jumps when they come. But grey shapes that stand still look like a broken page.

A light goes over them. It's an element of its own, on top of all three:

```css
.ghosts {
    overflow: hidden;
}

.light {
    position: absolute;
    left: 0;
    top: 0;
    width: 50%;
    height: 100%;
    background: linear-gradient(100deg, #f4f2ed00 20%, #f4f2ed 50%, #f4f2ed00 80%);
}
```

The gradient goes from nothing, to light, to nothing. **The light is exactly the colour of the page.** So on the page you can't see it, and on a grey shape it looks as if the shape shines.

**You should see:** the left half of the grey shapes has a pale stripe in it.

Then send it across. It starts one whole width of itself to the left. It's half as wide as the shapes, so it has to go two widths to be past them:

```css
.light {
    animation: cross 1.4s linear infinite;
}

@keyframes cross {
    from {
        translate: -100% 0;
    }

    to {
        translate: 200% 0;
    }
}
```

**Why not give each shape a light of its own?** You can see why here:

<p><img src="../../../../images/css/animations/guides/02-loading/shimmer.webp" alt="A clip of grey shapes, twice. On the left, each shape has its own light: they all flash at different moments, and it looks restless. On the right, one light goes across all of them together" width="760"></p>

On the left, there are nine lights, and they flicker like a bad lamp. On the right, there's one, and it's as calm as a car's headlights going over a wall.

**You should see:** one soft light that crosses all nine shapes, and then the files, in exactly the same places.

**If you don't:** if a bright square moves over the page itself, the light's colour isn't quite the page's. They have to be the same.

> **Change it:** use it on a dark page. The background's `#1b1d22` and the shapes are `#2b2e35`. Which colour is the light? Not the page's, this time: a dark light would be a shadow. Make it a bit brighter than the shapes, such as `#3a3e47`, and put `opacity: 0.6` on it.

---

## Real progress

Now the files are on their way, and we know how much has gone. The Java says so with one number, from `0` to `1`:

```java
progress.setVariable("--sent", "" + part);
```

There's a full bar already. Cut off the part that isn't done yet, from the right:

```css
.sent {
    clip-path: inset(0 calc(100% - var(--sent, 0) * 100%) 0 0 round 6px);
}
```

**`inset(…)`** cuts something off each side: the top, the right, the bottom, then the left. Only the right one isn't `0`.

Read its sum with a number in it. At `0.4`, it's `100% - 40%`, so `60%` is cut off, and you see `40%`. **`round 6px`** makes the cut end round.

**You should see:** press *Send 3 files*, and the bar fills up. But it goes in jumps, because the network only tells us twice a second.

So let it glide from each number to the next:

```css
.sent {
    clip-path: inset(0 calc(100% - var(--sent, 0) * 100%) 0 0 round 6px);
    transition: clip-path 0.5s linear;
}
```

**`0.5s` is how long it takes until the next number comes.** So it arrives just as it's told to go on, and it never stands still.

Last, stripes. They lie in the bar already, waiting for a colour and a push:

```css
.stripes {
    width: 120%;
    height: 100%;
    background: repeating-linear-gradient(115deg, #ffffff00 0 10px, #ffffff40 10px 20px);
    animation: back 0.8s linear infinite;
}

@keyframes back {
    to {
        translate: -22.07px 0;
    }
}
```

- The pattern is `10px` of nothing, then `10px` of pale white, and it's slanted.
- **`-22.07px` is one stripe further.** Straight stripes would come again after `20px`. These lie at a slant, so along the bar they're a little further apart. After exactly one, it looks the same as at the start, and nobody sees the loop. **Do you want other stripes?** Upright ones, with `90deg`, need no odd number: `20px` of pattern moves by `20px`.

<p><img src="../../../../images/css/animations/guides/02-loading/glide.webp" alt="A clip of three bars that are given the same numbers. The first fills in jumps. The second glides, with stripes that run to the right. The third glides, with stripes that run to the left" width="760"></p>

All three bars get the same numbers at the same moments. **Which one's fastest?** Many people say the last one. Stripes that run *against* the bar make it look as if it's rushing past them. It isn't faster at all, and that's the nicest trick on this page.

**You should see:** a bar that fills smoothly, with stripes that run the other way.

**If you don't:** if the stripes jump once in a while, the `22.07px` isn't quite one stripe.

> **Change it:** let the bar turn green when it's full. While everything's sent, the page has the class `done`. So it's `.done .sent`, and a `background`.

---

## A spinner, then a tick

Somebody pressed *Send 3 files*. So the answer belongs right there, where they're looking. The button gets out of its own way first:

```css
.send button {
    transition: width 0.3s ease-in-out, background 0.3s;
}

.send button::part(label) {
    transition: opacity 0.1s;
}

.sending .send button, .done .send button {
    width: 48px;
}

.sending .send button::part(label), .done .send button::part(label) {
    opacity: 0;
}
```

The words are gone in `0.1s`, before the button gets too narrow for them. It's `48px` high, so at `48px` wide it's a circle. **`::part(label)`** is the button's own text.

**You should see:** press it, and it shrinks to a blue dot.

Then the ring. Three things lie on the same spot already: the button, a ring and a tick. The ring is a small drawing, and it's the second of the three, so it's `svg:nth-child(2)`. It waits until the button's small, fades in, and turns for as long as it takes:

```css
.sending .send svg:nth-child(2) {
    opacity: 1;
    transition: opacity 0.2s 0.25s;
    animation: turn 0.8s linear infinite;
}

@keyframes turn {
    to {
        rotate: 360deg;
    }
}
```

**`0.2s 0.25s`** is *take 0.2 seconds, but wait 0.25 seconds first*.

And at the end, the third one: a tick. It's drawn as with a pen. In the drawing, the line has a dash that's as long as the whole line. Push the dash away by its own length, and there's nothing to see. Pull it back, and the line is drawn:

```css
.stroke {
    stroke-dashoffset: 1;
}

.done .send button {
    background: #1f9d61;
}

.done .send svg:nth-child(3) {
    opacity: 1;
}

.done .stroke {
    stroke-dashoffset: 0;
    transition: stroke-dashoffset 0.35s ease-out 0.1s;
}
```

<p><img src="../../../../images/css/animations/guides/02-loading/button.webp" alt="A clip of the button alone. It says Send 3 files. It's pressed, the words go, and it shrinks to a blue circle. A white ring turns in it. The circle turns green, and a white tick is drawn" width="560"></p>

**You should see:** the ring stops, the circle turns green, and a tick is drawn in it.

**If you don't:** if the tick is there from the start, look at `.stroke`. It has a dot, and its offset is `1`. [Lesson 10: Dashes](../../../svg/core/10-dashes.md) in the SVG lessons has more about this trick.

> **Change it:** what if it *doesn't* work? Try red, `#d8503f`, in place of the green. Now you have a red circle with a tick, and that's a lie. The colour isn't enough: it needs another drawing, such as a cross.

---

## Use them in your own app

Your Java only has to say which part of the story you're in, and it says so with a class. Put one on when the waiting starts, and take it off when the answer's there:

```java
addClass("looking");                  // the bar and the shimmer
friends.find("Priya", friend -> {     // your own code, which answers later
    removeClass("looking");
    addClass("ready");                // the files
});
```

- **Wait before you show anything.** If it takes less than half a second, show nothing at all. A loader that flashes up makes a fast app feel slow. One `animation-delay: 0.5s` on the loader does it.
- **Take turns.** In this app, the running bar, the shimmer and the ring are never there at the same time for the same thing. One wait, one loader.
- **Say what's happening in words, too.** *Finding Priya* is better than any animation, and somebody who can't see the movement can still read it.
- **Never invent progress.** A bar that hurries to 90 percent and stays there teaches people not to believe you. If you don't know, use the running bar.
- **They cost almost nothing.** All of them only move, turn, fade or cut what's drawn already, and nothing on the page has to be laid out again.

All of it is in the [finished mod](../../../../examples/css/animations/guides/02-loading-finished/).

---

## More loaders like these

<p><img src="../../../../images/css/animations/guides/02-loading/more.webp" alt="A clip of six more loaders. A cup that fills with coffee and empties. A map of nine squares that arrive one after another. A paper plane that flies in a circle. A page that's pushed out of a printer. An hourglass that turns over and rests. A clock whose hand goes round" width="880"></p>

<details>
<summary>The code of these six</summary>

Each one is its elements, written as this guide's Java makes them, and then its rules.

**cup**. The coffee is a full cup, cut off from the top.

```java
box("cup", box("coffee"))
```

```css
.cup {
    width: 50px;
    height: 46px;
    border: 3px solid #22211f;
    border-top: 0;
    border-radius: 0 0 14px 14px;
    overflow: hidden;
}

.coffee {
    width: 100%;
    height: 100%;
    background: #8a5a38;
    animation: pour 2.4s ease-in-out infinite;
}

@keyframes pour {
    from {
        clip-path: inset(100% 0 0 0);
    }

    70%, 100% {
        clip-path: inset(15% 0 0 0);
    }
}
```

**map**. Nine squares, and each waits a bit longer than the one before it.

```java
box("map", box("square"), box("square"), box("square"), box("square"), box("square"),
        box("square"), box("square"), box("square"), box("square"))
```

```css
.map {
    width: 60px;
    height: 60px;
    flex-direction: row;
    flex-wrap: wrap;
    gap: 3px;
}

.square {
    width: 18px;
    height: 18px;
    background: #1f9d61;
    animation: arrive 2s ease-out infinite both;
    animation-delay: calc(sibling-index() * 0.08s);
}

@keyframes arrive {
    from {
        opacity: 0;
        scale: 0.4;
    }

    20%, 80% {
        opacity: 1;
        scale: 1;
    }

    to {
        opacity: 0;
    }
}
```

**plane**. It follows a circle, and turns its nose the way it's going. [Motion paths](../../reference/motion/motion-paths.md) has all of this.

```java
box("sky", box("plane"))
```

```css
.sky {
    width: 70px;
    height: 70px;
}

.plane {
    width: 20px;
    height: 16px;
    background: #2f5bea;
    clip-path: polygon(0 0, 100% 50%, 0 100%, 25% 50%);
    offset-path: circle(26px at 35px 35px);
    animation: fly 1.8s linear infinite;
}

@keyframes fly {
    to {
        offset-distance: 100%;
    }
}
```

**printer**. The page is behind a window that hides what hasn't come out yet. It moves in five pushes.

```java
box("printer", box("slot"), box("tray", box("sheet")))
```

```css
.printer {
    align-items: center;
}

.slot {
    width: 66px;
    height: 12px;
    border-radius: 3px;
    background: #22211f;
}

.tray {
    width: 44px;
    height: 50px;
    overflow: hidden;
}

.sheet {
    width: 44px;
    height: 48px;
    background: repeating-linear-gradient(#ffffff 0 7px, #c9c4b8 7px 9px);
    animation: print 2s steps(5) infinite;
}

@keyframes print {
    from {
        translate: 0 -100%;
    }
}
```

**hourglass**. Two triangles with their points together, and long rests.

```java
box("hourglass")
```

```css
.hourglass {
    width: 36px;
    height: 52px;
    background: #d08a2a;
    clip-path: polygon(0 0, 100% 0, 50% 50%, 100% 100%, 0 100%, 50% 50%);
    animation: over 1.8s ease-in-out infinite;
}

@keyframes over {
    40%, 100% {
        rotate: 180deg;
    }
}
```

**clock**. The hand turns round its lower end.

```java
box("clock", box("hand"))
```

```css
.clock {
    width: 54px;
    height: 54px;
    border: 3px solid #22211f;
    border-radius: 50%;
}

.hand {
    position: absolute;
    left: 22px;
    top: 6px;
    width: 4px;
    height: 20px;
    border-radius: 2px;
    background: #d8503f;
    transform-origin: center bottom;
    animation: tell 1.6s linear infinite;
}

@keyframes tell {
    to {
        rotate: 360deg;
    }
}
```

</details>

---

## If it looks wrong

| What you see | Why |
|---|---|
| **it starts again with a jump** | the last look isn't the first one. End where you began, or somewhere nobody can see |
| **it stops for a moment on each round** | it's `ease`, which is what you get if you don't say. Something that turns or runs for ever needs `linear` |
| **the page jumps when the real thing arrives** | the grey shapes aren't as big as what comes after them |
| **the bar runs backwards at the end** | your app has set the number back to `0`. Hide the bar first |
| **the spinner never stops** | it says that something went wrong, and your app doesn't know. Give every wait an end, and say what happened |

---

## Next

[Guide 3: Messages](03-messages.md) is for when the waiting's over, and you have something to say: from a dot that nobody has to look at, to a question that stops everything.
