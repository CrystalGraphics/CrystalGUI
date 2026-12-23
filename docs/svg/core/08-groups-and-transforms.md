---
title: "Groups and transforms: move shapes together"
description: Build a night clock that shows the real time, and learn why a shape flies off when you turn it.
sidebar_position: 9
kind: lesson
---

# Groups and transforms: move shapes together

<!-- remake: python tools/studio/studio.py take svg/core/08-groups-and-transforms -->

You can change where a shape is by changing its numbers. But a flag on a ship on a wave has dozens of numbers, and you don't want to work them all out again each time the ship rocks. You want to say *tip the ship*, and have the flag go
with it.

That's what this lesson is about. And there's no better place to learn it than a clock, because you already know exactly how it should look:

<p><img src="../../../images/svg/core/08-groups-and-transforms/finished.webp" alt="A clip of a round clock like a night sky, with cream hands at ten past ten. A crescent moon sits upright on the end of the hour hand. A thin gold second hand goes all the way round" width="440"></p>

**Get ready to:**

- turn a shape, and find out why it flies away
- fix it with one idea that works for everything that turns
- put a moon on a hand, so that it goes wherever the hand goes
- make the clock show the real time

---

## Where you'd use it

Whenever something turns round a point, or several shapes move as one:

<p><img src="../../../images/svg/core/08-groups-and-transforms/uses.webp" alt="Six small pieces of UI: a speed dial at 84 kilometres an hour, a compass, two cogs that fit together, a wheel of prizes to spin, a radar with its beam going round, and a wind arrow that points north east" width="866"></p>

---

## The paper moves, not the shape

Imagine that each shape is drawn on its own sheet of see-through paper, the size of the whole drawing. The sheets lie on top of each other, and each one is held by **one pin, in its top left corner**.

**A `transform` moves a shape's sheet.** The shape on it goes along, because it's drawn there. It doesn't know that anything has happened.

<p><img src="../../../images/svg/core/08-groups-and-transforms/paper.webp" alt="Two pictures of a clock's square, with a sheet of blue see-through paper over it. The paper is pinned at its top left corner, with a red pin. In the first, the hand on the paper points at twelve. In the second, the paper has turned round the pin, and the hand has gone with it, down and to the left" width="860"></p>

So when you turn the sheet, it swings round its *pin*. **Nearly everything that surprises people about transforms is that pin.** Keep an eye on where it is, and you'll never be surprised.

---

## What you need

- **[Lesson 5, Build a drawing in Java: as many shapes as you have numbers](05-build-in-java.md)** helps for the last two steps. You don't need its code.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/08-groups-and-transforms/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-clock`, start the game from there, and open
  *Night clock* from the launcher.
- **Three of its files open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui/clock.svg`, the drawing
  - `src/main/resources/assets/wolfquest/ui/styles/clock.css`, the stylesheet
  - `src/main/java/com/example/wolfquest/ClockPage.java`, the page, for the last two steps

### What's in the mod

*Night clock* has a face, some stars, and one hand. It says twelve o'clock, and always will:

<p><img src="../../../images/svg/core/08-groups-and-transforms/start.webp" alt="A round, dark blue clock face with small stars, and one cream hand that points straight up" width="400"></p>

The drawing is 200 across and 200 down, so its middle is at `100 100`. This is the hand, at the end of `clock.svg`:

```xml
  <rect id="hour" x="97" y="52" width="6" height="48" rx="3" fill="#f4ead2"/>
```

It's 6 wide, and starts at 97, so half of it is on each side of the middle. It starts 52 down, and it's 48 long, so it ends in the middle.

---

## Turn a hand

### 1. Turn it, and lose it

Let's make it one o'clock. A whole turn is 360 degrees, and a clock has 12 hours, so each hour is `360 ÷ 12`, which is `30` degrees. Add a `transform` to the hand:

```xml
  <rect id="hour" x="97" y="52" width="6" height="48" rx="3" fill="#f4ead2" transform="rotate(30)"/>
