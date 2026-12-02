---
title: Use the cascade to fix CSS rules that disagree
description: Learn how CrystalGUI chooses between rules that disagree, by adding gold titles, borders and a progress bar to your quest board.
sidebar_position: 4
kind: lesson
---

# Use the cascade to fix CSS rules that disagree

Your quest board has gold buttons now, but the quests' titles are cream, so they don't stand out. Let's make the titles
gold too. That sounds like one small rule, but when you add it, **nothing will change**. Another rule has already
chosen a colour for the titles, and it wins.

When several rules set the same property on the same element, CrystalGUI can only use one of them. **The way it chooses
is called the cascade.** Once you know how it works, you can find out why the wrong rule won, and fix it.

You already know part of it, from the decorator and the front door. In this lesson, you'll learn the rest. By the end,
the titles will be gold, and every panel will have a border that turns green when its quest is accepted. A progress bar
will also fill up as players accept quests.

**Get ready to:**

- count a selector's points, so you know which rule will win before you save
- use the order of your rules to choose a winner when the points are the same
- find out when Java, `!important` or a transition beats your rules
- work out why the wrong rule won, and fix it

---

## What the cascade is

Here are two rules that are already in your `quests.css`:

```css
text {
    color: gold;
}

.panel text {
    color: #f4e9d8;
}
```

The first rule makes all the text gold. The second makes text cream when it's anywhere inside a panel. In
`QuestBoard.java`, this line puts each title directly inside its panel:

```java
panel.append(title, reward, accept);
```

So **both rules choose the titles**. They disagree about `color`, and each title can only be one colour.

It's like the decorator at the front door, with red paint **and** white paint. They need a way to choose one. So does
CrystalGUI, and the cascade is its way. A *cascade* is a waterfall that drops from one ledge to the next. You can
picture a disagreement falling from one question to the next, until a question has a winner. These are the three
questions you know from the Introduction:

1. **Is only one of the rules yours?** If so, yours wins. In the last lesson, your gold buttons beat the built-in
   styles, even when a built-in selector was more specific.
2. **Which selector is more specific?** `.panel text` is more specific than `text`, so the titles are cream.
3. **Which rule comes last?** If the selectors are equally specific, the rule lower down in the file wins.

**CrystalGUI asks these questions separately for each property.** When a rule loses, only its value for that property
isn't used. Its other properties still work, unless another rule beats them too.

That's enough for a small stylesheet. But *more specific* can be hard to judge in a long selector, and styles don't only
come from rules. You'll deal with both in three sections. Each section ends with something that works, so you can stop
there and come back later:

1. [Count a selector's points](#count-a-selectors-points)
2. [Choose a winner when the points are the same](#choose-a-winner-when-the-points-are-the-same)
3. [Use styles that don't come from your rules](#use-styles-that-dont-come-from-your-rules)

When you need to look something up later, go to [The whole cascade](#the-whole-cascade), [Points for any
selector](#points-for-any-selector) or [When the wrong rule wins](#when-the-wrong-rule-wins). They're near the end of
the lesson.

---

## What you need

- **The finished quest board from [the last lesson](03-change-the-built-in-styles.md),** open in the game. If yours is
  different, copy [its finished files](03-change-the-built-in-styles.md#the-finished-files), then restart the game.
- **`src/main/resources/assets/mymod/ui/styles/quests.css`,** open in your editor. When a step asks you to guess, wait
  until you've guessed before you save. Save all your other changes straight away.

---

## Count a selector's points

Let's find out why the titles won't turn gold. Then you'll learn to work out which rule wins by counting.

### 1. See a rule lose

The titles should be gold, so let's write a rule that says so. **It won't work yet**, and you'll fix it in the next
step. Add it at the end of `quests.css`, but don't save the file:

```css
.title {
    color: gold;
}
```

This says ***"Find every element with the class title, and make its text gold."*** It's the last rule in the file, and
both titles have the class `title`. **So why won't it work?** Look for another rule that sets a colour for the titles.
Make your guess, then save.

**You should see:** nothing changes. Both titles are still cream. That's right, because `.panel text` beats your new
rule.

**If you don't:** if the titles turned gold, check that the `.panel text` rule is still in `quests.css`.

Both rules are yours, so the first question doesn't have a winner. The second one does: `.panel text` is more specific
than `.title`. The third question is never asked, so it doesn't matter that your new rule comes last.

But why is `.panel text` more specific? You know that a class is more specific than a type. `.title` has a class, and
`text` is only a type. **What matters is the whole selector.** `.panel text` has a class **and** a type, so it's more
specific than one class.

### 2. Count the points

It's hard to see which selector is more specific when they're long. CrystalGUI works it out by giving each selector
**points**. The one with more points is more specific:

| In the selector | How many points |
|---|---|
| an id, such as `#heading` | 100 |
| a class or a state, such as `.title` or `:hover` | 10 |
| a type or a part, such as `text` or `::part(label)` | 1 |
| `*` | 0 |
| a space or `>` | 0 |

**Add up the points for everything in the selector**, including the containers at the start:

| Selector | Its points | Total |
|---|---|---|
| `.title` | 10 for `.title` | **10** |
| `.panel text` | 10 for `.panel`, and 1 for `text` | **11** |

11 is more than 10, so `.panel text` wins. Your rule needs more than 11 points.

In Java, `panel.append(title, reward, accept)` puts each title inside its panel. **So you can add the panel's class to
your selector, and it'll still choose the same two titles.** In the rule you added, change `.title` to `.panel .title`:

```css
.panel .title {
    color: gold;
}
```

It now has 10 points for `.panel` and 10 for `.title`. **That's 20**, so it beats `.panel text`.

**You should see:** both titles turn gold. In *Feed the wolves*, the reward's text is still cream, because your new rule
doesn't choose it.

**If you don't:** check that both names start with a dot, with a space between them. `.panel.title`, with no space,
chooses one element with both classes, and no element has both.

The proper name for a selector's points is its **specificity**. You'll see that name in other guides and tools, and it
means the same.

Now try a longer one. In the selectors lesson, `.panel.new > .reward text` made the new quest's reward gold. **How many
points does it have?** There are three classes and a type, so it's 10 + 10 + 10 + 1, which is **31**. That's how it
beats `.panel text`.

You found out why a rule lost, and fixed it by counting.

### 3. See points beat the order

*Find the lost wolf* has a gold border because it's new, but *Feed the wolves* doesn't have a border at all. Let's give
every panel a dark brown one. Add this rule below all the others in `quests.css`, but don't save it yet:

```css
.panel {
    border: 2px solid #5c4526;
}
```

This chooses both panels. Further up the file, `.panel.new` gives *Find the lost wolf* a gold border, so these two rules
disagree. Your new rule comes last. **Will that panel's border be gold or dark brown?** Count the points, make your
guess, then save.

**You should see:** *Feed the wolves* gets a dark brown border. *Find the lost wolf* keeps its gold one.

**If you don't:** if *Feed the wolves* doesn't have a border, check the spaces in `2px solid #5c4526`.

`.panel` has 10 points. `.panel.new` has two classes, so it has 20 points, and wins. **CrystalGUI only looks at the
order when the points are the same.** A rule with fewer points can't win by coming last.

You can now use counting to work out which rule wins before you save.

---

## Choose a winner when the points are the same

What if neither selector has more points? Then the order decides. That's useful when an element changes, because you can
choose which rule should win.

### 4. Let the last rule win

When a player accepts *Find the lost wolf*, its panel turns green, but the border stays gold. It still looks like a new
quest. Let's make the border green too.

Find the `.panel.accepted` rule in `quests.css`, and add `border-color` below its `background`:

```css
.panel.accepted {
    background: darkolivegreen;
    border-color: yellowgreen;
}
```

`border-color` only changes the border's colour. It doesn't change how thick the border is.

Once *Find the lost wolf* is accepted, its panel has **three** classes: `panel`, `new` and `accepted`. `.panel.new`
makes its border gold, and `.panel.accepted` makes its border green. **How many points does each selector have? And
which rule is lower down in the file?** Guess the colour of the border, then save. Now press **Accept** on *Find the
lost wolf*.

**You should see:** its background turns dark olive green, and its border turns yellow-green.

**If you don't:** if the border stays gold, check that `.panel.accepted` is below `.panel.new` in the file.

Each selector has two classes, so **both have 20 points**. That's a tie, so CrystalGUI asks the third question: which
rule comes last? `.panel.accepted` is lower down, so its yellow-green wins.

Let's check. Leave the window open, so the quest stays accepted. Move the whole `.panel.accepted` rule **above** the
`.panel.new` rule, and save. The border turns gold again, but **the background is still green**. The two rules only
disagree about the border's colour, because `.panel.new` doesn't set a background. The other rule that does is `.panel`,
and `.panel.accepted` has more points. Remember, CrystalGUI chooses separately for each property.

**Put the `.panel.accepted` rule back where it was, and save again.** The border turns yellow-green again.

### 5. Put the lines in the right order

A new quest could stand out even more. Let's make the left side of its border thicker, like a coloured strip along the
edge of the panel. In the `.panel.new` rule, add `border-left-width` below `border`:

```css
.panel.new {
    border: 2px solid gold;
    border-left-width: 8px;
}
```

`border-left-width` sets how thick the border is on the left. But `border` sets how thick it is on **all four** sides,
including the left. So these two lines disagree, and **they're in the same rule**. The points can't decide, because it's
one selector. The order decides instead: **the lower line wins.**

**You should see:** the border on the left of *Find the lost wolf* is now four times as thick. Its other three sides are
the same as before. If the quest is accepted, all four sides are still yellow-green.

**If you don't:** check that `border-left-width` is below `border`, and that its value is `8px`.

**What do you think will happen if you put `border-left-width` above `border`?** Move it, then save. All four sides are
`2px` again, because `border` now comes last. Put `border-left-width` back below `border`, and save again.

`border` is a **shorthand**, which is one property that sets several others. **Put a shorthand first, then put the
exceptions below it.** [Shorthands: set several properties at once](../reference/shorthands.md) lists what each one
sets.

**The same can happen when a shorthand is in a different rule.** For example, suppose you put `border-left-width: 8px`
in the `.panel` rule instead. *Feed the wolves* would have a thick left side, but *Find the lost wolf* wouldn't.
`.panel.new` has more points, and its `border` sets all four sides.

#### When an app has several stylesheets

Your quest board has one stylesheet, but an app can have more. For example, this would put rules that several apps share
in their own stylesheet, `shared.css`. You don't need to change your board:

```java
            .sheet("mymod:shared", "mymod:quests")        // shared.css, then quests.css
```

**CrystalGUI compares the rules in all of them together.** It still checks the points first. If they're the same, the
rule in the last stylesheet wins, and here that's `quests.css`:

| In `shared.css` | In `quests.css` | Which rule wins |
|---|---|---|
| `.panel { gap: 20px; }`, with 10 points | `.panel { gap: 12px; }`, with 10 points | the one in `quests.css`. The points are the same, and it's in the last stylesheet |
| `.panel.new { gap: 20px; }`, with 20 points | `.panel { gap: 12px; }`, with 10 points | on a new quest's panel, the one in `shared.css`, because it has more points. The other panel only has the one in `quests.css` |

[Add a stylesheet and see changes live](01-add-a-stylesheet.md#use-more-than-one-stylesheet) shows how to add more than
one.

If you can count the points and check the order, you can work out which of your own rules will win.

---

## Use styles that don't come from your rules

Not every style comes from a rule. Java can set some too, and a transition changes a value little by little. You'll use
both to make a progress bar, and see what `!important` does.

### 6. Let Java set a width

Players can't see how many quests they've accepted without checking each panel. A progress bar would show them. CSS can
choose its colours, but only Java knows how many quests have been accepted. **So Java will set how wide the gold part
is.**

Make these four changes in `QuestBoard.java`. First, add these lines at the top of the Java class, above
`public QuestBoard() {`:

```java
    private final UIElement progress = new UIElement();
    private int accepted = 0;

```

- **`progress`** is the gold part of the bar. It's here, not in the constructor, so that the code for the **Accept**
  buttons can use it too.
- **`accepted`** counts the quests that have been accepted. It starts at `0`.

Second, find this line in the constructor:

```java
        append(heading, quests, new UIText("Come back tomorrow."));
```

Replace it with these lines:

```java
        progress.addClass("progress");

        UIElement bar = new UIElement();
        bar.addClass("bar");
        bar.append(progress);

        append(heading, quests, bar, new UIText("Come back tomorrow."));
```

`bar` is the whole bar, and `progress` is directly inside it. The last line puts the bar between the quests and *Come
back tomorrow.*

Third, find this line:

```java
    private static UIElement questPanel(String quest, UIText amount) {
```

Delete the word `static`:

```java
    private UIElement questPanel(String quest, UIText amount) {
```

A `static` method can't use `progress` and `accepted`, because they belong to one board. Without `static`,
`questPanel(...)` can use them.

Fourth, find this line in `questPanel(...)`:

```java
            accept.setEnabled(false);
```

Add these two lines below it:

```java
            accepted++;
            progress.layout(l -> l.widthPercent(accepted * 50));
```

- **`accepted++`** adds 1 to the number of accepted quests.
- **`progress.layout(l -> l.widthPercent(accepted * 50))`** sets the gold part's width in Java. With one accepted quest,
  that's `50%` of the bar, and with two, it's `100%`. `layout(...)` is for styles such as width, height and padding,
  and `l` is what you use to set them.

Now add these two rules at the end of `quests.css`:

```css
.bar {
    height: 10px;
    background: #1b140e;
}

.progress {
    width: 0%;
    height: 100%;
    background: gold;
}
```

The bar is dark. At first, its gold part is `0%` wide, so you can't see it. When a player accepts a quest, `.progress`
still says `width: 0%`, but Java says `50%`. **Which width will CrystalGUI use?** Make your guess, then save both files
and restart the game. Open **Quest board**, and press **Accept** on one of the quests.

**You should see:** an empty dark bar between the quests and *Come back tomorrow.* When you accept a quest, the left
half of the bar turns gold straight away. When you accept the other one, the whole bar is gold.

**If you don't:**

- **You can't see the bar at all:** check that the last line you added in the constructor has `bar` in its
  `append(...)`, and that `.bar` has a `height`.
- **The bar stays empty:** check that `progress.addClass("progress")` is in the constructor, and that both new lines are
  below `accept.setEnabled(false)`. Then restart the game.

**Java's width won, even though your rule has points.** Would a rule with more points beat it? Try it with at least one
quest accepted. Put this rule last in `quests.css`, and save:

```css
.board .bar .progress {
    width: 10%;
}
```

It has 30 points, but the gold part doesn't change. **A normal rule can't beat a style set in Java, however many points
it has.** Delete that rule, and save again.

Think of the house again. Java is the builder. Normally, the builder leaves sizes and colours to the decorator. But
suppose they build a bookcase into the wall, with a fixed width. Nothing on the decorator's list, or on yours, can
change that width.

**So only use Java for styles that Java has to work out, such as this width.** Leave all the others to CSS. For example,
if Java set a button's background, your `button:hover` rule couldn't change it any more. [Use Java to set and read an
element's styles](../styling/set-and-read-styles-in-java.md) shows the other styles you can set in Java.

### 7. See what `!important` does

There **is** a way for a rule to beat Java: `!important`. Let's see why you need to be careful with it. This is only a
test, and you'll undo it at the end of this step. Make sure you've accepted **only one** quest. If you've accepted both,
close the board's window and open it again to start over, then accept one.

In the `.progress` rule, change `width: 0%;` to `width: 100% !important;`:

```css
.progress {
    width: 100% !important;
    height: 100%;
    background: gold;
}
```

`!important` goes after the value, before the semicolon. It only works on that one line, so it doesn't change `height`
or `background`. It's like adding ***"whatever happens"*** to a line on your list. Java says the width is `50%`. **How
much of the bar will be gold?** Make your guess, then save.

**You should see:** the whole bar is gold, even though you've only accepted one quest.

**If you don't:** check the exclamation mark, and make sure `!important` is before the semicolon.

`!important` **beats a style set in Java, and every rule without `!important`**. But now the bar is wrong. It'll be
completely gold even when no quests have been accepted. Java can't change the width any more, and neither can a normal
rule, however many points it has.

If two rules use `!important` for the same property, CrystalGUI compares their points, then their order, as usual. So if
you use it to beat one of your own rules, the next rule may need `!important` too. **Try more points or a different
order first.** Only use `!important` if you need to beat a style that's set in Java, and you can't change that Java.

Change the line back to `width: 0%;`, and save. Half of the bar is gold again, so Java's width is back.

### 8. Fill the bar smoothly

The gold part jumps to its new width all at once. Let's make it grow smoothly instead, as you did with the colours in
[Bring the quest panel to life](../introduction/8-bring-the-quest-panel-to-life.md#2-make-the-change-smooth). Make
`transition` the last line in the `.progress` rule:

```css
.progress {
    width: 0%;
    height: 100%;
    background: gold;
    transition: width 0.5s ease-out;
}
```

It says ***"When the width changes, change it gradually. Take half a second, and slow down at the end."*** Save the
file, then close the board's window and open it again to start over. Accept a quest, and watch the bar.

**You should see:** the gold part grows smoothly from nothing to half of the bar. When you accept the other quest, it
grows to fill the bar.

**If you don't:**

- **The gold part still jumps straight away:** check the spelling of `width` in the `transition`. The log won't mention
  a mistake there.
- **Nothing happens at first, then the gold part jumps:** check for the `%` in `width: 0%`. Java sets the width with a
  percentage, and the change is only smooth if both widths use the same unit.

Which style sets the width while the bar is growing? It's between your rule's `0%` and Java's `50%`, so it can't be
either of those. **The transition sets it.** While a transition is running, its value beats every other style, even one
with `!important`. Otherwise, the bar would jump straight to its new width. When the transition ends, the usual winner
takes over again. Here, that's Java's `50%`.

Your board now shows players how far they've got, and you know why each of its styles wins!

---

## The whole cascade

You don't have to read this section now. It has everything CrystalGUI compares when several styles set the same property
on the same element. **It asks these questions in order, and stops at the first one with a winner:**

| | Question | What wins |
|---|---|---|
| **1** | Where does the style come from? | the one that's highest in the next table |
| **2** | Does one rule reach the element from another tree, with [`::part()`](07-style-element-parts-with-part.md), or with [`::slotted()` or `:host`](08-style-one-element-and-its-contents-with-scoped-styles.md)? | the rule from further out, such as an app's `::part()` rule. If both use `!important`, the one from further in wins instead |
| **3** | How many points does its selector have? | the one with the most |
| **4** | Are the rules in [scoped styles](08-style-one-element-and-its-contents-with-scoped-styles.md), which only change part of an app? | the rule whose scope starts closest to the element. A rule in a scope beats one that isn't in a scope |
| **5** | Are the rules in different stylesheets? | the one in the last stylesheet |
| **6** | Are they different rules in the same stylesheet? | the one lower down in the file |
| **7** | Are they different lines in the same rule? | the lower line |

For the first question, a style can come from any of these places. **Each one beats all the ones below it:**

| Where a style can come from | An example |
|---|---|
| a transition, while it's running | the bar's width, while the bar grows |
| a rule with `!important` | `width: 100% !important;` |
| your Java | `progress.layout(l -> l.widthPercent(50));` |
| your stylesheets, any [optional stylesheets](03-change-the-built-in-styles.md#optional-stylesheets) you add, such as Ore, and any rules in the [theme](10-make-and-use-themes-with-global-variables.md) | `.progress { width: 0%; }` |
| the [built-in styles](03-change-the-built-in-styles.md) | `button { min-height: 28px; }` |
| the default styles that some of CrystalGUI's elements set in their own Java | a `Slider` sets some of its own layout in its constructor |

- **A theme's rules count as if they were in the first stylesheet.** One of your own rules wins if it has the same
  number of points or more.
- **A line that uses a [CSS variable](09-reuse-colours-and-sizes-with-variables.md), with `var()`, can win even if the
  variable has no value.** Then the element doesn't use the line that came second. If the property is inherited, it
  inherits a value. Otherwise, it uses the property's default value. A fallback, which is a value you write after a
  comma, as in `var(--gold, #d9a93f)`, prevents this.

**A style that Java sets counts as coming from the element's own tree,** for question 2. So when one of CrystalGUI's
elements sets a style as important in its own Java, an app's `::part()` rule can't beat it, even with `!important`.

**These styles are all set on the element itself.** If none of them sets a property, the element might **inherit** its
value from its container instead. [The next lesson](05-pass-styles-down-with-inheritance.md) is all about that.

---

## Points for any selector

Use these examples to count the points in your own selectors:

| Selector | How to count it | Points |
|---|---|---|
| `*` | | 0 |
| `text` | 1 type | 1 |
| `button::part(label)` | 1 type and 1 part | 2 |
| `.title` | 1 class | 10 |
| `.reward *` | 1 class. The space and `*` are both 0 | 10 |
| `button:hover` | 1 type and 1 state | 11 |
| `.panel text` and `.panel > text` | 1 class and 1 type. A space and `>` are both 0 | 11 |
| `.panel.new` | 2 classes | 20 |
| `.panel:not(.new)` | 2 classes. `:not()` counts what's in its brackets | 20 |
| `.panel.new :where(.title, .amount)` | 2 classes. `:where()` always counts 0 | 20 |
| `.panel:hover .title` | 2 classes and 1 state | 30 |
| `.panel:has(.amount.new)` | 3 classes. `:has()` counts what's in its brackets | 30 |
| `.panel.new > .reward text` | 3 classes and 1 type | 31 |
| `#heading` | 1 id | 100 |
| `:is(.title, #heading)` | 1 id. `:is()` counts the selector in its brackets with the most points | 100 |
| `text#heading` | 1 type and 1 id | 101 |
| `#quests .title` | 1 id and 1 class | 110 |
| `#quests > :first-child` | 1 id and 1 class. `:first-child` counts like a class | 110 |

- **Count each selector in a comma list separately.** In `#heading, .title`, the rule has 100 points when it chooses the
  heading, and 10 when it chooses a title.
- **`::highlight()`** is worth 1, like a part. [Use ::highlight() to style some of the words in a
  text](../styling/style-some-words-with-highlight.md) explains what it does.
- **`:first-child`, `:nth-child()` and the other selectors that count an element's order** are worth 10, like a class.
  So are `:empty` and `:state()`. `:nth-child(2 of .new)` also adds the points of what comes after `of`.
- **`:is()`, `:not()` and `:has()` count the selector in their brackets with the most points.** `:where()` counts 0, so
  it never makes a rule harder to beat.
- **An id beats any number of classes, and a class beats any number of types.** CrystalGUI keeps the ids, the classes
  and the types as three separate counts. It compares the ids first, then the classes, then the types. So 100, 10 and
  1 give the right answer while a selector has fewer than ten of each. Eleven classes add up to 110, but they still
  lose to one id.

---

## When the wrong rule wins

If a change doesn't show up, check these in order. Stop when you find the problem:

| Check | What to look for | How to fix it |
|---|---|---|
| **1. Did CrystalGUI use your line?** | Look in the game's log for a message about your stylesheet. [Round the panel, and learn what to check](../introduction/9-finish-the-quest-panel.md#1-round-the-panel-and-learn-what-to-check) explains the messages | fix the mistake, then save |
| **2. Does your selector choose the element?** | Put your selector in [the test rule](02-choose-elements-with-selectors.md#1-test-any-selector), and look for the red lines | change the selector until it chooses the right element |
| **3. Does Java set the property?** | Look for `layout(...)`, `generalStyle(...)` or `style(...)` in your Java | remove it from the Java. If you can't, use `!important` |
| **4. Does another line use `!important`?** | Search your stylesheets for `!important` | remove it. If you can't, use `!important` in your own line, then do checks 5 and 6 |
| **5. Does another rule have more points?** | Find every rule that chooses this element and sets this property. Remember shorthands, such as `border`. Count the points for each one | give your rule at least as many points, as shown below |
| **6. Do the rules have the same points?** | Check their order | move your rule below the other one, or put its stylesheet last |
| **7. Does another line in your rule set the property?** | Look for the same property or a shorthand further down the rule | move your line below it |

**There are several ways to give your rule more points, without changing which elements it chooses:**

| To add | Use | An example |
|---|---|---|
| 1 point | the element's type | `text.title` instead of `.title` |
| 10 points | another class that all those elements have | `.panel.accepted` instead of `.accepted`, because only panels have the class `accepted` |
| 10 points | the class of a container that all those elements are inside | `.panel .title` instead of `.title` |
| 100 points | the element's id, or the id of a container that all those elements are inside | `#quests .title` instead of `.title`. **Try the others first.** After this, another rule needs at least 100 points to change the same property |

Each of these only works if it's true for **every** element you want to change. For example, `text.title` only chooses
titles that are text.

---

## Try it yourself

1. **How many points do these selectors have?** Write down your answers before you check them:
   - `.reward > .amount`
   - `.panel:hover text`
   - `#quests .panel.new button:hover`
2. Make the *Find the lost wolf* title light blue, but keep *Feed the wolves* gold. Put your rule at the end of
   `quests.css`. **Don't use `!important`, and don't change any Java.**
3. Suppose you add this rule at the end of `quests.css`. `tomato` is a bright red. **What colour will a button be when
   the mouse isn't over it, while you point at it, and after its quest is accepted?** Count the points and check the
   order. Make your guesses, then add the rule and see if you're right:

```css
.panel button {
    background: tomato;
}
```

<details>
<summary>Answer</summary>

**1.** Here's how to count each one:

| Selector | How to count it | Points |
|---|---|---|
| `.reward > .amount` | 2 classes. `>` is 0 | **20** |
| `.panel:hover text` | 1 class, 1 state and 1 type | **21** |
| `#quests .panel.new button:hover` | 1 id, 2 classes, 1 type and 1 state | **131** |

**2.** Only the *Find the lost wolf* panel has the class `new`, so put `.panel.new` in front of `.title`:

```css
.panel.new .title {
    color: lightblue;
}
```

It has three classes, so it has 30 points, and beats the 20 points in `.panel .title`. You could use `.new .title`
instead. It only has 20 points, so it's a tie, but it wins because it's lower down in the file.

**3.** It's **red all three times**. `.panel button` has one class and one type, so it has 11 points. `button:hover`,
`button:active` and `button:disabled` each have one type and one state, so they have 11 points too. It's a tie each
time, and `.panel button` comes last, so it always wins. After a quest is accepted, the word on its button still turns
light brown. That comes from the `color` in `button:disabled`, and `.panel button` doesn't set `color`.

To keep the button's other colours, move the rule **above** `button:hover`. Then the buttons are red until you point at
them, press them or accept their quest:

```css
.panel button {
    background: tomato;
}

button:hover {
    background: #f0c865;
}
```

`.panel button` still beats `button`, which only has 1 point. But now the rules with states are lower down, so they win
those ties.

**You should see:** a light blue *Find the lost wolf* title. When the new rule is at the end of the file, the buttons
are always red. When you move it above `button:hover`, each button is only red when you aren't pointing at it or
pressing it, and its quest hasn't been accepted.

**If you don't:** for part 2, check that there's no space in `.panel.new`, but there is one before `.title`. For part 3,
check that each rule is in the right position in the file.

Before you start the next lesson, delete the rules for parts 2 and 3. Then your board will match the finished files
below.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. This lesson changed `quests.css` and
`QuestBoard.java`. The other files are the same as in the last lesson.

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
    border-left-width: 8px;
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

.panel.accepted {
    background: darkolivegreen;
    border-color: yellowgreen;
}

button {
    padding-left: 16px;
    padding-right: 16px;
    background: #d9a93f;
    color: #2b1d0c;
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
    background: #1b140e;
}

.progress {
    width: 0%;
    height: 100%;
    background: gold;
    transition: width 0.5s ease-out;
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

        append(heading, quests, bar, new UIText("Come back tomorrow."));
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

## You can now

- count the points in any selector, and work out which of your rules will win
- choose the winner of a tie by changing the order of your rules, lines or stylesheets
- say when Java, `!important` or a transition beats your rules
- find out why the wrong rule won, and fix it

---

## Next

The cascade chooses between styles that are set on the **same element**. But look at the word *Accept*. It's dark brown,
and none of your rules choose it. Next, [Use inheritance to pass styles from a container to its
contents](05-pass-styles-down-with-inheritance.md) shows where its colour comes from, and how one rule can style a whole
group of elements.
