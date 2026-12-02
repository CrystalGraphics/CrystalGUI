---
title: Choose colours and sizes
description: Mix your own colours, and choose how big your text and other elements are.
sidebar_position: 4
kind: lesson
---

# Choose colours and sizes

You can choose any element now, but the panel's colours clash. The title looks like the rest of the text, the emerald is
tiny, and the **Accept** button stretches across the whole panel. Let's fix all of that.

This is what you'll make:

<!-- remake: python tools/studio/studio.py take css/introduction/04-choose-colours-and-sizes -->

<img src="../../../images/css/introduction/04-choose-colours-and-sizes/own-sizes.webp" alt="The panel no longer reaches the right side of the window. The emerald is much bigger, with a clear 10 on it, and the Accept button is small, on the panel's left" width="520">

**Get ready to:**

- mix any colour you like
- make text bigger and bolder
- choose how wide and how tall an element is

---

## What you need

- **The quest panel with your three rules,** open in its window. If yours looks different from the picture at the top of
  [Lesson 3: Write your first rules](03-write-your-first-rules.md), replace what's in your `quest.css` with [that lesson's finished
  one](../../../examples/css/introduction/03-write-your-first-rules/src/main/resources/assets/wolfquest/ui/styles/quest.css).
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. Save it after each change.

---

## 1. Mix your own colours

Gold text, a dark blue-green panel and a deep yellow button don't go well together, and there are only so many colour
names to choose from. A **hex colour** lets you mix your own, so let's use browns that make the panel look like dark
wood, with a button that looks like gold.

Keep the same three rules in `quest.css`, but change their colours to these. `#accept` gets a new line too, for the
colour of the word on the button:

```css
text {
    color: #b8a88f;
}

.panel {
    background: #2b2118;
}

#accept {
    background: #d9a93f;
    color: #2b1d0c;
}
```

A rule can make several changes, one after another. The `#accept` rule now says ***"Find the element with the id accept.
Make its background gold, and make its text dark brown."*** It still says **what** to change, then **how** to change it.
This time, the **how** has two changes in it.

A hex colour like `#d9a93f` can look like nonsense until you split it into pairs. Each pair says how much red, green or
blue light to mix in:

| | Red | Green | Blue |
|---|---|---|---|
| `#d9a93f` | `d9` | `a9` | `3f` |

Each pair goes from `00`, which is none of that light, to `ff`, which is as much as possible. Each character counts from
`0` to `9`, then carries on from `a` to `f`. This colour has a lot of red, a bit less green and only a little blue. Red
and green light mix to make yellow, and the extra red turns that yellow into gold. You don't have to work out hex
colours yourself. Choose a colour in any colour picker, then copy its hex code.

You can add a fourth pair at the end to make a colour see-through. It goes from `00`, which makes the colour invisible,
to `ff`, which makes it solid, so you can't see through it at all. Every colour in this quest panel is solid, so that's
all we need to know about see-through colours for now. [Units and colours](../reference/units-and-colours.md) covers
every way to write a colour, and lists all the colour names.

**You should see:** light brown text on a dark brown panel, with a gold button. The word *Accept* is dark brown now, so
it's much easier to read.

| Colour names | Hex colours |
|:---:|:---:|
| <img src="../../../images/css/introduction/03-write-your-first-rules/golden-button.webp" alt="The same panel with a deep yellow Accept button. The word on it is hard to read" width="380"> | <img src="../../../images/css/introduction/04-choose-colours-and-sizes/wooden-colours.webp" alt="The panel is now dark brown, with light brown text. The Accept button is gold, with a dark brown word that's easy to read" width="380"> |

**If you don't:** find the colour that's wrong, then check its `#` and the six characters after the `#`. Those
characters can only be `0` to `9` or `a` to `f`. CrystalGUI can't use a hex colour with any other character in it.

---

## 2. Help players find the title

What would a player read first? All the text looks the same, so the title doesn't stand out. Bigger, thicker letters
will show players where to start reading.

