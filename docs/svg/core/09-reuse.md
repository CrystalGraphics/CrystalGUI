---
title: "Reuse: draw it once, use it everywhere"
description: Draw one node of a skill tree, use it eleven times, and give each copy its own colours and picture.
sidebar_position: 10
kind: lesson
---

# Reuse: draw it once, use it everywhere

<!-- remake: python tools/studio/studio.py take svg/core/09-reuse -->

Some drawings are full of the same thing: the stars of a rating, the pieces on a board, the hearts in a health bar. You could copy and paste the shape each time. Then somebody asks for rounder corners, and you've got forty places to change.

A drawing can do better than that. You draw it **once**, give it a name, and say where else it should be. This skill tree has eleven skills, and only one of them was ever drawn:

<p><img src="../../../images/svg/core/09-reuse/finished.webp" alt="A skill tree on dark blue. Eleven hexagons are joined by lines, each with a small picture in it, such as a heart, a sword or a shield. Four are gold, three are light blue, and the rest are dark. The one at the top is much bigger, with a star" width="640"></p>

**Get ready to:**

- draw one skill, and use it eleven times
- change all eleven at once
- give each copy colours and a picture of its own
- make the whole tree from a list in Java

---

## Where you'd use it

Anywhere that you'd reach for copy and paste:

<p><img src="../../../images/svg/core/09-reuse/uses.webp" alt="Six small pieces of UI: a review with four of five stars, a draughts board, a row of hearts in a game, a forest made from one tree, a hand of cards with hearts on them, and a family tree" width="866"></p>

---

## A name, and copies of it

Everything you want to reuse gets an `id`. Then a tag called **`use`** says *draw that again, here*. It doesn't copy the shapes into your file. It only points at them, and that's what makes this so handy:

<p><img src="../../../images/svg/core/09-reuse/copies.webp" alt="Two pictures. In each, a drawer called defs holds one shape, with a dashed line to each of three copies. In the first, the shape is a circle, and so are the copies. In the second, only the shape in the drawer has been changed to a hexagon, and all three copies are hexagons" width="860"></p>

**Change the one that's drawn, and every copy changes with it.** They were never anything but pointers.

---

## What you need

- **[Lesson 8, Groups and transforms: move shapes together](08-groups-and-transforms.md)** helps, because it shows why we draw things round `0 0`. You don't need its code.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/09-reuse/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-skills`, start the game from there, and open *Skill tree* from the
  launcher.
- **Three of its files open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui/skills.svg`, the drawing
  - `src/main/resources/assets/wolfquest/ui/styles/skills.css`, the stylesheet
  - `src/main/java/com/example/wolfquest/SkillsPage.java`, the page, for the last step

### What's in the mod

*Skill tree* has the lines already, and nothing at the ends of them:

<p><img src="../../../images/svg/core/09-reuse/start.webp" alt="Lines that branch upwards from the bottom of a dark blue window. Two of the branches are gold" width="560"></p>

`skills.svg` starts with a `defs`. In it are six small pictures, called `heart`, `blade`, `shield`, `flame`, `bolt` and `star`. They don't show, and you won't need them until step 7. After those come two paths, for the grey lines and the gold ones.

---

## Draw one, use it eleven times

### 1. Draw a skill, and use it

A skill is a circle, with a darker one in it. At the end of `skills.svg`, just before `</svg>`, add:

```xml
  <!-- one skill -->
  <g id="node">
    <circle r="16" fill="#39426a"/>
    <circle r="12" fill="#191e3a"/>
  </g>
  <use href="#node" x="160" y="178"/>
```

- **`id="node"`** is the group's name. We'll call these round things *nodes*, because that's what the points in a tree of lines are called.
- **The circles have no `cx` or `cy`,** so they're round `0 0`.
- **`<use href="#node" …/>`** draws the group again. The `#` means *the one with this id*, as it does in `url(#…)`.
- **`x="160" y="178"`** is how far to move the copy: 160 to the right, and 178 down. That's where the lines begin.

**You should see:** a node at the bottom of the tree. **And look at the top left corner:** there's a quarter of one there too.

<p><img src="../../../images/svg/core/09-reuse/step-1.webp" alt="The tree's lines, with a dark node where they begin at the bottom. A quarter of another node shows in the top left corner" width="560"></p>

