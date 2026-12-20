---
title: "Selectors: choose which elements to style"
description: Learn every kind of selector and every way to combine them, with the Java beside the CSS, by styling a quest board.
sidebar_position: 4
kind: lesson
---

# Selectors: choose which elements to style

<!-- remake: python tools/studio/studio.py take css/core/03-selectors -->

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

**In this lesson, you'll use selectors to style the [starter quest board](00-starter-quest-board.md).** It's
a window with two quests, each in its own panel, and you'll make the new quest stand out from the other one. When a
player accepts a quest, its panel will turn green. Here's the board at the end of the lesson, after a player has
accepted *Feed the wolves*:

<img src="../../../images/css/core/03-selectors/finished.webp" alt="The Wolf quest window at the end of the lesson. Wolf quests and both titles are underlined, and the titles and details are italic. Feed the wolves has been accepted, so its panel is olive green, and its Emeralds is gold. Find the lost wolf has a sky blue border, and its Reward and Emeralds are sky blue. The count under the panels says 1 of 2, and the progress bar is half full" width="636">

**Get ready to:**

- match each basic selector with its Java
- combine selectors to choose an element more exactly, or by the elements it's inside
- test any selector, to see exactly which elements it chooses
- find any element's type, and change its classes while the app is open

First, you'll meet the four basic selectors. Then you'll use them on the board, one step at a time.

---

## Where you'd use it

In every rule you'll ever write. The selector is how you say *this one, not that one*. Each picture has one selector as its
label, and everything that stands out in it was chosen by that selector:

<p><img src="../../../images/css/core/03-selectors/make.webp" alt="Four small game UIs. An inventory where two rare items have purple frames. A list of monsters where one, the dragon, is big and red. A party list where the leader has a gold row. A chat where your own messages have blue words" width="880"></p>

- **`.s.rare`:** every slot that's **also** rare. The other slots don't change.
- **`#boss`:** the one element with that id, however many monsters there are.
- **`.party .leader`:** a leader, but only one that's inside the party list.
- **`.mine text`:** all the text anywhere inside a message of yours.

<details>
<summary>The CSS for these</summary>

**`.s.rare`**

```css
.inv {
    width: 190px;
    flex-direction: row; flex-wrap: wrap; gap: 10px;
}
.s {
    width: 54px; height: 54px;
    align-items: center; justify-content: center;
    border: 3px solid #3b475c; border-radius: 12px; background: #1d2431;
}
.s text { font-size: 30px; }
.s.rare { border-color: #b57bff; background: #43306b; }
```

**`#boss`**

```css
.list { width: 200px; gap: 8px; }
.m {
    padding: 5px 14px;
    border-radius: 10px; background: #1d2431;
}
#boss { padding: 12px 14px; background: #a83a3a; }
#boss text { font-size: 26px; font-weight: bold; }
```

**`.party .leader`**

```css
.party { width: 200px; gap: 8px; }
.p {
    flex-direction: row; align-items: center; gap: 12px;
    padding: 8px 14px;
    border-radius: 12px; background: #1d2431;
}
.p text { font-size: 20px; }
.party .leader { background: #8c6a2f; }
```

**`.mine text`**

```css
.chat {
    width: 220px;
    gap: 8px; align-items: flex-start;
}
.msg {
    padding: 6px 14px;
    border-radius: 14px; background: #1d2431;
}
.mine { align-self: flex-end; }
.mine text { color: #7cc7ff; font-weight: bold; }
```

</details>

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

<img src="../../../images/css/core/03-selectors/basic-type.webp" alt="The starter board with a red line around each of its twelve pieces of text: Wolf quests, both titles, both details, both Reward, both Emeralds, Quests accepted, 0 of 2 and New quests arrive every morning. The words on the buttons, the checkbox's words and the text box's hint have no red line" width="636">

