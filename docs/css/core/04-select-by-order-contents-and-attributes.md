---
title: Select elements by their order, contents and attributes
description: Choose the first quest, every other quest, a quest with something new in it or a quest that's hard, without adding a class to any of them.
sidebar_position: 5
kind: lesson
---

# Select elements by their order, contents and attributes

<!-- remake: python tools/studio/studio.py take css/core/04-select-by-order-contents-and-attributes -->

A shop has forty items in a list, and every second one should be slightly darker, so players can follow a row across. You
could give twenty of them a class in Java. Then the shop sells out of the third item, and every class after it is on the
wrong row.

**You don't have to label an element to choose it.** A selector can also ask where it is in its container, what comes
before it, what's inside it, or what value it holds. Move the element, and CSS asks again.

In this lesson, you'll do that on the [starter quest board](00-starter-quest-board.md). Here it is at the end: the quest
whose reward has gone up has a thick gold side, the easy quest has a green title, and the note at the bottom is italic.
**None of those elements has a class for it:**

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/finished.webp" alt="The Wolf quest window at the end of the lesson. Feed the wolves has a thick gold line down its left side and a green title. Find the lost wolf has its usual thin border and gold title. The note at the bottom is italic" width="636">

**Get ready to:**

- choose the first, the last or any numbered element in a container
- choose elements by what comes before them
- leave elements out, with `:not()`
- choose a container by what's inside it, with `:has()`
- give an element a value in Java, and choose by it

---

## Where you'd use it

In lists that change. A shop sells out, a score goes up, a quest moves down. Nobody in these four has a class that says *I'm
third* or *I'm done*:

<p><img src="../../../images/css/core/04-select-by-order-contents-and-attributes/make.webp" alt="Four small game UIs. A leaderboard whose first three places are gold, silver and bronze. A row of five quest steps where the two before the current one are green. A grid of levels where the ones that are not open are faded. Three spells, and the fire one is glowing orange" width="880"></p>

- **`.r:nth-child(1), (2), (3)`:** medals for the top three. When the scores change places, the medals stay where they are.
- **`.step:has(~ .now)`:** every step that has the current one somewhere after it. Those are the ones you've done.
- **`.level:not(.open)`:** whatever isn't open yet is faded.
- **`.spell[element="fire"]`:** a value your Java gives each spell, instead of a class for every kind.

<details>
<summary>The CSS for these</summary>

**`.r:nth-child(1), (2), (3)`**

```css
.list { width: 220px; gap: 5px; }
.r {
    flex-direction: row; justify-content: space-between;
    padding: 5px 14px;
    border-radius: 10px; background: #1d2431;
}
.r:nth-child(1) { background: #b8862b; }
.r:nth-child(2) { background: #7c8798; }
.r:nth-child(3) { background: #8a5a3a; }
```

**`.step:has(~ .now)`**

```css
.col { align-items: center; gap: 18px; }
.cap { font-size: 22px; font-weight: bold; }
.steps { flex-direction: row; gap: 8px; }
.step {
    width: 42px; height: 42px;
    align-items: center; justify-content: center;
    border-radius: 21px; background: #1d2431;
}
.step text { font-size: 19px; font-weight: bold; }
.step.now { border: 3px solid #ffd257; }
.step:has(~ .now) { background: #3f8f5f; }
```

**`.level:not(.open)`**

```css
.grid {
    width: 210px;
    flex-direction: row; flex-wrap: wrap; gap: 10px;
}
.level {
    width: 62px; height: 62px;
    align-items: center; justify-content: center;
    border-radius: 14px; background: #3f6f8f;
}
.level text { font-size: 34px; }
.level:not(.open) { background: #1d2431; opacity: 0.4; }
```

**`.spell[element="fire"]`**

```css
.col { width: 210px; gap: 10px; }
.spell {
    flex-direction: row; align-items: center; gap: 12px;
    padding: 8px 14px;
    border-radius: 14px; background: #1d2431;
}
.spell text { font-size: 20px; }
.spell[element="fire"] { background: linear-gradient(to right, #b03a1e, #e08a2b); }
```

</details>

---

## Four questions a selector can ask

Think of a teacher with a class of children whose names they don't know yet. They can still say exactly who they mean:

| The teacher says | It asks about | In CSS |
|---|---|---|
| *"the first one in the line"* | **order** | `:first-child`, `:nth-child(2)` |
| *"everyone after the girl in red"* | **what comes before** | `~` and `+` |
| *"the one with a frog in their bag"* | **contents** | `:has()` |
| *"whoever is in year 5"* | **a value** | `[year="5"]` |

Nobody had to wear a badge. And if the children change places, *the first one in the line* is somebody else, without the
teacher changing a word.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished,** and the ideas in
  [Lesson 3, Selectors: choose which elements to style](03-selectors.md): classes, a space, `>` and a comma.
