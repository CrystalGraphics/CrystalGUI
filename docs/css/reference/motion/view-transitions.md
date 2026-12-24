---
title: View transitions
description: Every part of animating a change from how the screen looked to how it looks.
sidebar_position: 5
kind: reference
---

# View transitions

<!-- remake: python tools/studio/studio.py take css/reference/motion/view-transitions -->

When you tap an app on your phone, its icon grows into the app. It isn't really one thing growing: there was a small
icon before, there's a full screen now, and the phone animates from one to the other so you can see that they belong
together.

**A view transition does that for your UI.** Your Java makes a change that would normally happen at once, and CrystalGUI
animates from how the screen looked before it to how it looks after it. An app opening from its icon, a shop item
opening into its details and the highlight on a tab bar sliding to the tab you clicked are all the same feature:

<p><img src="../../../../images/css/reference/motion/view-transitions/view-transition.webp" alt="Three clips side by side. A map icon among other app icons is clicked and grows to fill the screen. A diamond among three shop items is clicked and grows into a large card. A gold highlight behind the Items tab slides across to the Friends tab when it's clicked. Then each one goes back" width="880"></p>

**To learn it step by step,** open [Animations: everything that moves](../../animations/README.md). **To hold or rewind one from Java,** its animations are part of the [Web Animations API](web-animations-api.md).

### How it works

Let's make the first one, in three steps.

**1. Write how it looks before and after.** This is ordinary CSS, with nothing about animation in it. Closed, the map is
a small icon in the corner. With the class `open`, it fills the screen:

```css
.map {
    position: absolute;
    left: 212px;
    top: 148px;
    width: 54px;
    height: 54px;
    border-radius: 15px;
    background: #3f8f5f;
}

.map.open {
    left: 14px;
    top: 12px;
    width: 252px;
    height: 196px;
    border-radius: 20px;
}
```

If your Java ran `map.addClass("open")` now, the app would pop open: an icon in one frame, a full screen in the next.

