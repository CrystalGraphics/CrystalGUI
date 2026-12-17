---
title: "Pseudo-elements: ::before, ::after, ::placeholder, ::selection and ::backdrop"
description: How to style, or add, a piece of an element that has no element of its own, such as a price's dollar sign.
sidebar_position: 17
kind: reference
---

# Pseudo-elements: ::before, ::after, ::placeholder, ::selection and ::backdrop

<!-- remake: python tools/studio/studio.py take css/reference/selectors/pseudo-elements -->

A **pseudo-element** is a piece of an element that your CSS can style, though your Java never made an element for it.
You write it after a selector with two colons, such as `.price::before`, which means *the piece before a price's text*.

Each of these cards holds one piece of text. The dollar sign, the star, the arrow and the rest come from CSS:

<p><img src="../../../../images/css/reference/selectors/pseudo-elements/before-and-after.webp" alt="Six slate cards. They read $ 40 with a gold dollar sign, Name with a red star after it, NEW in green before Wolf den, Next with an arrow after it, Feed the wolves between gold quotation marks, and 250 XP with XP in blue" width="720"></p>

| Pseudo-element | What it is |
|---|---|
| [::before and ::after](#before-and-after) | text or a small box added before or after what an element holds |
| [::placeholder](#placeholder) | the hint an empty text box shows |
| [::selection](#selection) | the part of a text box's text that's selected |
| [::backdrop](#backdrop) | the sheet that dims everything behind a modal dialog |

Two others have their own pages: [::part() styles the parts an element is made from](../../core/07-style-element-parts-with-part.md),
and `::highlight()` styles ranges of text that Java marks. After `::part()`, you can go on to `::before`, `::after`,
`::placeholder` or `::selection`, such as `.search::part(field)::placeholder`.

---

## ::before and ::after

Adds text before an element's own text, or after it. The [content](#content) property says what to add, and without it
nothing is added.

```java
UIText price = new UIText("40");
price.addClass("price");
```

```css
.price::before {
    content: "$ ";
    color: gold;
}
```

The element reads *$ 40*, with a gold dollar sign. **Its own text is still `40`:** `price.getText()` returns `40`, and
Java that changes the number doesn't need to know about the sign.

**On a text element, it takes these properties:**

| Property | Try |
|---|---|
| [content](#content) | `content: "$ "` |
| [color](../text/effects.md#color) | `color: gold` |
| [background-color](../images/backgrounds.md#background-color) | `background-color: #3b2a14` |
| [font-weight](../text/fonts.md#font-weight), [font-style](../text/fonts.md#font-style) | `font-weight: bold` |
| [text-decoration-line](../text/lines-and-wrapping.md#text-decoration-line), [text-decoration-color](../text/lines-and-wrapping.md#text-decoration-color) | `text-decoration-line: underline` |
| [text-shadow](../text/effects.md#text-shadow) | `text-shadow: 1px 1px black` |

**How it combines:**

- **A panel or another container takes every property,** as the next section shows.
- **An element that draws its own content adds nothing,** such as an image or a text box.
- **A button's words are a part,** so reach them through [::part()](../../core/07-style-element-parts-with-part.md):
  `button.next::part(label)::after`.
- **The added text is the element's size too:** the element gets wider, and wraps with the rest of its text.
- **It's the same size and font as the element's text.** [font-size](../text/fonts.md#font-size) and
  [font-family](../text/fonts.md#font-family) don't change it.
- **It can follow a state,** such as `.quest:disabled::after { content: " (closed)"; }`.

**Used in:** no guides at the moment

---

### On a panel or another container

On a container, `::before` and `::after` add **a new element** before and after the ones inside it. It's an element like
any other, so you can give it a size, a background, a border or a position. Use it for decoration that your Java
shouldn't have to make.

```java
UIElement quest = new UIElement();
quest.addClass("quest");
quest.append(new UIText("Wolf den"));
```

```css
.quest::before {
    content: "";
    height: 8px;
    background: #d9a93f;
}

.quest::after {
    content: "NEW";
    position: absolute;
    top: -10px;
    right: -10px;
    padding: 2px 8px;
    background: #c0392b;
    color: white;
}
```

The same card with no rules, then with the `::before` rule, which adds a gold strip across its top, then with both:

<p><img src="../../../../images/css/reference/selectors/pseudo-elements/containers.webp" alt="Three slate cards that say Wolf den. The first is plain. The second has a gold strip across its top. The third also has a red NEW label over its top right corner" width="720"></p>

- **`content` is still needed.** `content: ""` makes an empty box, and text in quotes puts that text in it.
- **Your Java never sees these elements:** `quest.children()` and `querySelector()` leave them out. Pressing one is the
  same as pressing the container.
- **They follow the container's classes and states,** such as `.quest:hover::after`.

---

### content

Says what [::before and ::after](#before-and-after) add. It does nothing anywhere else.

```css
.quote::before {
    content: "\201C";
}

.quote::after {
    content: "\201D";
}
```

**Values**

| Value | What it adds | Try |
|---|---|---|
| Text in quotes | that text. Several in a row are joined | `content: "$ "` |
| `attr(name)` | the value of one of the element's **attributes**, which its Java sets | `content: " (" attr(rarity) ")"` |
| `attr(name, "text")` | the attribute's value, or the text if the element has none | `content: attr(rarity, "common")` |
| `counter()` and `counters()` | a number CSS counts, on [its own page](counters-and-quotes.md#counter-and-counters) | `content: counter(quest) ". "` |
| `open-quote` and `close-quote` | a quotation mark, which [quotes](counters-and-quotes.md#quotes) chooses | `content: open-quote` |
| `no-open-quote` | nothing, but the quote still counts as opened, so a quote inside it gets the second pair of marks | `content: no-open-quote` |
| `no-close-quote` | nothing, but the quote counts as closed | `content: no-close-quote` |
| `url(...)` | a picture, [on a container](#show-a-picture) | `content: url(gem.png)` |
| `""` | nothing you can see | `content: ""` |
| `none` or `normal` | nothing | `content: none` |

**How it combines:** the element doesn't exist until `content` gives it something, so a `::before` with styles and no `content` shows nothing.

- **A backslash and a character's number add a character you can't type,** such as `\201C`, a curly opening quote.
- **Text after a `/` is accepted and not used,** as in `content: "★" / "favourite"`. On the web, a screen reader
  says it instead of the star.

**Default:** `normal` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

### Show an attribute's value

An **attribute** is a named value that an element carries, such as how rare an item is. Your Java declares it once, then
sets it on elements:

```java
private static final Attribute<String> RARITY = Attribute.of("rarity", String.class, "");
```

```java
UIText name = new UIText("Fang");
name.addClass("loot");
name.set(RARITY, "rare");
```

```css
.loot::after {
    content: " (" attr(rarity) ")";
}
```

The element reads *Fang (rare)*. When Java sets another value, the text follows. An element with no value for the
attribute gets the attribute's starting value, here nothing.

---

### Show a picture

`url(...)` adds a picture, at its own size. It works on a panel or another container, which gets a new image element
before or after its contents:

```java
UIElement reward = new UIElement();
reward.addClass("reward");
reward.append(new UIText("Amulet"));
```

```css
.reward {
    flex-direction: row;
    align-items: center;
    gap: 12px;
}

.reward::before {
    content: url(mymod:textures/gui/gem.png);
}
```

<p><img src="../../../../images/css/reference/selectors/pseudo-elements/url.webp" alt="Three slate cards, each with a picture before a word: a green gem before Amulet, a gold coin before 250 gold and a white heart before Health" width="720"></p>

- **A text element doesn't show it.** Put the text in a container, as above.
- **It has to be the only value:** write words in the element, or in `::after`.
- **Style it like any element,** such as [width](../layout/basics/size.md#width) to size it.

---

## ::placeholder

Styles the hint an empty text box shows, which your Java sets with `setPlaceholder(...)`. The hint shows while the text
box has focus.

The built-in hint, a paler version of the text's colour, then a gold one:

<p><img src="../../../../images/css/reference/selectors/pseudo-elements/placeholder.webp" alt="Two dark text boxes with a blue edge and the hint Name your wolf. The first hint is grey, the second gold" width="560"></p>

```css
textfield::placeholder {
    color: #d9a93f;
}
```

**It takes** [color](../text/effects.md#color) only.

**Used in:** no guides at the moment

---

## ::selection

Colours the text a player has selected in a text box, and the band behind it.

The built-in look, then a gold band with dark letters:

<p><img src="../../../../images/css/reference/selectors/pseudo-elements/selection.webp" alt="Two dark text boxes with the words Feed the wolves selected. In the first, white letters sit on a green band. In the second, dark letters sit on a gold band" width="560"></p>

```css
textfield::selection {
    background-color: #d9a93f;
    color: #1e2227;
}
```

**It takes**

| Property | What it colours | Try |
|---|---|---|
| [background-color](../images/backgrounds.md#background-color) | the band. Without it, the band has the colour in [selection-color](../text/text-boxes.md#selection-color) | `background-color: #c0392baa` |
| [color](../text/effects.md#color) | the selected letters. Without it, they keep their own | `color: white` |

- **At the moment, the code editor doesn't use `::selection`.**

**Used in:** no guides at the moment

---

## ::backdrop

A **modal dialog** is a dialog that has to be answered before the player can use anything else, which Java opens with
`showModal()`. Behind it, CrystalGUI puts a sheet that dims the rest. `::backdrop` chooses that sheet.

```java
Dialog dialog = new Dialog("Abandon the quest?");
dialog.addClass("warning");
document.append(dialog);
dialog.showModal();
```

```css
dialog.warning::backdrop {
    background: #400a0aaa;
}
```

Everything behind this dialog turns a dark, see-through red.

- **It takes every property a panel takes,** such as [backdrop-filter](../images/filters.md#backdrop-filter) to blur what's behind.
- **It follows the dialog's classes,** such as `dialog.warning`.
- **A dialog opened with `show()` has none.**

**Used in:** no guides at the moment

---

## Pseudo-elements explained elsewhere

A few belong with one feature, and are explained on that feature's page.

| Pseudo-element | What it chooses |
|---|---|
| `::marker` | the bullet or number of a list item. [Lists](../layout/flow/lists.md#marker-pseudo-element) |
| `::view-transition()` and its relatives, such as `::view-transition-group()` | the pictures that move while one view changes into another. [View transitions](../motion/view-transitions.md) |
| `::scroll-marker` | the dot for one slide of a carousel. [Carousels and scroll markers](../layout/scrolling/carousels.md) |
| `::part()` | a piece of a widget, such as a slider's handle. [Lesson 7](../../core/07-style-element-parts-with-part.md) |
