---
title: "Backgrounds: drifting colours, layers, rain, snow and a whole day"
description: Make the space behind your UI feel alive, with colours that wander, layers that follow the pointer, rain, snow and a sky that goes from day to night, for a weather app.
sidebar_position: 8
kind: task
---

# Backgrounds: drifting colours, layers, rain, snow and a whole day

<!-- remake: python tools/studio/studio.py take css/animations/guides/08-backgrounds -->

A picture behind your UI is wallpaper. A picture that *breathes* is a place. You'll make five living backgrounds, for a weather app with four towns:

<p><img src="../../../../images/css/animations/guides/08-backgrounds/opening.webp" alt="A clip of a weather app. It shows Lisbon by day, 21 degrees and clear, and its hills and houses move a little as the pointer moves. The slider at the top right is pulled from 13 to 22 o'clock: the sun goes down, the sky turns orange and then dark blue, the windows light up, and the dark words turn light. Then it's raining in Bergen, with rings on the ground. In Sapporo, snow falls and sways. In Nairobi it's a clear night with a moon" width="760"></p>

**What the five have in common: they know that they're behind something.** So they're slow, they're quiet, and they never ask to be looked at. If somebody notices the weather while they're reading the temperature, it's too loud.

The scene looks like one picture. It's a pile of them, and that's what makes all of this possible:

<p><img src="../../../../images/css/animations/guides/08-backgrounds/layers.webp" alt="A drawing of the scene pulled apart into its layers, one behind the other: the sky, the hills, the town and the street. Under each is how far it moves: the sky not at all, the hills 3 pixels, the town 8 and the street 16" width="880"></p>

