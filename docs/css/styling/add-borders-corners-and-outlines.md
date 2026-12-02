---
title: Add borders, round corners and outlines
description: Draw lines around your elements, round their corners, and mark an element without moving anything.
sidebar_position: 6
kind: task
---

# Add borders, round corners and outlines

A **border** is a line along the inside of an element's edges, like a picture frame. You can draw it on all four sides,
or only on some of them. **Round corners** replace an element's sharp corners with curves. Small curves make the element
look softer, and big ones can turn it into a circle. An **outline** is another line around an element, but it doesn't
take up any space. It can be inside the element, or outside it with a gap.

Use borders and round corners to show players where a panel or picture begins and ends. Use an outline to mark an
element for a moment, such as the button that a player has reached with the keyboard. **A border takes up space, so
adding one can move other elements. An outline never moves anything.**

In CSS, the property called **`border`** draws a border, **`border-radius`** makes round corners, and **`outline`**
draws an outline.

---

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../CGUI_SETUP.md#one-version) if you haven't yet.
  You only need the *One version* section. [The CSS home page](../README.md) says which version of CrystalGUI these
  pages need.
- **The basics of CSS.** You'll use classes, ids, padding, hex colours and states. If any of those are new,
  [Introduction to CSS](../introduction/1-introduction-to-css.md) covers them.

---

## The whole example

This makes a *Daily reward* window. In the middle, a **card**, which is a small panel, shows the player's reward. This
example is only about how the card looks. It doesn't give players the diamonds, and its **Claim** button doesn't do
anything yet. **Do you already have an app with a page to style?** You can use that app instead. Use the CSS below as a
guide, and change its classes and id to match your own elements.

Put the styles in `src/main/resources/assets/mymod/ui/styles/daily-reward.css`:

```css
.card {
    width: 300px;
    margin: auto;
    padding: 20px;
    gap: 14px;
    align-items: center;
    border: 2px solid #c9a15a;          /* a line on all four sides */
    border-radius: 16px;                /* round corners */
    background: #2b2118;
    color: #f4e9d8;
}

.title {
    font-size: 26px;
    font-weight: bold;
}

.item {
    width: 64px;
    height: 64px;
    padding: 14px;
    border: 2px solid #c9a15a;
    border-radius: 50%;                 /* a circle */
    background: #3d2e20;
}

.tip {
    width: 100%;
    padding: 8px 12px;
    border-left: 4px solid #c9a15a;     /* a line on the left side only */
    background: #1b140e;
}

#claim {
    width: 140px;
    height: 36px;
    border-radius: 999px;               /* round ends */
}

#claim:focus-visible {
    outline: 2px solid #f4e9d8;         /* a line that doesn't take up any space */
    outline-offset: 3px;                /* the gap between the button and the line */
}
```

Put the page in `src/main/java/com/example/mymod/DailyRewardPage.java`:

```java
package com.example.mymod;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.text.UIText;

public final class DailyRewardPage extends UIElement {

    public DailyRewardPage() {
        UIText title = new UIText("Daily reward");
        title.addClass("title");

        ItemView item = new ItemView(CgItemStack.of("minecraft:diamond", 3));    // shows 3 diamonds
        item.addClass("item");

        UIText tip = new UIText("Come back tomorrow for more.");
        tip.addClass("tip");

        Button claim = new Button("Claim");
        claim.setId("claim");

        UIElement card = new UIElement();
        card.addClass("card");
        card.append(title, item, tip, claim);

        append(card);
    }
}
```

Put the app in `src/main/java/com/example/mymod/DailyRewardApp.java`:

```java
package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class DailyRewardApp {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:daily_reward")
            .title("Daily reward")
            .window(w -> w.size(420, 380))
            .sheet("mymod:daily-reward")        // assets/mymod/ui/styles/daily-reward.css
            .routes(r -> r.page("main", app -> new DailyRewardPage()))
            .start("main")
            .build();

    private DailyRewardApp() {
    }
}
```

List the app in `src/main/java/com/example/mymod/DailyRewardPlugin.java`:

