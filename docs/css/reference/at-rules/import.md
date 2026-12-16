---
title: "@import: read another stylesheet into this one"
description: How to split your CSS over several files and bring them together with @import.
sidebar_position: 6
kind: reference
---

# @import: read another stylesheet into this one

A recipe for a pie says *make the pastry on page 12*, instead of printing the pastry recipe again. **`@import` says that
about CSS: read that other file here.** Its rules are used as if you'd typed them at that spot.

It's for CSS that several files share. Say your shop and your quest board use the same buttons. The buttons go in one
file, and each of the other two starts with a line that reads it in.

---

## @import

Reads the rules of another stylesheet into this one. **It goes at the very top of the file, before any other rule.**

With these two files in your mod:

```css
/* assets/mymod/ui/styles/buttons.css */
button {
    border-radius: 8px;
}
```

```css
/* assets/mymod/ui/styles/shop.css */
@import "mymod:ui/styles/buttons.css";

.price {
    color: gold;
}
```

`shop.css` now has both rules: round buttons and gold prices. Change `buttons.css` and every file that imports it
changes.

**Values**

| What you write | Which file it reads | Try |
|---|---|---|
| a mod's name, `:`, then a path, in quotes | that file in that mod's `assets`: here `assets/mymod/ui/styles/buttons.css` | `@import "mymod:ui/styles/buttons.css";` |
| `url()` around it | the same | `@import url("mymod:ui/styles/buttons.css");` |
| an `https://` address | that stylesheet from the web. Its rules appear once it has downloaded | `@import "https://example.com/buttons.css";` |
| `layer` after it | the same file, with all its rules in a [layer](layers.md) of their own | `@import "mymod:ui/styles/buttons.css" layer;` |
| `layer()` with a name | the same file, with its rules in that layer | `@import "mymod:ui/styles/buttons.css" layer(base);` |

**A file next to this one needs only its name,** as `@import "buttons.css";`. The path is then found from the folder this <!-- wrong -->
stylesheet is in.

**How it combines:**

- **The imported rules come first,** so a rule of your own further down beats one of theirs that's exactly as specific.
- **An imported file can import others.** A file that ends up importing itself is stopped, with a message in the game's
  log.
- **An `@import` below another rule is skipped,** with a message in the log. So is one whose file doesn't exist.
- **It takes no conditions.** The web's `@import "a.css" screen;` is skipped. Put a
  [@media](media-and-container-queries.md#media) around the rules inside the file instead.
- **You don't have to import a file to use it.** An app can list several stylesheets in Java, as
  [Lesson 1: Add a stylesheet](../../core/01-add-a-stylesheet.md) shows. List them in Java when the app needs all of them;
  import when one file needs another to make sense.
- **`@namespace`, which web stylesheets sometimes have beside their imports, is skipped** with a message. Nothing else
  in the file is affected.

**Used in:** no guides at the moment
