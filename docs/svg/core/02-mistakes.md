---
title: "Mistakes: find out why a drawing is blank"
description: Mend a bell that's broken in five places, with three questions that find what's wrong with any drawing.
sidebar_position: 3
kind: lesson
---

# Mistakes: find out why a drawing is blank

<!-- remake: python tools/studio/studio.py take svg/core/02-mistakes -->

You draw something, save it, and there's nothing there. There's no crash and no red line. Which of your forty numbers is wrong?

You don't have to read all forty. In this lesson, you'll get a notification bell that shows nothing at all, and bring it back one part at a time:

<p><img src="../../../images/svg/core/02-mistakes/opening.webp" alt="On the left, an empty grid. On the right, the bell that should be there: gold with a white outline, a red dot at its corner and a line on each side that shows it ringing" width="880"></p>

It's broken in five places, **on purpose.** Each one is a different kind of mistake, and three questions find them all.

**Get ready to:**

- read what the game's log says about a drawing
- find a shape that's there, but off the paper
- find a shape that's on the paper, but not painted
- know where to look when the log says nothing

---

## Where you'd use it

Every time something you drew looks wrong. Here are four small mistakes. Each one is on the left, and on the right is what it was meant to be:

<p><img src="../../../images/svg/core/02-mistakes/make.webp" alt="Four pairs of icons. A battery that's cut off, then whole. A black star, then a gold one. An empty card, then a green tick. Another empty card, then a blue line going up" width="880"></p>

- **`viewBox="0 0 12 12"`:** the battery was drawn on paper that's `24` wide, and this shows a quarter of it.
- **`fill="glod"`:** nobody knows that colour, so the star is black. <!-- wrong -->
- **`d="4 13 L10 19 L20 6"`:** the tick doesn't say where to start. Every path starts with an `M`. <!-- wrong -->
- **`fill="none" stroke-width="3"`:** the line has a thickness, and no colour.

---

## Three questions

Imagine you've asked a friend to draw something for you by letter, and an empty sheet comes back. There are only three things that can have happened, and
you'd check them in this order:

<p><img src="../../../images/svg/core/02-mistakes/questions.webp" alt="Three cards. 1, can it be read? A crossed-out line of writing. 2, is it on the paper? A bell that's fallen off the bottom of its sheet. 3, is it painted? A bell that's only a dotted outline" width="880"></p>

1. **Can it be read?** They couldn't make out your writing, so they drew nothing. **The log tells you.**
2. **Is it on the paper?** They drew it, but you'd told them to put it past the edge. The numbers tell you.
3. **Is it painted?** It's there, in the right place, and you never said what colour. The attributes tell you.

---

## What you need

- **[Lesson 1, SVG and CSS: who decides what](01-svg-and-css.md)** helps, but you can do without it.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/02-mistakes/),** open in the game. Copy the whole folder to a new place, such as
  `wolfquest-mistakes`, start the game from there, and open *Drawing board* from the launcher.
- **`src/main/resources/assets/wolfquest/textures/gui/drawing.svg`,** open in your editor. It's the only file you'll change.
- **The game's log, where you can see it.** It's the console you started the game from, and it's also the file `logs/latest.log` in the folder that the game
  runs in.

### What's in the mod

It's the [drawing board](00-get-the-drawing-board.md), with a broken bell on it. This is `drawing.svg`. You can look for the mistakes now if you like, but
don't fix them yet:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <defs>
    <linearGradient id="alert" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ff7a6b"/>
      <stop offset="1" stop-color="#d11a3a"/>
    </linearGradient>
  </defs>

  <!-- the clapper -->
  <cirlce class="clapper" cx="60" cy="93" r="11" fill="#d98a1f"/>

  <!-- the body -->
  <path class="body fill="#ffd257" stroke-width="4" d="M60 20 C40 20 32 36 32 54 C32 74 27 82 19 90 H101 C93 82 88 74 88 54 C88 36 80 20 60 20 Z"/>

  <!-- the dot -->
  <circle class="dot" cx="88" cy="30" r="17" fill="url(#aelrt)"/>

  <!-- the ringing lines -->
  <path class="ringing" fill="none" stroke="#ffd257" stroke-width="5" stroke-linecap="round" d="M18 136 Q8 152 14 170 M106 156 Q112 166 107 178"/>
</svg>
```

---

## Can it be read?

### 1. Mend the line that can't be read

Open *Drawing board*. The grid is there, and nothing else is. So start with the first question, and ask the log. Search it for `drawing.svg`:

```text
svg is not well formed: wolfquest:textures/gui/drawing.svg: line 13: Element type "path" must be followed by either attribute specifications, ">" or "/>".
```

It's a long way to say something short. *Well formed* means that every tag and every quote is closed. **When one isn't, CrystalGUI can't tell where anything ends, so it can't
draw any of it.** That's why the whole bell is missing, and not only the broken part.

**The useful piece is the line's number.** Go to line 13 in your editor. This is how it starts:

```text
  <path class="body fill="#ffd257" stroke-width="4" d="M60…
