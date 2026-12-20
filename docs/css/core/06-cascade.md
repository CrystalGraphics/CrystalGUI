---
title: "The cascade: decide which rule wins"
description: Learn how CrystalGUI chooses between rules that disagree, by adding gold titles, borders and a progress bar to your quest board.
sidebar_position: 7
kind: lesson
---

# The cascade: decide which rule wins

<!-- remake: python tools/studio/studio.py take css/core/06-cascade -->

The text in each panel of the [starter quest board](00-starter-quest-board.md) has four colours: a gold title,
cream details, a light brown *Reward* and a green *Emeralds*. Let's make the panels calmer, with all of their text
cream, except the titles, which stay gold. That sounds like one small rule, but when you add it, **the titles will turn
cream too**. Your new rule will beat a rule you didn't expect it to.

When several rules set the same property on the same element, CrystalGUI can only use one of them. **The way it chooses
is called the cascade.** Once you know how it works, you can work out which rule will win, and fix it when the wrong one
does.

You already know part of it, from the decorator and the front door. In this lesson, you'll learn the rest. By the end,
the titles will be gold again, a panel's border will light up when you point at it, and an accepted quest's panel will
turn green, with a thick strip down its left side. You'll also see why the progress bar's width comes from Java, not
from your CSS. Here's the board at the end of the lesson, after a player has accepted *Feed the wolves*:

<img src="../../../images/css/core/06-cascade/finished.webp" alt="The starter quest board at the end of the lesson. The titles are gold, and the rest of the text in the panels is cream. The emeralds have green frames. Feed the wolves has been accepted, so its panel is dark olive green, with a yellow-green border and a thick strip down its left side. The count says 1 of 2, and the progress bar is half full" width="636">

**Get ready to:**

- count a selector's points, so you know which rule will win before you save
- use the order of your rules to choose a winner when the points are the same
- find out when Java, `!important` or a transition beats your rules
- make a stylesheet you didn't write give way to yours, with `@layer`
- work out why the wrong rule won, and fix it

---

## Where you'd use it

Wherever two rules want the same thing, which is all the time. One rule says how something usually looks, and another says when
it's different. In each of these, **the second rule has to win**:

<p><img src="../../../images/css/core/06-cascade/make.webp" alt="Four small game UIs. A sword with a gold price beside a shield with a red sale price. An inventory where the selected slot is white even though it is rare. Two health bars, green and red. Two buttons, gold and a dull grey one that says Sold out" width="880"></p>

- **A sale beats the usual price:** prices are gold, except in a sale.
- **Selected beats rare:** two of these are rare. The one you've picked has to look picked.
- **Danger beats healthy:** a health bar is green until it's low.
- **Sold out beats gold:** a button you can't press shouldn't look like one you can.

<details>
<summary>The CSS for these</summary>

**A sale beats the usual price**

```css
.row { flex-direction: row; gap: 14px; }
.c {
    width: 108px; height: 140px;
    align-items: center; justify-content: center; gap: 6px;
    border-radius: 16px; background: #1d2431;
}
.icon { font-size: 54px; }
.price {
    color: #ffd257;
    font-size: 26px; font-weight: bold;
}
.sale .price { color: #ff6b5e; font-size: 32px; }
```

**Selected beats rare**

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
.s.on { border-color: white; background: #56657f; }
```

**Danger beats healthy**

```css
.col { width: 210px; gap: 8px; }
.hp {
    height: 26px;
    padding: 4px; margin-bottom: 8px;
    border-radius: 13px; background: #141a26;
}
.fill {
    width: 160px; height: 18px;
    border-radius: 9px; background: #54b87a;
}
.low .fill { width: 36px; background: #e05252; }
```

**Sold out beats gold**

```css
.col { gap: 18px; }
.b {
    width: 170px; height: 52px;
    align-items: center; justify-content: center;
    border-radius: 14px; background: #d9a93f;
}
.b text {
    color: #2b1d0c;
    font-size: 22px; font-weight: bold;
}
.b.out { background: #3b4250; }
.b.out text { color: #8b94a3; }
```

</details>

---

## What the cascade is

Here's the starter's rule for the titles, and the rule you'll add in step 1 to make the text in the panels cream:

```css
.title {
    color: #ffd257;
}

.panel text {
    color: #f4e9d8;
}
```

The first rule makes the titles gold. The second makes text cream when it's anywhere inside a panel. In
`QuestPage.java`, this line puts each title directly inside its panel:

```java
panel.append(title, details, bottom);
```

So **both rules choose the titles**. They disagree about `color`, and each title can only be one colour.

It's like the decorator at the front door, with red paint **and** white paint. They need a way to choose one. So does
CrystalGUI, and the cascade is its way. A *cascade* is a waterfall that drops from one ledge to the next. You can
picture a disagreement falling from one question to the next, until a question has a winner. These are the three
questions you know from the Introduction:

1. **Is only one of the rules yours?** If so, yours wins. In [Lesson 5, Built-in styles: change how elements look by default](05-built-in-styles.md), the starter's gold `.accept` rule beats the built-in rule for disabled
   buttons, even though the built-in selector is more specific.
2. **Which selector is more specific?** `.panel text` is more specific than `.title`, so the titles will be cream.
3. **Which rule comes last?** If the selectors are equally specific, the rule lower down in the file wins.

**CrystalGUI asks these questions separately for each property.** When a rule loses, only its value for that property
isn't used. Its other properties still work, unless another rule beats them too. The titles will stay big and bold,
because `.panel text` doesn't set `font-size` or `font-weight`.

That's enough for a small stylesheet. But *more specific* can be hard to judge in a long selector, and styles don't only
come from rules. You'll deal with both in four sections. Each section ends with something that works, so you can stop
there and come back later:

1. [Count a selector's points](#count-a-selectors-points)
2. [Choose a winner when the points are the same](#choose-a-winner-when-the-points-are-the-same)
3. [Use styles that don't come from your rules](#use-styles-that-dont-come-from-your-rules)
4. [Beat rules you didn't write](#beat-rules-you-didnt-write)

When you need to look something up later, go to [The whole cascade](#the-whole-cascade), [Points for any
selector](#points-for-any-selector) or [When the wrong rule wins](#when-the-wrong-rule-wins). They're near the end of
the lesson.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** You'll use classes, states such as
  `:hover`, and transitions.
- **A fresh copy of [the starter quest board](00-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. When a step asks you to guess,
  wait until you've guessed before you save. Save all your other changes straight away.

---

## Count a selector's points

Let's find out why the titles lose their gold. Then you'll learn to work out which rule wins by counting.

### 1. See a rule win where you didn't expect it

Let's make all the text in the panels cream. Add this rule at the end of `quest.css`, but don't save the file:

```css
.panel text {
    color: #f4e9d8;
}
```

This says ***"Find every text element anywhere inside a panel, and make it cream."*** That's the titles, the details,
*Reward* and *Emeralds*. The starter's `.title` rule makes the titles gold, further up the file. **Will the titles stay
gold, or turn cream?** Make your guess, then save.

**You should see:** *Reward* and *Emeralds* turn cream, as we wanted. But **both titles turn cream too**. They're still
big and bold:

<img src="../../../images/css/core/06-cascade/step-1.webp" alt="The board after step 1. All the text in both panels is cream, including the titles, which are still big and bold" width="636">

**If you don't:** if nothing changes, check that there's a space between `.panel` and `text`. `.paneltext` is one class,
and no element has it.

Both rules are yours, so the first question doesn't have a winner. The second one does: `.panel text` is more specific
than `.title`. The third question is never asked, so it doesn't matter which rule comes last.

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

11 is more than 10, so `.panel text` wins. The titles' rule needs more than 11 points.

In Java, `panel.append(title, details, bottom)` puts each title inside its panel. **So you can add the panel's class to
the titles' selector, and it'll still choose the same two titles.** Near the top of `quest.css`, find the `.title` rule.
Change its selector to `.panel .title`, and leave the rest of the rule as it is:

```css
.panel .title {
    color: #ffd257;
    font-size: 22px;
    font-weight: bold;
}
```

It now has 10 points for `.panel` and 10 for `.title`. **That's 20**, so it beats `.panel text`.

**You should see:** both titles turn gold again. The details, *Reward* and *Emeralds* stay cream:

<img src="../../../images/css/core/06-cascade/step-2.webp" alt="The board after step 2. The titles are gold again, and the details, Reward and Emeralds are cream" width="636">

**If you don't:** check that both names start with a dot, with a space between them. `.panel.title`, with no space,
chooses one element with both classes, and no element has both.

The proper name for a selector's points is its **specificity**. You'll see that name in other guides and tools, and it
means the same.

Now try a longer one. The starter has a rule for `.bottom:hover .item`, which lights up a quest's emeralds while you
point at its bottom row. **How many points does it have?** There are two classes and a state, so it's 10 + 10 + 10,
which is **30**.

You found out why a rule won, and fixed it by counting.

### 3. See points beat the order

The frame around each quest's emeralds is gold, like the panels. Let's make it green, to match the word *Emeralds*.
Add this rule below all the others in `quest.css`, but don't save it yet:

```css
.bottom .item {
    border-color: #7be08a;
}
```

`border-color` only changes the border's colour. It doesn't change how thick the border is. This rule has two classes,
so it has 20 points, and beats the starter's `.item` rule, which has 10.

But further up the file, `.bottom:hover .item` makes the frame light gold while you point at the bottom row. Your new
rule comes last. **While you point at a bottom row, will its frame be green or light gold?** Count the points, make your
guess, then save and point at one.

**You should see:** both frames turn green. While you point at a bottom row, its frame is light gold again, and the
emeralds' background gets lighter. Here's one bottom row up close, first as it is, then while you point at it:

<img src="../../../images/css/core/06-cascade/step-3.webp" alt="One bottom row up close, twice. As it is, the emeralds' frame is green. With the mouse over the row, the frame is light gold and the emeralds' background is lighter" width="880">

**If you don't:** if the frames don't turn green, check the space between `.bottom` and `.item`.

`.bottom .item` has 20 points. `.bottom:hover .item` has 30, and wins. **CrystalGUI only looks at the order when the
points are the same.** A rule with fewer points can't win by coming last.

You can now use counting to work out which rule wins before you save.

---

## Choose a winner when the points are the same

What if neither selector has more points? Then the order decides. That's useful when an element changes, because you can
choose which rule should win.

### 4. Let the last rule win

The panels don't change when you point at them, and nothing shows which quests a player has accepted. Let's fix both.
Add these two rules at the end of `quest.css`:

```css
.panel:hover {
    border-color: #ffe08a;
}

.panel.accepted {
    background: darkolivegreen;
    border-color: yellowgreen;
}
```

The first rule makes a panel's border light gold while you point at it. The second gives an accepted quest's panel a
dark olive green background and a yellow-green border. Pressing **Accept** gives that panel the class `accepted`, from
this line in `QuestPage.java`:

```java
            panel.addClass("accepted");
```

Once *Feed the wolves* is accepted, while you point at its panel, both rules choose it, and they disagree about the
border's colour. **How many points does each selector have? And which rule is lower down in the file?** Guess the
colour of the border, then save. Press **Accept** on *Feed the wolves*, and keep pointing at its panel.

**You should see:** when you point at *Find the lost wolf*, its border turns light gold. *Feed the wolves* turns dark
olive green when you accept it, and its border is yellow-green, even while you point at it:

<img src="../../../images/css/core/06-cascade/step-4.webp" alt="The board after accepting Feed the wolves, with the mouse over its panel. The panel is dark olive green, and its border is yellow-green. The count says 1 of 2" width="636">

**If you don't:** if the accepted panel's border is light gold while you point at it, check that `.panel.accepted` is
below `.panel:hover` in the file.

`.panel:hover` has a class and a state, and `.panel.accepted` has two classes, so **both have 20 points**. That's a tie,
so CrystalGUI asks the third question: which rule comes last? `.panel.accepted` is lower down, so its yellow-green wins.

Let's check. Leave the window open, so the quest stays accepted. Move the whole `.panel.accepted` rule **above** the
`.panel:hover` rule, and save. While you point at *Feed the wolves*, its border is light gold now, but **the background
is still green**. The two rules only disagree about the border's colour, because `.panel:hover` doesn't set a
background. The other rule that does is `.panel`, and `.panel.accepted` has more points. Remember, CrystalGUI chooses
separately for each property.

Here's the accepted panel up close while you point at it. On the left, `.panel.accepted` comes last. On the right, it
comes first:

<img src="../../../images/css/core/06-cascade/step-4-order.webp" alt="The accepted Feed the wolves panel with the mouse over it, twice. With .panel.accepted last, its border is yellow-green. With .panel.accepted first, its border is light gold, but its background is still olive green" width="880">

**Put the `.panel.accepted` rule back below `.panel:hover`, and save again.** The border is yellow-green again.

**Closing the window starts the board again.** The next time you open it, neither quest has been accepted.

### 5. Put the lines in the right order

An accepted quest could stand out even more. Let's give its panel a thick strip down its left side. In the
`.panel.accepted` rule, replace the `border-color` line with these two lines:

```css
.panel.accepted {
    background: darkolivegreen;
    border: 2px solid yellowgreen;
    border-left-width: 8px;
}
```

`border` sets how thick the border is, its style and its colour, on all four sides. `border-left-width` sets how thick it
is on the left. So these two lines disagree about the left side, and **they're in the same rule**. The points can't
decide, because it's one selector. The order decides instead: **the lower line wins.**

**You should see:** the border on the left of the accepted panel is now four times as thick. Its other three sides are
the same as before. Here's that panel up close:

<img src="../../../images/css/core/06-cascade/step-5.webp" alt="The accepted Feed the wolves panel up close. Its yellow-green border is four times as thick down its left side" width="596">

**If you don't:** check that `border-left-width` is below `border`, and that its value is `8px`. If no quest is
accepted, press **Accept** on one.

**What do you think will happen if you put `border-left-width` above `border`?** Move it, then save. All four sides are
`2px` again, because `border` now comes last. Here's the panel's left side both ways, with `border-left-width` below
`border` on the left, and above it on the right:

<img src="../../../images/css/core/06-cascade/step-5-order.webp" alt="Both quests, twice. With border-left-width below border, the accepted panel has a thick yellow-green strip down its left side. With it above border, all four sides are thin" width="880">

Put `border-left-width` back below `border`, and save again.

`border` is a **shorthand**, which is one property that sets several others. **Put a shorthand first, then put the
exceptions below it.** [Shorthands: set several properties at once](../reference/shorthands.md) lists what each one
sets.

**The same can happen when a shorthand is in a different rule.** For example, suppose you put `border-left-width: 8px`
in the `.panel` rule instead. *Find the lost wolf* would have a thick left side, but an accepted panel wouldn't.
`.panel.accepted` has more points, and its `border` sets all four sides.

#### When an app has several stylesheets

Your quest board has one stylesheet, but an app can have more. For example, this would put rules that several apps share
in their own stylesheet, `shared.css`. You don't need to change your board:

```java
            .sheet("wolfquest:shared", "wolfquest:quest")        // shared.css, then quest.css
```

**CrystalGUI compares the rules in all of them together.** It still checks the points first. If they're the same, the
rule in the last stylesheet wins, and here that's `quest.css`:

| In `shared.css` | In `quest.css` | Which rule wins |
|---|---|---|
| `.panel { gap: 20px; }`, with 10 points | `.panel { gap: 10px; }`, with 10 points | the one in `quest.css`. The points are the same, and it's in the last stylesheet |
| `.panel.accepted { gap: 20px; }`, with 20 points | `.panel { gap: 10px; }`, with 10 points | on an accepted quest's panel, the one in `shared.css`, because it has more points. The other panel only has the one in `quest.css` |

[Lesson 1, Stylesheets: add them to your app and split them up](01-stylesheets.md#list-several-in-sheet) shows how to add more than
one.

If you can count the points and check the order, you can work out which of your own rules will win.

---

## Use styles that don't come from your rules

Not every style comes from a rule. Java can set some too, and a transition changes a value little by little. The
starter's progress bar uses both. You'll see why each one wins, and what `!important` does.

### 6. See Java's width win

The progress bar under the panels shows how many quests a player has accepted. CSS chooses its colours, but only Java
knows how many quests have been accepted. **So Java sets how wide the gold part is.** These lines from the starter's
`QuestPage.java` do it. You don't need to change them:

```java
        progress.addClass("progress");
        ...
            accepted++;
            ...
            progress.layout(l -> l.widthPercent(accepted * 100 / QUESTS));
```

- **`progress`** is the gold part of the bar. It's inside the bar, `.bar`, which is the dark part.
- **`accepted++`** adds 1 to the number of accepted quests, each time a player presses **Accept**.
- **`progress.layout(l -> l.widthPercent(...))`** sets the gold part's width in Java. `QUESTS` is the number of quests,
  `2`, so with one accepted quest, that's `50%` of the bar, and with two, it's `100%`. `layout(...)` is for styles such
  as width, height and padding, and `l` is what you use to set them.

Here's the starter's rule for the gold part:

```css
.progress {
    width: 0%;
    height: 100%;
    border-radius: 5px;
    background: #ffd257;
    transition: width 0.5s ease-out;
}
```

At first, the gold part is `0%` wide, so you can't see it. When a player accepts a quest, `.progress` still says
`width: 0%`, but Java says `50%`. **Which width will CrystalGUI use?** Make your guess, then press **Accept** on one of
the quests.

**You should see:** the left half of the bar fills with gold. When you accept the other quest, the whole bar is gold.
Here's the status strip up close, with one quest accepted:

<img src="../../../images/css/core/06-cascade/step-6.webp" alt="The status strip up close, after one quest has been accepted. It says Quests accepted, 1 of 2, and the left half of the bar is gold" width="880">

**If you don't:** if the bar stays empty, check that the starter's `QuestPage.java` still has the
`progress.layout(...)` line, then restart the game.

**Java's width won, even though your rule has points.** Would a rule with more points beat it? Try it with at least one
quest accepted. Put this rule last in `quest.css`, and save:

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
if Java set a button's background, your `.accept:hover` rule couldn't change it any more. [Use Java to set and read an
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
    border-radius: 5px;
    background: #ffd257;
    transition: width 0.5s ease-out;
}
```

`!important` goes after the value, before the semicolon. It only works on that one line, so it doesn't change the other
lines. It's like adding ***"whatever happens"*** to a line on your list. Java says the width is `50%`. **How much of the
bar will be gold?** Make your guess, then save.

**You should see:** the whole bar fills with gold, even though you've only accepted one quest:

<img src="../../../images/css/core/06-cascade/step-7.webp" alt="The status strip up close after one quest is accepted. The count says 1 of 2, but the whole bar is gold" width="880">

**If you don't:** check the exclamation mark, and make sure `!important` is before the semicolon.

`!important` **beats a style set in Java, and every rule without `!important`**. But now the bar is wrong. It'll be
completely gold even when no quests have been accepted. Java can't change the width any more, and neither can a normal
rule, however many points it has.

If two rules use `!important` for the same property, CrystalGUI compares their points, then their order, as usual. So if
you use it to beat one of your own rules, the next rule may need `!important` too. **Try more points or a different
order first.** Only use `!important` if you need to beat a style that's set in Java, and you can't change that Java.

Change the line back to `width: 0%;`, and save. Half of the bar is gold again, so Java's width is back.

### 8. Watch a transition win

The gold part doesn't jump to its new width. It grows, because of the last line in the starter's `.progress` rule,
which you met in [Bring the quest panel to life](../introduction/08-bring-the-quest-panel-to-life.md#2-make-the-change-smooth).
Half a second is too quick to see what's happening, so let's slow it down. Change `0.5s` to `2s`:

```css
.progress {
    width: 0%;
    height: 100%;
    border-radius: 5px;
    background: #ffd257;
    transition: width 2s ease-out;
}
```

It says ***"When the width changes, change it gradually. Take two seconds, and slow down at the end."*** Save the file,
then close the board's window and open it again to start over. Accept a quest, and watch the bar.

**You should see:** the gold part grows slowly from nothing to half of the bar. When you accept the other quest, it grows
to fill the bar. Here's the status strip after you accept the first quest: straight away, after one second, and after
two seconds:

<img src="../../../images/css/core/06-cascade/step-8.webp" alt="The status strip three times after accepting a quest: empty straight away, a third full after one second, and half full after two seconds" width="880">

**If you don't:** if the gold part jumps straight to its new width, check the `s` after `2`. Without it, CrystalGUI
can't read the whole `transition` line, so it doesn't use it. The game's log has a message that starts with
`Failed to parse style value 'width 2 ease-out'`.

Which style sets the width while the bar is growing? It's between your rule's `0%` and Java's `50%`, so it can't be
either of those. **The transition sets it.** While a transition is running, its value beats every other style, even one
with `!important`. Otherwise, the bar would jump straight to its new width. When the transition ends, the usual winner
takes over again. Here, that's Java's `50%`.

Your board now shows players which quest they're pointing at and which they've accepted, and you know why each of its
styles wins!

---

## Beat rules you didn't write

Counting works while all the rules are yours. It stops working when they aren't.

### 9. Lose to somebody else's rule

A friend has made a kit of nice buttons, and you'd like its thick brown shadow on yours. Whoever wrote the kit wanted to be sure
its buttons always won, so its selector starts with an id. Add its rule to the **end** of `quest.css`:

```css
#quests .panel .accept {
    border-radius: 0;
    background: slategray;
    box-shadow: 0 4px 0 #8f4a1c;
}
```

You want the shadow, but your own gold and round corners. The starter's `.accept` rule already says both. **How many points
does each selector have, and what will the buttons look like?** Make your guess, then save.

**You should see:** grey buttons with square corners. The kit's selector has 120 points, and `.accept` has 10:

<img src="../../../images/css/core/06-cascade/step-9.webp" alt="The quest Feed the wolves up close. The Accept button is slate grey with square corners and a thick brown shadow under it" width="880">

**If you don't:** check the spaces in the selector. `#quests`, `.panel` and `.accept` are three different elements, one inside
another.

To win by counting, you'd need a longer selector than the kit's, for every button, for ever. With a real kit of two hundred
rules, you'd be fighting all of them.

### 10. Put it in a layer

**A layer is a named group of rules that gives way to your own.** It's like two sheets of glass over the board. The kit is
painted on the lower one, and your rules on the upper one. Wherever you've painted, yours is what you see, however thick the
paint underneath. Put the kit's rule inside `@layer`, and leave the rest of your stylesheet alone:

```css
@layer kit {
    #quests .panel .accept {
        border-radius: 0;
        background: slategray;
        box-shadow: 0 4px 0 #8f4a1c;
    }
}
```

Its selector still has 120 points, and yours still has 10. Guess again, then save.

**You should see:** gold buttons with round corners, **and the kit's shadow under them**:

<img src="../../../images/css/core/06-cascade/step-10.webp" alt="The quest Feed the wolves up close. The Accept button is gold with round corners again, and has the kit's thick brown shadow under it" width="880">

**If you don't:** if the buttons are still grey, the rule is outside the `@layer kit { }` braces, or there's a second copy of
it.

**CrystalGUI looks at layers before it counts any points.** A rule that isn't in a layer beats every rule that is, so your
`.accept` wins wherever the two disagree. `.accept` says nothing about a shadow, so there's no disagreement, and the kit's is
used. That's what you wanted from it all along.

You don't have to paste a kit into your own file. Keep it in its own, and name its layer where you read it in:

```text
@import "wolfquest:ui/styles/kit.css" layer(kit);
```

With several layers, a later one beats an earlier one, and one line at the top says the order: `@layer basics, kit;`.
[@layer](../reference/at-rules/layers.md#layer) has the rest, including what `!important` does to it.

---

## The whole cascade

You don't have to read this section now. It has everything CrystalGUI compares when several styles set the same property
on the same element. **It asks these questions in order, and stops at the first one with a winner:**

| | Question | What wins |
|---|---|---|
| **1** | Where does the style come from? | the one that's highest in the next table |
| **2** | Does one rule reach the element from another tree, with [::part()](11-parts.md), or with [::slotted() or :host](12-scoped-styles.md)? | the rule from further out, such as an app's `::part()` rule. If both use `!important`, the one from further in wins instead |
| **3** | Are the rules in [layers](#10-put-it-in-a-layer)? | a rule in no layer, then the rule in the latest layer. With `!important`, the order is reversed |
| **4** | How many points does its selector have? | the one with the most |
| **5** | Are the rules in [scoped styles](12-scoped-styles.md), which only change part of an app? | the rule whose scope starts closest to the element. A rule in a scope beats one that isn't in a scope |
| **6** | Are the rules in different stylesheets? | the one in the last stylesheet |
| **7** | Are they different rules in the same stylesheet? | the one lower down in the file |
| **8** | Are they different lines in the same rule? | the lower line |

For the first question, a style can come from any of these places. **Each one beats all the ones below it:**

| Where a style can come from | An example |
|---|---|
| a transition, while it's running | the bar's width, while the bar grows |
| a rule with `!important` | `width: 100% !important;` |
| your Java | `progress.layout(l -> l.widthPercent(50));` |
| your stylesheets, any [optional stylesheets](01-stylesheets.md#optional-stylesheets) you add, such as Ore, and any rules in the [theme](15-themes.md) | `.progress { width: 0%; }` |
| the [built-in styles](05-built-in-styles.md) | `button { min-height: 28px; }` |
| the default styles that some of CrystalGUI's elements set in their own Java | a `Slider` sets some of its own layout in its constructor |

- **A theme's rules count as if they were in the first stylesheet.** One of your own rules wins if it has the same
  number of points or more.
- **A line that uses a [CSS variable](13-variables.md), with `var()`, can win even if the
  variable has no value.** Then the element doesn't use the line that came second. If the property is inherited, it
  inherits a value. Otherwise, it uses the property's default value. A fallback, which is a value you write after a
  comma, as in `var(--gold, #d9a93f)`, prevents this.

**A style that Java sets counts as coming from the element's own tree,** for question 2. So when one of CrystalGUI's
elements sets a style as important in its own Java, an app's `::part()` rule can't beat it, even with `!important`.

**These styles are all set on the element itself.** If none of them sets a property, the element might **inherit** its
value from its container instead. [Lesson 7, Inheritance: pass styles down to what's inside](07-inheritance.md) is all about that.

---

## Points for any selector

Use these examples to count the points in your own selectors:

| Selector | How to count it | Points |
|---|---|---|
| `*` | | 0 |
| `text` | 1 type | 1 |
| `button::part(label)` | 1 type and 1 part | 2 |
| `.title` | 1 class | 10 |
| `.words *` | 1 class. The space and `*` are both 0 | 10 |
| `button:hover` | 1 type and 1 state | 11 |
| `.panel text` and `.panel > text` | 1 class and 1 type. A space and `>` are both 0 | 11 |
| `.panel.accepted` | 2 classes | 20 |
| `.panel:not(.accepted)` | 2 classes. [:not()](../reference/selectors/selectors.md#not) counts what's in its brackets | 20 |
| `.panel.accepted :where(.title, .item-name)` | 2 classes. [:where()](../reference/selectors/selectors.md#is-and-where) always counts 0 | 20 |
| `.panel:hover .title` | 2 classes and 1 state | 30 |
| `.panel:has(.accept:disabled)` | 2 classes and 1 state. [:has()](../reference/selectors/selectors.md#has) counts what's in its brackets | 30 |
| `.panel.accepted > .bottom text` | 3 classes and 1 type | 31 |
| `#heading` | 1 id | 100 |
| `:is(.title, #heading)` | 1 id. [:is()](../reference/selectors/selectors.md#is-and-where) counts the selector in its brackets with the most points | 100 |
| `text#heading` | 1 type and 1 id | 101 |
| `#quests .title` | 1 id and 1 class | 110 |
| `#quests > :first-child` | 1 id and 1 class. [:first-child](../reference/selectors/selectors.md#first-child-last-child-and-only-child) counts like a class | 110 |

- **Count each selector in a comma list separately.** In `#heading, .title`, the rule has 100 points when it chooses the
  heading, and 10 when it chooses a title.
- **`::highlight()`** is worth 1, like a part. [Use ::highlight() to style some of the words in a
  text](../styling/style-some-words-with-highlight.md) explains what it does.
- **`:first-child`, [:nth-child()](../reference/selectors/selectors.md#nth-child-and-nth-last-child) and the other selectors that count an element's order** are worth 10, like a class.
  So are [:empty](../reference/selectors/selectors.md#empty) and `:state()`. `:nth-child(2 of .accepted)` also adds the points of what comes after `of`.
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
| **1. Did CrystalGUI use your line?** | Look in the game's log for a message about your stylesheet. [Round the panel, and learn what to check](../introduction/09-finish-the-quest-panel.md#1-round-the-panel-and-learn-what-to-check) explains the messages | fix the mistake, then save |
| **2. Does your selector choose the element?** | Put your selector in [the test rule](03-selectors.md#1-test-any-selector), and look for the red lines | change the selector until it chooses the right element |
| **3. Does Java set the property?** | Look for `layout(...)`, `generalStyle(...)` or `style(...)` in your Java | remove it from the Java. If you can't, use `!important` |
| **4. Does another line use `!important`?** | Search your stylesheets for `!important` | remove it. If you can't, use `!important` in your own line, then do checks 5 to 7 |
| **5. Is either rule in a layer?** | Look for `@layer` around the two rules, in your stylesheets and in any they import | a rule in no layer beats every layer, and a later layer beats an earlier one, as [step 10](#10-put-it-in-a-layer) shows. Move your rule out of its layer, or the other into an earlier one |
| **6. Does another rule have more points?** | Find every rule that chooses this element and sets this property. Remember shorthands, such as `border`. Count the points for each one | give your rule at least as many points, as shown below |
| **7. Do the rules have the same points?** | Check their order | move your rule below the other one, or put its stylesheet last |
| **8. Does another line in your rule set the property?** | Look for the same property or a shorthand further down the rule | move your line below it |

**Check 8 has a trap in it: a shorthand sets the parts you didn't write as well.** `border` is short for a width, a
style and a colour. Leave one out and it isn't left alone: it's put back to its default. So in this rule, the border
isn't orange-red, though nothing below the first line says a colour. It's the colour of the panel's text, which is what
a border's colour is by default:

```css
.panel {
    border-color: tomato;
    border: 2px solid;
}
```

`border: 2px solid` is read as *2 pixels, solid, **and the default colour***, and it's the lower line. Move
`border-color` below it, or write the colour into the shorthand: `border: 2px solid tomato`.
[Shorthands: set several properties at once](../reference/shorthands.md) lists what each one sets.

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
   - `.words > .item-name`
   - `.panel:hover text`
   - `#quests .panel.accepted button:hover`
2. Make the title of an accepted quest light green, but keep the other title gold. Put your rule at the end of
   `quest.css`. **Don't use `!important`, and don't change any Java.**
3. Suppose you add this rule at the end of `quest.css`. `tomato` is a bright red. **What colour will an Accept button be
   when the mouse isn't over it, and while you point at it?** Count the points and check the order. Make your guesses,
   then add the rule and see if you're right:

```css
.bottom button {
    background: tomato;
}
```

<details>
<summary>Answer</summary>

**1.** Here's how to count each one:

| Selector | How to count it | Points |
|---|---|---|
| `.words > .item-name` | 2 classes. `>` is 0 | **20** |
| `.panel:hover text` | 1 class, 1 state and 1 type | **21** |
| `#quests .panel.accepted button:hover` | 1 id, 2 classes, 1 type and 1 state | **131** |

**2.** Only an accepted quest's panel has the class `accepted`, so put `.panel.accepted` in front of `.title`:

```css
.panel.accepted .title {
    color: lightgreen;
}
```

It has three classes, so it has 30 points, and beats the 20 points in `.panel .title`. You could use `.accepted .title`
instead. It only has 20 points, so it's a tie, but it wins because it's lower down in the file.

**3.** It's **red** when the mouse isn't over the button, and **light gold** while you point at it. `.bottom button` has
one class and one type, so it has 11 points. That beats the starter's `.accept`, which has 10, so the button is red.
`.accept:hover` has a class and a state, so it has 20 points, and beats `.bottom button` while you point at the button,
even though it's higher up in the file. In the same way, `.accept:active` makes it darker gold while you press it.

**You should see:** an accepted quest's title turns light green, and the other title stays gold. The **Accept** buttons
are red, and turn light gold while you point at them.

<img src="../../../images/css/core/06-cascade/try-it-answer.webp" alt="The board with the Try it yourself answers, after accepting Feed the wolves. Its title is light green and its disabled Accept button is red. The mouse is over the Accept button in Find the lost wolf, which is light gold, and that panel's border is light gold too" width="636">

**If you don't:** for part 2, check that there's no space in `.panel.accepted`, but there is one before `.title`. If the
title doesn't change, press **Accept** first. For part 3, check the space in `.bottom button`.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. They're the [starter quest
board](00-starter-quest-board.md) with this lesson's changes, which are all in `quest.css`. The other files are
the same as the starter's. The answers to *Try it yourself* aren't in them.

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

.panel .title {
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
    transition: width 2s ease-out;
}

.note {
    color: #b8a88f;
    font-size: 14px;
}

.panel text {
    color: #f4e9d8;
}

.bottom .item {
    border-color: #7be08a;
}

.panel:hover {
    border-color: #ffe08a;
}

.panel.accepted {
    background: darkolivegreen;
    border: 2px solid yellowgreen;
    border-left-width: 8px;
}

@layer kit {
    #quests .panel .accept {
        border-radius: 0;
        background: slategray;
        box-shadow: 0 4px 0 #8f4a1c;
    }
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

- count the points in any selector, and work out which of your rules will win
- choose the winner of a tie by changing the order of your rules, lines or stylesheets
- say when Java, `!important` or a transition beats your rules
- use somebody else's styles without fighting them, with `@layer`
- find out why the wrong rule won, and fix it

---

## Next

The cascade chooses between styles that are set on the **same element**. But look at the word *Accept*. It's dark brown,
and no rule chooses the word itself. Next, [Lesson 7, Inheritance: pass styles down to what's inside](07-inheritance.md) shows where its colour comes from, and how one rule can style a whole
group of elements. Like every core lesson, it starts fresh from the starter quest board.
