---
title: Use selectors to choose which elements your CSS changes
description: Learn every kind of selector and every way to combine them, with the Java beside the CSS, by styling a quest board.
sidebar_position: 2
kind: lesson
---

# Use selectors to choose which elements your CSS changes

[Introduction to CSS](../introduction/1-introduction-to-css.md) starts with a small panel that offers players a quest.
Here's how you'd make one in Java:

```java
UIText title = new UIText("Feed the wolves");        // a piece of text
Button accept = new Button("Accept");                // a button

UIElement panel = new UIElement();                   // an empty panel
panel.append(title, accept);                         // put the text and the button inside it
```

The text, the button and the panel are all **elements**. Java makes them, but it doesn't say what they look like. That's
the job of your **stylesheet**, the file where you write your CSS. It's like a list you leave for a decorator. Each line
says **what** to change, then **how** to change it:

> - Paint the kitchen walls yellow.

Each instruction in a stylesheet is called a **rule**, and it works in the same way. Here's a rule that makes text gold:

```css
text {
    color: gold;
}
```

| | What to change | How to change it |
|---|---|---|
| On the decorator's list | the kitchen walls | paint them yellow |
| In CSS | `text` | `color: gold` |

You can read it as a sentence: ***"Find all the text, and make it gold."***

- **The *what* half is called the selector.** It goes before the `{`, and chooses which elements to change. Here, it's
  `text`.
- **The *how* half goes between `{` and `}`.** `color` is a **property**, which is the setting to change. `gold` is its
  **value**, which is what to change it to. A rule can have as many of these lines as you like.

The decorator's job depends on knowing *which* walls you mean. CSS is the same. **If you can choose an element, you can
change how it looks.** There are only four basic selectors, and every other selector is made from them.

**In this lesson, you'll make a quest board and use selectors to style it.** It's a window with two quests, each in its
own panel. When a player accepts a quest, its panel will turn green.

**Get ready to:**

- match each basic selector with its Java
- combine selectors to choose an element more exactly, or by the elements it's inside
- choose elements by their order, by what comes before them, by what they don't have, or by what's inside them
- test any selector, to see exactly which elements it chooses
- find any element's type, and change its classes while the app is open

First, you'll meet the four basic selectors. Then you'll make the board, and use them on it one step at a time.

---

## The four basic selectors

**Three of the four match something in your Java.** For each of those, you'll see the Java first, then the CSS that goes
with it. You don't need to copy any of this code, because you'll make your own quest board after these examples.

### Type: choose every element of the same kind

Suppose the decorator's list says:

> - Paint **every door** white.

It doesn't say which door. It says what **kind** of object to paint, so the decorator paints all the doors. In CSS, a
**type** is the name for one kind of element. Here are two pieces of text in Java:

```java
UIText title = new UIText("Feed the wolves");
UIText details = new UIText("Bring 5 bones to the pack.");
```

CrystalGUI gives an element its type when you make it, based on the Java class you use. These both use `UIText`, so they
both have the type `text`. **You don't need to add anything else to your Java.** In CSS, write the type on its own:

```css
text {
    color: gold;
}
```

This is the rule you saw at the top of the page: ***"Find all the text, and make it gold."*** *Feed the wolves* and
*Bring 5 bones to the pack.* both turn gold. So does all the other text that you make with `UIText`.

Other kinds of elements have their own types:

| In Java | What it makes | Its type in CSS |
|---|---|---|
| `new UIText("Feed the wolves")` | a piece of text | `text` |
| `new Button("Accept")` | a button | `button` |
| `new UIElement()` | a **container**, which can hold other elements. A panel is one | `element` |

