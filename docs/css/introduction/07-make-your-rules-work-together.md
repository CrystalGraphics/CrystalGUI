---
title: Make your rules work together
description: Find out which CSS rule wins when two disagree, and how elements inherit their text colour.
sidebar_position: 7
kind: lesson
---

# Make your rules work together

Your panel has a tidy layout and a framed reward. But all the text outside the button is the same colour, so the title
and the prize don't stand out. You can fix that with a few more rules, but some of them will disagree. Before they do,
you need to know which one will win.

Here's the panel you'll have at the end, with a title and a prize that stand out:

<!-- remake: python tools/studio/studio.py take css/introduction/07-make-your-rules-work-together -->

<img src="../../../images/css/introduction/07-make-your-rules-work-together/reward-words.webp" alt="Reward is small and light brown, Emeralds is green, and the word Accept is bold" width="520">

**Get ready to:**

- work out which rule wins when two disagree
- let the panel pass its text colour down
- make the title, the prize and the button's word stand out

---

## What you need

- **Your quest panel, with its dark strip and framed emerald.** If you've lost your place, start from [the last lesson's
  quest.css](../../../examples/css/introduction/06-arrange-elements-in-rows-and-columns/src/main/resources/assets/wolfquest/ui/styles/quest.css).
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. Some steps ask you to guess what
  will happen **before** you save. Save all your other changes straight away.

---

## 1. Find out which rule wins

Remember the decorator, stuck at the front door with two pots of paint? *Cascading* is how CSS chooses when instructions
disagree. Your rules have all agreed so far, so let's make two of them disagree over the title's colour.

In `quest.css`, add a `color` above the `font-size` in the `.title` rule. Leave the `.title` rule above the `text` rule,
as shown here. **Don't save the file yet:**

```css
.title {
    color: #ffd257;
    font-size: 28px;
    font-weight: bold;
}

text {
    color: #b8a88f;
}
```

Now read both rules. The first rule says *"Find every element with the class title. Make its colour bright gold, make
its text size 28 pixels, and make its text bold."* The second rule says *"Find all the text, and make its colour light
brown."*

*Feed the wolves* is text, and it has the class `title`. Both rules choose it, but it can't be both colours. **Which
colour do you think it will be?** Does the first rule in the file win, or the last rule? Or does CSS choose in another
way? Make your guess, then save the file.

**You should see:** *Feed the wolves* turns bright gold, so the `.title` rule wins. *Bring 5 bones to the pack.*,
*Reward* and *Emeralds* stay light brown, because only the `text` rule chooses them.

**If you don't:** check that the selector is `.title`, with a dot and a lowercase `t`. The class has to match
`title.addClass("title")` in the Java.

| Before you save | After you save |
|:---:|:---:|
| <img src="../../../images/css/introduction/06-arrange-elements-in-rows-and-columns/framed-reward.webp" alt="The bottom row is now a dark strip. The emerald is in a gold frame, and the Accept button has a thin, light gold line around it" width="380"> | <img src="../../../images/css/introduction/07-make-your-rules-work-together/gold-title.webp" alt="Feed the wolves is bright gold, and the rest of the text on the panel is still light brown" width="380"> |

