---
title: "Simple shapes: draw with circles, rectangles and lines"
description: Build a whole potion bottle from circles, rectangles and one line, working out where each one goes, and choose which shape is in front.
sidebar_position: 3
kind: lesson
---

# Simple shapes: draw with circles, rectangles and lines

You have one purple circle on your squared paper, with room above it. Nobody would call it a bottle yet, though. In this
lesson, you'll turn it into one, and you only need two more kinds of shape: a rectangle and a line.

<!-- remake: python tools/studio/studio.py take css/svg/introduction/03-simple-shapes -->

<p><img src="../../../../images/css/svg/introduction/03-simple-shapes/shine.webp" alt="The Drawing board with a potion bottle made of simple shapes: a round purple body with three pink bubbles and a white shine, a light blue neck, a white lip and a brown cork" width="560"></p>

**Get ready to:**

- choose which shape is in front of which
- work out where a shape goes, with two easy sums
- draw rectangles, and round their corners
- draw a line, and choose its colour, thickness and ends

This lesson has three parts, and your drawing works at the end of each one, so stop for a break whenever you like:
[the bubbles](#the-bubbles), [the neck, the lip and the cork](#the-neck-the-lip-and-the-cork), and [the shine](#the-shine).

---

## What you need

- **Your drawing board, open in the game**, and `potion.svg` open in your editor. If you don't have them yet, do
  [Lesson 2: Draw your first circle](02-your-first-circle.md) first.

---

## The bubbles

### 1. Draw one bubble

A potion that doesn't bubble is only juice. A bubble is a small circle, so you can already draw one. Add this line below
your purple circle, and above `</svg>`:

```xml
  <circle cx="46" cy="92" r="4" fill="violet"/>
```

Read it like the first one: *"Draw a circle. Its middle is 46 across and 92 down. It's 4 from the middle to the edge.
Colour it violet"*, which is a light pinkish purple.

**You should see:** one small pink bubble, low down on the left side of the purple circle.

<p><img src="../../../../images/css/svg/introduction/03-simple-shapes/one-bubble.webp" alt="The purple circle with one small pink circle inside it, near the bottom left" width="430"></p>

**If you don't:** check that the new line is below the purple circle's line and above `</svg>`, and that it ends with
`/>`.

---

### 2. Write two more yourself

One bubble looks lonely. Here's where the other two go. **This time, you write the lines.** Each one is the same as the
first bubble, with different numbers:

| | Across | Down | Middle to edge | Colour |
|---|---|---|---|---|
| second bubble | 74 | 94 | 3 | `violet` |
| third bubble | 66 | 82 | 5 | `violet` |

You can copy the first bubble's line, paste it twice, and change the numbers.

<details>
<summary>Check your two lines</summary>

```xml
  <circle cx="74" cy="94" r="3" fill="violet"/>
  <circle cx="66" cy="82" r="5" fill="violet"/>
```

</details>

**You should see:** three bubbles. The third one is the biggest, because its `r` is 5.

<p><img src="../../../../images/css/svg/introduction/03-simple-shapes/bubbles.webp" alt="The purple circle with three small pink circles inside it" width="430"></p>

**If you don't:** if a bubble is in the wrong place, its two numbers may be the wrong way round. `cx` is *across*, and
`cy` is *down*.

---

### 3. Find out which shape is in front

Have you wondered why the bubbles are on top of the purple circle, and not hidden behind it? Nothing you wrote says so.
Let's find out by breaking it.

Cut the purple circle's line, and paste it **below** the three bubbles. **Before you save, guess what you'll see.**

**You should see:** only the purple circle. The bubbles have gone!

<p><img src="../../../../images/css/svg/introduction/03-simple-shapes/order.webp" alt="Two drawings. With the bubbles last in the file, they're in front of the purple circle. With the purple circle last, only the purple circle can be seen" width="880"></p>

They're still there, underneath. **CrystalGUI reads the file from the top to the bottom, and draws each shape as it gets
to it.** It's like sticking paper shapes on a page: each new one goes on top of the ones that are already there. The
purple circle was stuck on last, so it covered everything.

So whenever you want a shape in front, move its line further **down**. To put it behind, move it **up**.

Now put the purple circle's line back at the top, above the bubbles, and save.

**If you don't:** if you can still see the bubbles, the purple circle's line is above one of them. It has to be below all
three for this experiment.

---

### 4. Leave yourself some notes

You have four shapes now, and soon there'll be a lot more. All four lines start with `<circle`, so it's already hard to
tell which is which. Let's label them.

You can write a note in an SVG that only people read. It starts with `<!--` and ends with `-->`, and CrystalGUI skips
everything in between. It's called a **comment**, and it does the same job as `/* … */` in a stylesheet. Add one above the
bottle and one above the bubbles, with an empty line between them:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <!-- the bottle -->
  <circle cx="60" cy="76" r="36" fill="purple"/>

  <!-- the bubbles -->
  <circle cx="46" cy="92" r="4" fill="violet"/>
  <circle cx="74" cy="94" r="3" fill="violet"/>
  <circle cx="66" cy="82" r="5" fill="violet"/>
</svg>
```

**You should see:** exactly the same drawing as before. That's right: comments and empty lines are for you, and they
don't draw anything.

From now on, we'll use these notes to say where a line goes. *"Below the bottle"* means below the line with that comment
above it.

**If you don't:** if the whole drawing has disappeared, one of the comments isn't closed. Each one needs `-->`, with two
hyphens, at its end.

---

## The neck, the lip and the cork

### 5. Give the bottle a neck

Now for the neck. It's a rectangle, and its tag is `rect`.

You put a circle somewhere by saying where its *middle* is. **A rectangle is different: you say where its top-left corner
is**, then how wide and how high it is.

| Attribute | What it says |
|---|---|
| `x` | how far across its **left side** is |
| `y` | how far down its **top** is |
| `width` | how many squares wide it is |
| `height` | how many squares high it is |

Notice that there's no `c` in front of `x` and `y` any more. The `c` was for *centre*, and these two numbers are about a
corner.

We want a neck that's **24 wide and 24 high**, starting **22 down**. It has to be in the middle of the bottle, so what's
its `x`? Let's work it out:

1. The middle of the bottle is at **60**.
2. The neck is 24 wide, so half of it goes on each side of the middle. Half of 24 is **12**.
3. Its left side is 12 to the left of the middle, and 60 − 12 is **48**.

So `x` is 48. The neck should look as if it goes down *behind* the round part. You know how to do that now: its line has
to be **above** the bottle's. Put this at the top of the drawing, straight after the line that starts with `<svg`:

```xml
  <!-- the neck -->
  <rect x="48" y="22" width="24" height="24" fill="lightblue"/>
```

Here are its four numbers on the paper:

<p><img src="../../../../images/css/svg/introduction/03-simple-shapes/rect-map.webp" alt="A light blue square on the numbered grid. Its top-left corner is marked with x = 48 and y = 22, and its sides with width = 24 and height = 24" width="560"></p>

**You should see:** a pale blue neck standing on the bottle. It's as high as it is wide, but it looks shorter, because its
bottom end is behind the purple circle.

<p><img src="../../../../images/css/svg/introduction/03-simple-shapes/neck.webp" alt="The purple circle with its bubbles, and a light blue rectangle standing on top of it" width="430"></p>

**If you don't:** if the neck covers the top of the purple circle, its line is below the circle's. Move it up.

---

### 6. Put a lip on it

A real bottle has a thicker ring of glass round its mouth, called a lip. That's a rectangle too: **36 wide, 9 high, and 16
down.** It goes in front of the neck, and it has to be in the middle as well.

**So what's its `x`?** Do the same sum. The middle is 60, and this time the rectangle is 36 wide.

When you have it, write the whole line below the neck's. It has the same five attributes, and its colour is `white`. Give
it a comment too.

<details>
<summary>Check your sum and your line</summary>

Half of 36 is 18, and 60 − 18 is **42**.

```xml
  <!-- the lip -->
  <rect x="42" y="16" width="36" height="9" fill="white"/>
```

</details>

**You should see:** a white bar across the top of the neck. It sticks out by the same amount on both sides.

<p><img src="../../../../images/css/svg/introduction/03-simple-shapes/lip-sharp.webp" alt="The bottle with a white bar with sharp corners across the top of its neck" width="430"></p>

**If you don't:** if it sticks out more on one side, look at `x` again. It's the left side of the lip, not its middle.

---

### 7. Round its corners

Those corners look sharp enough to cut your mouth on. A rectangle has an attribute for that, called `rx`. It does what
[border-radius](../../reference/borders/borders-and-corners.md#border-radius) does in CSS: the bigger the number, the
rounder the corners. Add it to the lip:

```xml
  <rect x="42" y="16" width="36" height="9" rx="4" fill="white"/>
```

`rx="4"` means that each corner starts to curve 4 squares before it gets there. Try `2` as well, then put it back to `4`:

<p><img src="../../../../images/css/svg/introduction/03-simple-shapes/round-corners.webp" alt="The white lip three times: with sharp corners, with slightly round corners, and with ends that are nearly half circles" width="880"></p>

**You should see:** a lip with soft, round ends. It's only 9 squares high, so a curve of 4 is nearly half a circle.

<p><img src="../../../../images/css/svg/introduction/03-simple-shapes/lip-round.webp" alt="The bottle with a white lip with round ends" width="430"></p>

**If you don't:** if the corners are still sharp, check that you wrote `rx`, and not `r`. Only a circle has `r`.

---

### 8. Push a cork in

An open bottle spills, so let's close it. **The cork is a rectangle, 18 wide and 14 high, 5 down, with its corners rounded
by 3.** Its colour is `peru`, which is a light brown.

You have to decide two things this time:

1. **What's its `x`?** It's in the middle too.
2. **Where does its line go?** The bottom of the cork is *inside* the bottle, so it has to be behind the neck and the lip.

Write the line yourself before you look. You've written every piece of it before.

<details>
<summary>Check your line</summary>

Half of 18 is 9, and 60 − 9 is **51**. To be behind everything, it has to be the first shape in the file, straight after
the line that starts with `<svg`:

```xml
  <!-- the cork -->
  <rect x="51" y="5" width="18" height="14" rx="3" fill="peru"/>
```

</details>

**You should see:** a brown cork that comes out of the lip. You can't see its bottom end, so it looks as if it's really in
there.

<p><img src="../../../../images/css/svg/introduction/03-simple-shapes/corked.webp" alt="The bottle now has a white lip with round ends, and a brown cork behind it" width="430"></p>

**If you don't:** if you can see the whole cork, with its bottom edge in front of the lip, its line is too far down in the
file. The order is the cork, the neck, then the lip.

Take a moment to look at that. It's four circles and three rectangles, and you'd know what it was from across the room.

---

## The shine

### 9. Draw a line of light

The bottle looks flat, more like a sticker than glass. Artists fix that with a small trick: a white mark where the light
hits it. We'll draw that with one more simple shape, a **line**.

A line goes from one place to another, so you have to say two places. That's four numbers: across and down for where it
starts, then across and down for where it ends.

| Attribute | What it says |
|---|---|
| `x1` and `y1` | where the line starts. The `1` is for the *first* place |
| `x2` and `y2` | where it ends. The `2` is for the *second* place |

A line doesn't have an inside, so there's nothing for `fill` to colour in. It's more like the mark a pen leaves. That mark
is called a **stroke**, and it has two attributes of its own:

| Attribute | What it says |
|---|---|
| `stroke` | the colour of the pen |
| `stroke-width` | how thick the pen is, in squares |

The light is in front of everything, so its line goes last. Add it at the end of the drawing, above `</svg>`:

```xml
  <!-- the shine -->
  <line x1="36" y1="66" x2="33" y2="78" stroke="white" stroke-width="5"/>
```

Read it like this: *"Draw a line. Start 36 across and 66 down. End 33 across and 78 down. Use a white pen that's 5
squares thick."*

**You should see:** a short white line on the left side of the bottle. It leans a little, because it ends further left
than it starts. That way, it follows the curve of the glass.

<p><img src="../../../../images/css/svg/introduction/03-simple-shapes/shine-flat.webp" alt="The bottle with a short white line with flat ends on its left side" width="430"></p>

**If you don't:** check that you wrote `stroke="white"`, not `fill="white"`. A line that has no stroke is there, but you
can't see it. That isn't a mistake in the file, so the log doesn't say anything about it.

---

### 10. Round off its ends

Light doesn't have corners, and that line does: its ends are cut off straight. One more attribute fixes it,
`stroke-linecap`. It says what the two ends of a line look like, as if they were wearing caps. Add it to the shine:

```xml
  <line x1="36" y1="66" x2="33" y2="78" stroke="white" stroke-width="5" stroke-linecap="round"/>
```

`round` puts half a circle on each end:

<p><img src="../../../../images/css/svg/introduction/03-simple-shapes/line-ends.webp" alt="The same thick white line twice. The first has flat ends, and the second has round ends and is a little longer" width="880"></p>

**You should see:** a soft white shine, like a reflection from a window.

| Without the shine | With it |
|:---:|:---:|
| <img src="../../../../images/css/svg/introduction/03-simple-shapes/corked.webp" alt="The bottle with its cork, without a shine" width="430"> | <img src="../../../../images/css/svg/introduction/03-simple-shapes/shine.webp" alt="The same bottle with a short white line with round ends on its left side" width="430"> |

**If you don't:** if the ends are still flat, check the spelling of `stroke-linecap`. It has one hyphen, and `linecap` is
one word.

That's a potion bottle, and you made it out of eight lines of text. SVG has three more simple shapes, for ovals and for
shapes with straight sides. You don't need them here, and [SVG shapes](../reference/shapes.md) shows them all.

---

## Your whole drawing

This is everything that's in `potion.svg` now. If yours looks different in the game, compare the two, one line at a time:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <!-- the cork -->
  <rect x="51" y="5" width="18" height="14" rx="3" fill="peru"/>

  <!-- the neck -->
  <rect x="48" y="22" width="24" height="24" fill="lightblue"/>

  <!-- the lip -->
  <rect x="42" y="16" width="36" height="9" rx="4" fill="white"/>

  <!-- the bottle -->
  <circle cx="60" cy="76" r="36" fill="purple"/>

  <!-- the bubbles -->
  <circle cx="46" cy="92" r="4" fill="violet"/>
  <circle cx="74" cy="94" r="3" fill="violet"/>
  <circle cx="66" cy="82" r="5" fill="violet"/>

  <!-- the shine -->
  <line x1="36" y1="66" x2="33" y2="78" stroke="white" stroke-width="5" stroke-linecap="round"/>
</svg>
```

---

## Try it yourself

Your potion floats in the air. **Put a wooden shelf under it.** It's a rectangle 100 wide and 6 high, with its corners
rounded by 3, in the colour `sienna`. Its top should touch the bottom of the bottle, and it should be in the middle of the
paper.

You have to work out two numbers: `x`, with the same sum as before, and `y`.

<details>
<summary>Hint</summary>

For `y`, find out how far down the bottle ends. Its middle is 76 down, and it's 36 from its middle to its edge.

</details>

<details>
<summary>Answer</summary>

```xml
  <!-- the shelf -->
  <rect x="10" y="112" width="100" height="6" rx="3" fill="sienna"/>
```

- **`x`:** half of 100 is 50, and 60 − 50 is **10**.
- **`y`:** the bottle ends at 76 + 36, which is **112**.

It doesn't matter where its line goes in the file, because it doesn't cover anything.

**You should see:** the bottle standing on a brown shelf.

**If you don't:** if the shelf is too far to the right, you gave `x` the shelf's middle. A rectangle's `x` is its left
side.

<p><img src="../../../../images/css/svg/introduction/03-simple-shapes/answer-shelf.webp" alt="The bottle standing on a wide brown shelf with round ends" width="430"></p>

Before the next lesson, delete the shelf, so your drawing matches the pictures again.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[03-simple-shapes](../../../../examples/css/svg/introduction/03-simple-shapes/).
If your bottle looks different, compare your `potion.svg` with this one, line by line. The mod's [README](../../../../examples/css/svg/introduction/03-simple-shapes/README.md) says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [potion.svg](../../../../examples/css/svg/introduction/03-simple-shapes/src/main/resources/assets/wolfquest/textures/gui/potion.svg) | is your drawing | **changed** |
| [quest.css](../../../../examples/css/svg/introduction/03-simple-shapes/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is the quest panel's stylesheet | the same |
| [QuestPage.java](../../../../examples/css/svg/introduction/03-simple-shapes/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [grid.svg](../../../../examples/css/svg/introduction/03-simple-shapes/src/main/resources/assets/wolfquest/textures/gui/grid.svg) | is the numbered grid behind it | the same |
| [drawing.css](../../../../examples/css/svg/introduction/03-simple-shapes/src/main/resources/assets/wolfquest/ui/styles/drawing.css) | is the drawing board's stylesheet | the same |
| [DrawingBoard.java](../../../../examples/css/svg/introduction/03-simple-shapes/src/main/java/com/example/wolfquest/DrawingBoard.java) | sets up the drawing board | the same |
| [WolfQuestPlugin.java](../../../../examples/css/svg/introduction/03-simple-shapes/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds both apps to the launcher | the same |
| [WolfQuest.java](../../../../examples/css/svg/introduction/03-simple-shapes/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the quest's app | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../../examples/css/svg/introduction/03-simple-shapes/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../../examples/css/svg/introduction/03-simple-shapes/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../../examples/css/svg/introduction/03-simple-shapes/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../../examples/css/svg/introduction/03-simple-shapes/build.gradle.kts),
[settings.gradle.kts](../../../../examples/css/svg/introduction/03-simple-shapes/settings.gradle.kts),
[gradle.properties](../../../../examples/css/svg/introduction/03-simple-shapes/gradle.properties),
[gradlew](../../../../examples/css/svg/introduction/03-simple-shapes/gradlew),
[gradlew.bat](../../../../examples/css/svg/introduction/03-simple-shapes/gradlew.bat),
[gradle-wrapper.jar](../../../../examples/css/svg/introduction/03-simple-shapes/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../../examples/css/svg/introduction/03-simple-shapes/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../../examples/css/svg/introduction/03-simple-shapes/.gitignore).

The *Try it yourself* answer is in its own
[potion.svg](../../../../examples/css/svg/introduction/try-it-yourself/03-simple-shapes/src/main/resources/assets/wolfquest/textures/gui/potion.svg),
outside the mod.

---

## You can now

- **draw circles, rectangles and lines**, and work out where they go
- **decide which shape is in front**, by the order of the lines in the file
- **round a rectangle's corners**, and draw with a stroke instead of a fill
- **leave notes in a drawing**, so you can find your way round it

---

## Next

Something's missing beside the bottle: a sparkle, so everyone knows it's magic. But there's no `<star>` tag, and you can't
make one from circles and rectangles. In [Lesson 4: Paths: draw any shape with straight sides](04-straight-lines.md),
you'll pick up a pen and draw it yourself.
