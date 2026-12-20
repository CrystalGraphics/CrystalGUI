---
title: "Animations: make elements move on their own"
description: Make your quest board's emeralds breathe, make a quest cheer when it's accepted, and fade the quests in when the board opens.
sidebar_position: 19
kind: lesson
---

# Animations: make elements move on their own

<!-- remake: python tools/studio/studio.py take css/core/18-animations -->

The [starter quest board](00-starter-quest-board.md) already moves a little. An **Accept** button changes colour
smoothly when you point at it, because of a `transition`. But a transition waits for something to change. Leave the
board alone and nothing on it will ever move, including the two emerald rewards you'd quite like players to notice.

**An animation doesn't wait.** In this lesson you'll make those emeralds grow and shrink gently by themselves, stop once
their quest has been accepted, and have a quest give a little hop when it's accepted. At the end, the quests will fade in when the
board opens.

Here are the quests at the end of the lesson. Nobody is touching anything:

<img src="../../../images/css/core/18-animations/finished.webp" alt="A clip of the two quest panels. Both emeralds, each in its small frame, slowly grow a fifth bigger and shrink back, over and over" width="582">

**Get ready to:**

- describe a movement once, with `@keyframes`
- play it on an element, forever or once, with `animation`
- stop it when there's no reason for it any more
- give an element something to fade in from, with `@starting-style`

---

## Where you'd use it

Where you want players to look without being asked. Nobody is touching any of these:

<p><img src="../../../images/css/core/18-animations/make.webp" alt="Four looping clips. A gold coin with a wolf on it turns over and over. Three dots bounce one after another while something loads. A message slides in from the side, waits, and slides out. A red exclamation mark bounces above a wizard" width="880"></p>

- **A coin to pick up:** it looks like it's turning, because it gets narrow and wide again.
- **Loading:** three dots share one animation. A negative delay starts each one at a different point in it.
- **A message:** it slides in, waits to be read, and leaves.
- **Someone with a quest:** a marker that bounces like a ball.

<details>
<summary>The CSS for these</summary>

**A coin to pick up**

```css
.coin {
    width: 120px; height: 120px;
    align-items: center; justify-content: center;
    border: 8px solid #ffe08a; border-radius: 60px; background: #d9a93f;
    animation: turn 0.6s ease-in infinite alternate;
}
.coin text { font-size: 62px; }
@keyframes turn {
from { transform: scale(1, 1); }
to { transform: scale(0.08, 1); }
}
```

**Loading**

```css
.dots { flex-direction: row; gap: 18px; }
.d {
    width: 34px; height: 34px;
    border-radius: 17px; background: #5fb4ff;
    animation: hop 1.2s ease-in-out infinite;
}
.d2 { animation-delay: -1s; }
.d3 { animation-delay: -0.8s; }
@keyframes hop {
from, 50%, to { transform: translateY(0); opacity: 0.4; }
25% { transform: translateY(-34px); opacity: 1; }
}
```

**A message**

```css
.toast {
    width: 230px;
    flex-direction: row; align-items: center; gap: 14px;
    padding: 14px;
    border: 2px solid #ffd257; border-radius: 16px; background: #1d2431;
    animation: visit 2.4s ease-in-out infinite;
}
.i { font-size: 40px; }
.n { color: #ffd257; font-weight: bold; }
@keyframes visit {
from, to { transform: translateX(280px); }
25%, 75% { transform: translateX(0); }
}
```

**Someone with a quest**

```css
.col { align-items: center; gap: 10px; }
.man { font-size: 86px; }
.mark { animation: ball 0.6s ease-out infinite alternate; }
.mark text { font-size: 46px; }
@keyframes ball {
from { transform: translateY(6px); }
to { transform: translateY(-16px); }
}
```

</details>

---

## What an animation is

Think of a flipbook. You don't draw every page. You draw the man standing and the man at the top of his jump, and the
pages between are just the way from one to the other.

A CSS animation is in the same two halves:

- **`@keyframes`** is the drawings: what the element looks like at the start, at the end, and at any moment between that
  matters to you. You give the set a name.
- **`animation`** is somebody flipping the book: it goes in a rule, and says *play that set on these elements, and take
  this long about it.*

