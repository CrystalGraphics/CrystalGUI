---
title: "Selectors: choose which elements a rule styles"
description: "Every way to choose elements in CSS: types, classes, ids, combinators, :nth-child, :not, :is, :where and :has."
sidebar_position: 3
kind: reference
---

# Selectors: choose which elements a rule styles

<!-- remake: python tools/studio/studio.py take css/reference/selectors/selectors -->

Every rule in a stylesheet has two halves. The half in the curly brackets says *what to do*. **The half in front of them
says *who to do it to*, and that's the selector.**

```css
.slot {                      /* the selector: every element with the class slot */
    background: #3b475c;     /* what to do to them */
}
```

A selector can be as blunt as *every piece of text*, or as fussy as *every shop card that has a sale sticker in it*. And
a lot of things you might reach for Java to do are one selector. None of these four needs a line of code to find the
right elements:

<p><img src="../../../../images/css/reference/selectors/selectors/overview.webp" alt="Four UIs, each made with one selector. A leaderboard whose even rows are lighter, from .r:nth-child(even). An inventory whose empty slots are faded, from .s:empty. A shop whose sold out potion is darkened, from .c:has(.sold). A pause menu whose last button, Quit, is red, from .k:last-child" width="880"></p>

<details>
<summary>The rules that do it</summary>

```css
.r:nth-child(even) { background: #3b475c; }

.s:empty {
    background: #2b3445; border-color: #56657f; opacity: 0.55;
}

.c:has(.sold) { background: #1d2431; opacity: 0.45; }

.k:last-child { background: #a33f4a; }
```

</details>

Add a player to that leaderboard and the stripes carry on. Put an item in a faded slot and it stops being faded. That's
the reason to learn these.

This page is for looking one up. [Lesson 2: Use selectors to choose which elements your CSS changes](../../core/02-choose-elements-with-selectors.md)
teaches them from the start, with a quest board to try each one on.

