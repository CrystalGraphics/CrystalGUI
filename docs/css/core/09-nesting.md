---
title: "Nesting: keep an element's rules together"
description: Build an ability bar whose slots jump, glow and show a tip, with everything about a slot in one rule, and learn what & stands for.
sidebar_position: 10
kind: lesson
---

# Nesting: keep an element's rules together

<!-- remake: python tools/studio/studio.py take css/core/09-nesting -->

Look at the ability bar in any game you love. Point at a slot and it jumps up to meet you. A card slides out and tells you what
it does. If it's still cooling down, it's dark, with a slice of light creeping round it. If you haven't unlocked it, it's grey.

That's one little square, and it has a *lot* of rules. If they're spread all over your file, changing the square means going on
a hunt. **CSS lets you put rules inside a rule.** So everything about a slot can live in one place, in one block that says
*here is a slot, and here is everything a slot can do*:

<img src="../../../images/css/core/09-nesting/finished.webp" alt="A clip of an ability bar with five square slots. The pointer moves along them. Fireball jumps up, glows gold and shows a white card that says Burns for 5 seconds. Then Frost ring does the same. Storm is dark, with a lighter slice, and Eclipse is grey and faded. The pointer presses Fight! and the slots' borders turn red" width="640">

**Get ready to:**

- make a slot jump, glow and show its tip, from inside its own rule
- say *this element itself* with `&`
- give it a different look while it's cooling down or locked
- let it notice what's going on around it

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
*slot* twice:

```css
.slot {
    background: #1b2338;
}

.slot .icon {
    font-size: 48px;
}
```

Nested, the second one goes inside the first, and leaves out the part it would repeat:

```css
.slot {
    background: #1b2338;

    .icon {
        font-size: 48px;
    }
}
```

