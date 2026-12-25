---
title: "Control animations from Java: pause, rewind and hear the end"
description: Give a replay of a goal the controls that everybody knows - pause, a bar to drag, slow motion and backwards - with the web's own Web Animations API.
sidebar_position: 10
kind: lesson
---

# Control animations from Java: pause, rewind and hear the end

<!-- remake: python tools/studio/studio.py take css/animations/core/10-control-animations -->

Two to one, in the last minute! Did you see it? No? Then you'd like to see it again. Slower. And you'd like to stop just before the ball goes in.

CSS made this goal, and CSS can play it. But it can't rewind. For that, you need a hand on it:

<p><img src="../../../../images/css/animations/core/10-control-animations/opening.webp" alt="A clip of a football replay seen from above. Leo passes to Priya, who shoots past the keeper, and the word goal springs up. The score changes from 1:1 to 2:1, the clock runs and a line shows how loud the crowd is. The pointer drags the bar under the pitch back, and everything goes back with it, then on to the goal again" width="588"></p>

**Get ready to:**

- get hold of a movement that CSS started
- pause it, and play it on
- let a bar move it, and let it move the bar
- find out when it's over

---

## Where you'd use it

<p><img src="../../../../images/css/animations/core/10-control-animations/uses.webp" alt="A clip of six small players, each with a bar under it: a yoga lesson that goes from pose to pose, a run drawn along a map, a chess game move by move, a paper boat being folded, a slideshow of gardens, and a weather map with rain passing over it" width="866"></p>

---

## An animation is something you can hold

Think of a record player. You don't have to know how the music was made to lift the arm, and put it down somewhere else.

**Everything that moves in your app is an `Animation`,** whether CSS started it or Java did. Java can ask for it, and it has a hand to hold it by. That's its **`currentTime`**: how many milliseconds into it you are. Ours is six seconds long, so it goes from `0` to `6000`:

<p><img src="../../../../images/css/animations/core/10-control-animations/ruler.webp" alt="A ruler from 0 to 6000 with a marker at 2700. Arrows show where three calls would send the marker: currentTime(0) to the start, finish() to the end, and reverse() turns it round where it is" width="866"></p>

This isn't something we made up. It's the **Web Animations API**, and browsers have it, too. The names are the same, so whatever you find about it on the web will help you here. One thing is written another way: on the web, `currentTime` is a value that you set, `run.currentTime = 0`, and here it's a method, `run.currentTime(0)`. When something is only ours, we'll say so.

---

## What you need

