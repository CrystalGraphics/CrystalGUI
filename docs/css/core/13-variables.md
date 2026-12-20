---
title: "Variables: reuse colours and sizes"
description: Give your quest board's colours and sizes names, so you can change each one everywhere, in one panel or from Java.
sidebar_position: 14
kind: lesson
---

# Variables: reuse colours and sizes

<!-- remake: python tools/studio/studio.py take css/core/13-variables -->

The [starter quest board](00-starter-quest-board.md) uses the same cream, `#f4e9d8`, in three rules: for the
board's text, the text in its search box and the outline around an **Accept** button that players reach with **Tab**.
Suppose you want a paler cream. You'd have to find all three and change each one. If you missed one, it wouldn't match
the others. It's the same for its gold, `#ffd257`, which is in four rules.

**A CSS variable is a name that you give to a value**, such as a colour or a size. Your rules use the name instead of
the value. When you change the value, **everything that uses the name changes too**.

In this lesson, you'll name the board's cream, its gold and one of its sizes. Then you'll use one line to light up the
title of the quest players point at, and another to turn an accepted quest's title yellow-green. At the end, Java will
use a variable to fill the progress bar.

Here's the board at the end of this lesson. *Feed the wolves* has been accepted, so it's dark olive green with a
yellow-green title. The mouse is over *Find the lost wolf*, so its title is pale gold:

<img src="../../../images/css/core/13-variables/finished.webp" alt="The board at the end of the lesson. Feed the wolves has been accepted, so it's dark olive green with a green border and a yellow-green title. The mouse is over Find the lost wolf, so its title is pale gold" width="636">

**Get ready to:**

- keep a colour or a size in one place, and use it in many rules
- change a variable in only one part of your board
- make one variable from another
- let Java choose a value, while CSS decides how to use it
- give a variable a value to start with, and choose how far it reaches, with `@property`

---

## Where you'd use it

Whenever one colour turns up in more than one place. These four cards have **the same stylesheet**. Each sets a single variable,
and its border, its name, its button and its glow all follow:

<p><img src="../../../images/css/core/13-variables/make.webp" alt="The same team card four times, in red, blue, green and purple. In each, the border, the name, the button and the glow are the same colour" width="880"></p>

<details>
<summary>The CSS for these</summary>

**The stylesheet, the same for all four**

```css
.card {
    width: 170px; height: 176px;
    align-items: center; justify-content: center; gap: 8px;
    border: 3px solid var(--team); border-radius: 22px; background: #1d2431;
    box-shadow: 0 0 16px var(--team);
}
.icon { font-size: 50px; }
.name {
    color: var(--team);
    font-size: 24px; font-weight: bold;
}
.go {
    padding: 5px 24px;
    border-radius: 14px; background: var(--team);
}
.go text {
    color: #1d2431;
    font-size: 17px; font-weight: bold;
}

/* and one line of its own for each card */
.card { --team: #ff6b5e; }
```

</details>

---

## What a CSS variable is

Here's a variable for the board's cream, and a rule that uses it. You'll add them to your board in step 1:

```css
:root {
    --quest-text: #f4e9d8;
}

.board {
    color: var(--quest-text);
}
```

There are three new pieces here: the name `--quest-text`, `var(...)` and `:root`. Before we take them one at a time,
here's the idea behind all three.

### Labelled pots of paint

Think of the decorator's list again. Suppose you want all the doors and window frames in the same colour. You could
write *white* on every line. Or you could **put a label on a pot of paint**, and use the label on your list:

> - Fill the pot labelled **trim** with white paint.
> - Paint the doors with **trim**.
> - Paint the window frames with **trim**.

If you decide to have blue doors and window frames instead, you only change the first line. The other two still say
**trim**, so they're both blue.

**A CSS variable is like the pot.** Its name is the label, and its value is the paint. `--quest-text: #f4e9d8;` fills
the pot, and `var(--quest-text)` paints with it.

### A name that starts with `--`

`--quest-text: #f4e9d8;` is written like a property and its value, such as `color: gold;`. The difference is who made
up the name. CSS made up `color`, and it already means something: the colour of the text. **You make up `--quest-text`
yourself**, and it means nothing until a rule uses it. So this line doesn't change how anything looks. It only fills
the pot.

**The two hyphens are how CSS tells your names from its own.** CSS never starts a property's name with `--`, so your
name can't clash with one of its properties, even one that's added later. Without them, CSS thinks you've written a
property. If you wrote `quest-text: #f4e9d8;` <!-- wrong -->, CrystalGUI would look for a property called `quest-text`,
find none, and skip the line. The game's log would have a message ending in `is no style property — skipping
declaration`.

### Using it with `var()`

To paint with the pot, put its name inside `var(...)`. `var(--quest-text)` means *"find the value of `--quest-text`,
and use it here"*. So the `.board` rule above is the same as writing `color: #f4e9d8;`.

Why not write `color: --quest-text;` <!-- wrong -->? Because then CSS would take `--quest-text` as the colour itself,
the way it takes `gold`. It isn't a colour, so the line wouldn't work. **`var()` is what tells CSS that this is a name
to look up, not a value.**

Where does CSS look? First on the element that the rule chooses, then on the element that one is inside, and so on,
all the way up. That's why the third piece, `:root`, matters.

### The root element

`:root` chooses the **root element**: the one element that isn't inside any other element. Everything else is inside
it. If you know web pages, it's like their `<html>` element.

In CrystalGUI, **each app has its own root element, called its `document`.** CrystalGUI makes it for your app, so it
isn't in your Java. For each window your app opens, the part below its title bar goes inside it, as an element called
`clientroot`, and your page goes inside that. Here's where your board is. Your Java decides the bottom of the tree, such as these lines from
`QuestPage.java`, which put *Emeralds* inside `words`, `words` inside the bottom row, and the bottom row inside the
panel:

```java
words.append(rewardLabel, itemName);
bottom.append(item, words, accept);
panel.append(title, details, bottom);
```

```text
document                 the root element, which :root chooses. CrystalGUI makes it
└─ clientroot            the part of the window that shows your page. CrystalGUI makes it
   └─ .board             your page, from QuestPage.java
      └─ #quests
         └─ .panel
            └─ .bottom
               └─ .words
                  └─ .item-name     Emeralds
```

Here's the same thing on the screen. All three fill the window below its title bar, so their outlines are drawn a little
apart, to show that they're three different elements, one inside another:

<img src="../../../images/css/core/13-variables/root-map.webp" alt="The board's window with three numbered outlines, one just inside another: the document, clientroot and the board, which all fill the window below its title bar" width="880">

1. **`document`**, the root element, which `:root` chooses
2. **`clientroot`**, the part of the window that shows your page
3. **`.board`**, your page

### Why we set it on `:root`

You've already seen `color` passed down from a container to its contents. **Every CSS variable is inherited in the same
way.** So when `:root` sets `--quest-text` on the `document`, every element in the tree above inherits it, all the way
down to `.item-name`. `.board` uses it for its `color`.

**An element can use any variable that's set on it, or on any element it's inside.** It doesn't matter which rule uses
the variable, or where the two rules are in your stylesheet. The only thing that matters is which elements they choose.

That's why `:root` is the place for variables your whole app uses. Everything in your app is inside its root element,
so **every element in your app can use a variable set there**: every page, every window, and the tooltips that open
outside your page. If you set `--quest-text` on `.board` instead, only the board and its contents could use it.
[Where to set a variable](#where-to-set-a-variable) compares the places you can set one.

Another app has a root element of its own, so it can't use your app's variables. [Lesson 15, Themes: recolour your whole app at once](15-themes.md) shows variables that every app
can use.

---

## What you'll do

This lesson's steps are in four sections. Each one ends with something that works, so you can stop there and come back
later:

1. [Keep each value in one place](#keep-each-value-in-one-place)
2. [Change a variable in part of your board](#change-a-variable-in-part-of-your-board)
3. [Let Java choose a value](#let-java-choose-a-value)
4. [Set rules for a variable](#set-rules-for-a-variable)

After the steps, there's everything else you might need to look up, such as [where to set a
variable](#where-to-set-a-variable), [ways to use one](#ways-to-use-a-variable) and [what to check when one doesn't
work](#when-a-variable-doesnt-work).

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** You'll use inheritance, which
  [Lesson 7, Inheritance: pass styles down to what's inside](07-inheritance.md) explains in
  full.
- **A fresh copy of [the starter quest board](00-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. When a step asks you to guess,
  wait until you've guessed before you save. Save all your other changes straight away.
- **`QuestPage.java`,** in `src/main/java/com/example/wolfquest/`. You'll only change it in step 9.

---

## Keep each value in one place

First, you'll give three values names, without changing how the board looks. Then you'll see how much you can change
with one line.

### 1. Name the cream

Let's keep the cream in one place. Add this rule near the **very top** of `quest.css`, below the first comment and
above `.board`:

```css
:root {
    --quest-text: #f4e9d8;
}
```

`:root` puts the variable on your app's root element, so [every element in your app can use
it](#why-we-set-it-on-root). The rule could go anywhere in the file. At the top, it's easy to find when you want to
change a colour.

Now use the variable in place of all three `#f4e9d8`s. They're in `.board`, `.accept:focus-visible` and `textfield`:

```css
.board {
    padding: 24px;
    gap: 12px;
    background: #140f0a;
    color: var(--quest-text);
}

.accept:focus-visible {
    outline: 2px solid var(--quest-text);
    outline-offset: 2px;
}

textfield {
    padding: 6px;
    border: 1px solid #5c4526;
    border-radius: 8px;
    background: #1b140e;
    color: var(--quest-text);
}
```

In the `.accept:focus-visible` rule, the variable is **only part of the value**. `var(--quest-text)` is replaced by the
cream, so CrystalGUI uses `2px solid #f4e9d8`. Save the file.

**You should see:** nothing changes. That's right, because the colours are the same. Only where they come from has
changed.

**If you don't:** if the details in the panels change colour, check the name. It has to be **exactly** the same where
you set the variable and where you use it.

Now see what one line can do. In the `:root` rule, change `#f4e9d8` to `lightblue`, and save. Both quests' details turn
light blue, and so do the checkbox's words, because they inherit the board's colour. *Search quests* turns a darker
blue, because CrystalGUI makes a hint half as bright. Click an empty part of the board, then press **Tab** until you
reach an **Accept** button, and its outline is light blue as well:

<img src="../../../images/css/core/13-variables/step-1.webp" alt="The board with --quest-text set to lightblue. The details and the checkbox's words are light blue, the hint is a darker blue, and the outline around the Accept button reached with Tab is light blue" width="636">

**Change it back to `#f4e9d8`, and save again.**

### 2. Name the gold

The board's gold, `#ffd257`, is in four rules, so let's name it too. Add another line to the `:root` rule:

```css
:root {
    --quest-text: #f4e9d8;
    --quest-highlight: #ffd257;
}
```

Now use it in these four rules. Only change the line that's shown for each one:

| In this rule | Change this | To this |
|---|---|---|
| `#heading` | `color: #ffd257;` | `color: var(--quest-highlight);` |
| `.title` | `color: #ffd257;` | `color: var(--quest-highlight);` |
| `.count` | `color: #ffd257;` | `color: var(--quest-highlight);` |
| `.progress` | `background: #ffd257;` | `background: var(--quest-highlight);` |

Save the file. The board looks exactly the same, as it did in step 1.

Why is it called `--quest-highlight`, and not `--gold`? Imagine that you change it to red. Then `--gold` would mean red,
which would be confusing. **Name a variable for its job, not its value.** Then the name is still right, whatever you
change the value to.

Let's check that it works. In the `:root` rule, change `#ffd257` to `tomato`, which is a bright red, and save.

**You should see:** *Wolf quests*, both titles and *0 of 2* turn red. If you've accepted a quest, so does the filled
part of the progress bar. The **Accept** buttons and the gold frames and borders don't change, because they use other
golds, such as `#d9a93f` and `#c9a15a`. Here's the board after accepting *Feed the wolves*:

<img src="../../../images/css/core/13-variables/step-2.webp" alt="The board with --quest-highlight set to tomato, after accepting Feed the wolves. Wolf quests, both titles, 1 of 2 and the filled part of the bar are red. The Accept buttons are still gold" width="636">

**If you don't:** if one of them is still gold, find its rule in the table, and check that it uses
`var(--quest-highlight)`.

Four rules now share one colour, so you can change them all with one line. Change `tomato` back to `#ffd257`, and save
again.

### 3. Name a size

A variable can hold any value you could write in CSS, not only a colour. The board leaves a `12px` gap between its
rows, between its two panels, and between the emeralds, the words and the button in each bottom row. Let's give that
size a name too:

```css
:root {
    --quest-text: #f4e9d8;
    --quest-highlight: #ffd257;
    --quest-space: 12px;
}
```

`gap: 12px;` is in three rules: `.board`, `#quests` and `.bottom`. **Change all three of those lines** to this:

```css
    gap: var(--quest-space);
```

Save the file. Then change `12px` to `4px` in the `:root` rule, and save again.

**You should see:** nothing changes the first time you save. With `4px`, the board's rows move closer together. So do
the two panels, and the emeralds, the words and the button in each bottom row. The search box and the checkbox stay
as far apart as before, because `.options` has its own `gap` of `16px`. Here's the board with `12px`, then with `4px`:

<img src="../../../images/css/core/13-variables/step-3.webp" alt="The board twice. With --quest-space at 12px, the rows, the panels and the bottom rows' contents are 12 pixels apart. With 4px, they're closer together" width="880">

**If you don't:** look for any `gap: 12px;` lines that you missed.

Change `4px` back to `12px`, and save again. The board's cream, its gold and its main gap are now all at the top of
your stylesheet, where you can change each one with a single line.

---

## Change a variable in part of your board

So far, each variable has had the same value on the whole board. But a variable can have a **different** value in one
part of it. That's when variables really save you work.

### 4. Light up the quest players point at

When players point at a quest, nothing on its panel changes. Let's light up its title, so they can tell which quest
they're looking at. The title's colour comes from `--quest-highlight`, so **you only need to change that variable, on
the panel**. Add this rule, but don't save yet:

```css
.panel:hover {
    --quest-highlight: #fff0a8;
}
```

This says ***"Find every element with the class panel, but only while the mouse is over it. For it and everything
inside it, make quest-highlight pale gold."***

`:root` still makes `--quest-highlight` gold. **When you point at *Find the lost wolf*, which of these will turn pale
gold: *Wolf quests*, the *Feed the wolves* title, the *Find the lost wolf* title, or *0 of 2*?** Once you've chosen,
save the file, and point at the details in *Find the lost wolf*.

**You should see:** the *Find the lost wolf* title turns pale gold. Everything else stays gold, including *Wolf quests*
and *Feed the wolves*. When you point at *Feed the wolves* instead, its title lights up:

<img src="../../../images/css/core/13-variables/step-4.webp" alt="The board with the mouse over Find the lost wolf. Its title is pale gold, and everything else that was gold still is" width="636">

**If you don't:** check that there's no space in `.panel:hover`, and the spelling of the name, with both hyphens at the
start.

Everything in that panel now has two places it could get `--quest-highlight` from: the root element, where it's gold,
and the panel, where it's pale gold while you point at it. **It uses the value from the closest one.** That's how
inherited colours work too.

It's as if each room can have its own pot with the same label:

> - Fill the pot labelled **trim** with white paint.
> - **In the kitchen**, fill the pot labelled **trim** with blue paint.
> - Paint the doors with **trim**.

The kitchen's doors are blue, including the doors on its cupboards. All the other doors are white. **The decorator uses
the closest pot with that label.**

**Points don't matter between different elements.** Suppose you add `#quests { --quest-highlight: tomato; }`, which has
100 points. Both titles would turn red, because `#quests` is closer to them than the root element is. But the title
you point at would **still turn pale gold**. Its own panel is closer still, even though `.panel:hover` only has 20
points.

### 5. Let an accepted quest change it

When players accept a quest, its panel doesn't change. Let's turn an accepted quest's panel dark olive green, and its
title yellow-green. Add this rule below `.panel:hover`:

```css
.panel.accepted {
    --quest-highlight: yellowgreen;
    background: darkolivegreen;
}
```

While players point at an accepted quest, `.panel:hover` says that `--quest-highlight` is pale gold, and
`.panel.accepted` says it's yellow-green. **Which one wins?** This time, both rules set the variable on the **same
element**. When you've decided, save the file. Accept *Feed the wolves*, and keep pointing at its panel.

**You should see:** the panel turns dark olive green, and its title turns yellow-green, even while you point at it. The
progress bar's filled part stays gold, because the bar isn't inside a panel:

<img src="../../../images/css/core/13-variables/step-5.webp" alt="The board after accepting Feed the wolves, with the mouse over it. Its panel is dark olive green, and its title is yellow-green" width="636">

**If you don't:** if the title is pale gold while you point at it, check that `.panel.accepted` is **below**
`.panel:hover` in the file.

**When rules set the same variable on the same element, the cascade chooses one, as it does for any property.** Both
selectors have 20 points, and `.panel.accepted` is lower down, so it wins. Everything in the panel then inherits
yellow-green.

So finding a variable's value takes two steps, as it did for colours in [Lesson 7, Inheritance: pass styles down to what's inside](07-inheritance.md#4-move-a-colour-to-a-container-and-see-the-closest-one-win).
**First, the cascade chooses a value for each element that sets the variable. Then each element uses the closest one.**

### 6. Make one variable from another

The titles share `--quest-highlight` with *Wolf quests*, *0 of 2* and the bar, so you can't give the titles a colour of
their own. Let's give them a variable of their own. To start with, it'll have the same value as `--quest-highlight`.
**You can use `var(...)` when you set another variable.** Make this the first line in the `.panel` rule:

```css
.panel {
    --quest-title: var(--quest-highlight);
    flex-grow: 1;
    padding: 16px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    gap: 10px;
    background: #2b2118;
}
```

Now use it in the `.title` rule:

```css
.title {
    color: var(--quest-title);
    font-size: 22px;
    font-weight: bold;
}
```

Save the file. Then close the board's window and open it again, so neither quest has been accepted.

**You should see:** the same colours as at the end of step 4. Both titles are gold, and the one you point at turns pale
gold.

**If you don't:** check that you added the new line to the `.panel` rule, and spelled `--quest-title` the same way in
both rules.

But why is the new line in the `.panel` rule, when your other variables are in `:root`? Let's try it in `:root`. Move
the whole `--quest-title` line out of the `.panel` rule, and make it the last line in the `:root` rule. A panel you
point at still makes `--quest-highlight` pale gold. **What colour will its title be now?** Make your guess, then save,
and point at a panel.

**The title stays gold.** CrystalGUI works out `var(...)` **on the element that the line is set on**. `:root` sets it
on the root element, where `--quest-highlight` is gold, so `--quest-title` becomes gold there. Every element inside
inherits **gold**, not the instruction to use `--quest-highlight`.

Think of the pots again. Suppose the main pot of **trim** has white paint in it, and you use it to fill a pot labelled
**titles**. Then the kitchen gets its own pot of **trim**, with blue paint. That doesn't change the **titles** pot,
which still has white paint in it.

Here's the title of the panel you point at, first with `--quest-title` in the `.panel` rule, then in the `:root` rule:

<img src="../../../images/css/core/13-variables/step-6.webp" alt="Find the lost wolf with the mouse over it, twice. With --quest-title on .panel, its title is pale gold. With it on :root, its title is gold" width="880">

**Move the `--quest-title` line back to the top of the `.panel` rule, and save again.** The title you point at turns
pale gold again. The `.panel` rule chooses every panel, so **each panel works out its own title colour**. When you make
a variable from another one, set it on an element that has the value you want to use.

One variable now colours the heading, the count and the bar, and another colours the titles. They match until you
decide to change one of them.

**A colour variable can also be a mix of another one.** `color-mix()` mixes two colours, as you'd mix paint from two
pots. For example, `--quest-title: color-mix(in srgb, var(--quest-highlight) 70%, white);` would make each title 70% of
its panel's highlight and 30% white, so a paler version of it. `in srgb` says how to mix them: by their red, green and
blue. Here are the titles with that line, with the mouse over *Find the lost wolf*:

<img src="../../../images/css/core/13-variables/color-mix.webp" alt="Both quests with each title a mix of its highlight and white. The titles are paler, and Find the lost wolf's, with the mouse over it, is palest" width="880">

[Mix two colours](../reference/values/colours.md#mix-two-colours) has the other ways, and more examples.

---

## Let Java choose a value

You've used variables to share values between rules. They can also pass a value **from Java to your rules**.

### 7. Use a variable that has no value

The starter's Java sets the progress bar's width, as [Lesson 6, The cascade: decide which rule wins](06-cascade.md#6-see-javas-width-win) shows. It's like a bookcase that the
builder has fixed into the wall, so no normal rule can change it. **There's a better way. Java can say how much of the
bar should be filled, and your CSS can decide how to show it.** The builder only fills a pot, and your list decides
where to use it.

Let's start with the CSS. In the `.progress` rule, replace `0%` with a variable called `--quest-done`:

<!-- sets --quest-done: 50% -->

```css
.progress {
    width: var(--quest-done);
    height: 100%;
    border-radius: 5px;
    background: var(--quest-highlight);
    transition: width 0.5s ease-out;
}
```

**This won't work yet**, because nothing gives `--quest-done` a value. You'll fix that in the next step. Neither quest
has been accepted, so the bar should be empty. **How much of it do you think will be gold?** Make your guess, then save.

**You should see:** the **whole** bar turns gold, as if players had finished every quest:

<img src="../../../images/css/core/13-variables/step-7.webp" alt="The status strip with 0 of 2, but the whole bar is gold" width="880">

**If you don't:** if only part of the bar is gold, you've already accepted a quest, so Java has set its width. Close the
board's window and open it again.

Now look at the game's log. There's a message like this one:

```text
wolfquest:quest:154 '.progress { width }' uses '--quest-done', which nothing sets
```

`154` is the line where the rule starts, so yours may be a different number.

**A line that uses a variable with no value still wins in the cascade, but it doesn't give the property a value.** So
CrystalGUI does the same as when no rule sets the property. If the property is inherited, the element inherits a value.
Otherwise, it uses the property's default value. `width` isn't inherited, and its default value is `auto`. Here, that
makes the gold part as wide as the bar.

### 8. Add a fallback

Until Java gives `--quest-done` a value, the gold part should be `0%` wide. **You can write a value to use when the
variable doesn't have one.** It goes after the name, with a comma in between:

```css
.progress {
    width: var(--quest-done, 0%);
    height: 100%;
    border-radius: 5px;
    background: var(--quest-highlight);
    transition: width 0.5s ease-out;
}
```

`0%` is called a **fallback**. You can read this line as ***"Make the width quest-done. If that has no value, make it
0%."*** On your own list, it could say *"Paint the doors with **trim**. If there isn't a pot with that label, use
white."*

**You should see:** the bar is empty again:

<img src="../../../images/css/core/13-variables/step-8.webp" alt="The status strip with 0 of 2, and the bar is empty" width="880">

**If you don't:** check the comma after `--quest-done`, and make sure both the name and `0%` are inside the brackets.

You might have seen fallbacks before, in the built-in rules for buttons, which have values like
`var(--button-bg, #9A9A9A)`. **If `--button-bg` has no value, buttons are grey instead of see-through.**

### 9. Let Java set the variable

Now Java can give `--quest-done` a value. In `QuestPage.java`, find this line in `questPanel(...)`:

```java
            progress.layout(l -> l.widthPercent(accepted * 100 / QUESTS));
```

Replace it with this one:

```java
            progress.setVariable("--quest-done", accepted * 100 / QUESTS + "%");
```

`setVariable(...)` sets a CSS variable on an element, for that element and everything inside it. Here, the element is
`progress`, the gold part of the bar.

- **The first part is the variable's name.** It has to start with `--`, as it does in CSS.
- **The second part is its value**, written as text, the same way as in CSS. `accepted * 100 / QUESTS` is a number,
  and `+ "%"` puts a percent sign after it. With one accepted quest, the value is `50%`.

Save the file and restart the game. Open **Wolf quest**, then press **Accept** on one of the quests.

**You should see:** the gold part grows smoothly until it fills half the bar. When you accept the other quest, it fills
the whole bar. This looks the same as before, but now your CSS decides how to use the value.

**If you don't:**

- **The bar stays empty:** check that the name is exactly `--quest-done` in both files, and that there are quotation
  marks around it in Java.
- **The bar jumps instead of growing smoothly:** check that the fallback is `0%`, with the percent sign.

Now check that CSS is in charge. Keep the window open, with at least one quest accepted. In the cascade lesson, this
rule couldn't change a width that was set in Java. Add it at the end of `quest.css`, and save:

```css
.board .bar .progress {
    width: 10%;
}
```

Here's the status strip after accepting one quest, first without the rule, then with it:

<img src="../../../images/css/core/13-variables/step-9.webp" alt="The status strip after one quest is accepted, twice. On its own, half the bar is gold. With the extra rule, only a tenth of it is" width="880">

**This time, the gold part shrinks to `10%`.** Java doesn't set the width any more. It only gives a value to a variable,
and this rule doesn't use that variable. Delete the rule, and save again.

Java now says how many quests have been accepted, and your CSS decides how to show it!

---

## Set rules for a variable

A variable has two habits you haven't had a say in yet. **Until something sets it, it has no value at all**, which is how
the whole bar turned gold in step 7. And **once something does set it, everything inside that element gets it too**, whether
you wanted that or not. `@property` gives you a say in both.

Think of a school uniform list with a blank on it: *Jumper colour: ____*. The school adds two notes underneath: *if you
leave it blank, it's navy*, and *your choice is for this child only, not their brothers and sisters*. Nobody has picked a
colour yet. They've said how the blank behaves. **`@property` is those two notes, for a variable.**

### 10. Give it a value to start with

Let's put a variable in charge of the border round each quest, so a quest can have its own. In the `.panel` rule, change the
colour in `border`:

```css
.panel {
    --quest-title: var(--quest-highlight);
    flex-grow: 1;
    padding: 16px;
    border: 2px solid var(--quest-frame);
    border-radius: 14px;
    gap: 10px;
    background: #2b2118;
}
```

If you save now, the borders disappear, because nothing sets `--quest-frame`. You could write a fallback, as in step 8, but
then you'd have to repeat it in every rule that uses the variable. Instead, say once what it starts as. Add the second rule here to
the end of `quest.css`. (`.note` is already there, so you can find the place.) Then save:

```css
.note {
    color: #b8a88f;
    font-size: 14px;
}

@property --quest-frame {
    syntax: "<color>";
    inherits: true;
    initial-value: #c9a15a;
}
```

| Line | What it says |
|---|---|
| `syntax: "<color>";` | what kind of value this variable is meant to hold: here, a colour |
| `inherits: true;` | if an element sets it, the elements inside get that value too. It's what variables do anyway |
| `initial-value: #c9a15a;` | what it is wherever nobody has set it |

**You should see:** both quests have their gold borders, the same as before you started.

**If you don't:** if there are no borders, search the game's log for `@property`. All three lines have to be there, with the
quotes round `<color>`, or CrystalGUI skips the whole rule and says so.

### 11. Watch a value leak

*Feed the wolves* is the easy quest, so let's give it a green border. The panel already draws its border with
`--quest-frame`, so we only change what that is, for that one panel. The dark row at the bottom of each quest could use
`--quest-frame` too, so it always matches. Add the first rule at the end of the file, and change one line in `.bottom`:

```css
.panel:first-child {
    --quest-frame: #7be08a;
}

.bottom {
    flex-direction: row;
    align-items: center;
    gap: var(--quest-space);
    padding: 10px;
    border: 1px solid var(--quest-frame);
    border-radius: 10px;
    background: #1b140e;
}
```

No rule sets `--quest-frame` on either row. **What colour will each row's border be?** Make your guess, then save.

**You should see:** *Feed the wolves* has a green border, **and so does the row inside it**. *Find the lost wolf* and its row
are gold:

<img src="../../../images/css/core/13-variables/step-11.webp" alt="The two quest panels. Feed the wolves has a green border, and the row inside it has a green border too. Find the lost wolf's border and row are gold" width="880">

**If you don't:** if neither row changed, the line you edited is in another rule. `.bottom:hover .item` is nearby, and looks
similar.

The row is inside a panel that set `--quest-frame` to green, so it inherited the green. That's often exactly what you want:
it's how one line recoloured a whole title in step 4.

### 12. Stop it

Suppose it isn't what you want here. Green means *this quest is easy*, and that's about the quest, not about its reward. In
your `@property` rule, change one word:

```css
.note {
    color: #b8a88f;
    font-size: 14px;
}

@property --quest-frame {
    syntax: "<color>";
    inherits: false;
    initial-value: #c9a15a;
}
```

**You should see:** *Feed the wolves* keeps its green border, and the row inside it turns gold:

<img src="../../../images/css/core/13-variables/step-12.webp" alt="The two quest panels. Feed the wolves still has a green border, and the row inside it has a gold border. Find the lost wolf's border and row are both gold" width="880">

**If you don't:** check you changed `inherits` and not `syntax`.

With `inherits: false`, the panel's green stays on the panel. Nothing sets `--quest-frame` on the row, so the row gets the
starting value.

**Most variables don't need `@property`.** Reach for it when one is used in many rules and needs the same fallback in all of
them, or when a value keeps turning up further in than you meant. [@property](../reference/values/registered-variables.md#property)
has what else `syntax` can say.

---

## Where to set a variable

You don't have to read the rest of these sections now. They're here for when you need to look something up. **Where you
set a variable decides which elements can use it:**

| Where you set it | Try | Which elements can use it |
|---|---|---|
| on the root element | `:root { --quest-highlight: gold; }` | everything in your app, from any of its stylesheets. That includes tooltips, which open outside your page |
| on a container | `.board { --quest-highlight: gold; }` | the container, its parts and everything inside it. A tooltip can't use it, even if it's for a button inside the container |
| on one element | `.title { --quest-highlight: gold; }` | that element and everything inside it. Its **container** can't use it |
| on an element with a state | `.panel:hover { --quest-highlight: #fff0a8; }` | the panel and everything inside it, but only while the mouse is over the panel |
| in Java | `panel.setVariable("--quest-highlight", "gold");` | the panel and everything inside it |

- **Don't set a variable on [\*](../reference/selectors/selectors.md#everything).** `*` sets it on every element it chooses, so those elements don't inherit it. If
  `* { --quest-highlight: tomato; }` were on your board, the title of the quest you point at would turn red, even though
  its panel makes the variable pale gold.
- **In a [scoped stylesheet](12-scoped-styles.md), `:root` doesn't work,**
  because the root element isn't in the scope. Set the variable on the scope itself, such as `.tip`.

### Share variables between stylesheets

If you set a variable on `:root`, **all of your app's stylesheets can use it**. For example, you could keep your
variables in `shared.css`, and use them in `quest.css`. You don't need to change your board:

```java
            .sheet("wolfquest:shared", "wolfquest:quest")        // shared.css sets them, and quest.css uses them
```

It also works if the stylesheet that sets them comes last. If **both** files set the same variable on `:root`, they
disagree, so the cascade chooses one. The selectors are the same, so the one in the last stylesheet wins.

**If `shared.css` is turning into a set of colours for your whole look, make a theme instead.** [The next
lesson](15-themes.md) shows how. A theme is made for this job, and it can do much
more than `shared.css`:

- **It reaches your window's title bar,** which no rule in your stylesheets can change.
- **CrystalGUI's own elements use its variables,** such as buttons, tooltips, menus and dialogs, so they match your
  board.
- **Your app, one of its windows or one element can switch to another theme while your app is running,** and players can
  choose a theme of their own.
- **It can start from another theme,** so you only set the colours that are different.

Keep `shared.css` for values that only your own rules use, such as the gaps on your board.

### Choose a good name

- **Capital letters matter.** `--quest-title` and `--Quest-title` are different variables.
- **Use letters, numbers, `-` and `_`** after the two hyphens, but no spaces.
- **Start your names with a word of your own, such as `--quest-`.** CrystalGUI has variables too, such as `--accent` and
  `--button-bg`. If you set one of those, you can also change CrystalGUI's own elements. [The next
  lesson](15-themes.md) explains where they come from, and how to change them on
  purpose.

---

## Ways to use a variable

You can use a variable for a whole value, or for part of one. Each example sets a variable on `:root`, then uses it.
**You can use any of these in any rule, as long as the property accepts the finished value:**

| Use it for | Set it | Use it | The finished line |
|---|---|---|---|
| a whole value | `--quest-space: 12px;` | `gap: var(--quest-space);` | `gap: 12px;` |
| part of a value | `--quest-edge: #5c4526;` | `border: 2px solid var(--quest-edge);` | `border: 2px solid #5c4526;` |
| several values at once | `--quest-sides: 4px 8px;` | `padding: var(--quest-sides);` | `padding: 4px 8px;` |
| a whole shorthand | `--quest-line: 2px solid gold;` | `border: var(--quest-line);` | `border: 2px solid gold;` |
| part of a function | `--quest-fade: gold, black;` | `background: linear-gradient(var(--quest-fade));` | `background: linear-gradient(gold, black);` |
| part of a transition | `--quest-speed: 0.3s ease-out;` | `transition: color var(--quest-speed);` | `transition: color 0.3s ease-out;` |
| another variable | `--quest-row-gap: var(--quest-space);` | `row-gap: var(--quest-row-gap);` | `row-gap: 12px;`, if `--quest-space` is `12px` |

**A fallback goes after the first comma:**

| Fallback | What happens if `--quest-title` has no value |
|---|---|
| `var(--quest-title, gold)` | it uses `gold` |
| `var(--quest-title, var(--quest-text))` | it uses `--quest-text` |
| `var(--quest-title, var(--quest-text, white))` | it uses `--quest-text`. If that has no value either, it uses `white` |
| `linear-gradient(var(--quest-fade, gold, black))` | if `--quest-fade` has no value, it uses `gold, black`. Everything after the first comma is the fallback, including any other commas |

**A fallback is only used when the variable has no value.** It doesn't help if the variable has a value that the
property can't use. For example, `color: var(--quest-space, gold)` doesn't work, because `12px` <!-- wrong -->
isn't a colour. Then the property isn't set, as in step 7.

- **`em` is worked out on the element that uses it.** If you set `--quest-pad: 2em`, then `padding: var(--quest-pad)` is
  `40px` on an element with `20px` text, and `32px` on one with `16px` text.
- **To use an element's own text colour, you don't need a variable.** Use
  [currentcolor](07-inheritance.md#6-use-the-text-colour-for-a-border) instead.
- **To remove a variable's value from an element and everything inside it, use `initial`**, as in
  `--quest-title: initial;`. Any lines that use the variable there then use their fallbacks. An element further inside
  can still set it again.

### What variables can't do

| What you can't do | An example that doesn't work | What to do instead |
|---|---|---|
| use a variable as a property or a selector | `var(--quest-property): gold;` | write the property or the selector itself |
| add a unit to a number | `--quest-size: 4;` then `padding: var(--quest-size)px;`. That makes `4 px`, with a space | put the unit in the variable: `--quest-size: 4px;` <!-- wrong --> |
| use a name without `var(...)` | `color: --quest-title;` | `color: var(--quest-title);` <!-- wrong --> |
| give a variable its own transition | `transition: --quest-title 0.3s;` | put the transition on the property that uses it, such as `transition: color 0.3s;`. Then the colour changes smoothly when the variable changes |
| make variables from each other in a circle | `--quest-a: var(--quest-b);` and `--quest-b: var(--quest-a);` on the same element | give one of them a real value. Until you do, neither has one, even if you add fallbacks to those two lines. A property that uses one of them can still use its own fallback |

---

## Which value an element uses

When an element uses a variable, CrystalGUI looks for its value in this order, and stops when it finds one:

1. **On the element itself.** If more than one of these sets the variable there, the first one in this list wins:
   1. a rule with `!important`, such as `--quest-title: gold !important;`
   2. your Java, with `setVariable(...)`
   3. any other rule. If there's more than one, the cascade chooses, as in step 5
2. **On the element it's directly inside,** then the one that's inside, and so on, up to the root element. The
   closest value wins, as in step 4. A part looks at the element it belongs to.
3. **In the fallback**, if there is one.

If there's no value at all, the property isn't set, as in step 7. The player's theme can set variables too, and
[Lesson 15, Themes: recolour your whole app at once](15-themes.md) shows where it fits in.

---

## Set and read variables in Java

You can set, remove or read a variable on any element:

```java
panel.setVariable("--quest-highlight", "skyblue");                // set it here
panel.setVariable("--quest-title", "var(--quest-highlight)");     // make it from another one
panel.setVariable("--quest-highlight", null);                     // remove the value that Java set

String highlight = panel.variable("--quest-highlight");           // what it is on this panel, or null
```

- **`null` only removes the value that Java set on that element.** The element then uses whichever value comes next in
  [the list above](#which-value-an-element-uses).
- **`variable(...)` gives you the finished value**, wherever it was set. If it's `var(--quest-highlight)`, and that's
  `skyblue`, you get `skyblue`. If it has no value, you get `null`.
- **A change takes effect in the next frame.** If you call `setVariable(...)` and then `variable(...)` straight away,
  you can still get the old value.
- **`setVariable(...)` throws an `IllegalArgumentException`** if the name doesn't start with `--` or is only `--`, or if
  there's a mistake in a `var(...)`, such as `var(quest-title)`.

---

## When a variable doesn't work

Find what you see, then check what might be causing it. Each message starts with the stylesheet and the line where the
rule starts, such as `wolfquest:quest:154`:

| What you see | What to check |
|---|---|
| **The log says a line `uses '--quest-title', which nothing sets`** | the name, including its capital letters. If it's right, find where it's set. The element that uses it has to be that element, or be inside it. If it's normal for the variable to have no value, add a fallback |
| **The log says a line `is '12px', which the property does not take`** | the variable's value. The message shows the line's value after each `var(...)` was replaced. Here, a property such as `color` was given a size |
| **The log says a line `has a malformed var()`** | the brackets. The name needs two hyphens at the start, and any fallback needs a comma before it |
| **The log says `':root { quest-title }' is no style property`** | the hyphens. The name of a variable needs two at the start |
| **The wrong value is used** | whether the variable is also set somewhere closer, on the element itself or on a container. Look for `*` in your rules and `setVariable(...)` in your Java |
| **A variable made from another one doesn't change** | which element sets it. It's worked out there, so it can't use a value that's set further in. Set it on the element that has that value, as in step 6 |
| **You changed a variable, but an element's colour didn't change** | whether the element uses the variable, or inherits a colour. An inherited colour has already been worked out on the container |
| **A change isn't smooth** | which line has the `transition`. It has to name the property that uses the variable, such as `color` |

---

## Try it yourself

1. Three rules use the same dark brown, `#5c4526`, for a border: `textfield`, `.status` and `.bar`. Put it in a variable
   called `--quest-edge`, set it with your other variables, and use it in all three rules. Then change it to
   `goldenrod`. **Which borders will change?** Make your guess before you save.
2. Suppose you add this rule at the end of `quest.css`. **Which of these will turn plum, a light purple: what you type
   in the search box, its hint, and *Hide accepted quests*? Why doesn't the other one change?** Make your guesses, then
   add the rule. After you've checked, make the last one plum too, with one more line in the same rule:

```css
.options {
    --quest-text: plum;
}
```

3. Delete that rule, and add this one instead. **What colour will *Wolf quests* be, and why?** Make your guess, then
   save:

```css
#heading {
    color: var(--quest-title, tomato);
}
```

<details>
<summary>Answer</summary>

**1.** Add a line to the `:root` rule:

```css
:root {
    --quest-text: #f4e9d8;
    --quest-highlight: #ffd257;
    --quest-space: 12px;
    --quest-edge: #5c4526;
}
```

Then, in each of the three rules, change the `border` line's `#5c4526` to `var(--quest-edge)`, so it's
`border: 1px solid var(--quest-edge);`.

With `goldenrod`, the borders of the search box, the status strip and the progress bar turn a deep yellow. The quests and
their bottom rows keep theirs, because those come from `--quest-frame`.

**2.** What you type and the hint both turn plum. The `textfield` rule uses `var(--quest-text)`, and the search box is
inside `options`, where it's now plum. The hint is a darker plum, because a hint is half as bright.

***Hide accepted quests* stays cream, because it doesn't use the variable.** It inherits its colour from the board. The
board's `color` uses the variable, but the board isn't inside `options`. So its colour is worked out as cream there,
and the checkbox inherits cream. To change it, make `options` use the variable for its own `color`:

```css
.options {
    --quest-text: plum;
    color: var(--quest-text);
}
```

Now `options` works out its own colour, which is plum, and the checkbox inherits that instead.

**3.** It's **bright red**. `--quest-title` is only set on the panels, and the heading isn't inside one. So it has no
value there, and the heading uses the fallback.

**You should see:** for part 1, deep yellow borders around the search box, the status strip and the progress bar:

<img src="../../../images/css/core/13-variables/try-it-1.webp" alt="The board with --quest-edge set to goldenrod. The search box, the status strip and the bar have deep yellow borders. The quests' borders don't change" width="636">

For part 2, type in the search box to see plum text. Once you've added `color`, *Hide accepted quests* is plum too.
Here's the row with the search box, first with the first rule, then with `color` added:

<img src="../../../images/css/core/13-variables/try-it-2.webp" alt="The row with the search box, with wolf typed in it, twice. With the first rule, the typed text is plum. With color added, Hide accepted quests is plum too" width="880">

For part 3, *Wolf quests* is bright red:

<img src="../../../images/css/core/13-variables/try-it-3.webp" alt="Wolf quests in bright red" width="880">

**If you don't:** for part 1, check that each of the three `border` lines uses `var(--quest-edge)`. For part 2, check
the dot in `.options`. For part 3, check the `#`, and the comma before `tomato`.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. They're the [starter quest
board](00-starter-quest-board.md) with this lesson's changes: `quest.css` and `QuestPage.java` have changed.
The other files are the same as the starter's. The answers to *Try it yourself* aren't in them.

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/quest.css</code></summary>

```css
/* The quest board's styles */

:root {
    --quest-text: #f4e9d8;
    --quest-highlight: #ffd257;
    --quest-space: 12px;
}

.board {
    padding: 24px;
    gap: var(--quest-space);
    background: #140f0a;
    color: var(--quest-text);
}

#heading {
    color: var(--quest-highlight);
    font-size: 32px;
    font-weight: bold;
}

#quests {
    flex-direction: row;
    gap: var(--quest-space);
}

.title {
    color: var(--quest-title);
    font-size: 22px;
    font-weight: bold;
}

.panel {
    --quest-title: var(--quest-highlight);
    flex-grow: 1;
    padding: 16px;
    border: 2px solid var(--quest-frame);
    border-radius: 14px;
    gap: 10px;
    background: #2b2118;
}

.bottom {
    flex-direction: row;
    align-items: center;
    gap: var(--quest-space);
    padding: 10px;
    border: 1px solid var(--quest-frame);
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
    outline: 2px solid var(--quest-text);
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
    color: var(--quest-text);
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
    color: var(--quest-highlight);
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
    width: var(--quest-done, 0%);
    height: 100%;
    border-radius: 5px;
    background: var(--quest-highlight);
    transition: width 0.5s ease-out;
}

.note {
    color: #b8a88f;
    font-size: 14px;
}

.panel:hover {
    --quest-highlight: #fff0a8;
}

.panel.accepted {
    --quest-highlight: yellowgreen;
    background: darkolivegreen;
}

@property --quest-frame {
    syntax: "<color>";
    inherits: false;
    initial-value: #c9a15a;
}

.panel:first-child {
    --quest-frame: #7be08a;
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
            progress.setVariable("--quest-done", accepted * 100 / QUESTS + "%");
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

- keep a colour or a size in one place, and change it everywhere with one line
- give one element and everything inside it their own value, and work out which value each element uses
- make one variable from another, and choose where to set it
- add a fallback, and let Java set a value that CSS uses
- give a variable a starting value, and stop it being passed down, with `@property`

---

## Next

A variable names one value. But a legendary card has a border, a light *and* a glow, and every rarity needs all three.
[Lesson 14, Mixins and functions: reuse whole sets of styles](14-mixins-and-functions.md) gives a whole look a name, and dresses a
collection of loot with it, one line for each card. It starts from a small mod of its own.
