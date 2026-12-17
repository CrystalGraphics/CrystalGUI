---
title: Use states to style elements when they're hovered, pressed or disabled
description: Learn every state, then use them to make your quest board react to the mouse, the keyboard and what players type.
sidebar_position: 6
kind: lesson
---

# Use states to style elements when they're hovered, pressed or disabled

<!-- remake: python tools/studio/studio.py take css/core/06-style-hovered-pressed-and-disabled-states -->

On the [starter quest board](00-get-the-starter-quest-board.md), point at one of the **Accept** buttons, and it turns a
lighter gold. Move the mouse away, and it changes back. The rule that does it only works while the mouse is over the
button. Having the mouse over it is one of the button's **states**. **A state is a condition that can start and stop.
You can write rules that only work while an element has it.**

On the starter, only the buttons and the emeralds use states. Point anywhere else on the board, and nothing changes. In
this lesson, the whole board will react. Panels will light up when players point at them, and an accepted quest will
stay green. The search box will turn red if players type something no quest title has, and the checkbox will change
colour when it's ticked. Players who use the keyboard will always be able to see where they are. Here's the board at the
end of the lesson, while a player points at *Find the lost wolf*:

<img src="../../../images/css/core/06-style-hovered-pressed-and-disabled-states/finished.webp" alt="The starter quest board at the end of the lesson. Feed the wolves has been accepted, so its panel is dark olive green. The mouse is over Find the lost wolf, so its panel is a lighter brown and its title is pale gold" width="636">

**Get ready to:**

- light up a whole panel when players point anywhere on it
- show when a text box is empty, or has text that isn't allowed
- combine states, and stop them from getting in each other's way
- show players which element they're using with the keyboard

---

## What a state is

This line in `QuestPage.java` makes each **Accept** button:

```java
Button accept = new Button("Accept");
accept.addClass("accept");
```

These two rules are in the starter's `quest.css`. Only their backgrounds are shown here:

```css
.accept {
    background: #d9a93f;
}

.accept:hover {
    background: #f0c865;
}
```

`.accept` chooses the button all the time. A colon comes before the name of a state, so `.accept:hover` only chooses the
button while it has the state `:hover`. An element has that state **while the mouse is over it**:

| Where the mouse is | Which rules choose the button | Its background |
|---|---|---|
| away from the button | `.accept` | gold |
| over the button | `.accept` and `.accept:hover`. The second one has more points, so it wins | lighter gold |

Here's an **Accept** button up close, first with the mouse away from it, then with the mouse over it:

<img src="../../../images/css/core/06-style-hovered-pressed-and-disabled-states/hover.webp" alt="An Accept button up close, twice. With the mouse away it's gold, and with the mouse over it it's a lighter gold" width="594">

Remember the line about the porch light on the decorator's list?

> - While it's dark, switch on the porch light.

Nobody changes the list when it gets dark. The line is always there, but it only counts while it's dark.
`.accept:hover` works in the same way. It's always in your stylesheet, but it only counts while the mouse is over the
button.

### What starts a state

Not every state is about the mouse. Different states can be started by a player, your Java or the element itself:

| What starts it | Some examples |
|---|---|
| a player | pointing at an element starts `:hover`, and pressing one starts `:active` |
| your Java | `accept.setEnabled(false)` starts the button's `:disabled` state |
| the element itself | a text box has `:blank` while it's empty, and a checkbox has `:checked` while it's ticked |

