---
title: Sizes that adapt to the text and the window
description: Build a title screen that looks right in every window, with a title, a moon and buttons that grow and shrink as it's dragged.
sidebar_position: 17
kind: lesson
---

# Sizes that adapt to the text and the window

<!-- remake: python tools/studio/studio.py take css/core/16-sizes-that-adapt -->

This is your game's title screen. It's the first thing anybody sees, and it looks great on *your* computer. Then a friend opens
it in a little window beside their chat, and the title has snapped in half. Another friend has a screen the size of a
door, and your title is a tiny sign in the middle of a field.

You can't make a title screen for each of them. **But you can write sizes that work themselves out.** At the end of this lesson
one stylesheet fits every window there is, and you'll have tested it by grabbing the corner and pulling:

<img src="../../../images/css/core/16-sizes-that-adapt/finished.webp" alt="A clip of a title screen at night, with a big moon, WOLF QUEST in icy letters, and three buttons: Play, Options and Quit. The window is dragged wider and narrower. The moon, the letters and the buttons all grow and shrink with it, and a strip of news along the bottom always fits" width="860">

**Get ready to:**

- size a title and a moon by the window, with `vw`
- keep a size from getting silly, with `clamp()`
- size a button by its own words, with `em`
- mix two kinds of size in one sum, with `calc()` and `min()`

---

## Where you'd use it

Wherever you don't know how big something will be: a name that might be long, text a player has made bigger, a window they can
drag. Each of these is one rule, and it's right at every size:

<p><img src="../../../images/css/core/16-sizes-that-adapt/make.webp" alt="Four small game UIs. The same Buy button at three text sizes, each fitting its word. Three rows of hearts at three sizes. Two search bars of different widths, each filling what its button leaves. A tooltip in a wide panel and in a narrow one" width="880"></p>

- **`padding: 0.4em 1em`:** one button rule, at three text sizes.
- **`width: 1.1em`:** a space for a heart that's always as big as the heart.
- **`width: calc(100% - 70px)`:** all the room the button leaves, however wide the bar is.
- **`width: min(100%, 170px)`:** as wide as its panel, but never wider than looks good.

<details>
<summary>The CSS for these</summary>

**`padding: 0.4em 1em`**

```css
.col { gap: 12px; align-items: center; }
.s1 { font-size: 14px; }
.s2 { font-size: 22px; }
.s3 { font-size: 36px; }
.b {
    padding: 0.4em 1em;
    border-radius: 0.6em; background: #d9a93f;
}
.b text {
    color: #2b1d0c;
    font-size: inherit; font-weight: bold;
}
```

**`width: 1.1em`**

```css
.col { gap: 14px; align-items: center; }
.s1 .h { font-size: 18px; }
.s2 .h { font-size: 32px; }
.s3 .h { font-size: 50px; }
.hp { flex-direction: row; gap: 6px; }
.h {
    width: 1.1em; height: 1.1em;
    align-items: center; justify-content: center;
}
.h text { font-size: inherit; }
```

**`width: calc(100% - 70px)`**

```css
.col { gap: 18px; align-items: center; }
.bar {
    width: 250px;
    flex-direction: row; gap: 10px;
}
.small { width: 170px; }
.find {
    width: calc(100% - 70px); height: 46px;
    justify-content: center;
    padding: 0 14px;
    border-radius: 12px; background: #141a26;
}
.go {
    width: 60px; height: 46px;
    align-items: center; justify-content: center;
    border-radius: 12px; background: #3f6f8f;
}
.go text { font-size: 22px; }
```

**`width: min(100%, 170px)`**

```css
.col { gap: 16px; align-items: center; }
.panel {
    width: 250px;
    align-items: center;
    padding: 12px;
    border-radius: 14px; background: #1d2431;
}
.small { width: 120px; }
.tip {
    width: min(100%, 170px); height: 46px;
    align-items: center; justify-content: center;
    border-radius: 10px; background: #4b3a73;
}
```

</details>

---

## Sizes that are worked out

You already talk like this. *Cut the shelf to 80 centimetres* is a fixed size. *Cut the shelf twice as long as a book* is
a size worked out from something else, and it's still right when the books turn out to be atlases.

`px` is the first kind. CSS has units of the second kind, and the only new question for each one is **measured against what?**

| Unit | Measured against | So |
|---|---|---|
| `px` | nothing | `40px` is 40 pixels, always |
| `vw` | the width of your app's window | in a window 800 pixels wide, `10vw` is 80 pixels. Drag it to 400 and it's 40 |
| `em` | the size of the element's own text | with `20px` text, `2em` is 40 pixels. With `30px` text, it's 60 |

