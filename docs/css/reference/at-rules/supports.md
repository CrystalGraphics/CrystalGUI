---
title: "@supports: use some rules only if CrystalGUI understands them"
description: How to ask whether a property, a value or a selector works, and give a stylesheet something else to use if not.
sidebar_position: 3
kind: reference
---

# @supports: use some rules only if CrystalGUI understands them

<!-- remake: python tools/studio/studio.py take css/reference/at-rules/media-and-container-queries -->

A recipe says *if you have a stand mixer, use it*. **`@supports` says that about CSS: if this line works here, use these
rules.** You write the line you're unsure of as the question, and CrystalGUI answers by trying to read it.

It's for two kinds of stylesheet: one you share with a website, where the two don't have the same CSS, and one that has
to work with an older CrystalGUI that hasn't got a feature yet. If your mod ships with the CrystalGUI it uses, you won't
need it.

---

## @supports

Uses the rules inside it only if its condition is true.

This gives a badge a flat background everywhere, then cuts it into a triangle only where `clip-path` works:

```css
.badge {
    background: gold;
}

@supports (clip-path: polygon(0 0, 100% 0, 50% 100%)) {
    .badge {
        clip-path: polygon(0 0, 100% 0, 50% 100%);
    }
}
```

**Values**

| Condition | True when | Try |
|---|---|---|
| `(property: value)` | CrystalGUI has the property and can read that value for it | `@supports (object-fit: cover)` |
| `selector(...)` | CrystalGUI can read that selector | `@supports selector(:has(a))` |
| `not (...)` | the condition in the brackets is false | `@supports not (display: contents)` |
| `(...) and (...)` | both are true | `@supports (display: grid) and (gap: 4px)` |
| `(...) or (...)` | either is true. To mix `and` with `or`, add brackets | `@supports (display: grid-lanes) or (display: grid)` |

**How it combines:**

- **It's answered once, when the stylesheet is read.** Nothing a player does changes it. For something that changes, use
  [@media](media-and-container-queries.md#media).
- **"Can read it" isn't "draws it".** A [property that's accepted and does
  nothing](../web-compatibility.md#properties-that-are-accepted-and-do-nothing) still answers true, as it does in Chrome.
- **A condition it can't read is false,** and so is `font-tech()`, which asks about kinds of font file. (Its relative,
  `tech()`, can follow a `url()` in an [@font-face](../text/fonts.md#font-face) rule.)
- **It works inside a rule too,** as [Nesting](nesting.md) shows.
- **To ask inside one value instead of around whole rules,** there's
  [if()](functions-and-mixins.md#if) with `supports()`.

**Used in:** no guides at the moment
