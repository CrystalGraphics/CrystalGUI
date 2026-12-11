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

<p><img src="../../../../images/css/reference/values/registered-variables/inherits.webp" alt="Two gold-bordered cards, each with a smaller panel inside. In the first the panel's border is gold too, and in the second it is white" width="600"></p>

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

**How it combines:**

- **`syntax` and `inherits` are needed,** and `initial-value` too unless the syntax is `"*"`. If one is missing,
  CrystalGUI skips the whole rule and logs why.
- **At the moment, CrystalGUI doesn't check a value against the syntax.** A wrong value is only refused by the
  property that uses it.
- **At the moment, a registered variable can't be animated.** It changes at once, as any variable does.

**Used in:** no guides at the moment
