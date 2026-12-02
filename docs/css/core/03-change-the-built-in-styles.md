---
title: Use your own rules to change CrystalGUI's built-in styles
description: Find out why elements already have colours and sizes, then use your own rules to change your quest board's buttons.
sidebar_position: 3
kind: lesson
---

# Use your own rules to change CrystalGUI's built-in styles

Look at the two **Accept** buttons on your quest board. They're grey, with round corners, and their colour changes when
you point at them. But `quests.css` doesn't have a single rule for buttons. **So who decided how they look?**

CrystalGUI did. It comes with **default CSS rules**, called **built-in styles**. They decide how elements look unless
your own rules change them.

The rest of your board is brown and gold, so its grey buttons look out of place. In this lesson, you'll find the rules
that make them grey, then write your own rules to make them gold. When a player accepts a quest, its button will turn
dark brown, and players won't be able to press it again.

**Get ready to:**

- find the built-in rules for any element
- change the built-in styles you don't like, and keep the rest
- choose how your buttons look when players point at them, press them or can't use them

First, let's look at what built-in styles are. Then you'll use your own rules to change them.

---

## What built-in styles are

Here's how your `QuestBoard.java` makes each **Accept** button:

```java
Button accept = new Button("Accept");
```

This makes a button with the word *Accept* on it, but it doesn't say how the button should look. The built-in styles do
that. **They're CrystalGUI's default CSS rules.** They work like the rules you write, but they're already inside
CrystalGUI. Here's part of what they say about buttons:

```css
button {
    min-height: 28px;
    background: var(--button-bg, #9A9A9A);
    border-radius: var(--radius-control, 4px);
}

button:active {
    background: var(--button-pressed-bg, #7A7A7A);
}
```

- **`min-height`** makes every button at least `28px` tall.
- **`background`** gives buttons their colour, and **`border-radius`** gives them round corners. `var(...)` uses a value
  that has a name, such as `--button-bg`. On your board, these two values come from the player's **theme**, which is a
  set of colours and other values for CrystalGUI, such as *Crystal Dark* or *Crystal Light*. If nothing gives that name
  a value, CrystalGUI uses the one after the comma, such as `#9A9A9A`, which is grey.
- **`button:active`** sets the background while players press a button. `:active` is a **state**. A rule with a state
  only works at certain moments, such as while a button is pressed.

**Why does CrystalGUI have them?** Without them, you'd have to style most controls yourself before players could use
them. A button would only be its text, with no background or padding. You couldn't see the square that players tick in a
checkbox, because its size and background come from the built-in styles. With them, buttons, checkboxes and other
controls are ready to use. You only need to write rules for what you want to change.

**Every app uses them automatically.** You don't need a `.sheet(...)` line to add them, and you don't need to change
their files. To change how an element looks, write your own rule, as you will in this lesson.

### The decorator's own list

In the Introduction, your stylesheet was a list for a decorator, and CrystalGUI was the decorator who followed it.
Suppose your list doesn't mention the doors. The decorator doesn't leave them bare. They have **a list of their own**,
for everything that you don't mention:

> - Paint **every door** white.

**The built-in styles are CrystalGUI's own list, and your stylesheet is yours.** CrystalGUI uses both lists. But what if
they disagree? You'll find out in step 3.

### Are they user agent styles?

**Yes.** If you've made websites, you may know them by that name.

A **user agent** is the program that reads CSS and shows the result. For a website, that's the web browser, such as
Chrome or Firefox. Browsers have default CSS rules too. That's why a button on a website still looks like a button
when the site has no CSS. Those rules are called **user agent styles**, and together they're the browser's **user agent
stylesheet**.

In your app, **CrystalGUI does that job**. It reads the CSS and draws your elements, so CrystalGUI is the user agent,
and its default CSS rules are its user agent styles. That's why [their files](#read-the-built-in-rules) are in a folder
called `ua`, which is short for *user agent*. In these pages, we always call them **built-in styles**.

---

## What you'll do

This lesson's steps are in two sections. Each section ends with something that works, so you can stop there and come
back later:

1. [Find and change a built-in style](#find-and-change-a-built-in-style)
2. [Choose your own colours](#choose-your-own-colours)

After the steps, you'll learn [how to turn a built-in style off](#turn-off-a-built-in-style), then see the built-in
styles that [every element](#every-element) and [some classes](#classes-that-already-have-styles) have. At the end,
[Optional stylesheets](#optional-stylesheets) and [Read the built-in rules](#read-the-built-in-rules) are there for when
you need to look something up.

---

## What you need

- **The finished quest board from [the last lesson](02-choose-elements-with-selectors.md),** open in the game. If yours
  is different, copy [its finished files](02-choose-elements-with-selectors.md#the-finished-files), then restart the
  game.
- **`src/main/resources/assets/mymod/ui/styles/quests.css`,** open in your editor. Save it after each change, unless a
  step tells you to wait.
- **The basics of states and outlines.** [Bring the quest panel to
  life](../introduction/8-bring-the-quest-panel-to-life.md) introduces both.

---

## Find and change a built-in style

Let's find the rules behind your grey buttons. Then you'll change one part of how the buttons look, without changing the
rest.

### 1. Find the rules for your buttons

Before you change the buttons, it helps to know what the built-in styles already do to them. They're ordinary CSS, so
you can read them yourself. Most of the rules for buttons are in
[`widgets.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/widgets.css). Open it, and search for
`button`. **You don't need to copy or change anything in this file.** Near the top, you'll find these four rules:

```css
button, dropdown {
    min-height: 28px;
    padding-left: 4px;
    padding-top: 2px;
    padding-right: 4px;
    padding-bottom: 4px;
    justify-content: center;
    align-items: center;
    background: var(--button-bg, #9A9A9A);
    color: var(--button-fg, #222222);
    text-shadow: none;
    border-radius: var(--radius-control, 4px);
}

button:hover, dropdown:hover {
    background: var(--button-hover-bg, #B4B4B4);
}

button:active, dropdown:active {
    background: var(--button-pressed-bg, #7A7A7A);
}

button:disabled, dropdown:disabled {
    background: var(--button-disabled-bg, #6E6E6E);
    color: var(--button-disabled-fg, #4A4A4A);
}
```

The comma means *and also*, so each rule styles buttons and also dropdowns. A dropdown is a button that opens a list of
options. Your board only has buttons, so let's look at what each rule does to them:

| Rule | When it works | What it sets |
|---|---|---|
| `button` | all the time | the button's smallest height, padding, colours and round corners. `justify-content` and `align-items` put the word in the middle, and `text-shadow: none` means it has no shadow |
| `button:hover` | while the mouse is over the button | a different background |
| `button:active` | while a player presses the button | a different background |
| `button:disabled` | while the button is **disabled**, which means players can't use it | different colours for the background and the word |

In the file, there's another rule between the first two. It's for words that don't fit on a button, so you don't need it
here.

Now see these rules at work. On your board, point at one of the **Accept** buttons. Don't press the button yet, because
that would accept its quest.

**You should see:** the button's grey changes a little while you point at it. In *Crystal Dark*, which CrystalGUI uses
unless the player chooses another theme, it gets slightly lighter. In *Crystal Light*, it gets slightly darker. When you
move the mouse away, it changes back.

**If you don't:** if the button is gold, or its colour doesn't change, look in `quests.css` for a rule whose selector
ends in `button`. You might still have one from the last lesson's *Try it yourself*. Delete it, then save.

You can find the rules for any other element in the same way. [Read the built-in rules](#read-the-built-in-rules) says
which file to open, and you then search for the element's type. **An element can have rules in more than one file.** For
example, `config-kit.css` also has a rule for `button`. It sets `cursor`, which changes the mouse pointer while it's
over a button.

### 2. Change the padding and keep the rest

You've seen most of what the built-in styles do to your buttons. Some of it is useful, such as putting the word in the
middle, so you don't want to write it all again. But there's only `4px` on each side of the word, which looks cramped.
Let's change only that.

Add this rule at the end of `quests.css`:

```css
button {
    padding-left: 16px;
    padding-right: 16px;
}
```

This says ***"Find every button, and put 16 pixels of padding on its left and right."*** You now have a rule for
`button`, and so do the built-in styles. They disagree about the padding on the left and right, and **your rule wins**.

**You should see:** both **Accept** buttons get wider, with more space on each side of the word. They still have the
same height, grey background and round corners. They also still change colour when you point at them.

**If you don't:** check that the selector is `button`, with no dot. Make sure both values have `px`.

Why didn't anything else change? **Your rule only replaces the properties you write in it.** The built-in rule still
sets all the others, such as `border-radius` and the padding above and below the word.

It works the other way too. Delete the `padding-left` line and save, and the word moves closer to the button's left
edge. Your rule doesn't set that property any more, so **the built-in value comes back**. Put the line back and save
again.

You can now change one built-in style without losing the others.

---

## Choose your own colours

The buttons are a better size, but they're still grey. This time, changing one property will affect more than you might
expect.

### 3. Make the buttons gold

Your board's gold text would look good with gold buttons. Add these two lines to your `button` rule, but **don't save
the file yet:**

```css
button {
    padding-left: 16px;
    padding-right: 16px;
    background: #d9a93f;
    color: #2b1d0c;
}
```

`background` makes the buttons gold, and `color` makes the word dark brown. You need both, because the word's built-in
colour comes from the player's theme. In *Crystal Dark*, the word is almost white, so it would be hard to read on gold.
In *Crystal Light*, it's almost black. **When you change an element's background, choose its text colour too.** Then
players can read it, whichever theme they use.

**This rule won't do everything we want yet**, and you'll fix that in the next step. Before you save, look at these two
rules:

| Whose rule is it? | Its selector | Its background |
|---|---|---|
| yours | `button` | gold |
| CrystalGUI's | `button:hover` | a colour from the player's theme |

While the mouse is over a button, both rules choose it. `button:hover` has a type **and** a state, so it's more specific
than `button`. **While you point at the button, will it be gold, or the theme's colour?** Make your guess, save the
file, then point at a button.

**You should see:** both buttons are gold, with a dark brown word. While you point at one, **it stays gold**. Its colour
doesn't change at all.

**If you don't:** if the buttons are still grey, check the line with `background`. It needs the `#` and all six
characters after it. If the word is hard to read, check the `color` line in the same way.

Your less specific rule won! To see why, go back to the decorator. This time, both lists mention the front door:

> **The decorator's list:** Paint **the front door** black.
>
> **Your list:** Paint **every door** red.

If both lines were on your list, *the front door* would win, because it's more exact than *every door*. **But it's your
house, so your list beats the decorator's, even when theirs is more exact.** Every door is red, including the front
door.

`button:hover` is on CrystalGUI's list, and `button` is on yours. They disagree about `background`, so yours wins.
**CrystalGUI only checks which selector is more specific when both rules are on the same list.** That's why the first of
[the three questions](../introduction/7-make-your-rules-work-together.md#1-find-out-which-rule-wins) is *Is only one of
the rules yours?*

**Your rule beats the built-in backgrounds for `:active` and `:disabled` too.** So your gold buttons don't react when
players point at them or press them. Let's fix that next.

### 4. Make the buttons react again

Players need to see when they're pointing at a button, and when they're pressing it. The built-in rules can't show that
any more, so your stylesheet needs its own. Add these two rules at the end of `quests.css`:

```css
button:hover {
    background: #f0c865;
}

button:active {
    background: #b8862b;
}
```

The first rule says ***"Find every button, but only while the mouse is over it, and make its background a lighter
gold."*** Can you read the second one? It says ***"Find every button, but only while it's being pressed, and make its
background a darker gold."***

Your `button`, `button:hover` and `button:active` rules are now **all on your list**. So this time, the more specific
selector does win. `button:hover` and `button:active` each have a state as well as a type, so they both beat `button`.

When you press a button with the mouse, you're pointing at it too, so it has both states at once. `button:hover` and
`button:active` are equally specific, so the one lower down in the file wins. **That's why `button:active` goes below
`button:hover`.** It's the same order as in `widgets.css`.

Point at one of the buttons. Then press and hold the left mouse button. **To see the darker gold without accepting the
quest, move the mouse off the button before you let go.**

**You should see:** the button gets lighter while you point at it, and darker while you hold the mouse button down on
it. When the mouse is off the button and you've let go, it's the first gold again. The quest's panel stays brown,
because you didn't accept the quest.

**If you don't:**

- **The button doesn't get darker:** check that `button:active` is below `button:hover`.
- **Its colour doesn't change at all:** check for a space before `:hover` or `:active`, and delete it. With a space, the
  selector looks for elements *inside* the button.
- **The panel turned green:** you let go while the mouse was still over the button, so you accepted the quest. Close the
  board's window and open it again to start over.

Your buttons have their own colours now, and players can see when they're using them.

### 5. Disable a button after its quest is accepted

Press **Accept**, and the quest's panel turns green. But its button is still gold, so it looks as if players can accept
the quest again. Once they've accepted it, the button should be disabled, and look different too. **Java will disable
the button, and CSS will choose how it looks.**

In `QuestBoard.java`, find this line in `questPanel(...)`:

```java
        accept.onPressed.connect(() -> panel.addClass("accepted"));
```

Replace it with these lines:

```java
        accept.onPressed.connect(() -> {
            panel.addClass("accepted");
            accept.setEnabled(false);
        });
```

- **The `{` and `}` after `->`** let the button run more than one line of code when it's pressed.
- **`accept.setEnabled(false)`** disables the button, so pressing it doesn't do anything. It also starts the button's
  `:disabled` state. To let players use it again, you'd write `accept.setEnabled(true)`.

The built-in styles have colours for a disabled button, but you won't see them. They're on CrystalGUI's list, and your
`button` rule beats them, as it did in step 3. So add your own rule at the **very end** of `quests.css`:

```css
button:disabled {
    background: #4a3d2a;
    color: #b8a88f;
}
```

This says ***"Find every button, but only while it's disabled. Make its background dark brown, and make its text light
brown."***

**This rule has to go last.** If players point at a disabled button, it still has the `:hover` state, and if they press
it with the mouse, it still has `:active`. All three rules with states are equally specific, so the lowest one wins. At
the end of the file, `button:disabled` beats the other two.

Save both files and restart the game, because you've changed some Java. Open **Quest board**, then press **Accept** on
*Feed the wolves*. Point at that button, and try to press it again.

**You should see:** the panel turns dark olive green, and its button turns dark brown with a light brown word. The
button stays dark brown when you point at it or press it. The button in *Find the lost wolf* is still gold, and you can
still press it.

**If you don't:**

- **The accepted quest's button turns gold when you point at it or press it:** move the `button:disabled` rule to the
  end of `quests.css`.
- **The panel turns green, but its button stays gold:** check the spelling of `:disabled`. If it's right, check that
  Java says `accept.setEnabled(false)`, then restart the game.

**Closing the window starts the board again.** The next time you open it, neither quest has been accepted.

Your buttons now match the board, react to players, and show which quests they've already accepted!

---

## Turn off a built-in style

So far, you've changed built-in styles by choosing a different size or colour. Sometimes, you may want to remove one
completely, such as the round corners. You can't delete a built-in rule, but you can **give the property a value that
turns it off.**

Here's how to do that for a button. **You don't need to change your board.** To use one of these lines, put it in your
`button` rule. If the rule already sets that property, replace its line:

| What to remove | The line for your `button` rule | What you get |
|---|---|---|
| its round corners | `border-radius: 0;` | square corners |
| its background | `background: none;` | a button with only a word, so you can see what's behind it. This also removes the built-in backgrounds for `:hover`, `:active` and `:disabled`, but not the ones in your own rules |
| its padding | `padding: 0;`, in place of your `padding-left` and `padding-right` lines | no space between the word and the sides of the button. It's still at least `28px` tall |
| its smallest height | `min-height: 0;` | a button that's only as tall as its word and padding need it to be |
| the outline that shows players which button they've reached with the keyboard | `outline: none;` | no outline. **Only remove it if you show which button they've reached in another way** |

**You can do the same for any element:**

1. Find its built-in rule, then the property you don't want. [Read the built-in rules](#read-the-built-in-rules) says
   which file to look in.
2. Find the property on [the CSS home page](../README.md), and open its entry. Look for the value that turns it off. For
   many properties, it's `none` or `0`.
3. Put the property and that value in your own rule.

To bring the built-in style back, delete your line.

---

## Every element

Most built-in rules choose elements by their type, such as `button`. A few of them don't name a type, so they're for
**every** element, including containers:

| Style | What it does |
|---|---|
| `font-size: 20px` | makes text `20px`. Every element has its own `font-size`, so **elements don't inherit one from their container** |
| `outline-offset: -2px` | puts an outline inside the element's edges |
| a `2px` outline, during `:focus-visible` | shows which element players have reached with the keyboard. Its colour comes from the theme |

You've already met the first one. In the last lesson, `.reward { font-size: 16px; }` wouldn't have made the reward's
text smaller, because each piece of text already has its own `font-size`. That's why [step
7](02-choose-elements-with-selectors.md#7-choose-everything-inside-an-element) used `.reward *`.

**These types don't have the `:focus-visible` outline:** `canvasview`, `configuratorpanel`, `dialog`, `graphview`,
`listview`, `menuitem`, `sceneview`, `scrollerview`, `surface`, `tableview`, `texteditor` and `treeview`. `menu` always
has a `2px` outline, and it looks the same during `:focus-visible`.

**Your app's pages:** if your app's Java shows a page with `.routes(...)`, as your quest board does, and the app opens
in a window, the built-in styles make the page as tall as the window. Choosing a smaller `height` for the page has no
effect. If you choose a taller one, the page is taller than the window.

**Not every property has a built-in style.** If neither your rules nor the built-in ones set a property, the element
inherits its value or uses the property's **default value**. The property's entry says which. For example, text is white
when no rule gives it a colour, and it doesn't inherit one.

**Most built-in colours come from the theme,** like the buttons' greys. That's the player's theme, unless you give your
app, or part of it, [a theme of its own](08-make-and-use-themes-with-global-variables.md). The built-in colours for item
slots are the same in all of CrystalGUI's own themes.

---

## Classes that already have styles

A built-in rule can choose a class too. Four class names that you might choose for your own elements already have
built-in styles. Their rules are in
[`overlays.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/overlays.css):

| Class | Its built-in CSS | What it does |
|---|---|---|
| `row` | `flex-direction: row`, `align-items: center` and `gap: 16px` | puts the elements inside it side by side, lines up their middles, and leaves `16px` between them |
| `column` | `flex-direction: column` and `gap: 16px` | puts the elements inside it one below another, with `16px` between them |
| `spacer` | `flex-grow: 1` | makes the element fill the empty space in its row or column |
| `label` | a `color` that comes from the theme | gives text the theme's colour for ordinary text |

If you give an element one of these classes, it gets that CSS too, **even if you never write a rule for that class**.
You can use this on purpose:

```java
UIElement buttons = new UIElement();
buttons.addClass("row");        // side by side, with a 16px gap
buttons.append(new Button("Accept"), new Button("Decline"));
```

You can change these styles in the same way as any others. This rule changes the gap to `8px` in every element with the
class `row`. The two buttons are still side by side, because your rule only replaces `gap`:

```css
.row {
    gap: 8px;
}
```

If you don't want any of those styles, choose another name, such as `quest-row`. **The built-in styles also use these
names**, so don't choose them either:

- names that start with two underscores, such as `__content__`
- names that start with `app-inspector`, `completion-kind-`, `cue-selector` or `noderole-`
- `decoration-library`, and `decoration-error` on a `Tab`
- `scene-tool` on a button, and `pinned` on a `SceneMarker`. `SceneToolButton` already has the class `scene-tool`

---

## Try it yourself

1. In the last lesson, you learned that `*` doesn't make a selector more specific. Suppose you add this rule at the end
   of `quests.css`. **Will your buttons still have round corners?** Make your guess, then add the rule and save:

```css
* {
    border-radius: 0;
}
```

2. Delete that rule, then click an empty part of the board. Press **Tab** until you see a line inside the edges of an
   **Accept** button that isn't disabled. **Which two built-in rules draw that line and put it inside the button's
   edges?** Find them in [`core.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/core.css). Now
   give only your buttons a cream line, `#f4e9d8`. Make it `2px` thick, and leave a `2px` gap around the **outside** of
   each button.

<details>
<summary>Answer</summary>

**1.** No, they'll have **square corners**. The round corners come from CrystalGUI's `button` rule. It's more specific
than your `*` rule, but it's on CrystalGUI's list. Your rule is on your own list, so it wins.

**2.** These are the two built-in rules. The first one sets other properties too, but this is the one that matters here:

```css
* {
    outline-offset: -2px;
}

:focus-visible {
    outline: 2px var(--focus-ring, #0060df);
}
```

The second rule draws the line around whichever element players have reached with the keyboard. It doesn't name a type,
so it can choose an element of any type. The first rule puts the line inside the element's edges. To change the line for
your buttons, add this rule at the end of `quests.css`:

```css
button:focus-visible {
    outline: 2px solid #f4e9d8;
    outline-offset: 2px;
}
```

Your rule beats both of the built-in ones, because it's on your list. It only chooses buttons, so other elements keep
the built-in line.

**You should see:** square corners on your buttons while you have the `*` rule. After you delete it, the round corners
come back. With the `button:focus-visible` rule, pressing **Tab** puts a cream line around an **Accept** button, with a
small gap between them.

**If you don't:** if the corners stay square after part 1, check that you deleted the `*` rule and saved the file. If
the line around the button isn't cream, check the spelling of `:focus-visible`, and make sure there's no space before
it.

Before you start the next lesson, delete the `button:focus-visible` rule. Then your board will match the finished files
below.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. This lesson changed `quests.css` and
`QuestBoard.java`. The other files are the same as in the last lesson.

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/quests.css</code></summary>

```css
.board {
    padding: 24px;
    gap: 12px;
    background: #2b2118;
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
}

.title {
    flex-grow: 1;
}

.reward {
    flex-direction: row;
    align-items: center;
    gap: 6px;
}

text {
    color: gold;
}

.title {
    font-weight: bold;
}

#heading {
    font-size: 32px;
}

.panel.new {
    border: 2px solid gold;
}

text.new {
    background: darkgreen;
}

.panel text {
    color: #f4e9d8;
}

.panel > text {
    text-decoration-line: underline;
}

.reward * {
    font-size: 16px;
}

.panel.new > .reward text {
    color: gold;
}

#heading,
.title {
    text-shadow: 2px 2px 0px black;
}

.panel.accepted {
    background: darkolivegreen;
}

button {
    padding-left: 16px;
    padding-right: 16px;
    background: #d9a93f;
    color: #2b1d0c;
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

        append(heading, quests, new UIText("Come back tomorrow."));
    }

    // The number of emeralds in a quest's reward
    private static UIText amount(String emeralds) {
        UIText amount = new UIText(emeralds);
        amount.addClass("amount");
        return amount;
    }

    // One quest's panel: its title, its reward and an Accept button
    private static UIElement questPanel(String quest, UIText amount) {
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

## Optional stylesheets

You don't have to read this section now. CrystalGUI also comes with two stylesheets that aren't built-in styles. **Your
app only uses them if you add them:**

| Stylesheet | What it does |
|---|---|
| [`crystalgui:ore`](#ore) | uses pictures and Minecraft's font to change how buttons, text fields, tabs and other controls look |
| `crystalgui:decorations` | adds colours to [classes for files](#decorations), such as files that have changed |

To add one, put its name in your app's `.sheet(...)`, **before your own stylesheet**. For example, this line in
`QuestBoardApp.java` would add Ore to your quest board. Later lessons don't use Ore, so if you try it, change the line
back afterwards. Restart the game each time you change it:

```java
            .sheet("crystalgui:ore", "mymod:quests")        // your own stylesheet goes last
```

**An optional stylesheet's rules are on your list, not CrystalGUI's, so your own rules don't always win.** CrystalGUI
treats its rules in the same way as yours: the more specific selector wins. If both selectors are equally specific, the
rule in the last stylesheet wins. That's why yours goes last.

`.sheet(...)` works for pages that you show with `.routes(...)`. At the moment, it doesn't work if you use
`.content(...)` to show a page that's a Java class.

### Ore

Ore uses pictures instead of flat colours for buttons, dropdowns, text fields, checkboxes, switches, sliders, tabs,
scrollbars and the dividers in a `SplitView`. It also makes these changes:

- **Every element uses the Minecraft font that comes with CrystalGraphics,** the mod that CrystalGUI uses to draw
  everything. Its `font-size` is `20px`. All text is `2px` lower than usual. Ore gives every element its own
  `font-family`, so elements don't inherit one from their container. To use another font, give it to the text itself.
- **Buttons, dropdowns, text fields, switches, sliders and tabs have square corners,** because any round corners are
  part of their pictures.
- **Some sizes are different:** text fields and switches are `28px` tall, and tabs are `36px` tall.
- **Some parts of a `GraphView` don't follow the rules above.** Node titles are `18px`. Text fields and dropdowns
  beside a port are `22px` tall, with `14px` text and `4px` round corners. They have a flat background instead of a
  picture.
- **The class `panel` has styles too:** a picture for its background, a `gap` of `8px`, and `10px` of padding, except
  for `14px` at the bottom. Any of your own elements with the class `panel` get these styles too, except for properties
  you set in your own `.panel` rule. Your quest board's `.panel` rule already sets its `gap`, `padding` and
  `background`, so its panels keep your own.

**Ore has its own rules for states,** such as `button:hover`. They're more specific than a rule for `button` or for one
class, such as `.accept`. If you change an element's `background`, add rules for its states as well, such as
`.accept:hover`. Put your stylesheet after Ore, as in the example above.

### Decorations

In apps with an editor and a list of files, CrystalGUI can give a file or its tab a class, such as when the file has an
error. This stylesheet gives each of these classes a text colour:

`decoration-modified`, `decoration-added`, `decoration-deleted`, `decoration-renamed`, `decoration-untracked`,
`decoration-conflict`, `decoration-ignored`, `decoration-error`, `decoration-warning`, `decoration-info`,
`decoration-dirty`, `decoration-readonly` and `decoration-running`.

It also draws a line through text with the class `decoration-deleted`. **You don't need to add these classes yourself.**
CrystalGUI adds them, and this stylesheet only chooses how they look.

---

## Read the built-in rules

Use this table when you want to see exactly what the built-in styles do to an element. Open the stylesheet, then search
for the element's type or class. [Element types](../reference/element-types.md#elements-you-can-use) lists the types.
An element can have rules in more than one stylesheet, so if you don't find the property you're looking for, check the
others too:

| Stylesheet | What it styles |
|---|---|
| [`core.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/core.css) | every element, the outline that shows which element players have reached with the keyboard, and your app's pages |
| [`widgets.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/widgets.css) | buttons, checkboxes, switches, sliders, `SplitView`, `ContextToolbar`, tabs and `MarkupView` |
| [`overlays.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/overlays.css) | text fields, popups, `FrameStatsOverlay`, and the classes `row`, `column`, `spacer` and `label` |
| [`editor.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/editor.css) | `TextEditor` and scrollbars |
| [`panels.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/panels.css) | `ProgressBar`, `RadarChart` and `EmptyState` |
| [`config-kit.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/config-kit.css) | forms, search fields, `ColorSelector`, the sizes and layout of graph nodes and ports, and the mouse pointer for buttons and other controls |
| [`graph.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/graph.css) | how a `GraphView` looks, including its nodes and ports. It also styles the panels in the shader graph editor |
| [`game.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/game.css) | Minecraft items, blocks, fluids and entities |
| [`scene.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/scene.css) | `SceneView` and `SceneMarker` |
| [`profiler.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/profiler.css) | timelines and frames |

[What built-in styles are](#what-built-in-styles-are) explains values like `var(--button-bg, #9A9A9A)`. [Use CSS
variables to reuse colours and sizes](07-reuse-colours-and-sizes-with-variables.md) has more about `var()`.

---

## You can now

- find the built-in rules for any element
- change only the built-in styles you want to, or turn one off
- explain why your rule beats a built-in one, even when it's less specific
- give an element its own colours for each state, with the rules in the right order

---

## Next

Your rules always beat the built-in ones. But what happens when **your own** rules disagree, and the wrong one wins?
Next, [Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md) shows you how to
find out why, and how to fix it.
