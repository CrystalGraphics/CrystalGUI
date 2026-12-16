---
title: Find what CSS did with a mistake, using the game's log
description: Break a rule on your quest board on purpose, and fix it by reading what CrystalGUI wrote in the game's log.
sidebar_position: 11
kind: lesson
---

# Find what CSS did with a mistake, using the game's log

<!-- remake: python tools/studio/studio.py take css/core/11-find-what-css-did-with-a-mistake-in-the-log -->

You write five lines of CSS, save, and one of them shows up. There's no red line in the game and nothing crashed. You
could stare at the screen, change things and save again until you find it.

**CSS never stops for a mistake. It skips the part it can't read, uses the rest, and writes down what it skipped.** Once
you know where it writes that down, most mistakes take seconds. In this lesson you'll add a rule with three mistakes in
it to the [starter quest board](00-get-the-starter-quest-board.md), and fix all three without hunting for any of them.

Here's the notice you'll end up with, at the bottom of the board:

<img src="../../../images/css/core/11-find-what-css-did-with-a-mistake-in-the-log/finished.webp" alt="The Wolf quest window at the end of the lesson. At the bottom, New quests arrive every morning. is in bigger green letters, on a dark brown panel with a green border and space all round the words" width="636">

**Get ready to:**

- find CrystalGUI's messages in the game's log
- fix a misspelt property, a value CSS can't read and a missing semicolon
- tell when a mistake has taken one line and when it's taken a whole rule

---

## Where CSS writes it down

Think of handing a shopping list to a friend. One line says *milk*, one says *eggs*, and one says *flurb*. They don't
come home with nothing because of *flurb*. They buy the milk and the eggs, and text you: *"Line 3, what's flurb?"*

CrystalGUI does the same with a stylesheet. **The text message is a line in the game's log**, the running record of what
the game is doing. You can read it in either place:

- **in your editor's console**, the panel that fills with text when you start the game from your project
- **in the file `logs/latest.log`**, inside the folder the game runs in

Search either one for `skipping`. A message about your CSS looks like this:

```text
wolfquest:quest:160 '.note { colour }' is no style property — skipping declaration
```

It's less frightening in pieces:

