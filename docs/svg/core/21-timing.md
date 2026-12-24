---
title: "Timing: make one animation wait for another"
description: Build a payment tick whose ring, tick and burst follow each other by themselves, then start it from Java when the money has arrived.
sidebar_position: 22
kind: lesson
---

# Timing: make one animation wait for another

<!-- remake: python tools/studio/studio.py take svg/core/21-timing -->

You press *Pay*, and there's that moment. Did it work? Then a ring closes, a tick is drawn in it, and something sparkles. You didn't have to read a word:

<p><img src="../../../images/svg/core/21-timing/finished.webp" alt="A clip of a window called Tickets, with a blue button that says Pay 18.00. The pointer presses it. The button goes, and three dots blink while the words say: asking your bank. Then a green ring draws itself, a tick follows in it, yellow lines burst out, and the words change to: thank you, see you at seven" width="540"></p>

That's four small animations, one after another. You could count: the ring takes `0.6s`, so the tick starts at `0.6s`, so the burst starts at `0.8s`... **They can listen to each other instead.** Then nobody has to count.

**Get ready to:**

- start an animation when another one ends
- start it with a click, but not twice
- start it from Java, when something's really done
- hear from Java that it's over

---

## Where you'd use it

<p><img src="../../../images/svg/core/21-timing/uses.webp" alt="A clip of six small drawings that move, each in several parts: three stars that land one after another over the word level, a title that builds itself letter by letter, a countdown from three to go, a bar that fills up and turns into a play button, a letter that slides into an envelope which closes, and a chest that opens and throws out coins" width="866"></p>

---

## Who waits for whom

So far, every `begin` was a time on one clock. If you make the ring slower, all the times after it are wrong.

But `begin` can also say *when that one ends*:

<p><img src="../../../images/svg/core/21-timing/chain.webp" alt="Two timelines with a bar each for the ring, the tick and the burst. In the first, an arrow goes from the end of the ring to the start of the tick, and from the end of the tick to the start of the burst. In the second, the ring is much longer, and the tick and the burst have moved along with it" width="866"></p>

Make the ring longer, and the others wait for it. You only ever say *who comes after whom*.

---

## What you need

- **[Lesson 18, animate and set: a drawing that moves by itself](18-animate-and-set.md) first.** This lesson uses `animate`, `begin` and `fill="freeze"`, and doesn't explain them again.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/21-timing/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-tickets`, start the game from there, and open *Tickets* from the launcher.
- **Two of its files open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui/checkout.svg`, the drawing
  - `src/main/java/com/example/wolfquest/TicketsPage.java`, the page, for the last two steps

### What's in the mod

*Tickets* has two tickets and a button. The button's part of the drawing, in a group with the `id` `pay`:

<p><img src="../../../images/svg/core/21-timing/start.webp" alt="The Tickets window. The words two tickets for the harbour lights, a lot of empty space, and a blue button that says Pay 18.00" width="500"></p>

The ring, the tick and the burst are there too, but you can't see them. The ring and the tick are each one long dash that's been pushed out of sight, with `stroke-dashoffset="100"`. Bring that down to `0`, and the line draws itself.
A circle's line starts at its right, so the ring's `transform` turns it back by 90 degrees, round its own middle at `120 74`. Now it starts at the top.
[Lesson 10, Dashes: show how much of a line is done](10-dashes.md) has more about that.

---

## A chain

### 1. Draw the ring

The ring is the circle at the top of `checkout.svg`. Open up its tag, and put this inside:

```xml
    <animate id="ring" attributeName="stroke-dashoffset" values="100;0" dur="0.6s" begin="1s" fill="freeze"/>
```

For now, it starts by itself after a second, so that you can watch it.

**You should see:** a green ring that draws itself, and stays.

<p><img src="../../../images/svg/core/21-timing/step-1.webp" alt="A clip of the drawing. A green ring draws itself, starting at the top and going round clockwise" width="420"></p>

**If you don't:** if it's gone again at the end, the `fill="freeze"` is missing.

Look at the `id`. **It's the name of the *animation*,** and not of the circle. In a moment, others will ask for it.

---

### 2. Then the tick

Do the same with the tick, the path under the circle. When does it begin?

```xml
    <animate id="tick" attributeName="stroke-dashoffset" values="100;0" dur="0.3s" begin="ring.end" fill="freeze"/>
```

**`begin="ring.end"`** is *when `ring` ends*. You can read it aloud.

**You should see:** the ring, and right after it the tick.

<p><img src="../../../images/svg/core/21-timing/step-2.webp" alt="A clip of the drawing. The ring draws itself, and as soon as it's closed, a tick is drawn in it" width="420"></p>

**If you don't:** if the tick never comes, its `begin` asks for a name that no animation has. The log says which.

Now try it: change the ring's `dur` to `2s`. You didn't touch the tick, and it's still right. Then put the `0.6s` back.

---

### 3. A burst, a little too early

The sparkle should go off *just before* the tick is finished. It feels more alive that way. The burst is a path of ten short lines. It needs to fade, and to grow while it does:

```xml
    <animate id="burst" attributeName="opacity" values="1;0" dur="0.5s" begin="tick.end - 0.1s"/>
    <animateTransform attributeName="transform" type="scale" values="0.8;1.08" dur="0.5s" begin="burst.begin"/>
```

The first line fades it. The second makes it grow, from a bit too small to a bit too big, with `animateTransform`. ([Lesson 19, Movement: turn, grow and follow a path](19-movement.md) is about that one.) What's new is when they begin:

- **`tick.end - 0.1s`** is a tenth of a second before the tick ends. With a `+`, it would be after.
- **`burst.begin`** is *at the same time as `burst`*. So these two always go together.

There's no `freeze` here. When it's over, the lines are back to their `opacity="0"`, and that's just what we want.

**You should see:** ring, tick, sparkle.

<p><img src="../../../images/svg/core/21-timing/step-3.webp" alt="A clip of the drawing. The ring draws itself, then the tick, and as the tick ends, ten yellow lines burst out round the ring and fade" width="420"></p>

**If you don't:** if the lines grow out of the corner, they've lost the group that they were in. They're drawn round `0 0`, and the group moves them to the ring.

---

## Wait for somebody

### 4. Start with a click

Nobody has paid yet. The ring should wait for the button. Change its `begin`:

```xml
    <animate id="ring" attributeName="stroke-dashoffset" values="100;0" dur="0.6s" begin="pay.click" fill="freeze"/>
```

**`pay.click`** is *when somebody clicks the shape with the `id` `pay`*.

**You should see:** nothing, until you press the button. Then the whole chain runs.

<p><img src="../../../images/svg/core/21-timing/step-4.webp" alt="A clip of the drawing. The pointer presses the pay button, and then the ring, the tick and the burst follow" width="420"></p>

**If you don't:** if nothing happens on a click, check the `id` of the button's group. Without one, a shape doesn't listen.

You changed *one* word. The tick and the burst don't care why the ring started.

---

### 5. Only once

Wait for the tick, and press the button again. The ring starts from the beginning, while the tick from last time is still there. And this is money! It should only work once:

```xml
    <animate id="ring" attributeName="stroke-dashoffset" values="100;0" dur="0.6s" begin="pay.click" restart="never" fill="freeze"/>
```

**`restart`** says what to do if it's asked to start again:

| `restart` | When it's asked again |
|---|---|
| **`always`** | it starts over, even halfway. It's what you get if you don't say |
| **`whenNotActive`** | it ignores that while it's running. Afterwards, it can start again |
| **`never`** | it has had its turn |

**You should see:** the same as before, however often you press.

**If you don't:** the quotes matter, and it's one word with a small `n`.

**This is a good place to stop for today.** So far, it's all in the drawing, with no Java at all.

---

## Wait for something real

### 6. Start it from Java

There's something dishonest about our button: it says *paid* as soon as you press it. A real shop asks the bank first. That can take a second, or five, and only your Java knows when the answer's there.

So the ring should wait for *Java*:

```xml
    <animate id="ring" attributeName="stroke-dashoffset" values="100;0" dur="0.6s" begin="indefinite" restart="never" fill="freeze"/>
```

**`begin="indefinite"`** means *not by yourself*. It'll never start unless somebody plays it.

In the meantime, people should see that something's going on. Three dots that blink will do. Put them above the button:

```xml
  <!-- while we wait -->
  <g fill="#8fb3ff" opacity="0">
    <circle cx="100" cy="74" r="6"/>
    <circle cx="120" cy="74" r="6"/>
    <circle cx="140" cy="74" r="6"/>
    <animate id="wait" attributeName="opacity" values="0;1;0;1;0;1;0" dur="1.8s" begin="indefinite"/>
  </g>
```

This one waits for Java too. Then, in `TicketsPage.java`, at the end of the constructor:

```java
        checkout.onClick("pay", () -> {
            checkout.remove("pay");
            words.setText("Asking your bank...");
            checkout.play("wait");
        });
        // In a real app: when the bank's answer is here
        checkout.animation("wait").onEnd(() -> checkout.play("ring"));
