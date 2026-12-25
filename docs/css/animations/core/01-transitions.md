---
title: "Transitions: glide from one look to another"
description: Make a settings panel's switches slide and its section fold open, by telling CrystalGUI to draw every look in between.
sidebar_position: 1
kind: lesson
---

# Transitions: glide from one look to another

<!-- remake: python tools/studio/studio.py take css/animations/core/01-transitions -->

Your app works. Press a switch, and it's on. But it goes from off to on in no time at all, and everything about it feels a bit cheap.

These two panels are the same app. The one on the right has a few more lines of CSS:

<p><img src="../../../../images/css/animations/core/01-transitions/opening.webp" alt="Two copies of a dark settings panel, used by two pointers at the same moment. On the left, a switch turns green at once and a section called Speakers snaps open. On the right, the switch's knob slides across as it turns green, and Speakers folds open smoothly while its arrow turns" width="720"></p>

**Get ready to:**

- make a colour change glide
- slide a switch's knob, and give each change a time of its own
- fold a section open, however tall it is
- close it faster than it opens

---

## Where you'd use it

<p><img src="../../../../images/css/animations/core/01-transitions/uses.webp" alt="A clip of six small UIs that glide: a question that folds open to its answer, a sidebar that narrows to its icons, a line that slides under the next tab, a cinema seat that turns from grey to blue, a volume bar that gets thicker, and a search box that grows" width="866"></p>

---

## What a transition is

Your CSS already has two looks for a switch: one when it's off, and one when it's on. When the switch gets its second look, CrystalGUI swaps them at once.

**A transition tells it to draw the looks in between as well.** You never write those. You only say what should change gradually, and how long it takes:

<p><img src="../../../../images/css/animations/core/01-transitions/between.webp" alt="The same switch at seven moments, from grey with its knob on the left to green with its knob on the right. Under the first and the last it says you wrote this. Under the five between them it says CrystalGUI" width="866"></p>

---

## What you need

- **[Introduction to CSS](../../introduction/01-introduction-to-css.md), finished.** Its last lessons made a button's gold change gradually. You'll start from there.
- **A fresh copy of [this lesson's mod](../../../../examples/css/animations/core/01-transitions/),** open in the game. Copy the whole folder to a new place, such as `my-settings`,
  start the game from there, and open *Sound & screen* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/settings.css`,** open in your editor. It's the only file you'll change. Save it after each step, and the open window follows.
  A rule that isn't in the file yet goes at its end. For the others, each step says which rule to change.

### What's in the mod

Everything works already, and nothing glides. Press the switches, and press *Speakers*:

<p><img src="../../../../images/css/animations/core/01-transitions/start.webp" alt="The Sound & screen window, dark, with a moon at the top. Under it are three rows with switches, Night mode, Game sounds and Friends can join, and a row called Speakers with an arrow" width="400"></p>

The Java only adds and takes away classes. A press on a row gives its switch the class `on`, and a press on *Speakers* gives that section the class `open`. The rest is CSS.

---

## The switch

### 1. Make the colour glide

This is the switch's look when it's off, and there's another rule, `.toggle.on`, that makes it green. Its last line here is new, so add it:

```css
.toggle {
    justify-content: center;
    width: 46px;
    height: 28px;
    padding: 0 4px;
    border-radius: 14px;
    background: #8a93a8;
    transition: background-color 0.2s;
}
```

Read it aloud: ***"when the background colour changes, take 0.2 seconds over it."***

- **`background-color`** is what should change gradually. That's the property's full name. `background` works too.
- **`0.2s`** is how long. A fifth of a second doesn't sound like much, but it's plenty for a switch that people press all day.

**You should see:** the green fades in, and fades out again.

<p><img src="../../../../images/css/animations/core/01-transitions/step-1.webp" alt="A close-up clip of the Game sounds row. The pointer presses it, and the switch fades from green to grey, then back to green. Its knob stays on the left" width="520"></p>

**If you don't:** check the line's spelling. If there's a mistake in the name, the log says `transition names`, then what you wrote.

Is it too quick to see? Write `2s` for a moment, and put `0.2s` back when you've had a good look. Do that whenever you want to see what's really going on.

---

### 2. Slide the knob

The colour changes, but the knob hasn't moved. **`translate`** moves an element without disturbing anything beside it. Give it two lengths: how far to the right, then how far down.

How far does this knob have to go? The switch is `46px` wide, with `4px` of padding at each end. That leaves `38px`, and the knob takes up `20px` of it. So there are `18px` left to travel. This is a new rule, for the end of the file:

```css
.toggle.on .knob {
    translate: 18px 0;
}
```

There's no space in **`.toggle.on`**. It's *one* element with both classes. After the space comes something inside it: ***"in a toggle that's on, the knob."***

The knob is a different element from the switch, so the switch's `transition` does nothing for it. The knob's own rule needs one, as its last line:

```css
.knob {
    width: 20px;
    height: 20px;
    border-radius: 10px;
    background: #d4d9e4;
    transition: translate 0.2s;
}
```

**You should see:** the knob slides across, while the colour changes behind it.

<p><img src="../../../../images/css/animations/core/01-transitions/step-2.webp" alt="A close-up clip of the same row. The knob slides to the left as the switch turns grey, and back to the right as it turns green" width="520"></p>

**If you don't:** if it jumps, look at which rule your `transition` is in. It belongs in `.knob`, the look that the knob always has.

There's more to `translate`, and to its friends that turn and grow things. That's all of [Lesson 2: Transforms: move, turn, grow and flip an element](02-transforms.md).

---

### 3. Give two changes their own times

A grey knob on a green switch looks a little sad. Make it white when it's on:

```css
.toggle.on .knob {
    translate: 18px 0;
    background: #ffffff;
}
```

Save that, and press the switch. It slides, but its white arrives at once, because its `transition` only knows about `translate`. So tell it about both, in `.knob`, with a comma between them:

```css
.knob {
    width: 20px;
    height: 20px;
    border-radius: 10px;
    background: #d4d9e4;
    transition: translate 0.2s, background-color 0.4s;
}
```

Each has its own time. The knob lands first, and goes on getting whiter for a moment, like a lamp warming up.

**You should see:** the knob slides across, then finishes turning white after it has arrived.

<p><img src="../../../../images/css/animations/core/01-transitions/step-3.webp" alt="A close-up clip of the row. The knob slides across to the right, and goes on brightening to white for a moment after it has arrived" width="520"></p>

**If you don't:** if neither of them glides any more, look for the comma. Without it, the whole line is thrown away, and the log says so.

You could write `all 0.4s` instead, and *everything* about the knob would change gradually. It's better to name what you want. Otherwise, something you add next month will glide too, and you won't know why.

**That's a real switch.** You can use these three rules in anything you make. CrystalGUI has one ready to use as well, `Switch`, and it's made in much the same way.

---

## The section that folds open

### 4. Try to open it slowly

*Speakers* has two rows in it, inside an element with the class `drawer`. When it's shut, the drawer is `0` tall. When it's open, it's `auto`: as tall as whatever's in it.

You know what to do. Its height changes, so give it a transition:

```css
.drawer {
    height: 0;
    overflow: hidden;
    transition: height 0.3s;
}
```

**You should see:** *Speakers* still jumps open. **That's right.** There's nothing wrong with your line.

<p><img src="../../../../images/css/animations/core/01-transitions/step-4.webp" alt="A clip of the lower half of the panel. The pointer presses Speakers, and two rows, Volume and Output, appear under it at once" width="520"></p>

**If you don't:** if it's open all the time now, look for the `;` after `height: 0`.

Think about what CrystalGUI has to do. It has to draw every height between `0` and `auto`. What's halfway between a number and a *word*?

---

### 5. Let it work out how tall `auto` is

`auto` does have a number behind it. CrystalGUI just has to measure the drawer first, and it only does that if you allow it. Add this line to `.page`:

```css
    interpolate-size: allow-keywords;
```

*Interpolate* means *work out what's in between*, and a word like `auto` is called a keyword. So the line says: ***"you may work out sizes in between, even for keywords."***

It counts for everything inside the page. So you only write it once, and every section you add later can fold open too.

**You should see:** the drawer folds open, and folds shut again.

<p><img src="../../../../images/css/animations/core/01-transitions/step-5.webp" alt="A clip of the lower half of the panel. Speakers folds open, uncovering Volume and Output from the top down, then folds shut" width="520"></p>

**If you don't:** check that the line is in `.page`, which the drawer is inside. In `.speakers.open .drawer` it's too late for the way back.

You never told it a number, and that's the best part. Add ten more rows to the drawer, and it still opens to exactly the right height.

---

### 6. Fade the words in, a moment later

What keeps the rows from showing while the drawer is shut? It's the other line in that rule: `overflow: hidden` cuts off whatever doesn't fit. **Take it out for a moment, and guess what a shut drawer looks like.** Then put it back.

<p><img src="../../../../images/css/animations/core/01-transitions/spill.webp" alt="The lower half of the panel with Speakers shut. Volume and Output hang out below its row all the same" width="520"></p>

Cutting the words in half as the drawer opens isn't very pretty, though. Let the drawer open a little first, and *then* fade them in. Start from `opacity: 0`, which is completely see-through, and end at `1`, which is solid. The first rule gets two times, and both get an `opacity`:

```css
.drawer {
    height: 0;
    overflow: hidden;
    opacity: 0;
    transition: height 0.3s, opacity 0.2s 0.1s;
}
```

```css
.speakers.open .drawer {
    height: auto;
    opacity: 1;
}
```

`opacity` has **two** times. The first is always how long it takes, and the second is always how long it waits before it starts. So this one says: ***"wait 0.1 seconds, then take 0.2."***

**You should see:** the drawer opens first, and its words appear just after.

<p><img src="../../../../images/css/animations/core/01-transitions/step-6.webp" alt="A clip of the lower half of the panel. Speakers folds open, and Volume and Output fade in just behind it. They fade out as it folds shut" width="520"></p>

**If you don't:** if the words never come, look for the `opacity: 1` in the second rule.

---

### 7. Close it faster than it opens

When people open something, they want to see where it came from. When they close it, they're done with it, and they'd like it gone. So give each way a transition of its own. Which rule needs the slow one?

You met the answer in the Introduction, when you made **Accept** glide: CrystalGUI looks at the `transition` of the look it's going **to**. When *Speakers* opens, that's `.speakers.open .drawer`. When it shuts, it's `.drawer`. Try to fill in the times yourself before you read on:

```css
.speakers.open .drawer {
    height: auto;
    opacity: 1;
    transition: height 0.3s, opacity 0.2s 0.1s;
}
```

```css
.drawer {
    height: 0;
    overflow: hidden;
    opacity: 0;
    transition: height 0.15s, opacity 0.1s;
}
```

**You should see:** it opens just as before, and shuts in half the time.

<p><img src="../../../../images/css/animations/core/01-transitions/step-7.webp" alt="A clip of the lower half of the panel. Speakers folds open smoothly, then folds shut twice as fast" width="520"></p>

**If you don't:** if it opens quickly and shuts slowly, you have them the wrong way round.

Now press it twice, quickly. It doesn't wait until it's open. It turns round from wherever it is.

---

### 8. Turn the arrow

One thing is still jumping about: the little arrow. It should point down when the section's open, and that's a quarter of a turn. `rotate` turns an element, and a whole turn is `360deg`. Here's another new rule:

```css
.speakers.open .arrow {
    rotate: 90deg;
}
```

You've written four transitions by now. Write this one yourself, in `.arrow`, for `0.2s`. Then compare:

```css
.arrow {
    width: 18px;
    height: 18px;
    overlay: icon("crystalgui:emoji/chevron-right");
    transition: rotate 0.2s;
}
```

**You should see:** the arrow turns down as the drawer opens, and back up as it shuts.

<p><img src="../../../../images/css/animations/core/01-transitions/step-8.webp" alt="A clip of the lower half of the panel. As Speakers opens, the arrow at the end of its row turns a quarter of the way round to point down. It turns back as the section shuts" width="520"></p>

**If you don't:** if it points the wrong way, look for a minus. `-90deg` turns it to the left.

---

## When not to use one

- **Something that people have to notice at once,** such as an error. Don't make them wait for it to fade in.
- **A long one, on something they do often.** `0.2s` feels quick, and half a second starts to feel slow by the tenth time.
- **A size, on something that's changing all the time.** Each frame of a changing `height` moves everything under it, so there's more to work out. `translate`, `rotate`, `opacity` and
  colours don't move anything else, and cost far less.

To switch a transition off, write `transition: none`.

**It still jumps?** [Lesson 15: Mistakes: find out why it doesn't move, or stutters](15-mistakes.md) goes through the reasons one at a time.

---

## Try it yourself

**Press *Night mode*.** The whole panel goes from night to day, and it does it at once: the background, the words, the rows, the sky, and a moon that's suddenly a sun.

**Make the sun rise.** Everything it needs is in the stylesheet already: there's a look for the day, and one for the night. You only have to find the rules that every element *always* has, and give each one a transition.

The dark circle that makes the moon a crescent has the class `bite`. It changes its place **and** its colour.

<details>
<summary>Show the answer</summary>

```css
.page {
    width: 100%;
    height: 100%;
    padding: 20px;
    gap: 10px;
    background: #eef1f7;
    color: #232a3b;
    interpolate-size: allow-keywords;
    transition: background-color 0.6s, color 0.6s;
}

.row {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
    height: 48px;
    padding: 0 16px;
    border-radius: 12px;
    background: #ffffff;
    cursor: pointer;
    transition: background-color 0.6s;
}

.sky {
    align-items: center;
    justify-content: center;
    height: 96px;
    border-radius: 16px;
    background: #8ccbf5;
    transition: background-color 0.6s;
}

.sun {
    width: 48px;
    height: 48px;
    border-radius: 24px;
    background: #ffd257;
    overflow: hidden;
    transition: background-color 0.6s;
}

.bite {
    width: 48px;
    height: 48px;
    border-radius: 24px;
    background: #8ccbf5;
    translate: 48px -48px;
    transition: translate 0.6s, background-color 0.6s;
}
```

<p><img src="../../../../images/css/animations/core/01-transitions/answer.webp" alt="A clip of the whole panel. The pointer presses Night mode, and the panel brightens from night to day. The sky turns blue, and a shadow slides off the moon, which turns into a golden sun. Another press brings the night back" width="400"></p>

The words needed nothing of their own. They get their colour from the page, so when the page's glides, theirs does too.

</details>

---

## The finished files

This is the file you changed. The rest are the same as in the mod you started with.

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/settings.css</code></summary>

```css
/* The looks. Nothing here moves yet */

.page {
    width: 100%;
    height: 100%;
    padding: 20px;
    gap: 10px;
    background: #eef1f7;
    color: #232a3b;
    interpolate-size: allow-keywords;
}

.page * {
    font-size: 17px;
}

.night {
    background: #151922;
    color: #e8ecf6;
}

.row {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
    height: 48px;
    padding: 0 16px;
    border-radius: 12px;
    background: #ffffff;
    cursor: pointer;
}

.night .row {
    background: #212736;
}

.toggle {
    justify-content: center;
    width: 46px;
    height: 28px;
    padding: 0 4px;
    border-radius: 14px;
    background: #8a93a8;
    transition: background-color 0.2s;
}

.toggle.on {
    background: #2fae74;
}

.knob {
    width: 20px;
    height: 20px;
    border-radius: 10px;
    background: #d4d9e4;
    transition: translate 0.2s, background-color 0.4s;
}

.arrow {
    width: 18px;
    height: 18px;
    overlay: icon("crystalgui:emoji/chevron-right");
    transition: rotate 0.2s;
}

.drawer {
    height: 0;
    overflow: hidden;
    opacity: 0;
    transition: height 0.15s, opacity 0.1s;
}

.speakers.open .drawer {
    height: auto;
    opacity: 1;
    transition: height 0.3s, opacity 0.2s 0.1s;
}

.detail {
    flex-direction: row;
    justify-content: space-between;
    padding: 12px 16px 2px 16px;
}

.value {
    color: #7d879e;
}

.sky {
    align-items: center;
    justify-content: center;
    height: 96px;
    border-radius: 16px;
    background: #8ccbf5;
}

.night .sky {
    background: #1d2a55;
}

.sun {
    width: 48px;
    height: 48px;
    border-radius: 24px;
    background: #ffd257;
    overflow: hidden;
}

.night .sun {
    background: #e3e8f5;
}

.bite {
    width: 48px;
    height: 48px;
    border-radius: 24px;
    background: #8ccbf5;
    translate: 48px -48px;
}

.night .bite {
    background: #1d2a55;
    translate: 14px -8px;
}

.toggle.on .knob {
    translate: 18px 0;
    background: #ffffff;
}

.speakers.open .arrow {
    rotate: 90deg;
}
```

</details>

---

## You can now

- make any change of look glide, and say how long it takes
- give several changes a time each, and make one wait
- fold something open without knowing how tall it is
- make a movement different on the way back

---

## Next

You've already moved a knob and turned an arrow. [Lesson 2: Transforms: move, turn, grow and flip an element](02-transforms.md) goes the whole way: you'll lift a card, tilt it, and turn it over to see what's on its back.

**Use it today:** [the buttons guide](../guides/01-buttons.md) makes five kinds of button with it, and [the menus guide](../guides/04-menus-and-tabs.md) a sidebar, tabs and a menu.
