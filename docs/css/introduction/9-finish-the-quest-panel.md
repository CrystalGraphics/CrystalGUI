---
title: Finish the quest panel, then make it yours
description: Round your quest panel's corners, find out why a change hasn't shown up, then make three new designs.
sidebar_position: 9
kind: lesson
---

# Finish the quest panel, then make it yours

Your panel looks good and reacts to players, and it only needs one more change. So far, you've been given every rule.
**After this last change, it's your turn:** you'll get pictures of three new designs, and work out the CSS yourself.

This is your finished panel:

<!-- remake: python tools/studio/studio.py take css/introduction/9-finish-the-quest-panel -->

<img src="../img/introduction/1-introduction-to-css/after-css.webp" alt="The finished quest panel in the middle of the window. It has a bold gold title, a dark strip with a framed emerald marked 10, Reward above Emeralds, and a gold Accept button" width="520">

**Get ready to:**

- round the panel's corners
- find out why a CSS change hasn't shown up
- turn the same panel into a new design, without being given the rules

## What you need

- **Your quest panel, which now reacts to players.** If yours doesn't, compare it with [the last lesson's
  `quest.css`](../../../examples/css-introduction/8-bring-the-quest-panel-to-life/src/main/resources/assets/wolfquest/ui/styles/quest.css).
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor, with the *Wolf quest* window open
  in the game. Save after each change.
- **The game's log,** where you can see whether CrystalGUI has read your changes.

## 1. Round the panel, and learn what to check

The strip, the emerald's frame and the button all have round corners, so the panel's sharp corners look out of place.
This last step fixes them. It also shows you what to check when a CSS change doesn't show up, so you'll know what to do
when you make your own panel.

