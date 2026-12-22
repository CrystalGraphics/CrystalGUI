---
title: "Colours and gradients: make the drawing glow"
description: Use your own colours, see-through glass and gradients to make a flat drawing look like a real potion.
sidebar_position: 4
kind: lesson
---

# Colours and gradients: make the drawing glow

Your potion has the right shapes, and still looks like it was cut out of coloured paper. Every shape is one flat colour,
and nothing in the real world is: liquid gets darker as it gets deeper, and something magical lights up the air round it.

You won't move a single shape in this lesson. You'll only change how they're filled:

<!-- remake: python tools/studio/studio.py take css/svg/introduction/04-colours-and-gradients -->

| Before | After |
|:---:|:---:|
| <img src="../../../../images/css/svg/introduction/03-paths/heart.webp" alt="The flat potion from the last lesson, in plain purple, pink and light blue" width="430"> | <img src="../../../../images/css/svg/introduction/04-colours-and-gradients/glow.webp" alt="The same potion with pink liquid that turns deep purple at the bottom, pale glass, a shaded cork and heart, and a purple glow all round the bottle" width="430"> |

**Get ready to:**

- choose any colour you like, and make glass that you can see through
- colour several shapes at once
- fade from one colour to another inside a shape
- make a glow that fades into nothing

---

## What you need

- **Your potion from the last lesson**, on the drawing board. If you don't have it, copy
  [potion.svg](../../../../examples/css/svg/introduction/03-paths/src/main/resources/assets/wolfquest/textures/gui/potion.svg)
  from that lesson's mod.

---

## 1. Choose your own colours

We've used colours with names so far, such as `purple` and `peru`, because they're easy to read. But there are only 148
of those, and the right pink for a potion may not be one. **`fill` and `stroke` take any colour CSS does**, so you can mix
your own, as you did for the quest panel.

Replace these six lines. Only their colours are different, except for the glass, which gets one more attribute:

```xml
  <rect x="51" y="5" width="18" height="14" rx="3" fill="#b57a45"/>
```

```xml
  <rect x="42" y="16" width="36" height="9" rx="4" fill="#e8f4ff"/>
```

```xml
  <path d="M30 68 Q45 60 60 68 T90 68 A31 31 0 1 1 30 68 Z" fill="#a83fd0"/>
```

```xml
  <path d="M60 98 C46 90 44 78 52 77 C56 76 60 79 60 83 C60 79 64 76 68 77 C76 78 74 90 60 98 Z" fill="#ffd1e6"/>
```

```xml
  <path d="M48 24 V42 A36 36 0 1 0 72 42 V24" fill="#cfe8ff" fill-opacity="0.15" stroke="#cfe8ff" stroke-width="5"/>
```

```xml
  <path d="M98 20 L101 29 L110 32 L101 35 L98 44 L95 35 L86 32 L95 29 Z" fill="#ffd257"/>
```

The glass had `fill="none"`, so there was nothing between its lines. Now it's filled with pale blue, and
**`fill-opacity="0.15"`** makes that fill see-through. It goes from `0`, which you can't see at all, to `1`, which is
solid. So 0.15 leaves a thin mist of blue, and the potion behind it still shows. The glass's line stays solid, because
`fill-opacity` only changes the fill.

**You should see:** softer colours that belong together, and a faint light inside the empty part of the bottle.

<p><img src="../../../../images/css/svg/introduction/04-colours-and-gradients/colours.webp" alt="The potion in softer colours: lilac liquid, a pale pink heart, pale blue glass, and a faint mist inside the bottle's neck" width="430"></p>

**If you don't:** if the whole bottle is solid pale blue and hides the potion, `fill-opacity` is missing from the glass's
line.

---

## 2. Colour the bubbles together

The three bubbles are still `violet`. You could change that word three times, and again whenever you change your mind.
Or you can put the bubbles in a **group**, and colour the group. Replace the bubbles' three lines with these:

```xml
  <g fill="#f3c9ff">
    <circle cx="42" cy="88" r="4"/>
    <circle cx="79" cy="92" r="3"/>
    <circle cx="72" cy="74" r="3.5"/>
  </g>
```

`<g>` is for *group*. It draws nothing itself. The circles have no `fill` of their own any more, so they use the
group's. Think of a team that's been told which shirt to wear: anyone who isn't told anything else wears that one.

**You should see:** paler bubbles, all in the same colour, exactly where they were.

<p><img src="../../../../images/css/svg/introduction/04-colours-and-gradients/bubbles.webp" alt="The potion with three pale pink bubbles" width="430"></p>

**If you don't:**

- **The bubbles are black:** the group has no `fill`. A shape that nobody has given a colour to is black.
- **The bubbles are still violet:** they still have a `fill` of their own, and that one wins.

The group will be useful again in [Lesson 6](06-animate-it.md), where you'll move all three bubbles with one CSS rule.

---

## 3. Fade the liquid from pink to purple

Shine a light through a glass of juice, and it's bright at the top and dark at the bottom. One colour can't do that, so
we need a **gradient**: a fill that changes smoothly from one colour to another.

