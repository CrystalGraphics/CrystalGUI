---
title: "Round lines: draw the glass and fill it"
description: Draw a bottle with one line that goes straight, then round, then straight again, and pour the potion into it.
sidebar_position: 6
kind: lesson
---

# Round lines: draw the glass and fill it

Your bottle is a solid purple ball with a blue block on top. You can't see any glass, because there isn't any. A real
bottle is one thin piece of glass: down one side of the neck, all the way round, and up the other side.

That's a line, so your pen can draw it. It only needs to learn one more move: how to go round part of a circle.

<!-- remake: python tools/studio/studio.py take css/svg/introduction/06-round-lines -->

| Before | After |
|:---:|:---:|
| <img src="../../../../images/css/svg/introduction/05-curves/heart-moved.webp" alt="The bottle as a solid purple ball with a light blue block for a neck" width="430"> | <img src="../../../../images/css/svg/introduction/06-round-lines/liquid.webp" alt="A see-through glass bottle drawn with one light blue line. Purple liquid with a wavy top fills more than half of it, with the heart and the bubbles in it" width="430"> |

**Get ready to:**

- make a shape hollow, so you can see through it
- draw a piece of a circle, and choose which way round it goes
- pour liquid into the bottle, with your wave on top

**The new move is called an *arc*, and it's the trickiest thing in these lessons.** It has seven numbers, and you're
not expected to remember them. So we'll take them a few at a time, and look at what each one does before we go on.

---

## What you need

- **Your drawing from the last lesson**, with the wave and the heart. If you don't have it, copy
  [potion.svg](../../../../examples/css/svg/introduction/05-curves/src/main/resources/assets/wolfquest/textures/gui/potion.svg)
  from that lesson's mod.

---

## 1. Empty the bottle

First, let's pour the old potion out. The round part is still the purple circle from your second lesson, so we'll make it
hollow: nothing inside, and a light blue line round its edge. Change the bottle's line:

```xml
  <!-- the bottle -->
  <circle cx="60" cy="76" r="36" fill="none" stroke="lightblue" stroke-width="5"/>
```

You know all three of these from your paths, and they work on a circle too:

- **`fill="none"`:** don't colour the inside.
- **`stroke="lightblue"`:** draw round the edge with a light blue pen.
- **`stroke-width="5"`:** the pen is 5 squares thick.

**You should see:** a light blue ring, with the wave, the heart and the bubbles floating in it. The squared paper shows
through.

<p><img src="../../../../images/css/svg/introduction/06-round-lines/ring.webp" alt="A light blue ring with a wave, a heart and bubbles in it, and a solid light blue block standing on top of it" width="430"></p>

**If you don't:** if the bottle has disappeared completely, it has no `stroke` yet. With `fill="none"` and no stroke,
there's nothing left to draw.

It looks more like glass already. But the neck is still a solid block, and the ring closes off the bottom of it. Nothing
could get in or out.

---

## 2. Turn the neck into two sides

A neck made of glass is only two lines, one on each side. Replace the neck's rectangle with a path:

```xml
  <!-- the neck -->
  <path d="M48 24 V42 M72 42 V24" fill="none" stroke="lightblue" stroke-width="5"/>
```

There are two new things in there:

- **`V` is a straight line up or down.** The pen stays just as far across as it was, so you only have to say how far
  *down* it goes. `V` is for *vertical*. (There's an `H` as well, for *horizontal*, which goes straight across. We don't
  need it here.)
- **There's a second `M`.** `M` lifts the pen and puts it down somewhere else, and you can do that as often as you like.
  So one path can draw two lines that don't touch.

| Move | What it says |
|---|---|
| `M48 24` | put the pen down at the top of the left side |
| `V42` | draw straight down, to 42 |
| `M72 42` | lift the pen, and put it down at the bottom of the right side |
| `V24` | draw straight up, to 24 |

**You should see:** two short walls instead of a block. They stand on the ring, and you can see through between them.

<p><img src="../../../../images/css/svg/introduction/06-round-lines/neck-lines.webp" alt="The ring now has two short light blue lines standing on top of it, with a gap between them" width="430"></p>

**If you don't:** if there's a line across the neck as well, the second `M` is missing, or it's an `L`.

Now look at the ring between the two walls. That's the part that shouldn't be there. We need a line that goes round
*nearly* the whole circle, and leaves a gap for the neck.

---

## 3. Draw a piece of a circle