That's all three for this lesson.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **A fresh copy of [this lesson's mod](../../../examples/css/core/16-sizes-that-adapt/),** open in the game. This lesson leaves the quest
  board behind: its mod has an app of its own, called *Title*. Copy the whole folder to a new place, such as
  `wolfquest-sizes`, start the game from there, and open *Title* from the launcher.
- **`src/main/resources/assets/wolfquest/ui/styles/title.css`,** open in your editor. You won't touch the Java.

Each thing on the screen has a class with the name you'd expect: `moon`, `logo`, `tagline`, `news`, and `choice` for each of the
three buttons. Every size in `title.css` is in pixels.

<details>
<summary>The whole page, if you'd like to read it</summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class TitlePage extends UIElement {

    public TitlePage() {
        addClass("night");

        UIElement moon = new UIElement();
        moon.addClass("moon");

        UIElement news = new UIElement();
        news.addClass("news");
        news.append(text("news-text", "New: the frozen den is open"));

        append(moon, text("logo", "WOLF QUEST"), text("tagline", "The frozen den"),
                choice("Play"), choice("Options"), choice("Quit"), news);
    }

    private static Button choice(String words) {
        Button choice = new Button(words);
        choice.addClass("choice");
        return choice;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }
}
```

</details>

**Before you change anything, break it.** Open *Title*, take hold of the window's right edge, and drag it in, then out as far as
it goes:

<img src="../../../images/css/core/16-sizes-that-adapt/start.webp" alt="A clip of the title screen as it starts, being dragged. When the window is narrow, WOLF QUEST breaks into two lines and the news strip runs off the edges. When it's wide, the letters, the moon and the buttons stay small in the middle of an empty sky" width="860">

Keep doing that after every step. It's the best test there is.

---

## Measure by the window

### 1. A title that fills the sky

Let's say *the letters are an eighth of the window's width*. Windows come in hundredths here: `1vw` is one hundredth of the
width, so an eighth is about `12vw`. Change the size in `.logo`:

```css
.logo {
    font-size: 12vw; font-weight: bold;
    fill: linear-gradient(to bottom, #ffffff, #7cc7ff);
    text-shadow: 0 4px 0 #12365c;
}
```

`vw` is short for *viewport width*. The **viewport** is the space your app is shown in, which is its window.

**You should see:** drag the window, and **the title breathes with it**. It always fills the same share of the sky.

<img src="../../../images/css/core/16-sizes-that-adapt/step-1.webp" alt="A clip of the window being dragged narrow and wide. WOLF QUEST shrinks and grows with it, always filling most of the width" width="860">

**If you don't:** check there's no space between `12` and `vw`. And make sure the line is in `title.css`: a style set from Java
can't use `vw`.

### 2. A moon that does the same

`vw` isn't only for letters. Anything with a size can use it:

```css
.moon {
    position: absolute; top: 20px;
    z-index: -1;
    width: 44vw; height: 44vw;
    border-radius: 50%;
    background: radial-gradient(circle at 40% 30%, #5f9fd4, #2b5f92 70%);
    box-shadow: 0 0 70px #7cc7ff88;
}
```

The height is in `vw` too, though it's a height. **That's what keeps it round:** both sides are measured against the same thing.
(There's a `vh` for the window's height. With `44vh` here, you'd get an egg.)

**You should see:** a great big moon behind the title, always nearly half as wide as the sky.

<img src="../../../images/css/core/16-sizes-that-adapt/step-2.webp" alt="The title screen with a much bigger moon, round and glowing, behind the title and the buttons" width="620">

**If you don't:** if the moon has turned into an egg, one of its two sides is still in pixels.

### 3. Not too small, not too big

Now be mean to it. Drag the window in as narrow as it will go: the title is too small to be a title. Then drag it out to the
edge of your screen: the title has squashed everything else off the page.

What we really want is *an eighth of the window, but never under 40 pixels, and never over 96*. CSS has a function for exactly
that sentence:

```css
.logo {
    font-size: clamp(40px, 12vw, 96px); font-weight: bold;
    fill: linear-gradient(to bottom, #ffffff, #7cc7ff);
    text-shadow: 0 4px 0 #12365c;
}
```

**`clamp()` takes three sizes: the smallest, the one you want, and the largest.** You get the middle one until it tries to go
past either end.

| The window is | `12vw` would be | So the title is |
|---|---|---|
| 300 pixels wide | 36 pixels | `40px`, held up by the smallest |
| 700 pixels wide | 84 pixels | `84px`, the one you wanted |
| 1000 pixels wide | 120 pixels | `96px`, held down by the largest |

**You should see:** the title moves with the window through the middle of the drag, and stands still at both ends.

**If you don't:** check the order: smallest, wanted, largest. And check for two commas.

**That title now looks right in windows you've never seen.**

---

## Measure by the words

### 4. Let the buttons' words grow too

The title is enormous and the buttons still whisper. Give their words the same treatment:

```css
.choice {
    width: 84px; height: 28px;
    margin-top: 8px;
    border: 2px solid #7cc7ff;
    border-radius: 10px;
    background: #12365c;
    color: white;
    font-size: clamp(14px, 3.2vw, 26px); font-weight: bold;
}
```

Before you save, look at the first line of that rule, and guess what's about to go wrong.

**You should see:** big words, **squeezed into little buttons**. *Options* doesn't even fit. The words grew, and the buttons have
no idea.

<img src="../../../images/css/core/16-sizes-that-adapt/step-4.webp" alt="The three buttons up close. The words are big now, but the buttons are their old small size. Play only just fits, and Options is cut short" width="420">

**If you don't:** make the window wider. In a narrow one, the words are still small enough.

### 5. Cut each button to fit its words

`84px` was right for words of `14px`. What you *meant* was *about six letters wide and two tall, whatever size the letters
are*. That's `em`: **`1em` is the size of this element's own text.**

```css
.choice {
    width: 6em; height: 2em;
    margin-top: 0.4em;
    border: 2px solid #7cc7ff;
    border-radius: 0.5em;
    background: #12365c;
    color: white;
    font-size: clamp(14px, 3.2vw, 26px); font-weight: bold;
}
```

The corners and the gap above are in `em` as well, so the whole button keeps its shape. The border isn't. A thin line should
stay a thin line.

**You should see:** buttons that fit, at every size. Drag the window and they swell and shrink like one solid thing.

<img src="../../../images/css/core/16-sizes-that-adapt/step-5.webp" alt="A clip of the window being dragged narrow and wide. The buttons and their words grow and shrink together, and the words always fit" width="860">

**If you don't:** check for a space between a number and its `em`. `2 em` is two words to CSS, and it skips the line.

**This is the trick to take home.** Put a button's sizes in `em`, and from then on you only ever change *one* number, its
`font-size`.

### 6. Give the letters some weight

One more use for it. The title has a dark edge under it, `4px` deep, which makes the letters look thick. Under small
letters that's plenty. Under huge ones you can hardly see it. So measure the edge by the letters:

```css
.logo {
    font-size: clamp(40px, 12vw, 96px); font-weight: bold;
    fill: linear-gradient(to bottom, #ffffff, #7cc7ff);
    text-shadow: 0 0.1em 0 #12365c;
}
```

**You should see:** in a big window, letters like slabs of ice. In the smallest one, the same `4px` as before: a tenth of `40px`.

<img src="../../../images/css/core/16-sizes-that-adapt/step-6.webp" alt="The large WOLF QUEST twice. With 4px, the dark edge under the letters is thin. With 0.1em it's more than twice as deep, and the letters look like thick slabs" width="620">

**If you don't:** check that it's a dot in `0.1em`, and not a comma.

---

## Mix two kinds of size

### 7. A strip that's always nearly full width

The strip of news at the bottom is `480px` wide, so a narrow window cuts it off. We'd like it to be *the whole width, except for
a little gap at each side*.

*The whole width* is `100%`. The gap is `24px`, twice. They're two different kinds of size, and **`calc()` does sums with
both**:

```css
.news {
    position: absolute; bottom: 16px;
    width: calc(100% - 48px); height: 36px;
    align-items: center; justify-content: center;
    border-radius: 18px;
    background: #0a1730aa;
}
```

**You should see:** a strip that stretches with the window, and always stops `24px` from each edge.

<img src="../../../images/css/core/16-sizes-that-adapt/step-7.webp" alt="The title screen in a wide window. The strip of news runs along the whole bottom, with a small gap at each end" width="860">

**If you don't:** there has to be a space on each side of the `-`. Without them, CSS reads `-48px` as a number below zero.

### 8. But no wider than it needs

In a wide window that strip is a runway, with five words in the middle. So: *nearly the full width, **or** 460 pixels,
whichever is smaller*:

```css
.news {
    position: absolute; bottom: 16px;
    width: min(100% - 48px, 460px); height: 36px;
    align-items: center; justify-content: center;
    border-radius: 18px;
    background: #0a1730aa;
}
```

**`min()` gives you the smallest of the sizes in its brackets.** You can do sums inside it without another `calc()`. Work one
out: in a window 400 pixels wide, `100% - 48px` is 352, which is less than 460, so that's the one you get.

**You should see:** a neat strip in a wide window, and one that squeezes itself in when the window is narrow.

**If you don't:** if it's always the full width, you might have written `max()`, which does the opposite.

**Now give it one last, long drag, from one side of your screen to the other.** Nothing falls off, and nothing gets lost. That's
one stylesheet.

---

## Which one to use

For looking up later:

| You want a size that | Use | For example |
|---|---|---|
| never changes | `px` | a thin border |
| fits some text | `em` | a button, the padding in a badge |
| follows the window | `vw`, or `vh` for its height | a title, a moon |
| follows something, within limits | `clamp()` | a title |
| is partly fixed and partly not | `calc()` | the full width with a gap |
| is the smaller, or the larger, of two | `min()` or `max()` | a strip that isn't too wide |
| is a share of the element it's in | `%` | a progress bar |

[Units](../reference/values/units.md) has the rest, including `rem`, units that measure a panel instead of the window, and the
other sums CSS can do.

---

## Try it yourself

1. The tagline is still `20px` in every window. Make it **3% of the window's width**, but never under `14px` or over `32px`.
2. Make the **Quit** button smaller than the other two, with one line.

<details>
<summary>Answer: the tagline</summary>

```css
.tagline {
    margin-bottom: 14px;
    color: #cfe6ff;
    font-size: clamp(14px, 3vw, 32px);
}
```

**You should see:** the tagline keeps up with the title as you drag.

</details>

<details>
<summary>Answer: a smaller Quit</summary>

```css
.choice:nth-last-child(2) {
    font-size: 16px;
}
```

**You should see:** a little **Quit** button, with its corners, its gap and its shape all in proportion.

You only changed its text. Its width, height, corners and gap are in `em`, so they followed. **Quit** is the last but one element
in the Java, before the news, and that's what `:nth-last-child(2)` counts.

</details>

---

## The finished files

This lesson's mod with every step in it. Only `title.css` changed.

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/title.css</code></summary>

```css
/* A title screen where every size is in pixels */

.night {
    width: 100%; height: 100%;
    align-items: center; justify-content: center;
    overflow: hidden;
    isolation: isolate;
    padding-bottom: 50px;
    background: linear-gradient(to bottom, #0a1730, #2f6d9f);
}

.moon {
    position: absolute; top: 20px;
    z-index: -1;
    width: 44vw; height: 44vw;
    border-radius: 50%;
    background: radial-gradient(circle at 40% 30%, #5f9fd4, #2b5f92 70%);
    box-shadow: 0 0 70px #7cc7ff88;
}

.logo {
    font-size: clamp(40px, 12vw, 96px); font-weight: bold;
    fill: linear-gradient(to bottom, #ffffff, #7cc7ff);
    text-shadow: 0 0.1em 0 #12365c;
}

.tagline {
    margin-bottom: 14px;
    color: #cfe6ff;
    font-size: 20px;
}

.choice {
    width: 6em; height: 2em;
    margin-top: 0.4em;
    border: 2px solid #7cc7ff;
    border-radius: 0.5em;
    background: #12365c;
    color: white;
    font-size: clamp(14px, 3.2vw, 26px); font-weight: bold;
}

.choice:hover {
    background: #ffb938;
    color: #3b2300;
}

.news {
    position: absolute; bottom: 16px;
    width: min(100% - 48px, 460px); height: 36px;
    align-items: center; justify-content: center;
    border-radius: 18px;
    background: #0a1730aa;
}

.news-text {
    color: #cfe6ff;
    font-size: 16px;
}
```

</details>

---

## You can now

- make anything follow the window with `vw`
- keep it between two limits with `clamp()`
- build a button that fits its words at any size, with `em`
- mix pixels and percentages with `calc()`, `min()` and `max()`

---

## Next

Your screen can stretch and shrink now. But sometimes smaller isn't enough. When there's really no room, you want a different
layout: a column instead of a row, or the words gone and only the picture left. [Lesson 17, Media and container queries: change
styles to fit the space](17-media-and-container-queries.md) does that.
