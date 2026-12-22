---
title: Draw your first circle
description: Set up a drawing board in the game, draw one circle on it, and change its numbers one at a time to see what each one does.
sidebar_position: 2
kind: lesson
---

# Draw your first circle

You've read an SVG, so you know what `<circle cx="60" cy="60" r="40" fill="purple"/>` means. In this lesson, you'll write
that line yourself and watch the circle appear in the game. Then you'll play with its numbers until you know what each
of them does without having to look it up.

This is where we'll stop: a purple ball near the bottom of the paper, with room above it for a neck. It doesn't look like
much yet, but it's the round part of your bottle:

<!-- remake: python tools/studio/studio.py take css/svg/introduction/02-your-first-circle -->

<p><img src="../../../../images/css/svg/introduction/02-your-first-circle/moved-down.webp" alt="A window called Drawing board, with a purple circle in the lower part of a numbered grid" width="560"></p>

**Get ready to:**

- set up a drawing board in the game, which changes as soon as you save
- write a circle, and see it appear
- find out what each of its numbers does, by changing them

---

## What you need

- **The finished quest panel** from
  [Lesson 9 of Introduction to CSS](../../introduction/09-finish-the-quest-panel.md). If you don't have it, start from
  [its whole mod](../../../../examples/css/introduction/09-finish-the-quest-panel/).
- **To know what a tag and an attribute are.**
  [Page 1: Introduction to SVG](01-introduction-to-svg.md) explains both, and you don't need to have seen any code like it
  before.
- **An editor that can save plain text**, such as the one you write your Java in.

---

## 1. Set up your drawing board

**This step is setup, not drawing.** You could check your drawing in the quest panel, but it would be as small as an
emerald there. So let's make a second window that shows it big, on squared paper. You'll copy five small pieces, one
after another, and after today you won't have to change four of them again.

If you'd rather not copy them, open [this lesson's whole mod](../../../../examples/css/svg/introduction/02-your-first-circle/)
instead, delete the line that starts with `<circle` in its `potion.svg`, and go to step 2.

**The window.** Put this in `src/main/java/com/example/wolfquest/DrawingBoard.java`:

```java
package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.ui.dom.UIElement;

public final class DrawingBoard {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:drawing")
            .title("Drawing board")
            .window(w -> w.size(440, 440))
            .sheet("wolfquest:drawing")
            .routes(r -> r.page("main", app -> new UIElement().addClass("board")))
            .start("main")
            .build();

    private DrawingBoard() {
    }
}
```

It makes an app in the same way as `WolfQuest.java` did. This one is called *Drawing board*, and there's only one empty
element in its window, with the class `board`. You'll choose what that element looks like with CSS, as you did for
`.panel`.

**The launcher.** Now add the new app to the list that players choose from. In `WolfQuestPlugin.java`, find the line that
adds `WolfQuest.APP`, and put this one below it:

```java
        add.application(DrawingBoard.APP);
```

**The stylesheet.** Put this in `src/main/resources/assets/wolfquest/ui/styles/drawing.css`:

```css
/* Your drawing, with the numbered grid behind it */

.board {
    width: 100%;
    height: 100%;
    background: url("wolfquest:textures/gui/potion.svg"), url("wolfquest:textures/gui/grid.svg"), #1b140e;
    background-size: contain;
    background-position: center;
    background-repeat: no-repeat;
}
```

Until now, you've only used `background` with a colour. It takes pictures too, and you name a picture's file with
`url("…")`. This one has three layers, and the first is in front: your drawing, then the squared paper, then a dark
brown. The last three lines say how to fit the pictures: as big as the window allows, in the middle, and only once.

**The squared paper.** Your friend had theirs, and this is yours. Put it in
`src/main/resources/assets/wolfquest/textures/gui/grid.svg`:

<details>
<summary><code>grid.svg</code>, to copy</summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <defs>
    <pattern id="squares" width="10" height="10" patternUnits="userSpaceOnUse">
      <path d="M10 0 H0 V10" fill="none" stroke="#4a3b2a" stroke-width="0.5"/>
    </pattern>
  </defs>
  <rect width="120" height="120" fill="url(#squares)"/>
  <g font-size="4.5" fill="#b8a88f">
    <text x="0.8" y="4.5">0</text>
    <text x="20.8" y="4.5">20</text>
    <text x="40.8" y="4.5">40</text>
    <text x="60.8" y="4.5">60</text>
    <text x="80.8" y="4.5">80</text>
    <text x="100.8" y="4.5">100</text>
    <text x="0.8" y="24.5">20</text>
    <text x="0.8" y="44.5">40</text>
    <text x="0.8" y="64.5">60</text>
    <text x="0.8" y="84.5">80</text>
    <text x="0.8" y="104.5">100</text>
  </g>
</svg>
```

</details>

That's an SVG as well. It draws the lines and the numbers you count with. There are tags in it that you haven't met, so
copy it without reading it. After [Lesson 7](07-colours-and-gradients.md), you'll be able to read nearly all of it.

**Your own drawing.** This is the one you'll write in. Put it in
`src/main/resources/assets/wolfquest/textures/gui/potion.svg`. From now on, we'll only call it `potion.svg`:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
</svg>
```

You know these two lines from the last page. The first one opens the drawing, and says that its paper is 120 squares wide
and 120 squares high. The second one closes it. There's nothing between them yet, so this is an empty sheet of paper.

You added a Java class, so start the game again. Then press **left Alt**, open the launcher, and choose **Drawing
board**.

**You should see:** a window with empty squared paper in it. The numbers along the top say how far *across* you are, and
the numbers down the left side say how far *down*.

<p><img src="../../../../images/css/svg/introduction/02-your-first-circle/empty-board.webp" alt="A window called Drawing board, with a dark grid in it. The numbers 0, 20, 40, 60, 80 and 100 are along the top and down the left side" width="560"></p>

Remember that each square you can see is 10 squares of your paper across and 10 down. The numbers have already done that
sum for you, so the line with **60** on it is at 60.

**If you don't:**

- **Drawing board isn't in the launcher:** check the line you added to `WolfQuestPlugin.java`, then restart the game.
- **The window is dark, with no grid:** look in the log for `could not be read`. It names the file that CrystalGUI
  couldn't find. Check its folder and its name, `textures/gui/grid.svg`.

That's all the setup there is. Leave the game running from now on, with the drawing board open where you can see it.

---

## 2. Draw the circle

