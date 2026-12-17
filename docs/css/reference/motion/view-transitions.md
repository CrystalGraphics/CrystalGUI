---
title: View transitions
description: Every part of animating a change from how the screen looked to how it looks.
sidebar_position: 5
kind: reference
---

# View transitions

<!-- remake: python tools/studio/studio.py take css/reference/motion/view-transitions -->

When you click an app on your phone, its icon seems to grow into the app's window. It isn't really one thing growing:
there was an icon before, there's a window now, and the phone animates from one to the other so you can see that they
belong together.

**A view transition does that for your UI.** Your Java makes a change that would normally happen at once, and CrystalGUI
animates from how the screen looked before it to how it looks after it. Here a small card becomes a big one:

<p><img src="../../../../images/css/reference/motion/view-transitions/view-transition.webp" alt="A clip of a small brown card with the word Rex. It grows and slides into a large gold card further right, then shrinks back" width="880"></p>

### How it works

Let's make that card, in three steps.

**1. Write how it looks before and after.** This is ordinary CSS, with nothing about animation in it. A card with the
class `big` is bigger, gold and further right:

```css
.card {
    width: 80px;
    height: 40px;
    background: #5c4526;
}

.card.big {
    width: 160px;
    height: 90px;
    margin-left: 100px;
    background: #d9a93f;
}
```

If your Java ran `card.addClass("big")` now, the card would jump: small in one frame, big in the next.

**2. Give the card a name**, with [view-transition-name](#view-transition-name):

```css
.card {
    view-transition-name: rex;
}
```

**You make up the name.** `rex` doesn't come from the card's class, its text or anything else. `banana` would work
exactly as well. It's only a label, and the next step is why CrystalGUI needs one.

**3. Make the change inside `startViewTransition`**, instead of on its own:

```java
card.document().startViewTransition(() -> card.addClass("big"));
```

That's all. When this line runs, CrystalGUI:

1. looks for every element that has a name, finds `rex`, and takes a picture of it: small, brown, on the left
2. runs your code, so the card gets the class `big`
3. looks for `rex` again, and finds it: big, gold, further right
4. because it's the same name, knows these are **the same thing before and after**, so it slides and grows the card from
   the first place to the second, while the old picture fades out

So the name is how CrystalGUI matches up *before* with *after*. It doesn't even have to be the same element: if your code
removed the card and added a brand new element named `rex` somewhere else, the old card would fly into the new one.

Your code in the brackets runs a frame or two after the call, once the picture has been taken.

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
.card {
    view-transition-name: rex;
}
```

Here's the same change twice. On the left the card has a name, so CrystalGUI knows the big card is the small one, and
moves it. On the right it has none, so as far as CrystalGUI knows, a small card disappeared and a big one appeared, and
all it can do is fade between them:

<p><img src="../../../../images/css/reference/motion/view-transitions/name.webp" alt="A clip of two scenes side by side. With view-transition-name rex, the small brown card grows and slides into the big gold one. With none, the small card fades out where it was while the big card fades in where it ends up" width="880"></p>

### When there are lots of elements

Two elements can't share a name, or CrystalGUI wouldn't know which one went where. That's awkward for a list: with fifty
rows, you'd have to make up fifty names.

`match-element` does it for you. It means *match each of these with itself*, so one rule covers every row:

```css
.list > * {
    view-transition-name: match-element;
}
```

Now move *Wolf* from the top of the list to the bottom inside `startViewTransition`. On the left, each row slides to its
new place. On the right, without the rule, the list only fades from one order to the other:

<p><img src="../../../../images/css/reference/motion/view-transitions/match-element.webp" alt="A clip of a list of three rows, Wolf, Fox and Bear, twice side by side. With match-element on every row, Wolf slides down through the other two to the bottom while Fox and Bear slide up a place, crossing it halfway, and back. With no name, the list fades from one order to the other" width="880"></p>

**Values**

| Value | What it does | Try |
|---|---|---|
| a name you make up | matches this element with whichever element has that name after the change | `view-transition-name: rex` |
| `match-element` | matches this element with itself, with no name to make up. For lists and grids | `view-transition-name: match-element` |
| `auto` | uses the element's id as its name. An element with no id works as `match-element` | `view-transition-name: auto` |
| `none` | no name, so it fades with the rest of the screen. This is the default | `view-transition-name: none` |

**How it combines:**

- **If two elements have the same name, only the first one moves.** The other fades.
- **Everything without a name fades together.** Your app's root element has the name `root` already, and that's what
  does it.
- **It's the real element that moves,** so if it's inside a container that cuts off its contents, it's still cut off on
  the way.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## ::view-transition-group, -old and -new

These change **how** the animation plays, such as how long it takes.

A view transition takes a quarter of a second unless you say otherwise. To slow the card from before down, you'd want to
write `animation-duration` on *the movement*, but the movement isn't one of your elements. So while a transition runs,
CrystalGUI adds temporary elements for each name, and these selectors choose them. For the name `rex`:

| Selector | What it chooses | What you'd set on it |
|---|---|---|
| `::view-transition-group(rex)` | the movement from the old place and size to the new ones | how long it takes, with `animation-duration`. When it starts, with `animation-delay`. How it speeds up and slows down, with `animation-timing-function` |
| `::view-transition-old(rex)` | the picture of how the card looked before, which fades out | an [animation](animations.md#animation) of your own, to make it leave some other way |
| `::view-transition-new(rex)` | how the card looks after, which is the card itself | an animation of `opacity`, to change how it comes in |

Most of the time you only want the first one. This makes the card take `1.2s`, starting and ending gently:

```css
::view-transition-group(rex) {
    animation-duration: 1.2s;
    animation-timing-function: ease-in-out;
}
```

<p><img src="../../../../images/css/reference/motion/view-transitions/group.webp" alt="A clip of the card growing and sliding twice side by side. With no rule, it takes a quarter of a second. With animation-duration 1.2s and ease-in-out, it starts slowly, speeds up and settles, taking more than a second" width="880"></p>

In the brackets, you can also write:

- `*` for every name at once: `::view-transition-group(*)`
- a class, for some of them. Give the elements `view-transition-class: panel` as well as their names, then write
  `::view-transition-group(.panel)`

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
:root:active-view-transition-type(forwards) .page {
    view-transition-name: page;
}
```

This only gives the page a name while you're going forwards. So going forwards, the page moves, and going backwards it
has no name, so it fades. To match either of several types, list them with commas.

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

If you start a second view transition while one is running, the first one is skipped.

**Used in:** no guides at the moment
