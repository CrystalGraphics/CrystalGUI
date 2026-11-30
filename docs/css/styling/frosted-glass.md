---
title: Make frosted glass
description: Blur the game behind your app's window, and choose how clear, dark or colourful the glass looks.
sidebar_position: 14
kind: task
---

# Make frosted glass

Use frosted glass when you want players to see a blurred view of the game behind your app, while your text stays sharp.
It works on **a page that fills its whole window or game screen**, not on smaller parts of a page.

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../CGUI_SETUP.md#one-version) if you haven't yet. You
  only need the *One version* section. [The CSS home page](../README.md) says which version of CrystalGUI these pages
  need.
- **The basics of CSS.** You'll use rules, classes, hex colours and padding. If any of those are new,
  [Introduction to CSS](../introduction.md) covers them.

## The whole example

This makes a small *Tip of the day* window. **Do you already have an app with a page that fills its window?** You can use
it instead. Give that page the class `tip-page`, add the CSS below to its stylesheet, and skip the other files.

> [!WARNING]
> Show your page with `.routes(...)`, as the app below does. If you show a Java page with `.content(...)` instead,
> CrystalGUI doesn't load the stylesheet from `.sheet(...)`.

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

Add this line to `src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`, so CrystalGUI can find that
class. If you don't have this file yet, make it. If you do, keep the lines that are already there:

```text
com.example.tips.TipsPlugin
```

Start the game and open a world. Press **left Alt** to show the desktop, press **Start** on the taskbar, then choose
**Tip of the day**.

**You should see:** a window with sharp white text. Behind the text, the game is blurred, with slightly stronger colours
and a dark blue tint over it. The title bar looks the same as usual. As you drag the window around, the blurred view
changes to match what's behind it. If another CrystalGUI window is behind this one, it's blurred too.

**If you don't:**

- **The page is one flat colour:** check that the page fills its window, and that its background is see-through. The
  next section explains how.
- **The text is on an ordinary, solid window:** CrystalGUI hasn't used your CSS. Check that the page has the class
  `tip-page`, and look in the game's log for `StyleSheetRegistry: no stylesheet found for 'tips:tips'`. If you find that
  message, check the CSS file's folders and name, then close the window and open it again.
- **The app isn't in the launcher:** check the file in `META-INF/services`. Its name and the line you added need to be
  exactly the same as above. Then restart the game.

## How it works

### The page fills the window

An app draws its page into a picture, and its window shows that picture. Normally, glass on the page couldn't see
anything outside the picture. **So when the showing page fills its window, CrystalGUI moves its `backdrop-filter` to the
window.** Out there, the game and any windows behind it are in view.

The page fills the window because its `width` and `height` are both `100%`. Its `padding` is included in that size, so
adding more doesn't make the page bigger.

> [!WARNING]
> **If the page doesn't fill the window, its glass becomes a flat colour.** It's dark grey unless you choose another.
> Don't make this page's `width` or `height` smaller. For space around the edges, use `padding`. The same thing happens
> if you put `backdrop-filter` on a smaller element, such as a card inside the page.

### The filter changes what's behind the page

The filter has two parts, and each one changes what you see through the glass:

- **`blur(8px)`** softens the view. Try `4px` to see more detail, or `16px` for a smoother look.
- **`saturate(1.25)`** makes the colours 25% stronger, so the blur doesn't look washed out. `1` leaves them as they are,
  and `0` makes everything grey.