| | What | How it feels |
|---|---|---|
| 1 | [Drifting colours](#drifting-colours) | like warm air |
| 2 | [Layers that follow the pointer](#layers-that-follow-the-pointer) | like looking out of a window |
| 3 | [Rain](#rain) | quick, straight and slanted by the wind |
| 4 | [Snow](#snow) | slow, and never straight |
| 5 | [Day into night](#day-into-night) | one number, and everything follows it |

---

## What you need

- **[Lesson 5: Keyframes](../core/05-keyframes.md), [Lesson 6: Timing](../core/06-timing.md) and [Lesson 7: Numbers and gradients](../core/07-numbers-and-gradients.md).**
- **A fresh copy of [this guide's mod](../../../../examples/css/animations/guides/08-backgrounds/),** open in the game. Copy the whole folder to a new place, start the game from there, and open *Outside* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/outside.css`, open in your editor.** Everything on this page goes at its end.

**It's always noon, and the weather stands still.** You can choose a town at the top right. The Java says three things: which town it is, with a class such as `bergen`, where the pointer is, and what time it is. You won't write any Java.

---

## Drifting colours

A plain sky is flat. Three big, soft patches of light make it look as if there's air in it. They're there already, and they're only waiting for a colour:

```css
.patch {
    background: radial-gradient(circle, #ffffff8c, #ffffff00 68%);
}

.patch:nth-child(3) {
    background: radial-gradient(circle, #ffd3a88c, #ffd3a800 68%);
}

.patch:nth-child(4) {
    background: radial-gradient(circle, #a9a4f080, #a9a4f000 68%);
}
```

**A gradient that ends in nothing has no edge.** That's all that *soft* means here, and it costs far less than a blur. The second colour is the first one, with `00` for how solid it is. (The sky's the first child of the scene, so the patches are the second, third and fourth.)

**You should see:** a white, a warm and a violet light in Lisbon's sky.

Let the first one wander, very slowly, there and back:

```css
.patch {
    animation: wander 23s ease-in-out infinite alternate;
}

@keyframes wander {
    from {
        translate: -90px 10px;
        scale: 0.9;
    }

    to {
        translate: 170px 90px;
        scale: 1.25;
    }
}
```

**You should see:** nothing, for the first few seconds. Look away, and look back.

All three move in step now, like one thing. They need times that never meet:

```css
.patch:nth-child(3) {
    animation-duration: 31s;
}

.patch:nth-child(4) {
    animation-duration: 37s;
    animation-direction: alternate-reverse;
}
```

**`23`, `31` and `37` have nothing in common.** No number goes into two of them. So it takes more than fourteen hours until all three are back at the start at the same moment. Nobody will ever see it repeat.

<p><img src="../../../../images/css/animations/guides/08-backgrounds/drift.webp" alt="A clip of the three patches on a blue sky, 12 times faster than they really are. A white, a warm and a violet patch wander over and under each other, and the picture is never the same twice" width="620"></p>

**If you don't see it:** make it `3s` for a moment. If it still stands still, there's no `infinite`.

> **Change it:** use it without a sky. Put the three patches on a dark page, `#12141c`, with three colours of your own, and you have the background that many apps use for signing in.

---

## Layers that follow the pointer

Move your head from side to side, and look out of a window. The window frame moves a lot. The houses move a bit, and the hills hardly at all. **That's how you know what's near.**

Here, the pointer is your head. The Java writes where it is into `--x` and `--y`, from `-1` at the left or upper edge to `1` at the right or lower one. Each layer multiplies it by a number of its own:

```css
.far {
    translate: calc(var(--x, 0) * -3px) calc(var(--y, 0) * -1px);
}

.town {
    translate: calc(var(--x, 0) * -8px) calc(var(--y, 0) * -3px);
}

.street {
    translate: calc(var(--x, 0) * -16px) calc(var(--y, 0) * -6px);
}
```

The minus makes them go the other way, as the world does when you move your head. And they move much less up and down than from side to side, because people do too.

**You should see:** a street in front of a town, in front of hills.

It's as nervous as your hand, though. Give it some weight:

```css
.far, .street {
    transition: translate 0.3s ease-out;
}

.town {
    transition: translate 0.3s ease-out, opacity 0.6s;
}
```

(The towns had a transition for their `opacity` already, for when you choose another one. So it has to be in there, too.)

**You should see:** it glides after the pointer, and comes to rest.

**If you don't:** if you see a gap at the edge of the window, a layer has moved further than it sticks out. These are `20px` too big on each side, so `16px` is safe.

> **Change it:** turn it off for a moment. Can you say what's missing? Most people can't, but they feel it. That's the right strength for a background.

---

## Rain

Choose *Bergen*. Rain is hundreds of lines, and you only need six of them. The drawing `drops.svg` is a tile of `120px` by `170px` with six streaks on it, and the page repeats it like wallpaper. The mod hides the rain in every town, so the first rule brings it back for this one:

```css
.bergen .rain {
    display: flex;
}

.drops {
    position: absolute;
    left: 0;
    top: -170px;
    width: 100%;
    height: 680px;
    background: url("mymod:textures/gui/drops.svg") 0 0 / 120px 170px;
}
```

**You should see:** frozen streaks, all over the window.

**Move wallpaper by exactly one tile, and it looks as if nothing has happened.** So it falls by `170px`, and starts again, and nobody can tell. It begins one tile too high, so that there's no gap at the top:

```css
.drops {
    animation: rain 0.55s linear infinite;
}

@keyframes rain {
    to {
        translate: 0 170px;
    }
}
```

**You should see:** rain.

Now it's a curtain, though, and not a space. Rain is near *and* far. What's far away looks smaller, slower and paler. So take the same tile twice more, smaller each time, and move each by exactly its own height:

```css
.drops.middle {
    top: -119px;
    background-size: 84px 119px;
    opacity: 0.6;
    animation: rain-middle 0.6s linear infinite;
}

@keyframes rain-middle {
    to {
        translate: 0 119px;
    }
}

.drops.back {
    top: -68px;
    background-size: 48px 68px;
    opacity: 0.35;
    animation: rain-back 0.65s linear infinite;
}

@keyframes rain-back {
    to {
        translate: 0 68px;
    }
}
```

`68px` in `0.65s` is about a third as fast as `170px` in `0.55s`. That's what makes it look far away.

<p><img src="../../../../images/css/animations/guides/08-backgrounds/rain.webp" alt="A clip of the same street three times. On the left there's one sheet of large drops, and it looks flat. In the middle there are two, large and small. On the right there are three, and the rain has depth, from the window to the hills" width="820"></p>

**And then some wind.** Lean all of it a bit. Its corners come into view when it's turned, so make it bigger, too:

```css
.rain {
    rotate: 9deg;
    scale: 1.2;
}
```

Last, the rain has to land somewhere. Six flat rings lie on the street, and each opens and fades:

```css
.bergen .rings {
    display: flex;
}

.ring {
    position: absolute;
    left: calc(60px + (sibling-index() - 1) * 122px);
    top: 434px;
    width: 40px;
    height: 11px;
    border: 1.5px solid #dbe8f2;
    border-radius: 50%;
    animation: ring 0.9s ease-out infinite;
    animation-delay: calc(sibling-index() * -0.37s);
}

.ring:nth-child(even) {
    top: 446px;
}

@keyframes ring {
    from {
        scale: 0.1;
        opacity: 0.9;
    }

    to {
        scale: 1;
        opacity: 0;
    }
}
```

**They're wide and flat,** `40px` by `11px`, because you look at the ground from the side. The delay has a minus, so all of them have begun already, each at another point.

**You should see:** a wet street in Bergen.

**If you don't:** if the rain stutters once in each round, it moves by more or less than one tile. The `170px` in the keyframes has to be the `170px` of the tile.

> **Change it:** make it drizzle. Slower, `1.1s`, and paler. Or a storm: `0.35s`, and `rotate: 24deg`. How big does the scale have to be for that? About `1.6`.

---

## Snow

Choose *Sapporo*. You know how to make this: three sheets with a tile, near, middle and far. Only the times are ten times as long:

```css
.sapporo .snow {
    display: flex;
}

.flakes {
    position: absolute;
    left: 0;
    top: -240px;
    width: 100%;
    height: 760px;
    background: url("mymod:textures/gui/flakes.svg") 0 0 / 225px 240px;
    animation: snow 5s linear infinite;
}

@keyframes snow {
    to {
        translate: 0 240px;
    }
}

.flakes.middle {
    background-size: 150px 160px;
    opacity: 0.8;
    animation: snow-middle 6s linear infinite;
}

@keyframes snow-middle {
    to {
        translate: 0 160px;
    }
}

.flakes.back {
    background-size: 75px 80px;
    opacity: 0.6;
    animation: snow-back 6s linear infinite;
}

@keyframes snow-back {
    to {
        translate: 0 80px;
    }
}
```

**You should see:** white dots that go straight down. That isn't snow yet. It's slow rain.

**A flake never falls straight.** It should sway as well, from side to side. But the sheet has a `translate` already, and it can't have two! So put the sheet into another element, and let that one sway. Each sheet has one:

```css
.sway {
    position: absolute;
    left: -40px;
    top: 0;
    width: 860px;
    height: 100%;
    animation: sway 3.4s ease-in-out infinite alternate;
}

@keyframes sway {
    from {
        translate: -18px 0;
    }

    to {
        translate: 18px 0;
    }
}
```

**One element for each movement.** The outer one goes from side to side, the inner one goes down, and together they make a curve. And they shouldn't all sway in step:

```css
.sway:nth-child(2) {
    animation-duration: 4.3s;
}

.sway:nth-child(3) {
    animation-duration: 5.1s;
    animation-direction: alternate-reverse;
}
```

<p><img src="../../../../images/css/animations/guides/08-backgrounds/snow.webp" alt="A clip of the same snowy street twice. On the left the flakes fall straight down, and it looks like slow rain. On the right they sway from side to side on their way, and it looks like snow" width="760"></p>

**You should see:** it gets quiet.

**If you don't:** if there's a strip without snow at one side, the swaying element isn't wider than the window. It's `50px` wider on each side here, and it sways by `18px`.

> **Change it:** make it leaves, petals or ash. It's another tile, and that's all. For ash, let it fall *upwards*.

---

## Day into night

Choose *Lisbon*, and pull the slider under the towns. The clock changes, and nothing else does. The Java writes the hour into `--hour`, from `0` to `24`. Now let the whole town listen to it.

**First, how much day is there?** That's a number from `0` to `1`. It gets light between `5` and `7:30`, and dark between `18` and `20:30`:

```css
.scene, .words {
    --day: clamp(0, min((var(--hour, 13) - 5) / 2.5, (20.5 - var(--hour, 13)) / 2.5), 1);
}
```

Read it with a real hour. At `6`, the first part is `1 / 2.5`, so `0.4`. The second one is `14.5 / 2.5`, which is a lot. **`min`** takes the smaller one, so it's `0.4` day. At noon both are far above `1`, and **`clamp`** stops it there.

There's a night sky with stars and a moon on top of the day sky. You can't see it, because its opacity is `0`. The less day there is, the more of it shows:

```css
.night {
    opacity: calc(1 - var(--day));
}

.far, .houses, .ground {
    filter: brightness(calc(0.3 + 0.7 * var(--day)));
}
```

**`brightness`** makes the houses darker, down to `0.3`. Otherwise it'd be night, with a sunny town in it.

**You should see:** pull the slider. Night falls, and the stars come out.

Then the lights. The lit windows and the lamps are pictures of their own, on top of the houses and the street, so they don't get darker with them. When it's getting dark, people switch them on:

```css
.windows, .lamps {
    opacity: calc((0.62 - var(--day)) * 4);
}
```

When there's more than `0.62` day, that's below `0`, and below `0` counts as `0`. The `* 4` lets them come on quickly, long before it's really dark.

**The sun is one number as well.** `--way` is `-1` when it rises, `0` at half past twelve, and `1` when it sets:

```css
.scene > .sun {
    --way: calc((var(--hour, 13) - 12.5) / 6.5);
    left: calc(348px + var(--way) * 330px);
    top: calc(50px + var(--way) * var(--way) * 270px);
}
```

From left to right, it's a straight line. **`--way` times itself** is `1` at both ends and `0` in the middle, and that makes an arc of it: low, high and low again.

And between day and night, there's the time that everybody takes a picture of. It's another sky, and it's at its best at `18:48`:

```css
.scene {
    --evening: max(0, 1 - abs(var(--hour, 13) - 18.8) / 2.2);
}

.dusk {
    opacity: var(--evening);
}
```

**`abs(…)`** is how far the hour is from `18.8`, before or after. At `18.8`, that's `0`, so it's all evening. More than `2.2` hours away, it's gone.

<p><img src="../../../../images/css/animations/guides/08-backgrounds/hours.webp" alt="Lisbon at five times of the day, side by side. At 7 the sun is low, and the light's still weak. At 13 it's bright day. At 18:30 the sky is red and orange, with the first pale stars. At 20 it's nearly dark, and the windows are lit. At 23 the sky is black and blue, with stars and a moon" width="880"></p>

**You should see:** a whole day under your finger.

One thing is left. Choose *Nairobi*. It's `22:00` there, so it's night at once. Let it *become* night. `--hour` can glide, if you say what it is:

```css
@property --hour {
    syntax: "<number>";
    inherits: true;
    initial-value: 13;
}

.page {
    transition: --hour 0.8s ease-in-out;
}
```

**You should see:** from Lisbon to Nairobi, the sun goes down in less than a second, and everything else follows.

But pull the slider now. The sky hangs behind, because each little move starts a new glide. It's the old rule: **whatever's in a hand has no transition.** `:active` is for as long as the slider's held:

```css
.page:has(slider:active) {
    transition: none;
}
```

**You should see:** the sun hangs on your pointer again.

**If you don't:** if it jumps, look at the spelling in `syntax`. It needs the quotes *and* the pointed brackets.

> **Change it:** let the hour be the real one. In the Java, that's `LocalTime.now()`, and one call of `time(…)` each minute. Now your app gets dark when the player's street does.

---

## Wait, it can do that?

Pull the slider once more, and look at the *words*. In the finished mod, *Lisbon* is dark blue at noon and cream at night, and it can always be read:

```css
.page .name, .page .weather {
    color: color-mix(in oklab, #13232e calc(clamp(0, (var(--day) - 0.55) * 8, 1) * 100%), #f7f1e2);
}
```

**`color-mix`** mixes two colours, and the number says how much of the first. If it simply followed `--day`, the words would be grey on a grey sky at six o'clock. So `* 8` makes it hurry through the middle: at `0.55` day it's all cream, and at `0.68` it's all blue.

---

## What it costs

A background runs all day, so it's fair to ask. This is how long the graphics card worked on one frame of this app, in a window of 1520 by 1000 pixels, on a fast card (an RTX 4070 SUPER):

| What's moving | For each frame |
|---|---|
| Nairobi: a night with drifting colours | about `1ms` |
| Lisbon: the same, and the layers follow the pointer | about `2ms` |
| Sapporo: three sheets of snow | about `3ms` |
| Bergen: three sheets of rain, turned, and six rings | about `6.5ms` |
| the hour, while it's changing | `12` to `16ms` |

At 60 frames in a second, each one has `16.7ms`, and a slower card needs several times as long. So three things are good to know:

- **Moving and fading are cheap.** A layer that only moves is drawn once, and then pushed around. The rain is three elements, and not six hundred drops.
- **`brightness` isn't.** A new brightness means that the whole town is drawn again, in every frame, and the processor has as much to do as the graphics card. For the `0.8s` between two towns, that's fine. So let the real hour change once a minute, and not all the time.
- **Keep your drawings simple.** Lisbon has about two hundred shapes, and every one of them counts whenever it's drawn again.

**And stop it when nobody's looking.** A page that's hidden with `display: none` doesn't animate at all. For the rest, one class is enough, and your Java puts it on the page:

```css
.quiet .scene * {
    animation-play-state: paused;
}
```

---

## Use them in your own app

- **The words come first.** Look at your page with half-closed eyes. If you see the background before you see the text, make it paler.
- **It should mean something.** Rain because it's raining, evening because it's evening. If there's nothing to say, use the drifting colours, at half the strength.
- **One at a time.** Rain *and* drifting lights *and* moving layers is a lot. In this app the rain is behind a page with four words on it. Behind a table with numbers, use one.
- **Give people a switch.** Some get ill from things that move behind what they read. *Moving background: off* is one line in your settings, and it's the class `quiet` from above.

All of it is in the [finished mod](../../../../examples/css/animations/guides/08-backgrounds-finished/).

---

## More backgrounds like these

<p><img src="../../../../images/css/animations/guides/08-backgrounds/more.webp" alt="A clip of six more. Stars that twinkle, each in its own time. Clouds that pass, the near ones quicker. A beam of light with dust that rises in it. Two waves at the bottom that move against each other. Fireflies that wander and glow. A dark sky with lightning that lights up the clouds from inside" width="880"></p>

<details>
<summary>The code of these six</summary>

Each one is its elements, written as this guide's Java makes them, and then its rules. The box they're in has `overflow: hidden`.

**stars**. Two patterns of dots that get brighter and paler, one while the other doesn't.

```java
box("stars", box("some"), box("others"))
```

```css
.stars, .some, .others {
    position: absolute;
    left: 0;
    top: 0;
    width: 100%;
    height: 100%;
}

.some {
    background: radial-gradient(circle at 20% 30%, #ffffff 1.2px, #ffffff00 2px) 0 0 / 53px 47px,
            radial-gradient(circle at 70% 60%, #ffffff 0.8px, #ffffff00 1.6px) 0 0 / 37px 61px;
    animation: twinkle 2.6s ease-in-out infinite alternate;
}

.others {
    background: radial-gradient(circle at 40% 70%, #ffe9b0 1.4px, #ffe9b000 2.2px) 0 0 / 71px 59px,
            radial-gradient(circle at 80% 20%, #ffffff 0.9px, #ffffff00 1.7px) 0 0 / 43px 67px;
    animation: twinkle 3.7s ease-in-out infinite alternate-reverse;
}

@keyframes twinkle {
    from {
        opacity: 0.25;
    }

    to {
        opacity: 1;
    }
}
```

**clouds**. Each is three circles in one. The near one's bigger, and quicker.

```java
box("clouds", box("cloud"), box("cloud near-cloud"))
```

```css
.cloud {
    position: absolute;
    left: -90px;
    top: 26px;
    width: 90px;
    height: 40px;
    opacity: 0.75;
    background: radial-gradient(circle at 28px 26px, #ffffff 13px, #ffffff00 14px),
            radial-gradient(circle at 48px 18px, #ffffff 17px, #ffffff00 18px),
            radial-gradient(circle at 68px 26px, #ffffff 12px, #ffffff00 13px),
            linear-gradient(#ffffff, #ffffff) 28px 26px / 40px 13px no-repeat;
    animation: pass 7.2s linear infinite;
}

.near-cloud {
    top: 62px;
    opacity: 1;
    scale: 1.4;
    animation: pass 3.6s linear -1.4s infinite;
}

@keyframes pass {
    to {
        translate: 400px 0;
    }
}
```

**dust**. The beam cuts the dots, so they only show inside it.

```java
box("beam", box("dust"))
```

```css
.beam {
    position: absolute;
    left: 30px;
    top: 0;
    width: 150px;
    height: 100%;
    background: linear-gradient(#ffe6a866, #ffe6a81a);
    clip-path: polygon(20% 0, 48% 0, 100% 100%, 30% 100%);
}

.dust {
    width: 100%;
    height: 260px;
    background: radial-gradient(circle at 30% 40%, #fff6da 1.3px, #fff6da00 2px) 0 0 / 31px 43px,
            radial-gradient(circle at 70% 80%, #fff6da 0.9px, #fff6da00 1.6px) 0 0 / 23px 65px;
    animation: rise 7.2s linear infinite;
}

@keyframes rise {
    to {
        translate: 8px -130px;
    }
}
```

**waves**. A row of circles that's cut off by the edge, twice. Each moves by exactly one circle.

```java
box("waves", box("wave"), box("wave front-wave"))
```

```css
.waves {
    position: absolute;
    left: 0;
    bottom: 0;
    width: 100%;
    height: 60px;
}

.wave {
    position: absolute;
    left: -60px;
    top: 0;
    width: 340px;
    height: 60px;
    background: radial-gradient(ellipse at 50% 100%, #3f7fa6 70%, #3f7fa600 71%) 0 0 / 60px 60px;
    animation: roll 2.4s linear infinite;
}

.front-wave {
    top: 18px;
    background: radial-gradient(ellipse at 50% 100%, #245878 70%, #24587800 71%) 0 0 / 60px 60px;
    animation: roll 1.8s linear infinite reverse;
}

@keyframes roll {
    to {
        translate: 60px 0;
    }
}
```

**fireflies**. One goes round while its light comes and goes in another rhythm.

```java
box("flies", box("fly"), box("fly"), box("fly"), box("fly"))
```

```css
.flies {
    position: absolute;
    left: 0;
    top: 0;
    width: 100%;
    height: 100%;
}

.fly {
    position: absolute;
    left: calc(24px + (sibling-index() - 1) * 46px);
    top: calc(76px - 16px * mod(sibling-index(), 2));
    width: 14px;
    height: 14px;
    background: radial-gradient(circle, #f6ffb0 2px, #d8f56a73 3px, #d8f56a00 7px);
    animation: wander-off 3.6s ease-in-out infinite alternate, glow 1.2s ease-in-out infinite alternate;
    animation-delay: calc(sibling-index() * -0.9s), calc(sibling-index() * -0.35s);
}

@keyframes wander-off {
    30% {
        translate: 16px -26px;
    }

    60% {
        translate: -12px -10px;
    }

    to {
        translate: 14px 18px;
    }
}

@keyframes glow {
    from {
        opacity: 0.1;
    }
}
```

**lightning**. The light's *behind* the clouds. Two flashes, close together, and then a long wait.

```java
box("storm", box("bolt"), box("thick"))
```

```css
.storm, .bolt, .thick {
    position: absolute;
    left: 0;
    top: 0;
    width: 100%;
    height: 100%;
}

.bolt {
    background: radial-gradient(circle at 60% 35%, #dfe8ff, #8fa4e600 60%);
    opacity: 0;
    animation: bolt 3.6s linear infinite;
}

.thick {
    background: radial-gradient(circle at 20% 20%, #20263a 38px, #20263a00 60px),
            radial-gradient(circle at 80% 10%, #1b2132 44px, #1b213200 66px),
            radial-gradient(circle at 48% 0%, #242b42 34px, #242b4200 58px);
}

@keyframes bolt {
    0%, 50%, 54%, 66%, 100% {
        opacity: 0;
    }

    52% {
        opacity: 0.7;
    }

    56% {
        opacity: 1;
    }
}
```

</details>

---

## If it looks wrong

| What you see | Why |
|---|---|
| **the rain or the snow jumps once in each round** | it moves by more or less than one tile. The keyframes, the `background-size` and the `top` all need the same number |
| **the edge of a layer comes into view** | it moves further than it sticks out over the window |
| **the words can't be read at one time of the day** | their colour changes as slowly as the sky's. Let it hurry through the middle |
| **the layers drift apart when the pointer leaves** | that's right: the pointer was at the edge last. If you want them to come back, set `--x` and `--y` to `0` when it leaves |
| **the hour jumps** | `--hour` isn't registered as a number, so CSS doesn't know what's between `13` and `22` |

---

## Next

[Guide 9: Game HUD](09-game-hud.md) is the opposite of this page: numbers that have to be seen in the middle of a fight, in a tenth of a second.
