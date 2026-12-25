---
title: "Cards: deal them, fan them, lean them, flick them and hold one up"
description: Make cards that feel like something you hold, with a deal, a hand that makes room, a lean with light on it, a row to flick through and one card that comes to the middle.
sidebar_position: 6
kind: task
---

# Cards: deal them, fan them, lean them, flick them and hold one up

<!-- remake: python tools/studio/studio.py take css/animations/guides/06-cards -->

A picture with a name under it is a list entry. A *card* is something you want to pick up. The difference is all in how it moves. You'll make five movements for a table full of night birds:

<p><img src="../../../../images/css/animations/guides/06-cards/opening.webp" alt="A clip of a green card table. A deck deals five cards into a hand, one after another. The pointer goes along the hand, and each card rises while its neighbours move apart. The nightjar is pressed: it flies to the middle and gets big, and the table goes dark. It leans towards the pointer, and a soft light runs over it. It flies back into its place. Then a row of cards is flicked, and the card in the middle always faces us" width="720"></p>

**What the five have in common: a card is a thing.** It has a front, it's stiff, and light falls on it. So it doesn't stretch like a drop of water, as the sliding line in [Guide 4](04-menus-and-tabs.md) does. It turns, it lies on top of others, and it catches the light:

<p><img src="../../../../images/css/animations/guides/06-cards/light.webp" alt="A drawing of a card from the side, three times, with an eye in front of it. The pointer is at the top, in the middle and at the bottom. At the top, the card's upper edge leans back, and the light is at the lower end. In the middle, it's straight, and the light is in the middle. At the bottom, it's the other way round" width="820"></p>

