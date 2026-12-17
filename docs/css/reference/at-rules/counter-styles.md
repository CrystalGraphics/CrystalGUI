---
title: "@counter-style: number things your own way"
description: Every descriptor of @counter-style, for numbering with words, symbols or a system of your own.
sidebar_position: 10
kind: reference
---

# @counter-style: number things your own way

<!-- remake: python tools/studio/studio.py take css/reference/at-rules/counter-styles -->

A list is numbered 1, 2, 3, and CSS also knows *a, b, c* and *I, II, III*. But a leaderboard might want *Gold, Silver,
Bronze*, and a star rating wants ★, ★★, ★★★. **`@counter-style` describes a way of numbering: what to write for 1, what
to write for 2, and so on.** You give it a name, and use the name wherever CSS asks for a numbering style.

<p><img src="../../../../images/css/reference/at-rules/counter-styles/overview.webp" alt="Three names as a list on a slate card, twice. With decimal they are numbered 1., 2. and 3. With the medal style of the page's example, the markers say Gold:, Silver: and Bronze:" width="880"></p>

---

## @counter-style

Declares a numbering style. It needs two decisions: the **symbols** to number with, and the **system**, which is how to
use them once they run out. Here's a leaderboard's Java: a container, and a row for each name directly inside it.

```java
UIElement ranks = new UIElement();
ranks.addClass("ranks");
for (String name : List.of("Alex", "Steve", "Efe")) {
    UIElement row = new UIElement();
    row.append(new UIText(name));
    ranks.append(row);
}
```

```css
@counter-style medal {
    system: fixed;
    symbols: "Gold" "Silver" "Bronze";
    suffix: ": ";
}

.ranks {
    padding-left: 90px;
}

.ranks > * {
    display: list-item;
    list-style-type: medal;
}
```

