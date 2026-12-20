---
title: "Animations: make elements move on their own"
description: Make a present shake, burst and reveal a legendary sword, with spinning light and flying stars.
sidebar_position: 19
kind: lesson
---

# Animations: make elements move on their own

<!-- remake: python tools/studio/studio.py take css/core/18-animations -->

A player beats your hardest boss. A present lands on their screen. They click it, and the present disappears and a sword is
there instead. It's the best sword in your game, and it turned up like an email.

Now picture it the other way. The present **shakes**, as if something inside wants to get out. They click, and it **bursts**.
The sword springs out of it, too big, then settles. Light spins behind it, and stars fly off in every direction. It's the same
sword. Nobody will forget getting it.

**The only difference is animation, and you're about to make all of it:**

<img src="../../../images/css/core/18-animations/finished.webp" alt="A clip of a purple window with a wrapped present in the middle. The present shakes. The pointer clicks it, and it swells up and vanishes. A sword springs out of where it was, with LEGENDARY in gold under it and Moonfang under that. Golden rays of light turn slowly behind it, six stars fly out, and a Claim button slides up from below" width="636">

**Get ready to:**

- draw a movement with `@keyframes`, and play it with `animation`
- play things forever, or once, and choose when they start
- make something spring out as if it were alive
- run several animations together, so they feel like one

---

## Where you'd use it

Where you want players to look without being asked. Nobody is touching any of these:

<p><img src="../../../images/css/core/18-animations/make.webp" alt="Four looping clips. A gold coin with a wolf on it turns over and over. Three dots bounce one after another while something loads. A message slides in from the side, waits, and slides out. A red exclamation mark bounces above a wizard" width="880"></p>

- **A coin to pick up:** it looks like it's turning, because it gets narrow and wide again.
- **Loading:** three dots share one animation. A negative delay starts each one at a different point in it.
- **A message:** it slides in, waits to be read, and leaves.
- **Someone with a quest:** a marker that bounces like a ball.

<details>
<summary>The CSS for these</summary>

**A coin to pick up**

```css
.coin {
    width: 120px; height: 120px;
    align-items: center; justify-content: center;
    border: 8px solid #ffe08a; border-radius: 60px; background: #d9a93f;
    animation: turn 0.6s ease-in infinite alternate;
}
.coin text { font-size: 62px; }
@keyframes turn {
from { transform: scale(1, 1); }
to { transform: scale(0.08, 1); }
}
```

**Loading**

```css
.dots { flex-direction: row; gap: 18px; }
.d {
    width: 34px; height: 34px;
    border-radius: 17px; background: #5fb4ff;
    animation: hop 1.2s ease-in-out infinite;
}
.d2 { animation-delay: -1s; }
.d3 { animation-delay: -0.8s; }
@keyframes hop {
from, 50%, to { transform: translateY(0); opacity: 0.4; }
25% { transform: translateY(-34px); opacity: 1; }
}
```

**A message**

```css
.toast {
    width: 230px;
    flex-direction: row; align-items: center; gap: 14px;
    padding: 14px;
    border: 2px solid #ffd257; border-radius: 16px; background: #1d2431;
    animation: visit 2.4s ease-in-out infinite;
}
.i { font-size: 40px; }
.n { color: #ffd257; font-weight: bold; }
@keyframes visit {
from, to { transform: translateX(280px); }
25%, 75% { transform: translateX(0); }
}
```

**Someone with a quest**

```css
.col { align-items: center; gap: 10px; }
.man { font-size: 86px; }
.mark { animation: ball 0.6s ease-out infinite alternate; }
.mark text { font-size: 46px; }
@keyframes ball {
from { transform: translateY(6px); }
to { transform: translateY(-16px); }
}
```

</details>

---

## What an animation is

Think of a flipbook. You don't need to draw every page to know what happens. Draw the ball on the ground and the ball in the
air, and anyone can fill in the pages between.

A CSS animation comes in the same two halves:

- **`@keyframes`** is the drawings. You draw the moments that matter, and give the set a name.
- **[animation](../reference/motion/animations.md#animation)** is somebody flipping the book. It goes in a rule, and says *play that set on this element, and take this
  long about it.*

CrystalGUI fills in every page between.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** You'll use [transform](../reference/motion/transforms.md#transform), which it teaches.
- **A fresh copy of [this lesson's mod](../../../examples/css/core/18-animations/),** open in the game. This lesson leaves the quest
  board behind: its mod has an app of its own, called *Reward*. Copy the whole folder to a new place, such as
  `wolfquest-animations`, start the game from there, and open *Reward* from the launcher.
- **`src/main/resources/assets/wolfquest/ui/styles/reward.css`,** open in your editor. You won't touch the Java.

### What's in the mod

Open *Reward* now. There's a present in the middle of a purple window. Click it, and **nothing seems to happen**, apart from a
**Claim** button popping up. Here's why. The Java puts everything on the page at once, like actors waiting on a stage:

```java
append(rays, stars, reward, present);
```

The rays, the stars and the reward are all there already. The stylesheet hides them with `opacity: 0`, which makes an element
completely see-through. When you click the present, Java does only two things:

```java
present.onPressed.connect(() -> {
    addClass("open");
    append(claim);
});
```

**It gives the page the class `open`, and it adds the Claim button.** That's all the Java in this lesson. Everything else is
up to you and CSS.

<details>
<summary>The whole page, if you'd like to read it</summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class RewardPage extends UIElement {

    public RewardPage() {
        addClass("stage");

        UIElement rays = new UIElement();
        rays.addClass("rays");                        // the light behind everything

        UIElement stars = new UIElement();
        stars.addClass("stars");
        for (int i = 0; i < 6; i++) {
            stars.append(text("star", "⭐"));
        }

        UIElement reward = new UIElement();
        reward.addClass("reward");
        reward.append(text("sword", "🗡️"), text("rank", "LEGENDARY"), text("name", "Moonfang"));

        Button present = new Button("🎁");
        present.addClass("present");

        Button claim = new Button("Claim");
        claim.addClass("claim");

        append(rays, stars, reward, present);

        // Open the present: the whole page gets the class "open", and the Claim button is added to it
        present.onPressed.connect(() -> {
            addClass("open");
            append(claim);
        });

        // Wrap it up again, so you can watch it as often as you like
        claim.onPressed.connect(() -> {
            removeClass("open");
            remove(claim);
        });
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }
}
```

</details>

**To watch it again**, click **Claim**. It wraps the present back up.

---

## Make the present shake

### 1. Draw two ends and play them

A shake is a lean to the left, then a lean to the right. Those are our two drawings. Add this to the end of `reward.css`:

```css
@keyframes shake {
    from {
        transform: rotate(-12deg);
    }

    to {
        transform: rotate(12deg);
    }
}
```

`shake` is a name you've made up. `from` is the first drawing and `to` is the last. Inside each one is ordinary CSS:
`rotate(-12deg)` turns the present 12 degrees to the left, and `rotate(12deg)` turns it to the right.

That's a flipbook lying on the table. Somebody has to pick it up, so add one line to `.present`:

```css
.present {
    position: absolute;
    padding: 0;
    background: none;
    font-size: 120px;
    animation: shake 0.3s infinite;
}
```

Read it as three answers. **Which drawings?** `shake`. **How long does one go take?** `0.3s`. **How many times?** `infinite`,
so it never stops.

**You should see:** the present swings to the right, jumps straight back to the left, and swings again. It's more of a twitch
than a shake. We'll fix that next.

<img src="../../../images/css/core/18-animations/step-1.webp" alt="A clip of the present up close. It turns from the left to the right, then jumps back to the left, over and over" width="320">

**If you don't:** compare the name in `animation` with the name after `@keyframes`. They have to be spelled the same. If no
drawings have that name, nothing plays, and CSS doesn't complain.

### 2. Swing back again

We drew the way there, but not the way back. So at the end of each go, the present has to jump to where it started. You could
draw the way back. Or you could ask for **every second go to play backwards**, with one word:

```css
.present {
    position: absolute;
    padding: 0;
    background: none;
    font-size: 120px;
    animation: shake 0.3s infinite alternate;
}
```

**You should see:** the present rocks smoothly from side to side, and never jumps.

<img src="../../../images/css/core/18-animations/step-2.webp" alt="A clip of the present up close, rocking smoothly from side to side" width="320">

**If you don't:** check that `alternate` is before the `;`.

**That's a real animation**, and you can use those two blocks on anything. But this present looks like it's bobbing on a boat.
We want it to look like there's something *in* it.

### 3. Draw more than two moments

What makes a present exciting is that it **stops**. It sits there. Then it shakes. Then it sits there again, and you lean in.

So this time we need more than a start and an end. **A percentage is a moment on the way through**: `0%` is the start, `50%`
is halfway and `100%` is the end. Change your keyframes to these, and the `animation` line to match:

```css
@keyframes shake {
    from, 60%, to {
        transform: rotate(0deg);
    }

    70% {
        transform: rotate(-14deg);
    }

    80% {
        transform: rotate(14deg);
    }

    90% {
        transform: rotate(-14deg);
    }
}

.present {
    position: absolute;
    padding: 0;
    background: none;
    font-size: 120px;
    animation: shake 1.2s infinite;
}
```

One go takes `1.2s` now, and here's what happens in it:

| When | The present |
|---|---|
| from the start to `60%` | stands still, because both of those drawings are the same |
| `70%` | leans left |
| `80%` | leans right |
| `90%` | leans left again |
| the end | is straight, ready to start again |

`alternate` is gone. These drawings end where they began, so there's nothing to jump back to.

**You should see:** the present sits still, rattles, and sits still again. Go on, try not to click it.

<img src="../../../images/css/core/18-animations/step-3.webp" alt="A clip of the present up close. It stands still for a moment, rattles quickly left and right, and stands still again" width="320">

**If you don't:** if it still rocks without stopping, check that `60%` is on the same line as `from` and `to`.

---

## Burst it open

### 4. Play something once

When a player clicks the present, the whole page gets the class `open`. So **a rule that starts with `.open` switches on at
exactly that moment**, and its animation starts right then.

A burst has two parts. First the present squeezes in, like someone taking a deep breath. Then it swells and vanishes. Add
both blocks to the end of the file:

```css
@keyframes burst {
    30% {
        transform: scale(0.7);
    }

    to {
        transform: scale(2.2);
        opacity: 0;
    }
}

.open .present {
    animation: burst 0.4s ease-in;
}
```

There's no `from`. **If you leave an end out, the animation uses however the element looks anyway**, which here is an ordinary
present. There's no `infinite` either, so it plays once. `ease-in` starts slowly and speeds up, which is how things explode.

Before you click, guess: where is the present after it has burst?

**You should see:** the present sucks itself in and bursts. **Then it's back**, as if nothing had happened.

<img src="../../../images/css/core/18-animations/step-4.webp" alt="A clip of the window. The pointer clicks the present. It shrinks, then swells up and fades out. A moment later the present is back, whole" width="560">

**If you don't:** check for the space in `.open .present`. The page is `open`, and the present is inside it.

### 5. Stay how you ended

An animation is only a visitor. When it's over, it goes home and takes its drawings with it, and the element looks like its
ordinary rules again. To make it **stay on its last drawing**, add `forwards`:

```css
.open .present {
    animation: burst 0.4s ease-in forwards;
}
```

Click **Claim** to wrap it up, then open it again.

**You should see:** the present bursts, and it's gone for good. You have an empty room, which is exactly where a reward should
go.

**If you don't:** check that `forwards` is before the `;`, and that you clicked **Claim** first.

---

## Make the reward appear

### 6. Spring out

Here's a secret of every good game: **nothing important just gets bigger and stops.** It goes a bit too far, then comes back.
Our eyes read that as *springy* and *alive*. Watch for it and you'll see it everywhere.

So the reward grows to `1.3` times its size, shrinks to a little *under* its size, then settles:

```css
@keyframes pop {
    from {
        transform: scale(0);
        opacity: 0;
    }

    60% {
        transform: scale(1.3);
        opacity: 1;
    }

    80% {
        transform: scale(0.9);
    }

    to {
        transform: scale(1);
        opacity: 1;
    }
}

.open .reward {
    animation: pop 0.6s 0.3s both;
}
```

There are **two times** in that line. The first is always how long it takes. **The second is how long to wait before it
starts.** The present needs `0.4s` to burst, so the reward waits `0.3s` and springs out of the middle of the bang.

`both` does two jobs. The reward keeps its *last* drawing at the end, as `forwards` does. And it wears its *first* drawing
while it waits, so it can't be seen early.

**You should see:** the sword and its golden letters spring out of the burst, too big, and settle.

<img src="../../../images/css/core/18-animations/step-6.webp" alt="A clip of the window. The pointer clicks the present, which bursts. The sword, LEGENDARY and Moonfang spring out of it, a little too big, then settle" width="560">

**If you don't:** if the reward pops up and disappears again, the word `both` is missing.

**You've just made a loot reveal.** The next three steps make it a legendary one.

### 7. Let the sword float

A legendary sword doesn't stand on the floor. Lift it up and down, with the two-drawings-and-`alternate` trick from step 2:

```css
@keyframes float {
    from {
        transform: translateY(6px);
    }

    to {
        transform: translateY(-8px);
    }
}

.sword {
    font-size: 130px;
    animation: float 1s ease-in-out infinite alternate;
}
```

`ease-in-out` slows it down at the top and at the bottom, the way a swing does.

**You should see:** the sword hovers, while the words under it stay put.

**If you don't:** check that the `animation` line is in `.sword`, and not in `.reward`. On `.reward` it would replace the pop.

The sword is inside the reward, and each has an animation of its own. So when the reward springs out, **the sword springs and
floats at the same time**. Putting one moving element inside another is how you get movements that look much harder than they
are.

### 8. Run two animations on one element

Now the light. The rays have to do two things: fade in once, and turn forever. There's only one element, so this time **we
give one element two animations, with a comma between them**:

```css
@keyframes appear {
    to {
        opacity: 1;
    }
}

@keyframes spin {
    to {
        transform: rotate(360deg);
    }
}

.open .rays {
    animation: appear 0.5s 0.3s both, spin 16s linear infinite;
}
```

Each one has its own times. They can run together because they change different properties: `appear` has `opacity`, and `spin`
has `transform`. `linear` means one steady speed. Without it, the light would slow down and speed up on every turn, like a
tired ceiling fan.

**You should see:** golden rays fade in behind the sword and turn slowly, forever.

<img src="../../../images/css/core/18-animations/step-8.webp" alt="A clip of the window. After the present bursts, golden rays of light fade in behind the sword and turn slowly, while the sword floats up and down" width="560">

**If you don't:** if the rays turn but can't be seen, the comma is missing or `appear` is spelled differently in the two places.

---

## Throw some stars

### 9. Send each one its own way

There are six stars, all in the same spot in the middle. We want them to fly out in six directions. Six sets of keyframes
would do it, but you'd never want to change them. There's a better way. The stylesheet already gives each star a
[variable](13-variables.md) that says which way it faces:

```text
.star:nth-child(1) { --turn: 25deg; }
.star:nth-child(2) { --turn: 85deg; }
```

So one set of drawings can do for all of them: *face your own way, then fly forwards.*

```css
@keyframes fly {
    from {
        transform: rotate(var(--turn)) translateY(0px) scale(0);
        opacity: 1;
    }

    60% {
        transform: rotate(var(--turn)) translateY(-165px) scale(1.2);
        opacity: 1;
    }

    to {
        transform: rotate(var(--turn)) translateY(-185px) scale(0);
        opacity: 0;
    }
}

.open .star {
    animation: fly 0.9s ease-out 0.3s both;
}

.open .star:nth-child(even) {
    animation-delay: 0.45s;
}
```

Read the long line as three instructions: turn to face your way, go that far forwards, and grow to this size. Every star reads
its own `--turn`, so every star goes somewhere else. `ease-out` starts fast and slows down, like anything that's been thrown.

The last rule makes the second, fourth and sixth stars wait a little longer. **When everything moves at once it looks like a
machine. When some are late, it looks like a burst.** [animation-delay](../reference/motion/animations.md#animation-delay) changes only the wait, and leaves the rest of the
animation alone.

**You should see:** six stars shoot out from behind the sword, three and then three more, and shrink away.

<img src="../../../images/css/core/18-animations/step-9.webp" alt="A clip of the window. As the sword springs out, six stars shoot out from behind it in six directions, three slightly after the others, and shrink away to nothing" width="560">

**If you don't:** if all the stars go straight up, `rotate(var(--turn))` is missing from the keyframes.

---

## Bring in something new

### 10. Give the button somewhere to come from

One thing still spoils it. The **Claim** button is simply *there* the moment you click, before the sword has even landed.

It's different from everything else on the page. The others were there all along, waiting. Java **adds** this button when you
open the present. And there's a special tool for an element that has only just arrived, **`@starting-style`: how it looks the
moment before it appears.**

```css
.claim {
    position: absolute; bottom: 22px;
    width: 130px; height: 42px;
    border-radius: 21px;
    background: #ffb938;
    color: #3b2300;
    font-size: 20px; font-weight: bold;
    transition: transform 0.4s ease-out 1s, opacity 0.4s 1s;
}

@starting-style {
    .claim {
        opacity: 0;
        transform: translateY(40px);
    }
}
```

This is a [transition](../reference/motion/transitions.md#transition), not an animation. A transition goes from how an element *was* to how it *is*. A brand new element has
no *was*, so `@starting-style` gives it one: see-through, and `40px` too low. Each time in the list ends with `1s`, the wait,
so the player gets a whole second to look at their sword.

**You should see:** the sword lands, the stars fly, and then the button glides up from below.

**If you don't:** check that the `transition` line is in the first block, the ordinary `.claim`. Without it the button has
somewhere to come from, and no way of getting here.

**Now open the present one more time and watch the whole thing.** The shake, the breath, the bang, the sword, the light, the
stars and the button. That's seven animations and a transition, and every one of them is something you've seen inside a game you
like.

---

## When to animate, and when not to

You can now move anything, so here's the other half of the skill:

- **Save the big ones for big moments.** A present like this is exciting because it's rare. If every button burst, players
  would be tired in a minute.
- **Keep small things short.** When a player clicks something they click all day, finish in under `0.3s`.
- **Let things wait for each other.** The waits did as much for your present as the movements did.
- **Move things with [transform](../reference/motion/transforms.md#transform) and fade them with [opacity](../reference/images/filters.md#opacity).** They don't push anything else on the page around.

## The words you can add

For looking up later. They all go in the same `animation` line, in any order, except that the first time is how long and the
second is how long to wait:

| You want | Add | For example |
|---|---|---|
| it to wait first | a second time | `animation: pop 0.6s 0.3s` |
| three goes | a number | `animation: shake 0.5s 3` |
| every second go backwards | `alternate` | `animation: float 1s infinite alternate` |
| one steady speed | `linear` | `animation: spin 16s linear infinite` |
| to stay how it ended | `forwards` | `animation: burst 0.4s forwards` |
| to wear its first drawing while it waits, too | `both` | `animation: pop 0.6s 0.3s both` |
| it frozen for now | `paused` | `animation: spin 16s infinite paused` |

[Animations](../reference/motion/animations.md) has each of them, with a clip, and [Scroll-driven
animations](../reference/motion/scroll-driven-animations.md) plays the same keyframes as a player scrolls.

---

## Try it yourself

1. Make *LEGENDARY* **pulse**: grow a little and shrink back, forever, once it has landed. It has the class `rank`.
2. Turn your reward into an **epic** one. Make the rays purple, and make the present shake twice as fast.

<details>
<summary>Answer: LEGENDARY pulses</summary>

```css
@keyframes pulse {
    to {
        transform: scale(1.1);
    }
}

.rank {
    font-size: 46px; font-weight: bold;
    fill: linear-gradient(to bottom, #fff6c0, #ff9d1c);
    text-shadow: 0 4px 0 #5c2a00;
    animation: pulse 0.6s ease-in-out infinite alternate;
}
```

**You should see:** the golden letters swell and shrink under the floating sword.

It's the float from step 7 with a different drawing in it. You don't need a `from`, because the letters start at their own
size.

</details>

<details>
<summary>Answer: an epic reward</summary>

In `.rays`, change `#ffd25755` to `#c07bff66` and `#ffd25700` to `#c07bff00`. In `.present`, change `1.2s` to `0.6s`.

**You should see:** purple light behind the sword, and a present that rattles twice as often.

You didn't touch the keyframes. **How long a movement takes isn't part of the drawing,** so you can play the same one at any
speed.

</details>

---

## The finished files

This lesson's mod with every step in it. Only `reward.css` changed.

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/reward.css</code></summary>

```css
/* Everything is in its place, and nothing moves yet */

.stage {
    width: 100%; height: 100%;
    align-items: center; justify-content: center;
    overflow: hidden;
    background: radial-gradient(circle, #4a3580, #140d26);
}

.rays {
    position: absolute;
    width: 900px; height: 900px;
    border-radius: 450px;
    background: repeating-conic-gradient(#ffd25755 0deg 12deg, #ffd25700 12deg 30deg);
    opacity: 0;
}

.present {
    position: absolute;
    padding: 0;
    background: none;
    font-size: 120px;
    animation: shake 1.2s infinite;
}

.reward {
    position: absolute; top: 40px;
    align-items: center;
    opacity: 0;
}

.sword {
    font-size: 130px;
    animation: float 1s ease-in-out infinite alternate;
}

.rank {
    font-size: 46px; font-weight: bold;
    fill: linear-gradient(to bottom, #fff6c0, #ff9d1c);
    text-shadow: 0 4px 0 #5c2a00;
}

.name {
    color: #e7dcff;
    font-size: 24px;
}

.stars {
    position: absolute;
    align-items: center; justify-content: center;
}

.star {
    position: absolute;
    font-size: 36px;
    opacity: 0;
}

.star:nth-child(1) {
    --turn: 25deg;
}

.star:nth-child(2) {
    --turn: 85deg;
}

.star:nth-child(3) {
    --turn: 145deg;
}

.star:nth-child(4) {
    --turn: 215deg;
}

.star:nth-child(5) {
    --turn: 275deg;
}

.star:nth-child(6) {
    --turn: 335deg;
}

.claim {
    position: absolute; bottom: 22px;
    width: 130px; height: 42px;
    border-radius: 21px;
    background: #ffb938;
    color: #3b2300;
    font-size: 20px; font-weight: bold;
    transition: transform 0.4s ease-out 1s, opacity 0.4s 1s;
}

@keyframes shake {
    from, 60%, to {
        transform: rotate(0deg);
    }

    70% {
        transform: rotate(-14deg);
    }

    80% {
        transform: rotate(14deg);
    }

    90% {
        transform: rotate(-14deg);
    }
}

@keyframes burst {
    30% {
        transform: scale(0.7);
    }

    to {
        transform: scale(2.2);
        opacity: 0;
    }
}

.open .present {
    animation: burst 0.4s ease-in forwards;
}

@keyframes pop {
    from {
        transform: scale(0);
        opacity: 0;
    }

    60% {
        transform: scale(1.3);
        opacity: 1;
    }

    80% {
        transform: scale(0.9);
    }

    to {
        transform: scale(1);
        opacity: 1;
    }
}

.open .reward {
    animation: pop 0.6s 0.3s both;
}

@keyframes float {
    from {
        transform: translateY(6px);
    }

    to {
        transform: translateY(-8px);
    }
}

@keyframes appear {
    to {
        opacity: 1;
    }
}

@keyframes spin {
    to {
        transform: rotate(360deg);
    }
}

.open .rays {
    animation: appear 0.5s 0.3s both, spin 16s linear infinite;
}

@keyframes fly {
    from {
        transform: rotate(var(--turn)) translateY(0px) scale(0);
        opacity: 1;
    }

    60% {
        transform: rotate(var(--turn)) translateY(-165px) scale(1.2);
        opacity: 1;
    }

    to {
        transform: rotate(var(--turn)) translateY(-185px) scale(0);
        opacity: 0;
    }
}

.open .star {
    animation: fly 0.9s ease-out 0.3s both;
}

.open .star:nth-child(even) {
    animation-delay: 0.45s;
}

@starting-style {
    .claim {
        opacity: 0;
        transform: translateY(40px);
    }
}
```

</details>

---

## You can now

- draw a movement with `@keyframes`, with as many moments in it as you like
- loop it, or play it once and have it stay
- make something spring, float, spin or fly
- build one big moment out of small animations that wait for each other
- bring in a new element with `@starting-style`

---

## Next

Your reward moves like a game. Its letters still look like a website's. [Lesson 19, Fonts: use your own](19-fonts.md) gives your
words a look of their own, from carved wood to glowing neon.