| | What | What makes it a thing |
|---|---|---|
| 1 | [Dealt from the deck](#dealt-from-the-deck) | it comes from somewhere |
| 2 | [A hand that makes room](#a-hand-that-makes-room) | it can't be where another card is |
| 3 | [It leans towards the pointer](#it-leans-towards-the-pointer) | it has a surface, and the light moves on it |
| 4 | [A row you flick through](#a-row-you-flick-through) | it keeps going when you let go |
| 5 | [A card that comes to the middle](#a-card-that-comes-to-the-middle) | it's either in your hand or in front of you, and never in both |

---

## What you need

- **[Lesson 2: Transforms](../core/02-transforms.md) and [Lesson 5: Keyframes](../core/05-keyframes.md).** For the row, [Lesson 13: Follow a drag](../core/13-follow-a-drag.md) helps.
- **A fresh copy of [this guide's mod](../../../../examples/css/animations/guides/06-cards/),** open in the game. Copy the whole folder to a new place, start the game from there, and open *Night Birds* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/birds.css`, open in your editor.** Everything on this page goes at its end.

**The Java gives the numbers, and you decide what they mean.** Each card in the hand has its number in `--n`, from `0` to `4`. The row knows which card is in the middle, `--at`. The card that's held up knows where the pointer is, `--x` and `--y`. You won't write any Java.

---

## Dealt from the deck

There's a deck at the bottom right. Press it, and five cards are in your hand, at once. A card has to *come* from the deck. So each one starts there, a bit turned, and as small as the deck is:

```css
.place .card {
    animation: deal 0.4s ease-out backwards;
    animation-delay: calc(var(--n, 0) * 0.09s);
}

@keyframes deal {
    from {
        translate: calc(302px - (var(--n, 0) - 2) * 70px) 10px;
        rotate: 60deg;
        scale: 0.77;
    }
}
```

- **The deck is `302px` to the right of the middle card.** The cards lie `70px` apart, so card `4` is `140px` closer to the deck than card `2` is. The sum takes that off for each card, and they all start at the same spot.
- **`--n` times `0.09s`** is the wait. Card `0` starts at once, and card `4` after `0.36s`.
- **`backwards`** keeps each card on the deck while it waits its turn.

<p><img src="../../../../images/css/animations/guides/06-cards/deal.webp" alt="Four moments of the deal. The first card has left the deck. Three cards are on their way, turning. Four are in the hand, and the last is on its way. All five are in the hand" width="880"></p>

**You should see:** press the deck. One card after another flies into your hand.

**If you don't:** if they all fly in as one block, look for `animation-delay`. If they show up in the hand first and then start from the deck, `backwards` is missing.

> **Change it:** deal them from above, as somebody sitting opposite you would. In `from`, that's `translate: 0 -400px`.

---

## A hand that makes room

The five cards lie flat beside each other. In a hand, they're a fan. The middle card is `--n: 2`, so take `2` off, and you know which side each one's on: `-2`, `-1`, `0`, `1` or `2`.

```css
.place .card {
    --side: calc(var(--n, 0) - 2);
    rotate: calc(var(--side) * 6deg + var(--crooked, 0deg));
    translate: 0 calc(var(--side) * var(--side) * 6px);
}
```

- **`--side` times `6deg`** turns the left ones to the left, and the right ones to the right.
- **`--side` times itself** is `4, 1, 0, 1, 4`. So the outer cards are `24px` lower, the next ones `6px`, and the middle one isn't. That's the curve of a fan.
- **`--crooked`** comes from the Java. It's a degree or two, another one for each card, because nobody holds five cards perfectly.

**You should see:** a fan.

Now choose one. The card under the pointer rises, stands straight, and comes to the front:

```css
.place .card {
    transition: translate 0.2s ease-out, rotate 0.2s ease-out, scale 0.2s ease-out;
}

.place:hover .card {
    rotate: 0deg;
    translate: 0 -30px;
    scale: 1.12;
}

.place:hover {
    z-index: 1;
}
```

**`z-index: 1`** paints this place over the others. Without it, the next card would still lie on top.

**`:hover` is on the place, and the card in it moves.** The place itself stays where it is. If the card were to run away from under the pointer, it wouldn't be hovered any more, and it'd fall back, and rise, and fall back.

**You should see:** go along the hand, and one card after another looks up.

It's on top of its neighbours, though, and you can't read them. In your real hand, they'd make room. All the cards after it move to the right, and all those before it to the left:

```css
.place:hover ~ .place .card {
    translate: 26px calc(var(--side) * var(--side) * 6px);
}

.place:has(~ .place:hover) .card {
    translate: -26px calc(var(--side) * var(--side) * 6px);
}
```

- **`.place:hover ~ .place`** is *every place that comes later than the one you're pointing at*.
- **`.place:has(~ .place:hover)`** is the other way round: *every place that has the one you're pointing at somewhere after it*.

<p><img src="../../../../images/css/animations/guides/06-cards/hand.webp" alt="A clip of the hand from the front. The pointer goes along it from left to right and back. The card under it rises and stands straight, and the cards on both sides move away from it" width="700"></p>

**You should see:** the hand opens wherever you are, like water around a finger.

**If you don't:** if only the right side moves, look at the brackets in `:has(~ .place:hover)`. The `~` is *inside* them.

> **Change it:** let the card straight after it move further than the rest, because that's the one in the way. `+` is *only the next one*: `.place:hover + .place .card { translate: 34px calc(var(--side) * var(--side) * 6px); }`.

---

## It leans towards the pointer

Press a card. It's in the middle now, and it's big. It's also as flat as a photo. The Java tells it where the pointer is, as two numbers from `-1` to `1`:

```java
Vector2f spot = lean.toLocal(move.getPosition().x(), move.getPosition().y());
lean.setVariable("--x", "" + (spot.x / lean.box().width() * 2 - 1));
lean.setVariable("--y", "" + (spot.y / lean.box().height() * 2 - 1));
```

At the left edge, `--x` is `-1`. In the middle it's `0`, and at the right edge it's `1`. Turn the card by it:

```css
.lean {
    perspective: 800px;
}

.lean .card {
    transform: rotateY(calc(var(--x, 0) * 14deg)) rotateX(calc(var(--y, 0) * -14deg));
}
```

**`rotateY` turns it round an upright line,** so it's the one for left and right. `rotateX` is for up and down. With a plus, it tips the *upper* edge away from you. And that's what you want when the pointer's at the top, where `--y` is `-1`. So it needs the minus, to make a plus of it. `14deg` is a lot already.

**You should see:** the card leans wherever you go. And when you leave, it snaps back.

Following should be quick, and going back should be calm. The Java says which is which, with the class `touched`:

```css
.lean .card {
    transition: transform 0.4s ease-out;
}

.touched .card {
    transition: transform 0.08s linear;
}
```

Now it moves well, and it still looks like cardboard. **Without light, nobody believes that it turns.** There's an empty layer on top of the picture. Put a soft light on it, and let it run the *other* way:

```css
.lean .shine {
    background: radial-gradient(circle, #ffffff73, #ffffff00 55%);
    opacity: 0;
    translate: calc(var(--x, 0) * -90px) calc(var(--y, 0) * -90px);
    transition: opacity 0.3s;
}

.touched .shine {
    opacity: 1;
}
```

**You should see:** lean it to the left, and the light runs to the right. That's what the lamp over your table does on a glossy card.

**And now turn it into a window.** The picture isn't one drawing. It's a moon, a bird and some grass, one on top of another. Give each its own way:

```css
.lean .moon {
    translate: calc(var(--x, 0) * 14px) calc(var(--y, 0) * 14px);
}

.lean .bird {
    scale: 1.06;
    translate: calc(var(--x, 0) * -5px) calc(var(--y, 0) * -5px);
}

.lean .grass {
    scale: 1.12;
    translate: calc(var(--x, 0) * -12px) calc(var(--y, 0) * -8px);
}
```

The moon goes *with* the pointer, and the bird and the grass go against it. Your eyes know that from every train ride: what's far away travels with you, and what's near rushes past. `scale` makes the near layers a bit bigger, so that their edges never show.

<p><img src="../../../../images/css/animations/guides/06-cards/lean.webp" alt="A clip of the same barn owl card three times, leaning in a slow circle. The first only leans. The second has a light that runs over it the other way. In the third, the moon, the owl and the grass move by different amounts as well, and it looks like a window with a night behind it" width="820"></p>

**You should see:** the third one. It has a depth that isn't there.

**If you don't:** if it leans *away* from you, the minus is at the wrong place. If it looks squashed instead of turned, the `perspective` isn't on the element *around* the card.

> **Change it:** make it a rare card. Give the shine a rainbow: `background: linear-gradient(115deg, #ff000000 30%, #ffe06680 42%, #66ffcc80 50%, #b38cff80 58%, #ff000000 70%)`.

---

## A row you flick through

In the row at the top, all the cards look at you, and none is more important than another. Which one is in the middle? Each card has its number, `--i`, and the row has `--at`. So the mod has done the sum already: `--off` is how many places a card is from the middle. It's `-1` for the one on the left of it, and `2` for the second one on the right.

A card in the middle should face you, and one at the side should turn away. But only up to a point:

```css
.slot {
    --turned: clamp(-1, var(--off, 0), 1);
    transform: rotateY(calc(var(--turned, 0) * -48deg)) scale(calc(1.12 - 0.2 * abs(var(--turned, 0))));
}
```

- **`clamp(-1, var(--off, 0), 1)`** keeps it between `-1` and `1`. Without it, a card that's five places away would be turned by `240deg`.
- **`abs(…)`** is a number without its minus, so `-1` and `1` are both `1`. A card at either side is `0.2` smaller than the one in the middle.

**You should see:** the middle card is big and looks at you, and the others look past you, like doors that are half open.

Pull the row to the side. It follows, and jumps to the next card when you let go. Let it roll there:

```css
.slot {
    transition: translate 0.5s ease-out, transform 0.5s ease-out;
}

.pulled .slot {
    transition: none;
}
```

As always: whatever's in a hand has no transition. When you let go, the Java looks at how fast you were, and adds a bit in that direction. Then it takes the nearest whole number:

```java
turn(Math.round(at + speed * 200));       // speed is in cards for each millisecond
```

<p><img src="../../../../images/css/animations/guides/06-cards/flick.webp" alt="A clip of the row of cards. First it's pulled slowly by one card, and it stops at the next one. Then it's flicked with a pull of the same length, and it rolls on to the last card. The card in the middle always faces us, and the ones beside it turn away" width="720"></p>

**You should see:** a slow pull takes you one card further. A quick flick over the same distance takes you two or three.

**If you don't:** if it's rubbery while you pull, `.pulled .slot` has to come *after* `.slot` in the file.

> **Change it:** make it a wheel. Let the cards at the side sink a little as well, with `translateY(calc(12px * var(--turned, 0) * var(--turned, 0)))` in front of the `rotateY`.

---

## A card that comes to the middle

You've been pressing cards all this time, and the big one was simply there. But it's the same card! It has to *come*. The Java measures where its place in your hand is, seen from the middle of the page, and writes it into `--from-x` and `--from-y`. So let it start there, as small as it is in your hand:

```css
.big {
    animation: come 0.35s ease-out;
}

@keyframes come {
    from {
        translate: var(--from-x, 0px) var(--from-y, 0px);
        scale: 0.41;
    }
}
```

**`0.41`** is the width of a card in your hand, `110px`, divided by the width of the big one, `270px`.

**You should see:** it flies out of your hand and grows. But it's still in your hand, too. Now there are two of them.

**A thing is only ever in one place.** While the big card's out, the Java gives its place in your hand the class `empty`. Hide the card there, and the trick works:

```css
.empty .card {
    opacity: 0;
}
```

And the table gets dark, slowly enough that you notice it's still there:

```css
.veil {
    animation: darken 0.25s ease-out;
    transition: background 0.25s;
}

@keyframes darken {
    from {
        background: #06130f00;
    }
}
```

Press again, and it should go home, the same way. The Java adds the class `leaving`, waits until the movement's over, and only then takes the big card away:

```css
.big {
    transition: translate 0.3s ease-in-out, scale 0.3s ease-in-out;
}

.leaving .big {
    translate: var(--from-x, 0px) var(--from-y, 0px);
    scale: 0.41;
}
```

<p><img src="../../../../images/css/animations/guides/06-cards/middle.webp" alt="Four moments of a card that comes to the middle. The hand, with the nightjar under the pointer. The nightjar a bit bigger and higher, with a gap in the hand. Nearly in the middle, and the table darker. In the middle and big, with its numbers under it" width="880"></p>

**You should see:** out of the hand, into the light, and back into the gap that it left.

**If you don't:** if it comes from the corner of the window, `--from-x` and `--from-y` weren't there yet. They have to be set before the card is added.

> **Change it:** let it turn over on the way, and show its back first. It needs `rotate: y 180deg` in `from`. Then look at the first moment closely: you see its front, mirrored. The back of a card is a second element, and [backface-visibility](../../reference/motion/transforms.md#backface-visibility) has the whole trick.

> **There's another way.** [Lesson 9: View transitions](../core/09-view-transitions.md) can fly an element from one place to another without any measuring. It's shorter, and here you can lean the card while it's still arriving.

---

## Use them in your own app

- **It doesn't have to be a card.** A friend's profile, an album, a level, a car: anything that's one of many, and nice to look at.
- **Lean one thing at a time.** Twenty cards that all follow the pointer are a field of sunflowers. Lean the one that's chosen.
- **The numbers under it have to stay readable.** `14deg` is fine for a picture. For something with text to read, use `4deg`.
- **They need another way in.** Somebody with a keyboard can't flick. The arrow keys can call `turn(at + 1)`, and it rolls just as well.
- **Build cards out of a few big layers.** Each of these has four. A hand of five is nothing for the game. For a thousand cards, only draw those that are on the screen.

All of it is in the [finished mod](../../../../examples/css/animations/guides/06-cards-finished/).

---

## More things to hold

<p><img src="../../../../images/css/animations/guides/06-cards/more.webp" alt="A clip of six more, with the pointer going from one to the next. A boarding pass, whose end tears off. A photo that drops onto two others. A coffee card that gets its fifth stamp. A book whose cover opens. A playing card, face down, whose corner is lifted to show an ace. A pack of cards that spreads out like stairs" width="880"></p>

<details>
<summary>The code of these six</summary>

Each one is its elements, written as this guide's Java makes them, and then its rules. Your Java adds the class `on` to it when it's time.

**pass**. The end hangs on by its lower corner for a moment.

```java
box("pass", box("main-part", text("words", "OSL  ›  LIS")), box("stub", text("words", "14C")))
```

```css
.pass {
    flex-direction: row;
}

.main-part, .stub {
    height: 62px;
    align-items: center;
    justify-content: center;
    background: #f3e9d2;
}

.main-part {
    width: 112px;
    border-radius: 6px 0 0 6px;
}

.stub {
    width: 44px;
    border-left: 2px dashed #2a201880;
    border-radius: 0 6px 6px 0;
    transform-origin: left bottom;
    transition: rotate 0.25s ease-in, translate 0.3s ease-in 0.2s;
}

.pass.on .stub {
    rotate: 14deg;
    translate: 14px 10px;
}
```

**pile**. The last photo comes down onto the others, and it's never quite straight.

```java
box("pile", box("photo"), box("photo"), box("photo"))
```

```css
.pile {
    width: 90px;
    height: 80px;
}

.photo {
    position: absolute;
    left: 5px;
    top: 5px;
    width: 80px;
    height: 70px;
    border: 5px solid #ffffff;
    border-bottom-width: 14px;
    background: linear-gradient(#f0a868, #7d4a5a);
    box-shadow: 0 2px 6px #00000059;
    rotate: -9deg;
}

.photo:nth-child(2) {
    background: linear-gradient(#8ec5d6, #37626f);
    rotate: 5deg;
}

.photo:nth-child(3) {
    background: linear-gradient(#2a3a66, #d58a6a);
    rotate: 20deg;
    translate: 40px -70px;
    scale: 1.5;
    opacity: 0;
    transition: translate 0.3s ease-in, scale 0.3s ease-in, rotate 0.3s ease-in, opacity 0.1s;
}

.pile.on .photo:nth-child(3) {
    rotate: -3deg;
    translate: 0 0;
    scale: 1;
    opacity: 1;
}
```

**stamps**. A stamp comes from above, hits hard, and is there.

```java
box("stamps", box("ring", box("ink")), box("ring", box("ink")), box("ring", box("ink")), box("ring", box("ink")), box("ring", box("ink")))
```

```css
.stamps {
    padding: 14px 12px;
    flex-direction: row;
    gap: 7px;
    border-radius: 6px;
    background: #f3e9d2;
}

.ring {
    width: 24px;
    height: 24px;
    border-radius: 50%;
    border: 1.5px solid #2a201859;
}

.ink {
    width: 21px;
    height: 21px;
    border-radius: 50%;
    background: #a8432f;
    rotate: -12deg;
}

.ring:last-child .ink {
    opacity: 0;
    scale: 2.6;
    transition: scale 0.16s ease-in, opacity 0.1s;
}

.stamps.on .ring:last-child .ink {
    opacity: 1;
    scale: 1;
}
```

**book**. The cover turns on its left edge, and there's a page under it.

```java
box("book", box("leaf", text("words", "One")), box("cover", text("words", "Owls")))
```

```css
.book {
    width: 74px;
    height: 100px;
    perspective: 500px;
}

.leaf, .cover {
    position: absolute;
    left: 0;
    top: 0;
    width: 74px;
    height: 100px;
    align-items: center;
    justify-content: center;
    border-radius: 2px 6px 6px 2px;
    background: #fffaf0;
}

.cover {
    background: #a8432f;
    transform-origin: left center;
    transition: transform 0.4s ease-in-out;
}

.cover text {
    color: #f3e9d2;
}

.book.on .cover {
    transform: rotateY(-55deg);
}
```

**peek**. Only a corner is lifted. The back is cut off along the fold, and the ace is underneath.

```java
box("peek", box("face", text("ace", "A")), box("hidden"), box("flap"))
```

```css
.peek, .face, .hidden {
    width: 72px;
    height: 102px;
    border-radius: 6px;
}

.face {
    padding: 2px 9px;
    align-items: flex-end;
    justify-content: flex-end;
    background: #fffaf0;
}

.ace {
    font-size: 22px;
    font-weight: bold;
}

.hidden, .flap {
    position: absolute;
    left: 0;
    top: 0;
}

.hidden {
    background: repeating-linear-gradient(45deg, #a8432f 0 6px, #8c3323 6px 12px);
    clip-path: polygon(0% 0%, 100% 0%, 100% 100%, 100% 100%, 0% 100%);
    transition: clip-path 0.3s ease-out;
}

.peek.on .hidden {
    clip-path: polygon(0% 0%, 100% 0%, 100% 55%, 36% 100%, 0% 100%);
}

.flap {
    width: 72px;
    height: 102px;
    background: #d9cbb0;
    clip-path: polygon(100% 100%, 100% 100%, 100% 100%);
    transition: clip-path 0.3s ease-out;
}

.peek.on .flap {
    clip-path: polygon(100% 55%, 36% 100%, 42% 62%);
}
```

**stairs**. Each card goes a bit further than the one before it.

```java
box("stairs", box("sheet"), box("sheet"), box("sheet"), box("sheet"), box("sheet"), box("sheet"))
```

```css
.stairs {
    width: 150px;
    height: 90px;
}

.sheet {
    position: absolute;
    left: 0;
    top: 0;
    width: 60px;
    height: 84px;
    border-radius: 5px;
    border: 3px solid #f3e9d2;
    background: #a8432f;
    box-shadow: -1px 0 4px #00000059;
    transition: translate 0.3s ease-out;
    transition-delay: calc(sibling-index() * 0.025s);
}

.stairs.on .sheet {
    translate: calc((sibling-index() - 1) * 18px) 0;
}
```

</details>

---

## If it looks wrong

| What you see | Why |
|---|---|
| **a card trembles when the pointer's at its edge** | the card moves out from under the pointer, and back. Put `:hover` on something that stays where it is |
| **a card turns, but it only gets narrower** | there's no `perspective` on the element around it |
| **the layers in the picture have gaps at the edge** | they've moved further than they stick out. Make them bigger with `scale`, or move them less |
| **the chosen card is under its neighbour** | later cards are painted on top. It needs a `z-index: 1`, on the place and not on the card |
| **there are two of the same card** | the one in the hand is still visible while the big one's out |

---

## Next

[Guide 7: Text](07-text.md) is about words that somebody says: they rise, swap, type themselves, count and tremble.
