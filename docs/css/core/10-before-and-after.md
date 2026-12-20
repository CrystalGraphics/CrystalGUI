---
title: "::before and ::after: add text and numbers"
description: Number your board's quests from CSS, mark the ones that are done, and style the search box's hint and selection.
sidebar_position: 11
kind: lesson
---

# ::before and ::after: add text and numbers

<!-- remake: python tools/studio/studio.py take css/core/10-before-and-after -->

The quests on the [starter quest board](00-starter-quest-board.md) would be easier to talk about with numbers:
*1. Feed the wolves*, *2. Find the lost wolf*. You could type the numbers into the Java. Then you add a quest at the top
of the list, and every number after it is wrong.

**CSS can write text of its own in front of an element's text, or after it, and it can count.** By the end of this
lesson your quests number themselves, renumber themselves when you take one away, and say *(done)* when they're
accepted. None of it is in the Java.

Here's the board at the end, after *Feed the wolves* has been accepted:

<img src="../../../images/css/core/10-before-and-after/finished.webp" alt="The Wolf quest window at the end of the lesson, after Feed the wolves has been accepted. The titles read 1. Feed the wolves (done), with (done) in green, and 2. Find the lost wolf. The hint in the empty search box, Search quests, is gold" width="636">

**Get ready to:**

- put text in front of a title with `::before`
- number the quests with a counter
- put text after a title, only once its quest is accepted, with `::after`
- pin a badge on the corner of a panel
- style two pieces of the search box that aren't elements either: its hint and its selected text

---

## Where you'd use it

For the little extras that aren't worth an element of their own. The badge, the ticks, the numbers and the counts here are all
from CSS. None of them is in the Java:

<p><img src="../../../images/css/core/10-before-and-after/make.webp" alt="Four small game UIs. A shop card with a red SALE badge on its corner. A list of objectives with green ticks in front of the finished ones. A recipe whose three steps are numbered in gold circles. Three items with counts in their corners" width="880"></p>

- **`.card::after`:** a badge on a corner.
- **`.task::before`:** a tick on what's done, and a dot on what isn't.
- **`counter(step)`:** steps that number themselves.
- **`attr(count)`:** a number the Java gave the element, shown in its corner.

<details>
<summary>The CSS for these</summary>

**`.card::after`**

```css
.card {
    width: 150px; height: 150px;
    align-items: center; justify-content: center; gap: 6px;
    border-radius: 20px; background: #1d2431;
}
.icon { font-size: 66px; }
.name { font-size: 18px; }
.card::after {
    position: absolute; top: -12px; right: -18px;
    padding: 4px 12px;
    border-radius: 14px; background: #e05252; color: white;
    font-size: 17px; font-weight: bold;
    content: "SALE";
}
```

**`.task::before`**

```css
.col { width: 220px; gap: 14px; }
.task {
    flex-direction: row; align-items: center; gap: 12px;
}
.task text { font-size: 19px; }
.task::before {
    width: 26px;
    color: #7c8798;
    font-size: 24px; text-align: center;
    content: "•";
}
.task.done::before {
    color: #54d98c;
    font-weight: bold;
    content: "✓";
}
.task.done text { color: #94a3b8; }
```

**`counter(step)`**

```css
.col {
    width: 220px;
    gap: 12px;
    counter-reset: step;
}
.step {
    flex-direction: row; align-items: center; gap: 12px;
    counter-increment: step;
}
.step text { font-size: 20px; }
.step::before {
    width: 34px; height: 34px;
    border-radius: 17px; background: #d9a93f; color: #2b1d0c;
    line-height: 34px; text-align: center; font-size: 20px; font-weight: bold;
    content: counter(step);
}
```

**`attr(count)`**

```css
.row { flex-direction: row; gap: 12px; }
.s {
    width: 74px; height: 74px;
    align-items: center; justify-content: center;
    border: 3px solid #3b475c; border-radius: 16px; background: #1d2431;
}
.s text { font-size: 40px; }
.s::after {
    position: absolute; right: -6px; bottom: -8px;
    padding: 1px 7px;
    border-radius: 10px; background: #f8fafc; color: #1d2431;
    font-size: 16px; font-weight: bold;
    content: attr(count);
}
```

</details>

---

## A piece that isn't an element

A shop assistant sticks a price label on a jar of honey. The label is on the shelf in front of you, you can read it, and
it isn't honey. Ask what's in the jar and nobody says *honey and a label*.

CSS can stick labels on your elements in the same way. **`::before` is a piece in front of an element's text, and
`::after` is a piece behind it.** Neither is an element: your Java didn't make them and can't see them. They exist
because a rule says they do. CSS calls a piece like this a **pseudo-element**, *pseudo* meaning *sort of*, and you write
one with two colons:

```text
.title::before
 └─┬─┘ └──┬───┘
   │      the piece in front of its text
   which elements
```

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **A fresh copy of [the starter quest board](00-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. You won't touch the Java.

Each quest's title has the class `title`, and both quests are inside an element with the id `quests`. That's all you
need to know about the board for this.

---

## Number the quests

### 1. Put a word in front

Before any counting, let's see that we can put anything there at all. Add this to the end of `quest.css`:

```css
.title::before {
    content: "Quest: ";
}
```

`content` is the property that fills the piece in, and text goes in quotes. The space before the closing quote is part
of the text.

**You should see:** *Quest: Feed the wolves* and *Quest: Find the lost wolf*, gold and bold like the rest of each title.

<img src="../../../images/css/core/10-before-and-after/step-1.webp" alt="The two quest panels. Their titles read Quest: Feed the wolves and Quest: Find the lost wolf, all in gold" width="582">

**If you don't:** check for two colons, and no space before them. `.title ::before` asks for the pieces of elements
*inside* a title.

### 2. Give it a colour of its own

The piece takes its look from the title, until you say otherwise. It can be styled by itself. Add a line:

```css
.title::before {
    content: "Quest: ";
    color: #b8a88f;
}
```

**You should see:** *Quest:* turns a quiet beige, and the titles themselves stay gold.

<img src="../../../images/css/core/10-before-and-after/step-2.webp" alt="The two quest panels. In each title, Quest: is a quiet beige, and the quest's name is still gold" width="582">

**If you don't:** if the whole title turned beige, the rule is for `.title`, without the `::before`.

### 3. Count

Now the numbers. CSS can keep a number for you, called a **counter**, and it needs telling three things:

1. **where to start counting:** at the element that holds the quests
2. **what to count:** each title
3. **where to write the number:** in the piece you already have

That's one line each. Change your rule, and add one above it:

```css
#quests {
    counter-reset: quest;
}

.title::before {
    counter-increment: quest;
    content: counter(quest) ". ";
    color: #b8a88f;
}
```

| Line | What it says |
|---|---|
| `counter-reset: quest;` | start a counter called `quest`, at 0. The name is yours to choose |
| `counter-increment: quest;` | each time you get to one of these, add 1 to `quest` |
| `content: counter(quest) ". ";` | write what `quest` is now, then a full stop and a space |

Before you save, work it through: what is `quest` by the time CSS reaches the second title?

**You should see:** *1. Feed the wolves* and *2. Find the lost wolf*.

<img src="../../../images/css/core/10-before-and-after/step-3.webp" alt="The two quest panels, titled 1. Feed the wolves and 2. Find the lost wolf, with the numbers in beige" width="582">

**If you don't:** the name has to be the same in all three places. `counter(quests)`, with an `s`, is a different
counter.

### 4. Take one away

This is the part that typing the numbers could never do. Suppose *Feed the wolves* isn't on today. Add this to the end
of the file, for a moment:

```css
.panel:first-child {
    display: none;
}
```

`display: none` takes an element off the board altogether. Before you save, guess the number on the quest that's left.

**You should see:** *Feed the wolves* disappears, and the quest that's left says ***1.** Find the lost wolf*. An element
with `display: none` isn't counted.

<img src="../../../images/css/core/10-before-and-after/step-4.webp" alt="One quest panel, Find the lost wolf, filling the row. Its title reads 1. Find the lost wolf" width="582">

**If you don't:** if both quests disappeared, the [:first-child](../reference/selectors/selectors.md#first-child-last-child-and-only-child) is missing, and the rule is choosing every panel.

Delete those three lines and save, and it's *2* again. (The board's search box hides quests another way, from Java, so
a quest you search away keeps its number.)

A list that renumbers itself, from four lines of CSS. That's a good one to show somebody.

---

## Say when a quest is done

### 5. Add a word after it

`::after` is the same thing at the other end. We only want it on accepted quests, and you don't need anything new for
*only*: it's an ordinary selector. The board's Java gives a quest's panel the class `accepted` when its button is
pressed. Add this to the end of the file:

```css
.accepted .title::after {
    content: " (done)";
    color: #7be08a;
}
```

Read the selector from the right: *the piece after a title, when the title is inside something accepted.*

Save, and press **Accept** on *Feed the wolves*.

**You should see:** *1. Feed the wolves (done)*, with *(done)* in green. The other title has nothing after it.

<img src="../../../images/css/core/10-before-and-after/step-5.webp" alt="The two quest panels, after Feed the wolves has been accepted. Its title reads 1. Feed the wolves (done), with (done) in green. The other reads 2. Find the lost wolf, with nothing after it" width="582">

**If you don't:** check the space between `.accepted` and `.title`. The class is on the panel, and the title is inside
the panel.

### 6. Pin a badge on a panel

So far each piece has been some words in a line of text. **A piece can be a shape too, and it can go anywhere on its
element.** Let's pin a red **NEW** badge on the corner of the first quest. Add this to the end of the file:

```css
.panel:first-child::after {
    content: "NEW";
    position: absolute; top: -12px; right: 16px;
    padding: 2px 10px;
    border-radius: 12px;
    background: tomato;
    color: white;
    font-size: 14px;
    font-weight: bold;
}
```

The piece belongs to the **panel** this time, not to a title. Two lines matter most:

| Line | What it says |
|---|---|
| `content: "NEW";` | what's in it. **Without `content`, there's no piece at all.** For a plain shape, write `content: "";` |
| `position: absolute; top: -12px; right: 16px;` | lift it out of the panel's layout and put it `12px` above the top edge and `16px` in from the right |

**You should see:** a red badge that sits across the top edge of *Feed the wolves*. Nothing inside the panel has moved to
make room for it.

<img src="../../../images/css/core/10-before-and-after/step-6.webp" alt="The two quest panels. A red badge that says NEW, with round ends, sits across the top right edge of Feed the wolves" width="880">

**If you don't:** if the badge is at the bottom of the panel, like another row, the `position` line is missing.

That's a badge on any element you like, with no element of its own in your Java.

---

## Style the pieces CrystalGUI draws

`::before` and `::after` are pieces that exist because you ask for them. A few others exist already, because an element
draws them itself. They're written the same way, without any `content`. The search box has two.

### 7. Colour the hint

*Search quests*, in the empty search box, isn't text anybody typed. It's the box's hint, and its pseudo-element is
`::placeholder`. Add:

```css
textfield::placeholder {
    color: #d9a93f;
}
```

`textfield` is the search box's type.

**You should see:** *Search quests* turns gold.

<img src="../../../images/css/core/10-before-and-after/step-7.webp" alt="The empty search box up close. Its hint, Search quests, is gold" width="400">

**If you don't:** if the box has text in it, there's no hint to see. Delete the text.

### 8. Colour the selection

The other one only exists while a player has selected some text, and it's called `::selection`. Add:

```css
textfield::selection {
    background-color: #d9a93f;
    color: #1b140e;
}
```

`background-color` is the band behind the selected letters, and `color` is the letters.

Save, type a word in the search box, and drag across it with the mouse.

**You should see:** dark letters on a gold band.

<img src="../../../images/css/core/10-before-and-after/step-8.webp" alt="The search box up close, with the word wolves typed in it and selected. The letters are dark, on a gold band" width="400">

**If you don't:** check that the letters are selected. Clicking in the box without dragging selects nothing.

---

## All of them in one place

For looking up later:

| Write | The piece it styles | Where it's explained in full |
|---|---|---|
| `::before`, `::after` | one you add, in front of or behind an element's contents. On a panel, it can be a shape or a picture too | [Pseudo-elements](../reference/selectors/pseudo-elements.md#before-and-after) |
| `::placeholder` | a text box's hint | [Pseudo-elements](../reference/selectors/pseudo-elements.md#placeholder) |
| `::selection` | selected text in a text box | [Pseudo-elements](../reference/selectors/pseudo-elements.md#selection) |
| `::backdrop` | the sheet that dims everything behind a dialog that has to be answered | [Pseudo-elements](../reference/selectors/pseudo-elements.md#backdrop) |
| `::marker` | the bullet or number of a list item | [Lists](../reference/layout/flow/lists.md#marker-pseudo-element) |
| `::highlight()` | a range of text that your Java marks and names, such as search matches. The name goes in the brackets | [Use ::highlight() to style some of the words in a text](../styling/style-some-words-with-highlight.md) |
| `::part()` | a part of one of CrystalGUI's elements | [Lesson 11, Parts: style the pieces inside an element](11-parts.md) |

A counter can do more than *1, 2, 3*: letters, Roman numerals, numbers inside numbers, or symbols of your own.
[Counters and quotes](../reference/selectors/counters-and-quotes.md) has those, along with `open-quote` for quotation
marks.

---

## Try it yourself

Put *Pack:* in front of the number in the status strip, so that it reads *Pack: 0 of 2*. That text has the class
`count`.

<details>
<summary>The answer</summary>

Add this to the end of `quest.css`:

```css
.count::before {
    content: "Pack: ";
}
```

Accept a quest and it reads *Pack: 1 of 2*. Java changes its own text, and your piece stays in front of it. To undo it,
delete the rule.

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

#quests {
    counter-reset: quest;
}

.title::before {
    counter-increment: quest;
    content: counter(quest) ". ";
    color: #b8a88f;
}

.accepted .title::after {
    content: " (done)";
    color: #7be08a;
}

.panel:first-child::after {
    content: "NEW";
    position: absolute; top: -12px; right: 16px;
    padding: 2px 10px;
    border-radius: 12px;
    background: tomato;
    color: white;
    font-size: 14px;
    font-weight: bold;
}

textfield::placeholder {
    color: #d9a93f;
}

textfield::selection {
    background-color: #d9a93f;
    color: #1b140e;
}
```

</details>

---

## You can now

- add text in front of or after an element's text, from CSS
- number elements with a counter, and have the numbers stay right
- show a piece only in some situations, by choosing when its rule applies
- pin a badge or a shape anywhere on an element
- style a text box's hint and its selected text

---

## Next

You've styled pieces that CSS adds, and two that the search box draws. The checkbox beside it has pieces too: its dark square
is still CrystalGUI's, and nothing you know can choose it.
[Lesson 11, Parts: style the pieces inside an element](11-parts.md) shows you how. Begin it with a fresh copy of the starter.
