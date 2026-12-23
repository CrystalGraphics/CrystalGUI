---
title: "SVG and CSS: who decides what"
description: Give one drawing four different looks with your stylesheet, and learn what belongs in the drawing, what belongs in the CSS, and why.
sidebar_position: 2
kind: lesson
---

# SVG and CSS: who decides what

<!-- remake: python tools/studio/studio.py take svg/core/01-svg-and-css -->

You've coloured shapes in two different places now. For most of your potion, you wrote the colours in the drawing, such as
`fill="purple"`. Then you put it on your quest panel, and wrote more of them in the stylesheet. Both worked. So where should the next one
go?

There's a good answer, and once you know it, one small drawing can do a lot of work. This is the same flame four times:

<p><img src="../../../images/svg/core/01-svg-and-css/states.webp" alt="Four square buttons with a flame on them. Ready is dark, with an orange flame. Pointed at is lighter, and the inside of the flame is white. Chosen is a white button, with a flame that goes from yellow to red. Switched off is grey and faint" width="880"></p>

There's one flame in one file. The stylesheet makes the other three. At the end, you'll have a whole row of them:

<p><img src="../../../images/svg/core/01-svg-and-css/finished.webp" alt="A clip of six icon buttons in a row: a flame, a drop, a bolt, a leaf, a sun and a moon. A pointer moves along them, and each one lights up. When one is clicked, it turns white" width="640"></p>

**Get ready to:**

- colour one drawing from two places, and find out which one wins
- make a button that lights up, gets chosen and switches off
- find what only CSS can do, and what only the drawing can
- learn what to write on a shape instead of `background` and `border`

