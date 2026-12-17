---
title: Spacing
description: Every value for the room inside an element and around it, and how to centre an element with auto margins.
sidebar_position: 2
kind: reference
---

# Spacing

<!-- remake: python tools/studio/studio.py take css/reference/layout/basics/spacing -->

Look at your inventory: each item has a little room around it inside its slot, and the slots are set apart from the
text above them. **Spacing is that empty room.** In CSS there's room inside an element and room outside it:

- **[padding](#padding)** is the room **inside** an element, between its edge and its contents.
- **[margin](#margin)** is the room **outside** it, which keeps other elements away.

<p><img src="../../../../../images/css/reference/layout/basics/size/box-model.webp" alt="Four rectangles inside each other. The contents are in the middle, with padding around them, then a border, then a margin outside the border" width="640"></p>

You make the elements in Java, and space them in CSS:

```java
UIElement list = new UIElement();
list.addClass("quests");
for (String name : new String[]{"Feed", "Walk", "Brush"}) {
    UIElement quest = new UIElement();
    quest.addClass("quest");
    quest.append(new UIText(name));
    list.append(quest);
}
```

```css
.quest {
    padding: 12px;
}
```

Here are those three quests with no room, then with `padding`, then with `margin`, then with a third way to space them,
[gap](flexbox.md#gap):

<p><img src="../../../../../images/css/reference/layout/basics/spacing/which.webp" alt="Three quests four ways. With nothing they touch. With padding 12px each has green room inside its own edges. With margin 12px there's empty room around each, 24 between two. With gap 12px there's 12 between them and none at the ends" width="720"></p>

**Which to use:** `padding` gives an element's contents room inside it, and its background covers that room. `margin`
pushes one element away from its neighbours. `gap`, set on the container, leaves the same room between all of them, and
none at the ends.

| Property | What it does |
|---|---|
| [padding](#padding) | room inside the element, on all four sides |
| [margin](#margin) | room outside the element, on all four sides |
| [padding-inline](#padding-inline), [margin-inline](#margin-inline) | left and right together |
| [padding-block](#padding-block), [margin-block](#margin-block) | top and bottom together |

Each side also has a logical name, such as `margin-block-start` for `margin-top`. They're all in
[Logical properties](../../logical-properties.md#margin-and-padding).

**To leave the same room between every element in a container,** use [gap](flexbox.md#gap) instead of margins.

For `px`, `%` and `em`, see [Units](../../values/units.md).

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

<img src="../../../../../images/css/reference/layout/basics/spacing/padding-values.webp" alt="Eight elements with a blue middle and green padding. 0 has none. 12px and 36px have the same room on every side. 8px 40px has more at the sides. 4px 16px 40px 48px has a different amount on each. padding-left and padding-top pad one side. 1em pads by the size of the text" width="720">

**Values**

Write one to four values, with spaces between them. Each number on the green below is the one that sets that side:

<img src="../../../../../images/css/reference/layout/basics/spacing/sides.webp" alt="Four elements with the number of each side written on it. 30px puts 30 on all sides. 30px 60px puts 30 above and below and 60 at the sides. 20px 60px 44px puts 20 above, 60 at the sides and 44 below. 20px 70px 44px 40px puts 20 above, 70 right, 44 below and 40 left" width="680">

To remember it: start at the **top** and go round like a clock. One number goes on every side. With two or three, a
side you haven't written takes the number of the side opposite. This is standard CSS, and [margin](#margin) and [gap](flexbox.md#gap) count the same way: up and down first.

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
| A number of `em` | that many times the element's [font-size](../../text/fonts.md#font-size). At `20px`, `1em` is `20px` | `padding: 1em` |
| A percentage | that part of the **container's width**, on every side, top and bottom too | `padding: 10%` |

A tenth of a `200px` container is `20px`, and of a `400px` one `40px`:

<img src="../../../../../images/css/reference/layout/basics/spacing/padding-percent.webp" alt="padding: 10% in a 200 pixel container makes 20 pixels on every side, and in a 400 pixel container 40" width="720">

**One side at a time:** `padding-top`, `padding-right`, `padding-bottom` and `padding-left` each take one value.

**How it combines:**

- **The padding is inside the [width](size.md#width),** so more padding leaves less room for the contents, and doesn't
  make the element wider. [box-sizing](size.md#box-sizing) can change that.
- A background reaches under the padding.
- Padding can't be negative or `auto`. CrystalGUI skips it.

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** [Make room around elements](../../../introduction/05-make-room-around-elements.md)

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

<img src="../../../../../images/css/reference/layout/basics/spacing/margin-values.webp" alt="Four columns of three elements. With no margin they touch. With margin: 24px the middle one has room on every side. With margin-left: 60px it starts further right. With margin-top: -20px it covers part of the element above" width="720">

**Values**

One to four values, which set the sides in the same order as [padding](#padding)'s.

| Value | What it does | Try |
|---|---|---|
| A length | that much room | `margin: 24px` |
| A negative length | pulls the element that way, over its neighbour | `margin-top: -20px` |
| A number of `em` | that many times the element's [font-size](../../text/fonts.md#font-size) | `margin: 1em` |
| A percentage | that part of the container's width, on every side. In a `400px` container, `5%` is `20px` | `margin: 5%` |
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

**In a container that stacks from top to bottom:**

<img src="../../../../../images/css/reference/layout/basics/spacing/auto.webp" alt="Five containers with one element each: with no margin it fills the width at the top, then it's centred, centred across at the top, at the right, and at the bottom" width="720">

**In a row**, the element also fills the height until a margin above or below is `auto`:

<img src="../../../../../images/css/reference/layout/basics/spacing/auto-row.webp" alt="The same five in rows: with no margin the element is full height at the left, then centred, full height in the middle, full height at the right, and at the bottom" width="720">

The most common use is one button at the far end of a row:

<img src="../../../../../images/css/reference/layout/basics/spacing/auto-push.webp" alt="A row of Map, Quests and Close. With no margin all three sit at the start. With margin-left: auto, Close moves to the far end" width="620">

**How it combines:**

- **Margins that meet add up** in a flex or grid container, which every container is until you say otherwise. Two
  elements with `margin: 24px` are `48px` apart. In [display](display-and-visibility.md#display): `block`, margins above
  and below merge instead, and they're `24px` apart.

  <img src="../../../../../images/css/reference/layout/basics/spacing/add-up.webp" alt="Two elements, one above the other. With no margin they touch. With a 24 pixel margin each they're 48 apart, and in display: block they're 24 apart" width="680">

- The margin is outside the [width](size.md#width), and a background doesn't reach it.
- A margin of `auto` turns off the stretching that [align-items](flexbox.md#align-items) would do on that element.

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** [Make room around elements](../../../introduction/05-make-room-around-elements.md)

---

## padding-inline

Sets the left and right padding together.

```css
.button {
    padding-inline: 48px;
}
```

<img src="../../../../../images/css/reference/layout/basics/spacing/padding-inline.webp" alt="An element with no padding, with padding-inline 48px on both sides, and with 8px on the left and 60px on the right" width="680">

**Values**

One value sets both sides. Two set the left, then the right. Each is what [padding](#padding) takes.

| Value | What it does | Try |
|---|---|---|
| one value | the same left and right | `padding-inline: 48px` |
| two values | left, then right | `padding-inline: 8px 60px` |

**How it combines:** it's a shorthand for `padding-left` and `padding-right`, so a later one of those replaces its side.

**Default:** `0` · **Inherited:** no · **Animates:** yes

---

## padding-block

Sets the top and bottom padding together.

```css
.button {
    padding-block: 32px;
}
```

<img src="../../../../../images/css/reference/layout/basics/spacing/padding-block.webp" alt="An element with no padding, with 32px above and below, and with 4px above and 44px below" width="680">

**Values**

| Value | What it does | Try |
|---|---|---|
| one value | the same above and below | `padding-block: 32px` |
| two values | top, then bottom | `padding-block: 4px 32px` |

**How it combines:** it's a shorthand for `padding-top` and `padding-bottom`.

**Default:** `0` · **Inherited:** no · **Animates:** yes

---

## margin-inline

Sets the left and right margins together.

```css
.panel {
    margin-inline: auto;
}
```

The panel is centred across its container. With lengths, it leaves that much room at the sides:

<img src="../../../../../images/css/reference/layout/basics/spacing/margin-inline.webp" alt="An element with no margin, with 40px on both sides, and with 8px on the left and 70px on the right" width="680">

**Values**

| Value | What it does | Try |
|---|---|---|
| one value | the same left and right | `margin-inline: 40px` |
| two values | left, then right | `margin-inline: 8px auto` |

**How it combines:** it's a shorthand for `margin-left` and `margin-right`.

**Default:** `0` · **Inherited:** no · **Animates:** yes

---

## margin-block

Sets the top and bottom margins together.

```css
.title {
    margin-block: 28px;
}
```

<img src="../../../../../images/css/reference/layout/basics/spacing/margin-block.webp" alt="An element with no margin, with 28px above and below, and with 8px above and 44px below" width="680">

**Values**

| Value | What it does | Try |
|---|---|---|
| one value | the same above and below | `margin-block: 28px` |
| two values | top, then bottom | `margin-block: 28px 8px` |

**How it combines:** it's a shorthand for `margin-top` and `margin-bottom`.

**Default:** `0` · **Inherited:** no · **Animates:** yes

