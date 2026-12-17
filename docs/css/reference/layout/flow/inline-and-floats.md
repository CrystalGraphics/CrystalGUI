---
title: "Inline elements and floats: mix styles in one paragraph, and wrap text around a picture"
description: How to make several elements read as one paragraph, and how to flow text round an element with float and clear.
sidebar_position: 1
kind: reference
---

# Inline elements and floats: mix styles in one paragraph, and wrap text around a picture

<!-- remake: python tools/studio/studio.py take css/reference/layout/flow/inline-and-floats -->

When a villager says *Bring me **12 emeralds** before nightfall*, that's one sentence, but it has two looks: most of it
is plain, and *12 emeralds* is bold and green. **An inline element is one that sits inside a line of text like that.** It
keeps its own styles, and it wraps onto the next line with the words around it.

<p><img src="../../../../../images/css/reference/layout/flow/inline-and-floats/overview.webp" alt="The same three pieces of text twice. With display: flex they are stacked one under the other. With display: block they read as one sentence, Bring me 12 emeralds before nightfall, with 12 emeralds bold and green" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* overview */
.card {
    width: 352px; height: 200px;
    align-items: center; justify-content: center;
}
.quest { width: 290px; }

/* float */
.card { height: 250px; }
.note { display: block; width: 310px; }
.pic {
    width: 104px; height: 104px;
    margin: 4px 12px 4px 0;
}
```

</details>

A **float** is the other thing this page is about. In a newspaper, a photo sits against one side of a column and the
story's lines go round it. A floated element does the same: it moves to one side, and the text beside it makes room.

<p><img src="../../../../../images/css/reference/layout/flow/inline-and-floats/float.webp" alt="A paragraph with a gold square in it, twice. Floated left, the square is at the top left and the words go round its right side and under it. Floated right, the square is at the top right and the words go round its left side" width="880"></p>

### How it works

Let's write the villager's line. It's three `UIText`s, because the middle one needs its own colour, and the spaces
between words are just part of the text:

```java
UIElement quest = new UIElement();                     // the paragraph
quest.addClass("quest");
quest.append(new UIText("Bring me "));                 // its pieces
UIText amount = new UIText("12 emeralds");
amount.addClass("amount");
quest.append(amount);
quest.append(new UIText(" before nightfall."));
```

With no CSS, the three pieces are in a column, one under the other, as the elements in any container are. **One line of
CSS makes them a sentence: give the container `display: block`.** Then style the piece that should stand out:

```css
.quest {
    display: block;
}

