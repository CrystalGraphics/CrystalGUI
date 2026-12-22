---
title: "Curves: bend a line with a magnet"
description: Pull a straight line into a hill, move the magnet that bends it, make a wave, and add a heart from a drawing program.
sidebar_position: 5
kind: lesson
---

# Curves: bend a line with a magnet

The liquid in your bottle is a perfect ball, right up to the top. Real liquid has a surface, and it's never quite still.
So in this lesson, we'll draw that surface: one line across the bottle, with a wave in it.

You can't draw a wave with straight lines, so your pen has to learn how to bend. After that, we'll put a heart in the
potion, because this one heals people:

<!-- remake: python tools/studio/studio.py take css/svg/introduction/05-curves -->

<p><img src="../../../../images/css/svg/introduction/05-curves/heart-moved.webp" alt="The bottle, with a light pink wave across it, a pink heart in the middle, and a bubble on each side of the heart" width="560"></p>

**Get ready to:**

- bend a straight line into a hill
- move the magnet that bends it, and find out what it does
- join two curves into a wave
- take a heart out of a drawing program, and change it by hand

---

## What you need

- **Your drawing from the last lesson**, with the sparkle in it. If you don't have it, copy
  [potion.svg](../../../../examples/css/svg/introduction/04-straight-lines/src/main/resources/assets/wolfquest/textures/gui/potion.svg)
  from that lesson's mod.

---

## 1. Start with a straight line

Let's begin with something you can already do. The surface goes from the left side of the bottle to the right side, 68
squares down. Add this below the bottle, and above the bubbles:

```xml
  <!-- the surface -->
  <path d="M30 68 L90 68" fill="none" stroke="violet" stroke-width="3"/>
```

You know all of this from the last lesson: *"Put the pen down at 30 across, 68 down. Draw a straight line to 90 across,
68 down."* The pen is violet, and it's 3 squares thick.

**You should see:** a straight pink line across the bottle, in front of the purple and behind the bubbles.

<p><img src="../../../../images/css/svg/introduction/05-curves/straight.webp" alt="The bottle with a straight light pink line across its upper half" width="430"></p>

**If you don't:** if you can't see the line, it's above the bottle in the file, so the purple circle covers it. Move it
down, below the bottle.

---

## 2. Bend it into a hill

Now for something new. Imagine that your line is made of soft wire, and you hold a **magnet** above the middle of it.
The two ends stay where they are, but the middle is pulled up towards the magnet.

That's what the letter **`Q`** does. It draws to a place, as `L` does, but it wants to know where the magnet is first:

```xml
  <path d="M30 68 Q60 48 90 68" fill="none" stroke="violet" stroke-width="3"/>
```

| Move | What it says |
|---|---|
| `M30 68` | put the pen down at 30 across, 68 down. This hasn't changed |
| `Q60 48 90 68` | hold a magnet at **60 across, 48 down**, and draw to **90 across, 68 down** |

So there are two places after a `Q`. The first is the magnet, and the second is where the line ends up. Here they are on
the paper:

<p><img src="../../../../images/css/svg/introduction/05-curves/hill-map.webp" alt="A gold curve like a hill, enlarged on the grid. Its ends are labelled 30 68 and 90 68. A white dot high above its middle is labelled magnet, 60 48, with dashed lines from it to both ends" width="560"></p>

**The line never reaches the magnet.** It's only pulled towards it, and gets about halfway there. Drawing programs call
the magnet a *control point*, in case you ever see that name.

**You should see:** the line rises in the middle, like a hill.

<p><img src="../../../../images/css/svg/introduction/05-curves/hill.webp" alt="The bottle with a light pink curve across it that rises in the middle" width="430"></p>

**If you don't:** if the line is still straight, check that you changed the `L` into a `Q`. If the line has disappeared, a
number is missing: a `Q` needs four of them.

---

## 3. Move the magnet

The best way to understand a magnet is to move it. You can't break anything, so try each of these, one at a time, and
**guess first**. You're only changing the two numbers straight after `Q`:

| Write | Where the magnet is |
|---|---|
| `Q60 28 90 68` | much higher |
| `Q60 88 90 68` | below the line |
| `Q36 40 90 68` | above the line, but over to the left |

**You should see:** a taller hill, then a dip, then a hill that leans to the left:

<p><img src="../../../../images/css/svg/introduction/05-curves/magnets.webp" alt="Three gold curves, each with its magnet as a white dot. High above the middle, it makes a tall hill. Below, it makes a dip. Above the left end, it makes a hill that leans to the left" width="880"></p>

The further away the magnet is, the more the line bends. And the line always bends *towards* it. That's really all there is
to a curve.

**If you don't:** if the end of the line moved instead, you changed the last two numbers. Those are where the line ends up,
so leave them at `90 68`.

When you've played enough, put it back to `Q60 48 90 68`.

---

## 4. Join two curves into a wave

A wave is a hill, then a dip. You've just made one of each, so now we only have to put them side by side: a hill from the
left end to the middle, then a dip from the middle to the right end.

