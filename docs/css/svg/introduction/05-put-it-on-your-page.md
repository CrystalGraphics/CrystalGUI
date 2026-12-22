---
title: "Put the drawing on your page and style it with CSS"
description: Make your potion the quest's reward, then use your stylesheet to light it up when a player points at it.
sidebar_position: 5
kind: lesson
---

# Put the drawing on your page and style it with CSS

Your potion glows, but only you have seen it. It's on a drawing board, and the quest still offers ten emeralds.

In this lesson, the wolves pay with your potion instead. Then you'll find out what an SVG can do that no PNG can: **your
stylesheet can reach inside the drawing** and change one shape at a time. The bottle will wait quietly in its frame, and
wake up when a player points at it:

<!-- remake: python tools/studio/studio.py take css/svg/introduction/05-put-it-on-your-page -->

<p><img src="../../../../images/css/svg/introduction/05-put-it-on-your-page/wakes-up.webp" alt="The quest panel with the potion as its reward. The pointer moves onto the dark strip: the potion's surface turns nearly white, its purple glow gets stronger, and a gold sparkle fades in beside the neck. When the pointer leaves, it all fades back" width="880"></p>

**Get ready to:**

- put a drawing on your page from Java
- give the shapes in it names that CSS can use
- change those shapes while a player points at the strip
- make the change smooth

---

## What you need

- **Your potion from the last lesson.** If you don't have it, copy
  [potion.svg](../../../../examples/css/svg/introduction/04-colours-and-gradients/src/main/resources/assets/wolfquest/textures/gui/potion.svg)
  from that lesson's mod.
- **The *Wolf quest* window.** The drawing board has done its job for now, but you can keep it open beside the quest.
- **Three files open in your editor:** `QuestPage.java`, `quest.css` and `potion.svg`. This lesson changes all three.

---

## 1. Make the potion the reward

On the drawing board, your potion was a background, from `url("wolfquest:textures/gui/potion.svg")`. That's the usual
way to show a picture, and it has one limit. **A picture in a `url()` is like a poster behind glass:** you can hang it
anywhere, at any size, but nobody can reach in and repaint one part of it. Your stylesheet can't either.

This time, we want to reach in. So instead of hanging up a poster, we'll put the drawing itself on the page, as an
element beside the title and the button. That element is an `SvgElement`.

In `QuestPage.java`, find the line that makes the emeralds:

```java
        ItemView item = new ItemView(CgItemStack.of("minecraft:emerald", 10));
```

Replace it with this one:

```java
        SvgElement item = SvgElement.parse(CgIO.loadSource("wolfquest:textures/gui/potion.svg"));
```

It does two jobs, from the inside out. `CgIO.loadSource(...)` opens your file and reads its text. Then
`SvgElement.parse(...)` follows that text and makes an element, with every shape inside it.

The label has to change too. A few lines below, replace `"Emeralds"`:

```java
        UIText itemName = new UIText("Healing potion");
```

And at the top of the file, two of the imports. Remove the ones for `CgItemStack` and `ItemView`, and add these:

```java
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.widget.svg.SvgElement;
```

The next line in your Java is still `item.addClass("item")`, so the potion gets the emeralds' frame, and their size as
well. `48px` is enough for an emerald, but it's small for a drawing with a heart in it. In `quest.css`, make the frame
twice as big:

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

A bigger frame needs more room. With it, everything in the dark strip adds up to about `361px`, and a `400px` panel only
leaves `334px` for it, so **Accept** would stick out of the side. In the `.panel` rule, make the panel `40px` wider:

```css
    width: 440px;
```

You don't have to do anything else to the drawing. It fills whatever space is left inside the padding, and it's as sharp
as it was on the board. You changed the Java, so start the game again and open *Wolf quest*.

**You should see:** your potion in the frame, and *Healing potion* beside it.

| Before | After |
|:---:|:---:|
| <img src="../../../../images/css/introduction/01-introduction-to-css/after-css.webp" alt="The quest panel with a small framed emerald marked 10 as its reward" width="430"> | <img src="../../../../images/css/svg/introduction/05-put-it-on-your-page/reward.webp" alt="The same panel with the glowing potion in a bigger frame, and the words Healing potion beside it" width="430"> |

**If you don't:**

- **Your Java has an error under `SvgElement` or `CgIO`:** one of the two imports is missing.
- **The page doesn't open:** check the file's address in `loadSource`, letter by letter. If nothing is there, there's no
  drawing to put on the page.
- **The emeralds are still there:** the game is running your old Java, so close it and start it again.

Your quest gives out something you drew.

---

## 2. Name the shapes, then put the potion to sleep

The potion is as bright as it can be, so it has no way to react. First, let's calm it down: a dimmer glow, and no
sparkle.

For that, CSS has to find those two shapes. You know how to help it: `title.addClass("title")` gave the title a name in
your Java. **In an SVG, you write the class as an attribute.** Add one to the glow and one to the star in `potion.svg`:

```xml
  <circle class="glow" cx="60" cy="72" r="48" fill="url(#glow)"/>
```

```xml
  <path class="sparkle" d="M98 20 L101 29 L110 32 L101 35 L98 44 L95 35 L86 32 L95 29 Z" fill="#ffd257"/>
```

`class="glow"` and `url(#glow)` look alike, but they're about two different things. The class is this circle's name, for
your stylesheet. `#glow` is the gradient it's filled with. They could have had different names.

Let's name the liquid's two colours as well, because we'll need them in the next step. They're the stops in the `liquid`
gradient, on the shelf at the top of the file:

```xml
      <stop class="liquid-top" offset="0" stop-color="#ff7ac6"/>
      <stop class="liquid-bottom" offset="1" stop-color="#5b1fa8"/>
```

Nothing looks different yet, since a class is only a name. Now use the first two at the end of `quest.css`:

```css
.glow {
    opacity: 0.35;
}

.sparkle {
    opacity: 0;
}
```

`opacity` is how solid an element is, from `0`, which you can't see at all, to `1`. So the glow is about a third as
strong as it was, and the sparkle is still in the drawing, but nobody can see it.

These are ordinary rules, in the same stylesheet as `.title` and `.panel`. **CSS can use your shapes like any other
elements on the page.**

Save both files, then close the *Wolf quest* window and open it again. Your Java reads `potion.svg` when it makes the
page, so a new page gets the new classes.

**You should see:** a calmer potion, with a faint glow and no star.

<p><img src="../../../../images/css/svg/introduction/05-put-it-on-your-page/asleep.webp" alt="The potion in its frame, close up. Its glow is faint, and there's no sparkle beside its neck" width="430"></p>

**If you don't:**

- **Nothing has changed:** close the window and open it again, and check that both files are saved.
- **Only one of the two has changed:** compare the class in `potion.svg` with the name after the dot in `quest.css`.

---

## 3. Wake it up

In *Introduction to CSS*, you made the emeralds' frame light up while a player pointed anywhere on the strip:

```css
.bottom:hover .item {
    border: 1px solid #ffe08a;
    background: #5a4430;
}
```

Read it as ***"While the mouse is over the strip, find the item inside it."*** Your glow is inside the item, and the item
is inside the strip. **So what would you write to choose the glow while the mouse is over the strip?** Have a guess
before you look.

Add these rules at the end of `quest.css`:

```css
.bottom:hover .glow {
    opacity: 1;
}

.bottom:hover .sparkle {
    opacity: 1;
}

.bottom:hover .liquid-top {
    stop-color: #ffe3f4;
}
```

The first two bring back the full glow and the sparkle. They win against `.glow` and `.sparkle` because they're more
specific, as `#accept:hover` was against `#accept`.

The third one is stranger. `.liquid-top` isn't a shape. It's one colour in a pot of paint. But it's an element with a
class, so CSS can change it, and **everything that's painted from that pot changes with it**. Here, the top of the liquid
goes from pink to nearly white, as if something in there had caught fire.

Your drawing already says `stop-color="#ff7ac6"` for that stop, and your rule says something else. The rule wins.
**An attribute is only what a shape looks like until a stylesheet has an opinion**, so any rule that chooses the shape
beats it. That's why `stop-color`, `fill`, `stroke` and most of the attributes you know have the same names in CSS.

**You should see:** the potion light up as soon as you point anywhere on the strip, even at **Accept**. It goes quiet when
you move away.

| Mouse away from the strip | Mouse over the strip |
|:---:|:---:|
| <img src="../../../../images/css/svg/introduction/05-put-it-on-your-page/asleep.webp" alt="The potion in its frame, close up. Its glow is faint, and there's no sparkle beside its neck" width="430"> | <img src="../../../../images/css/svg/introduction/05-put-it-on-your-page/awake.webp" alt="The potion with a strong purple glow, a nearly white surface, a gold sparkle and a brighter frame" width="430"> |

**If you don't:**

- **The frame lights up, but the potion doesn't:** check for a space before `.glow`, `.sparkle` and `.liquid-top`.
  Without it, CSS looks for a strip that has that class itself.
- **Everything works except the liquid:** check that `class="liquid-top"` is on the first `<stop>` in `potion.svg`, and
  that you've opened the window again since you added it.

Try doing that to a PNG.

---

## 4. Make it wake up slowly

It works, but it's like somebody hitting a light switch. Magic should take its time.

You made **Accept** change smoothly with a `transition`, and shapes can have one too. Replace your first `.glow` and
`.sparkle` rules, the ones from step 2, with these:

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

The liquid's colour has no rule of its own yet, so add one at the end of the file:

```css
.liquid-top {
    transition: stop-color 0.4s;
}
```

