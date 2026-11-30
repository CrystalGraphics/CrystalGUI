---
title: Introduction to CSS
description: Find out what CSS is, then use it to turn plain text and a button into a quest panel, one change at a time.
sidebar_position: 1
kind: lesson
---

# Introduction to CSS

## What is CSS?

**CSS stands for Cascading Style Sheets.** That name won't mean much yet, so let's leave it for a moment and picture a
house instead.

**Java builds the rooms, puts in the doors and brings in the furniture.** It also decides what happens when someone
opens a door. **CSS paints the walls, chooses how big the furniture is, and decides where each piece goes.** Change the
CSS, and the same house can look completely different.

A window in your mod works the same way, but instead of doors and furniture, it has **elements**. A piece of text is an
element, and so is a button. A **panel** is an element too. It's a rectangle that holds other elements.

**Java makes the elements**, and decides what happens when a player presses a button. **CSS chooses each element's
colours, size and position.** Here's a panel that offers players a quest, before and after CSS decorates it:

```text
Before your CSS                  After your CSS

Feed the wolves                  ╭─────────────────────────────╮  gold border
Bring 5 bones to the pack.       │                             │  dark brown background
10 emeralds                      │  Feed the wolves            │  big, gold title
[          Accept          ]     │  Bring 5 bones to the pack. │  cream text
                                 │                             │
                                 │  10 emeralds     [ Accept ] │  green button
                                 ╰─────────────────────────────╯
```

**It's the same house.** Java made exactly the same elements both times, including three pieces of text, a button and
the panel that holds them. The panel is there on the left too, but nobody has painted it yet, so you can't see it. CSS
didn't add any elements. It only changed their colours, borders, sizes and positions.

### Your list for the decorator

How does CSS know what you want? Imagine you've hired a decorator for the house, and you leave them a list:

> - Paint the kitchen walls yellow.
> - Make the beds bigger.
> - Put the chairs in a row.

The decorator reads the first line, finds the kitchen walls and paints them yellow. Next, they find the beds and make
them bigger. Then they move the chairs. They never need to know how the house was built. And if you want blue walls
tomorrow, you only change the list. Nobody has to rebuild the kitchen.

**That list is a *style sheet*.** Yours will be a text file that says how to decorate your text, buttons and panels.
CrystalGUI will be the decorator who reads it. From here on, we'll write it as one word: **stylesheet**.

Every line on the decorator's list says **what** to change, then **how** to change it. An instruction in a stylesheet
does the same, in the same order. Here's a real one:

```css
text {
    color: gold;
}
```

| | What to change | How to change it |
|---|---|---|
| On the decorator's list | the kitchen walls | paint them yellow |
| In CSS | `text` | `color: gold` |

**What** comes first, and **how** goes inside the curly brackets, `{` and `}`. So you can read it like a sentence:
***"Find all the text, and make it gold."***

Now it's your turn to be the decorator. Take that instruction to the undecorated panel, and check these five elements:

| Element | Is it text? | So you |
|---|---|---|
| *Feed the wolves* | yes | make it gold |
| *Bring 5 bones to the pack.* | yes | make it gold |
| *10 emeralds* | yes | make it gold |
| the **Accept** button | no, it's a button | leave it alone |
| the panel itself | no, it's a panel | leave it alone |

That's how CSS works. **You describe the elements you want to change, and every element that matches is changed.** Here,
one instruction changed three elements. If you use Java to add another piece of text tomorrow, it'll be gold too, and
you won't have to change the stylesheet.

### When the list disagrees with itself

That only leaves *cascading*. Suppose these two lines are both on your list:

> - Paint the front door red.
> - Paint every door white.

The front door is a door too, so both lines are about it. The decorator is standing there with a pot of red paint and a
pot of white paint. **Which one should they use?**

They need a way to choose, and so does CSS, because its instructions can disagree in the same way. ***Cascading* is how
CSS chooses.** Remember which colour you'd pick for the door. In step 14, two of your own instructions will disagree,
and you'll see which one wins.

So here's the whole name. A **style sheet** is your list of instructions for how each element should look. **Cascading**
is how CSS chooses when two of those instructions disagree about the same element.

## What we'll make

You've already seen it: we're going to turn the plain quest panel on the left into the decorated one on the right. It's
small enough to understand every part, and you could use it in a real mod. There's also one change the drawing can't
show: the button gets lighter when you point at it.

You'll copy the Java once, at the start. After that you'll only write CSS, and **you'll see each change while the game
is running**. The other CSS guides build on what you learn here.

**Get ready to:**

