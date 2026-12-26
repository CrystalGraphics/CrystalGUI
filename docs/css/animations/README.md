---
title: "Animations: everything that moves"
description: What animations are for, which kind you need, 15 lessons that teach them, and ten guides that build buttons, cards, a game HUD and more.
sidebar_position: 1
kind: overview
---

# Animations: everything that moves

<!-- remake: python tools/studio/studio.py take css/animations/README, then python tools/studio/cut.py css/animations/README -->

An **animation** shows people what has just happened. Without one, a list is one way, and then it's another, and they have to work out what changed:

<p><img src="../../../images/css/animations/README/today.webp" alt="A clip of two lists called Today, side by side. Water the plants is ticked in both. On the left, without animations, everything jumps: a line appears through it, it's gone, the others are somewhere else, and there's a new one. On the right, the line is drawn through it, it slides away, the others close up, a ring fills from 3 to 4, and buy bread rises into place" width="866"></p>

Both do exactly the same. Only on the right can you *see* it.

---

## Why you'd want it

- **People see where things went.** A task that slides away was finished. One that's suddenly gone could be a mistake.
- **They know that it heard them.** A button that sinks under the pointer has answered before anything else has.
- **They look where you want them to.** On a page where everything's still, what moves gets seen first.
- **It feels like a finished thing,** as the best apps and games do. That's a good reason, too.

---

## Which kind do you need?

| You want | It's called | Its lesson |
|---|---|---|
| a change that glides instead of jumping | a **transition** | [Lesson 1: Transitions: glide from one look to another](core/01-transitions.md) |
| something moved, turned or bigger | a **transform** | [Lesson 2: Transforms: move, turn, grow and flip an element](core/02-transforms.md) |
| something that arrives, or goes | a transition with a look from before it came | [Lesson 4: Appear and leave: animate elements as they're added and removed](core/04-appear-and-leave.md) |
| something that moves by itself | an **animation**, drawn with **keyframes** | [Lesson 5: Keyframes: draw a movement that plays by itself](core/05-keyframes.md) |
| something that moves as people scroll | a **scroll animation** | [Lesson 8: Scroll animations: move things as people read](core/08-scroll-animations.md) |
| one view that becomes another | a **view transition** | [Lesson 9: View transitions: turn one view into another](core/09-view-transitions.md) |
| to pause, rewind or steer any of them from Java | the **Web Animations API** | [Lesson 10: Control animations from Java: pause, rewind and hear the end](core/10-control-animations.md) |
| a movement that only your Java knows the numbers for | the **Web Animations API**, with `animate()` | [Lesson 11: Make animations in Java: animate(), for when only Java knows where](core/11-make-animations.md) |
| something that follows a hand | a **`DrivenTimeline`** | [Lesson 13: Follow a drag: let people hold the movement](core/13-follow-a-drag.md) |
| a number that isn't CSS at all | an **`AnimatedValue`** | [Lesson 14: Animated values: move what CSS can't reach](core/14-animated-values.md) |

**You need to have finished [Introduction to CSS](../introduction/01-introduction-to-css.md).** After that, open any lesson you like: each has a small mod of its own. If you'd rather be told, read 1, 2, 4, 5 and 6 first.

---

## Coming from the web? You know this API already

**CrystalGUI has the Web Animations API, in Java.** If you've called `element.animate()` in a browser, you can call it here:

```js
// In a browser
const spin = card.animate(
    [{ transform: "rotate(0deg)" }, { transform: "rotate(360deg)" }],
    { duration: 800, easing: "ease-out" });
spin.onfinish = () => card.remove();
```

```java
// In CrystalGUI
Animation spin = card.animate(Arrays.asList(
        Keyframe.at(0).set("transform", "rotate(0deg)"), Keyframe.at(1).set("transform", "rotate(360deg)")),
        EffectTiming.of(800).easing("ease-out"));
spin.onFinish.connect(done -> card.removeSelf());
```

| | |
|---|---|
| **The same** | the CSS: `transition`, `@keyframes`, `@starting-style`, `scroll()`, `view()`, `@property`, view transitions. And the API: `play()`, `pause()`, `reverse()`, `currentTime`, `playbackRate`, `getAnimations()`, with the web's names |
| **Written another way** | a property is a method, `animation.currentTime(0)`. An event is a signal, `onFinish.connect(…)`. A promise is a `CompletionStage` |
| **Extra** | `spring()` as a timing function, sequences and groups, a movement that follows a drag, and elements that finish leaving before they're removed |

