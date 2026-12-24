---
title: "Icons that change: a menu, an eye, a speaker, a battery and a sun"
description: Draw five icons that each have several states, and let CSS glide from one to the next.
sidebar_position: 4
kind: task
---

# Icons that change: a menu, an eye, a speaker, a battery and a sun

<!-- remake: python tools/studio/studio.py take svg/guides/04-icons-that-change -->

Some icons have to say how things are *right now*: whether it's muted, how full the battery is, whether the menu's open. These five are in one small window:

<p><img src="../../../images/svg/guides/04-icons-that-change/used.webp" alt="A clip of a dark window called Quick settings. The pointer presses the menu icon, whose three lines turn into a cross as a row of links opens. It presses the eye, which gets crossed out as the savings turn into dots. It drags the sound slider down, and the speaker loses its waves and then gets a cross. It presses the moon, which grows into a sun as the whole window turns light" width="640"></p>

You could make two files for each, and swap them. That works, and it's what [a play button](01-tool-icons.md#turn-play-into-pause) does. But then one picture blinks into another. When it's **one drawing whose parts move**, people see what
changed: the same three lines *are* the cross now, so pressing it again will bring the menu back.

Here's every state that you'll make:

<p><img src="../../../images/svg/guides/04-icons-that-change/states.webp" alt="Five groups of white icons. Menu: three lines, and a cross. Eye: open, and crossed out. Speaker: with a cross, with one wave, and with two waves. Battery: full, half full, and nearly empty in red. Theme: a sun, and a moon" width="880"></p>

---

## What you need

