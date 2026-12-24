---
title: "Scroll animations: move things as people read"
description: Bring a page of patch notes to life, with a line that shows how far you've read, a drifting picture and cards that arrive as you reach them.
sidebar_position: 8
kind: lesson
---

# Scroll animations: move things as people read

<!-- remake: python tools/studio/studio.py take css/animations/core/08-scroll-animations -->

Suppose you've written a page of news about your game. It's long, it's good, and it just lies there. People scroll through it, and nothing on it notices them.

Here's the same page, paying attention:

<p><img src="../../../../images/css/animations/core/08-scroll-animations/opening.webp" alt="A clip of a window with patch notes called The Frozen Harbour. As it's scrolled down, a green line fills along the top, the title shrinks, the picture of an icy harbour drifts slower than the words, and cards slide in from below. A red stamp that says new lands on one of them. As it's scrolled back up, everything but the stamp goes back" width="480"></p>

Nothing on it is on a timer, except for the stamp. You're the one who moves it all.

**Get ready to:**

- let scrolling play an animation, forwards and backwards
- show how far somebody has read
- have cards arrive as they're reached
- set something off, once, at the right moment

---

## Where you'd use it

<p><img src="../../../../images/css/animations/core/08-scroll-animations/uses.webp" alt="A clip of six small pages being scrolled: a recipe whose steps light up as they reach the middle, an article with a reading line, a row of films that scrolls sideways and grows the one in the middle, a company's history along a line that draws itself, a profile whose round picture shrinks, and a table whose heading gets a shadow" width="866"></p>

---

## Who turns the pages?

