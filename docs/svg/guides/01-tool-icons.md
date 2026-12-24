---
title: "Tool icons: play, pause, search, copy and delete"
description: Draw five small icons that stay sharp at any size, and put them to work in a voice notes app.
sidebar_position: 1
kind: task
---

# Tool icons: play, pause, search, copy and delete

<!-- remake: python tools/studio/studio.py take svg/guides/01-tool-icons -->

A **tool icon** is a small, plain drawing on a button, in place of a word. You'll draw five of them, and they'll run this app:

<p><img src="../../../images/svg/guides/01-tool-icons/used.webp" alt="A clip of an app with four voice notes. The pointer presses the round play button beside Chorus idea, slower, and it turns orange with two bars on it. Then the pointer presses the copy icon, and Chorus idea, slower 2 appears below. Then it presses the bin beside that one, and it's gone" width="760"></p>

You'd want them wherever the same few buttons come back again and again: a toolbar, a list, a player. A word such as *Delete* on every row would drown the
names that people are looking for. A bin doesn't.

The five go from two rectangles to a whole bin, and nothing here is harder than a short path:

<p><img src="../../../images/svg/guides/01-tool-icons/five.webp" alt="The five icons, big, on squared paper: pause, play, search, copy and delete. All of them are made of thin white lines with round ends" width="880"></p>

They look like the ones that CrystalGUI's own windows use, so they'll sit well beside them.

---

## What you need

- **[Introduction to SVG](../introduction/01-introduction-to-svg.md), as far as [Lesson 6: Round lines](../introduction/06-round-lines.md).** You'll use
  rectangles, circles, and the path letters `M`, `L`, `H`, `V` and `A`.