**2. Give it a name**, with [view-transition-name](#view-transition-name):

```css
.map {
    view-transition-name: opening;
}
```

**You make up the name.** `opening` doesn't come from the element's class or anything else. `banana` would work exactly
as well. It's only a label, and the next step is why CrystalGUI needs one.

**3. Make the change inside `startViewTransition`**, instead of on its own:

```java
map.document().startViewTransition(() -> map.addClass("open"));
```

That's all. When this line runs, CrystalGUI:

1. looks for every element that has a name, finds `opening`, and takes a picture of it: small, in the corner
2. runs your code, so the map gets the class `open`
3. looks for `opening` again, and finds it: big, filling the screen
4. because it's the same name, knows these are **the same thing before and after**, so it slides and grows the map from
   the first place to the second, while the old picture fades out

So the name is how CrystalGUI matches up *before* with *after*. It doesn't even have to be the same element: if your code
removed the icon and added a brand new window named `opening`, the icon would still grow into the window.

Your code in the brackets runs a frame or two after the call, once the picture has been taken.

### More things you can make

Once you've got those three steps, the fun part is that they don't change. Every one of these is a class that moves or
resizes something, a name, and `startViewTransition`:

<p><img src="../../../../images/css/reference/motion/view-transitions/more.webp" alt="Four clips, each started by a click. A sword flies from a chest slot down into a hotbar slot. A wolf quest card slides from To do to Done and turns green. Four tiles in a grid become four rows of a list. A small fox avatar in a banner grows into a big one in the middle" width="880"></p>

- **An item into your hotbar:** the sword only changes its `left` and `top`. The view transition does the flying.
- **A quest marked done:** it moves to the other column and turns green. The colour fades while the card slides.
- **A grid into a list:** four elements with four names, all changed by one class on their container.
- **A profile:** a small round avatar that becomes a big round avatar somewhere else.

<details>
<summary>The CSS for one of these: an item into your hotbar</summary>

```css
.sword {
    position: absolute;
    left: 112px;
    top: 28px;
    width: 56px;
    height: 56px;
    border-radius: 12px;
    view-transition-name: loot;
}

.sword.taken {
    left: 146px;
    top: 150px;
}
```

```java
sword.document().startViewTransition(() -> sword.addClass("taken"));
```

</details>

### View transition or transition?

A [transition](transitions.md) animates a property of one element, such as its colour on hover. You write which
properties, and it happens whenever they change.

A view transition animates **one change your Java makes**, however much that change does: moving an element to another
part of your app, reordering a list, swapping one page for another. You don't list any properties.

---

<a id="view-transition-class"></a>
## view-transition-name

Gives an element the name that a view transition matches it by. An element with a name moves from its old place to its
new one. An element without one fades.

```css
.map {
    view-transition-name: opening;
}
```

Here's the same app opening twice. On the left the map has a name, so CrystalGUI knows the big window is the small icon,
and grows one into the other. On the right it has none, so as far as CrystalGUI knows, an icon disappeared and a window
appeared, and all it can do is fade between them:

<p><img src="../../../../images/css/reference/motion/view-transitions/name.webp" alt="A clip of a map icon being clicked, twice side by side. With view-transition-name opening, the icon grows out of its corner into a window that fills the screen. With none, the icon fades out while the full window fades in already at its final size" width="880"></p>

### When there are lots of elements

Two elements can't share a name, or CrystalGUI wouldn't know which one went where. That's awkward for a list: with fifty
rows, you'd have to make up fifty names.

`match-element` does it for you. It means *match each of these with itself*, so one rule covers every row:

```css
.list > * {
    view-transition-name: match-element;
}
```

A leaderboard is the classic one. When Steve takes the lead, reorder the rows inside `startViewTransition`. On the left,
Steve's row slides up to first place and the other two move down. On the right, without the rule, the names only fade
from one order to the other:

<p><img src="../../../../images/css/reference/motion/view-transitions/match-element.webp" alt="A clip of a leaderboard with Alex, Efe and Steve, twice side by side. A button, Steve takes the lead, is clicked. With match-element on every row, Steve's row slides up to the top while Alex and Efe slide down a place. With no name, the list fades from one order to the other" width="880"></p>

**Values**

| Value | What it does | Try |
|---|---|---|
| a name you make up | matches this element with whichever element has that name after the change | `view-transition-name: opening` |
| `match-element` | matches this element with itself, with no name to make up. For lists and grids | `view-transition-name: match-element` |
| `auto` | uses the element's id as its name. An element with no id works as `match-element`. **Chromium still treats `auto` as experimental,** and CrystalGUI keeps it | `view-transition-name: auto` |
| `none` | no name, so it fades with the rest of the screen. This is the default | `view-transition-name: none` |

**How it combines:**

- **If two elements have the same name, there is no animation.** CrystalGUI can't tell which went where, so your change
  still happens, at once, and the transition is skipped (see `onSkipped` in [From Java](#from-java)). This is how a
  browser does it. It checks before your change and after, and the log says which two they are.
- **Everything without a name fades together.** Your app's root element has the name `root` already, and that's what
  does it.
- **What moves is a picture of the element,** drawn again each frame, while the real one isn't painted. So a container that
  cuts off its contents doesn't cut off the picture on the way, and your element's own animations carry on inside it.
- **A `::before` or `::after`, or an element inside a shadow tree,** can have a name of its own.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** [Lesson 9: View transitions: turn one view into another](../../animations/core/09-view-transitions.md)

---

## ::view-transition-group, -old and -new

These change **how** the animation plays, such as how long it takes.

A view transition takes a quarter of a second unless you say otherwise. To slow the app opening down, you'd want to
write `animation-duration` on *the movement*, but the movement isn't one of your elements. So while a transition runs,
CrystalGUI adds temporary elements for each name, and these selectors choose them. For the name `opening`:

| Selector | What it chooses | What you'd set on it |
|---|---|---|
| `::view-transition-group(opening)` | the movement from the old place and size to the new ones | how long it takes, with `animation-duration`. When it starts, with `animation-delay`. How it speeds up and slows down, with `animation-timing-function`. Or an [animation](animations.md#animation) of your own instead of the movement |
| `::view-transition-image-pair(opening)` | the two pictures together, old on top of new, which fill the movement | `mix-blend-mode`, or a `clip-path` to reveal them |
| `::view-transition-old(opening)` | the picture of how the icon looked before, which fades out | an [animation](animations.md#animation) of your own, to make it leave some other way |
| `::view-transition-new(opening)` | the picture of how the app looks after, which fades in. It is drawn from the element again each frame, so what moves inside it still moves | an animation of `opacity`, to change how it comes in |
| `::view-transition-group-children(opening)` | what is nested inside the movement of an element with [view-transition-group](#view-transition-group): `contain` | how its contents are cut off |

They are in this order, and CSS on them works anywhere in it:

```
::view-transition
└─ ::view-transition-group(opening)
   ├─ ::view-transition-image-pair(opening)
   │  ├─ ::view-transition-old(opening)
   │  └─ ::view-transition-new(opening)
   └─ ::view-transition-group-children(opening)     only with view-transition-group: contain
      └─ ::view-transition-group(...)               the groups nested in it
```

Most of the time you only want the first one, and it changes how the whole thing feels. Here's the same app opening
with no rule, then slower with a gentle start and end, then with a curve that overshoots a little and settles back, and last
with a [spring()](transitions.md#transition), which sets off faster, goes a little past its place and swings back:

```css
::view-transition-group(opening) {
    animation-duration: 0.7s;
    animation-timing-function: spring(0.4);
}
```

<p><img src="../../../../images/css/reference/motion/view-transitions/group.webp" alt="A clip of the map icon opening four times. With no rule, it opens in a quarter of a second. With one second and ease-in-out, it starts slowly and settles slowly. With a cubic-bezier that overshoots, it grows slightly past its final size and comes back. With spring(0.4), it sets off faster, grows slightly past its final size and swings back" width="880"></p>

### One after another

Each name has its own `::view-transition-group`, so each one can have its own timing. Three cards dealt from a pile all
move at once by default. Give the second and third an [animation-delay](animations.md#animation-delay) and they're dealt
one by one:

```css
::view-transition-group(*) {
    animation-duration: 0.45s;
}

::view-transition-group(second) {
    animation-delay: 0.2s;
}

::view-transition-group(third) {
    animation-delay: 0.4s;
}
```

<p><img src="../../../../images/css/reference/motion/view-transitions/stagger.webp" alt="A clip of three cards, a sword, a shield and a diamond, moving from a pile in the corner to a row at the top, twice side by side. On the left all three move together. On the right the sword goes first, then the shield, then the diamond" width="880"></p>

### Choosing several names at once

In the brackets, you can also write:

- `*` for every name at once: `::view-transition-group(*)`
- a class, for some of them. Give the elements `view-transition-class: panel` as well as their names, then write
  `::view-transition-group(.panel)`

---

## view-transition-group

Chooses where an element's movement goes in that tree. By default every name has a group of its own, next to the others.
A card with a badge on it moves the card and the badge each on its own, so the badge can drift off it. **Nest** the badge
in the card's group and it moves with the card, as well as on its own:

```css
.card  { view-transition-name: card;  view-transition-group: contain; }
.badge { view-transition-name: badge; view-transition-group: nearest; }
```

<p><img src="../../../../images/css/reference/motion/view-transitions/nested.webp" alt="A clip of a card with a gold badge on its corner, twice side by side, moving from the left of a strip to the right while its size changes. On the left, with every name in its own group, the badge moves by itself and is left behind in the corner of the screen for a moment. On the right, the badge group is nested in the card's group, so it moves and scales with the card, and stays in its corner" width="880"></p>

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | the group goes under `::view-transition`, next to the others | `view-transition-group: normal` |
| `contain` | the same, and nested groups can go inside it, in `::view-transition-group-children` | `view-transition-group: contain` |
| `nearest` | the group goes inside that of the nearest element above it with `contain` | `view-transition-group: nearest` |
| a name | the group goes inside that of the nearest element above it with that `view-transition-name` | `view-transition-group: card` |

**How it combines:**

- **A nested group is placed inside its parent's,** so it follows the parent as it moves and changes size.
- **With nothing to nest in,** it goes under `::view-transition`, as `normal` does.
- **An element with a transition of its own,** other than the root, is `contain` (see
  [view-transition-scope](#view-transition-scope)).

**Default:** `normal` · **Inherited:** no · **Animates:** no

---

## view-transition-scope

Makes an element's contents a scope with transitions of their own. A change inside a panel can animate by itself, with the
rest of the app staying still, and a change in the app doesn't touch what is inside the panel.

```css
.panel {
    view-transition-scope: all;
}
```

```java
panel.startViewTransition(() -> list.insertAt(0, row));    // only what is inside the panel is photographed and moved
```

<p><img src="../../../../images/css/reference/motion/view-transitions/scope.webp" alt="A clip of two panels side by side, each with a gold card and a blue card, and a card outside both. A click on the left panel swaps its two cards, and the cards slide past each other. The card outside and the right panel stay still. The same click on the right panel does the same for it alone" width="880"></p>

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | the element is part of its document's transition | `view-transition-scope: none` |
| `all` | what is inside it is a scope: `element.startViewTransition(...)` animates it | `view-transition-scope: all` |

**How it combines:**

- **The scope's pictures are inside it.** CSS reaches them as `.panel::view-transition-group(card)`, which a rule in the app
  doesn't. The state `:active-view-transition` is on the panel while its transition runs.
- **The element is named `root`** inside its own transition, so what is in it and has no name fades together, and the
  element is `contain`.
- **A scope inside a scope** is its own, and the outer one leaves its contents alone.
- **`startViewTransition` on an element with `none`** throws an `IllegalStateException` whose message says the
  element has no `view-transition-scope: all`. Give it `all` in your CSS before calling it.
- **`element.activeViewTransition()`** gives the one that is running on the element, or `null`.

**Default:** `none` · **Inherited:** no · **Animates:** no

---

## @view-transition

Makes an app's pages a view transition: going from one page to another animates what has a
[name](#view-transition-name), as if your code had called `startViewTransition`.

```css
@view-transition {
    navigation: auto;
    types: slide;
}

:root:active-view-transition-type(slide)::view-transition-group(*) {
    animation-duration: 0.4s;
}
```

An app's pages are changed by its `Navigator`: `push`, `back`, `forward`, `replace` and `reset` make a view transition
when a stylesheet of the app has this rule. The old page is photographed, the new one is shown a frame later, and the page
that is shown moves on from there. The state `:active-view-transition-type(slide)` is on for each of `types`.

Here, an app has a list page with a small green gem, and a page about the gem with a big one. Both gems have
`view-transition-name: gem`, and the buttons call the app's `Navigator`: **Open** pushes the gem's page, and **Back** goes
back. Nothing else in the Java knows about the transition:

<p><img src="../../../../images/css/reference/motion/view-transitions/navigation.webp" alt="A clip of a dark window with a small green gem beside the word Emerald, and an Open button. The pointer presses Open, and the gem grows and glides to the middle of the new page, which has a big gem, the name Emerald and a Back button. The pointer presses Back, and the big gem shrinks and glides back to its place beside the word" width="520"></p>

<details>
<summary>The CSS in this picture</summary>

```css
.list-page, .detail-page {
    width: 100%; height: 100%;
    align-items: center; justify-content: center; gap: 16px;
    background: #101012;
}

.row {
    flex-direction: row; align-items: center; gap: 12px;
}

.row text {
    color: white;
    font-size: 18px;
}

.list-page .gem {
    width: 36px; height: 36px;
    border-radius: 8px; background: #2fbf71;
    view-transition-name: gem;
}

.detail-page .gem {
    width: 140px; height: 140px;
    border-radius: 28px; background: #2fbf71;
    view-transition-name: gem;
}

.name {
    color: white;
    font-size: 24px; font-weight: bold;
}

@view-transition {
    navigation: auto;
    types: slide;
}

:root:active-view-transition-type(slide)::view-transition-group(*) {
    animation-duration: 0.4s;
}
```

</details>

**Descriptors**

| Descriptor | What it does |
|---|---|
| `navigation` | `auto` makes page changes view transitions. `none`, the default, leaves them as they were |
| `types` | the types the transition has, which `:active-view-transition-type()` reads. Names with spaces between them, such as `slide fade` |

**How it combines:**

- **The last rule decides,** in the last stylesheet that has one. Only the stylesheet's own text is read, not what it imports.
- **A page changing to itself, or the first page,** has no transition.
- **A page of an app inside a window with no `@view-transition`** changes at once, as it did.
- **To hear about it,** a `Navigator` has `onPageSwap` and `onPageReveal`, which get a `PageTransition`: where it came from,
  where it went, what kind of move it was (`push`, `back`, `forward`, `replace` or `reload`) and the transition. See
  [From Java](#from-java). Both fire for a plain change too, with no transition in them.

---

## :active-view-transition

A [state](../selectors/states.md) that's on while a view transition is running, and off the rest of the time. Use it for
CSS that should only apply during one:

```css
:root:active-view-transition .tooltip {
    display: none;
}
```

Sometimes you have more than one kind of change, and want different CSS for each. Going to the next page of a book and
going back a page are both view transitions, for example. Add a word of your own after the code, called a **type**:

```java
document.startViewTransition(() -> show(nextPage), "forwards");
document.startViewTransition(() -> show(lastPage), "backwards");
```

Then `:active-view-transition-type()` is only on for that word:

```css
:root:active-view-transition-type(forwards)::view-transition-group(*) {
    animation-duration: 0.6s;
}
```

Turning forwards now takes `0.6s`, and turning backwards keeps the usual quarter of a second. To match either of several
types, list them with commas.

---

## From Java

`startViewTransition` gives you back the transition, for when your Java needs to know it's over, or wants to end it
early:

```java
ViewTransition transition = document.startViewTransition(() -> list.insertAt(0, row));

transition.onFinished.connect(done -> row.addClass("settled"));   // runs when the animation ends
transition.skipTransition();                                      // or: jump to the end now
```

Skipping only skips the animation. Your change still happens.

If you start a second view transition while one is running, the first one is skipped. A transition on a
[scope](#view-transition-scope) is skipped by another on the same element only.

**What else it has**

| Member | What it is |
|---|---|
| `onUpdateCallbackDone` | fires once your code in the brackets has run, with or without an animation |
| `onReady` | fires once the new page is laid out and the animation is about to run. It never does for a skipped one |
| `onSkipped` | fires once, if there's no animation: it was skipped, or a name was on two elements |
| `onFinished` | fires once, when it's over or was skipped |
| `types()` | a set of the types, which you can change while it runs: `transition.types().add("quick")` |
| `transitionRoot()` | the element it covers: the document, or the one you started it on |
| `waitUntil(future)` | keeps it going until a `CompletionStage` is done, for pictures that are still loading |

```java
ViewTransition transition = document.startViewTransition(() -> show(next));
transition.onReady.connect(t -> sound.play());
transition.waitUntil(loadImages());       // the animation's pictures stay up until loadImages() is done
```

An animation on the pseudo-elements reaches the transition's element, with `pseudoElement()` saying which: see
[Hear about an animation from Java](animations.md#hear-about-an-animation-from-java).

**Used in:** [Lesson 9: View transitions: turn one view into another](../../animations/core/09-view-transitions.md)