**Each type comes from a line called `NAME` in the element's Java class.** For example, `Button` has
`Name.of("button")`. In [step 17](#17-find-any-elements-type), you'll use `NAME` to find the type of any other element.

### Class: choose elements that share a name

Suppose you want to paint one chair, one lamp and one door yellow. They're three different kinds of objects, and you
don't want to paint every chair, lamp and door in the house. So you put a **blue sticker** on the three you want. Now
your list can say:

> - Paint **everything with a blue sticker** yellow.

A **class** is like that sticker. It's a name you choose, and you can add the same one to as many elements as you like.
In Java, `addClass(...)` puts it on. Here are the titles of two quests:

```java
UIText feedTitle = new UIText("Feed the wolves");
feedTitle.addClass("title");

UIText findTitle = new UIText("Find the lost wolf");
findTitle.addClass("title");
```

Both elements now have the class `title`. In CSS, write **a dot, then the name of the class**:

```css
.title {
    font-weight: bold;
}
```

This says ***"Find every element with the class title, and make its text bold."*** Both titles turn bold. Other text
doesn't, even if you made it with `UIText`, because it doesn't have that class. **Java puts the stickers on, and CSS
says what to do with every element that has one.**

- **The dot is only for CSS.** It tells CSS that `title` is a class. In Java, use only the name: `addClass("title")`,
  not `addClass(".title")`.
- **It isn't a Java class.** `UIText` is a Java class, which you use to make elements. `title` is a name you give them.
  In these pages, *class* always means this kind of name. We say *Java class* for the other kind.
- **Any elements can share a class.** They can have different types, such as a piece of text and a button, in the same
  way that a chair and a lamp can have the same sticker.
- **One element can have several classes.** Add each one separately, such as `addClass("title")`, then
  `addClass("new")`. `addClass("title new")` makes one class with a space in its name, and CSS can't choose it.
- **Choose a name that says what the element is for,** such as `title`, not how it looks, such as `bold`. You might want
  to change how it looks later. Use letters, numbers, `-` and `_`, but not spaces or dots.
- **Some class names already have styles,** such as `row`, `column`, `label` and `spacer`.
  [Classes that already have styles](03-change-the-built-in-styles.md#classes-that-already-have-styles) lists them all.

### Id: choose one element by its own name

A house only has one front door, so the decorator knows exactly which door this means:

> - Paint **the front door** red.

An **id**, short for *identifier*, is a name for **only one** element. In Java, `setId(...)` gives an element its id.
Suppose your window has only one main heading:

```java
UIText heading = new UIText("Wolf quests");
heading.setId("heading");
```

In CSS, write **a hash, `#`, then the id**:

```css
#heading {
    font-size: 32px;
}
```

This says ***"Find the element with the id heading, and make its text 32px."*** Only *Wolf quests* gets bigger. The hash
tells CSS that `heading` is an id. Like the dot, it's only for CSS: in Java, write `setId("heading")`, not
`setId("#heading")`.

- **Never give two elements the same id.** CSS would change both, but Java's `getElementById(...)` would only find one
  of them.
- **An element can only have one id,** but it can have classes too. An id can use the same letters, numbers and symbols
  as a class.
- **If you might add another element like this one, use a class.** Several elements can share a class, but not an id.

### `*`: choose every element

Sometimes, you don't want to leave anything out:

> - Clean **everything**.

The last basic selector is an asterisk, `*`. It chooses **every** element, whatever its type, classes or id. It doesn't
look for anything in particular, so **you don't need to add anything to your Java:**

```css
* {
    outline: 2px solid red;
}
```

This says ***"Find every element, and draw a red line along its edges."*** You won't often want to change every element.
But this rule will be very useful in step 1.

### All four side by side

Here are all four basic selectors, with the Java and the line on the decorator's list that go with each one:

| | On the decorator's list | In Java | In CSS | It chooses |
|---|---|---|---|---|
| **Type** | every door | `new UIText("Feed the wolves")` | `text` | every element of that type |
| **Class** | everything with a blue sticker | `feedTitle.addClass("title")` | `.title` | every element with that class |
| **Id** | the front door | `heading.setId("heading")` | `#heading` | the one element with that id |
| **Every element** | everything | nothing to add | `*` | every element |

**Classes and ids have to match exactly in Java and CSS, including capital letters.** If Java says `"title"`, then
`.Title` won't find it. For a type, use its CSS name, such as `text`, not the name of the Java class, `UIText`.

---

## Why we'll combine selectors

The Introduction's quest panel had one quest. Your quest board will have two. *Feed the wolves* is still there, and
*Find the lost wolf* is a new quest.

Both panels have a title, a reward and an **Accept** button. That's why one basic selector won't always be enough.
`button` chooses both **Accept** buttons, for example. How would you change only the one in the **new** panel? You can
do that by combining the four basic selectors. We'll combine them one step at a time, and you'll see the board change as
you go.

This lesson has six sections. Each one ends with something that works, so you can stop there and come back later:

1. [Test the basic selectors](#test-the-basic-selectors)
2. [Choose an element more exactly](#choose-an-element-more-exactly)
3. [Choose elements inside other elements](#choose-elements-inside-other-elements)
4. [Use several selectors, and tell them apart](#use-several-selectors-and-tell-them-apart)
5. [Choose elements by their order and by what's around them](#choose-elements-by-their-order-and-by-whats-around-them)
6. [More about types and classes](#more-about-types-and-classes)

When you need to look something up later, go to the end of the lesson.
[Every way to combine selectors](#every-way-to-combine-selectors) has all the combinations in tables, and
[the cheat sheet](#the-cheat-sheet) has every selector in one CSS file.

---

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../CGUI_SETUP.md#one-version) if you haven't yet.
  You only need the *One version* section. [The CSS home page](../README.md) says which version of CrystalGUI these
  pages need.
- **The basics of CSS.** You'll use colours, sizes, borders and rows. If any of those are new, start with
  [Introduction to CSS](../introduction/1-introduction-to-css.md).

---

## Set up the quest board

This section is setup. You'll copy the board's Java and some starting CSS. After that, you'll mostly add CSS.

**Make the quest board its own app, even if you already have one.** A stylesheet works on every page in its app. In an
app you already have, the board's rules could change your other pages, and their rules could change the board.

Put the page in `src/main/java/com/example/mymod/QuestBoard.java`:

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

        UIElement panel = new UIElement();
        panel.addClass("panel");
        panel.append(title, reward, new Button("Accept"));
        return panel;
    }
}
```

`questPanel(...)` makes a panel for one quest, so both panels have the same classes. The class `new` is in two different
places. **It's on the whole *Find the lost wolf* panel**, because that quest is new. In *Feed the wolves*, **it's only
on the amount**, because its reward has gone up to 10 emeralds. You'll see why that matters in step 2.

Put this starting CSS in `src/main/resources/assets/mymod/ui/styles/quests.css`. **You already know every kind of
selector in it.** The first five rules give the board its layout and brown backgrounds. The last three are the ones
you've just seen:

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
```

There are two rules for `.title`. That's fine, because they set different properties, so every title gets both.

Put the app in `src/main/java/com/example/mymod/QuestBoardApp.java`:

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

- **`define("mymod:quest_board")`** gives the app its unique name. **`.sheet("mymod:quests")`** finds its stylesheet,
  `quests.css`. They do different jobs, so they don't have to match.
- **`.title(...)`** is the app's name in the launcher and on its window. **`.window(...)`** sets the window's size.
- **`.routes(...)`** says how to make the app's page and calls it `main`. **`.start("main")`** shows that page when the
  app opens.

List the app in `src/main/java/com/example/mymod/QuestBoardPlugin.java`. Your mod can have more than one plugin, so keep
any that you already have:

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

Add this line to `src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`, so CrystalGUI can find
`QuestBoardPlugin`. If your mod doesn't have that file yet, make it. If it does, keep the lines that are already in it:

```text
com.example.mymod.QuestBoardPlugin
```

Start the game from your project, and open a world. Press **left Alt** to show CrystalGUI's desktop. On CrystalGUI's
taskbar, press **Start**, the button with a *C* and a gem on it. That opens the launcher, which lists the apps you can
open. Choose **Quest board**.

**You should see:** a dark brown window with gold text. *Wolf quests* is at the top, and it's the biggest text on the
board. Below it are two lighter brown panels, then *Come back tomorrow.* at the bottom. Each panel has its quest's title
on the left, in bold. On the right, it has the reward and an **Accept** button.

**If you don't:**

- **There are no brown backgrounds:** look in the game's log for
  `StyleSheetRegistry: no stylesheet found for 'mymod:quests'`. If it's there, check the CSS file's folders and name,
  then close the window and open it again. If it isn't, compare `quests.css` with the CSS above.
- **Quest board isn't in the launcher:** check the file in `META-INF/services`. The file's name and the line you added
  have to match the ones above exactly. Then restart the game.

This map shows every element you've made. The lines join each element to the one it's **directly inside**, which is
above it and further to the left. For example, both panels are directly inside `#quests`, because
`quests.append(feedPanel, findPanel)` put them there. Each element's type comes first. Next is its id, if it has one,
then its classes. They're written as they are in CSS, so an id starts with `#` and a class starts with a dot. On the
right are the words you see on the screen:

```text
element .board
├─ text #heading                 Wolf quests
├─ element #quests
│  ├─ element .panel
│  │  ├─ text .title             Feed the wolves
│  │  ├─ element .reward
│  │  │  ├─ text .amount .new    10
│  │  │  └─ text                 emeralds
│  │  └─ button                  Accept
│  └─ element .panel .new
│     ├─ text .title             Find the lost wolf
│     ├─ element .reward
│     │  ├─ text .amount         5
│     │  └─ text                 emeralds
│     └─ button                  Accept
└─ text                          Come back tomorrow.
```

Keep the map nearby, because every selector in this lesson chooses elements from it. **Leave the game and the Quest
board window open too.** From here on, put each new rule at the end of `quests.css`, then save the file. The window
changes without restarting the game.

---

## Test the basic selectors

You know what each basic selector does. Now let's see them choose elements on your own board.

### 1. Test any selector

Some of the board's elements are invisible, such as the ones that hold the rewards. So we'll use the rule with the red
lines to show every element:

```css
* {
    outline: 2px solid red;
}
```

An outline doesn't take up any space, so the board's layout stays the same. On its own, `*` isn't limited to your page.
It also chooses any elements that CrystalGUI puts around your page.

**You should see:** red lines along the edges of every piece of text, both buttons, and the elements that hold them. You
can now see the container around each reward, which is `.reward` on the map. There's no line around the word *Accept*
itself, because it's one of its button's **parts**. CrystalGUI makes those for you, and an ordinary selector can't
choose them.

**If you don't:** look in the game's log for `CrystalGUI hot reload: mymod:ui/styles/quests.css`. If it's there, compare
your rule with the one above, and check that its selector is only `*`. If it isn't, check that you saved the right
`quests.css`.

We'll call this the **test rule**, because you can use it to **test any selector**. Change only its selector, then save.
The red lines move to the elements that the new selector chooses. **Before you try each of these, use the map to guess
where the red lines will be:**

| Selector | Where the red lines are |
|---|---|
| `text` | around all eight pieces of text. Four of their red lines are much wider than the words, as explained below |
| `button` | around both **Accept** buttons |
| `.panel` | around both panels |
| `.title` | around both titles **and** the empty space after their words, up to the gap before the reward |
| `#quests` | around the one container that holds both panels |
| `#heading` | around *Wolf quests*, and right across the board inside its padding |

**A red line goes around the whole element, which can be wider than its words.** *Wolf quests* and *Come back tomorrow.*
are elements in a column, so each one is as wide as the space inside the board. The titles have `flex-grow: 1`, so each
one fills the empty space in its row.

You've now seen all four basic selectors at work. Delete the test rule before you go on. You can put it back at the end
of `quests.css` whenever you want to test a selector.

---

## Choose an element more exactly

Sometimes, one basic selector chooses more than you want. Here, you'll put several together to describe one element more
exactly.

### 2. See why one class isn't always enough

*Find the lost wolf* is a new quest, so let's put a gold border around its panel. In the Java, that panel has the class
`new`. **This rule won't work how we want yet**, and you'll fix it in the next step:

```css
.new {
    border: 2px solid gold;
}
```

Look for `.new` on the map before you save. **Which elements will get a gold border?**

**You should see:** the *Find the lost wolf* panel gets a gold border, as we wanted. But so does the *10* in *Feed the
wolves*, because it has the class `new` too.

**If you don't:** check that the rule says `.new`, with a dot and all lowercase letters.

The rule did exactly what it says: ***"Find every element with the class new."*** It's like telling the decorator to
paint everything with a blue sticker, when you only meant the **doors** with one. We only want the new **panel**, so the
selector has to say both.

### 3. Choose an element that has both classes

In `quests.css`, change `.new` to `.panel.new`, and leave the rest of the rule as it is:

```css
.panel.new {
    border: 2px solid gold;
}
```

**There's nothing between `.panel` and `.new`, not even a space.** That means they both describe **the same element**.
The rule now says ***"Find every element that has both the class panel and the class new, and give it a gold border."***
In Java, these two lines give both classes to the *Find the lost wolf* panel:

```java
panel.addClass("panel");        // in questPanel(...)
findPanel.addClass("new");      // in the constructor
```

They're both about **the same element**. `questPanel(...)` makes the panel and gives it the class `panel`. Then the
constructor calls that panel `findPanel`, and adds the class `new`.

Three elements have at least one of those classes, but only one has both:

| Element | Has `panel`? | Has `new`? | Does `.panel.new` choose it? |
|---|---|---|---|
| the *Feed the wolves* panel | yes | no | no |
| the *10* in *Feed the wolves* | no | yes | no |
| the *Find the lost wolf* panel | yes | yes | **yes** |

**You should see:** only the *Find the lost wolf* panel has a gold border. The border around *10* is gone.

**If you don't:** look for a space between `.panel` and `.new`, and delete it. With a space, the selector means
something different, which you'll learn in step 5.

You told CSS which of the two panels you meant, without changing any Java.

### 4. Combine a type, a class and an id

You can combine types, classes and ids in the same way. Let's highlight the reward that's gone up. *10* is the only
**text** with the class `new`, because the other element with that class is a panel. So we can combine its type with its
class, like *every **door** with a blue sticker*:

```css
text.new {
    background: darkgreen;
}
```

This says ***"Find every text element that also has the class new, and make its background dark green."*** In Java, *10*
is made with `new UIText(...)`, so its type is `text`. Then `feedAmount.addClass("new")` gives it the class.

**You should see:** a dark green background behind *10*, and nowhere else.

**If you don't:** check that `text` comes first, with no space between it and the dot. In `.newtext`, CSS can't tell
where the class ends and the type starts, so it looks for one class called `newtext`.

**You can combine types, classes and ids in any of these ways.** This table shows what each one chooses on our board:

| What you combine | Example | In words | It chooses |
|---|---|---|---|
| a type and a class | `text.amount` | text with the class `amount` | *10* and *5* |
| a type and an id | `text#heading` | the text with the id `heading` | *Wolf quests* |
| two classes | `.amount.new` | elements with both classes | *10* |
| a class and an id | `#heading.new` | the element with the id `heading`, when it also has the class `new` | nothing yet, because *Wolf quests* doesn't have that class |
| a type and two classes | `text.amount.new` | text with both classes | *10* |
| a type, an id and a class | `text#heading.new` | the text with the id `heading`, when it also has the class `new` | nothing yet, for the same reason |

These rules cover them all:

- **Don't put anything between them.** They all describe the same element.
- **Put the type first.** You can put classes and ids in any order. `.amount.new` and `.new.amount` choose the same
  elements, and so do `#heading.new` and `.new#heading`.
- **Use as many classes as you like,** such as `.panel.new.popular`. The element has to have all of them.
- **You can't combine two types, or two different ids.** An element only has one type and one id. `textbutton` isn't two
  types. It's one type called `textbutton`.
- **You don't need `*` here.** `*.amount` chooses the same elements as `.amount`.

`#heading.new` is useful when Java adds a class and takes it away again. The rule then only changes the heading while it
has that class. If a selector doesn't choose anything, that isn't a mistake, so the log doesn't mention it.

You can now describe an element by its type, its id and any of its classes, all at once.

---

## Choose elements inside other elements

So far, every selector has described only the elements it changes. You can also say which elements they have to be
**inside**. First, let's see what *inside* means in Java.

### What *inside* means in Java

**`append(...)` puts elements directly inside another element.** These two lines are from `questPanel(...)`, in your
`QuestBoard.java`. They aren't next to each other there, and you don't need to change them:

```java
reward.append(amount, new UIText("emeralds"));
panel.append(title, reward, new Button("Accept"));
```

You can read these as sentences too:

- **`reward.append(...)`** says *"Put the amount and the word emeralds directly inside the reward."*
- **`panel.append(...)`** says *"Put the title, the reward and an Accept button directly inside the panel."*

Here's the *Feed the wolves* panel that they make. Beside each element is the Java that put it there. In that Java,
`...` stands for the other elements in the same line:

```text
panel
├─ title          Feed the wolves    panel.append(title, ...)
├─ reward                            panel.append(..., reward, ...)
│  ├─ amount      10                 reward.append(amount, ...)
│  └─ text        emeralds           reward.append(..., new UIText("emeralds"))
└─ button         Accept             panel.append(..., new Button("Accept"))
```

Now find *10*. `reward` appended it, and `panel` didn't. **So is *10* inside the panel?** Yes. It's inside the reward,
and the reward is inside the panel. Think of the house again. If a cupboard is in the kitchen, the shelves inside that
cupboard are in the kitchen too.

So there are two ways to be inside a container:

- **Directly inside** means that the container appended the element itself, so there's no other element in between. The
  title is directly inside the panel. *10* isn't, because the reward is in between. It's directly inside the **reward**.
- **Anywhere inside** means that the element is directly inside the container, **or** inside another element that's
  inside it. It doesn't matter how many elements are in between. The title and *10* are **both** anywhere inside the
  panel.

| Element | The Java that puts it there | Is it directly inside the panel? | Is it anywhere inside the panel? |
|---|---|---|---|
| *Feed the wolves* | `panel.append(title, ...)` | **yes** | **yes** |
| *10* | `reward.append(amount, ...)`, and `panel.append(..., reward, ...)` | no, because the reward is in between | **yes** |
| *Wolf quests* | `append(heading, ...)` | no | no |

In the last row, `append(...)` has no name in front of it. It's in `QuestBoard`'s constructor, so it puts elements
directly inside the board.

**If an element is directly inside a container, it's always anywhere inside it too.** But as *10* shows, an element can
be anywhere inside a container without being *directly* inside it. In the next two steps, you'll use both in CSS.

### 5. Choose elements anywhere inside another element

All the text is gold, so nothing stands out. Let's make the text in the panels cream, and keep *Wolf quests* and *Come
back tomorrow.* gold. `text` would choose all of it, but only the text we want to change is **inside a panel**:

```css
.panel text {
    color: #f4e9d8;
}
```

**The space between `.panel` and `text` means *anywhere inside*.** Read it as ***"Find every text element anywhere
inside an element with the class panel, and make its text cream."*** The rule changes the text, not the panel. **A
selector always changes the elements at its right-hand end.** Everything to the left says which elements they have to be
inside.

Here's a shorter version of the Java, with what `.panel text` does to each piece of text:

```java
panel.append(title, reward);     // title: chosen, because it's directly inside the panel
reward.append(amount);           // amount: chosen too, because the reward is inside the panel
```

On the decorator's list, this would be *Paint every shelf in the kitchen*. That includes the shelves on the walls
**and** the ones inside the cupboards. The title is like a shelf on the wall. The amount is like a shelf inside a
cupboard.

There are now two rules for that text's colour. `text` says gold, and `.panel text` says cream. **The more specific
selector wins.** That depends on the types, classes and ids in the **whole** selector. `text` only has a type, but
`.panel text` has a class too, so it wins. The space between them doesn't count.

**You should see:** both titles, both amounts and both *emeralds* turn cream. *Wolf quests* and *Come back tomorrow.*
stay gold. The words on the **Accept** buttons don't change.

**If you don't:** check the space between `.panel` and `text`, and the dot before `panel`. Without the space,
`.paneltext` is one class.

### 6. Choose elements directly inside another element

Now let's underline both titles, but not the rewards. The titles and the rewards are all inside the panels, so a space
would choose all of them. But in Java, each panel appends its title **itself**. The amounts and *emeralds* are appended
by the reward instead. That's the difference we need:

```css
.panel > text {
    text-decoration-line: underline;
}
```

`>` means *directly inside*, so this says ***"Find every text element directly inside an element with the class panel,
and underline it."*** For the decorator, it's *Paint every shelf in the kitchen, but not the ones inside the cupboards*.
**Before you save, look at the map. Which text will be underlined?**

**You should see:** only *Feed the wolves* and *Find the lost wolf* are underlined. Here's the same Java as in step 5,
but this time with what `.panel > text` does:

```java
panel.append(title, reward);     // title: chosen, because the panel appended it
reward.append(amount);           // amount: not chosen, because the reward appended it, not the panel
```

Here are both selectors side by side:

| Text | The Java that puts it there | Does `.panel text` choose it? | Does `.panel > text` choose it? |
|---|---|---|---|
| *Feed the wolves* and *Find the lost wolf* | `panel.append(title, ...)` | **yes** | **yes** |
| *10*, *5* and both *emeralds* | `reward.append(amount, new UIText("emeralds"))` | **yes** | no, because it's directly inside `.reward` |
| *Wolf quests* and *Come back tomorrow.* | `append(heading, ..., new UIText("Come back tomorrow."))` | no | no |

**If you don't:** check for the `>`. Without it, the rule also underlines the amounts and *emeralds*. The spaces around
`>` don't matter, so `.panel>text` is the same.

**`>` doesn't count either, so it doesn't make a selector more specific.** `.panel text` and `.panel > text` are
equally specific, because each has one class and one type. If they disagreed about the same property, the one lower down
in the file would win. [Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md)
explains how CrystalGUI compares selectors.

You could also use `.title` to underline both titles. `.panel > text` is useful when the elements you want don't have a
class of their own.

### 7. Choose everything inside an element

Each quest's title should stand out more than its reward, so let's make all the reward's text smaller. You might try
`.reward { font-size: 16px; }`, but the text would stay the same size. CrystalGUI's default CSS rules, called **built-in
styles**, give every element its own `font-size`. That means the text doesn't use the reward's. **So we need to choose
the elements inside the reward, not the reward itself.**

In Java, `reward.append(amount, new UIText("emeralds"))` puts only those two elements inside each reward. We want to
choose both, and `*` can do that. You can use any kind of selector on either side of a space or `>`, even `*`:

```css
.reward * {
    font-size: 16px;
}
```

This says ***"Find every element anywhere inside an element with the class reward, and make its text 16px."*** `.reward`
itself is on the left of the space, so the rule doesn't choose it. If you add another piece of text to the reward later,
this rule will choose that too.

**You should see:** *10*, *5* and both *emeralds* get smaller. The titles and the words on the buttons stay the same
size.

**If you don't:** check the space before `*`. Without it, `.reward*` chooses the containers with the class `reward`, so
the text inside them stays the same size.

`*` can mean any element, so **it doesn't make a selector more specific.** `.reward *` is only as specific as `.reward`.

### 8. Build and read a longer selector

Now let's put all of this together. We'll make the **new quest's** reward gold, but leave the other reward alone:

```css
.panel.new > .reward text {
    color: gold;
}
```

This looks harder than the others, but you already know everything in it. **Start at the right-hand end, then move left,
one space or `>` at a time:**

1. `text` means every text element. **These are the elements that will change.**
2. The space before it means that they have to be anywhere inside `.reward`. In Java, `reward.append(...)` put them
   there.
3. The `>` means that `.reward` has to be directly inside `.panel.new`. In Java, `panel.append(title, reward, ...)` put
   it there.
4. In `.panel.new`, there's nothing between the two classes, so one element needs both of them. In Java, the *Find the
   lost wolf* panel gets them from `panel.addClass("panel")` and `findPanel.addClass("new")`.

Together, they say: ***"Find every text element anywhere inside a reward that's directly inside a new panel, and make it
gold."*** You can keep adding selectors in this way for as long as you need to.

**You should see:** *5* and the *emeralds* beside it turn gold. *10* and its *emeralds* stay cream, because the *Feed
the wolves* panel doesn't have the class `new`.

**If you don't:** check that there's no space in `.panel.new`, but there is one before `text`.

**Each space or `>` only describes the two selectors beside it.** With three selectors, there are four ways to use
spaces and `>`. Here they are, using the same three selectors each time:

| Selector | In words | It chooses |
|---|---|---|
| `.board .panel text` | text anywhere inside a panel that's anywhere inside the board | all six pieces of text in the panels |
| `.board .panel > text` | text directly inside a panel that's anywhere inside the board | *Feed the wolves* and *Find the lost wolf* |
| `.board > .panel text` | text anywhere inside a panel that's directly inside the board | nothing. `quests.append(feedPanel, findPanel)` puts the panels directly inside `#quests`, not the board |
| `.board > .panel > text` | text directly inside a panel that's directly inside the board | nothing, for the same reason |

You can now build a selector with several containers, and read it back. However long it is, start at the right-hand end
and take one space or `>` at a time.

---

## Use several selectors, and tell them apart

You know how to describe an element, and how to say which elements it has to be inside. Now you'll use several selectors
in one rule, then see how much difference one space can make.

### 9. Use one rule for several selectors

Let's add the same shadow to the heading and both titles. They have different selectors, but you don't need to write the
same rule twice. On the decorator's list, you could write *Paint the front door **and** everything with a blue sticker*.
In CSS, put a comma between the selectors:

```css
#heading,
.title {
    text-shadow: 2px 2px 0px black;
}
```

**The comma means *and also*,** so this rule says ***"Find the element with the id heading, and also every element with
the class title. Give them all a black text shadow."*** The first `2px` moves the shadow right, the second moves it
down, and `0px` keeps its edges sharp. Each selector is on its own line so the list is clear, but `#heading, .title`
works in the same way.

An element only has to match one of the selectors. They can match different Java too: *Wolf quests* has its id from
`heading.setId("heading")`, and each title has its class from `title.addClass("title")`. The elements don't have to be
inside each other.

**You should see:** black shadows below and to the right of *Wolf quests*, *Feed the wolves* and *Find the lost wolf*.
No other text has one.

**If you don't:** check the comma. Without it, `#heading .title` looks for titles *inside* the heading, and there aren't
any.

**Each selector in the list is completely separate,** so a container before the first one doesn't count for the others.
For example, suppose you want to choose only the new quest's title and amount:

| Selector | It chooses |
|---|---|
| `.panel.new .title, .amount` | *Find the lost wolf*, but **both** amounts. The second selector is only `.amount` |
| `.panel.new .title, .panel.new .amount` | *Find the lost wolf* and *5*, as you wanted |

If CrystalGUI can't use one selector in the list, it skips only that one. The log has a message with
`Dropping the rule for` in it, followed by that selector.

### 10. Tell similar selectors apart

One space can completely change what a selector chooses. These four selectors use the same two classes, but what's
between them is different each time. **Look at the map, and guess what each one chooses:**

1. `.panel.new`
2. `.panel .new`
3. `.panel > .new`
4. `.panel, .new`

Now check your guesses. Put the test rule from step 1 back at the end of `quests.css`, with the first selector:

```css
.panel.new {
    outline: 2px solid red;
}
```

Save it, then change only its selector to the second one and save again. Do the same for the other two.

**You should see:** red lines around different elements each time:

| Selector | What's between the classes | What it means | Where the red lines are |
|---|---|---|---|
| `.panel.new` | nothing | one element with **both** classes | around the *Find the lost wolf* panel. The red line covers its gold border |
| `.panel .new` | a space | an element with the class `new` **anywhere inside** one with the class `panel` | around *10* |
| `.panel > .new` | `>` | an element with the class `new` **directly inside** one with the class `panel` | nowhere. *10* is directly inside `.reward`, not `.panel` |
| `.panel, .new` | a comma | every element with the class `panel`, **and also** every element with the class `new` | around both panels, and around *10* |

**If you don't:** check that you only changed the selector, and that it's exactly the same as the one in the list.
Compare the spaces too.

If you guessed all four, you can read the most important part of CSS. If any of them surprised you, find the chosen
elements on the map and follow their lines up to the top. That works for any selector. **Now delete the test rule.**

---

## Choose elements by their order and by what's around them

So far, a selector has chosen an element by its own type, class or id, and by what it's inside. Now you'll choose
elements by where they come in their container, by what comes before them, by what they **don't** have, and by what's
inside them. None of these steps change any Java.

**The elements directly inside a container are in an order: the order that `append(...)` put them in.** For example,
`quests.append(feedPanel, findPanel)` puts *Feed the wolves* first and *Find the lost wolf* second. On the map, the
elements directly inside the same container are in that order, from top to bottom.

### 11. Choose the first or last element in a container

A list often treats its first or last item differently, such as a line under every quest except the last. Put the test
rule back at the end of `quests.css`, with this selector:

```css
#quests > :first-child {
    outline: 2px solid red;
}
```

**`:first-child` means *"the first element directly inside its container"*.** It starts with a colon, and you can add
it to any type, class, id or `*`. Read the whole selector as ***"Find the element directly inside #quests that comes
first in it."*** Here, `:first-child` is on its own, so it means `*:first-child`.

**You should see:** a red line around the *Feed the wolves* panel. Now change `:first-child` to `:last-child` and save.
The red line moves to *Find the lost wolf*.

**If you don't:** check the colon before `first-child`. If there are red lines inside the panels too, check for the
`>`. Without it, `#quests :first-child` chooses the first element in every container anywhere inside `#quests`.

**`:first-child` doesn't mean *"the first one this selector finds"*.** It asks each element whether it comes first in
its own container. **Look at the map, and guess what this one chooses:** `.board text:first-child`.

**You should see:** red lines around *Wolf quests*, both titles, *10* and *5*. Each of them is the first element
directly inside its own container: the board, a panel or a reward.

### 12. Choose an element by its number in the order

`:first-child` and `:last-child` only reach the ends. **`:nth-child()` chooses by a number**, counting from 1. Change
the test rule's selector to this:

```css
.panel > :nth-child(2) {
    outline: 2px solid red;
}
```

***"Find each element directly inside a panel that comes second in it."*** In each panel, the title is first, the
reward is second and the button is third.

**You should see:** red lines around both rewards, *10 emeralds* and *5 emeralds*.

**If you don't:** check that the number is in brackets, with no space before them: `:nth-child(2)`.

The brackets can also hold a pattern. Here are three, and
[Every way to combine selectors](#every-way-to-combine-selectors) at the end of this lesson lists them all:

| In the brackets | It counts | On this board, `#quests > :nth-child(...)` chooses |
|---|---|---|
| `odd` | the 1st, 3rd, 5th and so on | *Feed the wolves* |
| `even` | the 2nd, 4th, 6th and so on | *Find the lost wolf* |
| `3n + 1` | every third one, starting from the 1st: the 1st, 4th, 7th and so on | *Feed the wolves* |

**To count only one type, use `:nth-of-type()` instead.** The board has three elements directly inside it: *Wolf
quests*, `#quests` and *Come back tomorrow.* Try these two selectors, and compare them:

| Selector | It counts | Where the red lines are |
|---|---|---|
| `.board > text:nth-child(2)` | every element directly inside the board. It has to be the 2nd **and** be text | nowhere. The 2nd is `#quests`, which isn't text |
| `.board > text:nth-of-type(2)` | only the text directly inside the board | around *Come back tomorrow.*, the 2nd piece of text |

`:first-of-type` and `:last-of-type` count in the same way. **Delete the test rule** when you're done.

### 13. Choose an element by what comes before it

*Come back tomorrow.* is gold, like everything else outside the panels. Let's make it a softer colour. It doesn't have a
class or an id, but it comes after *Wolf quests* in the board. Add this rule at the end of `quests.css`:

```css
#heading ~ text {
    color: tan;
}
```

**`~` means *"anywhere after it, in the same container"*.** ***"Find every piece of text that comes anywhere after the
element with the id heading, and is directly inside the same container. Make it tan."*** On the map, *Wolf quests* and
*Come back tomorrow.* are both directly inside the board, with `#quests` between them. In Java, they're both in the
board's `append(heading, quests, new UIText("Come back tomorrow."))`.

**You should see:** *Come back tomorrow.* turns a light, sandy brown. *Wolf quests* stays gold, because it doesn't come
after itself. The text in the panels doesn't change, because it isn't directly inside the board.

**If you don't:** check the `~`, and that `#heading` is spelled as it is in `heading.setId("heading")`.

**`+` means *"straight after it"*,** with nothing in between. Put the test rule back with `.panel + .panel`, then try
`#heading + text`:

| Selector | In words | Where the red lines are |
|---|---|---|
| `.panel + .panel` | a panel that comes straight after another panel, in the same container | around *Find the lost wolf* |
| `#heading + text` | text that comes straight after the heading | nowhere. `#quests` comes straight after the heading, not text |
| `#heading + #quests` | the element with the id `quests`, straight after the heading | around `#quests` |

**Both `+` and `~` only look at elements directly inside the same container.** The title in each panel comes after the
heading on the screen, but it's in a different container, so `#heading ~ .title` doesn't choose it. Delete the test
rule.

### 14. Leave elements out with `:not()`

Sometimes it's easier to say what you **don't** want. **`:not()` chooses elements that don't match what's in its
brackets.** Put the test rule back with this selector:

```css
.panel text:not(.title) {
    outline: 2px solid red;
}
```

***"Find the text anywhere inside a panel, but not the text with the class title."***

**You should see:** red lines around *10*, *5* and both *emeralds*, but not around the titles. **Before you try the next
two, guess where their red lines will be:**

| Selector | Where the red lines are |
|---|---|
| `.panel:not(.new)` | around *Feed the wolves*, the only panel without the class `new` |
| `.panel text:not(.title, .amount)` | around both *emeralds*. With a comma, it leaves out anything that matches either one |

**If you don't:** check that the colon comes straight after `text`, with no space. `.panel text :not(.title)` has a
space, so it chooses elements **inside** the text, and there aren't any.

### 15. Choose an element by what's inside it with `:has()`

In step 2, the class `new` caused a problem, because it's on the amount in *Feed the wolves*, not on its panel. Its
reward has gone up, so let's mark that whole panel with a gold line down its left side. Delete the test rule, and add
this rule at the end of `quests.css`:

```css
.panel:has(.amount.new) {
    border-left: 4px solid gold;
}
```

**`:has()` chooses an element by what's inside it.** ***"Find every panel that has an element with both of the classes
amount and new anywhere inside it. Give it a gold line down its left side."*** The panel is the element that changes,
not the amount.

**You should see:** a gold line down the left side of the *Feed the wolves* panel. *Find the lost wolf* doesn't get one,
because its amount, *5*, isn't new.

**If you don't:** check that `.amount.new` has no space in it. With a space, `.amount .new` looks for something inside
the amount.

**Without `+` or `~`, `:has()` only looks inside the element.** **Guess what `.panel:has(.new)` chooses,** then check
with the test rule:
only *Feed the wolves*. *Find the lost wolf* has the class `new` itself, but nothing inside it does.

What's in the brackets can start with `>`, `+` or `~`, to look somewhere else:

| Selector | It chooses panels that have... | Where the red lines are |
|---|---|---|
| `.panel:has(> .title)` | a title **directly** inside them | around both panels |
| `.panel:has(+ .panel)` | another panel straight **after** them | around *Feed the wolves* |

**Use the narrowest one that works.** Whenever something inside a panel changes, CrystalGUI checks its `:has()` again.
`> .title` only looks at what's directly inside the panel, not at everything inside it. Delete the test rule.

### 16. Write a list inside a selector with `:is()` and `:where()`

In step 9, `.panel.new .title, .panel.new .amount` repeated `.panel.new`. **`:is()` takes a list, and chooses anything
that matches one of them.** Put the test rule back with this selector:

```css
.panel.new :is(.title, .amount) {
    outline: 2px solid red;
}
```

***"Find anything with the class title, or with the class amount, anywhere inside a new panel."*** It's the same as the
two selectors from step 9, but `.panel.new` is only written once.

**You should see:** red lines around *Find the lost wolf* and *5*.

**If you don't:** check the space before `:is`, and the comma in the brackets. Without the space, `.panel.new:is(...)`
looks for one element that's a new panel **and** a title or an amount, and there isn't one.

**`:where()` chooses exactly the same elements as `:is()`.** Change `:is` to `:where`, and the red lines stay where they
are. The difference is how specific the selector is, which decides which rule wins when two disagree.
[Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md) explains it. **Delete the
test rule.**

Your board now has a soft brown *Come back tomorrow.*, and a gold line on the quest whose reward has gone up. **Neither
of them needed a class or any Java.**

---

## More about types and classes

You can now choose any element on your board. Let's go back to the Java that your selectors match. You'll find out where
types come from, make your own kind of panel, then change a class while the app is open. Steps 18 and 19 change your
Java, so you'll need to restart the game after each one.

### 17. Find any element's type

So far, this lesson has told you each type, such as `text` and `button`. CrystalGUI has many more kinds of elements. To
write a rule for one, such as a slider, you need to know its type. Let's find the type of `Button`. You already know
what it should be, so you can check your answer.

In `QuestBoard.java`, open the `Button` Java class. In IntelliJ, hold **Ctrl** (**⌘** on a Mac) and click `Button`.
Then look for `NAME` in the file that opens.

**You should see:** this line:

```java
public static final Name NAME = Name.of("button");
```

The word in quotes is the type, so CSS calls this kind of element `button`. You can find the type of any other element
in the same way. In `Slider`, for example, the line says `Name.of("slider")`.

**If you don't:** look at the `package` line near the top of the file. It should say `com.crystalgui.widget.control`.
Some versions of Minecraft have a Java class called `Button` too, but it isn't a CrystalGUI element.

**Some Java classes don't have a `NAME`.** If you can't find one, open the Java class after `extends`, and look there. A
Java class with no `NAME` normally uses the type of the one it extends. Your `QuestBoard` has no `NAME` and extends
`UIElement`, so its type is `element`.

**If a Java class has its own `NAME`, its elements only have that one type.** `Dropdown` extends `Button`, but its
`NAME` is `dropdown`. A rule for `button` doesn't choose it. To style both, use `button, dropdown`.

[Element types](../reference/element-types.md#elements-you-can-use) lists the types of the elements you can use, so you
can look them up there too.

### 18. Make your own kind of panel

So far, `questPanel(...)` adds the class `panel` to each panel. If you made another quest panel in a different
file and forgot that line, `.panel` wouldn't choose it. Let's make a Java class for quest panels that always adds the
class for you.

Put it in `src/main/java/com/example/mymod/QuestPanel.java`:

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;

public class QuestPanel extends UIElement {

    public QuestPanel() {
        addClass("panel");
    }
}
```

The constructor runs every time you make a `QuestPanel`, so **every one starts with the CSS class `panel`.** If other
Java classes extend `QuestPanel`, their elements get this CSS class too, because their constructors always run this one.

Now use it on the board. In `QuestBoard.java`, find these two lines in `questPanel(...)`:

```java
        UIElement panel = new UIElement();
        panel.addClass("panel");
```

Replace them with this line:

```java
        UIElement panel = new QuestPanel();
```

Restart the game, then open **Quest board** again.

**You should see:** the board looks exactly the same. That's right. Both panels still have the class `panel`, but now
`QuestPanel` adds it. `QuestPanel` has no `NAME`, so the panels' type is still `element`, and your map hasn't changed
either.

**If you don't:** if the panels have lost their lighter brown background, check for `addClass("panel")` in
`QuestPanel`'s constructor, with no dot.

**You can also give your own kind of element its own type.** You don't need to here, because `.panel` already chooses
every quest panel. **So don't change your file.** Here's how `QuestPanel` would look with its own type. You pass the
type to `super(...)`. Give it two names, your mod's id and then the type's own name, so it can't be the same as another
mod's type:

```java
package com.example.mymod;

import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;

public class QuestPanel extends UIElement {

    public static final Name NAME = Name.of("mymod", "quest-panel");

    public QuestPanel() {
        super(NAME);
        addClass("panel");        // it can still have a class too
    }
}
```

With this version, `mymod|quest-panel` in CSS would choose every `QuestPanel`, but `element` wouldn't choose them any
more. **In CSS, put `|` between the two names.** `quest-panel` on its own wouldn't choose them, because the type is in
your mod's namespace, not CrystalGUI's. Use only lowercase letters, numbers, `-` and `_` in each name, and start each
one with a letter.

> [!WARNING]
> **Don't write `mymod:quest-panel` in CSS.** In a selector, CrystalGUI thinks `:quest-panel` is a state, so it skips the
> rule. The log has a message with `Dropping the rule for 'mymod:quest-panel'` in it. Use `|`, as in
> `mymod|quest-panel`.

**A new type doesn't get the old type's default CSS rules,** which are called
[built-in styles](03-change-the-built-in-styles.md#what-built-in-styles-are). For example, if your Java class extends
`Button` and has its own type, the built-in rules for `button` don't choose it, so it loses its colours and padding. To
keep them, don't give it a type. Use `addClass(...)` instead.

### 19. Change a class while the app is open

If you press **Accept** now, nothing on the board changes. Players can't tell which quests they've accepted. Let's make
a quest's panel green once they accept it. **Java will add a class to the panel, and CSS will say how that class
looks.** It's like putting on a sticker.

In `QuestBoard.java`, find this line in `questPanel(...)`:

```java
        panel.append(title, reward, new Button("Accept"));
```

Replace it with these three lines:

```java
        Button accept = new Button("Accept");
        accept.onPressed.connect(() -> panel.addClass("accepted"));
        panel.append(title, reward, accept);
```

- **`accept.onPressed.connect(...)`** runs the code after `->` each time a player presses that **Accept** button.
- **`panel.addClass("accepted")`** adds the class `accepted` to that button's panel. If the panel already has the class,
  nothing happens.

Then add this rule at the end of `quests.css`:

```css
.panel.accepted {
    background: darkolivegreen;
}
```

This says ***"Find every element that has both the class panel and the class accepted, and make its background dark
olive green."*** It has two classes, so it's more specific than the `.panel` rule that makes the panels brown. When Java
adds or removes a class, CrystalGUI checks which rules now choose that element and the elements inside it, so you don't
need to do anything else. Restart the game, open **Quest board**, then press **Accept** on either quest.

**You should see:** both panels are brown when the board opens. When you press **Accept**, that quest's panel turns dark
olive green. The other panel doesn't change. If you accept *Find the lost wolf*, it keeps its gold border, because its
panel still has the class `new` too.

**If you don't:** check that Java says `addClass("accepted")`, with no dot, and that CSS says `.panel.accepted`, with no
space. If you had to change the Java, restart the game. Otherwise, save `quests.css`.

**Java decides when the panel has the class, and CSS decides how it looks.** It's like the house: Java builds it, and
CSS decorates it. These are the methods you can use to change or check a class:

| In Java | What it does |
|---|---|
| `panel.addClass("accepted")` | adds the class |
| `panel.removeClass("accepted")` | removes the class |
| `panel.toggleClass("accepted", true)` | adds the class. With `false`, it removes it |
| `panel.hasClass("accepted")` | says whether the element has the class |
| `panel.toggleClass("accepted", !panel.hasClass("accepted"))` | adds the class if it isn't there, and removes it if it is |

Your quest board is finished, and it shows players which quests they've accepted!

---

## What a selector can't choose

- **The parts of an element.** CrystalGUI makes some elements, such as buttons and sliders, from smaller elements called
  **parts**. For example, the word *Accept* is a part of its button, so `.panel text` doesn't choose it. [Use ::part()
  to style the parts of an element, such as a slider's handle](07-style-element-parts-with-part.md) shows how to change
  it.
- **An element by an attribute.** In a web browser, `[...]` chooses elements by what's written in their HTML, such as
  `[disabled]`. CrystalGUI doesn't support it, and the log says
  `Dropping the rule for '[disabled]': attribute selectors aren't supported. Use a class or ':state()'`. Use a class,
  as `QuestBoard` does with `new`. [Use states to style elements when they're hovered, pressed or
  disabled](06-style-hovered-pressed-and-disabled-states.md) explains `:state()`.

---

## Try it yourself

1. Give only the **Accept** button in *Find the lost wolf* a gold background and dark text. Put your rule at the end of
   `quests.css`. **You don't need to change any Java.**
2. Turn *Wolf quests* and *Come back tomorrow.* light blue, but don't change any text in the panels. Add another rule
   after your first one.
3. **What would `.reward.new` choose? And `.reward .new`?** Work it out from the map first. Then check with the test
   rule.

<details>
<summary>Answer</summary>

**1.** The button is inside the panel with both classes:

```css
.panel.new button {
    color: #2b2118;
    background: gold;
}
```

**2.** On the map, *Wolf quests* and *Come back tomorrow.* are the only text directly inside the board:

```css
.board > text {
    color: lightblue;
}
```

**3.** `.reward.new` doesn't choose anything, because no element has both classes. `.reward .new` chooses *10*, because
it has the class `new`, and it's inside a `.reward`. To check, put each one in the test rule:

```css
.reward .new {
    outline: 2px solid red;
}
```

**You should see:** a gold **Accept** button with dark text in *Find the lost wolf*, and light blue *Wolf quests* and
*Come back tomorrow.* With `.reward .new`, there's a red line around *10*. With `.reward.new`, there aren't any red
lines.

**If you don't:** compare the spaces, dots and `>` in your selectors with the ones above.

Before you use the quest board for anything else, delete these three rules. Then it'll match the finished files below.

</details>

---

## The finished files

If your quest board looks different, compare your files with these.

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

#heading ~ text {
    color: tan;
}

.panel:has(.amount.new) {
    border-left: 4px solid gold;
}

.panel.accepted {
    background: darkolivegreen;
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
        accept.onPressed.connect(() -> panel.addClass("accepted"));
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

## Every way to combine selectors

You don't have to read this section now. It's here for when you need to look up a combination. The examples choose
elements on the quest board's [map](#set-up-the-quest-board). They leave out any elements that CrystalGUI puts around
the page. To see what one chooses, put it in the test rule from [step 1](#1-test-any-selector).

### What goes between selectors

In the Java here, `title` and `amount` are both pieces of text:

| What goes between them | What it means | Example | In Java |
|---|---|---|---|
| nothing | they all describe the **same element**. [Step 4](#4-combine-a-type-a-class-and-an-id) lists every combination | `.panel.new` | `panel.addClass("panel")` and `panel.addClass("new")`. It chooses `panel` |
| a space | the second one has to be **anywhere inside** the first, which includes directly inside it | `.panel text` | `panel.append(title, reward)` and `reward.append(amount)`. It chooses `title` **and** `amount` |
| `>` | the second one has to be **directly inside** the first | `.panel > text` | `panel.append(title, reward)` and `reward.append(amount)`. It **only** chooses `title` |
| `+` | the second one comes **straight after** the first, directly inside the same container | `#heading + #quests` | `append(heading, quests, ...)` in `QuestBoard`. It chooses `quests` |
| `~` | the second one comes **anywhere after** the first, directly inside the same container | `#heading ~ text` | `append(heading, quests, new UIText("Come back tomorrow."))`. It chooses *Come back tomorrow.* |
| a comma | the rule is for the first one, **and also** the second | `#heading, .title` | `heading.setId("heading")` and `title.addClass("title")`. It chooses both |

For a space or `>`, `panel` needs the class `panel` too, from `panel.addClass("panel")`.
[What *inside* means in Java](#what-inside-means-in-java) explains the difference between them.

### Every pair with a space or `>`

You can use a type, a class, an id or `*` on either side of a space or `>`. Here's each kind of container with each kind
of element inside it:

**Anywhere inside, with a space:**

| Container | Element inside it | Selector | It chooses |
|---|---|---|---|
| type | type | `element text` | all eight pieces of text |
| type | class | `element .amount` | *10* and *5* |
| type | id | `element #heading` | *Wolf quests* |
| type | `*` | `element *` | every element inside the board |
| class | type | `.panel text` | the six pieces of text in the panels |
| class | class | `.panel .amount` | *10* and *5* |
| class | id | `.board #heading` | *Wolf quests* |
| class | `*` | `.panel *` | everything inside both panels |
| id | type | `#quests text` | the six pieces of text in the panels |
| id | class | `#quests .amount` | *10* and *5* |
| id | id | `#quests #heading` | nothing. The heading isn't inside `#quests` |
| id | `*` | `#quests *` | both panels, and everything inside them |
| `*` | type | `* text` | all eight pieces of text |
| `*` | class | `* .amount` | *10* and *5* |
| `*` | id | `* #heading` | *Wolf quests* |
| `*` | `*` | `* *` | every element that's inside another one |

**Directly inside, with `>`:**

| Container | Element inside it | Selector | It chooses |
|---|---|---|---|
| type | type | `element > text` | all eight pieces of text |
| type | class | `element > .amount` | *10* and *5* |
| type | id | `element > #heading` | *Wolf quests* |
| type | `*` | `element > *` | every element inside the board |
| class | type | `.panel > text` | both titles |
| class | class | `.panel > .amount` | nothing. The amounts are directly inside `.reward` |
| class | id | `.board > #heading` | *Wolf quests* |
| class | `*` | `.panel > *` | both titles, both `.reward` containers and both buttons |
| id | type | `#quests > text` | nothing. No text is directly inside `#quests` |
| id | class | `#quests > .amount` | nothing. The amounts are directly inside `.reward` |
| id | id | `#quests > #heading` | nothing. The heading isn't inside `#quests` |
| id | `*` | `#quests > *` | both panels |
| `*` | type | `* > text` | all eight pieces of text |
| `*` | class | `* > .amount` | *10* and *5* |
| `*` | id | `* > #heading` | *Wolf quests* |
| `*` | `*` | `* > *` | every element that's inside another one |

### Every pair with `+` or `~`

The same kinds of selectors go on either side of `+` and `~`. Both only look at elements directly inside the same
container: the board's three, the two panels in `#quests`, what's in each panel, and what's in each reward:

| Before | After | Selector | It chooses |
|---|---|---|---|
| id | id | `#heading + #quests` | `#quests` |
| id | type | `#heading + text` | nothing. `#quests` comes straight after the heading |
| id | type | `#heading ~ text` | *Come back tomorrow.* |
| class | class | `.panel + .panel` | *Find the lost wolf* |
| class | class | `.panel ~ .new` | *Find the lost wolf* |
| id | `*` | `#heading ~ *` | `#quests` and *Come back tomorrow.* |
| type | type | `text + element` | `#quests`, and both rewards, which come straight after the titles |
| `*` | type | `* + text` | *Come back tomorrow.*, and both *emeralds*, which come straight after the amounts |

### Choose by order, and with brackets

Add any of these to a type, class, id or `*`, with no space before the colon. On its own, each one means the same as
`*` with it. **None of them can follow `::part()`.**

| Selector | It chooses | Example | On this board, it chooses |
|---|---|---|---|
| `:first-child` | the first element directly inside its container | `#quests > :first-child` | *Feed the wolves* |
| `:last-child` | the last element directly inside its container | `#quests > :last-child` | *Find the lost wolf* |
| `:only-child` | an element that's alone in its container | `.reward > :only-child` | nothing. Each reward holds two pieces of text |
| `:nth-child(...)` | the element whose number in its container matches what's in the brackets, counting from 1 | `.panel > :nth-child(2)` | both rewards |
| `:nth-last-child(...)` | the same, counting from the last one | `.panel > :nth-last-child(1)` | both **Accept** buttons |
| `:first-of-type`, `:last-of-type`, `:only-of-type` | the same as `:first-child`, `:last-child` and `:only-child`, but they only count elements of the same type | `.board > text:last-of-type` | *Come back tomorrow.* |
| `:nth-of-type(...)`, `:nth-last-of-type(...)` | the same as `:nth-child(...)` and `:nth-last-child(...)`, but they only count elements of the same type | `.board > text:nth-of-type(2)` | *Come back tomorrow.* |
| `:empty` | an element with no elements directly inside it and no text of its own | `.panel > :empty` | nothing. Every title and button has words, and every reward holds text |
| `:not(...)` | an element that matches **none** of the selectors in the brackets | `.panel:not(.new)` | *Feed the wolves* |
| `:is(...)` | an element that matches **any** of the selectors in the brackets | `.panel.new :is(.title, .amount)` | *Find the lost wolf* and *5* |
| `:where(...)` | the same as `:is(...)`, but it [adds no points](04-fix-conflicting-rules-with-the-cascade.md) | `.panel.new :where(.title, .amount)` | *Find the lost wolf* and *5* |
| `:has(...)` | an element with something in it, or after it, that matches what's in the brackets | `.panel:has(.amount.new)` | *Feed the wolves* |

**What goes in `:nth-child()`'s brackets.** All four `nth` selectors take the same numbers and patterns:

| In the brackets | It counts | `#quests > :nth-child(...)` chooses |
|---|---|---|
| a number, such as `2` | only that one | *Find the lost wolf* |
| `odd` | the 1st, 3rd, 5th and so on | *Feed the wolves* |
| `even` | the 2nd, 4th, 6th and so on | *Find the lost wolf* |
| `2n + 1` | every 2nd one, starting from the 1st. It's the same as `odd` | *Feed the wolves* |
| `n + 2` | every one from the 2nd on | *Find the lost wolf* |
| `-n + 1` | every one up to the 1st | *Feed the wolves* |
| `2 of .new` | the 2nd of the elements that match `.new`. Only `:nth-child()` and `:nth-last-child()` can have `of` | nothing. Only one panel has the class `new` |

**Things to know about these:**

- **Hidden elements count**, even though they aren't shown. In a list that only makes elements for the rows on the
  screen, only those rows count.
- **`:empty` doesn't count parts.** The word on a button is one of its parts, but the button also has that word as its
  own text, so it isn't empty.
- **`:not()`, `:is()` and `:where()` take a list, with commas.** If CrystalGUI can't use one selector in `:is()` or
  `:where()`, it leaves out only that one. If it can't use one in `:not()`, it drops the whole selector.
- **In `:has()`, each selector starts from the element itself.** It can start with a space, `>`, `+` or `~`, and a space
  is the same as none: `.panel:has(.amount)` and `.panel:has(> .reward > .amount)` both choose both panels. `:has()`
  can't be inside another `:has()`.

### Mix them all

**You can put any of the combinations from step 4 on either side of a space or `>`**, and use any of these selectors in
a list. You can make them as long as you like, but a short one is clearer:

| Selector | In words | It chooses |
|---|---|---|
| `.panel.new button` | buttons anywhere inside a new panel | the **Accept** button in *Find the lost wolf* |
| `#quests > .panel.new` | new panels directly inside the element with the id `quests` | the *Find the lost wolf* panel |
| `#quests .panel.new > .reward > text.amount` | text with the class `amount`, directly inside a reward. The reward is directly inside a new panel, which is anywhere inside `#quests` | *5* |
| `.panel:hover text` | text anywhere inside a panel that has the state `:hover` | the text in a panel, while a player points at that panel |
| `.panel.new text.amount, #heading` | text with the class `amount` anywhere inside a new panel, and also the element with the id `heading` | *5* and *Wolf quests* |
| `.panel:has(.amount.new) > .title` | the title directly inside a panel that has a new amount anywhere inside it | *Feed the wolves* |
| `#quests > :not(:first-child) button` | buttons anywhere inside an element that's directly inside `#quests`, but isn't the first one | the **Accept** button in *Find the lost wolf* |

You can add a **state**, such as `:hover`, to any type, class, id or `*`. [Use states to style elements when they're
hovered, pressed or disabled](06-style-hovered-pressed-and-disabled-states.md) explains them all.

If two rules set the same property on the same element,
[Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md) explains how CrystalGUI
decides which one is more specific, and what happens if neither is.

### What CSS calls them

Other guides and tools may use these names:

| On this page | CSS's name for it |
|---|---|
| a type on its own, such as `text` | **type selector** |
| the name before `\|` in a type from a mod, such as `mymod` in `mymod\|quest-panel` | its **namespace** |
| a class on its own, such as `.title` | **class selector** |
| an id on its own, such as `#heading` | **ID selector** |
| `*` on its own | **universal selector** |
| selectors with nothing between them, such as `.panel.new` | **compound selector** |
| a space, `>`, `+` or `~` between selectors | **combinator**. A space is the **descendant combinator**, `>` is the **child combinator**, `+` is the **next-sibling combinator** and `~` is the **subsequent-sibling combinator** |
| the elements anywhere inside another element | its **descendants** |
| the elements directly inside another element | its **children** |
| the elements directly inside the same container | **siblings** |
| a selector with spaces or `>` in it, such as `.panel > text` | **complex selector** |
| selectors with commas between them | **selector list** |
| a state, such as `:hover`, and everything in [Choose by order, and with brackets](#choose-by-order-and-with-brackets) | **pseudo-class**. `:first-child` and the others that count are **tree-structural pseudo-classes**, `:not()`, `:is()` and `:where()` are **logical combinations**, and `:has()` is the **relational pseudo-class** |
| `::part()` | **pseudo-element** |

---

## The cheat sheet

The cheat sheet is one CSS file with **every kind of selector and combination from this lesson**. It also covers some
common mistakes. Above each rule, a comment says what its selector means and what it chooses on the quest board. Next to
**Java:**, you'll find the code to use with each type, class or id that needs it.

**Every rule in it is the test rule from [step 1](#1-test-any-selector).** To see what a selector chooses, copy its rule
to the end of your `quests.css` and save. Red lines show what it chooses. Delete that rule before you try another.

> [!WARNING]
> **Copy one rule at a time.** If you add the whole file to your app, you'll see the red lines from every rule at once,
> so you won't be able to tell which selector chose what.

Keep
[`selectors-cheat-sheet.css`](../../../examples/css/core/02-choose-elements-with-selectors/selectors-cheat-sheet.css)
open in your editor while you write CSS, or look at it here:

<details>
<summary><code>selectors-cheat-sheet.css</code></summary>

```css
/*
 * CSS SELECTORS CHEAT SHEET
 *
 * A selector goes before the {, and chooses which elements a rule changes.
 *
 * Each comment says what a selector means, then what it chooses on the quest board from
 * "Use selectors to choose which elements your CSS changes". It leaves out any elements that
 * CrystalGUI puts around the page.
 *
 * Every rule here draws a red line around what it chooses. To try one, copy it to the end of
 * quests.css and save. Delete it before you try another.
 *
 * Don't add this whole file to your app, or you'll see every rule's red lines at once.
 *
 * The quest board:
 *
 *   element .board
 *   ├─ text #heading                 Wolf quests
 *   ├─ element #quests
 *   │  ├─ element .panel
 *   │  │  ├─ text .title             Feed the wolves
 *   │  │  ├─ element .reward
 *   │  │  │  ├─ text .amount .new    10
 *   │  │  │  └─ text                 emeralds
 *   │  │  └─ button                  Accept
 *   │  └─ element .panel .new
 *   │     ├─ text .title             Find the lost wolf
 *   │     ├─ element .reward
 *   │     │  ├─ text .amount         5
 *   │     │  └─ text                 emeralds
 *   │     └─ button                  Accept
 *   └─ text                          Come back tomorrow.
 *
 * The Java that puts these elements inside each other. The element that you call append(...)
 * on is the one that directly holds the others. In the first line, it's the board itself:
 *
 *   append(heading, quests, new UIText("Come back tomorrow."));
 *   quests.append(feedPanel, findPanel);
 *   panel.append(title, reward, accept);                     (for each panel)
 *   reward.append(amount, new UIText("emeralds"));           (for each reward)
 *
 * Contents:
 *   1. The four basic selectors
 *   2. Nothing in between: the same element
 *   3. A space: anywhere inside
 *   4. >: directly inside
 *   5. Spaces and > with three selectors
 *   6. A comma: and also
 *   7. Similar selectors that mean different things
 *   8. States: only at certain moments
 *   9. + and ~: after another element
 *  10. Order: where an element comes in its container
 *  11. Brackets: not, is, where and has
 *  12. Longer selectors
 *  13. Your own kinds of elements
 *  14. Common mistakes, and what CSS can't choose
 */


/* ==== 1. THE FOUR BASIC SELECTORS ======================================================= */

/* Type: every element of one kind. You don't need to add anything else to your Java.
   Java:  new UIText("Feed the wolves")
   Board: all eight pieces of text */
text { outline: 2px solid red; }

/* Type: every button.
   Java:  new Button("Accept")
   Board: both Accept buttons */
button { outline: 2px solid red; }

/* Type: every container that you make with UIElement.
   Java:  new UIElement(), or a Java class that extends it and has no type of its own
   Board: the board, #quests, both panels and both rewards */
element { outline: 2px solid red; }

/* Class: every element with this class. In CSS, put a dot before its name.
   Java:  title.addClass("title")
   Board: Feed the wolves and Find the lost wolf */
.title { outline: 2px solid red; }

/* Java:  addClass("panel") in QuestPanel's constructor
   Board: both panels */
.panel { outline: 2px solid red; }

/* Java:  addClass("board") in QuestBoard's constructor
   Board: the board itself, which holds everything else */
.board { outline: 2px solid red; }

/* Java:  reward.addClass("reward")
   Board: the containers that hold each amount and its emeralds */
.reward { outline: 2px solid red; }

/* Java:  amount.addClass("amount")
   Board: 10 and 5 */
.amount { outline: 2px solid red; }

/* Elements of different types can share a class.
   Java:  feedAmount.addClass("new") and findPanel.addClass("new")
   Board: 10, which is text, and the Find the lost wolf panel, which is a container */
.new { outline: 2px solid red; }

/* Id: the one element with this id. In CSS, put a hash before it.
   Java:  heading.setId("heading")
   Board: Wolf quests */
#heading { outline: 2px solid red; }

/* Java:  quests.setId("quests")
   Board: the container that holds both panels */
#quests { outline: 2px solid red; }

/* Every element. You don't need to add anything to your Java.
   Board: everything */
* { outline: 2px solid red; }


/* ==== 2. NOTHING IN BETWEEN: THE SAME ELEMENT ===========================================
   With nothing between them, not even a space, they all describe one element.
   Put the type first. Classes and ids can go in any order.

   Java:  UIText amount = new UIText("10");      its type is text
          amount.addClass("amount");             so text.amount chooses it */

/* A type and a class: text with the class amount.
   Board: 10 and 5 */
text.amount { outline: 2px solid red; }

/* Another type and class: text with the class new.
   Board: 10 */
text.new { outline: 2px solid red; }

/* A type and an id: the text with the id heading.
   Board: Wolf quests */
text#heading { outline: 2px solid red; }

/* Two classes: elements with both classes.
   Board: 10 */
.amount.new { outline: 2px solid red; }

/* The same two classes in the other order. This means the same as .amount.new.
   Board: 10 */
.new.amount { outline: 2px solid red; }

/* A class and an id: the element with the id heading, when it also has the class new.
   Board: nothing, unless Java adds the class new to Wolf quests */
#heading.new { outline: 2px solid red; }

/* The same class and id in the other order. This means the same as #heading.new.
   Board: nothing, unless Java adds the class new to Wolf quests */
.new#heading { outline: 2px solid red; }

/* A type and two classes: text with both classes.
   Board: 10 */
text.amount.new { outline: 2px solid red; }

/* A type, an id and a class: the text with the id heading, when it also has the class new.
   Board: nothing, unless Java adds the class new to Wolf quests */
text#heading.new { outline: 2px solid red; }

/* Two classes, when Java only adds one of them later: panels that a player has accepted.
   Java:  panel.addClass("accepted"), when a player presses Accept
   Board: nothing, until a player accepts a quest. Then it's that quest's panel */
.panel.accepted { outline: 2px solid red; }

/* As many classes as you like: elements with all three.
   Board: nothing, because no element has the class popular */
.panel.new.popular { outline: 2px solid red; }

/* You don't need * here. This means the same as .amount.
   Board: 10 and 5 */
*.amount { outline: 2px solid red; }


/* ==== 3. A SPACE: ANYWHERE INSIDE =======================================================
   The rule changes the element on the right. It has to be directly inside the one on the
   left, or inside another element that's inside it. It doesn't matter how many elements are
   in between.

   Java:  panel.append(title, reward);
          reward.append(amount);

   .panel text chooses title AND amount. The amount is inside the reward, and the reward is
   inside the panel, so the amount is inside the panel too. */

/* ---- The container is chosen by its type ---- */

/* Text anywhere inside an element with the type element.
   Board: all eight pieces of text */
element text { outline: 2px solid red; }

/* Elements with the class amount, anywhere inside an element with the type element.
   Board: 10 and 5 */
element .amount { outline: 2px solid red; }

/* The element with the id heading, anywhere inside an element with the type element.
   Board: Wolf quests */
element #heading { outline: 2px solid red; }

/* Everything inside an element with the type element.
   Board: every element inside the board */
element * { outline: 2px solid red; }

/* ---- The container is chosen by its class ---- */

/* Text anywhere inside a panel.
   Board: the six pieces of text in the panels */
.panel text { outline: 2px solid red; }

/* Elements with the class amount, anywhere inside a panel.
   Board: 10 and 5 */
.panel .amount { outline: 2px solid red; }

/* The element with the id heading, anywhere inside the board.
   Board: Wolf quests */
.board #heading { outline: 2px solid red; }

/* Everything inside a panel, but not the panel itself.
   Board: everything inside both panels */
.panel * { outline: 2px solid red; }

/* Everything inside a reward, but not the reward itself.
   Board: 10, 5 and both pieces of text that say emeralds */
.reward * { outline: 2px solid red; }

/* ---- The container is chosen by its id ---- */

/* Text anywhere inside the element with the id quests.
   Board: the six pieces of text in the panels */
#quests text { outline: 2px solid red; }

/* Elements with the class amount, anywhere inside #quests.
   Board: 10 and 5 */
#quests .amount { outline: 2px solid red; }

/* The element with the id heading, anywhere inside #quests.
   Board: nothing, because the heading isn't inside #quests */
#quests #heading { outline: 2px solid red; }

/* Everything inside #quests, but not #quests itself.
   Board: both panels, and everything inside them */
#quests * { outline: 2px solid red; }

/* ---- The container can be any element ---- */

/* Text inside any other element.
   Board: all eight pieces of text */
* text { outline: 2px solid red; }

/* Elements with the class amount, inside any other element.
   Board: 10 and 5 */
* .amount { outline: 2px solid red; }

/* The element with the id heading, inside any other element.
   Board: Wolf quests */
* #heading { outline: 2px solid red; }

/* Every element that's inside another one.
   Board: every element inside the board */
* * { outline: 2px solid red; }


/* ==== 4. >: DIRECTLY INSIDE =============================================================
   The rule changes the element on the right. In Java, the one on the left has to append it
   itself, so there's no other element in between. Spaces around > don't matter: .panel>text
   means the same as .panel > text.

   Java:  panel.append(title, reward);
          reward.append(amount);

   .panel > text ONLY chooses title, because the panel appended it. It doesn't choose amount,
   because the reward appended that. */

/* ---- The container is chosen by its type ---- */

/* Text directly inside an element with the type element.
   Board: all eight pieces of text */
element > text { outline: 2px solid red; }

/* Elements with the class amount, directly inside an element with the type element.
   Board: 10 and 5 */
element > .amount { outline: 2px solid red; }

/* The element with the id heading, directly inside an element with the type element.
   Board: Wolf quests */
element > #heading { outline: 2px solid red; }

/* Everything directly inside an element with the type element.
   Board: every element inside the board */
element > * { outline: 2px solid red; }

/* ---- The container is chosen by its class ---- */

/* Text directly inside a panel.
   Board: both titles */
.panel > text { outline: 2px solid red; }

/* Text directly inside the board.
   Board: Wolf quests and Come back tomorrow. */
.board > text { outline: 2px solid red; }

/* Elements with the class amount, directly inside a panel.
   Board: nothing, because the amounts are directly inside .reward */
.panel > .amount { outline: 2px solid red; }

/* The element with the id heading, directly inside the board.
   Board: Wolf quests */
.board > #heading { outline: 2px solid red; }

/* Everything directly inside a panel.
   Board: both titles, both .reward containers and both buttons */
.panel > * { outline: 2px solid red; }

/* ---- The container is chosen by its id ---- */

/* Text directly inside #quests.
   Board: nothing, because no text is directly inside #quests */
#quests > text { outline: 2px solid red; }

/* Elements with the class amount, directly inside #quests.
   Board: nothing, because the amounts are directly inside .reward */
#quests > .amount { outline: 2px solid red; }

/* The element with the id heading, directly inside #quests.
   Board: nothing, because the heading isn't inside #quests */
#quests > #heading { outline: 2px solid red; }

/* Everything directly inside #quests.
   Board: both panels */
#quests > * { outline: 2px solid red; }

/* ---- The container can be any element ---- */

/* Text directly inside any other element.
   Board: all eight pieces of text */
* > text { outline: 2px solid red; }

/* Elements with the class amount, directly inside any other element.
   Board: 10 and 5 */
* > .amount { outline: 2px solid red; }

/* The element with the id heading, directly inside any other element.
   Board: Wolf quests */
* > #heading { outline: 2px solid red; }

/* Every element that's directly inside another one.
   Board: every element inside the board */
* > * { outline: 2px solid red; }


/* ==== 5. SPACES AND > WITH THREE SELECTORS ==============================================
   Start at the right-hand end, then move left, one space or > at a time. Each one only
   describes the two selectors beside it. */

/* Text anywhere inside a panel that's anywhere inside the board.
   Board: the six pieces of text in the panels */
.board .panel text { outline: 2px solid red; }

/* Text directly inside a panel that's anywhere inside the board.
   Board: both titles */
.board .panel > text { outline: 2px solid red; }

/* Text anywhere inside a panel that's directly inside the board.
   Board: nothing, because the panels are directly inside #quests, not the board */
.board > .panel text { outline: 2px solid red; }

/* Text directly inside a panel that's directly inside the board.
   Board: nothing, because the panels are directly inside #quests, not the board */
.board > .panel > text { outline: 2px solid red; }

/* Text anywhere inside #quests, which is directly inside the board.
   Board: the six pieces of text in the panels */
.board > #quests text { outline: 2px solid red; }


/* ==== 6. A COMMA: AND ALSO ==============================================================
   One rule for several selectors. Each selector is completely separate, so a container
   before the first one doesn't count for the others. The elements don't have to be inside
   each other in Java. */

/* The element with the id heading, and also every element with the class title.
   Board: Wolf quests, Feed the wolves and Find the lost wolf */
#heading,
.title { outline: 2px solid red; }

/* Titles inside a new panel, and also EVERY amount.
   Board: Find the lost wolf, 10 and 5 */
.panel.new .title, .amount { outline: 2px solid red; }

/* Titles and amounts inside a new panel. The container is in both selectors.
   Board: Find the lost wolf and 5 */
.panel.new .title, .panel.new .amount { outline: 2px solid red; }

/* Every button, and also every dropdown. In Java, Dropdown extends Button, but its type is
   only dropdown, so button doesn't choose it.
   Board: both Accept buttons */
button, dropdown { outline: 2px solid red; }


/* ==== 7. SIMILAR SELECTORS THAT MEAN DIFFERENT THINGS =================================== */

/* Nothing in between: one element with both classes.
   Java:  addClass("panel") in QuestPanel, and findPanel.addClass("new"), for the same panel
   Board: the Find the lost wolf panel */
.panel.new { outline: 2px solid red; }

/* A space: an element with the class new, anywhere inside a panel.
   Java:  panel.append(title, reward, ...) and reward.append(amount, ...)
   Board: 10, because it's inside the reward, and the reward is inside the panel */
.panel .new { outline: 2px solid red; }

/* >: an element with the class new, directly inside a panel.
   Java:  it would need panel.append(amount), but reward.append(amount, ...) puts 10 in the
          reward instead
   Board: nothing, because 10 is directly inside .reward */
.panel > .new { outline: 2px solid red; }

/* A comma: every panel, and also every element with the class new.
   Board: both panels, and 10 */
.panel, .new { outline: 2px solid red; }

/* One element with both classes.
   Board: nothing, because no element has both */
.reward.new { outline: 2px solid red; }

/* An element with the class new, anywhere inside a reward.
   Board: 10 */
.reward .new { outline: 2px solid red; }


/* ==== 8. STATES: ONLY AT CERTAIN MOMENTS ================================================
   You can add a state to any type, class, id or *. These all use :hover, which means "while a
   player points at it". Don't put a space before the colon. */

/* Board: the Accept button that a player points at */
button:hover { outline: 2px solid red; }

/* Board: the panel that a player points at, even when they point at something inside it */
.panel:hover { outline: 2px solid red; }

/* Board: Wolf quests, while a player points at it */
#heading:hover { outline: 2px solid red; }

/* Board: the element that a player points at, and every container around it */
*:hover { outline: 2px solid red; }

/* Two classes and a state, all on the same element.
   Board: the Find the lost wolf panel, while a player points at it */
.panel.new:hover { outline: 2px solid red; }

/* A state on the container: the panel has the state, but the rule changes its text.
   Board: the text in a panel, while a player points at that panel */
.panel:hover text { outline: 2px solid red; }


/* ==== 9. + AND ~: AFTER ANOTHER ELEMENT =================================================
   Both only look at elements directly inside the same container. The order is the order
   append(...) put them in. */

/* +: straight after. The element with the id quests, straight after the heading.
   Java:  append(heading, quests, ...)
   Board: #quests */
#heading + #quests { outline: 2px solid red; }

/* +: a panel straight after another panel.
   Java:  quests.append(feedPanel, findPanel)
   Board: Find the lost wolf */
.panel + .panel { outline: 2px solid red; }

/* ~: anywhere after. Text after the heading, directly inside the same container.
   Board: Come back tomorrow. */
#heading ~ text { outline: 2px solid red; }

/* +: text straight after the heading.
   Board: nothing, because #quests comes straight after the heading */
#heading + text { outline: 2px solid red; }


/* ==== 10. ORDER: WHERE AN ELEMENT COMES IN ITS CONTAINER ================================
   These ask each element where it comes among the elements directly inside its own
   container. They count from 1. Don't put a space before the colon. */

/* The first element directly inside #quests.
   Board: Feed the wolves */
#quests > :first-child { outline: 2px solid red; }

/* The last element directly inside #quests.
   Board: Find the lost wolf */
#quests > :last-child { outline: 2px solid red; }

/* Text that comes first in its own container.
   Board: Wolf quests, both titles, 10 and 5 */
.board text:first-child { outline: 2px solid red; }

/* The second element directly inside each panel.
   Board: both rewards */
.panel > :nth-child(2) { outline: 2px solid red; }

/* The 1st, 3rd, 5th and so on. even is the 2nd, 4th, 6th, and 3n + 1 is the 1st, 4th, 7th.
   Board: Feed the wolves */
#quests > :nth-child(odd) { outline: 2px solid red; }

/* -of-type only counts elements of the same type. Here, the 2nd piece of text directly
   inside the board.
   Board: Come back tomorrow. */
.board > text:nth-of-type(2) { outline: 2px solid red; }

/* Text that's 2nd among ALL the elements directly inside the board.
   Board: nothing, because the 2nd is #quests */
.board > text:nth-child(2) { outline: 2px solid red; }

/* An element that's alone in its container.
   Board: nothing, because each reward holds two pieces of text */
.reward > :only-child { outline: 2px solid red; }

/* An element with nothing directly inside it and no text of its own.
   Board: nothing, because every title and button has words */
.panel > :empty { outline: 2px solid red; }


/* ==== 11. BRACKETS: NOT, IS, WHERE AND HAS ==============================================
   Each takes selectors in brackets, with commas between them. */

/* :not(): every panel that doesn't have the class new.
   Board: Feed the wolves */
.panel:not(.new) { outline: 2px solid red; }

/* :not() with a list: text inside a panel that's neither a title nor an amount.
   Board: both emeralds */
.panel text:not(.title, .amount) { outline: 2px solid red; }

/* :is(): anything that matches one of these, inside a new panel. The same as
   .panel.new .title, .panel.new .amount
   Board: Find the lost wolf and 5 */
.panel.new :is(.title, .amount) { outline: 2px solid red; }

/* :where(): it chooses the same as :is(), but it adds no points in the cascade.
   Board: Find the lost wolf and 5 */
.panel.new :where(.title, .amount) { outline: 2px solid red; }

/* :has(): a panel with a new amount anywhere inside it. The panel changes, not the amount.
   Board: Feed the wolves */
.panel:has(.amount.new) { outline: 2px solid red; }

/* :has() with >: a panel with a title directly inside it.
   Board: both panels */
.panel:has(> .title) { outline: 2px solid red; }

/* :has() with +: a panel with another panel straight after it.
   Board: Feed the wolves */
.panel:has(+ .panel) { outline: 2px solid red; }


/* ==== 12. LONGER SELECTORS ==============================================================
   These mix everything above. Short selectors are easier to read, so only make one longer
   when you need to. */

/* Buttons anywhere inside a new panel.
   Board: the Accept button in Find the lost wolf */
.panel.new button { outline: 2px solid red; }

/* Text anywhere inside a reward that's directly inside a new panel.
   Board: 5, and the emeralds beside it */
.panel.new > .reward text { outline: 2px solid red; }

/* New panels directly inside the element with the id quests.
   Board: the Find the lost wolf panel */
#quests > .panel.new { outline: 2px solid red; }

/* Text with the class amount, directly inside a reward. The reward is directly inside a new
   panel, and the panel is anywhere inside #quests.
   Board: 5 */
#quests .panel.new > .reward > text.amount { outline: 2px solid red; }

/* Text with the class amount, anywhere inside a new panel, and also the element with the id
   heading.
   Board: 5 and Wolf quests */
.panel.new text.amount, #heading { outline: 2px solid red; }


/* ==== 13. YOUR OWN KINDS OF ELEMENTS ====================================================
   Your own Java class can add a class to its elements, give them their own type, or both.
   QuestPanel only adds a class. */

/* A class that your own Java class adds to every element it makes.
   Java:  addClass("panel") in QuestPanel's constructor
   Board: both panels */
.panel { outline: 2px solid red; }

/* A type of its own for your Java class: your mod's id, then the type's own name, with | between
   them in CSS. If QuestPanel had this type, element wouldn't choose the panels any more.
   Java:  public static final Name NAME = Name.of("mymod", "quest-panel");
          then super(NAME) in the constructor
   Board: nothing, because QuestPanel doesn't have its own type */
mymod|quest-panel { outline: 2px solid red; }


/* ==== 14. COMMON MISTAKES, AND WHAT CSS CAN'T CHOOSE ====================================
   There aren't any rules to try here.

   Common mistakes:

   .Title            isn't the same as .title. Capital letters have to match your Java exactly.
   textbutton        is one type called textbutton, not two types. An element only has one type.
   .paneltext        is one class called paneltext. For text inside a panel, put a space
                     between them: .panel text
   .newtext          is one class called newtext. Put the type first: text.new
   .reward*          means the same as .reward. For everything inside it, put a space
                     before the *: .reward *
   #heading .title   looks for titles inside the heading. For the heading and also the titles,
                     use a comma: #heading, .title
   addClass(".title")
                     shouldn't have the dot. In Java, write addClass("title").
   addClass("title new")
                     makes one class with a space in its name, and CSS can't choose it. Add each
                     class separately.
   mymod:quest-panel is the type mymod and the state :quest-panel, so CrystalGUI skips the rule.
                     For a type from a mod, put | between its names: mymod|quest-panel
   .panel :first-child
                     has a space, so it chooses the first element in every container INSIDE a
                     panel. For the first panel itself, leave out the space: .panel:first-child
   :nth-child(0)     chooses nothing, because counting starts at 1.

   What CSS can't choose:

   The parts of an element, such as the word on a button. Ordinary selectors can't choose them,
   but ::part() can. The guide to ::part() explains how.

   An element by an attribute, such as [disabled]. CrystalGUI doesn't support attribute
   selectors. Use a class, or :state() for a state of your own. */
```

</details>

---

## You can now

- match a type, class or id in your Java with its selector in CSS, and find any element's type
- combine selectors to describe one element, choose elements by what they're inside, or use one rule for several
- choose elements by their order, by what comes before them, by what they don't have and by what's inside them
- read any selector from right to left, test exactly what it chooses, and change an element's classes in Java

---

## Next

You can choose any element you make. But your two **Accept** buttons already have colours and round corners, and you
haven't written any rules for them. Next,
[Use your own rules to change CrystalGUI's built-in styles](03-change-the-built-in-styles.md) shows you where those styles
come from, and how to make the buttons match your board.