- **A fresh copy of [this guide's mod](../../../examples/svg/guides/01-tool-icons/),** open in the game. Copy the whole folder to a new place, start the game
  from there, and open *Voice Notes* from the launcher.
- **This folder, open in your editor:** `src/main/resources/assets/wolfquest/ui/icons`. It has five files, one for each icon.

*Voice Notes* works already. You can play, copy and delete. But you can't see what to press, because all five files are empty:

<p><img src="../../../images/svg/guides/01-tool-icons/start.webp" alt="The Voice Notes window. On the left are four notes with no icons, only a round empty button beside each. On the right are five sheets of squared paper with nothing on them" width="760"></p>

**The sheets on the right are for you, while you draw.** They show each icon eight times as big, on paper with 16 squares across and 16 down. Whatever you save
appears on its sheet and on its buttons at once.

---

## One pen for all five

Icons look like a set when somebody drew them all with the same pen. So the pen comes first. Every one of the five files starts with this, and it's in yours
already:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16" fill="none" stroke="currentColor"
    stroke-linecap="round" stroke-linejoin="round">
```

It's on the first tag, so **every shape inside gets it**, and you don't have to write it again:

| Part | What it decides |
|---|---|
| `viewBox="0 0 16 16"` | the paper: 16 squares across, and 16 down |
| `fill="none"` | shapes are empty. You only see their outline |
| `stroke="currentColor"` | the line has the colour of the text on that button, so your CSS can change it |
| `stroke-linecap="round"` | lines end round |
| `stroke-linejoin="round"` | corners are round too |

Nothing says how thick the line is, so it's `1`: one square.

### Why so many numbers end in .5

You're about to write `2.5` and `3.5` a lot. Here's why. A line has a middle, and it's half a square wide on each side of it. **Put its middle in the middle of a
square, and it fills that square exactly.** Put it on the edge between two squares, and it covers half of each:

<p><img src="../../../images/svg/guides/01-tool-icons/half.webp" alt="Two upright lines on squared paper, and beside each one the same line as the screen shows it, enlarged. The line at 4.5 fills one column of squares, and on the screen it's one sharp white column. The line at 4 covers half of two columns, and on the screen it's two grey columns" width="720"></p>

On a screen at 100%, each square of a `16px` icon is one dot. A dot can't be half white, so it goes grey, and the icon looks smudged. So straight lines go on the halves.

Plenty of computers make everything bigger, though. At 200%, a square is two dots wide, and a line is sharp in both places. At 150%, it's a dot and a half, so any thin line is a little soft, whatever you do. **The halves are as good
or better on every screen,** so use them and don't think about it again.

---

## Pause

Two bars, side by side. Put this in `pause.svg`, between its two tags:

```xml
  <rect x="3.5" y="2.5" width="3" height="11" rx="0.5"/>
  <rect x="9.5" y="2.5" width="3" height="11" rx="0.5"/>
```

<p><img src="../../../images/svg/guides/01-tool-icons/pause.webp" alt="Two sheets of squared paper. On the first is one upright bar, on the left. On the second there's another beside it, the same size" width="440"></p>

`rx="0.5"` takes the sharp point off each corner. The only number to work out is the second `x`, and it's a mirror. The first bar starts `3.5` from the left, so the second
has to end `3.5` from the right, at `12.5`. It's `3` wide, so it starts at `9.5`.

**You should see:** two bars on the first sheet of paper. Press the round button beside a note, and they're on that button too.

**If you don't:** open the file again, and look for the `/>` at the end of each line. While a file has a mistake in it, CrystalGUI keeps showing the last drawing it could
read.

> **Change it:** delete the second bar, and make the first one `x="2.5" width="11"`. That's **stop**.

---

## Play

A triangle. In `play.svg`:

```xml
  <path d="M4.5 2.5 L14 8 L4.5 13.5 Z"/>
```

The pen starts at the top left, goes to the tip, comes back to the bottom left, and `Z` closes it. The tip is at `8`, halfway down.

Save it, and look at the sheet. A big empty triangle looks unfinished, doesn't it? So give it a faint tint:

```xml
  <path d="M4.5 2.5 L14 8 L4.5 13.5 Z" fill="currentColor" fill-opacity="0.15"/>
```

`fill="currentColor"` is only on this shape, and it wins over the `fill="none"` at the top. By itself, it would fill the whole triangle with solid white. `fill-opacity="0.15"` lets only 15 percent of that through.

<p><img src="../../../images/svg/guides/01-tool-icons/play.webp" alt="Three sheets. First, an empty triangle that points right. Then the same triangle with a faint grey inside. Then two triangles, one in the middle of its paper and one moved a little to the right, with a dashed line down the middle of the paper" width="660"></p>

**Why isn't it in the middle?** It has `4.5` squares on its left and `2` on its right. But a triangle is heavy at one end. Put it exactly in the middle, as in the last picture,
and it looks as if it's slipped to the left. So nudge it towards its tip until it looks right. Your eye is the judge, and not the numbers.

**You should see:** a triangle on every note, and it turns into your two bars when you press it.

> **Change it:** make the tip end at `11`, and add a bar after it: `<path d="M13.5 2.5 V13.5"/>`. That's **next**.

---

## Search

A circle and a handle. In `search.svg`:

```xml
  <circle cx="7" cy="7" r="4.5"/>
  <path d="M10.2 10.2 L13.5 13.5"/>
```

<p><img src="../../../images/svg/guides/01-tool-icons/search.webp" alt="Two sheets. On the first is a circle, up and to the left of the middle. On the second, a short slanted line goes from the circle's edge to the lower right corner" width="440"></p>

The glass isn't in the middle of the paper. It's up and to the left, so that there's room for the handle, and the two *together* are in the middle.

**Where does `10.2` come from?** The handle starts on the circle's edge, straight down the slant from its middle. That's `4.5` away along the slant, which is about `3.2` across and
`3.2` down. `7` and `3.2` make `10.2`. You can also find it by trying: at `10` the line pokes into the glass, and at `11` there's a gap.

**You should see:** a magnifying glass on its sheet, and a small one in the search bar at the top. Type `soup` beside it, to find Grandma's.

> **Change it:** put a small plus inside the glass, `<path d="M7.5 5.5 V9.5 M5.5 7.5 H9.5"/>`. It needs a middle that ends in `.5`, so make the circle `cx="7.5" cy="7.5" r="5"`, and start the handle at `11 11`. That's **zoom in**.

---

## Copy

Two sheets of paper, one behind the other. In `copy.svg`:

```xml
  <rect x="2.5" y="4.5" width="9" height="10" rx="1.5"/>
  <path d="M5.5 1.5 H12 A2.5 2.5 0 0 1 14.5 4 V11.5"/>
  <path d="M5.5 7.5 H8.5 M5.5 9.5 H8.5 M5.5 11.5 H8.5"/>
```

<p><img src="../../../images/svg/guides/01-tool-icons/copy.webp" alt="Three sheets. On the first is a page with round corners. On the second, a line behind it goes along its top, round the corner and down its right side. On the third, the page has three short lines of writing" width="660"></p>

1. **The front page** is a rectangle.
2. **The back page is only the part that shows.** The front one hides the rest, so don't draw it. The pen goes along the top, `A` takes it round the corner, and `V` brings it down the
   side. The corner starts at `12 1.5` and ends at `14.5 4`: that's `2.5` across and `2.5` down, so its radius is `2.5`.
3. **The writing** is three short lines in one path. Each `M` lifts the pen and starts the next one.

The two pages never touch. There are `2` empty squares between them, and that gap is what tells people there are two. In a small icon, the empty parts do as much work as the lines.

**You should see:** two pages on their sheet, and on the right of every note. Press them, and the note has a copy.

**If you don't:** if the corner bulges the wrong way, look at the `1` before `14.5`. It's the switch that says which way round `A` goes.

> **Change it:** take the back page out, make the rectangle `x="3.5" y="2.5" width="9" height="12"`, and add a clip on top: `<path d="M6.5 1.5 H9.5 V3.5 H6.5 Z"/>`. Move the writing up by one, and right by one, so that it's in the middle of the page again. That's **paste**.

---

## Delete

A bin, and the only one with four parts. Take them one at a time, and save after each. In `delete.svg`, start with the lid:

```xml
  <path d="M2.5 3.5 H13.5 V5.5 H2.5 Z"/>
```

Then its handle, which is a line that goes up, round, along, round and down:

```xml
  <path d="M5.5 3.5 V3 A1.5 1.5 0 0 1 7 1.5 H9 A1.5 1.5 0 0 1 10.5 3 V3.5"/>
```

The bin itself is the same idea, upside down and bigger. It hangs from the lid, so it has no top:

```xml
  <path d="M3.5 5.5 V13 A1.5 1.5 0 0 0 5 14.5 H11 A1.5 1.5 0 0 0 12.5 13 V5.5"/>
```

And last, two bars down its front:

```xml
  <path d="M6.5 7.5 V11.5 M9.5 7.5 V11.5"/>
```

<p><img src="../../../images/svg/guides/01-tool-icons/delete.webp" alt="Four sheets. On the first is a flat lid. On the second, the lid has a small round handle. On the third, a bin with round corners hangs from the lid. On the fourth, the bin has two upright bars on its front" width="880"></p>

**Compare the two `A`s.** The handle's corners have `0 0 1` in them, and the bin's have `0 0 0`. The last number is the way round: `1` goes the way a clock's hands do, and `0` goes the other way.
The handle turns right at each corner. Going down the left side of the bin and along its bottom, you turn left.

**You should see:** a bin at the end of every note. Point at it, and it goes red. Press it, and the note's gone.

**If you don't:** if a corner looks bitten off, one of the last numbers in its `A` is wrong. A corner of `1.5` has to end `1.5` further across *and* `1.5` further down, or up.

> **Change it:** take the two bars out, and put a cross there: `<path d="M6.5 8.5 L9.5 11.5 M9.5 8.5 L6.5 11.5"/>`. That's **delete for good**.

Here are all five changes:

<p><img src="../../../images/svg/guides/01-tool-icons/changes.webp" alt="Five more icons on squared paper: a square for stop, a triangle and a bar for next, a magnifying glass with a plus in it for zoom in, a clipboard for paste, and a bin with a cross on it for delete for good" width="880"></p>

---

## Three more to draw by yourself

Nearly every app needs these as well: a house for *home*, a person for *account*, and an arrow for *back*. Each is two or three shapes that you've drawn already.

<p><img src="../../../images/svg/guides/01-tool-icons/everyday.webp" alt="Three icons on squared paper. A house with a roof that sticks out on both sides, two walls, a floor and a door. A person: a round head over shoulders with round corners. An arrow that points left" width="660"></p>

**Read the numbers off the squares, and try one before you open the code.** To see it while you draw, borrow `pause.svg`: its sheet is the first one. When you like it, save it under a name of its own, such as `home.svg`, and put the two bars back.

- **The house** is a roof, a wall that goes down, along and up, and a door that does the same.
- **The person** is a circle, and the handle of your bin's lid, only wider.
- **The arrow** is one line, and one corner.

Yours don't have to match these. If they look right, they are right.

<details>
<summary>The code of these three</summary>

**The house**

```xml
  <path d="M1.5 8 L8 2 L14.5 8"/>
  <path d="M3.5 6.5 V13.5 H12.5 V6.5"/>
  <path d="M6.5 13.5 V9.5 H9.5 V13.5"/>
```

**The person**

```xml
  <circle cx="8" cy="5" r="2.5"/>
  <path d="M2.5 14.5 V13 A2.5 2.5 0 0 1 5 10.5 H11 A2.5 2.5 0 0 1 13.5 13 V14.5"/>
```

**The arrow**

```xml
  <path d="M13.5 7.5 H2.5"/>
  <path d="M7 3 L2.5 7.5 L7 12"/>
```

</details>

---

## Use them in your own app

An icon needs one line of CSS. This is how *Voice Notes* gives each button its own:

```css
.play { overlay: icon("wolfquest:play"); }
.copy { overlay: icon("wolfquest:copy"); }
.delete { overlay: icon("wolfquest:delete"); }
```

`icon("wolfquest:play")` finds `assets/wolfquest/ui/icons/play.svg`. [overlay](../../css/reference/images/overlays.md#overlay) draws it on top of the button, and the button has a class with the same name:

```java
private static Button tool(String icon, String does, Runnable action) {
    Button button = new Button();
    button.addClass("tool");
    button.addClass(icon);
    Tooltip.attach(button, does);
    button.onPressed.connect(action::run);
    return button;
}
```

It takes the icon's name, the words for the tooltip, and what to do when somebody presses it. That last one is the `Runnable`: a piece of Java that's kept for later, and `action::run` runs it. So a new button
is one line: `tool("copy", "Copy", () -> page.copy(this))`.

**Don't leave the tooltip out.** An icon has no words, and some people won't know what yours means.

### Turn play into pause

The Java adds the class `playing` to a note when it starts, and takes it away when it stops. One rule does the rest:

```css
.playing .play { overlay: icon("wolfquest:pause"); }
```

*Inside a note that's playing, the play button has the pause icon.* The Java never mentions an icon.

### Choose its size and its colour

```css
.tool {
    width: 32px;
    height: 32px;
    padding: 8px;
    color: #9aa3b5;
    overlay-origin: content-box;
}

.tool:hover {
    color: white;
}
```

- **The colour is `color`,** as if the icon were a word. That's what `currentColor` in the file is for.
- **The size is what's left inside the padding,** because of [overlay-origin: content-box](../../css/reference/images/overlays.md#overlay-origin). `32px` with `8px` on each side leaves `16px`.
- **`16px` is the size it was drawn for:** one square for each `px`. It's just as good at `32px` and `48px`, where each square is two or three. At `20px`, a square is one and a quarter, and the lines go a little soft.

All of it is in the [finished mod](../../../examples/svg/guides/01-tool-icons-finished/), beside the one you copied.

---

## More icons like these

You can read all of these now. They come with CrystalGUI, and they're drawn on the same paper, with the same pen:

<p><img src="../../../images/svg/guides/01-tool-icons/more.webp" alt="Twelve more icons with their names: actions/add, actions/close, actions/edit, actions/save, actions/filter, actions/link, actions/loop, actions/refresh, actions/show, actions/cut, actions/more and meshes/cube" width="880"></p>

Use one by its name, as in `overlay: icon("crystalgui:actions/save")`, or open [its file](../../../core/src/main/resources/assets/crystalgui/ui/icons/actions/save.svg) to see how it's made.
[CrystalGUI's icons](../../css/reference/images/icons.md) has a picture of all 185.

**Before you draw a new one,** look there first. Then draw it big, on squared paper, with a real pencil if you have one. Ask what's the *least* that still says what it is: a bin needs a lid, and it doesn't need a dent.

---

## If it looks wrong

| What you see | What to look for |
|---|---|
| **nothing on the button, and nothing on its sheet** | the file's name. It has to be the word after the colon, in lowercase: `copy.svg` for `icon("wolfquest:copy")` |
| **a solid blob** | `fill="none"` is missing from the first tag, so every shape is filled |
| **lines that look grey, or thicker than the others** | a number that should end in `.5` |
| **one side cut off** | a line on `0` or `16`. Half of it is off the paper. Keep to between `0.5` and `15.5` |
| **always black, whatever the CSS says** | a colour in the file, such as `stroke="black"`. Write `currentColor` |
| **always white, on a `background`** | a [background](../../css/reference/images/backgrounds.md#background) doesn't use the text's colour. Use `overlay` |

---

## Next

These five are all lines. [Page 2: Status icons: tick, error, info, warning and a bell](02-status-icons.md) turns that round: solid shapes in colour, with a white mark on them, so people know what happened before they've read a word.
