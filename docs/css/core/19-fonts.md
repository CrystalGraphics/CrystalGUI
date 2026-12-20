---
title: "Fonts: use your own"
description: Give four signs their own letters, from glowing neon to carved gold, with built-in fonts and one of your own.
sidebar_position: 20
kind: lesson
---

# Fonts: use your own

<!-- remake: python tools/studio/studio.py take css/core/19-fonts -->

Walk down a street with your eyes half shut, so you can't quite read the signs. You still know which door is the tavern, which is
the arcade and which one's the bank. **The shape of the letters tells you before the words do.**

Here are four signs. Each of them is a different game, and you knew which was which before you'd read a word:

<img src="../../../images/css/core/19-fonts/finished.webp" alt="Four signs. Iron Fang is in golden, carved-looking medieval letters on dark wood. Wolf Craft is in white blocky pixel letters with a hard shadow, against sky and grass. Neon Howl is in glowing pink letters of equal width on black. Wolf GP is in huge white leaning letters on racing red" width="800">

And here they are without their fonts. **Same words, same colours behind them, and all the life gone:**

<img src="../../../images/css/core/19-fonts/start.webp" alt="The same four signs as they start. All four names are in the same plain white letters" width="800">

In this lesson you'll put every one of them back.

**Get ready to:**

- use the fonts that come with CrystalGUI, with `font-family`
- add a glow, a shadow or a lean, so a font looks like it belongs
- bring in a font file of your own, with `@font-face`
- make sure it still looks right on the day the file goes missing

---

## Where you'd use it

Wherever letters have a job to do. A word's font says what kind of thing it is before anybody reads it:

<p><img src="../../../images/css/core/19-fonts/make.webp" alt="Four small game UIs. Damage numbers in chunky pixel letters. A wanted poster in medieval letters. A map's coordinates in letters of equal width, lined up in columns. A hint in small leaning letters under a bold title" width="880"></p>

- **Damage:** *Minecraft*, for numbers that jump out at you.
- **A poster:** *MedievalSharp*, the font in this lesson's mod.
- **Coordinates:** *JetBrains Mono*, so the numbers line up and don't jiggle as you walk.
- **A tooltip:** one font, *IBM Plex Sans*, in bold, then in italic.

<details>
<summary>The CSS for these</summary>

**Damage**

```css
.hit {
    width: 220px; height: 170px;
    font-family: "Minecraft";
}
.n { position: absolute; text-shadow: 3px 3px 0 #141a26; }
.a {
    left: 10px; top: 80px;
    color: #ffd257;
    font-size: 30px;
}
.b {
    left: 70px; top: 16px;
    color: #ff5b5b;
    font-size: 54px;
}
.c {
    left: 130px; top: 116px;
    color: #6fdc8c;
    font-size: 36px;
}
```

**A poster**

```css
@font-face {
font-family: "Poster";
src: url("wolfquest:ui/fonts/medieval.ttf");
}
.poster {
    width: 160px;
    align-items: center;
    padding: 12px;
    background: #e8d5a8;
    font-family: "Poster";
}
.poster text { color: #4a2f16; }
.w { font-size: 38px; }
.f { font-size: 58px; }
.r { font-size: 24px; }
```

**Coordinates**

```css
.map {
    gap: 4px;
    padding: 14px 20px;
    border-radius: 12px; background: #0f141d;
    font-family: "JetBrains Mono";
}
.map text {
    color: #8ff0b0;
    font-size: 24px; white-space: pre;
}
```

**A tooltip**

```css
.tip {
    width: 200px;
    gap: 6px;
    padding: 16px;
    border: 2px solid #b57bff; border-radius: 14px; background: #1d1730;
}
.t {
    color: #d9b8ff;
    font-size: 26px; font-weight: bold;
}
.s { font-size: 18px; }
.q {
    color: #a99cc9;
    font-size: 17px; font-style: italic;
}
```

</details>

---

## A font and its name

Your phone knows your friend as *Sam*. Somewhere it also knows their number, and you never type that. You saved it once, under the
name, and ever since you've asked for Sam.

Fonts work the same way in CSS. The font itself is a file, such as `medieval.ttf`. **`font-family` never takes a file. It takes a
name.** So there are two jobs:

1. **`@font-face` saves the file under a name**, once.
2. **[font-family](../reference/text/fonts.md#font-family) asks for the name**, in any rule that wants it.

Some names are saved already, by CrystalGUI. We'll start with those.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **A fresh copy of [this lesson's mod](../../../examples/css/core/19-fonts/),** open in the game. This lesson leaves the quest
  board behind: its mod has an app of its own, called *Signs*. Copy the whole folder to a new place, such as
  `wolfquest-fonts`, start the game from there, and open *Signs* from the launcher.
