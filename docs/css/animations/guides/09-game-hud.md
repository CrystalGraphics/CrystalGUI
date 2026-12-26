---
title: "Game HUD: health bars, a cooldown, a burst, damage numbers and loot"
description: Make the HUD of a fantasy fight, with a health bar that shows each hit, a cooldown that counts down, a button that fills with energy and catches fire, numbers that jump out, and loot that lands in pillars of light.
sidebar_position: 9
kind: task
---

# Game HUD: health bars, a cooldown, a burst, damage numbers and loot

<!-- remake: python tools/studio/studio.py take css/animations/guides/09-game-hud -->
<!-- remake: python tools/studio/studio.py take css/animations/guides/09-game-hud-keeper -->

A **HUD** is everything a game shows you on top of its world: your health, the map, the buttons. The letters stand for *heads-up display*. Pilots had it first, on a sheet of glass in front of them, so that they never had to look down.

Now you hit a giant. His health goes from `100` to `90`, and you feel nothing. The game *knows* that it was a great hit. It just hasn't told you. You'll make the five things that do.

**Ours is based on the HUD of *Genshin Impact*,** where nearly everything is white and lies straight on the world, and only what's *ready* gets a colour. The bay, the spirits and all the pictures are our own. You come to the shore of a frozen bay, and it isn't empty:

<p><img src="../../../../images/css/animations/guides/09-game-hud/film.webp" alt="A clip of a boss fight on a frozen bay at sunset, with a round map, a quest, a team of four and round skill buttons over the world. A horned giant of ice rises out of the water, and his name and red bar open from the middle. Slashes land and numbers jump up, a skill counts down, and a round button fills with energy like water. A wolf takes over from a fox, her button catches fire, and she fills the screen. Lightning strikes for 68,213, the giant's bar breaks into pieces, and the words The Bay Is Calm appear as the sunset comes back. His loot lands under pillars of coloured light, and flies into the bag one piece at a time" width="1000"></p>

**What the five have in common: nobody looks at them.** A player looks at the giant. All of this is seen from the corner of an eye, for a fraction of a second. So each has one job, and they take turns. This is one great hit:

<p><img src="../../../../images/css/animations/guides/09-game-hud/hit.webp" alt="A drawing of one and a half seconds, with five rows. The red bar goes at once. The shake takes the first third of a second. The number slams down in the first quarter of a second, stays until 0.7, and has faded by 1.5. The pale bar waits for 0.45 seconds, and then follows in half a second. The energy flies from about 0.3 to 1.1 seconds" width="1000"></p>

