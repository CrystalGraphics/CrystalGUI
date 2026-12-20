---
title: Animations
description: Every value for CSS animations, which change an element's style over time on their own, with @keyframes.
sidebar_position: 13
kind: reference
---

# Animations

<!-- remake: python tools/studio/studio.py take css/reference/motion/animations -->

An animation changes how an element looks over time, on its own: a loading icon that keeps spinning, a badge that
pulses, a warning that fades in and out. A [transition](transitions.md) is different. It only runs when a style changes,
such as when players point at a button.

Six cards with six animations, started by pointing at the strip:

<p><img src="../../../../images/css/reference/motion/animations/overview.webp" alt="A clip of six cards: one grows and shrinks, one spins, one hops up and down, one changes colour, one fades out and back, and one shakes from side to side" width="640"></p>

**You make an animation in two parts:**

- **Keyframes** are the values at moments you choose, such as the start, the middle and the end. They're like the key
  drawings in a flipbook: you draw the important ones, and CSS draws everything in between. You write them in an
  `@keyframes` block, and give it a name.
- **`animation`** on an element says which keyframes to play, and how long they take.

```css
@keyframes pulse {
    from { transform: scale(1); }
    50%  { transform: scale(1.25); }
    to   { transform: scale(1); }
}

.badge {
    animation: pulse 1s infinite;
}
```

The badge grows to one and a quarter times its size and shrinks back, once every second, for as long as it's there.

<details>
<summary>The rest of the CSS in this clip</summary>

Each card is a plain element inside `.track`, the dark strip. The clips are started by pointing at the strip, so the
rule that gives a card its animation begins with `.track:hover`. The six cards in this clip have this CSS, one class
each from `a` to `f`:

```css
.card {
    width: 44px; height: 44px;
    border-radius: 8px; background: #d9a93f;
}
.track:hover .card { animation-duration: 1s; animation-iteration-count: infinite; }
.track:hover .a { animation-name: pulse; }
.track:hover .b { animation-name: spin; animation-timing-function: linear; }
.track:hover .c { animation-name: hop; animation-timing-function: ease-out; }
.track:hover .d { animation-name: warm; animation-duration: 2s; }
.track:hover .e { animation-name: fade; }
.track:hover .f { animation-name: shake; animation-duration: 0.5s; }
@keyframes pulse { 50% { transform: scale(1.3); } }
@keyframes spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
@keyframes hop { from, to { transform: translateY(0); } 50% { transform: translateY(-18px); } }
@keyframes warm { 33% { background-color: #d9483f; } 66% { background-color: #3f8fd9; } }
@keyframes fade { 50% { opacity: 0.15; } }
@keyframes shake { from, to { transform: translateX(0); } 25% { transform: translateX(-14px); } 75% { transform: translateX(14px); } }
```

</details>

### More things you can make

The same two parts, keyframes and `animation`, on things you'd put in a game:

<p><img src="../../../../images/css/reference/motion/animations/more.webp" alt="Four looping clips. A diamond floats up and down while its shadow shrinks and grows. A heart beats while a red ring spreads out from behind it. A present wobbles from side to side, settles, then wobbles again. A ring of blue, purple and pink spins around a wolf that grows and shrinks" width="880"></p>

- **Loot waiting to be picked up:** the diamond moves with `translateY`, and its shadow has keyframes of its own that
  shrink it as the diamond rises. That's what makes it look like it's floating.
- **Low health:** two animations of the same length. The heart swells and drops back early, and a red circle behind it
  grows and fades out.
- **A reward to open:** all the wobbling is in the first half of the keyframes. From `50%` to the end nothing changes,
  which is the pause before it does it again.
- **A portal:** a circle with a `conic-gradient`, turning with `linear` so it never slows down, and a darker circle on
  top that leaves only the rim showing.

<details>
<summary>The CSS in these clips</summary>

**Loot waiting to be picked up**

