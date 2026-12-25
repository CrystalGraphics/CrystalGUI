---
title: "Big reveals: turning light, a level-up, a wheel, a torn pack and confetti"
description: Build up to a surprise, hint at it, let it burst and give people time to enjoy it, with a prize wheel, a pack of stickers that tears open and an album that levels up.
sidebar_position: 10
kind: task
---

# Big reveals: turning light, a level-up, a wheel, a torn pack and confetti

<!-- remake: python tools/studio/studio.py take css/animations/guides/10-big-reveals -->

They've won something. Your app says *You got: 1 sticker*, and they press *OK*. What a waste! You'll make the five things that turn a line of text into a moment, for a prize stand at a summer fair:

<p><img src="../../../../images/css/animations/guides/10-big-reveals/opening.webp" alt="A clip of a prize stand under a red and white awning. A wheel with eight prizes spins, slower and slower, while its pointer clicks over the pegs, and it stops at Sticker pack. A red pack appears. The pointer tears along its top, and golden light comes out. Three stickers fly out, face down. The first is a goose, the second is ice cream. The third is a golden crab: light turns behind it, confetti flies from both corners, the album's bar fills up and starts again, and its badge goes from 4 to 5" width="760"></p>

**What the five have in common is a shape.** You wait, you get a hint, it bursts, and then it's quiet enough to look at what you've got. Take out any of the four, and it falls flat:

<p><img src="../../../../images/css/animations/guides/10-big-reveals/shape.webp" alt="A drawing of excitement over time. The line rises slowly during the wait, faster during the hint, shoots up at the burst, and comes down gently during the rest. Under it: the wheel turns, gold light in the gap, the crab and confetti, the light goes on turning" width="880"></p>

