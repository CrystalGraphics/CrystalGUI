---
title: "@media and @container: change the look with the size of the window or a panel"
description: Every condition @media and @container can ask, and how to name one with @custom-media.
sidebar_position: 2
kind: reference
---

# @media and @container: change the look with the size of the window or a panel

<!-- remake: python tools/studio/studio.py take css/reference/at-rules/media-and-container-queries -->

A shop with two cards side by side looks fine in a wide window. Drag the window narrow and the cards are squashed. You'd
like to say *side by side, unless there isn't room*. **A query is that "unless".** It's a condition with rules inside,
and the rules are used only while the condition is true.

There are two, and they differ in what they measure:

- **[@media](#media) measures your app's window.** It's for decisions about the whole app.
- **[@container](#container-rule) measures a panel around the element.** It's for a part that has to look right wherever
  you put it, such as an inventory that's sometimes in a narrow sidebar.

---

## @media

Uses the rules inside it only while its condition is true, most often something about the size of your app's window.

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

The same shop in a window 700 pixels wide, then in one 380 pixels wide:

<p><img src="../../../../images/css/reference/at-rules/media-and-container-queries/media.webp" alt="A shop of two cards, Sword and Shield, twice. In a window 700 pixels wide they're side by side. In a window 380 pixels wide, one above the other" width="880"></p>

**The size is your app's window,** in the same pixels your CSS uses, so a player's UI scale is already counted. When the
window is resized, the rules switch by themselves.

**Conditions about the window**

| Condition | True when the window is | Try |
|---|---|---|
| `min-width` | at least that wide | `@media (min-width: 600px)` |
| `max-width` | no wider than that | `@media (max-width: 400px)` |
| `width` | exactly that wide | `@media (width: 400px)` |
| `min-height` | at least that tall | `@media (min-height: 500px)` |
| `max-height` | no taller than that | `@media (max-height: 300px)` |
| `height` | exactly that tall | `@media (height: 300px)` |
| `orientation` with `landscape` | wider than it is tall | `@media (orientation: landscape)` |
| `orientation` with `portrait` | as tall as it is wide, or taller | `@media (orientation: portrait)` |
| `aspect-ratio` | exactly that shape: its width divided by its height | `@media (aspect-ratio: 16/9)` |
| `min-aspect-ratio` | that shape or wider. A window `800px` by `600px` is `4/3` | `@media (min-aspect-ratio: 4/3)` |
| `max-aspect-ratio` | that shape or narrower | `@media (max-aspect-ratio: 1/1)` |
| `inline-size` | the same as `width` | `@media (inline-size >= 600px)` |
| `block-size` | the same as `height` | `@media (block-size >= 400px)` |
| `device-width`, `device-height`, `device-aspect-ratio` | the same as `width`, `height` and `aspect-ratio`. On a website these measure the whole monitor | `@media (device-width: 800px)` |

Here the shop stacks its cards whenever the window is taller than it's wide:

```css
@media (orientation: portrait) {
    .shop {
        flex-direction: column;
    }
}
```

<p><img src="../../../../images/css/reference/at-rules/media-and-container-queries/orientation.webp" alt="The shop twice. In a window 700 pixels wide and 420 tall, the cards are side by side. In one 380 wide and 600 tall, they're one above the other" width="880"></p>

**Conditions about the player's settings**

| Condition | True when | Try |
|---|---|---|
| `prefers-color-scheme` with `dark` | the player's theme is a dark one | `@media (prefers-color-scheme: dark)` |
| `prefers-color-scheme` with `light` | the player's theme is a light one | `@media (prefers-color-scheme: light)` |
| `resolution` | each CSS pixel is exactly that many of the screen's pixels. `2x` is two, and `192dpi` says the same | `@media (resolution: 2x)` |
| `min-resolution` | it's at least that many | `@media (min-resolution: 2x)` |
| `max-resolution` | it's no more than that many | `@media (max-resolution: 1x)` |

**Conditions with one answer in a game**

A website asks these because it might be on a phone, a printer or a television. Minecraft is always the same, so each has
one answer and never changes. They're here so that CSS from the web takes the right branch.

| Feature | The answer | So this is true |
|---|---|---|
| `hover` | there's a pointer that can hover | `@media (hover: hover)` |
| `any-hover` | the same | `@media (any-hover: hover)` |
| `pointer` | the pointer is precise, like a mouse | `@media (pointer: fine)` |
| `any-pointer` | the same | `@media (any-pointer: fine)` |
| `update` | the screen redraws quickly | `@media (update: fast)` |
| `overflow-block` | contents too tall can be scrolled | `@media (overflow-block: scroll)` |
| `overflow-inline` | contents too wide can be scrolled | `@media (overflow-inline: scroll)` |
| `scripting` | code can run | `@media (scripting: enabled)` |
| `color-gamut` | ordinary screen colours | `@media (color-gamut: srgb)` |
| `dynamic-range` | not HDR | `@media (dynamic-range: standard)` |
| `video-dynamic-range` | not HDR | `@media (video-dynamic-range: standard)` |
| `scan` | the picture is drawn whole | `@media (scan: progressive)` |
| `display-mode` | it's an app of its own, not a browser tab | `@media (display-mode: standalone)` |
| `display-state` | it isn't minimised or maximised | `@media (display-state: normal)` |
| `navigation-controls` | there's no browser Back button | `@media (navigation-controls: none)` |
| `device-posture` | the screen isn't folded | `@media (device-posture: continuous)` |
| `prefers-reduced-motion` | nobody has asked for less motion | `@media (prefers-reduced-motion: no-preference)` |
| `prefers-reduced-transparency` | nobody has asked for less transparency | `@media (prefers-reduced-transparency: no-preference)` |
| `prefers-reduced-data` | nobody has asked to save data | `@media (prefers-reduced-data: no-preference)` |
| `prefers-contrast` | nobody has asked for more or less contrast | `@media (prefers-contrast: no-preference)` |
| `prefers-bold-text` | nobody has asked for bold text | `@media (prefers-bold-text: no-preference)` |
| `forced-colors` | no system colours are forced | `@media (forced-colors: none)` |
| `inverted-colors` | colours aren't inverted | `@media (inverted-colors: none)` |
| `color` | 8 bits for each colour | `@media (color: 8)` |
| `color-index` | there's no limited palette | `@media (color-index: 0)` |
| `monochrome` | the screen is in colour | `@media (monochrome: 0)` |
| `grid` | the screen isn't a grid of text characters | `@media (grid: 0)` |
| `horizontal-viewport-segments` | the window isn't split across screens side by side | `@media (horizontal-viewport-segments: 1)` |
| `vertical-viewport-segments` | it isn't split across screens one above the other | `@media (vertical-viewport-segments: 1)` |

**How it combines:**

- **A size can be written as a comparison,** with `<`, `<=`, `>`, `>=` or `=`: `(width >= 600px)`, or both ends at once,
  `(400px <= width < 800px)`.
- **Join conditions with `and` or `or`,** such as `(min-width: 300px) and (max-width: 600px)`. To mix the two, add
  brackets. A comma also means *or*, and `not` in front reverses the whole thing.
- **`screen` and `all` are true, and `print` is false,** for CSS that starts `@media screen and (...)`.
- **A condition CrystalGUI doesn't know is never true,** not even with `not` in front.
- **It goes at the top of a stylesheet, or inside a rule.** See [Nesting](nesting.md).
- **`prefers-color-scheme` asks about the player's theme,** not one your app sets on an element. For that, use
  [light-dark()](../../core/10-make-and-use-themes-with-global-variables.md).

**Used in:** [Lesson 14: Change the look with the size of the window or a panel, with @media and @container](../../core/14-change-the-look-by-size-with-media-and-container.md)

---

<a id="container-rule"></a>

## @container

Uses the rules inside it only while **a panel around the element** meets the condition, most often a size.

There are two steps. Mark the panel that will be measured, with [container-type](#container), then ask about it:

```java
UIElement inventory = new UIElement();
inventory.addClass("inventory");
UIElement items = new UIElement();
items.addClass("items");
for (String name : List.of("Sword", "Shield", "Bow")) {
    UIElement item = new UIElement();
    item.append(new UIText(name));
    items.append(item);
}
inventory.append(items);
```

```css
.inventory {
    container-type: inline-size;
}

@container (min-width: 300px) {
    .items {
        flex-direction: row;
    }
}
```

The same rules in two panels. The `200px` one keeps its items in a column, and the `420px` one puts them in a row:

<p><img src="../../../../images/css/reference/at-rules/media-and-container-queries/container.webp" alt="Two panels, each with the items Sword, Shield and Bow. In the narrow panel they're stacked in a column. In the wide panel they're side by side in a row" width="724"></p>

**What it can ask**

| Condition | True when | Try |
|---|---|---|
| any size condition from [@media](#media) | the nearest marked panel above the element is that size | `@container (min-width: 300px)` |
| a name, then a condition | the nearest panel above with that [name](#container) is that size | `@container sidebar (max-width: 200px)` |
| `scroll-state(scrollable: bottom)` | the nearest panel above with `container-type: scroll-state` can be scrolled further down. Also `top`, `left` and `right` | `@container scroll-state(scrollable: bottom)` |
| `scroll-state(scrolled: bottom)` | that panel was last scrolled down. Also `top`, `left` and `right` | `@container scroll-state(scrolled: bottom)` |
| `scroll-state(stuck: top)` | that panel is a [sticky](../layout/positioning/position.md#position) one, and is stuck against the top right now. Also `bottom`, `left` and `right` | `@container scroll-state(stuck: top)` |
| `scroll-state(snapped: y)` | the list around that panel has [snapped](../layout/scrolling/scroll-snapping.md#scroll-snap-type-and-scroll-snap-align) to it, going up and down. Also `x` and `both` | `@container scroll-state(snapped: y)` |

The `scroll-state()` ones are for things like a *more below* arrow that goes away at the end of a list. Here `.quests`
is a `ScrollerView`, a list players can scroll, with a row for each quest and the arrow as its last element:

```css
.quests {
    container-type: scroll-state;
}

.more-arrow {
    position: sticky;
    bottom: 0;
    opacity: 0;
}

@container scroll-state(scrollable: bottom) {
    .more-arrow {
        opacity: 1;
    }
}
```

<p><img src="../../../../images/css/reference/at-rules/media-and-container-queries/scroll-state.webp" alt="A clip of a list of quests with a gold More below line stuck to its bottom edge. As the mouse wheel scrolls the list down, the line stays, until the list reaches its end and the line disappears. Scrolling back up brings it back" width="440"></p>

The arrow is the list's last element. `position: sticky` and `bottom: 0` keep it at the list's bottom edge while there's
more to see. It has to be inside the list, because `@container` asks about a panel above the element.

**How it combines:**

- **With no marked panel above the element, the rules aren't used.** If nothing happens, that's the first thing to check.
- **It asks about a panel above the element, never the element itself.**
- **Give the panel a width that doesn't depend on what these rules change.** A browser stops the contents changing its
  size. At the moment, CrystalGUI doesn't.
- **To use the panel's size in a value,** there are the [cqw and cqh](../values/units.md#sizes-from-a-panel) units.

**Used in:** [Lesson 14: Change the look with the size of the window or a panel, with @media and @container](../../core/14-change-the-look-by-size-with-media-and-container.md)

---

<a id="container-name"></a><a id="container-type"></a>

## container

Marks an element as a panel that `@container` can ask about. `container-type` says what can be asked, `container-name`
gives it a name, and `container` writes both, with a `/` between them.

```css
.sidebar {
    container: sidebar / inline-size;
}
```

That's the same as `container-name: sidebar` and `container-type: inline-size`.

**Values**

| Value | What it does | Try |
|---|---|---|
| `container-type: inline-size` | rules can ask how wide the element is | `container-type: inline-size` |
| `container-type: size` | rules can ask how wide and how tall it is | `container-type: size` |
| `container-type: scroll-state` | rules can ask whether it's scrolled, stuck or snapped to | `container-type: scroll-state` |
| `container-type: normal` | the element isn't a container | `container-type: normal` |
| `container-name` and a name | `@container` can pick this one out, past nearer ones | `container-name: sidebar` |
| `container-name: none` | it has no name | `container-name: none` |
| `container` and a name, `/`, a type | both at once | `container: sidebar / inline-size` |

**How it combines:** a name on its own doesn't make an element measurable. It needs a `container-type` too.

**Default:** `none` and `normal` · **Inherited:** no · **Animates:** no

**Used in:** [Lesson 14: Change the look with the size of the window or a panel, with @media and @container](../../core/14-change-the-look-by-size-with-media-and-container.md)

---

## @custom-media

Gives a condition a name, so several `@media` blocks can use it and you change the number in one place.

Say three of your files switch layout at `600px`. Written out three times, that's three lines to find on the day it
becomes `640px`:

```css
@custom-media --narrow (max-width: 600px);

@media (--narrow) {
    .shop {
        flex-direction: column;
    }
}
```

The first line names the condition. The name starts with two hyphens, and `@media` asks it by that name, in brackets.

<p><img src="../../../../images/css/reference/at-rules/media-and-container-queries/custom-media.webp" alt="The shop twice. In a window 700 pixels wide, its cards are side by side. In one 380 pixels wide, (--narrow) is true and they're one above the other" width="880"></p>

**What it can hold**

| Written after the name | What the name then means | Try |
|---|---|---|
| any [@media](#media) condition | that condition | `@custom-media --narrow (max-width: 600px);` |
| conditions that use other names | both at once | `@custom-media --cramped (--narrow) and (max-height: 400px);` |
| `true` | always | `@custom-media --compact true;` |
| `false` | never, which switches its rules off while you work on something | `@custom-media --compact false;` |

**How it combines:**

- **Every stylesheet can use the name,** so it can live in one shared file. If two declare the same name, the later one
  wins.
- **A name nothing has declared is false,** and so is one that refers to itself.

**Used in:** no guides at the moment