```css
.shade {
    position: absolute; left: 90px; top: 178px;
    width: 100px; height: 18px;
    border-radius: 9px; background: #141a26;
    animation: shade 2.4s ease-in-out infinite;
}
.loot {
    position: absolute; left: 84px; top: 52px;
    width: 112px; height: 112px;
    align-items: center; justify-content: center;
    border-radius: 28px; background: #2f6f7d;
    animation: float 2.4s ease-in-out infinite;
}
.loot text { font-size: 64px; }
@keyframes float {
    from, to { transform: translateY(8px); }
    50% { transform: translateY(-26px); }
}
@keyframes shade {
    from, to { transform: scale(1); opacity: 0.9; }
    50% { transform: scale(0.6); opacity: 0.4; }
}
```

**Low health**

```css
.ring {
    position: absolute; left: 85px; top: 55px;
    width: 110px; height: 110px;
    border-radius: 55px; background: #e05252;
    animation: ring 1.2s ease-out infinite;
}
.heart {
    position: absolute; left: 85px; top: 55px;
    width: 110px; height: 110px;
    align-items: center; justify-content: center;
    border-radius: 55px; background: #7a3b46;
    animation: beat 1.2s ease-in-out infinite;
}
.heart text { font-size: 60px; }
@keyframes beat {
    from, 40%, to { transform: scale(1); }
    15% { transform: scale(1.22); }
}
@keyframes ring {
    from { transform: scale(1); opacity: 0.7; }
    80%, to { transform: scale(1.75); opacity: 0; }
}
```

**A reward to open**

```css
.gift {
    position: absolute; left: 80px; top: 50px;
    width: 120px; height: 120px;
    align-items: center; justify-content: center;
    border-radius: 30px; background: #6b5a8e;
    animation: wobble 2.4s ease-in-out infinite;
}
.gift text { font-size: 68px; }
@keyframes wobble {
    from, 50%, to { transform: rotate(0deg) scale(1); }
    10% { transform: rotate(-14deg) scale(1.08); }
    20% { transform: rotate(12deg) scale(1.12); }
    30% { transform: rotate(-8deg) scale(1.08); }
    40% { transform: rotate(5deg) scale(1.03); }
}
```

**A portal**

```css
.portal {
    position: absolute; left: 60px; top: 30px;
    width: 160px; height: 160px;
    border-radius: 80px; background: conic-gradient(#1fb6ff, #7a5cff, #ff5fd2, #1fb6ff);
    animation: turn 2.4s linear infinite;
}
.hole {
    position: absolute; left: 76px; top: 46px;
    width: 128px; height: 128px;
    align-items: center; justify-content: center;
    border-radius: 64px; background: #171c2b;
}
.hole text { font-size: 62px; animation: pull 2.4s ease-in-out infinite; }
@keyframes turn {
    from { transform: rotate(0deg); }
    to { transform: rotate(360deg); }
}
@keyframes pull {
    from, to { transform: scale(1); }
    50% { transform: scale(1.25); }
}
```

</details>

**The properties:**

