---
title: "View transitions: turn one view into another"
description: Press an album in a music library, and let its cover grow into the album's own page, from one line of Java and one name in CSS.
sidebar_position: 9
kind: lesson
---

# View transitions: turn one view into another

<!-- remake: python tools/studio/studio.py take css/animations/core/09-view-transitions -->

Press an album, and the whole window is different. Was that the right one? Where did the others go? For a moment, you have to look for where you are.

Now press this one:

<p><img src="../../../../images/css/animations/core/09-view-transitions/opening.webp" alt="A clip of a music library with six drawn album covers. The pointer presses one called Paper Lanterns. Its cover lifts out of the grid, grows and glides to the top left of a new page, while the other albums fade away and eight songs fade in beside it. A press on Back sends the cover home to its place in the grid" width="560"></p>

You never lose the cover, so you never lose your place. **You won't write that movement.** You'll only say that two covers are the same thing.

**Get ready to:**

- fade from any view to any other, with one line of Java
- let one thing fly from the old view to the new one
- make going back quicker than going in
- shuffle six covers without working out where any of them goes

---

## Where you'd use it

<p><img src="../../../../images/css/animations/core/09-view-transitions/uses.webp" alt="A clip of six small UIs whose small thing becomes a large one: a photo in a grid that fills its card, a day in a calendar that opens into its plan, a name in a list whose round picture grows on their own page, a hero in a menu who steps forward, a row in a table that opens into a form, and a room on a floor plan that fills the plan" width="866"></p>

---

## Before, and after

Suppose you photograph a room, move the furniture, and photograph it again from the same spot. Then somebody asks you for a film. You could make one. Look at both photos, find the chair in each, and slide it from the one place to the other.

**That's what a view transition does.** CrystalGUI photographs your window. Then it lets you change whatever you like. Then it looks at how it is now. For the chair, it needs a bit of help: a **name** that's the same in both.

<p><img src="../../../../images/css/animations/core/09-view-transitions/photos.webp" alt="Two pictures side by side. Before: a grid of six covers, five of them grey, and one of paper lanterns in colour. After: the album's page, all grey except the same cover, larger. A line with an arrow joins the two covers, and over it is the word cover" width="866"></p>

Everything that has no name fades from the first photo to the second.

---

## What you need

