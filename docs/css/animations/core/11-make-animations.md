---
title: "Make animations in Java: animate(), for when only Java knows where"
description: Send treasure flying from a chest into a backpack, with element.animate(), the browser's own way to play a movement from code.
sidebar_position: 11
kind: lesson
---

# Make animations in Java: animate(), for when only Java knows where

<!-- remake: python tools/studio/studio.py take css/animations/core/11-make-animations -->

You press a ruby in a chest, and it's in your backpack. But *you* pressed it. You were looking at the ruby, and now it's gone. Did you get it? Where?

A movement can answer that, in half a second:

<p><img src="../../../../images/css/animations/core/11-make-animations/opening.webp" alt="A clip of a wooden chest with six things in it: a key, a potion, a ruby, a map, a lantern and a purse. Three of them are pressed quickly. Each flies in an arc down to a backpack, all three in the air at once, and the backpack bobs and counts up as each one lands" width="560"></p>

Could you write that with `@keyframes`? From where, though? The ruby's in one place and the key's in another, and in a bigger window they're both somewhere else. When you write the CSS, nobody knows yet. When somebody presses, Java does.

**Get ready to:**

- play a movement from Java, in one line
- send something from wherever it is to wherever it has to go
- make it fly in an arc, and land with a bump
- send six at once

---

## Where you'd use it

<p><img src="../../../../images/css/animations/core/11-make-animations/uses.webp" alt="A clip of six small UIs: a jacket that flies into a shop's basket, a file that's dropped into a folder, a message that rises from its text box into the chat, a card that's dealt across a table to its seat, a damage number that jumps up from a monster, and a heart that floats up over a video" width="866"></p>

---

## The same keyframes, made in Java

You know how to draw a movement: the places in it, and how long it takes. In Java, it's the same two things. Here's one movement, written three times:

<p><img src="../../../../images/css/animations/core/11-make-animations/three.webp" alt="One movement in three languages, with the same part in the same colour in each. CSS: keyframes from translate 0 0 to translate 200px 0, and 0.4s. JavaScript: ruby.animate with a list of two translates, and 400. CrystalGUI's Java: ruby.animate with 400, Keyframe.at(0) and Keyframe.at(1), each with a translate" width="866"></p>

The one in the middle is what a browser does, in JavaScript. Ours is the same thing under the same name. And it gives you an `Animation`, to pause or rewind as in [Lesson 10](10-control-animations.md).

---

## What you need

- **[Lesson 5: Keyframes: draw a movement that plays by itself](05-keyframes.md), read.** [Lesson 10: Control animations from Java: pause, rewind and hear the end](10-control-animations.md) helps, too, but you can do without it.
- **A fresh copy of [this lesson's mod](../../../../examples/css/animations/core/11-make-animations/),** open in the game. Copy the whole folder to a new place, such as
  `my-chest`, start the game from there, and open *A chest* from the launcher.
- **`src/main/java/com/example/mymod/ChestPage.java`,** open in your editor. Everything happens in there. Start the game again after each step.

### What's in the mod

A chest with six things, a backpack with a `0` on it, and two buttons:

<p><img src="../../../../images/css/animations/core/11-make-animations/start.webp" alt="The window A chest. A wooden chest holds six dark compartments with a key, a potion, a ruby, a map, a lantern and a purse. Under it are a brown backpack with a 0 on it, and two buttons, Take all and Fill it again" width="560"></p>

When somebody presses something in the chest, the mod calls **`take(name)`**, and the name is `"ruby"`, for example. It's empty, and you'll fill it. These are there for you to use:

| In the file | What it is |
|---|---|
| `left.get(name)` | the thing itself, in its place in the chest |
| `bag`, `count` | the backpack, and the number on it |
| `takeOut(name)` | empties that place in the chest |
| `px(spot)` | writes a spot the way CSS wants it: `120px 80px` |

---

## The number

### 1. Let the number flash

Let's begin small, with the number. Two more imports go at the top of the file:

```java
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Keyframe;
```

And this goes in `take`:

```java
    private void take(String name) {
        landed();
    }

    /** One more thing is in the backpack. */
    private void landed() {
        carried++;
        count.setText("" + carried);
        count.animate(600,
                Keyframe.at(0).set("background", "#ffd257").set("scale", "1.5"),
                Keyframe.at(1).set("background", "#16131c").set("scale", "1"));
    }
```

- **`count.animate(…)`** plays a movement on the number.
- **`600`** is how long it takes. In Java it's always milliseconds: `600` is `0.6s`.
- **`Keyframe.at(0)`** is the start, and **`Keyframe.at(1)`** is the end. Halfway would be `Keyframe.at(0.5)`. In CSS, that's `0%`, `100%` and `50%`.
- **`.set("scale", "1.5")`** is one line of CSS: the property, and its value. You can put as many of them after each other as you like.

**You should see:** press the ruby, and the number goes up with a yellow flash. Press it again and again, and it flashes every time.

<p><img src="../../../../images/css/animations/core/11-make-animations/step-1.webp" alt="A clip of the chest. The ruby is pressed three times. Each time, the number on the backpack goes up by one, and flashes yellow and large before it settles" width="560"></p>

**If you don't:** if the number changes and nothing flashes, the `animate` lines aren't in `landed()`. If the game doesn't start, look at the quotes: the property and the value each have their own.

**What did it leave behind? Nothing.** In CSS, a flash like this needs a class, and [the class has to come off again](06-timing.md#9-take-the-class-off-when-its-over) before it can flash twice. Here there's no class. When the movement's over, it's gone.

---

## From here to there

### 2. Send a ruby over

What flies isn't the ruby in the chest. It's a **copy** of its picture, which lies in front of everything. The mod's stylesheet has a class for it, `flying`. It's as big as the ruby, it takes up no room, and it doesn't get in the way of the pointer.

Where does it start? In the middle of the ruby. Where does it go? To the middle of the backpack. Ask them:

```java
    private void take(String name) {
        Vector2f from = left.get(name).centreIn(this);
        Vector2f to = bag.centreIn(this);
        takeOut(name);

        UIElement copy = box("flying " + name);
        append(copy);
        copy.animate(450,
                Keyframe.at(0).set("translate", px(from)),
                Keyframe.at(1).set("translate", px(to)));
        landed();
    }
```

- **`left.get(name).centreIn(this)`** is *where's your middle, measured from the corner of this page?* You get an `x` and a `y`, in a `Vector2f`.
- **`bag.centreIn(this)`** is the same for the backpack. They're both measured from the same corner. That's why you can go from the one to the other.
- **`box("flying " + name)`** makes an element with the classes `flying` and, say, `ruby`. The second one gives it its picture.
- Then two keyframes: *be here*, and *be there*.

**You should see:** the ruby glides into the backpack. And then a corner of a ruby sits in the top left corner of the window, and stays there. **That's right, for now.** Can you say why?

<p><img src="../../../../images/css/animations/core/11-make-animations/step-2.webp" alt="A clip of the chest. The ruby is pressed. A ruby glides in a straight line down to the backpack, and then appears in the top left corner of the window, cut off by its edges, and stays there" width="560"></p>

**If you don't:** if there's no ruby at all, look at the space in `"flying "`. Without it, the class is `flyingruby`.

The movement's over, so it left nothing behind. The copy is where its CSS has it: in the corner. The *movement* cleans up after itself. The *copy* is yours.

---

### 3. Clean up when it lands

`animate` gives you something back: the **`Animation`** itself. It can tell you when it's over, with **`onFinish`**. And look at the number. It goes up when you press, before the ruby's there. So let both wait for the landing. The end of `take` becomes this:

```java
        Animation flight = copy.animate(450,
                Keyframe.at(0).set("translate", px(from)),
                Keyframe.at(1).set("translate", px(to)).set("scale", "0.35"));
        flight.onFinish.connect(done -> {
            copy.removeSelf();
            landed();
        });
```

There's one more thing in it: `scale` at the end. It gets smaller on the way, and so it looks as if it goes *into* the backpack.

**You should see:** the ruby shrinks as it goes, and when it's there, the number goes up. The corner is empty.

<p><img src="../../../../images/css/animations/core/11-make-animations/step-3.webp" alt="A clip of the chest. The ruby is pressed, and glides to the backpack, getting smaller. As it arrives, it disappears, and the number flashes and becomes 1" width="560"></p>

**If you don't:** if the number goes up twice, the old `landed();` is still at the end of `take`.

In a real game, it's better this way for another reason. Perhaps the backpack's full, and the server says no. You don't want to have counted it already.

---

### 4. Throw it, don't slide it

It goes in a straight line, like a bead on a string. If you throw something, it goes up first, and then comes down. So what's an arc? It's the straight line, **plus a hop**:

```java
        copy.animate(450,
                Keyframe.at(0).set("transform", "translateY(0px)").easing("ease-out"),
                Keyframe.at(0.5).set("transform", "translateY(-90px)").easing("ease-in"),
                Keyframe.at(1).set("transform", "translateY(0px)"));
```

Put it below the flight. Now two movements play on the copy at the same time. One changes `translate`, and the other changes `transform`, so they don't get in each other's way. You saw in [Lesson 2](02-transforms.md) that both count.

**`.easing("ease-out")`** is the timing function *from this keyframe to the next*. Up, it gets slower and slower. Down, it gets faster and faster. That's what makes it look thrown.

**You should see:** an arc.

<p><img src="../../../../images/css/animations/core/11-make-animations/step-4.webp" alt="Two pictures of the chest with the ruby drawn at many moments of its flight. On the left, a straight dotted line of rubies from the chest to the backpack. On the right, the rubies go up first and then down, in an arc" width="866"></p>

**If you don't:** if it still goes straight, is this one below the flight, and on `copy`? If a press stops the app with an error, the property is `translate` in here. It has to be `transform`, because only that one knows `translateY(…)`.

---

## The landing

### 5. Give the backpack a bump

Something heavy fell into it, so the backpack should give. This goes at the end of `landed()`:

```java
        bag.animate(260,
                Keyframe.at(0.35).set("translate", "0 12px").composite(Composite.ADD),
                Keyframe.at(1).set("translate", "0 0").composite(Composite.ADD));
```

And its import:

```java
import com.crystalgui.style.animation.Composite;
```

There's no `Keyframe.at(0)`. If you leave it out, it starts from wherever the backpack is.

And what's **`Composite.ADD`**? Three things can land right after each other, while the backpack's still bobbing. Usually, the last movement wins, and the others don't count. **`ADD`** says *add mine to whatever's going on already*. Several quick ones push it further down than one.

**You should see:** a bump for each landing. By hand, you can't be quick enough to see what `ADD` is for. Here are six that land almost together, as they will after the next step:

<p><img src="../../../../images/css/animations/core/11-make-animations/step-5.webp" alt="A clip of two backpacks, close up. Six things fall into each, quickly. The one without ADD bobs the same small way each time, with a jerk. The one with ADD is pushed further down by each one, and comes back up smoothly" width="640"></p>

**If you don't:** if the backpack stays where it is, these lines aren't in `landed()`. If you've forgotten a `composite`, you won't see it yet. You will after step 6, when the bumps don't add up.

---

### 6. Take all of them

What's left is the button. You have a method that can send one. A loop can send six. But then they'd all go at the same moment, on top of each other. Each should wait a little longer than the one before.

So `take` needs to know how long to wait. Give it a second number:

```java
    private void take(String name, int wait) {
```

The mod's own call, in `fill()`, doesn't wait at all:

```java
                    take(name, 0);
```

A delay isn't a length. It needs a bit more than `450`: an **`EffectTiming`**, which is everything about how a movement plays. Make one before the flight, and give it to both movements in place of `450`:

```java
        EffectTiming timing = EffectTiming.of(450).delay(wait).fill(EffectTiming.Fill.BOTH);
        Animation flight = copy.animate(Arrays.asList(
                Keyframe.at(0).set("translate", px(from)),
                Keyframe.at(1).set("translate", px(to)).set("scale", "0.35")), timing);
```

```java
        copy.animate(Arrays.asList(
                Keyframe.at(0).set("transform", "translateY(0px)").easing("ease-out"),
                Keyframe.at(0.5).set("transform", "translateY(-90px)").easing("ease-in"),
                Keyframe.at(1).set("transform", "translateY(0px)")), timing);
```

- **`EffectTiming.of(450)`** is what `450` was. **`.delay(wait)`** comes on top.
- **`.fill(EffectTiming.Fill.BOTH)`** is CSS' `both`, from [lesson 6](06-timing.md). It says *show the first keyframe while you wait*. Without it, where would all the copies wait? In the corner!
- **`Arrays.asList(…)`** puts the keyframes in a list. `animate` wants them like that when there's a timing.

And the button:

```java
    private void takeAll() {
        int wait = 0;
        for (String name : LOOT) {
            if (left.containsKey(name)) {
                take(name, wait);
                wait += 90;
            }
        }
    }
```

Two imports are new:

```java
import com.crystalgui.style.animation.EffectTiming;
```

```java
import java.util.Arrays;
```

**You should see:** one after another, each on its own arc, all of them in the air together. The number runs up as they land, and the backpack sinks under the weight.

<p><img src="../../../../images/css/animations/core/11-make-animations/step-6.webp" alt="A clip of the chest. The pointer presses Take all. The key, the potion, the ruby, the map, the lantern and the purse fly one after another, each in its own arc, into the backpack. The number counts from 1 to 6, and the backpack bobs deeper and deeper" width="560"></p>

**If you don't:** if pictures wait in the corner, look for the `fill`.

**You never said where anything is.** Make the chest twice as wide, and it still works.

---

## A shake, in three lines

Now that you know `animate()`, small answers cost nearly nothing. Open *A door* from the launcher, and knock:

<p><img src="../../../../images/css/animations/core/11-make-animations/door.webp" alt="A clip of a dark brown window that asks: who goes there? In the text box is: a friend. The pointer presses Knock, and the text box shakes from side to side. It's pressed again, and it shakes again" width="420"></p>

```java
        knock.onPressed.connect(() -> password.animate(300,
                Keyframe.at(0.2).set("translate", "-8px 0"), Keyframe.at(0.4).set("translate", "8px 0"),
                Keyframe.at(0.6).set("translate", "-5px 0"), Keyframe.at(0.8).set("translate", "5px 0")));
```

It works at every press. With a class, you'd have to take it off first and wait before you could put it on again.

---

## What if it should stay?

A movement leaves nothing behind, and here that was right. Sometimes you want it to stay where it ended. There are three ways:

| What you do | When |
|---|---|
| set the style first, then animate **from** the old value | nearly always. The element really is where it looks. That's what the number does: its text has changed already, and the flash only leads up to it |
| `flight.commitStyles()` in `onFinish`, with `Fill.FORWARDS` | only the movement knows where it ended. It writes that into the element's own style |
| `Fill.FORWARDS` alone | for a moment, such as before you remove it. The movement goes on holding the element |

That last one could add up. If you moved something a hundred times, would a hundred finished movements hold it? No. When a later one holds the same properties, the earlier one is taken off. [Web Animations API](../../reference/motion/web-animations-api.md#keep-what-it-shows) has the details.

---

## CSS, or Java?

| Use | When |
|---|---|
| **a transition** | something has two looks, and goes from one to the other |
| **`@keyframes`** | you can write the movement down before the app runs |
| **`animate()`** | only Java knows the places or the numbers, or it plays every time something happens |

When both would do, choose the CSS. Somebody can restyle your app without opening your Java.

---

## Try it yourself

**Let a small `+1` float up from the backpack at each landing.**

It's a piece of text that you put in the `bag`, that goes up and fades, and that's taken away at the end. Its looks go in `chest.css`: it needs `position: absolute`, or it takes up room.

<details>
<summary>Show the answer</summary>

At the end of `landed()`:

```java
        UIText plus = new UIText("+1");
        plus.addClass("plus");
        bag.append(plus);
        plus.animate(700,
                Keyframe.at(0).set("translate", "0 0").set("opacity", "1"),
                Keyframe.at(1).set("translate", "0 -44px").set("opacity", "0"))
                .onFinish.connect(done -> plus.removeSelf());
```

And its looks, at the end of `chest.css`:

```css
.plus {
    position: absolute;
    left: 38px;
    top: -12px;
    color: #ffd257;
    font-size: 20px;
    font-weight: bold;
}
```

It's the same three things as the ruby: put it there, move it, take it away.

</details>

---

## The finished files

This is the file you changed. The rest are the same as in the mod you started with. You can also open them all in [the finished
mod](../../../../examples/css/animations/core/11-make-animations-finished/).

<details>
<summary><code>src/main/java/com/example/mymod/ChestPage.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;
import org.joml.Vector2f;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public final class ChestPage extends UIElement {

    private static final String[] LOOT = {"key", "potion", "ruby", "map", "lantern", "purse"};

    private final UIElement chest = box("chest");
    private final UIText count = new UIText("0");
    private final UIElement bag = box("bag");
    /** What's still in the chest, by its name. */
    private final Map<String, UIElement> left = new HashMap<>();
    private int carried;

    public ChestPage() {
        addClass("page");
        count.addClass("count");
        bag.append(count);

        Button all = new Button("Take all");
        all.onPressed.connect(() -> takeAll());
        Button fill = new Button("Fill it again");
        fill.onPressed.connect(() -> fill());

        append(chest, box("bottom", all, fill, bag));
        fill();
    }

    /** Somebody pressed something in the chest. Its name is "key", "potion" and so on. */
    private void take(String name, int wait) {
        Vector2f from = left.get(name).centreIn(this);
        Vector2f to = bag.centreIn(this);
        takeOut(name);

        UIElement copy = box("flying " + name);
        append(copy);
        EffectTiming timing = EffectTiming.of(450).delay(wait).fill(EffectTiming.Fill.BOTH);
        Animation flight = copy.animate(Arrays.asList(
                Keyframe.at(0).set("translate", px(from)),
                Keyframe.at(1).set("translate", px(to)).set("scale", "0.35")), timing);
        flight.onFinish.connect(done -> {
            copy.removeSelf();
            landed();
        });
        copy.animate(Arrays.asList(
                Keyframe.at(0).set("transform", "translateY(0px)").easing("ease-out"),
                Keyframe.at(0.5).set("transform", "translateY(-90px)").easing("ease-in"),
                Keyframe.at(1).set("transform", "translateY(0px)")), timing);
    }

    /** One more thing is in the backpack. */
    private void landed() {
        carried++;
        count.setText("" + carried);
        count.animate(600,
                Keyframe.at(0).set("background", "#ffd257").set("scale", "1.5"),
                Keyframe.at(1).set("background", "#16131c").set("scale", "1"));
        bag.animate(260,
                Keyframe.at(0.35).set("translate", "0 12px").composite(Composite.ADD),
                Keyframe.at(1).set("translate", "0 0").composite(Composite.ADD));
    }

    private void takeAll() {
        int wait = 0;
        for (String name : LOOT) {
            if (left.containsKey(name)) {
                take(name, wait);
                wait += 90;
            }
        }
    }

    /** Puts all six back, and empties the backpack. Not while one is still on its way. */
    private void fill() {
        boolean flying = carried + left.size() < LOOT.length;
        if (flying && !chest.children().isEmpty()) {
            return;
        }
        chest.removeAll();
        left.clear();
        for (String name : LOOT) {
            UIElement item = box("item " + name);
            item.onMouseDown.connect(press -> {
                if (left.containsKey(name)) {
                    take(name, 0);
                }
            });
            left.put(name, item);
            chest.append(item);
        }
        carried = 0;
        count.setText("0");
    }

    /** The place in the chest is empty now. */
    private void takeOut(String name) {
        left.remove(name).addClass("empty");
    }

    /** A spot, written as CSS has it: "120px 80px". */
    private static String px(Vector2f spot) {
        return spot.x + "px " + spot.y + "px";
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
<summary><code>src/main/resources/assets/mymod/ui/styles/chest.css</code></summary>

```css
/* A chest, and the backpack that everything goes into. Nothing moves yet */

.page {
    width: 100%;
    height: 100%;
    padding: 22px 26px;
    gap: 18px;
    background: radial-gradient(circle at 50% 30%, #3b3245, #16131c);
}

.chest {
    flex-direction: row;
    flex-wrap: wrap;
    align-self: center;
    gap: 14px;
    width: 410px;
    padding: 24px;
    border: 5px solid #54381f;
    border-radius: 16px;
    background: linear-gradient(#7a5230, #5f3f24);
    box-shadow: 0 10px 24px #00000080, inset 0 6px 18px #00000090;
}

.item {
    width: 108px;
    height: 100px;
    border-radius: 10px;
    background: #2a1c11;
    box-shadow: inset 0 3px 8px #000000a0;
    cursor: pointer;
}

.item::before {
    position: absolute;
    left: 24px;
    top: 20px;
    width: 60px;
    height: 60px;
    background: var(--picture) center / contain no-repeat;
    content: "";
}

.item.empty::before {
    opacity: 0;
}

.key {
    --picture: url("mymod:textures/gui/key.svg");
}

.potion {
    --picture: url("mymod:textures/gui/potion.svg");
}

.ruby {
    --picture: url("mymod:textures/gui/ruby.svg");
}

.map {
    --picture: url("mymod:textures/gui/map.svg");
}

.lantern {
    --picture: url("mymod:textures/gui/lantern.svg");
}

.purse {
    --picture: url("mymod:textures/gui/purse.svg");
}

.flying {
    position: absolute;
    left: -30px;
    top: -30px;
    width: 60px;
    height: 60px;
    z-index: 5;
    background: var(--picture) center / contain no-repeat;
    pointer-events: none;
}

.bottom {
    flex-direction: row;
    align-items: center;
    justify-content: flex-end;
    gap: 12px;
    width: 100%;
    height: 100px;
    padding-right: 49px;
}

.bottom button {
    height: 38px;
    padding: 0 18px;
    border: none;
    border-radius: 8px;
    background: #54381f;
    color: #ffe9c7;
    font-size: 16px;
}

.bag {
    position: absolute;
    left: 49px;
    top: 0;
    width: 100px;
    height: 100px;
    background: url("mymod:textures/gui/backpack.svg") center / contain no-repeat;
}

.count {
    position: absolute;
    right: -6px;
    bottom: 0;
    width: 34px;
    height: 34px;
    border-radius: 17px;
    background: #16131c;
    color: #ffffff;
    font-size: 19px;
    font-weight: bold;
    line-height: 34px;
    text-align: center;
}
```

</details>

---

## You can now

- play a movement from Java, and leave nothing behind
- send something from any element to any other
- throw it in an arc
- let quick ones add up, and slow ones wait their turn

---

## Next

Your six flights went off one after another because you counted: 90, 180, 270. What if the third thing has to wait until the second is over, and somebody wants to skip it all? [Lesson 12: Groups and sequences: play a whole scene as one](12-groups-and-sequences.md)
puts them in a row, and gives you one handle for them all.

**Use it today:** [the big reveals guide](../guides/10-big-reveals.md#confetti) throws 60 pieces of confetti with it.
