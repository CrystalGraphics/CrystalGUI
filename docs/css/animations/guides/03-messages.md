---
title: "Messages: a badge, a shake, a message that runs out, a dialog and a banner"
description: Make five ways for your app to say something, from a dot nobody has to look at to a question that stops everything, and use them to sign people in.
sidebar_position: 3
kind: task
---

# Messages: a badge, a shake, a message that runs out, a dialog and a banner

<!-- remake: python tools/studio/studio.py take css/animations/guides/03-messages -->

Your app has something to say. If it whispers, people miss it. If it shouts, they learn to press it away without reading. You'll make five messages, each with its own voice, for signing in to a bakery's rota:

<p><img src="../../../../images/css/animations/guides/03-messages/opening.webp" alt="A clip of an app called Nightshift. A staff number is typed and Sign in is pressed. The box shakes, and says Nobody here has that number in red. The number's corrected. A dialog lands on the page and asks for six digits, while We've sent you a code slides in at the bottom, with a line under it that gets shorter. The digits are typed and turn green one after another. Behind the door is the week's rota, and a red 3 pops onto its bell. Then a dark banner pushes the page down: You're offline" width="600"></p>

**How loud should it be?** Ask what happens if nobody sees it. If it's nothing much, whisper. If they'd lose their work, speak up. **The louder a message is, the more it moves, and the less often you may use it:**

<p><img src="../../../../images/css/animations/guides/03-messages/loud.webp" alt="A drawing of a line from quiet to loud, with five messages on it. A badge: look when you like. A message in the corner: good to know. A field that shakes: this needs mending. A banner: everything's different for a while. A dialog: I can't go on without you" width="880"></p>

