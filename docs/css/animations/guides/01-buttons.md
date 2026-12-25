---
title: "Buttons: press down, nudge, fill in, ripple and hold to confirm"
description: Make five kinds of button that answer when people point at them and press them, from a key that goes down to one you have to hold, and use them in a game's main menu.
sidebar_position: 1
kind: task
---

# Buttons: press down, nudge, fill in, ripple and hold to confirm

<!-- remake: python tools/studio/studio.py take css/animations/guides/01-buttons -->

Your buttons work. But when you press one, nothing on the screen says *I felt that*. You'll make five that do, for the main menu of a game:

<p><img src="../../../../images/css/animations/guides/01-buttons/opening.webp" alt="A clip of a game's main menu, over a bay at dusk with mountains and a lighthouse. The pointer presses Play, which goes down like a key. The arrow beside Continue slides forwards and back. White runs across Settings, and then across Credits. A circle spreads from the pointer on the tile Fair, and on Harsh. Red fills half of Erase this save while it's held, and runs back when it's let go" width="860"></p>

**A button answers twice.** Once when somebody points at it: *yes, you can press me*. And once when they press it: *got it*. The first can take its time. The second has to be quick, or the button feels as if it's asleep:

<p><img src="../../../../images/css/animations/guides/01-buttons/times.webp" alt="A drawing of a button's life along a line of time. At rest. Pointed at, where it changes over 0.2 seconds. Pressed, where it changes in 0.08 seconds. Let go, where it's back in 0.08 seconds" width="880"></p>

