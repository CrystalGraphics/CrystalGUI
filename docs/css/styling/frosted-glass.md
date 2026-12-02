---
title: Make frosted glass
description: Blur the game behind your app's window, and choose how clear, dark or colourful the glass looks.
sidebar_position: 7
kind: task
---

# Make frosted glass

<!-- remake: python tools/studio/studio.py take css/styling/frosted-glass -->

<img src="../../../images/css/styling/frosted-glass/frosted-glass.webp" alt="A Tip of the day window in front of a white rotunda with a green dome. Through the window, the rotunda is dark and blurred, but the white text is sharp" width="500">

**Frosted glass** is glass you can't see through clearly, like the glass in many bathroom windows. You can still make
out colours and large shapes behind it, but they're blurry, and the small details disappear.

Your app's window can look like that too. Players see a blurred view of the game through the window, while your text
stays sharp. Use frosted glass when you want players to see some of the game behind your app, without its small details
making your text hard to read.

In CSS, you make glass with a property called **`backdrop-filter`**. You put it on one element, and it changes whatever
is **behind** that element, which is called the element's **backdrop**. A **filter** is the change you make to the
backdrop, such as blurring it. Once the filter has changed the backdrop, we call it **glass**.

In this guide, you'll put `backdrop-filter` on your app's **page**, which is what the app shows inside its window. The
page fills the whole window, so its backdrop is the game, and any other windows behind yours. An app can also open like
Minecraft's inventory instead of in a window, and [glass works there too](#put-the-glass-on-a-game-screen).

---

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../CGUI_SETUP.md#one-version) if you haven't yet.
  You only need the *One version* section. [The CSS home page](../README.md) says which version of CrystalGUI these
  pages need.
- **The basics of CSS.** You'll use rules, classes, hex colours and padding. If any of those are new,
  [Introduction to CSS](../introduction/01-introduction-to-css.md) covers them.

---

## The whole example

This makes a small *Tip of the day* window. **Do you already have an app with a page that fills its window?** Use that
app instead. Give its page the class `tip-page`, add the CSS below to the app's stylesheet, and skip the other files.

> [!WARNING]
> Show your page with `.routes(...)`, as the app below does. At the moment, if you use `.content(...)` to show a page
> that's a Java class, such as `TipPage`, CrystalGUI doesn't load the stylesheet from `.sheet(...)`.

Put the styles in `src/main/resources/assets/tips/ui/styles/tips.css`:

```css
.tip-page {
    width: 100%;
    height: 100%;
    padding: 24px;
    gap: 10px;
    color: #ffffff;
    background: #161a2399;                          /* see-through, so the glass shows */
    backdrop-filter: blur(8px) saturate(1.25);      /* the frosted glass */
}

.tip-page .title {
    font-size: 28px;
}
```

Put the page in `src/main/java/com/example/tips/TipPage.java`:

```java
package com.example.tips;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class TipPage extends UIElement {

    public TipPage() {
        addClass("tip-page");        // the page that gets the glass

        UIText title = new UIText("Tip of the day");
        title.addClass("title");

        append(title, new UIText("Sneak near an edge, and you won't fall off."));
    }
}
```

Put the app in `src/main/java/com/example/tips/Tips.java`:

```java
package com.example.tips;

import com.crystalgui.application.ApplicationKind;

public final class Tips {

    public static final ApplicationKind APP = ApplicationKind.define("tips:tip")
            .title("Tip of the day")
            .window(w -> w.size(420, 240))
            .sheet("tips:tips")        // assets/tips/ui/styles/tips.css
            .routes(r -> r.page("main", app -> new TipPage()))
            .start("main")
            .build();

    private Tips() {
    }
}
```

List the app in `src/main/java/com/example/tips/TipsPlugin.java`:

```java
package com.example.tips;

import com.crystalgui.CrystalGuiPlugin;

public final class TipsPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(Tips.APP);
    }
}
```

Add this line to `src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`, so CrystalGUI can find
`TipsPlugin`. If your mod doesn't have that file yet, make it. If it does, keep the lines that are already in it:

```text
com.example.tips.TipsPlugin
```

Start the game and open a world. Press **left Alt** to show CrystalGUI's desktop. On CrystalGUI's taskbar, press
**Start**, the button with a *C* and a gem on it. That opens the launcher, which lists the apps you can open. Then
choose **Tip of the day**.

**You should see:** a window with sharp white text. Behind the text, the game is blurred, and its colours are slightly
stronger. The page's see-through dark blue background is drawn over the game. The title bar looks almost the same as
usual, because its own glass is in front of the page's. As you drag the window, the glass changes to match its new
backdrop. If another CrystalGUI window is behind this one, that window is blurred too.

**If you don't:**

- **You can't see the game through the page:** check that the page fills its window, and that its background is
  see-through. *How it works*, below, explains both.
- **The title isn't bigger than the tip, and there's no glass:** CrystalGUI hasn't used your CSS. Check that the page
  has the class `tip-page`, and look in the game's log for `StyleSheetRegistry: no stylesheet found for 'tips:tips'`. If
  you find that message, check the CSS file's folders and name, then close the window and open it again.
- **The app isn't in the launcher:** check the file in `META-INF/services`. The file's name and the line you added have
  to match the ones above exactly. Then restart the game.

---

## How it works

### The page fills the window

CrystalGUI draws your page into a picture, and the window shows that picture. The picture doesn't include the game or
any other windows, so a filter inside that picture couldn't blur them. **That's why, when the open page fills its
window, the window draws the page's `backdrop-filter` instead.** The window is in front of the game and the windows
behind it, so a filter on the window can blur them.

With a `width` of `100%`, the page is as wide as the window. CrystalGUI's default CSS rules, called **built-in styles**,
also make the page as tall as the window, so choosing a smaller `height` has no effect. The page's `padding` is part of
its size, so adding more padding doesn't make the page bigger.

> [!WARNING]
> **If the page doesn't fill the window, you can't see the game through the page.** The window doesn't draw the page's
> filter, so you see the window's own solid background behind the page instead. Don't make this page's `width` smaller
> than `100%`. To add space around the page's contents, use `padding`.

<img src="../../../images/css/styling/frosted-glass/page-size.webp" alt="Two windows in front of the rotunda. With width: 100%, you can see the blurred rotunda through the page. With width: 80%, you can't see it at all" width="756">

