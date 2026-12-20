---
title: "Nesting: keep an element's rules together"
description: Write the rules for your quest board's buttons and panels inside each other, and learn what & stands for.
sidebar_position: 10
kind: lesson
---

# Nesting: keep an element's rules together

<!-- remake: python tools/studio/studio.py take css/core/09-nesting -->

Open the [starter quest board](00-starter-quest-board.md)'s `quest.css` and look for the **Accept** button. It
has four rules: `.accept`, `.accept:hover`, `.accept:active` and `.accept:focus-visible`. Each one starts by saying
*the Accept button* again, and nothing keeps them together. Add a few more rules to the file and they'll drift apart,
until changing the button means hunting for all four.

**CSS lets you write a rule inside another rule.** The button's four rules become one, with the other three tucked
inside it. By the end, you'll also have an accepted quest that turns its own title green, from a rule that lives with
the title.

Here's the board at the end, with *Feed the wolves* accepted:

<img src="../../../images/css/core/09-nesting/finished.webp" alt="The Wolf quest window at the end of the lesson, after Feed the wolves has been accepted. Its title is green, and the title of Find the lost wolf is sky blue. Wolf quests, at the top, is still gold" width="636">

**Get ready to:**

- put a button's hover and press styles inside the button's rule
- say *this element itself* with `&`
- style something only when it's inside something else, without writing the outer selector twice

---

## Where you'd use it

For anything you'd give a name to: a slot, a message, a tab. Each of these is **one rule**, with everything about that piece of
UI tucked inside it:

<p><img src="../../../images/css/core/09-nesting/make.webp" alt="Four small game UIs. Inventory slots, one rare and two faded. Chat messages, yours on the right in green. Three joined tabs with the middle one gold. Three pop-up messages with green, red and blue edges" width="880"></p>

- **`.slot { }`:** its item, its rare look and its empty look.
- **`.msg { }`:** its name, and how it looks when it's yours.
- **`.tab { }`:** the open one, and the round corners at each end.
- **`.toast { }`:** good news, bad news, and everything else.

<details>
<summary>The CSS for these</summary>

**`.slot { }`**

```css
.inv {
    width: 200px;
    flex-direction: row; flex-wrap: wrap; gap: 10px;
}
.slot {
width: 58px; height: 58px;
align-items: center; justify-content: center;
border: 3px solid #3b475c; border-radius: 12px; background: #1d2431;

text { font-size: 32px; }
&.rare { border-color: #b57bff; background: #43306b; }
&.empty { opacity: 0.4; }
}
```

**`.msg { }`**

```css
.chat {
    width: 230px;
    gap: 10px; align-items: flex-start;
}
.msg {
padding: 8px 14px;
border-radius: 14px; background: #1d2431;

.name { color: #94a3b8; font-size: 13px; }
&.mine { align-self: flex-end; background: #2f6f4d; }
}
```

**`.tab { }`**

```css
.tabs { flex-direction: row; gap: 2px; }
.tab {
width: 80px; height: 48px;
align-items: center; justify-content: center;
background: #1d2431;

&:first-child { border-top-left-radius: 16px; border-bottom-left-radius: 16px; }
&:last-child { border-top-right-radius: 16px; border-bottom-right-radius: 16px; }
&.open { background: #d9a93f; }
&.open text { color: #2b1d0c; font-weight: bold; }
}
```

**`.toast { }`**

```css
.col { width: 230px; gap: 10px; }
.toast {
padding: 10px 14px;
border-left: 6px solid #5b9bd5; border-radius: 10px; background: #1d2431;

text { font-size: 17px; }
&.good { border-color: #54b87a; }
&.bad { border-color: #e05252; }
}
```

</details>

---

## What nesting is

Think of how you'd write down three friends' addresses when they all live in Oakvale. You could write:

> - Oakvale, Mill Lane
> - Oakvale, Church Road
> - Oakvale, High Street

Or you could write the town once, and put the streets under it:

> Oakvale
> - Mill Lane
> - Church Road
> - High Street

Nobody reading the second one thinks Mill Lane has moved. **Nesting does the same for selectors.** These two rules say
*panel* twice:

```css
.panel {
    background: #2b2118;
}

.panel .title {
    color: skyblue;
}
```

Nested, the second one goes inside the first, and leaves out the part it would repeat:

```css
.panel {
    background: #2b2118;

    .title {
        color: skyblue;
    }
}
```

CSS reads the inner rule as `.panel .title`: a title anywhere inside a panel. The two versions do exactly the same.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** You'll use states such as `:hover`, which
  it teaches.
- **A fresh copy of [the starter quest board](00-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. You won't touch the Java. Save after
  each change, except where a step asks you to guess first.

---

## Put a button's rules in one place

### 1. Move the hover rule inside

Let's start with one. Find these two rules:

```css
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
```

Delete the second one, and write it inside the first, just above the last `}`:

```css
.accept {
    width: 112px;
    height: 40px;
    border: 1px solid #ffe08a;
    border-radius: 8px;
    background: #d9a93f;
    color: #2b1d0c;
    font-weight: bold;
    transition: background 0.2s ease-out;

    &:hover {
        background: #f0c865;
    }
}
```

The new piece is `&`. **`&` stands for the selector of the rule you're inside.** You're inside `.accept`, so `&:hover`
is read as `.accept:hover`: exactly the rule you deleted.

Save, and point at an **Accept** button.

**You should see:** the button turns lighter gold, as it did before you touched anything. **That's what you want.** You've
moved a rule, and moving it shouldn't change what it does.

**If you don't:** check that the `&:hover` block is above `.accept`'s own last `}`. If it's below, it's outside the rule,
and there's nothing for `&` to stand for.

### 2. Bring the other two in

The press style and the keyboard outline belong with the button too. Delete `.accept:active` and
`.accept:focus-visible`, and add both inside, under the hover:

```css
.accept {
    width: 112px;
    height: 40px;
    border: 1px solid #ffe08a;
    border-radius: 8px;
    background: #d9a93f;
    color: #2b1d0c;
    font-weight: bold;
    transition: background 0.2s ease-out;

    &:hover {
        background: #f0c865;
    }

    &:active {
        background: #b8862b;
    }

    &:focus-visible {
        outline: 2px solid #f4e9d8;
        outline-offset: 2px;
    }
}
```

`&:active` goes below `&:hover`, as it did before. Nesting doesn't change which of two rules wins: a button being
pressed is also being pointed at, and the lower rule still wins.

Save. Then hold the mouse down on **Accept**, and after that press **Tab** until you reach it.

**You should see:** the same as before you moved them: the button goes darker while you hold it down, and it has its
cream outline once **Tab** reaches it.

**If you don't:** if it goes lighter instead of darker while you press it, `&:active` is above `&:hover`. Swap them.

Everything about the **Accept** button is now in one block. If you ever delete the button, you delete one rule.

---

## See what the & is for

### 3. Leave it out

Now let's make a panel lighter while the mouse is over it. You might write the hover without the `&`, since it's already
inside `.panel`. **This one won't do what we want, and it's worth seeing why.** Find `.panel`, and add the last three
lines:

```css
.panel {
    flex-grow: 1;
    padding: 16px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    gap: 10px;
    background: #2b2118;

    :hover {
        background: #4a3827;
    }
}
```

Before you save, guess: you point at the words *Bring 5 bones to the pack.* What turns lighter?

Save, and try it.

**You should see:** a lighter strip behind the line you're pointing at, and not the whole panel. Move to the title, and
the strip jumps to the title.

<img src="../../../images/css/core/09-nesting/step-3.webp" alt="A clip of the two quest panels. The mouse moves onto the words Bring 5 bones to the pack., and a lighter brown strip appears behind that line only. It moves up to the title, and the strip moves with it, behind the title alone. The panel itself stays dark" width="582">

A rule inside another rule means *inside that element* unless you say otherwise. So `:hover` on its own was read as
`.panel :hover`, with a space: **anything inside a panel that's being pointed at.** The words are inside the panel, and
they're being pointed at.

**If you don't:** if nothing lights up at all, check that the block is inside `.panel` and that the file is saved.

### 4. Put it back

One character fixes it. Add the `&`:

```css
.panel {
    flex-grow: 1;
    padding: 16px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    gap: 10px;
    background: #2b2118;

    &:hover {
        background: #4a3827;
    }
}
```

With the `&`, there's no space: `.panel:hover`, *the panel itself, while it's pointed at*.

**You should see:** the whole panel turns lighter wherever you point on it, words and all.

<img src="../../../images/css/core/09-nesting/step-4.webp" alt="A clip of the board. The mouse moves from the heading onto the details of Feed the wolves, and that whole panel turns a lighter brown. It goes back to the heading, and the panel is dark again" width="636">

**If you don't:** check that the `&` is hard against the colon. `& :hover`, with a space between them, is the same as
leaving it out.

That's the whole difference, and it's the one mistake worth remembering: **`&:hover` is me while I'm hovered, and
`:hover` is whatever's hovered inside me.**

---

## Style something because of where it is

### 5. Put a title's colour inside its panel

The starter's titles are gold, from a rule for `.title`. Let's make the titles inside quest panels sky blue. Add this
inside `.panel`, below the hover:

```css
    .title {
        color: skyblue;
    }
```

No `&` this time, on purpose. You do mean *inside*: a `.title` inside a `.panel`.

**You should see:** *Feed the wolves* and *Find the lost wolf* turn sky blue. *Wolf quests*, at the top of the board, stays
gold: it isn't inside a panel.

<img src="../../../images/css/core/09-nesting/step-5.webp" alt="The Wolf quest window. Both quest titles, Feed the wolves and Find the lost wolf, are sky blue. Wolf quests, at the top, is still gold" width="636">

**If you don't:** if the titles stay gold, check that the block is inside `.panel`'s braces. The starter's own `.title`
rule has one class in it and yours has two, so yours wins wherever it matches.

### 6. Let a title notice its quest was accepted

One more, and it's the clever one. When you press **Accept**, the board's Java gives that quest's panel the class
`accepted`. We'd like its title to turn green.

This is a rule *about the title*, so it would be nice to keep it with the title. But the condition is about something
**around** the title. Put the `&` at the end, inside `.title`:

```css
    .title {
        color: skyblue;

        .accepted & {
            color: #7be08a;
        }
    }
```

Read it from the inside out. `&` is the selector so far, `.panel .title`. So `.accepted &` is **a `.panel .title` that's
inside something with the class `accepted`.** Putting something in front of the `&` says where the element has to be.

Save, and press **Accept** on *Feed the wolves*.

**You should see:** *Feed the wolves* turns green, and *Find the lost wolf* stays sky blue.

<img src="../../../images/css/core/09-nesting/step-6.webp" alt="A clip of the two quest panels, with both titles sky blue. The mouse moves to the Accept button on Feed the wolves and presses it, and that quest's title turns green. The other title stays sky blue" width="582">

**If you don't:** check that there's a space between `.accepted` and the `&`. Without it, you've asked for a title that
has the class `accepted` itself, and it's the panel that has it.

That's a quest board that reacts to what you did, and the rule for it is exactly where you'd look for it.

---

## Every way to nest

For looking up later. Each row is something you can write inside `.panel { }`:

| Inside `.panel`, you write | CSS reads it as | Which is |
|---|---|---|
| `.title` | `.panel .title` | a title anywhere inside a panel |
| `> .title` | `.panel > .title` | a title directly inside a panel |
| `&:hover` | `.panel:hover` | the panel, while it's pointed at |
| `:hover` | `.panel :hover` | anything inside the panel that's pointed at |
| `&.accepted` | `.panel.accepted` | a panel that's also accepted |
| `#quests &` | `#quests .panel` | a panel that's inside `#quests` |
| `&:hover .title` | `.panel:hover .title` | the title, while its panel is pointed at |

`@media` and the other at-rules with conditions can go inside a rule too. [Nesting](../reference/at-rules/nesting.md) has
those, and how deep you can go.

---

## Try it yourself

In the dark row at the bottom of each quest, make the word *Reward* gold **while the mouse is anywhere over that row**.
Write it nested, inside the starter's `.bottom` rule.

One hint: the thing being pointed at is the row, and the thing changing colour is inside it.

<details>
<summary>The answer</summary>

Add this inside `.bottom`, above its last `}`:

```css
.bottom {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 10px;
    border: 1px solid #5c4526;
    border-radius: 10px;
    background: #1b140e;

    &:hover .reward-label {
        color: #ffd257;
    }
}
```

`&:hover` is the row while it's pointed at, and ` .reward-label` is the label inside it. Read together, it's
`.bottom:hover .reward-label`.

If you wrote `.reward-label { &:hover { color: #ffd257; } }`, that works too, but it's a different thing: the word only
turns gold while the mouse is on the word itself.

To undo it, delete the three lines.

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
    border: 2px solid #c9a15a;
    border-radius: 14px;
    gap: 10px;
    background: #2b2118;

    &:hover {
        background: #4a3827;
    }
    .title {
        color: skyblue;

        .accepted & {
            color: #7be08a;
        }
    }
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

    &:hover {
        background: #f0c865;
    }

    &:active {
        background: #b8862b;
    }

    &:focus-visible {
        outline: 2px solid #f4e9d8;
        outline-offset: 2px;
    }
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

---

## You can now

- keep an element's states in the same rule as its ordinary styles
- tell `&:hover` apart from `:hover`, before it costs you an afternoon
- style an element by what it's inside, with a selector in front of the `&`

---

## Next

Every rule so far has changed an element your Java made. CSS can also add a piece that your Java never did.
[Lesson 10, ::before and ::after: add text and numbers](10-before-and-after.md) numbers the quests, marks the ones that are
done and pins a badge on a panel. Start it with a fresh copy of the starter.