```

**This won't work yet.** You've seen where the pin is, so before you save, point at the place on the screen where you think the hand will go.

**You should see:** the hand down on the left, leaning over.

<p><img src="../../../images/svg/core/08-groups-and-transforms/step-1.webp" alt="The hand isn't in the middle any more. It's lower and to the left, and leans to the right" width="400"></p>

It *has* turned by 30 degrees. But the paper turned round its corner, and took the hand away with it.

**If you don't:** if the hand hasn't moved at all, check that the `transform` is inside the tag, before the `/>`.

---

### 2. Put the pin where it should turn

A clock's hand turns round its end. So we want that end to be *on the pin*. That's two changes: draw the hand so that its end is at `0 0`, and then move the whole sheet, pin and all, to the middle of the clock.

Replace the hand with this:

```xml
  <g transform="translate(100 100)">
    <rect id="hour" x="-3" y="-48" width="6" height="48" rx="3" fill="#f4ead2"/>
  </g>
```

- **`<g>`** is a group, as you know from your potion. **`translate(100 100)`** moves its sheet 100 to the right and 100 down. So now the pin is in the middle of the clock.
- **Inside the group, `0 0` is that pin.** The hand is 6 wide, so it starts at `-3`. And it goes *up* from the pin. Down is plus here, so up is minus: `y="-48"`.

<p><img src="../../../images/svg/core/08-groups-and-transforms/pinned.webp" alt="Two pictures of the clock's square. In the first, the corner of the see-through paper, with its red pin, has moved to the middle of the clock, and the hand goes straight up from the pin. In the second, the paper has turned round the pin, and the hand leans, with its end still in the middle" width="860"></p>

The second picture is what we'll do next, and you can see that the hand stays put. It's fine that it's off the edge of its paper. There's no edge, really. You can draw as far as you like in every direction.

**You should see:** the hand back in the middle, at twelve.

**If you don't:** if it's in the top left corner of the clock, the group has no `translate`.

**This is the idea to remember: draw it round `0 0`, then move it to where it goes.** It works for hands, wheels, propellers, doors and gears.

---

### 3. Set the time to ten past ten

Now the hand can turn. What's the angle for ten o'clock, if each hour is 30?

<details>
<summary>Show the answer</summary>

`10 × 30` is `300`.

</details>

Add it to the hand. Then give the clock a longer, thinner hand for the minutes, and a round cap over the place where they meet. Those two go under it, in the same group:

```xml
  <g transform="translate(100 100)">
    <rect id="hour" x="-3" y="-48" width="6" height="48" rx="3" fill="#f4ead2" transform="rotate(300)"/>
    <rect id="minute" x="-2" y="-72" width="4" height="72" rx="2" fill="#f4ead2" transform="rotate(60)"/>
    <circle r="5" fill="#f4ead2"/>
  </g>
```

- **The minute hand's angle:** there are 60 minutes in a turn, so each one is `360 ÷ 60`, which is `6` degrees. Ten minutes is `60`.
- **The cap has no `cx` or `cy`.** Without them, a circle's middle is at `0 0`, and that's where the pin is.

**You should see:** ten past ten.

<p><img src="../../../images/svg/core/08-groups-and-transforms/step-3.webp" alt="The clock with a short hand at ten, a longer one at two, and a round cap in the middle" width="400"></p>

**If you don't:** if one of the hands is somewhere odd, it's probably outside the group.

Neither hand says anything about 100. The group does that once, for everything in it.

---

## Put something on the hand

### 4. A moon that goes with it

A night clock should have a moon, so let's put one on the end of the hour hand. If it's in a group *with* the hand, it'll go wherever the hand goes, and you'll never have to work out where that is.

Make the hour hand a group of two things. Replace its line with:

```xml
    <g id="hour" transform="rotate(300)">
      <rect x="-3" y="-48" width="6" height="48" rx="3" fill="#f4ead2"/>
      <g id="moon" transform="translate(0 -60)">
        <path d="M3 -8 A8.5 8.5 0 1 0 3 8 A7 7 0 0 1 3 -8 Z" fill="#ffe08a"/>
      </g>
    </g>
