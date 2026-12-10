---
title: Media queries, @supports, layers and nesting
description: How to write CSS rules that depend on the window or the theme, group rules so one group beats another, and write rules inside rules.
sidebar_position: 20
kind: reference
---

# Media queries, @supports, layers and nesting

<!-- remake: python tools/studio/studio.py take css/reference/media-supports-layers-and-nesting -->

A stylesheet is mostly a list of rules, such as `.card { color: gold; }`. These four tools change **when a rule
applies**, **which of two rules wins**, and **how you write them**:

| Tool | What it does |
|---|---|
| [@media](#media) | uses some rules only when the window is a certain size, or the player's theme is light or dark |
| [@supports](#supports) | uses some rules only if CrystalGUI understands a property or selector |
| [@layer](#layer) | puts rules in groups, so a later group beats an earlier one |
| [nesting](#nesting) | lets you write a rule inside another rule, so you don't repeat the start of its selector |

---

## @media

Uses the rules inside it only while something about the screen is true, most often the size of your app's window. This
is how one layout fits both a wide window and a narrow one.

```css
.shop {
    flex-direction: row;
}

@media (max-width: 400px) {
    .shop {
        flex-direction: column;
    }
}
```

The same two items in a wide window, then in a narrow one. The rule for narrow windows stacks them:

<p><img src="../../../images/css/reference/media-supports-layers-and-nesting/media-wide.webp" alt="Two cards side by side in a wide window" width="520"></p>

<p><img src="../../../images/css/reference/media-supports-layers-and-nesting/media-narrow.webp" alt="The same two cards, one above the other, in a narrow window" width="300"></p>

**The size is your app's window,** in the same pixels your CSS uses, so a player's UI scale is already counted. When
the window is resized, the rules switch by themselves.

| Condition | True when the window is | Try |
|---|---|---|
| `min-width`, `min-height` | at least that wide or tall | `@media (min-width: 600px)` |
| `max-width`, `max-height` | no wider or taller than that | `@media (max-height: 300px)` |
| `width`, `height` | exactly that | `@media (width: 400px)` |
| `orientation` | wider than it's tall (`landscape`), or not (`portrait`) | `@media (orientation: portrait)` |

- **Join conditions with `and`,** such as `(min-width: 300px) and (max-width: 600px)`. A comma means *or*, and `not`
  in front reverses the whole thing.
- **An `@media` block goes at the top level of a stylesheet,** inside another `@media` or `@layer`, or
  [inside a rule](#nesting). At the moment, `@scope` can't hold one.
- **Other conditions are never true,** such as `(hover: hover)`. The one exception is
  `(prefers-reduced-motion: no-preference)`, which always is.

Two more conditions aren't about the window's size:

| Condition | True when | Try |
|---|---|---|
| `prefers-color-scheme` | the player's theme is `light` or `dark` | `@media (prefers-color-scheme: light)` |
| `resolution`, `min-resolution`, `max-resolution` | the player's UI scale is that, at least that, or no more | `@media (min-resolution: 2x)` |

This badge is dark navy in a dark theme, and pale yellow in a light one:

```css
.badge {
    background: #24344d;
    color: #ffffff;
}

@media (prefers-color-scheme: light) {
    .badge {
        background: #f5e6b8;
        color: #3b2a14;
    }
}
```

- **`prefers-color-scheme` asks about the player's theme,** not one your app sets on an element. For that, use
  [light-dark()](../core/10-make-and-use-themes-with-global-variables.md).
- **`2x` means each CSS pixel is two of the screen's own.** `192dpi` says the same.

---

## @supports

Uses the rules inside it only if CrystalGUI understands what you ask about. It's useful for a stylesheet shared with a
website, or one that must work with older versions of CrystalGUI.

```css
@supports (clip-path: polygon(0 0, 100% 0, 50% 100%)) {
    .badge {
        clip-path: polygon(0 0, 100% 0, 50% 100%);
    }
}
```

| Condition | True when | Try |
|---|---|---|
| `(property: value)` | CrystalGUI has the property and can read the value | `@supports (object-fit: cover)` |
| `selector(...)` | CrystalGUI can read the selector | `@supports selector(:has(a))` |
| `not (...)` | the condition is false | `@supports not (position: sticky)` |

Join conditions with `and` or `or`. To mix them, add brackets: `((a: b) or (c: d)) and (e: f)`.

---

## @layer

Puts rules into named groups, called **layers**. When two rules disagree, the one in the **later layer** wins, however
specific the other one is.

```css
@layer base, theme;

@layer base {
    #accept { background: grey; }
}

@layer theme {
    button { background: gold; }
}
```

The button is gold. Without layers, `#accept` would win, because an id is more specific than a type. The first line
gives the order, so the blocks can come in any order after it.

- **Rules outside every layer beat rules in any layer.**
- **`!important` reverses the order:** between two `!important` rules, the **earlier** layer wins.
- **The order is shared by all of your app's stylesheets.** A layer keeps the position where it was first named.
- **A layer can hold layers.** Its own rules beat the ones in the layers inside it.
- Layers only order your own stylesheets. CrystalGUI's built-in styles and themes are below them all the same.

---

## Nesting

Write a rule inside another rule, and CrystalGUI joins the two selectors for you.

```css
.card {
    background: #5c4526;

    .title {                /* .card .title */
        color: gold;
    }

    > .tip {                /* .card > .tip */
        color: grey;
    }

    &:hover {               /* .card:hover */
        background: #70542f;
    }

    .shop & {               /* .shop .card */
        width: 200px;
    }
}
```

**`&` stands for the selector outside.** Without it, the inner selector means *inside the outer one*. With
`&:hover`, there's no space, so it's the card itself while the pointer is on it.

- **Declarations and rules can be mixed,** and rules can be nested as deep as you like.
- **If the outer rule lists several selectors,** such as `.a, .b`, then `&:hover` means either of them while hovered.
- **`@media` can go inside a rule too.** Its declarations are that rule's, while the condition holds:

  ```css
  .shop {
      flex-direction: row;

      @media (max-width: 400px) {
          flex-direction: column;
      }
  }
  ```

- **At the moment, `@supports` can't go inside a rule.** Put it around the rule instead.
