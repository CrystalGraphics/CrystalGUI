---
title: Make room around elements
description: Add space and a border around elements, then put your panel in the middle of its window.
sidebar_position: 5
kind: lesson
---

# Make room around elements

Your panel has its own colours and sizes now, but it's still stuck in the top-left corner of its window. A quest should
be easier to notice. Let's add some space and a border, then move the panel to the middle.

By the end of this lesson, it'll look like this:

<!-- remake: python tools/studio/studio.py take css/introduction/05-make-room-around-elements -->

<img src="../../../images/css/introduction/05-make-room-around-elements/centred-panel.webp" alt="The panel is in the middle of the window, with the same space on its left and right, and the same space above and below it" width="520">

**Get ready to:**

- add space inside the panel
- draw a border around it
- move it into the middle of the window, and keep it there

---

## What you need

- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor, and the *Wolf quest* window open
  in the game. You'll keep saving after each change.
- **The same panel as at the end of [Lesson 4: Choose colours and sizes](04-choose-colours-and-sizes.md).** If yours is different,
  copy [its finished
  quest.css](../../../examples/css/introduction/04-choose-colours-and-sizes/src/main/resources/assets/wolfquest/ui/styles/quest.css)
  over your own.

---

## 1. Add space inside the panel

Look at the left edge of the panel. The text, the emerald and the button touch it, so the panel looks cramped. Let's add
some space **inside** the panel, between its edges and the elements it holds.

Put `padding` under the `width` in the `.panel` rule:

```css
.panel {
    width: 400px;
    padding: 20px;
    background: #2b2118;
}
```

An element's **contents** are its text, or the elements inside it. **Padding** is the space between an element's edges
and its contents. Think of a parcel: padding is the bubble wrap between the cardboard and the present. `padding: 20px`
adds 20 pixels of space on all four sides. The panel's background fills that space too.

Padding is part of the `width` you chose, so the panel is still `400px` wide. With `20px` of padding on the left and
another `20px` on the right, there's `360px` left for the panel's contents.

**You should see:** brown space on all four sides, between the panel's edges and its contents. The panel is taller, but
it's still the same width.

| Without padding | `padding: 20px` |
|:---:|:---:|
| <img src="../../../images/css/introduction/04-choose-colours-and-sizes/own-sizes.webp" alt="The panel no longer reaches the right side of the window. The emerald is much bigger, with a clear 10 on it, and the Accept button is small, on the panel's left" width="380"> | <img src="../../../images/css/introduction/05-make-room-around-elements/padding.webp" alt="Brown space between the panel's edges and everything in it" width="380"> |

**If you don't:** make sure `padding` is in the `.panel` rule, between its two curly brackets.

---

## 2. Draw a gold border

On a dark window, it's hard to see where the dark brown panel ends. A thin gold line around the panel will show players
its shape.

Give `.panel` a `border`, right under its `padding`:

```css
.panel {
    width: 400px;
    padding: 20px;
    border: 2px solid #c9a15a;
    background: #2b2118;
}
```

A **border** is a line around the outside of the padding. The value of `border` has three parts here, with a space
between each part:

- `2px` is how thick the line is.
- `solid` is the kind of line: one unbroken line. Here, *solid* isn't about whether you can see through the colour.
- `#c9a15a` is the line's colour, a gold hex colour.

The border is part of the panel's `width` too. It takes up another `2px` on the left and `2px` on the right, so there's
`356px` left for the panel's contents. [Add borders, round corners and
outlines](../styling/add-borders-corners-and-outlines.md) shows how to give each side of an element a different border.

**You should see:** a thin gold line all the way around the panel.

| Without a border | `border: 2px solid #c9a15a` |
|:---:|:---:|
| <img src="../../../images/css/introduction/05-make-room-around-elements/padding.webp" alt="Brown space between the panel's edges and everything in it" width="380"> | <img src="../../../images/css/introduction/05-make-room-around-elements/gold-border.webp" alt="A thin gold line around the panel" width="380"> |

**If you don't:** check the spaces between the three parts. If there's no space between two parts, like `2pxsolid`,
CrystalGUI can't use the value, so it doesn't draw the border.

---

## 3. Move the panel out of the corner

The panel is still pushed into the top-left corner of the window, right below the title bar. More padding won't help,
because padding only adds space inside the panel. We need space **outside** the panel.

That's what `margin` is for. Add one to `.panel`, after the `border`:

```css
.panel {
    width: 400px;
    padding: 20px;
    border: 2px solid #c9a15a;
    margin: 24px;
    background: #2b2118;
}
```

A **margin** is empty space outside an element's border. It keeps the element away from its container's edges and from
other elements. The element's background doesn't fill its margin.

Every element can have all four of these parts. Here they are, from the inside out:

```text
contents     the element's text, or the elements inside it
padding      space around the contents, filled by the background
border       a line around the padding
margin       empty space outside the border
```

Here are the same four parts on your panel, each in its own colour:

![The quest panel with its four parts coloured and labelled. The contents, which are the text, the emerald and the button, are in the middle. Padding goes around them, then the thin border, then the margin outside the border](../../../images/css/introduction/05-make-room-around-elements/four-parts.webp)

Padding and margin both add space. If you mix them up, look for the border line between them. **Padding is inside the
line, and margin is outside it.** [Use padding, margins and gaps to add
space](../layout/add-space-with-padding-margins-and-gaps.md) shows how to use a different amount of padding or margin on
each side.

