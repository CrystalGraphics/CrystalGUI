---
title: Add icons
description: Add icons that stay sharp at any size and match your text's colour. Use CrystalGUI's icons, or draw your own.
sidebar_position: 5
kind: task
---

# Add icons

An **icon** is a small, simple drawing that stands for something, such as a bin for *delete* or a triangle for *play*.
CSS draws icons from **SVG files**. An SVG file doesn't store pixels, like a PNG picture does. It's a list of shapes to
draw, such as circles and lines, so the icon stays sharp at any size.

Use icons on buttons that don't have space for a word, or beside text so it stands out. An icon can also match the
colour of the text, so you don't need a new file for each colour. CrystalGUI comes with some icons, and you can add your
own.

In CSS, `icon(...)` chooses an icon by its name. In this guide, you'll use it with a property called **`overlay`**,
which draws an image in front of an element's contents.

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../CGUI_SETUP.md#one-version) if you haven't yet.
  You only need the *One version* section. [The CSS home page](../README.md) says which version of CrystalGUI these
  pages need.
- **The basics of CSS.** You'll use classes, ids, padding, states and a transition. If any of those are new,
  [Introduction to CSS](../introduction/1-introduction-to-css.md) covers them.

## The whole example

This makes a *Jukebox* window for the music disc *Cat*. It has a music note, which is an icon of your own, and two
buttons that use CrystalGUI's icons. The buttons only change the icons, so they don't play any music. **Do you already
have an app with a page that fills its window?** Use that app instead. Use the CSS below as a guide, and change its
classes and ids to match your own elements.

Put the styles in `src/main/resources/assets/mymod/ui/styles/jukebox.css`:

```css
.jukebox {
    width: 100%;
    height: 100%;
    padding: 24px;
    gap: 14px;
    align-items: center;
    color: #f4e9d8;
    background: #2b2118;
}

.jukebox .title {
    font-size: 28px;
}

.note {
    width: 72px;
    height: 72px;
    color: #ffd257;                        /* the icon is this colour too */
    overlay: icon("mymod:note");           /* your own icon */
}

.controls {
    flex-direction: row;
    gap: 12px;
}

.control {
    width: 56px;
    height: 56px;
    padding: 14px;
    border-radius: 28px;
    color: #f4e9d8;
    background: #4a3624;
    overlay-origin: content-box;           /* keeps the icon inside the padding */
    transition: color 0.2s;
}

.control:hover {
    color: #ffd257;                        /* changes the icon's colour */
}

#play {
    overlay: icon("crystalgui:play");      /* an icon that comes with CrystalGUI */
}

#play.playing {
    overlay: icon("crystalgui:pause");
}

#stop {
    overlay: icon("crystalgui:stop");
}
```

Put the music note in `src/main/resources/assets/mymod/ui/icons/note.svg`:

```xml
<svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="currentColor">
  <circle cx="8" cy="18" r="4"/>
  <rect x="10" y="3" width="2" height="15"/>
  <path d="M12 3 L19 7 V12 L12 8 Z"/>
</svg>
```

Put the page in `src/main/java/com/example/mymod/JukeboxPage.java`:

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.text.UIText;

public final class JukeboxPage extends UIElement {

    public JukeboxPage() {
        addClass("jukebox");

        UIElement note = new UIElement();        // an empty element for the music note
        note.addClass("note");

        UIText title = new UIText("Cat");
        title.addClass("title");

        Button play = new Button();              // a button with no text
        play.setId("play");
        play.addClass("control");
        Tooltip.attach(play, "Play or pause");   // says what the button does

        Button stop = new Button();
        stop.setId("stop");
        stop.addClass("control");
        Tooltip.attach(stop, "Stop");

        play.onPressed.connect(() -> play.toggleClass("playing", !play.hasClass("playing")));
        stop.onPressed.connect(() -> play.removeClass("playing"));

        UIElement controls = new UIElement();
        controls.addClass("controls");
        controls.append(play, stop);

        append(note, title, controls);
    }
}
```

Put the app in `src/main/java/com/example/mymod/JukeboxApp.java`:

```java
package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class JukeboxApp {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:jukebox")
            .title("Jukebox")
            .window(w -> w.size(360, 320))
            .sheet("mymod:jukebox")        // assets/mymod/ui/styles/jukebox.css
            .routes(r -> r.page("main", app -> new JukeboxPage()))
            .start("main")
            .build();

    private JukeboxApp() {
    }
}
```

List the app in `src/main/java/com/example/mymod/JukeboxPlugin.java`:

```java
package com.example.mymod;

