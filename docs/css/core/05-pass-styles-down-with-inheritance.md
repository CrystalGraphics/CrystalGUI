---
title: Use inheritance to pass styles from a container to its contents
description: Learn how elements inherit styles from their containers, then use one line to style all the text in a quest's panel.
sidebar_position: 5
kind: lesson
---

# Use inheritance to pass styles from a container to its contents

Look at the word *Accept* on one of your gold buttons. It's dark brown, but **none of your rules choose it**. So where
does its colour come from?

It comes from the button. Your `button` rule makes the button's text colour dark brown, and nothing gives the word a
colour of its own. So the word uses the button's colour instead. **When an element uses a value from the element it's
inside, that's called inheritance.** We say that the word **inherits** its colour from the button.

In the last lesson, you learned how CrystalGUI chooses between styles on the same element. Inheritance is about what
happens when **none of them** sets a property. In this lesson, you'll use it to make an accepted quest's text italic
with one line. You'll also move your colours from the text to its containers, so they're easier to change.

**Get ready to:**

- use one line to style all the text in a panel
- work out where any element's text colour comes from
- stop an element from inheriting a style, and find out why it hasn't inherited one
- use an element's text colour for its border too

---

## What inheritance is

These two lines are from `questPanel(...)`, in your `QuestBoard.java`:

```java
reward.append(amount, new UIText("emeralds"));
panel.append(title, reward, accept);
```

The title, the reward and the button are directly inside the panel. The amount and *emeralds* are directly inside the
reward. Suppose the only colour in your whole stylesheet is in this rule. You don't need to add it to your board:

```css
.panel {
    color: lightblue;
}
```

The rule only chooses the panels, and a panel doesn't have any text of its own. But its title still turns light blue.
**Nothing gives the title a colour, so it inherits the panel's.** The reward inherits light blue too, even though it has
no text of its own either. That means it can pass light blue on to the amount and *emeralds*:

```text
panel            light blue, from your rule
├─ title         inherits light blue from the panel
└─ reward        inherits light blue from the panel
   ├─ amount     inherits light blue from the reward
   └─ emeralds   inherits light blue from the reward
```

The button is different, because the built-in styles give every button a text colour. It uses that colour, not the
panel's. The word on the button then inherits the button's colour.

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

- **The finished quest board from [the last lesson](04-fix-conflicting-rules-with-the-cascade.md),** open in the game.
  If yours is different, copy [its finished
  files](04-fix-conflicting-rules-with-the-cascade.md#the-finished-files), then restart the game. If you've already
  accepted a quest, close the board's window and open it again to start over.
- **`src/main/resources/assets/mymod/ui/styles/quests.css`,** open in your editor. This lesson only changes CSS. Save
  after each change, unless a step tells you to wait.

**Keep the board's window open from step 1 to step 6.** You'll accept *Feed the wolves* in step 1, and the next steps
need it to stay accepted.

---

## Pass styles down

One line on a container can change all the text inside it. But that only works if nothing sets the same property on the
text itself. You'll see both in this section.

### 1. Style a whole panel with one line

When a quest is accepted, its panel turns green, but its text looks the same. Let's make the text italic, so the quest
looks finished. You could write rules for the title, the amount and *emeralds*. But `font-style` is inherited, so you
only need one line, on the panel. In `quests.css`, make it the last line in the `.panel.accepted` rule:

```css
.panel.accepted {
    background: darkolivegreen;
    border-color: yellowgreen;
    font-style: italic;
}
```

`font-style: italic` makes letters lean to the right. **The rule only chooses the panel.** None of your rules, or the
built-in ones, set `font-style` on the elements inside it. So they all inherit `italic`. Save the file, then press
**Accept** on *Feed the wolves*. **Will the word *Accept* on its button be italic too?** Make your guess before you
press it.

**You should see:** *Feed the wolves*, *10*, *emeralds* **and** the word *Accept* on its button are all italic. *Find
the lost wolf* hasn't changed, because it hasn't been accepted.

**If you don't:** check that `font-style: italic` is inside the `.panel.accepted` rule, and that you pressed **Accept**
on *Feed the wolves*.

Here's how each word got its `italic`:

| The words | Where they inherit `italic` from |
|---|---|
| *Feed the wolves* | the panel |
| *10* and *emeralds* | the reward, which inherits it from the panel |
| *Accept* | the button, which inherits it from the panel |

The word *Accept* is one of its button's parts. An ordinary rule, such as `.panel text`, can't choose a part. **But a
part can still inherit from the element it belongs to,** and that's how the word became italic.

You changed four pieces of text with one line, on an element that has no text of its own.

### 2. Stop a style at the button

The word on the button looks odd in italics, because it's the only button that leans. Let's stop `italic` at the button.
**To stop an element from inheriting a property, set that property on the element.** Make this the last line in your
`button` rule:

```css
button {
    padding-left: 16px;
    padding-right: 16px;
    background: #d9a93f;
    color: #2b1d0c;
    font-style: normal;
}
```

`normal` means the letters don't lean. Your `button` rule now sets `font-style` on the button itself, so the button
doesn't inherit `italic` from the panel. The word inherits from the button, so it gets `normal`.

It's like the white chairs. They're in the yellow kitchen, but your list gives them their own colour.

**You should see:** the word *Accept* in *Feed the wolves* is upright again. The rest of that panel's text is still
italic.

**If you don't:** check that you added the line to the `button` rule, and not to `button:hover` or `button:disabled`.

### 3. Try to pass down a colour

Let's make the accepted quest's text pale green too, to match its panel. `color` is inherited, just like `font-style`.
So let's put it in the same rule. **It won't work yet**, and you'll fix it in the next step. Add `color` at the end of
the `.panel.accepted` rule, but don't save the file:

```css
.panel.accepted {
    background: darkolivegreen;
    border-color: yellowgreen;
    font-style: italic;
    color: #d5e8b0;
}
```

`#d5e8b0` is pale green. `font-style` worked from this rule, **so why won't `color`?** Look for rules that choose the
text in the panel. Make your guess, then save.

**You should see:** none of the text changes colour. *10* and *emeralds* are still cream, and *Feed the wolves* is still
gold. They're all still italic.

**If you don't:** if *10* and *emeralds* turned pale green, check that the `.panel text` rule is still in `quests.css`.

The panel's own colour **is** pale green now. But these rules set colours on the text inside it:

| The words | The rule that sets their colour |
|---|---|
| *10* and *emeralds* | `.panel text`, which makes them cream |
| *Feed the wolves* | `.panel .title`, which makes it gold |

**An element only inherits a value if nothing sets that property on the element itself.** These pieces of text have
their own colours, so they don't need the panel's. Neither of those rules sets `font-style`, so the text could
still inherit `italic`.

**The points don't matter here.** `.panel.accepted` has 20 points, and `.panel text` only has 11. But the cascade only
compares styles on the **same element**. One of these rules sets the panel's colour, and the other sets the text's, so
they aren't competing.

### 4. Move the colours to the containers

The rules for `text` and `.panel text` set colours on the text, so the text can't inherit them. Let's set those colours
on the containers instead. `text` made all the text gold, so gold can go on the board. `.panel text` made the text in
the panels cream, so cream can go on the panels. **Make all these changes before you save:**

1. Delete the whole `text` rule, but keep `text.new`:

```css
text {
    color: gold;
}
```

2. Delete the whole `.panel text` rule too:

```css
.panel text {
    color: #f4e9d8;
}
```

3. Make `color: gold;` the last line in the `.board` rule:

```css
.board {
    padding: 24px;
    gap: 12px;
    background: #2b2118;
    color: gold;
}
```

4. There are two `.panel` rules. In the **first** one, which starts with `flex-direction`, make `color: #f4e9d8;` the
   last line:

```css
.panel {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 10px;
    background: #3d2e20;
    color: #f4e9d8;
}
```

Nothing sets a colour on *Wolf quests* or *Come back tomorrow.* any more, so they inherit gold from the board. *10* and
*emeralds* inherit their colour from the reward, and the reward inherits its colour from the panel.

`.panel` makes every panel cream, and `.panel.accepted` makes an accepted one pale green. Both rules set the colour of
the **same element**, so now the points do matter. `.panel.accepted` has 20, and `.panel` has 10. **So what colour will
*10* and *emeralds* be?** Make your guess, then save.

**You should see:** in *Feed the wolves*, *10* and *emeralds* turn pale green. All the other text stays the same colour.
That's right, because the colours haven't changed. Only where they come from has.

**If you don't:**

- ***10* and *emeralds* are cream:** check that you deleted the `.panel text` rule.
- **They're gold:** check that you deleted the `text` rule.
- ***Wolf quests* is white:** check that `color: gold;` is in the `.board` rule. Text is white when it has no colour of
  its own and none to inherit.

Why is *Feed the wolves* still gold? `.panel .title` still sets its colour, so it doesn't inherit the panel's. We want
that, because gold makes the titles stand out.

Your containers now pass their colours down, so you don't need a rule for the text in each one.

---

## Control what's passed down

An element can be inside several containers, and each one can have its own value. You'll find out which value is passed
down. You'll also see a built-in style stop one, then use an inherited colour for a border.

### 5. See the closest colour win

One more rule sets a colour on the text in a panel. `.panel.new > .reward text` makes the new quest's reward gold. Let's
put that colour on the reward's container instead. In its selector, delete the space and `text` at the end. Leave the
rest of the rule as it is:

```css
.panel.new > .reward {
    color: gold;
}
```

This rule now chooses the **reward**, not its text. Nothing sets a colour on *5* and *emeralds*, so they'll inherit one.
Save the file, but don't accept *Find the lost wolf* yet. Its reward is still gold.

When you accept it, `.panel.accepted` makes its **panel** pale green. But this rule makes its **reward** gold, and the
reward is inside the panel. **What colour will *5* and *emeralds* be?** Make your guess, then press **Accept** on *Find
the lost wolf*.

**You should see:** *5* and *emeralds* turn italic, but **stay gold**. *Find the lost wolf* turns italic and stays gold
too, because of `.panel .title`.

**If you don't:** if *5* and *emeralds* turn pale green, check the selector. It has to be `.panel.new > .reward`, with
no space between `.panel` and `.new`.

**An element always inherits from the container it's directly inside.** *5* is directly inside the reward. The reward
has its own colour, so it doesn't need the panel's, and it passes gold on to *5*. Nothing sets `font-style` on the
reward. It inherits `italic` from the panel, and passes that on to *5* too.

It's the same in the house. The kitchen is yellow. If your list also says *Paint the cupboard blue*, the shelves in the
cupboard are **blue**. They match what they're in, and that's the cupboard, not the kitchen.

**Points can't change which container is closest.** Let's check with both quests still accepted. Add this rule at the
end of `quests.css`, then save:

```css
.reward {
    color: lightblue;
}
```

In *Feed the wolves*, *10* and *emeralds* turn **light blue**. `.reward` only has 10 points, and `.panel.accepted` has
20, but the reward is closer to the text than the panel is. In *Find the lost wolf*, *5* and *emeralds* **stay gold**.
Both `.reward` and `.panel.new > .reward` set the colour of the same reward. `.panel.new > .reward` has 30 points, so it
wins.

So two steps decide the colour of the text. **The cascade chooses each container's colour, then the text inherits from
the closest one.** Delete the `.reward` rule you added, and save again. Don't delete the one with `flex-direction`.

### 6. See a built-in style stop one

The heading and the titles have shadows, which make them easier to read. Let's give the rest of the text a smaller one.
`text-shadow` is inherited, so it can go on the board. Make it the last line in the `.board` rule, but don't save yet:

```css
.board {
    padding: 24px;
    gap: 12px;
    background: #2b2118;
    color: gold;
    text-shadow: 1px 1px 0px black;
}
```

Everything on your page is inside the board, including both buttons. **Will the word *Accept* have a shadow?** Make your
guess, then save.

**You should see:** *Come back tomorrow.* and the text in both rewards get small shadows. *Wolf quests* and the titles
keep their bigger ones. **The word *Accept* doesn't get one.**

**If you don't:** if none of the text has a new shadow, check the spaces in `1px 1px 0px black`.

*Wolf quests* and the titles keep their shadows because of your `#heading, .title` rule. But nothing in your stylesheet
sets `text-shadow` for buttons. To find out what does, look for `button` in the built-in styles. You read its rule in
[the built-in styles lesson](03-change-the-built-in-styles.md#1-find-the-rules-for-your-buttons). This is the line that
matters:

```css
button {
    text-shadow: none;
}
```

**So the built-in rule sets `text-shadow` on the button, and the button doesn't inherit the board's.** The word then
inherits `none` from the button.

You might expect your rule to win, because your rules beat the built-in ones. But that only happens when both rules set
a property on the **same element**. Yours is on the board, and the built-in one is on the button. **Any style set on an
element beats one it could inherit,** even if the style comes from a built-in rule or has 0 points.

Even `!important` doesn't change that. In the `.board` rule, change the line to
`text-shadow: 1px 1px 0px black !important;`, and save. The word *Accept* still doesn't have a shadow. `!important` only
helps a style on the **board** beat other styles on the **board**. Delete `!important`, and save again.

To give the words on the buttons a shadow, you'd need a rule that chooses the buttons, such as
`button { text-shadow: 1px 1px 0px black; }`. They're easier to read without one, so we'll leave them as they are.

### 7. Use the text colour for a border

The progress bar is dark, so its empty part is hard to see against the board. Let's put a thin line around it, in the
same gold as *Wolf quests*. You could write `gold` again. But if you changed the board's colour later, you'd have to
remember to change the line too.

`currentcolor` is a value that means *this element's own text colour*. Add a border to the `.bar` rule, below its
`height`:

```css
.bar {
    height: 10px;
    border: 1px solid currentcolor;
    background: #1b140e;
}
```

The bar has no text, but it still inherits gold from the board. **So for the bar, `currentcolor` means gold.** `border`
isn't inherited, but the colour it uses is.

**You should see:** a thin gold line around the progress bar.

**If you don't:** check that `currentcolor` is one word, with no hyphen.

Now see how far one colour can go. In the `.board` rule, change `color: gold;` to `color: lightblue;`, and save. *Wolf
quests*, *Come back tomorrow.* and the line around the bar **all turn light blue**. The rest of
the text doesn't. Your rules set its colour on the text itself, or on a container that's closer than the board.
**Change it back to `gold`, and save again.**

Only some properties accept `currentcolor`. `background` doesn't, for example. [Where currentcolor
works](../reference/units-and-colours.md#where-currentcolor-works) lists the ones that do.

Now the colour for *Wolf quests*, *Come back tomorrow.* and the line around the bar is in one place. That's what
inheritance is for!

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

- **To change the size of text, choose the text itself.** That's why your board has `.reward * { font-size: 16px; }`,
  not `.reward { font-size: 16px; }`.
- **To change the size of the word on a button, put `font-size` on the button,** such as `button { font-size: 16px; }`.
  The word is a part, so `*` doesn't choose it. It inherits the button's size instead.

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
| *Feed the wolves* | `color` | a rule that chooses it, `.panel .title` | gold |
| *10* | `color` | the reward. The reward gets it from the panel, which gets it from the first `.panel` rule | `#f4e9d8`, which is cream |
| *Come back tomorrow.* | `color` | the board, which gets it from the `.board` rule | gold |
| the word *Accept* | `color` | the button, which gets it from your `button` rule | `#2b1d0c`, which is dark brown |
| *Come back tomorrow.* | `font-size` | a built-in rule that chooses it, `*` | `20px` |
| *Come back tomorrow.* | `font-style` | its default value. Nothing sets it on the text or any of its containers | `normal` |
| *10* | `padding` | its default value. `padding` isn't inherited | `0` |

---

## Properties that are inherited

These are all the properties that are inherited. Most are for text, so you can put them on a container to change the
text inside it:

| Property | Try | What it does |
|---|---|---|
| `color` | `color: gold;` | sets the text's colour. It's also the colour that `currentcolor` means |
| `font-family` | `font-family: "mymod:ui/fonts/wolf.ttf";` | chooses the font. This one would be in your mod's `assets/mymod/ui/fonts` folder. [Use your own font](../styling/use-your-own-font.md) shows how |
| `font-size` | `font-size: 16px;` | sets the text's size. The built-in styles set it on every element, so [it's normally only inherited by parts](#why-font-size-is-different) |
| `font-weight` | `font-weight: bold;` | makes letters thicker, in a `UIText`. At the moment, text fields and editors don't use it |
| `font-style` | `font-style: italic;` | makes letters lean, in a `UIText`. At the moment, text fields and editors don't use it |
| `text-align` | `text-align: center;` | puts text on the `left`, in the `center` or on the `right` of its element |
| `white-space` | `white-space: nowrap;` | keeps text on one line. `normal` lets it use more than one |
| `line-height` | `line-height: 1.5;` | sets how tall a line is, compared with its `font-size`. A `TextField` uses it, but at the moment, a `UIText` doesn't |
| `text-shadow` | `text-shadow: 1px 1px 0px black;` | adds a shadow behind text. The lengths move it right and down, then set how blurry it is |
| `text-decoration-line` | `text-decoration-line: underline;` | draws a line under text. `overline` draws one above it, `line-through` draws one through it, and `none` removes them |
| `text-decoration-color` | `text-decoration-color: gold;` | sets the colour of that line. If nothing sets it, the line uses the text's own `color` |
| `text-stroke-width` | `text-stroke-width: 1px;` | draws an outline around letters, and sets how thick it is. The shorthand `text-stroke: 1px black` sets its thickness and colour |
| `text-stroke-color` | `text-stroke-color: black;` | sets the outline's colour. If nothing sets it, the outline uses the text's own `color` |
| `stroke-align` | `stroke-align: inset;` | puts the outline outside (`outset`), inside (`inset`) or on (`center`) the edges of the letters |
| `paint-order` | `paint-order: stroke;` | draws the outline behind the letters. With `normal` or `fill`, it's in front |
| `text-fill-color` | `text-fill-color: gold;` | fills letters with this colour, not `color`. Their outline doesn't use it |
| `text-offset` | `text-offset: 0px 1px;` | moves text right, then down, without moving its element. A negative length moves it the other way. If you only write one length, it only moves right or left |
| `caret-color` | `caret-color: gold;` | in a `TextField`, sets the colour of the line that shows where players are typing |
| `caret-width` | `caret-width: 2px;` | sets how thick that line is |
| `selection-color` | `selection-color: #d9a93f80;` | in a `TextField`, sets the colour behind the text that players select. The `80` makes it see-through |
| `cursor` | `cursor: pointer;` | changes the mouse pointer while it's over the element |
| `stroke` | `stroke: gold;` | sets the colour of the line that a `SceneMarker` draws |
| `stroke-width` | `stroke-width: 2px;` | sets how thick that line is |

**All the other properties aren't inherited**, including sizes, `padding`, `margin`, borders, backgrounds, `opacity` and
`transition`. `opacity`, `transform` and `filter` change how the elements inside look too, but those elements don't
inherit them. For any property, its entry on a reference page says if it's inherited.

**CSS variables are inherited too.** A CSS variable is a name you give to a value, such as `--gold`. If you set one on a
container, all the elements inside can use it. [Use CSS variables to reuse colours and
sizes](09-reuse-colours-and-sizes-with-variables.md) shows how.

---

## When a style isn't inherited

If an element doesn't inherit the value you expected, check these in order. Stop when you find the problem:

| Check | What to look for | How to fix it |
|---|---|---|
| **1. Is the property inherited?** | Look for it in [the table above](#properties-that-are-inherited) | if it isn't there, set it on the element itself |
| **2. Do your rules or Java set it on the element?** | Find each rule that chooses the element, even with `*`. Then look for `layout(...)`, `generalStyle(...)` or `style(...)` in your Java | remove the line that sets it. If you still need that line for other elements, give this element a value of its own |
| **3. Does a built-in rule set it on the element?** | Check the next table, or [the built-in rules](03-change-the-built-in-styles.md#read-the-built-in-rules) | set it on the element itself. You can't remove a built-in rule |
| **4. Does a closer container have its own value?** | Start at the container the element is directly inside, then check each container around it. Use checks 2 and 3 on each one | change the value on the closest one, or remove the line that sets it |

At the moment, CSS can't tell an element to inherit a property again. **Remove the styles that set it. If you can't, set
the value you want on the element itself.**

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

1. Accept *Find the lost wolf*, and its reward stays gold. Make *5* and *emeralds* pale green instead, with the same
   `#d5e8b0` as before. **Put the colour on the reward, not its text.** Add your rule at the end of `quests.css`. Before
   the quest is accepted, they should still be gold.
2. Suppose you add this rule at the end of `quests.css`. **Which words on the board will change?** Use the map to help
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

Here's the map of your finished board, to help with part 2:

```text
element .board
├─ text #heading                 Wolf quests
├─ element #quests
│  ├─ element .panel
│  │  ├─ text .title             Feed the wolves
│  │  ├─ element .reward
│  │  │  ├─ text .amount .new    10
│  │  │  └─ text                 emeralds
│  │  └─ button                  Accept
│  └─ element .panel .new
│     ├─ text .title             Find the lost wolf
│     ├─ element .reward
│     │  ├─ text .amount         5
│     │  └─ text                 emeralds
│     └─ button                  Accept
├─ element .bar
│  └─ element .progress
└─ text                          Come back tomorrow.
```

<details>
<summary>Answer</summary>

**1.** The reward has to be directly inside an accepted panel, so use `.panel.accepted > .reward`:

```css
.panel.accepted > .reward {
    color: #d5e8b0;
}
```

It sets the colour of the same reward as `.panel.new > .reward`, and **both have 30 points**. Your new rule is lower
down, so it wins. *5* and *emeralds* then inherit pale green from the reward.

**2.** *10*, *5*, both *emeralds* and the words on **both buttons** turn bold. They all inherit it. For example, *10*
inherits it from the reward, which inherits it from the panel, which inherits it from `#quests`. The words on the
buttons inherit it from their buttons. The titles look the same, because your `.title` rule already makes them bold.
*Wolf quests* and *Come back tomorrow.* aren't inside `#quests`, so they don't change.

**3.** *Wolf quests*, *Come back tomorrow.*, *10*, *5* and both *emeralds* turn red. Before, they all inherited their
colour. `*` chooses them, so now they have a colour of their own. It has 0 points, but that's enough to beat an
inherited value. These don't turn red:

- **The titles:** `.panel .title` chooses them too. It has 20 points, so it beats `*`.
- **The words on the buttons:** `*` doesn't choose them, because they're parts. They still inherit from their buttons,
  and your `button` rule beats `*` there, because it has 1 point.

The line around the progress bar turns red too. `*` gives the bar its own colour, and that's what `currentcolor` uses.

**You should see:** for part 1, *5* and *emeralds* turn pale green when you accept *Find the lost wolf*. For parts 2 and
3, the words change as described above.

**If you don't:** for part 1, check that the rule is below `.panel.new > .reward`. For parts 2 and 3, check that you
only have one of those two rules in the file at a time.

Before you start the next lesson, delete all three rules. Then your board will match the finished files below.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. This lesson only changed
`quests.css`. The other files are the same as in the last lesson.

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/quests.css</code></summary>

```css
.board {
    padding: 24px;
    gap: 12px;
    background: #2b2118;
    color: gold;
    text-shadow: 1px 1px 0px black;
}

#quests {
    gap: 8px;
}

.panel {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 10px;
    background: #3d2e20;
    color: #f4e9d8;
}

.title {
    flex-grow: 1;
}

.reward {
    flex-direction: row;
    align-items: center;
    gap: 6px;
}

.title {
    font-weight: bold;
}

#heading {
    font-size: 32px;
}

.panel.new {
    border: 2px solid gold;
    border-left-width: 8px;
}

text.new {
    background: darkgreen;
}

.panel > text {
    text-decoration-line: underline;
}

.reward * {
    font-size: 16px;
}

.panel.new > .reward {
    color: gold;
}

#heading,
.title {
    text-shadow: 2px 2px 0px black;
}

.panel.accepted {
    background: darkolivegreen;
    border-color: yellowgreen;
    font-style: italic;
    color: #d5e8b0;
}

button {
    padding-left: 16px;
    padding-right: 16px;
    background: #d9a93f;
    color: #2b1d0c;
    font-style: normal;
}

button:hover {
    background: #f0c865;
}

button:active {
    background: #b8862b;
}

button:disabled {
    background: #4a3d2a;
    color: #b8a88f;
}

.panel .title {
    color: gold;
}

.panel {
    border: 2px solid #5c4526;
}

.bar {
    height: 10px;
    border: 1px solid currentcolor;
    background: #1b140e;
}

.progress {
    width: 0%;
    height: 100%;
    background: gold;
    transition: width 0.5s ease-out;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/QuestBoard.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class QuestBoard extends UIElement {

    private final UIElement progress = new UIElement();
    private int accepted = 0;

    public QuestBoard() {
        addClass("board");

        UIText heading = new UIText("Wolf quests");
        heading.setId("heading");

        UIText feedAmount = amount("10");
        feedAmount.addClass("new");           // this quest isn't new, but its reward is
        UIElement feedPanel = questPanel("Feed the wolves", feedAmount);

        UIElement findPanel = questPanel("Find the lost wolf", amount("5"));
        findPanel.addClass("new");            // this whole quest is new

        UIElement quests = new UIElement();
        quests.setId("quests");
        quests.append(feedPanel, findPanel);

        progress.addClass("progress");

        UIElement bar = new UIElement();
        bar.addClass("bar");
        bar.append(progress);

        append(heading, quests, bar, new UIText("Come back tomorrow."));
    }

    // The number of emeralds in a quest's reward
    private static UIText amount(String emeralds) {
        UIText amount = new UIText(emeralds);
        amount.addClass("amount");
        return amount;
    }

    // One quest's panel: its title, its reward and an Accept button
    private UIElement questPanel(String quest, UIText amount) {
        UIText title = new UIText(quest);
        title.addClass("title");

        UIElement reward = new UIElement();
        reward.addClass("reward");
        reward.append(amount, new UIText("emeralds"));

        UIElement panel = new QuestPanel();
        Button accept = new Button("Accept");
        accept.onPressed.connect(() -> {
            panel.addClass("accepted");
            accept.setEnabled(false);
            accepted++;
            progress.layout(l -> l.widthPercent(accepted * 50));
        });
        panel.append(title, reward, accept);
        return panel;
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/QuestPanel.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;

public class QuestPanel extends UIElement {

    public QuestPanel() {
        addClass("panel");
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/QuestBoardApp.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class QuestBoardApp {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:quest_board")
            .title("Quest board")
            .window(w -> w.size(560, 340))
            .sheet("mymod:quests")        // assets/mymod/ui/styles/quests.css
            .routes(r -> r.page("main", app -> new QuestBoard()))
            .start("main")
            .build();

    private QuestBoardApp() {
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/QuestBoardPlugin.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.CrystalGuiPlugin;

public final class QuestBoardPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(QuestBoardApp.APP);
    }
}
```

</details>

<details>
<summary><code>src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin</code></summary>

```text
com.example.mymod.QuestBoardPlugin
```

</details>

---

## You can now

- use one line on a container to style all the text inside it
- work out where any element's value comes from: the element itself, its container or the property's default value
- stop an element from inheriting a style, and find out why it hasn't inherited one
- use `currentcolor` to give a border the same colour as an element's text

---

## Next

Your board only changes when players point at its buttons, press them or accept a quest. There are many more states,
such as one for when players type something a text box doesn't allow. Next, [Use states to style elements when they're
hovered, pressed or disabled](06-style-hovered-pressed-and-disabled-states.md) covers every state, and shows how to make
your own.