So why did the `.title` rule win, even though the `text` rule comes last? Think back to [the wolves in *Write your first
rules*](03-write-your-first-rules.md#3-pick-out-the-accept-button). A rule for `text` is like an order for every wolf in
the world. A rule for `.title` is like an order for only your pack. The order for your pack beats the one for every
wolf. An order for one wolf, by name, would beat both. In CSS, the more exact selector is called **more specific**.

It's the same at the front door. *The front door* is more exact than *every door*, so the decorator should use the red
paint, even though the line about white paint comes last. Is that the colour you picked?

*Which selector is more specific?* is one of three questions CrystalGUI asks when rules disagree about the same property
on the same element. It asks the questions in this order, and stops as soon as one rule wins:

1. **Is only one of the rules yours?** CrystalGUI comes with default CSS rules, called **built-in styles**. They decide
   how elements look before you write any CSS. They make text `20px`, for example, and give buttons their colours. If a
   built-in style disagrees with one of your rules, yours wins, even when the built-in selector is more specific. That's
   how your title became `28px`, and how your button turned gold. Otherwise, a more specific built-in style could stop
   your change from working.
2. **Which selector is more specific?** An id beats a class, and a class beats a type. Both rules for the title's colour
   were yours, so this question chose the winner: `.title` beat `text`.
3. **Which rule comes last?** If both selectors are equally specific, the rule lower down in the file wins. It's like a
   decorator painting the same door twice: you only see the second colour. If both of these rules had used `text` as
   their selector, the title would have stayed light brown.

A *cascade* is a waterfall that drops from one ledge to the next. You can picture a disagreement falling the same way,
from one question to the next, until one question chooses the winner. **That's the *Cascading* in Cascading Style
Sheets.** Now you know what all three words mean.

When a rule loses, CrystalGUI only ignores the losing rule's value for the property they disagree about. That rule's
other properties still work, and you'll see an example in
[Lesson 8: Bring the quest panel to life](08-bring-the-quest-panel-to-life.md#1-make-the-button-react-to-the-mouse).

These three questions settle every disagreement in this quest panel. Some stylesheets need more questions than these.
[Use the cascade to fix CSS rules that disagree](../core/04-fix-conflicting-rules-with-the-cascade.md) explains all of
them.

---

## 2. Let the panel pass its colour down

The `text` rule colours **every** piece of text you make with `UIText` in your app. If you add more text outside the
quest panel later, that text will be light brown too. We want a text colour that's only for the quest panel. Luckily,
**a container can pass its text colour down to the elements inside it.**

Let's set the text colour on the panel instead. In `quest.css`, delete the whole `text` rule. Then add `color` as the
last line inside the `.panel` rule:

```css
.panel {
    width: 400px;
    padding: 20px;
    border: 2px solid #c9a15a;
    margin: auto;
    gap: 12px;
    background: #2b2118;
    color: #f4e9d8;
}
```

The panel has no text of its own, but `color` gives it a text colour to pass down to its children. `details` gets that
cream colour directly from the panel. `bottom` gets the colour from the panel too, then passes it to `words`. `words`
passes it on to *Reward* and *Emeralds*. This is called **inheriting**.

**You should see:** *Bring 5 bones to the pack.*, *Reward* and *Emeralds* turn cream, even though none of your rules
gives those three elements a colour now. The title stays gold, because the `.title` rule still gives it a colour. The
word *Accept* stays dark brown.

| Coloured by the `text` rule | Inherited from the panel |
|:---:|:---:|
| <img src="../../../images/css/introduction/07-make-your-rules-work-together/gold-title.webp" alt="Feed the wolves is bright gold, and the rest of the text on the panel is still light brown" width="380"> | <img src="../../../images/css/introduction/07-make-your-rules-work-together/cream-text.webp" alt="Bring 5 bones to the pack, Reward and Emeralds are cream. The title is still gold" width="380"> |

**If you don't:** if those three pieces of text are still light brown, make sure you deleted the whole `text` rule. That
rule gives them their own colour, so they don't inherit the panel's colour.

You've seen an element inherit a colour. Here's when that happens. **An element only inherits a colour when no rule
gives it a colour of its own.** The `.title` rule gives the title its own colour, so the title doesn't inherit the
panel's colour. Your `#accept` rule gives the button its own text colour too. The word *Accept* inherits its colour from
the button, so it's dark brown instead of cream.

Elements can only inherit some properties. They can inherit `color`, but not `padding` or `border`. If borders were
inherited, every element in your panel would have a gold line around it.

`font-size` might surprise you. Elements can inherit it, but the built-in styles already give every element its own
`font-size`. That means no element inherits the panel's. To change the size of some text, set `font-size` on the text
itself, as you did in the `.title` rule. That's enough about inheriting for now. [Use inheritance to pass styles from
a container to its contents](../core/05-pass-styles-down-with-inheritance.md) explains it in more detail.

---

## 3. Make the prize stand out

Inheriting made three pieces of text cream at once, but they don't all do the same job. *Reward* is only a label, so it
can be small and quiet. *Emeralds* is the prize, so let's make it green, like the emerald. The word *Accept* should be
bold, because pressing that button is the next thing players do.

Add the two new rules **between** the `.words` rule and the `#accept` rule. Then add `font-weight` as the last line in
`#accept`. **Don't save the file yet:**

```css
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
}
```

The panel still passes its cream colour down. **So why will *Emeralds* turn green instead?** The last step has
everything you need to explain it. When you have your answer, save the file.

**You should see:** *Emeralds* is green. *Reward* is smaller than *Emeralds*, and light brown. The word *Accept* has
thicker letters.

**If you don't:** compare the selectors with your map. `.reward-label` and `.item-name` both need a dot in front, and a
hyphen between their two words.

| Before you save | After you save |
|:---:|:---:|
| <img src="../../../images/css/introduction/07-make-your-rules-work-together/cream-text.webp" alt="Bring 5 bones to the pack, Reward and Emeralds are cream. The title is still gold" width="380"> | <img src="../../../images/css/introduction/07-make-your-rules-work-together/reward-words.webp" alt="Reward is small and light brown, Emeralds is green, and the word Accept is bold" width="380"> |

*Emeralds* is green because it has a colour of its own now, so it doesn't inherit the panel's cream. The same is true of
*Reward*. But the word *Accept* **did** inherit something: elements can inherit `font-weight`, so the button passed
`bold` down to the word, as it already did with its text colour.

---

## Try it yourself

1. Add this rule at the **very end** of `quest.css`, but don't save the file yet. **What colour will the Accept button's
   background be, and why?** Make your guess, then save:

```css
button {
    background: darkred;
}
```

2. Make *Reward* and *Emeralds* **both** bold by adding **one line** to a rule you already have. Don't make *Bring 5
   bones to the pack.* bold.

<details>
<summary>Answer</summary>

**1.** The button **stays gold**. `button` and `#accept` both choose it, and both rules are yours, so the first question
doesn't choose a winner. The second one does: `#accept` has an id, so it's more specific than the type `button`. The
question about which rule comes last is never asked, so it doesn't matter that the `button` rule is last.

**2.** Add `font-weight` to the `.words` rule:

```css
.words {
    flex-grow: 1;
    font-weight: bold;
}
```

*Reward* and *Emeralds* are inside `words`, so they both inherit `bold` from it. You could add the line to `.bottom`
instead, because `words` is inside `bottom` and passes `bold` on. If you added it to `.panel`, *Bring 5 bones to the
pack.* would be bold too.

**You should see:** the button stays gold after you add the `button` rule. After the second change, *Reward* and
*Emeralds* have thicker letters, but *Bring 5 bones to the pack.* looks the same.

**If you don't:** if the button turns red, check that the rule with the gold background is still called `#accept`, with
its hash. If *Reward* and *Emeralds* aren't bold, check that `font-weight: bold` is inside the `.words` rule.

Here's the panel after both parts. *Reward* and *Emeralds* are bold, and the button is still gold:

<img src="../../../images/css/introduction/07-make-your-rules-work-together/answer-bold-words.webp" alt="The quest panel. Reward and Emeralds are bold, the details above the strip aren't, and the Accept button is gold" width="380">

Now put everything back for the next lesson. Delete the `button` rule, and the `font-weight` line you added.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[07-make-your-rules-work-together](../../../examples/css/introduction/07-make-your-rules-work-together/).
If your quest panel looks different, compare your files with these. The mod's
[README](../../../examples/css/introduction/07-make-your-rules-work-together/README.md)
says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [quest.css](../../../examples/css/introduction/07-make-your-rules-work-together/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is your stylesheet | **changed** |
| [QuestPage.java](../../../examples/css/introduction/07-make-your-rules-work-together/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [WolfQuest.java](../../../examples/css/introduction/07-make-your-rules-work-together/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the app | the same |
| [WolfQuestPlugin.java](../../../examples/css/introduction/07-make-your-rules-work-together/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds the app to the launcher | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../examples/css/introduction/07-make-your-rules-work-together/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../examples/css/introduction/07-make-your-rules-work-together/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../examples/css/introduction/07-make-your-rules-work-together/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../examples/css/introduction/07-make-your-rules-work-together/build.gradle.kts),
[settings.gradle.kts](../../../examples/css/introduction/07-make-your-rules-work-together/settings.gradle.kts),
[gradle.properties](../../../examples/css/introduction/07-make-your-rules-work-together/gradle.properties),
[gradlew](../../../examples/css/introduction/07-make-your-rules-work-together/gradlew),
[gradlew.bat](../../../examples/css/introduction/07-make-your-rules-work-together/gradlew.bat),
[gradle-wrapper.jar](../../../examples/css/introduction/07-make-your-rules-work-together/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../examples/css/introduction/07-make-your-rules-work-together/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../examples/css/introduction/07-make-your-rules-work-together/.gitignore).

The *Try it yourself* answer is in its own
[quest.css](../../../examples/css/introduction/try-it-yourself/07-make-your-rules-work-together/src/main/resources/assets/wolfquest/ui/styles/quest.css),
outside the mod.

---

## You can now

- **work out which rule wins** when two disagree
- **explain the *Cascading* in Cascading Style Sheets**
- **work out when an element inherits** a colour from its container

---

## Next

Your panel looks great, but it never changes. In [Lesson 8: Bring the quest panel to life](08-bring-the-quest-panel-to-life.md),
you'll make it react when players point at it, press its button or use the keyboard.
