---
title: "@supports: use some rules only if CrystalGUI understands them"
description: How to ask whether a property, a value or a selector works, and give a stylesheet something else to use if not.
sidebar_position: 3
kind: reference
---

# @supports: use some rules only if CrystalGUI understands them

<!-- remake: python tools/studio/studio.py take css/reference/at-rules/supports -->

A recipe says *if you have a stand mixer, use it*. **`@supports` says that about CSS: if this line works here, use these
rules.** You write the line you're unsure of as the question, and CrystalGUI answers by trying to read it.

It's for two kinds of stylesheet: one you share with a website, where the two don't have the same CSS, and one that has
to work with an older CrystalGUI that hasn't got a feature yet. If your mod ships with the CrystalGUI it uses, you won't
need it.

This gives a badge a flat gold background everywhere, then cuts it into a triangle only where `clip-path` works:

```css
.badge {
    background: #d9a93f;
}

@supports (clip-path: polygon(0 0, 100% 0, 50% 100%)) {
    .badge {
        clip-path: polygon(0 0, 100% 0, 50% 100%);
    }
}
```

<p><img src="../../../../images/css/reference/at-rules/supports/overview.webp" alt="A gold badge on a slate card, twice. With only the first rule, it's a square. With the @supports block too, it's a triangle pointing down, because CrystalGUI can read clip-path" width="880"></p>

Where `clip-path` didn't work, the badge would stay a square, and nothing else would go wrong.

---

## @supports

Uses the rules inside it only if its condition is true. The condition is answered once, when the stylesheet is read.

**Values**

| Condition | True when | Try |
|---|---|---|
| `(property: value)` | CrystalGUI has the property and can read that value for it | `@supports (object-fit: cover)` |
| `selector(...)` | CrystalGUI can read that selector | `@supports selector(:has(a))` |
| `not (...)` | the condition in the brackets is false | `@supports not (display: contents)` |
| `(...) and (...)` | both are true | `@supports (display: grid) and (gap: 4px)` |
| `(...) or (...)` | either is true. To mix `and` with `or`, add brackets | `@supports (display: grid-lanes) or (display: grid)` |

Each card has the badge's two rules, with its own condition in place of `(clip-path: ...)`. **A triangle means the
condition was true; a square means it was false:**

<p><img src="../../../../images/css/reference/at-rules/supports/conditions.webp" alt="Nine gold badges, each labelled with a condition, true and false in turn. Triangles for (clip-path: polygon(...)), not (display: contents), selector(:has(a)), (display: grid) and (gap: 4px), and (speak: none). Squares for (display: contents), (display: grid) and (display: contents), font-tech(color-COLRv1), and (glow-size: 4px)" width="880"></p>

- `(display: contents)` is false because CrystalGUI refuses that value, so `not (display: contents)` is true.
- `(display: grid) and (display: contents)` is false, because only one half is.
- `(glow-size: 4px)` is false: there's no such property.
- `(speak: none)` is true, though `speak` does nothing here. The next section says why.

---

## How @supports answers

Each of these is about every `@supports`.

---

### Can read it isn't the same as draws it

A [property that's accepted and does nothing](../web-compatibility.md#properties-that-are-accepted-and-do-nothing),
such as `speak`, still answers true, as it does in Chrome: CrystalGUI can read it. So `@supports` tells you a line
won't be thrown away, not that it changes what players see. The `(speak: none)` card above is a triangle.

---

### A condition it can't read is false

A condition with a mistake in it, or one CrystalGUI doesn't know, is false, so its rules are left out. So is
`font-tech()`, which asks about kinds of font file: the `font-tech(color-COLRv1)` card above is a square. (Its relative,
`tech()`, can follow a `url()` in an [@font-face](../text/fonts.md#font-face) rule.)

---

### It doesn't change while the game runs

The answer is worked out once, when the stylesheet is read. Nothing a player does changes it. For something that
changes, such as the window's size, use [@media](media-and-container-queries.md#media).

---

### Inside a rule, and inside one value

`@supports` works inside a rule too, as [Nesting](nesting.md#media-container-and-supports-inside-a-rule) shows. To ask
inside one value instead of around whole rules, there's [if()](functions-and-mixins.md#if) with `supports()`.

**Used in:** [Lesson 21: Use a feature only where it works, with @supports](../../core/21-use-a-feature-only-where-it-works-with-supports.md)
