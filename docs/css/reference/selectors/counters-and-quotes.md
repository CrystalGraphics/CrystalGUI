---
title: "Counters and quotes: number elements and add quotation marks"
description: How to number quests, chapters and steps from CSS, and add quotation marks that change inside each other.
sidebar_position: 18
kind: reference
---

# Counters and quotes: number elements and add quotation marks

<!-- remake: python tools/studio/studio.py take css/reference/selectors/counters-and-quotes -->

A **counter** is a number that CSS keeps for you, such as the *1, 2, 3* down a list of quests. Your CSS says which
elements add to it, and [::before](pseudo-elements.md#before-and-after) writes it in front of their text. Your Java never
numbers anything: add a quest in the middle of the list, and the ones after it move up.

The first card numbers its quests. The second numbers its places, and the creatures inside each place:

<p><img src="../../../../images/css/reference/selectors/counters-and-quotes/numbering.webp" alt="Two slate cards. The first lists 1. Feed the wolves, 2. Clear the den and 3. Find the amulet, with gold numbers. The second lists 1. Forest with 1.1 Wolves and 1.2 Bears under it, then 2. Cave with 2.1 Bats" width="720"></p>

| What | What it does |
|---|---|
| [counter-reset](#counter-reset) | starts a counter |
| [counter-increment](#counter-increment) | adds to it |
| [counter-set](#counter-set) | puts it at a number |
| [counter() and counters()](#counter-and-counters) | write it |
| [quotes](#quotes) | choose the marks that `open-quote` and `close-quote` write |

---

## counter-reset

Starts a counter, with a name you choose. Put it on the element that holds the numbered ones.

```java
UIElement list = new UIElement();
list.addClass("list");
for (String name : List.of("Feed the wolves", "Clear the den", "Find the amulet")) {
    UIText quest = new UIText(name);
    quest.addClass("quest");
    list.append(quest);
}
```

```css
.list {
    counter-reset: quest;
}

.quest::before {
    counter-increment: quest;
    content: counter(quest) ". ";
}
```

The three elements read *1. Feed the wolves*, *2. Clear the den* and *3. Find the amulet*.

Here's a list of five quests with that `::before`. A number after the name is where the counter starts, and each
quest's `::before` adds one before it's written, so `quest 4` makes the first quest 5:

<p><img src="../../../../images/css/reference/selectors/counters-and-quotes/counter-reset.webp" alt="Five quests numbered in gold, twice. With counter-reset quest, they're 1 to 5. With counter-reset quest 4, they're 5 to 9" width="880"></p>

**Values**

| Value | What it does | Try |
|---|---|---|
| A name | starts that counter at 0 | `counter-reset: quest` |
| A name and a number | starts it at that number | `counter-reset: quest 4` |
| Several of them | starts each one | `counter-reset: quest step 10` |
| `none` | starts nothing | `counter-reset: none` |

**How it combines:**

- **The counter lasts for the element, everything inside it, and the elements after it** in the same container.
- **A counter inside a counter of the same name is a new one,** which [counters()](#counter-and-counters) can write
  both of.
- **Without it, the counter still works,** and starts at 0 where it's first used.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## counter-increment

Adds to a counter. Put it on the elements you're numbering, or on their `::before`.

```css
.quest::before {
    counter-increment: quest;
}
```

The same five quests, adding four ways:

<p><img src="../../../../images/css/reference/selectors/counters-and-quotes/counter-increment.webp" alt="The five quests four times. Adding 1: 1 to 5. Adding 10: 10, 20, 30, 40, 50. Adding -1: -1 to -5. With the third quest hidden by display none, the four that show are 1 to 4, with no gap" width="880"></p>

**Values**

| Value | What it does | Try |
|---|---|---|
| A name | adds 1 | `counter-increment: quest` |
| A name and a number | adds that number, which can be below 0 | `counter-increment: quest 10` |
| Several of them | adds to each one | `counter-increment: quest step 2` |
| `none` | adds nothing | `counter-increment: none` |

- **An element with [display](../layout/basics/display-and-visibility.md#display) set to `none` doesn't count,** so a list with a hidden quest has no gap in its numbers.

**How it combines:** it adds to a counter that [counter-reset](#counter-reset) started. With none, it starts one itself at 0 and adds to that.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## counter-set

Puts a counter at a number, where it stands. The elements after count on from there.

```css
.quest.chapter-two {
    counter-set: quest 10;
}
```

Here it's on the fourth quest. The counter goes to 10 there, then that quest's `::before` adds one as usual, so it
reads 11, and the quest after it 12:

<p><img src="../../../../images/css/reference/selectors/counters-and-quotes/counter-set.webp" alt="The five quests twice. With no counter-set, 1 to 5. With counter-set quest 10 on the fourth quest, they read 1, 2, 3, 11, 12" width="880"></p>

**Values** are written like [counter-reset](#counter-reset)'s. The difference: `counter-reset` starts a new counter,
and `counter-set` changes the one that's already there.

**How it combines:** it changes the number without starting a new counter, so it beats [counter-increment](#counter-increment) on the same element.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## counter() and counters()

Write a counter's number. They're values of [content](pseudo-elements.md#content), so they work in `::before` and
`::after` only.

| Value | What it writes | Try |
|---|---|---|
| `counter(name)` | the number | `content: counter(quest) ". "` |
| `counter(name, style)` | the number in a [counter style](#counter-styles) | `content: counter(quest, upper-roman)` |
| `counters(name, separator)` | the numbers of every counter of that name around the element, with the separator, a piece of text in quotes, between them | `content: counters(step, ".")` |
| `counters(name, separator, style)` | the same, in a style | `content: counters(step, "-", lower-alpha)` |

This Java puts a list of creatures inside each place:

```java
UIElement places = new UIElement();
places.addClass("places");

UIElement forest = new UIElement();
forest.addClass("place");
UIText name = new UIText("Forest");
name.addClass("name");
forest.append(name);

UIElement creatures = new UIElement();
creatures.addClass("creatures");
UIText wolves = new UIText("Wolves");
wolves.addClass("creature");
creatures.append(wolves);
forest.append(creatures);
places.append(forest);
```

```css
.places { counter-reset: step; }
.place { counter-increment: step; }
.name::before { content: counter(step) ". "; }

.creatures { counter-reset: step; }
.creature::before { counter-increment: step; content: counters(step, ".") " "; }
```

*Forest* reads *1. Forest*. *Wolves* has two counters called `step` around it, the places' and its own list's, so it
reads *1.1 Wolves*.

### Counter styles

The same three numbers, 7, 8 and 9, in each style:

<p><img src="../../../../images/css/reference/selectors/counters-and-quotes/counter-styles.webp" alt="Nine slate cards, each with three numbers and a name. decimal reads 7 8 9, decimal-leading-zero 07 08 09, lower-roman vii viii ix, upper-roman VII VIII IX, lower-alpha g h i, upper-alpha G H I, lower-greek three Greek letters, disc three dots and square three squares" width="720"></p>

`lower-latin` and `upper-latin` are other names for `lower-alpha` and `upper-alpha`, and `circle` writes a ring. A
number a style can't write, such as 0 in Roman numerals, is written in `decimal`.

**You can make a style of your own with `@counter-style`.** Give it a name and the words or symbols to count with, then
write its name where a style goes. These places are numbered like winners:

```css
@counter-style medal {
    system: fixed;
    symbols: "Gold" "Silver" "Bronze";
}

.name::before { content: counter(step, medal) ": "; }
```

- `symbols` is what the style writes, in order.
- `system` is how it uses them. `fixed` uses each one once, so the first place reads *Gold*, the second *Silver* and the
  third *Bronze*. A fourth reads *4*, because the style has run out. `cyclic` starts again from the first symbol instead,
  so a fourth would read *Gold*.

At the moment, you can't count down with `reversed()`.

**Used in:** no guides at the moment

---

## quotes

Chooses the quotation marks that two values of [content](pseudo-elements.md#content) write: `open-quote` and
`close-quote`. A quote inside another quote gets the second pair, so readers can tell them apart.

```java
UIElement speech = new UIElement();
speech.addClass("say");
speech.append(new UIText("The den said "));

UIText inner = new UIText("go away");
inner.addClass("say");
speech.append(inner);
```

```css
.say { flex-direction: row; }
.say::before { content: open-quote; }
.say::after { content: close-quote; }
```

The default marks, then French ones from `quotes: "«" "»" "‹" "›"`:

<p><img src="../../../../images/css/reference/selectors/counters-and-quotes/quotes.webp" alt="Two slate cards reading The den said go away. The first has curly double quotes around the line and curly single quotes around go away. The second has double angle marks around the line and single angle marks around go away" width="720"></p>

**Values**

| Value | What the marks are | Try |
|---|---|---|
| `auto` | “ ” outside, then ‘ ’ inside | `quotes: auto` |
| Pairs of text in quotes | each pair is one level, opening then closing. The last pair serves every level below it | `quotes: "«" "»" "‹" "›"` |
| `none` | no marks | `quotes: none` |

- **`no-open-quote` and `no-close-quote`** go a level in or out without writing a mark.
- **`auto` doesn't change with the player's language.**

**How it combines:** it only chooses the marks. They appear where [content](pseudo-elements.md#content) says `open-quote` or `close-quote`.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment
