---
title: Introduction to CSS
description: Find out what CSS is, then use it to turn plain text and a button into a quest panel, one change at a time.
sidebar_position: 1
kind: lesson
---

# Introduction to CSS

## What is CSS?

Open your inventory in Minecraft, and you're looking at a **UI**, which is short for *user interface*. A UI is what
players read and click, such as text, buttons and menus. **CrystalGUI** lets your mod have UIs of its own, and **CSS is
how you choose what they look like**, including their colours and sizes.

**CSS stands for Cascading Style Sheets.** That name won't mean much yet, so let's leave it for a moment and see how a
UI is made.

### The two halves of a UI

Imagine a small UI that offers players a quest. It has some text that says what to do, and a button for accepting the
quest. Like every UI you'll make, it has two halves:

1. **What's in it, and what it does.** It has text and a button, and you decide what happens when a player presses the
   button.
2. **What it looks like.** The text could be white or gold. The button could be wide or narrow, and on the left or the
   right.

Your mod is written in **Java**, so that's where you make the first half. Here's how you'd make some text and a button,
then put them together. You don't need to copy this code, because it's only here to show you what a UI looks like in
Java:

```java
UIText title = new UIText("Feed the wolves");        // a piece of text
Button accept = new Button("Accept");                // a button

UIElement panel = new UIElement();                   // an empty panel
panel.append(title, accept);                         // put the text and the button inside it
```

**In code, a UI is made of elements.** A piece of text is an element, and so is a button. A **panel** is an element too.
It's a rectangle that holds other elements. Java makes each element with `new`, then `append(...)` puts the text and the
button inside the panel:

```text
panel
├─ title     Feed the wolves
└─ accept    the Accept button
```

Java can also say what happens when a player presses the button, but we've left that out to keep the code short.

Now read the Java again. **What colour is the text? How wide is the button? Is the panel in the middle, or in a
corner?** The Java doesn't say. Those questions are all about the second half: what your UI looks like. **That's what
CSS is for.** You write your CSS in its own file, so you can change what your UI looks like without changing its Java.
When the game runs, CrystalGUI puts both halves together.

### Picture a house

You can think of those two halves as two jobs on the same house.

**Java builds the rooms, puts in the doors and brings in the furniture.** It also decides what happens when someone
opens a door. **CSS paints the walls, chooses how big the furniture is, and decides where each piece goes.** Change the
CSS, and the same house can look completely different.

Your UI works the same way, but it has elements instead of doors and furniture. **Java makes the elements**, and
decides what happens when a player presses a button. **CSS chooses each element's colours, size and position.** Here's
the quest panel you'll make, before and after CSS decorates it. It's in a window, and has more elements than our small
example:

<!-- remake: python tools/studio/studio.py take css/introduction -->

| Before your CSS | After your CSS |
|:---:|:---:|
| <img src="img/introduction/before-css.webp" alt="The Wolf quest window with four pieces of plain white text, a tiny emerald between the second and third, and a grey Accept button that stretches across the window" width="380"> | <img src="img/introduction/after-css.webp" alt="The finished quest panel in the middle of the window. It has a bold gold title, a dark strip with a framed emerald marked 10, Reward above Emeralds, and a gold Accept button" width="380"> |

**It's the same house.** Java made exactly the same elements both times, including four pieces of text, an emerald, a
button and the panel that holds them. The panel is there on the left too, but nobody has painted it yet, so you can't
see it. CSS didn't add any elements. It only changed their colours, borders, sizes and positions, and made some of the
text bold.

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

Now it's your turn to be the decorator. Take that instruction to the undecorated panel, and check these seven elements:

| Element | Is it text? | So you |
|---|---|---|
| *Feed the wolves* | yes | make it gold |
| *Bring 5 bones to the pack.* | yes | make it gold |
| the emerald | no, it's a Minecraft item | leave it alone |
| *Reward* | yes | make it gold |
| *Emeralds* | yes | make it gold |
| the **Accept** button | no, it's a button | leave it alone |
| the panel itself | no, it's a container that holds the text, the emerald and the button | leave it alone |

That's how CSS works. **You describe the elements you want to change, and every element that matches is changed.** Here,
one instruction changed four elements. If you use Java to add another piece of text tomorrow, it'll be gold too, and
you won't have to change the stylesheet.

### When the list disagrees with itself

That only leaves *cascading*. Suppose these two lines are both on your list:

> - Paint the front door red.
> - Paint every door white.

The front door is a door too, so both lines are about it. The decorator is standing there with a pot of red paint and a
pot of white paint. **Which one should they use?**

They need a way to choose, and so does CSS, because its instructions can disagree in the same way. ***Cascading* is how
CSS chooses.** Remember which colour you'd pick for the door. In step 16, two of your own instructions will disagree,
and you'll see which one wins.

So here's the whole name. A **style sheet** is your list of instructions for how each element should look. **Cascading**
is how CSS chooses when two of those instructions disagree about the same element.

### When an instruction comes and goes

Some instructions only count some of the time. Imagine adding this line to the decorator's list:

> - While it's dark, switch on the porch light.

When it gets dark, the decorator switches the light on. When it's light outside again, they switch it off. **Nobody
changes the list.** The line is always there, but it only counts while it's dark.

Being dark is a **state**: a condition that can start and stop. Elements have states too. A button has one while the
mouse is over it, and another while it's being pressed. **You can write a CSS instruction that only counts during one
of those states.** When the state stops, that instruction stops counting, and your other instructions decide how the
button looks. You'll try it in step 19.

## What we'll make

You've already seen it: we're going to turn the plain quest panel on the left into the decorated one on the right. It's
small enough to understand every part, and you could use it in a real mod. There are also changes these pictures
can't show, such as the button getting lighter when you point at it.

You'll copy the Java once, at the start. After that you'll only write CSS, and **you'll see each change while the game
is running**. At the end, you can turn the same panel into three new designs by yourself. The other CSS guides build on
what you learn here.

**Get ready to:**

- read and write CSS, and choose exactly what it changes
- pick your own colours and sizes
- add space around elements, line them up, and put a panel in the middle of its window
- find out which instruction wins when two disagree, and make the panel react to the mouse and the keyboard

There are nine sections. Each one ends with a working quest panel, so you can take a break after any section:

1. [Put the quest panel on the screen](#put-the-quest-panel-on-the-screen)
2. [What is a UIElement?](#what-is-a-uielement)
3. [Write your first rules](#write-your-first-rules)
4. [Choose colours and sizes](#choose-colours-and-sizes)
5. [Make room around elements](#make-room-around-elements)
6. [Arrange elements in rows and columns](#arrange-elements-in-rows-and-columns)
7. [Make your rules work together](#make-your-rules-work-together)
8. [Bring the quest panel to life](#bring-the-quest-panel-to-life)
9. [Finish the quest panel](#finish-the-quest-panel)

If you already know how CSS rules, padding, margins, states and transitions work, you can skip this lesson and start
with [Style a card](styling/first-steps.md).

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../CGUI_SETUP.md#one-version) if you haven't yet. You
  only need the *One version* section. [The CSS home page](README.md) says which version of CrystalGUI these pages need.
- **Enough Java to add a class to your mod.** You don't need to know any CSS.

## Put the quest panel on the screen

This section is setup, not CSS. Before anyone can paint the walls, Java has to build the house. You'll copy five files,
then open a window with the quest panel in it. After that, you won't change the Java again.

While you copy, look at **which elements are inside which**, and at **the names Java gives them**. CSS will use both.

### 1. Copy the files and open the window

CSS can't decorate a panel that doesn't exist, so these files make one and put it in a window. Keep all the names as
they are. If you do change one, change it in every file that uses it.

**Start with the page.** Put this in `src/main/java/com/example/wolfquest/QuestPage.java`:

```java
package com.example.wolfquest;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.text.UIText;

public final class QuestPage extends UIElement {

    public QuestPage() {
        UIText title = new UIText("Feed the wolves");
        title.addClass("title");        // CSS can find it by this name

        UIText details = new UIText("Bring 5 bones to the pack.");
        details.addClass("details");

        ItemView item = new ItemView(CgItemStack.of("minecraft:emerald", 10));
        item.addClass("item");

        UIText rewardLabel = new UIText("Reward");
        rewardLabel.addClass("reward-label");

        UIText itemName = new UIText("Emeralds");
        itemName.addClass("item-name");

        UIElement words = new UIElement();
        words.addClass("words");
        words.append(rewardLabel, itemName);

        Button accept = new Button("Accept");
        accept.setId("accept");

        UIElement bottom = new UIElement();
        bottom.addClass("bottom");
        bottom.append(item, words, accept);

        UIElement panel = new UIElement();
        panel.addClass("panel");
        panel.append(title, details, bottom);

        append(panel);
    }
}
```

This file makes the elements in the pictures. `UIText` makes a piece of text, and `Button` makes a button. A plain
`UIElement` makes a **container**, which is any element that holds other elements, like a room in our house. You can't
see a container until CSS gives it a background or a border.

`ItemView` shows a Minecraft item. `CgItemStack.of(...)` says which item, and how many. `minecraft:emerald` is the
emerald's name in Minecraft, so to show another item, use the name you'd type in Minecraft's `/give` command. `ItemView`
only shows the emeralds. It doesn't give them to the player.

The **page** fills the window. It's a container too, so `QuestPage` says `extends UIElement`. `append(...)` puts
elements inside a container. With no name in front of it, as in the last `append`, it puts them inside the page.

`addClass(...)` and `setId(...)` give elements names that CSS can use. A **class** is a name that several elements can
share, and it isn't the same as a Java class. An **id** is a name for only one element. This map shows which elements
are inside which, with their classes and ids:

```text
the page                                      fills the window
└─ panel                 class: panel         the quest panel
   ├─ title              class: title         Feed the wolves
   ├─ details            class: details       Bring 5 bones to the pack.
   └─ bottom             class: bottom        a container for the reward and the button
      ├─ item            class: item          the emerald
      ├─ words           class: words         a container that stays invisible
      │  ├─ rewardLabel  class: reward-label  Reward
      │  └─ itemName     class: item-name     Emeralds
      └─ accept          id: accept           the Accept button
```

Come back to this map whenever you need a class or an id.

Here's the finished panel, with a numbered outline around each element that has a class or an id. You'll never see the
outlines or numbers in the game. They're only here so that you can find each element, even `words`, which stays
invisible. In the list beside the panel, a dot in front of a name means it's a class, and a hash means it's an id:

![The finished quest panel with nine numbered outlines, and a list of their names: 1 .panel, 2 .title, 3 .details, 4 .bottom, 5 .item, 6 .words, 7 .reward-label, 8 .item-name and 9 #accept. Outline 6 goes around Reward and Emeralds, and is listed as an invisible container](img/introduction/panel-map.webp)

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

The line to remember is `.sheet("wolfquest:quest")`, because it connects your stylesheet. `wolfquest` is a folder inside
your mod's `assets` folder, and `quest` is the name of the CSS file, without `.css`. You'll make that file at the end of
this step.

The other lines set up the app. `define` gives the app a unique name, and `build` finishes setting it up. `title` is the
name on its window, and `window` sets the window's size when it first opens. `routes` adds your page to the app and
calls it `main`, and `start` makes `main` the first page that opens.

**Now add the app to CrystalGUI's launcher**, the list where players choose an app to open. Put this in
`src/main/java/com/example/wolfquest/WolfQuestPlugin.java`:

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

**Tell CrystalGUI to use `WolfQuestPlugin`.** To do that, you put the class's full name, including its package, in a
text file. The file's own name doesn't end in `.txt`. Put this line in
`src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`. If your mod already has that file, keep the
lines that are in it, and add this one below them:

```text
com.example.wolfquest.WolfQuestPlugin
```

**Finally, make your stylesheet.** Put this in `src/main/resources/assets/wolfquest/ui/styles/quest.css`:

```css
/* The quest panel's styles */
```

That's a **comment**: a note between `/*` and `*/` that CrystalGUI ignores. There are no instructions in the file yet,
so your panel will look like the one under *Before your CSS*. CrystalGUI always looks for stylesheets in `ui/styles`,
and [Add a stylesheet and see changes live](styling/add-a-stylesheet.md) shows other ways to connect a stylesheet.
**From now on, we'll call this file `quest.css`.**

Now you can open your window:

1. Start the game from your project, and open a world.
2. Press **left Alt** to show CrystalGUI's desktop, where its windows open. If you've changed that key, look for **Show
   Desktop** in Minecraft's controls to see which one you chose.
3. On CrystalGUI's taskbar, press **Start**, the button with a *C* and a gem on it. That opens the launcher, where you
   can choose **Wolf quest**. The other apps in your launcher may be different.

![CrystalGUI's desktop. The Start button is in the middle of the taskbar at the bottom of the screen. Above it, the launcher is open with Wolf quest highlighted](img/introduction/start-menu.webp)

Find the game's **log** too. It's the list of messages the game writes as it runs, and it can show why a change didn't
work. If you start the game from an editor such as IntelliJ, you'll find the log under *Run* in that editor.

**You should see:** a window called *Wolf quest*. From top to bottom, it has *Feed the wolves*, *Bring 5 bones to the
pack.*, a tiny emerald, *Reward* and *Emeralds*. All four pieces of text are white. Below *Emeralds*, the **Accept**
button stretches across the window. The panel that holds all of these is there too, but it has no background or border
yet, so you can't see it. Point at the emerald, and Minecraft's own tooltip appears. You can press **Accept**, but it
won't start a quest, because the Java doesn't connect the button to one.

![The Wolf quest window with four pieces of plain white text, a tiny emerald between the second and third, and a grey Accept button that stretches across the window](img/introduction/before-css.webp)

**If you don't:**

- **Wolf quest isn't in the launcher:** check the text file that names `WolfQuestPlugin`. The file has to be called
  exactly `com.crystalgui.CrystalGuiPlugin`, and have exactly `com.example.wolfquest.WolfQuestPlugin` on its own line.
  Then restart the game.
- **The window is white, and you can't see any text:** CrystalGUI is using its light theme, and you can't see white text
  on a white window. Step 2 turns the text gold, and step 3 puts a dark background behind the text.
- **The log says `StyleSheetRegistry: no stylesheet found for 'wolfquest:quest'`:** check the folders and name of
  `quest.css`. Once both are right, close the *Wolf quest* window and open it again.

The house is built, but it isn't decorated yet. Leave the *Wolf quest* window open, because you'll soon see it change.

## What is a UIElement?

Before we decorate, CSS needs to know which elements you mean. So let's take a closer look at the ones Java made.

Think about the furniture in our house. Beds and chairs look different and do different jobs, but they're all furniture.
It's the same in your window: text and buttons look different and do different jobs, but they're all elements. In Java,
every element is a **`UIElement`**. Classes such as `UIText` and `Button` extend `UIElement`, and each one adds its own
job. A plain `UIElement`, like your panel, only holds other elements.

On the decorator's list, the word *beds* meant every bed. CSS has a word like that for each kind of element, called its
**type**. Here are some examples, including two that aren't in your panel, `Switch` and `Slider`:

| Java class | What it's for | What it looks like | Its type in CSS |
|---|---|---|---|
| `UIText` | showing a piece of text | ![White text that says Feed the wolves](img/introduction/uitext.webp) | `text` |
| `Button` | a button players can press | ![A dark grey button that says Accept](img/introduction/button.webp) | `button` |
| `ItemView` | showing a Minecraft item | ![An emerald with a small 10 in its bottom-right corner](img/introduction/itemview.webp) | `itemview` |
| `Switch` | a switch players can turn on or off | ![A switch with its round handle on the left, turned off](img/introduction/switch.webp) | `switch` |
| `Slider` | a handle players can drag to choose a number | ![A slider with its round handle halfway along, and green to the left of the handle](img/introduction/slider.webp) | `slider` |
| `UIElement` | holding other elements | invisible, until CSS gives it a background or a border | `element` |

So in CSS, `text` means every piece of text you make with `UIText`, and `slider` means every slider you make with
`Slider`.

### Find the type of any element

Most types are the class's name in lowercase, such as `checkbox` for `Checkbox`. Some are different, such as `text` for
`UIText`. To find out for certain, look inside the class:

1. Open the class in your editor. In IntelliJ, hold **Ctrl** (**⌘** on a Mac) and click the class's name in your code,
   such as `UIText` in `QuestPage.java`.
2. Look for `NAME`. The word in quotes on that line is the type.

In `UIText`, the line looks like this, so its type is `text`:

```java
public static final Name NAME = Name.of("text");
```

If a class has no `NAME` of its own, it normally uses the one from the class it extends. Your `QuestPage` extends
`UIElement`, so its type is `element`. You can also find types in
[The styles that come built in](reference/built-in-styles.md), which lists the elements you can use.

Now that you know what `text` means in CSS, you're ready to use it.

## Write your first rules

### 2. Turn the text gold

You've already followed one instruction as the decorator. Now it's CrystalGUI's turn, so let's see if it makes the same
changes you did.

Add the same instruction below the comment in `quest.css`, then save the file. Leave the game running:

```css
text {
    color: gold;
}
```

An instruction like this is called a **rule**. *"Find all the text, and make it gold"* is short for *"Find all the text,
and make its colour gold."* Each part of that longer sentence is in the rule:

| In the sentence | In the rule | What it's called |
|---|---|---|
| *Find all the text* | `text` | The **selector** says **what** to change. It chooses the elements |
| *make its colour* | `color` | The **property** is the setting to change on those elements, such as their colour or width |
| *gold* | `gold` | The **value** is what to change that setting to |

Together, the property and its value say **how** to change those elements. Put a colon between the property and the
value, and a semicolon after the value. The curly brackets, `{` and `}`, go around all of the rule's properties and
values. Check your spelling too: in CSS, it's always `color`, without a *u*. `color` is only one property, and
[the CSS home page](README.md) lists all the others.

Here, the selector is the type `text`, so this rule changes every piece of text you made with `UIText`.

**You should see:** *Feed the wolves*, *Bring 5 bones to the pack.*, *Reward* and *Emeralds* turn gold, without
restarting the game. The word *Accept* doesn't turn gold, because it's inside the button.
[Style the parts inside a widget](styling/style-the-inside-of-a-widget.md) shows how to change text like that.

| Without your rule | `color: gold` |
|:---:|:---:|
| <img src="img/introduction/before-css.webp" alt="The Wolf quest window with four pieces of plain white text, a tiny emerald between the second and third, and a grey Accept button that stretches across the window" width="380"> | <img src="img/introduction/gold-text.webp" alt="The same window with all four pieces of text in gold. The word Accept is still light grey" width="380"> |

**If you don't:** look for `CrystalGUI hot reload: wolfquest:ui/styles/quest.css` in the game's log.

- **If that message is there,** CrystalGUI has read your change. Compare your rule with the one above, especially the
  colon, the semicolon and both curly brackets.
- **If it isn't there,** make sure you saved the right `quest.css`. If the message still doesn't appear, restart the
  game.

That's your first CSS rule! You wrote one instruction, and a running game followed it.

### 3. Bring the panel into view

The text is gold now, but the panel that holds it is still invisible. We can't use a type to choose only the panel,
because `bottom`, `words` and the page have the same type, `element`. Instead, we'll use a class from your map.

The Java gave the panel the class `panel`. Add this rule at the end of `quest.css`. Save the file now, and after each
change from here on, unless a step tells you to wait:

```css
.panel {
    background: darkslategray;
}
```

A dot in front of a name means that the name is a class. So you can read this rule as ***"Find every element with the
class panel, and make its background dark blue-green."*** `background` fills an element with a colour, behind its text
and the elements inside it. `darkslategray` is the name of that dark blue-green. If other elements had the class
`panel`, this rule would change all of them.

**You should see:** the panel, at last. It's a dark blue-green rectangle behind the text, the emerald and the button.
The panel is as wide as the window, because we haven't chosen a width for it yet.

| Without a background | `background: darkslategray` |
|:---:|:---:|
| <img src="img/introduction/gold-text.webp" alt="The same window with all four pieces of text in gold. The word Accept is still light grey" width="380"> | <img src="img/introduction/panel-background.webp" alt="A dark blue-green panel behind the text, the emerald and the button, as wide as the window" width="380"> |

**If you don't:** check for a dot before `panel`, with no space after it. Without the dot, CSS looks for a *type* called
`panel`, and no element has that type.

### 4. Pick out the Accept button

Accepting the quest is the most important choice in this panel, but **Accept** looks like any other button. It's the
only **Accept** button, so the Java gave it its own id, `accept`. Never use the same id for two elements.

Add a rule for that id at the end of `quest.css`:

```css
#accept {
    background: goldenrod;
}
```

A hash, `#`, in front of a name means that the name is an id. `goldenrod` is the name of a deep yellow. So this time,
the rule says ***"Find the element with the id accept, and make its background deep yellow."*** Now you know three ways
to say **what** you want to change:

| You write | It chooses | Like |
|---|---|---|
| `text` | every element of that **type** | every wolf in the world |
| `.panel` | every element with that **class** | every wolf in your pack |
| `#accept` | the one element with that **id** | one wolf with its own name |

Remember these wolves, because they'll help in step 16, when two rules disagree. These three kinds of selector are all
we need for now. [Choose what a rule styles](styling/choose-what-to-style.md) has more kinds, and shows how to combine
them.

**You should see:** a deep yellow **Accept** button. The word *Accept* is hard to read on that yellow, so we'll make it
clearer in the next step. For now, the button stays the same yellow when you point at it.

| Without the `#accept` rule | `background: goldenrod` |
|:---:|:---:|
| <img src="img/introduction/panel-background.webp" alt="A dark blue-green panel behind the text, the emerald and the button, as wide as the window" width="380"> | <img src="img/introduction/golden-button.webp" alt="The same panel with a deep yellow Accept button. The word on it is hard to read" width="380"> |

**If you don't:** check that the rule says `#accept`, with a hash and a lowercase `a`. The ids and classes in your CSS
have to match the ones in the Java exactly, including capital letters.

## Choose colours and sizes

### 5. Mix your own colours

Gold text, a dark blue-green panel and a deep yellow button don't go well together, and there are only so many colour
names to choose from. A **hex colour** lets you mix your own, so let's use browns that make the panel look like dark
wood, with a button that looks like gold.

Keep the same three rules in `quest.css`, but change their colours to these. `#accept` gets a new line too, for the
colour of the word on the button:

```css
text {
    color: #b8a88f;
}

.panel {
    background: #2b2118;
}

#accept {
    background: #d9a93f;
    color: #2b1d0c;
}
```

A rule can make several changes, one after another. The `#accept` rule now says ***"Find the element with the id accept.
Make its background gold, and make its text dark brown."*** It still says **what** to change, then **how** to change it.
This time, the **how** has two changes in it.

A hex colour like `#d9a93f` can look like nonsense until you split it into pairs. Each pair says how much red, green or
blue light to mix in:

| | Red | Green | Blue |
|---|---|---|---|
| `#d9a93f` | `d9` | `a9` | `3f` |

Each pair goes from `00`, which is none of that light, to `ff`, which is as much as possible. Each character counts from
`0` to `9`, then carries on from `a` to `f`. This colour has a lot of red, a bit less green and only a little blue. Red
and green light mix to make yellow, and the extra red turns that yellow into gold. You don't have to work out hex
colours yourself. Choose a colour in any colour picker, then copy its hex code.

You can add a fourth pair at the end to make a colour see-through. It goes from `00`, which makes the colour invisible,
to `ff`, which makes it solid, so you can't see through it at all. Every colour in this quest panel is solid, so that's
all we need to know about see-through colours for now. [Units, colours and shorthands](reference/units-and-colours.md)
covers every way to write a colour, and lists all the colour names.

**You should see:** light brown text on a dark brown panel, with a gold button. The word *Accept* is dark brown now, so
it's much easier to read.

| Colour names | Hex colours |
|:---:|:---:|
| <img src="img/introduction/golden-button.webp" alt="The same panel with a deep yellow Accept button. The word on it is hard to read" width="380"> | <img src="img/introduction/wooden-colours.webp" alt="The panel is now dark brown, with light brown text. The Accept button is gold, with a dark brown word that's easy to read" width="380"> |

**If you don't:** find the colour that's wrong, then check its `#` and the six characters after the `#`. Those
characters can only be `0` to `9` or `a` to `f`. CrystalGUI can't use a hex colour with any other character in it.

### 6. Help players find the title

What would a player read first? All the text looks the same, so the title doesn't stand out. Bigger, thicker letters
will show players where to start reading.

Add this rule **above** the `text` rule in `quest.css`, right below the comment. Being above the `text` rule doesn't
change how the title looks yet, but it'll matter in step 16:

```css
.title {
    font-size: 28px;
    font-weight: bold;
}
```

Try reading this rule yourself before you go on. If your sentence was close to *"Find every element with the class
title. Make its text size 28 pixels, and make its text bold,"* you've read it exactly right.

`font-size` is the size of the text. The `px` in `28px` is a **unit**, which tells CrystalGUI how the number is
measured. `px` is short for *pixels*. Before this step, the title was `20px`, like the rest of the text. Keep the number
and its unit together, with no space between them. Every size needs a unit except `0`.

`font-weight` is how thick the letters are. `bold` makes them thicker, and `normal` is the thickness they had before.
That's all we need to know about text for now. [Style text](styling/style-text.md) covers the other ways to change how
text looks.

**You should see:** *Feed the wolves* is bigger than the rest of the text, and its letters are thicker.

| `20px` and normal | `28px` and bold |
|:---:|:---:|
| <img src="img/introduction/wooden-colours.webp" alt="The panel is now dark brown, with light brown text. The Accept button is gold, with a dark brown word that's easy to read" width="380"> | <img src="img/introduction/bold-title.webp" alt="Feed the wolves is now bigger than the rest of the text, and its letters are thicker" width="380"> |

**If you don't:**

- **The title isn't bigger:** check for `px` right after the number. Without `px`, CrystalGUI skips that change, and the
  log says `Stylesheet declaration 'font-size: 28' failed to parse — skipping`.
- **Its letters aren't thicker:** check the spelling of `font-weight` and `bold`.

### 7. Give elements their own sizes

Drag one side of the window to make it wider. The panel and the button both stretch with the window, and end up much
wider than they need to be. The emerald has the opposite problem: it's tiny. Let's choose a size for each of them.

In `quest.css`, give `.panel` a `width`, and give `#accept` a `width` and a `height`. Put these new lines first in their
rules. The emerald needs a rule of its own, **between** those two:

```css
.panel {
    width: 400px;
    background: #2b2118;
}

.item {
    width: 48px;
    height: 48px;
}

#accept {
    width: 112px;
    height: 40px;
    background: #d9a93f;
    color: #2b1d0c;
}
```

Every element takes up a rectangle of space, whether it's text, an item, a button or a container. `width` sets how wide
that rectangle is, and `height` sets how tall it is. So the `.item` rule says ***"Find every element with the class
item. Make it 48 pixels wide and 48 pixels tall."*** We didn't give the panel a `height`, so it's tall enough to fit the
elements inside it. If you add more text to the panel, the panel gets taller by itself.

You can also use a percentage. `width: 50%` makes an element half as wide as the space inside its container. We'll keep
`400px` for now. [Set an element's size](layout/set-a-size.md) explains when to use pixels and when to use a percentage.

**You should see:** the panel is narrower than before. The emerald is three times as wide and three times as tall, so
it's easy to see the *10* on it. The button is smaller, and it's on the left side of the panel, with the word *Accept*
in the middle of the button. If you make the window wider again, the panel, the emerald and the
button all stay the same size.

| Before choosing sizes | Sizes of their own |
|:---:|:---:|
| <img src="img/introduction/bold-title.webp" alt="Feed the wolves is now bigger than the rest of the text, and its letters are thicker" width="380"> | <img src="img/introduction/own-sizes.webp" alt="The panel no longer reaches the right side of the window. The emerald is much bigger, with a clear 10 on it, and the Accept button is small, on the panel's left" width="380"> |

**If you don't:** check that each new line ends with a semicolon. If one is missing, CrystalGUI reads that line and the
next line as a single value. It can't use that value, so it skips both changes.

## Make room around elements

### 8. Add space inside the panel

Look at the left edge of the panel. The text, the emerald and the button touch it, so the panel looks cramped. Let's add
some space **inside** the panel, between its edges and the elements it holds.

Put `padding` under the `width` in the `.panel` rule:

```css
.panel {
    width: 400px;
    padding: 20px;
    background: #2b2118;
}
```

An element's **contents** are its text, or the elements inside it. **Padding** is the space between an element's edges
and its contents. Think of a parcel: padding is the bubble wrap between the cardboard and the present. `padding: 20px`
adds 20 pixels of space on all four sides. The panel's background fills that space too.

Padding is part of the `width` you chose, so the panel is still `400px` wide. With `20px` of padding on the left and
another `20px` on the right, there's `360px` left for the panel's contents.

**You should see:** brown space on all four sides, between the panel's edges and its contents. The panel is taller, but
it's still the same width.

| Without padding | `padding: 20px` |
|:---:|:---:|
| <img src="img/introduction/own-sizes.webp" alt="The panel no longer reaches the right side of the window. The emerald is much bigger, with a clear 10 on it, and the Accept button is small, on the panel's left" width="380"> | <img src="img/introduction/padding.webp" alt="Brown space between the panel's edges and everything in it" width="380"> |

**If you don't:** make sure `padding` is in the `.panel` rule, between its two curly brackets.

### 9. Draw a gold border

On a dark window, it's hard to see where the dark brown panel ends. A thin gold line around the panel will show players
its shape.

Give `.panel` a `border`, right under its `padding`:

```css
.panel {
    width: 400px;
    padding: 20px;
    border: 2px solid #c9a15a;
    background: #2b2118;
}
```

A **border** is a line around the outside of the padding. The value of `border` has three parts here, with a space
between each part:

- `2px` is how thick the line is.
- `solid` is the kind of line: one unbroken line. Here, *solid* isn't about whether you can see through the colour.
- `#c9a15a` is the line's colour, a gold hex colour.

The border is part of the panel's `width` too. It takes up another `2px` on the left and `2px` on the right, so there's
`356px` left for the panel's contents. [Add borders, round corners and outlines](styling/add-borders-and-corners.md) has
more kinds of line, and shows how to give each side of an element a different border.

**You should see:** a thin gold line all the way around the panel.

| Without a border | `border: 2px solid #c9a15a` |
|:---:|:---:|
| <img src="img/introduction/padding.webp" alt="Brown space between the panel's edges and everything in it" width="380"> | <img src="img/introduction/gold-border.webp" alt="A thin gold line around the panel" width="380"> |

**If you don't:** check the spaces between the three parts. If there's no space between two parts, like `2pxsolid`,
CrystalGUI can't use the value, so it doesn't draw the border.

### 10. Move the panel out of the corner

The panel is still pushed into the top-left corner of the window, right below the title bar. More padding won't help,
because padding only adds space inside the panel. We need space **outside** the panel.

That's what `margin` is for. Add one to `.panel`, after the `border`:

```css
.panel {
    width: 400px;
    padding: 20px;
    border: 2px solid #c9a15a;
    margin: 24px;
    background: #2b2118;
}
```

A **margin** is empty space outside an element's border. It keeps the element away from its container's edges and from
other elements. The element's background doesn't fill its margin.

Every element can have all four of these parts. Here they are, from the inside out:

```text
contents     the element's text, or the elements inside it
padding      space around the contents, filled by the background
border       a line around the padding
margin       empty space outside the border
```

Here are the same four parts on your panel, each in its own colour:

![The quest panel with its four parts coloured and labelled. The contents, which are the text, the emerald and the button, are in the middle. Padding goes around them, then the thin border, then the margin outside the border](img/introduction/four-parts.webp)

Padding and margin both add space. If you mix them up, look for the border line between them. **Padding is inside the
line, and margin is outside it.** [Add space around and between elements](layout/add-space.md) shows how to use a
different amount of padding or margin on each side.

**You should see:** there's now `24px` of space between the panel and the title bar above it, and `24px` between the
panel and the left edge of the window. You can see the window's background in that space.

| Without a margin | `margin: 24px` |
|:---:|:---:|
| <img src="img/introduction/gold-border.webp" alt="A thin gold line around the panel" width="380"> | <img src="img/introduction/margin.webp" alt="The panel has moved away from the title bar and the window's left edge" width="380"> |

**If you don't:** if the new space is inside the gold border, check that you added `margin`, not more `padding`.

### 11. Put the panel in the middle

The panel is out of the corner, but a quest would look better in the middle of its window. How much margin would that
take? It depends on the window's size, and players can change that. So let's ask CrystalGUI to work it out.

This time, don't add a line. Change the value of the panel's `margin` from `24px` to `auto`:

```css
.panel {
    width: 400px;
    padding: 20px;
    border: 2px solid #c9a15a;
    margin: auto;
    background: #2b2118;
}
```

The page fills the window, so there's empty space around the panel. `margin: auto` shares that space out, like four
springs pushing on the panel's sides. The left and right springs push equally, so the panel stops halfway across. The
top and bottom springs push equally too, so it stops halfway down.

**You should see:** the panel in the middle of the window, below the title bar. Make the window bigger, and the panel
moves to stay in the middle.

| `margin: 24px` | `margin: auto` |
|:---:|:---:|
| <img src="img/introduction/margin.webp" alt="The panel has moved away from the title bar and the window's left edge" width="380"> | <img src="img/introduction/centred-panel.webp" alt="The panel is in the middle of the window, with the same space on its left and right, and the same space above and below it" width="380"> |

**If you don't:** make sure there's only one `margin` line in the `.panel` rule. If there's a second one below it that
still says `24px`, CrystalGUI uses that one instead, so delete it.

Now the panel has room inside it, a border around it, and its own place in the middle of the window.

## Arrange elements in rows and columns

### 12. Add space between elements

There's plenty of space around the panel now, but the elements inside it are still close together. You could give each
element a margin, but then you'd have to keep all those margins the same. Instead, let's use one property on the panel
to add the same space between all of them.

That property is `gap`. In `.panel`, it goes between `margin` and `background`:

```css
.panel {
    width: 400px;
    padding: 20px;
    border: 2px solid #c9a15a;
    margin: auto;
    gap: 12px;
    background: #2b2118;
}
```

To see what `gap` does, go back to your map. `title`, `details` and `bottom` are directly inside the panel. The panel is
their **parent**, and they're the panel's **children**. The emerald, `words` and the button are children of `bottom`
instead. Your containers arrange their children in a **column**, one below another, unless your CSS changes that. `gap`
adds space **between** an element's children, but not between them and the element's edges.

Working out the size and position of every element is called **layout**. CrystalGUI does it again whenever a change
affects those sizes or positions. The rest of this section changes the layout of the elements in the panel.

**You should see:** there's now space between the title and the details, and between the details and the emerald. The
emerald, the words below it and the button still touch, because they're inside `bottom`, not directly inside the panel.
The panel is a little taller, and still in the middle.

| Without a gap | `gap: 12px` |
|:---:|:---:|
| <img src="img/introduction/centred-panel.webp" alt="The panel is in the middle of the window, with the same space on its left and right, and the same space above and below it" width="380"> | <img src="img/introduction/gap.webp" alt="Space between the title, the details and the emerald. The emerald, the text below it and the button still touch" width="380"> |

**If you don't:** check that `gap` is in the `.panel` rule, and that its value is `12px`, including the unit.

### 13. Put the reward beside the button

The reward is what players get for accepting the quest, so let's put it beside the **Accept** button. The emerald,
`words` and the button are all inside `bottom`, which still arranges its children in a column. If it uses a row instead,
they'll be side by side.

`bottom` doesn't have a rule yet. Add one **between** the `.panel` rule and the `.item` rule:

```css
.bottom {
    flex-direction: row;
}
```

`flex-direction` chooses the direction an element arranges its children in. `row` puts them side by side, from left to
right. `column` puts them one below another, and your containers use it unless your CSS chooses another direction.

Look at your map again. `bottom` arranges its three children in a row. One of them, `words`, is a container too, and it
still arranges *Reward* and *Emeralds* in a column. You can build almost any layout this way: put containers inside
other containers, and choose a row or a column for each container.

**You should see:** from left to right, the emerald, then *Reward* above *Emeralds*, then the **Accept** button. All
three still touch, and their tops are level.

| In a column | In a row |
|:---:|:---:|
| <img src="img/introduction/gap.webp" alt="Space between the title, the details and the emerald. The emerald, the text below it and the button still touch" width="380"> | <img src="img/introduction/row.webp" alt="The emerald, Reward above Emeralds, and the Accept button side by side, touching, with their tops level" width="380"> |

**If you don't:** check that the selector is `.bottom`, with a dot. Make sure the `.bottom` rule isn't inside another
rule's curly brackets.

### 14. Tidy up the row

Side by side is better, but the row still looks untidy. The emerald, the words and the button touch each other, their
tops are level instead of their middles, and all the empty space is on the right. Let's fix all three.

Add two lines to `.bottom`, after its `flex-direction`. Then add a rule for `words` **between** the `.item` rule and the
`#accept` rule:

```css
.bottom {
    flex-direction: row;
    align-items: center;
    gap: 12px;
}

.words {
    flex-grow: 1;
}
```

You already know `gap`. Here, it adds space between the three elements in the row. The other two properties work in
different directions:

- `align-items` works **across** the row, from top to bottom. It goes on the container. `center` puts each child halfway
  down the row.
- `flex-grow` works **along** the row, from left to right. It goes on the child that should get wider. With `1`, `words`
  grows until it fills the empty space, and that pushes the button to the right. The other children don't grow.

In a column, *along* means top to bottom, and *across* means left to right. That's all we need for this row.
[Arrange elements in rows and columns](layout/rows-and-columns.md) shows more ways to arrange rows and columns.

**You should see:** the emerald stays on the left, with *Reward* and *Emeralds* beside it. The button moves to the
right, and stops where the panel's padding starts. There's space between all three, and their middles are level.

| Still untidy | Tidied up |
|:---:|:---:|
| <img src="img/introduction/row.webp" alt="The emerald, Reward above Emeralds, and the Accept button side by side, touching, with their tops level" width="380"> | <img src="img/introduction/tidy-row.webp" alt="The emerald on the left, Reward and Emeralds beside it, and the Accept button on the right, with their middles level and space between them" width="380"> |

**If you don't:**

- **The button hasn't moved to the right:** check the spelling of `flex-grow`, and make sure it's in the `.words` rule.
- **Their tops are still level:** check `align-items` and `center` in the `.bottom` rule.

Look at the whole panel: the title comes first, the details are below it, and the reward and button share a tidy row.
That's your first full layout.

### 15. Frame the reward

The row is tidy, but ten emeralds should look like a prize. Let's put the whole row on a dark strip, then put a frame
around the emerald and a thin line around the button.

You've already used `padding`, `border` and `background` on the panel. Now you can use them on smaller elements, with
one new property: `border-radius`. Add these lines to the three rules you already have, but **don't save the file
yet:**

```css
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

#accept {
    width: 112px;
    height: 40px;
    border: 1px solid #ffe08a;
    border-radius: 8px;
    background: #d9a93f;
    color: #2b1d0c;
}
```

`border-radius` rounds an element's corners. A bigger number makes the corners rounder, and `0` makes them square. The
button's corners were already slightly round, and `8px` makes them a little rounder.

Before you save, look at the `.item` rule. It's still 48 pixels wide and tall, but now it has padding and a border.
**What do you think will happen to the emerald?** Make your guess, then save the file.

**You should see:** a dark strip behind the whole row, and a thin, light gold line around the button. The emerald has a
gold frame, and it's smaller than before.

**If you don't:** check that you added the lines to the rules you already had, between their curly brackets. If the
dark strip isn't there, look at the `.bottom` rule. For the emerald's frame, look at `.item`. For the line around the
button, look at `#accept`.

| Without frames | Framed |
|:---:|:---:|
| <img src="img/introduction/tidy-row.webp" alt="The emerald on the left, Reward and Emeralds beside it, and the Accept button on the right, with their middles level and space between them" width="380"> | <img src="img/introduction/framed-reward.webp" alt="The bottom row is now a dark strip. The emerald is in a gold frame, and the Accept button has a thin, light gold line around it" width="380"> |

So why is the emerald smaller? As you saw with the panel, padding and a border are part of an element's size. Across the
48 pixels, the border takes up `1px` on each side, and the padding takes up another `7px` on each side. That leaves
`32px` for the emerald. The same happens from top to bottom.

## Make your rules work together

### 16. Find out which rule wins

Remember the decorator, stuck at the front door with two pots of paint? *Cascading* is how CSS chooses when instructions
disagree. Your rules have all agreed so far, so let's make two of them disagree over the title's colour.

In `quest.css`, add a `color` above the `font-size` in the `.title` rule. Leave the `.title` rule above the `text` rule,
as shown here. **Don't save the file yet:**

```css
.title {
    color: #ffd257;
    font-size: 28px;
    font-weight: bold;
}

text {
    color: #b8a88f;
}
```

Now read both rules. The first rule says *"Find every element with the class title. Make its colour bright gold, make
its text size 28 pixels, and make its text bold."* The second rule says *"Find all the text, and make its colour light
brown."*

*Feed the wolves* is text, and it has the class `title`. Both rules choose it, but it can't be both colours. **Which
colour do you think it will be?** Does the first rule in the file win, or the last rule? Or does CSS choose in another
way? Make your guess, then save the file.

**You should see:** *Feed the wolves* turns bright gold, so the `.title` rule wins. *Bring 5 bones to the pack.*,
*Reward* and *Emeralds* stay light brown, because only the `text` rule chooses them.

**If you don't:** check that the selector is `.title`, with a dot and a lowercase `t`. The class has to match
`title.addClass("title")` in the Java.

| Before you save | After you save |
|:---:|:---:|
| <img src="img/introduction/framed-reward.webp" alt="The bottom row is now a dark strip. The emerald is in a gold frame, and the Accept button has a thin, light gold line around it" width="380"> | <img src="img/introduction/gold-title.webp" alt="Feed the wolves is bright gold, and the rest of the text on the panel is still light brown" width="380"> |

So why did the `.title` rule win, even though the `text` rule comes last? Think back to the wolves in step 4. A rule for
`text` is like an order for every wolf in the world. A rule for `.title` is like an order for only your pack. The order
for your pack beats the one for every wolf. An order for one wolf, by name, would beat both. In CSS, the more exact
selector is called **more specific**.

It's the same at the front door. *The front door* is more exact than *every door*, so the decorator should use the red
paint, even though the line about white paint comes last. Is that the colour you picked?

*Which selector is more specific?* is one of three questions CrystalGUI asks when rules disagree about the same property
on the same element. It asks the questions in this order, and stops as soon as one rule wins:

1. **Is only one of the rules yours?** CrystalGUI comes with its own rules, called **built-in styles**. They decide how
   elements look before you write any CSS. They make text `20px`, for example, and give buttons their colours. If a
   built-in style disagrees with one of your rules, yours wins, even when the built-in selector is more specific. That's
   how your title became `28px`, and how your button turned gold. Otherwise, a more specific built-in style could stop
   your change from working.
2. **Which selector is more specific?** An id beats a class, and a class beats a type. Both rules for the title's colour
   were yours, so this question chose the winner: `.title` beat `text`.
3. **Which rule comes last?** If both selectors are equally specific, the rule lower down in the file wins. It's like a
   decorator painting the same door twice: you only see the second colour. If both of these rules had used `text` as
   their selector, the title would have stayed light brown.

A *cascade* is a waterfall that drops from one ledge to the next. You can picture a disagreement falling the same way,
from one question to the next, until one question chooses the winner. **That's the *Cascading* in Cascading Style
Sheets.** Now you know what all three words mean.

When a rule loses, CrystalGUI only ignores the losing rule's value for the property they disagree about. That rule's
other properties still work, and you'll see an example in step 19.

These three questions settle every disagreement in this quest panel. Some stylesheets need more questions than these.
[Know which rule wins](styling/know-which-rule-wins.md) explains all of them.

### 17. Let the panel pass its colour down

The `text` rule colours **every** piece of text you make with `UIText` in your app. If you add more text outside the
quest panel later, that text will be light brown too. We want a text colour that's only for the quest panel. Luckily,
**a container can pass its text colour down to the elements inside it.**

Let's set the text colour on the panel instead. In `quest.css`, delete the whole `text` rule. Then add `color` as the
last line inside the `.panel` rule:

```css
.panel {
    width: 400px;
    padding: 20px;
    border: 2px solid #c9a15a;
    margin: auto;
    gap: 12px;
    background: #2b2118;
    color: #f4e9d8;
}
```

The panel has no text of its own, but `color` gives it a text colour to pass down to its children. `details` gets that
cream colour directly from the panel. `bottom` gets the colour from the panel too, then passes it to `words`. `words`
passes it on to *Reward* and *Emeralds*. This is called **inheriting**.

**You should see:** *Bring 5 bones to the pack.*, *Reward* and *Emeralds* turn cream, even though none of your rules
gives those three elements a colour now. The title stays gold, because the `.title` rule still gives it a colour. The
word *Accept* stays dark brown.

| Coloured by the `text` rule | Inherited from the panel |
|:---:|:---:|
| <img src="img/introduction/gold-title.webp" alt="Feed the wolves is bright gold, and the rest of the text on the panel is still light brown" width="380"> | <img src="img/introduction/cream-text.webp" alt="Bring 5 bones to the pack, Reward and Emeralds are cream. The title is still gold" width="380"> |

**If you don't:** if those three pieces of text are still light brown, make sure you deleted the whole `text` rule. That
rule gives them their own colour, so they don't inherit the panel's colour.

You've seen an element inherit a colour. Here's when that happens. **An element only inherits a colour when no rule
gives it a colour of its own.** The `.title` rule gives the title its own colour, so the title doesn't inherit the
panel's colour. Your `#accept` rule gives the button its own text colour too. The word *Accept* inherits its colour from
the button, so it's dark brown instead of cream.

Elements can only inherit some properties. They can inherit `color`, but not `padding` or `border`. If borders were
inherited, every element in your panel would have a gold line around it.

`font-size` might surprise you. Elements can inherit it, but the built-in styles already give every element its own
`font-size`. That means no element inherits the panel's. To change the size of some text, set `font-size` on the text
itself, as you did in the `.title` rule. That's enough about inheriting for now.
[Know which rule wins](styling/know-which-rule-wins.md) explains inheriting in more detail.

### 18. Make the prize stand out

Inheriting made three pieces of text cream at once, but they don't all do the same job. *Reward* is only a label, so it
can be small and quiet. *Emeralds* is the prize, so let's make it green, like the emerald. The word *Accept* should be
bold, because pressing that button is the next thing players do.

Add the two new rules **between** the `.words` rule and the `#accept` rule. Then add `font-weight` as the last line in
`#accept`. **Don't save the file yet:**

```css
.reward-label {
    color: #b8a88f;
    font-size: 14px;
}

.item-name {
    color: #7be08a;
}

#accept {
    width: 112px;
    height: 40px;
    border: 1px solid #ffe08a;
    border-radius: 8px;
    background: #d9a93f;
    color: #2b1d0c;
    font-weight: bold;
}
```

The panel still passes its cream colour down. **So why will *Emeralds* turn green instead?** The last step has
everything you need to explain it. When you have your answer, save the file.

**You should see:** *Emeralds* is green. *Reward* is smaller than *Emeralds*, and light brown. The word *Accept* has
thicker letters.

**If you don't:** compare the selectors with your map. `.reward-label` and `.item-name` both need a dot in front, and a
hyphen between their two words.

| Before you save | After you save |
|:---:|:---:|
| <img src="img/introduction/cream-text.webp" alt="Bring 5 bones to the pack, Reward and Emeralds are cream. The title is still gold" width="380"> | <img src="img/introduction/reward-words.webp" alt="Reward is small and light brown, Emeralds is green, and the word Accept is bold" width="380"> |

*Emeralds* is green because it has a colour of its own now, so it doesn't inherit the panel's cream. The same is true of
*Reward*. But the word *Accept* **did** inherit something: elements can inherit `font-weight`, so the button passed
`bold` down to the word, as it already did with its text colour.

## Bring the quest panel to life

### 19. Make the button react to the mouse

Your panel looks good, but it doesn't react to players yet. Point at **Accept**, and its gold doesn't change. The
built-in styles *do* have another background colour for when you point at a button. But, as you saw in step 16, your
rules beat the built-in styles. Your `#accept` rule beats **all** the built-in background colours for buttons, including
that one.

So let's choose our own colour. Remember the porch light, which only stays on while it's dark? The lighter gold should
only show **while the mouse is over the button**. Put this rule at the very end of `quest.css`:

```css
#accept:hover {
    background: #f0c865;
}
```

There's a new part after the id, so let's read this one together: ***"Find the element with the id accept, but only
while the mouse is over it, and make its background a lighter gold."***

`:hover` is the state that means *while the mouse is over it*. A colon comes before the name of every state. `:hover` is
about the element chosen by `#accept`, so don't put a space between `#accept` and `:hover`.

While the mouse is over the button, the selectors `#accept` and `#accept:hover` both choose the button. You can work out
which rule wins. `#accept:hover` has an id **and** a state, so it's more specific, and its lighter gold wins. The two
rules only disagree about `background`, so the button still gets its size, border, corners, text colour and bold text
from the `#accept` rule.

**You should see:** the button turns a lighter gold while you point at it. When you stop pointing at it, the darker gold
comes back. Like the porch light, the button doesn't need another instruction to change back. The `#accept:hover` rule
stops counting, and your `#accept` rule is still there.

| Mouse away from the button | Mouse over the button |
|:---:|:---:|
| <img src="img/introduction/button-not-hovered.webp" alt="The bottom row, with a gold Accept button" width="380"> | <img src="img/introduction/button-hovered.webp" alt="The same row, with a lighter gold Accept button" width="380"> |

**If you don't:**

- **The log has a message that starts with `Dropping the rule for '#accept`:** check the spelling of `hover`.
  CrystalGUI doesn't know the state you typed, so it ignores that rule. Your other rules still work.
- **There's no message like that:** check that there isn't a space in `#accept:hover`. With a space before `:hover`, the
  selector looks for elements *inside* the button that the mouse is over.

### 20. Make the change smooth

The gold changes all at once, like a light being switched on. Some lights have a dimmer, so they can get brighter or
darker little by little. Let's do the same with the button's gold.

A gradual change like that is called a **transition**. Add one as the last line in the `#accept` rule, not in
`#accept:hover`:

```css
#accept {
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

The value has three parts, with a space between each part:

- `background` is the property that should change gradually.
- `0.2s` is how long the change takes. `s` is the unit for seconds, so this is a fifth of a second. Keep the `0` before
  the decimal point, because CrystalGUI can't use `.2s`.
- `ease-out` is how the speed changes along the way. It starts fast, then slows down, like a ball rolling to a stop.
  This part is called the **easing**.

To make the change easier to see, change `0.2s` to `1s` for now, and save. Point at **Accept**, and keep the
mouse there until the gold stops changing. **When you move the mouse away, will the gold change back gradually, or all
at once?** Make your guess, then move the mouse away.

**You should see:** the gold takes one second to get lighter, quickly at first, then more slowly. When you move the
mouse away, the gold takes one second to change back in the same way.

**If you don't:**

- **The gold still changes all at once:** check that `transition` is in the `#accept` rule, and that you spelled
  `background` correctly. CrystalGUI doesn't check that name, so the log won't mention a mistake in it.
- **The log says `Expected a duration like '200ms' or '0.3s'`:** check that the time comes straight after `background`,
  and that there's no space between its number and `s`.

In this clip, the mouse moves onto both **Accept** buttons at the same moment, stays there, then moves away. The top
button has no transition. The bottom one has yours, with `1s`:

<img src="img/introduction/button-transition.webp" alt="A clip of the bottom row, twice. Without a transition, the Accept button turns lighter gold as soon as the mouse reaches it, and changes back as soon as the mouse leaves. With transition: background 1s ease-out, it changes gradually both ways" width="380">

So why is it gradual in both directions? When a style changes, CrystalGUI uses the `transition` that the element has
**after** the change. The `#accept` rule chooses the button whether the mouse is over it or not, so the button always
has the transition. If you'd put it in `#accept:hover` instead, the button would lose it when the mouse left, and the
gold would change back all at once.

A button feels better when it reacts quickly, so change `1s` back to `0.2s`, and save. Point at the button again. The
change is quicker now, but it's still smooth. That's all we need to know about transitions for now. The
[`transition` entry](reference/effects-and-movement.md#transition) lists every kind of easing, and
[Animate a style change](styling/animate-a-style-change.md) has more about using transitions.

### 21. Show when the button is pressed

When you press a real button, you can feel it move. Players can't feel **Accept** move, so let's make its gold darker
while they press it.

The state for that is `:active`. It starts when a player presses the element, and stops when they let go. Here's the new
rule, but **don't add it yet:**

```css
#accept:active {
    background: #b8862b;
}
```

To press **Accept** with the mouse, you have to point at it first. So when you press it, the button has **two states at
once**. `#accept:hover` says its background should be a lighter gold, and `#accept:active` says it should be a darker
gold. **If we want the darker gold, should the new rule go above `#accept:hover` or below it?** Use the three questions
from step 16 to decide.

Both rules are yours, so the first question doesn't choose a winner. Each selector has one id and one state, so neither
is more specific, and the second question doesn't either. That leaves the third question: the rule lower down in the
file wins. So add the new rule **below** `#accept:hover`, then save the file.

**You should see:** the gold gets darker while you hold the left mouse button down on **Accept**. If the mouse is still
over the button when you let go, the lighter gold comes back. Both changes are smooth, even though you didn't add
another transition. The one on `#accept` works whenever the button's background changes, whichever rule changes it.

| Mouse over the button | While you press the button |
|:---:|:---:|
| <img src="img/introduction/button-hovered.webp" alt="The bottom row, with a lighter gold Accept button" width="380"> | <img src="img/introduction/button-pressed.webp" alt="The same row, with a darker gold Accept button" width="380"> |

**If you don't:** check that `#accept:active` is below `#accept:hover` in `quest.css`. If it's above, the lighter gold
wins while you press the button.

### 22. Help players who use the keyboard

Some players use the keyboard instead of the mouse. They press **Tab** to move to a button, then **Space** or **Enter**
to press it. They aren't pointing at anything, so they need another way to see which button they've reached.

CrystalGUI already helps them. Click an empty part of the *Wolf quest* window, so that window gets your key presses.
Then press **Tab** until a line appears along the inside of **Accept**'s edges. The line comes from the built-in styles,
so it doesn't match your panel. Let's replace it with one that does. Add this rule at the end of `quest.css`:

```css
#accept:focus-visible {
    outline: 2px solid #f4e9d8;
    outline-offset: 2px;
}
```

The element that gets the player's key presses has **focus**, so once you reach **Accept** with **Tab**, it has focus.
`:focus-visible` is the state that means *it has focus, and the player needs to see that*. Clicking a button gives it
focus too, but it doesn't start this state, because you already know where you clicked.

An **outline** is a line around an element, like a border, but it doesn't take up any space. That's why nothing moves
when the outline appears. Its value has the same three parts as a border: how thick the line is, what kind it is and its
colour. `outline-offset` moves the outline away from the button's edges. With `2px`, there's a small gap between the
button and the outline. The built-in styles use `-2px`, which puts the outline inside the button.

**You should see:** a cream outline around **Accept**, with a small gap between them. If clicking the window made the
outline disappear, press **Tab** until it comes back. Now hold **Space** or **Enter**. The gold gets darker, because
holding either key starts the button's `:active` state too. Let go, and the gold changes back.

| The built-in outline | Your outline |
|:---:|:---:|
| <img src="img/introduction/button-built-in-outline.webp" alt="The bottom row, with a line inside the edges of the Accept button" width="380"> | <img src="img/introduction/button-outline.webp" alt="The same row. A cream outline goes around the Accept button, with a small gap between them" width="380"> |

**If you don't:**

- **Pressing Tab doesn't show any line:** click an empty part of the *Wolf quest* window again, then keep pressing
  **Tab**.
- **You still see the built-in line:** check the spelling of `:focus-visible`, including its hyphen. If it's wrong, the
  log has a message that starts with `Dropping the rule for '#accept`.

### 23. Point at one element, change another

So far, the element with the state has always been the one that changes. They can be different elements too. Let's make
the emerald's frame light up when a player points **anywhere on the dark strip**, so the reward stands out.

Add one more rule at the end of `quest.css`:

```css
.bottom:hover .item {
    border: 1px solid #ffe08a;
    background: #5a4430;
}
```

This selector has two halves, with a space between them. `.bottom:hover` chooses the element with the **state**, and
`.item` chooses the element that **changes**. The space means *inside*. So the rule says ***"While the mouse is over an
element with the class bottom, find every element inside it with the class item. Give each one a light gold border, and
a lighter brown background."***

Check the spaces carefully. There's no space before `:hover`, because the strip is the element with the state. There's a
space before `.item`, because the emerald is inside the strip.
[Choose what a rule styles](styling/choose-what-to-style.md) shows more ways to combine selectors.

When the mouse is over an element, it's also over every container that the element is inside. So the frame lights up
even when you point at *Reward*, *Emeralds* or the **Accept** button, because they're all inside the strip.

**You should see:** the emerald's frame gets brighter, and the brown inside it gets lighter, while you point anywhere on
the strip. Both change all at once. Only the button has a `transition`, and elements don't inherit it.

| Mouse away from the strip | Mouse over the strip |
|:---:|:---:|
| <img src="img/introduction/strip-not-hovered.webp" alt="The bottom row, with a gold frame around the emerald" width="380"> | <img src="img/introduction/strip-hovered.webp" alt="The same row. The emerald's frame is brighter, and the brown inside it is lighter" width="380"> |

**If you don't:** check the spaces in `.bottom:hover .item`. There has to be one before `.item`, but not before
`:hover`.

You can add a state to any type, class or id, such as `slider:hover` or `.title:hover`. Here are the three states you've
used, and two more:

| State | When an element has it |
|---|---|
| `:hover` | the mouse is over the element, or over an element inside it |
| `:active` | a player is pressing the element, with the mouse, **Space** or **Enter** |
| `:focus-visible` | the element has focus, and the player needs to see that. A button has this state when players reach it with **Tab**, and a text box has it whenever it has focus |
| `:checked` | the element is turned on, like a switch, or ticked, like a checkbox |
| `:disabled` | players can't use the element at the moment |

Your panel doesn't need the last two, but here's how they look with the built-in styles. Your own rules can change
that, in the same way that `#accept:hover` changed the button:

| Selector | Without the state | With the state |
|---|:---:|:---:|
| `switch:checked` | ![A switch that's turned off, with its round handle on the left](img/introduction/switch.webp) | ![The same switch turned on, with its round handle on the right](img/introduction/switch-on.webp) |
| `button:disabled` | ![A dark grey button that says Accept](img/introduction/button.webp) | ![The same button while players can't use it](img/introduction/button-disabled.webp) |

It's the same as the house. **Java decides when a button is disabled**, with a line such as `accept.setEnabled(false)`.
**CSS decides how a disabled button looks.**
[Style hovered, checked and disabled elements](styling/style-hover-and-other-states.md) covers all the states.

Point at your panel, press its button, and try it with the keyboard. It reacts every time, and you didn't change any
Java.

## Finish the quest panel

### 24. Round the panel, and learn what to check

The strip, the emerald's frame and the button all have round corners, so the panel's sharp corners look out of place.
This last step fixes them. It also shows you what to check when a CSS change doesn't show up, so you'll know what to do
when you make your own panel.

You met `border-radius` in step 15. Add it to `.panel`, between `border` and `margin`:

```css
.panel {
    width: 400px;
    padding: 20px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    margin: auto;
    gap: 12px;
    background: #2b2118;
    color: #f4e9d8;
}
```

The panel is the biggest rectangle, so we've given it the biggest number, `14px`. That makes its corners the roundest.

**You should see:** round corners on both the panel's gold border and its brown background. There's also a new
`CrystalGUI hot reload: wolfquest:ui/styles/quest.css` message in the game's log. It means CrystalGUI has read
`quest.css` again.

| Square corners | `border-radius: 14px` |
|:---:|:---:|
| <img src="img/introduction/reward-words.webp" alt="Reward is small and light brown, Emeralds is green, and the word Accept is bold" width="380"> | <img src="img/introduction/after-css.webp" alt="The finished quest panel in the middle of the window. It has a bold gold title, a dark strip with a framed emerald marked 10, Reward above Emeralds, and a gold Accept button" width="380"> |

**If you don't:** work through these checks, from top to bottom, until you find the problem. They work for any CSS
change that doesn't show up, so come back to this table whenever you need it:

| Check | What to look for |
|---|---|
| **1. Did CrystalGUI read the stylesheet?** | Save the stylesheet, then look for a new `CrystalGUI hot reload: wolfquest:ui/styles/quest.css` message in the log. For a different stylesheet, the message shows that file instead. If there's no new message, check that you saved the right file. If you did, restart the game. |
| **2. Is the property's name right?** | If you type `boarder-radius` by mistake, the log says `Unknown style property 'boarder-radius' — skipping declaration`. Property names use lowercase letters, with a hyphen between each word. |
| **3. Can CrystalGUI use the value?** | If it can't, look for a log message that starts with `Stylesheet declaration` and ends with `failed to parse — skipping`. The message shows the property and its value. If you set all four sides with one property, such as `padding`, the message can name only one side, such as `padding-top`. Check for a missing unit, such as `px`. Some properties have a different message, such as one that starts with `Unparseable 'border' value`. |
| **4. Does the rule choose the right element?** | Check for the dot before a class, the hash before an id, or the colon before a state. The class or id has to match the Java exactly, including capital letters. If it doesn't match any elements, the log won't mention it, because that isn't an error. If you misspell a state, a log message starts with `Dropping the rule for`. |
| **5. Does another rule win?** | Look for another rule that changes the same property on the same element. Then use the three questions from step 16. |
| **6. Are the curly brackets and semicolons right?** | Each rule needs one `{` and one `}`, and each value needs a semicolon after it. |

For other problems, try [When styles go wrong](styling/when-it-goes-wrong.md).

Your quest panel is finished! The Java is the same as it was in step 1. Every change since then came from your CSS.

## Try it yourself

Near the start, we said that when you change the CSS, the same house can look completely different. Now you can do that
yourself. Here's your quest panel in three new designs:

| Frozen | Royal | Nether |
|:---:|:---:|:---:|
| <img src="img/introduction/design-frozen.webp" alt="The quest panel in pale blue, with a thin blue line around the outside" width="250"> | <img src="img/introduction/design-royal.webp" alt="The quest panel in purple and gold, with the title and details in the middle" width="250"> | <img src="img/introduction/design-nether.webp" alt="A narrow, dark red quest panel, with everything in one column" width="250"> |
| New colours, sizes and shapes | The title and details move to the middle | Almost everything moves |

**It's still the same house.** Each design uses the Java you already have and your finished `quest.css`, with new rules
at the end. This time, you don't get those rules. You get pictures, goals and colours, and **you work out the CSS
yourself**. Everything you need was in the 24 steps.

Each design is harder than the one before. You can make one, two or all three.

### How the challenge works

Keep the rules you already have. At the very end of `quest.css`, add a comment with the name of the design, such as
`/* Frozen */`. All your new rules go below that comment.

Your new rules can use selectors you've already used. None of the designs needs this rule, but imagine adding it at the
end:

```css
.panel {
    border-radius: 0;
}
```

There'd be two `.panel` rules, and they'd disagree about `border-radius`. They're equally specific, so the lower one
would win, and the panel would have square corners. **But that's all they'd disagree about.** The panel would still get
its width, padding and everything else from the first rule. So in your new rules, **you only write the properties you
want to add or change**.

These goals are the same for every design:

- **Accept** gets lighter while you point at it, and darker while you press it. Both changes are smooth.
- When you reach **Accept** with **Tab**, there's a line around it, with a small gap between the line and the button.
- When you point anywhere on the strip, the emerald's frame lights up. **Accept** is inside the strip, so the frame
  lights up when you point at the button too.
- *Emeralds* stays the same green.

Here's how to work on a design:

- **Start with one goal, and save after each change**, so you can see what that change did.
- **Choose sizes that look right to you.** They don't have to be exactly the same as in the pictures, and your rules
  don't have to be the same as the answer's. If your panel meets the goals, you've done it.
- **If you get stuck, open the hint that matches your problem.** The first four hints are for every design, and each
  design has its own hints too. They tell you which steps can help, without showing you the CSS. The answers are hidden
  as well. If you use one, put its rules below your comment, in place of your own.
- **Before you start another design, delete the comment and all the rules below it, then save.** That brings back your
  panel from step 24, so the two designs don't get mixed together. If you want to keep the first design, copy its rules
  somewhere else before you delete them.

### Hints for every design

<details>
<summary>Hint: Accept gets lighter when I point at it, but it doesn't turn the right colour when I press it</summary>

Does your design have its own rule for pressing **Accept**? If it does, check step 21 to see where in the file that
rule has to go.

If it doesn't, the old `#accept:active` rule from step 21 is still the only rule for pressing the button. When you press
**Accept** with the mouse, that old rule and your new `#accept:hover` rule both count. Use the three questions from step
16 to work out which one wins. When you hold **Space** or **Enter** instead, and the mouse isn't over the button, your
`#accept:hover` rule doesn't count. That's why you see the old dark gold.

</details>

<details>
<summary>Hint: the emerald's frame goes back to its old colours when I point at the strip</summary>

The rule from step 23 is still there, and it disagrees with your new `.item` rule. Your rule is lower down, but that's
only the **third** question in step 16. Ask the second question first. Which selector could you use for the new colours,
so that your rule isn't less specific than the old one?

</details>

<details>
<summary>Hint: the emerald changes size when I point at the strip</summary>

In step 15, the frame's border and padding left less space for the emerald. Look at the rule for the frame and the rule
that lights it up. Is the border the same thickness in both?

</details>

<details>
<summary>Hint: I don't know how to make the emerald's frame a circle</summary>

In step 15, you made the frame's corners round. A bigger number makes them rounder, so keep trying bigger numbers until
the frame has no straight sides left. How does the first number that works compare with the frame's width?

You can make the left and right ends of a wide element round in the same way. This time, compare the number with the
element's **height**.

</details>

### Frozen

Let's turn the wood to ice. The elements stay in the same order, but they get new colours, sizes and shapes.

<img src="img/introduction/design-frozen.webp" alt="The Frozen design. The panel is pale blue, with very round corners, a thick, almost white border and a thin blue line around the outside. The strip is even paler, with round ends. It holds the emerald in a dark blue circle, and a blue Accept button with round ends" width="520">

**Your goals:**

- The panel is pale blue, with much rounder corners and a thicker, almost white border.
- A thin blue line goes all the way around the outside of the panel. There's a small gap between the line and the
  panel's border, and you can see the window's background in that gap.
- The title is dark blue, and *Bring 5 bones to the pack.* is a little smaller than before.
- The strip is even paler than the panel, and its left and right ends are round.
- The emerald is in a dark blue circle.
- **Accept** is blue with white text. Its left and right ends are round too.

| Pointing at Accept | Pressing Accept | After reaching Accept with Tab |
|:---:|:---:|:---:|
| <img src="img/introduction/design-frozen-hovered.webp" alt="The strip with a lighter blue Accept button. The emerald's circle is a lighter blue too, and its border is almost white" width="250"> | <img src="img/introduction/design-frozen-pressed.webp" alt="The strip with a darker blue Accept button. The emerald's circle is still lit up" width="250"> | <img src="img/introduction/design-frozen-focused.webp" alt="The strip with a dark blue line around the Accept button, and a small gap between them" width="250"> |

You can't read a hex colour from a picture, so here are your pots of paint:

| What to paint | Its usual colours | Its colours during a state |
|---|---|---|
| The panel | `#c9e7f5`, with a `#f6fcff` border | |
| The line around the panel | `#69c3ea` | |
| The title | `#0d4668` | |
| *Bring 5 bones to the pack.* | `#2f6685` | |
| *Reward* | `#4a7f9b` | |
| The strip | `#eaf7fd`, with a `#f6fcff` border | |
| The emerald's circle | `#0d4668`, with a `#69c3ea` border | while you point at the strip, `#1a6a98`, with a `#f6fcff` border |
| **Accept** | `#1a7fb4`, with a border in the same colour and `#ffffff` text | while you point at it, `#36a3da`. While you press it, `#12668f`. When you reach it with **Tab**, the line around it is `#0d4668` |

<details>
<summary>Hint: there's no gap between the panel and the blue line</summary>

A border can't have a gap like that, because it goes right around the padding. In step 22, you drew a different kind of
line around **Accept**, with a gap. That line only showed during a state. Which part of the rule's selector said so?
Could you use the same kind of line in a rule for the panel, without that part?

</details>

<details>
<summary>The Frozen answer</summary>

Put these rules below your `/* Frozen */` comment:

```css
.title {
    color: #0d4668;
}

.panel {
    width: 404px;
    padding: 24px;
    border: 4px solid #f6fcff;
    border-radius: 26px;
    gap: 10px;
    background: #c9e7f5;
    color: #2f6685;
    outline: 2px solid #69c3ea;
    outline-offset: 3px;
}

.details {
    font-size: 18px;
}

.bottom {
    padding: 6px;
    border: 1px solid #f6fcff;
    border-radius: 30px;
    background: #eaf7fd;
}

.item {
    padding: 8px;
    border: 2px solid #69c3ea;
    border-radius: 24px;
    background: #0d4668;
}

.reward-label {
    color: #4a7f9b;
}

#accept {
    width: 104px;
    border: 1px solid #1a7fb4;
    border-radius: 20px;
    background: #1a7fb4;
    color: #ffffff;
}

#accept:hover {
    background: #36a3da;
}

#accept:active {
    background: #12668f;
}

#accept:focus-visible {
    outline: 2px solid #0d4668;
}

.bottom:hover .item {
    border: 2px solid #f6fcff;
    background: #1a6a98;
}
```

- **The line around the panel is an outline.** There's no state in the selector `.panel`, so the outline is always
  there. `outline-offset: 3px` makes the gap.
- **The circle's `border-radius` is half its width.** The frame is still `48px` wide and tall, so with `24px` the curves
  of its corners meet, and it has no straight sides. The same works for ends. **Accept** is still `40px` tall, so it
  needs `20px`. For the strip, `30px` is about half its height.
- **The details inherit their colour from the panel,** as they did in step 17. You could put that colour in the
  `.details` rule instead.
- **`#accept:active` is below `#accept:hover`.** They're equally specific, so the lower one wins while you press the
  button with the mouse, as it did in step 21. Without a new `#accept:active` rule, your new `#accept:hover` rule would
  win.
- **`.bottom:hover .item` is more specific than `.item`.** Without a new `.bottom:hover .item` rule, the old one would
  bring back the gold border and the brown background while you point at the strip. Both of the new borders are `2px`,
  so the emerald doesn't change size.
- **The gap between Accept and its line is still the `2px` from step 22,** because no other rule changes it. **Accept**
  still changes smoothly too, because the `transition` from step 20 is still there.

**You should see:** the Frozen design from the pictures. Point at **Accept**, and both the button and the emerald's
circle get lighter. Press the button, and it gets darker. Now point at *Emeralds*. Only the circle is lit up this time,
because the mouse is over the strip, but not the button. Move the mouse away, then press **Tab** until the dark blue
line appears around **Accept**.

**If you don't:** check whether any of your own Frozen rules are still in `quest.css`, above or below the answer. They
can still change the panel, so delete them.

</details>

### Royal

A royal quest needs purple and gold, with an extra gold line like the ones on fancy certificates. This time, you'll also
move the title and the details to the middle. Watch what that does to the strip.

<img src="img/introduction/design-royal.webp" alt="The Royal design. The panel is deep purple, with a gold border and a thinner gold line inside it. The gold title and the pale details are in the middle. Below them, a wide strip holds the emerald in a purple circle with a gold border, and a small gold Accept button" width="520">

**Your goals:**

- The panel is deep purple, with almost square corners and a slightly thicker gold border.
- A thinner gold line goes all the way around the **inside** of the panel's border, with a gap between them.
- The title is gold and a little bigger than before. *Bring 5 bones to the pack.* is a little smaller. Both are halfway
  across the panel.
- The strip is very dark purple, with a thin gold border and almost square corners. It still fills the width inside the
  panel's padding.
- The emerald is in a purple circle with a gold border. The circle is a little bigger than the old frame.
- **Accept** is gold with dark purple text. It's a little smaller than before, with almost square corners.

| Pointing at Accept | Pressing Accept | After reaching Accept with Tab |
|:---:|:---:|:---:|
| <img src="img/introduction/design-royal-hovered.webp" alt="The strip with a lighter gold Accept button. The emerald's circle is a lighter purple, with a pale gold border" width="250"> | <img src="img/introduction/design-royal-pressed.webp" alt="The strip with a darker gold Accept button. The emerald's circle is still lit up" width="250"> | <img src="img/introduction/design-royal-focused.webp" alt="The strip with a thin, pale gold line around the Accept button, and a small gap between them" width="250"> |

Royal needs these colours:

| What to paint | Its usual colours | Its colours during a state |
|---|---|---|
| The panel | `#21103f`, with a `#cfa54a` border | |
| The line inside the border | `#cfa54a` | |
| The title | `#f3d27a` | |
| *Bring 5 bones to the pack.* | `#e9dcc0` | |
| *Reward* | `#b59a62` | |
| The strip | `#150927`, with a `#a8843d` border | |
| The emerald's circle | `#3d2470`, with a `#cfa54a` border | while you point at the strip, `#573894`, with a `#fff0bd` border |
| **Accept** | `#d8ae4f`, with a `#fff0bd` border and `#24113f` text | while you point at it, `#f3d27a`. While you press it, `#a9832f`. When you reach it with **Tab**, the line around it is `#fff0bd` |

<details>
<summary>Hint: I don't know how to put the title and the details in the middle</summary>

Start with the map in step 1. Which container are the title and the details directly inside? That container arranges its
children in a column. In step 14, you used a property that works **across** a row, from top to bottom. The end of that
step says which direction *across* is in a column.

</details>

<details>
<summary>Hint: the title and the details are in the middle, but the strip is narrower</summary>

When a container puts its children in the middle like this, a child without a `width` is only as wide as it needs to be.
Step 7 has a percentage that makes an element **half** as wide as the space inside its container. Which percentage would
make the strip fill that space?

</details>

<details>
<summary>Hint: the extra gold line is outside the panel</summary>

In step 22, the built-in styles drew a line inside **Accept**, and you moved your own line outside it. Compare the two
`outline-offset` values. What's different about the built-in one?

</details>

<details>
<summary>The Royal answer</summary>

Put these rules below your `/* Royal */` comment:

```css
.title {
    color: #f3d27a;
    font-size: 30px;
}

.panel {
    width: 416px;
    padding: 28px;
    border: 3px solid #cfa54a;
    border-radius: 4px;
    gap: 14px;
    align-items: center;
    background: #21103f;
    color: #e9dcc0;
    outline: 1px solid #cfa54a;
    outline-offset: -12px;
}

.details {
    font-size: 18px;
}

.bottom {
    width: 100%;
    gap: 14px;
    padding: 12px;
    border: 1px solid #a8843d;
    border-radius: 2px;
    background: #150927;
}

.item {
    width: 52px;
    height: 52px;
    padding: 8px;
    border: 2px solid #cfa54a;
    border-radius: 26px;
    background: #3d2470;
}

.reward-label {
    color: #b59a62;
}

#accept {
    width: 92px;
    height: 34px;
    border: 1px solid #fff0bd;
    border-radius: 2px;
    background: #d8ae4f;
    color: #24113f;
}

#accept:hover {
    background: #f3d27a;
}

#accept:active {
    background: #a9832f;
}

#accept:focus-visible {
    outline: 1px solid #fff0bd;
}

.bottom:hover .item {
    border: 2px solid #fff0bd;
    background: #573894;
}
```

- **`align-items: center` puts the panel's children in the middle.** The panel is a column, so *across* means left to
  right. Its children are the title, the details and the strip.
- **`width: 100%` makes the strip wide again.** Without it, the strip would only be as wide as it needs to be for the
  emerald, the words and **Accept**, with the gaps, padding and border. With it, the strip fills the width inside the
  panel's padding. `words` grows to fill the empty space, so **Accept** goes back to the strip's right side.
- **A negative `outline-offset` moves the outline inwards.** `-12px` moves it far enough in to leave a gap between it
  and the border. An outline doesn't take up any space, so nothing else moves.
- **The circle is `52px` wide and tall, and its `border-radius` is half of that.** Its border is `2px` thick in both the
  `.item` rule and the `.bottom:hover .item` rule, so the emerald stays the same size when the circle lights up.
- **Each state still needs its own colours.** `#accept:active` goes below `#accept:hover`, so it wins while you press
  **Accept** with the mouse. The new `.bottom:hover .item` rule replaces the old one, which would turn the inside of the
  circle brown while you point at the strip.

**You should see:** a purple and gold panel with a second gold line inside its border. The title and the details are in
the middle, and the strip fills the width inside the panel's padding. Hold the left mouse button down on **Accept**, and
its gold gets darker. Let go with the mouse still over it, and the gold smoothly gets lighter. When you reach **Accept**
with **Tab**, there's a thin, pale gold line around it.

**If you don't:** if you can still see part of another design, delete that design's rules from `quest.css`. If the strip
is still narrow, check that `width: 100%` is in this `.bottom` rule.

</details>

### Nether

This is the biggest change of the three. You'll arrange the elements in one column, from the title down to **Accept**.
The strip seems to vanish too, but **it's still there. Point at the strip, and the emerald's frame still lights up.**

<img src="img/introduction/design-nether.webp" alt="The Nether design. The narrow panel is very dark red, with a dark orange border. In the middle, from top to bottom, are the light orange title, the details, the emerald in a circle with an orange border, Reward, Emeralds and a wide orange Accept button. You can't see the strip" width="520">

**Your goals:**

- The panel is very dark red, with a dark orange border. It's much narrower than before.
- The title and *Bring 5 bones to the pack.* are both smaller than before.
- From top to bottom, the order is the title, the details, the emerald, *Reward*, *Emeralds*, then **Accept**. Each of
  them is halfway across the panel.
- You can't see the strip. When you point at the space beside the emerald, the emerald's circle still lights up.
- The emerald's circle is very dark red, with an orange border. It's a little bigger than the old frame.
- **Accept** is orange with almost white text. It's nearly as wide as the space inside the panel's padding.

| Pointing at Accept | Pressing Accept | After reaching Accept with Tab |
|:---:|:---:|:---:|
| <img src="img/introduction/design-nether-hovered.webp" alt="The emerald, the words and the Accept button. The button is a lighter orange. The emerald's circle is a lighter red, with a light orange border" width="250"> | <img src="img/introduction/design-nether-pressed.webp" alt="The same part of the panel with a darker orange Accept button. The emerald's circle is still lit up" width="250"> | <img src="img/introduction/design-nether-focused.webp" alt="The same part of the panel with a light orange line around the Accept button, and a small gap between them" width="250"> |

There's no colour for the strip this time. Working out how to hide it is part of the challenge:

| What to paint | Its usual colours | Its colours during a state |
|---|---|---|
| The panel | `#1f0c0b`, with a `#8f3518` border | |
| The title | `#ffb066` | |
| *Bring 5 bones to the pack.* | `#d8b5a3` | |
| *Reward* | `#a8745f` | |
| The emerald's circle | `#3a1410`, with a `#e0672f` border | while you point at the strip, `#572016`, with a `#ffb066` border |
| **Accept** | `#c74a1c`, with a `#f2925a` border and `#fff3e6` text | while you point at it, `#e0622c`. While you press it, `#9c3712`. When you reach it with **Tab**, the line around it is `#ffb066` |

**The first two hints for Royal can help with this design too.**

<details>
<summary>Hint: the emerald, the words and Accept are still side by side</summary>

Look at the map in step 1. Which container are all three directly inside? In step 13, you chose the direction that it
arranges its children in. That step also says what the other direction is called.

</details>

<details>
<summary>Hint: Accept doesn't fill the strip, or the strip and Accept are both narrow</summary>

Step 7 shows how to use a percentage for an element's width. It's a percentage of the space inside the element's
**container**. **Accept** is inside the strip, so if the strip is narrow, **Accept** is narrow too, even when it fills
the strip. Which container does the strip need to fill?

</details>

<details>
<summary>Hint: Reward isn't above the middle of Emeralds</summary>

Look at the map in step 1. *Reward* and *Emeralds* aren't directly inside the strip. They're inside another container,
and it arranges them itself. Which container needs to put its own children in the middle?

</details>

<details>
<summary>Hint: I can't hide the strip without changing the Java</summary>

The strip has a background and a border. In step 9, the dark brown panel was hard to see on the dark window. Which
colours would make the strip **impossible** to see on the panel?

</details>

<details>
<summary>The Nether answer</summary>

Put these rules below your `/* Nether */` comment:

```css
.title {
    color: #ffb066;
    font-size: 26px;
}

.panel {
    width: 284px;
    padding: 18px;
    border: 2px solid #8f3518;
    border-radius: 12px;
    gap: 6px;
    align-items: center;
    background: #1f0c0b;
    color: #d8b5a3;
}

.details {
    font-size: 17px;
}

.bottom {
    flex-direction: column;
    width: 100%;
    padding: 5px;
    gap: 10px;
    border: 1px solid #1f0c0b;
    background: #1f0c0b;
}

.item {
    width: 58px;
    height: 58px;
    padding: 11px;
    border: 2px solid #e0672f;
    border-radius: 29px;
    background: #3a1410;
}

.words {
    align-items: center;
}

.reward-label {
    color: #a8745f;
}

#accept {
    width: 100%;
    height: 36px;
    border: 1px solid #f2925a;
    background: #c74a1c;
    color: #fff3e6;
}

#accept:hover {
    background: #e0622c;
}

#accept:active {
    background: #9c3712;
}

#accept:focus-visible {
    outline: 2px solid #ffb066;
}

.bottom:hover .item {
    border: 2px solid #ffb066;
    background: #572016;
}
```

- **`flex-direction: column` puts the emerald, the words and Accept one below another.** They're all children of
  `.bottom`, which used to arrange them in a row.
- **Three containers each put their own children in the middle.** `.panel` and `.words` need `align-items: center`.
  `.bottom` already has it from step 14. Now that `.bottom` uses a column, *across* means left to right there too.
- **Two elements need `width: 100%`.** The strip fills the width inside the panel's padding. Then **Accept** fills the
  width inside the strip's padding. If only **Accept** had it, the strip would still be narrow, and so would the button.
- **The strip's background and border are the same colour as the panel,** so you can't see them. The strip is still
  there, so the `.bottom:hover .item` rule still works.
- **The circle is `58px` wide and tall, and its `border-radius` is `29px`,** which is half of that. Its border is `2px`
  both normally and while it's lit up, so the emerald doesn't change size.
- **The new rules for the states replace the old golds and browns.** `#accept:active` is below `#accept:hover`, so it
  wins while you press **Accept** with the mouse.

**You should see:** a narrow, dark red panel, with the six elements from your goals in one column. Move the mouse to the
left of the emerald. You can't see the strip there, but the mouse is over it, so the emerald's circle lights up. Press
**Tab** until there's a light orange line around **Accept**, then hold **Space**. The orange gets darker.

**If you don't:** check which rules have `width: 100%`, and which have `align-items: center`. If one of those lines is
in the wrong rule, it changes the wrong element, or puts the wrong container's children in the middle.

</details>

If you made even one of these designs, you worked out a whole set of rules from pictures and goals. You can do the same
with your own ideas. Picture the panel you want, pick one change, then decide **what** to change and **how** to change
it.

## The finished files

Here are all five files at the end of step 24, without the changes from *Try it yourself*. If your quest panel looks
different, compare your files with these.

<details>
<summary>src/main/resources/assets/wolfquest/ui/styles/quest.css</summary>

```css
/* The quest panel's styles */

.title {
    color: #ffd257;
    font-size: 28px;
    font-weight: bold;
}

.panel {
    width: 400px;
    padding: 20px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    margin: auto;
    gap: 12px;
    background: #2b2118;
    color: #f4e9d8;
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

#accept {
    width: 112px;
    height: 40px;
    border: 1px solid #ffe08a;
    border-radius: 8px;
    background: #d9a93f;
    color: #2b1d0c;
    font-weight: bold;
    transition: background 0.2s ease-out;
}

#accept:hover {
    background: #f0c865;
}

#accept:active {
    background: #b8862b;
}

#accept:focus-visible {
    outline: 2px solid #f4e9d8;
    outline-offset: 2px;
}

.bottom:hover .item {
    border: 1px solid #ffe08a;
    background: #5a4430;
}
```

</details>

<details>
<summary>src/main/java/com/example/wolfquest/QuestPage.java</summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.text.UIText;

public final class QuestPage extends UIElement {

    public QuestPage() {
        UIText title = new UIText("Feed the wolves");
        title.addClass("title");        // CSS can find it by this name

        UIText details = new UIText("Bring 5 bones to the pack.");
        details.addClass("details");

        ItemView item = new ItemView(CgItemStack.of("minecraft:emerald", 10));
        item.addClass("item");

        UIText rewardLabel = new UIText("Reward");
        rewardLabel.addClass("reward-label");

        UIText itemName = new UIText("Emeralds");
        itemName.addClass("item-name");

        UIElement words = new UIElement();
        words.addClass("words");
        words.append(rewardLabel, itemName);

        Button accept = new Button("Accept");
        accept.setId("accept");

        UIElement bottom = new UIElement();
        bottom.addClass("bottom");
        bottom.append(item, words, accept);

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
- **choose elements by type, class or id**, and find any element's type. You can also set their colours and sizes, add
  space inside, around and between them, put one in the middle of its container, and arrange them in rows and
  columns
- **work out which rule wins when rules disagree**, when an element inherits its parent's text colour, and why a CSS
  change hasn't shown up
- **use states to make elements react** to the mouse and the keyboard, and make a change smooth with a transition

## Next

Next, try a new design in [Style a card](styling/first-steps.md), where you'll add a gradient, which is a background
that blends from one colour into another. Then use rows and columns to build a bigger panel in
[Lay out a settings panel](layout/first-steps.md). Both lessons start from what you learned here, so they don't repeat
the basics.
