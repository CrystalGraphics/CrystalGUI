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

<p><img src="../../../../images/css/reference/at-rules/functions-and-mixins/overview.webp" alt="Two tags made from one mixin. 40 gold is on a gold background, the mixin’s default. Sale is on a tomato red background, from the argument. Both have the same border, padding and corners" width="752"></p>

---

<a id="mixin"></a><a id="apply"></a>

## @mixin and @apply

`@mixin` gives a set of styles a name. `@apply` puts that set into a rule.

Say every reward, price tag and badge in your shop is gold with a dark border and a little padding:

```css
@mixin --tag {
    background: gold;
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

Both rules get all three lines, as if they were typed there, and `.reward` adds round corners of its own.

A mixin can take **arguments**, for the part that's different each time. Here the colour is one, with gold for when
nobody says:

```css
@mixin --tag(--fill: gold) {
    background: var(--fill);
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

**How it combines:**

- **What comes out is ordinary CSS in your rule,** so a line of your own after `@apply` beats the same property from the
  mixin.
- **An argument with no default has to be given,** or the `@apply` puts nothing in.
- **A mixin can hold nested rules,** such as `&:hover`, which are about the rule that applies it.
- **Declare a mixin before you use it:** in the same stylesheet, in one it imports, or in one that's loaded earlier.

**Used in:** no guides at the moment

---

<a id="function"></a>

## @function

Declares a calculation with a name. You call it where you'd write a value, and CSS works the answer out.

```css
@function --double(--size) {
    result: calc(var(--size) * 2);
}

.card {
    padding: --double(8px);
}
```

The card's padding is `16px`. The line called `result` is the answer, and everything in front of it is for getting there.

**What you can write**

| Written | What it does | Try |
|---|---|---|
| a name and arguments in brackets | what the function is called and what it's given. Both start with two hyphens | `@function --double(--size) { result: calc(var(--size) * 2); }` |
| a type after an argument, in `<` `>` | the argument has to be that kind of value, such as `<length>` or `<color>`. A call with anything else is invalid | `@function --double(--size <length>) { result: calc(var(--size) * 2); }` |
| `:` and a value after an argument | what the argument is when it's left out | `@function --pad(--size: 4px) { result: var(--size); }` |
| `returns` and a type | what kind of value the answer has to be | `@function --double(--size) returns <length> { result: calc(var(--size) * 2); }` |
| a variable inside the block | a step on the way, which only the function can see | `@function --pad(--size) { --half: calc(var(--size) / 2); result: var(--half) var(--size); }` |
| `result` | the answer. If there are several, the last one is used | `@function --same(--size) { result: var(--size); }` |

**How it combines:**

- **A call that doesn't work out removes its whole line,** as a `var()` with no value does: a missing argument with no
  default, one argument too many, or a value of the wrong type.
- **A function can call another, but never itself,** directly or through a third.
- **It can read the element's own CSS variables,** and an argument or a variable of its own with the same name hides
  them.

**Used in:** no guides at the moment

---

<a id="if"></a>

## if()

Chooses a value by a condition, inside one line.

```css
.avatar {
    width: if(media(width >= 600px): 64px; else: 32px);
    height: if(media(width >= 600px): 64px; else: 32px);
}
```

In a window `600px` wide or more, the avatar is `64px`. In a narrower one, it's `32px`. Read it as *if this: that value;
otherwise: this one*.

**Values**

Write a condition, `:`, and the value for it. Separate the choices with `;`, and put `else` last.

| Condition | True when | Try |
|---|---|---|
| `media()` | the [@media](media-and-container-queries.md#media) condition inside it is true | `width: if(media(width >= 600px): 64px; else: 32px);` |
| `style()` with a variable and a value | the element's CSS variable has that value | `padding: if(style(--compact: yes): 4px; else: 12px);` |
| `style()` with just a variable | the element has that variable at all | `color: if(style(--team): var(--team); else: white);` |
| `supports()` | the [@supports](supports.md) condition inside it is true | `display: if(supports(display: grid-lanes): grid-lanes; else: grid);` |
| `else` | none of the others was | `width: if(media(width >= 600px): 64px; else: 32px);` |

**How it combines:**

- **The first condition that's true wins.** One that can't be read is false.
- **Conditions join with `and`, `or` and `not`.**
- **It chooses one value. For several properties at once,** a [@media](media-and-container-queries.md#media) block or a
  class reads better.

**Used in:** no guides at the moment