| | Button | It says | Good for |
|---|---|---|---|
| 1 | [Press down](#press-down) | I felt that | the one button that matters most |
| 2 | [A nudge](#a-nudge) | this goes somewhere | *Continue*, *Next*, *Read more* |
| 3 | [Fill in](#fill-in) | this is the one you're on | a list of choices |
| 4 | [Ripple](#ripple) | you pressed me exactly here | tiles, cards and big flat areas |
| 5 | [Hold to confirm](#hold-to-confirm) | are you sure? | anything that can't be undone |

---

## What you need

- **[Lesson 1: Transitions](../core/01-transitions.md) and [Lesson 5: Keyframes](../core/05-keyframes.md).** They have most of the CSS on this page. Whatever they don't have, such as `clip-path`, is explained where you need it, and so are the few lines of Java.
- **A fresh copy of [this guide's mod](../../../../examples/css/animations/guides/01-buttons/),** open in the game. Copy the whole folder to a new place, start the game from there, and open *The Frozen Harbour* from the launcher.
- **These two, open in your editor:**
  - `src/main/resources/assets/mymod/ui/styles/menu.css`
  - `src/main/java/com/example/mymod/MenuPage.java`

The menu's all there, and it's lifeless. You can go straight to the one you want. Only the last one borrows something, and it says what. New rules go at the end of `menu.css`.

---

## Press down

*Play* should feel like a real key. So first it needs something to go down *into*: a thick edge under it. A shadow makes one, if it isn't blurred:

```css
.play {
    box-shadow: 0 6px 0 #7f9cc4;
}
```

The three numbers are how far to the right, how far down, and how blurred. So this is a hard copy of the button, `6px` lower, in a darker blue.

Now press it. The key goes down by `5px`, and there's only `1px` of its edge left:

```css
.play:active {
    translate: 0 5px;
    box-shadow: 0 1px 0 #7f9cc4;
}
```

**`:active` is for as long as it's held.** Look at the numbers: down by five, and the edge is five shorter. So the bottom of the edge never moves, and it looks as if the key sinks into the page.

**You should see:** press *Play*, and it jumps down. Let go, and it jumps back up.

It's a bit hard. Give it a moment to travel, in the first rule:

```css
.play {
    box-shadow: 0 6px 0 #7f9cc4;
    transition: translate 0.08s, box-shadow 0.08s;
}
```

<p><img src="../../../../images/css/animations/guides/01-buttons/press.webp" alt="Three moments of the Play button. At rest, with a blue edge under it. After 0.03 seconds it's part of the way down. After 0.08 seconds it's all the way down, with only a thin edge left" width="880"></p>

`0.08s` is hardly any time. You won't see it move, but you'll feel it. **Try `0.4s`,** and the button feels as if it's under water. Then put it back.

**If you don't see it:** if everything under *Play* moves too, you've changed its `margin` or its `height`. `translate` only moves the picture of the button.

> **Change it:** make it a heavier key, with an edge of `10px`. Which two other numbers have to change? It should go down by `9px`, so that `1px` is left again.

---

## A nudge

*Continue: Day 12* goes somewhere, and its arrow says so. When somebody points at the button, the arrow slides forwards and comes back, once.

There and back is two movements, so a `transition` can't do it. It needs keyframes:

```css
@keyframes nudge {
    40% {
        translate: 8px 0;
    }
}
```

There's only one stop in it. **A stop that you leave out is the arrow as it always looks.** So this is: from its place, to `8px` further at `40%`, and back to its place. It goes out faster than it comes home, and that makes it a nudge and not a wobble.

Play it when the pointer's on the button. The arrow is inside:

```css
.resume:hover .arrow {
    animation: nudge 0.4s ease-out;
}
```

Read the first line from the left: *when somebody points at `.resume`, the `.arrow` in it does this*.

<p><img src="../../../../images/css/animations/guides/01-buttons/nudge.webp" alt="Four moments of the Continue button. The arrow is in its place, then a bit further to the right, then 8 pixels to the right, then on its way back" width="880"></p>

**You should see:** one nudge each time the pointer arrives. If it stays there, nothing more happens.

**If you don't:** if the whole button moves, the `.arrow` is missing from the rule.

> **Change it:** add `infinite` to the end of the `animation`. Now it never stops. Is that better? For one second, maybe. Then you can't look at anything else on the page, so take it out again.

---

## Fill in

Point at *Settings*, and white runs across it from the left. The words turn dark exactly where the white has passed them, even in the middle of a letter:

<p><img src="../../../../images/css/animations/guides/01-buttons/fill.webp" alt="Four moments of the Settings button, large. White words on the dark page. White has reached the middle of the word, and the letters on it are dark while the rest are still white. White has passed the word. The whole button is white with dark words" width="880"></p>

How can a letter have two colours? It can't. **There are two buttons, one on top of the other.** The lower one has light words. The upper one is white with dark words, and you only see part of it.

So first, make the second one. In `MenuPage.java`, above the method called `button`, add this:

```java
    /** A button, and a cover on top of it: the same words again, in other colours. CSS decides how much of it shows. */
    private static UIElement covered(String name, String words) {
        return box(name, new Button(words), box("cover", text("label", words)));
    }
```

It's a box with two things in it: the button, and a `cover` that says the same. Then use it for both, in the page's constructor:

```java
                        covered("plain", "Settings"),
                        covered("plain", "Credits"),
```

Now lay the cover over the button, in `menu.css`:

```css
.cover {
    position: absolute;
    left: 0;
    top: 0;
    width: 100%;
    height: 100%;
    padding: 0 16px;
    justify-content: center;
    background: #f2f6fc;
    pointer-events: none;
}

.cover .label {
    color: #10203c;
}
```

- **`position: absolute`** takes it out of the list, so that it can lie on the button. The four lines under it make it exactly as big.
- **`padding: 0 16px`** is what the button has. That's why the words are in the same place.
- **`pointer-events: none`** lets every press through to the real button underneath.

**You should see:** restart the game, because you've changed the Java. *Settings* and *Credits* are both white, with dark words.

Now cut the cover away. **`clip-path`** with **`inset(…)`** says how much to cut off each side: the top, the right, the bottom and the left. If you cut off the whole width from the right, nothing's left:

```css
.cover {
    clip-path: inset(0 100% 0 0);
    transition: clip-path 0.25s ease-out;
}

.plain:hover .cover {
    clip-path: inset(0 0 0 0);
}
```

Those two lines go into the `.cover` you have already. Point at the button, and it's cut by nothing at all, so the whole cover shows. The `transition` does everything in between.

**You should see:** white runs in from the left, and runs out again the way it came.

**If you don't:** if the words jump a little as the white passes, the cover's `padding` isn't the button's.

> **Change it:** let it come up from the floor, like water. Which of the four has to be `100%`? If you want to keep the bottom, you cut from the **top**: `inset(100% 0 0 0)`.

---

## Ripple

A press spreads from the spot that you touched, like a stone in water. CSS doesn't know where that was. So the Java puts a small circle there, and CSS makes it grow.

Draw the circle first:

```css
.ripple {
    position: absolute;
    left: var(--x, 0px);
    top: var(--y, 0px);
    width: 20px;
    height: 20px;
    margin: -10px 0 0 -10px;
    border-radius: 50%;
    background: #ffffff;
    animation: spread 0.6s ease-out forwards;
}

@keyframes spread {
    from {
        scale: 0;
        opacity: 0.5;
    }

    to {
        scale: 11;
        opacity: 0;
    }
}
```

- **`--x` and `--y`** are the spot. Your Java will fill them in. The `0px` is for when it hasn't.
- **`margin: -10px`** moves it back by half its size, so its *middle* is on the spot, and not its corner.
- **`spread`** makes it eleven times as big, and fades it on the way. When it's as wide as the tile, there's nothing left to see.

Then the Java. Find the method called `level`, and put the ripple into its press:

```java
        level.onMouseDown.connect(press -> {
            choose(level);
            Vector2f spot = level.toLocal(press.getPosition().x(), press.getPosition().y());
            UIElement ripple = box("ripple");
            ripple.setVariable("--x", spot.x + "px");
            ripple.setVariable("--y", spot.y + "px");
            level.append(ripple);
        });
```

It needs one more line at the top of the file:

```java
import org.joml.Vector2f;
```

A press knows where it was on the whole **screen**. **`toLocal(…)`** asks the tile where that is on *it*, counted from its own top left corner. That's what `left` and `top` count from, too.

**You should see:** restart, and press a tile. A circle spreads from the pointer, over the tile and far beyond it.

Keep it inside its tile, by cutting off whatever sticks out:

```css
.level {
    overflow: hidden;
}
```

There's one thing left that you can't see. Each press adds a circle, and none of them ever goes. After a hundred presses, there are a hundred invisible circles. So take each one out when its animation is over:

```java
            ripple.onAnimation.connect(event -> {
                if (event.phase() == AnimationPhase.END) {
                    ripple.removeSelf();
                }
            });
            level.append(ripple);
```

```java
import com.crystalgui.style.animation.AnimationPhase;
```

<p><img src="../../../../images/css/animations/guides/01-buttons/ripple.webp" alt="A clip of three tiles, large: Calm, Fair and Harsh. The pointer presses Calm near its left edge, Fair in the middle, and Harsh near its lower right corner. Each time a pale circle spreads from exactly that spot, and stops at the tile's edges" width="700"></p>

**You should see:** each ripple starts where you press, even if you press quickly.

**If you don't:** if they all start in the top left corner, look at the names. It has to be `--x` in the Java and in the CSS.

> **Change it:** make it gold and slow, for a chest or a coin. That's `background: #ffd08f`, and `1.2s`.

---

## Hold to confirm

Erasing a save can't be undone. You could ask *Are you sure?*, but people learn to press *Yes* without reading it. **So make it take a moment.** The button fills with red for as long as it's held, and only a full one counts. If you change your mind, let go.

The red is a cover, as in [Fill in](#fill-in). If you haven't made that one, you need three things from it first: the method `covered`, the rule `.cover`, and `.cover .label`. Then, at the top of `MenuPage.java`:

```java
    private final UIElement erase = covered("erase", "Erase this save");
```

And in `menu.css`, make this cover red:

```css
.erase .cover {
    background: #d8422f;
}

.erase .cover .label {
    color: #ffffff;
}
```

**The trick is two different times.** Going in is slow, and as steady as a clock. Coming back is quick:

```css
.erase .cover {
    background: #d8422f;
    transition: clip-path 0.2s ease-out;
}

.erase:active .cover {
    clip-path: inset(0 0 0 0);
    transition: clip-path 1.5s linear;
}
```

Which of the two counts? **The one in the look you're going *to*.** Hold it, and you're on your way to `:active`, so it takes `1.5s`. Let go, and you're on your way back, so it takes `0.2s`.

**You should see:** restart, and hold *Erase this save*. Red creeps across. Let go half way, and it's gone at once.

It fills up, and then nothing happens. The Java doesn't know yet. It could count to a second and a half by itself, but then there would be two clocks, and one day somebody changes only one of them. **Let the red say when it's there:**

```java
        UIElement red = erase.children().get(1);
        red.onTransition.connect(event -> {
            if (event.phase() == TransitionPhase.END && erase.isPressed()) {
                eraseSave();
            }
        });
```

That goes at the end of the constructor. And this is what erasing does, as a method of its own:

```java
    private void eraseSave() {
        resume.setEnabled(false);
        resume.setText("No save yet");
        erase.removeSelf();
    }
```

```java
import com.crystalgui.style.transition.TransitionPhase;
```

- **`erase.children().get(1)`** is the second thing in the box. The button is `0`, so the cover is `1`.
- **`onTransition`** tells you when a transition starts and ends. `END` comes when the red has arrived.
- **`erase.isPressed()`** is there because the red has *two* journeys. When it has run back to nothing, that's an `END` as well! But then nobody's holding the button.

<p><img src="../../../../images/css/animations/guides/01-buttons/hold.webp" alt="A clip of the lower half of the menu. The pointer holds Erase this save. Red fills half of it, and runs back when it's let go. Then it's held again until the red has reached the end. The button is gone, and Continue: Day 12 has become No save yet" width="620"></p>

**You should see:** hold it to the end, and the save is gone. *Continue* turns grey, and says *No save yet*.

**If you don't:** if letting go half way erases it too, the `&& erase.isPressed()` is missing.

> **Change it:** make it `3s`, for something truly terrible. You only have to change it in one place, because the Java listens to the red. Is it too long? Count while you're holding it.

---

## Use them in your own app

- **Give one button on a page the biggest answer.** If all of them sink, ripple and nudge, none of them stands out. This menu shows you five so that you can choose.
- **Answer to the keyboard, too.** Somebody who gets to *Settings* with Tab never points at it. Add a second way in: `.plain:has(button:focus-visible) .cover`, beside `.plain:hover .cover`.
- **Never let people wait for it.** The press counts at once, and the movement comes after. Holding is the only one that waits, and there the waiting is the point.
- **Undo is kinder than holding.** If you *can* bring it back, do it at once, and show an *Undo* for a few seconds. Holding is for what can't come back.

All of it, with the rest of the Java, is in the [finished mod](../../../../examples/css/animations/guides/01-buttons-finished/).

---

## More buttons like these

Point at the first five, and press the last:

<p><img src="../../../../images/css/animations/guides/01-buttons/more.webp" alt="A clip of six more buttons, with the pointer going from one to the next. Buy, whose word rolls up and leaves 240 gold. A play button that sends out a ring. The words Read the story, under which a line draws itself. A card called Storm map that lifts off the page. A bin whose lid opens. And the letter E on a key, which lights up as it's pressed" width="880"></p>

<details>
<summary>The code of these six</summary>

Each one is its elements, written as this guide's Java makes them, and then its rules. `text` and `box` are the two small methods at the end of `MenuPage.java`.

**buy**. Two words, one under the other, in a window that's as high as one of them. Pointing at it rolls them up.

```java
box("buy", box("roll", text("line", "Buy"), text("line", "240 gold")))
```

```css
.buy {
    width: 130px;
    height: 44px;
    border-radius: 2px;
    overflow: hidden;
    background: #ffd08f;
}

.roll {
    transition: translate 0.25s ease-out;
}

.line {
    height: 44px;
    line-height: 44px;
    text-align: center;
    color: #10203c;
}

.buy:hover .roll {
    translate: 0 -44px;
}
```

**play**. A ring that grows out of the button for as long as somebody points at it.

```java
box("listen", box("ring"), box("disc"))
```

```css
.listen {
    width: 52px;
    height: 52px;
}

.ring, .disc {
    position: absolute;
    left: 0;
    top: 0;
    width: 52px;
    height: 52px;
    border-radius: 50%;
}

.disc {
    background: url("mymod:textures/gui/play.svg") center / cover;
}

.ring {
    border: 3px solid #f2f6fc;
    opacity: 0;
}

.listen:hover .ring {
    animation: call 1.1s ease-out infinite;
}

@keyframes call {
    from {
        opacity: 0.8;
    }

    to {
        scale: 1.6;
        opacity: 0;
    }
}
```

**link**. The line has no width until somebody points at the words. It grows from the left, because that's where `transform-origin` puts its fixed end.

```java
box("link", text("words", "Read the story"), box("under"))
```

```css
.under {
    height: 2px;
    background: #ffd08f;
    scale: 0 1;
    transform-origin: left center;
    transition: scale 0.25s ease-out;
}

.link:hover .under {
    scale: 1 1;
}
```

**map**. It goes up, and its shadow gets longer and softer. That's what says *up*, and not only *higher*.

```java
box("map", text("words", "Storm map"))
```

```css
.map {
    width: 130px;
    height: 72px;
    padding: 12px;
    border-radius: 4px;
    background: #2f4a75;
    box-shadow: 0 2px 4px #00000066;
    transition: translate 0.2s ease-out, box-shadow 0.2s ease-out;
}

.map:hover {
    translate: 0 -6px;
    box-shadow: 0 14px 22px #00000080;
}
```

**bin**. The lid turns round its right end.

```java
box("bin", box("lid"), box("can"))
```

```css
.bin {
    width: 40px;
    height: 46px;
}

.lid {
    height: 5px;
    margin-bottom: 3px;
    border-radius: 2px;
    background: #ffb3a8;
    transform-origin: right center;
    transition: rotate 0.2s ease-out;
}

.can {
    width: 32px;
    height: 36px;
    margin-left: 4px;
    border-radius: 2px 2px 6px 6px;
    background: #ffb3a8;
}

.bin:hover .lid {
    rotate: 24deg;
}
```

**key**. It lights up at once, and goes out slowly. Those are the two times from [Hold to confirm](#hold-to-confirm), the other way round.

```java
box("key", text("words", "E"))
```

```css
.key {
    width: 48px;
    height: 48px;
    align-items: center;
    justify-content: center;
    border-radius: 6px;
    border: 2px solid #7f9cc4;
    transition: background 0.5s;
}

.key:active {
    background: #ffd08f;
    transition: background 0s;
}

.key:active .words {
    color: #10203c;
}
```

The play button's drawing, `play.svg`:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 52 52">
  <circle cx="26" cy="26" r="26" fill="#f2f6fc"/>
  <path d="M21 16 L37 26 L21 36 Z" fill="#10203c"/>
</svg>
```

</details>

---

## If it looks wrong

| What you see | Why |
|---|---|
| **nothing happens when you point at it** | something invisible is lying on top of it. Give that `pointer-events: none` |
| **it answers, but only once** | an animation plays again when its rule starts to apply *again*. Take the pointer off, and go back |
| **it flickers at its edge** | the button moves away from under the pointer, so it isn't pointed at any more. Move something *inside* it, and leave the button where it is |
| **it jumps, with no movement** | the `transition` is in the `:hover` or `:active` rule only. Then there's none on the way back |
| **a new Java line does nothing** | saving is enough for CSS. For Java, restart the game |

---

## Next

[Guide 2: Loading](02-loading.md) is about the other end of a press: what people look at while your app is still busy. Its fifth build is a button again. It turns into a spinner, and then into a tick.