| | Message | It says | It goes |
|---|---|---|---|
| 1 | [A badge that pops](#a-badge-that-pops) | something's new, whenever you like | when they've looked |
| 2 | [A field that shakes](#a-field-that-shakes) | this one's wrong | when it's right |
| 3 | [A message that runs out](#a-message-that-runs-out) | it's done, in case you wondered | by itself |
| 4 | [A dialog that lands](#a-dialog-that-lands) | I need an answer | when they've answered |
| 5 | [A banner that pushes](#a-banner-that-pushes) | things are different for now | when they're back to normal |

---

## What you need

- **[Lesson 1: Transitions](../core/01-transitions.md) and [Lesson 5: Keyframes](../core/05-keyframes.md).**
- **A fresh copy of [this guide's mod](../../../../examples/css/animations/guides/03-messages/),** open in the game. Copy the whole folder to a new place, start the game from there, and open *Nightshift* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/nightshift.css`, open in your editor.** Everything on this page goes at its end.

**You won't write any Java,** and you'll see the lines that set each message off. To get in, the staff number is `4821`. The code can be any six digits.

---

## A badge that pops

You're in, and there are three things to read. A red *3* sits on the bell. If it's simply there, nobody notices that it's *new*.

The Java adds the badge when there's something to say:

```java
bell.append(box("badge", text("count", "3")));
```

**An animation starts when its element appears.** So nobody has to tell this one to begin:

```css
.badge {
    animation: pop 0.4s ease-out;
}

@keyframes pop {
    from {
        scale: 0;
    }

    60% {
        scale: 1.3;
    }
}
```

It starts from nothing, gets too big, and settles. There's no stop at `100%`, so it ends as the badge always looks.

<p><img src="../../../../images/css/animations/guides/03-messages/pop.webp" alt="Five moments of a bell with a badge. No badge. A tiny red dot. The badge at its full size. The badge too big. The badge with its 3, settled" width="880"></p>

**You should see:** sign in, and the badge pops onto the bell as the page opens.

**If you don't:** if it grows out of the page's corner, there's a `transform-origin` on it. It has to grow from its middle, and that's where it grows from if you say nothing.

> **Change it:** what does it say if it pops every ten seconds? *Look at me. Look at me.* Try `infinite`, and see how long you can stand it.

---

## A field that shakes

*4812* isn't anybody's number. The text box shakes its head: *no*. It's a small thing that everybody understands, because people do it too.

Look at what a head does. It goes to one side, to the other, and back to the middle:

```css
.shaking {
    animation: shake 0.2s ease-in-out;
}

@keyframes shake {
    25% {
        translate: -8px 0;
    }

    75% {
        translate: 8px 0;
    }
}
```

**You should see:** type a wrong number and press *Sign in*. The text box twitches once.

One shake looks like a mistake. **Three look like *no*.** Say how many at the end of the line:

```css
.shaking {
    animation: shake 0.2s ease-in-out 3;
}
```

<p><img src="../../../../images/css/animations/guides/03-messages/shake.webp" alt="Five moments of one shake. The box in the middle. The box 8 pixels to the left. Back in the middle. 8 pixels to the right. In the middle again" width="700"></p>

It's quick, `0.6s` for all three, and `8px` is hardly anything. That's enough. A box that swings by `40px` is a clown.

**Now get it wrong twice.** It has to shake *again*, and an animation only plays again if its class comes back. So when it's over, the Java takes the class off:

```java
ask.onAnimation.connect(event -> {
    if (event.phase() == AnimationPhase.END) {
        ask.removeClass("shaking");
    }
});
```

**You should see:** three quick shakes, each time you press it. The red words stay, and that's important: a shake says *that* it's wrong, and only words can say *what's* wrong.

**If you don't:** if it shakes the first time and never again, something else in the box has an animation that never ends.

> **Change it:** let it nod. That's *yes*. Which of the two numbers in `translate` is up and down? It's the second: `0 -6px`, and `0 6px`.

---

## A message that runs out

*We've sent you a code* is nice to know, and nobody has to do anything about it. So it goes by itself. First, let it slide in from under the edge:

```css
.message {
    animation: slide-in 0.3s ease-out;
}

@keyframes slide-in {
    from {
        translate: 0 100px;
    }
}
```

**You should see:** sign in with `4821`. The message rises into its corner, and stays there for ever.

How long should it stay? Long enough to read it twice: about four seconds for one line. **And people should be able to see how long they've got.** There's an orange line under the words. Let it get shorter:

```css
.time {
    transform-origin: left center;
    animation: run-out 4s linear forwards;
}

@keyframes run-out {
    to {
        scale: 0 1;
    }
}
```

- **`transform-origin: left center`** holds its left end still, so it shrinks from the right.
- **`linear`**, because it's a clock, and clocks don't slow down at the end.
- **`forwards`** keeps it at nothing when it's over. Otherwise it would flash up again.

When the line is gone, the message goes. The Java doesn't count the seconds itself. It listens to the line:

```java
time.onAnimation.connect(event -> {
    if (event.phase() == AnimationPhase.END) {
        message.removeSelf();
    }
});
```

**So there's only one clock,** and that makes the next part easy. Somebody's still reading, and they put the pointer on it. Stop the clock:

```css
.message:hover .time {
    animation-play-state: paused;
}
```

<p><img src="../../../../images/css/animations/guides/03-messages/time.webp" alt="A clip of the message We've sent you a code. The orange line under it gets shorter from the right. The pointer moves onto the message, and the line stops. The pointer leaves, the line goes on until it's gone, and so is the message" width="520"></p>

**You should see:** the line stops while you point at the message, and so does the message. Take the pointer away, and it goes on from there.

**If you don't:** if the message goes while you're pointing at it, your Java has a clock of its own.

> **Change it:** let it come in from the right edge. Which of the two numbers in `translate` is that? It's the first: `300px 0`, because it's `250px` wide and has a gap beside it. To let it *leave* the same way, it has to finish leaving before it's removed, and [Lesson 4: Appear and leave](../core/04-appear-and-leave.md) shows how.

---

## A dialog that lands

Now the app can't go on without an answer. So the page goes dark, and the question lands on it. There are two movements, and the dark comes first:

```css
.asking .veil {
    animation: dim 0.2s ease-out;
}

@keyframes dim {
    from {
        opacity: 0;
    }
}
```

The dialog is *inside* the dark layer, so it fades in with it. That's already better than a jump.

**You should see:** the page darkens, and the dialog fades in.

Then let it come down onto the page, by only `24px`. It's a tiny bit smaller at first, as things are when they're further away:

```css
.asking .dialog {
    animation: land 0.25s ease-out;
}

@keyframes land {
    from {
        translate: 0 -24px;
        scale: 0.97;
    }
}
```

<p><img src="../../../../images/css/animations/guides/03-messages/land.webp" alt="Four moments of the dialog Six digits, please. Only the page behind. The page darker, and the dialog faint and a bit too high. Darker still, with the dialog nearly in place. The dialog in place" width="880"></p>

**Why so little?** People see a dialog and want to read it. If it flies in from the edge of the screen, they have to wait for it to arrive. Here, the words are where they'll be from the first moment, nearly.

**You should see:** it settles onto the page, like a card that's put on a table.

**If you don't:** if it slides a long way, check the minus. `-24px` starts it above its place, so it comes *down*.

> **Change it:** let it bounce, with `spring(0.4)` in place of `ease-out`. Is that a question you'd take seriously? For *Delete everything?*, no. For *You've won!*, yes.

The six boxes in it are the same `pop` as the badge's, quicker, on each figure as it's typed. At the sixth, they turn green one after another:

<p><img src="../../../../images/css/animations/guides/03-messages/code.webp" alt="A clip of six empty boxes. Each digit pops into its box as it's typed: 3, 0, 9, 1, 7, 4. Then the boxes turn green one after another, from the left" width="560"></p>

<details>
<summary>The CSS of the six boxes</summary>

```css
.figure {
    animation: pop 0.2s ease-out;
}

.right .digit {
    background: #dff0dc;
    border-color: #2f8f4e;
    transition: background 0.2s, border-color 0.2s;
    transition-delay: calc((sibling-index() - 1) * 0.07s);
}
```

`sibling-index()` is a box's place among the six, so each one waits a little longer than the one before it.

</details>

---

## A banner that pushes

The network's gone, and it'll be gone for a while. A message in the corner would run out, and a dialog would be in the way. **So it becomes part of the page:** a banner at the top, for as long as it's true.

Its height is `0` when all's well, and `auto` when it isn't. That's as high as its words need, even if they're on two lines. It jumps open, though. Two lines make it glide:

```css
.banner {
    interpolate-size: allow-keywords;
    transition: height 0.3s ease-out;
}
```

**`interpolate-size: allow-keywords`** lets a height glide to a word, such as `auto`. Without it, there's nothing between a number and a word.

<p><img src="../../../../images/css/animations/guides/03-messages/push.webp" alt="A clip of two small pages with a heading and three lines. On the left, a banner slides over the top and covers the heading. On the right, the banner opens and pushes everything down, and nothing's covered" width="760"></p>

**It pushes, and it doesn't cover.** On the left, the banner lies on top of the page, and the heading's gone. You don't have to do anything for the right one. The banner is simply the first thing on the page, so when it needs room, everything else moves down.

**You should see:** when you're in, press *Pull the plug*. The banner opens, and the page moves down. Press it again, and all's well.

**If you don't:** if the words are cut off, there's a number in `.offline .banner` where it says `auto`.

> **Change it:** close it more quickly than it opens. Which of the two rules needs the shorter time? The one for the look you're going *to*: closed is `.banner`, so put `0.15s` there, and `0.3s` in `.offline .banner`.

---

## Use them in your own app

- **Never say anything only with movement or colour.** The shake has words under it, and the badge has a number in it. Somebody might be looking away, or see no difference between red and green.
- **One at a time.** Two messages in the corner are a list. Three are a wall. Let them wait for each other.
- **Don't ask if you can undo.** *Delete this?* stops everybody, every time. *Deleted. Undo* stops nobody.
- **Put the message where the trouble is.** The shake's on the box that's wrong. A dialog that says *A field is not valid* sends people looking.
- **Don't take the keyboard away.** The only one of the five that takes it is the dialog, because it needs an answer.

All of it is in the [finished mod](../../../../examples/css/animations/guides/03-messages-finished/).

---

## More messages like these

<p><img src="../../../../images/css/animations/guides/03-messages/more.webp" alt="A clip of six more messages, with the pointer going from one to the next. 9 left turns orange and grows for a moment. Four pieces of a bar fill up from the left and turn green. A tick and the word Saved come and go. A capital A on a key drops in beside Caps lock is on. A round 2 fills with green. And Deleted, with an Undo beside it, rises from below" width="880"></p>

<details>
<summary>The code of these six</summary>

Each one is its elements, written as this guide's Java makes them, and then its rules. Your Java adds the class `on` to it when it's time.

**left**. How many letters you may still type. It bumps once, when there are fewer than ten.

```java
box("left", text("words", "9 left"))
```

```css
.left .words {
    transition: color 0.2s;
}

.left.on .words {
    color: #d9601f;
    animation: bump 0.3s ease-out;
}

@keyframes bump {
    50% {
        scale: 1.2;
    }
}
```

**strength**. How good a password is. Four pieces, and each waits for the one before it.

```java
box("strength", box("piece"), box("piece"), box("piece"), box("piece"))
```

```css
.strength {
    flex-direction: row;
    gap: 5px;
}

.piece {
    width: 28px;
    height: 7px;
    border-radius: 3px;
    background: #3a241733;
    transition: background 0.2s;
    transition-delay: calc((sibling-index() - 1) * 0.1s);
}

.strength.on .piece {
    background: #2f8f4e;
}
```

**saved**. It comes, stays and goes in one animation, so nobody has to take it away.

```java
box("saved", text("words", "Saved"))
```

```css
.saved {
    opacity: 0;
}

.saved.on {
    animation: come-and-go 1.6s ease-out;
}

@keyframes come-and-go {
    from {
        translate: 0 6px;
    }

    15%, 75% {
        opacity: 1;
        translate: 0 0;
    }
}
```

**caps**. It drops in from above, beside the box that you're typing in.

```java
box("caps", box("cap", text("words", "A")), text("words", "Caps lock is on"))
```

```css
.caps {
    flex-direction: row;
    align-items: center;
    gap: 8px;
    opacity: 0;
    translate: 0 -10px;
    transition: opacity 0.2s, translate 0.2s ease-out;
}

.caps.on {
    opacity: 1;
    translate: 0 0;
}

.cap {
    width: 26px;
    height: 26px;
    align-items: center;
    justify-content: center;
    border: 2px solid #3a2417;
    border-radius: 4px;
}
```

**step**. Which part of a form you've done. The green grows out of the middle, and `z-index: 1` keeps the number on top of it.

```java
box("step", box("full"), text("words", "2"))
```

```css
.step {
    width: 44px;
    height: 44px;
    align-items: center;
    justify-content: center;
    border-radius: 50%;
    border: 2px solid #2f8f4e;
}

.step .words {
    z-index: 1;
}

.full {
    position: absolute;
    left: 0;
    top: 0;
    width: 40px;
    height: 40px;
    border-radius: 50%;
    background: #a9d8b4;
    scale: 0;
    transition: scale 0.25s ease-out;
}

.step.on .full {
    scale: 1;
}
```

**undo**. It rises from below, and it's quicker to leave than to come.

```java
box("undo", text("words", "Deleted"), text("again", "Undo"))
```

```css
.undo {
    padding: 9px 14px;
    flex-direction: row;
    gap: 16px;
    border-radius: 4px;
    background: #ffffff;
    box-shadow: 0 4px 14px #00000040;
    opacity: 0;
    translate: 0 40px;
    transition: translate 0.15s ease-in, opacity 0.15s;
}

.undo.on {
    opacity: 1;
    translate: 0 0;
    transition: translate 0.3s ease-out, opacity 0.3s;
}

.undo .again {
    color: #d9601f;
    font-weight: bold;
}
```

</details>

---

## If it looks wrong

| What you see | Why |
|---|---|
| **it plays once and never again** | its class is still there from the last time. Take it off when the animation ends |
| **it flashes at the end** | it goes back to its normal look before your Java removes it. Add `forwards` |
| **it comes in, and everything jumps** | it takes up room from the moment it's added. Lay it over the page with `position: absolute`, or open its height as the banner does |
| **the dark layer is there and nothing can be pressed** | it's only see-through. With `opacity: 0` it still catches every press. Hide it with `display: none` |
| **typing goes nowhere** | the text box got the focus while it was still hidden, and a hidden box can't have it. Ask a moment later, as `signIn` does |

---

## Next

[Guide 4: Menus and tabs](04-menus-and-tabs.md) is about finding your way: movement that says where a thing came from, and where it goes when you close it.
