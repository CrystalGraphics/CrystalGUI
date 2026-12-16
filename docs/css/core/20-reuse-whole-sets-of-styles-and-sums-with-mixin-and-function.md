---
title: Reuse whole sets of styles and sums, with @mixin, @function and if()
description: Give the dark look on your quest board a name, make its spacing come from one sum, and choose a colour by the window's width.
sidebar_position: 20
kind: lesson
---

# Reuse whole sets of styles and sums, with @mixin, @function and if()

<!-- remake: python tools/studio/studio.py take css/core/20-reuse-whole-sets-of-styles-and-sums-with-mixin-and-function -->

Look at two rules in the [starter quest board](00-get-the-starter-quest-board.md)'s `quest.css`: `.bottom`, the dark row
at the bottom of each quest, and `.status`, the dark strip under them both. They have the same border, the same rounded
corners and the same background. That's three lines, typed twice, that have to be changed together forever.

A CSS variable can't help much, because this isn't one value. It's a little set of styles. **CSS can give a whole set a
name, and it can give a sum a name too.** In this lesson you'll do both, and finish with a line that picks between two
colours by itself.

Here's the board at the end, with all three in it:

<img src="../../../images/css/core/20-reuse-whole-sets-of-styles-and-sums-with-mixin-and-function/finished.webp" alt="The Wolf quest window at the end of the lesson. The quests have more room inside them than before, the rows inside them are dark with gold borders, and the strip with the progress bar is dark green with a gold border" width="636">

**Get ready to:**

- name a set of styles with `@mixin`, and use it with `@apply`
- give a mixin a part that can be different each time
- name a sum with `@function`
- choose between two values in one line, with `if()`

---

## Three things you might repeat

Picture ordering at a café:

- *"The usual."* That's a **set**: a flat white, oat milk, no sugar. You agreed what it means once, and now it's one word.
- *"Coffee for however many of us turn up."* That's a **sum**: the answer depends on a number you hand over.
- *"Tea if it's after six."* That's a **choice**: one of two things, depending on something true or not.

CSS has one tool for each: **`@mixin` for the set, `@function` for the sum and `if()` for the choice.** We'll take them
in that order.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished,** and enough of
  [Lesson 9: Use CSS variables to reuse colours and sizes](09-reuse-colours-and-sizes-with-variables.md) to read
  `var(--fill)`.
