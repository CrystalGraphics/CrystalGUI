---
title: Add backgrounds and gradients
description: Fill an element with a colour or a gradient, and put several gradients together to make a picture.
sidebar_position: 3
kind: task
---

# Add backgrounds and gradients

A **background** is what an element draws behind its text and the elements inside it. It can be one colour, or a
**gradient**, which blends from one colour into another, like the sky at sunset. An element can also have several
gradients in front of each other, with a colour behind them all.

Use a colour to make a panel stand out from what's behind it, or to make its text easier to read. Use gradients when one
flat colour looks too plain. Together, they can make a whole scene without any picture files.

In CSS, a property called **`background`** sets the colour and the gradients. You'll use two kinds of gradient.
**`linear-gradient(...)`** goes in a straight line, such as from the top to the bottom. **`radial-gradient(...)`**
spreads out from a point, like the light around a torch.

---

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../CGUI_SETUP.md#one-version) if you haven't yet.
  You only need the *One version* section. [The CSS home page](../README.md) says which version of CrystalGUI these
  pages need.
- **The basics of CSS.** You'll use classes and hex colours, including see-through ones. If any of those are new,
  [Introduction to CSS](../introduction/01-introduction-to-css.md) covers them.

---

## The whole example

This makes a *Good morning* window, with a blue sky, green grass and a glowing sun. One `background` draws all of it,
with no picture files. **Do you already have an app with a page that fills its window?** Use that app instead. Give its
page the class `sky`, add the CSS below to the app's stylesheet, and skip the other files.

Put the styles in `src/main/resources/assets/mymod/ui/styles/good-morning.css`:

```css
.sky {
    width: 100%;
    height: 100%;
    padding: 24px;
    gap: 6px;
    color: #ffffff;
    background:
        radial-gradient(circle 70px at 82% 45%, #fff3b0 35%, transparent),     /* the sun */
        linear-gradient(to top, #4f8a3c 25%, transparent 25%),                 /* the grass */
        linear-gradient(to bottom, #2463b5, transparent)                       /* darker blue at the top */
        #a9d8ff;                                                               /* the pale blue sky */
}

.sky .title {
    font-size: 28px;
}
```

Put the page in `src/main/java/com/example/mymod/GoodMorningPage.java`:

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class GoodMorningPage extends UIElement {

    public GoodMorningPage() {
        addClass("sky");        // the page that gets the background

        UIText title = new UIText("Good morning");
        title.addClass("title");

        append(title, new UIText("Zombies burn in the sunlight."));
    }
}
```

Put the app in `src/main/java/com/example/mymod/GoodMorningApp.java`:

```java
package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class GoodMorningApp {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:good_morning")
            .title("Good morning")
            .window(w -> w.size(420, 260))
            .sheet("mymod:good-morning")        // assets/mymod/ui/styles/good-morning.css
            .routes(r -> r.page("main", app -> new GoodMorningPage()))
            .start("main")
            .build();

    private GoodMorningApp() {
    }
}
```

List the app in `src/main/java/com/example/mymod/GoodMorningPlugin.java`:

```java
package com.example.mymod;

import com.crystalgui.CrystalGuiPlugin;

