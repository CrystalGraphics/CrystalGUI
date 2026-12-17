---
title: "Lists: bullets and numbers with list-style and ::marker"
description: How to put a bullet or a number in front of elements, choose what it is, where it goes and how it looks.
sidebar_position: 3
kind: reference
---

# Lists: bullets and numbers with list-style and ::marker

<!-- remake: python tools/studio/studio.py take css/reference/layout/flow/lists -->

A shopping list has a dot in front of each thing to buy, and a recipe has a number in front of each step. **CSS can draw
those for you.** You say which elements are items of a list, and each one gets a bullet or a number in front of it. Add
an item in the middle, and the numbers below it change by themselves.

The bullet or number in front of an item is called its **marker**.

<p><img src="../../../../../images/css/reference/layout/flow/lists/overview.webp" alt="Four slate cards, each with the same three steps as a list: with round bullets, with bold gold numbers, with blue Roman numerals and with green arrows" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 200px;
    align-items: center; justify-content: center;
}
.list {
    width: 270px;
    gap: 12px;
    padding-left: 52px;
}
.a { list-style-type: disc; }
.b { list-style-type: decimal; }
.c { list-style-type: upper-roman; }
.d { list-style-type: "→ "; }
```

</details>

### How it works

A recipe for bread is three steps. In Java that's three ordinary elements in a container, with nothing list-like about
them yet:

```java
UIElement steps = new UIElement();                 // the list
steps.addClass("steps");
for (String step : List.of("Find three wheat", "Open a crafting table", "Make the bread")) {
    UIElement item = new UIElement();              // one item
    item.append(new UIText(step));
    steps.append(item);
}
```

**CSS makes them items, with `display: list-item`.** A marker hangs to the left of its item, so give the list some
padding on the left for the markers to go in:

```css
.steps {
    padding-left: 28px;
}