import com.crystalgui.CrystalGuiPlugin;

public final class JukeboxPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(JukeboxApp.APP);
    }
}
```

Add this line to `src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`, so CrystalGUI can find
`JukeboxPlugin`. If your mod doesn't have that file yet, make it. If it does, keep the lines that are already in it:

```text
com.example.mymod.JukeboxPlugin
```

Start the game from your project, and open a world. Press **left Alt** to show CrystalGUI's desktop. On CrystalGUI's
taskbar, press **Start**, the button with a *C* and a gem on it. That opens the launcher, which lists the apps you can
open. Then choose **Jukebox**.

**You should see:** a gold music note above the word *Cat*, and two round brown buttons below it. One has a cream
triangle, and the other has a cream square. Point at either button. Its icon smoothly turns gold, and a tooltip says
what the button does. Press the triangle, and it becomes the two bars that mean *pause*. Press the square, and the
triangle comes back.

**If you don't:**

- **The window has no colours or icons:** look in the game's log for
  `StyleSheetRegistry: no stylesheet found for 'mymod:jukebox'`. If that message is there, check the CSS file's folders
  and name, then close the window and open it again.
- **Only the music note is missing:** look in the log for a message that starts with `mymod:jukebox` and has
  `icon("mymod:note")` in it. If it's there, CrystalGUI couldn't use your SVG file. Compare its folders, name and
  contents with the ones above. Then save `jukebox.css` again, so CrystalGUI tries again.
- **An icon doesn't turn gold when you point at it:** check that `.control:hover` sets `color`, not `background`.
- **The app isn't in the launcher:** check the file in `META-INF/services`. The file's name and the line you added have
  to match the ones above exactly. Then restart the game.

## How it works

### An icon's name comes from its file

`icon("mymod:note")` uses the name `mymod:note`, which has two parts. **The part before the colon is a folder in
`assets`. The part after it is the file's name, without `.svg`.** Between them, CrystalGUI always adds `ui/icons`:

| You write | CrystalGUI looks for |
|---|---|
| `icon("mymod:note")` | `assets/mymod/ui/icons/note.svg` |
| `icon("mymod:music/note")` | `assets/mymod/ui/icons/music/note.svg` |
| `icon("crystalgui:play")` | `assets/crystalgui/ui/icons/play.svg` |

### The overlay draws the icon

`overlay` draws its image in front of an element's contents, so it would cover any text there. That's why the elements
with icons are empty in this example. The music note is on a plain `UIElement`, and the buttons have no text. **An icon
never stretches.** It's as big as it can be without changing its shape, and goes in the middle.

`overlay-origin` chooses how much of the element the overlay can use. Normally, that's the whole element, so the note
fits inside all of its `72px`. With `content-box`, the icon stays inside the padding. Each button is `56px` wide, with
`14px` of padding on each side, so its icon has `28px`. Without `content-box`, each icon would have all `56px`.

[`overlay`](../reference/overlays-and-masks.md#overlay) has the rest of the properties for changing an overlay's size
and position.

### The icon matches the text's colour

In `note.svg`, `fill="currentColor"` fills the shapes with the element's text colour, which CSS sets with `color`. The
`.note` rule sets `color` to gold, so the note is gold. CrystalGUI's play, pause and stop icons also use `currentColor`.
**So `.control:hover` can change an icon's colour without another file**, and the `transition` makes that change smooth.

> [!WARNING]
> **Use `overlay` for an icon that should match the text's colour, not `background`.** At the moment, parts of a
> background icon that use `currentColor` are white, whatever `color` is. [Put a big icon behind the
> text](#put-a-big-icon-behind-the-text) shows how to change them.

### Java changes the class, and CSS changes the icon

The Java never says which icon to use. It only adds or removes the class `playing`. `toggleClass(...)` adds the class if
its second value is true, and removes it if it's false. Here, `!play.hasClass("playing")` is only true when the button
doesn't have the class yet. **So the first press adds the class, the next one removes it, and so on.** CSS then chooses
the icon:

- **`#play`** always chooses the button, and uses the triangle.
- **`#play.playing`** only chooses the button while it has the class `playing`. It's more specific, so its pause icon
  wins.