```

- **`onClick("pay", …)`** runs when somebody clicks that shape.
- **`checkout.remove("pay")`** takes the button away. While the bank's thinking, nobody should be able to pay again.
- **`checkout.play("wait")`** starts the animation that's called `wait`.
- **`checkout.animation("wait").onEnd(…)`** runs something when it's over.

We don't have a bank. So we pretend that the answer comes when the dots have finished. In a real app, you'd call `checkout.play("ring")` from wherever your answer arrives.

Start the game again, and press the button.

**You should see:** the button goes, dots blink three times, and then the ring, the tick and the burst.

<p><img src="../../../images/svg/core/21-timing/step-6.webp" alt="A clip of the Tickets window. The pointer presses the button, the button goes, the words change to asking your bank, three dots blink, and then the ring and the tick appear" width="500"></p>

**If you don't:** if the ring starts at once, its `begin` is still `pay.click`.

---

### 7. Say thank you

One thing's left. The words still say *Asking your bank…*. They should change when the *show* is over, and not before. Add one more line under the others:

```java
        checkout.animation("burst").onEnd(() -> words.setText("Thank you! See you at seven."));
```

The burst is the last in the chain, so its end is the end of everything.

**You should see:** the words change just as the last sparkle has gone.

<p><img src="../../../images/svg/core/21-timing/finished.webp" alt="The whole thing: press, dots, ring, tick, burst, and thank you" width="500"></p>

**If you don't:** if they change too early, you're listening to another animation. The name is `burst`.

Here's where a real app would close the page, or open the tickets. Nobody has counted a single second.

---

## A longer chain

The same four lines make a whole little scene. This chest shakes, opens, throws out its coins, and closes:

<p><img src="../../../images/svg/core/21-timing/chest.webp" alt="A clip of a treasure chest. It shakes, its lid flies open, four gold coins jump out and fall down on both sides, and the lid closes again" width="480"></p>

<details>
<summary>The chest's whole file</summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 150">
  <!-- the coins, behind the chest -->
  <g fill="#ffd257" stroke="#c98a1e" stroke-width="2" opacity="0">
    <circle r="7"><animateMotion path="M120 90 C112 20 70 20 58 114" dur="1s" begin="coins.begin"/></circle>
    <circle r="7"><animateMotion path="M120 90 C116 -20 100 -20 92 120" dur="1s" begin="coins.begin"/></circle>
    <circle r="7"><animateMotion path="M120 90 C124 -30 146 -30 152 120" dur="1s" begin="coins.begin"/></circle>
    <circle r="7"><animateMotion path="M120 90 C128 10 170 10 184 114" dur="1s" begin="coins.begin"/></circle>
    <!-- 3. throw: for one second, the coins are there -->
    <set id="coins" attributeName="opacity" to="1" dur="1s" begin="lid.end - 0.1s"/>
  </g>

  <g>
    <rect x="78" y="82" width="84" height="44" rx="4" fill="#8a5a2b" stroke="#d9a93f" stroke-width="4"/>
    <path d="M78 80 V70 Q78 54 94 54 H146 Q162 54 162 70 V80 Z" fill="#a86f38" stroke="#d9a93f" stroke-width="4">
      <!-- 2. open -->
      <animateTransform id="lid" attributeName="transform" type="rotate" values="0 78 80;-34 78 80" dur="0.25s" begin="shake.end" fill="freeze"/>
      <!-- 4. close -->
      <animateTransform attributeName="transform" type="rotate" values="-34 78 80;0 78 80" dur="0.3s" begin="coins.end" fill="freeze"/>
    </path>
    <rect x="112" y="74" width="16" height="18" rx="3" fill="#d9a93f"/>
    <!-- 1. shake, and again a second after the coins -->
    <animateTransform id="shake" attributeName="transform" type="rotate" values="0 120 104;-4 120 104;4 120 104;-5 120 104;5 120 104;0 120 104"
        dur="0.6s" begin="0.4s; coins.end + 1s"/>
  </g>
</svg>
```

</details>

Follow the `id`s: `shake`, then `lid`, then `coins`. And look at the first one's `begin`: `0.4s; coins.end + 1s`. **There can be several starts, with a `;` between them.** So it begins by itself, and then again a second after the last coin. That's a
chain that bites its own tail, and it goes on for ever.

[Choose when it starts and stops](../reference/animation.md#choose-when-it-starts-and-stops) has every kind of `begin`, how to pause the whole drawing, and how to put its clock back.

---

## Try it yourself

**Say no.** Sometimes the bank refuses. Have the ring turn red, and shake its head, with a cross in place of the tick.

You need a second chain, in a drawing that has both. What's its first animation's `begin`, and what would your Java play?

<details>
<summary>Show the answer</summary>

Put this in the drawing, above the button. It has a red ring and a cross, and both are hidden until `no` plays:

```xml
  <!-- refused -->
  <g fill="none" stroke="#ff4d6d" stroke-width="8" stroke-linecap="round" opacity="0">
    <circle cx="120" cy="74" r="50"/>
    <path d="M102 56 L138 92 M138 56 L102 92"/>
    <set id="no" attributeName="opacity" to="1" begin="indefinite"/>
    <animateTransform attributeName="transform" type="translate" values="0;-10;9;-7;5;0" dur="0.5s" begin="no.begin"/>
  </g>
```

<p><img src="../../../images/svg/core/21-timing/answer.webp" alt="A clip of the drawing. A red ring with a cross in it appears, and shakes from side to side" width="420"></p>

And in Java, play `no` where you'd have played `ring`:

```java
        checkout.animation("wait").onEnd(() -> checkout.play("no"));
```

A `set` with no `dur` stays, so it never ends. To change the words, ask for its start: `onBegin(…)`.

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/21-timing-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/checkout.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 200">
  <!-- the ring, and the tick in it -->
  <circle cx="120" cy="74" r="50" fill="none" stroke="#37d07f" stroke-width="8" stroke-linecap="round"
      pathLength="100" stroke-dasharray="100" stroke-dashoffset="100" transform="rotate(-90 120 74)">
    <animate id="ring" attributeName="stroke-dashoffset" values="100;0" dur="0.6s" begin="indefinite" restart="never" fill="freeze"/>
  </circle>
  <path d="M97 76 L113 92 L145 58" fill="none" stroke="#37d07f" stroke-width="9" stroke-linecap="round" stroke-linejoin="round"
      pathLength="100" stroke-dasharray="100" stroke-dashoffset="100">
    <animate id="tick" attributeName="stroke-dashoffset" values="100;0" dur="0.3s" begin="ring.end" fill="freeze"/>
  </path>

  <!-- the burst, drawn round 0 0 -->
  <g transform="translate(120 74)">
    <path d="M55 18 L64 20 M34 47 L40 54 M0 58 L0 67 M-34 47 L-39 54 M-55 18 L-64 21 M-55 -18 L-64 -20 M-34 -47 L-40 -54 M0 -58 L0 -67 M34 -47 L39 -54 M55 -18 L64 -21" stroke="#ffd257" stroke-width="5" stroke-linecap="round" opacity="0">
      <animate id="burst" attributeName="opacity" values="1;0" dur="0.5s" begin="tick.end - 0.1s"/>
      <animateTransform attributeName="transform" type="scale" values="0.8;1.08" dur="0.5s" begin="burst.begin"/>
    </path>
  </g>

  <!-- while we wait -->
  <g fill="#8fb3ff" opacity="0">
    <circle cx="100" cy="74" r="6"/>
    <circle cx="120" cy="74" r="6"/>
    <circle cx="140" cy="74" r="6"/>
    <animate id="wait" attributeName="opacity" values="0;1;0;1;0;1;0" dur="1.8s" begin="indefinite"/>
  </g>

  <!-- the button -->
  <g id="pay">
    <rect x="55" y="148" width="130" height="40" rx="20" fill="#3f7cf4"/>
    <text x="120" y="168" font-size="18" font-weight="bold" fill="white" text-anchor="middle" dominant-baseline="central">Pay 18.00</text>
  </g>
</svg>
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/TicketsPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class TicketsPage extends UIElement {

    public TicketsPage() {
        addClass("page");

        UIText words = new UIText("2 tickets for the harbour lights");
        words.addClass("words");
        SvgElement checkout = new SvgElement("wolfquest:textures/gui/checkout.svg");
        checkout.addClass("checkout");

        append(words, checkout);

        checkout.onClick("pay", () -> {
            checkout.remove("pay");
            words.setText("Asking your bank...");
            checkout.play("wait");
        });
        // In a real app: when the bank's answer is here
        checkout.animation("wait").onEnd(() -> checkout.play("ring"));
        checkout.animation("burst").onEnd(() -> words.setText("Thank you! See you at seven."));
    }
}
```

</details>

The stylesheet is just as you got it:

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/tickets.css</code></summary>

```css
/* The last page of a shop */

.page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 16px;
    background: #171d2c;
    color: #dbe4f7;
}

.words {
    font-size: 22px;
}

.checkout {
    width: 360px;
    height: 300px;
}

#pay {
    cursor: pointer;
}
```

</details>

---

## You can now

- build a scene out of small animations that wait for each other
- start one with a click, and decide what a second click does
- play one from Java, and hear when it's over

---

## Next

You've drawn, coloured, cut, lit and moved. There's one more thing a drawing can do: *answer questions*. How long is this road? What's two thirds along it? [Lesson 22, Measuring: ask a drawing where things are](22-measuring.md) sends a car along a
road, and it always knows where it is.