```

Can you see it? Count the quotes round `body`.

<details>
<summary>The answer</summary>

There's one before `body`, and none after it. So the answer to `class` never ends, and `#ffd257` turns up where there should be another attribute. It should say:

```text
  <path class="body" fill="#ffd257" stro…
```

</details>

Put in the missing quote, and save.

**You should see:** a gold bell. It's only the body so far.

<p><img src="../../../images/svg/core/02-mistakes/step-1.webp" alt="The Drawing board window with a gold bell on the grid. It has no clapper, no dot, no outline and no lines beside it" width="480"></p>

**If you don't:** look for the newest message in the log, which is the last one. If it has another line's number, that's the next thing to mend.

One quote brought back most of the drawing.

---

### 2. Find the part that's missing

There's still no clapper, the round part that sticks out at the bottom of a bell. The file can be read now, so there are new messages. The first one says:

```text
svg: no 'cirlce' element yet, skipped with what is inside it
```

**It met a word it doesn't know,** and left that out. Everything else was fine, so this time it could draw the rest. Look at the clapper:

```text
  <cirlce class="clapper" cx="60" cy="93" r="11" fill="#d98a1f"/>
```

Swap the two letters, so that it says `circle`. Then save.

**You should see:** a darker gold ball under the bell. The body is in front of its top half, because it comes later in the file.

<p><img src="../../../images/svg/core/02-mistakes/step-2.webp" alt="The same bell, with a dark gold clapper showing under it" width="480"></p>

**If you don't:** check that you've changed `cirlce`, and that the line still starts with `<`.

---

### 3. Mend the name of the paint

A bell with something new to say has a red dot at its corner. This one doesn't, and there was a second message:

```text
svg wolfquest:textures/gui/drawing.svg: a fill names #aelrt, and nothing in the drawing has that id
```

This one's the most helpful of all. **Some shape wants to be filled with a paint called `aelrt`, and there isn't one.** Search the drawing for that word, and you'll find who's asking:

```text
  <circle class="dot" cx="88" cy="30" r="17" fill="url(#aelrt)"/>
```

Now look at the paint pot near the top of the file: `<linearGradient id="alert"`. Somebody typed too fast.

**A shape that can't find its paint isn't drawn at all.** So the dot has been there the whole time, with nothing to colour it.

Change `url(#aelrt)` to `url(#alert)`, and save.

**You should see:** a red dot at the bell's corner, lighter at the top.

<p><img src="../../../images/svg/core/02-mistakes/step-3.webp" alt="The same bell. The dot at its corner is now red, and lighter at the top" width="480"></p>

**If you don't:** the two names have to match exactly, capital letters too.

Look at the log once more. There's nothing new in it. **As far as CrystalGUI can tell, this drawing is perfect.** But there are still two parts missing, so it's time for the second question.

---

## Is it on the paper?

### 4. Find the lines that fell off

There should be a curved line on each side, to show that the bell is ringing. Here they are in the file:

```text
<path class="ringing" fill="none" stroke="#ffd257" stroke-width="5" stroke-linecap="round" d="M18 136 Q8 152 14 170 M106 156 Q112 166 107 178"/>
```

They're a proper `path`, and they have a colour and a thickness. So read where they go, the way you'd tell a friend: *start 18 across and 136 down…*

**How far down does your paper go?** The first line says `viewBox="0 0 120 120"`, so it stops at 120. These lines were drawn below it, and what's off the paper isn't shown.

If the numbers are harder to follow than these, let the paper do the work. **Make it bigger, and see what turns up.** Change the first line of the file, just for a moment:

```text
viewBox="0 0 120 220"
```

**You should see:** a smaller bell, and the two lines, far below it.

<p><img src="../../../images/svg/core/02-mistakes/tall.webp" alt="Two pictures of the board. In the first, the bell is small and high up, with the two curved lines a long way below it. In the second, the bell is its usual size, with one line on each side" width="880"></p>

There they are. They're exactly 100 too low. So put the paper back to `0 0 120 120`, and **take 100 off how far down each point is.** A path's points come in pairs, and it's the second number of each. There are six of them.

<details>
<summary>The answer</summary>

```text
d="M18 36 Q8 52 14 70 M106 56 Q112 66 107 78"
```

</details>

**You should see:** a line on each side of the bell, as in the second picture.

**If you don't:** if one of them is stretched into a strange shape, you've changed the first number of a pair, or missed a second one.

---

## Is it painted?

### 5. Give it its outline

The bell should have a white outline, like a sticker. It's on the paper, and the log is quiet. So it's the third question. Read the body's line again:

