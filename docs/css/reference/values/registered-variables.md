---
title: "@property: give a CSS variable a type, a default, and a way to animate"
description: What @property does for a CSS variable, what each of its three lines means, and how to make a variable change gradually.
sidebar_position: 15
kind: reference
---

# @property: give a CSS variable a type, a default, and a way to animate

<!-- remake: python tools/studio/studio.py take css/reference/values/registered-variables -->

A [CSS variable](../../core/13-variables.md) is a name for a value, such as `--edge`. On its
own, it has no value until a rule sets one, and everything inside that element gets the same value. `@property` is a
rule about the variable itself: it gives it a value to start with, says whether elements inside get what their
container was given, and says what kind of value it holds. Once CrystalGUI knows the kind, it can
[change the variable gradually](#make-a-variable-change-gradually).

Here a card and the panel inside it both draw their borders with a variable. Only the card sets it to gold. With
`inherits: true` the panel gets the gold too. With `inherits: false` it keeps the starting value, white:

<p><img src="../../../../images/css/reference/values/registered-variables/inherits.webp" alt="Two gold-bordered cards, each with a smaller panel inside. In the first the panel's border is gold too, and in the second it is white" width="700"></p>

```css
@property --frame {
    syntax: "<color>";
    inherits: false;
    initial-value: white;
}

.card {
    --frame: #d9a93f;
    border-color: var(--frame);
}

.inner {
    border-color: var(--frame);
}
```

---

## @property

Write `@property`, then the variable's name with its two hyphens, then these lines.

| Line | What it says | Try |
|---|---|---|
| `syntax` | what kind of value it holds, in quotes, such as `"<color>"` or `"<length>"`. `"*"` means anything | `syntax: "<length>";` |
| `inherits` | `true` if elements inside get the value their container has, `false` if each starts again | `inherits: false;` |
| `initial-value` | the value it has until a rule sets one. It can't use `var()` | `initial-value: 4px;` |

---

### A value before any rule sets one

`initial-value` is what the variable is wherever no rule sets it. Here the card's border uses `--trim`, and no rule
sets `--trim` at all:

```css
@property --trim {
    syntax: "<color>";
    inherits: false;
    initial-value: #d9a93f;
}

.card {
    border-color: var(--trim);
}
```

<p><img src="../../../../images/css/reference/values/registered-variables/initial-value.webp" alt="Three slate cards with a thick border. Without @property, --trim has no value, so the border isn't gold. With the @property rule, the border is gold, from initial-value. With the same rule but inherits left out, the whole rule is skipped, and the border isn't gold" width="880"></p>

Without `@property`, a variable nobody sets has no value, so the line that uses it does nothing. The third card's rule
leaves out `inherits`, so CrystalGUI skips all of it, `initial-value` too.

---

### Make a variable change gradually

An ordinary variable is only text, so CrystalGUI can't work out what's halfway between two of its values. A type in `syntax` tells
it. Then [transition](../motion/transitions.md#transition) and [@keyframes](../motion/animations.md#keyframes) can move the variable by its name, and everything that uses it follows.

Here `--fill` says how full a bar is. The gradient uses it for both of its colours, so the edge between them slides when the
bar gets the class `full`:

```css
@property --fill {
    syntax: "<percentage>";
    inherits: false;
    initial-value: 20%;
}

.bar {
    background-image: linear-gradient(to right, #d9a93f var(--fill), #2b303a var(--fill));
    transition: --fill 1s ease-out;
}

.bar.full {
    --fill: 90%;
}
```

<p><img src="../../../../images/css/reference/values/registered-variables/gradually.webp" alt="A clip of two bars, a fifth full. The pointer moves onto them, and the first fills smoothly while the second jumps to nearly full. When the pointer leaves, the first empties smoothly and the second jumps back" width="640"></p>

Both bars have the same `transition`. The second one's variable has no `@property`, so it jumps.

| `syntax` | Halfway between two values |
|---|---|
| `"<number>"` | `0` and `5` give `2.5` |
| `"<integer>"` | always a whole number: `0` and `5` give `3` |
| `"<length>"` | `10px` and `30px` give `20px` |
| `"<percentage>"` | `20%` and `90%` give `55%` |
| `"<length-percentage>"` | either of those. `10px` and `50%` give `calc(5px + 25%)` |
| `"<angle>"` | `0deg` and `1turn` give `180deg` |
| `"<time>"` | `1s` and `2s` give `1.5s` |
| `"<color>"` | `black` and `white` give `#808080`, a middle grey |
| `"<transform-function>"` | `rotate(0deg)` and `rotate(90deg)` give `rotate(45deg)` |
| a list, with `+` after the type for spaces or `#` for commas, such as `"<length>+"` | each value moves by itself: `0px 10px` and `10px 20px` give `5px 15px`. Both lists need as many values |

- **Any other type, or `"*"`, has nothing in between.** In `@keyframes` it changes halfway through. In a `transition` it
  changes at once.
- **Choose `inherits: false` if you can.** While a variable moves, everything that uses it is worked out again on every
  frame. If it inherits, that includes everything inside the element.

---

### How it combines

- **`syntax` and `inherits` are needed,** and `initial-value` too unless the syntax is `"*"`. If one is missing,
  CrystalGUI skips the whole rule and logs why.
- **A value of the wrong kind is refused,** such as `--trim: 4px` when the syntax is `"<color>"`. The variable is what it
  would be if that rule hadn't set it: the container's value with `inherits: true`, and `initial-value` otherwise. The log says which
  value was wrong.

**Used in:** [Lesson 13, Variables: reuse colours and sizes](../../core/13-variables.md)