public final class GoodMorningPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(GoodMorningApp.APP);
    }
}
```

Add this line to `src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`, so CrystalGUI can find
`GoodMorningPlugin`. If your mod doesn't have that file yet, make it. If it does, keep the lines that are already in it:

```text
com.example.mymod.GoodMorningPlugin
```

Start the game from your project, and open a world. Press **left Alt** to show CrystalGUI's desktop. On CrystalGUI's
taskbar, press **Start**, the button with a *C* and a gem on it. That opens the launcher, which lists the apps you can
open. Then choose **Good morning**.

**You should see:** a window filled with a blue sky, which gets paler towards the bottom. Green grass covers the bottom
quarter, with a sharp line where it meets the sky. Near the right side, just above the middle, there's a pale yellow sun
with a soft glow around it. The white text is at the top left, in front of the sky. Make the window wider, and the sky
and the grass still fill it. The sun stays the same size, but moves to the right, so it's always 82% of the way across.

**If you don't:**

- **There's no sky, grass or sun:** look in the game's log for
  `StyleSheetRegistry: no stylesheet found for 'mymod:good-morning'`. If that message is there, check the CSS file's
  folders and name, then close the window and open it again. If it isn't, check that the page has the class `sky`. Then
  check the whole value of `background`. If one part of it is wrong, CrystalGUI skips all of it, and the log names
  `mymod:good-morning` and says which value it can't use. There has to be a comma after each of the first two gradients,
  but not after the third.
- **The grass fades into the sky:** check that both of its colours are at `25%`.
- **The sun is an oval, or it fills most of the window:** check for `circle 70px` in the first gradient.
- **The app isn't in the launcher:** check the file in `META-INF/services`. The file's name and the line you added have
  to match the ones above exactly. Then restart the game.

---

## How it works

### The first gradient is in front

Think about how you'd paint this scene. You'd start with the pale sky, then paint the darker blue over it, then the
grass, and the sun last. **CSS draws the same parts in the same order, but you write them the other way round:**

| In the CSS | Part | Where it's drawn |
|---|---|---|
| first | the sun | in front of the other three |
| second | the grass | in front of the darker blue |
| third | the darker blue | in front of the pale blue |
| last | the pale blue | behind the other three |

Put a comma between the gradients. The colour goes after the last gradient, with a space between them, not a comma. The
text isn't part of the list, so it's always in front of the whole background.

> [!WARNING]
> **A gradient hides everything behind it, except where it's see-through.** That's why the sun and the grass both have
> `transparent` in them. If you replaced the sun's `transparent` with a solid colour, it would hide the grass and the sky.

### The sky blends from top to bottom

`linear-gradient()` makes a gradient in a straight line. Here, `to bottom` makes it go from the top down to the bottom.
It's `#2463b5` at the top, and gets more and more see-through as it goes down. By the bottom, it's `transparent`, so you
only see the pale blue behind it.

The direction can also be another side, a corner, such as `to top right`, or an angle, such as `45deg`. **An angle needs
its unit.** Without `deg`, CrystalGUI thinks `45` is a colour, so you get three colours instead of two.

### The grass has a sharp edge

The grass uses `to top`, so it starts at the bottom. A percentage after a colour says how far along the gradient that
colour is. **Both colours are at `25%`, so there's no space for them to blend in.** From the bottom up to `25%` is
green. Above that, it's `transparent`, so the sky shows through. If you change the second `25%` to `40%`, the top of the
grass fades into the sky instead.

### The sun spreads out from a point

`radial-gradient()` starts at a point and spreads outwards. Here's what each part does:

- **`circle 70px`** makes a circle. Its gradient goes `70px` from the starting point in every direction.
- **`at 82% 45%`** puts that starting point 82% of the way across the window, and 45% of the way down. It's the middle
  of the sun.
- **`#fff3b0 35%`** keeps the middle pale yellow for the first 35% of those `70px`. That's the sun itself.
- **`transparent`** is at `100%`, because it's the last colour and doesn't have its own percentage. From `35%` to
  `100%`, the yellow fades away. That's the glow. Past `70px`, the gradient is completely see-through.

