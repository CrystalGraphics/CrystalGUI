---
title: "Downloaded drawings: use a picture somebody else drew"
description: Take five icons that don't match, put them on a toolbar, and make them follow your colours, your theme and your clicks.
sidebar_position: 4
kind: lesson
---

# Downloaded drawings: use a picture somebody else drew

<!-- remake: python tools/studio/studio.py take svg/core/03-downloaded-drawings -->

You don't have to draw everything yourself. There are thousands of free icons, and nearly all of them are SVGs. You find the perfect one, put it in your app, and
it's the wrong colour. You find a second one, and now there are two wrong colours.

This is a toolbar for a notes app, with five icons from five different places. Below it is the same toolbar at the end of this lesson, in a dark theme and a light one:

<p><img src="../../../images/svg/core/03-downloaded-drawings/opening.webp" alt="Three toolbars. In the first, the save icon is thick and green, undo is thin and orange, search is blue, settings is purple and thin, and the heart is black. In the second, all five are the same light grey, with lines of one thickness. In the third, they're dark, on a light background" width="640"></p>

**Get ready to:**

- put a downloaded icon in your app, and read what's inside it
- make it take whatever colour is around it
- turn five icons into one set
- choose between a picture, and a drawing whose shapes you can reach

---

## Where you'd use it

Every icon in every app you've ever opened. They're small, there are lots of them, and they all have to look as if one person drew them:

<p><img src="../../../images/svg/core/03-downloaded-drawings/uses.webp" alt="Six small pieces of UI: a music player's controls, a row of ways to share, the sidebar of a code editor, the tabs along the bottom of an app, a settings menu and a list of friends with an icon for each one's sound" width="866"></p>

---

## A picture, or shapes on your page

This is the one idea to take from this lesson. There are two ways to use a drawing, and they're very different to paint:

<p><img src="../../../images/svg/core/03-downloaded-drawings/glass.webp" alt="On the left, a heart in a frame, behind glass. A brush has left red paint on the glass, and the heart is still white. On the right, a heart that's drawn straight onto the page. The brush has painted half of it red" width="860"></p>

- **A picture is a poster behind glass.** You can hang it anywhere and make it any size. You can't paint the heart, because your brush only touches the glass.
- **Shapes on your page have no glass.** You can paint any of them, and they notice when somebody points at them.

You'll use both. A picture is less work, and it's nearly always enough for an icon.

---

## What you need

- **[Introduction to SVG](../introduction/01-introduction-to-svg.md), finished.**
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/03-downloaded-drawings/),** open in the game. Copy the whole folder to a new place, such as
  `wolfquest-notes`, start the game from there, and open *Notes* from the launcher.
- **`src/main/resources/assets/wolfquest/ui/styles/notes.css`,** open in your editor. The five drawings are in
  `src/main/resources/assets/wolfquest/textures/gui`.

### What's in the mod

*Notes* has a toolbar with five buttons, a note, and a checkbox that changes the theme:

<p><img src="../../../images/svg/core/03-downloaded-drawings/start.webp" alt="The Notes window. The toolbar has four icons that don't match, and a gap where the fifth should be. Below it is a note called Saturday, and a checkbox that says Light theme" width="460"></p>

Each button has an empty element in it, and the stylesheet gives that element its picture. Four of them have one already. This is the one for *save*:

```css
.save {
    background: url("wolfquest:textures/gui/save.svg");
}
```

The fifth button is there too. It has no picture yet, so you can't see it.

