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

<p><img src="../../../../images/css/reference/motion/view-transitions/view-transition.webp" alt="A small brown card with the word Rex grows and slides into a large gold card, then shrinks back" width="600"></p>

Name what should be followed in CSS:

```css
.card {
    view-transition-name: card;
}
```

Then make the change inside `startViewTransition`:

```java
card.document().startViewTransition(() -> card.addClass("big"));
```

CrystalGUI takes a picture of each named element, runs your change, then animates. The change happens a frame or two
after the call, not during it.

- **Each name can be used once.** If two elements have the same name, only the first is followed.
- **Everything without a name fades together,** under the name `root`.
- **The element that moves is the real one.** A container that cuts off its contents still does while it moves.
- Use [transitions](transitions.md) when a single element's colours or size change. Use a view transition when an
  element moves to another place in your app, or the whole page changes.

<a id="view-transition-class"></a>

## view-transition-name

| Value | What it does | Try |
|---|---|---|
| A name | follows this element from before the change to after it | `view-transition-name: card` |
| `match-element` | follows this element, with no name for you to make up. Use it on many elements at once, such as every row of a list | `view-transition-name: match-element` |
| `auto` | follows the element by its id, and works as `match-element` if it has none | `view-transition-name: auto` |
| `none` | doesn't. This is the default | `view-transition-name: none` |

```css
.card.chosen {
    view-transition-name: card;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| a name | the element moves on its own in a view transition, to wherever the element with that name is afterwards | `view-transition-name: card` |
| `none` | the element has no part of its own, and fades with everything else | `view-transition-name: none` |

**How it combines:** a name can only be on one element at a time. To style several named elements alike, give them a
`view-transition-class` as well, as the next section shows.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

## ::view-transition-group, -old and -new

While a transition runs, CrystalGUI adds temporary elements for each name, which these selectors choose:

| Selector | What it is | What to set on it |
|---|---|---|
| `::view-transition-group(card)` | what moves and resizes | `animation-duration`, `animation-delay`, `animation-timing-function` |
| `::view-transition-old(card)` | the picture of how it looked, which fades out | any [animation](animations.md#animation) |
| `::view-transition-new(card)` | how it looks now | an animation of `opacity`, which plays on the element |

```css
::view-transition-group(card) {
    animation-duration: 0.8s;
}
```

Use `*` for every name, such as `::view-transition-group(*)`. They take a quarter of a second unless you say otherwise.

`view-transition-class: panel` puts an element in a group of your own, which `::view-transition-group(.panel)` chooses.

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

## From Java

`startViewTransition` returns the transition:

```java
ViewTransition transition = document.startViewTransition(() -> list.insertAt(0, row));
transition.onFinished.connect(done -> row.addClass("settled"));
transition.skipTransition();   // jumps to the end; the change still happens
```

**Default:** `view-transition-name: none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment
