---
title: Use inheritance to pass styles from a container to its contents
description: Learn how elements inherit styles from their containers, then use one line to style all the text in a quest's panel.
sidebar_position: 5
kind: lesson
---

# Use inheritance to pass styles from a container to its contents

<!-- remake: python tools/studio/studio.py take css/core/05-pass-styles-down-with-inheritance -->

Look at the word *Accept* on one of the gold buttons of the [starter quest board](00-get-the-starter-quest-board.md).
It's dark brown, but **no rule chooses the word itself**. So where does its colour come from?

It comes from the button. The starter's `.accept` rule makes the button's text colour dark brown, and nothing gives the
word a colour of its own. So the word uses the button's colour instead. **When an element uses a value from the element
it's inside, that's called inheritance.** We say that the word **inherits** its colour from the button.

In [Lesson 4: Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md), CrystalGUI chooses
between styles on the same element. Inheritance is about what happens when **none of them** sets a property. In this
lesson, you'll use it to make an accepted quest's text italic with one line, and find out why some of its text won't
take its colour. Here's the board at the end of the lesson, after a player has accepted *Feed the wolves*:

<img src="../../../images/css/core/05-pass-styles-down-with-inheritance/finished.webp" alt="The starter quest board at the end of the lesson, after Feed the wolves has been accepted. Its panel is dark olive green, and all of its text is italic except the word Accept. Its details are pale green. All the text on the board has a thin shadow, and there's a thin cream line around the progress bar" width="636">

**Get ready to:**

- use one line to style all the text in a panel
- work out where any element's text colour comes from
- stop an element from inheriting a style, find out why it hasn't inherited one, and send any property back to its
  container, its default value or the built-in styles with `inherit`, `initial` or `revert`
- use an element's text colour for its border too

---

## What inheritance is

Look at the details in each panel, such as *Bring 5 bones to the pack.* They're cream, but the starter has no rule for
`.details`, or for any text that it would choose. Here's where their colour comes from. These lines are from
`QuestPage.java`, shortened:

```java
append(heading, options, quests, status, note);      // in the constructor: the board holds #quests
quests.append(...);                                   // #quests holds both panels
panel.append(title, details, bottom);                 // in questPanel(...): each panel holds its details
```

And this is the starter's rule for the board:

```css
.board {
    padding: 24px;
    gap: 12px;
    background: #140f0a;
    color: #f4e9d8;
}
```

The rule only chooses the board, and the board doesn't have any text of its own. But the details are still cream.
**Nothing gives the details a colour, so they inherit their panel's.** Nothing gives the panel a colour either, so it
inherits `#quests`'s, and `#quests` inherits the board's:

```text
.board          cream, from the .board rule
└─ #quests      inherits cream from the board
   └─ .panel    inherits cream from #quests
      ├─ .title     gold, from the .title rule
      └─ .details   inherits cream from the panel
```

The title is different, because the starter's `.title` rule gives it a colour of its own. It uses that colour, not the
panel's.

### What's inside matches what it's in

Think of the decorator again. Suppose they always do this:

> If the list doesn't give something a colour, paint it to match whatever it's in.

Your list says *Paint the kitchen yellow*. It doesn't mention the cupboard in the kitchen, so the decorator paints the
cupboard yellow too. It doesn't mention the shelves in the cupboard either, so they match the cupboard, and they're
yellow as well. But if your list also says *Paint every chair white*, the chairs in the kitchen are white. **Their
colour is on the list, so they don't have to match the kitchen.**

### Only some properties are inherited

Most inherited properties are about text, such as `color`, `font-weight` and `font-style`. Others, such as `padding`,
`border`, `width` and `background`, **aren't inherited**. You can see that on your board. The panels have borders, but
their titles don't.

`background` can look as if it's inherited, because you can see the panel's brown behind its title. But the title
doesn't have a background. You're looking through it, at the panel's background.

[Properties that are inherited](#properties-that-are-inherited) lists them all.

This lesson has two sections. Each one ends with something that works, so you can stop there and come back later:

1. [Pass styles down](#pass-styles-down)
2. [Control what's passed down](#control-whats-passed-down)

After the steps, you'll learn [why font-size is different](#why-font-size-is-different). Then there are tables for when
you need to look something up.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **A fresh copy of [the starter quest board](00-get-the-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. This lesson only changes CSS.
  Save after each change, unless a step tells you to wait.

**Keep the board's window open from step 1 to step 7.** You'll accept *Feed the wolves* in step 1, and the next steps
need it to stay accepted. Closing the window starts the board again.

---

## Pass styles down

One line on a container can change all the text inside it. But that only works if nothing sets the same property on the
text itself. You'll see both in this section.

### 1. Style a whole panel with one line

When a quest is accepted, its panel doesn't change, so players can't tell which quests they've accepted. Let's make an
accepted quest's panel dark olive green, and its text italic, so the quest looks finished. You could write rules for the
title, the details, *Reward* and *Emeralds*. But `font-style` is inherited, so you only need one line, on the panel. Add
this rule at the end of `quest.css`:

```css
.panel.accepted {
    background: darkolivegreen;
    font-style: italic;
}
```

Pressing **Accept** gives the quest's panel the class `accepted`. `font-style: italic` makes letters lean to the right.
**The rule only chooses the panel.** None of your rules, or the built-in ones, set `font-style` on the elements inside
it. So they all inherit `italic`. Save the file, then press **Accept** on *Feed the wolves*. **Will the word *Accept* on
its button be italic too?** Make your guess before you press it.

**You should see:** the *Feed the wolves* panel turns dark olive green. Its title, its details, *Reward*, *Emeralds*
**and** the word *Accept* on its button are all italic. *Find the lost wolf* hasn't changed, because it hasn't been
accepted:

<img src="../../../images/css/core/05-pass-styles-down-with-inheritance/step-1.webp" alt="The board after accepting Feed the wolves. Its panel is dark olive green, and its title, details, Reward, Emeralds and the word Accept are all italic. Find the lost wolf hasn't changed" width="636">

**If you don't:** check that the selector is `.panel.accepted`, with no space, and that you pressed **Accept** on
*Feed the wolves*.

Here's how each word got its `italic`:

| The words | Where they inherit `italic` from |
|---|---|
| *Feed the wolves* and its details | the panel |
| *Reward* and *Emeralds* | `.words`, which inherits it from the bottom row, which inherits it from the panel |
| *Accept* | the button, which inherits it from the bottom row, which inherits it from the panel |

The word *Accept* is one of its button's parts. An ordinary rule, such as `.panel text`, can't choose a part. **But a
part can still inherit from the element it belongs to,** and that's how the word became italic.

You changed five pieces of text with one line, on an element that has no text of its own.

### 2. Stop a style at the button

The word on the button looks odd in italics, because it's the only button that leans. Let's stop `italic` at the button.
**To stop an element from inheriting a property, set that property on the element.** In the `.accept` rule, make this
the last line:

```css
.accept {
    width: 112px;
    height: 40px;
    border: 1px solid #ffe08a;
    border-radius: 8px;
    background: #d9a93f;
    color: #2b1d0c;
    font-weight: bold;
    transition: background 0.2s ease-out;
    font-style: normal;
}
```

`normal` means the letters don't lean. Your `.accept` rule now sets `font-style` on the button itself, so the button
doesn't inherit `italic` from the bottom row. The word inherits from the button, so it gets `normal`.

It's like the white chairs. They're in the yellow kitchen, but your list gives them their own colour.

**You should see:** the word *Accept* in *Feed the wolves* is upright again. The rest of that panel's text is still
italic:

<img src="../../../images/css/core/05-pass-styles-down-with-inheritance/step-2.webp" alt="The accepted quest's bottom row up close. Reward and Emeralds are italic, but the word Accept is upright" width="519">

**If you don't:** check that you added the line to the `.accept` rule, and not to `.accept:hover` or another rule.

### 3. Try to pass down a colour

Let's make the accepted quest's text pale green too, to match its panel. `color` is inherited, just like `font-style`.
So let's put it in the same rule. Add `color` at the end of the `.panel.accepted` rule, but don't save the file:

```css
.panel.accepted {
    background: darkolivegreen;
    font-style: italic;
    color: #d5e8b0;
}
```

`#d5e8b0` is pale green. `font-style` worked from this rule. **Will all of the panel's text turn pale green?** Look for
rules that choose text in the panel. Make your guess, then save.

**You should see:** only the details turn pale green. *Feed the wolves* is still gold, *Reward* is still light brown
and *Emeralds* is still green. They're all still italic:

<img src="../../../images/css/core/05-pass-styles-down-with-inheritance/step-3.webp" alt="The board after step 3, with Feed the wolves accepted. Its details are pale green. Its title is still gold, Reward is still light brown and Emeralds is still green" width="636">

**If you don't:** if the details stay cream, check that `color` is inside the `.panel.accepted` rule, and that *Feed
the wolves* is still accepted.

The panel's own colour **is** pale green now. But these rules set colours on the other text inside it:

| The words | The rule that sets their colour |
|---|---|
| *Feed the wolves* | `.title`, which makes it gold |
| *Reward* | `.reward-label`, which makes it light brown |
| *Emeralds* | `.item-name`, which makes it green |

**An element only inherits a value if nothing sets that property on the element itself.** These pieces of text have
their own colours, so they don't need the panel's. None of those rules sets `font-style`, so the text could still
inherit `italic`. The details have no colour of their own, so they inherit the panel's.

**The points don't matter here.** `.panel.accepted` has 20 points, and `.title` only has 10. But the cascade only
compares styles on the **same element**. One of these rules sets the panel's colour, and the other sets the title's, so
they aren't competing.

### 4. Move a colour to a container, and see the closest one win

*Reward* has its colour on the text itself, from `.reward-label`. Let's move it to the element that holds *Reward* and
*Emeralds*, `.words`. Then any text you add there later gets the same light brown, without a rule of its own. **Make
both changes before you save:**

1. In the `.reward-label` rule, delete the `color` line, so only `font-size` is left:

```css
.reward-label {
    font-size: 14px;
}
```

2. In the `.words` rule, add the same `color` below `flex-grow`:

```css
.words {
    flex-grow: 1;
    color: #b8a88f;
}
```

Now nothing sets a colour on *Reward*, so it inherits one. *Emeralds* keeps its green, because `.item-name` still sets
it. Before you save, look at the accepted quest. `.panel.accepted` makes the **panel** pale green, and `.words` makes
**`words`** light brown, and `words` is inside the panel. `.panel.accepted` has 20 points, and `.words` only has 10.
**What colour will *Reward* be in *Feed the wolves*?** Make your guess, then save.

**You should see:** *Reward* stays light brown in both panels, even in the accepted one. Nothing else changes. Here's
the accepted quest's bottom row up close:

<img src="../../../images/css/core/05-pass-styles-down-with-inheritance/step-4.webp" alt="The accepted quest's bottom row up close. Reward is still light brown, and Emeralds is still green, both in italics" width="537">

**If you don't:** if *Reward* turns cream in *Find the lost wolf*, check that the `color` line is in the `.words` rule.
If it turns pale green in *Feed the wolves*, check the same thing.

**An element always inherits from the container it's directly inside.** *Reward* is directly inside `words`. `words`
has its own colour, so it doesn't need the panel's, and it passes light brown on to *Reward*. Nothing sets
`font-style` on `words`. It inherits `italic` from the bottom row, and passes that on to *Reward* too.

It's the same in the house. The kitchen is yellow. If your list also says *Paint the cupboard blue*, the shelves in the
cupboard are **blue**. They match what they're in, and that's the cupboard, not the kitchen.

**Points can't change which container is closest.** `.panel.accepted` has more points than `.words`, but they set the
colour of different elements, so the cascade never compares them. **The cascade chooses each container's colour, then
the text inherits from the closest one.**

Your containers now pass their colours down, so the text inside them doesn't need rules of its own.

---

## Control what's passed down

An element can be inside several containers, and you've seen which value it gets. Now you'll see a built-in style stop
one, use an inherited colour for a border, and choose where a value comes from.

### 5. See a built-in style stop one

Let's give all the text on the board a small shadow, which makes it easier to read on the dark brown. `text-shadow` is
inherited, so it can go on the board. Make it the last line in the `.board` rule, but don't save yet:

```css
.board {
    padding: 24px;
    gap: 12px;
    background: #140f0a;
    color: #f4e9d8;
    text-shadow: 1px 1px 0px black;
}
```

Everything on your page is inside the board, including both buttons and the checkbox. **Will the word *Accept* have a
shadow?** Make your guess, then save.

**You should see:** every piece of text you made with `UIText` gets a thin black shadow, below and to the right of its
letters. **The word *Accept* doesn't get one**, and neither do the checkbox's words, *Hide accepted quests*. The
shadows are thin, so here's the accepted panel up close:

<img src="../../../images/css/core/05-pass-styles-down-with-inheritance/step-5.webp" alt="The accepted Feed the wolves panel up close. Its title, details, Reward and Emeralds each have a thin black shadow. The word Accept doesn't" width="591">

**If you don't:** if none of the text has a shadow, check the spaces in `1px 1px 0px black`.

Nothing in your stylesheet sets `text-shadow` for buttons. To find out what does, look for `button` in the built-in
styles. You can read its rule in [Lesson 3: Use your own rules to change CrystalGUI's built-in styles](03-change-the-built-in-styles.md#1-find-the-rules-for-your-buttons). This is the line that matters:

```css
button {
    text-shadow: none;
}
```

**So the built-in rule sets `text-shadow` on the button, and the button doesn't inherit the board's.** The word then
inherits `none` from the button. The built-in rule for `checkbox` has the same line.

You might expect your rule to win, because your rules beat the built-in ones. But that only happens when both rules set
a property on the **same element**. Yours is on the board, and the built-in one is on the button. **Any style set on an
element beats one it could inherit,** even if the style comes from a built-in rule or has 0 points.

Even `!important` doesn't change that. In the `.board` rule, change the line to
`text-shadow: 1px 1px 0px black !important;`, and save. The word *Accept* still doesn't have a shadow. `!important` only
helps a style on the **board** beat other styles on the **board**. Delete `!important`, and save again.

To give the words on the buttons a shadow, you'd need a rule that chooses the buttons, such as
`.accept { text-shadow: 1px 1px 0px black; }`. They're easier to read without one, so we'll leave them as they are.

### 6. Use the text colour for a border

The progress bar has a thin dark brown line around it, so its empty part is hard to see against the status strip. Let's
make the line cream, like the board's text. You could write `#f4e9d8` again. But if you changed the board's colour later,
you'd have to remember to change the line too.

`currentcolor` is a value that means *this element's own text colour*. In the `.bar` rule, change the border's colour,
`#5c4526`, to `currentcolor`:

```css
.bar {
    height: 10px;
    border: 1px solid currentcolor;
    border-radius: 5px;
    background: #2b2118;
}
```

The bar has no text, but it still inherits cream from the status strip, which inherits it from the board. **So for the
bar, `currentcolor` means cream.** `border` isn't inherited, but the colour it uses is.

**You should see:** a thin cream line around the progress bar. Here's the status strip up close:

<img src="../../../images/css/core/05-pass-styles-down-with-inheritance/step-6.webp" alt="The status strip up close, with a thin cream line around the progress bar, which is half full" width="880">

**If you don't:** check that `currentcolor` is one word, with no hyphen.

Now see how far one colour can go. In the `.board` rule, change `#f4e9d8` to `lightblue`, and save. The details in
*Find the lost wolf*, the checkbox's words and the line around the bar **all turn light blue**. The rest of the text
doesn't. Your rules set its colour on the text itself, or on a container that's closer than the board, such as the
accepted panel:

<img src="../../../images/css/core/05-pass-styles-down-with-inheritance/step-6-lightblue.webp" alt="The board with the board's colour changed to lightblue, after accepting Feed the wolves. The details in Find the lost wolf, the checkbox's words and the line around the bar are light blue. The rest of the text keeps its colour" width="636">

**Change it back to `#f4e9d8`, and save again.**

Only some properties accept `currentcolor`. `background` doesn't, for example. [Where currentcolor
works](../reference/values/colours.md#where-currentcolor-works) lists the ones that do.

Now the colour for the details, the checkbox's words and the line around the bar is in one place. That's what inheritance is for!

### 7. Choose where a value comes from

In step 5, a built-in rule kept the board's shadow off the word *Accept*. Sometimes you want the opposite: to tell an
element exactly where one of its values comes from, whatever other rules say. CSS has four words for that, and each one
works as the value of **any** property.

The words on the **Accept** buttons are dark brown, `#2b1d0c`, from the starter's `.accept` rule. Add this rule to the
end of `quest.css`, and save:

```css
.board .accept {
    color: inherit;
}
```

**`inherit` tells the element to use the value of the container it's directly inside,** as if the property were
inherited and no rule had set it. `.board .accept` has 20 points, more than `.accept`'s 10, so this rule wins. The word
*Accept* is a part of the button, so it takes the button's colour.

**You should see:** the word *Accept* takes the colour of the text around it. On *Find the lost wolf* that's cream. On
*Feed the wolves*, which you accepted in step 1, it's pale green, like the rest of that quest's text.

<img src="../../../images/css/core/05-pass-styles-down-with-inheritance/step-7.webp" alt="The Accept button on Find the lost wolf four times, labelled with each word. With inherit and unset, Accept is cream. With initial, it's white. With revert, it's light grey" width="432">

**If you don't:** if the words stay dark brown, check the space between `.board` and `.accept`. Without it, the selector
means one element with both classes, and no element has both.

Now change `inherit` to each of the other three words, saving after each one:

| Change it to | What it tells the element | What *Accept* looks like on *Find the lost wolf* |
|---|---|---|
| `inherit` | use the value of the container it's directly inside | cream, like the text around the button |
| `initial` | use the property's own default value, as if no rule anywhere had set it | white, because `color` starts at white |
| `unset` | inherit if the property is one that inherits, and otherwise use its default value | cream, because `color` inherits. On `padding`, it would mean no padding at all |
| `revert` | use what CrystalGUI's built-in styles give it, as if your stylesheet had said nothing | light grey, `#DFE1E5` in the Crystal Dark theme: the theme's text colour, which the built-in rule for `button` uses |

You can now choose where any property's value comes from. You'll use `inherit` most. The other three are for undoing:
when a shared stylesheet styles something and you want it back the way it was.

There's also a property called `all`, which gives **every** property one of these words at once. `all: unset` strips an
element bare, ready for your own styles. [inherit, initial, unset and
revert](../reference/values/inherit-initial-unset-revert.md) has both.

Delete the rule, and save, before you go on.

---

## Why font-size is different

`font-size` can be inherited too. But if you put it on your board, none of the text changes size:

```css
.board {
    font-size: 30px;
}
```

You've already seen why. In the built-in styles, `* { font-size: 20px; }` chooses **every** element, so each piece of
text already has its own `font-size`. It has 0 points, but it still stops the text from inheriting the board's.

- **To change the size of text, choose the text itself.** That's why [Lesson 2: Use selectors to choose which elements your CSS changes](02-choose-elements-with-selectors.md#7-choose-everything-inside-an-element) uses
  `.words * { font-size: 15px; }`, not `.words { font-size: 15px; }`.
- **To change the size of the word on a button, put `font-size` on the button,** such as `.accept { font-size: 16px; }`.
  The word is a part, so [\*](../reference/selectors/selectors.md#everything) doesn't choose it. It inherits the button's size instead.

---

## How an element gets a value

You don't have to read the rest of these sections now. They're here for when you need to look something up. For each
property, CrystalGUI does these in order, and stops as soon as there's a value:

1. **It looks for styles on the element itself.** These can come from your rules, your Java, the built-in styles or
   anywhere else in [the whole cascade](04-fix-conflicting-rules-with-the-cascade.md#the-whole-cascade). If there are
   any, the cascade chooses one.
2. **It looks at the container, but only if the property is inherited.** The element uses the value of the container
   that it's directly inside. A part uses the value of the element it belongs to. That element or container may have
   inherited its own value too.
3. **It uses the property's default value.** Each property's entry says what that is.

Here are some examples from your finished quest board, before any quests are accepted:

| Element | Property | Where its value comes from | Value |
|---|---|---|---|
| *Feed the wolves* | `color` | a rule that chooses it, `.title` | `#ffd257`, which is gold |
| *Reward* | `color` | `words`, which gets it from the `.words` rule | `#b8a88f`, which is light brown |
| *Bring 5 bones to the pack.* | `color` | the panel. The panel gets it from `#quests`, which gets it from the `.board` rule | `#f4e9d8`, which is cream |
| the word *Accept* | `color` | the button, which gets it from the `.accept` rule | `#2b1d0c`, which is dark brown |
| *Bring 5 bones to the pack.* | `font-size` | a built-in rule that chooses it, `*` | `20px` |
| *Bring 5 bones to the pack.* | `font-style` | its default value. Nothing sets it on the text or any of its containers | `normal` |
| *Reward* | `padding` | its default value. `padding` isn't inherited | `0` |

---

## Properties that are inherited

These are all the properties that are inherited. Most are for text, so you can put them on a container to change the
text inside it:

| Property | Try | What it does |
|---|---|---|
| `color` | `color: gold;` | sets the text's colour. It's also the colour that `currentcolor` means |
| `font-family` | `font-family: "Minecraft";` | chooses the font family, such as Minecraft's, which comes with CrystalGUI. [Use your own font](../styling/use-your-own-font.md) shows how to add your own |
| `font-size` | `font-size: 16px;` | sets the text's size. The built-in styles set it on every element, so [it's normally only inherited by parts](#why-font-size-is-different) |
| `font-weight` | `font-weight: bold;` | makes letters thicker, in a `UIText` or a text box. At the moment, the code editor doesn't use it |
| `font-style` | `font-style: italic;` | makes letters lean, in a `UIText` or a text box. At the moment, the code editor doesn't use it |
| `text-align` | `text-align: center;` | puts text on the `left`, in the `center` or on the `right` of its element |
| `white-space` | `white-space: nowrap;` | keeps text on one line. `normal` lets it use more than one |
| `line-height` | `line-height: 1.5;` | sets how tall a line is, compared with its `font-size` |
| `text-shadow` | `text-shadow: 1px 1px 0px black;` | adds a shadow behind text. The lengths move it right and down, then set how blurry it is |
| `text-decoration-line` | `text-decoration-line: underline;` | draws a line under text. `overline` draws one above it, `line-through` draws one through it, and `none` removes them |
| `text-decoration-color` | `text-decoration-color: gold;` | sets the colour of that line. If nothing sets it, the line uses the text's own `color` |
| `stroke-color` | `stroke-color: black;` | draws an outline of this colour around letters and pictures. A `SceneMarker` draws its lines with it |
| `stroke-width` | `stroke-width: 2px;` | sets how thick that outline is. It starts at `1px` |
| `stroke-image` | `stroke-image: linear-gradient(gold, tomato);` | paints outlines with a gradient, a picture or a material |
| `stroke-linejoin` | `stroke-linejoin: round;` | rounds an outline's corners |
| `stroke-break` | `stroke-break: glyph;` | chooses what an outline's gradient stretches over, such as each letter |
| `stroke-opacity` | `stroke-opacity: 0.5;` | makes outlines see-through |
| `stroke-blend-mode` | `stroke-blend-mode: plus-lighter;` | chooses how an outline mixes with what's under it |
| `stroke-align` | `stroke-align: inset;` | puts the outline outside (`outset`), inside (`inset`) or on (`center`) the edges of the letters |
| `paint-order` | `paint-order: stroke;` | draws the outline behind the letters. With `normal` or `fill`, it's in front |
| `fill-color` | `fill-color: gold;` | fills letters with this colour, not `color`. Their outline doesn't use it |
| `fill-image` | `fill-image: linear-gradient(gold, tomato);` | paints letters and pictures with a gradient, a picture or a material |
| `fill-break` | `fill-break: glyph;` | chooses what that gradient stretches over on text |
| `fill-opacity` | `fill-opacity: 0.5;` | makes that paint see-through |
| `fill-blend-mode` | `fill-blend-mode: multiply;` | chooses how that paint mixes with what's under it |
| `bevel` | `bevel: inner 3px;` | makes letters and pictures look raised |
| `satin` | `satin: 45deg 6px 4px;` | lays soft folds of shade inside letters and pictures |
| `light-angle` | `light-angle: 45deg;` | turns the light that lights a bevel |
| `light-altitude` | `light-altitude: 60deg;` | raises that light higher or lower |
| `image-rendering` | `image-rendering: pixelated;` | keeps an enlarged picture's pixels sharp |
| `text-raster` | `text-raster: bitmap;` | chooses how letters are drawn. Change it only if text looks wrong while it grows |
| `font-variant-emoji` | `font-variant-emoji: text;` | draws symbols that can also be emoji as plain letters |
| `font-palette` | `font-palette: dark;` | chooses the colours of a font that comes with several sets, such as an emoji font |
| `text-offset` | `text-offset: 0px 1px;` | moves text right, then down, without moving its element. A negative length moves it the other way. If you only write one length, it only moves right or left |
| `caret-color` | `caret-color: gold;` | in a `TextField`, sets the colour of the line that shows where players are typing |
| `caret-width` | `caret-width: 2px;` | sets how thick that line is |
| `selection-color` | `selection-color: #d9a93f80;` | in a `TextField`, sets the colour behind the text that players select. The `80` makes it see-through |
| `cursor` | `cursor: pointer;` | changes the mouse pointer while it's over the element |

**All the other properties aren't inherited**, including sizes, `padding`, `margin`, borders, backgrounds, `opacity` and
`transition`. `opacity`, `transform` and `filter` change how the elements inside look too, but those elements don't
inherit them. For any property, its entry on a reference page says if it's inherited.

**CSS variables are inherited too.** A CSS variable is a name you give to a value, such as `--gold`. If you set one on a
container, all the elements inside can use it. [Lesson 9: Use CSS variables to reuse colours and sizes](09-reuse-colours-and-sizes-with-variables.md) shows how.

---

## When a style isn't inherited

If an element doesn't inherit the value you expected, check these in order. Stop when you find the problem:

| Check | What to look for | How to fix it |
|---|---|---|
| **1. Is the property inherited?** | Look for it in [the table above](#properties-that-are-inherited) | if it isn't there, set it on the element itself |
| **2. Do your rules or Java set it on the element?** | Find each rule that chooses the element, even with `*`. Then look for `layout(...)`, `generalStyle(...)` or `style(...)` in your Java | remove the line that sets it. If you still need that line for other elements, give this element a value of its own |
| **3. Does a built-in rule set it on the element?** | Check the next table, or [the built-in rules](03-change-the-built-in-styles.md#read-the-built-in-rules) | set it on the element itself. You can't remove a built-in rule |
| **4. Does a closer container have its own value?** | Start at the container the element is directly inside, then check each container around it. Use checks 2 and 3 on each one | change the value on the closest one, or remove the line that sets it |

**If you can't remove the line that sets it, you can ask for inheriting back.** Give the property the value `inherit`,
which tells the element to use the same value as the container it's directly inside. It works even when a built-in
rule sets the property. In step 5, the built-in rule for `button` stopped the board's shadow at the word *Accept*. This
rule brings the shadow back:

```css
.board button {
    text-shadow: inherit;
}
```

[inherit, initial, unset and revert](../reference/values/inherit-initial-unset-revert.md) has `inherit` and the three
other values like it.

**These built-in rules stop some common elements from inheriting:**

| Elements | Properties that the built-in rules set |
|---|---|
| every element | `font-size` |
| `Button`, `Dropdown` and `Tab` | `color`, `text-shadow` and `cursor` |
| `Checkbox` | `text-shadow` and `cursor` |
| `Switch` | `cursor` |
| `TextField` | `color` |
| `TextEditor` | `color`, `font-family`, `line-height` and `caret-width` |
| `Dialog` | `color` and `cursor` |
| `Popover` and `Menu` | `color` |
| `MenuItem` | `cursor`, and also `color` while it's disabled |

---

## Try it yourself

1. In an accepted quest, *Reward* stays light brown. Make it pale green instead, with the same `#d5e8b0` as before.
   **Put the colour on `words`, not on the text.** Add your rule at the end of `quest.css`. Before the quest is
   accepted, *Reward* should still be light brown.
2. Suppose you add this rule at the end of `quest.css`. **Which words on the board will change?** Use the map to help
   you, make your guess, then add the rule and see if you're right:

```css
#quests {
    font-weight: bold;
}
```

3. Delete the rule from part 2, and add this one instead. **Which words will turn red, and why don't the others?** Make
   your guess, then save:

```css
* {
    color: red;
}
```

Here's the map of the board, to help with part 2. Each element's type comes first, then its id or classes:

```text
element .board
├─ text #heading                         Wolf quests
├─ element .options
│  ├─ textfield .search                  Search quests
│  └─ checkbox                           Hide accepted quests
├─ element #quests
│  ├─ element .panel                     Feed the wolves
│  │  ├─ text .title                     Feed the wolves
│  │  ├─ text .details                   Bring 5 bones to the pack.
│  │  └─ element .bottom
│  │     ├─ itemview .item               10 emeralds
│  │     ├─ element .words
│  │     │  ├─ text .reward-label        Reward
│  │     │  └─ text .item-name           Emeralds
│  │     └─ button .accept               Accept
│  └─ element .panel                     Find the lost wolf, with the same elements inside
├─ element .status
│  ├─ element .status-row
│  │  ├─ text .status-label              Quests accepted
│  │  └─ text .count                     0 of 2
│  └─ element .bar
│     └─ element .progress
└─ text .note                            New quests arrive every morning.
```

<details>
<summary>Answer</summary>

**1.** `words` has to be inside an accepted panel, so use `.panel.accepted .words`:

```css
.panel.accepted .words {
    color: #d5e8b0;
}
```

It sets the colour of the same `words` as `.words`. It has 20 points and `.words` has 10, so it wins. *Reward* then
inherits pale green from `words`. *Emeralds* stays green, because `.item-name` still sets its colour.

**2.** Both details, both *Reward*s and both *Emeralds* turn bold. They all inherit it. For example, *Reward* inherits it
from `words`, which inherits it from the bottom row, which inherits it from the panel, which inherits it from `#quests`.
The titles look the same, because the starter's `.title` rule already makes them bold, and so does `.accept` for the
words on the buttons. *Wolf quests*, the status strip and the note aren't inside `#quests`, so they don't change.

**3.** Both details, both *Reward*s and the checkbox's words turn red, and so does the line around the progress bar.
Before, they all inherited their colour. [\*](../reference/selectors/selectors.md#everything) chooses the details, `words`, the checkbox and the bar, so now they have a
colour of their own. It has 0 points, but that's enough to beat an inherited value. The checkbox's words and the bar's
`currentcolor` then use the red. These don't turn red:

- **The titles, *Emeralds*, *Wolf quests*, the status strip's words and the note:** a rule with a class or an id
  chooses each of them, such as `.title` or `#heading`, so it beats `*`.
- **The words on the buttons:** `*` doesn't choose them, because they're parts. They still inherit from their buttons,
  and the `.accept` rule beats `*` there.

**You should see:** for part 1, *Reward* turns pale green when its quest is accepted. For parts 2 and 3, the words change
as described above. Here's the board with each part's answer, after accepting *Feed the wolves*. Part 1 is first, then
part 2's bold words, then part 3's red words:

<img src="../../../images/css/core/05-pass-styles-down-with-inheritance/try-it-answer.webp" alt="Three copies of the board, each with one answer, after accepting Feed the wolves. With .panel.accepted .words, Reward in that panel is pale green. With #quests, the details, Reward and Emeralds in both panels are bold. With * and red, the details, both Rewards, the checkbox's words and the line around the bar are red" width="880">

**If you don't:** for part 1, check that there's a space between `.panel.accepted` and `.words`. For parts 2 and 3,
check that you only have one of those two rules in the file at a time.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. They're the [starter quest
board](00-get-the-starter-quest-board.md) with this lesson's changes, which are all in `quest.css`. The other files are
the same as the starter's. The answers to *Try it yourself* aren't in them.

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/quest.css</code></summary>

```css
/* The quest board's styles */

.board {
    padding: 24px;
    gap: 12px;
    background: #140f0a;
    color: #f4e9d8;
    text-shadow: 1px 1px 0px black;
}

#heading {
    color: #ffd257;
    font-size: 32px;
    font-weight: bold;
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
    color: #b8a88f;
}

.reward-label {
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
    font-style: normal;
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
    border: 1px solid currentcolor;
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

.panel.accepted {
    background: darkolivegreen;
    font-style: italic;
    color: #d5e8b0;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/QuestPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.text.UIText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class QuestPage extends UIElement {

    private static final int QUESTS = 2;

    private final List<UIElement> panels = new ArrayList<>();
    private final List<String> titles = new ArrayList<>();
    private final UIElement progress = new UIElement();
    private final UIText count = new UIText("0 of " + QUESTS);
    private final TextField search = new TextField();
    private final Checkbox hide = new Checkbox("Hide accepted quests");
    private int accepted = 0;

    public QuestPage() {
        addClass("board");

        UIText heading = new UIText("Wolf quests");
        heading.setId("heading");

        // The toolbar: search the quests, or hide the ones you've accepted
        search.addClass("search");
        search.setPlaceholder("Search quests");
        search.setPlaceholderShownUnfocused(true);
        search.setUpdateMode(TextField.UpdateMode.IMMEDIATE);      // filter as the player types
        search.attachListener(text -> showMatchingQuests());
        hide.attachListener(on -> showMatchingQuests());

        UIElement options = new UIElement();
        options.addClass("options");
        options.append(search, hide);

        UIElement quests = new UIElement();
        quests.setId("quests");
        quests.append(questPanel("Feed the wolves", "Bring 5 bones to the pack.", 10),
                questPanel("Find the lost wolf", "Follow its tracks into the forest.", 5));

        // How many quests you've accepted: in words, then as a bar
        UIText statusLabel = new UIText("Quests accepted");
        statusLabel.addClass("status-label");
        count.addClass("count");

        UIElement statusRow = new UIElement();
        statusRow.addClass("status-row");
        statusRow.append(statusLabel, count);

        progress.addClass("progress");
        UIElement bar = new UIElement();
        bar.addClass("bar");
        bar.append(progress);

        UIElement status = new UIElement();
        status.addClass("status");
        status.append(statusRow, bar);

        UIText note = new UIText("New quests arrive every morning.");
        note.addClass("note");

        append(heading, options, quests, status, note);
    }

    // One quest's panel, like the Introduction's: its title, its details, and a row with the reward and Accept
    private UIElement questPanel(String quest, String task, int emeralds) {
        UIText title = new UIText(quest);
        title.addClass("title");

        UIText details = new UIText(task);
        details.addClass("details");

        ItemView item = new ItemView(CgItemStack.of("minecraft:emerald", emeralds));
        item.addClass("item");

        UIText rewardLabel = new UIText("Reward");
        rewardLabel.addClass("reward-label");

        UIText itemName = new UIText("Emeralds");
        itemName.addClass("item-name");

        UIElement words = new UIElement();
        words.addClass("words");
        words.append(rewardLabel, itemName);

        Button accept = new Button("Accept");
        accept.addClass("accept");        // a class, because each panel has its own button

        UIElement bottom = new UIElement();
        bottom.addClass("bottom");
        bottom.append(item, words, accept);

        UIElement panel = new UIElement();
        panel.addClass("panel");
        panel.append(title, details, bottom);

        accept.onPressed.connect(() -> {
            panel.addClass("accepted");
            accept.setEnabled(false);
            accepted++;
            count.setText(accepted + " of " + QUESTS);
            progress.layout(l -> l.widthPercent(accepted * 100 / QUESTS));
            showMatchingQuests();
        });
        panels.add(panel);
        titles.add(quest.toLowerCase(Locale.ROOT));
        return panel;
    }

    // Shows each quest whose title has the searched words, unless it's accepted and those are hidden
    private void showMatchingQuests() {
        String wanted = search.getText().trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < panels.size(); i++) {
            UIElement panel = panels.get(i);
            boolean hidden = hide.isChecked() && panel.hasClass("accepted");
            panel.setDisplayed(titles.get(i).contains(wanted) && !hidden);
        }
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/WolfQuest.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:quest")
            .title("Wolf quest")
            .window(w -> w.size(800, 480))
            .sheet("wolfquest:quest")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new QuestPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/WolfQuestPlugin.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.CrystalGuiPlugin;

public final class WolfQuestPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(WolfQuest.APP);
    }
}
```

</details>

<details>
<summary><code>src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin</code></summary>

```text
com.example.wolfquest.WolfQuestPlugin
```

</details>

---

## You can now

- use one line on a container to style all the text inside it
- work out where any element's value comes from: the element itself, its container or the property's default value
- stop an element from inheriting a style, find out why it hasn't inherited one, and send any property back to its
  container, its default value or the built-in styles with `inherit`, `initial` or `revert`
- use `currentcolor` to give a border the same colour as an element's text

---

## Next

The board only changes when players point at its buttons, press them or accept a quest. There are many more states,
such as one for when players type something a text box doesn't allow. Next, [Lesson 6: Use states to style elements when they're hovered, pressed or disabled](06-style-hovered-pressed-and-disabled-states.md) covers every state, and shows how to make
your own. Like every core page, it starts fresh from the starter quest board.