> **Where do icons like these come from?** [Lucide](https://lucide.dev), [Tabler](https://tabler.io/icons) and [Heroicons](https://heroicons.com) each have hundreds, all drawn
> in one style. Look for the **licence** before you use one: it's a page that says what you're allowed to do. Those three let you use theirs in anything, even something you sell,
> as long as you keep a copy of the licence with your code. The five in this mod were made for this lesson, in the way that drawing programs save them.
>
> **Look at [CrystalGUI's own icons](../../css/reference/images/icons.md) first.** There are 185, they match each other, and you don't have to download
> anything: `overlay: icon("crystalgui:actions/save")` is all it takes.

---

## Put one on the page

### 1. Hang it on the wall

The file is `heart.svg`, and it's in `textures/gui` already. Show it like the others, with a rule at the end of `notes.css`:

```css
.heart {
    background: url("wolfquest:textures/gui/heart.svg");
}
```

Save it.

**You should see:** a fifth icon. You may have to look for it, because it's black, on a toolbar that's nearly black.

<p><img src="../../../images/svg/core/03-downloaded-drawings/step-1.webp" alt="Close to the toolbar. The heart is there now, and it's hard to see: black on dark grey" width="560"></p>

**If you don't:** look in the log for `could not be read`. It names the file that isn't where it should be.

---

### 2. Try to paint it

You know how to colour a shape. Its line is a `path`, so this should turn it white. Add it for a moment:

```text
.heart path {
    stroke: white;
}
```

Save it.

**You should see:** nothing. That's right, and it isn't your rule's fault. **`url(…)` hangs the drawing up as a picture,** and there's glass in front of it. Your stylesheet can move the frame, or
make it bigger, but it can't find a `path` in there.

**If you don't:** if the heart did turn white, it isn't hanging behind glass. Check that the rule from step 1 says `url(…)`.

Take the rule out again. If CSS can't reach into the file, the file has to do something for us.

---

### 3. Leave the colour open

Open `heart.svg`. Somebody else's file always has things in it that you wouldn't have written:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="800" height="800" viewBox="0 0 24 24">
  <title>heart</title>
  <!-- Made with a drawing program -->
  <g transform="translate(12 6.4)">
    <path fill="none" stroke="#000000" stroke-width="2" d="m0 14.1c-8-5.5-9.5-9.5-9.5-12.3a4.9 4.9 0 0 1 9.5-1.8a4.9 4.9 0 0 1 9.5 1.8c0 2.8-1.5 6.8-9.5 12.3z"/>
  </g>
</svg>
```

It looks like a lot, but nearly all of it can stay as it is:

| Piece | What it is |
|---|---|
| `<?xml version="1.0" …?>` | says what kind of file this is. Drawing programs always write it |
| `width="800" height="800"` | the size it asks for in other programs. CrystalGUI goes by the `viewBox` if there is one |
| `<title>heart</title>` | its name |
| `<!-- … -->` | a note, as in your own drawings |
| `<g transform="translate(12 6.4)">` | moves everything in the group 12 across and 6.4 down. [Lesson 8, Groups and transforms: move shapes together](08-groups-and-transforms.md) is all about these |
| the small letters in `d`, such as `c` and `a` | the same as `C` and `A`, but **each number counts from where the pen is**, and not from the corner of the paper |

There's only one thing we want to change, and it's `stroke="#000000"`. Change it to this:

```xml
stroke="currentColor"
```

**`currentColor` isn't a colour. It's a gap,** and it says *use whatever colour is right for the place I'm in*. Save the file.

**You should see:** a white heart.

<p><img src="../../../images/svg/core/03-downloaded-drawings/step-3.webp" alt="Close to the toolbar. The heart is now white" width="560"></p>

**If you don't:** check that it's `currentColor` in one word, and that you've changed the `stroke` and not the `fill`.

---

## Let it follow your colours

### 4. Give the button a colour

The heart is white because nobody has told it anything else. Let's have it take the button's own `color`, just as the button's words would. That needs two changes.

A **`background`** is painted behind an element, and it doesn't look at `color`. An [overlay](../../css/reference/images/overlays.md#overlay) is painted in front, and it does. So use that instead, in the rule for `.heart`:

```css
.heart {
    overlay: url("wolfquest:textures/gui/heart.svg");
}
```

Then give every button a colour, with one more line in `.tool`:

```css
.tool {
    width: 48px;
    height: 48px;
    border: none;
    border-radius: 8px;
    background: none;
    color: #e6e9ef;
}
```

And add this rule at the end, for when somebody points at one:

```css
.tool:hover {
    background: #ffffff1f;
    color: #ffd257;
}
```

Save it, and move your pointer over the heart. Then try the other four.

**You should see:** the heart goes gold while you point at it. The others only get a lighter background, because their colours are still written in their files.

<p><img src="../../../images/svg/core/03-downloaded-drawings/step-4.webp" alt="A clip of the toolbar. The pointer goes along the icons. The first four keep their own colours, and the heart turns gold" width="560"></p>

**If you don't:** if the heart has gone, check that you wrote `overlay`, and that `background` isn't in the same rule any more.

---

### 5. Do the same for the other four

They all need the same two changes, and by now you can make them yourself. **In each file, find the colour of its lines and write `currentColor` there.** Every one of them keeps it in a different place, which is
what you'll meet in real downloads:

| File | Where its colour is |
|---|---|
| `save.svg` | `stroke="#2f9e44"` |
| `undo.svg` | `stroke="#f76707"` |
| `search.svg` | in a `style="…"`, as `stroke:#4dabf7` |
| `settings.svg` | in a `<style>` at the top, as `stroke: #9775fa` |

Then, in `notes.css`, change `background` to `overlay` in all four of their rules:

```css
.save {
    overlay: url("wolfquest:textures/gui/save.svg");
}

.undo {
    overlay: url("wolfquest:textures/gui/undo.svg");
}

.search {
    overlay: url("wolfquest:textures/gui/search.svg");
}

.settings {
    overlay: url("wolfquest:textures/gui/settings.svg");
}
```

**You should see:** five icons in one colour, and each of them turns gold when you point at it.

<p><img src="../../../images/svg/core/03-downloaded-drawings/step-5.webp" alt="The toolbar with all five icons in light grey. Save has thick lines, and undo and settings have thin ones" width="560"></p>

**If you don't:** if one still has its old colour, its file has a second colour that you missed. If one is white and doesn't change, its rule still says `background`.

---

### 6. Make their lines the same

They have one colour now, and they still don't look like a set. *Save* is heavy, and *undo* is as thin as a hair. An icon's line should be about as thick as the ones beside it.

The heart's line is `2`, on paper that's 24 wide. So make the others `2` as well:

| File | Change | To |
|---|---|---|
| `save.svg` | `stroke-width="3"` | `stroke-width="2"` |
| `undo.svg` | `stroke-width="1"` | `stroke-width="2"` |
| `settings.svg` | `1.4` after `stroke-width:` | `2` |

**`search.svg` is different.** Its first line says `viewBox="0 0 512 512"`, so its paper is 512 wide. Each unit there is much smaller. How many of them make a line as thick as the heart's?

<details>
<summary>The answer</summary>

`512` is about `21` times as wide as `24`. So its line has to be 21 times as thick as `2`, which is about `43`. In its `style`, change `stroke-width:24` to `stroke-width:43`.

</details>

**You should see:** five icons that could have come from one person.

<p><img src="../../../images/svg/core/03-downloaded-drawings/step-6.webp" alt="The toolbar again. All five icons are light grey, with lines of the same thickness" width="560"></p>

**If you don't:** if *search* has almost disappeared, you've given it the `2`. Its paper needs the big number.

**The quicker way is to avoid this:** when you can, take all your icons from one place, because they've been drawn as a set already.

---

## Make it yours

### 7. Follow the theme

Tick *Light theme*, and the checkbox changes, but your page doesn't. Its colours are written in the stylesheet, so they're the same in every theme. **A theme has colours of its own, and you can use them by name:**

| In this rule | Change this | To this |
|---|---|---|
| `.page` | `background: #1b1e25;` | `background: var(--surface-panel);` |
| `.page` | `color: #e6e9ef;` | `color: var(--fg);` |
| `.tool` | `color: #e6e9ef;` | `color: var(--fg);` |
| `.tool:hover` | `color: #ffd257;` | `color: var(--accent);` |

`var(…)` means *look up the value with this name*. `--fg` is the theme's colour for text, `--surface-panel` is for a page's background, and `--accent` is the one that stands out, which is blue in both of these. ([Use its colours on your
board](../../css/core/15-themes.md#use-its-colours-on-your-board) has much more about them.)

You haven't touched an icon. Save it, and tick *Light theme*.

**You should see:** the whole page change, and the icons with it.

<p><img src="../../../images/svg/core/03-downloaded-drawings/step-7.webp" alt="The Notes window twice: in a dark theme, with light icons, and in a light theme, with dark ones" width="880"></p>

**If you don't:** if a colour is missing, look for `which nothing sets` in the log. It names the variable you misspelled.

That's what the gap you left is good for. **Nobody has to make a second set of icons for the light theme.**

---

### 8. Fill the heart when it's pressed

A *like* button should fill up when you press it. That's two colours: the line, and the inside. `currentColor` is only one gap, and a picture has no others.

**So take the heart out from behind the glass.** Put the drawing itself on the page, and your stylesheet can reach its `path`. In `NotesPage.java`, add this method at the end, above the last `}`:

```java
    // The heart is on the page itself, so the stylesheet can reach its shapes
    private Button heart() {
        SvgElement picture = new SvgElement("wolfquest:textures/gui/heart.svg");
        picture.addClass("icon");

        Button button = new Button();
        button.addClass("tool");
        button.append(picture);
        button.onPressed.connect(() -> button.toggleClass("liked", !button.hasClass("liked")));
        return button;
    }
```

- **`new SvgElement(…)`** puts the drawing on the page, as you did with your potion. The next four lines put it in a button, as `tool(…)` does for the others.
- **`button.onPressed.connect(() -> …)`** is the new part. It says *when this button is pressed, run what comes after the arrow*. Nothing happens until then.
- **`button.toggleClass("liked", …)`** gives the button that class if the answer after the comma is *yes*, and takes it away if it's *no*.
- **`!button.hasClass("liked")`** is that answer. The `!` means *not*: is it *not* liked at the moment? So each press swaps it.

It needs one more line, with the other `import`s at the top:

```java
import com.crystalgui.widget.svg.SvgElement;
```

Then use it on the toolbar. Change `tool("heart")` to `heart()`:

```java
        toolbar.append(tool("save"), tool("undo"), tool("search"), tool("settings"), heart());
```

Last, delete the `.heart` rule from `notes.css`, because this heart brings its own drawing. Add these instead:

```css
.liked .icon {
    color: #ff4d6d;
}

.liked path {
    fill: #ff4d6d;
}
```

The first one colours the line, through the gap you left. **The second one reaches the `path` and fills it.** That's the rule that did nothing in step 2.

You changed the Java, so start the game again, and press the heart.

**You should see:** a full red heart. Press it again, and it's empty.

<p><img src="../../../images/svg/core/03-downloaded-drawings/step-8.webp" alt="A clip of the toolbar. The pointer clicks the heart, and it fills with pink. Another click empties it" width="560"></p>

**If you don't:** if the heart isn't there at all, check that you deleted the *whole* `.heart` rule, and that the Java says `heart()`.

---

## Which one should you use?

| Write | It's | Use it for |
|---|---|---|
| `overlay: url("…")` | a picture that takes your `color` | icons, and most of the time |
| `icon("wolfquest:save")` in an `overlay` | the same, with a shorter name. It finds `ui/icons/save.svg`, and can have [another file for dark themes](../../css/styling/icons.md#draw-a-different-version-for-dark-themes) | an app with lots of icons |
| `background: url("…")` | a picture behind an element's contents | a pattern, a landscape, a logo |
| `new UIImage("…")` in Java | a picture that's an element of its own | one picture in the middle of a page |
| `new SvgElement("…")` in Java | the shapes themselves | two colours that change, one part that moves, something to click |

---

## Keep them all in one file

Twenty icons are twenty files. You can put them in one instead. Give each its own `symbol`, which is a drawing with a name that isn't shown until somebody asks for it:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 48 24">
  <symbol id="heart" viewBox="0 0 24 24">
    <path fill="none" stroke="currentColor" stroke-width="2" d="M12 20.5 C4 15 2.5 11 2.5 8.2 A4.9 4.9 0 0 1 12 6.4 A4.9 4.9 0 0 1 21.5 8.2 C21.5 11 20 15 12 20.5 Z"/>
  </symbol>
  <symbol id="undo" viewBox="0 0 24 24">
    <path fill="none" stroke="currentColor" stroke-width="2" d="M8 5 L3.5 9.5 L8 14 M4 9.5 H14 A5.5 5.5 0 0 1 14 20.5 H9"/>
  </symbol>
  <use href="#heart" width="24" height="24"/>
  <use href="#undo" x="24" width="24" height="24"/>
</svg>
```

The two `use` lines at the end are only so that you can see them all when you open the file. To ask for one, put `#` and its name after the file's:

```css
.undo {
    overlay: url("wolfquest:textures/gui/icons.svg#undo");
}
```

[Lesson 9, Reuse: draw it once, use it everywhere](09-reuse.md) shows what else `symbol` and `use` can do.

---

## When an icon is tiny

An SVG is never blurry because it's *small*, but it can be too busy. Here's a clock with twelve marks round its face. At `16px`, each mark is thinner than a pixel, so they turn into a grey smear. These are enlarged, so you can see every pixel:

<p><img src="../../../images/svg/core/03-downloaded-drawings/tiny.webp" alt="A clock icon with twelve small marks, enlarged so that each pixel shows. At 48 pixels, every mark is clear. At 16 pixels, they're a grey blur round the edge. At 16 pixels without them, the clock is clean and easy to read" width="880"></p>

A file can ask how big it's being shown, and leave things out. Put this inside its `<svg>`, with the class of whatever should go:

```xml
  <style>
    @media (max-width: 24px) {
      .ticks { display: none; }
    }
  </style>
```

*When I'm no more than 24 pixels wide, don't draw the ticks.* The big one keeps them.

**Straight lines are sharpest when they fall on whole pixels.** An icon drawn on 24 by 24 looks its best at `24px`, `48px` and `72px`. At `17px`, its lines land between pixels, and every edge goes a little soft.

---

## Try it yourself

**Find an icon you like, and give the toolbar a sixth button.** Try [Lucide](https://lucide.dev): search for `bell`, copy its SVG, and save it as `bell.svg` in `textures/gui`. Then you need one word in the Java and one rule.

Its file already says `currentColor`. Is there anything else to change?

<details>
<summary>Show the answer</summary>

In `NotesPage.java`, add it to the toolbar:

```java
        toolbar.append(tool("save"), tool("undo"), tool("search"), tool("settings"), tool("bell"), heart());
```

And in `notes.css`:

```css
.bell {
    overlay: url("wolfquest:textures/gui/bell.svg");
}
```

There's nothing else to change. Lucide draws on 24 by 24 with a line that's `2` thick, so it matches your set. That's why it's worth choosing icons from a place like that.

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/03-downloaded-drawings-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/notes.css</code></summary>

```css
/* The notes app */

.page {
    width: 100%;
    height: 100%;
    padding: 0 24px 24px;
    gap: 12px;
    background: var(--surface-panel);
    color: var(--fg);
}

.toolbar {
    flex-direction: row;
    gap: 4px;
    padding: 8px 0;
}

.title {
    font-size: 32px;
    font-weight: bold;
}

.tool {
    width: 48px;
    height: 48px;
    border: none;
    border-radius: 8px;
    background: none;
    color: var(--fg);
}

.icon {
    width: 24px;
    height: 24px;
}

.save {
    overlay: url("wolfquest:textures/gui/save.svg");
}

.undo {
    overlay: url("wolfquest:textures/gui/undo.svg");
}

.search {
    overlay: url("wolfquest:textures/gui/search.svg");
}

.settings {
    overlay: url("wolfquest:textures/gui/settings.svg");
}

.tool:hover {
    background: #ffffff1f;
    color: var(--accent);
}

.liked .icon {
    color: #ff4d6d;
}

.liked path {
    fill: #ff4d6d;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/NotesPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class NotesPage extends UIElement {

    public NotesPage() {
        addClass("page");

        UIElement toolbar = new UIElement();
        toolbar.addClass("toolbar");
        toolbar.append(tool("save"), tool("undo"), tool("search"), tool("settings"), heart());

        UIText title = new UIText("Saturday");
        title.addClass("title");
        UIText note = new UIText("Mend the fence before the wolves notice. Then find out who keeps eating the pumpkins.");

        Checkbox light = new Checkbox("Light theme");
        light.attachListener(on -> setTheme(on ? "crystalgui:crystal-light" : "crystalgui:crystal-dark"));

        append(toolbar, title, note, light);
    }

    // A button with an empty element in it. The stylesheet gives that element its picture
    private Button tool(String name) {
        UIElement picture = new UIElement();
        picture.addClass("icon");
        picture.addClass(name);

        Button button = new Button();
        button.addClass("tool");
        button.append(picture);
        return button;
    }

    // The heart is on the page itself, so the stylesheet can reach its shapes
    private Button heart() {
        SvgElement picture = new SvgElement("wolfquest:textures/gui/heart.svg");
        picture.addClass("icon");

        Button button = new Button();
        button.addClass("tool");
        button.append(picture);
        button.onPressed.connect(() -> button.toggleClass("liked", !button.hasClass("liked")));
        return button;
    }
}
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/save.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24">
  <path fill="none" stroke="currentColor" stroke-width="2" d="M4 4 H16 L20 8 V20 H4 Z M8 4 V9 H15 V4 M8 20 V14 H16 V20"/>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/undo.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24">
  <path fill="none" stroke="currentColor" stroke-width="2" d="M8 5 L3.5 9.5 L8 14 M4 9.5 H14 A5.5 5.5 0 0 1 14 20.5 H9"/>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/search.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">
  <path style="fill:none; stroke:currentColor; stroke-width:43" d="M224 85 A139 139 0 1 0 224 363 A139 139 0 1 0 224 85 M331 331 L448 448"/>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/settings.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24">
  <style>
    .line { fill: none; stroke: currentColor; stroke-width: 2; }
  </style>
  <path class="line" d="M4 7 H6.4 M11.6 7 H20 M4 17 H12.4 M17.6 17 H20"/>
  <circle class="line" cx="9" cy="7" r="2.6"/>
  <circle class="line" cx="15" cy="17" r="2.6"/>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/heart.svg</code></summary>

```xml
<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="800" height="800" viewBox="0 0 24 24">
  <title>heart</title>
  <!-- Made with a drawing program -->
  <g transform="translate(12 6.4)">
    <path fill="none" stroke="currentColor" stroke-width="2" d="m0 14.1c-8-5.5-9.5-9.5-9.5-12.3a4.9 4.9 0 0 1 9.5-1.8a4.9 4.9 0 0 1 9.5 1.8c0 2.8-1.5 6.8-9.5 12.3z"/>
  </g>
</svg>
```

</details>

---

## You can now

- read a file that a drawing program made, and find the one thing in it that matters
- leave a colour open with `currentColor`, and fill it from CSS
- make icons from different places look like one set
- say when a picture is enough, and when you need the shapes

---

## Next

Your icons are all square. What happens when the space isn't? [Lesson 4, viewBox: fit a drawing into any space](04-viewbox.md) puts one map in three very different places.
