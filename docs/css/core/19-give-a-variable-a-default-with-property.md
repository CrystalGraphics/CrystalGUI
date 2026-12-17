---
title: Give a variable a default, and choose whether it's inherited, with @property
description: Make your board's quest borders use one variable with a starting value, then stop one quest's colour leaking into the row inside it.
sidebar_position: 19
kind: lesson
---

# Give a variable a default, and choose whether it's inherited, with @property

<!-- remake: python tools/studio/studio.py take css/core/19-give-a-variable-a-default-with-property -->

A CSS variable is a name for a value, and [Lesson 9: Use CSS variables to reuse colours and
sizes](09-reuse-colours-and-sizes-with-variables.md) teaches how to make one. But a variable has two habits you don't
get a say in. **Until a rule sets it, it has no value at all.** And **once a rule does set it, everything inside that
element gets it too**, whether you wanted that or not.

`@property` is how you get a say. In this lesson you'll put a variable in charge of the border round each quest on the
[starter quest board](00-get-the-starter-quest-board.md), give it a gold to start from, and then make one quest's border
green without turning the row inside it green as well.

This is where you'll end up:

<img src="../../../images/css/core/19-give-a-variable-a-default-with-property/finished.webp" alt="The Wolf quest window at the end of the lesson. Feed the wolves has a green border, and the row inside it has a gold border. Find the lost wolf's border and row are gold" width="636">

**Get ready to:**

- see what a variable with no value does
- give it a starting value with `@property`
- stop it being passed down to the elements inside
- read the three lines of a `@property` rule

---

## Rules about a variable

Think of a school uniform list. *Jumper colour: ____* is a blank for each family to fill in. Now the school adds two
notes underneath: *if you leave it blank, it's navy*, and *your choice is for this child only, not their brothers and
sisters*. Nobody has picked a colour yet. They've said how the blank behaves.

**`@property` is those two notes, for a CSS variable.** It doesn't set the variable on any element. It says what the
variable is when nobody has set it, and whether an element's choice is passed down.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished,** and enough of
  [Lesson 9: Use CSS variables to reuse colours and sizes](09-reuse-colours-and-sizes-with-variables.md) to read
  `var(--frame)`.
- **A fresh copy of [the starter quest board](00-get-the-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. You won't touch the Java.

---

## Give it a value to start with

### 1. Use a variable nobody has set

Each quest panel has a gold border, from the line `border: 2px solid #c9a15a;` in `.panel`. We want that colour to be a
variable, so a quest can have its own. Change the colour to `var(--frame)`:

```css
.panel {
    flex-grow: 1;
    padding: 16px;
    border: 2px solid var(--frame);
    border-radius: 14px;
    gap: 10px;
    background: #2b2118;
}
```

`--frame` is a name we've just made up, and no rule anywhere gives it a value. Before you save, guess what colour the
borders will be.

**You should see:** no borders at all. A line that uses a variable with no value can't be worked out, so it counts for
nothing, and a panel with no border line has no border. The game's log says so too: the line *uses '--frame', which
nothing sets*.

<img src="../../../images/css/core/19-give-a-variable-a-default-with-property/step-1.webp" alt="The two quest panels with no borders around them. The rows inside them keep their own thin borders" width="582">

**If you don't:** check the gold `#c9a15a` is gone from that line. `.bottom` and `.item` have borders of their own, and
those stay for now.

### 2. Give it a starting value

We could set `--frame` on every panel. What we'd like to say is smaller: *it's gold unless somebody says otherwise*. Add
this to the end of `quest.css`, below `.note`, which is the last rule in the file:

```css
.note {
    color: #b8a88f;
    font-size: 14px;
}

@property --frame {
    syntax: "<color>";
    inherits: true;
    initial-value: #c9a15a;
}
```

Three lines, and a `@property` rule always reads the same way:

| Line | What it says |
|---|---|
| `syntax: "<color>";` | what kind of value this variable is meant to hold: here, a colour |
| `inherits: true;` | if an element sets it, the elements inside get that value too. It's what variables do anyway |
| `initial-value: #c9a15a;` | what it is where nobody has set it |

**You should see:** both gold borders are back.

**If you don't:** search the game's log for `@property`. All three lines have to be there, with the quotes round
`<color>`, or CrystalGUI skips the whole rule and says so.

### 3. Give one quest its own

Now the point of having a variable. *Feed the wolves* is the easy quest, so let's give it a green border. Add:

```css
.note {
    color: #b8a88f;
    font-size: 14px;
}

@property --frame {
    syntax: "<color>";
    inherits: true;
    initial-value: #c9a15a;
}

.panel:first-child {
    --frame: #7be08a;
}
```

Only the last rule is new. There's no `border` in this rule. The panel already draws its border with `--frame`, so we only change what `--frame`
is, for that one panel.

**You should see:** *Feed the wolves* has a green border, and *Find the lost wolf* is still gold, from the starting value.

<img src="../../../images/css/core/19-give-a-variable-a-default-with-property/step-3.webp" alt="The two quest panels. Feed the wolves has a green border, and Find the lost wolf a gold one" width="582">

**If you don't:** check the two hyphens in front of `frame`, and that there's no space before [:first-child](../reference/selectors/selectors.md#first-child-last-child-and-only-child).

---

## Choose whether it's passed down

### 4. Watch it leak

The dark row at the bottom of each quest has a border too, in its own brown. It would be tidy if that used `--frame` as
well. Find `.bottom`, and change the colour in its border:

```css
.bottom {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 10px;
    border: 1px solid var(--frame);
    border-radius: 10px;
    background: #1b140e;
}
```

No rule sets `--frame` on either row. Before you save, guess what colour each row's border will be.

**You should see:** the row in *Feed the wolves* has a **green** border, and the row in *Find the lost wolf* has a gold
one.

<img src="../../../images/css/core/19-give-a-variable-a-default-with-property/step-4.webp" alt="The two quest panels. Feed the wolves has a green border, and the row inside it has a green border too. Find the lost wolf's border and row are gold" width="582">

**If you don't:** if neither row changed, the line you edited is in another rule. `.bottom:hover .item` is nearby and
looks similar.

The first row is inside a panel that set `--frame` to green, and `inherits: true` passed the green down to it. That's
often exactly what you want. It's how one line can recolour a whole card.

### 5. Stop it

Suppose it isn't what you want: green means *this quest is easy*, and that's a fact about the quest, not about its
reward row. One word changes it. In your `@property` rule, make `inherits` false:

```css
.note {
    color: #b8a88f;
    font-size: 14px;
}

@property --frame {
    syntax: "<color>";
    inherits: false;
    initial-value: #c9a15a;
}
```

**You should see:** *Feed the wolves* keeps its green border, and the row inside it turns gold. With `inherits: false`,
the panel's green stays on the panel. No rule sets `--frame` on the row, so the row gets the starting value.

<img src="../../../images/css/core/19-give-a-variable-a-default-with-property/step-5.webp" alt="The two quest panels. Feed the wolves still has a green border, and the row inside it has a gold border. Find the lost wolf's border and row are both gold" width="582">

**If you don't:** check you changed `inherits` and not `syntax`, and that the file is saved.

You've now decided what a variable is when it's empty and how far it reaches. That's all `@property` does, and it's
enough to build a whole set of themeable widgets on.

---

## What to put in syntax

For looking up later:

| The variable holds | Write |
|---|---|
| a colour | `syntax: "<color>";` |
| a size, such as `12px` | `syntax: "<length>";` |
| a plain number | `syntax: "<number>";` |
| anything at all | `syntax: "*";`, which is also the only one that can leave out `initial-value` |

At the moment, CrystalGUI doesn't check a value against its `syntax`. If you set `--frame` to `banana`, the property
that uses it is what refuses it. [@property](../reference/values/registered-variables.md) has the rest.

---

## Try it yourself

Make the thickness of each quest's border a variable called `--edge`, `2px` unless somebody says otherwise, and give
*Find the lost wolf* a `4px` border without writing `border` again.

<details>
<summary>The answer</summary>

In `.panel`, use it in the border line, then add the two rules to the end of the file:

```css
.panel {
    border: var(--edge) solid var(--frame);
}

@property --edge {
    syntax: "<length>";
    inherits: false;
    initial-value: 2px;
}

.panel:last-child {
    --edge: 4px;
}
```

To undo it, put `2px` back in the border line and delete the two rules.

</details>

---

## The finished files

The starter with every step of this lesson in it. Only `quest.css` changed.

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
    border: 2px solid var(--frame);
    border-radius: 14px;
    gap: 10px;
    background: #2b2118;
}

.bottom {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 10px;
    border: 1px solid var(--frame);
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

@property --frame {
    syntax: "<color>";
    inherits: false;
    initial-value: #c9a15a;
}

.panel:first-child {
    --frame: #7be08a;
}
```

</details>

---

## You can now

- give a CSS variable a value for when nothing has set it
- choose whether an element's value for a variable is passed to the elements inside
- read and write the three lines of a `@property` rule

---

## Next

You've given one value a name and a default. [Lesson 20: Reuse whole sets of styles and sums, with @mixin, @function and
if()](20-reuse-whole-sets-of-styles-and-sums-with-mixin-and-function.md) names whole sets of styles and sums: the
board's dark look becomes one line you can put in any rule, and its spacing comes from one calculation. Like every core
page, it starts fresh from the starter.
