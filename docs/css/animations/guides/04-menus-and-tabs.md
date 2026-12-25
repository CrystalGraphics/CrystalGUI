---
title: "Menus and tabs: a sidebar, a sliding line, tips, a menu and pages"
description: Make the five movements that stop people getting lost in an app, and use them in a file manager with a sidebar, tools, tabs and a menu.
sidebar_position: 4
kind: task
---

# Menus and tabs: a sidebar, a sliding line, tips, a menu and pages

<!-- remake: python tools/studio/studio.py take css/animations/guides/04-menus-and-tabs -->

You press a tab, and the page is suddenly different. Is this the next page, or another app? A good app never leaves you wondering. You'll make the five movements that keep people from getting lost, for a file manager:

<p><img src="../../../../images/css/animations/guides/04-menus-and-tabs/opening.webp" alt="A clip of a dark file manager with a sidebar, tools, four tabs and files. The pointer presses Photos: a blue-green line slides under it, and the photos come in from the right. It presses Shared with me, then All, and the files come back from the left. A tip says New folder, and as the pointer goes along the tools, the other tips are there at once. Sort by opens a menu, where one light follows the pointer. The files are sorted by name. Then the sidebar gets narrow, and shows only its icons" width="700"></p>

**What the five have in common:** a movement can say *where something lives*. The sidebar lives at the left edge. A menu lives in its button. *Papers* lives to the right of *Photos*. If things always come from where they live and go back there, people carry a map of your app in their heads, and never notice that you gave it to them:

<p><img src="../../../../images/css/animations/guides/04-menus-and-tabs/map.webp" alt="A drawing of the app's window from the front. The sidebar has an arrow to the left edge. The menu has an arrow to its button. On both sides of the window are more pages, drawn with dashes: All on the left, Papers and Shared with me on the right, each with an arrow towards the window" width="880"></p>