```

- **The `id` and the `rotate` are on the new group now.** So they turn everything in it.
- **The hand itself** is as it was.
- **The moon** has a group of its own. The path draws it round `0 0`, and `translate(0 -60)` moves it 60 *up*, to just past the end of the hand.

You haven't told the moon where ten o'clock is. *Up* means up **on its own paper**, and that paper is on the hand's.

**You should see:** a crescent moon on the end of the hour hand.

<p><img src="../../../images/svg/core/08-groups-and-transforms/step-4.webp" alt="The clock with a yellow crescent moon at the end of the hour hand. The moon leans over to the left, as the hand does" width="400"></p>

**If you don't:** if the moon is in the middle of the clock, its `translate` is missing.

**Try some other hours:** put `90` in the group's `rotate`, then `180`. The moon goes along, every time. Then put `300` back.

---

### 5. Stand the moon up

When you tried `180`, the moon was upside down. It's stuck to the hand, so it leans as the hand leans. It'd be nicer if it stayed upright, like the seats on a big wheel.

**Turns add up.** The hand's group turns by 300, and anything you add to the moon comes on top of that. So how far should the moon turn, to end up at 0?

By `-300`. It goes after the move, in the same `transform`:

```xml
      <g id="moon" transform="translate(0 -60) rotate(-300)">
```

**You should see:** the moon stands up straight, in the same place.

<p><img src="../../../images/svg/core/08-groups-and-transforms/step-5.webp" alt="The clock at ten past ten. The moon at the end of the hour hand stands up straight" width="400"></p>

**If you don't:** if it's further round than before, check for the minus.

---

### 6. Swap them, and see what happens

Two moves in one `transform`. Does it matter which comes first? Try it the other way round:

```xml
      <g id="moon" transform="rotate(-300) translate(0 -60)">
```

**Guess first.** Then save it.

**You should see:** the moon is still upright, but it has left the hand. It's at twelve o'clock.

<p><img src="../../../images/svg/core/08-groups-and-transforms/step-6.webp" alt="The moon stands straight up at twelve o'clock, away from the hour hand, which still points at ten" width="400"></p>

**If you don't:** if nothing changed, check that you've swapped both, brackets and all.

Read a `transform` from left to right, one move of the paper at a time, and look which way *up* is:

<p><img src="../../../images/svg/core/08-groups-and-transforms/order.webp" alt="Two rows of three small clocks. In the top row, the moon's paper starts at the middle, leaning. First it moves up along the hand, then it turns upright at the end of the hand. In the bottom row, it first turns upright in the middle, and then moves straight up, to twelve o'clock" width="870"></p>

- **Move, then turn:** *up* is along the hand, so the moon goes to the hand's end. Then it straightens up there.
- **Turn, then move:** the paper is straight again before it moves, so *up* is really up.

Both are right, and you'll want both one day. Here we want the first, so put it back: `translate(0 -60) rotate(-300)`.

---

## Bring it to life

### 7. Add a second hand

A second hand goes round and round, which is an animation. Give the drawing one more hand. It goes under the minute hand, and before the cap, so that the cap is on top:

```xml
    <rect id="second" x="-1" y="-80" width="2" height="96" rx="1" fill="#ffb02e"/>
```

This one is 96 long, and only 80 of it is above the pin. The rest sticks out at the other side, as on a real clock. And in `clock.css`:

```css
#second {
    animation: round 60s linear infinite;
}

@keyframes round {
    to {
        rotate: 360deg;
    }
}
```

You've seen all of this on your potion. It goes to `360deg`, a whole turn, in 60 seconds. **It needs no `transform-origin`,** because the hand is drawn round `0 0`, and that's what it turns round.

**You should see:** a gold hand that goes round once a minute.

<p><img src="../../../images/svg/core/08-groups-and-transforms/step-7.webp" alt="The clock with a thin gold hand that sticks out a little at the other side of the middle" width="400"></p>

**If you don't:** in CSS, an angle needs `deg`. With only `360`, nothing turns, and the log says that `rotate` was refused.

---

### 8. Let Java draw the marks

A clock needs a mark for each hour. That's twelve little rectangles, all the same, each 30 degrees further round. That's a job for a loop. First give them somewhere to go. Put this group *above* the hands in `clock.svg`:

```xml
  <!-- one mark for each hour, from Java -->
  <g id="marks" transform="translate(100 100)">
  </g>
```

Then, at the end of the constructor in `ClockPage.java`:

```java
        for (int hour = 0; hour < 12; hour++) {
            SvgShape mark = SvgShape.rect(-1.5f, -90, 3, 9);
            mark.addClass("mark");
            mark.turn(30 * hour);
            clock.append("marks", mark);
        }
```

- **`SvgShape.rect(…)`** takes the numbers in the same order as the drawing: `x`, `y`, `width` and `height`. So a mark starts 90 up, and it's 9 long. (Java wants an `f` after a number like `-1.5`.)
- **`mark.turn(30 * hour)`** is `rotate(…)`, from Java. For hour 0 it's `0`, for hour 1 it's `30`, and so on.
- **`clock.append("marks", mark)`** puts it in the group with that `id`, so the group's `translate` works for all of them.

It needs `import com.crystalgraphics.svg.element.SvgShape;`, and a colour in the stylesheet:

```css
.mark {
    fill: #d9c9a3;
}
```

**You should see:** after you've started the game again, twelve marks round the edge.

<p><img src="../../../images/svg/core/08-groups-and-transforms/step-8.webp" alt="The clock with twelve short marks round its edge, one for each hour" width="400"></p>

**If you don't:** if the marks are all in one place, at the top, the line with `turn` is missing.

---

### 9. Show the right time

All that's missing is the truth. Java knows what time it is, so let it set the hands. That means the *drawing* shouldn't any more. In `clock.svg`, take three turns out:

| Find | Make it |
|---|---|
| `<g id="hour" transform="rotate(300)">` | `<g id="hour">` |
| `<g id="moon" transform="translate(0 -60) rotate(-300)">` | `<g id="moon" transform="translate(0 -60)">` |
| `<rect id="minute" … transform="rotate(60)"/>` | the same, without its `transform` |

Your twelve marks disappear when you save it. The file is read again, and they were never in it. They'll be back when the game starts again, and
[Lesson 6, Change a drawing while it's on the screen](06-change-a-drawing.md#when-you-save-the-drawing) has a line that saves you the restart.

Now add this method under the constructor, and call it with `setTime();`, as the constructor's last line:

```java
    // Turns the hands to the time it is now
    private void setTime() {
        LocalTime now = LocalTime.now();
        int seconds = now.getSecond();
        float minutes = now.getMinute() + seconds / 60f;
        float hours = now.getHour() + minutes / 60f;

        clock.find("second").turn(6 * seconds);
        clock.find("minute").turn(6 * minutes);
        clock.find("hour").turn(30 * hours);
        clock.find("moon").turn(-30 * hours);
    }
```

- **`LocalTime.now()`** is the time on your computer. It needs `import java.time.LocalTime;`.
- **`minutes`** has the seconds in it as well, and `hours` has the minutes. At half past ten, the hour hand should be *between* ten and eleven.
- **`clock.find(…)`** is like `shape(…)`, but it finds groups as well.
- **Then come the four turns,** with the sums you know: 6 for each second and minute, 30 for each hour. The moon goes the other way, so it stands up.

`turn` keeps the `translate` that the moon has in the file, and turns it there.

That's right when you open it, and wrong a minute later. So have the other hands go round too, very slowly. In `clock.css`:

```css
#minute {
    animation: round 3600s linear infinite;
}

#hour {
    animation: round 43200s linear infinite;
}

#moon path {
    animation: round 43200s linear infinite reverse;
}
```

An hour has 3600 seconds, and twelve hours have 43,200. **The animation starts from wherever Java put the hand, because turns add up.** And `reverse` turns the moon back as fast as its hand goes on.

**You should see:** the right time, and it stays right.

<p><img src="../../../images/svg/core/08-groups-and-transforms/step-9.webp" alt="The finished clock at twenty-five to four, with the moon upright on the hour hand" width="400"></p>

**If you don't:** if it's hours out, a `rotate` is still in the file. Java's turn is added to it.

You've made a real clock, and nothing in it ever asks what time it is again.

---

## The same three groups, in space

A moon goes round a planet, which goes round a sun. You've built that already: something on the end of something that turns. Only the numbers and the colours are different:

<p><img src="../../../images/svg/core/08-groups-and-transforms/space.webp" alt="A clip of an orange sun with a blue planet going round it, and a small moon going round the planet" width="600"></p>

```xml
<svg class="space" viewBox="0 0 240 160">
  <g transform="translate(120 80)">
    <circle r="17" fill="#ffb02e"/>
    <g class="year">
      <g transform="translate(58 0)">
        <circle r="9" fill="#4d9de0"/>
        <g class="month">
          <circle cx="17" r="3.5" fill="#e6e9f0"/>
        </g>
      </g>
    </g>
  </g>
</svg>
```

```css
.year {
    animation: round 8s linear infinite;
}

.month {
    animation: round 2s linear infinite;
}

@keyframes round {
    to {
        rotate: 360deg;
    }
}
```

Read it from the outside in. The first group puts the pin in the middle. `year` turns everything in it round the sun. The next group is a planet, 58 to the right, and `month` turns the moon round *that*. It's a whole drawing of its own, so you can try it in [the starter drawing board](00-get-the-drawing-board.md).

---

## Three places to write it

| To | In the drawing | In CSS | In Java |
|---|---|---|---|
| **move** | `translate(20 0)` | `translate: 20px 0;` | `.moveTo(20, 0)` |
| **turn** | `rotate(30)` | `rotate: 30deg;` | `.turn(30)` |
| **make bigger** | `scale(2)` | `scale: 2;` | `.resize(2)` |

If a shape has more than one of them, they add up, as the hands did.

**What if a shape isn't drawn round `0 0`,** and you can't change it, such as an icon that you downloaded? In CSS, you can move the pin. You did that with the potion's heart in [Animate it](../introduction/09-animate-it.md):
`transform-box: fill-box;` and `transform-origin: center;` put the pin in the middle of the shape itself. [transform-origin](../../css/reference/motion/transforms.md#transform-origin) has the rest.

---

## Try it yourself

**Add a small mark for every minute.** There are 60 of them, thinner and shorter than the hours'. Leave out the ones where there's an hour's mark already.

Which numbers change in the loop? And how can Java tell that a minute is also an hour?

<details>
<summary>Show the answer</summary>

Each minute is 6 degrees. And `minute % 5` is what's left over when you divide by 5, so it's `0` for every fifth one:

```java
        for (int minute = 0; minute < 60; minute++) {
            if (minute % 5 != 0) {
                SvgShape mark = SvgShape.rect(-0.5f, -90, 1, 4);
                mark.addClass("mark");
                mark.turn(6 * minute);
                clock.append("marks", mark);
            }
        }