Pressing the square button removes `playing`, so the triangle comes back.

**Buttons with only an icon need a tooltip,** because some players won't know what every icon means.
`Tooltip.attach(...)` shows that text when players point at the button.

### An SVG file is a list of shapes

Your `note.svg` draws three shapes on a grid that's `24` units wide and `24` tall. `viewBox="0 0 24 24"` sets up that
grid, and `0, 0` is its top-left corner. CrystalGUI makes the whole grid bigger or smaller to fit the element:

| In the file | What it draws |
|---|---|
| `<circle cx="8" cy="18" r="4"/>` | the round part. Its middle is at `8, 18`. `r` is its radius, which is the distance from its middle to its edge |
| `<rect x="10" y="3" width="2" height="15"/>` | the stem, a thin rectangle. Its top-left corner is at `10, 3` |
| `<path d="M12 3 L19 7 V12 L12 8 Z"/>` | the flag. `M` starts at `12, 3`, then `L` draws a line to `19, 7`. `V` draws a line straight down to `12`, and the next `L` goes to `12, 8`. `Z` goes back to the start |

`width="16"` and `height="16"` are the icon's own size in pixels. CrystalGUI doesn't use that size here, because the
icon fits the element instead. Drawing apps such as Inkscape and Figma can also save SVG files, so you don't have to
write one by hand.

### More icons come with CrystalGUI

Each of these goes in `icon(...)` in the same way, such as `overlay: icon("crystalgui:trash")`:

| Name | What it looks like | Its colour |
|---|---|---|
| `crystalgui:play` | a triangle that points right | the element's `color` |
| `crystalgui:pause` | two upright bars | the element's `color` |
| `crystalgui:stop` | a square | the element's `color` |
| `crystalgui:repeat` | two arrows in a loop | the element's `color` |
| `crystalgui:rotate-ccw` | an arrow that curves anticlockwise | the element's `color` |
| `crystalgui:trash` | a bin | the element's `color` |
| `crystalgui:x` | an X | the element's `color` |
| `crystalgui:general/action/add` | a plus sign | the element's `color` |
| `crystalgui:general/show` | an eye | the element's `color` |
| `crystalgui:general/hide` | an eye with a line through it | the element's `color` |
| `crystalgui:general/warningDialog` | a triangle with an exclamation mark | the triangle is the element's `color`, and the exclamation mark is white |
| `crystalgui:general/informationDialog` | a circle with an *i* | the circle is the element's `color`, and the *i* is white |
| `crystalgui:general/search/search` | a magnifying glass | its own grey |
| `crystalgui:general/greenCheckmark` | a tick | its own green |

**To find the rest,** open CrystalGUI's jar as a ZIP file, and look in `assets/crystalgui/ui/icons`. An icon's name is
`crystalgui:`, then its folders inside `icons`, then its file's name without `.svg`. For example,
`icons/general/show.svg` is `crystalgui:general/show`. If there are two files with the same name and one ends in
`_dark`, leave out `_dark`. CrystalGUI chooses between them.

## Variations

Each variation starts from the example above, so undo each one before you try the next. If you already have a rule with
the same selector, add the new lines to it, and replace any that set the same property. Otherwise, put the new rule at
the end of `jukebox.css`. Saving that file changes the open window straight away. If you change any Java, restart the
game.

**If you change an SVG file,** the icon doesn't change when you save it. To see the change, hold **F3** and press **T**
while there are no menus or windows open.

### Give one icon its own colour

To stop an icon matching the text's colour, put a colour after its name:

```css
#stop {
    overlay: icon("crystalgui:stop", tomato);
}
```

The square is always orange-red, even when players point at it. The triangle still turns gold.

### Use more than one colour

Parts of an icon can have colours of their own. In `note.svg`, give the flag a `fill`:

```xml
  <path d="M12 3 L19 7 V12 L12 8 Z" fill="tomato"/>
```

The flag is orange-red, and the rest of the note still matches `color`. To draw the whole icon in one colour again, add
`monochrome`:

