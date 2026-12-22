---
title: Control animations from Java
description: Hold, restart, seek and reverse the animations your CSS plays, and make animations in Java when the values only your code knows.
sidebar_position: 16
kind: task
---

# Control animations from Java

<!-- remake: python tools/studio/studio.py take css/reference/motion/animations-from-java -->

<img src="../../../../images/css/reference/motion/animations-from-java/lobby.webp" alt="A clip of a small dark window. A yellow and grey ring spins beside the words Finding a game. The pointer presses Pause, and the ring stops where it is; the button now says Play. It presses Play, and the ring spins on from there. Then it presses Someone joins, and 7 of 10 players becomes 8 of 10 players, flashing yellow and fading back to grey" width="520">

Your CSS can make an element move on its own: a ring that spins, a glow that breathes, a notification that slides in. **Java
can reach each of those movements while it plays**, and hold it, start it again, move it to any moment, or run it backwards.
Java can also make a movement of its own, with no CSS at all.

Use this when a movement has to follow your game rather than a clock: a loading ring that stops while a dialog asks
something, a bar that shows how far a download has got, a count that flashes when a new number comes from the server. If the
movement only has to play when something happens, a class is often all you need, and
[Animations: make elements move on their own](../../core/18-animations.md#make-it-answer-a-press) shows that way first.

Every movement on an element is an **`Animation`**: the ones its `@keyframes` play, the ones its transitions make, and the
ones you make in Java. They're the web's `Animation` objects, with times in milliseconds as there.

---

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../../CGUI_SETUP.md#one-version) if you haven't yet.
  You only need the *One version* section.
- **CSS animations.** You'll write one `@keyframes` and one `animation`. If those are new,
  [Animations](animations.md) explains them.

---

## The whole example

This makes a small *Lobby* window, the kind a game shows while it looks for a match. A ring spins while it looks, a
**Pause** button holds the ring, and **Someone joins** counts a new player.

Put the styles in `src/main/resources/assets/lobby/ui/styles/lobby.css`:

```css
.lobby-page {
    width: 100%; height: 100%;
    align-items: center; justify-content: center; gap: 18px;
    background: #101012;
}

.searching {
    flex-direction: row; align-items: center; gap: 12px;
}

.searching text {
    color: white;
    font-size: 20px; font-weight: bold;
}

.spinner {
    width: 28px; height: 28px;
    border: 4px solid #3a3a42; border-top-color: #ffd60a; border-radius: 14px;
    animation: spin 1s linear infinite;
}

.count {
    color: #d6d6dc;
    font-size: 18px;
}

.buttons {
    flex-direction: row; gap: 10px;
}

@keyframes spin {
    to {
        transform: rotate(360deg);
    }
}
```

Put the page in `src/main/java/com/example/lobby/LobbyPage.java`:

```java
package com.example.lobby;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

import java.util.Arrays;

public final class LobbyPage extends UIElement {

    private int players = 7;

    public LobbyPage() {
        addClass("lobby-page");

        UIElement spinner = new UIElement();
        spinner.addClass("spinner");
        UIElement searching = new UIElement();
        searching.addClass("searching");
        searching.append(spinner, new UIText("Finding a game"));

        UIText count = new UIText(players + " of 10 players");
        count.addClass("count");

        Button hold = new Button("Pause");
        Button join = new Button("Someone joins");
        UIElement buttons = new UIElement();
        buttons.addClass("buttons");
        buttons.append(hold, join);

        append(searching, count, buttons);

        // Pause holds the ring's animation where it is, and Play runs it on from there
        hold.onPressed.connect(() -> {
            for (Animation spin : spinner.getAnimations()) {
                if (spin.playState() == Animation.PlayState.PAUSED) {
                    spin.play();
                    hold.setText("Pause");
                } else {
                    spin.pause();
                    hold.setText("Play");
                }
            }
        });

        // A new count, and an animation made in Java that flashes it yellow
        join.onPressed.connect(() -> {
            if (players == 10) {
                return;
            }
            players++;
            count.setText(players + " of 10 players");
            count.animate(
                    Arrays.asList(Keyframe.at(0).set("color", "#ffd60a"), Keyframe.at(1).set("color", "#d6d6dc")),
                    EffectTiming.of(900));
        });
    }
}
```

Put the app in `src/main/java/com/example/lobby/Lobby.java`:

```java
package com.example.lobby;

import com.crystalgui.application.ApplicationKind;

public final class Lobby {

    public static final ApplicationKind APP = ApplicationKind.define("lobby:lobby")
            .title("Lobby")
            .window(w -> w.size(480, 400))
            .sheet("lobby:lobby")        // assets/lobby/ui/styles/lobby.css
            .routes(r -> r.page("main", app -> new LobbyPage()))
            .start("main")
            .build();

    private Lobby() {
    }
}
```

List the app in `src/main/java/com/example/lobby/LobbyPlugin.java`:

```java
package com.example.lobby;

import com.crystalgui.CrystalGuiPlugin;

public final class LobbyPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(Lobby.APP);
    }
}
```

Add this line to `src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`, so CrystalGUI can find
`LobbyPlugin`. If your mod doesn't have that file yet, make it. If it does, keep the lines that are already in it:

```text
com.example.lobby.LobbyPlugin
```

Start the game and open a world. Press **left Alt** to show CrystalGUI's desktop, press **Start** on CrystalGUI's taskbar,
and choose **Lobby**.

**You should see:** a dark window with a ring spinning beside *Finding a game*, the words *7 of 10 players*, and two buttons.
Press **Pause**, and the ring stops exactly where it is, and the button says **Play**. Press **Play**, and it spins on from
there. Press **Someone joins**, and the count goes up by one, flashing yellow and fading back to grey in about a second. At
*10 of 10 players*, the button does nothing more.

**If you don't:**

- **There's no ring, and the words aren't in the middle of the window:** CrystalGUI hasn't used your CSS. Look in the game's log for
  `StyleSheetRegistry: no stylesheet found for 'lobby:lobby'`, and check the CSS file's folders and name.
- **Pause does nothing:** check that the loop asks `spinner.getAnimations()`. The ring's animation is on the spinner, so it
  isn't in any other element's list.
- **The app isn't in the launcher:** check the file in `META-INF/services`. Its name and the line in it have to match the
  ones above exactly. Then restart the game.

---

## How it works

### Every movement is an Animation, and an element lists its own

```java
            for (Animation spin : spinner.getAnimations()) {
```

`getAnimations()` gives the animations on that element, as a list. The spinner's has one: the `spin` that its CSS plays. The
list has, in order:

1. the transitions running on it, by the name of the property each one changes;
2. its CSS animations, in the order `animation-name` lists them;
3. the animations Java made with `animate()`.

`getAnimations(true)` adds the animations of every element inside it, and the document's `getAnimations()` lists every
animation in the app. An animation that's over and shows nothing isn't in the list.

To tell them apart, each one says where it came from:

| Ask | It says |
|---|---|
| `origin()` | `CSS_ANIMATION`, `CSS_TRANSITION` or `SCRIPT`, for one made in Java |
| `animationName()` | the name after `@keyframes`, for a CSS animation. `null` for the others |
| `transitionProperty()` | the property a transition changes, such as `opacity`. `null` for the others |

### Pause and play hold it and run it on

```java
                if (spin.playState() == Animation.PlayState.PAUSED) {
                    spin.play();
```

`pause()` holds the animation where it is, and `play()` runs it on from there. `playState()` says which it's doing. The page
has nothing to undo: what the ring shows while it's held is the moment it stopped at.

The app draws its window again many times a second, and each picture it draws is a **frame**. A `play()` or a `pause()` takes
hold at the next one, which [A play or a pause takes hold at the next frame](#a-play-or-a-pause-takes-hold-at-the-next-frame)
explains below.

These are everything Java can do to an animation while it plays:

| Call | What it does |
|---|---|
| `play()` | runs it from where it is, from the next frame. If it was over, from its start. If it was cancelled, from its start, back on the element |
| `pause()` | holds it where it is at the next frame |
| `currentTime()` | where it is, in milliseconds since it started, its delay included. `null` if it has never played, or once it's cancelled |
| `currentTime(ms)` | moves it to that moment. A held animation stays held there, and a running one runs on from there |
| `startTime()` | the moment it started, in milliseconds of the app's clock. `null` while it's held, or waiting for its first frame |
| `startTime(ms)` | runs it as if it had started at that moment. `startTime(null)` holds it where it is |
| `playbackRate(rate)` | how fast it runs: `2` is twice as fast, and a negative number runs it backwards. `0` throws: use `pause()` |
| `updatePlaybackRate(rate)` | the same, from the next frame. Until then `playbackRate()` still gives the old rate |
| `reverse()` | runs it the other way, from where it is |
| `finish()` | moves it to its end, or its start if it runs backwards. One that repeats for ever has no end, and throws `IllegalStateException` |
| `cancel()` | takes it off the element, and nothing it showed stays |
| `playState()` | `RUNNING`, `PAUSED`, `FINISHED`, or `IDLE` once it's cancelled |
| `overallProgress()` | how far through it is, from `0` to `1`, or `null` if it repeats for ever |
| `pending()` | `true` while a `play()`, `pause()` or `updatePlaybackRate()` waits for the next frame |
| `ready()` | a `CompletionStage<Animation>` that completes once nothing is pending |

**A CSS animation you control stays as you left it,** for as long as the CSS asks for it:

- **After `play()` or `pause()`,** a change to [animation-play-state](animations.md#animation-play-state) doesn't move it
  again.
- **After `cancel()`,** it stays off while its rule still names it. Call `play()`, or take its name out of the rule and put
  it back.
- **A transition you touch** keeps its own clock from then on. Run back to its start, it shows where it began until you
  `play()` or `cancel()` it.

### A play or a pause takes hold at the next frame

`play()` and `pause()` return at once, but the animation only starts or stops with the next frame, as on the web. That way an animation you start while a page is being built starts when the page first shows, not partway through.

While it waits, `pending()` is `true`. A playing animation shows its first moment and its `startTime()` is `null`. A
pausing one runs on until that frame. `ready()` completes when the frame comes.

`ready()` is how you line two animations up. Here, `ring` and `glow` are two animations of the same length, on two elements,
started together. The glow waits until the ring has started, then starts at the same moment, so they pulse in step:

```java
        ring.ready().thenRun(() -> glow.startTime(ring.startTime()));
```

`startTime(ms)` runs an animation as if it had started at that moment, so two with the same start show the same moment from
then on. It also stops waiting: whatever was pending happens at once.

### Hearing when it's over

The whole example never waits for an end, because the ring never ends. An animation that does end tells you three ways. Here,
`fade` is an `Animation`, `note` the element it fades and `next` another `Animation`:

```java
        fade.onFinish.connect(a -> note.removeSelf());       // each time it reaches its end
        fade.onCancel.connect(a -> note.removeSelf());       // when it's cancelled instead
        fade.finished().thenAccept(a -> next.play());        // once, as a CompletionStage<Animation>
```

- **`onFinish`** fires each time it reaches its end, or its start if it runs backwards.
- **`finished()`** completes when it finishes. If it plays again, there's a new one to wait for. A cancel fails it.
- **`onRemove`** fires when it's replaced (see below).

If all you want is for an element to leave once it has faded out, you don't have to listen for the end yourself:
[Let an element finish leaving](#let-an-element-finish-leaving) does it with one call.

The `START`, `ITERATION` and `END` of a CSS animation also reach the element's `onAnimation`, which
[Hear about an animation from Java](animations.md#hear-about-an-animation-from-java) explains.

### animate() makes an animation in Java

```java
            count.animate(
                    Arrays.asList(Keyframe.at(0).set("color", "#ffd60a"), Keyframe.at(1).set("color", "#d6d6dc")),
                    EffectTiming.of(900));
```

This is the same as a `@keyframes` with two moments, `0%` and `100%`, played for `900` milliseconds, but written in Java. The
new count only exists once a player has joined, so the movement belongs with the code that changes it.

<img src="../../../../images/css/reference/motion/animations-from-java/someone-joins.webp" alt="A clip of a small dark window. The pointer presses Someone joins, and the words 7 of 10 players become 8 of 10 players, flashing bright yellow, then fading back to grey" width="520">

- **It starts with the next frame,** like a `play()`, and returns its `Animation` at once, so everything above works on it
  too.
- **The element has to be in a document,** on screen in an app. Before then, `animate()` throws `IllegalStateException`.
  In a press, as here, it always is. While a page is being made, wait for its `onConnected`.
- **It plays after the element's CSS animations,** so if both change one property, this one wins.
- **It leaves nothing behind** when it ends, unless you ask for a fill. Each press makes a new one, which is gone when it's
  done, so there's nothing to clean up.

A **`Keyframe`** is one moment and the values at it:

| Call | What it does |
|---|---|
| `Keyframe.at(0.5)` | a moment halfway through. `0` is the start and `1` the end |
| `Keyframe.of()` | a moment with no place given: it's spread evenly between its neighbours, as in `@keyframes` |
| `.set("transform", "scale(1.2)")` | a property and its value, as you'd write them in CSS. A shorthand works too |
| `.easing(CgEasings.LINEAR)` | the timing function from this moment to the next |
| `.composite(Composite.ADD)` | how its value joins the element's own, as [animation-composition](animations.md#animation-composition) does |

The first moment is at `0` and the last at `1` unless you give them places, and the places can't go down. A property that a
moment leaves out takes the element's own value. A name or a value that isn't CSS throws `IllegalArgumentException`.

**`Keyframe.indexed()` writes them a property at a time** instead, as a list of values for each property:

```java
        List<Keyframe> pop = Keyframe.indexed()
                .values("opacity", "1", "1", "0")
                .values("transform", "translateY(0px)", "translateY(-18px)")
                .build();
```

Each property's values are spread evenly from the start to the end. Here the opacity's three are at `0`, `0.5` and `1`, and
the transform's two at `0` and `1`. Values that land at the same place share a moment, so `pop` has three: both properties at
`0`, the opacity alone at `0.5`, and both again at `1`. A property with one value has it at the end.

| Call | What it does |
|---|---|
| `.values("left", "10px", "20px")` | one property's values, as you'd write them in CSS |
| `.offsets(0.0, null, 0.8)` | places for the moments, in order. `null`, or one left out, is spread evenly |
| `.easings(CgEasings.EASE_IN, CgEasings.EASE_OUT)` | each moment's timing function, in order. Too few start again from the first |
| `.composites(Composite.ADD)` | each moment's [animation-composition](animations.md#animation-composition), repeated the same way |

**`EffectTiming`** is how it plays. Each call gives a changed copy, so you can chain them: `EffectTiming.of(900).delay(200)`.

| Call | What it does | When you don't say |
|---|---|---|
| `EffectTiming.of(ms)` | one play takes `ms` milliseconds | |
| `delay(ms)` | waits that long first. A negative one starts partway through | `0` |
| `endDelay(ms)` | it still counts as playing for that long after it ends, as [animation-delay-end](animations.md#animation-delay-end) does | `0` |
| `iterations(n)` | plays it `n` times. `Double.POSITIVE_INFINITY` repeats it for ever | `1` |
| `iterationStart(n)` | starts `n` plays in: `0.5` starts halfway through the first | `0` |
| `direction(d)` | `NORMAL`, `REVERSE`, `ALTERNATE` or `ALTERNATE_REVERSE` | `NORMAL` |
| `fill(f)` | `NONE`, `FORWARDS`, `BACKWARDS` or `BOTH`, as [animation-fill-mode](animations.md#animation-fill-mode) | `AUTO`, which works as `NONE` |
| `easing(e)` | the timing function of the whole play, not one moment's | `CgEasings.LINEAR` |

`animation.effect()` is what it plays. `effect().updateTiming(...)` and `effect().keyframes(...)` change it while it plays,
and `effect().computedTiming()` says where it has got to. Changing a CSS animation's effect this way keeps your change: the
CSS no longer sets that part. New keyframes on a transition's effect make it play them instead of its two values. It's still a
transition: its `transitionProperty()` and its events stay.

**An animation can be made first and played later.** `animate()` makes one and plays it. `new Animation(effect, timeline)`
only makes it, and it's idle, with nothing to show, until you `play()` it:

```java
        Animation flash = new Animation(
                new KeyframeEffect(count, Arrays.asList(Keyframe.at(0).set("color", "#ffd60a")), EffectTiming.of(900)),
                AnimationTimeline.AUTO);
        flash.play();
```

`AnimationTimeline.AUTO` is the app's own clock, which `animate()` uses too. While it plays, `flash.effect(...)` gives it
another `KeyframeEffect` to play from the moment it's at, which can be on another element, and `flash.timeline(...)` moves it
to another timeline, such as a [ScrollTimeline](#follow-scrolling).

### Keep what it did after it's gone

An animation with a fill holds its last moment after it ends. Once a later animation holds every property it changes, the
older one is **replaced**: it's taken off the element, `replaceState()` becomes `REMOVED`, and `onRemove` fires. What it
held goes too. Two calls keep it:

| Call | What it does |
|---|---|
| `commitStyles()` | writes what it shows now into the element's own style, so it stays after the animation is gone |
| `persist()` | keeps the animation itself, though a later one would replace it. `replaceState()` is then `PERSISTED` |

---

## Variations

Each variation adds to the *Lobby* app, and shows only what changes. In `LobbyPage.java`, each one replaces the line
`append(searching, count, buttons);`, and its CSS goes at the end of `lobby.css`.

### Run it backwards from where it is

A transition turns round by itself: change the class back halfway, and it glides back from where it got to. An animation with
`@keyframes` doesn't. `reverse()` turns it round from where it is.

This adds a list of games that unfolds under the buttons, with a little bounce:

```css
.details {
    width: 300px;
    gap: 6px;
    padding: 12px;
    border-radius: 10px; background: #1d1d22;
    transform-origin: top center; animation: unfold 0.6s ease-out both paused;
}

.details text {
    color: #d6d6dc;
    font-size: 15px;
}

@keyframes unfold {
    from {
        transform: scaleY(0);
        opacity: 0;
    }

    70% {
        transform: scaleY(1.08);
    }

    to {
        transform: scaleY(1);
        opacity: 1;
    }
}
```

`paused` holds it at its start, so the list is folded away until a press plays it.

```java
        Button more = new Button("Details");
        buttons.append(more);

        UIElement details = new UIElement();
        details.addClass("details");
        details.append(new UIText("Moon Gate: hide and seek"), new UIText("Riverside: build battle"),
                new UIText("Cherry Grove: parkour"));

        append(searching, count, buttons, details);

        // Details unfolds the list, and each press after that turns it round, from wherever it is
        more.onPressed.connect(() -> {
            for (Animation unfold : details.getAnimations()) {
                if (unfold.playState() == Animation.PlayState.PAUSED) {
                    unfold.play();
                } else {
                    unfold.reverse();
                }
            }
        });
```

<img src="../../../../images/css/reference/motion/animations-from-java/reverse.webp" alt="A clip of the Lobby window with a Details button. The pointer presses Details, and a list of three games unfolds downwards under the buttons, stretching a little past its size and settling. It presses again, and the list folds away. It presses a third time, and while the list is still unfolding it presses again, and the list folds back up from where it had got to" width="520">

The first press finds it held at its start, and plays it. Every press after that reverses it, so it folds, unfolds and folds
again, and a press partway through turns it round on the spot.

### Move it to any moment

`currentTime(ms)` moves an animation to any moment. Hold it there, and you can pick any point of its `@keyframes`, with a
slider for example. Here, a slider previews the sky at any time of day:

```css
.sky {
    width: 300px; height: 70px;
    border-radius: 10px;
    animation: day 1000ms linear both paused;
}

.time {
    width: 300px;
}

@keyframes day {
    from {
        background-color: #1b2340;
    }

    50% {
        background-color: #79b8f2;
    }

    to {
        background-color: #f08a4b;
    }
}
```

```java
        UIElement sky = new UIElement();
        sky.addClass("sky");
        Slider time = new Slider();
        time.addClass("time");
        time.setRange(0, 1);

        append(searching, count, buttons, sky, time);

        // The slider picks a moment of the day, and the held animation shows it
        time.onValueChanged.connect(value -> {
            for (Animation day : sky.getAnimations()) {
                day.currentTime(value * 1000);
            }
        });
```

Add `import com.crystalgui.widget.control.Slider;` with the other `import` lines.

<img src="../../../../images/css/reference/motion/animations-from-java/moment.webp" alt="A clip of a rounded strip of sky above a slider. The pointer drags the slider's handle from left to right, and the sky goes from dark night blue, through bright day blue, to an orange evening. Then it drags the handle back to the middle, and the sky is day blue again" width="520">

The slider goes from `0` to `1`, and the animation lasts `1000ms`, so the slider's value times `1000` is the moment to show. The
animation stays held, so the sky only changes when the slider moves.

### Follow scrolling

An animation can follow how far something has scrolled instead of the clock. In CSS that's
[animation-timeline](scroll-driven-animations.md). In Java, give `animate()` a `ScrollTimeline`, which is useful when your code
decides which list a bar follows. Here, a bar fills as a list of games scrolls:

```css
.read {
    width: 300px; height: 4px;
    background: #ffd60a;
    transform-origin: left center;
}

.rows {
    width: 300px; height: 110px;
}

.rows text {
    color: #d6d6dc;
    font-size: 15px;
}
```

```java
        UIElement read = new UIElement();
        read.addClass("read");
        ScrollerView rows = new ScrollerView();
        rows.addClass("rows");
        for (String game : new String[] {"Moon Gate", "Riverside", "Cherry Grove", "Old Mill", "Frost Peak",
                "Sunken Ship", "Desert Well", "Lantern Bay"}) {
            rows.append(new UIText(game));
        }

        append(searching, count, buttons, read, rows);

        // Once the bar is on screen, it fills as the list scrolls, from empty at the top to full at the bottom
        read.onConnected(() -> {
            ScrollTimeline scrolled = new ScrollTimeline(rows, AnimationTimeline.Axis.BLOCK);
            read.animate(new KeyframeEffect(read,
                    Arrays.asList(Keyframe.at(0).set("transform", "scaleX(0)"), Keyframe.at(1).set("transform", "scaleX(1)")),
                    EffectTiming.of(1)), scrolled);
        });
```

Add these with the other `import` lines:

```java
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.ScrollTimeline;
import com.crystalgui.widget.scroll.ScrollerView;
```

<img src="../../../../images/css/reference/motion/animations-from-java/scroll.webp" alt="A clip of a yellow bar above a list of games. The list scrolls down, and the bar grows from the left until it reaches the right end as the list reaches its bottom. Then the list scrolls back up, and the bar shrinks away" width="520">

`ScrollerView` is a list that players can scroll, with scrollbars. `BLOCK` is the way it scrolls: down, here.
**`animate()` only works on an element that's in a document,** and the page isn't while its constructor runs, so the bar
waits for `onConnected`, which runs once it's on screen. On a scroll
timeline, the animation's time is how far the list has scrolled, so its length only has to be more than `0`, and
`EffectTiming.of(1)` is enough.

There are four timelines:

| Timeline | Its time | Make it with |
|---|---|---|
| the document's clock | milliseconds, read once each frame, so animations started in one frame start together. Every animation uses it unless you give it another | `document.timeline()` |
| how far something has scrolled | `0` to `100`, or `null` when it can't scroll | `new ScrollTimeline(scroller, axis)` |
| how far an element is through what's in view | `0` to `100`, from coming in at one edge to leaving at the other | `new ViewTimeline(element, axis, null, null)` |
| how far your Java says it is, as [Follow a drag](#follow-a-drag) shows | `0` to `100`, from `0` to `1` in Java | `new DrivenTimeline(element)` |

`animation.range(AnimationRange.parse("entry"))` uses only part of a view timeline, as
[animation-range-start and animation-range-end](scroll-driven-animations.md#animation-range-start-and-animation-range-end) do.

### Follow a drag

Some movements follow a player's hand: a knob they swipe, a drawer they pull open. A **`DrivenTimeline`** is a timeline
your Java moves, from `0` to `1`. Animations follow it the way they follow a scroll, so what the movement looks like stays
in `@keyframes`, and your Java only says how far along it is. Here, players swipe a knob along a track to say they're ready:

```css
.swipe {
    width: 300px; height: 44px;
    flex-direction: row; align-items: center;
    background: #2c2c34;
    border-radius: 22px;
}

.knob {
    width: 44px; height: 44px;
    border-radius: 22px;
    background-color: #d6d6dc;
    animation: swipe 1s linear both;
    animation-timeline: --ready;
}

.swipe text {
    margin-left: 16px;
    color: #8e8e96;
    font-size: 14px;
}

@keyframes swipe {
    from { translate: 0 0; background-color: #d6d6dc; }
    to { translate: 256px 0; background-color: #ffd60a; }
}
```

```java
        UIElement swipe = new UIElement();
        swipe.addClass("swipe");
        UIElement knob = new UIElement();
        knob.addClass("knob");
        swipe.append(knob, new UIText("Swipe when you're ready"));

        append(searching, count, buttons, swipe);

        // The knob's place and colour follow this timeline, and the drag moves it
        DrivenTimeline ready = new DrivenTimeline(swipe);
        DrivenTimeline.publish(swipe, "--ready", ready);

        knob.onMouseDown.attachListener((el, press) -> {
            float from = ready.at();
            Drag.start(knob, press.getPosition().x(), press.getPosition().y(), new Drag.Listener() {
                @Override
                public void onDragUpdate(float x, float y, float startX, float startY, float dx, float dy) {
                    // 256px is how far the knob travels from one end to the other
                    ready.follow(Math.max(0, Math.min(1, from + dx / 256)));
                }

                @Override
                public void onDragEnd(float x, float y, float velocityX, float velocityY) {
                    // Past halfway, or thrown that way, it springs to ready; otherwise back
                    float speed = velocityX / 256;
                    ready.release(ready.at() + speed * 0.2f > 0.5f ? 1 : 0, speed);
                }
            });
        }, false, false);
```

Add these with the other `import` lines:

```java
import com.crystalgui.style.animation.DrivenTimeline;
import com.crystalgui.ui.service.Drag;
```

<img src="../../../../images/css/reference/motion/animations-from-java/drag.webp" alt="A clip of a dark track under the Lobby's buttons, with a grey knob at its left end beside the words Swipe when you're ready. The pointer presses the knob and drags it to the right, and the knob follows it. It drags it back a little and lets go, and the knob springs back to the left. Then the pointer drags it most of the way and lets go quickly: the knob carries on to the right end and turns yellow" width="520">

The knob follows the pointer exactly while it's dragged. Let go before halfway and it springs back to the start; let go
past halfway, or flick it that way, and it springs on to the end, turning yellow as it goes.

- **`publish(swipe, "--ready", ready)` gives the timeline a name.** `animation-timeline: --ready` finds it from the swipe and
  from anything inside it, as a name from [scroll-timeline-name](scroll-driven-animations.md) is found. The animation's
  `1s` is only a length here, as on a scroll timeline.
- **`follow()` puts the timeline exactly where the hand is.** `dx` is how far the pointer has moved since the press, so
  dividing it by `256`, the knob's whole journey, makes it a share of the way.
- **`onDragEnd` also gets how fast the pointer was moving,** in pixels a second, worked out from its last few moves. A
  pointer held still before letting go has a speed of `0`.
- **`release()` springs the timeline to where you tell it, starting at that speed,** so a quick flick carries on and a slow
  let-go settles gently. Divided by `256`, the speed is a share of the way each second, like the progress. The spring
  doesn't bounce, and has nothing to set.
- **`speed * 0.2f` is how far the knob would go in a fifth of a second** at that speed, so a quick flick counts as ready
  even when it's let go before halfway.

### Start it when it scrolls into place

A **trigger** plays an animation when a timeline reaches part of it, rather than following it all the way. Here, each card in
a list of games rises into place once all of it has scrolled into view, and stays there:

```css
.cards {
    width: 300px; height: 160px;
}

.game-card {
    height: 60px;
    margin-bottom: 8px; padding: 0 12px;
    justify-content: center;
    border-radius: 10px; background: #1d1d22;
}

.game-card text {
    color: #d6d6dc;
    font-size: 15px;
}
```

```java
        ScrollerView cards = new ScrollerView();
        cards.addClass("cards");
        append(searching, count, buttons, cards);

        // Each card rises once all of it has scrolled into view
        for (String game : new String[] {"Moon Gate", "Riverside", "Cherry Grove", "Old Mill", "Frost Peak"}) {
            UIElement card = new UIElement();
            card.addClass("game-card");
            card.append(new UIText(game));
            cards.append(card);

            card.onConnected(() -> {
                Animation rise = card.animate(new KeyframeEffect(card, Arrays.asList(
                        Keyframe.at(0).set("transform", "translateY(24px)").set("opacity", "0"), Keyframe.at(1)),
                        EffectTiming.of(500).easing(CgEasings.EASE_OUT).fill(EffectTiming.Fill.BOTH)));
                TimelineTrigger seen = new TimelineTrigger(new ViewTimeline(card, AnimationTimeline.Axis.BLOCK, null, null),
                        AnimationRange.parse("contain"), AnimationRange.NORMAL);
                seen.addAnimation(rise, AnimationTrigger.Action.PLAY_ONCE, AnimationTrigger.Action.NONE);
            });
        }
```

Add these with the other `import` lines:

```java
import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.animation.AnimationRange;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.AnimationTrigger;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.TimelineTrigger;
import com.crystalgui.style.animation.ViewTimeline;
import com.crystalgui.widget.scroll.ScrollerView;
```

<img src="../../../../images/css/reference/motion/animations-from-java/trigger.webp" alt="A clip of a list of dark game cards. As the list scrolls down, each card that comes fully into view rises into place from slightly lower and fades in. Scrolling back up, the cards stay where they are" width="520">

The cards' `rise` is made in Java, once each card is on screen, as the bar was. An animation from CSS only exists once the
card's styles have been worked out, so the trigger needs one it can be sure is there. Its last moment, `Keyframe.at(1)`,
sets nothing, so it ends at the card's own look. `Fill.BOTH` shows its first moment while it waits.

The trigger switches on when its timeline is in the first range, `contain`: the part where all of the card is in view. The
second range is where it stays on once it has, and `NORMAL` means the same as the first. The two actions are what the
animation does when the trigger switches on, and when it switches off:

| Action | What it does |
|---|---|
| `PLAY`, `PLAY_FORWARDS` | plays it forwards, from where it is. `PLAY` starts it again if it had finished |
| `PLAY_ONCE` | plays it forwards the first time the trigger switches on, and never again |
| `PLAY_BACKWARDS` | plays it backwards, from where it is |
| `PAUSE` | holds it where it is |
| `RESET` | moves it back to its start and holds it, as if the trigger had never switched on |
| `REPLAY` | plays it forwards from its start |
| `NONE` | leaves it as it is |

`seen.removeAnimation(rise)` lets an animation go. CSS has the same with
[animation-trigger](animations.md#animation-trigger).

### Change a @keyframes while it plays

Your stylesheet's `@keyframes` can be changed from Java, and every animation playing it follows at once. Here, a dot blinks
yellow, and an **Alert** button makes it blink red:

```css
.dot {
    width: 12px; height: 12px;
    border-radius: 6px;
    animation: blink 1s ease-in-out infinite alternate;
}

@keyframes blink {
    from {
        background-color: #ffd60a;
    }

    to {
        background-color: #3a3a42;
    }
}
```

```java
        Button alert = new Button("Alert");
        buttons.append(alert);
        UIElement dot = new UIElement();
        dot.addClass("dot");

        append(searching, count, buttons, dot);

        // Alert recolours the blink, and the dot changes at once, without starting again
        alert.onPressed.connect(() -> StyleSheetRegistry.of("lobby:lobby")
                .keyframesRule("blink").findRule("from").setProperty("background-color", "#ff4b4b"));
```

Add `import com.crystalgui.style.sheet.StyleSheetRegistry;` with the other `import` lines.

<img src="../../../../images/css/reference/motion/animations-from-java/recolour.webp" alt="A clip of the Lobby window with a small dot blinking between yellow and dark grey under the buttons. The pointer presses Alert, and from then on the dot blinks between red and dark grey, without a pause" width="520">

`StyleSheetRegistry.of("lobby:lobby")` is the app's stylesheet, by the name `.sheet(...)` gives it. `keyframesRule("blink")`
is its `@keyframes blink`, and `findRule("from")` is its first moment. A `@keyframes` can also:

| Call | What it does |
|---|---|
| `appendRule("50% { opacity: 0.5; }")` | adds a moment |
| `deleteRule("50%")` | removes a moment |
| `rules()` | lists the moments in the order they're written. Each one's `keyText()` is its place, such as `50%`. `from` and `to` read as `0%` and `100%` |

And the stylesheet can add or remove a whole one: `insertKeyframes("@keyframes glow { ... }")` and `deleteKeyframes("glow")`.
Removing one stops the animations that play it.

Your changes last until the stylesheet's file is read again, such as when you change the file while the game runs. Then it's
as the file says.

### Animate a ::before or ::after

An element's `::before` and `::after` are made from its CSS, so Java has no element to call `animate()` on. Give the effect
the element and the name of its pseudo-element instead. Here, each new player makes a yellow **+1** rise beside the count and
fade away, without an element of its own:

```css
.count-row {
    flex-direction: row; align-items: center; gap: 8px;
}

.count-row::after {
    content: "+1";
    color: #ffd60a;
    font-size: 18px; font-weight: bold;
    opacity: 0;
}
```

The **+1** rests with `opacity: 0`, so it's there but can't be seen until something animates it.

```java
        UIElement countRow = new UIElement();
        countRow.addClass("count-row");
        countRow.append(count);

        append(searching, countRow, buttons);
```

This one puts the count in a row of its own, and its `::after` is the **+1**. Then, in `join.onPressed`, replace the
`count.animate(...)` call with:

```java
            countRow.animate(new KeyframeEffect(countRow, "::after",
                    Keyframe.indexed()
                            .values("opacity", "1", "1", "0")
                            .values("transform", "translateY(0px)", "translateY(-18px)")
                            .build(),
                    EffectTiming.of(800)));
```

Add `import com.crystalgui.style.animation.KeyframeEffect;` with the other `import` lines.

<img src="../../../../images/css/reference/motion/animations-from-java/plus-one.webp" alt="A clip of the Lobby window. The pointer presses Someone joins, and 7 of 10 players becomes 8 of 10 players while a yellow +1 appears beside it, rises a little and fades away. It presses again, and another +1 rises beside 9 of 10 players" width="520">

`"::after"` makes the effect animate the row's `::after`, not the row. The **+1** shows for the first half, then fades while it
rises the rest of the way. When the `800` milliseconds are over the animation leaves nothing behind, so the **+1** is back to
its own `opacity: 0`.

- **The name** can be `"::before"`, `"::after"` or `"::marker"`. Any other throws `IllegalArgumentException`.
- **The pseudo-element has to exist** when it plays: one with no `content` is never made, and `animate()` throws
  `IllegalStateException`, naming it.
- **A text element has no `::before` or `::after`.** That's why the **+1** is on the row around the count, not on the count.


### Let an element finish leaving

When Java removes an element, it's gone by the next frame, so a movement for it to leave with never gets to play. **Call
`exitOnRemove(true)` on the element, and a removal waits:** the element stays while it plays its way out, and only then
leaves. Here, each player who's waiting has a button, and pressing one removes that player:

```css
.names {
    flex-direction: row; gap: 10px;
}

.name {
    animation: arrive 0.3s ease-out;
}

.name:state(exiting) {
    animation: leave 0.4s ease-in forwards;
}

@keyframes arrive {
    from { opacity: 0; transform: translateY(-16px); }
}

@keyframes leave {
    to { opacity: 0; transform: translateY(28px); }
}
```

```java
        UIElement names = new UIElement();
        names.addClass("names");
        for (String who : Arrays.asList("Alex", "Mia", "Steve")) {
            Button name = new Button(who);
            name.addClass("name");
            name.exitOnRemove(true);
            name.onPressed.connect(() -> name.removeSelf());
            names.append(name);
        }

        append(searching, count, names, buttons);
```

<img src="../../../../images/css/reference/motion/animations-from-java/leaving.webp" alt="A clip of the Lobby window with three buttons under the count: Alex, Mia and Steve. The pointer presses Mia, and that button drops and fades away while the other two stay still. Once it has gone, Alex and Steve move together to close the gap. The pointer presses Steve, and the same happens" width="520">

From the moment you remove it, the element has the [state](../selectors/states.md#states-your-java-sets) `exiting`, and
`.name:state(exiting)` chooses it. That rule plays `leave`, and when `leave` ends, CrystalGUI takes the element away. The
movement and how long it lasts are all in the CSS, so Java never has to know either.

`forwards` keeps the button at the end of `leave` until it's gone. Without it, the button could show for a frame as it
was before.

**A [transition](transitions.md#transition) works too.** The element glides to whatever the `exiting` rule says, and leaves
when it gets there. With [@starting-style](transitions.md#starting-style) for the way in, a note fades both ways with no
`@keyframes`:

```css
.note {
    opacity: 1;
    transition: opacity 0.3s;
}

@starting-style {
    .note { opacity: 0; }
}

.note:state(exiting) {
    opacity: 0;
}
```

**So does an animation from Java.** Start it before you remove the element:

```java
        note.animate(Arrays.asList(Keyframe.at(1).set("opacity", "0")),
                EffectTiming.of(300).fill(EffectTiming.Fill.FORWARDS));
        note.removeSelf();
```

- **Players can't use an element that's leaving.** It doesn't answer the mouse or the keyboard, so a second press on
  **Mia** does nothing.
- **It waits for every animation and transition on the element and inside it,** and leaves when the last one ends. One
  that repeats for ever doesn't hold it. With nothing to wait for, it leaves a frame or two later.
- **A long animation inside it holds it too,** such as a line that runs down for seven seconds. Stop that one as the element
  leaves: `.note:state(exiting) .line { animation: none; }`.
- **`append` it again while it's leaving, and it stays,** back as it was. `isExiting()` says whether it's on its way out.
- **Until it leaves, it still takes up its space,** and it's still in its container's `children()`.
- **Only the element you remove waits.** Remove the container it's in, and everything inside goes with it at once.

### Play several as one

When a game is found, three things move one after another: the **Finding a game** row fades out, then a title drops in while
the count turns yellow. Made as three animations, each needs its own delay worked out by hand, and running them backwards means reversing
each one at the right moment. A **group** makes them one animation, so one `play()` starts all three and one `reverse()`
takes them all back:

```css
.found {
    color: #ffd60a;
    font-size: 22px; font-weight: bold;
    opacity: 0;
}
```

The title rests with `opacity: 0`, so it's there but can't be seen until the group plays.

```java
        UIText ready = new UIText("Game found!");
        ready.addClass("found");

        Button show = new Button("Game found");
        UIElement buttons = new UIElement();
        buttons.addClass("buttons");
        buttons.append(show);

        append(ready, searching, count, buttons);

        // The search fades out, then the title drops in while the count turns yellow
        SequenceEffect steps = new SequenceEffect(Arrays.asList(
                new KeyframeEffect(searching, Arrays.asList(
                        Keyframe.at(0).set("opacity", "1"),
                        Keyframe.at(1).set("opacity", "0")),
                        EffectTiming.of(300).fill(EffectTiming.Fill.FORWARDS)),
                new GroupEffect(Arrays.asList(
                        new KeyframeEffect(ready, Arrays.asList(
                                Keyframe.at(0).set("opacity", "0").set("transform", "translateY(-16px)"),
                                Keyframe.at(1).set("opacity", "1").set("transform", "translateY(0px)")),
                                EffectTiming.of(400).fill(EffectTiming.Fill.FORWARDS)),
                        new KeyframeEffect(count, Arrays.asList(
                                Keyframe.at(0).set("color", "#d6d6dc"),
                                Keyframe.at(1).set("color", "#ffd60a")),
                                EffectTiming.of(400).fill(EffectTiming.Fill.FORWARDS))),
                        EffectTiming.auto().fill(EffectTiming.Fill.FORWARDS))),
                EffectTiming.auto().fill(EffectTiming.Fill.FORWARDS));

        // The first press plays the three as one, the next plays them all backwards
        show.onPressed.connect(() -> {
            if (found == null) {
                found = new Animation(steps, AnimationTimeline.AUTO);
                found.play();
                show.setText("Back to searching");
            } else {
                found.reverse();
                show.setText(found.playbackRate() > 0 ? "Back to searching" : "Game found");
            }
        });
```

`found` is a field of the page, `private Animation found;`, so the second press reaches the animation the first one made.
Add these with the other `import` lines:

```java
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.GroupEffect;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.SequenceEffect;
```

<img src="../../../../images/css/reference/motion/animations-from-java/found.webp" alt="A clip of the Lobby window, its count reading 10 of 10 players. The pointer presses Game found: the spinning ring and Finding a game fade out, then Game found! in yellow drops in above where they were while the count turns yellow. The button now says Back to searching. The pointer presses it, and the same moves play backwards: the title rises and fades, the count turns grey, and the search fades back in" width="520">

There are two kinds of group, and either can hold the other:

| Kind | What its effects do |
|---|---|
| `SequenceEffect` | play one after another: each starts where the one before it ends |
| `GroupEffect` | start together, each from its own `delay` |

So `steps` is a sequence of two: the fade, then a group of the title and the count, which start together when the fade ends.
`new Animation(steps, AnimationTimeline.AUTO)` makes one animation of it, on the document's clock, and `play()`,
`pause()`, `reverse()` and `currentTime(ms)` work on the whole of it.

`EffectTiming.auto()` is a group's own timing with no duration: it lasts as long as its effects. A sequence's is the sum of
theirs, 700 milliseconds here, and a group's is its longest. Its `fill` decides whether it holds its end, as for one
effect.

- **Every effect and group that should keep its end needs a `fill` of its own.** A group's `fill` only holds the effects
  still playing when it ends. Here the fade ends at 300 milliseconds and the inner group ends with the sequence, so each
  has `FORWARDS` too. Without it on the fade, **Finding a game** would come back as soon as it had faded out.
- **A group's own timing moves every effect in it**: a `delay` starts all of them later, `iterations(2)` plays them all
  twice, and an `easing` eases their time. A `spring()` on a group carries their time past the group's end and back, so an
  effect ending with the group shows its own end there only if its `fill` holds it.
- **`getAnimations()` on any of the three elements** lists this one animation, so pausing it there pauses them all.

### Keep time with a sequence

A CrystalGraphics sequence plays a cutscene or a skill: its effects, sounds and camera, on its own clock, which can pause,
slow down or jump. A `SequenceTimeline` makes your UI's animations follow that clock, so a subtitle or an objective banner
shows at the moment of the sequence it belongs to, however the sequence moves:

```java
        SequenceTimeline cue = new SequenceTimeline(hud, player);
        cue.follow(new Animation(lines, AnimationTimeline.AUTO));
```

`player` is the `CgSequencePlayer` your mod got when it played the sequence, as
[Playing a sequence](../../../../CrystalGraphics/docs/vfx/sequences.md#playing-a-sequence) shows. `hud` is any element of your
UI: the timeline reads the sequence's time each frame while `hud` is in a document. `lines` is a group, as in the section
above, here of two subtitles that each fade in, hold and fade out. `first` and `second` are the subtitles' elements:

```java
        SequenceEffect lines = new SequenceEffect(Arrays.asList(subtitle(first), subtitle(second)),
                EffectTiming.auto().delay(1200));
```

`subtitle(line)` makes each line's `KeyframeEffect`, 1.6 seconds long. Add
`import com.crystalgui.style.animation.SequenceTimeline;` and `import com.crystalgraphics.sequence.CgSequencePlayer;` with the
other `import` lines.

<!-- remake: ./gradlew :gl-debug-harness:runHarness --args="--mode=cgui-sequence-hud --seconds=8 --width=960 --height=540" -Dcrystalgraphics.harness.fixedDelta=0.0166667 -Dcrystalgui.harness.sequenceHud.capture=true -->

<img src="../../../../images/css/reference/motion/sequence-hud/sequence-hud.webp" alt="A clip of a dark game screen with the sequence's time in the top right corner. As the time runs, a banner reading Objective: reach the north gate drops in at the top, a red marker pulses under it, and two subtitles appear at the bottom one after the other: Captain: The gate opens at dawn, then Captain: Stay close, and keep low. At 3.5 seconds the sequence jumps back to 1 second, and the screen goes back with it: the second subtitle disappears, and the first comes back when the time reaches it again" width="520">

The animation's time is the sequence's, in milliseconds from its start, so the `delay(1200)` above means "1.2 seconds into
the sequence". When the sequence jumps back from 3.5 seconds to 1, the subtitles go back with it, with no code of your own.

- **An animation it follows is held, and moved to the sequence's moment every frame**, so its own `play()` and
  `playbackRate` change nothing you'd see: the sequence decides. `cue.unfollow(animation)` lets it go, held where it was.
- **`element.animate(effect, cue)`** follows too: the animation is made on the timeline and follows it from the start.
- **Any clock you keep** works the same with `new SequenceTimeline(hud, () -> seconds)`, such as a replay's or a video's,
  where `seconds` is where it is now.

---

## Related guides

- [Animations: make elements move on their own](../../core/18-animations.md) teaches `@keyframes` from the start, and shows
  when to use a class and when to use Java.
- [Animations](animations.md) has every `animation` property, and how to hear an animation's start and end.
- [Transitions](transitions.md) glides between two looks, and how to hear a transition from Java.
- [Scroll-driven animations](scroll-driven-animations.md) makes the scroll timelines in CSS.
