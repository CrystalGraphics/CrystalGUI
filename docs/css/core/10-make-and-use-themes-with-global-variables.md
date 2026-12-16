---
title: Make and use themes, with global variables that work in every stylesheet
description: Make a theme that matches your quest board's window to the board, then a winter one that players can switch to.
sidebar_position: 10
kind: lesson
---

# Make and use themes, with global variables that work in every stylesheet

<!-- remake: python tools/studio/studio.py take css/core/10-make-and-use-themes-with-global-variables -->

The [starter quest board](00-get-the-starter-quest-board.md) is brown and gold, but the window around it isn't. Look at
the title bar above the board. It's dark, see-through glass, and its title is almost white, like every other window's.
**No rule in `quest.css` can change it, not even one for `:root`.** [Lesson 9: Use CSS variables to reuse colours and sizes](09-reuse-colours-and-sizes-with-variables.md#the-root-element) shows that your app has its own root element, its
`document`, with everything your app shows inside it. Your stylesheets only change the elements inside that `document`, and the title
bar isn't one of them. It belongs to CrystalGUI's desktop, which has a root element of its own.

So the title bar's colours come from somewhere that isn't in any app's stylesheet: a **theme**. **A theme is a set of
CSS variables, with values that are ready to use.** You choose one for your app, and CrystalGUI uses it for everything
that belongs to your app, wherever it is: your page, your window's title bar, and the tooltips, menus and dialogs your
app opens. CrystalGUI's own elements, such as buttons, use its variables too. Give your app a different theme, and all
of those can change together.

In this lesson, you'll make a theme called *Wolf den*, so your window matches your board. Then you'll make *Winter den*,
which turns everything icy blue, and add a switch so players can choose between them.

Here's the board at the end of this lesson, first in *Wolf den*, then with its switch on, in *Winter den*:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/finished.webp" alt="The board twice. In Wolf den, its window and title bar are brown and its highlights gold. With the switch on, in Winter den, they're dark blue with light blue highlights" width="880">

**Get ready to:**

- make a theme, and use it for your app's window
- use its colours on your board
- make a second theme from the first, and let players switch between them
- give one panel a theme of its own

---

## What a theme is

In [Lesson 3: Use your own rules to change CrystalGUI's built-in styles](03-change-the-built-in-styles.md), you can read
CrystalGUI's own rule for buttons. Here's
the line that sets their background:

```css
button {
    background: var(--button-bg, #9A9A9A);
}
```

You now know how to read it: *"Make the background button-bg. If that has no value, make it grey."* Where does
`--button-bg` get its value? Your stylesheet doesn't set it. **It comes from the theme.**

CrystalGUI comes with two themes, called *Crystal Dark* and *Crystal Light*. Players have *Crystal Dark* by default
unless they choose another one. **Each theme is a file of CSS.** These lines from two of CrystalGUI's files decide a
button's background in *Crystal Dark*:

```css
/* base.css, which every theme starts from */
theme {
    --button-bg: var(--surface-raised);
}

/* crystal-dark.css, Crystal Dark's own file */
theme {
    --surface-raised: #2B2B2B;
}
```

*Surfaces* are backgrounds, and a *raised* one looks closer to players than what's behind it, like a button.
`--button-bg` is made from `--surface-raised`, in the same way as [one variable made from
another](09-reuse-colours-and-sizes-with-variables.md#6-make-one-variable-from-another). So each theme
only has to set `--surface-raised`, and that decides the colour of ordinary buttons:

| Theme | It sets | Ordinary buttons are |
|---|---|---|
| *Crystal Dark* | `--surface-raised: #2B2B2B;` | dark grey |
| *Crystal Light* | `--surface-raised: #E4E4E8;` | light grey |

**The button's rule is the same in both themes.** Only the variable's value is different. Here's a window with some of
CrystalGUI's own elements, and no stylesheet of its own, first in *Crystal Dark*, then in *Crystal Light*. The title
bar, the button, the checkbox and the switch all change:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/crystal-themes.webp" alt="A window with a button, a ticked checkbox and a switch, and no stylesheet of its own, twice. In Crystal Dark, the title bar, the button and the switch are dark. In Crystal Light, they're light" width="880">

### A whole set of pots

In [Lesson 9: Use CSS variables to reuse colours and sizes](09-reuse-colours-and-sizes-with-variables.md), you fill your own
pots of paint and put labels on them. **A theme is a whole set of pots that are
already filled.** Every set has pots with the same labels, but the paint can be different. Suppose the decorator's own
list says:

> - Paint the doors with **main colour**.
> - Paint the window frames with **edges**.

One set has blue paint in its **main colour** pot, and another has green. If the decorator brings the first set, the
doors are blue. If they bring the second set, the same doors are green, and **nobody has to change the list**. Your own
list can use the pots from the set too.

When you make a theme, you don't have to fill every pot yourself. You can start from another theme, and only refill the
ones you want to change.

### Why a theme has a `theme` block

`theme { ... }` is written like a rule, but `theme` isn't a type of element, so it doesn't choose any elements. **It's
where a theme keeps its values.**

Why doesn't a theme set them on `:root`, as you set yours? Because a rule for `:root` sets a variable on one root
element, so it only reaches one app. A theme has to reach elements with different root elements. Your board is inside
your app's `document`. Your window's title bar is part of an element called `window`, which is on CrystalGUI's desktop,
and the desktop has a `document` of its own. CrystalGUI shows your app's `document` inside that window:

```text
the desktop's document              your app's document, which your :root rule chooses
└─ window, with its title bar       └─ clientroot
   (your app is shown in here)         └─ .board
```

**So a theme's values don't belong to any element.** Instead, CrystalGUI puts elements **in** a theme. When your app
opens, it puts your app's `document` in your app's theme, so everything inside it is in that theme too. **It also puts
each of your app's window frames in it**, even though they're on the desktop. That's how your theme can colour your
title bar. If your app's theme changes, CrystalGUI changes both.

For an element in your app, CSS looks for a variable's value in this order:

1. on the element that uses it
2. on each element it's inside, up to the root element, where your `:root` rule sets your own variables
3. in your app's theme
4. in the fallback, if there is one

[Which value an element uses](#which-value-an-element-uses) has the whole order.

### Why they're called global variables

A variable you set on `:root`, such as `--quest-space`, is set on your app's root element, so it only works in your
app. A
theme's variables work for **every element in that theme**, in any app and on CrystalGUI's desktop, because CSS looks in
the theme for each of them. That's why they're called **global variables**. You use both kinds in the same way, with
`var(...)`. What's different is where they come from:

| | A variable on `:root` | A theme variable |
|---|---|---|
| **An example** | `--quest-space: 12px;` | `--surface-raised: #2B2B2B;` |
| **Where you set it** | in a rule for `:root`, in your stylesheet | in the `theme` block of a theme file |
| **What can use it** | any element in **your** app | any element in **that theme**, in any app. That includes the title bar of any app that uses the theme |
| **Good for** | a value that only your app needs, such as the gaps on your board | colours that should match the title bar, tooltips, menus and other built-in elements |

### Which theme an element is in

**Every element is in exactly one theme.** You choose your app's theme in Java, by its unique name, such as
`wolfquest:wolf-den`. It goes in `WolfQuest.java`, where you describe your app with its title and stylesheet. You'll
add it there in step 1. An element can also have a theme of its own, so that part of your page can look different, such
as one panel in the snow. That theme is used for everything inside the element too:

```java
// In WolfQuest: your whole app, its windows, and what they open
ApplicationKind.define("wolfquest:quest")
        .theme("wolfquest:wolf-den")

// In QuestPage: one panel, and everything inside it
feedPanel.setTheme("wolfquest:winter-den");
```

As with inherited colours, **the closest one wins**. This isn't a tree of elements, but of the places where a theme is
chosen:

```text
the player's theme                                   Crystal Dark, unless they choose another one
├─ CrystalGUI's taskbar, and apps with no theme      use the player's theme
└─ your app, with .theme("wolfquest:wolf-den")       uses Wolf den, and so do its window and title bar
   ├─ the rest of the board                          uses Wolf den
   └─ feedPanel, with its own theme                  uses Winter den, and so does everything inside it
```

When something in your app opens a tooltip, a menu or a dialog, that's in your app's theme as well. If it opens from an
element with its own theme, such as `feedPanel`, it uses that theme instead.

---

## What you'll do

This lesson's steps are in four sections. Each one ends with something that works, so you can stop there and come back
later:

1. [Make your own theme](#make-your-own-theme)
2. [Use its colours on your board](#use-its-colours-on-your-board)
3. [Make a winter theme](#make-a-winter-theme)
4. [Give one panel its own theme](#give-one-panel-its-own-theme)

After the steps, there's everything else you might need to look up, such as [the general theme
variables](#the-general-theme-variables), [how to choose a theme in Java](#choose-a-theme-in-java) and [what to check
when a theme doesn't work](#when-a-theme-doesnt-work).

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** You'll use CSS variables and
  `var(...)`, which [Lesson 9: Use CSS variables to reuse colours and sizes](09-reuse-colours-and-sizes-with-variables.md)
  explains.
- **A fresh copy of [the starter quest board](00-get-the-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. Each step tells you when to save
  your changes.
- **`QuestPage.java`, `WolfQuest.java` and `WolfQuestPlugin.java`,** in `src/main/java/com/example/wolfquest/`. If you
  need to restart the game, the step says so.

---

## Make your own theme

First, you'll make a theme for your window. Then you'll add a switch, and learn how to find the variable behind its
colour.

### 1. Make Wolf den

**This step has three small parts, because you won't see anything until they're all there.** First, let's make the
theme. Create `src/main/resources/assets/wolfquest/ui/themes/wolf-den.css`:

```css
/*
 * @theme   Wolf den
 * @id      wolfquest:wolf-den
 * @kind    dark
 * @extends crystalgui:crystal-dark
 */

theme {
    --fg: #f4e9d8;
    --window-glass-tint: #140f0ae6;
}
```

The comment at the top tells CrystalGUI about the theme. CSS usually skips comments, but **a theme needs this one**.
Keep each `@` line on a line of its own:

| Line | What it says |
|---|---|
| `@theme   Wolf den` | this file is a theme. *Wolf den* is the name players see if they choose a theme from a list |
| `@id      wolfquest:wolf-den` | its unique name, which you use in Java |
| `@kind    dark` | this is a dark theme, so its icons use their dark versions if they have them |
| `@extends crystalgui:crystal-dark` | start from *Crystal Dark*, with all of its variables. **You only have to set what you want to change** |

Then the `theme` block changes two of its variables. `--fg` is the colour of ordinary text in CrystalGUI's own elements,
such as a window's title. In these names, `fg` is short for *foreground*, which means text, and `bg` is short for
*background*. `--window-glass-tint` is the colour CrystalGUI adds to a window's glass. It's the board's dark brown, and
the last two letters, `e6`, make it only slightly see-through. Your board covers the rest of the window, so you'll only
see it in the title bar.

Next, CrystalGUI needs to know about the file. Your mod already tells CrystalGUI about your app in
`WolfQuestPlugin.java`. Add a line for the theme in the same place:

```java
    @Override
    public void register(Registrar add) {
        add.application(WolfQuest.APP);
        add.theme("wolfquest:wolf-den");
    }
```

`add.theme("wolfquest:wolf-den")` reads `assets/wolfquest/ui/themes/wolf-den.css`, so this name is the file's. The
theme's own unique name comes from `@id`. **Keep the two names the same,** so you never have to remember which is which.
CrystalGUI reads the themes your plugin lists once, before it first draws anything, and only in a player's game. A
dedicated server never reads them, because only players see themes.

Finally, choose the theme for your app. In `WolfQuest.java`, add this line above `.sheet("wolfquest:quest")`:

```java
            .theme("wolfquest:wolf-den")
```

Save all three files, restart the game and open **Wolf quest**.

**You should see:** your window's title bar is dark brown, and *Wolf quest* is the same cream as the text on your board.
The board itself looks the same as before. Here's the top of the window, first before *Wolf den*, then with it:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/step-1.webp" alt="The top of the window twice. Before Wolf den, its title bar is CrystalGUI's usual glass. With Wolf den, it's dark brown, with Wolf quest in cream" width="880">

**If you don't:** search the game's log for `ThemeRegistry`:

- **`no file at 'wolfquest:ui/themes/wolf-den.css'`** means the theme's file has the wrong name, or it's in the wrong
  folder.
- **`refusing 'wolfquest:ui/themes/wolf-den.css'`** means there's a mistake in the comment at the top. The rest of the
  message says what it is.
- **If there's no message with `ThemeRegistry` in it,** check that the `add.theme(...)` line is inside `register(...)`
  in `WolfQuestPlugin.java`. Then check that `.theme(...)` uses the same name as `@id`.

Your stylesheet couldn't change the title bar, but now your theme has. That's your first theme!

### 2. Add a switch

Later in this lesson, players will use a switch to choose between two themes. Let's put it on the board now. CrystalGUI
colours it from the theme, so in the next step it'll show you where a built-in colour comes from. **This step is setup,
so it's mostly Java.**

A `Switch` has a handle that slides from side to side, so it's good for turning something on or off. In
`QuestPage.java`, add this line below the `import` for `Checkbox`:

```java
import com.crystalgui.widget.control.Switch;
```

Below `heading.setId("heading");`, add the switch. It shares a row with the heading:

```java
        Switch winter = new Switch();

        UIElement top = new UIElement();
        top.addClass("top");
        top.append(heading, winter);
```

On the last line of the constructor, change `heading` to `top`:

```java
        append(top, options, quests, status, note);
```

Last, add this rule at the end of `quest.css`. It puts the heading on the left and the switch on the right:

```css
.top {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
}
```

Save both files, restart the game and open **Wolf quest**. Click the switch.

**You should see:** a switch on the right, level with *Wolf quests*. Its background is dark grey, and its round handle
is light. When you click it, the handle slides across and the background changes colour. Nothing else changes yet, and
that's right: you'll make it change the theme in step 7. Here's the board with its switch:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/step-2.webp" alt="The board with a switch on the right, level with Wolf quests" width="636">

And here's the switch up close, first off, then on:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/step-2-switch.webp" alt="The switch up close, off and on. Off, its background is dark grey. On, it's green and its handle has moved across" width="226">

**If you don't:**

- **The game doesn't start, or your code won't build:** check the new `import`.
- **The switch is under the heading:** check that the `.top` rule is in `quest.css`, and that `top.addClass("top")` is
  in your Java.

### 3. Find the variable behind a colour

The window matches now, but the switch's background is still *Crystal Dark*'s dark grey, and so is the checkbox's
square. Which variable sets their colour? You can follow a colour back to its variable, starting from the built-in rule.

Start with [widgets.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/widgets.css), where the
built-in rules for buttons are. Search for `switch {`. For now, you only need this line from its rule:

```css
    background: var(--switch-bg, #6E6E6E);
```

Now search for `--switch-bg` in [base.css](../../../core/src/main/resources/assets/crystalgui/ui/themes/base.css).
**`base.css` has variables that every theme starts with.** There, you'll find that this one is made from
`--surface-raised`:

```css
    --switch-bg: var(--surface-raised);
```

You could change either variable, but they change different elements:

| If you set | What changes |
|---|---|
| `--switch-bg` | only the backgrounds of switches. It's a **specific** variable |
| `--surface-raised` | every colour that's made from it, such as checkbox squares, buttons and switches. It's a **general** variable |

We want every built-in control to match, so let's use the general one. In `wolf-den.css`, add this line below `--fg`:

```css
theme {
    --fg: #f4e9d8;
    --surface-raised: #2b2118;
    --window-glass-tint: #140f0ae6;
}
```

**You don't have to restart the game this time.** When you run your mod from your project, saving a theme updates
everything that uses it, as with a stylesheet. Save the file, and make sure the switch is off.

**You should see:** the switch's background and the checkbox's square turn the same brown as the quest panels. The
**Accept** buttons don't change, because the starter's `.accept` rule gives them colours of their own. Here's the
heading's row up close, with the switch first in *Crystal Dark*'s grey, then with your `--surface-raised`:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/step-3.webp" alt="The heading's row up close, twice. The switch's background is dark grey in Crystal Dark, then very dark brown with --surface-raised" width="880">

And here's the row with the checkbox, in the same two ways:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/step-3-square.webp" alt="The row with the checkbox up close, twice. The checkbox's square is dark grey, then very dark brown" width="880">

**If you don't:** search the log for `refusing 'wolfquest:ui/themes/wolf-den.css'`. While there's a mistake at the top
of the file, CrystalGUI keeps using the last version that worked. If there's no message, check the spelling of
`--surface-raised`.

You can now follow a built-in colour back to its variable. **Change the general variable if you can, so everything still
matches. Use the specific one when only that kind of element should change.**

---

## Use its colours on your board

*Wolf den* has some of your board's colours, but `quest.css` still has its own copies. If they come from the theme
instead, you can change the board and its window together.

### 4. Use the theme's main colour

The board's cream is the same as *Wolf den*'s `--fg`. For its gold, we'll use `--accent`. That's a theme's main colour,
and CrystalGUI uses it to make small details stand out. *Crystal Dark*'s accent is blue, so we'll make *Wolf den*'s
gold. Add this line below `--surface-raised`:

```css
theme {
    --fg: #f4e9d8;
    --surface-raised: #2b2118;
    --accent: #ffd257;
    --window-glass-tint: #140f0ae6;
}
```

Then use both theme variables in `quest.css`. Only change the line that's shown for each rule:

| In this rule | Change this | To this |
|---|---|---|
| `.board` | `color: #f4e9d8;` | `color: var(--fg);` |
| `.accept:focus-visible` | `outline: 2px solid #f4e9d8;` | `outline: 2px solid var(--fg);` |
| `textfield` | `color: #f4e9d8;` | `color: var(--fg);` |
| `#heading` | `color: #ffd257;` | `color: var(--accent);` |
| `.title` | `color: #ffd257;` | `color: var(--accent);` |
| `.count` | `color: #ffd257;` | `color: var(--accent);` |
| `.progress` | `background: #ffd257;` | `background: var(--accent);` |

Your stylesheet doesn't set `--fg` or `--accent` anywhere. **CSS finds them in your app's theme**, as it did for
`--button-bg` in CrystalGUI's own rule. Save both files.

**You should see:** the board looks exactly the same. That's right, because its colours have the same values as before.

**If you don't:** if *Wolf quests* turns blue, check that `--accent` is in `wolf-den.css`, and that you've saved that
file. Without that line, your theme uses *Crystal Dark*'s blue.

Now let's change the theme. In `wolf-den.css`, change `#ffd257` to `tomato`, and save. ***Wolf quests*, both titles
and *0 of 2* turn red**, and so does the filled part of the progress bar, if you've accepted a quest. The **Accept**
buttons have golds of their own, so they don't change:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/step-4.webp" alt="The board with --accent set to tomato. Wolf quests, both titles and 0 of 2 are red. The Accept buttons are still gold" width="636">

Change `tomato` back to `#ffd257`, and save again.

### 5. Use the theme for the rest

The board's backgrounds and borders can come from the theme too. Three more general variables fit them. Add these lines
to `wolf-den.css`, with the rest of its colours:

```css
theme {
    --fg: #f4e9d8;
    --surface-raised: #2b2118;
    --surface-panel: #140f0a;
    --surface-recessed: #1b140e;
    --border-base: #5c4526;
    --accent: #ffd257;
    --window-glass-tint: #140f0ae6;
}
```

Each name says what the colour is for. *Panel* surfaces are large backgrounds, *raised* ones look closer to players,
like the quest panels, and *recessed* ones look pushed in, like a text box. `--border-base` is for ordinary borders.

Now change these ten lines in `quest.css`:

| In this rule | Change this | To this |
|---|---|---|
| `.board` | `background: #140f0a;` | `background: var(--surface-panel);` |
| `.panel` | `background: #2b2118;` | `background: var(--surface-raised);` |
| `.bottom` | `border: 1px solid #5c4526;` | `border: 1px solid var(--border-base);` |
| `.bottom` | `background: #1b140e;` | `background: var(--surface-recessed);` |
| `textfield` | `border: 1px solid #5c4526;` | `border: 1px solid var(--border-base);` |
| `textfield` | `background: #1b140e;` | `background: var(--surface-recessed);` |
| `.status` | `border: 1px solid #5c4526;` | `border: 1px solid var(--border-base);` |
| `.status` | `background: #1b140e;` | `background: var(--surface-recessed);` |
| `.bar` | `border: 1px solid #5c4526;` | `border: 1px solid var(--border-base);` |
| `.bar` | `background: #2b2118;` | `background: var(--surface-raised);` |

Save `wolf-den.css` first, then `quest.css`.

**You should see:** the board still looks the same. Now its brown backgrounds and borders come from the theme, as its
cream and gold already did.

**If you don't:** if part of the board turns grey or blue, its variable isn't in `wolf-den.css`, or its name is spelled
differently there. That element is using *Crystal Dark*'s value.

Let's check that it works. In `wolf-den.css`, change `--surface-panel` to `midnightblue`, and save. The board's
background turns dark blue. Built-in dialogs use the same variable, so if your board opened one, that would be dark blue
too:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/step-5.webp" alt="The board with --surface-panel set to midnightblue. The board's background is dark blue" width="636">

**Change it back to `#140f0a`, and save again.**

Your board now gets most of its colours from its theme. If you give it another theme, most of the board will change too.

---

## Make a winter theme

Now let's use that. You'll make a theme for winter, then let players switch to it.

### 6. Start from Wolf den

*Winter den* can start from *Wolf den*, so you only have to set the colours that are different. Create `winter-den.css`
in the same folder as `wolf-den.css`:

```css
/*
 * @theme   Winter den
 * @id      wolfquest:winter-den
 * @kind    dark
 * @extends wolfquest:wolf-den
 */

theme {
    --fg: #e6f3fb;
    --surface-raised: #213446;
    --surface-panel: #0d151d;
    --surface-recessed: #16222e;
    --border-base: #3a5a75;
    --accent: lightskyblue;
    --window-glass-tint: #0d151de6;
}
```

`@extends wolfquest:wolf-den` means *"Start from Wolf den."* *Wolf den* starts from *Crystal Dark*, so *Winter den* gets
every variable from both. If both of them set the same one, *Wolf den*'s value is used, unless *Winter den* sets it
too.

As before, CrystalGUI needs to know about the new file. In `WolfQuestPlugin.java`, add this line below the one for
*Wolf den*:

```java
        add.theme("wolfquest:winter-den");
```

Players will be able to choose it in the next step. For now, let's see how it looks. In `WolfQuest.java`, change the
theme's name:

```java
            .theme("wolfquest:winter-den")
```

**Which colours on your board won't turn blue?** Think about the colours that are still in `quest.css`. Make your
guess, then save all three files and restart the game. Open **Wolf quest**, but don't accept a quest yet.

**You should see:** the board and its title bar are dark blue. *Wolf quests*, the titles and the count are light blue,
and the details are very pale blue. **Some colours stay as they were:** the **Accept** buttons, the gold borders of the
panels and the emeralds, the emeralds' brown backgrounds, and the light brown *Reward*, *Quests accepted* and note.
*Emeralds* stays green. Their rules in `quest.css` don't use the theme:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/step-6.webp" alt="The board in Winter den. The board and its title bar are dark blue, the highlights light blue and the details very pale blue. The Accept buttons, the gold borders and the green Emeralds keep their colours" width="636">

**If you don't:** search the log for `ThemeRegistry`, as in step 1. If the board is still brown, check that the new name
is the same in `@id`, `add.theme(...)` and `.theme(...)`.

You didn't change `quest.css` at all. **The same stylesheet works with both themes.**

### 7. Let players switch

Let's put *Wolf den* back as the theme that the app starts with, then make the switch turn *Winter den* on and off.

The board needs to tell its app to change theme, so first we'll give it the app. In `WolfQuest.java`, change the
`.theme(...)` and `.routes(...)` lines to match these. The `.sheet(...)` line between them stays the same:

```java
            .theme("wolfquest:wolf-den")
            .sheet("wolfquest:quest")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new QuestPage(app)))
```

`.page("main", ...)` already gives your code `app`, which is the app that's opening. Its type is `AppContext`. Until
now, the board didn't need it. `new QuestPage(app)` passes it to the board.

Now open `QuestPage.java`. Add these two imports with the others:

```java
import com.crystalgui.application.AppContext;
import com.crystalgui.widget.overlay.Tooltip;
```

Then let the constructor take the app:

```java
    public QuestPage(AppContext app) {
```

Below `Switch winter = new Switch();`, add these two lines:

```java
        winter.onCheckedChanged.connect(on -> app.setTheme(on ? "wolfquest:winter-den" : "wolfquest:wolf-den"));
        Tooltip.attach(winter, "Winter colours");
```

- **`onCheckedChanged` runs whenever a player turns the switch on or off.** `on` is true when it's on.
- **`app.setTheme(...)` changes the theme for the whole app, while it's running.**
  `on ? "wolfquest:winter-den" : "wolfquest:wolf-den"` means *"Winter den if it's on, or Wolf den if it's off."*
- **`Tooltip.attach(...)` shows *Winter colours* when players point at the switch.** A switch has no words of its own,
  so it needs something that says what it's for.

Save both files, then restart the game. Open **Wolf quest**, and turn the switch on and off.

**You should see:** when the switch is on, **the board, its window and its title bar all turn blue**. When it's off,
they're brown again. When you point at the switch, its tooltip says *Winter colours*:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/step-7.webp" alt="The switch's tooltip, Winter colours, on a dark grey background" width="192">

**If you don't:**

- **The game doesn't start, or your code won't build:** check both imports, and the new `app` in both Java files.
- **Nothing changes when you use the switch:** check that both theme names match their `@id`s.

Players can now change their quest board's colours while they're using it!

### 8. Match the tooltip

Point at the switch again. The tooltip's text has your theme's colour, but **its background is still *Crystal Dark*'s
dark grey**. Why didn't it change? You can find out in the same way as in step 3. Tooltips use a variable called
`--tooltip-bg`, but `base.css` doesn't set it. This time, search for it in
[crystal-dark.css](../../../core/src/main/resources/assets/crystalgui/ui/themes/crystal-dark.css):

```css
    --tooltip-bg: #2B2D30;
    --tooltip-border: #323438;
```

*Crystal Dark* gives tooltips their own colours, instead of making them from general ones. So you need to set these
specific variables in your theme. **A theme can make one of its variables from another**, so let's use the colours that
*Wolf den* already has. In `wolf-den.css`, add these lines to the end of the `theme` block:

```css
    --tooltip-bg: var(--surface-raised);
    --tooltip-border: var(--border-base);
```

*Winter den* doesn't have these two lines, but it starts from *Wolf den*, so it gets both of them. **When *Winter den*
is on, will its tooltip be brown or blue?** Make your guess, then save the file. Point at the switch, turn it on, and
point at it again.

**You should see:** the tooltip has a brown background while *Winter den* is off, and a **blue** one while it's on:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/step-8.webp" alt="The switch's tooltip twice. In Wolf den, its background is brown. In Winter den, it's blue" width="400">

**If you don't:** if it's still grey, check the spelling of both names. They have to be in `wolf-den.css`, not
`winter-den.css`.

*Winter den* has its own `--surface-raised`, which is blue. **CrystalGUI puts all of a theme's variables together first,
then works out the ones that use `var(...)`.** So in *Winter den*, `--tooltip-bg` uses *Winter den*'s blue. You only had
to write each line once.

### 9. Add a variable of your own

Turn the switch on, and look at *Emeralds* in each panel. It's the same green as in *Wolf den*, and it looks out of
place on the icy blue. A frosty mint would fit better. **It should be a different colour in each theme, but none of
CrystalGUI's variables are for the name of a reward.** CSS has `light-dark()`, which chooses between two colours by
itself, but only by whether a theme is light or dark, and both of yours are `@kind dark`. **So add a variable of your
own.** In `wolf-den.css`, add this line to the end of the `theme` block:

```css
    --den-reward: #7be08a;
```

In `winter-den.css`, give it a different value:

```css
    --den-reward: #bff5dc;
```

Its name starts with `den`, so you can tell that it comes from your themes. Now use it in the `.item-name` rule in
`quest.css`:

```css
.item-name {
    color: var(--den-reward, #7be08a);
}
```

**Your own theme variable needs a fallback.** Some players need a **high-contrast theme**, which makes text and
controls easier to see. If a player chooses one, every app uses it, even yours. That theme doesn't have
`--den-reward`, so this rule uses `#7be08a`. Save both themes, then `quest.css`.

**You should see:** *Emeralds* is a pale mint while *Winter den* is on, and green while it's off. Here's one bottom row
in *Wolf den*, then in *Winter den*:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/step-9.webp" alt="One bottom row in each theme. In Wolf den, Emeralds is green. In Winter den, it's a pale mint" width="880">

**If you don't:** if it stays green in *Winter den*, it's probably using the fallback. Check that `--den-reward` is
spelled the same way in all three files.

Your themes can now change colours that CrystalGUI knows nothing about.

**When light or dark is all that matters, use `light-dark()` instead.** If your app had no theme of its own, it would
use the player's, which can be light. Then *Emeralds*' light green would be hard to read on *Crystal Light*'s light
grey. Write two colours in the brackets: the first for an element in a light theme, and the second for an element in
any other theme, including a high-contrast one. For that app, you could write:

```css
.item-name {
    color: light-dark(seagreen, #7be08a);
}
```

In *Crystal Light*, *Emeralds* would be sea green, which is darker. In *Crystal Dark* it would still be light green.
Here's that bottom row in *Crystal Light*, then in *Crystal Dark*:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/light-dark.webp" alt="One bottom row in each of CrystalGUI's themes, with light-dark(). In Crystal Light, Emeralds is sea green on a light background. In Crystal Dark, it's light green" width="880">

Like `var(...)`, it changes by itself when the theme does, and either colour can be a `var(...)`. Keep your own variable
in `quest.css`, though. Both of your themes are dark, so `light-dark()` would make *Emeralds* light green in *Winter
den* too.

---

## Give one panel its own theme

So far, the whole app has changed theme together. You can also give **one element** its own theme, and everything
inside it will use that theme too.

### 10. Put one quest in the snow

Suppose the wolves in *Feed the wolves* live in the snow. Its panel could use *Winter den*, while the rest of the board
stays brown. To give one panel a theme, the Java needs a name for it. In `QuestPage.java`, find where the constructor
puts both quests' panels inside `quests`:

```java
        quests.append(questPanel("Feed the wolves", "Bring 5 bones to the pack.", 10),
                questPanel("Find the lost wolf", "Follow its tracks into the forest.", 5));
```

Replace those two lines with these four:

```java
        UIElement feedPanel = questPanel("Feed the wolves", "Bring 5 bones to the pack.", 10);
        feedPanel.setTheme("wolfquest:winter-den");
        quests.append(feedPanel,
                questPanel("Find the lost wolf", "Follow its tracks into the forest.", 5));
```

`setTheme(...)` puts the panel, and everything inside it, in *Winter den*. **It won't completely work yet.** Only some
of the panel's colours will change, and you'll fix the rest in the next step. Save the file and restart the game. Open
**Wolf quest**, leave its switch off, and look closely at *Feed the wolves*.

**You should see:** the panel's background and its bottom row turn blue, its title turns light blue, and *Emeralds* is
pale mint. But **its details are still cream**. The rest of the board is still brown:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/step-10.webp" alt="The board with Feed the wolves in Winter den. Its background and bottom row are blue and its title light blue, but its details are still cream. The rest of the board is brown" width="636">

**If you don't:** if nothing changes, check the theme's name, and that the new line comes before the panel goes into
`quests`.

### 11. Use the panel's theme for its text

Why didn't the details change? Compare how the title and the details get their colours:

| What | How it gets its colour | Where `var(...)` is worked out | What it looks like |
|---|---|---|---|
| the title | `color: var(--accent);`, in the `.title` rule, which chooses the title | on the title, in *Winter den* | light blue |
| the details | no rule chooses them. They inherit their colour from the board, whose rule says `color: var(--fg);` | **on the board**, in *Wolf den* | cream |

You saw this in [Lesson 9: Use CSS variables to reuse colours and sizes](09-reuse-colours-and-sizes-with-variables.md#6-make-one-variable-from-another): **`var(...)` is worked out on the
element whose rule uses it.** The board works out `var(--fg)` in its own theme, *Wolf den*, and the details inherit the
finished cream. Changing the panel's theme is too late to change it.

The fix is to work it out again on the element whose theme you want to use. In `quest.css`, add this line to the
`.panel` rule:

```css
.panel {
    flex-grow: 1;
    padding: 16px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    gap: 10px;
    background: var(--surface-raised);
    color: var(--fg);
}
```

Now each panel works out `var(--fg)` in its own theme, and the details inherit that. Save the file.

**You should see:** the details in *Feed the wolves* turn very pale blue. Its button and its gold border don't change,
because their rules don't use the theme. *Find the lost wolf* and the rest of the board are still in *Wolf den*.
Here's that panel up close:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/step-11.webp" alt="Feed the wolves in Winter den, up close, with its details now very pale blue" width="579">

**If you don't:** check that you added the line to the `.panel` rule, with `var(--fg)` spelled the same as in `.board`.

Now delete the `feedPanel.setTheme("wolfquest:winter-den");` line, so both quests are in the same theme again. **Keep the
change in `quest.css`**, so your colours work in any panel you give its own theme. Save the file, and restart the game
to see the change.

You can now theme a whole app, or a single panel inside it.

---

## The general theme variables

You don't have to read the rest of these sections now. They're here for when you need to look something up.

*Crystal Dark* and *Crystal Light* set all 42 of these **general variables**, so your theme gets them all if it starts
from either one. **You can use any of them in your own rules, or change it in your theme.** Each table says what
CrystalGUI uses them for.

Here's a window with some of CrystalGUI's own elements in *Crystal Dark*. Each number marks a colour, and the list
beside the picture names the general variable it comes from. A page has no built-in background, so this one comes from
its own rule, `background: var(--surface-panel);`:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/general-map.webp" alt="A window in Crystal Dark with a text box, a button and a progress bar, with six numbered outlines naming the general variable behind each colour" width="880">

You can use a general variable in your own rules, or change it in your theme. Here's how to do both with a colour and a
size:

```css
/* in your stylesheet: use the theme's value */
.panel {
    background: var(--surface-raised);
    border-radius: var(--radius-control);
}
```

```css
/* in your theme file: change its value for every element in this theme */
theme {
    --surface-raised: #3d2e20;
    --radius-control: 4px;
}
```

**Backgrounds.** You can use each one in `background`, as in `background: var(--surface-base);`:

| Variable | What CrystalGUI uses it for |
|---|---|
| `--surface-base` | menus, a dialog's title bar, and text boxes that can't be used |
| `--surface-panel` | dialogs, and windows if their glass can't be drawn |
| `--surface-raised` | buttons, checkbox squares, switches, and the empty part of a slider's line |
| `--surface-recessed` | text boxes |
| `--surface-editor` | the main area in some of its editor apps |
| `--surface-overlay` | pop-up panels in its editor apps, and the taskbar if its glass can't be drawn |
| `--surface-borrowed` | editor tabs for files that come from a library |
| `--surface-glass` | its own stylesheets don't use this one. It's a see-through background, so you can use it over glass |

**Text and borders.** Use the first five in `color`, as in `color: var(--fg-secondary);`. Use the rest in borders and
lines, as in `border: 1px solid var(--border-base);`:

| Variable | What CrystalGUI uses it for |
|---|---|
| `--fg` | ordinary text in its own elements, such as buttons, menus and window titles |
| `--fg-secondary` | quieter text, such as a tooltip's description |
| `--fg-hint` | the hint in an empty text box, and the keyboard shortcuts in menus |
| `--fg-disabled` | text on buttons, menu items and other elements that can't be used |
| `--fg-on-accent` | light text and icons on a strong colour, such as a window's close button when players point at it |
| `--border-base` | the edges of menus, and the lines between groups of menu items |
| `--border-strong` | edges that should stand out, and the line between two panels while players point at it |
| `--border-field` | the borders of search boxes in its editor apps |
| `--divider` | the line between two panels that players can resize |

**The main colour, and what players are doing.** Use the main colours wherever something should stand out, as in
`background: var(--accent);`. Use the other background colours for states, as in
`.row:hover { background: var(--hover-bg); }`:

| Variable | What CrystalGUI uses it for |
|---|---|
| `--accent` | the theme's main colour, such as the filled part of a progress bar |
| `--accent-hover` | a different shade of it, for when players point at something in its editor apps |
| `--accent-soft` | a quieter version, such as the selected item in its editor apps' file lists |
| `--hover-bg` | a menu item that's highlighted, and a checkbox's square when players point at it |
| `--pressed-bg` | a button while players point at it or press it |
| `--selection-bg` | the selected row in its editor apps' lists |
| `--selection-inactive-bg` | the same row, when players are using something else |
| `--focus-ring` | the outline around what players reach with the keyboard. Use it like this: `outline: 2px solid var(--focus-ring);` |

**Messages.** Use the first six for text and lines, as in `color: var(--error);`. The four with `-icon` are brighter, so
they're better for small icons, as in `color: var(--error-icon);`:

| Variable | What CrystalGUI uses it for |
|---|---|
| `--error` | text in a text box that isn't allowed, and a window's close button when players point at it |
| `--warning` | warnings in its editor apps |
| `--info` | information in its editor apps |
| `--success` | a ticked checkbox's square, a switch that's on, and the filled part of a slider's line |
| `--modified` | words that match a search, in its editor apps. Its name means *changed*, so use it for anything that players have changed |
| `--link` | links in formatted text |
| `--error-icon`, `--warning-icon`, `--info-icon` | icons beside errors, warnings and information in its editor apps |
| `--success-icon` | code that's running, in its editor apps |

**Sizes.** Use the first two in `border-radius`, as in `border-radius: var(--radius-panel);`, and the last one in `gap`,
as in `gap: var(--panel-gap);`:

| Variable | What CrystalGUI uses it for | In both its themes |
|---|---|---|
| `--radius-control` | the corners of buttons, text boxes and tooltips | `8px` |
| `--radius-panel` | the corners of bigger panels, such as the launcher | `16px` |
| `--panel-gap` | the space between panels in its editor apps | `6px` |

**The taskbar.** `--attention`, `--attention-mark`, `--attention-clear` and `--attention-held` colour a taskbar button
whose app needs the player. The taskbar always uses the **player's** theme, so your app's theme can't change it. You can
still use these colours in your own rules, as in `background: var(--attention);`.

CrystalGUI also has hundreds of **specific** variables, such as `--tooltip-bg`. Step 2 shows how to find the one you
need. Most are in [base.css](../../../core/src/main/resources/assets/crystalgui/ui/themes/base.css),
and [crystal-dark.css](../../../core/src/main/resources/assets/crystalgui/ui/themes/crystal-dark.css) and
[crystal-light.css](../../../core/src/main/resources/assets/crystalgui/ui/themes/crystal-light.css) set the rest.

**Text you make doesn't use `--fg` by itself.** Until you give it a colour, it's white, even in a light theme. To use
the theme's colour for all of your page's text, set it on your page's main container. The text inside inherits it:

```css
.board {
    color: var(--fg);
}
```

---

## Choose a theme in Java

You can choose a theme for a whole app, one window or one element:

```java
// The app's theme when it opens
ApplicationKind.define("wolfquest:quest")
        .theme("wolfquest:wolf-den")               // then the rest, such as .title(...) and .sheet(...)

// While the app is running
app.setTheme("wolfquest:winter-den");              // the whole app
app.setTheme(app.kind().theme());              // back to the theme it opens with
app.setTheme(null);                            // the player's theme

// A second window that your app opens
AppWindow help = AppWindows.of(app).open(WindowSpec.titled("Help")
        .theme("wolfquest:winter-den")             // the theme it opens with
        .content(new UIText("Help")));
help.setTheme("wolfquest:wolf-den");               // while it's open
help.setTheme(null);                           // back to its app's theme

// An element, and everything inside it
panel.setTheme("wolfquest:winter-den");
panel.setTheme(null);                                  // back to the theme around it
```

| What | What uses its theme |
|---|---|
| an app | everything in it, its windows and their title bars, and the menus, dialogs and tooltips it opens |
| a window | that window, its title bar and everything in it. They use this instead of the app's theme |
| an element | the element, everything inside it, and whatever pops up from it, such as a menu |

- **`app.setTheme(...)` isn't saved.** The next time the app opens, it uses `.theme(...)` again. You can call it from
  any thread.
- **`panel.setTheme(...)` is saved and sent with the element**, because it's one of the element's attributes.
- **Only the player can choose the theme for every app.** Their theme is also always used for the taskbar, the launcher,
  notifications and the window that says an app has failed.
- **If no plugin lists a theme and nothing registers it, that choice doesn't count.** The element uses the next theme
  around it, such as its app's. If the theme's registered later, the element starts using it.
- **If a player chooses a high-contrast theme, it's used everywhere**, even if your app has its own theme. CrystalGUI
  doesn't come with one at the moment, but mods can add them.

You can also find out which theme an element is in. For example, you might want a different picture in a light theme:

```java
if (panel.theme().isLight()) {                         // its @kind is light
    picture.addClass("light");
}
String id = panel.theme().id();                        // such as "wolfquest:wolf-den"
boolean highContrast = panel.theme().isHighContrast(); // its @kind is high-contrast
String accent = panel.variable("--accent");            // any variable's value here, such as "gold"
```

These methods are only up to date once the page has been styled. If you use them in the element's constructor, or
straight after `setTheme(...)`, they can give you the wrong answers. **For colours, use `var(...)` or
[light-dark()](#9-add-a-variable-of-your-own) in your CSS instead,** because they update by themselves when the theme
changes. `light-dark()` decides the same way as `isLight()`.

---

## Which value an element uses

Here's the whole order from [Lesson 9: Use CSS variables to reuse colours and sizes](09-reuse-colours-and-sizes-with-variables.md#which-value-an-element-uses), with themes added. CrystalGUI starts with the element, then checks each
container around it. **It uses the first value it finds:**

1. **On the element**, whichever of these sets the variable first:
   1. a rule with `!important`
   2. your Java, with `setVariable(...)`
   3. any other rule
   4. **a theme that's set on this element,** if it has the variable
2. **On each element it's inside**, in the same order, from the closest up to the root element.
3. **On the root element**, it uses your app's `:root` rule, then your app's theme, then CrystalGUI's built-in values.
4. **In the fallback**, if there is one.

The player can also set their own values for a theme's variables. **They count as part of every theme**, so they work in
your app's theme too.

This is why setting one of CrystalGUI's variables on `:root` can be confusing. `:root { --accent: tomato; }` makes
`--accent` red **in your app**, whichever theme it uses. But your window's title bar isn't in your app, so it ignores
your rule. **To change a colour everywhere your theme is used, set it in the theme.**

---

## Everything a theme file can have

### The lines at the top

Every theme needs `@theme`, `@id` and `@kind`. The other lines are optional. **Put each one on a line of its own**, or
CrystalGUI reads the next `@` line as part of the first one's value:

| Line | What you can write | What it does |
|---|---|---|
| `@theme   Wolf den` | any name | says that this file is a theme, and names it. If two themes have the same name, lists of themes show their ids too |
| `@id      wolfquest:wolf-den` | your mod's id, a colon and a name. Use lowercase letters, numbers, `_`, `.` and `-`. After the colon, you can use `/` too | its unique name. A second theme with the same id replaces the first one |
| `@kind    dark` | `dark`, `light` or `high-contrast` | icons use it to choose their light or dark version, and `light-dark()` uses it to choose a colour. If the player chooses a `high-contrast` theme, it's used everywhere |
| `@extends crystalgui:crystal-dark` | the id of another theme. `crystalgui:crystal-dark` and `crystalgui:crystal-light` are CrystalGUI's own | starts from that theme's variables and rules |
| `@editor-scheme crystalgui:islands-dark` | the id of a colour scheme for code | if you give an app or an element this theme, its code editors use these colours |
| `@author  Luna` | any name | says who made it |

- **Start from *Crystal Dark* or *Crystal Light*.** Without `@extends`, your theme has no general variables except the
  ones you set. Specific variables that are made from the others have no value, so the built-in elements use their
  fallbacks, such as grey buttons.
- **Use `@kind light` and `@extends crystalgui:crystal-light` for a light theme.** Then its other colours start light
  too.
- **Your plugin can list your themes in any order**, even if one extends another.

### Rules in a theme

Variables are enough for most themes. If you need to change something that no variable controls, such as adding a border
to buttons, you can also write ordinary rules below the `theme` block:

```css
theme {
    --accent: gold;
}

button {
    border: 2px solid var(--accent);
}
```

**This adds a gold border to every button in this theme**, in any app or built-in element that uses it. Buttons in other
themes don't change. A theme's rules work as if they were in the first of your app's stylesheets. They beat the built-in
styles, and if they have the same number of points as one of your app's rules, your app's rule wins. A theme that
extends this one gets its rules too.

**A theme's variables only come from `theme` blocks outside
[@scope](08-style-one-element-and-its-contents-with-scoped-styles.md).** Inside an `@scope` block, a `theme` block is
an ordinary rule, so its variables aren't the theme's.

So there are three ways to change how built-in elements look. **Start with the first, and only go further if you need
to:**

| Use | When | Where to learn more |
|---|---|---|
| **a theme's variables** | you only want different colours, corners or gaps | this lesson |
| **a theme's rules** | you want to change something that no variable controls, everywhere the theme is used | the example above |
| **a whole stylesheet** | you want a completely different look, such as drawing buttons with Minecraft's pictures. *Ore* does this | [Ore](03-change-the-built-in-styles.md#ore) |

### Colours for code

A theme doesn't set the colours of words in code editors, such as Java's keywords. Those come from a separate **colour
scheme**. Its file is in `ui/schemes/`, starts with `@scheme` instead of `@theme`, and your plugin lists it with
`add.scheme(...)`, as it lists a theme with `add.theme(...)`.
[islands-dark.css](../../../core/src/main/resources/assets/crystalgui/ui/schemes/islands-dark.css) is the one that
*Crystal Dark* suggests, so you can use it as an example. The player chooses their own scheme, but `@editor-scheme` can
choose one for an app or an element with your theme.

---

## When a theme doesn't work

Find what you see, then check what might be causing it. Each message about a theme file starts with `ThemeRegistry` or
`ThemeSet`:

| What you see | What to check |
|---|---|
| **The log says `ThemeRegistry: no file at 'wolfquest:ui/themes/wolf-den.css'`** | the file's name and folder. `add.theme("wolfquest:wolf-den")` looks for `assets/wolfquest/ui/themes/wolf-den.css` |
| **The log says `missing '@kind' — expected dark, light, or high-contrast`** | the `@kind` line. The same kind of message tells you if `@theme` or `@id` is missing. Each one needs a line of its own |
| **The log says `unknown '@kind …' — expected dark, light, or high-contrast`** | the word after `@kind`. If the message includes another `@` line, move that to a line of its own |
| **The log says `'wolfquest:winter-den' extends unregistered 'wolfquest:wolf-den' — treating it as a root`** | whether your plugin lists both themes, and whether the id after `@extends` is spelled correctly |
| **The log says `'@extends' cycle at 'wolfquest:wolf-den' — stopping the chain there`** | every theme that's connected by `@extends`. Two of them start from each other, or one starts from itself |
| **Your app's theme doesn't change anything** | whether your plugin lists it, and whether `.theme(...)` uses its `@id`. The player may have chosen a high-contrast theme, which is used everywhere |
| **You saved a change, but the colours didn't change** | the log, for a message with `refusing` in it. Until you fix the mistake and save, the last version that worked is used. When players use your finished mod, changes don't appear by themselves |
| **You changed a general variable, but one element kept its old colour** | whether its specific variable is set in `crystal-dark.css` or `crystal-light.css`, as `--tooltip-bg` is. If so, set that in your theme too. For your own elements, check whether your stylesheet sets the colour directly |
| **You gave one element a theme, but only some of it changed** | any variables that are made from the theme's. If they're set on `:root`, set them on that element too, as in step 10 |
| **The title bar still has the old colour, but the app changed** | whether you set the variable on `:root`. Set it in the theme instead |
| **Your text is white in a light theme** | whether it has a colour. Use `color: var(--fg)` on its container, as in [the general variables](#the-general-theme-variables) |
| **Your own theme variable doesn't have the colour you chose** | whether the theme being used has that variable. If it doesn't, the fallback is used, as in step 8 |

---

## Try it yourself

1. Turn the Winter switch on, and its background turns green. Find the **general** variable behind that colour, in the
   same way as in step 3, then make it `yellowgreen` in *Wolf den*. **What else on the board will change, and will the
   switch be yellow-green in *Winter den* too?** Make your guess, then save and turn the switch on.
2. Make a third theme called *Spring den*. Start from *Wolf den*, but make its main colour `pink` and *Emeralds*
   `palegreen`. Make your app open with it. **Now turn the Winter switch on, then off. Which theme will the app be in?**
3. Suppose you add this rule at the end of `quest.css`. **What colour will *Wolf quests* be, and will the Winter switch
   change it? Will it change the title bar?** Make your guesses, then add the rule and try the switch:

```css
:root {
    --accent: tomato;
}
```

<details>
<summary>Answer</summary>

**1.** In `widgets.css`, the rule for `switch:checked` uses `--switch-checked-bg`. In `base.css`, that's made from
`--success`. Add this line to the `theme` block in `wolf-den.css`:

```css
    --success: yellowgreen;
```

**The checkbox's square changes too, while it's ticked.** Its built-in colour for being ticked is made from `--success`
as well, and the starter has no rule of its own for the square. The switch is yellow-green while it's on. When it's on, the app is in
*Winter den*, which starts from *Wolf den* and doesn't set `--success` itself. So both themes use yellow-green.

**2.** Create `spring-den.css` in `ui/themes/`:

```css
/*
 * @theme   Spring den
 * @id      wolfquest:spring-den
 * @kind    dark
 * @extends wolfquest:wolf-den
 */

theme {
    --accent: pink;
    --den-reward: palegreen;
}
```

In `WolfQuestPlugin.java`, add this line below the other two:

```java
        add.theme("wolfquest:spring-den");
```

Then use it in `WolfQuest.java`:

```java
            .theme("wolfquest:spring-den")
```

Save all three files and restart the game. *Wolf quests*, the titles and the count turn pink, and *Emeralds* is pale
green.
The backgrounds and the window stay brown, because *Spring den* gets those from *Wolf den*.

After you turn the switch on, then off, the app is in ***Wolf den***. That's the theme in the switch's Java. To go back
to the theme the app opens with, use `app.kind().theme()` in place of `"wolfquest:wolf-den"`.

**3.** *Wolf quests* is **bright red in every theme**, so the switch doesn't change it. On your app's root element, your
`:root` rule beats the theme. **The title bar doesn't change,** because it's outside your app. The switch still changes
the colours that don't use `--accent`, such as the backgrounds.

**You should see:** for part 1, the switch is yellow-green while it's on, and so is the checkbox's square while it's
ticked:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/try-it-1.webp" alt="The board with the switch on and the checkbox ticked. The switch and the checkbox's square are yellow-green" width="636">

For part 2, the board starts with pink highlights. After you use the switch, they're gold:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/try-it-2.webp" alt="The board in a theme like Spring den. Wolf quests, the titles and the count are pink, and Emeralds is pale green" width="636">

For part 3, *Wolf quests* is red whether the switch is on or off, and the title bar doesn't turn red. Here it is with
the switch on:

<img src="../../../images/css/core/10-make-and-use-themes-with-global-variables/try-it-3.webp" alt="The board with the switch on, in Winter den. Wolf quests, both titles and the count are still bright red, and the title bar isn't" width="636">

**If you don't:** for part 1, check that you added `--success` to `wolf-den.css`. For part 2, search the log for
`ThemeRegistry`, and check the theme's name in all three files. For part 3, check that `--accent` has two hyphens.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. They're the [starter quest
board](00-get-the-starter-quest-board.md) with this lesson's changes. `wolf-den.css` and `winter-den.css` are new, and
`quest.css`, `QuestPage.java`, `WolfQuest.java` and `WolfQuestPlugin.java` have changed. The services file is the same
as the starter's. The answers to *Try it yourself* aren't in them.

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/quest.css</code></summary>

```css
/* The quest board's styles */

.board {
    padding: 24px;
    gap: 12px;
    background: var(--surface-panel);
    color: var(--fg);
}

#heading {
    color: var(--accent);
    font-size: 32px;
    font-weight: bold;
}

#quests {
    flex-direction: row;
    gap: 12px;
}

.title {
    color: var(--accent);
    font-size: 22px;
    font-weight: bold;
}

.panel {
    flex-grow: 1;
    padding: 16px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    gap: 10px;
    background: var(--surface-raised);
    color: var(--fg);
}

.bottom {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 10px;
    border: 1px solid var(--border-base);
    border-radius: 10px;
    background: var(--surface-recessed);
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
    color: var(--den-reward, #7be08a);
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
    outline: 2px solid var(--fg);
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
    border: 1px solid var(--border-base);
    border-radius: 8px;
    background: var(--surface-recessed);
    color: var(--fg);
}

.status {
    gap: 8px;
    padding: 12px;
    border: 1px solid var(--border-base);
    border-radius: 10px;
    background: var(--surface-recessed);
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
    color: var(--accent);
    font-size: 14px;
    font-weight: bold;
}

.bar {
    height: 10px;
    border: 1px solid var(--border-base);
    border-radius: 5px;
    background: var(--surface-raised);
}

.progress {
    width: 0%;
    height: 100%;
    border-radius: 5px;
    background: var(--accent);
    transition: width 0.5s ease-out;
}

.note {
    color: #b8a88f;
    font-size: 14px;
}

.top {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
}
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/themes/wolf-den.css</code></summary>

```css
/*
 * @theme   Wolf den
 * @id      wolfquest:wolf-den
 * @kind    dark
 * @extends crystalgui:crystal-dark
 */

theme {
    --fg: #f4e9d8;
    --surface-raised: #2b2118;
    --surface-panel: #140f0a;
    --surface-recessed: #1b140e;
    --border-base: #5c4526;
    --accent: #ffd257;
    --window-glass-tint: #140f0ae6;
    --tooltip-bg: var(--surface-raised);
    --tooltip-border: var(--border-base);
    --den-reward: #7be08a;
}
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/themes/winter-den.css</code></summary>

```css
/*
 * @theme   Winter den
 * @id      wolfquest:winter-den
 * @kind    dark
 * @extends wolfquest:wolf-den
 */

theme {
    --fg: #e6f3fb;
    --surface-raised: #213446;
    --surface-panel: #0d151d;
    --surface-recessed: #16222e;
    --border-base: #3a5a75;
    --accent: lightskyblue;
    --window-glass-tint: #0d151de6;
    --den-reward: #bff5dc;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/QuestPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.application.AppContext;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.Switch;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.overlay.Tooltip;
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

    public QuestPage(AppContext app) {
        addClass("board");

        UIText heading = new UIText("Wolf quests");
        heading.setId("heading");

        Switch winter = new Switch();
        winter.onCheckedChanged.connect(on -> app.setTheme(on ? "wolfquest:winter-den" : "wolfquest:wolf-den"));
        Tooltip.attach(winter, "Winter colours");

        UIElement top = new UIElement();
        top.addClass("top");
        top.append(heading, winter);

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
        UIElement feedPanel = questPanel("Feed the wolves", "Bring 5 bones to the pack.", 10);
        quests.append(feedPanel,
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

        append(top, options, quests, status, note);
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
            .theme("wolfquest:wolf-den")
            .sheet("wolfquest:quest")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new QuestPage(app)))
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
        add.theme("wolfquest:wolf-den");
        add.theme("wolfquest:winter-den");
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

- make a theme, and use it for your app and its window
- follow a built-in colour back to its variable, then choose whether to change a general variable or a specific one
- make one theme from another, add your own variables, and let players switch
- give one element its own theme, with every colour from that theme

---

## Next

Your app and its window now take their colours from themes. Before the next idea, it's worth knowing what to do when a
rule doesn't work. [Lesson 11: Find what CSS did with a mistake, using the game's
log](11-find-what-css-did-with-a-mistake-in-the-log.md) breaks a rule on purpose, then finds out from the game's log
what CrystalGUI did with it. Like every core page, it starts fresh from the starter.
