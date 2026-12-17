---
title: Use selectors to choose which elements your CSS changes
description: Learn every kind of selector and every way to combine them, with the Java beside the CSS, by styling a quest board.
sidebar_position: 2
kind: lesson
---

# Use selectors to choose which elements your CSS changes

<!-- remake: python tools/studio/studio.py take css/core/02-choose-elements-with-selectors -->

[Introduction to CSS](../introduction/01-introduction-to-css.md) starts with a small panel that offers players a quest.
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

**In this lesson, you'll use selectors to style the [starter quest board](00-get-the-starter-quest-board.md).** It's
a window with two quests, each in its own panel, and you'll make the new quest stand out from the other one. When a
player accepts a quest, its panel will turn green. Here's the board at the end of the lesson, after a player has
accepted *Feed the wolves*:

<img src="../../../images/css/core/02-choose-elements-with-selectors/finished.webp" alt="The Wolf quest window at the end of the lesson. Wolf quests and both titles are underlined, and the titles and details are italic. Feed the wolves has been accepted, so its panel is olive green, with a thick gold line down its left side and a gold Emeralds. Its title is green, because its level is easy. Find the lost wolf has a sky blue border, and its Reward and Emeralds are sky blue. The count under the panels says 1 of 2, the progress bar is half full, and the note at the bottom is italic" width="636">

**Get ready to:**

- match each basic selector with its Java
- combine selectors to choose an element more exactly, or by the elements it's inside
- choose elements by their order, by what comes before them, by what they don't have, or by what's inside them
- test any selector, to see exactly which elements it chooses
- find any element's type, and change its classes while the app is open

First, you'll meet the four basic selectors. Then you'll use them on the board, one step at a time.

---

## The four basic selectors

**Three of the four match something in your Java.** For each of those, you'll see the Java first, then the CSS that goes
with it. The Java comes from the starter board's `QuestPage.java`, so you don't need to copy it.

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

This is the rule you saw at the top of the page: ***"Find all the text, and make it gold."*** It chooses every piece of
text that you make with `UIText`. On the starter board, that's twelve pieces of text. Here they are with a red line
around each one, so you can see exactly what `text` chooses:

<img src="../../../images/css/core/02-choose-elements-with-selectors/basic-type.webp" alt="The starter board with a red line around each of its twelve pieces of text: Wolf quests, both titles, both details, both Reward, both Emeralds, Quests accepted, 0 of 2 and New quests arrive every morning. The words on the buttons, the checkbox's words and the text box's hint have no red line" width="636">