The three rows read *Gold: Alex*, *Silver: Steve* and *Bronze: Efe*, as the second card above shows.
[display: list-item](../layout/lists.md#display-list-item) makes each row an item of a list, with a marker in front of
it, and `padding-left` leaves the markers room.

The lines inside `@counter-style` are called **descriptors**, because they describe the style.

---

### system

`system` chooses how the symbols are used, and above all what happens once they run out:

| `system` | What it writes for 1, 2, 3, 4 and 5, with the symbols `"A" "B" "C"` | Write |
|---|---|---|
| `symbolic`, which is the default | A, B, C, AA, BB: round again, with one more of each each time | `symbolic` |
| `cyclic` | A, B, C, A, B: round again, unchanged | `cyclic` |
| `fixed` | A, B, C, then 4, 5: each once, then ordinary numbers. `fixed 3` starts the symbols at 3 instead of 1 | `fixed` |
| `alphabetic` | A, B, C, AA, AB: like the columns of a spreadsheet. It needs at least two symbols | `alphabetic` |
| `numeric` | B, C, BA, BB, BC: the symbols are digits, the first being zero. It needs at least two | `numeric` |
| `additive` | the symbols have values that add up, like Roman numerals. It uses `additive-symbols` instead of `symbols` | `additive` |
| `extends` and a style's name | whatever that style writes, with the other descriptors here changed | `extends decimal` |

Each card is a list of five rows, numbered by a style with the symbols `"A" "B" "C"` and the system on its label.
`additive` gives `additive-symbols` the values `5 "V", 1 "I"` instead, and `extends decimal` changes only the suffix, to `") "`:

<p><img src="../../../../images/css/reference/at-rules/counter-styles/systems.webp" alt="Seven slate cards, each a list of the five names Alex, Steve, Efe, Kai and Noor. symbolic: A, B, C, AA, BB. cyclic: A, B, C, A, B. fixed: A, B, C, 4, 5. alphabetic: A, B, C, AA, AB. numeric: B, C, BA, BB, BC. additive: I, II, III, IIII, V. extends decimal: 1), 2), 3), 4), 5)" width="880"></p>

The first three rows look the same in most cards. **The system shows itself on the fourth and fifth.**

---

### The other descriptors

| Descriptor | What it says | For example, write |
|---|---|---|
| `symbols` | the words or characters to number with, in order, with spaces between them | `"★"` |
| `additive-symbols` | for `additive`: each value and its symbol, largest first. With these, 7 is written VII | `5 "V", 1 "I"` |
| `prefix` | what goes before the number in a list marker | `"("` |
| `suffix` | what goes after the number in a list marker. Without it, that's a full stop and a space | `") "` |
| `negative` | what goes before a number below zero, and after it if you give two. Without it, a minus sign | `"(" ")"` |
| `pad` | a length to fill short numbers up to, and what with. With `3 "0"`, 7 is written 007 | `3 "0"` |
| `range` | the numbers the style is used for, from and to. `infinite` is no limit. Others are written by the fallback | `1 10` |
| `fallback` | the style to use for a number this one can't write. Without it, `decimal` | `upper-roman` |

Each card is the same five rows, with a style that `extends decimal` and changes what its label says. The `negative` card
writes its digits with a `numeric` system instead, because `negative` doesn't work on an `extends` style at the moment,
and the `range` card numbers with a plus sign:

<p><img src="../../../../images/css/reference/at-rules/counter-styles/descriptors.webp" alt="Four slate cards, each a list of the five names. prefix and suffix: (1), (2) and so on. pad 3 zero: 001. to 005. negative, with the ten digits as symbols, on a list that starts at minus 2: (2). (1). 0. 1. 2. range 1 3 with fallback upper-roman: a plus sign for 1 to 3, then IV. and V." width="880"></p>

The `negative` card's list starts at −2, from `counter-reset: list-item -3` on the list: its first two rows are below
zero, so they get the brackets instead of a minus sign. Its symbols are the ten digits, `"0"` to `"9"`, so it writes
ordinary numbers, as `decimal` does.

---

## How it combines

Each of these is about every `@counter-style`.

---

### Use its name for list markers or in counter()

Use the name in [list-style-type](../layout/lists.md#list-style-type) for list markers, as above, or as the second
word of [counter() or counters()](../selectors/counters-and-quotes.md#counter-and-counters) for a number in generated
text. **`prefix` and `suffix` are only for list markers.** `counter(list-item, medal)` writes *Gold* on its own:

```css
.ranks > *::before {
    content: counter(list-item, medal) " - ";
}
```

<p><img src="../../../../images/css/reference/at-rules/counter-styles/counter.webp" alt="The leaderboard twice. As list markers, the rows read Gold: Alex, Silver: Steve and Bronze: Efe. Written with counter() in ::before, they read Gold - Alex, Silver - Steve and Bronze - Efe: the medal style's colon isn't there" width="880"></p>

---

### A style that can't work is skipped

A style that can't work is skipped whole, with a message in the game's log, such as `alphabetic` with one symbol or
`additive-symbols` out of order. A list that names it is numbered as if the name weren't known, with `decimal`:

```css
/* Wrong: alphabetic needs at least two symbols, so this style is skipped */
@counter-style broken {
    system: alphabetic;
    symbols: "A";
}
```

<p><img src="../../../../images/css/reference/at-rules/counter-styles/skipped.webp" alt="The five names twice. With a style that's alphabetic with the symbols A and B, they're numbered A, B, AA, AB, BA. With the broken style, which has only A, they're numbered 1. to 5." width="880"></p>

---

### One name for the whole game

A style's name is shared by every stylesheet, in every app, as a [@font-face](../text/fonts.md#font-face) family is. If
two stylesheets declare `@counter-style medal`, the one read last is used everywhere. Give your styles names only your
mod would use, such as `mymod-medal`.

---

### What isn't used

The web's `speak-as`, which says how a screen reader should say the number, is read and does nothing. `symbols()`, the
web's way of writing a style inside a value, numbers things in ordinary digits at the moment.

**Used in:** [Lesson 15: Add text and numbers with ::before, ::after and counters](../../core/15-add-text-and-numbers-with-before-after-and-counters.md)