- **[Introduction to SVG](../introduction/01-introduction-to-svg.md), as far as [Lesson 8: Put the drawing on your page](../introduction/08-put-it-on-your-page.md).** That's where you gave shapes a class, and lit them up from your stylesheet with a `transition`. You'll do a lot of that here.
- **A fresh copy of [this guide's mod](../../../examples/svg/guides/04-icons-that-change/),** open in the game. Copy the whole folder to a new place, start the game from there, and open *Quick Settings* from the launcher.
- **Two places open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui`, which has the five empty drawings
  - `src/main/resources/assets/wolfquest/ui/styles/settings.css`. Your new rules go at its end

*Quick Settings* works already, but there's nothing to see where its icons go. The Java does one thing for you: **when something changes, it gives the icon a class,** such as `open` or `muted`. What that looks like is up to you.

---

## How a drawing gets a second state

It's the same three moves every time:

1. **Draw everything that any state needs,** all in one file, even if some of it is hidden at first.
2. **Give a class to each part that will change.**
3. **Write a rule for the other state, and a `transition` on the part.** The rule says where it ends up. The transition makes it glide there, and back.

All five files start with this. It's a pen that's `2` thick, on paper 24 squares wide, and it's in yours already:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
    stroke-linecap="round" stroke-linejoin="round">
```

---

## Menu to close

Three lines, each with a class for all three and one of its own. In `menu.svg`, between its two tags:

```xml
  <path class="line top-line" d="M4 6 H20"/>
  <path class="line middle-line" d="M4 12 H20"/>
  <path class="line bottom-line" d="M4 18 H20"/>
```

**How do three lines become a cross?** A cross is two lines through one point. So the top and bottom ones meet in the middle, each of them tips over, and the middle one gets out of the way:

<p><img src="../../../images/svg/guides/04-icons-that-change/menu.webp" alt="Four sheets of squared paper. Three level lines. Then arrows on the top and bottom ones, which point to the middle. Then all of them on the same level. Then the top one tipped one way and the bottom one the other, as a cross" width="880"></p>

The top line is at `6` and the middle is at `12`, so it has `6` to go. The bottom one has `6` to go the other way. At the end of `settings.css`:

```css
.menu .line {
    transform-box: fill-box;
    transform-origin: center;
    transition: translate 0.25s, rotate 0.25s, opacity 0.25s;
}

.menu.open .top-line {
    translate: 0 6px;
    rotate: 45deg;
}

.menu.open .middle-line {
    opacity: 0;
}

.menu.open .bottom-line {
    translate: 0 -6px;
    rotate: -45deg;
}
```

- **`.menu.open .top-line`** is *the top line, in a menu icon that's open*. The Java gives the drawing the class `menu`, and adds `open` when it's pressed.
- **`translate: 0 6px`** moves it down by 6. In a drawing, `6px` is six squares of its paper, however big the icon is on the screen.
- **`transform-box: fill-box` and `transform-origin: center`** make each line turn round its own middle. Without them, it would swing round the corner of the paper.

**You should see:** three lines at the top left of the window. Press them, and they fold into a cross while a row of links opens below. Press the cross, and it unfolds.

**If you don't:** if you get a cross that isn't in the middle, look at the two `translate`s. One is `6px`, and the other is `-6px`.

---

## Show to hide

An open eye means *you can see it*, and a crossed-out eye means *you can't*. In `eye.svg`:

```xml
  <path d="M2 12 C5 7 8 5 12 5 S19 7 22 12 C19 17 16 19 12 19 S5 17 2 12 Z"/>
  <circle cx="12" cy="12" r="3"/>
  <path class="slash" d="M4 20 L20 4" pathLength="1" stroke-dasharray="1"/>
```

The first path is the eye's edge: over the top from corner to corner, then back underneath. Its `S` is a letter you may not have met. It's a `C` that carries on smoothly from the curve before it, so it needs one point fewer. The circle is the
eye's middle. Then comes the line that crosses it out, and that's the one that has to come and go.

It could fade in. It's nicer if it's **drawn**, from one end to the other, as you'd do it with a pen. That's what the last two attributes are for:

- **`pathLength="1"`** says *call the whole line 1*, so you don't have to know how long it is.
- **`stroke-dasharray="1"`** makes it a dashed line, whose dashes are `1` long, with gaps of `1`. One dash covers the whole line, so it looks like an ordinary one.

Now `stroke-dashoffset` can slide that dash along. At `0` it covers the line. At `1` it's slid right off the end, and the gap covers the line:

<p><img src="../../../images/svg/guides/04-icons-that-change/eye.webp" alt="Four sheets with the eye. In the first, stroke-dashoffset is 1, and there's no line. At 0.6 the line has started, from the lower left. At 0.3 it's most of the way across. At 0 it goes right across the eye" width="880"></p>

```css
.eye .slash {
    stroke-dashoffset: 1;
    transition: stroke-dashoffset 0.25s;
}

.eye.off .slash {
    stroke-dashoffset: 0;
}
```

**You should see:** an open eye beside *Savings*. Press it: a line is drawn across it, and the money turns into dots. [Lesson 10: Dashes](../core/10-dashes.md) uses the same slide for a ring that fills up.

**If you don't:** if the line's always there, check `pathLength`, with its capital `L`. Without it, `1` is one square of the paper, and you'd see a row of small dashes.

---

## Volume

This one has three states, for silent, quiet and loud. Draw all of it at once in `volume.svg`: the speaker, two waves, and a cross.

```xml
  <path d="M3 9 H7 L12 5 V19 L7 15 H3 Z" fill="currentColor"/>
  <path class="wave near" d="M15.5 9 A4.5 4.5 0 0 1 15.5 15"/>
  <path class="wave far" d="M18.5 6 A9 9 0 0 1 18.5 18"/>
  <path class="cross" d="M16 9.5 L21 14.5 M21 9.5 L16 14.5"/>
```

It's a mess, because everything shows. **So hide whatever comes and goes, then let each state bring back what it needs:**

<p><img src="../../../images/svg/guides/04-icons-that-change/volume.webp" alt="Four sheets. A speaker with two waves and a cross on top of each other. Muted: the speaker and the cross. Quiet: the speaker and one wave. Loud: the speaker and two waves" width="880"></p>

```css
.volume .wave, .volume .cross {
    opacity: 0;
    transition: opacity 0.2s;
}

.volume.quiet .near, .volume.loud .far, .volume.muted .cross {
    opacity: 1;
}
```

The Java looks at the slider, and gives the icon its classes. A loud one is `quiet` *and* `loud`, so it has both waves:

```java
private void setVolume(float level) {
    volume.toggleClass("muted", level == 0);
    volume.toggleClass("quiet", level > 0);
    volume.toggleClass("loud", level >= 50);
}
```

**You should see:** a speaker with two waves. Drag the slider to the left: one wave fades, and at the very end a cross takes the place of the other.

**If you don't:** if a wave never shows, it has lost one of its two classes. It needs `wave` so that it can hide, and its own name so that it can come back.

---

## Battery

The others switch from one state to another. A battery can be *anywhere* between empty and full, so a class for each amount won't do. **It needs a number.**

In `battery.svg`, draw the case, the small knob on its end, and the charge inside:

```xml
  <rect x="2" y="7" width="17" height="10" rx="3"/>
  <path d="M22.5 11 V13"/>
  <rect class="charge" x="5" y="10" width="11" height="4" rx="1" fill="currentColor" stroke="none"/>
```

**Why `stroke="none"`?** The pen on the first line of the file draws a thick line round *everything*. That's right for the case, and it would make the charge too fat. So it's switched off for that one shape.

A full charge is `11` wide. So half is `5.5`, and *any* amount is that much of `11`. CSS can do that sum:

<!-- sets --charge: 0.6 -->

```css
.battery .charge {
    width: calc(var(--charge) * 11px);
    transition: width 0.4s, fill 0.4s;
}

.battery.low .charge {
    fill: #ff5a52;
}
```

`--charge` is a [variable](../../css/core/13-variables.md#let-java-choose-a-value) that the Java sets, from `0` for empty to `1` for full. It adds the class `low` as well, at 20 percent or less:

```java
battery.setVariable("--charge", "" + level / 100f);
battery.toggleClass("low", level <= 20);
```

A variable's value is always text, and `"" +` turns the number into some.

<p><img src="../../../images/svg/guides/04-icons-that-change/battery.webp" alt="Four sheets with the battery. The empty case. Then with --charge at 1, its inside is full. At 0.6 a bit more than half is filled. At 0.2 there's a short red block at its left end" width="880"></p>

**You should see:** a battery that's a bit more than half full, beside `60%`. Press **Use it** twice. The charge slides down, and turns red.

**If you don't:** if it's always full, look for `--charge` in your rule. It has two hyphens, and it's spelled the same in both places.

**The red isn't enough by itself.** Some people can't tell it from green, so the number's there too.

---

## Sun to moon

A moon is a disc with a bite out of it. A sun is a smaller disc with rays round it. So this has three moving parts: **the disc, the bite and the rays.**

The bite comes from a mask, as it does on [the bell in page 2](02-status-icons.md#bell): white shows a part of the drawing, and black hides it. In `theme.svg`:

```xml
  <mask id="all-but-the-shadow">
    <rect width="24" height="24" fill="white" stroke="none"/>
    <circle class="shadow" cx="16" cy="8" r="7" fill="black" stroke="none"/>
  </mask>
  <g mask="url(#all-but-the-shadow)">
    <circle class="ball" cx="12" cy="12" r="5" fill="currentColor" stroke="none"/>
  </g>
  <path class="rays" d="M12 2 V3.5 M12 20.5 V22 M2 12 H3.5 M20.5 12 H22 M5 5 L6 6 M18 18 L19 19 M19 5 L18 6 M6 18 L5 19"/>
```

Everything but the rays is solid, so it has `stroke="none"`, as the battery's charge does. There are eight rays in one path, so they can turn together. Now the two states. For a sun, the bite waits outside the disc, up and to the right:

```css
.theme .ball {
    r: 5px;
    transition: r 0.4s;
}

.theme .shadow {
    translate: 12px -12px;
    transition: translate 0.4s;
}

.theme .rays {
    transform-origin: 12px 12px;
    transition: scale 0.4s, rotate 0.4s, opacity 0.4s;
}
```

At night the disc grows, the bite slides in, and the rays shrink, turn and fade:

```css
.theme.night .ball {
    r: 9px;
}

.theme.night .shadow {
    translate: 0 0;
}

.theme.night .rays {
    scale: 0.4;
    rotate: 45deg;
    opacity: 0;
}
```

<p><img src="../../../images/svg/guides/04-icons-that-change/theme.webp" alt="Four moments of one change on squared paper, with the mask's black disc drawn as a dashed circle. At first a sun, with the dashed circle outside it. Then the disc is bigger, the rays are smaller and fainter, and the circle touches it. Then it takes a bite. At last a moon, with no rays" width="880"></p>

**Nothing here is hard by itself.** There are three small changes, and each of them is something you've done on this page. They look clever because they happen *together*, in the same `0.4s`.

**You should see:** a moon beside *Dark mode*. Press it: it swells into a sun, and the whole window goes light.

**If you don't:** if the moon has no bite, check that the group says `mask="url(#all-but-the-shadow)"`, with the same name as the mask's `id`.

---

## Use them in your own app

- **Put each one in with `new SvgElement(...)`.** CSS can't reach inside an `overlay` or a `background`, so there the icon would stay in its first state for ever.
- **Give the class to the drawing, and write its rules from there,** such as `.menu.open .top-line`. Then two of the same icon on one page can be in different states.
- **Set the first state without a movement.** The Java calls `setVolume(70)` while it builds the page, so nothing slides about as the window opens.
- **Keep it quick.** `0.2s` to `0.4s` is long enough to follow, and short enough that nobody waits. The window has done its work already while the icon's still moving.

All of it, with the rest of the Java, is in the [finished mod](../../../examples/svg/guides/04-icons-that-change-finished/).

---

## More icons like these

Every one of these is a few parts and a class:

<p><img src="../../../images/svg/guides/04-icons-that-change/more.webp" alt="Six more icons, each in its two states. A padlock that's shut, and open. A heart that's empty, and full. A folder arrow that points right, and down. A microphone, and one that's crossed out. A star with no fill, and a gold one. A signal with one of its four bars lit, and with all four" width="880"></p>

| Icon | What changes |
|---|---|
| **lock** | the bow on top: `rotate: 20deg`, round the end of its right leg |
| **like** | a second, filled heart on top, from `scale: 0` to `1` |
| **unfold** | the whole arrow: `rotate: 90deg` |
| **microphone** | the eye's line again |
| **star** | `fill`, from `transparent` to `gold` |
| **signal** | the `opacity` of each bar, with a class for each strength |

---

## If it looks wrong

| What you see | What to look for |
|---|---|
| **it jumps instead of gliding** | the `transition` has to be on the part *before* it changes, so on `.menu .line` and not only on `.menu.open .line` |
| **a part flies in from the corner** | `transform-origin` is missing |
| **it's stuck in its first state** | the class. Press the button, and check that your rule has no space in `.menu.open` |
| **every state shows at once** | the rule that hides the parts isn't there, or it has another class than the file |

---

## Next

Everything here waited for somebody to press it. [Page 5: Animated icons: a live dot, music bars, a bell, copy and download](05-animated-icons.md) has icons that move by themselves, and icons with a whole little story to tell.
