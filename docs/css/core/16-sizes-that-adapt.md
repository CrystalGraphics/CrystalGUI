---
title: Sizes that adapt to the text and the window
description: Make your quest board's buttons grow with their words and its heading grow with its window, without picking new pixels.
sidebar_position: 17
kind: lesson
---

# Sizes that adapt to the text and the window

<!-- remake: python tools/studio/studio.py take css/core/16-sizes-that-adapt -->

Every size on the [starter quest board](00-starter-quest-board.md) is in pixels. The **Accept** buttons are
`112px` wide and `40px` tall, and that fits their word nicely, today. Make the word bigger and the button stays exactly
the size it was. Make the window twice as wide and the heading stays exactly as small.

**CSS can work a size out from something else**: from how big the text is, or how wide the window is. In this lesson
you'll make the buttons fit their words at any size, and the heading grow and shrink as you drag the window, stopping
before it gets silly.

Here it is at the end, as the window is dragged narrow and then wide:

<img src="../../../images/css/core/16-sizes-that-adapt/finished.webp" alt="A clip of the Wolf quest window as its right edge is dragged in until the window is narrow, then out until it's wide, then back. The heading, Wolf quests, shrinks and grows with it, and stops at a smallest and a largest size. While the window is narrow, the quests don't fit and are cut off at the right" width="825">

The quests don't stack when it's narrow, so the second one is cut off. That's a different idea, *change the layout when there's
less room*, and it's all of [Lesson 17](17-media-and-container-queries.md). Here, watch the words.

**Get ready to:**

- size a button by its text, with `em`
- size a heading by the window, with `vw`
- give that size a smallest and a largest, with `clamp()`
- mix the two kinds of size in one sum, with `calc()`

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

You already talk like this. *Cut the shelf to 80 centimetres* is a fixed size. *Cut the shelf twice as long as a book*
is a size worked out from something else, and it's still right when the books turn out to be atlases.

`px` is the first kind. CSS has units of the second kind, and the only new question for each one is **measured against
what?**

| Unit | Measured against | So |
|---|---|---|
| `px` | nothing | `40px` is 40 pixels, always |
| `em` | the size of the element's own text | with `20px` text, `2em` is 40 pixels. With `30px` text, it's 60 |
| `vw` | the width of your app's window | in a window 800 pixels wide, `5vw` is 40 pixels. Drag it to 600 and it's 30 |

That's all three for this lesson.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **A fresh copy of [the starter quest board](00-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. You won't touch the Java.

---

## Fit a button to its word

### 1. Make the word too big

Let's cause the problem first, so you can watch the fix work. Find `.accept`, add this line above its closing `}`, and
save:

```css
    font-size: 40px;
```

**You should see:** *Accept* at double size, in a button that hasn't grown at all. The word doesn't fit, so it's cut
short, to *Acc…*.

<img src="../../../images/css/core/16-sizes-that-adapt/step-1.webp" alt="The bottom row of Feed the wolves up close. The Accept button is its usual size, and its word is too big for it, cut short to Acc…" width="268">

**If you don't:** check the line is in `.accept`, and not in `.accept:hover`, where it would only apply while you point.

### 2. Measure the button in letters

The button's size is in the same rule, as `width: 112px;` and `height: 40px;`. We want to say *about five and a half
letters wide and two tall, whatever size the letters are*. That's `em`. Change both lines:

```css
.accept {
    width: 5.6em;
    height: 2em;
    border: 1px solid #ffe08a;
    border-radius: 8px;
    background: #d9a93f;
    color: #2b1d0c;
    font-weight: bold;
    transition: background 0.2s ease-out;
    font-size: 40px;
}
```

Before you save, work one out. The text is `40px`. How tall is `2em`?

**You should see:** a big button, 224 pixels wide and 80 tall, with *Accept* sitting comfortably inside it. `2em` of
`40px` text is `80px`. The quests are too wide for the window now, so it scrolls sideways. Step 3 puts that right.

<img src="../../../images/css/core/16-sizes-that-adapt/step-2.webp" alt="The bottom row of Feed the wolves up close. The Accept button is twice as wide and twice as tall, and the big word fits inside it" width="319">

**If you don't:** check there's no space between the number and `em`. `2 em` is two words to CSS, and it skips the line.

