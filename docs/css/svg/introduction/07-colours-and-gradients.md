---
title: "Colours and gradients: make the drawing glow"
description: Use your own colours, see-through glass and gradients, one new part at a time, to make a flat drawing look like a real potion.
sidebar_position: 7
kind: lesson
---

# Colours and gradients: make the drawing glow

Your potion has the right shapes, and still looks like it was cut out of coloured paper. Every shape is one flat colour,
and nothing in the real world is: liquid gets darker as it gets deeper, and something magical lights up the air round it.

You won't move a single shape in this lesson. You'll only change how they're coloured in:

<!-- remake: python tools/studio/studio.py take css/svg/introduction/07-colours-and-gradients -->

| Before | After |
|:---:|:---:|
| <img src="../../../../images/css/svg/introduction/06-round-lines/liquid.webp" alt="The flat potion from the last lesson, in plain purple, pink and light blue" width="430"> | <img src="../../../../images/css/svg/introduction/07-colours-and-gradients/glow.webp" alt="The same potion with pink liquid that turns deep purple at the bottom, pale glass, a shaded cork and heart, and a purple glow all round the bottle" width="430"> |

**Get ready to:**

- choose any colour you like, and make glass that you can see through
- colour several shapes at once
- fade from one colour to another inside a shape
- make a glow that fades into nothing

