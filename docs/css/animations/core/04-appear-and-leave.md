---
title: "Appear and leave: animate elements as they're added and removed"
description: Slide notifications in, let them leave properly, and have the others close the gap, in CSS with two lines of Java.
sidebar_position: 4
kind: lesson
---

# Appear and leave: animate elements as they're added and removed

<!-- remake: python tools/studio/studio.py take css/animations/core/04-appear-and-leave -->

Suppose you give a notification a lovely fade for when it goes. Then your Java removes it, and it's gone before it could.

It makes sense, really. You can't watch somebody leave a room if they're not in it any more. They have to walk out first. So let's teach a notification to walk in, and to walk out:

<p><img src="../../../../images/css/animations/core/04-appear-and-leave/opening.webp" alt="A clip of a photo editor with a picture of a lake at sunset. Three notifications slide in at the top right, one under another: export finished, Mia joined your album, and backed up 214 photos. The pointer closes the middle one. It slides out, and the one below moves up into its place" width="720"></p>

**Get ready to:**

- slide in an element that wasn't there a moment ago
- let one leave before it's gone
- have the others make room, and close the gap
- do the same for a panel that you only hide

---

## Where you'd use it

<p><img src="../../../../images/css/animations/core/04-appear-and-leave/uses.webp" alt="A clip of six small UIs where something arrives or goes: a line is ticked and leaves a shopping list, a third result joins a search, an event drops into a calendar, a tag comes off a photo, a cookie notice sinks away, and a finished download slides out of its list" width="866"></p>

---

## Two more looks

A transition goes from one look to another. An element that has just arrived has only one: it has nowhere to come *from*. An element that's been removed has nowhere to go *to*.

**So you give it one more look for each end:**

<p><img src="../../../../images/css/animations/core/04-appear-and-leave/life.webp" alt="The life of a notification as a line with three stretches. First, faint and off to the right: not here yet, with @starting-style under it. Then solid and in its place: here, with .note. Then faint and off to the right again: leaving, with .note:state(exiting)" width="866"></p>

The one in the middle is your ordinary rule. This lesson is about the other two.

---

## What you need

- **[Lesson 1: Transitions: glide from one look to another](01-transitions.md), read.** The steps only need that. The group call at the end borrows `scale` and a spring from lessons 2 and 3.
- **A fresh copy of [this lesson's mod](../../../../examples/css/animations/core/04-appear-and-leave/),** open in the game. Copy the whole folder to a new place, such as
  `my-photo-editor`, start the game from there, and open *Photo editor* from the launcher.
- **Two of its files open in your editor:**
  - `src/main/java/com/example/mymod/EditorPage.java`, the page. You'll add three lines. Start the game again after each one.
  - `src/main/resources/assets/mymod/ui/styles/photo-editor.css`, its looks. Save it, and the open window follows. A rule that isn't in the file yet goes at its end.

### What's in the mod

A picture, and a bar with two buttons. **Send one** should send a notification, and doesn't yet. **Earlier** opens a list of old ones:

<p><img src="../../../../images/css/animations/core/04-appear-and-leave/start.webp" alt="The Photo editor window. A dark bar has the name lake.png and two buttons, Send one and Earlier. Under it is a picture of a lake at sunset, with mountains and a small sailing boat" width="520"></p>

Two parts of the Java are made already:

- **`corner`** is an empty element at the top right, over the picture. That's where they go.
- **`makeNote()`** makes the next notification, with its badge, its words and a button to close it.

---

## Arrive

### 1. Send one

In `EditorPage.java`, find the line that makes `send`, and add one below it:

```java
        Button send = new Button("Send one");
        send.onPressed.connect(() -> corner.append(makeNote()));
```

Read it from the left:

- **`send.onPressed`** is *when somebody presses that button*.
- **`.connect(...)`** is *do this*.
- **`() ->`** means that it isn't done now. It's kept, and done at each press.
- **`corner.append(makeNote())`** makes a notification, and puts it at the end of the corner.

**You should see:** each press adds a notification. It's just *there*.

<p><img src="../../../../images/css/animations/core/04-appear-and-leave/step-1.webp" alt="A clip of the photo editor. The pointer presses Send one, and a white notification that says export finished is there at once. A second press adds another under it" width="520"></p>

**If you don't:** did you start the game again? Java needs that, and CSS doesn't.

---

### 2. Say where it comes from

It should slide in from the right. You know how to make something slide, so give the note a transition. Add it to `.note`:

```css
    transition: translate 0.4s ease-out, opacity 0.4s;
```

Save it, and send one. **Nothing's different, and that's right.** It had no look before this one, so there's nothing to glide from.

**`@starting-style`** gives it one. It's the look that an element has for a moment, right before it appears. It has braces of its own, and the rule goes *inside* them:

```css
@starting-style {
    .note {
        translate: 340px 0;
        opacity: 0;
    }
}
```

*Starting out, a note is `340px` too far to the right, and see-through.* It's never drawn like that and left there. It's only where the transition sets off.

**You should see:** a notification slides in from the edge of the window.

<p><img src="../../../../images/css/animations/core/04-appear-and-leave/step-2.webp" alt="A clip of two photo editors that are sent a notification at the same moment. The left one has only a transition, and its notification is there at once. The right one has @starting-style too, and its notification slides in from the right as it fades in" width="720"></p>

**If you don't:** check that you have both blocks. One is how long, and the other is where from.

---

## Leave

### 3. Ask it to wait

Close one with its **×**. It's gone in a single frame. In `makeNote()`, the button calls `note.removeSelf()`, and that's what it does: the note is out, right now.

Add a line above it:

```java
        UIElement note = box("note", badge, words(about[2], about[3]), close);
        note.exitOnRemove(true);
        close.onPressed.connect(() -> note.removeSelf());
        return note;
```

***"When you're removed, exit first."*** The note stays for as long as something on it is still moving, and then it goes by itself.

**You should see:** no change yet. **That's right:** nothing on it moves when it leaves, so it has nothing to wait for.

**If you don't:** if it doesn't close at all, the line with `removeSelf` is missing. You need both.

---

### 4. Say where it goes to

While it's on its way out, the note has a **state**, like `:hover`. This one is called `exiting`, and Java sets it, so it's written with `:state(…)`:

```css
.note:state(exiting) {
    translate: 340px 0;
    opacity: 0;
    transition: translate 0.2s ease-in, opacity 0.2s;
}
```

It leaves by the way it came, in half the time. When both changes are done, the element is really removed.

**You should see:** the note slides out. Then the one below it jumps up.

<p><img src="../../../../images/css/animations/core/04-appear-and-leave/step-4.webp" alt="A clip of the photo editor with three notifications. The pointer closes the middle one. It slides out to the right, and only then does the last one jump up into the gap" width="520"></p>

**If you don't:** if it still vanishes at once, `exitOnRemove(true)` is missing, or the game's still running with the old Java.

While it leaves, nobody can press its buttons again. CrystalGUI sees to that.

---

### 5. Close the gap

A note that's leaving still takes up its space, right up to the end. So let it give that up as it goes. It's as tall as its words make it, so that's a size without a number, as in [lesson
1](01-transitions.md#5-let-it-work-out-how-tall-auto-is):

```css
.note:state(exiting) {
    height: 0;
    margin-bottom: 0;
    padding: 0 12px;
    translate: 340px 0;
    opacity: 0;
    transition: translate 0.2s ease-in, opacity 0.2s, height 0.2s 0.1s, margin-bottom 0.2s 0.1s, padding 0.2s 0.1s;
}
```

And in `.corner`, the line that lets it start from a height without a number:

```css
    interpolate-size: allow-keywords;
```

- **Three sizes have to go:** its `height`, the `margin` below it, and the `padding` inside it. Forget one, and there's a small jump at the end.
- **`interpolate-size`** lets CrystalGUI go from a height that it measures to `0`.
- **The second time, `0.1s`,** lets it move out of the way first. Then the others follow.

**You should see:** the note slides out, and the ones below glide up into its place.

<p><img src="../../../../images/css/animations/core/04-appear-and-leave/step-5.webp" alt="A clip of two photo editors, each with three notifications, slowed down. The middle one is closed in both. On the left, the last one waits and then jumps up. On the right, it glides up while the closed one is still leaving" width="720"></p>

**If you don't:** if they still jump, look for the `interpolate-size`. On the corner, it works for every note in it.

**That's the whole trick.** Close two at once, or send one while another's leaving. It holds up.

---

## Only hidden

### 6. Fade a panel that isn't removed

**Earlier** opens and shuts its list without any of that. The list is always there. Its CSS hides it with `display: none`, and shows it with `display: flex`.

`display` has the same trouble as removing: once it's `none`, there's nothing left to fade. But it can wait, too. Add these three lines to `.earlier`:

```css
    translate: 0 -10px;
    opacity: 0;
    transition: translate 0.2s, opacity 0.2s, display 0.2s allow-discrete;
```

And these two to the look it has when it's open:

```css
.earlier.open {
    display: flex;
    translate: 0 0;
    opacity: 1;
}
```

- **`display 0.2s`** is new. There's nothing between `none` and `flex`, so it can't glide. It only decides *when* it changes.
- **`allow-discrete`** says that you know that. On its way out, `display` holds on until the `0.2s` are over. So the list can fade.

That's the way out. For the way in, the list needs somewhere to come from, just as the note did. Put it in the same `@starting-style`:

```css
@starting-style {
    .note {
        translate: 340px 0;
        opacity: 0;
    }

    .earlier.open {
        translate: 0 -10px;
        opacity: 0;
    }
}
```

**You should see:** the list drops in as it fades, and lifts away again.

<p><img src="../../../../images/css/animations/core/04-appear-and-leave/step-6.webp" alt="A clip of the photo editor. The pointer presses Earlier, and a dark list with two old notifications fades in as it drops a little. Another press lifts it and fades it out" width="520"></p>

**If you don't:** if it fades in and vanishes at once, look for the `allow-discrete`. If it's the other way round, look at the `@starting-style`: it's `.earlier.open` in there, the look that it's going to.

---

## Which one do you need?

| Your element is | On the way in | On the way out |
|---|---|---|
| **added and removed by Java** | `@starting-style` | `exitOnRemove(true)`, and `:state(exiting)` |
| **hidden with `display: none`** | `@starting-style` | `display … allow-discrete` in its `transition` |
| **see-through with `opacity: 0`** | only a `transition` | only a `transition`. It's always there, as [lesson 3](03-easing-and-springs.md)'s menu was |

You may remember other notifications, from [Animations: make things move by themselves](../../core/18-animations.md). Those play their whole visit as one animation: in, wait, out. That's shorter to write when
you know from the start how long they'll stay. Use this lesson's way when a person decides, or when others have to make room.

---

## Let it leave by itself

People don't close every message. Four or five seconds is long enough to read one, and then it should go. That's one more line under the `append`, so `send` needs room for two:

```java
        Button send = new Button("Send one");
        send.onPressed.connect(() -> {
            UIElement note = makeNote();
            corner.append(note);
            document().scheduler().after(note, 5, note::removeSelf);
        });
```

***"After 5 seconds, remove the note."*** The first `note` says who it's for. If somebody closes that note sooner, there's nobody left to remind, and the wait is dropped.

**You should see:** send three, one after another, and watch them leave in the same order.

---

## A room full of people

It isn't only for messages. Open *Group call* from the launcher. **Join** brings somebody in, and a press on a face lets them go. It uses the same rules, with `width` as well:

<p><img src="../../../../images/css/animations/core/04-appear-and-leave/call.webp" alt="A clip of a group call with round faces on a dark background: Mia, Noah and Priya. Leo joins, growing from nothing as the others move aside. Then Noah leaves, shrinking away, and the others close up" width="720"></p>

```css
.face {
    width: 96px;
    height: 96px;
    margin: 0 8px;
    scale: 1;
    transition: width 0.4s, margin 0.4s, scale 0.4s spring(0.3), opacity 0.2s;
}

@starting-style {
    .face {
        width: 0;
        margin: 0;
        scale: 0;
        opacity: 0;
    }
}

.face:state(exiting) {
    width: 0;
    margin: 0;
    scale: 0;
    opacity: 0;
}
```

It comes from nothing, and goes to nothing. The others are only being pushed.

---

## Try it yourself

**Make them drop in from above** instead of sliding in from the right, and fall away downwards when they're closed.

There are two places to change. Which way is down: a plus, or a minus?

<details>
<summary>Show the answer</summary>

Down is a plus. So it comes from `-60px`, above, and goes to `60px`, below:

```css
@starting-style {
    .note {
        translate: 0 -60px;
        opacity: 0;
    }

    .earlier.open {
        translate: 0 -10px;
        opacity: 0;
    }
}

.note:state(exiting) {
    height: 0;
    margin-bottom: 0;
    padding: 0 12px;
    translate: 0 60px;
    opacity: 0;
    transition: translate 0.2s ease-in, opacity 0.2s, height 0.2s 0.1s, margin-bottom 0.2s 0.1s, padding 0.2s 0.1s;
}
```

<p><img src="../../../../images/css/animations/core/04-appear-and-leave/answer.webp" alt="A clip of the photo editor. A notification drops in from above and fades in. When it's closed, it falls away downwards and fades out" width="520"></p>

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in [the finished
mod](../../../../examples/css/animations/core/04-appear-and-leave-finished/).

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/photo-editor.css</code></summary>

```css
/* A photo editor. Its notifications have a look, and no way in or out */

.page {
    width: 100%;
    height: 100%;
    background: #1d1f26;
    color: #a9b0c0;
}

.page * {
    font-size: 14px;
}

.bar {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
    padding: 10px 16px;
    background: #272a33;
}

.buttons {
    flex-direction: row;
    gap: 8px;
}

.buttons button {
    height: 32px;
    padding: 0 14px;
    border: none;
    border-radius: 8px;
    background: #3a3f4d;
    color: #ffffff;
}

.photo {
    margin: 20px;
    height: 0;
    flex-grow: 1;
    border-radius: 6px;
    background: url("mymod:textures/gui/lake.svg") center / cover no-repeat;
}

.corner {
    position: absolute;
    right: 20px;
    top: 72px;
    interpolate-size: allow-keywords;
}

.note {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    width: 300px;
    margin-bottom: 14px;
    padding: 12px;
    border-radius: 14px;
    background: #ffffff;
    color: #6b7280;
    transition: translate 0.4s ease-out, opacity 0.4s;
}

.badge {
    width: 40px;
    height: 40px;
    align-items: center;
    justify-content: center;
    border-radius: 20px;
    color: #ffffff;
    font-weight: bold;
}

.badge text {
    font-size: 18px;
}

.check {
    background: #2fae74 url("mymod:textures/gui/check.svg") center / 22px no-repeat;
}

.person {
    background: #e8663d;
}

.cloud {
    background: #4f7df0 url("mymod:textures/gui/cloud.svg") center / 24px no-repeat;
}

.words {
    width: 0;
    flex-grow: 1;
    gap: 2px;
}

.title {
    color: #1f2430;
    font-size: 15px;
    font-weight: bold;
}

.close {
    width: 28px;
    height: 28px;
    padding: 0;
    border: none;
    border-radius: 14px;
    background: transparent;
    color: #9aa1af;
    font-size: 18px;
}

.earlier {
    position: absolute;
    right: 16px;
    top: 58px;
    display: none;
    width: 260px;
    padding: 8px;
    border-radius: 14px;
    background: #3a3f4d;
    translate: 0 -10px;
    opacity: 0;
    transition: translate 0.2s, opacity 0.2s, display 0.2s allow-discrete;
}

.earlier.open {
    display: flex;
    translate: 0 0;
    opacity: 1;
}

.old {
    padding: 10px 12px;
}

.old .title {
    color: #ffffff;
}

@starting-style {
    .note {
        translate: 340px 0;
        opacity: 0;
    }

    .earlier.open {
        translate: 0 -10px;
        opacity: 0;
    }
}

.note:state(exiting) {
    height: 0;
    margin-bottom: 0;
    padding: 0 12px;
    translate: 340px 0;
    opacity: 0;
    transition: translate 0.2s ease-in, opacity 0.2s, height 0.2s 0.1s, margin-bottom 0.2s 0.1s, padding 0.2s 0.1s;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/EditorPage.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class EditorPage extends UIElement {

    private final UIElement corner = box("corner");
    private int sent;

    public EditorPage() {
        addClass("page");

        Button send = new Button("Send one");
        send.onPressed.connect(() -> {
            UIElement note = makeNote();
            corner.append(note);
            document().scheduler().after(note, 5, note::removeSelf);
        });
        Button bell = new Button("Earlier");
        UIElement earlier = box("earlier", old("Priya liked your photo", "Yesterday"), old("Backed up 96 photos", "Monday"));
        bell.onPressed.connect(() -> earlier.toggleClass("open", !earlier.hasClass("open")));

        append(box("bar", new UIText("lake.png"), box("buttons", send, bell)), box("photo"), earlier, corner);
    }

    /** The next notification. There are three, and then it's the first one's turn again. */
    private UIElement makeNote() {
        String[][] notes = {
                {"check", "", "Export finished", "It's in your pictures"},
                {"person", "M", "Mia joined your album", "Say hello"},
                {"cloud", "", "Backed up 214 photos", "Just now"},
        };
        String[] about = notes[sent++ % notes.length];

        UIElement badge = box("badge", new UIText(about[1]));
        badge.addClass(about[0]);
        Button close = new Button("×");
        close.addClass("close");

        UIElement note = box("note", badge, words(about[2], about[3]), close);
        note.exitOnRemove(true);
        close.onPressed.connect(() -> note.removeSelf());
        return note;
    }

    private static UIElement words(String title, String more) {
        UIText name = new UIText(title);
        name.addClass("title");
        return box("words", name, new UIText(more));
    }

    private static UIElement old(String title, String when) {
        return box("old", words(title, when));
    }

    private static UIElement box(String name, UIElement... inside) {
        UIElement box = new UIElement();
        box.addClass(name);
        box.append(inside);
        return box;
    }
}
```

</details>

---

## You can now

- give an element that's just been added somewhere to come from
- let one leave before it's removed
- close the gap that it leaves behind
- fade something that's hidden with `display`

---

## Next

Everything so far moved because somebody pressed something. But what about a message that's being typed right now, or a red dot that wants to be noticed? [Lesson 5: Keyframes: draw a movement that plays by itself](05-keyframes.md) is about movement that needs nobody at all.

**Use it today:** [the messages guide](../guides/03-messages.md) has a badge, a dialog and a message that runs out.