You may know `linear-gradient()` from CSS. In an SVG, you mix the gradient first and give it a name, then use it by that
name. It's like mixing paint in a pot, and writing a label on the pot. Put this at the top of the drawing, straight after
the line that starts with `<svg`:

```xml
  <defs>
    <linearGradient id="liquid" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ff7ac6"/>
      <stop offset="1" stop-color="#5b1fa8"/>
    </linearGradient>
  </defs>
```

Then dip your pen in it. Change the liquid's `fill`:

```xml
  <path d="M30 68 Q45 60 60 68 T90 68 A31 31 0 1 1 30 68 Z" fill="url(#liquid)"/>
```

From the outside in, this is what you wrote:

- **`<defs>`** is the shelf the pots stand on. It's short for *definitions*. Nothing on it is drawn. It's only there to be
  used.
- **`<linearGradient id="liquid">`** is one pot, and `liquid` is its label. We made the name up, and any name works.
- **Each `<stop>`** is one colour, and where it is. `offset="0"` is the start of the fade, and `offset="1"` is its end.
- **`url(#liquid)`** means *"use the one labelled liquid"*. It's the same `#` that chooses an id in CSS.

And `x1`, `y1`, `x2` and `y2`? You know them from the shine: they're a line from one point to another. The colours fade
along that line. **But these aren't squares on the paper. They're parts of the shape**: `0` is its left side or its top,
and `1` is its right side or its bottom. Ours goes from the top, `0 0`, straight down to the bottom, `0 1`:

<p><img src="../../../../images/css/svg/introduction/04-colours-and-gradients/directions.webp" alt="The liquid's shape three times, with a white arrow on each. The fade goes from left to right, from top to bottom, and from the top-left corner to the bottom-right corner" width="880"></p>

**You should see:** liquid that's bright pink at the surface, and deep purple at the bottom.

<p><img src="../../../../images/css/svg/introduction/04-colours-and-gradients/liquid.webp" alt="The potion's liquid fades from pink at the top to deep purple at the bottom" width="430"></p>

**If you don't:**

- **The liquid has disappeared:** the two names don't match. Check `id="liquid"` against `url(#liquid)`, letter by
  letter.
- **The fade goes sideways:** `x2` is `1`, or the four numbers are missing. Without them, a gradient goes from left to
  right.

---

## 4. Shade the cork and the heart

You have a shelf now, so let's put two more pots on it. Add them inside `<defs>`, below the first one:

```xml
    <linearGradient id="cork">
      <stop offset="0" stop-color="#e0a868"/>
      <stop offset="1" stop-color="#7a4a22"/>
    </linearGradient>
    <linearGradient id="heart" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#fff0f6"/>
      <stop offset="1" stop-color="#ff9ccf"/>
    </linearGradient>
```

And use them:

```xml
  <rect x="51" y="5" width="18" height="14" rx="3" fill="url(#cork)"/>
```

```xml
  <path d="M60 98 C46 90 44 78 52 77 C56 76 60 79 60 83 C60 79 64 76 68 77 C76 78 74 90 60 98 Z" fill="url(#heart)"/>
```

**Before you save, look at the cork's gradient. Which way will it fade?** It has no `x1` to `y2`, so it goes from left to
right. That's what we want this time: light on one side and dark on the other makes a cork look round.

**You should see:** a cork that's lit from the left, and a heart that's nearly white at the top.

<p><img src="../../../../images/css/svg/introduction/04-colours-and-gradients/shaded.webp" alt="The cork is light on the left and dark on the right, and the heart fades from nearly white to pink" width="430"></p>

**If you don't:** if the cork or the heart is missing, check the name in its `url(#…)`.

---

## 5. Make it glow

Everything looks solid now, and nothing looks magic. A glow is light in the air *round* the bottle: strong next to it,
and weaker further away, until there's none. So we need a fade that starts in the middle and goes out in every
direction. That's a **radial** gradient.

Add the last pot to the shelf, below the heart's:

```xml
    <radialGradient id="glow">
      <stop offset="0" stop-color="#c45cff"/>
      <stop offset="1" stop-color="#c45cff" stop-opacity="0"/>
    </radialGradient>
```

Then add a big circle, filled with it. It has to be behind everything, so put it first, straight after `</defs>`:

```xml
  <circle cx="60" cy="72" r="48" fill="url(#glow)"/>
```

In a radial gradient, `offset="0"` is the middle of the shape, and `offset="1"` is its edge. Look at the two colours:
they're the same purple. The only difference is **`stop-opacity="0"`**, which makes the last one completely see-through.
So the glow doesn't change colour. It fades away, and you never see where the circle ends:

<p><img src="../../../../images/css/svg/introduction/04-colours-and-gradients/glow-edge.webp" alt="Two purple circles on the grid. The first is solid to its edge. The second fades from purple in the middle to nothing, so it has no edge" width="880"></p>

**You should see:** a purple light behind the bottle, which shines through the empty glass above the liquid.