| | What | It answers |
|---|---|---|
| 1 | [Health in two stages](#health-in-two-stages) | how bad was that? |
| 2 | [A cooldown](#a-cooldown) | when can I use it again? |
| 3 | [A burst that catches fire](#a-burst-that-catches-fire) | is my best attack ready? |
| 4 | [Damage numbers](#damage-numbers) | how *hard* was that? |
| 5 | [Loot](#loot) | what did I get for it? |

---

## What you need

- **[Lesson 5: Keyframes](../core/05-keyframes.md) and [Lesson 7: Numbers and gradients](../core/07-numbers-and-gradients.md).**
- **A fresh copy of [this guide's mod](../../../../examples/css/animations/guides/09-game-hud/),** open in the game. Copy the whole folder to a new place, start the game from there, and open *The Frozen Bay* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/hud.css`, open in your editor.** It's empty, and everything on this page goes in there, one rule after another.

**The fight works already.** You have a team of four **spirits**, animals made of crystal, and one of them fights while the others wait. Their names are on the right: Refur the fox, Úlfa the wolf, Ugla the owl and Selur the seal. Click the water, and the giant comes. After that:

| Press | What happens |
|---|---|
| **the giant** | a slash. About one in four is a great hit |
| **`E`** | the skill: three slashes, and one hard blow |
| **`Q`** | the burst, once its button is full |
| **`1` to `4`** | another spirit steps in |
| **`F`** | picks up what he's left behind |
| **the right mouse button, on him** | beats him at once. It's cheating, and it's there so that you can try out the end |

You can click the buttons as well. (The one with the arrow is only for looks.) When you've picked everything up, click the water and he comes again. **You won't write any Java.** It says what happens, with a class or a variable, and you decide what that looks like.

**It's a mess at first.** Numbers lie about until the Java takes them away, and his loot is simply *there*. That's what you're here for.

---

## Health in two stages

Wake him, and press `E`. His red bar's shorter. How much shorter? You'd have to remember how long it was.

There are two bars, one on top of the other: a pale one, and a red one over it. Both are as long as his health says. The Java writes it as a number from `0` to `1`, and `bay.css`, where all the looks are, makes both bars that long:

```css
.red, .pale {
    transform-origin: left;
    scale: var(--life, 1) 1;     /* it's there already */
}
```

So the pale one always hides behind the red one. Let it be late:

```css
.track .pale, .tube .pale {
    transition: scale 0.5s cubic-bezier(0.5, 0, 0.3, 1) 0.45s;
}
```

It waits for `0.45s`, and then it follows in `0.5s`. **For that half second, the pale piece *is* the hit.** You can see how big it was without a single number. **`.track`** is his bar, and **`.tube`** is yours, at the bottom.

<p><img src="../../../../images/css/animations/guides/09-game-hud/bars.webp" alt="A clip of the giant's bar. Three quick hits each take a piece of the red, and the pale piece behind it grows, waits, and then follows all at once. A hard blow takes a large piece" width="1000"></p>

**You should see:** the red goes at once, a pale piece stays behind, and then it follows.

And with several quick hits, the pale one never gets a chance to start. It waits until you pause, and then it takes all of them together. That's the total of your attack, and you didn't have to do anything for it: each new hit starts its wait again.

**If you don't:** if both of them glide, the transition's on `.track` itself, or on `.red` as well. The red one must *never* wait. It's the truth.

### A number that runs

Your own bar has a number on it, such as `25612 / 27540`. When he hits you, it jumps. Let it *run* down:

```css
@property --now {
    syntax: "<integer>";
    inherits: true;
    initial-value: 0;
}

.health {
    transition: --now 0.6s ease-out;
}
```

The Java sets **`--now`** to your health, and `bay.css` writes it on the bar. A variable is only a word to CSS, and nobody can glide from one word to another. **`@property`** says that this one's an `<integer>`, a whole number, so now it counts.

**You should see:** he hits back every few seconds, and your number runs down.

**If you don't:** if it still jumps, look for the quotation marks round `<integer>`.

### When it's nearly over

A hit on *you* has to be felt too, even if you're looking the other way. There's a red layer over the whole screen, clear in the middle, and you can't see it yet:

```css
.ouch .hurt {
    animation: ouch 0.8s ease-out;
}

@keyframes ouch {
    from { opacity: 1; }
}
```

**There's no `to`.** So it goes back to whatever the layer would be without the animation. That's `0`, and below 30% of your health, `bay.css` makes it `0.42`: the edge stays red. Then it should beat, like a heart, and your bar with it:

```css
.low .hurt {
    animation: heart 0.9s ease-in-out infinite;
}

.low.ouch .hurt {
    animation: ouch 0.8s ease-out, heart 0.9s ease-in-out 0.8s infinite;
}

@keyframes heart {
    50% { opacity: 0.68; }
}

.low .green {
    animation: beat 0.9s ease-in-out infinite;
}

@keyframes beat {
    50% { filter: brightness(1.5); }
}
```

**The rule in the middle is for a hit while you're low already:** first the red flash, and then the heart goes on.

<p><img src="../../../../images/css/animations/guides/09-game-hud/low.webp" alt="A clip of the whole fight at low health. The edge of the screen glows red and beats like a heart, and the short bar at the bottom is red and beats with it" width="1000"></p>

**You should see:** stand there and let him hit you, three times or so. The edge turns red, and it beats.

### He makes an entrance

His bar's simply there. But he's just come out of the sea! Let it open from the middle:

```css
.met .bar {
    animation: unroll 0.75s cubic-bezier(0.2, 0.8, 0.2, 1) 0.1s backwards;
}

@keyframes unroll {
    from { clip-path: inset(-2px 50%); }
    to { clip-path: inset(-2px 0%); }
}

.met .end.left {
    animation: part-left 0.75s cubic-bezier(0.2, 0.8, 0.2, 1) 0.1s backwards;
}

.met .end.right {
    animation: part-right 0.75s cubic-bezier(0.2, 0.8, 0.2, 1) 0.1s backwards;
}

@keyframes part-left {
    from { translate: 214px 0; }
}

@keyframes part-right {
    from { translate: -214px 0; }
}
```

**`inset(-2px 50%)`** cuts half of it away from the left and half from the right, so nothing's left. The ornaments at both ends start in the middle too, and ride on the edges. They need the same time and the same curve as the bar, or they'd come loose.

His name spreads out as well:

```css
.met .boss-name {
    animation: settle 0.8s ease-out 0.35s backwards;
}

.met .boss-title {
    animation: settle 0.8s ease-out 0.55s backwards;
}

@keyframes settle {
    from {
        opacity: 0;
        letter-spacing: 14px;
    }
}
```

<p><img src="../../../../images/css/animations/guides/09-game-hud/entrance.webp" alt="A clip of the giant as he rises out of the water. Above him, his bar opens from the middle, its two ornaments ride outwards on its ends, and the letters of his name pull together" width="900"></p>

**You should see:** start the fight again. The bar opens, and *Hrímgarð* pulls itself together above it.

> **Change it:** healing goes the other way. There, the pale bar should be first, and the green one should follow. Which one gets the transition? The upper one. It takes a class, such as `healing`, with this transition on `.healing .green`, and `transition: none` on `.healing .pale`.

---

## A cooldown

`E` needs six seconds before you can use it again. Its picture gets paler. But are five seconds left, or almost none? Let the dark run out like the hand of a clock.

A **`conic-gradient`** paints round a point, like a clock's face. This one's dark up to `--hand`, and clear after it:

```css
@property --hand {
    syntax: "<angle>";
    inherits: true;
    initial-value: 0deg;
}

.cooling .clock {
    background: conic-gradient(#0a1030b8 var(--hand), #ffffff00 0);
    animation: clock 6.2s linear;
}

@keyframes clock {
    from { --hand: 360deg; }
    to { --hand: 0deg; }
}
```

- **The `0` at the end** means *straight after the one before*. So there's a hard edge, and no soft one.
- **`cooling`** is on the buttons for as long as the skill needs. It's `linear`, because it's a clock.

**You should see:** press `E`, and the dark gets smaller and smaller, until it's gone.

**If you don't:** if it's dark and then suddenly clear, `--hand` has no `@property`.

For the last second, everybody wants to know *exactly*. CSS can write numbers too, with a **counter**, but only whole ones. So count tenths of a second, from `62`, and put the point in yourself:

```css
@property --tenths {
    syntax: "<integer>";
    inherits: true;
    initial-value: 0;
}

.cooling .seconds {
    animation: count 6.2s linear;
}

@keyframes count {
    from { --tenths: 62; }
    to { --tenths: 0; }
}

.cooling .seconds::before {
    counter-reset: whole round(down, var(--tenths) / 10) tenth mod(var(--tenths), 10);
    content: counter(whole) "." counter(tenth);
}
```

- **`round(down, 47 / 10)`** is `4`: the whole seconds.
- **`mod(47, 10)`** is `7`: what's left over after dividing by ten. Together, that's `4.7`.

<p><img src="../../../../images/css/animations/guides/09-game-hud/cooldown.webp" alt="Six moments of the skill button. Ready, with a white flame. 5.4, nearly all dark. 3.9, a bit more than half. 2.1, a third. 0.3, a thin dark slice. Ready again, with a golden ring that leaps off it" width="1000"></p>

**You should see:** `6.2`, `6.1`, `6.0`, and so on, over the clock.

You still have to look at it, though. **Say it out loud when it's ready,** with a ring that leaps off the button:

```css
.back .ready {
    animation: ready 0.55s ease-out;
}

@keyframes ready {
    from {
        opacity: 1;
        scale: 0.7;
    }
    to {
        opacity: 0;
        scale: 1.35;
    }
}
```

**You should see:** a blink in the corner of your eye. You don't have to look.

> **Change it:** let it run the other way, so that the dark *grows* until it's full. Swap the two colours, and it's a timer for something that lasts, such as a shield.

---

## A burst that catches fire

The big button is for the best that a spirit can do. It has to be earned, a little with every hit. So it isn't a clock. It's a **glass**, and it fills up.

That water isn't CSS. It's a **material**, a small program that paints on the graphics card, and it's in the mod already. It has two **dials**: `_Fill` is how high the water stands, and `_Ready` is how strongly it burns.

<p><img src="../../../../images/css/animations/guides/09-game-hud/orb.webp" alt="Six pictures of the round button. Empty and dark. 0.4 full of violet water with a bright line on top. 0.8 full. Full. Full, with a thin violet glow round it. Full, with violet flames all round it" width="1000"></p>

`bay.css` connects each dial to a variable: `_Fill` to `--fill`, and `_Ready` to `--burn`. So your whole job is to turn two numbers. ([material() in the reference](../../reference/images/image-values.md#material) shows how to write a program like this one.)

The Java sets `--fill` with every hit, and the water jumps. Let it rise:

```css
@property --fill {
    syntax: "<number>";
    inherits: true;
    initial-value: 0;
}

.skills {
    transition: --fill 0.5s ease-out;
}
```

**You should see:** hit him a few times, and the water climbs.

### Energy that flies to you

But *why* does it climb? With `E`, six sparks break out of the giant. At the moment, they hang in the air and vanish. They should fly to the button, and in a **curve**, because a straight line looks like a computer.

There's no command for a curve. But there's a trick, and you'll use it twice more on this page. **Give the way across and the way down to two different elements, each with its own pace:**

```css
.mote {
    animation: across 0.8s cubic-bezier(0.6, -0.25, 0.8, 0.5) forwards;
}

.light {
    animation: down 0.8s cubic-bezier(0.3, 0.1, 0.9, 0.6) forwards;
}

@keyframes across {
    to { translate: calc(1108px - var(--from-x, 600px)) 0; }
}

@keyframes down {
    0% { scale: 0.2; }
    20% { scale: 1.2; }
    100% {
        translate: 0 calc(596px - var(--from-y, 290px));
        scale: 0.6;
    }
}
```

- **`.light`** is what you see, and it only goes down. It's inside **`.mote`**, which only goes to the right, and carries it along.
- **They speed up at different moments,** so the path bends. The `-0.25` even sends them a bit to the *left* first, as if they took a run-up.
- **`1108px` and `596px`** are the middle of the button, and `--from-x` and `--from-y` are where a spark starts. What's left over is its way. (The value after a comma, such as `600px`, is for when nobody has set the variable.)

<p><img src="../../../../images/css/animations/guides/09-game-hud/energy.webp" alt="A clip of the skill and the burst's button. After a hard blow, six violet sparks come out of the giant, swing out to the left and fly down to the button in the corner. The water in it rises to the top, and it bursts into violet flames" width="1000"></p>

**You should see:** a small swarm that takes off and dives into the glass. *Then* the water rises.

**If you don't:** if they fly in a straight line, both have the same curve. If they shoot past, look at the two `calc()`.

### And it burns

When the glass is full, nobody may miss it:

```css
.full .skill .orb {
    --burn: 1;
    transition: --burn 0.5s;
    animation: ignite 0.6s ease-out;
}

@keyframes ignite {
    0% {
        scale: 1;
        filter: brightness(1);
    }
    25% {
        scale: 1.3;
        filter: brightness(2.6);
    }
    100% {
        scale: 1;
        filter: brightness(1);
    }
}
```

`--burn` lights the flames, and they stay. `ignite` is only the *whoosh*. (`--burn` has its `@property` in `bay.css`.)

**You should see:** press `2` for Úlfa, and then `E`. Her glass is nearly full already, so it catches fire.

### Somebody else steps in

You've just seen it: the whole corner changes. Other pictures, another colour, another number. All of that's in one class on the page, such as `as-storm`, and it happens in one jump. Make it a step instead:

```css
.streak {
    transition: scale 0.25s cubic-bezier(0.2, 0.8, 0.2, 1), opacity 0.2s;
}

.who {
    transition: translate 0.25s cubic-bezier(0.2, 0.8, 0.2, 1);
}

.face {
    transition: scale 0.25s cubic-bezier(0.2, 0.8, 0.2, 1);
}

.turned .icon {
    animation: turn 0.3s cubic-bezier(0.2, 0.8, 0.2, 1);
}

@keyframes turn {
    from {
        rotate: -70deg;
        scale: 0.4;
        opacity: 0;
    }
}

.health.turned {
    animation: swap 0.3s ease-out;
}

@keyframes swap {
    from {
        translate: 0 10px;
        opacity: 0;
    }
}
```

- **In the list,** a pale streak shoots out behind the new name, the name steps forward, and the face grows.
- **On the buttons,** the new pictures turn in.
- **Your bar** comes up from below. It's somebody else's health, so it mustn't look as if you'd been healed.

<p><img src="../../../../images/css/animations/guides/09-game-hud/swap.webp" alt="A clip of the team's list. The pale streak moves from the fox to the wolf, the owl and the seal, one after another. Each time, the name steps to the left and the face grows a little" width="440"></p>

**You should see:** press `1`, `2`, `3` and `4`. Each one arrives.

**All of it's over in `0.3s`.** You swap in the middle of a fight, and you have to be able to hit straight away. (The Java doesn't wait for it, either.)

> **Change it:** let the water splash. Give `.skills` the curve `cubic-bezier(0.3, 1.8, 0.5, 1)`. It rises too high, and falls back.

---

## Damage numbers

A number should jump out of the hit, stay just long enough to be read, and leave:

```css
.number-at {
    animation: pop 0.16s cubic-bezier(0.2, 0.8, 0.3, 1), drift 0.85s ease-in 0.35s forwards;
}

@keyframes pop {
    from {
        scale: 1.9;
        opacity: 0;
    }
}

@keyframes drift {
    to {
        translate: 0 -46px;
        opacity: 0;
    }
}
```

**Two animations, one after the other.** `pop` is the hit. Then nothing happens for a fifth of a second, and that's when it's read. After `0.35s`, `drift` carries it off.

**You should see:** numbers that pop up, and are gone in about a second.

**If you don't:** if they come back after they've faded, `forwards` is missing.

Some are great hits. They're larger already. They should also be *heavier*:

```css
.number-at.great {
    animation: slam 0.24s cubic-bezier(0.4, 0, 0.3, 1), drift 0.8s ease-in 0.7s forwards;
}

.number-at.huge {
    animation: slam 0.32s cubic-bezier(0.4, 0, 0.3, 1), drift 0.7s ease-in 0.9s forwards;
}

@keyframes slam {
    from {
        scale: 3.4;
        opacity: 0;
    }
    55% {
        scale: 0.88;
        opacity: 1;
    }
}
```

- **`slam`** starts more than three times as large, and comes *down*. At `55%`, it's a bit too small. It hit so hard that it was squeezed.
- **It stays for twice as long.** They've earned it.

<p><img src="../../../../images/css/animations/guides/09-game-hud/numbers.webp" alt="A clip of the giant being hit. Small white numbers pop up at his left and his right. A great hit slams down in a larger golden number, and the whole world shakes with it" width="720"></p>

**You should see:** press `E`. *14,862.*

**Two numbers never cover each other,** even when nine come in one second. The Java has a list of nine places round his chest, and takes the next one each time:

```java
int[] at = PLACES[place++ % PLACES.length];
```

**`%`** is what's left over after dividing. So it counts `0` to `8`, and then it starts again. The first number's gone by then. (Random places sound better, but sooner or later, two land on the same spot.)

### The world feels it too

A blow is a push. And the easiest way to push a player is to push the whole world. **A shake isn't random.** It starts strong, goes from side to side, and dies out:

```css
.soft, .hard, .quake {
    animation: shake var(--lasts, 0.34s) linear;
}

@keyframes shake {
    6% { translate: calc(var(--force, 0) * -14px) calc(var(--force, 0) * 8px); }
    14% { translate: calc(var(--force, 0) * 13px) calc(var(--force, 0) * -8px); }
    23% { translate: calc(var(--force, 0) * -11px) calc(var(--force, 0) * -6px); }
    33% { translate: calc(var(--force, 0) * 10px) calc(var(--force, 0) * 6px); }
    44% { translate: calc(var(--force, 0) * -8px) calc(var(--force, 0) * 4px); }
    56% { translate: calc(var(--force, 0) * 6px) calc(var(--force, 0) * -4px); }
    70% { translate: calc(var(--force, 0) * -4px) calc(var(--force, 0) * 2px); }
    85% { translate: calc(var(--force, 0) * 2px) calc(var(--force, 0) * -1px); }
}
```

**Every number is multiplied by `--force`,** so the same shake can be tiny or terrible. A great hit is `soft`, with `0.21`. The skill is `hard`, with `0.64`. And `quake`, with `1`, is for the burst alone. Both numbers, `--force` and `--lasts`, are in `bay.css`.

<p><img src="../../../../images/css/animations/guides/09-game-hud/shake.webp" alt="A drawing of how far the world goes to the left and the right, over 0.8 seconds. The quake swings 14 pixels to each side at first, and dies out after 0.8 seconds. The hard shake swings 9 pixels, and is over after a third of a second. The soft one swings 3 pixels, and is over after 0.16 seconds" width="1000"></p>

**You should see:** a great hit trembles, and `E` makes you blink. The bars and the buttons don't move at all.

**That's on purpose.** A health bar that shakes can't be read, and it's needed most just when everything's shaking. So the Java puts the class on the world, and the HUD isn't in it.

> **Change it:** give *every* hit the quake: write `--force: 1` in the first of the two rules. It's great fun for ten seconds. After a minute, you'd like to lie down.

---

## Loot

He's beaten. Now comes the best part of any fight, and it's a list of things that lie on the ground. Let's make it worth it.

(From here on, use the right mouse button on him. You've fought enough.)

### They burst out of him

Five sparks have to fly up, over, and down onto the shore. You've done this already! It's the energy's trick: across on one element, and up and down on the other.

```css
.spark {
    animation: throw-x 0.75s linear backwards;
}

.spark::before {
    animation: throw-y 0.75s linear backwards;
}

@keyframes throw-x {
    from { translate: calc(600px - var(--to-x, 600px)) 0; }
}

@keyframes throw-y {
    0% {
        translate: 0 calc(400px - var(--to-y, 566px));
        scale: 0.3;
        animation-timing-function: cubic-bezier(0.2, 0.6, 0.5, 1);
    }
    42% {
        translate: 0 calc(210px - var(--to-y, 566px));
        scale: 1.2;
        animation-timing-function: cubic-bezier(0.5, 0, 0.8, 0.5);
    }
}
```

**Anything you throw slows down on its way up, and speeds up on its way down.** That's what the two curves are. Across, it's `linear`, because nothing holds it back.

And where each one lands, a pillar of light shoots up. It's a material again, and its dial `_Up` hears on `--up`:

```css
.beam {
    animation: beam 0.55s cubic-bezier(0.1, 0.8, 0.3, 1) 0.72s both;
}

@keyframes beam {
    from { --up: 0; }
    to { --up: 1; }
}
```

**`0.72s`** is just before the spark touches the ground.

<p><img src="../../../../images/css/animations/guides/09-game-hud/drops.webp" alt="A clip of the loot. Five sparks in gold, violet, blue, green and white fly out of the sinking giant and land on the shore, and a pillar of light in the same colour shoots up from each. A list of five items slides in, each with its picture and its name in its colour. One after another, they fly up into the bag at the top right, and their pillars go out" width="1000"></p>

**You should see:** five arcs, and five pillars, one after another.

**If you don't:** if the pillars are there before the sparks land, look for `both`. It holds the first frame during the wait.

**The colours mean something.** Gold is the rarest, and then come violet, blue, green and white. Players learn that within an hour, and from then on, they see the gold one before they've seen anything else.

### The list

When the words are gone, there's a list of what lies near you. It slides in, line by line, and a light in its colour runs over each:

```css
.found {
    animation: found 0.34s cubic-bezier(0.15, 0.85, 0.3, 1) backwards;
    animation-delay: calc(var(--i, 0) * 0.06s);
}

@keyframes found {
    from {
        translate: 46px 0;
        opacity: 0;
    }
}

.shimmer {
    animation: shimmer 0.7s ease-out backwards;
    animation-delay: calc(var(--i, 0) * 0.06s + 0.12s);
}

@keyframes shimmer {
    from { opacity: 0.75; }
}
```

**`--i`** is the line's number, from `0`. The Java writes it on each one.

**You should see:** a small wave from top to bottom.

### Into the bag

Press `F`. The line's gone, the pillar's gone, and for a blink, the thing itself hangs in the air. It should fly into your bag, up on the right. Third time: across, and up.

```css
.flying {
    animation: fly-x 0.55s cubic-bezier(0.5, 0, 0.8, 0.6) forwards;
}

.flying .item {
    animation: fly-y 0.55s cubic-bezier(0.1, 0.4, 0.5, 1) forwards;
}

@keyframes fly-x {
    to { translate: 335px 0; }
}

@keyframes fly-y {
    0% { scale: 1; }
    15% { scale: 1.35; }
    100% {
        translate: 0 -234px;
        scale: 0.45;
    }
}

.pack.bump {
    animation: bump 0.25s ease-out;
}

@keyframes bump {
    40% { scale: 1.35; }
}
```

**The bag jumps when it arrives.** That's half of it! Something that's caught feels a lot better than something that disappears.

The other lines have to close the gap, and the pillar has to sink back:

```css
.found.taken {
    transition: height 0.18s ease-out, margin-bottom 0.18s ease-out;
}

.drop.taken .beam {
    animation: beam-out 0.3s ease-in;
}

@keyframes beam-out {
    from {
        --up: 1;
        opacity: 1;
    }
    to { --up: 0.4; }
}
```

**You should see:** press `F` five times. *Flup, flup, flup.*

**If you don't:** if the lines jump up, the transition's on `.found`, or its `height` is misspelt.

> **Change it:** make somebody wait for the gold. In `BayPage.java`, find `FOUND`, and move its first line to the end. The best thing comes last now. Which one's better?

---

## Wait, it can do that?

Fill Úlfa's glass, wait for the fire, and press `Q`. Everything goes dark. She looks at you, for one second. And then the sky falls down.

<p><img src="../../../../images/css/animations/guides/09-game-hud/song.webp" alt="A clip of the burst. The world goes dark, and a slanted violet band opens across the screen. The wolf's face shoots in from the right and then hardly moves, and the words Song of the Long Night shoot in from the left. The band closes, lightning strikes the giant, numbers jump up all over him, 68,213 slams down, and his bar breaks into pieces that fall" width="1000"></p>

The lightning is one more material. **The second before it is yours,** and it's what makes the difference:

```css
.band {
    animation: flick-open 0.16s cubic-bezier(0.2, 0.8, 0.2, 1), flick-shut 0.14s ease-in 1.11s forwards;
}

@keyframes flick-open {
    from { scale: 1 0; }
}

@keyframes flick-shut {
    to { scale: 1 0; }
}

.band .picture {
    animation: stride 1.25s cubic-bezier(0.06, 0.85, 0.3, 0.93);
}

@keyframes stride {
    from { translate: 620px 0; }
    22% { translate: 30px 0; }
    to { translate: -40px 0; }
}

.song {
    animation: words 1.25s cubic-bezier(0.06, 0.85, 0.3, 0.93) 0.05s backwards;
}

.singer {
    animation: words 1.25s cubic-bezier(0.06, 0.85, 0.3, 0.93) 0.1s backwards;
}

@keyframes words {
    from { translate: -700px 0; }
    22% { translate: -16px 0; }
    to { translate: 26px 0; }
}

.shine {
    animation: shine 0.5s ease-in 0.3s;
}

@keyframes shine {
    to { translate: 1900px 0; }
}
```

**Look at `stride` and `words`.** In the first `22%`, they race in from both sides. For the rest, they *creep*, and pass each other. Nothing ever stands still, so the second feels full, and it's still quiet enough to read her name.

And with the last blow, his bar breaks. There are fourteen slanted pieces under it, and nobody's seen them until now:

```css
.won .piece {
    animation: fall 1.1s cubic-bezier(0.3, 0, 0.9, 0.7) forwards;
    animation-delay: calc(abs(var(--i, 0) - 6.5) * 0.022s);
}

@keyframes fall {
    0% {
        opacity: 1;
        translate: 0 0;
        rotate: 0deg;
    }
    12% { translate: calc((var(--i, 0) - 6.5) * 2px) -7px; }
    100% {
        opacity: 0;
        translate: calc((var(--i, 0) - 6.5) * 17px) 120px;
        rotate: calc((var(--i, 0) - 6.5) * 34deg);
    }
}
```

**`--i` minus `6.5`** is the whole idea. The pieces are numbered from `0` to `13`, so the middle's at `6.5`. On the left that's below zero, and on the right it's above. One rule sends every piece its own way, and the further out it is, the more it turns. **`abs()`** drops the minus sign, so the middle breaks first, and the crack runs outwards.

---

## What it costs

Full-screen paintings sound expensive, so it's fair to ask. This is about how long the graphics card worked on one frame, in a window of 1500 by 845 pixels, on a fast card (an RTX 4070 SUPER):

| What's on the screen | For each frame |
|---|---|
| the bay, the giant and the whole HUD | about `3ms` |
| the second when she looks at you | about `2.5ms` |
| five pillars and the list | about `3.5ms` |
| the hardest blows, for a moment | up to about `4.5ms` |

At 60 frames in a second, each one has `16.7ms`, and a slower card needs several times as long.

**Nearly everything here moves, scales, fades or paints,** and that's cheap. Only two things are measured and placed again while they move: the letters of his name, and the lines of the list when they close a gap. Both are over in less than a second, and nobody's fighting then.

---

## Use them in your own game

- **The truth first, and then the show.** The red bar and the damage are right in the very first frame. Everything else comes after.
- **White is quiet.** Look at the screen again: the map, the names and the buttons are all white. So when one thing burns, you see it.
- **One loud thing for each hit.** If every slash shakes, flashes and roars, the burst has nothing left.
- **Give people a switch for the shake.** It makes some feel ill, and it's one number: multiply `--force` by a setting from `0` to `1`.
- **Never only a colour.** Green health and red health look the same to some players. Here, the bar's shorter as well, and it has a number.
- **Most of it needs no material.** The bars, the clock, the numbers, the shake and the list are plain CSS. Only the glass, the pillars and the lightning are paintings, and each is a `.yaml` and a `.shader` that you can take with you. Write your mod's id for `mymod` inside them, and in your `material(...)`.

All of it is in the [finished mod](../../../../examples/css/animations/guides/09-game-hud-finished/).

---

## Two more, from a smaller fight

**These come from an arcade fight,** in a window, where hits rain down and somebody counts. It's [a mod of its own](../../../../examples/css/animations/guides/09-game-hud-keeper/), and it's finished: open *The Bay's Keeper* from its launcher, and take from `keeper.css` and `FightPage.java` what you like. None of it needs a material.

<p><img src="../../../../images/css/animations/guides/09-game-hud-keeper/opening.webp" alt="A clip of a boss fight. A horned giant of ice stands in a bay at dusk. The pointer presses Strike three times, and small white numbers jump up. Heavy makes a large golden 214, the whole bay shakes, and a pale piece of the health bar stays for a moment before it's gone. Flare hits six times, and the counter at the right gets redder and bigger. A shadow runs round each button that can't be used yet. With the last hit everything stands still, the empty bar breaks into pieces, and the giant sinks into the water" width="780"></p>

### A combo counter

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

**Hurry.** Round the number is a ring, and it has to run out. You've made this already! It's the cooldown's `conic-gradient`, used as a **mask**: where it's solid, you see the ring, and where it's clear, you don't. The angle is called `--turn` in this mod, and it has its `@property` there:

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

<p><img src="../../../../images/css/animations/guides/09-game-hud-keeper/combo.webp" alt="A clip of the combo counter, large. The hits go from 1 to 12, and each one bumps. White turns to orange and then to red. The ring round it runs out after each hit, and starts full again with the next. At the end nobody hits, the ring empties, and the counter's gone" width="360"></p>

**You should see:** each hit fills the ring again. Stop, and you can watch your time run out.

**If you don't:** if the ring runs out and nothing happens, it needs the `forwards`, or it would flash up full again just before it goes.

> **Change it:** make it nervous when there's little time left. Add a second animation to the ring, `shiver 0.1s linear 1.6s infinite`, with a pixel to each side.

### Everything stops

With the last hit of this fight, the whole world stands still for a moment:

<p><img src="../../../../images/css/animations/guides/09-game-hud-keeper/last.webp" alt="Four moments of the last hit. Everything stands still, and only a pale piece is left of the bar. The empty bar has become a row of pale pieces. The pieces tip over and fall. They're falling over the giant, who sinks and fades" width="1000"></p>

**It's one line,** and it's the strongest effect on this page:

```css
.stopped * {
    animation-play-state: paused;
}
```

The Java puts `stopped` on the page for `0.15s`. Fighting games have done it for decades, and they call it *hit stop*. For that moment, the hit is all there is.

**Try it on the giant:** put a class like this on the page when `lose(...)` brings him to `0`, and take it off again after `0.15s`.

---

## And six small ones

<p><img src="../../../../images/css/animations/guides/09-game-hud-keeper/more.webp" alt="A clip of six more. A dark red edge that beats like a heart. Six bullets that go out one after another, and come back. A shield that cracks and bursts. A compass strip that swings from north to east and settles. Three lines of news that push each other up. And a quest whose box is ticked and whose words are struck through" width="880"></p>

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
| **nothing on the page works at all** | a `}` is missing further up. Everything after it is ignored |
| **`E`, `Q` and the numbers do nothing** | the game listens to the last thing you've clicked. Click the bay once |
| **the pale bar never moves in a long fight** | each hit starts its wait again. That's right: it's one attack. If yours lasts for minutes, make the wait shorter |
| **the water, the flames or the pillars jump** | their variable has no `@property`, or it's misspelt there |
| **the sparks fly to the wrong place** | their targets are in `px`, from the page's corner. If you move the button or the bag, change the numbers too |

---

## Next

[Guide 10: A gacha pull](10-gacha-pull.md) is the last one, and it's the same bay. How did Úlfa come to you in the first place? A light fell out of the sky.