- **A fresh copy of [the starter quest board](00-get-the-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. You won't touch the Java.

---

## Name a set of styles

### 1. Give the dark look a name

The three lines both rules share are the border, the corners and the background. We'll write them once, and call them
*well*, because they make a sunken-looking patch. There are two edits, so make both before you save:

1. Add the `@mixin` at the **very top** of `quest.css`.
2. In `.bottom`, delete those same three lines and write `@apply --well;` in their place.

```css
@mixin --well {
    border: 1px solid #5c4526;
    border-radius: 10px;
    background: #1b140e;
}

.bottom {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 10px;
    @apply --well;
}
```

`@mixin` means *here's a set of styles with a name*, and a name you make up starts with two hyphens. It goes at the top
because CSS has to have read a mixin before anything uses it. `@apply --well;` means *put the lines from `--well` here*.

**You should see:** the board exactly as it was. **That's what you want.** You've moved three lines, and moving them
shouldn't show.

**If you don't:** if the rows at the bottom of the quests have lost their border and background, check that the
`@mixin` is above `.bottom` in the file, and that the two names match.

### 2. Change both at once

Do the same to `.status`. Then see what you've bought: in the mixin, at the top of the file, change the border's colour
from `#5c4526` to a gold, `#c9a15a`.

```css
@mixin --well {
    border: 1px solid #c9a15a;
    border-radius: 10px;
    background: #1b140e;
}

.status {
    gap: 8px;
    padding: 12px;
    @apply --well;
}
```

Save.

**You should see:** both rows and the status strip get gold borders, from that one edit.

<img src="../../../images/css/core/20-reuse-whole-sets-of-styles-and-sums-with-mixin-and-function/step-2.webp" alt="The Wolf quest window. The row inside each quest, and the strip with the progress bar, have the same dark background and a gold border" width="636">

**If you don't:** if only some of them changed, the others still have their own `border` line. A line of a rule's own,
below the `@apply`, beats the mixin's.

### 3. Let one of them be different

*The usual, but with ordinary milk.* The status strip would look good in a dark green, with everything else about it the
same. A mixin can leave a blank for that, called an **argument**: a name in brackets, with what to use when nobody fills
it in. Change the mixin, and fill the blank in for the status strip:

```css
@mixin --well(--fill: #1b140e) {
    border: 1px solid #c9a15a;
    border-radius: 10px;
    background: var(--fill);
}

.status {
    gap: 8px;
    padding: 12px;
    @apply --well(#1c2a17);
}
```

`--fill: #1b140e` says *there's a blank called `--fill`, and it's this brown unless you say otherwise*. Inside, the
background reads it with `var()`, like any variable. `@apply --well(#1c2a17);` fills it with a dark green.

`.bottom` still says `@apply --well;`, with no brackets. Before you save, guess what colour its rows will be.

**You should see:** the status strip turns dark green, and the two rows stay brown, because they took the default.

<img src="../../../images/css/core/20-reuse-whole-sets-of-styles-and-sums-with-mixin-and-function/step-3.webp" alt="The Wolf quest window. The strip with the progress bar is dark green now, and the rows inside the quests are still dark brown. All three have gold borders" width="636">

**If you don't:** check the colon in `--fill: #1b140e`. That's what makes it a default.

---

## Name a sum

### 4. Make the spacing come in steps

Designers often keep every gap and padding to multiples of one number, such as 4. The board nearly does already: `12px`
is three fours, and a quest's padding, `16px`, is four of them.

We'd like to write *four steps* and have CSS do the multiplying. That's a sum with a blank in it, which is a
**function**. Add the `@function` at the top of the file, under the mixin, and change the padding in `.panel` to use it:

```css
@function --space(--steps) {
    result: calc(var(--steps) * 4px);
}

.panel {
    flex-grow: 1;
    padding: --space(4);
    border: 2px solid #c9a15a;
    border-radius: 14px;
    gap: 10px;
    background: #2b2118;
}
```

Read the function as: *to work out `--space`, take the number of steps and multiply it by 4 pixels*. The line called
`result` is the answer. Then `--space(4)` goes where a value goes, and means *`--space`, with 4 steps*.

**You should see:** no change at all, because four steps of `4px` is the `16px` it had.

**If you don't:** if the quests' padding has vanished, CSS couldn't work the line out. Check there's no space between
`--space` and its opening bracket.

### 5. Turn it up

Change the `4` in the padding to a `6`, and save.

```css
@function --space(--steps) {
    result: calc(var(--steps) * 4px);
}

.panel {
    flex-grow: 1;
    padding: --space(6);
    border: 2px solid #c9a15a;
    border-radius: 14px;
    gap: 10px;
    background: #2b2118;
}
```

**You should see:** both quests get roomier, with `24px` between their borders and their contents. They're taller too,
so if the bottom of the board is cut off now, make the window taller.

<img src="../../../images/css/core/20-reuse-whole-sets-of-styles-and-sums-with-mixin-and-function/step-5.webp" alt="The board twice. With padding: --space(4), there's 16 pixels between each quest's border and its contents. With padding: --space(6), there's 24, and the quests are taller" width="880">

**If you don't:** check you changed the number inside the brackets, and not the `4px` in the function. That one would
change every place that uses it, which is its job on another day.

---

## Choose between two values

### 6. Pick a colour by the window

Last one. Suppose the heading should be gold when the window is roomy, and green when it's been dragged narrow. You could
write a whole `@media` block for that. For one value, `if()` fits on the line. In `#heading`, change the colour:

```css
#heading {
    color: if(media(width >= 760px): #ffd257; else: #7be08a);
    font-size: 32px;
    font-weight: bold;
}
```

It reads left to right: *if the window is 760 pixels wide or more, gold; otherwise, green.* A colon comes between a
condition and its value, and a semicolon between one choice and the next.

Save, then drag the window's right edge in a little, until it's about 740 pixels wide, and back out.

**You should see:** *Wolf quests* turns green as the window gets narrower than 760 pixels, and gold again on the way out.

<img src="../../../images/css/core/20-reuse-whole-sets-of-styles-and-sums-with-mixin-and-function/step-6.webp" alt="A clip of the Wolf quest window. Its right edge is dragged in a little and back out. While it's narrower than 760 pixels, the heading, Wolf quests, is green, and it's gold again once the window is wide" width="636">

**If you don't:** check both kinds of punctuation: `:` after the condition and after `else`, and `;` before `else`.

That's all three: a set, a sum and a choice, each written once.

---

## Which one to reach for

For looking up later:

| You keep writing | Reach for |
|---|---|
| the same colour or size | a variable, from [Lesson 9: Use CSS variables to reuse colours and sizes](09-reuse-colours-and-sizes-with-variables.md) |
| the same few lines together | `@mixin` and `@apply` |
| the same sum, with a different number in it | `@function` |
| one value or another, depending on the window or a variable | `if()` |
| many rules that change together when the window does | [@media](../reference/at-rules/media-and-container-queries.md#media) |

[@function, @mixin and if()](../reference/at-rules/functions-and-mixins.md) has the rest, including arguments that only
accept a colour or a length.

---

## Try it yourself

The search box has the same sunken look as the others, typed out again in the `textfield` rule, except that its corners
are `8px`. Make it use `--well`, and keep its `8px` corners.

One hint: a line of the rule's own, written after the `@apply`, wins.

<details>
<summary>The answer</summary>

```css
@mixin --well(--fill: #1b140e) {
    border: 1px solid #c9a15a;
    border-radius: 10px;
    background: var(--fill);
}

textfield {
    padding: 6px;
    color: #f4e9d8;
    @apply --well;
    border-radius: 8px;
}
```

Only the `textfield` rule changes. `border-radius` is below the `@apply`, so it beats the mixin's `10px`. To undo it, put the three original lines back in
place of the `@apply`.

</details>

---

## The finished files

The starter with every step of this lesson in it. Only `quest.css` changed.

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/quest.css</code></summary>

```css
@mixin --well(--fill: #1b140e) {
    border: 1px solid #c9a15a;
    border-radius: 10px;
    background: var(--fill);
}

@function --space(--steps) {
    result: calc(var(--steps) * 4px);
}

/* The quest board's styles */

.board {
    padding: 24px;
    gap: 12px;
    background: #140f0a;
    color: #f4e9d8;
}

#heading {
    color: if(media(width >= 760px): #ffd257; else: #7be08a);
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
    padding: --space(6);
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
    @apply --well;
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
    @apply --well(#1c2a17);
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

- name a set of styles and put it into any rule, with `@mixin` and `@apply`
- leave a blank in a mixin, with a default, and fill it in where you need to
- name a calculation with `@function` and use it as a value
- choose between two values in one line with `if()`

---

## Next

Every feature so far works in the CrystalGUI on your screen. [Lesson 21: Use a feature only where it works, with
@supports](21-use-a-feature-only-where-it-works-with-supports.md) is for the ones that might not work everywhere your
stylesheet goes: it gives the quests scooped corners where they can be drawn, and a plan for where they can't. Start it
from a fresh copy of the starter, as before.
