---
title: Arrange elements in rows and columns
description: Put elements side by side, line them up, and frame your quest's reward.
sidebar_position: 6
kind: lesson
---

# Arrange elements in rows and columns

Your panel is in the middle of its window, with room around its contents. Inside it, though, everything is still in one
column: the emerald is above its words, and the **Accept** button is below them. Let's put the reward and the button
side by side.

Here's the row you'll make, at the bottom of the panel:

<!-- remake: python tools/studio/studio.py take css/introduction/06-arrange-elements-in-rows-and-columns -->

<img src="../../../images/css/introduction/06-arrange-elements-in-rows-and-columns/framed-reward.webp" alt="The bottom row is now a dark strip. The emerald is in a gold frame, and the Accept button has a thin, light gold line around it" width="520">

**Get ready to:**

- add the same space between several elements
- put elements side by side, and line up their middles
- make one element fill the empty space
- put a frame around the reward

---

## What you need

- **Your quest panel, in the middle of its window.** Not sure yours is right? Compare your `quest.css` with [the one
  from the last
  lesson](../../../examples/css/introduction/05-make-room-around-elements/src/main/resources/assets/wolfquest/ui/styles/quest.css).
- **Your stylesheet, open in your editor:** `src/main/resources/assets/wolfquest/ui/styles/quest.css`. In step 4, you'll
  make all the changes before you save. For every other change, save it straight away.

---

## 1. Add space between elements

There's plenty of space around the panel now, but the elements inside it are still close together. You could give each
element a margin, but then you'd have to keep all those margins the same. Instead, let's use one property on the panel
to add the same space between all of them.

That property is `gap`. In `.panel`, it goes between `margin` and `background`:

```css
.panel {
    width: 400px;
    padding: 20px;
    border: 2px solid #c9a15a;
    margin: auto;
    gap: 12px;
    background: #2b2118;
}
```

To see what `gap` does, go back to [your
map](02-put-the-quest-panel-on-the-screen.md#1-copy-the-files-and-open-the-window). `title`, `details` and `bottom` are
directly inside the panel. The panel is their **parent**, and they're the panel's **children**. The emerald, `words` and
the button are children of `bottom` instead. Your containers arrange their children in a **column**, one below another,
unless your CSS changes that. `gap` adds space **between** an element's children, but not between them and the element's
edges.

Working out the size and position of every element is called **layout**. CrystalGUI does it again whenever a change
affects those sizes or positions. The rest of this lesson changes the layout of the elements in the panel.

**You should see:** there's now space between the title and the details, and between the details and the emerald. The
emerald, the words below it and the button still touch, because they're inside `bottom`, not directly inside the panel.
The panel is a little taller, and still in the middle.

| Without a gap | `gap: 12px` |
|:---:|:---:|
| <img src="../../../images/css/introduction/05-make-room-around-elements/centred-panel.webp" alt="The panel is in the middle of the window, with the same space on its left and right, and the same space above and below it" width="380"> | <img src="../../../images/css/introduction/06-arrange-elements-in-rows-and-columns/gap.webp" alt="Space between the title, the details and the emerald. The emerald, the text below it and the button still touch" width="380"> |

**If you don't:** check that `gap` is in the `.panel` rule, and that its value is `12px`, including the unit.

---

## 2. Put the reward beside the button

The reward is what players get for accepting the quest, so let's put it beside the **Accept** button. The emerald,
`words` and the button are all inside `bottom`, which still arranges its children in a column. If it uses a row instead,
they'll be side by side.

`bottom` doesn't have a rule yet. Add one **between** the `.panel` rule and the `.item` rule:

```css
.bottom {
    flex-direction: row;
}
```

`flex-direction` chooses the direction an element arranges its children in. `row` puts them side by side, from left to
right. `column` puts them one below another, and your containers use it unless your CSS chooses another direction.

Look at your map again. `bottom` arranges its three children in a row. One of them, `words`, is a container too, and it
still arranges *Reward* and *Emeralds* in a column. You can build almost any layout this way: put containers inside
other containers, and choose a row or a column for each container.

**You should see:** from left to right, the emerald, then *Reward* above *Emeralds*, then the **Accept** button. All
three still touch, and their tops are level.

| In a column | In a row |
|:---:|:---:|
| <img src="../../../images/css/introduction/06-arrange-elements-in-rows-and-columns/gap.webp" alt="Space between the title, the details and the emerald. The emerald, the text below it and the button still touch" width="380"> | <img src="../../../images/css/introduction/06-arrange-elements-in-rows-and-columns/row.webp" alt="The emerald, Reward above Emeralds, and the Accept button side by side, touching, with their tops level" width="380"> |

**If you don't:** check that the selector is `.bottom`, with a dot. Make sure the `.bottom` rule isn't inside another
rule's curly brackets.

---

## 3. Tidy up the row

Side by side is better, but the row still looks untidy. The emerald, the words and the button touch each other, their
tops are level instead of their middles, and all the empty space is on the right. Let's fix all three.

Add two lines to `.bottom`, after its `flex-direction`. Then add a rule for `words` **between** the `.item` rule and the
`#accept` rule:

```css
.bottom {
    flex-direction: row;
    align-items: center;
    gap: 12px;
}

.words {
    flex-grow: 1;
}
```

You already know `gap`. Here, it adds space between the three elements in the row. The other two properties work in
different directions:

- `align-items` works **across** the row, from top to bottom. It goes on the container. `center` puts each child halfway
  down the row.
- `flex-grow` works **along** the row, from left to right. It goes on the child that should get wider. With `1`, `words`
  grows until it fills the empty space, and that pushes the button to the right. The other children don't grow.

In a column, *along* means top to bottom, and *across* means left to right. That's all we need for this row. [Use
flexbox to arrange elements in rows and columns](../layout/arrange-rows-and-columns-with-flexbox.md) shows more ways to
arrange rows and columns.

