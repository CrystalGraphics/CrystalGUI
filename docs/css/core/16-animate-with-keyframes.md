---
title: Animate with @keyframes, for movement that starts on its own
description: Make your quest board's Accept buttons breathe, make a quest cheer when it's accepted, and fade the quests in when the board opens.
sidebar_position: 16
kind: lesson
---

# Animate with @keyframes, for movement that starts on its own

<!-- remake: python tools/studio/studio.py take css/core/16-animate-with-keyframes -->

The [starter quest board](00-get-the-starter-quest-board.md) already moves a little. An **Accept** button changes colour
smoothly when you point at it, because of a `transition`. But a transition waits for something to change. Leave the
board alone and nothing on it will ever move, including the two buttons you'd quite like players to notice.

**An animation doesn't wait.** In this lesson you'll make those buttons grow and shrink gently by themselves, stop once
they've been pressed, and have a quest give a little hop when it's accepted. At the end, the quests will fade in when the
board opens.

Here are the quests at the end of the lesson. Nobody is touching anything:

<img src="../../../images/css/core/16-animate-with-keyframes/finished.webp" alt="A clip of the two quest panels. Both Accept buttons slowly grow a little bigger and shrink back, over and over" width="582">

**Get ready to:**

- describe a movement once, with `@keyframes`
- play it on an element, forever or once, with `animation`
- stop it when there's no reason for it any more
- give an element something to fade in from, with `@starting-style`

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
- **A fresh copy of [the starter quest board](00-get-the-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. You won't touch the Java.

---

## Make the buttons breathe

### 1. Draw the two ends

First, the drawings. We want a button its ordinary size, and the same button a little bigger. Add this to the end of
`quest.css`, and save:

```css
@keyframes breathe {
    from {
        transform: scale(1);
    }

    to {
        transform: scale(1.1);
    }
}
```

`breathe` is a name you've made up. `from` is the first drawing and `to` is the last, and inside each one is ordinary
CSS: `scale(1)` is its normal size, and `scale(1.1)` is a tenth bigger.

**You should see:** nothing at all. **That's right.** You've drawn a flipbook and put it on the table. No rule has asked
for it yet.

**If you don't:** if something on the board did change, check that both halves are inside the `@keyframes` braces.

### 2. Play it

Now somebody has to flip it. Add this below the keyframes. **It won't look right yet**, and it's worth seeing why:

```css
.accept {
    animation: breathe 1.2s infinite;
}
```

Three words: **which** keyframes, **how long** one play takes, and **how many times**. `infinite` means it never stops.

Save, and watch a button for a few seconds.

**You should see:** the button swells up over a second or so, then snaps back to small, and swells again. It's less
*breathing* and more *hiccups*.

<img src="../../../images/css/core/16-animate-with-keyframes/step-2.webp" alt="A clip of the bottom row of Feed the wolves. The Accept button swells up over a second, then jumps straight back to its normal size, and swells again" width="268">

**If you don't:** if nothing moves, compare the name in `animation` with the name after `@keyframes`. They have to be
spelled the same, and a name that matches nothing plays nothing, without complaint.

### 3. Let it come back down

The keyframes only go one way, from small to big. When a play ends, the next one starts from `from` again, and that's
the snap. We could draw the way back down, or we could ask for every other play to run backwards. That's one word:

```css
.accept {
    animation: breathe 1.2s infinite alternate;
}
```

`alternate` plays forwards, then backwards, then forwards.

**You should see:** both buttons grow and shrink smoothly, over and over, without you touching anything.

<img src="../../../images/css/core/16-animate-with-keyframes/step-3.webp" alt="A clip of the bottom row of Feed the wolves. The Accept button grows and shrinks smoothly, with no jump" width="268">

**If you don't:** check `alternate` is on the same line, before the `;`.

That's an animation. The rest is deciding when.

---

## Decide when it plays

### 4. Stop once it's pressed

Press **Accept** on *Feed the wolves*. The button is disabled now, and it's still breathing at you, asking to be pressed
again. It should only breathe while it can be pressed.

An animation belongs to the rule it's in, so **it plays for as long as the rule chooses the element.** We only need a
rule that stops choosing a disabled button. Change the selector:

```css
.accept:enabled {
    animation: breathe 1.2s infinite alternate;
}
```

`:enabled` is a state: it's true of a button until something disables it.

Save, then close the board's window and open it again, so both quests are unaccepted. Press one of the two buttons.

**You should see:** the button you pressed goes still, and the other carries on breathing.

<img src="../../../images/css/core/16-animate-with-keyframes/step-4.webp" alt="A clip of the two quest panels, both Accept buttons breathing. The mouse moves to the Accept button on Feed the wolves and presses it. That button goes still, and the one on Find the lost wolf carries on breathing" width="582">

**If you don't:** check there's no space before `:enabled`.

### 5. Play something once

Accepting a quest should feel like something. When the button is pressed, the board's Java gives that quest's panel the
class `accepted`, so a rule for `.panel.accepted` starts choosing the panel at exactly the right moment.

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

<img src="../../../images/css/core/16-animate-with-keyframes/step-5.webp" alt="A clip of the two quest panels. The mouse presses Accept on Feed the wolves, and that whole panel grows a little and settles back, once" width="582">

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

<img src="../../../images/css/core/16-animate-with-keyframes/step-6.webp" alt="A clip of the Wolf quest window as it opens. At first the board has its heading, search box and progress bar but no quests. The two quest panels fade in over a moment" width="636">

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
        transform: scale(1.1);
    }
}

.accept:enabled {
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

Your stylesheet is getting longer, and some of it, such as how a button looks, would suit every app in your mod. [Lesson
17: Bring other stylesheets and pictures into your CSS, with @import and
url()](17-bring-in-other-stylesheets-and-pictures-with-import-and-url.md) moves those styles into a file of their own,
and shows a picture from Minecraft on a quest panel. It starts from a fresh copy of the starter.
