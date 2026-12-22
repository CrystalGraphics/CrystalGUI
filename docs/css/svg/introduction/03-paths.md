---
title: "Paths: draw any shape"
description: Move a pen across the paper with a path, and draw a star, a glass bottle, a wave and a heart.
sidebar_position: 3
kind: lesson
---

# Paths: draw any shape

Your bottle is made of circles and rectangles, and it shows. The liquid is a perfect ball, and you can't see any glass
round it. For a wave on top of the liquid, or a heart floating in it, there's no `<wave>` or `<heart>` to use.

There's a **path** instead: a pen that you move across the paper yourself. It can draw every shape there is.

<!-- remake: python tools/studio/studio.py take css/svg/introduction/03-paths -->

<p><img src="../../../../images/css/svg/introduction/03-paths/heart.webp" alt="The Drawing board with a glass bottle. Purple liquid with a wavy top fills half of it, with a pink heart and three bubbles in it. There's a gold four-pointed star beside the neck" width="560"></p>

**Get ready to:**

- move a pen in straight lines, and draw a sparkle
- bend its line round a circle, and draw the bottle's glass
- pull its line into a wave, and draw the liquid
- put two curves together, and draw a heart

---

## What you need

- **Your potion from the last lesson**, on the drawing board. If you don't have it, copy
  [potion.svg](../../../../examples/css/svg/introduction/02-simple-shapes/src/main/resources/assets/wolfquest/textures/gui/potion.svg)
  from that lesson's mod.

---

## 1. Draw a sparkle with straight lines

Magic potions sparkle, so let's put a gold star beside the bottle. Add this at the end of `potion.svg`, above `</svg>`:

```xml
  <path d="M98 20 L101 29 L110 32 L101 35 L98 44 L95 35 L86 32 L95 29 Z" fill="gold"/>
```

That `d` looks like a secret code, but it's only a list of moves for the pen. Each move is a letter, then the place to
go: how far across, then how far down.

| You write | The pen |
|---|---|
| `M98 20` | is lifted, and put down at 98 across, 20 down. `M` is for *move*, and every path starts with one |
| `L101 29` | draws a straight line to 101 across, 29 down. `L` is for *line* |
| `Z` | draws a straight line back to where it was put down, and that closes the shape |

So you can read this path aloud: *"Put the pen down at the star's top. Draw a line to here, then to here, then to
here…"* Follow it one line at a time:

<p><img src="../../../../images/css/svg/introduction/03-paths/star-steps.webp" alt="Four drawings of the star on the numbered grid. First a gold dot at its top point, then two lines from it, then half of the star, then the whole star, filled with gold" width="880"></p>

When the pen has finished, `fill` colours everything inside its line, as it did for the circle.

**You should see:** a gold star with four points, to the right of the neck.

<p><img src="../../../../images/css/svg/introduction/03-paths/sparkle.webp" alt="The bottle from the last lesson, with a gold four-pointed star to the right of its neck" width="430"></p>

**If you don't:** check that there's an `M` at the start of `d`. A path that starts any other way has nowhere to put the
pen down, so nothing is drawn.

You've drawn a shape that SVG doesn't have a name for. Any shape with straight sides works the same way.

---

## 2. Bend the line, and draw the glass

Now for the glass. It's one line: down the left side of the neck, all the way round the bottle, and up the right side of
the neck. That's a `d` with only four moves in it.

First, **delete** the light blue neck and the purple circle. The new line does both their jobs. Then add this below the
three bubbles, and above the white shine:

```xml
  <path d="M48 24 V42 A36 36 0 1 0 72 42 V24" fill="none" stroke="lightblue" stroke-width="5"/>
```

`fill="none"` leaves the inside empty, so you can see into the bottle. The pen's line is 5 thick, and light blue.

You know `M`. `V` is a shorter way to write a line that goes straight up or down: it only needs to know how far *down* to
go, because *across* doesn't change. `H` does the same for a line straight across.

The new one is **`A`, for *arc***: a piece of a circle's edge. It has seven numbers, so let's take them a few at a time.

`A36 36` says the circle's radius, across and down. They're the same, so it's a circle and not an oval. The last two,
`72 42`, are where the pen has to end up, just as they are for `L`.

That isn't quite enough to choose one line, though. The pen can go round that circle on either side, and take the short
way or the long way. That makes four different routes between the same two dots:

<p><img src="../../../../images/css/svg/introduction/03-paths/arc-routes.webp" alt="Four drawings with the same two white dots. A gold line joins them in each: a short curve below, a short curve above, a long way round a circle above, and a long way round a circle below" width="880"></p>

The two switches in the middle choose the route, and each is `0` or `1`:

- **The first switch is the long way round.** `1` takes the long way, and `0` the short one.
- **The second switch is the direction.** `1` goes the way a clock's hands go, and `0` goes the other way.

