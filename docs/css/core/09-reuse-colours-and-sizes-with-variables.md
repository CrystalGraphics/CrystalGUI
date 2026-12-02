---
title: Use CSS variables to reuse colours and sizes
description: Give your quest board's colours and sizes names, so you can change each one everywhere, in one panel or from Java.
sidebar_position: 9
kind: lesson
---

# Use CSS variables to reuse colours and sizes

Your quest board uses the same cream, `#f4e9d8`, in four rules: for the text in its panels, the hint in its text box,
the outline around whatever players reach with **Tab** and the border of the slider's handle. Suppose you want a paler
cream. You'd have to find all four and change each one. If you missed one, it wouldn't match the others. It's worse for
gold, which is in eight rules.

**A CSS variable is a name that you give to a value**, such as a colour or a size. Your rules use the name instead of
the value. When you change the value, **everything that uses the name changes too**.

In this lesson, you'll name your board's cream, its gold and one of its sizes. Then you'll use one line to turn a new
quest's border, title and reward sky blue, and another to turn them yellow-green once it's accepted. At the end, Java
will use a variable to fill the progress bar.

**Get ready to:**

- keep a colour or a size in one place, and use it in many rules
- change a variable in only one part of your board
- make one variable from another
- let Java choose a value, while CSS decides how to use it

---

## What a CSS variable is

Here's a variable for your board's cream, and a rule that uses it. You'll add them to your board in step 1:

```css
:root {
    --quest-text: #f4e9d8;
}

.panel {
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
and use it here"*. So the `.panel` rule above is the same as writing `color: #f4e9d8;`.

Why not write `color: --quest-text;` <!-- wrong -->? Because then CSS would take `--quest-text` as the colour itself,
the way it takes `gold`. It isn't a colour, so the line wouldn't work. **`var()` is what tells CSS that this is a name
to look up, not a value.**

Where does CSS look? First on the element that the rule chooses, then on the element that one is inside, and so on,
all the way up. That's why the third piece, `:root`, matters.

### The root element

`:root` chooses the **root element**: the one element that isn't inside any other element. Everything else is inside
it. If you know web pages, it's like their `<html>` element.

In CrystalGUI, **each app has its own root element, called its `document`.** CrystalGUI makes it for your app, so it
isn't in your Java. Each window your app opens goes inside it, as an element called `clientroot`, and your page goes
inside the window. Here's where your board is. Your Java decides the bottom of the tree, such as these lines from
`QuestBoard.java`, which put the amount inside the reward, and the reward inside the panel:

```java
reward.append(amount, new UIText("emeralds"));
panel.append(title, reward, accept);
```

```text
document                 the root element, which :root chooses. CrystalGUI makes it
└─ clientroot            your board's window. CrystalGUI makes it, and the elements inside it that hold your page
   └─ .board             your page, from QuestBoard.java
      └─ #quests
         └─ .panel
            └─ .reward
               └─ .amount
```

### Why we set it on `:root`

You've already seen `color` passed down from a container to its contents. **Every CSS variable is inherited in the same
way.** So when `:root` sets `--quest-text` on the `document`, every element in the tree above inherits it, all the way
down to `.amount`. `.panel` uses it for its `color`.

**An element can use any variable that's set on it, or on any element it's inside.** It doesn't matter which rule uses
the variable, or where the two rules are in your stylesheet. The only thing that matters is which elements they choose.

That's why `:root` is the place for variables your whole app uses. Everything in your app is inside its root element,
so **every element in your app can use a variable set there**: every page, every window, and the tooltips that open
outside your page. If you set `--quest-text` on `.board` instead, only the board and its contents could use it.
[Where to set a variable](#where-to-set-a-variable) compares the places you can set one.

Another app has a root element of its own, so it can't use your app's variables. [The next
lesson](10-make-and-use-themes-with-global-variables.md) shows variables that every app can use.

---

## What you'll do

This lesson's steps are in three sections. Each one ends with something that works, so you can stop there and come back
later:

1. [Keep each value in one place](#keep-each-value-in-one-place)
2. [Change a variable in part of your board](#change-a-variable-in-part-of-your-board)
3. [Let Java choose a value](#let-java-choose-a-value)

After the steps, there's everything else you might need to look up, such as [where to set a
variable](#where-to-set-a-variable), [ways to use one](#ways-to-use-a-variable) and [what to check when one doesn't
work](#when-a-variable-doesnt-work).

---

## What you need

- **The finished quest board from [the last
  lesson](08-style-one-element-and-its-contents-with-scoped-styles.md),** open in the game. If yours is different, copy
  [its finished files](08-style-one-element-and-its-contents-with-scoped-styles.md#the-finished-files), then restart
  the game. If you've already
  accepted a quest, close the board's window and open it again to start over.
- **`src/main/resources/assets/mymod/ui/styles/quests.css`,** open in your editor. When a step asks you to guess, wait
  until you've guessed before you save. Save all your other changes straight away.
- **`QuestBoard.java`,** in `src/main/java/com/example/mymod/`. You'll only change it in step 9.

---

## Keep each value in one place

First, you'll give three values names, without changing how the board looks. Then you'll see how much you can change
with one line.

### 1. Name the cream

Let's keep the cream in one place. Add this rule at the **very top** of `quests.css`, above `.board`:

```css
:root {
    --quest-text: #f4e9d8;
}
```

`:root` puts the variable on your app's root element, so [every element in your app can use
it](#why-we-set-it-on-root). The rule could go anywhere in the file. At the top, it's easy to find when you want to
change a colour.

Now use the variable in place of all four `#f4e9d8`s. They're in the **first** `.panel` rule, which starts with
`flex-direction`, and in `textfield:blank`, `.board :focus-visible` and `slider::part(thumb)`:

```css
.panel {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 10px;
    background: #3d2e20;
    color: var(--quest-text);
}

textfield:blank {
    color: var(--quest-text);
}

.board :focus-visible {
    outline: 2px solid var(--quest-text);
    outline-offset: 2px;
}

slider::part(thumb) {
    border-color: var(--quest-text);
    background: #d9a93f;
}
```

In the `.board :focus-visible` rule, the variable is **only part of the value**. `var(--quest-text)` is replaced by the
cream, so CrystalGUI uses `2px solid #f4e9d8`. Save the file.

**You should see:** nothing changes. That's right, because the colours are the same. Only where they come from has
changed.

**If you don't:** if *10* and the *emeralds* beside it turn gold, check the name. It has to be **exactly** the same
where you set the variable and where you use it. If it isn't, the panel has no colour of its own, so it inherits gold
from the board.

Now see what one line can do. In the `:root` rule, change `#f4e9d8` to `lightblue`, and save. In *Feed the wolves*, *10*
and *emeralds* turn light blue. *Name your wolf* turns a darker blue, because CrystalGUI makes a hint half as bright.
The border of the slider's handle is light blue too. Click an empty part of the board, then press **Tab**, and the
outline is light blue as well. **Change it back to `#f4e9d8`,
and save again.**

### 2. Name the gold

Gold is in eight rules, so let's name it too. Add another line to the `:root` rule:

```css
:root {
    --quest-text: #f4e9d8;
    --quest-highlight: gold;
}
```

Now use it in these eight rules. Only change the line that's shown for each one:

| In this rule | Change this | To this |
|---|---|---|
| `.board` | `color: gold;` | `color: var(--quest-highlight);` |
| `.panel.new` | `border: 2px solid gold;` | `border: 2px solid var(--quest-highlight);` |
| `.panel.new > .reward` | `color: gold;` | `color: var(--quest-highlight);` |
| `.panel .title` | `color: gold;` | `color: var(--quest-highlight);` |
| `.progress` | `background: gold;` | `background: var(--quest-highlight);` |
| `textfield` | `color: gold;` | `color: var(--quest-highlight);` |
| `textfield:focus` | `border-color: gold;` | `border-color: var(--quest-highlight);` |
| `slider::part(fill)` | `background: gold;` | `background: var(--quest-highlight);` |

Save the file. The board looks exactly the same, as it did in step 1.

Why is it called `--quest-highlight`, and not `--gold`? Imagine that you change it to red. Then `--gold` would mean red,
which would be confusing. **Name a variable for its job, not its value.** Then the name is still right, whatever you
change the value to.

Let's check that it works. In the `:root` rule, change `gold` to `tomato`, which is a bright red. **Will only eight
pieces of your board turn red, or more?** Decide before you save.

**You should see:** much more than eight. These all turn red:

- *Wolf quests*, *Come back tomorrow.* and *Hide accepted quests*
- both titles
- the border and reward in *Find the lost wolf*
- the line around the progress bar, and its filled part if you've accepted a quest
- anything you type in the text box, and its border while you're using it
- the line to the left of the slider's handle

The **Accept** buttons and the slider's handle are still gold, because they use a different gold, `#d9a93f`.

**If you don't:** if part of the board is still gold, find its rule in the table, and check that it uses
`var(--quest-highlight)`.

Some of those elements don't use the variable themselves. For example, the board's `color` uses it, and *Wolf quests*
inherits that colour from the board. **Variables and inheritance work together, so one line can change almost
everything.** Change `tomato` back to `gold`, and save again.

### 3. Name a size

A variable can hold any value you could write in CSS, not only a colour. Your board leaves a `12px` gap between its
rows, between the elements in each panel, between the text box and the checkbox, and between the pack's text and its
slider. Let's give that size a name too:

```css
:root {
    --quest-text: #f4e9d8;
    --quest-highlight: gold;
    --quest-space: 12px;
}
```

`gap: 12px;` is in four rules: `.board`, the first `.panel` rule, `.options` and `.pack`. **Change all four of those
lines** to this:

```css
    gap: var(--quest-space);
```

Save the file. Then change `12px` to `6px` in the `:root` rule, and save again.

**You should see:** nothing changes the first time you save. With `6px`, the board's rows move closer together. So do
the reward and the button in each panel, the text box and the checkbox, and the pack's text and slider. The two panels
are still as far apart as before, because `#quests` has its own `gap` of `8px`.

**If you don't:** look for any `gap: 12px;` lines that you missed.

Change `6px` back to `12px`, and save again. Your board's cream, its gold and its main gap are now all at the top of
your stylesheet, where you can change each one with a single line.

---

## Change a variable in part of your board

So far, each variable has had the same value on the whole board. But a variable can have a **different** value in one
part of it. That's when variables really save you work.

### 4. Give new quests their own colour

*Find the lost wolf* is a new quest, but the rest of the board is gold too, so it doesn't stand out much. Sky blue would
be easier to notice. Three different rules colour its border, title and reward, so you could write three new ones.
**But they all use `--quest-highlight`, so you only need one line.** Make it the first line in the `.panel.new` rule,
but don't save yet:

```css
.panel.new {
    --quest-highlight: skyblue;
    border: 2px solid var(--quest-highlight);
    border-left-width: 8px;
}
```

This says ***"Find every element with the classes panel and new. For each one and everything inside it, make
quest-highlight sky blue."*** The second line then uses sky blue for its border.

`:root` still makes `--quest-highlight` gold. **Which of these will turn sky blue: *Wolf quests*, the *Feed the wolves*
title, the *Find the lost wolf* title, and the *5* beside it?** Once you've chosen, save the file. Keep the mouse away
from the panels.

**You should see:** in *Find the lost wolf*, the border, the title, *5* and *emeralds* **all turn sky blue**. Everything
else stays gold, including *Wolf quests* and *Feed the wolves*.

**If you don't:** check that the new line is in `.panel.new`, not in `text.new`. Then check the spelling of the name,
with both hyphens at the start.

Everything in that panel now has two places it could get `--quest-highlight` from: the root element, where it's gold,
and the panel, where it's sky blue. **It uses the value from the closest one.** That's how inherited colours work too.

It's as if each room can have its own pot with the same label:

> - Fill the pot labelled **trim** with white paint.
> - **In the kitchen**, fill the pot labelled **trim** with blue paint.
> - Paint the doors with **trim**.

The kitchen's doors are blue, including the doors on its cupboards. All the other doors are white. **The decorator uses
the closest pot with that label.**

**Points don't matter between different elements.** Suppose you add `#quests { --quest-highlight: tomato; }`, which has
100 points. The *Feed the wolves* title would turn red, because `#quests` is closer to it than the root element is. But
*Find the lost wolf* would **stay sky blue**. Its own panel is closer still, even though `.panel.new` only has 20
points.

While the mouse is over a panel, its title is still pale gold. The `.panel:hover .title` rule sets that colour without
using the variable.

### 5. Let an accepted quest change it

When you accept a quest, its panel and border turn green. But the title in *Feed the wolves* stays gold, and the title
and reward in *Find the lost wolf* stay sky blue. Let's make them yellow-green, to match the border. In the
`.panel.accepted` rule, add a first line and change `border-color`:

```css
.panel.accepted {
    --quest-highlight: yellowgreen;
    background: darkolivegreen;
    border-color: var(--quest-highlight);
    font-style: italic;
    color: #d5e8b0;
}
```

Once *Find the lost wolf* is accepted, its panel has the classes `panel`, `new` **and** `accepted`. Then `.panel.new`
says that `--quest-highlight` is sky blue, and `.panel.accepted` says it's yellow-green. **Which one wins?** This time,
both rules set the variable on the **same element**. When you've decided, save the file. Accept both quests, then move
the mouse away from the panels.

**You should see:** both titles turn yellow-green, and so do both borders. *5* and *emeralds* turn yellow-green too.
*10* and the *emeralds* beside it are pale green, because they inherit the panel's `color`.

**If you don't:** if *Find the lost wolf* is still sky blue, check that `.panel.accepted` is **below** `.panel.new` in
the file.

**When rules set the same variable on the same element, the cascade chooses one, as it does for any property.** Both
selectors have 20 points, and `.panel.accepted` is lower down, so it wins. Everything in the panel then inherits
yellow-green.

So finding a variable's value takes two steps, as it did for colours in [the inheritance
lesson](05-pass-styles-down-with-inheritance.md#4-move-a-colour-to-a-container-and-see-the-closest-one-win). **First, the cascade chooses a value for
each element that sets the variable. Then each element uses the closest one.**

### 6. Make one variable from another

The titles, borders and rewards share `--quest-highlight`, so you can't change only the titles. Let's give the titles a
variable of their own. To start with, it'll have the same value as `--quest-highlight`. **You can use `var(...)` when
you set another variable.** Make this the first line in the first `.panel` rule:

```css
.panel {
    --quest-title: var(--quest-highlight);
    flex-direction: row;
    align-items: center;
    gap: var(--quest-space);
    padding: 10px;
    background: #3d2e20;
    color: var(--quest-text);
}
```

Now use it in the `.panel .title` rule:

```css
.panel .title {
    color: var(--quest-title);
}
```

Save the file. Then close the board's window and open it again, so neither quest has been accepted.

**You should see:** the same colours as at the end of step 4. *Feed the wolves* is gold, and *Find the lost wolf* is sky
blue.

**If you don't:** check that you added the new line to the first `.panel` rule, and spelled `--quest-title` the same way
in both rules.

But why is the new line in the `.panel` rule, when your other variables are in `:root`? Let's try it in `:root`. Move
the whole `--quest-title` line out of the `.panel` rule, and make it the last line in the `:root` rule. The *Find the
lost wolf* panel still makes `--quest-highlight` sky blue. **What colour will its title be now?** Make your guess, then
save.

***Find the lost wolf* turns gold**, but its border and reward are still sky blue. CrystalGUI works out `var(...)` **on
the element that the line is set on**. `:root` sets it on the root element, where `--quest-highlight` is gold, so
`--quest-title` becomes gold there. Every element inside inherits **gold**, not the instruction to use
`--quest-highlight`.

Think of the pots again. Suppose the main pot of **trim** has white paint in it, and you use it to fill a pot labelled
**titles**. Then the kitchen gets its own pot of **trim**, with blue paint. That doesn't change the **titles** pot,
which still has white paint in it.

**Move the `--quest-title` line back to the top of the first `.panel` rule, and save again.** *Find the lost wolf* turns
sky blue again. The `.panel` rule chooses every panel, so **each panel works out its own title colour**. When you make a
variable from another one, set it on an element that has the value you want to use.

One variable now colours a panel's border and reward, and another colours its title. They match until you decide to
change one of them.

**A colour variable can also be a mix of another one.** `color-mix()` mixes two colours, as you'd mix paint from two
pots. For example, `--quest-title: color-mix(in srgb, var(--quest-highlight) 70%, white);` would make each title 70% of
its panel's highlight and 30% white, so a paler version of it. `in srgb` says how to mix them: by their red, green and
blue. [Mix two colours](../reference/units-and-colours.md#mix-two-colours) has the other ways, and more examples.

---

## Let Java choose a value

You've used variables to share values between rules. They can also pass a value **from Java to your rules**.

### 7. Use a variable that has no value

In [the cascade lesson](04-fix-conflicting-rules-with-the-cascade.md#6-see-javas-width-win), Java set the progress
bar's width. It was like a bookcase that the builder had fixed into the wall, so no normal rule could change it.
**There's a better way. Java can say how much of the bar should be filled, and your CSS can decide how to show it.** The
builder only fills a pot, and your list decides where to use it.

Let's start with the CSS. In the `.progress` rule, replace `0%` with a variable called `--quest-done`:

<!-- sets --quest-done: 50% -->

```css
.progress {
    width: var(--quest-done);
    height: 100%;
    background: var(--quest-highlight);
    transition: width 0.5s ease-out;
}
```

**This won't work yet**, because nothing gives `--quest-done` a value. You'll fix that in the next step. Neither quest
has been accepted, so the bar should be empty. **How much of it do you think will be gold?** Make your guess, then save.

**You should see:** the **whole** bar turns gold, as if players had finished every quest.

**If you don't:** if only part of the bar is gold, you've already accepted a quest, so Java has set its width. Close the
board's window and open it again.

Now look at the game's log. There's a message like this one:

```text
mymod:quests:121 '.progress { width }' uses '--quest-done', which nothing sets
```

`121` is the line where the rule starts, so yours may be a different number.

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
    background: var(--quest-highlight);
    transition: width 0.5s ease-out;
}
```

`0%` is called a **fallback**. You can read this line as ***"Make the width quest-done. If that has no value, make it
0%."*** On your own list, it could say *"Paint the doors with **trim**. If there isn't a pot with that label, use
white."*

**You should see:** the bar is empty again.

**If you don't:** check the comma after `--quest-done`, and make sure both the name and `0%` are inside the brackets.

You've seen fallbacks before. When you read the built-in rules for buttons, they had values like
`var(--button-bg, #9A9A9A)`. **If `--button-bg` has no value, buttons are grey instead of see-through.**

### 9. Let Java set the variable

Now Java can give `--quest-done` a value. In `QuestBoard.java`, find this line in `questPanel(...)`:

```java
            progress.layout(l -> l.widthPercent(accepted * 50));
```

Replace it with this one:

```java
            progress.setVariable("--quest-done", accepted * 50 + "%");
```

`setVariable(...)` sets a CSS variable on an element, for that element and everything inside it. Here, the element is
`progress`, the gold part of the bar.

- **The first part is the variable's name.** It has to start with `--`, as it does in CSS.
- **The second part is its value**, written as text, the same way as in CSS. `accepted * 50` is a number, and `+ "%"`
  puts a percent sign after it. With one accepted quest, the value is `50%`.

Save the file and restart the game. Open **Quest board**, then press **Accept** on one of the quests.

**You should see:** the gold part grows smoothly until it fills half the bar. When you accept the other quest, it fills
the whole bar. This looks the same as before, but now your CSS decides how to use the value.

**If you don't:**

- **The bar stays empty:** check that the name is exactly `--quest-done` in both files, and that there are quotation
  marks around it in Java.
- **The bar jumps instead of growing smoothly:** check that the fallback is `0%`, with the percent sign.

Now check that CSS is in charge. Keep the window open, with at least one quest accepted. In the cascade lesson, this
rule couldn't change a width that was set in Java. Add it at the end of `quests.css` again, and save:

```css
.board .bar .progress {
    width: 10%;
}
```

**This time, the gold part shrinks to `10%`.** Java doesn't set the width any more. It only gives a value to a variable,
and this rule doesn't use that variable. Delete the rule, and save again.

Java now says how many quests have been accepted, and your CSS decides how to show it!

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

- **Don't set a variable on `*`.** `*` sets it on every element it chooses, so those elements don't inherit it. If
  `* { --quest-highlight: tomato; }` were on your board, *5* would turn red, even though its panel makes the variable
  sky blue.
- **In a [scoped stylesheet](08-style-one-element-and-its-contents-with-scoped-styles.md), `:root` doesn't work,**
  because the root element isn't in the scope. Set the variable on the scope itself, such as `.tip`.

### Share variables between stylesheets

If you set a variable on `:root`, **all of your app's stylesheets can use it**. For example, you could keep your
variables in `shared.css`, and use them in `quests.css`. You don't need to change your board:

```java
            .sheet("mymod:shared", "mymod:quests")        // shared.css sets them, and quests.css uses them
```

It also works if the stylesheet that sets them comes last. If **both** files set the same variable on `:root`, they
disagree, so the cascade chooses one. The selectors are the same, so the one in the last stylesheet wins.

**If `shared.css` is turning into a set of colours for your whole look, make a theme instead.** [The next
lesson](10-make-and-use-themes-with-global-variables.md) shows how. A theme is made for this job, and it can do much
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
  lesson](10-make-and-use-themes-with-global-variables.md) explains where they come from, and how to change them on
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
  [`currentcolor`](05-pass-styles-down-with-inheritance.md#6-use-the-text-colour-for-a-border) instead.
- **To remove a variable's value from an element and everything inside it, use `initial`**, as in
  `--quest-title: initial;`. Any lines that use the variable there then use their fallbacks. An element further inside
  can still set it again.

### What variables can't do

| What you can't do | An example that doesn't work | What to do instead |
|---|---|---|
| use a variable as a property or a selector | `var(--quest-property): gold;` | write the property or the selector itself |
| add a unit to a number | `--quest-size: 4;` then `padding: var(--quest-size)px;`. That makes `4 px`, with a space | put the unit in the variable: `--quest-size: 4px;` <!-- wrong --> |
| use a name without `var(...)` | `color: --quest-title;` | `color: var(--quest-title);` <!-- wrong --> |
| do sums with a variable. At the moment, CrystalGUI only has `calc()` inside [a colour made from another one](../reference/units-and-colours.md#make-a-colour-from-another-one) | `gap: calc(var(--quest-space) * 2);` | set a second variable, such as `--quest-wide-space: 24px;`. For a darker or lighter colour, mix the variable with black or white, as in [step 6](#6-make-one-variable-from-another) <!-- wrong --> |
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

If there's no value at all, the property isn't set, as in step 7. The player's theme can set variables too, and the
[next lesson](10-make-and-use-themes-with-global-variables.md) shows where it fits in.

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
rule starts, such as `mymod:quests:121`:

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

1. Three rules use the same dark brown, `#5c4526`, for a border. Put it in a variable called `--quest-edge`, set it with
   your other variables, and use it in all three rules. Then change it to `goldenrod`. **Which borders will change?**
   Make your guess before you save.
2. Suppose you add this rule at the end of `quests.css`. **Which of these will turn plum, a light purple: what you type
   in the text box, the text box's border while you're using it, and *Hide accepted quests*? Why doesn't the other one
   change?** Make your guesses, then add the rule. After you've checked, make the last one plum too, with one more line
   in the same rule:

```css
.options {
    --quest-highlight: plum;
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
    --quest-highlight: gold;
    --quest-space: 12px;
    --quest-edge: #5c4526;
}
```

Then use it in the **second** `.panel` rule, in the first line of the `textfield` rule, and in
`checkbox::part(mark)`:

```css
.panel {
    border: 2px solid var(--quest-edge);
}

textfield {
    border: 1px solid var(--quest-edge);
    background: #1b140e;
    color: var(--quest-highlight);
}

checkbox::part(mark) {
    border: 2px solid var(--quest-edge);
    background: #1b140e;
}
```

With `goldenrod`, the borders of *Feed the wolves*, the text box and the checkbox's square turn a deep yellow. The
square's border is pale gold while you point at the checkbox, because `checkbox:hover::part(mark)` has more points.
*Find the lost wolf* keeps its sky blue border, because `.panel.new` has more points than `.panel`.

**2.** What you type and the text box's border both turn plum. The `textfield` and `textfield:focus` rules use
`var(--quest-highlight)`, and the text box is inside `options`, where it's now plum.

***Hide accepted quests* stays gold, because it doesn't use the variable.** It inherits its colour from the board. The
board's `color` uses the variable, but the board isn't inside `options`. So its colour is worked out as gold there, and
the checkbox inherits gold. To change it, make `options` use the variable for its own `color`:

```css
.options {
    --quest-highlight: plum;
    color: var(--quest-highlight);
}
```

Now `options` works out its own colour, which is plum, and the checkbox inherits that instead.

**3.** It's **bright red**. `--quest-title` is only set on the panels, and the heading isn't inside one. So it has no
value there, and the heading uses the fallback.

**You should see:** for part 1, deep yellow borders around *Feed the wolves*, the text box and the checkbox's square.
For part 2, type a name in the text box to see plum text and a plum border. Once you've added `color`, *Hide accepted
quests* is plum too, if it isn't ticked and you aren't pointing at it. For part 3, *Wolf quests* is bright red.

**If you don't:** for part 1, check that you changed the second `.panel` rule, the one with only a `border`. For part 2,
check the dot in `.options`. If you ticked the checkbox, untick it. For part 3, check the `#`, and the comma before
`tomato`.

Before you start the next lesson, delete the rules from parts 2 and 3. Then undo part 1: delete the `--quest-edge` line,
and change all three borders back to `#5c4526`. Your board will then match the finished files below.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. This lesson changed `quests.css` and
`QuestBoard.java`. The other files are the same as in the last lesson.

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/quests.css</code></summary>

```css
:root {
    --quest-text: #f4e9d8;
    --quest-highlight: gold;
    --quest-space: 12px;
}

.board {
    padding: 24px;
    gap: var(--quest-space);
    background: #2b2118;
    color: var(--quest-highlight);
    text-shadow: 1px 1px 0px black;
}

#quests {
    gap: 8px;
}

.panel {
    --quest-title: var(--quest-highlight);
    flex-direction: row;
    align-items: center;
    gap: var(--quest-space);
    padding: 10px;
    background: #3d2e20;
    color: var(--quest-text);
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
    --quest-highlight: skyblue;
    border: 2px solid var(--quest-highlight);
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
    color: var(--quest-highlight);
}

#heading,
.title {
    text-shadow: 2px 2px 0px black;
}

.panel:hover {
    background: #4a3827;
}

.panel.accepted {
    --quest-highlight: yellowgreen;
    background: darkolivegreen;
    border-color: var(--quest-highlight);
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
    color: var(--quest-title);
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
    width: var(--quest-done, 0%);
    height: 100%;
    background: var(--quest-highlight);
    transition: width 0.5s ease-out;
}

.panel:hover .title {
    color: #fff0a8;
}

.options {
    flex-direction: row;
    align-items: center;
    gap: var(--quest-space);
    padding: 6px;
}

.name {
    flex-grow: 1;
}

textfield {
    border: 1px solid #5c4526;
    background: #1b140e;
    color: var(--quest-highlight);
}

textfield:blank {
    color: var(--quest-text);
}

textfield:focus {
    border-color: var(--quest-highlight);
}

textfield:invalid {
    border-color: tomato;
    color: tomato;
}

checkbox:checked {
    color: lightgreen;
}

checkbox:hover {
    color: #fff0a8;
}

checkbox:checked:hover {
    color: #d0ffd0;
}

.board:has(checkbox:checked) .panel.accepted {
    display: none;
}

.board :focus-visible {
    outline: 2px solid var(--quest-text);
    outline-offset: 2px;
}

.options:focus-within {
    background: #3d2e20;
}

checkbox::part(mark) {
    border: 2px solid #5c4526;
    background: #1b140e;
}

checkbox:hover::part(mark) {
    border-color: #fff0a8;
}

checkbox:checked::part(mark) {
    border-color: yellowgreen;
    background: darkolivegreen;
}

.pack {
    flex-direction: row;
    align-items: center;
    gap: var(--quest-space);
    padding: 0 6px;
}

.pack text {
    flex-grow: 1;
}

slider {
    width: 220px;
    height: 26px;
}

slider::part(fill) {
    background: var(--quest-highlight);
}

slider::part(spacer) {
    background: #1b140e;
}

slider::part(thumb) {
    border-color: var(--quest-text);
    background: #d9a93f;
}

slider:hover::part(thumb) {
    background: #f0c865;
}

slider:active::part(thumb) {
    background: #b8862b;
}

button:active::part(label) {
    transform: translate(0, 2px);
}

.panel.new button::part(label) {
    border-bottom: 2px solid currentcolor;
}
```

</details>

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/tip.css</code></summary>

```css
.tip {
    flex-direction: row;
    align-items: center;
    gap: 8px;
    padding: 6px 10px;
    background: midnightblue;
}

.title {
    color: skyblue;
    font-size: 16px;
}

text {
    color: white;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/QuestBoard.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.control.TextField;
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

        TextField name = new TextField();
        name.addClass("name");
        name.setPlaceholder("Name your wolf");
        name.setPlaceholderShownUnfocused(true);
        name.setPattern("[A-Za-z ]*");
        name.attachListener(wolf -> heading.setText(wolf.isEmpty() ? "Wolf quests" : wolf + "'s quests"));

        Checkbox hide = new Checkbox("Hide accepted quests");

        UIElement options = new UIElement();
        options.addClass("options");
        options.append(name, hide);

        UIText packSize = new UIText("Wolves in your pack: 1");

        Slider wolves = new Slider();
        wolves.setRange(1, 10);
        wolves.setStep(1);
        wolves.attachListener(count -> packSize.setText("Wolves in your pack: " + Math.round(count)));

        UIElement pack = new UIElement();
        pack.addClass("pack");
        pack.append(packSize, wolves);

        append(heading, quests, bar, options, pack, new Tip("Come back tomorrow."));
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
            progress.setVariable("--quest-done", accepted * 50 + "%");
        });
        panel.append(title, reward, accept);
        return panel;
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/Tip.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class Tip extends UIElement {

    public Tip(String message) {
        UIText title = new UIText("Tip");
        title.addClass("title");

        UIElement panel = new UIElement();
        panel.addClass("tip");                              // the blue panel has this class now
        panel.append(title, new UIText(message));

        ShadowRoot shadow = attachShadow();
        shadow.append(panel);                               // in the shadow tree

        whileConnected(() -> {
            StyleSheet sheet = StyleSheetRegistry.of("mymod:tip");
            StyleEngine styles = document().styles();
            styles.addStylesheet(sheet, shadow);                       // when the tip is added to the app
            return () -> styles.removeStylesheet(sheet, shadow);       // when it's removed
        });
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
            .window(w -> w.size(560, 440))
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

- keep a colour or a size in one place, and change it everywhere with one line
- give one element and everything inside it their own value, and work out which value each element uses
- make one variable from another, and choose where to set it
- add a fallback, and let Java set a value that CSS uses

---

## Next

All of your board's main colours now come from its own variables. But look around it. The window's title bar still has
CrystalGUI's colours, and tooltips, menus and dialogs would too. Their colours come from variables as well, in the
player's **theme**. Next, [Make and use themes, with global variables that work in every
stylesheet](10-make-and-use-themes-with-global-variables.md) shows you how to make your own theme, so that they match
your board.