**If you don't:** if there's only the one in the corner, check the `#` in the `use`.

---

### 2. Put the first one away

The one in the corner is the one you drew. It has to be somewhere, but nobody should see it. That's what `defs` is for, as with your potion's gradients: *things that other things use*.

Move the whole group, from `<g id="node">` to `</g>`, up into the `defs`. It should come straight after `<defs>`:

```xml
  <defs>
    <!-- one skill -->
    <g id="node">
      <circle r="16" fill="#39426a"/>
      <circle r="12" fill="#191e3a"/>
    </g>
```

**You should see:** the corner is empty, and the node at the bottom is still there.

<p><img src="../../../images/svg/core/09-reuse/step-2.webp" alt="The tree's lines with one node, at the bottom. The corner is empty" width="560"></p>

**If you don't:** if both have gone, the group may have ended up outside the file's `<svg>`, or inside one of the pictures.

---

### 3. Place the others

Each node goes where lines meet. And you don't have to guess where that is, because the lines say so. This is how the first path starts:

```text
M160 178 L96 142 L52 104 V60
```

It begins at `160 178`, where your first node is. Then it goes to `96 142`, so that's the second:

```xml
  <use href="#node" x="96" y="142"/>
```

**Where's the third?** Write its line before you look.

<details>
<summary>Show the answer</summary>

At `52 104`. And the last one on this branch is straight above it, at `52 60`, because `V60` only changes how far down it is.

```xml
  <use href="#node" x="52" y="104"/>
  <use href="#node" x="52" y="60"/>
```

</details>

The others work in the same way. Here they all are, so you can put these in place of yours:

```xml
  <use href="#node" x="160" y="178"/>
  <use href="#node" x="96" y="142"/>
  <use href="#node" x="160" y="122"/>
  <use href="#node" x="224" y="142"/>
  <use href="#node" x="108" y="92"/>
  <use href="#node" x="52" y="104"/>
  <use href="#node" x="52" y="60"/>
  <use href="#node" x="212" y="92"/>
  <use href="#node" x="268" y="104"/>
  <use href="#node" x="268" y="60"/>
  <use href="#node" x="160" y="40"/>
```

**You should see:** eleven nodes, one wherever lines meet.

<p><img src="../../../images/svg/core/09-reuse/step-3.webp" alt="The tree with eleven round, dark nodes, one wherever lines meet or end" width="560"></p>

**If you don't:** if one is missing, look for two lines with the same numbers. The second copy is exactly on top of the first.

---

### 4. Change your mind

Circles look a bit plain. Let's have hexagons. In the `defs`, change the two circles to these:

```xml
  <polygon points="0,-16 14,-8 14,8 0,16 -14,8 -14,-8" fill="#39426a"/>
  <polygon points="0,-12 10.5,-6 10.5,6 0,12 -10.5,6 -10.5,-6" fill="#191e3a"/>
```

A hexagon has six corners, and here they are, one after another. Save it.

**You should see:** eleven hexagons.

<p><img src="../../../images/svg/core/09-reuse/step-4.webp" alt="The same tree, and all eleven nodes are hexagons now" width="560"></p>

**If you don't:** if a node disappeared, check that both lines end in `/>`.

You changed two lines. With copy and paste, it would have been twenty-two.

---

## Make each copy different

### 5. Give each its own colour

A player wants to see what they've learned, what they could learn next, and what's still locked. That's three looks for one shape.

At the moment, every frame is dark blue, because the drawing says so: `fill="#39426a"`. **A shape's own colour always wins over the copy's.** So take it off, and leave the choice to each copy:

```xml
  <polygon points="0,-16 14,-8 14,8 0,16 -14,8 -14,-8"/>
```

Now give each `use` a class. Readers of your code will thank you for calling them what they mean:

```xml
  <use href="#node" x="160" y="178" class="done"/>
  <use href="#node" x="96" y="142" class="done"/>
  <use href="#node" x="160" y="122" class="done"/>
  <use href="#node" x="224" y="142" class="ready"/>
  <use href="#node" x="108" y="92" class="ready"/>
  <use href="#node" x="52" y="104" class="done"/>
  <use href="#node" x="52" y="60" class="ready"/>
  <use href="#node" x="212" y="92" class="locked"/>
  <use href="#node" x="268" y="104" class="locked"/>
  <use href="#node" x="268" y="60" class="locked"/>
  <use href="#node" x="160" y="40" class="locked"/>
```

And in `skills.css`, say what each looks like:

```css
.done {
    fill: #ffcf5a;
}

.ready {
    fill: #7fd4ff;
}

.locked {
    fill: #39426a;
}
```

**You should see:** four gold frames, three light blue ones and four dark ones.

<p><img src="../../../images/svg/core/09-reuse/step-5.webp" alt="The tree with four gold hexagon frames, three light blue ones and four dark ones. They're all dark inside" width="560"></p>

**If you don't:** if they're all black, the frame has no `fill`, which is right, and the classes aren't there yet. If nothing changed, the frame still has its `fill`.

A shape with no colour of its own leaves a gap, and the copy's colour fills it.

---

### 6. Change the inside too

The inside could do with a colour that goes with its frame. But each copy has only one `fill`, and the frame has used it.

You might try `.done .inside`, for *the inside of anything that's done*. **That doesn't work with a copy.** The shapes inside it are in the `defs`, not in the `use`, so no rule that starts outside can find its way to them.

**A CSS variable can.** Everything inside a copy can look up a variable that the copy has. So put a name where the colour was, in the drawing. The inside gets a class, and loses its `fill`:

```xml
  <polygon points="0,-12 10.5,-6 10.5,6 0,12 -10.5,6 -10.5,-6" class="inside"/>
```

In the stylesheet, say that its colour is whatever `--inside` is, and give each kind of skill its own:

```css
.done {
    fill: #ffcf5a;
    --inside: #7a4a12;
}

.ready {
    fill: #7fd4ff;
    --inside: #1b4a6b;
}

.locked {
    fill: #39426a;
    --inside: #191e3a;
}

.inside {
    fill: var(--inside);
}
```

**You should see:** a warm brown inside the gold ones, and a deep blue inside the light blue ones.

<p><img src="../../../images/svg/core/09-reuse/step-6.webp" alt="The tree. The gold frames are brown inside, the light blue ones are deep blue, and the locked ones are nearly black" width="560"></p>

**If you don't:** if the insides are black, check that it's `--inside` in all four rules, with both hyphens.

[Variables](../../css/core/13-variables.md) has more about them. For a drawing, remember this: **`fill` on the `use` is the first colour, and variables are for all the others.**

---

### 7. Put pictures on them

Now for the six pictures in your `defs`. This is one of them:

```xml
    <symbol id="heart" viewBox="0 0 24 24">
      <path d="M12 21 C4 15 2.5 11.5 2.5 8.5 A5 5 0 0 1 12 6.5 A5 5 0 0 1 21.5 8.5 C21.5 11.5 20 15 12 21 Z"/>
    </symbol>
```

A **`symbol`** is like a group that brings its own paper. This one's is 24 by 24, as most icons' are, while your tree's is 320 by 200. That doesn't matter, because **when you use a symbol, you say how big it should be**. Under the skills, add three:

```xml
  <use href="#heart" class="icon done" x="152" y="170" width="16" height="16"/>
  <use href="#blade" class="icon done" x="88" y="134" width="16" height="16"/>
  <use href="#flame" class="icon done" x="152" y="114" width="16" height="16"/>
```

They're 16 by 16. So to be in the middle of a node, each starts 8 to the left of it and 8 above: `160 − 8` is `152`. They need a colour as well, which is one more variable:

```css
.done {
    fill: #ffcf5a;
    --inside: #7a4a12;
    --icon: #fff3cf;
}

.ready {
    fill: #7fd4ff;
    --inside: #1b4a6b;
    --icon: #d9f3ff;
}

.locked {
    fill: #39426a;
    --inside: #191e3a;
    --icon: #5a6799;
}

.icon {
    fill: var(--icon);
}
```

A picture has two classes, and both of them choose a `fill`. The later rule wins, so keep `.icon` below the other three.

**You should see:** a heart, a sword and a flame on the first three.

<p><img src="../../../images/svg/core/09-reuse/step-7.webp" alt="The bottom of the tree, close up, with a heart, a sword and a flame on three gold nodes" width="560"></p>

