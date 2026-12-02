---
title: Make and use themes, with global variables that work in every stylesheet
description: Make a theme that matches your quest board's window to the board, then a winter one that players can switch to.
sidebar_position: 10
kind: lesson
---

# Make and use themes, with global variables that work in every stylesheet

Your quest board is brown and gold, but the window around it isn't. Look at the title bar above the board. It's dark,
see-through glass, and its title is almost white, like every other window's. **No rule in `quests.css` can change it,
not even one for `:root`.** In the last lesson, you saw that your app has its own root element, its `document`, with
everything your app shows inside it. Your stylesheets only change the elements inside that `document`, and the title
bar isn't one of them. It belongs to CrystalGUI's desktop, which has a root element of its own.

So the title bar's colours come from somewhere that isn't in any app's stylesheet: a **theme**. **A theme is a set of
CSS variables, with values that are ready to use.** You choose one for your app, and CrystalGUI uses it for everything
that belongs to your app, wherever it is: your page, your window's title bar, and the tooltips, menus and dialogs your
app opens. CrystalGUI's own elements, such as buttons, use its variables too. Give your app a different theme, and all
of those can change together.

In this lesson, you'll make a theme called *Wolf den*, so your window matches your board. Then you'll make *Winter den*,
which turns everything icy blue, and add a switch so players can choose between them.

**Get ready to:**

- make a theme, and use it for your app's window
- use its colours on your board
- make a second theme from the first, and let players switch between them
- give one panel a theme of its own

---

## What a theme is

In [the built-in styles lesson](03-change-the-built-in-styles.md), you read CrystalGUI's own rule for buttons. Here's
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
`--button-bg` is made from `--surface-raised`, as you made one variable from another in the last lesson. So each theme
only has to set `--surface-raised`, and that decides the colour of ordinary buttons:

| Theme | It sets | Ordinary buttons are |
|---|---|---|
| *Crystal Dark* | `--surface-raised: #2B2B2B;` | dark grey |
| *Crystal Light* | `--surface-raised: #E4E4E8;` | light grey |

**The button's rule is the same in both themes.** Only the variable's value is different.

### A whole set of pots

In the last lesson, you filled your own pots of paint and put labels on them. **A theme is a whole set of pots that are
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

Your own variables, such as `--quest-space`, are set on your app's root element, so they only work in your app. A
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
`mymod:wolf-den`. It goes in `QuestBoardApp.java`, where you describe your app with its title and stylesheet. You'll
add it there in step 1. An element can also have a theme of its own, so that part of your page can look different, such
as one panel in the snow. That theme is used for everything inside the element too:

```java
// In QuestBoardApp: your whole app, its windows, and what they open
ApplicationKind.define("mymod:quest_board")
        .theme("mymod:wolf-den")

// In QuestBoard: one panel, and everything inside it
feedPanel.setTheme("mymod:winter-den");
```

As with inherited colours, **the closest one wins**. This isn't a tree of elements, but of the places where a theme is
chosen:

```text
the player's theme                                   Crystal Dark, unless they choose another one
├─ CrystalGUI's taskbar, and apps with no theme      use the player's theme
└─ your app, with .theme("mymod:wolf-den")           uses Wolf den, and so do its window and title bar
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

- **The finished quest board from [the last lesson](09-reuse-colours-and-sizes-with-variables.md),** open in the game.
  If yours is different, copy [its finished
  files](09-reuse-colours-and-sizes-with-variables.md#the-finished-files), then restart the game.
- **`src/main/resources/assets/mymod/ui/styles/quests.css`,** open in your editor. Each step tells you when to save your
  changes.
- **`QuestBoard.java` and `QuestBoardApp.java`,** in `src/main/java/com/example/mymod/`. If you need to restart the
  game, the step says so.

---

## Make your own theme

First, you'll make a theme for your window. Then you'll add a switch, and learn how to find the variable behind its
colour.

### 1. Make Wolf den

**This step has three small parts, because you won't see anything until they're all there.** First, let's make the
theme. Create `src/main/resources/assets/mymod/ui/themes/wolf-den.css`:

```css
/*
 * @theme   Wolf den
 * @id      mymod:wolf-den
 * @kind    dark
 * @extends crystalgui:crystal-dark
 */

theme {
    --fg: #f4e9d8;
    --window-glass-tint: #2b2118e6;
}
```

The comment at the top tells CrystalGUI about the theme. CSS usually skips comments, but **a theme needs this one**.
Keep each `@` line on a line of its own:

| Line | What it says |
|---|---|
| `@theme   Wolf den` | this file is a theme. *Wolf den* is the name players see if they choose a theme from a list |
| `@id      mymod:wolf-den` | its unique name, which you use in Java |
| `@kind    dark` | this is a dark theme, so its icons use their dark versions if they have them |
| `@extends crystalgui:crystal-dark` | start from *Crystal Dark*, with all of its variables. **You only have to set what you want to change** |

Then the `theme` block changes two of its variables. `--fg` is the colour of ordinary text in CrystalGUI's own elements,
such as a window's title. In these names, `fg` is short for *foreground*, which means text, and `bg` is short for
*background*. `--window-glass-tint` is the colour CrystalGUI adds to a
window's glass. The last two letters, `e6`, make that brown only slightly see-through. Your board covers the rest of the
window, so you'll only see it in the title bar.

Next, CrystalGUI needs to know about the file. Your mod already tells CrystalGUI about your app in
`QuestBoardPlugin.java`. Add a line for the theme in the same place:

```java
    @Override
    public void register(Registrar add) {
        add.application(QuestBoardApp.APP);
        add.theme("mymod:wolf-den");
    }
```

`add.theme("mymod:wolf-den")` reads `assets/mymod/ui/themes/wolf-den.css`, so this name is the file's. The theme's own
unique name comes from `@id`. **Keep the two names the same,** so you never have to remember which is which. CrystalGUI
reads the themes your plugin lists once, before it first draws anything, and only in a player's game. A dedicated server
never reads them, because only players see themes.

Finally, choose the theme for your app. In `QuestBoardApp.java`, add this line above `.sheet("mymod:quests")`:

```java
            .theme("mymod:wolf-den")
```

Save all three files, restart the game and open **Quest board**.

**You should see:** your window's title bar is brown, and *Quest board* is the same cream as the text on your board. The
board itself looks the same as before.

**If you don't:** search the game's log for `ThemeRegistry`:

- **`no file at 'mymod:ui/themes/wolf-den.css'`** means the theme's file has the wrong name, or it's in the wrong
  folder.
- **`refusing 'mymod:ui/themes/wolf-den.css'`** means there's a mistake in the comment at the top. The rest of the
  message says what it is.
- **If there's no message with `ThemeRegistry` in it,** check that the `add.theme(...)` line is inside `register(...)`
  in `QuestBoardPlugin.java`. Then check that `.theme(...)` uses the same name as `@id`.

Your stylesheet couldn't change the title bar, but now your theme has. That's your first theme!

### 2. Add a switch

Later in this lesson, players will use a switch to choose between two themes. Let's put it on the board now. CrystalGUI
colours it from the theme, so in the next step it'll show you where a built-in colour comes from. **This step is setup,
so it's mostly Java.**

A `Switch` has a handle that slides from side to side, so it's good for turning something on or off. In
`QuestBoard.java`, add this line below the `import` for `Slider`:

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
        append(top, quests, bar, options, pack, new Tip("Come back tomorrow."));
```

Last, add this rule at the end of `quests.css`. It puts the heading on the left and the switch on the right:

```css
.top {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
}
```

Save both files, restart the game and open **Quest board**. Click the switch.

**You should see:** a switch on the right, level with *Wolf quests*. Its background is dark grey, and its round handle
is cream. When you click it, the handle slides across and the background turns green. Nothing else changes yet, and
that's right: you'll make it change the theme in step 7.

**If you don't:**

- **The game doesn't start, or your code won't build:** check the new `import`.
- **The switch is under the heading:** check that the `.top` rule is in `quests.css`, and that `top.addClass("top")` is
  in your Java.

### 3. Find the variable behind a colour

The window matches now, but the switch's background is still *Crystal Dark*'s dark grey. Which variable sets its colour?
You can follow the colour back to its variable, starting from the built-in rule.

Start with [`widgets.css`](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/widgets.css), where you found
the rules for buttons. Search for `switch {`. For now, you only need this line from its rule:

```css
    background: var(--switch-bg, #6E6E6E);
```

Now search for `--switch-bg` in [`base.css`](../../../core/src/main/resources/assets/crystalgui/ui/themes/base.css).
**`base.css` has variables that every theme starts with.** There, you'll find that this one is made from
`--surface-raised`:

```css
    --switch-bg: var(--surface-raised);
```

You could change either variable, but they change different elements:

| If you set | What changes |
|---|---|
| `--switch-bg` | only the backgrounds of switches. It's a **specific** variable |
| `--surface-raised` | every colour that's made from it, such as checkbox squares, buttons, switches and the lines of sliders. It's a **general** variable |

We want every built-in control to match, so let's use the general one. In `wolf-den.css`, add this line below `--fg`:

```css
theme {
    --fg: #f4e9d8;
    --surface-raised: #3d2e20;
    --window-glass-tint: #2b2118e6;
}
```

**You don't have to restart the game this time.** When you run your mod from your project, saving a theme updates
everything that uses it, as with a stylesheet. Save the file, and make sure the switch is off.

**You should see:** the switch's background turns the same brown as the quest panels. The **Accept** buttons, the
checkbox's square and the slider don't change, because your own rules give them colours of their own.

**If you don't:** search the log for `refusing 'mymod:ui/themes/wolf-den.css'`. While there's a mistake at the top of
the file, CrystalGUI keeps using the last version that worked. If there's no message, check the spelling of
`--surface-raised`.

You can now follow a built-in colour back to its variable. **Change the general variable if you can, so everything still
matches. Use the specific one when only that kind of element should change.**

---

## Use its colours on your board

*Wolf den* has some of your board's colours, but `quests.css` still has its own copies. If they come from the theme
instead, you can change the board and its window together.

### 4. Use the theme's main colour

Your cream and gold are already in variables on `:root`. Let's make both of those from theme variables. The cream is the
same as *Wolf den*'s `--fg`. For the gold, we'll use `--accent`. That's a theme's main colour, and CrystalGUI uses it to
make small details stand out, such as the filled part of a progress bar. *Crystal Dark*'s accent is blue, so we'll make
*Wolf den*'s gold. Add this line below `--surface-raised`:

```css
theme {
    --fg: #f4e9d8;
    --surface-raised: #3d2e20;
    --accent: gold;
    --window-glass-tint: #2b2118e6;
}
```

Then, in `quests.css`, use both theme variables in the `:root` rule:

```css
:root {
    --quest-text: var(--fg);
    --quest-highlight: var(--accent);
    --quest-space: 12px;
}
```

Why keep `--quest-text` and `--quest-highlight`? **They're still the names for those two jobs on your board.** Your
other rules don't need to know where the colours come from, so you don't have to change any of them. Save both files.

**You should see:** the board looks exactly the same. That's right, because its colours have the same values as before.

**If you don't:** if *Wolf quests* turns blue, check that `--accent` is in `wolf-den.css`, and that you've saved that
file. Without that line, your theme uses *Crystal Dark*'s blue.

Now let's change the theme. In `wolf-den.css`, change `gold` to `tomato`, and save. ***Wolf quests*, *Feed the wolves*
and the board's other highlights turn red.** *Find the lost wolf* stays sky blue, because its panel's own value is
closer. The buttons have golds of their own, so they don't change either. Change `tomato` back to `gold`, and save
again.

### 5. Use the theme for the rest

Your board's backgrounds and borders can come from the theme too. Five more general variables fit them. Add these lines
to `wolf-den.css`, with the rest of its colours:

```css
theme {
    --fg: #f4e9d8;
    --surface-raised: #3d2e20;
    --surface-panel: #2b2118;
    --surface-recessed: #1b140e;
    --hover-bg: #4a3827;
    --border-base: #5c4526;
    --accent: gold;
    --accent-hover: #fff0a8;
    --window-glass-tint: #2b2118e6;
}
```

Each name says what the colour is for. *Panel* surfaces are large backgrounds, and *recessed* surfaces look pushed in,
like a text box. `--hover-bg` is for a background that players point at, and `--border-base` is for ordinary borders.
`--accent-hover` is another shade of the main colour, for when players point at something.

Now change these fourteen lines in `quests.css`:

| In this rule | Change this | To this |
|---|---|---|
| `.board` | `background: #2b2118;` | `background: var(--surface-panel);` |
| the **first** `.panel` rule | `background: #3d2e20;` | `background: var(--surface-raised);` |
| `.panel:hover` | `background: #4a3827;` | `background: var(--hover-bg);` |
| the **second** `.panel` rule | `border: 2px solid #5c4526;` | `border: 2px solid var(--border-base);` |
| `.bar` | `background: #1b140e;` | `background: var(--surface-recessed);` |
| `.panel:hover .title` | `color: #fff0a8;` | `color: var(--accent-hover);` |
| `textfield` | `border: 1px solid #5c4526;` | `border: 1px solid var(--border-base);` |
| `textfield` | `background: #1b140e;` | `background: var(--surface-recessed);` |
| `checkbox:hover` | `color: #fff0a8;` | `color: var(--accent-hover);` |
| `.options:focus-within` | `background: #3d2e20;` | `background: var(--surface-raised);` |
| `checkbox::part(mark)` | `border: 2px solid #5c4526;` | `border: 2px solid var(--border-base);` |
| `checkbox::part(mark)` | `background: #1b140e;` | `background: var(--surface-recessed);` |
| `checkbox:hover::part(mark)` | `border-color: #fff0a8;` | `border-color: var(--accent-hover);` |
| `slider::part(spacer)` | `background: #1b140e;` | `background: var(--surface-recessed);` |

Save `wolf-den.css` first, then `quests.css`.

**You should see:** the board still looks the same. Now its brown backgrounds and borders come from the theme, as its
gold highlights already did.

**If you don't:** if part of the board turns grey or blue, its variable isn't in `wolf-den.css`, or its name is spelled
differently there. That element is using *Crystal Dark*'s value.

Let's check that it works. In `wolf-den.css`, change `--surface-panel` to `midnightblue`, and save. The board's
background turns dark blue. Built-in dialogs use the same variable, so if your board opened one, that would be dark blue
too. **Change it back to `#2b2118`, and save again.**

Your board now gets almost all of its colours from its theme. If you give it another theme, most of the board will
change too.

---

## Make a winter theme

Now let's use that. You'll make a theme for winter, then let players switch to it.

### 6. Start from Wolf den

*Winter den* can start from *Wolf den*, so you only have to set the colours that are different. Create `winter-den.css`
in the same folder as `wolf-den.css`:

```css
/*
 * @theme   Winter den
 * @id      mymod:winter-den
 * @kind    dark
 * @extends mymod:wolf-den
 */

theme {
    --fg: #e6f3fb;
    --surface-raised: #213446;
    --surface-panel: #16222e;
    --surface-recessed: #0d151d;
    --hover-bg: #2b4359;
    --border-base: #3a5a75;
    --accent: lightskyblue;
    --accent-hover: white;
    --window-glass-tint: #16222ee6;
}
```

`@extends mymod:wolf-den` means *"Start from Wolf den."* *Wolf den* starts from *Crystal Dark*, so *Winter den* gets
every variable from both. If both of them set the same one, *Wolf den*'s value is used, unless *Winter den* sets it
too.

As before, CrystalGUI needs to know about the new file. In `QuestBoardPlugin.java`, add this line below the one for
*Wolf den*:

```java
        add.theme("mymod:winter-den");
```

Players will be able to choose it in the next step. For now, let's see how it looks. In `QuestBoardApp.java`, change the
theme's name:

```java
            .theme("mymod:winter-den")
```

**Which colours on your board won't turn blue?** Think about the colours that are still in `quests.css`. Make your
guess, then save all three files and restart the game. Open **Quest board**, but don't accept a quest yet.

**You should see:** the board and its title bar are dark blue. The board's highlights are light blue, and its ordinary
text is very pale blue. **The Accept buttons and the slider's handle are still gold, and *10* is still on dark
green.** Those colours are in your `button`, `slider::part(thumb)` and `text.new` rules, which don't use the theme.

**If you don't:** search the log for `ThemeRegistry`, as in step 1. If the board is still brown, check that the new name
is the same in `@id`, `add.theme(...)` and `.theme(...)`.

You didn't change `quests.css` at all. **The same stylesheet works with both themes.**

### 7. Let players switch

Let's put *Wolf den* back as the theme that the app starts with, then make the switch turn *Winter den* on and off.

The board needs to tell its app to change theme, so first we'll give it the app. In `QuestBoardApp.java`, change the
`.theme(...)` and `.routes(...)` lines to match these. The `.sheet(...)` line between them stays the same:

```java
            .theme("mymod:wolf-den")
            .sheet("mymod:quests")        // assets/mymod/ui/styles/quests.css
            .routes(r -> r.page("main", app -> new QuestBoard(app)))
```

`.page("main", ...)` already gives your code `app`, which is the app that's opening. Its type is `AppContext`. Until
now, the board didn't need it. `new QuestBoard(app)` passes it to the board.

Now open `QuestBoard.java`. Add these two imports with the others:

```java
import com.crystalgui.application.AppContext;
import com.crystalgui.widget.overlay.Tooltip;
```

Then let the constructor take the app:

```java
    public QuestBoard(AppContext app) {
```

Below `Switch winter = new Switch();`, add these two lines:

```java
        winter.onCheckedChanged.connect(on -> app.setTheme(on ? "mymod:winter-den" : "mymod:wolf-den"));
        Tooltip.attach(winter, "Winter colours");
```

- **`onCheckedChanged` runs whenever a player turns the switch on or off.** `on` is true when it's on.
- **`app.setTheme(...)` changes the theme for the whole app, while it's running.** `on ? "mymod:winter-den" :
  "mymod:wolf-den"` means *"Winter den if it's on, or Wolf den if it's off."*
- **`Tooltip.attach(...)` shows *Winter colours* when players point at the switch.** A switch has no words of its own,
  so it needs something that says what it's for.

Save both files, then restart the game. Open **Quest board**, and turn the switch on and off.

**You should see:** when the switch is on, **the board, its window and its title bar all turn blue**. When it's off,
they're brown again. The switch is green while it's on. When you point at it, its tooltip says *Winter colours*.

**If you don't:**

- **The game doesn't start, or your code won't build:** check both imports, and the new `app` in both Java files.
- **Nothing changes when you use the switch:** check that both theme names match their `@id`s.

Players can now change their quest board's colours while they're using it!

### 8. Match the tooltip

Point at the switch again. The tooltip's text has your theme's colour, but **its background is still *Crystal Dark*'s
dark grey**. Why didn't it change? You can find out in the same way as in step 3. Tooltips use a variable called
`--tooltip-bg`, but `base.css` doesn't set it. This time, search for it in
[`crystal-dark.css`](../../../core/src/main/resources/assets/crystalgui/ui/themes/crystal-dark.css):

```css
    --tooltip-bg: #2B2D30;
    --tooltip-border: #323438;
```

*Crystal Dark* gives tooltips their own colours, instead of making them from general ones. So you need to set these
specific variables in your theme. **A theme can make one of its variables from another**, so let's use the colours that
*Wolf den* already has. In `wolf-den.css`, add these lines to the end of the `theme` block:

```css
    --tooltip-bg: var(--surface-panel);
    --tooltip-border: var(--border-base);
```

*Winter den* doesn't have these two lines, but it starts from *Wolf den*, so it gets both of them. **When *Winter den*
is on, will its tooltip be brown or blue?** Make your guess, then save the file. Point at the switch, turn it on, and
point at it again.

**You should see:** the tooltip has a brown background while *Winter den* is off, and a **blue** one while it's on.

**If you don't:** if it's still grey, check the spelling of both names. They have to be in `wolf-den.css`, not
`winter-den.css`.

*Winter den* has its own `--surface-panel`, which is blue. **CrystalGUI puts all of a theme's variables together first,
then works out the ones that use `var(...)`.** So in *Winter den*, `--tooltip-bg` uses *Winter den*'s blue. You only had
to write each line once.

### 9. Add a variable of your own

Turn the switch on, and look at *Find the lost wolf*. Its border, title and reward are sky blue, and they're now almost
the same colour as the rest of the board's light blue. **It's hard to see which quest is new.** It should be a different
colour in each theme, but none of CrystalGUI's variables are for new quests. CSS has `light-dark()`, which chooses
between two colours by itself, but only by whether a theme is light or dark, and both of yours are `@kind dark`. **So
add a variable of your own.** In `wolf-den.css`, add this line to the end of the `theme` block:

```css
    --den-new-quest: skyblue;
```

In `winter-den.css`, give it a different value:

```css
    --den-new-quest: orange;
```

Its name starts with `den`, so you can tell that it comes from your themes. Now use it in the `.panel.new` rule in
`quests.css`:

```css
.panel.new {
    --quest-highlight: var(--den-new-quest, skyblue);
    border: 2px solid var(--quest-highlight);
    border-left-width: 8px;
}
```

**Your own theme variable needs a fallback.** Some players need a **high-contrast theme**, which makes text and
controls easier to see. If a player chooses one, every app uses it, even yours. That theme doesn't have
`--den-new-quest`, so this rule uses `skyblue`. Save both themes, then `quests.css`.

**You should see:** *Find the lost wolf* is orange while *Winter den* is on, and sky blue while it's off.

**If you don't:** if it stays sky blue in *Winter den*, it's probably using the fallback. Check that `--den-new-quest`
is spelled the same way in all three files.

Your themes can now change colours that CrystalGUI knows nothing about.

**When light or dark is all that matters, use `light-dark()` instead.** If your app had no theme of its own, it would
use the player's, which can be light. Then *Find the lost wolf*'s sky blue border would be hard to see on *Crystal
Light*'s light grey panels. Write two colours in the brackets: the first for an element in a light theme, and the second
for an element in any other theme, including a high-contrast one. For that app, you could write:

```css
.panel.new {
    --quest-highlight: light-dark(steelblue, skyblue);
}
```

In *Crystal Light*, the new quest's border, title and reward would be steel blue, which is darker. In *Crystal Dark*
they'd still be sky blue. Like `var(...)`, it changes by itself when the theme does, and either colour can be a
`var(...)`. Keep your own variable in `quests.css`, though. Both of your themes are dark, so `light-dark()` would make
*Find the lost wolf* sky blue in *Winter den* too.

---

## Give one panel its own theme

So far, the whole app has changed theme together. You can also give **one element** its own theme, and everything
inside it will use that theme too.

### 10. Put one quest in the snow

Suppose the wolves in *Feed the wolves* live in the snow. Its panel could use *Winter den*, while the rest of the board
stays brown. In `QuestBoard.java`, add a line below the one that makes `feedPanel`:

```java
        UIElement feedPanel = questPanel("Feed the wolves", feedAmount);
        feedPanel.setTheme("mymod:winter-den");
```

`setTheme(...)` puts the panel, and everything inside it, in *Winter den*. **It won't completely work yet.** Only some
of the panel's colours will change, and you'll fix the rest in the next step. Save the file and restart the game. Open
**Quest board**, leave its switch off, and look closely at *Feed the wolves*. Keep the mouse away from it.

**You should see:** the panel's **background and border turn blue**. But its title is still gold, and *10* and
*emeralds* are still cream. The rest of the board is still brown.

**If you don't:** if nothing changes, check the theme's name, and that the new line is below the one that makes
`feedPanel`.

### 11. Use the panel's theme for its text

Why did only its background and border change? Compare how they get their colours:

| What | How it gets its colour | Where `var(...)` is worked out | What it looks like |
|---|---|---|---|
| its background | `background: var(--surface-raised);` | on the panel, in *Winter den* | blue |
| its title | `--quest-highlight: var(--accent);` is set on `:root`, and the panel inherits it | **on the root element**, in *Wolf den* | gold |

You saw this in [the last lesson](09-reuse-colours-and-sizes-with-variables.md#6-make-one-variable-from-another): **a
variable is worked out on the element that sets it.** `:root` sets `--quest-text` and `--quest-highlight` on the root
element, where the theme is *Wolf den*. The panel inherits the finished cream and gold, so changing its theme is too
late to change them.

The fix is the same too: set them on the element whose value you want to use. In `quests.css`, add `.panel` to the
selector of the `:root` rule:

```css
:root,
.panel {
    --quest-text: var(--fg);
    --quest-highlight: var(--accent);
    --quest-space: 12px;
}
```

The comma means *and*, so this rule sets all three variables on the root element, **and** on every panel. Now each panel
works them out in its own theme. New and accepted quests keep their own colours, because `.panel.new` and
`.panel.accepted` have more points than `.panel`. Save the file.

**You should see:** the title in *Feed the wolves* turns light blue, and *10* and *emeralds* turn very pale blue. Its
button is still gold, and *10* is still on dark green, because their rules don't use the theme. The rest of the board is
still in *Wolf den*.

**If you don't:** check the comma after `:root`, and the dot in `.panel`.

Now delete the `feedPanel.setTheme("mymod:winter-den");` line, so both quests are in the same theme again. **Keep the
change in `quests.css`**, so your colours work in any panel you give its own theme. Save the file, and restart the game
to see the change.

You can now theme a whole app, or a single panel inside it.

---

## The general theme variables

You don't have to read the rest of these sections now. They're here for when you need to look something up.

*Crystal Dark* and *Crystal Light* set all 42 of these **general variables**, so your theme gets them all if it starts
from either one. **You can use any of them in your own rules, or change it in your theme.** Each table says what
CrystalGUI uses them for. Here's how to do both with a colour and a size:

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
need. Most are in [`base.css`](../../../core/src/main/resources/assets/crystalgui/ui/themes/base.css),
and [`crystal-dark.css`](../../../core/src/main/resources/assets/crystalgui/ui/themes/crystal-dark.css) and
[`crystal-light.css`](../../../core/src/main/resources/assets/crystalgui/ui/themes/crystal-light.css) set the rest.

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
ApplicationKind.define("mymod:quest_board")
        .theme("mymod:wolf-den")               // then the rest, such as .title(...) and .sheet(...)

// While the app is running
app.setTheme("mymod:winter-den");              // the whole app
app.setTheme(app.kind().theme());              // back to the theme it opens with
app.setTheme(null);                            // the player's theme

// A second window that your app opens
AppWindow help = AppWindows.of(app).open(WindowSpec.titled("Help")
        .theme("mymod:winter-den")             // the theme it opens with
        .content(new UIText("Help")));
help.setTheme("mymod:wolf-den");               // while it's open
help.setTheme(null);                           // back to its app's theme

// An element, and everything inside it
panel.setTheme("mymod:winter-den");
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
String id = panel.theme().id();                        // such as "mymod:wolf-den"
boolean highContrast = panel.theme().isHighContrast(); // its @kind is high-contrast
String accent = panel.variable("--accent");            // any variable's value here, such as "gold"
```

These methods are only up to date once the page has been styled. If you use them in the element's constructor, or
straight after `setTheme(...)`, they can give you the wrong answers. **For colours, use `var(...)` or
[`light-dark()`](#9-add-a-variable-of-your-own) in your CSS instead,** because they update by themselves when the theme
changes. `light-dark()` decides the same way as `isLight()`.

---

## Which value an element uses

Here's the whole order from the last lesson, with themes added. CrystalGUI starts with the element, then checks each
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
| `@id      mymod:wolf-den` | your mod's id, a colon and a name. Use lowercase letters, numbers, `_`, `.` and `-`. After the colon, you can use `/` too | its unique name. A second theme with the same id replaces the first one |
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
[`@scope`](08-style-one-element-and-its-contents-with-scoped-styles.md).** Inside an `@scope` block, a `theme` block is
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
[`islands-dark.css`](../../../core/src/main/resources/assets/crystalgui/ui/schemes/islands-dark.css) is the one that
*Crystal Dark* suggests, so you can use it as an example. The player chooses their own scheme, but `@editor-scheme` can
choose one for an app or an element with your theme.

---

## When a theme doesn't work

Find what you see, then check what might be causing it. Each message about a theme file starts with `ThemeRegistry` or
`ThemeSet`:

| What you see | What to check |
|---|---|
| **The log says `ThemeRegistry: no file at 'mymod:ui/themes/wolf-den.css'`** | the file's name and folder. `add.theme("mymod:wolf-den")` looks for `assets/mymod/ui/themes/wolf-den.css` |
| **The log says `missing '@kind' — expected dark, light, or high-contrast`** | the `@kind` line. The same kind of message tells you if `@theme` or `@id` is missing. Each one needs a line of its own |
| **The log says `unknown '@kind …' — expected dark, light, or high-contrast`** | the word after `@kind`. If the message includes another `@` line, move that to a line of its own |
| **The log says `'mymod:winter-den' extends unregistered 'mymod:wolf-den' — treating it as a root`** | whether your plugin lists both themes, and whether the id after `@extends` is spelled correctly |
| **The log says `'@extends' cycle at 'mymod:wolf-den' — stopping the chain there`** | every theme that's connected by `@extends`. Two of them start from each other, or one starts from itself |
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
2. Make a third theme called *Spring den*. Start from *Wolf den*, but make its main colour `pink` and new quests
   `palegreen`. Make your app open with it. **Now turn the Winter switch on, then off. Which theme will the app be in?**
3. Suppose you add this rule at the end of `quests.css`. **What colour will *Wolf quests* be, and will the Winter switch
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

**Nothing else on the board changes.** A ticked checkbox's square and the slider's line are made from `--success` too,
but your own rules give them colours of their own. The switch is yellow-green while it's on. When it's on, the app is in
*Winter den*, which starts from *Wolf den* and doesn't set `--success` itself. So both themes use yellow-green.

**2.** Create `spring-den.css` in `ui/themes/`:

```css
/*
 * @theme   Spring den
 * @id      mymod:spring-den
 * @kind    dark
 * @extends mymod:wolf-den
 */

theme {
    --accent: pink;
    --den-new-quest: palegreen;
}
```

In `QuestBoardPlugin.java`, add this line below the other two:

```java
        add.theme("mymod:spring-den");
```

Then use it in `QuestBoardApp.java`:

```java
            .theme("mymod:spring-den")
```

Save all three files and restart the game. Most of the board's gold turns pink, and *Find the lost wolf* is pale green.
The backgrounds and the window stay brown, because *Spring den* gets those from *Wolf den*.

After you turn the switch on, then off, the app is in ***Wolf den***. That's the theme in the switch's Java. To go back
to the theme the app opens with, use `app.kind().theme()` in place of `"mymod:wolf-den"`.

**3.** *Wolf quests* is **bright red in every theme**, so the switch doesn't change it. On your app's root element, your
`:root` rule beats the theme. **The title bar doesn't change,** because it's outside your app. The switch still changes
the colours that don't use `--accent`, such as the backgrounds.

**You should see:** for part 1, the switch is yellow-green while it's on, and nothing else changes. For part 2, the
board starts with pink highlights. After you use the switch, they're gold. For part 3, *Wolf quests* is red whether
the switch is on or off, and the title bar doesn't turn red.

**If you don't:** for part 1, check that you added `--success` to `wolf-den.css`. For part 2, search the log for
`ThemeRegistry`, and check the theme's name in all three files. For part 3, check that `--accent` has two hyphens.

Before you start the next lesson, put everything back:

1. Delete the `--success` line from `wolf-den.css`.
2. Delete `spring-den.css` and its line in `QuestBoardPlugin.java`, and change `.theme(...)` back to
   `"mymod:wolf-den"`. If you used `app.kind().theme()` for the switch, change it back to `"mymod:wolf-den"`.
3. Delete the last `:root` rule, with `tomato`, from `quests.css`. Keep the first one.

Then restart the game. Your board will match the finished files below.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. This lesson added `wolf-den.css` and
`winter-den.css`. It changed `quests.css`, `QuestBoard.java`, `QuestBoardApp.java` and `QuestBoardPlugin.java`. The
other files are the same as in the last lesson.

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/quests.css</code></summary>

```css
:root,
.panel {
    --quest-text: var(--fg);
    --quest-highlight: var(--accent);
    --quest-space: 12px;
}

.board {
    padding: 24px;
    gap: var(--quest-space);
    background: var(--surface-panel);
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
    background: var(--surface-raised);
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
    --quest-highlight: var(--den-new-quest, skyblue);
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
    background: var(--hover-bg);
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
    border: 2px solid var(--border-base);
}

.bar {
    height: 10px;
    border: 1px solid currentcolor;
    background: var(--surface-recessed);
}

.progress {
    width: var(--quest-done, 0%);
    height: 100%;
    background: var(--quest-highlight);
    transition: width 0.5s ease-out;
}

.panel:hover .title {
    color: var(--accent-hover);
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
    border: 1px solid var(--border-base);
    background: var(--surface-recessed);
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
    color: var(--accent-hover);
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
    background: var(--surface-raised);
}

checkbox::part(mark) {
    border: 2px solid var(--border-base);
    background: var(--surface-recessed);
}

checkbox:hover::part(mark) {
    border-color: var(--accent-hover);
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
    background: var(--surface-recessed);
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

.top {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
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
<summary><code>src/main/resources/assets/mymod/ui/themes/wolf-den.css</code></summary>

```css
/*
 * @theme   Wolf den
 * @id      mymod:wolf-den
 * @kind    dark
 * @extends crystalgui:crystal-dark
 */

theme {
    --fg: #f4e9d8;
    --surface-raised: #3d2e20;
    --surface-panel: #2b2118;
    --surface-recessed: #1b140e;
    --hover-bg: #4a3827;
    --border-base: #5c4526;
    --accent: gold;
    --accent-hover: #fff0a8;
    --window-glass-tint: #2b2118e6;
    --tooltip-bg: var(--surface-panel);
    --tooltip-border: var(--border-base);
    --den-new-quest: skyblue;
}
```

</details>

<details>
<summary><code>src/main/resources/assets/mymod/ui/themes/winter-den.css</code></summary>

```css
/*
 * @theme   Winter den
 * @id      mymod:winter-den
 * @kind    dark
 * @extends mymod:wolf-den
 */

theme {
    --fg: #e6f3fb;
    --surface-raised: #213446;
    --surface-panel: #16222e;
    --surface-recessed: #0d151d;
    --hover-bg: #2b4359;
    --border-base: #3a5a75;
    --accent: lightskyblue;
    --accent-hover: white;
    --window-glass-tint: #16222ee6;
    --den-new-quest: orange;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/QuestBoard.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.application.AppContext;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.control.Switch;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.text.UIText;

public final class QuestBoard extends UIElement {

    private final UIElement progress = new UIElement();
    private int accepted = 0;

    public QuestBoard(AppContext app) {
        addClass("board");

        UIText heading = new UIText("Wolf quests");
        heading.setId("heading");

        Switch winter = new Switch();
        winter.onCheckedChanged.connect(on -> app.setTheme(on ? "mymod:winter-den" : "mymod:wolf-den"));
        Tooltip.attach(winter, "Winter colours");

        UIElement top = new UIElement();
        top.addClass("top");
        top.append(heading, winter);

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

        append(top, quests, bar, options, pack, new Tip("Come back tomorrow."));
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
            .theme("mymod:wolf-den")
            .sheet("mymod:quests")        // assets/mymod/ui/styles/quests.css
            .routes(r -> r.page("main", app -> new QuestBoard(app)))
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
        add.theme("mymod:wolf-den");
        add.theme("mymod:winter-den");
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

- make a theme, and use it for your app and its window
- follow a built-in colour back to its variable, then choose whether to change a general variable or a specific one
- make one theme from another, add your own variables, and let players switch
- give one element its own theme, with every colour from that theme

---

## Next

Your app, its window and one of its panels now take their colours from themes. Java can also change the styles of one
element, with no stylesheet at all. [Use Java to set and read an element's
styles](../styling/set-and-read-styles-in-java.md) shows you how, and when to use CSS instead.
