---
title: "Mistakes: find out why it doesn't move, or stutters"
description: Mend a page that's broken in six places, with three questions that find what's wrong with any movement.
sidebar_position: 15
kind: lesson
---

# Mistakes: find out why it doesn't move, or stutters

<!-- remake: python tools/studio/studio.py take css/animations/core/15-mistakes -->

You've written it, and you've saved it. And nothing moves. There's no red line, and nothing crashed. It sits there and looks at you.

A movement that goes wrong hardly ever complains. But there are only three things that can have happened to it, and in this lesson you'll learn to ask for them. Here's what you'll mend:

<p><img src="../../../../images/css/animations/core/15-mistakes/opening.webp" alt="Two clips of a bakery's order page side by side. On the left nothing moves but a loading bar: the van stands still, and what's in the bag jumps open. On the right the van drives between two stops, a dot beats on the stop it's at, the bag folds open, and a green note, paid, thank you, fades in" width="866"></p>

It's broken in six places, **on purpose.** Each one is a different kind of mistake.

**Get ready to:**

- see a list of everything that's moving in your app
- find a movement that never started
- find one that had nowhere to go
- find one that something else is holding on to

---

## Where you'd meet it

<p><img src="../../../../images/css/animations/core/15-mistakes/pairs.webp" alt="A clip of six pairs of small shapes, wrong on the left and right on the right. One jumps where the other glides. One blinks on where the other fades in. One stutters where the other is smooth. One stands still where the other beats. One plays once where the other goes on. One springs back where the other stays" width="866"></p>

---

## Three questions

Think of a race. You're at the finish, and nobody comes. What could it be?

<p><img src="../../../../images/css/animations/core/15-mistakes/questions.webp" alt="Three cards. 1, did it start? A runner is ready to go, beside a traffic light that's red. 2, does it have somewhere to go? The finish is right where the runner stands. 3, is something else winning? A lever with one arrow pulling to the left, and one to the right" width="866"></p>

1. **Did it start?** Perhaps nobody told them to run.
2. **Does it have somewhere to go?** If the finish is where they stand, they've arrived, and you've seen nothing.
3. **Is something else winning?** Perhaps somebody's holding on to their shirt.

Ask them in this order. The first is the quickest to answer.

---

## What you need