CSS reads the inner rule as `.slot .icon`: an icon anywhere inside a slot. The two versions do exactly the same.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** You'll use states such as `:hover`, which it teaches.
- **A fresh copy of [this lesson's mod](../../../examples/css/core/09-nesting/),** open in the game. This lesson leaves the quest
  board behind: its mod has an app of its own, called *Abilities*. Copy the whole folder to a new place, such as
  `wolfquest-nesting`, start the game from there, and open *Abilities* from the launcher.
- **`src/main/resources/assets/wolfquest/ui/styles/abilities.css`,** open in your editor. You won't touch the Java.

### What's in the mod

Open *Abilities*. There are five slots and a button, and none of them does anything interesting yet:

<img src="../../../images/css/core/09-nesting/start.webp" alt="The ability bar as it starts. Five identical dark slots in a row, with a flame, a snowflake, a lightning bolt, a wolf and a moon, numbered 1 to 5. Under them is a Fight! button" width="640">

The Java builds each slot out of the same pieces:

```java
bar.append(slot("ready", "🔥", "1", "Fireball", "Burns for 5 seconds"),
        slot("ready", "❄️", "2", "Frost ring", "Slows everything"),
        slot("cooling", "⚡", "3", "Storm", "Ready in 8 seconds"),
        // and two more: Call wolf, and Eclipse, which is locked
```

| In the Java | Its class |
|---|---|
| the square itself | `slot`, and also `ready`, `cooling` or `locked` |
| the picture | `icon` |
| the number in the corner | `key` |
| the card with its name and what it does | `tip` |

**The tip is in there already.** The stylesheet hides it with [opacity](../reference/images/filters.md#opacity) at `0`, and puts it `16px` too low. You'll bring it out in
step 4.

<details>
<summary>The whole page, if you'd like to read it</summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class AbilityPage extends UIElement {

    public AbilityPage() {
        addClass("stage");

        UIElement bar = new UIElement();
        bar.addClass("bar");
        bar.append(slot("ready", "🔥", "1", "Fireball", "Burns for 5 seconds"),
                slot("ready", "❄️", "2", "Frost ring", "Slows everything"),
                slot("cooling", "⚡", "3", "Storm", "Ready in 8 seconds"),
                slot("ready", "🐺", "4", "Call wolf", "A friend for a minute"),
                slot("locked", "🌙", "5", "Eclipse", "Opens at level 20"));

        // Each press starts or ends a fight, by giving the whole page the class "fighting" or taking it away
        Button fight = new Button("Fight!");
        fight.addClass("fight");
        fight.onPressed.connect(() -> toggleClass("fighting", !hasClass("fighting")));

        append(bar, fight);
    }

    // One slot: its picture, its key, and a tip that's hidden until somebody writes the CSS for it
    private static UIElement slot(String state, String icon, String key, String name, String does) {
        UIElement tip = new UIElement();
        tip.addClass("tip");
        tip.append(text("tip-name", name), text("tip-text", does));

        UIElement slot = new UIElement();
        slot.addClass("slot");
        slot.addClass(state);
        slot.append(text("icon", icon), text("key", key), tip);
        return slot;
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

## Make a slot come alive

### 1. Say what it does when you point at it

Find `.slot` in `abilities.css`. Normally you'd write a second rule called `.slot:hover` somewhere below it. This time, put it
**inside**, just above the last `}`:

```css
.slot {
    width: 84px; height: 84px;
    align-items: center; justify-content: center;
    border: 3px solid #4d5d85;
    border-radius: 18px;
    background: #1b2338;
    transition: all 0.2s ease-out;

    &:hover {
        border-color: #ffd257;
        background: #4a3827;
        box-shadow: 0 0 22px #ffb938;
        transform: translateY(-10px) scale(1.12);
    }
}
```

The new piece is `&`. **`&` means *me*: the element this rule is about.** You're inside `.slot`, so `&:hover` is read as
`.slot:hover`. *Me, while somebody's pointing at me.*

Inside it, the slot gets a gold border, a warm background and a glow, and it moves up `10px` and grows a little. It does all
that smoothly, because `.slot` already has a [transition](../reference/motion/transitions.md#transition).

Save, and run your mouse along the bar.

**You should see:** each slot hops up, grows and lights up as you reach it, and drops back as you leave. Go on, do it fast.

<img src="../../../images/css/core/09-nesting/step-1.webp" alt="A clip of the ability bar. As the pointer moves along it, each slot it reaches jumps up, grows and glows gold, then drops back" width="640">

**If you don't:** check that the `&:hover` block is above `.slot`'s own last `}`. If it's below, it's outside the rule, and
there's nobody for `&` to be.

### 2. Take the & away

It's only one character, so it's tempting to leave it out. **Try it, because what happens is funny, and you'll want to
recognise it.** Delete the `&`:

```css
.slot {
    width: 84px; height: 84px;
    align-items: center; justify-content: center;
    border: 3px solid #4d5d85;
    border-radius: 18px;
    background: #1b2338;
    transition: all 0.2s ease-out;

    :hover {
        border-color: #ffd257;
        background: #4a3827;
        box-shadow: 0 0 22px #ffb938;
        transform: translateY(-10px) scale(1.12);
    }
}
```

Before you save, guess what will jump.

**You should see:** the slot stays where it is, **and its picture jumps out of it**, with a gold box of its own.

<img src="../../../images/css/core/09-nesting/step-2.webp" alt="A clip of the ability bar. The pointer moves onto the flame in the first slot. The slot stays still, and the flame jumps up inside it with a glowing brown box behind it" width="640">

Here's why. A rule inside another rule means *something inside me*, unless you say otherwise. So `:hover` alone was read as
`.slot :hover`, with a space: **anything inside a slot that's being pointed at.** You were pointing at the picture, so the
picture jumped.

**If you don't:** if the whole slot still jumps, the `&` is still there.

### 3. Put it back

```css
.slot {
    width: 84px; height: 84px;
    align-items: center; justify-content: center;
    border: 3px solid #4d5d85;
    border-radius: 18px;
    background: #1b2338;
    transition: all 0.2s ease-out;

    &:hover {
        border-color: #ffd257;
        background: #4a3827;
        box-shadow: 0 0 22px #ffb938;
        transform: translateY(-10px) scale(1.12);
    }
}
```

**You should see:** whole slots, jumping like they should.

**If you don't:** check that the `&` is hard against the colon. `& :hover`, with a space between them, is the same as leaving
it out.

That's the mistake to watch for with nesting, and you've already made it. **`&:hover` is *me, hovered*. `:hover` is
*whatever's hovered inside me*.**

---

## Put rules inside rules inside rules

### 4. Slide out the tip

Sometimes *something inside me* is exactly what you want. While a slot is pointed at, the **tip inside it** should appear. So
that's a rule inside the hover, which is inside the slot:

```css
.slot {
    width: 84px; height: 84px;
    align-items: center; justify-content: center;
    border: 3px solid #4d5d85;
    border-radius: 18px;
    background: #1b2338;
    transition: all 0.2s ease-out;

    &:hover {
        border-color: #ffd257;
        background: #4a3827;
        box-shadow: 0 0 22px #ffb938;
        transform: translateY(-10px) scale(1.12);

        .tip {
            opacity: 1;
            transform: translateY(0px);
        }
    }
}
```

Read it from the outside in, like opening a set of boxes: *a slot... while it's pointed at... the tip in it.* No `&` this time,
because the tip isn't the slot. It's in the slot.

The tip starts see-through and `16px` too low. Now, while you point, it's solid and in place. Its own `transition` turns that
into a slide.

**You should see:** a white card slides up out of each slot and tells you what it does. Try all five.

<img src="../../../images/css/core/09-nesting/step-4.webp" alt="A clip of the ability bar. The pointer reaches Fireball, which jumps up, and a white card slides up above it: Fireball, Burns for 5 seconds. At Call wolf, the card says A friend for a minute" width="640">

**If you don't:** if nothing slides out, check that `.tip` is inside the `&:hover` braces. Count them: the block ends with two
closing braces, then the slot's own.

**That's a proper ability bar.** A stylesheet without nesting would need a rule called `.slot:hover .tip`, living somewhere
else.

### 5. Bring the rest of the slot home

Two rules are still living outside: `.slot .icon` and `.slot .key`. They're about slots, and they even say so. Delete both of
them, and write them inside, above the hover:

```css
.slot {
    width: 84px; height: 84px;
    align-items: center; justify-content: center;
    border: 3px solid #4d5d85;
    border-radius: 18px;
    background: #1b2338;
    transition: all 0.2s ease-out;

    .icon {
        font-size: 48px;
        transition: all 0.2s ease-out;
    }

    .key {
        position: absolute; right: 7px; bottom: 2px;
        color: #94a3b8;
        font-size: 15px;
    }

    &:hover {
        border-color: #ffd257;
        background: #4a3827;
        box-shadow: 0 0 22px #ffb938;
        transform: translateY(-10px) scale(1.12);

        .tip {
            opacity: 1;
            transform: translateY(0px);
        }
    }
}
```

**You should see:** no change. **That's right.** You've moved two rules, and moving house doesn't change who you are.

**If you don't:** if the numbers have jumped to the middle of their slots, `.key` didn't make it inside.

Now scroll through `.slot` from top to bottom. What it looks like, what's in it, what it does. If a friend wants this ability
bar in their own mod, you know exactly what to copy.

---

## Give it more than one look

### 6. Show what's cooling down

*Storm* was used a moment ago, so the Java gave its slot a second class, `cooling`. We want a rule for *me, when I'm also
cooling*. You know how to say *me*:

```css
.slot {
    width: 84px; height: 84px;
    align-items: center; justify-content: center;
    border: 3px solid #4d5d85;
    border-radius: 18px;
    background: #1b2338;
    transition: all 0.2s ease-out;

    .icon {
        font-size: 48px;
        transition: all 0.2s ease-out;
    }

    .key {
        position: absolute; right: 7px; bottom: 2px;
        color: #94a3b8;
        font-size: 15px;
    }

    &:hover {
        border-color: #ffd257;
        background: #4a3827;
        box-shadow: 0 0 22px #ffb938;
        transform: translateY(-10px) scale(1.12);

        .tip {
            opacity: 1;
            transform: translateY(0px);
        }
    }

    &.cooling {
        background: conic-gradient(#0c101c 0deg 220deg, #3a4a75 220deg);

        .icon {
            opacity: 0.35;
        }
    }
}
```

`&.cooling`, with nothing between, is a slot that **also** has the class `cooling`. The `conic-gradient` goes round like the
hands of a clock: dark for the first `220` degrees, then lighter for the rest. And there's a rule inside again, which fades the
picture.

**You should see:** Storm turns dark, with a lighter slice, like a clock that's nearly back to the top.

<img src="../../../images/css/core/09-nesting/step-6.webp" alt="The ability bar. The third slot, Storm, is mostly dark with a lighter blue slice at the top left, and its lightning bolt is faded" width="640">

**If you don't:** check that there's no space in `&.cooling`. With a space, you'd be asking for something cooling *inside* a
slot.

### 7. Show what's locked

One more class, and only two lines:

```css
.slot {
    width: 84px; height: 84px;
    align-items: center; justify-content: center;
    border: 3px solid #4d5d85;
    border-radius: 18px;
    background: #1b2338;
    transition: all 0.2s ease-out;

    .icon {
        font-size: 48px;
        transition: all 0.2s ease-out;
    }

    .key {
        position: absolute; right: 7px; bottom: 2px;
        color: #94a3b8;
        font-size: 15px;
    }

    &:hover {
        border-color: #ffd257;
        background: #4a3827;
        box-shadow: 0 0 22px #ffb938;
        transform: translateY(-10px) scale(1.12);

        .tip {
            opacity: 1;
            transform: translateY(0px);
        }
    }

    &.cooling {
        background: conic-gradient(#0c101c 0deg 220deg, #3a4a75 220deg);

        .icon {
            opacity: 0.35;
        }
    }

    &.locked {
        filter: grayscale(1);
        opacity: 0.45;
    }
}
```

`grayscale(1)` takes every bit of colour out of an element and everything in it, so you don't have to think of a grey for each
thing.

**You should see:** *Eclipse* turns grey and fades back. Point at it and it still tells you how to open it.

<img src="../../../images/css/core/09-nesting/step-7.webp" alt="The ability bar. The fifth slot, Eclipse, is grey and faded, while the other slots keep their colours" width="640">

**If you don't:** if it's the whole bar that's grey, `&.locked` is outside `.slot`.

---

## Notice what's going on around you

### 8. Turn red in a fight

So far the slot has looked at itself, and at what's inside it. Here's the clever one: it can also look **out**.

Press **Fight!** Nothing happens yet, but Java has given the whole page the class `fighting`. We'd like every slot to turn red
while that lasts. It's a rule *about the slot*, so it belongs in the slot. But the thing that decides is around it.

Put `fighting` **in front of** the `&`:

```css
.slot {
    width: 84px; height: 84px;
    align-items: center; justify-content: center;
    border: 3px solid #4d5d85;
    border-radius: 18px;
    background: #1b2338;
    transition: all 0.2s ease-out;

    .icon {
        font-size: 48px;
        transition: all 0.2s ease-out;
    }

    .key {
        position: absolute; right: 7px; bottom: 2px;
        color: #94a3b8;
        font-size: 15px;
    }

    &:hover {
        border-color: #ffd257;
        background: #4a3827;
        box-shadow: 0 0 22px #ffb938;
        transform: translateY(-10px) scale(1.12);

        .tip {
            opacity: 1;
            transform: translateY(0px);
        }
    }

    &.cooling {
        background: conic-gradient(#0c101c 0deg 220deg, #3a4a75 220deg);

        .icon {
            opacity: 0.35;
        }
    }

    &.locked {
        filter: grayscale(1);
        opacity: 0.45;
    }

    .fighting & {
        border-color: #ff5b5b;
        box-shadow: 0 0 16px #ff2d2d;
    }
}
```

`&` is still *me*, so `.fighting &` says ***me, when I'm inside something that's fighting***. What's in front of the `&` is
what's around you.

**You should see:** press **Fight!** and the bar goes to red alert. Only *Eclipse* stays out of it, because `grayscale(1)` takes
the red away too. Press the button again, and everyone calms down.

<img src="../../../images/css/core/09-nesting/step-8.webp" alt="A clip of the ability bar. The pointer presses Fight!, and every slot but the locked one gets a red border and a red glow at once. It presses again, and they go back to normal" width="640">

**If you don't:** check for the space between `.fighting` and the `&`. Without it, you've asked for a slot that's fighting
itself.

**One class on the page, one rule in the slot, and the whole bar reacts.** You could do the same for *frozen*, *poisoned* or
*underwater*.

---

## Every way to nest

For looking up later. Each row is something you can write inside `.slot { }`:

| Inside `.slot`, you write | CSS reads it as | Which is |
|---|---|---|
| `.icon` | `.slot .icon` | an icon anywhere inside a slot |
| `> .icon` | `.slot > .icon` | an icon directly inside a slot |
| `&:hover` | `.slot:hover` | the slot, while it's pointed at |
| `:hover` | `.slot :hover` | anything inside the slot that's pointed at |
| `&.cooling` | `.slot.cooling` | a slot that's also cooling |
| `.fighting &` | `.fighting .slot` | a slot that's inside something fighting |
| `&:hover .tip` | `.slot:hover .tip` | the tip, while its slot is pointed at |

**Nesting doesn't change who wins.** A nested rule counts exactly as it would if you'd written it out in full, and if two are
even, the lower one still wins. [Lesson 6, The cascade: decide which rule wins](06-cascade.md) has the whole story.

`@media` and the other at-rules with conditions can go inside a rule too. [Nesting](../reference/at-rules/nesting.md) has
those, and how deep you can go.

---

## Try it yourself

1. A locked slot still jumps when you point at it, which looks like a promise it can't keep. Make it **stay down**, but still
   show its tip.
2. Make the slot's **number** turn gold while the slot is pointed at.

Write both inside `.slot`.

<details>
<summary>Answer: a locked slot stays down</summary>

```css
.slot {
    &.locked:hover {
        transform: none;
    }
}
```

Put the inner block inside your own `.slot`, below `&.locked`.

**You should see:** *Eclipse* stays in its place when you point at it, and its tip still slides out.

You can join as many conditions to the `&` as you like. This one reads *me, locked **and** pointed at*. It's more particular
than `&:hover`, so it wins.

</details>

<details>
<summary>Answer: a golden number</summary>

```css
.slot {
    &:hover .key {
        color: #ffd257;
    }
}
```

**You should see:** the little number lights up with its slot.

The thing being pointed at is the slot, and the thing changing is the number inside it. You could also have put `.key { }`
inside your `&:hover` block, next to `.tip`. They're the same.

</details>

---

## The finished files

This lesson's mod with every step in it. Only `abilities.css` changed.

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/abilities.css</code></summary>

```css
/* An ability bar that doesn't do anything yet */

.stage {
    width: 100%; height: 100%;
    align-items: center; justify-content: center;
    gap: 26px;
    padding-top: 70px;
    background: linear-gradient(to bottom, #2b3758, #141a2b);
}

.bar {
    flex-direction: row;
    gap: 14px;
}

.slot {
    width: 84px; height: 84px;
    align-items: center; justify-content: center;
    border: 3px solid #4d5d85;
    border-radius: 18px;
    background: #1b2338;
    transition: all 0.2s ease-out;

    .icon {
        font-size: 48px;
        transition: all 0.2s ease-out;
    }

    .key {
        position: absolute; right: 7px; bottom: 2px;
        color: #94a3b8;
        font-size: 15px;
    }

    &:hover {
        border-color: #ffd257;
        background: #4a3827;
        box-shadow: 0 0 22px #ffb938;
        transform: translateY(-10px) scale(1.12);

        .tip {
            opacity: 1;
            transform: translateY(0px);
        }
    }

    &.cooling {
        background: conic-gradient(#0c101c 0deg 220deg, #3a4a75 220deg);

        .icon {
            opacity: 0.35;
        }
    }

    &.locked {
        filter: grayscale(1);
        opacity: 0.45;
    }

    .fighting & {
        border-color: #ff5b5b;
        box-shadow: 0 0 16px #ff2d2d;
    }
}

.tip {
    position: absolute; left: -46px; bottom: 100px;
    width: 176px;
    align-items: center;
    padding: 10px;
    border-radius: 12px;
    background: #f8fafc;
    opacity: 0;
    transform: translateY(16px);
    transition: all 0.2s ease-out;
}

.tip-name {
    color: #1b2338;
    font-size: 18px; font-weight: bold;
}

.tip-text {
    color: #475569;
    font-size: 14px;
}

.fight {
    width: 120px; height: 40px;
    border-radius: 20px;
    background: #39456b;
    color: #f8fafc;
    font-size: 18px; font-weight: bold;
}
```

</details>

---

## You can now

- keep everything about one element in one rule
- tell `&:hover` apart from `:hover`, before it costs you an afternoon
- give an element as many looks as it needs, such as *cooling* and *locked*
- style an element by what it's inside, with a selector in front of the `&`

---

## Next

Every rule so far has changed an element that your Java made. But CSS can add pieces your Java has never heard of.
[Lesson 10, ::before and ::after: add text and numbers](10-before-and-after.md) uses them to fill a shop with price tags,
ribbons and speech bubbles.