- read and write CSS, and choose exactly what it changes
- pick your own colours and sizes
- add space around elements, and line them up
- find out who wins when two instructions disagree, and make a button react to the mouse

There are six sections. Each one ends with a working quest panel, so any of them is a good place to take a break:

1. [Put the quest panel on the screen](#put-the-quest-panel-on-the-screen)
2. [Write your first rules](#write-your-first-rules)
3. [Choose colours and sizes](#choose-colours-and-sizes)
4. [Make room around elements](#make-room-around-elements)
5. [Arrange elements in rows and columns](#arrange-elements-in-rows-and-columns)
6. [Make your rules work together](#make-your-rules-work-together)

If you already know how CSS rules, padding, margins and `:hover` work, you can skip this lesson and start with
[Style a card](styling/first-steps.md).

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../CGUI_SETUP.md#one-version) if you haven't yet. You
  only need the *One version* section. [The CSS home page](README.md) says which version of CrystalGUI these pages need.
- **Enough Java to add a class to your mod.** You don't need to know any CSS.

## Put the quest panel on the screen

This section is setup, not CSS. Before anyone can paint the walls, Java has to build the house. You'll copy five files
and open the quest panel, and then you won't touch the Java again.

While you copy, look at **which elements are inside which**, and at **the names Java gives them**. CSS will use both.

### 1. Copy the files and open the window

CSS can't decorate a panel that doesn't exist, so these files put one in a window. Keep the names as they are, or if you
change one, change it everywhere.

**Start with the page.** Put this in `src/main/java/com/example/wolfquest/QuestPage.java`:

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class QuestPage extends UIElement {

    public QuestPage() {
        UIText title = new UIText("Feed the wolves");
        title.addClass("title");        // CSS can find it by this name

        UIText details = new UIText("Bring 5 bones to the pack.");
        details.addClass("details");

        UIText reward = new UIText("10 emeralds");
        Button accept = new Button("Accept");
        accept.setId("accept");

        UIElement bottom = new UIElement();
        bottom.addClass("bottom");
        bottom.append(reward, accept);

        UIElement panel = new UIElement();
        panel.addClass("panel");
        panel.append(title, details, bottom);

        append(panel);
    }
}
```

Here are the elements from the drawing. `UIText` makes a piece of text, and `Button` makes a button. A plain `UIElement`
makes a **container**, which is any element that holds other elements, like a room in our house. You can't see a
container until you decorate it.

There are two containers inside your page. `panel` is the quest panel, and it's the one you'll decorate. `bottom` keeps
the reward and the button together. You won't paint it, so you'll never see it. The **page** fills the window and holds
the panel. It's a container too, so `QuestPage` says `extends UIElement`.

`append(...)` puts elements inside another element, and the last `append(panel)` puts the panel on the page.

The other lines name the elements. `addClass(...)` gives an element a name that others can share, called a **class**.
That's what *class* means in CSS, and it isn't the same as a Java class. `setId(...)` gives an element a name of its
own, called an **id**. Here's which elements are inside which, with the names CSS can use:

```text
panel            class: panel      the quest panel
├─ title         class: title      Feed the wolves
├─ details       class: details    Bring 5 bones to the pack.
└─ bottom        class: bottom     holds the reward and the button
   ├─ reward                       10 emeralds
   └─ accept     id: accept        the Accept button
```

You can come back to this map whenever you need a name.

**Next, make an app to show the page.** Put this in `src/main/java/com/example/wolfquest/WolfQuest.java`:

```java
package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:quest")
            .title("Wolf quest")
            .window(w -> w.size(480, 360))
            .sheet("wolfquest:quest")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new QuestPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
```

The line to remember is `.sheet("wolfquest:quest")`, because it connects your stylesheet. `wolfquest` is a folder in
your mod's `assets`, and `quest` is the name of the CSS file, without `.css`. You'll make that file in a moment.

The other lines set up the app. `define` gives it a unique name, and `build` finishes it. `title` names its window, and
`window` sets the size it first opens at. `routes` makes your page and names it `main`, and `start` opens that page
first.

**Now add the app to CrystalGUI's launcher.** Put this in `src/main/java/com/example/wolfquest/WolfQuestPlugin.java`:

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

CrystalGUI calls `register` when the game starts, and `add.application(...)` adds your app to the launcher.

**Tell CrystalGUI to use `WolfQuestPlugin`.** Its full name goes in a text file, but that file's name doesn't end in
`.txt`. Put this line in `src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`. If your mod already has
that file, keep what's there and add this on a new line:

```text
com.example.wolfquest.WolfQuestPlugin
```

**Finally, make your stylesheet.** Put this in `src/main/resources/assets/wolfquest/ui/styles/quest.css`:

```css
/* The quest panel's styles */
```

That's a **comment**: a note between `/*` and `*/` that CrystalGUI ignores. With no instructions in the file yet, you'll
see what the house looks like before it's painted. CrystalGUI always looks for stylesheets in `ui/styles`, and
[Add a stylesheet and see changes live](styling/add-a-stylesheet.md) shows other ways to connect one. **From now on,
we'll call this file `quest.css`.**

Now you can open it:

1. Start the game from your project, and open a world.
2. Press **left Alt** to show the desktop. If you've changed that key, it's called **Show Desktop** in Minecraft's
   controls.
3. Press **Start** on the taskbar, then choose **Wolf quest**.

Find the game's **log** too, because it can help when a change doesn't work. It's the list of messages the game writes
as it runs. If you start the game from an editor such as IntelliJ, look in its *Run* window.

**You should see:** a window called *Wolf quest*. It has three lines of white text: *Feed the wolves*, *Bring 5 bones to
the pack.* and *10 emeralds*. The **Accept** button stretches across the window below them. The panel that holds them is
there too, but it has no colour yet, so you can't see it. You can press the button, but the Java doesn't say what that
should do, so it has no effect.

**If you don't:**

- **Wolf quest isn't in the launcher:** check the text file. It has to be called exactly
  `com.crystalgui.CrystalGuiPlugin`, and have exactly `com.example.wolfquest.WolfQuestPlugin` on its own line. Then
  restart the game.
- **The window is white, and you can't see any text:** CrystalGUI is using its light theme, and white text doesn't show
  up on it. Step 2 turns the text gold, and step 3 puts a dark colour behind it.
- **The log says `StyleSheetRegistry: no stylesheet found for 'wolfquest:quest'`:** check the folders and name of
  `quest.css`. Once they're right, close the Wolf quest window and open it again.

The house is built, and nothing has been painted yet. Leave its window open, and let's change that.

## Write your first rules

### 2. Turn the text gold

You've already followed one instruction as the decorator. Now it's CrystalGUI's turn, so let's see if it makes the same
changes you did.

Add that instruction below the comment in `quest.css`, then save the file. Leave the game running:

```css
text {
    color: gold;
}
```

An instruction like this is called a **rule**. *"Find all the text, and make it gold"* is short for *"Find all the text,
and make its colour gold."* Each part of that longer sentence is in the rule:

| In the sentence | In the rule | What it's called |
|---|---|---|
| *Find all the text* | `text` | The **selector** chooses **what** to change |
| *make its colour* | `color` | The **property** is the part of its look to change |
| *gold* | `gold` | The **value** is what to change it to |

The property and its value say **how** to change it. Put a colon between them, and a semicolon after the value. The
curly brackets, `{` and `}`, go around all of the rule's properties and values. Watch the spelling too: CSS always
writes `color`, without a *u*.

`text` chooses every piece of text you made with `UIText`. It's the element's **type**, which means what kind of element
it is. Buttons have the type `button`, and plain containers have the type `element`.

**You should see:** *Feed the wolves*, *Bring 5 bones to the pack.* and *10 emeralds* turn gold, without restarting the
game. *Accept* doesn't, because it's inside the button, which has
[its own way to be styled](styling/style-the-inside-of-a-widget.md).

**If you don't:** look for `CrystalGUI hot reload: wolfquest:ui/styles/quest.css` in the game's log.

- **If it's there,** CrystalGUI has read your change. Compare your rule with the one above, especially the colon, the
  semicolon and both curly brackets.
- **If it isn't there,** make sure you saved the right `quest.css`. If it still doesn't appear, restart the game.

That's your first CSS rule! You wrote one instruction, and a running game followed it.

### 3. Bring the panel into view

The text has changed, but the panel that holds it is still invisible. We can't choose it by its type, because `bottom`
and the page are the same type, `element`. This is where the names in your map come in.

The Java gave the panel the class `panel`. Add this rule at the end of `quest.css`, and save the file after this and
every change from now on:

```css
.panel {
    background: darkslategray;
}
```

A dot in front of a name means a class, so you can read this rule as ***"Find every element with the class panel, and
make its background dark blue-green."*** `background` is the colour behind an element, and `darkslategray` is that dark
blue-green. If more elements had the class `panel`, this rule would change them all.

**You should see:** the panel, at last. It's a dark blue-green rectangle behind the text and the button. It's as wide as
the window, because we haven't chosen its width yet.

**If you don't:** check for a dot before `panel`, with no space after it. Without the dot, CSS looks for a *type* called
`panel`, and no element has that type.

### 4. Pick out the Accept button

Accepting the quest is the most important choice in this panel, but its button looks like any other. There's only one of
it, so the Java gave it an id, `accept`. Only give each id to one element.

At the end of `quest.css`, add a rule for it:

```css
#accept {
    background: seagreen;
}
```

A hash, `#`, in front of a name means an id. This time, the rule says ***"Find the element with the id accept, and make
its background green."*** So there are three ways to say **what** you want to change:

| You write | It chooses | Like |
|---|---|---|
| `text` | every element of that **type** | every wolf in the world |
| `.panel` | every element with that **class** | every wolf in your pack |
| `#accept` | the one element with that **id** | one wolf with its own name |

Remember the wolves, because they'll be back when two rules disagree. Those are the choices we need for now.
[Choose what a rule styles](styling/choose-what-to-style.md) has more, and shows how to combine them.

**You should see:** a green **Accept** button. For now, it stays the same green when you point at it.

**If you don't:** check that the rule says `#accept`, with a hash and a small `a`. An id has to match the one in the
Java exactly, including capital letters. So does a class.

## Choose colours and sizes

### 5. Mix your own colours

Gold, dark blue-green and sea green all stand out, but they don't look like parts of the same quest. Colour names only
give us a fixed set to choose from. A **hex colour** lets you mix your own, so let's make this panel look like warm,
dark wood.

Keep the same three rules in `quest.css`, but change their colours to these:

```css
text {
    color: #b8a88f;
}

.panel {
    background: #2b2118;
}

#accept {
    background: #3f7d3a;
}
```

A code like `#3f7d3a` can look like nonsense until you split it into pairs. It's three amounts of light, mixed together:

| | Red | Green | Blue |
|---|---|---|---|
| `#3f7d3a` | `3f` | `7d` | `3a` |

Each pair goes from `00`, which is none of that colour, to `ff`, which is as much as possible. After `9`, the digits
carry on from `a` to `f`. Here, `7d` is the biggest pair, so the colour looks green. You don't have to work these codes
out yourself. Choose a colour in any colour picker, then copy its code.

You can add two more characters to make a colour see-through. They go from `00`, which is invisible, to `ff`, which is
solid. This quest panel only uses solid colours, so that's enough for now.
[Units, colours and shorthands](reference/units-and-colours.md) covers every way to write a colour.

**You should see:** light brown text on a dark brown panel, with a deeper green button.

**If you don't:** find the colour that's wrong, and check its `#` and the six characters after it. A hex colour can only
use `0` to `9` and `a` to `f`, so any other character stops it from working.

### 6. Help players find the title

What would a player read first? All the text is the same size, so nothing guides their eyes. A bigger title will show
them where to start.

Add this rule **above** the `text` rule in `quest.css`, right below the comment. Its place doesn't make a difference
yet, but it will matter in step 14:

```css
.title {
    font-size: 28px;
}
```

Try reading this rule yourself before you go on. If your sentence was close to *"Find every element with the class
title, and make its text size 28 pixels,"* you've read it exactly right.

`font-size` is the size of the text. The `px` in `28px` is a **unit**, which says what the number measures. It's short
for *pixels*, though a pixel here grows and shrinks with the desktop's size setting, so it isn't always one dot on your
monitor. The title used to be `20px`, like the rest of the text.

Keep the number and its unit together, with no space between them. Every size needs a unit except `0`. That's all the
text sizing we need, and [Style text](styling/style-text.md) covers every other way to change it.

**You should see:** *Feed the wolves* is bigger than the rest of the text.

**If you don't:** look for `px` right after the number. Without it, CrystalGUI skips the change, and the log says
`Stylesheet declaration 'font-size: 28' failed to parse — skipping`.

### 7. Give the panel and button their own sizes

Drag one side of the window to make it wider. The panel and the button both stretch with it, and end up much wider than
they need to be. We can give both of them sizes of their own.

This time, change two rules in `quest.css`. Add a `width` at the top of `.panel`, then a `width` and a `height` at the
top of `#accept`:

```css
.panel {
    width: 360px;
    background: #2b2118;
}

#accept {
    width: 120px;
    height: 44px;
    background: #3f7d3a;
}
```

A rule can make several changes, one after another. The `.panel` rule now says ***"Find every element with the class
panel. Make it 360 pixels wide, and make its background dark brown."*** It's still **what**, then **how**, but this time
there are two parts to the **how**.

Every element takes up a rectangle of space, whether it's text, a button or a container. `width` sets how wide that
rectangle is, and `height` sets how tall. The panel doesn't have a `height`, so it's as tall as whatever's inside. If
you add more text, it gets taller by itself.

You can also use a percentage. `width: 50%` makes an element half as wide as the space inside the element that holds it.
We'll keep `360px` for now, and [Set an element's size](layout/set-a-size.md) explains when to use each one.

**You should see:** the panel is narrower than before, and the button is smaller, at the left of the panel, with
*Accept* in the middle of it. If you make the window wider again, neither one stretches.

**If you don't:** check that each new line ends with a semicolon. If one is missing, CrystalGUI reads that line and the
next one as a single value. It can't use that, so it skips both changes.

## Make room around elements

### 8. Give the words room to breathe

Look at the edges of the panel. The words are squashed right up against them. They need some space **inside** the panel.

Put `padding` on a new line below the `width` in `.panel`:

```css
.panel {
    width: 360px;
    padding: 20px;
    background: #2b2118;
}
```

**Padding** is the space between an element's edge and what's inside it. Think of a parcel: padding is the bubble wrap
between the outside and what you've packed. One value puts the same amount on all four sides, and the panel's background
fills it.

Padding fits inside the `width` you chose, so the panel is still `360px` wide. With `20px` of padding on the left and
another `20px` on the right, there's `320px` left for the elements inside.

**You should see:** brown space on every side, between the edges of the panel and the elements inside. The panel is
taller, but it's still the same width.

**If you don't:** make sure `padding` is in the `.panel` rule, between its two curly brackets.

### 9. Give the panel an edge

On a dark window, it's hard to see where the dark brown panel ends. A thin gold line can mark its edge.

In the `.panel` rule, add a `border` after the `padding`:

```css
.panel {
    width: 360px;
    padding: 20px;
    border: 2px solid #c9a15a;
    background: #2b2118;
}
```

A **border** is a line around the outside of the padding. This one value has three parts, with spaces between them:

- `2px` is how thick the line is.
- `solid` makes it one unbroken line.
- `#c9a15a` is its gold colour, written as a hex code.

The border also fits inside the panel's `width`. It takes another `2px` from each side, so `316px` is left for the
elements inside. [Add borders, round corners and outlines](styling/add-borders-and-corners.md) has more kinds of line,
and shows how to give each side its own.

**You should see:** a thin gold line all the way around the panel.

**If you don't:** check the spaces between the three parts. If two are joined, like `2pxsolid`, CrystalGUI can't read
the border and leaves it out.

### 10. Move the panel out of the corner

The panel is still jammed into the corner of the window. More padding won't help, because it only adds space inside the
panel. What we need is space **outside** it.

That's what `margin` is for. It goes below the `border` in `.panel`:

```css
.panel {
    width: 360px;
    padding: 20px;
    border: 2px solid #c9a15a;
    margin: 24px;
    background: #2b2118;
}
```

A **margin** is empty space outside an element's border. It keeps other elements away, and the element's own background
doesn't fill it.

Now we can put all four parts together. Every element can have them, and here they are from the inside out:

```text
content      what's inside, such as the text
padding      space around it, filled by the background
border       a line around the padding
margin       empty space outside the border
```

If you ever mix up the two kinds of space, look for the line between them. **Padding is inside the line, and margin is
outside it.** [Add space around and between elements](layout/add-space.md) shows how to use a different amount on each
side.

**You should see:** the window's background shows between the panel and the top and left edges of the window, with
`24px` of space on each of those sides.

**If you don't:** if the extra space is inside the gold line, check that the new line says `margin`, not `padding`.

## Arrange elements in rows and columns

### 11. Space out the elements

There's plenty of room around the panel now, but the elements inside it are still packed together. You could give each
one a margin, but then you'd have to keep all those margins the same. It's tidier to let the panel space them out for
us.

Give `.panel` a `gap`, below its `margin`:

```css
.panel {
    width: 360px;
    padding: 20px;
    border: 2px solid #c9a15a;
    margin: 24px;
    gap: 12px;
    background: #2b2118;
}
```

To see what this does, go back to your map. The panel holds three elements, so it's their **parent**, and they're its
**children**. A container puts its children in a **column**, one below another, unless you say otherwise. `gap` adds
space **between** the children, but not around the outside.

CrystalGUI works out every element's size and position, and does it again whenever a change affects them. That's called
**layout**. In this section, you'll use it to arrange the elements in the panel.

**You should see:** the title and the details move apart, and so do the details and *10 emeralds*. There's still no gap
between the reward and the button, because they're children of `bottom`, not of the panel.

**If you don't:** check that `gap` is in the `.panel` rule, and that its value is `12px`, including the unit.

### 12. Put the reward beside the button

The reward is what players get for accepting the quest, so it makes sense beside the **Accept** button. They're both
inside `bottom`, which is still a column. If we turn it into a row, they'll sit side by side.

`bottom` doesn't have a rule yet. Give it one **between** `.panel` and `#accept`:

```css
.bottom {
    flex-direction: row;
}
```

`flex-direction` chooses which way an element's children go. `row` puts them side by side, from left to right. You've
been using its other choice, `column`, because that's how a container starts.

Your panel is now a column with a row inside it. You can build almost any layout this way: put containers inside
containers, and choose a row or a column for each one.

**You should see:** *10 emeralds* on the left, with the **Accept** button right after it. The text lines up with the top
of the button, because the button is taller.

**If you don't:** check that the selector is `.bottom`, with a dot. Make sure its rule isn't inside the curly brackets
of another one.

### 13. Tidy up the row

Side by side is better, but the row looks unfinished. The reward is too high beside the button, and there's an awkward
empty space on the right. Two more lines will fix both.

Put them below `flex-direction`, in the `.bottom` rule:

```css
.bottom {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
}
```

They both place the children in the row, but in different directions:

- `justify-content` works **along** the row, from left to right. `space-between` puts the first child at the start, the
  last one at the end, and any spare space between them.
- `align-items` works **across** the row, from top to bottom. `center` puts each child halfway down.

In a column, along means top to bottom, and across means left to right. That's all we need here.
[Arrange elements in rows and columns](layout/rows-and-columns.md) covers all the choices.

**You should see:** *10 emeralds* stays on the left, level with the middle of the button. The button moves to the right,
up to the padding.

**If you don't:** if the button hasn't moved to the right, check the spelling of `justify-content` and `space-between`.
If the reward is still too high, check `align-items` and `center`.

Look at the whole panel: the title comes first, the details are below it, and the reward and button share a tidy row.
That's your first full layout.

## Make your rules work together

### 14. Find out who wins

Remember the decorator, stuck at the front door with two pots of paint? *Cascading* is how CSS gets out of that. Your
rules have all agreed so far, so let's make two of them disagree over the title's colour.

In `quest.css`, add a `color` above the `font-size` in `.title`. Leave `.title` above the `text` rule, as it is below.
**Don't save yet:**

```css
.title {
    color: #ffd257;
    font-size: 28px;
}

text {
    color: #b8a88f;
}
```

Now read both rules. The first says *"Find every element with the class title, and make its colour bright gold"*, as
well as setting its size. The second says *"Find all the text, and make its colour light brown."*

*Feed the wolves* is text, and it has the class `title`. Both rules choose it, but it can't be both colours. **Which
colour do you think it will be?** Does the first rule win, or the last one? Or is there another way to decide? Make your
guess, then save the file.

**You should see:** *Feed the wolves* turns bright gold, so `.title` wins. The details and the reward stay light brown,
because only the `text` rule chooses them.

**If you don't:** check that the class is `.title`, with a dot and a small `t`. It has to match
`title.addClass("title")` in the Java.

So why did `.title` win when `text` had the last word? The answer is in the wolves from step 4. `text` speaks to every
wolf in the world, but `.title` speaks only to your pack. An order for your pack beats one for every wolf, and an order
for one wolf by name beats them both. In CSS, the more exact selector is called **more specific**.

It's the same at the front door. *The front door* is more exact than *every door*, so the decorator should use the red
paint, even though the line about white paint comes last. Is that the colour you picked?

*Which one is more specific?* is one of three questions CrystalGUI asks when rules disagree about the same property on
the same element. It asks them in this order, and stops as soon as there's a winner:

1. **Is one of them yours?** CrystalGUI comes with its own **built-in styles**, which give every element a look before
   you write any CSS. They make text `20px`, for example, and give buttons their colours. If a built-in style disagrees
   with one of your rules, yours wins, even when the built-in selector is more specific. That's how your title became
   `28px`, and how your button turned green.
2. **Which selector is more specific?** An id beats a class, and a class beats a type. Both title colours were yours, so
   it came down to this question, and `.title` beat `text`.
3. **Which rule comes last?** If there's still a tie, the rule lower down in the file wins. If both of these rules had
   used `text` as their selector, the title would have stayed light brown.

A *cascade* is a waterfall that drops from one ledge to the next. You can picture a disagreement falling the same way,
from one question to the next, until one of them settles it. **That's the *Cascading* in Cascading Style Sheets.** Now
you know what all three words mean.

A rule only loses the property they disagree about. The other properties it sets still count, and you'll see that happen
in step 16.

These three questions settle every disagreement in this quest panel. Bigger stylesheets sometimes need a few more, and
[Know which rule wins](styling/know-which-rule-wins.md) goes through them all.

### 15. Let the panel pass its colour down

The `text` rule reaches **all** the text in your app. If you add text outside the quest panel later, it'll turn light
brown too. The quest panel needs a text colour that stays inside it. Here's the idea: **a container can pass its text
colour down to the elements inside it.**

Let's hand the job over from the `text` rule to the panel. In `quest.css`, delete the whole `text` rule, then add
`color` to the end of `.panel`:

```css
.panel {
    width: 360px;
    padding: 20px;
    border: 2px solid #c9a15a;
    margin: 24px;
    gap: 12px;
    background: #2b2118;
    color: #f4e9d8;
}
```

The panel has no words of its own, but it has a text colour to pass down. `details` gets that cream colour straight from
the panel. `bottom` gets it too, and passes it on to the reward. This is called **inheriting**.

**You should see:** *Bring 5 bones to the pack.* and *10 emeralds* turn cream, even though none of your rules chooses
them now. The title stays gold because `.title` still gives it a colour. *Accept* doesn't change either.

**If you don't:** if those two pieces of text are still light brown, make sure you deleted the whole `text` rule. It
gives them a colour of their own, so they don't use the one from the panel.

Now you've seen what inheriting does, here's when it happens. **An element only inherits a colour when no rule gives it
a colour of its own.** The gold title has its own colour, so it didn't need the panel's. *Accept* kept its colour
because the built-in styles give buttons a text colour of their own, and the label inside gets its colour from the
button.

Inheriting also only works for some properties. `color` is one, but `padding` and `border` aren't. If borders were
inherited, every element in your panel would have a gold line around it.

There's one property that can catch you out. `font-size` can be inherited, but the built-in styles already give every
element a size, so none of them need one from the panel. If you want to change the size of some text, choose the text
itself, like you did with `.title`. That's enough for now, and [Know which rule wins](styling/know-which-rule-wins.md)
covers inheriting in more detail.

### 16. Make the button react to the mouse

Point at **Accept** again. It stays the same green, as if it hasn't noticed the mouse. CrystalGUI's built-in styles *do*
have another colour for when you point at a button, but you know what happens when they disagree with yours. Your
`#accept` rule beats **all** their background colours, including that one.

So we need a hover colour of our own. Put this rule at the very end of `quest.css`:

```css
#accept:hover {
    background: #55a04e;
}
```

There's a new part after the id, so let's read this one together: ***"Find the element with the id accept, but only
while the mouse is over it, and make its background a lighter green."***

`:hover` is the part that means *while the mouse is over it*. It's a **state**: a condition an element can be in one
moment, and not the next. It belongs to `#accept`, so don't put a space before the colon.

While the mouse is over the button, both `#accept` and `#accept:hover` choose it. You can work out the winner: the one
with the id **and** the state is more specific, so the lighter green wins. The background is all they disagree about, so
the button keeps its `width` and `height` from `#accept`.

**You should see:** the button turns a lighter green while you point at it. When you move away, the first green comes
back.

**If you don't:** check that there isn't a space in `#accept:hover`. With a space before `:hover`, the rule looks for an
element *inside* the button instead.

That's the only state this quest panel needs.
[Style hovered, checked and disabled elements](styling/style-hover-and-other-states.md) has the others, including one
for a button that's being pressed and one for when it's turned off.

### 17. Round the corners, and learn what to check

Only the sharp corners are left to fix. It's also a good time to learn what to check if a change doesn't show up, so
you'll know what to do when you're making a panel of your own.

For the corners, go back to `.panel` and add `border-radius` below its `border`:

```css
.panel {
    width: 360px;
    padding: 20px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    margin: 24px;
    gap: 12px;
    background: #2b2118;
    color: #f4e9d8;
}
```

`border-radius` rounds an element's corners. A bigger number makes them rounder, and `0` makes them square.

**You should see:** round corners on both the gold line and the brown background. There's also a new
`CrystalGUI hot reload: wolfquest:ui/styles/quest.css` line in the game's log, which means CrystalGUI has read your file
again.

**If you don't:** use these checks, from top to bottom, until you find the problem. They're for any CSS change that
doesn't show up, so you can come back to them whenever you need to:

| Check | What to look for |
|---|---|
| **1. Did CrystalGUI read the file?** | Save it, then look for a new `CrystalGUI hot reload: wolfquest:ui/styles/quest.css` line in the log. If there isn't one, check that you saved the right file. If it's the right one, restart the game. |
| **2. Is the property's name right?** | If you type `boarder-radius` by mistake, the log says `Unknown style property 'boarder-radius' — skipping declaration`. Property names use small letters, with hyphens between words. |
| **3. Can it use the value?** | If it can't, look for a line that starts with `Stylesheet declaration` and ends with `failed to parse — skipping`. It names the property and shows the value. If you set all the sides at once, it can name one of them, such as `padding-top`. Check for a missing unit, such as `px`. Some values have other messages, such as one that starts with `Unparseable 'border' value`. |
| **4. Does the rule choose the right element?** | Check for the dot before a class, or the hash before an id. The name has to match the Java, including capital letters. The log won't mention a name that doesn't match any elements, because that isn't an error. |
| **5. Does another rule win?** | Look for another rule that changes the same property on the same element. Then use the three questions from step 14. |
| **6. Are the brackets and semicolons right?** | Each rule needs one `{` and one `}`. Put a semicolon after each value. |

For other problems, try [When styles go wrong](styling/when-it-goes-wrong.md).

Your quest panel is finished! The Java is the same as it was in step 1. Every change since then came from your CSS.

## Try it yourself

You can make both of these changes with what you've learned:

1. Make *Bring 5 bones to the pack.* smaller than the reward. Your map in step 1 has its class.
2. Make the border around the quest panel brighter while the mouse is anywhere over it. `#ffd257` is a good colour to
   use.

<details>
<summary>Answer</summary>

Put both rules at the end of `quest.css`:

```css
.details {
    font-size: 16px;
}

.panel:hover {
    border: 2px solid #ffd257;
}
```

- The class from the map is `details`, so its selector is `.details`. The reward's built-in size is `20px`, so `16px` is
  smaller.
- `.panel:hover` chooses the panel only while the mouse is over it. The state makes it more specific than `.panel`, so
  the brighter border wins. The text and the button are inside the panel, so pointing at either of them counts too.

**You should see:** *Bring 5 bones to the pack.* gets smaller. The border turns brighter while you point anywhere in the
panel, and changes back when you move away.

**If you don't:** if the text is the same size, check for the dot before `details` and the `s` at the end. If the border
doesn't change, make sure there isn't a space in `.panel:hover`.

</details>

## The finished files

Here are all five files at the end of step 17, without the changes from *Try it yourself*. If your quest panel looks
different, you can compare them with yours.

<details>
<summary>src/main/resources/assets/wolfquest/ui/styles/quest.css</summary>

```css
/* The quest panel's styles */

.title {
    color: #ffd257;
    font-size: 28px;
}

.panel {
    width: 360px;
    padding: 20px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    margin: 24px;
    gap: 12px;
    background: #2b2118;
    color: #f4e9d8;
}

.bottom {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
}

#accept {
    width: 120px;
    height: 44px;
    background: #3f7d3a;
}

#accept:hover {
    background: #55a04e;
}
```

</details>

<details>
<summary>src/main/java/com/example/wolfquest/QuestPage.java</summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class QuestPage extends UIElement {

    public QuestPage() {
        UIText title = new UIText("Feed the wolves");
        title.addClass("title");        // CSS can find it by this name

        UIText details = new UIText("Bring 5 bones to the pack.");
        details.addClass("details");

        UIText reward = new UIText("10 emeralds");
        Button accept = new Button("Accept");
        accept.setId("accept");

        UIElement bottom = new UIElement();
        bottom.addClass("bottom");
        bottom.append(reward, accept);

        UIElement panel = new UIElement();
        panel.addClass("panel");
        panel.append(title, details, bottom);

        append(panel);
    }
}
```

</details>

<details>
<summary>src/main/java/com/example/wolfquest/WolfQuest.java</summary>

```java
package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:quest")
            .title("Wolf quest")
            .window(w -> w.size(480, 360))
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
<summary>src/main/java/com/example/wolfquest/WolfQuestPlugin.java</summary>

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
<summary>src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin</summary>

```text
com.example.wolfquest.WolfQuestPlugin
```

If your mod already had this file, keep its other lines too.

</details>

## You can now

- **explain what CSS is**, and read a rule like a sentence: first *what* to change, then *how* to change it
- **choose elements by type, class or id**, then set their colours, sizes and space, and arrange them in rows and
  columns
- **work out who wins when rules disagree**, and which colours come from a parent
- **make an element react to the mouse**, and find out why a change hasn't shown up

## Next

Next, try a new design in [Style a card](styling/first-steps.md), where you'll add a gradient. Then use rows and columns
to build a bigger panel in [Lay out a settings panel](layout/first-steps.md). They both start from what you already
know, so you won't have to go over the basics again.
