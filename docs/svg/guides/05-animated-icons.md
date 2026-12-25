---
title: "Animated icons: a live dot, music bars, a bell, copy and download"
description: Draw five icons that move, from a dot that pulses by itself to a download button that waits for real progress, and use them in a radio app.
sidebar_position: 5
kind: task
---

# Animated icons: a live dot, music bars, a bell, copy and download

<!-- remake: python tools/studio/studio.py take svg/guides/05-animated-icons -->

A small movement can say what a word would take too long to: *this is live*, *that one's playing*, *you've copied it*, *nearly there*. You'll make five of them, for a radio app:

<p><img src="../../../images/svg/guides/05-animated-icons/used.webp" alt="A clip of a window called Radio. A red dot pulses beside Harbour FM, and three bars bounce beside the first of four songs. The pointer presses another song, and the bars move to it. It presses the copy icon, which turns into a green tick and back. Then it presses download: the arrow drops into its tray, a green line fills the tray, a tick appears, and the bell at the top rings" width="700"></p>

**An animation should always tell people something.** If an icon would say the same standing still, let it stand still: a page where everything wiggles is hard to read. Each of these has a reason to move.

They come in two kinds. The first two never stop, and the *file* does everything. The other three wait, and your app tells them when:

| | Icon | It says | It moves |
|---|---|---|---|
| 1 | [Live dot](#live-dot) | this is happening now | always |
| 2 | [Music bars](#music-bars) | this one's playing | always |
| 3 | [Bell](#bell) | something's new | once, when your app rings it |
| 4 | [Copy to tick](#copy-to-tick) | done, you've got it | once, and then it changes back |
| 5 | [Download](#download) | how far it is, and when it's finished | as fast as your app says |

---

## What you need

- **[Introduction to SVG](../introduction/01-introduction-to-svg.md), as far as [Lesson 8: Put the drawing on your page](../introduction/08-put-it-on-your-page.md).** You'll use a class and a `transition` once, at the end. The rest of the movement is written in the files themselves, and you'll meet that from the start.
- **A fresh copy of [this guide's mod](../../../examples/svg/guides/05-animated-icons/),** open in the game. Copy the whole folder to a new place, start the game from there, and open *Radio* from the launcher.
- **These, open in your editor.** They're all in `src/main/resources/assets/wolfquest`:
  - `ui/icons`, with `live.svg` and `playing.svg`
  - `textures/gui`, with `bell.svg`, `copy.svg` and `download.svg`

All five are empty, and start with the same pen:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
    stroke-linecap="round" stroke-linejoin="round">
```

The paper is 24 squares wide. Every shape is a line, `2` thick with round ends, and nothing is filled. **`currentColor` is the colour that your CSS gives the icon.** In this app, `radio.css` makes the live dot red and the bars gold.

---

## Live dot

A solid dot, and a ring that spreads out from it and fades. First draw both of them standing still. In `live.svg`:

```xml
  <circle cx="12" cy="12" r="4" fill="currentColor" stroke="none"/>
  <circle cx="12" cy="12" r="4"/>
```

The dot is solid, so it has a `fill` of its own, and `stroke="none"` takes the pen's line off it. The ring is only the pen's line.

You can't tell them apart yet, because they're the same size. Now make it grow. **An `animate` tag goes *inside* the shape that it changes.** So the circle can't end with `/>` any more. It gets a closing tag, and the animation goes in between:

```xml
  <circle cx="12" cy="12" r="4">
    <animate attributeName="r" values="4;11" dur="1.6s" repeatCount="indefinite"/>
  </circle>
```

Read it aloud: *animate the attribute called `r`, from 4 to 11, over 1.6 seconds, and repeat it for ever.*

**You should see:** a ring that grows out of the red dot, snaps back and grows again, beside *Harbour FM*.

That snap is ugly. If the ring has faded to nothing by the time it gets to the edge, nobody sees it go back. So give it a second `animate`, under the first:

```xml
    <animate attributeName="opacity" values="1;0" dur="1.6s" repeatCount="indefinite"/>
```

<p><img src="../../../images/svg/guides/05-animated-icons/live.webp" alt="A clip of three sheets of squared paper. On the first is a still red dot. On the second, a ring grows out of the dot, and snaps back. On the third, the ring fades as it grows, so there's no snap" width="660"></p>

**Both take `1.6s`,** so they always start over together. That's the trick to every loop: end somewhere that nobody can see, or where you began.

**If you don't see it:** if the dot's there and nothing moves, check that the `animate` is between `<circle …>` and `</circle>`, and not after them.

> **Change it:** add a second ring that starts half way through the first one's turn. Copy the whole ring, and give both of the copy's `animate`s a `begin`. When should it be? Half of `1.6s` is `begin="0.8s"`.

---

## Music bars

Three bars that jump up and down. Each is a `line` from the floor at `20` up to somewhere. In `playing.svg`:

```xml
  <g stroke-width="4">
    <line x1="5" y1="20" x2="5" y2="14"/>
    <line x1="12" y1="20" x2="12" y2="5"/>
    <line x1="19" y1="20" x2="19" y2="11"/>
  </g>
```

`y2` is where the top of a bar is. **So that's the only number that has to move.** Give the first bar a list of heights to go through:

```xml
    <line x1="5" y1="20" x2="5" y2="14">
      <animate attributeName="y2" values="14;6;12;8;14" dur="1.2s" repeatCount="indefinite"/>
    </line>
```

`values` can have as many stops as you like. **The last one is the same as the first,** so the loop has no seam.

Now the other two. What happens if you give them the same `values` and the same `dur`? They'd go up and down together, like a lift. Music doesn't look like that. Give each its own heights, and **its own time**:

```xml
    <line x1="12" y1="20" x2="12" y2="5">
      <animate attributeName="y2" values="5;15;9;13;5" dur="0.9s" repeatCount="indefinite"/>
    </line>
    <line x1="19" y1="20" x2="19" y2="11">
      <animate attributeName="y2" values="11;16;7;14;9;15;11" dur="1.8s" repeatCount="indefinite"/>
    </line>
```

<p><img src="../../../images/svg/guides/05-animated-icons/playing.webp" alt="A clip of three sheets. Three still bars. Then three bars that rise and fall together. Then three that each go their own way" width="660"></p>

One goes round every `1.2` seconds, one every `0.9` and one every `1.8`. So all three are only back where they started after `3.6` seconds, and by then nobody remembers how it began.

**You should see:** gold bars that bounce beside the first song. Press another song, and they're beside that one.

**If you don't:** if a bar hangs from the top, its numbers are upside down. `0` is the top of the paper, so a *smaller* `y2` is a *taller* bar.

---

## Bell

The bell hangs still until something happens. Then it swings, less and less, and stops. Draw it first, in `bell.svg`. It's in a group, because the whole bell swings together:

```xml
  <g>
    <path d="M12 3 C8.5 3 6 5.5 6 9 V14 L4.5 18 H19.5 L18 14 V9 C18 5.5 15.5 3 12 3 Z"/>
    <path d="M10 21.5 H14"/>
  </g>
```

To turn something, there's `animateTransform`. Put it in the group, after the two paths:

```xml
    <animateTransform id="ring" attributeName="transform" type="rotate"
        values="0 12 3;14 12 3;-12 12 3;9 12 3;-6 12 3;3 12 3;0 12 3" dur="0.9s" begin="indefinite"/>
```

Each stop has three numbers: **how far it's turned, then the point it turns round.** That point is `12 3` every time, the very top of the bell, because that's what a bell hangs from. Look only at the first number of each:

> `0` · `14` · `-12` · `9` · `-6` · `3` · `0`

One way, then the other, and each swing is smaller than the one before. That's how anything that hangs comes to rest.

**`begin="indefinite"` means *don't start until you're told*,** and `id="ring"` is the name to call it by. The Java does that in one line:

```java
bell.play("ring");
```

One more thing makes it feel real. The clapper, the short line underneath, is loose. When the bell swings to the left, the clapper stays behind for a moment, on the right. So give it a movement of its own, inside its path:

```xml
    <path d="M10 21.5 H14">
      <animateTransform attributeName="transform" type="translate" values="0;3;-3;2;-2;1;0" dur="0.9s" begin="ring.begin"/>
    </path>
```

`begin="ring.begin"` is *when `ring` begins*. So your Java only starts one animation, and the other follows it.

<p><img src="../../../images/svg/guides/05-animated-icons/bell.webp" alt="A clip of three sheets with a bell, all ringing at once. The first turns round its middle, so its top slides from side to side. The second hangs still at its top and swings below it. The third does too, and its clapper lags behind" width="660"></p>

The first bell in the clip turns round `12 12`, the middle of the paper. Watch its top: it slides about, as if nobody had hung it up. That's why the point matters.

**You should see:** a bell at the top right that doesn't move. It rings when a download has finished, so you'll hear from it at the end of this page. **To see it now,** change `begin="indefinite"` to `begin="0s;ring.end + 1s"`: it rings straight away, and again a second after each time.

> **Change it:** while it's ringing by itself, turn it into an alarm. The swings can stay as they are: it only has to go twice as fast. Make both `dur`s `0.45s`, the bell's and the clapper's, or they come apart.

Then put `begin="indefinite"` back.

Here are both changes:

<p><img src="../../../images/svg/guides/05-animated-icons/changes.webp" alt="A clip of two icons on squared paper. A red dot with two rings that spread out one after the other. A bell that rings fast, again and again" width="440"></p>

---

## Copy to tick

When you copy something, nothing on the screen changes, so people press it twice to be sure. A tick in the same place says *that worked*. Then it has to become the copy icon again, ready for next time.

So it needs two drawings in one file, on top of each other. In `copy.svg`:

```xml
  <g>
    <rect x="4" y="8" width="12" height="13" rx="2.5"/>
    <path d="M8.5 4 H17 A3 3 0 0 1 20 7 V16"/>
  </g>
  <path d="M5 12.5 L10 17.5 L19.5 7" stroke="#35d08a" stroke-width="2.5" pathLength="1" stroke-dasharray="1" stroke-dashoffset="1"/>
```

The group is the two pages. The last path is the tick, and you can't see it. Its last three attributes hide it: the line is one dash that's `1` long, and `stroke-dashoffset="1"` has slid that dash right off its end. Bring it back to `0`, and the tick is drawn from one end to the other, as if with a pen.

### First, there

Two things happen: the pages fade, then the tick is drawn. The fade goes inside the group, after its last path:

```xml
    <animate id="copied" attributeName="opacity" values="1;0" dur="0.15s" begin="indefinite" fill="freeze"/>
```

It waits for your app, as the bell does. **`fill="freeze"` is new.** An animation lets go when it ends, and the shape jumps back to how it was drawn. With `freeze`, it stays where the animation left it: gone. (It has
nothing to do with a shape's colour. They only share the name.)

The tick's path ends in `/>`, so open it up, and put its own animation inside:

```xml
  <path d="M5 12.5 L10 17.5 L19.5 7" stroke="#35d08a" stroke-width="2.5" pathLength="1" stroke-dasharray="1" stroke-dashoffset="1">
    <animate id="tick" attributeName="stroke-dashoffset" values="1;0" dur="0.25s" begin="copied.end" fill="freeze"/>
  </path>
```

`begin="copied.end"` is *when `copied` is over*. Save it, and press the two pages beside a song.

**You should see:** they fade, and a green tick is drawn in their place. Then it stays there. We've gone, and we haven't come back.

### And back again

After the tick, wait a moment, so that people can see it. Then do both things the other way round. In the group, under `copied`:

```xml
    <animate id="back" attributeName="opacity" values="0;1" dur="0.2s" begin="tick.end + 1.2s" fill="freeze"/>
```

And in the tick's path, under `tick`:

```xml
    <animate attributeName="stroke-dashoffset" values="0;1" dur="0.2s" begin="back.begin" fill="freeze"/>
```

`tick.end + 1.2s` is *1.2 seconds after the tick's been drawn*. Here's the whole story, and what each part waits for:

<p><img src="../../../images/svg/guides/05-animated-icons/copy-times.webp" alt="A chart of time from 0 to 1.8 seconds with four bars. Copied: the pages fade out. Tick: the tick is drawn, when copied ends. A gap of 1.2 seconds. Back: the pages fade in, and the tick is rubbed out at the same time" width="880"></p>

**One line of Java does all of it:** `copy.play("copied")`. The file knows the rest, even how to go back.

<p><img src="../../../images/svg/guides/05-animated-icons/copy.webp" alt="A clip of the copy icon on squared paper. The two pages fade, a green tick is drawn in their place, stays for a moment and is rubbed out, and the pages come back" width="280"></p>

**You should see:** the pages turn into a tick, and back into pages, as often as you press.

**If you don't:** if the pages flash and come straight back, one of the `fill="freeze"`s is missing. If nothing happens, look at the ids: `copied`, `tick` and `back`, in lowercase, in both places.

---

## Download

The last one knows three things: that it's started, how far it is, and that it's done. You've met nearly every part of it already.

Draw it standing still first. In `download.svg`, there's a tray, a second tray exactly on top of it, an arrow in a group, and a tick that you can't see:

```xml
  <path d="M4 16 V18 A3 3 0 0 0 7 21 H17 A3 3 0 0 0 20 18 V16"/>
  <path class="bar" d="M4 16 V18 A3 3 0 0 0 7 21 H17 A3 3 0 0 0 20 18 V16" pathLength="1" stroke-dasharray="1"/>
  <g>
    <path d="M12 3 V14 M7 9.5 L12 14.5 L17 9.5"/>
  </g>
  <path d="M7 9.5 L11 13.5 L18 5.5" stroke="#35d08a" pathLength="1" stroke-dasharray="1" stroke-dashoffset="1"/>
```

### It starts

The arrow lifts a little, as you'd do before you jump, then drops into the tray and fades. These two go in the group, after the arrow:

```xml
    <animateTransform id="drop" attributeName="transform" type="translate" values="0 0;0 -2;0 5" dur="0.4s" begin="indefinite" fill="freeze"/>
    <animate attributeName="opacity" values="1;0" dur="0.2s" begin="drop.begin + 0.2s" fill="freeze"/>
```

**You should see:** press the arrow at the end of a row, and it drops into its tray. Each song can only be downloaded once, so press the next one when you want to see it again. When you've used them all, close *Radio* and open it.

### It's on its way

Only your app knows how long that takes, so no `dur` can be right. This part belongs to CSS, and a number from your Java. The second tray has the same dash as the tick, and the number slides it. Put this at the end of `ui/styles/radio.css`:

```css
.bar {
    stroke: #35d08a;
    stroke-dashoffset: calc(1 - var(--done, 0));
    transition: stroke-dashoffset 0.25s linear;
}
```

`--done` goes from `0` to `1`. At `0` the dash is right off the end, at `0.5` half of it shows, and at `1` it covers the whole tray. The `0` after the comma is for before anybody has set it. And the `transition` turns the steps between two numbers into one smooth line.

**You should see:** the arrow drops, and then the tray fills up with green, from its left end to its right.

### It's done

The tick is drawn where the arrow was. Open up its path, and put this inside:

```xml
    <animate id="done" attributeName="stroke-dashoffset" values="1;0" dur="0.25s" begin="indefinite" fill="freeze"/>
```

<p><img src="../../../images/svg/guides/05-animated-icons/download.webp" alt="Five sheets that show one download. Ready: a white arrow over a tray. Started: the arrow is lower, and half faded. Forty percent: the left side of the tray and part of its floor are green. Ninety percent: nearly all of it is green. Done: a green tray with a green tick over it" width="880"></p>

The Java has a call for each part of the story:

```java
private void startDownload() {
    if (!downloading) {
        downloading = true;
        download.play("drop");
        downloaded(0);
    }
}

// In a real app, whatever does the downloading calls this. Here, a clock pretends to be it
private void downloaded(float part) {
    download.setVariable("--done", "" + part);
    if (part >= 1) {
        download.play("done");
        page.ring();
    } else {
        document().scheduler().after(this, 0.25, () -> downloaded(part + 0.125f));
    }
}
```

`after(this, 0.25, …)` means *do this in a quarter of a second*. So it calls itself again and again, with a bit more done each time. In your own app, leave out the `else`, and call `downloaded(...)` whenever you know more.

**You should see:** the whole story. The arrow drops, the tray fills, and a tick is drawn. And then the bell at the top rings: that's `page.ring()`.

<p><img src="../../../images/svg/guides/05-animated-icons/downloading.webp" alt="A clip of the download icon on squared paper. The arrow lifts, drops into the tray and fades. Green fills the tray from left to right, and a green tick is drawn over it. A label under it goes from ready to started, counts --done up to 1, and ends at done" width="280"></p>

**If you don't:** if the tray never turns green, look at the rule in `radio.css`. It's `.bar`, with its dot. If the tick's there from the start, its path has lost `stroke-dashoffset="1"`.

---

## In the file, or in CSS?

You've used both on this page. This is how to choose:

| Use | When |
|---|---|
| **the file**, with `animate` | it's always the same movement, or one part has to wait for another. It also works where CSS can't reach, such as in an `overlay` |
| **CSS**, with a class and a `transition` | it goes between two states, and back, whenever somebody presses |
| **CSS**, with a number from Java | only your app knows how far it is |

So the dot and the bars can be plain icons, like any other:

```css
.live {
    color: #ff5a52;
    overlay: icon("wolfquest:live");
}
```

The other three are [SvgElements](../reference/java.md), because your Java has to call `play(...)` on them.

The core lessons have more about all of this: [Lesson 18: animate and set](../core/18-animate-and-set.md), [Lesson 20: Speed](../core/20-speed.md) and [Lesson 21: Timing](../core/21-timing.md). The [finished mod](../../../examples/svg/guides/05-animated-icons-finished/) has every file from this page.

---

## More icons like these

<p><img src="../../../images/svg/guides/05-animated-icons/more.webp" alt="A clip of six more icons. Three dots that bob one after another, for somebody typing. A red heart that beats. Two arrows that go round while something's syncing. A battery that fills up again and again. A cloud with an arrow that rises out of it. A magnifying glass that looks about" width="880"></p>

<details>
<summary>The code of these six</summary>

Each goes in a file of its own, between the same two tags as the others. They never stop, so they work in an `overlay`, as the live dot does.

**typing**. Three dots, with the same `animate`. The second starts a little later than the first, and the third a little later again.

```xml
  <circle cx="5" cy="13" r="2" fill="currentColor" stroke="none">
    <animate attributeName="cy" values="13;8;13;13" keyTimes="0;0.25;0.5;1" dur="1.2s" repeatCount="indefinite"/>
  </circle>
  <circle cx="12" cy="13" r="2" fill="currentColor" stroke="none">
    <animate attributeName="cy" values="13;8;13;13" keyTimes="0;0.25;0.5;1" dur="1.2s" begin="0.15s" repeatCount="indefinite"/>
  </circle>
  <circle cx="19" cy="13" r="2" fill="currentColor" stroke="none">
    <animate attributeName="cy" values="13;8;13;13" keyTimes="0;0.25;0.5;1" dur="1.2s" begin="0.3s" repeatCount="indefinite"/>
  </circle>
```

**heartbeat**, in `#ff5a6e`. Two beats close together, then a rest. `scale` grows a shape away from `0 0`, so the heart is drawn round `0 0`, and a group puts it in the middle.

```xml
  <g transform="translate(12 12)">
    <g>
      <path transform="translate(-12 -12)" fill="currentColor" d="M12 20.5 C4 15 2.5 11 2.5 8.5 A4.7 4.7 0 0 1 12 6.8 A4.7 4.7 0 0 1 21.5 8.5 C21.5 11 20 15 12 20.5 Z"/>
      <animateTransform attributeName="transform" type="scale" values="1;1.12;1;1.08;1;1"
          keyTimes="0;0.12;0.25;0.37;0.5;1" dur="1.2s" repeatCount="indefinite"/>
    </g>
  </g>
```

**syncing**. One whole turn, round the middle.

```xml
  <g>
    <path d="M20 12 A8 8 0 0 1 5.5 16.7 M4 12 A8 8 0 0 1 18.5 7.3"/>
    <path d="M19 3.5 V7.8 H14.7 M5 20.5 V16.2 H9.3"/>
    <animateTransform attributeName="transform" type="rotate" values="0 12 12;360 12 12" dur="1.2s" repeatCount="indefinite"/>
  </g>
```

**charging**. The `width` of a `rect`. The last quarter of the time it stays full.

```xml
  <rect x="2" y="7" width="17" height="10" rx="3"/>
  <path d="M22.5 11 V13"/>
  <rect x="5" y="10" width="0" height="4" rx="1" fill="#35d08a" stroke="none">
    <animate attributeName="width" values="0;11;11" keyTimes="0;0.75;1" dur="2.4s" repeatCount="indefinite"/>
  </rect>
```

**uploading**. The arrow rises, and fades in and out, so nobody sees it go back down.

```xml
  <path d="M7 18 A4.5 4.5 0 0 1 6.5 9 A6 6 0 0 1 18 8.5 A4.8 4.8 0 0 1 17.5 18"/>
  <g>
    <path d="M12 20 V12 M8.8 15 L12 11.8 L15.2 15"/>
    <animateTransform attributeName="transform" type="translate" values="0 3;0 -1;0 -3" dur="1.2s" repeatCount="indefinite"/>
    <animate attributeName="opacity" values="0;1;0" dur="1.2s" repeatCount="indefinite"/>
  </g>
```

**searching**. `animateMotion` takes it along a path: here, a small circle.

```xml
  <g transform="translate(-1.5 -1.5)">
    <circle cx="11" cy="11" r="6"/>
    <path d="M15.5 15.5 L20 20"/>
    <animateMotion path="M0 -1.8 A1.8 1.8 0 1 1 -0.01 -1.8 Z" dur="2.4s" repeatCount="indefinite"/>
  </g>
```

</details>

---

## If it looks wrong

| What you see | What to look for |
|---|---|
| **it never moves** | is it `begin="indefinite"`? Then somebody has to call `play("…")`, with the animation's `id` |
| **it jumps at the end of every round** | the first and the last of the `values` aren't the same |
| **it moves once, then snaps back** | `fill="freeze"` is missing |
| **it swings round the wrong point** | the second and third number of each stop in a `rotate` |
| **it's too much** | make the movement smaller, or slower. If you still notice it after a minute of using your app, take it out |

---

## Next

That's all five guides. You've drawn 25 icons, and you know enough to draw the 26th without us.

- **To go deeper into one idea,** pick a lesson from [the core ideas of SVG](../core/README.md).
- **To see how other icons are made,** open some of [CrystalGUI's own](../core/README.md#learn-from-real-drawings).
- **To check how something's written,** keep the [cheat sheet](../reference/cheat-sheet.md) open beside you.
