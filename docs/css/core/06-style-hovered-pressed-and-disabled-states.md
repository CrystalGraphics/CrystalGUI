---
title: Use states to style elements when they're hovered, pressed or disabled
description: Learn every state, then use them to make your quest board react to the mouse, the keyboard and what players type.
sidebar_position: 6
kind: lesson
---

# Use states to style elements when they're hovered, pressed or disabled

Point at one of your **Accept** buttons, and it turns a lighter gold. Move the mouse away, and it changes back. The
rule that does it only works while the mouse is over the button. Having the mouse over it is one of the button's
**states**. **A state is a condition that can start and stop. You can write rules that only work while an element has
it.**

So far, only your buttons use states. Point anywhere else on the board, and nothing changes. In this lesson, the whole
board will react. Panels will light up when players point at them. There'll be a text box for naming a wolf, which turns
red if the name isn't allowed, and a checkbox that hides accepted quests. Players who use the keyboard will always be
able to see where they are.

**Get ready to:**

- light up a whole panel when players point anywhere on it
- show when a text box is empty, or has a name that isn't allowed
- combine states, and stop them from getting in each other's way
- show players which element they're using with the keyboard

---

## What a state is

This line in `QuestBoard.java` makes each **Accept** button:

```java
Button accept = new Button("Accept");
```

These two rules are already in your `quests.css`. Only their backgrounds are shown here:

```css
button {
    background: #d9a93f;
}

button:hover {
    background: #f0c865;
}
```

`button` chooses the button all the time. A colon comes before the name of a state, so `button:hover` only chooses the
button while it has the state `:hover`. An element has that state **while the mouse is over it**:

| Where the mouse is | Which rules choose the button | Its background |
|---|---|---|
| away from the button | `button` | gold |
| over the button | `button` and `button:hover`. The second one has more points, so it wins | lighter gold |

Remember the line about the porch light on the decorator's list?

> - While it's dark, switch on the porch light.

Nobody changes the list when it gets dark. The line is always there, but it only counts while it's dark. `button:hover`
works in the same way. It's always in your stylesheet, but it only counts while the mouse is over the button.

### What starts a state

Not every state is about the mouse. Different states can be started by a player, your Java or the element itself:

| What starts it | Some examples |
|---|---|
| a player | pointing at an element starts `:hover`, and pressing one starts `:active` |
| your Java | `accept.setEnabled(false)` starts the button's `:disabled` state |
| the element itself | a text box has `:blank` while it's empty, and a checkbox has `:checked` while it's ticked |