In that path, the pen is at the bottom of the left wall, at 48 42. Then you lift it and put it down at the bottom of the
right wall, at 72 42. **What if it didn't lift?** What if it went from one to the other *round the bottle*? Then the whole
bottle would be one line.

The move for that is **`A`**, for ***arc***, which is a piece of a circle's edge. Delete the bottle's comment and its
circle, because this new line will replace them. Then change the neck's `d`, so that `A36 36 0 0 0 72 42` is where
`M72 42` was:

```xml
  <path d="M48 24 V42 A36 36 0 0 0 72 42 V24" fill="none" stroke="lightblue" stroke-width="5"/>
```

There are seven numbers after the `A`. For now, look at the first two and the last two:

| Numbers | What they say |
|---|---|
| `36 36` | how big the circle is: 36 from its middle to its edge. That's the size your bottle was |
| `0 0 0` | we'll get to these in a moment |
| `72 42` | where the pen ends up, as for every other move |

Why is there a `36` twice? The first is how far the circle reaches *across*, and the second is how far it reaches *down*.
If they were different, it would be an oval. For a circle, they're always the same.

**You should see:** the bottle's gone! There's only a neck, with a small curve that closes the bottom of it, like a test
tube. **That's right for now**, and the next step fixes it.

<p><img src="../../../../images/css/svg/introduction/06-round-lines/short-way.webp" alt="The wave, the heart and the bubbles float on the paper. Above them is a short light blue tube, closed at the bottom by a slightly curved line" width="430"></p>

**If you don't:** if the ring is still there too, you haven't deleted the bottle's `<circle … />` line yet. If the right
wall is missing, count the numbers after the `A`. There have to be seven.

---

## 4. Take the long way round

The pen did what you asked. It went from the left wall to the right wall on the edge of a circle, but it took the *short*
way. We want the long way, all round the bottle.

You choose that with one of those zeros. **The middle one is a switch. `0` means the short way, and `1` means the long
way.** Turn it on, and rename the comment, because this line is the whole bottle now:

```xml
  <!-- the glass -->
  <path d="M48 24 V42 A36 36 0 1 0 72 42 V24" fill="none" stroke="lightblue" stroke-width="5"/>
```

**You should see:** a glass bottle. It's one line that goes down the left wall, round the bottom, and up the right wall.
And there's nothing across the neck.

<p><img src="../../../../images/css/svg/introduction/06-round-lines/glass.webp" alt="A glass bottle drawn with one light blue line, open at the neck. The wave, the heart and the bubbles are inside it" width="560"></p>

**If you don't:** if you still see the test tube, you turned on a different zero. It's the second of the three: `0 1 0`.

---

## 5. Try the last switch

You don't have to change anything for the bottle in this step. But there are two more zeros in there, and it's nice to know
what they're for.

**The third zero is a switch as well. It chooses the direction.** `0` goes the opposite way to a clock's hands, and `1`
goes the same way as them. Your pen starts at the left wall, and goes down the left side, along the bottom and up the
right. A clock's hands go the other way round, so ours is `0`.

**What would happen if you turned it on?** Have a guess, then change `0 1 0` to `0 1 1`, and save.

**You should see:** the big circle jumps *up*, round the neck and the cork, and its top is off the paper. The pen still takes
the long way from the left wall to the right one, but it goes over the top.

So the two switches give you four ways to get from one dot to another. They're all the same size of circle:

<p><img src="../../../../images/css/svg/introduction/06-round-lines/arc-routes.webp" alt="Four drawings with the same two white dots. A gold line joins them in each: a short curve below, a short curve above, a long way round a circle above, and a long way round a circle below" width="880"></p>

**You don't have to remember which is which.** If an arc goes the wrong way, change one of the switches and look again.
There are only four ways, so you can't be far off.

And the first zero? It tilts an oval. A circle looks the same however you tilt it, so leave that one at `0`.

Now put your bottle back to `0 1 0`.

**If you don't:** if nothing changed, check that you changed the *third* of the three numbers in the middle.

---

## 6. Take the wave round the bottle

The glass is empty, so let's pour something in. You already have the top of the liquid: your wave. The rest of it follows
the inside of the glass, from the right end of the wave, round the bottom, and back to the left end.

That's another arc. The liquid is inside the glass, so its circle has to be a bit smaller than 36. We'll use **31**, which
leaves a small gap. It ends where the wave started, at **30 68**.

**You choose the switches this time.** The pen is at the right end of the wave, and it has to go down, along the bottom and
up to the left end:

1. Is that the short way round the circle, or the long way?
2. Is it the same way as a clock's hands, or the opposite way?

