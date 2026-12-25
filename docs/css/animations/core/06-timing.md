---
title: "Timing: decide when an animation starts, stops and what it leaves"
description: Bring in a leaderboard row by row, drop a crown on the winner that stays there, and flash a score every time it changes.
sidebar_position: 6
kind: lesson
---

# Timing: decide when an animation starts, stops and what it leaves

<!-- remake: python tools/studio/studio.py take css/animations/core/06-timing -->

A quiz is over, and a crown should drop from above and land on the winner. You draw it as in lesson 5, `from` high up. It drops, it lands, and it's gone! The drawing was right. What went wrong is the moment *after* it.

An animation has a **before**, a **during** and an **after**. So far, you've only drawn the middle one. Here's what the other two are good for:

<p><img src="../../../../images/css/animations/core/06-timing/opening.webp" alt="A clip of a quiz night's Top 8 on a purple stage. The eighth row rises into place first, then the seventh, and so on up to Priya at the top. Then a crown drops onto her row and rocks from side to side" width="440"></p>

**Get ready to:**

- have eight rows arrive one after another, from one rule
- keep the crown where it landed
- hold the crown in the air while somebody points at the winner
- flash a score each time it changes

---

## Where you'd use it

<p><img src="../../../../images/css/animations/core/06-timing/uses.webp" alt="A clip of six small UIs whose parts arrive in turn: the lines of a menu, the steps of a recipe, the stops of a train, the names of a class, five stars for a rating, and a price that flashes green as it changes" width="866"></p>

---

## Before, during and after

Here's one row that waits a second, rises, and is done. The first time, its animation says nothing about before and after, and that's called `none`. The second time, it has the word `both`. Look at what the row wears while it waits, and when it's over:

<p><img src="../../../../images/css/animations/core/06-timing/stretches.webp" alt="Two lines of time, each with three stretches: waiting, playing and over. With none, the row is in its place while it's waiting, faint and low when it starts playing, and in its place when it's over. With both, it's faint and low while it's waiting, too, and it's dressed in its last drawing when it's over" width="866"></p>

**While it waits, and after it's over, an animation doesn't touch the element.** So the element wears its ordinary look. If you'd like it to be dressed already, or to stay the way it ended, you have to say so.

---

## What you need

