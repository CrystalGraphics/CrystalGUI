---
title: "Keyframes: draw a movement that plays by itself"
description: Make a busy chat with a turning ring, pulsing grey lines and three hopping dots, all of which move without being touched.
sidebar_position: 5
kind: lesson
---

# Keyframes: draw a movement that plays by itself

<!-- remake: python tools/studio/studio.py take css/animations/core/05-keyframes -->

A transition needs a push. Somebody presses something, a look changes, and it glides there.

But who pushes the three dots that say *Mia is typing*? Nobody does. They hop as long as she types, and they'd go on all night. That's a movement you draw yourself:

<p><img src="../../../../images/css/animations/core/05-keyframes/opening.webp" alt="A clip of a chat with Mia. Two grey lines pulse where her messages will be, a white ring turns on a picture of a lake that's being sent, and three dots hop one after another. The pointer presses Arrive, and the real messages rise into place" width="400"></p>

**Get ready to:**

- turn a ring for as long as somebody waits
- make grey lines breathe
- draw a hop, with a rest in it
- let the messages arrive

---

## Where you'd use it

<p><img src="../../../../images/css/animations/core/05-keyframes/uses.webp" alt="A clip of six small UIs that move by themselves: a red recording dot that blinks, a low battery that glows red, a live badge with rings spreading from it, a phone that shakes as it rings, a magnifying glass that circles over a page, and a map pin that drops a ripple" width="866"></p>

---

## What keyframes are

Draw a ball at the bottom corner of a book's page, a bit higher on a later one, and at the bottom again on the last. Flip the pages, and the ball hops. You didn't draw every page. You drew the ones that matter:

<p><img src="../../../../images/css/animations/core/05-keyframes/moments.webp" alt="A dot at nine moments in a row. At 0% it's on the line, at 20% it's at its highest, at 40% it's back on the line, and at 100% it's still there. Those four are dark, and the moments between them are pale" width="866"></p>

**`@keyframes` is that set of drawings.** Each one says *when*, as a percentage of the whole, and *what it looks like* then. CrystalGUI draws the pages in between.

It comes in two halves. You draw the set once, and give it a name. Then you tell an element to play it.

---

## What you need

- **[Lesson 1: Transitions: glide from one look to another](01-transitions.md), read.** [Lesson 3](03-easing-and-springs.md)'s curves come up once.
- **A fresh copy of [this lesson's mod](../../../../examples/css/animations/core/05-keyframes/),** open in the game. Copy the whole folder to a new place, such as `my-chat`,
  start the game from there, and open *Chat* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/chat.css`,** open in your editor. It's the only file you'll change.
  A rule that isn't in the file yet goes at its end. For the others, each step says which rule to change.

### What's in the mod

A chat on a slow connection. It's waiting for three different things, and each has its own way to say so:

<p><img src="../../../../images/css/animations/core/05-keyframes/start.webp" alt="The Chat window. Under Mia's name are two grey lines, then a picture of a lake with a white ring on it, one side of it brighter, then a white bubble with three grey dots. Nothing moves" width="400"></p>

- **Grey lines,** where her old messages will be. You use those when you know what shape is coming, and it won't take long.
- **A ring,** on the picture that you're sending. Nobody knows how long that takes.
- **Three dots.** Mia's typing.

None of them moves yet. **Arrive** pretends that everything has come: it takes the class `loading` off the page. Press it again, and it's back.

---

## The ring

### 1. Draw one turn

Put this at the end of `chat.css`:

```css
@keyframes turn {
    to {
        rotate: 360deg;
    }
}
```

`turn` is the name. You can choose any. **`to`** is the last drawing, at the very end, and it's turned all the way round. There's no first drawing here, so it starts from how the ring looks anyway.

Save it. **Nothing moves, and that's right:** the drawings are there, and nobody's flipping the book. That's what `animation` does. Add it to `.ring`:

```css
    animation: turn 1s;
```

Read it aloud: ***"play `turn`, and take one second over it."***

**You should see:** the ring turns once, as soon as you save. Then it stands still.

<p><img src="../../../../images/css/animations/core/05-keyframes/step-1.webp" alt="A close-up clip of the ring on the picture. It turns round once and stops" width="360"></p>

**If you don't:** the name has to be the same in both places. If it isn't, the log says so after a second, with the line it's on.

---

### 2. Never stop

One more word, at its end:

```css
    animation: turn 1s infinite;
```

A number there would be *how many times*. **`infinite`** is for ever.

**You should see:** it goes round and round. But look closely. Something's not quite right.

<p><img src="../../../../images/css/animations/core/05-keyframes/step-2.webp" alt="A close-up clip of the ring turning again and again. It slows down at the top of each turn, and speeds up again" width="360"></p>

**If you don't:** check the spelling. It's an *i* after the *n*: `infinite`.

---

### 3. Keep one speed

It slows down each time it gets to the top. Can you say why? You've met it before, in [lesson 3](03-easing-and-springs.md#what-a-curve-is).

If you don't choose a curve, you get `ease`, which sets off quickly and stops softly. That's lovely for a menu. For a wheel, it's a hiccup, once in every turn. So take the curve out:

```css
    animation: turn 1s linear infinite;
```

**You should see:** a ring that turns as evenly as a clock.

<p><img src="../../../../images/css/animations/core/05-keyframes/step-3.webp" alt="A close-up clip of the ring turning evenly, with no hiccup" width="360"></p>

**If you don't:** `linear` goes anywhere after the name, with a space on each side.

---

## The grey lines

### 4. Draw the middle

The lines should breathe: fade a little, and come back. The start and the end are how they look anyway. The drawing that matters is **in the middle**, at `50%`:

```css
@keyframes pulse {
    50% {
        opacity: 0.4;
    }
}
```

Play it on both lines, in `.line`:

```css
    animation: pulse 2s infinite;
```

**You should see:** both lines fade and come back, slowly, together.

<p><img src="../../../../images/css/animations/core/05-keyframes/step-4.webp" alt="A clip of the two grey lines. They fade until they're faint, and come back, again and again" width="360"></p>

**If you don't:** the `%` belongs to the number, with no space.

It's slow on purpose. Something that people wait next to shouldn't nag.

---

### 5. Say the same with less

There and back is so common that there's a word for it. Draw only the *there*, give it half the time, and add **`alternate`**. It plays forwards, then backwards, then forwards again:

```css
@keyframes pulse {
    to {
        opacity: 0.4;
    }
}
```

And in `.line`:

```css
    animation: pulse 1s infinite alternate;
```

**You should see:** nearly the same as before. **That's right.** Now take `alternate` out for a moment, and guess first what it'll do.

**If you don't:** if it blinks instead of breathing, `alternate` is missing.

---

## The dots

### 6. Draw a hop, and a rest

Look at somebody else's three dots, and you'll see a rest. They hop, they lie still for a moment, and they hop again. **A rest is something you draw, too:** two drawings that look the same, with time between them.

```css
@keyframes hop {
    0% {
        translate: 0 0;
    }
    20% {
        translate: 0 -8px;
    }
    40% {
        translate: 0 0;
    }
}
```

Play it in `.dot`:

```css
    animation: hop 1.2s infinite;
```

It's up by `20%`, and down by `40%`. After that there's no drawing, so it stays where it is until the end. That's more than half the time.

Three dots that hop together look like one. Let the second and the third set off a bit later:

```css
.dot:nth-child(2) {
    animation-delay: 0.15s;
}
```

```css
.dot:nth-child(3) {
    animation-delay: 0.3s;
}
```

`:nth-child(2)` is *the second one in its container*, and **`animation-delay`** is how long it waits before it starts.

**You should see:** a little wave, a rest, and another wave.

<p><img src="../../../../images/css/animations/core/05-keyframes/step-6.webp" alt="A close-up clip of the three dots in their bubble. They hop up and down one after another from left to right, lie still, and hop again" width="360"></p>

**If you don't:** if they all go at once, look for a space before `:nth-child`. There mustn't be one, or it means *something inside a dot*.

Now it's yours. What if it lands at `30%`? What if there's a second, smaller hop at `50%`?

---

## Two at once

### 7. Fade the ring in as well

A ring that's suddenly there makes people jump. Draw another set, with only a start. That's **`from`**:

```css
@keyframes appear {
    from {
        opacity: 0;
        scale: 0.5;
    }
}
```

An element can play several, with a comma between them:

```css
    animation: turn 1s linear infinite, appear 0.4s;
```

**You should see:** press **Arrive** twice. Each time the ring comes, it grows and fades in, and it's turning already.

<p><img src="../../../../images/css/animations/core/05-keyframes/step-7.webp" alt="A close-up clip of the picture without its ring. The ring fades in and grows as it turns, and goes on turning" width="360"></p>

**If you don't:** if it doesn't turn any more, the comma's missing.

**This only works because each one moves something different.** `turn` has the `rotate`, and `appear` has the `opacity` and the `scale`. If two of them want the same property, the last one in the list gets it, and the other might
as well not be there.

---

## Then it all arrives

### 8. Bring the real messages in

Press **Arrive**, and the grey lines and the dots are gone. You didn't have to stop them. They only move while they're shown.

The messages are suddenly there, though. Let them rise. Will they need a class, to set them off?

```css
@keyframes rise {
    from {
        opacity: 0;
        translate: 0 12px;
    }
}
```

In `.bubble`:

```css
    animation: rise 0.4s ease-out;
```

**An animation starts by itself when its element appears.** So they don't need anything.

**You should see:** the waiting ends, and the messages rise into its place.

<p><img src="../../../../images/css/animations/core/05-keyframes/step-8.webp" alt="A clip of the chat. The pointer presses Arrive. The grey lines, the ring and the dots go, and three white messages fade in as they rise a little" width="400"></p>

**If you don't:** if they come from above, it's a minus too many.

**That's a page that waits politely.** It tells people what's coming, it's never in a hurry, and it stops when it's done.

---

## Six to take with you

Each of these is a few lines. Copy the ones you like, and change their numbers:

<p><img src="../../../../images/css/animations/core/05-keyframes/six.webp" alt="A clip of six icons in a row that move in different ways. A red dot blinks, a heart beats twice and rests, a padlock shakes from side to side, a balloon floats up and down, a bell swings and comes to rest, and a hand waves" width="866"></p>

```css
.blink { animation: blink 1s step-end infinite; }
.beat { animation: beat 1s infinite; }
.shake { animation: shake 0.4s; }
.float { animation: float 2s ease-in-out infinite alternate; }
.bell { animation: swing 2s infinite; transform-origin: top center; }
.wave { animation: wave 2s infinite; transform-origin: bottom center; }

@keyframes blink {
    50% { opacity: 0; }
}

@keyframes beat {
    0%, 30%, 60% { scale: 1; }
    15%, 45% { scale: 1.2; }
}

@keyframes shake {
    20%, 60% { translate: -6px 0; }
    40%, 80% { translate: 6px 0; }
}

@keyframes float {
    to { translate: 0 -10px; }
}

@keyframes swing {
    0% { rotate: 0deg; }
    10% { rotate: 18deg; }
    20% { rotate: -14deg; }
    30% { rotate: 9deg; }
    40% { rotate: -5deg; }
    50% { rotate: 0deg; }
}

@keyframes wave {
    0%, 60% { rotate: 0deg; }
    15%, 45% { rotate: 16deg; }
    30% { rotate: -10deg; }
}
```

- **`0%, 30%, 60%`** is one drawing for three moments.
- **`step-end`** doesn't glide. It holds each drawing until the next one is due: there, and then not there.
- **`shake` has no `infinite`.** It's a *no*, for a wrong password. Once is enough. In the clip, it's played again and again so that you can see it.

---

## A transition, or an animation?

| Use | When |
|---|---|
| **a transition** | something changes, and it should glide there: a switch, a menu, a card that lifts. It can turn round halfway |
| **an animation** | it moves by itself, or goes on for ever, or has more than two looks: a ring, a hop, an entrance |
| **a drawing that moves by itself** | it's a picture that you want to use everywhere, even as a background. [An SVG can bring its movement along](../../../svg/core/18-animate-and-set.md) |

**Please don't move everything.** One thing at a time that never stops is plenty. People can't help looking at it, so make sure it's worth it.

---

## Try it yourself

**Send a ripple out of Mia's green dot,** like a stone dropped in a pond, to show that she's online.

The dot is there twice: the one you see has another right behind it, with the class `ripple`. It should grow, and get fainter until it's gone. Then again.

<details>
<summary>Show the answer</summary>

There's only an end to draw:

```css
@keyframes ripple {
    to {
        scale: 3;
        opacity: 0;
    }
}

.ripple {
    width: 12px;
    height: 12px;
    border-radius: 6px;
    background: #2fae74;
    animation: ripple 1.6s ease-out infinite;
}
```

<p><img src="../../../../images/css/animations/core/05-keyframes/answer.webp" alt="A close-up clip of the top of the chat. A green ring spreads out from the dot beside Mia's round picture, and fades, again and again" width="400"></p>

`ease-out` makes it spread quickly and slow down, as a real one does. And there's no `alternate`: a ripple doesn't come back.

</details>

---

## The finished files

This is the file you changed. The rest are the same as in the mod you started with.

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/chat.css</code></summary>

```css
/* A chat on a slow connection. Everything is waiting, and nothing shows it */

.page {
    width: 100%;
    height: 100%;
    padding: 0 16px;
    gap: 14px;
    background: #eef1f8;
    color: #26304a;
}

.page * {
    font-size: 16px;
}

.head {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    margin: 0 -16px;
    padding: 12px 16px;
    background: #ffffff;
    font-weight: bold;
}

.face {
    width: 40px;
    height: 40px;
    align-items: center;
    justify-content: center;
    border-radius: 20px;
    background: #e8663d;
    color: #ffffff;
}

.face text {
    font-size: 18px;
}

.online {
    position: absolute;
    left: 44px;
    top: 40px;
    width: 12px;
    height: 12px;
}

.ripple {
    width: 12px;
    height: 12px;
    border-radius: 6px;
    background: #2fae74;
}

.green {
    position: absolute;
    left: 0;
    top: 0;
    width: 12px;
    height: 12px;
    border-radius: 6px;
    background: #2fae74;
}

.head button {
    margin-left: auto;
    height: 32px;
    padding: 0 14px;
    border: none;
    border-radius: 16px;
    background: #e3e8f4;
    color: #26304a;
}

.bubble {
    align-self: flex-start;
    padding: 10px 14px;
    border-radius: 16px;
    background: #ffffff;
    animation: rise 0.4s ease-out;
}

.messages {
    height: 96px;
    gap: 8px;
}

.photo {
    align-self: flex-end;
    width: 250px;
    height: 160px;
    align-items: center;
    justify-content: center;
    border-radius: 16px;
    background: url("mymod:textures/gui/lake.svg") center / cover no-repeat;
}

.waiting {
    height: 96px;
    gap: 8px;
}

.line {
    width: 190px;
    height: 44px;
    border-radius: 16px;
    background: #c9d1e2;
    animation: pulse 1s infinite alternate;
}

.short {
    width: 150px;
}

.ring {
    width: 48px;
    height: 48px;
    border: 5px solid #ffffff66;
    border-top-color: #ffffff;
    border-radius: 24px;
    animation: turn 1s linear infinite, appear 0.4s;
}

.typing {
    flex-direction: row;
    align-self: flex-start;
    gap: 6px;
    padding: 15px 16px;
    border-radius: 16px;
    background: #ffffff;
}

.dot {
    width: 9px;
    height: 9px;
    border-radius: 5px;
    background: #8a93a8;
    animation: hop 1.2s infinite;
}

.loading .messages, .loading .answer {
    display: none;
}

.page:not(.loading) .waiting, .page:not(.loading) .ring, .page:not(.loading) .typing {
    display: none;
}

@keyframes turn {
    to {
        rotate: 360deg;
    }
}

@keyframes pulse {
    to {
        opacity: 0.4;
    }
}

@keyframes hop {
    0% {
        translate: 0 0;
    }
    20% {
        translate: 0 -8px;
    }
    40% {
        translate: 0 0;
    }
}

.dot:nth-child(2) {
    animation-delay: 0.15s;
}

.dot:nth-child(3) {
    animation-delay: 0.3s;
}

@keyframes appear {
    from {
        opacity: 0;
        scale: 0.5;
    }
}

@keyframes rise {
    from {
        opacity: 0;
        translate: 0 12px;
    }
}
```

</details>

---

## You can now

- draw a movement, and play it once or for ever
- put a rest in it
- play two on one element
- say why something needs a transition, or an animation

---

## Next

Your bubbles rose all at once. Wouldn't it be nicer one after another? And what does an element look like before its animation starts, and after it's over? [Lesson 6: Timing: decide when an animation starts, stops and what it leaves](06-timing.md) has the answers, and a crown for the winner.

**Use it today:** [the loading guide](../guides/02-loading.md) makes five things to look at while people wait.
