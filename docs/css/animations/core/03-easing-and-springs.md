---
title: "Easing and springs: decide how a movement feels"
description: Make a menu spring open from its button, and learn to read the curve that decides whether a movement feels heavy, nervous or alive.
sidebar_position: 3
kind: lesson
---

# Easing and springs: decide how a movement feels

<!-- remake: python tools/studio/studio.py take css/animations/core/03-easing-and-springs -->

You can make a menu glide open now. It takes its `0.4s`, it doesn't jump, and it still feels like a lift arriving at a floor.

Here's the same menu three times. Each one goes the same way, in the same time:

<p><img src="../../../../images/css/animations/core/03-easing-and-springs/opening.webp" alt="A clip of three copies of a notes app, each with a round plus button that opens a dark menu: note, checklist, photo and voice memo. All three start together and take equally long. The one marked linear grows evenly. The one marked ease-out shoots open and settles gently. The one marked spring goes a little too far, and swings back" width="866"></p>

The only thing that differs is **how far along each one is at every moment**.

**Get ready to:**

- read a curve, and choose one
- open a menu with a spring
- find out what a spring does that a curve can't
- give your whole app one feel, from one line

---

## Where you'd use it

<p><img src="../../../../images/css/animations/core/03-easing-and-springs/uses.webp" alt="A clip of six small UIs: a dialog that lands, a heart that jumps when it's liked, a tooltip that pops up, a heavy switch, a red badge that pops onto a bell, and a door that swings shut" width="866"></p>

---

## What a curve is

Ask somebody halfway through a trip how far they've come. If they drove at one speed, it's half the way. But if they went fast at first, it might be nearly all of it.

**An easing is that answer for every moment.** Draw it, with time going to the right and *how far along* going up, and you get a line. The dot runs along it, and the menu does what the dot says:

<p><img src="../../../../images/css/animations/core/03-easing-and-springs/curve.webp" alt="A clip with a graph on the left and a menu on the right. A dot runs along a curve on the graph, from the bottom left to the top right, steeply at first. A dotted line goes across from the dot. The menu grows from small to its full size at the same time, and is as far along as the dot is high" width="800"></p>

**Where the line is steep, it's fast. Where it's flat, it's slow.** That's all you need to read any curve.

---

## What you need

- **[Lesson 1: Transitions: glide from one look to another](01-transitions.md), read.**
- **A fresh copy of [this lesson's mod](../../../../examples/css/animations/core/03-easing-and-springs/),** open in the game. Copy the whole folder to a new place, such as
  `my-notes`, start the game from there, and open *Notes* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/notes.css`,** open in your editor. It's the only file you'll change.
  A rule that isn't in the file yet goes at its end. For the others, each step says which rule to change.

### What's in the mod

Three notes, and a **+**. Press it, and a menu is there. Press it again, and it isn't:

<p><img src="../../../../images/css/animations/core/03-easing-and-springs/start.webp" alt="The Notes window on a cream background, with three white notes and a round orange plus button in the corner. The menu over it is open, with four choices, each with a coloured dot" width="440"></p>

The Java gives the button and its menu a class together, `open`. While it's shut, the menu has `opacity: 0`, so it's completely see-through. The line `pointer-events: none` lets your pointer go
straight through it, to the notes behind.

---

## Choose a curve

### 1. Grow it out of its button

A menu that comes from somewhere tells people what they pressed. So start it at half its size, in the corner beside the **+**. Add these three lines to `.menu`:

```css
    scale: 0.5;
    transform-origin: bottom right;
    transition: scale 0.4s linear, opacity 0.4s linear;
```

And when it's open, it's all of its size. That's the last line here:

```css
.add.open .menu {
    opacity: 1;
    pointer-events: auto;
    scale: 1;
}
```

- **`.add.open`**, with no space, is one element with both classes.
- **`scale: 0.5`** is half its size, and `1` is all of it.
- **`transform-origin: bottom right`** is the corner that stays where it is while the rest grows. [Lesson 2](02-transforms.md#4-choose-the-point-it-turns-round) has more about both.
- **`linear`** is the easing. It's a straight line: the same speed all the way.

**You should see:** the menu grows out of the button, and shrinks back into it.

<p><img src="../../../../images/css/animations/core/03-easing-and-springs/step-1.webp" alt="A clip of the notes app. The pointer presses plus, and the menu grows evenly out of the button and fades in. Another press shrinks it back" width="440"></p>

**If you don't:** if it grows from its middle, check the `transform-origin`.

It works. It's also the lift. Nothing in the real world starts at full speed and stops dead.

---

### 2. Start fast, and slow down

In that `transition`, change both `linear`s to `ease-out`:

```css
    transition: scale 0.4s ease-out, opacity 0.4s ease-out;
```

**You should see:** the menu's there almost as soon as you press, and then it settles.

<p><img src="../../../../images/css/animations/core/03-easing-and-springs/step-2.webp" alt="A clip of two menus opening together, each over its own graph with a dot running along it. The linear one has a straight line and grows evenly. The ease-out one has a line that's steep first and flat at the end, and is nearly open while the other is halfway" width="700"></p>

**If you don't:** at `0.4s` the two are close. Try `1.5s` in both, and compare again.

Look at its graph: steep first, then flat. **It takes exactly as long as before, and it feels faster.** That's why it's a good choice for something that people have just asked for.

There's an `ease-in` as well. What does its line look like? *(It's the other way round: flat, then steep. It's for things that leave, because nobody has to wait for them to stop.)*

---

### 3. Go too far, and come back

Hold a ruler over the edge of a table, bend it, and let go. It doesn't stop at straight. It goes past, and comes back.

You can make a curve of your own for that, with **`cubic-bezier`**, said *bezzy-ay*. Use it for the `scale`, and give `opacity` the same:

```css
    transition: scale 0.4s cubic-bezier(0.34, 1.56, 0.64, 1), opacity 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
```

Every curve starts at the bottom left, and ends at the top right. The four numbers are two **handles** that pull it on its way. The first two say where one handle is: how far along, then how high. The last
two say where the other is:

<p><img src="../../../../images/css/animations/core/03-easing-and-springs/handles.webp" alt="Four graphs, each with a curve and two handles drawn as dots on thin lines. ease-out has its second handle at the top. ease-in has its first at the bottom. With 0.34, 1.56, 0.64, 1, the first handle is above the top edge, so the curve goes over the top and comes back. With 0.7, 0, 0.3, 1, the curve is flat, then very steep, then flat" width="866"></p>

The third one is yours. Its `1.56` puts a handle **above the top**, where `1` is, so the line goes over it. For a moment, the menu is more than all the way open.

**You should see:** it opens a touch too big, and settles.

<p><img src="../../../../images/css/animations/core/03-easing-and-springs/step-3.webp" alt="A clip of the notes app. A press opens the menu, which grows slightly past its size and comes back. Another press closes it" width="440"></p>

**If you don't:** if nothing glides, count the numbers. There have to be four, with commas between them. The log says so too.

You don't have to find these numbers yourself. People draw a curve they like at [cubic-bezier.com](https://cubic-bezier.com), and copy its numbers from there.

---

## Use a spring

### 4. Say how bouncy it is

Four numbers are a lot to think about for *make it bouncy*. **`spring`** takes one:

```css
    transition: scale 0.4s spring(0.3), opacity 0.4s spring(0.3);
```

`0` doesn't bounce at all, and `1` bounces the most. **Try `0` and `0.8`, and guess what each will feel like before you press.** Then go back to `0.3`.

**You should see:** a menu that feels as if it's made of something.

<p><img src="../../../../images/css/animations/core/03-easing-and-springs/step-4.webp" alt="A clip of three menus opening together, each over its own graph. spring(0) settles without going past. spring(0.3) goes a little past its size and swings back. spring(0.8) swings back and forth several times" width="866"></p>

**If you don't:** if it stopped gliding, look for the brackets. It's `spring(0.3)`, not `spring 0.3`.

`spring` is CrystalGUI's own. You won't find it in the CSS of web pages.

---

### 5. Change your mind halfway

Here's what a spring does that no curve can. **Press the button, and press it again before the menu is open.** Do it slowly first: write `1.5s` for a moment.

There's nothing to add to your CSS for this one. Watch the two from step 3 and step 4, turned round halfway:

<p><img src="../../../../images/css/animations/core/03-easing-and-springs/step-5.webp" alt="A clip of two menus that are told to close while they're still opening. The one with cubic-bezier stops dead and starts shrinking from a standstill. The one with spring keeps growing for a moment, slows down, and then shrinks" width="700"></p>

**You should see:** with a curve, the menu stops dead and sets off the other way. With the spring, it carries on for a moment, like a swing that you've caught with your hand.

**If you don't:** you were too late, and it was already open. Try again with `3s`.

A curve only knows where it is. **A spring knows how fast it's going, too.** People press things in the middle of other things all day, and this is the difference that they feel without knowing why.

Put the `0.4s` back.

---

## Finish it

### 6. Give the fade a curve of its own

Write `spring(0.8)` once more, and watch how solid the menu is, instead of how big it is. It *flickers*. Its `opacity` is bouncing too, and there's nothing past completely solid. So it can only bounce back, to a bit see-through.

A spring is for things that move. Give the fade something short and plain:

```css
    transition: scale 0.4s spring(0.3), opacity 0.15s linear;
```

**You should see:** the menu is solid almost at once, and goes on swinging into place.

<p><img src="../../../../images/css/animations/core/03-easing-and-springs/step-6.webp" alt="A clip of two menus with a strong spring, slowed down. The one whose opacity springs too goes see-through again and again as it swings, so the notes behind show. The other is solid straight away and only its size swings" width="700"></p>

**If you don't:** look at the notes behind the menu. That's where you'll see the flicker first.

The same goes for colours. There's nothing brighter than white, either.

---

### 7. Leave without a fuss

Something that opens may take a moment. Something that closes is in the way. So it gets a curve of its own, short and with no bounce. You did this in [lesson
1](01-transitions.md#7-close-it-faster-than-it-opens): the transition that counts is the one it's going *to*. So the spring goes in the open menu's rule:

```css
.add.open .menu {
    opacity: 1;
    pointer-events: auto;
    scale: 1;
    transition: scale 0.4s spring(0.3), opacity 0.15s linear;
}
```

And in `.menu`, for the way back:

```css
    transition: scale 0.15s ease-in, opacity 0.15s ease-in;
```

**You should see:** it springs open, and it's gone the moment you press again.

<p><img src="../../../../images/css/animations/core/03-easing-and-springs/step-7.webp" alt="A clip of the notes app. The menu springs open from the plus button. A second press shrinks it away very quickly, with no bounce" width="440"></p>

**If you don't:** if it opens without a bounce, the two rules have each other's `transition`.

**That's a menu you'd meet in a finished app.** Everything after this is about having more than one.

---

### 8. Give the whole app one feel

Next week you'll add a second menu, and a dialog. If each has its own numbers, they'll all move a bit differently, and it'll feel like three apps.

What you want is to write `0.4s spring(0.3)` once, give it a name, and use the name everywhere. In CSS, such a name is called a **variable**, and you set it like a property. Its two hyphens keep your names apart from CSS's own. Add this to
`.page`, because everything in the app is inside it, and can use it from there:

```css
    --motion-move: 0.4s spring(0.3);
```

**`var(…)`** puts the value in wherever you need it. Use it in the open menu, instead of the numbers:

```css
.add.open .menu {
    opacity: 1;
    pointer-events: auto;
    scale: 1;
    transition: scale var(--motion-move), opacity 0.15s linear;
}
```

**You should see:** the same as before. **That's right:** the numbers are the same, and they live in one place now. Try `0.6s spring(0.6)` on the page, and everything that uses it follows.

**If you don't:** the two names aren't the same. Check the hyphens as well. If it jumps open, it's the one in `var(…)` that's wrong. If it opens without a bounce, it's the one on the page.

Why that name, and not `--bouncy`? Any would do. But every CrystalGUI theme has a `--motion-move` of its own. So if you leave the line out of `.page`, your menu moves the way the player's theme does. [Lesson 15 of the core ideas](../../core/15-themes.md) has the rest of them.

---

## One drop, five ways

You can tell what something's made of from the way it falls. These all fall just as far, in the same time:

<p><img src="../../../../images/css/animations/core/03-easing-and-springs/drops.webp" alt="A clip of five things that fall side by side. A feather sinks quickly at first and then drifts. A cannonball starts slowly and hits the ground at full speed. A ball bounces three times, lower each time. A balloon sets off and lands gently. A square alien from an old game drops in five jumps" width="866"></p>

| | Its easing |
|---|---|
| **Feather** | `cubic-bezier(0.1, 0.8, 0.3, 1)`, fast for a moment, then it drifts |
| **Cannonball** | `ease-in`, faster and faster until it hits the ground |
| **Ball** | `linear(0, 0.25 18%, 1 36%, 0.75 54%, 1 73%, 0.94 82%, 1 91%, 1)` |
| **Balloon** | `ease-in-out`, gentle at both ends |
| **Alien** | `steps(5)`, in five jumps, like an old game |

The ball's is new. **`linear` with brackets draws a curve out of straight lines:** each number is how far along it is, and the percentage is when. It hits the ground (`1`), comes back up to `0.75`, and
hits it again. You could draw any curve like that, if you give it enough points.

---

## A row of springs

Open *Tools* from the launcher, and run your pointer along it:

<p><img src="../../../../images/css/animations/core/03-easing-and-springs/tools.webp" alt="A clip of a row of eight white tools on a purple background. The pointer passes along it, and each tool springs up, bigger and yellow, then sinks back behind it, so that a wave follows the pointer" width="720"></p>

It's two rules, and nothing else:

```css
.tool {
    transform-origin: bottom center;
    transition: translate 0.6s spring(0.45), scale 0.6s spring(0.45);
}

.place:hover .tool {
    translate: 0 -16px;
    scale: 1.3;
}
```

Each one is turned round before it has finished, and none of them stops dead. That's step 5, eight times over.

---

## Which one do you need?

| Use | For |
|---|---|
| `ease-out` | something that arrives, and shouldn't draw attention |
| `ease-in` | something that leaves |
| `spring(…)` | something people touch: it opens, drags, or gets interrupted |
| `linear` | a colour, a fade, or something that goes round and round |
| nothing | you get `ease`: a quick start and a soft stop. It's fine for nearly everything |

[Transitions](../../reference/motion/transitions.md#transition) has them all.

---

## Try it yourself

**Make the + turn into an ×** when the menu is open, with a spring. An × is only a + that's been turned.

By how many degrees? The button's own rule is `.plus`, and it's inside `.add` just like the menu.

<details>
<summary>Show the answer</summary>

By `45deg`, half of a quarter turn:

```css
.add.open .plus {
    rotate: 45deg;
}

.plus {
    width: 60px;
    height: 60px;
    align-items: center;
    justify-content: center;
    border-radius: 30px;
    background: #e8663d;
    color: #ffffff;
    cursor: pointer;
    transition: rotate var(--motion-move);
}
```

<p><img src="../../../../images/css/animations/core/03-easing-and-springs/answer.webp" alt="A clip of the notes app. As the menu springs open, the plus on its button turns into a cross, a little too far and back. As the menu closes, it turns back into a plus" width="440"></p>

You used the variable, didn't you? If so, the menu and its button move as one.

</details>

---

## The finished files

This is the file you changed. The rest are the same as in the mod you started with.

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/notes.css</code></summary>

```css
/* A notes app. Its menu is there, and then it isn't */

.page {
    width: 100%;
    height: 100%;
    padding: 20px;
    gap: 12px;
    background: #f3efe6;
    color: #6f6658;
    --motion-move: 0.4s spring(0.3);
}

.page * {
    font-size: 15px;
}

.note {
    padding: 14px 16px;
    gap: 4px;
    border-radius: 12px;
    background: #ffffff;
}

.title {
    color: #2e2a23;
    font-size: 17px;
    font-weight: bold;
}

.add {
    position: absolute;
    right: 24px;
    bottom: 24px;
    align-items: flex-end;
    gap: 12px;
}

.plus {
    width: 60px;
    height: 60px;
    align-items: center;
    justify-content: center;
    border-radius: 30px;
    background: #e8663d;
    color: #ffffff;
    cursor: pointer;
}

.plus text {
    font-size: 38px;
}

.menu {
    width: 190px;
    padding: 8px;
    border-radius: 16px;
    background: #2e2a23;
    color: #fff8ea;
    opacity: 0;
    pointer-events: none;
    scale: 0.5;
    transform-origin: bottom right;
    transition: scale 0.15s ease-in, opacity 0.15s ease-in;
}

.add.open .menu {
    opacity: 1;
    pointer-events: auto;
    scale: 1;
    transition: scale var(--motion-move), opacity 0.15s linear;
}

.choice {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 9px 12px;
    border-radius: 10px;
    cursor: pointer;
}

.choice text {
    font-size: 16px;
}

.choice:hover {
    background: #4a443a;
}

.dot {
    width: 14px;
    height: 14px;
    border-radius: 7px;
}

.yellow {
    background: #ffd257;
}

.green {
    background: #67cf94;
}

.blue {
    background: #6db8ff;
}

.red {
    background: #ff8b7a;
}
```

</details>

---

## You can now

- look at a curve, and say how it'll feel
- choose between a curve and a spring
- keep a fade from flickering
- give a whole app one way of moving

---

## Next

Your menu is always there, even when nobody can see it. But what about something that really arrives, such as a message, and really goes? [Lesson 4: Appear and leave: animate elements as they're added and removed](04-appear-and-leave.md) is about elements that weren't there a moment ago.

**Use it today:** the wheel in [the big reveals guide](../guides/10-big-reveals.md#a-wheel-that-slows-down) shows how much one curve can do.
