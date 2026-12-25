---
title: "Lists: a new row, a tick, a filter, a swipe and a drag"
description: Make rows arrive, sink, make room, leave and change places without anything jumping, and use all of it in a list for Saturday.
sidebar_position: 5
kind: task
---

# Lists: a new row, a tick, a filter, a swipe and a drag

<!-- remake: python tools/studio/studio.py take css/animations/guides/05-lists -->

You tick something off, and the whole list jumps. Now you've lost your place, and you're not even sure that you ticked the right one. You'll make a list where nothing ever jumps, for everything you have to do on Saturday:

<p><img src="../../../../images/css/animations/guides/05-lists/opening.webp" alt="A clip of a list called Saturday. Book the boat is added at the top, and the other rows move down to make room. Bread is ticked: a line runs through it, and it sinks under Done. Fix the gate is pulled to the left over a floor that turns red, and it's gone. Birthday card is picked up and carried to the top. Today hides the rows for another day. Then Shuffle sends all the rows past each other to new places" width="440"></p>

**What the five have in common: the rows you didn't touch.** Look at what happens when one row leaves a list of five. You touched one of them, and three others have to move:

<p><img src="../../../../images/css/animations/guides/05-lists/room.webp" alt="A drawing of a list before and after Call Leo is ticked. Bread stays where it is. Water the plants, Fix the gate and Birthday card each have an arrow to a place one higher. Call Leo has a longer arrow down to its place under Done" width="820"></p>

If those three jump, the list jumps. If they glide, people see what happened, and they know where everything is now. **So in a list, you animate the neighbours.**

| | What | The neighbours |
|---|---|---|
| 1 | [A new row](#a-new-row) | move down to make room |
| 2 | [A tick](#a-tick) | close the gap |
| 3 | [A filter](#a-filter) | move together, all at once |
| 4 | [A swipe](#a-swipe) | close the gap |
| 5 | [A drag](#a-drag) | step aside while you're still carrying it |

---

## What you need

- **[Lesson 1: Transitions](../core/01-transitions.md), [Lesson 2: Transforms](../core/02-transforms.md) and [Lesson 5: Keyframes](../core/05-keyframes.md).** For the last two, [Lesson 13: Follow a drag](../core/13-follow-a-drag.md) helps.
- **A fresh copy of [this guide's mod](../../../../examples/css/animations/guides/05-lists/),** open in the game. Copy the whole folder to a new place, start the game from there, and open *Saturday* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/saturday.css`, open in your editor.** Everything on this page goes at its end.

**One idea makes all five possible, and it's in the mod already.** Usually, rows lie under each other, and the page puts them there. Then there's nothing to animate, because nobody ever *says* where a row is. Here, each row has a number for its place, from `0` at the top:

```java
row.setVariable("--place", "" + next);
```

```css
.row, .heading {
    position: absolute;
    translate: 0 calc(var(--place, 0) * 50px);
}
```

A row is `44px` high with a gap of `6px`, so each place is `50px` further down. The row at place `3` starts `150px` from the top. **Whatever happens to this list, the Java only gives the rows new numbers.** You'll do the rest, and you won't write any Java.

---

## A new row

Write *Book the boat* in the text box, and press Enter. The whole list jumps. The new row has place `0`, and everything else has one more than before. One line is enough to make them glide:

```css
.row, .heading {
    transition: translate 0.25s ease-out;
}
```

**You should see:** add another one. The whole list moves down, and the new row is simply there, on top of it.

That's half of it. The new row arrives at once, before there's room for it. So let it wait until the gap is open, and then come in:

```css
.new {
    animation: arrive 0.25s ease-out 0.12s backwards;
}

@keyframes arrive {
    from {
        opacity: 0;
        scale: 0.94;
    }
}
```

- **`0.12s`** is the wait. By then, the others are most of the way.
- **`backwards`** makes it look like its first moment while it waits. Without it, you'd see the row, then nothing, and then the row again.

<p><img src="../../../../images/css/animations/guides/05-lists/new.webp" alt="Four moments of a new row. The list with Bread at the top. The rows have moved down a bit. There's a whole gap at the top, and Book the boat is faint in it. Book the boat is at the top, and Bread is second" width="880"></p>

**You should see:** first a gap, then the row in it.

**If you don't:** if it flashes before it fades in, `backwards` is missing.

> **Change it:** let it come from the text box you wrote it in. That's above the list, so it needs a `translate` in `from`. But a row's `translate` already says its place! So put the animation on the white part inside: `.new .face`, with `translate: 0 -40px`.

---

## A tick

Ticking something off is the best moment of a list. Don't waste it. Three things happen, one after another: the tick is drawn, a line runs through the words, and the row sinks to its new place.

**First, the tick.** The line in the drawing has a dash that's as long as the whole line, and it's pushed out of sight. Pull it back, and it's drawn:

```css
.tick {
    transition: background 0.15s;
}

.stroke {
    stroke-dashoffset: 1;
}

.done .stroke {
    stroke-dashoffset: 0;
    transition: stroke-dashoffset 0.2s ease-out;
}
```

**You should see:** the circle fills, and the tick is drawn in it, as with a pen.

**Then the line through the words.** It's there already, but it has no width. It grows from its left end:

```css
.strike {
    transform-origin: left center;
    transition: scale 0.25s ease-out 0.1s;
}

.words {
    transition: opacity 0.25s 0.1s;
}
```

<p><img src="../../../../images/css/animations/guides/05-lists/tick.webp" alt="Four moments of a row being ticked. An empty circle and the word Bread. A blue circle with half a tick. A whole tick, and a line half way through the word. The line all the way through, and the word paler" width="760"></p>

**You should see:** the line runs through the words from left to right, the way you'd cross them out.

**And then it sinks.** You've already done that, with the first line of this page! It has a new place, under *Done*, so it glides there. The Java waits a moment before it gives out the new places, so that people see the tick first:

```java
document().scheduler().after(row, 0.45, () -> {
    open.remove(row);
    done.remove(row);
    (now ? done : open).add(0, row);
    place();
});
```

**You should see:** tick, line, and down it goes, while the others close the gap.

**If you don't:** if the line grows from the middle to both sides, its `transform-origin` isn't `left center`.

> **Change it:** press the tick again. The row climbs back up, and the line runs out of the words the way it came. That's what a transition does for you: it knows the way back.

---

## A filter

*Today* shows only what can't wait. Some rows stay, and some go. **Those that stay should glide together. Those that go shouldn't move at all.** Why not? Try to follow six rows that all move in different directions, and three of them are on their way out. You can't.

So the Java leaves the old place to a row that goes, and gives it the class `away`. It fades where it is, and gets a little smaller:

```css
.away {
    scale: 0.94;
}

.row {
    transition: translate 0.25s ease-out, opacity 0.15s, scale 0.15s;
}
```

This `transition` replaces the one that the rows had, so it needs the `translate` again.

<p><img src="../../../../images/css/animations/guides/05-lists/filter.webp" alt="A clip of two small lists that are filtered at the same moments. On the left, some rows are gone and the others are at the top, from one frame to the next. On the right, the rows for another day fade where they are, while the others close up" width="720"></p>

**You should see:** press *Today*. Two rows fade, and *Birthday card* glides up past them. Press *All*, and they're back.

**If you don't:** if a fading row jumps to the top first, it got a new place on its way out.

> **Change it:** the fading is a bit quicker than the gliding, `0.15s` to `0.25s`. Turn that round. What's wrong with it? Now *Birthday card* glides over a row that's still there.

---

## A swipe

Press *Fix the gate* in the middle, and pull it to the left. The white part follows the pointer, because the Java tells it how far. There's a grey floor under it that says *Remove*. Let go, and it jumps back. Let it glide instead:

```css
.face {
    transition: translate 0.2s ease-out;
}
```

**You should see:** let go, and it slides back. But now it's sticky while you pull. It's always `0.2s` behind you.

**Whatever a hand is holding must not have a transition.** So take it off while it's being pulled:

```css
.pulled .face {
    transition: none;
}
```

**You should see:** it's stuck to the pointer, and it still slides back when you let go.

Now, how far is far enough? Past half of the row, it goes, and before that it comes back. **People can't know that. So tell them, before they let go:** at half, the floor turns red, and the word jumps.

```css
.floor {
    transition: background 0.15s;
}

.enough .floor, .gone .floor {
    background: #d8443c;
}

.floor-words {
    transition: scale 0.2s spring(0.4);
}

.enough .floor-words {
    scale: 1.2;
}
```

<p><img src="../../../../images/css/animations/guides/05-lists/swipe.webp" alt="Four rows, one under the other, each pulled further to the left. A quarter: a strip of grey. Nearly half: more grey, and the word Remove. Just past half: the floor is red, and the word is bigger. All the way: only the red floor. A dashed line marks the half" width="620"></p>

**You should see:** pull it slowly past the middle, and back again. It turns red, and grey again. You can still change your mind.

And when it's gone, the floor fades as well, after the white part has left:

```css
.gone {
    opacity: 0;
    transition: opacity 0.2s 0.15s;
}
```

**You should see:** it leaves, and the others close the gap.

**If you don't:** if it goes the first time you touch it, you've flicked it. A quick, short pull is enough too, because that's what people do when they're sure.

> **Never make it the only way.** Nobody can see that a row can be swiped. In a real app, there's a *Remove* somewhere else as well, and an *Undo* for when it wasn't meant.

> **Change it:** make the floor green, and let it say *Tomorrow*. It's a word in the Java and two colours here. Many mail apps have one on each side.

---

## A drag

The three small lines at the right are a grip. Press there, and carry the row somewhere else. It follows you, and the others step aside, because their places change while you're carrying it. But the row in your hand is lazy, and it goes *under* its neighbours' edges as if nobody had picked it up.

**A thing that you pick up comes closer.** It gets a bit bigger, and it casts a shadow:

```css
.held {
    scale: 1.04;
    box-shadow: 0 12px 26px #23263a59;
    transition: scale 0.15s, box-shadow 0.15s;
}
```

Look at the `transition`. There's no `translate` in it, so the row is stuck to your hand. **When you let go, the class is gone, and the row has the usual `transition` again.** So it glides from your hand into its gap, all by itself.

<p><img src="../../../../images/css/animations/guides/05-lists/drag.webp" alt="A clip of a row that's picked up at its grip. It gets bigger, with a shadow under it. It's carried upwards, and each row that it passes glides down out of its way. It's let go between two rows, and drops into the gap" width="440"></p>

**You should see:** it lifts, it goes wherever you go, and the others make room before you've even decided.

**If you don't:** if the shadow's cut off, something round the row has `overflow: hidden`. If the row's always a bit late, there's a `translate` in the `transition` of `.held`.

> **Change it:** tilt it by a degree or two while it's carried, with `rotate: -1.5deg`. Add `rotate 0.15s` to both transitions. A bit of tilt looks like paper. Too much looks like it's falling.

---

## Wait, it can do that?

There's a button that you haven't pressed yet: *Shuffle*.

<p><img src="../../../../images/css/animations/guides/05-lists/shuffle.webp" alt="A clip of the list being shuffled three times. All the rows glide to new places at once, up and down past each other, and settle" width="440"></p>

All the rows change places at once, past each other, and every one of them knows its way. **You haven't written anything for it.** The Java gives out new numbers, in any order, and your one line does the rest. Sorting by name, newest first, a friend's change that comes in over the network: it's all the same.

---

## Use them in your own app

- **Give every row a number, and never move a row yourself.** Take the list in the order it should be, and hand out the places. That's the whole of `place()` in `ListPage.java`, and it's always right, whatever happened before.
- **`50px` is written in two places.** The stylesheet needs it for the places, and the Java needs it to know which place you're over. Change both.
- **It's for rows of the same height.** If they aren't, hand out pixels instead of places: add up the heights, and set `--top`.
- **It's for tens of rows, not for thousands.** For a long list, only the rows on the screen need a place, and rows that are far away don't need to glide.
- **Don't let anything wait.** You can tick three rows in a second, and each has its own way down.

All of it is in the [finished mod](../../../../examples/css/animations/guides/05-lists-finished/).

---

## More lists like these

<p><img src="../../../../images/css/animations/guides/05-lists/more.webp" alt="A clip of six more, with the pointer going from one to the next. A queue of songs, whose first one leaves at the top while the others move up. Two columns, and a card that moves from the first to the second. Three more rows that come in under a list, one after another. Two names whose places change as one gets more votes. A row that jumps to the top with a pin. A row with a red ribbon that drops from its edge" width="880"></p>

<details>
<summary>The code of these six</summary>

Each one is its elements, written as this guide's Java makes them, and then its rules. Your Java adds the class `on` to it when it's time.

**queue**. The song that's over leaves at the top, and the rest move up by one.

```java
box("queue", text("song", "Low tide"), text("song", "Paper boats"), text("song", "Harbour"), text("song", "Lanterns"))
```

```css
.queue {
    width: 130px;
    height: 84px;
    overflow: hidden;
}

.song {
    height: 28px;
    transition: translate 0.3s ease-out, opacity 0.2s;
}

.queue.on .song {
    translate: 0 -28px;
}

.queue.on .song:first-child {
    opacity: 0;
}
```

**columns**. A card changes its column. It lifts a bit in the middle of its way.

```java
box("columns", box("column"), box("column"), box("card"))
```

```css
.columns {
    width: 140px;
    height: 96px;
    flex-direction: row;
    gap: 10px;
}

.column {
    width: 65px;
    height: 96px;
    border-radius: 6px;
    background: #23263a1a;
}

.card {
    position: absolute;
    left: 7px;
    top: 8px;
    width: 51px;
    height: 30px;
    border-radius: 4px;
    background: #ffffff;
    transition: translate 0.35s ease-in-out;
}

.columns.on .card {
    translate: 75px 0;
    animation: lift 0.35s ease-in-out;
}

@keyframes lift {
    50% {
        scale: 1.12;
        rotate: 4deg;
    }
}
```

**loaded**. More rows come in under the ones you have, each a little after the one before.

```java
box("loaded", box("bar"), box("bar"), box("bar"), box("bar"), box("bar"))
```

```css
.loaded {
    width: 130px;
    gap: 7px;
}

.bar {
    height: 13px;
    border-radius: 4px;
    background: #ffffff;
}

.bar:nth-child(n + 3) {
    opacity: 0;
    translate: 0 12px;
    transition: opacity 0.25s, translate 0.25s ease-out;
    transition-delay: calc((sibling-index() - 3) * 0.08s);
}

.loaded.on .bar {
    opacity: 1;
    translate: 0 0;
}
```

**votes**. One climbs past the other. The one that's winning goes in front.

```java
box("votes", text("vote", "Pizza"), text("vote", "Noodles"))
```

```css
.votes {
    width: 120px;
    gap: 6px;
}

.vote {
    padding: 6px 12px;
    border-radius: 6px;
    background: #ffffff;
    transition: translate 0.35s spring(0.2);
}

.votes.on .vote:first-child {
    translate: 0 40px;
}

.votes.on .vote:last-child {
    translate: 0 -40px;
    z-index: 1;
    box-shadow: 0 6px 14px #23263a40;
}
```

**pinned**. The last row jumps to the top, and the others make room.

```java
box("pinned", box("line"), box("line"), box("line"))
```

```css
.pinned {
    width: 130px;
    gap: 8px;
}

.line {
    height: 22px;
    border-radius: 5px;
    background: #ffffff;
    transition: translate 0.3s ease-out, background 0.3s;
}

.pinned.on .line {
    translate: 0 30px;
}

.pinned.on .line:last-child {
    translate: 0 -60px;
    z-index: 1;
    background: #f1c65b;
}
```

**flagged**. A ribbon drops from the row's upper edge. Its end has a notch.

```java
box("flagged", text("flag-words", "Call the vet"), box("ribbon"))
```

```css
.flagged {
    width: 150px;
    height: 44px;
    padding: 0 14px;
    justify-content: center;
    border-radius: 6px;
    background: #ffffff;
}

.ribbon {
    position: absolute;
    right: 14px;
    top: 0;
    width: 14px;
    height: 28px;
    background: #d8443c;
    clip-path: polygon(0 0, 100% 0, 100% 100%, 50% 78%, 0 100%);
    transform-origin: center top;
    scale: 1 0;
    transition: scale 0.3s spring(0.4);
}

.flagged.on .ribbon {
    scale: 1 1;
}
```

</details>

---

## If it looks wrong

| What you see | Why |
|---|---|
| **the first time the list opens, all the rows fly in from the top** | they had no place before they had one. Give out the places before the list is on the screen, as this one does |
| **one row lies on top of another** | two rows have the same place. Hand out all of them again, from `0` |
| **a row goes over its neighbours, and another time under them** | rows that come later in the list are painted on top. Give the one that matters a `z-index: 1` |
| **a ticked row comes back when it's ticked twice quickly** | your Java moved it after the first tick, and again after the second. Look at what's true *now*, before you move it |
| **pressing the tick starts a drag** | the whole row listens for the drag. Let only the grip listen |

---

## Next

[Guide 6: Cards](06-cards.md) has things that you want to pick up and look at: cards that lean, shine, turn over and fly to the front.
