---
title: Use a feature only where it works, with @supports
description: Give your board's quests scooped corners where CrystalGUI can draw them, and a plan for where it can't.
sidebar_position: 21
kind: lesson
---

# Use a feature only where it works, with @supports

<!-- remake: python tools/studio/studio.py take css/core/21-use-a-feature-only-where-it-works-with-supports -->

CSS keeps growing, and CrystalGUI with it. Sooner or later you'll read about something lovely, such as corners that curve
inwards like an old scroll's, and want it on the [starter quest board](00-get-the-starter-quest-board.md). And you won't
know whether the CrystalGUI your players have can draw it, or you'll have a stylesheet you share with a website that
definitely can't draw something else.

**You can ask.** CSS has a way of saying *if this works here, use these rules*, and a way of saying what to do if it
doesn't. In this lesson you'll use both, and you'll test the second one with a feature we'll make up, since the surest
way to see your plan B is to ask for something impossible.

Here's where it ends up, after *Feed the wolves* has been accepted:

<img src="../../../images/css/core/21-use-a-feature-only-where-it-works-with-supports/finished.webp" alt="The Wolf quest window at the end of the lesson, after Feed the wolves has been accepted. Both quest panels have dashed gold borders, and Feed the wolves is dark green" width="636">

**Get ready to:**

- use rules only if a property and value work, with `@supports`
- see what happens when the answer is no
- write the rules for the no, with `not`
- ask about a selector instead of a property

---

## Asking first

A recipe says: *if you have a stand mixer, beat for two minutes. If you don't, beat by hand for eight.* Whoever wrote it
has no idea what's in your kitchen. They wrote both, and your kitchen picks.

`@supports` is that. You write the line of CSS you're unsure about, in brackets, as the question:

```text
@supports (corner-shape: scoop) {      if CrystalGUI can read this line,
    .panel {
        corner-shape: scoop;           use these rules
    }
}
```

CrystalGUI answers by trying to read it. If it knows the property and the value, that's a yes.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** For step 4, it helps to have met [:has()](../reference/selectors/selectors.md#has)
  in [Lesson 2: Use selectors to choose which elements your CSS
  changes](02-choose-elements-with-selectors.md#15-choose-an-element-by-whats-inside-it-with-has).
- **A fresh copy of [the starter quest board](00-get-the-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. You won't touch the Java.

---

## Ask about a property

### 1. Get a yes

The quests have ordinary round corners, from `border-radius: 14px`. A property called `corner-shape` changes what's drawn
in a rounded corner, and its value `scoop` turns the curve inside out. Add this to the end of `quest.css`, and save:

```css
@supports (corner-shape: scoop) {
    .panel {
        corner-shape: scoop;
    }
}
```

The line in the brackets is the question, and the line inside the rule is the use. They're the same line, which is
normal: you're asking about exactly what you mean to do.

**You should see:** the corners of both quests curve inwards. CrystalGUI can do this one, so the answer was yes and the
rule was used.

<img src="../../../images/css/core/21-use-a-feature-only-where-it-works-with-supports/step-1.webp" alt="The two quest panels. Their corners curve inwards, scooped out like the corners of an old scroll" width="582">

**If you don't:** check both pairs of braces. There's one for the `@supports` and one for the rule inside it.

### 2. Get a no

Now let's see the other answer. Paw-print corners would suit a wolf pack, and nobody has ever built them. So let's ask
for a property we've just made up, `paw-corners`. Change the line **in the question only**:

```css
.note {
    color: #b8a88f;
    font-size: 14px;
}

@supports (paw-corners: yes) {
    .panel {
        corner-shape: scoop;
    }
}
```

(`.note` is the rule just above it, so you can find the place.) The rule inside is still perfectly good. Before you save, guess whether the corners will scoop.

**You should see:** ordinary round corners. The answer to the question was no, so nothing inside the braces was used,
however good it was.

**If you don't:** check that you changed the line in the round brackets, on the `@supports` line.

### 3. Write the other half

A no shouldn't have to mean nothing. If the paw corners aren't available, a dashed border would at least look
hand-drawn. `not` in front of a question turns it round. Add this below the first block:

```css
@supports not (paw-corners: yes) {
    .panel {
        border: 2px dashed #c9a15a;
    }
}
```

Read it aloud: *if CrystalGUI does **not** support paw corners, give the quests a dashed border.*

**You should see:** both quests get a dashed gold border. That's your plan B, running.

<img src="../../../images/css/core/21-use-a-feature-only-where-it-works-with-supports/step-3.webp" alt="The two quest panels, with ordinary round corners and dashed gold borders" width="582">

**If you don't:** check there's a space between `not` and the bracket.

That's the whole pattern: one block for yes, one for no, and exactly one of them is used.

---

## Ask about a selector

### 4. Check before you choose

Sometimes it isn't a property you're unsure of, but a way of choosing elements. [:has()](../reference/selectors/selectors.md#has) is a good example, because it
came to CSS late: `.panel:has(:disabled)` chooses a quest that has a disabled button inside it, which on this board means
a quest you've accepted.

For a selector, the question is `selector(...)`. Add this to the end of the file:

```css
@supports selector(.panel:has(:disabled)) {
    .panel:has(:disabled) {
        background: #24301c;
    }
}
```

Save, then press **Accept** on *Feed the wolves*.

**You should see:** that quest turns dark green. CrystalGUI can read `:has()`, so the rule was used.

<img src="../../../images/css/core/21-use-a-feature-only-where-it-works-with-supports/step-4.webp" alt="The two quest panels with dashed gold borders, after Feed the wolves has been accepted. Its panel is dark green, and Find the lost wolf is still brown" width="582">

**If you don't:** check for the word `selector` in front of the brackets. Without it, CSS tries to read the question as a
property and a value, and the answer is no.

---

## What a yes does and doesn't mean

For looking up later:

| You ask | Yes means | Write |
|---|---|---|
| about a property and a value | CrystalGUI knows both | `@supports (object-fit: cover)` |
| about a selector | CrystalGUI can read it | `@supports selector(:has(a))` |
| about two things | both are yes | `@supports (display: grid) and (gap: 4px)` |
| about either of two | at least one is yes | `@supports (display: grid-lanes) or (display: grid)` |

- **The question is answered when the stylesheet is read.** Nothing a player does changes the answer. For things that
  change while the app is open, such as the window's size, you want
  [@media](../reference/at-rules/media-and-container-queries.md#media).
- **A yes means *read*, which isn't always *drawn*.** A few properties from the web are accepted and do nothing, and they
  answer yes. [They're listed here](../reference/web-compatibility.md#properties-that-are-accepted-and-do-nothing).
- **If your mod ships with the CrystalGUI it uses, you'll rarely need this.** You already know what it can do. It earns
  its place in CSS that other people will run.

[@supports](../reference/at-rules/supports.md) has the rest.

---

## Try it yourself

Give the progress bar beveled corners, cut straight across, but only if CrystalGUI can draw them. The bar has the class
`bar`, and the value is `bevel`.

<details>
<summary>The answer</summary>

Add this to the end of `quest.css`:

```css
@supports (corner-shape: bevel) {
    .bar {
        corner-shape: bevel;
    }
}
```

The bar already has a `border-radius` of `5px`, which is how big the cut is. To undo it, delete the block.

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

@supports (paw-corners: yes) {
    .panel {
        corner-shape: scoop;
    }
}

@supports not (paw-corners: yes) {
    .panel {
        border: 2px dashed #c9a15a;
    }
}

@supports selector(.panel:has(:disabled)) {
    .panel:has(:disabled) {
        background: #24301c;
    }
}
```

</details>

---

## You can now

- use rules only where a property and value work, with `@supports`
- write what to do instead, with `@supports not`
- ask whether a selector works, with `selector(...)`

---

## Next

Every lesson so far has styled one page. [Lesson 22: Style each page of an app, with @navigation and
@location](22-style-each-page-of-an-app-with-navigation.md) gives the board a second page, for the pack's rules, and
makes that page green from your stylesheet alone. It begins with a fresh starter too.
