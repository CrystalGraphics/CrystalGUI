---
title: "Animations: make elements move on their own"
description: Give a card a travelling neon edge, a slow zoom and an entrance, make it answer a press, then take seven finished examples, from notifications to a rainbow sheep.
sidebar_position: 19
kind: lesson
---

# Animations: make elements move on their own

<!-- remake: python tools/studio/studio.py take css/core/18-animations -->

Here's a card for a game your friends can join. It has everything it needs: a picture, a name and a button. And nobody will look
at it twice.

<img src="../../../images/css/core/18-animations/start.webp" alt="A wide card with a picture of a round stone gate and pink blossom. It says Live, 7 of 10 players, Moon Gate, Hide and seek, on until 9 pm, and has a white Join button" width="560">

Now here's the same card, with the same Java and the same picture, after this lesson:

<img src="../../../images/css/core/18-animations/finished.webp" alt="A clip of the same card. Cyan, violet and pink light travels round its edge and glows behind it. The picture slowly moves closer, the red dot beside Live sends out rings, and every few seconds a streak of light sweeps across" width="720">

**It's still only CSS.** You'll build all of it yourself, one layer at a time: the line of light, its glow, the moving picture, the ring
and the streak. Each one works on its own, so you can use any of them in your own mod.

This lesson gives you `@keyframes` and seven looks to take. [Animations: everything that moves](../animations/README.md) has 15 more lessons, on
everything else that moves: transitions, springs, scrolling, dragging, and steering all of it from Java.

**Get ready to:**

- draw a movement with `@keyframes`, and play it with `animation`
- turn a wheel of colour into a neon edge that travels
- keep something moving forever, at one speed or like a breath
- make something wait, then move
- bring elements onto the screen one after another
- play an animation when a button is pressed, and start it again from Java

---

## Where you'd use it

Wherever you want players to look, or to know that something has happened:

<table>
<tr>
<td width="50%" valign="top"><b><a href="#build-the-neon-edge">A card</a></b><br>Light travels round its edge, and its picture slowly moves closer.<br><br><a href="#build-the-neon-edge"><img src="../../../images/css/core/18-animations/finished.webp" alt="A card for a game called Moon Gate, with neon light travelling round its edge"></a></td>
<td width="50%" valign="top"><b><a href="#notifications">Notifications</a></b><br>They slide in, wait to be read, and leave.<br><br><a href="#notifications"><img src="../../../images/css/core/18-animations/notifications.webp" alt="Three white notifications sliding in over a garden"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="#a-level-bar">A level bar</a></b><br>It fills up, and the number rolls over to the next level.<br><br><a href="#a-level-bar"><img src="../../../images/css/core/18-animations/level.webp" alt="A level bar filling up while its number rolls from 12 to 13"></a></td>
<td width="50%" valign="top"><b><a href="#a-menu">A menu</a></b><br>Its lines arrive one after another.<br><br><a href="#a-menu"><img src="../../../images/css/core/18-animations/menu.webp" alt="A game menu whose five lines slide in one after another"></a></td>
</tr>
</table>

They don't have to look modern. The same ideas work in Minecraft style:

<table>
<tr>
<td width="50%" valign="top"><b><a href="#jeb_">jeb_</a></b><br>A sheep you may know, in a card as colourful as its wool.<br><br><a href="#jeb_"><img src="../../../images/css/core/18-animations/jeb.webp" alt="A jeb_ sheep changing colour in a card whose edge turns through the colours of wool"></a></td>
<td width="50%" valign="top"><b><a href="#a-menu-with-items">A menu with items</a></b><br>Its rows march in and settle, and one asks for attention.<br><br><a href="#a-menu-with-items"><img src="../../../images/css/core/18-animations/shortcuts.webp" alt="Five dark rows with Minecraft items marching in one after another"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="#notifications-with-items">Notifications with items</a></b><br>The same movements as the white ones, dressed for Minecraft.<br><br><a href="#notifications-with-items"><img src="../../../images/css/core/18-animations/toasts.webp" alt="Three dark notifications with a bed, a bone and an emerald"></a></td>
<td width="50%" valign="top"><b><a href="#an-xp-bar">An XP bar</a></b><br>It fills in gulps, and flashes when you reach the next level.<br><br><a href="#an-xp-bar"><img src="../../../images/css/core/18-animations/xp.webp" alt="A green XP bar filling up as its number changes from 29 to 30"></a></td>
</tr>
</table>

You'll make the first card yourself. **The other seven are further down, finished.** They're all in this lesson's mod, so you can play
with them and take what you like.

---

## What an animation is

Think of a flipbook. You don't need to draw every page to know what happens. Draw the ball on the ground and the ball in the
air, and anyone can fill in the pages between.

A CSS animation comes in the same two halves:

- **`@keyframes`** is the drawings. You draw the moments that matter, and give the set a name.
- **[animation](../reference/motion/animations.md#animation)** is somebody flipping the book. It goes in a rule, and says *play
  that set on this element, and take this long about it.*

CrystalGUI fills in every page between.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **One property that you may not have met: [transform](../reference/motion/transforms.md#transform).** It moves, turns or grows an
  element, without pushing anything beside it. `translateY(40px)` moves it 40 pixels down, `rotate(360deg)` turns it all the way
  round, and `scale(1.12)` makes it 1.12 times as big.
  [Lesson 2: Transforms: move, turn, grow and flip an element](../animations/core/02-transforms.md) teaches it from the start.
- **A fresh copy of [this lesson's mod](../../../examples/css/core/18-animations/),** open in the game. This lesson leaves the
  quest board behind: its mod has an app of its own, called *Card*. Copy the whole folder to a new place, such as
  `wolfquest-animations`, start the game from there, and open *Card* from the launcher.
- **`src/main/resources/assets/wolfquest/ui/styles/card.css`,** open in your editor. You'll only touch the Java in the last part,
  [Make it answer a press](#make-it-answer-a-press).

### What's in the mod

*Card* opens on the plain card at the top of this page. Some of its elements are there already, but **have no CSS yet, so you can't
see them.** They're the layers you'll build, from the back to the front:

| Class | What you'll turn it into | Step |
|---|---|---|
| `glow` | a blurred light that spills out behind the card | 4 |
| `edge` | a thin line of light round the card | 1 to 3 |
| `face` | the card itself, with the picture and the words. It's finished | |
| `ping` | a ring that comes out of the red dot | 7 |
| `shine` | a streak of light that sweeps across | 8 and 9 |

There's an element with the class `light` inside `edge`, and another inside `glow`. That's the neon.

<details>
<summary>The whole page, if you'd like to read it</summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class CardPage extends UIElement {

    public CardPage() {
        addClass("stage");

        // The light is there twice: once for the glow behind the card, and once for its edge
        UIElement glow = box("glow", box("light"));
        UIElement edge = box("edge", box("light"));

        UIElement live = box("live", box("dot", box("ping")), text("", "Live"), text("players", "7 of 10 players"));
        UIElement words = box("text", text("name", "Moon Gate"), text("about", "Hide and seek, on until 9 pm"));
        Button join = new Button("Join");
        join.addClass("join");

        UIElement face = box("face", box("photo"), box("dim"), live, words, join, box("shine"));
        append(box("card", glow, edge, face));
    }

    private static UIElement box(String name, UIElement... inside) {
        UIElement box = new UIElement();
        box.addClass(name);
        for (UIElement each : inside) {
            box.append(each);
        }
        return box;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        if (!name.isEmpty()) {
            text.addClass(name);
        }
        return text;
    }
}
```

</details>

**Put each new rule at the end of `card.css`.** When a step shows a rule that's already there, change that one instead of adding
another.

---

## Build the neon edge

### 1. Put a wheel of colour behind the card

Neon that travels round a card sounds hard to draw. Here's the trick: **don't draw a line at all. Hide a big wheel of colour behind
the card, turn it, and cover up everything but the rim.** First, the wheel:

```css
.edge {
    position: absolute; left: 0; top: 0;
    width: 560px; height: 280px;
}

.light {
    position: absolute; left: -120px; top: -260px;
    width: 800px; height: 800px;
    border-radius: 400px;
    background: conic-gradient(#22e6ff00 0deg, #22e6ff 70deg, #8a5bff 115deg, #ff3fb4 160deg, #ff3fb400 180deg,
        #22e6ff00 180deg, #22e6ff 250deg, #8a5bff 295deg, #ff3fb4 340deg, #ff3fb400 360deg);
}
```

`edge` is exactly as big as the card. The wheel inside it is `800px` across, so it has to start above and to the left of the card to
have the same middle.

A **`conic-gradient`** paints its colours round in a circle, like the hand of a clock: `0deg` is at the top, and `180deg` is at the
bottom. Read the first line that way. It starts see-through, because `#22e6ff00` ends in `00`. Then it goes through cyan, violet and
pink, and fades out again at the bottom. The second line does the same for the other half, so there are two lights, not one.

**You should see:** a wheel of colour behind the card. Make the window bigger to see all of it.

<img src="../../../images/css/core/18-animations/step-1.webp" alt="The card in front of a big round wheel of colour. Going clockwise from the top, each half of the wheel starts dark, then turns cyan, violet and pink" width="480">

**If you don't:** if the wheel is off to one side, check the two minus signs, in `left: -120px` and `top: -260px`.

### 2. Turn it

Now make it move. This is the flipbook: the drawings first, then somebody to play them.

```css
@keyframes turn {
    to {
        transform: rotate(360deg);
    }
}

.light {
    position: absolute; left: -120px; top: -260px;
    width: 800px; height: 800px;
    border-radius: 400px;
    background: conic-gradient(#22e6ff00 0deg, #22e6ff 70deg, #8a5bff 115deg, #ff3fb4 160deg, #ff3fb400 180deg,
        #22e6ff00 180deg, #22e6ff 250deg, #8a5bff 295deg, #ff3fb4 340deg, #ff3fb400 360deg);
    animation: turn 4s linear infinite;
}
```

`turn` is a name you've made up. `to` is the last drawing: all the way round. **There's no first drawing, because you don't need
one.** If you leave an end out, the animation uses however the element looks anyway.

The last line in `.light` plays it, and it's the only new one there. Read it as four answers:

| The question | The answer |
|---|---|
| Which drawings? | `turn` |
| How long does it take? | `4s` |
| At what speed? | `linear`, which means the same speed all the way. Without it, the wheel would slow down at the end of every turn |
| How many times? | `infinite`, so it never stops |

**You should see:** the whole wheel turns behind the card, and never stops.

<img src="../../../images/css/core/18-animations/step-2.webp" alt="A clip of the big wheel of colour turning steadily behind the card" width="480">

**If you don't:** compare the name in `animation` with the name after `@keyframes`. They have to be spelled the same. If no
drawings have that name, nothing plays, and the log says so after a second.

### 3. Cut it down to a thin line

That's a lot of wheel. `edge` is as big as the card, so let it cut off everything that sticks out:

```css
.edge {
    position: absolute; left: 0; top: 0;
    width: 560px; height: 280px;
    overflow: hidden;
    border-radius: 26px; background: #34343a;
}
```

**`overflow: hidden` hides whatever is outside the element.** The round corners match the card's, and the dark grey is what you see
where the wheel is see-through.

So why is there anything left to see? Because `face`, the card itself, is `3px` smaller on every side. Here are the three layers, one
after another:

<img src="../../../images/css/core/18-animations/cut.webp" alt="Three pictures. The whole wheel, with no card. The wheel cut down to a wide shape with round corners. The card on top of that, covering everything but a thin line of colour round its edge" width="880">

**You should see:** a thin line of neon running round the card. The wheel is still turning back there, but nobody will ever guess.

<img src="../../../images/css/core/18-animations/step-3.webp" alt="A clip of the card with a thin, sharp line of light round its edge. The cyan, violet and pink travel round it" width="560">

**If you don't:** if the whole wheel still shows, `overflow: hidden` is missing from `.edge`.

**That's a neon edge, and it's yours.** It works on anything: a shop item, a *Play* button, the ability you've picked.

### 4. Make it glow

Real neon lights up whatever is behind it. You already have the light, so use it twice: once sharp, and once blurred.

That's what `glow` is for. It has a wheel of its own inside, and it has been switched off until now. Find `.glow` in `card.css`, and
change the whole rule to this:

```css
.glow {
    position: absolute; left: -6px; top: -6px;
    width: 572px; height: 292px;
    overflow: hidden;
    border-radius: 30px;
    filter: blur(20px);
}
```

It's cut to a shape, just like `edge`, but `6px` bigger than the card on every side. Then
[filter](../reference/images/filters.md#filter): `blur(20px)` smears it out into the dark.

You didn't have to animate it. Its wheel has the class `light` too, so it was already turning, at the same speed.

**You should see:** soft light round the card, always the same colour as the line beside it.

<img src="../../../images/css/core/18-animations/step-4.webp" alt="A clip of the card with the thin line of light round its edge, and a soft glow of the same colours spreading out behind it" width="560">

**If you don't:** if there's no glow at all, check that you changed the old `.glow` rule, and that `display: none` is gone.

### 5. Let the glow breathe

Real neon is never perfectly even, either. Let's have the glow fade and swell. That's two drawings, dim and bright:

```css
@keyframes breathe {
    from {
        opacity: 0.35;
    }

    to {
        opacity: 1;
    }
}

.glow {
    position: absolute; left: -6px; top: -6px;
    width: 572px; height: 292px;
    overflow: hidden;
    border-radius: 30px;
    filter: blur(20px);
    animation: breathe 2s ease-in-out infinite alternate;
}
```

After the bright one, it has to get back to the dim one. You could draw the way back. Or you could ask for **every second go to
play backwards**, with `alternate`. `ease-in-out` is slow at both ends and quicker in the middle, like a breath.

**You should see:** the glow swells for two seconds, then fades for two. The thin line stays as bright as ever.

<img src="../../../images/css/core/18-animations/step-5.webp" alt="The card twice. On the left its glow is faint. On the right it's bright and reaches further out. The thin line round the edge is the same in both" width="880">

**If you don't:** if it swells, then snaps back to dim, `alternate` is missing.

**Now you've met both kinds.** Something that goes *round* wants `linear`. Something that goes *there and back* wants `ease-in-out`
and `alternate`.

---

## Bring the card to life

### 6. Move closer, very slowly

Films do this with old photographs: they drift towards them, so slowly that you hardly notice, and the picture feels alive. You know
everything you need for it already:

```css
@keyframes drift {
    to {
        transform: scale(1.12);
    }
}

.photo {
    position: absolute; left: 0; top: 0; z-index: -2;
    width: 554px; height: 274px;
    background: image("wolfquest:textures/ui/moon-gate.webp"); background-size: cover; background-position: center;
    animation: drift 4s ease-in-out infinite alternate;
}
```

The first block is new. The second is your `.photo`, with one more line.

**You should see:** hardly anything, at first. Then look at the stone gate, and wait. Four seconds later, it's closer:

<img src="../../../images/css/core/18-animations/step-6.webp" alt="The card twice. On the right, the stone gate and the blossom are bigger and closer than on the left, but the words and the button haven't moved" width="880">

**If you don't:** if the picture spills over the card's edge, check that `.face` still has `overflow: hidden`.

**Small and slow is allowed.** Players won't say *the picture moves*. They'll say the card looks good.

### 7. Send out a ring

The red dot means *this is happening now*. Let's have it send out a ring, like a radar. Inside the dot there's a second element,
`ping`. Make it a copy of the dot, exactly on top of it, then let it grow and fade away.

But a ring that starts again the moment it's gone looks nervous. It should send one, **rest**, and send another. So we need a
drawing that isn't at the end. **A percentage is a moment on the way through:** `0%` is the start, `50%` is halfway and `100%` is
the end.

```css
@keyframes ping {
    from {
        transform: scale(1);
        opacity: 0.8;
    }

    75%, to {
        transform: scale(3.2);
        opacity: 0;
    }
}

.ping {
    position: absolute; left: 0; top: 0;
    width: 8px; height: 8px;
    border-radius: 4px; background: #ff4b4b;
    animation: ping 1.6s ease-out infinite;
}
```

**The last drawing is for two moments, `75%` and `to`.** So everything happens in the first three quarters. From there to the end
nothing changes, and that's the rest. `ease-out` starts fast and slows down, like a ripple.

**You should see:** a red ring leaves the dot and fades. After a short wait, there's another.

<img src="../../../images/css/core/18-animations/step-7.webp" alt="A clip of the Live label up close. A red ring grows out from behind the dot and fades away, then after a short wait another one does" width="480">

**If you don't:** if nothing comes out, check that the new rule is for `.ping`, and not `.dot`.

### 8. Make a streak of light

Tilt a trading card under a lamp, and a streak of light slides across it. Before ours can slide, we have to make it. Put it in the
middle of the card for now, where you can see it. It takes three goes, so save after each one.

**First, a strip:**

```css
.shine {
    position: absolute; left: 232px; top: -220px;
    width: 90px; height: 720px;
    background: #ffffff66;
    pointer-events: none;
}
```

It's `90px` wide and `720px` tall. The card is only `274px` tall, but the strip is about to lean, and its ends mustn't show. `face`
cuts off whatever sticks out. You'll have a flat, pale strip standing in the middle of the card. It looks like a strip of tape.

**Then soft sides,** because real light has no hard edges. Change its `background` to
`linear-gradient(to right, #ffffff00, #ffffff66, #ffffff00)`. That goes from see-through, to white you can partly see through, and
back to see-through. Now it's a strip of light, but it stands there like a post.

**And last, a lean.** Add a `transform`, and the whole rule is:

```css
.shine {
    position: absolute; left: 232px; top: -220px;
    width: 90px; height: 720px;
    background: linear-gradient(to right, #ffffff00, #ffffff66, #ffffff00);
    transform: rotate(20deg);
    pointer-events: none;
}
```

Here are all three:

<img src="../../../images/css/core/18-animations/shine.webp" alt="The card three times. First with a plain white strip standing in the middle of it. Then the strip's two sides fade away, so only its middle is bright. Then it leans to the right, like a streak of light" width="880">

`pointer-events: none` is for the mouse. The streak is in front of everything, so without that line it could catch a click meant for
**Join**.

**You should see:** the last of the three pictures, a soft, leaning streak across the middle of the card.

**If you don't:** if the strip has hard sides, check the first and last colours. They have to end in `00`.

### 9. Sweep it across

Now move it off the card, and send it over. Change `left` so that it waits out of sight, then add the animation:

```css
@keyframes sweep {
    from, 30% {
        transform: translateX(0px) rotate(20deg);
    }

    65%, to {
        transform: translateX(950px) rotate(20deg);
    }
}

.shine {
    position: absolute; left: -190px; top: -220px;
    width: 90px; height: 720px;
    background: linear-gradient(to right, #ffffff00, #ffffff66, #ffffff00);
    transform: rotate(20deg);
    pointer-events: none;
    animation: sweep 4s ease-in-out infinite;
}
```

It shouldn't cross all the time. It should wait, cross, and wait again. That's the rest from step 7, at both ends:

| When | The streak |
|---|---|
| from the start to `30%` | waits on the left |
| from `30%` to `65%` | crosses the card |
| from `65%` to the end | waits on the right, out of sight. Then it starts again on the left, and nobody sees it jump |

The `rotate(20deg)` is in both drawings because **an animation replaces the whole `transform`.** Without it, the streak would stand
up straight again.

**You should see:** every four seconds, the streak slides across the card and is gone.

<img src="../../../images/css/core/18-animations/step-9.webp" alt="A clip of the card up close. A soft, leaning streak of white light slides across it from left to right, then nothing for a while, then another" width="640">

**If you don't:** if it crosses and then comes back, there's an `alternate` in the line. This one only goes one way.

**Sit back and watch it for a moment.** The light turns, the glow breathes, the picture drifts, the dot pings and the streak sweeps.
Each has a rhythm of its own, and that's why the card feels alive and not like a machine.

---

## Make an entrance

### 10. Arrive one after another

Everything so far goes on forever. An entrance happens **once**. When the card opens it should rise into place, and its words and
its button should follow:

```css
@keyframes arrive {
    from {
        transform: translateY(40px);
        opacity: 0;
    }
}

.card {
    position: relative;
    width: 560px; height: 280px;
    animation: arrive 0.6s ease-out both;
}

.text {
    position: absolute; left: 26px; bottom: 22px;
    gap: 4px;
    animation: arrive 0.5s ease-out 0.3s both;
}

.join {
    position: absolute; right: 24px; bottom: 24px;
    width: 184px; height: 50px;
    border-radius: 13px; background: white; color: #101012;
    font-size: 18px; font-weight: bold;
    animation: arrive 0.5s ease-out 0.45s both;
}
```

This time only the **first** drawing is there: `40px` too low, and see-through. The end is the element as it usually is.

**Two of the lines have a second time.** The first is always how long it takes. **The second is how long to wait before it starts.**
So the card goes first, the words `0.3s` later, and the button close behind them. All three play the same drawings.

There's no `infinite`, so each plays once. **`both` keeps an element on its first drawing while it waits, and on its last one when
it's done.** Without it, the words would be there, vanish, and then arrive.

Save, then **close the window and open *Card* again**, because an entrance only happens when something comes in.

**You should see:** the card rises, then its name, then **Join**. It's over in a second.

<img src="../../../images/css/core/18-animations/step-10.webp" alt="A clip of the card opening. It rises into place as it fades in, then the name and the line under it rise, then the Join button" width="560">

**If you don't:** if the words show for a moment before they arrive, `both` is missing from their line.

**That's how the card looks, finished.** You drew six movements, `turn`, `breathe`, `drift`, `ping`, `sweep` and `arrive`, and you
didn't touch the Java.

---

## Make it answer a press

Everything on your card so far plays by itself, on its own clock. Some movements should wait for a player instead. When they press
**Join**, they want to know straight away that it worked. Let's make the glow flare up when they do.

**This part changes the Java too.** Open `src/main/java/com/example/wolfquest/CardPage.java` beside `card.css`.

### 11. Flare when Join is pressed

A flare is a movement like the others, so it starts in CSS. What's new is the rule that plays it: it only chooses the glow while the
card has a second class, `joining`. Add these at the end of `card.css`:

```css
@keyframes flare {
    30% {
        transform: scale(1.15);
    }
}

.card.joining .glow {
    animation: breathe 2s ease-in-out infinite alternate, flare 0.8s ease-out;
}
```

The flare has only one drawing, at `30%`. Its start and its end are the glow as it usually is, so the glow swells for a quarter of a
second and settles back.

**`.card.joining` has no space in it,** so it means *an element with both classes*.
[Lesson 3: Selectors: choose which elements to style](03-selectors.md) has more on putting classes together.

**`breathe` is in the list again.** `animation` takes a list, and this rule's list replaces the one in `.glow` while it chooses the
glow. With `flare` alone, the glow would stop breathing while it flared. With both, it carries on breathing, and flares as well.

Now Java has to give the card that class. In `CardPage.java`, find the line that makes the card and puts it on the page:

```java
        append(box("card", glow, edge, face));
```

Change it to these lines, which give the card a name so you can reach it again:

```java
        UIElement card = box("card", glow, edge, face);
        append(card);

        // Pressing Join gives the card the class, and the class plays the flare
        join.onPressed.connect(() -> card.addClass("joining"));
```

`onPressed` runs the code after `->` each time **Join** is pressed. `addClass` gives the card the class `joining`. On the next frame,
`.card.joining .glow` chooses the glow, and the flare plays.

Save both files and restart the game, because the Java has changed. Then press **Join** twice, with a pause between. **The second
press won't work yet.** The next step is why.

**You should see:** at the first press, the glow round the card swells out and settles back, in under a second. At the second,
nothing happens.

<img src="../../../images/css/core/18-animations/step-11.webp" alt="A clip of the card. The pointer moves onto Join and presses it, and the coloured glow round the card swells out past its edges and settles back" width="560">

**If you don't:** if even the first press does nothing, look for a space between `.card` and `.joining`. With one, the rule looks for an
element with the class `joining` inside the card, and there isn't one.

### 12. Take the class off when the flare ends

The second press did nothing because **the card already had `joining`.** Giving an element a class it already has changes nothing, so
the rule never stopped choosing the glow, and no new flare started. The class has to come off once the flare is over.

The glow can tell you when that is. Its `onAnimation` hears each moment in the life of every animation on it. Add these lines below
the press code, before the `}` that closes `public CardPage()`:

```java
        // Once the flare is over, the class comes off, so the next press can put it back
        glow.onAnimation.connect(event -> {
            if (event.name().equals("flare") && event.phase() == AnimationPhase.END) {
                card.removeClass("joining");
            }
        });
```

and this one with the other `import` lines at the top:

```java
import com.crystalgui.style.animation.AnimationPhase;
```

`event.name()` is the name after `@keyframes`, and `event.phase()` says what happened: `START`, `ITERATION`, `END` or `CANCEL`. The
glow plays `breathe` too, so the name matters. `breathe` never ends, and we only want the end of `flare`.

**Why not take the class off and put it back at once,** in the press code? `card.removeClass("joining")`, then
`card.addClass("joining")`, looks as if it would start the flare again. It doesn't. CrystalGUI reads the styles once a frame, after your
code has run, and by then the card has the class, just as it had before. Nothing has changed, so nothing starts. Taking it off at the
end means the card spends a frame without it.

Restart the game, and press **Join**, wait for the glow to settle, then press it again.

**You should see:** it flares every time.

<img src="../../../images/css/core/18-animations/step-12.webp" alt="A clip of the card. The pointer presses Join, and the glow swells out and settles back. A moment later it presses again, and the glow flares again" width="560">

**If you don't:** if it still flares only once, check the name in quotes. It has to be `flare`, exactly as it is after `@keyframes`.

### 13. Start it again at once

Now press **Join** twice quickly, while the glow is still flaring. The second press is lost, because the class is still on. A button
that players press over and over should answer every press. For that, Java needs **the animation itself**, not only the class that
plays it.

Every element can list the animations playing on it, with `getAnimations()`. Each one is an `Animation`, which Java can hold, play,
run backwards or move to any moment. Change the press code from step 11 to this:

```java
        // Pressing Join flares the glow, or starts the flare again if it's already going
        join.onPressed.connect(() -> {
            for (Animation each : glow.getAnimations()) {
                if ("flare".equals(each.animationName())) {
                    each.currentTime(0);
                }
            }
            card.addClass("joining");
        });
```

and add its `import` beside the other one:

```java
import com.crystalgui.style.animation.Animation;
```

The glow's list always has `breathe`, and has `flare` while it plays. `animationName()` is the name after `@keyframes`. It's written
`"flare".equals(...)` and not the other way round because an `Animation` that came from a transition has no name. `currentTime(0)`
moves the flare back to its start, counted in milliseconds, and it plays on from there.

When the flare isn't playing, the loop finds nothing, and the class starts it as before.

**You should see:** press **Join** three times quickly, and the glow swells again from the start at each press. It settles once you
stop.

<img src="../../../images/css/core/18-animations/step-13.webp" alt="A clip of the card. The pointer presses Join three times in quick succession. Each time, the glow round the card swells out again before it has settled, then it settles back once the pressing stops" width="560">

**If you don't:** if the quick presses are still lost, check that the loop asks `glow.getAnimations()`, not the card's. The flare plays
on the glow, so it's only in the glow's list.

**Your card now answers every press,** and the movement itself is still all CSS.

---

## Which way to choose

You've now played an animation three ways: a class that plays it, a class that comes off when it ends, and the `Animation` itself. Web
developers choose between the same ways, and they pick by what the movement is for:

| What you want | Use | In this lesson |
|---|---|---|
| a look that lasts as long as something is true, such as a panel being open | a class or a [state](08-states.md), and a [transition](../reference/motion/transitions.md) to glide between the two looks | |
| a movement that plays once each time something happens | a class whose rule plays it, taken off at `END`. [Lesson 6: Timing: decide when an animation starts, stops and what it leaves](../animations/core/06-timing.md) has more | steps 11 and 12 |
| to start it again at once, hold it, jump to a moment, run it backwards or change its speed | the `Animation`, from `getAnimations()`. [Lesson 10: Control animations from Java: pause, rewind and hear the end](../animations/core/10-control-animations.md) has more | step 13 |
| a movement whose values only your Java knows, or one that should leave nothing to clean up | `animate()`, below | |
| a piece of a page that arrives, such as a notification | make its elements again | the *Examples* app |
| an element that moves or fades before your Java takes it away | `exitOnRemove(true)`, and a rule for `:state(exiting)`. [Lesson 4: Appear and leave: animate elements as they're added and removed](../animations/core/04-appear-and-leave.md) shows how | |

**Start with CSS.** A movement in a stylesheet can be changed without touching the Java, and anyone styling your mod can see it.
Reach for Java when the movement depends on something only Java knows, or needs control that a class can't give.

**`animate()` makes an animation in Java, with no CSS at all.** In
[Lesson 11: Make animations in Java: animate(), for when only Java knows where](../animations/core/11-make-animations.md), treasure flies from a chest into a
backpack, and the number on the backpack flashes. The new number only exists once your Java has it, so the movement is made there too. `count` is
the `UIText` that shows it:

```java
        count.setText("" + carried);
        count.animate(600,
                Keyframe.at(0).set("background", "#ffd257").set("scale", "1.5"),
                Keyframe.at(1).set("background", "#16131c").set("scale", "1"));
```

<img src="../../../images/css/animations/core/11-make-animations/step-1.webp" alt="A clip of a chest. The ruby in it is pressed three times. Each time, the number on the backpack goes up by one, and flashes yellow and large before it settles" width="560">

Each `Keyframe` is a drawing: `at(0)` is the start and `at(1)` the end, with the property and its value as you'd write them in CSS.
`600` makes it last `600` milliseconds. Each call makes a new animation, and it's gone when it ends, so there's no
class to take off.

---

## Three more to take

These are finished, and they're in your mod. Open *Examples* from the launcher, and press a name to play one as often as you like.
Their CSS is in `examples.css`, and their Java is in
[ExamplesPage.java](../../../examples/css/core/18-animations/src/main/java/com/example/wolfquest/ExamplesPage.java).

The clips here repeat so that you can watch them. In the mod, most of these play once, when something happens.

### Notifications

Most mods have to tell players something, and many of them just make the words appear. These slide in, wait to be read, and leave:

<img src="../../../images/css/core/18-animations/notifications.webp" alt="A clip of three white notifications sliding in over a garden. Riverside saved has a picture and a green tick that pops onto it. Mia joined your world has a yellow circle. Couldn't upload Riverside has a red cross, and gives a short shake as it arrives. A thin black line runs down along the bottom of the first two, then they slide away" width="720">

**The new idea: one animation can hold a whole visit.** Coming in, staying and leaving are one set of drawings, and most of it is
staying:

```css
@keyframes visit {
    from { transform: translateX(490px); animation-timing-function: ease-out; }
    6%, 74% { transform: translateX(0px); }
    79%, to { transform: translateX(490px); }
}

.note {
    animation: visit 7s both;
}
```

It comes in during the first 6% of seven seconds, and stays still until 74%. The line along the bottom is a second animation with
the same `7s`, so it runs out exactly when the note leaves.

**The red one shakes,** because its set has four more drawings after it lands: `-9px`, `8px`, `-5px` and `0px`. Each is smaller than
the one before, like a spring settling.

**When a note has gone, Java should take it away.** An element can tell you that its animation has ended:

```java
note.onAnimation.connect(event -> {
    if (event.name().equals("visit") && event.phase() == AnimationPhase.END) {
        note.removeSelf();
    }
});
```

**If players can close a note early,** it's still in the middle of its visit, and removing it would make it vanish. Call
`note.exitOnRemove(true)` when you make it, and it can slide out first:
[Lesson 4: Appear and leave: animate elements as they're added and removed](../animations/core/04-appear-and-leave.md) shows how.

<details>
<summary>All the CSS for the notifications</summary>

```css
.notes {
    position: absolute; right: 22px; top: 22px;
    gap: 12px;
}

.note {
    position: relative;
    width: 440px; height: 84px;
    overflow: hidden; flex-direction: row; align-items: center; gap: 14px;
    padding: 0 16px;
    border-radius: 18px; background: white; box-shadow: 0 10px 28px #00000040;
    animation: visit 7s both;
}

.friend { animation-delay: 0.3s; }

.failed { animation: refuse 7s 0.6s both; }

.time {
    position: absolute; left: 0; bottom: 0;
    width: 440px; height: 4px;
    background: #17171a;
    transform-origin: left center; animation: run-out 7s linear both;
}

.friend .time { animation-delay: 0.3s; }

.world {
    position: relative;
    width: 54px; height: 54px;
    border-radius: 12px; background: image("wolfquest:textures/ui/thumb.webp");
    background-size: 100% 100%;
}

.tick {
    position: absolute; right: -7px; bottom: -7px;
    width: 24px; height: 24px;
    border: 2px solid white; border-radius: 12px;
    background: url("wolfquest:textures/ui/tick.svg") #1f9d55; background-size: 100% 100%;
    animation: land 7s both;
}

.face {
    width: 54px; height: 54px;
    align-items: center; justify-content: center;
    border-radius: 27px; background: #ffd60a;
}

.face text {
    color: #1a1a1c;
    font-size: 25px; font-weight: bold;
}

.cross {
    width: 54px; height: 54px;
    border-radius: 12px; background: url("wolfquest:textures/ui/cross.svg") #d92d20;
    background-size: 60% 60%; background-position: center; background-repeat: no-repeat;
}

.words { flex-grow: 1; gap: 3px; }

.what {
    color: #17171a;
    font-size: 17px; font-weight: bold;
}

.more { color: #6a6a73; font-size: 15px; }

.fix {
    height: 36px;
    align-items: center; justify-content: center;
    padding: 0 14px;
    border-radius: 10px; background: #17171a;
}

.fix text {
    color: white;
    font-size: 14px; font-weight: bold;
}

@keyframes visit {
    from { transform: translateX(490px); animation-timing-function: ease-out; }
    6%, 74% { transform: translateX(0px); }
    79%, to { transform: translateX(490px); }
}

@keyframes refuse {
    from { transform: translateX(490px); animation-timing-function: ease-out; }
    6% { transform: translateX(0px); }
    8% { transform: translateX(-9px); }
    10% { transform: translateX(8px); }
    12% { transform: translateX(-5px); }
    14%, 84% { transform: translateX(0px); }
    89%, to { transform: translateX(490px); }
}

@keyframes run-out {
    from, 6% { transform: scaleX(1); }
    74%, to { transform: scaleX(0); }
}

@keyframes land {
    from, 8% { transform: scale(0); }
    13% { transform: scale(1.25); }
    16%, to { transform: scale(1); }
}
```

</details>

### A level bar

A bar that jumps to its new length shows players a number. This one shows them what they've done:

<img src="../../../images/css/core/18-animations/level.webp" alt="A clip of a white panel with a big 12, the word Builder and an orange bar a little over half full. A black label pops up saying +360 XP. The rest of the bar turns pale orange, then solid orange catches up with it. The 12 rolls up and away and a 13 rolls in, with You can now build above the clouds" width="720">

**The new idea: several elements on one clock.** Every animation here takes `6s`, so `48%` is the same moment for all of them. You can
plan it like a film:

| When | What happens | Which element |
|---|---|---|
| `8%` | the label pops up: *+360 XP* | `gain` |
| `14%` | a pale stretch shows what you've won | `earned` |
| `26%` | the solid bar sets off after it | `fill` |
| `48%` | it's full: the old number rolls away, and the new one rolls in | `old` and `new` |
| `50%` | a streak of light runs along the bar | `wave` |

```css
@keyframes earned {
    from, 14% { width: 290px; }
    22%, to { width: 480px; }
}

@keyframes fill {
    from, 26% { width: 290px; }
    48%, to { width: 480px; }
}
```

**Take the pale stretch for your health bars, too.** There it works the other way round: the bar drops at once, and the pale part
follows it down, so players can see how hard they were hit.

<details>
<summary>All the CSS for the level bar</summary>

```css
.level {
    width: 540px;
    gap: 22px;
    padding: 28px 30px 30px 30px;
    border-radius: 24px; background: white; box-shadow: 0 12px 34px #0000001c;
}

.level text { color: #17171a; }

.top {
    flex-direction: row; align-items: center; gap: 20px;
}

.num {
    position: relative;
    width: 76px; height: 66px;
    overflow: hidden;
}

.digits {
    position: absolute; left: 0; top: -2px;
    font-size: 62px; font-weight: bold;
}

.lines { flex-grow: 1; }

.line { position: relative; height: 27px; }

.big {
    position: absolute; left: 0; top: 0;
    font-size: 20px; font-weight: bold;
}

.level .little {
    position: absolute; left: 0; top: 2px;
    color: #6a6a73;
    font-size: 16px;
}

.gain {
    height: 34px;
    align-items: center; justify-content: center;
    padding: 0 14px;
    border-radius: 17px; background: #17171a;
    animation: gain 6s both;
}

.level .gain text {
    color: white;
    font-size: 15px; font-weight: bold;
}

.bar {
    position: relative;
    width: 480px; height: 18px;
    overflow: hidden;
    border-radius: 9px; background: #e6e6ea;
}

.earned {
    position: absolute; left: 0; top: 0;
    height: 18px;
    border-radius: 9px; background: #ffc9ae;
    animation: earned 6s both;
}

.fill {
    position: absolute; left: 0; top: 0;
    height: 18px;
    overflow: hidden;
    border-radius: 9px; background: #ff5a1f;
    animation: fill 6s ease-in-out both;
}

.wave {
    position: absolute; left: -120px; top: 0;
    width: 120px; height: 18px;
    background: linear-gradient(to right, #ffffff00, #ffffffb0, #ffffff00);
    animation: wave 6s both;
}

.old { animation: go 6s both; }

.new { animation: come 6s both; }

@keyframes gain {
    from, 8% { transform: translateY(14px); opacity: 0; }
    13% { transform: translateY(-3px); opacity: 1; }
    16%, 48% { transform: translateY(0px); opacity: 1; }
    54%, to { opacity: 0; }
}

@keyframes earned {
    from, 14% { width: 290px; }
    22%, to { width: 480px; }
}

@keyframes fill {
    from, 26% { width: 290px; }
    48%, to { width: 480px; }
}

@keyframes wave {
    from, 50% { transform: translateX(0px); }
    70%, to { transform: translateX(620px); }
}

@keyframes go {
    from, 48% { transform: translateY(0px); opacity: 1; }
    53%, to { transform: translateY(-40px); opacity: 0; }
}

@keyframes come {
    from, 48% { transform: translateY(40px); opacity: 0; }
    54%, to { transform: translateY(0px); opacity: 1; }
}
```

</details>

### A menu

Big words, and one clear choice. All of its style is in how it arrives:

<img src="../../../images/css/core/18-animations/menu.webp" alt="A clip of a game menu over a picture of a fountain. Continue, New world, Friends, Settings and Quit slide in from the left one after another. Continue is on a white bar, with Riverside, day 214 beside it" width="720">

**The new idea: the same animation, a little later each time.** You did it for three elements in step 10. For a list, choose each one
by its number:

```css
@keyframes enter {
    from { transform: translateX(-60px); opacity: 0; }
}

.choice {
    animation: enter 0.5s ease-out both;
}

.choice:nth-child(2) {
    animation-delay: 0.07s;
}

.choice:nth-child(3) {
    animation-delay: 0.14s;
}
```

[animation-delay](../reference/motion/animations.md#animation-delay) changes only the wait, and leaves the rest of the line alone.
**Keep the steps between them small.** With `0.07s`, the whole menu is there in under a second. With `0.5s`, players would be
waiting for *Quit*.

<details>
<summary>All the CSS for the menu</summary>

```css
.choices {
    position: absolute; left: 34px; bottom: 34px;
    gap: 4px;
}

.choice {
    width: 330px; height: 58px;
    flex-direction: row; align-items: center; gap: 14px;
    padding: 0 20px;
    border-radius: 14px;
    animation: enter 0.5s ease-out both;
}

.word {
    color: white;
    font-size: 28px; font-weight: bold;
}

.note-text { color: #c9c9d0; font-size: 16px; }

.choice:first-child { background: white; }

.choice:first-child .word { color: #101012; }

.choice:first-child .note-text { color: #5d5d66; }

.choice:nth-child(2) { animation-delay: 0.07s; }

.choice:nth-child(3) { animation-delay: 0.14s; }

.choice:nth-child(4) { animation-delay: 0.21s; }

.choice:nth-child(5) { animation-delay: 0.28s; }

@keyframes enter {
    from { transform: translateX(-60px); opacity: 0; }
}
```

</details>

---

## Four more, in Minecraft style

An animation doesn't care what it's dressed in. Here are the same ideas with Minecraft's own letters, items and colours, for a mod
that should look like part of the game. They're in *Examples* as well.

### jeb_

Name a sheep *jeb_* in Minecraft, and its wool goes through every colour. So its card does too:

<img src="../../../images/css/core/18-animations/jeb.webp" alt="A clip of a card in a garden at dusk with a sheep called jeb_. Its wool changes from one colour to the next, and now and then it hops. The card's edge is made of blocks in the colours of wool, which turn slowly round it and glow. Under the sheep is a white Shear button" width="600">

**It's your neon edge again.** Only the wheel is different: it has blocks of colour where yours has a fade. The sheep is an
`EntityView`, and Minecraft changes its wool for you.

**The new idea: squash and stretch.** Something that only goes up and down looks like a lift. Press the sheep flatter before it
jumps and again as it lands, and it has weight:

```css
@keyframes hop {
    from, 60%, to { transform: translateY(0px) scale(1, 1); }
    66% { transform: translateY(6px) scale(1.05, 0.93); }
    78% { transform: translateY(-17px) scale(0.98, 1.03); }
    90% { transform: translateY(4px) scale(1.04, 0.95); }
}
```

The two numbers in `scale()` are the width, then the height. At `66%` the sheep is wider and lower, crouching. At `78%` it's in the
air, and a little taller. Its shadow has a set of its own, which is smallest at the same `78%`.

<details>
<summary>All the CSS for jeb_</summary>

```css
.pen {
    position: relative;
    width: 420px; height: 452px;
}

.pen text { color: white; font-family: "Minecraft"; }

.pen-glow {
    position: absolute; left: -8px; top: -8px;
    width: 436px; height: 468px;
    overflow: hidden;
    border-radius: 14px;
    filter: blur(20px) saturate(1.5);
}

.pen-edge {
    position: absolute; left: 0; top: 0;
    width: 420px; height: 452px;
    overflow: hidden;
    border-radius: 8px;
}

.wool {
    position: absolute; left: -190px; top: -174px;
    width: 800px; height: 800px;
    background: conic-gradient(#b02e26 0deg 33deg, #f9801d 33deg 65deg, #fed83d 65deg 98deg,
        #80c71f 98deg 131deg, #5e7c16 131deg 164deg, #169c9c 164deg 196deg,
        #3ab3da 196deg 229deg, #3c44aa 229deg 262deg, #8932b8 262deg 295deg,
        #c74ebd 295deg 327deg, #f38baa 327deg 360deg);
    animation: round 10s linear infinite;
}

.field {
    position: absolute; left: 6px; top: 6px; z-index: 0;
    width: 408px; height: 440px;
    overflow: hidden;
    border-radius: 4px; background: #14161c;
}

.garden {
    position: absolute; left: -12px; top: -12px; z-index: -3;
    width: 432px; height: 464px;
    background: image("wolfquest:textures/ui/garden.webp"); background-size: cover;
    background-position: center;
    filter: blur(3px);
}

.dusk {
    position: absolute; left: 0; top: 0; z-index: -2;
    width: 408px; height: 440px;
    background: linear-gradient(to bottom, #10122ab8, #10122a40 35%, #10122a4d 60%, #0c0d18f2 92%);
}

.shade {
    position: absolute; left: 122px; top: 314px; z-index: -1;
    width: 210px; height: 30px;
    border-radius: 15px; background: #000000aa;
    animation: shade 2.5s infinite;
    filter: blur(8px);
}

.sheep {
    position: absolute; left: 22px; top: 88px;
    width: 408px; height: 250px;
    animation: hop 2.5s infinite;
    filter: brightness(1.4) saturate(1.25);
}

.name-tag {
    position: absolute; left: 22px; top: 18px;
    font-size: 40px; text-shadow: 4px 4px 0 #00000099;
}

.fact {
    position: absolute; left: 22px; bottom: 82px;
    font-size: 16px; text-shadow: 2px 2px 0 #000000b0;
}

.shear {
    position: absolute; left: 20px; bottom: 20px;
    width: 368px; height: 48px;
    flex-direction: row; align-items: center; justify-content: center; gap: 10px;
    border-radius: 4px; background: white; box-shadow: inset 0 -5px 0 #c4c8d2;
}

.pen .shear text { color: #16181f; font-size: 24px; }

.tool { width: 32px; height: 32px; }

@keyframes round {
    to { transform: rotate(360deg); }
}

@keyframes hop {
    from, 60%, to { transform: translateY(0px) scale(1, 1); }
    66% { transform: translateY(6px) scale(1.05, 0.93); }
    78% { transform: translateY(-17px) scale(0.98, 1.03); }
    90% { transform: translateY(4px) scale(1.04, 0.95); }
}

@keyframes shade {
    from, 66%, 90%, to { transform: scale(1); opacity: 1; }
    78% { transform: scale(0.72); opacity: 0.55; }
}
```

</details>

### Notifications with items

<img src="../../../images/css/core/18-animations/toasts.webp" alt="A clip of three dark notifications in Minecraft's letters sliding in over a garden. A red bed says Home set. A bone says Fang joined your party. An emerald, on dark red, says You need 38 more emeralds, and gives a short shake" width="640">

**These play the same drawings as the white ones:** `visit`, `refuse` and `run-out`. Only the clothes are different. Once you've
drawn a movement you like, use it everywhere.

<details>
<summary>All the CSS for these. The three sets of drawings are with the white notifications</summary>

```css
.toasts {
    position: absolute; right: 18px; top: 34px;
    gap: 12px;
}

.toast {
    position: relative;
    width: 396px; height: 92px;
    overflow: hidden; flex-direction: row; align-items: center; gap: 16px;
    padding: 0 18px 4px 16px;
    border-radius: 6px; background: #1d1a17f2;
    animation: visit 6s both;
}

.toast text {
    color: white;
    font-family: "Minecraft"; font-size: 16px;
}

.pal { animation-delay: 0.35s; }

.short { background: #3a1512f5; animation: refuse 6s 0.7s both; }

.icon { width: 48px; height: 48px; }

.says { gap: 8px; }

.toast .detail { color: #b8aa9c; }

.left {
    position: absolute; left: 0; bottom: 0;
    width: 396px; height: 5px;
    background: #f0c24b;
    transform-origin: left center; animation: run-out 6s linear both;
}

.pal .left { animation-delay: 0.35s; }

.short .left { background: #ff6b5a; animation-delay: 0.7s; }
```

</details>

### An XP bar

<img src="../../../images/css/core/18-animations/xp.webp" alt="A clip of a green experience bar with notches over a picture of a red bridge, with the number 29 above it. It fills in three gulps. When it's full it flashes white, the number jumps and becomes 30, and a label with an enchanted book says Level 30. The best enchantments are open" width="640">

**The new idea: fill in gulps.** Picking up three orbs should feel like three things happening. So the bar grows, rests, grows, rests
and grows:

```css
@keyframes gulp {
    from, 5% { width: 331px; }
    14%, 20% { width: 388px; }
    28%, 34% { width: 452px; }
    44%, to { width: 552px; }
}
```

<details>
<summary>All the CSS for the XP bar</summary>

```css
.hud { width: 560px; align-items: center; }

.hud text { font-family: "Minecraft"; }

.count {
    position: relative;
    width: 120px; height: 50px;
    animation: jump 6s both;
}

.lv {
    position: absolute; left: 0; right: 0; top: 0;
    color: #a6ff3d;
    font-size: 40px; text-align: center;
    text-shadow: 4px 0 0 #101a0a, -4px 0 0 #101a0a, 0 4px 0 #101a0a, 0 -4px 0 #101a0a;
}

.track {
    position: relative;
    width: 560px; height: 26px;
    overflow: hidden;
    border: 4px solid #101a0a; border-radius: 4px; background: #2b3a20;
}

.green {
    position: absolute; left: 0; top: 0;
    height: 18px;
    overflow: hidden;
    background: linear-gradient(to bottom, #c6ff5e 35%, #6fd424 35%);
    animation: gulp 6s both;
}

.shine-through {
    position: absolute; left: -140px; top: 0;
    width: 140px; height: 18px;
    background: linear-gradient(to right, #ffffff00, #ffffffcc);
    animation: shine-through 1.5s linear infinite;
}

.notch {
    position: absolute; top: 0;
    width: 3px; height: 18px;
    background: #101a0aaa;
}

.notch:nth-child(2) { left: 54px; }

.notch:nth-child(3) { left: 109px; }

.notch:nth-child(4) { left: 164px; }

.notch:nth-child(5) { left: 219px; }

.notch:nth-child(6) { left: 275px; }

.notch:nth-child(7) { left: 330px; }

.notch:nth-child(8) { left: 385px; }

.notch:nth-child(9) { left: 440px; }

.notch:nth-child(10) { left: 495px; }

.notes-flash {
    position: absolute; left: 0; top: 0;
    width: 552px; height: 18px;
    background: #f4ffd9;
    animation: flash 6s both;
}

.said {
    height: 44px;
    flex-direction: row; align-items: center; gap: 10px;
    margin-top: 14px; padding: 0 16px 0 8px;
    border-radius: 4px; background: #11170ce6;
    animation: tell 6s both;
}

.said text { color: white; font-size: 16px; }

.book { width: 32px; height: 32px; }

.was { animation: was 6s both; }

.now { animation: tell 6s both; }

@keyframes gulp {
    from, 5% { width: 331px; }
    14%, 20% { width: 388px; }
    28%, 34% { width: 452px; }
    44%, to { width: 552px; }
}

@keyframes shine-through {
    to { transform: translateX(700px); }
}

@keyframes flash {
    from, 44% { opacity: 0; }
    46% { opacity: 1; }
    56%, to { opacity: 0; }
}

@keyframes jump {
    from, 44% { transform: scale(1); }
    48% { transform: scale(1.5); }
    53% { transform: scale(0.92); }
    57%, to { transform: scale(1); }
}

@keyframes was {
    from, 45% { opacity: 1; }
    45.5%, to { opacity: 0; }
}

@keyframes tell {
    from, 45% { transform: translateY(10px); opacity: 0; }
    49%, to { transform: translateY(0px); opacity: 1; }
}
```

</details>

### A menu with items

<img src="../../../images/css/core/18-animations/shortcuts.webp" alt="A clip of a menu over a picture of a garden gate. Five dark rows march in from the left one after another, each with a Minecraft item and a key: Map, Backpack, Quests, Abilities and Settings. Quests is gold and longer than the rest, and its book rocks from side to side" width="640">

**The new idea: go a little too far.** Each row slides `10px` past its place, then settles back, which makes it feel solid:

```css
@keyframes march {
    from { transform: translateX(-420px); }
    75% { transform: translateX(10px); }
}
```

Only *Quests* keeps moving afterwards, because it has something to collect. **If everything moves, nothing stands out.**

<details>
<summary>All the CSS for this menu</summary>

```css
.rows {
    position: absolute; left: 40px; top: 30px;
    gap: 6px;
}

.rows text {
    color: white;
    font-family: "Minecraft"; font-size: 16px;
}

.rows .place {
    margin-bottom: 8px;
    font-size: 32px; text-shadow: 3px 3px 0 #000000aa;
}

.row {
    width: 340px; height: 62px;
    flex-direction: row; align-items: center; gap: 14px;
    padding: 0 14px;
    border-radius: 5px; background: #1b1814f0;
    animation: march 0.6s ease-out both;
}

.called { flex-grow: 1; }

.rows .amount { color: #b8aa9c; }

.thing { width: 32px; height: 32px; }

.key {
    width: 28px; height: 28px;
    align-items: center; justify-content: center;
    border-radius: 4px; background: #ffffff1f;
}

.ready { width: 366px; background: #f0b429; }

.ready text { color: #2b1c02; }

.rows .ready .amount { color: #2b1c02; }

.ready .key { background: #2b1c0226; }

.ready .thing { animation: nod 1s ease-in-out infinite alternate; }

.row:nth-child(3) { animation-delay: 0.08s; }

.row:nth-child(4) { animation-delay: 0.16s; }

.row:nth-child(5) { animation-delay: 0.24s; }

.row:nth-child(6) { animation-delay: 0.32s; }

@keyframes march {
    from { transform: translateX(-420px); }
    75% { transform: translateX(10px); }
}

@keyframes nod {
    from { transform: rotate(-9deg); }
    to { transform: rotate(9deg) scale(1.12); }
}
```

</details>

---

## When to animate, and when not to

You can move anything now, so here's the other half of the skill:

- **Have one thing on a screen that never stops.** One glowing card says *look here*. Ten of them say nothing.
- **Keep small things short.** If players do it all day, such as opening a menu, finish in under a second.
- **Let things wait for each other.** The waits did as much for your card as the movements did.
- **Move things with [transform](../reference/motion/transforms.md#transform), and fade them with
  [opacity](../reference/images/filters.md#opacity).** They don't push anything else on the page around.

---

## The words you can add

For looking up later. They all go in the same `animation` line, in any order, except that the first time is how long it takes and
the second is how long it waits:

| You want | Add | For example |
|---|---|---|
| it to wait first | a second time | `animation: arrive 0.5s 0.3s` |
| three goes | a number | `animation: ping 1.6s 3` |
| every second go backwards | `alternate` | `animation: breathe 2s infinite alternate` |
| one steady speed | `linear` | `animation: turn 4s linear infinite` |
| to stay how it ended | `forwards` | `animation: fill 6s forwards` |
| to wear its first drawing while it waits, too | `both` | `animation: arrive 0.5s 0.3s both` |
| it frozen for now | `paused` | `animation: turn 4s linear infinite paused` |

[Animations](../reference/motion/animations.md) has each of them, with a clip, and [Scroll-driven
animations](../reference/motion/scroll-driven-animations.md) plays the same keyframes as a player scrolls.

---

## Try it yourself

1. Make the light **stop** while the mouse is over the card, and carry on from the same place when it leaves. The word you need is
   in the last row of the table above. On its own, it goes in a property called `animation-play-state`.
2. Give your card a **fire** edge: deep red, orange and pale yellow. How many animations do you have to change?

<details>
<summary>Answer: stop the light</summary>

```css
.card:hover .light {
    animation-play-state: paused;
}
```

**You should see:** the light stops wherever it is. Move the mouse away, and it carries on from there.

</details>

<details>
<summary>Answer: a fire edge</summary>

```css
.light {
    position: absolute; left: -120px; top: -260px;
    width: 800px; height: 800px;
    border-radius: 400px;
    background: conic-gradient(#c2200000 0deg, #c22000 70deg, #ff7a1f 115deg, #ffe9a8 160deg, #ffe9a800 180deg,
        #c2200000 180deg, #c22000 250deg, #ff7a1f 295deg, #ffe9a8 340deg, #ffe9a800 360deg);
    animation: turn 4s linear infinite;
}
```

**You should see:** the same light, burning.

<img src="../../../images/css/core/18-animations/fire.webp" alt="A clip of the card with a fire edge. Deep red, orange and pale yellow light travels round it and glows behind it" width="560">

You didn't have to change any. The drawings say *turn*, and they don't mind what they're turning.

</details>

---

## The finished files

The card's stylesheet and its page with every step in them. The other files are the same as in this lesson's mod.

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/card.css</code></summary>

```css
/* A plain card: nothing on it glows or moves yet */

.stage {
    width: 100%; height: 100%;
    align-items: center; justify-content: center;
    background: #0b0b0d;
}

.card {
    position: relative;
    width: 560px; height: 280px;
    animation: arrive 0.6s ease-out both;
}

.glow {
    position: absolute; left: -6px; top: -6px;
    width: 572px; height: 292px;
    overflow: hidden;
    border-radius: 30px;
    filter: blur(20px);
    animation: breathe 2s ease-in-out infinite alternate;
}

.face {
    position: absolute; left: 3px; top: 3px; z-index: 0;
    width: 554px; height: 274px;
    overflow: hidden;
    border-radius: 23px; background: #101012;
}

.photo {
    position: absolute; left: 0; top: 0; z-index: -2;
    width: 554px; height: 274px;
    background: image("wolfquest:textures/ui/moon-gate.webp"); background-size: cover; background-position: center;
    animation: drift 4s ease-in-out infinite alternate;
}

.dim {
    position: absolute; left: 0; top: 0; z-index: -1;
    width: 554px; height: 274px;
    background: linear-gradient(to bottom, #10101200 35%, #101012e0 88%);
}

.live {
    position: absolute; left: 22px; top: 22px;
    height: 32px;
    flex-direction: row; align-items: center; gap: 8px;
    padding: 0 13px 0 11px;
    border-radius: 16px; background: #000000a8;
}

.live text {
    color: white;
    font-size: 14px; font-weight: bold;
}

.live .players {
    color: #d6d6dc;
    font-weight: normal;
}

.dot {
    position: relative;
    width: 8px; height: 8px;
    border-radius: 4px; background: #ff4b4b;
}

.text {
    position: absolute; left: 26px; bottom: 22px;
    gap: 4px;
    animation: arrive 0.5s ease-out 0.3s both;
}

.name {
    color: white;
    font-size: 34px; font-weight: bold;
}

.about {
    color: #dcdce2;
    font-size: 16px;
}

.join {
    position: absolute; right: 24px; bottom: 24px;
    width: 184px; height: 50px;
    border-radius: 13px; background: white; color: #101012;
    font-size: 18px; font-weight: bold;
    animation: arrive 0.5s ease-out 0.45s both;
}

.edge {
    position: absolute; left: 0; top: 0;
    width: 560px; height: 280px;
    overflow: hidden;
    border-radius: 26px; background: #34343a;
}

.light {
    position: absolute; left: -120px; top: -260px;
    width: 800px; height: 800px;
    border-radius: 400px;
    background: conic-gradient(#22e6ff00 0deg, #22e6ff 70deg, #8a5bff 115deg, #ff3fb4 160deg, #ff3fb400 180deg,
        #22e6ff00 180deg, #22e6ff 250deg, #8a5bff 295deg, #ff3fb4 340deg, #ff3fb400 360deg);
    animation: turn 4s linear infinite;
}

@keyframes turn {
    to {
        transform: rotate(360deg);
    }
}

@keyframes breathe {
    from {
        opacity: 0.35;
    }

    to {
        opacity: 1;
    }
}

@keyframes drift {
    to {
        transform: scale(1.12);
    }
}

@keyframes ping {
    from {
        transform: scale(1);
        opacity: 0.8;
    }

    75%, to {
        transform: scale(3.2);
        opacity: 0;
    }
}

.ping {
    position: absolute; left: 0; top: 0;
    width: 8px; height: 8px;
    border-radius: 4px; background: #ff4b4b;
    animation: ping 1.6s ease-out infinite;
}

.shine {
    position: absolute; left: -190px; top: -220px;
    width: 90px; height: 720px;
    background: linear-gradient(to right, #ffffff00, #ffffff66, #ffffff00);
    transform: rotate(20deg);
    pointer-events: none;
    animation: sweep 4s ease-in-out infinite;
}

@keyframes sweep {
    from, 30% {
        transform: translateX(0px) rotate(20deg);
    }

    65%, to {
        transform: translateX(950px) rotate(20deg);
    }
}

@keyframes arrive {
    from {
        transform: translateY(40px);
        opacity: 0;
    }
}

@keyframes flare {
    30% {
        transform: scale(1.15);
    }
}

.card.joining .glow {
    animation: breathe 2s ease-in-out infinite alternate, flare 0.8s ease-out;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/CardPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class CardPage extends UIElement {

    public CardPage() {
        addClass("stage");

        // The light is there twice: once for the glow behind the card, and once for its edge
        UIElement glow = box("glow", box("light"));
        UIElement edge = box("edge", box("light"));

        UIElement live = box("live", box("dot", box("ping")), text("", "Live"), text("players", "7 of 10 players"));
        UIElement words = box("text", text("name", "Moon Gate"), text("about", "Hide and seek, on until 9 pm"));
        Button join = new Button("Join");
        join.addClass("join");

        UIElement face = box("face", box("photo"), box("dim"), live, words, join, box("shine"));
        UIElement card = box("card", glow, edge, face);
        append(card);

        // Pressing Join flares the glow, or starts the flare again if it's already going
        join.onPressed.connect(() -> {
            for (Animation each : glow.getAnimations()) {
                if ("flare".equals(each.animationName())) {
                    each.currentTime(0);
                }
            }
            card.addClass("joining");
        });

        // Once the flare is over, the class comes off, so the next press can put it back
        glow.onAnimation.connect(event -> {
            if (event.name().equals("flare") && event.phase() == AnimationPhase.END) {
                card.removeClass("joining");
            }
        });
    }

    private static UIElement box(String name, UIElement... inside) {
        UIElement box = new UIElement();
        box.addClass(name);
        for (UIElement each : inside) {
            box.append(each);
        }
        return box;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        if (!name.isEmpty()) {
            text.addClass(name);
        }
        return text;
    }
}
```

</details>

---

## You can now

- draw a movement with `@keyframes`, and play it forever, there and back, or once
- build a neon edge, and a streak of light, out of a few simple shapes
- make something wait, then move, with percentages
- bring a screen in one piece at a time
- put several elements on one clock, like a film
- take any of seven finished examples for your own mod

---

## Next

Your card moves like it's alive. Its letters still look like everybody else's. [Lesson 19, Fonts: use your own](19-fonts.md) gives
your words a look of their own, from carved wood to glowing neon. **Or stay with what moves:** [Animations: everything that moves](../animations/README.md)
has a lesson for each kind, from a panel that folds open to a drawer that people can throw.
