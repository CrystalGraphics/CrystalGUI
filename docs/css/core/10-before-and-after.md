---
title: "::before and ::after: add text and numbers"
description: Fill a shop with price gems, a SALE ribbon, numbered steps and a SOLD stamp, all from CSS.
sidebar_position: 11
kind: lesson
---

# ::before and ::after: add text and numbers

<!-- remake: python tools/studio/studio.py take css/core/10-before-and-after -->

A shop without its stickers is only a cupboard. What makes you stop and look is everything stuck *on top* of the goods: the
little gem by the price, the red **SALE** ribbon, the *3* that says there are only three left, and the big **SOLD** stamp on the
one you wanted.

You could make every one of those in Java, and then keep them all up to date. Or you could let the stylesheet stick them on.
**`::before` and `::after` are stickers.** Any element can have one of each, and your Java never has to know:

<img src="../../../images/css/core/10-before-and-after/finished.webp" alt="A shop window. A sword has a tilted red SALE ribbon across its corner, and a white 3 in a circle on the other. A potion has a 12 and a shield has a 1. Each price has a blue gem in front of it. Below, a wolf says Everything must go! in a speech bubble that points at him, beside three lines numbered 1, 2 and 3 in gold circles" width="700">

**Not one of those stickers is in the Java.** Without the stylesheet you're about to write, it's just the cupboard:

<img src="../../../images/css/core/10-before-and-after/start.webp" alt="The same shop as it starts. Three plain cards with a sword, a potion and a shield, each with a name, a green number and a Buy button. Below, a wolf beside a plain white box of words, and three plain lines of text" width="700">

**Get ready to:**

- put a gem in front of every price with `::before`
- tie a ribbon across a corner with `::after`
- show a number from your Java, and make a list that counts itself
- draw shapes that aren't there, such as the tail of a speech bubble

---

## Where you'd use it

For the little extras that aren't worth an element of their own. The ticks, the dots, the arrows and the quote marks here are all
from CSS. None of them is in the Java:

<p><img src="../../../images/css/core/10-before-and-after/make.webp" alt="Four small game UIs. A list of objectives with green ticks in front of the finished ones. A friends list with a green or grey dot on each wolf picture. A trail of places, Home, Forest, Den, with arrows between them. A villain's words between two big red quote marks" width="880"></p>

- **`.task::before`:** a tick on what's done, and a dot on what isn't.
- **`.face::after`:** who's playing, and who isn't.
- **`.place:not(:last-child)::after`:** an arrow after every place but the last.
- **`.quote::before and ::after`:** a big quote mark at each end.

<details>
<summary>The CSS for these</summary>

**`.task::before`**

```css
.col { width: 220px; gap: 14px; }
.task {
    flex-direction: row; align-items: center; gap: 12px;
}
.task text { font-size: 19px; }
.task::before {
    width: 26px;
    color: #7c8798;
    font-size: 24px; text-align: center;
    content: "•";
}
.task.done::before {
    color: #54d98c;
    font-weight: bold;
    content: "✓";
}
.task.done text { color: #94a3b8; }
```

**`.face::after`**

```css
.col { width: 190px; gap: 12px; }
.f {
    flex-direction: row; align-items: center; gap: 16px;
}
.f text { font-size: 21px; }
.face {
    width: 50px; height: 50px;
    align-items: center; justify-content: center;
    border-radius: 25px; background: #1d2431;
}
.face text { font-size: 30px; }
.face::after {
    position: absolute; right: -2px; bottom: -2px;
    width: 18px; height: 18px;
    border: 3px solid #2b3445; border-radius: 9px; background: #64748b;
    content: "";
}
.on .face::after { background: #54d98c; }
```

**`.place:not(:last-child)::after`**

```css
.row {
    flex-direction: row;
    padding: 12px 14px;
    border-radius: 14px; background: #1d2431;
}
.place { font-size: 17px; color: #94a3b8; }
.place:not(:last-child)::after { content: "  ›  "; color: #ffb938; }
.place:last-child { color: white; font-weight: bold; }
```

**`.quote::before and ::after`**

```css
.quote {
    width: 220px;
    align-items: center; gap: 4px;
    padding: 10px;
}
.quote text { font-size: 19px; font-style: italic; }
.quote::before, .quote::after {
    height: 40px;
    color: #ff5b6e;
    font-size: 70px; font-weight: bold; line-height: 70px;
}
.quote::before { content: "“"; align-self: flex-start; }
.quote::after { content: "”"; align-self: flex-end; }
```

</details>

---

## A sticker isn't part of the jar

A shop assistant sticks a price label on a jar of honey. The label is right there in front of you and you can read it. But ask
what's in the jar, and nobody says *honey and a label*.

CSS can stick labels on your elements in the same way. **`::before` is stuck on in front of what's in an element, and `::after`
comes after it.** Your Java didn't make them and can't see them. They're there because a rule says so. CSS calls a sticker like
this a **pseudo-element**, *pseudo* meaning *sort of*, and you write one with two colons:

```text
.price::before
 └─┬─┘ └──┬───┘
   │      the sticker in front of what's in it
   which elements
```

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **A fresh copy of [this lesson's mod](../../../examples/css/core/10-before-and-after/),** open in the game. This lesson leaves the quest
  board behind: its mod has an app of its own, called *Shop*. Copy the whole folder to a new place, such as
  `wolfquest-before`, start the game from there, and open *Shop* from the launcher.
- **`src/main/resources/assets/wolfquest/ui/styles/shop.css`,** open in your editor. You won't touch the Java.

These are the names you'll need from the Java:

| On the screen | Its class |
|---|---|
| a card | `item`, and the sword's is also `sale` |
| the picture on it | `picture`, inside `art` |
| its price | `price` |
| what the wolf says | `bubble` |
| each line of help | `line`, and all three are inside `help` |

<details>
<summary>The whole page, if you'd like to read it</summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class ShopPage extends UIElement {

    // How many of an item there are. Giving it a name here is what lets CSS read it
    private static final Attribute<String> COUNT = Attribute.of("count", String.class, "");

    public ShopPage() {
        addClass("shop");

        UIElement sword = item("🗡️", "Moonfang", "250", "3");
        sword.addClass("sale");

        UIElement items = new UIElement();
        items.addClass("items");
        items.append(sword, item("🧪", "Wolf tonic", "40", "12"), item("🛡️", "Oak shield", "90", "1"));

        UIElement help = new UIElement();
        help.addClass("help");
        help.append(text("line", "Pick something you like"), text("line", "Press Buy"), text("line", "Try not to lose it"));

        UIElement keeper = new UIElement();
        keeper.addClass("keeper");
        UIElement bubble = new UIElement();
        bubble.addClass("bubble");
        bubble.append(text("words", "Everything must go!"));
        keeper.append(text("face", "🐺"), bubble);

        UIElement bottom = new UIElement();
        bottom.addClass("bottom");
        bottom.append(keeper, help);

        append(items, bottom);
    }

    private static UIElement item(String picture, String name, String price, String count) {
        UIElement art = new UIElement();
        art.addClass("art");
        art.append(text("picture", picture));

        Button buy = new Button("Buy");
        buy.addClass("buy");

        UIElement item = new UIElement();
        item.addClass("item");
        item.set(COUNT, count);
        item.append(art, text("name", name), text("price", price), buy);

        buy.onPressed.connect(() -> item.addClass("sold"));
        return item;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }
}
```

</details>

---

## Stick on some words

### 1. Put a gem on every price

`250` what? Coins? Wolves? Add this to the end of `shop.css`:

```css
.price::before {
    content: "💎 ";
}
```

**[content](../reference/selectors/pseudo-elements.md#content) is what's on the sticker**, in quotes. The space before the last quote is part of it, so the gem doesn't touch the
number.

**You should see:** a blue gem in front of all three prices. You wrote one rule, and you'd have written the same one for three
hundred items.

<img src="../../../images/css/core/10-before-and-after/step-1.webp" alt="The three cards. In front of each green price there's now a blue gem" width="700">

**If you don't:** check for two colons, and no space before them. `.price ::before` asks for stickers on things *inside* a
price.

### 2. Put SALE on the sword

The sword's card has the class `sale`. Its sticker can go at the other end, with `::after`:

```css
.sale::after {
    content: "SALE";
    padding: 4px 18px;
    background: #e6455a;
    color: white;
    font-size: 17px; font-weight: bold;
}
```

A sticker can have its own colours, its own size and its own space, like any element.

**You should see:** a red label that says **SALE**, at the very bottom of the sword's card, under **Buy**. The cards have
had to grow to fit it. That's `::after`: it comes after everything else in there.

<img src="../../../images/css/core/10-before-and-after/step-2.webp" alt="The three cards. They've got taller, because there's a red SALE label at the bottom of the sword's card, under its Buy button" width="700">

**If you don't:** if there's no label at all, check the `content` line. **A sticker with no `content` doesn't exist**, however
well it's dressed.

It's a fine label. It isn't a *ribbon*.

### 3. Tie it across the corner

Two things make a ribbon: it sits **on** the card, not in it, and it's crooked.

```css
.sale::after {
    content: "SALE";
    position: absolute; top: 14px; right: -18px;
    padding: 4px 18px;
    background: #e6455a;
    color: white;
    font-size: 17px; font-weight: bold;
    box-shadow: 0 4px 8px #00000080;
    transform: rotate(14deg);
}
```

| Line | What it does |
|---|---|
| `position: absolute;` | lifts it out of the card's layout, so nothing has to make room for it |
| `top: 14px; right: -18px;` | pins it `14px` from the top, and `18px` **past** the right edge. That's what the minus is for |
| `transform: rotate(14deg);` | tilts it |
| [box-shadow](../reference/borders/box-shadow.md#box-shadow) | puts a shadow under it, so it looks like it's on top |

**You should see:** a red ribbon hanging off the corner of the sword, and cards that are back to their proper size.

<img src="../../../images/css/core/10-before-and-after/step-3.webp" alt="The three cards. A tilted red SALE ribbon with a shadow sticks out past the top right corner of the sword's card" width="700">

**If you don't:** if the ribbon isn't on the card at all, look for the minus in `right: -18px`.

**You'll use that trick for years.** *New* badges, unread dots, crowns on the winner: they're all a sticker with
`position: absolute`.

---

## Stick on things that change

### 4. Show how many are left

The Java knows how many of each item there are, and has written it on the card, in an **attribute** called `count`:

```java
item.set(COUNT, count);
```

An attribute is a note pinned to an element. Nobody can see it, but **`attr()` reads it out**. Let's put it in the other
corner, in a circle:

```css
.item::before {
    content: attr(count);
    position: absolute; top: -12px; left: -12px;
    min-width: 34px; height: 34px;
    padding: 0 8px;
    border-radius: 17px;
    background: #f8fafc;
    color: #2a2350;
    font-size: 19px; font-weight: bold;
    line-height: 34px; text-align: center;
}
```

`.item::before` and `.sale::after` are both on the sword's card now. That's fine. **An element can have one of each.**

**You should see:** a white circle on every card, with *3*, *12* and *1*. When the Java changes the note, the circle changes
with it.

<img src="../../../images/css/core/10-before-and-after/step-4.webp" alt="The three cards. Each has a white circle on its top left corner: 3 on the sword, 12 on the potion and 1 on the shield" width="700">

**If you don't:** if the circles are empty, check the word in the brackets. It has to be the attribute's name, `count`, with no
quotes.

### 5. Let a list count itself

Now the wolf's three lines of advice. They'd look better numbered. You could type *1*, *2* and *3* in the Java, but then
somebody adds a line at the top and every number is wrong.

CSS can count for you. It needs three things, and they're three lines:

```css
.help {
    gap: 8px;
    counter-reset: step;
}

.line::before {
    counter-increment: step;
    content: counter(step) " ";
    color: #ffb938;
    font-weight: bold;
}
```

| Line | What it says |
|---|---|
| `counter-reset: step;` | on the list: *start counting, from 0, and call it `step`* |
| `counter-increment: step;` | on each line: *one more* |
| `content: counter(step) " ";` | *write down what we've got to* |

**You should see:** *1*, *2* and *3*, in gold.

<img src="../../../images/css/core/10-before-and-after/step-5.webp" alt="The bottom of the shop. The three lines of help are numbered 1, 2 and 3 in gold" width="360">

**If you don't:** the name has to be the same in all three places. `counter(steps)`, with an `s`, is a different counter.

**Now break it.** Add this to the end of the file for a moment, and guess what the second line's number will be:

```css
.line:first-child {
    display: none;
}
```

The first line vanishes, and *Press Buy* becomes **1**. Try doing that with numbers you typed yourself. Take those three lines
out again, and it's back to *2*.

---

## Stick on shapes

### 6. Give the bubble a tail

A speech bubble without a tail is only a rectangle. But you can't type a triangle. So here's a trick that has been used a million
times: **take a little square, turn it on its corner, and hide half of it behind the bubble.**

A sticker doesn't have to say anything. `content: ""` is an empty one, for when all you want is a shape:

```css
.bubble::before {
    content: "";
    position: absolute; left: -9px; top: 12px;
    width: 20px; height: 20px;
    background: #f8fafc;
    transform: rotate(45deg);
}
```

It's a `20px` square, the same white as the bubble. Turned `45deg`, its corner points left. It hangs `9px` over the edge, so
half of it shows and the rest melts into the bubble.

**You should see:** the bubble points at the wolf. He's talking!

<img src="../../../images/css/core/10-before-and-after/step-6.webp" alt="The wolf and his speech bubble up close. The white bubble has a pointed tail on its left side, aimed at him" width="400">

**If you don't:** if nothing's there, the empty quotes are missing. *Nothing in quotes* is something. *No `content`* is nothing.

### 7. Stamp it SOLD

One more, and this one answers the player. When somebody presses **Buy**, the Java gives that card the class `sold`. So you can
write a sticker that **only exists on cards that are sold**:

```css
.sold .art::after {
    content: "SOLD";
    position: absolute; top: 24px; left: -18px;
    padding: 2px 14px;
    border: 4px solid #ff5b6e;
    border-radius: 10px;
    background: #2a2350dd;
    color: #ff5b6e;
    font-size: 30px; font-weight: bold;
    transform: rotate(-16deg);
}