Some words on the board have no red line: *Accept*, *Hide accepted quests* and *Search quests*. You wrote
them in Java, but not with `UIText`. `new Button("Accept")` hands the word to the button, and the button makes its own
text from it, as one of its **parts**: the smaller elements that it's made from. The checkbox does the same with its
words. The text box draws its hint, *Search quests*, itself, so the hint isn't an element at all. A rule for `text`
only chooses the text you made. [Lesson 7: Use ::part() to style the parts of an element, such as a slider's handle](07-style-element-parts-with-part.md) shows how to choose parts too.

The rule turns the details gold. The other text keeps its own colour, such as the green *Emeralds*, because the starter
has a more specific rule for it. [Lesson 4: Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md) explains which rule wins.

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
In Java, `addClass(...)` puts it on. `QuestPage` makes each quest's title in `questPanel(...)`, so both titles get the
same class:

```java
UIText title = new UIText(quest);        // Feed the wolves, then Find the lost wolf
title.addClass("title");
```

Both titles now have the class `title`. In CSS, write **a dot, then the name of the class**:

```css
.title {
    font-weight: bold;
}
```

This says ***"Find every element with the class title, and make its text bold."*** Both titles are bold, because the
starter's rule for `.title` says so. Here are the two elements with the class `title`, with a red line around each:

<img src="../../../images/css/core/02-choose-elements-with-selectors/basic-class.webp" alt="The starter board with a red line around the two titles, Feed the wolves and Find the lost wolf. Each line goes right across its panel" width="636">

Other text isn't bold, even if you made it with `UIText`, because it doesn't have that class. **Java puts the stickers on, and CSS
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
The board has only one main heading:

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

This says ***"Find the element with the id heading, and make its text 32px."*** Only *Wolf quests* is that big. Here's
the one element with the id `heading`, with a red line around it. The line goes right across the board, because the
element is as wide as the board, not only its words:

<img src="../../../images/css/core/02-choose-elements-with-selectors/basic-id.webp" alt="The starter board with a red line around Wolf quests, going right across the board" width="636">

 The hash
tells CSS that `heading` is an id. Like the dot, it's only for CSS: in Java, write `setId("heading")`, not
`setId("#heading")`.

- **Never give two elements the same id.** CSS would change both, but Java's `getElementById(...)` would only find one
  of them.
- **An element can only have one id,** but it can have classes too. An id can use the same letters, numbers and symbols
  as a class.
- **If you might add another element like this one, use a class.** Several elements can share a class, but not an id.
  That's why the starter's **Accept** buttons have the class `accept`, not an id: there's one in each panel.

### `*`: choose every element

Sometimes, you don't want to leave anything out:

> - Clean **everything**.

The last basic selector is an asterisk, [\*](../reference/selectors/selectors.md#everything). It chooses **every** element, whatever its type, classes or id. It doesn't
look for anything in particular, so **you don't need to add anything to your Java:**

```css
* {
    outline: 2px solid red;
}
```

This says ***"Find every element, and draw a red line along its edges."*** On the starter board, there's a red line
around the board, the heading, the row of options with the text box and the checkbox, both panels and everything inside
them, the status strip and everything inside it, and the note at the bottom. The word *Accept*, the checkbox's square
and words, and the hint have no red line of their own, for the same reason as in the `text` section: they're parts, or
not an element at all.

<img src="../../../images/css/core/02-choose-elements-with-selectors/test-every-element.webp" alt="The starter board with a red line around every element: the board, the heading, the row of options, the text box, the checkbox, both panels, every piece of text, both emerald pictures, both buttons, the status strip, its row and its progress bar. The word Accept, the checkbox's square and words, and the text box's hint have no red line of their own" width="636">

You won't often want to change every element. But this rule will be very useful in step 1.

### All four side by side

Here are all four basic selectors, with the Java and the line on the decorator's list that go with each one:

| | On the decorator's list | In Java | In CSS | It chooses |
|---|---|---|---|---|
| **Type** | every door | `new UIText("Feed the wolves")` | `text` | every element of that type |
| **Class** | everything with a blue sticker | `title.addClass("title")` | `.title` | every element with that class |
| **Id** | the front door | `heading.setId("heading")` | `#heading` | the one element with that id |
| **Every element** | everything | nothing to add | `*` | every element |

**Classes and ids have to match exactly in Java and CSS, including capital letters.** If Java says `"title"`, then
`.Title` won't find it. For a type, use its CSS name, such as `text`, not the name of the Java class, `UIText`.

---

## Why we'll combine selectors

The Introduction's quest panel had one quest. The starter board has two, *Feed the wolves* and *Find the lost wolf*,
and `QuestPage` makes both of their panels in the same way.

So both panels have a title, details, a reward and an **Accept** button, with the same classes. That's why one basic
selector won't always be enough. `.accept` chooses both **Accept** buttons, for example. How would you change only the
one in the **new** quest? You can do that by combining the four basic selectors. We'll combine them one step at a time,
and you'll see the board change as you go.

This lesson has seven sections. Each one ends with something that works, so you can stop there and come back later:

1. [Test the basic selectors](#test-the-basic-selectors)
2. [Choose an element more exactly](#choose-an-element-more-exactly)
3. [Choose elements inside other elements](#choose-elements-inside-other-elements)
4. [Use several selectors, and tell them apart](#use-several-selectors-and-tell-them-apart)
5. [Choose elements by their order and by what's around them](#choose-elements-by-their-order-and-by-whats-around-them)
6. [More about types and classes](#more-about-types-and-classes)
7. [Choose elements by an attribute](#choose-elements-by-an-attribute)

When you need to look something up later, go to the end of the lesson.
[Every way to combine selectors](#every-way-to-combine-selectors) has all the combinations in tables, and
[the cheat sheet](#the-cheat-sheet) has every selector in one CSS file. Once you know them, [Selectors: choose which elements a rule styles](../reference/selectors/selectors.md) is
the page to come back to when you want to look one up, with a picture of what each one chooses.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** You'll use colours, sizes, borders and
  rows.
- **A fresh copy of [the starter quest board](00-get-the-starter-quest-board.md),** open in the game. Its page has a
  picture of the board as it starts.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. Put each new rule at the end of the
  file, unless a step says otherwise, then save it. The window changes without restarting the game.
- **`QuestPage.java`,** in `src/main/java/com/example/wolfquest/`. You'll change it in the setup below, and in steps 18 and 20.

---

## Set up the board for this lesson

This section is setup. *Find the lost wolf* is a new quest, and the reward for *Feed the wolves* has gone up. Selectors
can't know that, so the Java has to say it, with a class called `new`. Several steps use it.

In `QuestPage.java`, find where the constructor puts both quests' panels inside `quests`:

```java
        quests.append(questPanel("Feed the wolves", "Bring 5 bones to the pack.", 10),
                questPanel("Find the lost wolf", "Follow its tracks into the forest.", 5));
```

To add a class to one panel, the Java needs a name for each one. Replace those two lines with these five:

```java
        UIElement feedPanel = questPanel("Feed the wolves", "Bring 5 bones to the pack.", 10);
        UIElement findPanel = questPanel("Find the lost wolf", "Follow its tracks into the forest.", 5);
        findPanel.addClass("new");                                   // this whole quest is new
        feedPanel.querySelector(".item-name").addClass("new");       // this quest isn't new, but its reward is
        quests.append(feedPanel, findPanel);
```

- **The first two lines** make the same panels as before, and call them `feedPanel` and `findPanel`.
- **`findPanel.addClass("new")`** gives the class to the whole *Find the lost wolf* panel.
- **`feedPanel.querySelector(".item-name")`** finds the first element with the class `item-name` inside the *Feed the
  wolves* panel. That's the word *Emeralds*, beside its reward. `querySelector(...)` takes a selector, just like CSS, so
  everything you learn on this page works in it too. `.addClass("new")` then gives that word the class.
- **`quests.append(feedPanel, findPanel)`** puts both panels inside `quests`, as the old line did.

**The class `new` is now on two different kinds of element**: a whole panel, and one word. You'll see why that matters in
step 2. Save the file, then restart the game and open **Wolf quest** again.

**You should see:** the same board as before. That's right: nothing in `quest.css` uses the class `new` yet.

**If you don't:** if the game won't start, check the five new lines, including the dot in `".item-name"` and the
semicolon at the end of each one.

This map shows every element on the board. The lines join each element to the one it's **directly inside**, which is
above it and further to the left. For example, both panels are directly inside `#quests`, because
`quests.append(feedPanel, findPanel)` put them there. Each element's type comes first. Next is its id, if it has one,
then its classes. They're written as they are in CSS, so an id starts with `#` and a class starts with a dot. On the
right are the words you see on the screen:

```text
element .board
├─ text #heading                         Wolf quests
├─ element .options
│  ├─ textfield .search                  Search quests
│  └─ checkbox                           Hide accepted quests
├─ element #quests
│  ├─ element .panel
│  │  ├─ text .title                     Feed the wolves
│  │  ├─ text .details                   Bring 5 bones to the pack.
│  │  └─ element .bottom
│  │     ├─ itemview .item               10 emeralds
│  │     ├─ element .words
│  │     │  ├─ text .reward-label        Reward
│  │     │  └─ text .item-name .new      Emeralds
│  │     └─ button .accept               Accept
│  └─ element .panel .new
│     ├─ text .title                     Find the lost wolf
│     ├─ text .details                   Follow its tracks into the forest.
│     └─ element .bottom
│        ├─ itemview .item               5 emeralds
│        ├─ element .words
│        │  ├─ text .reward-label        Reward
│        │  └─ text .item-name           Emeralds
│        └─ button .accept               Accept
├─ element .status
│  ├─ element .status-row
│  │  ├─ text .status-label              Quests accepted
│  │  └─ text .count                     0 of 2
│  └─ element .bar
│     └─ element .progress
└─ text .note                            New quests arrive every morning.
```

`itemview` is the type of the element that shows the emeralds, an `ItemView`. Here's the same map drawn on the board.
Each number is an element, and the list beside it says its type, id and classes. *Find the lost wolf* has the same
elements inside it as *Feed the wolves*. `.progress` isn't numbered, because it has no width until a player
accepts a quest:

<img src="../../../images/css/core/02-choose-elements-with-selectors/board-map.webp" alt="The starter board with each element outlined and numbered, from the board itself down to the words inside one panel. The list beside it gives each number's type, id and classes, as in the text map above" width="880">

Keep the map nearby, because every selector in this lesson chooses elements from it. **Leave the game and the Wolf
quest window open too.**

---

## Test the basic selectors

You know what each basic selector does. Now let's see them choose elements on your own board.

### 1. Test any selector

Some of the board's elements are invisible, such as the ones that hold each reward's words. So we'll use a rule with red
lines to show every element. Add it at the end of `quest.css`:

```css
* {
    outline: 2px solid red;
}
```

An outline doesn't take up any space, so the board's layout stays the same. On its own, [\*](../reference/selectors/selectors.md#everything) isn't limited to your page.
It also chooses any elements that CrystalGUI puts around your page.

**You should see:** red lines along the edges of every piece of text, both buttons, both emerald pictures and the
elements that hold them. You can now see `.words`, the container around *Reward* and *Emeralds*. There's no line around
the word *Accept* itself, or the checkbox's square and words, because they're **parts** of their button and checkbox.
CrystalGUI makes those for you, and an ordinary selector can't choose them. The hint has no line of its own either,
because the text box draws it:

<img src="../../../images/css/core/02-choose-elements-with-selectors/test-every-element.webp" alt="The starter board with a red line around every element: the board, the heading, the row of options, the text box, the checkbox, both panels, every piece of text, both emerald pictures, both buttons, the status strip, its row and its progress bar. The word Accept, the checkbox's square and words, and the text box's hint have no red line of their own" width="636">

**If you don't:** look in the game's log for `CrystalGUI hot reload: wolfquest:ui/styles/quest.css`. If it's there,
compare your rule with the one above, and check that its selector is only `*`. If it isn't, check that you saved the
right `quest.css`.

We'll call this the **test rule**, because you can use it to **test any selector**. Change only its selector, then save.
The red lines move to the elements that the new selector chooses. **Before you try each of these, use the map to guess
where the red lines will be:**

| Selector | Where the red lines are |
|---|---|
| `text` | around all twelve pieces of text. Some of their red lines are much wider than the words, as explained below |
| `button` | around both **Accept** buttons |
| `.panel` | around both panels |
| `.title` | around both titles, right across their panels |
| `#quests` | around the one container that holds both panels |
| `#heading` | around *Wolf quests*, right across the board inside its padding |

Here are all six, each on its own copy of the board:

<img src="../../../images/css/core/02-choose-elements-with-selectors/test-basic-selectors.webp" alt="Six copies of the board, each with the test rule's selector above it. text: red lines around all twelve pieces of text. button: around both Accept buttons. .panel: around both panels. .title: around both titles, right across their panels. #quests: around one container holding both panels. #heading: around Wolf quests, right across the board" width="880">

**A red line goes around the whole element, which can be wider than its words.** *Wolf quests*, the note at the bottom,
the titles and the details are elements in a column, so each one is as wide as the space inside its container.


You've now seen all four basic selectors at work. Delete the test rule before you go on. You can put it back at the end
of `quest.css` whenever you want to test a selector.

---

## Choose an element more exactly

Sometimes, one basic selector chooses more than you want. Here, you'll put several together to describe one element more
exactly.

### 2. See why one class isn't always enough

*Find the lost wolf* is a new quest, so let's give its panel a sky blue border instead of a gold one. In the Java, that
panel has the class `new`. **This rule won't work how we want yet**, and you'll fix it in the next step:

```css
.new {
    border: 2px solid skyblue;
}
```

Look for `.new` on the map before you save. **Which elements will get a sky blue border?**

**You should see:** the *Find the lost wolf* panel gets a sky blue border, as we wanted. But so does the word
*Emeralds* in *Feed the wolves*, because it has the class `new` too:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-2.webp" alt="The board after step 2. The Find the lost wolf panel has a sky blue border, and so does the word Emeralds in Feed the wolves" width="636">

**If you don't:** check that the rule says `.new`, with a dot and all lowercase letters.

The rule did exactly what it says: ***"Find every element with the class new."*** It's like telling the decorator to
paint everything with a blue sticker, when you only meant the **doors** with one. We only want the new **panel**, so the
selector has to say both.

### 3. Choose an element that has both classes

In `quest.css`, change `.new` to `.panel.new`, and leave the rest of the rule as it is:

```css
.panel.new {
    border: 2px solid skyblue;
}
```

**There's nothing between `.panel` and `.new`, not even a space.** That means they both describe **the same element**.
The rule now says ***"Find every element that has both the class panel and the class new, and give it a sky blue
border."*** In Java, these two lines give both classes to the *Find the lost wolf* panel:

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
| *Emeralds* in *Feed the wolves* | no | yes | no |
| the *Find the lost wolf* panel | yes | yes | **yes** |

**You should see:** only the *Find the lost wolf* panel has a sky blue border. The border around *Emeralds* is gone:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-3.webp" alt="The board after step 3. Only the Find the lost wolf panel has a sky blue border" width="636">

**If you don't:** look for a space between `.panel` and `.new`, and delete it. With a space, the selector means
something different, which you'll learn in step 5.

You told CSS which of the two panels you meant, without changing any Java.

### 4. Combine a type, a class and an id

You can combine types, classes and ids in the same way. Let's make the reward that's gone up stand out. The word
*Emeralds* in *Feed the wolves* is the only **text** with the class `new`, because the other element with that class is a
panel. So we can combine its type with its class, like *every **door** with a blue sticker*:

```css
text.new {
    color: #ffd257;
}
```

This says ***"Find every text element that also has the class new, and make it gold."*** In Java, *Emeralds* is made
with `new UIText("Emeralds")`, so its type is `text`. Then the setup's `.addClass("new")` gave it the class.

**You should see:** *Emeralds* in *Feed the wolves* turns from green to gold. *Emeralds* in *Find the lost wolf* stays
green:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-4.webp" alt="The board after step 4. Emeralds in Feed the wolves is gold. Emeralds in Find the lost wolf is still green" width="636">

It's a small change, so here's the *Feed the wolves* panel up close, with its gold *Emeralds*:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-4-close.webp" alt="The Feed the wolves panel up close, with a gold Emeralds below Reward" width="591">

**If you don't:** check that `text` comes first, with no space between it and the dot. In `.newtext`, CSS can't tell
where the class ends and the type starts, so it looks for one class called `newtext`.

**You can combine types, classes and ids in any of these ways.** This table shows what each one chooses on our board:

| What you combine | Example | In words | It chooses |
|---|---|---|---|
| a type and a class | `text.item-name` | text with the class `item-name` | both *Emeralds* |
| a type and an id | `text#heading` | the text with the id `heading` | *Wolf quests* |
| two classes | `.item-name.new` | elements with both classes | *Emeralds* in *Feed the wolves* |
| a class and an id | `#heading.new` | the element with the id `heading`, when it also has the class `new` | nothing yet, because *Wolf quests* doesn't have that class |
| a type and two classes | `text.item-name.new` | text with both classes | *Emeralds* in *Feed the wolves* |
| a type, an id and a class | `text#heading.new` | the text with the id `heading`, when it also has the class `new` | nothing yet, for the same reason |

These rules cover them all:

- **Don't put anything between them.** They all describe the same element.
- **Put the type first.** You can put classes and ids in any order. `.item-name.new` and `.new.item-name` choose the same
  elements, and so do `#heading.new` and `.new#heading`.
- **Use as many classes as you like,** such as `.panel.new.popular`. The element has to have all of them.
- **You can't combine two types, or two different ids.** An element only has one type and one id. `textbutton` isn't two
  types. It's one type called `textbutton`.
- **You don't need [\*](../reference/selectors/selectors.md#everything) here.** `*.item-name` chooses the same elements as `.item-name`.

`#heading.new` is useful when Java adds a class and takes it away again. The rule then only changes the heading while it
has that class. If a selector doesn't choose anything, that isn't a mistake, so the log doesn't mention it.

You can now describe an element by its type, its id and any of its classes, all at once.

---

## Choose elements inside other elements

So far, every selector has described only the elements it changes. You can also say which elements they have to be
**inside**. First, let's see what *inside* means in Java.

### What *inside* means in Java

**`append(...)` puts elements directly inside another element.** These three lines are from `questPanel(...)`, in your
`QuestPage.java`. They aren't next to each other there, and you don't need to change them:

```java
words.append(rewardLabel, itemName);
bottom.append(item, words, accept);
panel.append(title, details, bottom);
```

You can read these as sentences too:

- **`words.append(...)`** says *"Put the word Reward and the word Emeralds directly inside words."*
- **`bottom.append(...)`** says *"Put the emeralds' picture, words and the Accept button directly inside the bottom
  row."*
- **`panel.append(...)`** says *"Put the title, the details and the bottom row directly inside the panel."*

Here's the *Feed the wolves* panel that they make. Beside each element is the Java that put it there. In that Java,
`...` stands for the other elements in the same line:

```text
panel
├─ title              Feed the wolves      panel.append(title, ...)
├─ details            Bring 5 bones...     panel.append(..., details, ...)
└─ bottom                                  panel.append(..., bottom)
   ├─ item            10 emeralds          bottom.append(item, ...)
   ├─ words                                bottom.append(..., words, ...)
   │  ├─ rewardLabel  Reward               words.append(rewardLabel, ...)
   │  └─ itemName     Emeralds             words.append(..., itemName)
   └─ accept          Accept               bottom.append(..., accept)
```

Here's the same panel on the board, with each element numbered. The list beside it uses the names from the Java, and
says which element appended each one:

<img src="../../../images/css/core/02-choose-elements-with-selectors/inside-panel.webp" alt="The Feed the wolves panel with each element outlined and numbered. The list beside it: the panel; title, details and bottom, directly inside panel; item, words and accept, directly inside bottom; rewardLabel and itemName, directly inside words" width="880">

Now find *Emeralds*. `words` appended it, and `panel` didn't. **So is *Emeralds* inside the panel?** Yes. It's inside
`words`, which is inside the bottom row, which is inside the panel. Think of the house again. If a cupboard is in the
kitchen, the shelves inside that cupboard are in the kitchen too.

So there are two ways to be inside a container:

- **Directly inside** means that the container appended the element itself, so there's no other element in between. The
  title is directly inside the panel. *Emeralds* isn't, because the bottom row and `words` are in between. It's directly
  inside **`words`**.
- **Anywhere inside** means that the element is directly inside the container, **or** inside another element that's
  inside it. It doesn't matter how many elements are in between. The title and *Emeralds* are **both** anywhere inside
  the panel.

| Element | The Java that puts it there | Is it directly inside the panel? | Is it anywhere inside the panel? |
|---|---|---|---|
| *Feed the wolves* | `panel.append(title, ...)` | **yes** | **yes** |
| *Emeralds* | `words.append(..., itemName)`, `bottom.append(..., words, ...)` and `panel.append(..., bottom)` | no, because the bottom row and `words` are in between | **yes** |
| *Wolf quests* | `append(heading, ...)` | no | no |

In the last row, `append(...)` has no name in front of it. It's in `QuestPage`'s constructor, so it puts elements
directly inside the board.

**If an element is directly inside a container, it's always anywhere inside it too.** But as *Emeralds* shows, an
element can be anywhere inside a container without being *directly* inside it. In the next two steps, you'll use both in
CSS.

### 5. Choose elements anywhere inside another element

The text in the panels sits on a brown background, so let's give it a shadow, which makes it stand out. *Wolf quests*,
the status strip's words and the note at the bottom don't need one. `text` would choose all of them, but only the text
we want to change is **inside a panel**:

```css
.panel text {
    text-shadow: 1px 1px 0px black;
}
```

**The space between `.panel` and `text` means *anywhere inside*.** Read it as ***"Find every text element anywhere
inside an element with the class panel, and give it a black shadow."*** The rule changes the text, not the panel. **A
selector always changes the elements at its right-hand end.** Everything to the left says which elements they have to be
inside. In `text-shadow`, the first `1px` moves the shadow right, the second moves it down, and `0px` keeps its edges
sharp.

Here's a shorter version of the Java, with what `.panel text` does to each piece of text:

```java
panel.append(title, details, bottom);     // title and details: chosen, because they're directly inside the panel
words.append(rewardLabel, itemName);      // Reward and Emeralds: chosen too, because words is inside the panel
```

On the decorator's list, this would be *Paint every shelf in the kitchen*. That includes the shelves on the walls
**and** the ones inside the cupboards. The title is like a shelf on the wall. *Emeralds* is like a shelf inside a
cupboard.

**You should see:** a thin black shadow below and to the right of all the text in both panels: the titles, the details,
*Reward* and *Emeralds*. *Wolf quests*, *Quests accepted*, *0 of 2* and the note don't have one. The words on the
**Accept** buttons don't change either:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-5.webp" alt="The board after step 5. All the text in both panels has a thin black shadow. Wolf quests, the status strip's words and the note don't" width="636">

**If you don't:** check the space between `.panel` and `text`, and the dot before `panel`. Without the space,
`.paneltext` is one class.

### 6. Choose elements directly inside another element

Now let's make each quest's own words, its title and details, italic, but not the words in its reward row. They're all
inside the panels, so a space would choose all of them. But in Java, each panel appends its title and details
**itself**. *Reward* and *Emeralds* are appended by `words` instead. That's the difference we need:

```css
.panel > text {
    font-style: italic;
}
```

[&gt;](../reference/selectors/selectors.md#inside-another-element) means *directly inside*, so this says ***"Find every text element directly inside an element with the class panel,
and make it italic."*** For the decorator, it's *Paint every shelf in the kitchen, but not the ones inside the
cupboards*. **Before you save, look at the map. Which text will be italic?**

**You should see:** only the titles and the details are italic, in both panels:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-6.webp" alt="The board after step 6. The titles and the details in both panels are italic. Reward and Emeralds are not" width="636">

Here's the same Java as in step 5, but this time with what `.panel > text` does:

```java
panel.append(title, details, bottom);     // title and details: chosen, because the panel appended them
words.append(rewardLabel, itemName);      // Reward and Emeralds: not chosen, because words appended them, not the panel
```

Here are both selectors side by side:

| Text | The Java that puts it there | Does `.panel text` choose it? | Does `.panel > text` choose it? |
|---|---|---|---|
| the titles and the details | `panel.append(title, details, ...)` | **yes** | **yes** |
| *Reward* and *Emeralds* | `words.append(rewardLabel, itemName)` | **yes** | no, because it's directly inside `.words` |
| *Wolf quests* and the note | `append(heading, ..., note)` | no | no |
| *Quests accepted* and *0 of 2* | `statusRow.append(statusLabel, count)` | no | no |


**If you don't:** check for the `>`. Without it, the rule also makes *Reward* and *Emeralds* italic. The spaces around
`>` don't matter, so `.panel>text` is the same.

**`>` doesn't count either, so it doesn't make a selector more specific.** `.panel text` and `.panel > text` are
equally specific, because each has one class and one type. If they disagreed about the same property, the one lower down
in the file would win. [Lesson 4: Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md)
explains how CrystalGUI compares selectors.

You could also use `.title, .details` to choose them, as step 9 shows. `.panel > text` is useful when the elements you
want don't have a class of their own.

### 7. Choose everything inside an element

*Reward* is `14px` and *Emeralds* is `20px`. Let's make them the same smaller size, `15px`. You might try
`.words { font-size: 15px; }`, but the text would stay the same size. CrystalGUI's default CSS rules, called **built-in
styles**, give every element its own `font-size`. That means the text doesn't use the size of `words`. **So we need to
choose the elements inside `.words`, not `.words` itself.**

In Java, `words.append(rewardLabel, itemName)` puts only those two elements inside each `words`. We want to choose both,
and [\*](../reference/selectors/selectors.md#everything) can do that. You can use any kind of selector on either side of a space or `>`, even `*`:

```css
.words * {
    font-size: 15px;
}
```

This says ***"Find every element anywhere inside an element with the class words, and make its text 15px."*** `.words`
itself is on the left of the space, so the rule doesn't choose it. If you add another piece of text to `words` later,
this rule will choose that too.

**You should see:** *Emeralds* gets smaller, and *Reward* gets very slightly bigger, so they're the same size in both
panels. The titles, the details and the words on the buttons stay the same size:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-7.webp" alt="The board after step 7. Reward and Emeralds are the same small size in both panels" width="636">

Here's the *Feed the wolves* panel up close. *Reward* and *Emeralds* are now the same size:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-7-close.webp" alt="The Feed the wolves panel up close. Reward and Emeralds are now the same size" width="582">

**If you don't:** check the space before `*`. Without it, `.words*` chooses the containers with the class `words`, so
the text inside them stays the same size.

`*` can mean any element, so **it doesn't make a selector more specific.** `.words *` is only as specific as `.words`.
It still beats the starter's `.reward-label` rule, which is just as specific, because it's lower down in the file.

### 8. Build and read a longer selector

Now let's put all of this together. We'll make the **new quest's** reward sky blue, to match its border, but leave the
other reward alone:

```css
.panel.new > .bottom text {
    color: skyblue;
}
```

This looks harder than the others, but you already know everything in it. **Start at the right-hand end, then move left,
one space or `>` at a time:**

1. `text` means every text element. **These are the elements that will change.**
2. The space before it means that they have to be anywhere inside `.bottom`. In Java, `words.append(...)` put them in
   `words`, and `bottom.append(..., words, ...)` put `words` in the bottom row.
3. The `>` means that `.bottom` has to be directly inside `.panel.new`. In Java, `panel.append(..., bottom)` put it
   there.
4. In `.panel.new`, there's nothing between the two classes, so one element needs both of them. In Java, the *Find the
   lost wolf* panel gets them from `panel.addClass("panel")` and `findPanel.addClass("new")`.

Together, they say: ***"Find every text element anywhere inside a bottom row that's directly inside a new panel, and make
it sky blue."*** You can keep adding selectors in this way for as long as you need to.

**You should see:** *Reward* and *Emeralds* turn sky blue in *Find the lost wolf*. In *Feed the wolves*, they keep their
colours, because that panel doesn't have the class `new`:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-8.webp" alt="The board after step 8. Reward and Emeralds are sky blue in Find the lost wolf. In Feed the wolves, Reward is still light brown and Emeralds is still gold" width="636">

**If you don't:** check that there's no space in `.panel.new`, but there is one before `text`.

This rule beats the starter's rules for `.reward-label` and `.item-name`, because it has three classes and a type, so it's
more specific. [Lesson 4: Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md) explains
how CrystalGUI counts them.

**Each space or `>` only describes the two selectors beside it.** With three selectors, there are four ways to use
spaces and `>`. Here they are, using the same three selectors each time:

| Selector | In words | It chooses |
|---|---|---|
| `.board .panel text` | text anywhere inside a panel that's anywhere inside the board | all eight pieces of text in the panels |
| `.board .panel > text` | text directly inside a panel that's anywhere inside the board | the titles and the details |
| `.board > .panel text` | text anywhere inside a panel that's directly inside the board | nothing. `quests.append(feedPanel, findPanel)` puts the panels directly inside `#quests`, not the board |
| `.board > .panel > text` | text directly inside a panel that's directly inside the board | nothing, for the same reason |

You can now build a selector with several containers, and read it back. However long it is, start at the right-hand end
and take one space or `>` at a time.

---

## Use several selectors, and tell them apart

You know how to describe an element, and how to say which elements it has to be inside. Now you'll use several selectors
in one rule, then see how much difference one space can make.

### 9. Use one rule for several selectors

Let's underline the heading and both titles. They have different selectors, but you don't need to write the same rule
twice. On the decorator's list, you could write *Paint the front door **and** everything with a blue sticker*. In CSS,
put a comma between the selectors:

```css
#heading,
.title {
    text-decoration-line: underline;
}
```

**The comma means *and also*,** so this rule says ***"Find the element with the id heading, and also every element with
the class title. Underline them all."*** Each selector is on its own line so the list is clear, but `#heading, .title`
works in the same way.

An element only has to match one of the selectors. They can match different Java too: *Wolf quests* has its id from
`heading.setId("heading")`, and each title has its class from `title.addClass("title")`. The elements don't have to be
inside each other.

**You should see:** a line under *Wolf quests*, *Feed the wolves* and *Find the lost wolf*. No other text has one:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-9.webp" alt="The board after step 9. Wolf quests, Feed the wolves and Find the lost wolf are underlined. No other text is" width="636">

**If you don't:** check the comma. Without it, `#heading .title` looks for titles *inside* the heading, and there aren't
any.

**Each selector in the list is completely separate,** so a container before the first one doesn't count for the others.
For example, suppose you want to choose only the new quest's title and *Emeralds*:

| Selector | It chooses |
|---|---|
| `.panel.new .title, .item-name` | *Find the lost wolf*, but **both** *Emeralds*. The second selector is only `.item-name` |
| `.panel.new .title, .panel.new .item-name` | *Find the lost wolf* and its *Emeralds*, as you wanted |

If CrystalGUI can't use one selector in the list, it skips only that one. The log has a message with
`Dropping the rule for` in it, followed by that selector.

### 10. Tell similar selectors apart

One space can completely change what a selector chooses. These four selectors use the same two classes, but what's
between them is different each time. **Look at the map, and guess what each one chooses:**

1. `.panel .new`
2. `.panel.new`
3. `.panel > .new`
4. `.panel, .new`

Now check your guesses. Put the test rule from step 1 back at the end of `quest.css`, with the first selector:

```css
.panel .new {
    outline: 2px solid red;
}
```

Save it, then change only its selector to the second one and save again. Do the same for the other two.

**You should see:** red lines around different elements each time:

| Selector | What's between the classes | What it means | Where the red lines are |
|---|---|---|---|
| `.panel .new` | a space | an element with the class `new` **anywhere inside** one with the class `panel` | around *Emeralds* in *Feed the wolves* |
| `.panel.new` | nothing | one element with **both** classes | around the *Find the lost wolf* panel. The red line covers its sky blue border |
| `.panel > .new` | `>` | an element with the class `new` **directly inside** one with the class `panel` | nowhere. *Emeralds* is directly inside `.words`, not `.panel` |
| `.panel, .new` | a comma | every element with the class `panel`, **and also** every element with the class `new` | around both panels, and around *Emeralds* in *Feed the wolves* |

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-10.webp" alt="Four copies of the board, each with a selector above it. .panel .new: a red line around Emeralds in Feed the wolves. .panel.new: around the Find the lost wolf panel. .panel &gt; .new: no red lines. .panel, .new: around both panels, and around Emeralds in Feed the wolves" width="880">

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
rule back at the end of `quest.css`, with this selector:

```css
#quests > :first-child {
    outline: 2px solid red;
}
```

**[:first-child](../reference/selectors/selectors.md#first-child-last-child-and-only-child) means *"the first element directly inside its container"*.** It starts with a colon, and you can add
it to any type, class, id or [\*](../reference/selectors/selectors.md#everything). Read the whole selector as ***"Find the element directly inside #quests that comes
first in it."*** Here, `:first-child` is on its own, so it means `*:first-child`.

**You should see:** a red line around the *Feed the wolves* panel:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-11.webp" alt="The board with a red line around the Feed the wolves panel, which comes first in #quests" width="636">

Now change `:first-child` to `:last-child` and save. The red line moves to *Find the lost wolf*.

**If you don't:** check the colon before `first-child`. If there are red lines inside the panels too, check for the
[&gt;](../reference/selectors/selectors.md#inside-another-element). Without it, `#quests :first-child` chooses the first element in every container anywhere inside `#quests`.

**`:first-child` doesn't mean *"the first one this selector finds"*.** It asks each element whether it comes first in
its own container. **Look at the map, and guess what this one chooses:** `.board text:first-child`.

**You should see:** red lines around *Wolf quests*, both titles, both *Reward*s and *Quests accepted*. Each of them is
the first element directly inside its own container: the board, a panel, `words` or the status strip's row:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-11-guess.webp" alt="The board with red lines around Wolf quests, both titles, both Reward and Quests accepted" width="636">

### 12. Choose an element by its number in the order

`:first-child` and `:last-child` only reach the ends. **[:nth-child()](../reference/selectors/selectors.md#nth-child-and-nth-last-child) chooses by a number**, counting from 1. Change
the test rule's selector to this:

```css
.panel > :nth-child(2) {
    outline: 2px solid red;
}
```

***"Find each element directly inside a panel that comes second in it."*** In each panel, the title is first, the
details are second and the bottom row is third.

**You should see:** red lines around both details, *Bring 5 bones to the pack.* and *Follow its tracks into the
forest.*:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-12.webp" alt="The board with red lines around both details, Bring 5 bones to the pack. and Follow its tracks into the forest." width="636">

**If you don't:** check that the number is in brackets, with no space before them: `:nth-child(2)`.

The brackets can also hold a pattern. Here are three, and
[Every way to combine selectors](#every-way-to-combine-selectors) at the end of this lesson lists them all:

| In the brackets | It counts | On this board, `#quests > :nth-child(...)` chooses |
|---|---|---|
| `odd` | the 1st, 3rd, 5th and so on | *Feed the wolves* |
| `even` | the 2nd, 4th, 6th and so on | *Find the lost wolf* |
| `3n + 1` | every third one, starting from the 1st: the 1st, 4th, 7th and so on | *Feed the wolves* |

**To count only one type, use [:nth-of-type()](../reference/selectors/selectors.md#the-of-type-selectors) instead.** The board has five elements directly inside it: *Wolf
quests*, `.options`, `#quests`, `.status` and the note. Two of them are text. Try these two selectors, and compare them:

| Selector | It counts | Where the red lines are |
|---|---|---|
| `.board > text:nth-child(2)` | every element directly inside the board. It has to be the 2nd **and** be text | nowhere. The 2nd is `.options`, which isn't text |
| `.board > text:nth-of-type(2)` | only the text directly inside the board | around the note, the 2nd piece of text |

`:first-of-type` and `:last-of-type` count in the same way. **Delete the test rule** when you're done.

### 13. Choose an element by what comes before it

The note at the bottom, *New quests arrive every morning.*, isn't about one quest, so let's make it italic, like a note
in a book's margin. If you add more notes to the board later, they should look the same. Each would need the class
`note` from its Java, but there's a way that doesn't need any: they all come after *Wolf quests* in the board. Add this
rule at the end of `quest.css`:

```css
#heading ~ text {
    font-style: italic;
}
```

**[~](../reference/selectors/selectors.md#after-another-element) means *"anywhere after it, in the same container"*.** ***"Find every piece of text that comes anywhere after the
element with the id heading, and is directly inside the same container. Make it italic."*** On the map, *Wolf quests*
and the note are both directly inside the board, with `.options`, `#quests` and `.status` between them. In Java,
they're all in the board's `append(heading, options, quests, status, note)`.

**You should see:** the note turns italic. *Wolf quests* doesn't, because it doesn't come after itself. The text in the
panels and in the status strip doesn't change either, because it isn't directly inside the board:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-13.webp" alt="The board after step 13. New quests arrive every morning. is italic. Wolf quests isn't" width="636">

Here's the bottom of the board up close, with the note in italics:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-13-close.webp" alt="The bottom of the board up close, with New quests arrive every morning. in italics below the status strip" width="880">

**If you don't:** check the `~`, and that `#heading` is spelled as it is in `heading.setId("heading")`.

**`+` means *"straight after it"*,** with nothing in between. Put the test rule back with `.panel + .panel`, then try
`#heading + text`:

| Selector | In words | Where the red lines are |
|---|---|---|
| `.panel + .panel` | a panel that comes straight after another panel, in the same container | around *Find the lost wolf* |
| `#heading + text` | text that comes straight after the heading | nowhere. `.options` comes straight after the heading, not text |
| `#heading + .options` | the element with the class `options`, straight after the heading | around the row of options |

**Both `+` and `~` only look at elements directly inside the same container.** The title in each panel comes after the
heading on the screen, but it's in a different container, so `#heading ~ .title` doesn't choose it. Delete the test
rule.

### 14. Leave elements out with `:not()`

Sometimes it's easier to say what you **don't** want. **[:not()](../reference/selectors/selectors.md#not) chooses elements that don't match what's in its
brackets.** Put the test rule back with this selector:

```css
.panel text:not(.title) {
    outline: 2px solid red;
}
```

***"Find the text anywhere inside a panel, but not the text with the class title."***

**You should see:** red lines around both details, both *Reward*s and both *Emeralds*, but not around the titles.
**Before you try the next two, guess where their red lines will be:**

| Selector | Where the red lines are |
|---|---|
| `.panel:not(.new)` | around *Feed the wolves*, the only panel without the class `new` |
| `.panel text:not(.title, .item-name)` | around both details and both *Reward*s. With a comma, it leaves out anything that matches either one |

Here are all three, each on its own copy of the board:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-14.webp" alt="Three copies of the board, each with a selector above it. .panel text:not(.title): red lines around both details, both Reward and both Emeralds. .panel:not(.new): around the Feed the wolves panel. .panel text:not(.title, .item-name): around both details and both Reward" width="880">

**If you don't:** check that the colon comes straight after `text`, with no space. `.panel text :not(.title)` has a
space, so it chooses elements **inside** the text, and there aren't any.

### 15. Choose an element by what's inside it with `:has()`

In step 2, the class `new` caused a problem, because it's on *Emeralds* in *Feed the wolves*, not on its panel. Its
reward has gone up, so let's mark that whole panel with a thick gold line down its left side. Delete the test rule, and
add this rule at the end of `quest.css`:

```css
.panel:has(.item-name.new) {
    border-left: 6px solid #ffd257;
}
```

**[:has()](../reference/selectors/selectors.md#has) chooses an element by what's inside it.** ***"Find every panel that has an element with both of the classes
item-name and new anywhere inside it. Give it a thick gold line down its left side."*** The panel is the element that
changes, not *Emeralds*.

**You should see:** the left side of the *Feed the wolves* panel's border gets thicker and brighter. *Find the lost
wolf* doesn't change, because its *Emeralds* isn't new:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-15.webp" alt="The board after step 15. The Feed the wolves panel has a thick gold line down its left side. Find the lost wolf doesn't" width="636">

Here's the *Feed the wolves* panel up close, with its thicker gold left side:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-15-close.webp" alt="The Feed the wolves panel up close, with a thick gold line down its left side" width="585">

**If you don't:** check that `.item-name.new` has no space in it. With a space, `.item-name .new` looks for something
inside *Emeralds*.

**Without `+` or `~`, `:has()` only looks inside the element.** **Guess what `.panel:has(.new)` chooses,** then check
with the test rule: only *Feed the wolves*. *Find the lost wolf* has the class `new` itself, but nothing inside it does.

What's in the brackets can start with `>`, `+` or `~`, to look somewhere else:

| Selector | It chooses panels that have... | Where the red lines are |
|---|---|---|
| `.panel:has(> .title)` | a title **directly** inside them | around both panels |
| `.panel:has(+ .panel)` | another panel straight **after** them | around *Feed the wolves* |

**Use the narrowest one that works.** Whenever something inside a panel changes, CrystalGUI checks its `:has()` again.
`> .title` only looks at what's directly inside the panel, not at everything inside it. Delete the test rule.

### 16. Write a list inside a selector with `:is()` and `:where()`

In step 9, `.panel.new .title, .panel.new .item-name` repeated `.panel.new`. **[:is()](../reference/selectors/selectors.md#is-and-where) takes a list, and chooses anything
that matches one of them.** Put the test rule back with this selector:

```css
.panel.new :is(.title, .item-name) {
    outline: 2px solid red;
}
```

***"Find anything with the class title, or with the class item-name, anywhere inside a new panel."*** It's the same as
the two selectors from step 9, but `.panel.new` is only written once.

**You should see:** red lines around *Find the lost wolf* and its *Emeralds*:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-16.webp" alt="The board with red lines around Find the lost wolf and its Emeralds" width="636">

**If you don't:** check the space before `:is`, and the comma in the brackets. Without the space, `.panel.new:is(...)`
looks for one element that's a new panel **and** a title or an item name, and there isn't one.

**`:where()` chooses exactly the same elements as `:is()`.** Change `:is` to `:where`, and the red lines stay where they
are. The difference is how specific the selector is, which decides which rule wins when two disagree.
[Lesson 4: Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md) explains it. **Delete the
test rule.**

Your board now has an italic note at the bottom, and a gold line on the quest whose reward has gone up. **Neither

of them needed a class or any Java.**

---

## More about types and classes

You can now choose any element on your board. Let's go back to the Java that your selectors match. You'll find out where
types come from, make your own kind of panel, then change a class while the app is open. Step 18 changes your
Java, so you'll need to restart the game after it.

### 17. Find any element's type

So far, this lesson has told you each type, such as `text` and `button`. CrystalGUI has many more kinds of elements. To
write a rule for one, such as a slider, you need to know its type. Let's find the type of `Button`. You already know
what it should be, so you can check your answer.

In `QuestPage.java`, open the `Button` Java class. In IntelliJ, hold **Ctrl** (**⌘** on a Mac) and click `Button`.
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
Java class with no `NAME` normally uses the type of the one it extends. Your `QuestPage` has no `NAME` and extends
`UIElement`, so its type is `element`.

**If a Java class has its own `NAME`, its elements only have that one type.** `Dropdown` extends `Button`, but its
`NAME` is `dropdown`. A rule for `button` doesn't choose it. To style both, use `button, dropdown`.

[Element types](../reference/element-types.md#elements-you-can-use) lists the types of the elements you can use, so you
can look them up there too.

### 18. Make your own kind of panel

So far, `questPanel(...)` adds the class `panel` to each panel. If you made another quest panel in a different
file and forgot that line, `.panel` wouldn't choose it. Let's make a Java class for quest panels that always adds the
class for you.

Put it in `src/main/java/com/example/wolfquest/QuestPanel.java`:

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;

public class QuestPanel extends UIElement {

    public QuestPanel() {
        addClass("panel");
    }
}
```

The constructor runs every time you make a `QuestPanel`, so **every one starts with the CSS class `panel`.** If other
Java classes extend `QuestPanel`, their elements get this CSS class too, because their constructors always run this one.

Now use it on the board. In `QuestPage.java`, find these two lines in `questPanel(...)`:

```java
        UIElement panel = new UIElement();
        panel.addClass("panel");
```

Replace them with this line:

```java
        UIElement panel = new QuestPanel();
```

Restart the game, then open **Wolf quest** again.

**You should see:** the board looks exactly the same. That's right. Both panels still have the class `panel`, but now
`QuestPanel` adds it. `QuestPanel` has no `NAME`, so the panels' type is still `element`, and your map hasn't changed
either.

**If you don't:** if the panels have lost their borders and lighter brown background, check for `addClass("panel")` in
`QuestPanel`'s constructor, with no dot.

**You can also give your own kind of element its own type.** You don't need to here, because `.panel` already chooses
every quest panel. **So don't change your file.** Here's how `QuestPanel` would look with its own type. You pass the
type to `super(...)`. Give it two names, your mod's id and then the type's own name, so it can't be the same as another
mod's type:

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;

public class QuestPanel extends UIElement {

    public static final Name NAME = Name.of("wolfquest", "quest-panel");

    public QuestPanel() {
        super(NAME);
        addClass("panel");        // it can still have a class too
    }
}
```

With this version, `wolfquest|quest-panel` in CSS would choose every `QuestPanel`, but `element` wouldn't choose them any
more. **In CSS, put `|` between the two names.** `quest-panel` on its own wouldn't choose them, because the type is in
your mod's namespace, not CrystalGUI's. Use only lowercase letters, numbers, `-` and `_` in each name, and start each
one with a letter.

> [!WARNING]
> **Don't write `wolfquest:quest-panel` in CSS.** In a selector, CrystalGUI thinks `:quest-panel` is a state, so it skips the
> rule. The log has a message with `Dropping the rule for 'wolfquest:quest-panel'` in it. Use `|`, as in
> `wolfquest|quest-panel`.

**A new type doesn't get the old type's default CSS rules,** which are called
[built-in styles](03-change-the-built-in-styles.md#what-built-in-styles-are). For example, if your Java class extends
`Button` and has its own type, the built-in rules for `button` don't choose it, so it loses its colours and padding. To
keep them, don't give it a type. Use `addClass(...)` instead.

### 19. Change a class while the app is open

If you press **Accept** now, the progress bar fills up, but the quest's panel doesn't change. Players can't tell which
quests they've accepted. Let's make a quest's panel green once they accept it. **Java adds a class to the panel, and CSS
says how that class looks.** It's like putting on a sticker.

The starter's Java already does the first half. Find these lines in `questPanel(...)`, in `QuestPage.java`:

```java
        accept.onPressed.connect(() -> {
            panel.addClass("accepted");
            accept.setEnabled(false);
            accepted++;
            count.setText(accepted + " of " + QUESTS);
            progress.layout(l -> l.widthPercent(accepted * 100 / QUESTS));
            showMatchingQuests();
        });
```

- **`accept.onPressed.connect(...)`** runs the code between `{` and `}` each time a player presses that **Accept**
  button.
- **`panel.addClass("accepted")`** adds the class `accepted` to that button's panel. If the panel already has the class,
  nothing happens.

The other lines disable the button, change the count, fill the progress bar, and hide the quest if *Hide accepted
quests* is ticked. **So the class is already there, and only the CSS is
missing.** Add this rule at the end of `quest.css`:

```css
.panel.accepted {
    background: darkolivegreen;
}
```

This says ***"Find every element that has both the class panel and the class accepted, and make its background dark
olive green."*** It has two classes, so it's more specific than the `.panel` rule that makes the panels brown. When Java
adds or removes a class, CrystalGUI checks which rules now choose that element and the elements inside it, so you don't
need to do anything else. Save the file, then press **Accept** on *Find the lost wolf*.

**You should see:** both panels are brown before you press anything. When you press **Accept**, that quest's panel
turns dark olive green, the count says *1 of 2*, and the progress bar fills up by half. The other panel doesn't change. *Find the lost wolf*
keeps its sky blue border, because its panel still has the class `new` too. Here's the board before you press anything:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-19-before.webp" alt="The board before any quest is accepted. Both panels are dark brown, the count says 0 of 2, and the progress bar is empty" width="636">

And here it is after you press **Accept** on *Find the lost wolf*:

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-19-after.webp" alt="The board after pressing Accept on Find the lost wolf. Its panel is olive green and still has its sky blue border. Feed the wolves is still brown, the count says 1 of 2, and the progress bar is half full"
 width="636">

**If you don't:** check that CSS says `.panel.accepted`, with no space. If you've already pressed **Accept** before
adding the rule, the panel turns green as soon as you save, because it already has the class.

**Java decides when the panel has the class, and CSS decides how it looks.** It's like the house: Java builds it, and
CSS decorates it. These are the methods you can use to change or check a class:

| In Java | What it does |
|---|---|
| `panel.addClass("accepted")` | adds the class |
| `panel.removeClass("accepted")` | removes the class |
| `panel.toggleClass("accepted", true)` | adds the class. With `false`, it removes it |
| `panel.hasClass("accepted")` | says whether the element has the class |
| `panel.toggleClass("accepted", !panel.hasClass("accepted"))` | adds the class if it isn't there, and removes it if it is |

Your quest board now shows players which quests they've accepted!

---

## Choose elements by an attribute

A class says what an element **is**: a panel, a title, a quest that's new. Sometimes what matters is a **value** the
element has, such as how hard a quest is. You'll give each panel that value in Java, then choose panels by it.

### 20. Give each panel a value, and choose by it

The two quests aren't equally hard, and nothing on the board says so. You could add classes such as `easy` and `hard`,
but a quest's level is a value, and there could be many of them. Java can put a value on an element as an **attribute**:
a name, and a value for it.

In `QuestPage.java`, add this import with the others at the top:

```java
import com.crystalgui.ui.dom.Attribute;
```

Add this line below `private static final int QUESTS = 2;`:

```java
    private static final Attribute<String> LEVEL = Attribute.of("level", String.class, "");
```

Then give each panel its level, below the line that makes `findPanel`:

```java
        feedPanel.set(LEVEL, "easy");
        findPanel.set(LEVEL, "very hard");
```

- **`Attribute.of("level", String.class, "")`** makes an attribute called `level`. Its value is text (`String`), and
  it's empty (`""`) on every element that hasn't been given one. The name in quotes is the one your CSS uses.
- **`feedPanel.set(LEVEL, "easy")`** gives that panel the value `easy`.

Now add this rule at the end of `quest.css`:

```css
.panel[level="easy"] .title {
    color: #7be08a;
}
```

**Square brackets ask about an attribute.** This says ***"Find the title inside every panel whose level is easy, and make
it green."*** An attribute counts as much as a class, so the selector has 30 points, more than the 10 of the `.title`
rule that makes titles gold.

Java has changed, so restart the game, then open **Wolf quest** again.

**You should see:** *Feed the wolves* has a green title. *Find the lost wolf* keeps its gold one.

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-20.webp" alt="The two quest panels. The title of Feed the wolves is green, and the title of Find the lost wolf is still gold" width="582">

**If you don't:** if neither title changes, compare the name in `Attribute.of("level", ...)` with the one in
`[level="easy"]`, and the value in `set(LEVEL, "easy")` with the one in the CSS. Each has to be spelled exactly the
same, with the same capital letters.

Each panel now carries its level, and CSS can choose by it.

### 21. Match part of a value

*Very hard* is hard too. If a third quest were *hard*, a rule for every hard quest would need to choose both values.
**You don't have to match the whole value:** the sign in front of the `=` says how much of it has to fit.

Change the rule's selector to each one in this table, saving after each, and see which title it chooses. Change
`#7be08a` to `tomato` too, so the title it chooses is easy to spot:

| Selector | It chooses the title in a panel whose `level` | On this board, that's |
|---|---|---|
| `.panel[level] .title` | has been set, to anything | both |
| `.panel[level="easy"] .title` | is exactly `easy` | *Feed the wolves* |
| `.panel[level^="very"] .title` | **starts with** `very` | *Find the lost wolf* |
| `.panel[level$="hard"] .title` | **ends with** `hard` | *Find the lost wolf* |
| `.panel[level*="ry h"] .title` | **has** `ry h` anywhere in it | *Find the lost wolf* |
| `.panel[level~="hard"] .title` | has `hard` as **one of its words**, with spaces between them | *Find the lost wolf* |
| `.panel[level\|="very"] .title` | is `very`, or starts with `very` **and a hyphen**. It's made for language codes such as `en-GB` | neither, because there's a space after `very` |
| `.panel[level="EASY" i] .title` | is `easy`, **whatever the capital letters**. That's what the `i` says | *Feed the wolves* |

**You should see:** the title or titles in the last column turn orange-red, and only those.

<img src="../../../images/css/core/02-choose-elements-with-selectors/step-21.webp" alt="Eight copies of the two quest panels, each labelled with a selector, with the titles it chooses in orange-red. level^=very, level$=hard, level*=ry h and level~=hard choose Find the lost wolf. level on its own chooses both. level=easy and level=EASY i choose Feed the wolves. level|=very chooses neither" width="880">

**If you don't:** if nothing turns orange-red, check that the value is in quotes and there's no space between the sign
and the `=`. `^ =` isn't a sign CSS knows, so the whole rule is skipped.

Change the rule back to the one from step 20 before you go on:

```css
.panel[level="easy"] .title {
    color: #7be08a;
}
```

**An attribute selector combines like a class does,** with everything else in this lesson:

- with a type or a class, no space between them: `.panel[level="easy"]`
- with a space or [&gt;](../reference/selectors/selectors.md#inside-another-element), for what's inside: `.panel[level="easy"] .title`
- with a state: `.panel[level="easy"]:hover`
- with [:not()](../reference/selectors/selectors.md#not): `.panel:not([level="easy"])` is every panel that isn't easy
- with another attribute, which both have to fit: `.panel[level][reward]`

**Use a class for what an element is, and an attribute for a value it has.** If you find yourself writing classes called
`level-1`, `level-2` and `level-3`, that's an attribute. A class and an id have their own ways of being written, so
`[class="panel"]` doesn't choose anything: write `.panel`.

---

## What a selector can't choose

- **The parts of an element.** CrystalGUI makes some elements, such as buttons and sliders, from smaller elements called
  **parts**. For example, the word *Accept* is a part of its button, so `.panel text` doesn't choose it. With
  `.panel text` in the test rule, there are red lines around *Reward* and *Emeralds*, but not around *Accept*:

  <img src="../../../images/css/core/02-choose-elements-with-selectors/cant-choose.webp" alt="The bottom row of Feed the wolves up close. Reward and Emeralds each have a red line around them. The Accept button and its word have none" width="507">

  [Lesson 7: Use ::part() to style the parts of an element, such as a slider's handle](07-style-element-parts-with-part.md) shows
  how to change it.

---

## Try it yourself

1. Give only the **Accept** button in *Find the lost wolf* a sky blue background, to match its border. Put your rule at
   the end of `quest.css`. **You don't need to change any Java.**
2. Make the details in both panels smaller, `16px`. **Don't use their class, `details`.** Use what comes before them
   instead.
3. **What would `.words.new` choose? And `.words .new`?** Work it out from the map first. Then check with the test rule.

<details>
<summary>Answer</summary>

**1.** The button is inside the panel with both classes:

```css
.panel.new .accept {
    background: skyblue;
}
```

This rule has three classes, so it beats the starter's `.accept` rule, which has one. It also beats `.accept:hover`, so
the button stays sky blue when you point at it.

**2.** In each panel, the details come straight after the title:

```css
.title + text {
    font-size: 16px;
}
```

**3.** `.words.new` doesn't choose anything, because no element has both classes. `.words .new` chooses *Emeralds* in
*Feed the wolves*, because it has the class `new`, and it's inside a `.words`. To check, put each one in the test rule:

```css
.words .new {
    outline: 2px solid red;
}
```

**You should see:** a sky blue **Accept** button in *Find the lost wolf*, and smaller details in both panels. With
`.words .new`, there's a red line around *Emeralds* in *Feed the wolves*. With `.words.new`, there aren't any red lines.
Here's the board with all three answers, using `.words .new` in the test rule:

<img src="../../../images/css/core/02-choose-elements-with-selectors/try-it-answer.webp" alt="The board with the Try it yourself answers. The Accept button in Find the lost wolf is sky blue, the details in both panels are smaller, and Emeralds in Feed the wolves has a red line around it" width="636">

**If you don't:** compare the spaces, dots, [+](../reference/selectors/selectors.md#after-another-element) and [&gt;](../reference/selectors/selectors.md#inside-another-element) in your selectors with the ones above.

Before you use the board for anything else, delete these three rules. Then it'll match the finished files below.

</details>

---

## The finished files

If your board looks different, compare your files with these. They're the [starter quest board](00-get-the-starter-quest-board.md) with this lesson's changes: `quest.css` and `QuestPage.java` have changed, and `QuestPanel.java` is new. The rest of the starter's files are the same.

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

.panel.new {
    border: 2px solid skyblue;
}

text.new {
    color: #ffd257;
}

.panel text {
    text-shadow: 1px 1px 0px black;
}

.panel > text {
    font-style: italic;
}

.words * {
    font-size: 15px;
}

.panel.new > .bottom text {
    color: skyblue;
}

#heading,
.title {
    text-decoration-line: underline;
}

#heading ~ text {
    font-style: italic;
}

.panel:has(.item-name.new) {
    border-left: 6px solid #ffd257;
}

.panel.accepted {
    background: darkolivegreen;
}

.panel[level="easy"] .title {
    color: #7be08a;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/QuestPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.ui.dom.Attribute;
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
    private static final Attribute<String> LEVEL = Attribute.of("level", String.class, "");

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
        UIElement feedPanel = questPanel("Feed the wolves", "Bring 5 bones to the pack.", 10);
        UIElement findPanel = questPanel("Find the lost wolf", "Follow its tracks into the forest.", 5);
        feedPanel.set(LEVEL, "easy");
        findPanel.set(LEVEL, "very hard");
        findPanel.addClass("new");                                   // this whole quest is new
        feedPanel.querySelector(".item-name").addClass("new");       // this quest isn't new, but its reward is
        quests.append(feedPanel, findPanel);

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

        UIElement panel = new QuestPanel();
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
<summary><code>src/main/java/com/example/wolfquest/QuestPanel.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;

public class QuestPanel extends UIElement {

    public QuestPanel() {
        addClass("panel");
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

## Every way to combine selectors

You don't have to read this section now. It's here for when you need to look up a combination. The examples choose
elements on the quest board's [map](#set-up-the-board-for-this-lesson). They leave out any elements that CrystalGUI puts
around the page. To see what one chooses, put it in the test rule from [step 1](#1-test-any-selector).

### What goes between selectors

In the Java here, `title` and `itemName` are both pieces of text:

| What goes between them | What it means | Example | In Java |
|---|---|---|---|
| nothing | they all describe the **same element**. [Step 4](#4-combine-a-type-a-class-and-an-id) lists every combination | `.panel.new` | `panel.addClass("panel")` and `findPanel.addClass("new")`. It chooses the *Find the lost wolf* panel |
| a space | the second one has to be **anywhere inside** the first, which includes directly inside it | `.panel text` | `panel.append(title, details, bottom)`, `bottom.append(item, words, accept)` and `words.append(rewardLabel, itemName)`. It chooses `title` **and** `itemName` |
| [&gt;](../reference/selectors/selectors.md#inside-another-element) | the second one has to be **directly inside** the first | `.panel > text` | the same Java. It chooses `title`, but **not** `itemName` |
| [+](../reference/selectors/selectors.md#after-another-element) | the second one comes **straight after** the first, directly inside the same container | `#heading + .options` | `append(heading, options, ...)` in `QuestPage`. It chooses `options` |
| [~](../reference/selectors/selectors.md#after-another-element) | the second one comes **anywhere after** the first, directly inside the same container | `#heading ~ text` | `append(heading, options, quests, status, note)`. It chooses `note` |
| a comma | the rule is for the first one, **and also** the second | `#heading, .title` | `heading.setId("heading")` and `title.addClass("title")`. It chooses both |

For a space or `>`, `panel` needs the class `panel` too, from `panel.addClass("panel")`.
[What *inside* means in Java](#what-inside-means-in-java) explains the difference between them.

Here are the examples for a space, `>`, `+` and `~`, each in the test rule on the finished board:

<img src="../../../images/css/core/02-choose-elements-with-selectors/between-selectors.webp" alt="Four copies of the finished board, each with a selector above it. .panel text: red lines around all the text in both panels. .panel &gt; text: around the titles and details only. #heading + .options: around the row of options. #heading ~ text: around New quests arrive every morning." width="880">

### Every pair with a space or `>`

You can use a type, a class, an id or [\*](../reference/selectors/selectors.md#everything) on either side of a space or `>`. Here's each kind of container with each kind
of element inside it:

**Anywhere inside, with a space:**

| Container | Element inside it | Selector | It chooses |
|---|---|---|---|
| type | type | `element text` | all twelve pieces of text |
| type | class | `element .item-name` | both *Emeralds* |
| type | id | `element #heading` | *Wolf quests* |
| type | `*` | `element *` | every element inside the board |
| class | type | `.panel text` | the eight pieces of text in the panels |
| class | class | `.panel .item-name` | both *Emeralds* |
| class | id | `.board #heading` | *Wolf quests* |
| class | `*` | `.panel *` | everything inside both panels |
| id | type | `#quests text` | the eight pieces of text in the panels |
| id | class | `#quests .item-name` | both *Emeralds* |
| id | id | `#quests #heading` | nothing. The heading isn't inside `#quests` |
| id | `*` | `#quests *` | both panels, and everything inside them |
| `*` | type | `* text` | all twelve pieces of text |
| `*` | class | `* .item-name` | both *Emeralds* |
| `*` | id | `* #heading` | *Wolf quests* |
| `*` | `*` | `* *` | every element that's inside another one |

**Directly inside, with `>`:**

| Container | Element inside it | Selector | It chooses |
|---|---|---|---|
| type | type | `element > text` | all twelve pieces of text. Each one is directly inside the board, a panel, `.words` or `.status-row`, which are all `element`s |
| type | class | `element > .item-name` | both *Emeralds* |
| type | id | `element > #heading` | *Wolf quests* |
| type | `*` | `element > *` | every element inside the board |
| class | type | `.panel > text` | both titles and both details |
| class | class | `.panel > .item-name` | nothing. Each *Emeralds* is directly inside `.words` |
| class | id | `.board > #heading` | *Wolf quests* |
| class | `*` | `.panel > *` | both titles, both details and both `.bottom` rows |
| id | type | `#quests > text` | nothing. No text is directly inside `#quests` |
| id | class | `#quests > .item-name` | nothing. Each *Emeralds* is directly inside `.words` |
| id | id | `#quests > #heading` | nothing. The heading isn't inside `#quests` |
| id | `*` | `#quests > *` | both panels |
| `*` | type | `* > text` | all twelve pieces of text |
| `*` | class | `* > .item-name` | both *Emeralds* |
| `*` | id | `* > #heading` | *Wolf quests* |
| `*` | `*` | `* > *` | every element that's inside another one |

### Every pair with `+` or `~`

The same kinds of selectors go on either side of `+` and `~`. Both only look at elements directly inside the same
container: the board's five, the two in `.options`, the two panels in `#quests`, what's in each panel, what's in each
bottom row and each `.words`, the two in `.status` and the two in `.status-row`, and the progress bar's one:

| Before | After | Selector | It chooses |
|---|---|---|---|
| id | class | `#heading + .options` | `.options` |
| id | type | `#heading + text` | nothing. `.options` comes straight after the heading |
| id | type | `#heading ~ text` | the note, *New quests arrive every morning.* |
| class | class | `.panel + .panel` | *Find the lost wolf* |
| class | class | `.panel ~ .new` | *Find the lost wolf* |
| id | `*` | `#heading ~ *` | `.options`, `#quests`, `.status` and the note |
| type | type | `text + element` | `.options`, which comes straight after the heading, and both `.bottom` rows, which come straight after the details |
| `*` | type | `* + text` | the note, both details, both *Emeralds* and *0 of 2*. Each comes straight after another element |

### Choose by order, and with brackets

Add any of these to a type, class, id or `*`, with no space before the colon. On its own, each one means the same as
`*` with it. **None of them can follow `::part()`.**

| Selector | It chooses | Example | On this board, it chooses |
|---|---|---|---|
| [:first-child](../reference/selectors/selectors.md#first-child-last-child-and-only-child) | the first element directly inside its container | `#quests > :first-child` | *Feed the wolves* |
| [:last-child](../reference/selectors/selectors.md#first-child-last-child-and-only-child) | the last element directly inside its container | `#quests > :last-child` | *Find the lost wolf* |
| [:only-child](../reference/selectors/selectors.md#first-child-last-child-and-only-child) | an element that's alone in its container | `.bar > :only-child` | `.progress`, the only element in the progress bar |
| [:nth-child(...)](../reference/selectors/selectors.md#nth-child-and-nth-last-child) | the element whose number in its container matches what's in the brackets, counting from 1 | `.panel > :nth-child(2)` | both details |
| [:nth-last-child(...)](../reference/selectors/selectors.md#nth-child-and-nth-last-child) | the same, counting from the last one | `.panel > :nth-last-child(1)` | both `.bottom` rows |
| [:first-of-type](../reference/selectors/selectors.md#the-of-type-selectors), `:last-of-type`, `:only-of-type` | the same as [:first-child](../reference/selectors/selectors.md#first-child-last-child-and-only-child), `:last-child` and `:only-child`, but they only count elements of the same type | `.board > text:last-of-type` | the note |
| [:nth-of-type(...)](../reference/selectors/selectors.md#the-of-type-selectors), `:nth-last-of-type(...)` | the same as [:nth-child(...)](../reference/selectors/selectors.md#nth-child-and-nth-last-child) and `:nth-last-child(...)`, but they only count elements of the same type | `.board > text:nth-of-type(2)` | the note |

| [:empty](../reference/selectors/selectors.md#empty) | an element with no elements directly inside it and no text of its own | `.bar > :empty` | `.progress`. Nothing is inside it, so it's empty, even while it fills up |
| [:not(...)](../reference/selectors/selectors.md#not) | an element that matches **none** of the selectors in the brackets | `.panel:not(.new)` | *Feed the wolves* |
| [:is(...)](../reference/selectors/selectors.md#is-and-where) | an element that matches **any** of the selectors in the brackets | `.panel.new :is(.title, .item-name)` | *Find the lost wolf* and its *Emeralds* |
| [:where(...)](../reference/selectors/selectors.md#is-and-where) | the same as `:is(...)`, but it [adds no points](04-fix-conflicting-rules-with-the-cascade.md) | `.panel.new :where(.title, .item-name)` | *Find the lost wolf* and its *Emeralds* |
| [:has(...)](../reference/selectors/selectors.md#has) | an element with something in it, or after it, that matches what's in the brackets | `.panel:has(.item-name.new)` | *Feed the wolves* |

**What goes in `:nth-child()`'s brackets.** All four `nth` selectors take the same numbers and patterns:

| In the brackets | It counts | `#quests > :nth-child(...)` chooses |
|---|---|---|
| a number, such as `2` | only that one | *Find the lost wolf* |
| `odd` | the 1st, 3rd, 5th and so on | *Feed the wolves* |
| `even` | the 2nd, 4th, 6th and so on | *Find the lost wolf* |
| `2n + 1` | every 2nd one, starting from the 1st. It's the same as `odd` | *Feed the wolves* |
| `n + 2` | every one from the 2nd on | *Find the lost wolf* |
| `-n + 1` | every one up to the 1st | *Feed the wolves* |
| `2 of .new` | the 2nd of the elements that match `.new`. Only [:nth-child()](../reference/selectors/selectors.md#nth-child-and-nth-last-child) and `:nth-last-child()` can have `of` | nothing. Only one panel has the class `new` |

**Things to know about these:**

- **Hidden elements count**, even though they aren't shown. In a list that only makes elements for the rows on the
  screen, only those rows count.
- **`:empty` doesn't count parts.** The word on a button is one of its parts, but the button also has that word as its
  own text, so it isn't empty.
- **`:not()`, `:is()` and `:where()` take a list, with commas.** If CrystalGUI can't use one selector in `:is()` or
  `:where()`, it leaves out only that one. If it can't use one in `:not()`, it drops the whole selector.
- **In `:has()`, each selector starts from the element itself.** It can start with a space, `>`, `+` or `~`, and a space
  is the same as none: `.panel:has(.item-name)` and `.panel:has(> .bottom > .words > .item-name)` both choose both
  panels. `:has()` can't be inside another `:has()`.

### Mix them all

**You can put any of the combinations from step 4 on either side of a space or `>`**, and use any of these selectors in
a list. You can make them as long as you like, but a short one is clearer:

| Selector | In words | It chooses |
|---|---|---|
| `.panel.new button` | buttons anywhere inside a new panel | the **Accept** button in *Find the lost wolf* |
| `#quests > .panel.new` | new panels directly inside the element with the id `quests` | the *Find the lost wolf* panel |
| `#quests .panel.new > .bottom > .words > text.item-name` | text with the class `item-name`, directly inside `.words`. That's directly inside a bottom row, which is directly inside a new panel, which is anywhere inside `#quests` | *Emeralds* in *Find the lost wolf* |
| `.panel:hover text` | text anywhere inside a panel that has the state `:hover` | the text in a panel, while a player points at that panel |
| `.panel.new text.item-name, #heading` | text with the class `item-name` anywhere inside a new panel, and also the element with the id `heading` | *Emeralds* in *Find the lost wolf*, and *Wolf quests* |
| `.panel:has(.item-name.new) > .title` | the title directly inside a panel that has a new item name anywhere inside it | *Feed the wolves* |
| `#quests > :not(:first-child) button` | buttons anywhere inside an element that's directly inside `#quests`, but isn't the first one | the **Accept** button in *Find the lost wolf* |

You can add a **state**, such as `:hover`, to any type, class, id or `*`. [Lesson 6: Use states to style elements when they're hovered, pressed or disabled](06-style-hovered-pressed-and-disabled-states.md) explains them all.

If two rules set the same property on the same element,
[Lesson 4: Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md) explains how CrystalGUI
decides which one is more specific, and what happens if neither is.

### What CSS calls them

Other guides and tools may use these names:

| On this page | CSS's name for it |
|---|---|
| a type on its own, such as `text` | **type selector** |
| the name before `\|` in a type from a mod, such as `wolfquest` in `wolfquest\|quest-panel` | its **namespace** |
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
| a state, such as `:hover`, and everything in [Choose by order, and with brackets](#choose-by-order-and-with-brackets) | **pseudo-class**. [:first-child](../reference/selectors/selectors.md#first-child-last-child-and-only-child) and the others that count are **tree-structural pseudo-classes**, [:not()](../reference/selectors/selectors.md#not), [:is()](../reference/selectors/selectors.md#is-and-where) and `:where()` are **logical combinations**, and [:has()](../reference/selectors/selectors.md#has) is the **relational pseudo-class** |
| `::part()` | **pseudo-element** |

---

## The cheat sheet

The cheat sheet is one CSS file with **every kind of selector and combination from this lesson**. It also covers some
common mistakes. Above each rule, a comment says what its selector means and what it chooses on the quest board. Next to
**Java:**, you'll find the code to use with each type, class or id that needs it.

**Every rule in it is the test rule from [step 1](#1-test-any-selector).** To see what a selector chooses, copy its rule
to the end of your `quest.css` and save. Red lines show what it chooses. Delete that rule before you try another.

> [!WARNING]
> **Copy one rule at a time.** If you add the whole file to your app, you'll see the red lines from every rule at once,
> so you won't be able to tell which selector chose what.

Keep
[selectors-cheat-sheet.css](../../../examples/css/core/02-choose-elements-with-selectors/selectors-cheat-sheet.css)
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
 * quest.css and save. Delete it before you try another.
 *
 * Don't add this whole file to your app, or you'll see every rule's red lines at once.
 *
 * The quest board, from "Get the starter quest board", with the class new added as that page's
 * setup says:
 *
 *   element .board
 *   ├─ text #heading                         Wolf quests
 *   ├─ element .options
 *   │  ├─ textfield .search                  Search quests
 *   │  └─ checkbox                           Hide accepted quests
 *   ├─ element #quests
 *   │  ├─ element .panel
 *   │  │  ├─ text .title                     Feed the wolves
 *   │  │  ├─ text .details                   Bring 5 bones to the pack.
 *   │  │  └─ element .bottom
 *   │  │     ├─ itemview .item               10 emeralds
 *   │  │     ├─ element .words
 *   │  │     │  ├─ text .reward-label        Reward
 *   │  │     │  └─ text .item-name .new      Emeralds
 *   │  │     └─ button .accept               Accept
 *   │  └─ element .panel .new
 *   │     ├─ text .title                     Find the lost wolf
 *   │     ├─ text .details                   Follow its tracks into the forest.
 *   │     └─ element .bottom
 *   │        ├─ itemview .item               5 emeralds
 *   │        ├─ element .words
 *   │        │  ├─ text .reward-label        Reward
 *   │        │  └─ text .item-name           Emeralds
 *   │        └─ button .accept               Accept
 *   ├─ element .status
 *   │  ├─ element .status-row
 *   │  │  ├─ text .status-label              Quests accepted
 *   │  │  └─ text .count                     0 of 2
 *   │  └─ element .bar
 *   │     └─ element .progress
 *   └─ text .note                            New quests arrive every morning.
 *
 * The Java that puts these elements inside each other. The element that you call append(...)
 * on is the one that directly holds the others. In the first line, it's the board itself:
 *
 *   append(heading, options, quests, status, note);
 *   options.append(search, hide);
 *   quests.append(feedPanel, findPanel);
 *   status.append(statusRow, bar);
 *   statusRow.append(statusLabel, count);
 *   bar.append(progress);
 *   panel.append(title, details, bottom);                    (for each panel)
 *   bottom.append(item, words, accept);                      (for each panel)
 *   words.append(rewardLabel, itemName);                     (for each panel)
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
 *  14. Square brackets: a value from your Java
 *  15. Common mistakes, and what CSS can't choose
 */


/* ==== 1. THE FOUR BASIC SELECTORS ======================================================= */

/* Type: every element of one kind. You don't need to add anything else to your Java.
   Java:  new UIText("Feed the wolves")
   Board: all twelve pieces of text. The words on the buttons and the checkbox are parts, which
          ordinary selectors can't choose */
text { outline: 2px solid red; }

/* Type: every button.
   Java:  new Button("Accept")
   Board: both Accept buttons */
button { outline: 2px solid red; }

/* Type: every container that you make with UIElement.
   Java:  new UIElement(), or a Java class that extends it and has no type of its own
   Board: the board, .options, #quests, both panels, both .bottom rows, both .words, .status,
          .status-row, the progress bar and .progress */
element { outline: 2px solid red; }

/* Type: the elements that show a Minecraft item.
   Java:  new ItemView(CgItemStack.of("minecraft:emerald", emeralds))
   Board: both emerald pictures */
itemview { outline: 2px solid red; }

/* Class: every element with this class. In CSS, put a dot before its name.
   Java:  title.addClass("title")
   Board: Feed the wolves and Find the lost wolf */
.title { outline: 2px solid red; }

/* Java:  addClass("panel") in QuestPanel's constructor
   Board: both panels */
.panel { outline: 2px solid red; }

/* Java:  addClass("board") in QuestPage's constructor
   Board: the board itself, which holds everything else */
.board { outline: 2px solid red; }

/* Java:  words.addClass("words")
   Board: the containers that hold Reward and Emeralds in each panel */
.words { outline: 2px solid red; }

/* Java:  itemName.addClass("item-name")
   Board: both pieces of text that say Emeralds */
.item-name { outline: 2px solid red; }

/* Elements of different types can share a class.
   Java:  feedPanel.querySelector(".item-name").addClass("new") and findPanel.addClass("new")
   Board: Emeralds in Feed the wolves, which is text, and the Find the lost wolf panel, which is
          a container */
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

   Java:  UIText itemName = new UIText("Emeralds");     its type is text
          itemName.addClass("item-name");               so text.item-name chooses it */

/* A type and a class: text with the class item-name.
   Board: both Emeralds */
text.item-name { outline: 2px solid red; }

/* Another type and class: text with the class new.
   Board: Emeralds in Feed the wolves */
text.new { outline: 2px solid red; }

/* A type and an id: the text with the id heading.
   Board: Wolf quests */
text#heading { outline: 2px solid red; }

/* Two classes: elements with both classes.
   Board: Emeralds in Feed the wolves */
.item-name.new { outline: 2px solid red; }

/* The same two classes in the other order. This means the same as .item-name.new.
   Board: Emeralds in Feed the wolves */
.new.item-name { outline: 2px solid red; }

/* A class and an id: the element with the id heading, when it also has the class new.
   Board: nothing, unless Java adds the class new to Wolf quests */
#heading.new { outline: 2px solid red; }

/* The same class and id in the other order. This means the same as #heading.new.
   Board: nothing, unless Java adds the class new to Wolf quests */
.new#heading { outline: 2px solid red; }

/* A type and two classes: text with both classes.
   Board: Emeralds in Feed the wolves */
text.item-name.new { outline: 2px solid red; }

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

/* You don't need * here. This means the same as .item-name.
   Board: both Emeralds */
*.item-name { outline: 2px solid red; }


/* ==== 3. A SPACE: ANYWHERE INSIDE =======================================================
   The rule changes the element on the right. It has to be directly inside the one on the
   left, or inside another element that's inside it. It doesn't matter how many elements are
   in between.

   Java:  panel.append(title, details, bottom);
          bottom.append(item, words, accept);
          words.append(rewardLabel, itemName);

   .panel text chooses title AND itemName. itemName is inside words, words is inside the
   bottom row, and the bottom row is inside the panel, so itemName is inside the panel too. */

/* ---- The container is chosen by its type ---- */

/* Text anywhere inside an element with the type element.
   Board: all twelve pieces of text */
element text { outline: 2px solid red; }

/* Elements with the class item-name, anywhere inside an element with the type element.
   Board: both Emeralds */
element .item-name { outline: 2px solid red; }

/* The element with the id heading, anywhere inside an element with the type element.
   Board: Wolf quests */
element #heading { outline: 2px solid red; }

/* Everything inside an element with the type element.
   Board: every element inside the board */
element * { outline: 2px solid red; }

/* ---- The container is chosen by its class ---- */

/* Text anywhere inside a panel.
   Board: the eight pieces of text in the panels */
.panel text { outline: 2px solid red; }

/* Elements with the class item-name, anywhere inside a panel.
   Board: both Emeralds */
.panel .item-name { outline: 2px solid red; }

/* The element with the id heading, anywhere inside the board.
   Board: Wolf quests */
.board #heading { outline: 2px solid red; }

/* Everything inside a panel, but not the panel itself.
   Board: everything inside both panels */
.panel * { outline: 2px solid red; }

/* Everything inside .words, but not .words itself.
   Board: both Reward and both Emeralds */
.words * { outline: 2px solid red; }

/* ---- The container is chosen by its id ---- */

/* Text anywhere inside the element with the id quests.
   Board: the eight pieces of text in the panels */
#quests text { outline: 2px solid red; }

/* Elements with the class item-name, anywhere inside #quests.
   Board: both Emeralds */
#quests .item-name { outline: 2px solid red; }

/* The element with the id heading, anywhere inside #quests.
   Board: nothing, because the heading isn't inside #quests */
#quests #heading { outline: 2px solid red; }

/* Everything inside #quests, but not #quests itself.
   Board: both panels, and everything inside them */
#quests * { outline: 2px solid red; }

/* ---- The container can be any element ---- */

/* Text inside any other element.
   Board: all twelve pieces of text */
* text { outline: 2px solid red; }

/* Elements with the class item-name, inside any other element.
   Board: both Emeralds */
* .item-name { outline: 2px solid red; }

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

   Java:  panel.append(title, details, bottom);
          words.append(rewardLabel, itemName);

   .panel > text ONLY chooses title and details, because the panel appended them. It doesn't
   choose itemName, because words appended that. */

/* ---- The container is chosen by its type ---- */

/* Text directly inside an element with the type element.
   Board: all twelve pieces of text. Each one is directly inside the board, a panel, .words or
          .status-row */
element > text { outline: 2px solid red; }

/* Elements with the class item-name, directly inside an element with the type element.
   Board: both Emeralds */
element > .item-name { outline: 2px solid red; }

/* The element with the id heading, directly inside an element with the type element.
   Board: Wolf quests */
element > #heading { outline: 2px solid red; }

/* Everything directly inside an element with the type element.
   Board: every element inside the board */
element > * { outline: 2px solid red; }

/* ---- The container is chosen by its class ---- */

/* Text directly inside a panel.
   Board: both titles and both details */
.panel > text { outline: 2px solid red; }

/* Text directly inside the board.
   Board: Wolf quests and New quests arrive every morning. */
.board > text { outline: 2px solid red; }

/* Elements with the class item-name, directly inside a panel.
   Board: nothing, because each Emeralds is directly inside .words */
.panel > .item-name { outline: 2px solid red; }

/* The element with the id heading, directly inside the board.
   Board: Wolf quests */
.board > #heading { outline: 2px solid red; }

/* Everything directly inside a panel.
   Board: both titles, both details and both .bottom rows */
.panel > * { outline: 2px solid red; }

/* ---- The container is chosen by its id ---- */

/* Text directly inside #quests.
   Board: nothing, because no text is directly inside #quests */
#quests > text { outline: 2px solid red; }

/* Elements with the class item-name, directly inside #quests.
   Board: nothing, because each Emeralds is directly inside .words */
#quests > .item-name { outline: 2px solid red; }

/* The element with the id heading, directly inside #quests.
   Board: nothing, because the heading isn't inside #quests */
#quests > #heading { outline: 2px solid red; }

/* Everything directly inside #quests.
   Board: both panels */
#quests > * { outline: 2px solid red; }

/* ---- The container can be any element ---- */

/* Text directly inside any other element.
   Board: all twelve pieces of text */
* > text { outline: 2px solid red; }

/* Elements with the class item-name, directly inside any other element.
   Board: both Emeralds */
* > .item-name { outline: 2px solid red; }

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
   Board: the eight pieces of text in the panels */
.board .panel text { outline: 2px solid red; }

/* Text directly inside a panel that's anywhere inside the board.
   Board: both titles and both details */
.board .panel > text { outline: 2px solid red; }

/* Text anywhere inside a panel that's directly inside the board.
   Board: nothing, because the panels are directly inside #quests, not the board */
.board > .panel text { outline: 2px solid red; }

/* Text directly inside a panel that's directly inside the board.
   Board: nothing, because the panels are directly inside #quests, not the board */
.board > .panel > text { outline: 2px solid red; }

/* Text anywhere inside #quests, which is directly inside the board.
   Board: the eight pieces of text in the panels */
.board > #quests text { outline: 2px solid red; }


/* ==== 6. A COMMA: AND ALSO ==============================================================
   One rule for several selectors. Each selector is completely separate, so a container
   before the first one doesn't count for the others. The elements don't have to be inside
   each other in Java. */

/* The element with the id heading, and also every element with the class title.
   Board: Wolf quests, Feed the wolves and Find the lost wolf */
#heading,
.title { outline: 2px solid red; }

/* Titles inside a new panel, and also EVERY item name.
   Board: Find the lost wolf, and both Emeralds */
.panel.new .title, .item-name { outline: 2px solid red; }

/* Titles and item names inside a new panel. The container is in both selectors.
   Board: Find the lost wolf, and its Emeralds */
.panel.new .title, .panel.new .item-name { outline: 2px solid red; }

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
   Java:  panel.append(..., bottom), bottom.append(..., words, ...) and
          words.append(..., itemName)
   Board: Emeralds in Feed the wolves, because it's inside words, which is inside the
          panel's bottom row */
.panel .new { outline: 2px solid red; }

/* >: an element with the class new, directly inside a panel.
   Java:  it would need panel.append(itemName), but words.append(..., itemName) puts it in
          words instead
   Board: nothing, because Emeralds is directly inside .words */
.panel > .new { outline: 2px solid red; }

/* A comma: every panel, and also every element with the class new.
   Board: both panels, and Emeralds in Feed the wolves */
.panel, .new { outline: 2px solid red; }

/* One element with both classes.
   Board: nothing, because no element has both */
.words.new { outline: 2px solid red; }

/* An element with the class new, anywhere inside .words.
   Board: Emeralds in Feed the wolves */
.words .new { outline: 2px solid red; }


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

/* +: straight after. The element with the class options, straight after the heading.
   Java:  append(heading, options, ...)
   Board: .options */
#heading + .options { outline: 2px solid red; }

/* +: a panel straight after another panel.
   Java:  quests.append(feedPanel, findPanel)
   Board: Find the lost wolf */
.panel + .panel { outline: 2px solid red; }

/* +: text straight after a title.
   Java:  panel.append(title, details, bottom)
   Board: both details */
.title + text { outline: 2px solid red; }

/* ~: anywhere after. Text after the heading, directly inside the same container.
   Board: New quests arrive every morning. */
#heading ~ text { outline: 2px solid red; }

/* +: text straight after the heading.
   Board: nothing, because .options comes straight after the heading */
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
   Board: Wolf quests, both titles, both Reward and Quests accepted */
.board text:first-child { outline: 2px solid red; }

/* The second element directly inside each panel.
   Board: both details */
.panel > :nth-child(2) { outline: 2px solid red; }

/* The 1st, 3rd, 5th and so on. even is the 2nd, 4th, 6th, and 3n + 1 is the 1st, 4th, 7th.
   Board: Feed the wolves */
#quests > :nth-child(odd) { outline: 2px solid red; }

/* -of-type only counts elements of the same type. Here, the 2nd piece of text directly
   inside the board.
   Board: New quests arrive every morning. */
.board > text:nth-of-type(2) { outline: 2px solid red; }

/* Text that's 2nd among ALL the elements directly inside the board.
   Board: nothing, because the 2nd is .options */
.board > text:nth-child(2) { outline: 2px solid red; }

/* An element that's alone in its container.
   Board: .progress, the only element in the progress bar */
.bar > :only-child { outline: 2px solid red; }

/* An element with nothing directly inside it and no text of its own.
   Board: .progress, even while it fills up */
.bar > :empty { outline: 2px solid red; }


/* ==== 11. BRACKETS: NOT, IS, WHERE AND HAS ==============================================
   Each takes selectors in brackets, with commas between them. */

/* :not(): every panel that doesn't have the class new.
   Board: Feed the wolves */
.panel:not(.new) { outline: 2px solid red; }

/* :not() with a list: text inside a panel that's neither a title nor an item name.
   Board: both details and both Reward */
.panel text:not(.title, .item-name) { outline: 2px solid red; }

/* :is(): anything that matches one of these, inside a new panel. The same as
   .panel.new .title, .panel.new .item-name
   Board: Find the lost wolf, and its Emeralds */
.panel.new :is(.title, .item-name) { outline: 2px solid red; }

/* :where(): it chooses the same as :is(), but it adds no points in the cascade.
   Board: Find the lost wolf, and its Emeralds */
.panel.new :where(.title, .item-name) { outline: 2px solid red; }

/* :has(): a panel with a new item name anywhere inside it. The panel changes, not the name.
   Board: Feed the wolves */
.panel:has(.item-name.new) { outline: 2px solid red; }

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

/* Text anywhere inside a bottom row that's directly inside a new panel.
   Board: Reward and Emeralds in Find the lost wolf */
.panel.new > .bottom text { outline: 2px solid red; }

/* New panels directly inside the element with the id quests.
   Board: the Find the lost wolf panel */
#quests > .panel.new { outline: 2px solid red; }

/* Text with the class item-name, directly inside .words. That's directly inside a bottom row,
   which is directly inside a new panel, which is anywhere inside #quests.
   Board: Emeralds in Find the lost wolf */
#quests .panel.new > .bottom > .words > text.item-name { outline: 2px solid red; }

/* Text with the class item-name, anywhere inside a new panel, and also the element with the
   id heading.
   Board: Emeralds in Find the lost wolf, and Wolf quests */
.panel.new text.item-name, #heading { outline: 2px solid red; }


/* ==== 13. YOUR OWN KINDS OF ELEMENTS ====================================================
   Your own Java class can add a class to its elements, give them their own type, or both.
   QuestPanel only adds a class. */

/* A class that your own Java class adds to every element it makes.
   Java:  addClass("panel") in QuestPanel's constructor
   Board: both panels */
.panel { outline: 2px solid red; }

/* A type of its own for your Java class: your mod's id, then the type's own name, with | between
   them in CSS. If QuestPanel had this type, element wouldn't choose the panels any more.
   Java:  public static final Name NAME = Name.of("wolfquest", "quest-panel");
          then super(NAME) in the constructor
   Board: nothing, because QuestPanel doesn't have its own type */
wolfquest|quest-panel { outline: 2px solid red; }


/* ==== 14. SQUARE BRACKETS: A VALUE FROM YOUR JAVA ======================================
   An attribute is a name with a value that your Java puts on an element. Steps 20 and 21. */

/* Every panel whose level has been set, to anything.
   Java:  feedPanel.set(LEVEL, "easy") and findPanel.set(LEVEL, "very hard"),
          with LEVEL = Attribute.of("level", String.class, "")
   Board: both panels */
.panel[level] { outline: 2px solid red; }

/* Exactly that value.
   Board: Feed the wolves */
.panel[level="easy"] { outline: 2px solid red; }

/* A value that starts with, ends with, or has those letters anywhere in it.
   Board: Find the lost wolf, for each of the three */
.panel[level^="very"] { outline: 2px solid red; }
.panel[level$="hard"] { outline: 2px solid red; }
.panel[level*="ry h"] { outline: 2px solid red; }

/* A value with that word in it, among words with spaces between them.
   Board: Find the lost wolf */
.panel[level~="hard"] { outline: 2px solid red; }

/* That word, or that word and a hyphen at the start, as in language codes such as en-GB.
   Board: nothing, because there's a space after very */
.panel[level|="very"] { outline: 2px solid red; }

/* Whatever the capital letters: that's what the i says.
   Board: Feed the wolves */
.panel[level="EASY" i] { outline: 2px solid red; }

/* Every panel whose level isn't easy.
   Board: Find the lost wolf */
.panel:not([level="easy"]) { outline: 2px solid red; }


/* ==== 15. COMMON MISTAKES, AND WHAT CSS CAN'T CHOOSE ====================================
   There aren't any rules to try here.

   Common mistakes:

   .Title            isn't the same as .title. Capital letters have to match your Java exactly.
   textbutton        is one type called textbutton, not two types. An element only has one type.
   .paneltext        is one class called paneltext. For text inside a panel, put a space
                     between them: .panel text
   .newtext          is one class called newtext. Put the type first: text.new
   .words*           means the same as .words. For everything inside it, put a space
                     before the *: .words *
   #heading .title   looks for titles inside the heading. For the heading and also the titles,
                     use a comma: #heading, .title
   addClass(".title")
                     shouldn't have the dot. In Java, write addClass("title").
   addClass("title new")
                     makes one class with a space in its name, and CSS can't choose it. Add each
                     class separately.
   wolfquest:quest-panel
                     is the type wolfquest and the state :quest-panel, so CrystalGUI skips the
                     rule. For a type from a mod, put | between its names: wolfquest|quest-panel
   .panel :first-child
                     has a space, so it chooses the first element in every container INSIDE a
                     panel. For the first panel itself, leave out the space: .panel:first-child
   :nth-child(0)     chooses nothing, because counting starts at 1.

   What CSS can't choose:

   The parts of an element, such as the word on a button. Ordinary selectors can't choose them,
   but ::part() can. The guide to ::part() explains how. */
```

</details>

---

## You can now

- match a type, class or id in your Java with its selector in CSS, and find any element's type
- combine selectors to describe one element, choose elements by what they're inside, or use one rule for several
- choose elements by their order, by what comes before them, by what they don't have, by what's inside them, and by
  a value your Java gives them
- read any selector from right to left, test exactly what it chooses, and change an element's classes in Java

---

## Next

You can choose any element on the board. But the checkbox beside *Hide accepted quests* already has a dark square, and
the starter's stylesheet has no rules for it. Next,
[Lesson 3: Use your own rules to change CrystalGUI's built-in styles](03-change-the-built-in-styles.md) shows you where that look
comes from, and how to change it. It starts from a fresh copy of the starter board, so you don't need to keep anything
from this lesson.
