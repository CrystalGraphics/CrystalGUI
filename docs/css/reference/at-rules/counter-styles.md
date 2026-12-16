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

<p><img src="../../../../images/css/reference/at-rules/counter-styles/overview.webp" alt="Three names as a list, twice. With decimal they are numbered 1, 2 and 3. With a counter style of their own, the markers say Gold, Silver and Bronze" width="752"></p>

---

## @counter-style

Declares a numbering style. It needs two decisions: the **symbols** to number with, and the **system**, which is how to
use them once they run out.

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

The three rows read *Gold: Alex*, *Silver: Steve* and *Bronze: Efe*.

**Values**

The lines inside are called **descriptors**, because they describe the style. `system` chooses how the symbols are used:

| `system` | What it writes for 1, 2, 3, 4 and 5, with the symbols `"A" "B" "C"` | Write |
|---|---|---|
| `symbolic`, which is the default | A, B, C, AA, BB: round again, with one more of each each time | `symbolic` |
| `cyclic` | A, B, C, A, B: round again, unchanged | `cyclic` |
| `fixed` | A, B, C, then 4, 5: each once, then ordinary numbers. `fixed 3` starts the symbols at 3 instead of 1 | `fixed` |
| `alphabetic` | A, B, C, AA, AB: like the columns of a spreadsheet. It needs at least two symbols | `alphabetic` |
| `numeric` | B, C, BA, BB, BC: the symbols are digits, the first being zero. It needs at least two | `numeric` |
| `additive` | the symbols have values that add up, like Roman numerals. It uses `additive-symbols` instead of `symbols` | `additive` |
| `extends` and a style's name | whatever that style writes, with the other descriptors here changed | `extends decimal` |

The other descriptors:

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

**How it combines:**

- **Use the name in [list-style-type](../layout/lists.md#list-style-type)** for list markers, or as the second word of
  [counter() or counters()](../selectors/counters-and-quotes.md#counter-and-counters) for a number in generated text.
- **`prefix` and `suffix` are only for list markers.** `counter(rank, medal)` writes *Gold* on its own.
- **A style that can't work is skipped whole,** such as `alphabetic` with one symbol or `additive-symbols` out of order.
- **The web's `speak-as` is read and does nothing,** and `symbols()`, its way of writing a style inside a value, numbers
  things in ordinary digits at the moment.

**Used in:** no guides at the moment
