---
title: Bring other stylesheets and pictures into your CSS, with @import and url()
description: Move your quest board's button styles into a file of their own, then draw a Minecraft bone on a quest panel.
sidebar_position: 17
kind: lesson
---

# Bring other stylesheets and pictures into your CSS, with @import and url()

<!-- remake: python tools/studio/studio.py take css/core/17-bring-in-other-stylesheets-and-pictures-with-import-and-url -->

The [starter quest board](00-get-the-starter-quest-board.md) has all its CSS in one file, `quest.css`, and that's fine
for a board. But say you build a shop next, and you want its buttons to be these same gold buttons. You could copy the
rules across. Then one day you make the gold a little darker, in one of the two files, and your shop and your board no
longer match.

**CSS can read another file.** In this lesson you'll move the button styles into a file of their own and have
`quest.css` read them in. Then you'll use the same idea on a picture, and finish with a bone from Minecraft drawn in the
corner of your quest panels.

Here's the board at the end of the lesson:

<img src="../../../images/css/core/17-bring-in-other-stylesheets-and-pictures-with-import-and-url/finished.webp" alt="The Wolf quest window at the end of the lesson. The Accept buttons are gold pills, wider than before, and a small pixelated bone sits in the top right corner of Feed the wolves" width="636">

**Get ready to:**

- split a stylesheet into two files with `@import`
- change a shared style in one place, and override it in another
- show a picture from a file with `url()`

---

## Pointing at a file

A recipe for a pie says *make the pastry on page 12*. It doesn't print the pastry recipe again. When you get to that
line, you turn to page 12, do what it says, and come back.

CSS has two ways of saying *it's over there*:

- **`@import`** is for more CSS: *read that stylesheet here, as if I'd typed it.*
- **`url()`** is for a file that a property needs, such as a picture: *the thing to draw is in that file.*

Both take the same kind of address. Here's one, in pieces:

```text
"wolfquest:ui/styles/buttons.css"
 └───┬───┘ └────────┬──────────┘
  whose it is    where it is, inside that mod's assets folder
```

`wolfquest` is your mod's id, so this is the file `src/main/resources/assets/wolfquest/ui/styles/buttons.css`. You've met
this shape already: it's how Minecraft names its own files.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **A fresh copy of [the starter quest board](00-get-the-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor, and the game's log where you can
  see it. You won't touch the Java.

---

## Give the buttons a file of their own

### 1. Move the rules out

First, the file to read. In the same folder as `quest.css`, make a new file called `buttons.css`. **Cut** the four rules
for the **Accept** button out of `quest.css`, from `.accept {` to the end of `.accept:focus-visible`, and paste them in:

```css
.accept {
    width: 112px;
    height: 40px;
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
```

Save both files.

**You should see:** the **Accept** buttons lose their gold, and go back to how CrystalGUI draws a button by default.
**That's right for now.** Your Java connects one stylesheet to the app, `quest.css`. A file sitting next to it isn't read
by anybody until something points at it.

<img src="../../../images/css/core/17-bring-in-other-stylesheets-and-pictures-with-import-and-url/step-1.webp" alt="The bottom row of Feed the wolves up close. The Accept button is plain: grey, with light grey letters and small round corners, and none of the gold" width="247">

**If you don't:** if the buttons are still gold, the rules are still in `quest.css`. You've copied them where this step
needs them cut.

### 2. Read them back in

Add this as the **very first line** of `quest.css`, above everything, and save:

```css
@import "wolfquest:ui/styles/buttons.css";

/* The quest board's styles */

.board {
    padding: 24px;
    gap: 12px;
    background: #140f0a;
    color: #f4e9d8;
}
```

Only the first line is new. The new word is `@import`. An **at-rule**, a line that starts with `@`, is an instruction about the stylesheet itself
instead of a style for some elements. This one says: *read `buttons.css`, and use its rules as if they were written
here.*

**You should see:** the buttons are gold again, exactly as they started.

**If you don't:** search the game's log for `@import`.

- **`no such file`** means the address is wrong. Check the file's name and folder against the line.
- **`it applies only before every other rule`** means there's a rule above your `@import`. Move the line to the top. CSS
  wants to know everything it's reading before it starts on your own rules.

### 3. Change the shared file

Here's what the split is for. Leave `quest.css` alone, and in `buttons.css` make the corners completely round. Change
one line in `.accept`:

```css
    border-radius: 20px;
```

Save `buttons.css`.

**You should see:** both buttons turn into pills, straight away. CrystalGUI knows `quest.css` read this file, so saving
either one updates the board. A shop that imported the same file would have pill buttons too.

<img src="../../../images/css/core/17-bring-in-other-stylesheets-and-pictures-with-import-and-url/step-3.webp" alt="The bottom row of Feed the wolves up close. The Accept button is gold again, and its ends are completely round, like a pill" width="259">

**If you don't:** check you changed the `border-radius` in `.accept`, in `buttons.css`.

### 4. Disagree with it, in your own file

A shared file won't always be right for one app. Suppose the board's buttons should be wider than everybody else's. Add
this to the **end** of `quest.css`:

```css
.accept {
    width: 150px;
}
```

Now two files set the width of the same button: `112px` over there, `150px` here. Guess which wins, then save.

**You should see:** wider buttons. **Imported rules count as if they were typed where the `@import` is,** and that's the
top of the file. So your rule is the lower of the two, and when two rules are otherwise even, the lower one wins.

<img src="../../../images/css/core/17-bring-in-other-stylesheets-and-pictures-with-import-and-url/step-4.webp" alt="The bottom row of Feed the wolves up close. The gold pill button is wider than before" width="259">