- **[Lesson 5: Keyframes: draw a movement that plays by itself](05-keyframes.md), read.** You won't write any CSS, but it helps to know what's being played.
- **A fresh copy of [this lesson's mod](../../../../examples/css/animations/core/10-control-animations/),** open in the game. Copy the whole folder to a new place, such as
  `my-replay`, start the game from there, and open *Replay* from the launcher.
- **`src/main/java/com/example/mymod/ReplayPage.java`,** open in your editor. It's the only file you'll change. Start the game again after each step.

### What's in the mod

The goal plays once, and that's it. Under it are a bar and some buttons, and none of them does anything:

<p><img src="../../../../images/css/animations/core/10-control-animations/start.webp" alt="The Replay window, dark blue. At the top is Lakeside 2:1 Old Town and a clock. Under it is a green football pitch with two red players, L and P, a blue one, K, a ball in the goal, and the word GOAL. Then a line of sound, a bar whose round handle is still at its left end, and three buttons: Pause, Slow and Backwards" width="588"></p>

All of the movement is in `replay.css`: a `@keyframes` for the ball, one for each player, and more for the score, the clock and the crowd. Every one of them is six seconds long.

In `ReplayPage.java`, every button already calls a method. They're near the end of the file, and they're empty: `playOrPause()`, `moveTo(share)` and so on. **You'll fill them in, one at a time.** One is finished: `goes(true)` writes *Pause* on the first button, because the replay is going, and `goes(false)` writes *Play*.

---

## Stop, and go on

### 1. Pause the ball

Let's begin with the ball alone. In its CSS, it says `animation: ball 6s linear both`. So the name of its movement is `ball`, and that's what you ask for:

```java
    private void playOrPause() {
        Animation run = ball.getAnimation("ball");
        if (run.playState() == Animation.PlayState.RUNNING) {
            run.pause();
            goes(false);
        } else {
            run.play();
            goes(true);
        }
    }
```

- **`ball.getAnimation("ball")`** gives you what plays `@keyframes ball` on that element.
- **`playState()`** is what it's doing. There are four answers, and `RUNNING` is one of them.
- **`pause()`** holds it where it is, and **`play()`** lets it go on from there.

**You should see:** press **Pause** in the middle. The ball stops dead. Everybody else runs on without it!

<p><img src="../../../../images/css/animations/core/10-control-animations/step-1.webp" alt="A clip of the replay from its beginning. The pointer presses Pause as the ball leaves Leo. The ball stops in the middle of the pitch, and the players run on without it" width="588"></p>

**If you don't:** if the ball sets off again by itself, the replay was over already. It only takes six seconds, and `play()` starts one that's over from its beginning. Close the window, open it again, and be a little quicker.

*(If you know the web: `getAnimation("ball")` is a shortcut of ours. The web has only `getAnimations()`, which gives you a list. You're about to meet it.)*

---

### 2. Pause everybody

One ball isn't a match. There are eight movements in the scene, and you want them all. Ask the scene for them:

```java
    private void playOrPause() {
        boolean running = ball.getAnimation("ball").playState() == Animation.PlayState.RUNNING;
        for (Animation each : scene.getAnimations(true)) {
            if (running) {
                each.pause();
            } else {
                each.play();
            }
        }
        goes(!running);
    }
```

- **`getAnimations(true)`** is every animation on an element **and everything inside it**. That's what the `true` is for.
- **`for (Animation each : …)`** goes through them, one after another.
- **`running`** is the answer to one question: is the ball moving? They all do the same, so one of them is enough to ask.
- **`!running`** is the opposite. If it was running, it isn't any more.

*(On the web, `getAnimations(true)` is `getAnimations({ subtree: true })`.)*

**You should see:** everything stops: the players, the clock, even the crowd. Another press, and it all goes on.

<p><img src="../../../../images/css/animations/core/10-control-animations/step-2.webp" alt="A clip of the replay. A press on Pause stops the ball, the players, the clock and the sound line together. A press on Play lets them all go on" width="588"></p>

**If you don't:** if only some of them stop, look for the `true`.

You didn't have to know their names, or how many there are. If you add a second ball tomorrow, it'll stop with the others.

---

## The bar

### 3. Let the bar move the goal

When somebody drags the bar, it calls `moveTo` with a number from `0` to `1`: its **share** of the way. You have a share, and you need a time. Halfway along, that's half of `6000`. So what do you multiply?

```java
    private void moveTo(float share) {
        for (Animation each : scene.getAnimations(true)) {
            each.currentTime(share * LENGTH);
        }
    }
```

`LENGTH` is at the top of the file: `6000`. And **`currentTime(…)`** with a number in it moves the animation to that moment.

**You should see:** press **Pause** first, then drag the bar. The goal goes wherever your hand goes. Backwards, too.

<p><img src="../../../../images/css/animations/core/10-control-animations/step-3.webp" alt="A clip of the replay. The pointer drags the handle of the bar to the right and back, and the ball and the players move forwards and backwards with it" width="588"></p>

**If you don't:** if everything's stuck at the start, look for the `* LENGTH`. Without it, you're moving to a time between 0 and 1 *milliseconds*.

It works when the replay's over, too. Drag it back, and there's the goal again.

---

### 4. Let the goal move the bar

It works in one direction only. While the replay plays, the bar just sits there. It should run along. The animation can tell you each time that it has moved, with **`onUpdate`**:

```java
    private void started() {
        ball.getAnimation("ball").onUpdate.connect(now -> {
            if (!dragging) {
                bar.setValue((float) (now.currentTime() / LENGTH));
            }
        });
    }
```

- **`onUpdate.connect(now -> { … })`** runs what's in the brackets once for each frame in which the ball moved. `now` is the animation.
- **`now.currentTime() / LENGTH`** is the sum from step 3, the other way round: from a time to a share. `(float)` is there because the bar wants that kind of number.
- **`if (!dragging)`** is the important one. *If nobody's holding the bar.*

What would happen without that last one? The bar moves the ball, and the ball moves the bar. Two people who both want to steer! So while somebody's holding it, the hand decides. `dragging` is made already: the bar's `onDragging` says when a hand takes it, and when it lets go.

**You should see:** the bar's handle runs along with the replay, all the way to its end.

<p><img src="../../../../images/css/animations/core/10-control-animations/step-4.webp" alt="A clip of the replay. As the ball crosses the pitch, the handle under it runs along the bar, and the bar fills in green behind it" width="588"></p>

**If you don't:** it goes in `started()`. In the constructor, it'd be too early: the ball has no animation until it's on the screen.

*(`onUpdate` is ours. On the web, you'd ask on every frame, with `requestAnimationFrame`.)*

---

### 5. Hold it still

Take the handle in the middle, and **don't move your hand**. The handle stays, but the ball runs on without it! `moveTo` only hears about a hand that moves.

So whoever takes the bar should stop the replay, and whoever lets go should set it going again. But only if it was going. If you'd paused it first, it should stay paused:

```java
    private void hold(boolean held) {
        if (held) {
            wasRunning = ball.getAnimation("ball").playState() == Animation.PlayState.RUNNING;
        }
        boolean goesOn = !held && wasRunning && bar.getValue() < 1;
        for (Animation each : scene.getAnimations(true)) {
            if (held) {
                each.pause();
            } else if (goesOn) {
                each.play();
            }
        }
        goes(goesOn);
    }
```

- **`held`** is `true` when a hand takes the bar, and `false` when it lets go. The same `onDragging` calls this.
- **`wasRunning`** remembers how things were when the hand came. It's at the top of the file already.
- **`goesOn`** is three things at once: they've let go, it was running, and the bar isn't at its right end. Only then does it go on. At the end, there's nothing left to play, and `play()` would start again from the beginning.

**You should see:** take the handle, and the whole match freezes. Stop just before the ball goes in, for as long as you like. Let go, and it goes in.

<p><img src="../../../../images/css/animations/core/10-control-animations/step-5.webp" alt="A clip of the replay. The pointer takes the handle as the ball crosses the pitch, and holds it still. The players, the clock and the ball all stand still. It pulls the handle back a little, waits, and lets go, and everything runs on from there" width="588"></p>

**If you don't:** if it doesn't go on when you let go, was it paused before you took it?

**That's a real player.** What's left are the extras, and each one's a line or two.

---

## Faster, slower, backwards

### 6. Slow it down

`slowOrNot()` changes the button's words already. Give it a loop, too, at the end of the method:

```java
        for (Animation each : scene.getAnimations(true)) {
            each.updatePlaybackRate(each.playbackRate() * (isSlow ? 0.25 : 4));
        }
```

The **playback rate** is how fast it goes. `1` is normal, `2` is twice as fast, and `0.25` is a quarter.

- **`isSlow ? 0.25 : 4`** is a short way to write *if it's slow now, `0.25`, and if it isn't, `4`*.
- **`each.playbackRate() * …`** takes the speed it has, and makes it that many times as fast. A quarter of `1` is `0.25`. Press again, and four times `0.25` is `1`.

**You should see:** slow motion, from exactly where it was.

<p><img src="../../../../images/css/animations/core/10-control-animations/step-6.webp" alt="A clip of the replay. The pointer presses Slow just before the shot, and the ball drifts towards the goal at a quarter of its speed, past the keeper" width="588"></p>

**If you don't:** the loop goes inside the method's last bracket.

Compare that with changing `6s` to `24s` in the CSS. That would work out everything again, and the ball would jump. An animation's rate only changes how fast it goes *from here*.

---

### 7. Run it backwards

You could guess this one. Write it before you look:

```java
    private void turnRound() {
        for (Animation each : scene.getAnimations(true)) {
            each.reverse();
        }
        goes(true);
    }
```

Why `goes(true)`? **`reverse()` always sets it going,** even if it was paused.

**You should see:** the ball comes out of the goal, and everybody runs backwards. Press again, and it turns round.

<p><img src="../../../../images/css/animations/core/10-control-animations/step-7.webp" alt="A clip of the replay. The ball goes in. The pointer presses Backwards, and the ball comes out of the goal and back along its way, with the players running backwards" width="588"></p>

**Try it at the very start, too.** There's nothing before the start to run back to, so it jumps to the goal, and runs back from there. The web does the same.

And press **Slow** while it runs backwards. It turns out that a backwards speed is a number below zero: `-1`. A quarter of that is `-0.25`, so it's slow, and still backwards. That's why step 6 multiplies.

**If you don't:** if the first button says *Play* while everything moves, look for `goes(true)`.

---

## Hear the end

### 8. Offer to show it again

There's another button, **Watch again**, which is hidden. It should come when the replay's over. The animation tells you that as well. Add this to `started()`, below what's in there:

```java
        ball.getAnimation("ball").onFinish.connect(done -> {
            goes(false);
            again.addClass("shown");
        });
```

The class `shown` is in the stylesheet already. And `goes` hides the button again as soon as anything happens.

When it's pressed? Back to `0`, forwards, and play:

```java
    private void watchAgain() {
        for (Animation each : scene.getAnimations(true)) {
            each.playbackRate(isSlow ? 0.25 : 1);
            each.currentTime(0);
            each.play();
        }
        goes(true);
    }
```

Why the `playbackRate`? Somebody may have watched it backwards. Then it still runs at `-1`, and you'd get it backwards again. If they like it slow, it stays slow.

**You should see:** the button comes when the goal's over. Press it, and it all starts again.

<p><img src="../../../../images/css/animations/core/10-control-animations/step-8.webp" alt="A clip of the end of the replay. The word goal fades, and a yellow button, Watch again, appears beside the others. The pointer presses it, it goes, and the replay starts from the beginning" width="588"></p>

**If you don't:** if it never comes, the line has to be in `started()`, and inside its brackets.

*(On the web, that's the `finish` event, or `onfinish`.)*

---

## The four things it can be doing

You've met them all now. It's good to know them by name, because `playState()` answers with one of them:

<p><img src="../../../../images/css/animations/core/10-control-animations/states.webp" alt="Four small pitches. IDLE: no ball yet, it hasn't started or was cancelled. RUNNING: the ball is on its way, with a line behind it. PAUSED: the ball stands still halfway, with a pause sign. FINISHED: the ball is in the goal" width="866"></p>

`IDLE` is the odd one. It's an animation that isn't doing anything: it hasn't been started, or it was taken off with `cancel()`.

---

## Other ways to hear the end

`onFinish` is for an animation that you hold. You often don't need to. Here are the others, and when you'd pick them:

| Use | When |
|---|---|
| `element.onAnimation` | you don't care which object it is. *Something on this element ended.* [Lesson 6](06-timing.md#9-take-the-class-off-when-its-over) did it like that |
| `element.onTransition` | the same, for a transition |
| `animation.finished()` | you have to wait for several, and go on when the last is done |
| `element.playState("shaking", …)` | you want to play something once, and do something after. It puts a state on the element, waits until whatever that started is over, and then runs your code. It's ours, and it only shares its name with the `playState()` you know |

Here's the last one, for a wrong password. The CSS has a rule for `.password:state(shaking)`:

```java
password.playState("shaking", () -> password.setText(""));
```

---

## A note that leaves by itself

Open *Reminder* from the launcher, and press the button. The yellow line is the note's time. **Rest your pointer on the note,** and its time stands still:

<p><img src="../../../../images/css/animations/core/10-control-animations/reminder.webp" alt="A clip of a dark note that says: choir at seven, bring the blue folder. A yellow line along its bottom gets shorter. The pointer rests on the note, and the line stops. The pointer leaves, the line runs out, and the note goes" width="420"></p>

It's nearly all CSS. The line runs down, and `:hover` pauses it:

```css
.line {
    transform-origin: left;
    animation: run-down 4s linear forwards;
}

.note:hover .line {
    animation-play-state: paused;
}

.note:state(exiting) .line {
    animation: none;
    opacity: 0;
}
```

And one bit of Java: when the line's animation has ended, the note goes.

```java
        line.onAnimation.connect(event -> {
            if (event.phase() == AnimationPhase.END) {
                note.removeSelf();
            }
        });
```

Why the last rule in the CSS? A note that leaves [waits](04-appear-and-leave.md#3-ask-it-to-wait) for everything on it that still moves. If somebody took the note away early, it'd wait for its own line, for up to four seconds.

---

## Try it yourself

**Add two buttons: a second back, and a second on.** Every player has them.

You need a `Button` for each, and they go in the row with the others. When one's pressed, ask an animation where it is, with `currentTime()`, and move it from there. What if somebody presses *back* in the first second? `Math.max(0, …)` keeps a number from going below `0`.

<details>
<summary>Show the answer</summary>

Two buttons, at the top with the others:

```java
    private final Button earlier = new Button("- 1 s");
    private final Button later = new Button("+ 1 s");
```

In the constructor, put them in the row, and say what they do:

```java
        append(scene, bar, box("buttons", play, earlier, later, slow, back, again));

        earlier.onPressed.connect(() -> skip(-1000));
        later.onPressed.connect(() -> skip(1000));
```

And one method for both:

```java
    private void skip(int milliseconds) {
        for (Animation each : scene.getAnimations(true)) {
            each.currentTime(Math.max(0, each.currentTime() + milliseconds));
        }
        goes(ball.getAnimation("ball").playState() == Animation.PlayState.RUNNING);
    }
```

Why the last line? If the replay was over, a second back sets it going again, and the first button has to know.

At the other end, there's nothing to do. If you go past `6000`, it's finished.

</details>

---

## The finished files

This is the file you changed. The rest are the same as in the mod you started with. You can also open them all in [the finished
mod](../../../../examples/css/animations/core/10-control-animations-finished/).

<details>
<summary><code>src/main/java/com/example/mymod/ReplayPage.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.text.UIText;

public final class ReplayPage extends UIElement {

    /** How long the replay is, in milliseconds. */
    private static final float LENGTH = 6000;

    private final UIElement ball = box("ball");
    /** The whole scene: the pitch with everybody on it, the score, the clock and the crowd. */
    private final UIElement scene = box("scene",
            box("board", new UIText("Lakeside"), box("score"), new UIText("Old Town"), box("clock")),
            box("pitch", box("player leo", new UIText("L")), box("player priya", new UIText("P")),
                    box("player keeper", new UIText("K")), ball, box("goal", new UIText("GOAL!"))),
            box("crowd", box("loud")));

    private final Slider bar = new Slider();
    private final Button play = new Button("Pause");
    private final Button slow = new Button("Slow");
    private final Button back = new Button("Backwards");
    private final Button again = new Button("Watch again");

    /** While somebody holds the bar. */
    private boolean dragging;
    /** Whether it was playing when they took the bar. */
    private boolean wasRunning;
    private boolean isSlow;
    private boolean begun;

    public ReplayPage() {
        addClass("page");
        again.addClass("again");
        append(scene, bar, box("buttons", play, slow, back, again));

        play.onPressed.connect(() -> playOrPause());
        slow.onPressed.connect(() -> slowOrNot());
        back.onPressed.connect(() -> turnRound());
        again.onPressed.connect(() -> watchAgain());

        bar.onDragging.connect(held -> {
            dragging = held;
            hold(held);
        });
        bar.attachListener(share -> {
            if (dragging) {
                moveTo(share);
            }
        });

        // The first time that the ball sets off
        ball.onAnimation.connect(event -> {
            if (!begun) {
                begun = true;
                started();
            }
        });
    }

    /** Play and Pause are the same button. */
    private void playOrPause() {
        boolean running = ball.getAnimation("ball").playState() == Animation.PlayState.RUNNING;
        for (Animation each : scene.getAnimations(true)) {
            if (running) {
                each.pause();
            } else {
                each.play();
            }
        }
        goes(!running);
    }

    /** Somebody dragged the bar: 0 is its left end, and 1 is its right end. */
    private void moveTo(float share) {
        for (Animation each : scene.getAnimations(true)) {
            each.currentTime(share * LENGTH);
        }
    }

    /** Somebody took the bar, or let it go. */
    private void hold(boolean held) {
        if (held) {
            wasRunning = ball.getAnimation("ball").playState() == Animation.PlayState.RUNNING;
        }
        boolean goesOn = !held && wasRunning && bar.getValue() < 1;
        for (Animation each : scene.getAnimations(true)) {
            if (held) {
                each.pause();
            } else if (goesOn) {
                each.play();
            }
        }
        goes(goesOn);
    }

    /** The replay has begun, so there's an animation to listen to. */
    private void started() {
        ball.getAnimation("ball").onUpdate.connect(now -> {
            if (!dragging) {
                bar.setValue((float) (now.currentTime() / LENGTH));
            }
        });
        ball.getAnimation("ball").onFinish.connect(done -> {
            goes(false);
            again.addClass("shown");
        });
    }

    private void slowOrNot() {
        isSlow = !isSlow;
        slow.setText(isSlow ? "Normal speed" : "Slow");
        for (Animation each : scene.getAnimations(true)) {
            each.updatePlaybackRate(each.playbackRate() * (isSlow ? 0.25 : 4));
        }
    }

    private void turnRound() {
        for (Animation each : scene.getAnimations(true)) {
            each.reverse();
        }
        goes(true);
    }

    private void watchAgain() {
        for (Animation each : scene.getAnimations(true)) {
            each.playbackRate(isSlow ? 0.25 : 1);
            each.currentTime(0);
            each.play();
        }
        goes(true);
    }

    /** What the buttons say, now that the replay goes on or stands still. */
    private void goes(boolean on) {
        play.setText(on ? "Pause" : "Play");
        again.removeClass("shown");
    }

    /** An element with these classes, with a space between them. */
    private static UIElement box(String names, UIElement... inside) {
        UIElement box = new UIElement();
        for (String name : names.split(" ")) {
            box.addClass(name);
        }
        box.append(inside);
        return box;
    }
}
```

</details>

The stylesheet is just as you got it:

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/replay.css</code></summary>

```css
/* A replay. The movement is finished: six seconds, once */

.page {
    width: 100%;
    height: 100%;
    padding: 18px 24px;
    gap: 14px;
    background: #141a28;
    color: #ffffff;
}

.page * {
    font-size: 16px;
}

.scene {
    gap: 12px;
}

.board {
    flex-direction: row;
    align-items: center;
    justify-content: center;
    gap: 14px;
    height: 40px;
}

.board text {
    font-size: 19px;
    font-weight: bold;
}

.score, .clock {
    flex-direction: row;
    padding: 5px 12px;
    border-radius: 8px;
    background: #ffd257;
}

.score::before {
    color: #141a28;
    font-size: 19px;
    font-weight: bold;
    content: "1 : 1";
    animation: score 6s step-end both;
}

@keyframes score {
    72% {
        content: "2 : 1";
    }
    to {
        content: "2 : 1";
    }
}

@property --second {
    syntax: "<integer>";
    inherits: false;
    initial-value: 10;
}

.clock {
    position: absolute;
    right: 0;
    top: 3px;
    background: #2a3347;
}

.clock::before {
    font-size: 17px;
    counter-reset: second var(--second);
    content: "88:" counter(second);
    animation: clock 6s linear both;
}

@keyframes clock {
    to {
        --second: 22;
    }
}

.pitch {
    width: 540px;
    height: 300px;
    border-radius: 12px;
    background: url("mymod:textures/gui/pitch.svg");
    overflow: hidden;
}

.player, .ball {
    position: absolute;
    left: 0;
    top: 0;
}

.player {
    width: 34px;
    height: 34px;
    align-items: center;
    justify-content: center;
    border: 2px solid #ffffff;
    border-radius: 17px;
    background: #d6334f;
}

.player text {
    font-size: 15px;
    font-weight: bold;
}

.ball {
    width: 14px;
    height: 14px;
    border-radius: 7px;
    background: #ffffff;
    box-shadow: 0 2px 4px #00000088;
    animation: ball 6s linear both;
}

@keyframes ball {
    0% { translate: 82px 226px; }
    30% { translate: 222px 190px; animation-timing-function: ease-out; }
    45% { translate: 356px 104px; }
    60% { translate: 412px 128px; animation-timing-function: ease-out; }
    72%, 100% { translate: 522px 128px; }
}

.leo {
    animation: leo 6s linear both;
}

@keyframes leo {
    0% { translate: 50px 214px; }
    30% { translate: 190px 178px; }
    60% { translate: 300px 200px; }
    80%, 100% { translate: 380px 216px; }
}

.priya {
    animation: priya 6s linear both;
}

@keyframes priya {
    0% { translate: 210px 40px; }
    45% { translate: 324px 88px; }
    60% { translate: 380px 114px; }
    72% { translate: 398px 122px; }
    90%, 100% { translate: 474px 32px; }
}

.keeper {
    background: #2d6fd0;
    animation: keeper 6s linear both;
}

@keyframes keeper {
    0%, 30% { translate: 474px 134px; }
    60% { translate: 470px 142px; animation-timing-function: ease-out; }
    72%, 100% { translate: 482px 178px; }
}

.goal {
    position: absolute;
    left: 0;
    top: 104px;
    width: 100%;
    align-items: center;
    animation: goal 6s linear both;
}

.goal text {
    font-size: 76px;
    font-weight: bold;
}

@keyframes goal {
    0%, 72% { opacity: 0; scale: 0.4; animation-timing-function: spring(0.4); }
    82%, 92% { opacity: 1; scale: 1; }
    100% { opacity: 0; scale: 1.2; }
}

.crowd {
    width: 540px;
    height: 40px;
    background: url("mymod:textures/gui/noise.svg");
}

.loud {
    height: 40px;
    background: url("mymod:textures/gui/noise-loud.svg") left / 540px 40px no-repeat;
    animation: loud 6s linear both;
}

@keyframes loud {
    from {
        width: 0;
    }
    to {
        width: 540px;
    }
}

.page slider {
    width: 540px;
    height: 24px;
    padding: 0;
}

.buttons {
    flex-direction: row;
    gap: 10px;
}

.buttons button {
    height: 34px;
    padding: 0 16px;
    border: none;
    border-radius: 17px;
    background: #2a3347;
    color: #ffffff;
}

.buttons .again {
    display: none;
    background: #ffd257;
    color: #141a28;
}

.buttons .again.shown {
    display: flex;
}
```

</details>

---

## You can now

- get hold of anything that moves, and stop it
- steer a whole scene from one bar
- change its speed without a jump, and turn it round
- do something when it's over

---

## Next

CSS wrote this goal long before anybody pressed a button. But what if only Java knows where something should go, such as from the chest you clicked to the backpack in the corner? [Lesson 11: Make animations in Java: animate(), for when only Java knows where](11-make-animations.md) writes the keyframes while the app runs.

**Use it today:** the summer fair in [the big reveals guide](../guides/10-big-reveals.md#a-wheel-that-slows-down) skips its spinning wheel with one line of this: `turning.getAnimations(true).forEach(Animation::finish);`.
