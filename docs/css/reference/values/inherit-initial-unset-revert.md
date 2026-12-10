---
title: inherit, initial, unset and revert
description: The four words every CSS property accepts, which undo or copy a value instead of giving one.
sidebar_position: 5
kind: reference
---

# inherit, initial, unset and revert

<!-- remake: python tools/studio/studio.py take css/reference/values/inherit-initial-unset-revert -->

Every CSS property takes these four words as its value. Instead of giving a value of your own, they say **where the
value should come from**. They're mostly for undoing a rule you can't remove, such as one from a shared stylesheet.

The panel has `24px` of padding, and a rule gives its button `6px 40px` of padding. Each of the others adds one more
line for the button's padding. (`unset` isn't shown: for padding it does the same as `initial`.)

<p><img src="../../../../images/css/reference/values/inherit-initial-unset-revert/words.webp" alt="Four teal panels with a red Claim button each. The first button is wide. With initial it is tight around its word. With inherit it is padded as much as the panel, so it is tall. With revert it has CrystalGUI's ordinary button padding" width="724"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

```css
.scene {
    padding: 24px;
    background: #1f5c5c;
}

.scene button {
    padding: 6px 40px;
    background: tomato;
}
```

</details>

| Word | The value comes from | Try |
|---|---|---|
| `initial` | the property's own default value, as if no rule had ever set it. Padding's is `0` | `padding: initial` |
| `inherit` | the container's value, even for a property that isn't usually inherited | `padding: inherit` |
| `unset` | the container, if the property is [inherited](../../core/05-pass-styles-down-with-inheritance.md), and otherwise the default value | `color: unset` |
| `revert` | CrystalGUI's default CSS rules, called built-in styles, as if your own stylesheets hadn't set it | `padding: revert` |

- **`initial` gives CrystalGUI's default, which sometimes differs from a web browser's.** For example, elements don't
  shrink here unless you ask, so `flex-shrink: initial` is `0`.
- **At the moment, `revert-layer` doesn't work.**

---

## all

`all` sets every property at once to one of these four words.

```css
.plain-button {
    all: unset;
}
```

This takes every style off the button, including the built-in ones: no background, no border, no padding. It still
works when players click it. Add your own styles below `all` to start from a blank element.

**Values:** `initial`, `inherit`, `unset` or `revert`, and nothing else.
