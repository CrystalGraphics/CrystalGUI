---
title: "Nesting: write rules inside rules"
description: How to write a rule inside another so the start of its selector isn't repeated, and what & means.
sidebar_position: 5
kind: reference
---

# Nesting: write rules inside rules

<!-- remake: python tools/studio/studio.py take css/reference/at-rules/nesting -->

An address book doesn't write the town on every line. It writes the town once and lists the streets under it. **Nesting
does that for selectors.** These three rules are all about a shop's `.card`:

```css
.card {
    background: #475569;
}

.card .title {
    color: #ffd257;
}

.card:hover {
    background: #5c4526;
}
```

Nested, `.card` is written once, and the other two go inside it:

```css
.card {
    background: #475569;

    .title {
        color: #ffd257;
    }

    &:hover {
        background: #5c4526;
    }
}
```

The two do exactly the same. Here's each one, with the mouse over the card:

<p><img src="../../../../images/css/reference/at-rules/nesting/overview.webp" alt="A slate card with the gold title Iron sword and a tip, Two sharp edges, twice, with the mouse over it. With the three rules and with the nested rule, the card is brown and its title gold: the two pictures are the same" width="880"></p>

Nesting keeps everything about a card in one place, so deleting the card's styles is deleting one block, and most CSS on
the web is written this way now.

---

## The & selector

**`&` stands for the selector of the rule you're inside.** A rule written inside another, with no `&`, means
*anywhere inside it*: `.title` inside `.card { }` is `.card .title`. You need `&` when the inner selector means something
else, such as the card itself while something is true of it.

These examples use two cards, made by one method. Each card holds its title and a tip, both directly inside it:

```java
UIElement card(String name, String note) {
    UIElement card = new UIElement();
    card.addClass("card");
    UIText title = new UIText(name);
    title.addClass("title");
    UIText tip = new UIText(note);
    tip.addClass("tip");
    card.append(title, tip);
    return card;
}
```

The first card is rare, and inside the shop. The second is neither:

```java
UIElement shop = new UIElement();
shop.addClass("shop");
UIElement sword = card("Iron sword", "Two sharp edges");
sword.addClass("rare");
shop.append(sword);
board.append(shop, card("Bread", "Three hunger"));
```

**Values**

| Inside `.card { }`, write | It means | Try |
|---|---|---|
| a selector on its own | that, anywhere inside the card | `.title { color: gold; }` |
| `>` and a selector | that, directly inside the card | `> .tip { color: gray; }` |
| `&` joined to something, with no space | the card itself, when it's also that | `&.rare { color: gold; }` |
| something, then `&` | the card, when it's inside that | `.shop & { width: 200px; }` |

<p><img src="../../../../images/css/reference/at-rules/nesting/ampersand.webp" alt="Four pictures of the same two slate cards, Iron sword, which is rare and in the shop, and Bread. With .title inside .card, both titles are gold. With the rule for .tip directly inside, both tips are light blue. With &.rare, only Iron sword's card is brown. With .shop &, only Iron sword's card has a gold border" width="880"></p>

`&.rare` and `.shop &` both choose only *Iron sword*: it's the one card that's rare, and the one card in the shop.
`.title` and `> .tip` choose inside both cards.

---

### The space after & matters

`&:hover` is the card while it's pointed at. `& :hover`, with a space, is anything inside the card that's pointed at.
Here the mouse is over the card's title:

```css
.card {
    &:hover {
        background: #5c4526;
    }
}
```

```css
.card {
    & :hover {
        background: #5c4526;
    }
}
```

<p><img src="../../../../images/css/reference/at-rules/nesting/space.webp" alt="The Iron sword card twice, with the mouse over its title. With &:hover, the whole card is brown. With & :hover, only the title's own strip is brown, and the card stays slate" width="880"></p>

---

## What a nested rule can hold

Each of these is about every nested rule.

---

### Styles and rules mixed, as deep as you need

A rule can hold its own styles and nested rules side by side, and nested rules can hold more nested rules, up to 32
levels deep. Two or three levels is usually as far as it stays readable. **The outer rule's own styles come first**, so a
nested rule with the same points wins over them.

If the outer rule lists several selectors, such as `.card, .slot`, `&` stands for the whole list: `&:hover` is either
of them while it's pointed at.

---

### @media, @container and @supports inside a rule

[@media](media-and-container-queries.md#media), [@container](media-and-container-queries.md#container-rule) and
[@supports](supports.md) can go inside a rule. The styles in them are that rule's, while the condition is true. Here
a shop holds both cards. It lines them up in a row, and in a window 400 pixels wide or less, in a column:

```css
.shop {
    flex-direction: row;

    @media (max-width: 400px) {
        flex-direction: column;
    }
}
```

<p><img src="../../../../images/css/reference/at-rules/nesting/media.webp" alt="The shop twice. In a window 700 pixels wide, its two cards, Iron sword and Bread, are side by side. In a window 380 pixels wide, they're one above the other" width="880"></p>

[@layer](layers.md) can't go inside a rule, and is skipped with everything inside it.

**Used in:** [Lesson 9, Nesting: keep an element's rules together](../../core/09-nesting.md)
