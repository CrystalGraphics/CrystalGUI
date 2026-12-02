---
title: Write your first rules
description: Write your first three CSS rules, and choose elements by their type, class or id.
sidebar_position: 3
kind: lesson
---

# Write your first rules

Your quest panel is on the screen, but nobody has decorated it yet. In this lesson, you'll write three CSS instructions
of your own, and each one will change the panel while the game is running.

This is how the panel will look after all three. The colours don't go together yet, but they make each change easy to
see:

<!-- remake: python tools/studio/studio.py take css/introduction/03-write-your-first-rules -->

<img src="../../../images/css/introduction/03-write-your-first-rules/golden-button.webp" alt="The same panel with a deep yellow Accept button. The word on it is hard to read" width="520">

**Get ready to:**

- write your first CSS rule, and see what each part of it does
- choose elements by their type, class or id

---

## What you need

- **Your quest panel, open in its window.** If you don't have it yet, do
  [Lesson 2: Put the quest panel on the screen](02-put-the-quest-panel-on-the-screen.md) first, because you'll need its Java.
- **Your stylesheet, open in your editor.** It's `src/main/resources/assets/wolfquest/ui/styles/quest.css`, and we'll
  keep calling it `quest.css`.

---

## 1. Turn the text gold

You've already followed one instruction as the decorator. Now it's CrystalGUI's turn, so let's see if it makes the same
changes you did.

Add the same instruction below the comment in `quest.css`, then save the file. Leave the game running:

```css
text {
    color: gold;
}
```

An instruction like this is called a **rule**. *"Find all the text, and make it gold"* is short for *"Find all the text,
and make its colour gold."* Each part of that longer sentence is in the rule:

| In the sentence | In the rule | What it's called |
|---|---|---|
| *Find all the text* | `text` | The **selector** says **what** to change. It chooses the elements |
| *make its colour* | `color` | The **property** is the setting to change on those elements, such as their colour or width |
| *gold* | `gold` | The **value** is what to change that setting to |

Together, the property and its value say **how** to change those elements. Put a colon between the property and the
value, and a semicolon after the value. The curly brackets, `{` and `}`, go around all of the rule's properties and
values. Check your spelling too: in CSS, it's always `color`, without a *u*. `color` is only one property, and
[the CSS home page](../README.md) lists all the others.

Here, the selector is the type `text`, so this rule changes every piece of text you made with `UIText`.

**You should see:** *Feed the wolves*, *Bring 5 bones to the pack.*, *Reward* and *Emeralds* turn gold, without
restarting the game. The word *Accept* doesn't turn gold, because the button made that text, not your Java. [Use
::part() to style the parts of an element, such as a slider's handle](../core/07-style-element-parts-with-part.md) shows
how to change text like that.

| Without your rule | `color: gold` |
|:---:|:---:|
| <img src="../../../images/css/introduction/01-introduction-to-css/before-css.webp" alt="The Wolf quest window with four pieces of plain white text, a tiny emerald between the second and third, and a grey Accept button that stretches across the window" width="380"> | <img src="../../../images/css/introduction/03-write-your-first-rules/gold-text.webp" alt="The same window with all four pieces of text in gold. The word Accept is still light grey" width="380"> |

**If you don't:** look for `CrystalGUI hot reload: wolfquest:ui/styles/quest.css` in the game's log.

- **If that message is there,** CrystalGUI has read your change. Compare your rule with the one above, especially the
  colon, the semicolon and both curly brackets.
- **If it isn't there,** make sure you saved the right `quest.css`. If the message still doesn't appear, restart the
  game.

That's your first CSS rule! You wrote one instruction, and a running game followed it.

---

## 2. Bring the panel into view

The text is gold now, but the panel that holds it is still invisible. We can't use a type to choose only the panel,
because `bottom`, `words` and the page have the same type, `element`. Instead, we'll use a class from [your
map](02-put-the-quest-panel-on-the-screen.md#1-copy-the-files-and-open-the-window).

In `QuestPage.java`, `panel.addClass("panel")` gave the panel the class `panel`. Add this rule at the end of
`quest.css`. Save the file now, and after each change from here on, unless a step tells you to wait:

```css
.panel {
    background: darkslategray;
}
```

A dot in front of a name means that the name is a class. So you can read this rule as ***"Find every element with the
class panel, and make its background dark blue-green."*** `background` fills an element with a colour, behind its text
and the elements inside it. `darkslategray` is the name of that dark blue-green. If other elements had the class
`panel`, this rule would change all of them.

**You should see:** the panel, at last. It's a dark blue-green rectangle behind the text, the emerald and the button.
The panel is as wide as the window, because we haven't chosen a width for it yet.

| Without a background | `background: darkslategray` |
|:---:|:---:|
| <img src="../../../images/css/introduction/03-write-your-first-rules/gold-text.webp" alt="The same window with all four pieces of text in gold. The word Accept is still light grey" width="380"> | <img src="../../../images/css/introduction/03-write-your-first-rules/panel-background.webp" alt="A dark blue-green panel behind the text, the emerald and the button, as wide as the window" width="380"> |

**If you don't:** check for a dot before `panel`, with no space after it. Without the dot, CSS looks for a *type* called
`panel`, and no element has that type.

---

## 3. Pick out the Accept button

Accepting the quest is the most important choice in this panel, but **Accept** looks like any other button. It's the
only **Accept** button, so `accept.setId("accept")` in the Java gave it its own id, `accept`. Never use the same id for
two elements.

Add a rule for that id at the end of `quest.css`:

```css
#accept {
    background: goldenrod;
}
```

A hash, `#`, in front of a name means that the name is an id. `goldenrod` is the name of a deep yellow. So this time,
the rule says ***"Find the element with the id accept, and make its background deep yellow."*** Now you know three ways
to say **what** you want to change:

| You write | It chooses | Like |
|---|---|---|
| `text` | every element of that **type** | every wolf in the world |
| `.panel` | every element with that **class** | every wolf in your pack |
| `#accept` | the one element with that **id** | one wolf with its own name |

Remember these wolves, because they'll help in [Lesson 7: Make your rules work together](07-make-your-rules-work-together.md), when
two rules disagree. These three kinds of selector are all we need for now. [Use selectors to choose which elements your
CSS changes](../core/02-choose-elements-with-selectors.md) has more kinds, and shows how to combine them.

**You should see:** a deep yellow **Accept** button. The word *Accept* is hard to read on that yellow, so we'll make it
clearer in the next lesson. For now, the button stays the same yellow when you point at it.

| Without the `#accept` rule | `background: goldenrod` |
|:---:|:---:|
| <img src="../../../images/css/introduction/03-write-your-first-rules/panel-background.webp" alt="A dark blue-green panel behind the text, the emerald and the button, as wide as the window" width="380"> | <img src="../../../images/css/introduction/03-write-your-first-rules/golden-button.webp" alt="The same panel with a deep yellow Accept button. The word on it is hard to read" width="380"> |

**If you don't:** check that the rule says `#accept`, with a hash and a lowercase `a`. The ids and classes in your CSS
have to match the ones in the Java exactly, including capital letters.

---

## Try it yourself

1. Put a `darkred` background behind *Emeralds*, but not behind any other text. Put your new rule at the end of
   `quest.css`.
2. Read this rule like a sentence. **If you added it to `quest.css`, what would change in your window?**

```css
slider {
    background: darkred;
}
```

<details>
<summary>Answer</summary>

**1.** Put this rule at the end of `quest.css`:

```css
.item-name {
    background: darkred;
}
```

On [your map](02-put-the-quest-panel-on-the-screen.md#1-copy-the-files-and-open-the-window), *Emeralds* is the only
element with the class `item-name`, so this rule doesn't choose any other text. A rule for `text` would choose all four
pieces.

**2.** It says *"Find every slider, and make its background dark red."* **Nothing would change**, because there are no
sliders in your window. That isn't an error, so the log wouldn't mention it. If you added a slider in Java, this rule
would choose it.

**You should see:** a dark red strip behind *Emeralds*, as wide as the panel. There's no strip behind the other text.

**If you don't:** check that the selector is `.item-name`, with a dot at the start and a hyphen between the two words.

Here's the panel with your `.item-name` rule. Adding the `slider` rule wouldn't change it:

<img src="../../../images/css/introduction/03-write-your-first-rules/answer-red-strip.webp" alt="The quest panel with a dark red strip behind Emeralds. The strip is as wide as the panel, and no other text has one" width="380">

Before you start the next lesson, delete the `.item-name` rule, and the `slider` rule if you added it. Then your panel
will match the pictures again.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[03-write-your-first-rules](../../../examples/css/introduction/03-write-your-first-rules/).
If your quest panel looks different, compare your files with these. The mod's
[README](../../../examples/css/introduction/03-write-your-first-rules/README.md)
says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [quest.css](../../../examples/css/introduction/03-write-your-first-rules/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is your stylesheet | **changed** |
| [QuestPage.java](../../../examples/css/introduction/03-write-your-first-rules/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [WolfQuest.java](../../../examples/css/introduction/03-write-your-first-rules/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the app | the same |
| [WolfQuestPlugin.java](../../../examples/css/introduction/03-write-your-first-rules/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds the app to the launcher | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../examples/css/introduction/03-write-your-first-rules/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../examples/css/introduction/03-write-your-first-rules/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../examples/css/introduction/03-write-your-first-rules/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../examples/css/introduction/03-write-your-first-rules/build.gradle.kts),
[settings.gradle.kts](../../../examples/css/introduction/03-write-your-first-rules/settings.gradle.kts),
[gradle.properties](../../../examples/css/introduction/03-write-your-first-rules/gradle.properties),
[gradlew](../../../examples/css/introduction/03-write-your-first-rules/gradlew),
[gradlew.bat](../../../examples/css/introduction/03-write-your-first-rules/gradlew.bat),
[gradle-wrapper.jar](../../../examples/css/introduction/03-write-your-first-rules/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../examples/css/introduction/03-write-your-first-rules/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../examples/css/introduction/03-write-your-first-rules/.gitignore).

The *Try it yourself* answer is in its own
[quest.css](../../../examples/css/introduction/try-it-yourself/03-write-your-first-rules/src/main/resources/assets/wolfquest/ui/styles/quest.css),
outside the mod.

---

## You can now

- **write a CSS rule**, and name its selector, property and value
- **choose elements by their type, class or id**
- **check the game's log** to see if CrystalGUI has read your change

---

## Next

Your rules work, but their colours don't go together. In [Lesson 4: Choose colours and sizes](04-choose-colours-and-sizes.md),
you'll mix your own colours, then make the title, the emerald and the button easier to see and use.
