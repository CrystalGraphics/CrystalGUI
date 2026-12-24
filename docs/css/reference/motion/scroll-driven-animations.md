---
title: "Scroll-driven animations: move things as players scroll"
description: Every property for running an animation by how far a list is scrolled, or starting one when an element comes into view.
sidebar_position: 14
kind: reference
---

# Scroll-driven animations: move things as players scroll

<!-- remake: python tools/studio/studio.py take css/reference/motion/scroll-driven-animations -->

Think of a flip book. Nothing in it moves by itself: the drawing moves as fast as your thumb does, and stops when your
thumb stops. **A scroll-driven animation is a CSS animation played that way, with scrolling instead of a clock.** Scroll
halfway down the list and the animation is halfway through. Scroll back up and it runs backwards.

The classic one is a bar that shows how far through a long page of patch notes a player has read:

<p><img src="../../../../images/css/reference/motion/animations/scroll-timeline.webp" alt="A gold bar above a list of names grows as the list is scrolled down and shrinks as it is scrolled up" width="480"></p>

**To learn it step by step,** open [Animations: everything that moves](../../animations/README.md). **From Java,** the [Web Animations API](web-animations-api.md#timelines) has the same timelines.

### The three pieces

There are always three pieces, and two of them you already know:

1. **Something that scrolls,** which is a `ScrollerView`.
2. **An ordinary animation,** made with [@keyframes](animations.md#keyframes). Here, a bar going from no width to full.
3. **A line that joins them.** [animation-timeline](animations.md#animation-timeline) tells the animation to follow the
   scrolling. Whatever an animation follows is called its **timeline**: usually that's the clock.

The bar isn't inside the list, so both go in a container:

```java
UIElement notes = new UIElement();
notes.addClass("notes");
UIElement bar = new UIElement();
bar.addClass("bar");
ScrollerView list = new ScrollerView();
list.addClass("list");
list.append(new UIText(patchNotes));
notes.append(bar);
notes.append(list);
```

```css
@keyframes fill {
    from { transform: scaleX(0); }
}

.notes {
    timeline-scope: --read;              /* the name below can be heard anywhere in here */
}

.list {
    height: 200px;
    scroll-timeline: --read;             /* this list's scrolling is called --read */
}

.bar {
    height: 4px;
    background: gold;
    transform-origin: left;
    animation: fill linear both;         /* no time: the scrolling decides */
    animation-timeline: --read;          /* and this is the scrolling */
}
```

At the top of the notes the bar has no width. Halfway down it's half as wide as the panel, and at the bottom it's full.

### Two kinds of timeline

- **A scroll timeline** asks *how far is this list scrolled?* It's at the start when the list is at the top and at the end
  when the list is at the bottom. The bar above is one.
- **A view timeline** asks *where is this element, on its way through the list?* It's at the start when the element first
  peeks in at the bottom and at the end when the last of it leaves at the top. It's what makes a card fade in as it
  arrives.

### When to use it

Use a timeline when the player's scrolling should be the thing that moves it: a reading bar, a header that shrinks, a
picture that drifts behind text. **If scrolling should only set the animation off,** and it should then take its usual
half a second, use a [trigger](#timeline-trigger) instead.

| Set it on | Property | What it does |
|---|---|---|
| the list | [scroll-timeline](#scroll-timeline) | names the list's scrolling |
| an element in the list | [view-timeline](#view-timeline) | names that element's way through the list |
| the animated element | [animation-timeline](animations.md#animation-timeline) | which timeline the animation follows |
| the animated element | [animation-range](#animation-range-start-and-animation-range-end) | which part of the timeline it uses |
| a container of both | [timeline-scope](#timeline-scope) | lets an element outside the list hear the name |
| the watched element | [timeline-trigger](#timeline-trigger) | names a moment that can set an animation off |
| a container of both | [trigger-scope](#trigger-scope) | lets an element outside hear a trigger's name |

---

<a id="scroll-timeline-name"></a><a id="scroll-timeline-axis"></a>

## scroll-timeline

Gives a list's scrolling a name, so an animation can follow it. It goes on the element that scrolls.

```css
.list {
    scroll-timeline: --read;
}
```

The clip under [timeline-scope](#timeline-scope) shows a reading bar following `--read` as the list scrolls.

**Values**

It sets `scroll-timeline-name` and `scroll-timeline-axis`, which you can also write on their own.

| Value | What it does | Try |
|---|---|---|
| a name, starting with two hyphens | the scrolling up and down is called that | `scroll-timeline: --read` |
| a name and `x` | the scrolling left and right is called that, for a row that scrolls sideways | `scroll-timeline: --shelf x` |
| a name and `y` | up and down, which is what a name on its own means | `scroll-timeline: --read y` |
| a name and `inline` | the same as `x` | `scroll-timeline: --shelf inline` |
| a name and `block` | the same as `y` | `scroll-timeline: --read block` |
| `none` | no name | `scroll-timeline: none` |

**How it combines:**

- **The name reaches the list itself and everything inside it.** For an animation on an element outside the list, add
  [timeline-scope](#timeline-scope).
- **A list with nothing to scroll has no timeline,** so animations that follow it don't run until its contents are
  taller than it is.
- **You don't need a name to follow the list an element is already in.** `animation-timeline: scroll()` finds it.

**Default:** `none`, with the axis at `block` · **Inherited:** no · **Animates:** no

**Used in:** [Lesson 8: Scroll animations: move things as people read](../../animations/core/08-scroll-animations.md)

---

<a id="view-timeline-name"></a><a id="view-timeline-axis"></a><a id="view-timeline-inset"></a>

## view-timeline

Gives a name to one element's way through the list it's in: from the moment it peeks in to the moment it's gone.

Here a banner at the top of a shop darkens as the *Legendary* heading travels up the list:

<p><img src="../../../../images/css/reference/motion/scroll-driven-animations/view-timeline.webp" alt="A clip of a shop with a gold banner above a list. As the list is scrolled and the purple Legendary row travels up it, the banner darkens to brown, and it lightens again as the list is scrolled back" width="440"></p>

```css
.shop {
    timeline-scope: --legendary;
}

.legendary-heading {
    view-timeline: --legendary;
}

@keyframes darken {
    to { background: #2b1d0c; }
}

.banner {
    animation: darken linear both;
    animation-timeline: --legendary;
}
```

**Values**

It sets `view-timeline-name`, `view-timeline-axis` and `view-timeline-inset`, which you can also write on their own.

| Value | What it does | Try |
|---|---|---|
| a name, starting with two hyphens | the element's way up through the list is called that | `view-timeline: --legendary` |
| a name and `x`, `y`, `inline` or `block` | which way it's travelling, as for [scroll-timeline](#scroll-timeline) | `view-timeline: --card x` |
| `view-timeline-inset` with one length or percentage | counts the list as that much shorter at both ends. In a list `300px` tall, `10%` starts the timeline `30px` after the element peeks in and ends it `30px` before it's gone | `view-timeline-inset: 10%` |
| `view-timeline-inset` with two | the top end, then the bottom end | `view-timeline-inset: 40px 0px` |
| `view-timeline-inset: auto` | the whole list counts | `view-timeline-inset: auto` |
| `none` | no name | `view-timeline: none` |

**How it combines:**

- **The list it measures against is the nearest element around it that scrolls.** With none, there's no timeline.
- **To animate the element by its own way through,** you don't need a name: `animation-timeline: view()` does it.

**Default:** `none`, with the axis at `block` and the inset at `auto` · **Inherited:** no · **Animates:** no

**Used in:** [Lesson 8: Scroll animations: move things as people read](../../animations/core/08-scroll-animations.md)

---

<a id="animation-range-start"></a><a id="animation-range-end"></a>

## animation-range-start and animation-range-end

Choose which part of the timeline the animation is played over. Without them, a card that fades in by its view timeline
is still fading until the moment it leaves at the top, which is far too long.

[animation-range](animations.md#animation-range) sets both at once, and these set one end each. This card has finished
fading in by the time all of it is on screen:

```css
.card {
    animation: appear linear both;
    animation-timeline: view();
    animation-range-start: entry 0%;
    animation-range-end: entry 100%;
}
```

<p><img src="../../../../images/css/reference/motion/scroll-driven-animations/animation-range.webp" alt="A clip of a list being scrolled down and back up. Each row fades in as it comes in at the bottom of the list, and is solid by the time all of it is on screen" width="440"></p>

**Values**

On a view timeline, a range is named for a stage of the element's journey. Say the list is `300px` tall and the card is
`60px`:

| Value | The stage | For that card | Try |
|---|---|---|---|
| `cover` | from peeking in to completely gone | `360px` of scrolling | `animation-range-start: cover` |
| `entry` | from peeking in to completely in | the first `60px` | `animation-range-end: entry` |
| `contain` | while all of it is on screen | the `240px` in the middle | `animation-range-start: contain` |
| `exit` | from starting to leave to completely gone | the last `60px` | `animation-range-start: exit` |
| `entry-crossing` | while its edge crosses the bottom of the list. The same as `entry` for an element shorter than the list | the first `60px` | `animation-range-end: entry-crossing` |
| `exit-crossing` | while its edge crosses the top of the list. The same as `exit` for an element shorter than the list | the last `60px` | `animation-range-start: exit-crossing` |
| a stage and a percentage | that far through that stage | `entry 50%` is when `30px` of the card is in | `animation-range-end: entry 50%` |
| `normal` | the whole timeline | the same as `cover` | `animation-range-end: normal` |

On a scroll timeline there are no stages, so write a length or a percentage of the whole scroll. In a list that can
scroll `800px`, `animation-range-end: 25%` finishes the animation after `200px`.

**How it combines:**

- **They do nothing while the animation runs by the clock.** Set
  [animation-timeline](animations.md#animation-timeline) first.
- **Outside the range, [animation-fill-mode](animations.md#animation-fill-mode) decides what the element looks like.**
  With `both`, it holds the first frame before the range and the last frame after it, which is nearly always what you
  want.

**Default:** `normal` · **Inherited:** no · **Animates:** no

**Used in:** [Lesson 8: Scroll animations: move things as people read](../../animations/core/08-scroll-animations.md)

---

## Moments named for a part

In an animation that follows a view timeline, a [@keyframes](animations.md#keyframes) moment can be named for a stage of
the element's way through the list, with a percentage of that stage, in place of a percentage of the whole animation. Rows
here slide in from the side while they come in, and are still after that:

```css
@keyframes arrive {
    entry 0%   { opacity: 0.05; transform: translateX(120px); }
    entry 100% { opacity: 1;    transform: translateX(0); }
}

.row {
    animation: arrive linear both;
    animation-timeline: view();
}
```

<p><img src="../../../../images/css/reference/motion/scroll-driven-animations/range-keyframes.webp" alt="A clip of a list being scrolled down and back up. Each row comes in from the right and from nearly see-through as it enters at the bottom of the list, and is solid and in place once all of it is on screen" width="440"></p>

**The stages are the same ones** as [animation-range-start](#animation-range-start-and-animation-range-end) has: `cover`,
`contain`, `entry`, `exit`, `entry-crossing` and `exit-crossing`, each with a percentage from `0%` to `100%`.

**How it combines:**

- **The moment goes where that part of the scroll is,** worked out from the animation's own range. With the whole timeline
  as the range, `entry 100%` is the moment the row is completely in.
- **Moments are put in order after that.** A moment named for a part and one named by a percentage can be mixed in one rule.
- **Where there is no scroller yet,** a named moment sits at the start.
- **A scroll timeline has no stages,** so a moment named for one does nothing there.

---

## timeline-scope

Lets elements outside a list follow a timeline that's named inside it.

A timeline's name normally reaches only downwards, from the element that has it to what's inside. A reading bar *above*
the list would never hear it. Put `timeline-scope` on an element around both, with the name:

```css
.notes {
    timeline-scope: --read;
}
```

Here the list is named `--read`, and the gold bar above it follows `--read` with
[animation-timeline](animations.md#animation-timeline). The bar is outside the list, so it only finds the name through the scope:

<p><img src="../../../../images/css/reference/motion/scroll-driven-animations/timeline-scope.webp" alt="A clip of a list of quests scrolling down to the end and back up, twice, with a bar above it. With timeline-scope none, the bar stays empty. With timeline-scope --read, the gold bar fills as the list scrolls down and empties as it scrolls back" width="880"></p>

**Values**

| Value | What it does | Try |
|---|---|---|
| a name, or several with commas | those names, from anywhere inside this element, can be followed by anything else inside it | `timeline-scope: --read` |
| `all` | the same, for every name | `timeline-scope: all` |
| `none` | names reach only downwards | `timeline-scope: none` |

**How it combines:** it goes on an element around **both** the list and the element being animated. On the list itself,
it changes nothing.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** [Lesson 8: Scroll animations: move things as people read](../../animations/core/08-scroll-animations.md)

---

<a id="timeline-trigger-name"></a><a id="timeline-trigger-source"></a><a id="timeline-trigger-activation-range"></a><a id="timeline-trigger-activation-range-start"></a><a id="timeline-trigger-activation-range-end"></a><a id="timeline-trigger-active-range"></a><a id="timeline-trigger-active-range-start"></a><a id="timeline-trigger-active-range-end"></a>

## timeline-trigger

Names a moment in the scrolling that can set an animation off. Once it's set off, the animation runs by the clock, for
its usual time.

A reward that slides in over half a second when the player scrolls it into view is a trigger. A reward that's as far in
as the player has scrolled is a timeline.

<p><img src="../../../../images/css/reference/motion/animations/animation-trigger.webp" alt="Names slide in as they become wholly visible in a list, and slide out again when scrolled away" width="480"></p>

A trigger has a name, something to watch and a range. The animation then names it in
[animation-trigger](animations.md#animation-trigger), with what to do:

```css
.reward {
    timeline-trigger: --seen view() contain;
    animation: arrive 0.5s ease-out both;
    animation-trigger: --seen play-forwards play-backwards;
}
```

As soon as all of the reward is on screen, it slides in. As soon as any of it leaves, it slides back out.

**Values**

Write the name, then what to watch, then the range.

| Value | What it does | Try |
|---|---|---|
| a name, `view()` and a stage | on while the element is in that stage of its way through the list. The stages are the ones [above](#animation-range-start-and-animation-range-end) | `timeline-trigger: --seen view() contain` |
| a name, `scroll()` and two percentages | on while the list is scrolled between those. In a list that can scroll `800px`, this is on from `400px` to the end | `timeline-trigger: --deep scroll() 50% 100%` |
| two ranges with a `/` between them | it comes on in the first range, and stays on until the element leaves the second, wider one. That stops an animation flickering when a player scrolls back and forth over the line | `timeline-trigger: --seen view() contain / cover` |
| `none` | no trigger | `timeline-trigger: none` |

**Each part is also a property of its own:**

| Property | Which part |
|---|---|
| `timeline-trigger-name` | the name |
| `timeline-trigger-source` | what it watches: `view()`, `scroll()` or a timeline's name |
| `timeline-trigger-activation-range` | the range that turns it on |
| `timeline-trigger-activation-range-start` | where that range starts |
| `timeline-trigger-activation-range-end` | where that range ends |
| `timeline-trigger-active-range` | the range it stays on for, the part after the `/` |
| `timeline-trigger-active-range-start` | where that one starts. `auto` is where the first range starts |
| `timeline-trigger-active-range-end` | where that one ends. `auto` is where the first range ends |

**How it combines:**

- **On its own it does nothing you can see.** An element needs
  [animation-trigger](animations.md#animation-trigger) with the same name.
- **The animation keeps its time.** Unlike with a timeline, `0.5s` still means half a second.
- **The name reaches the element itself and what's inside it,** unless a [trigger-scope](#trigger-scope) lets it out.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** [Lesson 8: Scroll animations: move things as people read](../../animations/core/08-scroll-animations.md)

---

## trigger-scope

Lets elements outside a watched element use its trigger. It's [timeline-scope](#timeline-scope) for trigger names.

Say a **Claim** button at the bottom of the window should light up when the last quest in the list is scrolled into
view. The trigger is on the quest, and the animation is on the button:

```css
.window {
    trigger-scope: --done;
}

.last-quest {
    timeline-trigger: --done view() contain;
}

.claim {
    animation: glow 0.4s both;
    animation-trigger: --done play-forwards play-backwards;
}
```

<p><img src="../../../../images/css/reference/motion/scroll-driven-animations/trigger-scope.webp" alt="A clip of the quest list scrolling down and back, twice, with a Claim button below it. With trigger-scope none, the button stays grey. With trigger-scope --done, the button turns gold once Claim the crown, the last quest, is wholly in view, and grey again when it scrolls away" width="880"></p>

**Values**

| Value | What it does | Try |
|---|---|---|
| a name, or several with commas | those triggers, from anywhere inside this element, can be used by anything else inside it | `trigger-scope: --done` |
| `all` | the same, for every trigger | `trigger-scope: all` |
| `none` | a trigger's name reaches only downwards | `trigger-scope: none` |

**How it combines:** it goes on an element around both the watched element and the animated one.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment
