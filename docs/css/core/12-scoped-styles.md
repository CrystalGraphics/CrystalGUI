---
title: "Scoped styles: change only one part of your app"
description: Use @scope, or a stylesheet scoped in Java, so rules only change one element and its contents.
sidebar_position: 13
kind: lesson
---

# Scoped styles: change only one part of your app

<!-- remake: python tools/studio/studio.py take css/core/12-scoped-styles -->

At the bottom of the [starter quest board](00-starter-quest-board.md), the note *New quests arrive every
morning.* looks like any other text. Suppose you turn it into a tip, with a title of its own. In Java, the tip is a container with two pieces of text inside it:

```java
UIText tipTitle = new UIText("Tip");
tipTitle.addClass("title");                                    // the tip's title

UIElement tip = new UIElement();                               // an empty container
tip.addClass("tip");
tip.append(tipTitle, new UIText("New quests arrive every morning."));   // put both pieces of text inside it
```

You want the tip's title to be smaller than the rest of the text, so you write this rule:

```css
.title {
    font-size: 16px;
}
```

It says ***"Find every element with the class title, and make its text 16 pixels."*** The tip's title gets smaller. But
so do *Feed the wolves* and *Find the lost wolf*, because they have the class `title` too. **So how can you change only
the tip's title?**

Here's the board with that rule. The tip's title and both quests' titles are all `16px`:

<img src="../../../images/css/core/12-scoped-styles/no-scope.webp" alt="The board with .title set to 16px and no scope. The tip's title and both quests' titles are all small" width="636">

You could write `.tip .title`. But the tip needs other rules too, and they'd all need `.tip` in front. If you forgot it
in one of them, that rule could change the whole board.

Instead, you can tell CrystalGUI that some rules are **only for the tip**. Then `.title` in those rules only finds
titles inside the tip. The tip is their **scope**: the element they can change, along with everything inside it.

**In this lesson, you'll give the tip rules of its own, and keep them away from the rest of the board.** The tip will
be blue, and the rest of the board will stay the same.

Here's the board at the end of this lesson, with the tip at the bottom:

<img src="../../../images/css/core/12-scoped-styles/finished.webp" alt="The board at the end of the lesson, with a blue tip with a bright left edge at the bottom: a small light blue Tip, then New quests arrive every morning in white" width="636">

**Get ready to:**

- write rules that only change the tip and everything inside it, with `@scope`
- work out which rule wins when a scoped rule disagrees with another one
- let the tip bring its own stylesheet wherever it goes
- keep your other rules out of the tip

First, you'll see how a scope works. You don't need to copy any code until step 1.

---

## Where you'd use it

As soon as two parts of your app use the same class names. Every one of these has a `.title` and two `.row`s, and each has its
own rules for them. All four could be on the screen at once, and none of their rules would reach the others:

<p><img src="../../../images/css/core/12-scoped-styles/make.webp" alt="Four small panels that all have a title and two rows, in four different looks: a green shop, a blue party list, a parchment wanted notice and a black and yellow debug panel" width="880"></p>

<details>
<summary>The CSS for these</summary>

**`@scope (.shop)`**

```css
.box {
    width: 210px;
    gap: 8px;
    padding: 14px;
    border-radius: 16px; background: #1d3a2d;
}
@scope (.shop) {
.title {
    color: #7be08a;
    font-size: 26px; font-weight: bold;
}
.row {
    flex-direction: row; justify-content: space-between;
    padding: 6px 10px;
    border-radius: 10px; background: #14291f;
}
}
```

**`@scope (.party)`**

```css
.box {
    width: 210px;
    gap: 10px;
    padding: 14px;
    border-radius: 16px; background: #22406b;
}
@scope (.party) {
.title {
    color: white;
    font-size: 18px; text-align: center;
}
.row {
    flex-direction: row; justify-content: space-between;
    padding-bottom: 6px;
    border-bottom: 2px solid #4f7fc0;
}
}
```

**`@scope (.notice)`**

```css
.box {
    width: 200px;
    gap: 8px;
    padding: 16px;
    border-radius: 4px; background: #e8d5a8;
}
@scope (.notice) {
text { color: #4a2f16; }
.title {
    font-size: 30px; font-weight: bold; text-align: center;
}
.row { flex-direction: row; justify-content: space-between; }
}
```

**`@scope (.debug)`**

```css
.box {
    width: 200px;
    gap: 4px;
    padding: 12px;
    border: 2px solid #ffd257; background: black;
}
@scope (.debug) {
text { color: #ffd257; font-family: "JetBrains Mono"; }
.title { font-size: 14px; }
.row { flex-direction: row; justify-content: space-between; }
}
```

</details>

---

## How a scope works

So far, the decorator has followed your list in the whole house. Now suppose you pin a **second list to the bedroom
door**, and tell them to use it only in that room:

> - Paint **every chair** blue.

The decorator paints the bedroom's chairs blue. They leave the kitchen's chairs alone, even though the list says *every
chair*, because **that list is only for the bedroom**. You don't have to write *in the bedroom* on every line.

Rules with a scope are like the list on the bedroom door, and their scope is like the bedroom:

| On the decorator's lists | In CSS | What it can change |
|---|---|---|
| your main list | rules with no scope | the whole house, or your whole app |
| the list on the bedroom door | rules with a scope | only the bedroom, or only the scope |

### Write the scope with `@scope`

In CSS, you write the scope with **`@scope`**, then put the rules inside it:

```css
@scope (.tip) {
    .title {
        font-size: 16px;
    }
}
```