An animation is a flip-book, as you know from [lesson 5](05-keyframes.md#what-keyframes-are). Usually a clock turns its pages. It starts, and it runs to the end, whatever you do.

**Now give the book to the scrollbar.** Scroll a quarter of the way down, and it's a quarter of the way through. Stop, and it stops. Go back up, and it runs backwards:

<p><img src="../../../../images/css/animations/core/08-scroll-animations/timelines.webp" alt="A clip of two bars, each with a marker, and a list being scrolled beside them. The marker on the bar called the clock runs along at one speed, whatever the list does. The marker on the bar called the scrolling moves only when the list does, and goes back when the list goes back" width="800"></p>

Whatever turns the pages is called the animation's **timeline**.

---

## What you need

- **[Lesson 5: Keyframes: draw a movement that plays by itself](05-keyframes.md), read.**
- **A fresh copy of [this lesson's mod](../../../../examples/css/animations/core/08-scroll-animations/),** open in the game. Copy the whole folder to a new place, such as
  `my-patch-notes`, start the game from there, and open *What's new* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/patch-notes.css`,** open in your editor. It's the only file you'll change.
  A rule that isn't in the file yet goes at its end. For the others, each step says which rule to change.

### What's in the mod

A title, a picture, and more news than fits in the window. Scroll through it once with your mouse wheel:

<p><img src="../../../../images/css/animations/core/08-scroll-animations/start.webp" alt="The What's new window, dark blue. At the top is the title The Frozen Harbour with a green line right across under it. Then a picture of ships and a lighthouse in the ice at night, a few words, and the first cards" width="480"></p>

The title and the green line stay at the top. Everything else is inside a `ScrollerView`, which is the element that scrolls. It has the class `notes`.

---

## The picture

### 1. Make it drift, by the clock

Start with something you know. The picture is in a frame that cuts off whatever sticks out. Let it sink inside it:

```css
@keyframes drift {
    to {
        translate: 0 120px;
    }
}
```

And in `.harbour`:

```css
    animation: drift 3s linear;
```

**You should see:** the harbour sinks out of its frame for three seconds, then jumps back. That's not very useful yet.

<p><img src="../../../../images/css/animations/core/08-scroll-animations/step-1.webp" alt="A clip of the top of the page. The picture of the harbour slides slowly down inside its frame, with dark blue behind it, and jumps back to its place" width="480"></p>

**If you don't:** it plays once, for three seconds. Close the window and open it again, and watch the picture.

---

### 2. Give it to the scrollbar

One more line in `.harbour`, and there's no time any more. How long it takes is up to you now:

```css
    animation: drift linear both;
    animation-timeline: scroll();
```

- **`scroll()`** is *the scrolling of the nearest thing around me that scrolls*. For the harbour, that's the notes.
- **`both`** says what to do outside the animation's own part of the way: before it, stay on the first drawing, and after it, on the last. You'll see why soon. [Lesson 6](06-timing.md) has more about it.

Keep the `linear`. With `ease`, the picture would move at odd speeds under your hand.

**You should see:** scroll down, and the picture sinks a little. Scroll back up, and it comes back. It goes wherever you go.

<p><img src="../../../../images/css/animations/core/08-scroll-animations/step-2.webp" alt="A clip of the page being scrolled down a bit and back. The picture sinks inside its frame a little as the page goes down, and rises again as it comes back" width="480"></p>

**If you don't:** the new line has to come *after* `animation`. The short form sets everything, the timeline too.

In your own app, there's another reason. The frame around the harbour cuts off what sticks out. The usual way to do that is `overflow: hidden`, but an element with that **counts as something that scrolls**, even if it never does.
`scroll()` would find the frame, stop there, and wait for ever. That's why this mod's frame has [overflow](../../reference/layout/scrolling/scrolling.md#overflow) set to `clip`. It cuts off, and nothing more.

---

### 3. Only for the first part of the way

It hardly moves, does it? The `120px` are spread over the whole page, and you only see the picture at the start. So tell the animation which part of the scrolling is its own:

```css
    animation-range: 0px 240px;
```

That goes in `.harbour` too. The frame is `240px` tall. So by the time it has scrolled out of sight, the picture has moved its whole `120px`. That's half as far. **It scrolls at half the speed of the page,** and that makes it look further away.

**You should see:** the picture moves more slowly than the words, like hills behind a train window.

<p><img src="../../../../images/css/animations/core/08-scroll-animations/step-3.webp" alt="A clip of the page being scrolled. The words and the frame go up, and the harbour inside goes up at half the speed, so it seems to lie further back" width="480"></p>

**If you don't:** if it goes up as fast as the words, look at the order of the three lines. `animation` has to be the first of them.

---

## The top of the page

### 4. Show how far they've read

The green line is as wide as the page all the time. It should be as wide as you've read. The drawing's quick: from nothing to all of it, starting at the left.

```css
@keyframes read {
    from {
        scale: 0 1;
    }
}
```

With two numbers, `scale` is *how wide*, then *how tall*.

Which timeline? Not `scroll()`. **The line isn't inside the notes.** It's above them, so that it doesn't scroll away. It can't find them from there, unless you give their scrolling a name. In `.notes`:

```css
    scroll-timeline: --news;
```

A name like that is only heard by what's *inside* the notes. So the page has to pass it on, to everybody in it:

```css
.page {
    width: 100%;
    height: 100%;
    background: #101a33;
    color: #c4d3ee;
    timeline-scope: --news;
}
```

And the line can follow it:

```css
.line {
    position: absolute;
    left: 0;
    bottom: 0;
    width: 100%;
    height: 4px;
    background: #5fe0b4;
    transform-origin: left;
    animation: read linear both;
    animation-timeline: --news;
}
```

You choose the name yourself, and it starts with two hyphens. **`scroll-timeline`** says *my scrolling is called this*. **`timeline-scope`** says *everything in me may use this name*.

**You should see:** no line at the top of the page, all of it at the bottom, and half of it in the middle.

<p><img src="../../../../images/css/animations/core/08-scroll-animations/step-4.webp" alt="A clip of the page being scrolled to its end and back. The green line under the title grows to the right until it reaches the edge, and shrinks back" width="480"></p>

**If you don't:** if the line's there all the time, from one side to the other, one of the three names is spelled differently. Then it has nothing to follow, so it looks as if it had no animation. If it grows from the middle, the `transform-origin` is missing.

If everything fits in the window, there's nothing to scroll, and it's the same: no scrolling, no timeline, and a full line. For a page that short, leave the line out.

---

### 5. Shrink the title

A big title is nice at first, and in the way later. Let it shrink over the first `120px`. You've got everything for this one, so try it before you look. The drawing goes `to` a `scale` of `0.7`. Then it's three lines in `.title`, and don't
forget where it should shrink towards:

```css
@keyframes shrink {
    to {
        scale: 0.7;
    }
}
```

```css
    transform-origin: left;
    animation: shrink linear both;
    animation-timeline: --news;
    animation-range: 0px 120px;
```

**You should see:** the title gets out of the way as you start to read, and is back when you're at the top.

<p><img src="../../../../images/css/animations/core/08-scroll-animations/step-5.webp" alt="A clip of the top of the window. As the page is scrolled, the title shrinks to the left and stays small. Back at the top, it's large again" width="480"></p>

**If you don't:** four lines, weren't there? The title is above the notes as well, so it needs the name, not `scroll()`.

---

## The cards

### 6. Let each one arrive

The line asks *how far has the page scrolled?* A card has another question: *where am **I**, on my way through the window?* That's a different timeline, **`view()`**:

```css
@keyframes arrive {
    from {
        opacity: 0;
        translate: 0 60px;
    }
}
```

In `.card`:

```css
    animation: arrive linear both;
    animation-timeline: view();
```

Save it, and scroll. The cards rise, but they never seem to finish. They're still a bit see-through when they leave at the top! `view()` runs from the moment a card peeks in at the bottom until the last of it is gone. That's a long way.

You only want the first bit, while it's coming in. That part has a name:

```css
    animation-range: entry;
```

**You should see:** a card rises as it comes in, and it's solid by the time you can read it.

<p><img src="../../../../images/css/animations/core/08-scroll-animations/step-6.webp" alt="A clip of two windows being scrolled together. On the left, without entry, the cards are pale and still moving halfway up the window. On the right, with entry, each card is solid and still as soon as all of it is in" width="720"></p>

**If you don't:** if they're solid from the start, check that it's `view()`, with its brackets.

Every card has a timeline of its own, from the same rule. And look at what it doesn't hide: once a card is in the window, all of it can be read. **Keep it that way:** nobody should have to wait for words.

---

## The stamp

### 7. Set it off, once

One card has a stamp, *NEW*. It should slam down when you get to it. Should that follow your hand?

No! A stamp that comes down slowly, because you scroll slowly, isn't a stamp. It should take `0.3s`, by the clock. You only want the scrolling to say **when**. That's called a **trigger**:

```css
@keyframes slam {
    from {
        opacity: 0;
        scale: 3;
    }
}
```

When should it land? Once the whole **card** is in. Before that, the card's still rising, and pale. So the card says when. That's the last line here:

```css
.card {
    width: 432px;
    margin: 0 24px 14px 24px;
    padding: 18px 20px;
    gap: 6px;
    border-radius: 14px;
    background: #1f3059;
    animation: arrive linear both;
    animation-timeline: view();
    animation-range: entry;
    timeline-trigger: --seen view() contain;
}
```

And in `.stamp`, the part that listens:

```css
    animation: slam 0.3s ease-in both;
    animation-trigger: --seen play-once;
```

- **`timeline-trigger`** makes the moment, and gives it a name. ***"`--seen` is when I'm in view, completely."*** `contain` is that last word: all of the card is in the window. Everything inside the card hears it, and so does the stamp.
- **`animation`** is as usual, with a time.
- **`animation-trigger`** joins the two. ***"When it's `--seen`, play once."***

**You should see:** scroll until all of *Ice fishing* is in the window, and the stamp comes down hard. Scroll away and come back, and it's still there.

<p><img src="../../../../images/css/animations/core/08-scroll-animations/step-7.webp" alt="A clip of the page being scrolled. As soon as the whole card called Ice fishing is in the window, a stamp slams down on it from three times its size: new. It stays there when the page is scrolled away and back" width="480"></p>

**If you don't:** if it never comes, the name isn't the same in both lines. If it lands while its card is still pale, the first line is in `.stamp` and not in `.card`. If it's there from the start, the `animation-trigger` line is missing. To see it land again, open the window again.

**And that's a page that people will scroll through twice.**

---

## Follow, or set off?

Two questions decide it. *Does it go back when they scroll back? Does it have a length in seconds?*

| | Goes back? | Seconds? | Use |
|---|---|---|---|
| a reading line, a drifting picture | yes | no | **follow:** `animation-timeline` |
| a stamp, a counter, confetti | no | yes | **set off:** a trigger |

**One thing you should never do is take the scrolling away.** You'll have met pages where you scroll and scroll and nothing moves on, because the page is busy showing off. Everything in this lesson happens *beside* the scrolling. The page
always goes where the hand goes.

[Scroll-driven animations](../../reference/motion/scroll-driven-animations.md) has the other parts of a card's way through the window, and what else a trigger can do.

---

## To the moon

Open *To the moon* from the launcher, and read. There's a rocket beside the words, and it's exactly as high as you are far:

<p><img src="../../../../images/css/animations/core/08-scroll-animations/launch.webp" alt="A clip of a window with a story on the right and a tall strip of sky on the left. As the story is scrolled, a small white rocket climbs from an orange horizon into the dark, and sinks again when it's scrolled back" width="480"></p>

It's step 4, with a rocket instead of a line. `climb` is a `translate`, straight up. You'll find it in `launch.css`.

---

## Try it yourself

**Let the cards leave, too.** As one goes out at the top, it should fade and get a bit smaller.

You need a second drawing, and a second animation on the same element. The part of the way at the top is called `exit`. When an element has two animations, their ranges go in a list with a comma as well.

And one more thing to think about: `leave` shouldn't touch the card before its time comes. So should it be `both`, or `forwards`?

<details>
<summary>Show the answer</summary>

`forwards`. With `both`, it would dress every card in its first look from the start, and that covers up `arrive`:

```css
@keyframes leave {
    to {
        opacity: 0;
        scale: 0.9;
    }
}

.card {
    width: 432px;
    margin: 0 24px 14px 24px;
    padding: 18px 20px;
    gap: 6px;
    border-radius: 14px;
    background: #1f3059;
    animation: arrive linear both, leave linear forwards;
    animation-timeline: view();
    animation-range: entry, exit;
    timeline-trigger: --seen view() contain;
}
```

<p><img src="../../../../images/css/animations/core/08-scroll-animations/answer.webp" alt="A clip of the page being scrolled. Cards rise and become solid at the bottom of the window, and fade and shrink a little as they leave at the top" width="480"></p>

</details>

---

## The finished files

This is the file you changed. The rest are the same as in the mod you started with.

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/patch-notes.css</code></summary>

```css
/* What's new in version 2.4. Nothing notices that you're reading */

.page {
    width: 100%;
    height: 100%;
    background: #101a33;
    color: #c4d3ee;
    timeline-scope: --news;
}

.page * {
    font-size: 16px;
}

.head {
    height: 64px;
    padding: 0 24px;
    justify-content: center;
    background: #18264a;
}

.title {
    align-self: flex-start;
    color: #ffffff;
    font-size: 28px;
    font-weight: bold;
    transform-origin: left;
    animation: shrink linear both;
    animation-timeline: --news;
    animation-range: 0px 120px;
}

.line {
    position: absolute;
    left: 0;
    bottom: 0;
    width: 100%;
    height: 4px;
    background: #5fe0b4;
    transform-origin: left;
    animation: read linear both;
    animation-timeline: --news;
}

.notes {
    width: 100%;
    height: 0;
    flex-grow: 1;
    scroll-timeline: --news;
}

.frame {
    height: 240px;
    overflow: clip;
}

.harbour {
    width: 100%;
    height: 240px;
    background: url("mymod:textures/gui/harbour.svg") center / cover no-repeat;
    animation: drift linear both;
    animation-timeline: scroll();
    animation-range: 0px 240px;
}

.intro {
    width: 432px;
    margin: 22px 24px;
}

.card {
    width: 432px;
    margin: 0 24px 14px 24px;
    padding: 18px 20px;
    gap: 6px;
    border-radius: 14px;
    background: #1f3059;
    animation: arrive linear both;
    animation-timeline: view();
    animation-range: entry;
    timeline-trigger: --seen view() contain;
}

.name {
    color: #ffffff;
    font-size: 19px;
    font-weight: bold;
}

.stamp {
    position: absolute;
    right: 18px;
    top: 12px;
    padding: 2px 10px;
    border: 3px solid #ff7a6b;
    border-radius: 8px;
    rotate: 12deg;
    animation: slam 0.3s ease-in both;
    animation-trigger: --seen play-once;
}

.stamp text {
    color: #ff7a6b;
    font-size: 18px;
    font-weight: bold;
}

@keyframes drift {
    to {
        translate: 0 120px;
    }
}

@keyframes read {
    from {
        scale: 0 1;
    }
}

@keyframes shrink {
    to {
        scale: 0.7;
    }
}

@keyframes arrive {
    from {
        opacity: 0;
        translate: 0 60px;
    }
}

@keyframes slam {
    from {
        opacity: 0;
        scale: 3;
    }
}
```

</details>

---

## You can now

- let scrolling play any animation, there and back
- follow a list from outside it
- have things arrive as they're reached
- tell when something should follow, and when it should be set off

---

## Next

A list, and then a page. In most apps, one is suddenly there instead of the other. [Lesson 9: View transitions: turn one view into another](09-view-transitions.md) lets an album's cover grow into the album's own page.