- **To make them with `animate()`:** [Lesson 11: Make animations in Java: animate(), for when only Java knows where](core/11-make-animations.md)
- **To pause, seek and reverse them:** [Lesson 10: Control animations from Java: pause, rewind and hear the end](core/10-control-animations.md)
- **To look something up:** [the whole API, class by class](../reference/motion/web-animations-api.md)
- **For the web's own guides:** [Web Animations API on MDN](https://developer.mozilla.org/en-US/docs/Web/API/Web_Animations_API)

---

## Start here

**Open the one you need.** Each lesson builds something of its own, from a small mod that's ready to copy. If you'd rather start with a thing than with an idea, such as buttons, cards or a health bar, go to [the ten guides](#make-something-for-your-app).

### Change smoothly

The four that nearly everybody needs. Each starts from something that jumps.

<table>
<tr>
<td width="50%" valign="top"><a href="core/01-transitions.md"><img src="../../../images/css/animations/lessons/01-transitions.webp" alt="A clip of a dark settings panel. Speakers folds open under the pointer" width="100%"></a><br><a href="core/01-transitions.md">Lesson 1: Transitions: glide from one look to another</a><br>Fold open a settings panel, and let a switch slide across.</td>
<td width="50%" valign="top"><a href="core/02-transforms.md"><img src="../../../images/css/animations/lessons/02-transforms.webp" alt="A clip of a flash card with a fox on it, turning over" width="100%"></a><br><a href="core/02-transforms.md">Lesson 2: Transforms: move, turn, grow and flip an element</a><br>Turn over a flash card, front to back.</td>
</tr>
<tr>
<td width="50%" valign="top"><a href="core/03-easing-and-springs.md"><img src="../../../images/css/animations/lessons/03-easing-and-springs.webp" alt="A clip of a round button whose menu springs open" width="100%"></a><br><a href="core/03-easing-and-springs.md">Lesson 3: Easing and springs: decide how a movement feels</a><br>Open a menu that springs from its button.</td>
<td width="50%" valign="top"><a href="core/04-appear-and-leave.md"><img src="../../../images/css/animations/lessons/04-appear-and-leave.webp" alt="A clip of notifications sliding in and stacking up" width="100%"></a><br><a href="core/04-appear-and-leave.md">Lesson 4: Appear and leave: animate elements as they're added and removed</a><br>Let notifications slide in, stack and go.</td>
</tr>
</table>

### Move on their own

For what nobody has to touch.

<table>
<tr>
<td width="50%" valign="top"><a href="core/05-keyframes.md"><img src="../../../images/css/animations/lessons/05-keyframes.webp" alt="A clip of a chat with a turning ring and three jumping dots" width="100%"></a><br><a href="core/05-keyframes.md">Lesson 5: Keyframes: draw a movement that plays by itself</a><br>Bring a chat to life: a loading ring, grey shapes and three dots.</td>
<td width="50%" valign="top"><a href="core/06-timing.md"><img src="../../../images/css/animations/lessons/06-timing.webp" alt="A clip of a leaderboard whose rows arrive from the bottom up" width="100%"></a><br><a href="core/06-timing.md">Lesson 6: Timing: decide when an animation starts, stops and what it leaves</a><br>Reveal a leaderboard row by row, the winner last.</td>
</tr>
<tr>
<td width="50%" valign="top"><a href="core/07-numbers-and-gradients.md"><img src="../../../images/css/animations/lessons/07-numbers-and-gradients.webp" alt="A clip of a number counting up to 212 as a yellow ring fills round it" width="100%"></a><br><a href="core/07-numbers-and-gradients.md">Lesson 7: Numbers and gradients: count up and fill a ring</a><br>Count up a year's reading, inside a ring that fills.</td>
<td width="50%"></td>
</tr>
</table>

### Move with the page

For scrolling, and for one view that turns into another.

<table>
<tr>
<td width="50%" valign="top"><a href="core/08-scroll-animations.md"><img src="../../../images/css/animations/lessons/08-scroll-animations.webp" alt="A clip of a page about a frozen harbour being scrolled" width="100%"></a><br><a href="core/08-scroll-animations.md">Lesson 8: Scroll animations: move things as people read</a><br>Let a harbour drift past, and cards rise, as people read.</td>
<td width="50%" valign="top"><a href="core/09-view-transitions.md"><img src="../../../images/css/animations/lessons/09-view-transitions.webp" alt="A clip of an album cover that grows out of a grid into its own page" width="100%"></a><br><a href="core/09-view-transitions.md">Lesson 9: View transitions: turn one view into another</a><br>Grow an album's cover into its own page.</td>
</tr>
</table>

### The Web Animations API

For your Java: hold a movement, make one, or put several together.

<table>
<tr>
<td width="50%" valign="top"><a href="core/10-control-animations.md"><img src="../../../images/css/animations/lessons/10-control-animations.webp" alt="A clip of a goal seen from above, with a bar that runs along" width="100%"></a><br><a href="core/10-control-animations.md">Lesson 10: Control animations from Java: pause, rewind and hear the end</a><br>Give a goal its replay, with a bar to drag.</td>
<td width="50%" valign="top"><a href="core/11-make-animations.md"><img src="../../../images/css/animations/lessons/11-make-animations.webp" alt="A clip of a ruby, a key and a map flying from a chest into a backpack" width="100%"></a><br><a href="core/11-make-animations.md">Lesson 11: Make animations in Java: animate(), for when only Java knows where</a><br>Throw treasure into a backpack.</td>
</tr>
<tr>
<td width="50%" valign="top"><a href="core/12-groups-and-sequences.md"><img src="../../../images/css/animations/lessons/12-groups-and-sequences.webp" alt="A clip of 2nd of 8 landing, and three numbers counting up" width="100%"></a><br><a href="core/12-groups-and-sequences.md">Lesson 12: Groups and sequences: play a whole scene as one</a><br>Play the end of a race, and let a press skip it.</td>
<td width="50%"></td>
</tr>
</table>

### Only in CrystalGUI

For what the web leaves to a library.

<table>
<tr>
<td width="50%" valign="top"><a href="core/13-follow-a-drag.md"><img src="../../../images/css/animations/lessons/13-follow-a-drag.webp" alt="A clip of a drawer being pulled up over a map" width="100%"></a><br><a href="core/13-follow-a-drag.md">Lesson 13: Follow a drag: let people hold the movement</a><br>Pull up a drawer, let go of it, or throw it.</td>
<td width="50%" valign="top"><a href="core/14-animated-values.md"><img src="../../../images/css/animations/lessons/14-animated-values.webp" alt="A clip of a green line bending from one shape into another" width="100%"></a><br><a href="core/14-animated-values.md">Lesson 14: Animated values: move what CSS can't reach</a><br>Bend a chart from a week into a year.</td>
</tr>
</table>

### When it goes wrong

For the day when nothing moves.

<table>
<tr>
<td width="50%" valign="top"><a href="core/15-mistakes.md"><img src="../../../images/css/animations/lessons/15-mistakes.webp" alt="A clip of a bakery's page, still on the left and moving on the right" width="100%"></a><br><a href="core/15-mistakes.md">Lesson 15: Mistakes: find out why it doesn't move, or stutters</a><br>Mend a page that's broken in six places.</td>
<td width="50%"></td>
</tr>
</table>

---

## Make something for your app

**These ten guides go straight to what you'd want in an app or a game.** Each one builds five things and puts them to work in something small and finished, and has the code of six more. They start easy: the first three need only a lesson or two, and the last three are for when you know most of them. You can open them in any order.

<table>
<tr>
<td width="50%" valign="top"><a href="guides/01-buttons.md"><img src="../../../images/css/animations/lessons/guide-01-buttons.webp" alt="A clip of a game menu whose Play button goes down like a key" width="100%"></a><br><a href="guides/01-buttons.md">Guide 1: Buttons</a><br>Keys that go down, arrows that nudge, a ripple, and one you have to hold.</td>
<td width="50%" valign="top"><a href="guides/02-loading.md"><img src="../../../images/css/animations/lessons/guide-02-loading.webp" alt="A clip of a button that shrinks to a turning ring and then to a green tick" width="100%"></a><br><a href="guides/02-loading.md">Guide 2: Loading</a><br>A logo, a running bar, a shimmer, real progress and a tick.</td>
</tr>
<tr>
<td width="50%" valign="top"><a href="guides/03-messages.md"><img src="../../../images/css/animations/lessons/guide-03-messages.webp" alt="A clip of six digits that are typed and turn green one after another" width="100%"></a><br><a href="guides/03-messages.md">Guide 3: Messages</a><br>From a small badge to a question that stops everything.</td>
<td width="50%" valign="top"><a href="guides/04-menus-and-tabs.md"><img src="../../../images/css/animations/lessons/guide-04-menus-and-tabs.webp" alt="A clip of a file manager whose photos slide in from the right" width="100%"></a><br><a href="guides/04-menus-and-tabs.md">Guide 4: Menus and tabs</a><br>A sidebar, a sliding line, tips, a menu with one light, and pages with a direction.</td>
</tr>
<tr>
<td width="50%" valign="top"><a href="guides/05-lists.md"><img src="../../../images/css/animations/lessons/guide-05-lists.webp" alt="A clip of a row that is carried to the top of a list" width="100%"></a><br><a href="guides/05-lists.md">Guide 5: Lists</a><br>Add, tick, filter, swipe and drag, and nothing ever jumps.</td>
<td width="50%" valign="top"><a href="guides/06-cards.md"><img src="../../../images/css/animations/lessons/guide-06-cards.webp" alt="A clip of a card with a bird that flies to the middle and leans towards the pointer" width="100%"></a><br><a href="guides/06-cards.md">Guide 6: Cards</a><br>Deal them, fan them out, lean them, flick through them and hold one up.</td>
</tr>
<tr>
<td width="50%" valign="top"><a href="guides/07-text.md"><img src="../../../images/css/animations/lessons/guide-07-text.webp" alt="A clip of an old woman on a pier whose words are typed letter by letter" width="100%"></a><br><a href="guides/07-text.md">Guide 7: Text</a><br>Words that rise, type themselves, roll like a counter, hum and shiver.</td>
<td width="50%" valign="top"><a href="guides/08-backgrounds.md"><img src="../../../images/css/animations/lessons/guide-08-backgrounds.webp" alt="A clip of Lisbon as its sky goes from day to night and its windows light up" width="100%"></a><br><a href="guides/08-backgrounds.md">Guide 8: Backgrounds</a><br>Drifting colours, layers with depth, rain, snow, and a day that turns into night.</td>
</tr>
<tr>
<td width="50%" valign="top"><a href="guides/09-game-hud.md"><img src="../../../images/css/animations/lessons/guide-09-game-hud.webp" alt="A clip of lightning that strikes a giant of ice, with numbers all over him" width="100%"></a><br><a href="guides/09-game-hud.md">Guide 9: Game HUD</a><br>Health bars, a cooldown, a button that catches fire, damage numbers and loot, for a boss fight.</td>
<td width="50%" valign="top"><a href="guides/10-gacha-pull.md"><img src="../../../images/css/animations/lessons/guide-10-gacha-pull.webp" alt="A clip of a black shadow in golden light, which turns into a horned spirit of ice" width="100%"></a><br><a href="guides/10-gacha-pull.md">Guide 10: A gacha pull</a><br>A comet, a shadow, a burst, stars that slam in and ten cards that catch fire.</td>
</tr>
</table>

---

## Find it by what's bothering you

| What you see | Go to |
|---|---|
| it's gone before it could fade | [Lesson 4: Appear and leave: animate elements as they're added and removed](core/04-appear-and-leave.md) |
| it jumps open, and never glides | [Lesson 1: Transitions: glide from one look to another](core/01-transitions.md#5-let-it-work-out-how-tall-auto-is) |
| it jumps back at the end | [Lesson 6: Timing: decide when an animation starts, stops and what it leaves](core/06-timing.md) |
| it only plays once | [Lesson 6: Timing: decide when an animation starts, stops and what it leaves](core/06-timing.md#9-take-the-class-off-when-its-over) |
| it moves too stiffly, or too softly | [Lesson 3: Easing and springs: decide how a movement feels](core/03-easing-and-springs.md) |
| three of them have to wait for each other | [Lesson 12: Groups and sequences: play a whole scene as one](core/12-groups-and-sequences.md) |
| nothing moves at all | [Lesson 15: Mistakes: find out why it doesn't move, or stutters](core/15-mistakes.md) |
| it stutters | [Lesson 15: Mistakes: find out why it doesn't move, or stutters](core/15-mistakes.md#6-take-the-load-off-the-bar) |

---

## The reference

When you know what you're looking for, and only need the exact answer:

| Page | What's in it |
|---|---|
| [Transitions](../reference/motion/transitions.md) | every part of `transition`, the timing functions and `spring()` |
| [Transforms](../reference/motion/transforms.md) | `translate`, `rotate`, `scale`, every function of `transform`, and 3D |
| [Animations](../reference/motion/animations.md) | `@keyframes`, every `animation` property, and hearing about them from Java |
| [Scroll-driven animations](../reference/motion/scroll-driven-animations.md) | timelines that follow a scroll, and triggers |
| [View transitions](../reference/motion/view-transitions.md) | names, types and their pseudo-elements |
| [Motion paths](../reference/motion/motion-paths.md) | moving something along a line you draw |
| [Web Animations API](../reference/motion/web-animations-api.md) | every class and method, and what's different from the web |
| [Animated values and timers](../reference/motion/animated-values-and-timers.md) | numbers that travel, and Java on every frame |

A drawing can move by itself, too, inside its own file. That's in [the SVG lessons](../../svg/core/18-animate-and-set.md).

---

## When not to

- **People do it all day.** A menu that takes half a second is lovely once, and slow for ever after. Keep it under `0.2s`.
- **Nothing happened.** If something moves that didn't change, people look for what they've missed.
- **They have to wait for it.** Let a press go through, or skip it.
- **Something moves already.** One movement that never ends is enough for a page.
