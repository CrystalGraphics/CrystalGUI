---
title: "@function, @mixin and if(): reuse sums and whole sets of styles"
description: How to name a calculation or a set of styles once and use it in many rules, and how to choose a value by a condition.
sidebar_position: 8
kind: reference
---

# @function, @mixin and if(): reuse sums and whole sets of styles

<!-- remake: python tools/studio/studio.py take css/reference/at-rules/functions-and-mixins -->

A [CSS variable](../../core/09-reuse-colours-and-sizes-with-variables.md) lets you name one value and use it in twenty
places. Sometimes what you're repeating is bigger than a value, or isn't the same each time. There are three tools for
that, and which one you want depends on what's being repeated:

| You keep writing | Use |
|---|---|
| the same **few lines together**, such as a background, a border and some padding | [@mixin](#mixin) |
| the same **sum with different numbers in it**, such as *twice the gap* | [@function](#function) |
| **one of two values**, depending on something | [if()](#if) |

Every example on this page styles one shop card, with three pieces of text on it: a price, a reward and a sale.

```java
UIText price = new UIText("40 gold");
price.addClass("price");
UIText reward = new UIText("Wolf pelt");
reward.addClass("reward");
UIText sale = new UIText("Sale");
sale.addClass("sale");
card.append(price, reward, sale);
```

<p><img src="../../../../images/css/reference/at-rules/functions-and-mixins/overview.webp" alt="A slate shop card with 40 gold, Wolf pelt and Sale, twice. With no CSS of yours, they're plain white words. With the mixin from the next section applied to all three, each is a tag with a dark border and padding: 40 gold on gold, Wolf pelt on gold with round corners, and Sale on tomato red, from an argument" width="880"></p>

---

<a id="mixin"></a><a id="apply"></a>
## @mixin and @apply

`@mixin` gives a set of styles a name. `@apply` puts that set into a rule.

Say every reward, price tag and badge in your shop is gold with a dark border and a little padding:

```css
@mixin --tag {
    background: #d9a93f;
    color: #2b2118;
    border: 2px solid #5c4526;
    padding: 4px 8px;
}

.price {
    @apply --tag;
}

.reward {
    @apply --tag;
    border-radius: 8px;
}
```

Both rules get all four lines, as if they were typed there, and `.reward` adds round corners of its own:

<p><img src="../../../../images/css/reference/at-rules/functions-and-mixins/mixin.webp" alt="The shop card twice. Without the rules, the three words are plain. With them, 40 gold and Wolf pelt are gold tags with a dark border, Wolf pelt's corners round, and Sale stays plain, because no rule applies the mixin to it" width="880"></p>

A mixin can take **arguments**, for the part that's different each time. Here the colour is one, with gold for when
nobody says:

```css
@mixin --tag(--fill: #d9a93f) {
    background: var(--fill);
    color: #2b2118;
    border: 2px solid #5c4526;
    padding: 4px 8px;
}

.price {
    @apply --tag;
}

.sale {
    @apply --tag(tomato);
}
```

<p><img src="../../../../images/css/reference/at-rules/functions-and-mixins/arguments.webp" alt="The shop card twice. With @apply --tag on .sale, Sale is a gold tag, the argument's default. With @apply --tag(tomato), Sale is a tomato red tag with the same border and padding" width="880"></p>

**What you can write**

| Written | What it does | Try |
|---|---|---|
| `@mixin` and a name, then a block | declares the set of styles. The name starts with two hyphens | `@mixin --tag { padding: 4px; }` |
| names in brackets after the name | arguments, which the block reads with `var()` | `@mixin --tag(--fill) { background: var(--fill); }` |
| `:` and a value after an argument | what the argument is when it's left out | `@mixin --tag(--fill: gold) { background: var(--fill); }` |
| `@apply` and the name, inside a rule | puts the styles into that rule | `.price { @apply --tag; }` |
| `@apply`, the name and values in brackets | the same, with those arguments, in order | `.sale { @apply --tag(tomato); }` |
| `@contents`, inside a mixin | the place where a block written after `@apply` goes. A block after `@contents` itself is used when `@apply` brings none | `@mixin --hovered { &:hover { @contents { opacity: 0.8; } } }` |
| `@private`, inside a mixin | variables only the mixin can see, so their names can't clash with yours | `@mixin --tag { @private { --edge: 2px; } border: var(--edge) solid gold; }` |

---

### Pass a block in with @contents

`@contents` marks a place in the mixin where the rule that applies it can put styles of its own, written in a block
after `@apply`. This mixin is about hovering, and leaves what happens on hover to each rule:

```css
@mixin --tag {
    background: #d9a93f;
    color: #2b2118;
    border: 2px solid #5c4526;
    padding: 4px 8px;
}

@mixin --hovered {
    &:hover {
        @contents {
            opacity: 0.6;
        }
    }
}

.price {
    @apply --tag;
    @apply --hovered {
        background: #ffd257;
    }
}

.reward {
    @apply --tag;
    @apply --hovered;
}
```

<p><img src="../../../../images/css/reference/at-rules/functions-and-mixins/contents.webp" alt="The shop card twice, with the mouse over a tag. Over 40 gold, the tag turns bright yellow: the block .price passed in. Over Wolf pelt, which passed no block, the tag fades to the mixin's own opacity" width="880"></p>

---

### How mixins combine

- **What comes out is ordinary CSS in your rule,** so a line of your own after `@apply` beats the same property from the
  mixin, as `.reward`'s corners do above.
- **An argument with no default has to be given,** or the `@apply` puts nothing in.
- **A mixin can hold nested rules,** such as `&:hover`, which are about the rule that applies it.
- **Declare a mixin before you use it:** in the same stylesheet, in one it imports, or in one that's loaded earlier.

---

<a id="function"></a>
## @function

Declares a calculation with a name. You call it where you'd write a value, and CSS works the answer out.

```css
@function --double(--size <length>) {
    result: calc(var(--size) * 2);
}

.price {
    background: #d9a93f;
    color: #2b2118;
    padding: --double(8px);
}
```

The tag's padding is `16px`. The line called `result` is the answer, and everything in front of it is for getting there.
Each card gives `--double()` something else:

<p><img src="../../../../images/css/reference/at-rules/functions-and-mixins/function.webp" alt="Four shop cards with the gold 40 gold tag. With --double(2px), it has 4 pixels of padding. With --double(8px), 16. With --double(16px), 32, so the tag is big. With --double(gold), which isn't a length, the padding line is removed and the tag has none" width="880"></p>

The last card's call isn't a `<length>`, so the whole `padding` line is removed, as the next table says.

**What you can write**

| Written | What it does | Try |
|---|---|---|
| a name and arguments in brackets | what the function is called and what it's given. Both start with two hyphens | `@function --double(--size) { result: calc(var(--size) * 2); }` |
| a type after an argument, in `<` `>` | the argument has to be that kind of value, such as `<length>` or `<color>`. A call with anything else is invalid | `@function --double(--size <length>) { result: calc(var(--size) * 2); }` |
| `:` and a value after an argument | what the argument is when it's left out | `@function --pad(--size: 4px) { result: var(--size); }` |
| `returns` and a type | what kind of value the answer has to be | `@function --double(--size) returns <length> { result: calc(var(--size) * 2); }` |
| a variable inside the block | a step on the way, which only the function can see | `@function --pad(--size) { --half: calc(var(--size) / 2); result: var(--half) var(--size); }` |
| `result` | the answer. If there are several, the last one is used | `@function --same(--size) { result: var(--size); }` |

---

### How functions combine

- **A call that doesn't work out removes its whole line,** as a `var()` with no value does: a missing argument with no
  default, one argument too many, or a value of the wrong type. That's the last card above.
- **A function can call another, but never itself,** directly or through a third.
- **It can read the element's own CSS variables,** and an argument or a variable of its own with the same name hides
  them.

---

<a id="if"></a>
## if()

Chooses a value by a condition, inside one line.

```css
.price {
    background: #d9a93f;
    color: #2b2118;
    padding: 4px 8px;
    font-size: if(media(width >= 500px): 32px; else: 18px);
}
```

In a window `500px` wide or more, the price is `32px` tall. In a narrower one, it's `18px`. Read it as *if this: that
value; otherwise: this one*.

<p><img src="../../../../images/css/reference/at-rules/functions-and-mixins/if-media.webp" alt="The shop card twice. In a window 700 pixels wide, the 40 gold tag's words are big. In a window 380 pixels wide, they're small" width="880"></p>

**Values**

Write a condition, `:`, and the value for it. Separate the choices with `;`, and put `else` last.

| Condition | True when | Try |
|---|---|---|
| `media()` | the [@media](media-and-container-queries.md#media) condition inside it is true | `width: if(media(width >= 600px): 64px; else: 32px);` |
| `style()` with a variable and a value | the element's CSS variable has that value | `padding: if(style(--compact: yes): 4px; else: 12px);` |
| `style()` with just a variable | the element has that variable at all | `color: if(style(--team): var(--team); else: white);` |
| `supports()` | the [@supports](supports.md) condition inside it is true | `display: if(supports(display: grid-lanes): grid-lanes; else: grid);` |
| `else` | none of the others was | `width: if(media(width >= 600px): 64px; else: 32px);` |

---

### Ask about a variable with style()

`style()` asks about the element's own CSS variables, so one rule can give two looks, chosen by a variable set
somewhere else. Here the card sets `--compact`, and every tag inside it reads it:

```css
.price {
    background: #d9a93f;
    color: #2b2118;
    padding: if(style(--compact: yes): 2px 4px; else: 10px 20px);
}
```

<p><img src="../../../../images/css/reference/at-rules/functions-and-mixins/if-style.webp" alt="The shop card twice. With no --compact, the 40 gold tag has wide padding. With --compact: yes on the card, the tag is tight around its words" width="880"></p>

---

### How if() combines

- **The first condition that's true wins.** One that can't be read is false.
- **Conditions join with `and`, `or` and `not`.**
- **It chooses one value. For several properties at once,** a [@media](media-and-container-queries.md#media) block or a
  class reads better.

**Used in:** [Lesson 20: Reuse whole sets of styles and sums, with @mixin, @function and if()](../../core/20-reuse-whole-sets-of-styles-and-sums-with-mixin-and-function.md)