### 3. Put the word back

Now delete the `font-size: 40px;` line, and save.

**You should see:** the buttons exactly as they were before you started the lesson. The board's text is `20px`, so
`5.6em` is `112px` and `2em` is `40px`: the same two numbers the starter had.

**If you don't:** check that only the `font-size` line is gone.

That's what `em` buys you. **The button is the same today, and it'll still fit on the day you change its text.**

---

## Fit the heading to the window

### 4. Size it by the window

*Wolf quests* is `32px`, in a window that players can drag to any size. Find `#heading`, and change its `font-size` to
this:

```css
#heading {
    color: #ffd257;
    font-size: 5vw;
    font-weight: bold;
}
```

`vw` is short for *viewport width*, and the **viewport** is the area your app is shown in: its window. `1vw` is a
hundredth of that width, so `5vw` is a twentieth.

Save, then drag the window's right edge: out as far as it goes, and then in until it's narrow.

**You should see:** the heading grows as the window gets wider and shrinks as it gets narrower, while you drag. Once the
window is narrower than the two quests side by side, about 690 pixels, they don't fit any more, and the window scrolls
sideways. That's a different problem, with a lesson of its own: [Lesson 17, Media and container queries: change styles to fit the space](17-media-and-container-queries.md).

<img src="../../../images/css/core/16-sizes-that-adapt/step-4.webp" alt="A clip of the Wolf quest window as it's dragged narrow and wide. The heading, Wolf quests, shrinks until it's smaller than the quest titles, and grows until it's enormous" width="825">

**If you don't:** check there's no space between `5` and `vw`. And make sure the line is in `quest.css`: a style set
from Java can't use `vw`.

### 5. Give it a floor and a ceiling

You'll have found both problems while dragging: in a narrow window the heading is smaller than the quests under it, and
in a wide one it's enormous. We want *a twentieth of the window, but never under 26 pixels or over 44*. CSS has a
function for that sentence:

```css
#heading {
    color: #ffd257;
    font-size: clamp(26px, 5vw, 44px);
    font-weight: bold;
}
```

**`clamp()` takes three sizes: the smallest, the one you want, the largest.** You get the middle one until it tries to
go past either end.

| The window is | `5vw` would be | So the heading is |
|---|---|---|
| 400 pixels wide | 20 pixels | `26px`, held up by the smallest |
| 800 pixels wide | 40 pixels | `40px`, the one you wanted |
| 1200 pixels wide | 60 pixels | `44px`, held down by the largest |

Save, and drag the window again.

**You should see:** the heading changes size in the middle of the drag, and stands still at both ends of it.

<img src="../../../images/css/core/16-sizes-that-adapt/step-5.webp" alt="A clip of the same drag with clamp(). The heading shrinks and grows in the middle of the drag, and stops changing near both ends" width="825">

**If you don't:** check the order inside the brackets, smallest first, and the two commas.

That heading now looks right in windows you've never seen. That's worth a lot.

---

## Add the two kinds together

### 6. Let the space around the board grow

One more. The board keeps `24px` of space between its contents and the window's edges. In a big window that looks
cramped. We'd like *some space that's always there, plus a bit more the wider the window is*.

That's a sum of the two kinds, pixels and window, and **`calc()` does sums**. In `.board`, change the padding:

```css
.board {
    padding: calc(8px + 2vw);
    gap: 12px;
    background: #140f0a;
    color: #f4e9d8;
}
```

Guess first: in a window 800 pixels wide, how much padding is that? Then save.

**You should see:** no change at all, if your window is still about its starting size. `2vw` of 800 is 16, and 8 more is
the `24px` it already had.

Now drag the window wider.

**You should see:** the space around the board opens up. At 1200 it's 32 pixels. The space is above and below the board
too, so if its bottom is cut off, make the window taller.

<img src="../../../images/css/core/16-sizes-that-adapt/step-6.webp" alt="A clip of the Wolf quest window as its right edge is dragged out and back. The space between the window's edges and the board's contents grows as the window widens" width="825">

**If you don't:** there has to be a space on both sides of the `+`. CSS needs them to tell a plus sign in a sum from the
plus in a number such as `+2`.

---

## Which one to use

For looking up later:

