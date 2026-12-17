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

Here's the fight layers end. Your shop uses a stylesheet you didn't write, such as one shared by several mods, and it
styles the *Buy* button with an id:

```css
.shop #buy {
    background: #6b7280;
    color: white;
    border-radius: 0;
}
```

You want every button gold and round, so you write:

```css
button {
    background: #d9a93f;
    color: #2b2118;
    border-radius: 12px;
}
```

Your rule loses. Normally the more specific selector wins, and `.shop #buy` has an id and a class, while `button` is only
a type. To beat it, you'd write a selector with an id in it too, and so would the next person who wants to change it.
**Put the shared rules in a layer instead, and your plain `button` rule wins**, because a rule in no layer beats every
layer:

```css
@layer shared {
    .shop #buy {
        background: #6b7280;
        color: white;
        border-radius: 0;
    }
}
```

<p><img src="../../../../images/css/reference/at-rules/layers/overview.webp" alt="A slate shop card with a Buy button, twice. With both rules as they are, the button is a gray square with white letters: the shared stylesheet's id wins. With the shared rule in a layer, it's gold and round with dark letters: your button rule wins" width="880"></p>

[Lesson 4: Use the cascade to fix CSS rules that disagree](../../core/04-fix-conflicting-rules-with-the-cascade.md#9-see-a-group-beat-the-points)
shows where layers come in among everything else that decides a winner. This page is for looking things up.

---

## @layer

Puts the rules inside it into a named group, called a **layer**. A line with only names says the order of the layers,
from the bottom of the stack to the top:

```css
@layer kit, theme, event;

@layer kit {
    .shop #buy {
        background: #6b7280;
        color: white;
        border-radius: 0;
    }
}

@layer theme {
    .shop button {
        background: #d9a93f;
        color: #2b2118;
        border-radius: 12px;
    }
}

@layer event {
    button {
        background: #7c3aed;
        color: #fde68a;
        border-radius: 999px;
    }
}
```

The button is a purple pill, as the first card under [The order line](#the-order-line) shows. `event` is the top of the
stack, so its rule wins, though `button` is the least specific of
the three selectors. **The layers are compared first, and the selectors only between rules in the same layer.**

**Values**

| Written | What it does | Try |
|---|---|---|
| names, ending with `;` | sets the order of those layers, lowest first, and holds no rules itself | `@layer kit, theme, event;` |
| a name and a block | adds the rules in the block to that layer | `@layer theme { button { color: gold; } }` |
| a block with no name | a new layer that nothing else can add to | `@layer { button { color: gold; } }` |
| two names with a dot | a layer inside a layer: `buttons` inside `theme` | `@layer theme.buttons { button { color: gold; } }` |

**`@layer` goes at the top level of a stylesheet, or inside [@media](media-and-container-queries.md#media) or
[@supports](supports.md).** Inside a rule or an [@scope](scope.md), it's skipped with everything inside it.

---

### The order line

`@layer` with only names, ending with `;`, is the whole order at a glance, lowest first. Change the line, and a different
layer wins, with nothing else in the stylesheet touched. Each card has the three layers above, with its own order line:

<p><img src="../../../../images/css/reference/at-rules/layers/order.webp" alt="Three slate shop cards with a Buy button, each labelled with an order line. With kit, theme, event, the button is a purple pill. With event, theme, kit, it's a gray square. With kit, event, theme, it's gold and round" width="880"></p>

- **A layer's place is where its name is first written,** in an order line or in a block. Without an order line, the
  blocks' own order decides, so the last block written is the top.
- **The order is shared by every stylesheet in your app.** A layer named in one stylesheet keeps its place when another
  adds rules to it, so write the order line in the stylesheet that loads first.

---

### A block with a name

`@layer` and a name, then a block, adds the rules in the block to that layer. **The same name can be written again**,
anywhere, and its rules join the same layer, in the layer's first place:

```css
@layer kit, theme;

@layer theme {
    .shop button {
        background: #d9a93f;
        color: #2b2118;
    }
}

@layer kit {
    .shop #buy {
        background: #6b7280;
        color: white;
        border-radius: 999px;
    }
}
```

The `kit` block is written last, but `kit` was named first, so it's still the bottom layer. Its background loses to
`theme`'s gold. Its `border-radius` still counts, because no layer above it sets one:

<p><img src="../../../../images/css/reference/at-rules/layers/named-block.webp" alt="Two slate shop cards with a Buy button. Without the kit block, the button is gold with CrystalGUI's usual corners. With the kit block written last, it's still gold, and now a pill: the kit's corners count, its gray doesn't" width="880"></p>

---

### A block with no name

`@layer` and a block with no name makes a layer of its own, which can't be named again, so nothing else can add to it.
Its place is where it's written:

```css
@layer {
    button {
        background: #7c3aed;
        color: #fde68a;
        border-radius: 999px;
    }
}
```

<p><img src="../../../../images/css/reference/at-rules/layers/unnamed-block.webp" alt="Two slate shop cards with a Buy button. With the unnamed block written after the theme layer, the button is a purple pill. Written before it, the button is gold and round" width="880"></p>

The theme's gold rule is `@layer theme { .shop button { ... } }`, as in the order line's example. Written after it, the
unnamed layer is above it and wins, with only `button`. Written before it, it's below and loses.

---

### A layer inside a layer

A layer can hold layers of its own. Write one block inside another, or join the names with a dot: `@layer theme.buttons`
is the `buttons` layer inside `theme`. **The outer layer's own rules beat the rules in the layers inside it:**

```css
@layer theme {
    .shop button {
        background: #d9a93f;
        color: #2b2118;
        border-radius: 12px;
    }

    @layer buttons {
        .shop #buy {
            background: #7c3aed;
            color: #fde68a;
            border-radius: 999px;
        }
    }
}
```

<p><img src="../../../../images/css/reference/at-rules/layers/nested.webp" alt="Two slate shop cards with a Buy button. With only the buttons layer inside theme, the button is a purple pill. With theme's own rule beside it, the button is gold and round: theme's own rule wins over the layer inside it" width="880"></p>

So `theme.buttons` sits just below `theme`'s own rules, and above every layer that comes before `theme`.

---

## How layers combine with the rest of the cascade

Each of these is about every layer, whichever way it was written.

---

### Rules outside every layer win

A rule in no layer beats a rule in any layer, as the picture at the top of the page shows: the plain `button` rule beats
`.shop #buy` once that's in a layer. So you can put a whole stylesheet you didn't write in a layer, and change any of it
with ordinary rules.

---

### !important turns the order upside down

Between two `!important` lines in different layers, the one in the **lower** layer wins. Here `kit` is below `theme`:

```css
@layer kit, theme;

@layer kit {
    .shop #buy {
        background: #6b7280 !important;
    }
}

@layer theme {
    .shop button {
        background: #d9a93f !important;
    }
}
```

<p><img src="../../../../images/css/reference/at-rules/layers/important.webp" alt="Two slate shop cards with a Buy button. Without !important, the theme layer's gold wins. With !important on both lines, the kit layer's gray wins, though kit is the lower layer" width="880"></p>

It's the same between a layer and the rules outside every layer. An `!important` line in a layer beats an `!important` line
in no layer:

```css
@layer kit {
    .shop #buy {
        background: #6b7280 !important;
    }
}

button {
    background: #7c3aed !important;
}
```

<p><img src="../../../../images/css/reference/at-rules/layers/important-outside.webp" alt="Two slate shop cards with a Buy button, each with a gray kit rule in a layer and a purple button rule outside it. Without !important, the purple rule outside the layer wins. With !important on both, the gray one in the layer wins" width="880"></p>

So a stylesheet you've put in a layer can still insist on one thing, by marking it `!important`: an ordinary rule outside
every layer can't override it, with `!important` or without.

---

### Built-in styles are below every layer

CrystalGUI's [built-in styles](../../core/03-change-the-built-in-styles.md), its default CSS rules, are below every
layer you make. A layer's rule beats them, however few points its selector has. Here `*`, which chooses every element, beats the
built-in rule for buttons:

```css
@layer kit {
    * {
        background: #6b7280;
        border-radius: 0;
    }
}
```

<p><img src="../../../../images/css/reference/at-rules/layers/built-in.webp" alt="Two slate shop cards with a Buy button. With no CSS of yours, it's CrystalGUI's usual button. With a rule for every element in the kit layer, the button is a gray square" width="880"></p>

The card chooses `*` too, but it keeps its slate background: that comes from an ordinary rule, outside every layer.

---

### A theme's rules are above your layers

A [theme](../../core/10-make-and-use-themes-with-global-variables.md) can bring rules as well as variables. Those rules
are in no layer, so, like your own ordinary rules, they beat everything in your layers. Here the theme `mymod:shop` has
this rule, and the card is in the theme, from `card.setTheme("mymod:shop")` in Java:

```css
button {
    background: #0f766e;
    color: white;
    border-radius: 4px;
}
```

<p><img src="../../../../images/css/reference/at-rules/layers/theme.webp" alt="Two slate shop cards with a Buy button and the kit layer's gray rule. In no theme, the button is a gray square. In the theme with its own button rule, the button is teal with small round corners" width="880"></p>

---

### A whole file in a layer, with @import

[@import](import.md) reads another stylesheet into this one, and `layer(name)` after its address puts every rule in that
file into the layer. This is the usual way to layer a stylesheet you didn't write: you don't have to copy it into a block.
Here `kit.css` holds the shared `.shop #buy` rule, and your stylesheet is one of these two:

```css
@import "mymod:ui/styles/kit.css";

button {
    background: #d9a93f;
    color: #2b2118;
    border-radius: 12px;
}
```

```css
@import "mymod:ui/styles/kit.css" layer(kit);

button {
    background: #d9a93f;
    color: #2b2118;
    border-radius: 12px;
}
```

<p><img src="../../../../images/css/reference/at-rules/layers/import.webp" alt="Two slate shop cards with a Buy button. Imported as it is, kit.css makes the button a gray square. Imported into the kit layer, the button is gold and round, from your own button rule" width="880"></p>

`layer` on its own, with no name, puts the file in a layer of its own, like a block with no name.

---

### revert-layer doesn't work

The web's `revert-layer` value, which takes a property back to what the layers below would give it, doesn't work in
CrystalGUI at the moment. A line that uses it is skipped, as if it weren't there.

**Used in:** [Lesson 4: Use the cascade to fix CSS rules that disagree](../../core/04-fix-conflicting-rules-with-the-cascade.md#9-see-a-group-beat-the-points)