**If you don't:** check that the rule is in `quest.css` and not in `buttons.css`.

That's a shared stylesheet you can still argue with. You have the whole arrangement now.

---

## Point at a picture

### 5. Draw a bone on the panels

*Feed the wolves* could do with a bone. You don't need to draw one: Minecraft has one already, in the file
`textures/item/bone.png`, and Minecraft's own files belong to `minecraft`. So its address is
`minecraft:textures/item/bone.png`.

Add this to the end of `quest.css`:

```css
.panel {
    background-image: url("minecraft:textures/item/bone.png");
    background-repeat: no-repeat;
    background-position: right 12px top 12px;
    background-size: 32px 32px;
    image-rendering: pixelated;
}
```

The first line is the new idea: **`url()` wraps the address of a file, where a property needs one.** The other four say
what to do with the picture:

| Line | What it says |
|---|---|
| `background-repeat: no-repeat;` | draw it once. Otherwise it's tiled over the whole panel, like wallpaper |
| `background-position: right 12px top 12px;` | put it `12px` in from the right and `12px` down from the top |
| `background-size: 32px 32px;` | draw it 32 pixels wide and 32 tall. The file itself is only 16 |
| `image-rendering: pixelated;` | keep its pixels square while it's enlarged, instead of blurring them |

**You should see:** a bone in the top right corner of each quest panel, on the same brown as before.

<img src="../../../images/css/core/17-bring-in-other-stylesheets-and-pictures-with-import-and-url/step-5-missing.webp" alt="The two quest panels, each with a small square of purple and black checks in its top right corner where the bone should be" width="582">

<img src="../../../images/css/core/17-bring-in-other-stylesheets-and-pictures-with-import-and-url/step-5.webp" alt="The two quest panels, each with a small pixelated bone in its top right corner" width="582">

**If you don't:** a purple and black checkerboard is what a picture that can't be found looks like. Check the address,
letter by letter.

### 6. Give it to one quest

Both panels got a bone, because the rule is for `.panel`, and only one quest is about feeding anybody. The panels sit in
`#quests` in order, so change the selector to the first one:

```css
.panel:first-child {
    background-image: url("minecraft:textures/item/bone.png");
    background-repeat: no-repeat;
    background-position: right 12px top 12px;
    background-size: 32px 32px;
    image-rendering: pixelated;
}
```

**You should see:** a bone on *Feed the wolves*, and nothing new on *Find the lost wolf*.

<img src="../../../images/css/core/17-bring-in-other-stylesheets-and-pictures-with-import-and-url/step-6.webp" alt="The two quest panels. Feed the wolves has a bone in its top right corner, and Find the lost wolf has none" width="582">

**If you don't:** check there's no space before [:first-child](../reference/selectors/selectors.md#first-child-last-child-and-only-child).

That's a quest board built out of two files of yours and one of Minecraft's.

---

## Shorter addresses

For looking up later. An address without a mod's id in front **starts from the folder the stylesheet is in**. `quest.css`
is in `assets/wolfquest/ui/styles/`, so from there:

| You write | The file that's read |
|---|---|
| `"buttons.css"` | `assets/wolfquest/ui/styles/buttons.css`, next to it |
| `"shared/buttons.css"` | `assets/wolfquest/ui/styles/shared/buttons.css`, in a folder next to it |
| `"../../textures/gui/paw.png"` | `assets/wolfquest/textures/gui/paw.png`. Each `../` goes up one folder |

[url()](../reference/values/url.md) has the other kinds of address, such as a picture from a website, and
[@import](../reference/at-rules/import.md) has the rest of what an import can do.

---

## Try it yourself

Put an emerald in the top right corner of *Find the lost wolf*, the same size as the bone. Minecraft's emerald is in the
same folder as its bone, in a file called `emerald.png`.

One hint: you know the selector for the first panel. There's one very like it for the last.

<details>
<summary>The answer</summary>

Add this to the end of `quest.css`:

```css
.panel:last-child {
    background-image: url("minecraft:textures/item/emerald.png");
    background-repeat: no-repeat;
    background-position: right 12px top 12px;
    background-size: 32px 32px;
    image-rendering: pixelated;
}
```

To undo it, delete the rule.

</details>

---

## The finished files

The starter with every step of this lesson in it. There are two stylesheets now. The whole mod is in
[17-bring-in-other-stylesheets-and-pictures-with-import-and-url](../../../examples/css/core/17-bring-in-other-stylesheets-and-pictures-with-import-and-url/).

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/quest.css</code></summary>

```css
@import "wolfquest:ui/styles/buttons.css";

/* The quest board's styles */

.board {
    padding: 24px;
    gap: 12px;
    background: #140f0a;
    color: #f4e9d8;
}

#heading {
    color: #ffd257;
    font-size: 32px;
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

.accept {
    width: 150px;
}

.panel:first-child {
    background-image: url("minecraft:textures/item/bone.png");
    background-repeat: no-repeat;
    background-position: right 12px top 12px;
    background-size: 32px 32px;
    image-rendering: pixelated;
}
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/buttons.css</code></summary>

```css
.accept {
    width: 112px;
    height: 40px;
    border: 1px solid #ffe08a;
    border-radius: 20px;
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
```

</details>

---

## You can now

- keep styles that several apps share in one file, and read them in with `@import`
- override a shared style for one app, from that app's own stylesheet
- show a picture from your mod or from Minecraft with `url()`

---

## Next

You've brought rules and pictures in from other files. A font is a file too: [Lesson 18: Use your own fonts, with
@font-face](18-use-your-own-fonts-with-font-face.md) puts a medieval font on the board's heading, with a fallback in
case it's missing. As always, copy a fresh starter first.
