---
title: Spacing
description: Every value for the room inside an element and around it, and how to centre an element with auto margins.
sidebar_position: 2
kind: reference
---

# Spacing

<!-- remake: python tools/studio/studio.py take css/reference/layout/spacing -->

Two properties keep things apart. [padding](#padding) is the room **inside** an element, between its edge and its
contents. [margin](#margin) is the room **outside** it, which keeps other elements away.
[Size](size.md) shows how they fit around the contents.

<p><img src="../../../../images/css/reference/layout/spacing/auto.webp" alt="Four containers with one element each, centred, centred across, pushed right and pushed to the bottom by auto margins. Below them, a row of buttons with Close pushed to the far end" width="720"></p>

| Property | What it does |
|---|---|
| [padding](#padding) | room inside the element, on all four sides |
| [margin](#margin) | room outside the element, on all four sides |
| [padding-inline](#padding-inline), [margin-inline](#margin-inline) | left and right together |
| [padding-block](#padding-block), [margin-block](#margin-block) | top and bottom together |

**To leave the same room between every element in a container,** use [gap](flexbox.md#gap) instead of margins.

For `px`, `%` and `em`, see [Units](../values/units.md).

---

<a id="padding-top"></a><a id="padding-right"></a><a id="padding-bottom"></a><a id="padding-left"></a>

## padding

Sets the room inside an element, between its edge and its contents.

```css
.quest {
    padding: 12px;
}
```

The quest's contents are `12px` in from each edge. The green part is the padding:

<img src="../../../../images/css/reference/layout/spacing/padding-values.webp" alt="Eight elements with a blue middle and green padding. 0 has none. 12px and 36px have the same room on every side. 8px 40px has more at the sides. 4px 16px 40px 48px has a different amount on each. padding-left and padding-top pad one side. 1em pads by the size of the text" width="720">

**Values**

Write one to four values, with spaces between them:

| How many | Which sides they set | Try |
|---|---|---|
| one | all four | `padding: 12px` |
| two | top and bottom, then left and right | `padding: 8px 40px` |
| three | top, then left and right, then bottom | `padding: 4px 16px 40px` |
| four | top, right, bottom, left, going round like a clock | `padding: 4px 16px 40px 48px` |

Each value is:

| Value | What it does | Try |
|---|---|---|
| A length | that much room | `padding: 12px` |
| A number of `em` | that many times the element's [font-size](../text/fonts.md#font-size) | `padding: 1em` |
| A percentage | that part of the **container's width**, on every side, top and bottom too | `padding: 10%` |

<img src="../../../../images/css/reference/layout/spacing/padding-percent.webp" alt="The same element with padding: 10% in a 200 pixel container and in a 400 pixel one. In the wider container its padding is twice as thick, above and below as well as at the sides" width="720">

**One side at a time:** `padding-top`, `padding-right`, `padding-bottom` and `padding-left` each take one value.

**How it combines:**

- **The padding is inside the [width](size.md#width),** so more padding leaves less room for the contents, and doesn't
  make the element wider. [box-sizing](size.md#box-sizing) can change that.
- A background reaches under the padding.
- Padding can't be negative or `auto`. CrystalGUI skips it.

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** [Make room around elements](../../introduction/05-make-room-around-elements.md)

---

<a id="margin-top"></a><a id="margin-right"></a><a id="margin-bottom"></a><a id="margin-left"></a>

## margin

Sets the room outside an element, which keeps other elements away from it.

```css
.quest {
    margin: 24px;
}
```

Here's the middle element of three with a different margin each time:

<img src="../../../../images/css/reference/layout/spacing/margin-values.webp" alt="Four columns of three elements. With no margin they touch. With margin: 24px the middle one has room on every side. With margin-left: 60px it starts further right. With margin-top: -20px it covers part of the element above" width="720">

**Values**

One to four values, which set the sides in the same order as [padding](#padding)'s.

| Value | What it does | Try |
|---|---|---|
| A length | that much room | `margin: 24px` |
| A negative length | pulls the element that way, over its neighbour | `margin-top: -20px` |
| A number of `em` | that many times the element's [font-size](../text/fonts.md#font-size) | `margin: 1em` |
| A percentage | that part of the container's width, on every side | `margin: 5%` |
| `auto` | takes a share of the room that's left over | `margin: auto` |

**One side at a time:** `margin-top`, `margin-right`, `margin-bottom` and `margin-left` each take one value.

### Centre and push with auto

An `auto` margin takes whatever room is left on that side, so it moves the element:

| Write | Where the element goes |
|---|---|
| `margin: auto` | the middle |
| `margin: 0 auto` | the middle, going across |
| `margin-left: auto` | the right |
| `margin-top: auto` | the bottom |

In a row of buttons, `margin-left: auto` on the last one pushes it to the far end, as [the first
picture](#spacing) shows.

**How it combines:**

- **Margins that meet add up** in a flex or grid container, which every container is until you say otherwise. Two
  elements with `margin: 24px` are `48px` apart. In [display](position-and-stacking.md#display): `block`, margins above
  and below merge instead.

  <img src="../../../../images/css/reference/layout/spacing/add-up.webp" alt="Two elements, one above the other, each with a 24 pixel margin. The room between them is 48 pixels" width="520">

- The margin is outside the [width](size.md#width), and a background doesn't reach it.
- A margin of `auto` turns off the stretching that [align-items](flexbox.md#align-items) would do on that element.

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** [Make room around elements](../../introduction/05-make-room-around-elements.md)

---

## padding-inline

Sets the left and right padding together.

```css
.button {
    padding-inline: 48px;
}
```

<img src="../../../../images/css/reference/layout/spacing/inline-block.webp" alt="padding-inline pads the sides, padding-block pads above and below, margin-inline leaves room at the sides, and margin-block above and below" width="720">

**Values**

One value sets both sides. Two set the left, then the right. Each is what [padding](#padding) takes.

| Value | What it does | Try |
|---|---|---|
| one value | the same left and right | `padding-inline: 48px` |
| two values | left, then right | `padding-inline: 8px 40px` |

**How it combines:** it's a shorthand for `padding-left` and `padding-right`, so a later one of those replaces its side.

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## padding-block

Sets the top and bottom padding together.

```css
.button {
    padding-block: 32px;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| one value | the same above and below | `padding-block: 32px` |
| two values | top, then bottom | `padding-block: 4px 32px` |

**How it combines:** it's a shorthand for `padding-top` and `padding-bottom`.

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## margin-inline

Sets the left and right margins together.

```css
.panel {
    margin-inline: auto;
}
```

The panel is centred across its container.

**Values**

| Value | What it does | Try |
|---|---|---|
| one value | the same left and right | `margin-inline: 40px` |
| two values | left, then right | `margin-inline: 8px auto` |

**How it combines:** it's a shorthand for `margin-left` and `margin-right`.

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## margin-block

Sets the top and bottom margins together.

```css
.title {
    margin-block: 28px;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| one value | the same above and below | `margin-block: 28px` |
| two values | top, then bottom | `margin-block: 28px 8px` |

**How it combines:** it's a shorthand for `margin-top` and `margin-bottom`.

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment
