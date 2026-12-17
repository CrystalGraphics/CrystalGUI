---
title: Stacking
description: Every value for choosing which element draws on top.
sidebar_position: 2
kind: reference
---

# Stacking

<!-- remake: python tools/studio/studio.py take css/reference/layout/positioning/stacking -->

Which element draws on top when two overlap, and why a big z-index sometimes does nothing.

---

## z-index

Chooses what draws on top when elements overlap. A bigger number is nearer the player.

```css
.card:hover {
    z-index: 1;
}
```

Only the order of the numbers matters, so `3`, `2` and `1` stack the same way as `30`, `20` and `10`:

<img src="../../../../../images/css/reference/layout/positioning/stacking/z-index.webp" alt="Three overlapping cards. With no z-index, later ones cover earlier ones. Giving the first or second z-index: 1 brings it to the front. Giving the third -1 puts it behind. Giving them 3, 2 and 1 reverses the order" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | the usual order: later elements cover earlier ones, and absolute elements cover the ones in line | `z-index: auto` |
| A whole number | above elements with a smaller number. A negative one goes behind the elements with none | `z-index: 1` |

**How it combines:**

- **It works on every element,** not only positioned ones.
- **Numbers are only compared inside the same [stacking context](#stacking-contexts),** which the next section explains.
- Players click whatever is drawn on top.
- Tooltips, menus and other popups are above all of this.

**Default:** `auto` · **Inherited:** no · **Animates:** yes

---

## Stacking contexts

Think of two folders of papers on a desk. You can shuffle the papers inside a folder, but none of them can get above a
folder that's lying on top of their own. **A stacking context is an element that works like a folder:** everything
inside it is stacked among itself first, and then the whole element takes one place among its neighbours. No element
outside can come between its contents, and nothing inside can get out.

Here are two overlapping elements, `A` and `B`, with a small pop-up inside `A`:

```java
UIElement a = new UIElement(), b = new UIElement(), popup = new UIElement();
a.addClass("a");
b.addClass("b");
popup.addClass("popup");
a.append(popup);                      // the pop-up is inside A
board.append(a);
board.append(b);
```

```css
.a, .b  { position: absolute; }
.popup  { position: absolute; z-index: 999; }
.b      { z-index: 2; }
.a      { z-index: 1; }               /* this line makes A a stacking context */
```

<img src="../../../../../images/css/reference/layout/positioning/stacking/contexts.webp" alt="Element A holds a pop-up with z-index 999, and element B beside it has z-index 2. When A has no z-index, the pop-up is on top of B. When A has z-index 1, B covers the pop-up. When A has z-index 3, A and its pop-up are both above B" width="720">

- **With no `z-index` on `A`,** it isn't a stacking context. The pop-up's `999` is compared with `B`'s `2`, and wins.
- **With `z-index: 1` on `A`,** it is one. The `999` only counts inside `A`. Outside, there's just `A` at `1` against
  `B` at `2`, so `B` covers the pop-up.
- **With `z-index: 3` on `A`,** the whole folder is above `B`, pop-up and all.

**So when a big `z-index` does nothing, look at the elements around it.** One of them is a stacking context that sits
below what you're trying to cover.

**Inside a stacking context, from back to front:**

1. the element's own background
2. elements with a negative `z-index`
3. elements in line
4. [absolute](position.md#position) elements, and other stacking contexts, with no `z-index` or `0`
5. elements with a positive `z-index`

**What makes one:**

- the outermost element of your UI, and each popup
- a `z-index` other than `auto`
- [opacity](../../images/filters.md#opacity) below `1`
- [transform](../../motion/transforms.md#transform), [filter](../../images/filters.md#filter),
  [backdrop-filter](../../images/filters.md#backdrop-filter), [mask](../../images/masks-and-clipping.md#mask) or
  [mix-blend-mode](../../images/blend-modes.md#mix-blend-mode)
- [will-change](../../motion/transforms.md#will-change) naming `transform`, `opacity` or `filter`
- [isolation](#isolation): `isolate`

Several of these are easy to add without meaning to stack anything, such as fading a panel with `opacity`.

---

## isolation

Makes an element a [stacking context](#stacking-contexts), without changing how it looks.

```css
.tray {
    isolation: isolate;
}
```

A shine inside the tray has `z-index: -1`, so that it sits behind the card. A negative number goes to the back of the
nearest stacking context. Without `isolation` the tray isn't one, so the shine goes behind the tray's own background
too, and disappears. With it, the shine stops just in front of the tray's background:

<img src="../../../../../images/css/reference/layout/positioning/stacking/isolation.webp" alt="A tray holding a card and a gold shine behind it. Without isolation the shine isn't visible. With isolation: isolate it shows on the tray, behind the card" width="560">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | the element is only a stacking context if something else makes it one | `isolation: auto` |
| `isolate` | it's always one | `isolation: isolate` |

**How it combines:** it also keeps [mix-blend-mode](../../images/blend-modes.md#mix-blend-mode) inside the element.

**Default:** `auto` · **Inherited:** no · **Animates:** no

