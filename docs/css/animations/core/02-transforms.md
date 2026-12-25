---
title: "Transforms: move, turn, grow and flip an element"
description: Lift a flash card off its desk, tilt it, and turn it over to see its back, without disturbing anything around it.
sidebar_position: 2
kind: lesson
---

# Transforms: move, turn, grow and flip an element

<!-- remake: python tools/studio/studio.py take css/animations/core/02-transforms -->

Pick up a playing card, and it comes off the table. It tips a little in your hand. Turn it over, and there's something on the back.

On a screen, a card is a rectangle that sits where the layout put it. Four small CSS properties are enough to make it feel like the one in your hand:

<p><img src="../../../../images/css/animations/core/02-transforms/opening.webp" alt="A clip of a cream flash card on a blue desk, with a drawing of a fox and the words der Fuchs. The pointer reaches it, and it lifts and tilts. A press turns it over, as if it were a real card, and its green back says the fox. Another press turns it back" width="720"></p>

**Get ready to:**

- lift the card, tilt it and make it grow
- choose the point that it turns round
- turn it over, and give it a back
- make it look as if it's really there

---

## Where you'd use it

<p><img src="../../../../images/css/animations/core/02-transforms/uses.webp" alt="A clip of six small UIs: a photo that grows out of its grid, a price tag that swings from its corner, a menu that slides in from the edge, a jacket that turns to show its back, a map pin that lifts, and a sticker that straightens on a laptop" width="866"></p>

---

## What a transform is

You could already move the card, with a `margin`. But a margin is part of the layout, so everything beside it has to make room.

**A transform leaves the layout alone.** The element keeps its place, and only its picture moves. Here, the middle card of each row goes down:

<p><img src="../../../../images/css/animations/core/02-transforms/margin-or-translate.webp" alt="Two rows of three cards with a line of words under each. In the first, margin-top moves the middle card down, and the words under the row are pushed down too. In the second, translate moves the middle card just as far, over the words, which stay where they were. A dashed outline shows the place that the card still has" width="700"></p>

The dashed line is the place that the second card still has. It's as if you'd lifted a photo off a page, and left its outline.

That's why you'll use transforms for nearly everything that moves. Nothing else on the page has to be worked out again.

---

## What you need

