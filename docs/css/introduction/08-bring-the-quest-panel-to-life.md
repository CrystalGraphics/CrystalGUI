---
title: Bring the quest panel to life
description: Make your quest panel react to the mouse and the keyboard, and make a change smooth.
sidebar_position: 8
kind: lesson
---

# Bring the quest panel to life

Your panel has its own colours, layout and text, but **Accept** always looks the same. Players need to see when they're
pointing at it or pressing it. If they use the keyboard, they need to see when they've reached it too. You've already
met what you need for this: instructions that only count during a **state**, like the one about the porch light.

This is what **Accept** will look like when a player reaches it with the keyboard:

<!-- remake: python tools/studio/studio.py take css/introduction/08-bring-the-quest-panel-to-life -->

<img src="../../../images/css/introduction/08-bring-the-quest-panel-to-life/button-outline.webp" alt="The same row. A cream outline goes around the Accept button, with a small gap between them" width="520">

**Get ready to:**

- make the button react when players point at it or press it
- make a change smooth
- show when players reach the button with the keyboard
- make one element change when players point at another

---

## What you need

- **Your quest panel, with its gold title and green *Emeralds*,** open in its window. You can also start from [the last
  lesson's
  quest.css](../../../examples/css/introduction/07-make-your-rules-work-together/src/main/resources/assets/wolfquest/ui/styles/quest.css).
- **A mouse and a keyboard,** to try every change.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. In step 3, decide where the new
  rule goes before you add it. Save every other change straight away.

---

## 1. Make the button react to the mouse