| | What | Where it lives |
|---|---|---|
| 1 | [A sidebar that narrows](#a-sidebar-that-narrows) | at the edge |
| 2 | [A line that slides](#a-line-that-slides) | under the tab that's open |
| 3 | [Tips that know you're looking around](#tips-that-know-youre-looking-around) | under the pointer |
| 4 | [A menu with one light](#a-menu-with-one-light) | in its button |
| 5 | [Pages that slide](#pages-that-slide) | beside each other, in the order of their tabs |

---

## What you need

- **[Lesson 1: Transitions](../core/01-transitions.md) and [Lesson 2: Transforms](../core/02-transforms.md).**
- **A fresh copy of [this guide's mod](../../../../examples/css/animations/guides/04-menus-and-tabs/),** open in the game. Copy the whole folder to a new place, start the game from there, and open *Files* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/files.css`, open in your editor.** Everything on this page goes at its end.

**The app works already.** You can open every tab, sort the files and make the sidebar narrow. It just jumps each time. The Java only says *what* is so, with a class such as `open` or `narrow`, and you'll say how it gets there. So you won't write any Java.

---

## A sidebar that narrows

Press the button at the top left. The sidebar jumps to its icons, and the words are cut off. Let the words go first, quickly, and the width after them:

```css
.side {
    transition: width 0.25s ease-in-out;
}

.word {
    transition: opacity 0.1s;
}
```

They both start at the same moment. The words only take `0.1s`, so they're gone before the edge gets to them.

<p><img src="../../../../images/css/animations/guides/04-menus-and-tabs/side.webp" alt="Four moments of the sidebar getting narrow. All its words. The words nearly gone, and the sidebar hardly narrower. No words, and half as wide. Only the icons" width="880"></p>

**You should see:** the words fade, and the sidebar follows them. The icons don't move at all.

**That's the most important part: the icons stay where they are.** They're `15px` from the left edge when it's wide, and when it's narrow. So somebody who knows that the star is third from the top still finds it.

**If you don't:** if the words slide out with the edge like a drawer, your `.word` has a longer time than the sidebar.

> **Why `width`, and not a transform?** Because the files need to know. They move into the room that the sidebar gives up, and only a real `width` makes that room. It's more work for the game, since the whole page is laid out again in each frame. For one sidebar, once in a while, that's fine.

> **Change it:** let the words come *back* a little later than the sidebar starts to widen. That's a delay, and it belongs in the rule for the look you're going to. Which is it: `.word`, or `.narrow .word`? It's `.word`: `transition: opacity 0.15s 0.12s`. Then give `.narrow .word` a quick `opacity 0.1s`, with no delay.

---

## A line that slides

There's a line under the tab that's open. The Java measures the tab, and tells the line where its two ends belong:

```java
tabs.setVariable("--left", left + "px");
tabs.setVariable("--right", (tabs.box().width() - left - name.box().width()) + "px");
```

So the line has a `left` and a `right`, and it's always as wide as the word. Let both glide:

```css
.line {
    transition: left 0.3s ease-in-out, right 0.3s ease-in-out;
}
```

**You should see:** press a tab, and the line slides there, and changes its width on the way.

That's already good. Now look at the same line when its two ends don't take the same time:

<p><img src="../../../../images/css/animations/guides/04-menus-and-tabs/line.webp" alt="A clip of the four tabs, twice. Above, a line of nearly the same width slides from tab to tab. Below, the line stretches: its front end is at the new tab at once, and its back end follows, like something soft" width="700"></p>

The front end hurries ahead, and the back end lets go later. It's like a caterpillar, or a drop of water. Going right, the front is the *right* end:

```css
.line {
    transition: left 0.35s ease-in-out, right 0.18s ease-out;
}
```

And going left, it's the other way round. The Java says when that is, with the class `leftwards`:

```css
.leftwards .line {
    transition: left 0.18s ease-out, right 0.35s ease-in-out;
}
```

**You should see:** the line reaches for the next tab, and pulls itself after.

**If you don't:** if it only stretches one way, and shrinks to a dot the other way, the times in `.leftwards .line` aren't swapped.

> **Change it:** make it a pill *behind* the word instead of a line under it. It's the same element. Give it `bottom: 5px`, `height: 28px`, `border-radius: 14px` and `background: #2f7f86`, and `z-index: -1` to put it behind the words.

---

## Tips that know you're looking around

There are five icons, and you don't know what they do. So you point at one and wait, and a tip says *New folder*. **It has to wait,** or tips would jump up all over the place whenever somebody crosses the row on their way somewhere else:

```css
.tool:hover .tip {
    transition: opacity 0.12s 0.5s;
}
```

The first time is how long it fades. **The second is how long it waits:** half a second. There's no transition for the way back, so it's gone at once when you leave.

**You should see:** point at an icon. Nothing happens, and then the tip fades in.

Now go along the whole row, and read all five. Half a second, five times. That's annoying, because you've already shown that you're looking around. A good shop assistant would notice, and so does this one. The Java puts the class `warm` on the row when the pointer has stayed for half a second, and takes it off half a second after you've left. While it's warm, nothing waits:

```css
.warm .tool:hover .tip {
    transition: opacity 0.12s;
}
```

<p><img src="../../../../images/css/animations/guides/04-menus-and-tabs/tips.webp" alt="A clip of the pointer going along five icons, twice. Above, there's a pause at each icon before its tip appears. Below, only the first one waits. Then Copy, Move to, Rename and Share are there as soon as the pointer is" width="560"></p>

**You should see:** the first tip waits. After that, they're there as fast as you can move.

**If you don't:** if every tip waits, look for the space in `.warm .tool`. The class is on the row, and not on the icon.

> **Need tips in your own app?** CrystalGUI has them ready made, in one line of Java. They wait like this, and they turn round when there's no room: [Tooltips](../../reference/motion/tooltips.md).

> **Change it:** let them rise by `4px` as they fade in. The tip needs a `translate: 0 4px`, and `.tool:hover .tip` needs a `translate: 0 0`. Does that look good while you're running along the row? Not really. So give `.warm .tool:hover .tip` only the fade.

---

## A menu with one light

Press *Sort by*. The menu's there at once, and nothing tells you that it belongs to the button. Things grow out of where they live, so it grows out of its corner:

```css
.menu {
    transform-origin: right top;
    scale: 0.9;
    transition: opacity 0.12s, scale 0.12s ease-in;
}

.open .menu {
    scale: 1;
    transition: opacity 0.12s, scale 0.2s ease-out;
}
```

- **`transform-origin: right top`** is the corner that touches the button. It stays where it is, and the rest grows away from it.
- **`0.9` is enough.** From `0`, it would look like a balloon, and you couldn't read it until it was full.
- **It opens in `0.2s` and closes in `0.12s`.** You're interested in it when it opens. When it closes, you've already chosen, and it's in your way.

**You should see:** the menu opens downwards from its button, and it's gone quickly when you choose.

Then the light. In most menus, each row lights up on its own when you point at it. Here there's **one** light, and it goes where you point. The Java tells it which row, from `0`, and `--row` times `32px` is how far down that is:

```java
choice.onMouseEnter.connect(event -> menu.setVariable("--row", "" + row));
```

```css
.light {
    translate: 0 calc(var(--row, 0) * 32px);     /* it's there already */
}
```

It's at the right row already, but it jumps. One line, and it glides:

```css
.light {
    transition: translate 0.12s ease-out;
}
```

<p><img src="../../../../images/css/animations/guides/04-menus-and-tabs/light.webp" alt="A clip of two menus, with a pointer that goes down and up in both. On the left, each row lights up by itself and goes out again, and it flickers. On the right, one light glides from row to row, just behind the pointer" width="560"></p>

**You should see:** the light follows the pointer, a tiny bit behind it. That's why it feels alive. If it takes longer than about `0.15s`, it feels slow instead.

**If you don't:** if it stops between two rows, the `32px` isn't the height of a row.

Last, the small arrow turns over when the menu's open:

```css
.arrow {
    transition: rotate 0.2s;
}

.open .arrow {
    rotate: 180deg;
}
```

> **Change it:** open the menu upwards, as you'd need at the bottom of a window. Which corner touches the button then? It's `right bottom`. Forget to change it, and the menu grows out of thin air.

---

## Pages that slide

*Photos* is to the right of *All*. So its page has to come from the right, and *All* has to leave to the left. How does your app know which way to go? **It doesn't need to.** It only has to know where each page lives.

The Java gives each of the four pages a class. The open one is `here`. Those before it are `before`, and those after it are `after`:

```java
sheet.toggleClass("before", i < to);
sheet.toggleClass("here", i == to);
sheet.toggleClass("after", i > to);
```

So put them where they live:

```css
.before {
    translate: -100% 0;
}

.after {
    translate: 100% 0;
}
```

**`100%` is the page's own width.** The page after this one is exactly one page further to the right.

**You should see:** nothing new. The pages jump, as before, because they can't be seen while they're away. But now they *are* somewhere.

Then let them glide:

```css
.sheet {
    transition: translate 0.3s ease-out, opacity 0.2s;
}
```

<p><img src="../../../../images/css/animations/guides/04-menus-and-tabs/pages.webp" alt="A clip of two small file managers whose tabs change at the same moments. On the left, the files are simply swapped, and you can't tell which way you went. On the right, the photos push the other files out to the left, and when you go back, they come in from the left again" width="760"></p>

**You should see:** press *Photos*, and it comes from the right. Press *All*, and it comes back from the left. Now jump from *All* to *Shared with me*. The two pages in between go past as well, and you don't see them, because only the open page is ever visible.

**If you don't:** if the pages lie over the sidebar on their way, the element round them has lost its `overflow: hidden`.

> **Change it:** move them by only `40px`, and let them fade. With `translate: -40px 0` and `40px 0`, it's a hint of a direction instead of a journey. Many apps do that, because it's quieter. Which one would you want to see fifty times a day?

---

## Use them in your own app

- **Always back the way it came.** If a panel comes in from the right, it leaves to the right. That's the whole secret of this page.
- **Quick, because it's often.** Somebody opens a menu a hundred times a day. Nothing here takes longer than `0.35s`, and nothing you're waiting for takes longer than `0.2s`.
- **Never make them wait for it.** The files can be pressed while they're still sliding. If your app only listens when everything has stopped, it feels stuck.
- **Think of the keyboard.** In a real app, the arrow keys move the light in a menu as well. It's the same `--row`, so it glides for them too.
- **When in doubt, no direction.** If two pages aren't beside each other, such as *Settings* and a file, only fade. A wrong direction is worse than none.

All of it is in the [finished mod](../../../../examples/css/animations/guides/04-menus-and-tabs-finished/).

---

## More ways to find your way

<p><img src="../../../../images/css/animations/guides/04-menus-and-tabs/more.webp" alt="A clip of six more, with the pointer going from one to the next. A path, Home, Photos, whose next part Lakes slides out. A menu with a smaller menu that comes out of its side. A search box that drops from the top. A row of five icons that swell under the pointer. A folder that opens, and three files that come out from under it. A round button, from which three smaller ones fly out like a fan" width="880"></p>

<details>
<summary>The code of these six</summary>

Each one is its elements, written as this guide's Java makes them, and then its rules. Your Java adds the class `on` to it when it's time.

**path**. The next part comes out from behind the last one.

```java
box("path", text("step", "Home"), text("step", "›  Photos"), box("next", text("step", "›  Lakes")))
```

```css
.path {
    flex-direction: row;
    gap: 8px;
}

.next {
    clip-path: inset(0 100% 0 0);
    translate: -16px 0;
    transition: clip-path 0.25s ease-out, translate 0.25s ease-out;
}

.path.on .next {
    clip-path: inset(0 0 0 0);
    translate: 0 0;
}
```

**more**. A menu inside a menu. The second one lives in the side of the first.

```java
box("more", box("first", text("row", "Open"), text("row", "Send to  ›"), text("row", "Rename")),
        box("second", text("row", "Priya"), text("row", "Leo")))
```

```css
.first, .second {
    width: 104px;
    padding: 6px 10px;
    gap: 5px;
    border-radius: 5px;
    background: #383d41;
}

.second {
    position: absolute;
    left: 96px;
    top: 24px;
    width: 72px;
    background: #2f7f86;
    transform-origin: left top;
    opacity: 0;
    scale: 0.8;
    transition: opacity 0.12s, scale 0.18s ease-out;
}

.more.on .second {
    opacity: 1;
    scale: 1;
}
```

**ask**. A box for typing what you want, which drops from the top of the window.

```java
box("ask", text("row", "Find or do anything"))
```

```css
.ask {
    width: 176px;
    padding: 9px 12px;
    border-radius: 6px;
    background: #e9ebec;
    opacity: 0;
    translate: 0 -46px;
    transition: opacity 0.15s, translate 0.25s spring(0.2);
}

.ask .row {
    color: #1c1e20;
}

.ask.on {
    opacity: 1;
    translate: 0 0;
}
```

**dock**. The icon under the pointer swells, and so do its neighbours, a bit less. `.item:has(+ .item:hover)` is *an item whose next one has the pointer*.

```java
box("dock", box("item"), box("item"), box("item"), box("item"), box("item"))
```

```css
.dock {
    flex-direction: row;
    align-items: flex-end;
    gap: 12px;
}

.item {
    width: 26px;
    height: 26px;
    border-radius: 6px;
    background: #52b9bf;
    transform-origin: center bottom;
    transition: scale 0.15s ease-out;
}

.item:hover {
    scale: 1.35;
}

.item:has(+ .item:hover), .item:hover + .item {
    scale: 1.15;
}
```

**tree**. A folder opens as high as what's in it, and its arrow turns.

```java
box("tree", box("folder", box("point"), text("row", "Photos")),
        box("inside", text("row", "lake.jpg"), text("row", "cat.jpg"), text("row", "kite.jpg")))
```

```css
.folder {
    flex-direction: row;
    align-items: center;
    gap: 8px;
}

.point {
    width: 7px;
    height: 10px;
    background: #dfe2e4;
    clip-path: polygon(0 0, 100% 50%, 0 100%);
    transition: rotate 0.2s;
}

.inside {
    height: 0;
    padding-left: 15px;
    overflow: hidden;
    interpolate-size: allow-keywords;
    transition: height 0.25s ease-out;
}

.tree.on .inside {
    height: auto;
}

.tree.on .point {
    rotate: 90deg;
}
```

**fan**. Three small buttons lie under the big one, and each flies to a place of its own.

```java
box("fan", box("leaf"), box("leaf"), box("leaf"), box("stem"))
```

```css
.fan {
    width: 44px;
    height: 44px;
}

.stem, .leaf {
    position: absolute;
    left: 0;
    top: 0;
    width: 44px;
    height: 44px;
    border-radius: 50%;
    background: #52b9bf;
}

.leaf {
    background: #e2a33b;
    scale: 0.5;
    transition: translate 0.35s spring(0.3), scale 0.2s;
    transition-delay: calc(sibling-index() * 0.04s);
}

.fan.on .leaf {
    scale: 0.7;
}

.fan.on .leaf:nth-child(1) {
    translate: -48px -8px;
}

.fan.on .leaf:nth-child(2) {
    translate: 0 -48px;
}

.fan.on .leaf:nth-child(3) {
    translate: 48px -8px;
}
```

</details>

---

## If it looks wrong

| What you see | Why |
|---|---|
| **the menu's gone, and nothing under it can be pressed** | it's only see-through. Give it `pointer-events: none` while it's closed |
| **choosing a row does nothing, and its word is hidden** | the light lies on top of the row, and catches the press. Give the rows a `z-index: 1` |
| **the menu opens behind the files** | they come later on the page, so they're on top. Give what holds the menu a `z-index: 1` |
| **the line under the tabs is too long or too short** | it was measured before the words had a size. Measure again a moment after the page opens |
| **everything moves twice as you press quickly** | something else moves the page as well, such as an animation. A transition by itself turns round from wherever it is |
| **the words of a tab get wider when it's open** | bold letters are wider, so everything beside them jumps. Change their colour or their `opacity` instead |

---

## Next

[Guide 5: Lists](05-lists.md) is about many things at once: rows that arrive one after another, make room, leave, change places, and follow your hand.
