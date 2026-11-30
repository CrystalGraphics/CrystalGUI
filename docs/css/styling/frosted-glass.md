---
title: Make frosted glass
description: Blur the game behind your app's window, and choose how clear, dark or colourful the glass looks.
sidebar_position: 14
kind: task
---

# Make frosted glass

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

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../CGUI_SETUP.md#one-version) if you haven't yet.
  You only need the *One version* section. [The CSS home page](../README.md) says which version of CrystalGUI these
  pages need.
- **The basics of CSS.** You'll use rules, classes, hex colours and padding. If any of those are new,
  [Introduction to CSS](../introduction.md) covers them.

## The whole example

This makes a small *Tip of the day* window. **Do you already have an app with a page that fills its window?** Use that
app instead. Give its page the class `tip-page`, add the CSS below to the app's stylesheet, and skip the other files.

> [!WARNING]
> Show your page with `.routes(...)`, as the app below does. At the moment, if you show a Java page with
> `.content(...)` instead, CrystalGUI doesn't load the stylesheet from `.sheet(...)`.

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

Start the game and open a world. Press **left Alt** to show CrystalGUI's desktop. Press **Start** on CrystalGUI's
taskbar to open the launcher, which lists the apps you can open. Then choose **Tip of the day**.

**You should see:** a window with sharp white text. Behind the text, the game is blurred, and its colours are slightly
stronger. The page's see-through dark blue background is drawn over the game. The title bar looks the same as usual. As
you drag the window, the glass changes to match its new backdrop. If another CrystalGUI window is behind this one, that
window is blurred too.

**If you don't:**

- **The page is one flat colour:** check that the page fills its window, and that its background is see-through. *How it
  works*, below, explains both.
- **The title isn't bigger than the tip, and there's no glass:** CrystalGUI hasn't used your CSS. Check that the page
  has the class `tip-page`, and look in the game's log for `StyleSheetRegistry: no stylesheet found for 'tips:tips'`. If
  you find that message, check the CSS file's folders and name, then close the window and open it again.
- **The app isn't in the launcher:** check the file in `META-INF/services`. The file's name and the line you added have
  to match the ones above exactly. Then restart the game.

## How it works

### The page fills the window

CrystalGUI draws your page into a picture, and the window shows that picture. The picture doesn't include the game or
any other windows, so a filter inside that picture couldn't blur them. **That's why, when the open page fills its
window, the window draws the page's `backdrop-filter` instead.** The window is in front of the game and the windows
behind it, so a filter on the window can blur them.

The page fills the window because its `width` and `height` are both `100%`. The page's `padding` is part of that size,
so adding more padding doesn't make the page bigger.

> [!WARNING]
> **If the page doesn't fill the window, you get a flat colour instead of glass.** That colour is dark grey, unless
> you [choose your own](#choose-the-flat-colour-used-instead-of-glass). Don't make this page's `width` or `height`
> smaller than `100%`. To add space around the page's contents, use `padding`.

Suppose you put a panel in front of an image on your page, then give the panel its own `backdrop-filter`.
`backdrop-filter` is meant to change whatever is behind the panel, including that image.

> [!WARNING]
> **At the moment, CrystalGUI can't draw glass for elements inside an app's page.** The panel gets a flat colour
> instead, so only put `backdrop-filter` on the page itself. To let the page's glass show through a panel, give the panel a
> see-through `background` instead.

### The filter changes the backdrop

This filter has two functions, and each one changes the backdrop:

- **`blur(8px)`** softens the backdrop. Try `4px` to see more detail in the backdrop, or `16px` to see less.
- **`saturate(1.25)`** makes the backdrop's colours 25% stronger. `1` leaves the colours unchanged, and `0` makes every
  colour grey.

The [`backdrop-filter`](../reference/effects-and-movement.md#backdrop-filter) entry explains every function you can use,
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

### The text stays sharp

`backdrop-filter` only changes the backdrop. CrystalGUI draws the text in front of the glass, so the filter doesn't blur
the text. Any other elements you add to the page are in front of the glass too, so they also stay sharp.

`color: #ffffff` makes the title and the tip white, because both pieces of text inherit their colour from the page.
`gap` adds space between the title and the tip. `.tip-page .title` means *every element with the class `title` inside
`.tip-page`*, so that rule only makes this page's title bigger. [Choose what a rule styles](choose-what-to-style.md) has
more ways to combine selectors.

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

You can copy any of the [seven presets](../reference/effects-and-movement.md#backdrop-filter) from the `backdrop-filter`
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

> [!WARNING]
> **Keep `.fills()`.** Without `.fills()`, CrystalGUI puts the page in the middle of the game screen, so the page
> doesn't fill it. You then get a flat colour instead of glass.

### Choose the flat colour used instead of glass

Small pictures of your window, such as its taskbar preview, can't blur the game. They show a flat colour instead of
glass, and it's dark grey unless you choose another colour. To choose one that suits your window, add `fallback(...)` to
the end of the filter in `src/main/resources/assets/tips/ui/styles/tips.css`:

```css
.tip-page {
    backdrop-filter: blur(8px) saturate(1.25) fallback(#161a23);
}
```

CrystalGUI still draws the page's background over this colour. If the page doesn't fill its window, you'll also see this
colour there instead of glass.

> [!TIP]
> **Want the same glass as CrystalGUI's own windows?** Once your own glass works, you can try this shortcut instead.
> Remove `backdrop-filter` from `.tip-page`, but keep its see-through `background`. Then, in
> `src/main/java/com/example/tips/Tips.java`, change the `.window(...)` line to
> `.window(w -> w.size(420, 240).glass())`, and restart the game. The window then shows CrystalGUI's built-in glass
> behind your page. To choose your own filter, use `backdrop-filter`, as in the whole example above.

## Related guides

- [Add backgrounds and gradients](backgrounds-and-gradients.md) shows how to make a see-through gradient, so you can put
  it over your glass.
- [Reuse colours and sizes](reuse-colours-and-sizes.md) shows how to use the same glass colours on several pages.
- [Add borders, round corners and outlines](add-borders-and-corners.md) shows how to make the panels on your page stand
  out from the glass.
- [Effects and movement](../reference/effects-and-movement.md) explains every `backdrop-filter` function, and has all
  seven presets.
