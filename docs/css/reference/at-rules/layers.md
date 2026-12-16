---
title: "@layer: decide which group of rules wins"
description: How to put rules in named groups, so that a later group beats an earlier one however specific its selectors are.
sidebar_position: 4
kind: reference
---

# @layer: decide which group of rules wins

<!-- remake: python tools/studio/studio.py take css/reference/at-rules/layers -->



Think of clear sheets stacked on an overhead projector. Whatever is drawn on the top sheet covers what's under it, and it
doesn't matter how boldly the bottom sheet was drawn. **A cascade layer is one of those sheets, for CSS rules.** When two
rules disagree, the one in the higher layer wins, however specific the other one is.

Normally, the more specific selector wins, and that becomes a fight once a stylesheet grows: to override one rule with an
id in it, you write a rule with an id in it, and so does the next person. Layers end that. You say once which group of
rules beats which.

<p><img src="../../../../images/css/reference/at-rules/layers/overview.webp" alt="The words Wolf den twice, each with the same two rules: a long selector that says red and a short one that says gold. With no layers they are red. With the long selector in an earlier layer they are gold" width="752"></p>

---

## @layer

Puts the rules inside it into a named group, called a **layer**. The names in the first line below say the order, from
the bottom of the stack to the top:

```css
@layer base, theme;

@layer base {
    #accept { background: gray; }
}

@layer theme {
    button { background: gold; }
}
```

The button with the id `accept` is gold. Without layers it would be gray, because `#accept` is an id and `button` is only
a type. With them, `theme` is above `base`, and that settles it before the selectors are compared.

**Values**

| Written | What it does | Try |
|---|---|---|
| names, ending with `;` | sets the order of those layers, lowest first, and holds no rules itself | `@layer base, theme;` |
| a name and a block | adds the rules in the block to that layer | `@layer theme { button { color: gold; } }` |
| a block with no name | a new layer that nothing else can add to | `@layer { button { color: gold; } }` |
| two names with a dot | a layer inside a layer: `buttons` inside `theme` | `@layer theme.buttons { button { color: gold; } }` |

**How it combines:**

- **Rules outside every layer beat rules in any layer.** So you can put a whole base stylesheet in a layer and override
  any of it with an ordinary rule.
- **`!important` turns the order upside down.** Between two `!important` rules, the one in the **lower** layer wins.
- **A layer keeps the place where it was first named,** and the order is shared by all of your app's stylesheets. That's
  why it's worth listing them in the first line.
- **A layer's own rules beat the rules in the layers inside it.**
- **CrystalGUI's [built-in styles](../../core/03-change-the-built-in-styles.md) are below every layer.** A
  [theme](../../core/10-make-and-use-themes-with-global-variables.md)'s own rules are in no layer, so, like your
  ordinary rules, they beat everything in your layers.
- **A whole imported file can go in a layer,** with [@import](import.md).
- **The web's `revert-layer` value doesn't work at the moment.** A line that uses it is skipped.

**Used in:** no guides at the moment
