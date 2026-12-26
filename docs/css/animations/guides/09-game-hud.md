---
title: "Game HUD: a health bar, a cooldown, damage numbers, a shake and a combo"
description: Make the five things that let players feel a fight without looking away from it, and use them in a boss fight.
sidebar_position: 9
kind: task
---

# Game HUD: a health bar, a cooldown, damage numbers, a shake and a combo

<!-- remake: python tools/studio/studio.py take css/animations/guides/09-game-hud -->

You hit the boss. Its health goes from `1500` to `1286`, and you feel nothing. The game *knows* that it was a great hit. It just hasn't told you. You'll make the five things that do, for a fight with the keeper of a frozen bay:

<p><img src="../../../../images/css/animations/guides/09-game-hud/opening.webp" alt="A clip of a boss fight. A horned giant of ice stands in a bay at dusk. The pointer presses Strike three times, and small white numbers jump up. Heavy makes a large golden 214, the whole bay shakes, and a pale piece of the health bar stays for a moment before it's gone. Flare hits six times, and the counter at the right gets redder and bigger. A shadow runs round each button that can't be used yet. With the last hit everything stands still, the empty bar breaks into pieces, and the giant sinks into the water" width="780"></p>

**What the five have in common: nobody looks at them.** A player looks at the boss. All of this is seen from the corner of an eye, for a fraction of a second. So each has one job, and they take turns. This is one heavy hit:

<p><img src="../../../../images/css/animations/guides/09-game-hud/hit.webp" alt="A drawing of one second, with five rows. The red part of the bar goes at once. The shake takes the first 0.4 seconds. The number jumps up in the first 0.2 seconds, stays, and is gone after 0.9. The counter bumps for 0.2 seconds. The pale part of the bar waits half a second, and then follows in 0.4" width="820"></p>