Let's give your friend their first instruction. A shape has to go *inside* the `svg`, so it goes between the two lines
you have. Add the middle line to `potion.svg`:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <circle cx="60" cy="60" r="40" fill="purple"/>
</svg>
```

Before you save it, read that line from left to right, one piece at a time:

| Piece | What it says |
|---|---|
| `<circle` | draw a circle |
| `cx="60"` | its middle is 60 squares across |
| `cy="60"` | and 60 squares down |
| `r="40"` | from its middle to its edge is 40 squares |
| `fill="purple"` | colour it purple |
| `/>` | that's everything about this circle |

Now save the file.

**You should see:** a purple circle in the middle of the paper, without restarting the game.

<p><img src="../../../../images/css/svg/introduction/02-your-first-circle/first-circle.webp" alt="The Drawing board window with a big purple circle in the middle of the grid, from 20 to 100 across and down" width="560"></p>

Check it against the numbers. Its middle is on the line with **60** on it, both across and down. It reaches 40 squares to
the left of that, which is 20, and 40 squares to the right, which is 100.

**If you don't:** look in the game's log for `svg is not well formed`. If it's there, CrystalGUI couldn't read what you
wrote. The message names the line it was on when it noticed.

- **`Open quote is expected`:** the quote after an `=` is missing.
- **`must be followed by either attribute specifications`, or `must not contain the '<' character`:** a second quote is
  missing, so CrystalGUI can't tell where that answer ends.
- **`must be terminated by the matching end-tag`:** the circle ends with `>`. It needs a slash, `/>`.
- **The circle is there, but it's black:** the colour's name is spelled wrong. SVG uses black when it doesn't know a colour,
  and the log doesn't say anything about it.
- **There's no circle, and no message like those:** check that you saved `potion.svg`, and that the circle's line is above `</svg>`.

That's your first drawing. You typed one line of text, and there's a picture in the game.

---

## 3. Find out what each number does

Before we make a bottle out of it, let's play with this circle. You can't break anything here, because you can always
type the old number back. **Change one number at a time, and save after each one.** Try to guess what will happen
first:

| Change | To | Guess | What happens |
|---|---|---|---|
| `cx="60"` | `cx="20"` | does it go left or right? | it goes left. It's only 20 across now |
| `cy="60"` | `cy="100"` | up or down? | it goes *down*, because you count from the top |
| `r="40"` | `r="10"` | what stays the same? | it shrinks, but its middle stays where it was |
| `fill="purple"` | `fill="tomato"` | | it turns red. Any colour name you know from CSS works |

Put each one back before you try the next, so that you can see what that number did by itself.

**You should see:** these four, one after another:

<p><img src="../../../../images/css/svg/introduction/02-your-first-circle/play.webp" alt="Four drawings of the circle. With cx at 20, it's at the left edge and part of it is cut off. With cy at 100, it's at the bottom and cut off there. With r at 10, it's tiny, in the middle. With fill set to tomato, it's red" width="880"></p>

In the first two, part of the circle is missing. It's off the edge of the paper, and anything off the paper isn't drawn.

**If you don't:** if nothing changed, you may have changed the answer to a different question. Check the name in front of
the number: `cx` is *across*, `cy` is *down*, and `r` is its size.

You've now used every number a circle has. That's all there is to know about them.

---

## 4. Make room for the neck

Our bottle needs a neck and a cork, and there's no space for them above this circle. So it has to move down, and it has to
be a bit smaller to fit.

**Which two numbers will you change?** You tried them both a moment ago. When you've decided, make your circle's line look
like this one, and save:

```xml
  <circle cx="60" cy="76" r="36" fill="purple"/>
```

- **`cy` went from 60 to 76,** so the middle is 16 squares lower.
- **`r` went from 40 to 36,** so the circle reaches 4 squares less in every direction.
- **`cx` is still 60,** so it's still in the middle from left to right.

**You should see:** the circle drops towards the bottom of the paper, and gets a little smaller. Its top is at 40 now,
because its middle is at 76 and it reaches 36 up from there.

| `cy="60" r="40"` | `cy="76" r="36"` |
|:---:|:---:|
| <img src="../../../../images/css/svg/introduction/02-your-first-circle/first-circle.webp" alt="The Drawing board window with a big purple circle in the middle of the grid, from 20 to 100 across and down" width="430"> | <img src="../../../../images/css/svg/introduction/02-your-first-circle/moved-down.webp" alt="The same window. The circle is a little smaller and lower, from 40 to 112 down, with empty paper above it" width="430"> |

**If you don't:** if the circle moved sideways, you changed `cx`. If it moved up, `cy` got smaller instead of bigger.

---

## Your whole drawing

This is everything that's in `potion.svg` now. If yours looks different in the game, compare the two, one line at a time:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <circle cx="60" cy="76" r="36" fill="purple"/>
</svg>
```

---

## Try it yourself

Brewing is best done at night. **Draw a small moon in the top-right corner of the paper.** Its middle is 100 across and 20
down, it's 12 from its middle to its edge, and its colour is `khaki`, a pale yellow.

You can do this one like the phone call. Say each part out loud, then write it down.

<details>
<summary>Hint</summary>

It's another circle, so its line has the same pieces as the first one: `cx`, `cy`, `r` and `fill`. It has to be inside
the `svg` too, so put it below the purple circle and above `</svg>`.