.steps > * {
    display: list-item;
}
```

That's a list, with a dot in front of each step. For a recipe, change what the marker is:

```css
.steps > * {
    display: list-item;
    list-style-type: decimal;
}
```

Now it reads *1. Find three wheat*, *2. Open a crafting table*, *3. Make the bread*.

### Things you can make

The marker can be a number, a numeral or any text you like, emoji included, which is where it gets fun:

<p><img src="../../../../../images/css/reference/layout/flow/lists/make.webp" alt="Four lists. Quest objectives with green ticks in front of three tasks. A recipe numbered 1, 2 and 3 in gold. Server rules numbered with Roman numerals. A leaderboard with gold, silver and bronze medals in front of three names" width="880"></p>

- **Quest objectives:** `list-style-type` takes any text in quotes. Here it's a tick.
- **A recipe:** `decimal` numbers them, and `::marker` makes only the numbers gold.
- **Server rules:** `upper-roman`, for when the rules are Very Official.
- **A leaderboard:** a different marker on each row, with `:nth-child()`.

<details>
<summary>The CSS for these</summary>

**Quest objectives**

```css
.l {
    width: 250px;
    gap: 12px;
    padding: 20px 18px 20px 52px;
    border-radius: 18px; background: #1d2431;
}
.i { display: list-item; list-style-type: "✅ "; }
.i text { font-size: 19px; }
```

**A recipe**

```css
.l {
    width: 254px;
    gap: 12px;
    padding: 20px 14px 20px 44px;
    border-radius: 18px; background: #1d2431;
}
.i { display: list-item; list-style-type: decimal; }
.i text { font-size: 18px; }
.i::marker { color: #f6c453; font-weight: bold; }
```

**Server rules**

```css
.l {
    width: 252px;
    gap: 12px;
    padding: 20px 14px 20px 58px;
    border-radius: 10px; background: #f0e2bf;
}
.i { display: list-item; list-style-type: upper-roman; }
.i text { color: #4a3a1c; font-size: 19px; }
.i::marker { color: #9a3b2e; font-weight: bold; }
```

**A leaderboard**

```css
.l {
    width: 232px;
    gap: 14px;
    padding: 20px 14px 20px 58px;
    border-radius: 18px; background: #1d2431;
}
.i { display: list-item; }
.i text { font-size: 23px; font-weight: bold; }
.i:nth-child(1) { list-style-type: "🥇 "; }
.i:nth-child(2) { list-style-type: "🥈 "; }
.i:nth-child(3) { list-style-type: "🥉 "; }
```

</details>

### The parts of a list item

- **The item** is your element. Its background, border and padding are its own.
- **The marker** is the dot or number, which CrystalGUI makes. You never create it in Java.
- **The contents** are what you put in the item, such as its text.

### When to use it

Use it when each element is one point in a series: steps, rules, rewards, patch notes. If the elements are things players
pick from, such as a menu, they don't need markers, and an ordinary [flexbox](../basics/flexbox.md) column is enough.

| Property | What it does |
|---|---|
| [display](#display-list-item): `list-item` | makes an element an item, with a marker |
| [list-style-type](#list-style-type) | chooses the marker: a dot, numbers, letters or text of your own |
| [list-style-position](#list-style-position) | puts the marker outside the item, or inside it |
| [list-style](#list-style) | both of those in one line |
| [::marker](#marker-pseudo-element) | styles the marker: its colour, its font |

---

## display: list-item

Makes an element a list item. It's laid out like [display](../basics/display-and-visibility.md#display): `block`, and gets a marker.

```css
.reward {
    display: list-item;
}
```

Here are three steps as plain rows, as list items, and as list items whose counter starts at 9:

<p><img src="../../../../../images/css/reference/layout/flow/lists/list-item.webp" alt="Three steps on a slate card, three times. As plain rows they have no markers. With display list-item, each has a round bullet. With list-style-type decimal and counter-reset list-item 9 on the list, they're numbered 10, 11 and 12" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 190px;
    align-items: center; justify-content: center;
}
.steps {
    width: 270px;
    gap: 8px;
    padding-left: 60px;
}
```

</details>

**How it combines:**

- **The items directly inside one container are one list,** and are counted together from 1.
- **A list inside an item is a list of its own,** and starts again from 1.
- **The number comes from a counter called `list-item`,** which adds one at each item by itself. It's an ordinary
  [counter](../../selectors/counters-and-quotes.md), so [counter-reset](../../selectors/counters-and-quotes.md#counter-reset) on
  the list can start it somewhere else: `counter-reset: list-item 9` makes the first item 10.

**Default:** no element is a list item until you write this · **Inherited:** no · **Animates:** no

---

## list-style-type

Chooses what the marker is. Set it on the items, or on the list: they inherit it.

```css
.steps {
    list-style-type: upper-roman;
}
```

The three steps are numbered *I.*, *II.* and *III.*

Here are the same three steps with nine of the values in the table below:

<p><img src="../../../../../images/css/reference/layout/flow/lists/types.webp" alt="Nine slate cards of the same three steps. disc: round bullets. circle: hollow circles. square: small squares. decimal-leading-zero: 01. 02. 03. lower-alpha: a. b. c. upper-roman: I. II. III. lower-greek: alpha, beta and gamma. An arrow in quotes: the same arrow on every step. none: no markers" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 190px;
    align-items: center; justify-content: center;
}
.steps {
    width: 270px;
    gap: 8px;
    padding-left: 70px;
}
.steps > * { display: list-item; }
```

</details>

**Values**

A number or a letter is followed by a full stop and a space. A dot or a square is followed by a space.

| Value | The first three markers | Try |
|---|---|---|
| `disc` | • • • | `list-style-type: disc` |
| `circle` | ◦ ◦ ◦ | `list-style-type: circle` |
| `square` | ■ ■ ■ | `list-style-type: square` |
| `decimal` | 1. 2. 3. | `list-style-type: decimal` |
| `decimal-leading-zero` | 01. 02. 03. | `list-style-type: decimal-leading-zero` |
| `lower-alpha` | a. b. c. | `list-style-type: lower-alpha` |
| `upper-alpha` | A. B. C. | `list-style-type: upper-alpha` |
| `lower-latin` | the same as `lower-alpha` | `list-style-type: lower-latin` |
| `upper-latin` | the same as `upper-alpha` | `list-style-type: upper-latin` |
| `lower-roman` | i. ii. iii. | `list-style-type: lower-roman` |
| `upper-roman` | I. II. III. | `list-style-type: upper-roman` |
| `lower-greek` | α. β. γ. | `list-style-type: lower-greek` |
| text in quotes | that text, the same on every item. Nothing is added after it, so put your own space in | `list-style-type: "→ "` |
| `none` | no marker | `list-style-type: none` |
| the name of an `@counter-style` | whatever that style writes, with its `prefix` before it and its `suffix` after it | `list-style-type: medal` |

A name that isn't any of these numbers the items as `decimal`.

**To number with words or symbols of your own,** make a style with
[@counter-style](../../selectors/counters-and-quotes.md#counter-styles) and use its name. The web's shorter way of writing
one in place, `symbols("★" "☆")`, is accepted, but at the moment it numbers the items `1.`, `2.`, `3.`.

**How it combines:** it only shows on an element with `display: list-item`. [list-style](#list-style) sets it too, so write it after
`list-style` to change only the marker.

**Default:** `disc` · **Inherited:** yes · **Animates:** no

---

## list-style-position

Chooses whether the marker hangs outside the item or is the first thing inside it. The difference shows on an item with
a background, or with text long enough to wrap.

```css
.steps > * {
    display: list-item;
    list-style-position: inside;
    background: #2b2118;
}
```

The number is on the dark background, with the text straight after it.

<p><img src="../../../../../images/css/reference/layout/flow/lists/list-style-position.webp" alt="Two cards with the same numbered item on a dark brown background. With outside, the gold number hangs to the left of the brown. With inside, the number is on the brown, before the text" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 200px;
    align-items: center; justify-content: center;
}
.list { width: 300px; padding-left: 36px; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `outside` | the marker hangs to the left of the item, outside its background and border. A long item's second line lines up with its first | `list-style-position: outside` |
| `inside` | the marker is the first thing inside the item, within its padding and on its background | `list-style-position: inside` |

**How it combines:** an `outside` marker is outside the item's background, so give the list some padding on the left for it, as
the example at the top of the page does.

**Default:** `outside` · **Inherited:** yes · **Animates:** no

---

## list-style

Sets [list-style-type](#list-style-type) and [list-style-position](#list-style-position) in one line, in either order.

```css
.steps {
    list-style: square inside;
}
```

<p><img src="../../../../../images/css/reference/layout/flow/lists/list-style.webp" alt="Three slate cards of the steps on dark strips. With list-style square, small squares hang outside the strips. With upper-roman inside, I. II. III. are on the strips. With none, there are no markers" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 190px;
    align-items: center; justify-content: center;
}
.steps {
    width: 270px;
    gap: 8px;
    padding-left: 50px;
}
.steps > * { display: list-item; padding: 2px 8px; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| a type | that marker, outside | `list-style: square` |
| a position | a `disc`, in that position | `list-style: inside` |
| both | that marker, in that position | `list-style: upper-roman inside` |
| `none` | no marker | `list-style: none` |

It also sets [list-style-image](../../web-compatibility.md#list-style-image), the web's property for using a picture as
the marker. **CrystalGUI accepts `list-style-image` and doesn't draw it.** For a picture in front of each item, give
[::before](../../selectors/pseudo-elements.md) a background.

**How it combines:** a part you leave out goes back to its default, so `list-style: inside` makes the marker a disc again.

**Default:** `disc outside` · **Inherited:** yes · **Animates:** no

---

<a id="marker-pseudo-element"></a>
## ::marker

Chooses the marker of a list item, so you can style it on its own. The classic use is coloured numbers beside plain
text:

```css
.steps > *::marker {
    color: gold;
    font-weight: bold;
}
```

The numbers are gold and bold, and the steps beside them don't change.

<p><img src="../../../../../images/css/reference/layout/flow/lists/marker.webp" alt="The three numbered steps twice. With no rule for ::marker, the numbers are white like the steps. With the rule, the numbers are gold and bold and the steps are still white" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 190px;
    align-items: center; justify-content: center;
}
.steps {
    width: 270px;
    gap: 8px; list-style-type: decimal;
    padding-left: 60px;
}
.steps > * { display: list-item; }
```

</details>

**How it combines:**

- **It only chooses something on an element with `display: list-item`,** and only while that item has a marker. With
  `list-style-type: none`, there's nothing to style.
- **The marker inherits from its item,** so it's the colour of the item's text until a rule like this one changes it.