**If you don't:** if a picture is very big, it has no `width` and `height`.

**Try a few sizes** on the heart, such as `30`. It stays sharp, and nobody has to draw it again. That's the difference between the two: **a group is a piece of this drawing, and a symbol is a small drawing by itself.**

---

## The whole tree from a list

### 8. Let Java place them

There are eight more pictures to go, and you've already got a line for each node. Worse, a real game's skills aren't in a drawing. They're in a list, somewhere in its code.

So take the `use` lines out of `skills.svg`, all fourteen. The node, the pictures and the lines stay. In `SkillsPage.java`, add a method that puts *one* skill on the tree:

```java
    // Puts one skill on the tree: its node, and its picture in front
    private SvgGroup skill(String picture, float x, float y, String state) {
        SvgGroup skill = new SvgGroup();
        skill.append(new SvgUse("node"));
        skill.append(new SvgUse(picture).at(-8, -8).size(16, 16).addClass("icon"));
        skill.addClass(state);
        skill.moveTo(x, y);
        tree.append(skill);
        return skill;
    }
```

- **`new SvgUse("node")`** is `<use href="#node"/>`, without the `#`.
- **`.at(-8, -8).size(16, 16)`** is the picture's `x`, `y`, `width` and `height`.
- **They're both in a group, round `0 0`,** so `skill.moveTo(x, y)` moves the two together.
- **The class is on the group.** Its `fill` and its variables pass down to both.

Then the list, at the end of the constructor:

```java
        skill("heart", 160, 178, "done");
        skill("blade", 96, 142, "done");
        skill("flame", 160, 122, "done");
        skill("shield", 224, 142, "ready");
        skill("bolt", 108, 92, "ready");
        skill("blade", 52, 104, "done");
        skill("blade", 52, 60, "ready");
        skill("heart", 212, 92, "locked");
        skill("shield", 268, 104, "locked");
        skill("shield", 268, 60, "locked");
        skill("star", 160, 40, "locked").resize(1.7f);
```

It also needs these two:

```java
import com.crystalgraphics.svg.element.SvgGroup;
import com.crystalgraphics.svg.element.SvgUse;
```

**The last one is the big prize,** so `resize(1.7f)` makes it 1.7 times as big: its node and its star.

Start the game again.

**You should see:** the whole tree, with a picture on each skill, and a big star at the top.

<p><img src="../../../images/svg/core/09-reuse/finished.webp" alt="The finished skill tree, with a picture on each of its eleven nodes and a big star at the top" width="560"></p>

**If you don't:** if a node has no picture, look in the log. It says which name it couldn't find: `nothing in the drawing has that id`.

A new skill is one more line. And if you'd rather have circles after all, you know where to go.

---

## Try it yourself

**Let players learn a skill.** When they click one that's ready, it should turn gold.

`tree.onClick(skill, () -> …)` runs what's after the arrow when somebody clicks that skill. ([Lesson 7, Clicks and pointing: let people choose a shape](07-clicks-and-pointing.md) is all about it.) And a different look is a different class. Which class goes, and which one comes?

<details>
<summary>Show the answer</summary>

In the `skill` method, just before `return skill;`:

```java
        if (state.equals("ready")) {
            tree.onClick(skill, () -> {
                skill.removeClass("ready");
                skill.addClass("done");
            });
        }
```

People should see that they can click it, so add a rule:

```css
.ready {
    cursor: pointer;
}
```

<p><img src="../../../images/svg/core/09-reuse/answer.webp" alt="The pointer is on the first shield, which was light blue. It's gold now" width="560"></p>