You met `border-radius` when you [framed the reward](6-arrange-elements-in-rows-and-columns.md#4-frame-the-reward). Add
it to `.panel`, between `border` and `margin`:

```css
.panel {
    width: 400px;
    padding: 20px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    margin: auto;
    gap: 12px;
    background: #2b2118;
    color: #f4e9d8;
}
```

The panel is the biggest rectangle, so we've given it the biggest number, `14px`. That makes its corners the roundest.

**You should see:** round corners on both the panel's gold border and its brown background. There's also a new
`CrystalGUI hot reload: wolfquest:ui/styles/quest.css` message in the game's log. It means CrystalGUI has read
`quest.css` again.

| Square corners | `border-radius: 14px` |
|:---:|:---:|
| <img src="../img/introduction/7-make-your-rules-work-together/reward-words.webp" alt="Reward is small and light brown, Emeralds is green, and the word Accept is bold" width="380"> | <img src="../img/introduction/1-introduction-to-css/after-css.webp" alt="The finished quest panel in the middle of the window. It has a bold gold title, a dark strip with a framed emerald marked 10, Reward above Emeralds, and a gold Accept button" width="380"> |

**If you don't:** work through these checks, from top to bottom, until you find the problem. They work for any CSS
change that doesn't show up, so come back to this table whenever you need it:

| Check | What to look for |
|---|---|
| **1. Did CrystalGUI read the stylesheet?** | Save the stylesheet, then look for a new `CrystalGUI hot reload: wolfquest:ui/styles/quest.css` message in the log. For a different stylesheet, the message shows that file instead. If there's no new message, check that you saved the right file. If you did, restart the game. |
| **2. Is the property's name right?** | If you type `boarder-radius` by mistake, the log says `Unknown style property 'boarder-radius' — skipping declaration`. Property names use lowercase letters, with a hyphen between each word. |
| **3. Can CrystalGUI use the value?** | If it can't, look for a log message that starts with `Stylesheet declaration` and ends with `failed to parse — skipping`. The message shows the property and its value. If you set all four sides with one property, such as `padding`, the message can name only one side, such as `padding-top`. Check for a missing unit, such as `px`. Some properties have a different message, such as one that starts with `Unparseable 'border' value`. |
| **4. Does the rule choose the right element?** | Check for the dot before a class, the hash before an id, or the colon before a state. The class or id has to match the Java exactly, including capital letters. If it doesn't match any elements, the log won't mention it, because that isn't an error. If you misspell a state, a log message starts with `Dropping the rule for`. |
| **5. Does another rule win?** | Look for another rule that changes the same property on the same element. Then use [the three questions](7-make-your-rules-work-together.md#1-find-out-which-rule-wins). |
| **6. Are the curly brackets and semicolons right?** | Each rule needs one `{` and one `}`, and each value needs a semicolon after it. |

For other problems, try [When styles go wrong](../styling/when-it-goes-wrong.md).

Your quest panel is finished! The Java is the same as when you copied it. Every change since then came from your CSS.

## Try it yourself

At the start of these lessons, we said that when you change the CSS, the same house can look completely different. Now
you can do that yourself. Here's your quest panel in three new designs:

| Frozen | Royal | Nether |
|:---:|:---:|:---:|
| <img src="../img/introduction/9-finish-the-quest-panel/design-frozen.webp" alt="The quest panel in pale blue, with a thin blue line around the outside" width="250"> | <img src="../img/introduction/9-finish-the-quest-panel/design-royal.webp" alt="The quest panel in purple and gold, with the title and details in the middle" width="250"> | <img src="../img/introduction/9-finish-the-quest-panel/design-nether.webp" alt="A narrow, dark red quest panel, with everything in one column" width="250"> |
| New colours, sizes and shapes | The title and details move to the middle | Almost everything moves |

**It's still the same house.** Each design uses the Java you already have and your finished `quest.css`, with new rules
at the end. This time, you don't get those rules. You get pictures, goals and colours, and **you work out the CSS
yourself**. Everything you need was in these lessons.

Each design is harder than the one before. You can make one, two or all three.

### How the challenge works

Keep the rules you already have. At the very end of `quest.css`, add a comment with the name of the design, such as
`/* Frozen */`. All your new rules go below that comment.

Your new rules can use selectors you've already used. None of the designs needs this rule, but imagine adding it at the
end:

```css
.panel {
    border-radius: 0;
}
```

There'd be two `.panel` rules, and they'd disagree about `border-radius`. They're equally specific, so the lower one
would win, and the panel would have square corners. **But that's all they'd disagree about.** The panel would still get
its width, padding and everything else from the first rule. So in your new rules, **you only write the properties you
want to add or change**.

These goals are the same for every design:

- **Accept** gets lighter while you point at it, and darker while you press it. Both changes are smooth.
- When you reach **Accept** with **Tab**, there's a line around it, with a small gap between the line and the button.
- When you point anywhere on the strip, the emerald's frame lights up. **Accept** is inside the strip, so the frame
  lights up when you point at the button too.
- *Emeralds* stays the same green.

Here's how to work on a design:

- **Start with one goal, and save after each change**, so you can see what that change did.
- **Choose sizes that look right to you.** They don't have to be exactly the same as in the pictures, and your rules
  don't have to be the same as the answer's. If your panel meets the goals, you've done it.
- **If you get stuck, open the hint that matches your problem.** The first four hints are for every design, and each
  design has its own hints too. They tell you which steps can help, without showing you the CSS. The answers are hidden
  as well. If you use one, put its rules below your comment, in place of your own.
- **Before you start another design, delete the comment and all the rules below it, then save.** That brings back your
  finished panel, so the two designs don't get mixed together. If you want to keep the first design, copy its rules
  somewhere else before you delete them.

### Hints for every design

<details>
<summary>Hint: Accept gets lighter when I point at it, but it doesn't turn the right colour when I press it</summary>

Does your design have its own rule for pressing **Accept**? If it does,
[Show when the button is pressed](8-bring-the-quest-panel-to-life.md#3-show-when-the-button-is-pressed) explains
where in the file that rule has to go.

If it doesn't, the old `#accept:active` rule from the last lesson is still the only rule for pressing the button. When
you press **Accept** with the mouse, that old rule and your new `#accept:hover` rule both count. Use [the three
questions](7-make-your-rules-work-together.md#1-find-out-which-rule-wins) to work out which one wins. When you hold
**Space** or **Enter** instead, and the mouse isn't over the button, your `#accept:hover` rule doesn't count. That's why
you see the old dark gold.

</details>

<details>
<summary>Hint: the emerald's frame goes back to its old colours when I point at the strip</summary>

The rule from
[Point at one element, change another](8-bring-the-quest-panel-to-life.md#5-point-at-one-element-change-another)
is still there, and it disagrees with your new `.item` rule. Your rule is lower down, but that's
only the **third** of [the three questions](7-make-your-rules-work-together.md#1-find-out-which-rule-wins).
Ask the second question first. Which selector could you use for the new colours,
so that your rule isn't less specific than the old one?

</details>

<details>
<summary>Hint: the emerald changes size when I point at the strip</summary>

When you [framed the reward](6-arrange-elements-in-rows-and-columns.md#4-frame-the-reward), the frame's
border and padding left less space for the emerald. Look at the rule for the frame and the rule
that lights it up. Is the border the same thickness in both?

</details>

<details>
<summary>Hint: I don't know how to make the emerald's frame a circle</summary>

You made the frame's corners round when you [framed the
reward](6-arrange-elements-in-rows-and-columns.md#4-frame-the-reward). A bigger number makes them rounder, so keep
trying bigger numbers until the frame has no straight sides left. How does the first number that works compare with the
frame's width?

You can make the left and right ends of a wide element round in the same way. This time, compare the number with the
element's **height**.

</details>

### Frozen

Let's turn the wood to ice. The elements stay in the same order, but they get new colours, sizes and shapes.

<img src="../img/introduction/9-finish-the-quest-panel/design-frozen.webp" alt="The Frozen design. The panel is pale blue, with very round corners, a thick, almost white border and a thin blue line around the outside. The strip is even paler, with round ends. It holds the emerald in a dark blue circle, and a blue Accept button with round ends" width="520">

**Your goals:**

- The panel is pale blue, with much rounder corners and a thicker, almost white border.
- A thin blue line goes all the way around the outside of the panel. There's a small gap between the line and the
  panel's border, and you can see the window's background in that gap.
- The title is dark blue, and *Bring 5 bones to the pack.* is a little smaller than before.
- The strip is even paler than the panel, and its left and right ends are round.
- The emerald is in a dark blue circle.
- **Accept** is blue with white text. Its left and right ends are round too.

| Pointing at Accept | Pressing Accept | After reaching Accept with Tab |
|:---:|:---:|:---:|
| <img src="../img/introduction/9-finish-the-quest-panel/design-frozen-hovered.webp" alt="The strip with a lighter blue Accept button. The emerald's circle is a lighter blue too, and its border is almost white" width="250"> | <img src="../img/introduction/9-finish-the-quest-panel/design-frozen-pressed.webp" alt="The strip with a darker blue Accept button. The emerald's circle is still lit up" width="250"> | <img src="../img/introduction/9-finish-the-quest-panel/design-frozen-focused.webp" alt="The strip with a dark blue line around the Accept button, and a small gap between them" width="250"> |

You can't read a hex colour from a picture, so here are your pots of paint:

| What to paint | Its usual colours | Its colours during a state |
|---|---|---|
| The panel | `#c9e7f5`, with a `#f6fcff` border | |
| The line around the panel | `#69c3ea` | |
| The title | `#0d4668` | |
| *Bring 5 bones to the pack.* | `#2f6685` | |
| *Reward* | `#4a7f9b` | |
| The strip | `#eaf7fd`, with a `#f6fcff` border | |
| The emerald's circle | `#0d4668`, with a `#69c3ea` border | while you point at the strip, `#1a6a98`, with a `#f6fcff` border |
| **Accept** | `#1a7fb4`, with a border in the same colour and `#ffffff` text | while you point at it, `#36a3da`. While you press it, `#12668f`. When you reach it with **Tab**, the line around it is `#0d4668` |

<details>
<summary>Hint: there's no gap between the panel and the blue line</summary>

A border can't have a gap like that, because it goes right around the padding. When you [helped players who use the
keyboard](8-bring-the-quest-panel-to-life.md#4-help-players-who-use-the-keyboard), you drew a different kind of line
around **Accept**, with a gap. That line only showed during a state. Which part of the rule's selector said so? Could
you use the same kind of line in a rule for the panel, without that part?

</details>

<details>
<summary>The Frozen answer</summary>

Put these rules below your `/* Frozen */` comment:

```css
.title {
    color: #0d4668;
}

.panel {
    width: 404px;
    padding: 24px;
    border: 4px solid #f6fcff;
    border-radius: 26px;
    gap: 10px;
    background: #c9e7f5;
    color: #2f6685;
    outline: 2px solid #69c3ea;
    outline-offset: 3px;
}

.details {
    font-size: 18px;
}

.bottom {
    padding: 6px;
    border: 1px solid #f6fcff;
    border-radius: 30px;
    background: #eaf7fd;
}

.item {
    padding: 8px;
    border: 2px solid #69c3ea;
    border-radius: 24px;
    background: #0d4668;
}

.reward-label {
    color: #4a7f9b;
}

#accept {
    width: 104px;
    border: 1px solid #1a7fb4;
    border-radius: 20px;
    background: #1a7fb4;
    color: #ffffff;
}

#accept:hover {
    background: #36a3da;
}

#accept:active {
    background: #12668f;
}

#accept:focus-visible {
    outline: 2px solid #0d4668;
}

.bottom:hover .item {
    border: 2px solid #f6fcff;
    background: #1a6a98;
}
```

- **The line around the panel is an outline.** There's no state in the selector `.panel`, so the outline is always
  there. `outline-offset: 3px` makes the gap.
- **The circle's `border-radius` is half its width.** The frame is still `48px` wide and tall, so with `24px` the curves
  of its corners meet, and it has no straight sides. The same works for ends. **Accept** is still `40px` tall, so it
  needs `20px`. For the strip, `30px` is about half its height.
- **The details inherit their colour from the panel,** as they did when you [passed the panel's colour
  down](7-make-your-rules-work-together.md#2-let-the-panel-pass-its-colour-down). You could put that colour in the
  `.details` rule instead.
- **`#accept:active` is below `#accept:hover`.** They're equally specific, so the lower one wins while you press the
  button with the mouse, as it did when you [showed when the button is
  pressed](8-bring-the-quest-panel-to-life.md#3-show-when-the-button-is-pressed). Without a new `#accept:active` rule,
  your new `#accept:hover` rule would win.
- **`.bottom:hover .item` is more specific than `.item`.** Without a new `.bottom:hover .item` rule, the old one would
  bring back the gold border and the brown background while you point at the strip. Both of the new borders are `2px`,
  so the emerald doesn't change size.
- **The gap between Accept and its line is still the `2px` from the last lesson,** because no other rule changes it.
  **Accept** still changes smoothly too, because its `transition` is still there.

**You should see:** the Frozen design from the pictures. Point at **Accept**, and both the button and the emerald's
circle get lighter. Press the button, and it gets darker. Now point at *Emeralds*. Only the circle is lit up this time,
because the mouse is over the strip, but not the button. Move the mouse away, then press **Tab** until the dark blue
line appears around **Accept**.

**If you don't:** check whether any of your own Frozen rules are still in `quest.css`, above or below the answer. They
can still change the panel, so delete them.

</details>

### Royal

A royal quest needs purple and gold, with an extra gold line like the ones on fancy certificates. This time, you'll also
move the title and the details to the middle. Watch what that does to the strip.

<img src="../img/introduction/9-finish-the-quest-panel/design-royal.webp" alt="The Royal design. The panel is deep purple, with a gold border and a thinner gold line inside it. The gold title and the pale details are in the middle. Below them, a wide strip holds the emerald in a purple circle with a gold border, and a small gold Accept button" width="520">

**Your goals:**

- The panel is deep purple, with almost square corners and a slightly thicker gold border.
- A thinner gold line goes all the way around the **inside** of the panel's border, with a gap between them.
- The title is gold and a little bigger than before. *Bring 5 bones to the pack.* is a little smaller. Both are halfway
  across the panel.
- The strip is very dark purple, with a thin gold border and almost square corners. It still fills the width inside the
  panel's padding.
- The emerald is in a purple circle with a gold border. The circle is a little bigger than the old frame.
- **Accept** is gold with dark purple text. It's a little smaller than before, with almost square corners.

| Pointing at Accept | Pressing Accept | After reaching Accept with Tab |
|:---:|:---:|:---:|
| <img src="../img/introduction/9-finish-the-quest-panel/design-royal-hovered.webp" alt="The strip with a lighter gold Accept button. The emerald's circle is a lighter purple, with a pale gold border" width="250"> | <img src="../img/introduction/9-finish-the-quest-panel/design-royal-pressed.webp" alt="The strip with a darker gold Accept button. The emerald's circle is still lit up" width="250"> | <img src="../img/introduction/9-finish-the-quest-panel/design-royal-focused.webp" alt="The strip with a thin, pale gold line around the Accept button, and a small gap between them" width="250"> |

Royal needs these colours:

| What to paint | Its usual colours | Its colours during a state |
|---|---|---|
| The panel | `#21103f`, with a `#cfa54a` border | |
| The line inside the border | `#cfa54a` | |
| The title | `#f3d27a` | |
| *Bring 5 bones to the pack.* | `#e9dcc0` | |
| *Reward* | `#b59a62` | |
| The strip | `#150927`, with a `#a8843d` border | |
| The emerald's circle | `#3d2470`, with a `#cfa54a` border | while you point at the strip, `#573894`, with a `#fff0bd` border |
| **Accept** | `#d8ae4f`, with a `#fff0bd` border and `#24113f` text | while you point at it, `#f3d27a`. While you press it, `#a9832f`. When you reach it with **Tab**, the line around it is `#fff0bd` |

<details>
<summary>Hint: I don't know how to put the title and the details in the middle</summary>

Start with [the map](2-put-the-quest-panel-on-the-screen.md#1-copy-the-files-and-open-the-window). Which container are
the title and the details directly inside? That container arranges its children in a column. When you [tidied up the
row](6-arrange-elements-in-rows-and-columns.md#3-tidy-up-the-row), you used a property that works **across** a row, from
top to bottom. That step also says which direction *across* is in a column.

</details>

<details>
<summary>Hint: the title and the details are in the middle, but the strip is narrower</summary>

When a container puts its children in the middle like this, a child without a `width` is only as wide as it needs to be.
[Give elements their own sizes](4-choose-colours-and-sizes.md#3-give-elements-their-own-sizes) has a percentage
that makes an element **half** as wide as the space inside its container. Which percentage would
make the strip fill that space?

</details>

<details>
<summary>Hint: the extra gold line is outside the panel</summary>

When you [helped players who use the keyboard](8-bring-the-quest-panel-to-life.md#4-help-players-who-use-the-keyboard),
the built-in styles drew a line inside **Accept**, and you moved your own line outside it. Compare the two
`outline-offset` values. What's different about the built-in one?

</details>

<details>
<summary>The Royal answer</summary>

Put these rules below your `/* Royal */` comment:

```css
.title {
    color: #f3d27a;
    font-size: 30px;
}

.panel {
    width: 416px;
    padding: 28px;
    border: 3px solid #cfa54a;
    border-radius: 4px;
    gap: 14px;
    align-items: center;
    background: #21103f;
    color: #e9dcc0;
    outline: 1px solid #cfa54a;
    outline-offset: -12px;
}

.details {
    font-size: 18px;
}

.bottom {
    width: 100%;
    gap: 14px;
    padding: 12px;
    border: 1px solid #a8843d;
    border-radius: 2px;
    background: #150927;
}

.item {
    width: 52px;
    height: 52px;
    padding: 8px;
    border: 2px solid #cfa54a;
    border-radius: 26px;
    background: #3d2470;
}

.reward-label {
    color: #b59a62;
}

#accept {
    width: 92px;
    height: 34px;
    border: 1px solid #fff0bd;
    border-radius: 2px;
    background: #d8ae4f;
    color: #24113f;
}

#accept:hover {
    background: #f3d27a;
}

#accept:active {
    background: #a9832f;
}

#accept:focus-visible {
    outline: 1px solid #fff0bd;
}

.bottom:hover .item {
    border: 2px solid #fff0bd;
    background: #573894;
}
```

- **`align-items: center` puts the panel's children in the middle.** The panel is a column, so *across* means left to
  right. Its children are the title, the details and the strip.
- **`width: 100%` makes the strip wide again.** Without it, the strip would only be as wide as it needs to be for the
  emerald, the words and **Accept**, with the gaps, padding and border. With it, the strip fills the width inside the
  panel's padding. `words` grows to fill the empty space, so **Accept** goes back to the strip's right side.
- **A negative `outline-offset` moves the outline inwards.** `-12px` moves it far enough in to leave a gap between it
  and the border. An outline doesn't take up any space, so nothing else moves.
- **The circle is `52px` wide and tall, and its `border-radius` is half of that.** Its border is `2px` thick in both the
  `.item` rule and the `.bottom:hover .item` rule, so the emerald stays the same size when the circle lights up.
- **Each state still needs its own colours.** `#accept:active` goes below `#accept:hover`, so it wins while you press
  **Accept** with the mouse. The new `.bottom:hover .item` rule replaces the old one, which would turn the inside of the
  circle brown while you point at the strip.

**You should see:** a purple and gold panel with a second gold line inside its border. The title and the details are in
the middle, and the strip fills the width inside the panel's padding. Hold the left mouse button down on **Accept**, and
its gold gets darker. Let go with the mouse still over it, and the gold smoothly gets lighter. When you reach **Accept**
with **Tab**, there's a thin, pale gold line around it.

**If you don't:** if you can still see part of another design, delete that design's rules from `quest.css`. If the strip
is still narrow, check that `width: 100%` is in this `.bottom` rule.

</details>

### Nether

This is the biggest change of the three. You'll arrange the elements in one column, from the title down to **Accept**.
The strip seems to vanish too, but **it's still there. Point at the strip, and the emerald's frame still lights up.**

<img src="../img/introduction/9-finish-the-quest-panel/design-nether.webp" alt="The Nether design. The narrow panel is very dark red, with a dark orange border. In the middle, from top to bottom, are the light orange title, the details, the emerald in a circle with an orange border, Reward, Emeralds and a wide orange Accept button. You can't see the strip" width="520">

**Your goals:**

- The panel is very dark red, with a dark orange border. It's much narrower than before.
- The title and *Bring 5 bones to the pack.* are both smaller than before.
- From top to bottom, the order is the title, the details, the emerald, *Reward*, *Emeralds*, then **Accept**. Each of
  them is halfway across the panel.
- You can't see the strip. When you point at the space beside the emerald, the emerald's circle still lights up.
- The emerald's circle is very dark red, with an orange border. It's a little bigger than the old frame.
- **Accept** is orange with almost white text. It's nearly as wide as the space inside the panel's padding.

| Pointing at Accept | Pressing Accept | After reaching Accept with Tab |
|:---:|:---:|:---:|
| <img src="../img/introduction/9-finish-the-quest-panel/design-nether-hovered.webp" alt="The emerald, the words and the Accept button. The button is a lighter orange. The emerald's circle is a lighter red, with a light orange border" width="250"> | <img src="../img/introduction/9-finish-the-quest-panel/design-nether-pressed.webp" alt="The same part of the panel with a darker orange Accept button. The emerald's circle is still lit up" width="250"> | <img src="../img/introduction/9-finish-the-quest-panel/design-nether-focused.webp" alt="The same part of the panel with a light orange line around the Accept button, and a small gap between them" width="250"> |

There's no colour for the strip this time. Working out how to hide it is part of the challenge:

| What to paint | Its usual colours | Its colours during a state |
|---|---|---|
| The panel | `#1f0c0b`, with a `#8f3518` border | |
| The title | `#ffb066` | |
| *Bring 5 bones to the pack.* | `#d8b5a3` | |
| *Reward* | `#a8745f` | |
| The emerald's circle | `#3a1410`, with a `#e0672f` border | while you point at the strip, `#572016`, with a `#ffb066` border |
| **Accept** | `#c74a1c`, with a `#f2925a` border and `#fff3e6` text | while you point at it, `#e0622c`. While you press it, `#9c3712`. When you reach it with **Tab**, the line around it is `#ffb066` |

**The first two hints for Royal can help with this design too.**

<details>
<summary>Hint: the emerald, the words and Accept are still side by side</summary>

Look at [the map](2-put-the-quest-panel-on-the-screen.md#1-copy-the-files-and-open-the-window). Which container are all
three directly inside? When you [put the reward beside the
button](6-arrange-elements-in-rows-and-columns.md#2-put-the-reward-beside-the-button), you chose the direction that it
arranges its children in. That step also says what the other direction is called.

</details>

<details>
<summary>Hint: Accept doesn't fill the strip, or the strip and Accept are both narrow</summary>

[Give elements their own sizes](4-choose-colours-and-sizes.md#3-give-elements-their-own-sizes) shows how to use a
percentage for an element's width. It's a percentage of the space inside the element's
**container**. **Accept** is inside the strip, so if the strip is narrow, **Accept** is narrow too, even when it fills
the strip. Which container does the strip need to fill?

</details>

<details>
<summary>Hint: Reward isn't above the middle of Emeralds</summary>

Look at [the map](2-put-the-quest-panel-on-the-screen.md#1-copy-the-files-and-open-the-window). *Reward* and *Emeralds*
aren't directly inside the strip. They're inside another container, and it arranges them itself. Which container needs
to put its own children in the middle?

</details>

<details>
<summary>Hint: I can't hide the strip without changing the Java</summary>

The strip has a background and a border. Before you [drew its
border](5-make-room-around-elements.md#2-draw-a-gold-border), the dark brown panel was hard to see on the dark window.
Which colours would make the strip **impossible** to see on the panel?

</details>

<details>
<summary>The Nether answer</summary>

Put these rules below your `/* Nether */` comment:

```css
.title {
    color: #ffb066;
    font-size: 26px;
}

.panel {
    width: 284px;
    padding: 18px;
    border: 2px solid #8f3518;
    border-radius: 12px;
    gap: 6px;
    align-items: center;
    background: #1f0c0b;
    color: #d8b5a3;
}

.details {
    font-size: 17px;
}

.bottom {
    flex-direction: column;
    width: 100%;
    padding: 5px;
    gap: 10px;
    border: 1px solid #1f0c0b;
    background: #1f0c0b;
}

.item {
    width: 58px;
    height: 58px;
    padding: 11px;
    border: 2px solid #e0672f;
    border-radius: 29px;
    background: #3a1410;
}

.words {
    align-items: center;
}

.reward-label {
    color: #a8745f;
}

#accept {
    width: 100%;
    height: 36px;
    border: 1px solid #f2925a;
    background: #c74a1c;
    color: #fff3e6;
}

#accept:hover {
    background: #e0622c;
}

#accept:active {
    background: #9c3712;
}

#accept:focus-visible {
    outline: 2px solid #ffb066;
}

.bottom:hover .item {
    border: 2px solid #ffb066;
    background: #572016;
}
```

- **`flex-direction: column` puts the emerald, the words and Accept one below another.** They're all children of
  `.bottom`, which used to arrange them in a row.
- **Three containers each put their own children in the middle.** `.panel` and `.words` need `align-items: center`.
  `.bottom` has had it since you [tidied up the row](6-arrange-elements-in-rows-and-columns.md#3-tidy-up-the-row). Now
  that `.bottom` uses a column, *across* means left to right there too.
- **Two elements need `width: 100%`.** The strip fills the width inside the panel's padding. Then **Accept** fills the
  width inside the strip's padding. If only **Accept** had it, the strip would still be narrow, and so would the button.
- **The strip's background and border are the same colour as the panel,** so you can't see them. The strip is still
  there, so the `.bottom:hover .item` rule still works.
- **The circle is `58px` wide and tall, and its `border-radius` is `29px`,** which is half of that. Its border is `2px`
  both normally and while it's lit up, so the emerald doesn't change size.
- **The new rules for the states replace the old golds and browns.** `#accept:active` is below `#accept:hover`, so it
  wins while you press **Accept** with the mouse.

**You should see:** a narrow, dark red panel, with the six elements from your goals in one column. Move the mouse to the
left of the emerald. You can't see the strip there, but the mouse is over it, so the emerald's circle lights up. Press
**Tab** until there's a light orange line around **Accept**, then hold **Space**. The orange gets darker.

**If you don't:** check which rules have `width: 100%`, and which have `align-items: center`. If one of those lines is
in the wrong rule, it changes the wrong element, or puts the wrong container's children in the middle.

</details>

If you made even one of these designs, you worked out a whole set of rules from pictures and goals. You can do the same
with your own ideas. Picture the panel you want, pick one change, then decide **what** to change and **how** to change
it.

## The files

This is the whole mod as it should be now, without any of the three designs:
[`9-finish-the-quest-panel`](../../../examples/css-introduction/9-finish-the-quest-panel/).
If your quest panel looks different, compare your files with these. The mod's
[README](../../../examples/css-introduction/9-finish-the-quest-panel/README.md)
says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [`quest.css`](../../../examples/css-introduction/9-finish-the-quest-panel/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is your stylesheet | **changed** |
| [`QuestPage.java`](../../../examples/css-introduction/9-finish-the-quest-panel/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [`WolfQuest.java`](../../../examples/css-introduction/9-finish-the-quest-panel/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the app | the same |
| [`WolfQuestPlugin.java`](../../../examples/css-introduction/9-finish-the-quest-panel/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds the app to the launcher | the same |
| [`com.crystalgui.CrystalGuiPlugin`](../../../examples/css-introduction/9-finish-the-quest-panel/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [`mods.toml`](../../../examples/css-introduction/9-finish-the-quest-panel/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [`pack.mcmeta`](../../../examples/css-introduction/9-finish-the-quest-panel/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[`build.gradle.kts`](../../../examples/css-introduction/9-finish-the-quest-panel/build.gradle.kts),
[`settings.gradle.kts`](../../../examples/css-introduction/9-finish-the-quest-panel/settings.gradle.kts),
[`gradle.properties`](../../../examples/css-introduction/9-finish-the-quest-panel/gradle.properties),
[`gradlew`](../../../examples/css-introduction/9-finish-the-quest-panel/gradlew),
[`gradlew.bat`](../../../examples/css-introduction/9-finish-the-quest-panel/gradlew.bat),
[`gradle-wrapper.jar`](../../../examples/css-introduction/9-finish-the-quest-panel/gradle/wrapper/gradle-wrapper.jar),
[`gradle-wrapper.properties`](../../../examples/css-introduction/9-finish-the-quest-panel/gradle/wrapper/gradle-wrapper.properties),
[`.gitignore`](../../../examples/css-introduction/9-finish-the-quest-panel/.gitignore).

Each design's answer is in its own `quest.css`, outside the mod:
[Frozen](../../../examples/css-introduction/try-it-yourself/9-finish-the-quest-panel/frozen/src/main/resources/assets/wolfquest/ui/styles/quest.css),
[Royal](../../../examples/css-introduction/try-it-yourself/9-finish-the-quest-panel/royal/src/main/resources/assets/wolfquest/ui/styles/quest.css)
and
[Nether](../../../examples/css-introduction/try-it-yourself/9-finish-the-quest-panel/nether/src/main/resources/assets/wolfquest/ui/styles/quest.css).

## You can now

You've finished *Introduction to CSS*. Here's what you can do now:

- **explain what CSS is**, and read a rule like a sentence: first *what* to change, then *how* to change it
- **choose elements by type, class or id**, and find any element's type. You can also set their colours and sizes, add
  space inside, around and between them, put one in the middle of its container, and arrange them in rows and
  columns
- **work out which rule wins when rules disagree**, when an element inherits its parent's text colour, and why a CSS
  change hasn't shown up
- **use states to make elements react** to the mouse and the keyboard, and make a change smooth with a transition

## Next

Next, try a new design in [Style a card](../styling/first-steps.md), where you'll add a gradient, which is a background
that blends from one colour into another. Then use rows and columns to build a bigger panel in [Lay out a settings
panel](../layout/first-steps.md). Both lessons start from what you learned here, so they don't repeat the basics.