- **[Lesson 5: Keyframes: draw a movement that plays by itself](05-keyframes.md), read.**
- **A fresh copy of [this lesson's mod](../../../../examples/css/animations/core/06-timing/),** open in the game. Copy the whole folder to a new place, such as `my-quiz`,
  start the game from there, and open *Quiz night* from the launcher.
- **Two of its files open in your editor:**
  - `src/main/resources/assets/mymod/ui/styles/quiz.css`, the looks. A rule that isn't in the file yet goes at its end
  - `src/main/java/com/example/mymod/QuizPage.java`, the page, for the last step

### What's in the mod

Eight rows, all there at once. The winner's crown is there too, with `opacity: 0`, so nobody can see it yet:

<p><img src="../../../../images/css/animations/core/06-timing/start.webp" alt="The Quiz night window. Top 8, then eight rows with a place, a name and a score, from Priya with 940 to Ben with 420. Priya's is a brighter purple. Under them are two buttons, Again and New score" width="440"></p>

**Again** takes the board away and puts a new one there, so that you can watch it arrive as often as you like. **New score** gives Leo ten more points.

---

## One after another

### 1. Let the rows rise

It's the entrance from the last lesson. Put the drawing at the end of `quiz.css`, and play it on every row, in `.row`:

```css
@keyframes rise {
    from {
        opacity: 0;
        translate: 0 24px;
    }
}
```

```css
    animation: rise 0.5s ease-out;
```

**You should see:** press **Again**, and all eight rise together.

<p><img src="../../../../images/css/animations/core/06-timing/step-1.webp" alt="A clip of the board. The pointer presses Again, and all eight rows fade in as they rise together" width="440"></p>

**If you don't:** if nothing moves, look at the name in both places.

---

### 2. Make them wait

An `animation` can have two times, just like a transition. The first is how long it takes. The second is how long it waits. Give them a whole second, so that you can see what goes on:

```css
    animation: rise 0.5s ease-out 1s;
```

**Guess what the rows do during that second.** Then press **Again**.

**You should see:** they're there. A second later they blink away, and rise.

<p><img src="../../../../images/css/animations/core/06-timing/step-2.webp" alt="A clip of the board. After a press on Again, the eight rows are in their places for a second. Then they vanish and rise into the same places" width="440"></p>

**If you don't:** the order counts for the two times. `1s ease-out 0.5s` would take a second, and wait for half of one.

That's the *before*. The animation hasn't begun, so it has no say yet, and a row looks the way it always does.

---

### 3. Dress them for the wait

**`backwards`** puts the first drawing on already, while the row's still waiting:

```css
    animation: rise 0.5s ease-out 1s backwards;
```

It's an odd word for it. Think of the first drawing as stretched *backwards* over the wait.

**You should see:** an empty stage for a second, and then the rows rise.

<p><img src="../../../../images/css/animations/core/06-timing/step-3.webp" alt="A clip of the board. After a press on Again, the stage is empty for a second. Then the eight rows rise into place" width="440"></p>

**If you don't:** check the spelling, with its *s* at the end.

---

### 4. Give each its own wait, with one rule

Now the good part. If each row waits a bit longer than the one before, they arrive in turn. You could write eight rules for that, and eight more when there's a Top 16.

Or let each row work it out. **`sibling-index()`** is its place in its container: `1` for the first, `2` for the second. Take the `1s` out, and give the wait a line of its own:

```css
    animation: rise 0.5s ease-out backwards;
    animation-delay: calc(sibling-index() * 0.08s);
```

`calc(…)` is for sums, and `*` is *times*. **How long does the third row wait?** *(Three times `0.08s`, so `0.24s`.)*

Save it, and they come in from the top. That gives the winner away, though! It's more fun from the bottom. So count from the other end. **`sibling-count()`** is how many there are in all, and that's `8`:

```css
    animation-delay: calc((sibling-count() - sibling-index()) * 0.08s);
```

The last row waits `(8 - 8) * 0.08s`, which is no time at all. The first waits `(8 - 1) * 0.08s`, and that's `0.56s`.

**You should see:** the rows arrive one by one, from Ben up to Priya.

<p><img src="../../../../images/css/animations/core/06-timing/step-4.webp" alt="A clip of the board. After a press on Again, the eighth row rises first, then the seventh, and so on, until Priya's arrives at the top" width="440"></p>

**If you don't:** if they all come at once, `animation-delay` is above `animation`. The short form sets everything, the wait too, so it has to come first.

**That's the most useful line in this lesson.** It works for eight rows, or for eighty.

---

## The crown

### 5. Drop it, and keep it there

The last row has landed after `0.56s + 0.5s`, so a little over one second. That's when the crown should come:

```css
@keyframes drop {
    from {
        opacity: 0;
        translate: 0 -40px;
    }
    to {
        opacity: 1;
        translate: 0 0;
    }
}
```

Play it on the crown, in `.crown`:

```css
    animation: drop 0.4s ease-in 1.1s;
```

Save that, and press **Again**. The crown drops, lands, and vanishes. There's the *after*: the animation's over, so the crown is back to what its rule says, and that's `opacity: 0`.

**`forwards`** keeps the last drawing on. You could think of it as stretched *forwards*, over everything that comes later:

```css
    animation: drop 0.4s ease-in 1.1s forwards;
```

**You should see:** the crown lands on Priya's row, and stays.

<p><img src="../../../../images/css/animations/core/06-timing/step-5.webp" alt="A clip of two boards side by side, just their top rows. On both, a crown drops onto Priya's row. On the left, with no forwards, it vanishes as soon as it lands. On the right, with forwards, it stays" width="720"></p>

**If you don't:** if there's no crown at all, wait a second longer. Then look at the `1.1s`.

Do you need both ends? Then there's a word for that, too: **`both`**. And if you leave them all out, that's `none`.

---

### 6. Rock it three times

It landed a bit crooked, and it's settling. Tip it to one side and back, three times:

```css
@keyframes rock {
    to {
        rotate: 14deg;
    }
}
```

`.crown` gets a corner to tip on, and a second animation:

```css
    transform-origin: bottom left;
    animation: drop 0.4s ease-in 1.1s forwards, rock 0.2s ease-in-out 1.5s 6 alternate;
```

Read the second one: ***"play `rock`, for 0.2 seconds, gently at both ends, after 1.5 seconds, 6 times, there and back."***

Why `6`, and not `3`? With `alternate`, going there is one play, and coming back is another. And if you chose an odd number, it'd end tipped over, and jump straight.

**You should see:** the crown lands, tips three times, and rests.

<p><img src="../../../../images/css/animations/core/06-timing/step-6.webp" alt="A close-up clip of the top row. The crown drops onto it, tips to the right and back three times, and lies still" width="520"></p>

**If you don't:** if it never lands at all, look for the comma between the two.

---

### 7. Hold it in the air

`paused` stops an animation where it is, and it goes on from there when the word's gone. Hold the crown while somebody points at the winner's row:

```css
.winner:hover .crown {
    animation-play-state: paused;
}
```

Press **Again**, then move your pointer to the top row before the crown comes.

**You should see:** the crown doesn't come, or stops in the air. Move away, and it goes on from there.

<p><img src="../../../../images/css/animations/core/06-timing/step-7.webp" alt="A clip of the top rows. The crown starts to drop. The pointer is on the row, so it hangs in the air. The pointer moves away, and the crown lands" width="520"></p>

**If you don't:** be quicker, or make both waits two seconds longer, for a moment: `3.1s` instead of `1.1s`, and `3.5s` instead of `1.5s`.

You'd use that for a message that leaves by itself. Nobody likes it when the thing they're reading walks away.

**This is a good place to stop for today.** What's left is about playing something again and again, and it needs a bit of Java.

---

## Play it again

### 8. Flash a score

**New score** gives Leo ten points, and puts the class `scored` on his number. Let it flash:

```css
@keyframes flash {
    from {
        color: #ffd257;
        scale: 1.6;
    }
}
```

```css
.scored {
    animation: flash 0.6s ease-out;
}
```

Press **New score**. It flashes. Now press it again.

**You should see:** the number changes, and it *doesn't* flash. **That's right,** and here's why.

<p><img src="../../../../images/css/animations/core/06-timing/step-8.webp" alt="A clip of Leo's row. A press on New score changes 760 to 770, which flashes gold and large. A second press changes it to 780, and nothing flashes" width="520"></p>

**If you don't:** if it doesn't flash at all, it's `.scored` with a full stop: a class.

An animation plays when an element **gets** it. The first press gave the number its class, so it got `flash`. At the second press, it had the class already. For CSS, nothing had changed.

---

### 9. Take the class off when it's over

So the class has to go again, as soon as the flash is done. Only Java can do that, and the element tells it when. In `QuizPage.java`, find the line `points.addClass("points");`, and put this below it:

```java
            points.onAnimation.connect(event -> {
                if (event.phase() == AnimationPhase.END) {
                    points.removeClass("scored");
                }
            });
```

Piece by piece:

- **`points.onAnimation`** is *when something happens to an animation of this number*.
- **`event`** is what happened. Its **`phase()`** says which moment it was: `START`, `ITERATION` for each new round, or `END`.
- **`== AnimationPhase.END`** asks *is it over?* If it is, the class goes.

It needs one more import, at the top: `import com.crystalgui.style.animation.AnimationPhase;`. Then start the game again.

**You should see:** a flash for every press.

<p><img src="../../../../images/css/animations/core/06-timing/step-9.webp" alt="A clip of Leo's row. Three presses on New score, and each time the number goes up by ten and flashes gold and large" width="520"></p>

**If you don't:** the lines have to be inside the loop, where `points` is made.

What if somebody presses twice, quickly? The second press comes during the flash, and it doesn't start over. When you want that as well, let Java play it. That's [lesson 11](11-make-animations.md).

---

## Don't start at the beginning

What if a wait is a **minus**? Then it's as if it had started before you looked. Four bars that all play the same `dance` don't look like music, until each is at a different place in it:

<p><img src="../../../../images/css/animations/core/06-timing/bars.webp" alt="A clip of two music players. On the first, four bars go up and down together, and it looks like a machine. On the second, each has a different minus delay, so they dance like music" width="700"></p>

```css
.bar { animation: dance 0.9s ease-in-out infinite alternate; }

.bar:nth-child(2) { animation-delay: -0.5s; }
.bar:nth-child(3) { animation-delay: -0.2s; }
.bar:nth-child(4) { animation-delay: -0.7s; }
```

With a plus, they'd lie still at first, and start one by one.

---

## The whole line

You've met every word now. Here's where each belongs, and you can come back for this picture whenever you've forgotten one:

<p><img src="../../../../images/css/animations/core/06-timing/line.webp" alt="The line animation: rise 0.5s ease-out 1s 3 alternate both, over a time axis. rise is which drawings. 0.5s is the length of one play. ease-out is the curve inside each play. 1s is the wait before the first. 3 is how many plays there are. alternate turns every second one round. both dresses the element before the first and after the last" width="866"></p>

The name and the words can go in any order, and so can the number. **Only the two times can't:** the first is always how long, and the second is always the wait. [Animations](../../reference/motion/animations.md#animation) has everything
else.

---

## A wave, from one rule

Open *A year of reading* from the launcher. There are 98 squares, and not one of them knows that it's part of a wave:

<p><img src="../../../../images/css/animations/core/06-timing/year.webp" alt="A clip of 98 small squares in seven rows. They light up green in a wave that runs from the top left corner to the bottom right" width="640"></p>

```css
.day {
    animation: light 0.5s ease-out backwards;
    animation-delay: calc(mod(sibling-index() - 1, 14) * 0.05s + round(down, (sibling-index() - 1) / 14) * 0.05s);
}
```

It's step 4 again, with a longer sum. There are 14 squares in a row. So **`mod(…, 14)`**, what's left over when you divide by 14, is how far along its row a square is. **`round(down, … / 14)`** is how many whole
rows are above it. Add the two, and you know how far it is from the corner.

---

## Try it yourself

**Bring the title in as well.** *Top 8* should fall from above and stay hidden until it does, a moment before the first row. Then let the rows wait for it.

You have everything you need: a drawing, a wait, and the right word for the *before*. The title's class is `title`. What do you add to the rows' sum?

<details>
<summary>Show the answer</summary>

```css
@keyframes fall {
    from {
        opacity: 0;
        translate: 0 -30px;
    }
}

.title {
    font-size: 30px;
    font-weight: bold;
    animation: fall 0.4s ease-out 0.2s backwards;
}

.row {
    flex-direction: row;
    align-items: center;
    gap: 14px;
    height: 44px;
    padding: 0 16px 0 8px;
    border-radius: 12px;
    background: #ffffff1c;
    animation: rise 0.5s ease-out backwards;
    animation-delay: calc(0.5s + (sibling-count() - sibling-index()) * 0.08s);
}
```

The rows have half a second more now, so the crown is too early. Give each of its waits half a second more, too.

You'll only see the title fall when the app opens. **Again** makes a new board, and leaves the title alone.

</details>

Did you have to move the crown, just because the title came in? That gets tiresome with ten parts. [Lesson 12](12-groups-and-sequences.md) has a way to put them in a row, so that each waits for the last.

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in [the finished
mod](../../../../examples/css/animations/core/06-timing-finished/).

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/quiz.css</code></summary>

```css
/* The end of a quiz night. Everybody's there already */

.stage {
    width: 100%;
    height: 100%;
    padding: 20px 28px;
    gap: 16px;
    align-items: center;
    background: radial-gradient(#4a2f86, #1a1238);
    color: #f3edff;
}

.stage * {
    font-size: 18px;
}

.title {
    font-size: 30px;
    font-weight: bold;
}

.board {
    width: 100%;
    gap: 8px;
}

.row {
    flex-direction: row;
    align-items: center;
    gap: 14px;
    height: 44px;
    padding: 0 16px 0 8px;
    border-radius: 12px;
    background: #ffffff1c;
    animation: rise 0.5s ease-out backwards;
    animation-delay: calc((sibling-count() - sibling-index()) * 0.08s);
}

.winner {
    background: #7b4fe0;
    font-weight: bold;
}

.place {
    width: 30px;
    height: 30px;
    align-items: center;
    justify-content: center;
    border-radius: 15px;
    background: #00000040;
}

.place text {
    font-size: 15px;
}

.points {
    margin-left: auto;
}

.crown {
    position: absolute;
    left: -10px;
    top: -20px;
    width: 45px;
    height: 36px;
    background: url("mymod:textures/gui/crown.svg") center / contain no-repeat;
    opacity: 0;
    animation: drop 0.4s ease-in 1.1s forwards, rock 0.2s ease-in-out 1.5s 6 alternate;
    transform-origin: bottom left;
}

.buttons {
    flex-direction: row;
    gap: 10px;
}

.buttons button {
    height: 34px;
    padding: 0 18px;
    border: none;
    border-radius: 17px;
    background: #ffffff2a;
    color: #ffffff;
}

@keyframes rise {
    from {
        opacity: 0;
        translate: 0 24px;
    }
}

@keyframes drop {
    from {
        opacity: 0;
        translate: 0 -40px;
    }
    to {
        opacity: 1;
        translate: 0 0;
    }
}

@keyframes rock {
    to {
        rotate: 14deg;
    }
}

.winner:hover .crown {
    animation-play-state: paused;
}

@keyframes flash {
    from {
        color: #ffd257;
        scale: 1.6;
    }
}

.scored {
    animation: flash 0.6s ease-out;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/QuizPage.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class QuizPage extends UIElement {

    private static final String[] NAMES = {"Priya", "Ada", "Noah", "Leo", "Zoe", "Sam", "Mia", "Ben"};
    private static final int[] SCORES = {940, 870, 810, 760, 690, 640, 580, 420};

    private UIElement board = makeBoard();
    private UIText leosPoints;
    private int leosScore;

    public QuizPage() {
        addClass("stage");

        Button again = new Button("Again");
        again.onPressed.connect(() -> {
            board.removeSelf();
            board = makeBoard();
            insertAt(1, board);
        });

        Button score = new Button("New score");
        score.onPressed.connect(() -> {
            leosScore += 10;
            leosPoints.setText("" + leosScore);
            leosPoints.addClass("scored");
        });

        UIText title = new UIText("Top 8");
        title.addClass("title");
        append(title, board, box("buttons", again, score));
    }

    private UIElement makeBoard() {
        UIElement board = box("board");
        for (int i = 0; i < NAMES.length; i++) {
            UIText points = new UIText("" + SCORES[i]);
            points.addClass("points");
            points.onAnimation.connect(event -> {
                if (event.phase() == AnimationPhase.END) {
                    points.removeClass("scored");
                }
            });
            if (NAMES[i].equals("Leo")) {
                leosPoints = points;
                leosScore = SCORES[i];
            }

            UIElement row = box("row", box("place", new UIText("" + (i + 1))), new UIText(NAMES[i]), points);
            if (i == 0) {
                row.addClass("winner");
                row.append(box("crown"));
            }
            board.append(row);
        }
        return board;
    }

    private static UIElement box(String name, UIElement... inside) {
        UIElement box = new UIElement();
        box.addClass(name);
        box.append(inside);
        return box;
    }
}
```

</details>

---

## You can now

- make any number of elements arrive one after another
- say what an element looks like before its animation, and after it
- hold an animation still
- play one again, every time something happens

---

## Next

Leo's score goes from `760` to `770` in one jump. Wouldn't it be better if it counted? [Lesson 7: Numbers and gradients: count up and fill a ring](07-numbers-and-gradients.md) makes a number run, and fills a ring from it.

**Use it today:** in [the text guide](../guides/07-text.md), every word and every letter waits for its turn.
