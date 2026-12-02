---
title: Use opacity and transforms to fade, move, turn and scale elements
description: Fan out a hand of cards, lift one up when players point at it, and fade the ones they can't use.
sidebar_position: 9
kind: task
---

# Use opacity and transforms to fade, move, turn and scale elements

**Opacity** is how solid an element is. If you lower it, you can see through the element and everything inside it, like
a ghost. A **transform** moves, turns, slants or changes the size of an element and everything inside it. Changing the
size is also called *scaling*.

Neither of them changes how much space an element takes up, so **the elements around it stay where they are**. If you
made a card bigger with `width` and `height` instead, it would push the other cards out of the way. After a transform,
players click the element where they see it.

Use opacity to show that players can't use something yet, or to make it fade in or out. Use a transform when an element
needs to move, turn or grow without moving anything else, such as a card that lifts up when players point at it.

Each one has a CSS property with the same name: **`opacity`** and **`transform`**. A transform uses functions, such as
`rotate(...)` to turn an element and `scale(...)` to change its size.

---

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../CGUI_SETUP.md#one-version) if you haven't yet.
  You only need the *One version* section. [The CSS home page](../README.md) says which version of CrystalGUI these
  pages need.
- **The basics of CSS.** You'll use classes, rows, `:hover` and transitions, and choose elements inside other elements.
  If any of those are new, [Introduction to CSS](../introduction/1-introduction-to-css.md) covers them.

---

## The whole example

This makes a *Spell cards* window, with three cards fanned out like a hand of cards. When players point at a card, it
straightens up, lifts and gets bigger. The last card is faded, because it's locked. Clicking the cards doesn't cast any
spells. **Do you already have an app with a page that fills its window?** Use that app instead. Use the CSS below as a
guide, and change its classes to match your own elements.

Put the styles in `src/main/resources/assets/mymod/ui/styles/spell-cards.css`:

```css
.table {
    width: 100%;
    height: 100%;
    padding: 70px 24px 24px;                                    /* leaves space above the cards */
    align-items: center;
    background: #24352b;
}

.hand {
    flex-direction: row;
    gap: 6px;
}

.holder {
    width: 96px;
    height: 140px;
}

.card {
    width: 100%;
    height: 100%;
    padding: 12px;
    gap: 8px;
    align-items: center;
    border: 2px solid #8a6a3a;
    border-radius: 10px;
    color: #2b1d0c;
    background: #e6cf8b;
    transform-origin: bottom;                                   /* turn and grow from the bottom */
    transition: transform 0.2s ease-out;
}

.picture {
    width: 64px;
    height: 64px;
}

.left .card {
    transform: translateY(8px) rotate(-8deg) scale(1);          /* lower, and turned to the left */
}

.middle .card {
    transform: translateY(0) rotate(0deg) scale(1);             /* in its normal position */
}

.right .card {
    transform: translateY(8px) rotate(8deg) scale(1);           /* lower, and turned to the right */
}

.holder:hover .card {
    z-index: 1;                                                 /* in front of the other cards */
    transform: translateY(-30px) rotate(0deg) scale(1.1);       /* higher, straight and bigger */
}

.locked .card {
    opacity: 0.4;                                               /* faded */
}
```

Put the page in `src/main/java/com/example/mymod/SpellCardsPage.java`:

```java
package com.example.mymod;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.text.UIText;

public final class SpellCardsPage extends UIElement {

    public SpellCardsPage() {
        addClass("table");

        UIElement fire = makeCard("Fire", "minecraft:blaze_powder", "left");
        UIElement ice = makeCard("Ice", "minecraft:snowball", "middle");
        UIElement wind = makeCard("Wind", "minecraft:feather", "right");
        wind.addClass("locked");

        UIElement hand = new UIElement();
        hand.addClass("hand");
        hand.append(fire, ice, wind);

        append(hand);
    }

    private static UIElement makeCard(String name, String item, String side) {
        ItemView picture = new ItemView(CgItemStack.of(item, 1));
        picture.addClass("picture");

        UIElement card = new UIElement();        // this element moves
        card.addClass("card");
        card.append(picture, new UIText(name));

        UIElement holder = new UIElement();      // this element never moves
        holder.addClass("holder");
        holder.addClass(side);                   // left, middle or right
        holder.append(card);
        return holder;
    }
}
```

Put the app in `src/main/java/com/example/mymod/SpellCardsApp.java`:

```java
package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class SpellCardsApp {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:spell_cards")
            .title("Spell cards")
            .window(w -> w.size(420, 340))
            .sheet("mymod:spell-cards")        // assets/mymod/ui/styles/spell-cards.css
            .routes(r -> r.page("main", app -> new SpellCardsPage()))
            .start("main")
            .build();

    private SpellCardsApp() {
    }
}
```

List the app in `src/main/java/com/example/mymod/SpellCardsPlugin.java`:

```java
package com.example.mymod;

import com.crystalgui.CrystalGuiPlugin;

public final class SpellCardsPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(SpellCardsApp.APP);
    }
}
```

Add this line to `src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`, so CrystalGUI can find
`SpellCardsPlugin`. If your mod doesn't have that file yet, make it. If it does, keep the lines that are already in it:

```text
com.example.mymod.SpellCardsPlugin
```

Start the game from your project, and open a world. Press **left Alt** to show CrystalGUI's desktop. On CrystalGUI's
taskbar, press **Start**, the button with a *C* and a gem on it. That opens the launcher, which lists the apps you can
open. Then choose **Spell cards**.

**You should see:** three pale yellow cards on a dark green background. *Fire* leans to the left, *Ice* is straight, and
*Wind* leans to the right. *Wind* is faded, along with its feather and its name. Point at any card. It smoothly lifts,
straightens up and gets bigger, in front of the other cards, and they don't move. When you point somewhere else, it
smoothly goes back.

**If you don't:**

- **The cards have no colours, and aren't in a row:** look in the game's log for
  `StyleSheetRegistry: no stylesheet found for 'mymod:spell-cards'`. If that message is there, check the CSS file's
  folders and name, then close the window and open it again.
- **A card changes all at once:** check that every `transform` has `translateY`, `rotate` and `scale`, in that order,
  and that `transition` is in the `.card` rule.
- **A card keeps jumping up and down:** check that the rule is `.holder:hover .card`, not `.card:hover`. *How it works*,
  below, explains why.
- **The lifted card is behind another one:** check for `z-index: 1` in `.holder:hover .card`.
- **The app isn't in the launcher:** check the file in `META-INF/services`. The file's name and the line you added have
  to match the ones above exactly. Then restart the game.

---

## How it works

### Each card is inside a holder that doesn't move

The `makeCard` method puts each card inside a **holder**, which is a container that never moves. This is the *Fire*
card:

```text
holder                 classes: holder, left    never moves
└─ card                class: card              moves, turns and grows
   ├─ picture          class: picture           the blaze powder
   └─ Fire
```

The holders make up the row, and they always stay where they are. Only the card inside each one moves. `.left .card`
means *every element with the class `card`, inside an element with the class `left`*, so only the *Fire* card leans
left.

**Put `:hover` on an element that doesn't move.** Imagine that the rule used `.card:hover`, and you pointed
near the bottom of a card:

1. The card lifts up, so it moves away from your mouse.
2. Your mouse isn't over the card any more, so its `:hover` stops, and it starts to come back down.
3. Now your mouse is over the card again, so it lifts up.

The card would keep jumping up and down. With `.holder:hover`, the holder stays under your mouse, so the card stays up.
**The same happens with any element that moves when players point at it.** To stop that, put it in a container that
stays still, and use that container's `:hover`.

### A transform is a list of changes

`transform` can have several functions. Each one makes one change:

| Function | What it does to the Fire card |
|---|---|
| `translateY(8px)` | moves it down `8px`. A negative length moves it up |
| `rotate(-8deg)` | turns it `8` degrees anticlockwise. A positive angle turns it clockwise |
| `scale(1)` | keeps it at its normal size. `1.1` makes it 10% bigger, and `0.5` makes it half the size |