- **[Lesson 1: Transitions: glide from one look to another](01-transitions.md), read.** You'll use one line from it.
- **A fresh copy of [this lesson's mod](../../../../examples/css/animations/core/02-transforms/),** open in the game. Copy the whole folder to a new place, such as `my-flash-cards`,
  start the game from there, and open *Flash cards* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/flash-cards.css`,** open in your editor. It's the only file you'll change.
  A rule that isn't in the file yet goes at its end. For the others, each step says which rule to change.

### What's in the mod

One card on a desk. Pointing at it and pressing it do nothing yet:

<p><img src="../../../../images/css/animations/core/02-transforms/start.webp" alt="A cream flash card with a fox and the words der Fuchs, lying straight on a blue desk. Under it is: card 4 of 12" width="400"></p>

There's something you can't see: the card is inside another element, with the class `place`. **The place never moves. Only the card in it does.** Here's why:

If you point near the bottom of a card and it lifts, it moves out from under your pointer. So you're not pointing at it any more, and it comes back down. Then you *are*, so it lifts, and it goes on
like that, up and down, as long as you stay there. The place stays under your pointer, so it's the place that you'll ask about: `.place:hover .card`.

The place also gets the class `turned` when you press it. You'll need that for its back.

---

## Pick it up

### 1. Lift it

`translate` moves an element: how far to the right, then how far down. So to go **up**, the second number needs a minus:

```css
.place:hover .card {
    translate: 0 -8px;
}
```

Let it glide there, with the line you know from the last lesson, in `.card`:

```css
.card {
    width: 100%;
    height: 100%;
    transition: translate 0.2s;
}
```

**You should see:** the card rises a little when you point at it, and settles when you leave.

<p><img src="../../../../images/css/animations/core/02-transforms/step-1.webp" alt="A clip of the card. The pointer moves onto it, and it rises a little. The words under it don't move. The pointer leaves, and it goes back" width="460"></p>

**If you don't:** if it sinks, the minus is missing.

---

### 2. See what a margin would do

Let's do it wrong once. Add this as well, and point at the card:

```css
.place:hover {
    margin-top: -40px;
}
```

**You should see:** *Card 4 of 12* jumps up as well. The place takes up less room now, so everything else had to move along.

<p><img src="../../../../images/css/animations/core/02-transforms/step-2.webp" alt="A clip of the card. As the pointer reaches it, the card jumps, and so do the words under it. When the pointer leaves, both jump back" width="460"></p>

**If you don't:** look at the words under the card, not at the card.

Take that rule out again. The card should lift, and nothing else should.

---

### 3. Tilt it, and bring it closer

`rotate` turns it, and `scale` makes it bigger or smaller. Before you save this, guess: does `3deg` tip it to the left, or to the right?

```css
.place:hover .card {
    translate: 0 -8px;
    rotate: 3deg;
    scale: 1.05;
}
```

```css
.card {
    width: 100%;
    height: 100%;
    transition: translate 0.2s, rotate 0.2s, scale 0.2s;
}
```

- **`rotate: 3deg`** turns it clockwise, by three degrees. There are `360deg` in a whole turn, so this is only a hint of one. A minus turns it the other way.
- **`scale: 1.05`** makes it 1.05 times as big. `2` is twice the size, and `0.5` is half. `1` changes nothing.

**You should see:** the card comes up to meet you, slightly crooked.

<p><img src="../../../../images/css/animations/core/02-transforms/step-3.webp" alt="A clip of the card. When the pointer reaches it, it rises, tips a little to the right and gets slightly bigger. It goes back when the pointer leaves" width="460"></p>

**If you don't:** if one of the three jumps, its name is missing from the `transition`.

It's tempting to use bigger numbers. Try `rotate: 20deg` and `scale: 1.4`, and you'll see why real apps don't.

---

### 4. Choose the point it turns round

An element turns round its middle, like a wheel. But that's not how you'd hold a card. You'd hold it by the bottom edge, and it'd swing like a windscreen wiper.

**`transform-origin`** says which point stays where it is. A pin marks it here, and both cards turn by the same `14deg`:

<p><img src="../../../../images/css/animations/core/02-transforms/origins.webp" alt="A clip of two cards, each with a red pin. The first has its pin in the middle and turns round it like a wheel. The second has its pin at the middle of its bottom edge and swings like a windscreen wiper" width="700"></p>

Add this to `.card`:

```css
    transform-origin: bottom center;
```

**You should see:** the card's bottom edge hardly moves now, and its top leans over.

<p><img src="../../../../images/css/animations/core/02-transforms/step-4.webp" alt="A clip of the card. It lifts and leans to the right from its bottom edge, which stays nearly where it was" width="460"></p>

**If you don't:** it's a small difference at `3deg`. Try `20deg` for a moment.

It counts for `scale` too. This card now grows upwards, out of its bottom edge.

---

### 5. Say it all in one line

You'll often see these three written as one property, `transform`, with a function for each. This does the same as before:

```css
.place:hover .card {
    transform: translateY(-8px) rotate(3deg) scale(1.05);
}
```

```css
.card {
    width: 100%;
    height: 100%;
    transform-origin: bottom center;
    transition: transform 0.2s;
}
```

`translateY` only moves it up and down, so it has one length.

**You should see:** no change at all. **That's right:** it's another way to write it.

**If you don't:** check that each function has its brackets, and that there's no comma between them.

So why bother? Because **in `transform`, you choose the order, and the order counts.** Each function changes what the next one means. Move and then turn, or turn and then move:

<p><img src="../../../../images/css/animations/core/02-transforms/order.webp" alt="A clip of two cards that start in the same place. With translateX(120px) rotate(40deg), the first moves to the right and turns on the spot. With rotate(40deg) translateX(120px), the second ends up lower down, because it turned first and then moved in the direction it was facing" width="700"></p>

It's like *walk three steps, then turn right* and *turn right, then walk three steps*. You don't end up in the same place.

Written as three properties, it's always move, then turn, then grow. That's nearly always what you want.

**You can stop here if you like.** These five steps are enough for most of what you'll ever make.

---

## Turn it over

This is the tricky part, so we'll take it one small step at a time.

### 6. Turn it round

So far the card has turned like the hands of a clock. Put a `y` in front of the angle, and it turns like a **door**. Half a turn is `180deg`:

```css
.place.turned .card {
    rotate: y 180deg;
}
```

Give it half a second to get there. In `.card`, the `transition` gets one more part:

```css
    transition: transform 0.2s, rotate 0.5s;
```

Save it, and press the card.

**You should see:** it swings round, and you're looking at a fox through the back of the paper. The words are back to front.

<p><img src="../../../../images/css/animations/core/02-transforms/step-6.webp" alt="A clip of the card. A press swings it round until it shows the same fox, with the words der Fuchs back to front, as in a mirror. A second press swings it back" width="460"></p>

**If you don't:** if it spins like a wheel instead, the `y` is missing.

---

### 7. Give it a back

A real card has something else there. It's in the mod already: an element with the class `back`, which has been hidden with `display: none`. It lies exactly on top of the front. Take that line out, and
turn it round half a turn of its own instead, so that it faces away from you to begin with:

```css
.back {
    rotate: y 180deg;
    background: #2f9e6e;
    color: #ffffff;
}
```

Now there are two faces, back to back, like two cards glued together. You should only ever see the one that's facing you. **`backface-visibility: hidden`** makes a face invisible from behind. Both of them need it, so add it to `.face`:

```css
    backface-visibility: hidden;
```

Press the card.

**You should see:** the same as before, a fox back to front. **That's right.** The back's there, but something still flattens it. That's the next step.

**If you don't:** if you see green straight away, the back's own half turn is missing.

---

### 8. Keep the two faces apart

When CrystalGUI turns an element, it first draws everything inside it onto one flat sheet, like a photo. Then it turns the photo. But a photo of a card has no back.

One line says *don't flatten them, let each face stand where it is*. Add it to `.card`:

```css
    transform-style: preserve-3d;
```

**You should see:** a press turns the card over, and its green back says *the fox*.

<p><img src="../../../../images/css/animations/core/02-transforms/step-8.webp" alt="A clip of the card. A press squeezes it narrower and narrower until it's a line, then it widens again with its green back showing, which says the fox. A second press turns it back" width="460"></p>

**If you don't:**

- **You still see the fox after a press:** the new line isn't in `.card`.
- **It's green from the start, and back to front:** `backface-visibility: hidden` is missing from `.face`.
- **It's green from the start, and there's nothing at all after a press:** the back's own half turn is missing.

---

### 9. Move your eye closer

Something's off. It doesn't turn so much as get narrower, like a sliding door. When a real card turns, the edge that comes towards you looks bigger, and the far one looks smaller.

For that, CrystalGUI has to know how far away your eye is. That's **`perspective`**, and it goes on the element **around** the one that turns. Add it to `.place`:

```css
    perspective: 800px;
```

A small number is an eye right up against the card, and everything looks dramatic. A large one is an eye across the room:

<p><img src="../../../../images/css/animations/core/02-transforms/perspective.webp" alt="A clip of three cards swinging back and forth. At 300px the near edge looms much taller than the far one. At 800px it's a gentle difference. With no perspective, the card only gets narrower" width="800"></p>

**You should see:** the card swings round like a real one.

<p><img src="../../../../images/css/animations/core/02-transforms/step-9.webp" alt="A clip of the card turning over. The edge that swings towards the reader grows taller as the other gets shorter, and the green back comes round" width="460"></p>

**If you don't:** if nothing has changed, `perspective` is on the card itself. It belongs on `.place`.

**There it is:** a card that you could pick up. Try `300px` before you go on, just for fun.

---

## A hand of cards

Open *A hand of cards* from the launcher. It's in the same mod, and you know everything that's in it:

<p><img src="../../../../images/css/animations/core/02-transforms/hand.webp" alt="A clip of five cards fanned out on a green table, like a hand of cards. The pointer passes over them, and each one slides up out of the fan as it's reached, then sinks back" width="720"></p>

All five are in exactly the same place, on top of each other. Each one is turned by a different angle, round a point far *below* the hand:

```css
.place {
    position: absolute;
    left: 0;
    top: 30px;
    width: 130px;
    height: 180px;
    transform-origin: 65px 520px;
    cursor: pointer;
}

.place:nth-child(1) { rotate: -20deg; }
.place:nth-child(2) { rotate: -10deg; }
.place:nth-child(3) { rotate: 0deg; }
.place:nth-child(4) { rotate: 10deg; }
.place:nth-child(5) { rotate: 20deg; }
```

- **`65px 520px`** is the point: in the middle of the card, and a long way under it. That's where your wrist would be.
- **`:nth-child(2)`** is *the second one in its container*.

The rest is step 1: `.place:hover .card` moves up. The card's place is turned, so for the card, *up* is along its own length. It slides straight out of the fan. The stylesheet is `hand.css`, beside the
other one. Change `520px` to `300px`, and see what happens to the hand.

---

## Two more, for a rainy day

- **Mirror it.** `scale: -1 1` flips an element from left to right, such as an arrow that should point the other way. With two numbers, the first is across and the second is down.
- **Slant it.** `transform: skewX(-10deg)` leans it to the right, like *italic* letters.

[Transforms](../../reference/motion/transforms.md) has every function, and says how to help a big one move smoothly.

---

## Try it yourself

**Turn the card over the top,** instead of round the side.

`y` made it turn like a door. Which letter is left, for something that turns like the lid of a box? You'll have to change it in two places, and it's worth thinking about why.

<details>
<summary>Show the answer</summary>

It's `x`:

```css
.place.turned .card {
    rotate: x 180deg;
}

.back {
    rotate: x 180deg;
    background: #2f9e6e;
    color: #ffffff;
}

.card {
    width: 100%;
    height: 100%;
    transform-origin: center;
    transform-style: preserve-3d;
    transition: transform 0.2s, rotate 0.5s;
}
```

The back has to face away in the same direction that the card turns. If you only change the card, the back comes round upside down.

And the `transform-origin`? The card turns round its bottom edge, so without that change it'd land below the place where it was, like a page of a calendar that's been turned.

<p><img src="../../../../images/css/animations/core/02-transforms/answer.webp" alt="A clip of the card turning over from top to bottom, like the lid of a tin, until its green back shows the right way up" width="460"></p>
</details>

---

## The finished files

This is the file you changed. The rest are the same as in the mod you started with.

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/flash-cards.css</code></summary>

```css
/* A flash card, lying still on a desk */

.desk {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 28px;
    background: linear-gradient(160deg, #3d5a80, #22304a);
}

.place {
    width: 240px;
    height: 300px;
    cursor: pointer;
    perspective: 800px;
}

.card {
    width: 100%;
    height: 100%;
    transform-origin: bottom center;
    transition: transform 0.2s, rotate 0.5s;
    transform-style: preserve-3d;
}

.face {
    position: absolute;
    left: 0;
    top: 0;
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 22px;
    border-radius: 18px;
    box-shadow: 0 10px 24px #0d162655;
    backface-visibility: hidden;
}

.front {
    background: #fffaf0;
    color: #2b1d18;
}

.back {
    rotate: y 180deg;
    background: #2f9e6e;
    color: #ffffff;
}

.fox {
    width: 160px;
    height: 140px;
    background: url("mymod:textures/gui/fox.svg") center / contain no-repeat;
}

.word {
    font-size: 30px;
    font-weight: bold;
}

.hint {
    font-size: 15px;
}

.count {
    color: #b8c7de;
    font-size: 16px;
}

.place:hover .card {
    transform: translateY(-8px) rotate(3deg) scale(1.05);
}

.place.turned .card {
    rotate: y 180deg;
}
```

</details>

---

## You can now

- move, turn and grow an element, and leave everything around it in peace
- choose the point that it turns round
- turn a card over, with something on its back
- make a turn look deep, or flat

---

## Next

Your card lifts and turns at an even, polite speed. [Lesson 3: Easing and springs: decide how a movement feels](03-easing-and-springs.md) is about the other half: the same movement can feel heavy, nervous or alive, and it only takes one word.

**Use it today:** in [the cards guide](../guides/06-cards.md), you deal cards, fan them out and lean them towards the pointer.