[Every state](#every-state) lists them all.

### States and classes

When a player accepts a quest, these two lines in `QuestPage.java` tell CSS about it:

```java
panel.addClass("accepted");       // adds a class, so .accepted chooses the panel
accept.setEnabled(false);         // starts a state, so :disabled chooses the button
```

Both of them change which rules choose an element, but there are two differences:

- **You make up the names of classes.** You can't make up the name of a state, because they all come with CrystalGUI.
- **Your Java adds and removes classes.** You never have to add or remove a state. For example, CrystalGUI starts and
  stops `:hover` as the mouse moves.

If there's a state for what you want, use it. If there isn't, use a class. That's why accepted quests use one:
CrystalGUI doesn't know what a quest is, so it doesn't have a state for accepting one.

### Are they pseudo-classes?

**Yes.** In CSS, the proper name for a state is a **pseudo-class**. *Pseudo* means *not real*. `:hover` works like a
class in a selector, but it isn't a real one, because your Java never adds it. If another guide or tool mentions
pseudo-classes, look for the same names here. In these pages, we always call them **states**.

Some pseudo-classes choose an element by its order or by what's around it, such as [:first-child](../reference/selectors/selectors.md#first-child-last-child-and-only-child) and [:has()](../reference/selectors/selectors.md#has). They
aren't states, so [Lesson 2: Use selectors to choose which elements your CSS changes](02-choose-elements-with-selectors.md)
teaches them. [States CrystalGUI doesn't have](#states-crystalgui-doesnt-have) lists the few that don't exist here.

---

## What you'll do

This lesson's steps are in three sections. Each one ends with something that works, so you can stop there and come back
later:

1. [React to the mouse](#react-to-the-mouse)
2. [React to what players type and tick](#react-to-what-players-type-and-tick)
3. [Show what the keyboard is using](#show-what-the-keyboard-is-using)

After the steps, there are tables for when you need to look something up. You'll also find out how [your own elements
can have a state](#give-your-own-element-a-state).

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** It uses `:hover` and `:active` on the
  button, and this lesson starts from there.
- **A fresh copy of [the starter quest board](00-get-the-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. **Put each new rule at the end of
  the file**, unless a step gives you another place. When a step asks you to guess, wait until you've guessed before you
  save. Save all your other changes straight away.
- **`QuestPage.java`,** in `src/main/java/com/example/wolfquest/`. You'll only change it in step 5.
- **A mouse and a keyboard,** to try every change.

---

## React to the mouse

The buttons already react to the mouse. Now the panels will too. You'll also find out what happens when a state and a
class set the same property.

### 1. Light up a whole panel

A quest's panel looks the same wherever the mouse is. If it lights up, players can tell which quest they're pointing at.
Add this rule:

```css
.panel:hover {
    background: #3a2c1f;
}
```

This says ***"Find every element with the class panel, but only while the mouse is over it, and make its background a
lighter brown."***

Point at an empty part of *Feed the wolves*. Then point at its title, its details and its **Accept** button. **Will the
panel stay lighter the whole time?** Make your guess before you try it.

**You should see:** the panel is lighter brown **wherever you point on it**. When you move the mouse to the other panel,
that one lights up instead:

<img src="../../../images/css/core/06-style-hovered-pressed-and-disabled-states/step-1.webp" alt="The board with the mouse over the details of Feed the wolves. That whole panel is a lighter brown than Find the lost wolf" width="636">

**If you don't:** check that there isn't a space in `.panel:hover`. With a space before the colon, the selector looks
for elements *inside* a panel that the mouse is over.

In `QuestPage.java`, this line puts the title, the details and the bottom row inside the panel:

```java
panel.append(title, details, bottom);
```

**While the mouse is over an element, it's over every container around that element too.** So when you point at the
button, the button, its bottom row and its panel all have `:hover`. So do `#quests` and the whole board.

### 2. Decide which rule goes last

Players can't see which quests they've accepted, because an accepted quest's panel doesn't change. Pressing **Accept**
gives the panel the class `accepted`, so let's make that panel dark olive green:

```css
.panel.accepted {
    background: darkolivegreen;
}
```

Now think about a player who points at an accepted panel. Both of your new rules choose it, and they both set its
background:

| Selector | How to count it | Points |
|---|---|---|
| `.panel:hover` | 1 class and 1 state | 20 |
| `.panel.accepted` | 2 classes | 20 |

**A state has as many points as a class**, so it's a tie, and the lower rule wins. **While you point at an accepted
panel, will it be green or lighter brown?** Make your guess, then save. Press **Accept** on *Feed the wolves*, and keep
the mouse over its panel.

**You should see:** *Feed the wolves* turns dark olive green, and stays green while you point at it. *Find the lost
wolf* hasn't been accepted, so it still turns lighter brown:

<img src="../../../images/css/core/06-style-hovered-pressed-and-disabled-states/step-2.webp" alt="The board after accepting Feed the wolves, with the mouse still over its panel. The panel is dark olive green, not lighter brown" width="636">

**If you don't:** if *Feed the wolves* turns brown while you point at it, check that `.panel.accepted` is below
`.panel:hover` in the file.

Let's see the other order. Leave the window open, so the quest stays accepted. Move the whole `.panel.accepted` rule
**above** `.panel:hover`, and save. Now *Feed the wolves* turns lighter brown while you point at it, so it doesn't look
accepted any more:

<img src="../../../images/css/core/06-style-hovered-pressed-and-disabled-states/step-2-order.webp" alt="The accepted Feed the wolves panel with the mouse over it, with .panel.accepted above .panel:hover. The panel is lighter brown, not olive green" width="591">

**Move `.panel.accepted` back below `.panel:hover`, and save again.**

So which rule should go last? **Ask which one players need to see when both could be used.** Here, knowing that a quest
has been accepted matters more than knowing where the mouse is. It's the same for buttons: a rule for `:disabled` goes
below the one for `:hover`, so a disabled button never looks as if it can be pressed.

**Closing the window starts the board again.** The next time you open it, neither quest has been accepted.

### 3. Choose which element has the state

When a panel lights up, its title could light up too. This time, the mouse is over one element, the panel, and a
**different** element changes. You've seen a selector like that in [Bring the quest panel to
life](../introduction/08-bring-the-quest-panel-to-life.md#5-point-at-one-element-change-another), and the starter's
`.bottom:hover .item` is one too:

```css
.panel:hover .title {
    color: #fff0a8;
}
```

`:hover` is on `.panel`, and `.title` is the element that changes. So it says ***"While the mouse is over a panel, find
every title anywhere inside it, and make its text pale gold."*** The other rule for a title's colour is the starter's
`.title`, with 10 points. **Will your new rule beat it?** Count the points, make your guess, then save. Point at the
details in *Find the lost wolf*, not at its title.

**You should see:** *Find the lost wolf* turns pale gold, even though you're pointing at the details. Its panel lights up
too:

<img src="../../../images/css/core/06-style-hovered-pressed-and-disabled-states/step-3.webp" alt="The board with the mouse over the details of Find the lost wolf. Its panel is lighter brown, and its title is pale gold" width="636">

**If you don't:** check the spaces in `.panel:hover .title`. There has to be one before `.title`, but not before
`:hover`.

`.panel:hover .title` has two classes and a state, so it has 30 points, and wins.

**What if `:hover` were on `.title` instead?** Change the selector to `.panel .title:hover`, and save. Point at the
details again, then at the title. Now the title only changes **when you point at the title itself**. You can put the
state on either element, or on both:

| Selector | When the title turns pale gold |
|---|---|
| `.panel:hover .title` | when the mouse is anywhere over its panel |
| `.panel .title:hover` | when the mouse is over the title itself |
| `.panel:hover .title:hover` | when the mouse is over both. The title is inside the panel, so that's the same as `.panel .title:hover` |

**Change the selector back to `.panel:hover .title`, and save again.**

Your panels now react wherever players point, and accepted quests still look accepted.

---

## React to what players type and tick

The search box and the checkbox work, but they look the same whatever players do with them. You'll use states to show
what players have typed and ticked.

### 4. Show when the text box is empty

Let's make what players type in the search box gold, so it stands out from the board's cream. The hint, *Search
quests*, should keep its own soft colour, so players can tell it apart from what they've typed. A text box has the
state `:blank` **while it's empty**, so this takes two changes. First, in the starter's `textfield` rule, change the
`color` to gold:

```css
textfield {
    padding: 6px;
    border: 1px solid #5c4526;
    border-radius: 8px;
    background: #1b140e;
    color: #ffd257;
}
```

Then add this rule at the end of the file:

```css
textfield:blank {
    color: #f4e9d8;
}
```

The type for `TextField` is `textfield`. The first rule styles it all the time. The second says ***"Find every text box,
but only while it's empty, and make its text cream."*** An empty text box shows its hint, so this is the hint's colour.

The built-in styles have a `textfield:blank` rule too, with a colour for the hint. **So why did you need your own?**
Think about why the starter's gold `.accept` rule beats the built-in rule for disabled buttons. Make your guess, then
save. Click the search box, and type `the`.

**You should see:** while the search box is empty, the hint is a greyish cream. As soon as you type a letter, the hint
disappears, and what you type is gold. Both quests stay, because both titles have *the* in them. When you delete every
letter, the hint comes back. While you're using the search box, it also has the built-in blue line inside its edges.
You'll change that in step 9. Here's the search box up close, first empty, then with `the` typed in it:

<img src="../../../images/css/core/06-style-hovered-pressed-and-disabled-states/step-4.webp" alt="The row with the search box, twice. Empty, it shows the hint Search quests in a greyish cream. With the typed in it, the word is gold, and a blue line is inside the box's edges" width="880">

**If you don't:** if the hint is dark gold, check the spelling of `:blank`, and make sure there's no space before it.

Your `textfield` rule sets `color`. It's on your list, so it beats the built-in `textfield:blank`, even though that one
has more points. **You need your own rule for the state, as the starter does for its buttons.**

The hint is darker than `#f4e9d8`, because CrystalGUI makes a hint half as bright as the text box's `color`. Remember
that when you choose its colour.

### 5. Show when the search can't match anything

Every quest title is made of letters and spaces. If a player types `the 7`, no quest can ever match, but the search box
looks the same, so they can't tell what's wrong. The state `:invalid` means that **what's in the element isn't
allowed**. Let's use it.

CSS doesn't know what's allowed, but Java can say. In `QuestPage.java`, find these lines in the constructor:

```java
        search.addClass("search");
        search.setPlaceholder("Search quests");
```

Add this line below them:

```java
        search.setPattern("[A-Za-z ]*");                            // only letters and spaces
```

**`setPattern("[A-Za-z ]*")`** says what's allowed in the search box. `A-Z` and `a-z` are the capital and lowercase
letters. The space after them allows spaces, and `*` means players can type as many of these characters as they like,
or none at all. Anything else starts the search box's `:invalid` state.

Then add this rule at the end of `quest.css`, to turn the search box's border and text red:

```css
textfield:invalid {
    border-color: tomato;
    color: tomato;
}
```

`tomato` is a bright red. Can you read this rule as a sentence? It says ***"Find every text box, but only while its text
isn't allowed. Make its border and its text bright red."***

**`setPattern(...)` decides when the state starts, and CSS decides how it looks.** Save both files, restart the game,
and open **Wolf quest** again. Click the search box, and type `the 7` slowly. **When will it turn red: at the 7, or
before?** Make your guess before you type the 7.

**You should see:** the text turns red **as soon as you type the 7**. The border turns red too, but you can't see it
yet, because the built-in blue line inside the search box's edges covers it. In step 9, your own outline moves outside
the edges, and then you'll see the red border. Delete the 7, and the text turns gold again. Here's the search box up
close at `the 7`:

<img src="../../../images/css/core/06-style-hovered-pressed-and-disabled-states/step-5.webp" alt="The row with the search box after typing the 7. The text is red, and the blue line inside the box's edges covers its border" width="880">

**If you don't:** if nothing turns red, check the line with `setPattern` in `QuestPage.java`, then restart the game.

A text box checks its text after every character. **While the text isn't allowed, the search box doesn't search for
it,** so the quests stay as they were before you typed the 7. If you click somewhere else while it isn't allowed, the
search box puts back the last text that was allowed. [Text that isn't allowed](#text-that-isnt-allowed) shows other ways
to choose what players can type, such as only numbers.

### 6. Show when the checkbox is ticked

Ticking *Hide accepted quests* hides the quests you've accepted, but the checkbox's words don't change. A checkbox has
the state `:checked` **while it's ticked**. Let's turn the words green while it does:

```css
checkbox:checked {
    color: lightgreen;
}
```

This rule sets the colour on the checkbox itself, but the words are one of its parts. **So why will the words turn
green?** [Lesson 5: Use inheritance to pass styles from a container to its contents](05-pass-styles-down-with-inheritance.md) has the answer. Make your guess, then save. Tick the checkbox, and
move the mouse away from it.

**You should see:** *Hide accepted quests* is cream while the checkbox isn't ticked, and light green while it is. Here's
the checkbox up close, first not ticked, then ticked:

<img src="../../../images/css/core/06-style-hovered-pressed-and-disabled-states/step-6.webp" alt="The row with the checkbox, twice. Not ticked, Hide accepted quests is cream. Ticked, it's light green" width="880">

**If you don't:** check the spelling of `:checked`. If it's wrong, the game's log has a message with
`Dropping the rule for` in it.

The words don't have a colour of their own, so **they inherit the checkbox's**. Before you tick it, the checkbox
doesn't have its own colour either. It inherits cream from `options`, which inherits it from the board.

### 7. Combine two states

Your buttons and panels change when players point at them, so the checkbox should too. Let's make its words pale gold
while players point at it:

```css
checkbox:hover {
    color: #fff0a8;
}
```

Don't add that rule yet, because first we need to think about a **ticked** checkbox. While players point at one, it has
**both** states: `:checked` and `:hover`. `checkbox:checked` and `checkbox:hover` both have 11 points, so the lower rule
wins. But neither order works:

| The lower rule | What players see when they point at a ticked checkbox |
|---|---|
| `checkbox:hover` | the words turn pale gold, as if the checkbox isn't ticked |
| `checkbox:checked` | the words stay the same green, so the checkbox doesn't react |

What we really want is a third colour, for when the checkbox has both states. **To choose an element only while it has
both states, put one straight after the other, with no space between them.** Now you can add both rules:

```css
checkbox:hover {
    color: #fff0a8;
}

checkbox:checked:hover {
    color: #d0ffd0;
}
```

The second rule says ***"Find every checkbox, but only while it's ticked **and** the mouse is over it, and make its text
very pale green."*** **How many points does it have?** Work it out, then save. Point at the checkbox, then click it a
few times without moving the mouse away.

**You should see:** while you point at the checkbox, its words switch between pale gold and very pale green each time
you click. When you move the mouse away, they're cream or light green. Here are all four, up close: not ticked, not
ticked with the mouse over it, ticked, and ticked with the mouse over it:

<img src="../../../images/css/core/06-style-hovered-pressed-and-disabled-states/step-7.webp" alt="The row with the checkbox four times. Not ticked, its words are cream, and pale gold with the mouse over it. Ticked, they're light green, and very pale green with the mouse over it" width="880">

**If you don't:** if the words turn pale gold while the checkbox is ticked, check that there's no space in
`checkbox:checked:hover`.

`checkbox:checked:hover` has a type and two states, so it has 21 points. It beats both of the other rules, so **their
order doesn't matter any more**. The order of the states doesn't matter either: `checkbox:hover:checked` means exactly
the same.

### 8. Use one element's state to change another

When players search, they're looking for a quest to accept. Quests they've already accepted only get in the way, so
let's fade them while there's anything in the search box. The search box has the state, but the panels change. Could one
selector use them both?

```css
/* Wrong: the panels aren't inside the search box. */
.search:not(:blank) .panel.accepted {
    opacity: 0.5;
}
```

`:not(:blank)` means *while it isn't empty*. But this looks for panels **inside** the search box, and there aren't any.
The search box is inside `options`, but the panels are inside `#quests`:

```text
element .board
├─ text #heading
├─ element .options
│  ├─ textfield .search          the search box is inside options
│  └─ checkbox
├─ element #quests
│  ├─ element .panel             the panels are inside #quests
│  └─ element .panel
├─ element .status
└─ text .note
```

**A selector can't go from the search box to the panels, but it can start from a container around both of them.** The
board is one. [:has()](02-choose-elements-with-selectors.md#15-choose-an-element-by-whats-inside-it-with-has)
chooses an element by what's inside it, so it can choose the board while it holds a search box that isn't empty:

```css
.board:has(.search:not(:blank)) .panel.accepted {
    opacity: 0.5;
}
```

This says ***"Find every accepted panel anywhere inside a board that has a search box with something in it, and make it
half see-through."*** Read it in two halves. `.board:has(.search:not(:blank))` chooses the board, but only while its
search box isn't empty. The space and `.panel.accepted` then find the accepted panels inside that board.

`opacity: 0.5` makes an element and everything inside it half see-through, so the board's dark brown shows through.
`1` is solid, and `0` can't be seen at all.

Accept *Feed the wolves*. Then click the search box, and type `the`.

**You should see:** both quests stay, because both titles have *the* in them. *Feed the wolves* fades, and *Find the
lost wolf* doesn't, because it hasn't been accepted. When you delete the letters, *Feed the wolves* is solid again:

<img src="../../../images/css/core/06-style-hovered-pressed-and-disabled-states/step-8.webp" alt="The board after accepting Feed the wolves and typing the in the search box. Feed the wolves is faded, half see-through, and Find the lost wolf isn't" width="636">

**If you don't:** check the spaces. There's only one, before `.panel`, and none inside
`.board:has(.search:not(:blank))`.

Players can now see what they've typed, find out straight away when a search can't match anything, and tell which
quests they've already accepted!

---

## Show what the keyboard is using

Some players use the keyboard instead of the mouse. They press **Tab** to move between the search box, the checkbox and
the buttons, so they need to see which one they've reached.

### 9. Give every element the same outline

The element that gets a player's key presses has **focus**. When players reach it with **Tab**, the built-in styles draw
a line inside its edges, but that line doesn't match your board. The starter has a cream outline for its buttons, in
`.accept:focus-visible`. The search box and the checkbox need one too. You could write a rule for each, but **a state
doesn't need a type, class or id in front of it**. So you only need one. Add this rule, then delete the starter's
`.accept:focus-visible` rule, because this one does its job too:

```css
.board :focus-visible {
    outline: 2px solid #f4e9d8;
    outline-offset: 2px;
}
```

This time, **the space before the colon is there on purpose**. It means *anywhere inside*, and there's no type after it,
so it can choose an element of any type. The rule says ***"Find every element anywhere inside the board, but only while
it has focus and players need to see that. Give it a cream outline, with a small gap."***

Click an empty part of the board, then press **Tab** until you see an outline. Keep pressing **Tab**, and watch where
the outline goes.

**You should see:** the cream outline moves between the search box, the checkbox and the **Accept** buttons. **Tab**
skips the button of any quest you've accepted, because players can't move focus to a disabled element:

<img src="../../../images/css/core/06-style-hovered-pressed-and-disabled-states/step-9.webp" alt="The board after pressing Tab twice. A cream line goes around the checkbox and its words, with a small gap outside them" width="636">

**If you don't:** if the line is inside the checkbox's edges, check for the space after `.board`. Without it, the rule
looks for a board that has focus, not for an element inside it.

If you add another button or text box to the board later, it'll have the same outline without another rule.

### 10. Show where players are typing

When players click the search box, they need to see that they can start typing. They get your outline, but let's make
the border gold too. The state `:focus` means that **an element has focus**. Here's the new rule, but **don't add it
yet:**

```css
textfield:focus {
    border-color: #ffd257;
}
```

A player who types `the 7` is still typing, so their search box has **both** `:focus` and `:invalid`. This rule makes
its border gold, and `textfield:invalid` makes it red. Both have 11 points. **Players need to see the red, so should the
new rule go above `textfield:invalid`, or below it?** Decide, then add it directly above or below that rule, and save.

**It goes above.** Then `textfield:invalid` is lower, so its red wins. Click the search box, type `the 7`, then delete
the 7.

**You should see:** the search box gets a gold border and your cream outline when you click it. At the 7, the border
turns red. When you delete the 7, it turns gold again. When you click an empty part of the board, the border turns
brown, and the outline disappears. Here's the search box up close, first just after you click it, then at `the 7`:

<img src="../../../images/css/core/06-style-hovered-pressed-and-disabled-states/step-10.webp" alt="The row with the search box, twice. Just after it's clicked, its border is gold, with a cream outline outside it. With the 7 typed, its border is red" width="880">

**If you don't:** if the border stays gold when you type the 7, check that `textfield:focus` is above
`textfield:invalid`.

You now have a rule for `:focus` and another for `:focus-visible`. **How are they different?** Click the checkbox. It
has focus now, but it doesn't have an outline. To see that it has focus, go to the rule from step 9. Change its
selector to `.board :focus`, and save. The outline appears, because the checkbox **does** have focus. Change it back to
`.board :focus-visible`, and save again. The outline disappears.

Players who click a checkbox already know where they clicked. Players who reach it with **Tab** need an outline to find
it. In a text box, everyone needs to see where their letters will go:

| What the player does | `:focus` | `:focus-visible` |
|---|---|---|
| clicks a button or a checkbox | yes | no |
| reaches a button or a checkbox with **Tab** | yes | yes |
| clicks a text box, or reaches it with **Tab** | yes | yes |

**For outlines, use `:focus-visible`.** Then they only appear when players need them. Use `:focus` when the change
should always be there, however the element got focus.

### 11. Light up the whole row

The search box and the checkbox are both options for the board. Let's light up their whole row while players use either
of them. `options` can't have focus itself, so `.options:focus` would never work. But an element has `:focus-within`
**while it, or any element inside it, has focus**:

```css
.options:focus-within {
    border-radius: 8px;
    background: #2b2118;
}
```

This line in `QuestPage.java` put the search box and the checkbox inside `options`:

```java
options.append(search, hide);
```

**Which of these will light up the row: clicking the search box, clicking the checkbox, or clicking Accept on *Find the
lost wolf*?** Make your guess, then save and try all three. If you've already accepted that quest, close the board's
window and open it again first.

**You should see:** the row's background turns lighter brown when you click the search box or the checkbox. The lighter
brown disappears when you click **Accept**:

<img src="../../../images/css/core/06-style-hovered-pressed-and-disabled-states/step-11.webp" alt="The board after clicking the search box. It has a gold border and a cream outline, and the row behind the search box and the checkbox is a lighter brown" width="636">

**If you don't:** check the hyphen in `:focus-within`, and make sure there's a dot in front of `options`.

The search box and the checkbox are inside `options`, but the button isn't. `:focus-within` works like `:hover` on your
panels: **every container around the focused element has it too**.

Your whole board now reacts, whether players use a mouse or a keyboard.

---

## Every state

You don't have to read the rest of these sections now. They're here for when you need to look something up. These are
all the states you can use. Each example works on its own, so you can put it in any stylesheet.

### Pointing and pressing

| State | When an element has it | Try | What it does |
|---|---|---|---|
| `:hover` | the mouse is over the element, or an element inside it. A disabled element can have this state too | `.panel:hover { background: #4a3827; }` | makes a panel lighter wherever players point on it |
| `:active` | a player is pressing **that exact element** with the left mouse button. If the element has focus, holding **Space** or **Enter** starts it too, except in text boxes and text editors. A disabled element can have this state too | `button:active { background: #b8862b; }` | makes a button darker while players press it |

**Pressing an element doesn't start `:active` on the containers around it.** If players press a title, the title has
`:active`, but its panel doesn't. The word on a button is different. It can't be pressed on its own, so pressing it
presses the button.

### Focus

The element that gets a player's key presses has **focus**:

| State | When an element has it | Try | What it does |
|---|---|---|---|
| `:focus` | it has focus, however it got there | `textfield:focus { border: 1px solid gold; }` | gives a text box a gold border while players can type in it |
| `:focus-visible` | it has focus, and players need to see that. Reaching an element with **Tab** starts this state, but clicking it doesn't. Text boxes and text editors have this state whenever they have focus. If your Java gives another element focus, this state starts unless the player pressed a mouse button more recently than a key | `button:focus-visible { outline: 2px solid gold; }` | gives a button a gold outline when players reach it with **Tab** |
| `:focus-within` | it has focus, or an element inside it does | `.options:focus-within { background: #3d2e20; }` | lights up a row while players use any element in it |

Most elements that players use, such as buttons, checkboxes, switches, sliders and text boxes, can have focus. An
`ActionButton` can't, and neither can a plain `UIElement` or a `UIText`. You can change that for any element in Java.
For example, this lets a panel have focus:

```java
panel.setFocusPolicy(FocusPolicy.CLICK);        // import com.crystalgui.ui.input.FocusPolicy
```

Replace `CLICK` with one of these to choose how players can give it focus:

| Value | By clicking it | With **Tab** |
|---|---|---|
| `FocusPolicy.CLICK` | yes | yes |
| `FocusPolicy.FOCUSABLE` | no | yes |
| `FocusPolicy.CLICK_NOT_TABBABLE` | yes | no |
| `FocusPolicy.NONE` | no | no |

Your Java can give focus to an element too, unless its value is `NONE`. For example, once the board is in its window,
`document().focus().requestFocus(name)` gives it to the text box.

### What's in an element

| State | When an element has it | Try | What it does |
|---|---|---|---|
| `:checked` | a `Checkbox` is ticked, a `Switch` is on, or a `Tab` is the one that's open. A `MenuItem` has it after your Java runs `setSelected(true)` on it. A `GraphNode` has it while it's selected, and a `SceneToolButton` while players are using its tool | `switch:checked { background: gold; }` | makes a switch gold while it's on |
| `:blank` | a `TextField` is empty, or an `ItemView` or `ItemSlot` has no item. A `NodePort` has it while nothing is connected to it | `itemslot:blank { opacity: 0.5; }` | makes an item slot see-through while it's empty |
| `:invalid` | what's in the element isn't allowed. [Text that isn't allowed](#text-that-isnt-allowed) shows what starts it | `textfield:invalid { color: tomato; }` | turns a text box's text red while it isn't allowed |
| `:valid` | a `TextField` or a `TextControl` has something that's allowed. Other elements never have `:valid`, even when they aren't `:invalid` | `textfield:valid { color: lightgreen; }` | turns a text box's text light green while it's allowed |
| `:placeholder-shown` | a `TextField` is empty and has a hint. It has it even while the hint isn't drawn: a text box only draws its hint while it has focus, unless your Java runs `setPlaceholderShownUnfocused(true)` on it | `textfield:placeholder-shown:focus { color: #b8a88f; }` | makes the hint light brown while players can see it |
| `:indeterminate` | a `ProgressBar` doesn't know how much is done, so it has no fraction to show | `progressbar:indeterminate { opacity: 0.6; }` | makes a progress bar fainter while it's waiting |

**To find out if another element uses one of these,** open its Java class, as you do to find its type. If it has
`isChecked()`, it uses `:checked`. `isBlank()` is for `:blank`, `isInvalid()` is for `:invalid`, `checksInput()` is for
`:valid`, `isPlaceholderShown()` is for `:placeholder-shown`, and `isIndeterminate()` is for `:indeterminate`. If you
can't find the method, look in the class it extends. `UIElement` has all six too, but only its `isInvalid()` can answer
`true`.

### Whether players can use an element

| State | When an element has it | Try | What it does |
|---|---|---|---|
| `:disabled` | your Java has run `setEnabled(false)` on it. An `ItemSlot` for a crafting result also has it while players can't take the result | `button:disabled { color: #b8a88f; }` | makes the word on a disabled button light brown |
| `:enabled` | it isn't disabled. That includes elements players can't use anyway, such as text | `button:enabled { font-weight: bold; }` | makes the word on a button bold until the button is disabled |
| `:read-write` | players can type in it: a `TextField` that isn't disabled, or a `TextEditor` that isn't disabled or read-only | `texteditor:read-write { background: #1e1a14; }` | gives a text editor a dark background while players can edit it |
| `:read-only` | players can't type in it. **Every element that isn't `:read-write` has it, including panels and text,** so name a type too | `texteditor:read-only { opacity: 0.7; }` | makes a text editor fainter while players can't edit it |

**Disabling a container doesn't disable the elements inside it.** After `panel.setEnabled(false)`, the panel has
`:disabled`, but its button doesn't. Disable each button as well.

### Other states

| State | When an element has it | Try | What it does |
|---|---|---|---|
| `:open` | a `Popover` or `Menu` is open, or the list that a `Dropdown` opens. So is a `Dialog`, and other elements that open, such as the find bar in a text editor. A popover, menu or list starts it once it has a size and position | `dialog:open { border: 1px solid gold; }` | gives a dialog a gold border while it's open |
| `:popover-open` | the same as `:open`, but only for a `Popover`, a `Menu` and the list that a `Dropdown` opens | `menu:popover-open { border: 1px solid gold; }` | gives a menu a gold border while it's open |
| `:state(name)` | your element's own Java class has run `setState(name, true)`. [Give your own element a state](#give-your-own-element-a-state) shows how | `.panel:state(accepted) { background: darkolivegreen; }` | makes a panel green while its own Java says it's accepted |
| `:modal` | a `Dialog` that your Java opened with `showModal()`. Players can't use anything else until it closes | `dialog:modal { border: 2px solid gold; }` | gives a dialog a gold border while it blocks the rest |
| `:occluded` | a `SceneMarker` is behind a block. It's a marker in a 3D view of the world | `scenemarker:occluded { opacity: 0.2; }` | makes a marker very faint while it's behind a block |

### The root element

`:root` is different from the others. It isn't about what's happening to an element, only about where the element is.
**It chooses the root element: the one element that isn't inside any other element.** In CrystalGUI, each app has its
own, called its `document`. CrystalGUI makes it for your app, and puts each of your app's windows inside it, with your
page inside the window. So `:root` doesn't choose your page. It chooses the `document`, which passes inherited styles
down to your page:

```css
:root {
    font-style: italic;
}
```

This makes text italic, unless a rule or a closer container sets `font-style`. **To style only your page, use its class
instead**, such as `.board`.

**`:root` is also useful for CSS variables**, which are names you give to values, such as `--gold`. If you set one in a
rule for `:root`, every element in your app can use it, because they're all inside the root element. [Lesson 9: Use CSS variables to reuse colours and sizes](09-reuse-colours-and-sizes-with-variables.md) shows how.

### Where the names come from

Those are all 20 names you can use, as well as `:state()`. They come from the Java enum `PseudoClasses`. To get the name
for CSS, make the Java name lowercase, change each `_` to `-`, and put a colon in front. So `FOCUS_VISIBLE` is
`:focus-visible`.

### States CrystalGUI doesn't have

**Some of CSS's pseudo-classes aren't states.** [:first-child](../reference/selectors/selectors.md#first-child-last-child-and-only-child), [:not()](../reference/selectors/selectors.md#not), [:has()](../reference/selectors/selectors.md#has) and the others that choose an
element by its order or by what's around it are in [Choose elements by their order and by what's around
them](02-choose-elements-with-selectors.md#choose-elements-by-their-order-and-by-whats-around-them).

**A few states aren't about the mouse or typing at all.** You won't need them often, but you'll meet them in CSS
from the web:

| State | An element has it while | Try |
|---|---|---|
| `:lang(ja)` | its language is Japanese. Your Java sets the language with `set(Attribute.LANG, "ja")`, on the element or on anything it's inside | `text:lang(ja) { font-size: 24px; }` |
| `:dir(ltr)` | always, because CrystalGUI lays everything out from left to right. `:dir(rtl)` is never true | `text:dir(ltr) { text-align: left; }` |
| `:link` | it has a link address, which your Java sets with `set(Attribute.HREF, ...)` | `text:link { color: #7bb3ff; }` |
| `:target` | your Java has marked it as the one to point the player at, with `set(Attribute.TARGET, true)` | `.panel:target { border: 2px solid white; }` |
| `:required` | it has a `required` attribute. `:optional` is something players can type in that hasn't | `textfield:required { border: 1px solid gold; }` |
| `:default` | it has a `default` attribute, such as the button that Enter should press | `button:default { font-weight: bold; }` |
| `:defined` | always. On the web it's false until an element's code has loaded | `button:defined { color: white; }` |

[States](../reference/selectors/states.md) has every state on one page, for looking one up.

**Some states from web browsers never happen here,** such as `:visited`, `:fullscreen` and `:in-range`, because
CrystalGUI's elements have nothing that would start them. A rule with one loads, and is never used. [Stylesheets written
for a browser](../reference/web-compatibility.md#states-that-never-match) lists them.

**For any other name CrystalGUI doesn't know,** the reason suggests [a state of your element's
own](#give-your-own-element-a-state), such as `':locked' isn't supported. A state of an element's own is
':state(locked)'`.

---

## Text that isn't allowed

`:invalid` starts when your Java says that what's in an element isn't allowed. For a text box, you can do that in
several ways. Here, `name` is a text box for a name, and `level` is another one, for a number:

| Java | What isn't allowed |
|---|---|
| `name.setPattern("[A-Za-z ]*");` | any character that isn't a letter from `A` to `Z`, a letter from `a` to `z`, or a space |
| `name.setTextValidator(text -> text.length() <= 12);` | a name with more than 12 characters. Your code is given the text, and it's allowed if the answer is `true` |
| `level.setMode(TextField.Mode.INTEGER).setRange(1, 10);` | any number below `1` or above `10`. Players can only type digits. If the number is too low or too high when they press **Enter**, it changes to `1` or `10`. An empty box isn't allowed either, so it has both `:blank` and `:invalid` |

You can also stop players from typing certain characters at all. `name.setCharPattern("[A-Za-z ]")` ignores any
character they type that isn't a letter or a space. There's no `*` this time, because it checks one character at a time.

Other elements can have `:invalid` too. For example, your Java could use it for a quest that has ended. Give the panel a
reason, in any words you like. To stop the state, give it an empty one:

```java
panel.set(Attribute.INVALID, "This quest has ended.");        // import com.crystalgui.ui.dom.Attribute
panel.set(Attribute.INVALID, "");                             // not invalid any more
```

`.panel:invalid` would now choose that panel until the second line runs. Players don't see the reason unless you show it
yourself, such as in a `UIText`.

---

## Every way to use a state

You can add a state to any selector. What it chooses depends on **where the state goes**. These examples use your board,
where these lines decide which elements are inside which:

```java
panel.append(title, details, bottom);                  // each quest's panel
words.append(rewardLabel, itemName);                   // the words in each panel's bottom row
append(heading, options, quests, status, note);        // the whole board
```

| Where the state goes | Example | What it chooses | Points |
|---|---|---|---|
| after a type | `button:hover` | a button, while the mouse is over it | 11 |
| after a class | `.title:hover` | a title, while the mouse is over it | 20 |
| after an id | `#heading:hover` | *Wolf quests*, while the mouse is over it | 110 |
| on its own, or after `*` | `:hover` or `*:hover` | every element the mouse is over, including every container around it | 10 |
| after several names | `.panel.accepted:hover` | an accepted quest's panel, while the mouse is over it | 30 |
| after another state | `checkbox:checked:hover` | a checkbox, while it's ticked **and** the mouse is over it | 21 |
| on a container, before a space | `.panel:hover text` | all the text anywhere inside a panel, while the mouse is over that panel: its title, its details, *Reward* and *Emeralds* | 21 |
| on a container, before `>` | `.panel:hover > text` | only the text directly inside a panel, while the mouse is over that panel: its title and its details | 21 |
| on an element inside a container | `.panel text:hover` | text anywhere inside a panel, while the mouse is over **that text** | 21 |
| on both | `.panel:hover button:enabled` | a panel's **Accept** button, while the mouse is anywhere over that panel, and the button isn't disabled | 31 |
| on its own, after a space | `.board :focus-visible` | any element anywhere inside the board, while it has `:focus-visible` | 20 |
| in a comma list | `button:hover, button:focus-visible` | a button, while it has **either** state, or both. Count each selector separately | 11 each |
| before a part | `button:hover::part(label)` | the word on a button, while the mouse is over the button | 12 |
| after a part | `dropdown::part(menu):open` | the list that a dropdown opens, while it's open | 12 |
| inside [:has()](../reference/selectors/selectors.md#has) | `.board:has(checkbox:checked)` | the board, while a checkbox anywhere inside it is ticked | 21 |
| inside [:not()](../reference/selectors/selectors.md#not) | `button:not(:hover)` | every button that the mouse **isn't** over | 11 |

[Lesson 7: Use ::part() to style the parts of an element, such as a slider's handle](07-style-element-parts-with-part.md) explains
parts.

---

## Put your states in order

An element can have several states at once, so more than one rule can set the same property. If the rules have the same
points, the lowest one wins. **Put the state that players most need to see last.** These orders work well:

| For | Put the rules in this order, from top to bottom |
|---|---|
| a button | `button`, `button:hover`, `button:active`, then `button:disabled` |
| a checkbox | `checkbox`, `checkbox:hover`, `checkbox:checked`, then `checkbox:disabled` |
| a text box | `textfield`, `textfield:blank`, `textfield:hover`, `textfield:focus`, `textfield:invalid`, then `textfield:disabled` |

If neither order works, write another rule with both states, as you did in step 7. It has more points, so it wins from
any position. **That means it beats `checkbox:disabled` too.** If a ticked checkbox could be disabled, add `:enabled`,
so the rule doesn't choose the checkbox while it's disabled:

```css
checkbox:enabled:checked:hover {
    color: #d0ffd0;
}
```

---

## Give your own element a state

A Java class that you write can give its elements a state in two ways: **a state of its own**, with any name you choose,
or **one of CrystalGUI's**. **You don't need to change your board**, because the class `accepted` works well, and the starter's Java uses it to
hide accepted quests. Use a
state when the condition belongs to the element itself, and only its own Java should start and stop it.

### A state of its own, with `:state()`

Inside your own class, `setState(name, on)` turns a state on or off. CSS chooses it with `:state(name)`. Here's a
`QuestPanel` with a state called `accepted`:

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;

public class QuestPanel extends UIElement {

    public QuestPanel() {
        addClass("panel");
    }

    public void setAccepted(boolean accepted) {
        setState("accepted", accepted);       // the panel has :state(accepted) while this is true
    }
}
```

To use it, `questPanel(...)` would make the panel with `QuestPanel panel = new QuestPanel();`. When the button is
pressed, `panel.setAccepted(true);` would replace `panel.addClass("accepted");`. Then this rule would choose the panel
of each accepted quest:

```css
.panel:state(accepted) {
    background: darkolivegreen;
}
```

- **Only the element's own class can call `setState(...)`.** Other code calls a method you write, such as
  `setAccepted(true)`. That's the difference from a class, which any code can add.
- **The name is up to you**, but it has to be a CSS name: letters, numbers, `-` and `_`, starting with a letter.
- **It has nothing to do with CrystalGUI's states.** `setState("hover", true)` starts `:state(hover)`, not `:hover`.
- **`:state(accepted)` counts as many points as a class.** CrystalGUI finds the rules again by itself, so you don't
  need anything else.

### One of CrystalGUI's states

If your element works like one that already has a state, such as your own kind of checkbox, it can use that state.
For example, an accepted quest is like a ticked checkbox, so you could use `:checked`. `UIElement` has a method for each
of these states, and CrystalGUI uses its answer:

| To decide when an element has | Write your own version of |
|---|---|
| `:checked` | `isChecked()` |
| `:blank` | `isBlank()` |
| `:invalid` | `isInvalid()` |

Here's a `QuestPanel` that has `:checked` while its quest is accepted:

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;

public class QuestPanel extends UIElement {

    private boolean accepted = false;

    public QuestPanel() {
        addClass("panel");
    }

    @Override
    public boolean isChecked() {
        return accepted;              // the panel has :checked while this is true
    }

    public void setAccepted(boolean accepted) {
        this.accepted = accepted;
        invalidateStyleMatch();       // tells CrystalGUI that the answer may have changed
    }
}
```

**Always run `invalidateStyleMatch()` after the answer changes.** It tells CrystalGUI to work out again which rules
choose the panel. Without it, the panel can keep its old styles.

To use it, `questPanel(...)` would make the panel with `QuestPanel panel = new QuestPanel();`. When the button is
pressed, `panel.setAccepted(true);` would replace `panel.addClass("accepted");`. Then `.panel:checked` would choose the
panel of each accepted quest:

```css
.panel:checked {
    background: darkolivegreen;
}
```

---

## Keep a state on while you style it

Some states are hard to look at while you change your CSS. For example, `:hover` stops as soon as you move the mouse to
your editor. While you're testing, your Java can keep a state on:

```java
import com.crystalgui.style.PseudoClasses;

accept.forceState(PseudoClasses.HOVER, true);       // always uses the rules for :hover
accept.forceState(PseudoClasses.HOVER, false);      // never uses them, even with the mouse over it
accept.forceState(PseudoClasses.HOVER, null);       // works normally again
```

Use one of those three lines at a time. For a different state, replace `HOVER` with its name in capital letters, and
change each `-` to `_`. So `:focus-visible` is `PseudoClasses.FOCUS_VISIBLE`.

**This only changes which rules choose the element.** For example, `PseudoClasses.DISABLED` makes a button look
disabled, but players can still press it. Delete the line when you've finished testing.

---

## When a state doesn't work

Find what you see, then check what might be causing it:

| What you see | What to check |
|---|---|
| **The rule never works, and the game's log has a message with `Dropping the rule for` in it** | the spelling of the state. CrystalGUI doesn't know that name, so it skips the selector, and the message ends with the reason. If it's in a comma list, the other selectors still work |
| **The rule never works, and there's no message** | the spaces. `.panel:hover` chooses the panel, but `.panel :hover` chooses elements inside it. If the spaces are right, look for a rule that beats yours with [When the wrong rule wins](04-fix-conflicting-rules-with-the-cascade.md#when-the-wrong-rule-wins) |
| **One state hides another** | their points and order. [Put your states in order](#put-your-states-in-order) shows which ones to put last |
| **Pressing a panel doesn't start its `:active`** | which element players press. Only that exact element has `:active`, not the panel around it |
| **`:focus` never starts** | whether the element can have focus. [Focus](#focus) shows how to let it |
| **An outline appears when players click a button** | the state's name. Use `:focus-visible` instead of `:focus` |
| **A state on one element should change another, but doesn't** | which element is inside which. The element that changes has to be inside the one with the state. If it isn't, start from a container around both of them with [:has()](../reference/selectors/selectors.md#has), as in step 8 |
| **Your own element has the state, but keeps its old styles** | if you wrote your own `isChecked()` or similar, whether your Java runs `invalidateStyleMatch()` each time the answer changes. `setState(...)` does that for you |
| **A change is smooth when the state starts, but not when it stops** | which rule has the `transition`. Put it in the rule without the state, as in [Make the change smooth](../introduction/08-bring-the-quest-panel-to-life.md#2-make-the-change-smooth) |

---

## Try it yourself

1. While players point at an **accepted** quest, give its panel a pale green border, `#d9f59a`. The other panels'
   borders shouldn't change. **Write one new rule, and work out its points first.**
2. Your buttons turn a lighter gold when players point at them. Make them do the same when players reach them with
   **Tab**. Their colour for being pressed still has to work. **You don't need a new rule.**
3. Suppose you add this rule at the end of `quest.css`. **What colour will the *Find the lost wolf* title be while you
   point at its details? And while you point at the title itself?** Count the points and make your guesses, then add
   the rule and see if you're right:

```css
.panel .title:hover {
    color: tomato;
}
```

<details>
<summary>Answer</summary>

**1.** Put this rule anywhere in `quest.css`:

```css
.panel.accepted:hover {
    border-color: #d9f59a;
}
```

It has two classes and a state, so it has 30 points. That beats the starter's `.panel`, which sets the border with 10
points, so the order doesn't matter.

**2.** Change the selector in the starter's `.accept:hover` rule to a list, and **leave the rule where it is**:

```css
.accept:hover,
.accept:focus-visible {
    background: #f0c865;
}
```

Each selector in the list has 20 points, the same as `.accept:active`. That rule is lower in the file, so its colour
still wins while players press the button. If you put the new list at the end of `quest.css` instead, it would beat it.

**3.** While you point at the details, the title is **pale gold**. Only `.panel:hover .title` and `.title` choose it, and
`.panel:hover .title` has more points. While you point at the title, it's **bright red**. The title and its panel both
have `:hover` now, so `.panel .title:hover` chooses the title too. It has 30 points, the same as `.panel:hover .title`,
and it's lower in the file.

**You should see:** for part 1, an accepted panel's border turns pale green while you point anywhere on the panel. For
part 2, a button turns a lighter gold when you reach it with **Tab**, and it still turns darker while you hold
**Space**. For part 3, the title is the colours described above.

<img src="../../../images/css/core/06-style-hovered-pressed-and-disabled-states/try-it-answer.webp" alt="The board with the Try it yourself answers, after accepting Feed the wolves. The mouse is over its panel, which has a pale green border" width="636">

**If you don't:** for part 1, check that there are no spaces in `.panel.accepted:hover`. For part 2, check for the comma
after `.accept:hover`, and make sure the rule is still above `.accept:active`. For part 3, check that the new rule is at
the end of the file.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. They're the [starter quest
board](00-get-the-starter-quest-board.md) with this lesson's changes: `quest.css` has changed, and `QuestPage.java` has
the line from step 5. The other files are the same as the starter's. The answers to *Try it yourself* aren't in them.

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
    color: #ffd257;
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

.panel:hover {
    background: #3a2c1f;
}

.panel.accepted {
    background: darkolivegreen;
}

.panel:hover .title {
    color: #fff0a8;
}

textfield:blank {
    color: #f4e9d8;
}

textfield:focus {
    border-color: #ffd257;
}

textfield:invalid {
    border-color: tomato;
    color: tomato;
}

checkbox:checked {
    color: lightgreen;
}

checkbox:hover {
    color: #fff0a8;
}

checkbox:checked:hover {
    color: #d0ffd0;
}

.board:has(.search:not(:blank)) .panel.accepted {
    opacity: 0.5;
}

.board :focus-visible {
    outline: 2px solid #f4e9d8;
    outline-offset: 2px;
}

.options:focus-within {
    border-radius: 8px;
    background: #2b2118;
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
        search.setPattern("[A-Za-z ]*");                            // only letters and spaces
        search.setPlaceholderShownUnfocused(true);
        search.setUpdateMode(TextField.UpdateMode.IMMEDIATE);      // filter as the player types
        search.attachListener(text -> showMatchingQuests());
        hide.attachListener(on -> showMatchingQuests());

        UIElement options = new UIElement();
        options.addClass("options");
        options.append(search, hide);

        UIElement quests = new UIElement();
        quests.setId("quests");
        quests.append(questPanel("Feed the wolves", "Bring 5 bones to the pack.", 10),
                questPanel("Find the lost wolf", "Follow its tracks into the forest.", 5));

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

- make any element react to the mouse, the keyboard, or what players type and tick
- use a state on one element to change the elements inside it
- fix a clash between two states, by changing their order or by combining them
- show players which element they're using with the keyboard

---

## Next

The checkbox's words now change colour when players point at it or tick it, but its square is still CrystalGUI's dark
grey. No rule you know can choose that square, because you didn't make it. The checkbox did. Next, [Lesson 7: Use ::part() to style the parts of an element, such as a slider's handle](07-style-element-parts-with-part.md) shows you how. Like every
core page, it starts fresh from the starter quest board.
