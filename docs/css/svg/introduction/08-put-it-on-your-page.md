---
title: "Put the drawing on your page and style it with CSS"
description: Make your potion the quest's reward, then use your stylesheet to light it up when a player points at it.
sidebar_position: 8
kind: lesson
---

# Put the drawing on your page and style it with CSS

Your potion glows, but only you have seen it. It's on a drawing board, and the quest still offers ten emeralds.

In this lesson, the wolves pay with your potion instead. Then you'll find out what an SVG can do that no PNG can: **your
stylesheet can reach inside the drawing** and change one shape at a time. The bottle will wait quietly in its frame, and
wake up when a player points at it:

<!-- remake: python tools/studio/studio.py take css/svg/introduction/08-put-it-on-your-page -->

<p><img src="../../../../images/css/svg/introduction/08-put-it-on-your-page/wakes-up.webp" alt="The quest panel with the potion as its reward. The pointer moves onto the dark strip: the potion's surface turns nearly white, its purple glow gets stronger, and a gold sparkle fades in beside the neck. When the pointer leaves, it all fades back" width="880"></p>

**Get ready to:**

- put a drawing on your page from Java
- give the shapes in it names that CSS can use
- change those shapes while a player points at the strip
- make the change smooth

This lesson has two parts, and the panel works at the end of each one, so stop for a break whenever you like:
[give out your potion](#give-out-your-potion), and [wake it up](#wake-it-up).

---

## What you need

- **Your potion from the last lesson.** If you don't have it, copy
  [potion.svg](../../../../examples/css/svg/introduction/07-colours-and-gradients/src/main/resources/assets/wolfquest/textures/gui/potion.svg)
  from that lesson's mod.
- **The *Wolf quest* window.** The drawing board has done its job for now, but you can keep it open beside the quest.
- **Three files open in your editor:** `QuestPage.java`, `quest.css` and `potion.svg`. This lesson changes all three, and
  each step says which one.

---

## Give out your potion

### 1. Make the potion the reward

On the drawing board, your potion was a background, from `url("wolfquest:textures/gui/potion.svg")`. That's the usual
way to show a picture, and it has one limit. **A picture in a `url()` is like a poster behind glass:** you can hang it
anywhere, at any size, but nobody can reach in and repaint one part of it. Your stylesheet can't either.

This time, we want to reach in. So instead of hanging up a poster, we'll put the drawing itself on the page, as an
element beside the text and the button. That kind of element is called an `SvgElement`.

There are three small changes, and they're all in `QuestPage.java`.

**First, the potion itself.** Find the line that makes the emeralds:

```java
        ItemView item = new ItemView(CgItemStack.of("minecraft:emerald", 10));
```

Replace it with this one:

```java
        SvgElement item = new SvgElement("wolfquest:textures/gui/potion.svg");
```

It works like `new UIText("Reward")`, but in the brackets goes the address of a file instead of some words. That's the same
address the drawing board uses. CrystalGUI reads the file, and makes an element with every one of your shapes in it.

**Next, the words beside it.** A few lines below, it still says `"Emeralds"`. Change that line to this one:

```java
        UIText itemName = new UIText("Healing potion");
```

**Last, the import,** at the top of the file. Java has to know where to find `SvgElement`. Delete the lines that import
`CgItemStack` and `ItemView`, because nothing uses them any more, and add this one:

```java
import com.crystalgui.widget.svg.SvgElement;
```

You changed the Java, so start the game again, and open *Wolf quest*.

**You should see:** a tiny potion in the frame where the emeralds were, and *Healing potion* beside it. The next line of
your Java is still `item.addClass("item")`, so the potion gets the emeralds' frame, and their size as well.

| Before | After |
|:---:|:---:|
| <img src="../../../../images/css/introduction/01-introduction-to-css/after-css.webp" alt="The quest panel with a small framed emerald marked 10 as its reward" width="430"> | <img src="../../../../images/css/svg/introduction/08-put-it-on-your-page/tiny.webp" alt="The same panel with a very small glowing potion in the frame, and the words Healing potion beside it" width="430"> |

**If you don't:**

- **Your Java has an error under `SvgElement`:** its import is missing.
- **The frame is empty:** check the file's address, letter by letter. If there's no file there, the log says
  `could not be read`, with the address it looked for.
- **The emeralds are still there:** the game is running your old Java, so close it and start it again.

Your quest gives out something you drew!

---

### 2. Give it a bigger frame

It's all there, but you can hardly see the heart. The frame is `48px` wide, which is enough for an emerald and not for a
drawing with this much in it. In `quest.css`, find the `.item` rule and make it twice as big:

```css
.item {
    width: 96px;
    height: 96px;
    padding: 5px;
    border: 1px solid #c9a15a;
    border-radius: 8px;
    background: #3d2e20;
}
```

`width` and `height` have changed, and the `padding` is a bit smaller, so the frame fits closer round the potion. You
don't have to change the drawing at all. It fills whatever space it gets, and it's as sharp as before.

Save it. You only changed CSS, so the game can keep running.

**You should see:** a potion you can really look at. But something else has gone wrong. **Look at the Accept button.**

<p><img src="../../../../images/css/svg/introduction/08-put-it-on-your-page/sticks-out.webp" alt="The quest panel with a big potion in its frame. The Accept button sticks out past the right edge of the dark strip" width="560"></p>

It sticks out of the strip. The frame took up more room, and it pushed the words and the button to the right.

**If you don't:** if the potion is still small, check that you changed the `.item` rule itself, not
`.bottom:hover .item`, which is further down.

---

### 3. Make room for it

You made the frame `48px` wider, so there's less room for everything else. The easiest fix is a slightly wider panel. In
the `.panel` rule in `quest.css`, change its width from `400px` to `440px`:

```css
    width: 440px;
```

**You should see:** everything fits, with **Accept** back inside the strip.

<p><img src="../../../../images/css/svg/introduction/08-put-it-on-your-page/reward.webp" alt="The quest panel with the glowing potion in a big frame, the words Healing potion beside it, and the Accept button inside the strip" width="560"></p>

**If you don't:** if the panel didn't get wider, check that you changed `width` in `.panel`, and not in `#accept`.

That's a finished reward. You could stop here and be proud of it. But we put the drawing itself on the page for a reason,
so let's reach in.

---

## Wake it up

### 4. Turn down the glow

The potion should light up when a player points at it. At the moment it can't, because it's already as bright as it gets.
So first, let's calm it down.

CSS has to know which shape is the glow. You've solved that problem before: `title.addClass("title")` gave the title a
name in your Java, and then `.title` chose it in your CSS. **In an SVG, you write the class as an attribute.** In
`potion.svg`, add one to the glow's circle:

```xml
  <circle class="glow" cx="60" cy="72" r="48" fill="url(#glow)"/>
```

Now the word *glow* is in that line twice, for two different reasons:

| | What it is |
|---|---|
| `class="glow"` | the **circle's** name, so that your stylesheet can find it |
| `url(#glow)` | the **pot of paint** it's filled with |

They could have had different names. It doesn't matter that they match.

A name on its own doesn't change anything, so let's use it. Add this at the end of `quest.css`:

```css
.glow {
    opacity: 0.35;
}
```

`opacity` is how solid an element is, from `0` to `1`, like `fill-opacity` in your drawing. So the glow is about a third as
strong as it was.

Look at what you've just written. It's an ordinary rule, in the same file as `.title` and `.panel`, and it changes one
circle in a drawing. **To CSS, your shapes are elements like all the others.**

Save both files. Then **close the *Wolf quest* window and open it again.** Your Java reads `potion.svg` when it makes the
page, so it needs a new page to see the new class. You'll do that each time you change the drawing. When you only change
the CSS, you can leave the window open.

**You should see:** the same potion, with a much weaker glow.

<p><img src="../../../../images/css/svg/introduction/08-put-it-on-your-page/dim.webp" alt="The potion in its frame, close up. Its purple glow is faint, and the gold sparkle is still there" width="430"></p>

**If you don't:** close the window and open it again. If the glow is still strong, check the dot in `.glow`, and that the
class is on the circle below `<!-- the glow -->`.

---

### 5. Hide the sparkle

The sparkle should be a surprise, so nobody can see it until they point. **It takes the same two changes. Try them by
yourself:** give the star the class `sparkle`, then write a rule that makes it completely see-through.

<details>
<summary>Check your two changes</summary>

In `potion.svg`:

```xml
  <path class="sparkle" d="M98 20 L101 29 L110 32 L101 35 L98 44 L95 35 L86 32 L95 29 Z" fill="#ffd257"/>
```

At the end of `quest.css`:

```css
.sparkle {
    opacity: 0;
}
```

</details>

You changed the drawing, so close the window and open it again.

**You should see:** a calm potion with a faint glow, and no star. The star's still in the drawing, but its opacity is `0`.

<p><img src="../../../../images/css/svg/introduction/08-put-it-on-your-page/asleep.webp" alt="The potion in its frame, close up. Its glow is faint, and there's no sparkle beside its neck" width="430"></p>

**If you don't:** if the star is still there, compare the class in `potion.svg` with the name after the dot in
`quest.css`.

The potion is asleep. Now we can wake it.

---

### 6. Light it up when a player points at it

In *Introduction to CSS*, you made the emeralds' frame light up while a player pointed anywhere on the strip:

```text
.bottom:hover .item { … }
```

You read that as ***"While the mouse is over the strip, find the item inside it."*** Your glow is inside the item, and the
item is inside the strip. **So how would you choose the glow while the mouse is over the strip?** Have a guess before you
look.

Only the second half changes. Add these two rules at the end of `quest.css`:

```css
.bottom:hover .glow {
    opacity: 1;
}

.bottom:hover .sparkle {
    opacity: 1;
}
```

They bring back the full glow and the sparkle, but only while the mouse is over the strip. They win against `.glow` and
`.sparkle` because they're more specific, as `#accept:hover` was against `#accept`.

**You should see:** point anywhere on the strip, even at **Accept**, and the potion lights up. Move away, and it goes quiet
again.

<p><img src="../../../../images/css/svg/introduction/08-put-it-on-your-page/lit.webp" alt="The potion with a strong purple glow, a gold sparkle and a brighter frame" width="430"></p>

**If you don't:** if the frame lights up but the potion doesn't, check for a space before `.glow` and `.sparkle`. Without
it, CSS looks for a strip that has that class itself.

---

### 7. Heat up the liquid

Now for something stranger. Let's make the surface of the liquid flash nearly white, as if something in there had caught
fire.

The liquid's colours aren't in the liquid. They're in its pot of paint, at the top of `potion.svg`. **A colour in a pot can
have a class too.** Name both of them:

```xml
      <stop class="liquid-top" offset="0" stop-color="#ff7ac6"/>
      <stop class="liquid-bottom" offset="1" stop-color="#5b1fa8"/>
```

We only need the first one now. You'll use the other one in *Try it yourself*. Then add this at the end of `quest.css`:

```css
.bottom:hover .liquid-top {
    stop-color: #ffe3f4;
}
```

So the pot starts with a nearly white pink instead of the strong one, and **everything that's painted from that pot changes
with it**.

But wait. Your drawing says `stop-color="#ff7ac6"`, and your rule says something else. Which one wins? The rule does, every
time. **An attribute only says what a shape looks like until a stylesheet has something to say about it.** So any rule that
chooses a shape beats its attributes, and that's also why `fill`, `stroke` and `stop-color` have the same names in both
places.

Close the window and open it again, then point at the strip.

**You should see:** the top of the liquid turns nearly white, together with the glow and the sparkle.

| Mouse away from the strip | Mouse over the strip |
|:---:|:---:|
| <img src="../../../../images/css/svg/introduction/08-put-it-on-your-page/asleep.webp" alt="The potion in its frame, close up. Its glow is faint, and there's no sparkle beside its neck" width="430"> | <img src="../../../../images/css/svg/introduction/08-put-it-on-your-page/awake.webp" alt="The potion with a strong purple glow, a nearly white surface, a gold sparkle and a brighter frame" width="430"> |

**If you don't:** if everything works except the liquid, check that `class="liquid-top"` is on the first `<stop>` of the
pot called `liquid`, and that you've opened the window again since you added it.

Try doing that to a PNG.

---

### 8. Make it wake up slowly

It works, but it's like somebody hitting a light switch. Magic should take its time.

You made **Accept** change smoothly with a `transition`, and shapes can have one too. Replace your first `.glow` and
`.sparkle` rules, the ones without `:hover`, with these:

```css
.glow {
    opacity: 0.35;
    transition: opacity 0.4s;
}

.sparkle {
    opacity: 0;
    transition: opacity 0.4s;
}
```

`transition: opacity 0.4s` means *"whenever the opacity changes, take 0.4 seconds to get there"*. That's a bit less than
half a second.

The liquid's colour has no rule of its own yet, so add one at the end of the file:

```css
.liquid-top {
    transition: stop-color 0.4s;
}
```

As with **Accept**, the transitions are in the rules that always count, not in the `:hover` ones. So the potion takes just
as long to fall asleep as it does to wake up.

**You should see:** the glow swells, the star fades in and the surface heats up, all at once. Move the mouse away, and it
settles down again.

<p><img src="../../../../images/css/svg/introduction/08-put-it-on-your-page/smooth.webp" alt="Close to the potion. The pointer moves onto the strip, and the glow, the sparkle and the white surface fade in over almost half a second. They fade out when it leaves" width="560"></p>

**If you don't:** if it lights up smoothly but goes out all at once, a `transition` is in a `:hover` rule. That rule stops
counting as soon as the mouse leaves, and takes the `transition` with it.

You wrote no Java for any of that, and you didn't draw a second, brighter bottle. It's the same drawing, and your
stylesheet decides how it feels.

---

## Your whole drawing

Your drawing and your stylesheet have both changed in a few places, so here they are, whole. If something doesn't work,
compare them with yours, one line at a time:

<details>
<summary>Everything in <code>potion.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <!-- the paint pots -->
  <defs>
    <linearGradient id="liquid" x1="0" y1="0" x2="0" y2="1">
      <stop class="liquid-top" offset="0" stop-color="#ff7ac6"/>
      <stop class="liquid-bottom" offset="1" stop-color="#5b1fa8"/>
    </linearGradient>
    <linearGradient id="cork">
      <stop offset="0" stop-color="#e0a868"/>
      <stop offset="1" stop-color="#7a4a22"/>
    </linearGradient>
    <linearGradient id="heart" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#fff0f6"/>
      <stop offset="1" stop-color="#ff9ccf"/>
    </linearGradient>
    <radialGradient id="glow">
      <stop offset="0" stop-color="#c45cff"/>
      <stop offset="1" stop-color="#c45cff" stop-opacity="0"/>
    </radialGradient>
  </defs>

  <!-- the glow -->
  <circle class="glow" cx="60" cy="72" r="48" fill="url(#glow)"/>

  <!-- the cork -->
  <rect x="51" y="5" width="18" height="14" rx="3" fill="url(#cork)"/>

  <!-- the glass -->
  <path d="M48 24 V42 A36 36 0 1 0 72 42 V24" fill="#cfe8ff" fill-opacity="0.15" stroke="#cfe8ff" stroke-width="5"/>

  <!-- the lip -->
  <rect x="42" y="16" width="36" height="9" rx="4" fill="#e8f4ff"/>

  <!-- the liquid -->
  <path d="M30 68 Q45 60 60 68 T90 68 A31 31 0 1 1 30 68" fill="url(#liquid)"/>

  <!-- the bubbles -->
  <g fill="#f3c9ff">
    <circle cx="42" cy="88" r="4"/>
    <circle cx="79" cy="92" r="3"/>
    <circle cx="72" cy="74" r="3.5"/>
  </g>

  <!-- the heart -->
  <path d="M60 98 C46 90 44 78 52 77 C56 76 60 79 60 83 C60 79 64 76 68 77 C76 78 74 90 60 98 Z" fill="url(#heart)"/>

  <!-- the shine -->
  <line x1="36" y1="66" x2="33" y2="78" stroke="white" stroke-width="5" stroke-linecap="round"/>

  <!-- the sparkle -->
  <path class="sparkle" d="M98 20 L101 29 L110 32 L101 35 L98 44 L95 35 L86 32 L95 29 Z" fill="#ffd257"/>
</svg>
```

</details>

<details>
<summary>Everything in <code>quest.css</code></summary>

```css
/* The quest panel's styles */

.title {
    color: #ffd257;
    font-size: 28px;
    font-weight: bold;
}

.panel {
    width: 440px;
    padding: 20px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    margin: auto;
    gap: 12px;
    background: #2b2118;
    color: #f4e9d8;
}

.bottom {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 10px;
    border: 1px solid #5c4526;
    border-radius: 10px;
    background: #1b140e;
}

.item {
    width: 96px;
    height: 96px;
    padding: 5px;
    border: 1px solid #c9a15a;
    border-radius: 8px;
    background: #3d2e20;
}

.words {
    flex-grow: 1;
}

.reward-label {
    color: #b8a88f;
    font-size: 14px;
}

.item-name {
    color: #7be08a;
}

#accept {
    width: 112px;
    height: 40px;
    border: 1px solid #ffe08a;
    border-radius: 8px;
    background: #d9a93f;
    color: #2b1d0c;
    font-weight: bold;
    transition: background 0.2s ease-out;
}

#accept:hover {
    background: #f0c865;
}

#accept:active {
    background: #b8862b;
}

#accept:focus-visible {
    outline: 2px solid #f4e9d8;
    outline-offset: 2px;
}

.bottom:hover .item {
    border: 1px solid #ffe08a;
    background: #5a4430;
}

.glow {
    opacity: 0.35;
    transition: opacity 0.4s;
}

.sparkle {
    opacity: 0;
    transition: opacity 0.4s;
}

.bottom:hover .glow {
    opacity: 1;
}

.bottom:hover .sparkle {
    opacity: 1;
}

.bottom:hover .liquid-top {
    stop-color: #ffe3f4;
}

.liquid-top {
    transition: stop-color 0.4s;
}
```

</details>

---

## Try it yourself

A wizard asks for the same bottle with a *mana potion* in it. **Turn the liquid blue without touching `potion.svg`:**
`#8fe9ff` at the top and `#1f4fc4` at the bottom. It should still flash white when a player points at the strip.

<details>
<summary>Hint</summary>

You gave both colours a name in step 7, and one of them already has a rule. The property is `stop-color`.

</details>

<details>
<summary>Answer</summary>

Replace your `.liquid-top` rule, and add one for `.liquid-bottom` below it:

```css
.liquid-top {
    stop-color: #8fe9ff;
    transition: stop-color 0.4s;
}

.liquid-bottom {
    stop-color: #1f4fc4;
}
```

The `:hover` rule still wins while the mouse is over the strip, because it's more specific. It doesn't matter that it's
higher up in the file.

**You should see:** a bottle of blue liquid, dark at the bottom, that still turns nearly white at the top.

**If you don't:** if only half of the liquid is blue, check that `class="liquid-bottom"` is on the second `<stop>`.

<p><img src="../../../../images/css/svg/introduction/08-put-it-on-your-page/answer-mana.webp" alt="The potion with bright blue liquid that gets darker towards the bottom. The heart is still pink" width="430"></p>

One drawing, two potions. A shop could sell ten kinds, each with a class of its own.

The next lesson's pictures have the pink potion. If you'd like yours to match, put the `.liquid-top` rule back as it was,
and delete `.liquid-bottom`.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[08-put-it-on-your-page](../../../../examples/css/svg/introduction/08-put-it-on-your-page/).
If your potion doesn't react, compare your `potion.svg` and `quest.css` with these. The mod's [README](../../../../examples/css/svg/introduction/08-put-it-on-your-page/README.md) says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [potion.svg](../../../../examples/css/svg/introduction/08-put-it-on-your-page/src/main/resources/assets/wolfquest/textures/gui/potion.svg) | is your drawing | **changed** |
| [quest.css](../../../../examples/css/svg/introduction/08-put-it-on-your-page/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is the quest panel's stylesheet | **changed** |
| [QuestPage.java](../../../../examples/css/svg/introduction/08-put-it-on-your-page/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | **changed** |
| [grid.svg](../../../../examples/css/svg/introduction/08-put-it-on-your-page/src/main/resources/assets/wolfquest/textures/gui/grid.svg) | is the numbered grid behind it | the same |
| [drawing.css](../../../../examples/css/svg/introduction/08-put-it-on-your-page/src/main/resources/assets/wolfquest/ui/styles/drawing.css) | is the drawing board's stylesheet | the same |
| [DrawingBoard.java](../../../../examples/css/svg/introduction/08-put-it-on-your-page/src/main/java/com/example/wolfquest/DrawingBoard.java) | sets up the drawing board | the same |
| [WolfQuestPlugin.java](../../../../examples/css/svg/introduction/08-put-it-on-your-page/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds both apps to the launcher | the same |
| [WolfQuest.java](../../../../examples/css/svg/introduction/08-put-it-on-your-page/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the quest's app | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../../examples/css/svg/introduction/08-put-it-on-your-page/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../../examples/css/svg/introduction/08-put-it-on-your-page/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../../examples/css/svg/introduction/08-put-it-on-your-page/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../../examples/css/svg/introduction/08-put-it-on-your-page/build.gradle.kts),
[settings.gradle.kts](../../../../examples/css/svg/introduction/08-put-it-on-your-page/settings.gradle.kts),
[gradle.properties](../../../../examples/css/svg/introduction/08-put-it-on-your-page/gradle.properties),
[gradlew](../../../../examples/css/svg/introduction/08-put-it-on-your-page/gradlew),
[gradlew.bat](../../../../examples/css/svg/introduction/08-put-it-on-your-page/gradlew.bat),
[gradle-wrapper.jar](../../../../examples/css/svg/introduction/08-put-it-on-your-page/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../../examples/css/svg/introduction/08-put-it-on-your-page/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../../examples/css/svg/introduction/08-put-it-on-your-page/.gitignore).

The *Try it yourself* answer is in its own
[quest.css](../../../../examples/css/svg/introduction/try-it-yourself/08-put-it-on-your-page/src/main/resources/assets/wolfquest/ui/styles/quest.css),
outside the mod.

---

## You can now

- **put a drawing on your page** as an element, from an `.svg` file
- **give its shapes classes**, and style them in the same stylesheet as everything else
- **change shapes and gradients** when a player points at something
- **make those changes smooth** with a `transition`

---

## Next

A bottle of magic shouldn't sit still. In [Lesson 9: Animate the drawing](09-animate-it.md), bubbles rise, the liquid
rocks, and the heart starts to beat.
