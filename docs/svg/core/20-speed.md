---
title: "Speed: decide how a movement feels"
description: Drop a trophy on a shelf so that it feels heavy, with a bounce, a shake and a flash, by changing when each part happens.
sidebar_position: 21
kind: lesson
---

# Speed: decide how a movement feels

<!-- remake: python tools/studio/studio.py take svg/core/20-speed -->

You can make anything move now. But look at these two trophies. They fall from the same height, onto the same shelf, in the same time:

<p><img src="../../../images/svg/core/20-speed/finished.webp" alt="A clip of two trophies that drop onto two shelves. The left one comes down at one speed and stops, like a lift. The right one falls faster and faster, hits the shelf with a flash, makes it shake, bounces once and stands still, and then the words first place appear" width="760"></p>

The left one looks like a lift. The right one looks *heavy*. You can nearly hear it. **There's no weight in a drawing.** What you feel is only the *timing*, and that's what this lesson is about.

**Get ready to:**

- give each part of a movement its own share of the time
- have something speed up as it falls, and slow down as it rises
- let the things around it notice

---

## Where you'd use it

<p><img src="../../../images/svg/core/20-speed/uses.webp" alt="A clip of six small drawings that move: a message that pops in and settles, a heart that beats twice and rests, a login box that shakes its head at a wrong password, a door that swings shut, a price that rolls up to its new number, and a switch that slides over" width="866"></p>

---

## A movement is a graph

Draw a line that says *where* the trophy is at each moment. Time goes to the right, and height goes up. Then you can see how it moves without running it:

<p><img src="../../../images/svg/core/20-speed/graphs.webp" alt="A clip of two graphs, each with a trophy beside it. In the first, a straight line goes down from the top left to the bottom right, and the trophy comes down at one speed. In the second, the line starts flat and gets steeper until it hits the bottom at the middle, then makes a small hill and ends. A red dot runs along each line while its trophy does what the line says" width="866"></p>

- **A steep line is fast, and a flat one is slow.** Where it's level, nothing moves.
- **The straight one** has the same slope all the way. Nothing real moves like that.
- **The other one** starts flat, because a thing that you let go of is slow at first. It's steepest just before the hit.

To change how a movement feels, you change its graph. There are two ways to do that: *when* it's somewhere, and *how the line bends* on the way.

---

## What you need

- **[Lesson 19, Movement: turn, grow and follow a path](19-movement.md) first.** This lesson uses `animateTransform`, and doesn't explain it again.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/20-speed/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-award`, start the game from there, and open *Award* from the launcher.
- **One of its files open in your editor:** `src/main/resources/assets/wolfquest/textures/gui/award.svg`, the drawing.

### What's in the mod

A shelf, a trophy, and two words. They're all standing still:

<p><img src="../../../images/svg/core/20-speed/start.webp" alt="The Award window. A gold trophy with a star stands on a wooden shelf, over the words first place. Under it is a button that says again" width="480"></p>

The trophy is a group with the `id` `cup`, and the shelf is one called `shelf`.

There's a button too, *Again*. You'll be using it all the time. It puts the drawing's clock back to the start, with one line of Java: `award.setCurrentTime(0)`.

---

## Let it fall

### 1. Drop it

Put this in the trophy's group, before its `</g>`:

```xml
    <animateTransform attributeName="transform" type="translate" values="0 -230;0 0" dur="1s" fill="freeze"/>
```

Each value is *how far across*, then *how far down*. So `0 -230` is 230 *above* its place, where nobody can see it, and `0 0` is where it's drawn. It does that once, and stays.

**You should see:** the trophy comes down, and stops.

<p><img src="../../../images/svg/core/20-speed/step-1.webp" alt="A clip of the trophy coming down at one speed and stopping on the shelf" width="400"></p>

**If you don't:** if it goes away again afterwards, the `fill="freeze"` is missing.

It's the lift. Nothing's wrong with it, but nobody would clap.

---

### 2. Let it bounce

Something heavy doesn't just stop. It jumps up a little and lands again. So it needs two more places to be: 30 above the shelf, and on the shelf again:

```xml
    <animateTransform attributeName="transform" type="translate" values="0 -230;0 0;0 -30;0 0" dur="1s" fill="freeze"/>
```

**You should see:** a bounce, but a very strange one.

<p><img src="../../../images/svg/core/20-speed/step-2.webp" alt="A clip of the trophy. It comes down fast, then floats up a little way and down again, slowly" width="400"></p>

**If you don't:** if it doesn't bounce, count the `values`. There are four, with three `;` between them.

It races down, and then it *floats*. That's because **each part gets the same share of the time**. There are three parts, so each one takes a third of a second. But the first one is 230 long, and the others are only 30.

---

### 3. Give each part its own time

**`keyTimes`** says *when* it's at each place. `0` is the start, and `1` is the end:

```xml
    <animateTransform attributeName="transform" type="translate" values="0 -230;0 0;0 -30;0 0"
        keyTimes="0;0.5;0.75;1"
        dur="1s" fill="freeze"/>
```

