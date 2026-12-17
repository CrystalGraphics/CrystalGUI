---
title: "@property: give a CSS variable a default, and stop it inheriting"
description: What @property does for a CSS variable, and what each of its three lines means.
sidebar_position: 15
kind: reference
---

# @property: give a CSS variable a default, and stop it inheriting

<!-- remake: python tools/studio/studio.py take css/reference/values/registered-variables -->

A [CSS variable](../../core/09-reuse-colours-and-sizes-with-variables.md) is a name for a value, such as `--edge`. On its
own, it has no value until a rule sets one, and everything inside that element gets the same value. `@property` is a
rule about the variable itself: it gives it a value to start with, and says whether elements inside get what their
container was given.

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

### How it combines

- **`syntax` and `inherits` are needed,** and `initial-value` too unless the syntax is `"*"`. If one is missing,
  CrystalGUI skips the whole rule and logs why.
- **At the moment, CrystalGUI doesn't check a value against the syntax.** A wrong value is only refused by the
  property that uses it.
- **At the moment, a registered variable can't be animated.** It changes at once, as any variable does.

**Used in:** [Lesson 19: Give a variable a default, and choose whether it's inherited, with @property](../../core/19-give-a-variable-a-default-with-property.md)
