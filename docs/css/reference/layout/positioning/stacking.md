---
title: Stacking
description: Every value for choosing which element draws on top.
sidebar_position: 2
kind: reference
---

# Stacking

<!-- remake: python tools/studio/studio.py take css/reference/layout/positioning/stacking -->

*Why is this behind that?* It's one of the most asked questions in all of CSS, and this page is the answer.

When two elements overlap, one of them has to draw on top. Normally it's whichever comes later, like cards dealt onto a
table: the last one down covers the others. **[z-index](#z-index) lets you change that.** A bigger number is nearer to
you.

And when you've set `z-index: 999` and the thing is *still* behind, that's a
[stacking context](#stacking-contexts), which is further down.

### Things you can make

A surprising amount of nice-looking UI is just things overlapping in the right order:

<p><img src="../../../../../images/css/reference/layout/positioning/stacking/make.webp" alt="Four UIs made by overlapping elements. A hand of three cards with the middle one raised in front of the other two. Three round avatars overlapping like a party list. A dialog box asking to delete a world, on top of a dimmed menu. A sale ribbon lying over the corner of a shop item" width="880"></p>

- **A hand of cards:** the middle card has `z-index: 1`, so it's in front of the one dealt after it.
- **A party list:** a negative `margin-left` makes them overlap, and descending `z-index` puts the leader on top.
- **A confirm dialog:** a see-through black layer over the menu, and the dialog over that.
- **A sale ribbon:** it comes after the item and has a `z-index`, so it lies over the corner.

<details>
<summary>The CSS for these</summary>

**A hand of cards**

```css
.hand {
    position: relative;
    width: 256px; height: 180px;
}
.c {
    position: absolute; top: 30px;
    width: 106px; height: 140px;
    align-items: center; justify-content: center;
    border: 4px solid #f1f5f9; border-radius: 16px;
}
.c text { font-size: 54px; }
.a { left: 6px; background: #4a6a8a; }
.b {
    left: 75px; top: 8px; z-index: 1;
    background: #7a3b46;
}
.d { left: 144px; background: #6b5a8e; }
```

**A party list**

```css
.row { flex-direction: row; }
.p {
    width: 106px; height: 106px;
    align-items: center; justify-content: center;
    border: 5px solid #2b3445; border-radius: 50%;
}
.p text { font-size: 58px; }
.a { z-index: 3; background: #b4632f; }
.b {
    z-index: 2;
    margin-left: -34px;
    background: #4a6a8a;
}
.c {
    z-index: 1;
    margin-left: -34px;
    background: #6b5a2e;
}
```

**A confirm dialog**

```css
.menu {
    position: relative;
    width: 256px; height: 196px;
    justify-content: center; gap: 10px;
    padding: 18px;
    border-radius: 18px; background: #1d2431;
}
.b {
    height: 42px;
    align-items: center; justify-content: center;
    border-radius: 11px; background: #3b475c;
}
.shade {
    position: absolute; inset: 0; z-index: 1;
    border-radius: 18px; background: rgb(0 0 0 / 62%);
}
.dialog {
    position: absolute; left: 16px; right: 16px; top: 66px; z-index: 2;
    align-items: center;
    padding: 20px 8px;
    border-radius: 16px; background: #f1f5f9;
}
.dialog text {
    color: #1e293b;
    font-size: 17px; font-weight: bold;
}
```

**A sale ribbon**

```css
.item {
    position: relative;
    width: 176px; height: 176px;
    align-items: center; justify-content: center;
    border-radius: 26px; background: #1d2431;
}
.e { font-size: 100px; }
.tag {
    position: absolute; top: 8px; right: -28px; z-index: 1;
    align-items: center;
    padding: 10px 26px;
    border-radius: 12px; background: #d9a93f;
    transform: rotate(18deg);
}
.tag text {
    color: #241c08;
    font-size: 22px; font-weight: bold;
}
```

</details>

---

## z-index

Chooses what draws on top when elements overlap. A bigger number is nearer the player.

```css
.card:hover {
    z-index: 1;
}
```

Only the order of the numbers matters, so `3`, `2` and `1` stack the same way as `30`, `20` and `10`:

<img src="../../../../../images/css/reference/layout/positioning/stacking/z-index.webp" alt="Three overlapping cards. With no z-index, later ones cover earlier ones. Giving the first or second z-index: 1 brings it to the front. Giving the third -1 puts it behind. Giving them 3, 2 and 1 reverses the order" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.z4 .one { z-index: 3; }
.z4 .two { z-index: 2; }
.z4 .three, .z1 .one, .z2 .two { z-index: 1; }
.deck {
    width: 150px; height: 130px;
    isolation: isolate;
}
.c {
    position: absolute;
    width: 74px; height: 74px;
    align-items: center; justify-content: center;
}
.one { left: 8px; top: 8px; }
.two { left: 38px; top: 28px; }
.three { left: 68px; top: 48px; }
.z3 .three { z-index: -1; }
```

</details>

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

<img src="../../../../../images/css/reference/layout/positioning/stacking/contexts.webp" alt="Element A holds a pop-up with z-index 999, and element B beside it has z-index 2. When A has no z-index, the pop-up is on top of B. When A has z-index 1, B covers the pop-up. When A has z-index 3, A and its pop-up are both above B" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.deck {
    width: 190px; height: 160px;
    padding: 0;
    isolation: isolate;
}
.a, .b {
    position: absolute;
    width: 112px; height: 100px;
    align-items: flex-start;
    padding: 6px 10px;
}
.a { left: 10px; top: 14px; }
.b {
    left: 66px; top: 46px; z-index: 2;
    align-items: flex-end; justify-content: flex-end;
}
.pop {
    position: absolute; left: 40px; top: 46px; z-index: 999;
    width: 90px; height: 38px;
    align-items: center; justify-content: center;
}
.k1 .a { z-index: 1; }
.k2 .a { z-index: 3; }
```

</details>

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

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.outer {
    width: 200px; height: 130px;
    align-items: center; justify-content: center;
}
.tray {
    width: 160px; height: 90px;
    align-items: center; justify-content: center;
}
.shadow-card {
    position: absolute; left: 12px; top: -10px; z-index: -1;
    width: 100px; height: 110px;
}
.front { padding: 10px 20px; }
.b { isolation: isolate; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | the element is only a stacking context if something else makes it one | `isolation: auto` |
| `isolate` | it's always one | `isolation: isolate` |

**How it combines:** it also keeps [mix-blend-mode](../../images/blend-modes.md#mix-blend-mode) inside the element.

**Default:** `auto` · **Inherited:** no · **Animates:** no