**You should see:** the emerald stays on the left, with *Reward* and *Emeralds* beside it. The button moves to the
right, and stops where the panel's padding starts. There's space between all three, and their middles are level.

| Still untidy | Tidied up |
|:---:|:---:|
| <img src="../../../images/css/introduction/06-arrange-elements-in-rows-and-columns/row.webp" alt="The emerald, Reward above Emeralds, and the Accept button side by side, touching, with their tops level" width="380"> | <img src="../../../images/css/introduction/06-arrange-elements-in-rows-and-columns/tidy-row.webp" alt="The emerald on the left, Reward and Emeralds beside it, and the Accept button on the right, with their middles level and space between them" width="380"> |

**If you don't:**

- **The button hasn't moved to the right:** check the spelling of `flex-grow`, and make sure it's in the `.words` rule.
- **Their tops are still level:** check `align-items` and `center` in the `.bottom` rule.

Look at the whole panel: the title comes first, the details are below it, and the reward and button share a tidy row.
That's your first full layout.

---

## 4. Frame the reward

The row is tidy, but ten emeralds should look like a prize. Let's put the whole row on a dark strip, then put a frame
around the emerald and a thin line around the button.

You've already used `padding`, `border` and `background` on the panel. Now you can use them on smaller elements, with
one new property: `border-radius`. Add these lines to the three rules you already have, but **don't save the file
yet:**

```css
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
    width: 48px;
    height: 48px;
    padding: 7px;
    border: 1px solid #c9a15a;
    border-radius: 8px;
    background: #3d2e20;
}

#accept {
    width: 112px;
    height: 40px;
    border: 1px solid #ffe08a;
    border-radius: 8px;
    background: #d9a93f;
    color: #2b1d0c;
}
```

`border-radius` rounds an element's corners. A bigger number makes the corners rounder, and `0` makes them square. The
button's corners were already slightly round, and `8px` makes them a little rounder.

Before you save, look at the `.item` rule. It's still 48 pixels wide and tall, but now it has padding and a border.
**What do you think will happen to the emerald?** Make your guess, then save the file.

**You should see:** a dark strip behind the whole row, and a thin, light gold line around the button. The emerald has a
gold frame, and it's smaller than before.

**If you don't:** check that you added the lines to the rules you already had, between their curly brackets. If the
dark strip isn't there, look at the `.bottom` rule. For the emerald's frame, look at `.item`. For the line around the
button, look at `#accept`.

