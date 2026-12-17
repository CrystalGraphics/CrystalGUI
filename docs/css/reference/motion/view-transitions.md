---
title: View transitions
description: Every part of animating a change from how the screen looked to how it looks.
sidebar_position: 5
kind: reference
---

# View transitions

<!-- remake: python tools/studio/studio.py take css/reference/motion/view-transitions -->

When your Java changes the screen, such as moving a card or opening a page, it happens at once. A **view transition**
animates the change instead: elements move and resize from where they were to where they are now, and fade from how
they looked to how they look.

You need two things. In CSS, name the element to follow:

```css
.card {
    view-transition-name: card;
}
```

In Java, make the change inside `startViewTransition`:

```java
card.document().startViewTransition(() -> card.addClass("big"));
```

Here `.card.big` is wider, taller, further right and gold. Without the transition the card would jump there. With it,
it grows and slides:

<p><img src="../../../../images/css/reference/motion/view-transitions/view-transition.webp" alt="A clip of a small brown card with the word Rex. It grows and slides into a large gold card further right, then shrinks back" width="880"></p>

CrystalGUI takes a picture of each named element, runs your change, then animates from the picture to the element as it
is now. The change happens a frame or two after the call, not during it.

Use [transitions](transitions.md) when one element's colours or size change and it stays where it is. Use a view
transition when an element moves to another place in your app, or the whole page changes.

---

<a id="view-transition-class"></a>
## view-transition-name

Says which elements a view transition follows on their own. Everything without a name cross-fades together, as one
picture called `root`.

```css
.card {
    view-transition-name: card;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| a name | follows this element from before the change to after it, to wherever the element with that name is afterwards | `view-transition-name: card` |
| `match-element` | follows this element, with no name for you to make up. Use it on many elements at once, such as every row of a list | `view-transition-name: match-element` |
| `auto` | follows the element by its id, and works as `match-element` if it has none | `view-transition-name: auto` |
| `none` | doesn't follow it: it fades with everything else. This is the default | `view-transition-name: none` |

Here's the same change twice, on one clock. The card on the left has a name, and grows and slides. The one on the
right has `none`, so it fades from its old place to its new one:

<p><img src="../../../../images/css/reference/motion/view-transitions/name.webp" alt="A clip of two scenes side by side. With view-transition-name card, the small brown card grows and slides into the big gold one. With none, the small card fades out where it was while the big card fades in where it ends up" width="880"></p>

`match-element` is the way to follow every row of a list. Here the list's Java moves *Wolf* from the top to the bottom
inside `startViewTransition`, and each row slides to its new place:

```css
.list > * {
    view-transition-name: match-element;
}
```

<p><img src="../../../../images/css/reference/motion/view-transitions/match-element.webp" alt="A clip of a list of three rows, Wolf, Fox and Bear, twice side by side. With match-element on every row, Wolf slides down through the other two to the bottom while Fox and Bear slide up a place, crossing it halfway, and back. With no name, the list fades from one order to the other" width="880"></p>

**How it combines:**

- **A name can only be on one element at a time.** If two elements have the same name, only the first is followed.
- **The element that moves is the real one,** so a container that cuts off its contents still does while it moves.
- **To style several named elements alike,** give them a `view-transition-class` as well, such as
  `view-transition-class: panel`. The next section chooses a class with `::view-transition-group(.panel)`.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## ::view-transition-group, -old and -new

While a transition runs, CrystalGUI adds temporary elements for each name, which these selectors choose:

| Selector | What it is | What to set on it |
|---|---|---|
| `::view-transition-group(card)` | what moves and resizes | `animation-duration`, `animation-delay`, `animation-timing-function` |
| `::view-transition-old(card)` | the picture of how it looked, which fades out | any [animation](animations.md#animation) |
| `::view-transition-new(card)` | how it looks now | an animation of `opacity`, which plays on the element |

Use `*` for every name, such as `::view-transition-group(*)`, or a class, such as `::view-transition-group(.panel)`.
**A transition takes a quarter of a second unless you say otherwise.** Here the same card is timed two ways:

```css
::view-transition-group(card) {
    animation-duration: 1.2s;
    animation-timing-function: ease-in-out;
}
```

<p><img src="../../../../images/css/reference/motion/view-transitions/group.webp" alt="A clip of the card growing and sliding twice side by side. With no rule, it takes a quarter of a second. With animation-duration 1.2s and ease-in-out, it starts slowly, speeds up and settles, taking more than a second" width="880"></p>

---

## :active-view-transition

While a view transition runs, `:root:active-view-transition` matches. Give `startViewTransition` words of your own,
called **types**, and `:active-view-transition-type()` matches those, so one change can move differently from another:

```java
document.startViewTransition(() -> show(next), "forwards");
```

```css
:root:active-view-transition-type(forwards) .page {
    view-transition-name: page;
}
```

Here `.page` is only followed while a `forwards` transition runs. List several types with commas to match any of them.

---

## From Java

`startViewTransition` returns the transition, so your Java can follow it or end it early:

```java
ViewTransition transition = document.startViewTransition(() -> list.insertAt(0, row));
transition.onFinished.connect(done -> row.addClass("settled"));
transition.skipTransition();   // jumps to the end; the change still happens
```

**Used in:** no guides at the moment