CrystalGUI draws all the pages between.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** It teaches `transition` and
  [transform](../reference/motion/transforms.md#transform), and you'll use both.
- **A fresh copy of [the starter quest board](00-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. You won't touch the Java.

---

## Make the emeralds breathe

### 1. Draw the two ends

First, the drawings. We want an emerald its ordinary size, and the same emerald a little bigger. Add this to the end of
`quest.css`, and save:

```css
@keyframes breathe {
    from {
        transform: scale(1);
    }

    to {
        transform: scale(1.2);
    }
}
```

`breathe` is a name you've made up. `from` is the first drawing and `to` is the last, and inside each one is ordinary
CSS: `scale(1)` is its normal size, and `scale(1.2)` is a fifth bigger.

**You should see:** nothing at all. **That's right.** You've drawn a flipbook and put it on the table. No rule has asked
for it yet.

**If you don't:** if something on the board did change, check that both halves are inside the `@keyframes` braces.

### 2. Play it

Now somebody has to flip it. Add this below the keyframes. **It won't look right yet**, and it's worth seeing why:

```css
.item {
    animation: breathe 1.2s infinite;
}
```

Three words: **which** keyframes, **how long** one play takes, and **how many times**. `infinite` means it never stops.
`.item` is the starter's class for an emerald and the frame around it. The starter already has a rule for `.item`, and
this one only adds `animation`, so the two work together.

Save, and watch an emerald for a few seconds.

**You should see:** the emerald, frame and all, swells up over a second or so, then snaps back to small, and swells again. It's less
*breathing* and more *hiccups*.

<img src="../../../images/css/core/18-animations/step-2.webp" alt="A clip of the bottom row of Feed the wolves. The emerald and its frame swell up over a second, then jump straight back to their normal size, and swell again" width="268">

**If you don't:** if nothing moves, compare the name in `animation` with the name after `@keyframes`. They have to be
spelled the same, and a name that matches nothing plays nothing, without complaint.

### 3. Let it come back down

The keyframes only go one way, from small to big. When a play ends, the next one starts from `from` again, and that's
the snap. We could draw the way back down, or we could ask for every other play to run backwards. That's one word:

```css
.item {
    animation: breathe 1.2s infinite alternate;
}
```

`alternate` plays forwards, then backwards, then forwards.

**You should see:** both emeralds grow and shrink smoothly, over and over, without you touching anything.

<img src="../../../images/css/core/18-animations/step-3.webp" alt="A clip of the bottom row of Feed the wolves. The emerald and its frame grow and shrink smoothly, with no jump" width="268">

**If you don't:** check `alternate` is on the same line, before the `;`.

That's an animation. The rest is deciding when.

---

## Decide when it plays

### 4. Stop once it's accepted

Press **Accept** on *Feed the wolves*. Its emerald is still breathing at you, as if the reward were still waiting to be
claimed. It should only breathe while its quest is waiting.

An animation belongs to the rule it's in, so **it plays for as long as the rule chooses the element.** We only need a
rule that stops choosing the emerald of an accepted quest. When you press **Accept**, the board's Java gives that quest's
panel the class `accepted`. So change the selector of the rule you added:

```css
.panel:not(.accepted) .item {
    animation: breathe 1.2s infinite alternate;
}
```

Read it from the right: *an emerald inside a panel that isn't accepted.* [:not()](../reference/selectors/selectors.md#not) chooses what doesn't match what's in
its brackets. [Lesson 4, Select elements by their order, contents and attributes](04-select-by-order-contents-and-attributes.md#4-leave-elements-out-with-not)
has the rest of it.

Save, then close the board's window and open it again, so both quests are unaccepted. Press **Accept** on one of them.

**You should see:** that quest's emerald goes still, and the other carries on breathing.

<img src="../../../images/css/core/18-animations/step-4.webp" alt="A clip of the two quest panels, both emeralds breathing. The mouse moves to the Accept button on Feed the wolves and presses it. That quest's emerald goes still, and the one on Find the lost wolf carries on breathing" width="582">

**If you don't:** check the space between `)` and `.item`. The emerald is inside the panel, not the panel itself.

### 5. Play something once

Accepting a quest should feel like something. As you saw in step 4, pressing **Accept** gives the quest's panel the class
`accepted`, so a rule for `.panel.accepted` starts choosing the panel at exactly that moment.

We want the panel to get a touch bigger and come back, once. This time the interesting drawing is in the **middle**, and
a percentage names a moment in between: `50%` is halfway through. Add both to the end of the file:

```css
@keyframes cheer {
    50% {
        transform: scale(1.06);
    }
}

.panel.accepted {
    animation: cheer 0.5s ease-out;
}
```

There's no `from` or `to`. **Leave an end out and the element's own style is used for it,** so this goes from however
the panel looks, up to `scale(1.06)`, and back. There's no `infinite` either, so it plays once. `ease-out` makes it slow
down as it arrives at each drawing.

Save, and press **Accept**.

**You should see:** that quest's panel gives one small hop and settles.

<img src="../../../images/css/core/18-animations/step-5.webp" alt="A clip of the two quest panels. The mouse presses Accept on Feed the wolves, and that whole panel grows a little and settles back, once" width="582">

**If you don't:** if nothing happens, check that `.panel.accepted` has no space in it. With a space, it asks for
something accepted *inside* a panel.

To see it again, close the board's window and open it again. It's a lot of character for seven lines.

---

## Fade in

### 6. Give the quests something to appear from

Close the board's window and open it again. The two quests are simply there, all at once, as if they'd been dropped on
the board. A fade would be nicer, and you know how to fade: a `transition` on `opacity`.

The trouble is what it would fade **from**. A transition goes from an element's old style to its new one, and a panel
that's only just been made has no old style. **`@starting-style` gives it one.** Add this to the end of the file:

```css
.panel {
    transition: opacity 0.4s;
}

@starting-style {
    .panel {
        opacity: 0;
    }
}
```

The first rule says *change opacity gradually*. The second says *when a panel first appears, pretend its opacity was `0`
a moment ago*. It's only used for that first moment, so it never makes a panel see-through later.

Save, then close the board's window and open it again.

**You should see:** both quests fade in over a moment as the board opens, where they used to pop in.

<img src="../../../images/css/core/18-animations/step-6.webp" alt="A clip of the Wolf quest window as it opens. At first the board has its heading, search box and progress bar but no quests. The two quest panels fade in over a moment" width="636">

**If you don't:** you need both rules. Without the transition there's nothing to do the fading, and without
`@starting-style` there's nothing to fade from.

---

## The words you can add

For looking up later. All of these can go in the same `animation` line, in any order, except that the first time is how
long a play takes and the second is how long to wait:

| You want | Add | For example |
|---|---|---|
| it to wait before starting | a second time | `animation: cheer 0.5s 1s` |
| three plays | a number | `animation: cheer 0.5s 3` |
| every other play backwards | `alternate` | `animation: breathe 1s infinite alternate` |
| a steady speed | `linear` | `animation: breathe 1s linear infinite` |
| it to stay how it ended | `forwards` | `animation: cheer 0.5s forwards` |
| it frozen for now | `paused` | `animation: breathe 1s infinite paused` |

[Animations](../reference/motion/animations.md) has each of them, with a clip, and [Scroll-driven
animations](../reference/motion/scroll-driven-animations.md) plays the same keyframes as a player scrolls.

---

## Try it yourself

Make the number in the status strip, *0 of 2*, fade between bright and dim, forever, slowly. It has the class `count`,
and how see-through an element is comes from `opacity`, where `1` is solid.

<details>
<summary>The answer</summary>

Add this to the end of `quest.css`:

```css
@keyframes glimmer {
    to {
        opacity: 0.35;
    }
}

.count {
    animation: glimmer 2s infinite alternate;
}
```

`from` is left out, so it starts at the number's own opacity, which is solid. To undo it, delete both blocks.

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

@keyframes breathe {
    from {
        transform: scale(1);
    }

    to {
        transform: scale(1.2);
    }
}

.panel:not(.accepted) .item {
    animation: breathe 1.2s infinite alternate;
}

@keyframes cheer {
    50% {
        transform: scale(1.06);
    }
}

.panel.accepted {
    animation: cheer 0.5s ease-out;
}

.panel {
    transition: opacity 0.4s;
}

@starting-style {
    .panel {
        opacity: 0;
    }
}
```

</details>

---

## You can now

- describe a movement with `@keyframes`, and play it with `animation`
- loop one smoothly with `alternate`, or play one once
- start and stop an animation by choosing when its rule applies
- fade an element in when it appears, with `@starting-style`

---

## Next

There's one thing on the board you haven't touched: the shapes of its letters.
[Lesson 19, Fonts: use your own](19-fonts.md) puts a medieval font on the heading, with a fallback in case it's missing. As
always, copy a fresh starter first.