| | What | Its part |
|---|---|---|
| 1 | [Turning light](#turning-light) | the rest: it makes the prize shine for as long as you look |
| 2 | [A level-up](#a-level-up) | the burst: something of *yours* has grown |
| 3 | [A wheel that slows down](#a-wheel-that-slows-down) | the wait |
| 4 | [A pack that tears](#a-pack-that-tears) | the hint: you can see gold before you see what it is |
| 5 | [Confetti](#confetti) | the burst |

> **This stand gives things away.** The same tricks are used to sell people chances for real money, and there they do harm. If your game has prizes, let people win them by playing, and tell them what the chances are.

---

## What you need

- **[Lesson 5: Keyframes](../core/05-keyframes.md), [Lesson 7: Numbers and gradients](../core/07-numbers-and-gradients.md) and [Lesson 11: Make animations](../core/11-make-animations.md).** The last one's for the confetti.
- **A fresh copy of [this guide's mod](../../../../examples/css/animations/guides/10-big-reveals/),** open in the game. Copy the whole folder to a new place, start the game from there, and open *Summer Fair* from the launcher.
- **These two, open in your editor:**
  - `src/main/resources/assets/mymod/ui/styles/fair.css`
  - `src/main/java/com/example/mymod/StandPage.java`, for the last part only

**It works from start to end already.** Press *Spin*, pull along the top of the pack, and press the three stickers. Everything's there at once, and nothing's exciting. New rules go at the end of `fair.css`. To start again, close the window and open it.

**The Java says how far we are, with a class on the page:** `spinning`, then `won`, then `opened`, and `party` when the rare sticker is turned over. That sticker gets the class `rare` as well.

---

## Turning light

The third sticker's a golden crab, and it's the rare one. Put some light behind it. It's the easiest of the five, and the one you'll use most.

**`repeating-conic-gradient`** paints rays round a point, again and again:

```css
.rare .rays {
    display: flex;
    position: absolute;
    left: -145px;
    top: -128px;
    width: 400px;
    height: 400px;
    background: repeating-conic-gradient(#fff6c200 0deg 12deg, #ffffffb3 18deg 20deg, #fff6c200 26deg 40deg);
    pointer-events: none;
}
```

Read it as the degrees of a circle: nothing until `12deg`, white at `18deg` to `20deg`, and nothing again from `26deg`. At `40deg`, it starts from the beginning. So there are nine rays.

**You should see:** a hard square full of rays, when you turn the third sticker over.

Light doesn't end in a square. Let it get weaker towards the outside, with a mask that's solid in the middle and clear at the edge:

```css
.rare .rays {
    mask: radial-gradient(circle, #000000 25%, #00000000 68%);
}
```

And let it turn. There are two sets of rays on top of each other, so give the second one other rays, another colour, another speed, and the other direction:

```css
.rare .rays {
    animation: turn 24s linear infinite;
}

.rare .rays.two {
    background: repeating-conic-gradient(#ffc93c00 0deg 6deg, #ff9f1cb3 14deg 16deg, #ffc93c00 24deg 30deg);
    animation: turn 17s linear infinite reverse;
}

@keyframes turn {
    to {
        rotate: 360deg;
    }
}
```

<p><img src="../../../../images/css/animations/guides/10-big-reveals/rays.webp" alt="Four pictures of the golden crab. Hard rays in a square behind it. The same rays, fading towards the outside. Golden rays as well, between the white ones. And a clip's worth later: both have turned, against each other" width="880"></p>

**One set of rays is a wheel. Two that turn against each other are light.** They cross, and get brighter and weaker where they do, and you haven't done anything for that.

**You should see:** a crab that looks as if it's worth something.

**If you don't:** if the rays lie on top of the other stickers' pictures, that's right. They're light. If you can't press the stickers any more, `pointer-events: none` is missing.

> **Change it:** make it cold and mysterious instead: `#8fd0e8` and `#4a7fd4`, at `40s`. What else have you changed by making it slower? It's not a prize any more. It's a secret.

---

## A level-up

The stickers go into an album, and the album has a level. The bar at the bottom is at `70%`, and the crab is worth more than the `30%` that are missing. So the bar has to fill up, *spill over*, and go on from the start.

That's one animation with a jump in the middle that nobody may see:

```css
.party .full {
    animation: level-up 1.8s ease-in-out forwards;
}

@keyframes level-up {
    45% {
        scale: 1 1;
        animation-timing-function: step-end;
    }

    50% {
        scale: 0 1;
        animation-timing-function: ease-out;
    }

    to {
        scale: 0.3 1;
    }
}
```

- **Until `45%`,** it fills up from wherever it was. There's no `from`, so it starts at its usual `70%`.
- **`step-end`** in a stop is about the way to the *next* one: stay here, and then jump. So it's full for a moment, and then it's empty.
- **From `50%`,** it grows to `30%`. That's what was left over.

**You should see:** full, empty, and on to a third.

Now the badge. It says `4`, and it should say `5` at the very moment when the bar's full. That's `45%` of `1.8s`, so after `0.81s`:

```css
.party .badge {
    animation: pop 0.45s ease-out 0.82s;
}

@keyframes pop {
    40% {
        scale: 1.6;
        background: #f25f4c;
    }
}

.level {
    transition: opacity 0.01s 0.85s;
}
```

Both numbers lie on top of each other, and the class `party` swaps which one can be seen. The `0.01s` is no time at all, and the `0.85s` is the wait. **It's swapped while the badge is growing,** so the new number comes out of the pop.

<p><img src="../../../../images/css/animations/guides/10-big-reveals/level.webp" alt="Five moments of the album's bar. 70 percent full, with a 4. Nearly full. Empty, with a big red badge that says 5. A bit full again. 30 percent full, and the badge is dark and small, with its 5" width="620"></p>

**You should see:** the bar hits the end, and that's what *makes* the badge jump.

**If you don't:** if the bar runs backwards for a moment, there's no `step-end` in the stop at `45%`.

> **Change it:** what if somebody goes up *three* levels? Don't make them watch three bars. Fill it once, and let the number roll: that's [Digits that roll](07-text.md#digits-that-roll).

---

## A wheel that slows down

Here's a secret about prize wheels in games: **it's decided before they start to turn.** The Java picks the prize. Then it works out where the wheel has to stop, so that this prize is at the top:

```java
int prize = 4;                                                    // or whatever your game says
double middle = (prize + 0.5) / PRIZES.length;
turning.setVariable("--at", "" + (6 - middle + 0.035));
```

**`--at` is in whole turns.** Prize number `4` of eight has its middle a bit past half way round. So the wheel turns five times, and then the rest. The `0.035` is there so that it doesn't stop exactly in the middle. No real wheel does.

The stylesheet turns the wheel already: `rotate: calc(var(--at, 0) * 360deg)`. It only jumps. To let `--at` glide, say that it's a number, and give it time:

```css
@property --at {
    syntax: "<number>";
    inherits: true;
    initial-value: 0;
}

.spinning .turning {
    transition: --at 5s cubic-bezier(0.12, 0.7, 0.12, 1);
}
```

**The curve is everything here.** Look at the same wheel with three of them:

<p><img src="../../../../images/css/animations/guides/10-big-reveals/curves.webp" alt="A clip of three small wheels that start together, turn five times and stop at the same prize after five seconds. The first turns evenly and stops dead. The second slows down gently. The third starts very fast, and then crawls for the last two seconds, from one peg to the next" width="760"></p>

The first one stops as if it had hit a wall. The second one's fine. The third is the one you've got: it's fast at once, and then it crawls. *One more... no, one more...* **The crawl is where people hold their breath.** So give it most of the time.

**You should see:** press *Spin*, and it takes five seconds that don't feel like five seconds.

Now the sound that you can nearly hear: the pointer that flaps over the pegs. There's a peg every eighth of a turn. So `--at` times `8` counts the pegs, and **`mod(…, 1)`** is how far it is on the way from one peg to the next, from `0` to `1`:

```css
.hand {
    rotate: calc(max(0, mod(var(--at, 0) * 8, 1) * 4 - 3) * -26deg);
}
```

Try it with numbers. For the first three quarters of the way, `mod × 4 - 3` is below `0`, and `max` makes `0` of that: the pointer hangs down. In the last quarter, it goes from `0` to `1`, so the peg pushes the pointer aside. Then the peg's past, it's `0` again, and the pointer snaps back.

**You should see:** a blur at first, and at the end, *tick... tick...... tick.* It's never out of step, because it reads the same number as the wheel.

**If you don't:** if the wheel jumps, look at `@property`. The name needs its two hyphens, and the syntax its quotes and brackets.

> **Change it:** let it go a bit too far and roll back: `cubic-bezier(0.12, 0.7, 0.12, 1.02)`. The last number is above `1`, so it passes its goal by a little. Don't use much. At `1.1`, it rolls back half a turn.

---

## A pack that tears

You've won a pack. First, let it come up out of the table, and not simply be there:

```css
.pack {
    transition: opacity 0.3s, translate 0.4s ease-out, scale 0.4s spring(0.3);
    scale: 0.6;
}

.won .pack {
    scale: 1;
}
```

Now put the pointer at the top left of the pack, press, and pull to the right. Nothing happens until you're at the end. But the Java knows how far you are, and says so in `--tear`, from `0` to `1`.

The top of the pack is a strip of its own. Cut off as much of it from the left as you've torn:

```css
.strip {
    clip-path: inset(0 0 186px calc(var(--tear, 0) * 100%));
}
```

**`inset`** cuts from the top, the right, the bottom and the left. The `186px` is everything below the strip, and that's always cut off here.

**You should see:** the strip vanishes, right behind your pointer.

Torn paper doesn't vanish. It curls up. So there's a second copy of the strip, the *flap*. It shows exactly the part that the first one doesn't, and it tilts:

```css
.flap {
    display: flex;
    clip-path: inset(0 calc(100% - var(--tear, 0) * 100%) 186px 0);
    transform-origin: calc(var(--tear, 0) * 100%) 34px;
    rotate: calc(var(--tear, 0) * 24deg);
}
```

**`transform-origin`** is the point that it turns round. That's where the tear is, and so it moves along with your pointer.

And now, the hint. There's light *inside*:

```css
.glow {
    display: flex;
    position: absolute;
    left: -30px;
    top: -86px;
    width: 220px;
    height: 125px;
    background: radial-gradient(ellipse at 50% 100%, #fff3b0, #ffc93ccc 35%, #ffc93c00 70%);
    mask: linear-gradient(90deg, #000000 calc(var(--tear, 0) * 100% - 15%), #00000000 calc(var(--tear, 0) * 100%));
}
```

It only comes out where the pack's open. **A `mask`** does that here, and not a cut, because light has no hard edge: it's solid up to a bit before the tear, and gone at the tear.

<p><img src="../../../../images/css/animations/guides/10-big-reveals/tear.webp" alt="Four pictures of the red pack. Closed. Torn a third of the way: the strip tilts up at the left, and there's some golden light. Torn two thirds: more light. Nearly open: golden light along the whole top" width="880"></p>

**Gold means that there's something rare in there.** For an ordinary pack, make it white. People soon learn what it means, and from then on, the best moment isn't seeing the crab. It's seeing the *gold*, and not knowing yet.

**You should see:** you're not watching any more. You're doing it. Stop half way, and it waits for you. Let go, and it closes.

**If you don't:** if the light covers the pack, `.glow` isn't the first thing in it.

When it's open, the stickers fly out, one after another, from the middle of the pack:

```css
.opened .pack {
    translate: 0 90px;
}

.opened .sticker {
    animation: come-out 0.5s ease-out backwards;
    animation-delay: calc(0.15s + (sibling-index() - 1) * 0.1s);
}

@keyframes come-out {
    from {
        translate: calc((2 - sibling-index()) * 123px) 40px;
        scale: 0.6;
        opacity: 0;
    }
}

.turner {
    transition: rotate 0.5s ease-in-out;
}
```

The last rule is for turning them over. Each sticker has two sides, back to back, and that's from [Lesson 2: Transforms](../core/02-transforms.md).

> **Change it:** what if there's nothing rare in it? Change the two golds in `.glow` to `#ffffff` and `#ffffffcc`, and tear it again. It's the same movement, and a different feeling.

---

## Confetti

Everything has led up to this. The crab turns over, there's half a second to see what it is, and *then* it bursts. CSS can't do this one alone: 60 pieces that all fly differently. But the Java can give each piece an animation of its own.

Find the method `confetti()` in `StandPage.java`. It's there, and it's empty. (The lines that it needs at the top of the file, the imports, are in there as well.) Start with the pieces:

```java
    private void confetti() {
        for (int i = 0; i < 60; i++) {
            boolean left = i % 2 == 0;
            UIElement piece = box(left ? "piece left" : "piece right");
            piece.setVariable("--colour", COLOURS[i % COLOURS.length]);
            sky.append(piece);
        }
    }
```

Every second one starts in the left corner, and the others in the right one. **You should see:** restart the game, get to the crab, and there's a small rectangle in each lower corner. That's 30 pieces, on top of each other.

**Now throw them.** How does a thing fly that you throw up? Sideways, it only gets slower, because of the air. But up and down, it gets slower, stops, and comes down faster and faster. Those are two different movements, so they're two animations. First, sideways. This goes after `sky.append(piece);`:

```java
            double across = (left ? 1 : -1) * (60 + random.nextDouble() * 430);
            EffectTiming time = EffectTiming.of(1900 + random.nextDouble() * 1100).fill(EffectTiming.Fill.FORWARDS);
            piece.animate(Arrays.asList(Keyframe.at(1).set("translate", across + "px 0")),
                    time.easing("cubic-bezier(0.1, 0.8, 0.4, 1)"));
```

- **`across`** is how far it gets: `60` to `490` pixels, to the right from the left corner, and to the left from the right one.
- **`time`** is two to three seconds, another one for each piece.

They slide along the ground now. Then up, and down again:

```java
            double up = 250 + random.nextDouble() * 240;
            piece.animate(Arrays.asList(
                    Keyframe.at(0.35).set("translate", "0 " + -up + "px").easing("ease-in").composite(Composite.ADD),
                    Keyframe.at(1).set("translate", "0 120px").composite(Composite.ADD)),
                    time.easing("ease-out"));
```

**`Composite.ADD`** is the word that makes it work. Both animations set `translate`, and usually the last one wins. With `ADD`, it's added to what the first one says. So each piece goes sideways *and* up.

- **`ease-out` on the way up:** fast, and then slower, until it hangs in the air at `0.35`.
- **`ease-in` on the way down:** slow, and then faster and faster.

<p><img src="../../../../images/css/animations/guides/10-big-reveals/path.webp" alt="A drawing of one piece of confetti and its way. It starts in the lower left corner, rises steeply, hangs at the top, and falls. Dots mark where it is every tenth of its time: far apart at first, close together at the top, and far apart again on the way down" width="640"></p>

**You should see:** two fountains, one from each corner.

Paper turns while it falls. Give each piece a turn round a crooked line, and take it away when it's done:

```java
            piece.animate(Arrays.asList(Keyframe.at(1).set("rotate", "1 0.4 0.2 " + (720 + random.nextInt(900)) + "deg")), time)
                    .onFinish.connect(done -> piece.removeSelf());
```

**The three numbers are a line in space,** and it turns round that. So you see its front, its thin edge and its back, and that's why it seems to flicker.

**You should see:** confetti! And after three seconds, a clean table.

**If you don't:** if nothing can be pressed while it's falling, the element they're in needs `pointer-events: none`. It's in the mod already.

> **Change it:** snow, petals, coins or hearts? Change what a piece looks like in `.piece`. For coins, make them fall faster, with `1200` to `1800` milliseconds. Paper is slow because it's light.

---

## Wait, it can do that?

The first time, all of this is wonderful. The twentieth time, it's five seconds in somebody's way. **So a press always skips it.** Press anywhere while the wheel's turning: it's at its prize, at once. The Java needs one line for that:

```java
turning.getAnimations(true).forEach(Animation::finish);
```

**`getAnimations(true)`** is every animation and every transition on the element and inside it, and **`finish()`** puts it at its end. It's the *real* end: everything that waits for it, such as the pack, comes as usual. Nothing's lost, and nobody has to know how long anything takes.

<p><img src="../../../../images/css/animations/guides/10-big-reveals/skip.webp" alt="A clip of the wheel. It starts to turn fast. The pointer presses beside it, and from one frame to the next the wheel is at its prize, and the pack appears" width="760"></p>

---

## Use them in your own app

- **As big as the reason.** Confetti for the first finished lesson: yes. Confetti for each saved file: people will hate you by Tuesday.
- **Decide first, and then show it.** The prize, the level, the money: your game knows it before anything moves. If the window's closed in the middle, nothing's lost.
- **Let them do it.** Tearing the pack is better than watching it open. A press, a pull or a hold turns *it happened* into *I did it*.
- **Leave time to look.** After the burst, everything's quiet for as long as they like. Only the light goes on turning. The next button comes a moment later.
- **It isn't only for games.** A finished course, the last task of a week, a goal that somebody saved up for: they've earned it too.

All of it is in the [finished mod](../../../../examples/css/animations/guides/10-big-reveals-finished/).

---

## More reveals like these

<p><img src="../../../../images/css/animations/guides/10-big-reveals/more.webp" alt="A clip of six more. A crate whose lid rattles and then flies off, with light under it. A grey card that's scratched away in stripes, with a star under it. A medal on a ribbon that swings into place. A red curtain that opens to both sides. Three cups that change places. A firework that rises and bursts into a ring of sparks" width="880"></p>

<details>
<summary>The code of these six</summary>

Each one is its elements, written as this guide's Java makes them, and then its rules.

**crate**. It rattles, waits, rattles harder, and then the lid's gone.

```java
box("crate", box("inner-light"), box("crate-box"), box("lid"))
```

```css
.crate {
    width: 84px;
    height: 70px;
}

.crate-box, .lid, .inner-light {
    position: absolute;
    left: 0;
    width: 84px;
}

.crate-box {
    top: 18px;
    height: 52px;
    background: repeating-linear-gradient(#a86a3a 0 11px, #7a4a2c 11px 13px);
}

.lid {
    left: -4px;
    top: 6px;
    width: 92px;
    height: 13px;
    background: #7a4a2c;
    animation: rattle 3.6s linear infinite;
}

.inner-light {
    top: -34px;
    height: 56px;
    background: radial-gradient(ellipse at 50% 100%, #fff3b0, #ffc93c00 70%);
    animation: come-on 3.6s linear infinite;
}

@keyframes rattle {
    0%, 12%, 24%, 32%, 52% {
        rotate: 0deg;
        translate: 0 0;
        opacity: 1;
    }
    15%, 21% { rotate: -3deg; }
    18% { rotate: 3deg; }
    35%, 41%, 47% { rotate: -7deg; translate: 0 -4px; }
    38%, 44%, 50% { rotate: 7deg; translate: 0 -4px; }
    68%, 100% {
        rotate: 70deg;
        translate: 60px -70px;
        opacity: 0;
    }
}

@keyframes come-on {
    0%, 52% { opacity: 0; }
    62%, 95% { opacity: 1; }
    100% { opacity: 0; }
}
```

**scratch**. The grey is cut away in a zigzag, further and further down.

```java
box("scratch", box("under"), box("grey"))
```

```css
.scratch, .under, .grey {
    width: 96px;
    height: 64px;
    border-radius: 6px;
}

.under {
    background: #ffd23f;
}

.under::before {
    content: "";
    position: absolute;
    left: 26px;
    top: 10px;
    width: 44px;
    height: 44px;
    background: #f25f4c;
    clip-path: polygon(50% 0, 62% 35%, 100% 38%, 70% 60%, 80% 97%, 50% 75%, 20% 97%, 30% 60%, 0 38%, 38% 35%);
}

.grey {
    position: absolute;
    left: 0;
    top: 0;
    background: repeating-linear-gradient(115deg, #a9b0b5 0 4px, #9aa1a6 4px 8px);
    animation: scratch 3.6s ease-in-out infinite;
}

@keyframes scratch {
    0%, 12% { clip-path: polygon(0% 0%, 100% 0%, 100% 0%, 0% 0%, 0% 100%, 100% 100%, 100% 0%); }
    30% { clip-path: polygon(0% 34%, 100% 12%, 100% 12%, 0% 34%, 0% 100%, 100% 100%, 100% 12%); }
    45% { clip-path: polygon(0% 40%, 100% 62%, 100% 62%, 0% 40%, 0% 100%, 100% 100%, 100% 62%); }
    60%, 100% { clip-path: polygon(0% 100%, 100% 88%, 100% 88%, 0% 100%, 0% 100%, 100% 100%, 100% 88%); }
}
```

**medal**. It hangs on a point far above it, and swings less and less.

```java
box("medal", box("band"), box("gold"))
```

```css
.medal {
    width: 50px;
    height: 104px;
    align-items: center;
    transform-origin: center top;
    animation: hang 3.6s ease-in-out infinite;
}

.band {
    width: 24px;
    height: 60px;
    background: linear-gradient(90deg, #f25f4c 33%, #fffaf0 0 66%, #2aa198 0);
}

.gold {
    width: 46px;
    height: 46px;
    margin-top: -4px;
    border-radius: 50%;
    border: 4px solid #e8931e;
    background: radial-gradient(circle at 35% 30%, #fff3b8, #ffc93c 60%);
}

@keyframes hang {
    from { translate: 0 -130px; rotate: 34deg; }
    22% { translate: 0 0; rotate: -24deg; }
    38% { rotate: 15deg; }
    52% { rotate: -8deg; }
    65% { rotate: 3deg; }
    76%, 92% { translate: 0 0; rotate: 0deg; }
    to { translate: 0 -130px; rotate: 0deg; }
}
```

**curtain**. The folds get narrower as it's pulled aside, because it's squeezed and not moved.

```java
box("curtain", box("show"), box("cloth"), box("cloth right-cloth"))
```

```css
.curtain, .show {
    width: 140px;
    height: 90px;
}

.curtain {
    overflow: hidden;
}

.show {
    background: radial-gradient(circle at 50% 80%, #fff3b0 24px, #4a7fd4 60px);
}

.cloth {
    position: absolute;
    left: 0;
    top: 0;
    width: 71px;
    height: 90px;
    background: repeating-linear-gradient(90deg, #c9433a 0 7px, #f25f4c 7px 14px);
    transform-origin: left center;
    animation: open-up 3.6s ease-in-out infinite;
}

.right-cloth {
    left: 69px;
    transform-origin: right center;
}

@keyframes open-up {
    0%, 15% { scale: 1 1; }
    50%, 85% { scale: 0.16 1; }
    100% { scale: 1 1; }
}
```

**cups**. Two swap at a time. One goes behind the other, so it's smaller on the way.

```java
box("cups", box("cup"), box("cup"), box("cup"))
```

```css
.cups {
    width: 160px;
    height: 60px;
}

.cup {
    position: absolute;
    left: 0;
    top: 8px;
    width: 42px;
    height: 48px;
    background: linear-gradient(90deg, #f25f4c, #c9433a);
    clip-path: polygon(16% 0, 84% 0, 100% 100%, 0 100%);
    animation: swap-one 3.6s ease-in-out infinite;
}

.cup:nth-child(2) { left: 58px; animation-name: swap-two; }
.cup:nth-child(3) { left: 116px; animation-name: swap-three; }

@keyframes swap-one {
    0%, 10% { translate: 0 0; scale: 1; }
    20% { translate: 29px 6px; scale: 1.12; }
    30%, 70% { translate: 58px 0; scale: 1; }
    80% { translate: 29px -8px; scale: 0.88; }
    90%, 100% { translate: 0 0; scale: 1; }
}

@keyframes swap-two {
    0%, 10% { translate: 0 0; scale: 1; }
    20% { translate: -29px -8px; scale: 0.88; }
    30%, 40% { translate: -58px 0; scale: 1; }
    50% { translate: 0 6px; scale: 1.12; }
    60%, 70% { translate: 58px 0; scale: 1; }
    80% { translate: 29px 6px; scale: 1.12; }
    90%, 100% { translate: 0 0; scale: 1; }
}

@keyframes swap-three {
    0%, 40% { translate: 0 0; scale: 1; }
    50% { translate: -58px -8px; scale: 0.88; }
    60%, 90% { translate: -116px 0; scale: 1; }
    100% { translate: 0 0; scale: 1; }
}
```

**firework**. A rocket goes up, and twelve sparks fly out from where it stops.

```java
box("firework", box("rocket"), box("spark"), box("spark"), box("spark"), box("spark"), box("spark"), box("spark"),
        box("spark"), box("spark"), box("spark"), box("spark"), box("spark"), box("spark"))
```

```css
.firework {
    width: 130px;
    height: 120px;
}

.rocket, .spark {
    position: absolute;
    left: 63px;
    top: 48px;
    width: 4px;
    height: 12px;
    border-radius: 2px;
    background: #ffd23f;
}

.rocket {
    animation: up 3.6s ease-out infinite;
}

.spark {
    background: #f25f4c;
    rotate: calc((sibling-index() - 2) * 30deg);
    transform: translateY(0px);
    opacity: 0;
    animation: spark 3.6s ease-out infinite;
}

.spark:nth-child(odd) {
    background: #ffd23f;
}

@keyframes up {
    from { translate: 0 80px; opacity: 1; }
    30% { translate: 0 0; opacity: 1; }
    31%, 100% { translate: 0 0; opacity: 0; }
}

@keyframes spark {
    0%, 30% { transform: translateY(0px); opacity: 0; }
    31% { transform: translateY(-4px); opacity: 1; }
    60% { transform: translateY(-48px); opacity: 1; }
    80%, 100% { transform: translateY(-54px); opacity: 0; }
}
```

</details>

---

## If it looks wrong

| What you see | Why |
|---|---|
| **the button under the wheel can't be pressed** | something invisible lies on it. The wheel's slices are turned squares, and their corners reach far over its edge. Give them `pointer-events: none` |
| **the wheel stops at the wrong prize** | the pictures and the Java count differently. The first prize lies between `0deg` and `45deg`, clockwise from the top |
| **it's over before anybody saw it** | there's no rest. Keep the prize on the screen until somebody presses, and never take it away by itself |
| **the confetti only goes sideways** | `Composite.ADD` is missing on the second animation, or on one of its two stops |
| **the confetti lies in the corner for a moment before it's gone** | there's no `Fill.FORWARDS`, so each piece goes home when it lands |
| **the level changes before the bar's full** | the bar's length and the badge's wait are two numbers. Change one, and you have to change the other |

---

## Next

**That was the last one!** You've made fifty small things in ten little apps, and about sixty more are lying in the *More like these* sections. Take one that you liked, and put it into something of your own today. It only has to be one.

[The animation pages](../README.md) have everything in one place, for when you want to look something up.