- **`src/main/resources/assets/wolfquest/ui/styles/signs.css`,** open in your editor. You won't touch the Java.

Every sign has the class `sign`, and one of its own: `tavern`, `blocks`, `arcade` or `race`. Inside each are two pieces of text,
`big` and `small`.

<details>
<summary>The whole page, if you'd like to read it</summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class SignsPage extends UIElement {

    public SignsPage() {
        addClass("street");
        append(sign("tavern", "Iron Fang", "a tale of wolves"),
                sign("blocks", "Wolf Craft", "Press any key"),
                sign("arcade", "Neon Howl", "insert coin"),
                sign("race", "Wolf GP", "Lap 2 of 3"));
    }

    private static UIElement sign(String name, String big, String small) {
        UIElement sign = new UIElement();
        sign.addClass("sign");
        sign.addClass(name);
        sign.append(text("big", big), text("small", small));
        return sign;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }
}
```

</details>

---

## Use the fonts you already have

### 1. A game made of blocks

CrystalGUI comes with Minecraft's own letters, and the font's name is *Minecraft*. Ask for it in `.blocks`, then give the big words
a hard, square shadow in a rule of their own:

```css
.blocks {
    background: linear-gradient(to bottom, #4b93e0 70%, #4f9a3d 70%);
    font-family: "Minecraft";
}

.blocks .big {
    font-size: 45px;
    text-shadow: 5px 5px 0 #1d3d66;
}
```

The `font-family` is on the **sign**, and not on its words. Text takes its font from whatever it's inside, so one line reaches both
of them. The quotes are there because it's a name.

**You should see:** blocky letters, big and small. The shadow has no blur (that's the `0`), so it looks like another block behind.

<img src="../../../images/css/core/19-fonts/step-1.webp" alt="The Wolf Craft sign. Its name and Press any key are in white pixel letters, and the name has a hard dark blue shadow below and to its right" width="560">

**If you don't:** check the spelling inside the quotes. CSS passes over a name it doesn't know, and you get the ordinary font.

### 2. An arcade at midnight

Old computers gave every letter the same amount of room, so an *i* was as wide as a *w*. Fonts like that are called *monospace*,
and there's one called *JetBrains Mono*. On its own it looks like a till receipt. Light it up, and it's a neon sign:

```css
.arcade {
    border: 2px solid #ff4fd8;
    background: #0b0418;
    font-family: "JetBrains Mono";
}

.arcade .big {
    color: #ffe6fb;
    font-weight: bold;
    text-shadow: 0 0 8px #ff4fd8, 0 0 26px #ff4fd8;
}

.arcade .small {
    color: #5ff0ff;
    text-shadow: 0 0 10px #5ff0ff;
}
```

A glow is a shadow that doesn't go anywhere: `0` across, `0` down, and lots of blur. The big letters have **two**, with a comma
between them: a tight bright one, and a wide soft one. And the letters themselves are *almost* white, with only a breath of pink.
Real neon is white in the middle, too.

**You should see:** pale pink letters, glowing in the dark, with *insert coin* in blue under them. You can nearly hear it hum.

<img src="../../../images/css/core/19-fonts/step-2.webp" alt="The Neon Howl sign. Its name is in pale pink letters of equal width with a strong pink glow, and insert coin glows blue under it" width="560">

**If you don't:** if there's a shadow but no glow, look at the third number in each shadow. That's the blur.

### 3. A very fast car

You don't always need another font. The one you already have comes in a **bold** and an *italic*, and together they look like they're
doing two hundred:

```css
.race {
    background: linear-gradient(110deg, #c81d25 88%, #ffd23f 88%);
    font-style: italic; font-weight: bold;
}

.race .big {
    font-size: 72px;
}
```

**You should see:** big, heavy letters, leaning into the corner.

<img src="../../../images/css/core/19-fonts/step-3.webp" alt="The Wolf GP sign. Its name is in huge, heavy white letters that lean to the right" width="560">

**If you don't:** if they lean but aren't heavy, check that there's a `;` between the two.

**That's three signs, and you haven't added a single file.**

---

## Bring your own

### 4. Find the file

Nothing that comes with CrystalGUI looks like it was carved over a tavern door. We need a font of our own, and there's one in your
mod already:

```text
src/main/resources/assets/wolfquest/
└─ ui/
   ├─ fonts/
   │  ├─ medieval.ttf      the font
   │  └─ OFL.txt           its licence, which says you can put it in your mod
   └─ styles/
      └─ signs.css
```

It's called [MedievalSharp](https://fonts.google.com/specimen/MedievalSharp), and it's free. **For any other font, do the same:**
find one on [Google Fonts](https://fonts.google.com), press **Get font**, then **Download all**, and put the `.ttf` file from inside
the zip into that folder, with its licence beside it. A new file in your mod needs a restart of the game before anything can use it.

> **Always check the licence.** Fonts are made by people, and not all of them are free to share. If it says *OFL*, as this one does,
> you can ship it in a mod as long as the licence goes with it.

**You should see:** no change. The font's in the building, but nobody has introduced it.

**If you don't:** if you can't find the folder, make sure you're looking inside `src/main/resources`.

### 5. Save it under a name

Now both jobs at once. First introduce the file. Then ask for it by name, and dress the letters up in gold:

```css
@font-face {
    font-family: "Tavern";
    src: url("wolfquest:ui/fonts/medieval.ttf");
}

.tavern {
    background: radial-gradient(circle, #6b4423, #21130a);
    font-family: "Tavern";
}

.tavern .big {
    font-size: 68px;
    fill: linear-gradient(to bottom, #fff3a0, #d98a1c);
    text-shadow: 0 4px 0 #2a1405;
}

.tavern .small {
    color: #e8d5a8;
    font-size: 26px;
}
```

Read the first block as *the name `Tavern` means this file*. `src` is short for *source*, where the font comes from. `url()` holds
the file's address: your mod's id, then where the file is inside its assets. `Tavern` is a name you made up, and it doesn't have to
match anything.

[fill](../reference/text/effects.md#fill) paints the inside of the letters, and it can be a gradient. From pale at the top to deep gold at the bottom, it looks like
light falling on metal.

**You should see:** golden letters, straight off a swinging wooden sign.

<img src="../../../images/css/core/19-fonts/step-5.webp" alt="The Iron Fang sign. Its name is in golden, carved-looking medieval letters with a dark edge under them, on dark wood. Under it, a tale of wolves is in the same letters, smaller" width="560">

**If you don't:** search the game's log for `No source of the @font-face for 'Tavern' loads`. If it's there, the address is wrong.
Check it against the file, one piece at a time: the folder, then the name, `medieval.ttf`.

**That's your font, in your mod.** Anybody who installs it sees those letters, whatever's on their own computer.

### 6. Give it a fallback

One day you'll rename that file, or leave it out of a release. Try it now. In the `@font-face` block, change `medieval.ttf` to
`missing.ttf`, and save.

The tavern's letters are plain again. It would be better if they fell back on something with *some* character. **`font-family` takes
a list, with commas, and uses the first name that works:**

```css
.tavern {
    background: radial-gradient(circle, #6b4423, #21130a);
    font-family: "Tavern", "Minecraft";
}
```

**You should see:** golden pixel letters, because `Tavern` has no file to draw with at the moment.

<img src="../../../images/css/core/19-fonts/step-6.webp" alt="The Iron Fang sign with its font file missing. Its name is in golden pixel letters" width="560">

**If you don't:** check that the comma is between the two names, outside both pairs of quotes.

Put `medieval.ttf` back in the `@font-face` block and save before you go on, and the tavern's open again.

---

## Change one letter

### 7. Switch on a hidden shape

Here's a secret. Font makers often draw some letters **twice**, and hide the second drawing inside the file for anybody who looks. A
set of these is called a **style set**, and they're numbered. CrystalGUI's ordinary font, *IBM Plex Sans*, has one that draws a
different `a`.

A number isn't much to remember, so CSS has you name it first, the way you named the file:

```css
@font-feature-values "IBM Plex Sans" {
    @styleset {
        round-a: 1;
    }
}

.race .small {
    font-style: normal; font-weight: normal;
    font-variant-alternates: styleset(round-a);
}
```

The first block says *in IBM Plex Sans, `round-a` means style set 1*. The rule under it says *draw this text with `round-a`*. (The
other line stands the letters up straight, so you can see it better.)

Before you save, have a good look at the `a` in *Lap*.

**You should see:** it loses its little hood, and becomes one round bowl, the way you'd write it by hand.

<img src="../../../images/css/core/19-fonts/step-7.webp" alt="Lap 2 of 3, twice, large. Before, the a in Lap has two parts, a bowl with a hook over it. With round-a, it's one round bowl" width="420">

**If you don't:** the name in the brackets has to match the name in the block, and the family in quotes has to be the one the text
is really in.

---

## More with fonts

For looking up later:

| You want | Look at |
|---|---|
| a bold or italic drawn by the font's maker, from a second file | [@font-face](../reference/text/fonts.md#font-face): write one rule for each file, with the same name |
| a font that's installed on the player's computer | [font-family](../reference/text/fonts.md#font-family) |
| small capitals, fractions, or numbers that line up in columns | [Font variants](../reference/text/font-variants.md) |
| letters filled with fire, jewels or a moving picture | [Text effects](../reference/text/effects.md) |
| to recolour a font or an emoji that comes with colours of its own, with `@font-palette-values` | [Emoji](../reference/text/emoji.md) |

---

## Try it yourself

1. The neon sign's owner wants it **green**. Change its border, and both shadows on its big letters.
2. Pick any font you like from [Google Fonts](https://fonts.google.com), and give the **race** sign a completely new look with it.

<details>
<summary>Answer: green neon</summary>

```css
.arcade {
    border: 2px solid #54ff9a;
    background: #0b0418;
    font-family: "JetBrains Mono";
}

.arcade .big {
    color: #eafff2;
    font-weight: bold;
    text-shadow: 0 0 8px #54ff9a, 0 0 26px #54ff9a;
}
```

**You should see:** the same sign, humming in green. The letters are nearly white again, with a breath of green this time.

<img src="../../../images/css/core/19-fonts/try-it-1.webp" alt="The Neon Howl sign with a green border and a strong green glow around its letters" width="560">

</details>

<details>
<summary>Answer: a font of your own</summary>

Put the `.ttf` file and its licence in the `fonts` folder and restart the game. Then add a second `@font-face` with a name of its
own, and ask for that name in `.race`:

```text
@font-face {
    font-family: "Race";
    src: url("wolfquest:ui/fonts/your-font.ttf");
}
```

**You should see:** your font. If the letters look oddly thick, take out `font-weight: bold`. Many display fonts are heavy already,
and CrystalGUI makes a bold by thickening what's there.

</details>

---

## The finished files

This lesson's mod with every step in it. Only `signs.css` changed. The font and its licence are in the mod, at
`src/main/resources/assets/wolfquest/ui/fonts/medieval.ttf` and `src/main/resources/assets/wolfquest/ui/fonts/OFL.txt`.

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/signs.css</code></summary>

```css
/* Four signs, all in the same handwriting */

.street {
    width: 100%; height: 100%;
    display: grid; grid-template-columns: 370px 370px; grid-template-rows: 196px 196px;
    align-content: center; justify-content: center;
    gap: 14px;
    background: #0d1020;
}

.sign {
    width: 370px; height: 196px;
    align-items: center; justify-content: center;
    gap: 8px;
    border-radius: 16px;
}

.big {
    color: white;
    font-size: 54px;
}

.small {
    color: white;
    font-size: 22px;
}

.tavern {
    background: radial-gradient(circle, #6b4423, #21130a);
    font-family: "Tavern", "Minecraft";
}

.blocks {
    background: linear-gradient(to bottom, #4b93e0 70%, #4f9a3d 70%);
    font-family: "Minecraft";
}

.arcade {
    border: 2px solid #ff4fd8;
    background: #0b0418;
    font-family: "JetBrains Mono";
}

.race {
    background: linear-gradient(110deg, #c81d25 88%, #ffd23f 88%);
    font-style: italic; font-weight: bold;
}

.blocks .big {
    font-size: 45px;
    text-shadow: 5px 5px 0 #1d3d66;
}

.arcade .big {
    color: #ffe6fb;
    font-weight: bold;
    text-shadow: 0 0 8px #ff4fd8, 0 0 26px #ff4fd8;
}

.arcade .small {
    color: #5ff0ff;
    text-shadow: 0 0 10px #5ff0ff;
}

.race .big {
    font-size: 72px;
}

@font-face {
    font-family: "Tavern";
    src: url("wolfquest:ui/fonts/medieval.ttf");
}

.tavern .big {
    font-size: 68px;
    fill: linear-gradient(to bottom, #fff3a0, #d98a1c);
    text-shadow: 0 4px 0 #2a1405;
}

.tavern .small {
    color: #e8d5a8;
    font-size: 26px;
}

@font-feature-values "IBM Plex Sans" {
    @styleset {
        round-a: 1;
    }
}

.race .small {
    font-style: normal; font-weight: normal;
    font-variant-alternates: styleset(round-a);
}
```

</details>

---

## You can now

- choose a font with `font-family`, and list fallbacks for it
- make letters glow, stand out or lean with a shadow, a weight and a style
- ship a font file in your mod and give it a name with `@font-face`
- switch on a font's other letter shapes, with `@font-feature-values`

---

## Next

That's the last of the core ideas. You've built a leaderboard, an ability bar, a shop, a chest of loot, a title screen, a party and
a legendary reward, and you could put all of them in the same mod tonight.

From here, go by what you want to make. [The core ideas of CSS](README.md) lists every lesson for when you want one again, the
[layout pages](../reference/layout/README.md) put elements where you want them, and
[Picture effects](../reference/images/effects.md) and [Text effects](../reference/text/effects.md) are full of looks to take.
To change one element's styles with no stylesheet at all,
[Use Java to set and read an element's styles](../styling/set-and-read-styles-in-java.md) shows how.