```java
package com.example.mymod;

import com.crystalgui.CrystalGuiPlugin;

public final class DailyRewardPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(DailyRewardApp.APP);
    }
}
```

Add this line to `src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`, so CrystalGUI can find
`DailyRewardPlugin`. If your mod doesn't have that file yet, make it. If it does, keep the lines that are already in it:

```text
com.example.mymod.DailyRewardPlugin
```

Start the game from your project, and open a world. Press **left Alt** to show CrystalGUI's desktop. On CrystalGUI's
taskbar, press **Start**, the button with a *C* and a gem on it. That opens the launcher, which lists the apps you can
open. Then choose **Daily reward**.

**You should see:** a dark brown card in the middle of the window, with round corners and a thin gold line around it.
From top to bottom, the card has:

- *Daily reward*, in big, bold letters
- a diamond with a *3* on it, in a circle with a thin gold line around it
- the tip on two lines, with a thicker gold line down its left side only
- a **Claim** button with round left and right ends

Click an empty part of the window, then press **Tab** until a cream line appears around **Claim**. There's a small gap
between the line and the button, and nothing else moves.

**If you don't:**

- **There's no card, only text, a small diamond and a wide button:** look in the game's log for
  `StyleSheetRegistry: no stylesheet found for 'mymod:daily-reward'`. If that message is there, check the CSS file's
  folders and name, then close the window and open it again. If it isn't, check that `card.addClass("card")` and the
  `.card` rule use the same name.
- **The circle is an oval:** check that `.item` has the same `width` and `height`.
- **The line around Claim is inside the button:** that's CrystalGUI's own outline. Check the spelling of
  `#claim:focus-visible`. If the state is wrong, the log has a message that includes `Dropping the rule for '#claim`.
- **The app isn't in the launcher:** check the file in `META-INF/services`. The file's name and the line you added have
  to match the ones above exactly. Then restart the game.

---

## How it works

### The border takes up some of the card's space

`border: 2px solid #c9a15a` has three parts: how thick the line is, what kind of line it is and its colour. Here,
`solid` means one unbroken line. The [`border`](../reference/borders-corners-and-outlines.md#border) entry says what
happens if you leave a part out.

The card is `300px` wide, **including its border**. The border takes up `2px` on the left and `2px` on the right, and
the padding takes up another `20px` on each side. That leaves `256px` for the title, the item, the tip and the button.

> [!WARNING]
> **A colour isn't enough to make a border appear.** With only `border-color: gold`, the border is `0px` thick, so there's
> nothing to see. Give it a width too, or use `border`, which sets both.

At the moment, CrystalGUI can't draw dashed, dotted or double borders. You can write `border: 2px dashed gold`, but
you'll see an unbroken line. [Draw a double line](#draw-a-double-line) shows another way to make two lines.

### The tip only has a border on its left side

`border-left` only changes the left side. It's `4px` thick, so players notice the tip, but it doesn't look like another
button. There are also properties for the other three sides: `border-top`, `border-right` and `border-bottom`. The tip
has no border on those sides, because nothing gives them one.

### The corners choose the shape

`border-radius` rounds an element's background and border together. Each element in the example uses it differently:

- **The card** uses `16px`, so each corner's curve goes `16px` across, and `16px` up or down.
- **The item's frame** uses `50%`. A percentage goes across by part of the element's width, and up or down by part of
  its height. With half of each, the four curves meet, so there are no straight sides left. **The frame's width and
  height are the same, so it's a circle.** If they were different, it would be an oval.
- **The button** uses `999px`, which is much too big to fit. CrystalGUI scales all the curves down together until they
  fit. The button is wider than it is tall, so its left and right ends become round. They stay round even if you make
  the button bigger.

### The outline only appears when it's needed

The element with **focus** gets the player's key presses. When a player reaches **Claim** with **Tab**,
`#claim:focus-visible` draws an outline around it. When they move to another element, the rule stops counting and the
outline disappears. Clicking the button gives it focus too, but doesn't show the outline, because the player already
knows where they clicked.

CrystalGUI's default CSS rules, called **built-in styles**, already draw an outline when a player reaches a button with
**Tab**. They also set `outline-offset: -2px`, so their `2px` line is just inside the button's edges. Your rule replaces
both: `3px` leaves a gap between the button and its line. The line follows the button's round ends. **If you remove an
outline that shows focus, show it in another way.** Otherwise, players who use the keyboard can't tell which element
they've reached.

> [!WARNING]
> **A container with `overflow: hidden` cuts off the outlines of the elements inside it,** wherever they go past its
> edges or into its border. If part of an outline is missing, check each container that the element is inside, or use a
> negative `outline-offset` to draw the outline inside the element instead.

### Choose a border or an outline

| | Border | Outline |
|---|---|---|
| **Does it take up space?** | yes, inside the element | no |
| **Can each side be different?** | yes, in width, style and colour | only the gap can be different |
| **Can there be a gap between the line and the element?** | no | yes |
| **When to use it** | to frame a panel or a picture, or to draw a line on one side | to mark an element without moving anything, or to add a second line |

You can use both on the same element.

---

## Variations

Each variation starts from the example above, so undo each one before you try the next. All of them change
`daily-reward.css`, and one also changes `DailyRewardPage.java`. If you already have a rule with the same selector, add
the new lines to it, and replace any that set the same property. Otherwise, put the new rule at the end of the file.
When you save `daily-reward.css`, the open window changes straight away.

### Make one side different

To make a side different from the others, put its property **below** `border`. This gives the card a thick, bright gold
line along the top:

```css
.card {
    border: 2px solid #c9a15a;
    border-top: 8px solid #ffd257;
}
```

The card gets `6px` taller, because its top border now takes up `8px` instead of `2px`.

> [!WARNING]
> **Don't put `border-top` above `border`.** `border` sets all four sides, so it would replace the top line too. If one
> of your sides looks the same as the others, check the order first.

### Round only some corners

Give `border-radius` four values, starting at the top left corner and going clockwise. For the tip, round the corners on
the right, and keep the ones beside its gold line square:

```css
.tip {
    border-radius: 0 12px 12px 0;
}
```

The values are for the top left, top right, bottom right and bottom left corners. To change only one corner, use its own
property, such as `border-top-right-radius: 12px`. [One to four
values](../reference/shorthands.md#one-to-four-values) shows what happens when you use fewer than four.

### Make a different shape

You can make all of these shapes by changing only `border-radius` and, for some of them, the element's size:

| Shape | The CSS | How it works |
|---|---|---|
| a circle | `border-radius: 50%` | the element has the same `width` and `height` |
| an oval | `border-radius: 50%` | its `width` and `height` are different |
| round left and right ends | `border-radius: 999px` | the element is wider than it is tall |
| round top and bottom ends | `border-radius: 999px` | the element is taller than it is wide |
| a tab with two round corners at the top | `border-radius: 12px 12px 0 0` | the two bottom corners are `0`, so they're square |
| wide, short curves | `border-radius: 40px / 12px` | the number before the `/` is how far each curve goes across. The one after it is how far it goes up or down |

For example, this turns the item's circle into a tall shape with round ends:

```css
.item {
    height: 88px;
    border-radius: 999px;
}
```

### Make a border appear smoothly

You might want the item's gold border to appear only when players point at it. If you added a border at that moment, it
would take up space that the diamond was using, so the diamond would shrink. Instead, **draw the border all the time,
but hide it by giving it the same colour as the background.** Then change its colour:

```css
.item {
    border: 2px solid #3d2e20;
    transition: border-color 0.2s;
}

.item:hover {
    border-color: #ffd257;
}
```

`#3d2e20` is the item's background colour, so you can't see the border until you point at the item. `transition` then
makes it turn gold gradually, over 0.2 seconds, and the diamond stays the same size. It only appears while you point
inside the circle, because the space outside the round corners doesn't count as part of the item.

> [!WARNING]
> **At the moment, don't hide a border with `transparent` if the element has a background.** The background doesn't
> always show through the border, so there can be a gap around it. The
> [`border`](../reference/borders-corners-and-outlines.md#border) entry says when. If the element has no background,
> `transparent` works well.

### Mark the card when players press Claim

An outline can show that something has happened, such as the player claiming their reward. Nothing on the card moves
when it appears. In `DailyRewardPage.java`, add this line above `append(card);`:

```java
        claim.onPressed.connect(() -> card.addClass("claimed"));
```

Each time a player presses **Claim**, this gives the card the class `claimed`. If the card already has that class,
nothing changes. Now add a rule for that class in `daily-reward.css`:

```css
.card.claimed {
    outline: 2px solid #7be08a;
    outline-offset: 4px;
}
```

`.card.claimed` chooses an element that has **both** classes. Restart the game, open **Daily reward** and press
**Claim**. A green line appears around the card, with a small gap between them, and nothing moves. The line follows the
card's round corners.

### Draw a double line

An element can have a border **and** an outline. If you put the outline inside the card, you get two lines:

```css
.card {
    outline: 1px solid #c9a15a;
    outline-offset: -8px;
}
```

A negative `outline-offset` moves the outline inwards. The inside of its line is now `8px` from the card's edges. The
line is `1px` thick, so there's a `5px` gap between it and the card's `2px` border. The outline doesn't take up any
space, so nothing on the card moves.

### Cut off a coloured title at the round corners

Suppose the title fills the top of the card, with its own gold background. Its corners are square, so they stick out
past the card's round ones. To stop that, add `overflow: hidden` to the card:

```css
.card {
    padding: 0 0 20px;            /* only at the bottom */
    overflow: hidden;             /* cuts off the title's corners */
}

.title {
    width: 100%;
    padding: 12px 20px;
    text-align: center;
    background: #c9a15a;
    color: #2b1d0c;
}

.tip {
    width: 256px;
}
```

The card has no padding at the top or sides now, so the title reaches the border on those three sides. The tip has its
own width, so it doesn't touch the border. `overflow: hidden` cuts off everything inside the card that goes past the
border's inner edges, **including its curves**. Remove that line, and the title's square corners cover the card's round
ones.

**It doesn't cut off the card's own outline,** so you can still draw one around the card. It can cut off the outline
around **Claim**, but the button is far enough from the card's edges for you to see the whole line.

### Use a picture as the outline

An outline can be a picture instead of a line. This uses Ore's white frame. Ore is the Minecraft look that comes with
CrystalGUI, and you don't need its stylesheet to use this picture:

```css
#claim:focus-visible {
    outline: asset("crystalgui:ore", "focus-ring");
    outline-offset: 3px;
}
```

When you reach **Claim** with **Tab**, there's a thin white frame around it. **A picture doesn't follow round corners,**
so this frame has square corners, even though the button's ends are round. It covers the whole button too, but its
middle is see-through, so you can still read *Claim*.

You can also use a frame of your own. Draw one with a see-through middle, then save it in your mod, such as
`src/main/resources/assets/mymod/textures/gui/frame.png`. Use `sprite(...)`, which keeps the frame's corners the same
shape when the frame stretches. This example is for a picture that's `16` pixels wide and tall, with a frame `4` pixels
thick:

```css
#claim:focus-visible {
    outline: sprite("mymod:textures/gui/frame.png", "0 0 16 16", "4 4 4 4");
}
```

The [`outline`](../reference/borders-corners-and-outlines.md#outline) entry explains each part.

---

## Related guides

- [Borders, corners and outlines](../reference/borders-corners-and-outlines.md) lists every value for borders, corners
  and outlines.
- [Add backgrounds and gradients](backgrounds-and-gradients.md) shows how to fill an element inside its border.
- [Use images and Minecraft's sprites](images-and-sprites.md) has more about using pictures of your own.
- [`drop-shadow()`](../reference/filters-and-effects.md#the-drop-shadow-function) adds a shadow in the same shape as an
  element, including its round corners.
- [Use transitions to make style changes smooth](smooth-style-changes-with-transitions.md) shows how to make other
  changes gradual.
- [Use states to style elements when they're hovered, pressed or
  disabled](../core/06-style-hovered-pressed-and-disabled-states.md) explains `:hover`, `:focus-visible` and all the
  other states.
- [Use padding, margins and gaps to add space](../layout/add-space-with-padding-margins-and-gaps.md) shows how to add
  space on both sides of a border.
