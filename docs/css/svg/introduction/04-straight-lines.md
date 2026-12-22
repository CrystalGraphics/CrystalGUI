---
title: "Paths: draw any shape with straight sides"
description: Move a pen from place to place with a path, one move at a time, and turn a single line into a gold sparkle.
sidebar_position: 4
kind: lesson
---

# Paths: draw any shape with straight sides

You've drawn circles, rectangles and lines, and each of them has a tag of its own. But there's no `<star>` tag, no
`<sword>` and no `<lightning>`. There couldn't be one for everything you might want to draw.

So SVG gives you a pen instead. A **path** is a list of moves for that pen: *"go here, then here, then here"*. In this
lesson, you'll make the simplest path there is, a single line, and add one move at a time until it's a sparkle:

<!-- remake: python tools/studio/studio.py take css/svg/introduction/04-straight-lines -->

<p><img src="../../../../images/css/svg/introduction/04-straight-lines/star-steps.webp" alt="Six drawings, one for each step: a single gold line, three sides of a diamond, a closed diamond, a diamond filled with gold, a diamond with one side pulled in, and a gold star with four points" width="880"></p>

**Get ready to:**

- put a pen down, and draw a line with it
- go round the corners of a shape, and close it
- fill your own shape with colour
- work out the last corners of a star by yourself

---

## What you need

- **Your bottle from the last lesson**, on the drawing board. If you don't have it, copy
  [potion.svg](../../../../examples/css/svg/introduction/03-simple-shapes/src/main/resources/assets/wolfquest/textures/gui/potion.svg)
  from that lesson's mod.

---

## 1. Put the pen down and draw a line

Imagine your friend on the phone again. This time you don't say *"draw a circle"*. You say *"Put your pen down at 98
across, 20 down. Now draw a straight line to 110 across, 32 down."* That's a path.

Its tag is `path`, and all of the pen's moves go in one attribute, called `d`. Add this at the end of your drawing, above
`</svg>`:

```xml
  <!-- the sparkle -->
  <path d="M98 20 L110 32" fill="none" stroke="gold" stroke-width="2"/>
```

Start with what's inside the quotes after `d=`. There are two moves in it. **Each move is a letter, then the place to go
to:** how far across, then how far down, with a space between them.

| Move | What it says |
|---|---|
| `M98 20` | put the pen down at 98 across, 20 down. `M` is for *move*. It doesn't draw anything yet |
| `L110 32` | draw a straight line from there to 110 across, 32 down. `L` is for *line* |

You don't have to say where the line *starts*, as you did with `x1` and `y1`. It starts wherever the pen is. That's the
whole trick of a path: **each move carries on from the last one.**

The other three attributes are about the pen and its colours:

- **`stroke="gold"` and `stroke-width="2"`** are the pen's colour and its thickness. You used both of them for the shine.
- **`fill="none"`** says *"don't colour anything in"*. Soon this line will have an inside, and without `fill="none"`, SVG
  would colour it black.

**You should see:** a short gold line in the empty space on the right of the neck. It goes down and to the right.

| On your drawing board | Close up |
|:---:|:---:|
| <img src="../../../../images/css/svg/introduction/04-straight-lines/first-line.webp" alt="The bottle, with a short gold line to the right of its neck" width="430"> | <img src="../../../../images/css/svg/introduction/04-straight-lines/line-map.webp" alt="The gold line, enlarged on the grid. Its start is labelled M98 20, and its end L110 32" width="430"> |

**If you don't:** check that the first letter in `d` is an `M`. If a path starts any other way, the pen was never put
down, so nothing is drawn.

---

## 2. Go round two more corners

One line isn't a shape yet, so let's keep going. Your friend's pen is still on the paper at 110 32. Tell it to go to the
bottom, and then to the left. Add two more moves to the end of `d`:

```xml
  <path d="M98 20 L110 32 L98 44 L86 32" fill="none" stroke="gold" stroke-width="2"/>
```

Follow it with your finger, close up:

<p><img src="../../../../images/css/svg/introduction/04-straight-lines/diamond-map.webp" alt="Three gold lines, enlarged on the grid. They go from the top, labelled M98 20, to the right, L110 32, to the bottom, L98 44, to the left, L86 32. The last side, from the left back to the top, is missing" width="560"></p>

- **`L98 44`** goes from the right corner down to the bottom one. It's straight below the start, because both are 98
  across.
- **`L86 32`** goes up to the left corner. It's level with the right one, because both are 32 down.

**You should see:** three sides of a diamond, with a gap at the top left.

**If you don't:** if a line shoots off across the paper, two numbers in a pair have changed places, or one is missing. Each
`L` needs two: across, then down.

---

## 3. Close the shape

There's one side left, from the left corner back to where you started. You could write `L98 20`. But going back to the
start is something you'll want at the end of nearly every shape, so it has a letter of its own, **`Z`**. Put it at the end
of `d`:

```xml
  <path d="M98 20 L110 32 L98 44 L86 32 Z" fill="none" stroke="gold" stroke-width="2"/>
```

`Z` doesn't need any numbers after it. It means *"go straight back to where the pen was put down, and close the
shape"*, and the pen remembers where that was.

**You should see:** a whole diamond, with four sides and nothing inside it.

<p><img src="../../../../images/css/svg/introduction/04-straight-lines/closed.webp" alt="The bottle, with the gold outline of a small diamond to the right of its neck" width="430"></p>

**If you don't:** if there's still a gap, check that the `Z` is inside the quotes, after the `32`.

---

## 4. Fill it with gold

A sparkle shouldn't be hollow. You've had `fill` on every circle and rectangle so far, and it works on a path in the same
way: it colours in everything inside the line.

We don't need the pen's own colour any more, so take out `stroke` and `stroke-width`, and change `none` to `gold`:

```xml
  <path d="M98 20 L110 32 L98 44 L86 32 Z" fill="gold"/>
```

**You should see:** a solid gold diamond. It looks a bit smaller, because the outline is gone.

<p><img src="../../../../images/css/svg/introduction/04-straight-lines/diamond.webp" alt="The bottle, with a small solid gold diamond to the right of its neck" width="430"></p>

**If you don't:** if the diamond has disappeared, `fill` still says `none`. It has no stroke now either, so there's
nothing left to see.

You've just drawn a shape that SVG doesn't have a name for. **Any shape with straight sides is made like this:** put the
pen down at one corner, go round the others, and close it.

---

## 5. Pull one side in

A diamond isn't a sparkle yet. A sparkle has long, thin points, because its sides are pinched in towards the middle. So
we need another corner *between* the top and the right, close to the middle.

Here's the plan, with the middle of the shape marked:

<p><img src="../../../../images/css/svg/introduction/04-straight-lines/star-map.webp" alt="The star, enlarged on the grid, over the diamond's outline. Its middle is marked at 98 32. The first new corner, between the top and the right, is labelled 101 29" width="560"></p>

The middle is at 98 across, 32 down. The new corner is a little to the right of it and a little above it: **3 squares
right and 3 squares up**. That's 98 + 3, which is **101**, and 32 − 3, which is **29**. Up means a *smaller* number,
because you count from the top.

The pen has to stop there on its way from the top to the right. So the new move goes between those two:

```xml
  <path d="M98 20 L101 29 L110 32 L98 44 L86 32 Z" fill="gold"/>
```

**You should see:** a diamond with a bite taken out of its top-right side.

<p><img src="../../../../images/css/svg/introduction/04-straight-lines/one-corner.webp" alt="The gold shape beside the bottle now has its top-right side pinched in towards the middle" width="430"></p>

**If you don't:** if a spike sticks out instead, check that `L101 29` comes straight after `M98 20`. The pen visits the
corners in the order you write them.

---

## 6. Finish the star

The other three sides need the same thing. Each new corner is 3 squares from the middle, across and down, and each goes
between the two corners you already have.

**Work out these three yourself.** The middle is at 98 32:

| The new corner is | Across | Down |
|---|---|---|
| right and up (you've done this one) | 98 + 3 = 101 | 32 − 3 = 29 |
| right and **down**, between the right and the bottom | 98 + 3 = | 32 + 3 = |
| **left** and down, between the bottom and the left | | |
| left and up, between the left and the top | | |

<details>
<summary>Check your corners</summary>

| The new corner is | Across | Down |
|---|---|---|
| right and down | 101 | 35 |
| left and down | 95 | 35 |
| left and up | 95 | 29 |

</details>

Now put each one between its two neighbours. The last one goes after `L86 32` and before the `Z`:

```xml
  <path d="M98 20 L101 29 L110 32 L101 35 L98 44 L95 35 L86 32 L95 29 Z" fill="gold"/>
```

It looks like a secret code, but you know what every letter and number in it does, because you put them there. Read it out
loud: *"Start at the top. In. Right. In. Bottom. In. Left. In. Close it."*

**You should see:** a gold star with four points.

<p><img src="../../../../images/css/svg/introduction/04-straight-lines/sparkle.webp" alt="The bottle, with a gold four-pointed star to the right of its neck" width="560"></p>

**If you don't:** if one of the sides still bulges, or a line crosses the star, compare your `d` with the one above, one
pair at a time. It's always one pair that's missing, or in the wrong place.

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

  <!-- the sparkle -->
  <path d="M98 20 L101 29 L110 32 L101 35 L98 44 L95 35 L86 32 L95 29 Z" fill="gold"/>
</svg>
```

---

## Try it yourself

Something this strong needs a warning. **Draw a gold lightning bolt in the top-left corner.** It only has straight sides,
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
<summary>Hint</summary>

Say it to your friend: *"Put the pen down at 20 across, 10 down. Go to 10, 30. Go to…"* The first place gets an `M`, every
other one gets an `L`, and there's a `Z` at the end.

</details>

<details>
<summary>Answer</summary>

```xml
  <!-- the lightning -->
  <path d="M20 10 L10 30 L20 30 L15 45 L30 25 L20 25 L25 10 Z" fill="gold"/>
```

**You should see:** a gold lightning bolt to the left of the bottle.

**If you don't:** if the bolt is lying on its side, its pairs are the wrong way round. *Across* always comes first.

<p><img src="../../../../images/css/svg/introduction/04-straight-lines/answer-bolt.webp" alt="The bottle with the gold star on its right, and a gold lightning bolt on its left" width="430"></p>

Before the next lesson, delete the bolt, so your drawing matches the pictures again.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[04-straight-lines](../../../../examples/css/svg/introduction/04-straight-lines/).
If your drawing looks different, compare your `potion.svg` with this one, line by line. The mod's [README](../../../../examples/css/svg/introduction/04-straight-lines/README.md) says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [potion.svg](../../../../examples/css/svg/introduction/04-straight-lines/src/main/resources/assets/wolfquest/textures/gui/potion.svg) | is your drawing | **changed** |
| [quest.css](../../../../examples/css/svg/introduction/04-straight-lines/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is the quest panel's stylesheet | the same |
| [QuestPage.java](../../../../examples/css/svg/introduction/04-straight-lines/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [grid.svg](../../../../examples/css/svg/introduction/04-straight-lines/src/main/resources/assets/wolfquest/textures/gui/grid.svg) | is the numbered grid behind it | the same |
| [drawing.css](../../../../examples/css/svg/introduction/04-straight-lines/src/main/resources/assets/wolfquest/ui/styles/drawing.css) | is the drawing board's stylesheet | the same |
| [DrawingBoard.java](../../../../examples/css/svg/introduction/04-straight-lines/src/main/java/com/example/wolfquest/DrawingBoard.java) | sets up the drawing board | the same |
| [WolfQuestPlugin.java](../../../../examples/css/svg/introduction/04-straight-lines/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds both apps to the launcher | the same |
| [WolfQuest.java](../../../../examples/css/svg/introduction/04-straight-lines/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the quest's app | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../../examples/css/svg/introduction/04-straight-lines/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../../examples/css/svg/introduction/04-straight-lines/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../../examples/css/svg/introduction/04-straight-lines/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../../examples/css/svg/introduction/04-straight-lines/build.gradle.kts),
[settings.gradle.kts](../../../../examples/css/svg/introduction/04-straight-lines/settings.gradle.kts),
[gradle.properties](../../../../examples/css/svg/introduction/04-straight-lines/gradle.properties),
[gradlew](../../../../examples/css/svg/introduction/04-straight-lines/gradlew),
[gradlew.bat](../../../../examples/css/svg/introduction/04-straight-lines/gradlew.bat),
[gradle-wrapper.jar](../../../../examples/css/svg/introduction/04-straight-lines/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../../examples/css/svg/introduction/04-straight-lines/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../../examples/css/svg/introduction/04-straight-lines/.gitignore).

The *Try it yourself* answer is in its own
[potion.svg](../../../../examples/css/svg/introduction/try-it-yourself/04-straight-lines/src/main/resources/assets/wolfquest/textures/gui/potion.svg),
outside the mod.

---

## You can now

- **read a path**, one move at a time
- **draw any shape with straight sides**, from a list of its corners
- **choose between an outline and a filled shape**

---

## Next

Every line you've drawn so far is straight, and nothing in a potion is. In
[Lesson 5: Curves: bend a line with a magnet](05-curves.md), you'll take a straight line and pull it into a wave.