The [`backdrop-filter`](../reference/effects-and-movement.md#backdrop-filter) entry explains all of its functions, and
what happens when you put them in a different order.

### The background is see-through

CrystalGUI draws the page's background **over** the glass, then draws its text on top. A dark background makes white text
easier to read, as long as you can still see through it.

In `#161a2399`, the first six characters are a dark blue, and the last two, `99`, make it 60% solid. `00` is completely
see-through, and `ff` is solid. Use a smaller pair, such as `66`, to see more of the game, or a bigger one, such as
`cc`, to make the background darker.

> [!WARNING]
> **A solid background hides the glass completely.** `#161a23` is solid because it doesn't have those last two
> characters. A solid gradient or image hides it too.

### The text stays sharp

`backdrop-filter` only changes what's **behind** the page. The text is drawn after the glass, so it isn't blurred. Other
elements you add to the page stay sharp too.

`color: #ffffff` makes all of this text white, because the text inherits its colour from the page. `gap` adds space
between the title and the tip. `.tip-page .title` means *anything with the class `title` inside `.tip-page`*, so it only
makes this page's title bigger. [Choose what a rule styles](choose-what-to-style.md) has more ways to combine selectors.

## Variations

In each variation, change only the parts that are shown.

### Choose a different look

CrystalGUI has seven glass looks that you can copy into your CSS. *Frosted*, for example, has a light tint, a little
grain and a faint light along its edges. In `src/main/resources/assets/tips/ui/styles/tips.css`, replace the
`background` and `backdrop-filter` in `.tip-page` with these:

```css
.tip-page {
    background: none;
    backdrop-filter: blur(8px) saturate(1.2) tint(#ffffff1f) ior(1.5) specular(0.3) glow(0.1) edge(0.25) edge-width(3px) rim-ambient(0.5) chromatic(0.2) noise(0.05);
}
```

Use `background: none` with this look, so you only see its own white tint. If that makes your text hard to read, bring
back a see-through dark background such as `#161a2366`.

Copy any of the [seven looks](../reference/effects-and-movement.md#backdrop-filter) from the `backdrop-filter` entry.
**Use their full CSS**, because CSS doesn't know names like *Frosted*. If you're choosing a style in Java, you can also
use constants such as `CgBackdropFilter.FROSTED`.

### Add edges like real glass

Real glass bends what's behind its edges, and catches the light there. In
`src/main/resources/assets/tips/ui/styles/tips.css`, replace the `backdrop-filter` in `.tip-page` with this:

```css
.tip-page {
    backdrop-filter: blur(8px) saturate(1.25) bezel(12px) ior(1.5) specular(1) edge(0.3) edge-width(2px) rim-ambient(0.5);
}
```

Look along the window's left, right and bottom edges. The title bar covers the top edge with its own glass. Each part
adds something different:

- **`bezel(12px)`** makes the edge effect 12 pixels wide. The blur fades away there, and what's behind is sharp at the
  very edge.
- **`ior(1.5)`** bends the view inside that area, like thick glass. It needs a `bezel` to work.
- **`specular(1)`** turns on the light, and **`edge(0.3)`** adds a thin, bright line along the edge.
  **`edge-width(2px)`** sets its width, and **`rim-ambient(0.5)`** lights it all the way round, but a bit brighter at
  the top-left and bottom-right corners. None of the last three shows up without `specular`.

### Use it on a full game screen

On a game screen, the glass can cover the whole game. In `src/main/java/com/example/tips/Tips.java`, add this import:

```java
import com.crystalgui.application.Presentation;
```

Then add these two lines below `.window(...)`:

```java
            .presents(Presentation.SCREEN)        // open as a game screen
            .screen(s -> s.fills())               // the page fills the whole screen
```

Restart the game, then open the app again. The blurred game now covers the whole screen, with your text at the top left.
By default, CrystalGUI darkens the game behind a screen, then the glass blurs it. To leave it as bright as normal, use
this `.screen(...)` line instead of the one above:

```java
            .screen(s -> s.fills().background(ApplicationKind.Screen.Background.NONE))
```

> [!WARNING]
> **Keep `.fills()`.** Without it, CrystalGUI centres the page instead of filling the screen. Its filter can't reach the
> game, so the page's glass becomes a flat colour.

### Choose the colour for window previews

Small pictures of a window, such as its taskbar preview, can't blur the game. They use a flat colour instead, which is
dark grey by default. To choose a colour that suits your window, add `fallback(...)` to the end of the filter in
`src/main/resources/assets/tips/ui/styles/tips.css`:

```css
.tip-page {
    backdrop-filter: blur(8px) saturate(1.25) fallback(#161a23);
}
```

The page's background is still drawn over this colour. If glass on this page can't work for another reason, such as the
page not filling its window, you'll see this colour there too.

> [!TIP]
> **Want the same glass as CrystalGUI's own windows?** Once you have your own version working, you can try this
> shortcut. Remove `backdrop-filter` from `.tip-page`, but keep its see-through `background`. Then, in
> `src/main/java/com/example/tips/Tips.java`, change the `.window(...)` line to
> `.window(w -> w.size(420, 240).glass())`, and restart the game. The window adds its built-in glass behind your page. To
> choose the filter yourself, use `backdrop-filter`, as in the example above.

## Related guides

- [Add backgrounds and gradients](backgrounds-and-gradients.md) shows how to make a see-through gradient to put over
  your glass.
- [Reuse colours and sizes](reuse-colours-and-sizes.md) shows how to use the same glass colours on several pages.
- [Add borders, round corners and outlines](add-borders-and-corners.md) helps you make panels that stand out from the
  glass.
- [Effects and movement](../reference/effects-and-movement.md) lists every `backdrop-filter` function and all seven
  looks.
