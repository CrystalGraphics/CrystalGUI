---
title: Introduction to CSS
description: Learn CSS from the very start by styling a small quest box, one change at a time.
sidebar_position: 1
kind: lesson
---

# Introduction to CSS

CSS is how you choose what a CrystalGUI screen looks like: its colours, its sizes, and where everything goes. You're
about to turn plain text and a plain button into a quest box that could sit in a real mod. The other CSS guides
build on what you learn here. If you've never written a line of CSS, you're in the right place.

By the end, your box will have a gold title on dark brown, a gold border with round corners, and a green button that
gets lighter when you point at it. You'll copy its Java once. After that, you'll only write CSS, and **see each change
while the game is running**.

**Get ready to:**

- write your first CSS rules, and choose exactly what they change
- pick your own colours and sizes
- add space around things, and line them up
- make a button react to the mouse

This lesson has five sections. Each one ends with a working box, so you can stop after any of them:

1. [Write your first rules](#write-your-first-rules)
2. [Choose colours and sizes](#choose-colours-and-sizes)
3. [Make room with boxes](#make-room-with-boxes)
4. [Arrange things in rows and columns](#arrange-things-in-rows-and-columns)
5. [Make your rules work together](#make-your-rules-work-together)

Do you already know how rules, selectors, boxes and `:hover` work? You can skip this page and start with
[Style a card](styling/first-steps.md).

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../CGUI_SETUP.md#one-version) if you haven't yet. You
  only need the *One version* section. [The CSS home page](README.md) says which version of CrystalGUI these pages need.
- **Enough Java to add a class to your mod.** You don't need to know any CSS.

## Write your first rules

### 1. Open the quest box

We can't style a box that isn't there yet, so let's make one. Java decides **what's** on the screen: a title, some text
and a button. CSS will decide **how it all looks**. You'll copy all the Java now, and it stays the same for the rest of
the lesson.

**Make five new files in your mod.** You can keep the names as they are. If you change one, change it everywhere.

**The first file describes your app.** Put it in `src/main/java/com/example/questbox/QuestBox.java`:

```java
package com.example.questbox;

import com.crystalgui.application.ApplicationKind;

public final class QuestBox {

    public static final ApplicationKind APP = ApplicationKind.define("questbox:quest")
            .title("Quest box")
            .window(w -> w.size(480, 360))
            .sheet("questbox:quest")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new QuestPage()))
            .start("main")
            .build();

    private QuestBox() {
    }
}
```

- `define("questbox:quest")` starts describing your app and gives it a name of its own. `.build()` finishes it.
- `.title(...)` names its window, and `.window(...)` sets the size it first opens at.
- `.sheet("questbox:quest")` connects your **stylesheet**, which is a file of CSS. The part before the colon is a folder
  in `assets`. The part after it is the file's name, without `.css`. You'll make that file soon.
- `.routes(...)` gives the app one page, named `main`. The part after the second `->` makes that page, and
  `.start("main")` opens it first.

**The second file builds that page.** Put it in `src/main/java/com/example/questbox/QuestPage.java`:

```java
package com.example.questbox;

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

        UIElement box = new UIElement();
        box.addClass("box");
        box.append(title, details, bottom);

        append(box);
    }
}
```

- Everything on the screen is an **element**: a piece of text, a button, or a box that holds other elements.
  `new UIText(...)` makes text, `new Button(...)` makes a button, and `new UIElement()` makes a plain box. The page
  itself is an element too, which is why it says `extends UIElement`.
- `append(...)` puts elements inside another one. `box` holds the title, the details and `bottom`, and `bottom` holds
  the reward and the button. The last line, `append(box)`, puts your whole box on the page.
- `addClass(...)` and `setId(...)` give elements names that CSS can use to find them. You'll use those names soon.

**The third file tells CrystalGUI about your app.** Put it in
`src/main/java/com/example/questbox/QuestBoxPlugin.java`:

```java
package com.example.questbox;

import com.crystalgui.CrystalGuiPlugin;

public final class QuestBoxPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(QuestBox.APP);
    }
}
```

CrystalGUI calls `register` when the game starts. `add.application(...)` puts your app in the launcher, where you'll
open it.

**The fourth file helps CrystalGUI find that class.** It's a text file, but its name doesn't end in `.txt`. Put it at
`src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`:

```text
com.example.questbox.QuestBoxPlugin
```

Its only line is the full name of the class you made for the third file. If your mod already has this file, keep what's
in it, and add this as a new line.

**The fifth file is your stylesheet.** Put it in `src/main/resources/assets/questbox/ui/styles/quest.css`:

```css
/* The quest box's styles */
```

That's a **comment**: a note between `/*` and `*/` that CrystalGUI ignores. There's no CSS in this file yet, so for now
you'll see what Java makes by itself. This is the file that `.sheet("questbox:quest")` connects. `questbox` is its folder
in `assets`, and `quest` is its name. CrystalGUI always looks for stylesheets in `ui/styles`.

That's all the Java you need. Let's open your box:

1. Start the game from your project and open a world.
2. Press **left Alt** to show the desktop. If you've changed that key, it's called **Show Desktop** in Minecraft's
   controls.
3. Press **Start** on the taskbar, then choose **Quest box**.

**You should see:** a window called *Quest box*. It has three lines of white text: *Feed the wolves*, *Bring 5 bones to
the pack.* and *10 emeralds*. Below them, the **Accept** button stretches across the window. You can't see the box
around them yet, because it has no colour. The button can be pressed, but nothing in the Java gives it a job.

**If you don't:**

- **Quest box isn't in the launcher:** check the fourth file. Its name has to be exactly
  `com.crystalgui.CrystalGuiPlugin`, and the line inside has to be exactly `com.example.questbox.QuestBoxPlugin`. Then
  restart the game.
- **The window is white, and you can't see the text:** CrystalGUI is using its light theme. The text is there, and the
  next step gives it a colour you can see.
- **The game's log says `StyleSheetRegistry: no stylesheet found for 'questbox:quest'`:** check the fifth file's folders
  and name. Once it's in the right place, close the Quest box window and open it again. The log is the list of
  messages that the game writes. If you start the game from an editor such as IntelliJ, look in its *Run* window.

You have a working app, and it's plain enough that you'll see every change you make. Leave its window open.

### 2. Write your first rule

Your stylesheet is connected, but it doesn't say how anything should look. Let's give the text a colour.

In `src/main/resources/assets/questbox/ui/styles/quest.css`, add this below the comment, then save the file. You don't
need to restart the game:

```css
text {
    color: gold;
}
```

That's a **rule**. Every rule you write has the same three pieces:

- `text` is the **selector**. It chooses which elements to change. `text` means *every piece of text you made with
  `UIText`*. That's an element's **type**, and the other types in your
  quest box are `button` and `element`.
- `color` is the **property**: the thing you want to change. This one changes the colour of the text.
- `gold` is the **value**: what you want to change it to.

A colon goes between the property and its value, and a semicolon goes after the value. The curly brackets, `{` and `}`,
hold all of that rule's changes.

**You should see:** the title, the details and the reward turn gold while the game is running. The word *Accept* keeps
its colour. It's part of the button, and a page's rules can't reach inside a button this way.
[Style the parts inside a widget](styling/style-the-inside-of-a-widget.md) shows how to change things like that.

**If you don't:** look for `CrystalGUI hot reload: questbox:ui/styles/quest.css` in the game's log.

- **If it's there,** CrystalGUI read the file. Compare your rule with the one above, including the colon, the semicolon
  and both curly brackets.
- **If it isn't there,** make sure you saved the file, and that it's in the folder above. If it's still not there,
  restart the game to load your change.

You've written your first rule, and watched it change a game that was already running.
[Add a stylesheet and see changes live](styling/add-a-stylesheet.md) covers other ways to connect one.

### 3. Give the box a background

`text` changes every piece of text, but sometimes you only want to change certain elements. In step 1, the Java gave
the box a name: `box.addClass("box")`. That name is a **class**, and CSS can use it to find the box.

In `src/main/resources/assets/questbox/ui/styles/quest.css`, add this rule at the end of the
file, then save it:

```css
.box {
    background: darkslategray;
}
```

A dot means *elements with this class*, so `.box` chooses anything with the class `box`. Several elements can share a
class, and one rule changes them all. `background` fills the space behind the element, and `darkslategray` is a dark
blue-green.

**You should see:** a dark blue-green box behind the text and the button. It's as wide as the window, because nothing
has set its width yet.

**If you don't:** check that there's a dot before `box`, with no space between them. Without the dot, CSS looks for a
*type* called `box`, and there isn't one.

Now you can see the box that holds everything else.

### 4. Make the button green

When you want to change one particular element, you can give it an **id**. The button got one in step 1:
`accept.setId("accept")`. Give each id to only one element.

In `src/main/resources/assets/questbox/ui/styles/quest.css`, add this rule at the end of the
file, then save it:

```css
#accept {
    background: seagreen;
}
```

A hash means *the element with this id*. So now you have three ways to choose an element:

| You write | It chooses | Like |
|---|---|---|
| `text` | every element of that **type** | every wolf in the world |
| `.box` | every element with that **class** | every wolf in your pack |
| `#accept` | the one element with that **id** | one wolf with its own name |

You can use any of these before the curly brackets. [Choose what a rule styles](styling/choose-what-to-style.md) has
more ways, and shows how to combine them.

**You should see:** a green **Accept** button. Point at it with the mouse, and the green doesn't change. CrystalGUI's
built-in styles change a button's colour when you point at it, but your own rule wins over theirs. In step 16, you'll
choose a new colour for when the mouse is over it.

**If you don't:** check that it says `#accept`, with a hash and a small `a`. An id has to match the one in the Java
exactly, including capital letters.

You can now find anything in your box. That's the first section done, and your box already looks less plain.

## Choose colours and sizes

### 5. Mix your own colours

Colour names like `gold` are quick to write, but there are only so many of them. With a **hex colour**, you can mix your
own. Let's use them to give the box a warm, wooden look.

In `src/main/resources/assets/questbox/ui/styles/quest.css`, change the three colours to these, then
save it. You don't need to add any new rules:

```css
text {
    color: #b8a88f;
}

.box {
    background: #2b2118;
}

#accept {
    background: #3f7d3a;
}
```

A hex colour mixes red, green and blue light. After the `#`, the first two characters are how much red there is, the
next two are green, and the last two are blue. Each pair goes from `00` (none) to `ff` (as much as possible). They count
in hexadecimal, which uses `0` to `9`, then `a` to `f`. Let's read the green one:

| | Red | Green | Blue |
|---|---|---|---|
| `#3f7d3a` | `3f` | `7d` | `3a` |

`7d` is the biggest of the three, so green is the strongest. You don't have to work these out yourself. A colour picker
can give you the code for any colour, and you can paste it in.

You can also add two more characters at the end, to let what's behind show through. `00` is see-through, and `ff` is
solid. [Units, colours and shorthands](reference/units-and-colours.md) has every way to write a colour.

**You should see:** light brown text on a dark brown box, and a deeper green button.

**If you don't:** if only one colour is wrong, check that it has a `#`, then the same six characters as above. Any
character that isn't `0` to `9` or `a` to `f` stops a hex colour from working.

Your box now has colours you picked yourself.

### 6. Make the title bigger

All the text is the same size, so nothing tells players what to read first. Let's make the title stand out.

In `src/main/resources/assets/questbox/ui/styles/quest.css`, add this rule **above** the `text`
rule, right below the comment, then save it:

```css
.title {
    font-size: 28px;
}
```

`font-size` sets how big the text is. `28px` is a number and a **unit**. `px` is short for *pixels*, and it's the unit
you'll use most in this lesson. It grows and shrinks with the desktop's size setting, so it isn't always exactly one
dot on your monitor. CrystalGUI's built-in styles make text `20px`, so your title is now bigger than the rest.

Don't leave a space between the number and its unit. Sizes need a unit, but `0` can be written without one.

**You should see:** *Feed the wolves* is bigger than the other text.

**If you don't:** check for `px` after the number. If it's missing, CrystalGUI skips the change, and the log says
`Stylesheet declaration 'font-size: 28' failed to parse — skipping`.

Now players know where to look first. [Style text](styling/style-text.md) covers everything else you can do with text.

### 7. Set a width and a height

In CrystalGUI, every element takes up a rectangle of space. That's true for text and buttons as well as boxes. You can
choose how wide and tall that rectangle is. The quest box and its button are wider than they need to be, so let's fix
both.

In `src/main/resources/assets/questbox/ui/styles/quest.css`, add a `width` to `.box`, and a
`width` and a `height` to `#accept`. Then save it:

```css
.box {
    width: 360px;
    background: #2b2118;
}

#accept {
    width: 120px;
    height: 44px;
    background: #3f7d3a;
}
```

`width` is how wide an element is, and `height` is how tall it is. A rule can have as many changes as you like, one
after another. The box has no `height`, so it grows to fit whatever's inside. That's often what you want, because longer
text makes it taller by itself.

A width can also be a percentage. `width: 50%` makes something half as wide as the space inside the element that holds
it. Stick with `360px` for this lesson. [Set how big something is](layout/set-a-size.md) explains when to use each one.

**You should see:** the box no longer stretches across the window. The button is smaller, and sits at the left of the
box, with *Accept* in its middle.

**If you don't:** check that each new line ends with a semicolon. Without one, CrystalGUI reads that line and the next
one as a single value. It can't use that, so both changes are skipped.

You now have a box and a button that are exactly the size you chose.

## Make room with boxes

### 8. Add space inside the box

The text touches the edges of the box, so it feels cramped. Let's push everything in from the edges.

In `src/main/resources/assets/questbox/ui/styles/quest.css`, add `padding` to `.box`, below its
`width`, then save it:

```css
.box {
    width: 360px;
    padding: 20px;
    background: #2b2118;
}
```

**Padding** is the space between an element's edge and what's inside it. One value adds the same space to all four
sides. The box's background fills its padding too, like the soft lining inside a gift box.

Padding counts as part of an element's `width`. The box is still `360px` wide, so there's now `320px` across for the
things inside: 360, take away 20 on the left and 20 on the right.

**You should see:** brown space between the edges of the box and everything inside it. The box is taller than before,
but it's still the same width.

**If you don't:** check that `padding` is inside the curly brackets for `.box`, and not outside them or in another rule.

The text has room around it now, and it's much nicer to read.

### 9. Draw a border around it

The brown box can get lost against a dark window. A gold line around it will make it stand out.

In `src/main/resources/assets/questbox/ui/styles/quest.css`, add `border` to `.box`, below its
`padding`, then save it:

```css
.box {
    width: 360px;
    padding: 20px;
    border: 2px solid #c9a15a;
    background: #2b2118;
}
```

A **border** is a line around the outside of the padding. This line has three values, with spaces between them:

- `2px` is how thick the line is.
- `solid` is the kind of line: one unbroken line.
- `#c9a15a` is its colour, the same kind of hex colour you used earlier.

A border counts as part of the `width` as well. The box is still `360px` wide, and `316px` of that is left inside.

**You should see:** a thin gold line around the box.

**If you don't:** check the spaces between the three values. If you write `2pxsolid` by mistake, CrystalGUI can't read
the border, and leaves it out.

Your quest box has a clear edge now. [Add borders, round corners and outlines](styling/add-borders-and-corners.md) has
more kinds of line, and shows how to give each side its own.

### 10. Move the box away from the edge

The box is squashed into the corner of the window. Padding adds space **inside** an element, but this time we need space
**outside** it.

In `src/main/resources/assets/questbox/ui/styles/quest.css`, add `margin` to `.box`, below its
`border`, then save it:

```css
.box {
    width: 360px;
    padding: 20px;
    border: 2px solid #c9a15a;
    margin: 24px;
    background: #2b2118;
}
```

A **margin** is empty space outside an element's border. It keeps other things away, and the element's own background
doesn't fill it.

That's everything that can surround an element. From the inside out, it goes like this:

```text
content      what's inside, such as the text
padding      space around it, filled by the background
border       a line around the padding
margin       empty space outside the border
```

Every element can have all four. **Padding is inside the line, and margin is outside it.**
[Add space around and between things](layout/add-space.md) shows how to give each side a different amount.

**You should see:** the box is `24px` from the top and left edges of the window, and the window shows in the space
between them.

**If you don't:** if the space is inside the box instead of outside it, check that the new line says `margin`, not
`padding`.

You now know the four parts of every element, and that's another section done. Whenever something has too much space or
too little, you'll know which one to change.

## Arrange things in rows and columns

### 11. Put space between things

There's space around the box, but the lines inside it are still close together. You could give each one a margin, but
there's a tidier way: the box that holds them can space them all out.

In `src/main/resources/assets/questbox/ui/styles/quest.css`, add `gap` to `.box`, below its
`margin`, then save it:

```css
.box {
    width: 360px;
    padding: 20px;
    border: 2px solid #c9a15a;
    margin: 24px;
    gap: 12px;
    background: #2b2118;
}
```

When one element holds another, it's called the **parent**, and the one inside is its **child**. `.box` has three
children: the title, the details and `bottom`. A plain box puts its children in a **column**, one below another,
unless you say otherwise. `gap` adds space **between** them, but not around the outside.

Working out each element's size and place like this is called **layout**. CrystalGUI works it out again whenever
something changes.

**You should see:** space between the title and the details, and between the details and *10 emeralds*. The reward and
the button are still touching. They're children of `bottom`, not of `.box`, so this `gap` doesn't affect them.

**If you don't:** check that `gap` is in the `.box` rule, and that its value says `12px`, with the unit.

Each part of your quest now has its own space.

### 12. Put the reward and button in a row

The reward and the button take up two lines, but they'd fit on one. They're both children of `bottom`, so that's the
element to change.

In `src/main/resources/assets/questbox/ui/styles/quest.css`, add this new rule **between** `.box`
and `#accept`, then save it:

```css
.bottom {
    flex-direction: row;
}
```

`flex-direction` chooses which way an element's children go. `row` puts them side by side, from left to right. You've
already seen `column`, which is what a plain box uses when you don't choose.

This is how you can build almost any layout: put boxes inside boxes, and choose a row or a column for each one. Your
quest box is a column, and its last child is a row.

**You should see:** *10 emeralds* and the **Accept** button side by side, with the button straight after the text. The
button is taller than the text, so the text lines up with the top of the button.

**If you don't:** check that you wrote `.bottom`, with a dot. Also check that the rule isn't inside another rule's curly
brackets.

You've put a row inside a column, which is how lots of real screens are built.

### 13. Line up the row

The row works, but it isn't tidy yet. The reward is too high, and the button would look better on the right.

In `src/main/resources/assets/questbox/ui/styles/quest.css`, add these two lines to `.bottom`, below
its `flex-direction`, then save it:

```css
.bottom {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
}
```

These both place the children in the row, but in different directions:

- `justify-content` works **along** the row, from left to right. `space-between` puts the first child at the start, the
  last one at the end, and any spare space between them.
- `align-items` works **across** the row, from top to bottom. `center` puts each child halfway down the row.

In a column, those directions swap: along is top to bottom, and across is left to right. That's enough for now.
[Arrange things in rows and columns](layout/rows-and-columns.md) goes through every choice.

**You should see:** the reward on the left, level with the middle of the button, and the button on the right, against
the box's padding.

**If you don't:** if the reward is level with the button but the button hasn't moved, check the spelling of
`justify-content` and `space-between`. If the button has moved but the reward is still too high, check `align-items`.

You've built a layout: a title at the top, details below it, and a tidy row at the bottom. The last section makes your
rules work together.

## Make your rules work together

### 14. See which rule wins

The title is big, but it's the same light brown as the rest. It already gets that colour from your `text` rule. What
happens if another rule gives it a different one?

In `src/main/resources/assets/questbox/ui/styles/quest.css`, add a `color` to the `.title` rule,
above its `font-size`, then save it. **Leave the whole rule above the `text` rule**, because that's what we're testing:

```css
.title {
    color: #ffd257;
    font-size: 28px;
}

text {
    color: #b8a88f;
}
```

The title has the type `text` and the class `title`, so it matches both rules, and they want different colours.
CrystalGUI has to pick one, and it picks the rule whose selector is **more specific**. You can think of it like this:

- An id, such as `#accept`, beats a class or a type.
- A class, such as `.title`, beats a type.
- A type, such as `text`, is the least specific of the three.
- If two rules are equally specific, the one **lower down in the file** wins.

So `.title` beats `text`, even though `text` comes later. If both rules had used `text`, the second one would have won.

Your stylesheet also beats CrystalGUI's built-in styles, even when they use a more specific selector. That's why your
green won in step 4. There's more to it when you combine selectors, and
[Know which rule wins](styling/know-which-rule-wins.md) explains it all.

**You should see:** a bright gold title. The details and the reward are still light brown.

**If you don't:** check that the class in the CSS is `.title`, with a dot and a small `t`. It has to match
`title.addClass("title")` in the Java.

When two rules disagree from now on, you'll know how to work out which one wins.

### 15. Pass a colour down

The `text` rule gives every piece of text its colour, but that means this stylesheet changes **all** the text in this
app, even text you might add outside the box later. It would be better to choose a colour on the box and have
everything inside use it.

In `src/main/resources/assets/questbox/ui/styles/quest.css`, delete the whole `text` rule. Then add
`color` to `.box`, below its `background`, and save it:

```css
.box {
    width: 360px;
    padding: 20px;
    border: 2px solid #c9a15a;
    margin: 24px;
    gap: 12px;
    background: #2b2118;
    color: #f4e9d8;
}
```

You set this colour on the box, which doesn't have any text of its own. Its children get the colour from it, and pass
it on to **their** children. This is called **inheriting**. The details get it straight from `.box`, and the reward gets
it through `bottom`.

An element only inherits a value if no rule gives it one:

- **The title is still gold**, because your `.title` rule gives it a colour.
- **The button's label keeps its colour too**, because CrystalGUI's built-in styles give buttons one.

Not every property is passed down. Nothing gets its `padding` or `border` from its parent, or every element in your box
would have a gold line around it. `font-size` is trickier. It can be inherited, but the built-in styles give every
element its own size, so setting it on the box won't change the text inside. Put it on the text instead, as you did
with `.title`. That's enough for now. The guide from the last step goes into more detail.

**You should see:** the details and the reward turn cream. The title is still gold, and the button hasn't changed.

**If you don't:** if the details and the reward are still light brown, check that the whole `text` rule is gone. That
rule would give them a colour of their own, so they wouldn't get the box's.

The text in your box now gets its colour from one place, and you can still give any of it a colour of its own.

### 16. Make the button react to the mouse

Back in step 4, your green stopped the button changing when you point at it. Players use that change to tell that they
can press something, so let's bring it back, in a colour that suits your box.

In `src/main/resources/assets/questbox/ui/styles/quest.css`, add this rule at the end of the
file, then save it:

```css
#accept:hover {
    background: #55a04e;
}
```

`:hover` means *while the mouse is over it*. It's a **state**: something that can be true about an element at one
moment, and not the next. So `#accept:hover` means *the Accept button, but only while the mouse is over it*. Don't
leave a space before the colon.

While you're pointing at the button, both `#accept` and `#accept:hover` match. The second one is more specific, because
it has the id **and** the state. So its lighter green wins, and the first green comes back when you move away. The
button's width and height still come from `#accept`, because the new rule doesn't change them.

**You should see:** the button turns a lighter green when you point at it, and goes back when you move away.

**If you don't:** check that there's no space in `#accept:hover`. With a space before `:hover`, the rule would look for
something *inside* the button instead.

Your button now shows players that they can press it. There are more states to use, such as while a button is being
pressed or when it's turned off. [Style hovered, checked and disabled things](styling/style-hover-and-other-states.md)
covers them.

### 17. Round the corners, and check your work

There's one last thing to add: round corners. We'll use this change to learn what to check if a change ever doesn't
show up.

In `src/main/resources/assets/questbox/ui/styles/quest.css`, add `border-radius` to `.box`, below its
`border`, then save it:

```css
.box {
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

**You should see:** the box's gold line and brown background both have round corners. In the game's log, there's a new
`CrystalGUI hot reload: questbox:ui/styles/quest.css` line. It means that CrystalGUI read your file again, so you know
your change reached the game.

**If you don't:** these checks will help here, and any time a CSS change doesn't show up. Work through them from top to
bottom, and stop when you find the problem:

| Check | What to look for |
|---|---|
| **1. Did CrystalGUI read the file?** | Save it, then look for a new `CrystalGUI hot reload: questbox:ui/styles/quest.css` in the log. If there isn't one, check that you saved the right file. Restart the game if you need to. |
| **2. Is the property's name right?** | If you misspell one, like `boarder-radius`, the log says `Unknown style property 'boarder-radius' — skipping declaration`. Check the spelling. Property names are small letters, with hyphens between words. |
| **3. Can it use the value?** | If it can't, look for a line that starts with `Stylesheet declaration` and ends with `failed to parse — skipping`. It shows the property and the value. If you set every side at once, it can name one of them, such as `padding-top`. Check for a missing unit, such as `px`. Some other values have a different message, such as `Unparseable 'border' value`. |
| **4. Does the rule choose the right element?** | Check the dot for a class or the hash for an id. Make sure the name matches the Java, including capital letters. A name that doesn't match anything isn't an error, so the log won't mention it. |
| **5. Does another rule win?** | Look for another rule that changes the same property on the same element. Use step 14 to work out which one wins. |
| **6. Are the curly brackets and semicolons right?** | Each rule needs one `{` and one `}`. Put a semicolon after each value. |

[When styles go wrong](styling/when-it-goes-wrong.md) can help with other problems.

Your quest box is finished! You started with plain text and a plain button, and your CSS did the rest.

## Try it yourself

You've used everything you need for these two changes:

1. Make *Bring 5 bones to the pack.* smaller than the reward. Its class is `details`.
2. Make the box's border brighter while the mouse is anywhere over the box. `#ffd257` is a good colour for it.

<details>
<summary>Answer</summary>

Add both rules at the end of `src/main/resources/assets/questbox/ui/styles/quest.css`, then save it:

```css
.details {
    font-size: 16px;
}

.box:hover {
    border: 2px solid #ffd257;
}
```

- `.details` chooses the text by its class. `16px` is smaller than the `20px` that the reward gets from CrystalGUI's
  built-in styles.
- `.box:hover` only matches while the mouse is over the box. It's more specific than `.box`, so its border wins.
  Pointing at the text or the button counts too, because they're inside the box.

**You should see:** the details are smaller. The border turns a brighter gold while the mouse is over any part of the
box, and goes back when it leaves.

**If you don't:** if the text hasn't changed, check that it says `.details`, with an `s` at the end. If the border
hasn't changed, check that there's no space in `.box:hover`.

</details>

## The finished files

These are all five files as they are after step 17, without the changes from *Try it yourself*. If something looks
different on your screen, compare your files with these.

<details>
<summary>src/main/resources/assets/questbox/ui/styles/quest.css</summary>

```css
/* The quest box's styles */

.title {
    color: #ffd257;
    font-size: 28px;
}

.box {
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
<summary>src/main/java/com/example/questbox/QuestBox.java</summary>

```java
package com.example.questbox;

import com.crystalgui.application.ApplicationKind;

public final class QuestBox {

    public static final ApplicationKind APP = ApplicationKind.define("questbox:quest")
            .title("Quest box")
            .window(w -> w.size(480, 360))
            .sheet("questbox:quest")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new QuestPage()))
            .start("main")
            .build();

    private QuestBox() {
    }
}
```

</details>

<details>
<summary>src/main/java/com/example/questbox/QuestPage.java</summary>

```java
package com.example.questbox;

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

        UIElement box = new UIElement();
        box.addClass("box");
        box.append(title, details, bottom);

        append(box);
    }
}
```

</details>

<details>
<summary>src/main/java/com/example/questbox/QuestBoxPlugin.java</summary>

```java
package com.example.questbox;

import com.crystalgui.CrystalGuiPlugin;

public final class QuestBoxPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(QuestBox.APP);
    }
}
```

</details>

<details>
<summary>src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin</summary>

```text
com.example.questbox.QuestBoxPlugin
```

If your mod already had this file, its other lines should still be there.

</details>

## You can now

- **write a rule**, and choose what it changes by type, class or id
- **make something the size and colour you want**, and use padding, borders, margins and gaps to give it space
- **put things in rows and columns**, and line them up
- **work out why something looks the way it does**: which rule wins, what it inherits, and what to check when a change
  doesn't show up

## Next

Make something new with [Style a card](styling/first-steps.md), where you'll learn to use gradients. After that, build
a bigger screen from rows and columns in [Lay out a settings panel](layout/first-steps.md). Both start from what you can
do now, so you won't have to learn the basics again.