The elements on your page can have their own glass too. For example, a **panel** is a rectangle that holds other
elements, such as text. A panel's `backdrop-filter` changes whatever your page has drawn behind the panel, such as an
image. The filter can't change the game, because the game isn't in your page's picture.
[Put glass on a panel](#put-glass-on-a-panel) has an example.

### The filter changes the backdrop

This filter has two functions, and each one changes the backdrop:

- **`blur(8px)`** softens the backdrop. Try `4px` to see more detail in the backdrop, or `16px` to see less.
- **`saturate(1.25)`** makes the backdrop's colours 25% stronger. `1` leaves the colours unchanged, and `0` makes every
  colour grey.

<img src="../../../images/css/styling/frosted-glass/blur.webp" alt="Three windows. With blur(4px), the edges of the rotunda's columns are clear. With blur(8px), they're soft. With blur(16px), it's hard to tell the columns apart" width="756">

The [backdrop-filter](../reference/filters-and-effects.md#backdrop-filter) entry explains every function you can use,
and when their order matters.

### The background is see-through

CrystalGUI draws the page's background **over** the glass, then draws the text over the background. A dark background
makes white text easier to read. The background also has to be see-through, or it would hide the glass.

In `#161a2399`, the first six characters after the `#` are a dark blue. The last two characters, `99`, set how
see-through that blue is. They go from `00`, which makes the colour invisible, to `ff`, which makes it solid, so you
can't see through it at all. To see more of the glass, use a lower pair, such as `66`. To see more of the dark blue, use
a higher pair, such as `cc`.

> [!WARNING]
> **A solid background hides the glass completely.** `#161a23` is solid, because it doesn't have those last two
> characters. If the background is a solid gradient or a solid image, it hides the glass too.

<img src="../../../images/css/styling/frosted-glass/background.webp" alt="Four windows. The blurred rotunda is easiest to see with #161a2366, darker with #161a2399 and darker still with #161a23cc. With the solid #161a23, you can't see it at all" width="756">

### The text stays sharp

`backdrop-filter` only changes the backdrop. CrystalGUI draws the text in front of the page's glass, so the page's
filter doesn't blur the text. Any other elements you add to the page are in front of the page's glass too, so its filter
doesn't blur them either.

`color: #ffffff` makes the title and the tip white, because both pieces of text inherit their colour from the page.
`gap` adds space between the title and the tip. `.tip-page .title` means *every element with the class `title` inside
`.tip-page`*, so that rule only makes this page's title bigger. [Use selectors to choose which elements your CSS
changes](../core/02-choose-elements-with-selectors.md) has more ways to combine selectors.

---

## Variations

Each variation starts from the example above. The code only shows the lines to change or add, so leave the rest of the
file as it is.

### Use one of the seven presets

A **preset** is a ready-made filter that you can copy into your CSS. CrystalGUI has seven presets. For example,
*Frosted* blurs the backdrop, makes its colours slightly stronger, and adds:

- **a light white tint:** a tint is a colour drawn over the backdrop
- **grain:** a fine, speckled texture
- **a faint edge line:** an edge line is a bright line along the outer edge of the glass

In `src/main/resources/assets/tips/ui/styles/tips.css`, replace the `background` and `backdrop-filter` in `.tip-page`
with these:

```css
.tip-page {
    background: none;
    backdrop-filter: blur(8px) saturate(1.2) tint(#ffffff1f) ior(1.5) specular(0.3) glow(0.1) edge(0.25) edge-width(3px) rim-ambient(0.5) chromatic(0.2) noise(0.05);
}
```

`background: none` removes the dark blue, so you only see the white tint from *Frosted*. If your text is hard to read,
replace `none` with a see-through dark colour, such as `#161a2366`.

<img src="../../../images/css/styling/frosted-glass/frosted-preset.webp" alt="The Tip of the day window with the Frosted preset. The blurred rotunda is much lighter than with the dark blue background" width="500">

You can copy any of the [seven presets](../reference/filters-and-effects.md#backdrop-filter) from the `backdrop-filter`
entry. **Copy a preset's whole filter, not its name**, because CSS doesn't know names like *Frosted*. If you set an
element's style in Java, use a constant from `CgBackdropFilter`, the class for `backdrop-filter` values. Each preset's
constant is its name in capital letters, so *Frosted* is `CgBackdropFilter.FROSTED`.

### Make it bend and shine like real glass

The edges of real glass bend the view behind them, and shine where light hits them. To copy that, you can add a
**bezel**, which is a strip along the inside of the glass's edges, and an **edge line**, which is a bright line along
the outer edge of the glass. In `src/main/resources/assets/tips/ui/styles/tips.css`, replace the `backdrop-filter` in
`.tip-page` with this:

```css
.tip-page {
    backdrop-filter: blur(8px) saturate(1.25) bezel(12px) ior(1.5) specular(1) edge(0.3) edge-width(2px) rim-ambient(0.5);
}
```

Look at the window's left, right and bottom edges. You can't see the bezel or the edge line along the top edge, because
the title bar covers them with its own glass. Here's what each function you added does:

- **`bezel(12px)`** adds a bezel that's 12 pixels wide. Across the bezel, the blur fades away towards the edge of the
  glass. At the very edge, the backdrop is completely sharp.
- **`ior(1.5)`** makes the bezel bend the backdrop, like real glass does. `ior` has no effect without `bezel`.
- **`specular(1)`** sets how bright the light on the glass is. You can't see the edge line without `specular`.
- **`edge(0.3)`** adds the edge line, and **`edge-width(2px)`** makes the line 2 pixels wide.
- **`rim-ambient(0.5)`** lights the whole edge line, but keeps it brightest at the top-left and bottom-right corners.

Here's the window's bottom-left corner, four times bigger than usual. Behind it, a pond meets some white steps:

<img src="../../../images/css/styling/frosted-glass/bezel.webp" alt="The corner without a bezel, then with one. Without it, the pond and steps behind the window are only blurred. With it, they're sharp and bent along the bottom edge, so you can see a lily pad, and faint edge lines run along the left and bottom edges" width="648">

### Put glass on a panel

A panel can have its own glass, which shows the part of your page behind the panel. In this example, a panel is in front
of a background that's half red and half yellow. The panel blurs the line where those two colours meet.

In `src/main/java/com/example/tips/TipPage.java`, replace the line that starts with `append(title,` with these lines:

```java
        UIElement colours = new UIElement();
        colours.addClass("colours");        // the red and yellow background

        UIElement panel = new UIElement();
        panel.addClass("panel");            // the panel that gets its own glass
        panel.append(new UIText("Sneak near an edge, and you won't fall off."));

        colours.append(panel);              // puts the panel in front of the background
        append(title, colours);
```

Then add these rules to the end of `src/main/resources/assets/tips/ui/styles/tips.css`:

```css
.tip-page .colours {
    padding: 16px;                          /* leaves some of the background showing around the panel */
    background: linear-gradient(90deg, #e84a5f 50%, #ffd257 50%);
}

.tip-page .panel {
    padding: 10px;
    border-radius: 10px;
    background: #161a2399;                  /* see-through, so the panel's glass shows */
    backdrop-filter: blur(8px);             /* the panel's own glass */
}
```

In the gradient, the left half is red and the right half is yellow. Both colours are at `50%`, so they meet in a sharp
line down the middle.

Restart the game, then open the app again. Above and below the panel, the line between red and yellow is still sharp.
Through the panel, that line is blurred. The tip stays sharp, because it's in front of the panel's glass.

<img src="../../../images/css/styling/frosted-glass/panel.webp" alt="A see-through dark panel in front of a background that's red on the left and yellow on the right. The line between the colours is sharp above and below the panel, but blurred through it. The tip on the panel is sharp" width="500">

The panel's filter doesn't change the page's glass, because the window draws the page's glass. If you remove the
`background` line from `.tip-page .colours`, you can see the page's glass through the panel. The game behind the panel
is then as blurred as it is behind the rest of the page, because the panel's filter doesn't add more blur to the game.

### Put the glass on a game screen

Instead of a window, an app can open as a **game screen**, like Minecraft's inventory. The glass can then cover the
whole game. In `src/main/java/com/example/tips/Tips.java`, add this import:

```java
import com.crystalgui.application.Presentation;
```

In the same file, add these two lines below `.window(...)`:

```java
            .presents(Presentation.SCREEN)        // open as a game screen
            .screen(s -> s.fills())               // the page fills the whole screen
```

Restart the game, then open the app again. The glass now covers the whole game, with your text at the top left. Before
the glass blurs the game, CrystalGUI makes the game darker. To stop that, replace the `.screen(...)` line you added with
this one:

```java
            .screen(s -> s.fills().background(ApplicationKind.Screen.Background.NONE))
```

<img src="../../../images/css/styling/frosted-glass/game-screen.webp" alt="Two game screens, with the title and tip at the top left and a blurred rotunda behind them. With .fills() on its own, the rotunda is very dark. With Background.NONE too, it's brighter" width="750">

> [!WARNING]
> **Keep `.fills()`.** Without `.fills()`, CrystalGUI puts the page in the middle of the game screen, so the page
> doesn't fill it. You can still see the game through the page, but the page's filter can't blur it.

### Choose the flat colour used instead of glass

Small pictures of your window, such as its taskbar preview, can't blur the game. They show a flat colour instead of the
page's glass, and it's dark grey unless you choose another colour. To choose one that suits your window, add
`fallback(...)` to the end of the filter in `src/main/resources/assets/tips/ui/styles/tips.css`:

```css
.tip-page {
    backdrop-filter: blur(8px) saturate(1.25) fallback(#161a23);
}
```

CrystalGUI still draws the page's background over this colour.

These are taskbar previews of the window. Compare the pages below the two title bars: the one with
`fallback(#161a23)` is slightly darker and bluer.

<img src="../../../images/css/styling/frosted-glass/fallback.webp" alt="Two taskbar previews of the window. With fallback(#161a23), the page is slightly darker and bluer than without fallback()" width="456">

> [!TIP]
> **Want the same glass as CrystalGUI's own windows?** Once your own glass works, you can try this shortcut instead.
> Remove `backdrop-filter` from `.tip-page`, but keep its see-through `background`. Then, in
> `src/main/java/com/example/tips/Tips.java`, change the `.window(...)` line to
> `.window(w -> w.size(420, 240).glass())`, and restart the game. The window then shows CrystalGUI's built-in glass
> behind your page. To choose your own filter, use `backdrop-filter`, as in the whole example above.

<img src="../../../images/css/styling/frosted-glass/built-in-glass.webp" alt="The Tip of the day window with CrystalGUI's built-in glass. Through the page, the rotunda is blurred, and darker than in the whole example" width="500">

---

## Related guides

- [Add backgrounds and gradients](backgrounds-and-gradients.md) shows how to make a see-through gradient, so you can put
  it over your glass.
- [Use CSS variables to reuse colours and sizes](../core/09-reuse-colours-and-sizes-with-variables.md) shows how to use
  the same glass colours on several pages.
- [Add borders, round corners and outlines](add-borders-corners-and-outlines.md) shows how to make the panels on your
  page stand out from the glass.
- [Filters and effects](../reference/filters-and-effects.md) explains every `backdrop-filter` function, and has all
  seven presets.