Your panel looks good, but it doesn't react to players yet. Point at **Accept**, and its gold doesn't change. The
built-in styles *do* have another background colour for when you point at a button. But, as you saw in [the last
lesson](07-make-your-rules-work-together.md#1-find-out-which-rule-wins), your rules beat the built-in styles. Your
`#accept` rule beats **all** the built-in background colours for buttons, including that one.

So let's choose our own colour. Remember the porch light, which only stays on while it's dark? The lighter gold should
only show **while the mouse is over the button**. Put this rule at the very end of `quest.css`:

```css
#accept:hover {
    background: #f0c865;
}
```

There's a new part after the id, so let's read this one together: ***"Find the element with the id accept, but only
while the mouse is over it, and make its background a lighter gold."***

`:hover` is the state that means *while the mouse is over it*. A colon comes before the name of every state. `:hover` is
about the element chosen by `#accept`, so don't put a space between `#accept` and `:hover`.

While the mouse is over the button, the selectors `#accept` and `#accept:hover` both choose the button. You can work out
which rule wins. `#accept:hover` has an id **and** a state, so it's more specific, and its lighter gold wins. The two
rules only disagree about `background`, so the button still gets its size, border, corners, text colour and bold text
from the `#accept` rule.

**You should see:** the button turns a lighter gold while you point at it. When you stop pointing at it, the darker gold
comes back. Like the porch light, the button doesn't need another instruction to change back. The `#accept:hover` rule
stops counting, and your `#accept` rule is still there.

| Mouse away from the button | Mouse over the button |
|:---:|:---:|
| <img src="../../../images/css/introduction/08-bring-the-quest-panel-to-life/button-not-hovered.webp" alt="The bottom row, with a gold Accept button" width="380"> | <img src="../../../images/css/introduction/08-bring-the-quest-panel-to-life/button-hovered.webp" alt="The same row, with a lighter gold Accept button" width="380"> |

**If you don't:**

- **The log has a message with `Dropping the rule for '#accept` in it:** check the spelling of `hover`.
  CrystalGUI doesn't know the state you typed, so it ignores that rule. Your other rules still work.
- **There's no message like that:** check that there isn't a space in `#accept:hover`. With a space before `:hover`, the
  selector looks for elements *inside* the button that the mouse is over.

---

## 2. Make the change smooth

The gold changes all at once, like a light being switched on. Some lights have a dimmer, so they can get brighter or
darker little by little. Let's do the same with the button's gold.

A gradual change like that is called a **transition**. Add one as the last line in the `#accept` rule, not in
`#accept:hover`:

```css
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
```

The value has three parts, with a space between each part:

- `background` is the property that should change gradually.
- `0.2s` is how long the change takes. `s` is the unit for seconds, so this is a fifth of a second. Keep the `0` before
  the decimal point, because CrystalGUI can't use `.2s`.
- `ease-out` is how the speed changes along the way. It starts fast, then slows down, like a ball rolling to a stop.
  This part is called the **easing**.

To make the change easier to see, change `0.2s` to `1s` for now, and save. Point at **Accept**, and keep the
mouse there until the gold stops changing. **When you move the mouse away, will the gold change back gradually, or all
at once?** Make your guess, then move the mouse away.

**You should see:** the gold takes one second to get lighter, quickly at first, then more slowly. When you move the
mouse away, the gold takes one second to change back in the same way.

**If you don't:**

- **The gold still changes all at once:** check that `transition` is in the `#accept` rule, and that you spelled
  `background` correctly. CrystalGUI doesn't check that name, so the log won't mention a mistake in it.
- **The log says `Expected a duration like '200ms' or '0.3s'`:** check that the time comes straight after `background`,
  and that there's no space between its number and `s`.

In this clip, the mouse moves onto both **Accept** buttons at the same moment, stays there, then moves away. The top
button has no transition. The bottom one has yours, with `1s`:

<img src="../../../images/css/introduction/08-bring-the-quest-panel-to-life/button-transition.webp" alt="A clip of the bottom row, twice. Without a transition, the Accept button turns lighter gold as soon as the mouse reaches it, and changes back as soon as the mouse leaves. With transition: background 1s ease-out, it changes gradually both ways" width="380">

So why is it gradual in both directions? When a style changes, CrystalGUI uses the `transition` that the element has
**after** the change. The `#accept` rule chooses the button whether the mouse is over it or not, so the button always
has the transition. If you'd put it in `#accept:hover` instead, the button would lose it when the mouse left, and the
gold would change back all at once.

A button feels better when it reacts quickly, so change `1s` back to `0.2s`, and save. Point at the button again. The
change is quicker now, but it's still smooth. That's all we need to know about transitions for now. The
[transition entry](../reference/motion-and-transitions.md#transition) lists every kind of easing, and
[Use transitions to make style changes smooth](../styling/smooth-style-changes-with-transitions.md) has more about
using transitions.

---

## 3. Show when the button is pressed

When you press a real button, you can feel it move. Players can't feel **Accept** move, so let's make its gold darker
while they press it.

The state for that is `:active`. It starts when a player presses the element, and stops when they let go. Here's the new
rule, but **don't add it yet:**

```css
#accept:active {
    background: #b8862b;
}
```

To press **Accept** with the mouse, you have to point at it first. So when you press it, the button has **two states at
once**. `#accept:hover` says its background should be a lighter gold, and `#accept:active` says it should be a darker
gold. **If we want the darker gold, should the new rule go above `#accept:hover` or below it?** Use
[the three questions](07-make-your-rules-work-together.md#1-find-out-which-rule-wins) to decide.

Both rules are yours, so the first question doesn't choose a winner. Each selector has one id and one state, so neither
is more specific, and the second question doesn't either. That leaves the third question: the rule lower down in the
file wins. So add the new rule **below** `#accept:hover`, then save the file.

**You should see:** the gold gets darker while you hold the left mouse button down on **Accept**. If the mouse is still
over the button when you let go, the lighter gold comes back. Both changes are smooth, even though you didn't add
another transition. The one on `#accept` works whenever the button's background changes, whichever rule changes it.

| Mouse over the button | While you press the button |
|:---:|:---:|
| <img src="../../../images/css/introduction/08-bring-the-quest-panel-to-life/button-hovered.webp" alt="The bottom row, with a lighter gold Accept button" width="380"> | <img src="../../../images/css/introduction/08-bring-the-quest-panel-to-life/button-pressed.webp" alt="The same row, with a darker gold Accept button" width="380"> |

**If you don't:** check that `#accept:active` is below `#accept:hover` in `quest.css`. If it's above, the lighter gold
wins while you press the button.

---

## 4. Help players who use the keyboard

Some players use the keyboard instead of the mouse. They press **Tab** to move to a button, then **Space** or **Enter**
to press it. They aren't pointing at anything, so they need another way to see which button they've reached.

CrystalGUI already helps them. Click an empty part of the *Wolf quest* window, so that window gets your key presses.
Then press **Tab** until a line appears along the inside of **Accept**'s edges. The line comes from the built-in styles,
so it doesn't match your panel. Let's replace it with one that does. Add this rule at the end of `quest.css`:

```css
#accept:focus-visible {
    outline: 2px solid #f4e9d8;
    outline-offset: 2px;
}
```

The element that gets the player's key presses has **focus**, so once you reach **Accept** with **Tab**, it has focus.
`:focus-visible` is the state that means *it has focus, and the player needs to see that*. Clicking a button gives it
focus too, but it doesn't start this state, because you already know where you clicked.

An **outline** is a line around an element, like a border, but it doesn't take up any space. That's why nothing moves
when the outline appears. Its value has the same three parts as a border: how thick the line is, what kind it is and its
colour. `outline-offset` moves the outline away from the button's edges. With `2px`, there's a small gap between the
button and the outline. The built-in styles use `-2px`, which puts the outline inside the button.

**You should see:** a cream outline around **Accept**, with a small gap between them. If clicking the window made the
outline disappear, press **Tab** until it comes back. Now hold **Space** or **Enter**. The gold gets darker, because
holding either key starts the button's `:active` state too. Let go, and the gold changes back.

| The built-in outline | Your outline |
|:---:|:---:|
| <img src="../../../images/css/introduction/08-bring-the-quest-panel-to-life/button-built-in-outline.webp" alt="The bottom row, with a line inside the edges of the Accept button" width="380"> | <img src="../../../images/css/introduction/08-bring-the-quest-panel-to-life/button-outline.webp" alt="The same row. A cream outline goes around the Accept button, with a small gap between them" width="380"> |

**If you don't:**

- **Pressing Tab doesn't show any line:** click an empty part of the *Wolf quest* window again, then keep pressing
  **Tab**.
- **You still see the built-in line:** check the spelling of `:focus-visible`, including its hyphen. If it's wrong, the
  log has a message with `Dropping the rule for '#accept` in it.

---

## 5. Point at one element, change another

So far, the element with the state has always been the one that changes. They can be different elements too. Let's make
the emerald's frame light up when a player points **anywhere on the dark strip**, so the reward stands out.

Add one more rule at the end of `quest.css`:

```css
.bottom:hover .item {
    border: 1px solid #ffe08a;
    background: #5a4430;
}
```

This selector has two halves, with a space between them. `.bottom:hover` chooses the element with the **state**, and
`.item` chooses the element that **changes**. The space means *inside*. So the rule says ***"While the mouse is over an
element with the class bottom, find every element inside it with the class item. Give each one a light gold border, and
a lighter brown background."***

Check the spaces carefully. There's no space before `:hover`, because the strip is the element with the state. There's a
space before `.item`, because the emerald is inside the strip. In `QuestPage.java`, `bottom.append(item, words, accept)`
put it there. [Use selectors to choose which elements your CSS changes](../core/02-choose-elements-with-selectors.md)
shows more ways to combine selectors.

When the mouse is over an element, it's also over every container that the element is inside. So the frame lights up
even when you point at *Reward*, *Emeralds* or the **Accept** button, because they're all inside the strip.

**You should see:** the emerald's frame gets brighter, and the brown inside it gets lighter, while you point anywhere on
the strip. Both change all at once. Only the button has a `transition`, and elements don't inherit it.

| Mouse away from the strip | Mouse over the strip |
|:---:|:---:|
| <img src="../../../images/css/introduction/08-bring-the-quest-panel-to-life/strip-not-hovered.webp" alt="The bottom row, with a gold frame around the emerald" width="380"> | <img src="../../../images/css/introduction/08-bring-the-quest-panel-to-life/strip-hovered.webp" alt="The same row. The emerald's frame is brighter, and the brown inside it is lighter" width="380"> |

**If you don't:** check the spaces in `.bottom:hover .item`. There has to be one before `.item`, but not before
`:hover`.

You can add a state to any type, class or id, such as `slider:hover` or `.title:hover`. Here are the three states you've
used, and two more:

| State | When an element has it |
|---|---|
| `:hover` | the mouse is over the element, or over an element inside it |
| `:active` | a player is pressing the element, with the mouse, **Space** or **Enter** |
| `:focus-visible` | the element has focus, and the player needs to see that. A button has this state when players reach it with **Tab**, and a text box has it whenever it has focus |
| `:checked` | the element is turned on, like a switch, or ticked, like a checkbox |
| `:disabled` | players can't use the element at the moment |

Your panel doesn't need the last two, but here's how they look with the built-in styles. Your own rules can change
that, in the same way that `#accept:hover` changed the button:

| Selector | Without the state | With the state |
|---|:---:|:---:|
| `switch:checked` | ![A switch that's turned off, with its round handle on the left](../../../images/css/introduction/02-put-the-quest-panel-on-the-screen/switch.webp) | ![The same switch turned on, with its round handle on the right](../../../images/css/introduction/08-bring-the-quest-panel-to-life/switch-on.webp) |
| `button:disabled` | ![A dark grey button that says Accept](../../../images/css/introduction/02-put-the-quest-panel-on-the-screen/button.webp) | ![The same button while players can't use it](../../../images/css/introduction/08-bring-the-quest-panel-to-life/button-disabled.webp) |

It's the same as the house. **Java decides when a button is disabled**, with a line such as `accept.setEnabled(false)`.
**CSS decides how a disabled button looks.** [Use states to style elements when they're hovered, pressed or
disabled](../core/06-style-hovered-pressed-and-disabled-states.md) covers all the states.

Point at your panel, press its button, and try it with the keyboard. It reacts every time, and you didn't change any
Java.

---

## Try it yourself

While the mouse is anywhere over the panel, make *Feed the wolves* a lighter gold, `#fff0a8`. Make the change smooth
**in both directions**, and make it take `0.3s`.

**Which rule needs the `transition`?** Decide before you write your CSS.

<details>
<summary>Answer</summary>

Add the `transition` as the last line in the `.title` rule:

```css
.title {
    color: #ffd257;
    font-size: 28px;
    font-weight: bold;
    transition: color 0.3s ease-out;
}
```

Then put this rule at the end of `quest.css`:

```css
.panel:hover .title {
    color: #fff0a8;
}
```

- **The state is on the panel, but the title is what changes.** `.panel:hover .title` means *every element with the
  class `title`, inside the panel while the mouse is over it*. It's more specific than `.title`, so the lighter gold
  wins.
- **The `transition` is in `.title`,** so the title has it whether the mouse is over the panel or not. If it were only
  in `.panel:hover .title`, the title would lose it when the mouse left, and would change back all at once.

**You should see:** when the mouse moves onto any part of the panel, the title gradually gets lighter. When the mouse
leaves the panel, the title gradually changes back.

**If you don't:** if the title never changes, check the spaces in `.panel:hover .title`. There has to be one before
`.title`, but not before `:hover`. If it only changes smoothly one way, check that the `transition` is in the `.title`
rule.

In this clip, the mouse moves onto the panel, stays there, then moves away:

<img src="../../../images/css/introduction/08-bring-the-quest-panel-to-life/answer-title.webp" alt="A clip of the quest panel. When the mouse moves onto the panel, Feed the wolves gradually turns a lighter gold. When the mouse moves away, it gradually changes back" width="380">

The next lesson starts without this change, so delete the `.panel:hover .title` rule, and the `transition` line in
`.title`.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[08-bring-the-quest-panel-to-life](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/).
If your quest panel looks different, compare your files with these. The mod's
[README](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/README.md)
says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [quest.css](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is your stylesheet | **changed** |
| [QuestPage.java](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [WolfQuest.java](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the app | the same |
| [WolfQuestPlugin.java](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds the app to the launcher | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/build.gradle.kts),
[settings.gradle.kts](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/settings.gradle.kts),
[gradle.properties](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/gradle.properties),
[gradlew](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/gradlew),
[gradlew.bat](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/gradlew.bat),
[gradle-wrapper.jar](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../examples/css/introduction/08-bring-the-quest-panel-to-life/.gitignore).

The *Try it yourself* answer is in its own
[quest.css](../../../examples/css/introduction/try-it-yourself/08-bring-the-quest-panel-to-life/src/main/resources/assets/wolfquest/ui/styles/quest.css),
outside the mod.

---

## You can now

- **make an element react** when players point at it, press it or reach it with the keyboard
- **make a change smooth**, in both directions
- **change one element** when players point at another

---

## Next

Only one detail is left. In [Lesson 9: Finish the quest panel, then make it yours](09-finish-the-quest-panel.md), you'll round the
panel's corners, and learn what to check when a change doesn't show up. Then you can turn the same panel into three new
designs, by yourself.