Put them side by side, and read down:

| Where it is | `0 -230` | `0 0` | `0 -30` | `0 0` |
|---|---|---|---|---|
| **When** | `0` | `0.5` | `0.75` | `1` |
| | it starts | half the time has gone, and it hits | the top of its bounce | it lands |

**You should see:** a long fall and a quick bounce.

<p><img src="../../../images/svg/core/20-speed/step-3.webp" alt="A clip of the trophy. The fall takes half the time, and the bounce the other half. Its corners are still hard" width="400"></p>

**If you don't:** if nothing moves at all, there's a number missing. There have to be as many `keyTimes` as `values`, and the log says how many it found.

It's better. But in each part it still moves at one speed, so it's a machine that bounces.

---

### 4. Bend the line

Now for the weight. Falling gets *faster*, and going up gets *slower*. For that, each part's line has to bend:

```xml
    <animateTransform attributeName="transform" type="translate" values="0 -230;0 0;0 -30;0 0"
        keyTimes="0;0.5;0.75;1"
        calcMode="spline" keySplines="0.5 0 1 0.5; 0 0.5 0.5 1; 0.5 0 1 0.5"
        dur="1s" fill="freeze"/>
```

**`calcMode="spline"`** means that the lines may bend, and **`keySplines`** says how. Each part has four numbers, and there are three parts, so there are three groups with a `;` between them.

You don't have to work those numbers out. Nearly everything you'll want is one of these four:

<p><img src="../../../images/svg/core/20-speed/bends.webp" alt="Four small graphs, each with its numbers. 0.5 0 1 0.5 starts flat and ends steep: falling. 0 0.5 0.5 1 starts steep and ends flat: rising, or arriving. 0.4 0 0.6 1 is flat at both ends: a door. 0 0 1 1 is a straight line: a lift" width="866"></p>

In these small graphs, up means *further along*, and not higher. So ours go: *fall*, *rise*, *fall*.

**You should see:** a trophy with weight.

<p><img src="../../../images/svg/core/20-speed/step-4.webp" alt="A clip of the trophy. It falls faster and faster, hits the shelf, bounces and settles" width="400"></p>

**If you don't:** if it doesn't move, count the groups. They're always one fewer than the `values`, because they're the parts *between* them.

