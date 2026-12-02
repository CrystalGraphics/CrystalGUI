---
title: Introduction to CSS
description: Find out what CSS is, then use it to turn plain text and a button into a quest panel, one change at a time.
sidebar_position: 1
kind: overview
---

# Introduction to CSS

---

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

<!-- remake: python tools/studio/studio.py take css/introduction/01-introduction-to-css -->

| Before your CSS | After your CSS |
|:---:|:---:|
| <img src="../../../images/css/introduction/01-introduction-to-css/before-css.webp" alt="The Wolf quest window with four pieces of plain white text, a tiny emerald between the second and third, and a grey Accept button that stretches across the window" width="380"> | <img src="../../../images/css/introduction/01-introduction-to-css/after-css.webp" alt="The finished quest panel in the middle of the window. It has a bold gold title, a dark strip with a framed emerald marked 10, Reward above Emeralds, and a gold Accept button" width="380"> |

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
CSS chooses.** Remember which colour you'd pick for the door. In
[Lesson 7: Make your rules work together](07-make-your-rules-work-together.md), two of your own instructions will disagree, and
you'll see which one wins.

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
button looks. You'll try it in
[Lesson 8: Bring the quest panel to life](08-bring-the-quest-panel-to-life.md).

---

## What we'll make

You've already seen it: we're going to turn the plain quest panel on the left into the decorated one on the right. It's
small enough to understand every part, and you could use it in a real mod. There are also changes these pictures
can't show, such as the button getting lighter when you point at it.

You'll copy the Java once, at the start. After that you'll only write CSS, and **you'll see each change while the game
is running**. At the end, you can turn the same panel into three new designs by yourself.

---

## Why you'd want it

With CSS, your UI can look like it belongs in your mod. It could look like carved wood, ice or fire. You
can keep changing it while the game is running, so you don't have to restart to try another colour. The other CSS guides
build on what you learn here.

If you already know how CSS rules, padding, margins, states and transitions work, you can skip these lessons and start
with [Style a card](../styling/first-steps.md).

---

## Start here

This page is the first of nine. Read the others in order, because each lesson builds on the one before it. **You'll have
a working quest panel at the end of each one, so you can take a break after any of them:**

| Page | Lesson | What you'll do |
|---|---|---|
| 2 | [Lesson 2: Put the quest panel on the screen](02-put-the-quest-panel-on-the-screen.md) | copy the Java and open the undecorated panel. Then find the name CSS uses for each kind of element |
| 3 | [Lesson 3: Write your first rules](03-write-your-first-rules.md) | read and write CSS, and choose exactly what it changes |
| 4 | [Lesson 4: Choose colours and sizes](04-choose-colours-and-sizes.md) | pick your own colours and sizes |
| 5 | [Lesson 5: Make room around elements](05-make-room-around-elements.md) | add space around elements, and put the panel in the middle of its window |
| 6 | [Lesson 6: Arrange elements in rows and columns](06-arrange-elements-in-rows-and-columns.md) | put elements side by side, line them up, and frame the reward |
| 7 | [Lesson 7: Make your rules work together](07-make-your-rules-work-together.md) | find out which rule wins when two disagree, and let the panel pass its text colour down |
| 8 | [Lesson 8: Bring the quest panel to life](08-bring-the-quest-panel-to-life.md) | make the panel react to the mouse and the keyboard |
| 9 | [Lesson 9: Finish the quest panel, then make it yours](09-finish-the-quest-panel.md) | round its corners, find out why a change hasn't shown up, and make three new designs by yourself |

First, Java has to build the house. Let's
[Lesson 2: Put the quest panel on the screen](02-put-the-quest-panel-on-the-screen.md).
