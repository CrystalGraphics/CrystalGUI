---
title: Control animations from Java
description: Start, hold, seek, reverse and cancel animations and transitions from Java, make animations from Java, and follow scrolling with them.
sidebar_position: 16
kind: task
---

# Control animations from Java

<!-- remake: python tools/studio/studio.py take css/reference/motion/animations-from-java -->

Every animation and transition on an element is an `Animation` object you can reach from Java. You can hold a spinner while
a dialog is open, jump a progress bar to a value, run a card backwards, or make an animation that CSS can't, such as one
whose end value you only know when the player clicks. They are the web's `Animation`, `CSSAnimation`, `CSSTransition`,
`element.animate()` and `element.getAnimations()`, with times in milliseconds as there.

Read [Animations](animations.md) and [Transitions](transitions.md) first. They say what an animation and a transition are.

---

## Find the animations on an element

```java
for (Animation each : card.getAnimations()) {
    System.out.println(each.origin() + " " + each.animationName() + " " + each.transitionProperty());
}
```

`getAnimations()` lists the transitions on the element, by property name, then its CSS animations in the order of
[animation-name](animations.md#animation-name), then those you made from Java. `getAnimations(true)` adds everything
inside it, and `document.getAnimations()` lists the whole document.

- **`origin()`** is `CSS_ANIMATION`, `CSS_TRANSITION` or `SCRIPT`.
- **`animationName()`** is the name of the `@keyframes` for a CSS animation, and `null` for the others.
- **`transitionProperty()`** is the property a transition changes, and `null` for the others.
- **An animation that is over** and shows nothing is not in the list. One that fills forwards stays until a later one
  takes its place (see [Keep one](#keep-one-after-it-is-replaced)).

---

## Hold it, seek it, run it backwards

```java
Animation spin = spinner.getAnimations().get(0);
spin.pause();                    // held where it is
spin.currentTime(250);           // to 250 ms in, still held
spin.play();                     // runs on from there
spin.playbackRate(2);            // twice as fast
spin.reverse();                  // and the other way, from where it is
spin.finish();                   // to the end (the start, if it runs backwards)
spin.cancel();                   // off the element: what it showed is gone
```

| Member | What it does |
|---|---|
| `play()` | runs it from where it is. If it was over, from the start. If it was cancelled, from the start, back on the element |
| `pause()` | holds it |
| `currentTime()` and `currentTime(ms)` | where it is, in milliseconds, with its delay counted. Setting it moves it and keeps it held or running |
| `playbackRate(rate)` | how fast time runs for it, and which way: negative runs it backwards. Not `0`: use `pause()` |
| `reverse()` | `playbackRate(-rate)`, then `play()` |
| `finish()` | to the end. An animation with `infinite` has none, and throws `IllegalStateException` |
| `cancel()` | takes it off the element and sends `onCancel` |
| `playState()` | `IDLE` (cancelled), `RUNNING`, `PAUSED` or `FINISHED` |
| `startTime()` | the clock reading it started at, or `null` while held or cancelled |
| `overallProgress()` | how far through its end it is, from `0` to `1`, or `null` when it has no end |

**An animation you control stays as you left it,** until the CSS stops asking for it:

- **After `play()` or `pause()`,** a change to [animation-play-state](animations.md#animation-play-state) does not move it
  again.
- **A cancelled CSS animation** stays cancelled while its rule still names it. Remove the name and add it back, or call `play()`.
- **A transition** keeps its own clock once you touch it. Played back to its start, it shows where it began and stays
  there until you `play()` or `cancel()` it.

---

## Know when it is over

```java
spin.onFinish.connect(a -> dialog.removeSelf());
spin.onCancel.connect(a -> log("cancelled"));
spin.finished().thenAccept(a -> next.play());       // a CompletionStage<Animation>
```

- **`onFinish`** fires when it reaches its end, or its start if it runs backwards. It fires again each time it plays and finishes.
- **`finished()`** completes when it finishes. If it plays again, there's a new one. A cancel fails it.
- **`ready()`** is already complete, as nothing here waits a frame before it takes effect.
- **`onRemove`** fires when it is [replaced](#keep-one-after-it-is-replaced).
- **`pending()`** is always `false`.

For `START`, `ITERATION` and `END` of CSS animations, see [Hear about an animation from Java](animations.md#hear-about-an-animation-from-java).

---

## Make an animation from Java

```java
Animation fade = card.animate(
        List.of(Keyframe.at(0).set("opacity", "0"), Keyframe.at(1).set("opacity", "1")),
        EffectTiming.of(300).easing(CgEasings.cubicBezier(0.2, 0, 0, 1)));
```

`animate` starts at once, and plays after the CSS animations, so it wins a property both change. Without a fill, it leaves
nothing behind when it ends.

A **`Keyframe`** is an offset and the values from then:

```java
Keyframe.at(0.5).set("transform", "scale(1.2)").easing(CgEasings.LINEAR).composite(Composite.ADD);
Keyframe.of().set("color", "gold");                              // no offset: spread evenly with the others that have none
Keyframe.at(1).set(StylePropertyRegistry.OPACITY, 1f);           // or a value of the property's own type
```

- **A value is CSS text,** for a property or a shorthand, or a typed value for a property. A name or value that isn't CSS
  throws `IllegalArgumentException`.
- **The first and last keyframes** are at `0` and `1` unless you say. Offsets can't go down.
- **A keyframe's `easing` and `composite`** are for the stretch from it to the next, as in
  [@keyframes](animations.md#a-moments-own-timing-function-and-composition).
- **A property a keyframe leaves out** takes the element's own value at the ends.

**`EffectTiming`** is immutable: each setter answers a changed copy.

| Setter | Means | Default |
|---|---|---|
| `EffectTiming.of(ms)` | one play of `ms` milliseconds | |
| `delay(ms)` | wait first. Can be negative | `0` |
| `endDelay(ms)` | counts as running this long after the last play: [animation-delay-end](animations.md#animation-delay-end) | `0` |
| `iterations(n)` | how many plays. `Double.POSITIVE_INFINITY` for ever | `1` |
| `iterationStart(n)` | start `n` plays in. `0.5` starts halfway through the first | `0` |
| `direction(d)` | `NORMAL`, `REVERSE`, `ALTERNATE`, `ALTERNATE_REVERSE` | `NORMAL` |
| `fill(f)` | `NONE`, `FORWARDS`, `BACKWARDS`, `BOTH` (`AUTO` is `NONE`) | `AUTO` |
| `easing(e)` | the easing of the whole play. Not a keyframe's | `linear` |

**The effect** can be changed while it plays:

```java
KeyframeEffect effect = fade.effect();
effect.updateTiming(effect.timing().duration(600));
effect.keyframes(List.of(Keyframe.at(0).set("opacity", "0.2"), Keyframe.at(1).set("opacity", "1")));
KeyframeEffect.Computed now = effect.computedTiming();       // endTime, activeDuration, localTime, progress, currentIteration
```

Changing a CSS animation's effect this way freezes what you changed: the CSS no longer sets it.

---

## Keep one after it is replaced

An animation that has finished and holds its last value (`fill: forwards`) goes away once a later animation holds every
property it changes. `replaceState()` says which: `ACTIVE`, `REMOVED` or `PERSISTED`, and `onRemove` fires. Two calls keep what
it did:

```java
fade.commitStyles();    // writes what it shows now as the element's own inline style, which outlasts the animation
fade.persist();         // keeps it, though a later one replaces it
```

---

## Follow scrolling

An animation follows the clock unless you give it a timeline:

```java
ScrollTimeline scroll = new ScrollTimeline(list, AnimationTimeline.Axis.BLOCK);
bar.animate(new KeyframeEffect(bar, grow, EffectTiming.of(1)), scroll);     // grows as the list scrolls

ViewTimeline seen = new ViewTimeline(card, AnimationTimeline.Axis.BLOCK, null, null);
Animation rise = card.animate(new KeyframeEffect(card, rise, EffectTiming.of(1)), seen);
rise.range(AnimationRange.parse("entry"));                 // only while it comes in
```

| Timeline | `currentTime()` | Also |
|---|---|---|
| `DocumentTimeline` | milliseconds since its origin: `new DocumentTimeline(500)` has zero at 500 ms | `duration()` is `null` |
| `ScrollTimeline(source, axis)` | how far `source` has scrolled, `0` to `100`, or `null` when it can't scroll | `duration()` is `100` |
| `ViewTimeline(subject, axis, insetStart, insetEnd)` | how far the subject is through the view, `0` to `100` | `startOffset()` and `endOffset()` are the scroll offsets in pixels |

`animation.rangeStart()` and `rangeEnd()` say what part of the timeline it uses, and `animation.range(...)` sets it. For a
timeline made in CSS, see [Scroll-driven animations](scroll-driven-animations.md).

---

## Start it when something scrolls into place

A `TimelineTrigger` plays an animation while a timeline is in a range:

```java
TimelineTrigger seen = new TimelineTrigger(new ViewTimeline(card, AnimationTimeline.Axis.BLOCK, null, null),
        AnimationRange.parse("contain"), AnimationRange.NORMAL);
Animation rise = card.animate(effect);
seen.addAnimation(rise, AnimationTrigger.Action.PLAY_FORWARDS, AnimationTrigger.Action.PAUSE);
```

The animation waits until the trigger first activates. The two actions are what it does when the trigger activates and
when it deactivates: `PLAY`, `PLAY_ONCE`, `PLAY_FORWARDS`, `PLAY_BACKWARDS`, `PAUSE`, `RESET`, `REPLAY` or `NONE`, as
[animation-trigger](animations.md#animation-trigger) has them. The third argument of the constructor is the range it stays
active in once it was, and `AnimationRange.NORMAL` means the range it activated in. `getAnimations()` lists what it plays,
and `removeAnimation(animation)` lets one go.

---

## Change `@keyframes` from Java

A stylesheet's `@keyframes` can be read and edited. A running animation follows at once:

```java
KeyframesRule pulse = sheet.keyframesRule("pulse");
pulse.appendRule("50% { transform: scale(1.2); animation-timing-function: ease-out; }");
pulse.findRule("50%").setProperty("opacity", "0.5");      // findRule is the last block with that key
pulse.deleteRule("100%");

sheet.insertKeyframes("@keyframes glow { from { opacity: 1 } to { opacity: 0.4 } }");
sheet.deleteKeyframes("glow");                            // the animations that name it stop
```

- **`keyText()`** is `50%`. `from` and `to` read as `0%` and `100%`.
- **`rules()`** lists the blocks in the order written, and `style()` a block's declarations as a copy.
- **A hot reload of the file** puts back what the file says.

---

## Check

- **You paused it and nothing moves:** that is `pause()`. `play()` runs it. A CSS rule that changes `animation-play-state` no
  longer starts it.
- **`finish()` throws:** the animation repeats for ever.
- **An animation you made is gone:** with no fill it is over and leaves nothing. Give it `fill(FORWARDS)`.
- **`getAnimations()` is empty on an element you just changed:** a style change reaches the animations when the next frame
  runs, so ask after it.
