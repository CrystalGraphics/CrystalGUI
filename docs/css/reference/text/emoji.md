---
title: "Emoji: put them in text, let players type them, and make your own"
description: The kinds of emoji, how to use them in your UI, how players type them, and how to make emoji packs.
sidebar_position: 7
kind: reference
---

# Emoji: put them in text, let players type them, and make your own

<!-- remake: python tools/studio/studio.py take css/reference/text/emoji -->

An emoji is a small picture that sits in a line of text like a letter does, such as 🐺 or 🦴. Your players already know
them from phones and chat apps. CrystalGUI draws them in any text, lets players type them in text boxes, and lets you add
emoji of your own, drawn from your own picture files.

<p><img src="../../../../images/css/reference/text/emoji/intro.webp" alt="A small chat on a slate card. Steve says the wolves are hungry, followed by a wolf and a bone. Alex answers on it, followed by two emoji drawn in a flat style of their own: a smiling wolf face and a paw print" width="660"></p>

This page covers:

- [The kinds of emoji](#the-kinds-of-emoji)
- [Use emoji](#use-emoji) in your text, and let players type them
- [Where to find emoji](#where-to-find-emoji)
- [Make a pack](#make-a-pack) of your own emoji
- [What effects do to emoji](#what-effects-do-to-emoji)
- [The properties](#the-properties) that change how emoji look

---

## The kinds of emoji

### Standard emoji

These are the emoji that every phone has. Each one is a character, so you can paste it into a string like any letter.
CrystalGUI draws them all in **Twemoji**, the emoji art that Twitter and Discord uses. It comes with CrystalGUI, so every player sees
the same pictures on every computer.

Some are made from several characters that join into one picture, such as a thumbs up with a skin tone:

<p><img src="../../../../images/css/reference/text/emoji/standard.webp" alt="Three rows of Twemoji on a slate card: faces crying, smiling and laughing, fire, a broken heart, a skull, a salute, a flexed arm, a wilted rose, a heart, two skin tones of a thumbs up, and last a wolf and a bone" width="660"></p>

### Symbols that can be plain or emoji

A few characters are older than emoji, such as ❤, ☂ and ✂. A font can draw each of them as a plain symbol, in the text's
colour, or as a colour emoji. [font-variant-emoji](#font-variant-emoji) chooses which. Here are the same six characters
both ways. Twemoji only has colour ones, so the plain ones come from a symbol font named in
[font-family](fonts.md#font-family):

<p><img src="../../../../images/css/reference/text/emoji/presentation.webp" alt="A heart, an umbrella, scissors, a sun, a warning sign and a play button, shown twice: as thin white symbols, and as colour emoji" width="660"></p>

### Pack emoji

A **pack** is a folder of picture files that adds emoji of your own, like the custom emoji of a Discord server. A pack
emoji can be any art you like, and it can move:

<p><img src="../../../../images/css/reference/text/emoji/pack.webp" alt="Five emoji from one pack: a smiling wolf face, a howling wolf face with a moon, a bone, a paw print, and a wolf's tail that wags" width="660"></p>

[Make a pack](#make-a-pack) shows how these five are made.

### Emoji from another font

Standard emoji don't have to be Twemoji. You can draw them in another emoji font, such as the one that comes with
Windows. [font-family](fonts.md#font-family) chooses it:

```css
* {
    font-family: "IBM Plex Sans", emoji, "Twemoji";
}
```

`emoji` is the player's own emoji font. Keep the text font first, so digits stay ordinary text, and keep `"Twemoji"`
last, which draws any emoji the other font doesn't have. A font of your own works the same way, once
[@font-face](fonts.md#font-face) names it. To change only the emoji picker, put the rule on `popover:state(emoji-picker)`.

<p><img src="../../../../images/css/reference/text/fonts/emoji.webp" alt="Two slate cards, one above the other, with the same five emoji: in Twemoji's flat colours, and in Windows' Segoe UI Emoji with its black outlines" width="650"></p>

---

## Use emoji

### In your mod's text

Write standard emoji straight into a string. Write a pack emoji as `<`, the pack's namespace, `:`, its name and `>`:

```java
UIText line = new UIText("Feed the wolves 🐺🦴 <wolfpack:happy><wolfpack:bone>");
line.addClass("title");
```

```css
.title {
    color: #f8fafc;
    font-size: 28px;
}
```

<p><img src="../../../../images/css/reference/text/emoji/in-text.webp" alt="The words Feed the wolves, then Twemoji's wolf and bone, then the pack's smiling wolf face and bone" width="660"></p>

Save your Java files as UTF-8, or the emoji turn into other characters when you build.

A pack emoji is drawn only if the player has the pack. If they don't, they see `<wolfpack:happy>` as written. To show it
as written on purpose, such as in a help screen, turn pictures off for that text:

```java
line.setEmojiPictures(false);
```

### Type a shortcode

A **shortcode** is an emoji's name between colons, such as `:wolf:`. In any text box, typing `:` and two letters lists the
emoji whose names match, including pack emoji. Players choose with the arrow keys, take one with Enter or Tab, and close
the list with Escape. The text box here is `260px` wide:

```css
textfield {
    width: 260px;
}
```

<p><img src="../../../../images/css/reference/text/emoji/shortcodes.webp" alt="A text box with :paw typed, and a list under it headed Emoji matching :paw, with paw prints from the standard emoji and from the Wolf Pack" width="520"></p>

Typing the closing colon turns the shortcode into the emoji at once. Here a player typed `Good boy :happy: have a :bone:`.
`:happy:` is the pack's wolf. `:bone:` became 🦴, because the standard names, which are Discord's, win over a pack's:

<p><img src="../../../../images/css/reference/text/emoji/typed.webp" alt="A text box reading Good boy, then the pack's smiling wolf face, then have a, then Twemoji's bone" width="660"></p>

- Add a skin tone with a second shortcode, such as `:thumbsup::skin-tone-3:`.
- A shortcode starts at the start of the text, or after a space or punctuation other than `:`. So `12:30` opens nothing.
- Only typing turns a shortcode into an emoji. A pasted `:wolf:` stays as it is.
- If two packs share a name, the second is `name~1`.

The code editor takes shortcodes too: anywhere in plain text, but only inside comments in code.

### Pick one from the emoji picker

The **emoji picker** shows every emoji to browse. Players open it with **Ctrl+E** (**Cmd+E** on a Mac), or with
**Emoji…** in a text box's right-click menu. For a chat box, you can also give the text box a button:

```java
textField.setEmojiButton(true);
```

<p><img src="../../../../images/css/reference/text/emoji/picker.webp" alt="A text box with a grinning face button at its right end, and the emoji picker open below it: a search box and a skin tone button at the top, a column of category icons down the left, headings Frequently Used, Wolf Pack and People with their emoji, and the name of one emoji at the bottom" width="640"></p>

- **Click an emoji** to type it where the cursor is.
- **The icons down the left** jump to a category. Packs sit above the standard categories. Clicking a heading folds its
  category.
- **The footer** names the emoji under the pointer, and says which pack a pack emoji is from.
- **Search** by typing, then press Enter to take the first result:

<p><img src="../../../../images/css/reference/text/emoji/search.webp" alt="The emoji picker with paw typed in its search box, showing only the emoji whose names match" width="640"></p>

- **The skin tone button**, beside the search box, sets the tone for people and hands, here and in shortcodes:

<p><img src="../../../../images/css/reference/text/emoji/tones.webp" alt="The emoji picker's skin tone button pressed, with the skin tones to choose from" width="640"></p>

- **Right-click an emoji** to add it to **Favourites**, or to copy it.

The picker remembers each player's favourites, their most used emoji and their skin tone.

### Turn typing off

A search box may need `:` to mean something else. Turn shortcodes and the picker off for that box:

```java
search.setEmojiShortcodes(false);
```

---

## Where to find emoji

- **To use a standard emoji in your code,** copy the character from [Emojipedia](https://emojipedia.org/), or type it with
  your computer's emoji window: **Windows key + .** on Windows, **Ctrl+Cmd+Space** on a Mac.
- **To find a shortcode,** hover the emoji in the picker, and its footer shows the name.
- **For art to put in a pack,** draw your own, or start from a free set. [Twemoji's pictures](https://github.com/jdecked/twemoji)
  are licensed [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/): credit them. [OpenMoji](https://openmoji.org/)'s
  are [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/): credit them, and share what you change under the
  same licence. Don't ship art you haven't been allowed to use.

---

## Make a pack

A pack is one folder. Here's the whole of the example pack, which you can
[copy from the repository](../../../../tools/studio/assets/wolfpack/ui/emoji/):

<p><img src="../../../../images/css/reference/text/emoji/files.webp" alt="The pack's files as cards: pack.yaml, icon.png with the smiling wolf face, bone.png, happy.png, howl.png, paw.png and wag.gif, each with its picture" width="660"></p>

```yaml
# pack.yaml
_v: 1
name: Wolf Pack
```

- **Each picture file is one emoji,** named for the file: `happy.png` is `:happy:`. A name is 2 to 32 letters, digits and
  `_`. Spaces and `-` become `_`.
- **`pack.yaml` is optional.** `name` is the heading in the picker. Without it, the heading is the pack's namespace.
- **`icon.png` is the pack's icon** in the picker. Without it, the first emoji is used.
- **`wag.gif` moves** because it's an animated GIF. Animated PNG and WebP files work the same way.

Without more in `pack.yaml`, the emoji are in the order of their file names. To set the order, or to use files in other
folders, list them all:

```yaml
# pack.yaml
_v: 1
name: Wolf Pack
icon: art/badge.png
emoji:
  happy: art/happy.png
  howl: art/howl_03.png
```

With an `emoji` list, only the emoji in it are in the pack.

**Each picture has to fit Discord's limits,** so your art works there too: PNG, APNG, JPEG, GIF or WebP, at most
128×128 pixels and 256 KB. The icon can be bigger, up to 1024×1024, and is shrunk. A pack holds at most 2000 emoji and
64 MB. A picture that doesn't fit is left out, and the log says which and why.

Once a pack is loaded, the picker has a section for it. Here the pointer is on the paw, so the footer names it and its
pack:

<p><img src="../../../../images/css/reference/text/emoji/picker-pack.webp" alt="The emoji picker's Wolf Pack section with its five emoji, the pointer on the paw print, and the footer reading :paw: from Wolf Pack" width="640"></p>

A pack's **namespace** is what goes before the `:` in `<wolfpack:happy>`. Where the folder goes decides it.

### Ship it in a mod

Put the files in `assets/<namespace>/ui/emoji/` in your mod's resources. Nothing needs registering:

```text
src/main/resources/assets/wolfpack/ui/emoji/pack.yaml
src/main/resources/assets/wolfpack/ui/emoji/happy.png
...
```

A resource pack can't add emoji.

### Install it as a player

Players don't need a mod for a pack. Zip the files, so `happy.png` is at the top of the zip, and drop `wolfpack.zip`
into `crystalgraphics/emoji/` in the game folder. A folder works too. The zip or folder's name is the namespace.

The pack appears straight away, with no restart. Changing or removing it does too. Two packs can't have the same
namespace.

### Use it on a server

**A server can't send its emoji to players yet.** For everyone on a server to see a pack's emoji, each player needs the
pack: ship it in a mod that the server's players install, or add the zip to a modpack's `crystalgraphics/emoji/` folder.
A player without it sees `<wolfpack:happy>` as written.

---

## What effects do to emoji

[Text effects](effects.md) change letters, and some change emoji too:

```css
.title {
    color: #f8fafc;
    font-size: 40px;
    font-weight: bold;
    stroke-width: 6px;
    stroke-align: outset;
    stroke-color: #7c3aed;
    text-shadow: 0 6px 4px black;
}
```

<p><img src="../../../../images/css/reference/text/emoji/effects.webp" alt="The word Wolves with a wolf emoji and the pack's wolf face, twice. Plain, and with a purple outline and a shadow, where only the letters are outlined, and the shadow is under the letters and both emoji" width="660"></p>

- **Emoji keep their own colours,** so [color](effects.md#color) doesn't change them. A gradient
  [fill-image](effects.md#fill-image) tints them.
- **They get no outline, bevel or satin,** whether they're standard or from a pack.
- **Shadows and glows are drawn under them** as under the letters.

---

## The properties

| Property | What it does |
|---|---|
| [font-variant-emoji](#font-variant-emoji) | draws characters such as ❤ as symbols or as emoji |
| [font-palette](#font-palette) | picks which colours a colour font uses |
| [@font-palette-values](#font-palette-values) | makes colours of your own for a colour font |

---

### font-variant-emoji

Some characters have two looks. `❤` can be a **plain symbol**, one flat shape in the text's colour, like a letter. Or it
can be a **colour emoji**, a small picture with colours of its own. `font-variant-emoji` chooses which look you get.

Here's every value on six characters. Look at the last two rows: `unicode` leaves the first three plain, because those
characters were symbols before emoji existed, and draws the last three in colour:

<p><img src="../../../../images/css/reference/text/emoji/variant-values.webp" alt="A grid of six characters, a heart, scissors, a warning sign, a lightning bolt, a cup of coffee and a wolf, under four values. normal and text draw all six as flat white symbols. emoji draws all six in colour. unicode draws the heart, scissors and warning sign flat, and the lightning, coffee and wolf in colour" width="660"></p>

**Why you'd want the plain look:** a plain symbol is a letter, so every [text effect](effects.md) works on it: gradient,
picture and [material](../images/image-values.md#material) fills, outlines, glows, and the [bevels](effects-2.md#bevel) of part 2. One
character becomes an icon in whatever style your UI has, with no picture file.

Here are five styles on plain symbols:

<p><img src="../../../../images/css/reference/text/emoji/variant-effects.webp" alt="Seven characters, a crying face, a flame, a broken heart, a skull, a flexed arm, a wolf and a heart, as plain symbols in five rows: gold with a dark outline; white lines in a bright pink glow; glowing bevelled fire; bevelled blue to gold; and a gold-rimmed jewel pattern" width="660"></p>

Every row starts with the same two lines, then adds its own:

```css
.icons {
    font-family: "IBM Plex Sans", "Segoe UI Symbol", "Twemoji";
    font-variant-emoji: text;
}

.gold {
    fill-image: linear-gradient(#fff8d0, #ffd54a 45%, #a86f08 52%, #ffe28a);
    stroke: #3a2400;
    stroke-width: 3px;
    stroke-align: outset;
    text-shadow: 0 3px 0 #7a5200, 0 6px 6px black;
}

.neon {
    fill-color: transparent;
    stroke: white;
    stroke-width: 1.5px;
    stroke-align: center;
    text-shadow: 0 0 0 7px distance-gradient(#ff2bd6, #ff2bd600);
}

.fire {
    fill-image: material(mymod:fire-text);
    bevel: inner 4px chisel 250%;
    text-shadow: 0 0 12px 3px #ff6000 plus-lighter;
}

.prism {
    fill-image: linear-gradient(90deg, #00f0ff, #7a00ff, #ff007a, #ffd000);
    bevel: inner 5px 250%;
    stroke: #14161b;
    stroke-width: 2px;
    stroke-align: outset;
}

.jewels {
    fill-image: pattern(url("mymod:textures/gui/jewels.png"), 0.4);
    stroke: #d8b050;
    stroke-width: 3px;
    stroke-align: outset;
    bevel: stroke 3px 300%;
}
```

**Colour emoji take effects too, but not all of them.** Twemoji's emoji are drawn from shapes, so they stay sharp at any
size, and they take:

- **fills:** a gradient, picture or material is mixed with their own colours;
- **shadows and glows:** every kind of [text-shadow](effects.md#text-shadow), including materials and patterns.

They take **no outline, bevel or satin**. Each emoji is a stack of shapes, one per colour, so those effects would draw
every shape's edges across the picture.

Here are the same styles on the colour emoji, and two more glows:

<p><img src="../../../../images/css/reference/text/emoji/emoji-effects.webp" alt="The same seven as colour emoji in seven rows: gold tinted with a deep shadow; their own colours in a pink halo; tinted by fire with an orange glow; tinted by a rainbow gradient; covered in a jewel pattern; their own colours in a crackling blue and pink aura; and with pictures of Mario around them" width="660"></p>

```css
.emoji-aura {
    text-shadow: 0 0 10px 8px material(mymod:aura-picture);
}

.emoji-mario {
    text-shadow: 0 0 0 7px pattern(url("mymod:textures/gui/mario.png"), 0.15);
}

.emoji-neon {
    text-shadow: 0 0 0 7px distance-gradient(#ff2bd6, #ff2bd600);
}
```

Don't give emoji a see-through fill, such as `fill-color: transparent`. The fill is mixed with their colours, so they
disappear.

**A plain look has to come from a font that has one.** CrystalGUI's own fonts have none, so name one in
[font-family](fonts.md#font-family), such as `"Segoe UI Symbol"` on Windows or `"Apple Symbols"` on a Mac, before
`"Twemoji"`. Without one, every value draws the colour emoji.

**Values**

| Value | What it draws | Try |
|---|---|---|
| `normal` | the look of the first font in `font-family` that has the character | `font-variant-emoji: normal` |
| `text` | the plain symbol | `font-variant-emoji: text` |
| `emoji` | the colour emoji | `font-variant-emoji: emoji` |
| `unicode` | each character's standard look: older symbols such as ❤ plain, newer ones such as 🐺 in colour | `font-variant-emoji: unicode` |

**How it combines:** a character can carry its own choice, as an invisible character after it: `U+FE0F` for colour,
`U+FE0E` for plain. That wins over this property. Many emoji you copy already have `U+FE0F`.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### font-palette

Recolours colour emoji. Each emoji is built from flat shapes, and each shape takes its colour from the font's list of
colours, called its **palette**. `font-palette` chooses which palette the text uses, so the same character can come out
in different colours.

**You make the palettes** with [@font-palette-values](#font-palette-values), then pick one by name. The property is
inherited, so setting it on a container recolours every emoji inside. That suits team colours:

<p><img src="../../../../images/css/reference/text/emoji/palette-teams.webp" alt="Three cards, each with a shield and a heart: Blue team in blues, Red team in two reds, and Green team in two greens" width="660"></p>

```css
@font-palette-values --red-team {
    font-family: "Twemoji";
    override-colors: 301 #f87171, 178 #991b1b, 792 #f87171;
}

.red-team {
    font-palette: --red-team;
}
```

It also gives you variants of one character without drawing anything, such as a different wolf for each biome:

<p><img src="../../../../images/css/reference/text/emoji/palette-wolves.webp" alt="The same wolf emoji four times: in its usual greys, in icy blues, in oranges, and in dark greys with red eyes and nose" width="660"></p>

```css
@font-palette-values --frost {
    font-family: "Twemoji";
    override-colors: 350 #60a5fa, 690 #dbeafe, 200 #1e3a8a;
}

.snow-wolf {
    font-palette: --frost;
}
```

**Whole themes** recolour every emoji at once. Each row below is the same text with a different palette and its own
[text-shadow](effects.md#text-shadow), since emoji take shadows and glows:

<p><img src="../../../../images/css/reference/text/emoji/palette-themes.webp" alt="The same seven emoji in six rows: in their own colours, in icy blues with a blue glow, in oranges with a hot glow, in greens with a lime halo, in golds with a deep shadow, and in greys like stone" width="660"></p>

```css
.frost-row {
    font-palette: --frost;
    text-shadow: 0 0 8px 3px #38bdf8;
}

.toxic-row {
    font-palette: --toxic;
    text-shadow: 0 0 0 6px distance-gradient(#8aff3a, #8aff3a00);
}
```

A theme like these changes many colour numbers, so [a script writes the rule for you](#make-a-whole-theme).

**Values**

| Value | What it picks | Try |
|---|---|---|
| `normal` | the font's own colours | `font-palette: normal` |
| `light` | the font's palette for light backgrounds | `font-palette: light` |
| `dark` | the font's palette for dark backgrounds | `font-palette: dark` |
| a name that starts with `--` | the palette you made with [@font-palette-values](#font-palette-values) | `font-palette: --frost` |

**`light` and `dark` change nothing in Twemoji,** which has only one palette. They're for fonts that come with more.

**How it combines:** it changes only colour fonts, so letters keep their [color](effects.md#color). Pack emoji are
pictures, so no palette changes them. A name with no rule for the element's font draws the normal colours.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### @font-palette-values

Makes a palette. You start from the font's colours and replace the ones you want, each by its **number** in the font's
list:

```css
@font-palette-values --frost {
    font-family: "Twemoji";
    override-colors: 350 #60a5fa, 690 #dbeafe, 200 #1e3a8a;
}

.snow-wolf {
    font-palette: --frost;
}
```

The wolf has three colours, so three numbers cover it. Here each one is changed to pink on its own, to show what it
paints: `350` the fur, `690` the face, and `200` the eyes and nose:

<p><img src="../../../../images/css/reference/text/emoji/numbers.webp" alt="The wolf emoji four times: as it is; with its fur pink, captioned 350; with its face pink, captioned 690; and with its eyes and nose pink, captioned 200" width="660"></p>

**A number belongs to the whole font, not to one emoji.** Every emoji that uses colour `792`, Twemoji's red, changes
with it, down to the small jewels on the crown:

<p><img src="../../../../images/css/reference/text/emoji/shared.webp" alt="A heart, a broken heart, an apple and a crown, twice. In the first row the heart, broken heart, apple and the crown's side jewels are red. In the second, with colour 792 replaced, all of them are blue" width="660"></p>

That's why a palette goes on the element that needs it, not on your whole app.

**To find an emoji's numbers,** run this with Python after `pip install fonttools`. `Twemoji.ttf` is inside the
CrystalGraphics jar, in `assets/crystalgraphics/ui/fonts/emoji/`:

```python
# python colours.py Twemoji.ttf 🐺
import sys
from fontTools.ttLib import TTFont

font = TTFont(sys.argv[1])
palette = font["CPAL"].palettes[0]
glyph = font.getBestCmap()[ord(sys.argv[2][0])]
for number in dict.fromkeys(layer.colorID for layer in font["COLR"].ColorLayers[glyph]):
    colour = palette[number]
    print(number, f"#{colour.red:02x}{colour.green:02x}{colour.blue:02x}")
```

For the wolf, it prints each number with the colour it has now:

```text
350 #66757f
690 #ccd6dd
200 #292f33
```

#### Make a whole theme

This second script takes your emoji and three colours, for dark, middle and light. It replaces each colour the emoji use
with the one of the same brightness, so the shading survives, and prints the line for your rule:

```python
# python theme.py Twemoji.ttf "😭🔥💔💀💪🐺❤" "#0b2a6f" "#38a8f0" "#f0fbff"
import sys
from fontTools.ttLib import TTFont

font = TTFont(sys.argv[1])
palette = font["CPAL"].palettes[0]
glyphs, layers = font.getBestCmap(), font["COLR"].ColorLayers
dark, middle, light = ([int(c[i:i + 2], 16) for i in (1, 3, 5)] for c in sys.argv[3:6])

changes = {}
for emoji in sys.argv[2]:
    for layer in layers.get(glyphs.get(ord(emoji)), []):
        old = palette[layer.colorID]
        brightness = (0.299 * old.red + 0.587 * old.green + 0.114 * old.blue) / 255
        low, high, t = (dark, middle, brightness * 2) if brightness < 0.5 else (middle, light, brightness * 2 - 1)
        changes[layer.colorID] = "#" + "".join(f"{round(a + (b - a) * t):02x}" for a, b in zip(low, high))
print("override-colors:", ", ".join(f"{number} {colour}" for number, colour in changes.items()) + ";")
```

Here it is run for the seven emoji above, in a dark blue, a sky blue and an ice white:

```text
python theme.py Twemoji.ttf "😭🔥💔💀💪🐺❤" "#0b2a6f" "#38a8f0" "#f0fbff"
```

It prints one line. Paste it into your rule, and use the palette:

```css
@font-palette-values --frost {
    font-family: "Twemoji";
    override-colors:
        1089 #a8daf9, 346 #2470b7, 317 #62bbf3, 853 #42adf1, 941 #65bcf4,
        792 #2f8ed5, 690 #b2dffa, 200 #1b579d, 915 #72c2f5, 1113 #b8e2fa,
        350 #339ae2;
}

.frost-row {
    font-palette: --frost;
}
```

<p><img src="../../../../images/css/reference/text/emoji/theme-output.webp" alt="Three swatches, a dark blue, a sky blue and an ice white. Under them the seven emoji in their own colours, captioned before, and the same seven in shades of those three blues, captioned after" width="660"></p>

**What goes in it:** the lines inside the rule look like properties, but they describe the palette.

- `font-family` names the font the palette is for. Without it, the rule is skipped, with a warning in the log.
- `override-colors` lists the colours to replace, each as its number and its new colour, with commas between them.
- `base-palette` chooses the palette you start from: `light`, `dark` or its number. Twemoji has only palette `0`.

**How it combines:** if two rules have the same name for the same font, the later one is used.

**Default:** none · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment
