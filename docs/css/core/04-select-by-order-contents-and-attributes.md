---
title: Select elements by their order, contents and attributes
description: Build a leaderboard whose gold, silver and bronze go to whoever has earned them, without adding a class to anyone.
sidebar_position: 5
kind: lesson
---

# Select elements by their order, contents and attributes

<!-- remake: python tools/studio/studio.py take css/core/04-select-by-order-contents-and-attributes -->

The player at the top of the leaderboard gets a gold row. So you add a class called `gold` to Luna, in Java. Lovely. Then Ash
wins a round and goes past her, and now *second* place is gold. So you write more Java, to take the class off one wolf and put
it on another, every time anybody's score changes. And the same for silver, and bronze.

Or you stop telling CSS **who** is gold, and tell it **which**: *whoever's first.*

**You don't have to label an element to choose it.** A selector can ask where an element is, who's beside it, what's inside it
or what value it holds. When things move, CSS simply asks again:

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/finished.webp" alt="A clip of a leaderboard called Top wolves. Luna is first on a tall gold row, Ash second on silver and Fang third on bronze. Your row has a bright blue outline, and the wolf just above you has a red edge. The pointer presses Win a round again and again. Your row climbs past one wolf after another, turning bronze, then silver, then gold as it goes, and the wolves you pass drop down" width="520">

The Java in this lesson only ever moves your row. **Nobody is told that they're gold.**

**Get ready to:**

- give gold, silver and bronze to whoever has earned them
- find the wolf just above you, and the ones you've already beaten
- light up the row that's pointed at, by dimming all the others
- give an element a value in Java, and choose by it

---

## Where you'd use it

In anything made of several of the same. Nobody in these four has a class that says *I'm the last one* or *I'm done*:

<p><img src="../../../images/css/core/04-select-by-order-contents-and-attributes/make.webp" alt="Four small game UIs. A menu with a thin line between its choices and none after the last. A row of five quest steps where the two before the current one are green. A grid of levels where the ones that are not open are faded. Three spells, and the fire one is glowing orange" width="880"></p>

- **`.opt:not(:last-child)`:** a line under every choice but the last.
- **`.step:has(~ .now)`:** every step that has the current one somewhere after it. Those are the ones you've done.
- **`.level:not(.open)`:** whatever isn't open yet is faded.
- **`.spell[element="fire"]`:** a value your Java gives each spell, instead of a class for every kind.

<details>
<summary>The CSS for these</summary>

**`.opt:not(:last-child)`**

```css
.menu {
    width: 190px;
    padding: 4px 18px;
    border-radius: 16px; background: #1d2431;
}
.opt { padding: 10px 0; align-items: center; }
.opt text { font-size: 21px; }
.opt:not(:last-child) { border-bottom: 2px solid #56657f; }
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
| *"everyone after the girl in red"* | **who comes before** | `~` and `+` |
| *"the one with a frog in their bag"* | **contents** | `:has()` |
| *"whoever is in year 5"* | **a value** | `[year="5"]` |

Nobody had to wear a badge. And if the children change places, *the first one in the line* is somebody else, without the
teacher changing a word.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **[Lesson 3, Selectors: choose which elements to style](03-selectors.md):** classes, a space, `>` and a comma.
- **A fresh copy of [this lesson's mod](../../../examples/css/core/04-select-by-order-contents-and-attributes/),** open in the game. This lesson leaves the quest
  board behind: its mod has an app of its own, called *Scores*. Copy the whole folder to a new place, such as
  `wolfquest-select`, start the game from there, and open *Scores* from the launcher.
- **`src/main/resources/assets/wolfquest/ui/styles/scores.css`,** open in your editor. You won't touch the Java.

### What's in the mod

Open *Scores*. There are six wolves, and you're fifth:

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/start.webp" alt="The leaderboard as it starts. Six identical purple rows: Luna 980, Ash 870, Fang 640, Moss 410, You 395 and Pip 95. Only your row is different, with a bright blue outline. Under them is a Win a round button" width="520">

All six rows are directly inside one container, `rows`, in this order:

```java
rows.append(row("Luna", text("points", "980"), "frost captain"),
        row("Ash", text("points", "870"), "ember captain"),
        row("Fang", text("points", "640"), "frost"),
        row("Moss", text("points", "410"), "ember"),
        you,
        row("Pip", text("points", "95"), "ember"));
```

Each one has the class `row`, with a `name` and its `points` inside. Yours also has the class `you`. When you press **Win a
round**, Java moves your row up by one. Press it until you reach the top, then close the window and open it again to start over.

<details>
<summary>The whole page, if you'd like to read it</summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class ScoresPage extends UIElement {

    // Which team a wolf is on. Giving it a name here is what lets CSS read it
    private static final Attribute<String> TEAM = Attribute.of("team", String.class, "");

    private final UIElement rows = new UIElement();
    private final UIText yourPoints = text("points", "395");
    private final UIElement you = row("You", yourPoints, "frost");

    public ScoresPage() {
        addClass("scores");
        you.addClass("you");

        rows.addClass("rows");
        rows.append(row("Luna", text("points", "980"), "frost captain"),
                row("Ash", text("points", "870"), "ember captain"),
                row("Fang", text("points", "640"), "frost"),
                row("Moss", text("points", "410"), "ember"),
                you,
                row("Pip", text("points", "95"), "ember"));

        Button win = new Button("Win a round");
        win.addClass("win");
        win.onPressed.connect(this::winRound);

        append(text("heading", "Top wolves"), rows, win);
    }

    // You overtake whoever is above you: your row moves up one, and you get a few more points than they have
    private void winRound() {
        int place = rows.indexOf(you);
        if (place == 0) {
            return;
        }
        UIText theirs = (UIText) rows.children().get(place - 1).querySelector(".points");
        yourPoints.setText(String.valueOf(Integer.parseInt(theirs.getText()) + 25));
        rows.remove(you);
        rows.insertAt(place - 1, you);
    }

    private static UIElement row(String name, UIText points, String team) {
        UIElement row = new UIElement();
        row.addClass("row");
        row.set(TEAM, team);
        row.append(text("name", name), points);
        return row;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }
}
```

</details>

Put each new rule at the **end** of `scores.css`, unless a step says otherwise.

---

## Choose by order

### 1. Stripe every second row

Six rows of the same purple run together. Let's make every second one lighter, so your eye can follow a row across to its points.

`:nth-child()` chooses an element by its number in its container. It takes a number, or a word for a pattern:

```css
.row:nth-child(even) {
    background: #4a4190;
}
```

`even` is rows 2, 4 and 6. (`odd` is the others.)

**You should see:** stripes.

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-1.webp" alt="The leaderboard with stripes. The second, fourth and sixth rows are a lighter purple" width="520">

**If you don't:** if nothing's striped, check for a space before the colon. `.row :nth-child(even)` asks about things *inside* a
row.

### 2. Put the leader on gold

Number one has a name of its own, `:first-child`:

```css
.row:first-child {
    height: 62px;
    background: linear-gradient(to right, #f0b429, #8a5a00);
}
```

**You should see:** Luna on a tall golden row.

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-2.webp" alt="The leaderboard. Luna's row, at the top, is taller than the others and shines gold" width="520">

Now press **Win a round** four times, and keep your eye on the top. When you overtake Luna, **the gold is yours**, and she's back
on plain purple. Nobody told CSS that anything had happened.

**If you don't:** if there's no gold, check the hyphen in `first-child`.

### 3. Silver and bronze

You know how to choose the second and the third:

```css
.row:nth-child(2) {
    background: linear-gradient(to right, #8291ab, #3d495e);
}

.row:nth-child(3) {
    background: linear-gradient(to right, #c27c4a, #633a1c);
}
```

**You should see:** a proper podium. Win a few rounds, and you'll wear bronze, then silver, then gold on your way up.

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-3.webp" alt="The leaderboard. Luna is on tall gold, Ash on silver and Fang on bronze, with the rest in purple stripes" width="520">

**If you don't:** if second place is striped and not silver, your stripes are *below* the silver rule in the file. Row 2 is even
**and** second, so both rules choose it. They have the same number of points, so the lower one wins.

There's more you can write between those brackets:

| You want | Write |
|---|---|
| the last one | `:last-child` |
| the third one | `:nth-child(3)` |
| the last but one | `:nth-last-child(2)` |
| every third one | `:nth-child(3n)` |
| the first three | `:nth-child(-n+3)` |
| the only one in its container | `:only-child` |

---

## Choose by who's beside you

### 4. Fade the wolves you've beaten

Your row is the interesting one, so let's say *every row that comes after `you`*. That's the sign `~`, called a tilde:

```css
.you ~ .row {
    opacity: 0.5;
}
```

Read it from left to right: *start at `you`, and take every row further down.*

**You should see:** Pip fades, because he's the only one behind you. Every time you win, one more wolf joins him.

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-4.webp" alt="The leaderboard after three rounds. You're second, and the four wolves below you, Ash, Fang, Moss and Pip, are faded" width="520">

**If you don't:** check that the sign is `~` and not `-`. It's often near the Enter key.

`~` takes everyone after. Its neighbour `+` takes **only the very next one**: `.you + .row` is the wolf breathing down your neck.

### 5. Mark the one to beat

What you'd really like to know is who's just *above* you. But `~` and `+` only look down the list. Nothing looks up.

So turn the question round. You want *the row that has `you` right after it*. `:has()` asks **what an element has**:

```css
.row:has(+ .you) {
    border-right: 8px solid #ff5b6e;
}
```

Inside the brackets is `+ .you`: *a `you` right after me*. So this is ***"a row, but only if the next one down is you."***

**You should see:** a red edge on Moss. Beat him, and it jumps to Fang. It's always on the next wolf to catch.

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-5.webp" alt="The leaderboard as it starts. Moss, just above you, has a thick red edge on the right of his row" width="520">

**If you don't:** if it's *your* row that has the red edge, the `+` is missing. If nothing has, look at the brackets.

**This is one of the cleverest things CSS can do.** `:has()` works on what's inside, too. `.panel:has(.new)` is a panel with
something new in it.

---

## Choose by what isn't

### 6. Put a spotlight on a row

When a player points at a row, we want it to stand out. You could light it up. But here's a nicer trick: **leave it alone, and
dim all the others.** So you need *every row except the one that's pointed at*, and that's `:not()`:

```css
.rows:hover .row:not(:hover) {
    opacity: 0.35;
}
```

Take it in two halves. `.rows:hover` is the whole list, while the mouse is somewhere in it. `.row:not(:hover)` is each row that
the mouse *isn't* on. Without the first half, every row would be dim all day long.

**You should see:** move your mouse down the list. One row at a time is bright, and the rest step back into the dark.

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-6.webp" alt="A clip of the leaderboard. The pointer moves down the rows, and the one it's on stays bright while all the others go dim" width="520">

**If you don't:** if they're all dim, all the time, `.rows:hover` is missing from the front.

You can put any selector in those brackets. `.row:not(.you)` is everybody else, and `.row:not(:first-child)` is everybody but the
leader.

---

## Choose by a value

### 7. Colour the teams

These wolves are on two teams, and nothing on the screen says so. You could give them classes called `frost` and `ember`. But
*which team* is a question with an answer, and Java can write an answer like that on an element. It's called an **attribute**: a
name, and a value for it.

It's in your Java already. This line makes an attribute called `team`:

```java
private static final Attribute<String> TEAM = Attribute.of("team", String.class, "");
```

And this one fills it in, for each row:

```java
row.set(TEAM, team);
```

Moss's says `ember` and yours says `frost`. **Square brackets ask about it:**

```css
.row[team="frost"] .name {
    color: #9fe3ff;
}

.row[team="ember"] .name {
    color: #ffb199;
}
```

***"The name, in a row whose team is frost."***

**You should see:** your name and Fang's turn icy blue, and Moss's and Pip's turn warm. **But Luna and Ash don't change.** Can you
see why, from the Java at the start?

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-7.webp" alt="The leaderboard. The names Fang and You are pale blue, and Moss and Pip are pale orange. Luna and Ash, at the top, are still white" width="520">

**If you don't:** if nobody changed, compare the spelling in `Attribute.of("team", ...)` with the one in the brackets. They have
to match exactly, capital letters included.

### 8. Match part of a value

Luna's team is `frost captain`, and `=` only takes the whole thing. She's on team frost all the same. **The sign in front of the
`=` says how much has to fit.** `^=` means *starts with*, and `$=` means *ends with*:

```css
.row[team^="frost"] .name {
    color: #9fe3ff;
}

.row[team^="ember"] .name {
    color: #ffb199;
}

.row[team$="captain"] .name {
    text-decoration-line: underline;
}
```

Change the two rules you have, and add the third.

**You should see:** all six names have their team's colour, and the two captains are underlined.

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-8.webp" alt="The leaderboard. All six names are in their team's colour, pale blue or pale orange. Luna and Ash, the two captains, are underlined" width="520">

**If you don't:** there's no space between the sign and the `=`. `^ =` isn't a sign CSS knows, so it skips the whole rule.

Here are all of them, for looking up later:

| Selector | Chooses a row whose `team` | Here, that's |
|---|---|---|
| `[team]` | has been set, to anything | everybody |
| `[team="ember"]` | is exactly `ember` | Moss and Pip |
| `[team^="frost"]` | **starts with** `frost` | Luna, Fang and you |
| `[team$="captain"]` | **ends with** `captain` | Luna and Ash |
| `[team*="cap"]` | **has** `cap` anywhere in it | Luna and Ash |
| `[team~="captain"]` | has `captain` as **one of its words** | Luna and Ash |
| `[team="EMBER" i]` | is `ember`, **whatever the capital letters** | Moss and Pip |
| `[team\|="frost"]` | is `frost`, or starts with `frost` **and a hyphen**. It's made for language codes, such as `en-GB` | Fang and you |

**Use a class for what an element is, and an attribute for a value it has.** If you catch yourself writing classes called
`level-1`, `level-2` and `level-3`, that's an attribute.

---

## Choose any of several

### 9. Say it once

Two rows are special: the leader's and yours. Let's make the points on both of them gold and bigger. You could write a comma:

```text
.row:first-child .points, .row.you .points { ... }
```

That's a lot of typing for *the leader or you*. **`:is()` takes a list, and means *any of these*:**

```css
.row:is(:first-child, .you) .points {
    color: #ffe27a;
    font-size: 24px; font-weight: bold;
}
```

**You should see:** big gold numbers on the top row and on your own.

<img src="../../../images/css/core/04-select-by-order-contents-and-attributes/step-9.webp" alt="The finished leaderboard. The points on Luna's golden row and on your own row are big and gold" width="520">

**If you don't:** check the comma inside the brackets, and that there are no spaces around the first one, between `.row` and
`:is`.

**Now play.** Press **Win a round** and watch everything move at once: the medals, the stripes, the red edge and the faded wolves.
It's eleven rules, and not one of them knows anybody's name.

`:where()` does the same as `:is()`, but counts for nothing in the points.
[Selectors](../reference/selectors/selectors.md#is-and-where) says when you'd want that.

---

## Try it yourself

1. Pip's in last place. Make the **last** row's name grey and italic, whoever it is.
2. Make the wolf **just below you** show its points in red, as a warning.
3. **What would `.row:not(:has(+ .you)):not(.you)` choose?** Work it out first, then try it with `opacity: 0.2`.

<details>
<summary>Answer: last place</summary>

```css
.row:last-child .name {
    color: #8d86b8;
    font-style: italic;
}
```

**You should see:** *Pip*, grey and leaning.

If he stays orange, look at the points. `.row[team^="ember"] .name` has 30 and so does this, so this one has to be lower in the
file.

</details>

<details>
<summary>Answer: the wolf behind you</summary>

```css
.you + .row .points {
    color: #ff5b6e;
}
```

**You should see:** Pip's *95* turns red. Win a round, and it's Moss's *410*.

</details>

<details>
<summary>Answer: the long one</summary>

Everybody except you and the wolf you're chasing. Read it a piece at a time: *a row*, *that doesn't have you right after it*,
*and isn't you*. With `opacity: 0.2`, only the two of you are left in the light.

</details>

---

## The finished files

This lesson's mod with every step in it. Only `scores.css` changed.

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/scores.css</code></summary>

```css
/* A leaderboard where everybody looks the same */

.scores {
    width: 100%; height: 100%;
    align-items: center; justify-content: center;
    gap: 14px;
    background: linear-gradient(to bottom, #2f2760, #120f24);
}

.heading {
    font-size: 34px; font-weight: bold;
    fill: linear-gradient(to bottom, #fff3a0, #ff9d1c);
}

.rows {
    width: 380px;
    gap: 7px;
}

.row {
    height: 46px;
    flex-direction: row;
    align-items: center; justify-content: space-between;
    padding: 0 20px;
    border-radius: 12px;
    background: #3a3270;
    transition: all 0.2s;
}

.name {
    color: #f8fafc;
    font-size: 21px; font-weight: bold;
}

.points {
    color: #d9d2f5;
    font-size: 19px;
}

.you {
    outline: 3px solid #5ff0ff;
}

.win {
    width: 170px; height: 42px;
    margin-top: 4px;
    border-radius: 21px;
    background: #ffb938;
    color: #3b2300;
    font-size: 19px; font-weight: bold;
}

.row:nth-child(even) {
    background: #4a4190;
}

.row:first-child {
    height: 62px;
    background: linear-gradient(to right, #f0b429, #8a5a00);
}

.row:nth-child(2) {
    background: linear-gradient(to right, #8291ab, #3d495e);
}

.row:nth-child(3) {
    background: linear-gradient(to right, #c27c4a, #633a1c);
}

.you ~ .row {
    opacity: 0.5;
}

.row:has(+ .you) {
    border-right: 8px solid #ff5b6e;
}

.rows:hover .row:not(:hover) {
    opacity: 0.35;
}

.row[team^="frost"] .name {
    color: #9fe3ff;
}

.row[team^="ember"] .name {
    color: #ffb199;
}

.row[team$="captain"] .name {
    text-decoration-line: underline;
}

.row:is(:first-child, .you) .points {
    color: #ffe27a;
    font-size: 24px; font-weight: bold;
}
```

</details>

---

## You can now

- choose an element by its place in its container, and have the style follow the place
- choose by who comes before with `~` and `+`, and who comes after with `:has()`
- leave elements out with `:not()`, and list several with `:is()`
- give an element a value with an `Attribute`, and choose by all of it or part of it

---

## Next

Move your mouse onto **Win a round**, and the pointer turns into a hand. You never wrote that. Where did it come from? [Lesson 5, Built-in styles: change how elements look by default](05-built-in-styles.md) shows
you. It goes back to the quest board, so start from a fresh copy of the starter.