| Without the glow | With it |
|:---:|:---:|
| <img src="../../../../images/css/svg/introduction/04-colours-and-gradients/shaded.webp" alt="The shaded potion on the dark grid, without a glow" width="430"> | <img src="../../../../images/css/svg/introduction/04-colours-and-gradients/glow.webp" alt="The same potion, with a purple glow all round it that also shines through the glass" width="430"> |

**If you don't:**

- **A solid purple ball is behind the bottle:** `stop-opacity="0"` is missing from the second stop.
- **The glow covers the bottle:** its circle isn't the first shape after `</defs>`.

Go back to the first line you ever wrote, `<circle cx="60" cy="60" r="40" fill="purple"/>`. The glow is the same kind of
line. You've gone from a purple dot to this, and it's still a text file you can read.

---

## Try it yourself

The sparkle is the only flat shape left. **Make it look hot in the middle:** give it a gradient of its own, called
`star`, that's `#ffffff` in the middle and `#ffb02e` at the tips.

<details>
<summary>Answer</summary>

Add this to the shelf, inside `<defs>`:

```xml
    <radialGradient id="star">
      <stop offset="0" stop-color="#ffffff"/>
      <stop offset="1" stop-color="#ffb02e"/>
    </radialGradient>
```

And use it for the star's `fill`:

```xml
  <path d="M98 20 L101 29 L110 32 L101 35 L98 44 L95 35 L86 32 L95 29 Z" fill="url(#star)"/>
```

*From the middle out* means a radial gradient. This one has no `stop-opacity`, because the tips are a colour you can see.

**You should see:** a star with a white middle and orange tips.

**If you don't:** if the star is missing, check that `id="star"` and `url(#star)` match.

<p><img src="../../../../images/css/svg/introduction/04-colours-and-gradients/answer-star.webp" alt="The potion with a sparkle that's white in the middle and orange at its four tips" width="430"></p>

You can keep this one if you like it. The next lessons work with either star, but their pictures have the plain gold one.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[04-colours-and-gradients](../../../../examples/css/svg/introduction/04-colours-and-gradients/).
If your potion looks different, compare your `potion.svg` with this one, line by line. The mod's [README](../../../../examples/css/svg/introduction/04-colours-and-gradients/README.md) says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [potion.svg](../../../../examples/css/svg/introduction/04-colours-and-gradients/src/main/resources/assets/wolfquest/textures/gui/potion.svg) | is your drawing | **changed** |
| [grid.svg](../../../../examples/css/svg/introduction/04-colours-and-gradients/src/main/resources/assets/wolfquest/textures/gui/grid.svg) | is the numbered grid behind it | the same |
| [drawing.css](../../../../examples/css/svg/introduction/04-colours-and-gradients/src/main/resources/assets/wolfquest/ui/styles/drawing.css) | is the drawing board's stylesheet | the same |
| [quest.css](../../../../examples/css/svg/introduction/04-colours-and-gradients/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is the quest panel's stylesheet | the same |
| [DrawingBoard.java](../../../../examples/css/svg/introduction/04-colours-and-gradients/src/main/java/com/example/wolfquest/DrawingBoard.java) | sets up the drawing board | the same |
| [QuestPage.java](../../../../examples/css/svg/introduction/04-colours-and-gradients/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [WolfQuest.java](../../../../examples/css/svg/introduction/04-colours-and-gradients/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the quest's app | the same |
| [WolfQuestPlugin.java](../../../../examples/css/svg/introduction/04-colours-and-gradients/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds both apps to the launcher | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../../examples/css/svg/introduction/04-colours-and-gradients/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../../examples/css/svg/introduction/04-colours-and-gradients/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../../examples/css/svg/introduction/04-colours-and-gradients/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../../examples/css/svg/introduction/04-colours-and-gradients/build.gradle.kts),
[settings.gradle.kts](../../../../examples/css/svg/introduction/04-colours-and-gradients/settings.gradle.kts),
[gradle.properties](../../../../examples/css/svg/introduction/04-colours-and-gradients/gradle.properties),
[gradlew](../../../../examples/css/svg/introduction/04-colours-and-gradients/gradlew),
[gradlew.bat](../../../../examples/css/svg/introduction/04-colours-and-gradients/gradlew.bat),
[gradle-wrapper.jar](../../../../examples/css/svg/introduction/04-colours-and-gradients/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../../examples/css/svg/introduction/04-colours-and-gradients/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../../examples/css/svg/introduction/04-colours-and-gradients/.gitignore).

The *Try it yourself* answer is in its own
[potion.svg](../../../../examples/css/svg/introduction/try-it-yourself/04-colours-and-gradients/src/main/resources/assets/wolfquest/textures/gui/potion.svg),
outside the mod.

---

## You can now

- **use any CSS colour** in a drawing, and make a fill see-through
- **colour shapes together** by putting them in a group
- **mix a gradient**, name it, and fill a shape with it
- **make a glow** that fades into whatever is behind it

---

## Next

Your potion looks finished, but only you can see it, on a drawing board. In
[Lesson 5: Put the drawing on your page and style it with CSS](05-put-it-on-your-page.md), it becomes the quest's reward,
and lights up when a player points at it.
