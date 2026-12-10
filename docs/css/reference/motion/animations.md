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
<summary>The rest of the CSS in the clips on this page</summary>

Each card is a plain element inside `.track`, the dark strip. The clips are started by pointing at the strip, so the
rule that gives a card its animation begins with `.track:hover`. The cards that move along the strip have this CSS:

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

**The six cards in the first clip** have this CSS instead, one class each from `a` to `f`:

```css
.card { width: 44px; height: 44px; border-radius: 8px; background: #d9a93f; }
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

**The clip about `animation-fill-mode`** has this:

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

**The spinning card in the last clip** has this:

```css
.card { width: 40px; height: 40px; border-radius: 6px; background: #d9a93f;
    animation-name: spin; animation-duration: 1.2s; animation-timing-function: linear; animation-iteration-count: infinite; }
.track:hover .card { animation-play-state: paused; }
@keyframes spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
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

Sets the eight properties below at once, in one line.

```css
.spinner {
    animation: spin 1s linear infinite;
}

.toast {
    animation: appear 0.3s ease-out both, leave 0.3s ease-in 3s forwards;
}
```

**Write the parts in any order, with spaces between them.** The first time is the duration and the second is the delay.
A number on its own is how many times to play. Anything that isn't one of these words is read as the keyframes' name.
A part you leave out gets its default value.

**To play several animations at once, separate them with commas.** If two of them change the same property, the later
one in the list wins.

---

## animation-name

Chooses which `@keyframes` to play, by name.

```css
.badge {
    animation-name: pulse;
    animation-duration: 1s;
}
```

**Values:** a name, or `none`, which is what you get if you leave it out. Several names with commas play together.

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

**Values:** a time in seconds (`s`) or milliseconds (`ms`). **The default is `0s`,** so an animation with no duration
doesn't move at all.

**Default:** `0s` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-timing-function

Sets how the speed changes as the animation goes from one moment to the next.

The same slide with six timing functions, all started at once:

<p><img src="../../../../images/css/reference/motion/animations/timing.webp" alt="A clip of six cards sliding along their strips together. One moves at an even speed, one starts and ends slowly, one starts slowly, one ends slowly, one moves in four jumps and one goes past the end and comes back" width="570"></p>

| Value | What it does | Try |
|---|---|---|
| `ease` | starts gently, speeds up, then slows down. This is what you get if you leave it out | `animation-timing-function: ease` |
| `linear` | keeps the same speed | `animation-timing-function: linear` |
| `ease-in` | starts slowly | `animation-timing-function: ease-in` |
| `ease-out` | ends slowly | `animation-timing-function: ease-out` |
| `ease-in-out` | starts and ends slowly | `animation-timing-function: ease-in-out` |
| `steps(4)` | moves in four jumps instead of smoothly. `step-start` and `step-end` make one jump | `animation-timing-function: steps(4)` |
| `cubic-bezier(…)` | your own curve, as four numbers. [cubic-bezier.com](https://cubic-bezier.com) draws one for you to copy | `animation-timing-function: cubic-bezier(0.3, 1.6, 0.6, 1)` |

**It works on each step between two moments,** not on the whole play. With `ease` and a `50%` moment, the card slows
down on its way to the middle, then speeds up again.

**Default:** `ease` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-delay

Sets how long to wait before the animation starts.

`0s`, then `0.6s`, which waits, then `-0.6s`, which starts halfway through:

<p><img src="../../../../images/css/reference/motion/animations/delay.webp" alt="A clip of three cards. The first slides straight away, the second waits before sliding, and the third starts in the middle of its strip" width="570"></p>

```css
.second-dot {
    animation-delay: 0.2s;
}
```

**Values:** a time in `s` or `ms`. **A negative time starts the animation partway through,** which is handy for making
several dots move one after another.

**Default:** `0s` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-iteration-count

Sets how many times the keyframes play.

Once, one and a half times, and `infinite`:

<p><img src="../../../../images/css/reference/motion/animations/count.webp" alt="A clip of three cards. The first slides across once and jumps back. The second slides across, starts again, and jumps back from halfway. The third keeps sliding over and over" width="570"></p>

**Values:** a number, such as `1`, `3` or `1.5`, or `infinite`.

**Default:** `1` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-direction

Plays the keyframes forwards, backwards, or one way and then the other.

<p><img src="../../../../images/css/reference/motion/animations/direction.webp" alt="A clip of four cards sliding over and over: left to right each time, right to left each time, there and back, and back and there" width="570"></p>

| Value | What it does | Try |
|---|---|---|
| `normal` | plays from `0%` to `100%` every time | `animation-direction: normal` |
| `reverse` | plays from `100%` to `0%` | `animation-direction: reverse` |
| `alternate` | forwards, then backwards, and so on | `animation-direction: alternate` |
| `alternate-reverse` | backwards first, then forwards | `animation-direction: alternate-reverse` |

**Default:** `normal` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-fill-mode

Says what the element looks like before the animation starts and after it ends. Outside those times, it normally looks
as if there were no animation.

Here, the keyframes go from the middle of the strip to its right end, after a delay of half a second. The card's own
place is on the left:

<p><img src="../../../../images/css/reference/motion/animations/fill.webp" alt="A clip of four cards. With none, the card waits on the left, jumps to the middle, slides right and jumps back left. With forwards it stays on the right at the end. With backwards it waits in the middle. With both it waits in the middle and stays on the right" width="570"></p>

| Value | Before it starts (during the delay) | After it ends | Try |
|---|---|---|---|
| `none` | the element's own styles | the element's own styles | `animation-fill-mode: none` |
| `forwards` | the element's own styles | keeps the last moment | `animation-fill-mode: forwards` |
| `backwards` | takes the first moment | the element's own styles | `animation-fill-mode: backwards` |
| `both` | takes the first moment | keeps the last moment | `animation-fill-mode: both` |

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## animation-play-state

Pauses an animation, and carries on from the same place later.

A spinning card that stops while players point at the strip:

<p><img src="../../../../images/css/reference/motion/animations/paused.webp" alt="A clip of a card spinning until the pointer reaches the strip, when it stops where it is" width="570"></p>

```css
.spinner {
    animation: spin 1s linear infinite;
}

.spinner:hover {
    animation-play-state: paused;
}
```

**Values:** `running` or `paused`.

**Default:** `running` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## While an animation runs

- **It wins over your other styles for the properties it changes,** even ones marked `!important`. A web browser lets
  `!important` win, so this is different.
- **None of the animation properties can be animated** themselves, and none is inherited.

---

## animation-composition

Whether an animation replaces what the element already has, or adds to it:

| Value | What it does | Try |
|---|---|---|
| `replace` | uses the animation's value. This is the default | `animation-composition: replace` |
| `add` or `accumulate` | puts the animation's value on top of the element's own | `animation-composition: add` |

With `.card { width: 100px; }` and an animation from `width: 0` to `width: 20px`, `add` goes from 100px to 120px.
Numbers, lengths in pixels, colours and transforms can be added. Anything else is replaced.

---

## animation-timeline

An animation usually runs by the clock. It can follow scrolling instead: it's at its start when the list is at the
top, and at its end when it's at the bottom. Stop scrolling and it stops.

| Value | The animation follows | Try |
|---|---|---|
| `auto` | the clock. This is the default | `animation-timeline: auto` |
| `scroll()` | how far the nearest scrolling container is scrolled | `animation-timeline: scroll()` |
| `view()` | where this element is as it crosses the nearest scrolling container | `animation-timeline: view()` |
| A name | the `scroll-timeline` or `view-timeline` with that name | `animation-timeline: --list` |
| `none` | nothing, so it doesn't play | `animation-timeline: none` |

`scroll()` can take `root` or `self`, and `x` or `y`, such as `scroll(root y)`. `view()` can take `x` or `y`, and how
much to take off each end of the container, such as `view(20px)`.

**`animation-duration` and `animation-delay` aren't used.** Write `animation: grow linear both` and leave the time out.

### Name a timeline

`scroll-timeline: --list` on a scrolling element names its scrolling. An element's animation can follow a name on
itself or on an element around it. To follow one that isn't around it, such as a bar above the list, put
`timeline-scope: --list` on an element around both:

```css
.scene { timeline-scope: --list; }
.list  { scroll-timeline: --list; }

@keyframes fill { from { transform: scaleX(0); } }
.bar {
    transform-origin: left;
    animation: fill linear both;
    animation-timeline: --list;
}
```

<p><img src="../../../../images/css/reference/motion/animations/scroll-timeline.webp" alt="A gold bar above a list of names grows as the list is scrolled down and shrinks as it is scrolled up" width="480"></p>

`view-timeline: --card` names where an element is as it crosses its container, in the same way.

### animation-range

Which part of the crossing the animation runs over:

| Value | The animation runs while the element | Try |
|---|---|---|
| `cover` | is anywhere in sight, from its first pixel to its last. This is the default | `animation-range: cover` |
| `contain` | is wholly in sight | `animation-range: contain` |
| `entry` | is coming in | `animation-range: entry` |
| `exit` | is going out | `animation-range: exit` |
| two positions | between them | `animation-range: entry 50% contain 50%` |

With `scroll()`, give two lengths or percentages of the whole scroll, such as `animation-range: 0 200px`.

<p><img src="../../../../images/css/reference/motion/animations/view-timeline.webp" alt="Each name in a list slides in from the left and fades in as it scrolls into view" width="480"></p>

---

## animation-trigger

A **trigger** starts an animation when something comes into view, and then lets it run by the clock:

```css
.item {
    timeline-trigger: --seen view() contain;
    animation: arrive 0.5s ease-out both;
    animation-trigger: --seen play-forwards play-backwards;
}
```

`timeline-trigger` has a name, what to watch and the [range](#animation-range) that sets it off. `animation-trigger`
has that name, what to do when the element comes into the range, and what to do when it leaves:

<p><img src="../../../../images/css/reference/motion/animations/animation-trigger.webp" alt="Names slide in as they become wholly visible in a list, and slide out again when scrolled away" width="480"></p>

| Action | What it does |
|---|---|
| `play` or `play-forwards` | plays on from where it is |
| `play-once` | plays the first time only |
| `play-backwards` | plays back towards the start |
| `pause` | stops where it is |
| `reset` | goes back to the start and waits |
| `replay` | starts again from the beginning |

A range after a `/`, such as `view() contain / cover`, keeps the trigger on until the element leaves that wider range.

---

## Hear about an animation from Java

An element's `onAnimation` tells you when one of its animations starts, begins another play, or ends. Here, a message
removes itself once it has faded out:

```java
toast.onAnimation.connect(event -> {
    if (event.name().equals("leave") && event.phase() == AnimationPhase.END) toast.remove();
});
```

`AnimationPhase` is `START`, `ITERATION` or `END`. An animation with `infinite` never ends.
