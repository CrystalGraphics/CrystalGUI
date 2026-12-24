---
title: "Web Animations API: play, hold and steer animations from Java"
description: The browser's Web Animations API in Java. Every class and call, what each one does, and what's different from the web.
sidebar_position: 16
kind: reference
---

# Web Animations API: play, hold and steer animations from Java

<!-- remake: python tools/studio/studio.py take css/reference/motion/web-animations-api -->

**The Web Animations API lets your code play an animation, and control one that's already playing.** Browsers have it in JavaScript.
CrystalGUI has it in Java, with the same names. If you've called `element.animate()` in a browser, you can call it here:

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

<p><img src="../../../../images/css/reference/motion/web-animations-api/spin.webp" alt="A clip of a window with a gold card in it. The pointer presses the card, and it turns once all the way round, quickly at first and then slower, and disappears" width="640"></p>

**Every movement on an element is an `Animation`:** the ones that its CSS plays, the ones that its transitions make, and the ones
you make in Java. So the same calls hold, rewind and speed up all three.

**You may not need it.** If a movement always plays the same way when something happens, CSS and a class do it, as
[@keyframes](animations.md#keyframes) and [transition](transitions.md#transition) show. Use Java when only your code knows the
values, or when something has to pause, run backwards or jump to a moment.

The classes are in `com.crystalgui.style.animation`, and every time is in milliseconds.

| Section | What it's for |
|---|---|
| [animate()](#animate) | playing an animation from Java |
| [getAnimations() and getAnimation()](#getanimations-and-getanimation) | finding the ones that are playing |
| [Animation](#animation) | holding, rewinding and hearing from one of them |
| [Keyframe](#keyframe) | the values it goes through |
| [EffectTiming](#effecttiming) | how long, how often and which way |
| [KeyframeEffect](#keyframeeffect) | an animation's element, keyframes and timing together, to use again or change |
| [GroupEffect and SequenceEffect](#groupeffect-and-sequenceeffect) | several animations as one |
| [Timelines](#timelines) | following a scroll, a drag or a cutscene instead of the clock |
| [TimelineTrigger](#timelinetrigger) | starting one when something scrolls into view |
| [KeyframesRule](#keyframesrule) | changing a stylesheet's `@keyframes` |
| [What's different from the web](#whats-different-from-the-web) | what's written another way, what's extra, and what's missing |

---

## animate()

`element.animate(…)` plays an animation on that element and gives you its [Animation](#animation). There are five ways to call it:

| Call | When to use it |
|---|---|
| `count.animate(keyframes, 900)` | a list of keyframes, once, over `900` milliseconds |
| `count.animate(900, Keyframe.at(0).set("color", "gold"), Keyframe.at(1).set("color", "white"))` | the same, with no list to make |
| `count.animate(keyframes, EffectTiming.of(900).delay(200))` | when it also has a delay, a timing function, a fill or repeats |
| `bar.animate(effect)` | plays a [KeyframeEffect](#keyframeeffect) you've already made |
| `bar.animate(effect, timeline)` | the same, following a [timeline](#timelines) such as a scroll |

- **It starts with the next frame,** which is the next time CrystalGUI draws your page. Until then the element shows the first keyframe.
- **It can be called before the element is on the screen,** such as in your page's constructor. It waits, and starts when the element first appears. So do the calls you make on its `Animation` until then, such as `pause()` or `currentTime(500)`.
- **It plays on top of the element's CSS animations.** If both change the same property, this one wins.
- **It leaves nothing behind when it ends,** unless its [fill](#effecttiming) holds it.

---

## getAnimations() and getAnimation()

| Call | What it gives |
|---|---|
| `ball.getAnimations()` | the animations on that element, as a list |
| `pitch.getAnimations(true)` | those, and the ones on everything inside it, `::before` and `::after` included |
| `badge.getAnimations("::before")` | the ones on its `::before`. `"::after"` and `"::marker"` work too |
| `document().getAnimations()` | every animation in the app |
| `shadowRoot.getAnimations()` | the ones on everything in that [shadow tree](../../core/11-parts.md) |
| `ball.getAnimation("run")` | the one that plays `@keyframes run`. This one is CrystalGUI's own |

The list has the element's transitions first, by the name of the property they change. Next are its CSS animations, in the order
`animation-name` has them, then the ones from Java. One that's over and shows nothing isn't in it.

**`getAnimation("run")` never gives `null`.** If the element isn't playing `run`, you get an animation that does nothing, whatever you
call on it. If no stylesheet has a `@keyframes run`, the log says so once. Ask for it each time you need it, because the CSS can start
a new one with the same name.

---

## Animation

One movement, and everything you can do to it while it plays.

<p><img src="../../../../images/css/reference/motion/web-animations-api/control.webp" alt="A clip of a gold dot running along a track, with buttons under it. The pointer presses Pause and the dot stops, Play and it runs on, Reverse and it runs back the way it came, and Twice as fast and it speeds up" width="720"></p>

---

### Play and hold it

| Call | What it does |
|---|---|
| `play()` | runs it from where it is. If it was finished or cancelled, from its start. If it runs backwards, from its end |
| `pause()` | holds it where it is |
| `reverse()` | runs it the other way, from where it is |
| `finish()` | moves it to its end, or to its start if it runs backwards. One that repeats for ever has no end, so it throws `IllegalStateException` |
| `cancel()` | takes it off the element. Nothing that it showed stays |

`play()` and `pause()` take hold at the next frame, so everything you start together starts together.

**A CSS animation that you play or pause stays as you left it.** A change to
[animation-play-state](animations.md#animation-play-state) doesn't move it again. After `cancel()`, it stays off until you `play()`
it, or its name leaves the rule and comes back. **A transition that you touch** keeps its own time from then on: run it back to its start, and it
shows where it began until you `play()` or `cancel()` it.

---

### Move it, and change its speed

| Call | What it does |
|---|---|
| `currentTime()` | how many milliseconds into it you are, its delay included. `null` if it has never played, or was cancelled |
| `currentTime(1200)` | moves it to that moment. If it's paused, it stays paused there |
| `startTime()` | when it started, on the document's clock. `null` while it's paused, or waiting to start |
| `startTime(ms)` | runs it as if it had started then. `startTime(null)` holds it |
| `playbackRate()` | how fast it runs. `1` is normal |
| `playbackRate(2)` | runs it twice as fast, from where it is. A negative number runs it backwards. `0` throws `IllegalArgumentException`: use `pause()` |
| `updatePlaybackRate(2)` | the same from the next frame. Until then, `playbackRate()` gives the old speed |
| `overallProgress()` | how far through it is, from `0` to `1`. `null` if it repeats for ever |

**To line two animations up,** give the second one the first one's start: `ring.ready().thenRun(() -> glow.startTime(ring.startTime()))`.

---

### Ask what it is

| Call | What it gives |
|---|---|
| `playState()` | `PlayState.RUNNING`, `PAUSED`, `FINISHED`, or `IDLE` if it has never played or was cancelled |
| `pending()` | `true` while a play, a pause or a new speed waits for the next frame |
| `origin()` | `Origin.CSS_ANIMATION`, `CSS_TRANSITION` or `SCRIPT`, for one made in Java. CrystalGUI's own: the web has a class for each |
| `animationName()` | the name after `@keyframes`, or `null` if it isn't a CSS animation |
| `transitionProperty()` | the property that a transition changes, such as `opacity`, or `null` |
| `target()` | the element it's on |
| `id()`, `id("intro")` | a name of your own for it. CrystalGUI doesn't use it |
| `easing()` | the timing function of the whole animation, or `null` if it runs evenly. CrystalGUI's own |
| `onCompositor()` | `true` if the window itself is moving it, so it stays smooth when your page is busy. CrystalGUI's own |

---

### Hear from it

| Name | When |
|---|---|
| `onFinish` | each time it reaches its end, or its start if it runs backwards |
| `onCancel` | when it's cancelled, by you or because its CSS stopped asking for it |
| `onRemove` | when a later animation replaces it, as [below](#keep-what-it-shows) |
| `onUpdate` | once for each frame on which it has moved, and at its end. The web has this only as a proposal, on the effect |
| `finished()` | a `CompletionStage` that completes when it finishes. A cancel fails it, and playing it again makes a new one |
| `ready()` | a `CompletionStage` that completes when nothing is pending |

```java
fade.onFinish.connect(done -> note.removeSelf());                          // every time
fade.finished().thenAccept(done -> next.play());                           // once
run.onUpdate.connect(now -> bar.setValue((float) (now.currentTime() / 900)));   // run lasts 900 milliseconds
```

If an element only has to leave once it has faded,
[exitOnRemove](animations.md#let-an-element-finish-leaving) waits for you.

---

### Keep what it shows

An animation with a [fill](#effecttiming) goes on holding its last keyframe after it ends. When a later one holds all of the same
properties, the older one is **replaced**: it's taken off, and what it held goes too.

| Call | What it does |
|---|---|
| `commitStyles()` | writes what it shows now into the element's own style, so it stays without the animation |
| `persist()` | keeps the animation, even when a later one would replace it |
| `replaceState()` | `ReplaceState.ACTIVE`, `REMOVED` once it's replaced, or `PERSISTED` |

---

### Change what it plays

| Call | What it does |
|---|---|
| `new Animation(effect)` | makes one without playing it. It shows nothing until you `play()` it |
| `new Animation(effect, timeline)` | the same, on a [timeline](#timelines). `AnimationTimeline.AUTO` is the document's clock |
| `effect()` | what it plays: a [KeyframeEffect](#keyframeeffect) or a [GroupEffect](#groupeffect-and-sequenceeffect) |
| `effect(another)` | plays another `KeyframeEffect` from the moment it's at. It can be on another element |
| `timeline()`, `timeline(another)` | the timeline it follows |
| `range(AnimationRange.parse("entry"))` | the part of a scroll that it plays over, as [animation-range](animations.md#animation-range) has it |
| `rangeStart()`, `rangeEnd()` | the two ends of that part. Each is an `AnimationRange.Edge` |

---

## Keyframe

One moment of an animation, and the values at it.

```java
Keyframe.at(0).set("opacity", "0").set("transform", "translateY(8px)")
Keyframe.at(1).set("opacity", "1").set("transform", "translateY(0px)")
```

| Call | What it does |
|---|---|
| `Keyframe.at(0.5)` | halfway through. `0` is the start and `1` is the end |
| `Keyframe.at("50%")` | the same, as CSS writes it. `"from"` and `"to"` work too |
| `Keyframe.at("entry 50%")` | on a [ViewTimeline](#timelines): when half of the element has come into view |
| `Keyframe.of()` | no place of its own. It's spread evenly between its neighbours |
| `.set("transform", "scale(1.2)")` | a property and its value, as your CSS would write them. Shorthands work too |
| `.set("--hours", "212")` | a variable. It only changes gradually if [@property](../values/registered-variables.md#make-a-variable-change-gradually) gives it a type |
| `.set(StylePropertyRegistry.OPACITY, 0.5f)` | the same, with a Java value instead of text |
| `.easing("ease-in")` | the timing function from this keyframe to the next. It also takes a `CgEasing`, such as `CgEasings.EASE_IN` |
| `.composite(Composite.ADD)` | how its values join the element's own, for this keyframe only |
| `.offset(0.3)`, `.offset()` | changes or gives its place |

- **Leave a property out of the first or last keyframe,** and it starts or ends at the element's own value.
- **A property or a value that CSS doesn't have** throws `IllegalArgumentException`, which says what was wrong.

---

### Write the values a property at a time

`Keyframe.indexed()` is the web's other way to write keyframes: a list of values for each property. Each list is spread evenly from start to end:

```java
List<Keyframe> pop = Keyframe.indexed()
        .values("opacity", "1", "1", "0")
        .values("transform", "translateY(0px)", "translateY(-18px)")
        .build();
```

| Call | What it does |
|---|---|
| `.values("opacity", "1", "1", "0")` | one property's values. These three are at `0`, `0.5` and `1`. A single value is at the end |
| `.offsets(0.0, null, 0.8)` | places for the keyframes, in order. `null`, or one left out, is spread evenly |
| `.easings(CgEasings.EASE_IN, CgEasings.EASE_OUT)` | their timing functions, in order. If there are too few, they start again from the first |
| `.composites(Composite.ADD)` | how each joins the element's own value, repeated in the same way |
| `.build()` | the list of keyframes to give to `animate()` |

---

## EffectTiming

How an animation plays. Each call gives you a changed copy, so you can write them one after another: `EffectTiming.of(900).delay(200)`.

<p><img src="../../../../images/css/reference/motion/web-animations-api/timing.webp" alt="A clip of six tracks, each with a gold dot that starts at the same press. The first dot runs across and jumps back to its start. FORWARDS stays at the end. delay waits before it goes. iterations(2) runs across twice. ALTERNATE runs across and back. The last one eases into its stop" width="720"></p>

| Call | What it does | If you leave it out |
|---|---|---|
| `EffectTiming.of(900)` | one play takes `900` milliseconds | |
| `.duration(900)` | changes that | |
| `.delay(200)` | waits that long before it starts. `-200` starts it 200 milliseconds in | `0` |
| `.endDelay(200)` | waits that long after it ends, before it counts as finished | `0` |
| `.iterations(3)` | plays it three times. `Double.POSITIVE_INFINITY` never stops | `1` |
| `.iterationStart(0.5)` | starts partway in. `0.5` is halfway through the first play | `0` |
| `.direction(Direction.ALTERNATE)` | there and back. `NORMAL` always goes forwards, `REVERSE` backwards, and `ALTERNATE_REVERSE` back and there | `NORMAL` |
| `.fill(Fill.FORWARDS)` | holds the last keyframe after it ends. `BACKWARDS` shows the first one during the delay, `BOTH` does both, and `NONE` does neither | `AUTO`, which is the same as `NONE` |
| `.easing("ease-out")` | the timing function of the whole play. It also takes a `CgEasing` | `linear` |
| `endTime()` | how long all of that takes, delays included | |

`Direction` and `Fill` are inside `EffectTiming`: `EffectTiming.Direction.ALTERNATE`.

**A default is different from CSS.** An `animation` in CSS starts with `ease`. `animate()` starts with `linear`, as it does in a browser.

These two are CrystalGUI's own:

| Call | What it does |
|---|---|
| `EffectTiming.spring(CgSpringEasing.physics(1, 170, 26, 0))` | lasts as long as that spring takes to settle, so there's no duration to choose |
| `EffectTiming.of(panel, "--motion-move", "300ms ease-out")` | takes its duration, delay and timing function from a [theme's variable](../values/theme-variables.md), or from the last text if nothing sets it |

---

## KeyframeEffect

An element, its keyframes and its timing, together. Make one when you need to change an animation while it plays, use the same one
on another element, or put it in a [group](#groupeffect-and-sequenceeffect).

```java
KeyframeEffect rise = new KeyframeEffect(card, keyframes, EffectTiming.of(400));
Animation run = card.animate(rise);
rise.updateTiming(rise.timing().iterations(3));          // three plays, from now on
```

| Call | What it does |
|---|---|
| `new KeyframeEffect(card, keyframes, timing)` | makes one for that element |
| `new KeyframeEffect(card, "::after", keyframes, timing)` | the same, for its `::before`, `::after` or `::marker`. It has to have `content`, or playing it throws `IllegalStateException` |
| `new KeyframeEffect(rise)` | a copy. Changing it leaves the first one alone |
| `target()`, `target(another)` | the element it's for. A new one counts from its next play |
| `pseudoElement()`, `pseudoElement("::before")` | the same, for the pseudo-element |
| `keyframes()`, `keyframes(others)` | its keyframes. New ones take over at once, from the moment it's at |
| `timing()`, `updateTiming(timing)` | its timing. A change takes over at once |
| `composite()`, `composite(Composite.ADD)` | how its values join the element's own, as below |
| `iterationComposite()`, `iterationComposite(Composite.ACCUMULATE)` | makes each play carry on from the last one's end. With `REPLACE`, each starts again |
| `computedTiming()` | where it has got to, as below |
| `parent()` | the group it's in, or `null` |

---

### composite

What happens when the element already has a value of its own. Here, the CSS moves each dot `60px` along, and the animation moves it from `0px` to `120px`:

<p><img src="../../../../images/css/reference/motion/web-animations-api/composite.webp" alt="A clip of three tracks. Each dot rests a little way along. With REPLACE the dot jumps back to the start of the track and runs from there. With ADD and ACCUMULATE it runs on from where it rests" width="720"></p>

| Value | What it does |
|---|---|
| `Composite.REPLACE` | the animation's value is used, and the element's own is ignored |
| `Composite.ADD` | the two are added. A `transform` goes after the element's own, so both happen |
| `Composite.ACCUMULATE` | the numbers inside them are added. `scale(2)` and `scale(3)` make `scale(4)`, because `scale(1)` changes nothing |

---

### computedTiming()

| Name | What it is |
|---|---|
| `localTime()` | how far into the animation you are |
| `progress()` | how far through this play, from `0` to `1` |
| `currentIteration()` | which play it's on. The first is `0` |
| `activeDuration()` | how long all its plays take, without the delays |
| `endTime()` | the same with the delays |

`localTime()` is `null` until it plays, and `progress()` and `currentIteration()` until its delay is over. It's a `Computed`.

---

## GroupEffect and SequenceEffect

Several effects that play, pause, seek and reverse as one animation.

<p><img src="../../../../images/css/reference/motion/web-animations-api/together.webp" alt="A clip of two sets of three tracks. In the first, a GroupEffect, all three dots start together. In the second, a SequenceEffect, each dot starts when the one above it arrives" width="720"></p>

```java
SequenceEffect steps = new SequenceEffect(Arrays.asList(fadeOut, dropIn, turnGold), EffectTiming.auto());
Animation all = new Animation(steps);
all.play();
```

| Kind | What its effects do |
|---|---|
| `new GroupEffect(effects, timing)` | start together, each after its own `delay` |
| `new SequenceEffect(effects, timing)` | play one after another. A negative `delay` starts one before the last has ended |

Either can hold the other. `EffectTiming.auto()` lasts as long as the effects need.

| Call | What it does |
|---|---|
| `children()` | the effects in it, in order |
| `firstChild()`, `lastChild()` | one of them, or `null` if it's empty |
| `append(effect)`, `prepend(effect)` | adds at the end or the start, even while it plays |
| `timing()`, `updateTiming(timing)` | the group's own timing. A `delay` moves everything in it, and `iterations(2)` plays it all twice |

- **An effect that has to hold its end needs its own `fill`.** The group's `fill` only holds the ones that end with it.
- **A `spring()` as a group's easing** takes everything in it past its end and back, so an effect that ends with the group needs its own `fill` too.
- **`getAnimations()` on any of the elements** gives the one animation, so pausing it there pauses them all.

The web has these as a proposal, and most browsers don't have them yet.

---

## Timelines

A timeline says how far along an animation is. The usual one is the document's clock. These follow something else, so the animation's
own duration only has to be more than `0`:

| Timeline | It follows | On the web |
|---|---|---|
| `document().timeline()` | the clock, in milliseconds | `document.timeline` |
| `new ScrollTimeline(list, Axis.BLOCK)` | how far `list` has scrolled | the same |
| `new ViewTimeline(card, Axis.BLOCK, null, null)` | how far `card` is through what players can see | the same |
| `new DrivenTimeline(drawer)` | a number that your Java sets, such as a drag | CrystalGUI's own |
| `new SequenceTimeline(hud, player)` | a CrystalGraphics cutscene | CrystalGUI's own |

```java
ScrollTimeline scrolled = new ScrollTimeline(list, AnimationTimeline.Axis.BLOCK);
bar.animate(new KeyframeEffect(bar, keyframes, EffectTiming.of(1)), scrolled);
```

`Axis.BLOCK` and `Axis.Y` are down, and `Axis.INLINE` and `Axis.X` are across. Every timeline has these two:

| Call | What it gives |
|---|---|
| `currentTime()` | where it is: milliseconds for a clock, and `0` to `100` for the others. `null` while a list has nothing to scroll |
| `duration()` | `100`, or `null` for a clock, which never ends |

---

### DocumentTimeline

The clock that everything in your app runs on, transitions included. Slow it down, and the whole app is in slow motion, which helps when you're looking for
what's wrong with an animation.

| Call | What it does |
|---|---|
| `playbackRate(0.25)`, `playbackRate()` | runs the whole app's animations at a quarter speed. CrystalGUI's own |
| `pause()`, `play()`, `paused()` | holds all of them, and lets them go. CrystalGUI's own |
| `new DocumentTimeline(500)` | a clock of your own that's 500 milliseconds behind. `pause()` and `playbackRate()` do nothing on this one |

---

### ScrollTimeline and ViewTimeline

| Call | What it gives |
|---|---|
| `source()` | the list that a `ScrollTimeline` follows |
| `subject()` | the element that a `ViewTimeline` follows |
| `axis()` | the direction |
| `startOffset()`, `endOffset()` | for a `ViewTimeline`, how far the list has scrolled when the element starts to come in, and when it has left |

A `ViewTimeline`'s last two arguments pull in the edges of what counts as visible, as `view-timeline-inset` does. `null` leaves
them alone. [Scroll-driven animations](scroll-driven-animations.md) has the same in CSS.

---

### DrivenTimeline

A number from `0` to `1` that your Java moves. Your `@keyframes` say what it looks like at each point. Here, it's how far a drawer is open:

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/throw.webp" alt="A clip of a drawer at the bottom of a map. The pointer pulls it up a little and lets go while it's still moving, and the drawer carries on to the top by itself" width="420"></p>

| Call | What it does |
|---|---|
| `DrivenTimeline.publish(sidebar, "--drawer", open)` | gives it a name, so `animation-timeline: --drawer` works on `sidebar` and everything inside it. `null` takes the name away |
| `DrivenTimeline.published(sidebar, "--drawer")` | the timeline with that name on that element, or `null` |
| `open.followDrag(grip, Axis.Y, -320)` | lets players drag `grip`. `320` pixels up are the whole way. Let go, and it springs to the nearer end, or on in the direction it was thrown. It gives back a `Connection`, whose `disconnect()` stops it |
| `open.follow(0.4f)` | puts it exactly there, for a drag you work out yourself |
| `open.release(1, speed)` | springs it to `1`, starting at that speed. `1` is the whole way in a second. So for a drag, divide the pixels a second by the pixels of the whole way: `900` pixels a second in a `300px` drawer is `3` |
| `open.animateTo(1, 0.3, CgEasings.EASE_OUT)` | takes it there in `0.3` seconds. This one is in seconds |
| `open.animateTo(1, AnimatedValue.SPRING)` | springs it there, keeping any speed it already has |
| `open.at()` | where it is |
| `open.progress()` | the [AnimatedValue](animated-values-and-timers.md#animatedvalue) underneath |

A press on `grip` that doesn't move is still a click, so it can be a button too.

---

### SequenceTimeline

Keeps your UI's animations in time with a CrystalGraphics cutscene or skill. When that pauses, slows down or jumps, they do too.

```java
SequenceTimeline cue = new SequenceTimeline(hud, player);
cue.follow(new Animation(subtitles));
```

`player` is the `CgSequencePlayer` you got when you
[played the sequence](../../../../CrystalGraphics/docs/vfx/sequences.md#playing-a-sequence). `hud` is any element of your UI that's on the screen.

<!-- remake: ./gradlew :gl-debug-harness:runHarness --args="--mode=cgui-sequence-hud --seconds=8 --width=960 --height=540" -Dcrystalgraphics.harness.fixedDelta=0.0166667 -Dcrystalgui.harness.sequenceHud.capture=true -->

<p><img src="../../../../images/css/reference/motion/sequence-hud/sequence-hud.webp" alt="A clip of a dark game screen with a sequence's time in the corner. A banner drops in at the top and two subtitles appear one after the other. At 3.5 seconds the sequence jumps back to 1 second, and the screen goes back with it" width="720"></p>

| Call | What it does |
|---|---|
| `new SequenceTimeline(hud, () -> seconds)` | follows any clock of yours, such as a replay's |
| `follow(animation)` | holds that animation, and moves it to the sequence's time on each frame |
| `unfollow(animation)` | lets it go, held where it was |
| `following()` | the ones it's moving |

---

## TimelineTrigger

Plays an animation when a timeline reaches some part of it. [animation-trigger](animations.md#animation-trigger) does the same in CSS. Here, each
card slides in once all of it has scrolled into view:

<p><img src="../../../../images/css/reference/motion/web-animations-api/trigger.webp" alt="A clip of a list of games being scrolled. As soon as the whole of a card is in view, it slides in from the left and stays there" width="420"></p>

```java
Animation arrive = card.animate(keyframes, EffectTiming.of(400));

TimelineTrigger seen = new TimelineTrigger(new ViewTimeline(card, AnimationTimeline.Axis.BLOCK, null, null),
        AnimationRange.parse("contain"), AnimationRange.NORMAL);
seen.addAnimation(arrive, AnimationTrigger.Action.PLAY_ONCE, AnimationTrigger.Action.NONE);
```

It switches on when the timeline is in the first range. It stays on until the timeline leaves the second one, and
`AnimationRange.NORMAL` there means *the same as the first*.

| Call | What it does |
|---|---|
| `addAnimation(arrive, in, out)` | `arrive`, an `Animation`, does `in` when the trigger switches on, and `out` when it switches off. Until it first switches on, it's held |
| `removeAnimation(arrive)` | lets it go |
| `getAnimations()` | the ones it plays |
| `source()`, `activationRange()`, `activeRange()` | what you made it with |

| `Action` | What the animation does |
|---|---|
| `PLAY` | plays, from its start if it had finished |
| `PLAY_FORWARDS`, `PLAY_BACKWARDS` | plays that way, from where it is |
| `PLAY_ONCE` | plays the first time, and never again |
| `REPLAY` | plays from its start every time |
| `PAUSE` | stops where it is |
| `RESET` | goes back to its start and waits there |
| `NONE` | carries on as it was |

The names that `AnimationRange.parse` takes are the ones in [animation-range](animations.md#animation-range). In Java, each is
a `Phase`: `COVER`, `CONTAIN`, `ENTRY`, `EXIT`, `ENTRY_CROSSING` and `EXIT_CROSSING`.

---

## KeyframesRule

A stylesheet's `@keyframes`, which you can change while your app runs. Every animation that plays it changes at once, without starting again.
Here, three lights blink in gold until a press turns their first keyframe red:

<p><img src="../../../../images/css/reference/motion/web-animations-api/recolour.webp" alt="A clip of three round lights blinking gold together. The pointer presses Alert, and all three carry on blinking, in red" width="420"></p>

```java
StyleSheetRegistry.of("mymod:quests")
        .keyframesRule("blink").findRule("from").setProperty("background-color", "#ff4b4b");
```

`"mymod:quests"` is the name you gave `.sheet(…)`.

| Call | What it does |
|---|---|
| `name()` | the name after `@keyframes` |
| `rules()` | its keyframes, in order |
| `findRule("50%")` | one of them, or `null`. `"from"` and `"to"` work too |
| `appendRule("50% { opacity: 0.5; }")` | adds one |
| `deleteRule("50%")` | removes one |
| `cssText()` | all of it, as CSS |

Each keyframe has these:

| Call | What it does |
|---|---|
| `keyText()`, `keyText("30%")` | its place |
| `style()` | its properties and values |
| `setProperty("opacity", "0.5")`, `removeProperty("opacity")` | changes one of them |

The stylesheet can also add a whole one with `insertKeyframes("@keyframes glow { … }")`, and remove one with `deleteKeyframes("glow")`.
Your changes last until the file is read again, such as when you save it while the game is running.

---

## What's different from the web

**Written another way:**

| On the web | Here |
|---|---|
| `animation.currentTime = 0` | `animation.currentTime(0)`. Reading it is `animation.currentTime()` |
| `await animation.finished` | `animation.finished().thenAccept(done -> …)` |
| `animation.onfinish = event => …` | `animation.onFinish.connect(done -> …)`. You get the `Animation`, which has the event's `currentTime` |
| `{ transform: "scale(2)", offset: 0.5 }` | `Keyframe.at(0.5).set("transform", "scale(2)")` |
| `{ duration: 900, fill: "forwards" }` | `EffectTiming.of(900).fill(EffectTiming.Fill.FORWARDS)` |
| `id`, `timeline` and `rangeStart` among `animate()`'s options | `animate(…).id("intro")`, `animate(effect, timeline)` and `.range(…)` |
| `backgroundColor` | `background-color`, as in your CSS |

**CrystalGUI's own,** so other guides won't have them: `getAnimation(name)`, `animate(ms, keyframes…)`, `origin()`, `easing()` and `onCompositor()` on an
animation, `EffectTiming.spring`, timing from a theme's variable, `DrivenTimeline`, `SequenceTimeline`, and pausing or slowing the whole document.

**Not here,** all from the web's newer proposal: moving an effect in or out of a group with `before()`, `after()`, `replace()` and `remove()`, `clone()`, a
`playbackRate` inside the timing, and `timeline.play(effect)`. To copy a `KeyframeEffect`, write `new KeyframeEffect(effect)`.

For the ideas behind it, [MDN's guide to the Web Animations API](https://developer.mozilla.org/en-US/docs/Web/API/Web_Animations_API)
works here too, once you write its JavaScript as the first table shows.

**Used in:** the lessons on animations: [Lesson 10](../../animations/core/10-control-animations.md) steers one, [Lesson 11](../../animations/core/11-make-animations.md)
makes one, [Lesson 12](../../animations/core/12-groups-and-sequences.md) plays several as one, and [Lesson 13](../../animations/core/13-follow-a-drag.md) follows a drag.