<details>
<summary>Check your switches</summary>

1. The long way, so the first switch is `1`. Most of the circle is below the wave.
2. The same way as a clock's hands. They go from the right side, down past the bottom, and up on the left. So the second
   switch is `1` too.

</details>

Put the arc at the end of the wave's `d`:

```xml
  <path d="M30 68 Q45 60 60 68 T90 68 A31 31 0 1 1 30 68" fill="none" stroke="violet" stroke-width="3"/>
```

**You should see:** the outline of the liquid, a bit smaller than the glass, with your wave as its top.

<p><img src="../../../../images/css/svg/introduction/06-round-lines/liquid-outline.webp" alt="The glass bottle with a thin light pink outline inside it. The outline follows the glass round the bottom, and has a wavy top" width="430"></p>

**If you don't:** if the round part is above the wave, or only a shallow curve closes it, one of the switches is wrong. Try
changing them one at a time.

---

## 7. Pour it in

You have an outline, so now you can colour it in. You did this to the diamond: take out the two `stroke` attributes, and
give it a `fill`. The comment can change too, because it isn't only a surface any more:

```xml
  <!-- the liquid -->
  <path d="M30 68 Q45 60 60 68 T90 68 A31 31 0 1 1 30 68" fill="purple"/>
```

**You should see:** a glass bottle with purple liquid in it, and a wave on top. Behind the empty part of the glass, you can
see the paper.

<p><img src="../../../../images/css/svg/introduction/06-round-lines/liquid.webp" alt="The glass bottle, more than half full of purple liquid with a wavy top. The heart and the bubbles are in it" width="560"></p>

**If you don't:** if the liquid covers the heart, its line is below the heart's. It should be above the bubbles.

You've met every kind of move a pen can make now, and this table has them all. You'll never have to know it by heart:

| Move | Draws | It needs to know |
|---|---|---|
| `M` | nothing. It lifts the pen and puts it down | the place |
| `L` | a straight line | the place |
| `H` and `V` | a straight line across, or up and down | only how far across, or only how far down |
| `Q` | a curve with one magnet | the magnet, then the place |
| `T` | a smooth curve after a `Q` | the place |
| `C` | a curve with two magnets | both magnets, then the place |
| `S` | a smooth curve after a `C` | its second magnet, then the place |
| `A` | a piece of a circle | the size twice, `0`, two switches, then the place |
| `Z` | a straight line back to the start | nothing |

We haven't used `H` or `S`. `H` is `V` lying on its side, and `S` does for `C` what `T` does for `Q`.

In files that other people made, you'll also see these letters in lowercase. **A small letter counts from where the pen is
now**, and not from the corner of the paper. So `l10 0` means *"10 squares to the right of here"*.
[Paths](../reference/shapes.md#d) has a picture of every one of them.

---

## Your whole drawing

This is everything that's in `potion.svg` now. If yours looks different in the game, compare the two, one line at a time:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <!-- the cork -->
  <rect x="51" y="5" width="18" height="14" rx="3" fill="peru"/>

  <!-- the glass -->
  <path d="M48 24 V42 A36 36 0 1 0 72 42 V24" fill="none" stroke="lightblue" stroke-width="5"/>

  <!-- the lip -->
  <rect x="42" y="16" width="36" height="9" rx="4" fill="white"/>

  <!-- the liquid -->
  <path d="M30 68 Q45 60 60 68 T90 68 A31 31 0 1 1 30 68" fill="purple"/>

  <!-- the bubbles -->
  <circle cx="42" cy="88" r="4" fill="violet"/>
  <circle cx="79" cy="92" r="3" fill="violet"/>
  <circle cx="72" cy="74" r="3.5" fill="violet"/>

  <!-- the heart -->
  <path d="M60 98 C46 90 44 78 52 77 C56 76 60 79 60 83 C60 79 64 76 68 77 C76 78 74 90 60 98 Z" fill="hotpink"/>

  <!-- the shine -->
  <line x1="36" y1="66" x2="33" y2="78" stroke="white" stroke-width="5" stroke-linecap="round"/>

  <!-- the sparkle -->
  <path d="M98 20 L101 29 L110 32 L101 35 L98 44 L95 35 L86 32 L95 29 Z" fill="gold"/>
</svg>
```

---

## Try it yourself

Remember the moon you drew in Lesson 2? It was a full one. **Now draw a crescent in the top-left corner.** It's two arcs
between the same two places: a big one round the outside, then a flatter one back again.

- The pen goes down at **26 12**, at the top of the moon.
- The outside is a circle of size **13**, and it ends at **26 36**, at the bottom. It goes round the *left*, the long way.
- The inside is a circle of size **16**, and it ends back at **26 12**. It goes round the *left* as well, the short way.
- Its colour is `khaki`.

You have to work out four switches, two for each arc.

<details>
<summary>Hint</summary>

The first of the two switches is easy: *long* is `1`, and *short* is `0`. For the second one, think of a clock. Its hands
go from the bottom, up the left side, to the top.

</details>

<details>
<summary>Answer</summary>

```xml
  <!-- the moon -->
  <path d="M26 12 A13 13 0 1 0 26 36 A16 16 0 0 1 26 12" fill="khaki"/>
```

- **The outside** goes from the top, down the left side, to the bottom. That's the long way, `1`, and a clock's hands go
  *up* the left side, so it's the opposite way, `0`.
- **The inside** goes from the bottom, up the left side, to the top. That's the short way, `0`, and it's the same way as a
  clock's hands, `1`.

**You should see:** a pale yellow crescent, with its points on the right.

**If you don't:** if it's a fat moon, or a round one with a dent, one of the switches is wrong. Change them one at a time,
and watch what each one does.

<p><img src="../../../../images/css/svg/introduction/06-round-lines/answer-crescent.webp" alt="The glass bottle with a pale yellow crescent moon to the left of its neck" width="430"></p>

Before the next lesson, delete the moon, so your drawing matches the pictures again.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[06-round-lines](../../../../examples/css/svg/introduction/06-round-lines/).
If your drawing looks different, compare your `potion.svg` with this one, line by line. The mod's [README](../../../../examples/css/svg/introduction/06-round-lines/README.md) says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [potion.svg](../../../../examples/css/svg/introduction/06-round-lines/src/main/resources/assets/wolfquest/textures/gui/potion.svg) | is your drawing | **changed** |
| [quest.css](../../../../examples/css/svg/introduction/06-round-lines/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is the quest panel's stylesheet | the same |
| [QuestPage.java](../../../../examples/css/svg/introduction/06-round-lines/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [grid.svg](../../../../examples/css/svg/introduction/06-round-lines/src/main/resources/assets/wolfquest/textures/gui/grid.svg) | is the numbered grid behind it | the same |
| [drawing.css](../../../../examples/css/svg/introduction/06-round-lines/src/main/resources/assets/wolfquest/ui/styles/drawing.css) | is the drawing board's stylesheet | the same |
| [DrawingBoard.java](../../../../examples/css/svg/introduction/06-round-lines/src/main/java/com/example/wolfquest/DrawingBoard.java) | sets up the drawing board | the same |
| [WolfQuestPlugin.java](../../../../examples/css/svg/introduction/06-round-lines/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds both apps to the launcher | the same |
| [WolfQuest.java](../../../../examples/css/svg/introduction/06-round-lines/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the quest's app | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../../examples/css/svg/introduction/06-round-lines/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../../examples/css/svg/introduction/06-round-lines/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../../examples/css/svg/introduction/06-round-lines/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../../examples/css/svg/introduction/06-round-lines/build.gradle.kts),
[settings.gradle.kts](../../../../examples/css/svg/introduction/06-round-lines/settings.gradle.kts),
[gradle.properties](../../../../examples/css/svg/introduction/06-round-lines/gradle.properties),
[gradlew](../../../../examples/css/svg/introduction/06-round-lines/gradlew),
[gradlew.bat](../../../../examples/css/svg/introduction/06-round-lines/gradlew.bat),
[gradle-wrapper.jar](../../../../examples/css/svg/introduction/06-round-lines/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../../examples/css/svg/introduction/06-round-lines/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../../examples/css/svg/introduction/06-round-lines/.gitignore).

The *Try it yourself* answer is in its own
[potion.svg](../../../../examples/css/svg/introduction/try-it-yourself/06-round-lines/src/main/resources/assets/wolfquest/textures/gui/potion.svg),
outside the mod.

---

## You can now

- **make any shape hollow**, and draw round its edge
- **draw a piece of a circle**, and fix it when it goes the wrong way
- **mix straight lines, curves and arcs** in one path

---

## Next

Every shape is where it should be. You won't have to move another one, and that's the hardest half of drawing done. But the
colours are flat, like cut paper. In
[Lesson 7: Colours and gradients: make the drawing glow](07-colours-and-gradients.md), the same shapes turn into shining
glass and glowing liquid.