.sold .picture {
    opacity: 0.35;
}
```

It's on `.art`, the element around the picture, so it lands right across it. Why not on the card? Because the sword's card has
already used its `::before` and its `::after`. When you run out of stickers, use the element next door.

**You should see:** press **Buy** on anything, and it's stamped. Press them all.

<img src="../../../images/css/core/10-before-and-after/step-7.webp" alt="A clip of the shop. The pointer presses Buy on the potion, its picture fades, and a tilted red SOLD stamp appears across it" width="700">

**If you don't:** check the space between `.sold` and `.art`. The card is sold, and the picture is inside the card.

**Count what you've added:** three gems, a ribbon, three circles, three numbers, a tail and up to three stamps. Then count the
lines of Java you wrote.

---

## Other pieces you can style

`::before` and `::after` are there because you ask for them. A few more exist already, because an element draws them itself.
They're written in the same way, and don't need any `content`:

| Write | The piece it styles | Where it's explained in full |
|---|---|---|
| `::before`, `::after` | the two you add | [Pseudo-elements](../reference/selectors/pseudo-elements.md#before-and-after) |
| `::placeholder` | the grey hint in an empty text box | [Pseudo-elements](../reference/selectors/pseudo-elements.md#placeholder) |
| `::selection` | the letters a player has selected in a text box | [Pseudo-elements](../reference/selectors/pseudo-elements.md#selection) |
| `::backdrop` | the sheet that dims everything behind a dialog that has to be answered | [Pseudo-elements](../reference/selectors/pseudo-elements.md#backdrop) |
| `::marker` | the bullet or number of a list item | [Lists](../reference/layout/flow/lists.md#marker-pseudo-element) |
| `::highlight()` | a range of text that your Java marks and names, such as search matches. The name goes in the brackets | [Use ::highlight() to style some of the words in a text](../styling/style-some-words-with-highlight.md) |
| `::part()` | a part of one of CrystalGUI's elements | [Lesson 11, Parts: style the pieces inside an element](11-parts.md) |

A counter can do more than *1, 2, 3*: letters, Roman numerals, numbers inside numbers, or symbols of your own.
[Counters and quotes](../reference/selectors/counters-and-quotes.md) has those.

**On a piece of text, a sticker is more of the same text.** It can have its own colour and style, as your gems and numbers do,
but it can't have a box, a position or a tilt. Put those on a container, as you did with the ribbon.

---

## Try it yourself

1. Wolf tonic is the shop's bestseller. Put a **🔥** on the top right corner of the **second** card, at `40px`.
2. Make the numbers in the help say *Step 1:*, *Step 2:* and *Step 3:*.

<details>
<summary>Answer: a flame on the bestseller</summary>

```css
.item:nth-child(2)::after {
    content: "🔥";
    position: absolute; top: -24px; right: -14px;
    font-size: 40px;
}
```

**You should see:** a flame burning on the corner of the potion.

It's the ribbon from step 3 with a different word in it. A picture that's really a letter, such as an emoji, can go in
`content` like any other text.

<img src="../../../images/css/core/10-before-and-after/try-it-1.webp" alt="The three cards. The potion in the middle has a big flame on its top right corner" width="700">

</details>

<details>
<summary>Answer: Step 1:</summary>

```css
.line::before {
    counter-increment: step;
    content: "Step " counter(step) ": ";
    color: #ffb938;
    font-weight: bold;
}
```

**You should see:** *Step 1: Pick something you like*, and so on.

`content` takes as many pieces as you like, one after another, with a space between them.

</details>

---

## The finished files

This lesson's mod with every step in it. Only `shop.css` changed.

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/shop.css</code></summary>

```css
/* A shop with nothing but the goods */

.shop {
    width: 100%; height: 100%;
    align-items: center; justify-content: center;
    gap: 34px;
    background: linear-gradient(to bottom, #2a2350, #141022);
}

.items {
    flex-direction: row;
    gap: 34px;
}

.item {
    width: 172px;
    align-items: center;
    gap: 6px;
    padding: 18px 14px 14px;
    border: 2px solid #5b4d94;
    border-radius: 20px;
    background: linear-gradient(to bottom, #443a75, #2a2350);
}

.picture {
    font-size: 80px;
}

.name {
    color: #f8fafc;
    font-size: 21px; font-weight: bold;
}

.price {
    color: #7be08a;
    font-size: 20px;
}

.buy {
    width: 110px; height: 36px;
    margin-top: 6px;
    border-radius: 18px;
    background: #ffb938;
    color: #3b2300;
    font-size: 18px; font-weight: bold;
}

.bottom {
    flex-direction: row;
    align-items: center;
    gap: 60px;
}

.keeper {
    flex-direction: row;
    align-items: center;
    gap: 22px;
}

.face {
    font-size: 70px;
}

.bubble {
    padding: 10px 18px;
    border-radius: 10px;
    background: #f8fafc;
}

.words {
    color: #2a2350;
    font-size: 19px; font-weight: bold;
}

.help {
    gap: 8px;
    counter-reset: step;
}

.line {
    color: #d9d2f5;
    font-size: 17px;
}

.price::before {
    content: "💎 ";
}

.sale::after {
    content: "SALE";
    position: absolute; top: 14px; right: -18px;
    padding: 4px 18px;
    background: #e6455a;
    color: white;
    font-size: 17px; font-weight: bold;
    box-shadow: 0 4px 8px #00000080;
    transform: rotate(14deg);
}

.item::before {
    content: attr(count);
    position: absolute; top: -12px; left: -12px;
    min-width: 34px; height: 34px;
    padding: 0 8px;
    border-radius: 17px;
    background: #f8fafc;
    color: #2a2350;
    font-size: 19px; font-weight: bold;
    line-height: 34px; text-align: center;
}

.line::before {
    counter-increment: step;
    content: counter(step) " ";
    color: #ffb938;
    font-weight: bold;
}

.bubble::before {
    content: "";
    position: absolute; left: -9px; top: 12px;
    width: 20px; height: 20px;
    background: #f8fafc;
    transform: rotate(45deg);
}

.sold .art::after {
    content: "SOLD";
    position: absolute; top: 24px; left: -18px;
    padding: 2px 14px;
    border: 4px solid #ff5b6e;
    border-radius: 10px;
    background: #2a2350dd;
    color: #ff5b6e;
    font-size: 30px; font-weight: bold;
    transform: rotate(-16deg);
}

.sold .picture {
    opacity: 0.35;
}
```

</details>

---

## You can now

- stick words, pictures and numbers on an element from CSS
- pin a badge or a ribbon to any corner
- make a list that counts itself, and stays right when it changes
- draw a shape with an empty sticker
- have a sticker appear when something happens

---

## Next

You've dressed up elements that were yours. CrystalGUI gives you some ready-made ones too, such as sliders, checkboxes and
dropdowns, and they come with pieces inside that you didn't make. [Lesson 11, Parts: style the pieces inside an
element](11-parts.md) shows you how to reach them. It goes back to the quest board, so start from a fresh copy of the starter.