- **[Lesson 5: Keyframes: draw a movement that plays by itself](05-keyframes.md) and [Lesson 1: Transitions: glide from one look to another](01-transitions.md), read.** Two of the mistakes come from [Lesson 4](04-appear-and-leave.md) and [Lesson 6](06-timing.md), and it says so there.
- **A fresh copy of [this lesson's mod](../../../../examples/css/animations/core/15-mistakes/),** open in the game. Copy the whole folder to a new place, such as
  `my-order`, start the game from there, and open *Your order* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/order.css`,** open in your editor. Every mistake is in there. The Java's fine.
- **The game's log, where you can see it.** It's the console you started the game from, and it's also the file `logs/latest.log` in the folder that the game runs in.

### What's in the mod

A bakery's page about your order: four stops with a van, what's in the bag, a button to pay with, and one to call them:

<p><img src="../../../../images/css/animations/core/15-mistakes/start.webp" alt="The Your order window, cream-coloured. The title says: your bread is on its way. A brown van stands above a line with four stops: ordered, in the oven, on its way, enjoy. Under it are a white panel, what's in the bag, a button, pay 9.60, a loading bar and an orange button, call the bakery" width="460"></p>

---

## Did it start?

### 1. Find the van

The van should drive from the oven to you. It stands still. So ask the first question. There's a list you can look at, of **everything that's moving**. Press **F9**. That opens the *Frame Profiler*, one of CrystalGUI's own
tools. Choose its tab **Animations**, and then *Your order* in the row at the top.

<p><img src="../../../../images/css/animations/core/15-mistakes/tab-before.webp" alt="The Animations tab. It lists three CSS animations with their names, what they're on and whether they're running: beat on the dot, load on the bar, and arrive on the button. Arrive has a slider. None is called drive" width="520"></p>

Each row's a movement: its name, what it's on, and how far it is. One that has an end has a slider, and you can pull it back and forth. Now look for the van. In the CSS, its movement is called `drive`.

**It isn't in the list.** So it never started. Whatever you do to its keyframes now, you'd be wasting your time. Why didn't it start? Ask the log. Search it for `drive`:

```text
plays 'drive', and no @keyframes has that name
```

There's a rule that wants to play `drive`, but nothing's called that. Look at the `@keyframes` below the van. Do you see it?

<details>
<summary>The answer</summary>

It says `drvie`. Two letters have changed places:

```css
@keyframes drive {
    to {
        translate: 98px 0;
    }
}
```

</details>

**You should see:** the van drives off. In the list, there's a new row: `drive`.

<p><img src="../../../../images/css/animations/core/15-mistakes/step-1.webp" alt="A clip of the order page. The van drives from the oven to the next stop and back, over and over" width="460"></p>

**If you don't:** the name has to be the same in both places, letter by letter.

---

### 2. Give the dot some time

The third stop is where your bread is now, so its dot should beat. It's bigger than the others, but it stands still. This one **is** in the list. Look at the line under its name:

```text
finished  ·  0 / 0 ms  ·  linear
```

**`finished`**, after **`0 ms`**. It did start, and it was over before you could blink. That's why it's big: it's at its end. How long did you tell it to take? Look at the line:

```css
    animation: beat ease-in-out infinite alternate both;
```

There's no time in it. It isn't a mistake, so nobody complains: without a time, it's `0s`. Put one in. The whole rule is now:

```css
.here .dot {
    background: #d6713c;
    animation: beat 0.8s ease-in-out infinite alternate both;
}
```

**You should see:** the dot swells and shrinks.

<p><img src="../../../../images/css/animations/core/15-mistakes/step-2.webp" alt="A clip of the order page. The orange dot at on its way grows and shrinks, and the van drives above it" width="460"></p>

**If you don't:** it's `0.8s`, with the `s`. A bare `0.8` isn't a time, and the log says so.

---

## Does it have somewhere to go?

### 3. Let the bag fold open

Press *What's in the bag*. It jumps open, though the rule has a `transition` for the height. Press again while you watch the list. No row turns up. So it doesn't start, but why? There's nothing in the log.

A transition goes from one number to another. What are the two here?

```css
.list {
    height: 0;
}

.bag.open .list {
    height: auto;
}
```

**`auto` isn't a number.** From `0` to *whatever it needs*, there's no halfway. You've met this one in [lesson 1](01-transitions.md#5-let-it-work-out-how-tall-auto-is), and you know what it takes. In `.page`:

```css
    interpolate-size: allow-keywords;
```

**You should see:** the bag folds open.

<p><img src="../../../../images/css/animations/core/15-mistakes/step-3.webp" alt="A clip of the order page. What's in the bag folds open and shows two loaves of rye and three cinnamon buns, then folds shut again" width="460"></p>

**If you don't:** it has to be on the list, or on something round it. `.page` is round everything.

---

### 4. Give the note a past

Press **Pay**. A green note comes: *Paid, thank you*. It should fade in and rise. The rule says so: `transition: opacity 0.4s, translate 0.4s`. It's just there.

It was `display: none` until now. So one frame ago, it didn't exist. **A transition goes from the old look to the new one, and something new has no old look.** Does that remind you of something? In
[lesson 4](04-appear-and-leave.md), you gave one a look from *before* it was there. Put this at the end of the file:

```css
@starting-style {
    .paid.shown {
        opacity: 0;
        translate: 0 10px;
    }
}
```

**You should see:** the note rises into its place.

<p><img src="../../../../images/css/animations/core/15-mistakes/step-4.webp" alt="A clip of the order page. The pointer presses Pay, and a green note, paid, thank you, fades in and rises beside the button" width="460"></p>

**If you don't:** it takes two pieces. The `transition` in `.paid` was there already, and it has to stay. And in the new block, the two lines are inside a rule, and that rule is inside `@starting-style`.

---

## Is something else winning?

### 5. Get the button back

Point at **Call the bakery**. It should grow a little, and there's a rule for it: `.call:hover { scale: 1.08; }`. The pointer changes, so it's noticed you. It just doesn't grow.

It moved when the window opened, though. It grew into its place, with `arrive`. Look at the list:

```text
finished  ·  400 / 400 ms  ·  linear
```

It's finished. But has it **let go**? The list doesn't say. The rule does:

```css
    animation: arrive 0.4s ease-out both;
```

**`both`** holds the last keyframe, for ever. In there, it says `scale: 1`. And **an animation beats every rule**, even one with `!important`. So your `:hover` says `1.08`, the finished animation says `1`, and the animation wins.

Does it have to hold the end? No. The button looks like that by itself. It only needs its first look while it waits:

```css
.page .call {
    align-self: flex-start;
    background: #d6713c;
    transition: scale 0.15s;
    animation: arrive 0.4s ease-out backwards;
}
```

**You should see:** the button grows under your pointer.

<p><img src="../../../../images/css/animations/core/15-mistakes/step-5.webp" alt="A clip of the order page. The pointer moves onto the orange button, call the bakery, and it grows a little. The pointer leaves, and it shrinks back" width="460"></p>

**If you don't:** is it `backwards` now, in the rule for `.page .call`? Don't let the list worry you: `arrive` stays in there, finished, for as long as a rule plays it. What's changed is that it isn't holding anything.

**Only hold what you need to hold.** If your keyframes end where the element is anyway, you never need `forwards` or `both`.

---

## It moves, but it stutters

### 6. Take the load off the bar

Now everything moves. Look at the thin bar at the bottom, while a big page is opening beside it, or a long list's being built. It gets stuck, and then it jumps. The van doesn't.

What's different? The list knows. The van's row says one more word at the end: **`compositor`**. The bar's doesn't.

- **The van changes its `translate`.** CrystalGUI has drawn it once. It only has to push the picture along. The window can do that by itself, even when your app's busy.
- **The bar changes its `width`.** On every frame, your app has to work out where everything goes, and draw the bar again. When it's busy, that waits.

Only **[translate, rotate, scale, transform](../../reference/motion/transforms.md) and [opacity](../../reference/images/filters.md#opacity)** can be pushed like that. So can you say the same thing with one of those? A bar that gets wider is a bar that's **stretched**, from its left edge:

```css
.fill {
    width: 408px;
    height: 8px;
    border-radius: 4px;
    background: #d6713c;
    transform-origin: left;
    animation: load 3s linear infinite;
}

@keyframes load {
    from {
        scale: 0 1;
    }
}
```

**You should see:** the same bar as before. That's right: it looks the same. But look at its row in the list. It says **`compositor`** at the end now, like the van's, so it doesn't wait for your app any more.

<p><img src="../../../../images/css/animations/core/15-mistakes/step-6.webp" alt="A clip of the lower part of the order page. The orange bar under loading the map fills evenly from left to right, and starts again" width="460"></p>

**If you don't:** if it grows from the middle, the `transform-origin` is missing. If its row doesn't say `compositor`, there's still a `width` in the keyframes.

**That's all six.** The page is alive.

---

## When it's something else

You see one of these, and you don't know why. Here's what it usually means, and where it's explained:

| What you see | What to check |
|---|---|
| **Nothing moves, and it isn't in the list** | its name, as in step 1. Then whether the rule reaches the element at all: give it a red `background` for a moment |
| **It jumps** | whether both ends are numbers, as in step 3. A gradient, or a variable, needs [@property](07-numbers-and-gradients.md) |
| **It only plays once** | whether you're taking its class off again. [Lesson 6](06-timing.md#9-take-the-class-off-when-its-over) does |
| **It flashes before it starts** | the `both`. During a delay, an element shows its own look, as in [lesson 6](06-timing.md) |
| **It springs back at the end** | whether it ends where the element is. If not, change the element, or hold it with `forwards` |
| **It's gone before it can fade out** | how it leaves. Something that's removed needs `:state(exiting)`, as in [lesson 4](04-appear-and-leave.md) |
| **The part it turns round is wrong** | the [transform-origin](02-transforms.md) |
| **Scrolling moves nothing** | whether there's anything to scroll, and whether an `overflow: hidden` is in between, as in [lesson 8](08-scroll-animations.md) |
| **A whole view jumps** | the log. Two elements share a `view-transition-name`, as in [lesson 9](09-view-transitions.md) |
| **It plays, and then sits in the corner** | whether you took the copy away, as in [lesson 11](11-make-animations.md) |

There's a list like this for the rest of CSS, too: [Find and fix mistakes](../../core/02-find-and-fix-mistakes.md).

---

## Try it yourself

**Break it again.** Put each of these in the van's rule, one after another. Close the window after each and open it again, so that everything starts from its beginning. Can you tell the three apart with only the list?

1. `animation: drive 2.4s paused;`
2. `animation: drive 2.4s 60s;`
3. `translate: 0 0;` in the keyframes

<details>
<summary>Show the answer</summary>

1. It's in the list, and it says **`paused`**. There's a **Play** button beside it.
2. It's in the list, it says **`running`**, and its time goes up. But look at where it's going: **`62400 ms`**. That's its `2.4s`, and a delay of a whole minute before it.
3. It's in the list, it's running, and its time goes up. Only the van doesn't move. So it has nowhere to go. That's the second question.

All three look the same on the page. In the list, they don't.

</details>

---

## The finished files

This is the file you changed. The Java is the same as in the mod you started with.

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/order.css</code></summary>

```css
/* Where your bread is. Six movements in here are broken, on purpose */

.page {
    width: 100%;
    height: 100%;
    padding: 24px 26px;
    gap: 18px;
    background: #fbf5ea;
    interpolate-size: allow-keywords;
}

.page * {
    color: #4a3826;
    font-size: 16px;
}

.page .title {
    font-size: 25px;
    font-weight: bold;
}

.page .small {
    color: #8c7a64;
    font-size: 14px;
}

.road {
    flex-direction: row;
    justify-content: space-between;
    width: 408px;
    height: 92px;
    padding-top: 48px;
}

.track {
    position: absolute;
    left: 46px;
    top: 54px;
    width: 316px;
    height: 4px;
    border-radius: 2px;
    background: #e2d4bd;
}

.stop {
    align-items: center;
    gap: 8px;
    width: 92px;
}

.stop text {
    font-size: 14px;
}

.dot {
    width: 16px;
    height: 16px;
    border-radius: 8px;
    background: #cbb996;
}

.van {
    position: absolute;
    left: 122px;
    top: 6px;
    width: 66px;
    height: 40px;
    background: url("mymod:textures/gui/van.svg") center / contain no-repeat;
    animation: drive 2.4s ease-in-out infinite alternate;
}

.here .dot {
    background: #d6713c;
    animation: beat 0.8s ease-in-out infinite alternate both;
}

@keyframes beat {
    to {
        scale: 1.5;
    }
}

.bag {
    width: 408px;
    border-radius: 12px;
    background: #ffffff;
    overflow: clip;
    cursor: pointer;
}

.row, .line {
    flex-direction: row;
    justify-content: space-between;
    align-items: center;
    height: 46px;
    padding: 0 18px;
}

.line {
    height: 34px;
}

.arrow {
    width: 9px;
    height: 9px;
    border-right: 3px solid #8c7a64;
    border-bottom: 3px solid #8c7a64;
    rotate: 45deg;
}

.list {
    height: 0;
    overflow: hidden;
    transition: height 0.3s;
}

.bag.open .list {
    height: auto;
}

.money {
    flex-direction: row;
    align-items: center;
    gap: 16px;
    height: 40px;
}

.page button {
    height: 40px;
    padding: 0 22px;
    border: none;
    border-radius: 20px;
    background: #4a3826;
    color: #ffffff;
}

.paid {
    display: none;
    transition: opacity 0.4s, translate 0.4s;
}

.paid.shown {
    display: flex;
}

.paid text {
    color: #2f8f5b;
    font-weight: bold;
}

.bar {
    width: 408px;
    height: 8px;
    border-radius: 4px;
    background: #ece0cb;
    overflow: hidden;
}

.fill {
    width: 408px;
    height: 8px;
    border-radius: 4px;
    background: #d6713c;
    transform-origin: left;
    animation: load 3s linear infinite;
}

@keyframes load {
    from {
        scale: 0 1;
    }
}

.page .call {
    align-self: flex-start;
    background: #d6713c;
    transition: scale 0.15s;
    animation: arrive 0.4s ease-out backwards;
}

.page .call:hover {
    scale: 1.08;
}

@keyframes arrive {
    from {
        scale: 0.6;
        opacity: 0;
    }
    to {
        scale: 1;
        opacity: 1;
    }
}

@keyframes drive {
    to {
        translate: 98px 0;
    }
}

@starting-style {
    .paid.shown {
        opacity: 0;
        translate: 0 10px;
    }
}
```

</details>

---

## You can now

- see everything that moves in your app, and how far it is
- say why a movement does nothing, in three questions
- keep a finished animation from holding on
- choose movements that don't stutter

---

## Next

That's the whole series. You can make things glide, turn, spring, count, follow a finger and wait for each other, and you can mend them. When you need the exact name of something, it's in the [reference](../../reference/motion/transitions.md). If you'd like
to make something with all of it, [ten guides](../README.md#make-something-for-your-app) are waiting. And the best next step is one of yours: open something you've made, find the place where it jumps, and let it move.
