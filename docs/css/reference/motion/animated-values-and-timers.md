---
title: "Animated values and timers: move a number, or run Java on every frame"
description: AnimatedValue glides or springs a number that isn't CSS, and the frame scheduler runs your Java on each frame, once later, or again and again.
sidebar_position: 17
kind: reference
---

# Animated values and timers: move a number, or run Java on every frame

<!-- remake: python tools/studio/studio.py take css/reference/motion/animated-values-and-timers -->

Some movements aren't CSS at all: a camera that glides to a new place, a map that carries on after a player lets go of it, or a countdown.
CrystalGUI has two tools for them. **An `AnimatedValue` is a number that travels to where you send it** instead of jumping there, and
your Java decides what to do with it on the way. **The frame scheduler runs your Java at the right moment:** on every frame, on the next one, or after some seconds.

<p><img src="../../../../images/css/reference/motion/animated-values-and-timers/values.webp" alt="A clip of three tracks with a gold dot on each. The pointer presses Go, and the first dot glides across and slows into its stop, the second springs across and settles, and the third springs past its stop and bounces back to it. A second press halfway sends all three back, and none of them stops dead first" width="720"></p>

| You want to move | Use |
|---|---|
| something that CSS can say, such as a size, a colour or a place | [a transition](transitions.md) or [an animation](animations.md). They're less work, and the engine can run them without your Java |
| a CSS animation by hand, such as a drawer that's dragged | a [DrivenTimeline](web-animations-api.md#driventimeline) |
| **a number that only your Java uses** | an [AnimatedValue](#animatedvalue) |
| **nothing, but something has to happen later or on each frame** | the [frame scheduler](#the-frame-scheduler) |

On the web you'd use a library for the first one, and `requestAnimationFrame` and `setTimeout` for the second.

---

## AnimatedValue

One number, or a few that travel together. Here, a chart's zoom glides to twice its size:

```java
AnimatedValue zoom = new AnimatedValue(chart, now -> chart.setZoom(now.value()), 1f);
zoom.animateTo(AnimatedValue.SPRING, 2f);
```

- **`chart`** is the element it belongs to. When that leaves the screen, the number stops.
- **`now -> chart.setZoom(now.value())`** runs on each frame while it moves. `setZoom` stands for a method of yours.
- **`1f`** is where it starts. Give it more numbers to move them together, such as a map's `x` and `y`: `0f, 0f`.

**Send it somewhere else while it's moving, and it turns smoothly,** keeping the speed it has. That's its main advantage over working out each frame yourself.

---

### Send it somewhere

| Call | What it does |
|---|---|
| `animateTo(AnimatedValue.SPRING, 2f)` | springs to `2` with no bounce. How long it takes depends on how far it has to go |
| `animateTo(CgSpringEasing.visual(0.3, 0.5, 0), 2f)` | a spring of your own: how much it bounces, how many seconds it seems to take, and its starting speed |
| `animateTo(0.4, CgEasings.EASE_OUT, 2f)` | gets there in `0.4` **seconds**, with that timing function |
| `withVelocity(3f)` | the speed that the next `animateTo` starts at, a second. Use it when a player lets go of something they were dragging |
| `snapTo(2f)` | jumps there, for following a drag |
| `stop()` | stops where it is |
| `shift(10f)` | moves where it is and where it's going by `10`, without changing how it moves |
| `threshold(0.5f)` | how close is close enough for a spring to stop. It's `0.01` unless you change it. That suits a number from `0` to `1`. For pixels, `0.5f` lets it stop as soon as nobody could see it moving |

With two numbers, give two to each call: `animateTo(AnimatedValue.SPRING, 120f, 80f)`.

---

### Ask where it is

| Call | What it gives |
|---|---|
| `value()`, `value(1)` | the first number now, or the second. They're counted from `0` |
| `target(0)` | where that number is going |
| `velocity(0)` | how fast it's moving, a second |
| `isRunning()` | whether it's moving |
| `size()` | how many numbers it holds |

---

### Hear when it stops

The part in the brackets is a `Listener`. Write it out in full to hear the end too:

```java
AnimatedValue pan = new AnimatedValue(map, new AnimatedValue.Listener() {
    @Override
    public void changed(AnimatedValue now) {
        map.lookAt(now.value(0), now.value(1));
    }

    @Override
    public void ended(AnimatedValue now, boolean arrived) {
        if (arrived) map.showLabels();
    }
}, 0f, 0f);
```

`arrived` is `false` if `stop()` stopped it, or its element left. `map.lookAt` and `map.showLabels` stand for your own methods.

---

### Describe a spring

Three springs, sent to the same place at the same moment. The first settles without a bounce. The second has less damping, so it shoots past and comes back. The third is stiffer, so it's there sooner:

<p><img src="../../../../images/css/animations/core/13-follow-a-drag/springs.webp" alt="A clip of three drawers opening side by side, each with its spring written on it: physics(1, 170, 26, 0) rises and settles, physics(1, 170, 10, 0) goes past the top and swings back, and physics(1, 600, 40, 0) is there first" width="866"></p>

| Spring | How it's described |
|---|---|
| `AnimatedValue.SPRING` | quick, with no bounce |
| `CgSpringEasing.visual(0.3, 0.5, 0)` | by how it looks: its bounce from `0` to `1`, how many seconds it seems to take, and its starting speed |
| `CgSpringEasing.physics(1, 170, 26, 0)` | by what it's made of: the **mass** on it (more is slower), its **stiffness** (more is quicker), its **damping** (less bounces more) and its starting speed |

Both are in `com.crystalgraphics.easing`. In CSS, a spring is [spring()](transitions.md).

---

## The frame scheduler

`document().scheduler()` runs your Java for you. Every call takes the element it's for, then what to run:

```java
document().scheduler().after(toast, 3, toast::removeSelf);        // three seconds from now
```

| Call | When it runs | On the web |
|---|---|---|
| `nextFrame(card, run)` | once, on the next frame | `requestAnimationFrame` |
| `after(toast, 3, run)` | once, `3` seconds from now | `setTimeout` |
| `repeat(clock, 1, run)` | every second, the first one a second from now | `setInterval` |
| `every(map, delta -> …)` | on every frame. `delta` is how many seconds have passed since the last one | `requestAnimationFrame`, asked for again each time |
| `afterLayout(tip, delta -> …)` | on every frame, once each element has its place and size | |

- **It stops when the element leaves the page,** so there's nothing to clean up. A timer that you set before its element is on the page waits for it.
- **It pauses while the element is put away,** such as on a tab that isn't showing, and carries on when it's back. A timer that
  was due in the meantime runs then.
- **Seconds are the app's,** so they stop and slow down with [document().timeline()](web-animations-api.md#documenttimeline).
- **Multiply by `delta`** in `every`, as in `x += speed * delta`. Then it moves as fast on every computer.

---

### Stop it

Each call gives back a `Connection`. `disconnect()` stops it, and `isConnected()` says whether it's still going. A hook that knows when
it's finished can take its own as a second argument:

```java
document().scheduler().every(bar, (delta, self) -> {
    filled += delta;
    bar.setValue(Math.min(1, filled));
    if (filled >= 1) self.disconnect();
});
```

---

### Read a size or a place

`every` runs before CrystalGUI works out where everything goes, so an element that has just appeared has no size yet. **Use `afterLayout` to put
one element beside another.** It can move an element, but not add one: that would need another layout.

---

### Start it only if it isn't running

`everyIfAbsent(map, hook)` and `afterLayoutIfAbsent(map, hook)` do nothing if that same hook is already running. Keep the hook in a field,
because writing `delta -> …` again makes a new one:

```java
private final FrameScheduler.StoppingHook drift = this::drift;

void startDrifting() {
    document().scheduler().everyIfAbsent(this, drift);
}
```

`FrameScheduler.Hook` is the kind that only takes `delta`, and `StoppingHook` takes its `Connection` too.

**Used in:** [Lesson 14: Animated values: move what CSS can't reach](../../animations/core/14-animated-values.md), and
[Lesson 13](../../animations/core/13-follow-a-drag.md) for springs.