- **A fresh copy of [the starter quest board](00-starter-quest-board.md),** open in the game. Its page has
  [a map of every element](00-starter-quest-board.md#whats-on-the-board), which you'll use for guessing.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. Put each new rule at the end of the
  file, then save it.
- **`QuestPage.java`,** in `src/main/java/com/example/wolfquest/`. You'll change it in the setup below, and in step 7.

---

## Set up the board for this lesson

This section is setup. *Find the lost wolf* is a new quest, and the reward for *Feed the wolves* has gone up, so your Java
gives them the class `new`. In `QuestPage.java`, find these two lines in the constructor:

```java
        quests.append(questPanel("Feed the wolves", "Bring 5 bones to the pack.", 10),
                questPanel("Find the lost wolf", "Follow its tracks into the forest.", 5));
```

Replace them with these five:

```java
        UIElement feedPanel = questPanel("Feed the wolves", "Bring 5 bones to the pack.", 10);
        UIElement findPanel = questPanel("Find the lost wolf", "Follow its tracks into the forest.", 5);
        findPanel.addClass("new");                                   // this whole quest is new
        feedPanel.querySelector(".item-name").addClass("new");       // this quest isn't new, but its reward is
        quests.append(feedPanel, findPanel);
```

The panels are the same, but now they have names, `feedPanel` and `findPanel`. `querySelector(".item-name")` finds the
word *Emeralds* inside the first one. **So `new` is on one whole panel, and on one word in the other.** Restart the game,
and open **Wolf quest**.

**You should see:** the same board as before. Nothing in `quest.css` uses the class `new` yet.

**If you don't:** if the game won't start, check the five new lines, including the dot in `".item-name"`.

---

## Choose elements by their order and by what's around them

None of these steps change any Java.

**The elements directly inside a container are in an order: the order that `append(...)` put them in.** For example,
`quests.append(feedPanel, findPanel)` puts *Feed the wolves* first and *Find the lost wolf* second. On the map, the
elements directly inside the same container are in that order, from top to bottom.

### 1. Choose the first or last element in a container

A list often treats its first or last item differently, such as a line under every quest except the last. Put the
test rule, the red outline that shows what a selector chooses, at the end of `quest.css`:

```css
#quests > :first-child {
    outline: 2px solid red;
}
```

**[:first-child](../reference/selectors/selectors.md#first-child-last-child-and-only-child) means *"the first element directly inside its container"*.** It starts with a colon, and you can add
it to any type, class, id or [\*](../reference/selectors/selectors.md#everything). Read the whole selector as ***"Find the element directly inside #quests that comes
first in it."*** Here, `:first-child` is on its own, so it means `*:first-child`.

**You should see:** a red line around the *Feed the wolves* panel:

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-1.webp" alt="The board with a red line around the Feed the wolves panel, which comes first in #quests" width="636">

Now change `:first-child` to `:last-child` and save. The red line moves to *Find the lost wolf*.

**If you don't:** check the colon before `first-child`. If there are red lines inside the panels too, check for the
[&gt;](../reference/selectors/selectors.md#inside-another-element). Without it, `#quests :first-child` chooses the first element in every container anywhere inside `#quests`.

**`:first-child` doesn't mean *"the first one this selector finds"*.** It asks each element whether it comes first in
its own container. **Look at the map, and guess what this one chooses:** `.board text:first-child`.

**You should see:** red lines around *Wolf quests*, both titles, both *Reward*s and *Quests accepted*. Each of them is
the first element directly inside its own container: the board, a panel, `words` or the status strip's row:

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-1-guess.webp" alt="The board with red lines around Wolf quests, both titles, both Reward and Quests accepted" width="636">

### 2. Choose an element by its number in the order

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

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-2.webp" alt="The board with red lines around both details, Bring 5 bones to the pack. and Follow its tracks into the forest." width="636">

**If you don't:** check that the number is in brackets, with no space before them: `:nth-child(2)`.

The brackets can also hold a pattern. Here are three, and
[Choose by order, and with brackets](../reference/selectors/selectors.md#choose-by-order-and-with-brackets) lists them all:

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

### 3. Choose an element by what comes before it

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

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-3.webp" alt="The board after step 3. New quests arrive every morning. is italic. Wolf quests isn't" width="636">

Here's the bottom of the board up close, with the note in italics:

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-3-close.webp" alt="The bottom of the board up close, with New quests arrive every morning. in italics below the status strip" width="880">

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

### 4. Leave elements out with `:not()`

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

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-4.webp" alt="Three copies of the board, each with a selector above it. .panel text:not(.title): red lines around both details, both Reward and both Emeralds. .panel:not(.new): around the Feed the wolves panel. .panel text:not(.title, .item-name): around both details and both Reward" width="880">

**If you don't:** check that the colon comes straight after `text`, with no space. `.panel text :not(.title)` has a
space, so it chooses elements **inside** the text, and there aren't any.

### 5. Choose an element by what's inside it with `:has()`

The reward for *Feed the wolves* has gone up, so its word *Emeralds* has the class `new`. Let's mark that **whole
panel** with a thick gold line down its left side. But the panel doesn't have the class. Only the word inside it does, and
every selector so far changes the element at its right-hand end. Delete the test rule, and add this rule at the end of
`quest.css`:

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

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-5.webp" alt="The board after step 5. The Feed the wolves panel has a thick gold line down its left side. Find the lost wolf doesn't" width="636">

Here's the *Feed the wolves* panel up close, with its thicker gold left side:

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-5-close.webp" alt="The Feed the wolves panel up close, with a thick gold line down its left side" width="585">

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

### 6. Write a list inside a selector with `:is()` and `:where()`

Suppose you want the new quest's title and its *Emeralds*. With a comma, you'd write `.panel.new .title, .panel.new
.item-name`, and repeat `.panel.new`. **[:is()](../reference/selectors/selectors.md#is-and-where) takes a list, and chooses anything
that matches one of them.** Put the test rule back with this selector:

```css
.panel.new :is(.title, .item-name) {
    outline: 2px solid red;
}
```

***"Find anything with the class title, or with the class item-name, anywhere inside a new panel."*** It's the same as
the two selectors with a comma, but `.panel.new` is only written once.

**You should see:** red lines around *Find the lost wolf* and its *Emeralds*:

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-6.webp" alt="The board with red lines around Find the lost wolf and its Emeralds" width="636">

**If you don't:** check the space before `:is`, and the comma in the brackets. Without the space, `.panel.new:is(...)`
looks for one element that's a new panel **and** a title or an item name, and there isn't one.

**`:where()` chooses exactly the same elements as `:is()`.** Change `:is` to `:where`, and the red lines stay where they
are. The difference is how specific the selector is, which decides which rule wins when two disagree.
[Lesson 6, The cascade: decide which rule wins](06-cascade.md) explains it. **Delete the
test rule.**

Your board now has an italic note at the bottom, and a gold line on the quest whose reward has gone up. **Neither
of them needed a new class or any new Java.**

---

## Choose elements by an attribute

A class says what an element **is**: a panel, a title, a quest that's new. Sometimes what matters is a **value** the
element has, such as how hard a quest is. You'll give each panel that value in Java, then choose panels by it.

### 7. Give each panel a value, and choose by it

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

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-7.webp" alt="The two quest panels. The title of Feed the wolves is green, and the title of Find the lost wolf is still gold" width="582">

**If you don't:** if neither title changes, compare the name in `Attribute.of("level", ...)` with the one in
`[level="easy"]`, and the value in `set(LEVEL, "easy")` with the one in the CSS. Each has to be spelled exactly the
same, with the same capital letters.

Each panel now carries its level, and CSS can choose by it.

### 8. Match part of a value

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

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-8.webp" alt="Eight copies of the two quest panels, each labelled with a selector, with the titles it chooses in orange-red. level^=very, level$=hard, level*=ry h and level~=hard choose Find the lost wolf. level on its own chooses both. level=easy and level=EASY i choose Feed the wolves. level|=very chooses neither" width="880">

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

## Try it yourself

1. Make the details in both panels smaller, `16px`. **Don't use their class, `details`.** Use what comes before them.
2. Give every quest that's **hard**, however hard, a `tomato` border.
3. **What would `.panel:not(:has(.new))` choose?** Read it from the inside out, and look at which elements have the class
   `new`. Then check with the test rule.

<details>
<summary>Answer</summary>

**1.** In each panel, the details come straight after the title:

```css
.title + text {
    font-size: 16px;
}
```

**2.** *Hard* is one of the words in `very hard`:

```css
.panel[level~="hard"] {
    border-color: tomato;
}
```

`$=` and `*=` would work on this board too. `~=` says what you mean best, because it looks for the whole word.

**3.** `:has(.new)` is a panel with something new **inside** it, which is *Feed the wolves*. `:not(...)` turns that round,
so it chooses *Find the lost wolf*, even though that panel has the class `new` itself:

```css
.panel:not(:has(.new)) {
    outline: 2px solid red;
}
```

**You should see:** smaller details in both panels, and a bright red border on *Find the lost wolf*, with the test rule's
red line around it:

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/try-it-answer.webp" alt="The board with the Try it yourself answers. The details in both panels are smaller. Find the lost wolf has a bright red border, with the test rule's red line around it" width="636">

**If you don't:** check the brackets in the third selector. There are two pairs, one inside the other.

</details>

---

## The finished files

The starter with every step of this lesson in it. `quest.css` and `QuestPage.java` changed.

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

#heading ~ text {
    font-style: italic;
}

.panel:has(.item-name.new) {
    border-left: 6px solid #ffd257;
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

---

## You can now

- choose an element by its place in its container, or by what comes before it
- leave elements out with `:not()`, and write a list inside a selector with `:is()`
- style a container because of something inside it, with `:has()`
- give an element a value with an `Attribute`, and choose by all of it or part of it

---

## Next

You can choose any element on the board. But the checkbox beside *Hide accepted quests* already has a dark square, and
the starter's stylesheet has no rules for it. Next,
[Lesson 5, Built-in styles: change how elements look by default](05-built-in-styles.md) shows you where that look comes
from, and how to change it. It starts from a fresh copy of the starter.
