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

This page is for looking one up. [Lesson 3, Selectors: choose which elements to style](../../core/03-selectors.md)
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
widgets you hand to other people. [Lesson 6, The cascade: decide which rule wins](../../core/06-cascade.md)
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
stylesheet whose scope is that shadow root. [Lesson 12, Scoped styles: change only one part of your app](../../core/12-scoped-styles.md)
explains those.

---

## Selectors with a page of their own

| Selector | What it chooses | Page |
|---|---|---|
| `:hover`, `:checked`, `:disabled` and the rest | an element while something is true of it | [States](states.md) |
| `[rarity="epic"]` | elements with an attribute, or a certain value of one | [Attribute selectors](attributes-and-slots.md#attribute-selectors) |
| `:has-slotted` | a slot that's showing something | [:has-slotted](attributes-and-slots.md#has-slotted) |
| `::before`, `::placeholder`, `::selection` and the rest | a piece of an element that isn't an element itself | [Pseudo-elements](pseudo-elements.md) |
| `::part(label)` | one of the parts a widget is made from, such as a button's text | [::part()](parts.md) |
| `:scope`, `:host` | the element a scope or a shadow tree belongs to | [Lesson 12, Scoped styles: change only one part of your app](../../core/12-scoped-styles.md) |

---

## Every way to combine selectors

These tables use the [quest board](../../core/03-selectors.md#set-up-the-board-for-this-lesson) from Lesson 3, so you can
try any row there. Put its selector in the red outline rule from [step 1](../../core/03-selectors.md#1-test-any-selector),
and see what it chooses. They leave out any elements that CrystalGUI puts around the page.

### What goes between selectors

In the Java here, `title` and `itemName` are both pieces of text:

| What goes between them | What it means | Example | In Java |
|---|---|---|---|
| nothing | they all describe the **same element**. [Step 4](../../core/03-selectors.md#4-combine-a-type-a-class-and-an-id) lists every combination | `.panel.new` | `panel.addClass("panel")` and `findPanel.addClass("new")`. It chooses the *Find the lost wolf* panel |
| a space | the second one has to be **anywhere inside** the first, which includes directly inside it | `.panel text` | `panel.append(title, details, bottom)`, `bottom.append(item, words, accept)` and `words.append(rewardLabel, itemName)`. It chooses `title` **and** `itemName` |
| [&gt;](#inside-another-element) | the second one has to be **directly inside** the first | `.panel > text` | the same Java. It chooses `title`, but **not** `itemName` |
| [+](#after-another-element) | the second one comes **straight after** the first, directly inside the same container | `#heading + .options` | `append(heading, options, ...)` in `QuestPage`. It chooses `options` |
| [~](#after-another-element) | the second one comes **anywhere after** the first, directly inside the same container | `#heading ~ text` | `append(heading, options, quests, status, note)`. It chooses `note` |
| a comma | the rule is for the first one, **and also** the second | `#heading, .title` | `heading.setId("heading")` and `title.addClass("title")`. It chooses both |

For a space or `>`, `panel` needs the class `panel` too, from `panel.addClass("panel")`.
[What *inside* means in Java](../../core/03-selectors.md#what-inside-means-in-java) explains the difference between them.


### Every pair with a space or `>`

You can use a type, a class, an id or [\*](#everything) on either side of a space or `>`. Here's each kind of container with each kind
of element inside it:

**Anywhere inside, with a space:**

| Container | Element inside it | Selector | It chooses |
|---|---|---|---|
| type | type | `element text` | all twelve pieces of text |
| type | class | `element .item-name` | both *Emeralds* |
| type | id | `element #heading` | *Wolf quests* |
| type | `*` | `element *` | every element inside the board |
| class | type | `.panel text` | the eight pieces of text in the panels |
| class | class | `.panel .item-name` | both *Emeralds* |
| class | id | `.board #heading` | *Wolf quests* |
| class | `*` | `.panel *` | everything inside both panels |
| id | type | `#quests text` | the eight pieces of text in the panels |
| id | class | `#quests .item-name` | both *Emeralds* |
| id | id | `#quests #heading` | nothing. The heading isn't inside `#quests` |
| id | `*` | `#quests *` | both panels, and everything inside them |
| `*` | type | `* text` | all twelve pieces of text |
| `*` | class | `* .item-name` | both *Emeralds* |
| `*` | id | `* #heading` | *Wolf quests* |
| `*` | `*` | `* *` | every element that's inside another one |

**Directly inside, with `>`:**

| Container | Element inside it | Selector | It chooses |
|---|---|---|---|
| type | type | `element > text` | all twelve pieces of text. Each one is directly inside the board, a panel, `.words` or `.status-row`, which are all `element`s |
| type | class | `element > .item-name` | both *Emeralds* |
| type | id | `element > #heading` | *Wolf quests* |
| type | `*` | `element > *` | every element inside the board |
| class | type | `.panel > text` | both titles and both details |
| class | class | `.panel > .item-name` | nothing. Each *Emeralds* is directly inside `.words` |
| class | id | `.board > #heading` | *Wolf quests* |
| class | `*` | `.panel > *` | both titles, both details and both `.bottom` rows |
| id | type | `#quests > text` | nothing. No text is directly inside `#quests` |
| id | class | `#quests > .item-name` | nothing. Each *Emeralds* is directly inside `.words` |
| id | id | `#quests > #heading` | nothing. The heading isn't inside `#quests` |
| id | `*` | `#quests > *` | both panels |
| `*` | type | `* > text` | all twelve pieces of text |
| `*` | class | `* > .item-name` | both *Emeralds* |
| `*` | id | `* > #heading` | *Wolf quests* |
| `*` | `*` | `* > *` | every element that's inside another one |

### Every pair with `+` or `~`

The same kinds of selectors go on either side of `+` and `~`. Both only look at elements directly inside the same
container: the board's five, the two in `.options`, the two panels in `#quests`, what's in each panel, what's in each
bottom row and each `.words`, the two in `.status` and the two in `.status-row`, and the progress bar's one:

| Before | After | Selector | It chooses |
|---|---|---|---|
| id | class | `#heading + .options` | `.options` |
| id | type | `#heading + text` | nothing. `.options` comes straight after the heading |
| id | type | `#heading ~ text` | the note, *New quests arrive every morning.* |
| class | class | `.panel + .panel` | *Find the lost wolf* |
| class | class | `.panel ~ .new` | *Find the lost wolf* |
| id | `*` | `#heading ~ *` | `.options`, `#quests`, `.status` and the note |
| type | type | `text + element` | `.options`, which comes straight after the heading, and both `.bottom` rows, which come straight after the details |
| `*` | type | `* + text` | the note, both details, both *Emeralds* and *0 of 2*. Each comes straight after another element |

### Choose by order, and with brackets

Add any of these to a type, class, id or `*`, with no space before the colon. On its own, each one means the same as
`*` with it. **None of them can follow `::part()`.**

| Selector | It chooses | Example | On this board, it chooses |
|---|---|---|---|
| [:first-child](#first-child-last-child-and-only-child) | the first element directly inside its container | `#quests > :first-child` | *Feed the wolves* |
| [:last-child](#first-child-last-child-and-only-child) | the last element directly inside its container | `#quests > :last-child` | *Find the lost wolf* |
| [:only-child](#first-child-last-child-and-only-child) | an element that's alone in its container | `.bar > :only-child` | `.progress`, the only element in the progress bar |
| [:nth-child(...)](#nth-child-and-nth-last-child) | the element whose number in its container matches what's in the brackets, counting from 1 | `.panel > :nth-child(2)` | both details |
| [:nth-last-child(...)](#nth-child-and-nth-last-child) | the same, counting from the last one | `.panel > :nth-last-child(1)` | both `.bottom` rows |
| [:first-of-type](#the-of-type-selectors), `:last-of-type`, `:only-of-type` | the same as [:first-child](#first-child-last-child-and-only-child), `:last-child` and `:only-child`, but they only count elements of the same type | `.board > text:last-of-type` | the note |
| [:nth-of-type(...)](#the-of-type-selectors), `:nth-last-of-type(...)` | the same as [:nth-child(...)](#nth-child-and-nth-last-child) and `:nth-last-child(...)`, but they only count elements of the same type | `.board > text:nth-of-type(2)` | the note |

| [:empty](#empty) | an element with no elements directly inside it and no text of its own | `.bar > :empty` | `.progress`. Nothing is inside it, so it's empty, even while it fills up |
| [:not(...)](#not) | an element that matches **none** of the selectors in the brackets | `.panel:not(.new)` | *Feed the wolves* |
| [:is(...)](#is-and-where) | an element that matches **any** of the selectors in the brackets | `.panel.new :is(.title, .item-name)` | *Find the lost wolf* and its *Emeralds* |
| [:where(...)](#is-and-where) | the same as `:is(...)`, but it [adds no points](../../core/06-cascade.md) | `.panel.new :where(.title, .item-name)` | *Find the lost wolf* and its *Emeralds* |
| [:has(...)](#has) | an element with something in it, or after it, that matches what's in the brackets | `.panel:has(.item-name.new)` | *Feed the wolves* |

**What goes in `:nth-child()`'s brackets.** All four `nth` selectors take the same numbers and patterns:

| In the brackets | It counts | `#quests > :nth-child(...)` chooses |
|---|---|---|
| a number, such as `2` | only that one | *Find the lost wolf* |
| `odd` | the 1st, 3rd, 5th and so on | *Feed the wolves* |
| `even` | the 2nd, 4th, 6th and so on | *Find the lost wolf* |
| `2n + 1` | every 2nd one, starting from the 1st. It's the same as `odd` | *Feed the wolves* |
| `n + 2` | every one from the 2nd on | *Find the lost wolf* |
| `-n + 1` | every one up to the 1st | *Feed the wolves* |
| `2 of .new` | the 2nd of the elements that match `.new`. Only [:nth-child()](#nth-child-and-nth-last-child) and `:nth-last-child()` can have `of` | nothing. Only one panel has the class `new` |

**Things to know about these:**

- **Hidden elements count**, even though they aren't shown. In a list that only makes elements for the rows on the
  screen, only those rows count.
- **`:empty` doesn't count parts.** The word on a button is one of its parts, but the button also has that word as its
  own text, so it isn't empty.
- **`:not()`, `:is()` and `:where()` take a list, with commas.** If CrystalGUI can't use one selector in `:is()` or
  `:where()`, it leaves out only that one. If it can't use one in `:not()`, it drops the whole selector.
- **In `:has()`, each selector starts from the element itself.** It can start with a space, `>`, `+` or `~`, and a space
  is the same as none: `.panel:has(.item-name)` and `.panel:has(> .bottom > .words > .item-name)` both choose both
  panels. `:has()` can't be inside another `:has()`.

### Mix them all

**You can put any of the combinations from step 4 on either side of a space or `>`**, and use any of these selectors in
a list. You can make them as long as you like, but a short one is clearer:

| Selector | In words | It chooses |
|---|---|---|
| `.panel.new button` | buttons anywhere inside a new panel | the **Accept** button in *Find the lost wolf* |
| `#quests > .panel.new` | new panels directly inside the element with the id `quests` | the *Find the lost wolf* panel |
| `#quests .panel.new > .bottom > .words > text.item-name` | text with the class `item-name`, directly inside `.words`. That's directly inside a bottom row, which is directly inside a new panel, which is anywhere inside `#quests` | *Emeralds* in *Find the lost wolf* |
| `.panel:hover text` | text anywhere inside a panel that has the state `:hover` | the text in a panel, while a player points at that panel |
| `.panel.new text.item-name, #heading` | text with the class `item-name` anywhere inside a new panel, and also the element with the id `heading` | *Emeralds* in *Find the lost wolf*, and *Wolf quests* |
| `.panel:has(.item-name.new) > .title` | the title directly inside a panel that has a new item name anywhere inside it | *Feed the wolves* |
| `#quests > :not(:first-child) button` | buttons anywhere inside an element that's directly inside `#quests`, but isn't the first one | the **Accept** button in *Find the lost wolf* |

You can add a **state**, such as `:hover`, to any type, class, id or `*`. [Lesson 8, States: style elements when they're hovered, pressed or disabled](../../core/08-states.md) explains them all.

If two rules set the same property on the same element,
[Lesson 6, The cascade: decide which rule wins](../../core/06-cascade.md) explains how CrystalGUI
decides which one is more specific, and what happens if neither is.

### What CSS calls them

Other guides and tools may use these names:

| On this page | CSS's name for it |
|---|---|
| a type on its own, such as `text` | **type selector** |
| the name before `\|` in a type from a mod, such as `wolfquest` in `wolfquest\|quest-panel` | its **namespace** |
| a class on its own, such as `.title` | **class selector** |
| an id on its own, such as `#heading` | **ID selector** |
| `*` on its own | **universal selector** |
| selectors with nothing between them, such as `.panel.new` | **compound selector** |
| a space, `>`, `+` or `~` between selectors | **combinator**. A space is the **descendant combinator**, `>` is the **child combinator**, `+` is the **next-sibling combinator** and `~` is the **subsequent-sibling combinator** |
| the elements anywhere inside another element | its **descendants** |
| the elements directly inside another element | its **children** |
| the elements directly inside the same container | **siblings** |
| a selector with spaces or `>` in it, such as `.panel > text` | **complex selector** |
| selectors with commas between them | **selector list** |
| a state, such as `:hover`, and everything in [Choose by order, and with brackets](#choose-by-order-and-with-brackets) | **pseudo-class**. [:first-child](#first-child-last-child-and-only-child) and the others that count are **tree-structural pseudo-classes**, [:not()](#not), [:is()](#is-and-where) and `:where()` are **logical combinations**, and [:has()](#has) is the **relational pseudo-class** |
| `::part()` | **pseudo-element** |

---

## The cheat sheet

The cheat sheet is one CSS file with **every kind of selector and combination from this lesson**. It also covers some
common mistakes. Above each rule, a comment says what its selector means and what it chooses on the quest board. Next to
**Java:**, you'll find the code to use with each type, class or id that needs it.

**Every rule in it is the test rule from [step 1](../../core/03-selectors.md#1-test-any-selector).** To see what a selector chooses, copy its rule
to the end of your `quest.css` and save. Red lines show what it chooses. Delete that rule before you try another.

> [!WARNING]
> **Copy one rule at a time.** If you add the whole file to your app, you'll see the red lines from every rule at once,
> so you won't be able to tell which selector chose what.

Keep
[selectors-cheat-sheet.css](../../../../examples/css/core/03-selectors/selectors-cheat-sheet.css)
open in your editor while you write CSS, or look at it here:

<details>
<summary><code>selectors-cheat-sheet.css</code></summary>

```css
/*
 * CSS SELECTORS CHEAT SHEET
 *
 * A selector goes before the {, and chooses which elements a rule changes.
 *
 * Each comment says what a selector means, then what it chooses on the quest board from
 * "Use selectors to choose which elements your CSS changes". It leaves out any elements that
 * CrystalGUI puts around the page.
 *
 * Every rule here draws a red line around what it chooses. To try one, copy it to the end of
 * quest.css and save. Delete it before you try another.
 *
 * Don't add this whole file to your app, or you'll see every rule's red lines at once.
 *
 * The quest board, from "Get the starter quest board", with the class new added as that page's
 * setup says:
 *
 *   element .board
 *   ├─ text #heading                         Wolf quests
 *   ├─ element .options
 *   │  ├─ textfield .search                  Search quests
 *   │  └─ checkbox                           Hide accepted quests
 *   ├─ element #quests
 *   │  ├─ element .panel
 *   │  │  ├─ text .title                     Feed the wolves
 *   │  │  ├─ text .details                   Bring 5 bones to the pack.
 *   │  │  └─ element .bottom
 *   │  │     ├─ itemview .item               10 emeralds
 *   │  │     ├─ element .words
 *   │  │     │  ├─ text .reward-label        Reward
 *   │  │     │  └─ text .item-name .new      Emeralds
 *   │  │     └─ button .accept               Accept
 *   │  └─ element .panel .new
 *   │     ├─ text .title                     Find the lost wolf
 *   │     ├─ text .details                   Follow its tracks into the forest.
 *   │     └─ element .bottom
 *   │        ├─ itemview .item               5 emeralds
 *   │        ├─ element .words
 *   │        │  ├─ text .reward-label        Reward
 *   │        │  └─ text .item-name           Emeralds
 *   │        └─ button .accept               Accept
 *   ├─ element .status
 *   │  ├─ element .status-row
 *   │  │  ├─ text .status-label              Quests accepted
 *   │  │  └─ text .count                     0 of 2
 *   │  └─ element .bar
 *   │     └─ element .progress
 *   └─ text .note                            New quests arrive every morning.
 *
 * The Java that puts these elements inside each other. The element that you call append(...)
 * on is the one that directly holds the others. In the first line, it's the board itself:
 *
 *   append(heading, options, quests, status, note);
 *   options.append(search, hide);
 *   quests.append(feedPanel, findPanel);
 *   status.append(statusRow, bar);
 *   statusRow.append(statusLabel, count);
 *   bar.append(progress);
 *   panel.append(title, details, bottom);                    (for each panel)
 *   bottom.append(item, words, accept);                      (for each panel)
 *   words.append(rewardLabel, itemName);                     (for each panel)
 *
 * Contents:
 *   1. The four basic selectors
 *   2. Nothing in between: the same element
 *   3. A space: anywhere inside
 *   4. >: directly inside
 *   5. Spaces and > with three selectors
 *   6. A comma: and also
 *   7. Similar selectors that mean different things
 *   8. States: only at certain moments
 *   9. + and ~: after another element
 *  10. Order: where an element comes in its container
 *  11. Brackets: not, is, where and has
 *  12. Longer selectors
 *  13. Your own kinds of elements
 *  14. Square brackets: a value from your Java
 *  15. Common mistakes, and what CSS can't choose
 */


/* ==== 1. THE FOUR BASIC SELECTORS ======================================================= */

/* Type: every element of one kind. You don't need to add anything else to your Java.
   Java:  new UIText("Feed the wolves")
   Board: all twelve pieces of text. The words on the buttons and the checkbox are parts, which
          ordinary selectors can't choose */
text { outline: 2px solid red; }

/* Type: every button.
   Java:  new Button("Accept")
   Board: both Accept buttons */
button { outline: 2px solid red; }

/* Type: every container that you make with UIElement.
   Java:  new UIElement(), or a Java class that extends it and has no type of its own
   Board: the board, .options, #quests, both panels, both .bottom rows, both .words, .status,
          .status-row, the progress bar and .progress */
element { outline: 2px solid red; }

/* Type: the elements that show a Minecraft item.
   Java:  new ItemView(CgItemStack.of("minecraft:emerald", emeralds))
   Board: both emerald pictures */
itemview { outline: 2px solid red; }

/* Class: every element with this class. In CSS, put a dot before its name.
   Java:  title.addClass("title")
   Board: Feed the wolves and Find the lost wolf */
.title { outline: 2px solid red; }

/* Java:  addClass("panel") in QuestPanel's constructor
   Board: both panels */
.panel { outline: 2px solid red; }

/* Java:  addClass("board") in QuestPage's constructor
   Board: the board itself, which holds everything else */
.board { outline: 2px solid red; }

/* Java:  words.addClass("words")
   Board: the containers that hold Reward and Emeralds in each panel */
.words { outline: 2px solid red; }

/* Java:  itemName.addClass("item-name")
   Board: both pieces of text that say Emeralds */
.item-name { outline: 2px solid red; }

/* Elements of different types can share a class.
   Java:  feedPanel.querySelector(".item-name").addClass("new") and findPanel.addClass("new")
   Board: Emeralds in Feed the wolves, which is text, and the Find the lost wolf panel, which is
          a container */
.new { outline: 2px solid red; }

/* Id: the one element with this id. In CSS, put a hash before it.
   Java:  heading.setId("heading")
   Board: Wolf quests */
#heading { outline: 2px solid red; }

/* Java:  quests.setId("quests")
   Board: the container that holds both panels */
#quests { outline: 2px solid red; }

/* Every element. You don't need to add anything to your Java.
   Board: everything */
* { outline: 2px solid red; }


/* ==== 2. NOTHING IN BETWEEN: THE SAME ELEMENT ===========================================
   With nothing between them, not even a space, they all describe one element.
   Put the type first. Classes and ids can go in any order.

   Java:  UIText itemName = new UIText("Emeralds");     its type is text
          itemName.addClass("item-name");               so text.item-name chooses it */

/* A type and a class: text with the class item-name.
   Board: both Emeralds */
text.item-name { outline: 2px solid red; }

/* Another type and class: text with the class new.
   Board: Emeralds in Feed the wolves */
text.new { outline: 2px solid red; }

/* A type and an id: the text with the id heading.
   Board: Wolf quests */
text#heading { outline: 2px solid red; }

/* Two classes: elements with both classes.
   Board: Emeralds in Feed the wolves */
.item-name.new { outline: 2px solid red; }

/* The same two classes in the other order. This means the same as .item-name.new.
   Board: Emeralds in Feed the wolves */
.new.item-name { outline: 2px solid red; }

/* A class and an id: the element with the id heading, when it also has the class new.
   Board: nothing, unless Java adds the class new to Wolf quests */
#heading.new { outline: 2px solid red; }

/* The same class and id in the other order. This means the same as #heading.new.
   Board: nothing, unless Java adds the class new to Wolf quests */
.new#heading { outline: 2px solid red; }

/* A type and two classes: text with both classes.
   Board: Emeralds in Feed the wolves */
text.item-name.new { outline: 2px solid red; }

/* A type, an id and a class: the text with the id heading, when it also has the class new.
   Board: nothing, unless Java adds the class new to Wolf quests */
text#heading.new { outline: 2px solid red; }

/* Two classes, when Java only adds one of them later: panels that a player has accepted.
   Java:  panel.addClass("accepted"), when a player presses Accept
   Board: nothing, until a player accepts a quest. Then it's that quest's panel */
.panel.accepted { outline: 2px solid red; }

/* As many classes as you like: elements with all three.
   Board: nothing, because no element has the class popular */
.panel.new.popular { outline: 2px solid red; }

/* You don't need * here. This means the same as .item-name.
   Board: both Emeralds */
*.item-name { outline: 2px solid red; }


/* ==== 3. A SPACE: ANYWHERE INSIDE =======================================================
   The rule changes the element on the right. It has to be directly inside the one on the
   left, or inside another element that's inside it. It doesn't matter how many elements are
   in between.

   Java:  panel.append(title, details, bottom);
          bottom.append(item, words, accept);
          words.append(rewardLabel, itemName);

   .panel text chooses title AND itemName. itemName is inside words, words is inside the
   bottom row, and the bottom row is inside the panel, so itemName is inside the panel too. */

/* ---- The container is chosen by its type ---- */

/* Text anywhere inside an element with the type element.
   Board: all twelve pieces of text */
element text { outline: 2px solid red; }

/* Elements with the class item-name, anywhere inside an element with the type element.
   Board: both Emeralds */
element .item-name { outline: 2px solid red; }

/* The element with the id heading, anywhere inside an element with the type element.
   Board: Wolf quests */
element #heading { outline: 2px solid red; }

/* Everything inside an element with the type element.
   Board: every element inside the board */
element * { outline: 2px solid red; }

/* ---- The container is chosen by its class ---- */

/* Text anywhere inside a panel.
   Board: the eight pieces of text in the panels */
.panel text { outline: 2px solid red; }

/* Elements with the class item-name, anywhere inside a panel.
   Board: both Emeralds */
.panel .item-name { outline: 2px solid red; }

/* The element with the id heading, anywhere inside the board.
   Board: Wolf quests */
.board #heading { outline: 2px solid red; }

/* Everything inside a panel, but not the panel itself.
   Board: everything inside both panels */
.panel * { outline: 2px solid red; }

/* Everything inside .words, but not .words itself.
   Board: both Reward and both Emeralds */
.words * { outline: 2px solid red; }

/* ---- The container is chosen by its id ---- */

/* Text anywhere inside the element with the id quests.
   Board: the eight pieces of text in the panels */
#quests text { outline: 2px solid red; }

/* Elements with the class item-name, anywhere inside #quests.
   Board: both Emeralds */
#quests .item-name { outline: 2px solid red; }

/* The element with the id heading, anywhere inside #quests.
   Board: nothing, because the heading isn't inside #quests */
#quests #heading { outline: 2px solid red; }

/* Everything inside #quests, but not #quests itself.
   Board: both panels, and everything inside them */
#quests * { outline: 2px solid red; }

/* ---- The container can be any element ---- */

/* Text inside any other element.
   Board: all twelve pieces of text */
* text { outline: 2px solid red; }

/* Elements with the class item-name, inside any other element.
   Board: both Emeralds */
* .item-name { outline: 2px solid red; }

/* The element with the id heading, inside any other element.
   Board: Wolf quests */
* #heading { outline: 2px solid red; }

/* Every element that's inside another one.
   Board: every element inside the board */
* * { outline: 2px solid red; }


/* ==== 4. >: DIRECTLY INSIDE =============================================================
   The rule changes the element on the right. In Java, the one on the left has to append it
   itself, so there's no other element in between. Spaces around > don't matter: .panel>text
   means the same as .panel > text.

   Java:  panel.append(title, details, bottom);
          words.append(rewardLabel, itemName);

   .panel > text ONLY chooses title and details, because the panel appended them. It doesn't
   choose itemName, because words appended that. */

/* ---- The container is chosen by its type ---- */

/* Text directly inside an element with the type element.
   Board: all twelve pieces of text. Each one is directly inside the board, a panel, .words or
          .status-row */
element > text { outline: 2px solid red; }

/* Elements with the class item-name, directly inside an element with the type element.
   Board: both Emeralds */
element > .item-name { outline: 2px solid red; }

/* The element with the id heading, directly inside an element with the type element.
   Board: Wolf quests */
element > #heading { outline: 2px solid red; }

/* Everything directly inside an element with the type element.
   Board: every element inside the board */
element > * { outline: 2px solid red; }

/* ---- The container is chosen by its class ---- */

/* Text directly inside a panel.
   Board: both titles and both details */
.panel > text { outline: 2px solid red; }

/* Text directly inside the board.
   Board: Wolf quests and New quests arrive every morning. */
.board > text { outline: 2px solid red; }

/* Elements with the class item-name, directly inside a panel.
   Board: nothing, because each Emeralds is directly inside .words */
.panel > .item-name { outline: 2px solid red; }

/* The element with the id heading, directly inside the board.
   Board: Wolf quests */
.board > #heading { outline: 2px solid red; }

/* Everything directly inside a panel.
   Board: both titles, both details and both .bottom rows */
.panel > * { outline: 2px solid red; }

/* ---- The container is chosen by its id ---- */

/* Text directly inside #quests.
   Board: nothing, because no text is directly inside #quests */
#quests > text { outline: 2px solid red; }

/* Elements with the class item-name, directly inside #quests.
   Board: nothing, because each Emeralds is directly inside .words */
#quests > .item-name { outline: 2px solid red; }

/* The element with the id heading, directly inside #quests.
   Board: nothing, because the heading isn't inside #quests */
#quests > #heading { outline: 2px solid red; }

/* Everything directly inside #quests.
   Board: both panels */
#quests > * { outline: 2px solid red; }

/* ---- The container can be any element ---- */

/* Text directly inside any other element.
   Board: all twelve pieces of text */
* > text { outline: 2px solid red; }

/* Elements with the class item-name, directly inside any other element.
   Board: both Emeralds */
* > .item-name { outline: 2px solid red; }

/* The element with the id heading, directly inside any other element.
   Board: Wolf quests */
* > #heading { outline: 2px solid red; }

/* Every element that's directly inside another one.
   Board: every element inside the board */
* > * { outline: 2px solid red; }


/* ==== 5. SPACES AND > WITH THREE SELECTORS ==============================================
   Start at the right-hand end, then move left, one space or > at a time. Each one only
   describes the two selectors beside it. */

/* Text anywhere inside a panel that's anywhere inside the board.
   Board: the eight pieces of text in the panels */
.board .panel text { outline: 2px solid red; }

/* Text directly inside a panel that's anywhere inside the board.
   Board: both titles and both details */
.board .panel > text { outline: 2px solid red; }

/* Text anywhere inside a panel that's directly inside the board.
   Board: nothing, because the panels are directly inside #quests, not the board */
.board > .panel text { outline: 2px solid red; }

/* Text directly inside a panel that's directly inside the board.
   Board: nothing, because the panels are directly inside #quests, not the board */
.board > .panel > text { outline: 2px solid red; }

/* Text anywhere inside #quests, which is directly inside the board.
   Board: the eight pieces of text in the panels */
.board > #quests text { outline: 2px solid red; }


/* ==== 6. A COMMA: AND ALSO ==============================================================
   One rule for several selectors. Each selector is completely separate, so a container
   before the first one doesn't count for the others. The elements don't have to be inside
   each other in Java. */

/* The element with the id heading, and also every element with the class title.
   Board: Wolf quests, Feed the wolves and Find the lost wolf */
#heading,
.title { outline: 2px solid red; }

/* Titles inside a new panel, and also EVERY item name.
   Board: Find the lost wolf, and both Emeralds */
.panel.new .title, .item-name { outline: 2px solid red; }

/* Titles and item names inside a new panel. The container is in both selectors.
   Board: Find the lost wolf, and its Emeralds */
.panel.new .title, .panel.new .item-name { outline: 2px solid red; }

/* Every button, and also every dropdown. In Java, Dropdown extends Button, but its type is
   only dropdown, so button doesn't choose it.
   Board: both Accept buttons */
button, dropdown { outline: 2px solid red; }


/* ==== 7. SIMILAR SELECTORS THAT MEAN DIFFERENT THINGS =================================== */

/* Nothing in between: one element with both classes.
   Java:  addClass("panel") in QuestPanel, and findPanel.addClass("new"), for the same panel
   Board: the Find the lost wolf panel */
.panel.new { outline: 2px solid red; }

/* A space: an element with the class new, anywhere inside a panel.
   Java:  panel.append(..., bottom), bottom.append(..., words, ...) and
          words.append(..., itemName)
   Board: Emeralds in Feed the wolves, because it's inside words, which is inside the
          panel's bottom row */
.panel .new { outline: 2px solid red; }

/* >: an element with the class new, directly inside a panel.
   Java:  it would need panel.append(itemName), but words.append(..., itemName) puts it in
          words instead
   Board: nothing, because Emeralds is directly inside .words */
.panel > .new { outline: 2px solid red; }

/* A comma: every panel, and also every element with the class new.
   Board: both panels, and Emeralds in Feed the wolves */
.panel, .new { outline: 2px solid red; }

/* One element with both classes.
   Board: nothing, because no element has both */
.words.new { outline: 2px solid red; }

/* An element with the class new, anywhere inside .words.
   Board: Emeralds in Feed the wolves */
.words .new { outline: 2px solid red; }


/* ==== 8. STATES: ONLY AT CERTAIN MOMENTS ================================================
   You can add a state to any type, class, id or *. These all use :hover, which means "while a
   player points at it". Don't put a space before the colon. */

/* Board: the Accept button that a player points at */
button:hover { outline: 2px solid red; }

/* Board: the panel that a player points at, even when they point at something inside it */
.panel:hover { outline: 2px solid red; }

/* Board: Wolf quests, while a player points at it */
#heading:hover { outline: 2px solid red; }

/* Board: the element that a player points at, and every container around it */
*:hover { outline: 2px solid red; }

/* Two classes and a state, all on the same element.
   Board: the Find the lost wolf panel, while a player points at it */
.panel.new:hover { outline: 2px solid red; }

/* A state on the container: the panel has the state, but the rule changes its text.
   Board: the text in a panel, while a player points at that panel */
.panel:hover text { outline: 2px solid red; }


/* ==== 9. + AND ~: AFTER ANOTHER ELEMENT =================================================
   Both only look at elements directly inside the same container. The order is the order
   append(...) put them in. */

/* +: straight after. The element with the class options, straight after the heading.
   Java:  append(heading, options, ...)
   Board: .options */
#heading + .options { outline: 2px solid red; }

/* +: a panel straight after another panel.
   Java:  quests.append(feedPanel, findPanel)
   Board: Find the lost wolf */
.panel + .panel { outline: 2px solid red; }

/* +: text straight after a title.
   Java:  panel.append(title, details, bottom)
   Board: both details */
.title + text { outline: 2px solid red; }

/* ~: anywhere after. Text after the heading, directly inside the same container.
   Board: New quests arrive every morning. */
#heading ~ text { outline: 2px solid red; }

/* +: text straight after the heading.
   Board: nothing, because .options comes straight after the heading */
#heading + text { outline: 2px solid red; }


/* ==== 10. ORDER: WHERE AN ELEMENT COMES IN ITS CONTAINER ================================
   These ask each element where it comes among the elements directly inside its own
   container. They count from 1. Don't put a space before the colon. */

/* The first element directly inside #quests.
   Board: Feed the wolves */
#quests > :first-child { outline: 2px solid red; }

/* The last element directly inside #quests.
   Board: Find the lost wolf */
#quests > :last-child { outline: 2px solid red; }

/* Text that comes first in its own container.
   Board: Wolf quests, both titles, both Reward and Quests accepted */
.board text:first-child { outline: 2px solid red; }

/* The second element directly inside each panel.
   Board: both details */
.panel > :nth-child(2) { outline: 2px solid red; }

/* The 1st, 3rd, 5th and so on. even is the 2nd, 4th, 6th, and 3n + 1 is the 1st, 4th, 7th.
   Board: Feed the wolves */
#quests > :nth-child(odd) { outline: 2px solid red; }

/* -of-type only counts elements of the same type. Here, the 2nd piece of text directly
   inside the board.
   Board: New quests arrive every morning. */
.board > text:nth-of-type(2) { outline: 2px solid red; }

/* Text that's 2nd among ALL the elements directly inside the board.
   Board: nothing, because the 2nd is .options */
.board > text:nth-child(2) { outline: 2px solid red; }

/* An element that's alone in its container.
   Board: .progress, the only element in the progress bar */
.bar > :only-child { outline: 2px solid red; }

/* An element with nothing directly inside it and no text of its own.
   Board: .progress, even while it fills up */
.bar > :empty { outline: 2px solid red; }


/* ==== 11. BRACKETS: NOT, IS, WHERE AND HAS ==============================================
   Each takes selectors in brackets, with commas between them. */

/* :not(): every panel that doesn't have the class new.
   Board: Feed the wolves */
.panel:not(.new) { outline: 2px solid red; }

/* :not() with a list: text inside a panel that's neither a title nor an item name.
   Board: both details and both Reward */
.panel text:not(.title, .item-name) { outline: 2px solid red; }

/* :is(): anything that matches one of these, inside a new panel. The same as
   .panel.new .title, .panel.new .item-name
   Board: Find the lost wolf, and its Emeralds */
.panel.new :is(.title, .item-name) { outline: 2px solid red; }

/* :where(): it chooses the same as :is(), but it adds no points in the cascade.
   Board: Find the lost wolf, and its Emeralds */
.panel.new :where(.title, .item-name) { outline: 2px solid red; }

/* :has(): a panel with a new item name anywhere inside it. The panel changes, not the name.
   Board: Feed the wolves */
.panel:has(.item-name.new) { outline: 2px solid red; }

/* :has() with >: a panel with a title directly inside it.
   Board: both panels */
.panel:has(> .title) { outline: 2px solid red; }

/* :has() with +: a panel with another panel straight after it.
   Board: Feed the wolves */
.panel:has(+ .panel) { outline: 2px solid red; }


/* ==== 12. LONGER SELECTORS ==============================================================
   These mix everything above. Short selectors are easier to read, so only make one longer
   when you need to. */

/* Buttons anywhere inside a new panel.
   Board: the Accept button in Find the lost wolf */
.panel.new button { outline: 2px solid red; }

/* Text anywhere inside a bottom row that's directly inside a new panel.
   Board: Reward and Emeralds in Find the lost wolf */
.panel.new > .bottom text { outline: 2px solid red; }

/* New panels directly inside the element with the id quests.
   Board: the Find the lost wolf panel */
#quests > .panel.new { outline: 2px solid red; }

/* Text with the class item-name, directly inside .words. That's directly inside a bottom row,
   which is directly inside a new panel, which is anywhere inside #quests.
   Board: Emeralds in Find the lost wolf */
#quests .panel.new > .bottom > .words > text.item-name { outline: 2px solid red; }

/* Text with the class item-name, anywhere inside a new panel, and also the element with the
   id heading.
   Board: Emeralds in Find the lost wolf, and Wolf quests */
.panel.new text.item-name, #heading { outline: 2px solid red; }


/* ==== 13. YOUR OWN KINDS OF ELEMENTS ====================================================
   Your own Java class can add a class to its elements, give them their own type, or both.
   QuestPanel only adds a class. */

/* A class that your own Java class adds to every element it makes.
   Java:  addClass("panel") in QuestPanel's constructor
   Board: both panels */
.panel { outline: 2px solid red; }

/* A type of its own for your Java class: your mod's id, then the type's own name, with | between
   them in CSS. If QuestPanel had this type, element wouldn't choose the panels any more.
   Java:  public static final Name NAME = Name.of("wolfquest", "quest-panel");
          then super(NAME) in the constructor
   Board: nothing, because QuestPanel doesn't have its own type */
wolfquest|quest-panel { outline: 2px solid red; }


/* ==== 14. SQUARE BRACKETS: A VALUE FROM YOUR JAVA ======================================
   An attribute is a name with a value that your Java puts on an element. Steps 20 and 21. */

/* Every panel whose level has been set, to anything.
   Java:  feedPanel.set(LEVEL, "easy") and findPanel.set(LEVEL, "very hard"),
          with LEVEL = Attribute.of("level", String.class, "")
   Board: both panels */
.panel[level] { outline: 2px solid red; }

/* Exactly that value.
   Board: Feed the wolves */
.panel[level="easy"] { outline: 2px solid red; }

/* A value that starts with, ends with, or has those letters anywhere in it.
   Board: Find the lost wolf, for each of the three */
.panel[level^="very"] { outline: 2px solid red; }
.panel[level$="hard"] { outline: 2px solid red; }
.panel[level*="ry h"] { outline: 2px solid red; }

/* A value with that word in it, among words with spaces between them.
   Board: Find the lost wolf */
.panel[level~="hard"] { outline: 2px solid red; }

/* That word, or that word and a hyphen at the start, as in language codes such as en-GB.
   Board: nothing, because there's a space after very */
.panel[level|="very"] { outline: 2px solid red; }

/* Whatever the capital letters: that's what the i says.
   Board: Feed the wolves */
.panel[level="EASY" i] { outline: 2px solid red; }

/* Every panel whose level isn't easy.
   Board: Find the lost wolf */
.panel:not([level="easy"]) { outline: 2px solid red; }


/* ==== 15. COMMON MISTAKES, AND WHAT CSS CAN'T CHOOSE ====================================
   There aren't any rules to try here.

   Common mistakes:

   .Title            isn't the same as .title. Capital letters have to match your Java exactly.
   textbutton        is one type called textbutton, not two types. An element only has one type.
   .paneltext        is one class called paneltext. For text inside a panel, put a space
                     between them: .panel text
   .newtext          is one class called newtext. Put the type first: text.new
   .words*           means the same as .words. For everything inside it, put a space
                     before the *: .words *
   #heading .title   looks for titles inside the heading. For the heading and also the titles,
                     use a comma: #heading, .title
   addClass(".title")
                     shouldn't have the dot. In Java, write addClass("title").
   addClass("title new")
                     makes one class with a space in its name, and CSS can't choose it. Add each
                     class separately.
   wolfquest:quest-panel
                     is the type wolfquest and the state :quest-panel, so CrystalGUI skips the
                     rule. For a type from a mod, put | between its names: wolfquest|quest-panel
   .panel :first-child
                     has a space, so it chooses the first element in every container INSIDE a
                     panel. For the first panel itself, leave out the space: .panel:first-child
   :nth-child(0)     chooses nothing, because counting starts at 1.

   What CSS can't choose:

   The parts of an element, such as the word on a button. Ordinary selectors can't choose them,
   but ::part() can. The guide to ::part() explains how. */
```

</details>