There are five parts, and each one ends with something that works: [who wins](#who-wins), [what only CSS can do](#what-only-css-can-do),
[what only the drawing can do](#what-only-the-drawing-can-do), [a shape isn't a panel](#a-shape-isnt-a-panel) and
[make the whole row](#make-the-whole-row).

---

## Where you'd use it

Anywhere there's something to press. **An icon with a few looks** is a tool in an editor, a *like* button, an ability, an entry in a menu,
a *play* button or a switch:

<p><img src="../../../images/svg/core/01-svg-and-css/uses.webp" alt="Six small pieces of UI: a strip of tools over a picture, with the brush chosen. A post with a red heart, 128 likes. Four abilities, with one waiting for 4 seconds. A menu with Inventory chosen. A music player with a big play button. Two switches, one with a sun and one with a moon" width="866"></p>

---

## Who does what

Think of a colouring book. The page comes with its shapes printed on it: here's a flame, and here's a smaller flame inside it. Then you
choose the crayons. Two people can colour the same page and get two very different flames, and nobody has to draw it again.

An SVG and a stylesheet share the work in the same way:

- **The SVG says what's there:** which shapes, how big they are, where they go, and which one is in front.
- **CSS says how it looks, and how it behaves:** its colours, its glow, and what it does when somebody points at it.

<p><img src="../../../images/svg/core/01-svg-and-css/who.webp" alt="On the left is the flame drawing with its three parts named: main, light and sparks. On the right is a stylesheet with three rules. A line goes from each part to the rule that colours it" width="860"></p>

A colouring book can't tell when you're pointing at it. That's where CSS goes further than crayons, and where we're heading.

---

## What you need

- **[Introduction to SVG](../introduction/01-introduction-to-svg.md), finished.** You'll use classes on shapes, from
  [the lesson that put your potion on the page](../introduction/08-put-it-on-your-page.md).
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/01-svg-and-css/),** open in the game. Copy the whole folder to a new
  place, such as `wolfquest-buttons`, start the game from there, and open *Icon buttons* from the launcher.
- **Two of its files open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui/flame.svg`, the drawing
  - `src/main/resources/assets/wolfquest/ui/styles/buttons.css`, the stylesheet

### What's in the mod

*Icon buttons* opens on one big button with a flame on it, and a checkbox that says *Switched off*:

<p><img src="../../../images/svg/core/01-svg-and-css/start.webp" alt="One big dark button. It has an orange flame on it, with a gold flame inside and three gold sparks. Under it is a checkbox that says Switched off" width="560"></p>

The button is an ordinary `Button`. The Java puts the drawing inside it with `append(...)`, just as it would put in some text. This is the whole
drawing:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <path class="main" fill="darkorange" d="M56 6 C76 26 96 48 96 76 A36 36 0 0 1 24 76 C24 60 36 50 38 30 C50 36 56 46 57 56 C66 42 66 24 56 6 Z"/>
  <path class="light" fill="gold" d="M60 60 C64 74 78 78 78 92 A18 18 0 0 1 42 92 C42 80 54 74 60 60 Z"/>
  <g class="sparks" fill="gold">
    <circle cx="22" cy="38" r="4"/>
    <circle cx="98" cy="32" r="5"/>
    <circle cx="86" cy="14" r="3"/>
  </g>
</svg>
```

There are three things in it, and each one has a class: the big flame is `main`, the small one inside it is `light`, and `sparks` is a group
that holds three little circles. You don't have to follow the numbers in the paths.

Java does two small jobs. When you press the button, it gets the class `chosen`. When you tick the checkbox, the button is disabled. You
can't see either of them yet, because nothing in the stylesheet uses them.

---

## Who wins

### 1. Write the same colour in both places

The small flame is gold, and the drawing says so: `fill="gold"`. Let's say it in the stylesheet as well. Add this rule at the end of
`buttons.css`:

```css
.light {
    fill: gold;
}
```

Put the two beside each other. They do the same job, and only the marks are different:

| | It's written like this | It's called |
|---|---|---|
| in the drawing | `fill="gold"` | an **attribute** |
| in the stylesheet | `fill: gold;` | a **property** |

Save it.

**You should see:** no change at all. That's right: both of them say gold.

**If you don't:** there's nothing to go wrong that you could see yet. Both places say the same, so you can't tell whether your rule works. The next step shows you.

---

### 2. Make them disagree

**Guess first.** The drawing says gold. If the stylesheet says `tomato`, which one do you get?

Change the word in your new rule to `fill: tomato;`, and save.

**You should see:** a red flame inside the orange one. The stylesheet wins.

<p><img src="../../../images/svg/core/01-svg-and-css/wins.webp" alt="The same button, up close. The small flame inside the big one is now red" width="400"></p>

It always does. **An attribute is how a shape looks until the CSS says something else.** Your rule only has a class, which is about as weak as
a selector gets, and it still beats the drawing. ([The whole cascade](../../css/core/06-cascade.md#the-whole-cascade) has every place a value can come
from, in order.)

It works the other way round too. Leave the stylesheet alone, and change `fill="gold"` in the drawing to anything you like. Nothing happens,
because CSS has already decided.

**If you don't:** check that the rule says `.light`, with its dot, and that you've saved `buttons.css`.

Now put both of them back to `gold`.

---

### 3. Take the colours out of the drawing

If the CSS always wins, does the drawing need any colours? Let's find out. In `flame.svg`, delete all three: `fill="darkorange"`, and both of
the `fill="gold"`s. The start of each line now looks like this:

```xml
  <path class="main" d="M56 6 …
  <path class="light" d="M60 60 …
  <g class="sparks">
```

Save it.

**You should see:** a black flame with a small gold one inside it, and black sparks.

<p><img src="../../../images/svg/core/01-svg-and-css/black.webp" alt="Three pictures of the button. In the first, the flame and its sparks are black, and only the small flame is gold. In the second, the big flame is orange. In the third, the sparks are gold as well" width="880"></p>

**Black is the colour of every shape that nobody has coloured.** The small flame kept its gold because your rule still says so. That's the
first picture above. Now you have the crayons, so colour the big one. Add this at the end of `buttons.css`:

```css
.main {
    fill: darkorange;
}
```

That's the second picture. The flame is back, and all of its colour comes from the stylesheet.

**If you don't:** if a shape has disappeared, you've deleted too much. Each line needs its `class` and its `d`, and a `/>` at the end.

---

### 4. Colour three sparks with one rule

There are three circles, and none of them has a class. You could give each of them one. **Before you do, look at what they're in:**

```xml
  <g class="sparks">
    <circle cx="22" cy="38" r="4"/>
    <circle cx="98" cy="32" r="5"/>
    <circle cx="86" cy="14" r="3"/>
  </g>
```

Colour the group instead. Add this:

```css
.sparks {
    fill: gold;
}
```

A group doesn't draw anything itself, so it has nothing to paint. It **passes the colour down** to the shapes inside it, and each circle uses it, because
it doesn't have one of its own. `color` does the same from a panel to its text.
([Pass styles down](../../css/core/07-inheritance.md#pass-styles-down) shows what does this, and what doesn't.)

**You should see:** three gold sparks, as in the third picture above. The button looks just as it did when you started.

**If you don't:** if the sparks are still black, look for a `fill` on one of the circles. Its own colour beats the one that's passed down.

So the same picture can be made in two places. The rest of this lesson is about when only one of them will do.

---

## What only CSS can do

### 5. Light it up

A button should notice when somebody points at it. In the drawing, `fill="gold"` is a fact. There's no way to write *"white, but only
while the pointer's here"*. CSS has a word for that, and you know it: `:hover`. Add these two rules:

```css
.tool:hover {
    background: #3a4250;
}

.tool:hover .light {
    fill: white;
}
```

The first one is for the button. **The second one starts at the button, and ends at a shape:** *while somebody points at `.tool`, find `.light` inside
it, and make it white.* So they can point anywhere on the button, and not only at the little flame.

Save it, and move your pointer on and off the button.

**You should see:** the button gets lighter, and the small flame turns white.

It happens all at once, though. To make it gentle, add one line to the `.light` rule that you wrote in step 1:

```css
.light {
    fill: gold;
    transition: fill 0.15s;
}
```

`transition: fill 0.15s` says *when the fill changes, take a moment over it*. You used it on your panel's button, in
[Bring the quest panel to life](../../css/introduction/08-bring-the-quest-panel-to-life.md).

<p><img src="../../../images/svg/core/01-svg-and-css/lights-up.webp" alt="A clip of the button. The pointer moves onto it, the button gets lighter and the small flame fades to white. When the pointer leaves, it fades back to gold" width="400"></p>

**If you don't:** if the button changes and the flame doesn't, check the space in `.tool:hover .light`. Without it, CSS looks for one element that's both.

---

### 6. Switch it off

Tick *Switched off*, and the button stops working. It doesn't look any different, which isn't fair to whoever tries to press it. So let's drain its
colour. Add this:

```css
.tool:disabled svg {
    filter: grayscale(1);
    opacity: 0.4;
}
```

- **`.tool:disabled svg`** is the whole drawing, inside a button that's disabled.
- **`filter: grayscale(1)`** takes every colour out of it. `0` would leave them all, and `0.5` would take half.
- **`opacity: 0.4`** makes it faint.

**This rule doesn't care what's in the drawing.** It would do the same to a photo, or a whole panel. Save it, and tick the box again.

**You should see:** a faint grey flame, which comes back to life when you take the tick away.

<p><img src="../../../images/svg/core/01-svg-and-css/off.webp" alt="The button twice. On the left it has its colours. On the right, Switched off is ticked, and the flame is grey and faint" width="880"></p>

**If you don't:** if it doesn't change, check that you wrote `svg` and not `.svg`. It's the type of the element, so it has no dot.

You haven't opened `flame.svg` once in this part. That's the point of CSS: one drawing, as many looks as you need.

---

## What only the drawing can do

### 7. Put one flame behind the other

On a panel, `z-index` decides what's in front. Try it here: add `z-index: -1;` to `.light`, which should send the small flame to the back. Save it.

Nothing happens. **A drawing is painted from top to bottom,** so whatever comes later in the file is in front. No CSS can change that.

Take the `z-index` out again, and do it in the drawing. In `flame.svg`, move the `<path class="light" …/>` line up, so that it's above
`<path class="main" …/>`. What do you think you'll see?

**You should see:** the small flame is gone. It's still there, but the big one is painted over all of it.

<p><img src="../../../images/svg/core/01-svg-and-css/order.webp" alt="Two flames. In the first, the small gold flame is in front of the orange one. In the second, there is only the orange one and its sparks" width="640"></p>

Put the line back where it was. It's the same with adding a shape, or bending one: if you want something else *there*, the drawing has to change.

**If you don't:** if nothing changed, the line has probably lost its `/>`. CrystalGUI can't read the file then, so it keeps showing the last one it could. Undo, and try once more.

---

### 8. Paint it with a gradient

Let's give the button its last look, for when it's been chosen. The button goes white, and the flame goes from yellow at the top to red at the bottom.

On a panel you'd write `linear-gradient(...)`. Try it on `.main`, just for a moment: `fill: linear-gradient(#ffd257, #ff4b2b);`

<p><img src="../../../images/svg/core/01-svg-and-css/gradient.webp" alt="Two flames on a white button. The first, with linear-gradient, is one flat pale grey. The second, with url(#paint), goes from yellow at the top to red at the bottom" width="640"></p>

It doesn't work: you get the first picture. **A shape can only be painted with a gradient that's drawn in the file,** like the ones in your potion's paint
pots. So put `fill: darkorange;` back, and add one to `flame.svg`, straight after the first line:

```xml
  <defs>
    <linearGradient id="paint" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ffd257"/>
      <stop offset="1" stop-color="#ff4b2b"/>
    </linearGradient>
  </defs>
```

It's one pot of paint, called `paint`, with yellow at the top and red at the bottom. Nothing uses it yet. **CSS can point to it by its name.** Add
these to `buttons.css`:

```css
.tool.chosen {
    background: white;
}

.tool.chosen .main {
    fill: url(#paint);
}
```

- **`.tool.chosen`** is a button that has both classes. There's no space, because they're on the same element. Java adds `chosen` when you press it.
- **`url(#paint)`** means *the thing called `paint`, in this drawing*. The `#` is the same one that finds an `id` in your selectors.

Save both files, and press the button.

**You should see:** a white button with a glowing flame, like the second picture.

**If you don't:** if the big flame has gone, CSS can't find the paint. Check that `id="paint"` and `url(#paint)` say the same word.

So the two of them work together here: **the drawing holds the paint, and CSS decides when to use it.**

---

## A shape isn't a panel

### 9. Try to put a border on it

By now, `.main` feels a lot like a panel. It has a class, and you style it with rules. So give it a panel's properties, and see how far that goes. Add
these three lines to the `.main` rule:

```text
    background: blue;
    border: 6px solid lime;
    margin: 20px;
```

**You should see:** nothing new. The flame hasn't changed.

A panel is a rectangle, so it has four edges to put a border on, and an inside to fill. A flame has none of that. It has an outline and a colour, and there
are other words for those: `stroke` and `fill`.

**Now move the three lines** out of `.main`, and into `.tool svg`.

**You should see:** a blue square with a green border, and your flame inside it.

<p><img src="../../../images/svg/core/01-svg-and-css/border.webp" alt="Two buttons. In the first, .main has a background, a border and a margin, and the flame looks the same as ever. In the second, the same three are on the svg, which now has a blue background and a thick green border" width="640"></p>

**The `svg` itself is an element like any other,** so everything you know works on it. The shapes inside it play by their own rules. Take the three lines out
again when you've seen enough green.

**If you don't:** if the first one changed something, check which rule they're in. It has to be `.main`, and not `.tool`.

Here's what to write on a shape instead. It's worth coming back to:

| On a panel, you'd write | On a shape, write |
|---|---|
| [background](../../css/reference/images/backgrounds.md#background) | [fill](../reference/fill-and-stroke.md#colour-a-shape) |
| [border](../../css/reference/borders/borders-and-corners.md#border) | [stroke](../reference/fill-and-stroke.md#colour-a-shape) and [stroke-width](../reference/fill-and-stroke.md#how-thick-the-line-is) |
| `border-radius` | `rx`, which only a `rect` has |
| `left` and `top`, or `margin` | the shape's own `x` and `y`, or [translate](../../css/reference/motion/transforms.md#translate) |
| `z-index` | nothing. Move the shape further down the file |
| `linear-gradient(…)` | `url(#…)`, with a gradient in the file |
| `opacity`, `filter`, `transform`, `transition`, `animation`, `:hover`, `var(…)` | exactly the same |

---

## Make the whole row

### 10. Decide where each colour belongs

The mod has five more drawings: `drop.svg`, `bolt.svg`, `leaf.svg`, `sun.svg` and `moon.svg`. They're made like your flame, with the same three classes, and each has a
pot of `paint` of its own. So your stylesheet already knows how to light them up, choose them and switch them off.

**There's one problem, and you may have spotted it.** Your stylesheet says that every `.main` is dark orange. So you'd get an orange drop, and an orange leaf.

A flame is orange, a drop is blue, and that's true wherever you use them. It belongs to the drawing. What changes when somebody uses the button belongs to CSS.
**So that's the rule to take away from this lesson:**

> **How it normally looks goes in the drawing. What changes goes in CSS.**

First, put the flame's own colours back, in `flame.svg`. You know where they go:

```xml
  <path class="main" fill="darkorange" d="M56 6 …
  <path class="light" fill="gold" d="M60 60 …
  <g class="sparks" fill="gold">
```

Then, in `buttons.css`, **delete the whole `.main` rule and the whole `.sparks` rule**, and take the gold out of `.light`. Only the `transition` stays:

```css
.light {
    transition: fill 0.15s;
}
```

Save both files.

**You should see:** the same button as before, in every one of its looks. Its usual colours come from the drawing now, and only the changes come from CSS.

**If you don't:** if a part of the flame is black, its colour isn't back in the drawing yet.

There's one more reason to keep a drawing's own colours in the drawing. **Somebody can use it as a picture,** such as a `background`. Then no CSS can reach into it, and a flame with
no colours would be black.

---

### 11. Add five more

Six buttons need more room than one. In `buttons.css`, make them smaller. Change these two rules:

```css
.tool {
    width: 96px;
    height: 96px;
    border: 1px solid #434a57;
    border-radius: 12px;
    background: #262b34;
}

.tool svg {
    width: 62px;
    height: 62px;
}
```

Then open `src/main/java/com/example/wolfquest/ButtonsPage.java`. Find `add("flame");`, and put five more under it:

```java
        add("flame");
        add("drop");
        add("bolt");
        add("leaf");
        add("sun");
        add("moon");
```

`add(...)` is a method further down in the same file. It makes a button, and puts the drawing with that name in it. You changed the Java, so start the game again.

**You should see:** six buttons, each in its own colours. Point at them, press them, and switch them all off. **One stylesheet does it for all six.**

<p><img src="../../../images/svg/core/01-svg-and-css/row.webp" alt="The Icon buttons window with six buttons in a row. The drop has been chosen, so it's on white and goes from light to dark blue. The pointer is on the leaf, whose inside is white" width="640"></p>

**If you don't:** if one is missing and there's an empty button, look for `could not be read` in the game's log.
It names the file.

---

## Where your CSS can reach

Your stylesheet reached into the flame because the drawing is **on the page**. That isn't always so:

| Where the drawing is | What your stylesheet can change |
|---|---|
| in an `SvgElement`, as here | every shape in it |
| in a `url(…)`, such as a `background` or an icon | nothing inside it. It's a picture |
| in a `url(…)`, but the drawing has a `<style>` of its own | your stylesheet still can't. The drawing's own `<style>` can |

**One thing beats your rules:** a `style="…"` written on a shape, such as `style="fill: gold"`. Drawings that you download can be full of those, and
[Lesson 3, Downloaded drawings: use a picture somebody else drew](03-downloaded-drawings.md) shows what to do about it.

---

## A few names change

Nearly every attribute has the same name in CSS. These are the ones that catch people out:

| In the drawing | In CSS |
|---|---|
| `stroke-width="5"` | `stroke-width: 5px;` with its unit |
| `pathLength="100"` | `path-length: 100;` |
| `<linearGradient>` | `lineargradient`, all in small letters, if you ever choose one with a selector |
| `<text>` | `svg\|text`. `text` on its own is already the name of a `UIText` |

[The SVG cheat sheet](../reference/cheat-sheet.md) has the rest, side by side.

---

## It goes the other way too

So far, CSS has been changing a drawing. A drawing can change an ordinary panel as well. These are all the same panel, with a photo in it, and each of them borrows something from
an SVG:

<p><img src="../../../images/svg/core/01-svg-and-css/other-way.webp" alt="Three panels with the same photo of a garden gate. The first is cut into a hexagon. The second fades away at the bottom in a wave. The third has a torn, wobbly edge" width="880"></p>

The first is [cut to a shape](13-holes-and-clipping.md), the second is [faded by one](14-masks.md), and the third has gone through
[a filter made in SVG](15-filters.md). Each one has a lesson later on.

---

## Try it yourself

**Make the flame shrink a little while the button is held down,** so that it feels like a real button. You know everything you need: `:active` is the state for
*being pressed*, and `transform: scale(0.9)` makes something a tenth smaller.

Before you write it, decide: is that how it normally looks, or something that changes? And which element should shrink, so that the sparks do too?

<details>
<summary>Show the answer</summary>

It changes, so it goes in `buttons.css`. The whole drawing is the `svg`:

```css
.tool:active svg {
    transform: scale(0.9);
}
```

<p><img src="../../../images/svg/core/01-svg-and-css/answer.webp" alt="A clip of the flame's button being pressed. The flame gets smaller while the button is held down, and goes back when it's let go" width="400"></p>

Shrinking `.main` would have left the sparks behind.

</details>

---

## The finished files

These are the files you changed, as they are after step 11. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/01-svg-and-css-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/flame.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <defs>
    <linearGradient id="paint" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ffd257"/>
      <stop offset="1" stop-color="#ff4b2b"/>
    </linearGradient>
  </defs>
  <path class="main" fill="darkorange" d="M56 6 C76 26 96 48 96 76 A36 36 0 0 1 24 76 C24 60 36 50 38 30 C50 36 56 46 57 56 C66 42 66 24 56 6 Z"/>
  <path class="light" fill="gold" d="M60 60 C64 74 78 78 78 92 A18 18 0 0 1 42 92 C42 80 54 74 60 60 Z"/>
  <g class="sparks" fill="gold">
    <circle cx="22" cy="38" r="4"/>
    <circle cx="98" cy="32" r="5"/>
    <circle cx="86" cy="14" r="3"/>
  </g>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/buttons.css</code></summary>

```css
/* The icon buttons */

.page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 24px;
    background: #14171d;
}

.row {
    flex-direction: row;
    gap: 14px;
}

checkbox {
    align-self: center;
}

.tool {
    width: 96px;
    height: 96px;
    border: 1px solid #434a57;
    border-radius: 12px;
    background: #262b34;
}

.tool svg {
    width: 62px;
    height: 62px;
}

.light {
    transition: fill 0.15s;
}

.tool:hover {
    background: #3a4250;
}

.tool:hover .light {
    fill: white;
}

.tool:disabled svg {
    filter: grayscale(1);
    opacity: 0.4;
}

.tool.chosen {
    background: white;
}

.tool.chosen .main {
    fill: url(#paint);
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/ButtonsPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.svg.SvgElement;

import java.util.ArrayList;
import java.util.List;

public final class ButtonsPage extends UIElement {

    private final UIElement row = new UIElement();
    private final List<Button> buttons = new ArrayList<>();

    public ButtonsPage() {
        addClass("page");
        row.addClass("row");

        add("flame");
        add("drop");
        add("bolt");
        add("leaf");
        add("sun");
        add("moon");

        Checkbox off = new Checkbox("Switched off");
        off.attachListener(on -> buttons.forEach(button -> button.setEnabled(!on)));

        append(row, off);
    }

    // A button with the drawing textures/gui/<icon>.svg in it
    private void add(String icon) {
        Button button = new Button();
        button.addClass("tool");
        button.append(new SvgElement("wolfquest:textures/gui/" + icon + ".svg"));
        button.onPressed.connect(() -> choose(button));

        buttons.add(button);
        row.append(button);
    }

    // Gives the pressed button the class "chosen", and takes it from the others
    private void choose(Button pressed) {
        buttons.forEach(button -> button.toggleClass("chosen", button == pressed));
    }
}
```

</details>

---

## You can now

- say which wins when a drawing and a stylesheet disagree
- give one drawing a look for every state of a button
- paint a shape with a gradient, and decide when it's used
- choose where a new colour belongs, without guessing

---

## Next

Sooner or later you'll save a drawing and see nothing at all. [Lesson 2, Mistakes: find out why a drawing is blank](02-mistakes.md) breaks a bell in five places, and
teaches you three questions that find what's wrong.