```

It goes in the constructor, after the first loop.

<p><img src="../../../images/svg/core/08-groups-and-transforms/answer.webp" alt="The clock with twelve long marks and small ones between them" width="400"></p>

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/08-groups-and-transforms-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/clock.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 200">
  <defs>
    <radialGradient id="night">
      <stop offset="0" stop-color="#2d3a78"/>
      <stop offset="1" stop-color="#121738"/>
    </radialGradient>
  </defs>

  <!-- the clock's face -->
  <circle cx="100" cy="100" r="96" fill="url(#night)" stroke="#d9c9a3" stroke-width="3"/>
  <g fill="white">
    <circle cx="48" cy="46" r="1"/>
    <circle cx="70" cy="28" r="0.7"/>
    <circle cx="150" cy="40" r="1"/>
    <circle cx="160" cy="66" r="0.7"/>
    <circle cx="36" cy="92" r="0.7"/>
    <circle cx="166" cy="118" r="1"/>
    <circle cx="142" cy="158" r="0.7"/>
    <circle cx="52" cy="142" r="1"/>
    <circle cx="84" cy="166" r="0.7"/>
    <circle cx="112" cy="150" r="0.7"/>
    <circle cx="74" cy="74" r="0.7"/>
    <circle cx="128" cy="82" r="0.7"/>
  </g>

  <!-- one mark for each hour, from Java -->
  <g id="marks" transform="translate(100 100)">
  </g>

  <!-- the hands -->
  <g transform="translate(100 100)">
    <g id="hour">
      <rect x="-3" y="-48" width="6" height="48" rx="3" fill="#f4ead2"/>
      <g id="moon" transform="translate(0 -60)">
        <path d="M3 -8 A8.5 8.5 0 1 0 3 8 A7 7 0 0 1 3 -8 Z" fill="#ffe08a"/>
      </g>
    </g>
    <rect id="minute" x="-2" y="-72" width="4" height="72" rx="2" fill="#f4ead2"/>
    <rect id="second" x="-1" y="-80" width="2" height="96" rx="1" fill="#ffb02e"/>
    <circle r="5" fill="#f4ead2"/>
  </g>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/clock.css</code></summary>

```css
/* The night clock */

.page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    background: linear-gradient(#1b2150, #0a0c1c);
}

.clock {
    width: 400px;
    height: 400px;
}

#second {
    animation: round 60s linear infinite;
}

@keyframes round {
    to {
        rotate: 360deg;
    }
}

.mark {
    fill: #d9c9a3;
}

#minute {
    animation: round 3600s linear infinite;
}

#hour {
    animation: round 43200s linear infinite;
}

#moon path {
    animation: round 43200s linear infinite reverse;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/ClockPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

import java.time.LocalTime;

public final class ClockPage extends UIElement {

    private final SvgElement clock = new SvgElement("wolfquest:textures/gui/clock.svg");

    public ClockPage() {
        addClass("page");
        clock.addClass("clock");
        append(clock);

        for (int hour = 0; hour < 12; hour++) {
            SvgShape mark = SvgShape.rect(-1.5f, -90, 3, 9);
            mark.addClass("mark");
            mark.turn(30 * hour);
            clock.append("marks", mark);
        }
        setTime();
    }

    // Turns the hands to the time it is now
    private void setTime() {
        LocalTime now = LocalTime.now();
        int seconds = now.getSecond();
        float minutes = now.getMinute() + seconds / 60f;
        float hours = now.getHour() + minutes / 60f;

        clock.find("second").turn(6 * seconds);
        clock.find("minute").turn(6 * minutes);
        clock.find("hour").turn(30 * hours);
        clock.find("moon").turn(-30 * hours);
    }
}
```

</details>

---

## You can now

- turn anything round the point where it should turn
- put one thing on another, and have it go along
- say why the order of two moves matters
- work out an angle from a number, in the drawing or in Java

---

## Next

Your twelve marks were all the same, and Java made each of them. A drawing can do that by itself: draw it once, and use it as often as you like. [Lesson 9, Reuse: draw it once, use it everywhere](09-reuse.md)
builds a skill tree from one single node.