`0.4s` is a bit less than half a second, and each `transition` names the one property it's for. We've put them in the
rules that always count, not the `:hover` ones, so the potion takes just as long to fall asleep as it does to wake up.

**You should see:** the glow swell, the star fade in and the surface heat up, all at once. Move the mouse away, and it
settles down again.

<p><img src="../../../../images/css/svg/introduction/05-put-it-on-your-page/smooth.webp" alt="Close to the potion. The pointer moves onto the strip, and the glow, the sparkle and the white surface fade in over almost half a second. They fade out when it leaves" width="560"></p>

**If you don't:** if it lights up smoothly but goes out all at once, a `transition` is in a `:hover` rule. That rule stops
counting as soon as the mouse leaves, and takes the `transition` with it.

You wrote no Java for any of that, and you didn't draw a second, brighter bottle. It's the same drawing, and your
stylesheet decides how it feels.

---

## Try it yourself

A wizard asks for the same bottle with a *mana potion* in it. **Turn the liquid blue without touching `potion.svg`:**
`#8fe9ff` at the top and `#1f4fc4` at the bottom. It should still flash white when a player points at the strip.

<details>
<summary>Hint</summary>

You gave both colours a name in step 2, and one of them already has a rule.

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

<p><img src="../../../../images/css/svg/introduction/05-put-it-on-your-page/answer-mana.webp" alt="The potion with bright blue liquid that gets darker towards the bottom. The heart is still pink" width="430"></p>

One drawing, two potions. A shop could sell ten kinds, each with a class of its own.

The next lesson's pictures have the pink potion. If you'd like yours to match, put the `.liquid-top` rule back as it was,
and delete `.liquid-bottom`.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[05-put-it-on-your-page](../../../../examples/css/svg/introduction/05-put-it-on-your-page/).
If your potion doesn't react, compare your `potion.svg` and `quest.css` with these. The mod's [README](../../../../examples/css/svg/introduction/05-put-it-on-your-page/README.md) says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [potion.svg](../../../../examples/css/svg/introduction/05-put-it-on-your-page/src/main/resources/assets/wolfquest/textures/gui/potion.svg) | is your drawing | **changed** |
| [quest.css](../../../../examples/css/svg/introduction/05-put-it-on-your-page/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is the quest panel's stylesheet | **changed** |
| [QuestPage.java](../../../../examples/css/svg/introduction/05-put-it-on-your-page/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | **changed** |
| [grid.svg](../../../../examples/css/svg/introduction/05-put-it-on-your-page/src/main/resources/assets/wolfquest/textures/gui/grid.svg) | is the numbered grid behind it | the same |
| [drawing.css](../../../../examples/css/svg/introduction/05-put-it-on-your-page/src/main/resources/assets/wolfquest/ui/styles/drawing.css) | is the drawing board's stylesheet | the same |
| [DrawingBoard.java](../../../../examples/css/svg/introduction/05-put-it-on-your-page/src/main/java/com/example/wolfquest/DrawingBoard.java) | sets up the drawing board | the same |
| [WolfQuest.java](../../../../examples/css/svg/introduction/05-put-it-on-your-page/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the quest's app | the same |
| [WolfQuestPlugin.java](../../../../examples/css/svg/introduction/05-put-it-on-your-page/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds both apps to the launcher | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../../examples/css/svg/introduction/05-put-it-on-your-page/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../../examples/css/svg/introduction/05-put-it-on-your-page/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../../examples/css/svg/introduction/05-put-it-on-your-page/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../../examples/css/svg/introduction/05-put-it-on-your-page/build.gradle.kts),
[settings.gradle.kts](../../../../examples/css/svg/introduction/05-put-it-on-your-page/settings.gradle.kts),
[gradle.properties](../../../../examples/css/svg/introduction/05-put-it-on-your-page/gradle.properties),
[gradlew](../../../../examples/css/svg/introduction/05-put-it-on-your-page/gradlew),
[gradlew.bat](../../../../examples/css/svg/introduction/05-put-it-on-your-page/gradlew.bat),
[gradle-wrapper.jar](../../../../examples/css/svg/introduction/05-put-it-on-your-page/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../../examples/css/svg/introduction/05-put-it-on-your-page/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../../examples/css/svg/introduction/05-put-it-on-your-page/.gitignore).

The *Try it yourself* answer is in its own
[quest.css](../../../../examples/css/svg/introduction/try-it-yourself/05-put-it-on-your-page/src/main/resources/assets/wolfquest/ui/styles/quest.css),
outside the mod.

---

## You can now

- **put a drawing on your page** as an element, from an `.svg` file
- **give its shapes classes**, and style them in the same stylesheet as everything else
- **change shapes and gradients** when a player points at something
- **make those changes smooth** with a `transition`

---

## Next

A bottle of magic shouldn't sit still. In [Lesson 6: Animate the drawing](06-animate-it.md), bubbles rise, the liquid
rocks, and the heart starts to beat.
