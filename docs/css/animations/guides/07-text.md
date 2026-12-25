---
title: "Text: words that rise, swap, type themselves, count and tremble"
description: Cut a line into words and letters, and make five animations with them, for a talk in a story game with a chapter title, a typewriter, a purse and a voice that shakes.
sidebar_position: 7
kind: task
---

# Text: words that rise, swap, type themselves, count and tremble

<!-- remake: python tools/studio/studio.py take css/animations/guides/07-text -->

*"You came back. After all this time."* On paper, you hear the wait after *back*. On a screen, the whole line is simply there. You'll make words that take their time, for a talk with Old Marta on her pier:

<p><img src="../../../../images/css/animations/guides/07-text/opening.webp" alt="A clip of a story game. On a dark page, the words The Lamp That Stayed Lit rise one after another. Then an old woman with a lantern stands on a foggy pier. Her words are typed letter by letter, and they wait after each full stop: You came back. After all this time. Her next line starts with a hummed Mm, mm, whose golden letters sway. In the third, the word something shivers. In the last one she asks for 25, the purse rolls from 120 to 95, and the sign at the top turns over from The pier to Marta's house" width="740"></p>

**What the five have in common: you can't animate a letter that isn't a thing of its own.** A line of text is one element. So cut it into pieces first, give each piece a number, and let it wait that many times:

<p><img src="../../../../images/css/animations/guides/07-text/pieces.webp" alt="A drawing of the word lamp, cut into four letters. Under them are the numbers 0, 1, 2 and 3. Beside it are four bars, one for each letter, on a line of time, and each starts a little later than the one before it" width="820"></p>

