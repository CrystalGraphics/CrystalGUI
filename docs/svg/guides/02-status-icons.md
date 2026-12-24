---
title: "Status icons: tick, error, info, warning and a bell"
description: Draw five solid icons that say what happened at a glance, and use them in a list of messages.
sidebar_position: 2
kind: task
---

# Status icons: tick, error, info, warning and a bell

<!-- remake: python tools/studio/studio.py take svg/guides/02-status-icons -->

A **status icon** says how something went: it worked, it didn't, or it needs you. You'll draw the four that go beside a message, and the bell that says there
are any:

<p><img src="../../../images/svg/guides/02-status-icons/used.webp" alt="A clip of a window called Messages. It has a bell with a red dot, and four messages: a green tick by Everything's backed up, a blue i by A new version is ready, an orange triangle by Nearly out of space, and a red circle by Can't reach the server. The pointer presses OK on each one. When the last is gone, the red dot shrinks away and the bell is whole" width="760"></p>

You'd want them beside any message, on a form that somebody's filled in wrong, or on a row in a list. People see a shape and its colour long before they've read the words. So these are the opposite of
[tool icons](01-tool-icons.md): not thin lines that keep quiet, but **solid shapes with a white mark on them**.

<p><img src="../../../images/svg/guides/02-status-icons/five.webp" alt="The five icons, big, on squared paper: a green disc with a white tick, a red disc with an exclamation mark, a blue disc with an i, an orange triangle with an exclamation mark, and a dark bell with a red dot" width="880"></p>

---

## What you need

- **[Introduction to SVG](../introduction/01-introduction-to-svg.md), as far as [Lesson 7: Colours and gradients](../introduction/07-colours-and-gradients.md).** You don't need the guide before this one.
- **A fresh copy of [this guide's mod](../../../examples/svg/guides/02-status-icons/),** open in the game. Copy the whole folder to a new place, start the game from there, and open
  *Messages* from the launcher.
- **This folder, open in your editor:** `src/main/resources/assets/wolfquest/ui/icons`. It has five empty drawings, one for each icon.

On the left of *Messages* is the app. On the right is squared paper, with a big copy of each icon, so you can see what you're drawing. Both change when you save a file.

---

## What the five share

Every file starts with this, and it's in yours already:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 28 28" fill="currentColor">
```

- **The paper is 28 squares wide,** so its middle is at `14 14`. That's worth remembering: nearly everything here is centred on it.
- **Shapes are solid,** in `currentColor`: the colour of the element that the icon's on. So the *file* doesn't know that a tick is green. Your stylesheet says so.
- **The marks say `white` themselves,** because they stay white on every colour.

---

## Success

A disc, then a tick on top of it. In `success.svg`, between its two tags:

```xml
  <circle cx="14" cy="14" r="12"/>
  <path d="M8.5 14.5 L12.5 18.5 L19.5 10.5" fill="none" stroke="white" stroke-width="2"
      stroke-linecap="round" stroke-linejoin="round"/>
```

<p><img src="../../../images/svg/guides/02-status-icons/success.webp" alt="Two sheets of squared paper. On the first is a green disc. On the second, there's a white tick on it" width="440"></p>

The disc is `12` from its middle to its edge, which leaves `2` squares of paper round it. The tick goes down for `4` and up for `8`: **a tick's second half is about twice as long as
its first.** Make them the same, and it's a V.

The path has `fill="none"`, because a tick is only a line. Without it, the space between its two halves would be filled in as well. On this disc you'd never notice, since it would be green on green. On anything else you would.

**You should see:** a green disc with a white tick, on its sheet and beside *Everything's backed up*.

**If you don't:** if the disc is there with no tick, check that the path comes *after* the circle. What's later in the file is in front.

---

## Error

The same disc, with an exclamation mark. That's a short thick line, and a dot. In `error.svg`:

```xml
  <circle cx="14" cy="14" r="12"/>
  <path d="M14 8 V14" stroke="white" stroke-width="2" stroke-linecap="round"/>
  <circle cx="14" cy="19.5" r="1.5" fill="white"/>
```

<p><img src="../../../images/svg/guides/02-status-icons/error.webp" alt="Three sheets. A red disc, then the disc with a short upright white line, then with a white dot under the line" width="660"></p>

Everything has `14` across, so it's all on one upright line down the middle. The dot is a little wider than the line, `3` against `2`. When they're exactly as wide, the dot looks too small.

**You should see:** a red disc beside *Can't reach the server*.

> **Change it:** it doesn't have to be a disc. Take the first line out, and put `<rect x="2" y="2" width="24" height="24" rx="6"/>` there. The mark doesn't have to move, because `14 14` is the middle of both.

---

## Info

Look at the mark you've drawn. A line, and a dot under it. **What do you get if you turn it upside down?**

An *i*. So `info.svg` has the same three shapes, and only two of its numbers change places:

```xml
  <circle cx="14" cy="14" r="12"/>
  <path d="M14 14 V20" stroke="white" stroke-width="2" stroke-linecap="round"/>
  <circle cx="14" cy="8.5" r="1.5" fill="white"/>
```

<p><img src="../../../images/svg/guides/02-status-icons/info.webp" alt="The red error disc and the blue info disc beside each other. A dashed line goes across the middle of both. In the first, the dot is below the line. In the second, it's as far above it" width="440"></p>

The dot was `5.5` below the middle, at `19.5`. Now it's `5.5` above it, at `8.5`. The line went from `8` to `14`, and now it goes from `14` to `20`.

**You should see:** a blue disc beside *A new version is ready*.

---

## Warning

A warning is a triangle everywhere: on road signs, on machines, on screens. Somebody who can't tell red from green still knows it by its shape. Start with the plainest one there is, in
`warning.svg`:

```xml
  <path d="M14 3.5 L25.5 23.5 H2.5 Z"/>
```

Save it. It has the right shape, but its corners could take an eye out, and the other icons are round.

You could give each corner an arc of its own. **There's a quicker way: draw a thick line round it, in the same colour, with round corners.**

```xml
  <path d="M14 3.5 L25.5 23.5 H2.5 Z" stroke="currentColor" stroke-width="3" stroke-linejoin="round"/>
```

<p><img src="../../../images/svg/guides/02-status-icons/warning.webp" alt="Four sheets. An orange triangle with sharp corners. The same triangle in pale orange with a dark line round it, whose corners are round. The two in one colour, so the triangle has round corners. Then the finished icon, with a white exclamation mark" width="880"></p>

The second picture shows what's going on, with the line in a darker colour. The line is `3` thick, so it reaches `1.5` outwards, and `stroke-linejoin="round"` rounds it off at each corner. In one colour,
nobody can tell that there are two things there.

Then it needs its mark. It's the one from `error.svg`, moved down by `1`. A triangle is widest at the bottom, so that's where there's room:

```xml
  <path d="M14 9 V15" stroke="white" stroke-width="2" stroke-linecap="round"/>
  <circle cx="14" cy="20.5" r="1.5" fill="white"/>
```

**You should see:** an orange triangle with soft corners beside *Nearly out of space*.

**If you don't:** if the corners are still sharp, look for `stroke-linejoin` on the triangle, and not on the mark.

> **Change it:** what does a thicker line do? Guess, then make the `3` a `5`. The corners get rounder, and the whole triangle gets bigger, because the line reaches further out.

**Remember this one.** It rounds the corners of *any* shape made of straight lines: a star, an arrow, a play button.

---

## Bell

The last one has a trick in it that you'll see on every phone, once you know to look.

Start with the bell. Its left side is one curve, and `V` and `L` take it down and out to the rim. The right side is the same, coming back. In `bell.svg`:

```xml
  <path d="M14 2.5 C9 2.5 6 6.5 6 11.5 V17 L3.5 21.5 H24.5 L22 17 V11.5 C22 6.5 19 2.5 14 2.5 Z"/>
  <path d="M10.5 23.5 A3.5 3.5 0 0 0 17.5 23.5 Z"/>
```

The second path is what hangs out at the bottom: half a circle, flat side up.

**The two sides are mirrors.** `6` on the left is `8` from the middle, and so is `22` on the right. That's how to draw anything with two equal sides: draw one, then count the same number of
squares the other way.

Now the dot that says there's something new:

```xml
  <circle cx="20.5" cy="7.5" r="4.5" fill="#ff4d4f"/>
```

It works, but the dot is stuck to the bell. At a small size, they run together into one lump. **Good ones have a thin gap all the way round the dot,** as if somebody had taken a bite out of the bell:

<p><img src="../../../images/svg/guides/02-status-icons/bell.webp" alt="Four sheets. A dark bell with a half circle under it. The bell with a red dot over its top right corner. Then what's in the mask: a white square with a black disc in it. Then the finished bell, with a clear gap round the dot, and the squared paper shows through the gap" width="880"></p>

You could draw a ring in the colour of the page. But then the icon only works on that one page. To take a real bite out of it, use a **mask**: a second drawing that says which parts of
the first one show. **White shows it, and black hides it.** This one's in the third picture: all white, with a black disc where the dot goes, `2` bigger than the dot.

Put the bell in a group that uses the mask. The whole of `bell.svg` is now:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 28 28" fill="currentColor">
  <mask id="around-the-dot">
    <rect width="28" height="28" fill="white"/>
    <circle class="bite" cx="20.5" cy="7.5" r="6.5" fill="black"/>
  </mask>
  <g mask="url(#around-the-dot)">
    <path d="M14 2.5 C9 2.5 6 6.5 6 11.5 V17 L3.5 21.5 H24.5 L22 17 V11.5 C22 6.5 19 2.5 14 2.5 Z"/>
    <path d="M10.5 23.5 A3.5 3.5 0 0 0 17.5 23.5 Z"/>
  </g>
  <circle class="dot" cx="20.5" cy="7.5" r="4.5" fill="#ff4d4f"/>
</svg>
```

Like a gradient, a mask is never drawn itself. It waits until something asks for it by name, with `url(#around-the-dot)`. The dot isn't in the group, so nothing takes a bite out of *it*. The two classes, `dot` and `bite`, are for [later on this page](#take-the-dot-away). [Lesson 14: Masks](../core/14-masks.md) has everything else a mask can do.

**You should see:** a bell at the top of the window, with a red dot and a clean gap round it.

**If you don't:**

- **The bell's gone, and the dot's still there:** the white rectangle is missing. Where a mask has nothing in it, nothing shows.
- **There's no gap:** the name has to be the same twice: `id="around-the-dot"`, and `url(#around-the-dot)`.

> **Change it:** put the dot on the *left* of the bell. It's `20.5` from the left edge now, and the paper is `28` wide. So what's its `cx` on the other side?
>
> <details>
> <summary>Check your number</summary>
>
> It has to be as far from the left as it was from the right, and `28` minus `20.5` is `7.5`. Change it in **both** circles, or the bite stays behind.
>
> </details>

Here are all three changes:

<p><img src="../../../images/svg/guides/02-status-icons/changes.webp" alt="Three icons on squared paper: the white exclamation mark on a red square with round corners, an orange triangle that's bigger and has rounder corners, and the bell with its red dot and the gap on its left side" width="660"></p>

---

## Use them in your own app

### Give each kind its colour

A class for each kind chooses both its icon and its colour. This is from `messages.css`:

```css
.success {
    color: #1f9d5b;
    overlay: icon("wolfquest:success");
}

.warning {
    color: #e08600;
    overlay: icon("wolfquest:warning");
}
```

Then a message only has to say what kind it is: `icon.addClass("warning")`.

**Keep to these four meanings,** because people know them already:

| Icon | Means | Say with it |
|---|---|---|
| green tick | it worked | nothing more, most of the time |
| blue *i* | good to know | what's new, or what changed |
| orange triangle | it still works, and it might not soon | what they can do about it |
| red disc | it didn't work | what happens next: *Trying again in 30 seconds* |

### Take the dot away

The bell is an [SvgElement](../reference/java.md), and not an `overlay`, so your CSS can reach the shapes inside it. When nothing's unread, the Java gives it the class `quiet`:

```java
bell.toggleClass("quiet", unread == 0);
```

```css
.bell .dot, .bell .bite {
    transform-origin: 20.5px 7.5px;
    transition: scale 0.2s;
}

.bell.quiet .dot, .bell.quiet .bite {
    scale: 0;
}
```

**Both of them shrink to nothing:** the dot, and the black disc in the mask that made room for it. So the bell closes up as the dot goes. `transform-origin` is the middle of the dot. Without it, they'd shrink towards the
top left corner of the drawing.

Press **OK** on all four messages to see it. All of it is in the [finished mod](../../../examples/svg/guides/02-status-icons-finished/).

---

## More icons like these

The same few shapes make most of the others that you'll need:

<p><img src="../../../images/svg/guides/02-status-icons/more.webp" alt="Eight more icons on squared paper: a grey disc with a white cross for stopped, a purple one with a clock's hands for waiting, a red one with a white bar for no entry, an orange one with two bars for paused, a green shield with a tick for safe, a gold star for favourite, a dark padlock for locked, and a red disc with the number 3 for three new" width="880"></p>

<details>
<summary>The code of these eight</summary>

Each goes in the same file, between `<svg … viewBox="0 0 28 28" fill="currentColor">` and `</svg>`:

**stopped**, in `#667085`:

```xml
  <circle cx="14" cy="14" r="12"/>
  <path d="M10 10 L18 18 M18 10 L10 18" stroke="white" stroke-width="2" stroke-linecap="round"/>
```

**waiting**, in `#7a5af8`:

```xml
  <circle cx="14" cy="14" r="12"/>
  <path d="M14 7.5 V14 L18 17" fill="none" stroke="white" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
```

**no entry**, in `#d93a3a`:

```xml
  <circle cx="14" cy="14" r="12"/>
  <path d="M8.5 14 H19.5" stroke="white" stroke-width="4" stroke-linecap="round"/>
```

**paused**, in `#e08600`:

```xml
  <circle cx="14" cy="14" r="12"/>
  <path d="M11 9.5 V18.5 M17 9.5 V18.5" stroke="white" stroke-width="3" stroke-linecap="round"/>
```

**safe**, in `#1f9d5b`:

```xml
  <path d="M14 2 L24 6 V13 C24 19.5 20 24 14 26.5 C8 24 4 19.5 4 13 V6 Z"/>
  <path d="M9 14 L12.5 17.5 L19 10.5" fill="none" stroke="white" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
```

**favourite**, in `#e5a400`:

```xml
  <path d="M14 4 L16.9 10.5 L24 11.3 L18.7 16 L20.2 23 L14 19.4 L7.8 23 L9.3 16 L4 11.3 L11.1 10.5 Z" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/>
```

**locked**, in `#344054`:

```xml
  <rect x="5" y="12" width="18" height="13" rx="3"/>
  <path d="M9 12 V8.5 A5 5 0 0 1 19 8.5 V12" fill="none" stroke="currentColor" stroke-width="3"/>
  <path d="M14 17 V20" stroke="white" stroke-width="2.5" stroke-linecap="round"/>
```

**three new**, in `#d93a3a`:

```xml
  <circle cx="14" cy="14" r="12"/>
  <text x="14" y="14" font-size="16" font-weight="bold" fill="white" text-anchor="middle" dominant-baseline="central">3</text>
```

</details>

CrystalGUI has its own `status/success`, `status/error`, `status/info` and `status/warning`. [Its icons](../../css/reference/images/icons.md#status) are all on one page.

---

## If it looks wrong

| What you see | What to look for |
|---|---|
| **a white disc with nothing on it** | the element has no `color` of its own, and its text is white. Give its class a `color` |
| **the mark isn't in the middle** | an `x` that isn't `14` |
| **the dot shrinks into a corner** | `transform-origin` has to be the dot's `cx` and `cy`, each with `px` |
| **fine when big, mush when small** | too much detail. At `16px` there's only room for one mark |

---

## Next

A disc in one colour is flat, and for a message that's right. For something that people are meant to *want*, it isn't. [Page 3: Game rewards: a coin, a key, a gem, a shield and a chest](03-game-rewards.md) shows how three shades of
one colour turn a flat shape into gold.