**Their order matters,** because each function can change what the next ones do. If you put `rotate` before
`translateY`, *down* would be turned too, so the card would move slightly sideways. The
[`transform`](../reference/motion-and-transitions.md#transform) entry has all the functions, and more about their order.

### Smooth changes need the same functions

`transition` can only change a `transform` smoothly if both values have the **same functions in the same order**. That's
why all the cards use `translateY`, `rotate` and `scale`, even where a function doesn't change anything. For example,
`scale(1)` keeps a card at its normal size, but lets it grow smoothly to `scale(1.1)`.

> [!WARNING]
> **If the functions don't match, the card changes all at once, halfway through.** A change from `none` is never smooth
> either. Use a value that doesn't change anything instead, such as `scale(1)`.

### The card turns and grows from its bottom edge

Normally, an element turns and grows around its middle. `transform-origin: bottom` uses the middle of its bottom edge
instead. The cards turn around their bottom edges, like cards in your hand. When they grow, they get taller upwards.
`transform-origin` doesn't change how far `translateY` moves them.

### The lifted card goes in front

When a card gets bigger, it overlaps the cards beside it. Elements that come later in the Java are drawn in front, so
without `z-index`, the *Ice* card would be behind *Wind* when it gets bigger. `z-index: 1` puts the card that players
are pointing at in front of the others.

### Opacity fades the card and its contents

`opacity` goes from `0`, which is invisible, to `1`, which is completely solid. `0.4` makes the *Wind* card 40% solid.
**It also fades everything inside the card**, and you can't stop it for one of those elements. To only fade the card's
background, give `background` a see-through colour instead, such as `#e6cf8b66`.

> [!WARNING]
> **`opacity` doesn't turn off an element.** Even at `0`, players can still click it, and it still takes up space. To
> remove it completely, use [`display: none`](../reference/position-and-stacking.md#display). To stop players using a
> button, disable it in Java with `setEnabled(false)`.

---

## Variations

Each variation starts from the example above, so undo each one before you try the next. If you already have a rule with
the same selector, add the new lines to it, and replace any that set the same property. Otherwise, put the new rule at
the end of `spell-cards.css`. Saving that file changes the open window straight away. If you change any Java, restart
the game.

### Spin an item once

Make the item spin when players point at a card:

```css
.picture {
    transform: rotate(0deg);
    transition: transform 0.8s ease-in-out;
}

.holder:hover .picture {
    transform: rotate(360deg);
}
```

`360deg` is a full turn, so the item spins once, then stops the right way up. When players stop pointing at the card, it
spins back the other way. Use `720deg` to spin it twice.

### Deal the cards

You can change `opacity` and `transform` together, so the cards fade in as they move up into the hand. First, add this
import to `SpellCardsPage.java`:

```java
import com.crystalgui.widget.control.Button;
```

Then replace `append(hand);` with these lines:

```java
        addClass("waiting");                    // the cards start hidden

        Button deal = new Button("Deal");
        deal.onPressed.connect(() -> toggleClass("waiting", !hasClass("waiting")));

        append(hand, deal);
```

In `spell-cards.css`, change the `.card` rule's `transition`, and add these lines:

```css
.table {
    gap: 12px;
}

.card {
    transition: transform 0.4s ease-out, opacity 0.4s ease-out;
}

.waiting .holder .card {
    opacity: 0;
    transform: translateY(60px) rotate(0deg) scale(0.8);
}
```

Put the `.waiting .holder .card` rule at the end of the file. While the page has the class `waiting`, the cards are
invisible, smaller and `60px` lower. Press **Deal**, and they fade in and fan out. Press it again, and they fade out as
they move back down.

`.waiting .holder .card` has three classes, so it's more specific than rules such as `.left .card`. It comes after
`.holder:hover .card` too, so the cards stay hidden even if you point at them.

### Slant the items

`skewX` slants an element by sliding its top and bottom in opposite directions. Try it on the items:

```css
.picture {
    transform: skewX(-10deg);
}
```

With a negative angle, the top of each item slides to the right, and its bottom slides to the left. A positive angle
slants them the other way.

### Flip an item left to right

A negative `scale` flips an element, like a mirror. Try it on the items:

```css
.picture {
    transform: scale(-1, 1);
}
```

The first number is for left to right, and the second is for top to bottom. So `scale(-1, 1)` flips the items left to
right, but they're the same size and still the right way up.

### Make moving the cards less work for the game

If an element moves a lot but always looks the same, you can ask CrystalGUI to save a picture of it:

```css
.card {
    will-change: transform;
}
```

When a card moves, CrystalGUI can move its saved picture, instead of drawing its background, item and name again. The
cards look the same as before. **Only use this where an element moves a lot,** because each saved picture uses graphics
memory. The [`will-change`](../reference/motion-and-transitions.md#will-change) entry says when it helps.

---

## Related guides

- [Motion and transitions](../reference/motion-and-transitions.md) explains every value for transforms.
- [The `opacity` entry](../reference/filters-and-effects.md#opacity) explains how it works with other effects.
- [Use transitions to make style changes smooth](smooth-style-changes-with-transitions.md) shows how to choose how
  quickly a change happens, and when it starts.
- [Use states to style elements when they're hovered, pressed or
  disabled](../core/06-style-hovered-pressed-and-disabled-states.md) has every state you can use instead of `:hover`.
- [Use position and z-index to place elements exactly, or on top of
  others](../layout/place-elements-with-position-and-z-index.md) has more about which element goes in front.