Read it as ***"Use these rules only inside each element with the class tip. Find every element with the class title in
there, and make its text 16 pixels."***

- **`@scope (.tip)`** chooses the scope. The selector in the brackets works as it does anywhere else, so here it
  chooses the element that `tip.addClass("tip")` gave the class `tip`.
- **The rules between its `{` and `}` are ordinary rules.** The only difference is that they can't change anything
  outside the scope.

Here's what the rule for `.title` does, with and without the scope:

| Where the rule is | The tip's title | The quests' titles |
|---|---|---|
| on its own, with no scope | gets smaller | get smaller |
| inside `@scope (.tip)` | **gets smaller** | **stay the same** |

Here's the board with the same rule inside `@scope (.tip)`. Only the tip's title is `16px`, and the quests' titles are
their usual size:

<img src="../../../images/css/core/12-scoped-styles/with-scope.webp" alt="The board with the same rule inside @scope (.tip). Only the tip's title is small, and the quests' titles are their usual size" width="636">

The rule is exactly the same both times. **Only the scope is different.**

### What's in the scope

The scope is the tip and everything anywhere inside it. The Java decides what that includes. Suppose the board's last
line puts the tip directly inside the board:

```java
append(heading, options, quests, status, tip);
```

`tip.append(tipTitle, ...)` put the tip's title and its message inside the tip, so they're in the scope. The other
elements aren't:

```text
board                  not in the scope
├─ heading             not in the scope
├─ options             not in the scope, and neither are the search box and the checkbox
├─ quests              not in the scope, and neither are its panels
├─ status              not in the scope
└─ tip                 the element that starts the scope
   ├─ title            in the scope
   └─ message          in the scope
```

Here's the same thing on the board. The tip and its two pieces of text are outlined. Everything else is outside the
scope:

<img src="../../../images/css/core/12-scoped-styles/scope-map.webp" alt="The board with the tip and its two pieces of text outlined and numbered: the tip, its title and its message" width="880">

**A rule inside `@scope` is read from the tip, and looks inside it.** Here's what some rules would change inside
`@scope (.tip)`:

| Selector | What the rule changes |
|---|---|
| `text` | both pieces of text in the tip, but no other text |
| `.title` | the tip's title, but not the quests' titles |
| `> .title` | the tip's title. A rule in `@scope` can start with `>`, for what's directly inside the tip |
| `.tip` | nothing. It looks for another element with the class `tip` **inside** the tip, and there isn't one |
| `.board .title` | nothing. It looks for a board inside the tip, then a title inside that board |
| `:scope` | the tip itself |

The last three might surprise you. **An ordinary rule inside `@scope` can never change the element that starts the
scope**, only what's inside it. To change the tip itself, use **`:scope`**, which always chooses the element that starts
the scope. Step 2 uses it.

- **If your Java adds another element to the tip later, that element is in the scope too.** If it moves an element out
  of the tip, that element isn't in the scope any more.
- **Ordinary rules still can't look inside a shadow tree.** To change a part of an element in the scope, such as the
  word on a button, use `::part()` as usual.

---

## What you'll do

The steps are in four sections. Each section ends with something that works, so you can stop there and come back later:

1. [Give the tip its own rules](#give-the-tip-its-own-rules)
2. [Work out which rule wins](#work-out-which-rule-wins)
3. [Let the tip bring its own stylesheet](#let-the-tip-bring-its-own-stylesheet)
4. [Keep other rules out](#keep-other-rules-out)

After the steps, you can look up [every kind of scope](#every-kind-of-scope). You'll also find out how to style [only
one dropdown or scrollbar](#style-only-one-dropdown-or-scrollbar), and how to [share a scoped
stylesheet](#share-a-scoped-stylesheet).

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **A fresh copy of [the starter quest board](00-starter-quest-board.md),** open in the game.
- **Your mod open in your editor.** You'll change `QuestPage.java` and `WolfQuest.java` in
  `src/main/java/com/example/wolfquest/`, and
  `quest.css` in `src/main/resources/assets/wolfquest/ui/styles/`. You'll also make a new stylesheet and a new Java
  class. When a step asks you to guess, wait until you've guessed before you save the file. Save all your other changes
  straight away.
- **Step 7 uses light trees and shadow trees.** [Lesson 11, Parts: style the pieces inside an element](11-parts.md#the-light-tree-and-the-shadow-tree) explains them.

---

## Give the tip its own rules

First, the tip's rules will change the whole board. Then you'll give them a scope, so they only change the tip.

### 1. Make the tip

**This step is mostly setup.** The tip needs to be on the board before it can have a look of its own. In
`QuestPage.java`, find the lines that make the note and put everything on the board:

```java
        UIText note = new UIText("New quests arrive every morning.");
        note.addClass("note");

        append(heading, options, quests, status, note);
```

Replace them with these lines, which make the tip from the start of this lesson and put it at the bottom of the board,
where the note was:

```java
        UIText tipTitle = new UIText("Tip");
        tipTitle.addClass("title");

        UIElement tip = new UIElement();
        tip.addClass("tip");
        tip.append(tipTitle, new UIText("New quests arrive every morning."));

        append(heading, options, quests, status, tip);
```

The starter's `.note` rule doesn't choose anything now, so you can leave it in `quest.css`.

The tip will be a little taller than the note was, so the board needs a taller window. In `WolfQuest.java`, find this
line:

```java
            .window(w -> w.size(800, 480))
```

Change `480` to `500`:

```java
            .window(w -> w.size(800, 500))
```

Now give it some CSS. **These rules don't have a scope yet, so they'll change the rest of your board too.** You'll fix
that in the next step. Add them at the end of `quest.css`:

```css
.tip {
    flex-direction: row;
    align-items: center;
    gap: 8px;
    padding: 6px 12px;
    border-left: 5px solid skyblue;
    border-radius: 8px;
    background: linear-gradient(to right, #2c4fa3, #16204a);
}

.title {
    color: skyblue;
    font-size: 16px;
}

text {
    color: white;
}
```

The first rule puts the tip's contents in a row, on a blue background with a bright edge down its left side. The other
two choose the colours of its text, and make its title smaller.

**Before you restart the game, look at the last two rules. Which elements on the board will each one choose?** Make
your guesses, then restart the game and open **Wolf quest**. If you can't see the bottom of the tip, drag the bottom edge
of the window down until you can. CrystalGUI has remembered its old size.

**You should see:** a blue tip with a bright left edge at the bottom of the board. It has a small light blue *Tip* on the
left, and *New quests arrive every morning.* in white beside it. The rest of the board has changed too. Both quests' titles are smaller and light
blue, and their details have turned white. The next step fixes that:

<img src="../../../images/css/core/12-scoped-styles/step-1.webp" alt="The board after step 1. The tip is blue with a bright left edge, and the quests' titles are small and light blue, with white details" width="636">

**If you don't:** if there's no blue tip, check that the last `append(...)` in the constructor has `tip` in it, and that
`tip.addClass("tip")` is there. Then restart the game, because live reload doesn't work for Java.

`.title` chose the quests' titles too. The starter's `.title` rule has the same points, and your new one comes later, so
yours wins. `text` chose all the text your Java made. Most of it has a rule with a class or an id, which beats `text`,
so it keeps its colour. The details don't, so they're white now.

### 2. Give the rules a scope with `@scope`

These three rules are only for the tip, so the tip should be their scope. In `quest.css`, put them inside
`@scope (.tip)`, and change the first rule's selector from `.tip` to `:scope`:

```css
@scope (.tip) {
    :scope {
        flex-direction: row;
        align-items: center;
        gap: 8px;
        padding: 6px 12px;
        border-left: 5px solid skyblue;
        border-radius: 8px;
        background: linear-gradient(to right, #2c4fa3, #16204a);
    }

    .title {
        color: skyblue;
        font-size: 16px;
    }

    text {
        color: white;
    }
}
```

Each rule is the same as before. Only the first one's selector has changed, because inside `@scope (.tip)`, `.tip`
would look for another tip inside the tip. `:scope` chooses the tip itself.

**Will the tip still look the same? And what about the rest of the board?** Make your guesses, then save the file.

**You should see:** the tip looks the same as before, because all three rules still change it. Everything else is back
to normal. The quests' titles are gold and the size they were before, and the details are cream again:

<img src="../../../images/css/core/12-scoped-styles/step-2.webp" alt="The board after step 2. The quests look as they usually do, and the tip is still blue" width="636">

**If you don't:**

- **The tip has lost its blue background:** check that the first rule says `:scope`, with a colon.
- **The rest of the board hasn't changed back:** check that all three rules are between the `{` after `@scope (.tip)`
  and its `}`. If they are, look in the game's log for `Dropping the '@scope' around`. It means CrystalGUI couldn't read
  `(.tip)`, so it skipped every rule in the block.

You can now use short selectors such as `text` for the tip, without changing the rest of your board. That's your first
scope!

---

## Work out which rule wins

The tip's rules can't change the rest of the board now. But the other rules in `quest.css` still change your whole app,
**and that includes the tip**. So what happens when a rule in the scope disagrees with one outside it?

### 3. Let the closest scope win

Look at the tip again. *Tip* is bold. Nothing in `@scope (.tip)` makes it bold. It comes from the starter's rule for
the quests' titles, which is higher up in `quest.css`:

```css
.title {
    color: #ffd257;
    font-size: 22px;
    font-weight: bold;
}
```

It's there to make the quests' titles stand out. It chooses the tip's title too, because that has the class `title`.
Let's change that only for the tip. Add `font-weight: normal;` to the `.title` rule **inside `@scope (.tip)`**:

```css
    .title {
        color: skyblue;
        font-size: 16px;
        font-weight: normal;
    }
```

Now two rules for `.title` disagree about `font-weight`. One is in the scope, and one isn't. Both selectors have 10
points. **Which one wins?** Think about which list the decorator would use in the bedroom. Make your guess, then save
the file.

**You should see:** *Tip* isn't bold any more. The quests' titles are still bold. Here's the tip up close, first
before you add the line, then after:

<img src="../../../images/css/core/12-scoped-styles/step-3.webp" alt="The tip, enlarged, twice. Before the line, Tip is bold. With font-weight normal, it isn't" width="880">

**If you don't:** check that you added the line to the `.title` rule inside `@scope (.tip)`, not the one higher up.

When both lists say how to paint the same chair, the list on the bedroom door is **closer to it** than the list for the
whole house. So the decorator follows the bedroom list. CSS works in the same way: **if two rules have the same points,
the one with the closest scope wins.** The tip's title is inside the scope `.tip`, and the other rule has no scope, so
the rule in `@scope (.tip)` wins. That's also why *Tip* has been light blue and small since step 2, though the
starter's `.title` sets a colour and a size too.

You might remember that the last rule can also win. **CrystalGUI checks the scopes first**, so the order doesn't matter
here. The rule in `@scope (.tip)` would win even if it came first in the file.

### 4. See when points beat a scope

Does the closest scope always win? Let's test that. Add this rule to the end of `quest.css`, after the `@scope` block,
but don't save it yet:

```css
.board text {
    color: tomato;
}
```

It makes all the text anywhere inside the board bright red, unless another rule wins. In `@scope (.tip)`, your `text`
rule makes the tip's message white, and your `.title` rule makes its title light blue. Both of those rules have the
closest scope. **Count the points for all three selectors. What colour will the message and the title be?** Make your
guesses, then save the file.

**You should see:** both pieces of text in the tip turn bright red. So does every other piece of text on the board,
except *Wolf quests*:

<img src="../../../images/css/core/12-scoped-styles/step-4.webp" alt="The board after step 4. Every piece of text is bright red except Wolf quests, including both pieces of text in the tip" width="636">

**If you don't:** check that the new rule is outside `@scope (.tip)`, after its last `}`, and that there's a space
before `text`.

Here's how many points each selector has:

| Selector | Its points | Which text in the tip it chooses |
|---|---|---|
| `.board text` | **11** | the title and the message |
| `.title`, inside `@scope (.tip)` | 10 | the title |
| `text`, inside `@scope (.tip)` | 1 | the title and the message |

**The rule with the most points wins, even if another rule has a closer scope.** CrystalGUI only compares scopes when
the points are the same. `@scope (.tip)` itself adds no points. *Wolf quests* doesn't change, because `#heading` has 100
points.

The order hasn't changed since you learned about the cascade. **Points come first, then the closest scope, then the
order.** [The whole cascade](06-cascade.md#the-whole-cascade) has all the questions
CrystalGUI asks.

**Now delete the `.board text` rule, and save the file.** The board and its tip go back to their usual colours.

---

## Let the tip bring its own stylesheet

The tip's look is in `quest.css`. If you wanted the same tip in another app, you'd have to copy its rules into that
app's stylesheet too. Instead, the tip can be a Java class that **brings its own stylesheet** wherever it's used, with
the tip as that stylesheet's scope.

### 5. Make a `Tip` class with its own stylesheet

First, move the tip's rules into a stylesheet of their own. Make a new file,
`src/main/resources/assets/wolfquest/ui/styles/tip.css`:

```css
.tip {
    flex-direction: row;
    align-items: center;
    gap: 8px;
    padding: 6px 12px;
    border-left: 5px solid skyblue;
    border-radius: 8px;
    background: linear-gradient(to right, #2c4fa3, #16204a);
}

.title {
    color: skyblue;
    font-size: 16px;
    font-weight: normal;
}

text {
    color: white;
}
```

These are the rules from your `@scope` block, without `@scope` around them. The first rule says `.tip` again, instead
of `:scope`. You'll see why below. Now **delete the whole `@scope (.tip)` block from `quest.css`**.

Next, make a class for the tip. Put this in a new file, `src/main/java/com/example/wolfquest/Tip.java`:

```java
package com.example.wolfquest;

import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class Tip extends UIElement {

    public Tip(String message) {
        addClass("tip");

        UIText title = new UIText("Tip");
        title.addClass("title");

        append(title, new UIText(message));

        whileConnected(() -> {
            StyleSheet sheet = StyleSheetRegistry.of("wolfquest:tip");
            StyleEngine styles = document().styles();
            styles.addStylesheet(sheet, this);                       // when the tip is added to the app
            return () -> styles.removeStylesheet(sheet, this);       // when it's removed
        });
    }
}
```

- **`StyleSheetRegistry.of("wolfquest:tip")`** finds `tip.css`, in the same way that `.sheet("wolfquest:quest")` finds
  `quest.css`.
- **`document().styles()`** gives you the object that keeps all the app's stylesheets.
- **`addStylesheet(sheet, this)`** adds `tip.css` with a scope. Inside `Tip.java`, the tip is called **`this`**. **If
  there's a second value in the brackets, it's the scope**, so every rule in `tip.css` only changes the tip and
  everything inside it. Without `, this`, the stylesheet would change your whole app, as your rules did in step 1.
- **`whileConnected(...)`** runs its code when the tip is added to the app. When the tip is removed, it runs the code
  after `return`, which takes the stylesheet away again. **Both lines need the same scope.** Without one,
  `removeStylesheet(sheet)` removes that stylesheet from every scope that uses it. If you had two tips and removed one,
  the other one would lose its styles. [Add a stylesheet in Java](01-stylesheets.md#add-a-stylesheet-in-java) uses
  `whileConnected(...)` in the same way.

Finally, use the class. In `QuestPage.java`, delete the lines that made the tip in step 1, from `UIText tipTitle` to
`tip.append(...)`. Then change the last `append(...)` to this, with a `Tip` at the end:

```java
        append(heading, options, quests, status, new Tip("New quests arrive every morning."));
```

**Will the tip look any different?** Make your guess, then restart the game and open **Wolf quest**.

**You should see:** the tip looks exactly the same, and so does the rest of your board. That's right: the same rules
now come from `tip.css`, and they still only change the tip.

**If you don't:**

- **There's no blue tip:** look in the game's log for `StyleSheetRegistry: no stylesheet found for 'wolfquest:tip'`. If
  it's there, check the new file's folder and name, then restart the game. If it isn't, check that the last
  `append(...)` in `QuestPage.java` has `new Tip("New quests arrive every morning.")` in it.
- **The rest of the board has turned white:** check for `, this` in the line with `addStylesheet`.

**Why does `.tip` work here, when it didn't inside `@scope`?** A scope from Java includes its own element, so the rules
in `tip.css` can change the tip itself as well as what's inside it. Each way of giving rules a scope suits a different
job:

| | `@scope` in a stylesheet | a scope from Java |
|---|---|---|
| Where you write it | around some of the rules, in any stylesheet | in the Java that adds the stylesheet |
| What it's for | rules for one part of your app, in a stylesheet such as `quest.css` | a stylesheet that an element brings with it, such as `tip.css` |
| The element that starts the scope | only `:scope` can change it | ordinary rules can change it, such as `.tip` |
| What the rules can look at | only what's inside the scope, so `.board .title` chooses nothing | the whole app, as long as the element they change is in the scope, so `.board .title` chooses the tip's title |

The tip now brings its own look wherever you use it.

---

## Keep other rules out

A scope keeps the tip's rules **in**, but it doesn't keep your other rules **out**. That's how `.board text` turned the
tip red in step 4. You could give every rule in `tip.css` more points, but another rule could always have more. There
are two ways to stop other rules from reaching the tip.

### 6. Stop a scope at the tip with `to`

If you write the other rules yourself, you can give them a scope that **stops** at the tip. Add this at the end of
`quest.css`:

```css
@scope (.board) to (.tip) {
    :scope text {
        color: tomato;
    }
}
```

**`to` stops the scope at another element.** ***"Use these rules inside the board, but stop at any element with the
class tip, and leave out everything inside it. Find the text anywhere inside the board, and make it bright red."***

- **`to (.tip)`** chooses where the scope stops. The tip, and everything inside it, aren't in this scope.
- **`:scope text`** starts with `:scope`, so it means *text anywhere inside the board*. On its own, `.board text` would
  look for a board inside the board. `:scope` also makes this selector worth 11 points, as `.board text` was in step 4.

**Will the tip turn red this time?** Make your guess, then save the file.

**You should see:** every piece of text on the board turns bright red, except *Wolf quests*, **and the tip doesn't
change**. Its title is still light blue, and its message is still white:

<img src="../../../images/css/core/12-scoped-styles/step-6.webp" alt="The board after step 6. Every piece of text is bright red except Wolf quests and the tip, which keeps its colours" width="636">

**If you don't:** check for `to (.tip)` after `@scope (.board)`, with its own brackets. If nothing turns red, check
`:scope text`.

**`to` only helps with the rules you write this way.** A rule in another stylesheet, or one you forget to put in the
block, still reaches the tip. **Delete the whole `@scope (.board) to (.tip)` block before you go on.**

### 7. Protect the tip with a shadow tree

To keep **every** ordinary rule out, put the tip's contents in a shadow tree. Ordinary rules can't look inside one, as
[Lesson 11, Parts: style the pieces inside an element](11-parts.md#the-shadow-tree-what-an-element-is-made-from)
explains. `tip.css` still needs to reach them, so **its scope has to be in that shadow tree
too. We'll use the shadow root, the top of the tree.**

In `Tip.java`, add this line below the `import` for `StyleSheetRegistry`:

```java
import com.crystalgui.ui.dom.ShadowRoot;
```

Then replace the whole constructor with this one:

```java
    public Tip(String message) {
        UIText title = new UIText("Tip");
        title.addClass("title");

        UIElement panel = new UIElement();
        panel.addClass("tip");                              // the blue panel has this class now
        panel.append(title, new UIText(message));

        ShadowRoot shadow = attachShadow();
        shadow.append(panel);                               // in the shadow tree

        whileConnected(() -> {
            StyleSheet sheet = StyleSheetRegistry.of("wolfquest:tip");
            StyleEngine styles = document().styles();
            styles.addStylesheet(sheet, shadow);                       // when the tip is added to the app
            return () -> styles.removeStylesheet(sheet, shadow);       // when it's removed
        });
    }
```

Here's where each element is now:

```text
Tip                           not in the scope
└─ its shadow tree            the scope is its shadow root, the top of this tree
   └─ panel                   the blue panel, with the class tip
      └─ its light tree
         ├─ title             Tip
         └─ message           New quests arrive every morning.
```

- **`shadow.append(panel)`** puts the blue panel in the shadow tree. The title and the message are in the panel's light
  tree. A shadow tree hides everything inside it, so ordinary rules can't find them either.
- **`addStylesheet(sheet, shadow)`** uses the shadow root as the scope. **So `tip.css` can choose the panel, the title
  and the message with its ordinary rules.** The `Tip` itself isn't in its own shadow tree. That's why the new `panel`
  has the class `tip`, instead of the `Tip`.

Restart the game and open **Wolf quest**. The tip looks the same.

Let's test the shadow tree with the rule from step 4, which has no scope. Add it to the end of `quest.css` again, but
don't save it yet:

```css
.board text {
    color: tomato;
}
```

It still has more points than the rules in `tip.css`. **Will the tip turn bright red this time?** Make your guess, then
save the file.

**You should see:** every piece of text on the board turns bright red, except *Wolf quests*, **but the tip doesn't
change**. Its title is still light blue, and its message is still white.

**If you don't:**

- **The tip has no blue background:** check for `shadow`, not `this`, in both lines with the stylesheet. Check too that
  `panel` has the class `tip`.
- **There's no tip:** check that you have the line `shadow.append(panel)`. If it's `append(panel)` instead, the panel is
  in the light tree, and the `Tip`'s shadow tree has no slot to show it.

`.board text` still has the most points, but it can't choose text in the tip, because **it can't look inside the shadow
tree**. The tip only uses its own rules, the built-in styles, and styles that it inherits. For example, if the board
had a `text-shadow`, the tip's text would still get it, because `text-shadow` is inherited.

Now tidy up:

1. **In `quest.css`,** delete the whole `.board text` rule.
2. **In `tip.css`,** delete the `font-weight: normal;` line. The `.title` rule in `quest.css` can't choose the tip's
   title now, so there's nothing to change back.

Save both files. The rest of the board goes back to its usual colours, and the tip looks the same.

Your tip now brings its own styles, and keeps them separate from the rest of your app. Nothing in `quest.css` can
choose its text, and nothing in `tip.css` can change your quests!

---

## Every kind of scope

You don't have to read the rest of these sections now. They're here for when you need to look something up. In this
table, `sheet` and `styles` are the same as in step 5:

| Scope | Example | What its ordinary rules can change |
|---|---|---|
| `@scope` in a stylesheet | `@scope (.tip) { ... }` | everything inside each element that the selector in the brackets chooses, but not that element itself, except with `:scope`. With `to (...)`, it stops at the elements that selector chooses |
| none | `styles.addStylesheet(sheet)` | the whole app, except elements in shadow trees. A stylesheet from `.sheet(...)` doesn't have a scope either |
| an element | `styles.addStylesheet(sheet, tip)` | `tip`, and everything anywhere inside it, except elements in shadow trees |
| a shadow root | `styles.addStylesheet(sheet, shadow)` | everything in that shadow tree, but not the element it belongs to. If another shadow tree is inside it, the rules can't change elements in that one |
| several elements or shadow roots | `styles.addStylesheet(sheet, group)`, where `group` is a `ScopeGroup` | all of its scopes. See [Share a scoped stylesheet](#share-a-scoped-stylesheet) |

- **To change a part, use `::part()`.** The element that has the part needs to be in the scope. In a stylesheet with
  the scope `tip`, `button::part(label)` changes the words on any buttons in the tip, but not on buttons outside it.
- **If Java gives a stylesheet an element as its scope, its rules can change that element too.** Give it a class or an
  id, as step 5 does with `tip`. In `@scope`, only `:scope` can change it.
- **`:scope` chooses the element that starts the scope.** In `@scope`, that's the element the brackets chose. In a
  stylesheet that Java gave an element, it's that element. In a stylesheet with no scope, it's the same as `:root`. In a
  stylesheet whose scope is a shadow root, it doesn't choose anything.
- **A rule inside `@scope` can start with [&gt;](../reference/selectors/selectors.md#inside-another-element)**, as in `> .title`, for the elements directly inside the scope's element.
- **`@scope` can go inside another `@scope`.** Its brackets then choose an element inside the outer scope. If Java gave
  the stylesheet a scope too, the rules only change elements that are in both.
- **The scope that starts closest to an element wins, after points**, just as for scopes from Java.
- **A line straight inside `@scope`, outside any rule, is skipped.** The log has a message with `it has no selector` in
  it. **`@media`, `@container`, `@supports` and another `@scope` can go inside it.** `@layer` can't: it's skipped with
  everything inside it, with a message in the log.
- **`:host` chooses the element that a shadow tree belongs to,** from a stylesheet whose scope is that shadow root.
  `:host(.open)` only chooses it while it also has the class `open`. Ordinary rules in that stylesheet can't choose it.
- **[::slotted(...)](../reference/selectors/selectors.md#slotted) chooses the elements from the light tree that a slot shows.** In a stylesheet whose scope is a
  shadow root, `::slotted(.title)` chooses each element with the class `title` that a slot in that tree shows. Its
  brackets take one selector with no spaces, such as `.title` or `text.title`.
- **`:has-slotted` chooses a slot that's showing at least one element from the light tree.** It's for an element that
  should look different while nobody has put anything in it, such as a list that says *No rewards yet*.
  [:has-slotted](../reference/selectors/attributes-and-slots.md#has-slotted) has the whole example.
- **Live reload works in scoped stylesheets too,** if you use `StyleSheetRegistry.of(...)` to find them.
- **If you only want one element and everything inside it to use a different set of colours, you may not need a
  scoped stylesheet.** A **theme** is a set of colours that CrystalGUI's own elements use too, and one element can have
  a theme of its own. [Lesson 15, Themes: recolour your whole app at once](15-themes.md#give-one-panel-its-own-theme)
  shows how.
- **Where a style comes from still matters more than its scope.** For example, your scoped rules still beat the built-in
  styles, and styles set in Java still beat your scoped rules.

### When scopes are inside each other

Scopes can be inside other scopes. Suppose your board's Java adds two stylesheets, `blue` and `red`. Each one only has a
rule for `text`, so both rules have 1 point:

```java
styles.addStylesheet(blue, feedPanel);       // text { color: skyblue; }
styles.addStylesheet(red, quests);           // text { color: tomato; }
```

This line puts both quests' panels inside `quests`, so **the first scope is inside the second one**:

```java
quests.append(feedPanel, findPanel);
```

Here's what colour *emeralds* would be in each panel:

| Which *emeralds* | Which scopes it's inside | Its colour |
|---|---|---|
| the one in *Feed the wolves* | `feedPanel` and `quests` | light blue. `feedPanel` is closer, even though `red` was added last |
| the one in *Find the lost wolf* | only `quests` | bright red |

### Stylesheets in UI files

If you put one UI file inside another, CrystalGUI gives that copy its own shadow tree. **The stylesheets listed in that
file use that shadow tree's root as their scope**, so their ordinary rules only change that copy.

---

## Style only one dropdown or scrollbar

In [Lesson 11, Parts: style the pieces inside an element](11-parts.md), two limits came from shadow
trees:

- **Ordinary rules can't choose a dropdown's options,** because they're inside the dropdown's shadow tree.
- **`scroller::part(thumb)` changes every scrollbar,** because you can't use a space to choose only one.

**Use the element's shadow root as the scope, and both of these work.** `shadowRoot()` gives you an element's shadow
root, even if CrystalGUI made its shadow tree. `@scope` can't do this, because its rules can't look inside a shadow
tree either.

### Style a dropdown's options

Here's a dropdown for choosing a pet. Its stylesheet is `pet-options.css`, and its scope is the dropdown's shadow root.
Put this in the constructor that makes the dropdown:

```java
Dropdown pet = new Dropdown("Choose a pet");
pet.addOptions("Wolf", "Cat", "Parrot");

pet.whileConnected(() -> {
    StyleSheet sheet = StyleSheetRegistry.of("wolfquest:pet-options");
    StyleEngine styles = pet.document().styles();
    styles.addStylesheet(sheet, pet.shadowRoot());
    return () -> styles.removeStylesheet(sheet, pet.shadowRoot());
});
```

`Dropdown` is in the package `com.crystalgui.widget.overlay`. Its options are in its shadow tree, so in
`pet-options.css`, you can write rules for them as usual:

```css
menu {
    background: #2b2118;
}

menuitem {
    padding-left: 12px;
    color: #f4e9d8;
}

menuitem:hover {
    background: #4a3827;
}

menuitem:checked {
    color: gold;    /* the option that players have chosen */
}
```

These rules give the options your board's browns, cream and gold, and they don't change any other dropdown or menu in
your app. Here are two dropdowns, open. The first has `pet-options.css` as its scoped stylesheet, with *Wolf* chosen.
The second doesn't, so its options have the built-in colours:

<img src="../../../images/css/core/12-scoped-styles/dropdown.webp" alt="Two open dropdowns, each with Wolf, Cat and Parrot. With pet-options.css, the list is brown, the options are cream and Wolf is gold. Without it, the list has the built-in colours" width="796">

### Style one scrollbar

You can do the same for a `ScrollerView`. The scrollbars are in its shadow tree, and `list` is the `ScrollerView`:

```java
styles.addStylesheet(sheet, list.shadowRoot());
```

Now you can use each scrollbar's type, and the names of its parts:

```css
scroller::part(thumb) {
    background: gold;
}
```

This only changes the scrollbars in `list`. **With `list` as the scope, this wouldn't work**, because the scrollbars are
in its shadow tree, not its light tree. Here are two scrolling lists. The first is `list`, with a gold scrollbar. The
second has the built-in scrollbar:

<img src="../../../images/css/core/12-scoped-styles/scrollbar.webp" alt="Two scrolling lists of quests side by side. The first list's scrollbar is gold, and the second's is grey" width="612">

---

## Share a scoped stylesheet

Your board could have as many tips as you like. Each `Tip` adds `tip.css` with its own scope, so it's fine to use the
same stylesheet again. **When you remove one tip, the others keep their styles,** because step 5 used the same scope to
add the stylesheet and remove it.

**Each time you add or remove a stylesheet, CrystalGUI checks every element in your app again.** If your app makes a lot
of elements with the same stylesheet, such as a long list of tips, that's a lot of extra work. Use a **`ScopeGroup`**
instead. It's one scope that can have many elements in it, so you only add the stylesheet once. Here's a list of tips
that uses one:

```java
package com.example.wolfquest;

import com.crystalgui.style.ScopeGroup;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class TipList extends UIElement {

    private final ScopeGroup tips = new ScopeGroup();

    public TipList() {
        whileConnected(() -> {
            StyleSheet sheet = StyleSheetRegistry.of("wolfquest:tip");
            StyleEngine styles = document().styles();
            styles.addStylesheet(sheet, tips);                       // only once, for every tip
            return () -> styles.removeStylesheet(sheet, tips);
        });
    }

    public void addTip(String message) {
        UIElement tip = new UIElement();
        tip.addClass("tip");
        tips.add(tip);                                               // this tip is one of the scopes

        UIText title = new UIText("Tip");
        title.addClass("title");
        tip.append(title, new UIText(message));

        append(tip);
    }
}
```

- **Run `tips.add(tip)` before you put the tip on the screen.** If you add it to the group afterwards, its styles
  can stay the same until something else makes CrystalGUI check that element again.
- **You can put shadow roots in a `ScopeGroup` too.** In this example, each tip's scope is the tip itself, so the rules
  in `quest.css` can still change its contents. To keep them out, give each tip a shadow tree, and add its shadow root
  to the group instead.
- **When your Java has finished with a tip, you don't have to remove it from the group.** If nothing else uses it, the
  group won't keep it.

---

## When a scoped stylesheet doesn't work

Find what you see, then check what might be causing it:

| What you see | What to check |
|---|---|
| **The stylesheet changes your whole app** | that the line with `addStylesheet(...)` has a scope in its brackets. Check that the stylesheet isn't in your app's `.sheet(...)` too |
| **Rules in `@scope` don't change anything, and the game's log has a message with `Dropping the '@scope' around` in it** | the selectors in the brackets after `@scope` and after `to`. If CrystalGUI can't read one, it skips the whole block. The message ends with the reason |
| **A line in `@scope` doesn't work, and the log has a message with `it has no selector` in it** | whether the line is straight inside `@scope`, outside any rule. Put it in a rule. For the scope's own element, use `:scope { ... }` |
| **A rule in `@scope` doesn't change the element that starts the scope** | the selector. An ordinary rule inside `@scope` can't choose that element, so use `:scope` |
| **The stylesheet doesn't change anything** | the game's log, for `StyleSheetRegistry: no stylesheet found for '...'`. Then check that the elements you want to change are in the scope. If they're in a shadow tree, use that tree's shadow root as the scope |
| **The stylesheet changes the contents of a shadow tree, but not the element it belongs to** | which element has the class. A shadow root's scope doesn't include the element that the shadow tree belongs to. Use `:host` to choose that element, or put the class on an element inside the shadow tree |
| **Another stylesheet's rule wins** | how many points each selector has. More points beat a closer scope. If their points are the same, the closest scope wins |
| **The stylesheet's styles disappear when you remove a different element** | the line with `removeStylesheet(...)`. It needs the same scope as `addStylesheet(...)` |
| **An element you added to a `ScopeGroup` doesn't change** | that `add(...)` runs before the element is on the screen |

---

## Try it yourself

1. Suppose you put some rules at the end of `quest.css`, inside `@scope (.options)`. `options` has the search box and
   the checkbox in it. **What would a rule with each of these selectors change?** Two of them wouldn't change anything:
   - `checkbox`
   - `.board checkbox`
   - `button`
   - `checkbox::part(mark)`
2. Suppose `quest.css` ends with these two blocks. **What colour are *Feed the wolves* and its details?** Remember
   what's already in `quest.css`.

   ```css
   @scope (.panel) {
       text {
           color: skyblue;
       }
   }

   @scope (#quests) {
       text {
           color: tomato;
       }
   }
   ```
3. Make both pieces of text in the tip italic, without changing any other text. **You only need one new line, in a rule
   you already have.**

<details>
<summary>Answer</summary>

**1.** Here's what they would change:

| Selector | What it would change |
|---|---|
| `checkbox` | the checkbox. `options.append(search, hide)` put it inside `options` |
| `.board checkbox` | **nothing**. A rule in `@scope` is read from `options`, so it looks for a board inside `options` |
| `button` | **nothing**. The **Accept** buttons are in the quests' panels, not in `options` |
| `checkbox::part(mark)` | the checkbox's square. The checkbox is in the scope, so you can choose its parts |

**2.** **The details are light blue.** Both rules have 1 point, so the closest scope wins. Each panel is inside
`#quests`, so `@scope (.panel)` is closer, and it doesn't matter that the other block comes last. ***Feed the wolves*
doesn't change.** The starter's `.title` has 10 points, and points come before scopes.

**3.** In `tip.css`, add `font-style: italic;` to the `.tip` rule:

```css
.tip {
    flex-direction: row;
    align-items: center;
    gap: 8px;
    padding: 6px 12px;
    border-left: 5px solid skyblue;
    border-radius: 8px;
    background: linear-gradient(to right, #2c4fa3, #16204a);
    font-style: italic;
}
```

`font-style` is inherited, so both pieces of text get it from the blue panel. The panel is in the scope, and the rest of
the board isn't, so no other text changes. You could add the line to the `text` rule instead.

**You should see:** in part 3, *Tip* and *New quests arrive every morning.* are italic. No other text on the board
changes. Here's the board with both answers. In part 2, *Feed the wolves* has light blue details and its gold title. In
part 3, the tip is italic:

<img src="../../../images/css/core/12-scoped-styles/try-it-answer.webp" alt="The board with both answers. The quests' details are light blue, their titles are still gold, and the tip's text is italic" width="636">

**If you don't:** check that the new line is in `tip.css`, between the curly brackets of the `.tip` rule.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. They're the [starter quest
board](00-starter-quest-board.md) with this lesson's changes. `tip.css` and `Tip.java` are new, and
`QuestPage.java` makes a `Tip` instead of the note. `quest.css` is the same as the starter's again, because the tip's
rules moved to `tip.css`, and the test rules were deleted. The answers to *Try it yourself* aren't in them.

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
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/tip.css</code></summary>

```css
.tip {
    flex-direction: row;
    align-items: center;
    gap: 8px;
    padding: 6px 12px;
    border-left: 5px solid skyblue;
    border-radius: 8px;
    background: linear-gradient(to right, #2c4fa3, #16204a);
}

.title {
    color: skyblue;
    font-size: 16px;
}

text {
    color: white;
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

        append(heading, options, quests, status, new Tip("New quests arrive every morning."));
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
<summary><code>src/main/java/com/example/wolfquest/Tip.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class Tip extends UIElement {

    public Tip(String message) {
        UIText title = new UIText("Tip");
        title.addClass("title");

        UIElement panel = new UIElement();
        panel.addClass("tip");                              // the blue panel has this class now
        panel.append(title, new UIText(message));

        ShadowRoot shadow = attachShadow();
        shadow.append(panel);                               // in the shadow tree

        whileConnected(() -> {
            StyleSheet sheet = StyleSheetRegistry.of("wolfquest:tip");
            StyleEngine styles = document().styles();
            styles.addStylesheet(sheet, shadow);                       // when the tip is added to the app
            return () -> styles.removeStylesheet(sheet, shadow);       // when it's removed
        });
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
            .window(w -> w.size(800, 500))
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

- write rules that only change one element and its contents with `@scope`, and change that element with `:scope`
- work out which rule wins: the one with the most points, then the closest scope, then the last one
- let an element bring its own stylesheet, scoped in Java, and keep other rules out with `to` or a shadow tree
- style only one dropdown or scrollbar

---

## Next

The starter's stylesheet uses the cream `#f4e9d8` in three rules: for the board's text, the search box's text and the
outline around an **Accept** button that players reach with **Tab**. To change that cream, you'd have to find all
three. Next, [Lesson 13, Variables: reuse colours and sizes](13-variables.md) shows you how
to change it in only one place. It starts fresh from the starter quest board.