Our pen is at the left side of the neck, and has to go down, round the bottom and up to the right side. That's the long
way, against the clock: `1 0`.

There's one number left, the `0` after `36 36`. It tilts an oval, and a circle looks the same however you turn it, so
leave it at 0.

**You should see:** an empty glass bottle, with the bubbles floating in it and the squared paper showing through.

<p><img src="../../../../images/css/svg/introduction/03-paths/glass.webp" alt="An empty bottle drawn with one light blue line. The bubbles and the shine are inside it, and the grid shows through" width="430"></p>

**If you don't:**

- **The bottle's bottom is missing, and there's a small curve across the neck:** the first switch is `0`.
- **The big circle is above the neck, off the top of the paper:** the second switch is `1`.

---

## 3. Fill it with liquid that has a wave on top

The bottle is empty, so let's pour something in. Liquid in a round bottle is flat or wavy on top, and follows the glass
underneath. Add this **above** the three bubbles, so they're in front of it:

```xml
  <path d="M30 68 Q45 60 60 68 T90 68 A31 31 0 1 1 30 68 Z" fill="purple"/>
```

The second half is what you've just learned: an arc, the long way round, this time with the clock. Its radius is 31, so
it stays inside the glass.

The wave is the first half, and it's made with **`Q`**. It has two places in it: `Q45 60` is a **magnet**, and `60 68` is
where the pen ends up. The pen sets off straight towards the magnet, but is pulled round to the end before it gets there.
The line never touches the magnet. It only bends towards it:

<p><img src="../../../../images/css/svg/introduction/03-paths/wave-map.webp" alt="A gold wave from left to right. Its first half bends up towards a white dot above it, labelled 45 60. Its second half bends down towards a grey dot below it" width="560"></p>

The magnet is above the line, so the wave goes up. Its proper name is a *control point*, and if you've dragged the
handles of a curve in a paint program, you've moved one.

**`T90 68` carries on the wave.** It only says where to end up, 90 across and 68 down. CrystalGUI puts its magnet where it
makes the curve smooth: on the other side of the line, which is the grey dot in the picture. So one `Q` and one `T` make
a hill and a valley.

**You should see:** purple liquid in the bottle, higher on the left than on the right. There's a little gap between it
and the glass, all the way round.

<p><img src="../../../../images/css/svg/introduction/03-paths/liquid.webp" alt="The bottle is half full of purple liquid with a wavy top, and the bubbles are in front of it" width="430"></p>

**If you don't:** if the purple shape is outside the bottle, or only covers its top, compare the two switches in the
second half with `1 1`.

---

## 4. Put a heart in it

This potion heals people, and nothing on it says so yet. A small heart would. Its curves are too sharp for one magnet
each, so we need the last kind of curve: **`C`, which has two magnets**. The first one pulls the line as it sets off, and
the second pulls it as it arrives.

Add the heart below the bubbles:

```xml
  <path d="M60 98 C46 90 44 78 52 77 C56 76 60 79 60 83 C60 79 64 76 68 77 C76 78 74 90 60 98 Z" fill="hotpink"/>
```

It starts at the heart's bottom point, and goes up the left side. Here's the first curve on its own, with its two
magnets:

<p><img src="../../../../images/css/svg/introduction/03-paths/heart-map.webp" alt="A pink heart, enlarged on the grid. The left side is drawn in gold, from the bottom point to the top of the left half. Two white dots to its left are labelled 1 and 2, with dashed lines from the ends of the gold curve to them" width="560"></p>

`C46 90 44 78 52 77` means *"leave towards 46 90, arrive from 44 78, and end up at 52 77"*. The other three curves go
over the top of the left half, over the top of the right half, and back down to the point.

**You don't have to be able to write that from nothing.** You can draw a heart in a program such as
[Inkscape](https://inkscape.org/), which is free, save the drawing as an SVG, then copy the `d` out of the file. What matters is that you can read it now, and change it: make the last `98` bigger, and the point gets longer.

The bubbles are in the heart's way, so move them to the sides. Change their three lines to these:

```xml
  <circle cx="42" cy="88" r="4" fill="violet"/>
  <circle cx="79" cy="92" r="3" fill="violet"/>
  <circle cx="72" cy="74" r="3.5" fill="violet"/>
```

**You should see:** a pink heart in the middle of the liquid, with bubbles on both sides of it.

| Before | After |
|:---:|:---:|
| <img src="../../../../images/css/svg/introduction/03-paths/liquid.webp" alt="The bottle half full of purple liquid, with three bubbles in the middle" width="430"> | <img src="../../../../images/css/svg/introduction/03-paths/heart.webp" alt="The same bottle with a pink heart in the middle of the liquid, and the bubbles beside it" width="430"> |

**If you don't:** if part of the heart is missing, or it has a spike, one of its numbers was left out or changed. Copy
the whole line again. When CrystalGUI can't read a path, it draws it up to the mistake.

That's a potion somebody would pay emeralds for. You've also met every kind of move a path has:

| Move | Draws | It needs |
|---|---|---|
| `M` | nothing: it puts the pen down | a place |
| `L`, `H`, `V` | a straight line | a place, or only across, or only down |
| `A` | a piece of a circle | the radius twice, a tilt, two switches, a place |
| `Q`, `T` | a curve with one magnet | the magnet and a place, or only a place |
| `C`, `S` | a curve with two magnets | both magnets and a place, or the second magnet and a place |
| `Z` | a straight line back to the start | nothing |

`S` does for `C` what `T` does for `Q`: it works out the first magnet for you. You'll also see these letters in
lowercase, in files from other people. A lowercase letter counts from where the pen is now, and not from the corner of
the paper. [Paths](../reference/shapes.md#d) has all of them, with a picture of each.

---

## Try it yourself

Something this strong needs a warning. **Draw a gold lightning bolt in the top-left corner.** It only has straight lines,
and these are its corners, in order:

| | Across | Down |
|---|---|---|
| start | 20 | 10 |
| 1 | 10 | 30 |
| 2 | 20 | 30 |
| 3 | 15 | 45 |
| 4 | 30 | 25 |
| 5 | 20 | 25 |
| 6 | 25 | 10 |

<details>
<summary>Answer</summary>

```xml
  <path d="M20 10 L10 30 L20 30 L15 45 L30 25 L20 25 L25 10 Z" fill="gold"/>
```

The pen is put down at the first corner with `M`, goes to each of the others with `L`, and `Z` takes it back.

**You should see:** a gold lightning bolt to the left of the bottle.

**If you don't:** if the bolt is lying on its side, some of its pairs are the wrong way round. *Across* always comes
first.

<p><img src="../../../../images/css/svg/introduction/03-paths/answer-bolt.webp" alt="The bottle with the gold star on its right, and a gold lightning bolt on its left" width="430"></p>

Before the next lesson, delete the bolt, so your drawing matches the pictures again.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[03-paths](../../../../examples/css/svg/introduction/03-paths/).
If your potion looks different, compare your `potion.svg` with this one, line by line. The mod's [README](../../../../examples/css/svg/introduction/03-paths/README.md) says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [potion.svg](../../../../examples/css/svg/introduction/03-paths/src/main/resources/assets/wolfquest/textures/gui/potion.svg) | is your drawing | **changed** |
| [grid.svg](../../../../examples/css/svg/introduction/03-paths/src/main/resources/assets/wolfquest/textures/gui/grid.svg) | is the numbered grid behind it | the same |
| [drawing.css](../../../../examples/css/svg/introduction/03-paths/src/main/resources/assets/wolfquest/ui/styles/drawing.css) | is the drawing board's stylesheet | the same |
| [quest.css](../../../../examples/css/svg/introduction/03-paths/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is the quest panel's stylesheet | the same |
| [DrawingBoard.java](../../../../examples/css/svg/introduction/03-paths/src/main/java/com/example/wolfquest/DrawingBoard.java) | sets up the drawing board | the same |
| [QuestPage.java](../../../../examples/css/svg/introduction/03-paths/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [WolfQuest.java](../../../../examples/css/svg/introduction/03-paths/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the quest's app | the same |
| [WolfQuestPlugin.java](../../../../examples/css/svg/introduction/03-paths/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds both apps to the launcher | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../../examples/css/svg/introduction/03-paths/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../../examples/css/svg/introduction/03-paths/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../../examples/css/svg/introduction/03-paths/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../../examples/css/svg/introduction/03-paths/build.gradle.kts),
[settings.gradle.kts](../../../../examples/css/svg/introduction/03-paths/settings.gradle.kts),
[gradle.properties](../../../../examples/css/svg/introduction/03-paths/gradle.properties),
[gradlew](../../../../examples/css/svg/introduction/03-paths/gradlew),
[gradlew.bat](../../../../examples/css/svg/introduction/03-paths/gradlew.bat),
[gradle-wrapper.jar](../../../../examples/css/svg/introduction/03-paths/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../../examples/css/svg/introduction/03-paths/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../../examples/css/svg/introduction/03-paths/.gitignore).

The *Try it yourself* answer is in its own
[potion.svg](../../../../examples/css/svg/introduction/try-it-yourself/03-paths/src/main/resources/assets/wolfquest/textures/gui/potion.svg),
outside the mod.

---

## You can now

- **read a path**, one move at a time
- **draw any shape with straight sides**, from a list of its corners
- **bend a line** round a circle, or pull it into a curve
- **take a shape from a drawing program**, and change it by hand

---

## Next

Every shape is where it should be, but the colours are flat, like cut paper. In
[Lesson 4: Colours and gradients: make the drawing glow](04-colours-and-gradients.md), the same shapes turn into glass, with
light in the liquid and a glow round the bottle.