The four numbers are the same ones that `cubic-bezier(…)` takes in your CSS. [transition-timing-function](../../css/reference/motion/transitions.md#transition-timing-function) shows how to make one of your own.

**This is a good place to stop for today.**

---

## Let the others notice

### 5. Shake the shelf

If something heavy lands on a shelf, the shelf moves. It has to start *at the hit*. When's that?

The whole drop takes `1s`, and it hits at `0.5` of it. So that's after half a second. Put this in the shelf's group:

```xml
    <animateTransform attributeName="transform" type="translate" values="0 0;0 6;0 -4;0 2;0 0" begin="0.5s" dur="0.3s"/>
```

It goes down 6, up 4, down 2, and it's still. Each swing is smaller than the last.

**You should see:** the shelf gives way for a moment as the trophy hits it.

<p><img src="../../../images/svg/core/20-speed/step-5.webp" alt="A clip of the trophy landing. The shelf jumps down and up as it's hit, then lies still" width="400"></p>

**If you don't:** if it shakes too early or too late, look at `begin`.

That's a surprisingly big difference for one line. **Weight shows best in what's around it.**

---

### 6. Flash first, then talk

Two more things belong to the hit. First, a flash: four short lines that are there for a moment. Put them *between* the shelf and the trophy:

```xml
  <path d="M88 184 L62 172 M92 172 L74 150 M152 184 L178 172 M148 172 L166 150" stroke="#fff3c4" stroke-width="5" stroke-linecap="round" opacity="0">
    <animate attributeName="opacity" values="1;0" begin="0.5s" dur="0.4s"/>
  </path>
```

They're invisible, with `opacity="0"`, until the hit. Then they're there at once, and fade.

And the words? If they were there all along, they'd give it away. Let them come in when everything's settled:

```xml
  <text x="120" y="232" font-size="20" font-weight="bold" fill="#ffe9b8" text-anchor="middle" opacity="0">First place
    <animate attributeName="opacity" values="0;1" begin="1s" dur="0.3s" fill="freeze"/>
  </text>
```

**You should see:** a hit, a flash, a shake, a bounce, and *then* the words.

<p><img src="../../../images/svg/core/20-speed/step-6.webp" alt="A clip of the finished award. The trophy hits with a flash and a shake, bounces, and then the words first place fade in" width="400"></p>

**If you don't:** if the flash stays, it has a `fill="freeze"` that it shouldn't have.

The order matters more than any of the numbers. If everything happens at once, people don't know where to look. **First the hit, then the news.**

Press *Again* a few times. You've earned it.

---

## The same drop, four ways

Same height, same shelf, and only the numbers differ:

<p><img src="../../../images/svg/core/20-speed/ways.webp" alt="A clip of four things that fall onto shelves: a lift comes down at one speed, a cannonball falls hard and stops dead, a rubber ball bounces three times, each lower than the last, and a feather drifts from side to side and lands softly" width="866"></p>

| | What's different |
|---|---|
| **a lift** | nothing bends |
| **a cannonball** | one part, `0.5 0 1 0.5`, and it's over quickly. It doesn't bounce, so the shelf has to do all the work |
| **a rubber ball** | three bounces. Each is about half as high as the last, and takes less time |
| **a feather** | it goes left and right on the way, takes four times as long, and every part is slow at both ends |

When a movement in your app feels wrong, say which of these it should be. Then you know what to change.

[Choose the speed in between](../reference/animation.md#choose-the-speed-in-between) has the other two kinds of `calcMode`: one that jumps from place to place, and one that keeps an even speed over uneven steps.

---

## Try it yourself

**Make the trophy lighter.** It should be made of plastic: it bounces higher, and one more time.

You need two more `values`. How many more `keyTimes`, and how many more groups?

<details>
<summary>Show the answer</summary>

Two more `keyTimes`, and two more groups. Something like this:

```xml
    <animateTransform attributeName="transform" type="translate" values="0 -230;0 0;0 -70;0 0;0 -20;0 0"
        keyTimes="0;0.35;0.55;0.75;0.88;1"
        calcMode="spline" keySplines="0.5 0 1 0.5; 0 0.5 0.5 1; 0.5 0 1 0.5; 0 0.5 0.5 1; 0.5 0 1 0.5"
        dur="1.4s" fill="freeze"/>
```

<p><img src="../../../images/svg/core/20-speed/answer.webp" alt="A clip of the trophy bouncing twice, the first time quite high and the second time only a little" width="400"></p>

It hits at `0.35` of `1.4s` now, which is `0.49s`. So the shelf's `begin` is still right. That was luck: if you change the drop, look at what hangs on it.

</details>

---

## The finished files

This is the only file you changed. You can also open everything in
[the finished mod](../../../examples/svg/core/20-speed-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/award.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 240">
  <defs>
    <linearGradient id="gold" x1="0" y1="0" x2="1" y2="0">
      <stop offset="0" stop-color="#ffe59a"/>
      <stop offset="1" stop-color="#d79a2b"/>
    </linearGradient>
  </defs>

  <!-- the shelf -->
  <g id="shelf">
    <path d="M52 202 V214 M188 202 V214" stroke="#5a3c29" stroke-width="8"/>
    <rect x="26" y="190" width="188" height="13" rx="3" fill="#8a5d3c"/>
    <animateTransform attributeName="transform" type="translate" values="0 0;0 6;0 -4;0 2;0 0" begin="0.5s" dur="0.3s"/>
  </g>

  <!-- the flash -->
  <path d="M88 184 L62 172 M92 172 L74 150 M152 184 L178 172 M148 172 L166 150" stroke="#fff3c4" stroke-width="5" stroke-linecap="round" opacity="0">
    <animate attributeName="opacity" values="1;0" begin="0.5s" dur="0.4s"/>
  </path>

  <!-- the cup -->
  <g id="cup">
    <path d="M90 104 C64 100 68 134 96 134 M150 104 C176 100 172 134 144 134" fill="none" stroke="#d79a2b" stroke-width="7"/>
    <path d="M86 94 H154 C154 130 144 150 120 150 C96 150 86 130 86 94 Z" fill="url(#gold)"/>
    <path d="M113 148 H127 L130 170 H110 Z" fill="#d79a2b"/>
    <rect x="98" y="168" width="44" height="22" rx="3" fill="#4b3325"/>
    <path d="M120 102 L124.5 114 L137 114.5 L127 122.5 L130.5 135 L120 128 L109.5 135 L113 122.5 L103 114.5 L115.5 114 Z" fill="#fff6d8"/>
    <animateTransform attributeName="transform" type="translate" values="0 -230;0 0;0 -30;0 0"
        keyTimes="0;0.5;0.75;1"
        calcMode="spline" keySplines="0.5 0 1 0.5; 0 0.5 0.5 1; 0.5 0 1 0.5"
        dur="1s" fill="freeze"/>
  </g>

  <!-- the words -->
  <text x="120" y="232" font-size="20" font-weight="bold" fill="#ffe9b8" text-anchor="middle" opacity="0">First place
    <animate attributeName="opacity" values="0;1" begin="1s" dur="0.3s" fill="freeze"/>
  </text>
</svg>
```

</details>

The stylesheet is just as you got it:

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/award.css</code></summary>

```css
/* For the best pie in the harbour */

.page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 12px;
    background: radial-gradient(#57304a, #1c0f1f);
}

.award {
    width: 340px;
    height: 340px;
}
```

</details>

---

## You can now

- read a movement off a graph
- decide when each part of it happens
- make something fall, rise or arrive
- say why a movement feels wrong, and change that part

---

## Next

You worked out by hand that the hit comes after half a second, and that it's all over after one. Then you wrote both into the drawing. Change the drop, and everything that hangs on it is wrong. [Lesson 21, Timing: make one animation wait for another](21-timing.md) has them listen to each other.