[background-image](../reference/images/backgrounds.md#background-image) has every direction, shape and size for
both kinds of gradient.

### A background in another rule replaces all of this one

`background` always sets all the gradients **and** the colour. If another rule for this page, such as `.sky:hover`, has
its own `background`, it replaces the whole scene. To change only the colour, use
[background-color](../reference/images/backgrounds.md#background-color).

---

## Variations

Each variation starts from the example above, so undo each one before you try the next. They all change the `.sky` rule
in `good-morning.css`. When you save that file, the open window changes straight away.

### Use one colour

If you only want to fill an element with one colour, you don't need a gradient:

```css
.sky {
    background: #2463b5;
}
```

Replace the whole `background` in your `.sky` rule with this line. For a panel that you can partly see through, add two
more characters to the end of the colour, such as `#2463b599`.

### Turn morning into sunset

A gradient can have more than two colours. Replace the whole `background` in your `.sky` rule with this one. Only its
last two lines are different:

```css
.sky {
    background:
        radial-gradient(circle 70px at 82% 45%, #fff3b0 35%, transparent),
        linear-gradient(to top, #4f8a3c 25%, transparent 25%),
        linear-gradient(to bottom, #2a1b5c, #c2518a 60%, transparent)
        #f7b267;
}
```

The sky is now dark purple at the top and pink `60%` of the way down. Below that, the pink fades into pale orange.
Colours without a percentage are spread out evenly. Without `60%`, the pink would be halfway down.

### Make text easier to read

White text can be hard to read on a bright background. Put a dark gradient in front of the scene, but make it
see-through where you want players to see the scene clearly. Add it at the **start** of the list, so it's in front:

```css
.sky {
    background:
        linear-gradient(to right, #000000aa, transparent 70%),        /* dark on the left */
        radial-gradient(circle 70px at 82% 45%, #fff3b0 35%, transparent),
        linear-gradient(to top, #4f8a3c 25%, transparent 25%),
        linear-gradient(to bottom, #2463b5, transparent)
        #a9d8ff;
}
```

The left side is darker, so the white text stands out. The dark fades away to the right, and from `70%` across, the
scene looks the same as before. The text is still in front of the whole background, so it doesn't get darker. The same
gradient also works in front of a picture. To try that, replace the rest of the list with one
[image(...)](../reference/images/image-values.md#image).

### Add a pattern

Squared paper is made of lines, and `grid()` draws lines like that. Add one to the start of the list:

```css
.sky {
    background:
        grid(16px, #ffffff22),
        radial-gradient(circle 70px at 82% 45%, #fff3b0 35%, transparent),
        linear-gradient(to top, #4f8a3c 25%, transparent 25%),
        linear-gradient(to bottom, #2463b5, transparent)
        #a9d8ff;
}
```

Faint white lines, `16px` apart, go over the whole scene. The spaces between the lines are see-through. For bigger
squares, use a bigger length. For thicker lines, add their width, such as `grid(16px, #ffffff22, 2px)`.

### Make stripes

Two colours at the same percentage make a sharp edge, as they do for the grass. With more colours, you can make stripes.
This makes three, like a flag:

```css
.sky {
    background: linear-gradient(to right, gold 33%, tomato 33%, tomato 67%, teal 67%);
}
```

Gold fills everything up to `33%`. Orange-red starts there and ends at `67%`, so it needs both percentages. Teal starts
at `67%` and fills the rest.

### Change the background smoothly

To make the sky change when players point at the page, you can add a transition. This uses one gradient for morning and
another for sunset:

```css
.sky {
    background: linear-gradient(to bottom, #2463b5, #a9d8ff);
    transition: background 1s;
}

.sky:hover {
    background: linear-gradient(to bottom, #2a1b5c, #f08a5d);
}
```

Replace the `background` in your `.sky` rule, and add the `transition` line. Put the `.sky:hover` rule at the end of the
file. When players point at the page, its colours gradually change to a sunset, over one second. They change back when
players stop pointing at it.

**Both gradients go the same way and have two colours, so each colour changes into its new one.** If the directions or
the number of colours were different, the first gradient would fade out while the second one faded in. A list of
gradients always changes like that.

### Put a see-through gradient over glass

**Frosted glass** shows a blurred view of the game behind your window. A see-through gradient in front of it can make
part of the glass darker, and leave the rest clearer:

```css
.sky {
    background: linear-gradient(to bottom, #161a23cc, #161a2333);
    backdrop-filter: blur(8px);
}
```

Replace the `background` in your `.sky` rule, and add the `backdrop-filter` line. Now the top of the window is dark, so
the text is easy to read. Towards the bottom, it gets more see-through, so players see more of the blurred game.
[Make frosted glass](frosted-glass.md) explains how the glass works.

> [!WARNING]
> **Leave out the colour at the end of `background`.** A solid colour, such as `#a9d8ff`, would hide the glass
> completely, even though the gradient in front of it is see-through.

---

## Related guides

- [Backgrounds](../reference/images/backgrounds.md) explains every background property, and
  [Image values](../reference/images/image-values.md) every way to write an image.
- [Use images and Minecraft's sprites](images-and-sprites.md) shows how to use a picture as the background.
- [Make frosted glass](frosted-glass.md) blurs the game behind your window.
- [Add borders, round corners and outlines](add-borders-corners-and-outlines.md) shows how to frame an element, or round
  its background.
- [Lesson 1: Transitions: glide from one look to another](../animations/core/01-transitions.md) has more about making changes
  gradual.
- [Choose colours and sizes](../introduction/04-choose-colours-and-sizes.md#1-mix-your-own-colours) shows how to mix your
  own hex colours.