```text
  <path class="body" fill="#ffd257" stroke-width="4" d="M60 20…
```

There's a `stroke-width`, so the line is `4` thick. **But nobody said what colour it is.** A shape is filled with black unless you say otherwise. Its line is different: there isn't one until you give it a colour.

Add `stroke="white"`, just before `stroke-width`, and save.

**You should see:** the finished bell.

<p><img src="../../../images/svg/core/02-mistakes/step-5.webp" alt="The finished bell on the board: gold with a white outline, a clapper, a red dot and a line on each side" width="480"></p>

**If you don't:** check that it says `stroke`, and that both of its quotes are there.

That's five mistakes, and you never had to guess. Here's your bell where it belongs, at the top of an app:

<p><img src="../../../images/svg/core/02-mistakes/in-use.webp" alt="A dark bar along the top of an app, with a home icon, the words Good evening, Robin, a search icon, the bell and a round picture" width="640"></p>

---

## When the log is quiet

These have no message, because nothing is wrong with how they're written. Find what you see, and then check what might be causing it:

| What you see | What to check |
|---|---|
| **Nothing at all, and you've just put the drawing on a page** | its size. An `SvgElement` with no `width` or `height` in your CSS is as big as its own numbers say. One with a `0` in there can't be seen |
| **A shape is missing** | whether it's on the paper, as in step 4. Then whether a later shape covers it. Move it to the end of the file to find out |
| **A shape is black** | the spelling of its colour, and that it has one |
| **A line is missing** | that it has a `stroke`, as in step 5 |
| **Part of a path is missing** | the letter where it stops. CrystalGUI draws a path up to the first part it can't read |
| **Everything's cut off, or tiny** | the `viewBox`, and [Lesson 4, viewBox: fit a drawing into any space](04-viewbox.md) |
| **Your CSS does nothing to a shape** | how the drawing got on the page. Inside a `url(…)`, it's a picture, and [your stylesheet can't reach into it](01-svg-and-css.md#where-your-css-can-reach) |
| **`background`, `border` or `margin` does nothing** | whether it's on a shape. [Shapes have other words for those](01-svg-and-css.md#a-shape-isnt-a-panel) |
| **Your rule for `text` misses the words in a drawing** | the selector. It has to be `svg\|text`, because `text` is already a `UIText` |

If a rule in your stylesheet is the part that isn't working, [When there's no message](../../css/core/02-find-and-fix-mistakes.md#when-theres-no-message) has the same kind of list for CSS.

---

## Try it yourself

**There's another broken drawing in the mod.** `envelope.svg` is in the same folder as the bell, and it has three mistakes in it. In `BoardPage.java`, change `drawing.svg` to `envelope.svg`, and start the
game again. Ask the three questions in order, and don't read the file until the log has nothing left to say.

<details>
<summary>Show the answer</summary>

<p><img src="../../../images/svg/core/02-mistakes/answer.webp" alt="Two pictures. In the first, an empty grid. In the second, the mended envelope, in blue, with a darker flap and two white folds" width="640"></p>

- **`<polygn` is `<polygon`.** The log names it. That's the flap. <!-- wrong -->
- **`url(#papr)` is `url(#paper)`.** The log names that one as well. <!-- wrong -->
- **The white folds are 100 too low.** They should be at `M20 86 L46 64 M100 86 L74 64`. The log can't help you there.

</details>

---

## The finished files

`drawing.svg` is the only file you changed:

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/drawing.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <defs>
    <linearGradient id="alert" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ff7a6b"/>
      <stop offset="1" stop-color="#d11a3a"/>
    </linearGradient>
  </defs>

  <!-- the clapper -->
  <circle class="clapper" cx="60" cy="93" r="11" fill="#d98a1f"/>

  <!-- the body -->
  <path class="body" fill="#ffd257" stroke="white" stroke-width="4" d="M60 20 C40 20 32 36 32 54 C32 74 27 82 19 90 H101 C93 82 88 74 88 54 C88 36 80 20 60 20 Z"/>

  <!-- the dot -->
  <circle class="dot" cx="88" cy="30" r="17" fill="url(#alert)"/>

  <!-- the ringing lines -->
  <path class="ringing" fill="none" stroke="#ffd257" stroke-width="5" stroke-linecap="round" d="M18 36 Q8 52 14 70 M106 56 Q112 66 107 78"/>
</svg>
```

</details>

---

## You can now

- find the line that stops a whole drawing, from one message
- tell a mistake that costs you one part from one that costs you everything
- find a shape that's off the paper by making the paper bigger
- work through a blank drawing in three questions

---

## Next

Now that you can mend a drawing, you can use other people's. [Lesson 3, Downloaded drawings: use a picture somebody else drew](03-downloaded-drawings.md) takes five icons
that don't match, and turns them into one set.