| Without frames | Framed |
|:---:|:---:|
| <img src="../../../images/css/introduction/06-arrange-elements-in-rows-and-columns/tidy-row.webp" alt="The emerald on the left, Reward and Emeralds beside it, and the Accept button on the right, with their middles level and space between them" width="380"> | <img src="../../../images/css/introduction/06-arrange-elements-in-rows-and-columns/framed-reward.webp" alt="The bottom row is now a dark strip. The emerald is in a gold frame, and the Accept button has a thin, light gold line around it" width="380"> |

So why is the emerald smaller? As you saw with the panel, padding and a border are part of an element's size. Across the
48 pixels, the border takes up `1px` on each side, and the padding takes up another `7px` on each side. That leaves
`32px` for the emerald. The same happens from top to bottom.

---

## Try it yourself

Put *Reward* and *Emeralds* side by side, with `8px` of space between them. Line up their middles too.

Side by side, they take up more of the row, so start by making the panel `440px` wide. After that, **you don't need any
new rules.** Which container are *Reward* and *Emeralds* both directly inside?

<details>
<summary>Answer</summary>

First, change the `width` in the `.panel` rule from `400px` to `440px`:

```css
.panel {
    width: 440px;
    padding: 20px;
    border: 2px solid #c9a15a;
    margin: auto;
    gap: 12px;
    background: #2b2118;
}
```

*Reward* and *Emeralds* are both directly inside `words`, so add three lines to the `.words` rule:

```css
.words {
    flex-grow: 1;
    flex-direction: row;
    align-items: center;
    gap: 8px;
}
```

`bottom` arranges `words` beside the emerald and the button. But **`words` arranges its own children**, so a new
`flex-direction` in `.bottom` wouldn't put *Reward* beside *Emeralds*.

**You should see:** a wider panel, with *Reward* on the left and *Emeralds* on its right. There's a small space between
them. The button stays on the right, inside the strip's padding, because `words` still grows to fill the empty space.

**If you don't:**

- **Emeralds is still below Reward:** check that all three new lines are in the `.words` rule. If they're in `.bottom`,
  they change the emerald, `words` and the button instead.
- **There's almost no space between the button and the strip's right edge:** check that the panel's `width` is `440px`.
  With `400px`, there isn't enough room, so the row is wider than the space inside the strip's padding.

Here's the wider panel, with *Reward* and *Emeralds* in a row:

<img src="../../../images/css/introduction/06-arrange-elements-in-rows-and-columns/answer-words-row.webp" alt="The quest panel, wider than before. From left to right, its strip has the framed emerald, Reward, Emeralds and the Accept button" width="380">

Before you start the next lesson, delete those three lines from `.words`, but keep `flex-grow: 1`. Change the panel's
`width` back to `400px` too.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[06-arrange-elements-in-rows-and-columns](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/).
If your quest panel looks different, compare your files with these. The mod's
[README](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/README.md)
says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [quest.css](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is your stylesheet | **changed** |
| [QuestPage.java](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [WolfQuest.java](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the app | the same |
| [WolfQuestPlugin.java](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds the app to the launcher | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/build.gradle.kts),
[settings.gradle.kts](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/settings.gradle.kts),
[gradle.properties](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/gradle.properties),
[gradlew](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/gradlew),
[gradlew.bat](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/gradlew.bat),
[gradle-wrapper.jar](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/.gitignore).

The *Try it yourself* answer is in its own
[quest.css](../../../examples/css/introduction/try-it-yourself/06-arrange-elements-in-rows-and-columns/src/main/resources/assets/wolfquest/ui/styles/quest.css),
outside the mod.

---

## You can now

- **arrange elements in rows and columns**, by putting containers inside other containers
- **add space between an element's children**, and line them up
- **make one element fill the empty space**
- **round an element's corners**

---

## Next

Your layout is tidy, but all the text outside the button is the same colour. In [Lesson 7: Make your rules work together](07-make-your-rules-work-together.md), you'll help the title and the prize stand out. Two of your rules will
also disagree for the first time, so you'll find out which paint the decorator should use.