The middle of the line is at **60** across, so that's where the first curve ends and the second one starts:

```xml
  <path d="M30 68 Q45 60 60 68 Q75 76 90 68" fill="none" stroke="violet" stroke-width="3"/>
```

| Move | What it says |
|---|---|
| `M30 68` | put the pen down at the left end |
| `Q45 60 60 68` | with a magnet **above**, at 45 60, draw to the middle, at 60 68 |
| `Q75 76 90 68` | with a magnet **below**, at 75 76, draw to the right end, at 90 68 |

Each magnet is halfway along its own curve. The first is 8 squares above the line, because 68 − 8 is 60. The second is 8
squares below it, because 68 + 8 is 76:

<p><img src="../../../../images/css/svg/introduction/05-curves/wave-map.webp" alt="A gold wave, enlarged. Its first half bends up towards a white dot labelled 45 60. Its second half bends down towards a white dot labelled 75 76" width="720"></p>

**You should see:** a gentle wave across the bottle, higher on the left and lower on the right.

<p><img src="../../../../images/css/svg/introduction/05-curves/wave.webp" alt="The bottle with a light pink wave across it" width="430"></p>

**If you don't:** if there's a sharp corner in the middle of the wave, one of the magnets is on the wrong side. One has to
be above 68, and the other below it.

---

## 5. Write the wave the short way

Look at those two magnets again. They're opposites: the first pulls up by 8, and the second pulls down by 8. So once you
know the first one, you know the second. SVG can work that out for you, with the letter **`T`**. It only needs to know
where the line ends up:

```xml
  <path d="M30 68 Q45 60 60 68 T90 68" fill="none" stroke="violet" stroke-width="3"/>
```

`T90 68` means *"carry on smoothly to 90 across, 68 down"*. It takes the last magnet and flips it to the other side.

**You should see:** the same wave as before. Nothing changed, and that's right: it's only a shorter way to write it. It
also has one good surprise. In [Lesson 9](09-animate-it.md), you'll move one magnet, and the other half of the wave will
follow by itself.

**If you don't:** if the right half of the wave is missing or straight, check that you wrote `T90 68`, with only one pair
of numbers after the `T`.

---

## 6. Put a heart in it

This potion heals people, and nothing on it says so yet. A small heart would.