| You want a size that | Use | For example |
|---|---|---|
| never changes | `px` | a `1px` border |
| fits some text | `em` | a button, the padding in a badge |
| follows the window | `vw`, or `vh` for its height | a title, a banner |
| follows something, within limits | `clamp()` | a heading |
| is partly fixed and partly not | `calc()` | the space around a page |
| is a share of the element it's in | `%` | a progress bar |

[Units](../reference/values/units.md) has the rest, including `rem`, units that measure a panel instead of the window,
and the other sums CSS can do.

---

## Try it yourself

The progress bar in the status strip is `10px` tall. Make it **half as tall as its text size**, so that it would grow
with the text, and check that it looks the same as before.

<details>
<summary>The answer</summary>

In `.bar`, change the height:

```css
.bar {
    height: 0.5em;
    border: 1px solid #5c4526;
    border-radius: 5px;
    background: #2b2118;
}
```

The text size is `20px`, so half of it is the `10px` it already was. To undo it, put `10px` back.

</details>

---

## The finished files

The starter with every step of this lesson in it. Only `quest.css` changed.

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/quest.css</code></summary>

```css
/* The quest board's styles */

.board {
    padding: calc(8px + 2vw);
    gap: 12px;
    background: #140f0a;
    color: #f4e9d8;
}

#heading {
    color: #ffd257;
    font-size: clamp(26px, 5vw, 44px);
    font-weight: bold;
}

#quests {
    flex-direction: row;
    gap: 12px;
}

.title {
    color: #ffd257;
    font-size: 22px;
    font-weight: bold;
}

.panel {
    flex-grow: 1;
    padding: 16px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    gap: 10px;
    background: #2b2118;
}

.bottom {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 10px;
    border: 1px solid #5c4526;
    border-radius: 10px;
    background: #1b140e;
}

.item {
    width: 48px;
    height: 48px;
    padding: 7px;
    border: 1px solid #c9a15a;
    border-radius: 8px;
    background: #3d2e20;
}

.words {
    flex-grow: 1;
}

.reward-label {
    color: #b8a88f;
    font-size: 14px;
}

.item-name {
    color: #7be08a;
}

.accept {
    width: 5.6em;
    height: 2em;
    border: 1px solid #ffe08a;
    border-radius: 8px;
    background: #d9a93f;
    color: #2b1d0c;
    font-weight: bold;
    transition: background 0.2s ease-out;
}

.accept:hover {
    background: #f0c865;
}

.accept:active {
    background: #b8862b;
}

.accept:focus-visible {
    outline: 2px solid #f4e9d8;
    outline-offset: 2px;
}

.bottom:hover .item {
    border: 1px solid #ffe08a;
    background: #5a4430;
}

.options {
    flex-direction: row;
    align-items: center;
    gap: 16px;
}

.search {
    flex-grow: 1;
}

textfield {
    padding: 6px;
    border: 1px solid #5c4526;
    border-radius: 8px;
    background: #1b140e;
    color: #f4e9d8;
}

.status {
    gap: 8px;
    padding: 12px;
    border: 1px solid #5c4526;
    border-radius: 10px;
    background: #1b140e;
}

.status-row {
    flex-direction: row;
    align-items: center;
}

.status-label {
    flex-grow: 1;
    color: #b8a88f;
    font-size: 14px;
}

.count {
    color: #ffd257;
    font-size: 14px;
    font-weight: bold;
}

.bar {
    height: 10px;
    border: 1px solid #5c4526;
    border-radius: 5px;
    background: #2b2118;
}

.progress {
    width: 0%;
    height: 100%;
    border-radius: 5px;
    background: #ffd257;
    transition: width 0.5s ease-out;
}

.note {
    color: #b8a88f;
    font-size: 14px;
}
```

</details>

---

## You can now

- make an element fit its text with `em`
- make a size follow the window with `vw`, and keep it sensible with `clamp()`
- mix pixels and a window size in one `calc()`

---

## Next

Sizes can bend this far and no further. When a window gets really narrow, you don't want smaller quests, you want the
two quests one above the other. [Lesson 17, Media and container queries: change styles to fit the space](17-media-and-container-queries.md) does that, and does the same inside one quest when
that quest is narrow. You'll want a fresh copy of the starter for it.