Add this rule **above** the `text` rule in `quest.css`, right below the comment. Being above the `text` rule doesn't
change how the title looks yet, but it'll matter in
[Lesson 7: Make your rules work together](07-make-your-rules-work-together.md):

```css
.title {
    font-size: 28px;
    font-weight: bold;
}
```

Try reading this rule yourself before you go on. If your sentence was close to *"Find every element with the class
title. Make its text size 28 pixels, and make its text bold,"* you've read it exactly right.

`font-size` is the size of the text. The `px` in `28px` is a **unit**, which tells CrystalGUI how the number is
measured. `px` is short for *pixels*. Before this step, the title was `20px`, like the rest of the text. Keep the number
and its unit together, with no space between them. Every size needs a unit except `0`.

`font-weight` is how thick the letters are. `bold` makes them thicker, and `normal` is the thickness they had before.
That's all we need to know about text for now. [Style text](../styling/style-text.md) covers the other ways to change
how text looks.

**You should see:** *Feed the wolves* is bigger than the rest of the text, and its letters are thicker.

| `20px` and normal | `28px` and bold |
|:---:|:---:|
| <img src="../../../images/css/introduction/04-choose-colours-and-sizes/wooden-colours.webp" alt="The panel is now dark brown, with light brown text. The Accept button is gold, with a dark brown word that's easy to read" width="380"> | <img src="../../../images/css/introduction/04-choose-colours-and-sizes/bold-title.webp" alt="Feed the wolves is now bigger than the rest of the text, and its letters are thicker" width="380"> |

**If you don't:**

- **The title isn't bigger:** check for `px` right after the number. Without `px`, CrystalGUI skips that change, and the
  log says `wolfquest:quest:3 '.title { font-size }' is '28', which the property does not take — skipping declaration`.
  The `3` is the line in `quest.css` where the rule starts, so yours could be a different number.
- **Its letters aren't thicker:** check the spelling of `font-weight` and `bold`.

---

## 3. Give elements their own sizes

Drag one side of the window to make it wider. The panel and the button both stretch with the window, and end up much
wider than they need to be. The emerald has the opposite problem: it's tiny. Let's choose a size for each of them.

In `quest.css`, give `.panel` a `width`, and give `#accept` a `width` and a `height`. Put these new lines first in their
rules. The emerald needs a rule of its own, **between** those two:

```css
.panel {
    width: 400px;
    background: #2b2118;
}

.item {
    width: 48px;
    height: 48px;
}

#accept {
    width: 112px;
    height: 40px;
    background: #d9a93f;
    color: #2b1d0c;
}
```

Every element takes up a rectangle of space, whether it's text, an item, a button or a container. `width` sets how wide
that rectangle is, and `height` sets how tall it is. So the `.item` rule says ***"Find every element with the class
item. Make it 48 pixels wide and 48 pixels tall."*** We didn't give the panel a `height`, so it's tall enough to fit the
elements inside it. If you add more text to the panel, the panel gets taller by itself.

You can also use a percentage. `width: 50%` makes an element half as wide as the space inside its container. We'll keep
`400px` for now. [Set an element's size](../layout/set-a-size.md) explains when to use pixels and when to use a
percentage.

**You should see:** the panel is narrower than before. The emerald is three times as wide and three times as tall, so
it's easy to see the *10* on it. The button is smaller, and it's on the left side of the panel, with the word *Accept*
in the middle of the button. If you make the window wider again, the panel, the emerald and the
button all stay the same size.

| Before choosing sizes | Sizes of their own |
|:---:|:---:|
| <img src="../../../images/css/introduction/04-choose-colours-and-sizes/bold-title.webp" alt="Feed the wolves is now bigger than the rest of the text, and its letters are thicker" width="380"> | <img src="../../../images/css/introduction/04-choose-colours-and-sizes/own-sizes.webp" alt="The panel no longer reaches the right side of the window. The emerald is much bigger, with a clear 10 on it, and the Accept button is small, on the panel's left" width="380"> |

**If you don't:** check that each new line ends with a semicolon. If one is missing, CrystalGUI reads that line and the
next line as a single value. It can't use that value, so it skips both changes.

---

## Try it yourself

1. Make *Bring 5 bones to the pack.* smaller than *Emeralds*, and make it bold.
2. Make the panel **half as wide as the window**. Then drag one side of the window to make it wider, and watch the
   panel.

<details>
<summary>Answer</summary>

**1.** Put this rule at the end of `quest.css`:

```css
.details {
    font-size: 16px;
    font-weight: bold;
}
```

*Emeralds* is `20px`, so `16px` is smaller. You can use any size below `20px`.

**2.** In the `.panel` rule, change the `width` from `400px` to `50%`:

```css
.panel {
    width: 50%;
    background: #2b2118;
}
```

The panel's container is the page, and the page fills the window. So half as wide as the page is half as wide as the
window.

**You should see:** *Bring 5 bones to the pack.* is smaller, and its letters are thicker. The panel gets wider as you
make the window wider, and is always half as wide as the window.

**If you don't:** if the text hasn't changed, check that the selector is `.details`, with a dot at the start and an `s`
at the end. If the panel hasn't changed, check that its `width` is `50%`, without `px`.

Here are both changes, before the window is made any wider:

<img src="../../../images/css/introduction/04-choose-colours-and-sizes/answer-half-width.webp" alt="The quest panel fills the left half of its window. Bring 5 bones to the pack. is small and bold" width="380">

Before you start the next lesson, delete the `.details` rule, and change the panel's `width` back to `400px`.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[04-choose-colours-and-sizes](../../../examples/css/introduction/04-choose-colours-and-sizes/).
If your quest panel looks different, compare your files with these. The mod's
[README](../../../examples/css/introduction/04-choose-colours-and-sizes/README.md)
says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [quest.css](../../../examples/css/introduction/04-choose-colours-and-sizes/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is your stylesheet | **changed** |
| [QuestPage.java](../../../examples/css/introduction/04-choose-colours-and-sizes/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [WolfQuest.java](../../../examples/css/introduction/04-choose-colours-and-sizes/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the app | the same |
| [WolfQuestPlugin.java](../../../examples/css/introduction/04-choose-colours-and-sizes/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds the app to the launcher | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../examples/css/introduction/04-choose-colours-and-sizes/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../examples/css/introduction/04-choose-colours-and-sizes/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../examples/css/introduction/04-choose-colours-and-sizes/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../examples/css/introduction/04-choose-colours-and-sizes/build.gradle.kts),
[settings.gradle.kts](../../../examples/css/introduction/04-choose-colours-and-sizes/settings.gradle.kts),
[gradle.properties](../../../examples/css/introduction/04-choose-colours-and-sizes/gradle.properties),
[gradlew](../../../examples/css/introduction/04-choose-colours-and-sizes/gradlew),
[gradlew.bat](../../../examples/css/introduction/04-choose-colours-and-sizes/gradlew.bat),
[gradle-wrapper.jar](../../../examples/css/introduction/04-choose-colours-and-sizes/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../examples/css/introduction/04-choose-colours-and-sizes/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../examples/css/introduction/04-choose-colours-and-sizes/.gitignore).

The *Try it yourself* answer is in its own
[quest.css](../../../examples/css/introduction/try-it-yourself/04-choose-colours-and-sizes/src/main/resources/assets/wolfquest/ui/styles/quest.css),
outside the mod.

---

## You can now

- **mix any colour**, and write it as a hex colour
- **change the size and thickness of text**
- **set how wide and tall an element is**, in pixels, or set its width as a percentage

---

## Next

The panel's colours go together now, but its contents still touch its edges. It's also stuck in the corner of the
window. In [Lesson 5: Make room around elements](05-make-room-around-elements.md), you'll give them some space, then put the panel
in the middle.
