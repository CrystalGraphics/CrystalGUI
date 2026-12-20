---
title: "Fonts: use your own"
description: Put a medieval font on your quest board's heading, give it a fallback, and switch on a letter shape hidden in the built-in font.
sidebar_position: 20
kind: lesson
---

# Fonts: use your own

<!-- remake: python tools/studio/studio.py take css/core/19-fonts -->

*Wolf quests*, at the top of the [starter quest board](00-starter-quest-board.md), is gold and big and bold. It's
also in the same clean modern font as everything else, which is a strange way for a wolf pack to write. That heading
wants to look like it was lettered onto a tavern sign.

**You can put any font you like on your UI.** In this lesson you'll download a free one, ship it in your mod and write
your heading in it. You'll make sure the heading still looks right if the file ever goes missing, and finish by changing
the shape of one letter in the font that's already there.

Here's the board at the end, with its new heading:

<img src="../../../images/css/core/19-fonts/finished.webp" alt="The Wolf quest window at the end of the lesson. The heading, Wolf quests, is in carved-looking medieval letters, and everything under it is in the usual font" width="636">

**Get ready to:**

- choose a font that comes with CrystalGUI, with `font-family`
- add a font file of your own, with `@font-face`
- give it a fallback
- switch on a shape that's hidden inside a font, with `@font-feature-values`

---

## Where you'd use it

Wherever the words should sound like something. Look at each of these, and you already know what kind of game it is:

<p><img src="../../../images/css/core/19-fonts/make.webp" alt="Four titles in four fonts. Iron Fang in carved medieval letters on a brown sign. Wolf Craft in blocky Minecraft letters on grass green. A green terminal in letters of equal width. WOLF GP in heavy leaning letters on red and yellow" width="880"></p>

- **A medieval quest:** *MedievalSharp*, the font you'll download.
- **A block game:** *Minecraft*, which comes with CrystalGUI.
- **A hacker's terminal:** *JetBrains Mono*, where every letter is the same width.
- **A racing game:** *IBM Plex Sans*, the usual font, made bold and italic.

<details>
<summary>The CSS for these</summary>

**A medieval quest**

```css
@font-face {
font-family: "Quest";
src: url("wolfquest:ui/fonts/medieval.ttf");
}
.box {
    width: 240px; height: 150px;
    align-items: center; justify-content: center; gap: 6px;
    border: 4px solid #c9a15a; border-radius: 10px; background: #3a2615;
    font-family: "Quest";
}
.big { color: #ffd257; font-size: 46px; }
.sub { color: #e8d5a8; font-size: 20px; }
```

**A block game**

```css
.box {
    width: 240px; height: 150px;
    align-items: center; justify-content: center; gap: 12px;
    background: #3f7d3a;
    font-family: "Minecraft";
}
.big {
    color: white;
    font-size: 36px; text-shadow: 4px 4px 0 #1c3d1a;
}
.sub { color: #d6f5c8; font-size: 18px; }
```

**A hacker's terminal**

```css
.box {
    width: 240px; height: 150px;
    justify-content: center; gap: 4px;
    padding: 14px;
    border: 2px solid #2f8f5d; border-radius: 8px; background: #07130c;
    font-family: "JetBrains Mono";
}
.box text { color: #54d98c; font-size: 19px; }
```

**A racing game**

```css
.box {
    width: 240px; height: 150px;
    align-items: center; justify-content: center; gap: 4px;
    border-radius: 14px; background: linear-gradient(100deg, #b01e1e 88%, #ffd257 88%);
    font-style: italic;
}
.big {
    color: white;
    font-size: 44px; font-weight: bold;
}
.sub {
    color: white;
    font-size: 20px; font-weight: bold;
}
```

</details>

---

## A font and its name

Your phone knows your friend as *Sam*. Somewhere it also knows their number, and you never type that: you saved it once,
under the name, and ever since you've asked for Sam.

Fonts work the same way in CSS. The font itself is a file, such as `medieval.ttf`. **`font-family` never takes a file. It
takes a name.** So there are two jobs:

1. **`@font-face` saves the file under a name**, once.
2. **`font-family` asks for the name**, in any rule that wants it.

Some names are saved already, by CrystalGUI. That's where we'll start, because you can use one of those today.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **A fresh copy of [the starter quest board](00-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. You won't touch the Java.
- **A web browser,** for one download in step 2.

---

## Put a font on the heading

### 1. Ask for one that's already there

CrystalGUI comes with a few families, and one of them is called *JetBrains Mono*. Find `#heading`, and add one line:

```css
#heading {
    color: #ffd257;
    font-size: 32px;
    font-weight: bold;
    font-family: "JetBrains Mono";
}
```

The quotes are there because the name has a space in it.

**You should see:** *Wolf quests* changes to a font where every letter is the same width, like a typewriter's.

<img src="../../../images/css/core/19-fonts/step-1.webp" alt="The heading Wolf quests up close, in JetBrains Mono, where every letter is the same width, like a typewriter's" width="450">

**If you don't:** check the spelling inside the quotes. A name CSS doesn't know is passed over, and you get the ordinary
font.

That's the second job done already. Now for the first.

### 2. Get a font file

We need something more wolf-like. [MedievalSharp](https://fonts.google.com/specimen/MedievalSharp) is free, including in
a mod you publish, as long as its licence goes everywhere the font goes. Open that page, press **Get font**, then
**Download all**, and unzip what you get. Inside is a file ending in `.ttf`, which is a font file. Then download its
licence too: [OFL.txt](https://github.com/google/fonts/blob/main/ofl/medievalsharp/OFL.txt), from the **Download raw
file** button on that page.

In your project, make a folder called `fonts` inside `src/main/resources/assets/wolfquest/ui/`. Put both files in it,
and rename the font to `medieval.ttf`, so there's less to type:

```text
src/main/resources/assets/wolfquest/
└─ ui/
   ├─ fonts/
   │  ├─ medieval.ttf      the new font
   │  └─ OFL.txt           its licence, which ships in your mod with it
   └─ styles/
      └─ quest.css
```

This is a new file in your mod, so close the game and start it again.

**You should see:** the board exactly as you left it. **That's right.** The font is in your mod, and nothing has mentioned
it.

**If you don't:** if the game won't start, check that only the font and `OFL.txt` went into the folder, and not the
whole zip.

### 3. Save it under a name, and ask for the name

Now both jobs at once. Add this to the **end** of `quest.css`:

```css
@font-face {
    font-family: "Quest";
    src: url("wolfquest:ui/fonts/medieval.ttf");
}
```

Read it as *the name `Quest` means this file*. `src` is short for *source*, where the font comes from, and `url()` holds
the file's address: your mod's id, then where the file is inside its assets.

Then change the line you wrote in step 1 to ask for the new name:

```css
#heading {
    color: #ffd257;
    font-size: 32px;
    font-weight: bold;
    font-family: "Quest";
}
```

`Quest` is a name you made up. It doesn't have to match the file, or what the font's maker called it.

**You should see:** *Wolf quests* in carved-looking medieval letters. They're bold too: your file only has ordinary
letters in it, so for `font-weight: bold` CrystalGUI thickens them itself.

<img src="../../../images/css/core/19-fonts/step-3.webp" alt="The heading Wolf quests up close, in MedievalSharp's carved-looking letters, made bold" width="450">

**If you don't:** check the address against the file: the folder, the name `medieval.ttf`, and that you restarted the
game after adding it.

That's your font, in your mod, on your board. It changes how the whole thing feels, doesn't it?

### 4. Give it a fallback

One day you'll rename that file, or forget to copy it into a release. Try it now: in the `@font-face` rule, change
`medieval.ttf` to `missing.ttf`, and save.

The heading drops back to the ordinary font, the same as all the text under it. It would be better if it fell back to
something that still looks like a heading of yours. **`font-family` takes a list, with commas, and uses the first name
that works.** Add a second one:

```css
#heading {
    color: #ffd257;
    font-size: 32px;
    font-weight: bold;
    font-family: "Quest", "JetBrains Mono";
}
```

Save, with `missing.ttf` still in the `@font-face` rule.

**You should see:** the typewriter letters from step 1, because `Quest` has no file to draw with at the moment.

**If you don't:** check the comma is between the two names, outside both pairs of quotes.

Put `medieval.ttf` back in the `@font-face` rule and save before you go on, and you have your medieval heading again.

---

## Change a letter in a font you already have

### 5. Switch on a hidden shape

Font makers often draw some letters twice, and hide the second drawing inside the file for anyone who wants it. A set of
these is called a **style set**, and they're numbered. CrystalGUI's ordinary font, IBM Plex Sans, has one that draws the
letter `a` differently.

A number isn't much to remember, so CSS has you name it first, the way you named the file. Add both of these to the end
of `quest.css`:

```css
@font-feature-values "IBM Plex Sans" {
    @styleset {
        round-a: 1;
    }
}

.details {
    font-variant-alternates: styleset(round-a);
}
```

The first block says *in IBM Plex Sans, `round-a` means style set 1*. The rule under it says *draw the quests' details
with `round-a`*.

Before you save, find an `a` to watch. There's one in *Bring 5 bones to the pack.*

**You should see:** the `a` in *pack* changes shape, from two storeys, a bowl with a hook over it, to one round bowl. So
does every other `a` in the two quests' details. The same
letter in *Quests accepted*, further down, doesn't.

<img src="../../../images/css/core/19-fonts/step-5.webp" alt="Bring 5 bones to the pack., twice, large. Before, the a in pack has two storeys, a bowl with a hook over it. With round-a, it's one round bowl" width="880">

**If you don't:** the name in the brackets has to match the name in the block, and the family in quotes has to be the
one the text is really in.

---

## More with fonts

For looking up later:

| You want | Look at |
|---|---|
| a bold or italic drawn by the font's maker, from a second file | [@font-face](../reference/text/fonts.md#font-face): write one rule for each file, with the same name |
| a font that's installed on the player's computer | [font-family](../reference/text/fonts.md#font-family) |
| small capitals, fractions, or numbers that line up in columns | [Font variants](../reference/text/font-variants.md) |
| to recolour a font or an emoji that comes with colours of its own, with `@font-palette-values` | [Emoji](../reference/text/emoji.md) |

---

## Try it yourself

Put the two quests' titles in your medieval font as well. They have the class `title`. You don't need another
`@font-face`.

<details>
<summary>The answer</summary>

Add this to the end of `quest.css`:

```css
.title {
    font-family: "Quest", "JetBrains Mono";
}
```

The file was saved under `Quest` once, and any number of rules can ask for it. To undo it, delete the rule.

</details>

---

## The finished files

The starter with every step of this lesson in it: `quest.css`, plus the two files you downloaded in step 2, at
`src/main/resources/assets/wolfquest/ui/fonts/medieval.ttf` and `src/main/resources/assets/wolfquest/ui/fonts/OFL.txt`.
The whole mod, with the font, is in
[19-fonts](../../../examples/css/core/19-fonts/).

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/quest.css</code></summary>

```css
/* The quest board's styles */

.board {
    padding: 24px;
    gap: 12px;
    background: #140f0a;
    color: #f4e9d8;
}

#heading {
    color: #ffd257;
    font-size: 32px;
    font-weight: bold;
    font-family: "Quest", "JetBrains Mono";
}

#quests {
    flex-direction: row;
    gap: 12px;
}

.title {
    color: #ffd257;
    font-size: 22px;
    font-weight: bold;
}

.panel {
    flex-grow: 1;
    padding: 16px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    gap: 10px;
    background: #2b2118;
}

.bottom {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 10px;
    border: 1px solid #5c4526;
    border-radius: 10px;
    background: #1b140e;
}

.item {
    width: 48px;
    height: 48px;
    padding: 7px;
    border: 1px solid #c9a15a;
    border-radius: 8px;
    background: #3d2e20;
}

.words {
    flex-grow: 1;
}

.reward-label {
    color: #b8a88f;
    font-size: 14px;
}

.item-name {
    color: #7be08a;
}

.accept {
    width: 112px;
    height: 40px;
    border: 1px solid #ffe08a;
    border-radius: 8px;
    background: #d9a93f;
    color: #2b1d0c;
    font-weight: bold;
    transition: background 0.2s ease-out;
}

.accept:hover {
    background: #f0c865;
}

.accept:active {
    background: #b8862b;
}

.accept:focus-visible {
    outline: 2px solid #f4e9d8;
    outline-offset: 2px;
}

.bottom:hover .item {
    border: 1px solid #ffe08a;
    background: #5a4430;
}

.options {
    flex-direction: row;
    align-items: center;
    gap: 16px;
}

.search {
    flex-grow: 1;
}

textfield {
    padding: 6px;
    border: 1px solid #5c4526;
    border-radius: 8px;
    background: #1b140e;
    color: #f4e9d8;
}

.status {
    gap: 8px;
    padding: 12px;
    border: 1px solid #5c4526;
    border-radius: 10px;
    background: #1b140e;
}

.status-row {
    flex-direction: row;
    align-items: center;
}

.status-label {
    flex-grow: 1;
    color: #b8a88f;
    font-size: 14px;
}

.count {
    color: #ffd257;
    font-size: 14px;
    font-weight: bold;
}

.bar {
    height: 10px;
    border: 1px solid #5c4526;
    border-radius: 5px;
    background: #2b2118;
}

.progress {
    width: 0%;
    height: 100%;
    border-radius: 5px;
    background: #ffd257;
    transition: width 0.5s ease-out;
}

.note {
    color: #b8a88f;
    font-size: 14px;
}

@font-face {
    font-family: "Quest";
    src: url("wolfquest:ui/fonts/medieval.ttf");
}

@font-feature-values "IBM Plex Sans" {
    @styleset {
        round-a: 1;
    }
}

.details {
    font-variant-alternates: styleset(round-a);
}
```

</details>

---

## You can now

- choose a font with `font-family`, and list fallbacks for it
- ship a font file in your mod and give it a name with `@font-face`
- switch on a font's other letter shapes, with `@font-feature-values`

---

## Next

That's the last of the core ideas. The next time you open somebody else's stylesheet, you'll know what nearly every line in it
is there for.

From here, go by what you want to make. [The core ideas of CSS](README.md) lists every lesson for when you want one again, the
[layout pages](../reference/layout/README.md) put elements where you want them, and
[Picture effects](../reference/images/effects.md) and [Text effects](../reference/text/effects.md) are full of looks to take.
To change one element's styles with no stylesheet at all,
[Use Java to set and read an element's styles](../styling/set-and-read-styles-in-java.md) shows how.
