---
title: "@import: read another stylesheet into this one"
description: How to split your CSS over several files and bring them together with @import.
sidebar_position: 6
kind: reference
---

# @import: read another stylesheet into this one

<!-- remake: python tools/studio/studio.py take css/reference/at-rules/import -->

A recipe for a pie says *make the pastry on page 12*, instead of printing the pastry recipe again. **`@import` says that
about CSS: read that other file here.** Its rules are used as if you'd typed them at that spot.

It's for CSS that several files share. Say your shop and your quest board use the same buttons. The buttons go in one
file, and each of the other two starts with a line that reads it in. Change the buttons' file, and both change.

<p><img src="../../../../images/css/reference/at-rules/import/overview.webp" alt="A slate shop card with the price 40 gold and a Buy button, twice. With shop.css alone, the price is gold and the button is CrystalGUI's usual dark one. With the @import line at its top, the button is brown with a gold border and round corners, from buttons.css" width="880"></p>

CSS from the web sometimes starts with `@charset "utf-8";`, which says what encoding the file is in. CrystalGUI skips it, so you can leave it in or take it out.

---

## @import

Reads the rules of another stylesheet into this one. **It goes at the very top of the file, before any other rule.** These
are the two files in your mod:

```text
src/main/resources/assets/mymod/ui/styles/
├── buttons.css      the buttons, shared
└── shop.css         the shop, which reads buttons.css
```

```css
/* assets/mymod/ui/styles/buttons.css */
button {
    background: #8c6a2f;
    border: 2px solid #ffd257;
    border-radius: 12px;
}
```

```css
/* assets/mymod/ui/styles/shop.css */
@import "mymod:ui/styles/buttons.css";

.price {
    color: #ffd257;
}
```

`shop.css` now has both rules: the brown, round button from `buttons.css`, and its own gold price. That's the picture
above.

**Values**

| What you write | Which file it reads | Try |
|---|---|---|
| a mod's name, `:`, then a path, in quotes | that file in that mod's `assets`: here `assets/mymod/ui/styles/buttons.css` | `@import "mymod:ui/styles/buttons.css";` |
| a path with no mod's name | that file, found from the folder this stylesheet is in. A file beside it needs only its name | `@import "buttons.css";` |
| `url()` around it | the same | `@import url("mymod:ui/styles/buttons.css");` |
| an `https://` address | that stylesheet from the web. This stylesheet has no rules until it has downloaded, then all of them at once | `@import "https://example.com/buttons.css";` |
| `layer` after it | the same file, with all its rules in a [layer](layers.md) of their own | `@import "mymod:ui/styles/buttons.css" layer;` |
| `layer()` with a name | the same file, with its rules in that layer | `@import "mymod:ui/styles/buttons.css" layer(base);` |

---

## How imports combine

Each of these is about every `@import`.

---

### Your own rules come after the imported ones

The imported rules come first, as if they were typed above your own. So a rule of yours that's exactly as specific beats
one of theirs. Here `shop.css` makes its buttons square:

```css
/* assets/mymod/ui/styles/shop.css */
@import "mymod:ui/styles/buttons.css";

button {
    border-radius: 0;
}
```

<p><img src="../../../../images/css/reference/at-rules/import/order.webp" alt="The shop card twice. With only the @import line, the Buy button is brown, gold-bordered and round. With shop.css's own button rule after it, the button is still brown with a gold border, but square: the later rule won the corners and left the rest alone" width="880"></p>

Only the corners change. The background and border still come from `buttons.css`, because `shop.css` doesn't set them.

To make your rules win even against more specific ones, import the file into a layer, as
[A whole file in a layer](layers.md#a-whole-file-in-a-layer-with-import) shows.

---

### An @import in the wrong place is skipped

An `@import` is read only at the top of the file, before any other rule, with nothing after its address but
`layer` or `layer()`. In any other place, it's skipped, with a message in the game's log, and the stylesheet is read
without it. Three ways to write the same line:

```css
/* Wrong: below another rule, so it's skipped */
.price {
    color: #ffd257;
}

@import "mymod:ui/styles/buttons.css";
```

```css
@import "mymod:ui/styles/buttons.css";

.price {
    color: #ffd257;
}
```

```css
/* Wrong: a condition after the address, so it's skipped */
@import "mymod:ui/styles/buttons.css" screen;

.price {
    color: #ffd257;
}
```

<p><img src="../../../../images/css/reference/at-rules/import/skipped.webp" alt="The shop card three times. With the @import below the price rule, the button is CrystalGUI's usual one: the import was skipped. With it at the top, the button is brown, gold-bordered and round. With screen after it, the button is the usual one again" width="880"></p>

- **Below another rule:** skipped. Move it to the top.
- **With a condition**, such as the web's `screen`: skipped. Put a [@media](media-and-container-queries.md#media) around
  the rules inside the imported file instead.
- **A file that doesn't exist** is skipped the same way, and so is one that ends up importing itself.
- **An imported file can import others**, up to 16 files deep.

---

### Importing, or listing stylesheets in Java

You don't have to import a file to use it. An app can list several stylesheets in Java, as
[Lesson 1: Add a stylesheet](../../core/01-add-a-stylesheet.md) shows. List them in Java when the app needs all of them;
import when one file needs another to make sense, such as a shop that's only right with its buttons.

---

### @namespace

Web stylesheets sometimes have `@namespace` beside their imports. CrystalGUI skips it, with a message in the game's log.
The rest of the file isn't affected.

**Used in:** [Lesson 17: Bring other stylesheets and pictures into your CSS, with @import and url()](../../core/17-bring-in-other-stylesheets-and-pictures-with-import-and-url.md)