This lesson has three parts, and your drawing works at the end of each one, so stop for a break whenever you like:
[better colours](#better-colours), [liquid that fades](#liquid-that-fades), and [the glow](#the-glow).

---

## What you need

- **Your potion from the last lesson**, on the drawing board. If you don't have it, copy
  [potion.svg](../../../../examples/css/svg/introduction/06-round-lines/src/main/resources/assets/wolfquest/textures/gui/potion.svg)
  from that lesson's mod.

---

## Better colours

### 1. Mix your own purple

We've used colours with names so far, such as `purple` and `peru`, because they're easy to read. But there are only 148 of
those, and the right purple for a potion may not be one. **`fill` and `stroke` take any colour that CSS does**, so you can
also write one that starts with `#`, as you did for the quest panel.

Start with the liquid. Find the line below its comment, and change only its `fill`:

```xml
  <path d="M30 68 Q45 60 60 68 T90 68 A31 31 0 1 1 30 68" fill="#a83fd0"/>
```

**You should see:** the liquid turns from a dark purple into a brighter, pinker one.

<p><img src="../../../../images/css/svg/introduction/07-colours-and-gradients/own-colour.webp" alt="The glass bottle with bright pinkish purple liquid" width="430"></p>

**If you don't:** if the liquid turned black, there's a mistake in the colour, and SVG uses black when it can't read one.
Check that it starts with `#`, and that six numbers and letters come after it.

---

### 2. Change the rest

Now do the same for the other shapes. **Your comments tell you where each one is.** Change only the colour, and leave
everything else in the line alone. You can save after each one, and watch them change:

| Find | Change | To |
|---|---|---|
| the cork | `fill="peru"` | `fill="#b57a45"` |
| the glass | `stroke="lightblue"` | `stroke="#cfe8ff"` |
| the lip | `fill="white"` | `fill="#e8f4ff"` |
| the heart | `fill="hotpink"` | `fill="#ffd1e6"` |
| the sparkle | `fill="gold"` | `fill="#ffd257"` |

<details>
<summary>Check your five lines</summary>

```xml
  <!-- the cork -->
  <rect x="51" y="5" width="18" height="14" rx="3" fill="#b57a45"/>

  <!-- the glass -->
  <path d="M48 24 V42 A36 36 0 1 0 72 42 V24" fill="none" stroke="#cfe8ff" stroke-width="5"/>

  <!-- the lip -->
  <rect x="42" y="16" width="36" height="9" rx="4" fill="#e8f4ff"/>

  <!-- the heart -->
  <path d="M60 98 C46 90 44 78 52 77 C56 76 60 79 60 83 C60 79 64 76 68 77 C76 78 74 90 60 98 Z" fill="#ffd1e6"/>

  <!-- the sparkle -->
  <path d="M98 20 L101 29 L110 32 L101 35 L98 44 L95 35 L86 32 L95 29 Z" fill="#ffd257"/>
```

</details>

**You should see:** softer colours that belong together.

<p><img src="../../../../images/css/svg/introduction/07-colours-and-gradients/colours.webp" alt="The potion with a softer brown cork, pale blue glass, a pale pink heart and a soft gold sparkle" width="430"></p>

**If you don't:**

- **The whole drawing has disappeared:** a colour has lost one of its quotes. The log says which line it was reading.
- **One of the shapes is black:** there's a mistake in its colour. Check the `#`, and count what comes after it.

---

### 3. Put a mist inside the glass

At the moment, there's nothing at all inside the empty part of the bottle. Real glass isn't invisible. It has a faint
colour, and you see things through it.

Try the obvious way first. In the glass's line, change `fill="none"` to `fill="#cfe8ff"`, and save. The bottle fills up with
solid pale blue, as if somebody had poured paint in behind the potion. That's too much.

What we want is a colour that you can only just see. So add one more attribute after it, `fill-opacity`:

```xml
  <path d="M48 24 V42 A36 36 0 1 0 72 42 V24" fill="#cfe8ff" fill-opacity="0.15" stroke="#cfe8ff" stroke-width="5"/>
```

**Opacity** is how solid something is. It goes from `0`, which you can't see at all, to `1`, which is completely solid. So
`0.15` is only a hint of blue. `fill-opacity` is about the fill, so the line round the glass stays solid.

**You should see:** a faint mist in the neck, and between the liquid and the glass.

<p><img src="../../../../images/css/svg/introduction/07-colours-and-gradients/mist.webp" alt="The potion, with a faint pale blue mist in the empty part of the bottle" width="430"></p>

**If you don't:** if the glass is still solid blue, check the spelling of `fill-opacity`, and that the number starts with
`0.`

---

### 4. Colour the bubbles together

The three bubbles are still `violet`. You could change that word three times, and three times again whenever you change
your mind. Or you can put the bubbles in a **group**, and colour the group.

A group is a tag that holds other shapes. Its tag is `g`, and it's a chest, like `svg`: it has a start tag, `<g>`, and an
end tag, `</g>`, and the bubbles go in between. Give the group the colour, and take the `fill` off each bubble:

```xml
  <!-- the bubbles -->
  <g fill="#f3c9ff">
    <circle cx="42" cy="88" r="4"/>
    <circle cx="79" cy="92" r="3"/>
    <circle cx="72" cy="74" r="3.5"/>
  </g>
```

The group doesn't draw anything itself. But **a shape that has no `fill` of its own uses the one from the group it's in**.
Think of a team that's been told to wear pink. Anybody who isn't told something else wears pink.

The bubbles have moved two more spaces to the right, because they're inside something new. As always, that's only to make it
easy to read.

**You should see:** paler bubbles, all in the same colour, exactly where they were.

<p><img src="../../../../images/css/svg/introduction/07-colours-and-gradients/bubbles.webp" alt="The potion with three pale pink bubbles" width="430"></p>

**If you don't:**

- **The bubbles are still violet:** they still have a `fill` of their own, and that one wins.
- **The bubbles are black:** neither the bubbles nor the group has a `fill`. SVG colours a shape black if nobody says
  anything else.
- **The whole drawing has disappeared:** the group isn't closed. It needs `</g>` after the last bubble.

---

## Liquid that fades

### 5. Mix a pot of paint

Shine a light through a glass of juice, and you'll see more than one colour in it. For that, we need a **gradient**: a
colour that slowly turns into another one.

An SVG keeps its gradients in a place of their own, apart from the shapes. So you do what a painter does: **you mix the
paint in a pot, write a name on the pot, and then dip your brush in it.** We'll do that in two halves.

**First, the pot.** Put this at the top of your drawing, straight after the line that starts with `<svg`:

```xml
  <!-- the paint pots -->
  <defs>
    <linearGradient id="liquid">
      <stop offset="0" stop-color="#ff7ac6"/>
      <stop offset="1" stop-color="#5b1fa8"/>
    </linearGradient>
  </defs>
```

That's three tags you haven't seen, one inside another. Go through them from the outside in:

| Tag | What it is |
|---|---|
| `<defs>` | the table where the pots stand. **Nothing in here is drawn.** It's only there to be used later. It's short for *definitions* |
| `<linearGradient id="liquid">` | one pot of paint. `id="liquid"` is the name written on it. We made that name up, and you can choose any word you like |
| `<stop …/>` | one colour in the pot. This pot has two |

And each stop has two attributes:

| Attribute | What it says |
|---|---|
| `offset` | when you see this colour: `0` is at the start of the fade, and `1` is at the end |
| `stop-color` | which colour it is |

So this pot says: *"Start with pink. Slowly turn into deep purple."* The colours in between are made for you.

Look at the capital `G` in `linearGradient`. It has to be there, and it has to be in the end tag too.

**Then dip your brush in it.** Change the liquid's `fill` from a colour to the name of the pot:

```xml
  <path d="M30 68 Q45 60 60 68 T90 68 A31 31 0 1 1 30 68" fill="url(#liquid)"/>
```

`url(#liquid)` means *"use the one that's called liquid"*. You know that `#` from CSS, where `#accept` chooses the element
with the id `accept`. It does the same here.

**You should see:** liquid that fades from pink on the left to deep purple on the right.

<p><img src="../../../../images/css/svg/introduction/07-colours-and-gradients/sideways.webp" alt="The potion's liquid fades from pink on its left side to deep purple on its right side" width="430"></p>

**If you don't:** if the liquid has disappeared, it's looking for a pot that isn't there. Compare the name in `id="liquid"`
with the one in `url(#liquid)`, letter by letter.

---

### 6. Turn the fade round

It's a nice fade, but it goes the wrong way. Liquid is bright at the *top* and dark at the *bottom*. A gradient goes from
left to right if you don't say anything else, so let's say something else.

You know how to describe a direction, because you did it for the shine: a line from one place to another, with `x1`, `y1`,
`x2` and `y2`. **The colours fade along that line.** Add the four attributes to the pot:

```xml
    <linearGradient id="liquid" x1="0" y1="0" x2="0" y2="1">
```

**These numbers aren't squares on the paper, though.** They're about the shape you're colouring in. Across, `0` is its left
side and `1` is its right side. Down, `0` is its top and `1` is its bottom. It doesn't matter how big the shape is.

So ours starts at `0 0`, which is the top, and goes to `0 1`, which is the bottom. The first picture is what you had, and
the second is what you have now:

<p><img src="../../../../images/css/svg/introduction/07-colours-and-gradients/directions.webp" alt="The liquid's shape three times, with a white arrow on each. The fade goes from left to right, from top to bottom, and from the top-left corner to the bottom-right corner" width="880"></p>

**You should see:** liquid that's bright pink at the surface, and deep purple at the bottom.

<p><img src="../../../../images/css/svg/introduction/07-colours-and-gradients/liquid.webp" alt="The potion's liquid fades from pink at the top to deep purple at the bottom" width="430"></p>

**If you don't:** if it still fades sideways, check that `x2` is `0` and `y2` is `1`. If they're the other way round, that's
left to right again.

---

### 7. Shade the cork and the heart

Now you can mix as many pots as you like. The cork and the heart need one each. Put these on the table with the first one,
below its `</linearGradient>` and above `</defs>`:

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

They're the same three tags as before, with other names and other colours. **Before you go on, look at the cork's pot.
Which way will it fade?** Then write the two `fill`s yourself: the cork uses the pot called `cork`, and the heart uses the
one called `heart`.

<details>
<summary>Check your two lines</summary>

```xml
  <rect x="51" y="5" width="18" height="14" rx="3" fill="url(#cork)"/>
```

```xml
  <path d="M60 98 C46 90 44 78 52 77 C56 76 60 79 60 83 C60 79 64 76 68 77 C76 78 74 90 60 98 Z" fill="url(#heart)"/>
```

</details>

**You should see:** a cork that's light on the left and dark on the right, and a heart that's nearly white at the top.

<p><img src="../../../../images/css/svg/introduction/07-colours-and-gradients/shaded.webp" alt="The cork is light on the left and dark on the right, and the heart fades from nearly white to pink" width="430"></p>

The cork's pot has no `x1` to `y2`, so it fades from left to right. That's what we want this time, because it looks as if
the light comes from one side, and that makes a cork look round.

**If you don't:** if the cork or the heart is missing, check the name in its `url(#…)`.

---

## The glow

### 8. Put a light behind the bottle

Everything looks solid now, but nothing looks magic. Let's light the air *round* the bottle.

Start with something simple: a big purple circle behind everything. It has to be drawn first, so put it straight after
`</defs>`, above the cork:

```xml
  <!-- the glow -->
  <circle cx="60" cy="72" r="48" fill="#c45cff"/>
```

**You should see:** a big, flat, purple disc behind the bottle.

<p><img src="../../../../images/css/svg/introduction/07-colours-and-gradients/disc.webp" alt="The potion in front of a big, flat, bright purple circle" width="430"></p>

**If you don't:** if it covers the bottle, its line is too far down in the file.

That's no glow. It looks like a plate. A real light is strong in the middle, and gets weaker as you move away from it.

---

### 9. Fade it from the middle out

So we need another gradient. But *from left to right* is no good here, and neither is *from top to bottom*. It has to start
in the middle and spread out in every direction, like a ripple in a pond. That's a **radial** gradient.

Mix one more pot, below the heart's:

```xml
    <radialGradient id="glow">
      <stop offset="0" stop-color="#c45cff"/>
      <stop offset="1" stop-color="#3a1660"/>
    </radialGradient>
```

It works like the others, with one difference: in a radial gradient, `offset="0"` is the **middle** of the shape, and
`offset="1"` is its **edge**. So this one says: *"Bright purple in the middle, dark purple at the edge."* Now use it for the
circle:

```xml
  <circle cx="60" cy="72" r="48" fill="url(#glow)"/>
```

**You should see:** a disc that's bright behind the bottle and darker towards its edge.

<p><img src="../../../../images/css/svg/introduction/07-colours-and-gradients/dark-edge.webp" alt="The potion in front of a purple circle that gets darker towards its edge. The edge is still easy to see" width="430"></p>

**If you don't:** if the disc has disappeared, compare `id="glow"` with `url(#glow)`.

That's closer. But you can still see where it stops, all the way round. Light doesn't have an edge.

---

### 10. Fade it into nothing

We picked a dark colour for the edge, but the paper isn't that colour. It doesn't help to look for a better one either,
because later this potion will be on your quest panel, and that has a colour of its own.

The answer isn't another colour. **It's the same purple, but so see-through that you can't see it.** You did something like
that with the glass. For a stop, the attribute is called `stop-opacity`. Change the second stop:

```xml
      <stop offset="1" stop-color="#c45cff" stop-opacity="0"/>
```

Now both stops are the same colour. The first one is solid, and the second one is completely clear. So the colour never
changes. It only fades away:

<p><img src="../../../../images/css/svg/introduction/07-colours-and-gradients/glow-edge.webp" alt="Two purple circles on the grid. The first is solid to its edge. The second fades from purple in the middle to nothing, so it has no edge" width="880"></p>

**You should see:** a purple light all round the bottle, which shines through the empty glass, and no edge anywhere.

| Without the glow | With it |
|:---:|:---:|
| <img src="../../../../images/css/svg/introduction/07-colours-and-gradients/shaded.webp" alt="The shaded potion on the dark grid, without a glow" width="430"> | <img src="../../../../images/css/svg/introduction/07-colours-and-gradients/glow.webp" alt="The same potion, with a purple glow all round it that also shines through the glass" width="430"> |

**If you don't:** if there's a solid purple disc, `stop-opacity` is on the first stop, or its number isn't `0`.

Think back to the first line you ever wrote, `<circle cx="60" cy="60" r="40" fill="purple"/>`. The glow is the same kind of
line. You've gone from a purple dot to this, and it's still a text file that you can read.

---

## Your whole drawing

This is everything that's in `potion.svg` now. If yours looks different in the game, compare the two, one line at a time:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <!-- the paint pots -->
  <defs>
    <linearGradient id="liquid" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ff7ac6"/>
      <stop offset="1" stop-color="#5b1fa8"/>
    </linearGradient>
    <linearGradient id="cork">
      <stop offset="0" stop-color="#e0a868"/>
      <stop offset="1" stop-color="#7a4a22"/>
    </linearGradient>
    <linearGradient id="heart" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#fff0f6"/>
      <stop offset="1" stop-color="#ff9ccf"/>
    </linearGradient>
    <radialGradient id="glow">
      <stop offset="0" stop-color="#c45cff"/>
      <stop offset="1" stop-color="#c45cff" stop-opacity="0"/>
    </radialGradient>
  </defs>

  <!-- the glow -->
  <circle cx="60" cy="72" r="48" fill="url(#glow)"/>

  <!-- the cork -->
  <rect x="51" y="5" width="18" height="14" rx="3" fill="url(#cork)"/>

  <!-- the glass -->
  <path d="M48 24 V42 A36 36 0 1 0 72 42 V24" fill="#cfe8ff" fill-opacity="0.15" stroke="#cfe8ff" stroke-width="5"/>

  <!-- the lip -->
  <rect x="42" y="16" width="36" height="9" rx="4" fill="#e8f4ff"/>

  <!-- the liquid -->
  <path d="M30 68 Q45 60 60 68 T90 68 A31 31 0 1 1 30 68" fill="url(#liquid)"/>

  <!-- the bubbles -->
  <g fill="#f3c9ff">
    <circle cx="42" cy="88" r="4"/>
    <circle cx="79" cy="92" r="3"/>
    <circle cx="72" cy="74" r="3.5"/>
  </g>

  <!-- the heart -->
  <path d="M60 98 C46 90 44 78 52 77 C56 76 60 79 60 83 C60 79 64 76 68 77 C76 78 74 90 60 98 Z" fill="url(#heart)"/>

  <!-- the shine -->
  <line x1="36" y1="66" x2="33" y2="78" stroke="white" stroke-width="5" stroke-linecap="round"/>

  <!-- the sparkle -->
  <path d="M98 20 L101 29 L110 32 L101 35 L98 44 L95 35 L86 32 L95 29 Z" fill="#ffd257"/>
</svg>
```

---

## Try it yourself

The sparkle is the only flat shape left. **Make it look hot in the middle.** Give it a pot of its own, called `star`, that's
`#ffffff` in the middle and `#ffb02e` at the tips.

<details>
<summary>Hint</summary>

*In the middle* and *at the tips* tell you which of the two kinds of gradient you need. The tips are a colour that you can
see, so you don't need `stop-opacity`.

</details>

<details>
<summary>Answer</summary>

Add this inside `<defs>`, below the glow's pot:

```xml
    <radialGradient id="star">
      <stop offset="0" stop-color="#ffffff"/>
      <stop offset="1" stop-color="#ffb02e"/>
    </radialGradient>
```

And use it for the sparkle's `fill`:

```xml
  <path d="M98 20 L101 29 L110 32 L101 35 L98 44 L95 35 L86 32 L95 29 Z" fill="url(#star)"/>
```

**You should see:** a star with a white middle and orange tips.

**If you don't:** if the star is missing, check that `id="star"` and `url(#star)` match.

<p><img src="../../../../images/css/svg/introduction/07-colours-and-gradients/answer-star.webp" alt="The potion with a sparkle that's white in the middle and orange at its four tips" width="430"></p>

You can keep this one if you like it. The next lessons work with either star, but their pictures have the plain gold one.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[07-colours-and-gradients](../../../../examples/css/svg/introduction/07-colours-and-gradients/).
If your drawing looks different, compare your `potion.svg` with this one, line by line. The mod's [README](../../../../examples/css/svg/introduction/07-colours-and-gradients/README.md) says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [potion.svg](../../../../examples/css/svg/introduction/07-colours-and-gradients/src/main/resources/assets/wolfquest/textures/gui/potion.svg) | is your drawing | **changed** |
| [quest.css](../../../../examples/css/svg/introduction/07-colours-and-gradients/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is the quest panel's stylesheet | the same |
| [QuestPage.java](../../../../examples/css/svg/introduction/07-colours-and-gradients/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [grid.svg](../../../../examples/css/svg/introduction/07-colours-and-gradients/src/main/resources/assets/wolfquest/textures/gui/grid.svg) | is the numbered grid behind it | the same |
| [drawing.css](../../../../examples/css/svg/introduction/07-colours-and-gradients/src/main/resources/assets/wolfquest/ui/styles/drawing.css) | is the drawing board's stylesheet | the same |
| [DrawingBoard.java](../../../../examples/css/svg/introduction/07-colours-and-gradients/src/main/java/com/example/wolfquest/DrawingBoard.java) | sets up the drawing board | the same |
| [WolfQuestPlugin.java](../../../../examples/css/svg/introduction/07-colours-and-gradients/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds both apps to the launcher | the same |
| [WolfQuest.java](../../../../examples/css/svg/introduction/07-colours-and-gradients/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the quest's app | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../../examples/css/svg/introduction/07-colours-and-gradients/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../../examples/css/svg/introduction/07-colours-and-gradients/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../../examples/css/svg/introduction/07-colours-and-gradients/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../../examples/css/svg/introduction/07-colours-and-gradients/build.gradle.kts),
[settings.gradle.kts](../../../../examples/css/svg/introduction/07-colours-and-gradients/settings.gradle.kts),
[gradle.properties](../../../../examples/css/svg/introduction/07-colours-and-gradients/gradle.properties),
[gradlew](../../../../examples/css/svg/introduction/07-colours-and-gradients/gradlew),
[gradlew.bat](../../../../examples/css/svg/introduction/07-colours-and-gradients/gradlew.bat),
[gradle-wrapper.jar](../../../../examples/css/svg/introduction/07-colours-and-gradients/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../../examples/css/svg/introduction/07-colours-and-gradients/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../../examples/css/svg/introduction/07-colours-and-gradients/.gitignore).

The *Try it yourself* answer is in its own
[potion.svg](../../../../examples/css/svg/introduction/try-it-yourself/07-colours-and-gradients/src/main/resources/assets/wolfquest/textures/gui/potion.svg),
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
[Lesson 8: Put the drawing on your page and style it with CSS](08-put-it-on-your-page.md), it becomes the quest's reward,
and lights up when a player points at it.