You *could* work out a heart with magnets by hand, but you'd be moving them for a long time. **It's much quicker in a drawing
program**, such as [Inkscape](https://inkscape.org/), which is free. You drag the magnets around with the mouse until it
looks right, save the drawing as an SVG, then open the file as text and copy the path out of it.

We've done that part for you. Copy this, and put it below the bubbles. You're not expected to work out its numbers:

```xml
  <!-- the heart -->
  <path d="M60 98 C46 90 44 78 52 77 C56 76 60 79 60 83 C60 79 64 76 68 77 C76 78 74 90 60 98 Z" fill="hotpink"/>
```

You can still read a lot of it, though. It starts with `M60 98`, so the pen is put down at the heart's bottom point. It ends
with `Z`, so the shape is closed. In between, there's one new letter, four times.

**`C` is a curve with two magnets.** The first pulls the line as it sets off, and the second pulls it as it arrives. So
three places come after it: magnet, magnet, end. Here's the first of the four curves, which draws the heart's left side:

<p><img src="../../../../images/css/svg/introduction/05-curves/heart-map.webp" alt="A pink heart, enlarged on the grid. Its left side is drawn in gold, from the bottom point to the top of the left half. Two white dots to its left are labelled magnet 1 and magnet 2, with dashed lines from the ends of the gold curve to them" width="560"></p>

`C46 90 44 78 52 77` means *"set off towards 46 90, arrive from 44 78, and end up at 52 77"*. The other three curves go
over the top of the left half, over the top of the right half, and back down to the point.

**You should see:** a pink heart in the bottle. One of the three bubbles has disappeared behind it, and we'll fix that
next.

<p><img src="../../../../images/css/svg/introduction/05-curves/heart.webp" alt="The bottle with a wave across it and a pink heart in the middle. Only two of the three bubbles can be seen" width="430"></p>

**If you don't:** if part of the heart is missing, or it has a spike, a number was left out when you copied it. Copy the
whole line again. When CrystalGUI can't understand part of a path, it draws everything up to there and stops.

Being able to read a path means you can change one, too. **Try it:** `98` is in there twice, at the start and at the end.
Make both of them `104`, and the heart gets a longer point. Then put them back to `98`.

---

## 7. Move the bubbles out of the way

The heart is on top of the bubbles, because its line comes after theirs. Let's move them to the sides, where there's room.
You've written these lines before, so change the numbers yourself:

| | Across | Down | Middle to edge |
|---|---|---|---|
| first bubble | 42 | 88 | 4 |
| second bubble | 79 | 92 | 3 |
| third bubble | 72 | 74 | 3.5 |

The last one is `3.5`, which is three and a half squares. Every number in an SVG can have a decimal point.

<details>
<summary>Check your three lines</summary>

```xml
  <circle cx="42" cy="88" r="4" fill="violet"/>
  <circle cx="79" cy="92" r="3" fill="violet"/>
  <circle cx="72" cy="74" r="3.5" fill="violet"/>
```

</details>

**You should see:** a heart with bubbles on both sides of it, and nothing in its way. The third bubble touches the wave, as if
it's about to pop.

| Before | After |
|:---:|:---:|
| <img src="../../../../images/css/svg/introduction/05-curves/heart.webp" alt="One of the three bubbles is hidden behind the heart" width="430"> | <img src="../../../../images/css/svg/introduction/05-curves/heart-moved.webp" alt="The bubbles are on both sides of the heart" width="430"> |

**If you don't:** if a bubble has disappeared, it's probably behind the heart. Check its two numbers against the table.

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

  <!-- the surface -->
  <path d="M30 68 Q45 60 60 68 T90 68" fill="none" stroke="violet" stroke-width="3"/>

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

Something in that bottle must be warm. **Draw a wisp of steam in the empty space on the left.** It's one line that rises
from the bottom to the top and sways as it goes:

- it starts at **14** across, **58** down
- its first curve has a magnet at **22 51**, and ends at **14 44**
- then it carries on smoothly to **14 30**
- the pen is `lightblue`, and 2 thick

Before you save, look at that magnet. **Which way will the first curve bend? And the second one?**

<details>
<summary>Hint</summary>

It's written like the wave: an `M`, a `Q` with its magnet, and a `T` that carries on. It's a line and not a shape, so it
needs `fill="none"`.

</details>

<details>
<summary>Answer</summary>

```xml
  <!-- the steam -->
  <path d="M14 58 Q22 51 14 44 T14 30" fill="none" stroke="lightblue" stroke-width="2"/>
```

The magnet is at 22 across, to the right of the line, so the first curve bends right. `T` flips it to the other side, so
the second one bends left.

**You should see:** a pale blue wisp that rises on the left of the bottle.

**If you don't:** if you see a black shape, `fill="none"` is missing.

<p><img src="../../../../images/css/svg/introduction/05-curves/answer-steam.webp" alt="The bottle with a pale blue wavy line rising to the left of its neck" width="430"></p>

Before the next lesson, delete the steam, so your drawing matches the pictures again.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[05-curves](../../../../examples/css/svg/introduction/05-curves/).
If your drawing looks different, compare your `potion.svg` with this one, line by line. The mod's [README](../../../../examples/css/svg/introduction/05-curves/README.md) says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [potion.svg](../../../../examples/css/svg/introduction/05-curves/src/main/resources/assets/wolfquest/textures/gui/potion.svg) | is your drawing | **changed** |
| [quest.css](../../../../examples/css/svg/introduction/05-curves/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is the quest panel's stylesheet | the same |
| [QuestPage.java](../../../../examples/css/svg/introduction/05-curves/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [grid.svg](../../../../examples/css/svg/introduction/05-curves/src/main/resources/assets/wolfquest/textures/gui/grid.svg) | is the numbered grid behind it | the same |
| [drawing.css](../../../../examples/css/svg/introduction/05-curves/src/main/resources/assets/wolfquest/ui/styles/drawing.css) | is the drawing board's stylesheet | the same |
| [DrawingBoard.java](../../../../examples/css/svg/introduction/05-curves/src/main/java/com/example/wolfquest/DrawingBoard.java) | sets up the drawing board | the same |
| [WolfQuestPlugin.java](../../../../examples/css/svg/introduction/05-curves/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds both apps to the launcher | the same |
| [WolfQuest.java](../../../../examples/css/svg/introduction/05-curves/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the quest's app | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../../examples/css/svg/introduction/05-curves/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../../examples/css/svg/introduction/05-curves/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../../examples/css/svg/introduction/05-curves/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../../examples/css/svg/introduction/05-curves/build.gradle.kts),
[settings.gradle.kts](../../../../examples/css/svg/introduction/05-curves/settings.gradle.kts),
[gradle.properties](../../../../examples/css/svg/introduction/05-curves/gradle.properties),
[gradlew](../../../../examples/css/svg/introduction/05-curves/gradlew),
[gradlew.bat](../../../../examples/css/svg/introduction/05-curves/gradlew.bat),
[gradle-wrapper.jar](../../../../examples/css/svg/introduction/05-curves/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../../examples/css/svg/introduction/05-curves/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../../examples/css/svg/introduction/05-curves/.gitignore).

The *Try it yourself* answer is in its own
[potion.svg](../../../../examples/css/svg/introduction/try-it-yourself/05-curves/src/main/resources/assets/wolfquest/textures/gui/potion.svg),
outside the mod.

---

## You can now

- **bend a line** with a magnet, and say which way it will go
- **join curves into a wave** that has no corners
- **take a shape from a drawing program**, read it, and change it

---

## Next

There's a surface now, but it's only a line on a purple ball, and you still can't see any glass. In
[Lesson 6: Round lines: draw the glass and fill it](06-round-lines.md), you'll turn that ball into a real bottle, and pour
the potion in.
