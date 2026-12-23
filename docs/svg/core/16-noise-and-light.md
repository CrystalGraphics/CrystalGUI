---
title: "Noise and light: make a flat drawing look real"
description: Turn a plain rectangle into torn, crumpled paper with a filter, then change its numbers to get stone, wood and clouds.
sidebar_position: 17
kind: lesson
---

# Noise and light: make a flat drawing look real

<!-- remake: python tools/studio/studio.py take svg/core/16-noise-and-light -->

A flat colour is clean and quick, and sometimes it's too clean. A recipe from an old kitchen shouldn't look like a form. It should look like paper that somebody has carried in a pocket:

<p><img src="../../../images/svg/core/16-noise-and-light/finished.webp" alt="A window called Notes. Two sheets of old paper lie on a dark table, one large and one small. Their edges are torn, their surface is crumpled, and they're darker towards the edge. The large one has a recipe for harbour soup on it, and the small one says: soup at seven, bring bread" width="680"></p>

**Nobody drew that paper.** There's no picture of it in the mod, and it fits a note of any size. A filter makes it, out of nothing and a lamp.

**Get ready to:**

- make noise, which is a pattern that nobody drew
- tear an edge with it
- shine a lamp on it, and see it turn into a surface
- lay it on an ordinary panel, with sharp words in front

---

## Where you'd use it

Six flat shapes, and the same few steps with other numbers:

<p><img src="../../../images/svg/core/16-noise-and-light/uses.webp" alt="Six small pieces of UI. A rough stone button that says Forge, a wooden sign that points to the harbour, a play button on brushed metal, a weather card with clouds, a warning with glowing lava behind it, and a sign on white marble" width="866"></p>

**This is the hardest lesson in the series.** There's a lot to see, and only one new thing at a time. If a number looks strange, change it and look: nothing here can break.

---

## Hills, and a lamp

First we need a pattern. **Noise** is a cloudy one, and the computer makes it up. Each spot is a bit lighter or darker than the ones beside it.

Now look at it in another way. Call the light spots *high* and the dark ones *low*. Suddenly it's a landscape, with hills and valleys. And if a lamp shines on it from one side, every hill is bright on that side and dark on the other:

<p><img src="../../../images/svg/core/16-noise-and-light/hills.webp" alt="Three pictures. First, a cloudy grey pattern. Second, a cut through a landscape with hills: a lamp shines from the upper left, so the left side of each hill is bright and the right side is dark. Third, the same pattern lit from the upper left, which looks like crumpled paper" width="866"></p>

That's the whole trick. **Noise makes the hills, and light makes them real.**

---

## What you need

- **[Lesson 15, Filters: join small steps into an effect](15-filters.md) first.** This lesson uses `result`, `in` and the idea of a line of workers, and doesn't explain them again.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/16-noise-and-light/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-notes`, start the game from there, and open *Notes* from the launcher.
- **Two of its files open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui/tools.svg`, a drawing with nothing in it but an empty `defs`
  - `src/main/resources/assets/wolfquest/ui/styles/notes.css`, the stylesheet

There's no Java in this lesson.

### What's in the mod

Two notes on a table. They're as flat as can be:

<p><img src="../../../images/svg/core/16-noise-and-light/start.webp" alt="The Notes window. Two plain beige rectangles on a dark brown background, with a recipe on one and a short message on the other" width="600"></p>

Each note has **two layers**. At the back is an empty element with the class `paper`, which has the colour. The words are in front of it. The paper is stretched over the whole note with `position: absolute`, and the words have a `z-index: 1`, which keeps them in front of it. We'll only put the filter on the paper, and you'll see why at the end.

---

## Make some noise

### 1. A pattern from nothing

Put this in the `defs` of `tools.svg`:

```xml
    <filter id="paper" color-interpolation-filters="sRGB">
      <feTurbulence type="fractalNoise" baseFrequency="0.04" numOctaves="4" result="noise"/>
    </filter>
```

- **`feTurbulence`** makes the noise. It doesn't start from a picture, so it needs no `in`.
- **`type="fractalNoise"`** is the soft, cloudy kind.
- **`baseFrequency="0.04"`** is how fine it is. Divide 1 by it, and you have the size of a patch: 1 ÷ 0.04 is 25 pixels.
- **`numOctaves="4"`** is how much detail it has. The second layer is finer than the first, the third is finer again, and so on.

Then use it, in `notes.css`. The rule for `.paper` is there already, so only the last line is new:

```css
.paper {
    position: absolute;
    left: 0;
    top: 0;
    width: 100%;
    height: 100%;
    background: #ecd9ac;
    filter: url(#paper);
}
```

**You should see:** a cloud of every colour, where the paper was.

<p><img src="../../../images/svg/core/16-noise-and-light/step-1.webp" alt="Both sheets of paper are clouds of soft red, green and blue. The words are still in front" width="600"></p>

**If you don't:** if the paper has gone altogether, look at the name. It's `paper` in both files.

It isn't pretty yet, and it isn't meant to be. It has separate noise in its red, its green, its blue and how solid it is. The next steps use all but one of them.

**Try `0.01`, and `0.3`,** and put it back to `0.04`:

<p><img src="../../../images/svg/core/16-noise-and-light/sizes.webp" alt="The same cloudy pattern three times. With 0.01 there are a few big soft patches, with 0.04 they're the size of a coin, and with 0.3 it's fine grain" width="866"></p>

---

### 2. Tear the edge

Now use the noise to *push things about*. Add a step under it:

```xml
      <feDisplacementMap in="SourceGraphic" in2="noise" scale="16" xChannelSelector="R" yChannelSelector="G" result="torn"/>
```

**`feDisplacementMap`** takes the picture in `in`, our flat sheet, and moves every dot of it a little. How far? It asks the picture in `in2`, the noise. Where there's a lot of red, the dot goes one way, and where there's little, it goes the other. Green does the same for up and down.

**`scale="16"`** is how far apart the two ends are, so no dot moves more than 8.

**You should see:** your beige paper again, with a torn edge.

<p><img src="../../../images/svg/core/16-noise-and-light/step-2.webp" alt="The two sheets are plain beige again, but their edges are uneven, as if they'd been torn out of a book" width="600"></p>

**If you don't:** if only one direction is torn, look at the last two attributes. They're `R` for across and `G` for up and down.

Why is the middle still smooth? It moved just as much. But when you move beige to where there was beige, nobody can tell.

---

## Light it

### 3. Turn on a lamp

Here's the lamp. Add it under the last step:

```xml
      <feDiffuseLighting in="noise" surfaceScale="2" diffuseConstant="1.2" lighting-color="white" result="lit">
        <feDistantLight azimuth="225" elevation="55"/>
      </feDiffuseLighting>
```

- **`feDiffuseLighting`** treats the noise as hills, and lights them. Where the noise is more solid, it's higher.
- **`surfaceScale="2"`** is how high the hills are.
- **`diffuseConstant="1.2"`** is how strong the light is. At `1`, a flat place would be a bit too grey.
- **`feDistantLight`** is a light that's far away, like the sun. **`elevation="55"`** is how high it stands: `0` is on the horizon, and `90` is straight above.
- **`azimuth="225"`** is the direction it comes from. `0` is from the right, and it goes round like a clock, so `90` is from below, `180` from the left, and `225` from the top left.

**You should see:** crumpled white paper. It's a real surface all of a sudden.

<p><img src="../../../images/svg/core/16-noise-and-light/step-3.webp" alt="Both sheets are white and crumpled, with bright and dark sides on every bump. Their edges are straight again" width="600"></p>

**If you don't:** if it's all one grey, there's no light inside the step. It goes between the two tags.

The beige and the torn edge are gone. That's because a filter shows what the *last* step made. They're still there, under the name `torn`.

---

### 4. Move the lamp

Before we get them back, a question. The light comes from the top left. What happens if it comes from the top right instead? Change one number:

```xml
        <feDistantLight azimuth="315" elevation="55"/>
```

**You should see:** the same creases, lit from the other side. Cover the picture above with your hand, and look at one bump: it's still there, but its bright side has moved over.

<p><img src="../../../images/svg/core/16-noise-and-light/step-4.webp" alt="The same crumpled sheets, with the light from the top right. The bright and dark sides of each bump have changed places" width="600"></p>

**If you don't:** you changed `elevation`. Put it back to `55`.

Put the lamp back to `225`. Most screens are lit from the top left, and people expect it.

---

## Put it together

### 5. Lay it on the paper

We have a grey surface, called `lit`, and a torn beige sheet, called `torn`. We want both. That takes two more steps, at the end of the filter:

```xml
      <feComposite in="lit" in2="torn" operator="in" result="grain"/>
      <feBlend in="grain" in2="torn" mode="multiply"/>
```

- **`feComposite`** with `operator="in"` keeps only the part of `lit` that's *in* `torn`. So now the surface has the torn edge too.
- **`feBlend`** with `mode="multiply"` lays it over the sheet, as if it were printed on tracing paper. White leaves the beige alone, and grey makes it darker.

**You should see:** old paper.

<p><img src="../../../images/svg/core/16-noise-and-light/step-5.webp" alt="Both sheets are beige paper with creases and torn edges" width="600"></p>

**If you don't:** if there's a grey rectangle round the paper, the first of the two steps is missing.

Read the filter from the top, and say each step aloud. *Make noise. Push the sheet about with it. Shine a lamp on it. Cut that to the sheet. Lay it on.* Five steps, and you know what each one does.

**This is a good place to stop for today.**

---

### 6. Make it old

Paper goes brown from the outside, and it lies *on* the table. You could add more steps for that. But remember that a filter takes *whatever it's given*. So give it something better than a flat colour:

```css
.paper {
    position: absolute;
    left: 0;
    top: 0;
    width: 100%;
    height: 100%;
    background: radial-gradient(#f3e4bd 45%, #c9a468);
    filter: url(#paper) drop-shadow(0 6px 8px rgba(0, 0, 0, 0.5));
}
```

- **The `radial-gradient`** is plain CSS: light in the middle, and brown at the edges. The filter tears it and lights it, along with everything else.
- **`drop-shadow(…)`** is a second filter, in the same list. It gets what the first one made, so the shadow has the torn edge too.

**You should see:** two old notes, lying on a table.

<p><img src="../../../images/svg/core/16-noise-and-light/step-6.webp" alt="The two sheets of paper are darker towards their edges now, and cast a soft shadow on the table" width="600"></p>

**If you don't:** if the shadow has straight edges, it's in front of `url(#paper)` in the list. It has to come after it.

You'd keep that in a drawer. And it's still one empty element with a class.

---

## Why the words are in front

Try something. Take the `filter` line out of `.paper`, and put it in `.note` instead, which holds the paper *and* the words:

<p><img src="../../../images/svg/core/16-noise-and-light/wavy.webp" alt="The large note close up, twice. On the left the words are sharp, in front of the paper. On the right the filter is on the whole note, so the letters are bent and rough, and hard to read" width="866"></p>

The filter can't tell a letter from an edge, so it tears both. For a title on a pirate's map, that's lovely. For a recipe, it isn't. **Put the filter on an empty element at the back, and the words in front.** Put the line back in `.paper`.

---

## Other materials

You've seen that the same steps make stone and wood. Here's what's different in each of the pictures at the top:

| For | Its noise | What to do with it |
|---|---|---|
| **stone** | `baseFrequency="0.05"`, with `numOctaves="5"` | light it, with a `surfaceScale` of `4` or `5`, over grey |
| **wood** | two numbers, `"0.006 0.14"`: long across, and thin up and down | no lamp. Colour it dark brown, and lay it over a lighter brown |
| **brushed metal** | `"0.004 0.8"`, so the lines are longer and much finer | light it from the top, with a `surfaceScale` of `1.4` |
| **clouds** | `"0.011 0.02"`, with `numOctaves="5"` | no lamp. Colour it white, over blue |
| **lava and marble** | `type="turbulence"`, which has veins in it | no lamp. Keep only the veins, and colour them |

To colour noise, use a `feColorMatrix` as in [feTurbulence](../reference/filters.md#feturbulence), which has one to copy. And **`seed="2"`**, or any other number, gives you another piece of the same material.

**It has to be worked out again whenever the element changes.** That's fine for a note. Don't put it on something large that moves all the time: [Performance](../reference/performance.md#filters-masks-and-clip-paths) says what it costs.

---

## Try it yourself

**Turn the paper into stone.** The words can stay. You need a grey background, rougher and higher hills, and a finer tear.

Which four numbers would you change? Say what each one does before you do it.

<details>
<summary>Show the answer</summary>

In the filter:

| In | From | To | Because |
|---|---|---|---|
| `feTurbulence` | `numOctaves="4"` | `5` | stone has finer detail |
| `feTurbulence` | `baseFrequency="0.04"` | `0.05` | and smaller bumps |
| `feDisplacementMap` | `scale="16"` | `8` | a chipped edge, and not a torn one |
| `feDiffuseLighting` | `surfaceScale="2"` | `4` | its hills are higher |

And in the stylesheet, a grey background, and darker words, since stone is busier than paper:

```css
.paper {
    background: #c6cad0;
}

.note {
    color: #15161a;
}
```

<p><img src="../../../images/svg/core/16-noise-and-light/answer.webp" alt="The two notes are slabs of rough grey stone, with the same words on them" width="600"></p>

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/16-noise-and-light-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/tools.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1 1">
  <defs>
    <filter id="paper" color-interpolation-filters="sRGB">
      <feTurbulence type="fractalNoise" baseFrequency="0.04" numOctaves="4" result="noise"/>
      <feDisplacementMap in="SourceGraphic" in2="noise" scale="16" xChannelSelector="R" yChannelSelector="G" result="torn"/>
      <feDiffuseLighting in="noise" surfaceScale="2" diffuseConstant="1.2" lighting-color="white" result="lit">
        <feDistantLight azimuth="225" elevation="55"/>
      </feDiffuseLighting>
      <feComposite in="lit" in2="torn" operator="in" result="grain"/>
      <feBlend in="grain" in2="torn" mode="multiply"/>
    </filter>
  </defs>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/notes.css</code></summary>

```css
/* Two notes on a table */

.page {
    width: 100%;
    height: 100%;
    flex-direction: row;
    align-items: center;
    justify-content: center;
    gap: 40px;
    background: radial-gradient(#4a3a2e, #1d1612);
    color: #4a3322;
    font-size: 19px;
}

.tools {
    position: absolute;
    left: 0;
    top: 0;
    width: 1px;
    height: 1px;
}

.note {
    padding: 34px 32px;
    gap: 12px;
}

.large {
    width: 340px;
    height: 290px;
}

.small {
    width: 200px;
    height: 170px;
}

.paper {
    position: absolute;
    left: 0;
    top: 0;
    width: 100%;
    height: 100%;
    background: radial-gradient(#f3e4bd 45%, #c9a468);
    filter: url(#paper) drop-shadow(0 6px 8px rgba(0, 0, 0, 0.5));
}

.title {
    font-size: 28px;
    font-weight: bold;
}

.title, .message {
    z-index: 1;
}
```

</details>

---

## You can now

- make a surface that nobody drew
- roughen any edge
- light a surface from any side
- put a material on an ordinary panel, and keep its words sharp

---

## Next

Your words are on a panel, in ordinary elements. But a drawing can have words of its own: a number in the middle of a badge, or a title that bends round it. [Lesson 17, Text: put words on a point or round a curve](17-text.md) does both.