| You want to choose | Use |
|---|---|
| every button, or every piece of text | a [type](#type) |
| elements you've given a name to, such as your rare items | a [class](#class) |
| one particular element | an [id](#id) |
| everything | [*](#everything) |
| an element that's two things at once | [selectors with nothing between them](#several-at-once) |
| either of two things | a [comma](#several-at-once) |
| elements inside another one | a [space or >](#inside-another-element) |
| elements that come after another one | [+ or ~](#after-another-element) |
| the first or the last | [:first-child and :last-child](#first-child-last-child-and-only-child) |
| every other one, or every third | [:nth-child()](#nth-child-and-nth-last-child) |
| the second heading, ignoring what's between | [:nth-of-type()](#the-of-type-selectors) |
| the empty ones | [:empty](#empty) |
| all except some | [:not()](#not) |
| any of a few | [:is() or :where()](#is-and-where) |
| an element because of what's inside it | [:has()](#has) |

In the pictures on this page, **whatever the selector chooses is painted gold.**

---

## The four basic selectors

Here's a loot panel: a heading and four slots. Your Java gives the middle two a class, and the last one an id:

```java
UIText heading = new UIText("Loot");   // its type is text, because it's a UIText

slot2.addClass("rare");
slot3.addClass("rare");
slot4.setId("boss");
```

And here's what each kind of selector picks out of it:

<p><img src="../../../../images/css/reference/selectors/selectors/basic.webp" alt="The same loot panel four times, with what each selector chooses painted gold. text paints the word Loot. .rare paints the middle two slots. #boss paints the last slot. The asterisk paints everything: the panel, the word, the row and all four slots" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

Each card has one rule, which paints whatever the selector chooses gold:

```css
text {
    background: #d9a93f;
}

.rare {
    background: #d9a93f;
}

#boss {
    background: #d9a93f;
}

* {
    background: #d9a93f;
}
```

</details>

---

### Type

A name on its own chooses **every element of that kind**. An element's type comes from its Java class, so there's nothing
to add to your Java: a `UIText` is a `text`, a `Button` is a `button` and a plain `UIElement` is an `element`.

```css
text {
    color: gold;
}
```

[Element types](../element-types.md) lists the rest. A type from another mod has that mod's name in front, with a bar:
`mymod|gauge`.

---

### Class

A dot, then a name, chooses **every element with that class**. You make the name up, and give it to elements in Java with
`addClass`. Any number of elements can share one, and one element can have several.

```java
sword.addClass("rare");
```

```css
.rare {
    border-color: gold;
}
```

This is the one you'll use most.

---

### Id

A hash, then a name, chooses **the one element with that id**. Set it in Java with `setId`, without the hash.

```java
slot.setId("boss");
```

```css
#boss {
    border-color: tomato;
}
```

An element has one id at most, and no two elements should share one. If there might ever be a second, use a class.

---

<a id="everything"></a>
### * (everything)

An asterisk chooses **every element**, whatever it is.

```css
* {
    outline: 1px solid red;
}
```

It's rarely what you want to ship, and it's very good for finding out why a layout is wrong: that rule draws the edges of
everything on the screen.

---

## Several at once

**With nothing between them, selectors describe one element that is all of those things.** With a comma between them, the
rule is for elements that are **any** of them.

```css
.food.rare {                 /* food that is also rare */
    border-color: gold;
}

.food, .rare {               /* food, and also anything rare */
    border-color: gold;
}
```

<p><img src="../../../../images/css/reference/selectors/selectors/together.webp" alt="A sword, a bow, an apple and a cake, where the bow and the cake are rare, and the apple and the cake are food. .food.rare paints only the cake, which is both. .food, .rare paints the bow, the apple and the cake" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

Each card has one rule, which paints whatever the selector chooses gold:

```css
.food.rare {
    background: #d9a93f;
}

.food, .rare {
    background: #d9a93f;
}
```

</details>

A type goes first, if there is one: `button.rare` is a button with the class `rare`, and `button.rare#buy` is that button
only if its id is `buy` too.

---

## Combinators

A **combinator** is what you put between two selectors to say how the two elements are related. There are four, and the
easiest way to see them is side by side. Here's a bag with five slots, two of them inside a pouch:

```java
bag.append(slot1, pouch, slot4, slot5);
pouch.append(slot2, slot3);
```

<p><img src="../../../../images/css/reference/selectors/selectors/combinators.webp" alt="Five numbered slots in a bag, with slots 2 and 3 inside a dashed pouch. .bag .s paints all five. .bag &gt; .s paints 1, 4 and 5, which are directly in the bag. .pouch + .s paints only 4, straight after the pouch. .pouch ~ .s paints 4 and 5, everything after the pouch" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

Each card has one rule, which paints whatever the selector chooses gold:

```css
.bag .s {
    background: #d9a93f;
}

.bag > .s {
    background: #d9a93f;
}

.pouch + .s {
    background: #d9a93f;
}

.pouch ~ .s {
    background: #d9a93f;
}
```

</details>

---

### Inside another element

**A space means anywhere inside**, however deep. **`>` means directly inside**, with nothing in between.

```css
.bag .s {                    /* 1, 2, 3, 4 and 5 */
    background: gold;
}

.bag > .s {                  /* 1, 4 and 5: slots 2 and 3 are in the pouch */
    background: gold;
}
```

Use a space until it catches something you didn't mean, then tighten it to `>`.

---

### After another element

These two look sideways instead of down. Both elements have to be directly inside the same container, and **after** means
appended later in your Java. **`+` means straight after**, and **`~` means anywhere after**.

```css
.pouch + .s {                /* 4 */
    background: gold;
}

.pouch ~ .s {                /* 4 and 5 */
    background: gold;
}
```

Neither can choose an element that comes before. For that, turn it round with [:has()](#has).

---

## By position

These choose an element by where it comes among the elements directly inside the same container, in the order your Java
appended them. Add or remove elements and they're worked out again, so there are no classes to keep up to date.

---

### :first-child, :last-child and :only-child

The first one in its container, the last one, and one that has its container to itself. Here there are two rows, and the
second row has a single slot, which is all three:

```java
top.append(slot1, slot2, slot3, slot4);
bottom.append(slot5);
```

<p><img src="../../../../images/css/reference/selectors/selectors/first-last-only.webp" alt="Two rows: one with slots 1 to 4, and one with slot 5 alone. :first-child paints 1 and 5. :last-child paints 4 and 5. :only-child paints just 5. :not(:only-child) paints 1 to 4" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

Each card has one rule, which paints whatever the selector chooses gold:

```css
.s:first-child {
    background: #d9a93f;
}

.s:last-child {
    background: #d9a93f;
}

.s:only-child {
    background: #d9a93f;
}

.s:not(:only-child) {
    background: #d9a93f;
}
```

</details>

| Selector | It chooses | Try |
|---|---|---|
| `:first-child` | an element that's first in its container | `.tab:first-child { border-radius: 8px 0 0 8px; }` |
| `:last-child` | an element that's last in its container | `.button:last-child { background: #a33f4a; }` |
| `:only-child` | an element with no others beside it, so it's first and last | `.slot:only-child { width: 100%; }` |

---

### :nth-child() and :nth-last-child()

The one with a certain number, counting from 1. **`:nth-child()` counts from the first element and `:nth-last-child()`
counts from the last.** Here they are on twelve slots:

<p><img src="../../../../images/css/reference/selectors/selectors/nth-child.webp" alt="Twelve numbered slots in three rows of four, six times. nth-child(3) paints slot 3. odd paints 1, 3, 5, 7, 9 and 11. 3n paints 3, 6, 9 and 12. -n + 4 paints the first row. n + 9 paints the last row. nth-last-child(2) paints 11" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

Each card has one rule, which paints whatever the selector chooses gold:

```css
.s:nth-child(3) {
    background: #d9a93f;
}

.s:nth-child(odd) {
    background: #d9a93f;
}

.s:nth-child(3n) {
    background: #d9a93f;
}

.s:nth-child(-n + 4) {
    background: #d9a93f;
}

.s:nth-child(n + 9) {
    background: #d9a93f;
}

.s:nth-last-child(2) {
    background: #d9a93f;
}
```

</details>

**What can go in the brackets**

| You write | It chooses | Try |
|---|---|---|
| a number | that one | `.s:nth-child(3)` |
| `odd` | the 1st, 3rd, 5th and so on | `.row:nth-child(odd)` |
| `even` | the 2nd, 4th, 6th and so on | `.row:nth-child(even)` |
| `3n` | every third one: the 3rd, 6th, 9th | `.s:nth-child(3n)` |
| `3n + 1` | every third one, starting at the 1st: the 1st, 4th, 7th | `.s:nth-child(3n + 1)` |
| `n + 9` | the 9th and everything after it | `.s:nth-child(n + 9)` |
| `-n + 4` | the first four | `.s:nth-child(-n + 4)` |
| `2 of .rare` | the 2nd of the elements that match `.rare`, ignoring the others | `.s:nth-child(2 of .rare)` |

Read `3n + 1` as a recipe: put 0, 1, 2, 3 in place of `n` and you get 1, 4, 7, 10. Those are the ones it chooses.

**`of` changes what gets counted**, which is easy to mix up with putting the class in front:

<p><img src="../../../../images/css/reference/selectors/selectors/nth-child-of.webp" alt="Six slots, where the 2nd, 5th and 6th hold diamonds and are rare. nth-child(2 of .rare) paints the 5th slot, which is the second rare one. .rare:nth-child(2) paints the 2nd slot, which is second overall and happens to be rare" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

Each card has one rule, which paints whatever the selector chooses gold:

```css
.s:nth-child(2 of .rare) {
    background: #d9a93f;
}

.rare:nth-child(2) {
    background: #d9a93f;
}
```

</details>

Hidden elements still count. In a `ListView`, which only makes elements for the rows on screen, only those rows count.

---

### The of-type selectors

The same five again, except **they only count elements of the same [type](#type)**. It matters as soon as a container
holds more than one kind of thing, such as headings with rows under them:

```java
list.append(new UIText("Weapons"), sword, bow, new UIText("Food"), bread, cake);
```

`sword` is the second element in that list, and the first `element` in it.

<p><img src="../../../../images/css/reference/selectors/selectors/of-type.webp" alt="A list with the heading Weapons and two bars, then the heading Food and two bars. text:first-of-type paints Weapons. text:last-of-type paints Food. element:first-of-type paints the first bar, although a heading comes before it. element:nth-of-type(3) paints the third bar, counting only bars" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

Each card has one rule, which paints whatever the selector chooses gold:

```css
.l > text:first-of-type {
    background: #d9a93f;
}

.l > text:last-of-type {
    background: #d9a93f;
}

.l > element:first-of-type {
    background: #d9a93f;
}

.l > element:nth-of-type(3) {
    background: #d9a93f;
}
```

</details>

| Selector | It chooses | Counted like |
|---|---|---|
| `:first-of-type` | the first of its type in its container | `:first-child` |
| `:last-of-type` | the last of its type | `:last-child` |
| `:only-of-type` | the only one of its type, whatever else is beside it | `:only-child` |
| `:nth-of-type(...)` | the one with that number among its type | `:nth-child(...)` |
| `:nth-last-of-type(...)` | the same, counting from the end | `:nth-last-child(...)` |

The brackets take the same numbers and patterns as `:nth-child()`, except `of`.

---

## :empty

An element with **nothing in it**: no elements inside it and no text.

```css
.slot:empty {
    opacity: 0.5;
}
```

<p><img src="../../../../images/css/reference/selectors/selectors/empty.webp" alt="An inventory of six slots, three holding a sword, an apple and a diamond. .s:empty paints the three slots with nothing in them. .s:not(:empty) paints the three with items" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

Each card has one rule, which paints whatever the selector chooses gold:

```css
.s:empty {
    background: #d9a93f;
}

.s:not(:empty) {
    background: #d9a93f;
}
```

</details>

A button with a word on it isn't empty. An element that's only empty of *visible* things isn't either: a hidden child
still counts as being there.

---

## :not()

Everything the rest of the selector chooses, **except** what matches the brackets. Put several in the brackets with
commas, and an element has to match none of them.

```css
.s:not(.rare) {              /* every slot that isn't rare */
    background: gold;
}

.s:not(.rare, .food) {       /* every slot that's neither */
    background: gold;
}
```

<p><img src="../../../../images/css/reference/selectors/selectors/not.webp" alt="The sword, the rare bow, the apple and the rare cake. :not(.rare) paints the sword and the apple. :not(.rare, .food) paints only the sword, which is neither" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

Each card has one rule, which paints whatever the selector chooses gold:

```css
.s:not(.rare) {
    background: #d9a93f;
}

.s:not(.rare, .food) {
    background: #d9a93f;
}
```

</details>

---

## :is() and :where()

Both mean **any of these**. They save you writing the same start of a selector several times:

```css
.menu :is(.save, .load, .quit) {     /* the same as .menu .save, .menu .load, .menu .quit */
    border-radius: 12px;
}
```

**They choose exactly the same elements. The difference is how hard the rule is to beat.** When two rules style the same
thing, CSS counts points for how specific each selector is. `:is()` counts the points of what's in its brackets.
`:where()` counts nothing at all.

So here's the same gold rule written both ways, each followed by a plain blue rule for `.s`. With `:is()` the gold holds. With `:where()` the blue rule beats it:

<p><img src="../../../../images/css/reference/selectors/selectors/is-where.webp" alt="The same four slots twice, each with a gold rule for .rare and .food and then a blue rule for .s. Written with :is, the bow, the apple and the cake stay gold. Written with :where, all four turn blue" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The rules in each card, in order:

```css
/* left: the three stay gold */
.s:is(.rare, .food) { background: #d9a93f; }
.s { background: #4a7fc0; }

/* right: all four turn blue */
.s:where(.rare, .food) { background: #d9a93f; }
.s { background: #4a7fc0; }
```

</details>

Use `:is()` normally. Use `:where()` for styles you *want* to be easy to override, such as the defaults in a library of
widgets you hand to other people. [Lesson 4: Use the cascade to fix CSS rules that disagree](../../core/04-fix-conflicting-rules-with-the-cascade.md)
explains the points.

---

## :has()

An element, **because of what's inside it or after it**. Every other selector on this page looks up or back. This one
looks down, which is how you style a whole card because of a sticker in its corner.

```java
potionCard.append(potion, sale);   // sale has the class sale
```

<p><img src="../../../../images/css/reference/selectors/selectors/has.webp" alt="Three shop cards, where only the middle one, a potion, says SALE. :has(.sale) paints the potion's card. :not(:has(.sale)) paints the other two. :has(+ .c .sale) paints the bow's card, because the card after it has a sale. .g:has(.sale) paints the whole row behind the cards" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

Each card has one rule, which paints whatever the selector chooses gold:

```css
.c:has(.sale) {
    background: #d9a93f;
}

.c:not(:has(.sale)) {
    background: #d9a93f;
}

.c:has(+ .c .sale) {
    background: #d9a93f;
}

.g:has(.sale) {
    background: #d9a93f;
}
```

</details>

| You write | It chooses a `.c` that has | Try |
|---|---|---|
| `.c:has(.sale)` | a `.sale` anywhere inside it | `.c:has(.sale) { border-color: gold; }` |
| `.c:has(> .sale)` | a `.sale` directly inside it | `.c:has(> .sale) { border-color: gold; }` |
| `.c:has(+ .soldout)` | a `.soldout` straight after it | `.c:has(+ .soldout) { margin-right: 20px; }` |
| `.c:has(~ .soldout)` | a `.soldout` anywhere after it | `.c:has(~ .soldout) { opacity: 0.8; }` |

---

## ::slotted()

An element that someone has put **into a slot** of your shadow tree. A shadow tree is the elements a widget is built from,
and a slot is the place in it where the widget shows what you `append` to it. If you write a widget like that, its own
stylesheet uses `::slotted()` to style what it's been given:

```java
UIElement card = new UIElement();
ShadowRoot shadow = card.attachShadow();
shadow.append(new UISlot());            // whatever is appended to the card is shown here
styles.addStylesheet(sheet, shadow);    // sheet is the card's own stylesheet

card.append(title);                     // title has the class title
```

```css
/* in sheet */
::slotted(.title) {
    color: gold;
}
```

The brackets take one selector with no spaces in it, such as `.title` or `text.title`. It only does anything in a
stylesheet whose scope is that shadow root. [Lesson 8: Style one element and its contents with scoped styles](../../core/08-style-one-element-and-its-contents-with-scoped-styles.md)
explains those.

---

## Selectors with a page of their own

| Selector | What it chooses | Page |
|---|---|---|
| `:hover`, `:checked`, `:disabled` and the rest | an element while something is true of it | [States](states.md) |
| `[rarity="epic"]` | elements with an attribute, or a certain value of one | [Attribute selectors](attributes-and-slots.md#attribute-selectors) |
| `:has-slotted` | a slot that's showing something | [:has-slotted](attributes-and-slots.md#has-slotted) |
| `::before`, `::placeholder`, `::selection` and the rest | a piece of an element that isn't an element itself | [Pseudo-elements](pseudo-elements.md) |
| `::part(label)` | one of the parts a widget is made from, such as a button's text | [Lesson 7: Use ::part() to style the parts of an element, such as a slider's handle](../../core/07-style-element-parts-with-part.md) |
| `:scope`, `:host` | the element a scope or a shadow tree belongs to | [Lesson 8: Style one element and its contents with scoped styles](../../core/08-style-one-element-and-its-contents-with-scoped-styles.md) |