[Every state](#every-state) lists them all.

### States and classes

When a player accepts a quest, these two lines in `QuestBoard.java` tell CSS about it:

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

Some pseudo-classes choose an element by its order or by what's around it, such as `:first-child` and `:has()`. They
aren't states, so [the selectors lesson](02-choose-elements-with-selectors.md) teaches them. [States CrystalGUI doesn't
have](#states-crystalgui-doesnt-have) lists the few that don't exist here.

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

- **The finished quest board from [the last lesson](05-pass-styles-down-with-inheritance.md),** open in the game. If
  yours is different, copy [its finished files](05-pass-styles-down-with-inheritance.md#the-finished-files), then
  restart the game. If you've already accepted a quest, close the board's window and open it again to start over.
- **`src/main/resources/assets/mymod/ui/styles/quests.css`,** open in your editor. **Put each new rule at the end of the
  file**, unless a step gives you another place. When a step asks you to guess, wait until you've guessed before you
  save. Save all your other changes straight away.
- **`QuestBoard.java` and `QuestBoardApp.java`,** in `src/main/java/com/example/mymod/`. You'll only change them in step
  4.
- **A mouse and a keyboard,** to try every change.

---

## React to the mouse

Your buttons already react to the mouse. Now the panels will too. You'll also find out what happens when a state and a
class set the same property.

### 1. Light up a whole panel

A quest's panel looks the same wherever the mouse is. If it lights up, players can tell which quest they're
pointing at. Here's the rule for that:

```css
.panel:hover {
    background: #4a3827;
}
```

This says ***"Find every element with the class panel, but only while the mouse is over it, and make its background a
lighter brown."*** **It won't work properly with accepted quests yet**, so don't accept one until the next step, where
you'll fix it.

Point at an empty part of *Feed the wolves*. Then point at its title, its reward and its **Accept** button. **Will the
panel stay lighter the whole time?** Make your guess before you try it.

**You should see:** the panel is lighter brown **wherever you point on it**. When you move the mouse to the other panel,
that one lights up instead.

**If you don't:** check that there isn't a space in `.panel:hover`. With a space before the colon, the selector looks
for elements *inside* a panel that the mouse is over.

In `QuestBoard.java`, this line puts the title, the reward and the button inside the panel:

```java
panel.append(title, reward, accept);
```

**While the mouse is over an element, it's over every container around that element too.** So when you point at the
button, the button and its panel both have `:hover`. So do `#quests` and the whole board.

### 2. Fix a clash between a state and a class

Now you can see what's wrong. Press **Accept** on *Feed the wolves*, and keep the mouse over its panel. It should be
dark olive green, but it's still **lighter brown**. Move the mouse away, and it turns green. When you point at the panel
again, the green disappears, so it doesn't look accepted any more.

While you're pointing at that panel, both of these rules choose it, and they both set its background:

| Selector | How to count it | Points |
|---|---|---|
| `.panel.accepted` | 2 classes | 20 |
| `.panel:hover` | 1 class and 1 state | 20 |

**A state has as many points as a class**, so it's a tie. **Which rule is winning, and where should `.panel:hover` go
instead?** When you've decided, move the whole `.panel:hover` rule.

It has to go **above** the `.panel.accepted` rule. Put it directly above, like this:

```css
.panel:hover {
    background: #4a3827;
}

.panel.accepted {
    background: darkolivegreen;
    border-color: yellowgreen;
    font-style: italic;
    color: #d5e8b0;
}
```

When two rules have the same points, the lower one wins. At the end of the file, `.panel:hover` was lower, so its brown
won. Now `.panel.accepted` is lower, so its green wins.

**You should see:** *Feed the wolves* stays green, even while you point at it. *Find the lost wolf* hasn't been
accepted, so it still turns lighter brown.

**If you don't:** if *Feed the wolves* still turns brown, look for a second `.panel:hover` rule at the end of the file,
and delete it.

So which rule should go last? **Ask which one players need to see when both could be used.** Here, knowing that a quest
has been accepted matters more than knowing where the mouse is. It's the same for your buttons: `button:disabled` goes
below `button:hover`, so a disabled button never looks as if it can be pressed.

### 3. Choose which element has the state

When a panel lights up, its title could light up too. This time, the mouse is over one element, the panel, and a
**different** element changes. You've seen a selector like that in [Bring the quest panel to
life](../introduction/8-bring-the-quest-panel-to-life.md#5-point-at-one-element-change-another):

```css
.panel:hover .title {
    color: #fff0a8;
}
```

`:hover` is on `.panel`, and `.title` is the element that changes. So it says ***"While the mouse is over a panel, find
every title anywhere inside it, and make its text pale gold."*** The other rule for a title's colour is `.panel .title`,
with 20 points. **Will your new rule beat it?** Count the points, make your guess, then save. Point at the reward in
*Find the lost wolf*, not at its title.

**You should see:** *Find the lost wolf* turns pale gold, even though you're pointing at the reward. Its panel lights up
too. Point anywhere on *Feed the wolves*, and its title turns pale gold, but its panel stays green.

**If you don't:** check the spaces in `.panel:hover .title`. There has to be one before `.title`, but not before
`:hover`.

`.panel:hover .title` has two classes and a state, so it has 30 points, and wins.

**What if `:hover` were on `.title` instead?** Change the selector to `.panel .title:hover`, and save. Point at the
reward again, then at the title. Now the title only changes **when you point at the title itself**. You can put the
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

Players can accept quests, but they can't change anything else on the board. You'll add a text box and a checkbox for
them, then use states to show what they've typed and ticked.

### 4. Add a text box and a checkbox

**This step is setup, so it's mostly Java.** You need something to type in and tick before you can style its states.
Players will name their wolf in the text box. The checkbox will hide the quests they've accepted.

Make these four changes. First, in `QuestBoard.java`, add these two lines below the `import` for `Button`:

```java
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.TextField;
```

Second, find this line in the constructor:

```java
        append(heading, quests, bar, new UIText("Come back tomorrow."));
```

Replace it with these lines:

```java
        TextField name = new TextField();
        name.addClass("name");
        name.setPlaceholder("Name your wolf");
        name.setPlaceholderShownUnfocused(true);
        name.setPattern("[A-Za-z ]*");
        name.attachListener(wolf -> heading.setText(wolf.isEmpty() ? "Wolf quests" : wolf + "'s quests"));

        Checkbox hide = new Checkbox("Hide accepted quests");

        UIElement options = new UIElement();
        options.addClass("options");
        options.append(name, hide);

        append(heading, quests, bar, options, new UIText("Come back tomorrow."));
```

Here's what the new lines do. You'll use most of them in the next few steps:

- **`TextField`** is a text box. **`setPlaceholder(...)`** gives it a **hint**, which players see while it's empty.
  Normally, they only see the hint after they click the box. **`setPlaceholderShownUnfocused(true)`** shows it all the
  time.
- **`setPattern("[A-Za-z ]*")`** says which names are allowed. `A-Z` and `a-z` are the capital and lowercase letters.
  The space after them allows spaces, and `*` means players can type as many of these characters as they like, or none
  at all.
- **`attachListener(...)`** runs its code when the name changes. That's when a player presses **Enter** or clicks
  somewhere else, not after each letter. Its code puts the name in the heading. If there isn't a name, it puts *Wolf
  quests* back.
- **`new Checkbox("Hide accepted quests")`** makes a checkbox with those words beside it.
- **`options`** is a container for both of them. The last line puts it between the progress bar and *Come back
  tomorrow.*

Third, the board needs a taller window to fit the new row. In `QuestBoardApp.java`, find this line:

```java
            .window(w -> w.size(560, 340))
```

Change `340` to `400`:

```java
            .window(w -> w.size(560, 400))
```

Fourth, add two rules to `quests.css`. They put the text box and the checkbox in a row, and make the
text box fill the rest of the space:

```css
.options {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 6px;
}

.name {
    flex-grow: 1;
}
```

Save all three files, restart the game, and open **Quest board**. CrystalGUI remembers a window's size, so yours may
still be too short. If you can't see *Come back tomorrow.*, drag the bottom edge of the window down until you can. Then
click the text box, type `Luna` and press **Enter**.

**You should see:** a new row under the progress bar. It has a text box that says *Name your wolf*, with a checkbox and
*Hide accepted quests* on its right. When you press **Enter**, *Wolf quests* changes to *Luna's quests*. You can tick
the checkbox, but it doesn't hide any quests yet.

**If you don't:**

- **The heading doesn't change:** make sure you pressed **Enter**. If you did, check the line that starts with
  `name.attachListener`.
- **There's no new row:** check that the last `append(...)` in the constructor has `options` in it, then restart the
  game.

### 5. Show when the text box is empty

The text box doesn't match the board, because it still has the built-in colours. Let's make it dark, with gold text. Its
hint needs a colour too, so players can tell it apart from a name they've typed. A text box has the state `:blank`
**while it's empty**, so this takes two rules:

```css
textfield {
    border: 1px solid #5c4526;
    background: #1b140e;
    color: gold;
}

textfield:blank {
    color: #f4e9d8;
}
```

The type for `TextField` is `textfield`. The first rule styles it all the time. The second says ***"Find every text box,
but only while it's empty, and make its text cream."*** An empty text box shows its hint, so this is the hint's colour.

The built-in styles have a `textfield:blank` rule too, with a colour for the hint. **So why did you need your own?**
Think about what happened to the built-in `button:hover` when you made your buttons gold. Make your guess, then save.
Delete the name in the text box, then type `Luna` again.

**You should see:** a dark text box with a thin brown border. While it's empty, the hint is a greyish cream. As soon as
you type a letter, the hint disappears, and what you type is gold. When you delete every letter, the hint comes back.
While you're using the text box, it also has the built-in outline inside its edges. You'll change that in step 10.

**If you don't:** if the hint is dark gold, check the spelling of `:blank`, and make sure there's no space before it.

Your `textfield` rule also sets `color`. It's on your list, so it beats the built-in `textfield:blank`, even though that
one has more points. **You need your own rule for the state, as you did for your buttons.**

The hint is darker than `#f4e9d8`, because CrystalGUI makes a hint half as bright as the text box's `color`. Remember
that when you choose its colour.

### 6. Show when a name isn't allowed

Players can only use letters and spaces in the name. But if they type `Luna 7`, the text box looks the same, so they
can't tell what's wrong. The state `:invalid` means that **what's in the element isn't allowed**. Let's use it to turn
the text box's border and text red:

```css
textfield:invalid {
    border-color: tomato;
    color: tomato;
}
```

`tomato` is a bright red. Can you read this rule as a sentence? It says ***"Find every text box, but only while its text
isn't allowed. Make its border and its text bright red."***

CSS doesn't know which names are allowed, but Java does. **`setPattern(...)` decides when the state starts, and CSS
decides how it looks.** Save the file, click the text box, and type `Luna 7` slowly. **When will it turn red: at the 7,
or when you press Enter?** Make your guess before you type the 7. Don't press **Enter** yet.

**You should see:** the text and its border turn red **as soon as you type the 7**. Delete the 7, and the text turns
gold and the border turns brown again.

**If you don't:** if nothing turns red, check the line with `setPattern` in `QuestBoard.java`, then restart the game.

A text box checks its text after every character. Now type the 7 again, and press **Enter**. The text box goes back to
the last name that was allowed, and the heading doesn't change. The same happens if you click somewhere else.

**So a name that isn't allowed never gets into the heading.** Your red text warns players before they press **Enter**.
[Text that isn't allowed](#text-that-isnt-allowed) shows other ways to choose what players can type, such as
only numbers.

### 7. Show when the checkbox is ticked

The checkbox shows a tick, but its words don't change. A checkbox has the state `:checked` **while it's ticked**. Let's
turn the words green while it does:

```css
checkbox:checked {
    color: lightgreen;
}
```

This rule sets the colour on the checkbox itself, but the words are one of its parts. **So why will the words turn
green?** The last lesson has the answer. Make your guess, then save. Tick the checkbox, and move
the mouse away from it.

**You should see:** *Hide accepted quests* is gold while the checkbox isn't ticked, and light green while it is.

**If you don't:** check the spelling of `:checked`. If it's wrong, the game's log has a message with
`Dropping the rule for` in it.

The words don't have a colour of their own, so **they inherit the checkbox's**. Before you tick it, the checkbox
doesn't have its own colour either. It inherits gold from `options`, which inherits it from the board.

### 8. Combine two states

Your buttons and panels change when players point at them, so the checkbox should too. It's gold when it isn't ticked,
so let's make it paler gold while players point at it:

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
you click. When you move the mouse away, they're gold or light green.

**If you don't:** if the words turn pale gold while the checkbox is ticked, check that there's no space in
`checkbox:checked:hover`.

`checkbox:checked:hover` has a type and two states, so it has 21 points. It beats both of the other rules, so **their
order doesn't matter any more**. The order of the states doesn't matter either: `checkbox:hover:checked` means exactly
the same.

### 9. Hide the accepted quests

The checkbox reacts when players tick it, but it still doesn't hide any quests. Accepted panels already have the class
`accepted`, and the checkbox already has `:checked`. Could one selector use them both?

```css
/* Wrong: the panels aren't inside the checkbox. */
checkbox:checked .panel.accepted {
    display: none;
}
```

This looks for panels **inside** the checkbox, and there aren't any. The checkbox is inside `options`, but the panels
are inside `#quests`:

```text
element .board
├─ text #heading
├─ element #quests
│  ├─ element .panel             the panels are inside #quests
│  └─ element .panel .new
├─ element .bar
│  └─ element .progress
├─ element .options
│  ├─ textfield .name
│  └─ checkbox                   the checkbox is inside options
└─ text
```

**A selector can't go from the checkbox to the panels, but it can start from a container around both of them.** The
board is one. [`:has()`](02-choose-elements-with-selectors.md#15-choose-an-element-by-whats-inside-it-with-has)
chooses an element by what's inside it, so it can choose the board while it holds a ticked checkbox:

```css
.board:has(checkbox:checked) .panel.accepted {
    display: none;
}
```

This says ***"Find every accepted panel anywhere inside a board that has a ticked checkbox anywhere inside it, and hide
it."*** Read it in two halves. `.board:has(checkbox:checked)` chooses the board, but only while its checkbox is ticked.
The space and `.panel.accepted` then find the accepted panels inside that board.

`display: none` hides an element as if it weren't there at all. It doesn't take up any space, and players can't click
it. The [`display` entry](../reference/position-and-stacking.md#display) explains its other values.

Accept *Feed the wolves* if you haven't yet. Tick the checkbox, then untick it.

**You should see:** when you tick the checkbox, *Feed the wolves* disappears. Everything below it moves up. When you
untick the checkbox, the panel comes back, and it's still green. *Find the lost wolf* stays until you accept it. The
progress bar always stays the same.

**If you don't:** check the spaces. There's only one, before `.panel`, and none inside `.board:has(checkbox:checked)`.

Players can now name their wolf, see straight away if the name isn't allowed, and hide the quests they've accepted!

---

## Show what the keyboard is using

Some players use the keyboard instead of the mouse. They press **Tab** to move between buttons, the text box and the
checkbox, so they need to see which one they've reached.

### 10. Give every element the same outline

The element that gets a player's key presses has **focus**. When players reach it with **Tab**, the built-in styles draw
a line inside its edges, but that line doesn't match your board. In the built-in styles lesson, you may have made a
cream outline for your buttons. Now there's a text box and a checkbox too. You could write three rules, but **a state
doesn't need a type, class or id in front of it**. So you only need one:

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

**You should see:** the cream outline moves between the **Accept** buttons, the text box and the checkbox. **Tab** skips
the button of any quest you've accepted, because players can't move focus to a disabled element.

**If you don't:** if the line is inside the button's edges, check for the space after `.board`. Without it, the rule
looks for a board that has focus, not for an element inside it.

If you add another button or text box to the board later, it'll have the same outline without another rule.

### 11. Show where players are typing

When players click the text box, they need to see that they can start typing. They get your outline, but let's make the
border gold too. The state `:focus` means that **an element has focus**. Here's the new rule, but **don't add it yet:**

```css
textfield:focus {
    border-color: gold;
}
```

A player who types `Luna 7` is still typing, so their text box has **both** `:focus` and `:invalid`. This rule makes its
border gold, and `textfield:invalid` makes it red. Both have 11 points. **Players need to see the red, so should the new
rule go above `textfield:invalid`, or below it?** Decide, then add it directly above or below that rule, and save.

**It goes above.** Then `textfield:invalid` is lower, so its red wins. Click the text box, type `Luna 7`, then delete
the 7.

**You should see:** the text box gets a gold border and your cream outline when you click it. At the 7, the border turns
red. When you delete the 7, it turns gold again. When you click an empty part of the board, the border turns brown, and
the outline disappears.

**If you don't:** if the border stays gold when you type the 7, check that `textfield:focus` is above
`textfield:invalid`.

You now have a rule for `:focus` and another for `:focus-visible`. **How are they different?** Click the checkbox. It
has focus now, but it doesn't have an outline. To see that it has focus, go to the rule from step 10. Change its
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

### 12. Light up the whole row

The text box and the checkbox are both options for the board. Let's light up their whole row while players use either of
them. `options` can't have focus itself, so `.options:focus` would never work. But an element has `:focus-within`
**while it, or any element inside it, has focus**:

```css
.options:focus-within {
    background: #3d2e20;
}
```

This line in `QuestBoard.java` put the text box and the checkbox inside `options`:

```java
options.append(name, hide);
```

**Which of these will light up the row: clicking the text box, clicking the checkbox, or clicking Accept on *Find the
lost wolf*?** Make your guess, then save and try all three. If you've already accepted that quest, close the board's
window and open it again first.

**You should see:** the row's background turns lighter brown when you click the text box or the checkbox. The
lighter brown disappears when you click **Accept**.

**If you don't:** check the hyphen in `:focus-within`, and make sure there's a dot in front of `options`.

The text box and the checkbox are inside `options`, but the button isn't. `:focus-within` works like `:hover` on your
panels: **every container around the focused element has it too**.

Your whole board now reacts, whether players use a mouse or a keyboard!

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
rule for `:root`, every element in your app can use it, because they're all inside the root element. [Use CSS variables
to reuse colours and sizes](09-reuse-colours-and-sizes-with-variables.md) shows how.

### Where the names come from

Those are all 20 names you can use, as well as `:state()`. They come from the Java enum `PseudoClasses`. To get the name
for CSS, make the Java name lowercase, change each `_` to `-`, and put a colon in front. So `FOCUS_VISIBLE` is
`:focus-visible`.

### States CrystalGUI doesn't have

**Some of CSS's pseudo-classes aren't states.** `:first-child`, `:not()`, `:has()` and the others that choose an
element by its order or by what's around it are in [Choose elements by their order and by what's around
them](02-choose-elements-with-selectors.md#choose-elements-by-their-order-and-by-whats-around-them).

**A few states from web browsers don't exist here,** because CrystalGUI's elements have nothing that would start them.
If you use one, CrystalGUI skips that selector. The game's log has a message with `Dropping the rule for` in it,
followed by the selector and this reason:

| State | Why CrystalGUI doesn't have it | What the log says |
|---|---|---|
| `:required` and `:optional` | no element can be marked as required | `':required' isn't supported: no element can be marked as required` |
| `:default` | no element is a default button or option | `':default' isn't supported: no element is a default button or option` |
| `:user-valid` and `:user-invalid` | nothing records whether the player has changed a value. Use `:valid` or `:invalid` instead | `':user-valid' isn't supported: nothing records whether the player has changed a value. Use ':valid'` |
| `:in-range` and `:out-of-range` | a number control limits its value before it's set, so it's never out of range | `':in-range' isn't supported: a number control limits its value before it's set, so it's never out of range` |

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
panel.append(title, reward, accept);                                          // each quest's panel
quests.append(feedPanel, findPanel);                                          // both panels
append(heading, quests, bar, options, new UIText("Come back tomorrow."));     // the whole board
```

| Where the state goes | Example | What it chooses | Points |
|---|---|---|---|
| after a type | `button:hover` | a button, while the mouse is over it | 11 |
| after a class | `.title:hover` | a title, while the mouse is over it | 20 |
| after an id | `#heading:hover` | *Wolf quests*, while the mouse is over it | 110 |
| on its own, or after `*` | `:hover` or `*:hover` | every element the mouse is over, including every container around it | 10 |
| after several names | `.panel.new:hover` | a new quest's panel, while the mouse is over it | 30 |
| after another state | `checkbox:checked:hover` | a checkbox, while it's ticked **and** the mouse is over it | 21 |
| on a container, before a space | `.panel:hover text` | all the text anywhere inside a panel, while the mouse is over that panel: its title and its reward's text | 21 |
| on a container, before `>` | `.panel:hover > text` | only the text directly inside a panel, while the mouse is over that panel: its title | 21 |
| on an element inside a container | `.panel text:hover` | text anywhere inside a panel, while the mouse is over **that text** | 21 |
| on both | `.panel:hover button:enabled` | a panel's **Accept** button, while the mouse is anywhere over that panel, and the button isn't disabled | 31 |
| on its own, after a space | `.board :focus-visible` | any element anywhere inside the board, while it has `:focus-visible` | 20 |
| in a comma list | `button:hover, button:focus-visible` | a button, while it has **either** state, or both. Count each selector separately | 11 each |
| before a part | `button:hover::part(label)` | the word on a button, while the mouse is over the button | 12 |
| after a part | `dropdown::part(menu):open` | the list that a dropdown opens, while it's open | 12 |
| inside `:has()` | `.board:has(checkbox:checked)` | the board, while a checkbox anywhere inside it is ticked | 21 |
| inside `:not()` | `button:not(:hover)` | every button that the mouse **isn't** over | 11 |

[Use ::part() to style the parts of an element, such as a slider's handle](07-style-element-parts-with-part.md) explains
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

If neither order works, write another rule with both states, as you did in step 8. It has more points, so it wins from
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
or **one of CrystalGUI's**. **You don't need to change your board**, because the class `accepted` works well. Use a
state when the condition belongs to the element itself, and only its own Java should start and stop it.

### A state of its own, with `:state()`

Inside your own class, `setState(name, on)` turns a state on or off. CSS chooses it with `:state(name)`. Here's a
`QuestPanel` with a state called `accepted`:

```java
package com.example.mymod;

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
package com.example.mymod;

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
| **A state on one element should change another, but doesn't** | which element is inside which. The element that changes has to be inside the one with the state. If it isn't, start from a container around both of them with `:has()`, as in step 9 |
| **Your own element has the state, but keeps its old styles** | if you wrote your own `isChecked()` or similar, whether your Java runs `invalidateStyleMatch()` each time the answer changes. `setState(...)` does that for you |
| **A change is smooth when the state starts, but not when it stops** | which rule has the `transition`. Put it in the rule without the state, as in [Make the change smooth](../introduction/8-bring-the-quest-panel-to-life.md#2-make-the-change-smooth) |

---

## Try it yourself

1. While players point at an **accepted** quest, give its panel a pale green border, `#d9f59a`. The other panels'
   borders shouldn't change. **Write one new rule, and work out its points first.**
2. Your buttons turn a lighter gold when players point at them. Make them do the same when players reach them with
   **Tab**. Their colours for being pressed and being disabled still have to work. **You don't need a new rule.**
3. Suppose you add this rule at the end of `quests.css`. **What colour will the *Find the lost wolf* title be while you
   point at its reward? And while you point at the title itself?** Count the points and make your guesses, then add the
   rule and see if you're right:

```css
.panel .title:hover {
    color: tomato;
}
```

<details>
<summary>Answer</summary>

**1.** Put this rule anywhere in `quests.css`:

```css
.panel.accepted:hover {
    border-color: #d9f59a;
}
```

It has two classes and a state, so it has 30 points. That beats the 20 points in `.panel.accepted` and `.panel.new`, so
the order doesn't matter.

**2.** Change the selector in your `button:hover` rule to a list, and **leave the rule where it is**:

```css
button:hover,
button:focus-visible {
    background: #f0c865;
}
```

Each selector in the list has 11 points, the same as `button:active` and `button:disabled`. Those two are lower in the
file, so their colours still win. If you put the new list at the end of `quests.css` instead, it would beat them both.

**3.** While you point at the reward, the title is **pale gold**. Only `.panel:hover .title` and `.panel .title` choose
it, and `.panel:hover .title` has more points. While you point at the title, it's **bright red**. The title and its
panel both have `:hover` now, so `.panel .title:hover` chooses the title too. It has 30 points, the same as
`.panel:hover .title`, and it's lower in the file.

**You should see:** for part 1, an accepted panel's border turns pale green while you point anywhere on the panel. For
part 2, a button turns a lighter gold when you reach it with **Tab**. It still turns darker while you hold **Space**,
and dark brown after its quest is accepted. For part 3, the title is the colours described above.

**If you don't:** for part 1, check that there are no spaces in `.panel.accepted:hover`. For part 2, check for the comma
after `button:hover`, and make sure the rule is still above `button:active`. For part 3, check that the new rule is at
the end of the file.

Before you start the next lesson, delete the rules from parts 1 and 3, and change the selector from part 2 back to
`button:hover`. Then your board will match the finished files below.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. This lesson changed `quests.css`,
`QuestBoard.java` and `QuestBoardApp.java`. The other files are the same as in the last lesson.

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/quests.css</code></summary>

```css
.board {
    padding: 24px;
    gap: 12px;
    background: #2b2118;
    color: gold;
    text-shadow: 1px 1px 0px black;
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
    color: #f4e9d8;
}

.title {
    flex-grow: 1;
}

.reward {
    flex-direction: row;
    align-items: center;
    gap: 6px;
}

.title {
    font-weight: bold;
}

#heading {
    font-size: 32px;
}

.panel.new {
    border: 2px solid gold;
    border-left-width: 8px;
}

text.new {
    background: darkgreen;
}

.panel > text {
    text-decoration-line: underline;
}

.reward * {
    font-size: 16px;
}

.panel.new > .reward {
    color: gold;
}

#heading,
.title {
    text-shadow: 2px 2px 0px black;
}

.panel:hover {
    background: #4a3827;
}

.panel.accepted {
    background: darkolivegreen;
    border-color: yellowgreen;
    font-style: italic;
    color: #d5e8b0;
}

button {
    padding-left: 16px;
    padding-right: 16px;
    background: #d9a93f;
    color: #2b1d0c;
    font-style: normal;
}

button:hover {
    background: #f0c865;
}

button:active {
    background: #b8862b;
}

button:disabled {
    background: #4a3d2a;
    color: #b8a88f;
}

.panel .title {
    color: gold;
}

.panel {
    border: 2px solid #5c4526;
}

.bar {
    height: 10px;
    border: 1px solid currentcolor;
    background: #1b140e;
}

.progress {
    width: 0%;
    height: 100%;
    background: gold;
    transition: width 0.5s ease-out;
}

.panel:hover .title {
    color: #fff0a8;
}

.options {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 6px;
}

.name {
    flex-grow: 1;
}

textfield {
    border: 1px solid #5c4526;
    background: #1b140e;
    color: gold;
}

textfield:blank {
    color: #f4e9d8;
}

textfield:focus {
    border-color: gold;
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

.board:has(checkbox:checked) .panel.accepted {
    display: none;
}

.board :focus-visible {
    outline: 2px solid #f4e9d8;
    outline-offset: 2px;
}

.options:focus-within {
    background: #3d2e20;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/QuestBoard.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;

public final class QuestBoard extends UIElement {

    private final UIElement progress = new UIElement();
    private int accepted = 0;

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

        progress.addClass("progress");

        UIElement bar = new UIElement();
        bar.addClass("bar");
        bar.append(progress);

        TextField name = new TextField();
        name.addClass("name");
        name.setPlaceholder("Name your wolf");
        name.setPlaceholderShownUnfocused(true);
        name.setPattern("[A-Za-z ]*");
        name.attachListener(wolf -> heading.setText(wolf.isEmpty() ? "Wolf quests" : wolf + "'s quests"));

        Checkbox hide = new Checkbox("Hide accepted quests");

        UIElement options = new UIElement();
        options.addClass("options");
        options.append(name, hide);

        append(heading, quests, bar, options, new UIText("Come back tomorrow."));
    }

    // The number of emeralds in a quest's reward
    private static UIText amount(String emeralds) {
        UIText amount = new UIText(emeralds);
        amount.addClass("amount");
        return amount;
    }

    // One quest's panel: its title, its reward and an Accept button
    private UIElement questPanel(String quest, UIText amount) {
        UIText title = new UIText(quest);
        title.addClass("title");

        UIElement reward = new UIElement();
        reward.addClass("reward");
        reward.append(amount, new UIText("emeralds"));

        UIElement panel = new QuestPanel();
        Button accept = new Button("Accept");
        accept.onPressed.connect(() -> {
            panel.addClass("accepted");
            accept.setEnabled(false);
            accepted++;
            progress.layout(l -> l.widthPercent(accepted * 50));
        });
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
            .window(w -> w.size(560, 400))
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

## You can now

- make any element react to the mouse, the keyboard, or what players type and tick
- use a state on one element to change the elements inside it
- fix a clash between two states, by changing their order or by combining them
- show players which element they're using with the keyboard

---

## Next

Your checkbox's words now change colour when players point at it or tick it, but its square is still CrystalGUI's dark
grey. No rule you know can choose that square, because you didn't make it. The checkbox did. Next, [Use ::part() to
style the parts of an element, such as a slider's handle](07-style-element-parts-with-part.md) shows you how.