</details>

<details>
<summary>Answer</summary>

```xml
  <circle cx="100" cy="20" r="12" fill="khaki"/>
```

**You should see:** a pale yellow moon in the corner, and your purple circle where it was.

**If you don't:** if everything disappeared, check that the moon's line is above `</svg>`. That tag closes the drawing,
so nothing can come after it.

<p><img src="../../../../images/css/svg/introduction/02-your-first-circle/answer-moon.webp" alt="The purple circle at the bottom of the grid, and a small pale yellow circle in the top-right corner" width="430"></p>

Before the next lesson, delete the moon, so your drawing matches the pictures again. Something else goes in that corner.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[02-your-first-circle](../../../../examples/css/svg/introduction/02-your-first-circle/).
If your circle looks different, compare your files with these. The mod's [README](../../../../examples/css/svg/introduction/02-your-first-circle/README.md) says how to run it, and what hasn't been tested.

| File | What it does | Since *Introduction to CSS* |
|---|---|---|
| [potion.svg](../../../../examples/css/svg/introduction/02-your-first-circle/src/main/resources/assets/wolfquest/textures/gui/potion.svg) | is your drawing | **new** |
| [grid.svg](../../../../examples/css/svg/introduction/02-your-first-circle/src/main/resources/assets/wolfquest/textures/gui/grid.svg) | is the numbered grid behind it | **new** |
| [drawing.css](../../../../examples/css/svg/introduction/02-your-first-circle/src/main/resources/assets/wolfquest/ui/styles/drawing.css) | is the drawing board's stylesheet | **new** |
| [DrawingBoard.java](../../../../examples/css/svg/introduction/02-your-first-circle/src/main/java/com/example/wolfquest/DrawingBoard.java) | sets up the drawing board | **new** |
| [WolfQuestPlugin.java](../../../../examples/css/svg/introduction/02-your-first-circle/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds both apps to the launcher | **changed** |
| [quest.css](../../../../examples/css/svg/introduction/02-your-first-circle/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is the quest panel's stylesheet | the same |
| [QuestPage.java](../../../../examples/css/svg/introduction/02-your-first-circle/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [WolfQuest.java](../../../../examples/css/svg/introduction/02-your-first-circle/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the quest's app | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../../examples/css/svg/introduction/02-your-first-circle/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../../examples/css/svg/introduction/02-your-first-circle/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../../examples/css/svg/introduction/02-your-first-circle/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in *Introduction to CSS*:
[build.gradle.kts](../../../../examples/css/svg/introduction/02-your-first-circle/build.gradle.kts),
[settings.gradle.kts](../../../../examples/css/svg/introduction/02-your-first-circle/settings.gradle.kts),
[gradle.properties](../../../../examples/css/svg/introduction/02-your-first-circle/gradle.properties),
[gradlew](../../../../examples/css/svg/introduction/02-your-first-circle/gradlew),
[gradlew.bat](../../../../examples/css/svg/introduction/02-your-first-circle/gradlew.bat),
[gradle-wrapper.jar](../../../../examples/css/svg/introduction/02-your-first-circle/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../../examples/css/svg/introduction/02-your-first-circle/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../../examples/css/svg/introduction/02-your-first-circle/.gitignore).

The *Try it yourself* answer is in its own
[potion.svg](../../../../examples/css/svg/introduction/try-it-yourself/02-your-first-circle/src/main/resources/assets/wolfquest/textures/gui/potion.svg),
outside the mod.

---

## You can now

- **see your drawing in the game**, and change it while the game is running
- **write a circle**, and put it exactly where you want it
- **say what `cx`, `cy`, `r` and `fill` do** without looking them up

---

## Next

One circle is a ball, not a bottle. In
[Lesson 3: Simple shapes: draw with circles, rectangles and lines](03-simple-shapes.md), you'll give it bubbles, a neck
and a cork, and it'll start to look like something you could drink from.