| Property | What it does |
|---|---|
| [@keyframes](#keyframes) | names the values an animation moves through |
| [animation](#animation) | sets everything below at once |
| [animation-name](#animation-name) | chooses which keyframes to play |
| [animation-duration](#animation-duration) | sets how long one play takes |
| [animation-timing-function](#animation-timing-function) | sets how the speed changes along the way |
| [animation-delay](#animation-delay) | sets how long it waits before starting |
| [animation-iteration-count](#animation-iteration-count) | sets how many times it plays |
| [animation-direction](#animation-direction) | plays it forwards, backwards or both in turn |
| [animation-fill-mode](#animation-fill-mode) | says what the element looks like before it starts and after it ends |
| [animation-play-state](#animation-play-state) | pauses it |

---

## @keyframes

Names a list of moments, and what an element looks like at each one.

```css
@keyframes warn {
    from, to { background-color: #5c4526; }
    50%      { background-color: #d9483f; }
}
```

Here's the gold card on its strip, sliding by `@keyframes slide` written three ways. Each clip starts when the pointer
reaches the strip:

<p><img src="../../../../images/css/reference/motion/animations/keyframes.webp" alt="A clip of a gold card on a dark strip, three times. From 0 to 220px: it slides across once. Only 50%: it slides out and back, because from and to are left out and use the card's own place. Four moments: it goes across and back twice in one play" width="570"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 36px;
    height: 24px;
    border-radius: 6px;
    background: #d9a93f;
}

.track:hover .card {
    animation-name: slide;
    animation-duration: 1.2s;
}

@keyframes slide {
    from { transform: translateX(0); }
    to   { transform: translateX(220px); }
}
```

</details>

- **Each moment is a percentage of one play.** `from` means `0%` and `to` means `100%`. Two moments with the same styles
  can share a line, with a comma between them.
- **Inside each moment, write ordinary properties.** `em` and `var()` work, using the element's own font size and
  variables. `!important` does nothing here.
- **If you leave a property out at `0%` or `100%`,** the animation starts or ends at the element's own value.
- **A property that can't change gradually,** such as `font-family`, jumps to the next value halfway between two moments.
  Each property's entry has an **Animates** line that says which it is.
- **If two stylesheets use the same name,** the one added last wins.

---

## animation

Sets all the everyday animation properties in one line: the keyframes, the time, the speed and the rest.

```css
.spinner {
    animation: spin 1s linear infinite;
}

.toast {
    animation: appear 0.3s ease-out both, leave 0.3s ease-in 3s forwards;
}
```

<p><img src="../../../../images/css/reference/motion/animations/shorthand.webp" alt="A clip of the gold card three times. slide 1.2s: it slides across once and jumps back. slide 0.6s ease-in-out infinite alternate: it glides back and forth without stopping. slide 1.2s steps(4) 0.5s both: after half a second it moves across in four jumps, and stays at the end" width="570"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 36px;
    height: 24px;
    border-radius: 6px;
    background: #d9a93f;
}

.track:hover .card {
    animation-name: slide;
    animation-duration: 1.2s;
}

@keyframes slide {
    from { transform: translateX(0); }
    to   { transform: translateX(220px); }
}
```

</details>

The spinner turns once a second, forever. The toast fades in, then three seconds later fades out again.

**Values**

Write the parts in any order, with spaces between them.

| Part | What it sets | Try |
|---|---|---|
| a name | [animation-name](#animation-name). Any word that isn't one of the others is read as the name | `animation: spin 1s` |
| the first time | [animation-duration](#animation-duration) | `animation: spin 1s` |
| the second time | [animation-delay](#animation-delay) | `animation: spin 1s 0.5s` |
| a number, or `infinite` | [animation-iteration-count](#animation-iteration-count) | `animation: spin 1s infinite` |
| a speed, such as `linear` or `steps(4, jump-end)` | [animation-timing-function](#animation-timing-function) | `animation: spin 1s linear` |
| a direction, such as `alternate` | [animation-direction](#animation-direction) | `animation: spin 1s alternate` |
| `forwards`, `backwards` or `both` | [animation-fill-mode](#animation-fill-mode) | `animation: spin 1s both` |
| `paused` or `running` | [animation-play-state](#animation-play-state) | `animation: spin 1s paused` |

**How it combines:**

- **A part you leave out goes back to its default,** so `animation: spin 1s` after `animation-delay: 2s` has no delay.
- **Commas make several animations at once.** If two of them change the same property, the later one in the list wins.

**Default:** each part's own · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-name

Chooses which `@keyframes` to play, by name.

```css
.badge {
    animation-name: pulse;
    animation-duration: 1s;
}
```

<p><img src="../../../../images/css/reference/motion/animations/name.webp" alt="A clip of the gold card three times. slide: it slides across. slide, glow: it slides and turns red halfway, both at once. slyde, a name with no keyframes: it doesn't move" width="570"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 36px;
    height: 24px;
    border-radius: 6px;
    background: #d9a93f;
}

.track:hover .card {
    animation-name: slide;
    animation-duration: 1.2s;
}

@keyframes slide {
    from { transform: translateX(0); }
    to   { transform: translateX(220px); }
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| a name | plays the `@keyframes` with that name | `animation-name: pulse` |
| several names, with commas | plays them all at once | `animation-name: pulse, spin` |
| `none` | plays nothing | `animation-name: none` |

**How it combines:** it needs an [animation-duration](#animation-duration), or there's nothing to see.

- **A name with no `@keyframes` does nothing,** without a warning.
- **An animation starts when its name is first given to the element.** Taking the name away and giving it back starts it
  again from the beginning. Changing its other settings doesn't.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-duration

Sets how long one play of the keyframes takes.

```css
.badge {
    animation-duration: 600ms;
}
```

<p><img src="../../../../images/css/reference/motion/animations/duration.webp" alt="A clip of the gold card three times, starting together. With 0.6s it's across first, with 1.2s it takes twice as long, and with 2.4s it's still on its way when the others have finished" width="570"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 36px;
    height: 24px;
    border-radius: 6px;
    background: #d9a93f;
}

.track:hover .card {
    animation-name: slide;
    animation-duration: 1.2s;
}

@keyframes slide {
    from { transform: translateX(0); }
    to   { transform: translateX(220px); }
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| a time in seconds | one play takes that long | `animation-duration: 1.5s` |
| a time in milliseconds | the same. `600ms` is `0.6s` | `animation-duration: 600ms` |
| `0s` | the animation doesn't move at all | `animation-duration: 0s` |

**How it combines:** it's the time for **one** play. With [animation-iteration-count](#animation-iteration-count): `3`,
a `1s` animation runs for three seconds. An animation that follows a
[timeline](#animation-timeline) doesn't use it.

**Default:** `0s` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-timing-function

Sets how the speed changes as the animation goes from one moment to the next.

The same slide with six timing functions, all started at once:

<p><img src="../../../../images/css/reference/motion/animations/timing.webp" alt="A clip of six cards sliding along their strips together. One moves at an even speed, one starts and ends slowly, one starts slowly, one ends slowly, one moves in four jumps and one goes past the end and comes back" width="570"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 36px;
    height: 24px;
    border-radius: 6px;
    background: #d9a93f;
}

.track:hover .card {
    animation-name: slide;
    animation-duration: 1.2s;
}

@keyframes slide {
    from { transform: translateX(0); }
    to   { transform: translateX(220px); }
}
```

</details>

```css
.door {
    animation: open 0.6s;
    animation-timing-function: ease-out;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `ease` | starts gently, speeds up, then slows down. This is what you get if you leave it out | `animation-timing-function: ease` |
| `linear` | keeps the same speed | `animation-timing-function: linear` |
| `ease-in` | starts slowly | `animation-timing-function: ease-in` |
| `ease-out` | ends slowly | `animation-timing-function: ease-out` |
| `ease-in-out` | starts and ends slowly | `animation-timing-function: ease-in-out` |
| `steps(4)` | moves in four jumps instead of smoothly. `step-start` and `step-end` make one jump | `animation-timing-function: steps(4)` |
| `cubic-bezier(…)` | your own curve, as four numbers. [cubic-bezier.com](https://cubic-bezier.com) draws one for you to copy | `animation-timing-function: cubic-bezier(0.3, 1.6, 0.6, 1)` |
| `steps()` with `jump-end` or `end` | each jump comes at the end of its share of the time, so the last value is only reached as the animation finishes. This is what `steps(4)` does | `animation-timing-function: steps(4, jump-end)` |
| `steps()` with `jump-start` or `start` | each jump comes at the start of its share, so the first one happens straight away | `animation-timing-function: steps(4, jump-start)` |
| `steps()` with `jump-both` | a jump at the very start and another at the very end | `animation-timing-function: steps(4, jump-both)` |
| `steps()` with `jump-none` | no jump at either end, so both the first and the last value are held for a while | `animation-timing-function: steps(4, jump-none)` |

**How it combines:** it works on each step between two moments. With `ease` and a `50%` moment, the card slows
down on its way to the middle, then speeds up again.

**Default:** `ease` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-delay

Sets how long to wait before the animation starts.

`0s`, then `0.6s`, which waits, then `-0.6s`, which starts halfway through:

<p><img src="../../../../images/css/reference/motion/animations/delay.webp" alt="A clip of three cards. The first slides straight away, the second waits before sliding, and the third starts in the middle of its strip" width="570"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 36px;
    height: 24px;
    border-radius: 6px;
    background: #d9a93f;
}

.track:hover .card {
    animation-name: slide;
    animation-duration: 1.2s;
}

@keyframes slide {
    from { transform: translateX(0); }
    to   { transform: translateX(220px); }
}
```

</details>

```css
.second-dot {
    animation-delay: 0.2s;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| a time | waits that long first | `animation-delay: 0.6s` |
| a negative time | starts straight away, already that far in. With a `1.2s` animation, `-0.6s` starts halfway | `animation-delay: -0.6s` |
| `0s` | starts straight away | `animation-delay: 0s` |

**How it combines:** what the element looks like while it waits is up to [animation-fill-mode](#animation-fill-mode). Give
several dots the same animation and delays `0.2s` apart, and they move one after another.

**Default:** `0s` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-iteration-count

Sets how many times the keyframes play.

Once, one and a half times, and `infinite`:

<p><img src="../../../../images/css/reference/motion/animations/count.webp" alt="A clip of three cards. The first slides across once and jumps back. The second slides across, starts again, and jumps back from halfway. The third keeps sliding over and over" width="570"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 36px;
    height: 24px;
    border-radius: 6px;
    background: #d9a93f;
}

.track:hover .card {
    animation-name: slide;
    animation-duration: 1.2s;
}

@keyframes slide {
    from { transform: translateX(0); }
    to   { transform: translateX(220px); }
}
```

</details>

```css
.bell {
    animation: ring 0.4s;
    animation-iteration-count: 3;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| a whole number | plays that many times | `animation-iteration-count: 3` |
| a number with a part | stops partway through its last play | `animation-iteration-count: 1.5` |
| `infinite` | plays for as long as the element has the animation | `animation-iteration-count: infinite` |

**How it combines:** after the last play, [animation-fill-mode](#animation-fill-mode) decides what the element looks
like.

**Default:** `1` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-direction

Plays the keyframes forwards, backwards, or one way and then the other.

<p><img src="../../../../images/css/reference/motion/animations/direction.webp" alt="A clip of four cards sliding over and over: left to right each time, right to left each time, there and back, and back and there" width="570"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 36px;
    height: 24px;
    border-radius: 6px;
    background: #d9a93f;
}

.track:hover .card {
    animation-name: slide;
    animation-duration: 1.2s;
}

@keyframes slide {
    from { transform: translateX(0); }
    to   { transform: translateX(220px); }
}
```

</details>

```css
.lantern {
    animation: swing 1.5s infinite;
    animation-direction: alternate;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | plays from `0%` to `100%` every time | `animation-direction: normal` |
| `reverse` | plays from `100%` to `0%` | `animation-direction: reverse` |
| `alternate` | forwards, then backwards, and so on | `animation-direction: alternate` |
| `alternate-reverse` | backwards first, then forwards | `animation-direction: alternate-reverse` |

**How it combines:** the two `alternate` values need an [animation-iteration-count](#animation-iteration-count) of `2` or
more to show, since one play only goes one way.

**Default:** `normal` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-fill-mode

Says what the element looks like before the animation starts and after it ends. Outside those times, it normally looks
as if there were no animation.

Here, the keyframes go from the middle of the strip to its right end, after a delay of half a second. The card's own
place is on the left:

<p><img src="../../../../images/css/reference/motion/animations/fill.webp" alt="A clip of four cards. With none, the card waits on the left, jumps to the middle, slides right and jumps back left. With forwards it stays on the right at the end. With backwards it waits in the middle. With both it waits in the middle and stays on the right" width="570"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

The card has this CSS, as well as the CSS in the label:

```css
.card {
    width: 36px;
    height: 24px;
    border-radius: 6px;
    background: #d9a93f;
}

.track:hover .card {
    animation-name: arrive;
    animation-duration: 1s;
    animation-delay: 0.5s;
}

@keyframes arrive {
    from { transform: translateX(110px); }
    to   { transform: translateX(220px); }
}
```

</details>

```css
.toast {
    animation: leave 0.3s 3s;
    animation-fill-mode: forwards;
}
```

**Values**

| Value | Before it starts (during the delay) | After it ends | Try |
|---|---|---|---|
| `none` | the element's own styles | the element's own styles | `animation-fill-mode: none` |
| `forwards` | the element's own styles | keeps the last moment | `animation-fill-mode: forwards` |
| `backwards` | takes the first moment | the element's own styles | `animation-fill-mode: backwards` |
| `both` | takes the first moment | keeps the last moment | `animation-fill-mode: both` |

**How it combines:** `backwards` only shows if there's an [animation-delay](#animation-delay), and `forwards` only if the
animation ends, so not with `infinite`.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-play-state

Pauses an animation, and carries on from the same place later.

A spinning card that stops while players point at the strip:

<p><img src="../../../../images/css/reference/motion/animations/paused.webp" alt="A clip of a card spinning until the pointer reaches the strip, when it stops where it is" width="570"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

The spinning card has this CSS:

```css
.card { width: 40px; height: 40px; border-radius: 6px; background: #d9a93f;
    animation-name: spin; animation-duration: 1.2s; animation-timing-function: linear; animation-iteration-count: infinite; }
.track:hover .card { animation-play-state: paused; }
@keyframes spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
```

</details>

```css
.spinner {
    animation: spin 1s linear infinite;
}

.spinner:hover {
    animation-play-state: paused;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `running` | the animation plays | `animation-play-state: running` |
| `paused` | it stops where it is, and carries on from there once it's `running` again | `animation-play-state: paused` |

**How it combines:** pausing isn't the same as taking the [animation-name](#animation-name) away, which starts it over
when the name comes back.

**Default:** `running` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## While an animation runs

- **It wins over your other styles for the properties it changes,** even ones marked `!important`. A web browser lets
  `!important` win, so this is different.
- **None of the animation properties can be animated** themselves, and none is inherited.

---

## animation-composition

Chooses whether an animation replaces the value the element already has, or adds to it.

```css
.card {
    width: 100px;
    animation: grow 1s infinite;
    animation-composition: add;
}

@keyframes grow {
    from { width: 0px; }
    to   { width: 20px; }
}
```

The card grows from `100px` to `120px`. With `replace`, it would shrink to nothing and grow to `20px`.

Here the same goes for a move. The card already has `transform: translateX(100px)`, and `slide` goes from `0` to `100px`:

<p><img src="../../../../images/css/reference/motion/animations/composition.webp" alt="A clip of the gold card twice. With replace, it jumps back to the start of the strip and slides to 100 pixels. With add, it slides from 100 pixels to 200, because the animation's move is added to the one it already had" width="570"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 36px;
    height: 24px;
    border-radius: 6px;
    background: #d9a93f;
}

.track:hover .card {
    animation-name: slide;
    animation-duration: 1.2s;
}

@keyframes slide {
    from { transform: translateX(0); }
    to   { transform: translateX(220px); }
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `replace` | uses the animation's value on its own | `animation-composition: replace` |
| `add` | puts the animation's value on top of the element's own | `animation-composition: add` |
| `accumulate` | the same as `add` | `animation-composition: accumulate` |

**How it combines:** numbers, lengths in pixels, colours and transforms can be added. Any other value is replaced,
whatever this says.

**Default:** `replace` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-timeline

Chooses what an animation follows. It usually runs by the clock, and it can follow scrolling instead: at its start when
a list is at the top, at its end when the list is at the bottom, and standing still when the player stops scrolling.

<p><img src="../../../../images/css/reference/motion/animations/scroll-timeline.webp" alt="A gold bar above a list of names grows as the list is scrolled down and shrinks as it is scrolled up" width="480"></p>

```css
@keyframes fade-in {
    from { opacity: 0; }
}

.quest {
    animation: fade-in linear both;
    animation-timeline: view();
}
```

Each quest in a scrolling list fades in as it comes into view. There's no time in the `animation` line, because the
scrolling decides how far it has got.

**Values**

| Value | The animation follows | Try |
|---|---|---|
| `auto` | the clock | `animation-timeline: auto` |
| `scroll()` | how far the nearest scrolling container is scrolled. `scroll(nearest)` says the same | `animation-timeline: scroll()` |
| `scroll(root)` | how far your app's whole page is scrolled | `animation-timeline: scroll(root)` |
| `scroll(self)` | how far this element itself is scrolled | `animation-timeline: scroll(self)` |
| `scroll()` with `x` or `y` | scrolling across, or up and down | `animation-timeline: scroll(x)` |
| `view()` | where this element is, on its way through the nearest scrolling container | `animation-timeline: view()` |
| `view()` with a length | the same, counting the container as that much shorter at both ends | `animation-timeline: view(20px)` |
| a name | the scrolling, or the element, that has been given that name | `animation-timeline: --list` |
| `none` | nothing, so it doesn't play | `animation-timeline: none` |

**How it combines:**

- **A timeline replaces the clock,** so [animation-duration](#animation-duration) and
  [animation-delay](#animation-delay) aren't used.
- **[animation-range](#animation-range) chooses which part of the scrolling it uses.**
- **[Scroll-driven animations](scroll-driven-animations.md) teaches this from the start,** including how to name a list's
  scrolling and follow it from an element outside the list.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-range

Chooses which part of the scrolling an animation is played over. Without it, an animation that follows `view()` is still
going until the element has completely left the list.

<p><img src="../../../../images/css/reference/motion/animations/view-timeline.webp" alt="Each name in a list slides in from the left and fades in as it scrolls into view" width="480"></p>

```css
.quest {
    animation: fade-in linear both;
    animation-timeline: view();
    animation-range: entry;
}
```

Each quest has finished fading in by the time all of it is on screen.

**Values**

| Value | The animation plays while the element | Try |
|---|---|---|
| `normal` | is anywhere in sight, the same as `cover` | `animation-range: normal` |
| `cover` | is anywhere in sight, from its first pixel to its last | `animation-range: cover` |
| `contain` | is wholly in sight | `animation-range: contain` |
| `entry` | is coming in | `animation-range: entry` |
| `exit` | is going out | `animation-range: exit` |
| `entry-crossing` | has its edge crossing the bottom of the list | `animation-range: entry-crossing` |
| `exit-crossing` | has its edge crossing the top of the list | `animation-range: exit-crossing` |
| two positions | is between them | `animation-range: entry 50% contain 50%` |
| two lengths or percentages, with `scroll()` | the list is scrolled between those | `animation-range: 0px 200px` |

**How it combines:**

- **It does nothing while the animation runs by the clock.** Set [animation-timeline](#animation-timeline) first.
- **It's a shorthand** for
  [animation-range-start and animation-range-end](scroll-driven-animations.md#animation-range-start-and-animation-range-end),
  which have each stage worked out in pixels.

**Default:** `normal` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-trigger

Says which **trigger** sets an animation off. A trigger is a moment in the scrolling, such as *all of this reward is on
screen*. Once it happens, the animation runs by the clock, for its usual time.

<p><img src="../../../../images/css/reference/motion/animations/animation-trigger.webp" alt="Names slide in as they become wholly visible in a list, and slide out again when scrolled away" width="480"></p>

```css
.item {
    timeline-trigger: --seen view() contain;
    animation: arrive 0.5s ease-out both;
    animation-trigger: --seen play-forwards play-backwards;
}
```

The first line makes the trigger and calls it `--seen`, as
[timeline-trigger](scroll-driven-animations.md#timeline-trigger) explains. The last says what to do with it: play
forwards when it comes on, and backwards when it goes off.

**Values**

Write the trigger's name, then what to do when it comes on, then what to do when it goes off.

| Action | What it does | Try |
|---|---|---|
| `play` | plays on from where it is | `animation-trigger: --seen play` |
| `play-forwards` | the same as `play` | `animation-trigger: --seen play-forwards` |
| `play-once` | plays the first time only | `animation-trigger: --seen play-once` |
| `play-backwards` | plays back towards the start | `animation-trigger: --seen play-forwards play-backwards` |
| `pause` | stops where it is | `animation-trigger: --seen play-forwards pause` |
| `reset` | goes back to the start and waits | `animation-trigger: --seen play-forwards reset` |
| `replay` | starts again from the beginning | `animation-trigger: --seen replay` |
| `none` | no trigger: the animation plays as usual | `animation-trigger: none` |

**How it combines:** it needs a [timeline-trigger](scroll-driven-animations.md#timeline-trigger) with the same name, on
this element or on one around it.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## Hear about an animation from Java

An element's `onAnimation` tells you when one of its animations starts, begins another play, or ends. Here, a message
removes itself once it has faded out:

```java
toast.onAnimation.connect(event -> {
    if (event.name().equals("leave") && event.phase() == AnimationPhase.END) toast.removeSelf();
});
```

`AnimationPhase` is `START`, `ITERATION` or `END`. An animation with `infinite` never ends.
