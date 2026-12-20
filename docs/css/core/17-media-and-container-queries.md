---
title: "Media and container queries: change styles to fit the space"
description: Stack your board's quests when the window is narrow, and stack a quest's reward and button when that quest is narrow.
sidebar_position: 18
kind: lesson
---

# Media and container queries: change styles to fit the space

<!-- remake: python tools/studio/studio.py take css/core/17-media-and-container-queries -->

Open the [starter quest board](00-starter-quest-board.md) and drag its window narrower. The two quests stay side by side
whatever you do. First the emerald, the words and the button in each one are squeezed together. Then the second quest runs
off the edge, and you have to scroll sideways to accept it. Nobody would design it like that. At that width you'd put one
quest above the other.

**CSS can hold rules back until a size is right.** In this lesson you'll make the quests stack when the window gets
narrow. Then you'll hit the case where the window's width is the wrong thing to ask about, and fix that by asking the
quest how wide *it* is.

Here's the same board at the end of the lesson, in a wide window and a narrow one:

<img src="../../../images/css/core/17-media-and-container-queries/finished.webp" alt="The Wolf quest window twice at the end of the lesson. 800 pixels wide, the two quests sit side by side. 560 pixels wide, the second quest is below the first and each fills the width, with its emerald, words and button still in a row" width="880">

**Get ready to:**

- use rules only while the window is narrow, with `@media`
- use rules only while the window is short
- mark a panel to be measured, and use rules only while it's narrow, with `@container`
- ask other questions in the same way, such as whether a feature works or which page is showing

---

## Where you'd use it

In anything that's shown in more than one place. Each of these has the same piece of UI twice, with the same Java and the same
rules, once where there's plenty of room and once where there isn't:

<p><img src="../../../images/css/core/17-media-and-container-queries/make.webp" alt="Four small game UIs, each shown wide and narrow. A player card goes from a row to a column. A toolbar loses its words and keeps its icons. A shop goes from four across to two. A health bar drops its name" width="880"></p>

- **A player card:** a row when there's room, a column when there isn't.
- **A toolbar:** icons with words, then only the icons.
- **A shop:** four across, then two.
- **A health bar:** its name goes before the bar does.

<details>
<summary>The CSS for these</summary>

**A player card**

```css
.col { gap: 12px; align-items: center; }
.spot { container-type: inline-size; }
.wide { width: 240px; }
.thin { width: 96px; }
.me {
    flex-direction: row; align-items: center; gap: 12px;
    padding: 8px 12px;
    border-radius: 14px; background: #1d2431;
}
.face { font-size: 34px; }
.n { font-size: 19px; font-weight: bold; }
@container (max-width: 150px) {
.me { flex-direction: column; gap: 0; }
}
```

**A toolbar**

```css
.col { gap: 24px; align-items: center; }
.spot { container-type: inline-size; }
.wide { width: 240px; }
.thin { width: 120px; }
.bar {
    flex-direction: row; justify-content: center; gap: 8px;
    padding: 8px;
    border-radius: 16px; background: #1d2431;
}
.b {
    height: 44px;
    flex-direction: row; align-items: center; gap: 6px;
    padding: 0 10px;
    border-radius: 10px; background: #3f6f8f;
}
.b text { font-size: 21px; }
@container (max-width: 180px) {
.w { display: none; }
}
```

**A shop**

```css
.col { gap: 12px; align-items: center; }
.spot { container-type: inline-size; }
.wide { width: 240px; }
.thin { width: 116px; }
.shop {
    display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px;
}
.s {
    height: 54px;
    align-items: center; justify-content: center;
    border-radius: 12px; background: #1d2431;
}
.s text { font-size: 28px; }
@container (max-width: 150px) {
.shop { grid-template-columns: repeat(2, 1fr); }
}
```

**A health bar**

```css
.col { gap: 26px; align-items: center; }
.spot { container-type: inline-size; }
.wide { width: 250px; }
.thin { width: 110px; }
.hp {
    flex-direction: row; align-items: center; gap: 12px;
    padding: 10px;
    border-radius: 14px; background: #1d2431;
}
.n { font-size: 18px; font-weight: bold; }
.bar {
    height: 22px;
    flex-grow: 1;
    padding: 4px;
    border-radius: 11px; background: #0f141d;
}
.fill {
    width: 70%; height: 14px;
    border-radius: 7px; background: #e05252;
}
@container (max-width: 180px) {
.n { display: none; }
}
```

</details>

---

## Rules with an "only while"

You follow instructions like this all day: *walk the dog, and take an umbrella if it's raining.* The part about the
umbrella is always on the list. It's only followed while something is true.

A **query** is that in CSS. It has a condition in brackets, and ordinary rules inside its braces:

```text
@media (max-width: 700px) {          while the window is 700 pixels wide or less,
    #quests {
        flex-direction: column;      use this rule
    }
}
```

Outside the condition, it's as if the rules weren't in the file. CrystalGUI checks again as the window changes, so they
switch on and off while you drag.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** It teaches rows and columns with
  [flex-direction](../reference/layout/basics/flexbox.md#flex-direction).
- **A fresh copy of [the starter quest board](00-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. You won't touch the Java.

---

## Ask about the window

### 1. Stack the quests

The starter puts the quests side by side with one line, `flex-direction: row;` on `#quests`. We want `column` instead,
but only when there isn't room for a row. Add this to the **end** of `quest.css`:

```css
@media (max-width: 700px) {
    #quests {
        flex-direction: column;
    }
}
```

`@media` asks about **your app's window**, and `max-width: 700px` reads as *while its width is 700 pixels at most*.
Why 700? The two quests need about 690 pixels side by side. Any narrower and the second one is cut off, and the window
scrolls sideways to reach it, so we stack them just before that. Inside is a rule like any other. It goes at the end of the file because it has to beat the starter's `#quests` rule, and
the two have the same selector, so the lower one wins.

Save. The window starts 800 pixels wide, so before you touch it, guess what you'll see. Then drag the window's right
edge inwards, slowly, and back out. Make the window taller if the bottom of the board is cut off.

**You should see:** no change when you save, because the condition isn't true yet. As you drag inwards, at some point the
second quest drops below the first, and both take the full width. Drag back out and they're side by side again.

<img src="../../../images/css/core/17-media-and-container-queries/step-1.webp" alt="A clip of the Wolf quest window as its right edge is dragged in and back out. Once the window is narrow, the second quest drops below the first and both fill the width. Dragged back out, they're side by side again" width="636">

**If you don't:** check that the rule for `#quests` is inside both sets of braces, and that the query is below the
starter's `#quests` rule.

That's a layout that rearranges itself, from five lines.

### 2. Drop what there's no room for

The same question works for height. In a short window, *New quests arrive every morning.* is the least useful thing on
the board, and it's taking space from the quests. Add:

```css
@media (max-height: 420px) {
    .note {
        display: none;
    }
}
```

`display: none` takes an element off the screen, along with the space it used. Save, then drag the window's bottom edge
up, and down again.

**You should see:** the note disappears partway up, once the window is 420 pixels tall or less, and comes back as you
drag down. Just before it goes, the board is a little taller than the window, so the window scrolls for a moment.

<img src="../../../images/css/core/17-media-and-container-queries/step-2.webp" alt="A clip of the Wolf quest window as its bottom edge is dragged up and back down. Partway up, the note at the bottom disappears, and it comes back as the window grows again" width="636">

**If you don't:** check it says `max-height`. With `max-width`, the note would go when the window got narrow.

---

## Ask about a panel

### 3. Find where the window is the wrong question

Make the window about 720 pixels wide: narrower than it started, but wide enough that the quests are still side by side.
Look at the bottom row of each one.

The emerald and the **Accept** button have taken nearly all of it, and *Reward* and *Emeralds* are squeezed in between.
That row would look better stacked too. So you might reach for `@media (max-width: 760px)`.

Now drag the window in past 700, where the quests stack. **Each quest is suddenly the full width of the window, and its
row has all the room it could want.** A rule that stacked the row below 760 would still be stacking it here, for no
reason.

There's nothing to type in this step. **The row doesn't care how wide the window is. It cares how wide its quest is.**

**You should see:** a cramped row at about 720, and a roomy one at about 680, in a *narrower* window.

<img src="../../../images/css/core/17-media-and-container-queries/step-3.webp" alt="The Wolf quest window twice. 720 pixels wide, the quests are side by side, and the emerald, the words and the button are squeezed together in each quest's row. 680 pixels wide, the quests are stacked, and each row has plenty of room" width="880">

**If you don't:** if the quests never stack, finish step 1 first.

### 4. Mark the panel to measure

So we'll ask the quest. That takes two parts, and the first is saying which element is to be measured. Find `.panel`, and
add one line above its closing `}`:

```css
.panel {
    flex-grow: 1;
    padding: 16px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    gap: 10px;
    background: #2b2118;
    container-type: inline-size;
}
```

A **container** here is an element that rules can ask the size of. `inline-size` is CSS's name for the size in the
direction text runs, so this says *let rules ask how wide a panel is*.

**You should see:** no change. You've made it possible to ask, and nobody has asked yet.

**If you don't:** if the quests change width, check that you added only that one line.

### 5. Ask it

Now the query. It looks like the one in step 1, with `@container` in place of `@media`. Add it to the end of the file:

```css
@container (max-width: 300px) {
    .bottom {
        flex-direction: column;
    }
}
```

For each `.bottom`, CSS looks outwards for the nearest container, finds the quest panel it's in, and asks how wide
**that** is, inside its border and padding.

Save, then drag the window in from 800, past 720, to below 700.

**You should see:** at 800, the rows are as they started. At about 720, the emerald, the words and the button stack up in
each quest. Past 700, the quests stack, each becomes wide, **and the rows go back to being rows.**

<img src="../../../images/css/core/17-media-and-container-queries/step-5.webp" alt="A clip of the Wolf quest window as it's dragged narrower. At about 720, the emerald, the words and the button stack up inside each quest. Narrower than 700, the quests stack, each one fills the width, and the rows are rows again" width="636">

**If you don't:** if nothing ever stacks, step 4's line is missing. A `@container` with no container around the element
is never true.

That's the one to remember. **`@media` for decisions about the whole app, `@container` for a part that has to look right
wherever it ends up.**

---

## Ask other questions

Size is the question you'll ask most. The same shape, a condition and then what to use while it's true, asks three more.

### 6. Choose one value with `if()`

In a narrow window the heading could be smaller too. You could write another `@media` block with one line in it. **For one
value, `if()` puts the question on the line itself.** In `#heading`, change the size:

```css
#heading {
    color: #ffd257;
    font-size: if(media(width >= 700px): 32px; else: 24px);
    font-weight: bold;
}
```

It reads left to right: *if the window is 700 pixels wide or more, 32 pixels; otherwise, 24*. A colon comes between a
condition and its value, and a semicolon between one choice and the next. Save, then drag the window's right edge in past
700, and back out.

**You should see:** *Wolf quests* gets smaller at the same moment the quests stack, and bigger again on the way out.

<img src="../../../images/css/core/17-media-and-container-queries/step-6.webp" alt="A clip of the Wolf quest window as its right edge is dragged in and back out. Narrower than 700 pixels, the quests stack and the heading gets smaller at the same moment. Wider again, they're side by side and the heading is big" width="636">

**If you don't:** check both kinds of punctuation: `:` after the condition and after `else`, and `;` before `else`.

### 7. Ask whether a feature works

Say you read about corners that curve inwards, like an old scroll's, and want them on the quests. You share your stylesheet
with friends, and you don't know if their CrystalGUI can draw that yet. **`@supports` asks.** The question is the line of CSS
you're unsure about, in brackets. Add this to the end of the file:

```css
@supports (corner-shape: scoop) {
    .panel {
        corner-shape: scoop;
    }
}
```

**You should see:** the corners of both quests curve inwards. CrystalGUI can read that line, so the answer was yes.

<img src="../../../images/css/core/17-media-and-container-queries/step-7.webp" alt="The two quest panels. Their corners curve inwards, scooped out like the corners of an old scroll" width="880">

**If you don't:** check both pairs of braces. There's one for the `@supports` and one for the rule inside it.

To see a *no*, ask for something nobody has built. Change the question to `(paw-corners: yes)`, save, and the corners go
back to round: nothing inside the braces is used, however good it is. `@supports not (paw-corners: yes)` would be your plan
B, for when the answer is no. Then change the question back.

**If your mod ships with the CrystalGUI it uses, you'll rarely need this.** You already know what it can do. It earns its
place in CSS that other people will run. [@supports](../reference/at-rules/supports.md) has the rest, and shows how to ask
about a selector.

### Ask which page is showing

This one has nothing to add to your board, because the board has one page. Apps often have several, such as a shop with a
page for each offer, and **`@navigation` asks which page the app is on**:

```css
@navigation (at: url("/rules")) {
    .board {
        background: #142012;
    }
}
```

Here it is in a quest board with a second page, for the pack's rules. Both pages have the class `board`, and only one of
them is green:

<img src="../../../images/css/reference/at-rules/navigation-queries/at.webp" alt="The quest board app twice. On its main page, the board's background is dark brown and the heading Wolf quests is gold. On the rules page, the background is dark green and the heading Pack rules is green" width="880">

A class on that page in Java would give you the same colour. `@navigation` is for what a class can't reach: an element that
stays on the screen while the pages change, such as a menu down the side, or the moment a player is on their way from one page
to another. [@navigation and @location](../reference/at-rules/navigation-queries.md) has the whole app, with the Java for its
second page.

---

## Which question to ask

| You want rules only while | Write |
|---|---|
| the window is at least 900 pixels wide | `@media (min-width: 900px)` |
| the window is between two widths | `@media (600px <= width < 900px)` |
| the window is taller than it is wide | `@media (orientation: portrait)` |
| two things are true | `@media (max-width: 600px) and (max-height: 420px)` |
| the player's theme is a light one | `@media (prefers-color-scheme: light)` |
| the panel around it is at least 400 pixels wide | `@container (min-width: 400px)` |
| CrystalGUI can read a line of CSS | `@supports (corner-shape: scoop)` |
| the app is showing one of its pages | `@navigation (at: url("/rules"))` |
| and it's only one value that changes | `if(media(width >= 900px): 32px; else: 24px)` |

[@media and @container](../reference/at-rules/media-and-container-queries.md) has all of their questions, including how to
give a condition you use a lot a name of its own.

---

## Try it yourself

When a quest is really narrow, 240 pixels or less, its title is too big for it. Make the titles `18px` while that's so.

<details>
<summary>The answer</summary>

Add this to the end of `quest.css`:

```css
@container (max-width: 240px) {
    .title {
        font-size: 18px;
    }
}
```

The title is inside the quest panel too, so the nearest container is the same one. You don't mark it again. To undo it,
delete the block.

</details>

---

## The finished files

The starter with every step of this lesson in it. Only `quest.css` changed.

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/quest.css</code></summary>

```css
/* The quest board's styles */

.board {
    padding: 24px;
    gap: 12px;
    background: #140f0a;
    color: #f4e9d8;
}

#heading {
    color: #ffd257;
    font-size: if(media(width >= 700px): 32px; else: 24px);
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
    container-type: inline-size;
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

@media (max-width: 700px) {
    #quests {
        flex-direction: column;
    }
}

@media (max-height: 420px) {
    .note {
        display: none;
    }
}

@container (max-width: 300px) {
    .bottom {
        flex-direction: column;
    }
}

@supports (corner-shape: scoop) {
    .panel {
        corner-shape: scoop;
    }
}
```

</details>

---

## You can now

- rearrange a page when its window gets narrow or short, with `@media`
- make an element measurable with `container-type`
- rearrange part of a page by the size of the panel it's in, with `@container`
- tell which of the two a problem needs
- choose one value with `if()`, and use a feature only where it works with `@supports`

---

## Next

Your board fits wherever it's put now, but nothing on it moves until a player does something.
[Lesson 18, Animations: make elements move on their own](18-animations.md) makes the emeralds breathe by themselves, and
fades the quests in when the board opens. Begin it with a fresh copy of the starter.