- **[Lesson 1: Transitions: glide from one look to another](01-transitions.md), read.** [Lesson 3](03-easing-and-springs.md)'s spring comes up once.
- **A fresh copy of [this lesson's mod](../../../../examples/css/animations/core/09-view-transitions/),** open in the game. Copy the whole folder to a new place, such as
  `my-music`, start the game from there, and open *My music* from the launcher.
- **Two of its files open in your editor:**
  - `src/main/java/com/example/mymod/MusicPage.java`, the page. You'll change three lines. Start the game again after each one.
  - `src/main/resources/assets/mymod/ui/styles/music.css`, the looks. A rule that isn't in the file yet goes at its end.

### What's in the mod

Six albums. Press one, and its page is there. Press **Back**, and you're back. **Sort by year** puts them in another order:

<p><img src="../../../../images/css/animations/core/09-view-transitions/start.webp" alt="The My music window, nearly black. Six square covers in two rows: Paper Lanterns, Low Tide, Night Bus, Northern Kitchen, Small Machines and A Year of Rain, each with who made it and a year. At the top right is a button, Sort by year" width="560"></p>

The page does it in the plainest way there is. **`showLibrary()`** takes everything out of the window, and puts the grid in. **`showAlbum(album)`** takes everything out, and puts one album in. They're different elements, and neither
method knows about the other.

---

## From one view to the other

### 1. Wrap the change

In `MusicPage.java`, find the line that shows an album:

```java
                showAlbum(album);
```

Put it inside this:

```java
                document().startViewTransition(() -> showAlbum(album));
```

- **`document()`** is everything in your app's window.
- **`startViewTransition(...)`** is *take a photo, do this, and go from the one to the other*.
- **`() -> showAlbum(album)`** is the *this*. It's your own line, just as it was. It's done as soon as the photo's been taken.

**You should see:** the library fades into the album.

<p><img src="../../../../images/css/animations/core/09-view-transitions/step-1.webp" alt="A clip of the music library. The pointer presses Paper Lanterns, and the grid fades out as the album's page fades in, in the same place" width="560"></p>

**If you don't:** start the game again. That's Java you've changed.

You could stop here. It takes a quarter of a second, it works for any change at all, and it's already kinder than a jump.

---

### 2. Give the cover a name

Now the cover should fly. It needs a name in the first photo, and the same name in the second. Every cover has the class `cover`, in the grid and on the album's page. So let's try the obvious thing. Put this at the end of `music.css`:

```css
.cover {
    view-transition-name: cover;
}
```

You make the name up. It could be `banana`. It only has to be the same.

**You should see:** something worse. It doesn't even fade any more. It jumps. **That's right,** and the log tells you why:

```text
view-transition-name 'cover' is on two elements at once
```

There are six covers in the grid. In the photo, which one is `cover`? CrystalGUI can't know, so it does your change and doesn't animate at all.

**If you don't:** if it still fades, look for a spelling mistake in `view-transition-name`.

**A name belongs to one element at a time.** Remember that jump. When you meet it in your own app, it's nearly always this. Take the rule out again.

---

### 3. Name only the one that was pressed

Who knows which album was pressed? Java does. The mod puts the class `last` on the cover you pressed, just before it changes the view. It puts it there again when you come back. And the cover on the album's page has the class `big`. So there's only ever one of each:

```css
.last, .big {
    view-transition-name: cover;
}
```

**You should see:** the cover flies to its place, and grows on the way. Everything else fades.

<p><img src="../../../../images/css/animations/core/09-view-transitions/step-3.webp" alt="A clip of the music library. The pointer presses Paper Lanterns, and its cover glides and grows from the grid to the top left of the album's page, while everything else fades" width="560"></p>

**If you don't:** if only the fade's there, the name isn't on both. Check both classes.

Look at what you didn't do. You didn't say where it starts, where it ends, how big it is, or how to get there. And they're **two different elements**. The one in the grid was thrown away.

---

### 4. Take your time

A quarter of a second is a bit short for such a long way. But what would you put a time on? The flight isn't an element of yours. CrystalGUI makes one for it, only while it's going on, and you can choose that one by its name:

```css
::view-transition-group(cover) {
    animation-duration: 0.5s;
    animation-timing-function: spring(0.2);
}
```

Read it as ***"the flight of `cover`: half a second, with a small bounce."***

**You should see:** the cover swings into its place, and settles.

<p><img src="../../../../images/css/animations/core/09-view-transitions/step-4.webp" alt="A clip of the music library. The cover glides from the grid to the album's page in half a second, goes a touch too far, and settles" width="560"></p>

**If you don't:** there are two colons at the start, and the name goes in the brackets.

---

## And back again

### 5. Go back, only faster

**Back** still jumps. It's the same line of Java, with the other method in it. Find it in `showAlbum`, and write it yourself before you look:

```java
        back.onPressed.connect(() -> document().startViewTransition(() -> showLibrary(), "back"));
```

There's one extra: the word **`"back"`** at the end. It's called a **type**, and you make it up as well. It lets your CSS tell this change from the other. Somebody who goes back has seen it all before, so it can be quick:

```css
:root:active-view-transition-type(back)::view-transition-group(cover) {
    animation-duration: 0.25s;
    animation-timing-function: ease-out;
}
```

It's long, so take it a piece at a time:

- **`:root`** is your app's `document`, which the window and everything in it are inside. A whole view changes, so the state is on that.
- **`:active-view-transition-type(back)`** is a state, like `:hover`. It's on *while a change of the type `back` is going on*.
- **`::view-transition-group(cover)`** you know.

**You should see:** the cover goes home, to exactly the place it came from, in half the time.

<p><img src="../../../../images/css/animations/core/09-view-transitions/step-5.webp" alt="A clip of the album's page. The pointer presses Back, and the cover shrinks and glides quickly back to its place in the grid, as the other albums fade in" width="560"></p>

**If you don't:** if it goes back slowly, the word in the Java and the word in the CSS aren't the same.

Why does it know the way? Because the grid gives the class `last` to the right cover. It's the same two photos, in the other order.

**That's the whole of it.** One line for each change, and one name for each thing that should fly.

---

## Sort them

### 6. Move all six at once

**Sort by year** changes the order, and that's another change you can wrap:

```java
        sort.onPressed.connect(() -> {
            forgetLast(grid);
            document().startViewTransition(() -> sort(grid, sort));
        });
```

**`forgetLast(grid)`** is in the file already. It takes the class `last` off again. If you'd opened an album before, its cover would still have the name `cover`, and fly off ahead of its own title.

Try it like that, and the two orders fade into each other. It's hard to follow. Each album should slide to its new place, and so each needs a name of its own. Do you have to make up six? No. Add this to `.tile`:

```css
    view-transition-name: match-element;
```

**`match-element`** means *this one goes with itself*. It works here because sorting doesn't make new tiles. They're the same six, in other places. *(In step 3, the grid's cover and the album's were two different elements. That's why they needed a name that you made up.)*

**You should see:** six albums trade places, all at once.

<p><img src="../../../../images/css/animations/core/09-view-transitions/step-6.webp" alt="A clip of the music library. The pointer presses Sort by year, and all six albums glide past each other to new places, from Northern Kitchen, 2009, to Night Bus, 2023. Another press puts them back" width="560"></p>

**If you don't:** if they fade, check that the class is `tile`, and not `title`.

Think about doing that by hand for a moment. Six covers, two rows, and every one goes somewhere else.

---

## If your app has a Navigator

An app with several pages changes them with its `Navigator`, not with a method of its own. Then you need no Java at all. This goes in the app's stylesheet, and every change of page is a view transition:

```css
@view-transition {
    navigation: auto;
}
```

You still give the names. [View transitions](../../reference/motion/view-transitions.md#view-transition) shows a whole one.

---

## A transition, or a view transition?

| Use | When |
|---|---|
| **a transition** | the same element gets a new look: a switch, a menu, a card that lifts |
| **`@starting-style` and `:state(exiting)`** | one element comes or goes, and the rest stays. That's [lesson 4](04-appear-and-leave.md) |
| **a view transition** | one *view* turns into another, or many things change places at once |

A view transition is a film of a moment. While it runs, people look at pictures of the two views, and a press already goes to the new one underneath. So keep it short, and don't use one for something that people do every second.

---

## Try it yourself

**Let the title fly as well.** On the tile it's small, under the cover, and on the album's page it's a heading.

You'll need the class of the title in the pressed tile. It comes straight after the cover in there. In CSS, *the element that comes straight after* is a `+`. The heading on the album's page is inside `.about`.

<details>
<summary>Show the answer</summary>

It's a second name, on one element in each view:

```css
.last + .title, .about .heading {
    view-transition-name: name;
}
```

<p><img src="../../../../images/css/animations/core/09-view-transitions/answer.webp" alt="A clip of the music library. The pointer presses Paper Lanterns, and both its cover and its title fly to the album's page, where the title becomes a large heading" width="560"></p>

Each name flies by itself. You could give this one a flight of its own too, with `::view-transition-group(name)`.

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in [the finished
mod](../../../../examples/css/animations/core/09-view-transitions-finished/).

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/music.css</code></summary>

```css
/* A music library. One view, and then another */

.page {
    width: 100%;
    height: 100%;
    background: #15131c;
    color: #ffffff;
}

.page * {
    font-size: 16px;
}

.bar {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
    height: 60px;
    padding: 0 24px;
}

.page button {
    height: 34px;
    padding: 0 18px;
    border: none;
    border-radius: 17px;
    background: #2e2a3b;
    color: #ffffff;
}

.heading {
    font-size: 24px;
    font-weight: bold;
}

.small {
    color: #9d97b3;
    font-size: 14px;
}

.grid {
    flex-direction: row;
    flex-wrap: wrap;
    gap: 18px 24px;
    padding: 0 24px;
}

.tile {
    width: 154px;
    gap: 3px;
    cursor: pointer;
    view-transition-name: match-element;
}

.title {
    margin-top: 6px;
    font-weight: bold;
}

.cover {
    width: 154px;
    height: 154px;
    border-radius: 12px;
}

.big {
    width: 220px;
    height: 220px;
}

.album {
    flex-direction: row;
    gap: 28px;
    padding: 6px 24px;
}

.about {
    width: 0;
    flex-grow: 1;
    gap: 4px;
}

.songs {
    margin-top: 14px;
}

.song {
    flex-direction: row;
    gap: 14px;
    align-items: center;
    height: 36px;
    border-bottom: 1px solid #2a2635;
}

.paper-lanterns {
    background: url("mymod:textures/gui/paper-lanterns.svg") center / cover;
}

.low-tide {
    background: url("mymod:textures/gui/low-tide.svg") center / cover;
}

.night-bus {
    background: url("mymod:textures/gui/night-bus.svg") center / cover;
}

.northern-kitchen {
    background: url("mymod:textures/gui/northern-kitchen.svg") center / cover;
}

.small-machines {
    background: url("mymod:textures/gui/small-machines.svg") center / cover;
}

.a-year-of-rain {
    background: url("mymod:textures/gui/a-year-of-rain.svg") center / cover;
}

.last, .big {
    view-transition-name: cover;
}

::view-transition-group(cover) {
    animation-duration: 0.5s;
    animation-timing-function: spring(0.2);
}

:root:active-view-transition-type(back)::view-transition-group(cover) {
    animation-duration: 0.25s;
    animation-timing-function: ease-out;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/MusicPage.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

import java.util.Arrays;

public final class MusicPage extends UIElement {

    private static final String[] SONGS = {"Harbour lights", "Two cups", "The long way home", "Kites",
            "Someone's birthday", "Paper boats", "Stay for one more", "Out like a lamp"};

    private final Album[] albums = Album.ALL.clone();
    /** The album that was opened last. */
    private Album last;
    private boolean byYear;

    public MusicPage() {
        addClass("page");
        showLibrary();
    }

    /** All six albums. The one you come back from has the class "last" on its cover. */
    private void showLibrary() {
        UIElement grid = box("grid");
        for (Album album : albums) {
            UIElement cover = box("cover " + album.cover);
            if (album == last) {
                cover.addClass("last");
            }
            UIElement tile = box("tile", cover, text("title", album.title), text("small", album.by + ", " + album.year));
            tile.onMouseDown.connect(press -> {
                markLast(grid, cover, album);
                document().startViewTransition(() -> showAlbum(album));
            });
            grid.append(tile);
        }

        Button sort = new Button(byYear ? "Sort by name" : "Sort by year");
        sort.onPressed.connect(() -> {
            forgetLast(grid);
            document().startViewTransition(() -> sort(grid, sort));
        });

        removeAll();
        append(box("bar", text("heading", "My music"), sort), grid);
    }

    /** One album, with its songs. */
    private void showAlbum(Album album) {
        Button back = new Button("Back");
        back.onPressed.connect(() -> document().startViewTransition(() -> showLibrary(), "back"));

        UIElement songs = box("songs");
        for (int i = 0; i < SONGS.length; i++) {
            songs.append(box("song", text("small", "" + (i + 1)), new UIText(SONGS[i])));
        }

        removeAll();
        append(box("bar", back),
                box("album", box("cover big " + album.cover),
                        box("about", text("heading", album.title), text("small", album.by + ", " + album.year), songs)));
    }

    /** Puts the albums in the other order. The tiles are the same elements, in new places. */
    private void sort(UIElement grid, Button sort) {
        byYear = !byYear;
        UIElement[] tiles = new UIElement[albums.length];
        for (int i = 0; i < tiles.length; i++) {
            tiles[i] = (UIElement) grid.children().get(i);
        }
        Album[] before = albums.clone();
        Arrays.sort(albums, (a, b) -> byYear ? a.year - b.year : a.title.compareTo(b.title));
        for (Album album : albums) {
            grid.append(tiles[Arrays.asList(before).indexOf(album)]);
        }
        sort.setText(byYear ? "Sort by name" : "Sort by year");
    }

    private void markLast(UIElement grid, UIElement cover, Album album) {
        forgetLast(grid);
        cover.addClass("last");
        last = album;
    }

    /** Takes the class "last" off the cover that has it. */
    private void forgetLast(UIElement grid) {
        last = null;
        for (Object tile : grid.children()) {
            ((UIElement) ((UIElement) tile).children().get(0)).removeClass("last");
        }
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }

    /** An element with these classes, with a space between them. */
    private static UIElement box(String names, UIElement... inside) {
        UIElement box = new UIElement();
        for (String name : names.split(" ")) {
            box.addClass(name);
        }
        box.append(inside);
        return box;
    }
}
```

</details>

---

## You can now

- turn any view into any other, with a fade
- let something fly from one to the other, by giving it a name
- find out why it jumped
- shuffle a whole list, and let everybody see who went where

---

## Next

You've had CSS do nearly everything so far. But CSS can't pause, and it can't rewind. In [Lesson 10: Control animations from Java: pause, rewind and hear the end](10-control-animations.md), you'll build a replay of a goal, with a bar that you can drag.

**There's another way:** [the cards guide](../guides/06-cards.md#a-card-that-comes-to-the-middle) flies a card to the middle by itself, so that it can lean on its way.