**You should see:** there's now `24px` of space between the panel and the title bar above it, and `24px` between the
panel and the left edge of the window. You can see the window's background in that space.

| Without a margin | `margin: 24px` |
|:---:|:---:|
| <img src="../../../images/css/introduction/05-make-room-around-elements/gold-border.webp" alt="A thin gold line around the panel" width="380"> | <img src="../../../images/css/introduction/05-make-room-around-elements/margin.webp" alt="The panel has moved away from the title bar and the window's left edge" width="380"> |

**If you don't:** if the new space is inside the gold border, check that you added `margin`, not more `padding`.

---

## 4. Put the panel in the middle

The panel is out of the corner, but a quest would look better in the middle of its window. How much margin would that
take? It depends on the window's size, and players can change that. So let's ask CrystalGUI to work it out.

This time, don't add a line. Change the value of the panel's `margin` from `24px` to `auto`:

```css
.panel {
    width: 400px;
    padding: 20px;
    border: 2px solid #c9a15a;
    margin: auto;
    background: #2b2118;
}
```

The page fills the window, so there's empty space around the panel. `margin: auto` shares that space out, like four
springs pushing on the panel's sides. The left and right springs push equally, so the panel stops halfway across. The
top and bottom springs push equally too, so it stops halfway down.

**You should see:** the panel in the middle of the window, below the title bar. Make the window bigger, and the panel
moves to stay in the middle.

| `margin: 24px` | `margin: auto` |
|:---:|:---:|
| <img src="../../../images/css/introduction/05-make-room-around-elements/margin.webp" alt="The panel has moved away from the title bar and the window's left edge" width="380"> | <img src="../../../images/css/introduction/05-make-room-around-elements/centred-panel.webp" alt="The panel is in the middle of the window, with the same space on its left and right, and the same space above and below it" width="380"> |

**If you don't:** make sure there's only one `margin` line in the `.panel` rule. If there's a second one below it that
still says `24px`, CrystalGUI uses that one instead, so delete it.

Now the panel has room inside it, a border around it, and its own place in the middle of the window.

---

## Try it yourself

Draw a thin border around *Bring 5 bones to the pack.*, in the same gold as the panel's border. Leave `8px` of space
between the text and its border, and `12px` of space on every side **outside** that border.

**Before you write the rule, decide which space is padding, and which is margin.**

<details>
<summary>Answer</summary>

Put this rule at the end of `quest.css`:

```css
.details {
    padding: 8px;
    border: 1px solid #c9a15a;
    margin: 12px;
}
```

The `8px` is inside the border, so it's **padding**. The `12px` is outside it, so it's **margin**. Any thin border is
fine, so yours doesn't have to be `1px`.

**You should see:** a thin gold line around *Bring 5 bones to the pack.*, with space on both sides of the line. The
panel is taller, but it's still `400px` wide.

**If you don't:** if the text touches its border, check `padding`. If there's no extra space outside the border, check
`margin`.

The space inside the new border is the padding, and the extra space outside it is the margin:

<img src="../../../images/css/introduction/05-make-room-around-elements/answer-details-border.webp" alt="The quest panel with a thin gold border around Bring 5 bones to the pack. There's space inside the border and outside it" width="380">

When you've finished with your new border, delete the `.details` rule. Then your panel is ready for the next lesson.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[05-make-room-around-elements](../../../examples/css/introduction/05-make-room-around-elements/).
If your quest panel looks different, compare your files with these. The mod's
[README](../../../examples/css/introduction/05-make-room-around-elements/README.md)
says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [quest.css](../../../examples/css/introduction/05-make-room-around-elements/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is your stylesheet | **changed** |
| [QuestPage.java](../../../examples/css/introduction/05-make-room-around-elements/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [WolfQuest.java](../../../examples/css/introduction/05-make-room-around-elements/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the app | the same |
| [WolfQuestPlugin.java](../../../examples/css/introduction/05-make-room-around-elements/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds the app to the launcher | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../examples/css/introduction/05-make-room-around-elements/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../examples/css/introduction/05-make-room-around-elements/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../examples/css/introduction/05-make-room-around-elements/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../examples/css/introduction/05-make-room-around-elements/build.gradle.kts),
[settings.gradle.kts](../../../examples/css/introduction/05-make-room-around-elements/settings.gradle.kts),
[gradle.properties](../../../examples/css/introduction/05-make-room-around-elements/gradle.properties),
[gradlew](../../../examples/css/introduction/05-make-room-around-elements/gradlew),
[gradlew.bat](../../../examples/css/introduction/05-make-room-around-elements/gradlew.bat),
[gradle-wrapper.jar](../../../examples/css/introduction/05-make-room-around-elements/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../examples/css/introduction/05-make-room-around-elements/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../examples/css/introduction/05-make-room-around-elements/.gitignore).

The *Try it yourself* answer is in its own
[quest.css](../../../examples/css/introduction/try-it-yourself/05-make-room-around-elements/src/main/resources/assets/wolfquest/ui/styles/quest.css),
outside the mod.

---

## You can now

- **tell padding, border and margin apart**, and use each of them
- **work out how much space is left** for an element's contents
- **put an element in the middle of its container**

---

## Next

The panel has some room now, but everything inside it is still in one column. In
[Lesson 6: Arrange elements in rows and columns](06-arrange-elements-in-rows-and-columns.md), you'll put the reward beside the
button, then frame it like a prize.