| | What | The pieces |
|---|---|---|
| 1 | [Words that rise](#words-that-rise) | words |
| 2 | [A sign that turns over](#a-sign-that-turns-over) | two whole lines |
| 3 | [A typewriter](#a-typewriter) | letters |
| 4 | [Digits that roll](#digits-that-roll) | digits, and each has a strip from 0 to 9 |
| 5 | [Letters with a mood](#letters-with-a-mood) | the letters of one word |

---

## What you need

- **[Lesson 5: Keyframes](../core/05-keyframes.md) and [Lesson 6: Timing](../core/06-timing.md).** The sign turns in depth, and that's from [Lesson 2: Transforms](../core/02-transforms.md).
- **A fresh copy of [this guide's mod](../../../../examples/css/animations/guides/07-text/),** open in the game. Copy the whole folder to a new place, start the game from there, and open *The Lamp That Stayed Lit* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/lamp.css`, open in your editor.** Everything on this page goes at its end.

**Press anywhere to go on.** The talk has four lines, and it works already. The Java has cut the words up for you, and you'll see how where you need it. You won't write any.

---

## Words that rise

Every story has a title, and this one's on the screen for three seconds: *The Lamp That Stayed Lit*. Let its words come up out of the ground.

For that, each word needs a ground to come out of. So the Java puts every word into a small window of its own, and numbers the windows:

```java
UIElement window = box("window", text("title-word", word));
window.setVariable("--n", "" + number++);
```

The window's as high as the word, `58px`, and it cuts off whatever sticks out. So a word that's `58px` too low can't be seen. Start it there:

```css
.title-word {
    animation: rise 0.7s ease-out backwards;
}

@keyframes rise {
    from {
        translate: 0 58px;
        rotate: 6deg;
    }
}
```

**`rotate: 6deg`** lets it come up a bit crooked, and straighten on the way.

**You should see:** open the app again. All five words come up at once.

Then let each one wait for its turn:

```css
.title-word {
    animation: rise 0.7s ease-out backwards;
    animation-delay: calc(0.4s + var(--n, 0) * 0.13s);
}
```

`0.4s` is a short moment of dark before the first one. After that, it's `0.13s` more for each word.

<p><img src="../../../../images/css/animations/guides/07-text/rise.webp" alt="Four moments of the title. The is coming up. The is there, Lamp is nearly up, and That is starting. The first three are there, and Stayed is on its way. All five: The Lamp That Stayed Lit" width="880"></p>

When the talk begins, the mod makes the title see-through, from one moment to the next. Let it go gently:

```css
.chapter {
    transition: opacity 0.8s;
}
```

**You should see:** word after word, as if somebody reads it to you. Then the fog comes through.

**If you don't:** if you see the words, then nothing, and then the words again, `backwards` is missing.

> **Change it:** cut it into letters instead of words, as the next lines are. That's lovely for one short word, such as *Lit*. For a whole title, it's too much: nobody can read five words whose letters are all on their way.

---

## A sign that turns over

At the top left, a sign says where you are. In the last line, *The pier* becomes *Marta's house*, and nobody notices. A sign that turns over is hard to miss.

There are two signs, in the same place, and only one can be seen. Think of a long box with a word on two of its sides. To show the other side, you turn the box:

<p><img src="../../../../images/css/animations/guides/07-text/box.webp" alt="A drawing of a box from its end, three times. At first The pier is on the front and Marta's house is on the bottom. Then the box is half way round. Then Marta's house is on the front, and The pier is on the top" width="760"></p>

The box is `36px` high. So each side is half of that, `18px`, away from its middle. **`translateZ(18px)`** brings it that far towards you, and `rotateX` says where on the box it is:

```css
.side {
    transform: rotateX(0deg) translateZ(18px);
}

.side:last-child {
    transform: rotateX(-90deg) translateZ(18px);
}
```

- **The first one's at `0deg`:** on the front.
- **The second one's at `-90deg`:** on the bottom, lying flat, with its back to the ground.

**You should see:** no change. That's right: you're looking at the front.

When you get to Marta's house, the Java gives the page the class `home`. Then both of them turn by `90deg`. The front goes to the top, and the bottom comes to the front:

```css
.home .side:first-child {
    transform: rotateX(90deg) translateZ(18px);
}

.home .side:last-child {
    transform: rotateX(0deg) translateZ(18px);
}

.side {
    transition: transform 0.5s ease-in-out, opacity 0.5s;
}
```

The name that can't be seen is see-through as well, and that's why `opacity` is in the transition.

**You should see:** go on to the last line. The sign rolls over, once.

**If you don't:** if the words only get flat and high again, both sides are at the same angle. Look for the minus.

> **Change it:** turn it the other way, so that the new name comes from above. Which numbers change their sign? The two that aren't `0`.

---

## A typewriter

Now Marta speaks. Every letter is an element, and all of them are there from the start. **So nothing moves when a new one appears, and no word ever jumps to the next line half way.** You only decide *when* each can be seen.

The Java works that out, and it's the heart of the whole thing. Look at how long it waits after each sign:

```java
letter.setVariable("--at", at + "s");
at += sign == ',' ? 0.25 : sign == '.' || sign == '!' || sign == '?' ? 0.5 : 0.04;
```

A letter takes `0.04s`. After a comma, she takes a small breath, `0.25s`. After a full stop, it's a whole one, `0.5s`. So each letter knows when it's its turn. Let it wait until then:

```css
.letter {
    animation: show 0.05s linear var(--at, 0s) backwards;
}

@keyframes show {
    from {
        opacity: 0;
    }
}
```

Of the two times, the first is how long it takes to appear, and the second is the wait.

<p><img src="../../../../images/css/animations/guides/07-text/typing.webp" alt="A drawing of the line You came back. After all this time. over a line of time. Every letter has a short mark. After the full stop there's a wide gap with half a second written over it, and it's by far the widest" width="820"></p>

**You should see:** *You came back.* Then a wait. *After all this time.* You can hear her.

**If you don't:** if all the letters are there at once, there's no `var(--at, 0s)` in the line.

**And never make anybody wait for it.** Many people read faster than she speaks. One press shows the whole line, because the Java adds the class `all`:

```css
.all .letter {
    animation: none;
}
```

**You should see:** press while she's speaking. The rest is there at once. Press again, and she goes on.

Last, the small arrow in the corner. It says that there's more, and it should say so quietly:

```css
.all + .more {
    animation: bob 0.8s ease-in-out infinite alternate;
}

@keyframes bob {
    to {
        translate: 0 4px;
    }
}
```

`.all + .more` is *the arrow straight after a line that's all there*. So it only comes when she's finished.

> **Change it:** let somebody else speak, who's nervous and talks quickly. That's `0.02` instead of `0.04`, in the Java. And a robot? Take out the waits. That's all it takes to make it sound like one.

---

## Digits that roll

The oil costs `25`. The purse says `120`, and then it says `95`. Did you see it? Neither did anybody else. A number that changes should show *which way* it went.

Each digit is a strip with all ten of them, one under the other, in a window that shows one:

<p><img src="../../../../images/css/animations/guides/07-text/strip.webp" alt="A drawing of the purse with one of its digits pulled out of its window. The strip has the digits from 0 to 9 under each other. The 2 is in the window, and an arrow shows how far the strip has to move until the 9 is in it" width="620"></p>

The Java only says which digit, and the strip's in the right place already:

```java
digit.setVariable("--digit", figures.substring(i, i + 1));
```

```css
.strip {
    translate: 0 calc(var(--digit, 0) * -30px);     /* it's there already */
}
```

Each digit is `30px` high. For a `9`, the strip goes up by `270px`. So make it glide:

```css
.strip {
    transition: translate 0.7s ease-in-out;
}
```

**You should see:** the digits roll. The `2` goes a long way to the `9`, and the `0` a bit less far, to the `5`.

There's one thing left. `95` has only two digits, so the first window closes. It should do that after the rolling, and not during it:

```css
.digit {
    transition: width 0.3s 0.4s, opacity 0.3s 0.4s;
}
```

**You should see:** they roll, and then the purse gets a bit narrower.

**If you don't:** if you see halves of two digits when it stops, the `30px` isn't the height of a digit.

> **Change it:** let the last digit arrive first and the first one last, like the counter in an old car. Each `.digit` needs its own delay for its strip: `.digit:nth-child(2) .strip { transition-delay: 0.2s; }`. The coin is the first child, so the first digit is the second.

---

## Letters with a mood

Marta hums. *Mm, mm.* You could write it in italics. Or you could let it sing.

The Java has put the class `hummed` on those letters. They should go on appearing one by one, and they should sway as well. **An element can have two animations, with a comma between them:**

```css
.hummed {
    animation: show 0.05s linear var(--at, 0s) backwards, sway 1.4s ease-in-out infinite;
}

@keyframes sway {
    0%, 100% {
        translate: 0 3px;
    }

    50% {
        translate: 0 -5px;
    }
}
```

**You should see:** the golden letters go up and down, all together. That's a lift, and not a wave.

For a wave, each letter has to be a bit further along than the one before it. So give the second animation a delay of its own. There are two now, in the same order as the animations:

```css
.hummed {
    animation: show 0.05s linear var(--at, 0s) backwards, sway 1.4s ease-in-out infinite;
    animation-delay: var(--at, 0s), calc(var(--n, 0) * -0.12s);
}
```

**The minus makes it start in the middle.** With `-0.12s`, a letter behaves as if it has been swaying for `0.12s` already. So nobody has to wait, and the wave is there from the first moment.

When the whole line is there, `.all .letter` takes all animations away. That's right for the typewriter, and wrong for the song. So give it back:

```css
.all .hummed {
    animation: sway 1.4s ease-in-out calc(var(--n, 0) * -0.12s) infinite;
}
```

And in the third line, there's *something* under the pier. She's afraid, so that word shivers. It's the same idea, with very small numbers and very little time:

```css
.afraid {
    animation: show 0.05s linear var(--at, 0s) backwards, shiver 0.16s linear infinite;
    animation-delay: var(--at, 0s), calc(var(--n, 0) * -0.05s);
}

@keyframes shiver {
    0%, 100% {
        translate: -0.6px 0.6px;
    }

    25% {
        translate: 0.8px -0.7px;
    }

    50% {
        translate: -0.8px -0.4px;
    }

    75% {
        translate: 0.6px 0.8px;
    }
}

.all .afraid {
    animation: shiver 0.16s linear calc(var(--n, 0) * -0.05s) infinite;
}
```

<p><img src="../../../../images/css/animations/guides/07-text/moods.webp" alt="A clip of three words. Mm, mm sways like a wave, letter after letter. Something shivers, and every letter trembles by itself. Tired hangs lower and lower, letter by letter, and comes back up" width="760"></p>

**You should see:** less than a pixel in each direction, and you're worried already.

**If you don't:** if the letters all shiver in the same direction, `--n` isn't set on them.

> **Change it:** the third word in the clip is *tired*. Its letters sink. Can you write it? It's `sway` with one stop, `50% { translate: 0 calc(var(--n, 0) * 2px); }`, and it takes `3s`.

---

## Wait, it can do that?

A letter's a thing now, so it can also fall over. Here, *DAY 3* breaks, and *DAY 4* is built from what's left of it:

<p><img src="../../../../images/css/animations/guides/07-text/day.webp" alt="A clip of the words DAY 3 in large letters. The letters tip over and fall to the ground one after another, and lie there crooked. Then they fly back up into their places, and the 3 has become a 4" width="620"></p>

<details>
<summary>The code of the falling day</summary>

```java
box("day", text("piece", "D"), text("piece", "A"), text("piece", "Y"),
        box("piece last", text("three", "3"), text("four", "4")))
```

```css
.day {
    flex-direction: row;
    gap: 5px;
}

.day text {
    font-size: 84px;
    font-weight: bold;
}

.piece {
    animation: fall 4s ease-in infinite;
    animation-delay: calc(sibling-index() * 0.07s);
}

.last {
    margin-left: 26px;
}

.four {
    position: absolute;
    left: 0;
    top: 0;
}

@keyframes fall {
    0%, 20% {
        translate: 0 0;
        rotate: 0deg;
    }

    32% {
        translate: 0 92px;
        rotate: calc((sibling-index() - 2.5) * 34deg);
    }

    35% {
        translate: 0 82px;
        rotate: calc((sibling-index() - 2.5) * 38deg);
    }

    38%, 55% {
        translate: 0 92px;
        rotate: calc((sibling-index() - 2.5) * 36deg);
        animation-timing-function: ease-out;
    }

    68%, 100% {
        translate: 0 0;
        rotate: 0deg;
    }
}

.three {
    animation: gone 4s step-end infinite;
}

.four {
    animation: gone 4s step-end infinite reverse;
}

@keyframes gone {
    0% {
        opacity: 1;
    }

    50%, 100% {
        opacity: 0;
    }
}
```

**The `3` is swapped for the `4` while they lie on the ground.** Nobody's looking at it then.

</details>

---

## Use them in your own app

- **Only cut what you animate.** An element for each letter is fine for one line of speech. A page of text stays one `UIText`.
- **Cut into words first, and then into letters.** That's why `say()` in `TalkPage.java` puts each word into a row of its own. Without it, a line can break in the middle of a word.
- **One mood on a line.** If *every* word sways, it isn't a song any more. It's a seasick page.
- **Numbers that change all the time shouldn't roll.** A purse does it once in a while. For a clock or a frame counter, it's only noise.
- **Reading comes first.** Whatever has to be read to go on needs a way to stand still, and here that's one press.

All of it is in the [finished mod](../../../../examples/css/animations/guides/07-text-finished/).

---

## More words that move

<p><img src="../../../../images/css/animations/guides/07-text/more.webp" alt="A clip of six more. The word Prologue comes into focus. A neon sign that says OPEN flickers on. A line of news runs past in a narrow window. The word teh is crossed out, and the is written after it. A large 3, then 2, then 1, each coming at you and fading. And a board at a station, whose letters flip over from LISBON to BERGEN" width="880"></p>

<details>
<summary>The code of these six</summary>

Each one is its elements, written as this guide's Java makes them, and then its rules.

**focus**. It's blurred and wide, and gets sharp as it comes together.

```java
text("focus", "Prologue")
```

```css
.focus {
    animation: focus 3.6s ease-out infinite;
}

@keyframes focus {
    from {
        filter: blur(9px);
        letter-spacing: 9px;
        opacity: 0;
    }

    35%, 100% {
        filter: blur(0px);
        letter-spacing: 0px;
        opacity: 1;
    }
}
```

**neon**. The steps are uneven, because a real tube never flickers in time.

```java
text("neon", "OPEN")
```

```css
.neon {
    animation: flicker 3.6s step-end infinite;
}

@keyframes flicker {
    0%, 12%, 17%, 30% {
        color: #6b4a50;
        text-shadow: none;
    }

    10%, 14%, 24%, 34% {
        color: #ffd9df;
        text-shadow: 0 0 4px #ff5c7a, 0 0 14px #ff2f57, 0 0 26px #ff2f57;
    }
}
```

**ticker**. The same line twice. After one of them, it starts again, and nobody can tell.

```java
box("ticker", box("tape", text("news", "The ferry is late today  ·  "), text("news", "The ferry is late today  ·  ")))
```

```css
.ticker {
    width: 170px;
    overflow: hidden;
}

.tape {
    width: max-content;
    flex-direction: row;
    animation: tape 5s linear infinite;
}

.news {
    white-space: pre;
}

@keyframes tape {
    to {
        translate: -50% 0;
    }
}
```

**mend**. A line runs through the wrong word, and the right one is uncovered from the left.

```java
box("mend", box("wrong", text("words", "teh"), box("stroke")), text("right", "the"))
```

```css
.mend {
    flex-direction: row;
    gap: 9px;
}

.stroke {
    position: absolute;
    left: -2px;
    right: -2px;
    top: 55%;
    height: 3px;
    background: #d9583f;
    transform-origin: left center;
    animation: cross 3.6s ease-out infinite;
}

@keyframes cross {
    0%, 15% {
        scale: 0 1;
    }

    25%, 100% {
        scale: 1 1;
    }
}

.right {
    animation: write 3.6s ease-out infinite;
}

@keyframes write {
    0%, 35% {
        clip-path: inset(0 100% 0 0);
    }

    50%, 100% {
        clip-path: inset(0 0 0 0);
    }
}
```

**count**. Three figures in the same place, and each has a third of the time.

```java
box("count", text("beat", "3"), text("beat", "2"), text("beat", "1"))
```

```css
.count {
    width: 60px;
    height: 70px;
}

.beat {
    position: absolute;
    left: 0;
    top: 0;
    width: 60px;
    text-align: center;
    animation: beat 3.6s ease-out infinite backwards;
    animation-delay: calc((sibling-index() - 1) * 1.2s);
}

.count .beat {
    font-size: 54px;
}

@keyframes beat {
    from {
        scale: 2;
        opacity: 0;
    }

    6% {
        scale: 1;
        opacity: 1;
    }

    24% {
        scale: 0.9;
        opacity: 1;
    }

    33%, 100% {
        scale: 0.6;
        opacity: 0;
    }
}
```

**board**. Each letter falls over like a flap, one after another.

```java
box("board", box("flap", text("old", "L"), text("new", "B")), box("flap", text("old", "I"), text("new", "E")),
        box("flap", text("old", "S"), text("new", "R")), box("flap", text("old", "B"), text("new", "G")),
        box("flap", text("old", "O"), text("new", "E")), box("flap", text("old", "N"), text("new", "N")))
```

```css
.board {
    flex-direction: row;
    gap: 3px;
}

.flap {
    width: 25px;
    height: 34px;
    border-radius: 3px;
    background: #14191b;
}

.flap text {
    position: absolute;
    left: 0;
    top: 0;
    width: 25px;
    line-height: 34px;
    text-align: center;
    font-family: "JetBrains Mono", monospace;
}

.old {
    animation: flip 3.6s linear infinite;
    animation-delay: calc(var(--k, 0) * 0.09s);
}

.new {
    animation: flip 3.6s linear infinite reverse;
    animation-delay: calc(var(--k, 0) * 0.09s);
}

.flap:nth-child(2) { --k: 1; }
.flap:nth-child(3) { --k: 2; }
.flap:nth-child(4) { --k: 3; }
.flap:nth-child(5) { --k: 4; }
.flap:nth-child(6) { --k: 5; }

@keyframes flip {
    0%, 46% {
        scale: 1 1;
    }

    50%, 100% {
        scale: 1 0;
    }
}
```

</details>

---

## If it looks wrong

| What you see | Why |
|---|---|
| **a word breaks in the middle, at the end of a line** | its letters aren't in a row of their own. Each word needs an element around its letters |
| **the space between the words is gone** | a space isn't a letter you can see, and it was thrown away. Put a `column-gap` between the words instead |
| **the letters are further apart than usual** | each is drawn by itself now, so pairs such as *AV* no longer move closer. At a small size, nobody sees it |
| **the wave stops when the line's complete** | the rule that shows all of it has taken the animations away. Give the mood back in that rule |
| **the colour of a word doesn't change** | another rule sets the colour of all text, and it's more specific. Write `.page .hummed` instead of `.hummed` |

---

## Next

[Guide 8: Backgrounds](08-backgrounds.md) is about everything *behind* the words: skies that drift, rain, snow, and a whole day that goes by.