| Piece | What it tells you |
|---|---|
| `wolfquest:quest` | which stylesheet. This one is your `quest.css` |
| `160` | the line in that file where the rule starts. In your file it may be a line or two different |
| `'.note { colour }'` | the rule's selector, and the property it got stuck on |
| `is no style property` | what was wrong: CSS has no property called `colour` |
| `skipping declaration` | what it did about it. A **declaration** is one line of a rule, such as `color: gold;` |

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **A fresh copy of [the starter quest board](00-get-the-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor, and the game's log where you can
  see it. You won't touch the Java.

---

## Fix a rule by reading the log

### 1. Break it

The note at the bottom of the board, *New quests arrive every morning.*, is small and grey. We want it to look like a
proper notice: green, bigger, on a panel with a border.

Copy this to the **end** of `quest.css`, exactly as it is, mistakes included:

```css
/* Wrong on purpose: there are three mistakes in this rule */
.note {
    colour: #7be08a;
    font-size: 18 px;
    padding: 10px
    background: #2b2118;
    border: 2px solid #7be08a;
}
```

Five lines. Before you save, guess how many of them will work.

**You should see:** a green border around the note, a little space above its words, and that's about it. The words are
still small and grey, and there's no brown behind them. One line out of five did everything it was asked.

<img src="../../../images/css/core/11-find-what-css-did-with-a-mistake-in-the-log/step-1.webp" alt="The note up close. It has a green border, and its words sit low, with a little space above them. They're still small and grey, and there's no brown behind them" width="880">

**If you don't:** if nothing changed at all, check that the file is saved and that the rule is below the starter's last
`}`.

### 2. Read the first message

Now look at the log, and search for `.note`. The first message is the one from the table above:

```text
'.note { colour }' is no style property — skipping declaration
```

*No style property* means the name on the left of the colon isn't one CSS knows. CSS spells it the American way. Change
`colour` to `color`, and save:

```css
.note {
    color: #7be08a;
}
```

**You should see:** the words turn green.

<img src="../../../images/css/core/11-find-what-css-did-with-a-mistake-in-the-log/step-2.webp" alt="The note up close, with green words and a green border. The words are still small, and there's still no brown" width="880">

**If you don't:** search the log again, from the bottom. Each save writes new messages, and the newest are last.

### 3. Read the second

The next message has a different ending:

```text
'.note { font-size }' is '18 px', which the property does not take — skipping declaration
```

This time CSS knew the property. It's the **value** it couldn't read, and it's quoted the value back to you: `18 px`.
There's a space in it. A number and its unit are one word in CSS, so take the space out:

```css
.note {
    font-size: 18px;
}
```

**You should see:** the words get bigger.

<img src="../../../images/css/core/11-find-what-css-did-with-a-mistake-in-the-log/step-3.webp" alt="The note up close, its green words bigger now" width="880">

**If you don't:** check there's still a `;` at the end of the line.

Those are the two messages you'll see most, and now you can tell them apart at a glance: **`is no style property` means
check the name, and `does not take` means check the value.**

### 4. Read the strange one

The last three messages look wrong, at first. They're alike, so here's one:

```text
'.note { padding-right }' is 'background:', which the property does not take — skipping declaration
```

You never wrote `padding-right`, and you'd never set it to `background:`. But read it literally. **CSS is telling you it
found the word `background:` inside your padding.** How could that get in there?

Look at the padding line. It has no semicolon. A semicolon is how CSS knows a line has finished, so without one it kept
reading, and took the whole next line as more padding: `10px`, then `background:`, then `#2b2118`. That's also why
there was space above the words and nowhere else, and why there was never any brown.

Add the `;`:

```css
.note {
    padding: 10px;
    background: #2b2118;
}
```

Save.

**You should see:** space on all four sides of the words, and a dark brown panel behind them. That's the notice we
wanted: green, bigger, on a panel with a border.

<img src="../../../images/css/core/11-find-what-css-did-with-a-mistake-in-the-log/step-4.webp" alt="The note up close as a finished notice: big green words on a dark brown panel, with a green border and space on all four sides" width="880">

**If you don't:** check that the semicolon is at the end of the `padding` line and not the start of the next.

**When a message quotes something from the line below, look for a missing semicolon on the line above.**

---

## See a mistake take a whole rule

### 5. Misspell a state

So far each mistake cost a line or two, and the rest of the rule carried on. There's one place that isn't true. Let's
make the notice turn gold when players point at it, with a typo in `:hover`. **This won't work yet.** Add it to the end
of the file:

```css
/* Wrong on purpose */
.note:hovr {
    color: #ffd257;
    border: 2px solid #ffd257;
}
```

Save, point at the notice, and then look at the log.

**You should see:** nothing happens when you point at it, and the log says:

```text
Dropping the rule for '.note:hovr': ':hovr' isn't supported. A state of an element's own is ':state(hovr)'
```

*Dropping the rule*, not *skipping declaration*. The mistake is in the **selector**, the part that says which elements
the rule is for. If CSS can't tell who a rule is for, it can't safely use any line of it, so the colour and the border
both went, though there's nothing wrong with either.

(The end of the message is a suggestion for people who meant a state they'd invented themselves. You didn't, so you can
ignore it.)

Fix the spelling to `:hover`:

```css
.note:hover {
    color: #ffd257;
    border: 2px solid #ffd257;
}
```

Save, and point at the notice.

**You should see:** its words and border turn gold.

<img src="../../../images/css/core/11-find-what-css-did-with-a-mistake-in-the-log/step-5.webp" alt="A clip of the Wolf quest window. The mouse moves onto the notice at the bottom, and its words and border turn gold. It moves away, and they're green again" width="636">

**If you don't:** check there's no space before the colon. `.note :hover` is a different selector: something inside the
note.

That's the whole map. **A mistake in a line loses the line. A mistake in the selector loses the rule.**

---

## When there's no message

Sometimes a rule does nothing and the log is quiet. That means CSS read it fine, and the problem is somewhere else. Check
these, in order:

| Check | Because | Where it's explained |
|---|---|---|
| Is the file saved, and is it the file your app loads? | CSS that was never read can't have mistakes in it | [Page 1: Add a stylesheet and see changes live](01-add-a-stylesheet.md) |
| Does the selector choose anything? | a rule for a class nobody has is a perfectly good rule | [Lesson 2: Use selectors to choose which elements your CSS changes](02-choose-elements-with-selectors.md#1-test-any-selector) |
| Is another rule winning? | your line worked, and a stronger one worked harder | [Lesson 4: Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md) |
| Is it a property from the web that does nothing here? | a few are read and ignored on purpose, without a message | [Stylesheets written for a browser](../reference/web-compatibility.md) |

---

## Try it yourself

The number in the status strip, *0 of 2*, has the class `count`. This rule is meant to make it white and bigger. It has
two mistakes. Add it to the end of your file, and fix it **using only the log**: don't read the rule for errors first.

```css
/* Wrong on purpose: there are two mistakes in this rule */
.count {
    colr: white;
    font-size: 20 px;
}
```

<details>
<summary>The answer</summary>

The log has two messages for it:

- `'.count { colr }' is no style property` says check the name. It's `color`.
- `'.count { font-size }' is '20 px', which the property does not take` says check the value. Take out the space.

```css
.count {
    color: white;
    font-size: 20px;
}
```

To undo it, delete the rule.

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

.note {
    color: #7be08a;
    font-size: 18px;
    padding: 10px;
    background: #2b2118;
    border: 2px solid #7be08a;
}

.note:hover {
    color: #ffd257;
    border: 2px solid #ffd257;
}
```

</details>

---

## You can now

- find what CrystalGUI said about your CSS, in the console or in `logs/latest.log`
- tell a wrong name from a wrong value by the end of the message
- spot a missing semicolon from a message that quotes the line below
- tell whether a mistake cost you one line or a whole rule

---

## Next

Now that a mistake is cheap, you can try things, and your stylesheet will grow as you do. [Lesson 12: Nest rules inside
rules, so everything about an element is in one place](12-nest-rules-inside-rules.md) keeps it tidy: an element's hover
and pressed styles go inside that element's own rule. It starts from a fresh copy of the starter, as every core page
does.