.amount {
    color: #5fbf4a;
    font-weight: bold;
}
```

You never have to tell a `UIText` that it's inline. Text next to other text in a `display: block` container joins it by
itself.

### Things you can make

Once text can change style halfway through a sentence, a lot of game UI opens up:

<p><img src="../../../../../images/css/reference/layout/flow/inline-and-floats/make.webp" alt="Four UIs made with inline text and floats. A chat line with Steve in blue saying he found 12 diamonds in green. A villager's speech with their portrait floated to the left and the text wrapping round it. A hint saying press E to open your bag, with E drawn as a key. A parchment lore page with a dragon floated to the right of its story" width="880"></p>

- **A chat line:** the name, the message and the item are three `UIText`s in one `display: block` container.
- **NPC dialogue:** the portrait has `float: left`, so the lines start beside it and come back to full width under it.
- **A key hint:** the key is `inline-block`: it sits in the sentence like a word, but has its own size and border.
- **A lore page:** `float: right` on the picture, and the story does the rest.

<details>
<summary>The CSS for these</summary>

**A chat line**

```css
.p {
    width: 240px;
    display: block;
    padding: 16px;
    border-radius: 16px; background: #1d2431;
}
.p text { font-size: 20px; white-space: normal; }
.name { color: #7cc4ff; font-weight: bold; }
.gem { color: #5eead4; font-weight: bold; }
```

**NPC dialogue**

```css
.p {
    width: 250px;
    display: block;
    padding: 14px;
    border-radius: 16px; background: #1d2431;
}
.p text { font-size: 17px; white-space: normal; }
.face {
    width: 78px; height: 78px;
    float: left; align-items: center; justify-content: center;
    margin: 0 12px 4px 0;
    border-radius: 14px; background: #6b5a8e;
}
.face text { font-size: 48px; }
```

**A key hint**

```css
.p {
    width: 236px;
    display: block;
    padding: 18px;
    border-radius: 16px; background: #1d2431;
}
.p text { font-size: 21px; white-space: normal; }
.key {
    display: inline-block;
    padding: 6px 12px;
    border: 2px solid #94a3b8; border-radius: 9px; background: #3b475c;
}
```

**A lore page**

```css
.p {
    width: 254px;
    display: block;
    padding: 14px;
    border-radius: 10px; background: #f0e2bf;
}
.p text {
    color: #4a3a1c;
    font-size: 16px; white-space: normal;
}
.pic {
    width: 92px; height: 92px;
    float: right; align-items: center; justify-content: center;
    margin: 0 0 6px 12px;
    border-radius: 50%; background: #d9bf8a;
}
.pic text { font-size: 56px; }
```

</details>

### When to use it

Use it when some words in running text need to look or behave differently from the rest: a player's name in a chat line,
a price in a description, a key to press in a hint. If the pieces are separate things in a row, such as buttons in a
toolbar, use [flexbox](../basics/flexbox.md), which can space them and line them up.

| Set it on | Property | What it does |
|---|---|---|
| the container | [display](#display-block-on-the-container): `block` | makes the text inside it one paragraph |
| a piece | [display](#display-inline): `inline` | an element of yours joins the paragraph, words and all |
| a piece | [display](#display-inline-block): `inline-block` | an element of yours sits in the paragraph as one piece |
| a piece | [float](#float) | takes the element to one side, with the text going round it |
| a piece | [clear](#clear) | starts a floated element below the floats before it |

---

## display: block on the container

A container becomes a paragraph when its own `display` is `block`. [display](../basics/display-and-visibility.md#display) starts as
`flex`, so this is always a line you write.

What's inside then sorts itself:

| Directly inside the container | What it does |
|---|---|
| a `UIText` with no `display` set | joins the paragraph |
| an element with `display: inline` | joins the paragraph, with the text inside it |
| an element with `display: inline-block` | sits in the paragraph as one piece |
| an element with a [float](#float) | goes to one side of the paragraph |
| any other element, such as a panel | takes a line of its own. Text before it is one paragraph, and text after it is another |

**Each piece keeps its own** [color](../../text/effects.md#color), [font-family](../../text/fonts.md#font-family),
[font-weight](../../text/fonts.md#font-weight), [font-style](../../text/fonts.md#font-style) and
[text-shadow](../../text/effects.md#text-shadow). A [stroke](../../text/effects.md#stroke) is the exception: the paragraph takes
it from its first piece and draws it round every word. Set it on the container, and every piece inherits the same one.

[gap](../basics/flexbox.md#gap) does nothing in a paragraph. The space between two words is the space in your text.

The paragraph wraps as one, wherever its pieces break. Here's the quest's sentence at two widths, with *12 emeralds* in
the middle as a piece of its own:

<p><img src="../../../../../images/css/reference/layout/flow/inline-and-floats/wrap.webp" alt="The sentence Bring me 12 emeralds before nightfall on a slate card, twice. 290 pixels wide, it fits on two lines. 160 pixels wide, it takes four, and 12 emeralds, bold and green, breaks between its words like the rest" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 220px;
    align-items: center; justify-content: center;
}
.quest { display: block; }
```

</details>

---

## display: inline

Makes an element of yours join the paragraph around it, with whatever text is inside it. Use it when the piece is more
than one `UIText`, or when several words should share one background.

This puts a dark strip behind a warning, in the middle of a sentence:

```java
UIElement hint = new UIElement();
hint.addClass("hint");
hint.append(new UIText("Whatever you do, "));
UIElement warning = new UIElement();
warning.addClass("warning");
warning.append(new UIText("don't look an enderman in the eye"));
hint.append(warning);
hint.append(new UIText(" until your helmet is on."));
```

```css
.hint {
    display: block;
    width: 260px;
}

.warning {
    display: inline;
    background: #4a2b6b;
    padding: 0px 4px;
}
```

The warning starts after *Whatever you do,* and is too long for what's left of that line, so it breaks onto the next
lines, like any other words.

Without `display: inline`, the warning is an ordinary element, so it takes a line of its own and the sentence is split
in three:

<p><img src="../../../../../images/css/reference/layout/flow/inline-and-floats/inline.webp" alt="The enderman hint twice. Without display inline, the purple warning is a block on its own line between the two halves of the sentence. With it, the warning runs on in the middle of the sentence, and its purple strip follows the words onto a second line" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 240px;
    align-items: center; justify-content: center;
}
.hint { display: block; width: 260px; }
.warning { padding: 0px 4px; }
```

</details>

**How it combines:**

- **Each line gets its own piece of the element.** A [background](../../images/backgrounds.md#background),
  [border](../../borders/borders-and-corners.md#border) or [box-shadow](../../borders/box-shadow.md#box-shadow) follows the
  words onto each line, and doesn't fill the rectangle between them.
- **Players click the words.** A click in the empty space at the end of a line doesn't hit the element.
- **Its padding, border and margin make room on the left, before its first word, and on the right, after its last.**
  Use lengths such as `4px` there. A percentage makes no room.
- **Its [width](../basics/size.md#width) and [height](../basics/size.md#height) do nothing,** because it's as big as its words. To give it a
  size, use [inline-block](#display-inline-block).

**Default:** a `UIText` is inline by itself. Any other element isn't, until you write this · **Inherited:** no ·
**Animates:** no

---

## display: inline-block

Makes an element sit in the paragraph as one piece, the way a single letter would. It has a size of its own and never
breaks across lines. It's for a small picture, an item or a key cap in the middle of a sentence.

```java
UIElement hint = new UIElement();
hint.addClass("hint");
hint.append(new UIText("Press "));
UIElement key = new UIElement();
key.addClass("key");
key.append(new UIText("E"));
hint.append(key);
hint.append(new UIText(" to open your inventory."));
```

```css
.hint {
    display: block;
}

.key {
    display: inline-block;
    padding: 6px 10px;
    border: 2px solid #8b8b8b;
    border-radius: 4px;
}
```

The `E` has a grey border round it, like a key on a keyboard, and the sentence carries on after it. If the key doesn't
fit at the end of a line, the whole key moves to the next one.

The same key with `display: inline` is only as tall as its letter: its border hugs the `E` and its padding pushes the
words apart, but not the lines. With `inline-block` it's a box of its own, and the line grows to fit it:

<p><img src="../../../../../images/css/reference/layout/flow/inline-and-floats/inline-block.webp" alt="Press E to open your inventory, twice. With display inline, the E's grey border is tight round the letter. With inline-block, the E is a key cap with room above and below it, and the line is taller" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 200px;
    align-items: center; justify-content: center;
}
.hint { display: block; width: 290px; }
```

</details>

**How it combines:**

- It takes [width](../basics/size.md#width), [height](../basics/size.md#height), [padding](../basics/spacing.md#padding) and
  [margin](../basics/spacing.md#margin) like any element, and makes its line taller if it's taller than the words.
- Without a width, it's as wide as its contents.
- `inline-flex` and `inline-grid` are the same from outside. They differ in how they arrange what's inside them:
  as a [flexbox](../basics/flexbox.md) or as a [grid](../basics/grid.md).

**Default:** no element is an `inline-block` until you write it · **Inherited:** no · **Animates:** no

---

## float

Moves an element to the left or the right of its paragraph, and makes the paragraph's lines go round it. When the text
gets past the bottom of the element, the lines are full width again.

```java
UIElement entry = new UIElement();
entry.addClass("entry");
UIElement portrait = new UIElement();
portrait.addClass("portrait");
entry.append(portrait);
entry.append(new UIText(story));
```

```css
.entry {
    display: block;
    width: 260px;
}

.portrait {
    float: left;
    width: 72px;
    height: 72px;
    margin-right: 10px;
    background: url("mymod:textures/gui/villager.png");
    background-size: cover;
}
```

The portrait is in the top left corner. The story's first lines start `10px` to the right of it, and the lines below it
start at the left edge.

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | the element doesn't float | `float: none` |
| `left` | the element goes against the left side, and lines go round its right | `float: left` |
| `right` | the element goes against the right side, and lines go round its left | `float: right` |
| `inline-start` | the same as `left` | `float: inline-start` |
| `inline-end` | the same as `right` | `float: inline-end` |

**How it combines:**

- **The container needs `display: block`,** as for any paragraph. In a flexbox or a grid, `float` does nothing.
- **A float always starts at the top of the paragraph,** wherever it is among the pieces in your Java. On the web, a
  float that comes after some text starts on that text's line instead.
- **A margin keeps the words off it.** The lines go round the element's margin, so `margin-right` on a left float is the
  space between the picture and the words.
- **Two floats on the same side sit next to each other.** If there isn't room for the second, it goes below the first.
- **A float only moves the text in its own container.** Text in the next panel down doesn't go round it. The container
  is always tall enough to hold the float, even if its text is shorter.
- **An element with `position: absolute` doesn't float.** It has left the paragraph already.

**Default:** `none` · **Inherited:** no · **Animates:** no

---

## clear

Goes on a floated element, and starts it below the floats before it, instead of beside them. Two portraits that both
float left sit side by side. With `clear: left` on the second, they're one above the other:

```css
.portrait {
    float: left;
    width: 48px;
    height: 48px;
}

.portrait.second {
    clear: left;
}
```

<p><img src="../../../../../images/css/reference/layout/flow/inline-and-floats/clear.webp" alt="Two gold portraits floated left at the start of a short story, twice. With clear none, they sit side by side and the lines go round both. With clear left on the second, it starts below the first, and the lines go round the two of them stacked" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 240px;
    align-items: center; justify-content: center;
}
.note { display: block; width: 300px; }
.portrait {
    width: 48px; height: 48px;
    float: left;
    margin-right: 8px; margin-bottom: 6px;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | the element goes beside earlier floats if there's room | `clear: none` |
| `left` | it starts below every earlier float on the left | `clear: left` |
| `right` | it starts below every earlier float on the right | `clear: right` |
| `both` | it starts below every earlier float, on either side | `clear: both` |
| `inline-start` | the same as `left` | `clear: inline-start` |
| `inline-end` | the same as `right` | `clear: inline-end` |

**How it combines:** it only does something on an element that has a [float](#float) of its own. To start ordinary
contents below a float, put them in the next container.

**Default:** `none` · **Inherited:** no · **Animates:** no

