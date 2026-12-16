---
title: "Nesting: write rules inside rules"
description: How to write a rule inside another so the start of its selector isn't repeated, and what & means.
sidebar_position: 5
kind: reference
---

# Nesting: write rules inside rules

<!-- remake: python tools/studio/studio.py take css/reference/at-rules/nesting -->



An address book doesn't write the town on every line. It writes the town once and lists the streets under it. **Nesting
does that for selectors.** These three rules all start with `.card`:

```css
.card { background: #5c4526; }
.card .title { color: gold; }
.card:hover { background: #70542f; }
```

Nested, `.card` is written once, and the other two go inside it:

```css
.card {
    background: #5c4526;

    .title {
        color: gold;
    }

    &:hover {
        background: #70542f;
    }
}
```

The two do exactly the same. Nesting keeps everything about a card in one place, so deleting the card's styles is
deleting one block.

<p><img src="../../../../images/css/reference/at-rules/nesting/overview.webp" alt="A Buy button twice. From the outer rule it is dark gold. With the mouse over it, the rule nested inside with &:hover makes it bright gold" width="724"></p>

---

## The & selector

**`&` stands for the selector of the rule you're inside.** You need it when the inner selector isn't simply *something
inside the outer one*:

```css
.card {
    &:hover {               /* .card:hover, the card itself while it's pointed at */
        background: #70542f;
    }

    > .tip {                /* .card > .tip, a tip directly inside */
        color: gray;
    }

    .shop & {               /* .shop .card, this card when it's in a shop */
        width: 200px;
    }
}
```

**Values**

| Inside `.card { }`, write | It means | Try |
|---|---|---|
| a selector on its own | that, anywhere inside the card | `.title { color: gold; }` |
| `>` and a selector | that, directly inside the card | `> .tip { color: gray; }` |
| `&` joined to something, with no space | the card itself, when it's also that | `&.rare { color: gold; }` |
| something, then `&` | the card, when it's inside that | `.shop & { width: 200px; }` |

**How it combines:**

- **The space matters.** `&:hover` is the card while it's pointed at. `& :hover` is anything inside the card that's
  pointed at.
- **If the outer rule lists several selectors,** such as `.card, .slot`, then `&:hover` means either of them while it's
  pointed at.
- **Styles and nested rules can be mixed,** and rules can be nested up to 32 levels deep. Two or three levels is
  usually as far as it stays readable.
- **`@media`, `@container` and `@supports` can go inside a rule.** The styles in them are that rule's, while the
  condition is true:

  ```css
  .shop {
      flex-direction: row;

      @media (max-width: 400px) {
          flex-direction: column;
      }
  }
  ```

**Used in:** no guides at the moment
