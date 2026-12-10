---
title: Use your own rules to change CrystalGUI's built-in styles
description: Find out why elements already have colours and sizes, then use your own rules to change your quest board's buttons.
sidebar_position: 3
kind: lesson
---

# Use your own rules to change CrystalGUI's built-in styles

<!-- remake: python tools/studio/studio.py take css/core/03-change-the-built-in-styles -->

On the [starter quest board](00-get-the-starter-quest-board.md), press **Accept** on *Feed the wolves*. The quest is
accepted, and its button is **disabled**, so pressing it again does nothing. But the button still looks exactly like
the one you can press: it's gold, and it gets lighter when you point at it. Players can't tell that they've already
accepted that quest.

CrystalGUI has rules that make a disabled button look different. They're part of its **default CSS rules**, called
**built-in styles**, which decide how elements look unless your own rules change them. **So why don't you see them?**

In this lesson, you'll find the built-in rules for buttons, and see which of them your own rules replace. Then you'll
find out why your rule wins, and give an accepted quest's button colours that show it can't be pressed. Here's the board
at the end of the lesson, after a player has accepted *Feed the wolves*:

<img src="../../../images/css/core/03-change-the-built-in-styles/finished.webp" alt="The starter quest board at the end of the lesson, after Feed the wolves has been accepted. Its Accept button is dark brown with a light brown word. The Accept button in Find the lost wolf is still gold, the count says 1 of 2 and the progress bar is half full" width="636">

**Get ready to:**

- find the built-in rules for any element
- see which built-in styles your rules replace, and which they keep
- choose how a button looks when players can't use it

First, let's look at what built-in styles are. Then you'll use your own rules to change them.

---

## What built-in styles are

Here's how the starter's `QuestPage.java` makes each **Accept** button:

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

1. [Find a built-in style, and see what your rules keep](#find-a-built-in-style-and-see-what-your-rules-keep)
2. [Make an accepted quest's button look disabled](#make-an-accepted-quests-button-look-disabled)

After the steps, you'll learn [how to turn a built-in style off](#turn-off-a-built-in-style), then see the built-in
styles that [every element](#every-element) and [some classes](#classes-that-already-have-styles) have. Last,
[Optional stylesheets](#optional-stylesheets) and [Read the built-in rules](#read-the-built-in-rules) are there for when
you need to look something up.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** You'll use states, such as `:hover`,
  and [Bring the quest panel to life](../introduction/08-bring-the-quest-panel-to-life.md) introduces them.
- **A fresh copy of [the starter quest board](00-get-the-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. Save it after each change, unless
  a step tells you to wait. The window changes without restarting the game.

---

## Find a built-in style, and see what your rules keep

Let's find the rules that CrystalGUI gives every button, and see them on your board. Then you'll see which of them your
own rules replace.

### 1. Find the rules for your buttons

Before you change how a disabled button looks, it helps to know what the built-in styles already do to buttons. They're
ordinary CSS, so you can read them yourself. Most of the rules for buttons are in
[widgets.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/widgets.css). Open it, and search for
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
| `button:disabled` | while the button is **disabled**, which means players can't use it | a dimmer colour for the word. It sets the background too, but in CrystalGUI's own themes, that's the same colour as an ordinary button's |

In the file, there's another rule between the first two. It's for words that don't fit on a button, so you don't need it
here.

Your **Accept** buttons are gold, because the starter's own rules for `.accept` say so. To see the built-in rules on
their own, take those away for a moment. In `quest.css`, find the four rules whose selectors start with `.accept`:
`.accept`, `.accept:hover`, `.accept:active` and `.accept:focus-visible`. **Cut** them, with **Ctrl+X** (**⌘+X** on a
Mac), so you can paste them back afterwards. Save the file, then point at one of the **Accept** buttons. Don't press
it, because that would accept its quest.

**You should see:** both **Accept** buttons are grey, with round corners, and only as big as their word and a
little padding. While you point at one, its grey changes a little. In *Crystal Dark*, which CrystalGUI uses unless the
player chooses another theme, it gets slightly lighter. In *Crystal Light*, it gets slightly darker:

<img src="../../../images/css/core/03-change-the-built-in-styles/step-1.webp" alt="The starter quest board with only the built-in styles for its buttons. Both Accept buttons are grey, with round corners, and only as big as their word and a little padding. The mouse is over the one in Feed the wolves" width="636">

Here's one of those buttons up close, in each of CrystalGUI's two themes. On the left, the mouse isn't over it. On the
right, it is:

<img src="../../../images/css/core/03-change-the-built-in-styles/step-1-themes.webp" alt="An Accept button with only the built-in styles, up close, four times. In Crystal Dark it's dark grey, and slightly lighter with the mouse over it. In Crystal Light it's light grey, and slightly darker with the mouse over it" width="844">

**If you don't:** if a button is still gold, check that you cut all four rules, then save again.

That's how every button looks with only the built-in styles. Now paste the four rules back where they were, with
**Ctrl+V** (**⌘+V** on a Mac), and save. The buttons are gold again.

You can find the rules for any other element in the same way. [Read the built-in rules](#read-the-built-in-rules) says
which file to open, and you then search for the element's type. **An element can have rules in more than one file.** For
example, `config-kit.css` also has a rule for `button`. It sets `cursor`, which changes the mouse pointer while it's
over a button.

### 2. See which built-in styles your rule keeps

Your buttons now have the starter's `.accept` rule **and** the built-in `button` rule. Here's the starter's rule:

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
}
```

Some properties are in both rules, such as `background`, `color` and `border-radius`. For those, the starter's rule
wins, so the buttons are gold. Others are only in the built-in rule. `.accept` doesn't say where the word goes, but the
word is in the middle of each button. That's the built-in `justify-content` and `align-items` at work.

**Your rule only replaces the properties you write in it.** The built-in rule still sets all the others.

It works the other way too. In the `.accept` rule, delete the line `color: #2b1d0c;`, then save.

**You should see:** the word *Accept* changes colour on both buttons. In *Crystal Dark*, it's almost white, so it's hard
to read on the gold. In *Crystal Light*, it's almost black. Your rule doesn't set `color` any more, so **the built-in
value comes back**. Here's an **Accept** button up close, in each theme:

<img src="../../../images/css/core/03-change-the-built-in-styles/step-2.webp" alt="A gold Accept button up close, in each theme, with the color line deleted. In Crystal Dark the word is almost white, and in Crystal Light it's almost black" width="470">

**If you don't:** if the word is still dark brown, check that you deleted the line from the `.accept` rule, not from
`.accept:hover` or another rule, and that you saved.

Put the line back, and save again. **When you change an element's background, choose its text colour too.** The
built-in colour for the word comes from the player's theme, so it might be hard to read on your background.

You can now change one built-in style without losing the others.

---

## Make an accepted quest's button look disabled

Now let's come back to the button from the start of this lesson. First, you'll find out why the built-in colours for a
disabled button don't show. Then you'll give it colours of your own.

### 3. Find out why a disabled button stays gold

The starter's Java disables a button when its quest is accepted. These lines are in `questPanel(...)`, in
`QuestPage.java`. You don't need to change them:

```java
        accept.onPressed.connect(() -> {
            panel.addClass("accepted");
            accept.setEnabled(false);
            ...
        });
```

`accept.onPressed.connect(...)` runs the lines between `{` and `}` each time a player presses that button. The `...`
stands for the lines that change the count and fill the progress bar. **`accept.setEnabled(false)`** disables the
button, so pressing it doesn't do anything, and starts the button's `:disabled` state. To let players use it again,
Java would call `accept.setEnabled(true)`.

So once a quest is accepted, two rules choose its button, and they disagree about its background and its word's colour:

| Whose rule is it? | Its selector | Its background |
|---|---|---|
| yours | `.accept` | gold |
| CrystalGUI's | `button:disabled` | a colour from the player's theme |

`button:disabled` has a type **and** a state, so it's more specific than `.accept`, which has one class. **When you
accept a quest, will its button turn the theme's colour, or stay gold?** Make your guess, then press **Accept** on
*Feed the wolves*. Point at that button, and try to press it again.

**You should see:** the count says *1 of 2*, and the progress bar fills up by half. The button **stays gold**, and it
still gets lighter while you point at it. Pressing it again does nothing:

<img src="../../../images/css/core/03-change-the-built-in-styles/step-3.webp" alt="The board after pressing Accept on Feed the wolves, with the mouse over that button. The count says 1 of 2 and the progress bar is half full, but the button is still gold, and lighter than the one in Find the lost wolf" width="636">

**If you don't:** if the button turns grey, check that the four `.accept` rules from step 1 are back in `quest.css`.

**Closing the window starts the board again.** The next time you open it, neither quest has been accepted.

Your less specific rule won! To see why, go back to the decorator. This time, both lists mention the front door:

> **The decorator's list:** Paint **the front door** black.
>
> **Your list:** Paint **every door** red.

If both lines were on your list, *the front door* would win, because it's more exact than *every door*. **But it's your
house, so your list beats the decorator's, even when theirs is more exact.** Every door is red, including the front
door.

`button:disabled` is on CrystalGUI's list, and `.accept` is on yours. They disagree about `background` and `color`, so
yours wins. **CrystalGUI only checks which selector is more specific when both rules are on the same list.** That's why
the first of [the three questions](../introduction/07-make-your-rules-work-together.md#1-find-out-which-rule-wins) is
*Is only one of the rules yours?*

The same goes for the built-in `button:hover` and `button:active`. That's why the starter needs its own `.accept:hover`
and `.accept:active`, which the Introduction showed you how to write.

### 4. Give disabled buttons your own colours

The built-in colours for a disabled button can't show any more, so your stylesheet needs its own. Add this rule at the
**very end** of `quest.css`:

```css
.accept:disabled {
    background: #4a3d2a;
    color: #b8a88f;
}
```

This says ***"Find every element with the class accept, but only while it's disabled. Make its background dark brown,
and make its text light brown."***

`.accept` and `.accept:disabled` are both on your list, so this time, the more specific selector does win.
`.accept:disabled` has a class **and** a state, so it beats `.accept`.

**This rule has to go last.** If players point at a disabled button, it still has the `:hover` state, and if they press
it with the mouse, it still has `:active`. `.accept:hover`, `.accept:active` and `.accept:disabled` each have a class
and a state, so they're equally specific, and the one lowest in the file wins. At the end of the file,
`.accept:disabled` beats the other two.

Save the file. If you've already accepted *Feed the wolves*, its button changes straight away, because it's already
disabled. If you haven't, press **Accept** on it now. Then point at that button, and try to press it again.

**You should see:** the accepted quest's button is dark brown, with a light brown word. It stays dark brown when you
point at it or press it. The button in *Find the lost wolf* is still gold, and you can still press it:

<img src="../../../images/css/core/03-change-the-built-in-styles/step-4.webp" alt="The board after pressing Accept on Feed the wolves, with the mouse over that button. It's dark brown with a light brown word. The Accept button in Find the lost wolf is still gold" width="636">

Here's that button up close, first as it is, then with the mouse over it. It's the same dark brown both times, because
`.accept:disabled` is last. Pressing it doesn't change it either:

<img src="../../../images/css/core/03-change-the-built-in-styles/step-4-states.webp" alt="The accepted quest's disabled Accept button up close, first as it is, then with the mouse over it. It's the same dark brown with a light brown word both times" width="424">

**If you don't:**

- **The accepted quest's button turns gold when you point at it or press it:** move the `.accept:disabled` rule to the
  end of `quest.css`.
- **It stays gold all the time:** check the spelling of `:disabled`, and make sure there's no space before it.

Your buttons now show players which quests they've already accepted!

---

## Turn off a built-in style

So far, you've changed built-in styles by choosing a different colour. Sometimes, you may want to remove one
completely, such as the round corners. You can't delete a built-in rule, but you can **give the property a value that
turns it off.**

Here's how to do that for the **Accept** buttons. **You don't need to change your board.** To use one of these lines,
put it in the rule the table names. If the rule already sets that property, replace its line:

| What to remove | The line, and its rule | What you get |
|---|---|---|
| its round corners | `border-radius: 0;`, in `.accept` | square corners |
| its background | `background: none;`, in `.accept` | a button with only a word, so you can see what's behind it. This also removes the built-in backgrounds for `:hover`, `:active` and `:disabled`, but not the ones in your own rules, such as `.accept:hover` |
| its padding | `padding: 0;`, in `.accept` | no space between the word and the sides of the button. `.accept` sets the button's width and height, so you'll only see the difference on a button without them |
| its smallest height | `min-height: 0;`, in `.accept` | a button that's only as tall as its word and padding need it to be, unless a rule sets its `height`, as `.accept` does |
| the outline that shows players which button they've reached with the keyboard | `outline: none;`, in `.accept:focus-visible` | no outline. **Only remove it if you show which button they've reached in another way** |

Here's each line at work, apart from `min-height`. The row for `padding` uses a plain button, with no class, because
`.accept`'s width and height would hide the difference, and a plain button with no change is beside it. The built-in
`min-height` is `28px`, and a button with a `20px` word is already taller than that, so `min-height: 0` only makes a
difference on a button with smaller text. With `background: none`, the word is still dark brown, so it's
hard to read on the board. Give it a lighter `color` when you remove its background. The last one is an **Accept**
button reached with **Tab**:

<img src="../../../images/css/core/03-change-the-built-in-styles/turn-off.webp" alt="Five buttons, each labelled with one rule. With border-radius 0, the gold button has square corners. With background none, only its gold border and a dark word are left. A plain grey button, then the same button with padding 0, which is a little narrower. With outline none, a gold button reached with Tab has no outline" width="880">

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

Here are the last two rows at work, on the board's checkbox after you reach it with **Tab**. The starter has no outline
rule for the checkbox, so the line is the built-in one, inside its edges:

<img src="../../../images/css/core/03-change-the-built-in-styles/focus-line.webp" alt="The checkbox Hide accepted quests after pressing Tab, up close, with a blue line just inside its edges" width="375">

That's why, in [Lesson 2: Use selectors to choose which elements your CSS changes](02-choose-elements-with-selectors.md#7-choose-everything-inside-an-element), `.words { font-size: 15px; }`
wouldn't make *Reward* and *Emeralds* smaller. Each piece of text already has its own `font-size`, so that page uses
`.words *`.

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
app, or part of it, [a theme of its own](10-make-and-use-themes-with-global-variables.md). The built-in colours for item
slots are the same in all of CrystalGUI's own themes.

---

## Classes that already have styles

A built-in rule can choose a class too. Four class names that you might choose for your own elements already have
built-in styles. Their rules are in
[overlays.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/overlays.css):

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

Here are those two buttons, first with the built-in `16px` gap, then with your `8px`:

<img src="../../../images/css/core/03-change-the-built-in-styles/row-gap.webp" alt="Two buttons, Accept and Decline, side by side, first 16 pixels apart, then 8 pixels apart" width="750">

If you don't want any of those styles, choose another name, such as `quest-row`. **The built-in styles also use these
names**, so don't choose them either:

- names that start with two underscores, such as `__content__`
- names that start with `app-inspector`, `completion-kind-`, `cue-selector` or `noderole-`
- `decoration-library`, and `decoration-error` on a `Tab`
- `scene-tool` on a button, and `pinned` on a `SceneMarker`. `SceneToolButton` already has the class `scene-tool`

---

## Optional stylesheets

You don't have to read this section now. CrystalGUI also comes with two stylesheets that aren't built-in styles. **Your
app only uses them if you add them:**

| Stylesheet | What it does |
|---|---|
| [crystalgui:ore](#ore) | uses pictures and Minecraft's font to change how buttons, text fields, tabs and other controls look |
| `crystalgui:decorations` | adds colours to [classes for files](#decorations), such as files that have changed |

To add one, put its name in your app's `.sheet(...)`, **before your own stylesheet**. For example, this line in
`WolfQuest.java` would add Ore to your quest board. The other core pages don't use Ore, so if you try it, change the
line back afterwards. Restart the game each time you change it:

```java
            .sheet("crystalgui:ore", "wolfquest:quest")        // your own stylesheet goes last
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
| [core.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/core.css) | every element, the outline that shows which element players have reached with the keyboard, and your app's pages |
| [widgets.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/widgets.css) | buttons, checkboxes, switches, sliders, `SplitView`, `ContextToolbar`, tabs and `MarkupView` |
| [overlays.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/overlays.css) | text fields, popups, `FrameStatsOverlay`, and the classes `row`, `column`, `spacer` and `label` |
| [editor.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/editor.css) | `TextEditor` and scrollbars |
| [panels.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/panels.css) | `ProgressBar`, `RadarChart` and `EmptyState` |
| [config-kit.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/config-kit.css) | forms, search fields, `ColorSelector`, the sizes and layout of graph nodes and ports, and the mouse pointer for buttons and other controls |
| [graph.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/graph.css) | how a `GraphView` looks, including its nodes and ports. It also styles the panels in the shader graph editor |
| [game.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/game.css) | Minecraft items, blocks, fluids and entities |
| [scene.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/scene.css) | `SceneView` and `SceneMarker` |
| [profiler.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/profiler.css) | timelines and frames |

[What built-in styles are](#what-built-in-styles-are) explains values like `var(--button-bg, #9A9A9A)`. [Lesson 9: Use CSS variables to reuse colours and sizes](09-reuse-colours-and-sizes-with-variables.md) has more about `var()`.

---

## Try it yourself

1. Suppose you add this rule at the end of `quest.css`. **Will your Accept buttons have square corners?** Make your
   guess, then add the rule and save:

```css
button {
    border-radius: 0;
}
```

2. Delete that rule, then click an empty part of the board. Press **Tab** until you see a line inside the edges of the
   checkbox, *Hide accepted quests*. **Which two built-in rules draw that line and put it inside the checkbox's
   edges?** Find them in [core.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/core.css). Now
   give only your checkbox a cream line, `#f4e9d8`. Make it `2px` thick, and leave a `2px` gap around the **outside**
   of the checkbox.

<details>
<summary>Answer</summary>

**1.** No, they **keep their round corners**. This time, both rules are on your list, so CrystalGUI checks which one is
more specific. `.accept` has a class, and `button` only has a type, so `.accept`'s `border-radius: 8px` wins. In step 3,
your rule beat a more specific one only because that one was on CrystalGUI's list.

**2.** These are the two built-in rules. The first one sets other properties too, but this is the one that matters here:

```css
* {
    outline-offset: -2px;
}

:focus-visible {
    outline: 2px var(--focus-ring, #0060df) solid;
}
```

The second rule draws the line around whichever element players have reached with the keyboard. It doesn't name a type,
so it can choose an element of any type. The first rule puts the line inside the element's edges. To change the line for
your checkbox, add this rule at the end of `quest.css`:

```css
checkbox:focus-visible {
    outline: 2px solid #f4e9d8;
    outline-offset: 2px;
}
```

Your rule beats both of the built-in ones, because it's on your list. It only chooses checkboxes, so other elements keep
the built-in line. It's the same line that the starter's `.accept:focus-visible` rule gives the **Accept** buttons.

**You should see:** the **Accept** buttons keep their round corners while you have the `button` rule. With the
`checkbox:focus-visible` rule, pressing **Tab** puts a cream line around the checkbox and its words, with a small gap
between them.

<img src="../../../images/css/core/03-change-the-built-in-styles/try-it-answer.webp" alt="The starter quest board after pressing Tab, with a cream line around the checkbox Hide accepted quests and its words, a small gap outside them" width="636">

**If you don't:** if the corners turn square, check that the starter's `.accept` rule still has its `border-radius`
line. If the line around the checkbox isn't cream, check the spelling of `:focus-visible`, and make sure there's no space
before it.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. They're the [starter quest
board](00-get-the-starter-quest-board.md) with this lesson's change: `quest.css` has the `.accept:disabled` rule at the
end. The other files are the same as the starter's. The answers to *Try it yourself* aren't in them.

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

.accept:disabled {
    background: #4a3d2a;
    color: #b8a88f;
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

- find the built-in rules for any element
- change only the built-in styles you want to, or turn one off
- explain why your rule beats a built-in one, even when it's less specific
- give a button its own colours while it's disabled, with the rules in the right order

---

## Next

Your rules always beat the built-in ones. But what happens when **your own** rules disagree, and the wrong one wins?
Next, [Lesson 4: Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md) shows you how to
find out why, and how to fix it. Like every core page, it starts fresh from the starter quest board.
