---
title: Use scoped styles to change only one element and its contents
description: Add a stylesheet that only changes one element and its contents, then work out which rule wins and keep other rules out.
sidebar_position: 10
kind: lesson
---

# Use scoped styles to change only one element and its contents

At the bottom of your quest board, *Come back tomorrow.* looks like the rest of the text. Suppose you turn it into a
tip, with a title of its own:

```java
UIText title = new UIText("Tip");
title.addClass("title");                                       // the tip's title

UIElement tip = new UIElement();                               // an empty container
tip.append(title, new UIText("Come back tomorrow."));          // put both pieces of text inside it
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

You could give the tip a class, then use a selector such as `.tip .title`. But the tip needs other rules too, and they'd
all need `.tip`. If you forgot it in one of them, that rule could change the whole board.

Instead, you can put the tip's rules in a stylesheet of their own, and tell CrystalGUI to use it **only for the tip**.
That's called a **scoped stylesheet**. **A scoped stylesheet only changes one element and everything inside it.** That
element is the stylesheet's **scope**.

**In this lesson, you'll make the tip, and give it a scoped stylesheet.** The tip will be dark blue, and the rest of
your board will stay the same.

**Get ready to:**

- make an element that comes with its own stylesheet
- keep that stylesheet's rules from changing other elements, or write a scope in CSS with `@scope`
- work out which rule wins when a scoped stylesheet disagrees with another one
- keep your other rules from changing the tip

First, you'll see how a scope works. You don't need to copy any code until step 1.

## How a scope works

So far, the decorator has followed your list in the whole house. Now suppose you pin a **second list to the bedroom
door**, and tell them to use it only in that room:

> - Paint **every chair** blue.

The decorator paints the bedroom's chairs blue. They leave the kitchen's chairs alone, even though the list says *every
chair*, because **that list is only for the bedroom**. You don't have to write *in the bedroom* on every line.

A scoped stylesheet is like the list on the bedroom door, and its scope is like the bedroom:

| On the decorator's lists | In CSS | What it can change |
|---|---|---|
| your main list | a stylesheet with no scope | the whole house, or your whole app |
| the list on the bedroom door | a scoped stylesheet | only the bedroom, or only its scope |

### Choose the scope in Java

There's nothing about the scope in the CSS file. **You choose the scope in Java, when you add the stylesheet.** Here,
`sheet` is the stylesheet, and `styles` is the object that keeps all your app's stylesheets. You'll see how to get both
of them in step 1:

```java
styles.addStylesheet(sheet);              // changes the whole app
styles.addStylesheet(sheet, tip);         // only changes the tip, and everything inside it
```

The only difference is `tip`. **If there's a second value in the brackets, it's the scope.** Suppose `sheet` only has
the rule for `.title`. Here's what that rule does each time:

| How you add the stylesheet | The tip's title | The quests' titles |
|---|---|---|
| `styles.addStylesheet(sheet)` | gets smaller | get smaller |
| `styles.addStylesheet(sheet, tip)` | **gets smaller** | **stay the same** |

The rule is exactly the same both times. **Only the scope is different.**

### What's in the scope

With `tip` as its scope, a stylesheet can change the tip and everything anywhere inside it. The Java decides what that
includes. Suppose the board's last line puts the tip directly inside the board:

```java
append(top, quests, bar, options, pack, tip);
```

`append(title, ...)` put the tip's title and its message inside the tip, so they're in the scope. The other elements
aren't:

```text
board                  not in the scope
├─ top                 not in the scope, and neither are its heading and switch
├─ quests              not in the scope, and neither are its panels
├─ bar                 not in the scope
├─ options             not in the scope
├─ pack                not in the scope
└─ tip                 the scope
   ├─ title            in the scope
   └─ message          in the scope
```

Here's what some rules would change if this was their scope:

| Selector | What the rule changes |
|---|---|
| `element` | the tip. It's a plain `UIElement`, and it's in its own scope |
| `.title` | the tip's title, but not the quests' titles |
| `text` | both pieces of text in the tip, but no other text |
| `.board` | nothing. The board isn't in the scope, because the tip is inside **it** |
| `.board .title` | the tip's title |

The last two might surprise you, because both of them mention the board. **A scope only decides which elements a rule
can change.** `.board` would have to change the board, so it can't. `.board .title` changes a title. It only uses the
board to check what that title is inside. That's allowed, even though the board isn't in the scope.

- **If your Java adds another element to the tip later, that element is in the scope too.** If it moves an element out
  of the tip, that element isn't in the scope any more.
- **Ordinary rules still can't look inside a shadow tree.** To change a part of an element in the scope, such as the
  word on a button, use `::part()` as usual.

### Or write the scope in the CSS

You can also write a scope in the stylesheet itself, with `@scope`. That suits rules that live in a stylesheet with no
scope, such as `quests.css`. Step 6 shows how.

## What you'll do

The steps are in four sections. Each section ends with something that works, so you can stop there and come back later:

1. [Give the tip its own styles](#give-the-tip-its-own-styles)
2. [Work out which rule wins](#work-out-which-rule-wins)
3. [Keep other rules out](#keep-other-rules-out)
4. [Write a scope in the stylesheet](#write-a-scope-in-the-stylesheet)

After the steps, you can look up [every kind of scope](#every-kind-of-scope). You'll also find out how to style [only
one dropdown or scrollbar](#style-only-one-dropdown-or-scrollbar), and how to [share a scoped
stylesheet](#share-a-scoped-stylesheet).

## What you need

- **The finished quest board from [the lesson on parts](09-style-element-parts-with-part.md),** open in the game. If
  yours is different, copy [its finished files](09-style-element-parts-with-part.md#the-finished-files), then restart
  the game. Step 5 uses the light tree and shadow tree from that lesson.
- **Your mod open in your editor.** You'll make a new stylesheet and a new Java class. You'll also change
  `QuestBoard.java` in `src/main/java/com/example/mymod/`, and `quests.css` in
  `src/main/resources/assets/mymod/ui/styles/`. When a step asks you to guess, wait until you've guessed before you save
  the file. Save all your other changes straight away.

## Give the tip its own styles

First, the tip's stylesheet will change the whole board. Then you'll give it a scope, so it only changes the tip.

### 1. Make a tip with its own stylesheet

The tip needs its own look, so let's start with its CSS. **We won't give this stylesheet a scope yet, so it'll change
the rest of your board too.** You'll fix that in the next step. Make a new file,
`src/main/resources/assets/mymod/ui/styles/tip.css`:

```css
.tip {
    flex-direction: row;
    align-items: center;
    gap: 8px;
    padding: 6px 10px;
    background: midnightblue;
}

.title {
    color: skyblue;
    font-size: 16px;
}

text {
    color: white;
}
```

The first rule puts the tip's contents in a row, on a dark blue background. The other two choose the colours of its
text, and make its title smaller.

Next, make a class for the tip. You could use it in other apps too, so it'll bring its stylesheet with it. Put this in a
new file, `src/main/java/com/example/mymod/Tip.java`:

```java
package com.example.mymod;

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
            StyleSheet sheet = StyleSheetRegistry.of("mymod:tip");
            StyleEngine styles = document().styles();
            styles.addStylesheet(sheet);                       // when the tip is added to the app
            return () -> styles.removeStylesheet(sheet);       // when it's removed
        });
    }
}
```

- **`StyleSheetRegistry.of("mymod:tip")`** finds `tip.css`, in the same way that `.sheet("mymod:quests")` finds
  `quests.css`.
- **`document().styles()`** gives you the object that keeps all the app's stylesheets.
- **`whileConnected(...)`** runs its code when the tip is added to the app. When the tip is removed, it runs the code
  after `return`. [Add a stylesheet in Java](01-add-a-stylesheet.md#add-a-stylesheet-in-java) uses it in the same way.

Finally, put a tip on your board. In `QuestBoard.java`, find this line:

```java
        append(top, quests, bar, options, pack, new UIText("Come back tomorrow."));
```

Change `UIText` to `Tip`:

```java
        append(top, quests, bar, options, pack, new Tip("Come back tomorrow."));
```

**Before you restart the game, look at the last two rules in `tip.css`. Which elements on your board will each one
choose?** Make your guesses, then restart the game and open **Quest board**.

**You should see:** a dark blue tip at the bottom, with a small light blue *Tip* on the left, and *Come back tomorrow.*
in white on the right. The rest of your board has changed too. *Wolf quests*, the rewards and *Wolves in your pack: 1*
have turned white, and both quests' titles are smaller. The next step fixes that.

**If you don't:** if there's no blue tip, look in the game's log for
`StyleSheetRegistry: no stylesheet found for 'mymod:tip'`. If it's there, check the new file's folder and name, then
restart the game. If it isn't, check that you changed `UIText` to `Tip` in `QuestBoard.java`.

`text` chose all the text your Java made, and `.title` chose the quests' titles too. `.title` didn't change their
colours, because your `.panel .title` rule sets those, and has more points. But none of your rules for them set a size,
so they're `16px` now.

### 2. Give the stylesheet a scope

`tip.css` is only for the tip, so the tip should be its scope. Inside `Tip.java`, the tip is called **`this`**. In the
two lines that add and remove the stylesheet, put `, this` after `sheet`:

```java
            styles.addStylesheet(sheet, this);                       // when the tip is added to the app
            return () -> styles.removeStylesheet(sheet, this);       // when it's removed
```

**Both lines need the same scope.** Without a scope, `removeStylesheet(sheet)` removes that stylesheet from every scope
that uses it. If you had two tips and removed one, the other one would lose its styles.

You haven't changed `tip.css` at all. **Which of its three rules will still work for the tip?** Make your guess, then
restart the game and open **Quest board** again.

**You should see:** the tip looks the same as before, because all three rules still change it. Everything else is back
to normal. *Wolf quests* is gold again, and the quests' titles are the size they were before.

**If you don't:** if the rest of the board hasn't changed back, check for `, this` in the line with `addStylesheet`.
Then restart the game again, because live reload doesn't work for Java.

Even the `.tip` rule still works, because the tip is in its own scope. You can now use short selectors such as `text` in
`tip.css`, without changing the rest of your board. That's your first scoped stylesheet!

## Work out which rule wins

`tip.css` can't change the rest of your board now. But `quests.css` still changes your whole app, **and that includes
the tip**. So what happens when the two stylesheets disagree?

### 3. Let the closest scope win

Look at the tip again. *Come back tomorrow.* is on the far right, with a big space after *Tip*. Nothing in `tip.css`
does that. It comes from this rule, which is already in `quests.css`:

```css
.title {
    flex-grow: 1;
}
```

It's there to make the quests' titles fill the empty space in their panels. It chooses the tip's title too, so *Tip*
grows and pushes the message away. Let's change that only for the tip. In **`tip.css`**, add `flex-grow: 0;` to the
`.title` rule:

```css
.title {
    color: skyblue;
    font-size: 16px;
    flex-grow: 0;
}
```

Now both stylesheets have a rule for `.title`, and they disagree about `flex-grow`. Both selectors have 10 points.
**Which one wins?** Think about which list the decorator would use in the bedroom. Make your guess, then save the file.

**You should see:** *Come back tomorrow.* moves to the left, so it's right beside *Tip*. The quests' titles haven't
changed, and still fill the empty space in their panels.

**If you don't:** check that you added the line to `tip.css`, not `quests.css`.

When both lists say how to paint the same chair, the list on the bedroom door is **closer to it** than the list for the
whole house. So the decorator follows the bedroom list. CSS works in the same way: **if two rules have the same points,
the one with the closest scope wins.** `tip.css` has a scope that the tip's title is inside, but `quests.css` doesn't
have one, so `tip.css` wins.

You might remember that the last rule can also win. **CrystalGUI checks the scopes first**, so the order doesn't matter
here. `tip.css` would win even if you'd added `quests.css` after it.

### 4. See when points beat a scope

Does the closest scope always win? Let's test that. Add this rule to the end of **`quests.css`**, but don't save it yet:

```css
.board text {
    color: tomato;
}
```

It makes all the text anywhere inside the board bright red, unless another rule wins. In `tip.css`, your `text` rule
makes the tip's message white, and your `.title` rule makes its title light blue. Both of those rules have the closest
scope. **Count the points for all three selectors. What colour will the message and the title be?** Make your guesses,
then save the file.

**You should see:** both pieces of text in the tip turn bright red. So do *Wolf quests*, the rewards and *Wolves in your
pack: 1*. The quests' titles stay gold and sky blue.

**If you don't:** check that the new rule is in `quests.css`, not `tip.css`, and that there's a space before `text`.

Here's how many points each selector has:

| Selector | Its points | Which text in the tip it chooses |
|---|---|---|
| `.board text`, in `quests.css` | **11** | the title and the message |
| `.title`, in `tip.css` | 10 | the title |
| `text`, in `tip.css` | 1 | the title and the message |

**The rule with the most points wins, even if another rule has a closer scope.** CrystalGUI only compares scopes when
the points are the same. The quests' titles don't change, because `.panel .title` has 20 points.

The order hasn't changed since you learned about the cascade. **Points come first, then the closest scope, then the
order.** [The whole cascade](04-fix-conflicting-rules-with-the-cascade.md#the-whole-cascade) has all the questions
CrystalGUI asks.

**Now delete the `.board text` rule, and save the file.** Your board and its tip go back to their usual colours.

## Keep other rules out

A scope keeps the tip's rules **in**, but it doesn't keep your other rules **out**. That's how `.board text` turned the
tip red. You could give every rule in `tip.css` more points, but another rule could always have more. Instead, you can
stop ordinary rules from reaching the tip's contents at all.

### 5. Protect the tip with a shadow tree

In the last lesson, you learned that ordinary rules can't look inside a shadow tree. So let's put the tip's contents in
one. `tip.css` still needs to reach them, so **its scope has to be in that shadow tree too. We'll use the shadow root,
the top of the tree.**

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
            StyleSheet sheet = StyleSheetRegistry.of("mymod:tip");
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
         └─ message           Come back tomorrow.
```

- **`shadow.append(panel)`** puts the blue panel in the shadow tree. The title and the message are in the panel's light
  tree. A shadow tree hides everything inside it, so ordinary rules can't find them either.
- **`addStylesheet(sheet, shadow)`** uses the shadow root as the scope. **So `tip.css` can choose the panel, the title
  and the message with its ordinary rules.** The `Tip` itself isn't in its own shadow tree. That's why the new `panel`
  has the class `tip`, instead of the `Tip`.

Restart the game and open **Quest board**. The tip looks almost the same, but *Tip* isn't bold any more. Its bold came
from a `.title` rule in `quests.css`, which can't choose it now.

Let's test the shadow tree with the rule that beat your scope. Add it to the end of `quests.css` again, but don't save
it yet:

```css
.board text {
    color: tomato;
}
```

It still has more points than the rules in `tip.css`. **Will the tip turn bright red this time?** Make your guess, then
save the file.

**You should see:** *Wolf quests*, the rewards and *Wolves in your pack: 1* turn bright red, **but the tip doesn't
change**. Its title is still light blue, and its message is still white.

**If you don't:**

- **The tip has no blue background:** check for `shadow`, not `this`, in both lines with the stylesheet. Check too that
  `panel` has the class `tip`.
- **There's no tip:** check that you have the line `shadow.append(panel)`. If it's `append(panel)` instead, the panel is
  in the light tree, and the `Tip`'s shadow tree has no slot to show it.

`.board text` still has the most points, but it can't choose text in the tip, because **it can't look inside the shadow
tree**. The tip only uses its own rules, the built-in styles, and styles that it inherits. For example, its text still
has the black shadow from the board, because `text-shadow` is inherited.

Now tidy up:

1. **In `quests.css`,** delete the whole `.board text` rule.
2. **In `tip.css`,** delete the `flex-grow: 0;` line. The `.title` rule in `quests.css` can't choose the tip's title
   now, so there's nothing to change back.

Save both files. The rest of the board goes back to its usual colours, and the tip looks the same.

Your tip now brings its own styles, and keeps them separate from the rest of your app. Nothing in `quests.css` can
choose its text, and nothing in `tip.css` can change your quests!

## Write a scope in the stylesheet

The tip chose its scope in Java, because it brings its own stylesheet. But `quests.css` has several rules that only
matter inside a quest's panel, such as `.panel .title` and `.panel > text`. Each one has to start with `.panel`. If you
forgot it in one of them, that rule could change the whole board, as `.title` did at the start of this lesson.

### 6. Scope rules with `@scope`

**`@scope` writes the scope in the stylesheet itself.** The rules inside it only change elements inside the scope. Add
this at the end of `quests.css`:

```css
@scope (.panel) {
    :scope {
        border-radius: 6px;
    }

    .amount {
        font-weight: bold;
    }
}
```

**`@scope (.panel)` means *"Use these rules only inside each element with the class panel."*** The selector in the
brackets chooses the scope, as `tip` did in Java. Each panel is a scope of its own, so the rules work in both. The rules
go between `{` and `}`, as they would anywhere else.

- **`.amount`** only chooses amounts inside a panel. It does what `.panel .amount` would, but you don't have to write
  `.panel`.
- **`:scope` chooses the panel itself.** An ordinary rule inside `@scope` can only choose elements **inside** the scope,
  never the element that starts it. That's different from step 2, where `.tip` changed the tip. To change the panel, use
  `:scope`.

Save `quests.css`. You don't need to restart the game.

**You should see:** both panels have round corners, and *10* and *5* are bold. Nothing else on the board changes.

**If you don't:**

- **Nothing changes:** look in the game's log for `Dropping the '@scope' around`. It means CrystalGUI couldn't read the
  selector in the brackets after `@scope`, so it skipped every rule in the block. Check that it's `(.panel)`, with the
  dot.
- **The amounts are bold, but the corners aren't round:** check that the first rule says `:scope`, with a colon. A rule
  for `.panel` inside the block would look for panels inside each panel, and there aren't any.

**`to` stops the scope at another element.** Write it after the brackets, with a selector in brackets of its own. The
scope then stops at any element that selector chooses, and leaves out that element and everything inside it. Here's
what a rule for `text` would change in a few different scopes:

| Scope | What `text { ... }` inside it changes |
|---|---|
| `@scope (.panel)` | all the text in both panels: the titles, the amounts and both *emeralds* |
| `@scope (.panel) to (.reward)` | only the titles. The scope stops at each reward, so the amounts and *emeralds* aren't in it |
| `@scope (.reward)` | the amounts and both *emeralds*, which are the text inside each reward |

Your board now has round panels and bold amounts, and the rules that make them only reach inside the panels.

## Every kind of scope

You don't have to read the rest of these sections now. They're here for when you need to look something up. In this
table, `sheet` and `styles` are the same as in step 1:

| Scope | Example | What its ordinary rules can change |
|---|---|---|
| none | `styles.addStylesheet(sheet)` | the whole app, except elements in shadow trees. A stylesheet from `.sheet(...)` doesn't have a scope either |
| an element | `styles.addStylesheet(sheet, tip)` | `tip`, and everything anywhere inside it, except elements in shadow trees |
| a shadow root | `styles.addStylesheet(sheet, shadow)` | everything in that shadow tree, but not the element it belongs to. If another shadow tree is inside it, the rules can't change elements in that one |
| several elements or shadow roots | `styles.addStylesheet(sheet, group)`, where `group` is a `ScopeGroup` | all of its scopes. See [Share a scoped stylesheet](#share-a-scoped-stylesheet) |
| `@scope` in the stylesheet | `@scope (.panel) { ... }` | everything inside each element that the selector in the brackets chooses, but not that element itself, except with `:scope`. With `to (...)`, it stops at the elements that selector chooses |

- **To change a part, use `::part()`.** The element that has the part needs to be in the scope. In a stylesheet with
  the scope `tip`, `button::part(label)` changes the words on any buttons in the tip, but not on buttons outside it.
- **If the scope is an element, its own rules can change it too.** Give it a class or an id, as step 1 does with `tip`.
  In `@scope`, only `:scope` can change it.
- **`:scope` chooses the element that starts the scope.** In `@scope`, that's the element the brackets chose. In a
  stylesheet that Java gave an element, it's that element. In a stylesheet with no scope, it's the same as `:root`. In a
  stylesheet whose scope is a shadow root, it doesn't choose anything.
- **A rule inside `@scope` can start with `>`**, as in `> .title`, for the elements directly inside the scope's element.
- **`@scope` can go inside another `@scope`.** Its brackets then choose an element inside the outer scope. If Java gave
  the stylesheet a scope too, the rules only change elements that are in both.
- **The scope that starts closest to an element wins, after points**, just as for scopes from Java. A theme's variables
  never come from a rule in `@scope`, even one for `:root`.
- **A line straight inside `@scope`, outside any rule, is skipped.** The log has a message with `it has no selector` in
  it. Any other at-rule, such as `@media`, is skipped with everything inside it, and the log says `the only at-rule
  that's supported is '@scope'`.
- **`:host` chooses the element that a shadow tree belongs to,** from a stylesheet whose scope is that shadow root.
  `:host(.open)` only chooses it while it also has the class `open`. Ordinary rules in that stylesheet can't choose it.
- **`::slotted(...)` chooses the elements from the light tree that a slot shows.** In a stylesheet whose scope is a
  shadow root, `::slotted(.title)` chooses each element with the class `title` that a slot in that tree shows. Its
  brackets take one selector with no spaces, such as `.title` or `text.title`.
- **Live reload works in scoped stylesheets too,** if you use `StyleSheetRegistry.of(...)` to find them.
- **If you only want one element and everything inside it to use different theme colours, you don't need a scoped
  stylesheet.** Give that element a theme of its own, as in [the themes
  lesson](08-make-and-use-themes-with-global-variables.md#give-one-panel-its-own-theme).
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

## Style only one dropdown or scrollbar

In the last lesson, two limits came from shadow trees:

- **Ordinary rules can't choose a dropdown's options,** because they're inside the dropdown's shadow tree.
- **`scroller::part(thumb)` changes every scrollbar,** because you can't use a space to choose only one.

**Use the element's shadow root as the scope, and both of these work.** `shadowRoot()` gives you an element's shadow
root, even if CrystalGUI made its shadow tree.

### Style a dropdown's options

Here's a dropdown for choosing a pet. Its stylesheet is `pet-options.css`, and its scope is the dropdown's shadow root.
Put this in the constructor that makes the dropdown:

```java
Dropdown pet = new Dropdown("Choose a pet");
pet.addOptions("Wolf", "Cat", "Parrot");

pet.whileConnected(() -> {
    StyleSheet sheet = StyleSheetRegistry.of("mymod:pet-options");
    StyleEngine styles = pet.document().styles();
    styles.addStylesheet(sheet, pet.shadowRoot());
    return () -> styles.removeStylesheet(sheet, pet.shadowRoot());
});
```

`Dropdown` is in the package `com.crystalgui.widget.overlay`. Its options are in its shadow tree, so in
`pet-options.css`, you can write rules for them as usual:

```css
menu {
    background: var(--surface-panel);
}

menuitem {
    padding-left: 12px;
    color: var(--fg);
}

menuitem:hover {
    background: var(--hover-bg);
}

menuitem:checked {
    color: var(--accent);    /* the option that players have chosen */
}
```

These rules don't change any other dropdown or menu in your app. **They still use your theme's colours**, because
elements in a shadow tree inherit variables too.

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
in its shadow tree, not its light tree.

## Share a scoped stylesheet

Your board could have as many tips as you like. Each `Tip` adds `tip.css` with its own scope, so it's fine to use the
same stylesheet again. **When you remove one tip, the others keep their styles,** because step 2 used the same scope to
add the stylesheet and remove it.

**Each time you add or remove a stylesheet, CrystalGUI checks every element in your app again.** If your app makes a lot
of elements with the same stylesheet, such as a long list of tips, that's a lot of extra work. Use a **`ScopeGroup`**
instead. It's one scope that can have many elements in it, so you only add the stylesheet once. Here's a list of tips
that uses one:

```java
package com.example.mymod;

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
            StyleSheet sheet = StyleSheetRegistry.of("mymod:tip");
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
  in `quests.css` can still change its contents. To keep them out, give each tip a shadow tree, and add its shadow root
  to the group instead.
- **When your Java has finished with a tip, you don't have to remove it from the group.** If nothing else uses it, the
  group won't keep it.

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

## Try it yourself

1. Suppose you add a stylesheet to your finished board, and its scope is `options`. `options` has the text box and the
   checkbox in it. **What would a rule with each of these selectors change?** One of them wouldn't change anything:
   - `checkbox`
   - `.board checkbox`
   - `button`
   - `checkbox::part(mark)`
2. **Two stylesheets each have the rule `text { color: … }`.** Both have a scope. The first is added with the scope
   `feedPanel`, and makes text light blue. The second is added after it with the scope `quests`, and makes text bright
   red. **What colour are *Feed the wolves* and its *emeralds*?** Remember what's already in `quests.css`.
3. Make both pieces of text in the tip italic, without changing any other text. **You only need one new line, in a rule
   you already have.**

<details>
<summary>Answer</summary>

**1.** Here's what they would change:

| Selector | What it would change |
|---|---|
| `checkbox` | the checkbox. `options.append(name, hide)` put it in the scope |
| `.board checkbox` | the checkbox too. The board isn't in the scope, but this selector only uses the board to check what the checkbox is inside |
| `button` | **nothing**. The **Accept** buttons are in the quests' panels, not in `options` |
| `checkbox::part(mark)` | the checkbox's square. The checkbox is in the scope, so you can choose its parts |

**2.** ***emeralds* is light blue.** Both rules have 1 point, so the closest scope wins. `feedPanel` is inside `quests`,
so it's closer, and it doesn't matter that the other stylesheet was added last. ***Feed the wolves* stays gold.** In
`quests.css`, `.panel .title` has 20 points, and points come before scopes.

**3.** In `tip.css`, add `font-style: italic;` to the `.tip` rule:

```css
.tip {
    flex-direction: row;
    align-items: center;
    gap: 8px;
    padding: 6px 10px;
    background: midnightblue;
    font-style: italic;
}
```

`font-style` is inherited, so both pieces of text get it from the blue panel. The panel is in the scope, and the rest of
the board isn't, so no other text changes. You could add the line to the `text` rule instead.

**You should see:** in part 3, *Tip* and *Come back tomorrow.* are italic. No other text on your board changes.

**If you don't:** check that the new line is in `tip.css`, between the curly brackets of the `.tip` rule.

Parts 1 and 2 don't change your files. To match the finished files below, delete the `font-style` line from part 3.

</details>

## The finished files

If your quest board looks different, compare your files with these. This lesson added `tip.css` and `Tip.java`,
changed one line in `QuestBoard.java`, and added the `@scope` block at the end of `quests.css`. The other files are the
same as in the last lesson.

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/quests.css</code></summary>

```css
:root,
.panel {
    --quest-text: var(--fg);
    --quest-highlight: var(--accent);
    --quest-space: 12px;
}

.board {
    padding: 24px;
    gap: var(--quest-space);
    background: var(--surface-panel);
    color: var(--quest-highlight);
    text-shadow: 1px 1px 0px black;
}

#quests {
    gap: 8px;
}

.panel {
    --quest-title: var(--quest-highlight);
    flex-direction: row;
    align-items: center;
    gap: var(--quest-space);
    padding: 10px;
    background: var(--surface-raised);
    color: var(--quest-text);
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
    --quest-highlight: var(--den-new-quest, skyblue);
    border: 2px solid var(--quest-highlight);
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
    color: var(--quest-highlight);
}

#heading,
.title {
    text-shadow: 2px 2px 0px black;
}

.panel:hover {
    background: var(--hover-bg);
}

.panel.accepted {
    --quest-highlight: yellowgreen;
    background: darkolivegreen;
    border-color: var(--quest-highlight);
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
    color: var(--quest-title);
}

.panel {
    border: 2px solid var(--border-base);
}

.bar {
    height: 10px;
    border: 1px solid currentcolor;
    background: var(--surface-recessed);
}

.progress {
    width: var(--quest-done, 0%);
    height: 100%;
    background: var(--quest-highlight);
    transition: width 0.5s ease-out;
}

.panel:hover .title {
    color: var(--accent-hover);
}

.options {
    flex-direction: row;
    align-items: center;
    gap: var(--quest-space);
    padding: 6px;
}

.name {
    flex-grow: 1;
}

textfield {
    border: 1px solid var(--border-base);
    background: var(--surface-recessed);
    color: var(--quest-highlight);
}

textfield:blank {
    color: var(--quest-text);
}

textfield:focus {
    border-color: var(--quest-highlight);
}

textfield:invalid {
    border-color: tomato;
    color: tomato;
}

checkbox:checked {
    color: lightgreen;
}

checkbox:hover {
    color: var(--accent-hover);
}

checkbox:checked:hover {
    color: #d0ffd0;
}

.board:has(checkbox:checked) .panel.accepted {
    display: none;
}

.board :focus-visible {
    outline: 2px solid var(--quest-text);
    outline-offset: 2px;
}

.options:focus-within {
    background: var(--surface-raised);
}

.top {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
}

checkbox::part(mark) {
    border: 2px solid var(--border-base);
    background: var(--surface-recessed);
}

checkbox:hover::part(mark) {
    border-color: var(--accent-hover);
}

checkbox:checked::part(mark) {
    border-color: yellowgreen;
    background: darkolivegreen;
}

.pack {
    flex-direction: row;
    align-items: center;
    gap: var(--quest-space);
    padding: 0 6px;
}

.pack text {
    flex-grow: 1;
}

slider {
    width: 220px;
    height: 26px;
}

slider::part(fill) {
    background: var(--quest-highlight);
}

slider::part(spacer) {
    background: var(--surface-recessed);
}

slider::part(thumb) {
    border-color: var(--quest-text);
    background: #d9a93f;
}

slider:hover::part(thumb) {
    background: #f0c865;
}

slider:active::part(thumb) {
    background: #b8862b;
}

button:active::part(label) {
    transform: translate(0, 2px);
}

.panel.new button::part(label) {
    border-bottom: 2px solid currentcolor;
}

@scope (.panel) {
    :scope {
        border-radius: 6px;
    }

    .amount {
        font-weight: bold;
    }
}
```

</details>

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/tip.css</code></summary>

```css
.tip {
    flex-direction: row;
    align-items: center;
    gap: 8px;
    padding: 6px 10px;
    background: midnightblue;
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
<summary><code>src/main/resources/assets/mymod/ui/themes/wolf-den.css</code></summary>

```css
/*
 * @theme   Wolf den
 * @id      mymod:wolf-den
 * @kind    dark
 * @extends crystalgui:crystal-dark
 */

theme {
    --fg: #f4e9d8;
    --surface-raised: #3d2e20;
    --surface-panel: #2b2118;
    --surface-recessed: #1b140e;
    --hover-bg: #4a3827;
    --border-base: #5c4526;
    --accent: gold;
    --accent-hover: #fff0a8;
    --window-glass-tint: #2b2118e6;
    --tooltip-bg: var(--surface-panel);
    --tooltip-border: var(--border-base);
    --den-new-quest: skyblue;
}
```

</details>

<details>
<summary><code>src/main/resources/assets/mymod/ui/themes/winter-den.css</code></summary>

```css
/*
 * @theme   Winter den
 * @id      mymod:winter-den
 * @kind    dark
 * @extends mymod:wolf-den
 */

theme {
    --fg: #e6f3fb;
    --surface-raised: #213446;
    --surface-panel: #16222e;
    --surface-recessed: #0d151d;
    --hover-bg: #2b4359;
    --border-base: #3a5a75;
    --accent: lightskyblue;
    --accent-hover: white;
    --window-glass-tint: #16222ee6;
    --den-new-quest: orange;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/QuestBoard.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.application.AppContext;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.control.Switch;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.text.UIText;

public final class QuestBoard extends UIElement {

    private final UIElement progress = new UIElement();
    private int accepted = 0;

    public QuestBoard(AppContext app) {
        addClass("board");

        UIText heading = new UIText("Wolf quests");
        heading.setId("heading");

        Switch winter = new Switch();
        winter.onCheckedChanged.connect(on -> app.setTheme(on ? "mymod:winter-den" : "mymod:wolf-den"));
        Tooltip.attach(winter, "Winter colours");

        UIElement top = new UIElement();
        top.addClass("top");
        top.append(heading, winter);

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

        UIText packSize = new UIText("Wolves in your pack: 1");

        Slider wolves = new Slider();
        wolves.setRange(1, 10);
        wolves.setStep(1);
        wolves.attachListener(count -> packSize.setText("Wolves in your pack: " + Math.round(count)));

        UIElement pack = new UIElement();
        pack.addClass("pack");
        pack.append(packSize, wolves);

        append(top, quests, bar, options, pack, new Tip("Come back tomorrow."));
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
            progress.setVariable("--quest-done", accepted * 50 + "%");
        });
        panel.append(title, reward, accept);
        return panel;
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/Tip.java</code></summary>

```java
package com.example.mymod;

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
            StyleSheet sheet = StyleSheetRegistry.of("mymod:tip");
            StyleEngine styles = document().styles();
            styles.addStylesheet(sheet, shadow);                       // when the tip is added to the app
            return () -> styles.removeStylesheet(sheet, shadow);       // when it's removed
        });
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
            .window(w -> w.size(560, 440))
            .theme("mymod:wolf-den")
            .sheet("mymod:quests")        // assets/mymod/ui/styles/quests.css
            .routes(r -> r.page("main", app -> new QuestBoard(app)))
            .start("main")
            .build();

    private QuestBoardApp() {
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/QuestBoardClient.java</code></summary>

```java
package com.example.mymod;

import com.crystalgraphics.lifecycle.CgLifecycleListener;
import com.crystalgui.style.theme.ThemeRegistry;

public final class QuestBoardClient implements CgLifecycleListener {

    @Override
    public void onPreInit() {
        ThemeRegistry.registerTheme("mymod:wolf-den");
        ThemeRegistry.registerTheme("mymod:winter-den");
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
<summary><code>src/main/resources/META-INF/crystalgraphics/listeners</code></summary>

```text
client com.example.mymod.QuestBoardClient
```

</details>

<details>
<summary><code>src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin</code></summary>

```text
com.example.mymod.QuestBoardPlugin
```

</details>

## You can now

- give a stylesheet a scope in Java, or write one in CSS with `@scope`, so it only changes one element and its contents
- work out which rule wins: the one with the most points, then the closest scope, then the last one
- use a shadow tree to keep other rules out of an element
- style only one dropdown or scrollbar

## Next

You've used Java to choose what a stylesheet can change. Java can also change the styles of one element, with no
stylesheet at all. [Use Java to set and read an element's styles](../styling/set-and-read-styles-in-java.md) shows you
how, and when to use CSS instead.
