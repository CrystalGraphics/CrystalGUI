---
title: "Dashes: show how much of a line is done"
description: Make a ring that fills up as something gets done, then a route that walks and a name that writes itself.
sidebar_position: 11
kind: lesson
---

# Dashes: show how much of a line is done

<!-- remake: python tools/studio/studio.py take svg/core/10-dashes -->

Dashes sound dull: a line with gaps in it, as on a road. But one dash can do something surprising. It can show **how much of a line is done**.

Take the potion you drew in [Introduction to SVG](../introduction/01-introduction-to-svg.md). It's ready the moment it's on the screen, and real potions take a while. So let's draw a line round the bottle that
grows as it brews:

<p><img src="../../../images/svg/core/10-dashes/brew.webp" alt="A Brewing window with a glowing potion inside a dark ring. Each press of Add an ingredient makes a gold line grow round the ring by a quarter. When it closes, it turns green and the words say Ready to drink. One more press empties it" width="480"></p>

A line that fills up like this is called a **progress ring**. It's a progress bar bent into a circle, which leaves its middle
free for a picture.

It looks like something that needs a lot of maths. It doesn't. **The ring is one circle with a dashed line,** and you'll see how
far a single dash can go.

**Get ready to:**

- draw a ring round your potion
- show only a quarter of it, or any other amount
- let your Java fill it up, while CSS makes it glide
- turn it green when the potion's ready