Some words on the board have no red line: *Accept*, *Hide accepted quests* and *Search quests*. You wrote
them in Java, but not with `UIText`. `new Button("Accept")` hands the word to the button, and the button makes its own
text from it, as one of its **parts**: the smaller elements that it's made from. The checkbox does the same with its
words. The text box draws its hint, *Search quests*, itself, so the hint isn't an element at all. A rule for `text`
only chooses the text you made. [Lesson 11, Parts: style the pieces inside an element](11-parts.md) shows how to choose parts too.

The rule turns the details gold. The other text keeps its own colour, such as the green *Emeralds*, because the starter
has a more specific rule for it. [Lesson 6, The cascade: decide which rule wins](06-cascade.md) explains which rule wins.

Other kinds of elements have their own types:

| In Java | What it makes | Its type in CSS |
|---|---|---|
| `new UIText("Feed the wolves")` | a piece of text | `text` |
| `new Button("Accept")` | a button | `button` |
| `new UIElement()` | a **container**, which can hold other elements. A panel is one | `element` |

**Each type comes from a line called `NAME` in the element's Java class.** For example, `Button` has
`Name.of("button")`. In [step 11](#11-find-any-elements-type), you'll use `NAME` to find the type of any other element.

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

<img src="../../../images/css/core/03-selectors/basic-class.webp" alt="The starter board with a red line around the two titles, Feed the wolves and Find the lost wolf. Each line goes right across its panel" width="636">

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
  [Classes that already have styles](05-built-in-styles.md#classes-that-already-have-styles) lists them all.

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

<img src="../../../images/css/core/03-selectors/basic-id.webp" alt="The starter board with a red line around Wolf quests, going right across the board" width="636">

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

<img src="../../../images/css/core/03-selectors/test-every-element.webp" alt="The starter board with a red line around every element: the board, the heading, the row of options, the text box, the checkbox, both panels, every piece of text, both emerald pictures, both buttons, the status strip, its row and its progress bar. The word Accept, the checkbox's square and words, and the text box's hint have no red line of their own" width="636">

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

This lesson has five sections. Each one ends with something that works, so you can stop there and come back later:

1. [Test the basic selectors](#test-the-basic-selectors)
2. [Choose an element more exactly](#choose-an-element-more-exactly)
3. [Choose elements inside other elements](#choose-elements-inside-other-elements)
4. [Use several selectors, and tell them apart](#use-several-selectors-and-tell-them-apart)
5. [More about types and classes](#more-about-types-and-classes)

When you need to look one up later, [Selectors: choose which elements a rule styles](../reference/selectors/selectors.md)
has every selector with a picture of what it chooses. It also has tables of
[every way to combine them](../reference/selectors/selectors.md#every-way-to-combine-selectors), and a
[cheat sheet](../reference/selectors/selectors.md#the-cheat-sheet) you can keep open while you write CSS.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** You'll use colours, sizes, borders and
  rows.
- **A fresh copy of [the starter quest board](00-starter-quest-board.md),** open in the game. Its page has a
  picture of the board as it starts.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. Put each new rule at the end of the
  file, unless a step says otherwise, then save it. The window changes without restarting the game.
- **`QuestPage.java`,** in `src/main/java/com/example/wolfquest/`. You'll change it in the setup below, and in step 12.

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

<img src="../../../images/css/core/03-selectors/board-map.webp" alt="The starter board with each element outlined and numbered, from the board itself down to the words inside one panel. The list beside it gives each number's type, id and classes, as in the text map above" width="880">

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

<img src="../../../images/css/core/03-selectors/test-every-element.webp" alt="The starter board with a red line around every element: the board, the heading, the row of options, the text box, the checkbox, both panels, every piece of text, both emerald pictures, both buttons, the status strip, its row and its progress bar. The word Accept, the checkbox's square and words, and the text box's hint have no red line of their own" width="636">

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

<img src="../../../images/css/core/03-selectors/test-basic-selectors.webp" alt="Six copies of the board, each with the test rule's selector above it. text: red lines around all twelve pieces of text. button: around both Accept buttons. .panel: around both panels. .title: around both titles, right across their panels. #quests: around one container holding both panels. #heading: around Wolf quests, right across the board" width="880">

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

<img src="../../../images/css/core/03-selectors/step-2.webp" alt="The board after step 2. The Find the lost wolf panel has a sky blue border, and so does the word Emeralds in Feed the wolves" width="636">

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

<img src="../../../images/css/core/03-selectors/step-3.webp" alt="The board after step 3. Only the Find the lost wolf panel has a sky blue border" width="636">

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

<img src="../../../images/css/core/03-selectors/step-4.webp" alt="The board after step 4. Emeralds in Feed the wolves is gold. Emeralds in Find the lost wolf is still green" width="636">

It's a small change, so here's the *Feed the wolves* panel up close, with its gold *Emeralds*:

<img src="../../../images/css/core/03-selectors/step-4-close.webp" alt="The Feed the wolves panel up close, with a gold Emeralds below Reward" width="591">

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

<img src="../../../images/css/core/03-selectors/inside-panel.webp" alt="The Feed the wolves panel with each element outlined and numbered. The list beside it: the panel; title, details and bottom, directly inside panel; item, words and accept, directly inside bottom; rewardLabel and itemName, directly inside words" width="880">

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

<img src="../../../images/css/core/03-selectors/step-5.webp" alt="The board after step 5. All the text in both panels has a thin black shadow. Wolf quests, the status strip's words and the note don't" width="636">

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

<img src="../../../images/css/core/03-selectors/step-6.webp" alt="The board after step 6. The titles and the details in both panels are italic. Reward and Emeralds are not" width="636">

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
in the file would win. [Lesson 6, The cascade: decide which rule wins](06-cascade.md)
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

<img src="../../../images/css/core/03-selectors/step-7.webp" alt="The board after step 7. Reward and Emeralds are the same small size in both panels" width="636">

Here's the *Feed the wolves* panel up close. *Reward* and *Emeralds* are now the same size:

<img src="../../../images/css/core/03-selectors/step-7-close.webp" alt="The Feed the wolves panel up close. Reward and Emeralds are now the same size" width="582">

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

<img src="../../../images/css/core/03-selectors/step-8.webp" alt="The board after step 8. Reward and Emeralds are sky blue in Find the lost wolf. In Feed the wolves, Reward is still light brown and Emeralds is still gold" width="636">

**If you don't:** check that there's no space in `.panel.new`, but there is one before `text`.

This rule beats the starter's rules for `.reward-label` and `.item-name`, because it has three classes and a type, so it's
more specific. [Lesson 6, The cascade: decide which rule wins](06-cascade.md) explains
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

<img src="../../../images/css/core/03-selectors/step-9.webp" alt="The board after step 9. Wolf quests, Feed the wolves and Find the lost wolf are underlined. No other text is" width="636">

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

<img src="../../../images/css/core/03-selectors/step-10.webp" alt="Four copies of the board, each with a selector above it. .panel .new: a red line around Emeralds in Feed the wolves. .panel.new: around the Find the lost wolf panel. .panel &gt; .new: no red lines. .panel, .new: around both panels, and around Emeralds in Feed the wolves" width="880">

**If you don't:** check that you only changed the selector, and that it's exactly the same as the one in the list.
Compare the spaces too.

If you guessed all four, you can read the most important part of CSS. If any of them surprised you, find the chosen
elements on the map and follow their lines up to the top. That works for any selector. **Now delete the test rule.**

---

## More about types and classes

You can now choose any element on your board. Let's go back to the Java that your selectors match. You'll find out where
types come from, make your own kind of panel, then change a class while the app is open. Step 12 changes your
Java, so you'll need to restart the game after it.

### 11. Find any element's type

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

### 12. Make your own kind of panel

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
[built-in styles](05-built-in-styles.md#what-built-in-styles-are). For example, if your Java class extends
`Button` and has its own type, the built-in rules for `button` don't choose it, so it loses its colours and padding. To
keep them, don't give it a type. Use `addClass(...)` instead.

### 13. Change a class while the app is open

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

<img src="../../../images/css/core/03-selectors/step-13-before.webp" alt="The board before any quest is accepted. Both panels are dark brown, the count says 0 of 2, and the progress bar is empty" width="636">

And here it is after you press **Accept** on *Find the lost wolf*:

<img src="../../../images/css/core/03-selectors/step-13-after.webp" alt="The board after pressing Accept on Find the lost wolf. Its panel is olive green and still has its sky blue border. Feed the wolves is still brown, the count says 1 of 2, and the progress bar is half full"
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

## What a selector can't choose

- **The parts of an element.** CrystalGUI makes some elements, such as buttons and sliders, from smaller elements called
  **parts**. For example, the word *Accept* is a part of its button, so `.panel text` doesn't choose it. With
  `.panel text` in the test rule, there are red lines around *Reward* and *Emeralds*, but not around *Accept*:

  <img src="../../../images/css/core/03-selectors/cant-choose.webp" alt="The bottom row of Feed the wolves up close. Reward and Emeralds each have a red line around them. The Accept button and its word have none" width="507">

  [Lesson 11, Parts: style the pieces inside an element](11-parts.md) shows
  how to change it.

---

## Try it yourself

1. Give only the **Accept** button in *Find the lost wolf* a sky blue background, to match its border. Put your rule at
   the end of `quest.css`. **You don't need to change any Java.**
2. Make *Quests accepted* and the note at the bottom sky blue, **with one rule**. Their classes are `status-label` and
   `note`.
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

**2.** They're in different containers and have different classes, so use a comma:

```css
.status-label,
.note {
    color: skyblue;
}
```

**3.** `.words.new` doesn't choose anything, because no element has both classes. `.words .new` chooses *Emeralds* in
*Feed the wolves*, because it has the class `new`, and it's inside a `.words`. To check, put each one in the test rule:

```css
.words .new {
    outline: 2px solid red;
}
```

**You should see:** a sky blue **Accept** button in *Find the lost wolf*, and sky blue words in the status strip and at the bottom. With
`.words .new`, there's a red line around *Emeralds* in *Feed the wolves*. With `.words.new`, there aren't any red lines.
Here's the board with all three answers, using `.words .new` in the test rule:

<img src="../../../images/css/core/03-selectors/try-it-answer.webp" alt="The board with the Try it yourself answers. The Accept button in Find the lost wolf, Quests accepted and the note at the bottom are sky blue, and Emeralds in Feed the wolves has a red line around it" width="636">

**If you don't:** compare the spaces, dots and commas in your selectors with the ones above.

Before you use the board for anything else, delete these three rules. Then it'll match the finished files below.

</details>

---

## The finished files

If your board looks different, compare your files with these. They're the [starter quest board](00-starter-quest-board.md) with this lesson's changes: `quest.css` and `QuestPage.java` have changed, and `QuestPanel.java` is new. The rest of the starter's files are the same.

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

.panel.accepted {
    background: darkolivegreen;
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
        UIElement feedPanel = questPanel("Feed the wolves", "Bring 5 bones to the pack.", 10);
        UIElement findPanel = questPanel("Find the lost wolf", "Follow its tracks into the forest.", 5);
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

## You can now

- match a type, class or id in your Java with its selector in CSS, and find any element's type
- combine selectors to describe one element, choose elements by what they're inside, or use one rule for several
- read any selector from right to left, test exactly what it chooses, and change an element's classes in Java

---

## Next

So far you've needed a class for almost every element you wanted to change. Sometimes you can't add one, such as to
*every other quest in a list*. Next,
[Lesson 4, Select elements by their order, contents and attributes](04-select-by-order-contents-and-attributes.md) chooses
elements by where they are, what's inside them and the values they hold. It starts from a fresh copy of the starter board,
so you don't need to keep anything from this lesson.