| | What | It answers |
|---|---|---|
| 1 | [Health in two stages](#health-in-two-stages) | how bad was that? |
| 2 | [A cooldown](#a-cooldown) | can I use it again? |
| 3 | [Damage numbers](#damage-numbers) | did that work? |
| 4 | [A shake](#a-shake) | how *hard* was that? |
| 5 | [A combo counter](#a-combo-counter) | how long can I keep this going? |

---

## What you need

- **[Lesson 5: Keyframes](../core/05-keyframes.md) and [Lesson 7: Numbers and gradients](../core/07-numbers-and-gradients.md).**
- **A fresh copy of [this guide's mod](../../../../examples/css/animations/guides/09-game-hud/),** open in the game. Copy the whole folder to a new place, start the game from there, and open *The Bay's Keeper* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/keeper.css`, open in your editor.** Everything on this page goes at its end.

**The fight works already.** Four buttons stand in for a real game: *Strike*, *Heavy*, *Guard* and *Flare*. The boss hits back every six seconds. To fight again, close the window and open it. It's a mess at first: the numbers stay where they are, because each one is taken away when its animation is over, and it hasn't got one yet. You won't write any Java.

**The Java says what happens, with a class:** `cooling` on a button that can't be used yet, `shaking` on the arena after a hit, and `stopped` and then `won` on the page when the boss is beaten. You decide what each of them looks like.

---

## Health in two stages

Hit it with *Heavy*. The red bar's shorter. How much shorter? You'd have to remember how long it was.

There are two bars, one on top of the other: a pale one, and a red one over it. Both are as long as the health says. The Java writes it as a number from `0` to `1`, and the bars have it already:

```css
.red, .pale {
    transform-origin: left center;
    scale: var(--health, 1) 1;     /* it's there already */
}
```

So the pale one is always hidden behind the red one. Now let the pale one be late:

```css
.pale {
    transition: scale 0.4s ease-in 0.5s;
}
```

It waits for `0.5s`, and then it takes `0.4s`. **For that half second, the pale piece *is* the hit.** You can see how big it was, without a single number.

<p><img src="../../../../images/css/animations/guides/09-game-hud/bars.webp" alt="A clip of two health bars that take the same three hits. The upper one only gets shorter. In the lower one, each hit leaves a pale piece behind, which stays for a moment and then runs out to the left" width="700"></p>

**You should see:** the red goes at once, a pale piece stays behind, and then it follows.

And with several quick hits, the pale one never gets a chance to start. It waits until you pause, and then it takes all of them together. That's the total of your attack, and you didn't have to do anything for it: each new hit starts its wait again.

**If you don't:** if both of them glide, the transition's on `.bar`, or on `.red` as well. The red one must *never* wait. It's the truth.

> **Change it:** healing goes the other way. There, the pale bar should be first, and the green one should follow. Which one gets the transition? The upper one. It's a class on the bar, such as `healing`, with the same line on `.healing .red`, and `transition: none` on `.healing .pale`.

---

## A cooldown

*Heavy* needs three seconds before you can use it again. The button gets dark. But are two seconds left, or almost none? Let the dark run out like the hand of a clock.

A **`conic-gradient`** paints round a point, like a clock's face. This one's clear up to `--turn`, and dark after it:

```css
.cooling .shade {
    background: conic-gradient(#0a122000 var(--turn), #0a1220bf 0);
}
```

The `0` at the end means *straight after the one before*. So there's a hard edge, and no soft one.

Now `--turn` has to go from `0deg` to `360deg`. CSS can only do that if it knows that it's an angle, and not just a word. **So register it:**

```css
@property --turn {
    syntax: "<angle>";
    inherits: false;
    initial-value: 0deg;
}

.cooling .shade {
    animation: round var(--seconds, 1s) linear;
}

@keyframes round {
    from {
        --turn: 0deg;
    }

    to {
        --turn: 360deg;
    }
}
```

**`--seconds`** comes from the Java, where each skill has its own. It's `linear`, because it's a clock.

<p><img src="../../../../images/css/animations/guides/09-game-hud/cooldown.webp" alt="Five moments of the Heavy button. All dark. A quarter is clear again, from the top to the right. Half of it. Three quarters. Then a white flash that's a bit larger than the button" width="820"></p>

**You should see:** the dark runs round, and it's gone when you can use it.

You still have to look at it, though. **Say it out loud when it's ready,** with a flash. There's a white layer on each button, and you can't see it. When the button isn't cooling any more, let it flash once:

```css
.flash {
    background: #ffffff;
}

.skill:not(.cooling) .flash {
    animation: flash 0.35s ease-out;
}

@keyframes flash {
    from {
        opacity: 0.9;
        scale: 1;
    }

    to {
        opacity: 0;
        scale: 1.3;
    }
}
```

**`:not(.cooling)`** is *every skill that hasn't got this class*. Its animation starts when that becomes true, and that's the moment it's ready.

**You should see:** a blink in the corner of your eye. You don't have to look.

**If you don't:** if the shade jumps from dark to clear at the end, `@property` is missing or misspelt.

> **Change it:** let it run the other way, so that the dark *grows* until the button's used up. Swap the two colours, and it's a timer for something that lasts, such as a shield.

---

## Damage numbers

The number should jump out of the hit, hang there just long enough to read, and leave:

```css
.number {
    animation: jump 0.9s ease-out forwards;
}

@keyframes jump {
    from {
        scale: 0.4;
        translate: 0 20px;
    }

    18% {
        scale: 1.35;
        translate: 0 -16px;
    }

    30%, 65% {
        scale: 1;
        translate: 0 -24px;
        opacity: 1;
    }

    to {
        scale: 1;
        translate: 0 -58px;
        opacity: 0;
    }
}
```

- **Until `18%`,** which is `0.16s`, it gets too big. That's the hit.
- **From `30%` to `65%`,** nothing changes. That's when it's read.
- **Then it floats up and fades.** It's old news.

<p><img src="../../../../images/css/animations/guides/09-game-hud/number.webp" alt="Five moments of a golden 214. Small and low. Larger than it will be, and higher. At its normal size. Paler, and floating up. Nearly gone" width="820"></p>

**You should see:** numbers that pop up, and are gone within a second.

Now press *Flare*. It hits six times in a second. If all six came up at the same spot, you'd read none of them. So the Java gives each one a lane, and a neighbour never gets the lane beside it:

```java
lane = (lane + 2) % 5;
number.setVariable("--lane", "" + lane);
```

**`% 5`** is what's left after dividing by five. So it goes `2, 4, 1, 3, 0`, and then it starts again. A lane is only used again after five hits, and by then its last number has nearly gone.

**If you don't see them jump:** if they're in place at once, the animation is on `.numbers`, and not on `.number`.

> **Change it:** heavy hits are golden and bigger already, with a class of their own. Give them their own time as well: `.number.heavy { animation-duration: 1.3s; }`. They've earned it.

---

## A shake

A hit is a push. And the easiest way to push a player is to push the whole world. The boss and the bay are in one element, `.arena`, and it's `24px` too big on each side, so that no edge shows.

**A shake isn't random.** It starts strong, goes from side to side, and dies out. Write down where it is at five moments, less each time:

```css
.shaking {
    animation: shake 0.4s linear;
}

@keyframes shake {
    10% {
        translate: calc(var(--force, 0) * -20px) calc(var(--force, 0) * 10px);
        rotate: calc(var(--force, 0) * -0.8deg);
    }

    25% {
        translate: calc(var(--force, 0) * 16px) calc(var(--force, 0) * -12px);
        rotate: calc(var(--force, 0) * 0.6deg);
    }

    40% {
        translate: calc(var(--force, 0) * -10px) calc(var(--force, 0) * -6px);
    }

    55% {
        translate: calc(var(--force, 0) * 7px) calc(var(--force, 0) * 5px);
        rotate: 0deg;
    }

    75% {
        translate: calc(var(--force, 0) * -3px) calc(var(--force, 0) * 2px);
    }
}
```

**Every number is multiplied by `--force`,** so the same shake can be tiny or terrible. And here's the trick that makes it feel right:

```java
arena.setVariable("--force", "" + force * force);
```

A heavy hit has the force `1`, and a strike has `0.35`. Multiplied by themselves, that's `1` and `0.12`. **A heavy hit isn't three times as strong as a strike. It's eight times.** Small hits hardly show, so the big ones still mean something after ten minutes.

<p><img src="../../../../images/css/animations/guides/09-game-hud/shake.webp" alt="A drawing with three lines over 0.4 seconds, one for each force. A strike's line is nearly flat. A flare's goes a bit to both sides. A heavy hit's line swings far to the left, less far to the right, and dies out" width="820"></p>

**You should see:** *Strike* trembles, and *Heavy* makes you blink. The bars and the buttons don't move at all.

**That's on purpose.** They aren't in the arena. A health bar that shakes can't be read, and it's needed most just when everything's shaking.

**If you don't:** if you see a gap at the edge, the force is above `1`. The arena sticks out by `24px`, and it goes `20px` at most.

> **Change it:** take out the `rotate`. It's under one degree, and yet something's missing. A push that only goes sideways feels like a bus. The turn makes it a blow.

---

## A combo counter

Keep hitting, and the counter goes up. Wait for too long, and it's gone. It has to say two things: *more!* and *hurry!*

**More.** The Java puts in a new number for each hit, so its animation starts each time:

```css
.hits {
    animation: bump 0.2s ease-out;
}

@keyframes bump {
    from {
        scale: calc(1.3 + var(--heat, 0) * 0.5);
    }
}
```

**`--heat`** goes from `0` to `1`, and it's full at twelve hits. So the first bump starts at `1.3`, and the twelfth at `1.8`. It also gets hot to look at:

```css
.page .hits {
    color: color-mix(in oklab, #ff5a36 calc(var(--heat, 0) * 100%), #ffffff);
}

.ring {
    border-color: color-mix(in oklab, #ff5a36 calc(var(--heat, 0) * 100%), #ffd257);
}
```

**`color-mix`** mixes two colours, and the number in the middle says how much of the first one.

**You should see:** white turns to red, and the bumps get bigger and bigger.

**Hurry.** Round the number is a ring, and it has to run out. You've made this already! It's the cooldown's `conic-gradient`, used as a **mask**: where it's solid, you see the ring, and where it's clear, you don't. It goes backwards this time, from `360deg` to `0deg`:

```css
.ring {
    mask: conic-gradient(#000000 var(--turn), #00000000 0);
    animation: empty 2.2s linear forwards;
}

@keyframes empty {
    from {
        --turn: 360deg;
    }

    to {
        --turn: 0deg;
    }
}
```

When it's empty, the Java hears that the animation has ended, and the combo's over. There's no second clock.

<p><img src="../../../../images/css/animations/guides/09-game-hud/combo.webp" alt="A clip of the combo counter, large. The hits go from 1 to 12, and each one bumps. White turns to orange and then to red. The ring round it runs out after each hit, and starts full again with the next. At the end nobody hits, the ring empties, and the counter's gone" width="360"></p>

**You should see:** each hit fills the ring again. Stop, and you can watch your time run out.

**If you don't:** if the ring runs out and nothing happens, it needs the `forwards`, or it would flash up full again just before it goes.

> **Change it:** make it nervous when there's little time left. Add a second animation to the ring, `shiver 0.1s linear 1.6s infinite`, with a pixel to each side.

---

## Wait, it can do that?

Finish the fight. With the last hit, the whole world stops for a moment. Then the bar breaks:

<p><img src="../../../../images/css/animations/guides/09-game-hud/last.webp" alt="Four moments of the last hit. Everything stands still, and only a pale piece is left of the bar. The empty bar has become a row of pale pieces. The pieces tip over and fall. They're falling over the giant, who sinks and fades" width="880"></p>

**The stop is one line,** and it's the strongest effect on this page:

```css
.stopped * {
    animation-play-state: paused;
}
```

The Java puts `stopped` on the page for `0.15s`. Fighting games have done it for decades, and they call it *hit stop*. For that moment, the hit is all there is.

The bar has eight pieces in it, which nobody sees until it's won. Each is a slanted slice, and it falls a bit later than the one before:

```css
.won .boss-bar {
    background: #0a122000;
}

.won .boss-bar .red, .won .boss-bar .pale {
    opacity: 0;
}

.won .boss-bar .shard {
    display: flex;
    position: absolute;
    left: calc((sibling-index() - 3) * 60px);
    top: 0;
    width: 62px;
    height: 14px;
    background: #ffd9b0;
    clip-path: polygon(0 0, 88% 0, 100% 100%, 12% 100%);
    animation: drop 1.1s ease-in forwards;
    animation-delay: calc((sibling-index() - 3) * 0.03s);
}

@keyframes drop {
    to {
        translate: calc((sibling-index() - 6.5) * 9px) 260px;
        rotate: calc((sibling-index() - 6.5) * 40deg);
        opacity: 0;
    }
}
```

The two bars come before them, so the first piece is the third child. That's the `- 3`. The middle of the eight lies between the sixth and the seventh child, so `- 6.5` sends the left ones to the left, and the right ones to the right.

And then the keeper sinks back into the bay:

```css
.boss {
    transition: opacity 1.2s, translate 1.2s ease-in;
}

.won .boss {
    opacity: 0;
    translate: 0 120px;
}
```

---

## Use them in your own game

- **The truth first, and then the show.** The red bar, the number and the `0` are right in the very first frame. Everything else comes after.
- **One loud thing for each hit.** If every strike shakes, flashes, freezes and roars, a heavy hit has nothing left. Look at the drawing at the top again, and leave some rows empty.
- **Give people a switch for the shake.** It makes some feel ill, and it's one number: multiply `--force` by a setting from `0` to `1`.
- **Never only a colour.** Green health and red health look the same to some players. The bars here have different places, and the small one has a number.
- **Nothing on this page lays anything out again.** All of it moves, scales, fades and paints, so it's cheap in the middle of a fight.

All of it is in the [finished mod](../../../../examples/css/animations/guides/09-game-hud-finished/).

---

## More for your HUD

<p><img src="../../../../images/css/animations/guides/09-game-hud/more.webp" alt="A clip of six more. A dark red edge that beats like a heart. Six bullets that go out one after another, and come back. A shield that cracks and bursts. A compass strip that swings from north to east and settles. Three lines of news that push each other up. And a quest whose box is ticked and whose words are struck through" width="880"></p>

<details>
<summary>The code of these six</summary>

Each one is its elements, written as this guide's Java makes them, and then its rules.

**danger**. Two beats and a rest, like a heart. For when there's little health left.

```java
box("danger")
```

```css
.danger {
    position: absolute;
    left: 0;
    top: 0;
    width: 100%;
    height: 100%;
    background: radial-gradient(ellipse, #d81f1f00 45%, #d81f1fcc 100%);
    animation: heart 1.2s ease-out infinite;
}

@keyframes heart {
    0%, 30%, 100% {
        opacity: 0.35;
    }

    10%, 42% {
        opacity: 1;
    }
}
```

**ammo**. One bullet after another goes, and then all of them are back.

```java
box("ammo", box("bullet"), box("bullet"), box("bullet"), box("bullet"), box("bullet"), box("bullet"))
```

```css
.ammo {
    flex-direction: row-reverse;
    gap: 6px;
}

.bullet {
    width: 10px;
    height: 28px;
    border-radius: 5px 5px 1px 1px;
    background: #ffd257;
    animation: shot 3.6s linear infinite;
    animation-delay: calc((sibling-index() - 1) * 0.35s);
}

@keyframes shot {
    0% {
        translate: 0 0;
        opacity: 1;
    }

    5%, 40% {
        translate: 0 -16px;
        opacity: 0;
    }

    41% {
        translate: 0 10px;
        opacity: 0;
    }

    46%, 100% {
        translate: 0 0;
        opacity: 1;
    }
}
```

**shield**. Cracks appear, and then the four pieces fly apart.

```java
box("shield", box("part"), box("part"), box("part"), box("part"))
```

```css
.shield {
    width: 66px;
    height: 76px;
}

.part {
    position: absolute;
    left: 0;
    top: 0;
    width: 66px;
    height: 76px;
    background: linear-gradient(120deg, #a9c6e4, #5a7eab);
    clip-path: polygon(0 0, 52% 0, 44% 48%, 0 40%);
    animation: burst 3.6s ease-out infinite;
    --go: -26px -18px;
}

.part:nth-child(2) {
    clip-path: polygon(52% 0, 100% 0, 100% 46%, 44% 48%);
    --go: 26px -20px;
}

.part:nth-child(3) {
    clip-path: polygon(0 40%, 44% 48%, 50% 100%, 6% 70%);
    --go: -20px 24px;
}

.part:nth-child(4) {
    clip-path: polygon(100% 46%, 94% 70%, 50% 100%, 44% 48%);
    --go: 22px 22px;
}

@keyframes burst {
    0%, 25% {
        translate: 0 0;
        scale: 1;
        opacity: 1;
    }

    27%, 50% {
        translate: 0 0;
        scale: 0.95;
        opacity: 1;
    }

    75%, 95% {
        translate: var(--go);
        scale: 0.8;
        opacity: 0;
    }
}
```

**compass**. A long strip behind a small window. It goes a bit too far, and settles.

```java
box("compass", box("strip", text("way", "N"), text("way", "NE"), text("way", "E"), text("way", "SE")), box("needle"))
```

```css
.compass {
    width: 160px;
    height: 34px;
    overflow: hidden;
    background: #0a1220b3;
}

.strip {
    width: 320px;
    flex-direction: row;
    animation: swing 3.6s ease-in-out infinite;
}

.way {
    width: 80px;
    line-height: 34px;
    text-align: center;
}

.needle {
    position: absolute;
    left: 79px;
    top: 0;
    width: 2px;
    height: 8px;
    background: #ffd257;
}

@keyframes swing {
    0%, 15% {
        translate: 40px 0;
    }

    38% {
        translate: -136px 0;
    }

    46% {
        translate: -112px 0;
    }

    54%, 80% {
        translate: -120px 0;
    }

    100% {
        translate: 40px 0;
    }
}
```

**feed**. Each new line pushes the ones before it up.

```java
box("feed", box("lines", text("news", "Noah found a key"), text("news", "Priya is here"), text("news", "Leo fell in")))
```

```css
.feed {
    width: 170px;
    height: 66px;
    overflow: hidden;
}

.lines {
    animation: push 3.6s ease-out infinite;
}

.news {
    line-height: 22px;
}

@keyframes push {
    0%, 10% {
        translate: 0 66px;
    }

    18%, 33% {
        translate: 0 44px;
    }

    41%, 56% {
        translate: 0 22px;
    }

    64%, 100% {
        translate: 0 0;
    }
}
```

**quest**. The box fills, a line runs through the words, and they get paler.

```java
box("quest", box("tick-box", box("fill")), box("aim", text("aim-words", "Light the lamp"), box("through")))
```

```css
.quest {
    flex-direction: row;
    align-items: center;
    gap: 9px;
}

.tick-box {
    width: 18px;
    height: 18px;
    border: 2px solid #ffd257;
}

.fill {
    width: 100%;
    height: 100%;
    background: #ffd257;
    animation: fill-in 3.6s ease-out infinite;
}

@keyframes fill-in {
    0%, 25% {
        scale: 0;
    }

    33%, 100% {
        scale: 1;
    }
}

.through {
    position: absolute;
    left: 0;
    top: 50%;
    width: 100%;
    height: 2px;
    background: #ffd257;
    transform-origin: left center;
    animation: run-through 3.6s ease-out infinite;
}

@keyframes run-through {
    0%, 33% {
        scale: 0 1;
    }

    48%, 100% {
        scale: 1 1;
    }
}
```

</details>

---

## If it looks wrong

| What you see | Why |
|---|---|
| **the pale bar never moves in a long fight** | each hit starts its wait again. That's right: it's one attack. If yours lasts for minutes, make the wait shorter |
| **a quick second hit doesn't shake** | the class is still there from the first one, so nothing starts again. The force does change, though, so a heavy hit after a strike is still felt |
| **a number stays on the screen for ever** | the Java waits for an animation to end that never started. Look for a spelling mistake in its name |
| **the shade is a soft fog instead of a clock's hand** | the second stop of the `conic-gradient` needs the `0` |
| **the arena shakes, and the numbers don't go with it** | they aren't in it, so that they can be read. If you want them to, put them inside |

---

## Next

[Guide 10: A gacha pull](10-gacha-pull.md) is the last one, and the loudest: a comet that gives a secret away, a shadow that turns into somebody, and ten cards that catch fire.