There are three parts, and each one ends with something that works, so stop for a break whenever you like:
[draw the ring](#draw-the-ring), [show some of it](#show-some-of-it) and [let Java fill it](#let-java-fill-it).

---

## Where you'd use it

A line can do more than fill up. It can walk along, or write itself:

<p><img src="../../../images/svg/core/10-dashes/uses.webp" alt="Six small pieces of UI: a download with a ring round an arrow, three abilities with one recharging, three rings for a day's goals, a gauge for petrol, a route across a map, and a signature on a dotted line" width="866"></p>

---

## One long dash

This is the whole idea, before we build anything. A dashed line is a dash, a gap, a dash, a gap, and so on. **What if the first gap is so long that there's never a second dash?**

<p><img src="../../../images/svg/core/10-dashes/one-dash.webp" alt="Three lines, each with a ring beside it. The first has many short dashes. The second has one dash that's a quarter of the line, and the rest is empty, so a quarter of the ring is gold. In the third, the one dash is three quarters of the line, and so is the gold on the ring" width="860"></p>

Then all you see is one dash, and how long it is says how much is done. The line doesn't have to be straight. Bend it into a circle, and you have a ring.

---

## What you need

- **[Introduction to SVG](../introduction/01-introduction-to-svg.md), finished.** You'll use circles, lines and classes from it.
- **[Lesson 6, Change a drawing while it's on the screen](06-change-a-drawing.md)** helps for the last part, where Java sends a number to CSS. You don't need its code.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/10-dashes/),** open in the game. Copy the
  whole folder to a new place, such as `wolfquest-brewing`, start the game from there, and open *Brewing* from the launcher.
- **Three of its files open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui/brew.svg`, the drawing
  - `src/main/resources/assets/wolfquest/ui/styles/brew.css`, its stylesheet
  - `src/main/java/com/example/wolfquest/BrewPage.java`, the page

### What's in the mod

This is what *Brewing* looks like now:

<p><img src="../../../images/svg/core/10-dashes/start.webp" alt="The Brewing window with a glowing potion, the words 25% brewed and a button called Add an ingredient. There's no ring" width="400"></p>

Press the button a few times. The words count up from *25% brewed* to *Ready to drink!*, then go back to *0% brewed*. That's
`show(...)` in `BrewPage.java`. It puts the number in a field called `brewed`, and changes the words. Nothing else happens yet.

**`brew.svg` is the potion you drew,** with one difference, in its first line:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="-20 -20 160 160">
```

Yours had `viewBox="0 0 120 120"`. This one starts 20 units further left and 20 higher, and it's 40 units wider and taller. None
of the potion's own numbers have changed. It just has 20 empty units on every side now, which is where the ring will go.

---

## Draw the ring

### 1. Draw a dark ring round the potion

Think of an empty progress bar. You can still see the bar, so you know how far it has to go. Our ring needs the same: a dark
circle that's always whole, for the gold line to run along.

In `brew.svg`, find `</svg>` at the very end. Add these lines above it:

```xml
  <!-- the ring -->
  <circle class="track" cx="60" cy="60" r="70"/>
```

**Where do 60 and 70 come from?** Here's the ring on the drawing's grid:

<p><img src="../../../images/svg/core/10-dashes/ring-map.webp" alt="The potion and a ring on a grid whose numbers go from -20 to 140 in both directions. A red dot at 60, 60 is in the middle of the ring, and a white line from it to the ring is labelled r = 70" width="560"></p>

- **`cx="60"` and `cy="60"`:** the grid goes from `-20` to `140`, and `60` is halfway between them.
- **`r="70"`:** from the middle to the edge of the grid is `80`. Stopping at `70` leaves room for the line's own thickness.

The circle has no colours in the drawing. Those go in `brew.css`, where they're easy to change. Add this rule at the end:

```css
.track {
    fill: none;
    stroke: #3a2d4a;
    stroke-width: 8px;
}
```

You know all three from your bottle's glass. `fill: none` keeps the inside empty, so you can see the potion through it, and the
other two give it a dark purple line that's `8` units thick.

Save both files, and look at the *Brewing* window. It changes by itself.

**You should see:** the potion inside a dark ring.

<p><img src="../../../images/svg/core/10-dashes/track.webp" alt="The Brewing window with a dark purple ring round the potion" width="400"></p>

**If you don't:** if there's a big black disc over the potion, the drawing has changed and the CSS hasn't reached it. Check that
`.track` has its dot, and that you've saved `brew.css`.

---

### 2. Put a gold ring on top

Now for the line that grows. It's a second circle, in exactly the same place as the first. In `brew.svg`, add it under the dark
one:

```xml
  <circle class="ring" cx="60" cy="60" r="70"/>
```

And at the end of `brew.css`, give it the same line, in gold:

```css
.ring {
    fill: none;
    stroke: #ffd257;
    stroke-width: 8px;
}
```

**Before you save, guess:** what will happen to the dark ring?

Now save both files.

**You should see:** a gold ring, all the way round. The dark one is still there, but shapes that come later in the drawing go in
front, so the gold one covers all of it.

<p><img src="../../../images/svg/core/10-dashes/gold.webp" alt="The same window with a whole gold ring round the potion" width="400"></p>

**If you don't:** if the potion is behind a black disc again, look for `class="ring"` in the drawing and `.ring` in the
stylesheet. They have to match.

That's a full ring. It says the potion is done, though, and it's only 25% brewed. All we have to do now is hide some of the gold.

**`brew.svg` is finished,** so you can close it. The rest is CSS and a little Java.

---

## Show some of it

### 3. Break the gold line into dashes

CSS has no property called *"draw a quarter of this line"*. What it has is a property for **dashed lines**, like the ones down the
middle of a road. That turns out to be all we need.

Let's see what it does first. Add a line to the `.ring` rule:

```css
.ring {
    fill: none;
    stroke: #ffd257;
    stroke-width: 8px;
    stroke-dasharray: 20px;
}
```

[stroke-dasharray](../reference/fill-and-stroke.md#stroke-dasharray) is a pattern that's repeated along the line. With one number, it
means *"draw 20, skip 20, draw 20, skip 20"*, all the way round.

Save it. You only changed CSS, so you can watch it happen.

**You should see:** eleven gold dashes, with the dark ring showing in the gaps.

<p><img src="../../../images/svg/core/10-dashes/dashes.webp" alt="The ring is now eleven short gold dashes, with the dark ring between them" width="400"></p>

**If you don't:** if the gold ring is still whole, check the spelling of `stroke-dasharray`, and that its line ends with `;`.

**Try two numbers.** Change it to `stroke-dasharray: 60px 10px;` and save. Which number is the dash, and which one is the gap? Play
with them for a minute: the next step depends on knowing.

<details>
<summary>The answer</summary>

The first is the dash and the second is the gap: *"draw 60, skip 10"*. So you get long gold dashes with short gaps.

</details>

---

### 4. Use one dash for the whole ring

Here's the trick. **If there's one dash and the rest of the ring is a gap, that dash is your progress.** Make the dash longer, and
the ring fills up.

But how long should it be? For a quarter of the ring, you'd need a quarter of its length, and the line round this circle is about
440 units long. That's an awkward number to take a quarter of, so we'll tell CrystalGUI to count it differently. Change the last line
of the rule, and add one above it:

```css
.ring {
    fill: none;
    stroke: #ffd257;
    stroke-width: 8px;
    path-length: 100;
    stroke-dasharray: 25px 100px;
}
```

- **`path-length: 100`** means *"however long this line really is, call it 100"*. The ring doesn't change its size. Only the
  numbers for its dashes do.
- **`25px`** is the dash. The whole ring counts as 100 now, so 25 is a quarter of it. The `px` isn't a pixel on the screen. It's
  one of those hundred.
- **`100px`** is the gap. It's as long as the whole ring, so there's never room for a second dash.

Save it.

**You should see:** one gold line, from the right side of the ring down to its bottom. That's exactly a quarter.

**Now guess, then try it:** what would you write for half of the ring? And for all of it?

<p><img src="../../../images/svg/core/10-dashes/amounts.webp" alt="Four rings. With 25px, a quarter is gold. With 50px, half is. With 75px, three quarters are, and with 100px the ring is whole" width="880"></p>

**The first number is the percentage.** You've turned a dashed line into a progress ring. Put it back to `25px` before you go on.

**If you don't:** if you can see several short dashes, `path-length` isn't working yet. Check its spelling, with the hyphen in the
middle.

---

### 5. Start it at the top

It's a quarter, but it's an odd place to begin. People expect a ring to start at the top and go round like the hands of a clock.

**A circle's line always starts at its right,** where a clock has its 3, and goes round clockwise. There's no property to change that. But a
circle looks the same however you turn it. So we can turn the whole circle until its start is at the top, and nobody will know.

**How far is that?** A whole turn is 360 degrees, so think about it first: from the right, back up to the top.

It's a quarter of a turn, which is 90 degrees. Add this rule at the end of `brew.css`:

```css
.track, .ring {
    transform-box: fill-box;
    transform-origin: center;
    rotate: -90deg;
}
```

- **`rotate: -90deg`** is the turn. Without the minus, it would go clockwise, and the line would start at the bottom.
- **The first two lines** hold the circle by its own middle, as they held your heart when it beat. So it turns on the spot.
- **`.track, .ring`** is both circles. The dark one is whole, so you can't see it turn. But they belong together, and
  [a gauge](#make-it-a-gauge) needs both.

**You should see:** the same quarter, from the top of the ring to its right side.

<p><img src="../../../images/svg/core/10-dashes/turned.webp" alt="Two rings with a quarter in gold. In the first, it goes from the right to the bottom. In the second, turned by minus 90 degrees, it goes from the top to the right" width="640"></p>

**If you don't:** if the gold line starts at the bottom, the minus is missing. If both rings have left the potion, look for
`transform-origin: center`. Without it, they swing round their corner.

You'll need this every time you make a ring, so remember it: **turn it back by 90.**

---

## Let Java fill it

### 6. Let Java choose the number

The button already changes a number in your Java, and your CSS has a number that needs changing. They only have to meet. They can do that in a **CSS variable**: a name that Java puts a value in, and CSS reads it from.
([Lesson 6, Change a drawing while it's on the screen](06-change-a-drawing.md#6-make-it-angry) uses one to make a dragon angry.)

Start with the Java. In `BrewPage.java`, find `show`, and add the line in the middle:

```java
    private void show(int percent) {
        brewed = percent;
        setVariable("--brewed", percent + "px");         // the ring's CSS uses this
        label.setText(percent == 100 ? "Ready to drink!" : percent + "% brewed");
    }
```

- **`"--brewed"`** is the variable's name. It's ours, so it could be anything, but it has to start with two hyphens.
- **`percent + "px"`** is what goes in it. `50` becomes `"50px"`, because that's what the dash needs.

Then use it in the `.ring` rule, instead of `25px`:

<!-- sets --brewed: 25px -->
```css
.ring {
    fill: none;
    stroke: #ffd257;
    stroke-width: 8px;
    path-length: 100;
    stroke-dasharray: var(--brewed) 100px;
}
```

**`var(--brewed)`** means *"whatever is in `--brewed` right now"*. Your Java set the variable on the page, and everything inside the
page can use it, including a circle in a drawing. [Variables](../../css/core/13-variables.md) has much more about them.

You changed the Java, so start the game again. Open *Brewing*, and press **Add an ingredient**.

**You should see:** the ring jumps to a half, then to three quarters, then closes. One more press empties it.

<p><img src="../../../images/svg/core/10-dashes/jumps.webp" alt="The button is pressed again and again, and the gold line jumps a quarter further each time" width="400"></p>

**If you don't:** if the ring is always full, your CSS can't find the variable. Check that `--brewed` is the same in both files,
hyphens and all. If it is, the game is still running your old Java, so close it and start it again.

It works! Your Java says how far along the potion is, and never has to know what a ring is.

---

### 7. Make it glide

Jumping a quarter at a time is a bit sudden. In the Introduction, a `transition` made your potion light up gently, and it works here
too. Add one more line to `.ring`:

<!-- sets --brewed: 25px -->
```css
.ring {
    fill: none;
    stroke: #ffd257;
    stroke-width: 8px;
    path-length: 100;
    stroke-dasharray: var(--brewed) 100px;
    transition: stroke-dasharray 0.6s, stroke 0.6s;
}
```

Read it as *"when the dashes change, take 0.6 seconds over it, and the same when the colour changes"*. The colour doesn't change
yet. That's for step 9.

Save it, and press the button again.

**You should see:** the gold line run round to its new place, instead of jumping there.

<p><img src="../../../images/svg/core/10-dashes/glides.webp" alt="The button is pressed again and again, and the gold line glides a quarter further each time" width="400"></p>

**If you don't:** if it still jumps, check the comma between the two parts of `transition`, and that `stroke-dasharray` is spelled
the same on both lines.

---

### 8. Give it round ends

The gold line is cut off flat at both ends. You've fixed that before, on the shine on your bottle, with `stroke-linecap: round`. Add it
to the rule:

<!-- sets --brewed: 25px -->
```css
.ring {
    fill: none;
    stroke: #ffd257;
    stroke-width: 8px;
    stroke-linecap: round;
    path-length: 100;
    stroke-dasharray: var(--brewed) 100px;
    transition: stroke-dasharray 0.6s, stroke 0.6s;
}
```

Save it, and press the button until you're back at *0% brewed*. **Look at the top of the ring.**

**You should see:** nicer ends, and a new problem. The potion is 0% brewed, and there's still a gold dot:

<p><img src="../../../images/svg/core/10-dashes/ends.webp" alt="Three close-ups of the ring. The first has flat ends, the second has round ones, and the third is at 0 percent, with a small gold dot left at the top" width="880"></p>

**The dot is right, in a way.** `round` adds half a circle to each end of a dash. At 0%, the dash is `0` long, but it still has two
ends, and two half circles make a dot.

**If you don't:** if the ends are still flat, check that you wrote `stroke-linecap`, not `stroke-linejoin`.

We only want round ends when there's a line to put them on. For that, CSS has to know when the potion is at 0%.

---

### 9. Tell CSS when it's empty, and when it's ready

Your Java can say so with a class, like the ones you've been giving your elements all along. This time, the class comes and goes. Add two
lines to `show`:

```java
    private void show(int percent) {
        brewed = percent;
        setVariable("--brewed", percent + "px");         // the ring's CSS uses this
        toggleClass("empty", percent == 0);
        toggleClass("ready", percent == 100);
        label.setText(percent == 100 ? "Ready to drink!" : percent + "% brewed");
    }
```

**`toggleClass("empty", percent == 0)`** gives the page the class `empty` while `percent == 0` is true, and takes it away when it
isn't. The second line does the same with `ready`, at 100.

Now each class can have a rule. Add these at the end of `brew.css`:

```css
.brew-page.empty .ring {
    stroke-linecap: butt;
}

.brew-page.ready .ring {
    stroke: #7ee08a;
}
```

- **`.brew-page.empty .ring`** means *the ring, inside a page that has both classes*. There's no space between `.brew-page` and
  `.empty`, because they're on the same element.
- **`butt`** is the flat end that you had before step 8. With flat ends, a dash that's `0` long is nothing at all.
- **The second rule** makes the ring green when the potion's ready. You've already given `stroke` a transition, so the colour glides
  too.

Start the game again, open *Brewing*, and brew yourself a potion.

**You should see:** the ring close, and turn green as it does. Press once more, and it empties completely. The dot is gone.

<p><img src="../../../images/svg/core/10-dashes/states.webp" alt="Three rings. The empty one is all dark, with no dot. The half full one is gold, and the full one is green" width="880"></p>

**If you don't:** if it never turns green, check that there's no space in `.brew-page.ready`, and that the game is running your new
Java.

You've made a progress ring that's ready for a real game.

---

## Connect it to your game

The button is only there so that you can try it. In your own mod, call `show(...)` whenever the real number changes:

| To show | Pass |
|---|---|
| something that takes a set number of ticks | `100 * ticksDone / ticksNeeded` |
| experience until the next level | `Math.round(100 * player.experienceProgress)`. That's its name in Minecraft 1.20.1 |

**Multiply by `100` before you divide.** `ticksDone / ticksNeeded` on its own is `0` until the very end, because Java throws away
everything after the decimal point when it divides whole numbers.

---

## Make it a gauge

The rest of this page is extras. The ones for your ring only change `brew.css`, and start from the ring you've finished. So take one out again before
you try the next.

A gauge has a gap at the bottom, like the dial in a car. So it uses three quarters of the circle, which is `75` of our 100. Let's do
it in two goes.

**First, stop both lines at three quarters.** Add this at the end of the file:

<!-- sets --brewed: 25px -->
```css
.track {
    stroke-linecap: round;
    path-length: 100;
    stroke-dasharray: 75px 100px;
}

.ring {
    stroke-dasharray: calc(var(--brewed) * 0.75) 100px;
}
```

The dark ring gets the same trick as the gold one: one dash, `75` long. The gold one can't go up to `100` any more, because its road
is only `75` long. [calc()](../../css/reference/values/units.md#sums-calc-min-max-and-clamp) does a sum inside CSS, and here it makes each number three
quarters of what it was. At 100% it's `75`, and at 50% it's `37.5`, which is half of the way.

It works, but the gap is at the top left. **So turn both circles further.** In your `.track, .ring` rule, change the angle:

```css
.track, .ring {
    transform-box: fill-box;
    transform-origin: center;
    rotate: 135deg;
}
```

Where does `135` come from? A circle's line starts at its right. From there, clockwise, `90` takes the start to the bottom, and `45` more takes it to the
bottom left.

<p><img src="../../../images/svg/core/10-dashes/gauge-turn.webp" alt="Two gauges at 50 percent. In the first, the gap is at the top left. In the second, the whole thing is turned, so the gap is at the bottom" width="640"></p>

Here it is at work:

<p><img src="../../../images/svg/core/10-dashes/gauge.webp" alt="A gauge round the potion. The gold line starts at the bottom left and grows clockwise with each press, and turns green at the bottom right" width="400"></p>

---

## Empty it instead

When a skill recharges, a ring that *disappears* looks better than one that fills up. This time the dash stays `100` long, and
**slides along the line until it's off the end:**

<!-- sets --brewed: 25px -->
```css
.ring {
    stroke-dasharray: 100px;
    stroke-dashoffset: calc(0px - var(--brewed));
    transition: stroke-dashoffset 0.6s, stroke 0.6s;
}
```

[stroke-dashoffset](../reference/fill-and-stroke.md#stroke-dashoffset) slides the dashes. A number below zero slides them forwards, so
the `calc()` turns `25px` into `-25px`. The first quarter of the ring is empty then, and at `100` all of it is.

<p><img src="../../../images/svg/core/10-dashes/empties.webp" alt="A whole gold ring that empties clockwise from the top, a quarter for each press, until only the dark ring is left" width="400"></p>

---

## Make a line walk

That slide can go on for ever, too. Give a line ordinary dashes, and slide them by **exactly one dash and one gap**. When it starts again, every dash is where the one before it was, so nobody can see a jump:

<p><img src="../../../images/svg/core/10-dashes/walks.webp" alt="A clip of a dashed white line that winds from a white dot to a red one, over a green map. Its dashes walk along it without stopping" width="560"></p>

```xml
<svg class="card" viewBox="0 0 280 140">
  <path class="route" d="M24 112 C70 112 60 52 104 52 S150 104 190 96 S226 40 256 34"/>
  <circle cx="24" cy="112" r="6" fill="white"/>
  <circle cx="256" cy="34" r="6" fill="#ff5a5a"/>
</svg>
```

```css
.route {
    fill: none;
    stroke: white;
    stroke-width: 4px;
    stroke-dasharray: 10px 8px;
    animation: walk 1s linear infinite;
}

@keyframes walk {
    to {
        stroke-dashoffset: -18px;
    }
}
```

`10px` and `8px` are `18px` together. It's a minus, so they walk forwards, from the path's `M` to its end. This is a drawing of its own, so you can try it in [the starter drawing board](00-get-the-drawing-board.md).

---

## Make a line write itself

And if the dash is as long as the whole line, slide it all the way off, then let it come back. It looks as if somebody's writing:

<p><img src="../../../images/svg/core/10-dashes/writes.webp" alt="A clip of a signature that writes itself in dark blue ink on cream paper, from left to right, and then starts again" width="560"></p>

```xml
<svg class="card" viewBox="0 0 280 140">
  <path class="name" d="M30 96 C36 40 70 18 72 44 C74 70 38 78 52 98 C62 112 78 74 92 74 C104 74 86 100 98 100 C110 100 112 72 122 74 C130 76 116 100 128 100 C140 100 140 72 150 72 C160 72 150 100 162 100 C178 100 182 40 172 40 C160 40 164 100 180 100 C194 100 206 84 246 78"/>
</svg>
```

```css
.name {
    fill: none;
    stroke: #1d2a5e;
    stroke-width: 4px;
    stroke-linecap: round;
    path-length: 100;
    stroke-dasharray: 100px;
    animation: write 3s ease-in-out infinite;
}

@keyframes write {
    from {
        stroke-dashoffset: 100px;
    }

    70% {
        stroke-dashoffset: 0px;
    }
}
```

`path-length: 100` is what makes this work for *any* line, however long. At `100px` the dash hasn't started, and at `0px` it's all there. It gets there at `70%`, and rests until the three seconds are over.

---

## Make it glow when it's ready

You already have a rule for a ring that's ready. A shadow that isn't moved to any side is a glow, so give it one:

```css
.brew-page.ready .ring {
    stroke: #7ee08a;
    filter: drop-shadow(0 0 5px #7ee08a);
}

.picture {
    width: 240px;
    height: 240px;
    overflow: visible;
}
```

**`overflow: visible`** is there because a drawing cuts off whatever sticks out of it, and the glow reaches past the grid.

<p><img src="../../../images/svg/core/10-dashes/glow.webp" alt="The finished green ring with a soft green glow on both sides of its line" width="400"></p>

---

## Try it yourself

**Make the gold line thicker while a player points at the picture,** and make it grow gently. You've used everything you need:
`:hover`, `stroke-width` and `transition`.

Will it still fit? The line is in the middle of its own thickness, so half of it goes outwards. How thick could it be before it
reaches the edge of the grid?

<details>
<summary>Show the answer</summary>

The ring is `70` from the middle, and the edge is `80`. So `10` fits outside, which is half of a `20px` line. `12px` is plenty:

<!-- sets --brewed: 25px -->
```css
.ring {
    fill: none;
    stroke: #ffd257;
    stroke-width: 8px;
    stroke-linecap: round;
    path-length: 100;
    stroke-dasharray: var(--brewed) 100px;
    transition: stroke-dasharray 0.6s, stroke 0.6s, stroke-width 0.2s;
}

.picture:hover .ring {
    stroke-width: 12px;
}
```

<p><img src="../../../images/svg/core/10-dashes/answer.webp" alt="The pointer moves onto the potion, and the gold line gets thicker. When it leaves, the line goes back" width="400"></p>

It's `.picture:hover`, not `.ring:hover`, so that players can point anywhere on the picture and not only at the thin line. Without the
new part of `transition`, it still gets thicker, but all at once.

</details>

---

## The finished files

If something isn't working, compare your files with these. They're how everything looks after step 9, without the extras. You can also
open them all in [the finished mod](../../../examples/svg/core/10-dashes-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/brew.css</code></summary>

<!-- sets --brewed: 25px -->
```css
/* The Brewing window */

.brew-page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 16px;
    color: #f4e9d8;
    background: #1d1626;
}

.picture {
    width: 240px;
    height: 240px;
}

.track {
    fill: none;
    stroke: #3a2d4a;
    stroke-width: 8px;
}

.ring {
    fill: none;
    stroke: #ffd257;
    stroke-width: 8px;
    stroke-linecap: round;
    path-length: 100;
    stroke-dasharray: var(--brewed) 100px;
    transition: stroke-dasharray 0.6s, stroke 0.6s;
}

.track, .ring {
    transform-box: fill-box;
    transform-origin: center;
    rotate: -90deg;
}

.brew-page.empty .ring {
    stroke-linecap: butt;
}

.brew-page.ready .ring {
    stroke: #7ee08a;
}
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/brew.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="-20 -20 160 160">
  <!-- the paint pots -->
  <defs>
    <linearGradient id="liquid" x1="0" y1="0" x2="0" y2="1">
      <stop class="liquid-top" offset="0" stop-color="#ff7ac6"/>
      <stop class="liquid-bottom" offset="1" stop-color="#5b1fa8"/>
    </linearGradient>
    <linearGradient id="cork">
      <stop offset="0" stop-color="#e0a868"/>
      <stop offset="1" stop-color="#7a4a22"/>
    </linearGradient>
    <linearGradient id="heart" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#fff0f6"/>
      <stop offset="1" stop-color="#ff9ccf"/>
    </linearGradient>
    <radialGradient id="glow">
      <stop offset="0" stop-color="#c45cff"/>
      <stop offset="1" stop-color="#c45cff" stop-opacity="0"/>
    </radialGradient>
  </defs>

  <!-- the glow -->
  <circle class="glow" cx="60" cy="72" r="48" fill="url(#glow)"/>

  <!-- the cork -->
  <rect x="51" y="5" width="18" height="14" rx="3" fill="url(#cork)"/>

  <!-- the glass -->
  <path d="M48 24 V42 A36 36 0 1 0 72 42 V24" fill="#cfe8ff" fill-opacity="0.15" stroke="#cfe8ff" stroke-width="5"/>

  <!-- the lip -->
  <rect x="42" y="16" width="36" height="9" rx="4" fill="#e8f4ff"/>

  <!-- the liquid -->
  <path class="liquid" d="M30 68 Q45 60 60 68 T90 68 A31 31 0 1 1 30 68" fill="url(#liquid)"/>

  <!-- the bubbles -->
  <g class="bubbles" fill="#f3c9ff">
    <circle cx="42" cy="88" r="4"/>
    <circle cx="79" cy="92" r="3"/>
    <circle cx="72" cy="74" r="3.5"/>
  </g>

  <!-- the heart -->
  <path class="heart" d="M60 98 C46 90 44 78 52 77 C56 76 60 79 60 83 C60 79 64 76 68 77 C76 78 74 90 60 98 Z" fill="url(#heart)"/>

  <!-- the shine -->
  <line x1="36" y1="66" x2="33" y2="78" stroke="white" stroke-width="5" stroke-linecap="round"/>

  <!-- the sparkle -->
  <path class="sparkle" d="M98 20 L101 29 L110 32 L101 35 L98 44 L95 35 L86 32 L95 29 Z" fill="#ffd257"/>

  <!-- the ring -->
  <circle class="track" cx="60" cy="60" r="70"/>
  <circle class="ring" cx="60" cy="60" r="70"/>
</svg>
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/BrewPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class BrewPage extends UIElement {

    private final UIText label = new UIText("");
    private int brewed;                                  // how much of the potion is done, from 0 to 100

    public BrewPage() {
        addClass("brew-page");

        SvgElement picture = new SvgElement("wolfquest:textures/gui/brew.svg");
        picture.addClass("picture");

        Button add = new Button("Add an ingredient");
        add.onPressed.connect(() -> show(brewed == 100 ? 0 : brewed + 25));

        append(picture, label, add);
        show(25);
    }

    private void show(int percent) {
        brewed = percent;
        setVariable("--brewed", percent + "px");         // the ring's CSS uses this
        toggleClass("empty", percent == 0);
        toggleClass("ready", percent == 100);
        label.setText(percent == 100 ? "Ready to drink!" : percent + "% brewed");
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/WolfQuest.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:brew")
            .title("Brewing")
            .window(w -> w.size(340, 420))
            .sheet("wolfquest:brew")
            .routes(r -> r.page("main", app -> new BrewPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/WolfQuestPlugin.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.CrystalGuiPlugin;

public final class WolfQuestPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(WolfQuest.APP);
    }
}
```

</details>

<details>
<summary><code>src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin</code></summary>

```text
com.example.wolfquest.WolfQuestPlugin
```

</details>

---

## You can now

- show any part of a line, with one dash and `path-length: 100`
- start a ring at its top
- send a number from Java to CSS with `setVariable(...)` and `var()`
- change how something looks with a class that comes and goes
- turn a ring into a gauge
- make dashes walk, and a line write itself

---

## Next

Now your lines can fill up and walk along. What they can't do yet is point at anything. [Lesson 11, Markers: put arrows and dots on a line](11-markers.md) gives them arrowheads that always turn the right way.