```css
.note {
    overlay: icon("mymod:note", monochrome);
}
```

Now the flag is gold too, because it matches `color`. `monochrome` ignores the colours in the file. It's useful for
making an icon with lots of colours look plain, such as when players can't use a button.

### Put an icon beside a button's text

A button can have an icon and a word. In `JukeboxPage.java`, change `new Button()` to `new Button("Stop")` on the line
for `stop`. Then change the CSS:

```css
#stop {
    width: 130px;
    overlay: none;
}

#stop::part(label) {
    padding-left: 34px;
    overlay: icon("crystalgui:stop");
    overlay-size: contain;
    overlay-position: left;
}
```

`overlay: none` removes the big icon from the middle of the button. `::part(label)` chooses the button's word, and its
`padding-left` makes space for the icon. `overlay-size: contain` makes the icon as tall as the word, and
`overlay-position: left` puts it on the left. The icon and the word stay in the middle of the button together. [Use
::part() to style the parts of an element, such as a slider's handle](../core/09-style-element-parts-with-part.md)
explains `::part()`.

### Use a ready-made shape

CrystalGUI also has some simple shapes that don't need a file. They match `color` in an overlay too:

```css
#play {
    overlay: shape("triangle-right");
}
```

The triangle turns gold when players point at it, like the icon did. The
[`shape()`](../reference/backgrounds-and-images.md#shape) entry lists all 16 shapes.

### Put a big icon behind the text

An overlay goes in front of an element's contents. To put an icon **behind** them instead, use `background`:

```css
.jukebox {
    background: icon("mymod:note") #2b2118;
    background-tint: #3a2c20;
}
```

A big note, slightly lighter than the background, is behind everything else on the page. At the moment, a background
icon doesn't use `color`. Parts that use `currentColor` take the colour from `background-tint`, or they're white if you
don't set one. Put `background-tint` below `background`, because `background` changes the tint back to white.

### Draw a different version for dark themes

If your app's background changes with the player's theme, one icon might be hard to see on some backgrounds. You can
draw a second version, and give it the same name with `_dark` at the end:

- `src/main/resources/assets/mymod/ui/icons/note.svg` is for light themes.
- `src/main/resources/assets/mymod/ui/icons/note_dark.svg` is for dark themes.

Your CSS still says `icon("mymod:note")`. **After you add the `_dark` file, restart the game.** At the moment, pressing
**F3+T** isn't always enough. An icon that's already been drawn keeps its old file, unless an SVG file that the game has
loaded has changed too.

### Use an icon from somewhere else

You can use an SVG file that you've downloaded or drawn in another app. Check its licence first, to make sure you can
use it in your mod. Then open the file in a text editor, and check these:

- **Colours:** for parts that should match `color`, change `fill` or `stroke` to `currentColor`. `fill` is the colour
  inside a shape, and `stroke` is the colour of a line. Leave `fill="none"` alone, because it keeps the inside empty.
- **Styles:** at the moment, CrystalGUI can't use a file with a `<style>` element, or with `class="..."` in it. It skips
  the CSS line that uses the file, and the log has a message that starts with `[svg]` and says what's wrong. Set the
  colours on the shapes instead. In Illustrator's SVG export, set *Styling* to *Presentation Attributes*.
- **What it can't draw:** at the moment, CrystalGUI doesn't draw text, masks, patterns or dashed lines, and it ignores
  clipping. The only filter it can draw is a drop shadow. Turn text into shapes before you save the file. Most drawing
  apps call this *convert to paths* or *outline text*.

## Related guides

- [Backgrounds and images](../reference/backgrounds-and-images.md#icon) has every value for `icon()` and `shape()`.
- [Use overlays and masks to draw over elements or cut them into
  shapes](draw-and-cut-shapes-with-overlays-and-masks.md) shows other ways to use overlays.
- [Use images and Minecraft's sprites](images-and-sprites.md) shows how to use pictures instead, such as Minecraft's
  own.
- [Use states to style elements when they're hovered, pressed or
  disabled](../core/06-style-hovered-pressed-and-disabled-states.md) has more states that can change an icon.
- [Use transitions to make style changes smooth](smooth-style-changes-with-transitions.md) shows how to make other
  changes smooth.