The next skill along should become ready now, and that takes more Java than this lesson has. But it's the same two lines, for another skill.

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/09-reuse-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/skills.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 320 200">
  <defs>
    <!-- one skill -->
    <g id="node">
      <polygon points="0,-16 14,-8 14,8 0,16 -14,8 -14,-8"/>
      <polygon points="0,-12 10.5,-6 10.5,6 0,12 -10.5,6 -10.5,-6" class="inside"/>
    </g>

    <!-- the pictures -->
    <symbol id="heart" viewBox="0 0 24 24">
      <path d="M12 21 C4 15 2.5 11.5 2.5 8.5 A5 5 0 0 1 12 6.5 A5 5 0 0 1 21.5 8.5 C21.5 11.5 20 15 12 21 Z"/>
    </symbol>
    <symbol id="blade" viewBox="0 0 24 24">
      <path d="M17 3 H21 V7 L10.5 17.5 L6.5 13.5 Z M5 14 L10 19 L8.5 20.5 L7 19 L4 22 L2 20 L5 17 L3.5 15.5 Z"/>
    </symbol>
    <symbol id="shield" viewBox="0 0 24 24">
      <path d="M12 2 L20 5 V11 C20 16.5 16.5 20 12 22 C7.5 20 4 16.5 4 11 V5 Z"/>
    </symbol>
    <symbol id="flame" viewBox="0 0 24 24">
      <path d="M13 2 C14 6 18 8.5 18 14 A6 6 0 0 1 6 14 C6 11 8 9.5 8.5 7 C10 8 10.5 9.5 10.5 11 C12.5 9 13.5 6 13 2 Z"/>
    </symbol>
    <symbol id="bolt" viewBox="0 0 24 24">
      <path d="M14 2 L5 13.5 H11 L10 22 L19 10 H13 Z"/>
    </symbol>
    <symbol id="star" viewBox="0 0 24 24">
      <path d="M12 2 L15 9 L22 9.5 L16.5 14 L18.5 21 L12 17 L5.5 21 L7.5 14 L2 9.5 L9 9 Z"/>
    </symbol>
  </defs>

  <!-- the lines between the skills -->
  <path d="M160 178 L96 142 L52 104 V60 M160 178 L224 142 L268 104 V60 M160 178 V40 M96 142 L108 92 L160 40 M224 142 L212 92 L160 40" fill="none" stroke="#39426a" stroke-width="3"/>
  <path d="M160 178 L96 142 L52 104 M160 178 V122" fill="none" stroke="#ffcf5a" stroke-width="3"/>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/skills.css</code></summary>

```css
/* The skill tree */

.page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    background: radial-gradient(#262d55, #0c0f20);
}

.tree {
    width: 640px;
    height: 400px;
}

.done {
    fill: #ffcf5a;
    --inside: #7a4a12;
    --icon: #fff3cf;
}

.ready {
    fill: #7fd4ff;
    --inside: #1b4a6b;
    --icon: #d9f3ff;
}

.locked {
    fill: #39426a;
    --inside: #191e3a;
    --icon: #5a6799;
}

.inside {
    fill: var(--inside);
}

.icon {
    fill: var(--icon);
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/SkillsPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.svg.element.SvgGroup;
import com.crystalgraphics.svg.element.SvgUse;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public final class SkillsPage extends UIElement {

    private final SvgElement tree = new SvgElement("wolfquest:textures/gui/skills.svg");

    public SkillsPage() {
        addClass("page");
        tree.addClass("tree");
        append(tree);

        skill("heart", 160, 178, "done");
        skill("blade", 96, 142, "done");
        skill("flame", 160, 122, "done");
        skill("shield", 224, 142, "ready");
        skill("bolt", 108, 92, "ready");
        skill("blade", 52, 104, "done");
        skill("blade", 52, 60, "ready");
        skill("heart", 212, 92, "locked");
        skill("shield", 268, 104, "locked");
        skill("shield", 268, 60, "locked");
        skill("star", 160, 40, "locked").resize(1.7f);
    }

    // Puts one skill on the tree: its node, and its picture in front
    private SvgGroup skill(String picture, float x, float y, String state) {
        SvgGroup skill = new SvgGroup();
        skill.append(new SvgUse("node"));
        skill.append(new SvgUse(picture).at(-8, -8).size(16, 16).addClass("icon"));
        skill.addClass(state);
        skill.moveTo(x, y);
        tree.append(skill);
        return skill;
    }
}
```

</details>

---

## You can now

- draw something once, and use it as often as you like
- change every copy in one place
- give each copy its own colours, inside and out
- keep icons as symbols, and use them at any size

---

## Next

The lines in this tree are solid. What if one could fill up as you make progress, or walk along by itself? [Lesson 10, Dashes: show how much of a line is done](10-dashes.md) does both with one property.
